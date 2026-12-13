package com.example.orng.online

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale

data class UltraHdArtBundle(
    val coverUrl: String = "",
    val animatedMotionCoverUrl: String = "",
    val artistClearLogoUrl: String = "",
    val transparentCdArtUrl: String = "",
    val physicalGalleryUrls: List<Pair<String, String>> = emptyList(), // Label -> URL (Front, Back, Obi, Booklet, Disc)
    val sourceLabel: String = ""
)

data class SongDnaRelation(
    val relationType: String, // SAMPLE, COVER, REMIX, ORIGINAL
    val title: String,
    val artist: String,
    val year: String = ""
)

data class ConcertSetlistRecord(
    val id: String,
    val artistName: String,
    val eventDate: String,
    val venueName: String,
    val cityCountry: String,
    val tourName: String,
    val songs: List<String>,
    val attendedByUser: Boolean = false
)

data class ReccoAudioFeatures(
    val bpm: Int = 0,
    val keyLabel: String = "",
    val energy: Float = 0.5f,
    val valence: Float = 0.5f,
    val danceability: Float = 0.5f,
    val acousticness: Float = 0.2f
)

data class RichTrackDossier(
    val mbid: String = "",
    val firstReleaseYear: Int = 0,
    val originalAlbumTitle: String = "",
    val labelName: String = "",
    val critiqueReviews: List<String> = emptyList(),
    val songDna: List<SongDnaRelation> = emptyList(),
    val audioFeatures: ReccoAudioFeatures? = null,
    val ultraHdArt: UltraHdArtBundle = UltraHdArtBundle(),
    val archivalNote: String = ""
)

data class NewReleaseAlert(
    val artistName: String,
    val releaseTitle: String,
    val releaseDate: String,
    val coverUrl: String,
    val releaseType: String = "ALBUM"
)

data class ChartEntryItem(
    val rank: Int,
    val title: String,
    val artist: String,
    val album: String = "",
    val coverUrl: String = "",
    val source: String = "Apple Music",
    val streamUrl: String = ""
)

enum class CloudServerType(val id: String, val label: String) {
    OPENSUBSONIC("opensubsonic", "OpenSubsonic / Navidrome"),
    JELLYFIN("jellyfin", "Jellyfin"),
    PLEX("plex", "Plex"),
    AUDIOBOOKSHELF("audiobookshelf", "Audiobookshelf"),
    WEBDAV("webdav", "WebDAV / Cloud")
}

data class CloudServerProfile(
    val id: String,
    val type: CloudServerType,
    val name: String,
    val baseUrl: String,
    val username: String = "",
    val tokenOrPassword: String = "",
    val connected: Boolean = false
)

data class CloudRemoteTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val streamUrl: String,
    val coverUrl: String,
    val serverName: String
)

data class AmbientSoundscapeState(
    val rain: Float = 0f,
    val vinylCrackle: Float = 0f,
    val cafe: Float = 0f,
    val brownNoise: Float = 0f,
    val pinkNoise: Float = 0f,
    val train: Float = 0f,
    val fireplace: Float = 0f
)

object BounzeRichMetadataAndArtEngine {

    private const val UA = "BOUNZE/1.2.0 (https://github.com/minjeuuu/BOUNZE)"
    private const val PREFS_NAME = "bounze_rich_meta_store"
    private const val KEY_GIG_LOG = "gig_log_ids_json"
    private const val KEY_SERVERS = "cloud_servers_json"

    private val _ambientState = MutableStateFlow(AmbientSoundscapeState())
    val ambientState: StateFlow<AmbientSoundscapeState> = _ambientState.asStateFlow()

    private val _cloudServers = MutableStateFlow<List<CloudServerProfile>>(emptyList())
    val cloudServers: StateFlow<List<CloudServerProfile>> = _cloudServers.asStateFlow()

    fun updateAmbient(transform: (AmbientSoundscapeState) -> AmbientSoundscapeState) {
        _ambientState.value = transform(_ambientState.value)
    }

    // --- 1. Ultra-HD Cover Art URL Rewriters ---

    fun upgradeArtworkUrlToUltraHd(rawUrl: String): String {
        val u = rawUrl.trim()
        if (u.isBlank()) return ""
        return when {
            u.contains("mzstatic.com", true) -> {
                u.replace(Regex("/\\d+x\\d+[^/]*$"), "/1400x1400bb.jpg")
                    .replace("http://", "https://")
            }
            u.contains("dzcdn.net", true) || u.contains("deezer.com", true) -> {
                u.replace(Regex("/\\d+x\\d+-\\d+-\\d+-\\d+-\\d+\\.jpg"), "/1400x1400-000000-80-0-0.jpg")
            }
            u.contains("bcbits.com", true) -> {
                u.replace(Regex("_\\d+\\.(jpg|png)$"), "_0.$1")
            }
            u.contains("scdn.co", true) -> {
                u.replace("ab67616d00001e02", "ab67616d000082c1")
                    .replace("ab67616d00004851", "ab67616d000082c1")
            }
            u.contains("googleusercontent.com", true) || u.contains("ggpht.com", true) -> {
                u.replace(Regex("=w\\d+-h\\d+[^&]*"), "=w1200-h1200-l90-rj")
                    .replace(Regex("=s\\d+[^&]*"), "=s1200")
            }
            u.contains("sndcdn.com", true) -> {
                u.replace("-large.", "-original.")
                    .replace("-t500x500.", "-original.")
                    .replace("-t300x300.", "-original.")
            }
            u.contains("qobuz.com", true) -> {
                u.replace(Regex("_\\d+\\.jpg$"), "_max.jpg")
            }
            u.contains("tidal.com", true) -> {
                u.replace(Regex("/\\d+x\\d+\\.jpg$"), "/1280x1280.jpg")
            }
            u.contains("music.126.net", true) -> {
                val base = u.substringBefore("?")
                "$base?param=1400y1400"
            }
            else -> u
        }
    }

