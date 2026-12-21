package com.music.bitchord.ui.bounze.fusion

import android.content.Context
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

/**
 * WebDAV & Home NAS Cloud Music Library Engine for BOUNZE!.
 *
 * Connects directly to Nextcloud, ownCloud, Synology, QNAP, Apache/Nginx WebDAV,
 * or Navidrome/Jellyfin WebDAV shares over HTTPS with XXE-hardened PROPFIND XML parsing,
 * recursive audio/artwork discovery, and authenticated direct streaming headers.
 */
object BounzeWebDavNasLibraryEngine {

    private const val PREF_NAME = "bounze_webdav_nas_config"
    private val AUDIO_EXTENSIONS = setOf("flac", "mp3", "m4a", "alac", "wav", "aiff", "aif", "ogg", "opus", "aac", "dsf", "dff", "wv")
    private val COVER_FILENAMES = setOf("cover.jpg", "cover.png", "folder.jpg", "folder.png", "front.jpg", "front.png", "album.jpg")

    data class WebDavServerConfig(
        val serverUrl: String = "",
        val username: String = "",
        val password: String = "",
        val rootPath: String = "/",
        val displayName: String = "My NAS Library",
    ) {
        val isConfigured: Boolean
            get() = serverUrl.startsWith("http://") || serverUrl.startsWith("https://")
    }

    data class WebDavEntry(
        val href: String,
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
    )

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
            rootPath = sp.getString("root", "/").orEmpty(),
            displayName = sp.getString("name", "My NAS Library").orEmpty(),
        )
    }

    fun buildAuthHeaders(config: WebDavServerConfig): Map<String, String> {
        if (config.username.isBlank()) return emptyMap()
        val raw = "${config.username}:${config.password}".toByteArray(StandardCharsets.UTF_8)
        val b64 = Base64.encodeToString(raw, Base64.NO_WRAP)
        return mapOf("Authorization" to "Basic $b64")
    }

    suspend fun testConnection(config: WebDavServerConfig): Result<Int> = withContext(Dispatchers.IO) {
        if (!config.isConfigured) return@withContext Result.failure(IllegalArgumentException("Enter a valid https:// WebDAV URL"))
        runCatching {
            val entries = propfind(config, config.rootPath, depth = 1)
            entries.size
        }
    }

    /**
     * Scans a WebDAV directory tree up to [maxDepth] folders deep and collects playable
     * audio files paired with any sibling `cover.jpg`/`folder.png` album artwork.
     */
    suspend fun scanAudioLibrary(
        config: WebDavServerConfig,
        maxDepth: Int = 3,
        maxTracks: Int = 500,
    ): List<WebDavAudioTrack> = withContext(Dispatchers.IO) {
        if (!config.isConfigured) return@withContext emptyList()
        val found = mutableListOf<WebDavAudioTrack>()
        val queue = ArrayDeque<Pair<String, Int>>()
        queue.add(config.rootPath to 0)
        val visited = HashSet<String>()

        while (queue.isNotEmpty() && found.size < maxTracks) {
            val (path, depth) = queue.removeFirst()
            if (!visited.add(path)) continue
            val entries = runCatching { propfind(config, path, depth = 1) }.getOrDefault(emptyList())
            val folderName = path.trimEnd('/').substringAfterLast('/').ifBlank { config.displayName }
            val cover = entries.firstOrNull { !it.isDirectory && it.displayName.lowercase(Locale.ROOT) in COVER_FILENAMES }?.fullUrl

            for (e in entries) {
                if (e.isDirectory) {
                    if (depth < maxDepth) {
                        val nextPath = e.href.removePrefix(config.serverUrl)
                        if (nextPath != path && !visited.contains(nextPath)) {
                            queue.add(nextPath to (depth + 1))
                        }
                    }
                } else {
                    val ext = e.displayName.substringAfterLast('.', "").lowercase(Locale.ROOT)
                    if (ext in AUDIO_EXTENSIONS) {
                        val cleanTitle = e.displayName.substringBeforeLast('.')
                            .replace(Regex("^\\d{1,2}[\\s._-]+"), "")
                            .trim()
                            .ifBlank { e.displayName }
                        found.add(
                            WebDavAudioTrack(
                                url = e.fullUrl,
                                fileName = e.displayName,
                                title = cleanTitle,
                                folderAlbum = folderName,
                                coverUrl = cover,
                                sizeBytes = e.contentLength,
                                extension = ext.uppercase(Locale.ROOT),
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
        val base = config.serverUrl.trimEnd('/')
        val cleanRel = if (relativePath.startsWith("http")) relativePath else "$base/${relativePath.trimStart('/')}"
        val targetUrl = URL(cleanRel)
        val conn = (targetUrl.openConnection() as HttpURLConnection).apply {
            requestMethod = "PROPFIND"
            connectTimeout = 6_000
            readTimeout = 8_000
            doOutput = true
            setRequestProperty("Depth", depth.toString())
            setRequestProperty("Content-Type", "application/xml; charset=utf-8")
            buildAuthHeaders(config).forEach { (k, v) -> setRequestProperty(k, v) }
        }
        val bodyXml = """<?xml version="1.0" encoding="utf-8"?><d:propfind xmlns:d="DAV:"><d:prop><d:displayname/><d:resourcetype/><d:getcontentlength/><d:getcontenttype/></d:prop></d:propfind>"""
        try {
            conn.outputStream.use { it.write(bodyXml.toByteArray(StandardCharsets.UTF_8)) }
            val code = conn.responseCode
            if (code !in 200..299 && code != 207) return emptyList()
            val xmlBytes = conn.inputStream.use { it.readBytes() }
            return parsePropfindXml(xmlBytes, base, targetUrl.path)
        } finally {
            conn.disconnect()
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
        val normReq = requestedPath.trimEnd('/')
        val out = mutableListOf<WebDavEntry>()

        for (i in 0 until responses.length) {
            val el = responses.item(i) as? Element ?: continue
            val hrefRaw = el.getElementsByTagNameNS("*", "href").item(0)?.textContent?.trim().orEmpty()
            if (hrefRaw.isBlank()) continue
            val decodedHref = runCatching { URLDecoder.decode(hrefRaw, "UTF-8") }.getOrDefault(hrefRaw)
            if (decodedHref.trimEnd('/') == normReq) continue // skip self folder

            val isDir = el.getElementsByTagNameNS("*", "collection").length > 0 || decodedHref.endsWith("/")
            val dispName = el.getElementsByTagNameNS("*", "displayname").item(0)?.textContent?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: decodedHref.trimEnd('/').substringAfterLast('/')
            val len = el.getElementsByTagNameNS("*", "getcontentlength").item(0)?.textContent?.trim()?.toLongOrNull() ?: 0L
            val mime = el.getElementsByTagNameNS("*", "getcontenttype").item(0)?.textContent?.trim().orEmpty()
            val full = if (hrefRaw.startsWith("http")) hrefRaw else "$baseUrl/${hrefRaw.trimStart('/')}"

            out.add(
                WebDavEntry(
                    href = decodedHref,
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
