package com.example.orng.ui.studio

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Sync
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.auth.BounzeMultiPlatformSyncEngine
import com.example.orng.auth.BounzeSpotifyEdgeToEdgeLoginDialog
import com.example.orng.ui.BounzeFullBleedDialog
import com.example.orng.ui.BrutalModalTopHeader
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.launch

/**
 * Interactive 16-Platform Real API Account & Library Synchronization Studio.
 *
 * Lets listeners authenticate and pull live profile metadata, playlists, liked tracks, and scrobble
 * histories from YouTube Music, Spotify, Apple Music, TIDAL, Qobuz, Deezer, SoundCloud, Last.fm,
 * ListenBrainz, NetEase, QQ Music, JioSaavn, OpenSubsonic/Navidrome, Jellyfin, Plex, and Audiobookshelf.
 */
@Composable
fun BounzeMultiPlatformSyncDialog(
    onDismiss: () -> Unit,
    onShowToast: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val tokens = LocalOrngTokens.current
    val scope = rememberCoroutineScope()
    val accounts by BounzeMultiPlatformSyncEngine.accounts.collectAsState()

    var selectedPlatform by remember { mutableStateOf(BounzeMultiPlatformSyncEngine.SyncPlatform.SPOTIFY) }
    var usernameInput by remember { mutableStateOf("") }
    var tokenInput by remember { mutableStateOf("") }
    var serverInput by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf("Select any of the 16 platforms below to link and sync.") }
    var showSpotifyWebLogin by remember { mutableStateOf(false) }

    if (showSpotifyWebLogin) {
        BounzeSpotifyEdgeToEdgeLoginDialog(
            onSpDcCaptured = { spDc ->
                showSpotifyWebLogin = false
                tokenInput = spDc
                statusBanner = "Captured Spotify session! Tap VERIFY & LIVE SYNC."
                onShowToast("Spotify web session captured")
            },
            onDismiss = { showSpotifyWebLogin = false },
        )
    }

    LaunchedEffect(Unit) {
        BounzeMultiPlatformSyncEngine.loadSavedAccounts(context)
    }

    LaunchedEffect(selectedPlatform, accounts) {
        val existing = accounts[selectedPlatform]
        usernameInput = existing?.username.orEmpty()
        tokenInput = existing?.accessToken.orEmpty()
        serverInput = existing?.serverUrl.orEmpty()
    }

    BounzeFullBleedDialog(
        onDismissRequest = onDismiss,
        compactCardMaxWidth = 600.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.palette.surface)
                .navigationBarsPadding()
                .imePadding(),
        ) {
            BrutalModalTopHeader(
                title = "MULTI-PLATFORM SYNC HUB",
                subtitle = "${accounts.size} OF 16 PLATFORMS CONNECTED LIVE",
                headerBg = Color(0xFF7CD4FF),
                onClose = onDismiss,
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            ) {

                // Horizontal 16-platform picker strip
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                ) {
                    BounzeMultiPlatformSyncEngine.SyncPlatform.values().forEach { plat ->
                        val active = plat == selectedPlatform
                        val linked = accounts.containsKey(plat)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        active -> Color(0xFFCCFF00)
                                        linked -> Color(0xFF8CFF9B).copy(alpha = 0.25f)
                                        else -> tokens.palette.surface2
                                    },
                                )
                                .border(
                                    width = if (active) 2.2.dp else 1.5.dp,
                                    color = if (linked && !active) Color(0xFF4ADE80) else tokens.palette.borderColor,
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .clickable { selectedPlatform = plat }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                        ) {
                            if (linked) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Linked",
                                    tint = if (active) Color(0xFF111114) else Color(0xFF22C55E),
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                            Text(
                                text = plat.displayName,
                                color = if (active) Color(0xFF111114) else tokens.palette.ink,
                                fontFamily = tokens.monoFont,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                            )
                        }
                    }
                }

                // Active platform auth & sync panel
                val activeAcc = accounts[selectedPlatform]
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.palette.surface2)
                        .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(selectedPlatform.displayName, color = tokens.palette.ink, fontWeight = FontWeight.Black, fontSize = 15.sp)
                            Text(
                                text = "Auth: ${selectedPlatform.authKind} | Playlists: ${if (selectedPlatform.supportsPlaylistSync) "YES" else "NO"} | Scrobble: ${if (selectedPlatform.supportsScrobbleSync) "YES" else "NO"}",
                                color = tokens.palette.inkMuted,
                                fontFamily = tokens.monoFont,
                                fontSize = 9.sp,
                            )
                        }
                        if (activeAcc != null) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFFF5E5B).copy(alpha = 0.2f))
                                    .border(1.5.dp, Color(0xFFFF5E5B), RoundedCornerShape(8.dp))
                                    .clickable {
                                        BounzeMultiPlatformSyncEngine.disconnectPlatform(context, selectedPlatform)
                                        statusBanner = "Disconnected ${selectedPlatform.displayName}."
                                        onShowToast("Disconnected ${selectedPlatform.displayName}")
                                    },
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Disconnect", tint = Color(0xFFFF5E5B), modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    SyncInputField(
                        label = "USERNAME / HANDLE / USER ID",
                        value = usernameInput,
                        placeholder = when (selectedPlatform) {
                            BounzeMultiPlatformSyncEngine.SyncPlatform.LAST_FM -> "Last.fm username..."
                            BounzeMultiPlatformSyncEngine.SyncPlatform.LISTENBRAINZ -> "ListenBrainz username..."
                            BounzeMultiPlatformSyncEngine.SyncPlatform.DEEZER -> "Deezer user ID or handle..."
                            else -> "Account handle or email..."
                        },
                        onValueChange = { usernameInput = it },
                    )

                    SyncInputField(
                        label = when (selectedPlatform.authKind) {
                            "COOKIE_SESSION" -> "SESSION COOKIE (MUSIC_U / UIN / SP_DC)"
                            "API_KEY_USER" -> "API KEY (OPTIONAL FOR PUBLIC PROFILES)"
                            "SERVER_AUTH" -> "PASSWORD OR API TOKEN"
                            else -> "OAUTH BEARER ACCESS TOKEN"
                        },
                        value = tokenInput,
                        placeholder = "Paste token, cookie, or server API key...",
                        onValueChange = { tokenInput = it },
                    )

                    if (selectedPlatform.authKind == "SERVER_AUTH") {
                        SyncInputField(
                            label = "SELF-HOSTED SERVER URL",
                            value = serverInput,
                            placeholder = "https://music.yourdomain.com",
                            onValueChange = { serverInput = it },
                        )
                    }

                    if (selectedPlatform == BounzeMultiPlatformSyncEngine.SyncPlatform.SPOTIFY) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF1DB954))
                                .border(2.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                                .clickable { showSpotifyWebLogin = true }
                                .padding(vertical = 10.dp),
                        ) {
                            Icon(Icons.Rounded.Language, contentDescription = null, tint = Color(0xFF111114), modifier = Modifier.size(16.dp))
                            Text("1-TAP IN-APP SPOTIFY WEB LOGIN", color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFCCFF00))
                                .border(2.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                                .clickable(enabled = !busy) {
                                    busy = true
                                    statusBanner = "Verifying & syncing ${selectedPlatform.displayName}..."
                                    scope.launch {
                                        val res = BounzeMultiPlatformSyncEngine.connectAndSyncPlatform(
                                            context = context,
                                            platform = selectedPlatform,
                                            usernameOrHandle = usernameInput,
                                            tokenOrKey = tokenInput,
                                            serverBaseUrl = serverInput,
                                        )
                                        busy = false
                                        res.fold(
                                            onSuccess = { acc ->
                                                statusBanner = "${acc.platform.displayName}: ${acc.lastStatusMessage}"
                                                onShowToast(statusBanner)
                                            },
                                            onFailure = { err ->
                                                statusBanner = err.message ?: "Sync failed"
                                                onShowToast(statusBanner)
                                            },
                                        )
                                    }
                                }
                                .padding(vertical = 10.dp),
                        ) {
                            if (busy) {
                                CircularProgressIndicator(color = Color(0xFF111114), strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.Sync, contentDescription = null, tint = Color(0xFF111114), modifier = Modifier.size(16.dp))
                                    Text("VERIFY & LIVE SYNC", color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                    }

                    if (activeAcc != null) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Connected as ${activeAcc.username} | ${activeAcc.lastStatusMessage}",
                            color = Color(0xFF22C55E),
                            fontFamily = tokens.monoFont,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        if (activeAcc.syncedPlaylists.isNotEmpty()) {
                            Text(
                                text = "Playlists: " + activeAcc.syncedPlaylists.take(5).joinToString(", ") { "${it.title} (${it.trackCount})" },
                                color = tokens.palette.inkMuted,
                                fontSize = 10.5.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (activeAcc.syncedLikedSeeds.isNotEmpty()) {
                            Text(
                                text = "Recent Seeds: " + activeAcc.syncedLikedSeeds.take(4).joinToString(", ") { "${it.title} - ${it.artist}" },
                                color = tokens.palette.inkMuted,
                                fontSize = 10.5.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Status console bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0A0D12))
                        .border(1.6.dp, Color(0xFF283044), RoundedCornerShape(10.dp))
                        .padding(10.dp),
                ) {
                    Text(
                        text = statusBanner,
                        color = Color(0xFF7CD4FF),
                        fontFamily = tokens.monoFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun SyncInputField(
    label: String,
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
) {
    val tokens = LocalOrngTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
        Text(label, color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(tokens.palette.surface)
                .border(1.5.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            if (value.isEmpty()) {
                Text(placeholder, color = tokens.palette.inkMuted.copy(alpha = 0.6f), fontSize = 12.sp)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = tokens.palette.ink, fontSize = 12.5.sp, fontWeight = FontWeight.Bold),
                cursorBrush = SolidColor(Color(0xFFCCFF00)),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