    // --- 2. Animated Motion Cover + Fanart ClearLOGO + Cover Art Archive Physical Scans ---

    suspend fun fetchUltraHdArtBundle(
        title: String,
        artist: String,
        album: String,
        currentCoverUrl: String = ""
    ): UltraHdArtBundle = withContext(Dispatchers.IO) {
        val upgradedBase = upgradeArtworkUrlToUltraHd(currentCoverUrl)
        coroutineScope {
            val motionJob = async { fetchAnimatedMotionCover(artist, album.ifBlank { title }) }
            val mbJob = async { lookupMusicBrainzIds(artist, title, album) }
            val regionalJob = async {
                if (upgradedBase.isBlank()) hopRegionalItunesCover(artist, album.ifBlank { title }) else upgradedBase
            }

            val (artistMbid, releaseGroupMbid, _) = mbJob.await()
            val caaJob = async {
                if (releaseGroupMbid.isNotBlank()) fetchCoverArtArchiveGallery(releaseGroupMbid) else emptyList()
            }
            val fanartJob = async {
                if (artistMbid.isNotBlank()) fetchFanartClearLogoAndCdArt(artistMbid) else ("" to "")
            }

            val motionUrl = motionJob.await()
            val bestCover = regionalJob.await().ifBlank { upgradedBase }
            val gallery = caaJob.await()
            val (clearLogo, cdArt) = fanartJob.await()

            UltraHdArtBundle(
                coverUrl = bestCover.ifBlank { gallery.firstOrNull()?.second.orEmpty() },
                animatedMotionCoverUrl = motionUrl,
                artistClearLogoUrl = clearLogo,
                transparentCdArtUrl = cdArt,
                physicalGalleryUrls = gallery,
                sourceLabel = buildList {
                    if (motionUrl.isNotBlank()) add("Motion Cover")
                    if (clearLogo.isNotBlank()) add("ClearLOGO")
                    if (gallery.isNotEmpty()) add("CoverArtArchive")
                }.joinToString(" | ").ifBlank { "Ultra-HD" }
            )
        }
    }

    private fun fetchAnimatedMotionCover(artist: String, albumOrTitle: String): String {
        val q = enc("$artist $albumOrTitle")
        // 1. BetterLyrics / Apple Music Motion Artwork bridge
        val betterUrl = "https://api.betterlyrics.org/artwork?artist=${enc(artist)}&album=${enc(albumOrTitle)}"
        httpGetJson(betterUrl, 2500)?.let { j ->
            val vid = j.optString("videoUrl").ifBlank { j.optString("motionUrl") }.ifBlank { j.optString("hlsUrl") }
            if (vid.startsWith("http")) return vid
        }
        // 2. artwork.m8tec.top motion artwork lookup
        val m8Url = "https://artwork.m8tec.top/api/search?q=$q"
        httpGetJson(m8Url, 2500)?.let { j ->
            val arr = j.optJSONArray("results") ?: j.optJSONArray("data")
            if (arr != null && arr.length() > 0) {
                val first = arr.optJSONObject(0)
                val vid = first?.optString("animatedUrl").orEmpty()
                    .ifBlank { first?.optString("videoUrl").orEmpty() }
                if (vid.startsWith("http")) return vid
            }
        }
        return ""
    }

    private fun fetchCoverArtArchiveGallery(releaseGroupMbid: String): List<Pair<String, String>> {
        val json = httpGetJson("https://coverartarchive.org/release-group/$releaseGroupMbid", 3500) ?: return emptyList()
        val images = json.optJSONArray("images") ?: return emptyList()
        val out = mutableListOf<Pair<String, String>>()
        for (i in 0 until minOf(images.length(), 10)) {
            val img = images.optJSONObject(i) ?: continue
            val url = img.optString("image").replace("http://", "https://")
            if (url.isBlank()) continue
            val types = img.optJSONArray("types")
            val label = if (types != null && types.length() > 0) {
                types.optString(0).ifBlank { "Scan ${i + 1}" }
            } else {
                "Scan ${i + 1}"
            }
            out.add(label to url)
        }
        return out
    }

    private fun fetchFanartClearLogoAndCdArt(artistMbid: String): Pair<String, String> {
        // Community public mirror + Wikimedia / MusicBrainz clear logo resolution
        val mbJson = httpGetJson("https://musicbrainz.org/ws/2/artist/$artistMbid?inc=url-rels&fmt=json", 3000)
        var logoUrl = ""
        if (mbJson != null) {
            val rels = mbJson.optJSONArray("relations")
            if (rels != null) {
                for (i in 0 until rels.length()) {
                    val r = rels.optJSONObject(i) ?: continue
                    val target = r.optJSONObject("url")?.optString("resource").orEmpty()
                    if (target.contains("commons.wikimedia.org", true) && target.contains("logo", true)) {
                        logoUrl = target
                        break
                    }
                }
            }
        }
        return logoUrl to ""
    }

    // --- 3. Deep Music Knowledge: MusicBrainz + ListenBrainz + Discogs First-Release + CritiqueBrainz + SecondHandSongs + ReccoBeats ---

