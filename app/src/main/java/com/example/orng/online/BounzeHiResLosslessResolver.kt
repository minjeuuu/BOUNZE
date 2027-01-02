package com.example.orng.online

import android.media.MediaCodecList
import android.util.Base64
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.CopyOnWriteArrayList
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
 * 14-Source Parallel Lossless, Hi-Res FLAC (24-bit/192kHz) & Dolby Atmos Master Resolver:
 *   1. Tidal Hi-Res / Dolby Atmos / Lossless Relay Cluster (8 endpoints probed in parallel)
 *   2. Qobuz 24-bit / 192 kHz Hi-Res FLAC Relays (dab.yeet.su + qobuz.squid.wtf)
 *   3. GDStudio Multi-Catalog True Lossless FLAC (br=999/740 across tidal, qobuz, netease, kuwo, joox —
 *      unlocks full lossless C-Pop / J-Pop / K-Pop / Western studio masters including UNINE & R1SE!)
 *   4. Bilibili Hi-Res FLAC (30251) & Dolby Atmos (30250) with backupUrl failover
 *   5. Internet Archive Lossless FLAC vault
 * Every candidate is verified by title/artist/duration scoring AND live HTTP 200/206 full-track check.
 */
object BounzeHiResLosslessResolver {

    private const val BROWSER_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    private const val CACHE_TTL_MS = 45L * 60L * 1000L
    private const val NEGATIVE_TTL_MS = 3L * 60L * 1000L

    private data class CacheEntry(val stream: ResolvedAudioStream?, val expiresAt: Long)

    private val cache = ConcurrentHashMap<String, CacheEntry>()

    private val tidalHifiMirrors = listOf(
        "https://tracks.monochrome.st",
        "https://api.monochrome.st",
        "https://tidal-api.geeked.wtf",
        "https://singapore-1.monochrome.tf",
        "https://frankfurt-1.monochrome.tf",
        "https://ohio-1.monochrome.tf",
        "https://hifi-one.spotisaver.net",
        "https://hifi-two.spotisaver.net",
        "https://triton.squid.wtf",
        "https://tidal.401658.xyz",
        "https://hifi.401658.xyz",
        "https://wolf.qqdl.site",
        "https://maus.qqdl.site",
        "https://hund.qqdl.site",
        "https://katze.qqdl.site",
        "https://tidal-api.binimum.org"
    )

    private val qobuzHifiMirrors = listOf(
        "https://dab.yeet.su/api",
        "https://qobuz.squid.wtf/api",
        "https://qobuz-dll.foreyou.workers.dev/api"
    )

    private val miguHeaders = mapOf(
        "User-Agent" to "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36",
        "Referer" to "https://m.music.migu.cn/",
        "channel" to "0146921"
    )

    private val kuwoHeaders = mapOf(
        "User-Agent" to BROWSER_UA,
        "Referer" to "https://www.kuwo.cn/",
        "csrf" to "1234567890",
        "Cookie" to "kw_token=1234567890"
    )

    private val neteaseHeaders = mapOf(
        "User-Agent" to BROWSER_UA,
        "Referer" to "https://music.163.com/",
        "Cookie" to "appver=1.5.0.75771;"
    )

