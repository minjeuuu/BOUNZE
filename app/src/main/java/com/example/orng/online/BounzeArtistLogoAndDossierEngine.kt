package com.example.orng.online

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

data class ArtistBrandingAssets(
    val artistName: String,
    val mbid: String? = null,
    val wikidataQid: String? = null,
    val officialLogoUrl: String? = null,
    val logoSource: String? = null,
    val authenticSignatureUrl: String? = null,
    val signatureSource: String? = null,
    val widescreenBackdropUrl: String? = null,
    val bannerUrl: String? = null
)

data class AlbumEditorialDossier(
    val albumTitle: String,
    val artistName: String,
    val description: String?,
    val sourceAttribution: String?,
    val originalFirstReleaseDate: String? = null,
    val editionReleaseYear: String? = null,
    val recordLabel: String? = null,
    val catalogOrUpc: String? = null,
    val copyrightLine: String? = null,
    val releaseType: String = "Album",
    val genres: List<String> = emptyList()
)

data class WaybackSnapshotEntry(
    val timestamp: String,
    val originalUrl: String,
    val rawIdUrl: String
)

private data class TimedCacheBox<T>(
    val payload: T?,
    val expiresAtMs: Long
)

object BounzeArtistLogoAndDossierEngine {

    private const val POSITIVE_TTL_MS = 30L * 24L * 60L * 60L * 1000L
    private const val NEGATIVE_TTL_MS = 7L * 24L * 60L * 60L * 1000L
    private const val USER_AGENT = "Bounze/1.1.0 (Android; https://github.com/minjeuuu/BOUNZE)"

    private val brandingCache = ConcurrentHashMap<String, TimedCacheBox<ArtistBrandingAssets>>()
    private val dossierCache = ConcurrentHashMap<String, TimedCacheBox<AlbumEditorialDossier>>()

    private val htmlTagRegex = Regex("""<[^>]+>""")
    private val wikiCitationRegex = Regex("""\[\d+]""")
    private val lastFmFooterRegex = Regex("""Read more on Last\.fm.*$""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val whitespaceRegex = Regex("""\s+""")
    private val persistentCdnRegex = Regex(
        """https?://(?:is\d+-ssl\.mzstatic\.com/image/thumb/[^\s"'<>]+|f4\.bcbits\.com/img/a\d+_\d+\.(?:jpg|png)|i\.scdn\.co/image/[A-Za-z0-9]+)""",
        RegexOption.IGNORE_CASE
    )

