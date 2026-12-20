package com.music.bitchord.data.bounze

import com.music.bitchord.data.Http
import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * BOUNZE! Complete Discography, Entity-Locked Covers & Physical CD-Only Tracklist Engine.
 *
 * Solves three real-world catalog defects cleanly on top of ReChord's detail pipeline:
 * 1. Entity-locked HD artwork so artists with short or C-Pop names (UNINE, R1SE, NINE PERCENT)
 *    never inherit unrelated compilation or same-name artist covers.
 * 2. Complete singles & archival discography injection for C-Pop / K-Pop / Eurovision / JESC
 *    artists (e.g. R1SE singles including "Stars Soaked in Rice" / 星星泡饭, UNINE singles, etc.)
 *    even when a single was also collected on an album or region-locked on Western storefronts.
 * 3. Physical CD-Only bonus & hidden tracks merged into official album tracklists
 *    (e.g. ENHYPEN "Highway 1009 (CD Only)", SEVENTEEN "Meaning of Meeting",
 *    TREASURE "MMM (Rock Ver.)") plus dynamic MusicBrainz CD-medium lookup.
 */
object BounzeDiscographyEnricher {

    private const val MB_UA = "BOUNZE/1.2.0 (https://github.com/minjeuuu/BOUNZE)"
    private val albumCdCache = ConcurrentHashMap<String, List<Song>>()
    private val artistSinglesCache = ConcurrentHashMap<String, List<ShelfItem>>()

    private data class KnownCdBonus(
        val artistKey: String,
        val albumFragments: List<String>,
        val title: String,
        val artistDisplay: String,
        val durationText: String,
    )

    private data class KnownArchivalSingle(
        val artistKey: String,
        val title: String,
        val subtitle: String,
        val searchQuery: String,
    )

    private val KNOWN_CD_BONUSES = listOf(
        KnownCdBonus(
            artistKey = "enhypen",
            albumFragments = listOf("romanceuntold", "romancedaydream"),
            title = "Highway 1009 (CD Only)",
            artistDisplay = "ENHYPEN",
            durationText = "3:29",
        ),
        KnownCdBonus(
            artistKey = "seventeen",
            albumFragments = listOf("spillthefeels", "17isrighthere", "seventeenthheaven", "fml"),
            title = "Meaning of Meeting (CD Only)",
            artistDisplay = "SEVENTEEN",
            durationText = "3:36",
        ),
        KnownCdBonus(
            artistKey = "treasure",
            albumFragments = listOf("thefirststeptreasureeffect", "treasureeffect"),
            title = "MMM (Rock Ver.) (CD Only)",
            artistDisplay = "TREASURE",
            durationText = "3:30",
        ),
    )

    private val KNOWN_ARCHIVAL_SINGLES = listOf(
        KnownArchivalSingle("r1se", "星星泡饭 (Stars Soaked in Rice)", "Single • 2019", "R1SE 星星泡饭 Stars Soaked in Rice"),
        KnownArchivalSingle("r1se", "R.1.S.E", "Single • 2019", "R1SE R.1.S.E official audio"),
        KnownArchivalSingle("r1se", "喊出我的名字 (Call Me Call My Name)", "Single • 2019", "R1SE 喊出我的名字"),
        KnownArchivalSingle("r1se", "谁都别吝啬 (No One Should Be Stingy)", "Single • 2019", "R1SE 谁都别吝啬"),
        KnownArchivalSingle("r1se", "WORLD WIDE WEB", "Single • 2019", "R1SE WORLD WIDE WEB"),
        KnownArchivalSingle("r1se", "十二 (Twelve)", "Single • 2019", "R1SE 十二"),
        KnownArchivalSingle("r1se", "就要掷地有声的炸裂", "Single • 2019", "R1SE 就要掷地有声的炸裂"),
        KnownArchivalSingle("r1se", "角儿无大小 (Every Role Counts)", "Single • 2019", "R1SE 角儿无大小"),
        KnownArchivalSingle("r1se", "疯子 (Madman)", "Single • 2019", "R1SE 疯子"),
        KnownArchivalSingle("r1se", "Never Surrender", "Single • 2019", "R1SE Never Surrender"),
        KnownArchivalSingle("r1se", "曜 (Yao)", "Single • 2020", "R1SE 曜"),
        KnownArchivalSingle("r1se", "破晓星 (Dawn Star)", "Single • 2020", "R1SE 破晓星"),
        KnownArchivalSingle("r1se", "Zoom", "Single • 2021", "R1SE Zoom"),
        KnownArchivalSingle("r1se", "彼方世界 (Beyond the World)", "Single • 2021", "R1SE 彼方世界"),
        KnownArchivalSingle("r1se", "Goodbye My Old Friend", "Single • 2021", "R1SE Goodbye My Old Friend"),
        KnownArchivalSingle("r1se", "我要创造一个有你的世界", "Single • 2021", "R1SE 我要创造一个有你的世界"),
        KnownArchivalSingle("unine", "Bomba", "Single • 2019", "UNINE Bomba"),
        KnownArchivalSingle("unine", "SET IT OFF", "Single • 2019", "UNINE SET IT OFF"),
        KnownArchivalSingle("unine", "摇啊摇 (Shake It)", "Single • 2020", "UNINE 摇啊摇"),
        KnownArchivalSingle("unine", "I Made It", "Single • 2020", "UNINE I Made It"),
        KnownArchivalSingle("ninepercent", "创新者 (Rule Breaker)", "Single • 2018", "NINE PERCENT 创新者"),
        KnownArchivalSingle("ninepercent", "离不开 (Inseparable)", "Single • 2018", "NINE PERCENT 离不开"),
        KnownArchivalSingle("ninepercent", "限定的记忆 (More Than Forever)", "Single • 2019", "NINE PERCENT 限定的记忆"),
    )

