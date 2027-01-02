package com.example.orng.ui.studio

import android.annotation.SuppressLint
import android.view.HapticFeedbackConstants
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.orng.auth.BounzeWebSessionCleaner
import com.example.orng.online.BounzeUniversalCloudMediaSourcesEngine
import com.example.orng.online.CloudAlbumGroup
import com.example.orng.online.CloudAudioTrack
import com.example.orng.online.CloudConnectionTestResult
import com.example.orng.online.CloudProbeTelemetry
import com.example.orng.online.CloudScanProgress
import com.example.orng.online.CloudSourceProfile
import com.example.orng.online.CloudSourceType
import com.example.orng.online.CloudTrackSortMode
import com.example.orng.ui.BounzeFullBleedDialog
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// =============================================================================
// STUDIO MODELS, FRIENDLY PRESETS & PLAIN-ENGLISH DIAGNOSIS
// =============================================================================

private enum class CloudStudioTab(val label: String) {
    SOURCES("Sources"),
    LIBRARY("Library"),
    HEALTH("Health")
}

private enum class CloudLibraryViewMode(val label: String) {
    TRACKS("Tracks"),
    ALBUMS("Albums")
}

private enum class CloudCategoryFilter(val label: String, val matchCategory: String?) {
    ALL("All 16", null),
    CLOUD_STORAGE("Cloud Storage", "Cloud Storage"),
    MEDIA_SERVERS("Media Servers", "Media Server"),
    SELF_HOSTED("Self-Hosted", "Self-Hosted"),
    CLOUD_BRIDGES("Bridges", "Cloud Bridge"),
    OBJECT_STORAGE("Object Storage", "Object Storage")
}

private data class FriendlyCloudPreset(
    val id: String,
    val label: String,
    val type: CloudSourceType,
    val displayName: String,
    val baseUrl: String,
    val rootPath: String,
    val usernamePlaceholder: String,
    val secretLabel: String,
    val secretPlaceholder: String,
    val helperHint: String,
    val accentHex: Long = type.accentHex
)

private val FRIENDLY_STORAGE_PRESETS: List<FriendlyCloudPreset> = listOf(
    FriendlyCloudPreset(
        id = "preset_webdav",
        label = "WebDAV",
        type = CloudSourceType.WEBDAV,
        displayName = "WebDAV Music",
        baseUrl = "https://your-server.com/dav",
        rootPath = "/Music",
        usernamePlaceholder = "Your username",
        secretLabel = "Password / App Password",
        secretPlaceholder = "Enter your password",
        helperHint = "Works with any standard WebDAV server, router USB share, or personal cloud."
    ),
    FriendlyCloudPreset(
        id = "preset_nextcloud",
        label = "Nextcloud",
        type = CloudSourceType.NEXTCLOUD,
        displayName = "Nextcloud Music",
        baseUrl = "https://cloud.yourdomain.com",
        rootPath = "/Music",
        usernamePlaceholder = "Nextcloud username",
        secretLabel = "App Password",
        secretPlaceholder = "xxxxx-xxxxx-xxxxx-xxxxx",
        helperHint = "Create an App Password in Nextcloud: Settings -> Security -> Devices & sessions."
    ),
    FriendlyCloudPreset(
        id = "preset_owncloud",
        label = "OwnCloud",
        type = CloudSourceType.NEXTCLOUD,
        displayName = "OwnCloud Music",
        baseUrl = "https://owncloud.yourdomain.com",
        rootPath = "/Music",
        usernamePlaceholder = "OwnCloud username",
        secretLabel = "App Password",
        secretPlaceholder = "OwnCloud app password",
        helperHint = "Enter your OwnCloud address and an App Password from Personal -> Security.",
        accentHex = 0xFF1D4ED8
    ),
    FriendlyCloudPreset(
        id = "preset_koofr",
        label = "Koofr",
        type = CloudSourceType.WEBDAV,
        displayName = "Koofr Cloud",
        baseUrl = "https://app.koofr.net/dav/Koofr",
        rootPath = "/Music",
        usernamePlaceholder = "Your Koofr email",
        secretLabel = "Koofr App Password",
        secretPlaceholder = "Generated in Preferences -> Password",
        helperHint = "Koofr requires a generated App Password from Preferences -> Password (not your login password).",
        accentHex = 0xFF10B981
    ),
    FriendlyCloudPreset(
        id = "preset_terabox",
        label = "TeraBox",
        type = CloudSourceType.ALIST_OPENLIST,
        displayName = "TeraBox Music",
        baseUrl = "http://127.0.0.1:5244",
        rootPath = "/TeraBox",
        usernamePlaceholder = "Bridge username (optional)",
        secretLabel = "Password / Token",
        secretPlaceholder = "Bridge password or token",
        helperHint = "Connect TeraBox cleanly through an AList / WebDAV bridge running on your phone or home PC.",
        accentHex = 0xFF2563EB
    ),
    FriendlyCloudPreset(
        id = "preset_pcloud",
        label = "pCloud",
        type = CloudSourceType.PCLOUD,
        displayName = "pCloud Audio",
        baseUrl = "https://api.pcloud.com",
        rootPath = "/Music",
        usernamePlaceholder = "",
        secretLabel = "pCloud Auth Token",
        secretPlaceholder = "Paste your pCloud token",
        helperHint = "Use api.pcloud.com for US accounts or eapi.pcloud.com for European accounts."
    ),
    FriendlyCloudPreset(
        id = "preset_synology",
        label = "Synology / QNAP",
        type = CloudSourceType.SYNOLOGY_QNAP,
        displayName = "Home NAS",
        baseUrl = "https://nas.local:5006",
        rootPath = "/music",
        usernamePlaceholder = "NAS username",
        secretLabel = "NAS Password",
        secretPlaceholder = "Your DSM or QTS password",
        helperHint = "Enable WebDAV Server in your NAS Control Panel (HTTPS usually runs on port 5006)."
    )
)

private data class MediaServerCardSpec(
    val type: CloudSourceType,
    val shortTitle: String,
    val friendlyHint: String,
    val defaultUrl: String
)

private val MEDIA_SERVER_CARDS: List<MediaServerCardSpec> = listOf(
    MediaServerCardSpec(
        type = CloudSourceType.JELLYFIN,
        shortTitle = "Jellyfin",
        friendlyHint = "Server URL + login or API key",
        defaultUrl = "http://192.168.1.100:8096"
    ),
    MediaServerCardSpec(
        type = CloudSourceType.NAVIDROME_SUBSONIC,
        shortTitle = "Navidrome / Subsonic",
        friendlyHint = "Navidrome, Subsonic & Airsonic",
        defaultUrl = "http://192.168.1.100:4533"
    ),
    MediaServerCardSpec(
        type = CloudSourceType.PLEX,
        shortTitle = "Plex",
        friendlyHint = "Server URL + X-Plex-Token",
        defaultUrl = "http://192.168.1.100:32400"
    ),
    MediaServerCardSpec(
        type = CloudSourceType.EMBY,
        shortTitle = "Emby",
        friendlyHint = "Server URL + login or API key",
        defaultUrl = "http://192.168.1.100:8096"
    )
)

private data class CloudSourceFieldSpec(
    val showBaseUrl: Boolean,
    val baseUrlLabel: String,
    val baseUrlPlaceholder: String,
    val showRootField: Boolean,
    val rootLabel: String,
    val rootPlaceholder: String,
    val showUsername: Boolean,
    val usernameLabel: String,
    val usernamePlaceholder: String,
    val showSecret: Boolean,
    val secretLabel: String,
    val secretPlaceholder: String,
    val showExtraKey: Boolean,
    val extraKeyLabel: String,
    val extraKeyPlaceholder: String,
    val helperHint: String
)

private fun buildFieldSpecForSource(type: CloudSourceType): CloudSourceFieldSpec {
    return when (type) {
        CloudSourceType.WEBDAV -> CloudSourceFieldSpec(
            showBaseUrl = true,
            baseUrlLabel = "Server URL",
            baseUrlPlaceholder = "https://your-server.com/dav",
            showRootField = true,
            rootLabel = "Music Folder",
            rootPlaceholder = "/Music",
            showUsername = true,
            usernameLabel = "Username",
            usernamePlaceholder = "Username or email (optional)",
            showSecret = true,
            secretLabel = "Password / App Password",
            secretPlaceholder = "Password or app password",
            showExtraKey = false,
            extraKeyLabel = "",
            extraKeyPlaceholder = "",
            helperHint = "Works with standard WebDAV servers, Koofr, Box, and home NAS shares."
        )
        CloudSourceType.RCLONE_BRIDGE -> CloudSourceFieldSpec(
            showBaseUrl = true,
            baseUrlLabel = "Server URL",
            baseUrlPlaceholder = "http://127.0.0.1:8080",
            showRootField = true,
            rootLabel = "Music Folder",
            rootPlaceholder = "/",
            showUsername = true,
            usernameLabel = "Username (Optional)",
            usernamePlaceholder = "rclone user",
            showSecret = true,
            secretLabel = "Password (Optional)",
            secretPlaceholder = "rclone password",
            showExtraKey = false,
            extraKeyLabel = "",
            extraKeyPlaceholder = "",
            helperHint = "Run 'rclone serve webdav remote: --addr :8080' to stream any cloud remote."
        )
        CloudSourceType.GOOGLE_DRIVE -> CloudSourceFieldSpec(
            showBaseUrl = false,
            baseUrlLabel = "",
            baseUrlPlaceholder = "https://www.googleapis.com",
            showRootField = true,
            rootLabel = "Google Drive Folder Link",
            rootPlaceholder = "Paste any https://drive.google.com/drive/folders/... link",
            showUsername = false,
            usernameLabel = "",
            usernamePlaceholder = "",
            showSecret = true,
            secretLabel = "Private Access Token (Optional)",
            secretPlaceholder = "Leave blank for shared folders",
            showExtraKey = true,
            extraKeyLabel = "Google API Key (Optional)",
            extraKeyPlaceholder = "AIzaSy... (for nested subfolders)",
            helperHint = "Paste any Google Drive folder link — BOUNZE! extracts the folder ID automatically."
        )
        CloudSourceType.JELLYFIN -> CloudSourceFieldSpec(
            showBaseUrl = true,
            baseUrlLabel = "Server URL",
            baseUrlPlaceholder = "http://192.168.1.100:8096",
            showRootField = false,
            rootLabel = "",
            rootPlaceholder = "/",
            showUsername = true,
            usernameLabel = "Username",
            usernamePlaceholder = "Jellyfin username (blank if using API key)",
            showSecret = true,
            secretLabel = "Password or API Key",
            secretPlaceholder = "Password or Dashboard API key",
            showExtraKey = true,
            extraKeyLabel = "Direct API Key (Optional)",
            extraKeyPlaceholder = "Dashboard -> API Keys",
            helperHint = "Sign in with your Jellyfin username and password, or paste an API key from Dashboard -> API Keys."
        )
        CloudSourceType.EMBY -> CloudSourceFieldSpec(
            showBaseUrl = true,
            baseUrlLabel = "Server URL",
            baseUrlPlaceholder = "http://192.168.1.100:8096",
            showRootField = false,
            rootLabel = "",
            rootPlaceholder = "/",
            showUsername = true,
            usernameLabel = "Username",
            usernamePlaceholder = "Emby username (blank if using API key)",
            showSecret = true,
            secretLabel = "Password or API Key",
            secretPlaceholder = "Password or Emby API key",
            showExtraKey = true,
            extraKeyLabel = "Direct API Key (Optional)",
            extraKeyPlaceholder = "Emby Dashboard API key",
            helperHint = "Connect your Emby music library using your login or an API key from the Emby dashboard."
        )
        CloudSourceType.NAVIDROME_SUBSONIC -> CloudSourceFieldSpec(
            showBaseUrl = true,
            baseUrlLabel = "Server URL",
            baseUrlPlaceholder = "http://192.168.1.100:4533",
            showRootField = false,
            rootLabel = "",
            rootPlaceholder = "/",
            showUsername = true,
            usernameLabel = "Username",
            usernamePlaceholder = "Your Navidrome / Subsonic username",
            showSecret = true,
            secretLabel = "Password",
            secretPlaceholder = "Your account password",
            showExtraKey = false,
            extraKeyLabel = "",
            extraKeyPlaceholder = "",
            helperHint = "Compatible with Navidrome, Subsonic, Airsonic, Gonic, and LMS servers."
        )
        CloudSourceType.PLEX -> CloudSourceFieldSpec(
            showBaseUrl = true,
            baseUrlLabel = "Server URL",
            baseUrlPlaceholder = "http://192.168.1.100:32400",
            showRootField = false,
            rootLabel = "",
            rootPlaceholder = "/",
            showUsername = false,
            usernameLabel = "",
            usernamePlaceholder = "",
            showSecret = true,
            secretLabel = "X-Plex-Token",
            secretPlaceholder = "Paste your Plex token",
            showExtraKey = false,
            extraKeyLabel = "",
            extraKeyPlaceholder = "",
            helperHint = "Enter your Plex server URL (port 32400 by default) and your X-Plex-Token."
        )
        CloudSourceType.AUDIOBOOKSHELF -> CloudSourceFieldSpec(
            showBaseUrl = true,
            baseUrlLabel = "Server URL",
            baseUrlPlaceholder = "http://192.168.1.100:13378",
            showRootField = false,
            rootLabel = "",
            rootPlaceholder = "/",
            showUsername = false,
            usernameLabel = "",
            usernamePlaceholder = "",
            showSecret = true,
            secretLabel = "API Token",
            secretPlaceholder = "Copy from Settings -> Users",
            showExtraKey = false,
            extraKeyLabel = "",
            extraKeyPlaceholder = "",
            helperHint = "Find your API token in Audiobookshelf under Settings -> Users."
        )
        CloudSourceType.NEXTCLOUD -> CloudSourceFieldSpec(
            showBaseUrl = true,
            baseUrlLabel = "Server URL",
            baseUrlPlaceholder = "https://cloud.yourdomain.com",
            showRootField = true,
            rootLabel = "Music Folder",
            rootPlaceholder = "/Music",
            showUsername = true,
            usernameLabel = "Username",
            usernamePlaceholder = "Your Nextcloud / OwnCloud username",
            showSecret = true,
            secretLabel = "Password / App Password",
            secretPlaceholder = "xxxxx-xxxxx-xxxxx-xxxxx",
            showExtraKey = false,
            extraKeyLabel = "",
            extraKeyPlaceholder = "",
            helperHint = "Use an App Password from Settings -> Security so 2FA never blocks playback."
        )
        CloudSourceType.DROPBOX -> CloudSourceFieldSpec(
            showBaseUrl = false,
            baseUrlLabel = "",
            baseUrlPlaceholder = "https://api.dropboxapi.com",
            showRootField = true,
            rootLabel = "Music Folder",
            rootPlaceholder = "/Music (leave blank for all folders)",
            showUsername = false,
            usernameLabel = "",
            usernamePlaceholder = "",
            showSecret = true,
            secretLabel = "Dropbox Access Token",
            secretPlaceholder = "sl.B...",
            showExtraKey = false,
            extraKeyLabel = "",
            extraKeyPlaceholder = "",
            helperHint = "Paste your Dropbox access token and choose the folder containing your audio."
        )
        CloudSourceType.ONEDRIVE -> CloudSourceFieldSpec(
            showBaseUrl = false,
            baseUrlLabel = "",
            baseUrlPlaceholder = "https://graph.microsoft.com",
            showRootField = true,
            rootLabel = "Music Folder",
            rootPlaceholder = "/Music",
            showUsername = false,
            usernameLabel = "",
            usernamePlaceholder = "",
            showSecret = true,
            secretLabel = "Microsoft Access Token",
            secretPlaceholder = "EwAoA8l6...",
            showExtraKey = false,
            extraKeyLabel = "",
            extraKeyPlaceholder = "",
            helperHint = "Connect your OneDrive audio folder using a Microsoft Graph access token."
        )
        CloudSourceType.PCLOUD -> CloudSourceFieldSpec(
            showBaseUrl = true,
            baseUrlLabel = "Server URL (US or EU)",
            baseUrlPlaceholder = "https://api.pcloud.com or https://eapi.pcloud.com",
            showRootField = true,
            rootLabel = "Music Folder",
            rootPlaceholder = "/Music or 0",
            showUsername = false,
            usernameLabel = "",
            usernamePlaceholder = "",
            showSecret = true,
            secretLabel = "pCloud Auth Token",
            secretPlaceholder = "Paste your pCloud auth token",
            showExtraKey = false,
            extraKeyLabel = "",
            extraKeyPlaceholder = "",
            helperHint = "US accounts use api.pcloud.com; European accounts use eapi.pcloud.com."
        )
        CloudSourceType.S3_COMPATIBLE -> CloudSourceFieldSpec(
            showBaseUrl = true,
            baseUrlLabel = "Bucket URL",
            baseUrlPlaceholder = "https://bucket.s3.amazonaws.com",
            showRootField = true,
            rootLabel = "Folder Prefix (Optional)",
            rootPlaceholder = "music/",
            showUsername = true,
            usernameLabel = "Access Key ID (Private Bucket)",
            usernamePlaceholder = "Leave blank if public",
            showSecret = true,
            secretLabel = "Secret Access Key (Private Bucket)",
            secretPlaceholder = "Leave blank if public",
            showExtraKey = true,
            extraKeyLabel = "Region",
            extraKeyPlaceholder = "us-east-1 or auto",
            helperHint = "Works with AWS S3, Cloudflare R2, MinIO, and Backblaze B2."
        )
        CloudSourceType.HTTP_AUTOINDEX -> CloudSourceFieldSpec(
            showBaseUrl = true,
            baseUrlLabel = "Directory URL",
            baseUrlPlaceholder = "https://files.example.com/music/",
            showRootField = true,
            rootLabel = "Subfolder (Optional)",
            rootPlaceholder = "/",
            showUsername = true,
            usernameLabel = "Username (Optional)",
            usernamePlaceholder = "Basic auth user",
            showSecret = true,
            secretLabel = "Password (Optional)",
            secretPlaceholder = "Basic auth password",
            showExtraKey = false,
            extraKeyLabel = "",
            extraKeyPlaceholder = "",
            helperHint = "Streams directly from Nginx, Caddy, or Apache file listings."
        )
        CloudSourceType.ALIST_OPENLIST -> CloudSourceFieldSpec(
            showBaseUrl = true,
            baseUrlLabel = "Server URL",
            baseUrlPlaceholder = "http://192.168.1.100:5244",
            showRootField = true,
            rootLabel = "Mount Folder",
            rootPlaceholder = "/",
            showUsername = true,
            usernameLabel = "Username (Optional)",
            usernamePlaceholder = "admin",
            showSecret = true,
            secretLabel = "Password / Token",
            secretPlaceholder = "Password or AList token",
            showExtraKey = true,
            extraKeyLabel = "Locked Folder Password (Optional)",
            extraKeyPlaceholder = "Only if mount is password-protected",
            helperHint = "Connect AList / OpenList to stream TeraBox, Aliyun, 115, or multi-cloud mounts."
        )
        CloudSourceType.SYNOLOGY_QNAP -> CloudSourceFieldSpec(
            showBaseUrl = true,
            baseUrlLabel = "NAS URL",
            baseUrlPlaceholder = "https://nas.local:5006",
            showRootField = true,
            rootLabel = "Shared Music Folder",
            rootPlaceholder = "/music",
            showUsername = true,
            usernameLabel = "Username",
            usernamePlaceholder = "NAS username",
            showSecret = true,
            secretLabel = "Password",
            secretPlaceholder = "DSM / QTS password",
            showExtraKey = false,
            extraKeyLabel = "",
            extraKeyPlaceholder = "",
            helperHint = "Turn on WebDAV Server on your Synology or QNAP NAS, then enter its address and login."
        )
    }
}

