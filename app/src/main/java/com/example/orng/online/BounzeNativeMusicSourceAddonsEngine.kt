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

    /**
     * Resolves an authentic transparent artist signature from https://artistsignature.velixir.run.
     */
    fun resolveArtistSignatureUrl(artistName: String): String? {
        val clean = artistName.trim()
        if (clean.isBlank()) return null
        val cacheKey = clean.lowercase(Locale.ROOT)
        signatureCache[cacheKey]?.let { cached ->
            return cached.takeIf { it.isNotBlank() }
        }

        val encoded = enc(clean)
        val probeUrls = listOf(
            "$SIGNATURE_API_BASE/v1/signatures?artist=$encoded",
            "$SIGNATURE_API_BASE/api/signature?artist=$encoded",
            "$SIGNATURE_API_BASE/api/artist?name=$encoded",
            "$SIGNATURE_API_BASE/signature?artist=$encoded",
            "$SIGNATURE_API_BASE/v1/signature?q=$encoded"
        )

        for (probeUrl in probeUrls) {
            val response = httpGetWithMeta(probeUrl, timeoutMs = 4_500) ?: continue
            val contentType = response.contentType.lowercase(Locale.ROOT)
            if (contentType.contains("image/png") || contentType.contains("image/svg") || contentType.contains("image/webp")) {
                signatureCache[cacheKey] = probeUrl
                return probeUrl
            }
            val body = response.body.trim()
            if (body.startsWith("<svg", ignoreCase = true)) {
                signatureCache[cacheKey] = probeUrl
                return probeUrl
            }
            if (body.startsWith("{") || body.startsWith("[")) {
                val ranked = BounzeUnifiedCanvasAndSignatureEngine.parseSignatureResponse(body, SIGNATURE_BASE_FALLBACK)
                if (ranked != null && ranked.imageUrl.startsWith("http")) {
                    signatureCache[cacheKey] = ranked.imageUrl
                    return ranked.imageUrl
                }
                val extracted = extractSignatureUrlFromJson(body)
                if (!extracted.isNullOrBlank()) {
                    val normalized = if (extracted.startsWith("/")) "$SIGNATURE_API_BASE$extracted" else extracted
                    signatureCache[cacheKey] = normalized
                    return normalized
                }
            }
        }

        signatureCache[cacheKey] = ""
        return null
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

    private fun resolveFromAddonEndpoint(
        endpoint: NativeAddonEndpoint,
        query: AudioResolutionQuery
    ): ResolvedAudioStream? {
        val base = endpoint.baseUrl.trimEnd('/')
        val searchTerm = "${query.artist} ${query.title}".trim()
        val encodedQ = enc(searchTerm)
        val encodedTitle = enc(query.title)
        val encodedArtist = enc(query.artist)
        val isrcPart = query.isrc?.takeIf { it.isNotBlank() }?.let { "&isrc=${enc(it)}" }.orEmpty()

        val probeUrls = listOf(
            "$base/search?q=$encodedQ&title=$encodedTitle&artist=$encodedArtist$isrcPart",
            "$base/resolve?title=$encodedTitle&artist=$encodedArtist$isrcPart",
            "$base/api/search?q=$encodedQ"
        )

        val headers = mapOf(
            "User-Agent" to BROWSER_UA,
            "Accept" to "application/json, */*"
        )

        for (probeUrl in probeUrls) {
            val body = httpGet(probeUrl, headers = headers, timeoutMs = 4_200) ?: continue
            val trimmed = body.trim()
            if (!trimmed.startsWith("{") && !trimmed.startsWith("[")) continue
            val hit = parseGenericAddonAudioJson(trimmed, endpoint.id, query, headers)
            if (hit != null) return hit
        }
        return null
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