    suspend fun resolveArtistBranding(
        artistName: String,
        mbid: String? = null,
        wikidataQid: String? = null,
        fanartApiKey: String? = null
    ): ArtistBrandingAssets = withContext(Dispatchers.IO) {
        val key = "${artistName.lowercase().trim()}|${mbid.orEmpty()}|${wikidataQid.orEmpty()}"
        val now = System.currentTimeMillis()
        brandingCache[key]?.let { box ->
            if (now < box.expiresAtMs && box.payload != null) return@withContext box.payload
        }

        var logoUrl: String? = null
        var logoSource: String? = null
        var sigUrl: String? = null
        var sigSource: String? = null
        var backdropUrl: String? = null
        var bannerUrl: String? = null

        if (!mbid.isNullOrBlank() && !fanartApiKey.isNullOrBlank()) {
            val fanartJson = httpGet("https://webservice.fanart.tv/v3.2/music/$mbid?api_key=${enc(fanartApiKey)}")
            if (fanartJson != null) {
                runCatching {
                    val root = JSONObject(fanartJson)
                    val hdLogo = firstUrlFromArray(root.optJSONArray("hdmusiclogo"))
                        ?: firstUrlFromArray(root.optJSONArray("musiclogo"))
                    if (hdLogo != null && isTransparentAssetUrl(hdLogo)) {
                        logoUrl = hdLogo
                        logoSource = "Fanart.tv"
                    }
                    backdropUrl = firstUrlFromArray(root.optJSONArray("artistbackground"))
                    bannerUrl = firstUrlFromArray(root.optJSONArray("musicbanner"))
                }
            }
        }

        if (logoUrl == null || backdropUrl == null) {
            val adbUrl = if (!mbid.isNullOrBlank()) {
                "https://www.theaudiodb.com/api/v1/json/2/artist-mb.php?i=${enc(mbid)}"
            } else {
                "https://www.theaudiodb.com/api/v1/json/2/search.php?s=${enc(artistName)}"
            }
            val adbJson = httpGet(adbUrl)
            if (adbJson != null) {
                runCatching {
                    val artists = JSONObject(adbJson).optJSONArray("artists")
                    if (artists != null && artists.length() > 0) {
                        val first = artists.getJSONObject(0)
                        val adbLogo = first.optString("strArtistLogo").takeIf { it.startsWith("http") }
                        if (logoUrl == null && adbLogo != null && isTransparentAssetUrl(adbLogo)) {
                            logoUrl = adbLogo
                            logoSource = "TheAudioDB"
                        }
                        if (backdropUrl == null) {
                            backdropUrl = first.optString("strArtistFanart").takeIf { it.startsWith("http") }
                                ?: first.optString("strArtistWideThumb").takeIf { it.startsWith("http") }
                        }
                        if (bannerUrl == null) {
                            bannerUrl = first.optString("strArtistBanner").takeIf { it.startsWith("http") }
                        }
                    }
                }
            }
        }

        val resolvedQid = wikidataQid ?: findWikidataQidByName(artistName)
        if (!resolvedQid.isNullOrBlank()) {
            val entityJson = httpGet("https://www.wikidata.org/wiki/Special:EntityData/$resolvedQid.json")
            if (entityJson != null) {
                runCatching {
                    val entity = JSONObject(entityJson)
                        .optJSONObject("entities")
                        ?.optJSONObject(resolvedQid)
                    val claims = entity?.optJSONObject("claims")
                    if (logoUrl == null) {
                        val p154 = extractWikidataStringClaim(claims, "P154")
                        if (!p154.isNullOrBlank()) {
                            val resolved = resolveWikimediaCommonsFileUrl(p154)
                            if (resolved != null && isTransparentAssetUrl(resolved)) {
                                logoUrl = resolved
                                logoSource = "Wikidata"
                            }
                        }
                    }
                    val p109 = extractWikidataStringClaim(claims, "P109")
                    if (!p109.isNullOrBlank()) {
                        val resolvedSig = resolveWikimediaCommonsFileUrl(p109)
                        if (resolvedSig != null && isTransparentAssetUrl(resolvedSig)) {
                            sigUrl = resolvedSig
                            sigSource = "Wikidata"
                        }
                    }
                }
            }
        }

        val result = ArtistBrandingAssets(
            artistName = artistName,
            mbid = mbid,
            wikidataQid = resolvedQid,
            officialLogoUrl = logoUrl,
            logoSource = logoSource,
            authenticSignatureUrl = sigUrl,
            signatureSource = sigSource,
            widescreenBackdropUrl = backdropUrl,
            bannerUrl = bannerUrl
        )
        val ttl = if (logoUrl != null || sigUrl != null || backdropUrl != null) POSITIVE_TTL_MS else NEGATIVE_TTL_MS
        brandingCache[key] = TimedCacheBox(result, now + ttl)
        result
    }

