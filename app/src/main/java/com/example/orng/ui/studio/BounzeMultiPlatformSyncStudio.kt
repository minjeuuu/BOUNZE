package com.example.orng.ui.studio

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.auth.BounzeConnectedPlatformStreamBridge
import com.example.orng.auth.BounzeMultiPlatformSyncEngine
import com.example.orng.auth.BounzeMultiPlatformSyncEngine.SyncPlatform
import com.example.orng.auth.BounzeUniversalPlatformWebLoginDialog
import com.example.orng.auth.BounzeUniversalPlatformWebLoginSpec
import com.example.orng.ui.BounzeFullBleedDialog
import com.example.orng.ui.BrutalModalTopHeader
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.launch

private enum class PlatformSyncTab(val label: String) {
    CONNECTED("Connected"),
    STREAMING("Streaming"),
    HI_RES("Hi-Res"),
    GLOBAL_SOCIAL("Global & Social"),
}

private data class PlatformGuideMeta(
    val shortCode: String,
    val accent: Color,
    val syncsSummary: String,
    val capabilities: List<String>,
    val serverPlaceholder: String = "https://music.yourdomain.com",
    val secretLabel: String = "Password or API Key",
    val secretPlaceholder: String = "Enter password or API key",
    val helperNote: String = "",
)

private fun platformGuideFor(platform: SyncPlatform): PlatformGuideMeta = when (platform) {
    SyncPlatform.YOUTUBE_MUSIC -> PlatformGuideMeta(
        shortCode = "YT",
        accent = Color(0xFFFF3B30),
        syncsSummary = "Syncs playlists, liked songs, library, and recommendations.",
        capabilities = listOf("Playlists", "Likes", "Library", "Algorithm"),
    )
    SyncPlatform.SPOTIFY -> PlatformGuideMeta(
        shortCode = "SP",
        accent = Color(0xFF1DB954),
        syncsSummary = "Syncs playlists, liked tracks, and listening taste profile.",
        capabilities = listOf("Playlists", "Likes", "Library", "Algorithm"),
    )
    SyncPlatform.APPLE_MUSIC -> PlatformGuideMeta(
        shortCode = "AM",
        accent = Color(0xFFFA2D48),
        syncsSummary = "Syncs Apple Music playlists, library albums, and favorites.",
        capabilities = listOf("Playlists", "Likes", "Library"),
    )
    SyncPlatform.DEEZER -> PlatformGuideMeta(
        shortCode = "DZ",
        accent = Color(0xFFA238FF),
        syncsSummary = "Syncs favorites, playlists, and Flow taste seeds.",
        capabilities = listOf("Playlists", "Likes", "Algorithm"),
    )
    SyncPlatform.SOUNDCLOUD -> PlatformGuideMeta(
        shortCode = "SC",
        accent = Color(0xFFFF6B00),
        syncsSummary = "Syncs liked tracks, sets, and reposted mixes.",
        capabilities = listOf("Playlists", "Likes", "Mixes"),
    )
    SyncPlatform.TIDAL -> PlatformGuideMeta(
        shortCode = "TD",
        accent = Color(0xFF38BDF8),
        syncsSummary = "Syncs Hi-Res studio library, mixes, and favorite albums.",
        capabilities = listOf("Hi-Res", "Playlists", "Likes"),
    )
    SyncPlatform.QOBUZ -> PlatformGuideMeta(
        shortCode = "QB",
        accent = Color(0xFF60A5FA),
        syncsSummary = "Syncs 24-bit FLAC favorites, playlists, and purchases.",
        capabilities = listOf("Hi-Res", "Playlists", "Library"),
    )
    SyncPlatform.NAVIDROME -> PlatformGuideMeta(
        shortCode = "NV",
        accent = Color(0xFF3B82F6),
        syncsSummary = "Connects your private Navidrome, Subsonic, or Airsonic library.",
        capabilities = listOf("Library", "Playlists", "Scrobbles"),
        serverPlaceholder = "http://192.168.1.100:4533",
        secretLabel = "Password",
        secretPlaceholder = "Your Subsonic account password",
        helperNote = "Works with Navidrome, Subsonic, Airsonic, and Gonic servers.",
    )
    SyncPlatform.JELLYFIN -> PlatformGuideMeta(
        shortCode = "JF",
        accent = Color(0xFFAA5CC3),
        syncsSummary = "Streams and syncs your self-hosted Jellyfin music library.",
        capabilities = listOf("Library", "Playlists", "Hi-Res"),
        serverPlaceholder = "http://192.168.1.100:8096",
        secretLabel = "Password or API Key",
        secretPlaceholder = "Dashboard API key or password",
        helperNote = "Use your Jellyfin username + password, or paste an API key from Dashboard -> API Keys.",
    )
    SyncPlatform.PLEX -> PlatformGuideMeta(
        shortCode = "PX",
        accent = Color(0xFFE5A00D),
        syncsSummary = "Connects your personal Plex music vault and playlists.",
        capabilities = listOf("Library", "Playlists", "Hi-Res"),
        serverPlaceholder = "http://192.168.1.100:32400",
        secretLabel = "X-Plex-Token",
        secretPlaceholder = "Your Plex access token",
        helperNote = "Enter your Plex server address (usually port 32400) and X-Plex-Token.",
    )
    SyncPlatform.AUDIOBOOKSHELF -> PlatformGuideMeta(
        shortCode = "AB",
        accent = Color(0xFFF59E0B),
        syncsSummary = "Syncs audiobooks, chapters, and podcasts from your server.",
        capabilities = listOf("Library", "Chapters", "Bookmarks"),
        serverPlaceholder = "http://192.168.1.100:13378",
        secretLabel = "API Bearer Token",
        secretPlaceholder = "Settings -> Users -> API Token",
        helperNote = "Copy your API token from Audiobookshelf Settings -> Users.",
    )
    SyncPlatform.LAST_FM -> PlatformGuideMeta(
        shortCode = "LF",
        accent = Color(0xFFD51007),
        syncsSummary = "Syncs scrobble history, top artists, and taste profile.",
        capabilities = listOf("Scrobbles", "History", "Algorithm"),
    )
    SyncPlatform.LISTENBRAINZ -> PlatformGuideMeta(
        shortCode = "LB",
        accent = Color(0xFFE9A03B),
        syncsSummary = "Open-source scrobbling, listening stats, and weekly playlists.",
        capabilities = listOf("Scrobbles", "Playlists", "Stats"),
    )
    SyncPlatform.NETEASE -> PlatformGuideMeta(
        shortCode = "NE",
        accent = Color(0xFFE60026),
        syncsSummary = "Syncs NetEase Cloud playlists, liked songs, and daily mixes.",
        capabilities = listOf("Playlists", "Likes", "Regional"),
    )
    SyncPlatform.QQ_MUSIC -> PlatformGuideMeta(
        shortCode = "QQ",
        accent = Color(0xFF31C27C),
        syncsSummary = "Syncs QQ Music playlists, favorites, and C-Pop catalog.",
        capabilities = listOf("Playlists", "Likes", "Regional"),
    )
    SyncPlatform.JIOSAAVN -> PlatformGuideMeta(
        shortCode = "JS",
        accent = Color(0xFF2BC5B4),
        syncsSummary = "Syncs JioSaavn playlists, liked songs, and South Asian catalog.",
        capabilities = listOf("Playlists", "Likes", "Regional"),
    )
}

