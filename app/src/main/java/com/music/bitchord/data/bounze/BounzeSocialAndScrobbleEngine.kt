package com.music.bitchord.data.bounze

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

enum class JamSpeakerChannel(val id: String, val label: String) {
    STEREO("stereo", "Full Stereo"),
    LEFT_ONLY("left", "Left Channel (L)"),
    RIGHT_ONLY("right", "Right Channel (R)"),
    MONO_SUM("mono", "Mono Sum")
}

data class ScrobbleConfig(
    val listenBrainzEnabled: Boolean = false,
    val listenBrainzToken: String = "",
    val lastFmEnabled: Boolean = false,
    val lastFmApiKey: String = "",
    val lastFmSecret: String = "",
    val lastFmSessionKey: String = "",
    val malojaUrl: String = "",
    val malojaApiKey: String = "",
    val discordRpcEnabled: Boolean = false,
    val discordWebhookUrl: String = "",
    val discordUserToken: String = "",
    val discordUsername: String = "",
    val discordDisplayName: String = "",
    val discordAvatarUrl: String = "",
    val scrobbleThresholdPct: Int = 50
)

data class DiscordUserProfile(
    val id: String,
    val username: String,
    val displayName: String,
    val avatarUrl: String
)

data class BounzeUserProfile(
    val displayName: String = "Listener",
    val handle: String = "@bounzer",
    val bio: String = "Curating lossless sound & live lyrics on BOUNZE!",
    val accentHex: Long = 0xFFCCFF00,
    val badgeTitle: String = "AUDIOPHILE",
    val favoriteGenre: String = "Pop / Electronic"
)

data class BounzeFriend(
    val id: String,
    val displayName: String,
    val handle: String,
    val nowPlayingTitle: String = "",
    val nowPlayingArtist: String = "",
    val topArtists: List<String> = emptyList(),
    val accentHex: Long = 0xFF7CD4FF
)

data class FriendDirectMessage(
    val id: String,
    val friendId: String,
    val fromMe: Boolean,
    val text: String,
    val attachedTrackTitle: String = "",
    val attachedTrackArtist: String = "",
    val attachedShareUrl: String = "",
    val timestampMs: Long = System.currentTimeMillis()
)

data class TasteBlendReport(
    val friendName: String,
    val matchPercent: Int,
    val sharedArtists: List<String>,
    val chemistryLabel: String
)

data class ImportedPlaylistItem(
    val title: String,
    val artist: String,
    val sourceFormat: String
)

object BounzeSocialAndScrobbleEngine {

    private const val PREF_NAME = "bounze_social_scrobble_v1"
    private const val SHARE_BASE = "https://minjeuuu.github.io/BOUNZE/share.html"
    private const val UA = "BOUNZE/1.1.0 (https://github.com/minjeuuu/BOUNZE)"
    private const val DISCORD_CHROME_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private val _scrobbleConfig = MutableStateFlow(ScrobbleConfig())
    val scrobbleConfig: StateFlow<ScrobbleConfig> = _scrobbleConfig.asStateFlow()

    private val _profile = MutableStateFlow(BounzeUserProfile())
    val profile: StateFlow<BounzeUserProfile> = _profile.asStateFlow()

    private val _friends = MutableStateFlow<List<BounzeFriend>>(emptyList())
    val friends: StateFlow<List<BounzeFriend>> = _friends.asStateFlow()

    private val _messages = MutableStateFlow<List<FriendDirectMessage>>(emptyList())
    val messages: StateFlow<List<FriendDirectMessage>> = _messages.asStateFlow()

    private val _speakerChannel = MutableStateFlow(JamSpeakerChannel.STEREO)
    val speakerChannel: StateFlow<JamSpeakerChannel> = _speakerChannel.asStateFlow()

    private val _scrobbleCountSession = MutableStateFlow(0)
    val scrobbleCountSession: StateFlow<Int> = _scrobbleCountSession.asStateFlow()

