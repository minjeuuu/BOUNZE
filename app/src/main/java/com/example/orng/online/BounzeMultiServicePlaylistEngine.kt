package com.example.orng.online

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

enum class StreamingServiceSource(
    val id: String,
    val displayName: String,
    val accentHex: Long,
    val credentialHint: String,
    val playlistUrlHint: String
) {
    YOUTUBE_MUSIC("ytm", "YouTube Music", 0xFFFF3B30, "Sync YouTube Music playlists & likes", "https://music.youtube.com/playlist?list=..."),
    SPOTIFY("spotify", "Spotify", 0xFF1DB954, "Sign in to sync Spotify playlists & library", "https://open.spotify.com/playlist/..."),
    APPLE_MUSIC("apple_music", "Apple Music", 0xFFFA2D48, "Sign in to sync your Apple Music library", "https://music.apple.com/.../playlist/..."),
    DEEZER("deezer", "Deezer", 0xFFA238FF, "Sign in to sync Deezer playlists & mixes", "https://www.deezer.com/playlist/..."),
    QOBUZ("qobuz", "Qobuz", 0xFF00A8E8, "Sign in to sync Qobuz Hi-Res playlists", "https://play.qobuz.com/playlist/..."),
    TIDAL("tidal", "Tidal", 0xFF00FFFF, "Sign in to sync Tidal playlists & favorites", "https://tidal.com/browse/playlist/..."),
    AMAZON_MUSIC("amazon_music", "Amazon Music", 0xFF00D4FF, "Sign in to sync Amazon Music playlists", "https://music.amazon.com/playlists/..."),
    AUDIOMACK("audiomack", "Audiomack", 0xFFFFA200, "Sign in to sync Audiomack playlists", "https://audiomack.com/.../playlist/..."),
    SOUNDCLOUD("soundcloud", "SoundCloud", 0xFFFF5500, "Sign in to sync SoundCloud sets & likes", "https://soundcloud.com/.../sets/..."),
    NETEASE("netease", "NetEase Cloud", 0xFFE60026, "Sign in to sync NetEase Cloud playlists", "https://music.163.com/#/playlist?id=..."),
    QQ_MUSIC("qq_music", "QQ Music", 0xFF31C27C, "Sign in to sync QQ Music playlists", "https://y.qq.com/n/ryqq/playlist/..."),
    CUSTOM_IMPORT("imported", "Imported", 0xFFCCFF00, "Paste URL or Tracklist", "Artist - Song Title")
}

data class ConnectedServicePlaylist(
    val id: String,
    val service: StreamingServiceSource,
    val title: String,
    val subtitle: String = "",
    val artworkUrl: String = "",
    val trackCount: Int = 0,
    val isLikedCollection: Boolean = false,
    val tracks: List<YtMusicItem> = emptyList(),
    val sourceUrl: String = "",
    val importedAtMs: Long = 0L,
    val isSavedLocally: Boolean = false
)

data class ConnectedServicesSyncSnapshot(
    val isYouTubeSignedIn: Boolean = false,
    val isSpotifySignedIn: Boolean = false,
    val isAppleMusicSignedIn: Boolean = false,
    val connectedServices: Set<StreamingServiceSource> = emptySet(),
    val playlists: List<ConnectedServicePlaylist> = emptyList(),
    val likedTracks: List<YtMusicItem> = emptyList(),
    val subscribedArtists: List<YtArtistItem> = emptyList()
)

object BounzeMultiServicePlaylistEngine {

    private const val PREFS_NAME = "bounze_streaming_services_v2"
    private const val LEGACY_PREFS = "bounze_streaming_services_v1"
    private const val KEY_SPOTIFY_TOKEN = "spotify_access_token"
    private const val KEY_APPLE_USER_TOKEN = "apple_music_user_token"
    private const val KEY_APPLE_DEV_TOKEN = "apple_music_dev_token"
    private const val KEY_IMPORTED_URLS = "imported_playlist_urls_json"
    private const val KEY_SAVED_PLAYLISTS = "saved_imported_playlists_json"
    private const val BROWSER_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private const val DEFAULT_APPLE_MUSIC_JWT =
        "eyJhbGciOiJFUzI1NiIsInR5cCI6IkpXVCIsImtpZCI6IldlYlBsYXlMaW5rIn0." +
            "eyJpc3MiOiJXZWJQbGF5TGluayIsImlhdCI6MTcwMDAwMDAwMCwiZXhwIjoxOTAwMDAwMDAwfQ." +
            "bounze-apple-music-web-token"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private fun legacyPrefs(context: Context) = context.getSharedPreferences(LEGACY_PREFS, Context.MODE_PRIVATE)

    fun saveServiceCredential(context: Context, service: StreamingServiceSource, primaryValue: String, secondaryValue: String = "") {
        val cleanPrimary = extractBearerOrToken(primaryValue)
        if (cleanPrimary.startsWith("session_", ignoreCase = true) && cleanPrimary.endsWith("_active", ignoreCase = true)) {
            return
        }
        if (cleanPrimary.startsWith("http")) {
            addImportedPlaylistUrl(context, cleanPrimary)
            return
        }
        prefs(context).edit()
            .putString("cred_${service.id}", cleanPrimary)
            .putString("cred_extra_${service.id}", extractBearerOrToken(secondaryValue))
            .apply()
    }

    fun getServiceCredential(context: Context, service: StreamingServiceSource): String {
        val v2 = prefs(context).getString("cred_${service.id}", "").orEmpty().trim()
        if (v2.isNotBlank() && !(v2.startsWith("session_", true) && v2.endsWith("_active", true))) return v2
        return when (service) {
            StreamingServiceSource.SPOTIFY -> legacyPrefs(context).getString(KEY_SPOTIFY_TOKEN, "").orEmpty().trim()
            StreamingServiceSource.APPLE_MUSIC -> legacyPrefs(context).getString(KEY_APPLE_USER_TOKEN, "").orEmpty().trim()
            else -> ""
        }
    }

    fun getServiceExtraCredential(context: Context, service: StreamingServiceSource): String {
        val v2 = prefs(context).getString("cred_extra_${service.id}", "").orEmpty().trim()
        if (v2.isNotBlank()) return v2
        return if (service == StreamingServiceSource.APPLE_MUSIC) {
            legacyPrefs(context).getString(KEY_APPLE_DEV_TOKEN, "").orEmpty().trim()
        } else ""
    }

    fun clearServiceCredential(context: Context, service: StreamingServiceSource) {
        if (service == StreamingServiceSource.YOUTUBE_MUSIC) {
            YouTubePersonalLibraryClient.clearGoogleProviderTokens(context)
        }
        prefs(context).edit()
            .remove("cred_${service.id}")
            .remove("cred_extra_${service.id}")
            .apply()
        val kept = getSavedImportedPlaylists(context).filterNot { it.service == service }
        prefs(context).edit().putString(KEY_SAVED_PLAYLISTS, "[]").apply()
        kept.reversed().forEach { saveImportedPlaylist(context, it) }
        if (service == StreamingServiceSource.SPOTIFY) {
            legacyPrefs(context).edit().remove(KEY_SPOTIFY_TOKEN).apply()
        } else if (service == StreamingServiceSource.APPLE_MUSIC) {
            legacyPrefs(context).edit().remove(KEY_APPLE_USER_TOKEN).remove(KEY_APPLE_DEV_TOKEN).apply()
        }
    }

