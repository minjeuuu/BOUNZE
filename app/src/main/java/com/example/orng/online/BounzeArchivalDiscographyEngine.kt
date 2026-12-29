package com.example.orng.online

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Multi-source Archival, Regional, Chinese, Eurovision/JESC & Unreleased Discography Engine.
 *
 * Recovers complete discographies, delisted compilations (e.g. Junior Eurovision 2014),
 * region-locked Chinese/East-Asian catalogs (e.g. R1SE / Tencent / Wajijiwa via NetEase & Regional iTunes),
 * MusicBrainz official/bootleg/promo/compilation release groups, Wayback Machine CDX raw (`id_`) snapshots,
 * and Fandom/Wikipedia MediaWiki discography & unreleased song lists.
 */
object BounzeArchivalDiscographyEngine {

    private const val UA = "BOUNZE/1.1.0 (https://github.com/minjeuuu/BOUNZE)"
    private const val CACHE_TTL_MS = 20L * 60L * 1000L

    data class ArchivalDiscographyBundle(
        val albums: List<YtAlbumItem> = emptyList(),
        val singlesAndEps: List<YtAlbumItem> = emptyList(),
        val archivalAndCompilations: List<YtAlbumItem> = emptyList(),
        val unreleasedTracks: List<YtMusicItem> = emptyList(),
        val verifiedAliases: Set<String> = emptySet(),
        val sourceBadges: List<String> = emptyList()
    )

    data class ArchivalSearchResult(
        val albums: List<YtAlbumItem> = emptyList(),
        val tracks: List<YtMusicItem> = emptyList()
    )

    private val artistArchiveCache = ConcurrentHashMap<String, Pair<Long, ArchivalDiscographyBundle>>()
    private val albumTrackCache = ConcurrentHashMap<String, Pair<Long, YtAlbumDetails>>()
    @Volatile
    private var lastMusicBrainzCallMs: Long = 0L

    private fun musicBrainzGetJson(urlStr: String, timeoutMs: Int = 5500): JSONObject? {
        synchronized(this) {
            val elapsed = System.currentTimeMillis() - lastMusicBrainzCallMs
            if (elapsed in 0L..1099L) {
                runCatching { Thread.sleep(1100L - elapsed) }
            }
            lastMusicBrainzCallMs = System.currentTimeMillis()
        }
        return httpGetJson(urlStr, timeoutMs)
    }

    private fun expandContestQueryAliases(raw: String): String {
        val trimmed = raw.trim()
        val jescMatch = Regex("""\bjesc\s*(\d{4})\b""", RegexOption.IGNORE_CASE).find(trimmed)
        if (jescMatch != null) return "Junior Eurovision Song Contest ${jescMatch.groupValues[1]}"
        val escMatch = Regex("""\besc\s*(\d{4})\b""", RegexOption.IGNORE_CASE).find(trimmed)
        if (escMatch != null) return "Eurovision Song Contest ${escMatch.groupValues[1]}"
        return trimmed
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun normalize(raw: String): String = raw
        .lowercase(Locale.US)
        .replace(Regex("""[\p{Punct}\s]+"""), " ")
        .trim()

    private fun hasCjk(text: String): Boolean = text.any { ch ->
        val code = ch.code
        (code in 0x4E00..0x9FFF) || (code in 0x3400..0x4DBF) ||
            (code in 0x3040..0x30FF) || (code in 0xAC00..0xD7AF)
    }

    private fun looksLikeEurovisionOrContest(query: String): Boolean {
        val q = query.lowercase(Locale.US)
        return q.contains("eurovision") || q.contains("jesc") ||
            q.contains("melodifestivalen") || q.contains("sanremo") ||
            q.contains("benidorm") || q.contains("song contest")
    }

    private fun looksLikeCpopOrSurvival(query: String): Boolean {
        val q = query.lowercase(Locale.US)
        return hasCjk(query) ||
            q.contains("r1se") || q.contains("into1") || q.contains("chuang") ||
            q.contains("produce camp") || q.contains("wajijiwa") || q.contains("tfboys") ||
            q.contains("nine percent") || q.contains("rocket girls") || q.contains("bonbon girls") ||
            q.contains("youth with you") || q.contains("the9") || q.contains("ixform") ||
            q.contains("teens in times") || q.contains("wayv") || q.contains("zhou zhennan") ||
            q.contains("liu yu") || q.contains("cpop") || q.contains("mandopop")
    }

    private fun httpGetText(
        urlStr: String,
        timeoutMs: Int = 5000,
        extraHeaders: Map<String, String> = emptyMap()
    ): String? = runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", UA)
            setRequestProperty("Accept", "application/json, text/html, */*")
            extraHeaders.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        try {
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun httpGetJson(
        urlStr: String,
        timeoutMs: Int = 5000,
        extraHeaders: Map<String, String> = emptyMap()
    ): JSONObject? = httpGetText(urlStr, timeoutMs, extraHeaders)?.let { txt ->
        runCatching { JSONObject(txt) }.getOrNull()
    }

    private fun httpGetJsonArray(
        urlStr: String,
        timeoutMs: Int = 5000,
        extraHeaders: Map<String, String> = emptyMap()
    ): JSONArray? = httpGetText(urlStr, timeoutMs, extraHeaders)?.let { txt ->
        runCatching { JSONArray(txt) }.getOrNull()
    }

    private fun upgradeItunesArt(raw: String): String {
        if (raw.isBlank()) return ""
        return raw.replace(Regex("""\d+x\d+bb[^/]*$"""), "1200x1200bb.jpg")
    }

    private fun upgradeNetEaseArt(raw: String): String {
        if (raw.isBlank()) return ""
        val https = raw.replace("http://", "https://")
        return if (https.contains("?")) https else "$https?param=800y800"
    }

    // ---------------------------------------------------------------------------------------------
    // 1. ARTIST COMPLETE ARCHIVAL, REGIONAL, CHINESE, EUROVISION/JESC & UNRELEASED DISCOGRAPHY
    // ---------------------------------------------------------------------------------------------

    fun isCpopOrRegionalArchivalArtist(artistName: String): Boolean =
        looksLikeCpopOrSurvival(artistName) || looksLikeEurovisionOrContest(artistName)

    private fun hasSeedOverlap(candidateTitles: Collection<String>, seedReleaseTitles: Set<String>): Boolean {
        if (seedReleaseTitles.isEmpty()) return true
        val normSeeds = seedReleaseTitles.map { normalize(it) }.filter { it.length >= 2 }
        if (normSeeds.isEmpty()) return true
        return candidateTitles.any { raw ->
            val clean = normalize(
                raw.replace(Regex("""\s*-\s*(Single|EP)$""", RegexOption.IGNORE_CASE), "")
            )
            clean.length >= 2 && normSeeds.any { seed ->
                seed == clean || (seed.length >= 4 && clean.contains(seed)) || (clean.length >= 4 && seed.contains(clean))
            }
        }
    }

    suspend fun fetchArtistCompleteArchivalDiscography(
        artistName: String,
        seedReleaseTitles: Set<String> = emptySet()
    ): ArchivalDiscographyBundle = withContext(Dispatchers.IO) {
        val cleanArtist = artistName.trim()
        if (cleanArtist.length < 2) return@withContext ArchivalDiscographyBundle()

        val cacheKey = "${normalize(cleanArtist)}|${seedReleaseTitles.take(4).sorted().joinToString(",")}"
        artistArchiveCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) return@withContext cached
        }

        val bundle = coroutineScope {
            val mbDef = async { fetchMusicBrainzArtistDiscography(cleanArtist, seedReleaseTitles) }
            val netEaseDef = async { fetchNetEaseArtistDiscography(cleanArtist, seedReleaseTitles) }
            val deezerDef = async { fetchDeezerArtistCompleteDiscography(cleanArtist) }
            val regionalItunesDef = async { fetchRegionalItunesArtistDiscography(cleanArtist, seedReleaseTitles) }
            val wikiDef = async { fetchWikiDiscographyAndUnreleased(cleanArtist, seedReleaseTitles) }

            val (mbAlbums, mbSingles, mbArchival, mbAliases) = mbDef.await()
            val (neAlbums, neSingles, neTracks) = netEaseDef.await()
            val (dzAlbums, dzSingles) = deezerDef.await()
            val (itAlbums, itSingles) = regionalItunesDef.await()
            val (wikiAlbums, wikiSingles, wikiUnreleasedTracks) = wikiDef.await()

            val badges = buildList {
                if (dzAlbums.isNotEmpty() || dzSingles.isNotEmpty()) add("DEEZER FULL")
                if (neAlbums.isNotEmpty() || neSingles.isNotEmpty()) add("NETEASE CN")
                if (mbAlbums.isNotEmpty() || mbSingles.isNotEmpty() || mbArchival.isNotEmpty()) add("MUSICBRAINZ")
                if (itAlbums.isNotEmpty() || itSingles.isNotEmpty()) add("GLOBAL ITUNES")
                if (wikiAlbums.isNotEmpty() || wikiSingles.isNotEmpty() || wikiUnreleasedTracks.isNotEmpty()) add("WIKI ARCHIVE")
            }

            fun dedupReleases(list: List<YtAlbumItem>): List<YtAlbumItem> {
                val seen = mutableSetOf<String>()
                return list.filter { item ->
                    val key = normalize(
                        item.title.replace(Regex("""\s*-\s*(Single|EP)$""", RegexOption.IGNORE_CASE), "")
                    )
                    key.isNotBlank() && seen.add(key)
                }
            }

            val (curAlbums, curSingles, curTracks) = BounzeExpandedArchivesAndBroadcastCatalog.getCuratedArtistReleases(cleanArtist)
            val completeCurated = BounzeCompleteArtistDiscographyCatalog.getCuratedReleasesForArtist(cleanArtist)
            val r1seAlbums = completeCurated.filter { it.kind == "EP" || it.kind == "ALBUM" }.map { rel ->
                YtAlbumItem(
                    browseId = "curated_r1se_${rel.albumTitleEn.hashCode()}",
                    title = if (rel.albumTitleNative.isNotBlank() && !rel.albumTitleNative.equals(rel.albumTitleEn, true)) "${rel.albumTitleEn} (${rel.albumTitleNative})" else rel.albumTitleEn,
                    artist = cleanArtist,
                    year = rel.releaseYear,
                    thumbnailUrl = BounzeCompleteArtistDiscographyCatalog.resolvePinnedArtworkUrl(rel.pinnedArtId).orEmpty(),
                    releaseType = rel.kind
                )
            }
            val r1seSingles = completeCurated.filter { it.kind == "SINGLE" || it.kind == "LIVE" }.map { rel ->
                YtAlbumItem(
                    browseId = "curated_r1se_${rel.albumTitleEn.hashCode()}",
                    title = if (rel.albumTitleNative.isNotBlank() && !rel.albumTitleNative.equals(rel.albumTitleEn, true)) "${rel.albumTitleEn} (${rel.albumTitleNative})" else rel.albumTitleEn,
                    artist = cleanArtist,
                    year = rel.releaseYear,
                    thumbnailUrl = BounzeCompleteArtistDiscographyCatalog.resolvePinnedArtworkUrl(rel.pinnedArtId).orEmpty(),
                    releaseType = rel.kind
                )
            }
            val r1seTracks = completeCurated.flatMap { rel ->
                val relThumb = BounzeCompleteArtistDiscographyCatalog.resolvePinnedArtworkUrl(rel.pinnedArtId).orEmpty()
                rel.tracks.map { tr ->
                    YtMusicItem(
                        videoId = "curated_r1se_tr_${tr.id}",
                        title = if (tr.titleNative.isNotBlank() && !tr.titleNative.equals(tr.titleEn, true)) "${tr.titleEn} (${tr.titleNative})" else tr.titleEn,
                        artist = tr.performers.ifBlank { cleanArtist },
                        album = rel.albumTitleEn,
                        durationSec = 210L,
                        thumbnailUrl = BounzeCompleteArtistDiscographyCatalog.resolvePinnedArtworkUrl(tr.pinnedArtId) ?: relThumb
                    )
                }
            }
            val allAlbums = dedupReleases(r1seAlbums + curAlbums + dzAlbums + neAlbums + itAlbums + mbAlbums)
            val allSingles = dedupReleases(r1seSingles + curSingles + dzSingles + neSingles + wikiSingles + itSingles + mbSingles)
            val allArchival = dedupReleases(mbArchival + wikiAlbums)

            val seenTrackKeys = mutableSetOf<String>()
            val allExtraTracks = (r1seTracks + curTracks + wikiUnreleasedTracks + neTracks).filter { tr ->
                val tk = normalize(tr.title)
                tk.length >= 2 && seenTrackKeys.add(tk)
            }.take(160)

            ArchivalDiscographyBundle(
                albums = ArtistIdentityGuard.filterHomonymousReleases(releases = allAlbums, artistName = artistName, titleOf = { it.title }, typeOf = { it.releaseType }, artistNameOf = { it.artist }, yearOf = { it.year }),
                singlesAndEps = ArtistIdentityGuard.filterHomonymousReleases(releases = allSingles, artistName = artistName, titleOf = { it.title }, typeOf = { it.releaseType }, artistNameOf = { it.artist }, yearOf = { it.year }),
                archivalAndCompilations = allArchival,
                unreleasedTracks = ArtistIdentityGuard.filterHomonymousReleases(releases = allExtraTracks, artistName = artistName, titleOf = { it.title }, artistNameOf = { it.artist }),
                verifiedAliases = mbAliases + setOf(normalize(cleanArtist)),
                sourceBadges = badges
            )
        }

        if (bundle.albums.isNotEmpty() || bundle.singlesAndEps.isNotEmpty() ||
            bundle.archivalAndCompilations.isNotEmpty() || bundle.unreleasedTracks.isNotEmpty()
        ) {
            artistArchiveCache[cacheKey] = System.currentTimeMillis() to bundle
        }
        bundle
    }