private val STREAMING_PLATFORMS = listOf(
    SyncPlatform.YOUTUBE_MUSIC,
    SyncPlatform.SPOTIFY,
    SyncPlatform.APPLE_MUSIC,
    SyncPlatform.DEEZER,
    SyncPlatform.SOUNDCLOUD,
)

private val HI_RES_PLATFORMS = listOf(
    SyncPlatform.TIDAL,
    SyncPlatform.QOBUZ,
    SyncPlatform.NAVIDROME,
    SyncPlatform.JELLYFIN,
    SyncPlatform.PLEX,
    SyncPlatform.AUDIOBOOKSHELF,
)

private val GLOBAL_SOCIAL_PLATFORMS = listOf(
    SyncPlatform.LAST_FM,
    SyncPlatform.LISTENBRAINZ,
    SyncPlatform.NETEASE,
    SyncPlatform.QQ_MUSIC,
    SyncPlatform.JIOSAAVN,
)

private fun syncContrastInk(bg: Color): Color =
    if (bg.luminance() > 0.45f) Color(0xFF0E1014) else Color(0xFFF7F7F5)

private fun syncReadableAccent(raw: Color, isDark: Boolean): Color {
    return if (isDark) {
        if (raw.luminance() < 0.22f) {
            Color(
                red = (raw.red + 0.30f).coerceAtMost(1f),
                green = (raw.green + 0.30f).coerceAtMost(1f),
                blue = (raw.blue + 0.30f).coerceAtMost(1f),
                alpha = 1f,
            )
        } else raw
    } else {
        if (raw.luminance() > 0.62f) {
            Color(
                red = (raw.red * 0.62f).coerceIn(0f, 1f),
                green = (raw.green * 0.62f).coerceIn(0f, 1f),
                blue = (raw.blue * 0.62f).coerceIn(0f, 1f),
                alpha = 1f,
            )
        } else raw
    }
}