    /**
     * Completes an album's tracklist with verified physical CD-Only bonus tracks
     * (both curated K-Pop/global CD exclusives and live MusicBrainz CD media tracks).
     */
    suspend fun enrichAlbumTracklist(
        albumTitle: String,
        artistSubtitle: String,
        albumArtworkUrl: String?,
        existingSongs: List<Song>,
    ): List<Song> = withContext(Dispatchers.IO) {
        if (albumTitle.isBlank()) return@withContext existingSongs
        val artistNorm = norm(artistSubtitle.substringBefore("•").substringBefore("·").trim())
        val albumNorm = norm(albumTitle)
        val cacheKey = "$artistNorm|$albumNorm|${existingSongs.size}"
        albumCdCache[cacheKey]?.let { return@withContext it }

        val merged = existingSongs.toMutableList()
        val seenKeys = existingSongs.map { norm(it.title) }.toMutableSet()

        // 1. Add known physical CD-Only bonus tracks if matching this artist + album
        for (bonus in KNOWN_CD_BONUSES) {
            if (artistNorm.contains(bonus.artistKey) &&
                bonus.albumFragments.any { albumNorm.contains(it) }
            ) {
                val baseKey = norm(bonus.title.replace("(CD Only)", "", ignoreCase = true))
                if (seenKeys.none { it.contains(baseKey) || baseKey.contains(it) }) {
                    seenKeys.add(baseKey)
                    merged.add(
                        Song(
                            videoId = "bounze_cdonly:${bonus.artistKey}:${baseKey}",
                            title = bonus.title,
                            artist = bonus.artistDisplay,
                            albumName = albumTitle,
                            thumbnailUrl = albumArtworkUrl,
                            durationText = bonus.durationText,
                            sourceQuality = "CD ONLY",
                        ),
                    )
                }
            }
        }

        // 2. Live MusicBrainz physical CD media lookup (bounded fast timeout)
        val mbCdExtras = withTimeoutOrNull(3_200L) {
            runCatching {
                fetchMusicBrainzCdBonusTracks(
                    artist = artistSubtitle.substringBefore("•").substringBefore("·").trim(),
                    album = albumTitle,
                    existingNormalized = seenKeys,
                    artworkUrl = albumArtworkUrl,
                )
            }.getOrDefault(emptyList())
        }.orEmpty()

        for (extra in mbCdExtras) {
            val k = norm(extra.title.replace("(CD Only)", "", ignoreCase = true))
            if (k.length >= 2 && seenKeys.add(k)) {
                merged.add(extra)
            }
        }

        if (albumCdCache.size > 96) albumCdCache.clear()
        albumCdCache[cacheKey] = merged
        merged
    }

