package com.example.orng.ui.studio

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import coil.compose.AsyncImage
import com.example.orng.online.BounzeUniversalCloudMediaSourcesEngine
import com.example.orng.online.CloudAlbumGroup
import com.example.orng.online.CloudAudioTrack
import com.example.orng.online.CloudConnectionTestResult
import com.example.orng.online.CloudProbeTelemetry
import com.example.orng.online.CloudQuickPreset
import com.example.orng.online.CloudScanProgress
import com.example.orng.online.CloudSourceProfile
import com.example.orng.online.CloudSourceType
import com.example.orng.online.CloudTrackSortMode
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// =============================================================================
// PRIVATE STUDIO MODELS & FIELD CONFIGURATION
// =============================================================================

private enum class CloudStudioTab(val label: String) {
    SOURCES("SOURCES"),
    LIBRARY("LIBRARY"),
    TELEMETRY("TELEMETRY")
}

private enum class CloudLibraryViewMode(val label: String) {
    TRACKS("ALL TRACKS"),
    ALBUMS("ALBUMS")
}

private enum class CloudCategoryFilter(val label: String, val matchCategory: String?) {
    ALL("All 16", null),
    CLOUD_STORAGE("Cloud Storage", "Cloud Storage"),
    MEDIA_SERVERS("Media Servers", "Media Server"),
    SELF_HOSTED("Self-Hosted", "Self-Hosted"),
    CLOUD_BRIDGES("Cloud Bridges", "Cloud Bridge"),
    OBJECT_STORAGE("Object Storage", "Object Storage")
}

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
    val extraKeyPlaceholder: String
)