private fun formatSyncedAgo(epochMs: Long): String {
    if (epochMs <= 0L) return "Ready"
    val diffSec = ((System.currentTimeMillis() - epochMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "Just now"
        diffSec < 3600L -> "${diffSec / 60L}m ago"
        diffSec < 86_400L -> "${diffSec / 3600L}h ago"
        else -> "${diffSec / 86_400L}d ago"
    }
}

/**
 * Interactive 16-Platform Account & Library Sync Studio.
 *
 * Groups all 16 music streaming, Hi-Res, self-hosted, and social scrobbling platforms into
 * four clean tabs (`Connected`, `Streaming`, `Hi-Res`, `Global & Social`) with 1-tap official
 * in-app WebView sign-in, plain-English sync summaries, and instant per-service Sync & Disconnect.
 */
@Composable
fun BounzeMultiPlatformSyncDialog(
    onDismiss: () -> Unit,
    onShowToast: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val view = LocalView.current
    val tokens = LocalOrngTokens.current
    val scope = rememberCoroutineScope()

    val accounts by BounzeMultiPlatformSyncEngine.accounts.collectAsState()
    val fullBundles by BounzeConnectedPlatformStreamBridge.bundlesByPlatform.collectAsState()
    val activeSyncing by BounzeConnectedPlatformStreamBridge.activeSyncPlatforms.collectAsState()

    var activeTab by remember { mutableStateOf(PlatformSyncTab.STREAMING) }
    var expandedPlatform by remember { mutableStateOf<SyncPlatform?>(null) }
    var webLoginTarget by remember { mutableStateOf<SyncPlatform?>(null) }
    var syncingPlatform by remember { mutableStateOf<SyncPlatform?>(null) }
    var isSyncingAll by remember { mutableStateOf(false) }
    var statusNotice by remember { mutableStateOf<String?>(null) }
    var statusNoticeIsError by remember { mutableStateOf(false) }

    // Inline form state for the currently expanded platform (server auth or optional manual auth)
    var serverInput by remember { mutableStateOf("") }
    var usernameInput by remember { mutableStateOf("") }
    var tokenInput by remember { mutableStateOf("") }
    var revealSecret by remember { mutableStateOf(false) }
    var showManualForWeb by remember { mutableStateOf(false) }

    fun haptic(strong: Boolean = false) {
        view.performHapticFeedback(
            if (strong) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.CLOCK_TICK
        )
    }

    fun prepareFormFor(platform: SyncPlatform) {
        val existing = accounts[platform]
        serverInput = existing?.serverUrl.orEmpty()
        usernameInput = existing?.username.orEmpty()
        tokenInput = existing?.accessToken.orEmpty()
        revealSecret = false
        showManualForWeb = platform.authKind == "SERVER_AUTH"
    }

    fun syncSinglePlatform(platform: SyncPlatform) {
        val acc = accounts[platform] ?: return
        haptic()
        syncingPlatform = platform
        statusNotice = "Syncing ${platform.displayName} playlists and library..."
        statusNoticeIsError = false
        scope.launch {
            val res = BounzeMultiPlatformSyncEngine.connectAndSyncPlatform(
                context = context,
                platform = platform,
                usernameOrHandle = acc.username,
                tokenOrKey = acc.accessToken,
                serverBaseUrl = acc.serverUrl,
            )
            val fullSync = runCatching {
                BounzeConnectedPlatformStreamBridge.syncFullPlatformAccount(
                    context = context,
                    platform = platform,
                    forceRefresh = true,
                )
            }.getOrNull()?.getOrNull()
            syncingPlatform = null
            res.fold(
                onSuccess = { synced ->
                    val summary = fullSync?.let {
                        " (${it.playlists.size} playlists, ${it.likedTracks.size} liked)"
                    }.orEmpty()
                    statusNotice = "${synced.platform.displayName} synced$summary."
                    statusNoticeIsError = false
                    onShowToast(statusNotice.orEmpty())
                },
                onFailure = { err ->
                    statusNotice = err.message ?: "Could not sync ${platform.displayName}. Try signing in again."
                    statusNoticeIsError = true
                    onShowToast(statusNotice.orEmpty())
                },
            )
        }
    }

    LaunchedEffect(Unit) {
        BounzeMultiPlatformSyncEngine.loadSavedAccounts(context)
        BounzeConnectedPlatformStreamBridge.loadCachedBundles(context)
    }

    // Launch real official in-app WebView sign-in whenever a web platform is triggered
    webLoginTarget?.let { targetPlat ->
        BounzeUniversalPlatformWebLoginDialog(
            platform = targetPlat,
            onSessionCaptured = { captured ->
                webLoginTarget = null
                syncingPlatform = targetPlat
                statusNotice = "Finishing sign-in and syncing ${targetPlat.displayName}..."
                statusNoticeIsError = false
                scope.launch {
                    val res = BounzeMultiPlatformSyncEngine.connectAndSyncPlatform(
                        context = context,
                        platform = targetPlat,
                        usernameOrHandle = captured.detectedUsername,
                        tokenOrKey = captured.primaryTokenOrCookie,
                    )
                    val fullSync = runCatching {
                        BounzeConnectedPlatformStreamBridge.syncFullPlatformAccount(
                            context = context,
                            platform = targetPlat,
                            forceRefresh = true,
                        )
                    }.getOrNull()?.getOrNull()
                    syncingPlatform = null
                    res.fold(
                        onSuccess = { acc ->
                            val extra = fullSync?.let {
                                " · ${it.playlists.size} playlists, ${it.likedTracks.size} liked"
                            }.orEmpty()
                            statusNotice = "Signed in to ${acc.platform.displayName} as ${acc.username}$extra"
                            statusNoticeIsError = false
                            onShowToast(statusNotice.orEmpty())
                        },
                        onFailure = { err ->
                            statusNotice = err.message ?: "Session saved for ${targetPlat.displayName}."
                            statusNoticeIsError = true
                            onShowToast(statusNotice.orEmpty())
                        },
                    )
                }
            },
            onDismiss = { webLoginTarget = null },
        )
    }

    val displayedPlatforms = remember(activeTab, accounts) {
        when (activeTab) {
            PlatformSyncTab.CONNECTED -> accounts.keys.toList()
            PlatformSyncTab.STREAMING -> STREAMING_PLATFORMS
            PlatformSyncTab.HI_RES -> HI_RES_PLATFORMS
            PlatformSyncTab.GLOBAL_SOCIAL -> GLOBAL_SOCIAL_PLATFORMS
        }
    }

    val totalSyncedPlaylists = remember(fullBundles, accounts) {
        accounts.keys.sumOf { plat ->
            val b = fullBundles[plat]
            if (b != null && b.playlists.isNotEmpty()) b.playlists.size
            else accounts[plat]?.syncedPlaylists?.size ?: 0
        }
    }
    val totalSyncedLikes = remember(fullBundles, accounts) {
        accounts.keys.sumOf { plat ->
            val b = fullBundles[plat]
            if (b != null && b.likedTracks.isNotEmpty()) b.likedTracks.size
            else accounts[plat]?.syncedLikedSeeds?.size ?: 0
        }
    }

    BounzeFullBleedDialog(
        onDismissRequest = onDismiss,
        compactCardMaxWidth = 620.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.palette.bg)
                .navigationBarsPadding()
                .imePadding(),
        ) {
            BrutalModalTopHeader(
                title = "Connected Platforms",
                subtitle = if (accounts.isEmpty()) {
                    "Tap any service to sign in & sync"
                } else {
                    "${accounts.size} of 16 connected"
                },
                headerBg = tokens.palette.surface,
                onClose = onDismiss,
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                // Hardware Summary Strip when at least 1 platform is connected
                if (accounts.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(tokens.palette.surface)
                            .border(1.dp, Color(0xFF22C55E).copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 13.dp, vertical = 11.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f).padding(end = 10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF22C55E)),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${accounts.size} Connected",
                                    color = tokens.palette.ink,
                                    fontFamily = tokens.displayFont,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (totalSyncedPlaylists > 0 || totalSyncedLikes > 0) {
                                        "$totalSyncedPlaylists playlists · $totalSyncedLikes liked tracks"
                                    } else {
                                        "Playlists, likes & library stay in sync"
                                    },
                                    color = tokens.palette.inkMuted,
                                    fontFamily = tokens.bodyFont,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(tokens.palette.accent)
                                .clickable(enabled = !isSyncingAll && syncingPlatform == null) {
                                    haptic(strong = true)
                                    isSyncingAll = true
                                    statusNotice = "Syncing all ${accounts.size} connected services..."
                                    statusNoticeIsError = false
                                    scope.launch {
                                        var okCount = 0
                                        accounts.values.forEach { acc ->
                                            val r = BounzeMultiPlatformSyncEngine.connectAndSyncPlatform(
                                                context = context,
                                                platform = acc.platform,
                                                usernameOrHandle = acc.username,
                                                tokenOrKey = acc.accessToken,
                                                serverBaseUrl = acc.serverUrl,
                                            )
                                            if (r.isSuccess) okCount++
                                        }
                                        val bundleCount = runCatching {
                                            BounzeConnectedPlatformStreamBridge.syncAllConnectedAccounts(context)
                                        }.getOrDefault(0)
                                        isSyncingAll = false
                                        statusNotice = "Synced $okCount of ${accounts.size} accounts ($bundleCount libraries refreshed)."
                                        statusNoticeIsError = false
                                        onShowToast(statusNotice.orEmpty())
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            if (isSyncingAll) {
                                CircularProgressIndicator(
                                    color = syncContrastInk(tokens.palette.accent),
                                    strokeWidth = 1.8.dp,
                                    modifier = Modifier.size(13.dp),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Sync,
                                    contentDescription = null,
                                    tint = syncContrastInk(tokens.palette.accent),
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                            Text(
                                text = if (isSyncingAll) "Syncing..." else "Sync All",
                                color = syncContrastInk(tokens.palette.accent),
                                fontFamily = tokens.monoFont,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Clean 4-Tab Bar: Connected | Streaming | Hi-Res | Global & Social
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                ) {
                    PlatformSyncTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        val count = when (tab) {
                            PlatformSyncTab.CONNECTED -> accounts.size
                            PlatformSyncTab.STREAMING -> STREAMING_PLATFORMS.size
                            PlatformSyncTab.HI_RES -> HI_RES_PLATFORMS.size
                            PlatformSyncTab.GLOBAL_SOCIAL -> GLOBAL_SOCIAL_PLATFORMS.size
                        }
                        val bg by animateColorAsState(
                            targetValue = if (selected) tokens.palette.accent else tokens.palette.surface,
                            label = "sync_tab_bg",
                        )
                        val fg = if (selected) syncContrastInk(tokens.palette.accent) else tokens.palette.ink
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(bg)
                                .border(
                                    width = 1.dp,
                                    color = if (selected) tokens.palette.accent else tokens.palette.borderColor,
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .clickable {
                                    haptic()
                                    activeTab = tab
                                }
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = tab.label,
                                color = fg,
                                fontFamily = tokens.bodyFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (selected) fg.copy(alpha = 0.16f) else tokens.palette.surface2,
                                    )
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                            ) {
                                Text(
                                    text = "$count",
                                    color = if (selected) fg else tokens.palette.inkMuted,
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Inline Feedback Banner (only shown when there is an active message)
                AnimatedVisibility(visible = !statusNotice.isNullOrBlank()) {
                    val noticeColor = if (statusNoticeIsError) Color(0xFFEF4444) else Color(0xFF22C55E)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(11.dp))
                            .background(tokens.palette.surface2)
                            .border(1.dp, noticeColor.copy(alpha = 0.55f), RoundedCornerShape(11.dp))
                            .padding(horizontal = 11.dp, vertical = 9.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(noticeColor),
                        )
                        Text(
                            text = statusNotice.orEmpty(),
                            color = tokens.palette.ink,
                            fontFamily = tokens.bodyFont,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss",
                            tint = tokens.palette.inkMuted,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable { statusNotice = null },
                        )
                    }
                }

                // Empty State for Connected tab
                if (activeTab == PlatformSyncTab.CONNECTED && displayedPlatforms.isEmpty()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(tokens.palette.surface)
                            .border(1.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                            .padding(22.dp),
                    ) {
                        Text(
                            text = "No Platforms Signed In Yet",
                            color = tokens.palette.ink,
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Sign in to YouTube Music, Spotify, TIDAL, Qobuz, or your own media server to bring your playlists and likes into BOUNZE!.",
                            color = tokens.palette.inkMuted,
                            fontFamily = tokens.bodyFont,
                            fontSize = 12.5.sp,
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SyncActionPill(
                                label = "Browse Streaming",
                                fill = tokens.palette.accent,
                                contentColor = syncContrastInk(tokens.palette.accent),
                                onClick = {
                                    haptic()
                                    activeTab = PlatformSyncTab.STREAMING
                                },
                            )
                            SyncActionPill(
                                label = "Hi-Res & Servers",
                                fill = tokens.palette.surface2,
                                contentColor = tokens.palette.ink,
                                borderColor = tokens.palette.borderColor,
                                onClick = {
                                    haptic()
                                    activeTab = PlatformSyncTab.HI_RES
                                },
                            )
                        }
                    }
                } else {
                    // Platform Cards for the Active Tab
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        displayedPlatforms.forEach { platform ->
                            val account = accounts[platform]
                            val bundle = fullBundles[platform]
                            val isSyncingThis = syncingPlatform == platform || activeSyncing.contains(platform)
                            val isExpanded = expandedPlatform == platform
                            val webCfg = remember(platform) { BounzeUniversalPlatformWebLoginSpec.configFor(platform) }
                            val guide = remember(platform) { platformGuideFor(platform) }

                            PlatformSyncCard(
                                platform = platform,
                                guide = guide,
                                account = account,
                                bundle = bundle,
                                hasWebLogin = webCfg != null,
                                isSyncing = isSyncingThis,
                                isExpanded = isExpanded,
                                serverInput = if (isExpanded) serverInput else "",
                                usernameInput = if (isExpanded) usernameInput else "",
                                tokenInput = if (isExpanded) tokenInput else "",
                                revealSecret = revealSecret,
                                showManualForWeb = showManualForWeb,
                                onPrimaryCardClick = {
                                    haptic()
                                    when {
                                        account != null -> {
                                            if (isExpanded) {
                                                expandedPlatform = null
                                            } else {
                                                expandedPlatform = platform
                                                prepareFormFor(platform)
                                            }
                                        }
                                        webCfg != null -> {
                                            expandedPlatform = platform
                                            prepareFormFor(platform)
                                            webLoginTarget = platform
                                        }
                                        else -> {
                                            if (isExpanded) {
                                                expandedPlatform = null
                                            } else {
                                                expandedPlatform = platform
                                                prepareFormFor(platform)
                                            }
                                        }
                                    }
                                },
                                onToggleExpand = {
                                    haptic()
                                    if (isExpanded) {
                                        expandedPlatform = null
                                    } else {
                                        expandedPlatform = platform
                                        prepareFormFor(platform)
                                    }
                                },
                                onWebSignIn = {
                                    haptic()
                                    webLoginTarget = platform
                                },
                                onSyncNow = { syncSinglePlatform(platform) },
                                onDisconnect = {
                                    haptic(strong = true)
                                    BounzeMultiPlatformSyncEngine.disconnectPlatform(context, platform)
                                    if (expandedPlatform == platform) expandedPlatform = null
                                    statusNotice = "Disconnected ${platform.displayName}."
                                    statusNoticeIsError = false
                                    onShowToast("Disconnected ${platform.displayName}")
                                },
                                onServerChange = { serverInput = it },
                                onUsernameChange = { usernameInput = it },
                                onTokenChange = { tokenInput = it },
                                onToggleRevealSecret = { revealSecret = !revealSecret },
                                onToggleManualForWeb = { showManualForWeb = !showManualForWeb },
                                onSubmitManualOrServer = {
                                    haptic(strong = true)
                                    if (platform.authKind == "SERVER_AUTH" && serverInput.isBlank()) {
                                        statusNotice = "Enter your ${platform.displayName} server URL first."
                                        statusNoticeIsError = true
                                        return@PlatformSyncCard
                                    }
                                    syncingPlatform = platform
                                    statusNotice = "Connecting to ${platform.displayName}..."
                                    statusNoticeIsError = false
                                    scope.launch {
                                        val res = BounzeMultiPlatformSyncEngine.connectAndSyncPlatform(
                                            context = context,
                                            platform = platform,
                                            usernameOrHandle = usernameInput,
                                            tokenOrKey = tokenInput,
                                            serverBaseUrl = serverInput,
                                        )
                                        syncingPlatform = null
                                        res.fold(
                                            onSuccess = { acc ->
                                                statusNotice = "Connected ${acc.platform.displayName} as ${acc.username}."
                                                statusNoticeIsError = false
                                                onShowToast(statusNotice.orEmpty())
                                            },
                                            onFailure = { err ->
                                                statusNotice = err.message ?: "Could not connect to ${platform.displayName}. Check your URL and credentials."
                                                statusNoticeIsError = true
                                                onShowToast(statusNotice.orEmpty())
                                            },
                                        )
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlatformSyncCard(
    platform: SyncPlatform,
    guide: PlatformGuideMeta,
    account: BounzeMultiPlatformSyncEngine.ConnectedPlatformAccount?,
    bundle: BounzeConnectedPlatformStreamBridge.PlatformFullAccountSyncBundle?,
    hasWebLogin: Boolean,
    isSyncing: Boolean,
    isExpanded: Boolean,
    serverInput: String,
    usernameInput: String,
    tokenInput: String,
    revealSecret: Boolean,
    showManualForWeb: Boolean,
    onPrimaryCardClick: () -> Unit,
    onToggleExpand: () -> Unit,
    onWebSignIn: () -> Unit,
    onSyncNow: () -> Unit,
    onDisconnect: () -> Unit,
    onServerChange: (String) -> Unit,
    onUsernameChange: (String) -> Unit,
    onTokenChange: (String) -> Unit,
    onToggleRevealSecret: () -> Unit,
    onToggleManualForWeb: () -> Unit,
    onSubmitManualOrServer: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val isConnected = account != null
    val isServerAuth = platform.authKind == "SERVER_AUTH"
    val accent = syncReadableAccent(guide.accent, tokens.palette.isDark)

    val borderCol = when {
        isConnected -> Color(0xFF22C55E).copy(alpha = 0.65f)
        isExpanded -> accent
        else -> tokens.palette.borderColor
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.palette.surface)
            .border(if (isExpanded || isConnected) 1.4.dp else 1.dp, borderCol, RoundedCornerShape(14.dp))
            .clickable(onClick = onPrimaryCardClick)
            .padding(13.dp),
    ) {
        // Top Identity & Status Row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            // Crisp tactile monogram keycap
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = if (tokens.palette.isDark) 0.18f else 0.14f))
                    .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(10.dp)),
            ) {
                Text(
                    text = guide.shortCode,
                    color = accent,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = platform.displayName,
                    color = tokens.palette.ink,
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (isConnected) {
                        val who = account!!.username.ifBlank { "Signed in" }
                        "$who · ${formatSyncedAgo(account.lastSyncedEpochMs)}"
                    } else {
                        guide.syncsSummary
                    },
                    color = if (isConnected) Color(0xFF22C55E) else tokens.palette.inkMuted,
                    fontFamily = tokens.bodyFont,
                    fontWeight = if (isConnected) FontWeight.SemiBold else FontWeight.Normal,
                    fontSize = 11.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Status Pill (Signed In • Synced vs Tap to Sign In)
            val statusBg = when {
                isSyncing -> accent.copy(alpha = 0.18f)
                isConnected -> Color(0xFF22C55E).copy(alpha = 0.16f)
                else -> tokens.palette.surface2
            }
            val statusFg = when {
                isSyncing -> accent
                isConnected -> if (tokens.palette.isDark) Color(0xFF86EFAC) else Color(0xFF15803D)
                else -> tokens.palette.ink
            }
            val statusLabel = when {
                isSyncing -> "Syncing..."
                isConnected -> "Signed In · Synced"
                hasWebLogin -> "Tap to Sign In"
                else -> "Set Up Server"
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(statusBg)
                    .border(
                        1.dp,
                        if (isConnected) Color(0xFF22C55E).copy(alpha = 0.45f) else tokens.palette.borderColor,
                        RoundedCornerShape(8.dp),
                    )
                    .padding(horizontal = 8.dp, vertical = 5.dp),
            ) {
                if (isSyncing) {
                    CircularProgressIndicator(
                        color = statusFg,
                        strokeWidth = 1.6.dp,
                        modifier = Modifier.size(11.dp),
                    )
                } else if (isConnected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = statusFg,
                        modifier = Modifier.size(12.dp),
                    )
                }
                Text(
                    text = statusLabel,
                    color = statusFg,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Plain-English Sync Scope Pills + Expand chevron
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
            ) {
                guide.capabilities.forEach { cap ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(tokens.palette.surface2)
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = cap,
                            color = tokens.palette.inkMuted,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 9.5.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(tokens.palette.surface2)
                    .clickable(onClick = onToggleExpand),
            ) {
                Icon(
                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse" else "Options",
                    tint = tokens.palette.inkMuted,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        // Connected Quick Actions Strip (always visible when signed in: 1-tap Sync Now & Disconnect)
        if (isConnected) {
            val playlistCount = bundle?.playlists?.size ?: account!!.syncedPlaylists.size
            val likedCount = bundle?.likedTracks?.size ?: account!!.syncedLikedSeeds.size
            val recentCount = bundle?.recentlyPlayed?.size ?: 0
            if (playlistCount > 0 || likedCount > 0 || recentCount > 0) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(tokens.palette.surface2)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = buildString {
                            append("$playlistCount Playlists")
                            if (likedCount > 0) append(" · $likedCount Liked")
                            if (recentCount > 0) append(" · $recentCount Recent")
                        },
                        color = accent,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (bundle != null && bundle.playlists.isNotEmpty()) {
                        Text(
                            text = bundle.playlists.take(4).joinToString(" · ") { "${it.title} (${it.trackCount})" },
                            color = tokens.palette.inkMuted,
                            fontFamily = tokens.bodyFont,
                            fontSize = 11.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                SyncActionPill(
                    label = if (isSyncing) "Syncing..." else "Sync Now",
                    icon = Icons.Rounded.Sync,
                    fill = tokens.palette.accent,
                    contentColor = syncContrastInk(tokens.palette.accent),
                    busy = isSyncing,
                    enabled = !isSyncing,
                    onClick = onSyncNow,
                    modifier = Modifier.weight(1f),
                )
                if (hasWebLogin) {
                    SyncActionPill(
                        label = "Re-Sign In",
                        icon = Icons.Rounded.Language,
                        fill = tokens.palette.surface2,
                        contentColor = tokens.palette.ink,
                        borderColor = tokens.palette.borderColor,
                        enabled = !isSyncing,
                        onClick = onWebSignIn,
                        modifier = Modifier.weight(1f),
                    )
                }
                SyncActionPill(
                    label = "Disconnect",
                    icon = Icons.Rounded.Logout,
                    fill = Color(0xFFEF4444).copy(alpha = 0.13f),
                    contentColor = if (tokens.palette.isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C),
                    borderColor = Color(0xFFEF4444).copy(alpha = 0.4f),
                    enabled = !isSyncing,
                    onClick = onDisconnect,
                )
            }
        }

        // Expanded Setup Drawer (Server Login Form OR Optional Manual Token/Cookie Entry)
        AnimatedVisibility(visible = isExpanded) {
            Column(
                verticalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(tokens.palette.surface2)
                    .border(1.dp, tokens.palette.borderColor, RoundedCornerShape(11.dp))
                    .padding(11.dp),
            ) {
                if (guide.helperNote.isNotBlank()) {
                    Text(
                        text = guide.helperNote,
                        color = tokens.palette.inkMuted,
                        fontFamily = tokens.bodyFont,
                        fontSize = 11.5.sp,
                    )
                }

                if (hasWebLogin && !isConnected) {
                    SyncActionPill(
                        label = "Sign in with ${platform.displayName}",
                        icon = Icons.Rounded.Language,
                        fill = tokens.palette.accent,
                        contentColor = syncContrastInk(tokens.palette.accent),
                        enabled = !isSyncing,
                        onClick = onWebSignIn,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onToggleManualForWeb)
                            .padding(vertical = 4.dp, horizontal = 2.dp),
                    ) {
                        Text(
                            text = "Advanced: enter token or username manually",
                            color = tokens.palette.inkMuted,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = if (showManualForWeb) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = tokens.palette.inkMuted,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                if (isServerAuth || showManualForWeb) {
                    if (isServerAuth) {
                        SyncInputField(
                            label = "Server URL",
                            value = serverInput,
                            placeholder = guide.serverPlaceholder,
                            accent = accent,
                            onValueChange = onServerChange,
                        )
                    }
                    SyncInputField(
                        label = if (isServerAuth) "Username" else "Username or Handle",
                        value = usernameInput,
                        placeholder = "Your ${platform.displayName} username",
                        accent = accent,
                        onValueChange = onUsernameChange,
                    )
                    SyncInputField(
                        label = if (isServerAuth) guide.secretLabel else "Token or Cookie (Optional)",
                        value = tokenInput,
                        placeholder = if (isServerAuth) guide.secretPlaceholder else "Paste token or session cookie",
                        accent = accent,
                        isSecret = !revealSecret,
                        onToggleReveal = onToggleRevealSecret,
                        onValueChange = onTokenChange,
                    )
                    SyncActionPill(
                        label = if (isSyncing) "Connecting..." else "Connect & Sync",
                        icon = if (isServerAuth) Icons.Rounded.Storage else Icons.Rounded.Sync,
                        fill = accent,
                        contentColor = syncContrastInk(accent),
                        busy = isSyncing,
                        enabled = !isSyncing,
                        onClick = onSubmitManualOrServer,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun SyncActionPill(
    label: String,
    fill: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    borderColor: Color = Color.Transparent,
    busy: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(fill)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 9.dp),
    ) {
        if (busy) {
            CircularProgressIndicator(
                color = contentColor,
                strokeWidth = 1.8.dp,
                modifier = Modifier.size(13.dp),
            )
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp),
            )
        }
        Text(
            text = label,
            color = contentColor,
            fontFamily = tokens.monoFont,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SyncInputField(
    label: String,
    value: String,
    placeholder: String,
    accent: Color,
    isSecret: Boolean = false,
    onToggleReveal: (() -> Unit)? = null,
    onValueChange: (String) -> Unit,
) {
    val tokens = LocalOrngTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            color = tokens.palette.inkMuted,
            fontFamily = tokens.monoFont,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(9.dp))
                .background(tokens.palette.surface)
                .border(1.dp, tokens.palette.borderColor, RoundedCornerShape(9.dp))
                .padding(horizontal = 11.dp, vertical = 9.dp),
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = tokens.palette.inkMuted.copy(alpha = 0.6f),
                        fontFamily = tokens.bodyFont,
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    visualTransformation = if (isSecret) PasswordVisualTransformation() else VisualTransformation.None,
                    textStyle = TextStyle(
                        color = tokens.palette.ink,
                        fontFamily = tokens.monoFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    cursorBrush = SolidColor(accent),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (onToggleReveal != null) {
                Icon(
                    imageVector = if (isSecret) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                    contentDescription = if (isSecret) "Show" else "Hide",
                    tint = tokens.palette.inkMuted,
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .size(17.dp)
                        .clickable(onClick = onToggleReveal),
                )
            }
        }
    }
}
