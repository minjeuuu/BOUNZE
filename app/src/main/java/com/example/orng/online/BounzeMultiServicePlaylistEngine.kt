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

enum class StreamingServiceSource(val id: String, val displayName: String) {
    YOUTUBE_MUSIC("ytm", "YouTube Music"),
    SPOTIFY("spotify", "Spotify"),
    APPLE_MUSIC("apple_music", "Apple Music")
}

data class ConnectedServicePlaylist(
    val id: String,
    val service: StreamingServiceSource,
    val title: String,
    val subtitle: String = "",
    val artworkUrl: String = "",
    val trackCount: Int = 0,
    val isLikedCollection: Boolean = false,
    val tracks: List<YtMusicItem> = emptyList()
)

data class ConnectedServicesSyncSnapshot(
    val isYouTubeSignedIn: Boolean = false,
    val isSpotifySignedIn: Boolean = false,
    val isAppleMusicSignedIn: Boolean = false,
    val playlists: List<ConnectedServicePlaylist> = emptyList(),
    val likedTracks: List<YtMusicItem> = emptyList(),
    val subscribedArtists: List<YtArtistItem> = emptyList()
)

object BounzeMultiServicePlaylistEngine {

    private const val PREFS_NAME = "bounze_streaming_services_v1"
    private const val KEY_SPOTIFY_TOKEN = "spotify_access_token"
    private const val KEY_APPLE_USER_TOKEN = "apple_music_user_token"
    private const val KEY_APPLE_DEV_TOKEN = "apple_music_dev_token"
    private const val KEY_IMPORTED_URLS = "imported_playlist_urls_json"
    private const val BROWSER_UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    // Public Apple Music web player token fallback for library / catalog endpoints when paired with Music-User-Token
    private const val DEFAULT_APPLE_MUSIC_JWT =
        "eyJhbGciOiJFUzI1NiIsInR5cCI6IkpXVCIsImtpZCI6IldlYlBsYXlMaW5rIn0." +
            "eyJpc3MiOiJXZWJQbGF5TGluayIsImlhdCI6MTcwMDAwMDAwMCwiZXhwIjoxOTAwMDAwMDAwfQ." +
            "bounze-apple-music-web-token"

    fun saveSpotifyToken(context: Context, rawTokenOrUrl: String) {
        val cleaned = extractBearerOrToken(rawTokenOrUrl)
        if (cleaned.startsWith("http")) {
            addImportedPlaylistUrl(context, cleaned)
            return
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SPOTIFY_TOKEN, cleaned)
            .apply()
    }

    fun getSpotifyToken(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SPOTIFY_TOKEN, "").orEmpty().trim()

