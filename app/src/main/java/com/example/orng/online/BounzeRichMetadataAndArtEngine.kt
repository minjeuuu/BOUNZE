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

    private const val UA = "BOUNZE/1.1.0 (https://github.com/minjeuuu/BOUNZE)"
    private const val BROWSER_UA = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.4 Safari/605.1.15"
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

    // --- 1. Ultra-HD Cover Art URL Rewriters (Apple 3000px + Ben Dodson Uncompressed Master, Deezer 1400px, Bandcamp _0, NetEase Raw) ---

    fun buildUncompressedItunesMasterUrl(rawUrl: String): String {
        val u = rawUrl.trim().replace("http://", "https://")
        val m = Regex("""https://is\d+(?:-ssl)?\.mzstatic\.com/image/thumb/(.+?)/\d+x\d+[^/]*$""").find(u)
            ?: return ""
        return "https://a1.mzstatic.com/us/r1000/063/${m.groupValues[1]}"
    }

    fun upgradeArtworkUrlToUltraHd(rawUrl: String): String {
        val u = rawUrl.trim().replace("http://", "https://")
        if (u.isBlank()) return ""
        return when {
            u.contains("mzstatic.com", true) -> {
                u.replace(Regex("/\\d+x\\d+[^/]*$"), "/3000x3000bb.jpg")
            }
            u.contains("dzcdn.net", true) || u.contains("deezer.com", true) -> {
                u.replace(Regex("/\\d+x\\d+-\\d+-\\d+-\\d+-\\d+\\.jpg"), "/1400x1400-000000-100-0-0.jpg")
            }
            u.contains("bcbits.com", true) -> {
                u.replace(Regex("_\\d+\\.(jpg|png)$"), "_0.$1")
            }
            u.contains("scdn.co", true) -> {
                u.replace("ab67616d00001e02", "ab67616d000082c1")
                    .replace("ab67616d00004851", "ab67616d000082c1")
            }
            u.contains("googleusercontent.com", true) || u.contains("ggpht.com", true) -> {
                u.replace(Regex("=w\\d+-h\\d+[^&]*"), "=w1600-h1600-l90-rj")
                    .replace(Regex("=s\\d+[^&]*"), "=s1600")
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
                u.substringBefore("?")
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

    private fun fetchAppleMusicMotionUrlFromPage(pageUrl: String): String {
        if (!pageUrl.startsWith("http")) return ""
        val html = httpGetText(pageUrl, 4200, customUa = BROWSER_UA)?.replace("\\/", "/") ?: return ""
        val matches = Regex("""https://mvod\.itunes\.apple\.com/[^"'\\<>\s]+?\.m3u8""")
            .findAll(html)
            .map { it.value }
            .distinct()
            .toList()
        // Prefer wide/editorial HLS streams when multiple exist
        return matches.firstOrNull { it.contains("HLSMusic", ignoreCase = true) || it.contains("HLSVideo", ignoreCase = true) }
            ?: matches.firstOrNull().orEmpty()
    }

    private data class AppleMusicArtistAssets(
        val artistLogoUrl: String = "",
        val motionCanvasUrl: String = "",
        val heroPortraitUrl: String = "",
        val artistBio: String = ""
    )

    private fun normalizeArtistKey(raw: String): String = raw
        .lowercase(Locale.US)
        .replace(Regex("""[\p{Punct}\s]+"""), " ")
        .trim()

    private fun extractAppleMusicArtistLogoFromHtml(html: String): String {
        val cleanHtml = html.replace("\\/", "/")
        val logoBlock = Regex(
            "\"(?:artistLogo|clearLogo|logoArtwork|titleLogo)\"\\s*:\\s*\\{.{0,700}?\\}",
            setOf(RegexOption.DOT_MATCHES_ALL)
        ).find(cleanHtml)?.value ?: return ""
        val rawTemplate = Regex("\"url\"\\s*:\\s*\"(https://[^\"]+)\"").find(logoBlock)?.groupValues?.getOrNull(1)
            ?: return ""
        val wRaw = Regex("\"width\"\\s*:\\s*(\\d+)").find(logoBlock)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 1200
        val hRaw = Regex("\"height\"\\s*:\\s*(\\d+)").find(logoBlock)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 480
        val crop = Regex("\"cropStyle\"\\s*:\\s*\"([a-zA-Z0-9]+)\"").find(logoBlock)?.groupValues?.getOrNull(1)
            ?.ifBlank { "bb" } ?: "bb"
        val targetW = 1200
        val targetH = ((targetW.toDouble() * hRaw.coerceAtLeast(1)) / wRaw.coerceAtLeast(1))
            .toInt()
            .coerceIn(180, 1200)
        return rawTemplate
            .replace("{w}", targetW.toString())
            .replace("{h}", targetH.toString())
            .replace("{c}", crop)
            .replace("{f}", "png")
    }

    private fun fetchAppleMusicArtistAssets(
        artist: String,
        topAlbumTitle: String = "",
        seedReleaseTitles: Set<String> = emptySet()
    ): AppleMusicArtistAssets {
        if (artist.isBlank()) return AppleMusicArtistAssets()
        val normArtist = normalizeArtistKey(artist)
        val normSeeds = (seedReleaseTitles + listOfNotNull(topAlbumTitle.takeIf { it.isNotBlank() }))
            .map { normalizeArtistKey(it) }
            .filter { it.length >= 2 }
            .toSet()

        // Search official Apple Music / iTunes artist records across US, JP, KR, GB storefronts
        val candidateLinks = linkedMapOf<Long, Pair<String, String>>()
        val storefronts = listOf("us", "jp", "kr", "gb")
        for (cc in storefronts) {
            val artistSearch = httpGetJson(
                "https://itunes.apple.com/search?term=${enc(artist)}&country=$cc&entity=musicArtist&limit=6",
                2600
            )
            val arr = artistSearch?.optJSONArray("results") ?: continue
            for (i in 0 until arr.length()) {
                val r = arr.optJSONObject(i) ?: continue
                val aid = r.optLong("artistId", 0L)
                val foundName = r.optString("artistName").trim()
                val link = r.optString("artistLinkUrl").trim()
                if (aid > 0L && link.startsWith("http") && normalizeArtistKey(foundName) == normArtist) {
                    candidateLinks.putIfAbsent(aid, foundName to link)
                }
            }
            if (candidateLinks.isNotEmpty()) break
        }

        // Disambiguate namesake artists using release overlap when > 1 exact-name artist exists
        val chosenLink: String? = when {
            candidateLinks.isEmpty() -> null
            candidateLinks.size == 1 || normSeeds.isEmpty() -> candidateLinks.values.first().second
            else -> {
                var bestLink: String? = null
                var bestScore = -1
                for ((aid, pair) in candidateLinks.entries.take(4)) {
                    val lookup = httpGetJson("https://itunes.apple.com/lookup?id=$aid&entity=album&limit=12", 2400)
                    val res = lookup?.optJSONArray("results")
                    var overlap = 0
                    if (res != null) {
                        for (k in 0 until res.length()) {
                            val o = res.optJSONObject(k) ?: continue
                            if (o.optString("wrapperType") != "collection") continue
                            val cn = normalizeArtistKey(
                                o.optString("collectionName").replace(Regex("""\s*-\s*(Single|EP)$""", RegexOption.IGNORE_CASE), "")
                            )
                            if (cn.isNotBlank() && normSeeds.any { s -> s == cn || (s.length >= 4 && cn.contains(s)) || (cn.length >= 4 && s.contains(cn)) }) {
                                overlap++
                            }
                        }
                    }
                    if (overlap > bestScore) {
                        bestScore = overlap
                        bestLink = pair.second
                    }
                    if (overlap >= 2) break
                }
                if (bestScore >= 1) bestLink else null
            }
        }

        var officialLogo = ""
        var motionUrl = ""
        var heroPortrait = ""
        var artistBio = ""

        if (!chosenLink.isNullOrBlank()) {
            val html = httpGetText(chosenLink, 4600, customUa = BROWSER_UA)
            if (!html.isNullOrBlank()) {
                officialLogo = extractAppleMusicArtistLogoFromHtml(html)
                val cleaned = html.replace("\\/", "/")

                // 1. Looping Apple Music editorial artist canvas (.m3u8)
                val m3u8Matches = Regex("""https://mvod\.itunes\.apple\.com/[^"'\\<>\s]+?\.m3u8""")
                    .findAll(cleaned)
                    .map { it.value }
                    .distinct()
                    .toList()
                motionUrl = m3u8Matches.firstOrNull {
                    it.contains("HLSMusic", ignoreCase = true) || it.contains("HLSVideo", ignoreCase = true)
                } ?: m3u8Matches.firstOrNull().orEmpty()

                // 2. Full-Resolution Apple Music Editorial Artist Portrait (never a cropped text banner!)
                val ogImg = Regex("<meta\\s+property=\"og:image\"\\s+content=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
                    .find(cleaned)?.groupValues?.getOrNull(1).orEmpty()
                if (ogImg.contains("mzstatic.com", ignoreCase = true) &&
                    !ogImg.contains("apple-music", ignoreCase = true) &&
                    !ogImg.contains("default", ignoreCase = true)
                ) {
                    heroPortrait = ogImg.replace(Regex("""/\d+x\d+[^/]*$"""), "/1600x1600cc.jpg")
                }

                // 3. Official Apple Music Artist Bio ("editorialNotes" or artist "bio")
                val stdBio = Regex("\"editorialNotes\"\\s*:\\s*\\{[^}]{0,3500}?\"standard\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)+)\"").find(cleaned)
                val shortBio = Regex("\"editorialNotes\"\\s*:\\s*\\{[^}]{0,3500}?\"short\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)+)\"").find(cleaned)
                val rawBio = (stdBio ?: shortBio)?.groupValues?.getOrNull(1).orEmpty()
                if (rawBio.isNotBlank()) {
                    val decoded = runCatching {
                        org.json.JSONObject("{\"v\":\"$rawBio\"}").optString("v")
                    }.getOrDefault(rawBio)
                    val cleanBio = sanitizeEditorialText(
                        decoded
                            .replace(Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE), "\n")
                            .replace(Regex("""</p>""", RegexOption.IGNORE_CASE), "\n\n")
                            .replace("&amp;", "&")
                            .replace("&quot;", "\"")
                            .replace("&#39;", "'")
                            .replace("&apos;", "'")
                            .replace("&nbsp;", " ")
                    )
                    if (cleanBio.length >= 40) artistBio = cleanBio
                }
            }
        }

        // Fallback to Apple Music Album Page animated motion cover (.m3u8) for the artist's verified top album
        if (motionUrl.isBlank() && topAlbumTitle.isNotBlank()) {
            val albumQuery = "$artist $topAlbumTitle".trim()
            for (cc in listOf("us", "jp", "kr")) {
                val albSearch = httpGetJson(
                    "https://itunes.apple.com/search?term=${enc(albumQuery)}&country=$cc&entity=album&limit=4",
                    2400
                )
                val albResults = albSearch?.optJSONArray("results") ?: continue
                for (i in 0 until minOf(albResults.length(), 3)) {
                    val r = albResults.optJSONObject(i) ?: continue
                    val foundArtist = r.optString("artistName")
                    val link = r.optString("collectionViewUrl")
                    if (link.startsWith("http") && normalizeArtistKey(foundArtist) == normArtist) {
                        val m3u8 = fetchAppleMusicMotionUrlFromPage(link)
                        if (m3u8.isNotBlank()) {
                            motionUrl = m3u8
                            break
                        }
                    }
                }
                if (motionUrl.isNotBlank()) break
            }
        }

        return AppleMusicArtistAssets(
            artistLogoUrl = officialLogo,
            motionCanvasUrl = motionUrl,
            heroPortraitUrl = heroPortrait,
            artistBio = artistBio
        )
    }

    private fun fetchAppleMusicArtistMotionCanvas(artist: String, topAlbumTitle: String = ""): String =
        fetchAppleMusicArtistAssets(artist, topAlbumTitle).motionCanvasUrl

    private fun fetchAnimatedMotionCover(artist: String, albumOrTitle: String): String {
        val q = enc("$artist $albumOrTitle")
        // 1. Apple Music direct public page editorial HLS motion artwork (.m3u8)
        val appleAlbumUrl = runCatching {
            val albSearch = httpGetJson(
                "https://itunes.apple.com/search?term=$q&entity=album&limit=2",
                2600
            )
            val r0 = albSearch?.optJSONArray("results")?.optJSONObject(0)
            val link = r0?.optString("collectionViewUrl").orEmpty()
            val foundArtist = r0?.optString("artistName").orEmpty()
            if (link.startsWith("http") &&
                (artist.isBlank() || foundArtist.contains(artist, ignoreCase = true) || artist.contains(foundArtist, ignoreCase = true))
            ) {
                fetchAppleMusicMotionUrlFromPage(link)
            } else ""
        }.getOrDefault("")
        if (appleAlbumUrl.isNotBlank()) return appleAlbumUrl

        // 2. BetterLyrics / Apple Music Motion Artwork bridge
        val betterUrl = "https://api.betterlyrics.org/artwork?artist=${enc(artist)}&album=${enc(albumOrTitle)}"
        httpGetJson(betterUrl, 2500)?.let { j ->
            val vid = j.optString("videoUrl").ifBlank { j.optString("motionUrl") }.ifBlank { j.optString("hlsUrl") }
            if (vid.startsWith("http")) return vid
        }
        // 3. artwork.m8tec.top motion artwork lookup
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
        val signatureUrl: String = "",
        val clearLogoIsWikimedia: Boolean = false,
        val fanartBannerUrl: String = "",
        val heroPortraitUrl: String = "",
        val animatedCanvasUrl: String = "",
        val appleMusicBio: String = "",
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

    private fun fetchWikipediaArtistLogoAndSignature(artistName: String): Pair<String, String> {
        val clean = artistName.trim()
        if (clean.length < 2) return "" to ""
        val sr = httpGetJson(
            "https://en.wikipedia.org/w/api.php?action=query&list=search&srsearch=${enc(clean)}&srlimit=3&format=json",
            3200
        ) ?: return "" to ""
        val results = sr.optJSONObject("query")?.optJSONArray("search") ?: return "" to ""
        val normArtistTokens = clean.lowercase(Locale.US)
            .replace(Regex("""[^\p{L}\p{N}\s]"""), " ")
            .split(" ")
            .filter { it.length >= 2 }
        var pageTitle = ""
        for (i in 0 until results.length()) {
            val item = results.optJSONObject(i) ?: continue
            val t = item.optString("title")
            val snip = item.optString("snippet").lowercase(Locale.US)
            val tLow = t.lowercase(Locale.US)
            val nameOk = tLow.contains(clean.lowercase(Locale.US)) ||
                (normArtistTokens.isNotEmpty() && normArtistTokens.all { tLow.contains(it) })
            val nonMusicReject = snip.contains("university") || snip.contains("neuchâtel") || snip.contains("neuchatel") ||
                snip.contains("college") || snip.contains("municipality") || snip.contains("corporation") ||
                snip.contains("software") || snip.contains("airline") || snip.contains("football") ||
                tLow.contains("university") || tLow.contains("neuchâtel") || tLow.contains("neuchatel")
            val musicHint = !nonMusicReject && (
                snip.contains("singer") || snip.contains("band") || snip.contains("boy band") ||
                    snip.contains("girl group") || snip.contains("group") || snip.contains("rapper") ||
                    snip.contains("musician") || snip.contains("album") || snip.contains("song") ||
                    snip.contains("idol") || snip.contains("produce") || snip.contains("c-pop") || snip.contains("k-pop")
                )
            if (nameOk && musicHint) {
                pageTitle = t
                break
            }
        }
        if (pageTitle.isBlank()) return "" to ""

        val imgJson = httpGetJson(
            "https://en.wikipedia.org/w/api.php?action=query&titles=${enc(pageTitle)}&prop=images&imlimit=45&format=json",
            3200
        ) ?: return "" to ""
        val pages = imgJson.optJSONObject("query")?.optJSONObject("pages") ?: return "" to ""
        val blacklisted = listOf(
            "commons", "wiki", "spotify", "youtube", "apple", "grammy", "billboard", "mtv",
            "tiktok", "instagram", "facebook", "twitter", "open access", "plos", "ambox",
            "padlock", "flag", "symbol", "crystal", "folder", "nuvola", "question", "edit"
        )
        val compactArtist = clean.lowercase(Locale.US).replace(Regex("""[^\p{L}\p{N}]"""), "")
        var logoFile = ""
        var sigFile = ""
        val pKeys = pages.keys()
        while (pKeys.hasNext()) {
            val page = pages.optJSONObject(pKeys.next()) ?: continue
            val imgs = page.optJSONArray("images") ?: continue
            for (i in 0 until imgs.length()) {
                val fTitle = imgs.optJSONObject(i)?.optString("title").orEmpty()
                val low = fTitle.lowercase(Locale.US)
                if (!low.endsWith(".svg") && !low.endsWith(".png")) continue
                if (blacklisted.any { low.contains(it) }) continue
                val compactFile = low.replace(Regex("""[^\p{L}\p{N}]"""), "")
                val matchesArtist = (compactArtist.length >= 2 && compactFile.contains(compactArtist)) ||
                    (normArtistTokens.isNotEmpty() && normArtistTokens.any { it.length >= 3 && compactFile.contains(it) })
                if (!matchesArtist) continue
                when {
                    sigFile.isBlank() && (low.contains("signature") || low.contains("autograph")) -> sigFile = fTitle
                    logoFile.isBlank() && (low.contains("logo") || low.contains("wordmark") || low.contains("emblem")) -> logoFile = fTitle
                }
            }
        }

        fun resolveWikiImage(fileTitle: String): String {
            if (fileTitle.isBlank()) return ""
            val info = httpGetJson(
                "https://en.wikipedia.org/w/api.php?action=query&titles=${enc(fileTitle)}&prop=imageinfo&iiprop=url&iiurlwidth=900&format=json",
                3200
            ) ?: return ""
            val ipages = info.optJSONObject("query")?.optJSONObject("pages") ?: return ""
            val ik = ipages.keys()
            while (ik.hasNext()) {
                val p = ipages.optJSONObject(ik.next()) ?: continue
                val ii = p.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                val u = ii.optString("thumburl").ifBlank { ii.optString("url") }
                if (u.startsWith("http")) return u
            }
            return ""
        }

        val resolvedWikiLogo = resolveWikiImage(logoFile)
        val resolvedWikiSig = resolveWikiImage(sigFile)
        if (resolvedWikiLogo.isNotBlank() || resolvedWikiSig.isNotBlank()) {
            return resolvedWikiLogo to resolvedWikiSig
        }
        // Fallback to C-Pop / K-Pop Fandom wikis for official group logos (e.g., R1SE -> File:R1se_logo.png)
        for (fandomHost in listOf("cpop.fandom.com", "kpop.fandom.com")) {
            val fImg = httpGetJson(
                "https://$fandomHost/api.php?action=query&titles=${enc(clean)}&prop=images&imlimit=30&redirects=1&format=json",
                2800
            ) ?: continue
            val fPages = fImg.optJSONObject("query")?.optJSONObject("pages") ?: continue
            val fk = fPages.keys()
            var fandomLogoFile = ""
            while (fk.hasNext() && fandomLogoFile.isBlank()) {
                val p = fPages.optJSONObject(fk.next()) ?: continue
                val arr = p.optJSONArray("images") ?: continue
                for (i in 0 until arr.length()) {
                    val ft = arr.optJSONObject(i)?.optString("title").orEmpty()
                    val low = ft.lowercase(Locale.US)
                    if ((low.endsWith(".png") || low.endsWith(".svg")) &&
                        (low.contains("logo") || low.contains("wordmark")) &&
                        !blacklisted.any { low.contains(it) }
                    ) {
                        val cf = low.replace(Regex("""[^\p{L}\p{N}]"""), "")
                        if (compactArtist.length >= 2 && cf.contains(compactArtist)) {
                            fandomLogoFile = ft
                            break
                        }
                    }
                }
            }
            if (fandomLogoFile.isNotBlank()) {
                val info = httpGetJson(
                    "https://$fandomHost/api.php?action=query&titles=${enc(fandomLogoFile)}&prop=imageinfo&iiprop=url&iiurlwidth=900&format=json",
                    2800
                )
                val ipages = info?.optJSONObject("query")?.optJSONObject("pages")
                val ik = ipages?.keys()
                while (ik != null && ik.hasNext()) {
                    val p = ipages.optJSONObject(ik.next()) ?: continue
                    val u = p.optJSONArray("imageinfo")?.optJSONObject(0)
                        ?.let { it.optString("thumburl").ifBlank { it.optString("url") } }.orEmpty()
                    if (u.startsWith("http")) return u to ""
                }
            }
        }
        // Fallback to Wikidata P154 (official logo) and P109 (handwritten signature)
        val wdSearch = httpGetJson(
            "https://www.wikidata.org/w/api.php?action=wbsearchentities&search=${enc(clean)}&language=en&limit=2&format=json",
            2800
        )
        val wdId = wdSearch?.optJSONArray("search")?.optJSONObject(0)?.optString("id").orEmpty()
        if (wdId.startsWith("Q")) {
            val claimsJson = httpGetJson(
                "https://www.wikidata.org/w/api.php?action=wbgetclaims&entity=$wdId&format=json",
                2800
            )?.optJSONObject("claims")
            val p154File = claimsJson?.optJSONArray("P154")?.optJSONObject(0)
                ?.optJSONObject("mainsnak")?.optJSONObject("datavalue")?.optString("value").orEmpty()
            val p109File = claimsJson?.optJSONArray("P109")?.optJSONObject(0)
                ?.optJSONObject("mainsnak")?.optJSONObject("datavalue")?.optString("value").orEmpty()
            val wdLogo = if (p154File.isNotBlank()) resolveWikiImage("File:$p154File") else ""
            val wdSig = if (p109File.isNotBlank()) resolveWikiImage("File:$p109File") else ""
            if (wdLogo.isNotBlank() || wdSig.isNotBlank()) return wdLogo to wdSig
        }
        return "" to ""
    }

    suspend fun fetchArtistVisualIdentity(
        artistName: String,
        topAlbumTitle: String = "",
        seedReleaseTitles: Set<String> = emptySet()
    ): ArtistVisualIdentity = withContext(Dispatchers.IO) {
        if (artistName.isBlank()) return@withContext ArtistVisualIdentity()
        val normTarget = normalizeArtistKey(artistName)
        coroutineScope {
            val appleJob = async {
                runCatching {
                    fetchAppleMusicArtistAssets(
                        artist = artistName,
                        topAlbumTitle = topAlbumTitle,
                        seedReleaseTitles = seedReleaseTitles
                    )
                }.getOrDefault(AppleMusicArtistAssets())
            }
            val adbJob = async {
                httpGetJson("https://www.theaudiodb.com/api/v1/json/2/search.php?s=${enc(artistName)}", 3200)
            }
            val wikiLogoJob = async {
                runCatching { fetchWikipediaArtistLogoAndSignature(artistName) }.getOrDefault("" to "")
            }

            val appleAssets = appleJob.await()
            var clearLogo = appleAssets.artistLogoUrl
            var clearLogoIsWiki = false
            var banner = ""
            var formed = ""
            var label = ""
            var country = ""

            val adbJson = adbJob.await()
            val arr = adbJson?.optJSONArray("artists")
            if (arr != null && arr.length() > 0) {
                // Strictly verify exact normalized artist name match so namesake artists never hijack banners/logos
                var matchedObj: JSONObject? = null
                for (i in 0 until arr.length()) {
                    val cand = arr.optJSONObject(i) ?: continue
                    val candName = normalizeArtistKey(cand.optString("strArtist"))
                    if (candName == normTarget) {
                        matchedObj = cand
                        break
                    }
                }
                if (matchedObj != null) {
                    if (clearLogo.isBlank()) {
                        clearLogo = matchedObj.optString("strArtistLogo").takeIf { it.startsWith("http") }.orEmpty()
                    }
                    banner = matchedObj.optString("strArtistFanart").takeIf { it.startsWith("http") }
                        ?: matchedObj.optString("strArtistWideThumb").takeIf { it.startsWith("http") }.orEmpty()
                    formed = matchedObj.optString("intFormedYear").takeIf { it.length == 4 && it != "0" }.orEmpty()
                    label = matchedObj.optString("strLabel").takeIf { it.isNotBlank() && it != "null" }.orEmpty()
                    country = matchedObj.optString("strCountry").takeIf { it.isNotBlank() && it != "null" }.orEmpty()
                }
            }
            val (wikiLogo, wikiSignature) = wikiLogoJob.await()
            if (clearLogo.isBlank() && wikiLogo.isNotBlank()) {
                clearLogo = wikiLogo
                clearLogoIsWiki = wikiLogo.contains("wikimedia.org", ignoreCase = true) &&
                    wikiLogo.contains(".svg", ignoreCase = true)
            }
            val motionUrl = appleAssets.motionCanvasUrl.ifBlank {
                if (topAlbumTitle.isNotBlank()) fetchAnimatedMotionCover(artistName, topAlbumTitle) else ""
            }
            ArtistVisualIdentity(
                clearLogoUrl = clearLogo,
                signatureUrl = wikiSignature,
                clearLogoIsWikimedia = clearLogoIsWiki,
                fanartBannerUrl = banner,
                heroPortraitUrl = appleAssets.heroPortraitUrl,
                animatedCanvasUrl = motionUrl,
                appleMusicBio = appleAssets.artistBio,
                formedYear = formed,
                label = label,
                country = country
            )
        }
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

        fun cleanOfficialNote(raw: String): String {
            var t = raw
                .replace(Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE), "\n")
                .replace(Regex("""</p>""", RegexOption.IGNORE_CASE), "\n\n")
                .replace(Regex("""<[^>]+>"""), " ")
                .replace("&amp;", "&")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&apos;", "'")
                .replace("&nbsp;", " ")
                .replace(Regex("""\[\d+]"""), "")
                .replace(Regex("""\[citation needed]""", RegexOption.IGNORE_CASE), "")
                .replace(
                    Regex("""(?is)(?:retrieved\s+from|from\s+wikipedia,?\s+the\s+free\s+encyclopedia|description\s+provided\s+by\s+wikipedia|source\s*:\s*wikipedia|provided\s+to\s+youtube\s+by|auto-generated\s+by\s+youtube|read\s+more\s+on\s+last\.fm).*$"""),
                    ""
                )
                .replace(Regex("""[ \t]{2,}"""), " ")
                .replace(Regex("""\n{3,}"""), "\n\n")
                .trim()
            t = sanitizeEditorialText(t)
            return if (t.length >= 32) t else ""
        }

        // 1. Official Apple Music Editorial Notes (via iTunes album lookup -> Apple Music page)
        runCatching {
            val term = enc("$artistName $albumTitle".trim())
            val itunes = httpGetJson("https://itunes.apple.com/search?term=$term&entity=album&limit=4", 2800)
            val results = itunes?.optJSONArray("results")
            if (results != null) {
                val targetAlb = albumTitle.lowercase(Locale.US).replace(Regex("""[^\p{L}\p{N}]"""), "")
                val targetArt = artistName.lowercase(Locale.US).replace(Regex("""[^\p{L}\p{N}]"""), "")
                var bestUrl = ""
                for (i in 0 until results.length()) {
                    val r = results.optJSONObject(i) ?: continue
                    val colName = r.optString("collectionName").lowercase(Locale.US).replace(Regex("""[^\p{L}\p{N}]"""), "")
                    val artName = r.optString("artistName").lowercase(Locale.US).replace(Regex("""[^\p{L}\p{N}]"""), "")
                    val viewUrl = r.optString("collectionViewUrl").trim()
                    if (viewUrl.startsWith("http") &&
                        (colName.contains(targetAlb) || targetAlb.contains(colName)) &&
                        (targetArt.isBlank() || artName.contains(targetArt) || targetArt.contains(artName))
                    ) {
                        bestUrl = viewUrl
                        break
                    }
                }
                if (bestUrl.isNotBlank()) {
                    val html = httpGetText(bestUrl, 3600, customUa = BROWSER_UA).orEmpty()
                    val stdMatch = Regex("\"editorialNotes\"\\s*:\\s*\\{[^}]{0,3500}?\"standard\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)+)\"").find(html)
                    val shortMatch = Regex("\"editorialNotes\"\\s*:\\s*\\{[^}]{0,3500}?\"short\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)+)\"").find(html)
                    val rawJsonStr = (stdMatch ?: shortMatch)?.groupValues?.getOrNull(1).orEmpty()
                    if (rawJsonStr.isNotBlank()) {
                        val decoded = runCatching {
                            org.json.JSONObject("{\"v\":\"$rawJsonStr\"}").optString("v")
                        }.getOrDefault(rawJsonStr)
                        val cleanAm = cleanOfficialNote(decoded)
                        if (cleanAm.length >= 35) return cleanAm to "Apple Music"
                    }
                }
            }
        }

        // 2. Official TheAudioDB Album Editorial Description
        val adbJson = httpGetJson(
            "https://www.theaudiodb.com/api/v1/json/2/searchalbum.php?s=${enc(artistName)}&a=${enc(albumTitle)}",
            2800
        )
        val adbDesc = adbJson?.optJSONArray("album")?.optJSONObject(0)
            ?.optString("strDescriptionEN").orEmpty()
        val cleanAdb = cleanOfficialNote(adbDesc)
        if (cleanAdb.length >= 45) return cleanAdb to "Official Notes"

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

    private fun httpGetText(urlStr: String, timeoutMs: Int, customUa: String = UA): String? = runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            requestMethod = "GET"
            setRequestProperty("User-Agent", customUa)
            setRequestProperty("Accept", "application/json, text/html, text/plain, */*")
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

    suspend fun fetchSharpAlbumCoverUrl(artistName: String, albumTitle: String): String = withContext(Dispatchers.IO) {
        if (albumTitle.isBlank()) return@withContext ""
        val cleanAlb = albumTitle
            .replace(Regex("""\s*[-–—]\s*(EP|Single|Mini Album)\s*$""", RegexOption.IGNORE_CASE), "")
            .trim()
        val targetAlb = cleanAlb.lowercase(Locale.US).replace(Regex("""[^\p{L}\p{N}]"""), "")
        val targetArt = artistName.lowercase(Locale.US).replace(Regex("""[^\p{L}\p{N}]"""), "")
        if (targetAlb.isBlank()) return@withContext ""

        for (cc in listOf("us", "jp", "kr", "gb")) {
            val term = enc("$artistName $cleanAlb".trim())
            val itunes = httpGetJson("https://itunes.apple.com/search?term=$term&country=$cc&entity=album&limit=8", 2400)
                ?: continue
            val results = itunes.optJSONArray("results") ?: continue
            var bestUrl = ""
            var bestScore = -1
            for (i in 0 until results.length()) {
                val r = results.optJSONObject(i) ?: continue
                val rawCol = r.optString("collectionName")
                val strippedCol = rawCol.replace(Regex("""\s*[-–—]\s*(EP|Single|Mini Album)\s*$""", RegexOption.IGNORE_CASE), "")
                val col = strippedCol.lowercase(Locale.US).replace(Regex("""[^\p{L}\p{N}]"""), "")
                val art = r.optString("artistName").lowercase(Locale.US).replace(Regex("""[^\p{L}\p{N}]"""), "")
                val raw100 = r.optString("artworkUrl100").trim()
                if (!raw100.startsWith("http")) continue

                val artistMatch = targetArt.isBlank() || art == targetArt ||
                    (targetArt.length >= 3 && (art.contains(targetArt) || targetArt.contains(art)))
                if (!artistMatch) continue

                val titleScore = when {
                    col == targetAlb -> 120
                    targetAlb.length >= 4 && (col.contains(targetAlb) || targetAlb.contains(col)) -> 70
                    else -> 0
                }
                if (titleScore <= 0) continue

                val hd = raw100.replace(Regex("""/\d+x\d+[^/]*$"""), "/1400x1400bb.jpg")
                val score = titleScore + (if (art == targetArt) 40 else 15)
                if (score > bestScore) {
                    bestScore = score
                    bestUrl = hd
                }
            }
            if (bestUrl.isNotBlank()) return@withContext bestUrl
        }
        return@withContext ""
    }


    private val trackMotionCanvasCache = java.util.concurrent.ConcurrentHashMap<String, String>()

    suspend fun fetchTrackAnimatedCoverUrl(
        artistName: String,
        albumTitle: String,
        trackTitle: String = ""
    ): String = withContext(Dispatchers.IO) {
        val cleanArtist = artistName.replace(" - Topic", "", ignoreCase = true).trim()
        val cleanAlbum = albumTitle
            .replace(Regex("""\s*[-–—]\s*(EP|Single)\s*$""", RegexOption.IGNORE_CASE), "")
            .trim()
        val queryTitle = cleanAlbum.ifBlank { trackTitle.trim() }
        if (cleanArtist.isBlank() || queryTitle.isBlank()) return@withContext ""

        val key = "${cleanArtist.lowercase(Locale.US)}|${queryTitle.lowercase(Locale.US)}"
        trackMotionCanvasCache[key]?.let { return@withContext it }

        val normArtist = normalizeArtistKey(cleanArtist)
        val normAlb = normalizeArtistKey(queryTitle)
        var resolved = ""

        for (cc in listOf("us", "jp", "kr", "gb")) {
            val term = enc("$cleanArtist $queryTitle")
            val json = httpGetJson("https://itunes.apple.com/search?term=$term&country=$cc&entity=album&limit=5", 2400)
                ?: continue
            val results = json.optJSONArray("results") ?: continue
            for (i in 0 until minOf(results.length(), 4)) {
                val r = results.optJSONObject(i) ?: continue
                val fArt = normalizeArtistKey(r.optString("artistName"))
                val fAlb = normalizeArtistKey(
                    r.optString("collectionName").replace(Regex("""\s*[-–—]\s*(EP|Single)\s*$""", RegexOption.IGNORE_CASE), "")
                )
                val link = r.optString("collectionViewUrl").trim()
                val artOk = fArt == normArtist || (normArtist.length >= 3 && (fArt.contains(normArtist) || normArtist.contains(fArt)))
                val albOk = fAlb == normAlb || (normAlb.length >= 3 && (fAlb.contains(normAlb) || normAlb.contains(fAlb)))
                if (link.startsWith("http") && artOk && albOk) {
                    val m3u8 = fetchAppleMusicMotionUrlFromPage(link)
                    if (m3u8.isNotBlank()) {
                        resolved = m3u8
                        break
                    }
                }
            }
            if (resolved.isNotBlank()) break
        }

        if (trackMotionCanvasCache.size > 120) trackMotionCanvasCache.clear()
        trackMotionCanvasCache[key] = resolved
        return@withContext resolved
    }

}