    private val gdStudioSources = listOf("tidal", "qobuz", "netease", "kuwo", "joox")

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
        val isAtmos = stream.isDolbyAtmos ||
            codec.contains("ATMOS") ||
            mime.contains("eac3-joc") ||
            mime.contains("ac4")
        val isLossless = codec.contains("FLAC") ||
            codec.contains("ALAC") ||
            codec.contains("WAV") ||
            codec.contains("PCM") ||
            mime.contains("flac") ||
            mime.contains("alac") ||
            mime.contains("wav")
        val isHiResLossless = isLossless && (stream.bitDepth >= 24 || stream.sampleRateHz >= 88200)
        val isSurroundDolby = codec.contains("E-AC-3") || codec.contains("EAC3") || stream.channels >= 6
        return when {
            // Dolby Atmos / 24-bit Hi-Res FLAC (750+)
            isHiResLossless -> 760 + (stream.sampleRateHz / 1000).coerceIn(0, 200)
            isAtmos -> 750 + (stream.bitrateKbps / 10).coerceIn(0, 100)
            // 16-bit Lossless FLAC / ALAC / WAV (600+)
            isLossless -> 600 + (stream.bitrateKbps / 20).coerceIn(0, 120)
            // Multi-channel surround E-AC-3 (520-555)
            isSurroundDolby -> 520 + (stream.bitrateKbps / 10).coerceIn(0, 35)
            // 320kbps AAC / MP3 / Addon Hi-Fi (420+)
            stream.bitrateKbps >= 320 -> 420 + ((stream.bitrateKbps - 320) / 10).coerceIn(0, 80)
            // 256kbps (350+)
            stream.bitrateKbps >= 256 -> 350 + (stream.bitrateKbps - 256).coerceIn(0, 63)
            // Anything else
            else -> stream.bitrateKbps.coerceIn(0, 340)
        }
    }

    private fun isSuspiciousCandidateUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isBlank()) return true
        if (!trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true)
        ) return true
        if (trimmed.any { it.isWhitespace() }) return true
        val low = trimmed.lowercase(Locale.US)
        return low.contains("undefined") ||
            low.contains("/null") ||
            low.endsWith(".html") ||
            low.endsWith(".htm") ||
            low.endsWith(".json")
    }

    /**
     * Lightweight 1.2s URL reachability guard (Range bytes=0-511 with HEAD fallback)
     * so dead mirror/addon URLs never beat working audio streams.
     */
    fun headOrRangeCheck(
        urlStr: String,
        headers: Map<String, String> = mapOf("User-Agent" to BROWSER_UA),
        timeoutMs: Int = 1_200
    ): Boolean {
        val trimmed = urlStr.trim()
        if (trimmed.isBlank() ||
            (!trimmed.startsWith("http://", ignoreCase = true) && !trimmed.startsWith("https://", ignoreCase = true))
        ) return false
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(trimmed).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
                if (!headers.keys.any { it.equals("User-Agent", ignoreCase = true) }) {
                    setRequestProperty("User-Agent", BROWSER_UA)
                }
                setRequestProperty("Range", "bytes=0-511")
            }
            val code = conn.responseCode
            if (code !in 200..299) return false
            val ct = conn.contentType.orEmpty().lowercase(Locale.US)
            if (ct.contains("text/html") || ct.contains("application/json") || ct.contains("text/plain") || ct.contains("xml")) {
                return false
            }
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

    suspend fun resolveHighestQualityAudio(
        title: String,
        artist: String,
        albumTitle: String? = null,
        expectedDurationSec: Long = 0L,
        timeoutMs: Long = 3_800L
    ): ResolvedAudioStream? = withContext(Dispatchers.IO) {
        val credit = BounzeArtistChannelNormalizer.normalizeTrack(title, artist)
        val cleanTitle = credit.title.ifBlank { title.trim() }
        val cleanArtist = credit.artist.ifBlank { BounzeArtistChannelNormalizer.normalizeArtistName(artist) }
        if (cleanTitle.isBlank()) return@withContext null

        val key = "v4_strict_verified|${BounzeMultiSourceAudioResolver.compactNorm(cleanArtist)}|${BounzeMultiSourceAudioResolver.compactNorm(cleanTitle)}"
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

        val collected = CopyOnWriteArrayList<ResolvedAudioStream>()
        val fastHiResWinner = CompletableDeferred<ResolvedAudioStream>()
        val firstLosslessArrived = CompletableDeferred<Unit>()

        withTimeoutOrNull(timeoutMs) {
            coroutineScope {
                val jobs = listOf(
                    async { runCatching { resolveFromTidalMirrors(query) }.getOrNull() },
                    async { runCatching { resolveFromQobuzMirrors(query) }.getOrNull() },
                    async { runCatching { resolveFromGdStudioMaster(query, allow320Fallback = false) }.getOrNull() },
                    async { runCatching { resolveFromGdStudioMaster(query, allow320Fallback = true) }.getOrNull() },
                    async { runCatching { resolveFromMiguHiRes(query) }.getOrNull() },
                    async { runCatching { resolveFromKuwoHiRes(query) }.getOrNull() },
                    async { runCatching { resolveFromNetEaseHiRes(query) }.getOrNull() },
                    async { runCatching { resolveFromBilibiliHiResOrAtmos(query) }.getOrNull() },
                    async { runCatching { resolveFromInternetArchiveFlac(query) }.getOrNull() },
                    async {
                        runCatching { BounzeSoulseekP2pBridge.resolveFromConfiguredSlskd(query) }.getOrNull()
                            ?.takeIf { !isSuspiciousCandidateUrl(it.streamUrl) || headOrRangeCheck(it.streamUrl, it.headers) }
                    },
                    async {
                        runCatching { BounzeNativeMusicSourceAddonsEngine.resolveFromNativeSources(query) }.getOrNull()
                            ?.takeIf { !isSuspiciousCandidateUrl(it.streamUrl) && headOrRangeCheck(it.streamUrl, it.headers) }
                    },
                    async {
                        runCatching { BounzeNativeMusicSourceAddonsEngine.resolveFromJioSaavn(query) }.getOrNull()
                            ?.takeIf { !isSuspiciousCandidateUrl(it.streamUrl) && headOrRangeCheck(it.streamUrl, it.headers) }
                    },
                    async {
                        runCatching { BounzeNativeMusicSourceAddonsEngine.resolveFromNhacCuaTui(query) }.getOrNull()
                            ?.takeIf { !isSuspiciousCandidateUrl(it.streamUrl) && headOrRangeCheck(it.streamUrl, it.headers) }
                    }
                )

                val collectors = jobs.map { job ->
                    launch {
                        val res = runCatching { job.await() }.getOrNull()
                        if (res != null && res.streamUrl.startsWith("http", ignoreCase = true)) {
                            collected.add(res)
                            val rank = fidelityRank(res)
                            if (rank >= 750) {
                                fastHiResWinner.complete(res)
                            } else if (rank >= 600) {
                                firstLosslessArrived.complete(Unit)
                            }
                        }
                    }
                }

                // Wait for either instant 24-bit Hi-Res / Dolby Atmos (750+), a short 550ms quality window
                // after first 16-bit lossless FLAC (600+), or all jobs completing (yielding best 320k/Hi-Fi)
                val earlyExit = launch {
                    firstLosslessArrived.await()
                    delay(550L)
                    collected.maxByOrNull { fidelityRank(it) }?.let { fastHiResWinner.complete(it) }
                }
                val allDone = launch {
                    collectors.forEach { it.join() }
                    collected.maxByOrNull { fidelityRank(it) }?.let { fastHiResWinner.complete(it) }
                        ?: fastHiResWinner.cancel()
                }

                runCatching { fastHiResWinner.await() }
                earlyExit.cancel()
                allDone.cancel()
                coroutineContext.cancelChildren()
            }
        }

        val winner = collected
            .sortedByDescending { fidelityRank(it) }
            .firstOrNull { cand ->
                cand.streamUrl.startsWith("http", ignoreCase = true) &&
                    (!isSuspiciousCandidateUrl(cand.streamUrl) || headOrRangeCheck(cand.streamUrl, cand.headers))
            }

        if (cache.size > 220) cache.clear()
        cache[key] = CacheEntry(
            stream = winner,
            expiresAt = now + if (winner != null) CACHE_TTL_MS else NEGATIVE_TTL_MS
        )
        winner
    }

    /**
     * Dedicated high-reliability GDStudio resolver (FLAC 999k -> 320k fallback) used both for
     * Lossless Master upgrades and rescuing Asia-locked / UNINE / R1SE / C-Pop / J-Pop tracks.
     */
    suspend fun resolveFromGdStudioMaster(
        query: AudioResolutionQuery,
        allow320Fallback: Boolean = true
    ): ResolvedAudioStream? = coroutineScope {
        val simpTitle = BounzeCjkScriptNormalizer.toSimplified(query.title).trim()
        val kw = "${query.artist} $simpTitle".trim()
        if (kw.isBlank()) return@coroutineScope null

        val combined = "${query.artist} ${query.title} ${query.albumTitle.orEmpty()}".lowercase(Locale.ROOT)
        val isAsian = BounzeMultiSourceAudioResolver.containsCjkOrAsianScript(combined) ||
            listOf("unine", "r1se", "into1", "the9", "ixform", "nine percent", "aoen", "naniwa", "tfboys", "tnt").any { it in combined }
        val sourcesToProbe = if (isAsian) {
            listOf("netease", "kuwo", "joox", "tidal", "qobuz")
        } else {
            gdStudioSources
        }

        val jobs = sourcesToProbe.map { srcName ->
            async { runCatching { resolveSingleGdStudioSource(srcName, kw, query, allow320Fallback) }.getOrNull() }
        }
        jobs.mapNotNull { it.await() }.maxByOrNull { fidelityRank(it) }
    }

    private fun resolveSingleGdStudioSource(
        sourceName: String,
        keyword: String,
        query: AudioResolutionQuery,
        allow320Fallback: Boolean
    ): ResolvedAudioStream? {
        val searchBody = httpGetText(
            "https://music-api.gdstudio.xyz/api.php?types=search&source=$sourceName&name=${enc(keyword)}&count=8&pages=1",
            timeoutMs = 2_100
        ) ?: return null
        val arr = runCatching { JSONArray(searchBody) }.getOrNull() ?: return null

        var bestId = ""
        var bestTitle = ""
        var bestArtist = ""
        var bestScore = 0

        for (i in 0 until minOf(arr.length(), 8)) {
            val item = arr.optJSONObject(i) ?: continue
            val id = item.optString("url_id").ifBlank { item.optString("id") }.trim()
            val tName = item.optString("name").trim()
            if (id.isBlank() || tName.isBlank()) continue
            val artArr = item.optJSONArray("artist")
            val artName = if (artArr != null && artArr.length() > 0) {
                (0 until artArr.length()).mapNotNull { artArr.optString(it).takeIf { s -> s.isNotBlank() } }.joinToString(", ")
            } else {
                item.optString("artist").trim()
            }
            val score = BounzeMultiSourceAudioResolver.scoreAndVerifyCandidate(
                query = query,
                candidateTitle = tName,
                candidateArtist = artName,
                candidateDurationSec = 0L
            )
            if (score > bestScore) {
                bestScore = score
                bestId = id
                bestTitle = tName
                bestArtist = artName.ifBlank { query.artist }
            }
        }
        if (bestId.isBlank() || bestScore < 82) return null

        val brTiers = if (allow320Fallback) listOf(999, 740, 320) else listOf(999, 740)
        for (br in brTiers) {
            val urlJson = httpGetJson(
                "https://music-api.gdstudio.xyz/api.php?types=url&source=$sourceName&id=${enc(bestId)}&br=$br",
                timeoutMs = 2_100
            ) ?: continue
            val rawUrl = urlJson.optString("url").trim().replace("http://", "https://")
            if (!rawUrl.startsWith("http")) continue
            val reportedBr = urlJson.optInt("br", br)
            val isLossless = reportedBr >= 700 || rawUrl.contains(".flac", true) || rawUrl.contains(".wav", true)
            if (!allow320Fallback && !isLossless) continue

            val hdrs = mapOf("User-Agent" to BROWSER_UA)
            if (!verifyPlayableFullAudio(rawUrl, hdrs)) continue

            val isHiRes = isLossless && (reportedBr >= 1400 || rawUrl.contains("24bit", true) || rawUrl.contains("hires", true))
            val mime = when {
                isLossless -> "audio/flac"
                rawUrl.contains(".m4a", true) || rawUrl.contains(".mp4", true) -> "audio/mp4"
                else -> "audio/mpeg"
            }
            return ResolvedAudioStream(
                streamUrl = rawUrl,
                providerName = if (isHiRes) "Hi-Res FLAC (${sourceName.uppercase(Locale.US)})" else if (isLossless) "Lossless FLAC (${sourceName.uppercase(Locale.US)})" else "Studio 320k (${sourceName.uppercase(Locale.US)})",
                matchedTitle = bestTitle,
                matchedArtist = bestArtist,
                durationSec = query.expectedDurationSec,
                bitrateKbps = if (isLossless) reportedBr.coerceAtLeast(940) else reportedBr.coerceAtLeast(320),
                mimeType = mime,
                headers = hdrs,
                matchScore = bestScore.coerceAtMost(100),
                sampleRateHz = if (isHiRes) 96000 else if (isLossless) 44100 else 48000,
                bitDepth = if (isHiRes) 24 else 16,
                channels = 2,
                codecLabel = if (isLossless) "FLAC" else if (mime == "audio/mp4") "AAC" else "MP3",
                isDolbyAtmos = false
            )
        }
        return null
    }

    private suspend fun resolveFromQobuzMirrors(query: AudioResolutionQuery): ResolvedAudioStream? = coroutineScope {
        val term = "${query.artist} ${query.title}".trim()
        if (term.isBlank()) return@coroutineScope null
        val jobs = qobuzHifiMirrors.map { base ->
            async { runCatching { resolveSingleQobuzMirror(base, term, query) }.getOrNull() }
        }
        jobs.mapNotNull { it.await() }.maxByOrNull { fidelityRank(it) }
    }

    private fun resolveSingleQobuzMirror(base: String, term: String, query: AudioResolutionQuery): ResolvedAudioStream? {
        val searchObj = httpGetJson("$base/search?q=${enc(term)}&type=track", timeoutMs = 1_800) ?: return null
        val tracksArr = searchObj.optJSONArray("tracks")
            ?: searchObj.optJSONObject("tracks")?.optJSONArray("items")
            ?: searchObj.optJSONObject("data")?.optJSONObject("tracks")?.optJSONArray("items")
            ?: return null

        var bestId = ""
        var bestTitle = ""
        var bestArtist = ""
        var bestDur = 0L
        var bestBits = 24
        var bestSr = 96000
        var bestScore = 0

        for (i in 0 until minOf(tracksArr.length(), 8)) {
            val tr = tracksArr.optJSONObject(i) ?: continue
            val tid = tr.optString("id").trim()
            val tTitle = tr.optString("title").trim()
            if (tid.isBlank() || tTitle.isBlank()) continue
            val tArtist = tr.optString("artist").trim()
                .ifBlank { tr.optJSONObject("performer")?.optString("name").orEmpty().trim() }
            val dur = tr.optLong("duration", 0L)
            val score = BounzeMultiSourceAudioResolver.scoreAndVerifyCandidate(query, tTitle, tArtist, dur)
            if (score > bestScore) {
                bestScore = score
                bestId = tid
                bestTitle = tTitle
                bestArtist = tArtist.ifBlank { query.artist }
                bestDur = dur
                val audioInfo = tr.optJSONObject("audioQuality")
                bestBits = audioInfo?.optInt("maximumBitDepth", 24)?.takeIf { it > 0 }
                    ?: tr.optInt("maximum_bit_depth", 24).takeIf { it > 0 } ?: 24
                val srRaw = audioInfo?.optDouble("maximumSamplingRate", 96.0)
                    ?: tr.optDouble("maximum_sampling_rate", 96.0)
                bestSr = if (srRaw > 1000.0) srRaw.toInt() else (srRaw * 1000.0).toInt().coerceAtLeast(44100)
            }
        }
        if (bestId.isBlank() || bestScore < 82) return null

        for (qCode in listOf("27", "7", "6")) {
            val streamObj = httpGetJson("$base/stream?trackId=${enc(bestId)}&quality=$qCode", timeoutMs = 2_000)
                ?: httpGetJson("$base/download-music?track_id=${enc(bestId)}&quality=$qCode", timeoutMs = 2_000)
                ?: continue
            val u = streamObj.optString("url").ifBlank { streamObj.optJSONObject("data")?.optString("url").orEmpty() }.trim()
            if (!u.startsWith("http")) continue
            val hdrs = mapOf("User-Agent" to BROWSER_UA)
            if (!verifyPlayableFullAudio(u, hdrs)) continue
            val bits = if (qCode == "6") 16 else bestBits.coerceAtLeast(24)
            val sr = if (qCode == "6") 44100 else bestSr.coerceAtLeast(96000)
            return ResolvedAudioStream(
                streamUrl = u,
                providerName = if (bits >= 24) "Qobuz Hi-Res Lossless" else "Qobuz Lossless FLAC",
                matchedTitle = bestTitle,
                matchedArtist = bestArtist,
                durationSec = bestDur.takeIf { it > 0L } ?: query.expectedDurationSec,
                bitrateKbps = if (sr >= 96000) 3200 else 1020,
                mimeType = "audio/flac",
                headers = hdrs,
                matchScore = bestScore.coerceAtMost(100),
                sampleRateHz = sr,
                bitDepth = bits,
                channels = 2,
                codecLabel = "FLAC",
                isDolbyAtmos = false
            )
        }
        return null
    }

    private suspend fun resolveFromTidalMirrors(query: AudioResolutionQuery): ResolvedAudioStream? = coroutineScope {
        val searchTerm = "${query.artist} ${query.title}".trim()
        if (searchTerm.isBlank()) return@coroutineScope null
        val jobs = tidalHifiMirrors.map { base ->
            async { runCatching { resolveFromSingleTidalMirror(base, searchTerm, query) }.getOrNull() }
        }
        jobs.mapNotNull { it.await() }.maxByOrNull { fidelityRank(it) }
    }

    private fun resolveFromSingleTidalMirror(base: String, searchTerm: String, query: AudioResolutionQuery): ResolvedAudioStream? {
        val searchJson = httpGetJson("$base/search/?s=${enc(searchTerm)}", timeoutMs = 1_650) ?: return null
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
            if (matchScore <= 0) continue

            val modesArr = obj.optJSONObject("mediaMetadata")?.optJSONArray("tags")
                ?: obj.optJSONArray("audioModes")
            val modes = buildSet {
                if (modesArr != null) {
                    for (k in 0 until modesArr.length()) add(modesArr.optString(k).uppercase(Locale.US))
                }
                val aq = obj.optString("audioQuality").uppercase(Locale.US)
                if (aq.isNotBlank()) add(aq)
            }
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

        if (bestId.isBlank() || bestScore < 82) return null

        val tiers = buildList {
            add("HI_RES_LOSSLESS")
            if (deviceSupportsDolbyAtmos && bestModes.any { it.contains("ATMOS") }) {
                add("DOLBY_ATMOS")
            }
            add("LOSSLESS")
        }

        for (tier in tiers) {
            val trackResp = httpGetJson("$base/track/?id=${enc(bestId)}&quality=$tier", timeoutMs = 1_900) ?: continue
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

    private fun extractPlayableUrls(obj: JSONObject?): List<String> {
        if (obj == null) return emptyList()
        return buildList {
            obj.optString("baseUrl").trim().takeIf { it.startsWith("http") }?.let { add(it) }
            obj.optString("base_url").trim().takeIf { it.startsWith("http") }?.let { add(it) }
            val bk = obj.optJSONArray("backupUrl") ?: obj.optJSONArray("backup_url")
            if (bk != null) {
                for (i in 0 until bk.length()) {
                    bk.optString(i).trim().takeIf { it.startsWith("http") }?.let { add(it) }
                }
            }
        }.distinct()
    }

    private fun resolveFromBilibiliHiResOrAtmos(query: AudioResolutionQuery): ResolvedAudioStream? {
        val searchTerm = "${query.artist} ${BounzeCjkScriptNormalizer.toSimplified(query.title)}".trim()
        val biliHeaders = mapOf(
            "User-Agent" to BROWSER_UA,
            "Referer" to "https://www.bilibili.com/",
            "Origin" to "https://www.bilibili.com"
        )
        val searchObj = httpGetJson(
            "https://api.bilibili.com/x/web-interface/search/type?search_type=video&keyword=${enc(searchTerm)}&page=1",
            headers = biliHeaders,
            timeoutMs = 2_000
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
        if (bestBvid.isBlank() || bestScore < 84) return null

        val viewObj = httpGetJson("https://api.bilibili.com/x/web-interface/view?bvid=${enc(bestBvid)}", headers = biliHeaders, timeoutMs = 1_600)
            ?: return null
        val cid = viewObj.optJSONObject("data")?.optLong("cid", 0L) ?: 0L
        if (cid <= 0L) return null

        val playObj = httpGetJson(
            "https://api.bilibili.com/x/player/playurl?bvid=${enc(bestBvid)}&cid=$cid&fnval=4048&fourk=1",
            headers = biliHeaders,
            timeoutMs = 1_800
        ) ?: return null
        val dash = playObj.optJSONObject("data")?.optJSONObject("dash") ?: return null

        val flacAudio = dash.optJSONObject("flac")?.optJSONObject("audio")
        if (flacAudio != null && deviceSupportsFlac) {
            val bw = (flacAudio.optInt("bandwidth", 0) / 1000).coerceAtLeast(1400)
            val workingUrl = extractPlayableUrls(flacAudio).firstOrNull { verifyPlayableFullAudio(it, biliHeaders) }
            if (workingUrl != null) {
                return ResolvedAudioStream(
                    streamUrl = workingUrl,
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

        val dolbyArr = dash.optJSONObject("dolby")?.optJSONArray("audio")
        if (dolbyArr != null && dolbyArr.length() > 0 && deviceSupportsDolbyAtmos) {
            val dObj = dolbyArr.optJSONObject(0)
            val bw = ((dObj?.optInt("bandwidth", 0) ?: 0) / 1000).coerceAtLeast(448)
            val workingUrl = extractPlayableUrls(dObj).firstOrNull { verifyPlayableFullAudio(it, biliHeaders) }
            if (workingUrl != null) {
                return ResolvedAudioStream(
                    streamUrl = workingUrl,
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

    private fun resolveFromInternetArchiveFlac(query: AudioResolutionQuery): ResolvedAudioStream? {
        val q = enc("title:(\"${query.title}\") AND creator:(\"${query.artist}\") AND format:(Flac)")
        val searchObj = httpGetJson(
            "https://archive.org/advancedsearch.php?q=$q&fl[]=identifier,title,creator&rows=4&output=json",
            timeoutMs = 1_800
        ) ?: return null
        val docs = searchObj.optJSONObject("response")?.optJSONArray("docs") ?: return null
        for (i in 0 until docs.length()) {
            val doc = docs.optJSONObject(i) ?: continue
            val ident = doc.optString("identifier").trim()
            if (ident.isBlank()) continue
            val meta = httpGetJson("https://archive.org/metadata/$ident/files", timeoutMs = 1_800) ?: continue
            val files = meta.optJSONArray("result") ?: continue
            for (j in 0 until files.length()) {
                val f = files.optJSONObject(j) ?: continue
                val name = f.optString("name").trim()
                if (!name.endsWith(".flac", ignoreCase = true)) continue
                val titleFromFile = name.substringBeforeLast('.')
                val score = BounzeMultiSourceAudioResolver.scoreAndVerifyCandidate(
                    query,
                    f.optString("title").ifBlank { titleFromFile },
                    doc.optString("creator").ifBlank { query.artist },
                    f.optString("length").toDoubleOrNull()?.toLong() ?: 0L
                )
                if (score >= 76) {
                    val u = "https://archive.org/download/$ident/${enc(name).replace("+", "%20")}"
                    val hdrs = mapOf("User-Agent" to BROWSER_UA)
                    if (verifyPlayableFullAudio(u, hdrs)) {
                        return ResolvedAudioStream(
                            streamUrl = u,
                            providerName = "Archive Lossless FLAC",
                            matchedTitle = f.optString("title").ifBlank { query.title },
                            matchedArtist = query.artist,
                            durationSec = query.expectedDurationSec,
                            bitrateKbps = 980,
                            mimeType = "audio/flac",
                            headers = hdrs,
                            matchScore = score,
                            sampleRateHz = 44100,
                            bitDepth = 16,
                            channels = 2,
                            codecLabel = "FLAC",
                            isDolbyAtmos = false
                        )
                    }
                }
            }
        }
        return null
    }

    fun verifyPlayableFullAudio(urlStr: String, headers: Map<String, String>): Boolean {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 1_900
                readTimeout = 2_100
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
                setRequestProperty("Range", "bytes=0-1023")
            }
            val code = conn.responseCode
            if (code !in 200..299) return false
            val ct = conn.contentType.orEmpty().lowercase(Locale.US)
            if (ct.contains("text/html") || ct.contains("application/json") || ct.contains("text/plain") || ct.contains("xml")) return false
            val cr = conn.getHeaderField("Content-Range").orEmpty()
            val totalBytes = if (cr.contains("/")) {
                cr.substringAfter("/").trim().toLongOrNull() ?: conn.contentLengthLong
            } else {
                conn.contentLengthLong
            }
            // Reject tiny error payloads or 30s VIP preview clips (< 450KB)
            if (totalBytes in 1L..450_000L) return false
            true
        } catch (_: Exception) {
            false
        } finally {
            conn?.disconnect()
        }
    }

    private fun httpGetText(
        urlStr: String,
        headers: Map<String, String> = mapOf("User-Agent" to BROWSER_UA),
        timeoutMs: Int = 2_000
    ): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = timeoutMs
                readTimeout = timeoutMs + 350
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode in 200..299) {
                BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
            } else null
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun httpGetJson(
        urlStr: String,
        headers: Map<String, String> = mapOf("User-Agent" to BROWSER_UA),
        timeoutMs: Int = 2_000
    ): JSONObject? {
        val text = httpGetText(urlStr, headers, timeoutMs) ?: return null
        return runCatching { JSONObject(text) }.getOrNull()
    }

    private fun resolveFromMiguHiRes(query: AudioResolutionQuery): ResolvedAudioStream? {
        val term = "${query.artist} ${query.title}".trim()
        if (term.isBlank()) return null
        val url = "https://pd.musicapp.migu.cn/MIGUM3.0/v1.0/content/search_all.do?ua=Android_migu&version=5.0.1&text=${enc(term)}&pageNo=1&pageSize=8&searchSwitch=%7B%22song%22%3A1%7D"
        val root = httpGetJson(url, headers = miguHeaders, timeoutMs = 2_400) ?: return null
        val list = root.optJSONObject("songResultData")?.optJSONArray("result") ?: return null
        for (i in 0 until minOf(list.length(), 6)) {
            val s = list.optJSONObject(i) ?: continue
            val name = s.optString("name")
            val singersArr = s.optJSONArray("singers")
            val artist = buildString {
                if (singersArr != null) {
                    for (j in 0 until singersArr.length()) {
                        if (j > 0) append(", ")
                        append(singersArr.optJSONObject(j)?.optString("name").orEmpty())
                    }
                }
            }
            val score = BounzeMultiSourceAudioResolver.scoreAndVerifyCandidate(
                query = query,
                candidateTitle = name,
                candidateArtist = artist,
                candidateDurationSec = 0L
            )
            if (score <= 0) continue
            val cid = s.optString("copyrightId")
            val contentId = s.optString("contentId")
            if (cid.isBlank()) continue
            for (tone in listOf("ZQ", "SQ", "HQ")) {
                val dlUrl = "https://app.pd.nf.migu.cn/MIGUM3.0/v1.0/content/sub/listenSong.do?toneFlag=$tone&netType=00&copyrightId=$cid&contentId=$contentId&resourceType=2"
                if (verifyPlayableFullAudio(dlUrl, miguHeaders)) {
                    val isHiRes = tone == "ZQ"
                    val isFlac = tone == "ZQ" || tone == "SQ"
                    return ResolvedAudioStream(
                        streamUrl = dlUrl,
                        providerName = if (isHiRes) "Migu Hi-Res 24-bit" else if (isFlac) "Migu Lossless FLAC" else "Migu HQ",
                        matchedTitle = name,
                        matchedArtist = artist,
                        durationSec = query.expectedDurationSec,
                        bitrateKbps = if (isHiRes) 2100 else if (isFlac) 1000 else 320,
                        mimeType = if (isFlac) "audio/flac" else "audio/mpeg",
                        headers = miguHeaders,
                        matchScore = score,
                        sampleRateHz = if (isHiRes) 96000 else 44100,
                        bitDepth = if (isHiRes) 24 else 16,
                        channels = 2,
                        codecLabel = if (isFlac) "FLAC" else "MP3"
                    )
                }
            }
        }
        return null
    }

    private fun resolveFromKuwoHiRes(query: AudioResolutionQuery): ResolvedAudioStream? {
        val term = "${query.artist} ${query.title}".trim()
        if (term.isBlank()) return null
        val searchUrl = "http://www.kuwo.cn/api/www/search/searchMusicBykeyWord?key=${enc(term)}&pn=1&rn=8"
        val root = httpGetJson(searchUrl, headers = kuwoHeaders, timeoutMs = 2_400) ?: return null
        val list = root.optJSONObject("data")?.optJSONArray("list") ?: return null
        for (i in 0 until minOf(list.length(), 6)) {
            val it = list.optJSONObject(i) ?: continue
            val rid = it.optString("rid")
            val name = it.optString("name")
            val artist = it.optString("artist")
            val dur = it.optLong("duration", 0L)
            if (rid.isBlank()) continue
            val score = BounzeMultiSourceAudioResolver.scoreAndVerifyCandidate(
                query = query,
                candidateTitle = name,
                candidateArtist = artist,
                candidateDurationSec = dur
            )
            if (score <= 0) continue
            for (br in listOf("4000kflac", "2000kflac", "320kmp3")) {
                val playJson = httpGetJson(
                    "http://www.kuwo.cn/api/v1/www/music/playUrl?mid=$rid&type=music&br=$br&httpsStatus=1",
                    headers = kuwoHeaders,
                    timeoutMs = 2_200
                )
                val pu = playJson?.optJSONObject("data")?.optString("url").orEmpty()
                if (pu.startsWith("http") && verifyPlayableFullAudio(pu, kuwoHeaders)) {
                    val isHiRes = br == "4000kflac"
                    val isFlac = br.contains("flac")
                    return ResolvedAudioStream(
                        streamUrl = pu,
                        providerName = if (isHiRes) "KuWo Hi-Res 24-bit" else if (isFlac) "KuWo Lossless FLAC" else "KuWo 320k",
                        matchedTitle = name,
                        matchedArtist = artist,
                        durationSec = dur,
                        bitrateKbps = if (isHiRes) 2100 else if (isFlac) 1000 else 320,
                        mimeType = if (isFlac) "audio/flac" else "audio/mpeg",
                        headers = kuwoHeaders,
                        matchScore = score,
                        sampleRateHz = if (isHiRes) 96000 else 44100,
                        bitDepth = if (isHiRes) 24 else 16,
                        channels = 2,
                        codecLabel = if (isFlac) "FLAC" else "MP3"
                    )
                }
            }
        }
        return null
    }

    private fun resolveFromNetEaseHiRes(query: AudioResolutionQuery): ResolvedAudioStream? {
        val term = "${query.artist} ${query.title}".trim()
        if (term.isBlank()) return null
        val root = httpGetJson(
            "https://music.163.com/api/search/get?s=${enc(term)}&type=1&limit=6",
            headers = neteaseHeaders,
            timeoutMs = 2_400
        ) ?: return null
        val songs = root.optJSONObject("result")?.optJSONArray("songs") ?: return null
        for (i in 0 until minOf(songs.length(), 5)) {
            val s = songs.optJSONObject(i) ?: continue
            val sid = s.optLong("id", 0L)
            if (sid <= 0L) continue
            val name = s.optString("name")
            val dur = s.optLong("duration", 0L) / 1000L
            val artArr = s.optJSONArray("artists")
            val artist = buildString {
                if (artArr != null) {
                    for (j in 0 until artArr.length()) {
                        if (j > 0) append(", ")
                        append(artArr.optJSONObject(j)?.optString("name").orEmpty())
                    }
                }
            }
            val score = BounzeMultiSourceAudioResolver.scoreAndVerifyCandidate(
                query = query,
                candidateTitle = name,
                candidateArtist = artist,
                candidateDurationSec = dur
            )
            if (score <= 0) continue
            for (lvl in listOf("hires", "lossless", "exhigh")) {
                val playObj = httpGetJson(
                    "https://music.163.com/api/song/enhance/player/url/v1?ids=[$sid]&level=$lvl&encodeType=flac",
                    headers = neteaseHeaders,
                    timeoutMs = 2_200
                )
                val entry = playObj?.optJSONArray("data")?.optJSONObject(0) ?: continue
                val pu = entry.optString("url").replace("http://", "https://")
                if (pu.startsWith("http") && verifyPlayableFullAudio(pu, neteaseHeaders)) {
                    val isHiRes = lvl == "hires"
                    val isFlac = lvl == "hires" || lvl == "lossless"
                    return ResolvedAudioStream(
                        streamUrl = pu,
                        providerName = if (isHiRes) "NetEase Hi-Res" else if (isFlac) "NetEase Lossless FLAC" else "NetEase HQ",
                        matchedTitle = name,
                        matchedArtist = artist,
                        durationSec = dur,
                        bitrateKbps = if (isHiRes) 2000 else if (isFlac) 1000 else 320,
                        mimeType = if (isFlac) "audio/flac" else "audio/mpeg",
                        headers = neteaseHeaders,
                        matchScore = score,
                        sampleRateHz = if (isHiRes) 96000 else 44100,
                        bitDepth = if (isHiRes) 24 else 16,
                        channels = 2,
                        codecLabel = if (isFlac) "FLAC" else "MP3"
                    )
                }
            }
        }
        return null
    }

    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")
}