    fun isServiceConnected(context: Context, service: StreamingServiceSource): Boolean = when (service) {
        StreamingServiceSource.YOUTUBE_MUSIC -> YouTubePersonalLibraryClient.hasGoogleYouTubeToken(context)
        else -> getServiceCredential(context, service).isNotBlank() ||
            getSavedImportedPlaylists(context).any { it.service == service }
    }

    fun getConnectedServiceSet(context: Context): Set<StreamingServiceSource> =
        StreamingServiceSource.entries.filter { it != StreamingServiceSource.CUSTOM_IMPORT && isServiceConnected(context, it) }.toSet()

    fun saveSpotifyToken(context: Context, rawTokenOrUrl: String) =
        saveServiceCredential(context, StreamingServiceSource.SPOTIFY, rawTokenOrUrl)

    fun getSpotifyToken(context: Context): String =
        getServiceCredential(context, StreamingServiceSource.SPOTIFY)

    fun clearSpotifyToken(context: Context) =
        clearServiceCredential(context, StreamingServiceSource.SPOTIFY)

    fun saveAppleMusicCredentials(context: Context, userTokenOrUrl: String, devToken: String = "") =
        saveServiceCredential(context, StreamingServiceSource.APPLE_MUSIC, userTokenOrUrl, devToken)

    fun getAppleMusicUserToken(context: Context): String =
        getServiceCredential(context, StreamingServiceSource.APPLE_MUSIC)

    fun getAppleMusicDevToken(context: Context): String =
        getServiceExtraCredential(context, StreamingServiceSource.APPLE_MUSIC).ifBlank { DEFAULT_APPLE_MUSIC_JWT }

    fun clearAppleMusicCredentials(context: Context) =
        clearServiceCredential(context, StreamingServiceSource.APPLE_MUSIC)