private fun buildFieldSpecForSource(type: CloudSourceType): CloudSourceFieldSpec {
    return when (type) {
        CloudSourceType.WEBDAV -> CloudSourceFieldSpec(
            showBaseUrl = true,
            baseUrlLabel = "WEBDAV SERVER URL",
            baseUrlPlaceholder = "https://nas.local:8080/dav",
            showRootField = true,
            rootLabel = "ROOT MUSIC PATH",
            rootPlaceholder = "/Music",
            showUsername = true,
            usernameLabel = "USERNAME (OPTIONAL)",
            usernamePlaceholder = "admin",
            showSecret = true,
            secretLabel = "PASSWORD (OPTIONAL)",
            secretPlaceholder = "WebDAV password",
            showExtraKey = false,
            extraKeyLabel = "",
            extraKeyPlaceholder = ""
        )
        CloudSourceType.RCLONE_BRIDGE -> CloudSourceFieldSpec(
            showBaseUrl = true,
            baseUrlLabel = "RCLONE WEBDAV URL",
            baseUrlPlaceholder = "http://127.0.0.1:8080",
            showRootField = true,
            rootLabel = "REMOTE FOLDER PATH",
            rootPlaceholder = "/",
            showUsername = true,
            usernameLabel = "RCLONE USER (OPTIONAL)",
            usernamePlaceholder = "bounze",
            showSecret = true,
            secretLabel = "RCLONE PASS (OPTIONAL)",
            secretPlaceholder = "rclone --pass",
            showExtraKey = false,
            extraKeyLabel = "",
            extraKeyPlaceholder = ""
        )
        CloudSourceType.GOOGLE_DRIVE -> CloudSourceFieldSpec(
            showBaseUrl = false,
            baseUrlLabel = "API ENDPOINT",
            baseUrlPlaceholder = "https://www.googleapis.com",
            showRootField = true,
            rootLabel = "FOLDER URL OR FOLDER ID",
            rootPlaceholder = "root or https://drive.google.com/drive/folders/...",
            showUsername = false,
            usernameLabel = "",
            usernamePlaceholder = "",
            showSecret = true,
            secretLabel = "OAUTH2 BEARER TOKEN",
            secretPlaceholder = "ya29.a0AfH6SM...",
            showExtraKey = true,
            extraKeyLabel = "GOOGLE API KEY (PUBLIC FOLDERS)",
            extraKeyPlaceholder = "AIzaSy..."
        )
        CloudSourceType.JELLYFIN -> CloudSourceFieldSpec(
            showBaseUrl = true,
            baseUrlLabel = "JELLYFIN SERVER URL",
            baseUrlPlaceholder = "http://192.168.1.100:8096",
            showRootField = false,
            rootLabel = "",
            rootPlaceholder = "/",
            showUsername = true,
            usernameLabel = "USERNAME (OR LEAVE BLANK FOR API KEY)",
            usernamePlaceholder = "musicuser",
            showSecret = true,
            secretLabel = "PASSWORD OR API KEY",
            secretPlaceholder = "Password or X-Emby-Token",
            showExtraKey = true,
            extraKeyLabel = "DIRECT API KEY (OPTIONAL)",
            extraKeyPlaceholder = "32-char Jellyfin API key"
        )
        CloudSourceType.EMBY -> CloudSourceFieldSpec(
            showBaseUrl = true,
            baseUrlLabel = "EMBY SERVER URL",
            baseUrlPlaceholder = "http://192.168.1.100:8096",
            showRootField = false,
            rootLabel = "",
            rootPlaceholder = "/",
            showUsername = true,
            usernameLabel = "USERNAME (OR LEAVE BLANK FOR API KEY)",
            usernamePlaceholder = "embyuser",
            showSecret = true,
            secretLabel = "PASSWORD OR API KEY",
            secretPlaceholder = "Password or Emby API key",
            showExtraKey = true,
            extraKeyLabel = "DIRECT API KEY (OPTIONAL)",
            extraKeyPlaceholder = "Emby dashboard API key"
        )
        CloudSourceType.NAVIDROME_SUBSONIC -> CloudSourceFieldSpec(
            showBaseUrl = true,
            baseUrlLabel = "NAVIDROME / SUBSONIC URL",
            baseUrlPlaceholder = "http://192.168.1.100:4533",
            showRootField = false,
            rootLabel = "",
            rootPlaceholder = "/",
            showUsername = true,
            usernameLabel = "SUBSONIC USERNAME",
            usernamePlaceholder = "listener",
            showSecret = true,
            secretLabel = "PASSWORD (SENT AS MD5+SALT)",
            secretPlaceholder = "Account password",
            showExtraKey = false,
            extraKeyLabel = "",
            extraKeyPlaceholder = ""
        )
        CloudSourceType.PLEX -> CloudSourceFieldSpec(
            showBaseUrl = true,
            baseUrlLabel = "PLEX SERVER URL",
            baseUrlPlaceholder = "http://192.168.1.100:32400",
            showRootField = false,
            rootLabel = "",
            rootPlaceholder = "/",
            showUsername = false,
            usernameLabel = "",
            usernamePlaceholder = "",
            showSecret = true,
            secretLabel = "X-PLEX-TOKEN",
            secretPlaceholder = "Plex authentication token",
            showExtraKey = false,
            extraKeyLabel = "",
            extraKeyPlaceholder = ""
        )
        CloudSourceType.AUDIOBOOKSHELF -> CloudSourceFieldSpec(
            showBaseUrl = true,
            baseUrlLabel = "AUDIOBOOKSHELF URL",
            baseUrlPlaceholder = "http://192.168.1.100:13378",
            showRootField = false,
            rootLabel = "",
            rootPlaceholder = "/",
            showUsername = false,
            usernameLabel = "",
            usernamePlaceholder = "",
            showSecret = true,
            secretLabel = "API BEARER TOKEN",
            secretPlaceholder = "eyJhbGciOi...",
            showExtraKey = false,
            extraKeyLabel = "",
            extraKeyPlaceholder = ""
        )
        CloudSourceType.NEXTCLOUD -> CloudSourceFieldSpec(
            showBaseUrl = true,
            baseUrlLabel = "NEXTCLOUD / OWNCLOUD URL",
            baseUrlPlaceholder = "https://cloud.example.com",
            showRootField = true,
            rootLabel = "MUSIC FOLDER PATH",
            rootPlaceholder = "/Music",
            showUsername = true,
            usernameLabel = "NEXTCLOUD USERNAME",
            usernamePlaceholder = "alex",
            showSecret = true,
            secretLabel = "APP PASSWORD",
            secretPlaceholder = "xxxxx-xxxxx-xxxxx-xxxxx",
            showExtraKey = false,
            extraKeyLabel = "",
            extraKeyPlaceholder = ""
        )
        CloudSourceType.DROPBOX -> CloudSourceFieldSpec(
            showBaseUrl = false,
            baseUrlLabel = "",
            baseUrlPlaceholder = "https://api.dropboxapi.com",
            showRootField = true,
            rootLabel = "DROPBOX FOLDER PATH",
            rootPlaceholder = "/Music (blank = root)",
            showUsername = false,
            usernameLabel = "",
            usernamePlaceholder = "",
            showSecret = true,
            secretLabel = "OAUTH2 ACCESS TOKEN",
            secretPlaceholder = "sl.B...",
            showExtraKey = false,
            extraKeyLabel = "",
            extraKeyPlaceholder = ""
        )
        CloudSourceType.ONEDRIVE -> CloudSourceFieldSpec(
            showBaseUrl = false,
            baseUrlLabel = "",
            baseUrlPlaceholder = "https://graph.microsoft.com",
            showRootField = true,
            rootLabel = "ONEDRIVE FOLDER PATH",
            rootPlaceholder = "/Music (blank = root)",
            showUsername = false,
            usernameLabel = "",
            usernamePlaceholder = "",
            showSecret = true,
            secretLabel = "MICROSOFT GRAPH BEARER TOKEN",
            secretPlaceholder = "EwAoA8l6...",
            showExtraKey = false,
            extraKeyLabel = "",
            extraKeyPlaceholder = ""
        )
        CloudSourceType.PCLOUD -> CloudSourceFieldSpec(
            showBaseUrl = true,
            baseUrlLabel = "PCLOUD API HOST (US / EU)",
            baseUrlPlaceholder = "https://api.pcloud.com or https://eapi.pcloud.com",
            showRootField = true,
            rootLabel = "FOLDER ID OR PATH",
            rootPlaceholder = "0 or /Music",
            showUsername = false,
            usernameLabel = "",
            usernamePlaceholder = "",
            showSecret = true,
            secretLabel = "PCLOUD AUTH TOKEN",
            secretPlaceholder = "pCloud auth token",
            showExtraKey = false,
            extraKeyLabel = "",
            extraKeyPlaceholder = ""
        )
        CloudSourceType.S3_COMPATIBLE -> CloudSourceFieldSpec(
            showBaseUrl = true,
            baseUrlLabel = "BUCKET ENDPOINT URL",
            baseUrlPlaceholder = "https://bucket.s3.amazonaws.com",
            showRootField = true,
            rootLabel = "OBJECT KEY PREFIX (OPTIONAL)",
            rootPlaceholder = "lossless/",
            showUsername = true,
            usernameLabel = "ACCESS KEY ID (PRIVATE BUCKET)",
            usernamePlaceholder = "AKIA... (blank if public)",
            showSecret = true,
            secretLabel = "SECRET ACCESS KEY (PRIVATE BUCKET)",
            secretPlaceholder = "AWS / R2 / MinIO secret key",
            showExtraKey = true,
            extraKeyLabel = "REGION (DEFAULT us-east-1)",
            extraKeyPlaceholder = "us-east-1 or auto"
        )
        CloudSourceType.HTTP_AUTOINDEX -> CloudSourceFieldSpec(
            showBaseUrl = true,
            baseUrlLabel = "HTTP DIRECTORY URL",
            baseUrlPlaceholder = "https://files.example.com/music/",
            showRootField = true,
            rootLabel = "SUBPATH (OPTIONAL)",
            rootPlaceholder = "/",
            showUsername = true,
            usernameLabel = "BASIC AUTH USER (OPTIONAL)",
            usernamePlaceholder = "user",
            showSecret = true,
            secretLabel = "BASIC AUTH PASS (OPTIONAL)",
            secretPlaceholder = "password",
            showExtraKey = false,
            extraKeyLabel = "",
            extraKeyPlaceholder = ""
        )
        CloudSourceType.ALIST_OPENLIST -> CloudSourceFieldSpec(
            showBaseUrl = true,
            baseUrlLabel = "ALIST / OPENLIST URL",
            baseUrlPlaceholder = "http://192.168.1.100:5244",
            showRootField = true,
            rootLabel = "MOUNT PATH",
            rootPlaceholder = "/",
            showUsername = true,
            usernameLabel = "WEBDAV USER (BLANK FOR API TOKEN)",
            usernamePlaceholder = "admin",
            showSecret = true,
            secretLabel = "WEBDAV PASSWORD OR API TOKEN",
            secretPlaceholder = "Password or AList token",
            showExtraKey = true,
            extraKeyLabel = "FOLDER PASSWORD (OPTIONAL)",
            extraKeyPlaceholder = "Locked mount password"
        )
        CloudSourceType.SYNOLOGY_QNAP -> CloudSourceFieldSpec(
            showBaseUrl = true,
            baseUrlLabel = "NAS WEBDAV URL",
            baseUrlPlaceholder = "https://nas.local:5006",
            showRootField = true,
            rootLabel = "SHARED MUSIC FOLDER",
            rootPlaceholder = "/music",
            showUsername = true,
            usernameLabel = "NAS USERNAME",
            usernamePlaceholder = "media",
            showSecret = true,
            secretLabel = "NAS PASSWORD",
            secretPlaceholder = "DSM / QTS password",
            showExtraKey = false,
            extraKeyLabel = "",
            extraKeyPlaceholder = ""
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
    if (timestampMs <= 0L) return "NEVER SYNCED"
    val diffSec = ((System.currentTimeMillis() - timestampMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "SYNCED JUST NOW"
        diffSec < 3600L -> "SYNCED ${diffSec / 60L}M AGO"
        diffSec < 86_400L -> "SYNCED ${diffSec / 3600L}H AGO"
        else -> "SYNCED ${diffSec / 86_400L}D AGO"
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

    // Dynamic editor form state
    var editingProfileId by remember { mutableStateOf<String?>(null) }
    var selectedType by remember { mutableStateOf(CloudSourceType.WEBDAV) }
    var displayName by remember { mutableStateOf("My NAS Library") }
    var baseUrl by remember { mutableStateOf(CloudSourceType.WEBDAV.defaultEndpointSuggestion) }
    var username by remember { mutableStateOf("") }
    var secretOrToken by remember { mutableStateOf("") }
    var rootPathOrFolderId by remember { mutableStateOf(CloudSourceType.WEBDAV.defaultRootSuggestion) }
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

    fun applyQuickPreset(preset: CloudQuickPreset) {
        editingProfileId = null
        selectedType = preset.type
        displayName = preset.displayName
        baseUrl = preset.baseUrl
        rootPathOrFolderId = preset.rootPathOrFolderId
        username = preset.usernameHint
        secretOrToken = ""
        extraApiKey = ""
        draftTestResult = null
    }

    fun buildCurrentDraftProfile(): CloudSourceProfile {
        val id = editingProfileId ?: BounzeUniversalCloudMediaSourcesEngine.generateProfileId(selectedType)
        return CloudSourceProfile(
            id = id,
            type = selectedType,
            displayName = displayName.trim().ifBlank { selectedType.displayName },
            baseUrl = baseUrl.trim(),
            username = username.trim(),
            secretOrToken = secretOrToken.trim(),
            rootPathOrFolderId = rootPathOrFolderId.trim().ifBlank { selectedType.defaultRootSuggestion },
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
        // 1. STUDIO HERO COMMAND HEADER & METRICS STRIP
        CloudStudioHeroHeader(
            savedProfileCount = profiles.size,
            indexedTrackCount = totalIndexedCount,
            losslessTrackCount = totalLosslessCount,
            isScanningAny = anyScanningActive || isBatchScanningAll,
            accentColor = selectedTypeAccent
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
                // 3. SAVED CONNECTIONS DECK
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
                                onShowToast(
                                    if (res.ok) "${profile.displayName}: OK (${res.latencyMs}ms)"
                                    else "${profile.displayName}: ${res.detailMessage}"
                                )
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

                // 4. CATEGORY FILTER BAR + 16-SOURCE GEOMETRIC EMBLEM PICKER GRID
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
                    }
                )

                // 5. SMART DYNAMIC CONNECTION FORM + QUICK-FILL PRESETS
                CloudDynamicConnectionFormCard(
                    editingProfileId = editingProfileId,
                    selectedType = selectedType,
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
                    onApplyPreset = { preset ->
                        triggerHaptic()
                        applyQuickPreset(preset)
                        onShowToast("Loaded ${preset.label}")
                    },
                    onTestDraft = {
                        triggerHaptic()
                        val draft = buildCurrentDraftProfile()
                        isTestingDraft = true
                        scope.launch {
                            val res = BounzeUniversalCloudMediaSourcesEngine.testConnection(draft)
                            draftTestResult = res
                            isTestingDraft = false
                            onShowToast(
                                if (res.ok) "${draft.displayName}: ${res.latencyMs}ms OK"
                                else res.detailMessage
                            )
                        }
                    },
                    onSaveOnly = {
                        triggerHaptic()
                        val draft = buildCurrentDraftProfile()
                        if (!draft.isConfigured) {
                            onShowToast("Enter valid ${draft.type.displayName} URL or token first")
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
                            onShowToast("Enter valid ${draft.type.displayName} URL or token first")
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

                // 6. LIVE CONNECTION PROBE TELEMETRY CARD
                val activeProbeTelemetry = editingProfileId?.let { telemetryBySource[it] }
                    ?: telemetryBySource.values.maxByOrNull { it.testedAtMs }
                if (draftTestResult != null || activeProbeTelemetry != null) {
                    LiveConnectionProbeTelemetryCard(
                        testResult = draftTestResult,
                        telemetry = activeProbeTelemetry,
                        accentColor = selectedTypeAccent
                    )
                }
            }

            CloudStudioTab.LIBRARY -> {
                // 7. SEARCHABLE & ALBUM-GROUPED CLOUD AUDIO LIBRARY BROWSER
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

            CloudStudioTab.TELEMETRY -> {
                // 8. PROTOCOL DIAGNOSTICS, CODEC DISTRIBUTION & BATCH OPERATIONS
                CloudTelemetryAndDiagnosticsTab(
                    profiles = profiles,
                    tracksBySource = tracksBySource,
                    telemetryBySource = telemetryBySource,
                    scanProgressBySource = scanProgressBySource,
                    isBatchScanning = isBatchScanningAll,
                    onProbeAll = {
                        triggerHaptic()
                        if (profiles.isEmpty()) {
                            onShowToast("No saved connections to probe")
                            return@CloudTelemetryAndDiagnosticsTab
                        }
                        scope.launch {
                            var okCount = 0
                            for (p in profiles) {
                                val r = BounzeUniversalCloudMediaSourcesEngine.testConnection(p)
                                if (r.ok) okCount++
                            }
                            onShowToast("Probed ${profiles.size} sources • $okCount online")
                        }
                    },
                    onScanAll = {
                        triggerHaptic(strong = true)
                        if (profiles.isEmpty()) {
                            onShowToast("No saved connections to scan")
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
                            onShowToast("Indexed $grandTotal tracks across ${profiles.size} sources")
                        }
                    },
                    onProbeSingle = { profile ->
                        triggerHaptic()
                        scope.launch {
                            val r = BounzeUniversalCloudMediaSourcesEngine.testConnection(profile)
                            onShowToast(
                                if (r.ok) "${profile.displayName}: ${r.latencyMs}ms OK"
                                else "${profile.displayName}: ${r.detailMessage}"
                            )
                        }
                    }
                )
            }
        }
    }
}

// =============================================================================
// 1. HERO HEADER WITH ANIMATED SIGNAL MESH CANVAS
// =============================================================================

@Composable
private fun CloudStudioHeroHeader(
    savedProfileCount: Int,
    indexedTrackCount: Int,
    losslessTrackCount: Int,
    isScanningAny: Boolean,
    accentColor: Color
) {
    val tokens = LocalOrngTokens.current
    val infinite = rememberInfiniteTransition(label = "cloud_mesh")
    val pulsePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_phase"
    )

    val losslessPct = if (indexedTrackCount > 0) {
        ((losslessTrackCount * 100f) / indexedTrackCount).toInt()
    } else {
        0
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(tokens.palette.surface)
            .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(22.dp))
    ) {
        // Subtle animated hardware telemetry grid behind header
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
        ) {
            val w = size.width
            val h = size.height
            val gridColor = tokens.palette.ink.copy(alpha = if (tokens.palette.isDark) 0.055f else 0.06f)
            val step = 28f
            var x = 0f
            while (x < w) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                x += step
            }
            var y = 0f
            while (y < h) {
                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                y += step
            }

            // Right-side signal constellation nodes
            val cx = w - 68f
            val cy = h * 0.44f
            val ringRadius = 18f + pulsePhase * 34f
            val ringAlpha = (1f - pulsePhase).coerceIn(0f, 1f) * 0.36f
            drawCircle(
                color = accentColor.copy(alpha = ringAlpha),
                radius = ringRadius,
                center = Offset(cx, cy),
                style = Stroke(width = 2f)
            )
            drawCircle(
                color = accentColor.copy(alpha = 0.22f),
                radius = 22f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.4f)
            )
            val nodeAngles = listOf(0.2f, 1.45f, 2.75f, 4.05f, 5.2f)
            for (a in nodeAngles) {
                val theta = a + pulsePhase * (2f * PI.toFloat()) * 0.15f
                val nx = cx + cos(theta) * 30f
                val ny = cy + sin(theta) * 30f
                drawLine(
                    color = accentColor.copy(alpha = 0.28f),
                    start = Offset(cx, cy),
                    end = Offset(nx, ny),
                    strokeWidth = 1.2f
                )
                drawCircle(
                    color = accentColor.copy(alpha = 0.72f),
                    radius = 3.2f,
                    center = Offset(nx, ny)
                )
            }
            drawCircle(
                color = accentColor,
                radius = 5.5f,
                center = Offset(cx, cy)
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accentColor)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cloud,
                        contentDescription = null,
                        tint = contrastingOnColor(accentColor),
                        modifier = Modifier.size(21.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "UNIVERSAL CLOUD & NAS",
                            color = tokens.palette.ink,
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp,
                            letterSpacing = 0.6.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                        if (isScanningAny) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(accentColor)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "SYNCING",
                                    color = contrastingOnColor(accentColor),
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 9.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    Text(
                        text = "16 PROTOCOLS • DIRECT LOSSLESS STREAMING",
                        color = tokens.palette.inkMuted,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            // Three compact hardware metric cells
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                HeroMetricCell(
                    label = "CONNECTIONS",
                    value = "$savedProfileCount",
                    accent = accentColor,
                    modifier = Modifier.weight(1f)
                )
                HeroMetricCell(
                    label = "INDEXED TRACKS",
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
}

@Composable
private fun HeroMetricCell(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val resolvedAccent = readableAccent(accent, tokens.palette.isDark)
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.palette.surface2)
            .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            color = tokens.palette.inkMuted,
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
        )
        Text(
            text = value,
            color = resolvedAccent,
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.Black,
            fontSize = 15.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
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
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.palette.surface2)
            .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
            .padding(5.dp)
    ) {
        CloudStudioTab.entries.forEach { tab ->
            val selected = tab == activeTab
            val badgeText = when (tab) {
                CloudStudioTab.SOURCES -> "$savedCount"
                CloudStudioTab.LIBRARY -> "$trackCount"
                CloudStudioTab.TELEMETRY -> "$probeCount"
            }
            val bg by animateColorAsState(
                targetValue = if (selected) tokens.palette.accent else Color.Transparent,
                label = "tab_bg"
            )
            val fg = if (selected) contrastingOnColor(tokens.palette.accent) else tokens.palette.ink
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(11.dp))
                    .background(bg)
                    .clickable { onSelectTab(tab) }
                    .padding(vertical = 9.dp, horizontal = 6.dp)
            ) {
                Text(
                    text = tab.label,
                    color = fg,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(5.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (selected) fg.copy(alpha = 0.16f) else tokens.palette.surface
                        )
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = badgeText,
                        color = if (selected) fg else tokens.palette.inkMuted,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 9.sp
                    )
                }
            }
        }
    }
}

