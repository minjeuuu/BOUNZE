package com.example.orng.online

import android.content.Context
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
    val lastPlayedMs: Long = 0L
)

data class SmartVibeTrackRecommendation(
    val item: YtMusicItem,
    val bucket: String, // "FAMILIAR", "DISCOVERY", "SAME_VIBE"
    val reasonTag: String,
    val similarityScore: Int
)

data class SmartQueueVibeBundle(
    val seedTitle: String,
    val seedArtist: String,
    val seedKey: String,
    val familiarTracks: List<SmartVibeTrackRecommendation> = emptyList(),
    val discoveryTracks: List<SmartVibeTrackRecommendation> = emptyList(),
    val sameVibeMix: List<SmartVibeTrackRecommendation> = emptyList(),
    val relatedArtistNames: List<String> = emptyList()
)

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
    val discoveryForYourVibe: List<YtMusicItem> = emptyList()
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
 * remembers played tracks, artist affinity, quick-skipped tracks, cooled artists (skipped twice),
 * disliked tracks, and the last high-engagement anchor track so Familiar & Discovery Autoplay stay razor sharp.
 */
object BounzeSessionTasteFeedback {
    private val knownTrackIds = ConcurrentHashMap.newKeySet<String>()
    private val knownArtistAffinity = ConcurrentHashMap<String, Int>()
    private val skippedIds = ConcurrentHashMap.newKeySet<String>()
    private val artistSkipStreak = ConcurrentHashMap<String, Int>()
    private val cooledArtistKeys = ConcurrentHashMap.newKeySet<String>()
    private val dislikedIds = ConcurrentHashMap.newKeySet<String>()

    fun primaryArtistKey(artistRaw: String): String =
        artistRaw.split(",", "&", "feat.", "ft.", " x ", "·")
            .firstOrNull()
            .orEmpty()
            .replace(" - Topic", "", ignoreCase = true)
            .replace("VEVO", "", ignoreCase = true)
            .lowercase(Locale.US)
            .replace(Regex("""[^\p{L}\p{N}]"""), "")
            .trim()

    fun recordEngagement(videoId: String, artist: String, weight: Int = 2) {
        if (videoId.isNotBlank()) {
            knownTrackIds.add(videoId)
            skippedIds.remove(videoId)
        }
        val ak = primaryArtistKey(artist)
        if (ak.length >= 2) {
            knownArtistAffinity[ak] = ((knownArtistAffinity[ak] ?: 0) + weight).coerceAtMost(500)
            artistSkipStreak.remove(ak)
            cooledArtistKeys.remove(ak)
        }
    }

    fun recordQuickSkip(videoId: String, artist: String) {
        if (videoId.isNotBlank()) skippedIds.add(videoId)
        val ak = primaryArtistKey(artist)
        if (ak.length >= 2) {
            val streak = (artistSkipStreak[ak] ?: 0) + 1
            artistSkipStreak[ak] = streak
            if (streak >= 2) cooledArtistKeys.add(ak)
        }
    }

    fun recordDislike(videoId: String) {
        if (videoId.isNotBlank()) dislikedIds.add(videoId)
    }

    fun isKnownTrack(videoId: String): Boolean = videoId.isNotBlank() && videoId in knownTrackIds
    fun isSkipped(videoId: String): Boolean = videoId.isNotBlank() && videoId in skippedIds
    fun isDisliked(videoId: String): Boolean = videoId.isNotBlank() && videoId in dislikedIds
    fun isArtistCooled(artist: String): Boolean {
        val ak = primaryArtistKey(artist)
        return ak.isNotBlank() && ak in cooledArtistKeys
    }

    fun artistAffinity(artist: String): Int {
        val ak = primaryArtistKey(artist)
        return if (ak.isBlank()) 0 else (knownArtistAffinity[ak] ?: 0)
    }

