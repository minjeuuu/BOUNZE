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
    val algorithmLabel: String = "PERSONAL TASTE DNA",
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
 * Session-level taste feedback tracker modeled on ReChord's SessionTasteFeedback:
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
 * - Never serves fake hardcoded "top hits 2026" as "Listen Again".
 * - Powers Now Playing's Familiar, Discovery, and Same-Vibe Queue with real YouTube Music Radio Graphs,
 *   Deezer Related-Artist acoustic/scene neighborhoods, and your real played/liked history.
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
                if (topSpotlightArtist.isBlank()) return@async emptyList<YtMusicItem>()
                val related = fetchDeezerRelatedArtists(topSpotlightArtist).take(4)
                val out = mutableListOf<YtMusicItem>()
                for ((_, relArtist) in related) {
                    val hits = runCatching {
                        withTimeoutOrNull(2_600L) { YouTubeCatalogService.searchOfficialSongs(relArtist, maxItems = 4) }
                    }.getOrNull().orEmpty()
                    out.addAll(hits.take(3))
                }
                out.distinctBy { trackKey(it.artist, it.title) }.take(12)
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
            val moreLike = moreLikeDef.await()
            val freshDiscoveries = (moreLike + quickPicks)
                .filter { trackKey(it.artist, it.title) !in knownKeys }
                .distinctBy { trackKey(it.artist, it.title) }
                .take(14)

            val isLiveAlg = ytHome?.isLiveAlgorithm == true
            val label = when {
                isLiveAlg -> "YOUTUBE MUSIC LIVE ALGORITHM"
                realListenAgain.isNotEmpty() || topArtistNames.isNotEmpty() -> "PERSONAL TASTE DNA (${topArtistNames.size} ARTISTS)"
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
            val deezerVibeDef = async {
                if (primaryArtistToken.isBlank()) Triple(emptyList<String>(), emptyList<Pair<String, String>>(), emptyList<Pair<String, String>>())
                else fetchDeezerVibeNeighborhood(primaryArtistToken)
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
            val (relatedArtistNames, dzRadioPairs, dzRelatedArtistTopPairs) = deezerVibeDef.await()
            val connectedSnap = connectedSnapDef.await()

            val tasteHistory = getTastePlayHistory(context)
            val relatedArtistNorms = relatedArtistNames.mapTo(mutableSetOf()) { normKey(it) }
            val radioGraphKeys = (ytRelated + ytMix).mapTo(mutableSetOf()) { trackKey(it.artist, it.title) }
            val radioGraphArtists = (ytRelated + ytMix).mapTo(mutableSetOf()) { normKey(it.artist.split(",", "&").firstOrNull().orEmpty()) }

            // Build user's REAL Familiar Universe (History + Liked + Synced Playlists + Local Library)
            val familiarSourceMap = LinkedHashMap<String, Pair<YtMusicItem, Pair<Int, String>>>()
            fun registerFamiliar(item: YtMusicItem, playCount: Int, originTag: String) {
                val k = trackKey(item.artist, item.title)
                if (k.length < 4 || k == sKey) return
                val prev = familiarSourceMap[k]
                if (prev == null || playCount > prev.second.first) {
                    familiarSourceMap[k] = item to (playCount to originTag)
                }
            }
            tasteHistory.forEach { r ->
                registerFamiliar(
                    YtMusicItem(
                        videoId = r.videoId.ifBlank { "search_fam_${r.key.hashCode()}" },
                        title = r.title,
                        artist = r.artist,
                        album = r.album,
                        durationSec = r.durationSec,
                        thumbnailUrl = r.thumbnailUrl,
                        isVideo = false
                    ),
                    playCount = r.playCount,
                    originTag = if (r.playCount >= 2) "PLAYED ${r.playCount}x" else "RECENTLY PLAYED"
                )
            }
            connectedSnap?.likedTracks.orEmpty().forEach { tr ->
                registerFamiliar(tr, playCount = 3, originTag = "LIKED MUSIC")
            }
            connectedSnap?.playlists.orEmpty().forEach { pl ->
                pl.tracks.forEach { tr ->
                    registerFamiliar(tr, playCount = 2, originTag = pl.title.take(18).uppercase(Locale.US))
                }
            }
            localLibraryPool.forEach { tr ->
                registerFamiliar(tr, playCount = 1, originTag = "YOUR LIBRARY")
            }

            // Score every Familiar candidate against the CURRENT song's real sonic vibe!
            val familiarRanked = mutableListOf<SmartVibeTrackRecommendation>()
            val familiarKeys = familiarSourceMap.keys.toSet()

            for ((k, entry) in familiarSourceMap) {
                val (item, meta) = entry
                val (plays, originTag) = meta
                val candArtistNorm = normKey(item.artist.split(",", "&", "feat.").firstOrNull().orEmpty())
                val sameArtist = seedArtistNorm.length >= 2 && candArtistNorm == seedArtistNorm
                val inRadioGraph = k in radioGraphKeys
                val sisterArtist = candArtistNorm in relatedArtistNorms || candArtistNorm in radioGraphArtists
                val sameScript = scriptFamily("${item.title} ${item.artist}") == seedScript

                var score = plays.coerceAtMost(12) * 3
                val vibeReason = when {
                    inRadioGraph -> { score += 55; "$originTag · EXACT VIBE" }
                    sameArtist -> { score += 46; "$originTag · SAME ARTIST" }
                    sisterArtist -> { score += 40; "$originTag · SIMILAR VIBE" }
                    sameScript -> { score += 16; "$originTag · SAME SCENE" }
                    else -> { score += 4; originTag }
                }
                // Keep familiar picks tightly matched to the vibe whenever we have enough vibe-aligned matches
                if (score >= 16) {
                    familiarRanked.add(
                        SmartVibeTrackRecommendation(
                            item = item.copy(isVideo = false),
                            bucket = "FAMILIAR",
                            reasonTag = vibeReason,
                            similarityScore = score
                        )
                    )
                }
            }

            // Also promote any YouTube Music Radio tracks by artists the user already loves into Familiar!
            val knownUserArtists = tasteHistory.mapTo(mutableSetOf()) { normKey(it.artist.split(",", "&").firstOrNull().orEmpty()) } +
                connectedSnap?.subscribedArtists.orEmpty().mapTo(mutableSetOf()) { normKey(it.name) } +
                connectedSnap?.likedTracks.orEmpty().mapTo(mutableSetOf()) { normKey(it.artist.split(",", "&").firstOrNull().orEmpty()) }

            for (rt in (ytRelated + ytMix)) {
                val k = trackKey(rt.artist, rt.title)
                if (k == sKey || k in familiarKeys) continue
                val aNorm = normKey(rt.artist.split(",", "&", "feat.").firstOrNull().orEmpty())
                if (aNorm.length >= 2 && aNorm in knownUserArtists) {
                    familiarRanked.add(
                        SmartVibeTrackRecommendation(
                            item = rt.copy(isVideo = false),
                            bucket = "FAMILIAR",
                            reasonTag = if (aNorm == seedArtistNorm) "SAME ARTIST · DEEP CUT" else "FAVORITE ARTIST · SAME VIBE",
                            similarityScore = 44
                        )
                    )
                }
            }

            val finalFamiliar = familiarRanked
                .distinctBy { trackKey(it.item.artist, it.item.title) }
                .sortedByDescending { it.similarityScore }
                .take(20)
            val usedFamiliarKeys = finalFamiliar.mapTo(mutableSetOf()) { trackKey(it.item.artist, it.item.title) }

            // Build REAL Discovery (Fresh Same-Vibe Songs & Sister Artists you haven't played!)
            val discoveryCandidates = mutableListOf<SmartVibeTrackRecommendation>()

            fun isCleanSong(item: YtMusicItem): Boolean {
                val low = item.title.lowercase(Locale.US)
                if (low.contains("full album") || low.contains("1 hour") || low.contains("reaction") || low.contains("interview") || low.contains("behind the scenes")) {
                    return false
                }
                return item.title.isNotBlank() && trackKey(item.artist, item.title) != sKey
            }

            // 1) Fresh gems directly from YouTube Music's live `next` Related & `RDAMVM` Radio Graph
            (ytRelated + ytMix).forEachIndexed { idx, tr ->
                val k = trackKey(tr.artist, tr.title)
                if (!isCleanSong(tr) || k in familiarKeys || k in usedFamiliarKeys) return@forEachIndexed
                val aNorm = normKey(tr.artist.split(",", "&", "feat.").firstOrNull().orEmpty())
                val isSister = aNorm in relatedArtistNorms
                val isSameArt = aNorm == seedArtistNorm
                val baseScore = (82 - idx * 2).coerceAtLeast(36) + (if (isSister) 18 else 0) + (if (isSameArt) -6 else 8)
                val reason = when {
                    isSister -> "SIMILAR TO ${primaryArtistToken.uppercase(Locale.US)}"
                    isSameArt -> "UNHEARD ${primaryArtistToken.uppercase(Locale.US)} TRACK"
                    else -> "SAME VIBE RADIO MATCH"
                }
                discoveryCandidates.add(
                    SmartVibeTrackRecommendation(
                        item = tr.copy(isVideo = false),
                        bucket = "DISCOVERY",
                        reasonTag = reason,
                        similarityScore = baseScore
                    )
                )
            }

            // 2) Resolve top Deezer Sister-Artist & Artist-Radio vibe matches to playable official tracks!
            val extraPairs = (dzRelatedArtistTopPairs + dzRadioPairs)
                .filter { (art, ttl) ->
                    val k = trackKey(art, ttl)
                    k != sKey && k !in familiarKeys && k !in usedFamiliarKeys
                }
                .distinctBy { (art, ttl) -> trackKey(art, ttl) }
                .take(8)

            val resolvedExtra = extraPairs.map { (art, ttl) ->
                async {
                    val hit = runCatching {
                        withTimeoutOrNull(2_200L) {
                            YouTubeCatalogService.searchOfficialSongs("$art $ttl", maxItems = 3).firstOrNull()
                        }
                    }.getOrNull()
                    if (hit != null && isCleanSong(hit)) {
                        SmartVibeTrackRecommendation(
                            item = hit.copy(isVideo = false),
                            bucket = "DISCOVERY",
                            reasonTag = "SISTER ARTIST · SAME VIBE",
                            similarityScore = 76
                        )
                    } else null
                }
            }.mapNotNull { it.await() }
            discoveryCandidates.addAll(resolvedExtra)

            // Cap max 2 songs per artist in Discovery so it stays super fresh and diverse!
            val artistCounter = mutableMapOf<String, Int>()
            val finalDiscovery = discoveryCandidates
                .distinctBy { trackKey(it.item.artist, it.item.title) }
                .sortedByDescending { it.similarityScore }
                .filter { rec ->
                    val ak = normKey(rec.item.artist.split(",", "&").firstOrNull().orEmpty())
                    val c = artistCounter[ak] ?: 0
                    if (c >= 2) false else {
                        artistCounter[ak] = c + 1
                        true
                    }
                }
                .take(22)

            // Build intelligent SAME VIBE Mix (alternating 1 Familiar comfort match + 2 Fresh Same-Vibe Discoveries!)
            val sameVibe = mutableListOf<SmartVibeTrackRecommendation>()
            var fi = 0; var di = 0
            while ((fi < finalFamiliar.size || di < finalDiscovery.size) && sameVibe.size < 24) {
                if (di < finalDiscovery.size) sameVibe.add(finalDiscovery[di++].copy(bucket = "SAME_VIBE"))
                if (fi < finalFamiliar.size) sameVibe.add(finalFamiliar[fi++].copy(bucket = "SAME_VIBE"))
                if (di < finalDiscovery.size) sameVibe.add(finalDiscovery[di++].copy(bucket = "SAME_VIBE"))
            }

            val bundle = SmartQueueVibeBundle(
                seedTitle = cleanTitle,
                seedArtist = cleanArtist,
                seedKey = sKey,
                familiarTracks = finalFamiliar,
                discoveryTracks = finalDiscovery,
                sameVibeMix = sameVibe.distinctBy { trackKey(it.item.artist, it.item.title) },
                relatedArtistNames = relatedArtistNames.take(10)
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
