package com.example.orng.online
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import java.security.MessageDigest

import android.content.Context
import com.example.orng.auth.GoogleAuthManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class YtPersonalPlaylist(
    val id: String,
    val title: String,
    val description: String,
    val itemCount: Int,
    val thumbnailUrl: String,
    val privacyStatus: String = "private"
)

data class YtSubscribedArtist(
    val channelId: String,
    val title: String,
    val description: String,
    val thumbnailUrl: String
)

data class YtPersonalLibrarySnapshot(
    val connected: Boolean = false,
    val channelTitle: String = "",
    val channelAvatarUrl: String = "",
    val likedTracks: List<YtMusicItem> = emptyList(),
    val playlists: List<YtPersonalPlaylist> = emptyList(),
    val subscribedArtists: List<YtSubscribedArtist> = emptyList(),
    val errorMessage: String? = null,
    val syncedAtMs: Long = 0L
)

/**
 * Connects directly to Google YouTube Data API v3 using the Google OAuth `provider_token`
 * returned by Supabase (scope: `https://www.googleapis.com/auth/youtube.readonly`) so
 * BOUNZE!'s YouTube Music Hub displays your real Liked Music, Playlists, and Subscribed Artists.
 */

data class YtHomeAlgorithmCard(
    val id: String,
    val title: String,
    val subtitle: String,
    val thumbnailUrl: String,
    val kind: String, // "SONG", "PLAYLIST", "ALBUM", "ARTIST"
    val videoId: String = "",
    val browseId: String = "",
    val playlistId: String = ""
)

data class YtHomeAlgorithmShelf(
    val title: String,
    val strapline: String = "",
    val songs: List<YtMusicItem> = emptyList(),
    val cards: List<YtHomeAlgorithmCard> = emptyList()
)

data class YtPersonalizedHomeFeed(
    val isLiveAlgorithm: Boolean = false,
    val shelves: List<YtHomeAlgorithmShelf> = emptyList(),
    val historyTracks: List<YtMusicItem> = emptyList(),
    val extraLibraryPlaylists: List<YtPersonalPlaylist> = emptyList()
)

object YouTubePersonalLibraryClient {

    private const val PREF_NAME = "bounze_yt_oauth_prefs"
    private const val KEY_GOOGLE_PROVIDER_TOKEN = "google_provider_access_token"
    private const val KEY_GOOGLE_PROVIDER_REFRESH = "google_provider_refresh_token"
    private const val KEY_TOKEN_SAVED_AT_MS = "google_provider_saved_at_ms"