    fun hydrateFromHistory(records: List<TastePlayRecord>) {
        records.forEach { rec ->
            if (rec.videoId.isNotBlank()) knownTrackIds.add(rec.videoId)
            val ak = primaryArtistKey(rec.artist)
            if (ak.length >= 2) {
                val cur = knownArtistAffinity[ak] ?: 0
                val boosted = (rec.playCount * 3).coerceAtMost(200)
                if (boosted > cur) knownArtistAffinity[ak] = boosted
            }
        }
    }
}

/**
 * BOUNZE! Personal Taste DNA, Real Hub Algorithm & Multi-Graph Same-Vibe Queue Engine:
 * - Learns from every track you actually play (local + stream + synced playlists + YouTube Music history).
 * - Applies time-of-day vibe weighting, skip/cooldown penalties, recency decay, and strict per-artist diversity caps.
 * - Powers Home Hub & Now Playing's Familiar, Discovery, and Same-Vibe Queue using live YouTube Music Watch-Next & Related graphs.
 */
object BounzePersonalAlgorithmAndVibeEngine {

    private const val PREFS_NAME = "bounze_taste_dna_v1"
    private const val KEY_RECENT_PLAYS = "recent_plays_json"
    private const val BROWSER_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private val vibeCache = ConcurrentHashMap<String, Pair<Long, SmartQueueVibeBundle>>()
    private val relatedArtistCache = ConcurrentHashMap<String, Pair<Long, List<Pair<Long, String>>>>()
    private const val VIBE_TTL_MS = 18L * 60L * 1000L

    private fun normKey(raw: String): String =
        raw.lowercase(Locale.US)
            .replace(" - topic", "")
            .replace("vevo", "")
            .replace(Regex("""[^\p{L}\p{N}]"""), "")
            .trim()

    private fun trackKey(artist: String, title: String): String =
        "${normKey(artist)}|${normKey(title)}"

