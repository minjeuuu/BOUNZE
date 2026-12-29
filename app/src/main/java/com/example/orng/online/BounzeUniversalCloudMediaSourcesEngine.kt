package com.example.orng.online

import android.content.Context
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

/**
 * All 16 supported universal cloud storage, self-hosted media server, NAS,
 * object storage, and local cloud-bridge source protocols in BOUNZE!.
 */
enum class CloudSourceType(
    val id: String,
    val displayName: String,
    val category: String,
    val defaultPort: String,
    val accentHex: Long,
    val authHint: String
) {
    WEBDAV(
        id = "webdav",
        displayName = "WebDAV / NAS",
        category = "Self-Hosted",
        defaultPort = "8080",
        accentHex = 0xFF7CD4FF,
        authHint = "URL + optional user/pass"
    ),
    RCLONE_BRIDGE(
        id = "rclone_bridge",
        displayName = "rclone Cloud Bridge",
        category = "Cloud Bridge",
        defaultPort = "8080",
        accentHex = 0xFFCCFF00,
        authHint = "http://127.0.0.1:8080 + user/pass"
    ),
    GOOGLE_DRIVE(
        id = "google_drive",
        displayName = "Google Drive",
        category = "Cloud Storage",
        defaultPort = "443",
        accentHex = 0xFF34A853,
        authHint = "OAuth Bearer Token or Folder ID + API Key"
    ),
    JELLYFIN(
        id = "jellyfin",
        displayName = "Jellyfin",
        category = "Media Server",
        defaultPort = "8096",
        accentHex = 0xFFAA5CC3,
        authHint = "Server URL + API Key or User/Pass"
    ),
    EMBY(
        id = "emby",
        displayName = "Emby",
        category = "Media Server",
        defaultPort = "8096",
        accentHex = 0xFF52B54B,
        authHint = "Server URL + API Key or User/Pass"
    ),
    NAVIDROME_SUBSONIC(
        id = "navidrome_subsonic",
        displayName = "Navidrome / Subsonic",
        category = "Media Server",
        defaultPort = "4533",
        accentHex = 0xFF3B82F6,
        authHint = "Server URL + User + Password (MD5 salt)"
    ),
    PLEX(
        id = "plex",
        displayName = "Plex Media Server",
        category = "Media Server",
        defaultPort = "32400",
        accentHex = 0xFFE5A00D,
        authHint = "Server URL + X-Plex-Token"
    ),
    AUDIOBOOKSHELF(
        id = "audiobookshelf",
        displayName = "Audiobookshelf",
        category = "Media Server",
        defaultPort = "13378",
        accentHex = 0xFFF59E0B,
        authHint = "Server URL + Bearer Token"
    ),
    NEXTCLOUD(
        id = "nextcloud",
        displayName = "Nextcloud / OwnCloud",
        category = "Self-Hosted",
        defaultPort = "443",
        accentHex = 0xFF0082C9,
        authHint = "Server URL + User + App Password"
    ),
    DROPBOX(
        id = "dropbox",
        displayName = "Dropbox",
        category = "Cloud Storage",
        defaultPort = "443",
        accentHex = 0xFF0061FF,
        authHint = "OAuth2 Access Token + Folder Path"
    ),
    ONEDRIVE(
        id = "onedrive",
        displayName = "OneDrive",
        category = "Cloud Storage",
        defaultPort = "443",
        accentHex = 0xFF0078D4,
        authHint = "Microsoft Graph Bearer Token"
    ),
    PCLOUD(
        id = "pcloud",
        displayName = "pCloud",
        category = "Cloud Storage",
        defaultPort = "443",
        accentHex = 0xFF17D0D5,
        authHint = "Auth Token + Folder ID"
    ),
    S3_COMPATIBLE(
        id = "s3_compatible",
        displayName = "S3 / R2 / MinIO / B2",
        category = "Object Storage",
        defaultPort = "443",
        accentHex = 0xFFFF9900,
        authHint = "Public/Signed Bucket Endpoint URL"
    ),
    HTTP_AUTOINDEX(
        id = "http_autoindex",
        displayName = "HTTP / Nginx / Caddy Index",
        category = "Self-Hosted",
        defaultPort = "80",
        accentHex = 0xFFFF6B9D,
        authHint = "Direct HTTP(S) Directory URL"
    ),
    ALIST_OPENLIST(
        id = "alist_openlist",
        displayName = "AList / OpenList",
        category = "Cloud Bridge",
        defaultPort = "5244",
        accentHex = 0xFF22D3EE,
        authHint = "Server URL + /dav + optional Token"
    ),
    SYNOLOGY_QNAP(
        id = "synology_qnap",
        displayName = "Synology / QNAP NAS",
        category = "Self-Hosted",
        defaultPort = "5006",
        accentHex = 0xFF6366F1,
        authHint = "NAS WebDAV URL + User + Password"
    );

    val isWebDavFamily: Boolean
        get() = when (this) {
            WEBDAV, RCLONE_BRIDGE, NEXTCLOUD, ALIST_OPENLIST, SYNOLOGY_QNAP -> true
            else -> false
        }

    val requiresBaseUrl: Boolean
        get() = when (this) {
            GOOGLE_DRIVE, DROPBOX, ONEDRIVE -> false
            else -> true
        }

    val defaultEndpointSuggestion: String
        get() = when (this) {
            WEBDAV -> "https://nas.local:8080"
            RCLONE_BRIDGE -> "http://127.0.0.1:8080"
            GOOGLE_DRIVE -> "https://www.googleapis.com"
            JELLYFIN -> "http://192.168.1.100:8096"
            EMBY -> "http://192.168.1.100:8096"
            NAVIDROME_SUBSONIC -> "http://192.168.1.100:4533"
            PLEX -> "http://192.168.1.100:32400"
            AUDIOBOOKSHELF -> "http://192.168.1.100:13378"
            NEXTCLOUD -> "https://cloud.example.com"
            DROPBOX -> "https://api.dropboxapi.com"
            ONEDRIVE -> "https://graph.microsoft.com"
            PCLOUD -> "https://api.pcloud.com"
            S3_COMPATIBLE -> "https://music-bucket.s3.amazonaws.com"
            HTTP_AUTOINDEX -> "https://files.example.com/music/"
            ALIST_OPENLIST -> "http://192.168.1.100:5244"
            SYNOLOGY_QNAP -> "https://nas.local:5006"
        }

    val defaultRootSuggestion: String
        get() = when (this) {
            GOOGLE_DRIVE -> "root"
            PCLOUD -> "0"
            DROPBOX -> "/Music"
            ONEDRIVE -> "/Music"
            S3_COMPATIBLE -> ""
            NEXTCLOUD -> "/Music"
            SYNOLOGY_QNAP -> "/music"
            else -> "/"
        }

    val protocolBadge: String
        get() = when (this) {
            WEBDAV -> "PROPFIND"
            RCLONE_BRIDGE -> "RCLONE DAV"
            GOOGLE_DRIVE -> "DRIVE V3"
            JELLYFIN -> "JELLYFIN API"
            EMBY -> "EMBY API"
            NAVIDROME_SUBSONIC -> "SUBSONIC 1.16"
            PLEX -> "PLEX XML/JSON"
            AUDIOBOOKSHELF -> "ABS REST"
            NEXTCLOUD -> "OC-DAV"
            DROPBOX -> "DBX V2"
            ONEDRIVE -> "MS GRAPH"
            PCLOUD -> "PCLOUD API"
            S3_COMPATIBLE -> "S3 LISTV2"
            HTTP_AUTOINDEX -> "HTTP INDEX"
            ALIST_OPENLIST -> "ALIST DAV"
            SYNOLOGY_QNAP -> "NAS DAV"
        }

    companion object {
        fun fromId(rawId: String?): CloudSourceType {
            if (rawId.isNullOrBlank()) return WEBDAV
            return entries.firstOrNull {
                it.id.equals(rawId.trim(), ignoreCase = true) ||
                    it.name.equals(rawId.trim(), ignoreCase = true)
            } ?: WEBDAV
        }
    }
}

/**
 * Persisted connection profile for any of the 16 cloud / self-hosted media sources.
 */
data class CloudSourceProfile(
    val id: String,
    val type: CloudSourceType,
    val displayName: String,
    val baseUrl: String,
    val username: String = "",
    val secretOrToken: String = "",
    val rootPathOrFolderId: String = "/",
    val extraApiKey: String = "",
    val lastTrackCount: Int = 0,
    val lastSyncedAtMs: Long = 0L
) {
    val isConfigured: Boolean
        get() = when (type) {
            CloudSourceType.GOOGLE_DRIVE -> {
                secretOrToken.isNotBlank() || extraApiKey.isNotBlank() || rootPathOrFolderId.trim().let {
                    it.isNotBlank() && it != "/"
                }
            }
            CloudSourceType.DROPBOX, CloudSourceType.ONEDRIVE -> secretOrToken.isNotBlank()
            CloudSourceType.PCLOUD -> secretOrToken.isNotBlank()
            else -> {
                val u = baseUrl.trim()
                u.startsWith("http://", ignoreCase = true) || u.startsWith("https://", ignoreCase = true)
            }
        }

    fun effectiveBaseUrl(): String {
        val trimmed = baseUrl.trim().trimEnd('/')
        if (trimmed.isNotBlank()) return trimmed
        return type.defaultEndpointSuggestion
    }
}

/**
 * Standardized playable remote audio track returned by any protocol adapter.
 */
data class CloudAudioTrack(
    val id: String,
    val sourceId: String,
    val sourceType: CloudSourceType,
    val title: String,
    val artist: String,
    val album: String,
    val streamUrl: String,
    val coverUrl: String? = null,
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L,
    val formatExt: String = "FLAC",
    val trackNumber: Int = 0,
    val folderPath: String = "",
    val sidecarLrcUrl: String? = null
) {
    val isLossless: Boolean
        get() = formatExt.uppercase(Locale.ROOT) in LOSSLESS_EXT_SET

    val displayArtist: String
        get() = artist.trim().ifBlank { "Unknown Artist" }

    val displayAlbum: String
        get() = album.trim().ifBlank {
            folderPath.trim('/').substringAfterLast('/').ifBlank { sourceType.displayName }
        }

    val normalizedCodecBadge: String
        get() = formatExt.trim().uppercase(Locale.ROOT).ifBlank { "AUDIO" }

    companion object {
        private val LOSSLESS_EXT_SET = setOf(
            "FLAC", "ALAC", "WAV", "AIFF", "AIF", "DSF", "DFF", "WV", "APE", "PCM"
        )
    }
}

/**
 * Result of testing reachability, authentication, and server telemetry for a profile.
 */
data class CloudConnectionTestResult(
    val ok: Boolean,
    val latencyMs: Long,
    val serverBanner: String,
    val trackPreviewCount: Int,
    val detailMessage: String
)

/**
 * Extended probe metrics recorded per source profile for the studio telemetry card.
 */
data class CloudProbeTelemetry(
    val sourceId: String,
    val ok: Boolean,
    val latencyMs: Long,
    val serverBanner: String,
    val supportsByteRangeSeek: Boolean,
    val httpStatusCode: Int,
    val authModeSummary: String,
    val trackPreviewCount: Int,
    val detailMessage: String,
    val testedAtMs: Long = System.currentTimeMillis()
)

/**
 * Real-time scan progress snapshot for active source indexing.
 */
data class CloudScanProgress(
    val sourceId: String,
    val isScanning: Boolean,
    val scannedFolders: Int = 0,
    val discoveredTracks: Int = 0,
    val currentFolder: String = "",
    val lastError: String? = null
)

/**
 * Album grouping model derived from scanned [CloudAudioTrack] entries.
 */
data class CloudAlbumGroup(
    val key: String,
    val albumTitle: String,
    val artistName: String,
    val sourceId: String,
    val sourceType: CloudSourceType,
    val coverUrl: String?,
    val tracks: List<CloudAudioTrack>,
    val totalSizeBytes: Long,
    val totalDurationMs: Long,
    val primaryCodec: String
)

/**
 * Quick-fill preset definition used in the Studio dynamic form.
 */
data class CloudQuickPreset(
    val id: String,
    val label: String,
    val type: CloudSourceType,
    val displayName: String,
    val baseUrl: String,
    val rootPathOrFolderId: String,
    val usernameHint: String = "",
    val portLabel: String = ""
)

enum class CloudTrackSortMode(val label: String) {
    TRACK_ORDER("Album Order"),
    TITLE_ASC("Title A-Z"),
    ARTIST_ASC("Artist A-Z"),
    SIZE_DESC("Largest First"),
    LOSSLESS_FIRST("Lossless First")
}

/**
 * Universal Cloud & Self-Hosted Media Sources Engine for BOUNZE!.
 *
 * Implements standards-compliant OkHttp protocol adapters across 16 remote media ecosystems:
 * - WebDAV / NAS / rclone Bridge / Nextcloud / OwnCloud / AList / OpenList / Synology / QNAP
 * - Google Drive API v3 (OAuth Bearer, API Key, & public folder view)
 * - Jellyfin & Emby Media Servers (API Key & User/Password AuthenticateByName)
 * - Navidrome & OpenSubsonic (MD5 Salted Token auth, search3 + album tree fallback)
 * - Plex Media Server (X-Plex-Token music library enumeration)
 * - Audiobookshelf (Bearer REST API with multi-file track expansion)
 * - Dropbox API v2 (recursive list_folder + cursor pagination + temporary link resolver)
 * - Microsoft OneDrive Graph v1.0 (recursive children walk + search fallback + link refresh)
 * - pCloud REST API (US & EU hosts, recursive listfolder + getfilelink resolver)
 * - S3 / Cloudflare R2 / MinIO / Backblaze B2 (ListObjectsV2 XML + optional AWS SigV4 signing)
 * - HTTP / Nginx / Caddy / Apache Directory Autoindex (recursive HTML/JSON link spider)
 */
object BounzeUniversalCloudMediaSourcesEngine {

    private const val PREF_NAME = "bounze_universal_cloud_sources_v1"
    private const val KEY_PROFILES_JSON = "profiles_v1_json"
    private const val KEY_TRACK_CACHE_PREFIX = "tracks_cache_v1_"
    private const val USER_AGENT = "BOUNZE/1.3.0 (Android Universal Cloud Engine)"
    private const val SUBSONIC_API_VERSION = "1.16.1"
    private const val SUBSONIC_CLIENT_NAME = "BOUNZE"
    private const val MAX_PROFILES = 32
    private const val MAX_CACHED_TRACKS_PER_SOURCE = 1500
    private const val TEMP_LINK_TTL_MS = 25L * 60L * 1000L
    private const val DROPBOX_LINK_TTL_MS = 180L * 60L * 1000L

    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private val AUDIO_EXTENSIONS = setOf(
        "flac", "alac", "wav", "aiff", "aif", "mp3", "m4a", "aac",
        "ogg", "opus", "wv", "ape", "dsf", "dff", "wma", "m4b", "mp4", "oga", "mka"
    )

    private val COVER_FILENAMES = setOf(
        "cover.jpg", "cover.jpeg", "cover.png", "cover.webp",
        "folder.jpg", "folder.jpeg", "folder.png", "folder.webp",
        "front.jpg", "front.jpeg", "front.png",
        "album.jpg", "album.jpeg", "album.png",
        "artwork.jpg", "artwork.jpeg", "artwork.png",
        "thumb.jpg", "thumb.png"
    )