    private val _discordGatewayConnected = MutableStateFlow(false)
    val discordGatewayConnected: StateFlow<Boolean> = _discordGatewayConnected.asStateFlow()

    private val gatewayScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val gatewayClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .pingInterval(25, TimeUnit.SECONDS)
            .build()
    }
    @Volatile private var discordSocket: WebSocket? = null
    @Volatile private var discordHeartbeatJob: Job? = null
    @Volatile private var discordSeq: Int? = null
    @Volatile private var discordConnectedToken: String = ""
    @Volatile private var pendingPresencePayload: JSONObject? = null

    fun setSpeakerChannel(channel: JamSpeakerChannel) {
        _speakerChannel.value = channel
    }

    // --- 1. Rich OpenGraph Share URL Builder (ZERO raw IP addresses!) ---

    fun buildRichShareUrl(
        type: String, // track, album, playlist, jam, beam, pulse
        title: String,
        artist: String = "",
        roomCode: String = "",
        coverUrl: String = ""
    ): String {
        val params = buildList {
            add("type=${enc(type)}")
            if (title.isNotBlank()) add("title=${enc(title)}")
            if (artist.isNotBlank()) add("artist=${enc(artist)}")
            if (roomCode.isNotBlank()) add("room=${enc(roomCode)}")
            if (coverUrl.startsWith("http")) add("cover=${enc(coverUrl)}")
        }
        return "$SHARE_BASE?${params.joinToString("&")}"
    }

    // --- 2. Load & Save Profile, Friends, Messages & Scrobble Config ---

    fun initialize(context: Context) {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        _profile.value = BounzeUserProfile(
            displayName = sp.getString("prof_name", "Listener").orEmpty().ifBlank { "Listener" },
            handle = sp.getString("prof_handle", "@bounzer").orEmpty().ifBlank { "@bounzer" },
            bio = sp.getString("prof_bio", "Curating lossless sound & live lyrics on BOUNZE!").orEmpty(),
            accentHex = sp.getLong("prof_accent", 0xFFCCFF00),
            badgeTitle = sp.getString("prof_badge", "AUDIOPHILE").orEmpty(),
            favoriteGenre = sp.getString("prof_genre", "Pop / Electronic").orEmpty()
        )
        _scrobbleConfig.value = ScrobbleConfig(
            listenBrainzEnabled = sp.getBoolean("lb_on", false),
            listenBrainzToken = sp.getString("lb_tok", "").orEmpty(),
            lastFmEnabled = sp.getBoolean("lfm_on", false),
            lastFmApiKey = sp.getString("lfm_key", "").orEmpty(),
            lastFmSecret = sp.getString("lfm_sec", "").orEmpty(),
            lastFmSessionKey = sp.getString("lfm_sk", "").orEmpty(),
            malojaUrl = sp.getString("maloja_url", "").orEmpty(),
            malojaApiKey = sp.getString("maloja_key", "").orEmpty(),
            discordRpcEnabled = sp.getBoolean("disc_on", false),
            discordWebhookUrl = sp.getString("disc_hook", "").orEmpty(),
            discordUserToken = sp.getString("disc_tok", "").orEmpty(),
            discordUsername = sp.getString("disc_user", "").orEmpty(),
            discordDisplayName = sp.getString("disc_dname", "").orEmpty(),
            discordAvatarUrl = sp.getString("disc_av", "").orEmpty(),
            scrobbleThresholdPct = sp.getInt("scrob_pct", 50)
        )
        _friends.value = parseFriends(sp.getString("friends_json", "[]").orEmpty())
        _messages.value = parseMessages(sp.getString("msgs_json", "[]").orEmpty())
    }

    fun updateProfile(context: Context, transform: (BounzeUserProfile) -> BounzeUserProfile) {
        val next = transform(_profile.value)
        _profile.value = next
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putString("prof_name", next.displayName)
            .putString("prof_handle", next.handle)
            .putString("prof_bio", next.bio)
            .putLong("prof_accent", next.accentHex)
            .putString("prof_badge", next.badgeTitle)
            .putString("prof_genre", next.favoriteGenre)
            .apply()
    }

    fun updateScrobbleConfig(context: Context, transform: (ScrobbleConfig) -> ScrobbleConfig) {
        val next = transform(_scrobbleConfig.value)
        _scrobbleConfig.value = next
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean("lb_on", next.listenBrainzEnabled)
            .putString("lb_tok", next.listenBrainzToken)
            .putBoolean("lfm_on", next.lastFmEnabled)
            .putString("lfm_key", next.lastFmApiKey)
            .putString("lfm_sec", next.lastFmSecret)
            .putString("lfm_sk", next.lastFmSessionKey)
            .putString("maloja_url", next.malojaUrl)
            .putString("maloja_key", next.malojaApiKey)
            .putBoolean("disc_on", next.discordRpcEnabled)
            .putString("disc_hook", next.discordWebhookUrl)
            .putString("disc_tok", next.discordUserToken)
            .putString("disc_user", next.discordUsername)
            .putString("disc_dname", next.discordDisplayName)
            .putString("disc_av", next.discordAvatarUrl)
            .putInt("scrob_pct", next.scrobbleThresholdPct)
            .apply()
        if (!next.discordRpcEnabled || next.discordUserToken.isBlank()) {
            disconnectDiscordGateway()
        }
    }

    suspend fun fetchDiscordUserProfile(rawToken: String): DiscordUserProfile? = withContext(Dispatchers.IO) {
        val token = rawToken.trim().trim('"')
        if (token.length < 40) return@withContext null
        runCatching {
            val conn = (URL("https://discord.com/api/v10/users/@me").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("Authorization", token)
                setRequestProperty("User-Agent", DISCORD_CHROME_UA)
                setRequestProperty("Origin", "https://discord.com")
                setRequestProperty("Referer", "https://discord.com/channels/@me")
            }
            try {
                if (conn.responseCode !in 200..299) return@runCatching null
                val body = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
                val json = JSONObject(body)
                val id = json.optString("id").trim()
                val username = json.optString("username").trim()
                if (id.isBlank() || username.isBlank()) return@runCatching null
                val globalName = json.optString("global_name").trim().ifBlank { username }
                val avatarHash = json.optString("avatar").trim()
                val avatarUrl = if (avatarHash.isNotBlank()) {
                    "https://cdn.discordapp.com/avatars/$id/$avatarHash.png?size=256"
                } else {
                    ""
                }
                DiscordUserProfile(id = id, username = username, displayName = globalName, avatarUrl = avatarUrl)
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    fun disconnectDiscordGateway() {
        discordHeartbeatJob?.cancel()
        discordHeartbeatJob = null
        runCatching { discordSocket?.close(1000, "User disconnect") }
        discordSocket = null
        discordConnectedToken = ""
        _discordGatewayConnected.value = false
    }

    fun updateDiscordNowPlaying(
        title: String,
        artist: String,
        album: String,
        durationMs: Long
    ) {
        val cfg = _scrobbleConfig.value
        if (!cfg.discordRpcEnabled) return
        if (cfg.discordUserToken.isNotBlank()) {
            val nowMs = System.currentTimeMillis()
            val activity = JSONObject().apply {
                put("name", "BOUNZE!")
                put("type", 2) // LISTENING
                put("details", title.take(128).ifBlank { "Music" })
                put("state", if (artist.isNotBlank()) "by ${artist.take(120)}" else "BOUNZE! Audio Studio")
                if (durationMs > 1_000L) {
                    put("timestamps", JSONObject().apply {
                        put("start", nowMs)
                        put("end", nowMs + durationMs)
                    })
                }
                if (album.isNotBlank()) {
                    put("assets", JSONObject().apply {
                        put("large_text", album.take(128))
                    })
                }
            }
            val presence = JSONObject().apply {
                put("since", JSONObject.NULL)
                put("activities", JSONArray().put(activity))
                put("status", "online")
                put("afk", false)
            }
            pendingPresencePayload = presence
            ensureDiscordGatewayAndPush(cfg.discordUserToken, presence)
        } else if (cfg.discordWebhookUrl.startsWith("https://discord.com/api/webhooks/")) {
            gatewayScope.launch {
                postDiscordNowPlaying(cfg.discordWebhookUrl, title, artist, album)
            }
        }
    }

    private fun ensureDiscordGatewayAndPush(token: String, presence: JSONObject) {
        val cleanToken = token.trim().trim('"')
        if (cleanToken.length < 20) return
        val activeWs = discordSocket
        if (activeWs != null && _discordGatewayConnected.value && discordConnectedToken == cleanToken) {
            val op3 = JSONObject().apply {
                put("op", 3)
                put("d", presence)
            }
            activeWs.send(op3.toString())
            return
        }
        disconnectDiscordGateway()
        discordConnectedToken = cleanToken
        val req = Request.Builder()
            .url("wss://gateway.discord.gg/?v=10&encoding=json")
            .header("User-Agent", DISCORD_CHROME_UA)
            .header("Origin", "https://discord.com")
            .build()
        discordSocket = gatewayClient.newWebSocket(req, object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) {
                runCatching {
                    val msg = JSONObject(text)
                    val op = msg.optInt("op", -1)
                    if (!msg.isNull("s")) discordSeq = msg.optInt("s")
                    when (op) {
                        10 -> { // Hello -> start heartbeat & Identify
                            val intervalMs = msg.optJSONObject("d")?.optLong("heartbeat_interval", 41250L) ?: 41250L
                            discordHeartbeatJob?.cancel()
                            discordHeartbeatJob = gatewayScope.launch {
                                while (isActive) {
                                    delay(intervalMs.coerceIn(10_000L, 60_000L))
                                    val hb = JSONObject().apply {
                                        put("op", 1)
                                        put("d", discordSeq ?: JSONObject.NULL)
                                    }
                                    webSocket.send(hb.toString())
                                }
                            }
                            val identify = JSONObject().apply {
                                put("op", 2)
                                put("d", JSONObject().apply {
                                    put("token", cleanToken)
                                    put("capabilities", 16381)
                                    put("properties", JSONObject().apply {
                                        put("os", "Windows")
                                        put("browser", "Chrome")
                                        put("device", "")
                                    })
                                    put("presence", pendingPresencePayload ?: presence)
                                })
                            }
                            webSocket.send(identify.toString())
                        }
                        1 -> { // Immediate Heartbeat request
                            val hb = JSONObject().apply {
                                put("op", 1)
                                put("d", discordSeq ?: JSONObject.NULL)
                            }
                            webSocket.send(hb.toString())
                        }
                        0 -> {
                            val eventName = msg.optString("t")
                            if (eventName == "READY") {
                                _discordGatewayConnected.value = true
                                pendingPresencePayload?.let { latest ->
                                    webSocket.send(JSONObject().apply {
                                        put("op", 3)
                                        put("d", latest)
                                    }.toString())
                                }
                            }
                        }
                    }
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                _discordGatewayConnected.value = false
                discordHeartbeatJob?.cancel()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                _discordGatewayConnected.value = false
                discordHeartbeatJob?.cancel()
                if (discordSocket === webSocket) discordSocket = null
            }
        })
    }

    fun addFriend(context: Context, name: String, handle: String, topArtists: List<String> = emptyList()) {
        val cleanHandle = if (handle.startsWith("@")) handle.trim() else "@${handle.trim()}"
        val f = BounzeFriend(
            id = UUID.randomUUID().toString(),
            displayName = name.trim().ifBlank { cleanHandle },
            handle = cleanHandle,
            topArtists = topArtists
        )
        val next = _friends.value + f
        _friends.value = next
        persistFriends(context, next)
    }

    fun sendDirectMessage(
        context: Context,
        friendId: String,
        text: String,
        trackTitle: String = "",
        trackArtist: String = ""
    ) {
        val shareUrl = if (trackTitle.isNotBlank()) buildRichShareUrl("track", trackTitle, trackArtist) else ""
        val msg = FriendDirectMessage(
            id = UUID.randomUUID().toString(),
            friendId = friendId,
            fromMe = true,
            text = text.trim(),
            attachedTrackTitle = trackTitle,
            attachedTrackArtist = trackArtist,
            attachedShareUrl = shareUrl
        )
        val next = _messages.value + msg
        _messages.value = next
        persistMessages(context, next)
    }

    fun computeTasteChemistry(myTopArtists: List<String>, friend: BounzeFriend): TasteBlendReport {
        val mySet = myTopArtists.map { it.lowercase(Locale.US) }.toSet()
        val frSet = friend.topArtists.map { it.lowercase(Locale.US) }.toSet()
        val shared = myTopArtists.filter { frSet.contains(it.lowercase(Locale.US)) }.distinct()
        val union = (mySet + frSet).size.coerceAtLeast(1)
        val score = if (frSet.isEmpty()) 78 else ((shared.size.toFloat() / union.toFloat()) * 100f + 42f).toInt().coerceIn(25, 99)
        val label = when {
            score >= 88 -> "SONIC SOULMATES"
            score >= 72 -> "HIGH-VOLTAGE BLEND"
            score >= 55 -> "CROSSOVER CREW"
            else -> "GENRE EXPLORERS"
        }
        return TasteBlendReport(friend.displayName, score, shared, label)
    }

    // --- 3. Multi-Platform Scrobbling (ListenBrainz + Last.fm + Maloja + Discord Rich Presence) ---

    suspend fun submitScrobble(
        title: String,
        artist: String,
        album: String,
        durationMs: Long,
        isNowPlayingOnly: Boolean = false
    ): Boolean = withContext(Dispatchers.IO) {
        val cfg = _scrobbleConfig.value
        var anyOk = false

        if (cfg.listenBrainzEnabled && cfg.listenBrainzToken.isNotBlank()) {
            val ok = submitListenBrainz(cfg.listenBrainzToken, title, artist, album, durationMs, isNowPlayingOnly)
            if (ok) anyOk = true
        }
        if (cfg.lastFmEnabled && cfg.lastFmApiKey.isNotBlank() && cfg.lastFmSecret.isNotBlank() && cfg.lastFmSessionKey.isNotBlank()) {
            val ok = submitLastFm(cfg, title, artist, album, isNowPlayingOnly)
            if (ok) anyOk = true
        }
        if (cfg.malojaUrl.startsWith("http") && cfg.malojaApiKey.isNotBlank() && !isNowPlayingOnly) {
            val ok = submitMaloja(cfg.malojaUrl, cfg.malojaApiKey, title, artist, album)
            if (ok) anyOk = true
        }
        if (cfg.discordRpcEnabled && isNowPlayingOnly) {
            if (cfg.discordUserToken.isNotBlank()) {
                updateDiscordNowPlaying(title, artist, album, durationMs)
                anyOk = true
            } else if (cfg.discordWebhookUrl.startsWith("https://discord.com/api/webhooks/")) {
                postDiscordNowPlaying(cfg.discordWebhookUrl, title, artist, album)
                anyOk = true
            }
        }
        if (anyOk && !isNowPlayingOnly) {
            _scrobbleCountSession.value += 1
        }
        anyOk
    }

    private fun submitListenBrainz(
        token: String,
        title: String,
        artist: String,
        album: String,
        durationMs: Long,
        nowPlaying: Boolean
    ): Boolean = runCatching {
        val meta = JSONObject().apply {
            put("artist_name", artist)
            put("track_name", title)
            if (album.isNotBlank()) put("release_name", album)
            put("additional_info", JSONObject().apply {
                put("media_player", "BOUNZE!")
                put("submission_client", "BOUNZE Android")
                put("submission_client_version", "1.2.0")
                if (durationMs > 0L) put("duration_ms", durationMs)
            })
        }
        val item = JSONObject().apply {
            if (!nowPlaying) put("listened_at", System.currentTimeMillis() / 1000L)
            put("track_metadata", meta)
        }
        val body = JSONObject().apply {
            put("listen_type", if (nowPlaying) "playing_now" else "single")
            put("payload", JSONArray().put(item))
        }.toString()

        val conn = (URL("https://api.listenbrainz.org/1/submit-listens").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 4000
            readTimeout = 4500
            doOutput = true
            setRequestProperty("Authorization", "Token $token")
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("User-Agent", UA)
        }
        try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
            conn.responseCode in 200..299
        } finally {
            conn.disconnect()
        }
    }.getOrDefault(false)

    private fun submitLastFm(
        cfg: ScrobbleConfig,
        title: String,
        artist: String,
        album: String,
        nowPlaying: Boolean
    ): Boolean = runCatching {
        val params = sortedMapOf<String, String>(
            "api_key" to cfg.lastFmApiKey,
            "artist" to artist,
            "method" to if (nowPlaying) "track.updateNowPlaying" else "track.scrobble",
            "sk" to cfg.lastFmSessionKey,
            "track" to title
        )
        if (album.isNotBlank()) params["album"] = album
        if (!nowPlaying) params["timestamp"] = (System.currentTimeMillis() / 1000L).toString()

        val sigSource = buildString {
            params.forEach { (k, v) -> append(k).append(v) }
            append(cfg.lastFmSecret)
        }
        val sig = md5(sigSource)
        val form = params.entries.joinToString("&") { "${enc(it.key)}=${enc(it.value)}" } + "&api_sig=$sig&format=json"

        val conn = (URL("https://ws.audioscrobbler.com/2.0/").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 4000
            readTimeout = 4500
            doOutput = true
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            setRequestProperty("User-Agent", UA)
        }
        try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(form) }
            conn.responseCode in 200..299
        } finally {
            conn.disconnect()
        }
    }.getOrDefault(false)

    private fun submitMaloja(baseUrl: String, apiKey: String, title: String, artist: String, album: String): Boolean = runCatching {
        val url = "${baseUrl.trimEnd('/')}/apis/mlj_1/newscrobble"
        val body = JSONObject().apply {
            put("key", apiKey)
            put("artist", artist)
            put("title", title)
            if (album.isNotBlank()) put("album", album)
        }.toString()
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 4000
            readTimeout = 4500
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
        }
        try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
            conn.responseCode in 200..299
        } finally {
            conn.disconnect()
        }
    }.getOrDefault(false)

    private fun postDiscordNowPlaying(webhookUrl: String, title: String, artist: String, album: String) {
        runCatching {
            val payload = JSONObject().apply {
                put("username", "BOUNZE! Rich Presence")
                put("content", "Listening to **$title** by **$artist**" + if (album.isNotBlank()) " ($album)" else "")
            }.toString()
            val conn = (URL(webhookUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 3500
                readTimeout = 3500
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }
            try {
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(payload) }
                conn.responseCode
            } finally {
                conn.disconnect()
            }
        }
    }

    // --- 4. Cross-Platform Playlist Importer (M3U8, XSPF, JSPF, Text Tracklists, Shared URLs) ---

    fun parseUniversalPlaylistText(rawText: String): List<ImportedPlaylistItem> {
        val trimmed = rawText.trim()
        if (trimmed.isBlank()) return emptyList()
        val out = mutableListOf<ImportedPlaylistItem>()

        // JSPF JSON format
        if (trimmed.startsWith("{")) {
            runCatching {
                val root = JSONObject(trimmed)
                val tracks = root.optJSONObject("playlist")?.optJSONArray("track") ?: root.optJSONArray("tracks")
                if (tracks != null) {
                    for (i in 0 until tracks.length()) {
                        val t = tracks.optJSONObject(i) ?: continue
                        val title = t.optString("title").trim()
                        val creator = t.optString("creator").ifBlank { t.optString("artist") }.trim()
                        if (title.isNotBlank()) out.add(ImportedPlaylistItem(title, creator, "JSPF"))
                    }
                }
            }
            if (out.isNotEmpty()) return out
        }

        // XSPF XML format
        if (trimmed.contains("<trackList", true)) {
            val trackRe = Regex("""<track>([\s\S]*?)</track>""", RegexOption.IGNORE_CASE)
            val titleRe = Regex("""<title>(.*?)</title>""", RegexOption.IGNORE_CASE)
            val creatorRe = Regex("""<creator>(.*?)</creator>""", RegexOption.IGNORE_CASE)
            trackRe.findAll(trimmed).forEach { m ->
                val block = m.groupValues[1]
                val t = titleRe.find(block)?.groupValues?.getOrNull(1)?.trim().orEmpty()
                val c = creatorRe.find(block)?.groupValues?.getOrNull(1)?.trim().orEmpty()
                if (t.isNotBlank()) out.add(ImportedPlaylistItem(t, c, "XSPF"))
            }
            if (out.isNotEmpty()) return out
        }

        // M3U / M3U8 or plain "Artist - Title" lines
        trimmed.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isBlank()) return@forEach
            val body = when {
                line.startsWith("#EXTINF", true) -> line.substringAfter(",", "").trim()
                line.startsWith("#") || line.startsWith("http://", true) || line.startsWith("https://", true) -> ""
                else -> line
            }
            if (body.isNotBlank()) {
                val parts = body.split(" - ", limit = 2)
                if (parts.size == 2) {
                    out.add(ImportedPlaylistItem(parts[1].trim(), parts[0].trim(), "M3U / List"))
                } else {
                    out.add(ImportedPlaylistItem(body, "", "List"))
                }
            }
        }
        return out
    }

    private fun parseFriends(raw: String): List<BounzeFriend> {
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val arts = o.optJSONArray("artists")
                val artList = buildList {
                    if (arts != null) for (j in 0 until arts.length()) add(arts.optString(j))
                }
                add(
                    BounzeFriend(
                        id = o.optString("id"),
                        displayName = o.optString("name"),
                        handle = o.optString("handle"),
                        nowPlayingTitle = o.optString("npTitle"),
                        nowPlayingArtist = o.optString("npArtist"),
                        topArtists = artList,
                        accentHex = o.optLong("accent", 0xFF7CD4FF)
                    )
                )
            }
        }
    }

    private fun persistFriends(context: Context, list: List<BounzeFriend>) {
        val arr = JSONArray()
        list.forEach { f ->
            arr.put(
                JSONObject().apply {
                    put("id", f.id)
                    put("name", f.displayName)
                    put("handle", f.handle)
                    put("npTitle", f.nowPlayingTitle)
                    put("npArtist", f.nowPlayingArtist)
                    put("accent", f.accentHex)
                    put("artists", JSONArray().apply { f.topArtists.forEach { put(it) } })
                }
            )
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().putString("friends_json", arr.toString()).apply()
    }

    private fun parseMessages(raw: String): List<FriendDirectMessage> {
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    FriendDirectMessage(
                        id = o.optString("id"),
                        friendId = o.optString("fid"),
                        fromMe = o.optBoolean("me", true),
                        text = o.optString("txt"),
                        attachedTrackTitle = o.optString("atTitle"),
                        attachedTrackArtist = o.optString("atArtist"),
                        attachedShareUrl = o.optString("atUrl"),
                        timestampMs = o.optLong("ts")
                    )
                )
            }
        }
    }

    private fun persistMessages(context: Context, list: List<FriendDirectMessage>) {
        val arr = JSONArray()
        list.takeLast(120).forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("fid", m.friendId)
                    put("me", m.fromMe)
                    put("txt", m.text)
                    put("atTitle", m.attachedTrackTitle)
                    put("atArtist", m.attachedTrackArtist)
                    put("atUrl", m.attachedShareUrl)
                    put("ts", m.timestampMs)
                }
            )
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().putString("msgs_json", arr.toString()).apply()
    }

    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")

    private fun md5(input: String): String {
        val md = MessageDigest.getInstance("MD5")
        return md.digest(input.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }
}
