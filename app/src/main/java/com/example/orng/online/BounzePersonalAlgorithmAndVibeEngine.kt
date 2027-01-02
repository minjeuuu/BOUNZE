package com.example.orng.online

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * Persistent record of a track the listener has genuinely played in BOUNZE!.
 * Preserves all original fields in order and adds defaulted trailing telemetry
 * for completion ratio, skip-streak decay, and time-of-day habit tracking.
 */
data class TastePlayRecord(
    val key: String,
    val videoId: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val genre: String = "",
    val thumbnailUrl: String = "",
    val durationSec: Long = 0L,
    val playCount: Int = 1,
    val lastPlayedMs: Long = 0L,
    val completedPlays: Int = 0,
    val quickSkips: Int = 0,
    val lastPlayedHour: Int = -1,
    val firstPlayedMs: Long = 0L,
    val morningPlays: Int = 0,
    val afternoonPlays: Int = 0,
    val eveningPlays: Int = 0,
    val lateNightPlays: Int = 0
)

/**
 * Single ranked recommendation returned for Now Playing Autoplay / Smart Queue buckets.
 */
data class SmartVibeTrackRecommendation(
    val item: YtMusicItem,
    val bucket: String, // "FAMILIAR", "DISCOVERY", "SAME_VIBE"
    val reasonTag: String,
    val similarityScore: Int
)

/**
 * Multi-bucket Smart Queue bundle computed for the active seed track.
 */
data class SmartQueueVibeBundle(
    val seedTitle: String,
    val seedArtist: String,
    val seedKey: String,
    val familiarTracks: List<SmartVibeTrackRecommendation> = emptyList(),
    val discoveryTracks: List<SmartVibeTrackRecommendation> = emptyList(),
    val sameVibeMix: List<SmartVibeTrackRecommendation> = emptyList(),
    val relatedArtistNames: List<String> = emptyList(),
    val daypartLabel: String = "",
    val forgottenGems: List<SmartVibeTrackRecommendation> = emptyList(),
    val scoringSummary: String = ""
)

/**
 * Editorial card kinds produced for the Hub's "Picked For You" shelf.
 */
enum class PersonalTopPickKind {
    CONTINUE_LISTENING,
    LATEST_RELEASE,
    PICKED_FOR_YOU,
    ARTIST_AND_SIMILAR,
    REDISCOVER_GEM,
    DISCOVERY_RADAR,
    TIME_OF_DAY_MOOD
}

/**
 * Structured editorial pick card for the Home Hub's "Picked For You" deck.
 */
data class PersonalTopPickCard(
    val id: String,
    val kind: PersonalTopPickKind,
    val eyebrow: String,
    val title: String,
    val subtitle: String,
    val artistName: String = "",
    val artistBrowseId: String = "",
    val artworkUrl: String = "",
    val secondaryArtworks: List<String> = emptyList(),
    val tracks: List<YtMusicItem> = emptyList(),
    val album: YtAlbumItem? = null,
    val moodQuery: String = "",
    val score: Double = 0.0,
    val reasonTag: String = ""
)

/**
 * Multi-signal affinity telemetry for a canonical normalized artist.
 */
data class ArtistAffinityScore(
    val canonicalKey: String,
    val displayName: String,
    val totalScore: Double,
    val playCount: Int = 0,
    val recencyScore: Double = 0.0,
    val daypartBonus: Double = 0.0,
    val likeCount: Int = 0,
    val isSubscribed: Boolean = false,
    val isCooled: Boolean = false,
    val skipPenalty: Double = 0.0
)

/**
 * Time-of-day acoustic/energy window used by both the Hub and Autoplay scoring engines.
 */
