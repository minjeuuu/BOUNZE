package com.example.orng.online

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.Normalizer
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class CanonicalDiscographyTrack(
    val trackNumber: Int,
    val title: String,
    val artist: String,
    val albumTitle: String,
    val durationSec: Long,
    val artworkUrl: String,
    val releaseYear: String,
    val sourceId: String
)

data class CanonicalDiscographyRelease(
    val releaseId: String,
    val title: String,
    val artist: String,
    val releaseType: String,
    val releaseYear: String,
    val artworkUrl: String,
    val trackCount: Int,
    val source: String
)

object BounzeCjkScriptNormalizer {

    private val tradToSimpMap: Map<Char, Char> = mapOf(
        '\u8AB0' to '\u8C01', '\u90FD' to '\u90FD', '\u5225' to '\u522B', '\u541D' to '\u541D',
        '\u55C7' to '\u556C', '\u64F2' to '\u63B7', '\u8072' to '\u58F0', '\u7206' to '\u7206',
        '\u88C2' to '\u88C2', '\u760B' to '\u75AF', '\u72C2' to '\u72C2', '\u60F3' to '\u60F3',
        '\u5152' to '\u513F', '\u7121' to '\u65E0', '\u98EF' to '\u996D', '\u8173' to '\u811A',
        '\u66C9' to '\u6653', '\u70BA' to '\u4E3A', '\u6211' to '\u6211', '\u5011' to '\u4EEC',
        '\u5275' to '\u521B', '\u500B' to '\u4E2A', '\u66DC' to '\u66DC', '\u5ABD' to '\u5988',
        '\u9583' to '\u95EA', '\u96FB' to '\u7535', '\u69AE' to '\u8363', '\u6230' to '\u6218',
        '\u5834' to '\u573A', '\u5947' to '\u5947', '\u8E5F' to '\u8FF9', '\u8A18' to '\u8BB0',
        '\u61B6' to '\u5FC6', '\u7D6E' to '\u7D6E', '\u8A9E' to '\u8BED', '\u8F1B' to '\u8F86',
        '\u589C' to '\u5760', '\u6416' to '\u6447', '\u9EDE' to '\u70B9', '\u7D42' to '\u7EC8',
        '\u611B' to '\u7231', '\u5922' to '\u68A6', '\u98A8' to '\u98CE', '\u96F2' to '\u4E91',
        '\u8207' to '\u4E0E', '\u6642' to '\u65F6', '\u9593' to '\u95F4', '\u958B' to '\u5F00',
        '\u95DC' to '\u5173', '\u5C0D' to '\u5BF9', '\u9019' to '\u8FD9', '\u8AAA' to '\u8BF4',
        '\u8B93' to '\u8BA9', '\u5F8C' to '\u540E', '\u4F86' to '\u6765', '\u904E' to '\u8FC7',
        '\u842C' to '\u4E07', '\u8B8A' to '\u53D8', '\u97FF' to '\u54CD', '\u5531' to '\u5531',
        '\u6B4C' to '\u6B4C', '\u6A02' to '\u4E50', '\u97F3' to '\u97F3', '\u7DC2' to '\u7F08',
        '\u65B7' to '\u65AD', '\u7A2E' to '\u79CD', '\u6A23' to '\u6837', '\u756B' to '\u753B',
        '\u5BEB' to '\u5199', '\u982D' to '\u5934', '\u773C' to '\u773C', '\u6DDA' to '\u6CEA',
        '\u6B61' to '\u6B22', '\u61C9' to '\u5E94', '\u8A72' to '\u8BE5', '\u9084' to '\u8FD8',
        '\u9060' to '\u8FDC', '\u9078' to '\u9009', '\u8D77' to '\u8D77', '\u570B' to '\u56FD',
        '\u754C' to '\u754C', '\u8F49' to '\u8F6C', '\u5C08' to '\u4E13', '\u8F2F' to '\u8F91',
        '\u539F' to '\u539F', '\u5287' to '\u5267', '\u7DB2' to '\u7F51', '\u8DEF' to '\u8DEF',
        '\u5718' to '\u56E2', '\u5F35' to '\u5F20', '\u544A' to '\u544A', '\u9650' to '\u9650'
    )