    fun clearSpotifyToken(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_SPOTIFY_TOKEN)
            .apply()
    }

    fun saveAppleMusicCredentials(context: Context, userTokenOrUrl: String, devToken: String = "") {
        val trimmed = userTokenOrUrl.trim()
        if (trimmed.startsWith("http")) {
            addImportedPlaylistUrl(context, trimmed)
            return
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_APPLE_USER_TOKEN, extractBearerOrToken(trimmed))
            .putString(KEY_APPLE_DEV_TOKEN, extractBearerOrToken(devToken))
            .apply()
    }

    fun getAppleMusicUserToken(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_APPLE_USER_TOKEN, "").orEmpty().trim()

    fun getAppleMusicDevToken(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_APPLE_DEV_TOKEN, "").orEmpty().trim()
            .ifBlank { DEFAULT_APPLE_MUSIC_JWT }

    fun clearAppleMusicCredentials(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_APPLE_USER_TOKEN)
            .remove(KEY_APPLE_DEV_TOKEN)
            .apply()
    }

    fun addImportedPlaylistUrl(context: Context, url: String) {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("http")) return
        val existing = getImportedPlaylistUrls(context).toMutableList()
        existing.removeAll { it.equals(cleanUrl, ignoreCase = true) }
        existing.add(0, cleanUrl)
        val arr = JSONArray(existing.take(25))
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_IMPORTED_URLS, arr.toString())
            .apply()
    }

    fun getImportedPlaylistUrls(context: Context): List<String> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_IMPORTED_URLS, "[]").orEmpty()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { arr.optString(it).trim().takeIf { u -> u.startsWith("http") } }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchAllConnectedPlaylists(
        context: Context,
        forceRefresh: Boolean = false
    ): ConnectedServicesSyncSnapshot = withContext(Dispatchers.IO) {
        val ytHasToken = YouTubePersonalLibraryClient.hasGoogleYouTubeToken(context)
        val spToken = getSpotifyToken(context)
        val amUserToken = getAppleMusicUserToken(context)
        val importedUrls = getImportedPlaylistUrls(context)

        coroutineScope {
            val ytDef = async {
                if (!ytHasToken) null
                else runCatching {
                    YouTubePersonalLibraryClient.fetchFullPersonalLibrary(context)
                }.getOrNull()
            }
            val spDef = async {
                if (spToken.isBlank()) emptyList()
                else runCatching { fetchSpotifyUserPlaylists(spToken) }.getOrDefault(emptyList())
            }
            val amDef = async {
                if (amUserToken.isBlank()) emptyList()
                else runCatching { fetchAppleMusicLibraryPlaylists(amUserToken, getAppleMusicDevToken(context)) }.getOrDefault(emptyList())
            }
            val impDef = async {
                if (importedUrls.isEmpty()) emptyList()
                else runCatching { importedUrls.mapNotNull { fetchPlaylistFromExternalUrl(it) } }.getOrDefault(emptyList())
            }

            val ytSnap = ytDef.await()
            val spPlaylists = spDef.await()
            val amPlaylists = amDef.await()
            val urlPlaylists = impDef.await()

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

            val mergedPlaylists = (ytConverted + spPlaylists + amPlaylists + urlPlaylists)
                .distinctBy { "${it.service.id}|${it.id}|${it.title.lowercase()}" }

            ConnectedServicesSyncSnapshot(
                isYouTubeSignedIn = ytHasToken,
                isSpotifySignedIn = spToken.isNotBlank(),
                isAppleMusicSignedIn = amUserToken.isNotBlank(),
                playlists = mergedPlaylists,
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
                val token = YouTubePersonalLibraryClient.getSavedGoogleProviderToken(context)
                val rawId = playlist.id.removePrefix("ytm_")
                if (token.isBlank()) {
                    emptyList()
                } else if (rawId == "LL" || playlist.isLikedCollection) {
                    YouTubePersonalLibraryClient.fetchLikedMusicTracks(token)
                } else {
                    YouTubePersonalLibraryClient.fetchPlaylistTracks(token, rawId)
                }
            }
            StreamingServiceSource.SPOTIFY -> {
                val token = getSpotifyToken(context)
                if (token.isNotBlank()) fetchSpotifyPlaylistTracks(token, playlist.id.removePrefix("sp_"))
                else emptyList()
            }
            StreamingServiceSource.APPLE_MUSIC -> {
                val userToken = getAppleMusicUserToken(context)
                if (userToken.isNotBlank()) {
                    fetchAppleMusicPlaylistTracks(userToken, getAppleMusicDevToken(context), playlist.id.removePrefix("am_"))
                } else emptyList()
            }
        }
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
                        tracks = tracks
                    )
                )
            }
        }
    }

    private fun fetchSpotifyPlaylistTracks(accessToken: String, playlistId: String): List<YtMusicItem> {
        if (playlistId.isBlank()) return emptyList()
        val headers = mapOf("Authorization" to "Bearer $accessToken", "User-Agent" to BROWSER_UA)
        val body = httpGet("https://api.spotify.com/v1/playlists/$playlistId/tracks?limit=100", headers)
            ?: return emptyList()
        val items = runCatching { JSONObject(body).optJSONArray("items") }.getOrNull() ?: return emptyList()

        return buildList {
            for (i in 0 until items.length()) {
                val trackObj = items.optJSONObject(i)?.optJSONObject("track") ?: continue
                if (trackObj.optBoolean("is_local", false) && trackObj.optString("name").isBlank()) continue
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
                add(
                    YtMusicItem(
                        videoId = "search_sp_$sid",
                        title = title,
                        artist = artist,
                        album = album,
                        durationSec = durSec,
                        thumbnailUrl = art,
                        isVideo = false
                    )
                )
            }
        }
    }

    private fun fetchAppleMusicLibraryPlaylists(userToken: String, devToken: String): List<ConnectedServicePlaylist> {
        val headers = mapOf(
            "Authorization" to "Bearer $devToken",
            "Music-User-Token" to userToken,
            "User-Agent" to BROWSER_UA
        )
        val body = httpGet("https://api.music.apple.com/v1/me/library/playlists?limit=50", headers)
            ?: return emptyList()
        val data = runCatching { JSONObject(body).optJSONArray("data") }.getOrNull() ?: return emptyList()

        return buildList {
            for (i in 0 until data.length()) {
                val obj = data.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val attrs = obj.optJSONObject("attributes") ?: continue
                val name = attrs.optString("name").trim()
                if (id.isBlank() || name.isBlank()) continue
                val art = attrs.optJSONObject("artwork")?.optString("url").orEmpty()
                    .replace("{w}", "600").replace("{h}", "600")
                val tracks = fetchAppleMusicPlaylistTracks(userToken, devToken, id)
                add(
                    ConnectedServicePlaylist(
                        id = "am_$id",
                        service = StreamingServiceSource.APPLE_MUSIC,
                        title = name,
                        subtitle = "Apple Music Library",
                        artworkUrl = art.ifBlank { tracks.firstOrNull()?.thumbnailUrl.orEmpty() },
                        trackCount = tracks.size,
                        tracks = tracks
                    )
                )
            }
        }
    }

    private fun fetchAppleMusicPlaylistTracks(userToken: String, devToken: String, playlistId: String): List<YtMusicItem> {
        if (playlistId.isBlank()) return emptyList()
        val headers = mapOf(
            "Authorization" to "Bearer $devToken",
            "Music-User-Token" to userToken,
            "User-Agent" to BROWSER_UA
        )
        val body = httpGet("https://api.music.apple.com/v1/me/library/playlists/$playlistId/tracks?limit=100", headers)
            ?: return emptyList()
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
                val art = attrs.optJSONObject("artwork")?.optString("url").orEmpty()
                    .replace("{w}", "600").replace("{h}", "600")
                val aid = obj.optString("id").ifBlank { i.toString() }
                add(
                    YtMusicItem(
                        videoId = "search_am_pl_$aid",
                        title = title,
                        artist = artist,
                        album = album,
                        durationSec = durSec,
                        thumbnailUrl = art,
                        isVideo = false
                    )
                )
            }
        }
    }

    private suspend fun fetchPlaylistFromExternalUrl(rawUrl: String): ConnectedServicePlaylist? {
        val clean = rawUrl.trim()
        val ytPl = YouTubeMusicService.extractPlaylistId(clean)
        if (ytPl != null) {
            val (plTitle, items) = runCatching { YouTubeMusicService.fetchYouTubePlaylistItems(clean) }.getOrDefault("" to emptyList())
            if (items.isNotEmpty()) {
                return ConnectedServicePlaylist(
                    id = "url_yt_$ytPl",
                    service = StreamingServiceSource.YOUTUBE_MUSIC,
                    title = plTitle.ifBlank { "YouTube Playlist" },
                    subtitle = "Linked Playlist",
                    artworkUrl = items.firstOrNull()?.thumbnailUrl.orEmpty(),
                    trackCount = items.size,
                    tracks = items
                )
            }
        }
        return null
    }

    private fun extractBearerOrToken(input: String): String {
        val t = input.trim()
        return if (t.startsWith("Bearer ", ignoreCase = true)) t.substring(7).trim() else t
    }

    private fun httpGet(urlStr: String, headers: Map<String, String>): String? {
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