    suspend fun resolveAlbumEditorialDossier(
        albumTitle: String,
        artistName: String,
        releaseGroupMbid: String? = null,
        languageCode: String = "en",
        localDescription: String? = null,
        lastFmApiKey: String? = null
    ): AlbumEditorialDossier = withContext(Dispatchers.IO) {
        val cleanLocal = localDescription?.let { sanitizeEditorialText(it) }?.takeIf { it.isNotBlank() }
        if (cleanLocal != null) {
            return@withContext AlbumEditorialDossier(
                albumTitle = albumTitle,
                artistName = artistName,
                description = cleanLocal,
                sourceAttribution = "Local Notes"
            )
        }

        val key = "${artistName.lowercase().trim()}|${albumTitle.lowercase().trim()}|$languageCode"
        val now = System.currentTimeMillis()
        dossierCache[key]?.let { box ->
            if (now < box.expiresAtMs && box.payload != null) return@withContext box.payload
        }

        var description: String? = null
        var source: String? = null
        var releaseYear: String? = null
        var label: String? = null
        var genres: List<String> = emptyList()

        val adbUrl = if (!releaseGroupMbid.isNullOrBlank()) {
            "https://www.theaudiodb.com/api/v1/json/2/album-mb.php?i=${enc(releaseGroupMbid)}"
        } else {
            "https://www.theaudiodb.com/api/v1/json/2/searchalbum.php?s=${enc(artistName)}&a=${enc(albumTitle)}"
        }
        httpGet(adbUrl)?.let { body ->
            runCatching {
                val albums = JSONObject(body).optJSONArray("album")
                if (albums != null && albums.length() > 0) {
                    val obj = albums.getJSONObject(0)
                    val localizedKey = when (languageCode.lowercase()) {
                        "es" -> "strDescriptionES"
                        "fr" -> "strDescriptionFR"
                        "pt" -> "strDescriptionPT"
                        "ja" -> "strDescriptionJP"
                        "zh" -> "strDescriptionCN"
                        else -> "strDescriptionEN"
                    }
                    val raw = obj.optString(localizedKey).ifBlank { obj.optString("strDescriptionEN") }
                    val clean = sanitizeEditorialText(raw)
                    if (clean.length >= 24) {
                        description = clean
                        source = "TheAudioDB"
                    }
                    releaseYear = obj.optString("intYearReleased").takeIf { it.isNotBlank() }
                    label = obj.optString("strLabel").takeIf { it.isNotBlank() }
                    val g = obj.optString("strGenre").takeIf { it.isNotBlank() }
                    if (g != null) genres = listOf(g)
                }
            }
        }

        if (description == null) {
            val wikiLang = languageCode.lowercase().take(2).ifBlank { "en" }
            val wikiTitle = enc("${albumTitle.trim()} (album)")
            val wikiJson = httpGet("https://$wikiLang.wikipedia.org/api/rest_v1/page/summary/$wikiTitle")
                ?: httpGet("https://$wikiLang.wikipedia.org/api/rest_v1/page/summary/${enc(albumTitle.trim())}")
            if (wikiJson != null) {
                runCatching {
                    val obj = JSONObject(wikiJson)
                    val extract = sanitizeEditorialText(obj.optString("extract"))
                    if (extract.length >= 30 && extract.contains(artistName, ignoreCase = true)) {
                        description = extract
                        source = "Wikipedia"
                    }
                }
            }
        }

        if (description == null && !lastFmApiKey.isNullOrBlank()) {
            val lfmUrl = "https://ws.audioscrobbler.com/2.0/?method=album.getinfo&api_key=${enc(lastFmApiKey)}&artist=${enc(artistName)}&album=${enc(albumTitle)}&format=json"
            httpGet(lfmUrl)?.let { body ->
                runCatching {
                    val summary = JSONObject(body)
                        .optJSONObject("album")
                        ?.optJSONObject("wiki")
                        ?.optString("summary")
                        .orEmpty()
                    val clean = sanitizeEditorialText(summary)
                    if (clean.length >= 24) {
                        description = clean
                        source = "Last.fm"
                    }
                }
            }
        }

        if (description == null && !releaseGroupMbid.isNullOrBlank()) {
            httpGet("https://critiquebrainz.org/ws/1/review/?entity_id=${enc(releaseGroupMbid)}&entity_type=release_group&limit=1")?.let { body ->
                runCatching {
                    val reviews = JSONObject(body).optJSONArray("reviews")
                    if (reviews != null && reviews.length() > 0) {
                        val text = sanitizeEditorialText(reviews.getJSONObject(0).optString("text"))
                        if (text.length >= 30) {
                            description = text
                            source = "CritiqueBrainz"
                        }
                    }
                }
            }
        }

        if (description == null) {
            val subdomain = when {
                artistName.contains("R1SE", ignoreCase = true) -> "cpop"
                albumTitle.contains("Junior Eurovision", ignoreCase = true) -> "junioreurovision"
                else -> "kpop"
            }
            val fandomText = queryFandomWikiExtract(subdomain, albumTitle)
            if (!fandomText.isNullOrBlank() && fandomText.length >= 24) {
                description = fandomText
                source = "Fandom Wiki"
            }
        }

        val dossier = AlbumEditorialDossier(
            albumTitle = albumTitle,
            artistName = artistName,
            description = description,
            sourceAttribution = source,
            originalFirstReleaseDate = releaseYear,
            recordLabel = label,
            genres = genres
        )
        val ttl = if (description != null) POSITIVE_TTL_MS else NEGATIVE_TTL_MS
        dossierCache[key] = TimedCacheBox(dossier, now + ttl)
        dossier
    }

