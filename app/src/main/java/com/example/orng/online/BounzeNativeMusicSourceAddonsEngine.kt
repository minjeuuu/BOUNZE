package com.example.orng.online

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Silent, built-in native music source & artist signature resolver for BOUNZE!.
 * Operates strictly inside the online engine without exposing internal endpoints in Settings.
 * Covers:
 * - Artist Signature API (https://artistsignature.velixir.run)
 * - Built-in streaming addon resolvers
 * - JioSaavn (South Asian / global 320k AAC & MP4 catalog)
 * - NhacCuaTui (Vietnamese / C-Pop / J-Pop / K-Pop regional catalog)
 */
object BounzeNativeMusicSourceAddonsEngine {

    private const val BROWSER_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private const val SIGNATURE_API_BASE = "https://artistsignature.velixir.run"
    private const val SIGNATURE_BASE_FALLBACK = SIGNATURE_API_BASE

    private data class NativeAddonEndpoint(
        val id: String,
        val baseUrl: String
    )

    private val builtInAudioAddons: List<NativeAddonEndpoint> = listOf(
        NativeAddonEndpoint(
            id = "serein_ephemera",
            baseUrl = "https://serein.gaury.dev/addon/ephemera/c_JnIG-sZKtk-nguLwm8NRUGfAYZO8aIJMTTFqJMiEbFk"
        ),
        NativeAddonEndpoint(
            id = "jepa_relay",
            baseUrl = "https://bitchord.jepa.my.id/k/skStKaKHKPm5EAgzTEUNqBr"
        ),
        NativeAddonEndpoint(
            id = "kouzu_muzo",
            baseUrl = "https://bitchord-addon.kouzu.in/muzo_live_1050c37070436a79d8f33f4b8db65dc6abded508ba5e5f65"
        ),
        NativeAddonEndpoint(
            id = "confih_relay",
            baseUrl = "https://bitchord.confih.tech"
        )
    )

    private val signatureCache = ConcurrentHashMap<String, String>()
    private val manifestQualityCache = ConcurrentHashMap<String, String>()
    private const val WIKI_UA = "BOUNZE/1.3.0 (Android; https://github.com/minjeuuu/BOUNZE)"

    /**
     * Converts a Wikimedia Commons `.svg` URL into Wikimedia's verified 960px transparent PNG raster URL
     * so Android's BitmapFactory & Coil always decode crisp vector logos & signatures without failing.
     */
    fun toRenderableWikimediaPngUrl(rawUrl: String, widthPx: Int = 960): String {
        val clean = rawUrl.trim().replace("http://", "https://").substringBefore("?")
        if (!clean.contains("upload.wikimedia.org/wikipedia/", ignoreCase = true)) return rawUrl.trim()
        if (!clean.endsWith(".svg", ignoreCase = true)) return clean
        if (clean.contains("/thumb/", ignoreCase = true)) return clean
        val match = Regex("""^(https://upload\.wikimedia\.org/wikipedia/[^/]+)/([0-9a-fA-F]/[0-9a-fA-F]{2})/([^/]+\.svg)$""")
            .find(clean) ?: return clean
        val prefix = match.groupValues[1]
        val hashDir = match.groupValues[2]
        val fileName = match.groupValues[3]
        return "$prefix/thumb/$hashDir/$fileName/${widthPx}px-$fileName.png"
    }

    /**
     * Resolves an authentic transparent artist signature from https://artistsignature.velixir.run
     * using the exact `/v1/signatures?artist=` schema and panoramic/format/license ranking.
     */
    fun resolveArtistSignatureUrl(artistName: String): String? {
        val clean = artistName.trim()
        if (clean.isBlank()) return null
        val cacheKey = clean.lowercase(Locale.ROOT)
        signatureCache[cacheKey]?.let { cached ->
            return cached.takeIf { it.isNotBlank() }
        }

        val resolved = fetchVelixirSignatureForExactName(clean)
        if (!resolved.isNullOrBlank()) {
            val renderable = toRenderableWikimediaPngUrl(resolved)
            signatureCache[cacheKey] = renderable
            return renderable
        }

        signatureCache[cacheKey] = ""
        return null
    }

    private fun fetchVelixirSignatureForExactName(artistName: String, allowMatchFollowup: Boolean = true): String? {
        val encoded = enc(artistName)
        val probeUrls = listOf(
            "$SIGNATURE_API_BASE/v1/signatures?artist=$encoded",
            "$SIGNATURE_API_BASE/v1/signatures?q=$encoded"
        )
        for (probeUrl in probeUrls) {
            val response = httpGetWithMeta(
                probeUrl,
                headers = mapOf("User-Agent" to WIKI_UA, "Accept" to "application/json"),
                timeoutMs = 4_800
            ) ?: continue
            val body = response.body.trim()
            if (!body.startsWith("{") && !body.startsWith("[")) continue

            val rankedUrl = parseVelixirSignaturesJson(body)
            if (!rankedUrl.isNullOrBlank()) return rankedUrl

            if (allowMatchFollowup && body.startsWith("{")) {
                val matchedName = findExactMatchNameInVelixirMatches(body, artistName)
                if (!matchedName.isNullOrBlank() && !matchedName.equals(artistName, ignoreCase = true)) {
                    val follow = fetchVelixirSignatureForExactName(matchedName, allowMatchFollowup = false)
                    if (!follow.isNullOrBlank()) return follow
                }
            }

            val fallbackRanked = BounzeUnifiedCanvasAndSignatureEngine.parseSignatureResponse(body, SIGNATURE_BASE_FALLBACK)
            if (fallbackRanked != null && fallbackRanked.imageUrl.startsWith("http")) {
                return fallbackRanked.imageUrl
            }
            val extracted = extractSignatureUrlFromJson(body)
            if (!extracted.isNullOrBlank()) {
                return if (extracted.startsWith("/")) "$SIGNATURE_API_BASE$extracted" else extracted
            }
        }
        return null
    }

    private fun parseVelixirSignaturesJson(body: String): String? {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return null
        val signatures = root.optJSONArray("signatures") ?: return null
        var bestUrl: String? = null
        var bestScore = Int.MIN_VALUE
        var bestArea = -1L

        for (i in 0 until signatures.length()) {
            val sig = signatures.optJSONObject(i) ?: continue
            val asset = sig.optJSONObject("asset")
            val url = asset?.optString("url")?.takeIf { it.startsWith("http") }
                ?: sig.optString("asset").takeIf { it.startsWith("http") }
                ?: sig.optString("url").takeIf { it.startsWith("http") }
                ?: sig.optString("original_url").takeIf { it.startsWith("http") }
                ?: sig.optString("originalUrl").takeIf { it.startsWith("http") }
                ?: continue

            val fmt = asset?.optString("format").orEmpty().ifBlank {
                sig.optString("format").ifBlank { url.substringBefore('?').substringAfterLast('.', "") }
            }.lowercase(Locale.ROOT)
            val w = sig.optInt("width", 0).takeIf { it > 0 } ?: asset?.optInt("width", 0)?.takeIf { it > 0 } ?: 0
            val h = sig.optInt("height", 0).takeIf { it > 0 } ?: asset?.optInt("height", 0)?.takeIf { it > 0 } ?: 0
            val aspect = if (w > 0 && h > 0) w.toFloat() / h.toFloat() else 2.5f
            val area = w.toLong() * h.toLong()

            val licenseStatus = sig.optJSONObject("license")?.optString("status").orEmpty().lowercase(Locale.ROOT)
            val licenseScore = when (licenseStatus) {
                "known" -> 2
                "requires_review" -> 1
                else -> 0
            }
            val formatScore = when (fmt) {
                "png" -> 3
                "svg" -> 2
                "webp" -> 1
                else -> 0
            }
            val verificationScore = when (sig.optString("verification").lowercase(Locale.ROOT)) {
                "artist_verified" -> 3
                "verified" -> 2
                "unverified" -> 1
                else -> 0
            }
            val panoramic = if (aspect >= 1.4f) 1 else 0
            val score = licenseScore * 1000 + formatScore * 100 + verificationScore * 10 + panoramic

            if (bestUrl == null || score > bestScore || (score == bestScore && area > bestArea)) {
                bestScore = score
                bestArea = area
                bestUrl = url
            }
        }
        return bestUrl
    }

    private fun findExactMatchNameInVelixirMatches(body: String, targetName: String): String? {
        val normTarget = targetName.lowercase(Locale.ROOT).replace(Regex("""[^\p{L}\p{N}]"""), "")
        if (normTarget.isBlank()) return null
        return runCatching {
            val matches = JSONObject(body).optJSONArray("matches") ?: return@runCatching null
            for (i in 0 until matches.length()) {
                val m = matches.optJSONObject(i) ?: continue
                val name = m.optString("name").trim()
                if (name.lowercase(Locale.ROOT).replace(Regex("""[^\p{L}\p{N}]"""), "") == normTarget) {
                    return@runCatching name
                }
            }
            null
        }.getOrNull()
    }

    /**
     * Parallel race across all built-in native audio addons, JioSaavn, and NhacCuaTui.
     */
    suspend fun resolveFromNativeSources(query: AudioResolutionQuery): ResolvedAudioStream? =
        withContext(Dispatchers.IO) {
            coroutineScope {
                val addonJobs = builtInAudioAddons.map { endpoint ->
                    async { runCatching { resolveFromAddonEndpoint(endpoint, query) }.getOrNull() }
                }
                val jioJob = async { runCatching { resolveFromJioSaavn(query) }.getOrNull() }
                val nctJob = async { runCatching { resolveFromNhacCuaTui(query) }.getOrNull() }

                val candidates = buildList {
                    addonJobs.forEach { it.await()?.let(::add) }
                    jioJob.await()?.let(::add)
                    nctJob.await()?.let(::add)
                }
                candidates.maxByOrNull { BounzeHiResLosslessResolver.fidelityRank(it) }
            }
        }

    fun resolveFromJioSaavn(query: AudioResolutionQuery): ResolvedAudioStream? {
        val searchTerm = "${query.artist} ${query.title}".trim()
        if (searchTerm.isBlank()) return null

        val mirrorUrls = listOf(
            "https://saavn.dev/api/search/songs?query=${enc(searchTerm)}&limit=8",
            "https://jiosaavn-api-privatecvc2.vercel.app/search/songs?query=${enc(searchTerm)}&limit=8"
        )
        for (url in mirrorUrls) {
            val body = httpGet(url, timeoutMs = 4_800) ?: continue
            val hit = parseJioSaavnMirrorResponse(body, query)
            if (hit != null) return hit
        }

        val officialUrl =
            "https://www.jiosaavn.com/api.php?__call=search.getResults&_format=json&_marker=0&api_version=4&ctx=web6dot0&n=8&p=1&q=${enc(searchTerm)}"
        val officialBody = httpGet(
            officialUrl,
            headers = mapOf("User-Agent" to BROWSER_UA, "Referer" to "https://www.jiosaavn.com/"),
            timeoutMs = 4_800
        ) ?: return null
        return parseJioSaavnOfficialResponse(officialBody, query)
    }

    fun resolveFromNhacCuaTui(query: AudioResolutionQuery): ResolvedAudioStream? {
        val searchTerm = "${query.artist} ${query.title}".trim()
        if (searchTerm.isBlank()) return null

        val headers = mapOf(
            "User-Agent" to BROWSER_UA,
            "Referer" to "https://www.nhaccuatui.com/",
            "Accept-Language" to "vi-VN,vi;q=0.9,en-US;q=0.8,en;q=0.7"
        )
        val searchUrl = "https://www.nhaccuatui.com/tim-kiem/bai-hat?q=${enc(searchTerm)}"
        val html = httpGet(searchUrl, headers = headers, timeoutMs = 5_000) ?: return null

        val songLinkRegex = Regex("""https?://www\.nhaccuatui\.com/bai-hat/[^"'\s<>]+\.([A-Za-z0-9]+)\.html""")
        val matches = songLinkRegex.findAll(html).take(4).toList()
        for (match in matches) {
            val songPageUrl = match.value
            val songHtml = httpGet(songPageUrl, headers = headers, timeoutMs = 4_500) ?: continue
            val xmlUrl = Regex("""https?://www\.nhaccuatui\.com/flash/xml\?html5=true&key1=[A-Za-z0-9]+""")
                .find(songHtml)?.value ?: continue
            val xml = httpGet(xmlUrl, headers = headers, timeoutMs = 4_500) ?: continue

            val streamUrl = extractCdataTag(xml, "locationHQ")
                ?: extractCdataTag(xml, "location")
                ?: continue
            if (!streamUrl.startsWith("http")) continue

            val matchedTitle = extractCdataTag(xml, "title") ?: query.title
            val matchedArtist = extractCdataTag(xml, "creator") ?: query.artist
            val score = BounzeMultiSourceAudioResolver.scoreAndVerifyCandidate(
                query = query,
                candidateTitle = matchedTitle,
                candidateArtist = matchedArtist,
                candidateDurationSec = 0L
            )
            if (score >= 78) {
                return ResolvedAudioStream(
                    streamUrl = streamUrl,
                    providerName = "NhacCuaTui",
                    matchedTitle = matchedTitle,
                    matchedArtist = matchedArtist,
                    durationSec = query.expectedDurationSec,
                    bitrateKbps = if (streamUrl.contains("320")) 320 else 128,
                    mimeType = "audio/mpeg",
                    headers = headers,
                    matchScore = score,
                    sampleRateHz = 44100,
                    bitDepth = 16,
                    codecLabel = "MP3"
                )
            }
        }
        return null
    }

    private fun resolvePreferredQualityFromManifest(base: String, headers: Map<String, String>): String {
        manifestQualityCache[base]?.let { return it }
        val chosen = runCatching {
            val body = httpGet("$base/manifest.json", headers = headers, timeoutMs = 3_200) ?: return@runCatching "lossless"
            val root = JSONObject(body)
            val settings = root.optJSONArray("settings") ?: return@runCatching "lossless"
            for (i in 0 until settings.length()) {
                val s = settings.optJSONObject(i) ?: continue
                if (s.optString("key").equals("quality", ignoreCase = true)) {
                    val opts = s.optJSONArray("options")
                    if (opts != null && opts.length() > 0) {
                        val firstOpt = opts.opt(0)
                        val v = when (firstOpt) {
                            is JSONObject -> firstOpt.optString("value").trim()
                            is String -> firstOpt.trim()
                            else -> ""
                        }
                        if (v.isNotBlank()) return@runCatching v
                    }
                    val def = s.optString("default").trim()
                    if (def.isNotBlank()) return@runCatching def
                }
            }
            "lossless"
        }.getOrDefault("lossless")
        manifestQualityCache[base] = chosen
        return chosen
    }

    private fun resolveFromAddonEndpoint(
        endpoint: NativeAddonEndpoint,
        query: AudioResolutionQuery
    ): ResolvedAudioStream? {
        val base = endpoint.baseUrl.trimEnd('/')
        val searchTerm = "${query.artist} ${query.title}".trim()
        if (searchTerm.isBlank()) return null

        val headers = mapOf(
            "User-Agent" to BROWSER_UA,
            "Accept" to "application/json, */*"
        )
        val qualityParam = resolvePreferredQualityFromManifest(base, headers)
        val encodedQ = enc(searchTerm)
        val encodedTitle = enc(query.title)
        val encodedArtist = enc(query.artist)
        val encodedQuality = enc(qualityParam)
        val isrcPart = query.isrc?.takeIf { it.isNotBlank() }?.let { "&isrc=${enc(it)}" }.orEmpty()

        // Step 1: Standard 2-step Addon protocol (/search?q=...&quality=... -> /stream/{trackId}?quality=...)
        val searchUrl = "$base/search?q=$encodedQ&quality=$encodedQuality&title=$encodedTitle&artist=$encodedArtist$isrcPart"
        val searchBody = httpGet(searchUrl, headers = headers, timeoutMs = 4_500)?.trim()
        if (!searchBody.isNullOrBlank() && (searchBody.startsWith("{") || searchBody.startsWith("["))) {
            // 1a. Try 2-step track id -> /stream/{id}
            val bestTrack = pickBestAddonSearchTrack(searchBody, query)
            if (bestTrack != null) {
                val encodedId = enc(bestTrack.id).replace("+", "%20")
                val streamUrlEndpoint = "$base/stream/$encodedId?quality=$encodedQuality"
                val streamBody = httpGet(streamUrlEndpoint, headers = headers, timeoutMs = 5_200)?.trim()
                if (!streamBody.isNullOrBlank() && streamBody.startsWith("{")) {
                    val resolved = parseAddonStreamPayload(streamBody, bestTrack, endpoint.id, query, headers)
                    if (resolved != null) return resolved
                }
            }
            // 1b. Direct stream fallback if endpoint returns stream URLs inline in /search
            parseGenericAddonAudioJson(searchBody, endpoint.id, query, headers)?.let { return it }
        }

        // Step 2: Legacy /resolve fallback
        val resolveBody = httpGet("$base/resolve?title=$encodedTitle&artist=$encodedArtist$isrcPart", headers = headers, timeoutMs = 3_800)?.trim()
        if (!resolveBody.isNullOrBlank() && (resolveBody.startsWith("{") || resolveBody.startsWith("["))) {
            parseGenericAddonAudioJson(resolveBody, endpoint.id, query, headers)?.let { return it }
        }
        return null
    }

    private data class AddonTrackMatch(
        val id: String,
        val title: String,
        val artist: String,
        val durationSec: Long,
        val formatHint: String,
        val score: Int
    )

    private fun pickBestAddonSearchTrack(body: String, query: AudioResolutionQuery): AddonTrackMatch? {
        val tracks = mutableListOf<JSONObject>()
        runCatching {
            if (body.startsWith("[")) {
                val arr = JSONArray(body)
                for (i in 0 until minOf(arr.length(), 12)) arr.optJSONObject(i)?.let(tracks::add)
            } else {
                val root = JSONObject(body)
                val arr = root.optJSONArray("tracks")
                    ?: root.optJSONArray("results")
                    ?: root.optJSONArray("items")
                    ?: root.optJSONArray("songs")
                if (arr != null) {
                    for (i in 0 until minOf(arr.length(), 12)) arr.optJSONObject(i)?.let(tracks::add)
                }
            }
        }
        var best: AddonTrackMatch? = null
        for (obj in tracks) {
            val id = obj.optString("id").ifBlank { obj.optString("trackId") }.trim()
            if (id.isBlank()) continue
            val candTitle = obj.optString("title").ifBlank { obj.optString("name", query.title) }.trim()
            val candArtist = obj.optString("artist").ifBlank {
                obj.optString("artists").ifBlank { obj.optString("author", query.artist) }
            }.trim()
            val rawDur = obj.optLong("duration", 0L)
            val durSec = if (rawDur > 10_000L) rawDur / 1000L else rawDur
            val score = BounzeMultiSourceAudioResolver.scoreAndVerifyCandidate(
                query = query,
                candidateTitle = candTitle,
                candidateArtist = candArtist,
                candidateDurationSec = durSec
            )
            if (score < 74) continue
            val fmt = obj.optString("format").ifBlank { obj.optString("audioQuality") }
            val qualityBonus = if (fmt.contains("flac", ignoreCase = true) || fmt.contains("lossless", ignoreCase = true) || fmt.contains("hi", ignoreCase = true)) 4 else 0
            val totalScore = score + qualityBonus
            if (best == null || totalScore > best.score) {
                best = AddonTrackMatch(id, candTitle, candArtist, durSec, fmt, totalScore)
            }
        }
        return best
    }

    private fun parseAddonStreamPayload(
        body: String,
        track: AddonTrackMatch,
        sourceTag: String,
        query: AudioResolutionQuery,
        defaultHeaders: Map<String, String>
    ): ResolvedAudioStream? {
        return runCatching {
            val obj = JSONObject(body)
            val streamUrl = obj.optString("url").ifBlank {
                obj.optString("streamUrl").ifBlank { obj.optString("audioUrl") }
            }.trim()
            if (!streamUrl.startsWith("http") || !isLikelyAudioUrl(streamUrl)) return@runCatching null

            val mergedHeaders = LinkedHashMap<String, String>(defaultHeaders)
            obj.optJSONObject("headers")?.let { hdrObj ->
                val keys = hdrObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = hdrObj.optString(k).trim()
                    if (v.isNotBlank()) mergedHeaders[k] = v
                }
            }

            val codecRaw = obj.optString("codec").ifBlank {
                obj.optString("format").ifBlank { obj.optString("container").ifBlank { track.formatHint } }
            }.lowercase(Locale.ROOT)
            val qualityLabel = obj.optString("quality").ifBlank { obj.optString("audioQuality") }.lowercase(Locale.ROOT)
            val isFlac = codecRaw.contains("flac") || streamUrl.contains("flac", ignoreCase = true) || qualityLabel.contains("lossless")
            val isAtmos = codecRaw.contains("ec-3") || codecRaw.contains("eac3") || qualityLabel.contains("atmos")
            val sampleRate = obj.optInt("sampleRate", 0).takeIf { it >= 8000 }
                ?: if (qualityLabel.contains("hi-res") || qualityLabel.contains("hires") || qualityLabel.contains("192")) 96000
                else if (isFlac) 48000 else 44100
            val bitDepth = obj.optInt("bitDepth", 0).takeIf { it in 16..32 }
                ?: if (sampleRate > 48000 || qualityLabel.contains("24")) 24 else 16
            val rawBitrate = obj.optInt("bitrate", 0)
            val bitrateKbps = when {
                rawBitrate > 10_000 -> rawBitrate / 1000
                rawBitrate > 0 -> rawBitrate
                isFlac && bitDepth >= 24 -> 2400
                isFlac -> 1150
                isAtmos -> 768
                else -> 320
            }

            ResolvedAudioStream(
                streamUrl = streamUrl,
                providerName = "BOUNZE Native ($sourceTag)",
                matchedTitle = track.title,
                matchedArtist = track.artist,
                durationSec = if (track.durationSec > 0L) track.durationSec else query.expectedDurationSec,
                bitrateKbps = bitrateKbps,
                mimeType = when {
                    isFlac -> "audio/flac"
                    isAtmos -> "audio/eac3"
                    codecRaw.contains("mp3") -> "audio/mpeg"
                    else -> "audio/mp4"
                },
                headers = mergedHeaders,
                matchScore = track.score,
                sampleRateHz = sampleRate,
                bitDepth = bitDepth,
                codecLabel = when {
                    isAtmos -> "ATMOS"
                    isFlac -> "FLAC"
                    codecRaw.contains("mp3") -> "MP3"
                    else -> "AAC"
                }
            )
        }.getOrNull()
    }

    private fun parseGenericAddonAudioJson(
        body: String,
        sourceTag: String,
        query: AudioResolutionQuery,
        headers: Map<String, String>
    ): ResolvedAudioStream? {
        val items = mutableListOf<JSONObject>()
        runCatching {
            if (body.startsWith("[")) {
                val arr = JSONArray(body)
                for (i in 0 until minOf(arr.length(), 10)) {
                    arr.optJSONObject(i)?.let(items::add)
                }
            } else {
                val root = JSONObject(body)
                val directUrl = root.optString("streamUrl").ifBlank {
                    root.optString("audioUrl").ifBlank { root.optString("url") }
                }
                if (directUrl.startsWith("http") && isLikelyAudioUrl(directUrl)) {
                    items.add(root)
                }
                listOf("results", "tracks", "items", "songs", "data", "streams").forEach { key ->
                    val arr = root.optJSONArray(key)
                    if (arr != null) {
                        for (i in 0 until minOf(arr.length(), 10)) {
                            arr.optJSONObject(i)?.let(items::add)
                        }
                    } else {
                        root.optJSONObject(key)?.let { nested ->
                            val nestedArr = nested.optJSONArray("results")
                                ?: nested.optJSONArray("tracks")
                                ?: nested.optJSONArray("items")
                                ?: nested.optJSONArray("songs")
                            if (nestedArr != null) {
                                for (i in 0 until minOf(nestedArr.length(), 10)) {
                                    nestedArr.optJSONObject(i)?.let(items::add)
                                }
                            } else {
                                items.add(nested)
                            }
                        }
                    }
                }
            }
        }

        var best: ResolvedAudioStream? = null
        for (obj in items) {
            val streamUrl = extractBestStreamUrl(obj) ?: continue
            val candTitle = obj.optString("title").ifBlank { obj.optString("name", query.title) }
            val candArtist = obj.optString("artist").ifBlank {
                obj.optString("artists").ifBlank { obj.optString("author", query.artist) }
            }
            val rawDur = obj.optLong("duration", 0L)
            val durSec = if (rawDur > 10_000L) rawDur / 1000L else rawDur
            val score = BounzeMultiSourceAudioResolver.scoreAndVerifyCandidate(
                query = query,
                candidateTitle = candTitle,
                candidateArtist = candArtist,
                candidateDurationSec = durSec
            )
            if (score < 78) continue

            val bitrate = obj.optInt("bitrate", 0).let { b ->
                when {
                    b > 10_000 -> b / 1000
                    b > 0 -> b
                    streamUrl.contains("flac", ignoreCase = true) -> 999
                    else -> 320
                }
            }
            val isFlac = streamUrl.contains(".flac", ignoreCase = true) ||
                obj.optString("codec").contains("flac", ignoreCase = true)
            val cand = ResolvedAudioStream(
                streamUrl = streamUrl,
                providerName = "BOUNZE Native ($sourceTag)",
                matchedTitle = candTitle,
                matchedArtist = candArtist,
                durationSec = if (durSec > 0L) durSec else query.expectedDurationSec,
                bitrateKbps = bitrate,
                mimeType = if (isFlac) "audio/flac" else "audio/mp4",
                headers = headers,
                matchScore = score,
                sampleRateHz = if (isFlac) 48000 else 44100,
                bitDepth = if (isFlac) 24 else 16,
                codecLabel = if (isFlac) "FLAC" else "AAC"
            )
            if (best == null || BounzeHiResLosslessResolver.fidelityRank(cand) > BounzeHiResLosslessResolver.fidelityRank(best)) {
                best = cand
            }
        }
        return best
    }

    private fun parseJioSaavnMirrorResponse(body: String, query: AudioResolutionQuery): ResolvedAudioStream? {
        var best: ResolvedAudioStream? = null
        runCatching {
            val root = JSONObject(body)
            val results = root.optJSONObject("data")?.optJSONArray("results")
                ?: root.optJSONArray("results")
                ?: return null
            for (i in 0 until minOf(results.length(), 8)) {
                val item = results.optJSONObject(i) ?: continue
                val title = decodeHtmlEntities(item.optString("name").ifBlank { item.optString("title") })
                val artist = decodeHtmlEntities(
                    item.optJSONObject("artists")?.optJSONArray("primary")?.optJSONObject(0)?.optString("name")
                        ?: item.optString("primaryArtists")
                )
                val durSec = item.optLong("duration", 0L)
                val score = BounzeMultiSourceAudioResolver.scoreAndVerifyCandidate(
                    query = query,
                    candidateTitle = title,
                    candidateArtist = artist,
                    candidateDurationSec = durSec
                )
                if (score < 78) continue

                val dlArr = item.optJSONArray("downloadUrl") ?: continue
                var bestUrl = ""
                var bestKbps = 0
                for (j in 0 until dlArr.length()) {
                    val dlObj = dlArr.optJSONObject(j) ?: continue
                    val u = dlObj.optString("url").ifBlank { dlObj.optString("link") }
                    val q = dlObj.optString("quality").filter { it.isDigit() }.toIntOrNull() ?: 128
                    if (u.startsWith("http") && q >= bestKbps) {
                        bestUrl = u
                        bestKbps = q
                    }
                }
                if (bestUrl.isBlank()) continue
                val cand = ResolvedAudioStream(
                    streamUrl = bestUrl,
                    providerName = "JioSaavn",
                    matchedTitle = title,
                    matchedArtist = artist,
                    durationSec = durSec,
                    bitrateKbps = bestKbps.coerceAtLeast(160),
                    mimeType = "audio/mp4",
                    headers = mapOf("User-Agent" to BROWSER_UA),
                    matchScore = score,
                    sampleRateHz = 44100,
                    bitDepth = 16,
                    codecLabel = "AAC"
                )
                if (best == null || cand.matchScore > best.matchScore) best = cand
            }
        }
        return best
    }

    private fun parseJioSaavnOfficialResponse(body: String, query: AudioResolutionQuery): ResolvedAudioStream? {
        var best: ResolvedAudioStream? = null
        runCatching {
            val root = JSONObject(body)
            val results = root.optJSONArray("results") ?: return null
            for (i in 0 until minOf(results.length(), 8)) {
                val item = results.optJSONObject(i) ?: continue
                val title = decodeHtmlEntities(item.optString("title"))
                val moreInfo = item.optJSONObject("more_info")
                val artist = decodeHtmlEntities(
                    moreInfo?.optJSONObject("artistMap")?.optJSONArray("primary_artists")
                        ?.optJSONObject(0)?.optString("name")
                        ?: item.optString("subtitle")
                )
                val durSec = moreInfo?.optString("duration")?.toLongOrNull() ?: 0L
                val score = BounzeMultiSourceAudioResolver.scoreAndVerifyCandidate(
                    query = query,
                    candidateTitle = title,
                    candidateArtist = artist,
                    candidateDurationSec = durSec
                )
                if (score < 78) continue
                val preview = moreInfo?.optString("vlink").orEmpty()
                if (!preview.startsWith("http")) continue
                val cand = ResolvedAudioStream(
                    streamUrl = preview,
                    providerName = "JioSaavn Direct",
                    matchedTitle = title,
                    matchedArtist = artist,
                    durationSec = durSec,
                    bitrateKbps = 160,
                    mimeType = "audio/mp4",
                    headers = mapOf("User-Agent" to BROWSER_UA, "Referer" to "https://www.jiosaavn.com/"),
                    matchScore = score,
                    sampleRateHz = 44100,
                    bitDepth = 16,
                    codecLabel = "AAC"
                )
                if (best == null || cand.matchScore > best.matchScore) best = cand
            }
        }
        return best
    }

    private fun extractBestStreamUrl(obj: JSONObject): String? {
        val directKeys = listOf("streamUrl", "audioUrl", "playUrl", "stream_url", "audio_url", "url", "href")
        for (k in directKeys) {
            val v = obj.optString(k).trim()
            if (v.startsWith("http") && isLikelyAudioUrl(v)) return v
        }
        val streamsArr = obj.optJSONArray("streams") ?: obj.optJSONArray("formats") ?: obj.optJSONArray("downloadUrl")
        if (streamsArr != null) {
            for (i in 0 until streamsArr.length()) {
                val sub = streamsArr.optJSONObject(i) ?: continue
                val u = sub.optString("url").ifBlank { sub.optString("streamUrl").ifBlank { sub.optString("link") } }
                if (u.startsWith("http") && isLikelyAudioUrl(u)) return u
            }
        }
        return null
    }

    private fun isLikelyAudioUrl(url: String): Boolean {
        val low = url.lowercase(Locale.ROOT)
        if (low.endsWith(".jpg") || low.endsWith(".png") || low.endsWith(".webp") || low.endsWith(".svg") || low.endsWith(".html")) {
            return false
        }
        return true
    }

    private fun extractSignatureUrlFromJson(body: String): String? {
        return runCatching {
            val keys = listOf("signatureUrl", "signature_url", "signature", "svgUrl", "pngUrl", "imageUrl", "url")
            if (body.startsWith("{")) {
                val obj = JSONObject(body)
                for (k in keys) {
                    val v = obj.optString(k).trim()
                    if (v.startsWith("http") || v.startsWith("/")) return@runCatching v
                }
                obj.optJSONObject("data")?.let { data ->
                    for (k in keys) {
                        val v = data.optString(k).trim()
                        if (v.startsWith("http") || v.startsWith("/")) return@runCatching v
                    }
                }
            } else {
                val arr = JSONArray(body)
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    for (k in keys) {
                        val v = item.optString(k).trim()
                        if (v.startsWith("http") || v.startsWith("/")) return@runCatching v
                    }
                }
            }
            null
        }.getOrNull()
    }

    private fun extractCdataTag(xml: String, tag: String): String? {
        val match = Regex("<$tag><!\\[CDATA\\[(.*?)]]></$tag>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(xml)
            ?: Regex("<$tag>(.*?)</$tag>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)).find(xml)
        return match?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
    }

    private fun decodeHtmlEntities(raw: String): String =
        raw.replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#039;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .trim()

    private fun enc(raw: String): String = URLEncoder.encode(raw, "UTF-8")

    private data class HttpMetaResponse(val contentType: String, val body: String)

    private fun httpGetWithMeta(
        urlStr: String,
        headers: Map<String, String> = mapOf("User-Agent" to BROWSER_UA),
        timeoutMs: Int = 5_000
    ): HttpMetaResponse? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                instanceFollowRedirects = true
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
            }
            val code = conn.responseCode
            if (code !in 200..299) return null
            val contentType = conn.contentType.orEmpty()
            if (contentType.startsWith("image/", ignoreCase = true)) {
                return HttpMetaResponse(contentType, "")
            }
            val text = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
            HttpMetaResponse(contentType, text)
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun httpGet(
        urlStr: String,
        headers: Map<String, String> = mapOf("User-Agent" to BROWSER_UA),
        timeoutMs: Int = 5_000
    ): String? = httpGetWithMeta(urlStr, headers, timeoutMs)?.body
}