    private val diacriticsRx = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val nonWordRx = Regex("[^\\p{L}\\p{N}]+")

    fun toSimplified(input: String): String {
        if (input.isEmpty()) return input
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(tradToSimpMap[ch] ?: ch)
        }
        return sb.toString()
    }

    fun normalizeKey(input: String): String {
        val simp = toSimplified(input)
        val decomposed = Normalizer.normalize(simp, Normalizer.Form.NFKD)
        val stripped = diacriticsRx.replace(decomposed, "").lowercase(Locale.ROOT)
        return nonWordRx.replace(stripped, "")
    }
}

object BounzeCompleteDiscographyEngine {

    private const val UA = "Bounze/3.4 (Android; https://github.com/minjeuuu/BOUNZE)"
    private const val BROWSER_UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    private const val CACHE_TTL_MS = 30L * 60L * 1000L

    private val releaseCache = ConcurrentHashMap<String, Pair<Long, List<CanonicalDiscographyRelease>>>()
    private val tracklistCache = ConcurrentHashMap<String, Pair<Long, List<CanonicalDiscographyTrack>>>()

    private val editionSuffixRx = Regex(
        "\\s*[-\\(\\[]\\s*(ep|single|deluxe|special\\s+edition|expanded|remaster[^\\)\\]]*|instrumental|accompaniment|\u4F34\u594F|live)[\\)\\]]?\\s*$",
        RegexOption.IGNORE_CASE
    )

    fun isCompleteCatalogId(browseId: String): Boolean =
        browseId.startsWith("kg_alb_") ||
            browseId.startsWith("ne_alb_") ||
            browseId.startsWith("am_alb_") ||
            browseId.startsWith("mb_rg_")

    suspend fun fetchCompleteDiscography(artistName: String): List<CanonicalDiscographyRelease> =
        withContext(Dispatchers.IO) {
            val cleanArtist = artistName.trim()
            if (cleanArtist.isBlank()) return@withContext emptyList()
            val cacheKey = "v4_unine_r1se|" + BounzeCjkScriptNormalizer.normalizeKey(cleanArtist)
            val now = System.currentTimeMillis()
            releaseCache[cacheKey]?.let { (ts, cached) ->
                if (now - ts < CACHE_TTL_MS && cached.isNotEmpty()) return@withContext cached
            }

            val merged = coroutineScope {
                val kugouDef = async { runCatching { fetchKuGouDiscography(cleanArtist) }.getOrDefault(emptyList()) }
                val neteaseDef = async { runCatching { fetchNetEaseDiscography(cleanArtist) }.getOrDefault(emptyList()) }
                val appleDef = async { runCatching { fetchMultiRegionAppleDiscography(cleanArtist) }.getOrDefault(emptyList()) }
                val mbDef = async { runCatching { fetchMusicBrainzDiscography(cleanArtist) }.getOrDefault(emptyList()) }
                kugouDef.await() + neteaseDef.await() + appleDef.await() + mbDef.await()
            }

            val deduped = deduplicateReleases(merged)
                .sortedWith(
                    compareByDescending<CanonicalDiscographyRelease> { it.releaseYear.take(4).toIntOrNull() ?: 0 }
                        .thenByDescending { it.trackCount }
                )

            if (deduped.isNotEmpty()) {
                releaseCache[cacheKey] = now to deduped
            }
            deduped
        }

    suspend fun fetchReleaseTracks(
        releaseId: String,
        albumTitle: String,
        artistName: String,
        fallbackArtworkUrl: String = ""
    ): List<CanonicalDiscographyTrack> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        tracklistCache[releaseId]?.let { (ts, cached) ->
            if (now - ts < CACHE_TTL_MS && cached.isNotEmpty()) return@withContext cached
        }

