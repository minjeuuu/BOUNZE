package com.example.orng.online

import android.content.Context
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Full WebDAV / NAS & rclone Cloud-Bridge Audio Library Engine for BOUNZE!.
 *
 * Uses OkHttp for standards-compliant HTTP `PROPFIND` (Android's built-in HttpURLConnection
 * rejects custom WebDAV verbs with ProtocolException), preserves RFC-3986 percent-encoding
 * across Unicode/Cyrillic/Armenian/Georgian/spaced album folders (e.g. JESC / rclone serve webdav),
 * resolves origin-relative hrefs cleanly without double-pathing, preserves Basic Auth across
 * redirects, and pairs audio files with sibling `cover.jpg` artwork and `.lrc` synced lyrics!
 */
object BounzeWebDavNasLibraryEngine {

    private const val PREF_NAME = "bounze_webdav_nas_v1"
    private val AUDIO_EXTENSIONS = setOf(
        "flac", "alac", "wav", "aiff", "aif", "mp3", "m4a", "aac", "ogg", "opus", "wv", "ape", "dsf", "dff", "wma"
    )
    private val COVER_FILENAMES = setOf(
        "cover.jpg", "cover.jpeg", "cover.png", "cover.webp",
        "folder.jpg", "folder.jpeg", "folder.png",
        "front.jpg", "front.png", "album.jpg", "album.png", "artwork.jpg", "artwork.png"
    )

    private val xmlMediaType = "application/xml; charset=utf-8".toMediaType()

    private val davClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(16, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }

    data class WebDavServerConfig(
        val serverUrl: String = "",
        val username: String = "",
        val password: String = "",
        val rootPath: String = "/",
        val displayName: String = "My NAS Library",
    ) {
        val isConfigured: Boolean
            get() = serverUrl.trim().startsWith("http://", ignoreCase = true) ||
                serverUrl.trim().startsWith("https://", ignoreCase = true)
    }

    data class WebDavEntry(
        val href: String,
        val rawHref: String,
        val fullUrl: String,
        val displayName: String,
        val isDirectory: Boolean,
        val contentLength: Long,
        val contentType: String,
    )

    data class WebDavAudioTrack(
        val url: String,
        val fileName: String,
        val title: String,
        val folderAlbum: String,
        val coverUrl: String?,
        val sizeBytes: Long,
        val extension: String,
        val artistGuess: String = "",
        val sidecarLrcUrl: String? = null,
        val trackNumber: Int = 0
    )

    data class WebDavProbeSummary(
        val reachable: Boolean,
        val rootEntryCount: Int,
        val supportsByteRangeSeek: Boolean,
        val serverBanner: String
    )

