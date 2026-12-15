package com.example.orng.online

import android.media.MediaCodecList
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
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
 * Maximum-Fidelity Streaming Resolver for BOUNZE!:
 * Targets the absolute highest verified audio stream tier available for any song:
 *   1. Dolby Atmos (E-AC-3 JOC / AC-4, when supported by the device decoder)
 *   2. Hi-Res Lossless FLAC (24-bit / 96 kHz - 192 kHz)
 *   3. Studio Lossless FLAC (24-bit / 48 kHz or 16-bit / 44.1 kHz)
 *   4. Bilibili Hi-Res FLAC (codec 30251) & Dolby Atmos (codec 30250)
 * Every candidate is strictly verified by title/artist/duration match AND HTTP 200/206 audio check.
 */
object BounzeHiResLosslessResolver {

    private const val BROWSER_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    private const val CACHE_TTL_MS = 35L * 60L * 1000L
    private const val NEGATIVE_TTL_MS = 5L * 60L * 1000L

    private data class CacheEntry(val stream: ResolvedAudioStream?, val expiresAt: Long)

    private val cache = ConcurrentHashMap<String, CacheEntry>()

    // Verified community Hi-Res FLAC / Atmos catalog relays (probed in parallel with tight timeouts)
    private val hifiApiMirrors = listOf(
        "https://tidal.401658.xyz",
        "https://triton.squid.wtf",
        "https://wolf.qqdl.site",
        "https://maus.qqdl.site"
    )

    val deviceSupportsDolbyAtmos: Boolean by lazy {
        runCatching {
            val list = MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos
            list.any { info ->
                !info.isEncoder && info.supportedTypes.any { mime ->
                    mime.equals("audio/eac3-joc", ignoreCase = true) ||
                        mime.equals("audio/eac3", ignoreCase = true) ||
                        mime.equals("audio/ac4", ignoreCase = true)
                }
            }
        }.getOrDefault(false)
    }

    val deviceSupportsFlac: Boolean by lazy {
        runCatching {
            val list = MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos
            list.any { info ->
                !info.isEncoder && info.supportedTypes.any { it.equals("audio/flac", ignoreCase = true) }
            }
        }.getOrDefault(true)
    }

    fun fidelityRank(stream: ResolvedAudioStream): Int {
        val codec = stream.codecLabel.uppercase(Locale.US)
        val mime = stream.mimeType.lowercase(Locale.US)
        val isAtmos = stream.isDolbyAtmos || codec.contains("ATMOS") || mime.contains("eac3-joc") || mime.contains("ac4")
        val isFlac = codec.contains("FLAC") || codec.contains("ALAC") || codec.contains("WAV") || mime.contains("flac")
        return when {
            isFlac && (stream.bitDepth >= 24 || stream.sampleRateHz >= 88200) -> 600 + (stream.sampleRateHz / 1000)
            isAtmos -> 580 + (stream.bitrateKbps / 10)
            isFlac -> 500 + (stream.bitrateKbps / 20)
            codec.contains("E-AC-3") || stream.channels >= 6 -> 420 + (stream.bitrateKbps / 10)
            else -> stream.bitrateKbps.coerceIn(0, 380)
        }
    }

    suspend fun resolveHighestQualityAudio(
        title: String,
        artist: String,
        albumTitle: String? = null,
        expectedDurationSec: Long = 0L,
        timeoutMs: Long = 3_900L
    ): ResolvedAudioStream? = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim()
        val cleanArtist = artist.replace(" - Topic", "", ignoreCase = true).trim()
        if (cleanTitle.isBlank()) return@withContext null

        val key = "${BounzeMultiSourceAudioResolver.compactNorm(cleanArtist)}|${BounzeMultiSourceAudioResolver.compactNorm(cleanTitle)}"
        val now = System.currentTimeMillis()
        cache[key]?.let { entry ->
            if (now < entry.expiresAt) return@withContext entry.stream
        }

        val query = AudioResolutionQuery(
            title = cleanTitle,
            artist = cleanArtist,
            albumTitle = albumTitle,
            expectedDurationSec = expectedDurationSec
        )