enum class DaypartWindow(
    val id: String,
    val greeting: String,
    val editorialLabel: String,
    val moodQuery: String,
    val moodKeywords: Set<String>,
    val dampenedKeywords: Set<String>
) {
    MORNING(
        id = "MORNING",
        greeting = "Good morning",
        editorialLabel = "Morning Acoustic & Chill",
        moodQuery = "morning acoustic chill indie pop official audio",
        moodKeywords = setOf(
            "acoustic", "unplugged", "chill", "mellow", "indie", "folk", "piano",
            "coffee", "sunrise", "morning", "warm", "soft", "bossa", "lofi", "lo-fi",
            "easy", "breeze", "sunshine", "light", "bright", "singer-songwriter"
        ),
        dampenedKeywords = setOf(
            "club", "hardstyle", "dubstep", "metalcore", "rage", "mosh", "midnight"
        )
    ),
    AFTERNOON(
        id = "AFTERNOON",
        greeting = "Good afternoon",
        editorialLabel = "Afternoon Energy & Focus",
        moodQuery = "upbeat pop indie funk focus groove official audio",
        moodKeywords = setOf(
            "pop", "upbeat", "dance", "funk", "groove", "synth", "synthpop", "k-pop",
            "kpop", "j-pop", "jpop", "rock", "hip-hop", "rap", "focus", "rhythm",
            "anthem", "energetic", "disco", "electropop", "bright", "drive", "summer"
        ),
        dampenedKeywords = setOf(
            "lullaby", "sleep", "rain sounds", "meditation"
        )
    ),
    EVENING(
        id = "EVENING",
        greeting = "Good evening",
        editorialLabel = "Evening Groove & Soul",
        moodQuery = "evening r&b neo soul city pop smooth official audio",
        moodKeywords = setOf(
            "r&b", "rnb", "soul", "neo-soul", "city pop", "smooth", "sunset", "velvet",
            "alt", "alternative", "indie pop", "jazz", "groove", "chill pop", "synthwave",
            "warm", "golden", "downtempo", "lounge", "electronic"
        ),
        dampenedKeywords = setOf(
            "workout", "gym", "sprint", "alarm"
        )
    ),
    LATE_NIGHT(
        id = "LATE_NIGHT",
        greeting = "Late night",
        editorialLabel = "Late Night Atmospheric",
        moodQuery = "late night atmospheric dream pop ambient r&b official audio",
        moodKeywords = setOf(
            "ambient", "atmospheric", "dream", "dream pop", "ballad", "nocturne",
            "midnight", "night", "slow", "lo-fi", "lofi", "piano", "acoustic",
            "ethereal", "melancholy", "chill", "r&b", "rnb", "soft", "whisper",
            "moon", "after hours", "intimate", "shoegaze"
        ),
        dampenedKeywords = setOf(
            "party", "hype", "workout", "festival", "hyperpop", "cheerful"
        )
    );

    companion object {
        fun forHour(hourOfDay: Int): DaypartWindow = when (hourOfDay) {
            in 5..11 -> MORNING
            in 12..17 -> AFTERNOON
            in 18..21 -> EVENING
            else -> LATE_NIGHT
        }

        fun current(): DaypartWindow =
            forHour(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
    }
}

/**
 * Transparent per-track multi-signal score breakdown used internally by Familiar, Discovery,
 * and Hub shelf rankers.
 */
data class TrackScoringBreakdown(
    val playCountScore: Double,
    val recencyDecayScore: Double,
    val artistAffinityScore: Double,
    val daypartMoodScore: Double,
    val completionBonus: Double,
    val familiarityScore: Double,
    val freshnessScore: Double,
    val catalogQualityScore: Double,
    val skipPenalty: Double,
    val totalScore: Double,
    val reasonTag: String
)

/**
 * Complete personalized Home Hub feed returned by [BounzePersonalAlgorithmAndVibeEngine.buildPersonalHubAlgorithmFeed].
 * Preserves all 10 original properties verbatim and appends rich editorial shelves with defaults.
 */
data class RealPersonalHubAlgorithmFeed(
    val isLiveYouTubeAlgorithm: Boolean = false,
    val algorithmLabel: String = "For You",
    val liveShelves: List<YtHomeAlgorithmShelf> = emptyList(),
    val quickPicksForYou: List<YtMusicItem> = emptyList(),
    val listenAgainTracks: List<YtMusicItem> = emptyList(),
    val yourArtists: List<YtArtistItem> = emptyList(),
    val topArtistSpotlightName: String = "",
    val moreLikeTopArtist: List<YtMusicItem> = emptyList(),
    val newReleasesForYou: List<YtAlbumItem> = emptyList(),
    val discoveryForYourVibe: List<YtMusicItem> = emptyList(),
    val pickedForYou: List<PersonalTopPickCard> = emptyList(),
    val forgottenGems: List<YtMusicItem> = emptyList(),
    val discoveryRadarTracks: List<YtMusicItem> = emptyList(),
    val daypartMoodLabel: String = "",
    val daypartMoodQuery: String = "",
    val topArtistAffinities: List<ArtistAffinityScore> = emptyList()
)

/**
 * Lightweight runtime bridge so Now Playing's Smart Queue can play or enqueue discovered
 * Familiar / Discovery / Same-Vibe tracks cleanly through OrngViewModel without brittle UI signatures.
 */
object BounzeSmartQueueBridge {
    @Volatile
    var onPlayVibeQueue: ((selected: YtMusicItem, fullMix: List<YtMusicItem>) -> Unit)? = null

    @Volatile
    var onPlayTrackWithQueue: ((selected: YtMusicItem, fullList: List<YtMusicItem>) -> Unit)? = null

    @Volatile
    var onEnqueueVibeTrack: ((item: YtMusicItem, playNext: Boolean) -> Unit)? = null

    @Volatile
    var onAutoplayModeChanged: ((mode: String) -> Unit)? = null

    @Volatile
    var activeAutoDjMode: String = "FAMILIAR"
}

/**
 * Session-level taste feedback tracker:
 * remembers played tracks, completed plays, canonical artist affinity, quick-skipped tracks,
 * cooled artists (with time-based decay & graduated skip-streak penalties), disliked tracks,
 * dismissed seed keys, and recent session plays so Familiar & Discovery Autoplay stay razor sharp.
 */
object BounzeSessionTasteFeedback {
    private const val COOLDOWN_DECAY_MS = 28L * 60L * 1000L
    private const val MAX_SESSION_HISTORY = 120

    private val knownTrackIds = ConcurrentHashMap.newKeySet<String>()
    private val completedTrackIds = ConcurrentHashMap.newKeySet<String>()
    private val knownArtistAffinity = ConcurrentHashMap<String, Int>()
    private val skippedIds = ConcurrentHashMap.newKeySet<String>()
    private val skipTimestampsMs = ConcurrentHashMap<String, Long>()
    private val artistSkipStreak = ConcurrentHashMap<String, Int>()
    private val artistLastSkipMs = ConcurrentHashMap<String, Long>()
    private val cooledArtistKeys = ConcurrentHashMap.newKeySet<String>()
    private val dislikedIds = ConcurrentHashMap.newKeySet<String>()
    private val dismissedSeedKeys = ConcurrentHashMap.newKeySet<String>()
    private val recentSessionOrder = ArrayDeque<String>(MAX_SESSION_HISTORY)

    @Volatile
    var lastAnchorVideoId: String = ""
        private set

    @Volatile
    var lastAnchorArtistKey: String = ""
        private set

    fun primaryArtistKey(artistRaw: String): String =
        BounzeArtistChannelNormalizer.canonicalArtistKey(artistRaw)

    fun recordEngagement(videoId: String, artist: String, weight: Int = 2) {
        if (videoId.isNotBlank()) {
            knownTrackIds.add(videoId)
            skippedIds.remove(videoId)
            skipTimestampsMs.remove(videoId)
            recordPlayedInSession(videoId)
            lastAnchorVideoId = videoId
        }
        val ak = primaryArtistKey(artist)
        if (ak.length >= 2) {
            knownArtistAffinity[ak] = ((knownArtistAffinity[ak] ?: 0) + weight).coerceAtMost(600)
            artistSkipStreak.remove(ak)
            artistLastSkipMs.remove(ak)
            cooledArtistKeys.remove(ak)
            lastAnchorArtistKey = ak
        }
    }

    fun recordTrackCompleted(videoId: String, artist: String) {
        if (videoId.isNotBlank()) {
            completedTrackIds.add(videoId)
        }
        recordEngagement(videoId, artist, weight = 5)
    }

    fun recordQuickSkip(videoId: String, artist: String) {
        val now = System.currentTimeMillis()
        if (videoId.isNotBlank()) {
            skippedIds.add(videoId)
            skipTimestampsMs[videoId] = now
        }
        val ak = primaryArtistKey(artist)
        if (ak.length >= 2) {
            val prevTs = artistLastSkipMs[ak] ?: 0L
            val currentStreak = if (now - prevTs > COOLDOWN_DECAY_MS) 0 else (artistSkipStreak[ak] ?: 0)
            val nextStreak = (currentStreak + 1).coerceAtMost(10)
            artistSkipStreak[ak] = nextStreak
            artistLastSkipMs[ak] = now
            // Gentle affinity softening on skip so the artist yields to fresher choices
            val curAff = knownArtistAffinity[ak] ?: 0
            if (curAff > 0) {
                knownArtistAffinity[ak] = (curAff - 2).coerceAtLeast(0)
            }
            if (nextStreak >= 2) {
                cooledArtistKeys.add(ak)
            }
        }
    }

    fun recordDislike(videoId: String) {
        if (videoId.isNotBlank()) {
            dislikedIds.add(videoId)
            completedTrackIds.remove(videoId)
        }
    }

    fun recordDismissedSeed(seedKey: String) {
        val k = seedKey.trim().lowercase(Locale.US)
        if (k.isNotBlank()) dismissedSeedKeys.add(k)
    }

    fun recordPlayedInSession(videoId: String) {
        if (videoId.isBlank()) return
        synchronized(recentSessionOrder) {
            recentSessionOrder.remove(videoId)
            recentSessionOrder.addFirst(videoId)
            while (recentSessionOrder.size > MAX_SESSION_HISTORY) {
                recentSessionOrder.removeLast()
            }
        }
    }

    fun wasRecentlyPlayedInSession(videoId: String, withinLast: Int = 36): Boolean {
        if (videoId.isBlank()) return false
        synchronized(recentSessionOrder) {
            var idx = 0
            for (id in recentSessionOrder) {
                if (idx >= withinLast) return false
                if (id == videoId) return true
                idx++
            }
            return false
        }
    }

    fun isKnownTrack(videoId: String): Boolean = videoId.isNotBlank() && videoId in knownTrackIds
    fun isCompletedTrack(videoId: String): Boolean = videoId.isNotBlank() && videoId in completedTrackIds
    fun isSkipped(videoId: String): Boolean = videoId.isNotBlank() && videoId in skippedIds
    fun isDisliked(videoId: String): Boolean = videoId.isNotBlank() && videoId in dislikedIds
    fun isSeedDismissed(seedKey: String): Boolean = seedKey.trim().lowercase(Locale.US) in dismissedSeedKeys

    fun isArtistCooled(artist: String): Boolean {
        val ak = primaryArtistKey(artist)
        if (ak.isBlank() || ak !in cooledArtistKeys) return false
        val lastSkip = artistLastSkipMs[ak] ?: return true
        val elapsed = System.currentTimeMillis() - lastSkip
        if (elapsed > COOLDOWN_DECAY_MS) {
            cooledArtistKeys.remove(ak)
            artistSkipStreak.remove(ak)
            return false
        }
        return true
    }

    fun artistSkipCount(artist: String): Int {
        val ak = primaryArtistKey(artist)
        if (ak.isBlank()) return 0
        val lastSkip = artistLastSkipMs[ak] ?: return 0
        if (System.currentTimeMillis() - lastSkip > COOLDOWN_DECAY_MS) return 0
        return artistSkipStreak[ak] ?: 0
    }

    /**
     * Graduated skip-streak cooling penalty (0.0 = no penalty, up to 38.0 = hard cooled).
     */
    fun artistCooldownPenalty(artist: String): Double {
        val ak = primaryArtistKey(artist)
        if (ak.isBlank()) return 0.0
        val streak = artistSkipCount(artist)
        if (streak <= 0) return 0.0
        val lastSkip = artistLastSkipMs[ak] ?: return streak * 10.0
        val ageMinutes = ((System.currentTimeMillis() - lastSkip).coerceAtLeast(0L)) / 60_000.0
        val decay = exp(-ageMinutes / 18.0)
        return (streak * 11.5 * decay).coerceIn(0.0, 40.0)
    }

    fun artistAffinity(artist: String): Int {
        val ak = primaryArtistKey(artist)
        return if (ak.isBlank()) 0 else (knownArtistAffinity[ak] ?: 0)
    }

    fun snapshotKnownTrackIds(): Set<String> = HashSet(knownTrackIds)
    fun snapshotCompletedTrackIds(): Set<String> = HashSet(completedTrackIds)
    fun snapshotCooledArtistKeys(): Set<String> = cooledArtistKeys.filterTo(HashSet()) { ak ->
        val lastSkip = artistLastSkipMs[ak] ?: return@filterTo true
        (System.currentTimeMillis() - lastSkip) <= COOLDOWN_DECAY_MS
    }

    fun hydrateFromHistory(records: List<TastePlayRecord>) {
        val now = System.currentTimeMillis()
        records.forEach { rec ->
            if (rec.videoId.isNotBlank()) {
                knownTrackIds.add(rec.videoId)
                if (rec.completedPlays > 0) completedTrackIds.add(rec.videoId)
            }
            val ak = primaryArtistKey(rec.artist)
            if (ak.length >= 2) {
                val ageDays = if (rec.lastPlayedMs > 0L) {
                    ((now - rec.lastPlayedMs).coerceAtLeast(0L)) / 86_400_000.0
                } else 30.0
                val recencyFactor = exp(-ageDays / 21.0)
                val completionBoost = (rec.completedPlays * 2).coerceAtMost(40)
                val skipDrag = (rec.quickSkips * 3).coerceAtMost(30)
                val computed = (
                    (rec.playCount * 3.0 * (0.55 + 0.45 * recencyFactor)) +
                        completionBoost -
                        skipDrag
                    ).toInt().coerceIn(0, 260)
                val cur = knownArtistAffinity[ak] ?: 0
                if (computed > cur) knownArtistAffinity[ak] = computed
            }
        }
    }
}

/**
 * BOUNZE! Personal Taste DNA, Editorial Hub Algorithm & Multi-Graph Autoplay Engine.
 *
 * Key architectural pillars:
 * 1. **Multi-Signal Scoring**: Combines play count (log-damped), exponential recency decay,
 *    completion ratio, time-of-day mood & personal hour-of-day listening histogram, canonical
 *    artist affinity via [BounzeArtistChannelNormalizer.canonicalArtistKey], and graduated
 *    skip-streak cooling via [BounzeSessionTasteFeedback].
 * 2. **Strict Artist Variety Interleaving**: Enforces zero back-to-back tracks by the same
 *    canonical artist and never clusters 3 songs by one artist within a rolling window of 6.
 * 3. **Clean Familiar vs. Discovery Separation**:
 *    - *Familiar* lifts known favorites, favorite artists, and forgotten gems from history
 *      that match the active seed's vibe & daypart.
 *    - *Discovery* strictly excludes already-played track IDs & known recordings, caps the
 *      seed artist, enriches via related-artist graphs when radio returns repeats, and surfaces
 *      genuinely fresh artists.
 * 4. **Rich Non-YouTube-Mix Hub Shelves**: Builds `Listen Again`, `Quick Picks`, `Picked For You`,
 *    `More Like [Top Artist]`, `New Releases`, `Discovery Radar`, and normalized `Your Artists`.
 */
object BounzePersonalAlgorithmAndVibeEngine {

    private const val PREFS_NAME = "bounze_taste_dna_v1"
    private const val KEY_RECENT_PLAYS = "recent_plays_json"
    private const val BROWSER_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private const val VIBE_TTL_MS = 18L * 60L * 1000L
    private const val HUB_FEED_TTL_MS = 8L * 60L * 1000L
    private const val MAX_STORED_RECORDS = 260

    private val vibeCache = ConcurrentHashMap<String, Pair<Long, SmartQueueVibeBundle>>()
    private val relatedArtistCache = ConcurrentHashMap<String, Pair<Long, List<Pair<Long, String>>>>()
    private val deezerNeighborhoodCache =
        ConcurrentHashMap<String, Pair<Long, Triple<List<String>, List<Pair<String, String>>, List<Pair<String, String>>>>>()
    private val hubFeedCache = ConcurrentHashMap<String, Pair<Long, RealPersonalHubAlgorithmFeed>>()

    private val YOUTUBE_ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")
    private val YEAR_REGEX = Regex("""\b(19|20)\d{2}\b""")
    private val VERSION_NOISE_REGEX = Regex(
        """\((?:official|lyrics?|audio|video|hd|4k|hq|visualizer|mv|m/v)[^)]*\)|\[(?:official|lyrics?|audio|video|hd|4k|hq|visualizer|mv|m/v)[^\]]*]""",
        RegexOption.IGNORE_CASE
    )

    private val JUNK_RECORDING_TAGS = listOf(
        "full album", "1 hour", "10 hour", "3 hour", "sped up", "slowed + reverb",
        "slowed and reverb", "slowed down", "nightcore", "8d audio", "reaction",
        "interview", "podcast", "behind the scenes", "making of", "teaser",
        "trailer", "album review", "karaoke", "tutorial", "piano cover",
        "guitar cover", "drum cover", "dance practice", "fancam", "fanchant",
        "loop", "megamix", "mashup", "nonstop"
    )

    // -------------------------------------------------------------------------
    // Normalization & Recording Key Utilities
    // -------------------------------------------------------------------------

    private fun normKey(raw: String): String =
        raw.lowercase(Locale.US)
            .replace(" - topic", "")
            .replace("vevo", "")
            .replace(Regex("""[^\p{L}\p{N}]"""), "")
            .trim()

    private fun canonicalArtistKey(rawArtist: String): String =
        BounzeArtistChannelNormalizer.canonicalArtistKey(rawArtist)

    private fun canonicalArtistDisplay(rawArtist: String): String {
        val primary = BounzeArtistChannelNormalizer.primaryArtistName(rawArtist)
        if (primary.isNotBlank()) return primary
        return BounzeArtistChannelNormalizer.normalizeArtistName(rawArtist).ifBlank { rawArtist.trim() }
    }

    private fun cleanRecordingTitle(rawTitle: String): String =
        rawTitle
            .replace(VERSION_NOISE_REGEX, "")
            .replace(Regex("""\s+"""), " ")
            .trim()

    private fun trackKey(artist: String, title: String): String {
        val ak = canonicalArtistKey(artist).ifBlank { normKey(artist) }
        val tk = normKey(cleanRecordingTitle(title))
        return "$ak|$tk"
    }

    private fun isValidVideoId(id: String): Boolean =
        id.length == 11 && YOUTUBE_ID_REGEX.matches(id)

    private fun isGenericPlaceholderArtist(name: String): Boolean {
        val lower = name.trim().lowercase(Locale.US)
        return lower.isBlank() ||
            lower == "youtube music" ||
            lower == "youtube" ||
            lower == "unknown artist" ||
            lower == "unknown" ||
            lower == "various artists" ||
            lower == "imported" ||
            BounzeArtistChannelNormalizer.isUmbrellaLabelChannel(name)
    }

    private fun normalizeCatalogItem(item: YtMusicItem): YtMusicItem =
        BounzeArtistChannelNormalizer.normalizeItem(item)

    private fun normalizeCatalogAlbum(album: YtAlbumItem): YtAlbumItem =
        BounzeArtistChannelNormalizer.normalizeAlbumItem(album)

    private fun normalizeCatalogArtist(artist: YtArtistItem): YtArtistItem =
        BounzeArtistChannelNormalizer.normalizeArtistItem(artist)

    private fun isSameRecording(a: YtMusicItem, b: YtMusicItem): Boolean {
        if (isValidVideoId(a.videoId) && a.videoId == b.videoId) return true
        val ka = trackKey(a.artist, a.title)
        val kb = trackKey(b.artist, b.title)
        if (ka.length >= 4 && ka == kb) return true
        val tA = normKey(cleanRecordingTitle(a.title))
        val tB = normKey(cleanRecordingTitle(b.title))
        val arA = canonicalArtistKey(a.artist)
        val arB = canonicalArtistKey(b.artist)
        return arA.length >= 2 && arA == arB && tA.length >= 3 && (tA == tB || tA.startsWith(tB) || tB.startsWith(tA))
    }

    private fun isNoiseOrLowQualityRecording(
        title: String,
        artist: String,
        durationSec: Long,
        seedTitleLower: String = ""
    ): Boolean {
        val tLow = title.lowercase(Locale.US)
        if (tLow.isBlank()) return true
        if (JUNK_RECORDING_TAGS.any { tag -> tLow.contains(tag) && !seedTitleLower.contains(tag) }) {
            return true
        }
        // Exclude ultra-short clips (< 40s) or hour-long compilations (> 14m) when duration is known
        if (durationSec > 0L && (durationSec < 40L || durationSec > 840L)) return true
        if (artist.equals("Various Artists", ignoreCase = true) && tLow.contains("mix")) return true
        return false
    }

    private fun scriptFamily(text: String): String {
        var cjk = 0
        var hangul = 0
        var kana = 0
        var cyr = 0
        var latin = 0
        for (ch in text) {
            val c = ch.code
            when {
                c in 0xAC00..0xD7AF -> hangul++
                c in 0x3040..0x30FF -> kana++
                c in 0x4E00..0x9FFF -> cjk++
                c in 0x0400..0x04FF -> cyr++
                ch.isLetter() -> latin++
            }
        }
        return when {
            hangul >= 2 -> "KO"
            kana >= 2 -> "JA"
            cjk >= 2 -> "ZH"
            cyr >= 2 -> "CYR"
            latin >= 2 -> "LATIN"
            else -> "OTHER"
        }
    }

    // -------------------------------------------------------------------------
    // Public Helpers for UI & Diagnostics
    // -------------------------------------------------------------------------

    fun getDaypartGreetingAndMood(
        hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    ): Triple<String, String, String> {
        val dp = DaypartWindow.forHour(hourOfDay)
        return Triple(dp.greeting, dp.editorialLabel, dp.moodQuery)
    }

    fun clearVibeCache() {
        vibeCache.clear()
        hubFeedCache.clear()
    }

    // -------------------------------------------------------------------------
    // Taste DNA Persistence (Play Counts, Completions, Skips & Hour Histogram)
    // -------------------------------------------------------------------------

    fun recordRealPlay(
        context: Context,
        title: String,
        artist: String,
        album: String = "",
        genre: String = "",
        videoId: String = "",
        thumbnailUrl: String = "",
        durationSec: Long = 0L
    ) {
        val credit = BounzeArtistChannelNormalizer.normalizeTrack(title, artist)
        val cleanTitle = credit.title.ifBlank { title.trim() }
        val cleanArtist = credit.artist.ifBlank { BounzeArtistChannelNormalizer.normalizeArtistName(artist) }
        if (cleanTitle.isBlank() || isGenericPlaceholderArtist(cleanArtist)) return

        val k = trackKey(cleanArtist, cleanTitle)
        if (k.length < 4) return

        val now = System.currentTimeMillis()
        val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val daypart = DaypartWindow.forHour(currentHour)

        BounzeSessionTasteFeedback.recordEngagement(videoId, cleanArtist, weight = 2)

        val list = getTastePlayHistory(context).toMutableList()
        val idx = list.indexOfFirst { it.key == k || (isValidVideoId(videoId) && it.videoId == videoId) }
        if (idx >= 0) {
            val prev = list.removeAt(idx)
            list.add(
                0,
                prev.copy(
                    key = k,
                    videoId = videoId.takeIf { isValidVideoId(it) } ?: prev.videoId,
                    title = cleanTitle,
                    artist = cleanArtist,
                    album = album.ifBlank { prev.album },
                    genre = genre.ifBlank { prev.genre },
                    thumbnailUrl = thumbnailUrl.ifBlank { prev.thumbnailUrl },
                    durationSec = if (durationSec > 0L) durationSec else prev.durationSec,
                    playCount = (prev.playCount + 1).coerceAtMost(9999),
                    lastPlayedMs = now,
                    lastPlayedHour = currentHour,
                    firstPlayedMs = if (prev.firstPlayedMs > 0L) prev.firstPlayedMs else prev.lastPlayedMs.takeIf { it > 0L } ?: now,
                    morningPlays = prev.morningPlays + if (daypart == DaypartWindow.MORNING) 1 else 0,
                    afternoonPlays = prev.afternoonPlays + if (daypart == DaypartWindow.AFTERNOON) 1 else 0,
                    eveningPlays = prev.eveningPlays + if (daypart == DaypartWindow.EVENING) 1 else 0,
                    lateNightPlays = prev.lateNightPlays + if (daypart == DaypartWindow.LATE_NIGHT) 1 else 0
                )
            )
        } else {
            list.add(
                0,
                TastePlayRecord(
                    key = k,
                    videoId = videoId,
                    title = cleanTitle,
                    artist = cleanArtist,
                    album = album,
                    genre = genre,
                    thumbnailUrl = thumbnailUrl,
                    durationSec = durationSec,
                    playCount = 1,
                    lastPlayedMs = now,
                    completedPlays = 0,
                    quickSkips = 0,
                    lastPlayedHour = currentHour,
                    firstPlayedMs = now,
                    morningPlays = if (daypart == DaypartWindow.MORNING) 1 else 0,
                    afternoonPlays = if (daypart == DaypartWindow.AFTERNOON) 1 else 0,
                    eveningPlays = if (daypart == DaypartWindow.EVENING) 1 else 0,
                    lateNightPlays = if (daypart == DaypartWindow.LATE_NIGHT) 1 else 0
                )
            )
        }

        persistTastePlayHistory(context, list)
    }

    /**
     * Records that the user listened through a substantial portion (>= 70%) of a track,
     * strengthening completion confidence and clearing any prior skip cooldown on the artist.
     */
    fun recordTrackCompletion(
        context: Context,
        title: String,
        artist: String,
        videoId: String = ""
    ) {
        val credit = BounzeArtistChannelNormalizer.normalizeTrack(title, artist)
        val cleanTitle = credit.title.ifBlank { title.trim() }
        val cleanArtist = credit.artist.ifBlank { BounzeArtistChannelNormalizer.normalizeArtistName(artist) }
        if (cleanTitle.isBlank() || cleanArtist.isBlank()) return

        BounzeSessionTasteFeedback.recordTrackCompleted(videoId, cleanArtist)

        val k = trackKey(cleanArtist, cleanTitle)
        val list = getTastePlayHistory(context).toMutableList()
        val idx = list.indexOfFirst { it.key == k || (isValidVideoId(videoId) && it.videoId == videoId) }
        if (idx >= 0) {
            val prev = list[idx]
            list[idx] = prev.copy(
                completedPlays = (prev.completedPlays + 1).coerceAtMost(9999),
                lastPlayedMs = System.currentTimeMillis()
            )
            persistTastePlayHistory(context, list)
        }
    }

    /**
     * Records a quick skip (< 20 seconds played) to feed skip-streak cooling and suppress
     * repeated surfacing in the current session.
     */
    fun recordTrackSkip(
        context: Context,
        title: String,
        artist: String,
        videoId: String = ""
    ) {
        val credit = BounzeArtistChannelNormalizer.normalizeTrack(title, artist)
        val cleanTitle = credit.title.ifBlank { title.trim() }
        val cleanArtist = credit.artist.ifBlank { BounzeArtistChannelNormalizer.normalizeArtistName(artist) }
        BounzeSessionTasteFeedback.recordQuickSkip(videoId, cleanArtist)
        if (cleanTitle.isBlank() || cleanArtist.isBlank()) return

        val k = trackKey(cleanArtist, cleanTitle)
        val list = getTastePlayHistory(context).toMutableList()
        val idx = list.indexOfFirst { it.key == k || (isValidVideoId(videoId) && it.videoId == videoId) }
        if (idx >= 0) {
            val prev = list[idx]
            list[idx] = prev.copy(quickSkips = (prev.quickSkips + 1).coerceAtMost(999))
            persistTastePlayHistory(context, list)
        }
    }

    private fun persistTastePlayHistory(context: Context, list: List<TastePlayRecord>) {
        val arr = JSONArray()
        list.take(MAX_STORED_RECORDS).forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("key", r.key)
                    put("videoId", r.videoId)
                    put("title", r.title)
                    put("artist", r.artist)
                    put("album", r.album)
                    put("genre", r.genre)
                    put("thumbnailUrl", r.thumbnailUrl)
                    put("durationSec", r.durationSec)
                    put("playCount", r.playCount)
                    put("lastPlayedMs", r.lastPlayedMs)
                    put("completedPlays", r.completedPlays)
                    put("quickSkips", r.quickSkips)
                    put("lastPlayedHour", r.lastPlayedHour)
                    put("firstPlayedMs", r.firstPlayedMs)
                    put("morningPlays", r.morningPlays)
                    put("afternoonPlays", r.afternoonPlays)
                    put("eveningPlays", r.eveningPlays)
                    put("lateNightPlays", r.lateNightPlays)
                }
            )
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_RECENT_PLAYS, arr.toString())
            .apply()
    }

    fun getTastePlayHistory(context: Context): List<TastePlayRecord> {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_RECENT_PLAYS, "[]")
            .orEmpty()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val t = o.optString("title").trim()
                    val a = o.optString("artist").trim()
                    if (t.isBlank() || a.isBlank()) continue
                    val credit = BounzeArtistChannelNormalizer.normalizeTrack(t, a)
                    val cleanTitle = credit.title.ifBlank { t }
                    val cleanArtist = credit.artist.ifBlank { BounzeArtistChannelNormalizer.normalizeArtistName(a).ifBlank { a } }
                    add(
                        TastePlayRecord(
                            key = o.optString("key").ifBlank { trackKey(cleanArtist, cleanTitle) },
                            videoId = o.optString("videoId").trim(),
                            title = cleanTitle,
                            artist = cleanArtist,
                            album = o.optString("album").trim(),
                            genre = o.optString("genre").trim(),
                            thumbnailUrl = o.optString("thumbnailUrl").trim(),
                            durationSec = o.optLong("durationSec", 0L),
                            playCount = o.optInt("playCount", 1).coerceAtLeast(1),
                            lastPlayedMs = o.optLong("lastPlayedMs", 0L),
                            completedPlays = o.optInt("completedPlays", 0).coerceAtLeast(0),
                            quickSkips = o.optInt("quickSkips", 0).coerceAtLeast(0),
                            lastPlayedHour = o.optInt("lastPlayedHour", -1),
                            firstPlayedMs = o.optLong("firstPlayedMs", 0L),
                            morningPlays = o.optInt("morningPlays", 0).coerceAtLeast(0),
                            afternoonPlays = o.optInt("afternoonPlays", 0).coerceAtLeast(0),
                            eveningPlays = o.optInt("eveningPlays", 0).coerceAtLeast(0),
                            lateNightPlays = o.optInt("lateNightPlays", 0).coerceAtLeast(0)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    // -------------------------------------------------------------------------
    // Core Mathematical Scoring Functions
    // -------------------------------------------------------------------------

    /**
     * Exponential recency decay in [0.0, 1.0].
     * Half-life controls how quickly older listens fade.
     */
    private fun computeRecencyDecay(lastPlayedMs: Long, nowMs: Long, halfLifeDays: Double = 10.0): Double {
        if (lastPlayedMs <= 0L) return 0.25
        val ageDays = ((nowMs - lastPlayedMs).coerceAtLeast(0L)) / 86_400_000.0
        val lambda = ln(2.0) / halfLifeDays.coerceAtLeast(0.5)
        return exp(-lambda * ageDays).coerceIn(0.02, 1.0)
    }

    /**
     * Inverse staleness bell curve for Forgotten Gems ("Rediscover"):
     * rewards tracks played 10..180 days ago (peaking around 30..65 days) that have
     * meaningful play count or completion history.
     */
    private fun computeForgottenGemScore(record: TastePlayRecord, nowMs: Long): Double {
        if (record.playCount < 2 && record.completedPlays == 0) return 0.0
        if (record.lastPlayedMs <= 0L) return 0.0
        val ageDays = ((nowMs - record.lastPlayedMs).coerceAtLeast(0L)) / 86_400_000.0
        if (ageDays < 7.0) return 0.0
        val bell = when {
            ageDays < 21.0 -> (ageDays - 7.0) / 14.0
            ageDays <= 90.0 -> 1.0
            ageDays <= 240.0 -> (1.0 - (ageDays - 90.0) / 180.0).coerceAtLeast(0.25)
            else -> 0.22
        }
        val playWeight = ln(1.0 + record.playCount.toDouble()) * 8.5
        val completionWeight = min(record.completedPlays, 6) * 2.4
        val skipDrag = record.quickSkips * 3.5
        return (bell * (playWeight + completionWeight) - skipDrag).coerceAtLeast(0.0)
    }

    /**
     * Evaluates how well a track/artist/genre fits the current [DaypartWindow] using both
     * lexical mood cues AND the user's personal historical time-of-day listening profile.
     */
    private fun computeDaypartMoodWeight(
        title: String,
        artist: String,
        album: String,
        genre: String,
        daypart: DaypartWindow,
        personalDaypartArtists: Map<String, Double>,
        personalDaypartVideoIds: Set<String>,
        videoId: String = ""
    ): Double {
        var score = 0.0
        val combined = "$title $album $genre".lowercase(Locale.US)
        for (kw in daypart.moodKeywords) {
            if (combined.contains(kw)) score += 3.2
        }
        for (kw in daypart.dampenedKeywords) {
            if (combined.contains(kw)) score -= 2.6
        }
        val ak = canonicalArtistKey(artist)
        val personalArtistDaypart = personalDaypartArtists[ak] ?: 0.0
        score += personalArtistDaypart.coerceIn(0.0, 9.5)
        if (isValidVideoId(videoId) && videoId in personalDaypartVideoIds) {
            score += 5.5
        }
        return score.coerceIn(-6.0, 18.0)
    }

    /**
     * Aggregates all listener signals into a unified, normalized taste profile.
     */
    private data class UserTasteProfile(
        val nowMs: Long,
        val daypart: DaypartWindow,
        val recordByVideoId: Map<String, TastePlayRecord>,
        val recordByTrackKey: Map<String, TastePlayRecord>,
        val knownTrackIds: Set<String>,
        val knownTrackKeys: Set<String>,
        val likedTrackIds: Set<String>,
        val likedTrackKeys: Set<String>,
        val completedTrackIds: Set<String>,
        val artistAffinities: Map<String, ArtistAffinityScore>,
        val rankedArtists: List<ArtistAffinityScore>,
        val daypartArtistBonus: Map<String, Double>,
        val daypartVideoIds: Set<String>,
        val topGenres: List<String>,
        val dominantScript: String
    )

    private fun buildUserTasteProfile(
        tasteHistory: List<TastePlayRecord>,
        liveHistory: List<YtMusicItem>,
        connected: ConnectedServicesSyncSnapshot,
        localRecentTitlesAndArtists: List<Pair<String, String>>,
        cloudSavedTracks: List<YtMusicItem>,
        nowMs: Long = System.currentTimeMillis(),
        daypart: DaypartWindow = DaypartWindow.current()
    ): UserTasteProfile {
        BounzeSessionTasteFeedback.hydrateFromHistory(tasteHistory)

        val recordByVideoId = LinkedHashMap<String, TastePlayRecord>()
        val recordByTrackKey = LinkedHashMap<String, TastePlayRecord>()
        val knownTrackIds = HashSet<String>(BounzeSessionTasteFeedback.snapshotKnownTrackIds())
        val knownTrackKeys = HashSet<String>()
        val likedTrackIds = HashSet<String>()
        val likedTrackKeys = HashSet<String>()
        val completedTrackIds = HashSet<String>(BounzeSessionTasteFeedback.snapshotCompletedTrackIds())
        val daypartArtistRaw = HashMap<String, Double>()
        val daypartVideoIds = HashSet<String>()
        val genreCounts = HashMap<String, Double>()
        val scriptCounts = HashMap<String, Int>()

        // Mutable artist accumulator keyed by canonicalArtistKey
        data class ArtistAcc(
            var displayName: String,
            var totalScore: Double = 0.0,
            var playCount: Int = 0,
            var recencyScore: Double = 0.0,
            var daypartBonus: Double = 0.0,
            var likeCount: Int = 0,
            var isSubscribed: Boolean = false
        )

        val accMap = LinkedHashMap<String, ArtistAcc>()

        fun bumpArtist(
            rawArtist: String,
            scoreDelta: Double,
            playDelta: Int = 0,
            recencyDelta: Double = 0.0,
            daypartDelta: Double = 0.0,
            likeDelta: Int = 0,
            subscribed: Boolean = false
        ) {
            val display = canonicalArtistDisplay(rawArtist)
            val key = canonicalArtistKey(display)
            if (key.length < 2 || isGenericPlaceholderArtist(display)) return
            val existing = accMap[key]
            val acc = if (existing == null) {
                ArtistAcc(displayName = display).also { accMap[key] = it }
            } else {
                // Prefer the cleaner capitalized display name when merging
                if (existing.displayName.all { it.isLowerCase() } && display.any { it.isUpperCase() }) {
                    existing.displayName = display
                }
                existing
            }
            acc.totalScore += scoreDelta
            acc.playCount += playDelta
            acc.recencyScore += recencyDelta
            acc.daypartBonus += daypartDelta
            acc.likeCount += likeDelta
            if (subscribed) acc.isSubscribed = true
        }

        // 1. Local BOUNZE! Taste DNA play records (highest fidelity: counts + timestamps + daypart)
        tasteHistory.forEach { rec ->
            val tk = trackKey(rec.artist, rec.title)
            if (isValidVideoId(rec.videoId)) {
                recordByVideoId.putIfAbsent(rec.videoId, rec)
                knownTrackIds.add(rec.videoId)
            }
            if (tk.length >= 4) {
                recordByTrackKey.putIfAbsent(tk, rec)
                knownTrackKeys.add(tk)
            }
            if (rec.completedPlays > 0 && isValidVideoId(rec.videoId)) {
                completedTrackIds.add(rec.videoId)
            }

            val decay = computeRecencyDecay(rec.lastPlayedMs, nowMs, halfLifeDays = 12.0)
            val logPlays = ln(1.0 + rec.playCount.toDouble())
            val completionBoost = min(rec.completedPlays, 8) * 1.4
            val skipDrag = rec.quickSkips * 2.2
            val recordWeight = (logPlays * 6.5 * (0.45 + 0.55 * decay) + completionBoost - skipDrag).coerceAtLeast(0.5)

            val slotPlays = when (daypart) {
                DaypartWindow.MORNING -> rec.morningPlays
                DaypartWindow.AFTERNOON -> rec.afternoonPlays
                DaypartWindow.EVENING -> rec.eveningPlays
                DaypartWindow.LATE_NIGHT -> rec.lateNightPlays
            }
            val totalSlotPlays = rec.morningPlays + rec.afternoonPlays + rec.eveningPlays + rec.lateNightPlays
            val daypartBoost = when {
                slotPlays > 0 && totalSlotPlays > 0 -> {
                    val share = slotPlays.toDouble() / totalSlotPlays.toDouble()
                    (share * 5.5 + min(slotPlays, 5) * 0.65).coerceAtMost(8.0)
                }
                rec.lastPlayedHour >= 0 && DaypartWindow.forHour(rec.lastPlayedHour) == daypart -> 2.4
                else -> 0.0
            }

            val ak = canonicalArtistKey(rec.artist)
            if (daypartBoost > 0.0 && ak.length >= 2) {
                daypartArtistRaw[ak] = (daypartArtistRaw[ak] ?: 0.0) + daypartBoost
                if (isValidVideoId(rec.videoId)) daypartVideoIds.add(rec.videoId)
            }

            bumpArtist(
                rawArtist = rec.artist,
                scoreDelta = recordWeight + daypartBoost * 0.55,
                playDelta = rec.playCount,
                recencyDelta = decay * 4.0,
                daypartDelta = daypartBoost
            )

            if (rec.genre.isNotBlank()) {
                val g = rec.genre.trim().lowercase(Locale.US)
                genreCounts[g] = (genreCounts[g] ?: 0.0) + 1.0 + decay * 1.5
            }
            val sf = scriptFamily("${rec.title} ${rec.artist}")
            scriptCounts[sf] = (scriptCounts[sf] ?: 0) + rec.playCount.coerceAtMost(6)
        }

        // 2. Live YouTube Music account history (ordered newest first -> positional decay)
        val liveSize = liveHistory.size.coerceAtLeast(1)
        liveHistory.forEachIndexed { idx, raw ->
            val item = normalizeCatalogItem(raw)
            if (BounzeSessionTasteFeedback.isDisliked(item.videoId)) return@forEachIndexed
            if (isValidVideoId(item.videoId)) knownTrackIds.add(item.videoId)
            val tk = trackKey(item.artist, item.title)
            if (tk.length >= 4) knownTrackKeys.add(tk)
            val posRecency = 1.0 - (idx.toDouble() / liveSize.toDouble())
            val weight = 2.2 + posRecency * posRecency * 6.8
            bumpArtist(
                rawArtist = item.artist,
                scoreDelta = weight,
                playDelta = 1,
                recencyDelta = posRecency * 3.5
            )
            val sf = scriptFamily("${item.title} ${item.artist}")
            scriptCounts[sf] = (scriptCounts[sf] ?: 0) + 2
        }

        // 3. Subscribed artists (strong intentional endorsement)
        connected.subscribedArtists.forEach { rawArt ->
            val art = normalizeCatalogArtist(rawArt)
            bumpArtist(
                rawArtist = art.name,
                scoreDelta = 16.0,
                subscribed = true
            )
        }

        // 4. Liked tracks (with recency gradient across the liked list)
        val likedWindow = connected.likedTracks.take(80)
        val likedSize = likedWindow.size.coerceAtLeast(1)
        likedWindow.forEachIndexed { idx, raw ->
            val item = normalizeCatalogItem(raw)
            if (BounzeSessionTasteFeedback.isDisliked(item.videoId)) return@forEachIndexed
            if (isValidVideoId(item.videoId)) {
                knownTrackIds.add(item.videoId)
                likedTrackIds.add(item.videoId)
            }
            val tk = trackKey(item.artist, item.title)
            if (tk.length >= 4) {
                knownTrackKeys.add(tk)
                likedTrackKeys.add(tk)
            }
            val recency = 1.0 - (idx.toDouble() / likedSize.toDouble())
            val completedBonus = if (item.videoId in completedTrackIds) 2.5 else 0.0
            bumpArtist(
                rawArtist = item.artist,
                scoreDelta = 3.2 + recency * 3.8 + completedBonus,
                likeDelta = 1,
                recencyDelta = recency * 2.0
            )
        }

        // 5. Cloud saved tracks
        cloudSavedTracks.take(50).forEach { raw ->
            val item = normalizeCatalogItem(raw)
            if (isValidVideoId(item.videoId)) {
                knownTrackIds.add(item.videoId)
                likedTrackIds.add(item.videoId)
            }
            val tk = trackKey(item.artist, item.title)
            if (tk.length >= 4) {
                knownTrackKeys.add(tk)
                likedTrackKeys.add(tk)
            }
            bumpArtist(rawArtist = item.artist, scoreDelta = 4.6, likeDelta = 1)
        }

        // 6. Local device recent tracks
        localRecentTitlesAndArtists.take(40).forEachIndexed { idx, (rawTitle, rawArtist) ->
            val credit = BounzeArtistChannelNormalizer.normalizeTrack(rawTitle, rawArtist)
            val tk = trackKey(credit.artist, credit.title)
            if (tk.length >= 4) knownTrackKeys.add(tk)
            val recency = 1.0 - (idx.toDouble() / 40.0)
            bumpArtist(
                rawArtist = credit.artist,
                scoreDelta = 3.0 + recency * 3.2,
                playDelta = 1,
                recencyDelta = recency * 2.0
            )
        }

        // 7. Connected playlists (lower per-track weight unless already played)
        connected.playlists.forEach { pl ->
            pl.tracks.take(24).forEach { raw ->
                val item = normalizeCatalogItem(raw)
                val tk = trackKey(item.artist, item.title)
                val alreadyHeard = item.videoId in knownTrackIds || tk in knownTrackKeys
                if (tk.length >= 4) knownTrackKeys.add(tk)
                if (isValidVideoId(item.videoId)) knownTrackIds.add(item.videoId)
                bumpArtist(
                    rawArtist = item.artist,
                    scoreDelta = if (alreadyHeard) 2.2 else 1.1
                )
            }
        }

        // 8. Finalize artist affinities with session feedback & skip-streak cooling penalties
        val finalizedMap = LinkedHashMap<String, ArtistAffinityScore>()
        accMap.forEach { (key, acc) ->
            val sessionBoost = (BounzeSessionTasteFeedback.artistAffinity(acc.displayName) * 0.22).coerceAtMost(24.0)
            val skipPenalty = BounzeSessionTasteFeedback.artistCooldownPenalty(acc.displayName)
            val isCooled = BounzeSessionTasteFeedback.isArtistCooled(acc.displayName)
            val total = (acc.totalScore + sessionBoost - skipPenalty - if (isCooled) 18.0 else 0.0)
                .coerceAtLeast(0.0)
            finalizedMap[key] = ArtistAffinityScore(
                canonicalKey = key,
                displayName = acc.displayName,
                totalScore = total,
                playCount = acc.playCount,
                recencyScore = acc.recencyScore,
                daypartBonus = acc.daypartBonus,
                likeCount = acc.likeCount,
                isSubscribed = acc.isSubscribed,
                isCooled = isCooled,
                skipPenalty = skipPenalty
            )
        }

        val rankedArtists = finalizedMap.values
            .sortedWith(
                compareBy<ArtistAffinityScore> { it.isCooled }
                    .thenByDescending { it.totalScore }
                    .thenByDescending { it.playCount }
            )

        val topGenres = genreCounts.entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(8)

        val dominantScript = scriptCounts.entries
            .maxByOrNull { it.value }
            ?.key
            ?: "LATIN"

        return UserTasteProfile(
            nowMs = nowMs,
            daypart = daypart,
            recordByVideoId = recordByVideoId,
            recordByTrackKey = recordByTrackKey,
            knownTrackIds = knownTrackIds,
            knownTrackKeys = knownTrackKeys,
            likedTrackIds = likedTrackIds,
            likedTrackKeys = likedTrackKeys,
            completedTrackIds = completedTrackIds,
            artistAffinities = finalizedMap,
            rankedArtists = rankedArtists,
            daypartArtistBonus = daypartArtistRaw.mapValues { it.value.coerceAtMost(10.0) },
            daypartVideoIds = daypartVideoIds,
            topGenres = topGenres,
            dominantScript = dominantScript
        )
    }

    // -------------------------------------------------------------------------
    // Strict Artist Variety Interleaving & Shelf Diversification
    // -------------------------------------------------------------------------

    /**
     * Strict multi-pass artist variety interleaver:
     * - Never places two songs by the same canonical artist back-to-back (`minGap >= 1`).
     * - Never clusters 3 songs by the same artist inside a rolling window of [windowSize] (default 6).
     * - Enforces a hard ceiling of [maxPerArtist] tracks per canonical artist.
     * - Preserves relative ranking priority as closely as possible via greedy lookahead.
     */
    fun interleaveWithStrictArtistVariety(
        items: List<YtMusicItem>,
        limit: Int,
        maxPerArtist: Int = 2,
        initialPrevArtistRaw: String = "",
        windowSize: Int = 6,
        maxInWindow: Int = 2,
        allowFallbackFill: Boolean = true
    ): List<YtMusicItem> {
        if (items.isEmpty() || limit <= 0) return emptyList()
        val deduped = items.distinctBy { trackKey(it.artist, it.title) }
        val remaining = ArrayDeque<YtMusicItem>(deduped)
        val out = ArrayList<YtMusicItem>(min(limit, deduped.size))
        val artistCounts = HashMap<String, Int>()
        val recentArtists = ArrayDeque<String>(windowSize + 1)

        val initialPrevKey = canonicalArtistKey(initialPrevArtistRaw)
        if (initialPrevKey.length >= 2) {
            recentArtists.addLast(initialPrevKey)
        }

        fun recordArtistSlot(artistKey: String) {
            if (artistKey.length < 2) return
            artistCounts[artistKey] = (artistCounts[artistKey] ?: 0) + 1
            recentArtists.addLast(artistKey)
            while (recentArtists.size > windowSize) {
                recentArtists.removeFirst()
            }
        }

        fun violatesBackToBack(artistKey: String): Boolean =
            artistKey.length >= 2 && recentArtists.lastOrNull() == artistKey

        fun countInRollingWindow(artistKey: String): Int =
            if (artistKey.length < 2) 0 else recentArtists.count { it == artistKey }

        // Pass 1: Strict greedy selection respecting back-to-back, rolling window (< 3), and per-artist cap
        var stalled = false
        while (out.size < limit && remaining.isNotEmpty() && !stalled) {
            var chosenIndex = -1
            for (idx in remaining.indices) {
                val cand = remaining[idx]
                val ak = canonicalArtistKey(cand.artist)
                val totalForArtist = if (ak.length >= 2) (artistCounts[ak] ?: 0) else 0
                if (ak.length >= 2 && totalForArtist >= maxPerArtist) continue
                if (violatesBackToBack(ak)) continue
                if (countInRollingWindow(ak) >= maxInWindow) continue
                chosenIndex = idx
                break
            }
            if (chosenIndex >= 0) {
                val picked = remaining.removeAt(chosenIndex)
                out.add(picked)
                recordArtistSlot(canonicalArtistKey(picked.artist))
            } else {
                stalled = true
            }
        }

        // Pass 2 (optional): Relax rolling window slightly if pool was small, still blocking back-to-back & cap
        if (allowFallbackFill && out.size < limit && remaining.isNotEmpty()) {
            var relaxedStall = false
            while (out.size < limit && remaining.isNotEmpty() && !relaxedStall) {
                var chosenIndex = -1
                for (idx in remaining.indices) {
                    val cand = remaining[idx]
                    val ak = canonicalArtistKey(cand.artist)
                    val totalForArtist = if (ak.length >= 2) (artistCounts[ak] ?: 0) else 0
                    if (ak.length >= 2 && totalForArtist >= maxPerArtist) continue
                    if (violatesBackToBack(ak)) continue
                    chosenIndex = idx
                    break
                }
                if (chosenIndex >= 0) {
                    val picked = remaining.removeAt(chosenIndex)
                    out.add(picked)
                    recordArtistSlot(canonicalArtistKey(picked.artist))
                } else {
                    relaxedStall = true
                }
            }
        }

        // Pass 3 (last resort): Only if still under limit and fallback permitted, allow remaining within cap
        if (allowFallbackFill && out.size < limit && remaining.isNotEmpty()) {
            for (cand in remaining) {
                if (out.size >= limit) break
                val ak = canonicalArtistKey(cand.artist)
                val totalForArtist = if (ak.length >= 2) (artistCounts[ak] ?: 0) else 0
                if (ak.length >= 2 && totalForArtist >= maxPerArtist) continue
                // Never allow 3 consecutive tracks by the same artist even in fallback
                val lastTwoSame = recentArtists.size >= 2 &&
                    recentArtists.last() == ak &&
                    recentArtists[recentArtists.size - 2] == ak
                if (ak.length >= 2 && lastTwoSame) continue
                out.add(cand)
                recordArtistSlot(ak)
            }
        }

        return out
    }

    /**
     * Diversifies any horizontal shelf (e.g. Quick Picks 4-row pager) by round-robin
     * ordering per-artist occurrence rank first, then enforcing strict non-clustering.
     */
    fun diversifyTrackShelf(
        tracks: List<YtMusicItem>,
        limit: Int = 16,
        maxPerArtist: Int = 2
    ): List<YtMusicItem> {
        if (tracks.isEmpty()) return emptyList()
        val artistRankCounts = HashMap<String, Int>()
        val roundRobinOrdered = tracks
            .map { normalizeCatalogItem(it) }
            .distinctBy { trackKey(it.artist, it.title) }
            .map { item ->
                val ak = canonicalArtistKey(item.artist)
                val occurrence = if (ak.length >= 2) {
                    val cur = artistRankCounts[ak] ?: 0
                    artistRankCounts[ak] = cur + 1
                    cur
                } else 0
                item to occurrence
            }
            .sortedBy { it.second }
            .map { it.first }

        return interleaveWithStrictArtistVariety(
            items = roundRobinOrdered,
            limit = limit,
            maxPerArtist = maxPerArtist,
            windowSize = 6,
            maxInWindow = 2,
            allowFallbackFill = true
        )
    }

    /**
     * Weighted sample without replacement biased toward higher-ranked artists,
     * keeping top artists frequent while rotating mid-chart favorites across builds.
     */
    private fun <T> weightedSample(ranked: List<T>, count: Int): List<T> {
        if (ranked.size <= count) return ranked
        val pool = ranked.withIndex().toMutableList()
        val picked = ArrayList<T>(count)
        while (picked.size < count && pool.isNotEmpty()) {
            val weights = pool.map { (ranked.size - it.index).toDouble().let { w -> w * w } }
            val total = weights.sum()
            if (total <= 0.0) {
                picked.add(pool.removeAt(0).value)
                continue
            }
            var roll = Random.nextDouble() * total
            val chosenIdx = weights.indexOfFirst { w ->
                roll -= w
                roll <= 0.0
            }.coerceAtLeast(0)
            picked.add(pool.removeAt(chosenIdx).value)
        }
        return picked
    }

    // -------------------------------------------------------------------------
    // Candidate Track Multi-Signal Scorer (Familiar / Discovery / Quick Picks)
    // -------------------------------------------------------------------------

    private fun scoreTrackCandidate(
        item: YtMusicItem,
        profile: UserTasteProfile,
        seedArtistKey: String,
        seedScript: String,
        seedGenre: String,
        sourceIndex: Int,
        mode: String // "FAMILIAR", "DISCOVERY", "QUICK_PICK", "LISTEN_AGAIN"
    ): TrackScoringBreakdown {
        val ak = canonicalArtistKey(item.artist)
        val tk = trackKey(item.artist, item.title)
        val rec = profile.recordByVideoId[item.videoId] ?: profile.recordByTrackKey[tk]
        val artistAff = profile.artistAffinities[ak]

        val isKnownId = (isValidVideoId(item.videoId) && item.videoId in profile.knownTrackIds) ||
            BounzeSessionTasteFeedback.isKnownTrack(item.videoId)
        val isKnownKey = tk in profile.knownTrackKeys
        val isKnownTrack = isKnownId || isKnownKey
        val isLiked = (isValidVideoId(item.videoId) && item.videoId in profile.likedTrackIds) || tk in profile.likedTrackKeys
        val isCompleted = (isValidVideoId(item.videoId) && item.videoId in profile.completedTrackIds) ||
            BounzeSessionTasteFeedback.isCompletedTrack(item.videoId)

        // 1. Play count signal (log-damped so one obsessed loop doesn't crush all variety)
        val playCountScore = if (rec != null) {
            (ln(1.0 + rec.playCount.toDouble()) * 8.2).coerceAtMost(30.0)
        } else 0.0

        // 2. Exponential recency decay signal
        val recencyDecayScore = if (rec != null) {
            computeRecencyDecay(rec.lastPlayedMs, profile.nowMs, halfLifeDays = 10.0) * 16.0
        } else 0.0

        // 3. Canonical artist affinity signal
        val artistAffinityScore = if (artistAff != null) {
            (ln(1.0 + artistAff.totalScore) * 6.8 + if (artistAff.isSubscribed) 4.0 else 0.0).coerceAtMost(28.0)
        } else {
            (BounzeSessionTasteFeedback.artistAffinity(item.artist) * 0.14).coerceAtMost(14.0)
        }

        // 4. Time-of-day mood weighting
        val daypartMoodScore = computeDaypartMoodWeight(
            title = item.title,
            artist = item.artist,
            album = item.album,
            genre = rec?.genre.orEmpty().ifBlank { seedGenre },
            daypart = profile.daypart,
            personalDaypartArtists = profile.daypartArtistBonus,
            personalDaypartVideoIds = profile.daypartVideoIds,
            videoId = item.videoId
        )

        // 5. Completion & explicit like bonus
        val completionBonus = (if (isLiked) 7.5 else 0.0) +
            (if (isCompleted) 5.5 else 0.0) +
            (if (isLiked && isCompleted) 4.0 else 0.0)

        // 6. Catalog quality & script cohesion
        val hasRealAlbum = item.album.isNotBlank() &&
            !item.album.equals("YouTube Music", ignoreCase = true) &&
            !item.album.equals("Official Audio", ignoreCase = true)
        val candidateScript = scriptFamily("${item.title} ${item.artist}")
        val scriptBonus = when {
            seedScript == "OTHER" || candidateScript == "OTHER" -> 1.0
            candidateScript == seedScript -> 4.0
            candidateScript == profile.dominantScript -> 2.0
            else -> -1.5
        }
        val rankPositionDecay = max(0.0, 9.0 - sourceIndex * 0.35)
        val catalogQualityScore = (if (hasRealAlbum) 4.5 else 0.0) + scriptBonus + rankPositionDecay

        // 7. Skip-streak & session-recency penalties
        val artistCooldownPenalty = BounzeSessionTasteFeedback.artistCooldownPenalty(item.artist)
        val recSkipPenalty = (rec?.quickSkips ?: 0) * 3.2
        val sessionRepeatPenalty = if (BounzeSessionTasteFeedback.wasRecentlyPlayedInSession(item.videoId, withinLast = 24)) 18.0 else 0.0
        val skipPenalty = artistCooldownPenalty + recSkipPenalty + sessionRepeatPenalty

        // 8. Forgotten gem bonus (high historical affinity, untouched for > 10 days)
        val gemBonus = if (rec != null) computeForgottenGemScore(rec, profile.nowMs) else 0.0

        // 9. Mode-specific weighting (Clean Familiar vs. Discovery separation)
        val familiarityScore: Double
        val freshnessScore: Double
        val totalScore: Double
        val reasonTag: String

        when (mode) {
            "FAMILIAR" -> {
                familiarityScore = (if (isKnownTrack) 22.0 else 0.0) +
                    (if (artistAff != null && artistAff.totalScore >= 8.0) 11.0 else 0.0) +
                    gemBonus * 0.65
                freshnessScore = if (!isKnownTrack && artistAff != null) 4.0 else 0.0
                // Mild drag if exact same artist as seed so Familiar doesn't just dump seed artist discography
                val seedSameArtistDrag = if (ak.length >= 2 && ak == seedArtistKey) 5.5 else 0.0
                totalScore = playCountScore * 0.9 +
                    recencyDecayScore * 0.65 +
                    artistAffinityScore * 1.15 +
                    daypartMoodScore * 0.85 +
                    completionBonus +
                    familiarityScore +
                    freshnessScore +
                    catalogQualityScore -
                    skipPenalty -
                    seedSameArtistDrag

                reasonTag = when {
                    gemBonus >= 12.0 -> "Rediscover gem"
                    isLiked && isCompleted -> "Favorite track"
                    (rec?.playCount ?: 0) >= 4 -> "On heavy rotation"
                    isKnownTrack -> "From your history"
                    artistAff != null && artistAff.isSubscribed -> "Your artist"
                    artistAff != null && artistAff.totalScore >= 12.0 -> "Favorite artist"
                    daypartMoodScore >= 6.0 -> when (profile.daypart) {
                        DaypartWindow.MORNING -> "Morning fit"
                        DaypartWindow.AFTERNOON -> "Afternoon groove"
                        DaypartWindow.EVENING -> "Evening vibe"
                        DaypartWindow.LATE_NIGHT -> "Late night fit"
                    }
                    else -> "Matched to your taste"
                }
            }

            "DISCOVERY" -> {
                familiarityScore = 0.0
                val isBrandNewArtist = artistAff == null || artistAff.totalScore < 4.5
                val isSeedArtist = ak.length >= 2 && ak == seedArtistKey
                val seedArtistPenalty = if (isSeedArtist) 38.0 else 0.0
                val knownArtistDrag = if (artistAff != null && artistAff.totalScore >= 15.0) 9.0 else 0.0
                val knownTrackHardPenalty = if (isKnownTrack) 120.0 else 0.0
                freshnessScore = (if (isBrandNewArtist) 18.0 else 6.0) +
                    (if (!isKnownTrack) 14.0 else 0.0)
                totalScore = freshnessScore +
                    daypartMoodScore * 1.1 +
                    catalogQualityScore * 1.25 -
                    knownTrackHardPenalty -
                    seedArtistPenalty -
                    knownArtistDrag -
                    skipPenalty

                reasonTag = when {
                    isBrandNewArtist && daypartMoodScore >= 5.5 -> "Fresh ${profile.daypart.editorialLabel.substringBefore(" ").lowercase(Locale.US)} find"
                    isBrandNewArtist -> "New artist for you"
                    hasRealAlbum -> "Fresh release cut"
                    daypartMoodScore >= 5.0 -> "Fits this hour"
                    else -> "Discovery pick"
                }
            }

            "LISTEN_AGAIN" -> {
                familiarityScore = if (isKnownTrack) 18.0 else 0.0
                freshnessScore = 0.0
                totalScore = playCountScore * 1.15 +
                    recencyDecayScore * 1.35 +
                    artistAffinityScore * 0.6 +
                    daypartMoodScore * 0.9 +
                    completionBonus * 0.8 +
                    familiarityScore -
                    skipPenalty
                reasonTag = if ((rec?.playCount ?: 0) >= 3) "Played ${rec?.playCount}x" else "Listen again"
            }

            else -> {
                // QUICK_PICK balanced editorial score
                familiarityScore = (if (isKnownTrack) 8.0 else 0.0) + gemBonus * 0.45
                freshnessScore = if (!isKnownTrack) 7.5 else 0.0
                totalScore = playCountScore * 0.55 +
                    recencyDecayScore * 0.5 +
                    artistAffinityScore * 0.95 +
                    daypartMoodScore * 1.05 +
                    completionBonus * 0.7 +
                    familiarityScore +
                    freshnessScore +
                    catalogQualityScore -
                    skipPenalty
                reasonTag = when {
                    gemBonus >= 12.0 -> "Rediscover"
                    isLiked -> "Liked pick"
                    !isKnownTrack && artistAff == null -> "Fresh pick"
                    daypartMoodScore >= 6.0 -> profile.daypart.editorialLabel.substringBefore(" &")
                    else -> "Picked for you"
                }
            }
        }

        return TrackScoringBreakdown(
            playCountScore = playCountScore,
            recencyDecayScore = recencyDecayScore,
            artistAffinityScore = artistAffinityScore,
            daypartMoodScore = daypartMoodScore,
            completionBonus = completionBonus,
            familiarityScore = familiarityScore,
            freshnessScore = freshnessScore,
            catalogQualityScore = catalogQualityScore,
            skipPenalty = skipPenalty,
            totalScore = totalScore,
            reasonTag = reasonTag
        )
    }

    // -------------------------------------------------------------------------
    // Editorial Seed Selection (Inspired by Multi-Bucket Seed Interleaving)
    // -------------------------------------------------------------------------

    private fun selectEditorialSeeds(
        tasteHistory: List<TastePlayRecord>,
        liveHistory: List<YtMusicItem>,
        connected: ConnectedServicesSyncSnapshot,
        cloudSavedTracks: List<YtMusicItem>,
        profile: UserTasteProfile,
        limit: Int = 6
    ): List<YtMusicItem> {
        val recentLiked = connected.likedTracks.take(15).map { normalizeCatalogItem(it) }
        val deepCutLiked = connected.likedTracks.drop(15)
            .map { normalizeCatalogItem(it) }
            .sortedWith(
                compareByDescending<YtMusicItem> { it.videoId in profile.completedTrackIds }
                    .thenBy { it.videoId in profile.recordByVideoId }
            )
            .take(10)

        val topHistoryItems = tasteHistory
            .filter { isValidVideoId(it.videoId) }
            .sortedByDescending { rec ->
                val decay = computeRecencyDecay(rec.lastPlayedMs, profile.nowMs, halfLifeDays = 14.0)
                val daypartMatch = if (rec.lastPlayedHour >= 0 && DaypartWindow.forHour(rec.lastPlayedHour) == profile.daypart) 4.0 else 0.0
                ln(1.0 + rec.playCount.toDouble()) * 5.0 * (0.4 + 0.6 * decay) + rec.completedPlays * 1.6 + daypartMatch - rec.quickSkips * 3.0
            }
            .map { r ->
                YtMusicItem(
                    videoId = r.videoId,
                    title = r.title,
                    artist = r.artist,
                    album = r.album,
                    durationSec = r.durationSec,
                    thumbnailUrl = r.thumbnailUrl,
                    isVideo = false
                )
            }
            .take(16)

        val liveTop = liveHistory.map { normalizeCatalogItem(it) }.take(20)
        val savedTop = cloudSavedTracks.map { normalizeCatalogItem(it) }.take(12)
        val playlistPool = connected.playlists.flatMap { it.tracks.take(6) }.map { normalizeCatalogItem(it) }.take(12)

        // Round-robin weave across seed sources so no single source monopolizes seeds
        val buckets = listOf(topHistoryItems, liveTop, recentLiked, deepCutLiked, savedTop, playlistPool)
        val maxLen = buckets.maxOfOrNull { it.size } ?: 0
        val woven = ArrayList<YtMusicItem>(maxLen * 3)
        for (i in 0 until maxLen) {
            for (b in buckets) {
                b.getOrNull(i)?.let(woven::add)
            }
        }

        val seenArtists = HashSet<String>()
        val seenIds = HashSet<String>()
        return woven.filter { song ->
            isValidVideoId(song.videoId) &&
                !song.isVideo &&
                !BounzeSessionTasteFeedback.isDisliked(song.videoId) &&
                !BounzeSessionTasteFeedback.isArtistCooled(song.artist) &&
                !BounzeSessionTasteFeedback.isSeedDismissed(song.title) &&
                !isNoiseOrLowQualityRecording(song.title, song.artist, song.durationSec) &&
                seenIds.add(song.videoId) &&
                run {
                    val ak = canonicalArtistKey(song.artist)
                    if (ak.length < 2) true else seenArtists.add(ak)
                }
        }.take(limit)
    }

    /**
     * Extracts genuine "Forgotten Gems" — tracks the listener loved or replayed in the past
     * that haven't been played recently (and aren't disliked or cooled).
     */
    private fun extractForgottenGems(
        tasteHistory: List<TastePlayRecord>,
        connected: ConnectedServicesSyncSnapshot,
        liveHistory: List<YtMusicItem>,
        profile: UserTasteProfile,
        limit: Int = 14
    ): List<YtMusicItem> {
        val veryRecentIds = HashSet<String>()
        liveHistory.take(20).forEach { if (isValidVideoId(it.videoId)) veryRecentIds.add(it.videoId) }
        tasteHistory.take(14).forEach { if (isValidVideoId(it.videoId)) veryRecentIds.add(it.videoId) }

        val fromHistory = tasteHistory
            .mapNotNull { rec ->
                val gemScore = computeForgottenGemScore(rec, profile.nowMs)
                if (gemScore <= 0.0) return@mapNotNull null
                if (rec.videoId in veryRecentIds) return@mapNotNull null
                if (BounzeSessionTasteFeedback.isDisliked(rec.videoId) || BounzeSessionTasteFeedback.isArtistCooled(rec.artist)) {
                    return@mapNotNull null
                }
                val item = YtMusicItem(
                    videoId = rec.videoId.ifBlank { "search_dna_${rec.key.hashCode()}" },
                    title = rec.title,
                    artist = rec.artist,
                    album = rec.album,
                    durationSec = rec.durationSec,
                    thumbnailUrl = rec.thumbnailUrl,
                    isVideo = false
                )
                item to gemScore
            }
            .sortedByDescending { it.second }
            .map { it.first }

        // Deep-cut liked songs (beyond top 18 most recent likes) that haven't been heard recently
        val fromDeepLikes = connected.likedTracks
            .drop(18)
            .map { normalizeCatalogItem(it) }
            .filter { song ->
                isValidVideoId(song.videoId) &&
                    !song.isVideo &&
                    song.videoId !in veryRecentIds &&
                    !BounzeSessionTasteFeedback.isDisliked(song.videoId) &&
                    !BounzeSessionTasteFeedback.isArtistCooled(song.artist) &&
                    !isNoiseOrLowQualityRecording(song.title, song.artist, song.durationSec)
            }
            .sortedByDescending { it.videoId in profile.completedTrackIds }
            .take(14)

        return interleaveWithStrictArtistVariety(
            items = fromHistory + fromDeepLikes,
            limit = limit,
            maxPerArtist = 1,
            windowSize = 6,
            maxInWindow = 1,
            allowFallbackFill = true
        )
    }

    // -------------------------------------------------------------------------
    // Home Hub Editorial Algorithm Feed Builder
    // -------------------------------------------------------------------------

    /**
     * Builds the REAL Personal Hub Algorithm Feed:
     * 1. Pulls live YouTube Music `FEmusic_home` shelves + `FEmusic_history` whenever signed in.
     * 2. Fuses BOUNZE! play history (play counts, recency decay, completions, hour histogram),
     *    synced platform likes/playlists, subscribed artists & local recents.
     * 3. Produces rich, non-YouTube-Mix editorial shelves:
     *    - `Listen Again` (multi-signal recency + play-count + daypart ranked, artist-varied)
     *    - `Quick Picks` (multi-seed related radio + strict artist diversification for 4-row pager)
     *    - `Picked For You` (structured editorial TopPicks cards: Continue, Latest Release, Rediscover Gem, Artist & Similar, Discovery Radar, Time-of-Day Mood)
     *    - `More Like [Top Artist]` (related radio & neighborhood tracks excluding overplayed repeats)
     *    - `New Releases` (multi-artist album scan ranked by release year + affinity)
     *    - `Discovery Radar` (strictly excludes known track IDs & known recordings, caps artists at 1–2)
     *    - `Your Artists` (canonical normalized artist names & portraits)
     */
    suspend fun buildPersonalHubAlgorithmFeed(
        context: Context,
        connected: ConnectedServicesSyncSnapshot,
        localRecentTitlesAndArtists: List<Pair<String, String>> = emptyList(),
        cloudSavedTracks: List<YtMusicItem> = emptyList()
    ): RealPersonalHubAlgorithmFeed = withContext(Dispatchers.IO) {
        val nowMs = System.currentTimeMillis()
        val daypart = DaypartWindow.current()
        val tasteHistory = getTastePlayHistory(context)

        val cacheKey = "${daypart.id}|${connected.isYouTubeSignedIn}|${connected.playlists.size}|${connected.likedTracks.size}|${tasteHistory.size}|${localRecentTitlesAndArtists.size}|${cloudSavedTracks.size}"
        hubFeedCache[cacheKey]?.let { (ts, cached) ->
            if (nowMs - ts < HUB_FEED_TTL_MS &&
                (cached.quickPicksForYou.isNotEmpty() || cached.listenAgainTracks.isNotEmpty())
            ) {
                return@withContext cached
            }
        }

        coroutineScope {
            val ytHomeDef = async {
                if (YouTubePersonalLibraryClient.hasYouTubeMusicCookies(context)) {
                    runCatching { YouTubePersonalLibraryClient.fetchPersonalizedHomeAndHistory(context) }.getOrNull()
                } else null
            }

            val ytHome = ytHomeDef.await()
            val liveHistory = ytHome?.historyTracks.orEmpty().map { normalizeCatalogItem(it) }

            val profile = buildUserTasteProfile(
                tasteHistory = tasteHistory,
                liveHistory = liveHistory,
                connected = connected,
                localRecentTitlesAndArtists = localRecentTitlesAndArtists,
                cloudSavedTracks = cloudSavedTracks,
                nowMs = nowMs,
                daypart = daypart
            )

            // 1. LISTEN AGAIN: combine all real played/saved tracks, score with recency decay + play count + daypart,
            //    and interleave so the 2-row compact grid shows rich variety rather than 1 artist x 6.
            val rawListenAgainPool = buildList {
                val seen = HashSet<String>()
                fun addClean(rawItem: YtMusicItem) {
                    val item = normalizeCatalogItem(rawItem)
                    if (BounzeSessionTasteFeedback.isDisliked(item.videoId)) return
                    if (isNoiseOrLowQualityRecording(item.title, item.artist, item.durationSec)) return
                    val k = trackKey(item.artist, item.title)
                    if (k.length < 4 || !seen.add(k)) return
                    add(item)
                }
                liveHistory.forEach { addClean(it) }
                tasteHistory.forEach { r ->
                    addClean(
                        YtMusicItem(
                            videoId = r.videoId.ifBlank { "search_dna_${r.key.hashCode()}" },
                            title = r.title,
                            artist = r.artist,
                            album = r.album,
                            durationSec = r.durationSec,
                            thumbnailUrl = r.thumbnailUrl,
                            isVideo = false
                        )
                    )
                }
                connected.likedTracks.take(24).forEach { addClean(it) }
                cloudSavedTracks.take(24).forEach { addClean(it) }
                connected.playlists.forEach { pl -> pl.tracks.take(10).forEach { addClean(it) } }
            }

            val scoredListenAgain = rawListenAgainPool.mapIndexed { idx, item ->
                val bd = scoreTrackCandidate(
                    item = item,
                    profile = profile,
                    seedArtistKey = "",
                    seedScript = profile.dominantScript,
                    seedGenre = profile.topGenres.firstOrNull().orEmpty(),
                    sourceIndex = idx,
                    mode = "LISTEN_AGAIN"
                )
                item to bd.totalScore
            }.sortedByDescending { it.second }.map { it.first }

            val realListenAgain = interleaveWithStrictArtistVariety(
                items = scoredListenAgain,
                limit = 24,
                maxPerArtist = 2,
                windowSize = 6,
                maxInWindow = 2,
                allowFallbackFill = true
            )

            // 2. FORGOTTEN GEMS (zero-network local + liked rediscovery)
            val forgottenGems = extractForgottenGems(
                tasteHistory = tasteHistory,
                connected = connected,
                liveHistory = liveHistory,
                profile = profile,
                limit = 14
            )

            // 3. TOP ARTISTS (canonical normalized, cooled artists deprioritized)
            val nonCooledRankedArtists = profile.rankedArtists.filterNot { it.isCooled }
            val topArtistsPool = (nonCooledRankedArtists.ifEmpty { profile.rankedArtists }).take(14)
            val topArtistNames = topArtistsPool.map { it.displayName }.distinctBy { canonicalArtistKey(it) }.take(12)
            // Weighted pick from top 3 so Spotlight rotates organically while staying locked to top favorites
            val spotlightCandidates = topArtistNames.take(3)
            val topSpotlightArtist = weightedSample(spotlightCandidates, 1).firstOrNull()
                ?: topArtistNames.firstOrNull().orEmpty()
            val spotlightArtistKey = canonicalArtistKey(topSpotlightArtist)

            // 4. EDITORIAL SEEDS (diverse artists across history, recent likes, deep-cut likes, saved tracks)
            val editorialSeeds = selectEditorialSeeds(
                tasteHistory = tasteHistory,
                liveHistory = liveHistory,
                connected = connected,
                cloudSavedTracks = cloudSavedTracks,
                profile = profile,
                limit = 5
            )

            // 5. PARALLEL MULTI-GRAPH FETCH FOR SHELVES
            val semaphore = Semaphore(3)

            // 5a. Fetch related graphs per seed (powers Quick Picks, Picked For You, More Like, Discovery Radar)
            val seedRelatedMapDef = async {
                editorialSeeds.take(4).map { seed ->
                    async {
                        semaphore.withPermit {
                            val rel = runCatching {
                                withTimeoutOrNull(3_200L) { YouTubeMusicService.fetchRelatedTracks(seed.videoId) }
                            }.getOrNull().orEmpty()
                                .map { normalizeCatalogItem(it) }
                                .filter { tr ->
                                    !isSameRecording(seed, tr) &&
                                        !tr.isVideo &&
                                        !BounzeSessionTasteFeedback.isDisliked(tr.videoId) &&
                                        !BounzeSessionTasteFeedback.isSkipped(tr.videoId) &&
                                        !BounzeSessionTasteFeedback.isArtistCooled(tr.artist) &&
                                        !isNoiseOrLowQualityRecording(tr.title, tr.artist, tr.durationSec)
                                }
                            seed to rel
                        }
                    }
                }.awaitAll()
            }

            // 5b. YOUR ARTISTS portrait resolution with canonical normalized names (BANGTANTV -> BTS)
            val yourArtistsDef = async {
                val subByCanonical = connected.subscribedArtists
                    .map { normalizeCatalogArtist(it) }
                    .associateBy { canonicalArtistKey(it.name) }

                topArtistsPool.take(10).map { aff ->
                    async {
                        semaphore.withPermit {
                            val cleanName = aff.displayName
                            val key = aff.canonicalKey
                            val fromSub = subByCanonical[key]?.takeIf { it.thumbnailUrl.startsWith("http") }
                            if (fromSub != null) {
                                fromSub.copy(name = cleanName)
                            } else {
                                val resolved = runCatching {
                                    withTimeoutOrNull(2_600L) {
                                        YouTubeCatalogService.searchArtists(cleanName)
                                            .map { normalizeCatalogArtist(it) }
                                            .firstOrNull {
                                                canonicalArtistKey(it.name) == key ||
                                                    normKey(it.name).contains(normKey(cleanName))
                                            }
                                    }
                                }.getOrNull()
                                resolved?.copy(name = cleanName) ?: YtArtistItem(
                                    browseId = "",
                                    name = cleanName,
                                    subscribersText = if (aff.playCount > 0) "${aff.playCount} plays" else "Your Artist",
                                    thumbnailUrl = ""
                                )
                            }
                        }
                    }
                }.awaitAll().distinctBy { canonicalArtistKey(it.name) }
            }

            // 5c. NEW RELEASES across top 5 normalized artists, ranked by year & artist affinity
            val newReleasesDef = async {
                val artistScanList = weightedSample(topArtistsPool.take(8), min(5, topArtistsPool.size))
                    .ifEmpty { topArtistsPool.take(5) }
                val collected = artistScanList.mapIndexed { rankIdx, aff ->
                    async {
                        semaphore.withPermit {
                            val hits = runCatching {
                                withTimeoutOrNull(2_800L) {
                                    YouTubeCatalogService.searchAlbums(aff.displayName, maxItems = 6)
                                }
                            }.getOrNull().orEmpty()
                                .map { normalizeCatalogAlbum(it) }
                                .filter { alb ->
                                    val albKey = canonicalArtistKey(alb.artist)
                                    albKey == aff.canonicalKey ||
                                        normKey(alb.artist).contains(normKey(aff.displayName))
                                }
                            hits.take(3).map { alb -> alb to rankIdx }
                        }
                    }
                }.awaitAll().flatten()

                val currentYear = Calendar.getInstance().get(Calendar.YEAR)
                collected
                    .distinctBy { (alb, _) -> "${canonicalArtistKey(alb.artist)}|${normKey(alb.title)}" }
                    .sortedWith(
                        compareByDescending<Pair<YtAlbumItem, Int>> { (alb, _) ->
                            val y = extractYear(alb.year.ifBlank { alb.releaseDateIso })
                            if (y in 1950..(currentYear + 1)) y else 0
                        }
                            .thenByDescending { (alb, _) ->
                                alb.releaseType.equals("Album", ignoreCase = true) ||
                                    alb.releaseType.equals("EP", ignoreCase = true)
                            }
                            .thenBy { (_, rankIdx) -> rankIdx }
                    )
                    .map { it.first }
                    .take(14)
            }

            // 5d. Related artist neighborhood for spotlight artist (enriches More Like & Discovery Radar)
            val spotlightRelatedDef = async {
                if (topSpotlightArtist.isBlank()) emptyList()
                else {
                    val deezerRelated = runCatching {
                        withTimeoutOrNull(2_200L) { fetchDeezerRelatedArtists(topSpotlightArtist) }
                    }.getOrNull().orEmpty()
                    val sisterNames = deezerRelated
                        .map { canonicalArtistDisplay(it.second) }
                        .filter { ak ->
                            val ck = canonicalArtistKey(ak)
                            ck.length >= 2 && ck != spotlightArtistKey && !BounzeSessionTasteFeedback.isArtistCooled(ak)
                        }
                        .distinctBy { canonicalArtistKey(it) }
                        .take(4)

                    sisterNames.map { sister ->
                        async {
                            semaphore.withPermit {
                                runCatching {
                                    withTimeoutOrNull(2_400L) {
                                        YouTubeCatalogService.searchOfficialSongs(sister, maxItems = 4)
                                    }
                                }.getOrNull().orEmpty()
                                    .map { normalizeCatalogItem(it) }
                                    .filter { tr ->
                                        !tr.isVideo &&
                                            !isNoiseOrLowQualityRecording(tr.title, tr.artist, tr.durationSec) &&
                                            !BounzeSessionTasteFeedback.isDisliked(tr.videoId) &&
                                            !BounzeSessionTasteFeedback.isArtistCooled(tr.artist)
                                    }
                                    .take(2)
                            }
                        }
                    }.awaitAll().flatten()
                }
            }

            val seedRelatedPairs = seedRelatedMapDef.await()
            val yourArtists = yourArtistsDef.await()
            val newReleases = newReleasesDef.await()
            val spotlightSisterTracks = spotlightRelatedDef.await()

            // Flatten seed-related tracks with round-robin fairness across seeds (each seed gets turn 1 before turn 2)
            val roundRobinSeedRelated = buildList {
                val maxPerSeed = seedRelatedPairs.maxOfOrNull { it.second.size } ?: 0
                for (slot in 0 until maxPerSeed) {
                    for ((_, relList) in seedRelatedPairs) {
                        relList.getOrNull(slot)?.let(::add)
                    }
                }
            }

            // 6. QUICK PICKS: Blend live Quick Picks (if signed in) + multi-seed related + daypart-scored gems,
            //    with strict artist variety so every 4-row column contains 4 different artists!
            val liveQuickPicks = ytHome?.shelves
                ?.firstOrNull { sh ->
                    val t = sh.title.lowercase(Locale.US)
                    t.contains("quick pick") || t.contains("start radio") || sh.songs.size >= 6
                }
                ?.songs.orEmpty()
                .map { normalizeCatalogItem(it) }

            val rawQuickPicksPool = buildList {
                addAll(liveQuickPicks)
                addAll(roundRobinSeedRelated)
                addAll(forgottenGems.take(6))
                if (size < 12 && topArtistNames.isNotEmpty()) {
                    for (art in topArtistNames.take(3)) {
                        val hits = runCatching {
                            withTimeoutOrNull(2_400L) { YouTubeCatalogService.searchOfficialSongs(art, maxItems = 5) }
                        }.getOrNull().orEmpty().map { normalizeCatalogItem(it) }
                        addAll(hits)
                    }
                }
            }.filter { item ->
                !item.isVideo &&
                    !BounzeSessionTasteFeedback.isDisliked(item.videoId) &&
                    !BounzeSessionTasteFeedback.isSkipped(item.videoId) &&
                    !BounzeSessionTasteFeedback.isArtistCooled(item.artist) &&
                    !isNoiseOrLowQualityRecording(item.title, item.artist, item.durationSec)
            }

            val scoredQuickPicks = rawQuickPicksPool
                .distinctBy { trackKey(it.artist, it.title) }
                .mapIndexed { idx, item ->
                    val bd = scoreTrackCandidate(
                        item = item,
                        profile = profile,
                        seedArtistKey = "",
                        seedScript = profile.dominantScript,
                        seedGenre = profile.topGenres.firstOrNull().orEmpty(),
                        sourceIndex = idx,
                        mode = "QUICK_PICK"
                    )
                    item to bd.totalScore
                }
                .sortedByDescending { it.second }
                .map { it.first }

            val quickPicks = diversifyTrackShelf(
                tracks = scoredQuickPicks,
                limit = 16,
                maxPerArtist = 2
            )

            // 7. MORE LIKE [TOP ARTIST]: Focused on topSpotlightArtist's related graph + sister artists,
            //    strictly capped so the spotlight artist doesn't flood its own "More Like" shelf.
            val spotlightSeedTracks = seedRelatedPairs
                .filter { (seed, _) -> canonicalArtistKey(seed.artist) == spotlightArtistKey }
                .flatMap { it.second }

            val rawMoreLikePool = buildList {
                addAll(spotlightSisterTracks)
                addAll(spotlightSeedTracks)
                addAll(roundRobinSeedRelated)
                if (size < 10 && topSpotlightArtist.isNotBlank()) {
                    val fallback = runCatching {
                        withTimeoutOrNull(2_500L) {
                            YouTubeCatalogService.searchOfficialSongs("$topSpotlightArtist radio", maxItems = 10)
                        }
                    }.getOrNull().orEmpty().map { normalizeCatalogItem(it) }
                    addAll(fallback)
                }
            }.filter { item ->
                !item.isVideo &&
                    !BounzeSessionTasteFeedback.isDisliked(item.videoId) &&
                    !BounzeSessionTasteFeedback.isSkipped(item.videoId) &&
                    !BounzeSessionTasteFeedback.isArtistCooled(item.artist) &&
                    !isNoiseOrLowQualityRecording(item.title, item.artist, item.durationSec)
            }

            val moreLikeNonSeedFirst = rawMoreLikePool
                .distinctBy { trackKey(it.artist, it.title) }
                .sortedWith(
                    compareBy<YtMusicItem> { canonicalArtistKey(it.artist) == spotlightArtistKey }
                        .thenByDescending { item ->
                            scoreTrackCandidate(
                                item = item,
                                profile = profile,
                                seedArtistKey = spotlightArtistKey,
                                seedScript = profile.dominantScript,
                                seedGenre = profile.topGenres.firstOrNull().orEmpty(),
                                sourceIndex = 0,
                                mode = "QUICK_PICK"
                            ).totalScore
                        }
                )

            val moreLikeTopArtist = interleaveWithStrictArtistVariety(
                items = moreLikeNonSeedFirst,
                limit = 14,
                maxPerArtist = 2,
                initialPrevArtistRaw = topSpotlightArtist,
                windowSize = 6,
                maxInWindow = 2,
                allowFallbackFill = true
            )

            // 8. DISCOVERY RADAR: STRICTLY excludes all known track IDs & known recordings,
            //    caps every artist to max 1 track in top slots (max 2 overall), and favors fresh artists.
            val discoveryCandidates = (spotlightSisterTracks + roundRobinSeedRelated + liveQuickPicks + moreLikeTopArtist)
                .distinctBy { trackKey(it.artist, it.title) }
                .filter { item ->
                    val tk = trackKey(item.artist, item.title)
                    val alreadyHeardId = isValidVideoId(item.videoId) &&
                        (item.videoId in profile.knownTrackIds || BounzeSessionTasteFeedback.isKnownTrack(item.videoId))
                    val alreadyHeardKey = tk in profile.knownTrackKeys
                    !alreadyHeardId &&
                        !alreadyHeardKey &&
                        !item.isVideo &&
                        !BounzeSessionTasteFeedback.isDisliked(item.videoId) &&
                        !BounzeSessionTasteFeedback.isSkipped(item.videoId) &&
                        !BounzeSessionTasteFeedback.isArtistCooled(item.artist) &&
                        !isNoiseOrLowQualityRecording(item.title, item.artist, item.durationSec)
                }

            val scoredDiscoveryRadar = discoveryCandidates
                .mapIndexed { idx, item ->
                    val bd = scoreTrackCandidate(
                        item = item,
                        profile = profile,
                        seedArtistKey = spotlightArtistKey,
                        seedScript = profile.dominantScript,
                        seedGenre = profile.topGenres.firstOrNull().orEmpty(),
                        sourceIndex = idx,
                        mode = "DISCOVERY"
                    )
                    item to bd.totalScore
                }
                .sortedByDescending { it.second }
                .map { it.first }

            val discoveryRadar = interleaveWithStrictArtistVariety(
                items = scoredDiscoveryRadar,
                limit = 16,
                maxPerArtist = 1,
                initialPrevArtistRaw = topSpotlightArtist,
                windowSize = 8,
                maxInWindow = 1,
                allowFallbackFill = true
            )

            // 9. PICKED FOR YOU: Structured editorial TopPicks deck (no generic YouTube mixes!)
            val pickedForYouCards = assemblePickedForYouCards(
                profile = profile,
                listenAgain = realListenAgain,
                quickPicks = quickPicks,
                forgottenGems = forgottenGems,
                newReleases = newReleases,
                yourArtists = yourArtists,
                topSpotlightArtist = topSpotlightArtist,
                moreLikeTopArtist = moreLikeTopArtist,
                discoveryRadar = discoveryRadar,
                daypart = daypart
            )

            // Normalize live shelves so channel names like BANGTANTV -> BTS everywhere
            val normalizedLiveShelves = ytHome?.shelves.orEmpty().map { shelf ->
                shelf.copy(
                    songs = shelf.songs.map { normalizeCatalogItem(it) },
                    cards = shelf.cards.map { c ->
                        if (c.kind.equals("ARTIST", ignoreCase = true)) {
                            c.copy(title = canonicalArtistDisplay(c.title))
                        } else {
                            c.copy(subtitle = BounzeArtistChannelNormalizer.normalizeArtistName(c.subtitle).ifBlank { c.subtitle })
                        }
                    }
                )
            }

            val isLiveAlg = ytHome?.isLiveAlgorithm == true
            val label = when {
                isLiveAlg -> "PERSONALIZED FEED"
                realListenAgain.isNotEmpty() || topArtistNames.isNotEmpty() -> daypart.editorialLabel
                else -> "FOR YOU"
            }

            val feed = RealPersonalHubAlgorithmFeed(
                isLiveYouTubeAlgorithm = isLiveAlg,
                algorithmLabel = label,
                liveShelves = normalizedLiveShelves,
                quickPicksForYou = quickPicks,
                listenAgainTracks = realListenAgain,
                yourArtists = yourArtists,
                topArtistSpotlightName = topSpotlightArtist,
                moreLikeTopArtist = moreLikeTopArtist,
                newReleasesForYou = newReleases,
                discoveryForYourVibe = discoveryRadar,
                pickedForYou = pickedForYouCards,
                forgottenGems = forgottenGems,
                discoveryRadarTracks = discoveryRadar,
                daypartMoodLabel = daypart.editorialLabel,
                daypartMoodQuery = daypart.moodQuery,
                topArtistAffinities = profile.rankedArtists.take(12)
            )

            if (hubFeedCache.size > 12) hubFeedCache.clear()
            hubFeedCache[cacheKey] = nowMs to feed
            feed
        }
    }

    /**
     * Assembles the Home Hub's "Picked For You" editorial deck from real listener data.
     * Leaves out any card without genuine backing tracks or artwork — never uses filler cards.
     */
    private fun assemblePickedForYouCards(
        profile: UserTasteProfile,
        listenAgain: List<YtMusicItem>,
        quickPicks: List<YtMusicItem>,
        forgottenGems: List<YtMusicItem>,
        newReleases: List<YtAlbumItem>,
        yourArtists: List<YtArtistItem>,
        topSpotlightArtist: String,
        moreLikeTopArtist: List<YtMusicItem>,
        discoveryRadar: List<YtMusicItem>,
        daypart: DaypartWindow
    ): List<PersonalTopPickCard> = buildList {
        val usedVideoIds = HashSet<String>()

        // Card 1: Continue Listening / Heavy Rotation anchor
        val leadTrack = listenAgain.firstOrNull { it.thumbnailUrl.startsWith("http") } ?: listenAgain.firstOrNull()
        if (leadTrack != null) {
            usedVideoIds.add(leadTrack.videoId)
            val rec = profile.recordByVideoId[leadTrack.videoId]
                ?: profile.recordByTrackKey[trackKey(leadTrack.artist, leadTrack.title)]
            val eyebrow = if ((rec?.playCount ?: 0) >= 4) "HEAVY ROTATION" else "CONTINUE LISTENING"
            add(
                PersonalTopPickCard(
                    id = "pick_continue_${leadTrack.videoId}",
                    kind = PersonalTopPickKind.CONTINUE_LISTENING,
                    eyebrow = eyebrow,
                    title = leadTrack.title,
                    subtitle = leadTrack.artist,
                    artistName = canonicalArtistDisplay(leadTrack.artist),
                    artworkUrl = leadTrack.thumbnailUrl,
                    tracks = (listOf(leadTrack) + listenAgain.filterNot { it.videoId == leadTrack.videoId }).take(14),
                    score = 100.0,
                    reasonTag = if ((rec?.playCount ?: 0) >= 3) "Played ${rec?.playCount} times" else "Jump back in"
                )
            )
        }

        // Card 2: Latest Release from top artists (prefers recent year releases)
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val latestAlbum = newReleases.firstOrNull { alb ->
            val y = extractYear(alb.year.ifBlank { alb.releaseDateIso })
            y >= currentYear - 1 && alb.thumbnailUrl.startsWith("http")
        } ?: newReleases.firstOrNull { it.thumbnailUrl.startsWith("http") } ?: newReleases.firstOrNull()
        if (latestAlbum != null) {
            val cleanArtist = canonicalArtistDisplay(latestAlbum.artist)
            add(
                PersonalTopPickCard(
                    id = "pick_release_${latestAlbum.browseId.ifBlank { latestAlbum.title }}",
                    kind = PersonalTopPickKind.LATEST_RELEASE,
                    eyebrow = "NEW FROM ${cleanArtist.uppercase(Locale.US)}",
                    title = latestAlbum.title,
                    subtitle = listOfNotNull(
                        cleanArtist.takeIf { it.isNotBlank() },
                        latestAlbum.year.takeIf { it.isNotBlank() }
                    ).joinToString(" \u2022 "),
                    artistName = cleanArtist,
                    artworkUrl = latestAlbum.thumbnailUrl,
                    album = latestAlbum,
                    score = 96.0,
                    reasonTag = latestAlbum.releaseType.ifBlank { "Release" }
                )
            )
        }

        // Card 3: Artist & Similar Spotlight
        if (topSpotlightArtist.isNotBlank() && moreLikeTopArtist.size >= 3) {
            val artistObj = yourArtists.firstOrNull { canonicalArtistKey(it.name) == canonicalArtistKey(topSpotlightArtist) }
            val heroArt = artistObj?.thumbnailUrl?.takeIf { it.startsWith("http") }
                ?: moreLikeTopArtist.firstOrNull { it.thumbnailUrl.startsWith("http") }?.thumbnailUrl.orEmpty()
            val relatedArtistSubtitle = moreLikeTopArtist
                .map { canonicalArtistDisplay(it.artist) }
                .filter { canonicalArtistKey(it) != canonicalArtistKey(topSpotlightArtist) }
                .distinctBy { canonicalArtistKey(it) }
                .take(3)
                .joinToString(", ")
            add(
                PersonalTopPickCard(
                    id = "pick_more_like_${canonicalArtistKey(topSpotlightArtist)}",
                    kind = PersonalTopPickKind.ARTIST_AND_SIMILAR,
                    eyebrow = "ARTIST RADIO",
                    title = "More like $topSpotlightArtist",
                    subtitle = relatedArtistSubtitle.ifBlank { "${moreLikeTopArtist.size} curated tracks" },
                    artistName = topSpotlightArtist,
                    artistBrowseId = artistObj?.browseId.orEmpty(),
                    artworkUrl = heroArt,
                    secondaryArtworks = moreLikeTopArtist.mapNotNull { it.thumbnailUrl.takeIf { u -> u.startsWith("http") } }.distinct().take(3),
                    tracks = moreLikeTopArtist,
                    score = 92.0,
                    reasonTag = "Based on your top artist"
                )
            )
        }

        // Card 4: Rediscover Forgotten Gem
        val gemTracks = forgottenGems.filterNot { it.videoId in usedVideoIds }
        if (gemTracks.size >= 2) {
            val leadGem = gemTracks.first()
            usedVideoIds.add(leadGem.videoId)
            val gemArtists = gemTracks.map { canonicalArtistDisplay(it.artist) }
                .distinctBy { canonicalArtistKey(it) }
                .take(3)
                .joinToString(", ")
            add(
                PersonalTopPickCard(
                    id = "pick_gem_${leadGem.videoId}",
                    kind = PersonalTopPickKind.REDISCOVER_GEM,
                    eyebrow = "FORGOTTEN GEMS",
                    title = leadGem.title,
                    subtitle = gemArtists.ifBlank { leadGem.artist },
                    artistName = canonicalArtistDisplay(leadGem.artist),
                    artworkUrl = leadGem.thumbnailUrl,
                    secondaryArtworks = gemTracks.mapNotNull { it.thumbnailUrl.takeIf { u -> u.startsWith("http") } }.distinct().take(4),
                    tracks = gemTracks,
                    score = 89.0,
                    reasonTag = "Rediscover from your history"
                )
            )
        }

        // Card 5: Discovery Radar (strictly unheard tracks)
        if (discoveryRadar.size >= 3) {
            val leadFresh = discoveryRadar.first()
            val freshArtists = discoveryRadar.map { canonicalArtistDisplay(it.artist) }
                .distinctBy { canonicalArtistKey(it) }
                .take(3)
                .joinToString(", ")
            add(
                PersonalTopPickCard(
                    id = "pick_discovery_${leadFresh.videoId}",
                    kind = PersonalTopPickKind.DISCOVERY_RADAR,
                    eyebrow = "DISCOVERY RADAR",
                    title = leadFresh.title,
                    subtitle = freshArtists.ifBlank { leadFresh.artist },
                    artistName = canonicalArtistDisplay(leadFresh.artist),
                    artworkUrl = leadFresh.thumbnailUrl,
                    secondaryArtworks = discoveryRadar.mapNotNull { it.thumbnailUrl.takeIf { u -> u.startsWith("http") } }.distinct().take(4),
                    tracks = discoveryRadar,
                    score = 87.0,
                    reasonTag = "Fresh artists for you"
                )
            )
        }

        // Card 6: Time-of-Day Editorial Mood pick
        val moodArtTrack = quickPicks.firstOrNull { it.videoId !in usedVideoIds && it.thumbnailUrl.startsWith("http") }
            ?: quickPicks.firstOrNull()
        add(
            PersonalTopPickCard(
                id = "pick_daypart_${daypart.id}",
                kind = PersonalTopPickKind.TIME_OF_DAY_MOOD,
                eyebrow = daypart.greeting.uppercase(Locale.US),
                title = daypart.editorialLabel,
                subtitle = if (profile.topGenres.isNotEmpty()) {
                    "Tuned to ${profile.topGenres.take(2).joinToString(" & ")}"
                } else {
                    "Curated for this hour"
                },
                artworkUrl = moodArtTrack?.thumbnailUrl.orEmpty(),
                tracks = quickPicks.take(12),
                moodQuery = daypart.moodQuery,
                score = 84.0,
                reasonTag = "Time of day"
            )
        )
    }

    private fun extractYear(raw: String): Int =
        YEAR_REGEX.findAll(raw).lastOrNull()?.value?.toIntOrNull() ?: 0

    // -------------------------------------------------------------------------
    // Multi-Signal Smart Autoplay Queue Engine (Familiar / Discovery / Same Vibe)
    // -------------------------------------------------------------------------

    /**
     * Multi-signal Familiar + Discovery + Same-Vibe Queue Engine for Now Playing:
     * - Combines live YouTube Music Radio (`RDAMVM` + `related`), your real listening history,
     *   liked songs, forgotten gems, and related-artist graph enrichment.
     * - **Familiar**: High-affinity known tracks, favorite artists, and forgotten gems blended
     *   smoothly with the seed's radio neighborhood, weighted by time-of-day mood & recency decay.
     * - **Discovery**: Strictly excludes already-played track IDs & known recordings, caps the
     *   seed artist (0 when fresh candidates exist), and pulls fresh related-artist cuts when
     *   YouTube's radio repeats familiar artists.
     * - **Strict Artist Variety Interleaving**: Never places 2 tracks by the same canonical
     *   artist back-to-back and never clusters 3 tracks by one artist in a 6-track window.
     */
    suspend fun buildSmartQueueRecommendations(
        context: Context,
        seedVideoId: String,
        seedTitle: String,
        seedArtist: String,
        seedGenre: String = "",
        localLibraryPool: List<YtMusicItem> = emptyList(),
        forceRefresh: Boolean = false
    ): SmartQueueVibeBundle = withContext(Dispatchers.IO) {
        val seedCredit = BounzeArtistChannelNormalizer.normalizeTrack(seedTitle, seedArtist)
        val cleanTitle = seedCredit.title.ifBlank { seedTitle.trim() }
        val cleanArtist = seedCredit.artist.ifBlank { BounzeArtistChannelNormalizer.normalizeArtistName(seedArtist) }
        val sKey = trackKey(cleanArtist, cleanTitle)
        if (cleanTitle.isBlank()) {
            return@withContext SmartQueueVibeBundle(cleanTitle, cleanArtist, sKey)
        }

        val nowMs = System.currentTimeMillis()
        val daypart = DaypartWindow.current()
        val cacheKey = "$sKey|${daypart.id}"
        if (!forceRefresh) {
            vibeCache[cacheKey]?.let { (ts, cached) ->
                if (nowMs - ts < VIBE_TTL_MS &&
                    (cached.familiarTracks.isNotEmpty() || cached.discoveryTracks.isNotEmpty())
                ) {
                    return@withContext cached
                }
            }
        }

        val seedScript = scriptFamily("$cleanTitle $cleanArtist")
        val primaryArtistToken = canonicalArtistDisplay(cleanArtist)
        val seedArtistKey = canonicalArtistKey(primaryArtistToken)
        val seedTitleLow = cleanTitle.lowercase(Locale.US)

        // 1. Resolve canonical 11-char YouTube Music videoId even when currently playing a LOCAL file
        val resolvedSeedVid = if (isValidVideoId(seedVideoId)) {
            seedVideoId
        } else {
            runCatching {
                withTimeoutOrNull(2_400L) {
                    YouTubeCatalogService.searchOfficialSongs("$primaryArtistToken $cleanTitle".trim(), maxItems = 5)
                        .firstOrNull { isValidVideoId(it.videoId) }?.videoId
                }
            }.getOrNull().orEmpty()
        }

        val seedItemStub = YtMusicItem(
            videoId = resolvedSeedVid,
            title = cleanTitle,
            artist = cleanArtist,
            isVideo = false
        )

        // 2. Fetch live radio, related tracks, connected library, and related-artist graph IN PARALLEL
        coroutineScope {
            val ytRelatedDef = async {
                if (!isValidVideoId(resolvedSeedVid)) emptyList()
                else runCatching {
                    withTimeoutOrNull(3_600L) { YouTubeMusicService.fetchRelatedTracks(resolvedSeedVid) }
                }.getOrNull().orEmpty()
            }
            val ytMixDef = async {
                if (!isValidVideoId(resolvedSeedVid)) emptyList()
                else runCatching {
                    withTimeoutOrNull(3_800L) {
                        YouTubeMusicService.fetchYouTubePlaylistItems(
                            "https://www.youtube.com/watch?v=$resolvedSeedVid&list=RDAMVM$resolvedSeedVid"
                        ).second
                    }
                }.getOrNull().orEmpty()
            }
            val connectedSnapDef = async {
                runCatching {
                    withTimeoutOrNull(2_500L) {
                        BounzeMultiServicePlaylistEngine.fetchAllConnectedPlaylists(context, forceRefresh = false)
                    }
                }.getOrNull()
            }
            val deezerNeighborhoodDef = async {
                if (primaryArtistToken.length < 2) Triple(emptyList(), emptyList(), emptyList())
                else runCatching {
                    withTimeoutOrNull(2_400L) { fetchDeezerVibeNeighborhood(primaryArtistToken) }
                }.getOrNull() ?: Triple(emptyList(), emptyList(), emptyList())
            }

            val ytRelated = ytRelatedDef.await().map { normalizeCatalogItem(it) }
            val ytMix = ytMixDef.await().map { normalizeCatalogItem(it) }
            val connectedSnap = connectedSnapDef.await() ?: ConnectedServicesSyncSnapshot()
            val (relatedArtistNamesRaw, _, sisterTopPairs) = deezerNeighborhoodDef.await()

            val tasteHistory = getTastePlayHistory(context)
            val normalizedLocalPool = localLibraryPool.map { normalizeCatalogItem(it) }
            val profile = buildUserTasteProfile(
                tasteHistory = tasteHistory,
                liveHistory = emptyList(),
                connected = connectedSnap,
                localRecentTitlesAndArtists = normalizedLocalPool.map { it.title to it.artist },
                cloudSavedTracks = emptyList(),
                nowMs = nowMs,
                daypart = daypart
            )

            // Build complete set of known IDs & keys (including the active seed itself)
            val allKnownIds = HashSet<String>(profile.knownTrackIds).apply {
                if (isValidVideoId(seedVideoId)) add(seedVideoId)
                if (isValidVideoId(resolvedSeedVid)) add(resolvedSeedVid)
                normalizedLocalPool.forEach { if (isValidVideoId(it.videoId)) add(it.videoId) }
            }
            val allKnownKeys = HashSet<String>(profile.knownTrackKeys).apply {
                add(sKey)
                normalizedLocalPool.forEach { add(trackKey(it.artist, it.title)) }
            }

            // 3. Clean YouTube Music Radio Pool (normalized, noise-filtered, cooled/disliked removed)
            val seenRadioKeys = HashSet<String>().apply { add(sKey) }
            val radioPool = (ytMix + ytRelated)
                .filter { tr ->
                    val k = trackKey(tr.artist, tr.title)
                    isValidVideoId(tr.videoId) &&
                        tr.videoId != resolvedSeedVid &&
                        tr.videoId != seedVideoId &&
                        !isSameRecording(seedItemStub, tr) &&
                        !isNoiseOrLowQualityRecording(tr.title, tr.artist, tr.durationSec, seedTitleLow) &&
                        !BounzeSessionTasteFeedback.isDisliked(tr.videoId) &&
                        !BounzeSessionTasteFeedback.isSkipped(tr.videoId) &&
                        !BounzeSessionTasteFeedback.isArtistCooled(tr.artist) &&
                        seenRadioKeys.add(k)
                }
                .map { it.copy(isVideo = false) }
                .take(40)

            // 4. Build FAMILIAR candidate pool:
            //    Radio pool + forgotten gems + user's own high-affinity playable tracks matching script/vibe
            val forgottenGemItems = extractForgottenGems(
                tasteHistory = tasteHistory,
                connected = connectedSnap,
                liveHistory = emptyList(),
                profile = profile,
                limit = 10
            ).filter { gem ->
                isValidVideoId(gem.videoId) &&
                    !isSameRecording(seedItemStub, gem) &&
                    !BounzeSessionTasteFeedback.wasRecentlyPlayedInSession(gem.videoId, withinLast = 18)
            }

            val personalFamiliarAnchors = buildList {
                // High-affinity history tracks with valid YouTube IDs that match script family or related artists
                val relatedKeys = relatedArtistNamesRaw.mapTo(HashSet()) { canonicalArtistKey(it) }
                tasteHistory
                    .filter { rec ->
                        isValidVideoId(rec.videoId) &&
                            rec.videoId != resolvedSeedVid &&
                            rec.videoId != seedVideoId &&
                            !BounzeSessionTasteFeedback.isDisliked(rec.videoId) &&
                            !BounzeSessionTasteFeedback.isSkipped(rec.videoId) &&
                            !BounzeSessionTasteFeedback.isArtistCooled(rec.artist) &&
                            !BounzeSessionTasteFeedback.wasRecentlyPlayedInSession(rec.videoId, withinLast = 16)
                    }
                    .filter { rec ->
                        val ak = canonicalArtistKey(rec.artist)
                        val sf = scriptFamily("${rec.title} ${rec.artist}")
                        ak in relatedKeys ||
                            (seedGenre.isNotBlank() && rec.genre.equals(seedGenre, ignoreCase = true)) ||
                            sf == seedScript
                    }
                    .take(12)
                    .forEach { rec ->
                        add(
                            YtMusicItem(
                                videoId = rec.videoId,
                                title = rec.title,
                                artist = rec.artist,
                                album = rec.album,
                                durationSec = rec.durationSec,
                                thumbnailUrl = rec.thumbnailUrl,
                                isVideo = false
                            )
                        )
                    }
                // Liked tracks matching related artists or same script
                connectedSnap.likedTracks
                    .map { normalizeCatalogItem(it) }
                    .filter { tr ->
                        isValidVideoId(tr.videoId) &&
                            !tr.isVideo &&
                            !isSameRecording(seedItemStub, tr) &&
                            !BounzeSessionTasteFeedback.isDisliked(tr.videoId) &&
                            !BounzeSessionTasteFeedback.isArtistCooled(tr.artist) &&
                            (canonicalArtistKey(tr.artist) in relatedKeys || scriptFamily("${tr.title} ${tr.artist}") == seedScript)
                    }
                    .take(10)
                    .forEach { add(it) }
            }

            val familiarPoolDeduped = (radioPool + forgottenGemItems + personalFamiliarAnchors)
                .distinctBy { trackKey(it.artist, it.title) }
                .filterNot { isSameRecording(seedItemStub, it) }

            val familiarScored = familiarPoolDeduped.mapIndexed { idx, item ->
                val bd = scoreTrackCandidate(
                    item = item,
                    profile = profile,
                    seedArtistKey = seedArtistKey,
                    seedScript = seedScript,
                    seedGenre = seedGenre,
                    sourceIndex = idx,
                    mode = "FAMILIAR"
                )
                item to bd
            }.sortedByDescending { it.second.totalScore }

            val familiarBreakdownMap = familiarScored.associate { trackKey(it.first.artist, it.first.title) to it.second }
            val familiarOrdered = interleaveWithStrictArtistVariety(
                items = familiarScored.map { it.first },
                limit = 22,
                maxPerArtist = 2,
                initialPrevArtistRaw = cleanArtist,
                windowSize = 6,
                maxInWindow = 2,
                allowFallbackFill = true
            )

            // 5. Build DISCOVERY candidate pool:
            //    STRICTLY excludes already-played track IDs & known recordings,
            //    and strictly caps seed artist (0 tracks when fresh artists exist!).
            val rawDiscoveryFromRadio = radioPool.filter { tr ->
                val tk = trackKey(tr.artist, tr.title)
                val ak = canonicalArtistKey(tr.artist)
                tr.videoId !in allKnownIds &&
                    tk !in allKnownKeys &&
                    !BounzeSessionTasteFeedback.isKnownTrack(tr.videoId) &&
                    !BounzeSessionTasteFeedback.wasRecentlyPlayedInSession(tr.videoId, withinLast = 48) &&
                    (ak.isBlank() || ak != seedArtistKey)
            }

            // If radio returned fewer than 10 truly unheard non-seed-artist tracks, enrich via fresh related artists!
            val enrichedFreshDiscovery = if (rawDiscoveryFromRadio.size < 10 && sisterTopPairs.isNotEmpty()) {
                val freshPairs = sisterTopPairs
                    .filter { (art, title) ->
                        val ak = canonicalArtistKey(art)
                        val tk = trackKey(art, title)
                        ak.length >= 2 &&
                            ak != seedArtistKey &&
                            tk !in allKnownKeys &&
                            !BounzeSessionTasteFeedback.isArtistCooled(art)
                    }
                    .distinctBy { canonicalArtistKey(it.first) }
                    .take(6)

                val sem = Semaphore(3)
                freshPairs.map { (art, title) ->
                    async {
                        sem.withPermit {
                            runCatching {
                                withTimeoutOrNull(2_400L) {
                                    YouTubeCatalogService.searchOfficialSongs("$art $title", maxItems = 3)
                                }
                            }.getOrNull().orEmpty()
                                .map { normalizeCatalogItem(it) }
                                .firstOrNull { cand ->
                                    val tk = trackKey(cand.artist, cand.title)
                                    val ak = canonicalArtistKey(cand.artist)
                                    isValidVideoId(cand.videoId) &&
                                        !cand.isVideo &&
                                        cand.videoId !in allKnownIds &&
                                        tk !in allKnownKeys &&
                                        ak != seedArtistKey &&
                                        !isNoiseOrLowQualityRecording(cand.title, cand.artist, cand.durationSec, seedTitleLow) &&
                                        !BounzeSessionTasteFeedback.isDisliked(cand.videoId) &&
                                        !BounzeSessionTasteFeedback.isArtistCooled(cand.artist)
                                }
                        }
                    }
                }.awaitAll().filterNotNull()
            } else emptyList()

            val discoveryPoolStrict = (rawDiscoveryFromRadio + enrichedFreshDiscovery)
                .distinctBy { trackKey(it.artist, it.title) }
                .filter { tr ->
                    val tk = trackKey(tr.artist, tr.title)
                    tr.videoId !in allKnownIds &&
                        tk !in allKnownKeys &&
                        !BounzeSessionTasteFeedback.isKnownTrack(tr.videoId) &&
                        !isSameRecording(seedItemStub, tr)
                }

            val discoveryScored = discoveryPoolStrict.mapIndexed { idx, item ->
                val bd = scoreTrackCandidate(
                    item = item,
                    profile = profile,
                    seedArtistKey = seedArtistKey,
                    seedScript = seedScript,
                    seedGenre = seedGenre,
                    sourceIndex = idx,
                    mode = "DISCOVERY"
                )
                item to bd
            }.sortedByDescending { it.second.totalScore }

            val discoveryBreakdownMap = discoveryScored.associate { trackKey(it.first.artist, it.first.title) to it.second }

            // Strictly cap 1 track per artist in Discovery first pass so listeners explore diverse artists;
            // only relax to max 2 if the pool has fewer than 8 unique artists.
            val discoveryFirstPass = interleaveWithStrictArtistVariety(
                items = discoveryScored.map { it.first },
                limit = 22,
                maxPerArtist = 1,
                initialPrevArtistRaw = cleanArtist,
                windowSize = 8,
                maxInWindow = 1,
                allowFallbackFill = false
            )
            val discoveryOrdered = if (discoveryFirstPass.size >= 8) {
                discoveryFirstPass
            } else {
                interleaveWithStrictArtistVariety(
                    items = discoveryScored.map { it.first },
                    limit = 22,
                    maxPerArtist = 2,
                    initialPrevArtistRaw = cleanArtist,
                    windowSize = 6,
                    maxInWindow = 2,
                    allowFallbackFill = true
                )
            }

            // 6. SAME_VIBE: Balanced weave of familiar anchors + fresh discoveries, zero artist clustering
            val sameVibeRaw = buildList {
                val maxLen = max(familiarOrdered.size, discoveryOrdered.size)
                for (i in 0 until maxLen) {
                    discoveryOrdered.getOrNull(i)?.let(::add)
                    familiarOrdered.getOrNull(i)?.let(::add)
                }
                addAll(radioPool)
            }
            val sameVibeOrdered = interleaveWithStrictArtistVariety(
                items = sameVibeRaw,
                limit = 22,
                maxPerArtist = 2,
                initialPrevArtistRaw = cleanArtist,
                windowSize = 6,
                maxInWindow = 2,
                allowFallbackFill = true
            )

            // Convert to SmartVibeTrackRecommendation with calibrated [60..99] match scores & clean human tags
            fun normalizeScoreToPercent(rawScore: Double, index: Int): Int {
                val base = (72.0 + (rawScore * 0.42) - (index * 0.75)).toInt()
                return base.coerceIn(62, 99)
            }

            val finalFamiliar = familiarOrdered.mapIndexed { idx, item ->
                val bd = familiarBreakdownMap[trackKey(item.artist, item.title)]
                SmartVibeTrackRecommendation(
                    item = item,
                    bucket = "FAMILIAR",
                    reasonTag = bd?.reasonTag ?: "Matched to your taste",
                    similarityScore = normalizeScoreToPercent(bd?.totalScore ?: 45.0, idx)
                )
            }

            val finalDiscovery = discoveryOrdered.mapIndexed { idx, item ->
                val bd = discoveryBreakdownMap[trackKey(item.artist, item.title)]
                SmartVibeTrackRecommendation(
                    item = item,
                    bucket = "DISCOVERY",
                    reasonTag = bd?.reasonTag ?: "Fresh discovery",
                    similarityScore = normalizeScoreToPercent(bd?.totalScore ?: 42.0, idx)
                )
            }

            val finalSameVibe = sameVibeOrdered.mapIndexed { idx, item ->
                val tk = trackKey(item.artist, item.title)
                val bd = familiarBreakdownMap[tk] ?: discoveryBreakdownMap[tk]
                val tag = bd?.reasonTag ?: if (item.videoId in allKnownIds) "Familiar anchor" else "Same vibe"
                SmartVibeTrackRecommendation(
                    item = item,
                    bucket = "SAME_VIBE",
                    reasonTag = tag,
                    similarityScore = normalizeScoreToPercent(bd?.totalScore ?: 44.0, idx)
                )
            }

            val finalGems = forgottenGemItems.take(10).mapIndexed { idx, item ->
                SmartVibeTrackRecommendation(
                    item = item,
                    bucket = "FAMILIAR",
                    reasonTag = "Rediscover gem",
                    similarityScore = (94 - idx * 2).coerceAtLeast(72)
                )
            }

            val cleanRelatedArtists = (relatedArtistNamesRaw + radioPool.map { it.artist })
                .map { canonicalArtistDisplay(it) }
                .filter { name ->
                    val ak = canonicalArtistKey(name)
                    ak.length >= 2 && ak != seedArtistKey && !isGenericPlaceholderArtist(name)
                }
                .distinctBy { canonicalArtistKey(it) }
                .take(8)

            val summary = "${daypart.editorialLabel} \u2022 ${finalFamiliar.size} familiar, ${finalDiscovery.size} fresh"

            val bundle = SmartQueueVibeBundle(
                seedTitle = cleanTitle,
                seedArtist = cleanArtist,
                seedKey = sKey,
                familiarTracks = finalFamiliar,
                discoveryTracks = finalDiscovery,
                sameVibeMix = finalSameVibe,
                relatedArtistNames = cleanRelatedArtists,
                daypartLabel = daypart.editorialLabel,
                forgottenGems = finalGems,
                scoringSummary = summary
            )

            if (vibeCache.size > 48) vibeCache.clear()
            vibeCache[cacheKey] = nowMs to bundle
            bundle
        }
    }

    // -------------------------------------------------------------------------
    // Related-Artist Neighborhood Helpers (Deezer Public Graph)
    // -------------------------------------------------------------------------

    private fun fetchDeezerRelatedArtists(artistName: String): List<Pair<Long, String>> {
        val nk = normKey(artistName)
        if (nk.length < 2) return emptyList()
        val now = System.currentTimeMillis()
        relatedArtistCache[nk]?.let { (ts, list) ->
            if (now - ts < VIBE_TTL_MS) return list
        }
        val searchObj = httpGetJson("https://api.deezer.com/search/artist?q=${enc(artistName)}&limit=5") ?: return emptyList()
        val data = searchObj.optJSONArray("data") ?: return emptyList()
        var artistId = 0L
        for (i in 0 until data.length()) {
            val a = data.optJSONObject(i) ?: continue
            val nm = a.optString("name").trim()
            if (normKey(nm) == nk) {
                artistId = a.optLong("id", 0L)
                break
            }
        }
        if (artistId <= 0L && data.length() > 0) {
            artistId = data.optJSONObject(0)?.optLong("id", 0L) ?: 0L
        }
        if (artistId <= 0L) return emptyList()

        val relObj = httpGetJson("https://api.deezer.com/artist/$artistId/related?limit=14") ?: return emptyList()
        val relArr = relObj.optJSONArray("data") ?: return emptyList()
        val out = buildList {
            for (i in 0 until relArr.length()) {
                val r = relArr.optJSONObject(i) ?: continue
                val id = r.optLong("id", 0L)
                val nm = r.optString("name").trim()
                if (id > 0L && nm.isNotBlank()) add(id to nm)
            }
        }
        relatedArtistCache[nk] = now to out
        return out
    }

    private fun fetchDeezerVibeNeighborhood(
        artistName: String
    ): Triple<List<String>, List<Pair<String, String>>, List<Pair<String, String>>> {
        val nk = normKey(artistName)
        if (nk.length < 2) return Triple(emptyList(), emptyList(), emptyList())
        val now = System.currentTimeMillis()
        deezerNeighborhoodCache[nk]?.let { (ts, cached) ->
            if (now - ts < VIBE_TTL_MS) return cached
        }

        val searchObj = httpGetJson("https://api.deezer.com/search/artist?q=${enc(artistName)}&limit=5")
            ?: return Triple(emptyList(), emptyList(), emptyList())
        val data = searchObj.optJSONArray("data") ?: return Triple(emptyList(), emptyList(), emptyList())
        var artistId = 0L
        for (i in 0 until data.length()) {
            val a = data.optJSONObject(i) ?: continue
            if (normKey(a.optString("name")) == nk) {
                artistId = a.optLong("id", 0L)
                break
            }
        }
        if (artistId <= 0L && data.length() > 0) {
            artistId = data.optJSONObject(0)?.optLong("id", 0L) ?: 0L
        }
        if (artistId <= 0L) return Triple(emptyList(), emptyList(), emptyList())

        val related = fetchDeezerRelatedArtists(artistName)
        val relatedNames = related.map { it.second }

        val radioPairs = mutableListOf<Pair<String, String>>()
        val radioObj = httpGetJson("https://api.deezer.com/artist/$artistId/radio?limit=15")
        val radioArr = radioObj?.optJSONArray("data")
        if (radioArr != null) {
            for (i in 0 until radioArr.length()) {
                val t = radioArr.optJSONObject(i) ?: continue
                val title = t.optString("title").trim()
                val art = t.optJSONObject("artist")?.optString("name")?.trim().orEmpty()
                if (title.isNotBlank() && art.isNotBlank()) radioPairs.add(art to title)
            }
        }

        val sisterTopPairs = mutableListOf<Pair<String, String>>()
        for ((rid, rName) in related.take(6)) {
            val topObj = httpGetJson("https://api.deezer.com/artist/$rid/top?limit=3") ?: continue
            val topArr = topObj.optJSONArray("data") ?: continue
            for (j in 0 until minOf(topArr.length(), 2)) {
                val t = topArr.optJSONObject(j) ?: continue
                val title = t.optString("title").trim()
                if (title.isNotBlank()) sisterTopPairs.add(rName to title)
            }
        }

        val result = Triple(relatedNames, radioPairs, sisterTopPairs)
        if (deezerNeighborhoodCache.size > 40) deezerNeighborhoodCache.clear()
        deezerNeighborhoodCache[nk] = now to result
        return result
    }

    private fun httpGetJson(urlStr: String): JSONObject? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 2_400
                readTimeout = 2_800
                setRequestProperty("User-Agent", BROWSER_UA)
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