private data class ExtractedDriveFolder(
    val folderId: String,
    val isRoot: Boolean,
    val isValid: Boolean
)

/**
 * Extracts a clean Google Drive folder ID from ANY full Google Drive share URL or raw ID.
 */
private fun extractFriendlyDriveFolderId(rawInput: String): ExtractedDriveFolder {
    val clean = rawInput.trim()
    if (clean.isBlank()) {
        return ExtractedDriveFolder(folderId = "", isRoot = false, isValid = false)
    }
    if (clean.equals("root", ignoreCase = true) || clean == "/") {
        return ExtractedDriveFolder(folderId = "root", isRoot = true, isValid = true)
    }
    val patterns = listOf(
        Regex("""drive\.google\.com/drive/(?:u/\d+/)?folders/([A-Za-z0-9_-]{10,})"""),
        Regex("""drive\.google\.com/(?:folderview|embeddedfolderview|open)\?[^#\s]*?id=([A-Za-z0-9_-]{10,})"""),
        Regex("""drive\.google\.com/file/d/([A-Za-z0-9_-]{10,})"""),
        Regex("""[?&]id=([A-Za-z0-9_-]{10,})""")
    )
    for (pattern in patterns) {
        val id = pattern.find(clean)?.groupValues?.getOrNull(1)
        if (!id.isNullOrBlank()) {
            return ExtractedDriveFolder(folderId = id, isRoot = false, isValid = true)
        }
    }
    val stripped = clean.trim('/').substringBefore('?').substringBefore('#')
    val looksLikeRawId = stripped.length >= 12 &&
        stripped.all { it.isLetterOrDigit() || it == '_' || it == '-' } &&
        !stripped.contains("http", ignoreCase = true)
    return ExtractedDriveFolder(
        folderId = if (looksLikeRawId) stripped else "",
        isRoot = false,
        isValid = looksLikeRawId
    )
}

private data class HumanDiagnosis(
    val isSuccess: Boolean,
    val headline: String,
    val suggestion: String
)

private fun diagnoseCloudConnection(
    type: CloudSourceType,
    result: CloudConnectionTestResult,
    telemetry: CloudProbeTelemetry?
): HumanDiagnosis {
    if (result.ok) {
        val itemsPart = if (result.trackPreviewCount > 0) {
            " · ${result.trackPreviewCount} items ready"
        } else {
            ""
        }
        val latencyPart = if (result.latencyMs > 0L) " in ${result.latencyMs}ms" else ""
        return HumanDiagnosis(
            isSuccess = true,
            headline = "Connected$latencyPart$itemsPart",
            suggestion = result.detailMessage.ifBlank { "Your ${type.displayName} source is online and ready to scan." }
        )
    }

    val raw = result.detailMessage.lowercase(Locale.ROOT)
    val code = telemetry?.httpStatusCode ?: 0
    return when {
        type == CloudSourceType.GOOGLE_DRIVE && (code == 401 || code == 403 || raw.contains("private") || raw.contains("auth")) ->
            HumanDiagnosis(
                isSuccess = false,
                headline = "This Google Drive folder is private",
                suggestion = "Open the folder in Google Drive -> Share -> change access to 'Anyone with the link', or add an API key / OAuth token under Private Access."
            )
        code == 401 || code == 403 || raw.contains("401") || raw.contains("403") || raw.contains("unauthorized") ->
            HumanDiagnosis(
                isSuccess = false,
                headline = "Sign-in was rejected",
                suggestion = if (type == CloudSourceType.NEXTCLOUD || type == CloudSourceType.WEBDAV) {
                    "Check your username and password. Nextcloud, OwnCloud, and Koofr require a generated App Password."
                } else {
                    "Check your username, password, or API token and try testing again."
                }
            )
        code == 404 || raw.contains("404") || raw.contains("not found") ->
            HumanDiagnosis(
                isSuccess = false,
                headline = "Folder or path not found",
                suggestion = "The server responded, but that folder path doesn't exist. Try setting Music Folder to '/' or check the folder capitalization."
            )
        code == 405 || raw.contains("405") ->
            HumanDiagnosis(
                isSuccess = false,
                headline = "WebDAV not enabled at this URL",
                suggestion = "Make sure your URL points to the WebDAV endpoint (for example ending in /dav or /remote.php/dav/files/username)."
            )
        raw.contains("ssl") || raw.contains("cert") || raw.contains("handshake") ->
            HumanDiagnosis(
                isSuccess = false,
                headline = "HTTPS certificate check failed",
                suggestion = "For a home LAN server without SSL, try 'http://' instead of 'https://', or verify the server's certificate."
            )
        raw.contains("unknownhost") || raw.contains("unable to resolve") || raw.contains("refused") || raw.contains("timeout") || raw.contains("timed out") ->
            HumanDiagnosis(
                isSuccess = false,
                headline = "Can't reach this server",
                suggestion = "Check your Wi-Fi connection, confirm the server is powered on, and verify the IP address and port."
            )
        else ->
            HumanDiagnosis(
                isSuccess = false,
                headline = "Connection didn't complete",
                suggestion = result.detailMessage.ifBlank { "Double-check your server URL and credentials, then test again." }
            )
    }
}

private fun contrastingOnColor(bg: Color): Color {
    return if (bg.luminance() > 0.44f) Color(0xFF0A0D12) else Color(0xFFF8FAFC)
}

private fun readableAccent(rawAccent: Color, isDarkTheme: Boolean): Color {
    return if (isDarkTheme) {
        if (rawAccent.luminance() < 0.24f) {
            Color(
                red = (rawAccent.red + 0.34f).coerceAtMost(1f),
                green = (rawAccent.green + 0.34f).coerceAtMost(1f),
                blue = (rawAccent.blue + 0.34f).coerceAtMost(1f),
                alpha = 1f
            )
        } else {
            rawAccent
        }
    } else {
        if (rawAccent.luminance() > 0.62f) {
            Color(
                red = (rawAccent.red * 0.62f).coerceIn(0f, 1f),
                green = (rawAccent.green * 0.62f).coerceIn(0f, 1f),
                blue = (rawAccent.blue * 0.62f).coerceIn(0f, 1f),
                alpha = 1f
            )
        } else {
            rawAccent
        }
    }
}