        val winner = withTimeoutOrNull(timeoutMs) {
            coroutineScope {
                val hifiJob = async { runCatching { resolveFromHifiLosslessMirrors(query) }.getOrNull() }
                val biliHiResJob = async { runCatching { resolveFromBilibiliHiResOrAtmos(query) }.getOrNull() }
                val candidates = listOfNotNull(hifiJob.await(), biliHiResJob.await())
                candidates.maxByOrNull { fidelityRank(it) }
            }
        }

        if (cache.size > 160) cache.clear()
        cache[key] = CacheEntry(
            stream = winner,
            expiresAt = now + if (winner != null) CACHE_TTL_MS else NEGATIVE_TTL_MS
        )
        winner
    }

    private suspend fun resolveFromHifiLosslessMirrors(query: AudioResolutionQuery): ResolvedAudioStream? = coroutineScope {
        val searchTerm = "${query.artist} ${query.title}".trim()
        if (searchTerm.isBlank()) return@coroutineScope null
        val jobs = hifiApiMirrors.map { base ->
            async { runCatching { resolveFromSingleHifiMirror(base, searchTerm, query) }.getOrNull() }
        }
        jobs.mapNotNull { it.await() }.maxByOrNull { fidelityRank(it) }
    }

    private fun resolveFromSingleHifiMirror(base: String, searchTerm: String, query: AudioResolutionQuery): ResolvedAudioStream? {
        run {
            val searchJson = httpGetJson("$base/search/?s=${enc(searchTerm)}", timeoutMs = 1_500) ?: return null
            val items = extractTrackArray(searchJson) ?: return null

            var bestId = ""
            var bestTitle = ""
            var bestArtist = ""
            var bestDur = 0L
            var bestScore = 0
            var bestModes = emptySet<String>()

            for (i in 0 until minOf(items.length(), 10)) {
                val obj = items.optJSONObject(i) ?: continue
                val tTitle = obj.optString("title").trim()
                val tId = obj.optString("id").trim()
                if (tId.isBlank() || tTitle.isBlank()) continue

                val artName = obj.optJSONObject("artist")?.optString("name")?.trim().orEmpty()
                    .ifBlank {
                        val arr = obj.optJSONArray("artists")
                        if (arr != null && arr.length() > 0) {
                            (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.optString("name") }.joinToString(", ")
                        } else ""
                    }
                val dur = obj.optLong("duration", 0L)
                val matchScore = BounzeMultiSourceAudioResolver.scoreAndVerifyCandidate(
                    query = query,
                    candidateTitle = tTitle,
                    candidateArtist = artName,
                    candidateDurationSec = dur
                )
                if (matchScore <= bestScore) continue

                val modesArr = obj.optJSONObject("mediaMetadata")?.optJSONArray("tags")
                    ?: obj.optJSONArray("audioModes")
                val modes = buildSet {
                    if (modesArr != null) {
                        for (k in 0 until modesArr.length()) add(modesArr.optString(k).uppercase(Locale.US))
                    }
                    val aq = obj.optString("audioQuality").uppercase(Locale.US)
                    if (aq.isNotBlank()) add(aq)
                }

                // Prefer tracks tagged HIRES_LOSSLESS / DOLBY_ATMOS / LOSSLESS when scores tie
                val qualityTieBoost = when {
                    modes.any { it.contains("HIRES") || it.contains("HI_RES") } -> 6
                    modes.any { it.contains("DOLBY_ATMOS") } && deviceSupportsDolbyAtmos -> 5
                    modes.any { it.contains("LOSSLESS") } -> 3
                    else -> 0
                }
                if (matchScore + qualityTieBoost > bestScore) {
                    bestScore = matchScore + qualityTieBoost
                    bestId = tId
                    bestTitle = tTitle
                    bestArtist = artName.ifBlank { query.artist }
                    bestDur = dur
                    bestModes = modes
                }
            }

            if (bestId.isBlank() || bestScore < 72) return null

            // Request the highest possible quality tier in strict descending order
            val tiers = buildList {
                add("HI_RES_LOSSLESS")
                if (deviceSupportsDolbyAtmos && bestModes.any { it.contains("ATMOS") }) {
                    add("DOLBY_ATMOS")
                }
                add("LOSSLESS")
            }

            for (tier in tiers) {
                val trackResp = httpGetJson("$base/track/?id=${enc(bestId)}&quality=$tier", timeoutMs = 1_700)
                    ?: continue
                val extracted = extractDirectPlayableStream(trackResp, tier) ?: continue
                if (!verifyPlayableFullAudio(extracted.url, mapOf("User-Agent" to BROWSER_UA))) continue

                val isAtmos = extracted.isAtmos || tier == "DOLBY_ATMOS"
                val isFlac = extracted.mime.contains("flac", true) || extracted.codec.equals("FLAC", true)
                val bitDepth = when {
                    extracted.bitDepth > 0 -> extracted.bitDepth
                    tier == "HI_RES_LOSSLESS" -> 24
                    isFlac -> 16
                    else -> 24
                }
                val sampleRate = when {
                    extracted.sampleRateHz > 0 -> extracted.sampleRateHz
                    tier == "HI_RES_LOSSLESS" -> 96000
                    isFlac -> 44100
                    else -> 48000
                }
                val estBitrate = when {
                    extracted.bitrateKbps > 0 -> extracted.bitrateKbps
                    isAtmos -> 768
                    isFlac && bitDepth >= 24 && sampleRate >= 96000 -> 3100
                    isFlac && bitDepth >= 24 -> 1750
                    isFlac -> 960
                    else -> 320
                }
                val label = when {
                    isAtmos -> "DOLBY ATMOS"
                    isFlac -> "FLAC"
                    else -> extracted.codec.ifBlank { "HI-RES" }
                }

                return ResolvedAudioStream(
                    streamUrl = extracted.url,
                    providerName = if (isAtmos) "Dolby Atmos Master" else if (bitDepth >= 24) "Hi-Res Lossless" else "Lossless FLAC",
                    matchedTitle = bestTitle,
                    matchedArtist = bestArtist,
                    durationSec = bestDur.takeIf { it > 0L } ?: query.expectedDurationSec,
                    bitrateKbps = estBitrate,
                    mimeType = extracted.mime,
                    headers = mapOf("User-Agent" to BROWSER_UA),
                    matchScore = bestScore.coerceAtMost(100),
                    sampleRateHz = sampleRate,
                    bitDepth = bitDepth,
                    channels = if (isAtmos) 6 else 2,
                    codecLabel = label,
                    isDolbyAtmos = isAtmos
                )
            }
        }
        return null
    }

    private data class ExtractedTierStream(
        val url: String,
        val mime: String,
        val codec: String,
        val bitDepth: Int,
        val sampleRateHz: Int,
        val bitrateKbps: Int,
        val isAtmos: Boolean
    )

    private fun extractTrackArray(root: JSONObject): JSONArray? {
        root.optJSONObject("data")?.optJSONArray("items")?.let { return it }
        root.optJSONObject("tracks")?.optJSONArray("items")?.let { return it }
        root.optJSONArray("items")?.let { return it }
        root.optJSONArray("data")?.let { return it }
        return null
    }

    private fun extractDirectPlayableStream(root: JSONObject, tier: String): ExtractedTierStream? {
        val dataObj = root.optJSONObject("data") ?: root
        val bitDepth = dataObj.optInt("bitDepth", 0)
        val sampleRate = dataObj.optInt("sampleRate", 0)

        // Case 1: Direct OriginalTrackUrl / url field
        val directUrl = dataObj.optString("OriginalTrackUrl")
            .ifBlank { dataObj.optString("originalTrackUrl") }
            .ifBlank { dataObj.optString("url") }
            .trim()
        if (directUrl.startsWith("http")) {
            val isFlac = directUrl.contains(".flac", true) || tier.contains("LOSSLESS")
            val isAtmos = tier == "DOLBY_ATMOS" || directUrl.contains("atmos", true)
            return ExtractedTierStream(
                url = directUrl,
                mime = if (isAtmos) "audio/eac3-joc" else if (isFlac) "audio/flac" else "audio/mp4",
                codec = if (isAtmos) "DOLBY ATMOS" else if (isFlac) "FLAC" else "AAC",
                bitDepth = bitDepth,
                sampleRateHz = sampleRate,
                bitrateKbps = 0,
                isAtmos = isAtmos
            )
        }

        // Case 2: Base64-encoded JSON manifest (`application/vnd.tidal.bts`)
        val manifestB64 = dataObj.optString("manifest").trim()
        val manifestMime = dataObj.optString("manifestMimeType").lowercase(Locale.US)
        if (manifestB64.isNotBlank() && !manifestMime.contains("dash")) {
            val decoded = runCatching {
                String(Base64.decode(manifestB64, Base64.DEFAULT), Charsets.UTF_8)
            }.getOrNull().orEmpty()
            if (decoded.trimStart().startsWith("{")) {
                val mObj = runCatching { JSONObject(decoded) }.getOrNull() ?: return null
                val urls = mObj.optJSONArray("urls")
                val u = urls?.optString(0)?.trim().orEmpty()
                if (u.startsWith("http")) {
                    val mime = mObj.optString("mimeType").ifBlank { "audio/flac" }.lowercase(Locale.US)
                    val codecs = mObj.optString("codecs").lowercase(Locale.US)
                    val isAtmos = codecs.contains("ec-3") || codecs.contains("ac-4") || mime.contains("eac3") || tier == "DOLBY_ATMOS"
                    val isFlac = codecs.contains("flac") || mime.contains("flac")
                    return ExtractedTierStream(
                        url = u,
                        mime = if (isAtmos) "audio/eac3-joc" else mime,
                        codec = when {
                            isAtmos -> "DOLBY ATMOS"
                            isFlac -> "FLAC"
                            codecs.contains("alac") -> "ALAC"
                            else -> "AAC"
                        },
                        bitDepth = bitDepth,
                        sampleRateHz = sampleRate,
                        bitrateKbps = 0,
                        isAtmos = isAtmos
                    )
                }
            }
        }
        return null
    }

    /**
     * Checks Bilibili DASH with `fnval=4048` which unlocks true Hi-Res FLAC (codec 30251)
     * and Dolby Atmos (codec 30250) streams when uploaded in master quality.
     */
    private fun resolveFromBilibiliHiResOrAtmos(query: AudioResolutionQuery): ResolvedAudioStream? {
        val searchTerm = "${query.artist} ${query.title}".trim()
        val biliHeaders = mapOf(
            "User-Agent" to BROWSER_UA,
            "Referer" to "https://www.bilibili.com/",
            "Origin" to "https://www.bilibili.com"
        )
        val searchObj = httpGetJson(
            "https://api.bilibili.com/x/web-interface/search/type?search_type=video&keyword=${enc(searchTerm)}&page=1",
            headers = biliHeaders,
            timeoutMs = 2_200
        ) ?: return null
        val results = searchObj.optJSONObject("data")?.optJSONArray("result") ?: return null

        var bestBvid = ""
        var bestTitle = ""
        var bestAuthor = ""
        var bestDur = 0L
        var bestScore = 0

        for (i in 0 until minOf(results.length(), 8)) {
            val r = results.optJSONObject(i) ?: continue
            val bvid = r.optString("bvid").trim()
            val rawTitle = r.optString("title").replace(Regex("<[^>]+>"), "").trim()
            val author = r.optString("author").trim()
            if (bvid.isBlank() || rawTitle.isBlank()) continue
            val durParts = r.optString("duration").split(":").mapNotNull { it.toLongOrNull() }
            val durSec = when (durParts.size) {
                2 -> durParts[0] * 60L + durParts[1]
                3 -> durParts[0] * 3600L + durParts[1] * 60L + durParts[2]
                else -> 0L
            }
            val score = BounzeMultiSourceAudioResolver.scoreAndVerifyCandidate(query, rawTitle, author, durSec)
            if (score > bestScore) {
                bestScore = score
                bestBvid = bvid
                bestTitle = rawTitle
                bestAuthor = author
                bestDur = durSec
            }
        }
        if (bestBvid.isBlank() || bestScore < 76) return null

        val viewObj = httpGetJson("https://api.bilibili.com/x/web-interface/view?bvid=${enc(bestBvid)}", headers = biliHeaders, timeoutMs = 1_800)
            ?: return null
        val cid = viewObj.optJSONObject("data")?.optLong("cid", 0L) ?: 0L
        if (cid <= 0L) return null

        // fnval=4048 enables DASH + Hi-Res FLAC (30251) + Dolby Atmos (30250)
        val playObj = httpGetJson(
            "https://api.bilibili.com/x/player/playurl?bvid=${enc(bestBvid)}&cid=$cid&fnval=4048&fourk=1",
            headers = biliHeaders,
            timeoutMs = 2_000
        ) ?: return null
        val dash = playObj.optJSONObject("data")?.optJSONObject("dash") ?: return null

        // 1. True Hi-Res FLAC (id 30251)
        val flacAudio = dash.optJSONObject("flac")?.optJSONObject("audio")
        if (flacAudio != null && deviceSupportsFlac) {
            val url = flacAudio.optString("baseUrl").ifBlank { flacAudio.optString("base_url") }.trim()
            val bw = (flacAudio.optInt("bandwidth", 0) / 1000).coerceAtLeast(1400)
            if (url.startsWith("http") && verifyPlayableFullAudio(url, biliHeaders)) {
                return ResolvedAudioStream(
                    streamUrl = url,
                    providerName = "Hi-Res FLAC",
                    matchedTitle = bestTitle,
                    matchedArtist = bestAuthor.ifBlank { query.artist },
                    durationSec = bestDur.takeIf { it > 0L } ?: query.expectedDurationSec,
                    bitrateKbps = bw,
                    mimeType = "audio/flac",
                    headers = biliHeaders,
                    matchScore = bestScore,
                    sampleRateHz = 96000,
                    bitDepth = 24,
                    channels = 2,
                    codecLabel = "FLAC",
                    isDolbyAtmos = false
                )
            }
        }

        // 2. Dolby Atmos (id 30250)
        val dolbyArr = dash.optJSONObject("dolby")?.optJSONArray("audio")
        if (dolbyArr != null && dolbyArr.length() > 0 && deviceSupportsDolbyAtmos) {
            val dObj = dolbyArr.optJSONObject(0)
            val url = dObj?.optString("baseUrl").orEmpty().ifBlank { dObj?.optString("base_url").orEmpty() }.trim()
            val bw = ((dObj?.optInt("bandwidth", 0) ?: 0) / 1000).coerceAtLeast(448)
            if (url.startsWith("http") && verifyPlayableFullAudio(url, biliHeaders)) {
                return ResolvedAudioStream(
                    streamUrl = url,
                    providerName = "Dolby Atmos",
                    matchedTitle = bestTitle,
                    matchedArtist = bestAuthor.ifBlank { query.artist },
                    durationSec = bestDur.takeIf { it > 0L } ?: query.expectedDurationSec,
                    bitrateKbps = bw,
                    mimeType = "audio/eac3-joc",
                    headers = biliHeaders,
                    matchScore = bestScore,
                    sampleRateHz = 48000,
                    bitDepth = 24,
                    channels = 6,
                    codecLabel = "DOLBY ATMOS",
                    isDolbyAtmos = true
                )
            }
        }
        return null
    }

    private fun verifyPlayableFullAudio(urlStr: String, headers: Map<String, String>): Boolean {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 2_000
                readTimeout = 2_200
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
                setRequestProperty("Range", "bytes=0-1023")
            }
            val code = conn.responseCode
            if (code !in 200..299) return false
            val ct = conn.contentType.orEmpty().lowercase(Locale.US)
            if (ct.contains("text/html") || ct.contains("application/json") || ct.contains("text/plain")) return false
            // Verify full track size (reject tiny error responses or 30s preview clips < 450KB)
            val cr = conn.getHeaderField("Content-Range").orEmpty()
            val totalBytes = if (cr.contains("/")) {
                cr.substringAfter("/").trim().toLongOrNull() ?: conn.contentLengthLong
            } else {
                conn.contentLengthLong
            }
            if (totalBytes in 1L..450_000L) return false
            true
        } catch (_: Exception) {
            false
        } finally {
            conn?.disconnect()
        }
    }

    private fun httpGetJson(
        urlStr: String,
        headers: Map<String, String> = mapOf("User-Agent" to BROWSER_UA),
        timeoutMs: Int = 2_200
    ): JSONObject? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = timeoutMs
                readTimeout = timeoutMs + 400
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode in 200..299) {
                val body = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                JSONObject(body)
            } else null
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")
}