        val tracks = when {
            releaseId.startsWith("kg_alb_") ->
                runCatching { fetchKuGouAlbumTracks(releaseId.removePrefix("kg_alb_"), albumTitle, artistName, fallbackArtworkUrl) }.getOrDefault(emptyList())
            releaseId.startsWith("ne_alb_") ->
                runCatching { fetchNetEaseAlbumTracks(releaseId.removePrefix("ne_alb_"), albumTitle, artistName, fallbackArtworkUrl) }.getOrDefault(emptyList())
            releaseId.startsWith("am_alb_") -> {
                val parts = releaseId.removePrefix("am_alb_").split("_", limit = 2)
                val country = parts.getOrNull(0).orEmpty().ifBlank { "cn" }
                val collId = parts.getOrNull(1).orEmpty()
                runCatching { fetchAppleAlbumTracks(collId, country, albumTitle, artistName, fallbackArtworkUrl) }.getOrDefault(emptyList())
            }
            releaseId.startsWith("mb_rg_") ->
                runCatching { fetchMusicBrainzReleaseGroupTracks(releaseId.removePrefix("mb_rg_"), albumTitle, artistName, fallbackArtworkUrl) }.getOrDefault(emptyList())
            else -> emptyList()
        }

        val cleanTracks = tracks.filterNot { isAccompanimentTrack(it.title) }
        val finalTracks = if (cleanTracks.isNotEmpty()) cleanTracks else tracks
        if (finalTracks.isNotEmpty()) {
            tracklistCache[releaseId] = now to finalTracks
        }
        finalTracks
    }

    fun isExactArtistMatch(requested: String, candidate: String): Boolean {
        val reqKey = BounzeCjkScriptNormalizer.normalizeKey(requested)
        val candKey = BounzeCjkScriptNormalizer.normalizeKey(candidate)
        if (reqKey.isBlank() || candKey.isBlank()) return false
        if (reqKey == candKey) return true
        val parts = candidate
            .split(Regex("\\s*(?:,|&|/|\\u3001|\\u00B7|\\u2022|\\bx\\b|\\bfeat\\.?\\b|\\bft\\.?\\b)\\s*", RegexOption.IGNORE_CASE))
            .map { BounzeCjkScriptNormalizer.normalizeKey(it) }
            .filter { it.isNotBlank() }
        return parts.any { it == reqKey }
    }

    private fun isAccompanimentTrack(title: String): Boolean {
        val lower = BounzeCjkScriptNormalizer.toSimplified(title).lowercase(Locale.ROOT)
        return lower.contains("\u4F34\u594F") ||
            lower.contains("(instrumental)") ||
            lower.contains("[instrumental]") ||
            lower.endsWith(" instrumental")
    }

    private fun deduplicateReleases(items: List<CanonicalDiscographyRelease>): List<CanonicalDiscographyRelease> {
        val byKey = linkedMapOf<String, CanonicalDiscographyRelease>()
        fun sourceArtPriority(rel: CanonicalDiscographyRelease): Int {
            val u = rel.artworkUrl.lowercase(Locale.ROOT)
            val isGoodArt = u.startsWith("http") && !u.contains("coverartarchive.org")
            return when {
                rel.source.startsWith("APPLE") && isGoodArt -> 100
                rel.source == "NETEASE" && isGoodArt -> 85
                rel.source == "KUGOU" && isGoodArt -> 75
                isGoodArt -> 65
                else -> 20
            }
        }
        for (rel in items) {
            val cleanBase = editionSuffixRx.replace(rel.title, "").trim()
            val normTitle = BounzeCjkScriptNormalizer.normalizeKey(cleanBase)
            if (normTitle.isBlank()) continue
            val isSingleBucket = rel.releaseType.equals("Single", ignoreCase = true)
            // Separate buckets for Single vs Album/EP so official Singles are NEVER eaten by Albums!
            val key = "$normTitle|${if (isSingleBucket) "S" else "A"}"
            val prev = byKey[key]
            if (prev == null) {
                byKey[key] = rel
            } else {
                val prevPrio = sourceArtPriority(prev)
                val curPrio = sourceArtPriority(rel)
                val bestArt = if (curPrio > prevPrio && rel.artworkUrl.startsWith("http")) rel.artworkUrl
                    else prev.artworkUrl.ifBlank { rel.artworkUrl }
                val bestYear = prev.releaseYear.ifBlank { rel.releaseYear }
                val bestCount = maxOf(prev.trackCount, rel.trackCount)
                val winner = if (curPrio > prevPrio) rel else prev
                byKey[key] = winner.copy(
                    artworkUrl = bestArt,
                    releaseYear = bestYear,
                    trackCount = bestCount
                )
            }
        }
        return byKey.values.toList()
    }

    private fun scoreReleaseQuality(r: CanonicalDiscographyRelease): Int {
        var s = 0
        if (r.artworkUrl.startsWith("http")) s += 30
        if (r.trackCount > 1) s += 20
        if (r.releaseYear.length >= 4) s += 10
        when (r.source) {
            "KUGOU" -> s += 28
            "NETEASE" -> s += 26
            "APPLE_MULTI" -> s += 22
            "MUSICBRAINZ" -> s += 15
        }
        return s
    }

    private fun fetchKuGouDiscography(artistName: String): List<CanonicalDiscographyRelease> {
        val headers = mapOf("User-Agent" to BROWSER_UA)
        val body = httpGet(
            "https://mobilecdn.kugou.com/api/v3/search/album?format=json&keyword=${enc(artistName)}&page=1&pagesize=40",
            headers
        ) ?: return emptyList()
        val info = JSONObject(body).optJSONObject("data")?.optJSONArray("info") ?: return emptyList()

        return buildList {
            for (i in 0 until info.length()) {
                val alb = info.optJSONObject(i) ?: continue
                val albId = alb.optLong("albumid", 0L)
                val title = alb.optString("albumname").trim()
                val singer = alb.optString("singername").trim()
                if (albId <= 0L || title.isBlank() || !isExactArtistMatch(artistName, singer)) continue
                val songCount = alb.optInt("songcount", 1).coerceAtLeast(1)
                val year = alb.optString("publishtime").take(4)
                val art = alb.optString("imgurl")
                    .replace("{size}", "800")
                    .replace("http://", "https://")
                val releaseType = when {
                    title.contains("EP", ignoreCase = true) || songCount in 2..7 -> "EP"
                    songCount == 1 -> "Single"
                    else -> "Album"
                }
                add(
                    CanonicalDiscographyRelease(
                        releaseId = "kg_alb_$albId",
                        title = title,
                        artist = singer,
                        releaseType = releaseType,
                        releaseYear = year,
                        artworkUrl = art,
                        trackCount = songCount,
                        source = "KUGOU"
                    )
                )
            }
        }
    }

    private fun fetchKuGouAlbumTracks(
        albumId: String,
        albumTitle: String,
        artistName: String,
        fallbackArtworkUrl: String
    ): List<CanonicalDiscographyTrack> {
        val headers = mapOf("User-Agent" to BROWSER_UA)
        val body = httpGet(
            "https://mobilecdn.kugou.com/api/v3/album/song?albumid=${enc(albumId)}&page=1&pagesize=60&version=9108",
            headers
        ) ?: return emptyList()
        val info = JSONObject(body).optJSONObject("data")?.optJSONArray("info") ?: return emptyList()

        return buildList {
            for (i in 0 until info.length()) {
                val s = info.optJSONObject(i) ?: continue
                val filename = s.optString("filename").trim()
                if (filename.isBlank()) continue
                val dashIdx = filename.indexOf(" - ")
                val trackArtist = if (dashIdx > 0) filename.substring(0, dashIdx).trim() else artistName
                val trackTitle = if (dashIdx > 0) filename.substring(dashIdx + 3).trim() else filename
                if (trackTitle.isBlank()) continue
                val hash = s.optString("hash").trim()
                val dur = s.optLong("duration", 0L).coerceAtLeast(0L)
                val sid = if (hash.isNotBlank()) "search_kg_${albumId}_$hash" else "search_kg_${albumId}_$i"
                add(
                    CanonicalDiscographyTrack(
                        trackNumber = size + 1,
                        title = trackTitle,
                        artist = trackArtist.ifBlank { artistName },
                        albumTitle = albumTitle,
                        durationSec = dur,
                        artworkUrl = fallbackArtworkUrl,
                        releaseYear = "",
                        sourceId = sid
                    )
                )
            }
        }
    }

    private fun fetchNetEaseDiscography(artistName: String): List<CanonicalDiscographyRelease> {
        val headers = mapOf("User-Agent" to BROWSER_UA, "Referer" to "https://music.163.com/")
        val body = httpGet("https://music.163.com/api/search/get/web?s=${enc(artistName)}&type=100&limit=10", headers)
            ?: return emptyList()
        val artists = JSONObject(body).optJSONObject("result")?.optJSONArray("artists") ?: return emptyList()

        var artistId = 0L
        var bestAlbumSize = -1
        for (i in 0 until artists.length()) {
            val a = artists.optJSONObject(i) ?: continue
            val name = a.optString("name").trim()
            if (!isExactArtistMatch(artistName, name)) continue
            val albSize = a.optInt("albumSize", 0)
            if (albSize > bestAlbumSize) {
                bestAlbumSize = albSize
                artistId = a.optLong("id", 0L)
            }
        }
        if (artistId <= 0L) return emptyList()

        val albBody = httpGet("https://music.163.com/api/artist/albums/$artistId?id=$artistId&offset=0&total=true&limit=60", headers)
            ?: return emptyList()
        val hotAlbums = JSONObject(albBody).optJSONArray("hotAlbums") ?: return emptyList()

        return buildList {
            for (i in 0 until hotAlbums.length()) {
                val alb = hotAlbums.optJSONObject(i) ?: continue
                val id = alb.optLong("id", 0L)
                val title = alb.optString("name").trim()
                if (id <= 0L || title.isBlank()) continue
                val primaryArtist = alb.optJSONObject("artist")?.optString("name")?.trim().orEmpty()
                val artistsArr = alb.optJSONArray("artists")
                val anyArtistMatches = isExactArtistMatch(artistName, primaryArtist) || (
                    artistsArr != null && (0 until artistsArr.length()).any { idx ->
                        isExactArtistMatch(artistName, artistsArr.optJSONObject(idx)?.optString("name").orEmpty())
                    }
                )
                if (!anyArtistMatches) continue
                val albArtist = if (isExactArtistMatch(artistName, primaryArtist)) primaryArtist else artistName
                val size = alb.optInt("size", 1).coerceAtLeast(1)
                val pubMs = alb.optLong("publishTime", 0L)
                val year = if (pubMs > 0L) {
                    Calendar.getInstance().apply { timeInMillis = pubMs }.get(Calendar.YEAR).toString()
                } else ""
                val art = alb.optString("picUrl").replace("http://", "https://")
                val rawType = alb.optString("type").lowercase(Locale.ROOT)
                val releaseType = when {
                    rawType.contains("ep") || size in 2..7 -> "EP"
                    rawType.contains("single") || size == 1 -> "Single"
                    else -> "Album"
                }
                add(
                    CanonicalDiscographyRelease(
                        releaseId = "ne_alb_$id",
                        title = title,
                        artist = albArtist,
                        releaseType = releaseType,
                        releaseYear = year,
                        artworkUrl = art,
                        trackCount = size,
                        source = "NETEASE"
                    )
                )
            }
        }
    }

    private fun fetchNetEaseAlbumTracks(
        albumId: String,
        albumTitle: String,
        artistName: String,
        fallbackArtworkUrl: String
    ): List<CanonicalDiscographyTrack> {
        val headers = mapOf("User-Agent" to BROWSER_UA, "Referer" to "https://music.163.com/")
        val body = httpGet("https://music.163.com/api/album/$albumId", headers) ?: return emptyList()
        val albObj = JSONObject(body).optJSONObject("album") ?: return emptyList()
        val songs = albObj.optJSONArray("songs") ?: return emptyList()
        val art = albObj.optString("picUrl").replace("http://", "https://").ifBlank { fallbackArtworkUrl }
        val pubMs = albObj.optLong("publishTime", 0L)
        val year = if (pubMs > 0L) {
            Calendar.getInstance().apply { timeInMillis = pubMs }.get(Calendar.YEAR).toString()
        } else ""

        return buildList {
            for (i in 0 until songs.length()) {
                val s = songs.optJSONObject(i) ?: continue
                val title = s.optString("name").trim()
                if (title.isBlank()) continue
                val sid = s.optLong("id", i.toLong())
                val durSec = (s.optLong("duration", 0L) / 1000L).coerceAtLeast(0L)
                val artistsArr = s.optJSONArray("artists")
                val songArtist = if (artistsArr != null && artistsArr.length() > 0) {
                    (0 until artistsArr.length()).mapNotNull { artistsArr.optJSONObject(it)?.optString("name")?.trim() }
                        .filter { it.isNotBlank() }
                        .joinToString(", ")
                } else artistName
                add(
                    CanonicalDiscographyTrack(
                        trackNumber = size + 1,
                        title = title,
                        artist = songArtist.ifBlank { artistName },
                        albumTitle = albObj.optString("name").ifBlank { albumTitle },
                        durationSec = durSec,
                        artworkUrl = art,
                        releaseYear = year,
                        sourceId = "search_ne_${albumId}_$sid"
                    )
                )
            }
        }
    }

    private fun fetchMultiRegionAppleDiscography(artistName: String): List<CanonicalDiscographyRelease> {
        val countries = listOf("cn", "hk", "tw", "jp", "kr", "us")
        val out = mutableListOf<CanonicalDiscographyRelease>()
        val seenIds = HashSet<String>()

        fun addCollectionIfValid(item: JSONObject, country: String) {
            val collId = item.optLong("collectionId", 0L)
            if (collId <= 0L || !seenIds.add(collId.toString())) return
            val collArtist = item.optString("artistName").trim()
            if (!isExactArtistMatch(artistName, collArtist)) return
            val title = item.optString("collectionName").trim()
            if (title.isBlank()) return
            val trackCount = item.optInt("trackCount", 1).coerceAtLeast(1)
            val year = item.optString("releaseDate").take(4)
            val art = item.optString("artworkUrl100")
                .replace("100x100bb", "1000x1000bb")
                .replace("100x100", "1000x1000")
            val releaseType = when {
                title.contains("- Single", ignoreCase = true) || trackCount <= 3 -> "Single"
                title.contains("- EP", ignoreCase = true) || trackCount in 4..6 -> "EP"
                else -> "Album"
            }
            out.add(
                CanonicalDiscographyRelease(
                    releaseId = "am_alb_${country}_$collId",
                    title = title.replace(Regex("\\s*-\\s*(EP|Single)$", RegexOption.IGNORE_CASE), "").trim(),
                    artist = collArtist,
                    releaseType = releaseType,
                    releaseYear = year,
                    artworkUrl = art,
                    trackCount = trackCount,
                    source = "APPLE_MULTI"
                )
            )
        }

        for (country in countries) {
            val searchBody = httpGet(
                "https://itunes.apple.com/search?term=${enc(artistName)}&entity=musicArtist&country=$country&limit=10"
            )
            if (searchBody != null) {
                val results = runCatching { JSONObject(searchBody).optJSONArray("results") }.getOrNull()
                if (results != null) {
                    val matchedIds = mutableListOf<Long>()
                    for (i in 0 until results.length()) {
                        val r = results.optJSONObject(i) ?: continue
                        val name = r.optString("artistName").trim()
                        val aid = r.optLong("artistId", 0L)
                        if (aid > 0L && isExactArtistMatch(artistName, name)) {
                            matchedIds.add(aid)
                            if (matchedIds.size >= 2) break
                        }
                    }
                    for (matchedArtistId in matchedIds) {
                        val lookupBody = httpGet(
                            "https://itunes.apple.com/lookup?id=$matchedArtistId&entity=album&country=$country&limit=200"
                        ) ?: continue
                        val items = runCatching { JSONObject(lookupBody).optJSONArray("results") }.getOrNull() ?: continue
                        for (i in 0 until items.length()) {
                            val item = items.optJSONObject(i) ?: continue
                            if (item.optString("wrapperType") != "collection") continue
                            addCollectionIfValid(item, country)
                        }
                    }
                }
            }

            if (country in setOf("cn", "hk", "us")) {
                val albSearch = httpGet(
                    "https://itunes.apple.com/search?term=${enc(artistName)}&entity=album&attribute=artistTerm&country=$country&limit=100"
                )
                if (albSearch != null) {
                    val results = runCatching { JSONObject(albSearch).optJSONArray("results") }.getOrNull()
                    if (results != null) {
                        for (i in 0 until results.length()) {
                            val item = results.optJSONObject(i) ?: continue
                            addCollectionIfValid(item, country)
                        }
                    }
                }
            }
        }
        return out
    }

    private fun fetchAppleAlbumTracks(
        collectionId: String,
        country: String,
        albumTitle: String,
        artistName: String,
        fallbackArtworkUrl: String
    ): List<CanonicalDiscographyTrack> {
        if (collectionId.isBlank()) return emptyList()
        val body = httpGet("https://itunes.apple.com/lookup?id=$collectionId&entity=song&country=$country&limit=80")
            ?: return emptyList()
        val results = JSONObject(body).optJSONArray("results") ?: return emptyList()
        return buildList {
            for (i in 0 until results.length()) {
                val r = results.optJSONObject(i) ?: continue
                if (r.optString("wrapperType") != "track") continue
                val title = r.optString("trackName").trim()
                if (title.isBlank()) continue
                val tid = r.optLong("trackId", i.toLong())
                val num = r.optInt("trackNumber", size + 1)
                val durSec = (r.optLong("trackTimeMillis", 0L) / 1000L).coerceAtLeast(0L)
                val art = r.optString("artworkUrl100")
                    .replace("100x100bb", "1000x1000bb")
                    .ifBlank { fallbackArtworkUrl }
                add(
                    CanonicalDiscographyTrack(
                        trackNumber = num,
                        title = title,
                        artist = r.optString("artistName").ifBlank { artistName },
                        albumTitle = r.optString("collectionName").ifBlank { albumTitle },
                        durationSec = durSec,
                        artworkUrl = art,
                        releaseYear = r.optString("releaseDate").take(4),
                        sourceId = "search_am_${collectionId}_$tid"
                    )
                )
            }
        }
    }

    private fun fetchMusicBrainzDiscography(artistName: String): List<CanonicalDiscographyRelease> {
        val headers = mapOf("User-Agent" to UA, "Accept" to "application/json")
        val searchBody = httpGet("https://musicbrainz.org/ws/2/artist/?query=artist:${enc("\"$artistName\"")}&fmt=json&limit=8", headers)
            ?: return emptyList()
        val artists = JSONObject(searchBody).optJSONArray("artists") ?: return emptyList()

        var bestMbid = ""
        var bestScore = -1
        for (i in 0 until artists.length()) {
            val a = artists.optJSONObject(i) ?: continue
            val name = a.optString("name").trim()
            if (!isExactArtistMatch(artistName, name)) continue
            var sc = a.optInt("score", 0)
            val type = a.optString("type").lowercase(Locale.ROOT)
            if (type == "group") sc += 25
            if (sc > bestScore) {
                bestScore = sc
                bestMbid = a.optString("id").trim()
            }
        }
        if (bestMbid.isBlank()) return emptyList()

        val rgBody = httpGet("https://musicbrainz.org/ws/2/release-group?artist=$bestMbid&fmt=json&limit=100", headers)
            ?: return emptyList()
        val rgs = JSONObject(rgBody).optJSONArray("release-groups") ?: return emptyList()

        return buildList {
            for (i in 0 until rgs.length()) {
                val rg = rgs.optJSONObject(i) ?: continue
                val rgId = rg.optString("id").trim()
                val title = rg.optString("title").trim()
                if (rgId.isBlank() || title.isBlank()) continue
                val pType = rg.optString("primary-type").ifBlank { "Album" }
                val year = rg.optString("first-release-date").take(4)
                val coverUrl = ""
                add(
                    CanonicalDiscographyRelease(
                        releaseId = "mb_rg_$rgId",
                        title = title,
                        artist = artistName,
                        releaseType = pType,
                        releaseYear = year,
                        artworkUrl = coverUrl,
                        trackCount = if (pType.equals("Single", ignoreCase = true)) 1 else 6,
                        source = "MUSICBRAINZ"
                    )
                )
            }
        }
    }

    private fun fetchMusicBrainzReleaseGroupTracks(
        rgId: String,
        albumTitle: String,
        artistName: String,
        fallbackArtworkUrl: String
    ): List<CanonicalDiscographyTrack> {
        val headers = mapOf("User-Agent" to UA, "Accept" to "application/json")
        val relListBody = httpGet("https://musicbrainz.org/ws/2/release?release-group=$rgId&inc=recordings&fmt=json&limit=5", headers)
            ?: return emptyList()
        val releases = JSONObject(relListBody).optJSONArray("releases") ?: return emptyList()

        var bestTracks = emptyList<CanonicalDiscographyTrack>()
        for (i in 0 until releases.length()) {
            val rel = releases.optJSONObject(i) ?: continue
            val mediaArr = rel.optJSONArray("media") ?: continue
            val year = rel.optString("date").take(4)
            val parsed = mutableListOf<CanonicalDiscographyTrack>()
            for (m in 0 until mediaArr.length()) {
                val tracksArr = mediaArr.optJSONObject(m)?.optJSONArray("tracks") ?: continue
                for (t in 0 until tracksArr.length()) {
                    val tr = tracksArr.optJSONObject(t) ?: continue
                    val title = tr.optString("title").trim()
                    if (title.isBlank()) continue
                    val durSec = (tr.optLong("length", 0L) / 1000L).coerceAtLeast(0L)
                    val tid = tr.optString("id").ifBlank { "${i}_${m}_$t" }
                    parsed.add(
                        CanonicalDiscographyTrack(
                            trackNumber = parsed.size + 1,
                            title = title,
                            artist = artistName,
                            albumTitle = albumTitle,
                            durationSec = durSec,
                            artworkUrl = fallbackArtworkUrl,
                            releaseYear = year,
                            sourceId = "search_mb_${rgId.take(8)}_${tid.hashCode()}"
                        )
                    )
                }
            }
            if (parsed.size > bestTracks.size) {
                bestTracks = parsed
            }
        }
        return bestTracks
    }

    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")

    private fun httpGet(urlStr: String, headers: Map<String, String> = mapOf("User-Agent" to BROWSER_UA)): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 7000
                readTimeout = 9000
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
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
}
