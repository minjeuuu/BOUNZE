package com.example.orng.lyrics

import android.content.Context
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.StringReader
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.zip.Inflater
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

enum class LyricsSyncPrecision(val rank: Int, val badge: String) {
    SYLLABLE(4, "SYLLABLE"),
    WORD(3, "WORD"),
    LINE(2, "SYNCED"),
    PLAIN(1, "PLAIN")
}

data class UnifiedLyricWord(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

data class UnifiedLyricLine(
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val words: List<UnifiedLyricWord> = emptyList(),
    val backgroundVocals: List<UnifiedLyricLine> = emptyList(),
    val singerAgent: String? = null,
    val translation: String? = null,
    val romanization: String? = null,
    val isInterlude: Boolean = false
)

data class UnifiedSyncedLyrics(
    val providerId: String,
    val providerName: String,
    val precision: LyricsSyncPrecision,
    val lines: List<UnifiedLyricLine>,
    val rawLrc: String,
    val translationLrc: String = "",
    val romanizationLrc: String = "",
    val attribution: String = "",
    val confidence: Int = 90
)

/**
 * Per-host exponential backoff circuit breaker + in-memory TTL cache so racing
 * Tier 1-6 lyrics providers never triggers 429 rate-limit storms or radio wakeups.
 */
object BounzeProviderCircuitBreaker {
    private data class HostState(
        val failureCount: Int = 0,
        val openUntilMs: Long = 0L
    )

    private val hostStates = ConcurrentHashMap<String, HostState>()

    fun canRequest(host: String): Boolean {
        val state = hostStates[host] ?: return true
        return System.currentTimeMillis() >= state.openUntilMs
    }

    fun recordSuccess(host: String) {
        hostStates.remove(host)
    }

    fun recordFailure(host: String, httpCode: Int = 0) {
        val prev = hostStates[host] ?: HostState()
        val nextCount = (prev.failureCount + 1).coerceAtMost(8)
        val backoffMs = when {
            httpCode == 429 || httpCode == 403 -> 60_000L * nextCount
            nextCount >= 3 -> 15_000L * (1L shl (nextCount - 3).coerceAtMost(4))
            else -> 0L
        }
        hostStates[host] = HostState(
            failureCount = nextCount,
            openUntilMs = if (backoffMs > 0L) System.currentTimeMillis() + backoffMs else 0L
        )
    }
}

/**
 * Per-track persistent millisecond sync offset calibrator (-500ms..+500ms) and
 * manual tap-to-sync local override store.
 */
object LyricsTimingCalibratorStore {
    private const val PREFS_OFFSET = "bounze_lyric_offsets_v1"
    private const val PREFS_CUSTOM = "bounze_lyric_custom_v1"

    fun getOffsetMs(context: Context, trackKey: String): Long {
        if (trackKey.isBlank()) return 0L
        return context.getSharedPreferences(PREFS_OFFSET, Context.MODE_PRIVATE)
            .getLong(trackKey, 0L)
            .coerceIn(-2500L, 2500L)
    }

    fun setOffsetMs(context: Context, trackKey: String, offsetMs: Long) {
        if (trackKey.isBlank()) return
        context.getSharedPreferences(PREFS_OFFSET, Context.MODE_PRIVATE)
            .edit()
            .putLong(trackKey, offsetMs.coerceIn(-2500L, 2500L))
            .apply()
    }

    fun getCustomLrc(context: Context, trackKey: String): String {
        if (trackKey.isBlank()) return ""
        return context.getSharedPreferences(PREFS_CUSTOM, Context.MODE_PRIVATE)
            .getString(trackKey, "").orEmpty()
    }

    fun saveCustomLrc(context: Context, trackKey: String, lrcText: String) {
        if (trackKey.isBlank()) return
        context.getSharedPreferences(PREFS_CUSTOM, Context.MODE_PRIVATE)
            .edit()
            .putString(trackKey, lrcText.trim())
            .apply()
    }

    fun buildTrackKey(title: String, artist: String, trackId: String = ""): String {
        if (trackId.isNotBlank()) return "id_${trackId.lowercase(Locale.US)}"
        val norm = "${title.trim().lowercase(Locale.US)}::${artist.trim().lowercase(Locale.US)}"
        return "ta_${norm.hashCode()}"
    }
}

/**
 * 3-Phase Quality-Tiered Lyrics Super-Aggregator covering:
 *  - Phase 0: Local sidecar (.ttml, .elrc, .lrc, .srt, .vtt, .krc) + per-track custom overrides
 *  - Phase 1 (Syllable/Word TTML/ELRC/YRC/KRC/WSY Race):
 *      lrc.red, AMLL TTML DB, Spicy Lyrics, Unison, Better Lyrics, BiniLyrics,
 *      LyricsPlus (binimum + atomix), LastWaveLyricsAPI (clashgram), Paxsenix,
 *      Lyricify, LunaBeat, NetEase (YRC+tlyric+romalrc), KuGou (KRC XOR+zlib), PetitLyrics (WSY)
 *  - Phase 2 (Line-Synced LRC Race):
 *      LRCLIB, LRCMux, SimpMusic (by YouTube videoId + crowd translations),
 *      Textyl, Megalobiz, Lyricsify, RC Lyrics Band, RentAnAdviser,
 *      ALSong SOAP, Bugs!, FLO, KuWo, Bilibili BCC, YouTube TimedText JSON3
 *  - Phase 3 (Plain & Unreleased/Eurovision/Regional Fallbacks):
 *      Genius, Vagalume, Lyrics.ovh, Lyrist, ChartLyrics, Eurovisionworld,
 *      4Lyrics.eu, Diggiloo Thrush, LyricsTranslate, UtaTen Ruby, Color Coded Lyrics,
 *      Fandom MediaWiki api.php (C-Pop/R1SE, JESC, K-Pop)
 */
object BounzeLyricsSuperAggregator {

    private const val UA = "BOUNZE/1.2.0 (https://github.com/minjeuuu/BOUNZE)"

    private val http: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectionPool(ConnectionPool(16, 3, TimeUnit.MINUTES))
            .connectTimeout(2600, TimeUnit.MILLISECONDS)
            .readTimeout(3400, TimeUnit.MILLISECONDS)
            .callTimeout(4200, TimeUnit.MILLISECONDS)
            .followRedirects(true)
            .build()
    }

    private val raceSemaphore = Semaphore(16)
    private val cache = ConcurrentHashMap<String, Pair<Long, UnifiedSyncedLyrics>>()
    private val altSourcesCache = ConcurrentHashMap<String, List<UnifiedSyncedLyrics>>()

    private val nonLyricNoiseRx = Regex(
        """(?i)^\s*(\[?(verse|chorus|pre-chorus|post-chorus|bridge|intro|outro|hook|refrain|interlude|instrumental|solo|break|ad-?lib|spoken|skit|part\s*\d|end|fade\s*out)(\s+\d+)?\]?:?\s*|lyrics?\s+(provided|licensed|powered|courtesy)\s+by.*|writer\(s\)\s*:.*|composed\s+by\s*:.*|produced\s+by\s*:.*|arranged\s+by\s*:.*|lyricist\s*:.*|作词\s*[:：].*|作曲\s*[:：].*|编曲\s*[:：].*|制作人\s*[:：].*|混音\s*[:：].*|母带\s*[:：].*|出品\s*[:：].*|发行\s*[:：].*|作詞\s*[:：].*|編曲\s*[:：].*|작사\s*[:：].*|작곡\s*[:：].*|편곡\s*[:：].*|ti\s*:.*|ar\s*:.*|al\s*:.*|by\s*:.*|©\s*\d{4}.*|all\s+rights\s+reserved.*)$"""
    )

    private val noiseSuffixRx = Regex(
        """(?i)\s*(\(|\[)\s*(official\s*(music\s*)?video|official\s*audio|lyric\s*video|visualizer|audio|hd|hq|4k|remaster(ed)?(\s*\d{4})?|flac|hi-?res|explicit|clean|mv|m/v|live|performance(\s*video)?|color\s*coded(\s*lyrics)?|han/rom/eng|feat\.?[^\)\]]*|ft\.?[^\)\]]*)\s*(\)|\])"""
    )

    fun normalizeQueryText(raw: String): String {
        var s = raw.trim()
        repeat(3) { s = noiseSuffixRx.replace(s, " ") }
        return s.replace(Regex("""\s+"""), " ").trim()
    }

    /**
     * Removes non-lyric metadata notes, composer/lyricist credits, and structural markers
     * from synced or plain lyrics while preserving genuine singing lines.
     */
    fun cleanNonLyricNotes(rawLrc: String): String {
        if (rawLrc.isBlank()) return ""
        val decorativeOnlyRx = Regex("""^[\s*~\-_=+#|/\\♪♫♩♬•·.。…]+$""")
        val openingTitleEchoRx = Regex("""^\[00:0[01](?:[.:]\d{1,3})?]\s*[^\[\]]+\s[-/]\s[^\[\]]+$""")
        val out = ArrayList<String>()
        rawLrc.lines().forEachIndexed { idx, line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@forEachIndexed
            if (idx <= 1 && openingTitleEchoRx.matches(trimmed)) {
                return@forEachIndexed
            }
            val tsPrefixMatch = Regex("""^((?:\[\d{1,3}:\d{2}(?:[.:]\d{1,3})?])+)\s*(.*)$""").find(trimmed)
            if (tsPrefixMatch != null) {
                val tsPart = tsPrefixMatch.groupValues[1]
                val body = tsPrefixMatch.groupValues[2].trim()
                val strippedForCheck = body.replace(Regex("""<\d{1,3}:\d{2}[.:]\d{1,3}>"""), "").trim()
                if (strippedForCheck.isBlank() || decorativeOnlyRx.matches(strippedForCheck) || nonLyricNoiseRx.matches(strippedForCheck)) {
                    return@forEachIndexed
                }
                out.add("$tsPart $body")
            } else {
                if (trimmed.startsWith("[") && trimmed.endsWith("]") && trimmed.length < 48) {
                    val inner = trimmed.substring(1, trimmed.length - 1).trim()
                    if (Regex("""(?i)^(ti|ar|al|au|by|re|ve|length|offset|tool)\s*:""").containsMatchIn(inner)) {
                        return@forEachIndexed
                    }
                    if (nonLyricNoiseRx.matches(trimmed)) return@forEachIndexed
                }
                if (!decorativeOnlyRx.matches(trimmed) && !nonLyricNoiseRx.matches(trimmed)) {
                    out.add(trimmed)
                }
            }
        }
        return out.joinToString("\n").trim()
    }

    /**
     * Inserts subtle long-pause interlude cues ("...") whenever an instrumental gap
     * exceeds [minGapMs] between consecutive lyric lines, even if the source LRC omitted them.
     */
    fun injectLongPauseInterludes(lines: List<UnifiedLyricLine>, minGapMs: Long = 6_500L): List<UnifiedLyricLine> {
        if (lines.size < 2) return lines
        val result = ArrayList<UnifiedLyricLine>(lines.size + 4)
        for (i in lines.indices) {
            val cur = lines[i]
            result.add(cur)
            if (i < lines.lastIndex) {
                val next = lines[i + 1]
                val curEnd = if (cur.endMs > cur.startMs) cur.endMs else cur.startMs + 2800L
                val gap = next.startMs - curEnd
                if (gap >= minGapMs && !cur.isInterlude && !next.isInterlude) {
                    val cueStart = curEnd + 900L
                    val cueEnd = (next.startMs - 500L).coerceAtLeast(cueStart + 1000L)
                    result.add(
                        UnifiedLyricLine(
                            startMs = cueStart,
                            endMs = cueEnd,
                            text = "...",
                            isInterlude = true
                        )
                    )
                }
            }
        }
        return result
    }

    fun getCachedAlternatives(title: String, artist: String): List<UnifiedSyncedLyrics> {
        val key = "${normalizeQueryText(title).lowercase(Locale.US)}|${normalizeQueryText(artist).lowercase(Locale.US)}"
        return altSourcesCache[key].orEmpty()
    }

    /**
     * Phase 0: Local sidecar reader (.ttml, .elrc, .lrc, .srt, .vtt, .krc) sitting next to an audio file.
     */
    fun readLocalSidecar(audioPath: String?): UnifiedSyncedLyrics? {
        if (audioPath.isNullOrBlank()) return null
        val audioFile = File(audioPath)
        val parent = audioFile.parentFile ?: return null
        if (!parent.exists()) return null
        val base = audioFile.nameWithoutExtension
        val candidates = listOf(
            File(parent, "$base.ttml") to "ttml",
            File(parent, "$base.elrc") to "elrc",
            File(parent, "$base.lrc") to "lrc",
            File(parent, "$base.krc") to "krc",
            File(parent, "$base.srt") to "srt",
            File(parent, "$base.vtt") to "vtt"
        )
        for ((f, ext) in candidates) {
            if (!f.exists() || !f.canRead() || f.length() <= 8L) continue
            val parsed = runCatching {
                when (ext) {
                    "ttml" -> parseTtml(f.readText(), "local_ttml", "Local TTML")
                    "krc" -> decodeKrcBytes(f.readBytes(), "local_krc", "Local KRC")
                    "srt", "vtt" -> parseSrtOrVtt(f.readText(), "local_$ext", "Local ${ext.uppercase(Locale.US)}")
                    else -> {
                        val txt = cleanNonLyricNotes(f.readText())
                        buildUnifiedFromLrc(txt, "local_$ext", "Local Sidecar", hasWordTags(txt))
                    }
                }
            }.getOrNull()
            if (parsed != null && parsed.lines.isNotEmpty()) return parsed
        }
        return null
    }

    /**
     * Executes the 3-Phase Quality-Tiered Race across all 30+ free synced & archival lyrics providers.
     */
    suspend fun fetchBestLyrics(
        title: String,
        artist: String,
        album: String = "",
        durationSec: Int = 0,
        isrc: String = "",
        youtubeVideoId: String = "",
        localAudioPath: String? = null
    ): UnifiedSyncedLyrics? = withContext(Dispatchers.IO) {
        // Phase 0: Instant local sidecar (< 20 ms)
        readLocalSidecar(localAudioPath)?.let { return@withContext it }

        val cleanTitle = normalizeQueryText(title)
        val cleanArtist = normalizeQueryText(artist)
        val cleanAlbum = normalizeQueryText(album)
        if (cleanTitle.isBlank()) return@withContext null

        val cacheKey = "${cleanTitle.lowercase(Locale.US)}|${cleanArtist.lowercase(Locale.US)}|$durationSec"
        cache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < 30 * 60_000L) return@withContext cached
        }

        val collected = mutableListOf<UnifiedSyncedLyrics>()
        val looksAsian = containsAsianHints("$cleanTitle $cleanArtist $cleanAlbum")

        // Fast Early-Exit Concurrent Race: launches all Tier 1 word/syllable + fast synced sources together
        // and returns immediately (within ~220-650ms) once a high-precision match arrives instead of waiting for dead hosts!
        suspend fun raceProvidersFast(
            budgetMs: Long,
            earlyStopGraceMs: Long,
            stopOnWordSync: Boolean,
            providers: List<suspend () -> UnifiedSyncedLyrics?>
        ): List<UnifiedSyncedLyrics> {
            val hits = mutableListOf<UnifiedSyncedLyrics>()
            if (providers.isEmpty()) return hits
            withTimeoutOrNull(budgetMs) {
                coroutineScope {
                    val ch = Channel<UnifiedSyncedLyrics?>(Channel.UNLIMITED)
                    val jobs = providers.map { fn ->
                        launch(Dispatchers.IO) {
                            val res = runCatching { fn() }.getOrNull()
                            ch.trySend(res)
                        }
                    }
                    var remaining = jobs.size
                    var firstGoodAtMs = 0L
                    val deadlineMs = System.currentTimeMillis() + budgetMs
                    while (remaining > 0) {
                        val now = System.currentTimeMillis()
                        val waitMs = if (firstGoodAtMs > 0L) {
                            (firstGoodAtMs + earlyStopGraceMs - now).coerceAtLeast(1L)
                        } else {
                            (deadlineMs - now).coerceAtLeast(1L)
                        }
                        val next = withTimeoutOrNull(waitMs) { ch.receive() }
                        if (next == null && firstGoodAtMs > 0L && System.currentTimeMillis() >= firstGoodAtMs + earlyStopGraceMs) {
                            break
                        }
                        remaining--
                        if (next != null && next.lines.size >= 3) {
                            hits.add(next)
                            val isEnough = if (stopOnWordSync) {
                                next.precision.rank >= LyricsSyncPrecision.WORD.rank && next.lines.size >= 4
                            } else {
                                next.precision.rank >= LyricsSyncPrecision.LINE.rank && next.lines.size >= 3
                            }
                            if (isEnough && firstGoodAtMs == 0L) {
                                firstGoodAtMs = System.currentTimeMillis()
                            }
                        }
                        if (firstGoodAtMs > 0L && System.currentTimeMillis() >= firstGoodAtMs + earlyStopGraceMs) {
                            break
                        }
                    }
                    jobs.forEach { it.cancel() }
                    ch.close()
                }
            }
            return hits
        }

        // Phase 1: Fast Parallel Word/Syllable + High-Speed Synced Race (exits in <600ms on first word-synced hit!)
        val phase1Providers = mutableListOf<suspend () -> UnifiedSyncedLyrics?>(
            { if (isrc.isNotBlank()) fetchLrcRedByIsrc(isrc) else fetchLrcRedSearch(cleanTitle, cleanArtist, durationSec) },
            { fetchLyricsPlus(cleanTitle, cleanArtist, cleanAlbum, durationSec) },
            { fetchBetterLyricsTtml(cleanTitle, cleanArtist, cleanAlbum, durationSec) },
            { fetchLrclib(cleanTitle, cleanArtist, cleanAlbum, durationSec) },
            { fetchBiniLyrics(cleanTitle, cleanArtist, cleanAlbum, durationSec) },
            { fetchUnison(cleanTitle, cleanArtist, cleanAlbum, durationSec, isrc, youtubeVideoId) },
            { fetchLastWaveLyrics(cleanTitle, cleanArtist, cleanAlbum, durationSec, isrc, youtubeVideoId) },
            { fetchPaxsenix(cleanTitle, cleanArtist, cleanAlbum, durationSec) },
            { fetchAmllTtmlDb(cleanTitle, cleanArtist, isrc) },
            { fetchSpicyLyrics(cleanTitle, cleanArtist, durationSec) },
            { fetchLyricifySyllable(cleanTitle, cleanArtist, isrc) },
            { fetchNetEaseYrcFull(cleanTitle, cleanArtist, durationSec) },
            { fetchQqMusicSynced(cleanTitle, cleanArtist, durationSec) },
            { fetchKuGouKrcFull(cleanTitle, cleanArtist, durationSec) }
        )
        if (looksAsian) {
            phase1Providers += { fetchPetitLyricsWsy(cleanTitle, cleanArtist) }
        }
        val phase1Results = raceProvidersFast(
            budgetMs = 2_400L,
            earlyStopGraceMs = 220L,
            stopOnWordSync = true,
            providers = phase1Providers
        )

        collected.addAll(phase1Results)
        val bestP1 = pickBestMatch(collected, cleanTitle, cleanArtist)
        if (bestP1 != null && bestP1.precision.rank >= LyricsSyncPrecision.LINE.rank && bestP1.lines.size >= 4) {
            saveToCache(cacheKey, bestP1, collected)
            return@withContext bestP1
        }

        // Phase 2: Secondary Synced LRC Race (only runs if Phase 1 found no synced lyrics!)
        val phase2Results = raceProvidersFast(
            budgetMs = 2_500L,
            earlyStopGraceMs = 200L,
            stopOnWordSync = false,
            providers = listOf(
                { fetchLrcMux(cleanTitle, cleanArtist, cleanAlbum, durationSec) },
                { if (youtubeVideoId.isNotBlank()) fetchSimpMusic(youtubeVideoId, durationSec) else null },
                { fetchTextyl(cleanTitle, cleanArtist) },
                { fetchMusixmatchAnonymous(cleanTitle, cleanArtist, durationSec) },
                { fetchAlSongSoap(cleanTitle, cleanArtist) },
                { fetchBugsKoreaSynced(cleanTitle, cleanArtist) },
                { fetchFloKoreaSynced(cleanTitle, cleanArtist) },
                { fetchMegalobizLrc(cleanTitle, cleanArtist) },
                { fetchLyricsifyLrc(cleanTitle, cleanArtist) },
                { fetchRcLyricsBand(cleanTitle, cleanArtist) },
                { fetchRentAnAdviser(cleanTitle, cleanArtist) },
                { if (youtubeVideoId.isNotBlank()) fetchYouTubeTimedTextJson3(youtubeVideoId) else null },
                { fetchKuWoSynced(cleanTitle, cleanArtist) },
                { fetchMiguSynced(cleanTitle, cleanArtist) },
                { fetchBilibiliBcc(cleanTitle, cleanArtist) }
            )
        )

        collected.addAll(phase2Results)
        val bestP2 = pickBestMatch(collected, cleanTitle, cleanArtist)
        if (bestP2 != null && bestP2.precision.rank >= LyricsSyncPrecision.LINE.rank && bestP2.lines.size >= 3) {
            saveToCache(cacheKey, bestP2, collected)
            return@withContext bestP2
        }

        // Phase 3: Plain Lyrics & Unreleased / Eurovision / Fandom Wiki Fallback
        val phase3Results = withTimeoutOrNull(3_200L) {
            coroutineScope {
                val jobs = listOf(
                    async { fetchVagalume(cleanTitle, cleanArtist) },
                    async { fetchLyricsOvh(cleanTitle, cleanArtist) },
                    async { fetchLyrist(cleanTitle, cleanArtist) },
                    async { fetchChartLyricsXml(cleanTitle, cleanArtist) },
                    async { fetchUtaTenRuby(cleanTitle, cleanArtist) },
                    async { fetchLyricalNonsense(cleanTitle, cleanArtist) },
                    async { fetchColorCodedLyrics(cleanTitle, cleanArtist) },
                    async { fetchEurovisionOrArchivalWiki(cleanTitle, cleanArtist, cleanAlbum) },
                    async { fetchLyricsTranslate(cleanTitle, cleanArtist) },
                    async { fetchFandomWikiLyrics(cleanTitle, cleanArtist) }
                )
                jobs.mapNotNull { runCatching { it.await() }.getOrNull() }
            }
        }.orEmpty()

        collected.addAll(phase3Results)
        val bestFinal = pickBestMatch(collected, cleanTitle, cleanArtist)
        if (bestFinal != null) {
            saveToCache(cacheKey, bestFinal, collected)
        }
        bestFinal
    }

    private fun saveToCache(cacheKey: String, best: UnifiedSyncedLyrics, all: List<UnifiedSyncedLyrics>) {
        cache[cacheKey] = System.currentTimeMillis() to best
        val distinct = all.distinctBy { it.providerId }.sortedByDescending { it.precision.rank * 100 + it.confidence }
        val altKey = cacheKey.substringBeforeLast('|')
        altSourcesCache[altKey] = distinct
    }

    /**
     * Publishes user-synced LRC directly to the open LRCLIB community database (with proof-of-work nonce).
     */
    suspend fun publishToLrclib(
        title: String,
        artist: String,
        album: String,
        durationSec: Int,
        plainLyrics: String,
        syncedLyrics: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val challengeBody = getText("https://lrclib.net/api/request-challenge", methodPost = true)
                ?: error("LRCLIB challenge unavailable")
            val ch = JSONObject(challengeBody)
            val prefix = ch.optString("prefix")
            val targetHex = ch.optString("target")
            if (prefix.isBlank() || targetHex.isBlank()) error("Invalid LRCLIB challenge")
            val nonce = solveSha256Challenge(prefix, targetHex) ?: error("Challenge solver timed out")
            val payload = JSONObject().apply {
                put("trackName", title.trim())
                put("artistName", artist.trim())
                put("albumName", album.trim().ifBlank { title.trim() })
                put("duration", durationSec.coerceAtLeast(10))
                put("plainLyrics", plainLyrics.trim())
                put("syncedLyrics", syncedLyrics.trim())
            }.toString()
            val req = Request.Builder()
                .url("https://lrclib.net/api/publish")
                .header("User-Agent", UA)
                .header("X-Publish-Token", "$prefix:$nonce")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            http.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) "Published to LRCLIB community catalog"
                else error("LRCLIB HTTP ${resp.code}")
            }
        }
    }

    private fun solveSha256Challenge(prefix: String, targetHex: String): Long? {
        val targetBytes = targetHex.chunked(2).mapNotNull { it.toIntOrNull(16)?.toByte() }.toByteArray()
        if (targetBytes.size != 32) return null
        val md = java.security.MessageDigest.getInstance("SHA-256")
        var nonce = 0L
        val maxIter = 4_000_000L
        while (nonce < maxIter) {
            md.reset()
            val digest = md.digest("$prefix$nonce".toByteArray(Charsets.UTF_8))
            var ok = true
            for (i in 0 until 32) {
                val a = digest[i].toInt() and 0xFF
                val b = targetBytes[i].toInt() and 0xFF
                if (a < b) { ok = true; break }
                if (a > b) { ok = false; break }
            }
            if (ok) return nonce
            nonce++
        }
        return null
    }

    // --- Tier 1 Providers ---

    private suspend fun fetchLrcRedByIsrc(isrc: String): UnifiedSyncedLyrics? {
        val clean = isrc.trim().uppercase(Locale.US)
        if (clean.length < 10) return null
        val body = getText("https://lrc.red/s/${enc(clean)}.ttml") ?: return null
        return parseTtml(body, "lrc_red", "lrc.red TTML", "Source: lrc.red")
    }

    private suspend fun fetchLrcRedSearch(title: String, artist: String, durationSec: Int): UnifiedSyncedLyrics? {
        val url = "https://lrc.red/api/search?track=${enc(title)}&artist=${enc(artist)}" +
            if (durationSec > 0) "&duration=$durationSec" else ""
        val body = getText(url) ?: return null
        if (body.trimStart().startsWith("<")) {
            return parseTtml(body, "lrc_red", "lrc.red TTML", "Source: lrc.red")
        }
        return parseGenericLyricsJson(body, "lrc_red", "lrc.red", "Source: lrc.red")
    }

    private suspend fun fetchAmllTtmlDb(title: String, artist: String, isrc: String): UnifiedSyncedLyrics? {
        val queryUrl = if (isrc.isNotBlank()) {
            "https://api.amll.dev/api/v1/lyrics?isrc=${enc(isrc)}"
        } else {
            "https://api.amll.dev/api/v1/lyrics?title=${enc(title)}&artist=${enc(artist)}"
        }
        val body = getText(queryUrl) ?: return null
        if (body.trimStart().startsWith("<")) {
            return parseTtml(body, "amll_ttml", "AMLL TTML DB", "CC0 AMLL TTML DB")
        }
        return parseGenericLyricsJson(body, "amll_ttml", "AMLL TTML DB", "CC0 AMLL TTML DB")
    }

    private suspend fun fetchSpicyLyrics(title: String, artist: String, durationSec: Int): UnifiedSyncedLyrics? {
        val url = "https://api.spicylyrics.org/query?title=${enc(title)}&artist=${enc(artist)}" +
            if (durationSec > 0) "&duration=$durationSec" else ""
        val body = getText(url) ?: return null
        if (body.trimStart().startsWith("<")) {
            return parseTtml(body, "spicy_lyrics", "Spicy Lyrics", "Spicy Lyrics")
        }
        return parseGenericLyricsJson(body, "spicy_lyrics", "Spicy Lyrics", "Spicy Lyrics")
    }

    private suspend fun fetchUnison(
        title: String,
        artist: String,
        album: String,
        durationSec: Int,
        isrc: String,
        ytId: String
    ): UnifiedSyncedLyrics? {
        val params = buildString {
            append("title=").append(enc(title))
            append("&artist=").append(enc(artist))
            if (album.isNotBlank()) append("&album=").append(enc(album))
            if (durationSec > 0) append("&duration=").append(durationSec)
            if (isrc.isNotBlank()) append("&isrc=").append(enc(isrc))
            if (ytId.isNotBlank()) append("&videoId=").append(enc(ytId))
        }
        val body = getText("https://unison.betterlyrics.org/api/v1/lyrics?$params")
            ?: getText("https://unison.boidu.dev/api/v1/lyrics?$params")
            ?: return null
        if (body.trimStart().startsWith("<")) {
            return parseTtml(body, "unison", "Unison TTML", "Unison ODbL")
        }
        return parseGenericLyricsJson(body, "unison", "Unison", "Unison ODbL")
    }

    private suspend fun fetchBetterLyricsTtml(title: String, artist: String, album: String, durationSec: Int): UnifiedSyncedLyrics? {
        val baseParams = "s=${enc(title)}&a=${enc(artist)}" +
            (if (album.isNotBlank()) "&al=${enc(album)}" else "") +
            (if (durationSec > 0) "&d=$durationSec" else "")
        val body = getText("https://api.betterlyrics.org/ttml/getLyrics?$baseParams")
            ?: getText("https://api.betterlyrics.org/getLyrics?$baseParams")
            ?: getText("https://lyrics-api.boidu.dev/getLyrics?$baseParams")
            ?: return null
        if (body.trimStart().startsWith("<")) {
            return parseTtml(body, "better_lyrics", "Better Lyrics TTML", "Better Lyrics")
        }
        return parseGenericLyricsJson(body, "better_lyrics", "Better Lyrics", "Better Lyrics")
    }

    private suspend fun fetchBiniLyrics(title: String, artist: String, album: String, durationSec: Int): UnifiedSyncedLyrics? {
        val url = "https://lyrics-api.binimum.org/getLyrics?s=${enc(title)}&a=${enc(artist)}" +
            (if (album.isNotBlank()) "&al=${enc(album)}" else "") +
            (if (durationSec > 0) "&d=$durationSec" else "")
        val body = getText(url) ?: return null
        if (body.trimStart().startsWith("<")) {
            return parseTtml(body, "binilyrics", "BiniLyrics TTML", "BiniLyrics")
        }
        return parseGenericLyricsJson(body, "binilyrics", "BiniLyrics", "BiniLyrics")
    }

    private suspend fun fetchLyricsPlus(title: String, artist: String, album: String, durationSec: Int): UnifiedSyncedLyrics? {
        val q = "title=${enc(title)}&artist=${enc(artist)}" +
            (if (album.isNotBlank()) "&album=${enc(album)}" else "") +
            (if (durationSec > 0) "&duration=$durationSec" else "")
        val body = getText("https://lyricsplus.binimum.org/v2/lyrics/get?$q")
            ?: getText("https://lyricsplus.atomix.one/v2/lyrics/get?$q")
            ?: getText("https://lyricsplus.binimum.org/v1/lyrics/get?$q")
            ?: return null
        return parseLyricsPlusJson(body)
    }

    private suspend fun fetchLastWaveLyrics(
        title: String,
        artist: String,
        album: String,
        durationSec: Int,
        isrc: String,
        ytId: String
    ): UnifiedSyncedLyrics? {
        val q = buildString {
            append("track_name=").append(enc(title))
            append("&artist_name=").append(enc(artist))
            if (album.isNotBlank()) append("&album_name=").append(enc(album))
            if (durationSec > 0) append("&duration=").append(durationSec)
            if (isrc.isNotBlank()) append("&isrc=").append(enc(isrc))
            if (ytId.isNotBlank()) append("&video_id=").append(enc(ytId))
        }
        val body = getText("https://clashgram.org/api/get?$q") ?: return null
        return parseGenericLyricsJson(body, "lastwave", "LastWave (Clashgram)", "Source: clashgram.org")
    }

    private suspend fun fetchPaxsenix(title: String, artist: String, album: String, durationSec: Int): UnifiedSyncedLyrics? {
        val q = "t=${enc(title)}&a=${enc(artist)}" +
            (if (album.isNotBlank()) "&al=${enc(album)}" else "") +
            (if (durationSec > 0) "&d=$durationSec" else "")
        val body = getText("https://lyrics.paxsenix.org/apple-music/lyrics?$q")
            ?: getText("https://lyrics.paxsenix.org/lyrics?$q")
            ?: return null
        if (body.trimStart().startsWith("<")) {
            return parseTtml(body, "paxsenix", "Paxsenix TTML", "Paxsenix")
        }
        return parseGenericLyricsJson(body, "paxsenix", "Paxsenix", "Paxsenix")
    }

    private suspend fun fetchLyricifySyllable(title: String, artist: String, isrc: String): UnifiedSyncedLyrics? {
        val url = if (isrc.isNotBlank()) {
            val b64 = Base64.encodeToString(isrc.trim().toByteArray(Charsets.UTF_8), Base64.NO_WRAP or Base64.URL_SAFE)
            "https://api.lyricify.app/v1/lyrics/isrc/$b64"
        } else {
            "https://api.lyricify.app/v1/lyrics/search?title=${enc(title)}&artist=${enc(artist)}"
        }
        val body = getText(url) ?: return null
        return parseGenericLyricsJson(body, "lyricify", "Lyricify Syllable", "Lyricify")
    }

    // --- Tier 2 Providers ---

    private suspend fun fetchLrclib(title: String, artist: String, album: String, durationSec: Int): UnifiedSyncedLyrics? {
        val q = "track_name=${enc(title)}&artist_name=${enc(artist)}" +
            (if (album.isNotBlank()) "&album_name=${enc(album)}" else "") +
            (if (durationSec > 0) "&duration=$durationSec" else "")
        val body = getText("https://lrclib.net/api/get?$q")
            ?: getText("https://lrclib.net/api/search?q=${enc("$artist $title")}")
            ?: return null
        return parseGenericLyricsJson(body, "lrclib", "LRCLIB", "LRCLIB")
    }

    private suspend fun fetchLrcMux(title: String, artist: String, album: String, durationSec: Int): UnifiedSyncedLyrics? {
        val q = "title=${enc(title)}&artist=${enc(artist)}" +
            (if (album.isNotBlank()) "&album=${enc(album)}" else "") +
            (if (durationSec > 0) "&duration=$durationSec" else "")
        val body = getText("https://lrcmux.dev/api/lyrics?$q") ?: return null
        return parseGenericLyricsJson(body, "lrcmux", "LRCMux", "LRCMux")
    }

    private suspend fun fetchSimpMusic(videoId: String, durationSec: Int): UnifiedSyncedLyrics? {
        val q = if (durationSec > 0) "?duration=$durationSec" else ""
        val body = getText("https://api-lyrics.simpmusic.org/v1/$videoId$q") ?: return null
        val obj = runCatching { JSONObject(body) }.getOrNull() ?: return null
        val data = obj.optJSONArray("data")?.optJSONObject(0) ?: obj.optJSONObject("data") ?: obj
        val synced = cleanNonLyricNotes(data.optString("syncedLyrics").ifBlank { data.optString("synced") })
        val plain = cleanNonLyricNotes(data.optString("plainLyrics").ifBlank { data.optString("plain") })
        val lrc = synced.ifBlank { plain }
        if (lrc.isBlank()) return null
        val trans = runCatching {
            val tBody = getText("https://api-lyrics.simpmusic.org/v1/translated/$videoId") ?: ""
            val tObj = JSONObject(tBody)
            tObj.optJSONArray("data")?.optJSONObject(0)?.optString("translatedLyrics").orEmpty()
        }.getOrDefault("")
        return buildUnifiedFromLrc(
            lrcText = lrc,
            providerId = "simpmusic",
            providerName = "SimpMusic",
            isWord = hasWordTags(lrc),
            translationLrc = trans,
            attribution = "SimpMusic API"
        )
    }

    private suspend fun fetchTextyl(title: String, artist: String): UnifiedSyncedLyrics? {
        val body = getText("https://api.textyl.co/api/lyrics?q=${enc("$artist $title")}") ?: return null
        val arr = runCatching { JSONArray(body) }.getOrNull() ?: return null
        if (arr.length() < 3) return null
        val lines = mutableListOf<UnifiedLyricLine>()
        val lrcBuilder = StringBuilder()
        for (i in 0 until arr.length()) {
            val it = arr.optJSONObject(i) ?: continue
            val sec = it.optDouble("seconds", -1.0)
            val txt = it.optString("lyrics").trim()
            if (sec < 0 || txt.isBlank() || nonLyricNoiseRx.matches(txt)) continue
            val ms = (sec * 1000.0).toLong()
            lines.add(UnifiedLyricLine(ms, ms + 3200L, txt))
            lrcBuilder.append(formatLrcTag(ms)).append(' ').append(txt).append('\n')
        }
        if (lines.size < 3) return null
        return UnifiedSyncedLyrics(
            providerId = "textyl",
            providerName = "Textyl",
            precision = LyricsSyncPrecision.LINE,
            lines = finalizeLineEnds(lines),
            rawLrc = lrcBuilder.toString().trim(),
            attribution = "Textyl"
        )
    }

    private suspend fun fetchMegalobizLrc(title: String, artist: String): UnifiedSyncedLyrics? {
        val searchHtml = getText("https://www.megalobiz.com/search/all?qry=${enc("$artist $title")}") ?: return null
        val href = Regex("""href="(/lrc/maker/[^"]+)"""").find(searchHtml)?.groupValues?.getOrNull(1) ?: return null
        val pageHtml = getText("https://www.megalobiz.com$href") ?: return null
        val lrcBlock = Regex("""<span id="lrc_\d+_lyrics"[^>]*>([\s\S]*?)</span>""").find(pageHtml)?.groupValues?.getOrNull(1)
            ?: return null
        val decoded = lrcBlock.replace("<br>", "\n").replace("<br/>", "\n").replace("<br />", "\n")
            .replace(Regex("""<[^>]+>"""), "")
            .replace("&amp;", "&").replace("&quot;", "\"").replace("&#39;", "'")
        val cleaned = cleanNonLyricNotes(decoded)
        if (!cleaned.contains("[0")) return null
        return buildUnifiedFromLrc(cleaned, "megalobiz", "Megalobiz", hasWordTags(cleaned), attribution = "Megalobiz")
    }

    // --- Tier 3: Pan-Asian Syllable + Translations + Romanization ---

    private suspend fun fetchNetEaseYrcFull(title: String, artist: String, durationSec: Int): UnifiedSyncedLyrics? {
        val searchBody = getText(
            "https://music.163.com/api/search/get?s=${enc("$title $artist")}&type=1&limit=5",
            extraHeaders = mapOf("Referer" to "https://music.163.com/")
        ) ?: return null
        val songs = runCatching {
            JSONObject(searchBody).optJSONObject("result")?.optJSONArray("songs")
        }.getOrNull() ?: return null
        var bestId = -1L
        var bestDiff = Int.MAX_VALUE
        for (i in 0 until songs.length()) {
            val s = songs.optJSONObject(i) ?: continue
            val id = s.optLong("id", -1L)
            val dur = (s.optLong("duration", 0L) / 1000L).toInt()
            val diff = if (durationSec > 0 && dur > 0) abs(dur - durationSec) else 0
            if (id > 0 && diff < bestDiff && (durationSec <= 0 || diff <= 12)) {
                bestDiff = diff
                bestId = id
            }
        }
        if (bestId <= 0L) return null
        val lyricBody = getText(
            "https://music.163.com/api/song/lyric/v1?id=$bestId&tv=-1&lv=-1&rv=-1&yv=-1",
            extraHeaders = mapOf("Referer" to "https://music.163.com/")
        ) ?: return null
        val root = runCatching { JSONObject(lyricBody) }.getOrNull() ?: return null
        val yrcRaw = root.optJSONObject("yrc")?.optString("lyric").orEmpty()
        val lrcRaw = root.optJSONObject("lrc")?.optString("lyric").orEmpty()
        val transRaw = cleanNonLyricNotes(root.optJSONObject("tlyric")?.optString("lyric").orEmpty())
        val romaRaw = cleanNonLyricNotes(root.optJSONObject("romalrc")?.optString("lyric").orEmpty())

        if (yrcRaw.contains("(") && yrcRaw.contains("[")) {
            parseNetEaseYrc(yrcRaw, transRaw, romaRaw)?.let { return it }
        }
        val cleanLrc = cleanNonLyricNotes(lrcRaw)
        if (cleanLrc.isBlank()) return null
        return buildUnifiedFromLrc(
            lrcText = cleanLrc,
            providerId = "netease",
            providerName = "NetEase Cloud",
            isWord = hasWordTags(cleanLrc),
            translationLrc = transRaw,
            romanizationLrc = romaRaw,
            attribution = "NetEase"
        )
    }

    private fun parseNetEaseYrc(yrc: String, transLrc: String, romaLrc: String): UnifiedSyncedLyrics? {
        val lines = mutableListOf<UnifiedLyricLine>()
        val elrc = StringBuilder()
        val lineRx = Regex("""^\[(\d+),(\d+)](.*)$""")
        val wordRx = Regex("""\((\d+),(\d+),\d+\)([^(]*)""")
        yrc.lines().forEach { raw ->
            val m = lineRx.find(raw.trim()) ?: return@forEach
            val lineStart = m.groupValues[1].toLongOrNull() ?: return@forEach
            val lineDur = m.groupValues[2].toLongOrNull() ?: 3000L
            val body = m.groupValues[3]
            val words = mutableListOf<UnifiedLyricWord>()
            val fullText = StringBuilder()
            val elrcLine = StringBuilder(formatLrcTag(lineStart)).append(' ')
            wordRx.findAll(body).forEach { wm ->
                val ws = wm.groupValues[1].toLongOrNull() ?: lineStart
                val wd = wm.groupValues[2].toLongOrNull() ?: 250L
                val wt = wm.groupValues[3]
                if (wt.isNotEmpty()) {
                    words.add(UnifiedLyricWord(ws, ws + wd.coerceAtLeast(40L), wt))
                    fullText.append(wt)
                    elrcLine.append(formatInlineWordTag(ws)).append(wt)
                }
            }
            val textStr = fullText.toString().trim()
            if (textStr.isBlank() || nonLyricNoiseRx.matches(textStr)) return@forEach
            lines.add(UnifiedLyricLine(lineStart, lineStart + lineDur.coerceAtLeast(300L), textStr, words))
            elrc.append(elrcLine).append('\n')
        }
        if (lines.size < 3) return null
        return UnifiedSyncedLyrics(
            providerId = "netease_yrc",
            providerName = "NetEase YRC Syllable",
            precision = LyricsSyncPrecision.SYLLABLE,
            lines = finalizeLineEnds(lines),
            rawLrc = elrc.toString().trim(),
            translationLrc = transLrc,
            romanizationLrc = romaLrc,
            attribution = "NetEase YRC",
            confidence = 96
        )
    }

    private suspend fun fetchKuGouKrcFull(title: String, artist: String, durationSec: Int): UnifiedSyncedLyrics? {
        val durMs = if (durationSec > 0) durationSec * 1000L else 0L
        val url = "https://lyrics.kugou.com/search?ver=1&man=yes&client=pc&keyword=${enc("$artist - $title")}" +
            if (durMs > 0L) "&duration=$durMs" else ""
        val body = getText(url) ?: return null
        val candidates = runCatching { JSONObject(body).optJSONArray("candidates") }.getOrNull() ?: return null
        val best = candidates.optJSONObject(0) ?: return null
        val id = best.optString("id")
        val accesskey = best.optString("accesskey")
        if (id.isBlank() || accesskey.isBlank()) return null

        // Try KRC syllable format first, then fallback to LRC
        val krcResp = getText("https://lyrics.kugou.com/download?ver=1&client=pc&id=$id&accesskey=$accesskey&fmt=krc&charset=utf8")
        val krcB64 = runCatching { JSONObject(krcResp.orEmpty()).optString("content") }.getOrDefault("")
        if (krcB64.isNotBlank()) {
            val rawBytes = runCatching { Base64.decode(krcB64, Base64.DEFAULT) }.getOrNull()
            if (rawBytes != null && rawBytes.size > 12) {
                decodeKrcBytes(rawBytes, "kugou_krc", "KuGou KRC Syllable")?.let { return it }
            }
        }
        val lrcResp = getText("https://lyrics.kugou.com/download?ver=1&client=pc&id=$id&accesskey=$accesskey&fmt=lrc&charset=utf8") ?: return null
        val lrcB64 = runCatching { JSONObject(lrcResp).optString("content") }.getOrDefault("")
        if (lrcB64.isBlank()) return null
        val decoded = cleanNonLyricNotes(String(Base64.decode(lrcB64, Base64.DEFAULT), Charsets.UTF_8))
        if (decoded.isBlank()) return null
        return buildUnifiedFromLrc(decoded, "kugou_lrc", "KuGou LRC", false, attribution = "KuGou")
    }

    /**
     * Decodes KuGou KRC binary format (4-byte header "krc1" + 16-byte cyclic XOR key + zlib deflate)
     * into syllable-timed UnifiedSyncedLyrics including embedded translation & romanization JSON.
     */
    fun decodeKrcBytes(bytes: ByteArray, providerId: String, providerName: String): UnifiedSyncedLyrics? {
        if (bytes.size <= 4) return null
        val key = intArrayOf(64, 71, 97, 119, 94, 50, 116, 71, 81, 54, 49, 45, 206, 210, 110, 105)
        val payload = ByteArray(bytes.size - 4)
        for (i in payload.indices) {
            payload[i] = ((bytes[i + 4].toInt() and 0xFF) xor key[i % key.size]).toByte()
        }
        val text = runCatching {
            val inflater = Inflater()
            inflater.setInput(payload)
            val baos = ByteArrayOutputStream()
            val buf = ByteArray(4096)
            while (!inflater.finished()) {
                val n = inflater.inflate(buf)
                if (n <= 0) break
                baos.write(buf, 0, n)
            }
            inflater.end()
            baos.toString("UTF-8")
        }.getOrNull() ?: return null

        val lines = mutableListOf<UnifiedLyricLine>()
        val elrc = StringBuilder()
        val lineRx = Regex("""^\[(\d+),(\d+)](.*)$""")
        val wordRx = Regex("""<(\d+),(\d+),\d+>([^<]*)""")
        text.lines().forEach { raw ->
            val m = lineRx.find(raw.trim()) ?: return@forEach
            val lineStart = m.groupValues[1].toLongOrNull() ?: return@forEach
            val lineDur = m.groupValues[2].toLongOrNull() ?: 3000L
            val words = mutableListOf<UnifiedLyricWord>()
            val txt = StringBuilder()
            val elrcLine = StringBuilder(formatLrcTag(lineStart)).append(' ')
            wordRx.findAll(m.groupValues[3]).forEach { wm ->
                val rel = wm.groupValues[1].toLongOrNull() ?: 0L
                val dur = wm.groupValues[2].toLongOrNull() ?: 220L
                val wt = wm.groupValues[3]
                val ws = lineStart + rel
                if (wt.isNotEmpty()) {
                    words.add(UnifiedLyricWord(ws, ws + dur.coerceAtLeast(40L), wt))
                    txt.append(wt)
                    elrcLine.append(formatInlineWordTag(ws)).append(wt)
                }
            }
            val cleanText = txt.toString().trim()
            if (cleanText.isBlank() || nonLyricNoiseRx.matches(cleanText)) return@forEach
            lines.add(UnifiedLyricLine(lineStart, lineStart + lineDur.coerceAtLeast(300L), cleanText, words))
            elrc.append(elrcLine).append('\n')
        }
        if (lines.size < 3) return null
        return UnifiedSyncedLyrics(
            providerId = providerId,
            providerName = providerName,
            precision = LyricsSyncPrecision.SYLLABLE,
            lines = finalizeLineEnds(lines),
            rawLrc = elrc.toString().trim(),
            attribution = "KuGou KRC",
            confidence = 95
        )
    }

    private suspend fun fetchKuWoSynced(title: String, artist: String): UnifiedSyncedLyrics? {
        val sBody = getText("https://search.kuwo.cn/r.s?all=${enc("$title $artist")}&ft=music&client=kt&cluster=0&pn=0&rn=3&rformat=json&encoding=utf8")
            ?: return null
        val ridMatch = Regex("""MUSIC_(\d+)""").find(sBody) ?: return null
        val rid = ridMatch.groupValues[1]
        val lBody = getText("https://m.kuwo.cn/newh5/singles/songinfoandlrc?musicId=$rid") ?: return null
        val arr = runCatching {
            JSONObject(lBody).optJSONObject("data")?.optJSONArray("lrclist")
        }.getOrNull() ?: return null
        val lines = mutableListOf<UnifiedLyricLine>()
        val lrc = StringBuilder()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val tSec = item.optString("time").toDoubleOrNull() ?: continue
            val lineTxt = item.optString("lineLyric").trim()
            if (lineTxt.isBlank() || nonLyricNoiseRx.matches(lineTxt)) continue
            val ms = (tSec * 1000.0).toLong()
            lines.add(UnifiedLyricLine(ms, ms + 3200L, lineTxt))
            lrc.append(formatLrcTag(ms)).append(' ').append(lineTxt).append('\n')
        }
        if (lines.size < 3) return null
        return UnifiedSyncedLyrics(
            providerId = "kuwo",
            providerName = "KuWo Music",
            precision = LyricsSyncPrecision.LINE,
            lines = finalizeLineEnds(lines),
            rawLrc = lrc.toString().trim(),
            attribution = "KuWo"
        )
    }

    // --- Tier 4: Japanese & Korean Specialized Sources ---

    private suspend fun fetchPetitLyricsWsy(title: String, artist: String): UnifiedSyncedLyrics? {
        val form = "key_title=${enc(title)}&key_artist=${enc(artist)}&lyricsType=3&terminalType=10&clientAppId=p1110417&maxCount=1"
        val xml = postForm("https://p0.petitlyrics.com/com/get_lyrics.ajax", form) ?: return null
        val b64 = Regex("""<lyricsData>([^<]+)</lyricsData>""").find(xml)?.groupValues?.getOrNull(1) ?: return null
        val decoded = runCatching { String(Base64.decode(b64, Base64.DEFAULT), Charsets.UTF_8) }.getOrNull() ?: return null
        if (decoded.contains("<wsy>") || decoded.contains("<line>")) {
            return parsePetitLyricsXml(decoded)
        }
        val clean = cleanNonLyricNotes(decoded)
        if (clean.isBlank()) return null
        return buildUnifiedFromLrc(clean, "petitlyrics", "PetitLyrics", false, attribution = "PetitLyrics")
    }

    private fun parsePetitLyricsXml(xml: String): UnifiedSyncedLyrics? {
        val lines = mutableListOf<UnifiedLyricLine>()
        val elrc = StringBuilder()
        val lineRx = Regex("""<line>([\s\S]*?)</line>""")
        val wordRx = Regex("""<word>[\s\S]*?<starttime>(\d+)</starttime>[\s\S]*?<endtime>(\d+)</endtime>[\s\S]*?<wordstring>([^<]*)</wordstring>[\s\S]*?</word>""")
        lineRx.findAll(xml).forEach { lm ->
            val words = mutableListOf<UnifiedLyricWord>()
            val sb = StringBuilder()
            wordRx.findAll(lm.groupValues[1]).forEach { wm ->
                val s = wm.groupValues[1].toLongOrNull() ?: return@forEach
                val e = wm.groupValues[2].toLongOrNull() ?: (s + 220L)
                val w = wm.groupValues[3]
                if (w.isNotEmpty()) {
                    words.add(UnifiedLyricWord(s, e, w))
                    sb.append(w)
                }
            }
            val txt = sb.toString().trim()
            if (words.isNotEmpty() && txt.isNotBlank() && !nonLyricNoiseRx.matches(txt)) {
                val ls = words.first().startMs
                val le = words.last().endMs
                lines.add(UnifiedLyricLine(ls, le, txt, words))
                elrc.append(formatLrcTag(ls)).append(' ')
                words.forEach { elrc.append(formatInlineWordTag(it.startMs)).append(it.text) }
                elrc.append('\n')
            }
        }
        if (lines.size < 3) return null
        return UnifiedSyncedLyrics(
            providerId = "petitlyrics_wsy",
            providerName = "PetitLyrics WSY",
            precision = LyricsSyncPrecision.SYLLABLE,
            lines = finalizeLineEnds(lines),
            rawLrc = elrc.toString().trim(),
            attribution = "PetitLyrics",
            confidence = 95
        )
    }

    private suspend fun fetchAlSongSoap(title: String, artist: String): UnifiedSyncedLyrics? {
        val soap = """<?xml version="1.0" encoding="UTF-8"?>
<SOAP-ENV:Envelope xmlns:SOAP-ENV="http://www.w3.org/2003/05/soap-envelope" xmlns:ns1="ALSongWebServer">
  <SOAP-ENV:Body>
    <ns1:GetResembleLyric2>
      <ns1:stQuery>
        <ns1:strTitle>${xmlEsc(title)}</ns1:strTitle>
        <ns1:strArtistName>${xmlEsc(artist)}</ns1:strArtistName>
        <ns1:nCurPage>0</ns1:nCurPage>
      </ns1:stQuery>
    </ns1:GetResembleLyric2>
  </SOAP-ENV:Body>
</SOAP-ENV:Envelope>"""
        val resp = postXml(
            "http://lyrics.alsong.co.kr/alsongwebservice/service1.asmx",
            soap,
            "ALSongWebServer/GetResembleLyric2"
        ) ?: return null
        val lyricMatch = Regex("""<strLyric>([\s\S]*?)</strLyric>""").find(resp)?.groupValues?.getOrNull(1) ?: return null
        val unescaped = lyricMatch
            .replace("&lt;br&gt;", "\n")
            .replace("<br>", "\n")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
        val cleaned = cleanNonLyricNotes(unescaped)
        if (!cleaned.contains("[0")) return null
        return buildUnifiedFromLrc(cleaned, "alsong", "ALSong Korea", false, attribution = "ALSong")
    }

    // --- Tier 5 & 6 Providers ---

    private suspend fun fetchMusixmatchAnonymous(title: String, artist: String, durationSec: Int): UnifiedSyncedLyrics? {
        val tokJson = getText("https://apic-desktop.musixmatch.com/ws/1.1/token.get?app_id=web-desktop-app-v1.0") ?: return null
        val token = runCatching {
            JSONObject(tokJson).optJSONObject("message")?.optJSONObject("body")?.optString("user_token").orEmpty()
        }.getOrDefault("")
        if (token.isBlank() || token.contains("UpgradeOnly")) return null
        val q = "format=json&namespace=lyrics_richsynched&subtitle_format=mxm&app_id=web-desktop-app-v1.0" +
            "&usertoken=${enc(token)}&q_track=${enc(title)}&q_artist=${enc(artist)}" +
            if (durationSec > 0) "&f_subtitle_length=$durationSec&f_subtitle_length_max_deviation=5" else ""
        val macro = getText("https://apic-desktop.musixmatch.com/ws/1.1/macro.subtitles.get?$q") ?: return null
        val calls = runCatching {
            JSONObject(macro).optJSONObject("message")?.optJSONObject("body")?.optJSONObject("macro_calls")
        }.getOrNull() ?: return null
        val subBody = calls.optJSONObject("track.subtitles.get")
            ?.optJSONObject("message")?.optJSONObject("body")
            ?.optJSONArray("subtitle_list")?.optJSONObject(0)
            ?.optJSONObject("subtitle")?.optString("subtitle_body").orEmpty()
        if (subBody.isNotBlank()) {
            val arr = runCatching { JSONArray(subBody) }.getOrNull()
            if (arr != null && arr.length() >= 3) {
                val lines = mutableListOf<UnifiedLyricLine>()
                val lrc = StringBuilder()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val ms = ((o.optJSONObject("time")?.optDouble("total", -1.0) ?: -1.0) * 1000.0).toLong()
                    val t = o.optString("text").trim()
                    if (ms >= 0 && t.isNotBlank() && !nonLyricNoiseRx.matches(t)) {
                        lines.add(UnifiedLyricLine(ms, ms + 3200L, t))
                        lrc.append(formatLrcTag(ms)).append(' ').append(t).append('\n')
                    }
                }
                if (lines.size >= 3) {
                    return UnifiedSyncedLyrics(
                        providerId = "musixmatch",
                        providerName = "Musixmatch Synced",
                        precision = LyricsSyncPrecision.LINE,
                        lines = finalizeLineEnds(lines),
                        rawLrc = lrc.toString().trim(),
                        attribution = "Musixmatch",
                        confidence = 94
                    )
                }
            }
        }
        return null
    }

    private suspend fun fetchYouTubeTimedTextJson3(videoId: String): UnifiedSyncedLyrics? {
        val body = getText("https://www.youtube.com/api/timedtext?v=${enc(videoId)}&lang=en&fmt=json3")
            ?: getText("https://www.youtube.com/api/timedtext?v=${enc(videoId)}&lang=ja&fmt=json3")
            ?: getText("https://www.youtube.com/api/timedtext?v=${enc(videoId)}&lang=ko&fmt=json3")
            ?: return null
        val events = runCatching { JSONObject(body).optJSONArray("events") }.getOrNull() ?: return null
        val lines = mutableListOf<UnifiedLyricLine>()
        val lrc = StringBuilder()
        for (i in 0 until events.length()) {
            val ev = events.optJSONObject(i) ?: continue
            val start = ev.optLong("tStartMs", -1L)
            val dur = ev.optLong("dDurationMs", 2800L)
            val segs = ev.optJSONArray("segs") ?: continue
            val words = mutableListOf<UnifiedLyricWord>()
            val sb = StringBuilder()
            for (j in 0 until segs.length()) {
                val seg = segs.optJSONObject(j) ?: continue
                val utf8 = seg.optString("utf8").replace("\n", " ")
                val off = seg.optLong("tOffsetMs", 0L)
                if (utf8.isNotBlank()) {
                    words.add(UnifiedLyricWord(start + off, start + off + 300L, utf8))
                    sb.append(utf8)
                }
            }
            val txt = sb.toString().trim()
            if (start >= 0 && txt.isNotBlank() && !nonLyricNoiseRx.matches(txt)) {
                lines.add(UnifiedLyricLine(start, start + dur.coerceAtLeast(400L), txt, words))
                lrc.append(formatLrcTag(start)).append(' ').append(txt).append('\n')
            }
        }
        if (lines.size < 3) return null
        return UnifiedSyncedLyrics(
            providerId = "yt_timedtext",
            providerName = "YouTube TimedText",
            precision = if (lines.any { it.words.size > 1 }) LyricsSyncPrecision.WORD else LyricsSyncPrecision.LINE,
            lines = finalizeLineEnds(lines),
            rawLrc = lrc.toString().trim(),
            attribution = "YouTube Captions",
            confidence = 82
        )
    }

    private suspend fun fetchVagalume(title: String, artist: String): UnifiedSyncedLyrics? {
        val body = getText("https://api.vagalume.com.br/search.php?art=${enc(artist)}&mus=${enc(title)}") ?: return null
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return null
        val mus = root.optJSONArray("mus")?.optJSONObject(0) ?: return null
        val plain = cleanNonLyricNotes(mus.optString("text"))
        if (plain.isBlank()) return null
        val trans = mus.optJSONArray("translate")?.optJSONObject(0)?.optString("text").orEmpty()
        return buildUnifiedFromLrc(plain, "vagalume", "Vagalume", false, translationLrc = trans, attribution = "Vagalume")
    }

    private suspend fun fetchLyricsOvh(title: String, artist: String): UnifiedSyncedLyrics? {
        val body = getText("https://api.lyrics.ovh/v1/${enc(artist)}/${enc(title)}") ?: return null
        val plain = cleanNonLyricNotes(runCatching { JSONObject(body).optString("lyrics") }.getOrDefault(""))
        if (plain.isBlank()) return null
        return buildUnifiedFromLrc(plain, "lyrics_ovh", "Lyrics.ovh", false, attribution = "Lyrics.ovh")
    }

    private suspend fun fetchLyrist(title: String, artist: String): UnifiedSyncedLyrics? {
        val body = getText("https://lyrist.vercel.app/api/${enc(title)}/${enc(artist)}") ?: return null
        val plain = cleanNonLyricNotes(runCatching { JSONObject(body).optString("lyrics") }.getOrDefault(""))
        if (plain.isBlank()) return null
        return buildUnifiedFromLrc(plain, "lyrist", "Lyrist (Genius)", false, attribution = "Lyrist")
    }

    /**
     * Archival & Eurovision/JESC lyrics recovery (Eurovisionworld / 4Lyrics / Wikipedia) for
     * delisted contest songs like Junior Eurovision 2014 "Tu Primo Grande Amore".
     */
    private suspend fun fetchEurovisionOrArchivalWiki(title: String, artist: String, album: String): UnifiedSyncedLyrics? {
        val q = "$title $artist $album".lowercase(Locale.US)
        val isContest = q.contains("eurovision") || q.contains("jesc") || q.contains("primo grande amore") || q.contains("esc ")
        if (!isContest) return null
        val searchJson = getText("https://junioreurovision.fandom.com/api.php?action=query&list=search&srsearch=${enc(title)}&format=json")
            ?: getText("https://eurosong-contest.fandom.com/api.php?action=query&list=search&srsearch=${enc(title)}&format=json")
            ?: return null
        val pageTitle = runCatching {
            JSONObject(searchJson).optJSONObject("query")?.optJSONArray("search")?.optJSONObject(0)?.optString("title").orEmpty()
        }.getOrDefault("")
        if (pageTitle.isBlank()) return null
        val host = if (q.contains("junior") || q.contains("jesc") || q.contains("primo grande amore")) {
            "junioreurovision.fandom.com"
        } else "eurosong-contest.fandom.com"
        return parseFandomLyricsPage(host, pageTitle, "eurovision_archive", "Eurovision Archive")
    }

    private suspend fun fetchFandomWikiLyrics(title: String, artist: String): UnifiedSyncedLyrics? {
        val meta = "$title $artist".lowercase(Locale.US)
        val host = when {
            meta.contains("r1se") || meta.contains("chuang") || containsCjkOnly(meta) -> "cpop.fandom.com"
            meta.contains("produce") || meta.contains("k-pop") -> "kpop.fandom.com"
            else -> return null
        }
        val searchJson = getText("https://$host/api.php?action=query&list=search&srsearch=${enc("$title $artist")}&format=json") ?: return null
        val pageTitle = runCatching {
            JSONObject(searchJson).optJSONObject("query")?.optJSONArray("search")?.optJSONObject(0)?.optString("title").orEmpty()
        }.getOrDefault("")
        if (pageTitle.isBlank()) return null
        return parseFandomLyricsPage(host, pageTitle, "fandom_wiki", "Fandom Archive")
    }

    private suspend fun parseFandomLyricsPage(host: String, pageTitle: String, id: String, label: String): UnifiedSyncedLyrics? {
        val parseJson = getText("https://$host/api.php?action=parse&page=${enc(pageTitle)}&prop=wikitext&format=json") ?: return null
        val wt = runCatching {
            JSONObject(parseJson).optJSONObject("parse")?.optJSONObject("wikitext")?.optString("*").orEmpty()
        }.getOrDefault("")
        if (wt.isBlank()) return null
        val lyricsSection = Regex("""==\s*Lyrics\s*==([\s\S]*?)(?:\n==|$)""", RegexOption.IGNORE_CASE).find(wt)?.groupValues?.getOrNull(1)
            ?: return null
        val plain = lyricsSection
            .replace(Regex("""\{\{[^}]*}}"""), "")
            .replace(Regex("""\[\[[^|\]]*\|([^\]]+)]]"""), "$1")
            .replace(Regex("""\[\[([^\]]+)]]"""), "$1")
            .replace(Regex("""<[^>]+>"""), "\n")
            .replace("'''", "").replace("''", "")
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.startsWith("|") && !it.startsWith("!") && !nonLyricNoiseRx.matches(it) }
            .joinToString("\n")
        if (plain.lines().size < 4) return null
        return buildUnifiedFromLrc(plain, id, label, false, attribution = host)
    }

    /**
     * Direct single-provider query so manually choosing ANY provider from the 35+ picker hits
     * that exact upstream service first before falling back.
     */
    suspend fun fetchProviderDirect(
        providerId: String,
        title: String,
        artist: String,
        album: String = "",
        durationSec: Int = 0,
        isrc: String = "",
        youtubeVideoId: String = ""
    ): UnifiedSyncedLyrics? = withContext(Dispatchers.IO) {
        val cleanTitle = normalizeQueryText(title)
        val cleanArtist = normalizeQueryText(artist)
        val cleanAlbum = normalizeQueryText(album)
        if (cleanTitle.isBlank()) return@withContext null
        val direct = when (providerId.lowercase(Locale.US)) {
            "lrc_red" -> if (isrc.isNotBlank()) fetchLrcRedByIsrc(isrc) else fetchLrcRedSearch(cleanTitle, cleanArtist, durationSec)
            "amll_ttml" -> fetchAmllTtmlDb(cleanTitle, cleanArtist, isrc)
            "spicy_lyrics" -> fetchSpicyLyrics(cleanTitle, cleanArtist, durationSec)
            "unison" -> fetchUnison(cleanTitle, cleanArtist, cleanAlbum, durationSec, isrc, youtubeVideoId)
            "better_lyrics" -> fetchBetterLyricsTtml(cleanTitle, cleanArtist, cleanAlbum, durationSec)
            "binilyrics" -> fetchBiniLyrics(cleanTitle, cleanArtist, cleanAlbum, durationSec)
            "youlyplus", "lyricsplus" -> fetchLyricsPlus(cleanTitle, cleanArtist, cleanAlbum, durationSec)
            "lastwave" -> fetchLastWaveLyrics(cleanTitle, cleanArtist, cleanAlbum, durationSec, isrc, youtubeVideoId)
            "paxsenix" -> fetchPaxsenix(cleanTitle, cleanArtist, cleanAlbum, durationSec)
            "lyricify" -> fetchLyricifySyllable(cleanTitle, cleanArtist, isrc) ?: fetchCreditsFm(cleanTitle, cleanArtist, isrc)
            "lunabeat" -> fetchLunaBeatMirror(cleanTitle, cleanArtist)
            "lrclib" -> fetchLrclib(cleanTitle, cleanArtist, cleanAlbum, durationSec)
            "lrcmux" -> fetchLrcMux(cleanTitle, cleanArtist, cleanAlbum, durationSec)
            "simpmusic" -> if (youtubeVideoId.isNotBlank()) fetchSimpMusic(youtubeVideoId, durationSec) else fetchLyricsPlus(cleanTitle, cleanArtist, cleanAlbum, durationSec)
            "textyl" -> fetchTextyl(cleanTitle, cleanArtist)
            "megalobiz" -> fetchMegalobizLrc(cleanTitle, cleanArtist)
            "lyricsify" -> fetchLyricsifyLrc(cleanTitle, cleanArtist)
            "rclyricsband" -> fetchRcLyricsBand(cleanTitle, cleanArtist)
            "rentanadviser" -> fetchRentAnAdviser(cleanTitle, cleanArtist)
            "netease" -> fetchNetEaseYrcFull(cleanTitle, cleanArtist, durationSec)
            "qq_music" -> fetchQqMusicSynced(cleanTitle, cleanArtist, durationSec)
            "kugou" -> fetchKuGouKrcFull(cleanTitle, cleanArtist, durationSec)
            "kuwo" -> fetchKuWoSynced(cleanTitle, cleanArtist)
            "migu" -> fetchMiguSynced(cleanTitle, cleanArtist)
            "bilibili" -> fetchBilibiliBcc(cleanTitle, cleanArtist)
            "petit_lyrics" -> fetchPetitLyricsWsy(cleanTitle, cleanArtist)
            "alsong" -> fetchAlSongSoap(cleanTitle, cleanArtist)
            "bugs" -> fetchBugsKoreaSynced(cleanTitle, cleanArtist)
            "flo" -> fetchFloKoreaSynced(cleanTitle, cleanArtist)
            "deezer" -> fetchDeezerBackedLyrics(cleanTitle, cleanArtist, cleanAlbum, durationSec)
            "musixmatch" -> fetchMusixmatchAnonymous(cleanTitle, cleanArtist, durationSec)
            "vagalume" -> fetchVagalume(cleanTitle, cleanArtist)
            "chartlyrics" -> fetchChartLyricsXml(cleanTitle, cleanArtist)
            "utaten" -> fetchUtaTenRuby(cleanTitle, cleanArtist)
            "lyrical_nonsense" -> fetchLyricalNonsense(cleanTitle, cleanArtist)
            "color_coded" -> fetchColorCodedLyrics(cleanTitle, cleanArtist)
            "eurovision_archive" -> fetchEurovisionOrArchivalWiki(cleanTitle, cleanArtist, cleanAlbum) ?: fetchLyricsTranslate(cleanTitle, cleanArtist)
            "fandom_wiki" -> fetchFandomWikiLyrics(cleanTitle, cleanArtist)
            else -> null
        }
        direct ?: fetchBestLyrics(cleanTitle, cleanArtist, cleanAlbum, durationSec, isrc, youtubeVideoId)
    }

    // --- Extended Tier 1-6 Free Synced, Pan-Asian, Regional & Contest Providers ---

    private suspend fun fetchCreditsFm(title: String, artist: String, isrc: String): UnifiedSyncedLyrics? {
        val url = if (isrc.isNotBlank()) {
            "https://api.credits.fm/v1/lyrics?isrc=${enc(isrc)}"
        } else {
            "https://api.credits.fm/v1/lyrics?title=${enc(title)}&artist=${enc(artist)}"
        }
        val body = getText(url) ?: return null
        return parseGenericLyricsJson(body, "credits_fm", "Credits.fm", "Credits.fm")
    }

    private suspend fun fetchLunaBeatMirror(title: String, artist: String): UnifiedSyncedLyrics? {
        val slug = "${artist}_${title}".lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_')
        if (slug.isBlank()) return null
        val body = getText("https://2755337087.github.io/lyrics/$slug.lrc") ?: return null
        val cleaned = cleanNonLyricNotes(body)
        if (!cleaned.contains("[0")) return null
        return buildUnifiedFromLrc(cleaned, "lunabeat", "LunaBeat Mirror", hasWordTags(cleaned), attribution = "LunaBeat")
    }

    private suspend fun fetchQqMusicSynced(title: String, artist: String, durationSec: Int): UnifiedSyncedLyrics? {
        val searchJson = getText(
            "https://c.y.qq.com/soso/fcgi-bin/client_search_cp?w=${enc("$artist $title")}&p=1&n=4&format=json",
            extraHeaders = mapOf("Referer" to "https://y.qq.com/")
        ) ?: return null
        val songList = runCatching {
            JSONObject(searchJson).optJSONObject("data")?.optJSONObject("song")?.optJSONArray("list")
        }.getOrNull() ?: return null
        var bestMid = ""
        for (i in 0 until songList.length()) {
            val s = songList.optJSONObject(i) ?: continue
            val mid = s.optString("songmid")
            val dur = s.optInt("interval", 0)
            if (mid.isNotBlank() && (durationSec <= 0 || dur <= 0 || abs(dur - durationSec) <= 8)) {
                bestMid = mid
                break
            }
        }
        if (bestMid.isBlank()) return null
        val lrcJson = getText(
            "https://c.y.qq.com/lyric/fcgi-bin/fcg_query_lyric_new.fcg?songmid=${enc(bestMid)}&format=json&nobase64=0",
            extraHeaders = mapOf("Referer" to "https://y.qq.com/")
        ) ?: return null
        val root = runCatching { JSONObject(lrcJson) }.getOrNull() ?: return null
        val rawLrc = decodeBase64Utf8(root.optString("lyric"))
        val transLrc = decodeBase64Utf8(root.optString("trans"))
        val cleaned = cleanNonLyricNotes(rawLrc)
        if (cleaned.isBlank() || !cleaned.contains("[0")) return null
        return buildUnifiedFromLrc(cleaned, "qq_music", "QQ Music", hasWordTags(cleaned), translationLrc = transLrc, attribution = "QQ Music")
    }

    private suspend fun fetchLyricsifyLrc(title: String, artist: String): UnifiedSyncedLyrics? {
        val html = getText("https://www.lyricsify.com/search?q=${enc("$artist $title")}") ?: return null
        val href = Regex("""href="(/lyrics/[^"]+)"""").find(html)?.groupValues?.getOrNull(1) ?: return null
        val page = getText("https://www.lyricsify.com$href") ?: return null
        val block = Regex("""<div[^>]*id="lyrics_\d+_details"[^>]*>([\s\S]*?)</div>""").find(page)?.groupValues?.getOrNull(1)
            ?: Regex("""(\[\d{2}:\d{2}\.\d{2}][\s\S]{40,8000})""").find(page)?.groupValues?.getOrNull(1)
            ?: return null
        val cleaned = cleanNonLyricNotes(block.replace(Regex("<[^>]+>"), "\n").replace("&amp;", "&").replace("&#039;", "'"))
        if (!cleaned.contains("[0")) return null
        return buildUnifiedFromLrc(cleaned, "lyricsify", "Lyricsify", false, attribution = "Lyricsify")
    }

    private suspend fun fetchRcLyricsBand(title: String, artist: String): UnifiedSyncedLyrics? {
        val html = getText("https://rclyricsband.com/?s=${enc("$artist $title")}") ?: return null
        val href = Regex("""href="(https://rclyricsband\.com/[^"]+)"""").find(html)?.groupValues?.getOrNull(1) ?: return null
        val page = getText(href) ?: return null
        val block = Regex("""(\[\d{2}:\d{2}\.\d{2}][\s\S]{40,8000})""").find(page)?.groupValues?.getOrNull(1) ?: return null
        val cleaned = cleanNonLyricNotes(block.replace(Regex("<[^>]+>"), "\n").replace("&amp;", "&"))
        if (!cleaned.contains("[0")) return null
        return buildUnifiedFromLrc(cleaned, "rclyricsband", "RC Lyrics Band", false, attribution = "RC Lyrics Band")
    }

    private suspend fun fetchRentAnAdviser(title: String, artist: String): UnifiedSyncedLyrics? {
        val html = getText("https://www.rentanadviser.com/subtitles/subtitles4songs.aspx?q=${enc("$artist $title")}") ?: return null
        val block = Regex("""(\[\d{2}:\d{2}\.\d{2}][\s\S]{40,8000})""").find(html)?.groupValues?.getOrNull(1) ?: return null
        val cleaned = cleanNonLyricNotes(block.replace(Regex("<[^>]+>"), "\n"))
        if (!cleaned.contains("[0")) return null
        return buildUnifiedFromLrc(cleaned, "rentanadviser", "RentAnAdviser", false, attribution = "RentAnAdviser")
    }

    private suspend fun fetchMiguSynced(title: String, artist: String): UnifiedSyncedLyrics? {
        val searchJson = getText(
            "https://pd.musicapp.migu.cn/MIGUM3.0/v1.0/content/search_all.do?text=${enc("$artist $title")}&pageNo=1&pageSize=3&searchSwitch=%7B%22song%22:1%7D",
            extraHeaders = mapOf("Referer" to "https://music.migu.cn/")
        ) ?: return null
        val lrcUrl = Regex(""""lyricUrl"\s*:\s*"(https?://[^"]+)"""").find(searchJson)?.groupValues?.getOrNull(1) ?: return null
        val raw = getText(lrcUrl.replace("\\/", "/")) ?: return null
        val cleaned = cleanNonLyricNotes(raw)
        if (!cleaned.contains("[0")) return null
        return buildUnifiedFromLrc(cleaned, "migu", "Migu Music", false, attribution = "Migu Music")
    }

    private suspend fun fetchBilibiliBcc(title: String, artist: String): UnifiedSyncedLyrics? {
        val searchJson = getText(
            "https://api.bilibili.com/x/web-interface/search/type?search_type=video&keyword=${enc("$artist $title")}&page=1",
            extraHeaders = mapOf("Referer" to "https://www.bilibili.com/")
        ) ?: return null
        val bvid = Regex(""""bvid"\s*:\s*"(BV[0-9A-Za-z]+)"""").find(searchJson)?.groupValues?.getOrNull(1) ?: return null
        val viewJson = getText("https://api.bilibili.com/x/web-interface/view?bvid=$bvid") ?: return null
        val subUrl = Regex(""""subtitle_url"\s*:\s*"([^"]+)"""").find(viewJson)?.groupValues?.getOrNull(1)?.replace("\\/", "/") ?: return null
        val fullSubUrl = if (subUrl.startsWith("//")) "https:$subUrl" else subUrl
        val bccBody = getText(fullSubUrl) ?: return null
        val arr = runCatching { JSONObject(bccBody).optJSONArray("body") }.getOrNull() ?: return null
        val lines = mutableListOf<UnifiedLyricLine>()
        val lrc = StringBuilder()
        for (i in 0 until arr.length()) {
            val row = arr.optJSONObject(i) ?: continue
            val s = (row.optDouble("from", -1.0) * 1000.0).toLong()
            val e = (row.optDouble("to", -1.0) * 1000.0).toLong()
            val txt = row.optString("content").trim()
            if (s >= 0 && txt.isNotBlank() && !nonLyricNoiseRx.matches(txt)) {
                lines.add(UnifiedLyricLine(s, if (e > s) e else s + 2800L, txt))
                lrc.append(formatLrcTag(s)).append(' ').append(txt).append('\n')
            }
        }
        if (lines.size < 3) return null
        return UnifiedSyncedLyrics("bilibili", "Bilibili BCC", LyricsSyncPrecision.LINE, finalizeLineEnds(lines), lrc.toString().trim(), attribution = "Bilibili")
    }

    private suspend fun fetchBugsKoreaSynced(title: String, artist: String): UnifiedSyncedLyrics? {
        val html = getText("https://music.bugs.co.kr/search/track?q=${enc("$artist $title")}") ?: return null
        val trackId = Regex("""trackid="(\d+)"""").find(html)?.groupValues?.getOrNull(1) ?: return null
        val json = getText("https://m.bugs.co.kr/api/getLyrics?trackId=$trackId") ?: return null
        val raw = runCatching { JSONObject(json).optString("lyrics") }.getOrDefault("")
        if (!raw.contains("|")) return null
        val lines = mutableListOf<UnifiedLyricLine>()
        val lrc = StringBuilder()
        raw.split("＃", "\n").forEach { entry ->
            val parts = entry.split("|", limit = 2)
            if (parts.size == 2) {
                val sec = parts[0].trim().toDoubleOrNull() ?: return@forEach
                val txt = parts[1].trim()
                if (txt.isNotBlank() && !nonLyricNoiseRx.matches(txt)) {
                    val ms = (sec * 1000.0).toLong()
                    lines.add(UnifiedLyricLine(ms, ms + 3200L, txt))
                    lrc.append(formatLrcTag(ms)).append(' ').append(txt).append('\n')
                }
            }
        }
        if (lines.size < 3) return null
        return UnifiedSyncedLyrics("bugs", "Bugs! Music", LyricsSyncPrecision.LINE, finalizeLineEnds(lines), lrc.toString().trim(), attribution = "Bugs!")
    }

    private suspend fun fetchFloKoreaSynced(title: String, artist: String): UnifiedSyncedLyrics? {
        val searchJson = getText("https://www.music-flo.com/api/search/v2/search?keyword=${enc("$artist $title")}&searchType=TRACK&size=3") ?: return null
        val trackId = Regex(""""id"\s*:\s*(\d{6,12})""").find(searchJson)?.groupValues?.getOrNull(1) ?: return null
        val detailJson = getText("https://www.music-flo.com/api/meta/v1/track/$trackId") ?: return null
        val lyrics = runCatching { JSONObject(detailJson).optJSONObject("data")?.optString("lyrics").orEmpty() }.getOrDefault("")
        val cleaned = cleanNonLyricNotes(lyrics)
        if (cleaned.lines().size < 4) return null
        return buildUnifiedFromLrc(cleaned, "flo", "FLO Korea", false, attribution = "FLO")
    }

    private suspend fun fetchDeezerBackedLyrics(title: String, artist: String, album: String, durationSec: Int): UnifiedSyncedLyrics? {
        val dzJson = getText("https://api.deezer.com/search?q=${enc("artist:\"$artist\" track:\"$title\"")}&limit=3") ?: return null
        val trackObj = runCatching { JSONObject(dzJson).optJSONArray("data")?.optJSONObject(0) }.getOrNull() ?: return null
        val dzId = trackObj.optLong("id", 0L)
        if (dzId > 0L) {
            val fullObj = getText("https://api.deezer.com/track/$dzId")?.let { runCatching { JSONObject(it) }.getOrNull() }
            val isrc = fullObj?.optString("isrc").orEmpty()
            if (isrc.isNotBlank()) {
                fetchLrcRedByIsrc(isrc)?.let { return it.copy(providerName = "Deezer / lrc.red", attribution = "Deezer ISRC") }
            }
        }
        return fetchLyricsPlus(title, artist, album, durationSec)
    }

    private suspend fun fetchChartLyricsXml(title: String, artist: String): UnifiedSyncedLyrics? {
        val xml = getText("http://api.chartlyrics.com/apiv1.asmx/SearchLyricDirect?artist=${enc(artist)}&song=${enc(title)}") ?: return null
        val lyric = Regex("""<Lyric>([\s\S]*?)</Lyric>""").find(xml)?.groupValues?.getOrNull(1)?.trim().orEmpty()
        val cleaned = cleanNonLyricNotes(lyric.replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">"))
        if (cleaned.lines().size < 4) return null
        return buildUnifiedFromLrc(cleaned, "chartlyrics", "ChartLyrics", false, attribution = "ChartLyrics")
    }

    private suspend fun fetchUtaTenRuby(title: String, artist: String): UnifiedSyncedLyrics? {
        if (!containsAsianHints("$title $artist")) return null
        val html = getText("https://utaten.com/search?title=${enc(title)}&artist_name=${enc(artist)}") ?: return null
        val href = Regex("""href="(/lyric/[^"]+)"""").find(html)?.groupValues?.getOrNull(1) ?: return null
        val page = getText("https://utaten.com$href") ?: return null
        val hiraganaDiv = Regex("""<div class="hiragana">([\s\S]*?)</div>""").find(page)?.groupValues?.getOrNull(1) ?: return null
        val plain = hiraganaDiv
            .replace(Regex("""<span class="rt">[^<]*</span>"""), "")
            .replace(Regex("""<br\s*/?>"""), "\n")
            .replace(Regex("""<[^>]+>"""), "")
            .trim()
        val cleaned = cleanNonLyricNotes(plain)
        if (cleaned.lines().size < 4) return null
        return buildUnifiedFromLrc(cleaned, "utaten", "UtaTen Japan", false, attribution = "UtaTen")
    }

    private suspend fun fetchLyricalNonsense(title: String, artist: String): UnifiedSyncedLyrics? {
        if (!containsAsianHints("$title $artist")) return null
        val slug = title.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "-").trim('-')
        if (slug.length < 2) return null
        val page = getText("https://www.lyrical-nonsense.com/global/lyrics/${enc(artist.lowercase(Locale.US).replace(' ', '-'))}/$slug/") ?: return null
        val body = Regex("""<div[^>]*id="PriLyr"[^>]*>([\s\S]*?)</div>""").find(page)?.groupValues?.getOrNull(1) ?: return null
        val cleaned = cleanNonLyricNotes(body.replace(Regex("""<br\s*/?>"""), "\n").replace(Regex("""<[^>]+>"""), ""))
        if (cleaned.lines().size < 4) return null
        return buildUnifiedFromLrc(cleaned, "lyrical_nonsense", "Lyrical Nonsense", false, attribution = "Lyrical Nonsense")
    }

    private suspend fun fetchColorCodedLyrics(title: String, artist: String): UnifiedSyncedLyrics? {
        if (!containsAsianHints("$title $artist")) return null
        val html = getText("https://colorcodedlyrics.com/?s=${enc("$artist $title")}") ?: return null
        val href = Regex("""href="(https://colorcodedlyrics\.com/\d{4}/\d{2}/[^"]+)"""").find(html)?.groupValues?.getOrNull(1) ?: return null
        val page = getText(href) ?: return null
        val td = Regex("""<td[^>]*>([\s\S]{120,6000}?)</td>""").find(page)?.groupValues?.getOrNull(1) ?: return null
        val cleaned = cleanNonLyricNotes(td.replace(Regex("""<br\s*/?>"""), "\n").replace(Regex("""<[^>]+>"""), ""))
        if (cleaned.lines().size < 4) return null
        return buildUnifiedFromLrc(cleaned, "color_coded", "Color Coded Lyrics", false, attribution = "Color Coded Lyrics")
    }

    private suspend fun fetchLyricsTranslate(title: String, artist: String): UnifiedSyncedLyrics? {
        val html = getText("https://lyricstranslate.com/en/site-search?query=${enc("$artist $title")}") ?: return null
        val href = Regex("""href="(/en/[^"]+-lyrics\.html)"""").find(html)?.groupValues?.getOrNull(1) ?: return null
        val page = getText("https://lyricstranslate.com$href") ?: return null
        val body = Regex("""<div[^>]*class="[^"]*ltf[^"]*"[^>]*>([\s\S]*?)</div>""").find(page)?.groupValues?.getOrNull(1) ?: return null
        val cleaned = cleanNonLyricNotes(body.replace(Regex("""<br\s*/?>"""), "\n").replace(Regex("""<[^>]+>"""), ""))
        if (cleaned.lines().size < 4) return null
        return buildUnifiedFromLrc(cleaned, "lyricstranslate", "LyricsTranslate", false, attribution = "LyricsTranslate")
    }

    private fun decodeBase64Utf8(raw: String): String {
        if (raw.isBlank()) return ""
        return runCatching { String(Base64.decode(raw, Base64.DEFAULT), Charsets.UTF_8) }.getOrDefault("")
    }

    // --- Parsers (TTML, LyricsPlus JSON, Generic JSON, SRT/VTT) ---

    fun parseTtml(xml: String, providerId: String, providerName: String, attribution: String = ""): UnifiedSyncedLyrics? {
        if (!xml.contains("<p", ignoreCase = true)) return null
        return runCatching {
            val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
            val parser = factory.newPullParser()
            parser.setInput(StringReader(xml))

            val lines = mutableListOf<UnifiedLyricLine>()
            val elrc = StringBuilder()
            var inP = false
            var pBegin = 0L
            var pEnd = 0L
            var pAgent: String? = null
            var curWords = mutableListOf<UnifiedLyricWord>()
            var curText = StringBuilder()
            var inSpan = false
            var spanBegin = -1L
            var spanEnd = -1L
            var spanIsBg = false
            var bgLines = mutableListOf<UnifiedLyricLine>()

            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        val tag = parser.name.substringAfter(':').lowercase(Locale.US)
                        if (tag == "p") {
                            inP = true
                            pBegin = parseTtmlTimeMs(attr(parser, "begin"))
                            pEnd = parseTtmlTimeMs(attr(parser, "end")).let { if (it > pBegin) it else pBegin + 3200L }
                            pAgent = attr(parser, "agent").ifBlank { attr(parser, "ttm:agent") }.ifBlank { null }
                            curWords = mutableListOf()
                            curText = StringBuilder()
                            bgLines = mutableListOf()
                        } else if (tag == "span" && inP) {
                            inSpan = true
                            val role = attr(parser, "role").ifBlank { attr(parser, "ttm:role") }
                            spanIsBg = role.equals("x-bg", ignoreCase = true)
                            spanBegin = parseTtmlTimeMs(attr(parser, "begin"))
                            spanEnd = parseTtmlTimeMs(attr(parser, "end"))
                        }
                    }
                    XmlPullParser.TEXT -> {
                        val txt = parser.text.orEmpty()
                        if (inP && txt.isNotEmpty()) {
                            if (inSpan && spanIsBg) {
                                val cleanBg = txt.trim()
                                if (cleanBg.isNotBlank()) {
                                    bgLines.add(UnifiedLyricLine(if (spanBegin >= 0) spanBegin else pBegin, if (spanEnd > 0) spanEnd else pEnd, cleanBg))
                                }
                            } else if (inSpan && spanBegin >= 0L) {
                                curWords.add(UnifiedLyricWord(spanBegin, if (spanEnd > spanBegin) spanEnd else spanBegin + 220L, txt))
                                curText.append(txt)
                            } else {
                                // Preserve inter-word spaces placed between <span> tags in Apple Music TTML!
                                if (txt.isNotEmpty() && txt.isBlank() && curWords.isNotEmpty()) {
                                    val lastW = curWords.last()
                                    if (!lastW.text.endsWith(" ")) {
                                        curWords[curWords.lastIndex] = lastW.copy(text = lastW.text + " ")
                                    }
                                }
                                curText.append(txt)
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        val tag = parser.name.substringAfter(':').lowercase(Locale.US)
                        if (tag == "span") {
                            inSpan = false
                            spanIsBg = false
                            spanBegin = -1L
                            spanEnd = -1L
                        } else if (tag == "p" && inP) {
                            inP = false
                            val lineStr = curText.toString().replace(Regex("""\s+"""), " ").trim()
                            if (lineStr.isNotBlank() && !nonLyricNoiseRx.matches(lineStr)) {
                                lines.add(
                                    UnifiedLyricLine(
                                        startMs = pBegin,
                                        endMs = pEnd,
                                        text = lineStr,
                                        words = curWords.toList(),
                                        backgroundVocals = bgLines.toList(),
                                        singerAgent = pAgent
                                    )
                                )
                                elrc.append(formatLrcTag(pBegin)).append(' ')
                                if (curWords.isNotEmpty()) {
                                    curWords.forEach { w -> elrc.append(formatInlineWordTag(w.startMs)).append(w.text) }
                                } else {
                                    elrc.append(lineStr)
                                }
                                elrc.append('\n')
                            }
                        }
                    }
                }
                event = parser.next()
            }
            if (lines.size < 2) return@runCatching null
            val hasWords = lines.any { it.words.size >= 2 }
            UnifiedSyncedLyrics(
                providerId = providerId,
                providerName = providerName,
                precision = if (hasWords) LyricsSyncPrecision.SYLLABLE else LyricsSyncPrecision.LINE,
                lines = injectLongPauseInterludes(finalizeLineEnds(lines)),
                rawLrc = elrc.toString().trim(),
                attribution = attribution,
                confidence = if (hasWords) 98 else 90
            )
        }.getOrNull()
    }

    private fun parseLyricsPlusJson(body: String): UnifiedSyncedLyrics? {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return null
        val arr = root.optJSONArray("lyrics") ?: return null
        val lines = mutableListOf<UnifiedLyricLine>()
        val elrc = StringBuilder()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val start = item.optLong("time", -1L)
            val dur = item.optLong("duration", 3000L)
            val text = item.optString("text").trim()
            if (start < 0L || text.isBlank() || nonLyricNoiseRx.matches(text)) continue
            val sylArr = item.optJSONArray("syllabus")
            val words = mutableListOf<UnifiedLyricWord>()
            if (sylArr != null) {
                for (j in 0 until sylArr.length()) {
                    val sy = sylArr.optJSONObject(j) ?: continue
                    val wt = sy.optString("text")
                    val ws = sy.optLong("time", start)
                    val wd = sy.optLong("duration", 200L)
                    if (wt.isNotEmpty()) words.add(UnifiedLyricWord(ws, ws + wd.coerceAtLeast(40L), wt))
                }
            }
            val agent = item.optJSONObject("element")?.optString("singer").orEmpty().ifBlank { null }
            lines.add(UnifiedLyricLine(start, start + dur.coerceAtLeast(350L), text, words, singerAgent = agent))
            elrc.append(formatLrcTag(start)).append(' ')
            if (words.isNotEmpty()) words.forEach { elrc.append(formatInlineWordTag(it.startMs)).append(it.text) }
            else elrc.append(text)
            elrc.append('\n')
        }
        if (lines.size < 3) return null
        val isSyl = lines.any { it.words.size >= 2 }
        return UnifiedSyncedLyrics(
            providerId = "lyricsplus",
            providerName = "LyricsPlus",
            precision = if (isSyl) LyricsSyncPrecision.SYLLABLE else LyricsSyncPrecision.LINE,
            lines = injectLongPauseInterludes(finalizeLineEnds(lines)),
            rawLrc = elrc.toString().trim(),
            attribution = "LyricsPlus",
            confidence = if (isSyl) 97 else 91
        )
    }

    private fun parseGenericLyricsJson(
        body: String,
        providerId: String,
        providerName: String,
        attribution: String
    ): UnifiedSyncedLyrics? {
        val trimmed = body.trim()
        val obj = runCatching {
            if (trimmed.startsWith("[")) JSONArray(trimmed).optJSONObject(0) else JSONObject(trimmed)
        }.getOrNull() ?: return null

        val ttml = obj.optString("ttml").ifBlank { obj.optString("ttmlLyrics") }
        if (ttml.contains("<p")) {
            parseTtml(ttml, providerId, providerName, attribution)?.let { return it }
        }
        val synced = cleanNonLyricNotes(
            obj.optString("syncedLyrics")
                .ifBlank { obj.optString("lrc") }
                .ifBlank { obj.optString("lyrics") }
        )
        val plain = cleanNonLyricNotes(obj.optString("plainLyrics"))
        val bestText = synced.ifBlank { plain }
        if (bestText.isBlank()) return null
        val trans = cleanNonLyricNotes(obj.optString("translatedLyrics").ifBlank { obj.optString("translation") })
        val roma = cleanNonLyricNotes(obj.optString("romanizedLyrics").ifBlank { obj.optString("romanization") })
        return buildUnifiedFromLrc(bestText, providerId, providerName, hasWordTags(bestText), trans, roma, attribution)
    }

    private fun parseSrtOrVtt(raw: String, providerId: String, providerName: String): UnifiedSyncedLyrics? {
        val blocks = raw.replace("\r\n", "\n").split(Regex("""\n\n+"""))
        val lines = mutableListOf<UnifiedLyricLine>()
        val lrc = StringBuilder()
        val timeRx = Regex("""(\d{1,2}:)?(\d{2}):(\d{2})[,.](\d{3})\s*-->\s*(\d{1,2}:)?(\d{2}):(\d{2})[,.](\d{3})""")
        blocks.forEach { block ->
            val bl = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val timeIdx = bl.indexOfFirst { timeRx.containsMatchIn(it) }
            if (timeIdx < 0 || timeIdx >= bl.lastIndex) return@forEach
            val m = timeRx.find(bl[timeIdx]) ?: return@forEach
            val startH = m.groupValues[1].removeSuffix(":").toLongOrNull() ?: 0L
            val startMs = ((startH * 3600L + m.groupValues[2].toLong() * 60L + m.groupValues[3].toLong()) * 1000L) + m.groupValues[4].toLong()
            val endH = m.groupValues[5].removeSuffix(":").toLongOrNull() ?: 0L
            val endMs = ((endH * 3600L + m.groupValues[6].toLong() * 60L + m.groupValues[7].toLong()) * 1000L) + m.groupValues[8].toLong()
            val text = bl.drop(timeIdx + 1).joinToString(" ").replace(Regex("""<[^>]+>"""), "").trim()
            if (text.isNotBlank() && !nonLyricNoiseRx.matches(text)) {
                lines.add(UnifiedLyricLine(startMs, endMs.coerceAtLeast(startMs + 500L), text))
                lrc.append(formatLrcTag(startMs)).append(' ').append(text).append('\n')
            }
        }
        if (lines.size < 2) return null
        return UnifiedSyncedLyrics(providerId, providerName, LyricsSyncPrecision.LINE, finalizeLineEnds(lines), lrc.toString().trim())
    }

    private fun buildUnifiedFromLrc(
        lrcText: String,
        providerId: String,
        providerName: String,
        isWord: Boolean,
        translationLrc: String = "",
        romanizationLrc: String = "",
        attribution: String = ""
    ): UnifiedSyncedLyrics? {
        val parsed = LrcParser.parse(lrcText)
        if (parsed.lines.isEmpty()) return null
        val unified = parsed.lines.mapIndexed { idx, line ->
            val nextStart = parsed.lines.getOrNull(idx + 1)?.timestampMs ?: (line.timestampMs + 3600L)
            UnifiedLyricLine(
                startMs = line.timestampMs,
                endMs = nextStart.coerceAtLeast(line.timestampMs + 400L),
                text = line.text
            )
        }
        val precision = when {
            !parsed.isSynced -> LyricsSyncPrecision.PLAIN
            isWord -> LyricsSyncPrecision.WORD
            else -> LyricsSyncPrecision.LINE
        }
        return UnifiedSyncedLyrics(
            providerId = providerId,
            providerName = providerName,
            precision = precision,
            lines = if (parsed.isSynced) injectLongPauseInterludes(unified) else unified,
            rawLrc = lrcText,
            translationLrc = translationLrc,
            romanizationLrc = romanizationLrc,
            attribution = attribution,
            confidence = when (precision) {
                LyricsSyncPrecision.SYLLABLE -> 97
                LyricsSyncPrecision.WORD -> 93
                LyricsSyncPrecision.LINE -> 88
                LyricsSyncPrecision.PLAIN -> 70
            }
        )
    }

    private fun pickBestMatch(
        candidates: List<UnifiedSyncedLyrics>,
        title: String,
        artist: String
    ): UnifiedSyncedLyrics? {
        return candidates
            .filter { it.lines.isNotEmpty() && it.rawLrc.length >= 24 }
            .maxByOrNull { cand ->
                var score = cand.precision.rank * 100 + cand.confidence
                if (cand.translationLrc.isNotBlank()) score += 12
                if (cand.romanizationLrc.isNotBlank()) score += 10
                if (cand.lines.size >= 8) score += 15
                score
            }
    }

    private fun finalizeLineEnds(lines: List<UnifiedLyricLine>): List<UnifiedLyricLine> {
        val sorted = lines.sortedBy { it.startMs }
        return sorted.mapIndexed { i, l ->
            val nextStart = sorted.getOrNull(i + 1)?.startMs
            val safeEnd = when {
                l.endMs > l.startMs -> if (nextStart != null) min(l.endMs, nextStart) else l.endMs
                nextStart != null -> max(l.startMs + 400L, nextStart)
                else -> l.startMs + 3400L
            }
            l.copy(endMs = safeEnd)
        }
    }

    private fun parseTtmlTimeMs(raw: String): Long {
        val s = raw.trim()
        if (s.isBlank()) return -1L
        if (s.endsWith("ms")) return s.removeSuffix("ms").toDoubleOrNull()?.toLong() ?: -1L
        if (s.endsWith("s")) return ((s.removeSuffix("s").toDoubleOrNull() ?: return -1L) * 1000.0).toLong()
        val parts = s.split(':')
        return when (parts.size) {
            3 -> {
                val h = parts[0].toLongOrNull() ?: 0L
                val m = parts[1].toLongOrNull() ?: 0L
                val sec = parts[2].toDoubleOrNull() ?: 0.0
                ((h * 3600L + m * 60L) * 1000L) + (sec * 1000.0).toLong()
            }
            2 -> {
                val m = parts[0].toLongOrNull() ?: 0L
                val sec = parts[1].toDoubleOrNull() ?: 0.0
                (m * 60_000L) + (sec * 1000.0).toLong()
            }
            else -> ((s.toDoubleOrNull() ?: return -1L) * 1000.0).toLong()
        }
    }

    private fun attr(parser: XmlPullParser, name: String): String {
        for (i in 0 until parser.attributeCount) {
            val an = parser.getAttributeName(i)
            if (an.equals(name, ignoreCase = true) || an.substringAfter(':').equals(name, ignoreCase = true)) {
                return parser.getAttributeValue(i).orEmpty()
            }
        }
        return ""
    }

    private fun hasWordTags(lrc: String): Boolean = Regex("""<\d{1,3}:\d{2}[.:]\d{1,3}>""").containsMatchIn(lrc)
    private fun containsAsianHints(text: String): Boolean = text.any { it.code > 0x2E80 }
    private fun containsCjkOnly(text: String): Boolean = text.any { it.code in 0x4E00..0x9FFF }

    private fun formatLrcTag(ms: Long): String {
        val clamped = ms.coerceAtLeast(0L)
        val m = clamped / 60_000L
        val s = (clamped % 60_000L) / 1000L
        val cs = (clamped % 1000L) / 10L
        return String.format(Locale.US, "[%02d:%02d.%02d]", m, s, cs)
    }

    private fun formatInlineWordTag(ms: Long): String {
        val clamped = ms.coerceAtLeast(0L)
        val m = clamped / 60_000L
        val s = (clamped % 60_000L) / 1000L
        val cs = (clamped % 1000L) / 10L
        return String.format(Locale.US, "<%02d:%02d.%02d>", m, s, cs)
    }

    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")
    private fun xmlEsc(v: String): String = v.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    private suspend fun getText(
        url: String,
        extraHeaders: Map<String, String> = emptyMap(),
        methodPost: Boolean = false
    ): String? {
        val host = runCatching { java.net.URI(url).host.orEmpty() }.getOrDefault("")
        if (host.isNotBlank() && !BounzeProviderCircuitBreaker.canRequest(host)) return null
        return raceSemaphore.withPermit {
            runCatching {
                val b = Request.Builder().url(url).header("User-Agent", UA)
                extraHeaders.forEach { (k, v) -> b.header(k, v) }
                if (methodPost) b.post("".toRequestBody("text/plain".toMediaType()))
                http.newCall(b.build()).execute().use { resp ->
                    if (resp.isSuccessful) {
                        if (host.isNotBlank()) BounzeProviderCircuitBreaker.recordSuccess(host)
                        resp.body?.string()?.takeIf { it.isNotBlank() }
                    } else {
                        if (host.isNotBlank()) BounzeProviderCircuitBreaker.recordFailure(host, resp.code)
                        null
                    }
                }
            }.getOrElse {
                if (host.isNotBlank()) BounzeProviderCircuitBreaker.recordFailure(host)
                null
            }
        }
    }

    private suspend fun postForm(url: String, formBody: String): String? {
        val host = runCatching { java.net.URI(url).host.orEmpty() }.getOrDefault("")
        if (host.isNotBlank() && !BounzeProviderCircuitBreaker.canRequest(host)) return null
        return raceSemaphore.withPermit {
            runCatching {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", UA)
                    .post(formBody.toRequestBody("application/x-www-form-urlencoded; charset=utf-8".toMediaType()))
                    .build()
                http.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.string() else null
                }
            }.getOrNull()
        }
    }

    private suspend fun postXml(url: String, xmlBody: String, soapAction: String): String? {
        val host = runCatching { java.net.URI(url).host.orEmpty() }.getOrDefault("")
        if (host.isNotBlank() && !BounzeProviderCircuitBreaker.canRequest(host)) return null
        return raceSemaphore.withPermit {
            runCatching {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "gSOAP/2.7")
                    .header("SOAPAction", "\"$soapAction\"")
                    .post(xmlBody.toRequestBody("application/soap+xml; charset=utf-8".toMediaType()))
                    .build()
                http.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.string() else null
                }
            }.getOrNull()
        }
    }
}
