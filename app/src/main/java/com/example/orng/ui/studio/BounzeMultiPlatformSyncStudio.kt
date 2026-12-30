package com.example.orng.ui.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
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
import com.example.orng.auth.BounzeConnectedPlatformStreamBridge
import com.example.orng.auth.BounzeMultiPlatformSyncEngine
import com.example.orng.auth.BounzeUniversalPlatformWebLoginDialog
import com.example.orng.auth.BounzeUniversalPlatformWebLoginSpec
import com.example.orng.ui.BounzeFullBleedDialog
import com.example.orng.ui.BrutalModalTopHeader
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.launch

/**
 * Interactive 16-Platform Real Account & Library Sync Studio.
 *
 * Uses a clean vertical 2-column grid (zero horizontal clutter) and launches real official
 * in-app WebView login for all 12 web streaming/scrobbling services with automatic cookie/token
 * capture, plus live server login for Navidrome, Jellyfin, Plex, and Audiobookshelf.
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
    val fullBundles by BounzeConnectedPlatformStreamBridge.bundlesByPlatform.collectAsState()
    val activeSyncing by BounzeConnectedPlatformStreamBridge.activeSyncPlatforms.collectAsState()

    var selectedPlatform by remember { mutableStateOf(BounzeMultiPlatformSyncEngine.SyncPlatform.YOUTUBE_MUSIC) }
    var usernameInput by remember { mutableStateOf("") }
    var tokenInput by remember { mutableStateOf("") }
    var serverInput by remember { mutableStateOf("") }
    var showAdvancedManual by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf("Select a service to sign in.") }
    var webLoginTarget by remember { mutableStateOf<BounzeMultiPlatformSyncEngine.SyncPlatform?>(null) }

    webLoginTarget?.let { targetPlat ->
        BounzeUniversalPlatformWebLoginDialog(
            platform = targetPlat,
            onSessionCaptured = { captured ->
                webLoginTarget = null
                busy = true
                statusBanner = "Syncing live ${targetPlat.displayName} account..."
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
                            forceRefresh = true
                        )
                    }.getOrNull()?.getOrNull()
                    busy = false
                    res.fold(
                        onSuccess = { acc ->
                            val extraSummary = fullSync?.let {
                                " · ${it.playlists.size} playlists, ${it.likedTracks.size} tracks"
                            }.orEmpty()
                            statusBanner = "Signed in to ${acc.platform.displayName} as ${acc.username}$extraSummary"
                            onShowToast(statusBanner)
                        },
                        onFailure = { err ->
                            statusBanner = err.message ?: "Session saved"
                            onShowToast(statusBanner)
                        },
                    )
                }
            },
            onDismiss = { webLoginTarget = null },
        )
    }

    LaunchedEffect(Unit) {
        BounzeMultiPlatformSyncEngine.loadSavedAccounts(context)
        BounzeConnectedPlatformStreamBridge.loadCachedBundles(context)
    }

    LaunchedEffect(selectedPlatform, accounts) {
        val existing = accounts[selectedPlatform]
        usernameInput = existing?.username.orEmpty()
        tokenInput = existing?.accessToken.orEmpty()
        serverInput = existing?.serverUrl.orEmpty()
        showAdvancedManual = selectedPlatform.authKind == "SERVER_AUTH"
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
                subtitle = "${accounts.size} of 16 platforms connected",
                headerBg = tokens.palette.surface,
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
                if (accounts.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF151923))
                            .border(1.dp, Color(0xFF22C55E).copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "${accounts.size} Active Sessions",
                                color = Color(0xFF8CFF9B),
                                fontFamily = tokens.displayFont,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Refresh playlists, likes & profiles",
                                color = Color(0xFFB8C4D8),
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFFCCFF00))
                                .clickable(enabled = !busy) {
                                    busy = true
                                    statusBanner = "Syncing all ${accounts.size} connected platforms..."
                                    scope.launch {
                                        var syncedCount = 0
                                        accounts.values.forEach { acc ->
                                            val r = BounzeMultiPlatformSyncEngine.connectAndSyncPlatform(
                                                context = context,
                                                platform = acc.platform,
                                                usernameOrHandle = acc.username,
                                                tokenOrKey = acc.accessToken,
                                                serverBaseUrl = acc.serverUrl,
                                            )
                                            if (r.isSuccess) syncedCount++
                                        }
                                        val fullCount = runCatching {
                                            BounzeConnectedPlatformStreamBridge.syncAllConnectedAccounts(context)
                                        }.getOrDefault(0)
                                        busy = false
                                        statusBanner = "Synced $syncedCount of ${accounts.size} accounts ($fullCount libraries updated)."
                                        onShowToast(statusBanner)
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, tint = Color(0xFF111114), modifier = Modifier.size(14.dp))
                            Text(
                                text = "Sync All",
                                color = Color(0xFF111114),
                                fontFamily = tokens.bodyFont,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Active platform primary 1-tap official sign-in card
                val activeAcc = accounts[selectedPlatform]
                val webCfg = remember(selectedPlatform) { BounzeUniversalPlatformWebLoginSpec.configFor(selectedPlatform) }

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(tokens.palette.surface)
                        .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedPlatform.displayName,
                                color = tokens.palette.ink,
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 18.sp,
                            )
                            Text(
                                text = activeAcc?.let { "Connected as ${it.username}" }
                                    ?: (webCfg?.shortHint ?: "Connect your self-hosted audio server"),
                                color = if (activeAcc != null) Color(0xFF22C55E) else tokens.palette.inkMuted,
                                fontSize = 12.sp,
                                fontWeight = if (activeAcc != null) FontWeight.Bold else FontWeight.Normal,
                            )
                        }
                        if (activeAcc != null) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Color(0xFFFF5E5B).copy(alpha = 0.16f))
                                    .border(1.5.dp, Color(0xFFFF5E5B), RoundedCornerShape(9.dp))
                                    .clickable {
                                        BounzeMultiPlatformSyncEngine.disconnectPlatform(context, selectedPlatform)
                                        statusBanner = "Signed out of ${selectedPlatform.displayName}."
                                        onShowToast(statusBanner)
                                    },
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Disconnect", tint = Color(0xFFFF5E5B), modifier = Modifier.size(17.dp))
                            }
                        }
                    }

                    // 1-TAP REAL IN-APP OFFICIAL WEB LOGIN BUTTON (for all 12 web platforms!)
                    if (webCfg != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.palette.accent)
                                .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                                .clickable(enabled = !busy) { webLoginTarget = selectedPlatform }
                                .padding(vertical = 13.dp, horizontal = 12.dp),
                        ) {
                            if (busy) {
                                CircularProgressIndicator(color = tokens.palette.onAccent, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            } else {
                                Icon(Icons.Rounded.Language, contentDescription = null, tint = tokens.palette.onAccent, modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = if (activeAcc != null) "Re-sign in to ${selectedPlatform.displayName}" else "Sign in with ${selectedPlatform.displayName}",
                                color = tokens.palette.onAccent,
                                fontFamily = tokens.displayFont,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                            )
                        }
                    }

                    // Expandable manual credentials / self-hosted server form
                    if (selectedPlatform.authKind != "SERVER_AUTH") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(9.dp))
                                .background(tokens.palette.surface2)
                                .clickable { showAdvancedManual = !showAdvancedManual }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = "MANUAL USERNAME / TOKEN (OPTIONAL)",
                                color = tokens.palette.inkMuted,
                                fontFamily = tokens.monoFont,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                            )
                            Icon(
                                imageVector = if (showAdvancedManual) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = tokens.palette.inkMuted,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    if (showAdvancedManual || selectedPlatform.authKind == "SERVER_AUTH") {
                        if (selectedPlatform.authKind == "SERVER_AUTH") {
                            SyncInputField(
                                label = "SERVER URL",
                                value = serverInput,
                                placeholder = "https://music.yourdomain.com",
                                onValueChange = { serverInput = it },
                            )
                        }
                        SyncInputField(
                            label = "USERNAME / HANDLE",
                            value = usernameInput,
                            placeholder = "Your ${selectedPlatform.displayName} username...",
                            onValueChange = { usernameInput = it },
                        )
                        SyncInputField(
                            label = if (selectedPlatform.authKind == "SERVER_AUTH") "PASSWORD / API KEY" else "TOKEN / COOKIE (OPTIONAL)",
                            value = tokenInput,
                            placeholder = "Password or API token...",
                            onValueChange = { tokenInput = it },
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF7CD4FF))
                                .border(2.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                                .clickable(enabled = !busy) {
                                    busy = true
                                    statusBanner = "Connecting ${selectedPlatform.displayName}..."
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
                                                statusBanner = err.message ?: "Connection failed"
                                                onShowToast(statusBanner)
                                            },
                                        )
                                    }
                                }
                                .padding(vertical = 10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Sync, contentDescription = null, tint = Color(0xFF111114), modifier = Modifier.size(16.dp))
                                Text("CONNECT & SYNC", color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }

                    val liveBundle = fullBundles[selectedPlatform]
                    val isSyncingThis = activeSyncing.contains(selectedPlatform)
                    if (liveBundle != null && (liveBundle.playlists.isNotEmpty() || liveBundle.likedTracks.isNotEmpty() || liveBundle.recentlyPlayed.isNotEmpty())) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(tokens.palette.surface2)
                                .border(1.2.dp, tokens.palette.borderColor.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                .padding(10.dp),
                        ) {
                            Text(
                                text = "${selectedPlatform.displayName.uppercase(java.util.Locale.US)} LIBRARY · ${liveBundle.playlists.size} PLAYLISTS · ${liveBundle.likedTracks.size} LIKED · ${liveBundle.recentlyPlayed.size} RECENT",
                                color = tokens.palette.accent,
                                fontFamily = tokens.monoFont,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                            if (liveBundle.playlists.isNotEmpty()) {
                                Text(
                                    text = liveBundle.playlists.take(5).joinToString(" · ") { "${it.title} (${it.trackCount})" },
                                    color = tokens.palette.ink,
                                    fontSize = 11.5.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (liveBundle.likedTracks.isNotEmpty()) {
                                Text(
                                    text = "Top library: " + liveBundle.likedTracks.take(4).joinToString(" · ") { "${it.title} — ${it.artist}" },
                                    color = tokens.palette.inkMuted,
                                    fontSize = 10.5.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    } else if (activeAcc != null && activeAcc.syncedPlaylists.isNotEmpty()) {
                        Text(
                            text = "Synced Playlists: " + activeAcc.syncedPlaylists.take(5).joinToString(", ") { "${it.title} (${it.trackCount})" },
                            color = tokens.palette.inkMuted,
                            fontSize = 11.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else if (isSyncingThis) {
                        Text(
                            text = "Syncing full playlists & liked tracks...",
                            color = tokens.palette.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                // Clean 2-column vertical platform grid (ZERO horizontal scrolling!)
                Text(
                    text = "ALL 16 PLATFORMS (TAP TO SIGN IN)",
                    color = tokens.palette.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                )

                val allPlats = remember { BounzeMultiPlatformSyncEngine.SyncPlatform.values().toList() }
                allPlats.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { plat ->
                            val isSel = plat == selectedPlatform
                            val isLinked = accounts.containsKey(plat)
                            val hasWeb = BounzeUniversalPlatformWebLoginSpec.configFor(plat) != null
                            Column(
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(
                                        when {
                                            isSel -> Color(0xFFCCFF00)
                                            isLinked -> Color(0xFF8CFF9B).copy(alpha = 0.22f)
                                            else -> tokens.palette.surface
                                        },
                                    )
                                    .border(
                                        width = if (isSel) 2.2.dp else 1.5.dp,
                                        color = if (isLinked && !isSel) Color(0xFF22C55E) else tokens.palette.borderColor,
                                        shape = RoundedCornerShape(13.dp),
                                    )
                                    .clickable {
                                        selectedPlatform = plat
                                        if (hasWeb && !isLinked) {
                                            webLoginTarget = plat
                                        }
                                    }
                                    .padding(horizontal = 11.dp, vertical = 10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = plat.displayName,
                                        color = if (isSel) Color(0xFF111114) else tokens.palette.ink,
                                        fontFamily = tokens.displayFont,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                        softWrap = false,
                                    )
                                    if (isLinked) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Connected",
                                            tint = if (isSel) Color(0xFF111114) else Color(0xFF22C55E),
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = when {
                                        isLinked -> "SIGNED IN"
                                        hasWeb -> "1-TAP WEB LOGIN"
                                        else -> "SERVER LOGIN"
                                    },
                                    color = if (isSel) Color(0xFF111114).copy(alpha = 0.72f) else tokens.palette.inkMuted,
                                    fontFamily = tokens.monoFont,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Black,
                                )
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0E121B))
                        .border(1.5.dp, Color(0xFF2B354C), RoundedCornerShape(10.dp))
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
                .clip(RoundedCornerShape(9.dp))
                .background(tokens.palette.surface2)
                .border(1.5.dp, tokens.palette.borderColor, RoundedCornerShape(9.dp))
                .padding(horizontal = 11.dp, vertical = 9.dp),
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