    private val AUDIO_MIME_PREFIXES = listOf("audio/", "application/ogg", "application/flac")

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(24, TimeUnit.SECONDS)
            .writeTimeout(14, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private val authRedirectClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(24, TimeUnit.SECONDS)
            .writeTimeout(14, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }

    private val probeClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .writeTimeout(8, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private val _profilesFlow = MutableStateFlow<List<CloudSourceProfile>>(emptyList())
    val profilesFlow: StateFlow<List<CloudSourceProfile>> = _profilesFlow.asStateFlow()

    private val _tracksBySourceFlow = MutableStateFlow<Map<String, List<CloudAudioTrack>>>(emptyMap())
    val tracksBySourceFlow: StateFlow<Map<String, List<CloudAudioTrack>>> = _tracksBySourceFlow.asStateFlow()

    private val _scanProgressFlow = MutableStateFlow<Map<String, CloudScanProgress>>(emptyMap())
    val scanProgressFlow: StateFlow<Map<String, CloudScanProgress>> = _scanProgressFlow.asStateFlow()

    private val _probeTelemetryFlow = MutableStateFlow<Map<String, CloudProbeTelemetry>>(emptyMap())
    val probeTelemetryFlow: StateFlow<Map<String, CloudProbeTelemetry>> = _probeTelemetryFlow.asStateFlow()

    private data class CachedResolvedLink(val url: String, val expiresAtMs: Long)
    private data class EmbySession(val accessToken: String, val userId: String, val createdAtMs: Long)

    private val tempLinkCache = ConcurrentHashMap<String, CachedResolvedLink>()
    private val embySessionCache = ConcurrentHashMap<String, EmbySession>()
    private val secureRandom = SecureRandom()

    @Volatile
    private var hydratedOnce = false

    val quickPresets: List<CloudQuickPreset> = listOf(
        CloudQuickPreset(
            id = "preset_rclone",
            label = "rclone Localhost :8080",
            type = CloudSourceType.RCLONE_BRIDGE,
            displayName = "rclone Cloud Bridge",
            baseUrl = "http://127.0.0.1:8080",
            rootPathOrFolderId = "/",
            portLabel = ":8080"
        ),
        CloudQuickPreset(
            id = "preset_jellyfin",
            label = "Jellyfin LAN :8096",
            type = CloudSourceType.JELLYFIN,
            displayName = "Home Jellyfin",
            baseUrl = "http://192.168.1.100:8096",
            rootPathOrFolderId = "/",
            portLabel = ":8096"
        ),
        CloudQuickPreset(
            id = "preset_navidrome",
            label = "Navidrome :4533",
            type = CloudSourceType.NAVIDROME_SUBSONIC,
            displayName = "Navidrome Hi-Res",
            baseUrl = "http://192.168.1.100:4533",
            rootPathOrFolderId = "/",
            portLabel = ":4533"
        ),
        CloudQuickPreset(
            id = "preset_plex",
            label = "Plex :32400",
            type = CloudSourceType.PLEX,
            displayName = "Plex Music Vault",
            baseUrl = "http://192.168.1.100:32400",
            rootPathOrFolderId = "/",
            portLabel = ":32400"
        ),
        CloudQuickPreset(
            id = "preset_gdrive",
            label = "Google Drive Folder",
            type = CloudSourceType.GOOGLE_DRIVE,
            displayName = "Google Drive Lossless",
            baseUrl = "https://www.googleapis.com",
            rootPathOrFolderId = "root",
            portLabel = "API v3"
        ),
        CloudQuickPreset(
            id = "preset_nextcloud",
            label = "Nextcloud WebDAV",
            type = CloudSourceType.NEXTCLOUD,
            displayName = "Nextcloud Audio",
            baseUrl = "https://cloud.example.com",
            rootPathOrFolderId = "/Music",
            portLabel = ":443"
        ),
        CloudQuickPreset(
            id = "preset_alist",
            label = "AList :5244",
            type = CloudSourceType.ALIST_OPENLIST,
            displayName = "AList Multi-Cloud",
            baseUrl = "http://192.168.1.100:5244",
            rootPathOrFolderId = "/",
            portLabel = ":5244"
        ),
        CloudQuickPreset(
            id = "preset_s3",
            label = "S3 / R2 Bucket",
            type = CloudSourceType.S3_COMPATIBLE,
            displayName = "S3 Lossless Bucket",
            baseUrl = "https://bucket.s3.amazonaws.com",
            rootPathOrFolderId = "",
            portLabel = "ListV2"
        ),
        CloudQuickPreset(
            id = "preset_abs",
            label = "Audiobookshelf :13378",
            type = CloudSourceType.AUDIOBOOKSHELF,
            displayName = "Audiobookshelf",
            baseUrl = "http://192.168.1.100:13378",
            rootPathOrFolderId = "/",
            portLabel = ":13378"
        ),
        CloudQuickPreset(
            id = "preset_synology",
            label = "Synology NAS :5006",
            type = CloudSourceType.SYNOLOGY_QNAP,
            displayName = "Synology Music NAS",
            baseUrl = "https://nas.local:5006",
            rootPathOrFolderId = "/music",
            portLabel = ":5006"
        )
    )

    // =========================================================================
    // 1. PERSISTENCE & REACTIVE HYDRATION
    // =========================================================================

    fun hydrate(context: Context) {
        if (hydratedOnce && _profilesFlow.value.isNotEmpty()) return
        val loaded = loadProfiles(context)
        val cachedMap = LinkedHashMap<String, List<CloudAudioTrack>>()
        for (p in loaded) {
            val tracks = loadCachedTracks(context, p.id)
            if (tracks.isNotEmpty()) {
                cachedMap[p.id] = tracks
            }
        }
        if (cachedMap.isNotEmpty()) {
            _tracksBySourceFlow.update { existing ->
                val merged = LinkedHashMap(existing)
                for ((k, v) in cachedMap) {
                    if (merged[k].isNullOrEmpty()) merged[k] = v
                }
                merged
            }
        }
        hydratedOnce = true
    }

    fun saveProfiles(context: Context, profiles: List<CloudSourceProfile>) {
        val cleanList = profiles
            .distinctBy { it.id.ifBlank { UUID.randomUUID().toString() } }
            .take(MAX_PROFILES)
        val arr = JSONArray()
        for (profile in cleanList) {
            arr.put(serializeProfile(profile))
        }
        context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PROFILES_JSON, arr.toString())
            .apply()
        _profilesFlow.value = cleanList
    }

    fun loadProfiles(context: Context): List<CloudSourceProfile> {
        val sp = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val raw = sp.getString(KEY_PROFILES_JSON, "[]").orEmpty()
        val parsed = runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    deserializeProfile(obj)?.let { add(it) }
                }
            }
        }.getOrDefault(emptyList())

        val finalList = if (parsed.isNotEmpty()) {
            parsed
        } else {
            migrateLegacyWebDavProfiles(context)
        }
        _profilesFlow.value = finalList
        return finalList
    }

    fun upsertProfile(context: Context, profile: CloudSourceProfile): List<CloudSourceProfile> {
        val current = loadProfiles(context).toMutableList()
        val normalizedId = profile.id.trim().ifBlank { generateProfileId(profile.type) }
        val normalized = profile.copy(
            id = normalizedId,
            displayName = profile.displayName.trim().ifBlank { profile.type.displayName },
            baseUrl = profile.baseUrl.trim().trimEnd('/'),
            username = profile.username.trim(),
            secretOrToken = profile.secretOrToken.trim(),
            rootPathOrFolderId = profile.rootPathOrFolderId.trim().ifBlank { profile.type.defaultRootSuggestion },
            extraApiKey = profile.extraApiKey.trim()
        )
        val idx = current.indexOfFirst { it.id == normalizedId }
        if (idx >= 0) {
            current[idx] = normalized
        } else {
            current.add(0, normalized)
        }
        embySessionCache.remove(normalizedId)
        saveProfiles(context, current)
        return _profilesFlow.value
    }

    fun deleteProfile(context: Context, profileId: String): List<CloudSourceProfile> {
        val updated = loadProfiles(context).filterNot { it.id == profileId }
        saveProfiles(context, updated)
        context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_TRACK_CACHE_PREFIX + profileId)
            .apply()
        embySessionCache.remove(profileId)
        _tracksBySourceFlow.update { it - profileId }
        _probeTelemetryFlow.update { it - profileId }
        _scanProgressFlow.update { it - profileId }
        return updated
    }

    fun generateProfileId(type: CloudSourceType): String {
        val shortUid = UUID.randomUUID().toString().substring(0, 8)
        return "${type.id}_$shortUid"
    }

    private fun migrateLegacyWebDavProfiles(context: Context): List<CloudSourceProfile> {
        val legacy = runCatching { BounzeWebDavNasLibraryEngine.loadServerProfiles(context) }
            .getOrDefault(emptyList())
        if (legacy.isEmpty()) return emptyList()
        return legacy.mapIndexed { idx, cfg ->
            val inferredType = when {
                cfg.serverUrl.contains("127.0.0.1") || cfg.serverUrl.contains("localhost") -> CloudSourceType.RCLONE_BRIDGE
                cfg.serverUrl.contains("/remote.php/dav", ignoreCase = true) -> CloudSourceType.NEXTCLOUD
                cfg.serverUrl.contains(":5244") || cfg.serverUrl.endsWith("/dav", ignoreCase = true) -> CloudSourceType.ALIST_OPENLIST
                cfg.serverUrl.contains(":5006") || cfg.serverUrl.contains(":5005") -> CloudSourceType.SYNOLOGY_QNAP
                else -> CloudSourceType.WEBDAV
            }
            CloudSourceProfile(
                id = "migrated_webdav_$idx",
                type = inferredType,
                displayName = cfg.displayName.ifBlank { inferredType.displayName },
                baseUrl = cfg.serverUrl.trimEnd('/'),
                username = cfg.username,
                secretOrToken = cfg.password,
                rootPathOrFolderId = cfg.rootPath.ifBlank { "/" }
            )
        }
    }

    private fun saveCachedTracks(context: Context, sourceId: String, tracks: List<CloudAudioTrack>) {
        runCatching {
            val arr = JSONArray()
            tracks.take(MAX_CACHED_TRACKS_PER_SOURCE).forEach { track ->
                arr.put(serializeTrack(track))
            }
            context.applicationContext
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_TRACK_CACHE_PREFIX + sourceId, arr.toString())
                .apply()
        }
    }

    private fun loadCachedTracks(context: Context, sourceId: String): List<CloudAudioTrack> {
        return runCatching {
            val raw = context.applicationContext
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .getString(KEY_TRACK_CACHE_PREFIX + sourceId, null)
                ?: return emptyList()
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    deserializeTrack(obj)?.let { add(it) }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeProfile(profile: CloudSourceProfile): JSONObject {
        return JSONObject().apply {
            put("id", profile.id)
            put("type", profile.type.id)
            put("displayName", profile.displayName)
            put("baseUrl", profile.baseUrl)
            put("username", profile.username)
            put("secretOrToken", profile.secretOrToken)
            put("rootPathOrFolderId", profile.rootPathOrFolderId)
            put("extraApiKey", profile.extraApiKey)
            put("lastTrackCount", profile.lastTrackCount)
            put("lastSyncedAtMs", profile.lastSyncedAtMs)
        }
    }

    private fun deserializeProfile(obj: JSONObject): CloudSourceProfile? {
        val id = obj.optString("id").trim()
        if (id.isBlank()) return null
        val type = CloudSourceType.fromId(obj.optString("type"))
        return CloudSourceProfile(
            id = id,
            type = type,
            displayName = obj.optString("displayName").ifBlank { type.displayName },
            baseUrl = obj.optString("baseUrl").trim().trimEnd('/'),
            username = obj.optString("username").trim(),
            secretOrToken = obj.optString("secretOrToken").trim(),
            rootPathOrFolderId = obj.optString("rootPathOrFolderId").ifBlank { type.defaultRootSuggestion },
            extraApiKey = obj.optString("extraApiKey").trim(),
            lastTrackCount = obj.optInt("lastTrackCount", 0),
            lastSyncedAtMs = obj.optLong("lastSyncedAtMs", 0L)
        )
    }

    private fun serializeTrack(t: CloudAudioTrack): JSONObject {
        return JSONObject().apply {
            put("id", t.id)
            put("sourceId", t.sourceId)
            put("sourceType", t.sourceType.id)
            put("title", t.title)
            put("artist", t.artist)
            put("album", t.album)
            put("streamUrl", t.streamUrl)
            put("coverUrl", t.coverUrl ?: JSONObject.NULL)
            put("durationMs", t.durationMs)
            put("sizeBytes", t.sizeBytes)
            put("formatExt", t.formatExt)
            put("trackNumber", t.trackNumber)
            put("folderPath", t.folderPath)
            put("sidecarLrcUrl", t.sidecarLrcUrl ?: JSONObject.NULL)
        }
    }

    private fun deserializeTrack(o: JSONObject): CloudAudioTrack? {
        val id = o.optString("id").trim()
        val stream = o.optString("streamUrl").trim()
        if (id.isBlank() || stream.isBlank()) return null
        return CloudAudioTrack(
            id = id,
            sourceId = o.optString("sourceId"),
            sourceType = CloudSourceType.fromId(o.optString("sourceType")),
            title = o.optString("title", "Untitled"),
            artist = o.optString("artist", ""),
            album = o.optString("album", ""),
            streamUrl = stream,
            coverUrl = o.optString("coverUrl").takeIf { it.isNotBlank() && it != "null" },
            durationMs = o.optLong("durationMs", 0L),
            sizeBytes = o.optLong("sizeBytes", 0L),
            formatExt = o.optString("formatExt", "FLAC"),
            trackNumber = o.optInt("trackNumber", 0),
            folderPath = o.optString("folderPath", ""),
            sidecarLrcUrl = o.optString("sidecarLrcUrl").takeIf { it.isNotBlank() && it != "null" }
        )
    }

    // =========================================================================
    // 2. PUBLIC ENGINE ENTRYPOINTS
    // =========================================================================

    /**
     * Probes reachability, authentication, latency, server banner, and byte-range seek support
     * for the given [profile] without mutating saved state.
     */
    suspend fun testConnection(profile: CloudSourceProfile): CloudConnectionTestResult =
        withContext(Dispatchers.IO) {
            val startNs = System.nanoTime()
            if (!profile.isConfigured) {
                val res = CloudConnectionTestResult(
                    ok = false,
                    latencyMs = 0L,
                    serverBanner = profile.type.protocolBadge,
                    trackPreviewCount = 0,
                    detailMessage = "Missing required endpoint URL or credentials (${profile.type.authHint})"
                )
                recordProbeTelemetry(profile.id, res, supportsRange = false, statusCode = 0, authSummary = "Incomplete")
                return@withContext res
            }

            try {
                val probeOutcome = when (profile.type) {
                    CloudSourceType.WEBDAV,
                    CloudSourceType.RCLONE_BRIDGE,
                    CloudSourceType.NEXTCLOUD,
                    CloudSourceType.ALIST_OPENLIST,
                    CloudSourceType.SYNOLOGY_QNAP -> testWebDavFamily(profile)

                    CloudSourceType.GOOGLE_DRIVE -> testGoogleDrive(profile)
                    CloudSourceType.JELLYFIN,
                    CloudSourceType.EMBY -> testJellyfinOrEmby(profile)
                    CloudSourceType.NAVIDROME_SUBSONIC -> testNavidromeSubsonic(profile)
                    CloudSourceType.PLEX -> testPlex(profile)
                    CloudSourceType.AUDIOBOOKSHELF -> testAudiobookshelf(profile)
                    CloudSourceType.DROPBOX -> testDropbox(profile)
                    CloudSourceType.ONEDRIVE -> testOneDrive(profile)
                    CloudSourceType.PCLOUD -> testPCloud(profile)
                    CloudSourceType.S3_COMPATIBLE -> testS3Compatible(profile)
                    CloudSourceType.HTTP_AUTOINDEX -> testHttpAutoindex(profile)
                }

                val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
                val finalResult = probeOutcome.result.copy(latencyMs = elapsedMs)
                recordProbeTelemetry(
                    sourceId = profile.id,
                    result = finalResult,
                    supportsRange = probeOutcome.supportsByteRangeSeek,
                    statusCode = probeOutcome.httpStatusCode,
                    authSummary = probeOutcome.authModeSummary
                )
                finalResult
            } catch (e: Throwable) {
                val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
                val msg = e.message?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
                val fail = CloudConnectionTestResult(
                    ok = false,
                    latencyMs = elapsedMs,
                    serverBanner = profile.type.protocolBadge,
                    trackPreviewCount = 0,
                    detailMessage = msg
                )
                recordProbeTelemetry(
                    sourceId = profile.id,
                    result = fail,
                    supportsRange = false,
                    statusCode = 0,
                    authSummary = "Error"
                )
                fail
            }
        }

    /**
     * Scans and indexes playable audio tracks from [profile] using its real network protocol,
     * updates reactive [tracksBySourceFlow], persists track cache, and refreshes profile sync counts.
     */
    suspend fun scanSourceTracks(
        context: Context,
        profile: CloudSourceProfile,
        maxTracks: Int = 1500
    ): Result<List<CloudAudioTrack>> = withContext(Dispatchers.IO) {
        if (!profile.isConfigured) {
            return@withContext Result.failure(
                IllegalArgumentException("Configure ${profile.type.displayName} credentials or URL first")
            )
        }

        val cappedLimit = maxTracks.coerceIn(1, 3000)
        updateScanProgress(
            CloudScanProgress(
                sourceId = profile.id,
                isScanning = true,
                scannedFolders = 0,
                discoveredTracks = 0,
                currentFolder = profile.rootPathOrFolderId
            )
        )

        val result = runCatching {
            val rawTracks = when (profile.type) {
                CloudSourceType.WEBDAV,
                CloudSourceType.RCLONE_BRIDGE,
                CloudSourceType.NEXTCLOUD,
                CloudSourceType.ALIST_OPENLIST,
                CloudSourceType.SYNOLOGY_QNAP -> scanWebDavFamily(profile, cappedLimit)

                CloudSourceType.GOOGLE_DRIVE -> scanGoogleDrive(profile, cappedLimit)
                CloudSourceType.JELLYFIN,
                CloudSourceType.EMBY -> scanJellyfinOrEmby(profile, cappedLimit)
                CloudSourceType.NAVIDROME_SUBSONIC -> scanNavidromeSubsonic(profile, cappedLimit)
                CloudSourceType.PLEX -> scanPlex(profile, cappedLimit)
                CloudSourceType.AUDIOBOOKSHELF -> scanAudiobookshelf(profile, cappedLimit)
                CloudSourceType.DROPBOX -> scanDropbox(profile, cappedLimit)
                CloudSourceType.ONEDRIVE -> scanOneDrive(profile, cappedLimit)
                CloudSourceType.PCLOUD -> scanPCloud(profile, cappedLimit)
                CloudSourceType.S3_COMPATIBLE -> scanS3Compatible(profile, cappedLimit)
                CloudSourceType.HTTP_AUTOINDEX -> scanHttpAutoindex(profile, cappedLimit)
            }

            val deduped = rawTracks
                .distinctBy { "${it.id}|${it.streamUrl}" }
                .take(cappedLimit)

            _tracksBySourceFlow.update { current ->
                current + (profile.id to deduped)
            }
            saveCachedTracks(context, profile.id, deduped)

            val updatedProfile = profile.copy(
                lastTrackCount = deduped.size,
                lastSyncedAtMs = System.currentTimeMillis()
            )
            if (_profilesFlow.value.any { it.id == profile.id }) {
                upsertProfile(context, updatedProfile)
            }

            updateScanProgress(
                CloudScanProgress(
                    sourceId = profile.id,
                    isScanning = false,
                    scannedFolders = _scanProgressFlow.value[profile.id]?.scannedFolders ?: 1,
                    discoveredTracks = deduped.size,
                    currentFolder = "",
                    lastError = null
                )
            )
            deduped
        }

        result.onFailure { err ->
            updateScanProgress(
                CloudScanProgress(
                    sourceId = profile.id,
                    isScanning = false,
                    scannedFolders = _scanProgressFlow.value[profile.id]?.scannedFolders ?: 0,
                    discoveredTracks = _tracksBySourceFlow.value[profile.id]?.size ?: 0,
                    currentFolder = "",
                    lastError = err.message ?: err.javaClass.simpleName
                )
            )
        }
        result
    }

    /**
     * Resolves an immediately playable HTTPS/HTTP stream URL for [track].
     * For protocols whose direct download links expire or require on-demand resolution
     * (Dropbox temporary links, pCloud getfilelink, OneDrive Graph downloadUrl refresh,
     * private S3 SigV4 presigned URLs, or AList JSON links), performs fresh resolution
     * with short-lived in-memory caching.
     */
    suspend fun resolvePlayableStreamUrl(
        profile: CloudSourceProfile,
        track: CloudAudioTrack
    ): String = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val cacheKey = "${profile.id}|${track.id}|${track.streamUrl}"
        tempLinkCache[cacheKey]?.let { cached ->
            if (cached.expiresAtMs > now && cached.url.startsWith("http", ignoreCase = true)) {
                return@withContext cached.url
            }
        }

        val resolved = runCatching {
            when (profile.type) {
                CloudSourceType.DROPBOX -> resolveDropboxTemporaryLink(profile, track)
                CloudSourceType.PCLOUD -> resolvePCloudFileLink(profile, track)
                CloudSourceType.ONEDRIVE -> resolveOneDriveFreshDownloadUrl(profile, track)
                CloudSourceType.S3_COMPATIBLE -> resolveS3PlayableUrl(profile, track)
                CloudSourceType.ALIST_OPENLIST -> resolveAListPlayableUrl(profile, track)
                CloudSourceType.WEBDAV,
                CloudSourceType.RCLONE_BRIDGE,
                CloudSourceType.NEXTCLOUD,
                CloudSourceType.SYNOLOGY_QNAP -> {
                    val cfg = toWebDavConfig(profile)
                    BounzeWebDavNasLibraryEngine.buildAuthenticatedStreamUrl(cfg, track.streamUrl)
                }
                else -> track.streamUrl
            }
        }.getOrDefault(track.streamUrl)

        if (resolved.startsWith("http", ignoreCase = true)) {
            val ttl = when (profile.type) {
                CloudSourceType.DROPBOX -> DROPBOX_LINK_TTL_MS
                CloudSourceType.PCLOUD, CloudSourceType.ONEDRIVE, CloudSourceType.S3_COMPATIBLE -> TEMP_LINK_TTL_MS
                else -> 0L
            }
            if (ttl > 0L) {
                tempLinkCache[cacheKey] = CachedResolvedLink(resolved, now + ttl)
            }
        }
        resolved
    }

    /**
     * Groups a flat list of [CloudAudioTrack] items into album buckets sorted alphabetically
     * with tracks ordered by track number then filename/title.
     */
    fun groupTracksByAlbum(tracks: List<CloudAudioTrack>): List<CloudAlbumGroup> {
        if (tracks.isEmpty()) return emptyList()
        return tracks
            .groupBy { t ->
                "${t.sourceId}|${t.displayAlbum.lowercase(Locale.ROOT)}"
            }
            .map { (key, list) ->
                val sorted = list.sortedWith(
                    compareBy<CloudAudioTrack>(
                        { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE },
                        { it.title.lowercase(Locale.ROOT) }
                    )
                )
                val first = sorted.first()
                val artists = sorted.map { it.displayArtist }.distinct()
                val artistLabel = when {
                    artists.size == 1 -> artists.first()
                    artists.size <= 3 -> artists.joinToString(", ")
                    else -> "Various Artists"
                }
                val cover = sorted.firstNotNullOfOrNull { it.coverUrl }
                val primaryCodec = sorted
                    .groupingBy { it.normalizedCodecBadge }
                    .eachCount()
                    .maxByOrNull { it.value }
                    ?.key ?: first.normalizedCodecBadge
                CloudAlbumGroup(
                    key = key,
                    albumTitle = first.displayAlbum,
                    artistName = artistLabel,
                    sourceId = first.sourceId,
                    sourceType = first.sourceType,
                    coverUrl = cover,
                    tracks = sorted,
                    totalSizeBytes = sorted.sumOf { it.sizeBytes.coerceAtLeast(0L) },
                    totalDurationMs = sorted.sumOf { it.durationMs.coerceAtLeast(0L) },
                    primaryCodec = primaryCodec
                )
            }
            .sortedBy { it.albumTitle.lowercase(Locale.ROOT) }
    }

    /**
     * Filters and sorts tracks for instant local search inside the Cloud Sources Studio.
     */
    fun filterAndSortTracks(
        tracks: List<CloudAudioTrack>,
        query: String,
        codecFilter: String = "ALL",
        sortMode: CloudTrackSortMode = CloudTrackSortMode.TRACK_ORDER
    ): List<CloudAudioTrack> {
        val q = query.trim().lowercase(Locale.ROOT)
        val filtered = tracks.filter { t ->
            val matchesCodec = when (codecFilter.uppercase(Locale.ROOT)) {
                "ALL" -> true
                "LOSSLESS" -> t.isLossless
                else -> t.normalizedCodecBadge.equals(codecFilter, ignoreCase = true)
            }
            if (!matchesCodec) return@filter false
            if (q.isBlank()) return@filter true
            t.title.lowercase(Locale.ROOT).contains(q) ||
                t.artist.lowercase(Locale.ROOT).contains(q) ||
                t.album.lowercase(Locale.ROOT).contains(q) ||
                t.folderPath.lowercase(Locale.ROOT).contains(q) ||
                t.formatExt.lowercase(Locale.ROOT).contains(q)
        }
        return when (sortMode) {
            CloudTrackSortMode.TRACK_ORDER -> filtered.sortedWith(
                compareBy<CloudAudioTrack>(
                    { it.displayAlbum.lowercase(Locale.ROOT) },
                    { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE },
                    { it.title.lowercase(Locale.ROOT) }
                )
            )
            CloudTrackSortMode.TITLE_ASC -> filtered.sortedBy { it.title.lowercase(Locale.ROOT) }
            CloudTrackSortMode.ARTIST_ASC -> filtered.sortedWith(
                compareBy<CloudAudioTrack>(
                    { it.displayArtist.lowercase(Locale.ROOT) },
                    { it.displayAlbum.lowercase(Locale.ROOT) },
                    { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE }
                )
            )
            CloudTrackSortMode.SIZE_DESC -> filtered.sortedByDescending { it.sizeBytes }
            CloudTrackSortMode.LOSSLESS_FIRST -> filtered.sortedWith(
                compareByDescending<CloudAudioTrack> { it.isLossless }
                    .thenBy { it.displayAlbum.lowercase(Locale.ROOT) }
                    .thenBy { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE }
            )
        }
    }

    // =========================================================================
    // 3. WEBDAV / RCLONE / NEXTCLOUD / ALIST / SYNOLOGY / QNAP ADAPTER
    // =========================================================================

    private data class InternalProbeOutcome(
        val result: CloudConnectionTestResult,
        val supportsByteRangeSeek: Boolean,
        val httpStatusCode: Int,
        val authModeSummary: String
    )

    private fun toWebDavConfig(profile: CloudSourceProfile): BounzeWebDavNasLibraryEngine.WebDavServerConfig {
        val rawBase = profile.baseUrl.trim().trimEnd('/')
        val user = profile.username.trim()
        val effectiveUrl = when (profile.type) {
            CloudSourceType.NEXTCLOUD -> {
                if (rawBase.contains("/remote.php/dav", ignoreCase = true) ||
                    rawBase.contains("/remote.php/webdav", ignoreCase = true)
                ) {
                    rawBase
                } else if (user.isNotBlank()) {
                    val encUser = encodeSegment(user)
                    "$rawBase/remote.php/dav/files/$encUser"
                } else {
                    "$rawBase/remote.php/webdav"
                }
            }
            CloudSourceType.ALIST_OPENLIST -> {
                if (rawBase.endsWith("/dav", ignoreCase = true) ||
                    rawBase.contains("/dav/", ignoreCase = true)
                ) {
                    rawBase
                } else {
                    "$rawBase/dav"
                }
            }
            else -> rawBase
        }
        val rootPath = profile.rootPathOrFolderId.trim().ifBlank { "/" }
        return BounzeWebDavNasLibraryEngine.WebDavServerConfig(
            serverUrl = effectiveUrl,
            username = user,
            password = profile.secretOrToken,
            rootPath = rootPath,
            displayName = profile.displayName.ifBlank { profile.type.displayName }
        )
    }

    private suspend fun testWebDavFamily(profile: CloudSourceProfile): InternalProbeOutcome {
        // For AList/OpenList, if user supplied an API token without WebDAV credentials, try AList REST API too
        if (profile.type == CloudSourceType.ALIST_OPENLIST &&
            profile.username.isBlank() &&
            profile.secretOrToken.isNotBlank() &&
            !profile.baseUrl.contains("/dav", ignoreCase = true)
        ) {
            val apiProbe = runCatching { testAListJsonApi(profile) }.getOrNull()
            if (apiProbe != null && apiProbe.result.ok) {
                return apiProbe
            }
        }

        val davCfg = toWebDavConfig(profile)
        val probe = BounzeWebDavNasLibraryEngine.probeServerCapabilities(davCfg)
        return probe.fold(
            onSuccess = { summary ->
                val authMode = if (davCfg.username.isNotBlank()) "Basic Auth (RFC 7617)" else "Anonymous WebDAV"
                val detail = buildString {
                    append("Connected to ").append(summary.serverBanner)
                    append(" • ").append(summary.rootEntryCount).append(" root items")
                    if (summary.supportsByteRangeSeek) append(" • Byte-Range Seek OK")
                }
                InternalProbeOutcome(
                    result = CloudConnectionTestResult(
                        ok = true,
                        latencyMs = 0L,
                        serverBanner = summary.serverBanner,
                        trackPreviewCount = summary.rootEntryCount,
                        detailMessage = detail
                    ),
                    supportsByteRangeSeek = summary.supportsByteRangeSeek,
                    httpStatusCode = 207,
                    authModeSummary = authMode
                )
            },
            onFailure = { err ->
                // Secondary fallback for AList REST API if PROPFIND returned 404/405
                if (profile.type == CloudSourceType.ALIST_OPENLIST) {
                    val apiFallback = runCatching { testAListJsonApi(profile) }.getOrNull()
                    if (apiFallback != null && apiFallback.result.ok) {
                        return apiFallback
                    }
                }
                InternalProbeOutcome(
                    result = CloudConnectionTestResult(
                        ok = false,
                        latencyMs = 0L,
                        serverBanner = profile.type.protocolBadge,
                        trackPreviewCount = 0,
                        detailMessage = err.message ?: "WebDAV PROPFIND failed"
                    ),
                    supportsByteRangeSeek = false,
                    httpStatusCode = 0,
                    authModeSummary = "WebDAV Failed"
                )
            }
        )
    }

    private suspend fun scanWebDavFamily(
        profile: CloudSourceProfile,
        maxTracks: Int
    ): List<CloudAudioTrack> {
        if (profile.type == CloudSourceType.ALIST_OPENLIST &&
            profile.username.isBlank() &&
            profile.secretOrToken.isNotBlank() &&
            !profile.baseUrl.contains("/dav", ignoreCase = true)
        ) {
            val apiTracks = runCatching { scanAListJsonApi(profile, maxTracks) }.getOrDefault(emptyList())
            if (apiTracks.isNotEmpty()) return apiTracks
        }

        val davCfg = toWebDavConfig(profile)
        val rawTracks = BounzeWebDavNasLibraryEngine.scanAudioLibrary(
            config = davCfg,
            maxDepth = 6,
            maxTracks = maxTracks
        )

        if (rawTracks.isEmpty() && profile.type == CloudSourceType.ALIST_OPENLIST) {
            val fallback = runCatching { scanAListJsonApi(profile, maxTracks) }.getOrDefault(emptyList())
            if (fallback.isNotEmpty()) return fallback
        }

        return rawTracks.mapIndexed { idx, w ->
            val authStreamUrl = BounzeWebDavNasLibraryEngine.buildAuthenticatedStreamUrl(davCfg, w.url)
            val authCoverUrl = w.coverUrl?.let { BounzeWebDavNasLibraryEngine.buildAuthenticatedStreamUrl(davCfg, it) }
            val authLrcUrl = w.sidecarLrcUrl?.let { BounzeWebDavNasLibraryEngine.buildAuthenticatedStreamUrl(davCfg, it) }
            val parsedMeta = parseArtistTitleFromFilename(w.fileName, fallbackArtist = w.artistGuess)
            CloudAudioTrack(
                id = "${profile.id}_dav_${md5Hex(w.url).take(12)}_$idx",
                sourceId = profile.id,
                sourceType = profile.type,
                title = parsedMeta.title.ifBlank { w.title },
                artist = parsedMeta.artist.ifBlank { w.artistGuess },
                album = w.folderAlbum.ifBlank { profile.displayName },
                streamUrl = authStreamUrl,
                coverUrl = authCoverUrl,
                durationMs = 0L,
                sizeBytes = w.sizeBytes,
                formatExt = w.extension.uppercase(Locale.ROOT),
                trackNumber = if (w.trackNumber > 0) w.trackNumber else parsedMeta.trackNumber,
                folderPath = w.folderAlbum,
                sidecarLrcUrl = authLrcUrl
            )
        }
    }

    private fun testAListJsonApi(profile: CloudSourceProfile): InternalProbeOutcome {
        val base = profile.baseUrl.trim().trimEnd('/').removeSuffix("/dav")
        val path = profile.rootPathOrFolderId.trim().ifBlank { "/" }
        val payload = JSONObject().apply {
            put("path", path)
            put("password", profile.extraApiKey)
            put("page", 1)
            put("per_page", 50)
            put("refresh", false)
        }
        val req = Request.Builder()
            .url("$base/api/fs/list")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .header("User-Agent", USER_AGENT)
            .apply {
                if (profile.secretOrToken.isNotBlank()) {
                    header("Authorization", profile.secretOrToken)
                }
            }
            .build()
        probeClient.newCall(req).execute().use { resp ->
            val bodyStr = resp.body?.string().orEmpty()
            val json = runCatching { JSONObject(bodyStr) }.getOrNull()
            val apiCode = json?.optInt("code", resp.code) ?: resp.code
            if (resp.isSuccessful && apiCode == 200) {
                val data = json?.optJSONObject("data")
                val total = data?.optInt("total", 0) ?: 0
                val provider = data?.optString("provider").orEmpty().ifBlank { "AList API" }
                return InternalProbeOutcome(
                    result = CloudConnectionTestResult(
                        ok = true,
                        latencyMs = 0L,
                        serverBanner = "AList ($provider)",
                        trackPreviewCount = total,
                        detailMessage = "AList JSON API OK • $total entries in $path"
                    ),
                    supportsByteRangeSeek = true,
                    httpStatusCode = resp.code,
                    authModeSummary = if (profile.secretOrToken.isNotBlank()) "AList Token" else "AList Public"
                )
            }
            val msg = json?.optString("message").orEmpty().ifBlank { "HTTP ${resp.code}" }
            return InternalProbeOutcome(
                result = CloudConnectionTestResult(
                    ok = false,
                    latencyMs = 0L,
                    serverBanner = "AList API",
                    trackPreviewCount = 0,
                    detailMessage = "AList error: $msg"
                ),
                supportsByteRangeSeek = false,
                httpStatusCode = resp.code,
                authModeSummary = "AList API"
            )
        }
    }

    private fun scanAListJsonApi(profile: CloudSourceProfile, maxTracks: Int): List<CloudAudioTrack> {
        val base = profile.baseUrl.trim().trimEnd('/').removeSuffix("/dav")
        val rootPath = profile.rootPathOrFolderId.trim().ifBlank { "/" }
        val found = ArrayList<CloudAudioTrack>()
        val queue = ArrayDeque<Pair<String, Int>>()
        val visited = HashSet<String>()
        queue.add(rootPath to 0)
        var foldersScanned = 0

        while (queue.isNotEmpty() && found.size < maxTracks) {
            val (folderPath, depth) = queue.removeFirst()
            val normFolder = if (folderPath.startsWith("/")) folderPath else "/$folderPath"
            if (!visited.add(normFolder)) continue
            foldersScanned++
            updateScanProgress(
                CloudScanProgress(profile.id, true, foldersScanned, found.size, normFolder)
            )

            val payload = JSONObject().apply {
                put("path", normFolder)
                put("password", profile.extraApiKey)
                put("page", 1)
                put("per_page", 500)
                put("refresh", false)
            }
            val req = Request.Builder()
                .url("$base/api/fs/list")
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .header("User-Agent", USER_AGENT)
                .apply {
                    if (profile.secretOrToken.isNotBlank()) header("Authorization", profile.secretOrToken)
                }
                .build()

            val items = runCatching {
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use emptyList<JSONObject>()
                    val json = JSONObject(resp.body?.string().orEmpty())
                    if (json.optInt("code", -1) != 200) return@use emptyList<JSONObject>()
                    val content = json.optJSONObject("data")?.optJSONArray("content") ?: return@use emptyList<JSONObject>()
                    List(content.length()) { idx -> content.optJSONObject(idx) }.filterNotNull()
                }
            }.getOrDefault(emptyList())

            val albumGuess = normFolder.trimEnd('/').substringAfterLast('/').ifBlank { profile.displayName }
            val segments = normFolder.trim('/').split('/').filter { it.isNotBlank() }
            val artistFolderGuess = if (segments.size >= 2) segments[segments.lastIndex - 1] else ""

            val coverItem = items.firstOrNull { item ->
                !item.optBoolean("is_dir", false) &&
                    item.optString("name").lowercase(Locale.ROOT) in COVER_FILENAMES
            }
            val coverPath = coverItem?.let { item ->
                val full = joinUnixPath(normFolder, item.optString("name"))
                val sign = item.optString("sign")
                buildAListDirectDownloadUrl(base, full, sign)
            }

            val lrcMap = items
                .filter { !it.optBoolean("is_dir", false) && it.optString("name").endsWith(".lrc", true) }
                .associate { item ->
                    val name = item.optString("name")
                    val full = joinUnixPath(normFolder, name)
                    name.substringBeforeLast('.').lowercase(Locale.ROOT) to
                        buildAListDirectDownloadUrl(base, full, item.optString("sign"))
                }

            for (item in items) {
                val name = item.optString("name").trim()
                if (name.isBlank()) continue
                val isDir = item.optBoolean("is_dir", false)
                val fullPath = joinUnixPath(normFolder, name)
                if (isDir) {
                    if (depth < 5) queue.add(fullPath to (depth + 1))
                } else {
                    val ext = extractExtension(name)
                    if (ext in AUDIO_EXTENSIONS) {
                        val sign = item.optString("sign")
                        val rawUrl = buildAListDirectDownloadUrl(base, fullPath, sign)
                        val meta = parseArtistTitleFromFilename(name, fallbackArtist = artistFolderGuess)
                        val stem = name.substringBeforeLast('.').lowercase(Locale.ROOT)
                        found.add(
                            CloudAudioTrack(
                                id = "${profile.id}_alist_${md5Hex(fullPath).take(12)}",
                                sourceId = profile.id,
                                sourceType = profile.type,
                                title = meta.title,
                                artist = meta.artist,
                                album = albumGuess,
                                streamUrl = rawUrl,
                                coverUrl = item.optString("thumb").takeIf { it.startsWith("http", true) } ?: coverPath,
                                durationMs = 0L,
                                sizeBytes = item.optLong("size", 0L),
                                formatExt = ext.uppercase(Locale.ROOT),
                                trackNumber = meta.trackNumber,
                                folderPath = normFolder,
                                sidecarLrcUrl = lrcMap[stem]
                            )
                        )
                        if (found.size >= maxTracks) break
                    }
                }
            }
        }
        return found
    }

    private fun buildAListDirectDownloadUrl(base: String, unixPath: String, sign: String): String {
        val encoded = encodePathPreservingSlashes(unixPath)
        val signParam = if (sign.isNotBlank()) "?sign=${encodeQueryValue(sign)}" else ""
        return "$base/d$encoded$signParam"
    }

    private fun resolveAListPlayableUrl(profile: CloudSourceProfile, track: CloudAudioTrack): String {
        if (track.streamUrl.startsWith("http", true) && !track.streamUrl.contains("/api/fs/get")) {
            return track.streamUrl
        }
        val base = profile.baseUrl.trim().trimEnd('/').removeSuffix("/dav")
        val fullPath = joinUnixPath(track.folderPath, track.title)
        val payload = JSONObject().apply {
            put("path", fullPath)
            put("password", profile.extraApiKey)
        }
        val req = Request.Builder()
            .url("$base/api/fs/get")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .header("User-Agent", USER_AGENT)
            .apply {
                if (profile.secretOrToken.isNotBlank()) header("Authorization", profile.secretOrToken)
            }
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return track.streamUrl
            val json = JSONObject(resp.body?.string().orEmpty())
            val rawUrl = json.optJSONObject("data")?.optString("raw_url").orEmpty()
            return rawUrl.ifBlank { track.streamUrl }
        }
    }

    // =========================================================================
    // 4. GOOGLE DRIVE API V3 ADAPTER (OAuth Bearer / API Key / Public Folder)
    // =========================================================================

    private fun extractGoogleDriveFolderId(rawInput: String): String {
        val clean = rawInput.trim()
        if (clean.isBlank() || clean == "/" || clean.equals("root", ignoreCase = true)) {
            return "root"
        }
        val folderRegex = Regex("""drive\.google\.com/(?:drive/(?:u/\d+/)?folders|folderview\?id=|embeddedfolderview\?id=)([A-Za-z0-9_-]{10,})""")
        folderRegex.find(clean)?.groupValues?.getOrNull(1)?.let { return it }

        val openIdRegex = Regex("""[?&]id=([A-Za-z0-9_-]{10,})""")
        openIdRegex.find(clean)?.groupValues?.getOrNull(1)?.let { return it }

        val fileIdRegex = Regex("""drive\.google\.com/file/d/([A-Za-z0-9_-]{10,})""")
        fileIdRegex.find(clean)?.groupValues?.getOrNull(1)?.let { return it }

        return clean.trim('/')
    }

    private data class GoogleDriveAuthMode(
        val bearerToken: String,
        val apiKey: String,
        val modeLabel: String
    )

    private fun resolveGoogleDriveAuth(profile: CloudSourceProfile): GoogleDriveAuthMode {
        val secret = profile.secretOrToken.trim()
        val extraKey = profile.extraApiKey.trim()
        return when {
            secret.startsWith("AIza") -> GoogleDriveAuthMode("", secret, "Google API Key")
            secret.isNotBlank() -> GoogleDriveAuthMode(secret.removePrefix("Bearer ").trim(), extraKey, "OAuth2 Bearer")
            extraKey.isNotBlank() -> GoogleDriveAuthMode("", extraKey, "Google API Key")
            else -> GoogleDriveAuthMode("", "", "Public Folder View")
        }
    }

    private fun testGoogleDrive(profile: CloudSourceProfile): InternalProbeOutcome {
        val folderId = extractGoogleDriveFolderId(
            profile.rootPathOrFolderId.ifBlank { profile.baseUrl }
        )
        val auth = resolveGoogleDriveAuth(profile)

        if (auth.bearerToken.isBlank() && auth.apiKey.isBlank()) {
            if (folderId == "root") {
                return InternalProbeOutcome(
                    result = CloudConnectionTestResult(
                        ok = false,
                        latencyMs = 0L,
                        serverBanner = "Google Drive v3",
                        trackPreviewCount = 0,
                        detailMessage = "Provide an OAuth2 Bearer Token, or paste a public Folder URL + Google API Key."
                    ),
                    supportsByteRangeSeek = false,
                    httpStatusCode = 401,
                    authModeSummary = "No Credentials"
                )
            }
            val publicEntries = fetchGoogleDrivePublicEmbeddedFolder(folderId)
            return if (publicEntries.isNotEmpty()) {
                InternalProbeOutcome(
                    result = CloudConnectionTestResult(
                        ok = true,
                        latencyMs = 0L,
                        serverBanner = "Google Drive Public Folder",
                        trackPreviewCount = publicEntries.size,
                        detailMessage = "Public folder reachable • ${publicEntries.size} items found (add API Key or OAuth Bearer for recursive subfolders & lossless FLAC streaming)"
                    ),
                    supportsByteRangeSeek = true,
                    httpStatusCode = 200,
                    authModeSummary = "Public Embedded View"
                )
            } else {
                InternalProbeOutcome(
                    result = CloudConnectionTestResult(
                        ok = false,
                        latencyMs = 0L,
                        serverBanner = "Google Drive v3",
                        trackPreviewCount = 0,
                        detailMessage = "Folder $folderId is private or empty. Add an OAuth2 Bearer token (ya29...) or Google Drive API key."
                    ),
                    supportsByteRangeSeek = false,
                    httpStatusCode = 403,
                    authModeSummary = "Auth Required"
                )
            }
        }

        val query = if (folderId == "root") {
            "trashed=false"
        } else {
            "'$folderId' in parents and trashed=false"
        }
        val url = buildString {
            append("https://www.googleapis.com/drive/v3/files")
            append("?q=").append(encodeQueryValue(query))
            append("&pageSize=50")
            append("&fields=").append(encodeQueryValue("files(id,name,mimeType,size)"))
            append("&supportsAllDrives=true&includeItemsFromAllDrives=true")
            if (auth.apiKey.isNotBlank() && auth.bearerToken.isBlank()) {
                append("&key=").append(encodeQueryValue(auth.apiKey))
            }
        }

        val req = Request.Builder()
            .url(url)
            .get()
            .header("User-Agent", USER_AGENT)
            .apply {
                if (auth.bearerToken.isNotBlank()) {
                    header("Authorization", "Bearer ${auth.bearerToken}")
                }
            }
            .build()

        probeClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val errMsg = runCatching {
                    JSONObject(body).optJSONObject("error")?.optString("message")
                }.getOrNull().orEmpty().ifBlank { "HTTP ${resp.code}" }
                return InternalProbeOutcome(
                    result = CloudConnectionTestResult(
                        ok = false,
                        latencyMs = 0L,
                        serverBanner = "Google Drive API v3",
                        trackPreviewCount = 0,
                        detailMessage = "Drive API error (${resp.code}): $errMsg"
                    ),
                    supportsByteRangeSeek = false,
                    httpStatusCode = resp.code,
                    authModeSummary = auth.modeLabel
                )
            }
            val files = runCatching { JSONObject(body).optJSONArray("files") }.getOrNull()
            val count = files?.length() ?: 0
            return InternalProbeOutcome(
                result = CloudConnectionTestResult(
                    ok = true,
                    latencyMs = 0L,
                    serverBanner = "Google Drive API v3",
                    trackPreviewCount = count,
                    detailMessage = "Drive connected via ${auth.modeLabel} • $count items in folder $folderId"
                ),
                supportsByteRangeSeek = true,
                httpStatusCode = resp.code,
                authModeSummary = auth.modeLabel
            )
        }
    }

    private fun scanGoogleDrive(profile: CloudSourceProfile, maxTracks: Int): List<CloudAudioTrack> {
        val rootFolderId = extractGoogleDriveFolderId(
            profile.rootPathOrFolderId.ifBlank { profile.baseUrl }
        )
        val auth = resolveGoogleDriveAuth(profile)

        if (auth.bearerToken.isBlank() && auth.apiKey.isBlank()) {
            if (rootFolderId == "root") {
                throw IllegalStateException("Google Drive requires an OAuth2 Bearer Token or public Folder ID + API Key")
            }
            val publicFiles = fetchGoogleDrivePublicEmbeddedFolder(rootFolderId)
            return publicFiles.mapNotNull { entry ->
                val ext = extractExtension(entry.name)
                if (ext !in AUDIO_EXTENSIONS) return@mapNotNull null
                val meta = parseArtistTitleFromFilename(entry.name)
                CloudAudioTrack(
                    id = "${profile.id}_gdpub_${entry.id}",
                    sourceId = profile.id,
                    sourceType = CloudSourceType.GOOGLE_DRIVE,
                    title = meta.title,
                    artist = meta.artist,
                    album = profile.displayName,
                    streamUrl = "https://drive.google.com/uc?export=download&id=${entry.id}",
                    coverUrl = null,
                    durationMs = 0L,
                    sizeBytes = 0L,
                    formatExt = ext.uppercase(Locale.ROOT),
                    trackNumber = meta.trackNumber,
                    folderPath = "/$rootFolderId"
                )
            }.take(maxTracks)
        }

        val found = ArrayList<CloudAudioTrack>()
        data class DriveFolderNode(val folderId: String, val pathLabel: String, val depth: Int)
        val queue = ArrayDeque<DriveFolderNode>()
        val visited = HashSet<String>()
        queue.add(DriveFolderNode(rootFolderId, profile.displayName, 0))
        var foldersScanned = 0

        while (queue.isNotEmpty() && found.size < maxTracks) {
            val node = queue.removeFirst()
            if (!visited.add(node.folderId)) continue
            foldersScanned++
            updateScanProgress(
                CloudScanProgress(profile.id, true, foldersScanned, found.size, node.pathLabel)
            )

            val allChildren = fetchGoogleDriveFolderChildren(node.folderId, auth)
            val segments = node.pathLabel.split('/').filter { it.isNotBlank() }
            val albumName = segments.lastOrNull() ?: profile.displayName
            val artistHint = if (segments.size >= 2) segments[segments.lastIndex - 1] else ""

            val coverFile = allChildren.firstOrNull { child ->
                child.optString("mimeType") != "application/vnd.google-apps.folder" &&
                    child.optString("name").lowercase(Locale.ROOT) in COVER_FILENAMES
            }
            val coverUrl = coverFile?.optString("id")?.takeIf { it.isNotBlank() }?.let { cid ->
                buildGoogleDriveMediaUrl(cid, auth)
            }

            val lrcMap = allChildren
                .filter { it.optString("name").endsWith(".lrc", ignoreCase = true) }
                .associate { f ->
                    val name = f.optString("name")
                    name.substringBeforeLast('.').lowercase(Locale.ROOT) to
                        buildGoogleDriveMediaUrl(f.optString("id"), auth)
                }

            for (fileObj in allChildren) {
                val id = fileObj.optString("id").trim()
                val name = fileObj.optString("name").trim()
                val mime = fileObj.optString("mimeType").trim()
                if (id.isBlank() || name.isBlank()) continue

                if (mime == "application/vnd.google-apps.folder") {
                    if (node.depth < 6) {
                        queue.add(DriveFolderNode(id, "${node.pathLabel}/$name", node.depth + 1))
                    }
                    continue
                }

                val ext = extractExtension(name)
                val isAudioMime = AUDIO_MIME_PREFIXES.any { mime.startsWith(it, ignoreCase = true) }
                if (ext in AUDIO_EXTENSIONS || isAudioMime) {
                    val meta = parseArtistTitleFromFilename(name, fallbackArtist = artistHint)
                    val resolvedExt = ext.ifBlank { mime.substringAfter('/').uppercase(Locale.ROOT) }
                    val stem = name.substringBeforeLast('.').lowercase(Locale.ROOT)
                    found.add(
                        CloudAudioTrack(
                            id = "${profile.id}_gd_$id",
                            sourceId = profile.id,
                            sourceType = CloudSourceType.GOOGLE_DRIVE,
                            title = meta.title,
                            artist = meta.artist,
                            album = albumName,
                            streamUrl = buildGoogleDriveMediaUrl(id, auth),
                            coverUrl = coverUrl,
                            durationMs = 0L,
                            sizeBytes = fileObj.optString("size").toLongOrNull() ?: 0L,
                            formatExt = resolvedExt.uppercase(Locale.ROOT),
                            trackNumber = meta.trackNumber,
                            folderPath = node.pathLabel,
                            sidecarLrcUrl = lrcMap[stem]
                        )
                    )
                    if (found.size >= maxTracks) break
                }
            }
        }
        return found
    }

    private fun fetchGoogleDriveFolderChildren(
        folderId: String,
        auth: GoogleDriveAuthMode
    ): List<JSONObject> {
        val out = ArrayList<JSONObject>()
        var pageToken: String? = null
        var pages = 0
        val query = "'$folderId' in parents and trashed=false"

        while (pages < 10) {
            pages++
            val url = buildString {
                append("https://www.googleapis.com/drive/v3/files")
                append("?q=").append(encodeQueryValue(query))
                append("&pageSize=200")
                append("&fields=").append(encodeQueryValue("nextPageToken,files(id,name,mimeType,size,parents)"))
                append("&supportsAllDrives=true&includeItemsFromAllDrives=true")
                if (!pageToken.isNullOrBlank()) {
                    append("&pageToken=").append(encodeQueryValue(pageToken!!))
                }
                if (auth.apiKey.isNotBlank() && auth.bearerToken.isBlank()) {
                    append("&key=").append(encodeQueryValue(auth.apiKey))
                }
            }

            val req = Request.Builder()
                .url(url)
                .get()
                .header("User-Agent", USER_AGENT)
                .apply {
                    if (auth.bearerToken.isNotBlank()) {
                        header("Authorization", "Bearer ${auth.bearerToken}")
                    }
                }
                .build()

            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    val apiErr = runCatching {
                        JSONObject(body).optJSONObject("error")?.optString("message")
                    }.getOrNull().orEmpty()
                    throw IllegalStateException("Google Drive HTTP ${resp.code}: ${apiErr.ifBlank { "Request rejected" }}")
                }
                val json = JSONObject(resp.body?.string().orEmpty())
                val arr = json.optJSONArray("files")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        arr.optJSONObject(i)?.let { out.add(it) }
                    }
                }
                pageToken = json.optString("nextPageToken").takeIf { it.isNotBlank() }
            }
            if (pageToken.isNullOrBlank()) break
        }
        return out
    }

    private fun buildGoogleDriveMediaUrl(fileId: String, auth: GoogleDriveAuthMode): String {
        return buildString {
            append("https://www.googleapis.com/drive/v3/files/").append(fileId).append("?alt=media")
            if (auth.bearerToken.isNotBlank()) {
                append("&access_token=").append(encodeQueryValue(auth.bearerToken))
            } else if (auth.apiKey.isNotBlank()) {
                append("&key=").append(encodeQueryValue(auth.apiKey))
            }
        }
    }

    private data class PublicDriveEntry(val id: String, val name: String)

    private fun fetchGoogleDrivePublicEmbeddedFolder(folderId: String): List<PublicDriveEntry> {
        val url = "https://drive.google.com/embeddedfolderview?id=$folderId#list"
        val req = Request.Builder()
            .url(url)
            .get()
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/131.0.0.0 Mobile Safari/537.36")
            .build()
        return runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList<PublicDriveEntry>()
                val html = resp.body?.string().orEmpty()
                val regex = Regex(
                    """href="https://drive\.google\.com/file/d/([A-Za-z0-9_-]{10,})[^"]*"[^>]*>.*?class="flip-entry-title"[^>]*>([^<]+)<""",
                    setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
                )
                regex.findAll(html).map { m ->
                    PublicDriveEntry(
                        id = m.groupValues[1].trim(),
                        name = decodeHtmlEntities(m.groupValues[2].trim())
                    )
                }.toList()
            }
        }.getOrDefault(emptyList())
    }

    // =========================================================================
    // 5. JELLYFIN & EMBY MEDIA SERVER ADAPTER
    // =========================================================================

    private fun buildEmbyAuthHeader(token: String = ""): String {
        val base = "MediaBrowser Client=\"BOUNZE\", Device=\"Android\", DeviceId=\"bounze-universal-cloud\", Version=\"1.3.0\""
        return if (token.isNotBlank()) "$base, Token=\"$token\"" else base
    }

    private fun resolveJellyfinOrEmbySession(profile: CloudSourceProfile): EmbySession {
        val base = profile.baseUrl.trim().trimEnd('/')
        val explicitApiKey = profile.extraApiKey.trim().ifBlank {
            if (profile.username.isBlank()) profile.secretOrToken.trim() else ""
        }
        if (explicitApiKey.isNotBlank()) {
            return EmbySession(accessToken = explicitApiKey, userId = "", createdAtMs = System.currentTimeMillis())
        }

        embySessionCache[profile.id]?.let { cached ->
            if (System.currentTimeMillis() - cached.createdAtMs < 6L * 60L * 60L * 1000L) {
                return cached
            }
        }

        if (profile.username.isBlank()) {
            throw IllegalStateException("Enter an API Key or Username + Password for ${profile.type.displayName}")
        }

        val payload = JSONObject().apply {
            put("Username", profile.username.trim())
            put("Pw", profile.secretOrToken)
        }
        val req = Request.Builder()
            .url("$base/Users/AuthenticateByName")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .header("User-Agent", USER_AGENT)
            .header("X-Emby-Authorization", buildEmbyAuthHeader())
            .header("Authorization", buildEmbyAuthHeader())
            .build()

        httpClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("${profile.type.displayName} login failed (HTTP ${resp.code})")
            }
            val json = JSONObject(body)
            val accessToken = json.optString("AccessToken").trim()
            val userId = json.optJSONObject("User")?.optString("Id").orEmpty().trim()
            if (accessToken.isBlank()) {
                throw IllegalStateException("${profile.type.displayName} did not return an AccessToken")
            }
            val session = EmbySession(accessToken, userId, System.currentTimeMillis())
            embySessionCache[profile.id] = session
            return session
        }
    }

    private fun testJellyfinOrEmby(profile: CloudSourceProfile): InternalProbeOutcome {
        val base = profile.baseUrl.trim().trimEnd('/')
        var serverBanner = profile.type.displayName

        runCatching {
            val infoReq = Request.Builder()
                .url("$base/System/Info/Public")
                .get()
                .header("User-Agent", USER_AGENT)
                .build()
            probeClient.newCall(infoReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    val info = JSONObject(resp.body?.string().orEmpty())
                    val name = info.optString("ServerName").ifBlank { info.optString("ProductName", profile.type.displayName) }
                    val ver = info.optString("Version")
                    serverBanner = if (ver.isNotBlank()) "$name v$ver" else name
                }
            }
        }

        val session = resolveJellyfinOrEmbySession(profile)
        val itemsPath = if (session.userId.isNotBlank()) {
            "$base/Users/${session.userId}/Items"
        } else {
            "$base/Items"
        }
        val probeUrl = "$itemsPath?IncludeItemTypes=Audio&Recursive=true&Limit=1&api_key=${encodeQueryValue(session.accessToken)}"
        val req = Request.Builder()
            .url(probeUrl)
            .get()
            .header("User-Agent", USER_AGENT)
            .header("X-Emby-Token", session.accessToken)
            .header("X-Emby-Authorization", buildEmbyAuthHeader(session.accessToken))
            .build()

        probeClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                return InternalProbeOutcome(
                    result = CloudConnectionTestResult(
                        ok = false,
                        latencyMs = 0L,
                        serverBanner = serverBanner,
                        trackPreviewCount = 0,
                        detailMessage = "HTTP ${resp.code} querying audio items"
                    ),
                    supportsByteRangeSeek = false,
                    httpStatusCode = resp.code,
                    authModeSummary = "Token Rejected"
                )
            }
            val json = JSONObject(body)
            val totalRecordCount = json.optInt("TotalRecordCount", json.optJSONArray("Items")?.length() ?: 0)
            val authMode = if (profile.username.isNotBlank() && profile.extraApiKey.isBlank()) {
                "AuthenticateByName"
            } else {
                "X-Emby-Token API Key"
            }
            return InternalProbeOutcome(
                result = CloudConnectionTestResult(
                    ok = true,
                    latencyMs = 0L,
                    serverBanner = serverBanner,
                    trackPreviewCount = totalRecordCount,
                    detailMessage = "$serverBanner ready • $totalRecordCount audio tracks indexed"
                ),
                supportsByteRangeSeek = true,
                httpStatusCode = resp.code,
                authModeSummary = authMode
            )
        }
    }

    private fun scanJellyfinOrEmby(profile: CloudSourceProfile, maxTracks: Int): List<CloudAudioTrack> {
        val base = profile.baseUrl.trim().trimEnd('/')
        val session = resolveJellyfinOrEmbySession(profile)
        val itemsEndpoint = if (session.userId.isNotBlank()) {
            "$base/Users/${session.userId}/Items"
        } else {
            "$base/Items"
        }

        val found = ArrayList<CloudAudioTrack>()
        var startIndex = 0
        val pageSize = 500
        var pageNum = 0

        while (found.size < maxTracks) {
            pageNum++
            val remaining = (maxTracks - found.size).coerceAtMost(pageSize)
            updateScanProgress(
                CloudScanProgress(profile.id, true, pageNum, found.size, "Batch #$pageNum")
            )
            val url = buildString {
                append(itemsEndpoint)
                append("?IncludeItemTypes=Audio")
                append("&Recursive=true")
                append("&Fields=Path,MediaSources,RunTimeTicks,AlbumArtist,Album,ParentId")
                append("&SortBy=Album,IndexNumber,SortName")
                append("&SortOrder=Ascending")
                append("&StartIndex=").append(startIndex)
                append("&Limit=").append(remaining)
                append("&api_key=").append(encodeQueryValue(session.accessToken))
            }
            val req = Request.Builder()
                .url(url)
                .get()
                .header("User-Agent", USER_AGENT)
                .header("X-Emby-Token", session.accessToken)
                .header("X-Emby-Authorization", buildEmbyAuthHeader(session.accessToken))
                .build()

            val batchCount = httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("${profile.type.displayName} scan failed (HTTP ${resp.code})")
                }
                val json = JSONObject(resp.body?.string().orEmpty())
                val items = json.optJSONArray("Items") ?: return@use 0
                for (i in 0 until items.length()) {
                    val item = items.optJSONObject(i) ?: continue
                    val id = item.optString("Id").trim()
                    if (id.isBlank()) continue
                    val title = item.optString("Name").ifBlank { "Untitled" }
                    val artistsArr = item.optJSONArray("Artists")
                    val firstArtist = if (artistsArr != null && artistsArr.length() > 0) {
                        artistsArr.optString(0)
                    } else {
                        ""
                    }
                    val artist = firstArtist.ifBlank { item.optString("AlbumArtist") }
                    val album = item.optString("Album").ifBlank { profile.displayName }
                    val albumId = item.optString("AlbumId").ifBlank { item.optString("ParentId").ifBlank { id } }
                    val runTimeTicks = item.optLong("RunTimeTicks", 0L)
                    val durationMs = if (runTimeTicks > 0L) runTimeTicks / 10_000L else 0L
                    val trackNum = item.optInt("IndexNumber", 0)
                    val path = item.optString("Path")

                    val mediaSources = item.optJSONArray("MediaSources")
                    val firstMs = if (mediaSources != null && mediaSources.length() > 0) {
                        mediaSources.optJSONObject(0)
                    } else {
                        null
                    }
                    val sizeBytes = firstMs?.optLong("Size", 0L) ?: 0L
                    val container = firstMs?.optString("Container").orEmpty()
                        .ifBlank { extractExtension(path) }
                        .ifBlank { "FLAC" }
                        .uppercase(Locale.ROOT)

                    val encToken = encodeQueryValue(session.accessToken)
                    val streamUrl = if (profile.type == CloudSourceType.JELLYFIN) {
                        "$base/Audio/$id/universal?api_key=$encToken&UserId=${encodeQueryValue(session.userId)}" +
                            "&DeviceId=bounze-android&MaxStreamingBitrate=140000000" +
                            "&Container=flac,alac,wav,mp3,aac,m4a,ogg,opus,aiff&AudioCodec=flac&TranscodingContainer=mp3"
                    } else {
                        "$base/Audio/$id/universal?api_key=$encToken&Container=flac,alac,wav,mp3,aac,m4a,ogg,opus" +
                            "&AudioCodec=flac&TranscodingContainer=mp3"
                    }

                    val hasImage = item.optJSONObject("ImageTags")?.has("Primary") == true ||
                        item.optString("AlbumPrimaryImageTag").isNotBlank()
                    val coverUrl = if (hasImage) {
                        "$base/Items/$albumId/Images/Primary?maxWidth=600&api_key=$encToken"
                    } else {
                        "$base/Items/$id/Images/Primary?maxWidth=600&api_key=$encToken"
                    }

                    found.add(
                        CloudAudioTrack(
                            id = "${profile.id}_jf_$id",
                            sourceId = profile.id,
                            sourceType = profile.type,
                            title = title,
                            artist = artist,
                            album = album,
                            streamUrl = streamUrl,
                            coverUrl = coverUrl,
                            durationMs = durationMs,
                            sizeBytes = sizeBytes,
                            formatExt = container,
                            trackNumber = trackNum,
                            folderPath = path.substringBeforeLast('/', "")
                        )
                    )
                    if (found.size >= maxTracks) break
                }
                items.length()
            }

            if (batchCount < remaining || batchCount == 0) break
            startIndex += batchCount
        }
        return found
    }

    // =========================================================================
    // 6. NAVIDROME / OPENSUBSONIC ADAPTER (MD5 Salted Token 1.16.1)
    // =========================================================================

    private fun buildSubsonicAuthQuery(profile: CloudSourceProfile): String {
        val salt = generateRandomSalt(12)
        val token = md5Hex(profile.secretOrToken + salt)
        return buildString {
            append("u=").append(encodeQueryValue(profile.username.trim()))
            append("&t=").append(token)
            append("&s=").append(salt)
            append("&v=").append(SUBSONIC_API_VERSION)
            append("&c=").append(SUBSONIC_CLIENT_NAME)
            append("&f=json")
        }
    }

    private fun testNavidromeSubsonic(profile: CloudSourceProfile): InternalProbeOutcome {
        val base = profile.baseUrl.trim().trimEnd('/')
        if (profile.username.isBlank() || profile.secretOrToken.isBlank()) {
            return InternalProbeOutcome(
                result = CloudConnectionTestResult(
                    ok = false,
                    latencyMs = 0L,
                    serverBanner = "Subsonic 1.16.1",
                    trackPreviewCount = 0,
                    detailMessage = "Username and password required for Subsonic MD5 salted auth"
                ),
                supportsByteRangeSeek = false,
                httpStatusCode = 401,
                authModeSummary = "Missing Credentials"
            )
        }
        val authQuery = buildSubsonicAuthQuery(profile)
        val pingUrl = "$base/rest/ping.view?$authQuery"
        val req = Request.Builder()
            .url(pingUrl)
            .get()
            .header("User-Agent", USER_AGENT)
            .build()

        probeClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                return InternalProbeOutcome(
                    result = CloudConnectionTestResult(
                        ok = false,
                        latencyMs = 0L,
                        serverBanner = "Subsonic",
                        trackPreviewCount = 0,
                        detailMessage = "HTTP ${resp.code} calling /rest/ping.view"
                    ),
                    supportsByteRangeSeek = false,
                    httpStatusCode = resp.code,
                    authModeSummary = "MD5 Salted"
                )
            }
            val subResp = runCatching { JSONObject(body).optJSONObject("subsonic-response") }.getOrNull()
            val status = subResp?.optString("status").orEmpty()
            if (!status.equals("ok", ignoreCase = true)) {
                val errMsg = subResp?.optJSONObject("error")?.optString("message")
                    ?: "Subsonic authentication failed"
                return InternalProbeOutcome(
                    result = CloudConnectionTestResult(
                        ok = false,
                        latencyMs = 0L,
                        serverBanner = subResp?.optString("type").orEmpty().ifBlank { "Subsonic" },
                        trackPreviewCount = 0,
                        detailMessage = errMsg
                    ),
                    supportsByteRangeSeek = false,
                    httpStatusCode = resp.code,
                    authModeSummary = "MD5 Auth Failed"
                )
            }

            val serverType = subResp?.optString("type").orEmpty().ifBlank { "OpenSubsonic" }
            val serverVer = subResp?.optString("serverVersion").orEmpty().ifBlank { subResp?.optString("version").orEmpty() }
            val banner = "$serverType $serverVer".trim()

            // Quick song count preview via search3
            val previewCount = runCatching {
                val previewUrl = "$base/rest/search3.view?query=&artistCount=0&albumCount=0&songCount=25&$authQuery"
                probeClient.newCall(Request.Builder().url(previewUrl).get().header("User-Agent", USER_AGENT).build())
                    .execute().use { r ->
                        if (!r.isSuccessful) return@use 0
                        val s3 = JSONObject(r.body?.string().orEmpty())
                            .optJSONObject("subsonic-response")
                            ?.optJSONObject("searchResult3")
                        s3?.optJSONArray("song")?.length() ?: 0
                    }
            }.getOrDefault(0)

            return InternalProbeOutcome(
                result = CloudConnectionTestResult(
                    ok = true,
                    latencyMs = 0L,
                    serverBanner = banner,
                    trackPreviewCount = previewCount,
                    detailMessage = "$banner authenticated (MD5 salt) • $previewCount+ songs reachable"
                ),
                supportsByteRangeSeek = true,
                httpStatusCode = resp.code,
                authModeSummary = "Subsonic MD5+Salt"
            )
        }
    }

    private fun scanNavidromeSubsonic(profile: CloudSourceProfile, maxTracks: Int): List<CloudAudioTrack> {
        val base = profile.baseUrl.trim().trimEnd('/')
        val found = ArrayList<CloudAudioTrack>()
        val authQuery = buildSubsonicAuthQuery(profile)

        // Primary path: search3.view pagination (works cleanly on Navidrome, Gonic, Funkwhale, OpenSubsonic)
        var offset = 0
        val batchSize = 500
        var batchIdx = 0
        while (found.size < maxTracks) {
            batchIdx++
            val count = (maxTracks - found.size).coerceAtMost(batchSize)
            updateScanProgress(
                CloudScanProgress(profile.id, true, batchIdx, found.size, "search3 offset $offset")
            )
            val url = "$base/rest/search3.view?query=&artistCount=0&albumCount=0&songCount=$count&songOffset=$offset&$authQuery"
            val songs = fetchSubsonicSongArray(url, "searchResult3", "song")
            if (songs.isEmpty()) break
            for (s in songs) {
                parseSubsonicSong(profile, base, authQuery, s)?.let { found.add(it) }
                if (found.size >= maxTracks) break
            }
            if (songs.size < count) break
            offset += songs.size
        }

        // Secondary fallback: album list -> album tracks (for classic Subsonic servers where empty search3 returns 0)
        if (found.isEmpty()) {
            val albumUrl = "$base/rest/getAlbumList2.view?type=alphabeticalByName&size=250&$authQuery"
            val albums = fetchSubsonicSongArray(albumUrl, "albumList2", "album")
            var albumIdx = 0
            for (alb in albums) {
                if (found.size >= maxTracks) break
                val albId = alb.optString("id").trim()
                if (albId.isBlank()) continue
                albumIdx++
                updateScanProgress(
                    CloudScanProgress(profile.id, true, albumIdx, found.size, alb.optString("name"))
                )
                val detailUrl = "$base/rest/getAlbum.view?id=${encodeQueryValue(albId)}&$authQuery"
                val songs = fetchSubsonicSongArray(detailUrl, "album", "song")
                for (s in songs) {
                    parseSubsonicSong(profile, base, authQuery, s)?.let { found.add(it) }
                    if (found.size >= maxTracks) break
                }
            }
        }

        // Final fallback: getRandomSongs.view
        if (found.isEmpty()) {
            val randUrl = "$base/rest/getRandomSongs.view?size=${maxTracks.coerceAtMost(500)}&$authQuery"
            val songs = fetchSubsonicSongArray(randUrl, "randomSongs", "song")
            for (s in songs) {
                parseSubsonicSong(profile, base, authQuery, s)?.let { found.add(it) }
            }
        }
        return found
    }

    private fun fetchSubsonicSongArray(url: String, containerKey: String, arrayKey: String): List<JSONObject> {
        val req = Request.Builder().url(url).get().header("User-Agent", USER_AGENT).build()
        return httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("Subsonic HTTP ${resp.code}")
            }
            val subResp = JSONObject(resp.body?.string().orEmpty()).optJSONObject("subsonic-response")
            if (subResp == null || !subResp.optString("status").equals("ok", ignoreCase = true)) {
                val err = subResp?.optJSONObject("error")?.optString("message") ?: "Subsonic error"
                throw IllegalStateException(err)
            }
            val arr = subResp.optJSONObject(containerKey)?.optJSONArray(arrayKey) ?: return@use emptyList()
            List(arr.length()) { i -> arr.optJSONObject(i) }.filterNotNull()
        }
    }

    private fun parseSubsonicSong(
        profile: CloudSourceProfile,
        base: String,
        authQuery: String,
        song: JSONObject
    ): CloudAudioTrack? {
        val id = song.optString("id").trim()
        if (id.isBlank()) return null
        val title = song.optString("title").ifBlank { "Untitled" }
        val artist = song.optString("artist")
        val album = song.optString("album").ifBlank { profile.displayName }
        val durationSec = song.optLong("duration", 0L)
        val sizeBytes = song.optLong("size", 0L)
        val suffix = song.optString("suffix").ifBlank {
            extractExtension(song.optString("path"))
        }.ifBlank { "FLAC" }.uppercase(Locale.ROOT)
        val trackNum = song.optInt("track", 0)
        val coverId = song.optString("coverArt").trim()
        val rawAuthOnly = authQuery.replace("&f=json", "")
        val streamUrl = "$base/rest/stream.view?id=${encodeQueryValue(id)}&$rawAuthOnly&format=raw"
        val coverUrl = if (coverId.isNotBlank()) {
            "$base/rest/getCoverArt.view?id=${encodeQueryValue(coverId)}&size=600&$rawAuthOnly"
        } else {
            null
        }
        return CloudAudioTrack(
            id = "${profile.id}_sub_$id",
            sourceId = profile.id,
            sourceType = CloudSourceType.NAVIDROME_SUBSONIC,
            title = title,
            artist = artist,
            album = album,
            streamUrl = streamUrl,
            coverUrl = coverUrl,
            durationMs = durationSec * 1000L,
            sizeBytes = sizeBytes,
            formatExt = suffix,
            trackNumber = trackNum,
            folderPath = song.optString("path").substringBeforeLast('/', "")
        )
    }

    // =========================================================================
    // 7. PLEX MEDIA SERVER ADAPTER
    // =========================================================================

    private fun testPlex(profile: CloudSourceProfile): InternalProbeOutcome {
        val base = profile.baseUrl.trim().trimEnd('/')
        val token = profile.secretOrToken.trim()
        if (token.isBlank()) {
            return InternalProbeOutcome(
                result = CloudConnectionTestResult(
                    ok = false,
                    latencyMs = 0L,
                    serverBanner = "Plex Media Server",
                    trackPreviewCount = 0,
                    detailMessage = "X-Plex-Token is required"
                ),
                supportsByteRangeSeek = false,
                httpStatusCode = 401,
                authModeSummary = "Missing X-Plex-Token"
            )
        }

        val req = Request.Builder()
            .url("$base/library/sections?X-Plex-Token=${encodeQueryValue(token)}")
            .get()
            .header("Accept", "application/json")
            .header("X-Plex-Token", token)
            .header("User-Agent", USER_AGENT)
            .build()

        probeClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                return InternalProbeOutcome(
                    result = CloudConnectionTestResult(
                        ok = false,
                        latencyMs = 0L,
                        serverBanner = "Plex Media Server",
                        trackPreviewCount = 0,
                        detailMessage = "Plex HTTP ${resp.code} — verify server URL and X-Plex-Token"
                    ),
                    supportsByteRangeSeek = false,
                    httpStatusCode = resp.code,
                    authModeSummary = "X-Plex-Token"
                )
            }
            val mc = JSONObject(body).optJSONObject("MediaContainer")
            val title = mc?.optString("title1").orEmpty().ifBlank { "Plex Media Server" }
            val dirs = mc?.optJSONArray("Directory")
            var musicLibraries = 0
            if (dirs != null) {
                for (i in 0 until dirs.length()) {
                    if (dirs.optJSONObject(i)?.optString("type").equals("artist", ignoreCase = true)) {
                        musicLibraries++
                    }
                }
            }
            return InternalProbeOutcome(
                result = CloudConnectionTestResult(
                    ok = true,
                    latencyMs = 0L,
                    serverBanner = title,
                    trackPreviewCount = musicLibraries,
                    detailMessage = "$title connected • $musicLibraries music library section(s) found"
                ),
                supportsByteRangeSeek = true,
                httpStatusCode = resp.code,
                authModeSummary = "X-Plex-Token"
            )
        }
    }

    private fun scanPlex(profile: CloudSourceProfile, maxTracks: Int): List<CloudAudioTrack> {
        val base = profile.baseUrl.trim().trimEnd('/')
        val token = profile.secretOrToken.trim()
        val encToken = encodeQueryValue(token)

        val sectionsReq = Request.Builder()
            .url("$base/library/sections?X-Plex-Token=$encToken")
            .get()
            .header("Accept", "application/json")
            .header("X-Plex-Token", token)
            .header("User-Agent", USER_AGENT)
            .build()

        val musicSectionKeys = httpClient.newCall(sectionsReq).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("Plex sections HTTP ${resp.code}")
            val dirs = JSONObject(resp.body?.string().orEmpty())
                .optJSONObject("MediaContainer")
                ?.optJSONArray("Directory")
                ?: return@use emptyList<Pair<String, String>>()
            buildList {
                for (i in 0 until dirs.length()) {
                    val d = dirs.optJSONObject(i) ?: continue
                    if (d.optString("type").equals("artist", ignoreCase = true)) {
                        add(d.optString("key") to d.optString("title"))
                    }
                }
            }
        }

        val found = ArrayList<CloudAudioTrack>()
        var pageCount = 0

        for ((sectionKey, sectionTitle) in musicSectionKeys) {
            if (found.size >= maxTracks) break
            var start = 0
            val pageSize = 500
            while (found.size < maxTracks) {
                pageCount++
                updateScanProgress(
                    CloudScanProgress(profile.id, true, pageCount, found.size, "$sectionTitle ($start)")
                )
                val url = "$base/library/sections/$sectionKey/all?type=10&X-Plex-Container-Start=$start&X-Plex-Container-Size=$pageSize&X-Plex-Token=$encToken"
                val req = Request.Builder()
                    .url(url)
                    .get()
                    .header("Accept", "application/json")
                    .header("X-Plex-Token", token)
                    .header("User-Agent", USER_AGENT)
                    .build()

                val batchSizeReceived = httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) throw IllegalStateException("Plex library HTTP ${resp.code}")
                    val metaArr = JSONObject(resp.body?.string().orEmpty())
                        .optJSONObject("MediaContainer")
                        ?.optJSONArray("Metadata")
                        ?: return@use 0

                    for (i in 0 until metaArr.length()) {
                        val m = metaArr.optJSONObject(i) ?: continue
                        val ratingKey = m.optString("ratingKey").trim()
                        val mediaArr = m.optJSONArray("Media")
                        val firstMedia = mediaArr?.optJSONObject(0)
                        val firstPart = firstMedia?.optJSONArray("Part")?.optJSONObject(0)
                        val partKey = firstPart?.optString("key").orEmpty().trim()
                        if (ratingKey.isBlank() || partKey.isBlank()) continue

                        val title = m.optString("title").ifBlank { "Untitled" }
                        val artist = m.optString("originalTitle").ifBlank { m.optString("grandparentTitle") }
                        val album = m.optString("parentTitle").ifBlank { sectionTitle }
                        val thumb = m.optString("thumb").ifBlank { m.optString("parentThumb") }
                        val coverUrl = if (thumb.isNotBlank()) "$base$thumb?X-Plex-Token=$encToken" else null
                        val durationMs = m.optLong("duration", firstMedia?.optLong("duration", 0L) ?: 0L)
                        val sizeBytes = firstPart?.optLong("size", 0L) ?: 0L
                        val codec = firstMedia?.optString("audioCodec").orEmpty()
                            .ifBlank { firstMedia?.optString("container").orEmpty() }
                            .ifBlank { extractExtension(firstPart?.optString("file").orEmpty()) }
                            .ifBlank { "FLAC" }
                            .uppercase(Locale.ROOT)

                        found.add(
                            CloudAudioTrack(
                                id = "${profile.id}_plex_$ratingKey",
                                sourceId = profile.id,
                                sourceType = CloudSourceType.PLEX,
                                title = title,
                                artist = artist,
                                album = album,
                                streamUrl = "$base$partKey?X-Plex-Token=$encToken",
                                coverUrl = coverUrl,
                                durationMs = durationMs,
                                sizeBytes = sizeBytes,
                                formatExt = codec,
                                trackNumber = m.optInt("index", 0),
                                folderPath = sectionTitle
                            )
                        )
                        if (found.size >= maxTracks) break
                    }
                    metaArr.length()
                }

                if (batchSizeReceived < pageSize || batchSizeReceived == 0) break
                start += batchSizeReceived
            }
        }
        return found
    }

    // =========================================================================
    // 8. AUDIOBOOKSHELF ADAPTER
    // =========================================================================

    private fun testAudiobookshelf(profile: CloudSourceProfile): InternalProbeOutcome {
        val base = profile.baseUrl.trim().trimEnd('/')
        val token = profile.secretOrToken.trim()
        if (token.isBlank()) {
            return InternalProbeOutcome(
                result = CloudConnectionTestResult(
                    ok = false,
                    latencyMs = 0L,
                    serverBanner = "Audiobookshelf",
                    trackPreviewCount = 0,
                    detailMessage = "Bearer API Token is required"
                ),
                supportsByteRangeSeek = false,
                httpStatusCode = 401,
                authModeSummary = "Missing Token"
            )
        }

        val req = Request.Builder()
            .url("$base/api/libraries")
            .get()
            .header("Authorization", "Bearer $token")
            .header("User-Agent", USER_AGENT)
            .build()

        probeClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                return InternalProbeOutcome(
                    result = CloudConnectionTestResult(
                        ok = false,
                        latencyMs = 0L,
                        serverBanner = "Audiobookshelf",
                        trackPreviewCount = 0,
                        detailMessage = "Audiobookshelf HTTP ${resp.code} — verify Bearer token"
                    ),
                    supportsByteRangeSeek = false,
                    httpStatusCode = resp.code,
                    authModeSummary = "Bearer Rejected"
                )
            }
            val libs = JSONObject(body).optJSONArray("libraries")
            val count = libs?.length() ?: 0
            return InternalProbeOutcome(
                result = CloudConnectionTestResult(
                    ok = true,
                    latencyMs = 0L,
                    serverBanner = "Audiobookshelf REST API",
                    trackPreviewCount = count,
                    detailMessage = "Connected • $count library section(s) accessible"
                ),
                supportsByteRangeSeek = true,
                httpStatusCode = resp.code,
                authModeSummary = "Bearer Token"
            )
        }
    }

    private fun scanAudiobookshelf(profile: CloudSourceProfile, maxTracks: Int): List<CloudAudioTrack> {
        val base = profile.baseUrl.trim().trimEnd('/')
        val token = profile.secretOrToken.trim()
        val encToken = encodeQueryValue(token)

        val libsReq = Request.Builder()
            .url("$base/api/libraries")
            .get()
            .header("Authorization", "Bearer $token")
            .header("User-Agent", USER_AGENT)
            .build()

        val libraries = httpClient.newCall(libsReq).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("Audiobookshelf libraries HTTP ${resp.code}")
            val arr = JSONObject(resp.body?.string().orEmpty()).optJSONArray("libraries") ?: return@use emptyList<Pair<String, String>>()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(o.optString("id") to o.optString("name"))
                }
            }
        }

        val found = ArrayList<CloudAudioTrack>()
        var libCounter = 0

        for ((libId, libName) in libraries) {
            if (found.size >= maxTracks) break
            libCounter++
            var page = 0
            val limit = 100

            while (found.size < maxTracks) {
                updateScanProgress(
                    CloudScanProgress(profile.id, true, libCounter, found.size, "$libName p.${page + 1}")
                )
                val itemsReq = Request.Builder()
                    .url("$base/api/libraries/$libId/items?limit=$limit&page=$page&expanded=1")
                    .get()
                    .header("Authorization", "Bearer $token")
                    .header("User-Agent", USER_AGENT)
                    .build()

                val items = httpClient.newCall(itemsReq).execute().use { resp ->
                    if (!resp.isSuccessful) return@use emptyList<JSONObject>()
                    val results = JSONObject(resp.body?.string().orEmpty()).optJSONArray("results") ?: return@use emptyList()
                    List(results.length()) { i -> results.optJSONObject(i) }.filterNotNull()
                }
                if (items.isEmpty()) break

                for (item in items) {
                    if (found.size >= maxTracks) break
                    val itemId = item.optString("id").trim()
                    if (itemId.isBlank()) continue
                    val media = item.optJSONObject("media")
                    val meta = media?.optJSONObject("metadata")
                    val albumTitle = meta?.optString("title").orEmpty().ifBlank { libName }
                    val authorName = meta?.optString("authorName").orEmpty()
                        .ifBlank { meta?.optString("author").orEmpty() }
                    val coverUrl = "$base/api/items/$itemId/cover?token=$encToken"

                    val audioFiles = media?.optJSONArray("audioFiles")
                    if (audioFiles != null && audioFiles.length() > 0) {
                        for (j in 0 until audioFiles.length()) {
                            val af = audioFiles.optJSONObject(j) ?: continue
                            val ino = af.optString("ino").trim()
                            val fileMeta = af.optJSONObject("metadata")
                            val fileName = fileMeta?.optString("filename").orEmpty()
                            val ext = extractExtension(fileName).ifBlank { af.optString("codec", "M4B") }.uppercase(Locale.ROOT)
                            val metaTags = af.optJSONObject("metaTags")
                            val trackTitle = metaTags?.optString("tagTitle").orEmpty()
                                .ifBlank { fileName.substringBeforeLast('.') }
                                .ifBlank { "$albumTitle - Part ${j + 1}" }
                            val streamUrl = if (ino.isNotBlank()) {
                                "$base/api/items/$itemId/file/$ino/download?token=$encToken"
                            } else {
                                "$base/s/item/$itemId?token=$encToken"
                            }
                            found.add(
                                CloudAudioTrack(
                                    id = "${profile.id}_abs_${itemId}_${ino.ifBlank { j.toString() }}",
                                    sourceId = profile.id,
                                    sourceType = CloudSourceType.AUDIOBOOKSHELF,
                                    title = trackTitle,
                                    artist = authorName,
                                    album = albumTitle,
                                    streamUrl = streamUrl,
                                    coverUrl = coverUrl,
                                    durationMs = (af.optDouble("duration", 0.0) * 1000.0).toLong(),
                                    sizeBytes = fileMeta?.optLong("size", 0L) ?: 0L,
                                    formatExt = ext,
                                    trackNumber = af.optInt("index", j + 1),
                                    folderPath = libName
                                )
                            )
                            if (found.size >= maxTracks) break
                        }
                    } else {
                        // Item without expanded audioFiles: expose direct item stream fallback
                        val durationMs = ((media?.optDouble("duration", 0.0) ?: 0.0) * 1000.0).toLong()
                        found.add(
                            CloudAudioTrack(
                                id = "${profile.id}_abs_$itemId",
                                sourceId = profile.id,
                                sourceType = CloudSourceType.AUDIOBOOKSHELF,
                                title = albumTitle,
                                artist = authorName,
                                album = libName,
                                streamUrl = "$base/s/item/$itemId?token=$encToken",
                                coverUrl = coverUrl,
                                durationMs = durationMs,
                                sizeBytes = item.optLong("size", 0L),
                                formatExt = "M4B",
                                trackNumber = 1,
                                folderPath = libName
                            )
                        )
                    }
                }
                if (items.size < limit) break
                page++
            }
        }
        return found
    }

    // =========================================================================
    // 9. DROPBOX API V2 ADAPTER
    // =========================================================================

    private fun normalizeDropboxPath(raw: String): String {
        val clean = raw.trim()
        if (clean.isBlank() || clean == "/") return ""
        return if (clean.startsWith("/")) clean.trimEnd('/') else "/${clean.trimEnd('/')}"
    }

    private fun testDropbox(profile: CloudSourceProfile): InternalProbeOutcome {
        val token = profile.secretOrToken.trim().removePrefix("Bearer ").trim()
        if (token.isBlank()) {
            return InternalProbeOutcome(
                result = CloudConnectionTestResult(
                    ok = false,
                    latencyMs = 0L,
                    serverBanner = "Dropbox API v2",
                    trackPreviewCount = 0,
                    detailMessage = "OAuth2 Access Token required"
                ),
                supportsByteRangeSeek = false,
                httpStatusCode = 401,
                authModeSummary = "Missing Token"
            )
        }

        val dbxPath = normalizeDropboxPath(profile.rootPathOrFolderId)
        val payload = JSONObject().apply {
            put("path", dbxPath)
            put("recursive", false)
            put("limit", 25)
        }
        val req = Request.Builder()
            .url("https://api.dropboxapi.com/2/files/list_folder")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .header("Authorization", "Bearer $token")
            .header("User-Agent", USER_AGENT)
            .build()

        probeClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val summary = runCatching { JSONObject(body).optString("error_summary") }.getOrNull().orEmpty()
                return InternalProbeOutcome(
                    result = CloudConnectionTestResult(
                        ok = false,
                        latencyMs = 0L,
                        serverBanner = "Dropbox API v2",
                        trackPreviewCount = 0,
                        detailMessage = "Dropbox HTTP ${resp.code}: ${summary.ifBlank { "Check OAuth token & folder path" }}"
                    ),
                    supportsByteRangeSeek = false,
                    httpStatusCode = resp.code,
                    authModeSummary = "OAuth2 Rejected"
                )
            }
            val entries = JSONObject(body).optJSONArray("entries")
            val count = entries?.length() ?: 0
            return InternalProbeOutcome(
                result = CloudConnectionTestResult(
                    ok = true,
                    latencyMs = 0L,
                    serverBanner = "Dropbox API v2",
                    trackPreviewCount = count,
                    detailMessage = "Dropbox connected • $count items in ${dbxPath.ifBlank { "/" }}"
                ),
                supportsByteRangeSeek = true,
                httpStatusCode = resp.code,
                authModeSummary = "OAuth2 Bearer"
            )
        }
    }

    private fun scanDropbox(profile: CloudSourceProfile, maxTracks: Int): List<CloudAudioTrack> {
        val token = profile.secretOrToken.trim().removePrefix("Bearer ").trim()
        val dbxPath = normalizeDropboxPath(profile.rootPathOrFolderId)
        val allFileEntries = ArrayList<JSONObject>()
        var cursor: String? = null
        var hasMore = true
        var page = 0

        while (hasMore && allFileEntries.size < maxTracks * 3 && page < 20) {
            page++
            updateScanProgress(
                CloudScanProgress(profile.id, true, page, allFileEntries.size, dbxPath.ifBlank { "/" })
            )
            val req = if (cursor == null) {
                val body = JSONObject().apply {
                    put("path", dbxPath)
                    put("recursive", true)
                    put("include_media_info", false)
                    put("include_deleted", false)
                    put("limit", 1000)
                }
                Request.Builder()
                    .url("https://api.dropboxapi.com/2/files/list_folder")
                    .post(body.toString().toRequestBody(JSON_MEDIA_TYPE))
                    .header("Authorization", "Bearer $token")
                    .header("User-Agent", USER_AGENT)
                    .build()
            } else {
                val body = JSONObject().apply { put("cursor", cursor) }
                Request.Builder()
                    .url("https://api.dropboxapi.com/2/files/list_folder/continue")
                    .post(body.toString().toRequestBody(JSON_MEDIA_TYPE))
                    .header("Authorization", "Bearer $token")
                    .header("User-Agent", USER_AGENT)
                    .build()
            }

            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val err = resp.body?.string().orEmpty().take(180)
                    throw IllegalStateException("Dropbox list_folder HTTP ${resp.code}: $err")
                }
                val json = JSONObject(resp.body?.string().orEmpty())
                val entries = json.optJSONArray("entries")
                if (entries != null) {
                    for (i in 0 until entries.length()) {
                        val e = entries.optJSONObject(i) ?: continue
                        if (e.optString(".tag") == "file") {
                            allFileEntries.add(e)
                        }
                    }
                }
                hasMore = json.optBoolean("has_more", false)
                cursor = json.optString("cursor").takeIf { it.isNotBlank() }
            }
        }

        val lrcByFolderAndStem = HashMap<String, String>()
        for (e in allFileEntries) {
            val pathLower = e.optString("path_lower")
            val name = e.optString("name")
            if (name.endsWith(".lrc", ignoreCase = true)) {
                val folder = pathLower.substringBeforeLast('/', "")
                val stem = name.substringBeforeLast('.').lowercase(Locale.ROOT)
                lrcByFolderAndStem["$folder|$stem"] = "dropbox-path://$pathLower"
            }
        }

        val found = ArrayList<CloudAudioTrack>()
        for (e in allFileEntries) {
            if (found.size >= maxTracks) break
            val name = e.optString("name").trim()
            val ext = extractExtension(name)
            if (ext !in AUDIO_EXTENSIONS) continue
            val pathDisplay = e.optString("path_display").ifBlank { e.optString("path_lower") }
            val pathLower = e.optString("path_lower").ifBlank { pathDisplay.lowercase(Locale.ROOT) }
            val folderDisplay = pathDisplay.substringBeforeLast('/', "")
            val folderLower = pathLower.substringBeforeLast('/', "")
            val segments = folderDisplay.trim('/').split('/').filter { it.isNotBlank() }
            val album = segments.lastOrNull() ?: profile.displayName
            val artistHint = if (segments.size >= 2) segments[segments.lastIndex - 1] else ""
            val meta = parseArtistTitleFromFilename(name, fallbackArtist = artistHint)
            val stem = name.substringBeforeLast('.').lowercase(Locale.ROOT)

            found.add(
                CloudAudioTrack(
                    id = "${profile.id}_dbx_${e.optString("id").ifBlank { md5Hex(pathLower).take(12) }}",
                    sourceId = profile.id,
                    sourceType = CloudSourceType.DROPBOX,
                    title = meta.title,
                    artist = meta.artist,
                    album = album,
                    streamUrl = "dropbox-path://$pathLower",
                    coverUrl = null,
                    durationMs = 0L,
                    sizeBytes = e.optLong("size", 0L),
                    formatExt = ext.uppercase(Locale.ROOT),
                    trackNumber = meta.trackNumber,
                    folderPath = folderDisplay,
                    sidecarLrcUrl = lrcByFolderAndStem["$folderLower|$stem"]
                )
            )
        }
        return found
    }

    private fun resolveDropboxTemporaryLink(profile: CloudSourceProfile, track: CloudAudioTrack): String {
        val token = profile.secretOrToken.trim().removePrefix("Bearer ").trim()
        val path = track.streamUrl.removePrefix("dropbox-path://")
        if (path.startsWith("http", ignoreCase = true)) return path
        val body = JSONObject().apply { put("path", path) }
        val req = Request.Builder()
            .url("https://api.dropboxapi.com/2/files/get_temporary_link")
            .post(body.toString().toRequestBody(JSON_MEDIA_TYPE))
            .header("Authorization", "Bearer $token")
            .header("User-Agent", USER_AGENT)
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("Dropbox get_temporary_link HTTP ${resp.code}")
            }
            val link = JSONObject(resp.body?.string().orEmpty()).optString("link").trim()
            return link.ifBlank { track.streamUrl }
        }
    }

    // =========================================================================
    // 10. MICROSOFT ONEDRIVE (GRAPH API V1.0) ADAPTER
    // =========================================================================

    private fun buildOneDriveChildrenUrl(rootPath: String): String {
        val clean = rootPath.trim().trim('/')
        return if (clean.isBlank()) {
            "https://graph.microsoft.com/v1.0/me/drive/root/children?\$top=200"
        } else {
            val encodedPath = encodePathPreservingSlashes(clean)
            "https://graph.microsoft.com/v1.0/me/drive/root:/$encodedPath:/children?\$top=200"
        }
    }

    private fun testOneDrive(profile: CloudSourceProfile): InternalProbeOutcome {
        val token = profile.secretOrToken.trim().removePrefix("Bearer ").trim()
        if (token.isBlank()) {
            return InternalProbeOutcome(
                result = CloudConnectionTestResult(
                    ok = false,
                    latencyMs = 0L,
                    serverBanner = "Microsoft Graph v1.0",
                    trackPreviewCount = 0,
                    detailMessage = "Microsoft Graph Bearer Token required"
                ),
                supportsByteRangeSeek = false,
                httpStatusCode = 401,
                authModeSummary = "Missing Token"
            )
        }

        val url = buildOneDriveChildrenUrl(profile.rootPathOrFolderId)
        val req = Request.Builder()
            .url(url)
            .get()
            .header("Authorization", "Bearer $token")
            .header("User-Agent", USER_AGENT)
            .build()

        probeClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val errMsg = runCatching {
                    JSONObject(body).optJSONObject("error")?.optString("message")
                }.getOrNull().orEmpty()
                return InternalProbeOutcome(
                    result = CloudConnectionTestResult(
                        ok = false,
                        latencyMs = 0L,
                        serverBanner = "OneDrive Graph v1.0",
                        trackPreviewCount = 0,
                        detailMessage = "OneDrive HTTP ${resp.code}: ${errMsg.ifBlank { "Check Graph Bearer token" }}"
                    ),
                    supportsByteRangeSeek = false,
                    httpStatusCode = resp.code,
                    authModeSummary = "Graph Bearer Rejected"
                )
            }
            val arr = JSONObject(body).optJSONArray("value")
            val count = arr?.length() ?: 0
            return InternalProbeOutcome(
                result = CloudConnectionTestResult(
                    ok = true,
                    latencyMs = 0L,
                    serverBanner = "OneDrive Graph v1.0",
                    trackPreviewCount = count,
                    detailMessage = "OneDrive connected • $count items in ${profile.rootPathOrFolderId.ifBlank { "/" }}"
                ),
                supportsByteRangeSeek = true,
                httpStatusCode = resp.code,
                authModeSummary = "MS Graph Bearer"
            )
        }
    }

    private fun scanOneDrive(profile: CloudSourceProfile, maxTracks: Int): List<CloudAudioTrack> {
        val token = profile.secretOrToken.trim().removePrefix("Bearer ").trim()
        val found = ArrayList<CloudAudioTrack>()

        data class GraphFolderNode(val url: String, val label: String, val depth: Int)
        val queue = ArrayDeque<GraphFolderNode>()
        val visited = HashSet<String>()
        queue.add(GraphFolderNode(buildOneDriveChildrenUrl(profile.rootPathOrFolderId), profile.rootPathOrFolderId.ifBlank { "/" }, 0))
        var scannedFolders = 0

        while (queue.isNotEmpty() && found.size < maxTracks) {
            val node = queue.removeFirst()
            if (!visited.add(node.url)) continue
            scannedFolders++
            updateScanProgress(CloudScanProgress(profile.id, true, scannedFolders, found.size, node.label))

            val children = fetchOneDrivePaginatedItems(node.url, token)
            val segments = node.label.trim('/').split('/').filter { it.isNotBlank() }
            val albumGuess = segments.lastOrNull() ?: profile.displayName
            val artistGuess = if (segments.size >= 2) segments[segments.lastIndex - 1] else ""

            val coverItem = children.firstOrNull { item ->
                !item.has("folder") && item.optString("name").lowercase(Locale.ROOT) in COVER_FILENAMES
            }
            val coverUrl = coverItem?.optString("@microsoft.graph.downloadUrl")?.takeIf { it.startsWith("http", true) }

            val lrcMap = children
                .filter { !it.has("folder") && it.optString("name").endsWith(".lrc", true) }
                .associate { item ->
                    item.optString("name").substringBeforeLast('.').lowercase(Locale.ROOT) to
                        item.optString("@microsoft.graph.downloadUrl")
                }

            for (item in children) {
                val itemId = item.optString("id").trim()
                val name = item.optString("name").trim()
                if (itemId.isBlank() || name.isBlank()) continue

                if (item.has("folder")) {
                    if (node.depth < 6) {
                        val nextUrl = "https://graph.microsoft.com/v1.0/me/drive/items/$itemId/children?\$top=200"
                        queue.add(GraphFolderNode(nextUrl, joinUnixPath(node.label, name), node.depth + 1))
                    }
                    continue
                }

                val ext = extractExtension(name)
                if (ext !in AUDIO_EXTENSIONS) continue
                val dlUrl = item.optString("@microsoft.graph.downloadUrl").trim()
                val audioFacet = item.optJSONObject("audio")
                val meta = parseArtistTitleFromFilename(name, fallbackArtist = artistGuess)
                val title = audioFacet?.optString("title").orEmpty().ifBlank { meta.title }
                val artist = audioFacet?.optString("artist").orEmpty().ifBlank { meta.artist }
                val album = audioFacet?.optString("album").orEmpty().ifBlank { albumGuess }
                val durationMs = audioFacet?.optLong("duration", 0L) ?: 0L
                val trackNo = audioFacet?.optInt("track", 0)?.takeIf { it > 0 } ?: meta.trackNumber
                val stem = name.substringBeforeLast('.').lowercase(Locale.ROOT)

                found.add(
                    CloudAudioTrack(
                        id = "${profile.id}_od_$itemId",
                        sourceId = profile.id,
                        sourceType = CloudSourceType.ONEDRIVE,
                        title = title,
                        artist = artist,
                        album = album,
                        streamUrl = dlUrl.ifBlank { "onedrive-item://$itemId" },
                        coverUrl = coverUrl,
                        durationMs = durationMs,
                        sizeBytes = item.optLong("size", 0L),
                        formatExt = ext.uppercase(Locale.ROOT),
                        trackNumber = trackNo,
                        folderPath = node.label,
                        sidecarLrcUrl = lrcMap[stem]?.takeIf { it.startsWith("http", true) }
                    )
                )
                if (found.size >= maxTracks) break
            }
        }

        // Secondary search fallback across entire OneDrive if configured folder was empty
        if (found.isEmpty()) {
            for (extQuery in listOf(".flac", ".mp3", ".m4a", ".wav")) {
                if (found.size >= maxTracks) break
                val searchUrl = "https://graph.microsoft.com/v1.0/me/drive/root/search(q='$extQuery')?\$top=200"
                val items = runCatching { fetchOneDrivePaginatedItems(searchUrl, token) }.getOrDefault(emptyList())
                for (item in items) {
                    if (found.size >= maxTracks) break
                    val itemId = item.optString("id").trim()
                    val name = item.optString("name").trim()
                    val ext = extractExtension(name)
                    if (itemId.isBlank() || ext !in AUDIO_EXTENSIONS) continue
                    val dlUrl = item.optString("@microsoft.graph.downloadUrl").trim()
                    val audioFacet = item.optJSONObject("audio")
                    val meta = parseArtistTitleFromFilename(name)
                    found.add(
                        CloudAudioTrack(
                            id = "${profile.id}_od_$itemId",
                            sourceId = profile.id,
                            sourceType = CloudSourceType.ONEDRIVE,
                            title = audioFacet?.optString("title").orEmpty().ifBlank { meta.title },
                            artist = audioFacet?.optString("artist").orEmpty().ifBlank { meta.artist },
                            album = audioFacet?.optString("album").orEmpty().ifBlank { profile.displayName },
                            streamUrl = dlUrl.ifBlank { "onedrive-item://$itemId" },
                            coverUrl = null,
                            durationMs = audioFacet?.optLong("duration", 0L) ?: 0L,
                            sizeBytes = item.optLong("size", 0L),
                            formatExt = ext.uppercase(Locale.ROOT),
                            trackNumber = audioFacet?.optInt("track", 0)?.takeIf { it > 0 } ?: meta.trackNumber,
                            folderPath = "/OneDrive"
                        )
                    )
                }
            }
        }
        return found
    }

    private fun fetchOneDrivePaginatedItems(startUrl: String, token: String): List<JSONObject> {
        val items = ArrayList<JSONObject>()
        var nextUrl: String? = startUrl
        var page = 0
        while (!nextUrl.isNullOrBlank() && page < 8) {
            page++
            val req = Request.Builder()
                .url(nextUrl!!)
                .get()
                .header("Authorization", "Bearer $token")
                .header("User-Agent", USER_AGENT)
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("OneDrive Graph HTTP ${resp.code}")
                }
                val json = JSONObject(resp.body?.string().orEmpty())
                val arr = json.optJSONArray("value")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        arr.optJSONObject(i)?.let { items.add(it) }
                    }
                }
                nextUrl = json.optString("@odata.nextLink").takeIf { it.startsWith("http", true) }
            }
        }
        return items
    }

    private fun resolveOneDriveFreshDownloadUrl(profile: CloudSourceProfile, track: CloudAudioTrack): String {
        val token = profile.secretOrToken.trim().removePrefix("Bearer ").trim()
        val itemId = track.id.substringAfter("_od_", "")
            .ifBlank { track.streamUrl.removePrefix("onedrive-item://") }
        if (itemId.isBlank() || token.isBlank()) return track.streamUrl

        val req = Request.Builder()
            .url("https://graph.microsoft.com/v1.0/me/drive/items/$itemId")
            .get()
            .header("Authorization", "Bearer $token")
            .header("User-Agent", USER_AGENT)
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return track.streamUrl
            val fresh = JSONObject(resp.body?.string().orEmpty())
                .optString("@microsoft.graph.downloadUrl")
                .trim()
            return fresh.ifBlank { track.streamUrl }
        }
    }

    // =========================================================================
    // 11. pCLOUD API ADAPTER (US & EU Hosts)
    // =========================================================================

    private fun resolvePCloudHost(profile: CloudSourceProfile): String {
        val raw = profile.baseUrl.trim().trimEnd('/')
        return when {
            raw.contains("eapi.pcloud.com", ignoreCase = true) -> "https://eapi.pcloud.com"
            raw.startsWith("https://", ignoreCase = true) -> raw
            else -> "https://api.pcloud.com"
        }
    }

    private fun buildPCloudFolderQueryParam(rawRoot: String): String {
        val clean = rawRoot.trim()
        if (clean.isBlank() || clean == "/") return "folderid=0"
        val numericId = clean.toLongOrNull()
        return if (numericId != null) {
            "folderid=$numericId"
        } else {
            val path = if (clean.startsWith("/")) clean else "/$clean"
            "path=${encodeQueryValue(path)}"
        }
    }

    private fun testPCloud(profile: CloudSourceProfile): InternalProbeOutcome {
        val host = resolvePCloudHost(profile)
        val token = profile.secretOrToken.trim()
        if (token.isBlank()) {
            return InternalProbeOutcome(
                result = CloudConnectionTestResult(
                    ok = false,
                    latencyMs = 0L,
                    serverBanner = "pCloud API",
                    trackPreviewCount = 0,
                    detailMessage = "pCloud Auth Token required"
                ),
                supportsByteRangeSeek = false,
                httpStatusCode = 401,
                authModeSummary = "Missing Token"
            )
        }

        val folderParam = buildPCloudFolderQueryParam(profile.rootPathOrFolderId)
        val url = "$host/listfolder?$folderParam&recursive=0&auth=${encodeQueryValue(token)}"
        val req = Request.Builder().url(url).get().header("User-Agent", USER_AGENT).build()

        probeClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            val json = runCatching { JSONObject(body) }.getOrNull()
            val resultCode = json?.optInt("result", -1) ?: -1
            if (!resp.isSuccessful || resultCode != 0) {
                val err = json?.optString("error").orEmpty().ifBlank { "HTTP ${resp.code} (code $resultCode)" }
                return InternalProbeOutcome(
                    result = CloudConnectionTestResult(
                        ok = false,
                        latencyMs = 0L,
                        serverBanner = host.removePrefix("https://"),
                        trackPreviewCount = 0,
                        detailMessage = "pCloud error: $err"
                    ),
                    supportsByteRangeSeek = false,
                    httpStatusCode = resp.code,
                    authModeSummary = "pCloud Auth Error"
                )
            }
            val contents = json?.optJSONObject("metadata")?.optJSONArray("contents")
            val count = contents?.length() ?: 0
            return InternalProbeOutcome(
                result = CloudConnectionTestResult(
                    ok = true,
                    latencyMs = 0L,
                    serverBanner = "pCloud (${host.removePrefix("https://")})",
                    trackPreviewCount = count,
                    detailMessage = "pCloud connected • $count root entries"
                ),
                supportsByteRangeSeek = true,
                httpStatusCode = resp.code,
                authModeSummary = "pCloud Auth Token"
            )
        }
    }

    private fun scanPCloud(profile: CloudSourceProfile, maxTracks: Int): List<CloudAudioTrack> {
        val host = resolvePCloudHost(profile)
        val token = profile.secretOrToken.trim()
        val folderParam = buildPCloudFolderQueryParam(profile.rootPathOrFolderId)
        val url = "$host/listfolder?$folderParam&recursive=1&auth=${encodeQueryValue(token)}"
        val req = Request.Builder().url(url).get().header("User-Agent", USER_AGENT).build()

        val rootMetadata = httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("pCloud HTTP ${resp.code}")
            val json = JSONObject(resp.body?.string().orEmpty())
            if (json.optInt("result", -1) != 0) {
                throw IllegalStateException("pCloud error: ${json.optString("error", "Unknown")}")
            }
            json.optJSONObject("metadata") ?: throw IllegalStateException("pCloud returned empty metadata")
        }

        val found = ArrayList<CloudAudioTrack>()
        var foldersVisited = 0

        fun walkFolder(folderObj: JSONObject, currentPath: String) {
            if (found.size >= maxTracks) return
            foldersVisited++
            updateScanProgress(CloudScanProgress(profile.id, true, foldersVisited, found.size, currentPath))

            val contents = folderObj.optJSONArray("contents") ?: return
            val segments = currentPath.trim('/').split('/').filter { it.isNotBlank() }
            val albumGuess = segments.lastOrNull() ?: profile.displayName
            val artistGuess = if (segments.size >= 2) segments[segments.lastIndex - 1] else ""

            val childObjects = List(contents.length()) { i -> contents.optJSONObject(i) }.filterNotNull()
            val subFolders = ArrayList<JSONObject>()

            for (entry in childObjects) {
                if (found.size >= maxTracks) break
                val isFolder = entry.optBoolean("isfolder", false)
                val name = entry.optString("name").trim()
                if (name.isBlank()) continue
                if (isFolder) {
                    subFolders.add(entry)
                    continue
                }
                val ext = extractExtension(name)
                if (ext !in AUDIO_EXTENSIONS) continue
                val fileId = entry.optLong("fileid", 0L)
                if (fileId <= 0L) continue
                val meta = parseArtistTitleFromFilename(name, fallbackArtist = artistGuess)
                val title = entry.optString("title").ifBlank { meta.title }
                val artist = entry.optString("artist").ifBlank { meta.artist }
                val album = entry.optString("album").ifBlank { albumGuess }
                val trackNo = entry.optInt("trackno", 0).takeIf { it > 0 } ?: meta.trackNumber

                found.add(
                    CloudAudioTrack(
                        id = "${profile.id}_pcloud_$fileId",
                        sourceId = profile.id,
                        sourceType = CloudSourceType.PCLOUD,
                        title = title,
                        artist = artist,
                        album = album,
                        streamUrl = "pcloud-file://$fileId",
                        coverUrl = null,
                        durationMs = 0L,
                        sizeBytes = entry.optLong("size", 0L),
                        formatExt = ext.uppercase(Locale.ROOT),
                        trackNumber = trackNo,
                        folderPath = currentPath
                    )
                )
            }

            for (sub in subFolders) {
                if (found.size >= maxTracks) break
                walkFolder(sub, joinUnixPath(currentPath, sub.optString("name")))
            }
        }

        walkFolder(rootMetadata, rootMetadata.optString("path").ifBlank { "/" })
        return found
    }

    private fun resolvePCloudFileLink(profile: CloudSourceProfile, track: CloudAudioTrack): String {
        val fileId = track.streamUrl.removePrefix("pcloud-file://")
        if (fileId.startsWith("http", true)) return fileId
        val host = resolvePCloudHost(profile)
        val token = profile.secretOrToken.trim()
        val url = "$host/getfilelink?fileid=$fileId&auth=${encodeQueryValue(token)}"
        val req = Request.Builder().url(url).get().header("User-Agent", USER_AGENT).build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("pCloud getfilelink HTTP ${resp.code}")
            val json = JSONObject(resp.body?.string().orEmpty())
            val hosts = json.optJSONArray("hosts")
            val firstHost = if (hosts != null && hosts.length() > 0) hosts.optString(0) else ""
            val path = json.optString("path")
            return if (firstHost.isNotBlank() && path.isNotBlank()) {
                "https://$firstHost$path"
            } else {
                track.streamUrl
            }
        }
    }

    // =========================================================================
    // 12. S3 / R2 / MINIO / BACKBLAZE B2 ADAPTER (ListObjectsV2 + AWS SigV4)
    // =========================================================================

    private fun testS3Compatible(profile: CloudSourceProfile): InternalProbeOutcome {
        val base = profile.baseUrl.trim().trimEnd('/')
        val prefix = profile.rootPathOrFolderId.trim().trimStart('/')
        val queryParams = linkedMapOf("list-type" to "2", "max-keys" to "25").apply {
            if (prefix.isNotBlank()) put("prefix", prefix)
        }
        val req = buildS3SignedOrPublicRequest(profile, base, queryParams)

        probeClient.newCall(req).execute().use { resp ->
            val bytes = resp.body?.bytes() ?: ByteArray(0)
            val serverBanner = resp.header("Server").orEmpty().ifBlank { "S3-Compatible Object Storage" }
            val authSummary = if (hasS3Credentials(profile)) "AWS SigV4" else "Public Bucket"
            if (!resp.isSuccessful) {
                val snippet = String(bytes, StandardCharsets.UTF_8).take(160)
                return InternalProbeOutcome(
                    result = CloudConnectionTestResult(
                        ok = false,
                        latencyMs = 0L,
                        serverBanner = serverBanner,
                        trackPreviewCount = 0,
                        detailMessage = "S3 HTTP ${resp.code}: ${extractXmlTagText(snippet, "Message").ifBlank { "Access denied or invalid endpoint" }}"
                    ),
                    supportsByteRangeSeek = false,
                    httpStatusCode = resp.code,
                    authModeSummary = authSummary
                )
            }
            val parsed = parseS3ListObjectsV2Xml(bytes)
            return InternalProbeOutcome(
                result = CloudConnectionTestResult(
                    ok = true,
                    latencyMs = 0L,
                    serverBanner = serverBanner,
                    trackPreviewCount = parsed.objects.size,
                    detailMessage = "$serverBanner OK ($authSummary) • ${parsed.objects.size}+ objects listed"
                ),
                supportsByteRangeSeek = true,
                httpStatusCode = resp.code,
                authModeSummary = authSummary
            )
        }
    }

    private fun scanS3Compatible(profile: CloudSourceProfile, maxTracks: Int): List<CloudAudioTrack> {
        val base = profile.baseUrl.trim().trimEnd('/')
        val prefix = profile.rootPathOrFolderId.trim().trimStart('/')
        val allObjects = ArrayList<S3ObjectEntry>()
        var continuationToken: String? = null
        var pages = 0

        while (pages < 15 && allObjects.size < maxTracks * 2) {
            pages++
            updateScanProgress(CloudScanProgress(profile.id, true, pages, allObjects.size, prefix.ifBlank { "/" }))
            val queryParams = linkedMapOf("list-type" to "2", "max-keys" to "1000").apply {
                if (prefix.isNotBlank()) put("prefix", prefix)
                if (!continuationToken.isNullOrBlank()) put("continuation-token", continuationToken!!)
            }
            val req = buildS3SignedOrPublicRequest(profile, base, queryParams)
            val pageResult = httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("S3 ListObjectsV2 failed with HTTP ${resp.code}")
                }
                parseS3ListObjectsV2Xml(resp.body?.bytes() ?: ByteArray(0))
            }
            allObjects.addAll(pageResult.objects)
            if (!pageResult.isTruncated || pageResult.nextContinuationToken.isNullOrBlank()) break
            continuationToken = pageResult.nextContinuationToken
        }

        val coversByFolder = HashMap<String, String>()
        val lrcByFolderStem = HashMap<String, String>()

        for (obj in allObjects) {
            val fileName = obj.key.substringAfterLast('/')
            val folder = obj.key.substringBeforeLast('/', "")
            val fullObjUrl = "$base/${encodePathPreservingSlashes(obj.key).trimStart('/')}"
            val lower = fileName.lowercase(Locale.ROOT)
            if (lower in COVER_FILENAMES && !coversByFolder.containsKey(folder)) {
                coversByFolder[folder] = fullObjUrl
            } else if (lower.endsWith(".lrc")) {
                val stem = fileName.substringBeforeLast('.').lowercase(Locale.ROOT)
                lrcByFolderStem["$folder|$stem"] = fullObjUrl
            }
        }

        val found = ArrayList<CloudAudioTrack>()
        for (obj in allObjects) {
            if (found.size >= maxTracks) break
            if (obj.key.endsWith("/")) continue
            val fileName = obj.key.substringAfterLast('/')
            val ext = extractExtension(fileName)
            if (ext !in AUDIO_EXTENSIONS) continue

            val folder = obj.key.substringBeforeLast('/', "")
            val segments = folder.split('/').filter { it.isNotBlank() }
            val album = segments.lastOrNull() ?: profile.displayName
            val artistHint = if (segments.size >= 2) segments[segments.lastIndex - 1] else ""
            val meta = parseArtistTitleFromFilename(fileName, fallbackArtist = artistHint)
            val stem = fileName.substringBeforeLast('.').lowercase(Locale.ROOT)
            val objectUrl = "$base/${encodePathPreservingSlashes(obj.key).trimStart('/')}"

            found.add(
                CloudAudioTrack(
                    id = "${profile.id}_s3_${md5Hex(obj.key).take(12)}",
                    sourceId = profile.id,
                    sourceType = CloudSourceType.S3_COMPATIBLE,
                    title = meta.title,
                    artist = meta.artist,
                    album = album,
                    streamUrl = objectUrl,
                    coverUrl = coversByFolder[folder],
                    durationMs = 0L,
                    sizeBytes = obj.sizeBytes,
                    formatExt = ext.uppercase(Locale.ROOT),
                    trackNumber = meta.trackNumber,
                    folderPath = folder,
                    sidecarLrcUrl = lrcByFolderStem["$folder|$stem"]
                )
            )
        }
        return found
    }

    private fun resolveS3PlayableUrl(profile: CloudSourceProfile, track: CloudAudioTrack): String {
        if (!hasS3Credentials(profile)) return track.streamUrl
        return runCatching {
            buildS3PresignedGetUrl(
                objectUrl = track.streamUrl,
                accessKey = profile.username.trim(),
                secretKey = profile.secretOrToken.trim(),
                region = profile.extraApiKey.trim().ifBlank { "us-east-1" },
                expiresSeconds = 3600
            )
        }.getOrDefault(track.streamUrl)
    }

    private fun hasS3Credentials(profile: CloudSourceProfile): Boolean {
        return profile.username.isNotBlank() && profile.secretOrToken.isNotBlank()
    }

    private data class S3ObjectEntry(val key: String, val sizeBytes: Long)
    private data class S3ListPage(
        val objects: List<S3ObjectEntry>,
        val isTruncated: Boolean,
        val nextContinuationToken: String?
    )

    private fun parseS3ListObjectsV2Xml(xmlBytes: ByteArray): S3ListPage {
        if (xmlBytes.isEmpty()) return S3ListPage(emptyList(), false, null)
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            runCatching { setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true) }
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        }
        val doc = factory.newDocumentBuilder().parse(ByteArrayInputStream(xmlBytes))
        val contentsNodes = doc.getElementsByTagNameNS("*", "Contents")
        val objects = ArrayList<S3ObjectEntry>(contentsNodes.length)
        for (i in 0 until contentsNodes.length) {
            val el = contentsNodes.item(i) as? Element ?: continue
            val key = el.getElementsByTagNameNS("*", "Key").item(0)?.textContent?.trim().orEmpty()
            if (key.isBlank()) continue
            val size = el.getElementsByTagNameNS("*", "Size").item(0)?.textContent?.trim()?.toLongOrNull() ?: 0L
            objects.add(S3ObjectEntry(key, size))
        }
        val truncated = doc.getElementsByTagNameNS("*", "IsTruncated").item(0)?.textContent?.trim()
            .equals("true", ignoreCase = true)
        val nextToken = doc.getElementsByTagNameNS("*", "NextContinuationToken").item(0)?.textContent?.trim()
            ?.takeIf { it.isNotBlank() }
        return S3ListPage(objects, truncated, nextToken)
    }

    private fun buildS3SignedOrPublicRequest(
        profile: CloudSourceProfile,
        bucketBaseUrl: String,
        queryParams: Map<String, String>
    ): Request {
        val sortedParams = queryParams.toSortedMap()
        val canonicalQuery = sortedParams.entries.joinToString("&") { (k, v) ->
            "${awsUriEncode(k)}=${awsUriEncode(v)}"
        }
        val fullUrl = if (canonicalQuery.isBlank()) bucketBaseUrl else "$bucketBaseUrl?$canonicalQuery"
        if (!hasS3Credentials(profile)) {
            return Request.Builder()
                .url(fullUrl)
                .get()
                .header("User-Agent", USER_AGENT)
                .build()
        }

        val uri = URI(bucketBaseUrl)
        val hostHeader = if (uri.port > 0) "${uri.host}:${uri.port}" else uri.host
        val canonicalUri = uri.rawPath.orEmpty().ifBlank { "/" }
        val region = profile.extraApiKey.trim().ifBlank { "us-east-1" }
        val now = Date()
        val amzDate = formatUtcDate(now, "yyyyMMdd'T'HHmmss'Z'")
        val dateStamp = formatUtcDate(now, "yyyyMMdd")
        val payloadHash = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"

        val canonicalHeaders = "host:$hostHeader\nx-amz-content-sha256:$payloadHash\nx-amz-date:$amzDate\n"
        val signedHeaders = "host;x-amz-content-sha256;x-amz-date"
        val canonicalRequest = "GET\n$canonicalUri\n$canonicalQuery\n$canonicalHeaders\n$signedHeaders\n$payloadHash"
        val credentialScope = "$dateStamp/$region/s3/aws4_request"
        val stringToSign = "AWS4-HMAC-SHA256\n$amzDate\n$credentialScope\n${sha256Hex(canonicalRequest)}"
        val signingKey = deriveAwsSigV4Key(profile.secretOrToken.trim(), dateStamp, region, "s3")
        val signature = hmacSha256Hex(signingKey, stringToSign)
        val authHeader = "AWS4-HMAC-SHA256 Credential=${profile.username.trim()}/$credentialScope, SignedHeaders=$signedHeaders, Signature=$signature"

        return Request.Builder()
            .url(fullUrl)
            .get()
            .header("Host", hostHeader)
            .header("x-amz-date", amzDate)
            .header("x-amz-content-sha256", payloadHash)
            .header("Authorization", authHeader)
            .header("User-Agent", USER_AGENT)
            .build()
    }

    private fun buildS3PresignedGetUrl(
        objectUrl: String,
        accessKey: String,
        secretKey: String,
        region: String,
        expiresSeconds: Int
    ): String {
        val uri = URI(objectUrl)
        val hostHeader = if (uri.port > 0) "${uri.host}:${uri.port}" else uri.host
        val canonicalUri = uri.rawPath.orEmpty().ifBlank { "/" }
        val now = Date()
        val amzDate = formatUtcDate(now, "yyyyMMdd'T'HHmmss'Z'")
        val dateStamp = formatUtcDate(now, "yyyyMMdd")
        val credentialScope = "$dateStamp/$region/s3/aws4_request"

        val queryMap = sortedMapOf(
            "X-Amz-Algorithm" to "AWS4-HMAC-SHA256",
            "X-Amz-Credential" to "$accessKey/$credentialScope",
            "X-Amz-Date" to amzDate,
            "X-Amz-Expires" to expiresSeconds.toString(),
            "X-Amz-SignedHeaders" to "host"
        )
        val canonicalQuery = queryMap.entries.joinToString("&") { (k, v) ->
            "${awsUriEncode(k)}=${awsUriEncode(v)}"
        }
        val canonicalRequest = "GET\n$canonicalUri\n$canonicalQuery\nhost:$hostHeader\n\nhost\nUNSIGNED-PAYLOAD"
        val stringToSign = "AWS4-HMAC-SHA256\n$amzDate\n$credentialScope\n${sha256Hex(canonicalRequest)}"
        val signingKey = deriveAwsSigV4Key(secretKey, dateStamp, region, "s3")
        val signature = hmacSha256Hex(signingKey, stringToSign)
        return "$objectUrl?$canonicalQuery&X-Amz-Signature=$signature"
    }

    // =========================================================================
    // 13. HTTP / NGINX / CADDY / APACHE DIRECTORY AUTOINDEX ADAPTER
    // =========================================================================

    private fun buildAutoindexRootUrl(profile: CloudSourceProfile): String {
        val base = profile.baseUrl.trim().trimEnd('/')
        val root = profile.rootPathOrFolderId.trim()
        val joined = when {
            root.isBlank() || root == "/" -> "$base/"
            root.startsWith("http://", true) || root.startsWith("https://", true) -> root
            else -> "$base/${encodePathPreservingSlashes(root).trimStart('/')}"
        }
        return if (joined.endsWith("/")) joined else "$joined/"
    }

    private fun buildOptionalBasicAuthHeader(profile: CloudSourceProfile): String? {
        if (profile.username.isBlank()) return null
        val raw = "${profile.username}:${profile.secretOrToken}".toByteArray(StandardCharsets.UTF_8)
        return "Basic ${Base64.encodeToString(raw, Base64.NO_WRAP)}"
    }

    private fun embedBasicAuthInUrl(profile: CloudSourceProfile, rawUrl: String): String {
        if (profile.username.isBlank() || !rawUrl.startsWith("http", true)) return rawUrl
        return runCatching {
            val uri = URI(rawUrl)
            if (!uri.userInfo.isNullOrBlank()) return@runCatching rawUrl
            val u = URLEncoder.encode(profile.username, "UTF-8").replace("+", "%20")
            val p = URLEncoder.encode(profile.secretOrToken, "UTF-8").replace("+", "%20")
            val port = if (uri.port > 0) ":${uri.port}" else ""
            val query = if (!uri.rawQuery.isNullOrBlank()) "?${uri.rawQuery}" else ""
            "${uri.scheme}://$u:$p@${uri.host}$port${uri.rawPath}$query"
        }.getOrDefault(rawUrl)
    }

    private fun testHttpAutoindex(profile: CloudSourceProfile): InternalProbeOutcome {
        val targetUrl = buildAutoindexRootUrl(profile)
        val authHeader = buildOptionalBasicAuthHeader(profile)
        val req = Request.Builder()
            .url(targetUrl)
            .get()
            .header("User-Agent", USER_AGENT)
            .apply { if (authHeader != null) header("Authorization", authHeader) }
            .build()

        probeClient.newCall(req).execute().use { resp ->
            val serverBanner = resp.header("Server").orEmpty().ifBlank { "HTTP Directory Index" }
            val acceptsRange = !resp.header("Accept-Ranges").equals("none", ignoreCase = true)
            if (!resp.isSuccessful) {
                return InternalProbeOutcome(
                    result = CloudConnectionTestResult(
                        ok = false,
                        latencyMs = 0L,
                        serverBanner = serverBanner,
                        trackPreviewCount = 0,
                        detailMessage = "HTTP ${resp.code} fetching directory index"
                    ),
                    supportsByteRangeSeek = false,
                    httpStatusCode = resp.code,
                    authModeSummary = if (authHeader != null) "HTTP Basic" else "Open HTTP"
                )
            }
            val body = resp.body?.string().orEmpty()
            val links = parseAutoindexLinks(targetUrl, body, resp.header("Content-Type").orEmpty())
            return InternalProbeOutcome(
                result = CloudConnectionTestResult(
                    ok = true,
                    latencyMs = 0L,
                    serverBanner = serverBanner,
                    trackPreviewCount = links.size,
                    detailMessage = "$serverBanner reachable • ${links.size} directory links parsed"
                ),
                supportsByteRangeSeek = acceptsRange,
                httpStatusCode = resp.code,
                authModeSummary = if (authHeader != null) "HTTP Basic" else "Open HTTP"
            )
        }
    }

    private fun scanHttpAutoindex(profile: CloudSourceProfile, maxTracks: Int): List<CloudAudioTrack> {
        val startUrl = buildAutoindexRootUrl(profile)
        val authHeader = buildOptionalBasicAuthHeader(profile)
        val originUri = URI(startUrl)
        val found = ArrayList<CloudAudioTrack>()
        val queue = ArrayDeque<Pair<String, Int>>()
        val visited = HashSet<String>()
        queue.add(startUrl to 0)
        var foldersScanned = 0

        while (queue.isNotEmpty() && found.size < maxTracks) {
            val (dirUrl, depth) = queue.removeFirst()
            val normalizedKey = dirUrl.trimEnd('/')
            if (!visited.add(normalizedKey)) continue
            foldersScanned++

            val decodedPath = runCatching {
                URLDecoder.decode(URI(dirUrl).rawPath.orEmpty(), "UTF-8")
            }.getOrDefault("/")
            updateScanProgress(CloudScanProgress(profile.id, true, foldersScanned, found.size, decodedPath))

            val links = runCatching {
                val req = Request.Builder()
                    .url(dirUrl)
                    .get()
                    .header("User-Agent", USER_AGENT)
                    .apply { if (authHeader != null) header("Authorization", authHeader) }
                    .build()
                executeWithAuthPreservingRedirects(req).use { resp ->
                    if (!resp.isSuccessful) return@use emptyList<AutoindexLink>()
                    parseAutoindexLinks(dirUrl, resp.body?.string().orEmpty(), resp.header("Content-Type").orEmpty())
                }
            }.getOrDefault(emptyList())

            val segments = decodedPath.trim('/').split('/').filter { it.isNotBlank() }
            val albumGuess = segments.lastOrNull() ?: profile.displayName
            val artistGuess = if (segments.size >= 2) segments[segments.lastIndex - 1] else ""

            val coverUrl = links.firstOrNull { !it.isDirectory && it.name.lowercase(Locale.ROOT) in COVER_FILENAMES }
                ?.let { embedBasicAuthInUrl(profile, it.resolvedUrl) }
            val lrcByStem = links
                .filter { !it.isDirectory && it.name.endsWith(".lrc", true) }
                .associate { link ->
                    link.name.substringBeforeLast('.').lowercase(Locale.ROOT) to
                        embedBasicAuthInUrl(profile, link.resolvedUrl)
                }

            for (link in links) {
                val targetUri = runCatching { URI(link.resolvedUrl) }.getOrNull() ?: continue
                if (!targetUri.host.equals(originUri.host, ignoreCase = true)) continue
                if (link.isDirectory) {
                    if (depth < 4 && link.resolvedUrl.startsWith(startUrl.trimEnd('/'), ignoreCase = true)) {
                        queue.add(link.resolvedUrl to (depth + 1))
                    }
                    continue
                }
                val ext = extractExtension(link.name)
                if (ext !in AUDIO_EXTENSIONS) continue
                val meta = parseArtistTitleFromFilename(link.name, fallbackArtist = artistGuess)
                val stem = link.name.substringBeforeLast('.').lowercase(Locale.ROOT)

                found.add(
                    CloudAudioTrack(
                        id = "${profile.id}_http_${md5Hex(link.resolvedUrl).take(12)}",
                        sourceId = profile.id,
                        sourceType = CloudSourceType.HTTP_AUTOINDEX,
                        title = meta.title,
                        artist = meta.artist,
                        album = albumGuess,
                        streamUrl = embedBasicAuthInUrl(profile, link.resolvedUrl),
                        coverUrl = coverUrl,
                        durationMs = 0L,
                        sizeBytes = link.sizeBytes,
                        formatExt = ext.uppercase(Locale.ROOT),
                        trackNumber = meta.trackNumber,
                        folderPath = decodedPath,
                        sidecarLrcUrl = lrcByStem[stem]
                    )
                )
                if (found.size >= maxTracks) break
            }
        }
        return found
    }

    private data class AutoindexLink(
        val resolvedUrl: String,
        val name: String,
        val isDirectory: Boolean,
        val sizeBytes: Long = 0L
    )

    private fun parseAutoindexLinks(baseDirUrl: String, body: String, contentType: String): List<AutoindexLink> {
        val trimmed = body.trim()
        // Support Caddy JSON directory listing format when enabled
        if (contentType.contains("json", ignoreCase = true) || trimmed.startsWith("[")) {
            val jsonLinks = runCatching {
                val arr = JSONArray(trimmed)
                val baseUri = URI(baseDirUrl)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val name = obj.optString("name").trim()
                        val href = obj.optString("url").ifBlank { name }
                        if (name.isBlank() || name == "." || name == "..") continue
                        val isDir = obj.optBoolean("is_dir", href.endsWith("/"))
                        val resolved = baseUri.resolve(encodePathPreservingSlashes(href)).toString()
                        add(AutoindexLink(resolved, name.trimEnd('/'), isDir, obj.optLong("size", 0L)))
                    }
                }
            }.getOrNull()
            if (!jsonLinks.isNullOrEmpty()) return jsonLinks
        }

        val baseUri = runCatching { URI(baseDirUrl) }.getOrNull() ?: return emptyList()
        val basePath = baseUri.rawPath.orEmpty().trimEnd('/')
        val anchorRegex = Regex("""<a\s+[^>]*href\s*=\s*["']([^"']+)["'][^>]*>([^<]*)</a>""", RegexOption.IGNORE_CASE)
        val out = ArrayList<AutoindexLink>()
        val seen = HashSet<String>()

        for (match in anchorRegex.findAll(body)) {
            val rawHref = decodeHtmlEntities(match.groupValues[1].trim())
            val labelText = decodeHtmlEntities(match.groupValues[2].trim())
            if (rawHref.isBlank() ||
                rawHref.startsWith("?") ||
                rawHref.startsWith("#") ||
                rawHref.startsWith("mailto:", true) ||
                rawHref.startsWith("javascript:", true) ||
                rawHref == "../" ||
                rawHref == ".." ||
                rawHref == "./" ||
                rawHref == "/"
            ) {
                continue
            }

            val resolvedUri = runCatching { baseUri.resolve(rawHref) }.getOrNull() ?: continue
            val resolvedStr = resolvedUri.toString()
            if (!resolvedStr.startsWith("http://", true) && !resolvedStr.startsWith("https://", true)) continue
            val resolvedPath = resolvedUri.rawPath.orEmpty().trimEnd('/')
            if (resolvedPath == basePath || resolvedPath.length < basePath.length) continue
            if (!seen.add(resolvedStr)) continue

            val isDir = rawHref.endsWith("/") || resolvedStr.endsWith("/")
            val decodedSegment = runCatching {
                URLDecoder.decode(resolvedPath.substringAfterLast('/'), "UTF-8")
            }.getOrDefault(labelText.trimEnd('/'))
            val displayName = decodedSegment.ifBlank { labelText.trimEnd('/') }
            if (displayName.isBlank() || displayName.equals("Parent Directory", ignoreCase = true)) continue

            out.add(AutoindexLink(resolvedStr, displayName, isDir, 0L))
        }
        return out
    }

    // =========================================================================
    // 14. INTERNAL HELPERS: CRYPTO, METADATA PARSING, URL & REDIRECT UTILS
    // =========================================================================

    private fun executeWithAuthPreservingRedirects(initialRequest: Request): okhttp3.Response {
        var currentReq = initialRequest
        var hops = 0
        while (hops < 5) {
            val resp = authRedirectClient.newCall(currentReq).execute()
            if (resp.code in setOf(301, 302, 303, 307, 308)) {
                val loc = resp.header("Location")
                resp.close()
                if (loc.isNullOrBlank()) throw IllegalStateException("Empty redirect Location header")
                val nextUrl = runCatching { URI(currentReq.url.toString()).resolve(loc).toString() }.getOrDefault(loc)
                currentReq = currentReq.newBuilder().url(nextUrl).build()
                hops++
                continue
            }
            return resp
        }
        throw IllegalStateException("Too many HTTP redirects")
    }

    private fun recordProbeTelemetry(
        sourceId: String,
        result: CloudConnectionTestResult,
        supportsRange: Boolean,
        statusCode: Int,
        authSummary: String
    ) {
        val key = sourceId.ifBlank { "draft_probe" }
        _probeTelemetryFlow.update { current ->
            current + (
                key to CloudProbeTelemetry(
                    sourceId = key,
                    ok = result.ok,
                    latencyMs = result.latencyMs,
                    serverBanner = result.serverBanner,
                    supportsByteRangeSeek = supportsRange,
                    httpStatusCode = statusCode,
                    authModeSummary = authSummary,
                    trackPreviewCount = result.trackPreviewCount,
                    detailMessage = result.detailMessage
                )
            )
        }
    }

    private fun updateScanProgress(progress: CloudScanProgress) {
        _scanProgressFlow.update { current ->
            current + (progress.sourceId to progress)
        }
    }

    private data class ParsedTrackFilename(
        val title: String,
        val artist: String,
        val trackNumber: Int
    )

    private fun parseArtistTitleFromFilename(
        fileName: String,
        fallbackArtist: String = ""
    ): ParsedTrackFilename {
        val stem = fileName.substringBeforeLast('.').trim()
        val discTrackRegex = Regex("""^(?:\d{1,2}-)?(\d{1,3})[\s._-]+(.+)$""")
        var trackNum = 0
        var remainder = stem
        discTrackRegex.find(stem)?.let { m ->
            trackNum = m.groupValues[1].toIntOrNull() ?: 0
            remainder = m.groupValues[2].trim()
        }
        val dashParts = remainder.split(" - ", limit = 2)
        return if (dashParts.size == 2 && dashParts[0].trim().isNotBlank() && dashParts[1].trim().isNotBlank()) {
            ParsedTrackFilename(
                title = dashParts[1].trim(),
                artist = dashParts[0].trim(),
                trackNumber = trackNum
            )
        } else {
            ParsedTrackFilename(
                title = remainder.replace('_', ' ').trim().ifBlank { fileName },
                artist = fallbackArtist.trim(),
                trackNumber = trackNum
            )
        }
    }

    private fun extractExtension(name: String): String {
        val idx = name.lastIndexOf('.')
        if (idx < 0 || idx == name.lastIndex) return ""
        return name.substring(idx + 1).lowercase(Locale.ROOT)
    }

    private fun joinUnixPath(parent: String, child: String): String {
        val p = parent.trimEnd('/')
        val c = child.trimStart('/')
        return if (p.isBlank()) "/$c" else "$p/$c"
    }

    private fun encodeSegment(segment: String): String {
        return URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
    }

    private fun encodeQueryValue(value: String): String {
        return URLEncoder.encode(value, "UTF-8").replace("+", "%20")
    }

    private fun encodePathPreservingSlashes(path: String): String {
        val trailingSlash = path.endsWith("/")
        val encoded = path.split('/').joinToString("/") { seg ->
            when {
                seg.isEmpty() -> ""
                Regex("%[0-9A-Fa-f]{2}").containsMatchIn(seg) -> seg
                else -> encodeSegment(seg)
            }
        }
        return if (trailingSlash && !encoded.endsWith("/")) "$encoded/" else encoded
    }

    private fun awsUriEncode(value: String): String {
        return URLEncoder.encode(value, "UTF-8")
            .replace("+", "%20")
            .replace("*", "%2A")
            .replace("%7E", "~")
    }

    private fun generateRandomSalt(length: Int): String {
        val alphabet = "abcdefghijklmnopqrstuvwxyz0123456789"
        val sb = StringBuilder(length)
        repeat(length) {
            sb.append(alphabet[secureRandom.nextInt(alphabet.length)])
        }
        return sb.toString()
    }

    private fun md5Hex(input: String): String {
        val md = MessageDigest.getInstance("MD5")
        val bytes = md.digest(input.toByteArray(StandardCharsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun sha256Hex(input: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val bytes = md.digest(input.toByteArray(StandardCharsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun hmacSha256(key: ByteArray, data: String): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(data.toByteArray(StandardCharsets.UTF_8))
    }

    private fun hmacSha256Hex(key: ByteArray, data: String): String {
        return hmacSha256(key, data).joinToString("") { "%02x".format(it) }
    }

    private fun deriveAwsSigV4Key(
        secretKey: String,
        dateStamp: String,
        region: String,
        service: String
    ): ByteArray {
        val kDate = hmacSha256("AWS4$secretKey".toByteArray(StandardCharsets.UTF_8), dateStamp)
        val kRegion = hmacSha256(kDate, region)
        val kService = hmacSha256(kRegion, service)
        return hmacSha256(kService, "aws4_request")
    }

    private fun formatUtcDate(date: Date, pattern: String): String {
        val fmt = SimpleDateFormat(pattern, Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(date)
    }

    private fun extractXmlTagText(xml: String, tagName: String): String {
        val m = Regex("""<$tagName[^>]*>(.*?)</$tagName>""", RegexOption.DOT_MATCHES_ALL).find(xml)
        return m?.groupValues?.getOrNull(1)?.trim().orEmpty()
    }

    private fun decodeHtmlEntities(raw: String): String {
        return raw
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("%20", " ")
    }

    fun formatBytesReadable(bytes: Long): String {
        if (bytes <= 0L) return ""
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    fun formatDurationReadable(durationMs: Long): String {
        if (durationMs <= 0L) return ""
        val totalSec = durationMs / 1000L
        val hrs = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return if (hrs > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
        } else {
            String.format(Locale.US, "%d:%02d", mins, secs)
        }
    }
}
