package com.music.bitchord.data.bounze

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

data class ArtistEditorialProfile(
    val artistName: String,
    val bio: String? = null,
    val primaryGenre: String? = null,
    val origin: String? = null,
    val formedYear: String? = null,
    val photoUrl: String? = null,
    val sourceName: String? = null,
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
    private const val NEGATIVE_TTL_MS = 24L * 60L * 60L * 1000L
    private const val BROWSER_UA = "Mozilla/5.0 (Macintosh; Intel Mac OS X 14_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Safari/605.1.15"
    private const val API_UA = "Bounze/1.1.0 (Android; https://github.com/minjeuuu/BOUNZE)"

    private val brandingCache = ConcurrentHashMap<String, TimedCacheBox<ArtistBrandingAssets>>()
    private val dossierCache = ConcurrentHashMap<String, TimedCacheBox<AlbumEditorialDossier>>()
    private val artistProfileCache = ConcurrentHashMap<String, TimedCacheBox<ArtistEditorialProfile>>()

    private val htmlTagRegex = Regex("<[^>]+>")
    private val wikiCitationRegex = Regex("\\[\\d+]")
    private val lastFmFooterRegex = Regex("Read more on Last\\.fm.*$", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val whitespaceRegex = Regex("\\s+")
    private val serializedServerDataRegex = Regex(
        "<script[^>]*id=[\"']serialized-server-data[\"'][^>]*>(.*?)</script>",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val directBrandLogoRegex = Regex(
        "\"(?:brandLogo|artistLogo|logoArtwork|wordmark|logo)\"\\s*:\\s*\\{[^}]{0,400}\"url\"\\s*:\\s*\"(https?:\\/\\/[^\"]+mzstatic\\.com[^\"]+)\"",
        RegexOption.IGNORE_CASE
    )
    private val persistentCdnRegex = Regex(
        "https?://(?:is\\d+-ssl\\.mzstatic\\.com/image/thumb/[^\\s\"'<>]+|f4\\.bcbits\\.com/img/a\\d+_\\d+\\.(?:jpg|png)|i\\.scdn\\.co/image/[A-Za-z0-9]+)",
        RegexOption.IGNORE_CASE
    )

    suspend fun resolveArtistBranding(
        artistName: String,
        mbid: String? = null,
        wikidataQid: String? = null,
        fanartApiKey: String? = null
    ): ArtistBrandingAssets = withContext(Dispatchers.IO) {
        val cleanName = artistName.trim()
        val key = "${cleanName.lowercase()}|${mbid.orEmpty()}|${wikidataQid.orEmpty()}"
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

        val appleResult = resolveAppleMusicArtistBrandAssets(cleanName)
        if (appleResult.first != null) {
            logoUrl = appleResult.first
            logoSource = "Apple Music"
        }
        if (appleResult.second != null) {
            backdropUrl = appleResult.second
        }

        if (logoUrl == null && !mbid.isNullOrBlank() && !fanartApiKey.isNullOrBlank()) {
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
                    if (backdropUrl == null) backdropUrl = firstUrlFromArray(root.optJSONArray("artistbackground"))
                    if (bannerUrl == null) bannerUrl = firstUrlFromArray(root.optJSONArray("musicbanner"))
                }
            }
        }

        if (logoUrl == null || backdropUrl == null) {
            val adbUrl = if (!mbid.isNullOrBlank()) {
                "https://www.theaudiodb.com/api/v1/json/2/artist-mb.php?i=${enc(mbid)}"
            } else {
                "https://www.theaudiodb.com/api/v1/json/2/search.php?s=${enc(cleanName)}"
            }
            httpGet(adbUrl)?.let { adbJson ->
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

        val resolvedQid = wikidataQid ?: findWikidataQidByName(cleanName)
        if (!resolvedQid.isNullOrBlank()) {
            httpGet("https://www.wikidata.org/wiki/Special:EntityData/$resolvedQid.json")?.let { entityJson ->
                runCatching {
                    val claims = JSONObject(entityJson)
                        .optJSONObject("entities")
                        ?.optJSONObject(resolvedQid)
                        ?.optJSONObject("claims")
                    if (logoUrl == null) {
                        val p154 = extractWikidataStringClaim(claims, "P154")
                        if (!p154.isNullOrBlank()) {
                            val resolved = resolveWikimediaCommonsFileUrl(p154)
                            val badEntityLogo = resolved?.lowercase()?.let { u -> u.contains("neuchatel") || u.contains("neuch%c3%a2tel") || u.contains("university") || u.contains("college") } == true
                            if (resolved != null && !badEntityLogo && isTransparentAssetUrl(resolved)) {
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
            artistName = cleanName,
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

    private fun resolveAppleMusicArtistBrandAssets(artistName: String): Pair<String?, String?> {
        val artistUrl = findAppleMusicArtistPageUrl(artistName) ?: return null to null
        val html = httpGet(artistUrl, useBrowserUa = true) ?: return null to null

        var foundLogo: String? = null
        var foundHero: String? = null

        val scriptMatch = serializedServerDataRegex.find(html)
        if (scriptMatch != null) {
            val jsonText = scriptMatch.groupValues[1].trim()
            runCatching {
                val root: Any = if (jsonText.startsWith("[")) JSONArray(jsonText) else JSONObject(jsonText)
                val collector = mutableMapOf<String, String>()
                scanAppleJsonForArtwork(root, collector)
                foundLogo = collector["brandLogo"]
                    ?: collector["artistLogo"]
                    ?: collector["logoArtwork"]
                    ?: collector["wordmark"]
                    ?: collector["logo"]
                foundHero = collector["bannerUber"]
                    ?: collector["centeredFullscreenBackground"]
                    ?: collector["storeFlowcase"]
            }
        }

        if (foundLogo == null) {
            directBrandLogoRegex.find(html)?.let { m ->
                val raw = m.groupValues[1].replace("\\/", "/")
                foundLogo = materializeAppleArtworkTemplate(raw, 1600, 800, forcePng = true)
            }
        }

        return foundLogo to foundHero
    }

    private fun findAppleMusicArtistPageUrl(artistName: String): String? {
        val storefronts = listOf("us", "gb", "ph", "jp", "kr")
        for (sf in storefronts) {
            val body = httpGet("https://itunes.apple.com/search?term=${enc(artistName)}&country=$sf&entity=musicArtist&limit=6")
                ?: continue
            val matched = runCatching {
                val results = JSONObject(body).optJSONArray("results") ?: return@runCatching null
                val targetNorm = artistName.lowercase().replace(Regex("[^a-z0-9]"), "")
                var fallbackLink: String? = null
                for (i in 0 until results.length()) {
                    val obj = results.getJSONObject(i)
                    val name = obj.optString("artistName")
                    val link = obj.optString("artistLinkUrl").substringBefore("?")
                    if (!link.startsWith("https://music.apple.com/")) continue
                    val norm = name.lowercase().replace(Regex("[^a-z0-9]"), "")
                    if (norm == targetNorm) return@runCatching link
                }
                fallbackLink
            }.getOrNull()
            if (matched != null) return matched
        }
        return null
    }

    private fun scanAppleJsonForArtwork(node: Any?, out: MutableMap<String, String>, depth: Int = 0) {
        if (node == null || depth > 18) return
        val logoKeys = setOf("brandLogo", "artistLogo", "logoArtwork", "wordmark", "logo")
        val heroKeys = setOf("bannerUber", "centeredFullscreenBackground", "storeFlowcase")
        when (node) {
            is JSONObject -> {
                val keys = node.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = node.opt(k)
                    if (k in logoKeys && !out.containsKey(k)) {
                        extractArtworkUrlFromNode(v, forcePng = true)?.let { out[k] = it }
                    } else if (k in heroKeys && !out.containsKey(k)) {
                        extractArtworkUrlFromNode(v, forcePng = false)?.let { out[k] = it }
                    }
                    if (v is JSONObject || v is JSONArray) {
                        scanAppleJsonForArtwork(v, out, depth + 1)
                    }
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    scanAppleJsonForArtwork(node.opt(i), out, depth + 1)
                }
            }
        }
    }

    private fun extractArtworkUrlFromNode(node: Any?, forcePng: Boolean): String? {
        if (node is String && node.contains("mzstatic.com")) {
            return materializeAppleArtworkTemplate(node, 1600, 800, forcePng)
        }
        if (node is JSONObject) {
            val rawUrl = node.optString("url").ifBlank { node.optString("template") }
            if (rawUrl.contains("mzstatic.com")) {
                val w = node.optInt("width", if (forcePng) 1200 else 2400).coerceIn(400, 2400)
                val h = node.optInt("height", if (forcePng) 800 else 1200).coerceIn(160, 2400)
                return materializeAppleArtworkTemplate(rawUrl, w, h, forcePng)
            }
            node.optJSONObject("artwork")?.let { nested ->
                return extractArtworkUrlFromNode(nested, forcePng)
            }
        }
        return null
    }

    private fun materializeAppleArtworkTemplate(template: String, w: Int, h: Int, forcePng: Boolean): String {
        var url = template.replace("\\/", "/").trim()
        url = url.replace("{w}", w.toString())
        url = url.replace("{h}", h.toString())
        url = url.replace("{f}", if (forcePng) "png" else "jpg")
        url = url.replace("{c}", if (forcePng) "sr" else "bb")
        if (forcePng && url.endsWith(".jpg", ignoreCase = true)) {
            url = url.substring(0, url.length - 4) + ".png"
        }
        return url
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
            return@withContext AlbumEditorialDossier(albumTitle, artistName, cleanLocal, "Local Notes")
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
                    obj.optString("strGenre").takeIf { it.isNotBlank() }?.let { genres = listOf(it) }
                }
            }
        }

        if (description == null) {
            val wikiLang = languageCode.lowercase().take(2).ifBlank { "en" }
            val wikiJson = httpGet("https://$wikiLang.wikipedia.org/api/rest_v1/page/summary/${enc("${albumTitle.trim()} (album)")}")
                ?: httpGet("https://$wikiLang.wikipedia.org/api/rest_v1/page/summary/${enc(albumTitle.trim())}")
            if (wikiJson != null) {
                runCatching {
                    val extract = sanitizeEditorialText(JSONObject(wikiJson).optString("extract"))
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
                    val clean = sanitizeEditorialText(
                        JSONObject(body).optJSONObject("album")?.optJSONObject("wiki")?.optString("summary").orEmpty()
                    )
                    if (clean.length >= 24) {
                        description = clean
                        source = "Last.fm"
                    }
                }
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
        persistentCdnRegex.findAll(archivedHtml).map { it.value }.distinct().toList()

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
        val body = httpGet("https://www.wikidata.org/w/api.php?action=wbsearchentities&search=${enc(artistName)}&language=en&limit=3&format=json")
            ?: return null
        return runCatching {
            val results = JSONObject(body).optJSONArray("search") ?: return@runCatching null
            for (i in 0 until results.length()) {
                val item = results.getJSONObject(i)
                val desc = item.optString("description").lowercase()
                if (desc.contains("singer") || desc.contains("band") || desc.contains("group") ||
                    desc.contains("musician") || desc.contains("artist")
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
        val body = httpGet("https://commons.wikimedia.org/w/api.php?action=query&titles=${enc(title)}&prop=imageinfo&iiprop=url&format=json")
            ?: return null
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

    /**
     * Fetches rich Apple-Music-style Artist Profile metadata (full biography,
     * primary genre, hometown/origin, formed year, and portrait photo fallback)
     * from Wikipedia REST, MusicBrainz, and iTunes Search with 30-day in-memory cache.
     */
    suspend fun fetchArtistEditorialProfile(artistName: String): ArtistEditorialProfile = withContext(Dispatchers.IO) {
        val cleanName = artistName.trim()
        val key = cleanName.lowercase()
        val now = System.currentTimeMillis()
        artistProfileCache[key]?.let { box ->
            if (now < box.expiresAtMs && box.payload != null) return@withContext box.payload
        }

        var bio: String? = null
        var genre: String? = null
        var origin: String? = null
        var formed: String? = null
        var photoUrl: String? = null
        var sourceName: String? = null

        // 1. iTunes Search API for primary genre
        runCatching {
            val itunesBody = httpGet("https://itunes.apple.com/search?term=${enc(cleanName)}&entity=musicArtist&limit=3")
            if (itunesBody != null) {
                val results = JSONObject(itunesBody).optJSONArray("results")
                if (results != null && results.length() > 0) {
                    val best = (0 until results.length())
                        .map { results.getJSONObject(it) }
                        .firstOrNull { it.optString("artistName").equals(cleanName, ignoreCase = true) }
                        ?: results.getJSONObject(0)
                    genre = best.optString("primaryGenreName").takeIf { it.isNotBlank() }
                }
            }
        }

        // 2. Wikipedia REST Summary for rich artist biography + portrait photo
        runCatching {
            val candidates = listOf(
                cleanName,
                "$cleanName (band)",
                "$cleanName (singer)",
                "$cleanName (musician)",
                "$cleanName (group)",
            )
            for (cand in candidates) {
                val slug = enc(cand.replace(' ', '_'))
                val wikiBody = httpGet("https://en.wikipedia.org/api/rest_v1/page/summary/$slug") ?: continue
                val obj = JSONObject(wikiBody)
                val extract = obj.optString("extract").trim()
                val desc = obj.optString("description").lowercase()
                val extractLow = extract.lowercase()
                val looksMusical = desc.contains("singer") || desc.contains("band") || desc.contains("group") ||
                    desc.contains("musician") || desc.contains("rapper") || desc.contains("artist") ||
                    desc.contains("duo") || desc.contains("composer") || desc.contains("vocalist") ||
                    extractLow.contains("album") || extractLow.contains("music") || extractLow.contains("singer") ||
                    extractLow.contains("band") || extractLow.contains("boy group") || extractLow.contains("girl group")
                if (extract.length >= 60 && looksMusical) {
                    bio = wikiCitationRegex.replace(extract, "").replace(whitespaceRegex, " ").trim()
                    photoUrl = obj.optJSONObject("originalimage")?.optString("source")?.takeIf { it.startsWith("http") }
                        ?: obj.optJSONObject("thumbnail")?.optString("source")?.takeIf { it.startsWith("http") }
                    sourceName = "Editorial Archive"
                    break
                }
            }
        }

        // 3. MusicBrainz Artist lookup for Origin / Country / Formed Year / Tags
        runCatching {
            val quotedArtist = enc("\"$cleanName\"")
            val mbBody = httpGet("https://musicbrainz.org/ws/2/artist/?query=artist:$quotedArtist&fmt=json&limit=3")
            if (mbBody != null) {
                val artists = JSONObject(mbBody).optJSONArray("artists")
                if (artists != null && artists.length() > 0) {
                    val best = (0 until artists.length())
                        .map { artists.getJSONObject(it) }
                        .firstOrNull { it.optString("name").equals(cleanName, ignoreCase = true) }
                        ?: artists.getJSONObject(0)
                    val beginArea = best.optJSONObject("begin-area")?.optString("name")?.takeIf { it.isNotBlank() }
                    val area = best.optJSONObject("area")?.optString("name")?.takeIf { it.isNotBlank() }
                    origin = listOfNotNull(beginArea, area).distinct().joinToString(", ").takeIf { it.isNotBlank() }
                    val beginDate = best.optJSONObject("life-span")?.optString("begin")?.takeIf { it.length >= 4 }
                    formed = beginDate?.take(4)
                    if (genre == null) {
                        val tags = best.optJSONArray("tags")
                        if (tags != null && tags.length() > 0) {
                            genre = tags.getJSONObject(0).optString("name")
                                .replaceFirstChar { it.uppercase() }
                                .takeIf { it.isNotBlank() }
                        }
                    }
                }
            }
        }

        val profile = ArtistEditorialProfile(
            artistName = cleanName,
            bio = bio,
            primaryGenre = genre,
            origin = origin,
            formedYear = formed,
            photoUrl = photoUrl,
            sourceName = sourceName,
        )
        artistProfileCache[key] = TimedCacheBox(profile, now + POSITIVE_TTL_MS)
        profile
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun httpGet(urlStr: String, useBrowserUa: Boolean = false): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 8000
                readTimeout = 10000
                setRequestProperty("User-Agent", if (useBrowserUa) BROWSER_UA else API_UA)
                setRequestProperty("Accept", if (useBrowserUa) "text/html,application/xhtml+xml" else "application/json")
                setRequestProperty("Accept-Language", "en-US,en;q=0.9")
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