private fun formatRelativeSyncTime(timestampMs: Long): String {
    if (timestampMs <= 0L) return "Not scanned"
    val diffSec = ((System.currentTimeMillis() - timestampMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "Synced just now"
        diffSec < 3600L -> "Synced ${diffSec / 60L}m ago"
        diffSec < 86_400L -> "Synced ${diffSec / 3600L}h ago"
        else -> "Synced ${diffSec / 86_400L}d ago"
    }
}

// =============================================================================
// PUBLIC ENTRYPOINT COMPOSABLE
// =============================================================================

/**
 * Interactive Universal Cloud & Self-Hosted Media Sources Studio for BOUNZE!.
 * Connects, probes, indexes, searches, groups, and streams audio across all 16
 * cloud storage, self-hosted media server, NAS, object storage, and local bridge protocols.
 */
@Composable
fun BounzeUniversalCloudSourcesPanel(
    onPlayCloudTrack: (title: String, artist: String, album: String, streamUrl: String, coverUrl: String?) -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val clipboard = LocalClipboardManager.current
    val tokens = LocalOrngTokens.current
    val scope = rememberCoroutineScope()

    val profiles by BounzeUniversalCloudMediaSourcesEngine.profilesFlow.collectAsState()
    val tracksBySource by BounzeUniversalCloudMediaSourcesEngine.tracksBySourceFlow.collectAsState()
    val scanProgressBySource by BounzeUniversalCloudMediaSourcesEngine.scanProgressFlow.collectAsState()
    val telemetryBySource by BounzeUniversalCloudMediaSourcesEngine.probeTelemetryFlow.collectAsState()

    LaunchedEffect(Unit) {
        BounzeUniversalCloudMediaSourcesEngine.hydrate(context)
    }

    // Navigation & filter state
    var activeTab by remember { mutableStateOf(CloudStudioTab.SOURCES) }
    var categoryFilter by remember { mutableStateOf(CloudCategoryFilter.ALL) }
    var showAllProtocols by remember { mutableStateOf(false) }

    // Google Drive Quick Connect state
    val existingDriveProfile = remember(profiles) {
        profiles.firstOrNull { it.type == CloudSourceType.GOOGLE_DRIVE }
    }
    var driveNameInput by remember(existingDriveProfile?.id) {
        mutableStateOf(existingDriveProfile?.displayName ?: "My Google Drive Music")
    }
    var driveLinkInput by remember(existingDriveProfile?.id) {
        mutableStateOf(existingDriveProfile?.rootPathOrFolderId?.takeIf { it != "root" && it != "/" }.orEmpty())
    }
    var drivePrivateToken by remember(existingDriveProfile?.id) {
        mutableStateOf(existingDriveProfile?.secretOrToken.orEmpty())
    }
    var driveApiKey by remember(existingDriveProfile?.id) {
        mutableStateOf(existingDriveProfile?.extraApiKey.orEmpty())
    }
    var showDrivePrivateOptions by remember { mutableStateOf(false) }
    var showDriveWebPicker by remember { mutableStateOf(false) }
    var isDriveBusy by remember { mutableStateOf(false) }
    var driveDiagnosis by remember { mutableStateOf<HumanDiagnosis?>(null) }

    // Dynamic editor form state for WebDAV / Media Servers / All 16 sources
    var editingProfileId by remember { mutableStateOf<String?>(null) }
    var selectedType by remember { mutableStateOf(CloudSourceType.WEBDAV) }
    var activeFriendlyPresetId by remember { mutableStateOf<String?>("preset_webdav") }
    var customHelperHint by remember { mutableStateOf<String?>(null) }
    var displayName by remember { mutableStateOf("WebDAV Music") }
    var baseUrl by remember { mutableStateOf("https://your-server.com/dav") }
    var username by remember { mutableStateOf("") }
    var secretOrToken by remember { mutableStateOf("") }
    var rootPathOrFolderId by remember { mutableStateOf("/Music") }
    var extraApiKey by remember { mutableStateOf("") }
    var revealSecret by remember { mutableStateOf(false) }

    // Probe & action loading state
    var isTestingDraft by remember { mutableStateOf(false) }
    var isSavingAndScanning by remember { mutableStateOf(false) }
    var draftTestResult by remember { mutableStateOf<CloudConnectionTestResult?>(null) }
    var testingProfileId by remember { mutableStateOf<String?>(null) }
    var confirmingDeleteId by remember { mutableStateOf<String?>(null) }
    var resolvingTrackId by remember { mutableStateOf<String?>(null) }
    var isBatchScanningAll by remember { mutableStateOf(false) }

    // Cloud audio library browser state
    var librarySourceFilterId by remember { mutableStateOf<String?>(null) }
    var libraryViewMode by remember { mutableStateOf(CloudLibraryViewMode.TRACKS) }
    var searchQuery by remember { mutableStateOf("") }
    var codecFilter by remember { mutableStateOf("ALL") }
    var sortMode by remember { mutableStateOf(CloudTrackSortMode.TRACK_ORDER) }
    var visibleTrackLimit by remember { mutableIntStateOf(40) }
    var expandedAlbumKey by remember { mutableStateOf<String?>(null) }

    fun triggerHaptic(strong: Boolean = false) {
        view.performHapticFeedback(
            if (strong) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.CLOCK_TICK
        )
    }

    fun selectSourceTypeForNewDraft(type: CloudSourceType) {
        editingProfileId = null
        activeFriendlyPresetId = null
        customHelperHint = null
        selectedType = type
        displayName = type.displayName
        baseUrl = type.defaultEndpointSuggestion
        rootPathOrFolderId = type.defaultRootSuggestion
        username = ""
        secretOrToken = ""
        extraApiKey = ""
        draftTestResult = null
    }

    fun loadProfileIntoForm(profile: CloudSourceProfile) {
        editingProfileId = profile.id
        activeFriendlyPresetId = null
        customHelperHint = null
        selectedType = profile.type
        displayName = profile.displayName
        baseUrl = profile.baseUrl.ifBlank { profile.type.defaultEndpointSuggestion }
        username = profile.username
        secretOrToken = profile.secretOrToken
        rootPathOrFolderId = profile.rootPathOrFolderId
        extraApiKey = profile.extraApiKey
        draftTestResult = null
        activeTab = CloudStudioTab.SOURCES
    }

    fun applyFriendlyPreset(preset: FriendlyCloudPreset) {
        editingProfileId = null
        activeFriendlyPresetId = preset.id
        customHelperHint = preset.helperHint
        selectedType = preset.type
        displayName = preset.displayName
        baseUrl = preset.baseUrl
        rootPathOrFolderId = preset.rootPath
        username = ""
        secretOrToken = ""
        extraApiKey = ""
        draftTestResult = null
    }

    fun buildCurrentDraftProfile(): CloudSourceProfile {
        val id = editingProfileId ?: BounzeUniversalCloudMediaSourcesEngine.generateProfileId(selectedType)
        val normalizedRoot = if (selectedType == CloudSourceType.GOOGLE_DRIVE) {
            val extracted = extractFriendlyDriveFolderId(rootPathOrFolderId)
            if (extracted.isValid) extracted.folderId else rootPathOrFolderId.trim().ifBlank { "root" }
        } else {
            rootPathOrFolderId.trim().ifBlank { selectedType.defaultRootSuggestion }
        }
        return CloudSourceProfile(
            id = id,
            type = selectedType,
            displayName = displayName.trim().ifBlank { selectedType.displayName },
            baseUrl = baseUrl.trim(),
            username = username.trim(),
            secretOrToken = secretOrToken.trim(),
            rootPathOrFolderId = normalizedRoot,
            extraApiKey = extraApiKey.trim()
        )
    }

    fun playResolvedCloudTrack(track: CloudAudioTrack) {
        val ownerProfile = profiles.firstOrNull { it.id == track.sourceId }
            ?: buildCurrentDraftProfile()
        resolvingTrackId = track.id
        scope.launch {
            val playableUrl = runCatching {
                BounzeUniversalCloudMediaSourcesEngine.resolvePlayableStreamUrl(ownerProfile, track)
            }.getOrDefault(track.streamUrl)
            resolvingTrackId = null
            if (!playableUrl.startsWith("http://", ignoreCase = true) &&
                !playableUrl.startsWith("https://", ignoreCase = true)
            ) {
                onShowToast("Stream link unavailable for ${track.title}")
                return@launch
            }
            onPlayCloudTrack(
                track.title,
                track.displayArtist,
                track.displayAlbum,
                playableUrl,
                track.coverUrl
            )
        }
    }

    // Embedded 1-Tap Google Drive Sign-In & Folder Picker WebView Dialog
    if (showDriveWebPicker) {
        GoogleDriveFolderPickerDialog(
            onFolderPicked = { folderId, folderTitle ->
                showDriveWebPicker = false
                driveLinkInput = "https://drive.google.com/drive/folders/$folderId"
                if (folderTitle.isNotBlank() && driveNameInput == "My Google Drive Music") {
                    driveNameInput = folderTitle
                }
                driveDiagnosis = HumanDiagnosis(
                    isSuccess = true,
                    headline = "Folder selected",
                    suggestion = "Ready to scan. Tap 'Test & Scan Audio' below to load your tracks."
                )
                onShowToast("Google Drive folder selected")
            },
            onDismiss = { showDriveWebPicker = false }
        )
    }

    val allIndexedTracks = remember(tracksBySource) {
        tracksBySource.values.flatten()
    }
    val totalIndexedCount = allIndexedTracks.size
    val totalLosslessCount = remember(allIndexedTracks) {
        allIndexedTracks.count { it.isLossless }
    }
    val anyScanningActive = remember(scanProgressBySource) {
        scanProgressBySource.values.any { it.isScanning }
    }
    val selectedTypeAccent = readableAccent(Color(selectedType.accentHex), tokens.palette.isDark)

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        // 1. HARDWARE STATUS CONSOLE (CLEAN, ZERO AI SLOP)
        CloudStudioHardwareHeader(
            savedProfileCount = profiles.size,
            indexedTrackCount = totalIndexedCount,
            losslessTrackCount = totalLosslessCount,
            isScanningAny = anyScanningActive || isBatchScanningAll
        )

        // 2. WORKSPACE SEGMENTED NAVIGATION BAR
        CloudStudioWorkspaceBar(
            activeTab = activeTab,
            savedCount = profiles.size,
            trackCount = totalIndexedCount,
            probeCount = telemetryBySource.size,
            onSelectTab = { tab ->
                triggerHaptic()
                activeTab = tab
            }
        )

        when (activeTab) {
            CloudStudioTab.SOURCES -> {
                // 3. GOOGLE DRIVE QUICK CONNECT GUIDED CARD (TOP PRIORITY)
                val existingDriveTrackCount = existingDriveProfile?.let { p ->
                    tracksBySource[p.id]?.size ?: p.lastTrackCount
                } ?: 0

                GoogleDriveQuickConnectCard(
                    existingProfile = existingDriveProfile,
                    existingTrackCount = existingDriveTrackCount,
                    folderNameInput = driveNameInput,
                    folderLinkInput = driveLinkInput,
                    privateTokenInput = drivePrivateToken,
                    apiKeyInput = driveApiKey,
                    showPrivateOptions = showDrivePrivateOptions,
                    isBusy = isDriveBusy,
                    diagnosis = driveDiagnosis,
                    onFolderNameChange = { driveNameInput = it },
                    onFolderLinkChange = {
                        driveLinkInput = it
                        driveDiagnosis = null
                    },
                    onPrivateTokenChange = { drivePrivateToken = it },
                    onApiKeyChange = { driveApiKey = it },
                    onTogglePrivateOptions = {
                        triggerHaptic()
                        showDrivePrivateOptions = !showDrivePrivateOptions
                    },
                    onPasteLink = {
                        triggerHaptic()
                        val clip = clipboard.getText()?.text?.trim().orEmpty()
                        if (clip.isBlank()) {
                            onShowToast("Clipboard is empty — copy a Google Drive folder link first")
                        } else {
                            driveLinkInput = clip
                            driveDiagnosis = null
                            val parsed = extractFriendlyDriveFolderId(clip)
                            onShowToast(
                                if (parsed.isValid) "Folder ID detected automatically"
                                else "Pasted link — make sure it's a Google Drive folder URL"
                            )
                        }
                    },
                    onOpenDrivePicker = {
                        triggerHaptic()
                        showDriveWebPicker = true
                    },
                    onBrowseDriveTracks = {
                        existingDriveProfile?.let { p ->
                            triggerHaptic()
                            librarySourceFilterId = p.id
                            visibleTrackLimit = 40
                            activeTab = CloudStudioTab.LIBRARY
                        }
                    },
                    onTestAndScan = {
                        triggerHaptic(strong = true)
                        val extracted = extractFriendlyDriveFolderId(driveLinkInput)
                        val hasCredentials = drivePrivateToken.isNotBlank() || driveApiKey.isNotBlank()
                        if (!extracted.isValid && !hasCredentials) {
                            driveDiagnosis = HumanDiagnosis(
                                isSuccess = false,
                                headline = "Paste a Google Drive folder link first",
                                suggestion = "Open Google Drive, tap 'Copy link' on your music folder, then tap Paste above — or tap 'Sign in & Pick Folder'."
                            )
                            return@GoogleDriveQuickConnectCard
                        }
                        val profileId = existingDriveProfile?.id
                            ?: BounzeUniversalCloudMediaSourcesEngine.generateProfileId(CloudSourceType.GOOGLE_DRIVE)
                        val cleanFolderId = if (extracted.isValid) extracted.folderId else "root"
                        val driveProfile = CloudSourceProfile(
                            id = profileId,
                            type = CloudSourceType.GOOGLE_DRIVE,
                            displayName = driveNameInput.trim().ifBlank { "Google Drive Music" },
                            baseUrl = "https://www.googleapis.com",
                            secretOrToken = drivePrivateToken.trim(),
                            rootPathOrFolderId = cleanFolderId,
                            extraApiKey = driveApiKey.trim()
                        )
                        isDriveBusy = true
                        driveDiagnosis = null
                        scope.launch {
                            BounzeUniversalCloudMediaSourcesEngine.upsertProfile(context, driveProfile)
                            val probe = BounzeUniversalCloudMediaSourcesEngine.testConnection(driveProfile)
                            val tele = telemetryBySource[driveProfile.id]
                            if (!probe.ok) {
                                isDriveBusy = false
                                driveDiagnosis = diagnoseCloudConnection(CloudSourceType.GOOGLE_DRIVE, probe, tele)
                                onShowToast(driveDiagnosis?.headline ?: "Google Drive check failed")
                                return@launch
                            }
                            val scanRes = BounzeUniversalCloudMediaSourcesEngine.scanSourceTracks(context, driveProfile)
                            isDriveBusy = false
                            scanRes.fold(
                                onSuccess = { tracks ->
                                    driveDiagnosis = HumanDiagnosis(
                                        isSuccess = true,
                                        headline = if (tracks.isNotEmpty()) {
                                            "Ready — ${tracks.size} audio tracks found"
                                        } else {
                                            "Folder connected, but no audio files found yet"
                                        },
                                        suggestion = if (tracks.isNotEmpty()) {
                                            "Tap any track in Library to stream directly from Google Drive."
                                        } else {
                                            "Make sure this folder contains MP3, FLAC, WAV, M4A, or OGG files."
                                        }
                                    )
                                    onShowToast(
                                        if (tracks.isNotEmpty()) "Google Drive: ${tracks.size} tracks ready"
                                        else "Connected to folder, 0 audio files found"
                                    )
                                    if (tracks.isNotEmpty()) {
                                        librarySourceFilterId = driveProfile.id
                                        visibleTrackLimit = 40
                                        activeTab = CloudStudioTab.LIBRARY
                                    }
                                },
                                onFailure = { err ->
                                    driveDiagnosis = HumanDiagnosis(
                                        isSuccess = false,
                                        headline = "Couldn't finish scanning folder",
                                        suggestion = err.message ?: "Verify the folder is shared and try again."
                                    )
                                    onShowToast(err.message ?: "Scan failed")
                                }
                            )
                        }
                    }
                )

                // 4. SAVED CONNECTIONS DECK
                if (profiles.isNotEmpty()) {
                    SavedConnectionsDeck(
                        profiles = profiles,
                        tracksBySource = tracksBySource,
                        scanProgressBySource = scanProgressBySource,
                        telemetryBySource = telemetryBySource,
                        testingProfileId = testingProfileId,
                        confirmingDeleteId = confirmingDeleteId,
                        editingProfileId = editingProfileId,
                        onScanProfile = { profile ->
                            triggerHaptic()
                            scope.launch {
                                val res = BounzeUniversalCloudMediaSourcesEngine.scanSourceTracks(context, profile)
                                res.fold(
                                    onSuccess = { list ->
                                        onShowToast("${profile.displayName}: ${list.size} tracks indexed")
                                        if (list.isNotEmpty()) {
                                            librarySourceFilterId = profile.id
                                        }
                                    },
                                    onFailure = { err ->
                                        onShowToast("${profile.displayName}: ${err.message ?: "Scan failed"}")
                                    }
                                )
                            }
                        },
                        onTestProfile = { profile ->
                            triggerHaptic()
                            testingProfileId = profile.id
                            scope.launch {
                                val res = BounzeUniversalCloudMediaSourcesEngine.testConnection(profile)
                                testingProfileId = null
                                draftTestResult = res
                                val diag = diagnoseCloudConnection(profile.type, res, telemetryBySource[profile.id])
                                onShowToast("${profile.displayName}: ${diag.headline}")
                            }
                        },
                        onBrowseProfile = { profile ->
                            triggerHaptic()
                            librarySourceFilterId = profile.id
                            visibleTrackLimit = 40
                            expandedAlbumKey = null
                            activeTab = CloudStudioTab.LIBRARY
                        },
                        onEditProfile = { profile ->
                            triggerHaptic()
                            loadProfileIntoForm(profile)
                        },
                        onRequestDelete = { profileId ->
                            triggerHaptic()
                            confirmingDeleteId = if (confirmingDeleteId == profileId) null else profileId
                        },
                        onConfirmDelete = { profile ->
                            triggerHaptic(strong = true)
                            BounzeUniversalCloudMediaSourcesEngine.deleteProfile(context, profile.id)
                            if (editingProfileId == profile.id) editingProfileId = null
                            if (librarySourceFilterId == profile.id) librarySourceFilterId = null
                            confirmingDeleteId = null
                            onShowToast("Removed ${profile.displayName}")
                        }
                    )
                }

                // 5. MEDIA SERVERS QUICK CARDS (JELLYFIN / NAVIDROME / SUBSONIC / PLEX / EMBY)
                MediaServersQuickGrid(
                    profiles = profiles,
                    tracksBySource = tracksBySource,
                    scanProgressBySource = scanProgressBySource,
                    selectedType = selectedType,
                    onSelectServer = { card ->
                        triggerHaptic()
                        val existing = profiles.firstOrNull { it.type == card.type }
                        if (existing != null) {
                            loadProfileIntoForm(existing)
                        } else {
                            selectSourceTypeForNewDraft(card.type)
                            displayName = card.shortTitle
                            baseUrl = card.defaultUrl
                        }
                    }
                )

                // 6. CLOUD STORAGE & WEBDAV SETUP FORM WITH FRIENDLY PRESETS
                CloudDynamicConnectionFormCard(
                    editingProfileId = editingProfileId,
                    selectedType = selectedType,
                    activeFriendlyPresetId = activeFriendlyPresetId,
                    customHelperHint = customHelperHint,
                    displayName = displayName,
                    baseUrl = baseUrl,
                    username = username,
                    secretOrToken = secretOrToken,
                    rootPathOrFolderId = rootPathOrFolderId,
                    extraApiKey = extraApiKey,
                    revealSecret = revealSecret,
                    isTesting = isTestingDraft,
                    isSavingAndScanning = isSavingAndScanning,
                    onDisplayNameChange = { displayName = it },
                    onBaseUrlChange = { baseUrl = it },
                    onUsernameChange = { username = it },
                    onSecretChange = { secretOrToken = it },
                    onRootChange = { rootPathOrFolderId = it },
                    onExtraKeyChange = { extraApiKey = it },
                    onToggleRevealSecret = {
                        triggerHaptic()
                        revealSecret = !revealSecret
                    },
                    onApplyFriendlyPreset = { preset ->
                        triggerHaptic()
                        applyFriendlyPreset(preset)
                        onShowToast("${preset.label} preset loaded")
                    },
                    onTestDraft = {
                        triggerHaptic()
                        val draft = buildCurrentDraftProfile()
                        if (!draft.isConfigured) {
                            onShowToast("Enter your ${draft.type.displayName} server URL or token first")
                            return@CloudDynamicConnectionFormCard
                        }
                        isTestingDraft = true
                        scope.launch {
                            val res = BounzeUniversalCloudMediaSourcesEngine.testConnection(draft)
                            draftTestResult = res
                            isTestingDraft = false
                            val diag = diagnoseCloudConnection(draft.type, res, telemetryBySource[draft.id])
                            onShowToast(diag.headline)
                        }
                    },
                    onSaveOnly = {
                        triggerHaptic()
                        val draft = buildCurrentDraftProfile()
                        if (!draft.isConfigured) {
                            onShowToast("Enter a valid ${draft.type.displayName} URL or token first")
                            return@CloudDynamicConnectionFormCard
                        }
                        BounzeUniversalCloudMediaSourcesEngine.upsertProfile(context, draft)
                        editingProfileId = draft.id
                        onShowToast("Saved ${draft.displayName}")
                    },
                    onSaveAndScan = {
                        triggerHaptic(strong = true)
                        val draft = buildCurrentDraftProfile()
                        if (!draft.isConfigured) {
                            onShowToast("Enter a valid ${draft.type.displayName} URL or token first")
                            return@CloudDynamicConnectionFormCard
                        }
                        isSavingAndScanning = true
                        scope.launch {
                            BounzeUniversalCloudMediaSourcesEngine.upsertProfile(context, draft)
                            editingProfileId = draft.id
                            val probe = BounzeUniversalCloudMediaSourcesEngine.testConnection(draft)
                            draftTestResult = probe
                            val scanRes = BounzeUniversalCloudMediaSourcesEngine.scanSourceTracks(context, draft)
                            isSavingAndScanning = false
                            scanRes.fold(
                                onSuccess = { list ->
                                    onShowToast("${draft.displayName}: ${list.size} tracks ready")
                                    if (list.isNotEmpty()) {
                                        librarySourceFilterId = draft.id
                                        visibleTrackLimit = 40
                                        activeTab = CloudStudioTab.LIBRARY
                                    }
                                },
                                onFailure = { err ->
                                    onShowToast(err.message ?: "Scan failed")
                                }
                            )
                        }
                    },
                    onResetForm = {
                        triggerHaptic()
                        selectSourceTypeForNewDraft(selectedType)
                    }
                )

                // 7. HUMAN-READABLE CONNECTION DIAGNOSIS CARD
                val activeProbeTelemetry = editingProfileId?.let { telemetryBySource[it] }
                if (draftTestResult != null) {
                    HumanFriendlyDiagnosisCard(
                        type = selectedType,
                        testResult = draftTestResult!!,
                        telemetry = activeProbeTelemetry,
                        accentColor = selectedTypeAccent
                    )
                }

                // 8. EXPANDABLE FULL 16-PROTOCOL DIRECTORY (FOR DROPBOX, ONEDRIVE, S3, RCLONE, HTTP, ETC.)
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(tokens.palette.surface)
                        .border(1.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                        .padding(13.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                triggerHaptic()
                                showAllProtocols = !showAllProtocols
                            }
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "All 16 Cloud & Server Protocols",
                                color = tokens.palette.ink,
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Dropbox, OneDrive, S3/R2, rclone, Audiobookshelf, HTTP index & more",
                                color = tokens.palette.inkMuted,
                                fontFamily = tokens.bodyFont,
                                fontSize = 11.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(tokens.palette.surface2)
                        ) {
                            Icon(
                                imageVector = if (showAllProtocols) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (showAllProtocols) "Collapse" else "Expand",
                                tint = tokens.palette.inkMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    AnimatedVisibility(visible = showAllProtocols) {
                        CloudSourcePickerSection(
                            categoryFilter = categoryFilter,
                            selectedType = selectedType,
                            profiles = profiles,
                            onSelectCategory = { cat ->
                                triggerHaptic()
                                categoryFilter = cat
                            },
                            onSelectType = { type ->
                                triggerHaptic()
                                selectSourceTypeForNewDraft(type)
                                onShowToast("Selected ${type.displayName}")
                            }
                        )
                    }
                }
            }

            CloudStudioTab.LIBRARY -> {
                CloudAudioLibraryBrowserSection(
                    profiles = profiles,
                    tracksBySource = tracksBySource,
                    scanProgressBySource = scanProgressBySource,
                    selectedSourceFilterId = librarySourceFilterId,
                    viewMode = libraryViewMode,
                    searchQuery = searchQuery,
                    codecFilter = codecFilter,
                    sortMode = sortMode,
                    visibleLimit = visibleTrackLimit,
                    expandedAlbumKey = expandedAlbumKey,
                    resolvingTrackId = resolvingTrackId,
                    onSelectSourceFilter = { id ->
                        triggerHaptic()
                        librarySourceFilterId = id
                        visibleTrackLimit = 40
                        expandedAlbumKey = null
                    },
                    onSelectViewMode = { mode ->
                        triggerHaptic()
                        libraryViewMode = mode
                    },
                    onSearchQueryChange = { q ->
                        searchQuery = q
                        visibleTrackLimit = 40
                    },
                    onSelectCodecFilter = { codec ->
                        triggerHaptic()
                        codecFilter = codec
                        visibleTrackLimit = 40
                    },
                    onCycleSortMode = {
                        triggerHaptic()
                        val modes = CloudTrackSortMode.entries
                        sortMode = modes[(modes.indexOf(sortMode) + 1) % modes.size]
                    },
                    onExpandAlbum = { key ->
                        triggerHaptic()
                        expandedAlbumKey = if (expandedAlbumKey == key) null else key
                    },
                    onLoadMoreTracks = {
                        triggerHaptic()
                        visibleTrackLimit += 40
                    },
                    onRescanActiveSource = {
                        triggerHaptic()
                        val targetProfiles = if (librarySourceFilterId != null) {
                            profiles.filter { it.id == librarySourceFilterId }
                        } else {
                            profiles
                        }
                        if (targetProfiles.isEmpty()) {
                            activeTab = CloudStudioTab.SOURCES
                            onShowToast("Add a cloud or NAS source first")
                            return@CloudAudioLibraryBrowserSection
                        }
                        scope.launch {
                            var totalFound = 0
                            for (p in targetProfiles) {
                                val res = BounzeUniversalCloudMediaSourcesEngine.scanSourceTracks(context, p)
                                totalFound += res.getOrDefault(emptyList()).size
                            }
                            onShowToast("Library refreshed: $totalFound tracks")
                        }
                    },
                    onPlayTrack = { track ->
                        triggerHaptic()
                        playResolvedCloudTrack(track)
                    },
                    onJumpToConnect = {
                        triggerHaptic()
                        activeTab = CloudStudioTab.SOURCES
                    }
                )
            }

            CloudStudioTab.HEALTH -> {
                CloudTelemetryAndDiagnosticsTab(
                    profiles = profiles,
                    tracksBySource = tracksBySource,
                    telemetryBySource = telemetryBySource,
                    scanProgressBySource = scanProgressBySource,
                    isBatchScanning = isBatchScanningAll,
                    onProbeAll = {
                        triggerHaptic()
                        if (profiles.isEmpty()) {
                            onShowToast("No saved sources to test")
                            return@CloudTelemetryAndDiagnosticsTab
                        }
                        scope.launch {
                            var okCount = 0
                            for (p in profiles) {
                                val r = BounzeUniversalCloudMediaSourcesEngine.testConnection(p)
                                if (r.ok) okCount++
                            }
                            onShowToast("Tested ${profiles.size} sources · $okCount online")
                        }
                    },
                    onScanAll = {
                        triggerHaptic(strong = true)
                        if (profiles.isEmpty()) {
                            onShowToast("No saved sources to scan")
                            return@CloudTelemetryAndDiagnosticsTab
                        }
                        isBatchScanningAll = true
                        scope.launch {
                            var grandTotal = 0
                            for (p in profiles) {
                                val r = BounzeUniversalCloudMediaSourcesEngine.scanSourceTracks(context, p)
                                grandTotal += r.getOrDefault(emptyList()).size
                            }
                            isBatchScanningAll = false
                            onShowToast("Scanned $grandTotal tracks across ${profiles.size} sources")
                        }
                    },
                    onProbeSingle = { profile ->
                        triggerHaptic()
                        scope.launch {
                            val r = BounzeUniversalCloudMediaSourcesEngine.testConnection(profile)
                            val diag = diagnoseCloudConnection(profile.type, r, telemetryBySource[profile.id])
                            onShowToast("${profile.displayName}: ${diag.headline}")
                        }
                    }
                )
            }
        }
    }
}

// =============================================================================
// 1. CLEAN HARDWARE STATUS CONSOLE
// =============================================================================

@Composable
private fun CloudStudioHardwareHeader(
    savedProfileCount: Int,
    indexedTrackCount: Int,
    losslessTrackCount: Int,
    isScanningAny: Boolean
) {
    val tokens = LocalOrngTokens.current
    val losslessPct = if (indexedTrackCount > 0) {
        ((losslessTrackCount * 100f) / indexedTrackCount).toInt()
    } else {
        0
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.palette.surface)
            .border(1.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tokens.palette.accent)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Cloud,
                    contentDescription = null,
                    tint = contrastingOnColor(tokens.palette.accent),
                    modifier = Modifier.size(19.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = "Cloud & Media Servers",
                    color = tokens.palette.ink,
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 15.5.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Google Drive, WebDAV, NAS, Jellyfin, Navidrome & Plex",
                    color = tokens.palette.inkMuted,
                    fontFamily = tokens.bodyFont,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isScanningAny) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(tokens.palette.accent)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    CircularProgressIndicator(
                        color = contrastingOnColor(tokens.palette.accent),
                        strokeWidth = 1.6.dp,
                        modifier = Modifier.size(10.dp)
                    )
                    Text(
                        text = "Scanning",
                        color = contrastingOnColor(tokens.palette.accent),
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            HeroMetricCell(
                label = "CONNECTED",
                value = "$savedProfileCount",
                accent = tokens.palette.ink,
                modifier = Modifier.weight(1f)
            )
            HeroMetricCell(
                label = "TRACKS",
                value = "$indexedTrackCount",
                accent = tokens.palette.accent,
                modifier = Modifier.weight(1f)
            )
            HeroMetricCell(
                label = "LOSSLESS",
                value = if (indexedTrackCount > 0) "$losslessPct%" else "--",
                accent = Color(0xFF22C55E),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun HeroMetricCell(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val resolvedAccent = if (accent == tokens.palette.ink) accent else readableAccent(accent, tokens.palette.isDark)
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(tokens.palette.surface2)
            .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            color = tokens.palette.inkMuted,
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            color = resolvedAccent,
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.Black,
            fontSize = 14.5.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// =============================================================================
// 2. WORKSPACE SEGMENTED NAVIGATION BAR
// =============================================================================

@Composable
private fun CloudStudioWorkspaceBar(
    activeTab: CloudStudioTab,
    savedCount: Int,
    trackCount: Int,
    probeCount: Int,
    onSelectTab: (CloudStudioTab) -> Unit
) {
    val tokens = LocalOrngTokens.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.palette.surface2)
            .border(1.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
            .padding(4.dp)
    ) {
        CloudStudioTab.entries.forEach { tab ->
            val selected = tab == activeTab
            val badgeText = when (tab) {
                CloudStudioTab.SOURCES -> "$savedCount"
                CloudStudioTab.LIBRARY -> "$trackCount"
                CloudStudioTab.HEALTH -> "$probeCount"
            }
            val bg by animateColorAsState(
                targetValue = if (selected) tokens.palette.accent else Color.Transparent,
                label = "cloud_tab_bg"
            )
            val fg = if (selected) contrastingOnColor(tokens.palette.accent) else tokens.palette.ink
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(bg)
                    .clickable { onSelectTab(tab) }
                    .padding(vertical = 8.dp, horizontal = 6.dp)
            ) {
                Text(
                    text = tab.label,
                    color = fg,
                    fontFamily = tokens.bodyFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(5.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (selected) fg.copy(alpha = 0.16f) else tokens.palette.surface)
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = badgeText,
                        color = if (selected) fg else tokens.palette.inkMuted,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// =============================================================================
// 3. GOOGLE DRIVE QUICK CONNECT GUIDED CARD
// =============================================================================

@Composable
private fun GoogleDriveQuickConnectCard(
    existingProfile: CloudSourceProfile?,
    existingTrackCount: Int,
    folderNameInput: String,
    folderLinkInput: String,
    privateTokenInput: String,
    apiKeyInput: String,
    showPrivateOptions: Boolean,
    isBusy: Boolean,
    diagnosis: HumanDiagnosis?,
    onFolderNameChange: (String) -> Unit,
    onFolderLinkChange: (String) -> Unit,
    onPrivateTokenChange: (String) -> Unit,
    onApiKeyChange: (String) -> Unit,
    onTogglePrivateOptions: () -> Unit,
    onPasteLink: () -> Unit,
    onOpenDrivePicker: () -> Unit,
    onBrowseDriveTracks: () -> Unit,
    onTestAndScan: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val driveAccent = readableAccent(Color(0xFF34A853), tokens.palette.isDark)
    val parsedFolder = remember(folderLinkInput) { extractFriendlyDriveFolderId(folderLinkInput) }

    Column(
        verticalArrangement = Arrangement.spacedBy(11.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.palette.surface)
            .border(1.4.dp, driveAccent.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        // Header row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(driveAccent.copy(alpha = 0.14f))
                    .border(1.dp, driveAccent.copy(alpha = 0.5f), RoundedCornerShape(11.dp))
            ) {
                CloudSourceGeometricEmblem(
                    type = CloudSourceType.GOOGLE_DRIVE,
                    accent = driveAccent,
                    sizeDp = 24.dp
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = "Google Drive Quick Connect",
                    color = tokens.palette.ink,
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 14.5.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Sign in to pick a folder, or paste any Google Drive folder link.",
                    color = tokens.palette.inkMuted,
                    fontFamily = tokens.bodyFont,
                    fontSize = 11.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (existingProfile != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(driveAccent.copy(alpha = 0.16f))
                        .clickable(enabled = existingTrackCount > 0, onClick = onBrowseDriveTracks)
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(driveAccent)
                    )
                    Text(
                        text = if (existingTrackCount > 0) "$existingTrackCount tracks" else "Connected",
                        color = driveAccent,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 1-Tap Sign In & Pick Folder + Paste Link action row
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                modifier = Modifier
                    .weight(1.25f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tokens.palette.surface2)
                    .border(1.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                    .clickable(enabled = !isBusy, onClick = onOpenDrivePicker)
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Language,
                    contentDescription = null,
                    tint = driveAccent,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Sign in & Pick Folder",
                    color = tokens.palette.ink,
                    fontFamily = tokens.bodyFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                modifier = Modifier
                    .weight(0.75f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tokens.palette.surface2)
                    .border(1.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                    .clickable(enabled = !isBusy, onClick = onPasteLink)
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentPaste,
                    contentDescription = null,
                    tint = tokens.palette.inkMuted,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Paste Link",
                    color = tokens.palette.ink,
                    fontFamily = tokens.bodyFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Folder link field with live automatic ID extraction
        CloudStudioTextField(
            label = "Google Drive Folder Link",
            value = folderLinkInput,
            placeholder = "https://drive.google.com/drive/folders/...",
            onValueChange = onFolderLinkChange,
            accent = driveAccent,
            keyboardType = KeyboardType.Uri
        )

        // Automatic folder ID confirmation pill
        if (folderLinkInput.isNotBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(tokens.palette.surface2)
                    .border(
                        1.dp,
                        if (parsedFolder.isValid) driveAccent.copy(alpha = 0.5f) else Color(0xFFF59E0B).copy(alpha = 0.5f),
                        RoundedCornerShape(9.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Icon(
                    imageVector = if (parsedFolder.isValid) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = if (parsedFolder.isValid) driveAccent else Color(0xFFF59E0B),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (parsedFolder.isValid) {
                        if (parsedFolder.isRoot) "Using My Drive (Root)"
                        else "Folder ID extracted: ${parsedFolder.folderId.take(16)}${if (parsedFolder.folderId.length > 16) "..." else ""}"
                    } else {
                        "Paste the full link from Google Drive -> Share -> Copy link"
                    },
                    color = if (parsedFolder.isValid) tokens.palette.ink else tokens.palette.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Optional Private Folder Access disclosure
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(9.dp))
                .background(tokens.palette.surface2)
                .clickable(onClick = onTogglePrivateOptions)
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Optional: Name, Private Token or API Key",
                color = tokens.palette.inkMuted,
                fontFamily = tokens.bodyFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.5.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = if (showPrivateOptions) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = tokens.palette.inkMuted,
                modifier = Modifier.size(16.dp)
            )
        }

        AnimatedVisibility(visible = showPrivateOptions) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CloudStudioTextField(
                    label = "Library Name",
                    value = folderNameInput,
                    placeholder = "My Google Drive Music",
                    onValueChange = onFolderNameChange,
                    accent = driveAccent
                )
                CloudStudioTextField(
                    label = "Google API Key (for nested subfolders)",
                    value = apiKeyInput,
                    placeholder = "AIzaSy... (optional)",
                    onValueChange = onApiKeyChange,
                    accent = driveAccent
                )
                CloudStudioTextField(
                    label = "OAuth2 Token (for private folders)",
                    value = privateTokenInput,
                    placeholder = "ya29... (optional)",
                    onValueChange = onPrivateTokenChange,
                    accent = driveAccent,
                    isSecret = true
                )
            }
        }

        // Primary 1-Tap "Test & Scan Audio" button
        Row(
            horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(11.dp))
                .background(driveAccent)
                .clickable(enabled = !isBusy, onClick = onTestAndScan)
                .padding(vertical = 12.dp, horizontal = 12.dp)
        ) {
            if (isBusy) {
                CircularProgressIndicator(
                    color = contrastingOnColor(driveAccent),
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(15.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = contrastingOnColor(driveAccent),
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = if (isBusy) "Testing & Scanning..." else "Test & Scan Audio",
                color = contrastingOnColor(driveAccent),
                fontFamily = tokens.displayFont,
                fontWeight = FontWeight.Black,
                fontSize = 13.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Instant Plain-English Diagnosis inside Google Drive card
        if (diagnosis != null) {
            val diagColor = if (diagnosis.isSuccess) Color(0xFF22C55E) else Color(0xFFEF4444)
            Column(
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(tokens.palette.surface2)
                    .border(1.dp, diagColor.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (diagnosis.isSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = diagColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = diagnosis.headline,
                        color = diagColor,
                        fontFamily = tokens.bodyFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = diagnosis.suggestion,
                    color = tokens.palette.inkMuted,
                    fontFamily = tokens.bodyFont,
                    fontSize = 11.5.sp
                )
            }
        }
    }
}

/**
 * In-app Google Drive sign-in & folder picker dialog.
 * Lets the user sign in with Google and browse straight to any music folder;
 * automatically detects the folder ID in the URL and offers a 1-tap "Use This Folder" button.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun GoogleDriveFolderPickerDialog(
    onFolderPicked: (folderId: String, folderTitle: String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val driveAccent = readableAccent(Color(0xFF34A853), tokens.palette.isDark)
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var progress by remember { mutableIntStateOf(15) }
    var currentUrl by remember { mutableStateOf("https://drive.google.com/drive/my-drive") }
    var pageTitle by remember { mutableStateOf("Google Drive") }
    val detected = remember(currentUrl) { extractFriendlyDriveFolderId(currentUrl) }

    BackHandler(enabled = true) {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) wv.goBack() else onDismiss()
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { CookieManager.getInstance().flush() }
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    BounzeFullBleedDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.palette.bg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Top control header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.palette.surface)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(tokens.palette.surface2)
                        .border(1.dp, tokens.palette.borderColor, RoundedCornerShape(9.dp))
                        .clickable(onClick = onDismiss)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = tokens.palette.ink,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pick Google Drive Folder",
                        color = tokens.palette.ink,
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (detected.isValid && !detected.isRoot) {
                            "Folder detected — tap 'Use Folder'"
                        } else {
                            "Sign in and open your music folder"
                        },
                        color = if (detected.isValid && !detected.isRoot) driveAccent else tokens.palette.inkMuted,
                        fontFamily = tokens.bodyFont,
                        fontSize = 11.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(
                            if (detected.isValid && !detected.isRoot) driveAccent else tokens.palette.surface2
                        )
                        .clickable(enabled = detected.isValid && !detected.isRoot) {
                            val cleanTitle = pageTitle
                                .replace(" - Google Drive", "", ignoreCase = true)
                                .trim()
                            onFolderPicked(detected.folderId, cleanTitle)
                        }
                        .padding(horizontal = 11.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = if (detected.isValid && !detected.isRoot) contrastingOnColor(driveAccent) else tokens.palette.inkMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Use Folder",
                        color = if (detected.isValid && !detected.isRoot) contrastingOnColor(driveAccent) else tokens.palette.inkMuted,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (progress in 1..99) {
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    color = driveAccent,
                    trackColor = tokens.palette.surface2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                )
            }

            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        val cm = CookieManager.getInstance()
                        cm.setAcceptCookie(true)
                        cm.setAcceptThirdPartyCookies(this, true)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.userAgentString = BounzeWebSessionCleaner.cleanChromeMobileUa(
                            rawPlatformUa = settings.userAgentString,
                            desktop = false
                        )
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                            }
                            override fun onReceivedTitle(view: WebView?, title: String?) {
                                if (!title.isNullOrBlank()) pageTitle = title
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val nextUrl = request?.url?.toString().orEmpty()
                                if (nextUrl.isNotBlank()) currentUrl = nextUrl
                                return false
                            }
                            override fun onPageFinished(view: WebView?, url: String?) {
                                if (!url.isNullOrBlank()) currentUrl = url
                            }
                        }
                        loadUrl("https://drive.google.com/drive/my-drive")
                        webViewRef = this
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }
}

// =============================================================================
// 4. MEDIA SERVERS QUICK CARDS (JELLYFIN / NAVIDROME / PLEX / EMBY)
// =============================================================================

@Composable
private fun MediaServersQuickGrid(
    profiles: List<CloudSourceProfile>,
    tracksBySource: Map<String, List<CloudAudioTrack>>,
    scanProgressBySource: Map<String, CloudScanProgress>,
    selectedType: CloudSourceType,
    onSelectServer: (MediaServerCardSpec) -> Unit
) {
    val tokens = LocalOrngTokens.current

    Column(
        verticalArrangement = Arrangement.spacedBy(9.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Media Servers",
                color = tokens.palette.ink,
                fontFamily = tokens.displayFont,
                fontWeight = FontWeight.Black,
                fontSize = 13.5.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Jellyfin · Navidrome · Plex · Emby",
                color = tokens.palette.inkMuted,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 9.5.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        MEDIA_SERVER_CARDS.chunked(2).forEach { rowCards ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                rowCards.forEach { card ->
                    val matchingProfile = profiles.firstOrNull { it.type == card.type }
                    val liveCount = matchingProfile?.let { p ->
                        tracksBySource[p.id]?.size ?: p.lastTrackCount
                    } ?: 0
                    val isScanning = matchingProfile?.let { scanProgressBySource[it.id]?.isScanning } == true
                    val isSelected = selectedType == card.type
                    val accent = readableAccent(Color(card.type.accentHex), tokens.palette.isDark)

                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(tokens.palette.surface)
                            .border(
                                width = if (isSelected) 1.6.dp else 1.dp,
                                color = if (isSelected) accent else tokens.palette.borderColor,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelectServer(card) }
                            .padding(11.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(accent.copy(alpha = 0.15f))
                                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(9.dp))
                            ) {
                                CloudSourceGeometricEmblem(
                                    type = card.type,
                                    accent = accent,
                                    sizeDp = 20.dp
                                )
                            }
                            Text(
                                text = card.shortTitle,
                                color = tokens.palette.ink,
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text(
                            text = card.friendlyHint,
                            color = tokens.palette.inkMuted,
                            fontFamily = tokens.bodyFont,
                            fontSize = 11.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )

                        // Live track count & sync status pill
                        val pillBg = when {
                            isScanning -> accent.copy(alpha = 0.18f)
                            matchingProfile != null -> Color(0xFF22C55E).copy(alpha = 0.14f)
                            else -> tokens.palette.surface2
                        }
                        val pillFg = when {
                            isScanning -> accent
                            matchingProfile != null -> if (tokens.palette.isDark) Color(0xFF86EFAC) else Color(0xFF15803D)
                            else -> tokens.palette.inkMuted
                        }
                        val pillText = when {
                            isScanning -> "Syncing..."
                            matchingProfile != null && liveCount > 0 -> "$liveCount tracks · Ready"
                            matchingProfile != null -> "Saved · Tap to scan"
                            else -> "Tap to set up"
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(pillBg)
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(if (matchingProfile != null) pillFg else tokens.palette.inkMuted.copy(alpha = 0.5f))
                            )
                            Text(
                                text = pillText,
                                color = pillFg,
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.5.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

// =============================================================================
// 5. SAVED CONNECTIONS DECK
// =============================================================================

@Composable
private fun SavedConnectionsDeck(
    profiles: List<CloudSourceProfile>,
    tracksBySource: Map<String, List<CloudAudioTrack>>,
    scanProgressBySource: Map<String, CloudScanProgress>,
    telemetryBySource: Map<String, CloudProbeTelemetry>,
    testingProfileId: String?,
    confirmingDeleteId: String?,
    editingProfileId: String?,
    onScanProfile: (CloudSourceProfile) -> Unit,
    onTestProfile: (CloudSourceProfile) -> Unit,
    onBrowseProfile: (CloudSourceProfile) -> Unit,
    onEditProfile: (CloudSourceProfile) -> Unit,
    onRequestDelete: (String) -> Unit,
    onConfirmDelete: (CloudSourceProfile) -> Unit
) {
    val tokens = LocalOrngTokens.current

    Column(
        verticalArrangement = Arrangement.spacedBy(9.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Your Saved Sources",
                color = tokens.palette.ink,
                fontFamily = tokens.displayFont,
                fontWeight = FontWeight.Black,
                fontSize = 13.5.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${profiles.size} active",
                color = tokens.palette.inkMuted,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        profiles.forEach { profile ->
            val liveTracks = tracksBySource[profile.id].orEmpty()
            val trackCount = if (liveTracks.isNotEmpty()) liveTracks.size else profile.lastTrackCount
            val progress = scanProgressBySource[profile.id]
            val telemetry = telemetryBySource[profile.id]
            val isScanning = progress?.isScanning == true
            val isTesting = testingProfileId == profile.id
            val isEditing = editingProfileId == profile.id
            val isConfirmingDelete = confirmingDeleteId == profile.id
            val sourceAccent = readableAccent(Color(profile.type.accentHex), tokens.palette.isDark)

            val ledColor = when {
                isScanning || isTesting -> Color(0xFFF59E0B)
                telemetry?.ok == true -> Color(0xFF22C55E)
                telemetry?.ok == false -> Color(0xFFEF4444)
                trackCount > 0 -> Color(0xFF22C55E)
                else -> tokens.palette.inkMuted
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(15.dp))
                    .background(tokens.palette.surface)
                    .border(
                        width = if (isEditing) 1.6.dp else 1.dp,
                        color = if (isEditing) sourceAccent else tokens.palette.borderColor,
                        shape = RoundedCornerShape(15.dp)
                    )
                    .padding(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(sourceAccent.copy(alpha = 0.14f))
                            .border(1.dp, sourceAccent.copy(alpha = 0.45f), RoundedCornerShape(11.dp))
                    ) {
                        CloudSourceGeometricEmblem(
                            type = profile.type,
                            accent = sourceAccent,
                            sizeDp = 23.dp
                        )
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(ledColor)
                            )
                            Text(
                                text = profile.displayName,
                                color = tokens.palette.ink,
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(sourceAccent.copy(alpha = 0.15f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = profile.type.displayName,
                                    color = sourceAccent,
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "$trackCount tracks",
                                color = tokens.palette.ink,
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = formatRelativeSyncTime(profile.lastSyncedAtMs),
                                color = tokens.palette.inkMuted,
                                fontFamily = tokens.bodyFont,
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (telemetry != null) {
                                Text(
                                    text = "${telemetry.latencyMs}ms",
                                    color = if (telemetry.ok) Color(0xFF22C55E) else Color(0xFFEF4444),
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = isScanning) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .background(tokens.palette.surface2)
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "Scanning ${progress?.currentFolder.orEmpty().ifBlank { "/" }}",
                            color = sourceAccent,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${progress?.discoveredTracks ?: 0} found",
                            color = tokens.palette.ink,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    DeckActionChip(
                        label = if (isScanning) "Scanning..." else "Scan",
                        fillColor = sourceAccent,
                        textColor = contrastingOnColor(sourceAccent),
                        busy = isScanning,
                        onClick = { if (!isScanning) onScanProfile(profile) }
                    )
                    DeckActionChip(
                        label = "Browse",
                        fillColor = tokens.palette.surface2,
                        textColor = tokens.palette.ink,
                        borderColor = tokens.palette.borderColor,
                        onClick = { onBrowseProfile(profile) }
                    )
                    DeckActionChip(
                        label = if (isTesting) "Testing..." else "Test",
                        fillColor = tokens.palette.surface2,
                        textColor = tokens.palette.ink,
                        borderColor = tokens.palette.borderColor,
                        busy = isTesting,
                        onClick = { if (!isTesting) onTestProfile(profile) }
                    )
                    DeckActionChip(
                        label = if (isEditing) "Editing" else "Edit",
                        fillColor = if (isEditing) tokens.palette.accent else tokens.palette.surface2,
                        textColor = if (isEditing) contrastingOnColor(tokens.palette.accent) else tokens.palette.ink,
                        borderColor = if (isEditing) tokens.palette.accent else tokens.palette.borderColor,
                        onClick = { onEditProfile(profile) }
                    )
                    if (isConfirmingDelete) {
                        DeckActionChip(
                            label = "Remove",
                            fillColor = Color(0xFFDC2626),
                            textColor = Color.White,
                            onClick = { onConfirmDelete(profile) }
                        )
                        DeckActionChip(
                            label = "Cancel",
                            fillColor = tokens.palette.surface2,
                            textColor = tokens.palette.inkMuted,
                            borderColor = tokens.palette.borderColor,
                            onClick = { onRequestDelete(profile.id) }
                        )
                    } else {
                        DeckActionChip(
                            label = "Delete",
                            fillColor = Color(0xFFEF4444).copy(alpha = 0.12f),
                            textColor = if (tokens.palette.isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C),
                            borderColor = Color(0xFFEF4444).copy(alpha = 0.4f),
                            onClick = { onRequestDelete(profile.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeckActionChip(
    label: String,
    fillColor: Color,
    textColor: Color,
    borderColor: Color = Color.Transparent,
    busy: Boolean = false,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(fillColor)
            .border(1.dp, borderColor, RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        if (busy) {
            CircularProgressIndicator(
                color = textColor,
                strokeWidth = 1.8.dp,
                modifier = Modifier.size(11.dp)
            )
        }
        Text(
            text = label,
            color = textColor,
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 10.5.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// =============================================================================
// 6. CLOUD STORAGE / WEBDAV / MEDIA SERVER DYNAMIC FORM CARD
// =============================================================================

@Composable
private fun CloudDynamicConnectionFormCard(
    editingProfileId: String?,
    selectedType: CloudSourceType,
    activeFriendlyPresetId: String?,
    customHelperHint: String?,
    displayName: String,
    baseUrl: String,
    username: String,
    secretOrToken: String,
    rootPathOrFolderId: String,
    extraApiKey: String,
    revealSecret: Boolean,
    isTesting: Boolean,
    isSavingAndScanning: Boolean,
    onDisplayNameChange: (String) -> Unit,
    onBaseUrlChange: (String) -> Unit,
    onUsernameChange: (String) -> Unit,
    onSecretChange: (String) -> Unit,
    onRootChange: (String) -> Unit,
    onExtraKeyChange: (String) -> Unit,
    onToggleRevealSecret: () -> Unit,
    onApplyFriendlyPreset: (FriendlyCloudPreset) -> Unit,
    onTestDraft: () -> Unit,
    onSaveOnly: () -> Unit,
    onSaveAndScan: () -> Unit,
    onResetForm: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val spec = remember(selectedType) { buildFieldSpecForSource(selectedType) }
    val activePreset = remember(activeFriendlyPresetId) {
        FRIENDLY_STORAGE_PRESETS.firstOrNull { it.id == activeFriendlyPresetId }
    }
    val sourceAccent = readableAccent(
        Color(activePreset?.accentHex ?: selectedType.accentHex),
        tokens.palette.isDark
    )
    val helperText = customHelperHint ?: spec.helperHint

    Column(
        verticalArrangement = Arrangement.spacedBy(11.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.palette.surface)
            .border(1.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        // Header row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(sourceAccent.copy(alpha = 0.14f))
                    .border(1.dp, sourceAccent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            ) {
                CloudSourceGeometricEmblem(
                    type = selectedType,
                    accent = sourceAccent,
                    sizeDp = 22.dp
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = if (editingProfileId != null) {
                        "Edit ${selectedType.displayName}"
                    } else {
                        "Connect ${activePreset?.label ?: selectedType.displayName}"
                    },
                    color = tokens.palette.ink,
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 14.5.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Pick a preset below or enter your own server details",
                    color = tokens.palette.inkMuted,
                    fontFamily = tokens.bodyFont,
                    fontSize = 11.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(tokens.palette.surface2)
                    .border(1.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                    .clickable(onClick = onResetForm)
                    .padding(horizontal = 9.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "Clear",
                    color = tokens.palette.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Friendly WebDAV / Cloud Storage Presets Strip
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Cloud & WebDAV Presets",
                color = tokens.palette.inkMuted,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 9.5.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                FRIENDLY_STORAGE_PRESETS.forEach { preset ->
                    val presetAccent = readableAccent(Color(preset.accentHex), tokens.palette.isDark)
                    val isCurrent = activeFriendlyPresetId == preset.id
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (isCurrent) presetAccent.copy(alpha = 0.16f) else tokens.palette.surface2)
                            .border(
                                width = 1.dp,
                                color = if (isCurrent) presetAccent else tokens.palette.borderColor,
                                shape = RoundedCornerShape(9.dp)
                            )
                            .clickable { onApplyFriendlyPreset(preset) }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(presetAccent)
                        )
                        Text(
                            text = preset.label,
                            color = tokens.palette.ink,
                            fontFamily = tokens.bodyFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Plain-English Helper Tip
        if (helperText.isNotBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(tokens.palette.surface2)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = sourceAccent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = helperText,
                    color = tokens.palette.inkMuted,
                    fontFamily = tokens.bodyFont,
                    fontSize = 11.5.sp,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Plain-Language Fields
        CloudStudioTextField(
            label = "Name",
            value = displayName,
            placeholder = selectedType.displayName,
            onValueChange = onDisplayNameChange,
            accent = sourceAccent
        )

        if (spec.showBaseUrl) {
            CloudStudioTextField(
                label = spec.baseUrlLabel,
                value = baseUrl,
                placeholder = spec.baseUrlPlaceholder,
                onValueChange = onBaseUrlChange,
                accent = sourceAccent,
                keyboardType = KeyboardType.Uri
            )
        }

        if (spec.showRootField) {
            CloudStudioTextField(
                label = spec.rootLabel,
                value = rootPathOrFolderId,
                placeholder = spec.rootPlaceholder,
                onValueChange = onRootChange,
                accent = sourceAccent
            )
        }

        if (spec.showUsername) {
            CloudStudioTextField(
                label = spec.usernameLabel,
                value = username,
                placeholder = activePreset?.usernamePlaceholder?.ifBlank { spec.usernamePlaceholder } ?: spec.usernamePlaceholder,
                onValueChange = onUsernameChange,
                accent = sourceAccent
            )
        }

        if (spec.showSecret) {
            CloudStudioTextField(
                label = activePreset?.secretLabel ?: spec.secretLabel,
                value = secretOrToken,
                placeholder = activePreset?.secretPlaceholder ?: spec.secretPlaceholder,
                onValueChange = onSecretChange,
                accent = sourceAccent,
                isSecret = !revealSecret,
                showSecretToggle = true,
                onToggleSecret = onToggleRevealSecret
            )
        }

        if (spec.showExtraKey) {
            CloudStudioTextField(
                label = spec.extraKeyLabel,
                value = extraApiKey,
                placeholder = spec.extraKeyPlaceholder,
                onValueChange = onExtraKeyChange,
                accent = sourceAccent
            )
        }

        // Primary Hardware Action Row: Test | Save | Save & Scan
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(0.95f)
                    .clip(RoundedCornerShape(11.dp))
                    .background(tokens.palette.surface2)
                    .border(1.dp, tokens.palette.borderColor, RoundedCornerShape(11.dp))
                    .clickable(enabled = !isTesting && !isSavingAndScanning, onClick = onTestDraft)
                    .padding(vertical = 11.dp, horizontal = 8.dp)
            ) {
                if (isTesting) {
                    CircularProgressIndicator(
                        color = sourceAccent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        tint = sourceAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                }
                Text(
                    text = if (isTesting) "Testing..." else "Test",
                    color = tokens.palette.ink,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(0.75f)
                    .clip(RoundedCornerShape(11.dp))
                    .background(tokens.palette.surface2)
                    .border(1.dp, sourceAccent.copy(alpha = 0.6f), RoundedCornerShape(11.dp))
                    .clickable(enabled = !isSavingAndScanning, onClick = onSaveOnly)
                    .padding(vertical = 11.dp, horizontal = 8.dp)
            ) {
                Text(
                    text = "Save",
                    color = sourceAccent,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1.3f)
                    .clip(RoundedCornerShape(11.dp))
                    .background(sourceAccent)
                    .clickable(enabled = !isSavingAndScanning && !isTesting, onClick = onSaveAndScan)
                    .padding(vertical = 11.dp, horizontal = 10.dp)
            ) {
                if (isSavingAndScanning) {
                    CircularProgressIndicator(
                        color = contrastingOnColor(sourceAccent),
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = contrastingOnColor(sourceAccent),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                }
                Text(
                    text = if (isSavingAndScanning) "Scanning..." else "Save & Scan",
                    color = contrastingOnColor(sourceAccent),
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CloudStudioTextField(
    label: String,
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    accent: Color,
    isSecret: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    showSecretToggle: Boolean = false,
    onToggleSecret: (() -> Unit)? = null
) {
    val tokens = LocalOrngTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            color = tokens.palette.inkMuted,
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(tokens.palette.surface2)
                .border(1.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                .padding(horizontal = 11.dp, vertical = 10.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = tokens.palette.inkMuted.copy(alpha = 0.65f),
                        fontFamily = tokens.bodyFont,
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    cursorBrush = SolidColor(accent),
                    visualTransformation = if (isSecret) PasswordVisualTransformation() else VisualTransformation.None,
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    textStyle = TextStyle(
                        color = tokens.palette.ink,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (value.isNotEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(tokens.palette.surface)
                        .clickable { onValueChange("") }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear",
                        tint = tokens.palette.inkMuted,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            if (showSecretToggle && onToggleSecret != null) {
                Icon(
                    imageVector = if (isSecret) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                    contentDescription = if (isSecret) "Show" else "Hide",
                    tint = tokens.palette.inkMuted,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .size(17.dp)
                        .clickable(onClick = onToggleSecret)
                )
            }
        }
    }
}

// =============================================================================
// 7. HUMAN-READABLE CONNECTION DIAGNOSIS CARD
// =============================================================================

@Composable
private fun HumanFriendlyDiagnosisCard(
    type: CloudSourceType,
    testResult: CloudConnectionTestResult,
    telemetry: CloudProbeTelemetry?,
    accentColor: Color
) {
    val tokens = LocalOrngTokens.current
    val diagnosis = remember(type, testResult, telemetry) {
        diagnoseCloudConnection(type, testResult, telemetry)
    }
    val statusColor = if (diagnosis.isSuccess) Color(0xFF22C55E) else Color(0xFFEF4444)

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.palette.surface)
            .border(1.2.dp, statusColor.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .padding(13.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (diagnosis.isSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = diagnosis.headline,
                    color = statusColor,
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (testResult.latencyMs > 0L) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(tokens.palette.surface2)
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${testResult.latencyMs}ms",
                        color = accentColor,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Text(
            text = diagnosis.suggestion,
            color = tokens.palette.inkMuted,
            fontFamily = tokens.bodyFont,
            fontSize = 12.sp
        )
    }
}

// =============================================================================
// 8. FULL 16-SOURCE DIRECTORY (EXPANDABLE)
// =============================================================================

@Composable
private fun CloudSourcePickerSection(
    categoryFilter: CloudCategoryFilter,
    selectedType: CloudSourceType,
    profiles: List<CloudSourceProfile>,
    onSelectCategory: (CloudCategoryFilter) -> Unit,
    onSelectType: (CloudSourceType) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val filteredSources = remember(categoryFilter) {
        if (categoryFilter.matchCategory == null) {
            CloudSourceType.entries
        } else {
            CloudSourceType.entries.filter { it.category == categoryFilter.matchCategory }
        }
    }
    val connectedCountsByType = remember(profiles) {
        profiles.groupingBy { it.type }.eachCount()
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(9.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            CloudCategoryFilter.entries.forEach { filter ->
                val isSelected = filter == categoryFilter
                val bg = if (isSelected) tokens.palette.accent else tokens.palette.surface2
                val fg = if (isSelected) contrastingOnColor(tokens.palette.accent) else tokens.palette.ink
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(bg)
                        .border(
                            width = 1.dp,
                            color = if (isSelected) tokens.palette.accent else tokens.palette.borderColor,
                            shape = RoundedCornerShape(9.dp)
                        )
                        .clickable { onSelectCategory(filter) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = filter.label,
                        color = fg,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        val rows = remember(filteredSources) { filteredSources.chunked(2) }
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            rows.forEach { rowItems ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rowItems.forEach { sourceType ->
                        val isSelected = sourceType == selectedType
                        val savedForType = connectedCountsByType[sourceType] ?: 0
                        CloudSourcePickerTile(
                            type = sourceType,
                            selected = isSelected,
                            savedCount = savedForType,
                            onClick = { onSelectType(sourceType) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CloudSourcePickerTile(
    type: CloudSourceType,
    selected: Boolean,
    savedCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val accent = readableAccent(Color(type.accentHex), tokens.palette.isDark)
    val cardBg = if (selected) accent.copy(alpha = if (tokens.palette.isDark) 0.16f else 0.12f) else tokens.palette.surface2
    val borderCol = if (selected) accent else tokens.palette.borderColor

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(cardBg)
            .border(if (selected) 1.5.dp else 1.dp, borderCol, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 9.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(accent.copy(alpha = 0.16f))
        ) {
            CloudSourceGeometricEmblem(
                type = type,
                accent = accent,
                sizeDp = 19.dp
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = type.displayName,
                    color = tokens.palette.ink,
                    fontFamily = tokens.bodyFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (savedCount > 0) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(accent)
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "$savedCount",
                            color = contrastingOnColor(accent),
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.5.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Text(
                text = type.category,
                color = if (selected) accent else tokens.palette.inkMuted,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Medium,
                fontSize = 9.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// =============================================================================
// 9. BESPOKE COMPOSE CANVAS GEOMETRIC EMBLEMS (ALL 16 SOURCES)
// =============================================================================

@Composable
private fun CloudSourceGeometricEmblem(
    type: CloudSourceType,
    accent: Color,
    sizeDp: Dp
) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height
        val stroke = (w * 0.09f).coerceIn(1.6f, 3.2f)
        val dim = accent.copy(alpha = 0.45f)

        when (type) {
            CloudSourceType.WEBDAV -> drawWebDavEmblem(w, h, accent, dim, stroke)
            CloudSourceType.RCLONE_BRIDGE -> drawRcloneBridgeEmblem(w, h, accent, dim, stroke)
            CloudSourceType.GOOGLE_DRIVE -> drawGoogleDriveEmblem(w, h, accent, stroke)
            CloudSourceType.JELLYFIN -> drawJellyfinPrismEmblem(w, h, accent, dim, stroke)
            CloudSourceType.EMBY -> drawEmbyDiamondEmblem(w, h, accent, stroke)
            CloudSourceType.NAVIDROME_SUBSONIC -> drawNavidromeVinylWaveEmblem(w, h, accent, dim, stroke)
            CloudSourceType.PLEX -> drawPlexChevronEmblem(w, h, accent)
            CloudSourceType.AUDIOBOOKSHELF -> drawAudiobookshelfEmblem(w, h, accent, dim, stroke)
            CloudSourceType.NEXTCLOUD -> drawNextcloudRingsEmblem(w, h, accent, stroke)
            CloudSourceType.DROPBOX -> drawDropboxDiamondEmblem(w, h, accent, dim)
            CloudSourceType.ONEDRIVE -> drawOneDriveCloudEmblem(w, h, accent, dim)
            CloudSourceType.PCLOUD -> drawPCloudHexEmblem(w, h, accent, dim, stroke)
            CloudSourceType.S3_COMPATIBLE -> drawS3BucketCubeEmblem(w, h, accent, dim, stroke)
            CloudSourceType.HTTP_AUTOINDEX -> drawHttpAutoindexEmblem(w, h, accent, dim, stroke)
            CloudSourceType.ALIST_OPENLIST -> drawAListPrismEmblem(w, h, accent, dim, stroke)
            CloudSourceType.SYNOLOGY_QNAP -> drawSynologyNasEmblem(w, h, accent, dim, stroke)
        }
    }
}

private fun DrawScope.drawWebDavEmblem(w: Float, h: Float, accent: Color, dim: Color, stroke: Float) {
    drawRoundRect(
        color = accent,
        topLeft = Offset(w * 0.1f, h * 0.14f),
        size = Size(w * 0.8f, h * 0.3f),
        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
        style = Stroke(width = stroke)
    )
    drawRoundRect(
        color = accent,
        topLeft = Offset(w * 0.1f, h * 0.56f),
        size = Size(w * 0.8f, h * 0.3f),
        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
        style = Stroke(width = stroke)
    )
    drawCircle(accent, radius = w * 0.06f, center = Offset(w * 0.26f, h * 0.29f))
    drawCircle(accent, radius = w * 0.06f, center = Offset(w * 0.26f, h * 0.71f))
    drawLine(dim, Offset(w * 0.44f, h * 0.29f), Offset(w * 0.76f, h * 0.29f), stroke, StrokeCap.Round)
    drawLine(dim, Offset(w * 0.44f, h * 0.71f), Offset(w * 0.76f, h * 0.71f), stroke, StrokeCap.Round)
}

private fun DrawScope.drawRcloneBridgeEmblem(w: Float, h: Float, accent: Color, dim: Color, stroke: Float) {
    val top = Offset(w * 0.5f, h * 0.16f)
    val left = Offset(w * 0.18f, h * 0.78f)
    val right = Offset(w * 0.82f, h * 0.78f)
    val mid = Offset(w * 0.5f, h * 0.56f)
    drawLine(dim, top, left, stroke * 0.9f, StrokeCap.Round)
    drawLine(dim, top, right, stroke * 0.9f, StrokeCap.Round)
    drawLine(dim, left, right, stroke * 0.9f, StrokeCap.Round)
    drawLine(accent, mid, top, stroke, StrokeCap.Round)
    drawLine(accent, mid, left, stroke, StrokeCap.Round)
    drawLine(accent, mid, right, stroke, StrokeCap.Round)
    drawCircle(accent, w * 0.11f, top)
    drawCircle(accent, w * 0.11f, left)
    drawCircle(accent, w * 0.11f, right)
    drawCircle(accent, w * 0.08f, mid)
}

private fun DrawScope.drawGoogleDriveEmblem(w: Float, h: Float, accent: Color, stroke: Float) {
    val leftRibbon = Path().apply {
        moveTo(w * 0.36f, h * 0.14f)
        lineTo(w * 0.5f, h * 0.38f)
        lineTo(w * 0.24f, h * 0.84f)
        lineTo(w * 0.1f, h * 0.6f)
        close()
    }
    val rightRibbon = Path().apply {
        moveTo(w * 0.38f, h * 0.14f)
        lineTo(w * 0.64f, h * 0.14f)
        lineTo(w * 0.9f, h * 0.6f)
        lineTo(w * 0.64f, h * 0.6f)
        close()
    }
    val bottomRibbon = Path().apply {
        moveTo(w * 0.34f, h * 0.62f)
        lineTo(w * 0.9f, h * 0.62f)
        lineTo(w * 0.76f, h * 0.86f)
        lineTo(w * 0.22f, h * 0.86f)
        close()
    }
    drawPath(leftRibbon, color = accent)
    drawPath(rightRibbon, color = Color(0xFFFBBC04))
    drawPath(bottomRibbon, color = Color(0xFF4285F4))
    drawCircle(Color.Transparent, radius = stroke * 0.1f, center = Offset(w * 0.5f, h * 0.5f))
}

private fun DrawScope.drawJellyfinPrismEmblem(w: Float, h: Float, accent: Color, dim: Color, stroke: Float) {
    val outer = Path().apply {
        moveTo(w * 0.5f, h * 0.08f)
        cubicTo(w * 0.76f, h * 0.38f, w * 0.94f, h * 0.74f, w * 0.84f, h * 0.86f)
        cubicTo(w * 0.72f, h * 0.95f, w * 0.28f, h * 0.95f, w * 0.16f, h * 0.86f)
        cubicTo(w * 0.06f, h * 0.74f, w * 0.24f, h * 0.38f, w * 0.5f, h * 0.08f)
        close()
    }
    val inner = Path().apply {
        moveTo(w * 0.5f, h * 0.32f)
        lineTo(w * 0.68f, h * 0.72f)
        lineTo(w * 0.32f, h * 0.72f)
        close()
    }
    drawPath(outer, color = dim)
    drawPath(outer, color = accent, style = Stroke(width = stroke, join = StrokeJoin.Round))
    drawPath(inner, color = accent)
}

private fun DrawScope.drawEmbyDiamondEmblem(w: Float, h: Float, accent: Color, stroke: Float) {
    val diamond = Path().apply {
        moveTo(w * 0.5f, h * 0.08f)
        lineTo(w * 0.92f, h * 0.5f)
        lineTo(w * 0.5f, h * 0.92f)
        lineTo(w * 0.08f, h * 0.5f)
        close()
    }
    drawPath(diamond, color = accent.copy(alpha = 0.25f))
    drawPath(diamond, color = accent, style = Stroke(width = stroke, join = StrokeJoin.Round))
    val play = Path().apply {
        moveTo(w * 0.42f, h * 0.33f)
        lineTo(w * 0.68f, h * 0.5f)
        lineTo(w * 0.42f, h * 0.67f)
        close()
    }
    drawPath(play, color = accent)
}

private fun DrawScope.drawNavidromeVinylWaveEmblem(w: Float, h: Float, accent: Color, dim: Color, stroke: Float) {
    val c = Offset(w * 0.5f, h * 0.5f)
    drawCircle(accent, radius = w * 0.42f, center = c, style = Stroke(width = stroke))
    drawCircle(dim, radius = w * 0.28f, center = c, style = Stroke(width = stroke * 0.85f))
    drawCircle(accent, radius = w * 0.13f, center = c)
    drawLine(
        color = accent,
        start = Offset(w * 0.72f, h * 0.18f),
        end = Offset(w * 0.62f, h * 0.46f),
        strokeWidth = stroke,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawPlexChevronEmblem(w: Float, h: Float, accent: Color) {
    val chevron = Path().apply {
        moveTo(w * 0.24f, h * 0.12f)
        lineTo(w * 0.54f, h * 0.12f)
        lineTo(w * 0.82f, h * 0.5f)
        lineTo(w * 0.54f, h * 0.88f)
        lineTo(w * 0.24f, h * 0.88f)
        lineTo(w * 0.52f, h * 0.5f)
        close()
    }
    drawPath(chevron, color = accent)
}

private fun DrawScope.drawAudiobookshelfEmblem(w: Float, h: Float, accent: Color, dim: Color, stroke: Float) {
    drawRoundRect(accent, Offset(w * 0.14f, h * 0.2f), Size(w * 0.18f, h * 0.66f), CornerRadius(3f, 3f))
    drawRoundRect(dim, Offset(w * 0.37f, h * 0.26f), Size(w * 0.18f, h * 0.6f), CornerRadius(3f, 3f))
    rotate(degrees = -12f, pivot = Offset(w * 0.72f, h * 0.56f)) {
        drawRoundRect(accent, Offset(w * 0.64f, h * 0.24f), Size(w * 0.17f, h * 0.62f), CornerRadius(3f, 3f))
    }
    drawLine(accent, Offset(w * 0.1f, h * 0.88f), Offset(w * 0.9f, h * 0.88f), stroke, StrokeCap.Round)
}

private fun DrawScope.drawNextcloudRingsEmblem(w: Float, h: Float, accent: Color, stroke: Float) {
    drawCircle(accent, radius = w * 0.16f, center = Offset(w * 0.2f, h * 0.52f), style = Stroke(width = stroke))
    drawCircle(accent, radius = w * 0.25f, center = Offset(w * 0.5f, h * 0.52f), style = Stroke(width = stroke * 1.1f))
    drawCircle(accent, radius = w * 0.16f, center = Offset(w * 0.8f, h * 0.52f), style = Stroke(width = stroke))
}

private fun DrawScope.drawDropboxDiamondEmblem(w: Float, h: Float, accent: Color, dim: Color) {
    fun drawFacet(cx: Float, cy: Float, rx: Float, ry: Float, col: Color) {
        val p = Path().apply {
            moveTo(cx, cy - ry)
            lineTo(cx + rx, cy)
            lineTo(cx, cy + ry)
            lineTo(cx - rx, cy)
            close()
        }
        drawPath(p, color = col)
    }
    drawFacet(w * 0.32f, h * 0.3f, w * 0.2f, h * 0.14f, accent)
    drawFacet(w * 0.68f, h * 0.3f, w * 0.2f, h * 0.14f, accent)
    drawFacet(w * 0.32f, h * 0.58f, w * 0.2f, h * 0.14f, dim)
    drawFacet(w * 0.68f, h * 0.58f, w * 0.2f, h * 0.14f, dim)
    drawFacet(w * 0.5f, h * 0.78f, w * 0.2f, h * 0.12f, accent)
}

private fun DrawScope.drawOneDriveCloudEmblem(w: Float, h: Float, accent: Color, dim: Color) {
    drawCircle(dim, radius = w * 0.24f, center = Offset(w * 0.36f, h * 0.48f))
    drawCircle(accent, radius = w * 0.26f, center = Offset(w * 0.6f, h * 0.5f))
    drawRoundRect(
        color = accent,
        topLeft = Offset(w * 0.14f, h * 0.52f),
        size = Size(w * 0.74f, h * 0.26f),
        cornerRadius = CornerRadius(h * 0.13f, h * 0.13f)
    )
}

private fun DrawScope.drawPCloudHexEmblem(w: Float, h: Float, accent: Color, dim: Color, stroke: Float) {
    val hex = Path().apply {
        for (i in 0 until 6) {
            val angle = (PI / 3.0 * i - PI / 6.0).toFloat()
            val px = w * 0.5f + cos(angle) * w * 0.42f
            val py = h * 0.5f + sin(angle) * h * 0.42f
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }
    drawPath(hex, color = dim.copy(alpha = 0.25f))
    drawPath(hex, color = accent, style = Stroke(width = stroke, join = StrokeJoin.Round))
    drawCircle(accent, radius = w * 0.16f, center = Offset(w * 0.52f, h * 0.46f), style = Stroke(width = stroke))
    drawLine(accent, Offset(w * 0.36f, h * 0.46f), Offset(w * 0.36f, h * 0.74f), stroke, StrokeCap.Round)
}

private fun DrawScope.drawS3BucketCubeEmblem(w: Float, h: Float, accent: Color, dim: Color, stroke: Float) {
    val top = Path().apply {
        moveTo(w * 0.5f, h * 0.1f)
        lineTo(w * 0.88f, h * 0.3f)
        lineTo(w * 0.5f, h * 0.5f)
        lineTo(w * 0.12f, h * 0.3f)
        close()
    }
    val left = Path().apply {
        moveTo(w * 0.12f, h * 0.3f)
        lineTo(w * 0.5f, h * 0.5f)
        lineTo(w * 0.5f, h * 0.9f)
        lineTo(w * 0.12f, h * 0.7f)
        close()
    }
    val right = Path().apply {
        moveTo(w * 0.88f, h * 0.3f)
        lineTo(w * 0.5f, h * 0.5f)
        lineTo(w * 0.5f, h * 0.9f)
        lineTo(w * 0.88f, h * 0.7f)
        close()
    }
    drawPath(top, color = accent)
    drawPath(left, color = dim)
    drawPath(right, color = accent.copy(alpha = 0.72f))
    drawLine(Color.Black.copy(alpha = 0.2f), Offset(w * 0.5f, h * 0.5f), Offset(w * 0.5f, h * 0.9f), stroke * 0.6f)
}

private fun DrawScope.drawHttpAutoindexEmblem(w: Float, h: Float, accent: Color, dim: Color, stroke: Float) {
    drawLine(accent, Offset(w * 0.28f, h * 0.22f), Offset(w * 0.12f, h * 0.5f), stroke, StrokeCap.Round)
    drawLine(accent, Offset(w * 0.12f, h * 0.5f), Offset(w * 0.28f, h * 0.78f), stroke, StrokeCap.Round)
    drawLine(accent, Offset(w * 0.72f, h * 0.22f), Offset(w * 0.88f, h * 0.5f), stroke, StrokeCap.Round)
    drawLine(accent, Offset(w * 0.88f, h * 0.5f), Offset(w * 0.72f, h * 0.78f), stroke, StrokeCap.Round)
    drawLine(dim, Offset(w * 0.6f, h * 0.18f), Offset(w * 0.4f, h * 0.82f), stroke * 1.1f, StrokeCap.Round)
}

private fun DrawScope.drawAListPrismEmblem(w: Float, h: Float, accent: Color, dim: Color, stroke: Float) {
    val aFrame = Path().apply {
        moveTo(w * 0.5f, h * 0.12f)
        lineTo(w * 0.86f, h * 0.86f)
        lineTo(w * 0.68f, h * 0.86f)
        lineTo(w * 0.5f, h * 0.44f)
        lineTo(w * 0.32f, h * 0.86f)
        lineTo(w * 0.14f, h * 0.86f)
        close()
    }
    drawPath(aFrame, color = accent)
    drawCircle(dim, radius = w * 0.11f, center = Offset(w * 0.5f, h * 0.72f))
    drawCircle(accent, radius = w * 0.05f, center = Offset(w * 0.5f, h * 0.72f))
    drawLine(dim, Offset(w * 0.26f, h * 0.68f), Offset(w * 0.74f, h * 0.68f), stroke * 0.6f)
}

private fun DrawScope.drawSynologyNasEmblem(w: Float, h: Float, accent: Color, dim: Color, stroke: Float) {
    drawRoundRect(
        color = accent,
        topLeft = Offset(w * 0.12f, h * 0.14f),
        size = Size(w * 0.76f, h * 0.72f),
        cornerRadius = CornerRadius(w * 0.1f, w * 0.1f),
        style = Stroke(width = stroke)
    )
    drawLine(dim, Offset(w * 0.36f, h * 0.24f), Offset(w * 0.36f, h * 0.76f), stroke, StrokeCap.Round)
    drawLine(dim, Offset(w * 0.56f, h * 0.24f), Offset(w * 0.56f, h * 0.76f), stroke, StrokeCap.Round)
    drawCircle(accent, radius = w * 0.055f, center = Offset(w * 0.74f, h * 0.32f))
    drawCircle(Color(0xFF22C55E), radius = w * 0.055f, center = Offset(w * 0.74f, h * 0.5f))
    drawCircle(dim, radius = w * 0.055f, center = Offset(w * 0.74f, h * 0.68f))
}

// =============================================================================
// 10. SEARCHABLE & ALBUM-GROUPED CLOUD AUDIO LIBRARY BROWSER
// =============================================================================

@Composable
private fun CloudAudioLibraryBrowserSection(
    profiles: List<CloudSourceProfile>,
    tracksBySource: Map<String, List<CloudAudioTrack>>,
    scanProgressBySource: Map<String, CloudScanProgress>,
    selectedSourceFilterId: String?,
    viewMode: CloudLibraryViewMode,
    searchQuery: String,
    codecFilter: String,
    sortMode: CloudTrackSortMode,
    visibleLimit: Int,
    expandedAlbumKey: String?,
    resolvingTrackId: String?,
    onSelectSourceFilter: (String?) -> Unit,
    onSelectViewMode: (CloudLibraryViewMode) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectCodecFilter: (String) -> Unit,
    onCycleSortMode: () -> Unit,
    onExpandAlbum: (String) -> Unit,
    onLoadMoreTracks: () -> Unit,
    onRescanActiveSource: () -> Unit,
    onPlayTrack: (CloudAudioTrack) -> Unit,
    onJumpToConnect: () -> Unit
) {
    val tokens = LocalOrngTokens.current

    val scopedTracks = remember(tracksBySource, selectedSourceFilterId) {
        if (selectedSourceFilterId == null) {
            tracksBySource.values.flatten()
        } else {
            tracksBySource[selectedSourceFilterId].orEmpty()
        }
    }

    val filteredTracks = remember(scopedTracks, searchQuery, codecFilter, sortMode) {
        BounzeUniversalCloudMediaSourcesEngine.filterAndSortTracks(
            tracks = scopedTracks,
            query = searchQuery,
            codecFilter = codecFilter,
            sortMode = sortMode
        )
    }

    val groupedAlbums = remember(filteredTracks) {
        BounzeUniversalCloudMediaSourcesEngine.groupTracksByAlbum(filteredTracks)
    }

    val availableCodecChips = remember(scopedTracks) {
        val present = scopedTracks
            .map { it.normalizedCodecBadge }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(6)
        buildList {
            add("ALL")
            if (scopedTracks.any { it.isLossless }) add("LOSSLESS")
            addAll(present)
        }.distinct()
    }

    val isActiveScanning = scanProgressBySource.values.any { it.isScanning }

    Column(
        verticalArrangement = Arrangement.spacedBy(11.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        // Source Filter Strip
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            val allTotal = tracksBySource.values.sumOf { it.size }
            LibrarySourceFilterChip(
                label = "All ($allTotal)",
                selected = selectedSourceFilterId == null,
                accent = tokens.palette.accent,
                onClick = { onSelectSourceFilter(null) }
            )
            profiles.forEach { profile ->
                val count = tracksBySource[profile.id]?.size ?: profile.lastTrackCount
                val pAccent = readableAccent(Color(profile.type.accentHex), tokens.palette.isDark)
                LibrarySourceFilterChip(
                    label = "${profile.displayName} ($count)",
                    selected = selectedSourceFilterId == profile.id,
                    accent = pAccent,
                    onClick = { onSelectSourceFilter(profile.id) }
                )
            }
        }

        // Search Bar + Rescan Trigger
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.palette.surface)
                    .border(1.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = tokens.palette.inkMuted,
                    modifier = Modifier.size(16.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Search track, artist, album...",
                            color = tokens.palette.inkMuted.copy(alpha = 0.7f),
                            fontFamily = tokens.bodyFont,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        cursorBrush = SolidColor(tokens.palette.accent),
                        textStyle = TextStyle(
                            color = tokens.palette.ink,
                            fontFamily = tokens.bodyFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear",
                        tint = tokens.palette.inkMuted,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { onSearchQueryChange("") }
                    )
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(tokens.palette.accent)
                    .clickable(enabled = !isActiveScanning, onClick = onRescanActiveSource)
            ) {
                if (isActiveScanning) {
                    CircularProgressIndicator(
                        color = contrastingOnColor(tokens.palette.accent),
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Rescan",
                        tint = contrastingOnColor(tokens.palette.accent),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // View Toggle (Tracks vs Albums) + Sort Cycle
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(tokens.palette.surface2)
                    .border(1.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                    .padding(3.dp)
            ) {
                CloudLibraryViewMode.entries.forEach { mode ->
                    val active = mode == viewMode
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (active) tokens.palette.accent else Color.Transparent)
                            .clickable { onSelectViewMode(mode) }
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = if (mode == CloudLibraryViewMode.TRACKS) Icons.Rounded.MusicNote else Icons.Rounded.GridView,
                            contentDescription = null,
                            tint = if (active) contrastingOnColor(tokens.palette.accent) else tokens.palette.inkMuted,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = mode.label,
                            color = if (active) contrastingOnColor(tokens.palette.accent) else tokens.palette.ink,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(tokens.palette.surface)
                    .border(1.dp, tokens.palette.borderColor, RoundedCornerShape(9.dp))
                    .clickable(onClick = onCycleSortMode)
                    .padding(horizontal = 9.dp, vertical = 7.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = tokens.palette.accent,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = sortMode.label,
                    color = tokens.palette.ink,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Codec Filter Chips
        if (availableCodecChips.size > 1) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                availableCodecChips.forEach { codec ->
                    val selected = codecFilter.equals(codec, ignoreCase = true)
                    val chipAccent = if (codec == "LOSSLESS" || codec == "FLAC" || codec == "ALAC" || codec == "WAV") {
                        Color(0xFF22C55E)
                    } else {
                        tokens.palette.accent
                    }
                    val resolvedChipAccent = readableAccent(chipAccent, tokens.palette.isDark)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) resolvedChipAccent else tokens.palette.surface2)
                            .border(
                                1.dp,
                                if (selected) resolvedChipAccent else tokens.palette.borderColor,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { onSelectCodecFilter(codec) }
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = codec,
                            color = if (selected) contrastingOnColor(resolvedChipAccent) else tokens.palette.ink,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.5.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Empty State or Content
        if (filteredTracks.isEmpty()) {
            CloudLibraryEmptyCard(
                hasSavedProfiles = profiles.isNotEmpty(),
                hasSearchFilter = searchQuery.isNotBlank() || codecFilter != "ALL",
                onJumpToConnect = onJumpToConnect,
                onClearFilters = {
                    onSearchQueryChange("")
                    onSelectCodecFilter("ALL")
                },
                onScanNow = onRescanActiveSource
            )
        } else if (viewMode == CloudLibraryViewMode.ALBUMS) {
            val albumRows = remember(groupedAlbums) { groupedAlbums.chunked(2) }
            Text(
                text = "${groupedAlbums.size} albums · ${filteredTracks.size} tracks",
                color = tokens.palette.inkMuted,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                albumRows.forEach { rowAlbums ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        rowAlbums.forEach { albumGroup ->
                            CloudAlbumCard(
                                album = albumGroup,
                                expanded = expandedAlbumKey == albumGroup.key,
                                onClick = { onExpandAlbum(albumGroup.key) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowAlbums.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }

                    val expandedInRow = rowAlbums.firstOrNull { it.key == expandedAlbumKey }
                    if (expandedInRow != null) {
                        CloudExpandedAlbumDrawer(
                            album = expandedInRow,
                            resolvingTrackId = resolvingTrackId,
                            onClose = { onExpandAlbum(expandedInRow.key) },
                            onPlayTrack = onPlayTrack
                        )
                    }
                }
            }
        } else {
            val visibleTracks = remember(filteredTracks, visibleLimit) {
                filteredTracks.take(visibleLimit)
            }
            Text(
                text = "Showing ${visibleTracks.size} of ${filteredTracks.size} tracks",
                color = tokens.palette.inkMuted,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                visibleTracks.forEach { track ->
                    CloudAudioTrackRow(
                        track = track,
                        isResolving = resolvingTrackId == track.id,
                        onPlay = { onPlayTrack(track) }
                    )
                }
            }

            if (filteredTracks.size > visibleTracks.size) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(tokens.palette.surface)
                        .border(1.dp, tokens.palette.borderColor, RoundedCornerShape(11.dp))
                        .clickable(onClick = onLoadMoreTracks)
                        .padding(vertical = 11.dp)
                ) {
                    Text(
                        text = "Show +40 more (${filteredTracks.size - visibleTracks.size} left)",
                        color = tokens.palette.accent,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun LibrarySourceFilterChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) accent else tokens.palette.surface)
            .border(
                1.dp,
                if (selected) accent else tokens.palette.borderColor,
                RoundedCornerShape(9.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            color = if (selected) contrastingOnColor(accent) else tokens.palette.ink,
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CloudAlbumCard(
    album: CloudAlbumGroup,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val sourceAccent = readableAccent(Color(album.sourceType.accentHex), tokens.palette.isDark)
    val isLosslessAlbum = album.tracks.any { it.isLossless }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.palette.surface)
            .border(
                width = if (expanded) 1.6.dp else 1.dp,
                color = if (expanded) sourceAccent else tokens.palette.borderColor,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(9.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(tokens.palette.surface2)
        ) {
            CloudArtworkFallbackCanvas(
                titleSeed = album.albumTitle,
                accent = sourceAccent,
                modifier = Modifier.fillMaxSize()
            )
            if (!album.coverUrl.isNullOrBlank()) {
                AsyncImage(
                    model = album.coverUrl,
                    contentDescription = album.albumTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isLosslessAlbum) Color(0xFF16A34A) else Color(0xCC0F172A))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = album.primaryCodec,
                    color = Color.White,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.5.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xD90A0D12))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "${album.tracks.size} trk",
                    color = Color.White,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.5.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = album.albumTitle,
                color = tokens.palette.ink,
                fontFamily = tokens.bodyFont,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = album.artistName,
                color = tokens.palette.inkMuted,
                fontFamily = tokens.bodyFont,
                fontWeight = FontWeight.Medium,
                fontSize = 10.5.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            val sizeLabel = BounzeUniversalCloudMediaSourcesEngine.formatBytesReadable(album.totalSizeBytes)
            Text(
                text = buildString {
                    append(album.sourceType.displayName)
                    if (sizeLabel.isNotBlank()) append(" · ").append(sizeLabel)
                },
                color = sourceAccent,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CloudExpandedAlbumDrawer(
    album: CloudAlbumGroup,
    resolvingTrackId: String?,
    onClose: () -> Unit,
    onPlayTrack: (CloudAudioTrack) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val sourceAccent = readableAccent(Color(album.sourceType.accentHex), tokens.palette.isDark)

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.palette.surface2)
            .border(1.4.dp, sourceAccent, RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = album.albumTitle,
                    color = tokens.palette.ink,
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${album.artistName} · ${album.tracks.size} tracks",
                    color = tokens.palette.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(tokens.palette.surface)
                    .clickable(onClick = onClose)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = tokens.palette.ink,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        album.tracks.forEach { track ->
            CloudAudioTrackRow(
                track = track,
                isResolving = resolvingTrackId == track.id,
                onPlay = { onPlayTrack(track) }
            )
        }
    }
}

@Composable
private fun CloudAudioTrackRow(
    track: CloudAudioTrack,
    isResolving: Boolean,
    onPlay: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val sourceAccent = readableAccent(Color(track.sourceType.accentHex), tokens.palette.isDark)
    val codecBg = if (track.isLossless) Color(0xFF16A34A) else tokens.palette.surface2
    val codecFg = if (track.isLossless) Color.White else tokens.palette.ink

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.palette.surface)
            .border(1.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
            .clickable(enabled = !isResolving, onClick = onPlay)
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(tokens.palette.surface2)
        ) {
            CloudArtworkFallbackCanvas(
                titleSeed = track.displayAlbum,
                accent = sourceAccent,
                modifier = Modifier.fillMaxSize()
            )
            if (!track.coverUrl.isNullOrBlank()) {
                AsyncImage(
                    model = track.coverUrl,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (track.trackNumber > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(3.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xD90A0D12))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "%02d", track.trackNumber),
                        color = Color.White,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = track.title,
                color = tokens.palette.ink,
                fontFamily = tokens.bodyFont,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${track.displayArtist} · ${track.displayAlbum}",
                color = tokens.palette.inkMuted,
                fontFamily = tokens.bodyFont,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(codecBg)
                        .padding(horizontal = 5.dp, vertical = 1.5.dp)
                ) {
                    Text(
                        text = track.normalizedCodecBadge,
                        color = codecFg,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.5.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val sizeStr = BounzeUniversalCloudMediaSourcesEngine.formatBytesReadable(track.sizeBytes)
                if (sizeStr.isNotBlank()) {
                    Text(
                        text = sizeStr,
                        color = tokens.palette.inkMuted,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val durStr = BounzeUniversalCloudMediaSourcesEngine.formatDurationReadable(track.durationMs)
                if (durStr.isNotBlank()) {
                    Text(
                        text = durStr,
                        color = tokens.palette.inkMuted,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!track.sidecarLrcUrl.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(sourceAccent.copy(alpha = 0.2f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "LRC",
                            color = sourceAccent,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(sourceAccent)
                .clickable(enabled = !isResolving, onClick = onPlay)
        ) {
            if (isResolving) {
                CircularProgressIndicator(
                    color = contrastingOnColor(sourceAccent),
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(14.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play",
                    tint = contrastingOnColor(sourceAccent),
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun CloudArtworkFallbackCanvas(
    titleSeed: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val hash = remember(titleSeed) { titleSeed.hashCode() }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val darkBase = Color(0xFF141519)
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(darkBase, accent.copy(alpha = 0.32f), darkBase),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )
        val cx = w * 0.5f
        val cy = h * 0.5f
        val maxR = minOf(w, h) * 0.42f
        drawCircle(accent.copy(alpha = 0.25f), radius = maxR, center = Offset(cx, cy), style = Stroke(width = 1.5f))
        drawCircle(accent.copy(alpha = 0.36f), radius = maxR * 0.65f, center = Offset(cx, cy), style = Stroke(width = 1.2f))
        val barCount = 5
        val barW = w * 0.06f
        val gap = barW * 0.7f
        val totalW = barCount * barW + (barCount - 1) * gap
        val startX = cx - totalW * 0.5f
        for (i in 0 until barCount) {
            val factor = (((hash ushr (i * 4)) and 0x7) + 2) / 10f
            val bh = h * 0.42f * factor
            drawRoundRect(
                color = accent.copy(alpha = 0.82f),
                topLeft = Offset(startX + i * (barW + gap), cy - bh * 0.5f),
                size = Size(barW, bh),
                cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f)
            )
        }
    }
}

@Composable
private fun CloudLibraryEmptyCard(
    hasSavedProfiles: Boolean,
    hasSearchFilter: Boolean,
    onJumpToConnect: () -> Unit,
    onClearFilters: () -> Unit,
    onScanNow: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.palette.surface)
            .border(1.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
            .padding(22.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.palette.surface2)
        ) {
            Icon(
                imageVector = if (hasSearchFilter) Icons.Rounded.Search else Icons.Rounded.Storage,
                contentDescription = null,
                tint = tokens.palette.accent,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = when {
                hasSearchFilter -> "No Matching Tracks"
                hasSavedProfiles -> "Library Not Scanned Yet"
                else -> "No Cloud Sources Connected"
            },
            color = tokens.palette.ink,
            fontFamily = tokens.displayFont,
            fontWeight = FontWeight.Black,
            fontSize = 14.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (hasSearchFilter) {
                DeckActionChip(
                    label = "Clear Filters",
                    fillColor = tokens.palette.accent,
                    textColor = contrastingOnColor(tokens.palette.accent),
                    onClick = onClearFilters
                )
            } else if (hasSavedProfiles) {
                DeckActionChip(
                    label = "Scan Sources",
                    fillColor = tokens.palette.accent,
                    textColor = contrastingOnColor(tokens.palette.accent),
                    onClick = onScanNow
                )
            } else {
                DeckActionChip(
                    label = "Connect a Source",
                    fillColor = tokens.palette.accent,
                    textColor = contrastingOnColor(tokens.palette.accent),
                    onClick = onJumpToConnect
                )
            }
        }
    }
}

// =============================================================================
// 11. CONNECTION HEALTH, CODEC DISTRIBUTION & BATCH SCAN TAB
// =============================================================================

@Composable
private fun CloudTelemetryAndDiagnosticsTab(
    profiles: List<CloudSourceProfile>,
    tracksBySource: Map<String, List<CloudAudioTrack>>,
    telemetryBySource: Map<String, CloudProbeTelemetry>,
    scanProgressBySource: Map<String, CloudScanProgress>,
    isBatchScanning: Boolean,
    onProbeAll: () -> Unit,
    onScanAll: () -> Unit,
    onProbeSingle: (CloudSourceProfile) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val allTracks = remember(tracksBySource) { tracksBySource.values.flatten() }
    val codecDistribution = remember(allTracks) {
        allTracks
            .groupingBy { it.normalizedCodecBadge }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(6)
    }
    val totalBytes = remember(allTracks) { allTracks.sumOf { it.sizeBytes.coerceAtLeast(0L) } }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        // Batch Operations Card
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(tokens.palette.surface)
                .border(1.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                .padding(14.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Quick Actions",
                    color = tokens.palette.ink,
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = BounzeUniversalCloudMediaSourcesEngine.formatBytesReadable(totalBytes).ifBlank { "0 B" },
                    color = tokens.palette.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(tokens.palette.surface2)
                        .border(1.dp, tokens.palette.borderColor, RoundedCornerShape(11.dp))
                        .clickable(onClick = onProbeAll)
                        .padding(vertical = 11.dp)
                ) {
                    Text(
                        text = "Test All (${profiles.size})",
                        color = tokens.palette.ink,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(tokens.palette.accent)
                        .clickable(enabled = !isBatchScanning, onClick = onScanAll)
                        .padding(vertical = 11.dp)
                ) {
                    if (isBatchScanning) {
                        CircularProgressIndicator(
                            color = contrastingOnColor(tokens.palette.accent),
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = if (isBatchScanning) "Scanning..." else "Scan All",
                        color = contrastingOnColor(tokens.palette.accent),
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Codec Breakdown Card
        if (codecDistribution.isNotEmpty()) {
            val paletteBarColors = listOf(
                Color(0xFF22C55E),
                Color(0xFF38BDF8),
                Color(0xFFA855F7),
                Color(0xFFF59E0B),
                Color(0xFFEC4899),
                Color(0xFF6366F1)
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(tokens.palette.surface)
                    .border(1.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = tokens.palette.accent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Audio Formats",
                            color = tokens.palette.ink,
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${allTracks.size} tracks",
                        color = tokens.palette.inkMuted,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                ) {
                    val total = codecDistribution.sumOf { it.value }.coerceAtLeast(1).toFloat()
                    var cursorX = 0f
                    codecDistribution.forEachIndexed { idx, entry ->
                        val segW = (entry.value / total) * size.width
                        drawRect(
                            color = paletteBarColors[idx % paletteBarColors.size],
                            topLeft = Offset(cursorX, 0f),
                            size = Size(segW.coerceAtLeast(2f), size.height)
                        )
                        cursorX += segW
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    codecDistribution.forEachIndexed { idx, entry ->
                        val col = paletteBarColors[idx % paletteBarColors.size]
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(tokens.palette.surface2)
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(col)
                            )
                            Text(
                                text = "${entry.key} ${entry.value}",
                                color = tokens.palette.ink,
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.5.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Per-Source Status List
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Connection Status",
                color = tokens.palette.ink,
                fontFamily = tokens.displayFont,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )

            if (profiles.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.palette.surface)
                        .border(1.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                        .padding(18.dp)
                ) {
                    Text(
                        text = "No saved sources yet",
                        color = tokens.palette.inkMuted,
                        fontFamily = tokens.bodyFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                profiles.forEach { profile ->
                    val t = telemetryBySource[profile.id]
                    val scan = scanProgressBySource[profile.id]
                    val accent = readableAccent(Color(profile.type.accentHex), tokens.palette.isDark)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(13.dp))
                            .background(tokens.palette.surface)
                            .border(1.dp, tokens.palette.borderColor, RoundedCornerShape(13.dp))
                            .clickable { onProbeSingle(profile) }
                            .padding(12.dp)
                    ) {
                        CloudSourceGeometricEmblem(
                            type = profile.type,
                            accent = accent,
                            sizeDp = 22.dp
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = profile.displayName,
                                color = tokens.palette.ink,
                                fontFamily = tokens.bodyFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when {
                                    scan?.isScanning == true -> "Scanning (${scan.discoveredTracks} found)..."
                                    t != null && t.ok -> "Online · ${t.serverBanner}"
                                    t != null -> "Needs attention — tap to test again"
                                    else -> "${profile.type.displayName} · Tap to test"
                                },
                                color = tokens.palette.inkMuted,
                                fontFamily = tokens.bodyFont,
                                fontSize = 11.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (t != null) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (t.ok) "${t.latencyMs}ms" else "Offline",
                                    color = if (t.ok) Color(0xFF22C55E) else Color(0xFFEF4444),
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (t.supportsByteRangeSeek) "Seek OK" else "Basic",
                                    color = tokens.palette.inkMuted,
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 9.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = "Test",
                                tint = accent,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