    suspend fun fetchWaybackCdxSnapshots(targetUrlPrefix: String, limit: Int = 5): List<WaybackSnapshotEntry> =
        withContext(Dispatchers.IO) {
            val cdxUrl = "https://web.archive.org/cdx/search/cdx?url=${enc(targetUrlPrefix)}&output=json&filter=statuscode:200&collapse=digest&matchType=prefix&limit=$limit"
            val body = httpGet(cdxUrl) ?: return@withContext emptyList()
            runCatching {
                val arr = JSONArray(body)
                val out = mutableListOf<WaybackSnapshotEntry>()
                for (i in 1 until arr.length()) {
                    val row = arr.optJSONArray(i) ?: continue
                    if (row.length() < 3) continue
                    val ts = row.optString(1)
                    val orig = row.optString(2)
                    if (ts.isNotBlank() && orig.isNotBlank()) {
                        out.add(WaybackSnapshotEntry(ts, orig, "https://web.archive.org/web/${ts}id_/$orig"))
                    }
                }
                out
            }.getOrDefault(emptyList())
        }

    fun extractPersistentCdnArtUrls(archivedHtml: String): List<String> =
        persistentCdnRegex.findAll(archivedHtml)
            .map { it.value }
            .distinct()
            .toList()

    suspend fun queryFandomWikiExtract(subdomain: String, pageTitle: String): String? = withContext(Dispatchers.IO) {
        val url = "https://$subdomain.fandom.com/api.php?action=query&prop=extracts&exintro=1&explaintext=1&redirects=1&titles=${enc(pageTitle)}&format=json"
        val body = httpGet(url) ?: return@withContext null
        runCatching {
            val pages = JSONObject(body).optJSONObject("query")?.optJSONObject("pages") ?: return@runCatching null
            val keys = pages.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val page = pages.optJSONObject(k) ?: continue
                val extract = sanitizeEditorialText(page.optString("extract"))
                if (extract.isNotBlank()) return@runCatching extract
            }
            null
        }.getOrNull()
    }

    suspend fun fetchGoogleSheetTrackerRows(sheetId: String): List<List<String>> = withContext(Dispatchers.IO) {
        val url = "https://docs.google.com/spreadsheets/d/${enc(sheetId)}/gviz/tq?tqx=out:json"
        val raw = httpGet(url) ?: return@withContext emptyList()
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        if (start < 0 || end <= start) return@withContext emptyList()
        runCatching {
            val root = JSONObject(raw.substring(start, end + 1))
            val rows = root.optJSONObject("table")?.optJSONArray("rows") ?: return@runCatching emptyList()
            val parsed = mutableListOf<List<String>>()
            for (i in 0 until rows.length()) {
                val c = rows.optJSONObject(i)?.optJSONArray("c") ?: continue
                val rowValues = mutableListOf<String>()
                for (j in 0 until c.length()) {
                    val cell = c.optJSONObject(j)
                    rowValues.add(cell?.optString("v").orEmpty())
                }
                if (rowValues.any { it.isNotBlank() }) parsed.add(rowValues)
            }
            parsed
        }.getOrDefault(emptyList())
    }

    fun sanitizeEditorialText(raw: String): String {
        if (raw.isBlank()) return ""
        var text = htmlTagRegex.replace(raw, " ")
        text = wikiCitationRegex.replace(text, "")
        text = lastFmFooterRegex.replace(text, "")
        text = text.replace("\u2014", " - ")
        text = text.replace("&amp;", "&").replace("&quot;", "\"").replace("&#39;", "'").replace("&nbsp;", " ")
        return whitespaceRegex.replace(text, " ").trim()
    }

    fun clearExpiredCache() {
        val now = System.currentTimeMillis()
        brandingCache.entries.removeIf { now >= it.value.expiresAtMs }
        dossierCache.entries.removeIf { now >= it.value.expiresAtMs }
    }

    private fun isTransparentAssetUrl(url: String): Boolean {
        val lower = url.lowercase()
        return lower.endsWith(".png") || lower.endsWith(".svg") || lower.endsWith(".webp") ||
            lower.contains(".png?") || lower.contains(".svg?") || lower.contains(".webp?")
    }

    private fun firstUrlFromArray(arr: JSONArray?): String? {
        if (arr == null || arr.length() == 0) return null
        for (i in 0 until arr.length()) {
            val url = arr.optJSONObject(i)?.optString("url").orEmpty()
            if (url.startsWith("http")) return url
        }
        return null
    }

    private fun findWikidataQidByName(artistName: String): String? {
        val searchUrl = "https://www.wikidata.org/w/api.php?action=wbsearchentities&search=${enc(artistName)}&language=en&limit=3&format=json"
        val body = httpGet(searchUrl) ?: return null
        return runCatching {
            val results = JSONObject(body).optJSONArray("search") ?: return@runCatching null
            for (i in 0 until results.length()) {
                val item = results.getJSONObject(i)
                val desc = item.optString("description").lowercase()
                if (desc.contains("singer") || desc.contains("band") || desc.contains("group") ||
                    desc.contains("musician") || desc.contains("rapper") || desc.contains("artist")
                ) {
                    return@runCatching item.optString("id").takeIf { it.startsWith("Q") }
                }
            }
            if (results.length() > 0) results.getJSONObject(0).optString("id").takeIf { it.startsWith("Q") } else null
        }.getOrNull()
    }

    private fun extractWikidataStringClaim(claims: JSONObject?, property: String): String? {
        val arr = claims?.optJSONArray(property) ?: return null
        if (arr.length() == 0) return null
        return arr.optJSONObject(0)
            ?.optJSONObject("mainsnak")
            ?.optJSONObject("datavalue")
            ?.optString("value")
            ?.takeIf { it.isNotBlank() }
    }

    private fun resolveWikimediaCommonsFileUrl(filename: String): String? {
        val title = if (filename.startsWith("File:", ignoreCase = true)) filename else "File:$filename"
        val apiUrl = "https://commons.wikimedia.org/w/api.php?action=query&titles=${enc(title)}&prop=imageinfo&iiprop=url&format=json"
        val body = httpGet(apiUrl) ?: return null
        return runCatching {
            val pages = JSONObject(body).optJSONObject("query")?.optJSONObject("pages") ?: return@runCatching null
            val keys = pages.keys()
            while (keys.hasNext()) {
                val page = pages.optJSONObject(keys.next()) ?: continue
                val info = page.optJSONArray("imageinfo")
                if (info != null && info.length() > 0) {
                    val u = info.getJSONObject(0).optString("url")
                    if (u.startsWith("http")) return@runCatching u
                }
            }
            null
        }.getOrNull()
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun httpGet(urlStr: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7000
                readTimeout = 9000
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode in 200..299) {
                BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}