    const val YOUTUBE_READONLY_SCOPE = "https://www.googleapis.com/auth/youtube.readonly"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .callTimeout(20, TimeUnit.SECONDS)
            .connectionPool(ConnectionPool(6, 5, TimeUnit.MINUTES))
            .build()
    }

    fun saveGoogleProviderTokens(
        context: Context,
        providerToken: String,
        providerRefreshToken: String = ""
    ) {
        if (providerToken.isBlank()) return
        context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_GOOGLE_PROVIDER_TOKEN, providerToken.trim())
            .apply {
                if (providerRefreshToken.isNotBlank()) {
                    putString(KEY_GOOGLE_PROVIDER_REFRESH, providerRefreshToken.trim())
                }
            }
            .putLong(KEY_TOKEN_SAVED_AT_MS, System.currentTimeMillis())
            .apply()
    }

    fun getSavedGoogleProviderToken(context: Context): String {
        val fromPrefs = context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_GOOGLE_PROVIDER_TOKEN, "")
            .orEmpty()
            .trim()
        if (fromPrefs.isNotBlank()) return fromPrefs
        return GoogleAuthManager.currentYouTubeAccessToken(context).orEmpty().trim()
    }

    private const val KEY_YTM_COOKIES = "ytm_session_cookie_header"
    private const val KEY_YTM_ACCOUNT_LABEL = "ytm_account_label"

    fun saveYouTubeMusicCookies(context: Context, cookieHeader: String, accountLabel: String = "") {
        val clean = cookieHeader.trim()
        if (extractSapisidFromCookie(clean).isBlank()) return
        context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_YTM_COOKIES, clean)
            .apply {
                if (accountLabel.isNotBlank()) putString(KEY_YTM_ACCOUNT_LABEL, accountLabel.trim())
            }
            .putLong(KEY_TOKEN_SAVED_AT_MS, System.currentTimeMillis())
            .apply()
    }

    fun getSavedYouTubeMusicCookies(context: Context): String =
        context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_YTM_COOKIES, "")
            .orEmpty()
            .trim()

    fun getSavedYouTubeAccountLabel(context: Context): String =
        context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_YTM_ACCOUNT_LABEL, "")
            .orEmpty()
            .trim()

    fun hasYouTubeMusicCookies(context: Context): Boolean =
        extractSapisidFromCookie(getSavedYouTubeMusicCookies(context)).isNotBlank()

    fun hasGoogleYouTubeToken(context: Context): Boolean =
        hasYouTubeMusicCookies(context) || getSavedGoogleProviderToken(context).isNotBlank()

    fun clearGoogleProviderTokens(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }

    /**
     * Builds the verified Supabase Google OAuth URL requesting `email profile youtube.readonly`
     * in one unified sign-in pass (pre-filling `login_hint` if the user already picked a Google email).
     */
    fun buildSupabaseYouTubeOAuthUrl(
        supabaseUrl: String = GoogleAuthManager.DEFAULT_CLOUD_URL,
        redirectUri: String = "bounze://auth/callback",
        loginHint: String = ""
    ): String {
        val base = GoogleAuthManager.normalizeSupabaseBaseUrl(supabaseUrl).trimEnd('/')
        val encodedRedirect = URLEncoder.encode(redirectUri, "UTF-8")
        val encodedScopes = URLEncoder.encode("email profile $YOUTUBE_READONLY_SCOPE", "UTF-8")
        val hintParam = loginHint.trim().takeIf { it.contains("@") }?.let {
            "&login_hint=${URLEncoder.encode(it, "UTF-8")}"
        }.orEmpty()
        return "$base/auth/v1/authorize?provider=google&redirect_to=$encodedRedirect&scopes=$encodedScopes&access_type=offline&prompt=select_account+consent$hintParam"
    }

    /**
     * Fetches the complete personal YouTube Music library in parallel:
     * Channel profile + Liked Music (`LM` / `LL`) + Personal Playlists + Subscribed Artists.
     */
    suspend fun fetchFullPersonalLibrary(context: Context): YtPersonalLibrarySnapshot = withContext(Dispatchers.IO) {
        val cookieHeader = getSavedYouTubeMusicCookies(context)
        if (extractSapisidFromCookie(cookieHeader).isNotBlank()) {
            val cookieSnap = runCatching { fetchFullPersonalLibraryViaCookies(context, cookieHeader) }.getOrNull()
            if (cookieSnap != null && cookieSnap.connected) {
                return@withContext cookieSnap
            }
        }
        val token = getSavedGoogleProviderToken(context)
        if (token.isBlank()) {
            return@withContext YtPersonalLibrarySnapshot(
                connected = false,
                errorMessage = "Sign in with Google YouTube access to sync your real YouTube Music library."
            )
        }

        coroutineScope {
            val channelDef = async { fetchMyChannelProfile(token) }
            val likedDef = async { fetchLikedMusicTracks(token, maxResults = 50) }
            val playlistsDef = async { fetchMyPlaylists(token, maxResults = 50) }
            val subsDef = async { fetchSubscribedArtists(token, maxResults = 40) }

            val (channelRes, channelErr) = channelDef.await()
            val liked = likedDef.await()
            val rawPlaylists = playlistsDef.await()
        val landingExtra = runCatching {
            val lRoot = postYtmInnerTube("browse", cookieHeader, JSONObject().put("browseId", "FEmusic_library_landing"))
            if (lRoot == null) emptyList() else {
                val cards = mutableListOf<JSONObject>()
                collectJsonObjectsByKey(lRoot, "musicTwoRowItemRenderer", cards)
                cards.mapNotNull { c ->
                    val bid = c.optJSONObject("navigationEndpoint")?.optJSONObject("browseEndpoint")?.optString("browseId").orEmpty().trim()
                    if (!bid.startsWith("VL") && !bid.startsWith("PL") && !bid.startsWith("RDCLAK")) return@mapNotNull null
                    val cid = bid.removePrefix("VL")
                    val t = extractRunsText(c.optJSONObject("title")).trim()
                    if (cid.isBlank() || cid == "LM" || t.isBlank() || t.equals("New playlist", true)) return@mapNotNull null
                    val s = extractRunsText(c.optJSONObject("subtitle")).trim()
                    val cnt = Regex("""(\d+)\s*(?:songs?|tracks?|videos?)""", RegexOption.IGNORE_CASE).find(s)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
                    YtPersonalPlaylist(cid, t, s.ifBlank { "YouTube Music" }, cnt, extractBestThumbFromRenderer(c), "private")
                }
            }
        }.getOrDefault(emptyList())
        val playlists = (rawPlaylists + landingExtra).distinctBy { it.id }
            val subs = subsDef.await()

            if (channelErr != null && liked.isEmpty() && playlists.isEmpty()) {
                YtPersonalLibrarySnapshot(
                    connected = false,
                    errorMessage = channelErr
                )
            } else {
                YtPersonalLibrarySnapshot(
                    connected = true,
                    channelTitle = channelRes.first,
                    channelAvatarUrl = channelRes.second,
                    likedTracks = liked,
                    playlists = playlists,
                    subscribedArtists = subs,
                    errorMessage = null,
                    syncedAtMs = System.currentTimeMillis()
                )
            }
        }
    }

    suspend fun fetchMyChannelProfile(googleAccessToken: String): Pair<Pair<String, String>, String?> =
        withContext(Dispatchers.IO) {
            val url = "https://www.googleapis.com/youtube/v3/channels?part=snippet&mine=true"
            val (json, err) = executeAuthorizedGet(url, googleAccessToken)
            if (json == null) return@withContext ("" to "") to err
            val first = json.optJSONArray("items")?.optJSONObject(0)
            val snippet = first?.optJSONObject("snippet")
            val title = snippet?.optString("title").orEmpty()
            val avatar = bestThumbnailUrl(snippet?.optJSONObject("thumbnails"))
            (title to avatar) to null
        }

    suspend fun fetchMyPlaylists(
        googleAccessToken: String,
        maxResults: Int = 50
    ): List<YtPersonalPlaylist> = withContext(Dispatchers.IO) {
        if (googleAccessToken.isBlank()) return@withContext emptyList()
        val safeMax = maxResults.coerceIn(5, 50)
        val url = "https://www.googleapis.com/youtube/v3/playlists?part=snippet,contentDetails,status&mine=true&maxResults=$safeMax"
        val (root, _) = executeAuthorizedGet(url, googleAccessToken)
        val items = root?.optJSONArray("items") ?: return@withContext emptyList()

        buildList {
            for (i in 0 until items.length()) {
                val obj = items.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                if (id.isBlank()) continue
                val snippet = obj.optJSONObject("snippet") ?: continue
                val title = snippet.optString("title", "Untitled Playlist").trim()
                val desc = snippet.optString("description").trim()
                val thumb = bestThumbnailUrl(snippet.optJSONObject("thumbnails"))
                val count = obj.optJSONObject("contentDetails")?.optInt("itemCount") ?: 0
                val privacy = obj.optJSONObject("status")?.optString("privacyStatus") ?: "private"
                add(
                    YtPersonalPlaylist(
                        id = id,
                        title = title,
                        description = desc,
                        itemCount = count,
                        thumbnailUrl = thumb,
                        privacyStatus = privacy
                    )
                )
            }
        }.distinctBy { it.id }
    }

    suspend fun fetchLikedMusicTracks(
        googleAccessToken: String,
        maxResults: Int = 50
    ): List<YtMusicItem> = withContext(Dispatchers.IO) {
        if (googleAccessToken.isBlank()) return@withContext emptyList()
        val ytMusicLiked = fetchPlaylistTracks(googleAccessToken, "LM", maxResults)
        if (ytMusicLiked.isNotEmpty()) return@withContext ytMusicLiked

        val ytGeneralLiked = fetchPlaylistTracks(googleAccessToken, "LL", maxResults)
        if (ytGeneralLiked.isNotEmpty()) return@withContext ytGeneralLiked

        val url = "https://www.googleapis.com/youtube/v3/videos?part=snippet,contentDetails&myRating=like&maxResults=${maxResults.coerceIn(5, 50)}"
        val (root, _) = executeAuthorizedGet(url, googleAccessToken)
        val items = root?.optJSONArray("items") ?: return@withContext emptyList()
        buildList {
            for (i in 0 until items.length()) {
                val obj = items.optJSONObject(i) ?: continue
                val vid = obj.optString("id").trim()
                val snippet = obj.optJSONObject("snippet") ?: continue
                val title = snippet.optString("title").trim()
                if (vid.isBlank() || title.isBlank()) continue
                val artist = cleanArtistTitle(snippet.optString("channelTitle"))
                val thumb = bestThumbnailUrl(snippet.optJSONObject("thumbnails"))
                    .ifBlank { "https://i.ytimg.com/vi/$vid/hqdefault.jpg" }
                val durSec = parseIso8601DurationSec(obj.optJSONObject("contentDetails")?.optString("duration").orEmpty())
                add(
                    YtMusicItem(
                        videoId = vid,
                        title = title,
                        artist = artist,
                        album = "Liked Music",
                        durationSec = durSec,
                        thumbnailUrl = thumb,
                        isVideo = false
                    )
                )
            }
        }.distinctBy { it.videoId }
    }

    suspend fun fetchPlaylistTracks(
        googleAccessToken: String,
        playlistId: String,
        maxResults: Int = 50
    ): List<YtMusicItem> = withContext(Dispatchers.IO) {
        if (googleAccessToken.isBlank() || playlistId.isBlank()) return@withContext emptyList()
        val encodedId = URLEncoder.encode(playlistId, "UTF-8")
        val safeMax = maxResults.coerceIn(5, 50)
        val url = "https://www.googleapis.com/youtube/v3/playlistItems?part=snippet,contentDetails&playlistId=$encodedId&maxResults=$safeMax"
        val (root, _) = executeAuthorizedGet(url, googleAccessToken)
        val items = root?.optJSONArray("items") ?: return@withContext emptyList()

        buildList {
            for (i in 0 until items.length()) {
                val obj = items.optJSONObject(i) ?: continue
                val snippet = obj.optJSONObject("snippet") ?: continue
                val videoId = obj.optJSONObject("contentDetails")?.optString("videoId").orEmpty()
                    .ifBlank { snippet.optJSONObject("resourceId")?.optString("videoId").orEmpty() }
                    .trim()
                val title = snippet.optString("title").trim()
                if (videoId.isBlank() ||
                    title.isBlank() ||
                    title.equals("Deleted video", ignoreCase = true) ||
                    title.equals("Private video", ignoreCase = true)
                ) {
                    continue
                }
                val rawArtist = snippet.optString("videoOwnerChannelTitle")
                    .ifBlank { snippet.optString("channelTitle") }
                val artist = cleanArtistTitle(rawArtist)
                val thumb = bestThumbnailUrl(snippet.optJSONObject("thumbnails"))
                    .ifBlank { "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" }
                add(
                    YtMusicItem(
                        videoId = videoId,
                        title = title,
                        artist = artist,
                        album = if (playlistId == "LM" || playlistId == "LL") "Liked Music" else "YouTube Music",
                        durationSec = 0L,
                        thumbnailUrl = thumb,
                        isVideo = false
                    )
                )
            }
        }.distinctBy { it.videoId }
    }

    suspend fun fetchSubscribedArtists(
        googleAccessToken: String,
        maxResults: Int = 40
    ): List<YtSubscribedArtist> = withContext(Dispatchers.IO) {
        if (googleAccessToken.isBlank()) return@withContext emptyList()
        val safeMax = maxResults.coerceIn(5, 50)
        val url = "https://www.googleapis.com/youtube/v3/subscriptions?part=snippet&mine=true&order=relevance&maxResults=$safeMax"
        val (root, _) = executeAuthorizedGet(url, googleAccessToken)
        val items = root?.optJSONArray("items") ?: return@withContext emptyList()

        buildList {
            for (i in 0 until items.length()) {
                val obj = items.optJSONObject(i) ?: continue
                val snippet = obj.optJSONObject("snippet") ?: continue
                val channelId = snippet.optJSONObject("resourceId")?.optString("channelId").orEmpty().trim()
                val title = cleanArtistTitle(snippet.optString("title"))
                if (channelId.isBlank() || title.isBlank()) continue
                add(
                    YtSubscribedArtist(
                        channelId = channelId,
                        title = title,
                        description = snippet.optString("description").trim(),
                        thumbnailUrl = bestThumbnailUrl(snippet.optJSONObject("thumbnails"))
                    )
                )
            }
        }.distinctBy { it.channelId }
    }

    private fun executeAuthorizedGet(url: String, token: String): Pair<JSONObject?, String?> {
        return runCatching {
            val cleanToken = token.trim().replace(Regex("[\\r\\n\\t]+"), "")
            if (cleanToken.isBlank()) {
                return@runCatching null to "Missing Google YouTube authorization token."
            }
            val req = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $cleanToken")
                .header("Accept", "application/json")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                when {
                    resp.isSuccessful && body.isNotBlank() -> JSONObject(body) to null
                    resp.code == 401 -> null to "Google YouTube token expired. Tap Reconnect Google to refresh."
                    resp.code == 403 -> null to "YouTube Data API v3 or youtube.readonly scope is not enabled in Google Cloud Console."
                    else -> null to "YouTube API error (${resp.code})"
                }
            }
        }.getOrElse { ex ->
            null to (ex.localizedMessage ?: "Network error connecting to YouTube")
        }
    }

    private fun bestThumbnailUrl(thumbs: JSONObject?): String {
        if (thumbs == null) return ""
        return thumbs.optJSONObject("maxres")?.optString("url")?.takeIf { it.isNotBlank() }
            ?: thumbs.optJSONObject("standard")?.optString("url")?.takeIf { it.isNotBlank() }
            ?: thumbs.optJSONObject("high")?.optString("url")?.takeIf { it.isNotBlank() }
            ?: thumbs.optJSONObject("medium")?.optString("url")?.takeIf { it.isNotBlank() }
            ?: thumbs.optJSONObject("default")?.optString("url").orEmpty()
    }

    private fun cleanArtistTitle(raw: String): String = raw
        .trim()
        .removeSuffix(" - Topic")
        .removeSuffix("VEVO")
        .trim()
        .ifBlank { "YouTube Music" }

    private fun parseIso8601DurationSec(iso: String): Long {
        if (iso.isBlank()) return 0L
        val regex = Regex("""PT(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?""")
        val m = regex.matchEntire(iso) ?: return 0L
        val h = m.groupValues[1].toLongOrNull() ?: 0L
        val min = m.groupValues[2].toLongOrNull() ?: 0L
        val sec = m.groupValues[3].toLongOrNull() ?: 0L
        return h * 3600L + min * 60L + sec
    }

    fun extractSapisidFromCookie(cookieHeader: String): String {
        val pairs = cookieHeader.split(";")
        var fallback = ""
        for (raw in pairs) {
            val idx = raw.indexOf('=')
            if (idx <= 0) continue
            val k = raw.substring(0, idx).trim()
            val v = raw.substring(idx + 1).trim()
            if (k == "__Secure-3PAPISID" && v.isNotBlank()) return v
            if (k == "SAPISID" && v.isNotBlank()) fallback = v
        }
        return fallback
    }

    private fun buildSapisidAuthHeader(cookieHeader: String, origin: String = "https://music.youtube.com"): String {
        val sapisid = extractSapisidFromCookie(cookieHeader)
        if (sapisid.isBlank()) return ""
        val ts = System.currentTimeMillis() / 1000L
        val raw = "$ts $sapisid $origin"
        val digest = MessageDigest.getInstance("SHA-1").digest(raw.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }
        return "SAPISIDHASH ${ts}_$hex"
    }

    private fun postYtmInnerTube(endpoint: String, cookieHeader: String, extraBody: JSONObject): JSONObject? {
        val auth = buildSapisidAuthHeader(cookieHeader)
        if (auth.isBlank()) return null
        val payload = JSONObject().apply {
            put("context", JSONObject().apply {
                put("client", JSONObject().apply {
                    put("clientName", "WEB_REMIX")
                    put("clientVersion", "1.20250115.01.00")
                    put("hl", "en")
                    put("gl", "US")
                })
            })
            val keys = extraBody.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                put(k, extraBody.get(k))
            }
        }
        val req = Request.Builder()
            .url("https://music.youtube.com/youtubei/v1/$endpoint?prettyPrint=false")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("Cookie", cookieHeader)
            .header("Authorization", auth)
            .header("Origin", "https://music.youtube.com")
            .header("Referer", "https://music.youtube.com/")
            .header("X-Origin", "https://music.youtube.com")
            .header("X-Goog-AuthUser", "0")
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36")
            .build()
        return runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) null
                else resp.body?.string()?.let { JSONObject(it) }
            }
        }.getOrNull()
    }

    private fun collectJsonObjectsByKey(node: Any?, keyName: String, out: MutableList<JSONObject>) {
        when (node) {
            is JSONObject -> {
                if (node.has(keyName)) {
                    node.optJSONObject(keyName)?.let { out.add(it) }
                }
                val it = node.keys()
                while (it.hasNext()) {
                    val k = it.next()
                    collectJsonObjectsByKey(node.opt(k), keyName, out)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    collectJsonObjectsByKey(node.opt(i), keyName, out)
                }
            }
        }
    }

    private fun extractRunsText(obj: JSONObject?): String {
        if (obj == null) return ""
        val runs = obj.optJSONArray("runs")
        if (runs != null) {
            return buildString {
                for (i in 0 until runs.length()) {
                    append(runs.optJSONObject(i)?.optString("text").orEmpty())
                }
            }.trim()
        }
        return obj.optString("simpleText").trim()
    }

    private fun extractBestThumbFromRenderer(obj: JSONObject?): String {
        if (obj == null) return ""
        val thumbs = obj.optJSONObject("thumbnailRenderer")
            ?.optJSONObject("musicThumbnailRenderer")
            ?.optJSONObject("thumbnail")
            ?.optJSONArray("thumbnails")
            ?: obj.optJSONObject("thumbnail")
                ?.optJSONObject("musicThumbnailRenderer")
                ?.optJSONObject("thumbnail")
                ?.optJSONArray("thumbnails")
            ?: obj.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
            ?: return ""
        var best = ""
        for (i in 0 until thumbs.length()) {
            val u = thumbs.optJSONObject(i)?.optString("url").orEmpty().trim()
            if (u.startsWith("http")) best = u
        }
        return best
    }

    private fun parseDurationClock(raw: String): Long {
        val parts = raw.trim().split(":").mapNotNull { it.toLongOrNull() }
        return when (parts.size) {
            2 -> parts[0] * 60L + parts[1]
            3 -> parts[0] * 3600L + parts[1] * 60L + parts[2]
            else -> 0L
        }
    }

    private fun parseYtmItemsFromBrowse(root: JSONObject, defaultAlbum: String = ""): List<YtMusicItem> {
        val renderers = mutableListOf<JSONObject>()
        collectJsonObjectsByKey(root, "musicResponsiveListItemRenderer", renderers)
        val out = mutableListOf<YtMusicItem>()
        val seen = mutableSetOf<String>()
        for (r in renderers) {
            val vid = r.optJSONObject("playlistItemData")?.optString("videoId").orEmpty().ifBlank {
                r.optJSONObject("overlay")
                    ?.optJSONObject("musicItemThumbnailOverlayRenderer")
                    ?.optJSONObject("content")
                    ?.optJSONObject("musicPlayButtonRenderer")
                    ?.optJSONObject("playNavigationEndpoint")
                    ?.optJSONObject("watchEndpoint")
                    ?.optString("videoId").orEmpty()
            }.trim()
            if (vid.length != 11 || !seen.add(vid)) continue

            val cols = r.optJSONArray("flexColumns") ?: continue
            val title = extractRunsText(
                cols.optJSONObject(0)
                    ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                    ?.optJSONObject("text")
            )
            if (title.isBlank()) continue

            val subRuns = cols.optJSONObject(1)
                ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                ?.optJSONObject("text")
                ?.optJSONArray("runs")
            var artist = ""
            var album = defaultAlbum
            var durSec = 0L
            if (subRuns != null) {
                val segs = mutableListOf<String>()
                for (i in 0 until subRuns.length()) {
                    val txt = subRuns.optJSONObject(i)?.optString("text").orEmpty().trim()
                    if (txt.isBlank() || txt == "•" || txt == "·" || txt == ",") continue
                    if (Regex("^\\d{1,2}:\\d{2}(:\\d{2})?$").matches(txt)) {
                        durSec = parseDurationClock(txt)
                    } else if (txt.equals("Song", true) || txt.equals("Video", true)) {
                        continue
                    } else {
                        segs.add(txt)
                    }
                }
                if (segs.isNotEmpty()) artist = segs[0]
                if (segs.size >= 2) album = segs[1]
            }
            if (durSec == 0L) {
                val fixed = r.optJSONArray("fixedColumns")
                if (fixed != null && fixed.length() > 0) {
                    val fTxt = extractRunsText(
                        fixed.optJSONObject(0)
                            ?.optJSONObject("musicResponsiveListItemFixedColumnRenderer")
                            ?.optJSONObject("text")
                    )
                    durSec = parseDurationClock(fTxt)
                }
            }
            val thumb = extractBestThumbFromRenderer(r).ifBlank { "https://i.ytimg.com/vi/$vid/hqdefault.jpg" }
            out.add(
                YtMusicItem(
                    videoId = vid,
                    title = title,
                    artist = artist.ifBlank { "YouTube Music" },
                    album = album,
                    durationSec = durSec,
                    thumbnailUrl = thumb,
                    isVideo = false
                )
            )
        }
        return out
    }

    suspend fun fetchPlaylistTracksViaCookies(
        context: Context,
        playlistId: String
    ): List<YtMusicItem> = withContext(Dispatchers.IO) {
        val cookieHeader = getSavedYouTubeMusicCookies(context)
        if (extractSapisidFromCookie(cookieHeader).isBlank()) return@withContext emptyList()
        val browseId = when {
            playlistId == "LM" || playlistId == "LL" || playlistId == "liked" -> "FEmusic_liked_videos"
            playlistId.startsWith("VL") || playlistId.startsWith("FE") -> playlistId
            else -> "VL$playlistId"
        }
        val resp = postYtmInnerTube("browse", cookieHeader, JSONObject().put("browseId", browseId))
            ?: return@withContext emptyList()
        parseYtmItemsFromBrowse(resp)
    }

    private suspend fun fetchFullPersonalLibraryViaCookies(
        context: Context,
        cookieHeader: String
    ): YtPersonalLibrarySnapshot = coroutineScope {
        val playlistsDef = async {
            val resp = postYtmInnerTube("browse", cookieHeader, JSONObject().put("browseId", "FEmusic_liked_playlists"))
                ?: return@async emptyList<YtPersonalPlaylist>()
            val cards = mutableListOf<JSONObject>()
            collectJsonObjectsByKey(resp, "musicTwoRowItemRenderer", cards)
            val seen = mutableSetOf<String>()
            buildList {
                for (c in cards) {
                    val browseId = c.optJSONObject("navigationEndpoint")
                        ?.optJSONObject("browseEndpoint")
                        ?.optString("browseId").orEmpty().trim()
                    if (browseId.isBlank() || browseId == "FEmusic_liked_videos" || browseId == "VLLM") continue
                    val cleanId = browseId.removePrefix("VL")
                    if (cleanId.isBlank() || !seen.add(cleanId)) continue
                    val title = extractRunsText(c.optJSONObject("title"))
                    if (title.isBlank() || title.equals("New playlist", true) || title.equals("Liked Music", true)) continue
                    val subtitle = extractRunsText(c.optJSONObject("subtitle"))
                    val count = Regex("(\\d+)\\s*(?:songs?|tracks?|videos?)", RegexOption.IGNORE_CASE)
                        .find(subtitle)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
                    val thumb = extractBestThumbFromRenderer(c)
                    add(
                        YtPersonalPlaylist(
                            id = cleanId,
                            title = title,
                            description = subtitle.ifBlank { "YouTube Music Playlist" },
                            itemCount = count,
                            thumbnailUrl = thumb,
                            privacyStatus = "private"
                        )
                    )
                }
            }
        }
        val likedDef = async {
            val resp = postYtmInnerTube("browse", cookieHeader, JSONObject().put("browseId", "FEmusic_liked_videos"))
                ?: return@async emptyList<YtMusicItem>()
            parseYtmItemsFromBrowse(resp, defaultAlbum = "Liked Music")
        }
        val artistsDef = async {
            val resp = postYtmInnerTube("browse", cookieHeader, JSONObject().put("browseId", "FEmusic_library_corpus_track_artists"))
                ?: postYtmInnerTube("browse", cookieHeader, JSONObject().put("browseId", "FEmusic_library_corpus_artists"))
                ?: return@async emptyList<YtSubscribedArtist>()
            val items = mutableListOf<JSONObject>()
            collectJsonObjectsByKey(resp, "musicResponsiveListItemRenderer", items)
            val seen = mutableSetOf<String>()
            buildList {
                for (r in items) {
                    val bid = r.optJSONObject("navigationEndpoint")
                        ?.optJSONObject("browseEndpoint")
                        ?.optString("browseId").orEmpty().trim()
                    val cols = r.optJSONArray("flexColumns") ?: continue
                    val name = extractRunsText(
                        cols.optJSONObject(0)
                            ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                            ?.optJSONObject("text")
                    )
                    if (name.isBlank() || !seen.add(name.lowercase())) continue
                    val sub = extractRunsText(
                        cols.optJSONObject(1)
                            ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                            ?.optJSONObject("text")
                    )
                    add(
                        YtSubscribedArtist(
                            channelId = bid,
                            title = name,
                            description = sub.ifBlank { "Library Artist" },
                            thumbnailUrl = extractBestThumbFromRenderer(r)
                        )
                    )
                }
            }.take(40)
        }

        val playlists = playlistsDef.await()
        val liked = likedDef.await()
        val artists = artistsDef.await()
        val label = getSavedYouTubeAccountLabel(context).ifBlank { "YouTube Music" }

        YtPersonalLibrarySnapshot(
            connected = true,
            channelTitle = label,
            channelAvatarUrl = "",
            likedTracks = liked,
            playlists = playlists,
            subscribedArtists = artists,
            errorMessage = null,
            syncedAtMs = System.currentTimeMillis()
        )
    }


    suspend fun fetchPersonalizedHomeAndHistory(context: Context): YtPersonalizedHomeFeed = withContext(Dispatchers.IO) {
        val cookieHeader = getSavedYouTubeMusicCookies(context)
        if (extractSapisidFromCookie(cookieHeader).isBlank()) {
            return@withContext YtPersonalizedHomeFeed(isLiveAlgorithm = false)
        }
        coroutineScope {
            val homeDef = async {
                postYtmInnerTube("browse", cookieHeader, JSONObject().put("browseId", "FEmusic_home"))
            }
            val historyDef = async {
                postYtmInnerTube("browse", cookieHeader, JSONObject().put("browseId", "FEmusic_history"))
            }
            val landingDef = async {
                postYtmInnerTube("browse", cookieHeader, JSONObject().put("browseId", "FEmusic_library_landing"))
            }

            val homeRoot = homeDef.await()
            val historyRoot = historyDef.await()
            val landingRoot = landingDef.await()

            val shelves = mutableListOf<YtHomeAlgorithmShelf>()
            if (homeRoot != null) {
                val carousels = mutableListOf<JSONObject>()
                collectJsonObjectsByKey(homeRoot, "musicCarouselShelfRenderer", carousels)
                for (sh in carousels) {
                    val hdrObj = sh.optJSONObject("header")
                        ?.optJSONObject("musicCarouselShelfBasicHeaderRenderer")
                    val shelfTitle = extractRunsText(hdrObj?.optJSONObject("title")).trim()
                    val strapline = extractRunsText(hdrObj?.optJSONObject("strapline")).trim()
                    if (shelfTitle.isBlank()) continue
                    val lowTitle = shelfTitle.lowercase()
                    if (lowTitle.contains("podcast") || lowTitle.contains("episode") || lowTitle.contains("moods and genres")) continue

                    val contents = sh.optJSONArray("contents") ?: continue
                    val shelfSongs = mutableListOf<YtMusicItem>()
                    val shelfCards = mutableListOf<YtHomeAlgorithmCard>()
                    val seenVids = mutableSetOf<String>()
                    val seenCardIds = mutableSetOf<String>()

                    for (i in 0 until contents.length()) {
                        val c = contents.optJSONObject(i) ?: continue
                        val listItem = c.optJSONObject("musicResponsiveListItemRenderer")
                        if (listItem != null) {
                            val parsed = parseYtmItemsFromBrowse(JSONObject().put("item", listItem))
                            for (song in parsed) {
                                if (seenVids.add(song.videoId)) shelfSongs.add(song)
                            }
                            continue
                        }
                        val twoRow = c.optJSONObject("musicTwoRowItemRenderer") ?: continue
                        val cTitle = extractRunsText(twoRow.optJSONObject("title")).trim()
                        if (cTitle.isBlank()) continue
                        val cSub = extractRunsText(twoRow.optJSONObject("subtitle")).trim()
                        val cThumb = extractBestThumbFromRenderer(twoRow)
                        val nav = twoRow.optJSONObject("navigationEndpoint")
                        val watchEp = nav?.optJSONObject("watchEndpoint")
                            ?: twoRow.optJSONObject("thumbnailOverlay")
                                ?.optJSONObject("musicItemThumbnailOverlayRenderer")
                                ?.optJSONObject("content")
                                ?.optJSONObject("musicPlayButtonRenderer")
                                ?.optJSONObject("playNavigationEndpoint")
                                ?.optJSONObject("watchEndpoint")
                        val browseEp = nav?.optJSONObject("browseEndpoint")
                        val vid = watchEp?.optString("videoId").orEmpty().trim()
                        val bid = browseEp?.optString("browseId").orEmpty().trim()
                        val pid = watchEp?.optString("playlistId").orEmpty().trim()

                        val kind = when {
                            bid.startsWith("MPREb_") -> "ALBUM"
                            bid.startsWith("UC") -> "ARTIST"
                            bid.startsWith("VL") || bid.startsWith("PL") || bid.startsWith("RDCLAK") || pid.startsWith("PL") || pid.startsWith("RDCLAK") -> "PLAYLIST"
                            vid.length == 11 -> "SONG"
                            else -> "PLAYLIST"
                        }
                        val cid = listOf(bid, pid, vid, cTitle).firstOrNull { it.isNotBlank() } ?: continue
                        if (!seenCardIds.add("$kind|$cid")) continue

                        if (kind == "SONG" && vid.length == 11 && seenVids.add(vid)) {
                            val artistPart = cSub.split("•", "·").firstOrNull()?.trim().orEmpty().ifBlank { "YouTube Music" }
                            shelfSongs.add(
                                YtMusicItem(
                                    videoId = vid,
                                    title = cTitle,
                                    artist = artistPart,
                                    album = "",
                                    durationSec = 0L,
                                    thumbnailUrl = cThumb.ifBlank { "https://i.ytimg.com/vi/$vid/hqdefault.jpg" },
                                    isVideo = false
                                )
                            )
                        } else {
                            shelfCards.add(
                                YtHomeAlgorithmCard(
                                    id = cid,
                                    title = cTitle,
                                    subtitle = cSub,
                                    thumbnailUrl = cThumb,
                                    kind = kind,
                                    videoId = vid,
                                    browseId = bid,
                                    playlistId = pid.ifBlank { bid.removePrefix("VL") }
                                )
                            )
                        }
                    }

                    if (shelfSongs.isNotEmpty() || shelfCards.isNotEmpty()) {
                        shelves.add(
                            YtHomeAlgorithmShelf(
                                title = shelfTitle,
                                strapline = strapline,
                                songs = shelfSongs.take(16),
                                cards = shelfCards.take(14)
                            )
                        )
                    }
                }
            }

            val historyTracks = if (historyRoot != null) {
                parseYtmItemsFromBrowse(historyRoot).take(35)
            } else emptyList()

            val extraPlaylists = mutableListOf<YtPersonalPlaylist>()
            if (landingRoot != null) {
                val cards = mutableListOf<JSONObject>()
                collectJsonObjectsByKey(landingRoot, "musicTwoRowItemRenderer", cards)
                val seen = mutableSetOf<String>()
                for (card in cards) {
                    val bid = card.optJSONObject("navigationEndpoint")
                        ?.optJSONObject("browseEndpoint")
                        ?.optString("browseId").orEmpty().trim()
                    if (!bid.startsWith("VL") && !bid.startsWith("PL") && !bid.startsWith("RDCLAK")) continue
                    val cleanId = bid.removePrefix("VL")
                    if (cleanId.isBlank() || cleanId == "LM" || !seen.add(cleanId)) continue
                    val title = extractRunsText(card.optJSONObject("title")).trim()
                    if (title.isBlank() || title.equals("New playlist", true)) continue
                    val sub = extractRunsText(card.optJSONObject("subtitle")).trim()
                    val cnt = Regex("""(\d+)\s*(?:songs?|tracks?|videos?)""", RegexOption.IGNORE_CASE)
                        .find(sub)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
                    extraPlaylists.add(
                        YtPersonalPlaylist(
                            id = cleanId,
                            title = title,
                            description = sub.ifBlank { "YouTube Music Playlist" },
                            itemCount = cnt,
                            thumbnailUrl = extractBestThumbFromRenderer(card),
                            privacyStatus = "private"
                        )
                    )
                }
            }

            YtPersonalizedHomeFeed(
                isLiveAlgorithm = shelves.isNotEmpty() || historyTracks.isNotEmpty(),
                shelves = shelves.take(10),
                historyTracks = historyTracks,
                extraLibraryPlaylists = extraPlaylists.take(30)
            )
        }
    }

}