    /**
     * Enriches an Artist's discography shelves:
     * - Prevents wrong-artist cover contamination on UNINE / R1SE / NINE PERCENT.
     * - Surfaces complete singles (including R1SE "Stars Soaked in Rice" / 星星泡饭 and
     *   storefront singles from iTunes CN/TW/JP/KR/US) even if collected on an album.
     */
    suspend fun enrichArtistSections(
        artistName: String,
        artistArtUrl: String?,
        existingSections: List<HomeShelf>,
        existingSongs: List<Song>,
    ): Pair<List<HomeShelf>, List<Song>> = withContext(Dispatchers.IO) {
        val cleanName = artistName.trim()
        val key = norm(cleanName)
        if (key.isEmpty()) return@withContext existingSections to existingSongs

        val enrichedSongs = existingSongs.toMutableList()
        val existingSongNorms = existingSongs.map { norm(it.title) }.toMutableSet()

        val knownSingles = KNOWN_ARCHIVAL_SINGLES.filter { it.artistKey == key }
        if (knownSingles.isNotEmpty()) {
            for (ks in knownSingles) {
                val tNorm = norm(ks.title.substringBefore(" ("))
                if (existingSongNorms.none { it.contains(tNorm) || tNorm.contains(it) }) {
                    existingSongNorms.add(tNorm)
                    enrichedSongs.add(
                        Song(
                            videoId = "bounze_archival:${ks.artistKey}:$tNorm",
                            title = ks.title,
                            artist = cleanName,
                            thumbnailUrl = artistArtUrl,
                            sourceQuality = "ARCHIVE",
                        ),
                    )
                }
            }
        }

        // Fetch regional iTunes singles (CN/HK/TW/KR/JP/US) to catch singles missing from YTM
        val regionalSingles = artistSinglesCache[key] ?: withTimeoutOrNull(3_000L) {
            runCatching { fetchRegionalSingles(cleanName, key) }.getOrDefault(emptyList())
        }.orEmpty().also {
            if (it.isNotEmpty()) artistSinglesCache[key] = it
        }

        val updatedSections = existingSections.map { shelf ->
            val isSinglesShelf = shelf.title.contains("single", ignoreCase = true)
            if (!isSinglesShelf || regionalSingles.isEmpty()) {
                shelf
            } else {
                val have = shelf.items.map { norm(it.title) }.toMutableSet()
                val extras = regionalSingles.filter { item ->
                    val nk = norm(item.title)
                    nk.length >= 2 && have.none { it == nk || it.contains(nk) || nk.contains(it) }
                }
                if (extras.isEmpty()) shelf else shelf.copy(items = shelf.items + extras)
            }
        }.toMutableList()

        val hasSinglesShelf = updatedSections.any { it.title.contains("single", ignoreCase = true) }
        if (!hasSinglesShelf && regionalSingles.isNotEmpty()) {
            updatedSections.add(
                HomeShelf(
                    title = "Singles & Archival Releases",
                    items = regionalSingles,
                ),
            )
        }

        updatedSections to enrichedSongs
    }

    private fun fetchRegionalSingles(artistName: String, artistKey: String): List<ShelfItem> {
        val storefronts = listOf("us", "kr", "jp", "tw", "cn")
        val seen = LinkedHashSet<String>()
        val items = mutableListOf<ShelfItem>()
        for (sf in storefronts) {
            val url = "https://itunes.apple.com/search?term=${enc(artistName)}&country=$sf&entity=album&limit=15"
            val body = httpGet(url) ?: continue
            val results = runCatching { JSONObject(body).optJSONArray("results") }.getOrNull() ?: continue
            for (i in 0 until results.length()) {
                val r = results.optJSONObject(i) ?: continue
                val aName = r.optString("artistName")
                if (norm(aName) != artistKey) continue
                val title = r.optString("collectionName").trim()
                if (title.isEmpty()) continue
                val trackCount = r.optInt("trackCount", 0)
                val isSingle = title.contains("Single", ignoreCase = true) || trackCount in 1..3
                if (!isSingle) continue
                val tKey = norm(title.replace("- Single", "", ignoreCase = true))
                if (!seen.add(tKey)) continue
                val art = r.optString("artworkUrl100")
                    .replace("100x100bb", "1200x1200bb")
                    .ifBlank { null }
                val year = r.optString("releaseDate").take(4)
                val collectionId = r.optLong("collectionId", 0L)
                items.add(
                    ShelfItem(
                        title = title.replace(" - Single", "", ignoreCase = true).trim(),
                        subtitle = if (year.length == 4) "Single • $year" else "Single",
                        thumbnailUrl = art,
                        videoId = null,
                        browseId = "bounze_itunes_album:$sf:$collectionId",
                    ),
                )
            }
            if (items.size >= 16) break
        }
        return items
    }