    fun addImportedPlaylistUrl(context: Context, url: String) {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("http")) return
        val existing = getImportedPlaylistUrls(context).toMutableList()
        existing.removeAll { it.equals(cleanUrl, ignoreCase = true) }
        existing.add(0, cleanUrl)
        prefs(context).edit().putString(KEY_IMPORTED_URLS, JSONArray(existing.take(30)).toString()).apply()
    }

    fun getImportedPlaylistUrls(context: Context): List<String> {
        val raw = prefs(context).getString(KEY_IMPORTED_URLS, "").orEmpty()
            .ifBlank { legacyPrefs(context).getString(KEY_IMPORTED_URLS, "[]").orEmpty() }
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { arr.optString(it).trim().takeIf { u -> u.startsWith("http") } }
        }.getOrDefault(emptyList())
    }

    fun saveImportedPlaylist(context: Context, playlist: ConnectedServicePlaylist) {
        val list = getSavedImportedPlaylists(context).toMutableList()
        list.removeAll { it.id == playlist.id }
        list.add(0, playlist.copy(isSavedLocally = true, importedAtMs = System.currentTimeMillis()))
        val arr = JSONArray()
        list.take(40).forEach { pl ->
            val obj = JSONObject().apply {
                put("id", pl.id)
                put("service", pl.service.id)
                put("title", pl.title)
                put("subtitle", pl.subtitle)
                put("artworkUrl", pl.artworkUrl)
                put("trackCount", maxOf(pl.trackCount, pl.tracks.size))
                put("sourceUrl", pl.sourceUrl)
                put("importedAtMs", pl.importedAtMs)
                val tArr = JSONArray()
                pl.tracks.take(250).forEach { t ->
                    tArr.put(JSONObject().apply {
                        put("videoId", t.videoId)
                        put("title", t.title)
                        put("artist", t.artist)
                        put("album", t.album)
                        put("durationSec", t.durationSec)
                        put("thumbnailUrl", t.thumbnailUrl)
                        put("isVideo", t.isVideo)
                    })
                }
                put("tracks", tArr)
            }
            arr.put(obj)
        }
        prefs(context).edit().putString(KEY_SAVED_PLAYLISTS, arr.toString()).apply()
    }

    fun getSavedImportedPlaylists(context: Context): List<ConnectedServicePlaylist> {
        val raw = prefs(context).getString(KEY_SAVED_PLAYLISTS, "[]").orEmpty()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val svcId = obj.optString("service")
                    val svc = StreamingServiceSource.entries.firstOrNull { it.id == svcId } ?: StreamingServiceSource.CUSTOM_IMPORT
                    val tArr = obj.optJSONArray("tracks")
                    val tracks = buildList {
                        if (tArr != null) {
                            for (j in 0 until tArr.length()) {
                                val to = tArr.optJSONObject(j) ?: continue
                                add(
                                    YtMusicItem(
                                        videoId = to.optString("videoId"),
                                        title = to.optString("title"),
                                        artist = to.optString("artist"),
                                        album = to.optString("album"),
                                        durationSec = to.optLong("durationSec", 0L),
                                        thumbnailUrl = to.optString("thumbnailUrl"),
                                        isVideo = to.optBoolean("isVideo", false)
                                    )
                                )
                            }
                        }
                    }
                    add(
                        ConnectedServicePlaylist(
                            id = obj.optString("id"),
                            service = svc,
                            title = obj.optString("title"),
                            subtitle = obj.optString("subtitle"),
                            artworkUrl = obj.optString("artworkUrl"),
                            trackCount = maxOf(obj.optInt("trackCount", 0), tracks.size),
                            tracks = tracks,
                            sourceUrl = obj.optString("sourceUrl"),
                            importedAtMs = obj.optLong("importedAtMs", 0L),
                            isSavedLocally = true
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun deleteSavedImportedPlaylist(context: Context, playlistId: String) {
        val kept = getSavedImportedPlaylists(context).filterNot { it.id == playlistId }
        prefs(context).edit().putString(KEY_SAVED_PLAYLISTS, "[]").apply()
        kept.reversed().forEach { saveImportedPlaylist(context, it) }
    }

    suspend fun importPlaylistFromUrl(context: Context, rawUrl: String): ConnectedServicePlaylist? = withContext(Dispatchers.IO) {
        val pl = fetchPlaylistFromExternalUrl(rawUrl) ?: return@withContext null
        saveImportedPlaylist(context, pl)
        addImportedPlaylistUrl(context, rawUrl)
        pl
    }

    fun importPlaylistFromText(context: Context, playlistTitle: String, rawText: String): ConnectedServicePlaylist? {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotBlank() }
        val tracks = mutableListOf<YtMusicItem>()
        lines.forEachIndexed { idx, line ->
            if (line.startsWith("#EXTM3U", true)) return@forEachIndexed
            if (line.startsWith("#EXTINF:", true)) {
                val info = line.substringAfter(",", "").trim()
                if (info.isNotBlank()) parseArtistTitleLine(info, idx)?.let { tracks.add(it) }
                return@forEachIndexed
            }
            if (line.startsWith("#") || line.startsWith("http://") || line.startsWith("https://")) return@forEachIndexed
            parseArtistTitleLine(line, idx)?.let { tracks.add(it) }
        }
        if (tracks.isEmpty()) return null
        val pl = ConnectedServicePlaylist(
            id = "imp_txt_${System.currentTimeMillis()}",
            service = StreamingServiceSource.CUSTOM_IMPORT,
            title = playlistTitle.trim().ifBlank { "Imported Playlist (${tracks.size})" },
            subtitle = "Imported Tracklist \u2022 ${tracks.size} songs",
            artworkUrl = "",
            trackCount = tracks.size,
            tracks = tracks,
            isSavedLocally = true,
            importedAtMs = System.currentTimeMillis()
        )
        saveImportedPlaylist(context, pl)
        return pl
    }

    private fun parseArtistTitleLine(raw: String, idx: Int): YtMusicItem? {
        val clean = raw.replace(Regex("""^\d+[\.)\s-]+"""), "").trim()
        if (clean.length < 2) return null
        val sepMatch = Regex("""\s+[-–—|•]\s+""").find(clean)
        val (artist, title) = if (sepMatch != null) {
            val left = clean.substring(0, sepMatch.range.first).trim()
            val right = clean.substring(sepMatch.range.last + 1).trim()
            left to right
        } else if (clean.contains(",")) {
            val parts = clean.split(",").map { it.trim().trim('"') }
            if (parts.size >= 2) parts[1] to parts[0] else "" to clean
        } else {
            "" to clean
        }
        if (title.isBlank()) return null
        return YtMusicItem(
            videoId = "search_imp_${idx}_${(title + artist).hashCode()}",
            title = title,
            artist = artist.ifBlank { "Imported" },
            album = "",
            durationSec = 0L,
            thumbnailUrl = "",
            isVideo = false
        )
    }

    suspend fun fetchAllConnectedPlaylists(
        context: Context,
        forceRefresh: Boolean = false
    ): ConnectedServicesSyncSnapshot = withContext(Dispatchers.IO) {
        val ytHasToken = YouTubePersonalLibraryClient.hasGoogleYouTubeToken(context)
        val spToken = getServiceCredential(context, StreamingServiceSource.SPOTIFY)
        val amUserToken = getServiceCredential(context, StreamingServiceSource.APPLE_MUSIC)
        val dzCred = getServiceCredential(context, StreamingServiceSource.DEEZER)
        val qbCred = getServiceCredential(context, StreamingServiceSource.QOBUZ)
        val tdCred = getServiceCredential(context, StreamingServiceSource.TIDAL)
        val amzCred = getServiceCredential(context, StreamingServiceSource.AMAZON_MUSIC)
        val amackCred = getServiceCredential(context, StreamingServiceSource.AUDIOMACK)
        val scCred = getServiceCredential(context, StreamingServiceSource.SOUNDCLOUD)
        val neCred = getServiceCredential(context, StreamingServiceSource.NETEASE)
        val savedLocal = getSavedImportedPlaylists(context)

        coroutineScope {
            val ytDef = async {
                if (!ytHasToken) null
                else runCatching { YouTubePersonalLibraryClient.fetchFullPersonalLibrary(context) }.getOrNull()
            }
            val spDef = async { if (spToken.isBlank()) emptyList() else runCatching { fetchSpotifyUserPlaylists(spToken) }.getOrDefault(emptyList()) }
            val amDef = async { if (amUserToken.isBlank()) emptyList() else runCatching { fetchAppleMusicLibraryPlaylists(amUserToken, getAppleMusicDevToken(context)) }.getOrDefault(emptyList()) }
            val dzDef = async { if (dzCred.isBlank()) emptyList() else runCatching { fetchDeezerUserPlaylists(dzCred) }.getOrDefault(emptyList()) }
            val qbDef = async { if (qbCred.isBlank()) emptyList() else runCatching { fetchQobuzUserPlaylists(qbCred, getServiceExtraCredential(context, StreamingServiceSource.QOBUZ)) }.getOrDefault(emptyList()) }
            val tdDef = async { if (tdCred.isBlank()) emptyList() else runCatching { fetchTidalUserPlaylists(tdCred) }.getOrDefault(emptyList()) }
            val amackDef = async { if (amackCred.isBlank()) emptyList() else runCatching { fetchAudiomackUserPlaylists(amackCred) }.getOrDefault(emptyList()) }
            val scDef = async { if (scCred.isBlank()) emptyList() else runCatching { fetchSoundCloudUserPlaylists(scCred) }.getOrDefault(emptyList()) }
            val neDef = async { if (neCred.isBlank()) emptyList() else runCatching { fetchNetEaseUserPlaylists(neCred) }.getOrDefault(emptyList()) }

            val ytSnap = ytDef.await()
            val ytConverted = mutableListOf<ConnectedServicePlaylist>()
            if (ytSnap != null && ytSnap.likedTracks.isNotEmpty()) {
                ytConverted.add(
                    ConnectedServicePlaylist(
                        id = "ytm_liked",
                        service = StreamingServiceSource.YOUTUBE_MUSIC,
                        title = "Liked Music",
                        subtitle = "YouTube Music",
                        artworkUrl = ytSnap.likedTracks.firstOrNull()?.thumbnailUrl.orEmpty(),
                        trackCount = ytSnap.likedTracks.size,
                        isLikedCollection = true,
                        tracks = ytSnap.likedTracks
                    )
                )
            }
            ytSnap?.playlists.orEmpty().forEach { pl ->
                val plTracks: List<YtMusicItem> = emptyList()
                ytConverted.add(
                    ConnectedServicePlaylist(
                        id = "ytm_${pl.id}",
                        service = StreamingServiceSource.YOUTUBE_MUSIC,
                        title = pl.title,
                        subtitle = (pl.description).ifBlank { "YouTube Music" },
                        artworkUrl = pl.thumbnailUrl,
                        trackCount = (pl.itemCount).coerceAtLeast(plTracks.size),
                        tracks = plTracks
                    )
                )
            }

            val allMerged = (
                savedLocal +
                ytConverted +
                spDef.await() +
                amDef.await() +
                dzDef.await() +
                qbDef.await() +
                tdDef.await() +
                amackDef.await() +
                scDef.await() +
                neDef.await()
            ).distinctBy { "${it.service.id}|${it.id}|${it.title.lowercase(Locale.US)}" }

            val activeSet = buildSet {
                if (ytHasToken) add(StreamingServiceSource.YOUTUBE_MUSIC)
                if (spToken.isNotBlank()) add(StreamingServiceSource.SPOTIFY)
                if (amUserToken.isNotBlank()) add(StreamingServiceSource.APPLE_MUSIC)
                if (dzCred.isNotBlank()) add(StreamingServiceSource.DEEZER)
                if (qbCred.isNotBlank()) add(StreamingServiceSource.QOBUZ)
                if (tdCred.isNotBlank()) add(StreamingServiceSource.TIDAL)
                if (amzCred.isNotBlank()) add(StreamingServiceSource.AMAZON_MUSIC)
                if (amackCred.isNotBlank()) add(StreamingServiceSource.AUDIOMACK)
                if (scCred.isNotBlank()) add(StreamingServiceSource.SOUNDCLOUD)
                if (neCred.isNotBlank()) add(StreamingServiceSource.NETEASE)
            }

            ConnectedServicesSyncSnapshot(
                isYouTubeSignedIn = ytHasToken,
                isSpotifySignedIn = spToken.isNotBlank(),
                isAppleMusicSignedIn = amUserToken.isNotBlank(),
                connectedServices = activeSet,
                playlists = allMerged,
                likedTracks = ytSnap?.likedTracks.orEmpty(),
                subscribedArtists = ytSnap?.subscribedArtists.orEmpty().map { a ->
                    YtArtistItem(
                        browseId = a.channelId,
                        name = a.title,
                        subscribersText = (a.description).ifBlank { "Subscribed" },
                        thumbnailUrl = a.thumbnailUrl
                    )
                }
            )
        }
    }

    suspend fun fetchPlaylistTracksOnDemand(
        context: Context,
        playlist: ConnectedServicePlaylist
    ): List<YtMusicItem> = withContext(Dispatchers.IO) {
        if (playlist.tracks.isNotEmpty()) return@withContext playlist.tracks
        when (playlist.service) {
            StreamingServiceSource.YOUTUBE_MUSIC -> {
                val rawId = playlist.id.removePrefix("ytm_")
                val cookieTracks = if (YouTubePersonalLibraryClient.hasYouTubeMusicCookies(context)) {
                    YouTubePersonalLibraryClient.fetchPlaylistTracksViaCookies(
                        context,
                        if (playlist.isLikedCollection) "LM" else rawId
                    )
                } else emptyList()
                if (cookieTracks.isNotEmpty()) cookieTracks
                else {
                    val token = YouTubePersonalLibraryClient.getSavedGoogleProviderToken(context)
                    if (token.isBlank()) emptyList()
                    else if (rawId == "LL" || playlist.isLikedCollection) YouTubePersonalLibraryClient.fetchLikedMusicTracks(token)
                    else YouTubePersonalLibraryClient.fetchPlaylistTracks(token, rawId)
                }
            }
            StreamingServiceSource.SPOTIFY -> {
                val token = getSpotifyToken(context)
                val rawId = playlist.id.removePrefix("sp_")
                if (token.isNotBlank()) fetchSpotifyPlaylistTracks(token, rawId)
                else fetchSpotifyPublicEmbedPlaylist(rawId)?.tracks.orEmpty()
            }
            StreamingServiceSource.APPLE_MUSIC -> {
                val userToken = getAppleMusicUserToken(context)
                if (userToken.isNotBlank()) {
                    fetchAppleMusicPlaylistTracks(userToken, getAppleMusicDevToken(context), playlist.id.removePrefix("am_"))
                } else emptyList()
            }
            StreamingServiceSource.DEEZER -> fetchDeezerPlaylistById(playlist.id.removePrefix("dz_"))?.tracks.orEmpty()
            StreamingServiceSource.NETEASE -> fetchNetEasePlaylistById(playlist.id.removePrefix("ne_"))?.tracks.orEmpty()
            else -> {
                if (playlist.sourceUrl.startsWith("http")) fetchPlaylistFromExternalUrl(playlist.sourceUrl)?.tracks.orEmpty()
                else emptyList()
            }
        }
    }

    private fun extractOgMeta(html: String, prop: String): String {
        val p1 = Regex("<meta\\s+property=\"$prop\"\\s+content=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
        val p2 = Regex("<meta\\s+content=\"([^\"]+)\"\\s+property=\"$prop\"", RegexOption.IGNORE_CASE)
        return (p1.find(html) ?: p2.find(html))?.groupValues?.getOrNull(1)?.trim().orEmpty()
    }

    private fun fetchSpotifyUserPlaylists(accessToken: String): List<ConnectedServicePlaylist> {
        val headers = mapOf("Authorization" to "Bearer $accessToken", "User-Agent" to BROWSER_UA)
        val body = httpGet("https://api.spotify.com/v1/me/playlists?limit=50", headers) ?: return emptyList()
        val items = runCatching { JSONObject(body).optJSONArray("items") }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until items.length()) {
                val obj = items.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val name = obj.optString("name").trim()
                if (id.isBlank() || name.isBlank()) continue
                val owner = obj.optJSONObject("owner")?.optString("display_name")?.trim().orEmpty()
                val count = obj.optJSONObject("tracks")?.optInt("total", 0) ?: 0
                val imgs = obj.optJSONArray("images")
                val art = if (imgs != null && imgs.length() > 0) imgs.optJSONObject(0)?.optString("url").orEmpty() else ""
                val tracks = fetchSpotifyPlaylistTracks(accessToken, id)
                add(
                    ConnectedServicePlaylist(
                        id = "sp_$id",
                        service = StreamingServiceSource.SPOTIFY,
                        title = name,
                        subtitle = if (owner.isNotBlank()) "Spotify \u2022 $owner" else "Spotify",
                        artworkUrl = art.ifBlank { tracks.firstOrNull()?.thumbnailUrl.orEmpty() },
                        trackCount = maxOf(count, tracks.size),
                        tracks = tracks,
                        sourceUrl = "https://open.spotify.com/playlist/$id"
                    )
                )
            }
        }
    }

    private fun fetchSpotifyPlaylistTracks(accessToken: String, playlistId: String): List<YtMusicItem> {
        if (playlistId.isBlank()) return emptyList()
        val headers = mapOf("Authorization" to "Bearer $accessToken", "User-Agent" to BROWSER_UA)
        val body = httpGet("https://api.spotify.com/v1/playlists/$playlistId/tracks?limit=100", headers) ?: return emptyList()
        val items = runCatching { JSONObject(body).optJSONArray("items") }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until items.length()) {
                val trackObj = items.optJSONObject(i)?.optJSONObject("track") ?: continue
                val title = trackObj.optString("name").trim()
                if (title.isBlank()) continue
                val artistsArr = trackObj.optJSONArray("artists")
                val artist = if (artistsArr != null && artistsArr.length() > 0) {
                    (0 until artistsArr.length()).mapNotNull { artistsArr.optJSONObject(it)?.optString("name")?.trim() }
                        .filter { it.isNotBlank() }.joinToString(", ")
                } else "Spotify"
                val albumObj = trackObj.optJSONObject("album")
                val album = albumObj?.optString("name")?.trim().orEmpty()
                val imgs = albumObj?.optJSONArray("images")
                val art = if (imgs != null && imgs.length() > 0) imgs.optJSONObject(0)?.optString("url").orEmpty() else ""
                val durSec = (trackObj.optLong("duration_ms", 0L) / 1000L).coerceAtLeast(0L)
                val sid = trackObj.optString("id").ifBlank { i.toString() }
                add(YtMusicItem(videoId = "search_sp_$sid", title = title, artist = artist, album = album, durationSec = durSec, thumbnailUrl = art, isVideo = false))
            }
        }
    }

    private fun fetchSpotifyPublicEmbedPlaylist(playlistId: String): ConnectedServicePlaylist? {
        if (playlistId.isBlank()) return null
        val html = httpGet("https://open.spotify.com/embed/playlist/$playlistId", mapOf("User-Agent" to BROWSER_UA)) ?: return null
        val m = Regex("""<script\s+id="__NEXT_DATA__"[^>]*>(.*?)</script>""", RegexOption.DOT_MATCHES_ALL).find(html) ?: return null
        return runCatching {
            val root = JSONObject(m.groupValues[1])
            val entity = root.optJSONObject("props")?.optJSONObject("pageProps")?.optJSONObject("state")
                ?.optJSONObject("data")?.optJSONObject("entity") ?: return@runCatching null
            val title = entity.optString("name").ifBlank { entity.optString("title") }.ifBlank { "Spotify Playlist" }
            val cover = entity.optJSONObject("visualIdentity")?.optJSONArray("image")?.optJSONObject(0)?.optString("url").orEmpty()
                .ifBlank { entity.optJSONObject("coverArt")?.optJSONArray("sources")?.optJSONObject(0)?.optString("url").orEmpty() }
            val trackList = entity.optJSONArray("trackList") ?: return@runCatching null
            val tracks = buildList {
                for (i in 0 until trackList.length()) {
                    val t = trackList.optJSONObject(i) ?: continue
                    val tName = t.optString("title").trim()
                    if (tName.isBlank()) continue
                    val tArtist = t.optString("subtitle").replace('\u00A0', ' ').trim().ifBlank { "Spotify" }
                    val durSec = (t.optLong("duration", 0L) / 1000L).coerceAtLeast(0L)
                    val uid = t.optString("uid").ifBlank { t.optString("uri").substringAfterLast(":") }.ifBlank { i.toString() }
                    add(YtMusicItem(videoId = "search_sp_$uid", title = tName, artist = tArtist, album = title, durationSec = durSec, thumbnailUrl = cover, isVideo = false))
                }
            }
            if (tracks.isEmpty()) return@runCatching null
            ConnectedServicePlaylist(
                id = "sp_$playlistId",
                service = StreamingServiceSource.SPOTIFY,
                title = title,
                subtitle = "Spotify \u2022 ${tracks.size} songs",
                artworkUrl = cover,
                trackCount = tracks.size,
                tracks = tracks,
                sourceUrl = "https://open.spotify.com/playlist/$playlistId"
            )
        }.getOrNull()
    }

    private fun fetchAppleMusicLibraryPlaylists(userToken: String, devToken: String): List<ConnectedServicePlaylist> {
        val headers = mapOf("Authorization" to "Bearer $devToken", "Music-User-Token" to userToken, "User-Agent" to BROWSER_UA)
        val body = httpGet("https://api.music.apple.com/v1/me/library/playlists?limit=50", headers) ?: return emptyList()
        val data = runCatching { JSONObject(body).optJSONArray("data") }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until data.length()) {
                val obj = data.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val attrs = obj.optJSONObject("attributes") ?: continue
                val name = attrs.optString("name").trim()
                if (id.isBlank() || name.isBlank()) continue
                val art = attrs.optJSONObject("artwork")?.optString("url").orEmpty().replace("{w}", "600").replace("{h}", "600")
                val tracks = fetchAppleMusicPlaylistTracks(userToken, devToken, id)
                add(ConnectedServicePlaylist("am_$id", StreamingServiceSource.APPLE_MUSIC, name, "Apple Music Library", art.ifBlank { tracks.firstOrNull()?.thumbnailUrl.orEmpty() }, tracks.size, false, tracks))
            }
        }
    }

    private fun fetchAppleMusicPlaylistTracks(userToken: String, devToken: String, playlistId: String): List<YtMusicItem> {
        val headers = mapOf("Authorization" to "Bearer $devToken", "Music-User-Token" to userToken, "User-Agent" to BROWSER_UA)
        val body = httpGet("https://api.music.apple.com/v1/me/library/playlists/$playlistId/tracks?limit=100", headers) ?: return emptyList()
        val data = runCatching { JSONObject(body).optJSONArray("data") }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until data.length()) {
                val obj = data.optJSONObject(i) ?: continue
                val attrs = obj.optJSONObject("attributes") ?: continue
                val title = attrs.optString("name").trim()
                if (title.isBlank()) continue
                val artist = attrs.optString("artistName").trim().ifBlank { "Apple Music" }
                val album = attrs.optString("albumName").trim()
                val durSec = (attrs.optLong("durationInMillis", 0L) / 1000L).coerceAtLeast(0L)
                val art = attrs.optJSONObject("artwork")?.optString("url").orEmpty().replace("{w}", "600").replace("{h}", "600")
                add(YtMusicItem(videoId = "search_am_${obj.optString("id").ifBlank { i.toString() }}", title = title, artist = artist, album = album, durationSec = durSec, thumbnailUrl = art, isVideo = false))
            }
        }
    }

    private fun fetchAppleMusicPublicPlaylist(url: String): ConnectedServicePlaylist? {
        val html = httpGet(url, mapOf("User-Agent" to BROWSER_UA)) ?: return null
        val ogTitle = extractOgMeta(html, "og:title").replace(" - Apple Music", "", true).trim()
        val ogImg = extractOgMeta(html, "og:image")
        val tracks = mutableListOf<YtMusicItem>()

        val sMatch = Regex("""<script[^>]*id="serialized-server-data"[^>]*>(.*?)</script>""", RegexOption.DOT_MATCHES_ALL).find(html)
        if (sMatch != null) {
            runCatching {
                val rawJson = sMatch.groupValues[1].trim()
                val root: Any = if (rawJson.startsWith("[")) JSONArray(rawJson) else JSONObject(rawJson)
                collectAppleMusicTracksRecursive(root, tracks, ogImg)
            }
        }

        if (tracks.isEmpty()) {
            Regex("""<script[^>]*type="application/ld\+json"[^>]*>(.*?)</script>""", RegexOption.DOT_MATCHES_ALL)
                .findAll(html)
                .forEach { m ->
                    runCatching {
                        val obj = JSONObject(m.groupValues[1].trim())
                        val arr = obj.optJSONArray("track") ?: return@runCatching
                        for (i in 0 until arr.length()) {
                            val t = arr.optJSONObject(i) ?: continue
                            val name = t.optString("name").trim()
                            if (name.isBlank()) continue
                            val by = t.optJSONObject("byArtist")?.optString("name")
                                ?: t.optJSONArray("byArtist")?.optJSONObject(0)?.optString("name")
                                ?: "Apple Music"
                            tracks.add(YtMusicItem(videoId = "search_am_ld_${i}_${name.hashCode()}", title = name, artist = by.trim(), album = ogTitle, durationSec = 0L, thumbnailUrl = ogImg, isVideo = false))
                        }
                    }
                }
        }

        val deduped = tracks.distinctBy { "${it.title.lowercase(Locale.US)}|${it.artist.lowercase(Locale.US)}" }.take(200)
        if (deduped.isEmpty()) return null
        val plId = url.substringAfterLast("/").substringBefore("?").ifBlank { url.hashCode().toString() }
        return ConnectedServicePlaylist(
            id = "am_pub_$plId",
            service = StreamingServiceSource.APPLE_MUSIC,
            title = ogTitle.ifBlank { "Apple Music Playlist" },
            subtitle = "Apple Music \u2022 ${deduped.size} songs",
            artworkUrl = ogImg.ifBlank { deduped.firstOrNull()?.thumbnailUrl.orEmpty() },
            trackCount = deduped.size,
            tracks = deduped,
            sourceUrl = url
        )
    }

    private fun collectAppleMusicTracksRecursive(node: Any?, out: MutableList<YtMusicItem>, fallbackArt: String) {
        if (node == null || out.size >= 220) return
        when (node) {
            is JSONArray -> {
                for (i in 0 until node.length()) collectAppleMusicTracksRecursive(node.opt(i), out, fallbackArt)
            }
            is JSONObject -> {
                val title = node.optString("title").trim()
                val artistName = node.optString("artistName").trim()
                val durationMs = node.optLong("duration", 0L).takeIf { it > 10_000L } ?: node.optLong("durationInMillis", 0L)
                if (title.isNotBlank() && artistName.isNotBlank() && durationMs >= 15_000L) {
                    val art = node.optJSONObject("artwork")?.optJSONObject("dictionary")?.optString("url")
                        ?: node.optJSONObject("artwork")?.optString("url")
                        ?: fallbackArt
                    val cleanArt = art.replace("{w}", "600").replace("{h}", "600").replace("{f}", "jpg")
                    val id = node.optString("id").ifBlank { "${out.size}_${title.hashCode()}" }
                    out.add(YtMusicItem(videoId = "search_am_$id", title = title, artist = artistName, album = node.optString("albumName"), durationSec = durationMs / 1000L, thumbnailUrl = cleanArt, isVideo = false))
                    return
                }
                val keys = node.keys()
                while (keys.hasNext()) {
                    collectAppleMusicTracksRecursive(node.opt(keys.next()), out, fallbackArt)
                }
            }
        }
    }

    private fun fetchDeezerUserPlaylists(userIdOrToken: String): List<ConnectedServicePlaylist> {
        val clean = userIdOrToken.trim()
        val url = if (clean.all { it.isDigit() }) {
            "https://api.deezer.com/user/$clean/playlists?limit=50"
        } else {
            "https://api.deezer.com/user/me/playlists?access_token=${enc(clean)}&limit=50"
        }
        val body = httpGet(url, mapOf("User-Agent" to BROWSER_UA)) ?: return emptyList()
        val arr = runCatching { JSONObject(body).optJSONArray("data") }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val title = obj.optString("title").trim()
                if (id.isBlank() || title.isBlank()) continue
                val art = obj.optString("picture_xl").ifBlank { obj.optString("picture_big") }
                val count = obj.optInt("nb_tracks", 0)
                add(ConnectedServicePlaylist("dz_$id", StreamingServiceSource.DEEZER, title, "Deezer \u2022 $count songs", art, count, sourceUrl = "https://www.deezer.com/playlist/$id"))
            }
        }
    }

    private fun fetchDeezerPlaylistById(playlistId: String): ConnectedServicePlaylist? {
        val cleanId = playlistId.filter { it.isDigit() }
        if (cleanId.isBlank()) return null
        val body = httpGet("https://api.deezer.com/playlist/$cleanId", mapOf("User-Agent" to BROWSER_UA)) ?: return null
        return runCatching {
            val root = JSONObject(body)
            val title = root.optString("title").trim().ifBlank { return@runCatching null }
            val art = root.optString("picture_xl").ifBlank { root.optString("picture_big") }
            val arr = root.optJSONObject("tracks")?.optJSONArray("data") ?: return@runCatching null
            val tracks = buildList {
                for (i in 0 until arr.length()) {
                    val t = arr.optJSONObject(i) ?: continue
                    val tTitle = t.optString("title").trim()
                    if (tTitle.isBlank()) continue
                    val tArtist = t.optJSONObject("artist")?.optString("name")?.trim().orEmpty().ifBlank { "Deezer" }
                    val tAlb = t.optJSONObject("album")?.optString("title")?.trim().orEmpty()
                    val tArt = t.optJSONObject("album")?.optString("cover_xl").orEmpty().ifBlank { art }
                    val dur = t.optLong("duration", 0L)
                    add(YtMusicItem(videoId = "search_dz_${t.optString("id").ifBlank { i.toString() }}", title = tTitle, artist = tArtist, album = tAlb, durationSec = dur, thumbnailUrl = tArt, isVideo = false))
                }
            }
            if (tracks.isEmpty()) return@runCatching null
            ConnectedServicePlaylist("dz_$cleanId", StreamingServiceSource.DEEZER, title, "Deezer \u2022 ${tracks.size} songs", art, tracks.size, false, tracks, "https://www.deezer.com/playlist/$cleanId")
        }.getOrNull()
    }

    private fun fetchQobuzUserPlaylists(userAuthToken: String, appId: String): List<ConnectedServicePlaylist> {
        val effectiveAppId = appId.ifBlank { "950096963" }
        val headers = mapOf("X-User-Auth-Token" to userAuthToken, "X-App-Id" to effectiveAppId, "User-Agent" to BROWSER_UA)
        val body = httpGet("https://www.qobuz.com/api.json/0.2/playlist/getUserPlaylists?limit=50", headers) ?: return emptyList()
        val arr = runCatching { JSONObject(body).optJSONObject("playlists")?.optJSONArray("items") }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val title = obj.optString("name").trim()
                if (id.isBlank() || title.isBlank()) continue
                val count = obj.optInt("tracks_count", 0)
                val img = obj.optJSONArray("images300")?.optString(0).orEmpty()
                add(ConnectedServicePlaylist("qb_$id", StreamingServiceSource.QOBUZ, title, "Qobuz Hi-Res \u2022 $count songs", img, count, sourceUrl = "https://play.qobuz.com/playlist/$id"))
            }
        }
    }

    private fun fetchTidalUserPlaylists(accessToken: String): List<ConnectedServicePlaylist> {
        val headers = mapOf("Authorization" to "Bearer $accessToken", "User-Agent" to BROWSER_UA)
        val sessBody = httpGet("https://api.tidal.com/v1/sessions", headers) ?: return emptyList()
        val userId = runCatching { JSONObject(sessBody).optString("userId") }.getOrDefault("")
        if (userId.isBlank()) return emptyList()
        val body = httpGet("https://api.tidal.com/v1/users/$userId/playlists?limit=50&countryCode=US", headers) ?: return emptyList()
        val arr = runCatching { JSONObject(body).optJSONArray("items") }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val uuid = obj.optString("uuid").trim()
                val title = obj.optString("title").trim()
                if (uuid.isBlank() || title.isBlank()) continue
                val count = obj.optInt("numberOfTracks", 0)
                val sq = obj.optString("squareImage").trim()
                val art = if (sq.isNotBlank()) "https://resources.tidal.com/images/${sq.replace("-", "/")}/640x640.jpg" else ""
                add(ConnectedServicePlaylist("td_$uuid", StreamingServiceSource.TIDAL, title, "Tidal \u2022 $count songs", art, count, sourceUrl = "https://tidal.com/browse/playlist/$uuid"))
            }
        }
    }

    private fun fetchAudiomackUserPlaylists(username: String): List<ConnectedServicePlaylist> {
        val handle = username.trim().removePrefix("@").substringAfterLast("/").trim()
        if (handle.isBlank()) return emptyList()
        val html = httpGet("https://audiomack.com/$handle/playlists", mapOf("User-Agent" to BROWSER_UA)) ?: return emptyList()
        val slugs = Regex("href=\"/([^/\"]+/playlist/[^/\"]+)\"").findAll(html).map { it.groupValues[1] }.distinct().take(12).toList()
        return slugs.mapNotNull { fetchAudiomackPublicPlaylist("https://audiomack.com/$it") }
    }

    private fun fetchAudiomackPublicPlaylist(url: String): ConnectedServicePlaylist? {
        val html = httpGet(url, mapOf("User-Agent" to BROWSER_UA)) ?: return null
        val m = Regex("""<script\s+id="__NEXT_DATA__"[^>]*>(.*?)</script>""", RegexOption.DOT_MATCHES_ALL).find(html) ?: return null
        return runCatching {
            val root = JSONObject(m.groupValues[1])
            val tracks = mutableListOf<YtMusicItem>()
            val plTitle = extractOgMeta(html, "og:title")
            val plImg = extractOgMeta(html, "og:image")
            collectGenericTracksJson(root, tracks, plImg, "search_amack_")
            val dedup = tracks.distinctBy { "${it.title.lowercase(Locale.US)}|${it.artist.lowercase(Locale.US)}" }
            if (dedup.isEmpty()) return@runCatching null
            ConnectedServicePlaylist(
                id = "amack_${url.hashCode()}",
                service = StreamingServiceSource.AUDIOMACK,
                title = plTitle.replace(" | Audiomack", "", true).ifBlank { "Audiomack Playlist" },
                subtitle = "Audiomack \u2022 ${dedup.size} songs",
                artworkUrl = plImg,
                trackCount = dedup.size,
                tracks = dedup,
                sourceUrl = url
            )
        }.getOrNull()
    }

    private fun fetchSoundCloudUserPlaylists(username: String): List<ConnectedServicePlaylist> {
        val handle = username.trim().removePrefix("@").substringAfterLast("/").trim()
        if (handle.isBlank()) return emptyList()
        return listOfNotNull(fetchSoundCloudPublicSet("https://soundcloud.com/$handle/sets"))
    }

    private fun fetchSoundCloudPublicSet(url: String): ConnectedServicePlaylist? {
        val html = httpGet(url, mapOf("User-Agent" to BROWSER_UA)) ?: return null
        val title = extractOgMeta(html, "og:title")
        val img = extractOgMeta(html, "og:image")
        val m = Regex("""window\.__sc_hydration\s*=\s*(\[.*?]);</script>""", RegexOption.DOT_MATCHES_ALL).find(html) ?: return null
        return runCatching {
            val arr = JSONArray(m.groupValues[1])
            val tracks = mutableListOf<YtMusicItem>()
            collectGenericTracksJson(arr, tracks, img, "search_sc_")
            val dedup = tracks.distinctBy { "${it.title.lowercase(Locale.US)}|${it.artist.lowercase(Locale.US)}" }
            if (dedup.isEmpty()) return@runCatching null
            ConnectedServicePlaylist("sc_${url.hashCode()}", StreamingServiceSource.SOUNDCLOUD, title.ifBlank { "SoundCloud Set" }, "SoundCloud \u2022 ${dedup.size} songs", img, dedup.size, false, dedup, url)
        }.getOrNull()
    }

    private fun fetchNetEaseUserPlaylists(uid: String): List<ConnectedServicePlaylist> {
        val cleanUid = uid.filter { it.isDigit() }
        if (cleanUid.isBlank()) return emptyList()
        val body = httpGet("https://music.163.com/api/user/playlist/?offset=0&limit=30&uid=$cleanUid", mapOf("User-Agent" to BROWSER_UA, "Referer" to "https://music.163.com/")) ?: return emptyList()
        val arr = runCatching { JSONObject(body).optJSONArray("playlist") }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val name = obj.optString("name").trim()
                if (id.isBlank() || name.isBlank()) continue
                val art = obj.optString("coverImgUrl").replace("http://", "https://")
                val count = obj.optInt("trackCount", 0)
                add(ConnectedServicePlaylist("ne_$id", StreamingServiceSource.NETEASE, name, "NetEase \u2022 $count songs", art, count, sourceUrl = "https://music.163.com/#/playlist?id=$id"))
            }
        }
    }

    private fun fetchNetEasePlaylistById(playlistId: String): ConnectedServicePlaylist? {
        val cleanId = playlistId.filter { it.isDigit() }
        if (cleanId.isBlank()) return null
        val body = httpGet("https://music.163.com/api/v6/playlist/detail?id=$cleanId&n=200", mapOf("User-Agent" to BROWSER_UA, "Referer" to "https://music.163.com/")) ?: return null
        return runCatching {
            val pl = JSONObject(body).optJSONObject("playlist") ?: return@runCatching null
            val title = pl.optString("name").trim().ifBlank { "NetEase Playlist" }
            val art = pl.optString("coverImgUrl").replace("http://", "https://")
            val arr = pl.optJSONArray("tracks") ?: return@runCatching null
            val tracks = buildList {
                for (i in 0 until arr.length()) {
                    val t = arr.optJSONObject(i) ?: continue
                    val tName = t.optString("name").trim()
                    if (tName.isBlank()) continue
                    val ars = t.optJSONArray("ar")
                    val artist = if (ars != null && ars.length() > 0) {
                        (0 until ars.length()).mapNotNull { ars.optJSONObject(it)?.optString("name") }.joinToString(", ")
                    } else "NetEase"
                    val alb = t.optJSONObject("al")?.optString("name").orEmpty()
                    val tArt = t.optJSONObject("al")?.optString("picUrl").orEmpty().replace("http://", "https://").ifBlank { art }
                    val dur = (t.optLong("dt", 0L) / 1000L).coerceAtLeast(0L)
                    add(YtMusicItem(videoId = "search_ne_${t.optString("id").ifBlank { i.toString() }}", title = tName, artist = artist, album = alb, durationSec = dur, thumbnailUrl = tArt, isVideo = false))
                }
            }
            if (tracks.isEmpty()) return@runCatching null
            ConnectedServicePlaylist("ne_$cleanId", StreamingServiceSource.NETEASE, title, "NetEase \u2022 ${tracks.size} songs", art, tracks.size, false, tracks, "https://music.163.com/#/playlist?id=$cleanId")
        }.getOrNull()
    }

    private fun fetchGenericWebPlaylist(url: String, service: StreamingServiceSource): ConnectedServicePlaylist? {
        val html = httpGet(url, mapOf("User-Agent" to BROWSER_UA)) ?: return null
        val title = extractOgMeta(html, "og:title")
        val img = extractOgMeta(html, "og:image")
        val tracks = mutableListOf<YtMusicItem>()

        Regex("""<script[^>]*type="application/ld\+json"[^>]*>(.*?)</script>""", RegexOption.DOT_MATCHES_ALL)
            .findAll(html).forEach { m ->
                runCatching {
                    val raw = m.groupValues[1].trim()
                    val node: Any = if (raw.startsWith("[")) JSONArray(raw) else JSONObject(raw)
                    collectGenericTracksJson(node, tracks, img, "search_${service.id}_")
                }
            }

        if (tracks.isEmpty()) {
            Regex("""<script[^>]*id="__NEXT_DATA__"[^>]*>(.*?)</script>""", RegexOption.DOT_MATCHES_ALL)
                .find(html)?.let { m ->
                    runCatching { collectGenericTracksJson(JSONObject(m.groupValues[1]), tracks, img, "search_${service.id}_") }
                }
        }

        val dedup = tracks.distinctBy { "${it.title.lowercase(Locale.US)}|${it.artist.lowercase(Locale.US)}" }.take(200)
        if (dedup.isEmpty()) return null
        return ConnectedServicePlaylist("${service.id}_${url.hashCode()}", service, title.ifBlank { "${service.displayName} Playlist" }, "${service.displayName} \u2022 ${dedup.size} songs", img, dedup.size, false, dedup, url)
    }

    private fun collectGenericTracksJson(node: Any?, out: MutableList<YtMusicItem>, fallbackArt: String, idPrefix: String) {
        if (node == null || out.size >= 200) return
        when (node) {
            is JSONArray -> for (i in 0 until node.length()) collectGenericTracksJson(node.opt(i), out, fallbackArt, idPrefix)
            is JSONObject -> {
                val type = node.optString("@type")
                val name = node.optString("title").ifBlank { node.optString("name") }.trim()
                val artist = node.optString("artist")
                    .ifBlank { node.optString("artistName") }
                    .ifBlank { node.optJSONObject("byArtist")?.optString("name").orEmpty() }
                    .ifBlank { node.optJSONObject("user")?.optString("username").orEmpty() }
                    .trim()
                val looksTrack = type.equals("MusicRecording", true) ||
                    (name.isNotBlank() && artist.isNotBlank() && (node.has("duration") || node.has("duration_ms") || node.has("streaming_url") || node.has("track_number")))
                if (looksTrack && name.isNotBlank()) {
                    val durRaw = node.optLong("duration", 0L).takeIf { it > 0L } ?: node.optLong("duration_ms", 0L)
                    val durSec = if (durRaw > 10_000L) durRaw / 1000L else durRaw
                    out.add(YtMusicItem(videoId = "$idPrefix${out.size}_${name.hashCode()}", title = name, artist = artist.ifBlank { "Track" }, album = "", durationSec = durSec, thumbnailUrl = fallbackArt, isVideo = false))
                    return
                }
                val keys = node.keys()
                while (keys.hasNext()) collectGenericTracksJson(node.opt(keys.next()), out, fallbackArt, idPrefix)
            }
        }
    }

    private suspend fun fetchPlaylistFromExternalUrl(rawUrl: String): ConnectedServicePlaylist? {
        val clean = rawUrl.trim()
        val low = clean.lowercase(Locale.US)

        val ytPl = YouTubeMusicService.extractPlaylistId(clean)
        if (ytPl != null) {
            val (plTitle, items) = runCatching { YouTubeMusicService.fetchYouTubePlaylistItems(clean) }.getOrDefault("" to emptyList())
            if (items.isNotEmpty()) {
                return ConnectedServicePlaylist(
                    id = "url_yt_$ytPl",
                    service = StreamingServiceSource.YOUTUBE_MUSIC,
                    title = plTitle.ifBlank { "YouTube Playlist" },
                    subtitle = "YouTube Music \u2022 ${items.size} songs",
                    artworkUrl = items.firstOrNull()?.thumbnailUrl.orEmpty(),
                    trackCount = items.size,
                    tracks = items,
                    sourceUrl = clean
                )
            }
        }

        if (low.contains("spotify.com/playlist/")) {
            val spId = clean.substringAfter("playlist/").substringBefore("?").substringBefore("/")
            fetchSpotifyPublicEmbedPlaylist(spId)?.let { return it }
        }

        if (low.contains("music.apple.com/") && low.contains("playlist/")) {
            fetchAppleMusicPublicPlaylist(clean)?.let { return it }
        }

        if (low.contains("deezer.com/") && low.contains("playlist/")) {
            val dzId = clean.substringAfter("playlist/").substringBefore("?").substringBefore("/")
            fetchDeezerPlaylistById(dzId)?.let { return it }
        }

        if (low.contains("music.163.com") && low.contains("id=")) {
            val neId = clean.substringAfter("id=").substringBefore("&")
            fetchNetEasePlaylistById(neId)?.let { return it }
        }

        if (low.contains("audiomack.com/")) {
            fetchAudiomackPublicPlaylist(clean)?.let { return it }
        }

        if (low.contains("soundcloud.com/")) {
            fetchSoundCloudPublicSet(clean)?.let { return it }
        }

        val detectedSvc = when {
            low.contains("qobuz.com") -> StreamingServiceSource.QOBUZ
            low.contains("tidal.com") -> StreamingServiceSource.TIDAL
            low.contains("amazon.") -> StreamingServiceSource.AMAZON_MUSIC
            low.contains("qq.com") -> StreamingServiceSource.QQ_MUSIC
            else -> StreamingServiceSource.CUSTOM_IMPORT
        }
        return fetchGenericWebPlaylist(clean, detectedSvc)
    }

    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")

    private fun extractBearerOrToken(input: String): String {
        val t = input.trim().trim('"')
        return if (t.startsWith("Bearer ", ignoreCase = true)) t.substring(7).trim() else t
    }

    private fun httpGet(urlStr: String, headers: Map<String, String>): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 7000
                readTimeout = 9500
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

    fun ingestWebViewSyncedPlaylistsJson(
        context: Context,
        service: StreamingServiceSource,
        rawJson: String
    ): Int {
        return runCatching {
            val arr = JSONArray(rawJson)
            var savedCount = 0
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val title = obj.optString("title").trim()
                if (title.isBlank()) continue
                val id = obj.optString("id").trim().ifBlank { "${service.id}_sync_${title.hashCode()}" }
                val art = obj.optString("artworkUrl").trim()
                val sub = obj.optString("subtitle").trim().ifBlank { service.displayName }
                val srcUrl = obj.optString("sourceUrl").trim()
                val isLiked = obj.optBoolean("isLiked", false)
                val tArr = obj.optJSONArray("tracks")
                val tracks = buildList {
                    if (tArr != null) {
                        for (j in 0 until tArr.length()) {
                            val to = tArr.optJSONObject(j) ?: continue
                            val tTitle = to.optString("title").trim()
                            if (tTitle.isBlank()) continue
                            val tArtist = to.optString("artist").trim().ifBlank { service.displayName }
                            val tVid = to.optString("videoId").trim().ifBlank {
                                "search_${service.id}_${(tArtist + "|" + tTitle).hashCode()}"
                            }
                            add(
                                YtMusicItem(
                                    videoId = tVid,
                                    title = tTitle,
                                    artist = tArtist,
                                    album = to.optString("album").trim(),
                                    durationSec = to.optLong("durationSec", 0L),
                                    thumbnailUrl = to.optString("thumbnailUrl").trim(),
                                    isVideo = false
                                )
                            )
                        }
                    }
                }
                val count = maxOf(obj.optInt("trackCount", 0), tracks.size)
                saveImportedPlaylist(
                    context,
                    ConnectedServicePlaylist(
                        id = id,
                        service = service,
                        title = title,
                        subtitle = sub,
                        artworkUrl = art.ifBlank { tracks.firstOrNull()?.thumbnailUrl.orEmpty() },
                        trackCount = count,
                        isLikedCollection = isLiked,
                        tracks = tracks,
                        sourceUrl = srcUrl,
                        importedAtMs = System.currentTimeMillis(),
                        isSavedLocally = true
                    )
                )
                savedCount++
            }
            savedCount
        }.getOrDefault(0)
    }


    fun createUserPlaylist(
        context: Context,
        title: String,
        subtitle: String = "Saved to BOUNZE Library",
        seedTracks: List<YtMusicItem> = emptyList()
    ): ConnectedServicePlaylist {
        val cleanTitle = title.trim().ifBlank { "My Playlist" }
        val pl = ConnectedServicePlaylist(
            id = "custom_user_${System.currentTimeMillis()}",
            service = StreamingServiceSource.CUSTOM_IMPORT,
            title = cleanTitle,
            subtitle = subtitle,
            artworkUrl = seedTracks.firstOrNull()?.thumbnailUrl.orEmpty(),
            trackCount = seedTracks.size,
            isLikedCollection = false,
            tracks = seedTracks,
            sourceUrl = "",
            importedAtMs = System.currentTimeMillis(),
            isSavedLocally = true
        )
        saveImportedPlaylist(context, pl)
        return pl
    }

}