// =============================================================================
// 3. SAVED CONNECTIONS DECK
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
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "SAVED CONNECTIONS",
                color = tokens.palette.ink,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 11.sp,
                letterSpacing = 0.8.sp
            )
            Text(
                text = "${profiles.size} ACTIVE",
                color = tokens.palette.inkMuted,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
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
                trackCount > 0 -> Color(0xFF38BDF8)
                else -> tokens.palette.inkMuted
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(tokens.palette.surface)
                    .border(
                        width = if (isEditing) 2.dp else 1.4.dp,
                        color = if (isEditing) sourceAccent else tokens.palette.borderColor,
                        shape = RoundedCornerShape(18.dp)
                    )
                    .padding(13.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(11.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(sourceAccent.copy(alpha = 0.16f))
                            .border(1.2.dp, sourceAccent.copy(alpha = 0.55f), RoundedCornerShape(13.dp))
                    ) {
                        CloudSourceGeometricEmblem(
                            type = profile.type,
                            accent = sourceAccent,
                            sizeDp = 26.dp
                        )
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(ledColor)
                            )
                            Text(
                                text = profile.displayName,
                                color = tokens.palette.ink,
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                                softWrap = false,
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(sourceAccent.copy(alpha = 0.18f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = profile.type.protocolBadge,
                                    color = sourceAccent,
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.sp
                                )
                            }
                        }

                        val hostDisplay = profile.effectiveBaseUrl()
                            .removePrefix("https://")
                            .removePrefix("http://")
                            .ifBlank { profile.type.displayName }
                        Text(
                            text = "$hostDisplay • ${profile.rootPathOrFolderId.ifBlank { "/" }}",
                            color = tokens.palette.inkMuted,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "$trackCount TRACKS",
                                color = tokens.palette.ink,
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                            Text(
                                text = formatRelativeSyncTime(profile.lastSyncedAtMs),
                                color = tokens.palette.inkMuted,
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 10.sp
                            )
                            if (telemetry != null) {
                                Text(
                                    text = "${telemetry.latencyMs}ms",
                                    color = if (telemetry.ok) Color(0xFF22C55E) else Color(0xFFEF4444),
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }

                // Real-time scan progress bar if active
                AnimatedVisibility(visible = isScanning) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokens.palette.surface2)
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "INDEXING ${progress?.currentFolder.orEmpty().ifBlank { "/" }}",
                                color = sourceAccent,
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                                softWrap = false,
                            )
                            Text(
                                text = "${progress?.discoveredTracks ?: 0} FOUND",
                                color = tokens.palette.ink,
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                // 1-tap hardware control strip: SCAN, TEST, BROWSE, EDIT, DELETE
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    DeckActionChip(
                        label = if (isScanning) "SCANNING..." else "SCAN",
                        fillColor = sourceAccent,
                        textColor = contrastingOnColor(sourceAccent),
                        busy = isScanning,
                        onClick = { if (!isScanning) onScanProfile(profile) }
                    )
                    DeckActionChip(
                        label = if (isTesting) "PROBING..." else "TEST",
                        fillColor = tokens.palette.surface2,
                        textColor = tokens.palette.ink,
                        borderColor = tokens.palette.borderColor,
                        busy = isTesting,
                        onClick = { if (!isTesting) onTestProfile(profile) }
                    )
                    DeckActionChip(
                        label = "BROWSE",
                        fillColor = tokens.palette.surface2,
                        textColor = tokens.palette.ink,
                        borderColor = tokens.palette.borderColor,
                        onClick = { onBrowseProfile(profile) }
                    )
                    DeckActionChip(
                        label = if (isEditing) "EDITING" else "EDIT",
                        fillColor = if (isEditing) tokens.palette.accent else tokens.palette.surface2,
                        textColor = if (isEditing) contrastingOnColor(tokens.palette.accent) else tokens.palette.ink,
                        borderColor = if (isEditing) tokens.palette.accent else tokens.palette.borderColor,
                        onClick = { onEditProfile(profile) }
                    )
                    if (isConfirmingDelete) {
                        DeckActionChip(
                            label = "CONFIRM REMOVE",
                            fillColor = Color(0xFFDC2626),
                            textColor = Color.White,
                            onClick = { onConfirmDelete(profile) }
                        )
                        DeckActionChip(
                            label = "CANCEL",
                            fillColor = tokens.palette.surface2,
                            textColor = tokens.palette.inkMuted,
                            borderColor = tokens.palette.borderColor,
                            onClick = { onRequestDelete(profile.id) }
                        )
                    } else {
                        DeckActionChip(
                            label = "DELETE",
                            fillColor = Color(0xFFEF4444).copy(alpha = 0.14f),
                            textColor = if (tokens.palette.isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C),
                            borderColor = Color(0xFFEF4444).copy(alpha = 0.45f),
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
            .clip(RoundedCornerShape(10.dp))
            .background(fillColor)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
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
            fontWeight = FontWeight.Black,
            fontSize = 10.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// =============================================================================
// 4. CATEGORY FILTER BAR & 16-SOURCE GEOMETRIC EMBLEM PICKER GRID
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
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "SOURCE DIRECTORY",
                color = tokens.palette.ink,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 11.sp,
                letterSpacing = 0.8.sp
            )
            Text(
                text = "${filteredSources.size} PROTOCOLS",
                color = tokens.palette.inkMuted,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            )
        }

        // Category Filter Chips
        Row(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            CloudCategoryFilter.entries.forEach { filter ->
                val isSelected = filter == categoryFilter
                val bg = if (isSelected) tokens.palette.accent else tokens.palette.surface
                val fg = if (isSelected) contrastingOnColor(tokens.palette.accent) else tokens.palette.ink
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(11.dp))
                        .background(bg)
                        .border(
                            width = 1.2.dp,
                            color = if (isSelected) tokens.palette.accent else tokens.palette.borderColor,
                            shape = RoundedCornerShape(11.dp)
                        )
                        .clickable { onSelectCategory(filter) }
                        .padding(horizontal = 11.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = filter.label.uppercase(Locale.ROOT),
                        color = fg,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp
                    )
                }
            }
        }

        // 2-Column Chunked Source Grid (safe inside any verticalScroll / LazyColumn)
        val rows = remember(filteredSources) { filteredSources.chunked(2) }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { rowItems ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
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
    val cardBg = if (selected) accent.copy(alpha = if (tokens.palette.isDark) 0.17f else 0.13f) else tokens.palette.surface
    val borderCol = if (selected) accent else tokens.palette.borderColor

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        modifier = modifier
            .clip(RoundedCornerShape(15.dp))
            .background(cardBg)
            .border(if (selected) 2.dp else 1.2.dp, borderCol, RoundedCornerShape(15.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.18f))
                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
        ) {
            CloudSourceGeometricEmblem(
                type = type,
                accent = accent,
                sizeDp = 22.dp
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = type.displayName,
                    color = tokens.palette.ink,
                    fontFamily = tokens.bodyFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                    softWrap = false,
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
                            fontWeight = FontWeight.Black,
                            fontSize = 8.5.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Text(
                text = "${type.protocolBadge} • :${type.defaultPort}",
                color = if (selected) accent else tokens.palette.inkMuted,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
        }
    }
}

// =============================================================================
// 5. BESPOKE COMPOSE CANVAS GEOMETRIC EMBLEMS (ALL 16 SOURCES)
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
    // Dual stacked NAS drive bays + status LEDs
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
    // Tri-node cloud bridge with center relay hub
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
    // Faceted 3-ribbon Drive triangle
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
    // Crystalline triangular teardrop prism (outer + inner nested)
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
    // Chamfered diamond badge with centered play glyph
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
    // Concentric vinyl grooves + acoustic center spindle
    val c = Offset(w * 0.5f, h * 0.5f)
    drawCircle(accent, radius = w * 0.42f, center = c, style = Stroke(width = stroke))
    drawCircle(dim, radius = w * 0.28f, center = c, style = Stroke(width = stroke * 0.85f))
    drawCircle(accent, radius = w * 0.13f, center = c)
    // Tonearm slash
    drawLine(
        color = accent,
        start = Offset(w * 0.72f, h * 0.18f),
        end = Offset(w * 0.62f, h * 0.46f),
        strokeWidth = stroke,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawPlexChevronEmblem(w: Float, h: Float, accent: Color) {
    // Bold iconic forward chevron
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
    // Three upright shelf books + acoustic soundwave arc
    drawRoundRect(accent, Offset(w * 0.14f, h * 0.2f), Size(w * 0.18f, h * 0.66f), CornerRadius(3f, 3f))
    drawRoundRect(dim, Offset(w * 0.37f, h * 0.26f), Size(w * 0.18f, h * 0.6f), CornerRadius(3f, 3f))
    rotate(degrees = -12f, pivot = Offset(w * 0.72f, h * 0.56f)) {
        drawRoundRect(accent, Offset(w * 0.64f, h * 0.24f), Size(w * 0.17f, h * 0.62f), CornerRadius(3f, 3f))
    }
    drawLine(accent, Offset(w * 0.1f, h * 0.88f), Offset(w * 0.9f, h * 0.88f), stroke, StrokeCap.Round)
}

private fun DrawScope.drawNextcloudRingsEmblem(w: Float, h: Float, accent: Color, stroke: Float) {
    // Triple interlocking Nextcloud rings
    drawCircle(accent, radius = w * 0.16f, center = Offset(w * 0.2f, h * 0.52f), style = Stroke(width = stroke))
    drawCircle(accent, radius = w * 0.25f, center = Offset(w * 0.5f, h * 0.52f), style = Stroke(width = stroke * 1.1f))
    drawCircle(accent, radius = w * 0.16f, center = Offset(w * 0.8f, h * 0.52f), style = Stroke(width = stroke))
}

private fun DrawScope.drawDropboxDiamondEmblem(w: Float, h: Float, accent: Color, dim: Color) {
    // Geometric faceted open-box diamonds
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
    // Layered twin cumulus cloud geometry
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
    // Precision vault hexagon with inner keyway ring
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
    // Isometric object storage bucket cube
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
    // Directory index brackets + forward slash
    drawLine(accent, Offset(w * 0.28f, h * 0.22f), Offset(w * 0.12f, h * 0.5f), stroke, StrokeCap.Round)
    drawLine(accent, Offset(w * 0.12f, h * 0.5f), Offset(w * 0.28f, h * 0.78f), stroke, StrokeCap.Round)
    drawLine(accent, Offset(w * 0.72f, h * 0.22f), Offset(w * 0.88f, h * 0.5f), stroke, StrokeCap.Round)
    drawLine(accent, Offset(w * 0.88f, h * 0.5f), Offset(w * 0.72f, h * 0.78f), stroke, StrokeCap.Round)
    drawLine(dim, Offset(w * 0.6f, h * 0.18f), Offset(w * 0.4f, h * 0.82f), stroke * 1.1f, StrokeCap.Round)
}

private fun DrawScope.drawAListPrismEmblem(w: Float, h: Float, accent: Color, dim: Color, stroke: Float) {
    // Multi-cloud split router A-prism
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
    // Vertical 3-bay RAID tower chassis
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
// 6. SMART DYNAMIC CONNECTION FORM + QUICK-FILL PRESETS
// =============================================================================

@Composable
private fun CloudDynamicConnectionFormCard(
    editingProfileId: String?,
    selectedType: CloudSourceType,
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
    onApplyPreset: (CloudQuickPreset) -> Unit,
    onTestDraft: () -> Unit,
    onSaveOnly: () -> Unit,
    onSaveAndScan: () -> Unit,
    onResetForm: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val spec = remember(selectedType) { buildFieldSpecForSource(selectedType) }
    val sourceAccent = readableAccent(Color(selectedType.accentHex), tokens.palette.isDark)

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(tokens.palette.surface)
            .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(20.dp))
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
                    .clip(RoundedCornerShape(12.dp))
                    .background(sourceAccent.copy(alpha = 0.16f))
                    .border(1.2.dp, sourceAccent, RoundedCornerShape(12.dp))
            ) {
                CloudSourceGeometricEmblem(
                    type = selectedType,
                    accent = sourceAccent,
                    sizeDp = 24.dp
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (editingProfileId != null) {
                        "EDIT ${selectedType.displayName.uppercase(Locale.ROOT)}"
                    } else {
                        "CONNECT ${selectedType.displayName.uppercase(Locale.ROOT)}"
                    },
                    color = tokens.palette.ink,
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
                Text(
                    text = selectedType.authHint,
                    color = tokens.palette.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(tokens.palette.surface2)
                    .border(1.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                    .clickable(onClick = onResetForm)
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "RESET",
                    color = tokens.palette.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Quick-Fill Preset Strip
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = "QUICK-FILL PRESETS",
                color = tokens.palette.inkMuted,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 9.5.sp,
                letterSpacing = 0.7.sp
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                BounzeUniversalCloudMediaSourcesEngine.quickPresets.forEach { preset ->
                    val presetAccent = readableAccent(Color(preset.type.accentHex), tokens.palette.isDark)
                    val isMatchingType = preset.type == selectedType
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                if (isMatchingType) presetAccent.copy(alpha = 0.16f) else tokens.palette.surface2
                            )
                            .border(
                                width = 1.dp,
                                color = if (isMatchingType) presetAccent else tokens.palette.borderColor,
                                shape = RoundedCornerShape(9.dp)
                            )
                            .clickable { onApplyPreset(preset) }
                            .padding(horizontal = 9.dp, vertical = 6.dp)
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
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        // Dynamic Fields
        CloudStudioTextField(
            label = "CONNECTION LABEL",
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
                placeholder = spec.usernamePlaceholder,
                onValueChange = onUsernameChange,
                accent = sourceAccent
            )
        }

        if (spec.showSecret) {
            CloudStudioTextField(
                label = spec.secretLabel,
                value = secretOrToken,
                placeholder = spec.secretPlaceholder,
                onValueChange = onSecretChange,
                accent = sourceAccent,
                isSecret = !revealSecret,
                trailingBadge = if (revealSecret) "HIDE" else "SHOW",
                onTrailingClick = onToggleRevealSecret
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

        // Primary Hardware Action Row
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            // TEST PROBE
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(0.9f)
                    .clip(RoundedCornerShape(13.dp))
                    .background(tokens.palette.surface2)
                    .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(13.dp))
                    .clickable(enabled = !isTesting && !isSavingAndScanning, onClick = onTestDraft)
                    .padding(vertical = 12.dp, horizontal = 8.dp)
            ) {
                if (isTesting) {
                    CircularProgressIndicator(
                        color = sourceAccent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        tint = sourceAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                }
                Text(
                    text = if (isTesting) "PROBING" else "TEST",
                    color = tokens.palette.ink,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp
                )
            }

            // SAVE ONLY
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(0.75f)
                    .clip(RoundedCornerShape(13.dp))
                    .background(tokens.palette.surface2)
                    .border(1.4.dp, sourceAccent.copy(alpha = 0.65f), RoundedCornerShape(13.dp))
                    .clickable(enabled = !isSavingAndScanning, onClick = onSaveOnly)
                    .padding(vertical = 12.dp, horizontal = 8.dp)
            ) {
                Text(
                    text = "SAVE",
                    color = sourceAccent,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp
                )
            }

            // SAVE & SCAN
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1.35f)
                    .clip(RoundedCornerShape(13.dp))
                    .background(sourceAccent)
                    .clickable(enabled = !isSavingAndScanning && !isTesting, onClick = onSaveAndScan)
                    .padding(vertical = 12.dp, horizontal = 10.dp)
            ) {
                if (isSavingAndScanning) {
                    CircularProgressIndicator(
                        color = contrastingOnColor(sourceAccent),
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = contrastingOnColor(sourceAccent),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                }
                Text(
                    text = if (isSavingAndScanning) "SCANNING..." else "SAVE & SCAN",
                    color = contrastingOnColor(sourceAccent),
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp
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
    trailingBadge: String? = null,
    onTrailingClick: (() -> Unit)? = null
) {
    val tokens = LocalOrngTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            color = tokens.palette.inkMuted,
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 9.5.sp,
            letterSpacing = 0.6.sp
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.palette.surface2)
                .border(1.2.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = tokens.palette.inkMuted.copy(alpha = 0.65f),
                        fontFamily = tokens.monoFont,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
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
                        fontSize = 12.5.sp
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
            if (trailingBadge != null && onTrailingClick != null) {
                Box(
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(accent.copy(alpha = 0.16f))
                        .clickable(onClick = onTrailingClick)
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = trailingBadge,
                        color = accent,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.sp
                    )
                }
            }
        }
    }
}

// =============================================================================
// 7. LIVE CONNECTION PROBE TELEMETRY CARD
// =============================================================================

@Composable
private fun LiveConnectionProbeTelemetryCard(
    testResult: CloudConnectionTestResult?,
    telemetry: CloudProbeTelemetry?,
    accentColor: Color
) {
    val tokens = LocalOrngTokens.current
    val ok = testResult?.ok ?: telemetry?.ok ?: false
    val latencyMs = testResult?.latencyMs ?: telemetry?.latencyMs ?: 0L
    val serverBanner = testResult?.serverBanner ?: telemetry?.serverBanner ?: "PROBE"
    val previewCount = testResult?.trackPreviewCount ?: telemetry?.trackPreviewCount ?: 0
    val detail = testResult?.detailMessage ?: telemetry?.detailMessage.orEmpty()
    val byteRangeOk = telemetry?.supportsByteRangeSeek ?: ok
    val statusCode = telemetry?.httpStatusCode ?: 0
    val authSummary = telemetry?.authModeSummary.orEmpty()

    val statusColor = if (ok) Color(0xFF22C55E) else Color(0xFFEF4444)
    val latencyColor = when {
        !ok -> Color(0xFFEF4444)
        latencyMs < 75L -> Color(0xFF22C55E)
        latencyMs < 260L -> Color(0xFF38BDF8)
        latencyMs < 700L -> Color(0xFFF59E0B)
        else -> Color(0xFFEF4444)
    }
    val latencyFraction = when {
        !ok -> 1f
        latencyMs <= 0L -> 0.1f
        else -> (latencyMs.toFloat() / 900f).coerceIn(0.08f, 1f)
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(tokens.palette.surface)
            .border(1.6.dp, statusColor.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                )
                Text(
                    text = if (ok) "PROBE ONLINE" else "PROBE FAILED",
                    color = statusColor,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                    letterSpacing = 0.7.sp
                )
            }
            Text(
                text = serverBanner,
                color = tokens.palette.ink,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
        }

        // Telemetry metric strip
        Row(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            TelemetryPill(
                label = "LATENCY",
                value = "${latencyMs}ms",
                valueColor = latencyColor,
                modifier = Modifier.weight(1f)
            )
            TelemetryPill(
                label = "BYTE-RANGE",
                value = if (byteRangeOk) "206 SEEK OK" else "NONE",
                valueColor = if (byteRangeOk) Color(0xFF22C55E) else tokens.palette.inkMuted,
                modifier = Modifier.weight(1.1f)
            )
            TelemetryPill(
                label = "ITEMS",
                value = "$previewCount",
                valueColor = accentColor,
                modifier = Modifier.weight(0.8f)
            )
        }

        // Latency meter bar canvas
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
        ) {
            drawRoundRect(
                color = tokens.palette.surface2,
                size = size,
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(latencyColor.copy(alpha = 0.7f), latencyColor)),
                size = Size(size.width * latencyFraction, size.height),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }

        // Diagnostic summary & protocol metadata
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = detail.ifBlank { "Connection probe completed" },
                color = tokens.palette.inkMuted,
                fontFamily = tokens.bodyFont,
                fontWeight = FontWeight.Medium,
                fontSize = 11.5.sp,
                modifier = Modifier.weight(1f)
            )
            if (statusCode > 0 || authSummary.isNotBlank()) {
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(tokens.palette.surface2)
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = buildString {
                            if (statusCode > 0) append("HTTP ").append(statusCode)
                            if (authSummary.isNotBlank()) {
                                if (isNotEmpty()) append(" • ")
                                append(authSummary)
                            }
                        },
                        color = tokens.palette.inkMuted,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryPill(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(tokens.palette.surface2)
            .padding(horizontal = 9.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            color = tokens.palette.inkMuted,
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 8.5.sp
        )
        Text(
            text = value,
            color = valueColor,
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.Black,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
        )
    }
}

// =============================================================================
// 8. SEARCHABLE & ALBUM-GROUPED CLOUD AUDIO LIBRARY BROWSER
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
                label = "ALL SOURCES ($allTotal)",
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
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.palette.surface)
                    .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = tokens.palette.inkMuted,
                    modifier = Modifier.size(17.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Search track, artist, album, FLAC...",
                            color = tokens.palette.inkMuted.copy(alpha = 0.7f),
                            fontFamily = tokens.bodyFont,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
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
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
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
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        // View Toggle (ALL TRACKS vs ALBUMS) + Sort Cycle
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(11.dp))
                    .background(tokens.palette.surface2)
                    .border(1.dp, tokens.palette.borderColor, RoundedCornerShape(11.dp))
                    .padding(3.dp)
            ) {
                CloudLibraryViewMode.entries.forEach { mode ->
                    val active = mode == viewMode
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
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
                            fontWeight = FontWeight.Black,
                            fontSize = 9.5.sp
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(tokens.palette.surface)
                    .border(1.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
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
                    text = sortMode.label.uppercase(Locale.ROOT),
                    color = tokens.palette.ink,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp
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
                            fontWeight = FontWeight.Black,
                            fontSize = 9.5.sp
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
            // Albums 2-Column Grid + Inline Expanded Album Tracklist Drawer
            val albumRows = remember(groupedAlbums) { groupedAlbums.chunked(2) }
            Text(
                text = "${groupedAlbums.size} ALBUMS • ${filteredTracks.size} TRACKS",
                color = tokens.palette.inkMuted,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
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

                    // If either album in this row is expanded, render its track drawer directly below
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
            // Flat Track List View with Chunked Pagination
            val visibleTracks = remember(filteredTracks, visibleLimit) {
                filteredTracks.take(visibleLimit)
            }
            Text(
                text = "SHOWING ${visibleTracks.size} OF ${filteredTracks.size} TRACKS",
                color = tokens.palette.inkMuted,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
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
                        .clip(RoundedCornerShape(13.dp))
                        .background(tokens.palette.surface)
                        .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(13.dp))
                        .clickable(onClick = onLoadMoreTracks)
                        .padding(vertical = 12.dp)
                ) {
                    Text(
                        text = "SHOW +40 MORE (${filteredTracks.size - visibleTracks.size} REMAINING)",
                        color = tokens.palette.accent,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp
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
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent else tokens.palette.surface)
            .border(
                1.2.dp,
                if (selected) accent else tokens.palette.borderColor,
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Text(
            text = label.uppercase(Locale.ROOT),
            color = if (selected) contrastingOnColor(accent) else tokens.palette.ink,
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.Black,
            fontSize = 10.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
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
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.palette.surface)
            .border(
                width = if (expanded) 2.dp else 1.2.dp,
                color = if (expanded) sourceAccent else tokens.palette.borderColor,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(9.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp))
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
            // Top-left codec badge
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        if (isLosslessAlbum) Color(0xFF16A34A) else Color(0xCC0F172A)
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = album.primaryCodec,
                    color = Color.White,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 8.5.sp
                )
            }
            // Bottom-right track count pill
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xD90A0D12))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "${album.tracks.size} TRK",
                    color = Color.White,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.5.sp
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = album.albumTitle,
                color = tokens.palette.ink,
                fontFamily = tokens.bodyFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
            Text(
                text = album.artistName,
                color = tokens.palette.inkMuted,
                fontFamily = tokens.bodyFont,
                fontWeight = FontWeight.Medium,
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
            val sizeLabel = BounzeUniversalCloudMediaSourcesEngine.formatBytesReadable(album.totalSizeBytes)
            Text(
                text = buildString {
                    append(album.sourceType.protocolBadge)
                    if (sizeLabel.isNotBlank()) append(" • ").append(sizeLabel)
                },
                color = sourceAccent,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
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
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.palette.surface2)
            .border(1.6.dp, sourceAccent, RoundedCornerShape(16.dp))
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
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
                Text(
                    text = "${album.artistName} • ${album.tracks.size} TRACKS",
                    color = tokens.palette.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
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
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.palette.surface)
            .border(1.1.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
            .clickable(enabled = !isResolving, onClick = onPlay)
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        // Cover Art Thumbnail
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(10.dp))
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
                        fontWeight = FontWeight.Black,
                        fontSize = 8.sp
                    )
                }
            }
        }

        // Metadata
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = track.title,
                color = tokens.palette.ink,
                fontFamily = tokens.bodyFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
            Text(
                text = "${track.displayArtist} • ${track.displayAlbum}",
                color = tokens.palette.inkMuted,
                fontFamily = tokens.bodyFont,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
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
                        fontWeight = FontWeight.Black,
                        fontSize = 8.5.sp
                    )
                }
                val sizeStr = BounzeUniversalCloudMediaSourcesEngine.formatBytesReadable(track.sizeBytes)
                if (sizeStr.isNotBlank()) {
                    Text(
                        text = sizeStr,
                        color = tokens.palette.inkMuted,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp
                    )
                }
                val durStr = BounzeUniversalCloudMediaSourcesEngine.formatDurationReadable(track.durationMs)
                if (durStr.isNotBlank()) {
                    Text(
                        text = durStr,
                        color = tokens.palette.inkMuted,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp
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
                            fontWeight = FontWeight.Black,
                            fontSize = 8.sp
                        )
                    }
                }
            }
        }

        // Play Trigger Button
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(sourceAccent)
                .clickable(enabled = !isResolving, onClick = onPlay)
        ) {
            if (isResolving) {
                CircularProgressIndicator(
                    color = contrastingOnColor(sourceAccent),
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(15.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play",
                    tint = contrastingOnColor(sourceAccent),
                    modifier = Modifier.size(20.dp)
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
        val darkBase = Color(0xFF121620)
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(darkBase, accent.copy(alpha = 0.38f), darkBase),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )
        val cx = w * 0.5f
        val cy = h * 0.5f
        val maxR = minOf(w, h) * 0.42f
        drawCircle(accent.copy(alpha = 0.26f), radius = maxR, center = Offset(cx, cy), style = Stroke(width = 1.5f))
        drawCircle(accent.copy(alpha = 0.38f), radius = maxR * 0.65f, center = Offset(cx, cy), style = Stroke(width = 1.2f))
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
            .clip(RoundedCornerShape(18.dp))
            .background(tokens.palette.surface)
            .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
            .padding(22.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(tokens.palette.surface2)
        ) {
            Icon(
                imageVector = if (hasSearchFilter) Icons.Rounded.Search else Icons.Rounded.Storage,
                contentDescription = null,
                tint = tokens.palette.accent,
                modifier = Modifier.size(24.dp)
            )
        }
        Text(
            text = when {
                hasSearchFilter -> "NO MATCHING TRACKS"
                hasSavedProfiles -> "LIBRARY NOT SCANNED YET"
                else -> "NO CLOUD SOURCES CONNECTED"
            },
            color = tokens.palette.ink,
            fontFamily = tokens.displayFont,
            fontWeight = FontWeight.Black,
            fontSize = 14.sp
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (hasSearchFilter) {
                DeckActionChip(
                    label = "CLEAR FILTERS",
                    fillColor = tokens.palette.accent,
                    textColor = contrastingOnColor(tokens.palette.accent),
                    onClick = onClearFilters
                )
            } else if (hasSavedProfiles) {
                DeckActionChip(
                    label = "SCAN SAVED SOURCES",
                    fillColor = tokens.palette.accent,
                    textColor = contrastingOnColor(tokens.palette.accent),
                    onClick = onScanNow
                )
            } else {
                DeckActionChip(
                    label = "ADD SOURCE",
                    fillColor = tokens.palette.accent,
                    textColor = contrastingOnColor(tokens.palette.accent),
                    onClick = onJumpToConnect
                )
            }
        }
    }
}

// =============================================================================
// 9. PROTOCOL DIAGNOSTICS, CODEC DISTRIBUTION & BATCH OPERATIONS TAB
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
                .clip(RoundedCornerShape(18.dp))
                .background(tokens.palette.surface)
                .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
                .padding(14.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "FLEET OPERATIONS",
                    color = tokens.palette.ink,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                    letterSpacing = 0.7.sp
                )
                Text(
                    text = BounzeUniversalCloudMediaSourcesEngine.formatBytesReadable(totalBytes).ifBlank { "0 B" },
                    color = tokens.palette.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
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
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.palette.surface2)
                        .border(1.2.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                        .clickable(onClick = onProbeAll)
                        .padding(vertical = 11.dp)
                ) {
                    Text(
                        text = "PROBE ALL (${profiles.size})",
                        color = tokens.palette.ink,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.5.sp
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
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
                        text = if (isBatchScanning) "SCANNING..." else "SCAN ALL",
                        color = contrastingOnColor(tokens.palette.accent),
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.5.sp
                    )
                }
            }
        }

        // Codec Spectrum Distribution Canvas Card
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
                    .clip(RoundedCornerShape(18.dp))
                    .background(tokens.palette.surface)
                    .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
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
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "CODEC DISTRIBUTION",
                            color = tokens.palette.ink,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp
                        )
                    }
                    Text(
                        text = "${allTracks.size} TRACKS",
                        color = tokens.palette.inkMuted,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }

                // Stacked horizontal spectrum bar
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(7.dp))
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                                fontSize = 9.5.sp
                            )
                        }
                    }
                }
            }
        }

        // Per-Source Probe Matrix
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "PROTOCOL PROBE MATRIX",
                color = tokens.palette.ink,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 11.sp,
                letterSpacing = 0.7.sp
            )

            if (profiles.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.palette.surface)
                        .border(1.2.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                        .padding(18.dp)
                ) {
                    Text(
                        text = "NO SAVED PROFILES",
                        color = tokens.palette.inkMuted,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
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
                            .clip(RoundedCornerShape(14.dp))
                            .background(tokens.palette.surface)
                            .border(1.2.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                            .clickable { onProbeSingle(profile) }
                            .padding(12.dp)
                    ) {
                        CloudSourceGeometricEmblem(
                            type = profile.type,
                            accent = accent,
                            sizeDp = 24.dp
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = profile.displayName,
                                color = tokens.palette.ink,
                                fontFamily = tokens.bodyFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                            Text(
                                text = when {
                                    scan?.isScanning == true -> "Scanning (${scan.discoveredTracks} found)..."
                                    t != null -> "${t.serverBanner} • ${t.authModeSummary}"
                                    else -> "${profile.type.protocolBadge} • Tap to probe"
                                },
                                color = tokens.palette.inkMuted,
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 9.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                        }
                        if (t != null) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (t.ok) "${t.latencyMs}ms" else "ERR",
                                    color = if (t.ok) Color(0xFF22C55E) else Color(0xFFEF4444),
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = if (t.supportsByteRangeSeek) "206 OK" else "STD",
                                    color = tokens.palette.inkMuted,
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.5.sp
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = "Probe",
                                tint = accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