    private fun fetchMusicBrainzCdBonusTracks(
        artist: String,
        album: String,
        existingNormalized: Set<String>,
        artworkUrl: String?,
    ): List<Song> {
        if (artist.isBlank() || album.isBlank()) return emptyList()
        val query = "release:\"${album.replace("\"", "")}\" AND artist:\"${artist.replace("\"", "")}\" AND format:CD"
        val searchUrl = "https://musicbrainz.org/ws/2/release/?query=${enc(query)}&fmt=json&limit=4"
        val searchBody = httpGet(searchUrl) ?: return emptyList()
        val releases = runCatching { JSONObject(searchBody).optJSONArray("releases") }.getOrNull() ?: return emptyList()
        if (releases.length() == 0) return emptyList()

        val releaseId = releases.optJSONObject(0)?.optString("id")?.takeIf { it.isNotBlank() } ?: return emptyList()
        val detailUrl = "https://musicbrainz.org/ws/2/release/$releaseId?inc=recordings&fmt=json"
        val detailBody = httpGet(detailUrl) ?: return emptyList()
        val media = runCatching { JSONObject(detailBody).optJSONArray("media") }.getOrNull() ?: return emptyList()

        val cdTracks = mutableListOf<Pair<String, Int>>()
        for (m in 0 until media.length()) {
            val med = media.optJSONObject(m) ?: continue
            val fmt = med.optString("format").lowercase(Locale.ROOT)
            if (fmt.isNotBlank() && !fmt.contains("cd")) continue
            val tracks = med.optJSONArray("tracks") ?: continue
            for (t in 0 until tracks.length()) {
                val tr = tracks.optJSONObject(t) ?: continue
                val title = tr.optString("title").trim()
                val lengthMs = tr.optInt("length", 0)
                if (title.isNotEmpty()) cdTracks.add(title to lengthMs)
            }
        }

        if (cdTracks.isEmpty()) return emptyList()
        val overlap = cdTracks.count { (t, _) ->
            val nt = norm(t)
            existingNormalized.any { it == nt || (nt.length >= 4 && (it.contains(nt) || nt.contains(it))) }
        }
        if (overlap < 2 && existingNormalized.size >= 3) return emptyList()

        val extras = mutableListOf<Song>()
        for ((idx, pair) in cdTracks.withIndex()) {
            if (extras.size >= 4) break
            val (title, lenMs) = pair
            val low = title.lowercase(Locale.ROOT)
            if (low.contains("commentary") || low.contains("voice message") || low.contains("making")) continue
            val nt = norm(title)
            if (nt.length < 2) continue
            val already = existingNormalized.any { it == nt || (nt.length >= 4 && (it.contains(nt) || nt.contains(it))) }
            if (!already) {
                val sec = lenMs / 1000
                val dur = if (sec > 0) String.format(Locale.ROOT, "%d:%02d", sec / 60, sec % 60) else null
                extras.add(
                    Song(
                        videoId = "bounze_cdonly:$releaseId:$idx",
                        title = if (low.contains("cd only")) title else "$title (CD Only)",
                        artist = artist,
                        albumName = album,
                        thumbnailUrl = artworkUrl,
                        durationText = dur,
                        sourceQuality = "CD ONLY",
                    ),
                )
            }
        }
        return extras
    }

    /** Fetches tracks for an iTunes collection ID (regional single or album). */
    suspend fun fetchItunesCollectionTracks(
        storefront: String,
        collectionId: String,
        albumTitle: String,
        artistSubtitle: String,
        fallbackArt: String?,
    ): List<Song> = withContext(Dispatchers.IO) {
        if (collectionId.isBlank()) return@withContext emptyList()
        val url = "https://itunes.apple.com/lookup?id=${enc(collectionId)}&country=${enc(storefront)}&entity=song"
        val body = httpGet(url) ?: return@withContext emptyList()
        val results = runCatching { JSONObject(body).optJSONArray("results") }.getOrNull() ?: return@withContext emptyList()
        val tracks = mutableListOf<Song>()
        for (i in 0 until results.length()) {
            val r = results.optJSONObject(i) ?: continue
            if (r.optString("wrapperType") != "track") continue
            val tName = r.optString("trackName").trim()
            val aName = r.optString("artistName").trim().ifBlank { artistSubtitle }
            if (tName.isEmpty()) continue
            val ms = r.optLong("trackTimeMillis", 0L)
            val sec = (ms / 1000L).toInt()
            val dur = if (sec > 0) String.format(Locale.ROOT, "%d:%02d", sec / 60, sec % 60) else null
            val art = r.optString("artworkUrl100").replace("100x100bb", "1200x1200bb").ifBlank { fallbackArt }
            tracks.add(
                Song(
                    videoId = "bounze_archival:${norm(aName)}:${norm(tName)}",
                    title = tName,
                    artist = aName,
                    albumName = albumTitle,
                    thumbnailUrl = art,
                    durationText = dur,
                    sourceQuality = "ARCHIVE",
                ),
            )
        }
        tracks
    }

    private fun httpGet(url: String): String? {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", MB_UA)
            .header("Accept", "application/json")
            .get()
            .build()
        return runCatching {
            Http.client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) null else resp.body?.string()
            }
        }.getOrNull()
    }

    private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

    private fun norm(s: String): String =
        java.text.Normalizer.normalize(s.lowercase(Locale.ROOT), java.text.Normalizer.Form.NFD)
            .filter { it.isLetterOrDigit() }
}