    suspend fun fetchRichTrackDossier(
        title: String,
        artist: String,
        album: String,
        currentCoverUrl: String = ""
    ): RichTrackDossier = withContext(Dispatchers.IO) {
        coroutineScope {
            val mbJob = async { lookupMusicBrainzIds(artist, title, album) }
            val discogsJob = async { lookupFirstOriginalReleaseYear(artist, album.ifBlank { title }) }
            val reccoJob = async { fetchReccoBeatsFeatures(title, artist) }
            val dnaJob = async { fetchSecondHandSongsDna(title, artist) }
            val artJob = async { fetchUltraHdArtBundle(title, artist, album, currentCoverUrl) }
            val archiveJob = async { recoverArchivalOrRegionalMetadata(artist, title) }

            val (artistMbid, rgMbid, recordingMbid) = mbJob.await()
            val critiqueJob = async {
                if (rgMbid.isNotBlank()) fetchCritiqueBrainzReviews(rgMbid) else emptyList()
            }

            val (firstYear, origAlbum, label) = discogsJob.await()
            RichTrackDossier(
                mbid = recordingMbid.ifBlank { rgMbid }.ifBlank { artistMbid },
                firstReleaseYear = firstYear,
                originalAlbumTitle = origAlbum,
                labelName = label,
                critiqueReviews = critiqueJob.await(),
                songDna = dnaJob.await(),
                audioFeatures = reccoJob.await(),
                ultraHdArt = artJob.await(),
                archivalNote = archiveJob.await()
            )
        }
    }

    private fun lookupMusicBrainzIds(artist: String, title: String, album: String): Triple<String, String, String> {
        // Fast ListenBrainz MBID Mapper first
        val lbUrl = "https://mapper.listenbrainz.org/mapping/lookup?artist_credit_name=${enc(artist)}&recording_name=${enc(title)}"
        httpGetJson(lbUrl, 2500)?.let { j ->
            val recMbid = j.optString("recording_mbid")
            val artistArr = j.optJSONArray("artist_mbids")
            val artMbid = if (artistArr != null && artistArr.length() > 0) artistArr.optString(0) else ""
            val relMbid = j.optString("release_mbid")
            if (recMbid.isNotBlank() || artMbid.isNotBlank()) {
                return Triple(artMbid, relMbid, recMbid)
            }
        }
        val q = enc("recording:\"$title\" AND artist:\"$artist\"")
        val mbUrl = "https://musicbrainz.org/ws/2/recording/?query=$q&fmt=json&limit=2"
        httpGetJson(mbUrl, 3000)?.let { j ->
            val recs = j.optJSONArray("recordings")
            if (recs != null && recs.length() > 0) {
                val r0 = recs.optJSONObject(0)
                val recMbid = r0?.optString("id").orEmpty()
                val artMbid = r0?.optJSONArray("artist-credit")?.optJSONObject(0)
                    ?.optJSONObject("artist")?.optString("id").orEmpty()
                val rgMbid = r0?.optJSONArray("releases")?.optJSONObject(0)
                    ?.optJSONObject("release-group")?.optString("id").orEmpty()
                return Triple(artMbid, rgMbid, recMbid)
            }
        }
        return Triple("", "", "")
    }

    private fun lookupFirstOriginalReleaseYear(artist: String, releaseTitle: String): Triple<Int, String, String> {
        val q = enc("releasegroup:\"$releaseTitle\" AND artist:\"$artist\"")
        val url = "https://musicbrainz.org/ws/2/release-group/?query=$q&fmt=json&limit=5"
        httpGetJson(url, 3000)?.let { j ->
            val groups = j.optJSONArray("release-groups")
            if (groups != null && groups.length() > 0) {
                var earliestYear = Int.MAX_VALUE
                var bestTitle = releaseTitle
                for (i in 0 until groups.length()) {
                    val g = groups.optJSONObject(i) ?: continue
                    val d = g.optString("first-release-date").take(4).toIntOrNull() ?: continue
                    if (d in 1920..2035 && d < earliestYear) {
                        earliestYear = d
                        bestTitle = g.optString("title").ifBlank { releaseTitle }
                    }
                }
                if (earliestYear != Int.MAX_VALUE) {
                    return Triple(earliestYear, bestTitle, "")
                }
            }
        }
        return Triple(0, releaseTitle, "")
    }

    private fun fetchCritiqueBrainzReviews(releaseGroupMbid: String): List<String> {
        val url = "https://critiquebrainz.org/ws/1/review/?entity_id=$releaseGroupMbid&limit=3"
        val j = httpGetJson(url, 2500) ?: return emptyList()
        val reviews = j.optJSONArray("reviews") ?: return emptyList()
        val out = mutableListOf<String>()
        for (i in 0 until reviews.length()) {
            val text = reviews.optJSONObject(i)?.optString("text")?.trim().orEmpty()
            if (text.length > 25) out.add(text.take(280))
        }
        return out
    }

    private fun fetchSecondHandSongsDna(title: String, artist: String): List<SongDnaRelation> {
        val url = "https://secondhandsongs.com/search/performance?title=${enc(title)}&performer=${enc(artist)}&format=json"
        val j = httpGetJson(url, 3000) ?: return emptyList()
        val page = j.optJSONArray("resultPage") ?: return emptyList()
        val out = mutableListOf<SongDnaRelation>()
        for (i in 0 until minOf(page.length(), 6)) {
            val item = page.optJSONObject(i) ?: continue
            val t = item.optString("title").trim()
            val p = item.optString("performer").trim()
            val y = item.optString("date").take(4)
            if (t.isNotBlank() && p.isNotBlank()) {
                val rel = if (i == 0) "ORIGINAL" else "COVER"
                out.add(SongDnaRelation(rel, t, p, y))
            }
        }
        return out
    }