    // ---------------------------------------------------------------------------------------------
    // 2. ARCHIVAL & REGIONAL CATALOG SEARCH (JESC 2014, EUROVISION, R1SE, CHINESE, UNRELEASED)
    // ---------------------------------------------------------------------------------------------

    suspend fun searchArchivalAlbumsAndTracks(query: String): ArchivalSearchResult = withContext(Dispatchers.IO) {
        val clean = expandContestQueryAliases(query)
        if (clean.length < 2) return@withContext ArchivalSearchResult()

        coroutineScope {
            val isContest = looksLikeEurovisionOrContest(clean)
            val isChinese = looksLikeCpopOrSurvival(clean)
            val wantsUnreleased = clean.contains("unreleased", ignoreCase = true) ||
                clean.contains("demo", ignoreCase = true) ||
                clean.contains("unpublished", ignoreCase = true) ||
                clean.contains("vault", ignoreCase = true)

            val mbDef = async { searchMusicBrainzReleaseGroups(clean, limit = 10) }
            val netEaseDef = async {
                if (isChinese || clean.length >= 2) searchNetEaseAlbumsAndSongs(clean) else Pair(emptyList(), emptyList())
            }
            val regionalItunesDef = async { searchRegionalItunesAlbums(clean, isChinese, isContest) }
            val wikiDef = async {
                if (isContest || isChinese || wantsUnreleased) searchWikiArchivalAlbumsAndSongs(clean)
                else Pair(emptyList(), emptyList())
            }
            val waybackDef = async {
                if (isContest || wantsUnreleased || isChinese) searchWaybackDelistedStorefronts(clean)
                else emptyList()
            }
            val regionalGeoDef = async {
                runCatching {
                    BounzeChineseDeletedGeolockedMusicResolver.searchAcrossGlobalAndArchivalSources(clean, limitPerSource = 5)
                }.getOrDefault(emptyList())
            }

            val mbAlbums = mbDef.await()
            val (neAlbums, neTracks) = netEaseDef.await()
            val itAlbums = regionalItunesDef.await()
            val (wikiAlbums, wikiTracks) = wikiDef.await()
            val wbAlbums = waybackDef.await()
            val geoTracks = regionalGeoDef.await().map { m ->
                YtMusicItem(
                    videoId = m.id,
                    title = m.title,
                    artist = m.artist,
                    album = m.album,
                    durationSec = m.durationSec,
                    thumbnailUrl = m.coverUrl
                )
            }

            val curatedRes = BounzeExpandedArchivesAndBroadcastCatalog.searchCuratedArchives(query)
            val seenAlb = mutableSetOf<String>()
            val mergedAlbums = (curatedRes.albums + neAlbums + itAlbums + mbAlbums + wikiAlbums + wbAlbums).filter { alb ->
                val key = "${normalize(alb.title)}|${normalize(alb.artist).take(16)}"
                alb.title.isNotBlank() && seenAlb.add(key)
            }.take(36)

            val seenTrk = mutableSetOf<String>()
            val mergedTracks = (curatedRes.tracks + geoTracks + wikiTracks + neTracks).filter { tr ->
                val key = "${normalize(tr.title)}|${normalize(tr.artist).take(16)}"
                tr.title.isNotBlank() && seenTrk.add(key)
            }.take(48)

            ArchivalSearchResult(albums = mergedAlbums, tracks = mergedTracks)
        }
    }

    // ---------------------------------------------------------------------------------------------
    // 3. ARCHIVAL ALBUM DETAIL & TRACKLIST LOADER (SUPPORTS ALL 5 ARCHIVAL BROWSE ID PREFIXES)
    // ---------------------------------------------------------------------------------------------

    suspend fun searchArchivalArtists(query: String): List<YtArtistItem> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        val out = mutableListOf<YtArtistItem>()
        val seen = mutableSetOf<String>()