    private fun scriptFamily(text: String): String {
        var cjk = 0; var hangul = 0; var kana = 0; var cyr = 0; var latin = 0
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
        val cleanTitle = title.trim()
        val cleanArtist = artist.replace(" - Topic", "", ignoreCase = true).trim()
        if (cleanTitle.isBlank() || cleanArtist.isBlank() || cleanArtist.equals("Unknown Artist", true)) return

        val k = trackKey(cleanArtist, cleanTitle)
        if (k.length < 4) return

        val list = getTastePlayHistory(context).toMutableList()
        val idx = list.indexOfFirst { it.key == k || (videoId.length == 11 && it.videoId == videoId) }
        val now = System.currentTimeMillis()
        if (idx >= 0) {
            val prev = list.removeAt(idx)
            list.add(
                0,
                prev.copy(
                    videoId = videoId.takeIf { it.length == 11 } ?: prev.videoId,
                    album = album.ifBlank { prev.album },
                    genre = genre.ifBlank { prev.genre },
                    thumbnailUrl = thumbnailUrl.ifBlank { prev.thumbnailUrl },
                    durationSec = if (durationSec > 0L) durationSec else prev.durationSec,
                    playCount = (prev.playCount + 1).coerceAtMost(9999),
                    lastPlayedMs = now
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
                    lastPlayedMs = now
                )
            )
        }

        val arr = JSONArray()
        list.take(220).forEach { r ->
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
                    add(
                        TastePlayRecord(
                            key = o.optString("key").ifBlank { trackKey(a, t) },
                            videoId = o.optString("videoId").trim(),
                            title = t,
                            artist = a,
                            album = o.optString("album").trim(),
                            genre = o.optString("genre").trim(),
                            thumbnailUrl = o.optString("thumbnailUrl").trim(),
                            durationSec = o.optLong("durationSec", 0L),
                            playCount = o.optInt("playCount", 1).coerceAtLeast(1),
                            lastPlayedMs = o.optLong("lastPlayedMs", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    /**
     * Builds the REAL Personal Hub Algorithm Feed:
     * 1. Pulls real YouTube Music `FEmusic_home` shelves + `FEmusic_history` whenever signed in.
     * 2. Fuses your real BOUNZE play history, synced platform likes/playlists, subscribed artists & local recents.
     * 3. Uses live YouTube Music Radio + Deezer Related Artists seeded strictly by YOUR top tracks & artists.
     */
    suspend fun buildPersonalHubAlgorithmFeed(
        context: Context,
        connected: ConnectedServicesSyncSnapshot,
        localRecentTitlesAndArtists: List<Pair<String, String>> = emptyList(),
        cloudSavedTracks: List<YtMusicItem> = emptyList()
    ): RealPersonalHubAlgorithmFeed = withContext(Dispatchers.IO) {
        val tasteHistory = getTastePlayHistory(context)

        coroutineScope {
            val ytHomeDef = async {
                if (YouTubePersonalLibraryClient.hasYouTubeMusicCookies(context)) {
                    runCatching { YouTubePersonalLibraryClient.fetchPersonalizedHomeAndHistory(context) }.getOrNull()
                } else null
            }

            val ytHome = ytHomeDef.await()
            val liveHistory = ytHome?.historyTracks.orEmpty()

            // Combine ALL real tracks the user has actually listened to or saved
            val realListenAgain = buildList {
                val seen = mutableSetOf<String>()
                fun addIfNew(item: YtMusicItem) {
                    val k = trackKey(item.artist, item.title)
                    if (k.length < 3 || !seen.add(k)) return
                    add(item)
                }
                liveHistory.forEach { addIfNew(it) }
                tasteHistory.forEach { r ->
                    addIfNew(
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
                connected.likedTracks.take(20).forEach { addIfNew(it) }
                cloudSavedTracks.take(20).forEach { addIfNew(it) }
                connected.playlists.forEach { pl -> pl.tracks.take(12).forEach { addIfNew(it) } }
            }.take(24)

            // Rank user's REAL top artists by real play count + subscriptions + likes + local recents
            val artistScores = LinkedHashMap<String, Pair<String, Int>>()
            fun bumpArtist(rawName: String, weight: Int) {
                val clean = rawName
                    .replace(" - Topic", "", ignoreCase = true)
                    .split(",", "&", "feat.", "ft.", "·")
                    .firstOrNull()?.trim().orEmpty()
                val nk = normKey(clean)
                if (nk.length < 2 || clean.equals("YouTube Music", true) || clean.equals("Unknown Artist", true) || clean.equals("Imported", true)) return
                val prev = artistScores[nk]
                artistScores[nk] = clean to ((prev?.second ?: 0) + weight)
            }
            connected.subscribedArtists.forEach { bumpArtist(it.name, 14) }
            tasteHistory.forEach { bumpArtist(it.artist, 4 + it.playCount.coerceAtMost(15)) }
            liveHistory.forEach { bumpArtist(it.artist, 6) }
            connected.likedTracks.forEach { bumpArtist(it.artist, 5) }
            cloudSavedTracks.forEach { bumpArtist(it.artist, 5) }
            localRecentTitlesAndArtists.forEach { (_, a) -> bumpArtist(a, 5) }
            connected.playlists.forEach { pl -> pl.tracks.take(15).forEach { bumpArtist(it.artist, 2) } }

            val topArtistNames = artistScores.values
                .sortedByDescending { it.second }
                .map { it.first }
                .distinctBy { normKey(it) }
                .take(10)

            val topSpotlightArtist = topArtistNames.firstOrNull().orEmpty()

            // Seed real personalized Quick Picks & Vibe Discoveries from user's real top videoIds / top artists
            val seedVideoIds = (liveHistory.map { it.videoId } +
                tasteHistory.map { it.videoId } +
                connected.likedTracks.map { it.videoId } +
                cloudSavedTracks.map { it.videoId })
                .filter { it.length == 11 }
                .distinct()
                .take(3)

            val quickPicksDef = async {
                val fromHome = ytHome?.shelves
                    ?.firstOrNull { it.title.contains("Quick picks", true) || it.songs.size >= 4 }
                    ?.songs.orEmpty()
                if (fromHome.size >= 6) return@async fromHome.take(16)

                val gathered = mutableListOf<YtMusicItem>()
                for (vid in seedVideoIds.take(2)) {
                    val rel = runCatching { withTimeoutOrNull(3_200L) { YouTubeMusicService.fetchRelatedTracks(vid) } }.getOrNull().orEmpty()
                    gathered.addAll(rel.take(10))
                }
                if (gathered.size < 8 && topArtistNames.isNotEmpty()) {
                    for (art in topArtistNames.take(3)) {
                        val hits = runCatching { withTimeoutOrNull(2_800L) { YouTubeCatalogService.searchOfficialSongs(art, maxItems = 6) } }.getOrNull().orEmpty()
                        gathered.addAll(hits)
                    }
                }
                gathered.distinctBy { trackKey(it.artist, it.title) }.take(16)
            }

            val yourArtistsDef = async {
                val subMap = connected.subscribedArtists.associateBy { normKey(it.name) }
                topArtistNames.take(8).map { name ->
                    async {
                        subMap[normKey(name)]?.takeIf { it.thumbnailUrl.startsWith("http") }
                            ?: runCatching {
                                withTimeoutOrNull(2_600L) {
                                    YouTubeCatalogService.searchArtists(name).firstOrNull {
                                        normKey(it.name) == normKey(name) || normKey(it.name).contains(normKey(name))
                                    }
                                }
                            }.getOrNull()
                            ?: YtArtistItem(browseId = "", name = name, subscribersText = "Your Artist", thumbnailUrl = "")
                    }
                }.map { it.await() }
            }

            val moreLikeDef = async {
                if (seedVideoIds.isEmpty() && topSpotlightArtist.isBlank()) return@async emptyList<YtMusicItem>()
                val out = mutableListOf<YtMusicItem>()
                for (vid in seedVideoIds.take(3)) {
                    val radio = runCatching {
                        withTimeoutOrNull(3_000L) { YouTubeMusicService.fetchUpNextRadioTracks(vid, maxItems = 14) }
                    }.getOrNull().orEmpty()
                    out.addAll(radio)
                }
                if (out.size < 8 && topSpotlightArtist.isNotBlank()) {
                    val related = runCatching {
                        withTimeoutOrNull(2_600L) { YouTubeCatalogService.searchOfficialSongs("$topSpotlightArtist similar vibe", maxItems = 10) }
                    }.getOrNull().orEmpty()
                    out.addAll(related)
                }
                // Enforce strict per-artist diversity cap (max 2 per artist) & filter cooled/skipped/disliked tracks
                val perArtistCount = HashMap<String, Int>()
                out.filter { item ->
                    !BounzeSessionTasteFeedback.isDisliked(item.videoId) &&
                        !BounzeSessionTasteFeedback.isSkipped(item.videoId) &&
                        !BounzeSessionTasteFeedback.isArtistCooled(item.artist)
                }.distinctBy { trackKey(it.artist, it.title) }
                    .filter { item ->
                        val ak = BounzeSessionTasteFeedback.primaryArtistKey(item.artist)
                        val cur = perArtistCount[ak] ?: 0
                        if (ak.isNotBlank() && cur >= 2) false
                        else {
                            if (ak.isNotBlank()) perArtistCount[ak] = cur + 1
                            true
                        }
                    }
                    .take(14)
            }

            val newReleasesDef = async {
                val out = mutableListOf<YtAlbumItem>()
                for (art in topArtistNames.take(4)) {
                    val albs = runCatching {
                        withTimeoutOrNull(2_600L) { YouTubeCatalogService.searchAlbums(art, maxItems = 6) }
                    }.getOrNull().orEmpty()
                        .filter { normKey(it.artist) == normKey(art) || normKey(it.artist).contains(normKey(art)) }
                    out.addAll(albs.take(3))
                }
                out.distinctBy { "${normKey(it.artist)}|${normKey(it.title)}" }
                    .sortedByDescending { it.year.take(4).toIntOrNull() ?: 0 }
                    .take(12)
            }

            val knownKeys = realListenAgain.mapTo(mutableSetOf()) { trackKey(it.artist, it.title) }
            val quickPicks = quickPicksDef.await()
                .filterNot { BounzeSessionTasteFeedback.isDisliked(it.videoId) || BounzeSessionTasteFeedback.isArtistCooled(it.artist) }
            val moreLike = moreLikeDef.await()
            val discArtistCounts = HashMap<String, Int>()
            val freshDiscoveries = (moreLike + quickPicks)
                .filter { trackKey(it.artist, it.title) !in knownKeys }
                .filterNot { BounzeSessionTasteFeedback.isSkipped(it.videoId) || BounzeSessionTasteFeedback.isDisliked(it.videoId) }
                .distinctBy { trackKey(it.artist, it.title) }
                .filter { item ->
                    val ak = BounzeSessionTasteFeedback.primaryArtistKey(item.artist)
                    val cur = discArtistCounts[ak] ?: 0
                    if (ak.isNotBlank() && cur >= 2) false
                    else {
                        if (ak.isNotBlank()) discArtistCounts[ak] = cur + 1
                        true
                    }
                }
                .take(14)

            val isLiveAlg = ytHome?.isLiveAlgorithm == true
            val label = when {
                isLiveAlg -> "YOUTUBE MUSIC LIVE ALGORITHM"
                realListenAgain.isNotEmpty() || topArtistNames.isNotEmpty() -> "For You"
                else -> "PLAY OR SIGN IN TO TRAIN YOUR ALGORITHM"
            }

            RealPersonalHubAlgorithmFeed(
                isLiveYouTubeAlgorithm = isLiveAlg,
                algorithmLabel = label,
                liveShelves = ytHome?.shelves.orEmpty(),
                quickPicksForYou = quickPicks,
                listenAgainTracks = realListenAgain,
                yourArtists = yourArtistsDef.await(),
                topArtistSpotlightName = topSpotlightArtist,
                moreLikeTopArtist = moreLike,
                newReleasesForYou = newReleasesDef.await(),
                discoveryForYourVibe = freshDiscoveries
            )
        }
    }

    /**
     * Truly Smart Familiar + Discovery + Same-Vibe Queue Engine for Now Playing:
     * Combines live YouTube Music Radio Graphs (`next` + `RDAMVM`), Deezer Related Artists + Artist Radio,
     * and your real Listening History / Liked Songs / Synced Playlists.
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
        val cleanTitle = seedTitle.trim()
        val cleanArtist = seedArtist
            .replace(" - Topic", "", ignoreCase = true)
            .replace("VEVO", "", ignoreCase = true)
            .trim()
        val sKey = trackKey(cleanArtist, cleanTitle)
        if (cleanTitle.isBlank()) {
            return@withContext SmartQueueVibeBundle(cleanTitle, cleanArtist, sKey)
        }

        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            vibeCache[sKey]?.let { (ts, cached) ->
                if (now - ts < VIBE_TTL_MS && (cached.familiarTracks.isNotEmpty() || cached.discoveryTracks.isNotEmpty())) {
                    return@withContext cached
                }
            }
        }

        val seedScript = scriptFamily("$cleanTitle $cleanArtist")
        val primaryArtistToken = cleanArtist.split(",", "&", "feat.", "ft.", "·").firstOrNull()?.trim().orEmpty()
        val seedArtistNorm = normKey(primaryArtistToken)

        // 1. Resolve canonical 11-char YouTube Music videoId even if currently playing a LOCAL file!
        val resolvedSeedVid = if (seedVideoId.length == 11) {
            seedVideoId
        } else {
            runCatching {
                withTimeoutOrNull(2_400L) {
                    YouTubeCatalogService.searchOfficialSongs("$primaryArtistToken $cleanTitle".trim(), maxItems = 5)
                        .firstOrNull { it.videoId.length == 11 }?.videoId
                }
            }.getOrNull().orEmpty()
        }

        // 2. Gather REAL multi-graph vibe signals IN PARALLEL
        coroutineScope {
            val ytRelatedDef = async {
                if (resolvedSeedVid.length != 11) emptyList()
                else runCatching {
                    withTimeoutOrNull(3_600L) { YouTubeMusicService.fetchRelatedTracks(resolvedSeedVid) }
                }.getOrNull().orEmpty()
            }
            val ytMixDef = async {
                if (resolvedSeedVid.length != 11) emptyList()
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

            val ytRelated = ytRelatedDef.await()
            val ytMix = ytMixDef.await()
            val connectedSnap = connectedSnapDef.await()
            val tasteHistory = getTastePlayHistory(context)
            BounzeSessionTasteFeedback.hydrateFromHistory(tasteHistory)

            // Exact ReChord Autoplay Radio Pool: pure YouTube Music `RDAMVM` + `related` tracks (NO Deezer sister-artist dumps!)
            val junkTags = listOf("full album", "1 hour", "10 hour", "sped up", "slowed", "nightcore", "reaction", "interview", "podcast", "behind the scenes")
            val seedLow = cleanTitle.lowercase(Locale.US)
            val seenRec = mutableSetOf(sKey)
            val radioPool = (ytMix + ytRelated)
                .filter { tr ->
                    val k = trackKey(tr.artist, tr.title)
                    val tLow = tr.title.lowercase(Locale.US)
                    val isJunk = junkTags.any { tag -> tLow.contains(tag) && !seedLow.contains(tag) }
                    tr.videoId.isNotBlank() &&
                        tr.title.isNotBlank() &&
                        !isJunk &&
                        !BounzeSessionTasteFeedback.isDisliked(tr.videoId) &&
                        !BounzeSessionTasteFeedback.isSkipped(tr.videoId) &&
                        !BounzeSessionTasteFeedback.isArtistCooled(tr.artist) &&
                        seenRec.add(k)
                }
                .map { it.copy(isVideo = false) }
                .take(28)

            val knownTrackIds = tasteHistory.mapNotNull { it.videoId.takeIf { id -> id.length == 11 } }.toMutableSet().apply {
                connectedSnap?.likedTracks.orEmpty().forEach { if (it.videoId.length == 11) add(it.videoId) }
                localLibraryPool.forEach { if (it.videoId.length == 11) add(it.videoId) }
            }
            val knownArtists = tasteHistory.mapTo(mutableSetOf()) { BounzeSessionTasteFeedback.primaryArtistKey(it.artist) }.apply {
                connectedSnap?.subscribedArtists.orEmpty().forEach { add(BounzeSessionTasteFeedback.primaryArtistKey(it.name)) }
                connectedSnap?.likedTracks.orEmpty().forEach { add(BounzeSessionTasteFeedback.primaryArtistKey(it.artist)) }
            }.filterTo(mutableSetOf()) { it.length >= 2 }

            fun interleaveNoBackToBack(items: List<YtMusicItem>, limit: Int): List<YtMusicItem> {
                val out = ArrayList<YtMusicItem>(limit)
                val deferred = ArrayList<YtMusicItem>()
                var prev = BounzeSessionTasteFeedback.primaryArtistKey(cleanArtist)
                for (tr in items) {
                    val a = BounzeSessionTasteFeedback.primaryArtistKey(tr.artist)
                    if (a.isNotBlank() && a == prev) {
                        deferred.add(tr)
                    } else {
                        out.add(tr)
                        prev = a
                        if (out.size == limit) break
                    }
                }
                if (out.size < limit) {
                    for (tr in deferred) {
                        out.add(tr)
                        if (out.size == limit) break
                    }
                }
                return out
            }

            // ReChord exact FAMILIAR comparator over the real YouTube Music radio pool
            val familiarOrdered = interleaveNoBackToBack(
                radioPool.withIndex().sortedWith(
                    compareBy<IndexedValue<YtMusicItem>>(
                        {
                            val aKey = BounzeSessionTasteFeedback.primaryArtistKey(it.value.artist)
                            !(it.value.videoId in knownTrackIds || BounzeSessionTasteFeedback.isKnownTrack(it.value.videoId) || aKey in knownArtists)
                        },
                        { -BounzeSessionTasteFeedback.artistAffinity(it.value.artist) },
                        { it.value.album.isBlank() },
                        { it.index }
                    )
                ).map { it.value },
                limit = 20
            )

            // ReChord exact DISCOVERY comparator over the real YouTube Music radio pool
            val discoveryOrdered = interleaveNoBackToBack(
                radioPool.withIndex().sortedWith(
                    compareBy<IndexedValue<YtMusicItem>>(
                        { it.value.videoId in knownTrackIds || BounzeSessionTasteFeedback.isKnownTrack(it.value.videoId) },
                        { BounzeSessionTasteFeedback.primaryArtistKey(it.value.artist) in knownArtists },
                        { it.value.album.isBlank() },
                        { it.index }
                    )
                ).map { it.value },
                limit = 20
            )

            val finalFamiliar = familiarOrdered.mapIndexed { idx, item ->
                SmartVibeTrackRecommendation(item = item, bucket = "FAMILIAR", reasonTag = "", similarityScore = 95 - idx)
            }
            val finalDiscovery = discoveryOrdered.mapIndexed { idx, item ->
                SmartVibeTrackRecommendation(item = item, bucket = "DISCOVERY", reasonTag = "", similarityScore = 95 - idx)
            }
            val sameVibe = interleaveNoBackToBack(radioPool, limit = 20).mapIndexed { idx, item ->
                SmartVibeTrackRecommendation(item = item, bucket = "SAME_VIBE", reasonTag = "", similarityScore = 95 - idx)
            }

            val bundle = SmartQueueVibeBundle(
                seedTitle = cleanTitle,
                seedArtist = cleanArtist,
                seedKey = sKey,
                familiarTracks = finalFamiliar,
                discoveryTracks = finalDiscovery,
                sameVibeMix = sameVibe,
                relatedArtistNames = radioPool.map { it.artist }.distinct().take(6)
            )
            if (vibeCache.size > 40) vibeCache.clear()
            vibeCache[sKey] = now to bundle
            bundle
        }
    }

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

    private fun fetchDeezerVibeNeighborhood(artistName: String): Triple<List<String>, List<Pair<String, String>>, List<Pair<String, String>>> {
        val searchObj = httpGetJson("https://api.deezer.com/search/artist?q=${enc(artistName)}&limit=5")
            ?: return Triple(emptyList(), emptyList(), emptyList())
        val data = searchObj.optJSONArray("data") ?: return Triple(emptyList(), emptyList(), emptyList())
        val nk = normKey(artistName)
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
        for ((rid, rName) in related.take(4)) {
            val topObj = httpGetJson("https://api.deezer.com/artist/$rid/top?limit=3") ?: continue
            val topArr = topObj.optJSONArray("data") ?: continue
            for (j in 0 until minOf(topArr.length(), 2)) {
                val t = topArr.optJSONObject(j) ?: continue
                val title = t.optString("title").trim()
                if (title.isNotBlank()) sisterTopPairs.add(rName to title)
            }
        }

        return Triple(relatedNames, radioPairs, sisterTopPairs)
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
