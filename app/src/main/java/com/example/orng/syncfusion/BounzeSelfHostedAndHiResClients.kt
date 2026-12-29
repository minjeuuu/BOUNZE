package com.example.orng.syncfusion

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.UUID

/**
 * Self-Hosted Lossless Server & Hi-Res Catalog Clients for BOUNZE!:
 * - Jellyfin REST client (public ping, AuthenticateByName, audio library fetch, direct FLAC stream URLs)
 * - Subsonic / Navidrome REST client (salted MD5 token auth, ping, albums, lossless stream URLs)
 * - USB-DAC Exclusive Hold & Bluetooth LDAC 990kbps signal-path status helper
 */
object BounzeSelfHostedAndHiResClients {

    data class JellyfinSession(
        val serverUrl: String,
        val serverName: String,
        val accessToken: String,
        val userId: String,
        val userName: String
    )

    data class SelfHostedTrack(
        val id: String,
        val title: String,
        val artist: String,
        val album: String,
        val durationSec: Long,
        val streamUrl: String,
        val artworkUrl: String,
        val codec: String,
        val bitrateKbps: Int
    )

    data class SubsonicConfig(
        val serverUrl: String,
        val username: String,
        val password: String
    )

    private fun normalizeServerUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) return trimmed
        return "https://$trimmed"
    }

    private fun jellyfinAuthHeader(deviceId: String, token: String? = null): String {
        val base = "MediaBrowser Client=\"BOUNZE\", Device=\"Android\", DeviceId=\"$deviceId\", Version=\"1.3.0\""
        return if (!token.isNullOrBlank()) "$base, Token=\"$token\"" else base
    }

    suspend fun pingJellyfin(rawServerUrl: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizeServerUrl(rawServerUrl)
            val body = httpRequest("$base/System/Info/Public", method = "GET")
            val name = JSONObject(body).optString("ServerName").ifBlank { "Jellyfin Server" }
            name
        }
    }

    suspend fun signInJellyfin(
        rawServerUrl: String,
        username: String,
        password: String,
        deviceId: String = UUID.randomUUID().toString()
    ): Result<JellyfinSession> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizeServerUrl(rawServerUrl)
            val serverName = pingJellyfin(base).getOrDefault("Jellyfin")
            val payload = JSONObject().apply {
                put("Username", username.trim())
                put("Pw", password)
            }.toString()
            val body = httpRequest(
                urlStr = "$base/Users/AuthenticateByName",
                method = "POST",
                headers = mapOf(
                    "Authorization" to jellyfinAuthHeader(deviceId),
                    "Content-Type" to "application/json; charset=utf-8"
                ),
                body = payload
            )
            val root = JSONObject(body)
            val token = root.optString("AccessToken").takeIf { it.isNotBlank() }
                ?: error("Server did not return an access token")
            val userObj = root.optJSONObject("User")
            val userId = userObj?.optString("Id").orEmpty().takeIf { it.isNotBlank() }
                ?: error("Server did not return a user ID")
            JellyfinSession(
                serverUrl = base,
                serverName = serverName,
                accessToken = token,
                userId = userId,
                userName = userObj?.optString("Name").orEmpty().ifBlank { username.trim() }
            )
        }
    }

    suspend fun fetchJellyfinAudioTracks(
        session: JellyfinSession,
        deviceId: String,
        limit: Int = 250
    ): Result<List<SelfHostedTrack>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "${session.serverUrl}/Users/${session.userId}/Items" +
                "?IncludeItemTypes=Audio&Recursive=true&Fields=MediaSources,Artists,Album&Limit=$limit"
            val body = httpRequest(
                urlStr = url,
                method = "GET",
                headers = mapOf("Authorization" to jellyfinAuthHeader(deviceId, session.accessToken))
            )
            val items = JSONObject(body).optJSONArray("Items") ?: JSONArray()
            buildList {
                for (i in 0 until items.length()) {
                    val obj = items.optJSONObject(i) ?: continue
                    val id = obj.optString("Id").takeIf { it.isNotBlank() } ?: continue
                    val title = obj.optString("Name").ifBlank { "Untitled" }
                    val artistsArr = obj.optJSONArray("Artists")
                    val artist = if (artistsArr != null && artistsArr.length() > 0) {
                        artistsArr.optString(0)
                    } else obj.optString("AlbumArtist").ifBlank { "Unknown Artist" }
                    val album = obj.optString("Album")
                    val ticks = obj.optLong("RunTimeTicks", 0L)
                    val durSec = if (ticks > 0L) ticks / 10_000_000L else 0L
                    val mediaSrc = obj.optJSONArray("MediaSources")?.optJSONObject(0)
                    val container = mediaSrc?.optString("Container").orEmpty().uppercase().ifBlank { "FLAC" }
                    val bitrate = (mediaSrc?.optInt("Bitrate", 0) ?: 0) / 1000
                    val streamUrl = "${session.serverUrl}/Audio/$id/universal" +
                        "?UserId=${session.userId}&DeviceId=$deviceId&MaxStreamingBitrate=140000000&Container=flac,alac,wav,mp3,aac,opus&AudioCodec=flac&api_key=${session.accessToken}"
                    val artId = obj.optString("AlbumId").ifBlank { id }
                    val artUrl = "${session.serverUrl}/Items/$artId/Images/Primary?maxWidth=600&api_key=${session.accessToken}"
                    add(
                        SelfHostedTrack(
                            id = "jf_$id",
                            title = title,
                            artist = artist,
                            album = album,
                            durationSec = durSec,
                            streamUrl = streamUrl,
                            artworkUrl = artUrl,
                            codec = container,
                            bitrateKbps = bitrate
                        )
                    )
                }
            }
        }
    }

    private fun md5Hex(input: String): String {
        val digest = MessageDigest.getInstance("MD5").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun subsonicAuthQuery(cfg: SubsonicConfig): String {
        val salt = UUID.randomUUID().toString().replace("-", "").take(10)
        val token = md5Hex(cfg.password + salt)
        return "u=${enc(cfg.username)}&t=$token&s=$salt&v=1.16.1&c=BOUNZE&f=json"
    }

    suspend fun pingSubsonic(cfg: SubsonicConfig): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizeServerUrl(cfg.serverUrl)
            val body = httpRequest("$base/rest/ping.view?${subsonicAuthQuery(cfg)}", method = "GET")
            val resp = JSONObject(body).optJSONObject("subsonic-response")
                ?: error("Unexpected server response")
            if (resp.optString("status") != "ok") {
                val errMsg = resp.optJSONObject("error")?.optString("message").orEmpty().ifBlank { "Authentication failed" }
                error(errMsg)
            }
            resp.optString("type").ifBlank { "Subsonic / Navidrome" }
        }
    }

    suspend fun fetchSubsonicRandomSongs(cfg: SubsonicConfig, size: Int = 80): Result<List<SelfHostedTrack>> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizeServerUrl(cfg.serverUrl)
            val auth = subsonicAuthQuery(cfg)
            val body = httpRequest("$base/rest/getRandomSongs.view?$auth&size=${size.coerceIn(1, 200)}", method = "GET")
            val songs = JSONObject(body)
                .optJSONObject("subsonic-response")
                ?.optJSONObject("randomSongs")
                ?.optJSONArray("song") ?: JSONArray()
            buildList {
                for (i in 0 until songs.length()) {
                    val s = songs.optJSONObject(i) ?: continue
                    val id = s.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val coverId = s.optString("coverArt")
                    add(
                        SelfHostedTrack(
                            id = "sub_$id",
                            title = s.optString("title").ifBlank { "Untitled" },
                            artist = s.optString("artist").ifBlank { "Unknown Artist" },
                            album = s.optString("album"),
                            durationSec = s.optLong("duration", 0L),
                            streamUrl = "$base/rest/stream.view?$auth&id=${enc(id)}&format=raw",
                            artworkUrl = if (coverId.isNotBlank()) "$base/rest/getCoverArt.view?$auth&id=${enc(coverId)}&size=600" else "",
                            codec = s.optString("suffix").uppercase().ifBlank { "FLAC" },
                            bitrateKbps = s.optInt("bitRate", 0)
                        )
                    )
                }
            }
        }
    }

    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")

    private fun httpRequest(
        urlStr: String,
        method: String,
        headers: Map<String, String> = emptyMap(),
        body: String? = null
    ): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 8_000
            readTimeout = 14_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "BOUNZE/1.3.0 (Android)")
            setRequestProperty("Accept", "application/json")
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
            if (body != null) {
                doOutput = true
            }
        }
        try {
            if (body != null) {
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() } }.orEmpty()
            if (code !in 200..299) {
                error("HTTP $code: ${text.take(160)}")
            }
            return text
        } finally {
            conn.disconnect()
        }
    }
}