        // 1. NetEase Cloud Music artist lookup (Chinese / C-Pop / R1SE / Tencent / Wajijiwa)
        httpGetJson("https://music.163.com/api/search/get?s=${enc(clean)}&type=100&limit=5", 3500, netEaseHeaders)
            ?.optJSONObject("result")?.optJSONArray("artists")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val a = arr.optJSONObject(i) ?: continue
                    val name = a.optString("name").trim()
                    val id = a.optLong("id", 0L)
                    if (name.isBlank() || id <= 0L || !seen.add(normalize(name))) continue
                    val pic = upgradeNetEaseArt(a.optString("picUrl").ifBlank { a.optString("img1v1Url") })
                    out.add(
                        YtArtistItem(
                            browseId = "arch_art_ne_$id",
                            name = name,
                            subscribersText = "Chinese Archive",
                            thumbnailUrl = pic
                        )
                    )
                }
            }

        // 2. MusicBrainz artist lookup (International / Eurovision / JESC / Independent)
        httpGetJson("https://musicbrainz.org/ws/2/artist/?query=artist:${enc(clean)}&limit=5&fmt=json", 3500)
            ?.optJSONArray("artists")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val a = arr.optJSONObject(i) ?: continue
                    val name = a.optString("name").trim()
                    val mbid = a.optString("id").trim()
                    if (name.isBlank() || mbid.isBlank() || !seen.add(normalize(name))) continue
                    out.add(
                        YtArtistItem(
                            browseId = "arch_art_mb_$mbid",
                            name = name,
                            subscribersText = a.optString("disambiguation").takeIf { it.isNotBlank() } ?: "MusicBrainz Archive",
                            thumbnailUrl = ""
                        )
                    )
                }
            }

        out.take(8)
    }

    fun isArchivalBrowseId(browseId: String): Boolean =
        browseId.startsWith("curated_alb_") ||
            browseId.startsWith("curated_sng_") ||
            browseId.startsWith("ne_alb_") ||
            browseId.startsWith("it_alb_") ||
            browseId.startsWith("mb_rg_") ||
            browseId.startsWith("wiki_alb_") ||
            browseId.startsWith("wiki_sng_") ||
            browseId.startsWith("wb_alb_")

    suspend fun fetchArchivalAlbumDetails(album: YtAlbumItem): YtAlbumDetails? = withContext(Dispatchers.IO) {
        val bid = album.browseId
        if (!isArchivalBrowseId(bid)) return@withContext null

        albumTrackCache[bid]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS && cached.tracks.isNotEmpty()) {
                return@withContext cached
            }
        }

        val resolved: YtAlbumDetails? = when {
            bid.startsWith("curated_alb_") || bid.startsWith("curated_sng_") -> BounzeExpandedArchivesAndBroadcastCatalog.getCuratedAlbumDetails(bid)
            bid.startsWith("ne_alb_") -> fetchNetEaseAlbumTracks(bid.removePrefix("ne_alb_"), album)
            bid.startsWith("it_alb_") -> fetchRegionalItunesAlbumTracks(bid.removePrefix("it_alb_"), album)
            bid.startsWith("mb_rg_") -> fetchMusicBrainzReleaseGroupTracks(bid.removePrefix("mb_rg_"), album)
            bid.startsWith("wiki_sng_") -> fetchWikiSingleDetails(bid.removePrefix("wiki_sng_"), album)
            bid.startsWith("wiki_alb_") -> fetchWikiAlbumTracks(bid.removePrefix("wiki_alb_"), album)
            bid.startsWith("wb_alb_") -> fetchWaybackAlbumTracks(bid.removePrefix("wb_alb_"), album)
            else -> null
        }

        if (resolved != null && resolved.tracks.isNotEmpty()) {
            albumTrackCache[bid] = System.currentTimeMillis() to resolved
        }
        resolved
    }

    // =============================================================================================
    // PROVIDER A: NETEASE CLOUD MUSIC (CHINESE / C-POP / R1SE / TENCENT / WAJIJIWA / MANDOPOP)
    // =============================================================================================

    private val netEaseHeaders = mapOf(
        "Referer" to "https://music.163.com/",
        "Cookie" to "appver=2.0.2; os=pc"
    )

    private fun fetchNetEaseArtistDiscography(
        artistName: String,
        seedReleaseTitles: Set<String> = emptySet()
    ): Triple<List<YtAlbumItem>, List<YtAlbumItem>, List<YtMusicItem>> {
        val searchUrl = "https://music.163.com/api/search/get?s=${enc(artistName)}&type=100&limit=8"
        val searchJson = httpGetJson(searchUrl, 4500, netEaseHeaders) ?: return Triple(emptyList(), emptyList(), emptyList())
        val artists = searchJson.optJSONObject("result")?.optJSONArray("artists") ?: return Triple(emptyList(), emptyList(), emptyList())
        val normTarget = normalize(artistName)
        val isCpopSpecial = looksLikeCpopOrSurvival(artistName)

        // Collect all exact-name NetEase artist candidates (sorted by album/music size so real artist wins over impersonator)
        val exactCandidates = mutableListOf<Triple<Long, String, Int>>()
        for (i in 0 until artists.length()) {
            val a = artists.optJSONObject(i) ?: continue
            val name = a.optString("name").trim()
            val aliases = mutableListOf(name)
            a.optJSONArray("alias")?.let { arr ->
                for (j in 0 until arr.length()) aliases.add(arr.optString(j))
            }
            a.optJSONArray("transNames")?.let { arr ->
                for (j in 0 until arr.length()) aliases.add(arr.optString(j))
            }
            val trans = a.optString("trans").trim()
            if (trans.isNotBlank()) aliases.add(trans)
            if (aliases.any { normalize(it) == normTarget }) {
                val aid = a.optLong("id", 0L)
                val sizeScore = a.optInt("albumSize", 0) * 10 + a.optInt("musicSize", 0)
                if (aid > 0L) exactCandidates.add(Triple(aid, name.ifBlank { artistName }, sizeScore))
            }
        }
        if (exactCandidates.isEmpty()) return Triple(emptyList(), emptyList(), emptyList())

        val chosen = exactCandidates.sortedByDescending { it.third }.first()
        val matchedId = chosen.first
        val matchedName = chosen.second

        val albumsOut = mutableListOf<YtAlbumItem>()
        val singlesOut = mutableListOf<YtAlbumItem>()
        val seenAlbumIds = mutableSetOf<Long>()
        val matchedAliases = mutableSetOf(normTarget, normalize(matchedName))

        fun addNetEaseAlbumObj(obj: JSONObject) {
            val id = obj.optLong("id", 0L)
            val title = obj.optString("name").trim()
            if (id <= 0L || title.isBlank() || !seenAlbumIds.add(id)) return
            val size = obj.optInt("size", 0)
            val typeRaw = obj.optString("type").trim()
            val pubMs = obj.optLong("publishTime", 0L)
            val iso = if (pubMs > 0L) epochMsToIsoDate(pubMs) else ""
            val year = iso.take(4)
            val cover = upgradeNetEaseArt(obj.optString("picUrl").ifBlank { obj.optString("blurPicUrl") })
            val relType = when {
                size >= 7 -> "Album"
                size in 4..6 || typeRaw.contains("EP", ignoreCase = true) -> "EP"
                size in 1..3 || typeRaw.contains("Single", ignoreCase = true) -> "Single"
                else -> "Album"
            }
            val item = YtAlbumItem(
                browseId = "ne_alb_$id",
                title = title,
                artist = matchedName,
                year = year,
                thumbnailUrl = cover,
                trackCountHint = size,
                releaseType = relType,
                releaseDateIso = iso
            )
            if (relType == "Album") albumsOut.add(item) else singlesOut.add(item)
        }

        val albJson = httpGetJson(
            "https://music.163.com/api/artist/albums/$matchedId?offset=0&limit=80",
            5000,
            netEaseHeaders
        )
        albJson?.optJSONArray("hotAlbums")?.let { hotAlbums ->
            for (i in 0 until hotAlbums.length()) {
                hotAlbums.optJSONObject(i)?.let { addNetEaseAlbumObj(it) }
            }
        }

        // Critical for Tencent/Wajijiwa exclusives (e.g. R1SE): `/api/artist/albums/{id}` returns empty
        // while `/api/search/get?type=10` returns the full indexed album + single list with exact artist match!
        httpGetJson(
            "https://music.163.com/api/search/get?s=${enc(artistName)}&type=10&limit=50",
            4500,
            netEaseHeaders
        )?.optJSONObject("result")?.optJSONArray("albums")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val albArtistName = obj.optJSONObject("artist")?.optString("name").orEmpty().trim()
                val albArtistId = obj.optJSONObject("artist")?.optLong("id", 0L) ?: 0L
                val isExact = albArtistId == matchedId || normalize(albArtistName) in matchedAliases
                if (isExact) addNetEaseAlbumObj(obj)
            }
        }

        val tracksOut = mutableListOf<YtMusicItem>()
        val seenTrackIds = mutableSetOf<Long>()
        fun addNetEaseSongObj(s: JSONObject) {
            val sid = s.optLong("id", 0L)
            val title = s.optString("name").trim()
            if (sid <= 0L || title.isBlank() || !seenTrackIds.add(sid)) return
            val albObj = s.optJSONObject("album")
            val albId = albObj?.optLong("id", 0L) ?: 0L
            val albSize = albObj?.optInt("size", 0) ?: 0
            val albTitle = albObj?.optString("name").orEmpty().ifBlank { "NetEase Archive" }
            val cover = upgradeNetEaseArt(albObj?.optString("picUrl").orEmpty())
            val durSec = (s.optLong("duration", 0L) / 1000L).coerceAtLeast(0L)
            // Also promote standalone NetEase singles & OST singles discovered via song search into singlesOut!
            if (albId > 0L && albSize in 1..3 && seenAlbumIds.add(albId)) {
                val pubMs = albObj?.optLong("publishTime", 0L) ?: 0L
                val iso = if (pubMs > 0L) epochMsToIsoDate(pubMs) else ""
                singlesOut.add(
                    YtAlbumItem(
                        browseId = "ne_alb_$albId",
                        title = albTitle,
                        artist = matchedName,
                        year = iso.take(4),
                        thumbnailUrl = cover,
                        trackCountHint = albSize,
                        releaseType = "Single",
                        releaseDateIso = iso
                    )
                )
            }
            val artistsArr = s.optJSONArray("artists")
            val artistCredit = buildString {
                if (artistsArr != null) {
                    for (k in 0 until artistsArr.length()) {
                        val an = artistsArr.optJSONObject(k)?.optString("name").orEmpty().trim()
                        if (an.isNotBlank()) {
                            if (isNotEmpty()) append(", ")
                            append(an)
                        }
                    }
                }
            }.ifBlank { matchedName }
            tracksOut.add(
                YtMusicItem(
                    videoId = "search_ne_$sid",
                    title = title,
                    artist = artistCredit,
                    album = albTitle,
                    durationSec = durSec,
                    thumbnailUrl = cover,
                    isVideo = false
                )
            )
        }

        val topJson = httpGetJson("https://music.163.com/api/artists/$matchedId", 4500, netEaseHeaders)
        topJson?.optJSONArray("hotSongs")?.let { hotSongs ->
            for (i in 0 until minOf(hotSongs.length(), 60)) {
                hotSongs.optJSONObject(i)?.let { addNetEaseSongObj(it) }
            }
        }
        if (tracksOut.size < 25) {
            httpGetJson(
                "https://music.163.com/api/search/get?s=${enc(artistName)}&type=1&limit=60",
                4500,
                netEaseHeaders
            )?.optJSONObject("result")?.optJSONArray("songs")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val s = arr.optJSONObject(i) ?: continue
                    val artistsArr = s.optJSONArray("artists")
                    var exact = false
                    if (artistsArr != null) {
                        for (k in 0 until artistsArr.length()) {
                            val ao = artistsArr.optJSONObject(k) ?: continue
                            if (ao.optLong("id", 0L) == matchedId || normalize(ao.optString("name")) in matchedAliases) {
                                exact = true
                                break
                            }
                        }
                    }
                    if (exact) addNetEaseSongObj(s)
                }
            }
        }

        // Cross-verify against seedReleaseTitles for non-C-Pop artists so a Chinese namesake never contaminates a Western artist
        if (!isCpopSpecial && seedReleaseTitles.isNotEmpty()) {
            val neTitles = (albumsOut + singlesOut).map { it.title } + tracksOut.map { it.title }
            if (!hasSeedOverlap(neTitles, seedReleaseTitles)) {
                return Triple(emptyList(), emptyList(), emptyList())
            }
        }
        return Triple(albumsOut, singlesOut, tracksOut)
    }

    private fun searchNetEaseAlbumsAndSongs(query: String): Pair<List<YtAlbumItem>, List<YtMusicItem>> {
        val albums = mutableListOf<YtAlbumItem>()
        val tracks = mutableListOf<YtMusicItem>()

        httpGetJson("https://music.163.com/api/search/get?s=${enc(query)}&type=10&limit=10", 4000, netEaseHeaders)
            ?.optJSONObject("result")?.optJSONArray("albums")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optLong("id", 0L)
                    val title = obj.optString("name").trim()
                    val artist = obj.optJSONObject("artist")?.optString("name").orEmpty().trim()
                    if (id <= 0L || title.isBlank()) continue
                    val size = obj.optInt("size", 0)
                    val pubMs = obj.optLong("publishTime", 0L)
                    val iso = if (pubMs > 0L) epochMsToIsoDate(pubMs) else ""
                    albums.add(
                        YtAlbumItem(
                            browseId = "ne_alb_$id",
                            title = title,
                            artist = artist.ifBlank { query },
                            year = iso.take(4),
                            thumbnailUrl = upgradeNetEaseArt(obj.optString("picUrl")),
                            trackCountHint = size,
                            releaseType = if (size >= 7) "Album" else if (size in 4..6) "EP" else "Single",
                            releaseDateIso = iso
                        )
                    )
                }
            }

        httpGetJson("https://music.163.com/api/search/get?s=${enc(query)}&type=1&limit=12", 4000, netEaseHeaders)
            ?.optJSONObject("result")?.optJSONArray("songs")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val s = arr.optJSONObject(i) ?: continue
                    val sid = s.optLong("id", 0L)
                    val title = s.optString("name").trim()
                    if (sid <= 0L || title.isBlank()) continue
                    val albObj = s.optJSONObject("album")
                    val artistsArr = s.optJSONArray("artists")
                    val artistCredit = artistsArr?.optJSONObject(0)?.optString("name").orEmpty().ifBlank { query }
                    tracks.add(
                        YtMusicItem(
                            videoId = "search_ne_$sid",
                            title = title,
                            artist = artistCredit,
                            album = albObj?.optString("name").orEmpty().ifBlank { "Chinese Archive" },
                            durationSec = (s.optLong("duration", 0L) / 1000L).coerceAtLeast(0L),
                            thumbnailUrl = upgradeNetEaseArt(albObj?.optString("picUrl").orEmpty()),
                            isVideo = false
                        )
                    )
                }
            }

        return albums to tracks
    }

    private fun fetchNetEaseAlbumTracks(albumId: String, album: YtAlbumItem): YtAlbumDetails? {
        val json = httpGetJson("https://music.163.com/api/album/$albumId", 5000, netEaseHeaders) ?: return null
        val albObj = json.optJSONObject("album") ?: return null
        val songsArr = albObj.optJSONArray("songs") ?: return null
        val cover = upgradeNetEaseArt(albObj.optString("picUrl").ifBlank { album.thumbnailUrl })
        val albName = albObj.optString("name").trim().ifBlank { album.title }
        val albArtist = albObj.optJSONObject("artist")?.optString("name").orEmpty().trim().ifBlank { album.artist }
        val desc = albObj.optString("description").trim()
        val pubMs = albObj.optLong("publishTime", 0L)
        val iso = if (pubMs > 0L) epochMsToIsoDate(pubMs) else album.releaseDateIso

        val tracks = mutableListOf<YtMusicItem>()
        for (i in 0 until songsArr.length()) {
            val s = songsArr.optJSONObject(i) ?: continue
            val sid = s.optLong("id", 0L)
            val title = s.optString("name").trim()
            if (title.isBlank()) continue
            val artistsArr = s.optJSONArray("artists")
            val credit = buildString {
                if (artistsArr != null) {
                    for (k in 0 until artistsArr.length()) {
                        val an = artistsArr.optJSONObject(k)?.optString("name").orEmpty().trim()
                        if (an.isNotBlank()) {
                            if (isNotEmpty()) append(", ")
                            append(an)
                        }
                    }
                }
            }.ifBlank { albArtist }
            tracks.add(
                YtMusicItem(
                    videoId = "search_ne_${if (sid > 0L) sid else "${albumId}_$i"}",
                    title = title,
                    artist = credit,
                    album = albName,
                    durationSec = (s.optLong("duration", 0L) / 1000L).coerceAtLeast(0L),
                    thumbnailUrl = cover,
                    isVideo = false
                )
            )
        }
        return YtAlbumDetails(
            album = album.copy(
                title = albName,
                artist = albArtist,
                thumbnailUrl = cover,
                year = iso.take(4).ifBlank { album.year },
                releaseDateIso = iso,
                trackCountHint = tracks.size
            ),
            tracks = tracks,
            musicVideos = emptyList(),
            description = BounzeAlbumTracklistCompleter.stripWikipediaAndWikiCrud(desc)
        )
    }

    // =============================================================================================
    // PROVIDER B: MUSICBRAINZ COMPLETE RELEASE GROUPS + COVER ART ARCHIVE (DELISTED / PROMO / JESC)
    // =============================================================================================

    private data class MbArtistResult(
        val albums: List<YtAlbumItem>,
        val singles: List<YtAlbumItem>,
        val archival: List<YtAlbumItem>,
        val aliases: Set<String>
    )

    private fun fetchMusicBrainzArtistDiscography(
        artistName: String,
        seedReleaseTitles: Set<String> = emptySet()
    ): MbArtistResult {
        val quotedName = "\"$artistName\""
        val searchUrl = "https://musicbrainz.org/ws/2/artist/?query=artist:${enc(quotedName)}&limit=6&fmt=json"
        val j = musicBrainzGetJson(searchUrl, 4800) ?: return MbArtistResult(emptyList(), emptyList(), emptyList(), emptySet())
        val artists = j.optJSONArray("artists") ?: return MbArtistResult(emptyList(), emptyList(), emptyList(), emptySet())
        val normTarget = normalize(artistName)
        val isArchivalSpecial = isCpopOrRegionalArchivalArtist(artistName)

        // Gather ALL exact normalized name candidates so namesake artists are properly disambiguated by release overlap!
        val exactCandidates = mutableListOf<Pair<JSONObject, Set<String>>>()
        for (i in 0 until artists.length()) {
            val a = artists.optJSONObject(i) ?: continue
            val n = a.optString("name").trim()
            val sn = a.optString("sort-name").trim()
            val candAliases = mutableListOf(n, sn)
            a.optJSONArray("aliases")?.let { arr ->
                for (k in 0 until arr.length()) {
                    candAliases.add(arr.optJSONObject(k)?.optString("name").orEmpty())
                }
            }
            if (candAliases.any { normalize(it) == normTarget }) {
                val aliasSet = candAliases.map { normalize(it) }.filter { it.isNotBlank() }.toSet()
                exactCandidates.add(a to aliasSet)
            }
        }
        if (exactCandidates.isEmpty()) return MbArtistResult(emptyList(), emptyList(), emptyList(), emptySet())

        // Evaluate candidates (up to 3) and ONLY pick the one whose release-groups actually match this artist's verified seeds!
        var bestResult: MbArtistResult? = null
        var bestOverlapCount = -1
        for ((candArtist, candAliasSet) in exactCandidates.take(3)) {
            val mbid = candArtist.optString("id").trim()
            if (mbid.isBlank()) continue
            val canonicalArtist = candArtist.optString("name").orEmpty().ifBlank { artistName }
            val rgJson = musicBrainzGetJson(
                "https://musicbrainz.org/ws/2/release-group?artist=$mbid&limit=100&fmt=json",
                5200
            ) ?: continue
            val groups = rgJson.optJSONArray("release-groups") ?: continue

            val albums = mutableListOf<YtAlbumItem>()
            val singles = mutableListOf<YtAlbumItem>()
            val archival = mutableListOf<YtAlbumItem>()
            val titles = mutableListOf<String>()

            for (i in 0 until groups.length()) {
                val rg = groups.optJSONObject(i) ?: continue
                val rgId = rg.optString("id").trim()
                val title = rg.optString("title").trim()
                if (rgId.isBlank() || title.isBlank()) continue
                titles.add(title)
                val primary = rg.optString("primary-type").trim()
                val secArr = rg.optJSONArray("secondary-types")
                val secondaryTypes = buildList {
                    if (secArr != null) {
                        for (k in 0 until secArr.length()) add(secArr.optString(k).lowercase(Locale.US))
                    }
                }
                val dateIso = rg.optString("first-release-date").trim()
                val year = dateIso.take(4)
                val coverUrl = "https://coverartarchive.org/release-group/$rgId/front-500"

                val isArchival = secondaryTypes.any {
                    it in setOf("compilation", "soundtrack", "live", "demo", "mixtape/street", "broadcast", "remix")
                } || primary.equals("Broadcast", ignoreCase = true) || primary.equals("Other", ignoreCase = true)

                val relType = when {
                    secondaryTypes.contains("demo") -> "Demo"
                    secondaryTypes.contains("live") -> "Live"
                    secondaryTypes.contains("soundtrack") -> "OST"
                    secondaryTypes.contains("compilation") -> "Compilation"
                    primary.equals("Album", ignoreCase = true) -> "Album"
                    primary.equals("EP", ignoreCase = true) -> "EP"
                    primary.equals("Single", ignoreCase = true) -> "Single"
                    else -> "Archive"
                }

                val item = YtAlbumItem(
                    browseId = "mb_rg_$rgId",
                    title = title,
                    artist = canonicalArtist,
                    year = year,
                    thumbnailUrl = coverUrl,
                    trackCountHint = if (relType == "Album") 10 else if (relType == "EP") 5 else 1,
                    releaseType = relType,
                    releaseDateIso = dateIso
                )
                when {
                    isArchival -> archival.add(item)
                    relType == "Album" -> albums.add(item)
                    else -> singles.add(item)
                }
            }

            val overlapCount = if (seedReleaseTitles.isEmpty()) {
                titles.size.coerceAtLeast(1)
            } else {
                titles.count { t -> hasSeedOverlap(listOf(t), seedReleaseTitles) }
            }
            if (seedReleaseTitles.isNotEmpty() && overlapCount == 0 && !(isArchivalSpecial && exactCandidates.size == 1)) {
                continue
            }
            if (overlapCount > bestOverlapCount) {
                bestOverlapCount = overlapCount
                bestResult = MbArtistResult(albums, singles, archival, candAliasSet)
                if (overlapCount >= 2) break
            }
        }
        return bestResult ?: MbArtistResult(emptyList(), emptyList(), emptyList(), emptySet())
    }

    private fun searchMusicBrainzReleaseGroups(query: String, limit: Int = 10): List<YtAlbumItem> {
        val url = "https://musicbrainz.org/ws/2/release-group/?query=${enc(query)}&limit=$limit&fmt=json"
        val j = musicBrainzGetJson(url, 4800) ?: return emptyList()
        val arr = j.optJSONArray("release-groups") ?: return emptyList()
        val out = mutableListOf<YtAlbumItem>()
        for (i in 0 until arr.length()) {
            val rg = arr.optJSONObject(i) ?: continue
            val score = rg.optInt("score", 0)
            if (score < 60 && i > 2) continue
            val rgId = rg.optString("id").trim()
            val title = rg.optString("title").trim()
            if (rgId.isBlank() || title.isBlank()) continue
            val credit = rg.optJSONArray("artist-credit")?.optJSONObject(0)?.optString("name")
                ?.ifBlank { rg.optJSONArray("artist-credit")?.optJSONObject(0)?.optJSONObject("artist")?.optString("name") }
                .orEmpty().ifBlank { "Various Artists" }
            val dateIso = rg.optString("first-release-date").trim()
            val primary = rg.optString("primary-type").trim().ifBlank { "Album" }
            out.add(
                YtAlbumItem(
                    browseId = "mb_rg_$rgId",
                    title = title,
                    artist = credit,
                    year = dateIso.take(4),
                    thumbnailUrl = "https://coverartarchive.org/release-group/$rgId/front-500",
                    trackCountHint = if (primary.equals("Single", true)) 1 else 12,
                    releaseType = primary,
                    releaseDateIso = dateIso
                )
            )
        }
        return out
    }

    private fun fetchMusicBrainzReleaseGroupTracks(rgMbid: String, album: YtAlbumItem): YtAlbumDetails? {
        val url = "https://musicbrainz.org/ws/2/release?release-group=$rgMbid&inc=recordings+artist-credits&limit=5&fmt=json"
        val j = musicBrainzGetJson(url, 5500) ?: return null
        val releases = j.optJSONArray("releases") ?: return null
        if (releases.length() == 0) return null

        // Pick the release with the highest track count (complete/deluxe edition)
        var bestRelease: JSONObject? = null
        var maxTracks = -1
        for (i in 0 until releases.length()) {
            val rel = releases.optJSONObject(i) ?: continue
            val media = rel.optJSONArray("media") ?: continue
            var count = 0
            for (m in 0 until media.length()) {
                count += media.optJSONObject(m)?.optJSONArray("tracks")?.length() ?: 0
            }
            if (count > maxTracks) {
                maxTracks = count
                bestRelease = rel
            }
        }
        val chosen = bestRelease ?: return null
        val relId = chosen.optString("id").trim()
        val relTitle = chosen.optString("title").trim().ifBlank { album.title }
        val relDate = chosen.optString("date").trim().ifBlank { album.releaseDateIso }
        val cover = if (relId.isNotBlank()) "https://coverartarchive.org/release/$relId/front-500" else album.thumbnailUrl

        val tracks = mutableListOf<YtMusicItem>()
        val media = chosen.optJSONArray("media")
        if (media != null) {
            for (m in 0 until media.length()) {
                val disc = media.optJSONObject(m) ?: continue
                val discTracks = disc.optJSONArray("tracks") ?: continue
                for (t in 0 until discTracks.length()) {
                    val tr = discTracks.optJSONObject(t) ?: continue
                    val rec = tr.optJSONObject("recording")
                    val title = tr.optString("title").trim().ifBlank { rec?.optString("title").orEmpty().trim() }
                    if (title.isBlank()) continue
                    val recId = rec?.optString("id").orEmpty().ifBlank { "${rgMbid}_${m}_$t" }
                    val durMs = tr.optLong("length", rec?.optLong("length", 0L) ?: 0L)
                    val creditArr = tr.optJSONArray("artist-credit") ?: rec?.optJSONArray("artist-credit")
                    val artistCredit = buildString {
                        if (creditArr != null) {
                            for (c in 0 until creditArr.length()) {
                                val co = creditArr.optJSONObject(c) ?: continue
                                append(co.optString("name").ifBlank { co.optJSONObject("artist")?.optString("name").orEmpty() })
                                append(co.optString("joinphrase"))
                            }
                        }
                    }.trim().ifBlank { album.artist }

                    tracks.add(
                        YtMusicItem(
                            videoId = "search_mb_${recId.take(18)}",
                            title = title,
                            artist = artistCredit,
                            album = relTitle,
                            durationSec = (durMs / 1000L).coerceAtLeast(0L),
                            thumbnailUrl = cover,
                            isVideo = false
                        )
                    )
                }
            }
        }
        return YtAlbumDetails(
            album = album.copy(
                title = relTitle,
                thumbnailUrl = cover,
                year = relDate.take(4).ifBlank { album.year },
                releaseDateIso = relDate,
                trackCountHint = tracks.size
            ),
            tracks = tracks,
            musicVideos = emptyList(),
            description = ""
        )
    }

    // =============================================================================================
    // PROVIDER C: REGIONAL ITUNES STOREFRONT HOPPING (CN / TW / HK / JP / KR / GB / SE / MT / IT)
    // =============================================================================================

    private suspend fun fetchDeezerArtistCompleteDiscography(
        artistName: String
    ): Pair<List<YtAlbumItem>, List<YtAlbumItem>> = withContext(Dispatchers.IO) {
        val albums = mutableListOf<YtAlbumItem>()
        val singles = mutableListOf<YtAlbumItem>()
        val normTarget = normalize(artistName)
        runCatching {
            val searchJson = httpGetJson("https://api.deezer.com/search/artist?q=${enc(artistName)}&limit=8", 3500) ?: return@runCatching
            val data = searchJson.optJSONArray("data") ?: return@runCatching
            var bestId = 0L
            for (i in 0 until data.length()) {
                val a = data.optJSONObject(i) ?: continue
                val n = normalize(a.optString("name"))
                if (n == normTarget || (normTarget.length >= 4 && (n.contains(normTarget) || normTarget.contains(n)))) {
                    bestId = a.optLong("id", 0L)
                    if (n == normTarget) break
                }
            }
            if (bestId <= 0L) return@runCatching
            val albJson = httpGetJson("https://api.deezer.com/artist/$bestId/albums?limit=100", 4200) ?: return@runCatching
            val rows = albJson.optJSONArray("data") ?: return@runCatching
            for (i in 0 until rows.length()) {
                val r = rows.optJSONObject(i) ?: continue
                val title = r.optString("title").trim()
                if (title.isBlank()) continue
                val recType = r.optString("record_type", "album").lowercase(Locale.ROOT)
                val cover = r.optString("cover_xl").ifBlank { r.optString("cover_big") }.ifBlank { r.optString("cover_medium") }
                val year = r.optString("release_date").take(4)
                val item = YtAlbumItem(
                    browseId = "dz_alb_${r.optLong("id")}",
                    title = title,
                    artist = artistName,
                    year = year,
                    thumbnailUrl = cover,
                    releaseType = when (recType) {
                        "single" -> "Single"
                        "ep" -> "EP"
                        "compile" -> "Compilation"
                        else -> "Album"
                    }
                )
                if (recType == "single" || recType == "ep") singles.add(item) else albums.add(item)
            }
        }
        albums to singles
    }

    private suspend fun fetchRegionalItunesArtistDiscography(
        artistName: String,
        seedReleaseTitles: Set<String>
    ): Pair<List<YtAlbumItem>, List<YtAlbumItem>> = coroutineScope {
        val normTarget = normalize(artistName)
        val storefronts = if (looksLikeCpopOrSurvival(artistName)) {
            listOf("cn", "tw", "hk", "jp", "sg", "us")
        } else if (looksLikeEurovisionOrContest(artistName)) {
            listOf("it", "gb", "se", "mt", "de", "nl", "fr", "es")
        } else {
            listOf("us", "gb", "ph", "kr", "jp", "cn", "de", "it")
        }

        val perCountry = storefronts.map { cc ->
            async(Dispatchers.IO) {
                val albums = mutableListOf<YtAlbumItem>()
                val singles = mutableListOf<YtAlbumItem>()
                val url = "https://itunes.apple.com/search?term=${enc(artistName)}&country=$cc&entity=album&limit=40"
                val j = httpGetJson(url, 3800) ?: return@async (albums to singles)
                val results = j.optJSONArray("results") ?: return@async (albums to singles)

                // Group strictly by exact normalized artist name + numeric iTunes artistId to prevent namesake pollution!
                val byArtistId = linkedMapOf<Long, MutableList<JSONObject>>()
                for (i in 0 until results.length()) {
                    val obj = results.optJSONObject(i) ?: continue
                    val an = obj.optString("artistName").trim()
                    val aid = obj.optLong("artistId", 0L)
                    if (aid <= 0L) continue
                    val normAn = normalize(an)
                    if (normAn == normTarget) {
                        byArtistId.getOrPut(aid) { mutableListOf() }.add(obj)
                    }
                }

                // STRICT entity-lock: when seedReleaseTitles exist, ONLY accept an iTunes artistId whose catalog overlaps!
                val isCpopCn = looksLikeCpopOrSurvival(artistName) && cc in setOf("cn", "tw", "hk")
                val scoredBuckets = byArtistId.values.map { list ->
                    val overlap = if (seedReleaseTitles.isEmpty()) 0 else list.count { o ->
                        val k = normalize(
                            o.optString("collectionName").replace(Regex("""\s*-\s*(Single|EP)$""", RegexOption.IGNORE_CASE), "")
                        )
                        k.length >= 2 && seedReleaseTitles.any { st ->
                            st == k || (st.length >= 4 && k.contains(st)) || (k.length >= 4 && st.contains(k))
                        }
                    }
                    list to overlap
                }
                val bestBucket = scoredBuckets
                    .filter { (_, overlap) -> seedReleaseTitles.isEmpty() || overlap >= 1 || isCpopCn }
                    .maxByOrNull { (list, overlap) -> overlap * 1000 + list.size }
                    ?.first
                    .orEmpty()

                for (obj in bestBucket) {
                    val cid = obj.optLong("collectionId", 0L)
                    val title = obj.optString("collectionName").trim()
                    if (cid <= 0L || title.isBlank()) continue
                    val count = obj.optInt("trackCount", 0)
                    val iso = obj.optString("releaseDate").take(10)
                    val art = upgradeItunesArt(obj.optString("artworkUrl100"))
                    val tLow = title.lowercase(Locale.US)
                    val relType = when {
                        count >= 7 -> "Album"
                        count in 4..6 || tLow.endsWith("- ep") -> "EP"
                        else -> "Single"
                    }
                    val item = YtAlbumItem(
                        browseId = "it_alb_${cc}_$cid",
                        title = title,
                        artist = obj.optString("artistName").trim().ifBlank { artistName },
                        year = iso.take(4),
                        thumbnailUrl = art,
                        trackCountHint = count,
                        releaseType = relType,
                        releaseDateIso = iso
                    )
                    if (relType == "Album") albums.add(item) else singles.add(item)
                }
                albums to singles
            }
        }.awaitAll()

        val allAlbums = perCountry.flatMap { it.first }
        val allSingles = perCountry.flatMap { it.second }
        allAlbums to allSingles
    }

    private suspend fun searchRegionalItunesAlbums(
        query: String,
        isChinese: Boolean,
        isContest: Boolean
    ): List<YtAlbumItem> = coroutineScope {
        val stores = when {
            isChinese -> listOf("cn", "tw", "hk", "sg")
            isContest -> listOf("mt", "gb", "se", "it", "nl", "de")
            else -> listOf("cn", "jp", "kr", "gb")
        }
        stores.map { cc ->
            async(Dispatchers.IO) {
                val out = mutableListOf<YtAlbumItem>()
                val j = httpGetJson("https://itunes.apple.com/search?term=${enc(query)}&country=$cc&entity=album&limit=8", 3500)
                    ?: return@async out
                val results = j.optJSONArray("results") ?: return@async out
                for (i in 0 until results.length()) {
                    val obj = results.optJSONObject(i) ?: continue
                    val cid = obj.optLong("collectionId", 0L)
                    val title = obj.optString("collectionName").trim()
                    if (cid <= 0L || title.isBlank()) continue
                    val count = obj.optInt("trackCount", 0)
                    val iso = obj.optString("releaseDate").take(10)
                    out.add(
                        YtAlbumItem(
                            browseId = "it_alb_${cc}_$cid",
                            title = title,
                            artist = obj.optString("artistName").trim().ifBlank { "Various Artists" },
                            year = iso.take(4),
                            thumbnailUrl = upgradeItunesArt(obj.optString("artworkUrl100")),
                            trackCountHint = count,
                            releaseType = if (count >= 7) "Album" else if (count in 4..6) "EP" else "Single",
                            releaseDateIso = iso
                        )
                    )
                }
                out
            }
        }.awaitAll().flatten()
    }

    private fun fetchRegionalItunesAlbumTracks(spec: String, album: YtAlbumItem): YtAlbumDetails? {
        val parts = spec.split("_", limit = 2)
        val cc = parts.getOrNull(0).orEmpty().ifBlank { "us" }
        val cid = parts.getOrNull(1).orEmpty().ifBlank { spec }
        val j = httpGetJson("https://itunes.apple.com/lookup?id=$cid&entity=song&country=$cc", 4500) ?: return null
        val results = j.optJSONArray("results") ?: return null
        var cover = album.thumbnailUrl
        var albTitle = album.title
        var albArtist = album.artist
        var iso = album.releaseDateIso
        val tracks = mutableListOf<YtMusicItem>()
        for (i in 0 until results.length()) {
            val obj = results.optJSONObject(i) ?: continue
            val wType = obj.optString("wrapperType")
            if (wType == "collection") {
                cover = upgradeItunesArt(obj.optString("artworkUrl100")).ifBlank { cover }
                albTitle = obj.optString("collectionName").trim().ifBlank { albTitle }
                albArtist = obj.optString("artistName").trim().ifBlank { albArtist }
                iso = obj.optString("releaseDate").take(10).ifBlank { iso }
            } else if (wType == "track") {
                val tid = obj.optLong("trackId", 0L)
                val title = obj.optString("trackName").trim()
                if (title.isBlank()) continue
                tracks.add(
                    YtMusicItem(
                        videoId = "search_it_${cc}_${if (tid > 0L) tid else i}",
                        title = title,
                        artist = obj.optString("artistName").trim().ifBlank { albArtist },
                        album = albTitle,
                        durationSec = (obj.optLong("trackTimeMillis", 0L) / 1000L).coerceAtLeast(0L),
                        thumbnailUrl = upgradeItunesArt(obj.optString("artworkUrl100")).ifBlank { cover },
                        isVideo = false
                    )
                )
            }
        }
        return YtAlbumDetails(
            album = album.copy(
                title = albTitle,
                artist = albArtist,
                thumbnailUrl = cover,
                year = iso.take(4).ifBlank { album.year },
                releaseDateIso = iso,
                trackCountHint = tracks.size
            ),
            tracks = tracks,
            musicVideos = emptyList(),
            description = ""
        )
    }

    // =============================================================================================
    // PROVIDER D: FANDOM MEDIAWIKI & WIKIPEDIA ARCHIVE (UNRELEASED, JESC, EUROVISION, R1SE, CPOP)
    // =============================================================================================

    private fun selectWikisForQuery(query: String): List<String> = buildList {
        if (looksLikeEurovisionOrContest(query)) {
            add("junioreurovision.fandom.com")
            add("eurovision.fandom.com")
        }
        if (looksLikeCpopOrSurvival(query)) {
            add("cpop.fandom.com")
        }
        add("en.wikipedia.org")
        if (!looksLikeCpopOrSurvival(query)) {
            add("kpop.fandom.com")
            add("cpop.fandom.com")
        }
    }.distinct()

    private fun wikiApiBase(host: String): String =
        if (host == "en.wikipedia.org") "https://en.wikipedia.org/w/api.php"
        else "https://$host/api.php"

    private suspend fun fetchWikiDiscographyAndUnreleased(
        artistName: String,
        seedReleaseTitles: Set<String> = emptySet()
    ): Triple<List<YtAlbumItem>, List<YtAlbumItem>, List<YtMusicItem>> = coroutineScope {
        val albums = mutableListOf<YtAlbumItem>()
        val singles = mutableListOf<YtAlbumItem>()
        val unreleased = mutableListOf<YtMusicItem>()
        val normA = normalize(artistName)
        val isCpopOrContest = isCpopOrRegionalArchivalArtist(artistName)

        // 1. Wikipedia "List of unreleased songs recorded by <Artist>"
        val wpUnreleasedDef = async(Dispatchers.IO) {
            val tracks = mutableListOf<YtMusicItem>()
            val q = "List of unreleased songs recorded by $artistName"
            val search = httpGetJson(
                "https://en.wikipedia.org/w/api.php?action=query&list=search&srsearch=${enc(q)}&srlimit=2&format=json",
                3800
            )
            val hits = search?.optJSONObject("query")?.optJSONArray("search")
            if (hits != null && hits.length() > 0) {
                val pageTitle = hits.optJSONObject(0)?.optString("title").orEmpty()
                val normPage = normalize(pageTitle)
                if (pageTitle.contains("unreleased", ignoreCase = true) &&
                    (normPage.endsWith("by $normA") || normPage.contains("by $normA "))
                ) {
                    val rawWiki = fetchWikiRawWikitext("en.wikipedia.org", pageTitle)
                    if (rawWiki.isNotBlank()) {
                        extractQuotedSongTitlesFromWikitext(rawWiki, maxItems = 45).forEachIndexed { idx, songTitle ->
                            tracks.add(
                                YtMusicItem(
                                    videoId = "search_unrel_${normA.hashCode()}_$idx",
                                    title = songTitle,
                                    artist = artistName,
                                    album = "Unreleased & Vault",
                                    durationSec = 0L,
                                    thumbnailUrl = "",
                                    isVideo = false
                                )
                            )
                        }
                    }
                }
            }
            tracks
        }

        // 2. Fandom C-Pop / K-Pop / JESC / Eurovision discography, promotional singles, OSTs & unreleased pages
        // Strictly verify exact wiki page title match + catalog overlap so unrelated namesake wiki pages never leak in!
        val fandomDef = async(Dispatchers.IO) {
            val foundAlbums = mutableListOf<YtAlbumItem>()
            val foundSingles = mutableListOf<YtAlbumItem>()
            val foundTracks = mutableListOf<YtMusicItem>()
            if (!isCpopOrContest && seedReleaseTitles.isNotEmpty()) {
                return@async Triple(foundAlbums, foundSingles, foundTracks)
            }
            val wikis = selectWikisForQuery(artistName).filterNot { it == "en.wikipedia.org" }.take(2)
            for (host in wikis) {
                val api = wikiApiBase(host)
                val j = httpGetJson("$api?action=query&list=search&srsearch=${enc(artistName)}&srlimit=3&format=json", 3800)
                    ?: continue
                val hits = j.optJSONObject("query")?.optJSONArray("search") ?: continue
                for (i in 0 until hits.length()) {
                    val pTitle = hits.optJSONObject(i)?.optString("title").orEmpty()
                    if (pTitle.isBlank()) continue
                    val normTitle = normalize(pTitle)
                    val exactPageMatch = normTitle == normA ||
                        normTitle == "$normA discography" ||
                        pTitle.startsWith("$artistName (", ignoreCase = true)
                    if (!exactPageMatch) continue
                    val raw = fetchWikiRawWikitext(host, pTitle)
                    if (raw.isBlank()) continue
                    val img = fetchWikiPageThumbnail(host, pTitle)
                    val (parsedAlbums, parsedSingles) = extractWikiAlbumAndSingleEntries(raw, artistName, host, pTitle, img)
                    val parsedTracks = extractQuotedSongTitlesFromWikitext(raw, maxItems = 30)
                    val candTitles = (parsedAlbums + parsedSingles).map { it.title } + parsedTracks
                    if (!isCpopOrContest && seedReleaseTitles.isNotEmpty() && !hasSeedOverlap(candTitles, seedReleaseTitles)) {
                        continue
                    }
                    foundAlbums.addAll(parsedAlbums)
                    foundSingles.addAll(parsedSingles)
                    parsedTracks.forEachIndexed { idx, tName ->
                        foundTracks.add(
                            YtMusicItem(
                                videoId = "search_wiki_${host.hashCode()}_${pTitle.hashCode()}_$idx",
                                title = tName,
                                artist = artistName,
                                album = pTitle,
                                durationSec = 0L,
                                thumbnailUrl = img,
                                isVideo = false
                            )
                        )
                    }
                    if (foundAlbums.isNotEmpty() || foundSingles.isNotEmpty() || foundTracks.isNotEmpty()) break
                }
            }
            Triple(foundAlbums, foundSingles, foundTracks)
        }

        unreleased.addAll(wpUnreleasedDef.await())
        val (fAlbums, fSingles, fTracks) = fandomDef.await()
        albums.addAll(fAlbums)
        singles.addAll(fSingles)
        unreleased.addAll(fTracks)
        Triple(albums, singles, unreleased)
    }

    private suspend fun searchWikiArchivalAlbumsAndSongs(query: String): Pair<List<YtAlbumItem>, List<YtMusicItem>> = coroutineScope {
        val hosts = selectWikisForQuery(query).take(3)
        val results = hosts.map { host ->
            async(Dispatchers.IO) {
                val albums = mutableListOf<YtAlbumItem>()
                val tracks = mutableListOf<YtMusicItem>()
                val api = wikiApiBase(host)
                val j = httpGetJson("$api?action=query&list=search&srsearch=${enc(query)}&srlimit=3&format=json", 3800)
                    ?: return@async (albums to tracks)
                val hits = j.optJSONObject("query")?.optJSONArray("search") ?: return@async (albums to tracks)
                for (i in 0 until hits.length()) {
                    val pTitle = hits.optJSONObject(i)?.optString("title").orEmpty()
                    if (pTitle.isBlank()) continue
                    val thumb = fetchWikiPageThumbnail(host, pTitle)
                    val yr = Regex("""\b(19|20)\d{2}\b""").find(pTitle)?.value.orEmpty()
                    val artistLabel = when {
                        pTitle.contains("Junior Eurovision", ignoreCase = true) -> "Junior Eurovision Song Contest"
                        pTitle.contains("Eurovision", ignoreCase = true) -> "Eurovision Song Contest"
                        else -> query
                    }
                    albums.add(
                        YtAlbumItem(
                            browseId = "wiki_alb_${host}|$pTitle",
                            title = pTitle,
                            artist = artistLabel,
                            year = yr,
                            thumbnailUrl = thumb,
                            trackCountHint = 16,
                            releaseType = if (looksLikeEurovisionOrContest(pTitle)) "Compilation" else "Archive",
                            releaseDateIso = if (yr.length == 4) "$yr-01-01" else ""
                        )
                    )
                }
                albums to tracks
            }
        }.awaitAll()
        results.flatMap { it.first } to results.flatMap { it.second }
    }

    private fun fetchWikiAlbumTracks(spec: String, album: YtAlbumItem): YtAlbumDetails? {
        val idx = spec.indexOf('|')
        if (idx <= 0) return null
        val host = spec.substring(0, idx)
        val pageTitle = spec.substring(idx + 1)
        val raw = fetchWikiRawWikitext(host, pageTitle)
        if (raw.isBlank()) return null

        val cover = album.thumbnailUrl.ifBlank { fetchWikiPageThumbnail(host, pageTitle) }
        val tracks = mutableListOf<YtMusicItem>()

        // 1. Eurovision / JESC participant table extractor (Country | Artist | Song | Language)
        if (looksLikeEurovisionOrContest(pageTitle) || raw.contains("Song", ignoreCase = true)) {
            val tableTracks = extractEurovisionTableTracks(raw, pageTitle, cover)
            tracks.addAll(tableTracks)
        }

        // 2. Standard Wikipedia / Fandom {{Track listing}} template extractor (`| title1 = ...`)
        if (tracks.isEmpty()) {
            val titleRegex = Regex("""\|\s*title(\d+)\s*=\s*([^\n|]+)""", RegexOption.IGNORE_CASE)
            val noteRegex = Regex("""\|\s*(?:extra|note|artist)(\d+)\s*=\s*([^\n|]+)""", RegexOption.IGNORE_CASE)
            val notesByIdx = noteRegex.findAll(raw).associate { m ->
                m.groupValues[1] to cleanWikiMarkup(m.groupValues[2])
            }
            titleRegex.findAll(raw).forEach { m ->
                val num = m.groupValues[1]
                val tName = cleanWikiMarkup(m.groupValues[2])
                if (tName.length >= 2) {
                    tracks.add(
                        YtMusicItem(
                            videoId = "search_wiki_${pageTitle.hashCode()}_$num",
                            title = tName,
                            artist = notesByIdx[num]?.takeIf { it.isNotBlank() && it.length < 60 } ?: album.artist,
                            album = album.title,
                            durationSec = 0L,
                            thumbnailUrl = cover,
                            isVideo = false
                        )
                    )
                }
            }
        }

        // 3. Numbered / bulleted quoted song list fallback (`# "Song Title"` or `* "Song Title"`)
        if (tracks.isEmpty()) {
            extractQuotedSongTitlesFromWikitext(raw, maxItems = 40).forEachIndexed { i, title ->
                tracks.add(
                    YtMusicItem(
                        videoId = "search_wiki_${pageTitle.hashCode()}_q$i",
                        title = title,
                        artist = album.artist,
                        album = album.title,
                        durationSec = 0L,
                        thumbnailUrl = cover,
                        isVideo = false
                    )
                )
            }
        }

        return YtAlbumDetails(
            album = album.copy(thumbnailUrl = cover, trackCountHint = tracks.size),
            tracks = tracks,
            musicVideos = emptyList(),
            description = ""
        )
    }

    private fun fetchWikiRawWikitext(host: String, pageTitle: String): String {
        val api = wikiApiBase(host)
        val url = "$api?action=query&prop=revisions&rvprop=content&rvslots=main&titles=${enc(pageTitle)}&redirects=1&format=json"
        val j = httpGetJson(url, 4500) ?: return ""
        val pages = j.optJSONObject("query")?.optJSONObject("pages") ?: return ""
        val keys = pages.keys()
        while (keys.hasNext()) {
            val p = pages.optJSONObject(keys.next()) ?: continue
            val revs = p.optJSONArray("revisions") ?: continue
            if (revs.length() > 0) {
                val r0 = revs.optJSONObject(0) ?: continue
                val main = r0.optJSONObject("slots")?.optJSONObject("main")?.optString("*")
                    ?: r0.optString("*")
                if (main.isNotBlank()) return main
            }
        }
        return ""
    }

    private fun fetchWikiPageThumbnail(host: String, pageTitle: String): String {
        val api = wikiApiBase(host)
        val url = "$api?action=query&prop=pageimages&piprop=original|thumbnail&pithumbsize=800&titles=${enc(pageTitle)}&redirects=1&format=json"
        val j = httpGetJson(url, 3200) ?: return ""
        val pages = j.optJSONObject("query")?.optJSONObject("pages") ?: return ""
        val keys = pages.keys()
        while (keys.hasNext()) {
            val p = pages.optJSONObject(keys.next()) ?: continue
            val orig = p.optJSONObject("original")?.optString("source").orEmpty()
            val thumb = p.optJSONObject("thumbnail")?.optString("source").orEmpty()
            if (orig.isNotBlank()) return orig
            if (thumb.isNotBlank()) return thumb
        }
        return ""
    }

    private fun cleanWikiMarkup(raw: String): String = raw
        .replace(Regex("""<ref[^>]*>.*?</ref>""", RegexOption.DOT_MATCHES_ALL), "")
        .replace(Regex("""<[^>]+>"""), "")
        // Unwrap {{lang|it|[[Tu primo grande amore]]|i=unset}} & {{transl|...}} BEFORE removing other templates!
        .replace(Regex("""\{\{(?:lang|transl)\|[^|}]+\|([^|}]+)(?:\|[^}]*)?\}\}""", RegexOption.IGNORE_CASE), "$1")
        .replace(Regex("""\[\[(?:[^|\]]+\|)?([^\]]+)\]\]"""), "$1")
        .replace(Regex("""\{\{[^}]+\}\}"""), "")
        .replace("'''", "")
        .replace("''", "")
        .replace("\"", "")
        .replace(Regex("""\s+"""), " ")
        .trim()

    private fun extractEurovisionTableTracks(
        wikitext: String,
        albumTitle: String,
        cover: String
    ): List<YtMusicItem> {
        val out = mutableListOf<YtMusicItem>()
        val seen = mutableSetOf<String>()
        // Match wiki table rows that have quoted song names alongside artist links
        val rows = wikitext.split("\n|-")
        for (row in rows) {
            if (!row.contains("\"")) continue
            val cells = row.lines()
                .map { it.trim() }
                .filter { it.startsWith("|") && !it.startsWith("|}") && !it.startsWith("|+") }
                .flatMap { line -> line.removePrefix("|").split("||") }
                .map { it.trim() }
            if (cells.size < 3) continue
            val songIdx = cells.indexOfFirst { c -> Regex("""["']([^"']{2,60})["']""").containsMatchIn(c) }
            if (songIdx <= 0) continue
            val songRaw = Regex("""["']([^"']{2,60})["']""").find(cells[songIdx])?.groupValues?.get(1).orEmpty()
            val songClean = cleanWikiMarkup(songRaw)
            if (songClean.length < 2 || songClean.equals("Song", ignoreCase = true)) continue
            val artistRaw = cells.getOrNull(songIdx - 1).orEmpty()
            val artistClean = cleanWikiMarkup(artistRaw).ifBlank { "Contest Artist" }
            if (artistClean.length > 70 || artistClean.all { it.isDigit() } || artistClean.contains("=")) continue
            val key = normalize("$artistClean|$songClean")
            if (seen.add(key)) {
                out.add(
                    YtMusicItem(
                        videoId = "search_esc_${key.hashCode()}",
                        title = songClean,
                        artist = artistClean,
                        album = albumTitle,
                        durationSec = 0L,
                        thumbnailUrl = cover,
                        isVideo = false
                    )
                )
            }
        }
        return out.take(45)
    }

    private fun extractQuotedSongTitlesFromWikitext(wikitext: String, maxItems: Int): List<String> {
        val out = mutableListOf<String>()
        val seen = mutableSetOf<String>()
        val rx = Regex("""^(?:[*#]|!|\|)\s*(?:''+)?["]([^"\n]{2,70})["]""", RegexOption.MULTILINE)
        for (m in rx.findAll(wikitext)) {
            val clean = cleanWikiMarkup(m.groupValues[1])
            if (clean.length in 2..68 &&
                !clean.contains("http", ignoreCase = true) &&
                !clean.equals("Title", ignoreCase = true) &&
                !clean.equals("Song", ignoreCase = true) &&
                seen.add(normalize(clean))
            ) {
                out.add(clean)
                if (out.size >= maxItems) break
            }
        }
        return out
    }

    private fun fetchWikiSingleDetails(spec: String, album: YtAlbumItem): YtAlbumDetails {
        val parts = spec.split('|', limit = 3)
        val host = parts.getOrNull(0).orEmpty()
        val targetPage = parts.getOrNull(1).orEmpty()
        val trackTitle = parts.getOrNull(2).orEmpty().ifBlank { album.title }
        val cover = album.thumbnailUrl.ifBlank {
            if (host.isNotBlank() && targetPage.isNotBlank()) fetchWikiPageThumbnail(host, targetPage) else ""
        }
        val singleTrack = YtMusicItem(
            videoId = "search_wiki_sng_${normalize("${album.artist}|$trackTitle").hashCode()}",
            title = trackTitle,
            artist = album.artist,
            album = album.title,
            durationSec = 0L,
            thumbnailUrl = cover,
            isVideo = false
        )
        return YtAlbumDetails(
            album = album.copy(thumbnailUrl = cover, trackCountHint = 1, releaseType = "Single"),
            tracks = listOf(singleTrack),
            musicVideos = emptyList(),
            description = ""
        )
    }

    private fun extractWikiAlbumAndSingleEntries(
        wikitext: String,
        artistName: String,
        host: String,
        parentPage: String,
        cover: String
    ): Pair<List<YtAlbumItem>, List<YtAlbumItem>> {
        val albumsOut = mutableListOf<YtAlbumItem>()
        val singlesOut = mutableListOf<YtAlbumItem>()
        val seenAlbums = mutableSetOf<String>()
        val seenSingles = mutableSetOf<String>()

        // Focus strictly on the Discography section so filmography/members aren't mixed in
        val discStart = wikitext.indexOf("== Discography ==", ignoreCase = true)
            .takeIf { it >= 0 } ?: wikitext.indexOf("==Discography==", ignoreCase = true)
        val sectionText = if (discStart >= 0) {
            val nextH2 = Regex("""\n==[^=]""").find(wikitext, startIndex = discStart + 15)?.range?.first ?: wikitext.length
            wikitext.substring(discStart, nextH2)
        } else wikitext

        val headingRx = Regex("""^={3,5}\s*([^=\n]+?)\s*={3,5}$""")
        val albumRx = Regex("""^\*\s*(?:''\[\[([^|\]]+)(?:\|([^\]]+))?\]\]''|\[\[([^|\]]+)\|''([^'\]]+)''\]\]|''([^'\n]{2,60})'')(?:\s*\{\{([^}]+)\}\})?(?:\s*\((\d{4})\))?""")
        val quotedSingleRx = Regex("""^\*\s*"(?:\[\[([^|\]]+)(?:\|([^\]]+))?\]\]|([^"\n]{2,60}))"(?:\s*\{\{([^}]+)\}\})?(?:\s*\((\d{4})\))?""")

        var currentSection = ""
        for (rawLine in sectionText.lines()) {
            val line = rawLine.trim()
            if (line.isBlank()) continue
            val hMatch = headingRx.find(line)
            if (hMatch != null) {
                currentSection = hMatch.groupValues[1].trim().lowercase(Locale.US)
                continue
            }
            val inSingleOrOstSection = currentSection.contains("single") ||
                currentSection.contains("ost") ||
                currentSection.contains("soundtrack") ||
                currentSection.contains("promotional") ||
                currentSection.contains("collaboration") ||
                currentSection.contains("digital")

            // 1. Quoted Single lines: `* "[[R.!.S.E]]" (2019)` or `* "[[Wukui|无愧]]" (2019)`
            val qs = quotedSingleRx.find(line)
            if (qs != null) {
                val linkedPage = qs.groupValues[1].trim()
                val display = qs.groupValues[2].ifBlank { qs.groupValues[1] }.ifBlank { qs.groupValues[3] }.trim()
                val year = qs.groupValues[5].trim()
                val cleanTitle = cleanWikiMarkup(display)
                if (cleanTitle.length >= 2 && seenSingles.add(normalize(cleanTitle))) {
                    val targetPage = linkedPage.ifBlank { parentPage }
                    singlesOut.add(
                        YtAlbumItem(
                            browseId = "wiki_sng_${host}|$targetPage|$cleanTitle",
                            title = cleanTitle,
                            artist = artistName,
                            year = year,
                            thumbnailUrl = cover,
                            trackCountHint = 1,
                            releaseType = "Single",
                            releaseDateIso = if (year.length == 4) "$year-01-01" else ""
                        )
                    )
                }
                continue
            }

            // 2. Italicized Album / EP / OST lines: `* [[Page|''Title'']] {{Small|("Song")}} (2019)`
            val am = albumRx.find(line)
            if (am != null) {
                val linkedPage = am.groupValues[1].ifBlank { am.groupValues[3] }.trim()
                val display = am.groupValues[2].ifBlank { am.groupValues[4] }.ifBlank { am.groupValues[1] }.ifBlank { am.groupValues[5] }.trim()
                val templateExtra = am.groupValues[6].trim()
                val year = am.groupValues[7].trim()
                val cleanTitle = cleanWikiMarkup(display)
                val targetPage = linkedPage.ifBlank { parentPage }

                // Extract quoted OST track inside `{{Small|("荣耀的战场")}}` directly as a playable OST Single!
                val ostSong = Regex("""["“]([^"”]{2,50})["”]""").find(templateExtra)?.groupValues?.get(1)?.let { cleanWikiMarkup(it) }.orEmpty()
                if (ostSong.length >= 2 && seenSingles.add(normalize(ostSong))) {
                    singlesOut.add(
                        YtAlbumItem(
                            browseId = "wiki_sng_${host}|$targetPage|$ostSong",
                            title = ostSong,
                            artist = artistName,
                            year = year,
                            thumbnailUrl = cover,
                            trackCountHint = 1,
                            releaseType = "Single",
                            releaseDateIso = if (year.length == 4) "$year-01-01" else ""
                        )
                    )
                }

                if (cleanTitle.length >= 2) {
                    if (inSingleOrOstSection && ostSong.isBlank()) {
                        if (seenSingles.add(normalize(cleanTitle))) {
                            singlesOut.add(
                                YtAlbumItem(
                                    browseId = "wiki_sng_${host}|$targetPage|$cleanTitle",
                                    title = cleanTitle,
                                    artist = artistName,
                                    year = year,
                                    thumbnailUrl = cover,
                                    trackCountHint = 1,
                                    releaseType = "Single",
                                    releaseDateIso = if (year.length == 4) "$year-01-01" else ""
                                )
                            )
                        }
                    } else if (!inSingleOrOstSection && seenAlbums.add(normalize(cleanTitle))) {
                        val isEp = currentSection.contains("mini") || currentSection.contains("ep")
                        albumsOut.add(
                            YtAlbumItem(
                                browseId = "wiki_alb_${host}|$targetPage",
                                title = cleanTitle,
                                artist = artistName,
                                year = year,
                                thumbnailUrl = cover,
                                trackCountHint = if (isEp) 5 else 8,
                                releaseType = if (isEp) "EP" else "Archive",
                                releaseDateIso = if (year.length == 4) "$year-01-01" else ""
                            )
                        )
                    }
                }
            }
        }
        return albumsOut.take(18) to singlesOut.take(28)
    }

    // =============================================================================================
    // PROVIDER E: WAYBACK MACHINE CDX API + RAW `id_` STOREFRONT RECOVERY (DELISTED ALBUMS)
    // =============================================================================================

    private fun searchWaybackDelistedStorefronts(query: String): List<YtAlbumItem> {
        val slug = query.lowercase(Locale.US)
            .replace(Regex("""[^a-z0-9]+"""), "-")
            .trim('-')
        if (slug.length < 4) return emptyList()
        val cdxUrl = "https://web.archive.org/cdx/search/cdx?url=music.apple.com/*$slug*&output=json&filter=statuscode:200&collapse=urlkey&limit=4"
        val arr = httpGetJsonArray(cdxUrl, 4000) ?: return emptyList()
        if (arr.length() <= 1) return emptyList()

        val out = mutableListOf<YtAlbumItem>()
        for (i in 1 until arr.length()) {
            val row = arr.optJSONArray(i) ?: continue
            val ts = row.optString(1).trim()
            val orig = row.optString(2).trim()
            if (ts.isBlank() || orig.isBlank()) continue
            val yr = Regex("""\b(19|20)\d{2}\b""").find(orig)?.value ?: ts.take(4)
            val titleGuess = orig.substringAfter("/album/", "")
                .substringBefore("/")
                .replace("-", " ")
                .split(" ")
                .joinToString(" ") { w -> w.replaceFirstChar { it.uppercaseChar() } }
                .ifBlank { "$query (Archived Edition)" }
            out.add(
                YtAlbumItem(
                    browseId = "wb_alb_${ts}|$orig",
                    title = titleGuess,
                    artist = "Wayback Archived Storefront",
                    year = yr,
                    thumbnailUrl = "",
                    trackCountHint = 12,
                    releaseType = "Archive",
                    releaseDateIso = if (yr.length == 4) "$yr-01-01" else ""
                )
            )
        }
        return out
    }

    private fun fetchWaybackAlbumTracks(spec: String, album: YtAlbumItem): YtAlbumDetails? {
        val idx = spec.indexOf('|')
        if (idx <= 0) return null
        val ts = spec.substring(0, idx)
        val origUrl = spec.substring(idx + 1)
        // Critical raw-fetch `id_` modifier so Wayback does not inject toolbar markup
        val rawHtml = httpGetText("https://web.archive.org/web/${ts}id_/$origUrl", 6000) ?: return null

        // Extract surviving persistent mzstatic.com cover URL from archived HTML
        val artMatch = Regex("""https://is\d-ssl\.mzstatic\.com/image/thumb/[^"'\s)]+/\d+x\d+bb\.[a-z]+""")
            .find(rawHtml)?.value.orEmpty()
        val cover = if (artMatch.isNotBlank()) upgradeItunesArt(artMatch) else album.thumbnailUrl

        val tracks = mutableListOf<YtMusicItem>()
        val seen = mutableSetOf<String>()

        // Parse JSON-LD MusicAlbum tracks if embedded in archived Apple Music page
        val ldRegex = Regex("""<script[^>]*type=["']application/ld\+json["'][^>]*>(.*?)</script>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        for (m in ldRegex.findAll(rawHtml)) {
            val block = runCatching { JSONObject(m.groupValues[1].trim()) }.getOrNull() ?: continue
            val trArr = block.optJSONArray("tracks") ?: block.optJSONObject("track")?.optJSONArray("itemListElement") ?: continue
            for (i in 0 until trArr.length()) {
                val tObj = trArr.optJSONObject(i) ?: continue
                val inner = tObj.optJSONObject("item") ?: tObj
                val tTitle = inner.optString("name").trim()
                if (tTitle.isBlank() || !seen.add(normalize(tTitle))) continue
                val tArtist = inner.optJSONObject("byArtist")?.optString("name").orEmpty().ifBlank { album.artist }
                tracks.add(
                    YtMusicItem(
                        videoId = "search_wb_${ts}_${i}",
                        title = tTitle,
                        artist = tArtist,
                        album = album.title,
                        durationSec = 0L,
                        thumbnailUrl = cover,
                        isVideo = false
                    )
                )
            }
        }

        return YtAlbumDetails(
            album = album.copy(thumbnailUrl = cover, trackCountHint = tracks.size),
            tracks = tracks,
            musicVideos = emptyList(),
            description = ""
        )
    }

    private fun epochMsToIsoDate(ms: Long): String = runCatching {
        val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
        cal.timeInMillis = ms
        String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(java.util.Calendar.YEAR),
            cal.get(java.util.Calendar.MONTH) + 1,
            cal.get(java.util.Calendar.DAY_OF_MONTH)
        )
    }.getOrDefault("")
}
