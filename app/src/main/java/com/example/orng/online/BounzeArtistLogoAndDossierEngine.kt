package com.example.orng.online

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
    private const val NEGATIVE_TTL_MS = 24L * 60L * 60L * 1000L
    private const val BROWSER_UA = "Mozilla/5.0 (Macintosh; Intel Mac OS X 14_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Safari/605.1.15"
    private const val API_UA = "Bounze/1.1.0 (Android; https://github.com/minjeuuu/BOUNZE)"

    private val brandingCache = ConcurrentHashMap<String, TimedCacheBox<ArtistBrandingAssets>>()
    private val dossierCache = ConcurrentHashMap<String, TimedCacheBox<AlbumEditorialDossier>>()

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
        val key = "v5_verified_wordmark_sig|${cleanName.lowercase()}|${mbid.orEmpty()}|${wikidataQid.orEmpty()}"
        val now = System.currentTimeMillis()
        brandingCache[key]?.let { box ->
            if (now < box.expiresAtMs && box.payload != null) return@withContext box.payload
        }

        // Run Logo, Apple Art, AudioDB/Wikidata, Regional Wiki Logos, and Velixir Artist Signature CONCURRENTLY
        // so both transparent artist logos AND handwritten signatures render immediately (< 2s) instead of waiting serially!
        coroutineScope {
            val velixirSigDef = async {
                runCatching {
                    withTimeoutOrNull(4_800L) {
                        BounzeNativeMusicSourceAddonsEngine.resolveArtistSignatureUrl(cleanName)
                    }
                }.getOrNull()
            }
            val liveAppleDef = async {
                runCatching {
                    withTimeoutOrNull(4_200L) {
                        BounzeAppleEditorialCatalog.artist(cleanName)
                    }
                }.getOrNull()
            }
            val directAppleDef = async {
                runCatching {
                    withTimeoutOrNull(5_200L) {
                        resolveAppleMusicArtistBrandAssets(cleanName)
                    }
                }.getOrNull() ?: (null to null)
            }
            val adbAndMbDef = async {
                runCatching {
                    withTimeoutOrNull(4_800L) {
                        var adbLogoOut: String? = null
                        var adbBackdropOut: String? = null
                        var adbBannerOut: String? = null
                        val resolvedMbid = mbid?.takeIf { it.isNotBlank() } ?: findMusicBrainzArtistMbid(cleanName)
                        val adbUrls = buildList {
                            if (!resolvedMbid.isNullOrBlank()) {
                                add("https://www.theaudiodb.com/api/v1/json/2/artist-mb.php?i=${enc(resolvedMbid)}")
                            }
                            add("https://www.theaudiodb.com/api/v1/json/2/search.php?s=${enc(cleanName)}")
                        }
                        for (adbUrl in adbUrls) {
                            if (adbLogoOut != null && adbBackdropOut != null) break
                            httpGet(adbUrl)?.let { adbJson ->
                                runCatching {
                                    val artists = JSONObject(adbJson).optJSONArray("artists")
                                    if (artists != null && artists.length() > 0) {
                                        val normClean = cleanName.lowercase().replace(Regex("[^\\p{L}\\p{N}]"), "")
                                        var matched: JSONObject? = null
                                        for (i in 0 until artists.length()) {
                                            val cand = artists.optJSONObject(i) ?: continue
                                            val candName = cand.optString("strArtist").lowercase().replace(Regex("[^\\p{L}\\p{N}]"), "")
                                            if (candName.isNotBlank() && candName == normClean) {
                                                matched = cand
                                                break
                                            }
                                        }
                                        val first = matched ?: JSONObject()
                                        val adbLogo = first.optString("strArtistLogo").takeIf { it.startsWith("http") }
                                        if (adbLogoOut == null && adbLogo != null && isTransparentAssetUrl(adbLogo)) {
                                            adbLogoOut = adbLogo
                                        }
                                        if (adbBackdropOut == null) {
                                            adbBackdropOut = first.optString("strArtistFanart").takeIf { it.startsWith("http") }
                                                ?: first.optString("strArtistWideThumb").takeIf { it.startsWith("http") }
                                        }
                                        if (adbBannerOut == null) {
                                            adbBannerOut = first.optString("strArtistBanner").takeIf { it.startsWith("http") }
                                        }
                                    }
                                }
                            }
                        }
                        Triple(adbLogoOut, adbBackdropOut, adbBannerOut)
                    }
                }.getOrNull() ?: Triple(null, null, null)
            }
            val wikidataDef = async {
                runCatching {
                    withTimeoutOrNull(4_500L) {
                        var wdLogo: String? = null
                        var wdSig: String? = null
                        val resolvedQid = wikidataQid ?: findWikidataQidByName(cleanName)
                        if (!resolvedQid.isNullOrBlank()) {
                            httpGet("https://www.wikidata.org/wiki/Special:EntityData/$resolvedQid.json")?.let { entityJson ->
                                runCatching {
                                    val claims = JSONObject(entityJson)
                                        .optJSONObject("entities")
                                        ?.optJSONObject(resolvedQid)
                                        ?.optJSONObject("claims")
                                    val p154 = extractWikidataStringClaim(claims, "P154")
                                    if (!p154.isNullOrBlank()) {
                                        val resolved = resolveWikimediaCommonsFileUrl(p154)
                                        val badEntityLogo = resolved?.lowercase()?.let { u ->
                                            listOf(
                                                "neuchatel", "neuch%c3%a2tel", "university", "college", "school",
                                                "institute", "municipality", "coat_of_arms", "flag_of_", "seal_of_",
                                                "church", "ministry", "records", "entertainment", "network", "television"
                                            ).any { b -> u.contains(b) }
                                        } == true
                                        if (resolved != null && !badEntityLogo && isTransparentAssetUrl(resolved)) {
                                            wdLogo = BounzeNativeMusicSourceAddonsEngine.toRenderableWikimediaPngUrl(resolved)
                                        }
                                    }
                                    val p109 = extractWikidataStringClaim(claims, "P109")
                                    if (!p109.isNullOrBlank()) {
                                        val resolvedSig = resolveWikimediaCommonsFileUrl(p109)
                                        if (resolvedSig != null && isTransparentAssetUrl(resolvedSig)) {
                                            wdSig = BounzeNativeMusicSourceAddonsEngine.toRenderableWikimediaPngUrl(resolvedSig)
                                        }
                                    }
                                }
                            }
                        }
                        Triple(resolvedQid, wdLogo, wdSig)
                    }
                }.getOrNull() ?: Triple(wikidataQid, null, null)
            }

            var logoUrl: String? = null
            var logoSource: String? = null
            var sigUrl: String? = null
            var sigSource: String? = null
            var backdropUrl: String? = null
            var bannerUrl: String? = null

            val liveAppleArtist = liveAppleDef.await()
            if (!liveAppleArtist?.logoUrl.isNullOrBlank()) {
                logoUrl = liveAppleArtist?.logoUrl
                logoSource = "Apple Music"
            }
            if (!liveAppleArtist?.heroUrl.isNullOrBlank()) {
                backdropUrl = liveAppleArtist?.heroUrl
            }

            val appleResult = directAppleDef.await()
            if (logoUrl == null && appleResult.first != null) {
                logoUrl = appleResult.first
                logoSource = "Apple Music"
            }
            if (backdropUrl == null && appleResult.second != null) {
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

            val (adbLogo, adbBackdrop, adbBanner) = adbAndMbDef.await()
            if (logoUrl == null && adbLogo != null) {
                logoUrl = adbLogo
                logoSource = "TheAudioDB"
            }
            if (backdropUrl == null && adbBackdrop != null) backdropUrl = adbBackdrop
            if (bannerUrl == null && adbBanner != null) bannerUrl = adbBanner

            val (resolvedQid, wdLogo, wdSig) = wikidataDef.await()
            if (logoUrl == null && wdLogo != null) {
                logoUrl = wdLogo
                logoSource = "Wikidata"
            }

            // Priority 1 for handwritten signatures: Velixir Artist Signature API, fallback to Wikidata P109
            velixirSigDef.await()?.let { vSig ->
                sigUrl = vSig
                sigSource = "Artist Signature API"
            }
            if (sigUrl == null && wdSig != null) {
                sigUrl = wdSig
                sigSource = "Wikidata"
            }

            // Verified regional/C-Pop transparent logo fallback + multi-wiki discovery when Apple/ADB/Wikidata lack a logo
            if (logoUrl == null) {
                BounzeExpandedArchivesAndBroadcastCatalog.verifiedRegionalArtistLogoUrl(cleanName)?.let { verifiedUrl ->
                    logoUrl = BounzeNativeMusicSourceAddonsEngine.toRenderableWikimediaPngUrl(verifiedUrl)
                    logoSource = "Verified Archive"
                }
            }
            if (logoUrl == null) {
                val wikiFallback = listOf(
                    async { runCatching { withTimeoutOrNull(3_200L) { findFandomTransparentArtistLogo(cleanName) } }.getOrNull()?.let { it to "Music Wiki" } },
                    async { runCatching { withTimeoutOrNull(3_200L) { findWikimediaCommonsDirectLogo(cleanName) } }.getOrNull()?.let { BounzeNativeMusicSourceAddonsEngine.toRenderableWikimediaPngUrl(it) to "Wikimedia Commons" } },
                    async { runCatching { withTimeoutOrNull(3_200L) { findNamuWikiArtistLogo(cleanName) } }.getOrNull()?.let { it to "Namuwiki" } },
                    async { runCatching { withTimeoutOrNull(3_200L) { findKprofilesArtistLogo(cleanName) } }.getOrNull()?.let { it to "Kprofiles" } }
                ).mapNotNull { it.await() }.firstOrNull()
                if (wikiFallback != null) {
                    logoUrl = wikiFallback.first
                    logoSource = wikiFallback.second
                }
            }

            val result = ArtistBrandingAssets(
                artistName = cleanName,
                mbid = mbid,
                wikidataQid = resolvedQid,
                officialLogoUrl = logoUrl?.let { BounzeNativeMusicSourceAddonsEngine.toRenderableWikimediaPngUrl(it) },
                logoSource = logoSource,
                authenticSignatureUrl = sigUrl?.let { BounzeNativeMusicSourceAddonsEngine.toRenderableWikimediaPngUrl(it) },
                signatureSource = sigSource,
                widescreenBackdropUrl = backdropUrl,
                bannerUrl = bannerUrl
            )
            val ttl = if (logoUrl != null || sigUrl != null || backdropUrl != null) POSITIVE_TTL_MS else NEGATIVE_TTL_MS
            brandingCache[key] = TimedCacheBox(result, now + ttl)
            result
        }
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
                // ReChord-exact Apple header extractor: finds `artistLogo.dictionary` with exact aspect ratio
                findAppleArtistHeaderNode(root)?.let { header ->
                    val logoDict = header.optJSONObject("artistLogo")?.optJSONObject("dictionary")
                    val lw = logoDict?.optInt("width") ?: 0
                    val lh = logoDict?.optInt("height") ?: 0
                    val rawLogoTpl = logoDict?.optString("url").orEmpty()
                    if (lw > 0 && lh > 0 && rawLogoTpl.contains("{w}")) {
                        val targetW = 1000
                        val targetH = ((targetW.toLong() * lh) / lw).toInt().coerceAtLeast(80)
                        foundLogo = rawLogoTpl
                            .replace("{w}", targetW.toString())
                            .replace("{h}", targetH.toString())
                            .replace("{c}", "bb")
                            .replace("{f}", "png")
                    }
                    val heroDict = (header.optJSONObject("artwork") ?: header.optJSONObject("colorBackdropArtwork"))
                        ?.optJSONObject("dictionary")
                    val hw = heroDict?.optInt("width") ?: 0
                    val hh = heroDict?.optInt("height") ?: 0
                    val rawHeroTpl = heroDict?.optString("url").orEmpty()
                    if (hw > 0 && hh > 0 && rawHeroTpl.contains("{w}")) {
                        val targetW = 1200
                        val targetH = ((targetW.toLong() * hh) / hw).toInt().coerceAtLeast(400)
                        foundHero = rawHeroTpl
                            .replace("{w}", targetW.toString())
                            .replace("{h}", targetH.toString())
                            .replace("{c}", "bb")
                            .replace("{f}", "jpg")
                    }
                }
                if (foundLogo == null || foundHero == null) {
                    val collector = mutableMapOf<String, String>()
                    scanAppleJsonForArtwork(root, collector)
                    if (foundLogo == null) {
                        foundLogo = collector["artistLogo"]
                            ?: collector["brandLogo"]
                            ?: collector["clearLogo"]
                            ?: collector["logoArtwork"]
                            ?: collector["titleLogo"]
                            ?: collector["wordmark"]
                    }
                    if (foundHero == null) {
                        foundHero = collector["bannerUber"]
                            ?: collector["centeredFullscreenBackground"]
                            ?: collector["storeFlowcase"]
                    }
                }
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

    private fun findAppleArtistHeaderNode(node: Any?): JSONObject? {
        when (node) {
            is JSONObject -> {
                if (node.has("artistLogo") && node.optJSONObject("artistLogo")?.optJSONObject("dictionary") != null) {
                    return node
                }
                val keys = node.keys()
                while (keys.hasNext()) {
                    findAppleArtistHeaderNode(node.opt(keys.next()))?.let { return it }
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    findAppleArtistHeaderNode(node.opt(i))?.let { return it }
                }
            }
        }
        return null
    }

    private fun findFandomTransparentArtistLogo(artistName: String): String? {
        val normArtist = artistName.lowercase().replace(Regex("[^\\p{L}\\p{N}]"), "")
        if (normArtist.length < 2) return null
        val blockedFragments = listOf(
            "site-logo", "wiki-wordmark", "fandom", "kprofiles", "favicon",
            "placeholder", "default", "icon_wiki", "commons-logo", "spotify",
            "youtube", "apple_music", "twitter", "instagram", "tiktok"
        )
        val hosts = listOf(
            "kpop.fandom.com",
            "cpop.fandom.com",
            "jpop.fandom.com",
            "music.fandom.com",
            "eurovision.fandom.com"
        )
        for (host in hosts) {
            val api = "https://$host/api.php?action=query&generator=search&gsrsearch=${enc("$artistName logo")}&gsrnamespace=6&gsrlimit=6&prop=imageinfo&iiprop=url|mime&format=json"
            val body = httpGet(api) ?: continue
            val found = runCatching {
                val pages = JSONObject(body).optJSONObject("query")?.optJSONObject("pages") ?: return@runCatching null
                val keys = pages.keys()
                while (keys.hasNext()) {
                    val page = pages.optJSONObject(keys.next()) ?: continue
                    val title = page.optString("title").lowercase()
                    if (!title.contains("logo") && !title.contains("wordmark")) continue
                    if (blockedFragments.any { title.contains(it) }) continue
                    val normTitle = title.replace(Regex("[^\\p{L}\\p{N}]"), "")
                    if (!normTitle.contains(normArtist)) continue
                    val info = page.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                    val mime = info.optString("mime").lowercase()
                    val url = info.optString("url").substringBefore("/revision/")
                    if (url.startsWith("http") && (mime.contains("png") || mime.contains("svg") || mime.contains("webp"))) {
                        return@runCatching url
                    }
                }
                null
            }.getOrNull()
            if (found != null) return found
        }
        return null
    }

    private fun findAppleMusicArtistPageUrl(artistName: String): String? {
        val storefronts = listOf("us", "gb", "cn", "tw", "hk", "jp", "kr", "ph")
        for (sf in storefronts) {
            val body = httpGet("https://itunes.apple.com/search?term=${enc(artistName)}&country=$sf&entity=musicArtist&limit=6")
                ?: continue
            val matched = runCatching {
                val results = JSONObject(body).optJSONArray("results") ?: return@runCatching null
                val targetNorm = artistName.lowercase().replace(Regex("[^\\p{L}\\p{N}]"), "")
                var fallbackLink: String? = null
                for (i in 0 until results.length()) {
                    val obj = results.getJSONObject(i)
                    val name = obj.optString("artistName")
                    val link = obj.optString("artistLinkUrl").substringBefore("?")
                    if (!link.startsWith("https://music.apple.com/")) continue
                    val norm = name.lowercase().replace(Regex("[^\\p{L}\\p{N}]"), "")
                    if (targetNorm.isNotBlank() && norm == targetNorm) return@runCatching link
                }
                fallbackLink
            }.getOrNull()
            if (matched != null) return matched
        }
        return null
    }

    private fun scanAppleJsonForArtwork(node: Any?, out: MutableMap<String, String>, depth: Int = 0) {
        if (node == null || depth > 18) return
        val logoKeys = setOf("artistLogo", "brandLogo", "clearLogo", "logoArtwork", "titleLogo", "wordmark")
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
        val body = httpGet("https://www.wikidata.org/w/api.php?action=wbsearchentities&search=${enc(artistName)}&language=en&limit=10&format=json")
            ?: return null
        return runCatching {
            val results = JSONObject(body).optJSONArray("search") ?: return@runCatching null
            val targetNorm = artistName.lowercase().replace(Regex("[^\\p{L}\\p{N}]"), "")
            val musicTerms = listOf(
                "singer", "band", "boy band", "girl group", "musical group", "music group",
                "pop group", "vocal group", "musician", "rapper", "songwriter", "composer",
                "record producer", "dj", "idol", "duo", "trio", "quartet", "recording artist",
                "vocalist", "k-pop", "c-pop", "j-pop", "hip hop", "rock band", "musical duo"
            )
            val blockedTerms = listOf(
                "university", "college", "school", "institute", "municipality", "commune",
                "city", "village", "county", "district", "river", "mountain", "species",
                "company", "software", "football", "basketball", "politician", "actor",
                "actress", "film", "movie", "television", "novel", "book", "airline", "bank"
            )
            var fallbackMusicQid: String? = null
            for (i in 0 until results.length()) {
                val item = results.optJSONObject(i) ?: continue
                val id = item.optString("id").takeIf { it.startsWith("Q") } ?: continue
                val label = item.optString("label").lowercase().replace(Regex("[^\\p{L}\\p{N}]"), "")
                val desc = item.optString("description").lowercase()
                if (blockedTerms.any { it in desc } && musicTerms.none { it in desc }) continue
                val isMusic = musicTerms.any { it in desc } ||
                    (desc.contains("group") && (desc.contains("chinese") || desc.contains("korean") || desc.contains("japanese") || desc.contains("pop") || desc.contains("music")))
                if (!isMusic) continue
                if (label == targetNorm) return@runCatching id
                if (fallbackMusicQid == null) fallbackMusicQid = id
            }
            fallbackMusicQid ?: findWikidataQidViaMusicBrainz(artistName)
        }.getOrNull()
    }


    private fun findMusicBrainzArtistMbid(artistName: String): String? {
        val quotedArtist = "\"" + artistName + "\""
        val searchBody = httpGet("https://musicbrainz.org/ws/2/artist/?query=artist:${enc(quotedArtist)}&fmt=json&limit=6")
            ?: return null
        val artists = runCatching { JSONObject(searchBody).optJSONArray("artists") }.getOrNull() ?: return null
        val targetNorm = artistName.lowercase().replace(Regex("[^\\p{L}\\p{N}]"), "")
        if (targetNorm.isBlank()) return null
        var bestId: String? = null
        var bestScore = 0
        for (i in 0 until artists.length()) {
            val a = artists.optJSONObject(i) ?: continue
            val nm = a.optString("name").lowercase().replace(Regex("[^\\p{L}\\p{N}]"), "")
            val sc = a.optInt("score", 0)
            if (nm == targetNorm && sc >= 90 && sc > bestScore) {
                bestScore = sc
                bestId = a.optString("id").trim().takeIf { it.length >= 30 }
            }
        }
        return bestId
    }

    private fun findWikidataQidViaMusicBrainz(artistName: String): String? {
        val quotedArtist = "\"" + artistName + "\""
        val searchBody = httpGet("https://musicbrainz.org/ws/2/artist/?query=artist:${enc(quotedArtist)}&fmt=json&limit=5")
            ?: return null
        val artists = runCatching { JSONObject(searchBody).optJSONArray("artists") }.getOrNull() ?: return null
        val targetNorm = artistName.lowercase().replace(Regex("[^\\p{L}\\p{N}]"), "")
        var mbid = ""
        for (i in 0 until artists.length()) {
            val a = artists.optJSONObject(i) ?: continue
            val nm = a.optString("name").lowercase().replace(Regex("[^\\p{L}\\p{N}]"), "")
            if (nm == targetNorm) {
                mbid = a.optString("id").trim()
                if (mbid.isNotBlank()) break
            }
        }
        if (mbid.isBlank()) return null
        val relBody = httpGet("https://musicbrainz.org/ws/2/artist/$mbid?inc=url-rels&fmt=json") ?: return null
        return runCatching {
            val rels = JSONObject(relBody).optJSONArray("relations") ?: return@runCatching null
            for (i in 0 until rels.length()) {
                val r = rels.optJSONObject(i) ?: continue
                val res = r.optJSONObject("url")?.optString("resource").orEmpty()
                val m = Regex("wikidata\\.org/wiki/(Q\\d+)").find(res)
                if (m != null) return@runCatching m.groupValues[1]
            }
            null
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
        val body = httpGet("https://commons.wikimedia.org/w/api.php?action=query&titles=${enc(title)}&prop=imageinfo&iiprop=url&iiurlwidth=2048&format=json")
            ?: return null
        return runCatching {
            val pages = JSONObject(body).optJSONObject("query")?.optJSONObject("pages") ?: return@runCatching null
            val keys = pages.keys()
            while (keys.hasNext()) {
                val page = pages.optJSONObject(keys.next()) ?: continue
                val info = page.optJSONArray("imageinfo")
                if (info != null && info.length() > 0) {
                    val item = info.getJSONObject(0)
                    val thumb = item.optString("thumburl").trim()
                    val orig = item.optString("url").trim()
                    if (orig.lowercase().endsWith(".svg") && thumb.startsWith("http")) {
                        return@runCatching thumb
                    }
                    if (orig.startsWith("http")) return@runCatching orig
                    if (thumb.startsWith("http")) return@runCatching thumb
                }
            }
            null
        }.getOrNull()
    }

    private fun findNamuWikiArtistLogo(artistName: String): String? {
        val clean = artistName.trim()
        if (clean.length < 2) return null
        val slug = enc(clean)
        val html = httpGet("https://namu.wiki/w/$slug", useBrowserUa = true) ?: return null
        val imgRegex = Regex("""https?:\/\/i\.namu\.wiki\/i\/[A-Za-z0-9_\-]+\.(?:png|webp)""", RegexOption.IGNORE_CASE)
        val matches = imgRegex.findAll(html).map { it.value }.distinct().take(18).toList()
        return matches.firstOrNull { it.endsWith(".png", ignoreCase = true) }
            ?: matches.firstOrNull { it.endsWith(".webp", ignoreCase = true) }
    }

    private fun findWikimediaCommonsDirectLogo(artistName: String): String? {
        val clean = artistName.trim()
        if (clean.length < 2) return null
        val query = "\"$clean\" logo"
        val body = httpGet(
            "https://commons.wikimedia.org/w/api.php?action=query&list=search&srnamespace=6&srlimit=8&srsearch=${enc(query)}&format=json"
        ) ?: return null
        val results = runCatching { JSONObject(body).optJSONObject("query")?.optJSONArray("search") }.getOrNull()
            ?: return null
        val normArtist = clean.lowercase().replace(Regex("[^\\p{L}\\p{N}]"), "")
        for (i in 0 until results.length()) {
            val title = results.optJSONObject(i)?.optString("title").orEmpty()
            val low = title.lowercase()
            if (!low.contains("logo") && !low.contains("wordmark")) continue
            if (listOf("university", "school", "football", "airline", "bank", "company", "channel", "tv", "radio").any { it in low }) continue
            val normTitle = low.replace(Regex("[^\\p{L}\\p{N}]"), "")
            if (normArtist.length >= 3 && !normTitle.contains(normArtist)) continue
            if (low.endsWith(".svg") || low.endsWith(".png")) {
                resolveWikimediaCommonsFileUrl(title)?.let { return it }
            }
        }
        return null
    }

    private fun findKprofilesArtistLogo(artistName: String): String? {
        val clean = artistName.trim()
        if (clean.length < 2) return null
        val searchBody = httpGet("https://kprofiles.com/wp-json/wp/v2/posts?search=${enc(clean)}&per_page=3") ?: return null
        val posts = runCatching { JSONArray(searchBody) }.getOrNull() ?: return null
        val normArtist = clean.lowercase().replace(Regex("[^\\p{L}\\p{N}]"), "")
        for (i in 0 until posts.length()) {
            val post = posts.optJSONObject(i) ?: continue
            val postTitle = post.optJSONObject("title")?.optString("rendered").orEmpty().lowercase()
            if (!postTitle.replace(Regex("[^\\p{L}\\p{N}]"), "").contains(normArtist)) continue
            val content = post.optJSONObject("content")?.optString("rendered").orEmpty()
            val logoMatch = Regex(
                """https?:\/\/kprofiles\.com\/wp-content\/uploads\/[^"'\s<>]*logo[^"'\s<>]*\.(?:png|webp)""",
                RegexOption.IGNORE_CASE
            ).find(content)
            if (logoMatch != null) return logoMatch.value
        }
        return null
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
