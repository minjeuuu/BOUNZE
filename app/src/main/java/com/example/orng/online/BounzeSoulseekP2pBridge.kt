package com.example.orng.online

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/**
 * Soulseek / slskd P2P Lossless Audio Search & Stream Bridge for BOUNZE!.
 * Mirrors the proven candidate scoring rules (FLAC/WAV/ALAC priority, karaoke/live/remix filter,
 * slot availability & speed ranking) for rare archival albums, JESC, R1SE, and CD-only masters.
 */
object BounzeSoulseekP2pBridge {

    private const val PREFS = "bounze_soulseek_slskd_v1"
    private val badTrackRegex = Regex(
        """\b(karaoke|instrumental|live|rehearsal|remix|mashup|nightcore|slowed|8d|acapella|cover|backing\s*track)\b""",
        RegexOption.IGNORE_CASE
    )

    @Volatile
    private var cachedBaseUrl: String = ""

    @Volatile
    private var cachedApiKey: String = ""

    fun configure(context: Context, baseUrl: String, apiKey: String) {
        val cleanUrl = baseUrl.trim().trimEnd('/')
        cachedBaseUrl = cleanUrl
        cachedApiKey = apiKey.trim()
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("slskd_url", cleanUrl)
            .putString("slskd_key", apiKey.trim())
            .apply()
    }

    fun loadConfig(context: Context): Pair<String, String> {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val url = sp.getString("slskd_url", "").orEmpty()
        val key = sp.getString("slskd_key", "").orEmpty()
        cachedBaseUrl = url
        cachedApiKey = key
        return url to key
    }

    fun scoreCandidateFile(
        filename: String,
        sizeBytes: Long,
        hasFreeSlot: Boolean,
        speedBytesPerSec: Long,
        targetTitle: String,
        targetArtist: String,
    ): Int {
        val low = filename.lowercase(Locale.US).replace('\\', '/')
        val base = low.substringAfterLast('/')
        if (!low.endsWith(".flac") && !low.endsWith(".wav") && !low.endsWith(".alac")) return -999
        if (badTrackRegex.containsMatchIn(base)) return -500
        if (sizeBytes in 1L..6_999_999L || sizeBytes > 200_000_000L) return -300

        var score = when {
            low.endsWith(".flac") -> 45
            low.endsWith(".wav") -> 38
            else -> 32
        }
        val tNorm = targetTitle.lowercase(Locale.US).replace(Regex("[^\\p{L}\\p{N}\\s]"), " ").trim()
        val aFirst = targetArtist.lowercase(Locale.US).split(",", "&", "feat.", " ").firstOrNull { it.length >= 3 }.orEmpty()
        if (tNorm.length >= 2 && base.contains(tNorm)) score += 60
        if (aFirst.length >= 3 && low.contains(aFirst)) score += 40
        if (hasFreeSlot) score += 25
        if (speedBytesPerSec > 0L) score += (speedBytesPerSec / 100_000L).toInt().coerceAtMost(20)
        if (sizeBytes >= 15_000_000L) score += 10
        return score
    }

    suspend fun resolveFromConfiguredSlskd(query: AudioResolutionQuery): ResolvedAudioStream? = withContext(Dispatchers.IO) {
        val base = cachedBaseUrl.takeIf { it.startsWith("http") } ?: return@withContext null
        val apiKey = cachedApiKey
        val searchText = "${query.artist} ${query.title} flac".trim()
        if (searchText.length < 4) return@withContext null

        val searchId = "bz_${System.currentTimeMillis()}"
        runCatching {
            val postConn = (URL("$base/api/v0/searches").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 2500
                readTimeout = 3500
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                if (apiKey.isNotBlank()) setRequestProperty("X-API-Key", apiKey)
            }
            OutputStreamWriter(postConn.outputStream, Charsets.UTF_8).use { w ->
                w.write(JSONObject().put("id", searchId).put("searchText", searchText).toString())
            }
            if (postConn.responseCode !in 200..299) {
                postConn.disconnect()
                return@withContext null
            }
            postConn.disconnect()

            delay(1800L)
            val resConn = (URL("$base/api/v0/searches/$searchId/responses").openConnection() as HttpURLConnection).apply {
                connectTimeout = 2500
                readTimeout = 3500
                if (apiKey.isNotBlank()) setRequestProperty("X-API-Key", apiKey)
            }
            if (resConn.responseCode !in 200..299) {
                resConn.disconnect()
                return@withContext null
            }
            val body = resConn.inputStream.bufferedReader().use { it.readText() }
            resConn.disconnect()

            val arr = JSONArray(body)
            var bestScore = 70
            var bestPeer = ""
            var bestFile = ""
            for (i in 0 until arr.length()) {
                val peerObj = arr.optJSONObject(i) ?: continue
                val peer = peerObj.optString("username")
                val freeSlot = peerObj.optBoolean("hasFreeUploadSlot", true)
                val speed = peerObj.optLong("uploadSpeed", 0L)
                val files = peerObj.optJSONArray("files") ?: continue
                for (j in 0 until files.length()) {
                    val fObj = files.optJSONObject(j) ?: continue
                    val fn = fObj.optString("filename")
                    val sz = fObj.optLong("size", 0L)
                    val sc = scoreCandidateFile(fn, sz, freeSlot, speed, query.title, query.artist)
                    if (sc > bestScore) {
                        bestScore = sc
                        bestPeer = peer
                        bestFile = fn
                    }
                }
            }
            if (bestPeer.isBlank() || bestFile.isBlank()) return@withContext null

            val encodedPeer = URLEncoder.encode(bestPeer, "UTF-8")
            val encodedFile = URLEncoder.encode(bestFile, "UTF-8")
            val headers = buildMap {
                if (apiKey.isNotBlank()) put("X-API-Key", apiKey)
            }
            ResolvedAudioStream(
                streamUrl = "$base/api/v0/transfers/downloads/$encodedPeer/stream?filename=$encodedFile",
                providerName = "Soulseek P2P FLAC",
                matchedTitle = query.title,
                matchedArtist = query.artist,
                durationSec = query.expectedDurationSec,
                bitrateKbps = 1050,
                mimeType = if (bestFile.endsWith(".wav", true)) "audio/wav" else "audio/flac",
                headers = headers,
                matchScore = bestScore.coerceIn(75, 100),
                sampleRateHz = 44100,
                bitDepth = 16,
                channels = 2,
                codecLabel = if (bestFile.endsWith(".wav", true)) "WAV" else "FLAC",
            )
        }.getOrNull()
    }
}