    fun saveServerProfiles(context: Context, profiles: List<WebDavServerConfig>) {
        val arr = org.json.JSONArray()
        profiles.distinctBy { "${it.serverUrl.trimEnd('/')}|${it.rootPath}" }.take(12).forEach { cfg ->
            arr.put(
                org.json.JSONObject().apply {
                    put("url", cfg.serverUrl.trim().trimEnd('/'))
                    put("user", cfg.username.trim())
                    put("pass", cfg.password)
                    put("root", cfg.rootPath.trim().ifBlank { "/" })
                    put("name", cfg.displayName.trim().ifBlank { "My NAS Library" })
                }
            )
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putString("profiles_json", arr.toString())
            .apply()
    }

    fun loadServerProfiles(context: Context): List<WebDavServerConfig> {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val raw = sp.getString("profiles_json", "[]").orEmpty()
        val parsed = runCatching {
            val arr = org.json.JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val u = o.optString("url").trim()
                    if (u.startsWith("http://", true) || u.startsWith("https://", true)) {
                        add(
                            WebDavServerConfig(
                                serverUrl = u,
                                username = o.optString("user"),
                                password = o.optString("pass"),
                                rootPath = o.optString("root", "/").ifBlank { "/" },
                                displayName = o.optString("name", "NAS Library").ifBlank { "NAS Library" }
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
        if (parsed.isNotEmpty()) return parsed
        val single = loadConfig(context)
        return if (single.isConfigured) listOf(single) else emptyList()
    }

    /**
     * Builds an authenticated stream URL embedding Basic credentials safely when needed
     * for Android MediaPlayer/ExoPlayer direct playback on local rclone / NAS bridges.
     */
    fun buildAuthenticatedStreamUrl(config: WebDavServerConfig, rawTrackUrl: String): String {
        if (config.username.isBlank() || !rawTrackUrl.startsWith("http", ignoreCase = true)) {
            return rawTrackUrl
        }
        return runCatching {
            val uri = URI(rawTrackUrl)
            if (!uri.userInfo.isNullOrBlank()) return@runCatching rawTrackUrl
            val encUser = URLEncoder.encode(config.username, "UTF-8").replace("+", "%20")
            val encPass = URLEncoder.encode(config.password, "UTF-8").replace("+", "%20")
            val portPart = if (uri.port > 0) ":${uri.port}" else ""
            val queryPart = if (!uri.rawQuery.isNullOrBlank()) "?${uri.rawQuery}" else ""
            "${uri.scheme}://$encUser:$encPass@${uri.host}$portPart${uri.rawPath}$queryPart"
        }.getOrDefault(rawTrackUrl)
    }

    private fun encodePathSegments(path: String): String {
        val clean = path.trim().ifBlank { "/" }
        if (clean.startsWith("http://", true) || clean.startsWith("https://", true)) return clean
        val trailingSlash = clean.endsWith("/")
        val encoded = clean.split('/').joinToString("/") { seg ->
            if (seg.isEmpty()) ""
            else if (Regex("%[0-9A-Fa-f]{2}").containsMatchIn(seg)) seg
            else URLEncoder.encode(seg, "UTF-8").replace("+", "%20")
        }
        return if (trailingSlash && !encoded.endsWith("/")) "$encoded/" else encoded
    }

    private fun resolveTargetUrl(serverUrl: String, relativeOrHref: String): String {
        val baseClean = serverUrl.trim().trimEnd('/')
        if (relativeOrHref.startsWith("http://", true) || relativeOrHref.startsWith("https://", true)) {
            return relativeOrHref
        }
        return runCatching {
            val baseUri = URI(baseClean)
            val encodedRel = encodePathSegments(relativeOrHref)
            val origin = buildString {
                append(baseUri.scheme).append("://").append(baseUri.host)
                if (baseUri.port > 0) append(":").append(baseUri.port)
            }
            val basePath = baseUri.rawPath.orEmpty().trimEnd('/')
            when {
                encodedRel.isBlank() || encodedRel == "/" -> if (basePath.isBlank()) "$origin/" else "$origin$basePath/"
                basePath.isNotBlank() && encodedRel.startsWith("$basePath/") -> "$origin$encodedRel"
                basePath.isNotBlank() && encodedRel == basePath -> "$origin$basePath/"
                encodedRel.startsWith("/") -> if (basePath.isBlank()) "$origin$encodedRel" else "$origin$basePath$encodedRel"
                else -> "$baseClean/$encodedRel"
            }
        }.getOrElse {
            "$baseClean/${encodePathSegments(relativeOrHref).trimStart('/')}"
        }
    }

    private fun executeWithAuthRedirects(requestBuilder: (String) -> Request, startUrl: String): okhttp3.Response {
        var currentUrl = startUrl
        var hops = 0
        while (hops < 4) {
            val resp = davClient.newCall(requestBuilder(currentUrl)).execute()
            val code = resp.code
            if (code in setOf(301, 302, 303, 307, 308)) {
                val loc = resp.header("Location")
                resp.close()
                if (loc.isNullOrBlank()) throw IllegalStateException("Empty redirect from WebDAV server")
                currentUrl = runCatching { URI(currentUrl).resolve(loc).toString() }.getOrDefault(loc)
                hops++
                continue
            }
            return resp
        }
        throw IllegalStateException("Too many WebDAV redirects")
    }

    suspend fun probeServerCapabilities(config: WebDavServerConfig): Result<WebDavProbeSummary> = withContext(Dispatchers.IO) {
        if (!config.isConfigured) return@withContext Result.failure(IllegalArgumentException("Enter a valid http:// or https:// WebDAV URL"))
        runCatching {
            val entries = propfind(config, config.rootPath, depth = 1)
            val firstFile = entries.firstOrNull { !it.isDirectory }
            var supportsRanges = true
            var serverBanner = "WebDAV"
            val probeUrl = firstFile?.fullUrl ?: resolveTargetUrl(config.serverUrl, config.rootPath)
            val headers = buildAuthHeaders(config)
            runCatching {
                executeWithAuthRedirects(
                    requestBuilder = { url ->
                        Request.Builder().url(url).head().apply {
                            header("User-Agent", "BOUNZE/1.3.0 (Android WebDAV)")
                            headers.forEach { (k, v) -> header(k, v) }
                        }.build()
                    },
                    startUrl = probeUrl
                ).use { resp ->
                    val acceptRanges = resp.header("Accept-Ranges").orEmpty()
                    if (acceptRanges.equals("none", ignoreCase = true)) supportsRanges = false
                    resp.header("Server")?.takeIf { it.isNotBlank() }?.let { serverBanner = it }
                }
            }
            WebDavProbeSummary(
                reachable = true,
                rootEntryCount = entries.size,
                supportsByteRangeSeek = supportsRanges,
                serverBanner = serverBanner
            )
        }
    }

    suspend fun fetchSidecarLrcText(config: WebDavServerConfig, lrcUrl: String): String? = withContext(Dispatchers.IO) {
        if (!lrcUrl.startsWith("http", ignoreCase = true)) return@withContext null
        runCatching {
            val headers = buildAuthHeaders(config)
            executeWithAuthRedirects(
                requestBuilder = { url ->
                    Request.Builder().url(url).get().apply {
                        header("User-Agent", "BOUNZE/1.3.0 (Android WebDAV)")
                        headers.forEach { (k, v) -> header(k, v) }
                    }.build()
                },
                startUrl = lrcUrl
            ).use { resp ->
                if (!resp.isSuccessful) null else resp.body?.string()
            }
        }.getOrNull()
    }

    fun saveConfig(context: Context, config: WebDavServerConfig) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putString("url", config.serverUrl.trim().trimEnd('/'))
            .putString("user", config.username.trim())
            .putString("pass", config.password)
            .putString("root", config.rootPath.trim().ifBlank { "/" })
            .putString("name", config.displayName.trim().ifBlank { "My NAS Library" })
            .apply()
    }

    fun loadConfig(context: Context): WebDavServerConfig {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return WebDavServerConfig(
            serverUrl = sp.getString("url", "").orEmpty(),
            username = sp.getString("user", "").orEmpty(),
            password = sp.getString("pass", "").orEmpty(),
            rootPath = sp.getString("root", "/").orEmpty().ifBlank { "/" },
            displayName = sp.getString("name", "My NAS Library").orEmpty().ifBlank { "My NAS Library" },
        )
    }

    fun buildAuthHeaders(config: WebDavServerConfig): Map<String, String> {
        if (config.username.isBlank()) return emptyMap()
        val raw = "${config.username}:${config.password}".toByteArray(StandardCharsets.UTF_8)
        val b64 = Base64.encodeToString(raw, Base64.NO_WRAP)
        return mapOf("Authorization" to "Basic $b64")
    }

    suspend fun testConnection(config: WebDavServerConfig): Result<Int> = withContext(Dispatchers.IO) {
        if (!config.isConfigured) return@withContext Result.failure(IllegalArgumentException("Enter a valid http:// or https:// WebDAV URL"))
        runCatching {
            val entries = propfind(config, config.rootPath, depth = 1)
            entries.size
        }
    }

    /**
     * Scans a WebDAV / rclone directory tree up to [maxDepth] folders deep (default 6, up to 2,500 tracks)
     * and collects playable audio files paired with sibling `cover.jpg`/`folder.png` art and `.lrc` lyrics.
     */
    suspend fun scanAudioLibrary(
        config: WebDavServerConfig,
        maxDepth: Int = 6,
        maxTracks: Int = 2500,
    ): List<WebDavAudioTrack> = withContext(Dispatchers.IO) {
        if (!config.isConfigured) return@withContext emptyList()
        val found = mutableListOf<WebDavAudioTrack>()
        val queue = ArrayDeque<Pair<String, Int>>()
        queue.add(config.rootPath.ifBlank { "/" } to 0)
        val visited = HashSet<String>()

        while (queue.isNotEmpty() && found.size < maxTracks) {
            val (rawPath, depth) = queue.removeFirst()
            val normVisitKey = runCatching { URLDecoder.decode(rawPath, "UTF-8") }.getOrDefault(rawPath).trimEnd('/')
            if (!visited.add(normVisitKey)) continue

            val entries = runCatching { propfind(config, rawPath, depth = 1) }.getOrDefault(emptyList())
            val decodedFolderPath = normVisitKey.ifBlank { "/" }
            val folderName = decodedFolderPath.substringAfterLast('/').ifBlank { config.displayName }
            val parentSegments = decodedFolderPath.trim('/').split('/').filter { it.isNotBlank() }
            val parentArtistGuess = if (parentSegments.size >= 2) parentSegments[parentSegments.lastIndex - 1] else ""
            val cover = entries.firstOrNull { !it.isDirectory && it.displayName.lowercase(Locale.ROOT) in COVER_FILENAMES }
                ?.let { buildAuthenticatedStreamUrl(config, it.fullUrl) }
            val lrcByStem = entries
                .filter { !it.isDirectory && it.displayName.endsWith(".lrc", ignoreCase = true) }
                .associate { it.displayName.substringBeforeLast('.').lowercase(Locale.ROOT) to it.fullUrl }

            for (e in entries) {
                if (e.isDirectory) {
                    if (depth < maxDepth) {
                        val nextKey = e.href.trimEnd('/')
                        if (nextKey != normVisitKey && !visited.contains(nextKey)) {
                            queue.add(e.rawHref to (depth + 1))
                        }
                    }
                } else {
                    val ext = e.displayName.substringAfterLast('.', "").lowercase(Locale.ROOT)
                    if (ext in AUDIO_EXTENSIONS) {
                        val stem = e.displayName.substringBeforeLast('.')
                        val numMatch = Regex("""^(\d{1,3})[\s._-]+""").find(stem)
                        val trackNum = numMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
                        val cleanTitle = stem
                            .replace(Regex("^\\d{1,3}[\\s._-]+"), "")
                            .trim()
                            .ifBlank { e.displayName }
                        found.add(
                            WebDavAudioTrack(
                                url = buildAuthenticatedStreamUrl(config, e.fullUrl),
                                fileName = e.displayName,
                                title = cleanTitle,
                                folderAlbum = folderName,
                                coverUrl = cover,
                                sizeBytes = e.contentLength,
                                extension = ext.uppercase(Locale.ROOT),
                                artistGuess = parentArtistGuess,
                                sidecarLrcUrl = lrcByStem[stem.lowercase(Locale.ROOT)],
                                trackNumber = trackNum
                            ),
                        )
                        if (found.size >= maxTracks) break
                    }
                }
            }
        }
        found
    }

    private fun propfind(config: WebDavServerConfig, relativePath: String, depth: Int): List<WebDavEntry> {
        val targetUrl = resolveTargetUrl(config.serverUrl, relativePath)
        val bodyXml = """<?xml version="1.0" encoding="utf-8"?><d:propfind xmlns:d="DAV:"><d:prop><d:displayname/><d:resourcetype/><d:getcontentlength/><d:getcontenttype/></d:prop></d:propfind>"""
        val headers = buildAuthHeaders(config)

        executeWithAuthRedirects(
            requestBuilder = { url ->
                Request.Builder()
                    .url(url)
                    .method("PROPFIND", bodyXml.toRequestBody(xmlMediaType))
                    .header("Depth", depth.toString())
                    .header("User-Agent", "BOUNZE/1.3.0 (Android WebDAV)")
                    .apply { headers.forEach { (k, v) -> header(k, v) } }
                    .build()
            },
            startUrl = targetUrl
        ).use { resp ->
            val code = resp.code
            if (code == 401 || code == 403) {
                throw IllegalStateException("HTTP $code Unauthorized — check WebDAV username & password")
            }
            if (code !in 200..299 && code != 207) {
                throw IllegalStateException("WebDAV PROPFIND failed with HTTP $code")
            }
            val xmlBytes = resp.body?.bytes() ?: return emptyList()
            val reqPath = runCatching { URI(targetUrl).path.orEmpty() }.getOrDefault("/")
            return parsePropfindXml(xmlBytes, config.serverUrl.trimEnd('/'), reqPath)
        }
    }

    private fun parsePropfindXml(xmlBytes: ByteArray, baseUrl: String, requestedPath: String): List<WebDavEntry> {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            runCatching { setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true) }
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        }
        val doc = factory.newDocumentBuilder().parse(ByteArrayInputStream(xmlBytes))
        val responses = doc.getElementsByTagNameNS("*", "response")
        val normReq = runCatching { URLDecoder.decode(requestedPath, "UTF-8") }.getOrDefault(requestedPath).trimEnd('/')
        val origin = runCatching {
            val u = URI(baseUrl)
            buildString {
                append(u.scheme).append("://").append(u.host)
                if (u.port > 0) append(":").append(u.port)
            }
        }.getOrDefault(baseUrl)
        val out = mutableListOf<WebDavEntry>()

        for (i in 0 until responses.length) {
            val el = responses.item(i) as? Element ?: continue
            val hrefRaw = el.getElementsByTagNameNS("*", "href").item(0)?.textContent?.trim().orEmpty()
            if (hrefRaw.isBlank()) continue
            val decodedHref = runCatching { URLDecoder.decode(hrefRaw, "UTF-8") }.getOrDefault(hrefRaw)
            val decodedPathOnly = runCatching {
                if (hrefRaw.startsWith("http", true)) URI(hrefRaw).path.orEmpty() else decodedHref
            }.getOrDefault(decodedHref).trimEnd('/')
            if (decodedPathOnly == normReq) continue // skip self folder

            val isDir = el.getElementsByTagNameNS("*", "collection").length > 0 || hrefRaw.endsWith("/")
            val dispName = el.getElementsByTagNameNS("*", "displayname").item(0)?.textContent?.trim()
                ?.takeIf { it.isNotBlank() && it != "/" }
                ?: decodedPathOnly.substringAfterLast('/').ifBlank { decodedHref.trimEnd('/').substringAfterLast('/') }
            val len = el.getElementsByTagNameNS("*", "getcontentlength").item(0)?.textContent?.trim()?.toLongOrNull() ?: 0L
            val mime = el.getElementsByTagNameNS("*", "getcontenttype").item(0)?.textContent?.trim().orEmpty()
            val full = when {
                hrefRaw.startsWith("http://", true) || hrefRaw.startsWith("https://", true) -> hrefRaw
                hrefRaw.startsWith("/") -> "$origin$hrefRaw"
                else -> "$baseUrl/$hrefRaw"
            }

            out.add(
                WebDavEntry(
                    href = decodedPathOnly.ifBlank { "/" },
                    rawHref = hrefRaw,
                    fullUrl = full,
                    displayName = dispName,
                    isDirectory = isDir,
                    contentLength = len,
                    contentType = mime,
                ),
            )
        }
        return out
    }
}