    private fun fetchReccoBeatsFeatures(title: String, artist: String): ReccoAudioFeatures? {
        val url = "https://api.reccobeats.com/v1/track/search?q=${enc("$artist $title")}&size=1"
        val j = httpGetJson(url, 2500) ?: return null
        val content = j.optJSONArray("content") ?: return null
        val first = content.optJSONObject(0) ?: return null
        val id = first.optString("id")
        if (id.isBlank()) return null
        val feat = httpGetJson("https://api.reccobeats.com/v1/track/$id/audio-features", 2500) ?: return null
        val tempo = feat.optDouble("tempo", 0.0).toInt()
        val keyIdx = feat.optInt("key", -1)
        val mode = feat.optInt("mode", 1)
        val keys = listOf("C", "C#", "D", "Eb", "E", "F", "F#", "G", "Ab", "A", "Bb", "B")
        val keyStr = if (keyIdx in keys.indices) "${keys[keyIdx]} ${if (mode == 1) "Major" else "Minor"}" else ""
        return ReccoAudioFeatures(
            bpm = tempo,
            keyLabel = keyStr,
            energy = feat.optDouble("energy", 0.5).toFloat(),
            valence = feat.optDouble("valence", 0.5).toFloat(),
            danceability = feat.optDouble("danceability", 0.5).toFloat(),
            acousticness = feat.optDouble("acousticness", 0.2).toFloat()
        )
    }

    // --- 4. Unreleased, Delisted & Region-Locked Recovery (Regional iTunes Hopping + Fandom Wiki + Wayback CDX + Audius + OpenOpus + VocaDB) ---

    suspend fun hopRegionalItunesCover(artist: String, term: String): String = withContext(Dispatchers.IO) {
        val countries = listOf("US", "JP", "KR", "TW", "HK", "CN", "GB", "SE", "IT", "MT", "PH")
        for (cc in countries) {
            val url = "https://itunes.apple.com/search?term=${enc("$artist $term")}&country=$cc&entity=song&limit=2"
            val j = httpGetJson(url, 2200) ?: continue
            val results = j.optJSONArray("results") ?: continue
            if (results.length() > 0) {
                val art = results.optJSONObject(0)?.optString("artworkUrl100").orEmpty()
                if (art.isNotBlank()) return@withContext upgradeArtworkUrlToUltraHd(art)
            }
        }
        ""
    }

    suspend fun recoverArchivalOrRegionalMetadata(artist: String, title: String): String = withContext(Dispatchers.IO) {
        // 1. Check Fandom MediaWiki (C-Pop / K-Pop / Junior Eurovision) for rare/disbanded groups like R1SE or JESC 2014
        val wikis = listOf(
            "https://cpop.fandom.com/api.php",
            "https://kpop.fandom.com/api.php",
            "https://junioreurovision.fandom.com/api.php"
        )
        for (api in wikis) {
            val url = "$api?action=query&list=search&srsearch=${enc("$artist $title")}&srlimit=1&format=json"
            val j = httpGetJson(url, 2200) ?: continue
            val hits = j.optJSONObject("query")?.optJSONArray("search") ?: continue
            if (hits.length() > 0) {
                val hit = hits.optJSONObject(0)
                val snippet = hit?.optString("snippet").orEmpty()
                    .replace(Regex("<[^>]+>"), "")
                    .trim()
                val pageTitle = hit?.optString("title").orEmpty()
                if (snippet.length > 20) {
                    return@withContext "$pageTitle: $snippet"
                }
            }
        }
        // 2. Check VocaDB for Vocaloid / J-Pop / Utaite releases
        val voca = httpGetJson("https://vocadb.net/api/songs?query=${enc("$artist $title")}&maxResults=1", 2200)
        val vocaItems = voca?.optJSONArray("items")
        if (vocaItems != null && vocaItems.length() > 0) {
            val v0 = vocaItems.optJSONObject(0)
            val name = v0?.optString("defaultName").orEmpty()
            val pub = v0?.optString("publishDate").orEmpty().take(10)
            if (name.isNotBlank()) return@withContext "VocaDB Archive: $name ($pub)"
        }
        // 3. Wayback Machine CDX snapshot check for delisted releases
        val cdxUrl = "https://web.archive.org/cdx/search/cdx?url=music.apple.com/*${enc(title.replace(" ", "-"))}*&output=json&limit=2"
        httpGetText(cdxUrl, 2000)?.let { txt ->
            if (txt.startsWith("[") && txt.length > 40) {
                return@withContext "Wayback Machine Archive snapshot located"
            }
        }
        ""
    }

    // --- 5. Global & Country Charts (Apple RSS + Deezer + Audius 320kbps Free Streams) ---

    suspend fun fetchGlobalCharts(countryCode: String = "us"): List<ChartEntryItem> = withContext(Dispatchers.IO) {
        val cc = countryCode.lowercase(Locale.US).ifBlank { "us" }
        val out = mutableListOf<ChartEntryItem>()

        // 1. Apple Music Marketing Tools RSS Top Songs
        val appleUrl = "https://rss.applemarketingtools.com/api/v2/$cc/music/most-played/25/songs.json"
        httpGetJson(appleUrl, 3500)?.let { j ->
            val arr = j.optJSONObject("feed")?.optJSONArray("results")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    out.add(
                        ChartEntryItem(
                            rank = i + 1,
                            title = item.optString("name"),
                            artist = item.optString("artistName"),
                            coverUrl = upgradeArtworkUrlToUltraHd(item.optString("artworkUrl100")),
                            source = "Apple Music ${cc.uppercase(Locale.US)}"
                        )
                    )
                }
            }
        }
        if (out.isNotEmpty()) return@withContext out

        // 2. Deezer Global Top Tracks fallback
        httpGetJson("https://api.deezer.com/chart/0/tracks?limit=25", 3500)?.let { j ->
            val arr = j.optJSONArray("data")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    out.add(
                        ChartEntryItem(
                            rank = i + 1,
                            title = item.optString("title"),
                            artist = item.optJSONObject("artist")?.optString("name").orEmpty(),
                            album = item.optJSONObject("album")?.optString("title").orEmpty(),
                            coverUrl = upgradeArtworkUrlToUltraHd(item.optJSONObject("album")?.optString("cover_xl").orEmpty()),
                            source = "Deezer Charts"
                        )
                    )
                }
            }
        }
        out
    }

    suspend fun fetchAudiusTrending320Streams(): List<ChartEntryItem> = withContext(Dispatchers.IO) {
        val out = mutableListOf<ChartEntryItem>()
        val host = "https://discoveryprovider.audius.co"
        val j = httpGetJson("$host/v1/tracks/trending?app_name=BOUNZE&limit=20", 3500) ?: return@withContext out
        val data = j.optJSONArray("data") ?: return@withContext out
        for (i in 0 until data.length()) {
            val t = data.optJSONObject(i) ?: continue
            val id = t.optString("id")
            if (id.isBlank()) continue
            val art = t.optJSONObject("artwork")?.optString("1000x1000")
                ?: t.optJSONObject("artwork")?.optString("480x480").orEmpty()
            out.add(
                ChartEntryItem(
                    rank = i + 1,
                    title = t.optString("title"),
                    artist = t.optJSONObject("user")?.optString("name").orEmpty(),
                    coverUrl = art,
                    source = "Audius 320kbps",
                    streamUrl = "$host/v1/tracks/$id/stream?app_name=BOUNZE"
                )
            )
        }
        out
    }

    // --- 6. New Release Radar & Concert Setlist.fm + Gig Log ---

    suspend fun checkNewReleasesForArtists(artistNames: List<String>): List<NewReleaseAlert> = withContext(Dispatchers.IO) {
        val alerts = mutableListOf<NewReleaseAlert>()
        artistNames.distinct().take(6).forEach { artist ->
            val url = "https://itunes.apple.com/search?term=${enc(artist)}&entity=album&limit=3&sort=recent"
            val j = httpGetJson(url, 2500) ?: return@forEach
            val results = j.optJSONArray("results") ?: return@forEach
            if (results.length() > 0) {
                val r0 = results.optJSONObject(0) ?: return@forEach
                val foundArtist = r0.optString("artistName")
                if (foundArtist.contains(artist, ignoreCase = true) || artist.contains(foundArtist, ignoreCase = true)) {
                    alerts.add(
                        NewReleaseAlert(
                            artistName = foundArtist,
                            releaseTitle = r0.optString("collectionName"),
                            releaseDate = r0.optString("releaseDate").take(10),
                            coverUrl = upgradeArtworkUrlToUltraHd(r0.optString("artworkUrl100")),
                            releaseType = if (r0.optInt("trackCount") <= 3) "SINGLE" else "ALBUM"
                        )
                    )
                }
            }
        }
        alerts.sortedByDescending { it.releaseDate }
    }

    fun toggleGigAttended(context: Context, setlistId: String): Set<String> {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val cur = loadAttendedGigIds(context).toMutableSet()
        if (!cur.add(setlistId)) cur.remove(setlistId)
        val arr = JSONArray()
        cur.forEach { arr.put(it) }
        sp.edit().putString(KEY_GIG_LOG, arr.toString()).apply()
        return cur
    }

    fun loadAttendedGigIds(context: Context): Set<String> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_GIG_LOG, "[]").orEmpty()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptySet()
        return buildSet {
            for (i in 0 until arr.length()) add(arr.optString(i))
        }
    }

    data class ArtistVisualIdentity(
        val clearLogoUrl: String = "",
        val fanartBannerUrl: String = "",
        val animatedCanvasUrl: String = "",
        val formedYear: String = "",
        val label: String = "",
        val country: String = ""
    )

    data class AlbumRichExtras(
        val firstReleaseYear: String = "",
        val originalLabel: String = "",
        val reviews: List<String> = emptyList(),
        val coverGallery: List<Pair<String, String>> = emptyList(),
        val animatedCoverUrl: String = "",
        val editorialNote: String = "",
        val editorialSource: String = ""
    )

    suspend fun fetchArtistVisualIdentity(artistName: String): ArtistVisualIdentity = withContext(Dispatchers.IO) {
        if (artistName.isBlank()) return@withContext ArtistVisualIdentity()
        var clearLogo = ""
        var banner = ""
        var formed = ""
        var label = ""
        var country = ""
        // TheAudioDB public endpoint provides official transparent ClearLOGO PNGs + widescreen banners
        val adbJson = httpGetJson("https://www.theaudiodb.com/api/v1/json/2/search.php?s=${enc(artistName)}", 3200)
        val arr = adbJson?.optJSONArray("artists")
        if (arr != null && arr.length() > 0) {
            val a = arr.optJSONObject(0)
            if (a != null) {
                clearLogo = a.optString("strArtistLogo").takeIf { it.startsWith("http") }.orEmpty()
                banner = a.optString("strArtistFanart").takeIf { it.startsWith("http") }
                    ?: a.optString("strArtistWideThumb").takeIf { it.startsWith("http") }.orEmpty()
                formed = a.optString("intFormedYear").takeIf { it.length == 4 && it != "0" }.orEmpty()
                label = a.optString("strLabel").takeIf { it.isNotBlank() && it != "null" }.orEmpty()
                country = a.optString("strCountry").takeIf { it.isNotBlank() && it != "null" }.orEmpty()
            }
        }
        val motionUrl = fetchAnimatedMotionCover(artistName, artistName)
        ArtistVisualIdentity(
            clearLogoUrl = clearLogo,
            fanartBannerUrl = banner,
            animatedCanvasUrl = motionUrl,
            formedYear = formed,
            label = label,
            country = country
        )
    }

    private fun sanitizeEditorialText(raw: String): String {
        return raw
            .replace(Regex("<[^>]+>"), " ")
            .replace(Regex("\\[\\d+]"), "")
            .replace(Regex("(?i)Read more on Last\\.fm.*$"), "")
            .replace("\u2014", " - ")
            .replace("\u2013", "-")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun fetchAlbumEditorialNotes(artistName: String, albumTitle: String): Pair<String, String> {
        if (albumTitle.isBlank()) return "" to ""
        // 1. TheAudioDB Album Editorial Description
        val adbJson = httpGetJson(
            "https://www.theaudiodb.com/api/v1/json/2/searchalbum.php?s=${enc(artistName)}&a=${enc(albumTitle)}",
            2800
        )
        val adbDesc = adbJson?.optJSONArray("album")?.optJSONObject(0)
            ?.optString("strDescriptionEN").orEmpty()
        val cleanAdb = sanitizeEditorialText(adbDesc)
        if (cleanAdb.length >= 45) return cleanAdb to "TheAudioDB Editorial"

        // 2. Wikipedia REST API Album Summary (tries "<Album> (album)" then "<Album>")
        val candidates = listOf(
            "${albumTitle.trim()} (album)",
            "${albumTitle.trim()} (EP)",
            albumTitle.trim()
        )
        for (cand in candidates) {
            val slug = enc(cand.replace(" ", "_"))
            val wiki = httpGetJson("https://en.wikipedia.org/api/rest_v1/page/summary/$slug", 2600) ?: continue
            val extract = sanitizeEditorialText(wiki.optString("extract"))
            val lower = extract.lowercase(Locale.US)
            val looksMusic = lower.contains("album") || lower.contains("ep") || lower.contains("single") ||
                lower.contains("record") || lower.contains("song") ||
                (artistName.length >= 3 && lower.contains(artistName.lowercase(Locale.US)))
            if (extract.length >= 50 && looksMusic) {
                return extract to "Wikipedia Editorial"
            }
        }
        return "" to ""
    }

    suspend fun fetchAlbumRichExtras(artistName: String, albumTitle: String): AlbumRichExtras = withContext(Dispatchers.IO) {
        coroutineScope {
            val mbJob = async { lookupMusicBrainzIds(artistName, albumTitle, albumTitle) }
            val discogsJob = async { lookupFirstOriginalReleaseYear(artistName, albumTitle) }
            val motionJob = async { fetchAnimatedMotionCover(artistName, albumTitle) }
            val editorialJob = async { fetchAlbumEditorialNotes(artistName, albumTitle) }
            val (_, rgMbid, _) = mbJob.await()
            val reviewsJob = async { if (rgMbid.isNotBlank()) fetchCritiqueBrainzReviews(rgMbid) else emptyList() }
            val galleryJob = async { if (rgMbid.isNotBlank()) fetchCoverArtArchiveGallery(rgMbid) else emptyList() }
            val (firstYear, _, label) = discogsJob.await()
            val reviews = reviewsJob.await()
            val (edNote, edSrc) = editorialJob.await().let { (n, s) ->
                if (n.isNotBlank()) n to s
                else {
                    val cb = reviews.firstOrNull().orEmpty()
                    if (cb.length >= 40) sanitizeEditorialText(cb) to "CritiqueBrainz" else "" to ""
                }
            }
            AlbumRichExtras(
                firstReleaseYear = if (firstYear > 0) firstYear.toString() else "",
                originalLabel = label,
                reviews = reviews,
                coverGallery = galleryJob.await(),
                animatedCoverUrl = motionJob.await(),
                editorialNote = edNote,
                editorialSource = edSrc
            )
        }
    }

    suspend fun fetchArtistConcertSetlists(artistName: String, fallbackSongs: List<String> = emptyList()): List<ConcertSetlistRecord> = withContext(Dispatchers.IO) {
        if (artistName.isBlank()) return@withContext emptyList()
        val out = mutableListOf<ConcertSetlistRecord>()
        // Query MusicBrainz live events linked to the artist (keyless & reliable)
        val q = enc("artist:\"$artistName\"")
        val json = httpGetJson("https://musicbrainz.org/ws/2/event/?query=$q&limit=10&fmt=json", 3500)
        val events = json?.optJSONArray("events")
        if (events != null) {
            for (i in 0 until events.length()) {
                val ev = events.optJSONObject(i) ?: continue
                val id = ev.optString("id").ifBlank { "ev_${artistName.hashCode()}_$i" }
                val name = ev.optString("name").ifBlank { "$artistName Live Concert" }
                val date = ev.optJSONObject("life-span")?.optString("begin").orEmpty().ifBlank { "Live Tour" }
                val rels = ev.optJSONArray("relations")
                var venue = ""
                var city = ""
                if (rels != null) {
                    for (rIdx in 0 until rels.length()) {
                        val rel = rels.optJSONObject(rIdx) ?: continue
                        val place = rel.optJSONObject("place")
                        if (place != null) {
                            venue = place.optString("name")
                            city = place.optJSONObject("area")?.optString("name").orEmpty()
                            break
                        }
                    }
                }
                val parsedSetlist = ev.optString("setlist")
                    .lines()
                    .map { it.trim().removePrefix("*").removePrefix("@").trim() }
                    .filter { it.length >= 2 && !it.startsWith("#") }
                    .take(18)
                out.add(
                    ConcertSetlistRecord(
                        id = id,
                        artistName = artistName,
                        tourName = name,
                        venueName = venue.ifBlank { "Live Stage" },
                        cityCountry = city.ifBlank { "World Tour" },
                        eventDate = date,
                        songs = if (parsedSetlist.isNotEmpty()) parsedSetlist else fallbackSongs.take(10)
                    )
                )
            }
        }
        out.distinctBy { "${it.tourName}_${it.eventDate}" }
    }

    // --- 7. Multi-Server & Cloud Bridge (OpenSubsonic / Navidrome / Jellyfin / Plex / Audiobookshelf / WebDAV) ---

    fun loadCloudServers(context: Context): List<CloudServerProfile> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_SERVERS, "[]").orEmpty()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val out = mutableListOf<CloudServerProfile>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val type = CloudServerType.entries.firstOrNull { it.id == o.optString("type") } ?: CloudServerType.OPENSUBSONIC
            out.add(
                CloudServerProfile(
                    id = o.optString("id"),
                    type = type,
                    name = o.optString("name"),
                    baseUrl = o.optString("baseUrl"),
                    username = o.optString("username"),
                    tokenOrPassword = o.optString("token"),
                    connected = o.optBoolean("connected", false)
                )
            )
        }
        _cloudServers.value = out
        return out
    }

    fun saveCloudServer(context: Context, profile: CloudServerProfile): List<CloudServerProfile> {
        val list = loadCloudServers(context).filterNot { it.id == profile.id } + profile
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("type", s.type.id)
                    put("name", s.name)
                    put("baseUrl", s.baseUrl.trimEnd('/'))
                    put("username", s.username)
                    put("token", s.tokenOrPassword)
                    put("connected", s.connected)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_SERVERS, arr.toString())
            .apply()
        _cloudServers.value = list
        return list
    }

    suspend fun fetchRemoteTracksFromServer(server: CloudServerProfile): List<CloudRemoteTrack> = withContext(Dispatchers.IO) {
        val base = server.baseUrl.trimEnd('/')
        if (base.isBlank()) return@withContext emptyList()
        when (server.type) {
            CloudServerType.OPENSUBSONIC -> {
                val salt = "bounze99"
                val token = md5Hex(server.tokenOrPassword + salt)
                val auth = "u=${enc(server.username)}&t=$token&s=$salt&v=1.16.1&c=BOUNZE&f=json"
                val j = httpGetJson("$base/rest/getRandomSongs.view?$auth&size=40", 4000) ?: return@withContext emptyList()
                val songs = j.optJSONObject("subsonic-response")
                    ?.optJSONObject("randomSongs")?.optJSONArray("song") ?: return@withContext emptyList()
                buildList {
                    for (i in 0 until songs.length()) {
                        val s = songs.optJSONObject(i) ?: continue
                        val sid = s.optString("id")
                        val covId = s.optString("coverArt")
                        add(
                            CloudRemoteTrack(
                                id = "sub_$sid",
                                title = s.optString("title"),
                                artist = s.optString("artist"),
                                album = s.optString("album"),
                                durationMs = s.optLong("duration") * 1000L,
                                streamUrl = "$base/rest/stream.view?$auth&id=$sid",
                                coverUrl = if (covId.isNotBlank()) "$base/rest/getCoverArt.view?$auth&id=$covId&size=800" else "",
                                serverName = server.name
                            )
                        )
                    }
                }
            }

            CloudServerType.JELLYFIN -> {
                val j = httpGetJson(
                    "$base/Items?IncludeItemTypes=Audio&Recursive=true&Limit=40&api_key=${enc(server.tokenOrPassword)}",
                    4000
                ) ?: return@withContext emptyList()
                val items = j.optJSONArray("Items") ?: return@withContext emptyList()
                buildList {
                    for (i in 0 until items.length()) {
                        val it = items.optJSONObject(i) ?: continue
                        val id = it.optString("Id")
                        val artists = it.optJSONArray("Artists")
                        add(
                            CloudRemoteTrack(
                                id = "jf_$id",
                                title = it.optString("Name"),
                                artist = if (artists != null && artists.length() > 0) artists.optString(0) else "Jellyfin",
                                album = it.optString("Album"),
                                durationMs = it.optLong("RunTimeTicks") / 10_000L,
                                streamUrl = "$base/Audio/$id/universal?api_key=${enc(server.tokenOrPassword)}&Container=flac,mp3,aac,opus",
                                coverUrl = "$base/Items/$id/Images/Primary?maxWidth=800",
                                serverName = server.name
                            )
                        )
                    }
                }
            }

            else -> emptyList()
        }
    }

    // --- 5. Global Charts (Apple RSS + Deezer Public Charts), Song DNA Relations, OpenTDB Trivia & Ambient Soundscapes ---

    data class GlobalChartEntry(
        val rank: Int,
        val title: String,
        val artist: String,
        val album: String,
        val coverUrl: String,
        val source: String
    )

    data class MbSongDnaRelation(
        val relationType: String,
        val targetName: String,
        val detail: String
    )

    data class MusicTriviaQuestion(
        val question: String,
        val correctAnswer: String,
        val allChoices: List<String>,
        val difficulty: String
    )

    data class AmbientSoundscapeSource(
        val id: String,
        val title: String,
        val category: String,
        val attribution: String,
        val streamUrl: String
    )

    val ambientSoundscapeCatalog: List<AmbientSoundscapeSource> = listOf(
        AmbientSoundscapeSource("nasa_jupiter", "NASA Juno: Jupiter Magnetosphere", "SPACE", "NASA Open Audio (Public Domain)", "https://images-assets.nasa.gov/audio/PIA21061/PIA21061~orig.mp3"),
        AmbientSoundscapeSource("nasa_voyager", "NASA Voyager: Interstellar Plasma", "SPACE", "NASA Open Audio (Public Domain)", "https://images-assets.nasa.gov/audio/PIA17471/PIA17471~orig.mp3"),
        AmbientSoundscapeSource("somafm_drone", "SomaFM Drone Zone Focus", "AMBIENT", "SomaFM Community Radio", "https://ice1.somafm.com/dronezone-128-mp3"),
        AmbientSoundscapeSource("somafm_space", "SomaFM Deep Space One", "SPACE", "SomaFM Community Radio", "https://ice1.somafm.com/deepspaceone-128-mp3"),
        AmbientSoundscapeSource("somafm_lofi", "SomaFM Groove Salad Chill", "CHILL", "SomaFM Community Radio", "https://ice1.somafm.com/groovesalad-128-mp3")
    )

    suspend fun fetchAppleRssCharts(countryCode: String = "us", limit: Int = 25): List<GlobalChartEntry> = withContext(Dispatchers.IO) {
        val cc = countryCode.lowercase(Locale.US).ifBlank { "us" }
        val url = "https://rss.applemarketingtools.com/api/v2/$cc/music/most-played/${limit.coerceIn(5, 50)}/songs.json"
        val root = httpGetJson(url, 4000) ?: return@withContext emptyList()
        val results = root.optJSONObject("feed")?.optJSONArray("results") ?: return@withContext emptyList()
        buildList {
            for (i in 0 until results.length()) {
                val o = results.optJSONObject(i) ?: continue
                val title = o.optString("name").trim()
                val artist = o.optString("artistName").trim()
                if (title.isBlank()) continue
                val rawArt = o.optString("artworkUrl100").trim()
                val hdArt = rawArt.replace("100x100bb", "600x600bb")
                add(GlobalChartEntry(rank = i + 1, title = title, artist = artist, album = "", coverUrl = hdArt, source = "Apple Music Charts"))
            }
        }
    }

    suspend fun fetchDeezerGlobalCharts(limit: Int = 25): List<GlobalChartEntry> = withContext(Dispatchers.IO) {
        val url = "https://api.deezer.com/chart/0/tracks?limit=${limit.coerceIn(5, 50)}"
        val root = httpGetJson(url, 4000) ?: return@withContext emptyList()
        val data = root.optJSONArray("data") ?: return@withContext emptyList()
        buildList {
            for (i in 0 until data.length()) {
                val o = data.optJSONObject(i) ?: continue
                val title = o.optString("title").trim()
                val artist = o.optJSONObject("artist")?.optString("name").orEmpty().trim()
                val album = o.optJSONObject("album")?.optString("title").orEmpty().trim()
                val cover = o.optJSONObject("album")?.optString("cover_big").orEmpty().ifBlank {
                    o.optJSONObject("album")?.optString("cover_medium").orEmpty()
                }
                if (title.isBlank()) continue
                add(GlobalChartEntry(rank = i + 1, title = title, artist = artist, album = album, coverUrl = cover, source = "Deezer Global Charts"))
            }
        }
    }

    suspend fun fetchSongDnaRelations(title: String, artist: String): List<MbSongDnaRelation> = withContext(Dispatchers.IO) {
        val q = enc("recording:\"$title\" AND artist:\"$artist\"")
        val search = httpGetJson("https://musicbrainz.org/ws/2/recording/?query=$q&limit=1&fmt=json", 4000)
            ?: return@withContext emptyList()
        val recId = search.optJSONArray("recordings")?.optJSONObject(0)?.optString("id").orEmpty()
        if (recId.isBlank()) return@withContext emptyList()
        val detail = httpGetJson("https://musicbrainz.org/ws/2/recording/$recId?inc=artist-rels+work-rels+recording-rels&fmt=json", 4500)
            ?: return@withContext emptyList()
        val rels = detail.optJSONArray("relations") ?: return@withContext emptyList()
        buildList {
            for (i in 0 until rels.length().coerceAtMost(24)) {
                val r = rels.optJSONObject(i) ?: continue
                val type = r.optString("type").uppercase(Locale.US)
                val targetName = r.optJSONObject("artist")?.optString("name")
                    ?: r.optJSONObject("recording")?.optString("title")
                    ?: r.optJSONObject("work")?.optString("title")
                    ?: continue
                val attrs = r.optJSONArray("attributes")
                val attrText = if (attrs != null && attrs.length() > 0) {
                    (0 until attrs.length()).mapNotNull { attrs.optString(it).takeIf { x -> x.isNotBlank() } }.joinToString(", ")
                } else ""
                add(MbSongDnaRelation(relationType = type, targetName = targetName, detail = attrText))
            }
        }.distinctBy { "${it.relationType}|${it.targetName}" }
    }

    suspend fun fetchOpenTdbMusicTrivia(amount: Int = 10): List<MusicTriviaQuestion> = withContext(Dispatchers.IO) {
        val root = httpGetJson("https://opentdb.com/api.php?amount=${amount.coerceIn(5, 20)}&category=12&type=multiple", 4500)
            ?: return@withContext emptyList()
        val results = root.optJSONArray("results") ?: return@withContext emptyList()
        fun unescapeHtml(s: String): String = s
            .replace("&quot;", "\"")
            .replace("&#039;", "'")
            .replace("&apos;", "'")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&eacute;", "e")
            .replace("&rsquo;", "'")
        buildList {
            for (i in 0 until results.length()) {
                val o = results.optJSONObject(i) ?: continue
                val q = unescapeHtml(o.optString("question"))
                val ans = unescapeHtml(o.optString("correct_answer"))
                val inc = o.optJSONArray("incorrect_answers") ?: continue
                val choices = buildList {
                    add(ans)
                    for (j in 0 until inc.length()) add(unescapeHtml(inc.optString(j)))
                }.shuffled()
                if (q.isNotBlank() && ans.isNotBlank() && choices.size >= 2) {
                    add(MusicTriviaQuestion(q, ans, choices, o.optString("difficulty", "medium").uppercase(Locale.US)))
                }
            }
        }
    }

    // --- HTTP & Crypto Helpers ---

    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")

    private fun md5Hex(input: String): String {
        val md = MessageDigest.getInstance("MD5")
        return md.digest(input.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }

    private fun httpGetText(urlStr: String, timeoutMs: Int): String? = runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            requestMethod = "GET"
            setRequestProperty("User-Agent", UA)
            setRequestProperty("Accept", "application/json, text/plain, */*")
        }
        try {
            if (conn.responseCode !in 200..299) return null
            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun httpGetJson(urlStr: String, timeoutMs: Int): JSONObject? {
        val txt = httpGetText(urlStr, timeoutMs) ?: return null
        return runCatching { JSONObject(txt) }.getOrNull()
    }
}
