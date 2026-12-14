package com.example.orng.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.online.BounzeMultiServicePlaylistEngine
import com.example.orng.online.ConnectedServicePlaylist
import com.example.orng.online.ConnectedServicesSyncSnapshot
import com.example.orng.online.StreamingServiceSource
import com.example.orng.online.YtMusicItem
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun BounzeStreamingPlatformsDialog(
    initialTab: Int = 0,
    isGoogleSignedIn: Boolean = false,
    onSignInGoogle: () -> Unit = {},
    onPlayTrack: (YtMusicItem) -> Unit,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var syncSnap by remember { mutableStateOf(ConnectedServicesSyncSnapshot()) }
    var loadingSync by remember { mutableStateOf(false) }

    var expandedService by remember { mutableStateOf<StreamingServiceSource?>(null) }
    var credInput by remember { mutableStateOf("") }
    var extraCredInput by remember { mutableStateOf("") }

    var importUrl by remember { mutableStateOf("") }
    var importTitle by remember { mutableStateOf("") }
    var importTracklistText by remember { mutableStateOf("") }
    var importingNow by remember { mutableStateOf(false) }

    var openedPlaylist by remember { mutableStateOf<ConnectedServicePlaylist?>(null) }
    var openedTracks by remember { mutableStateOf<List<YtMusicItem>>(emptyList()) }
    var loadingTracks by remember { mutableStateOf(false) }

    suspend fun refreshAll() {
        loadingSync = true
        syncSnap = runCatching {
            BounzeMultiServicePlaylistEngine.fetchAllConnectedPlaylists(context, forceRefresh = true)
        }.getOrDefault(ConnectedServicesSyncSnapshot())
        loadingSync = false
    }

    LaunchedEffect(Unit) { refreshAll() }

    fun playItemWithMemory(item: YtMusicItem) {
        
        onPlayTrack(item)
    }

    fun openPlaylist(pl: ConnectedServicePlaylist) {
        openedPlaylist = pl
        openedTracks = pl.tracks
        if (pl.tracks.isEmpty()) {
            scope.launch {
                loadingTracks = true
                openedTracks = BounzeMultiServicePlaylistEngine.fetchPlaylistTracksOnDemand(context, pl)
                loadingTracks = false
            }
        }
    }

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = true) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                BrutalModalTopHeader(
                    title = if (openedPlaylist != null) openedPlaylist!!.title else "PLATFORMS & IMPORTER",
                    subtitle = if (openedPlaylist != null)
                        "${openedPlaylist!!.service.displayName.uppercase(Locale.US)} | ${maxOf(openedPlaylist!!.trackCount, openedTracks.size)} TRACKS"
                    else
                        "SPOTIFY | APPLE | DEEZER | QOBUZ | TIDAL | AMAZON | AUDIOMACK",
                    headerBg = Color(0xFF7CD4FF),
                    onClose = {
                        if (openedPlaylist != null) openedPlaylist = null else onDismiss()
                    }
                )

                if (openedPlaylist != null) {
                    Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(Color(0xFFCCFF00))
                                    .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(13.dp))
                                    .clickable(enabled = openedTracks.isNotEmpty()) {
                                        openedTracks.firstOrNull()?.let { playItemWithMemory(it) }
                                    }
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF111111))
                                Text("PLAY ALL", fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 12.sp, color = Color(0xFF111111))
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(Color(0xFFFF9DE2))
                                    .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(13.dp))
                                    .clickable(enabled = openedTracks.isNotEmpty()) {
                                        openedTracks.shuffled().firstOrNull()?.let { playItemWithMemory(it) }
                                    }
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                                Text("SHUFFLE", fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 12.sp, color = Color(0xFF111111))
                            }
                        }

                        if (loadingTracks) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = tokens.palette.ink)
                            }
                        } else if (openedTracks.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                                Text("No tracks returned for this playlist.", color = tokens.palette.inkMuted)
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(bottom = 28.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                itemsIndexed(openedTracks, key = { i, t -> "pltr_${i}_${t.videoId}" }) { idx, tr ->
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { playItemWithMemory(tr) }
                                                .padding(horizontal = 16.dp, vertical = 9.dp)
                                        ) {
                                            Text(
                                                text = String.format(Locale.US, "%02d", idx + 1),
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = tokens.palette.inkMuted,
                                                modifier = Modifier.width(24.dp)
                                            )
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(46.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(tokens.palette.surface2)
                                                    .border(1.2.dp, tokens.palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                            ) {
                                                if (tr.thumbnailUrl.startsWith("http")) {
                                                    AsyncImage(model = tr.thumbnailUrl, contentDescription = tr.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                                } else {
                                                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(20.dp))
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(tr.title, fontFamily = tokens.displayFont, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(tr.artist, fontSize = 12.sp, color = tokens.palette.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = tokens.palette.ink)
                                        }
                                        HorizontalDivider(color = tokens.palette.borderColor.copy(alpha = 0.14f), thickness = 0.8.dp, modifier = Modifier.padding(start = 52.dp, end = 16.dp))
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        listOf("PLATFORMS", "IMPORT PLAYLIST", "SAVED (${syncSnap.playlists.size})").forEachIndexed { idx, label ->
                            val sel = activeTab == idx
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (sel) Color(0xFFCCFF00) else tokens.palette.surface)
                                    .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                                    .clickable { activeTab = idx }
                                    .padding(vertical = 9.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp,
                                    color = if (sel) Color(0xFF111111) else tokens.palette.ink,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    when (activeTab) {
                        0 -> {
                            val platforms = remember {
                                StreamingServiceSource.entries.filter { it != StreamingServiceSource.CUSTOM_IMPORT }
                            }
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            ) {
                                items(platforms, key = { it.id }) { svc ->
                                    val connected = if (svc == StreamingServiceSource.YOUTUBE_MUSIC) {
                                        isGoogleSignedIn || syncSnap.isYouTubeSignedIn
                                    } else {
                                        syncSnap.connectedServices.contains(svc) || BounzeMultiServicePlaylistEngine.isServiceConnected(context, svc)
                                    }
                                    val isOpen = expandedService == svc
                                    val accent = Color(svc.accentHex)

                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(tokens.palette.surface)
                                            .border(1.6.dp, if (connected) accent else tokens.palette.borderColor.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                                            .clickable {
                                                if (svc == StreamingServiceSource.YOUTUBE_MUSIC) {
                                                    onSignInGoogle()
                                                } else {
                                                    if (isOpen) {
                                                        expandedService = null
                                                    } else {
                                                        expandedService = svc
                                                        credInput = BounzeMultiServicePlaylistEngine.getServiceCredential(context, svc)
                                                        extraCredInput = BounzeMultiServicePlaylistEngine.getServiceExtraCredential(context, svc)
                                                    }
                                                }
                                            }
                                            .padding(14.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(accent.copy(alpha = 0.22f))
                                                        .border(1.4.dp, accent, RoundedCornerShape(10.dp))
                                                ) {
                                                    Icon(
                                                        imageVector = if (connected) Icons.Rounded.CheckCircle else Icons.Rounded.Link,
                                                        contentDescription = null,
                                                        tint = accent,
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                }
                                                Column {
                                                    Text(svc.displayName, fontFamily = tokens.displayFont, fontWeight = FontWeight.Black, fontSize = 15.5.sp, color = tokens.palette.ink)
                                                    Text(svc.credentialHint, fontSize = 11.5.sp, color = tokens.palette.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(if (connected) Color(0xFFCCFF00) else tokens.palette.surface2)
                                                    .border(1.3.dp, tokens.palette.borderColor, CircleShape)
                                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                                            ) {
                                                Text(
                                                    text = if (connected) "CONNECTED" else "CONNECT",
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 9.5.sp,
                                                    color = if (connected) Color(0xFF111111) else tokens.palette.ink
                                                )
                                            }
                                        }

                                        if (isOpen) {
                                            StreamingInputBox(
                                                value = credInput,
                                                placeholder = svc.credentialHint,
                                                onValueChange = { credInput = it }
                                            )
                                            if (svc == StreamingServiceSource.APPLE_MUSIC || svc == StreamingServiceSource.QOBUZ) {
                                                StreamingInputBox(
                                                    value = extraCredInput,
                                                    placeholder = if (svc == StreamingServiceSource.APPLE_MUSIC) "Optional Developer JWT" else "Optional Qobuz App ID",
                                                    onValueChange = { extraCredInput = it }
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(Color(0xFFCCFF00))
                                                        .border(1.5.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                                        .clickable {
                                                            if (credInput.isNotBlank()) {
                                                                BounzeMultiServicePlaylistEngine.saveServiceCredential(context, svc, credInput, extraCredInput)
                                                                expandedService = null
                                                                scope.launch {
                                                                    refreshAll()
                                                                    onShowToast("${svc.displayName} connected & synced")
                                                                }
                                                            }
                                                        }
                                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                                ) {
                                                    Text("SAVE & SYNC", fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 11.sp, color = Color(0xFF111111))
                                                }
                                                if (connected) {
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(tokens.palette.surface2)
                                                            .border(1.3.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                                            .clickable {
                                                                BounzeMultiServicePlaylistEngine.clearServiceCredential(context, svc)
                                                                expandedService = null
                                                                scope.launch {
                                                                    refreshAll()
                                                                    onShowToast("Disconnected ${svc.displayName}")
                                                                }
                                                            }
                                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                                    ) {
                                                        Text("DISCONNECT", fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = tokens.palette.ink)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                item { Spacer(Modifier.height(16.dp)) }
                            }
                        }

                        1 -> {
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            ) {
                                item {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(tokens.palette.surface)
                                            .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
                                            .padding(16.dp)
                                    ) {
                                        Text("IMPORT FROM PLAYLIST LINK", fontFamily = tokens.displayFont, fontWeight = FontWeight.Black, fontSize = 16.sp, color = tokens.palette.ink)
                                        Text(
                                            "Paste any public playlist link from Spotify, Apple Music, Deezer, YouTube Music, Qobuz, Tidal, Amazon Music, Audiomack, SoundCloud, or NetEase.",
                                            fontSize = 12.5.sp,
                                            color = tokens.palette.inkMuted
                                        )
                                        StreamingInputBox(
                                            value = importUrl,
                                            placeholder = "https://open.spotify.com/playlist/... or music.apple.com/...",
                                            onValueChange = { importUrl = it }
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(tokens.palette.surface2)
                                                    .border(1.5.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        val clip = clipboard.getText()?.text?.trim().orEmpty()
                                                        if (clip.isNotBlank()) importUrl = clip else onShowToast("Clipboard empty")
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                            ) {
                                                Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = tokens.palette.ink, modifier = Modifier.size(16.dp))
                                                Text("PASTE", fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 11.sp, color = tokens.palette.ink)
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(Color(0xFFCCFF00))
                                                    .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                                    .clickable(enabled = !importingNow && importUrl.trim().startsWith("http")) {
                                                        scope.launch {
                                                            importingNow = true
                                                            val res = BounzeMultiServicePlaylistEngine.importPlaylistFromUrl(context, importUrl.trim())
                                                            importingNow = false
                                                            if (res != null) {
                                                                importUrl = ""
                                                                refreshAll()
                                                                onShowToast("Imported ${res.title} (${res.tracks.size} tracks)")
                                                                openPlaylist(res)
                                                            } else {
                                                                onShowToast("Could not read playlist URL. Ensure it is public or paste tracklist below.")
                                                            }
                                                        }
                                                    }
                                                    .padding(vertical = 10.dp)
                                            ) {
                                                if (importingNow) {
                                                    CircularProgressIndicator(color = Color(0xFF111111), strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                                } else {
                                                    Icon(Icons.Rounded.PlaylistAdd, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                                                }
                                                Text(if (importingNow) "IMPORTING..." else "IMPORT & SAVE", fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 11.5.sp, color = Color(0xFF111111))
                                            }
                                        }
                                    }
                                }

                                item {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(tokens.palette.surface)
                                            .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
                                            .padding(16.dp)
                                    ) {
                                        Text("IMPORT FROM TEXT / M3U / CSV", fontFamily = tokens.displayFont, fontWeight = FontWeight.Black, fontSize = 16.sp, color = tokens.palette.ink)
                                        Text("Paste lines like \"Artist - Song Title\", M3U8 exports, or CSV exports from any platform.", fontSize = 12.5.sp, color = tokens.palette.inkMuted)
                                        StreamingInputBox(
                                            value = importTitle,
                                            placeholder = "Playlist Name (e.g. My Spotify Favorites)",
                                            onValueChange = { importTitle = it }
                                        )
                                        StreamingInputBox(
                                            value = importTracklistText,
                                            placeholder = "Dua Lipa - Levitating\nUNINE - Bomba\nR1SE - R.1.S.E",
                                            singleLine = false,
                                            minHeightDp = 110,
                                            onValueChange = { importTracklistText = it }
                                        )
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color(0xFF7CD4FF))
                                                .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                                .clickable(enabled = importTracklistText.isNotBlank()) {
                                                    val res = BounzeMultiServicePlaylistEngine.importPlaylistFromText(context, importTitle, importTracklistText)
                                                    if (res != null) {
                                                        importTitle = ""
                                                        importTracklistText = ""
                                                        scope.launch { refreshAll() }
                                                        onShowToast("Saved ${res.title} (${res.tracks.size} tracks)")
                                                        openPlaylist(res)
                                                    } else {
                                                        onShowToast("No valid tracks found in text")
                                                    }
                                                }
                                                .padding(vertical = 11.dp)
                                        ) {
                                            Text("SAVE TRACKLIST AS PLAYLIST", fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 11.5.sp, color = Color(0xFF111111))
                                        }
                                    }
                                }
                            }
                        }

                        2 -> {
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            ) {
                                if (loadingSync && syncSnap.playlists.isEmpty()) {
                                    item {
                                        Box(modifier = Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                                            CircularProgressIndicator(color = tokens.palette.ink)
                                        }
                                    }
                                } else if (syncSnap.playlists.isEmpty()) {
                                    item {
                                        Box(modifier = Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                                            Text("Connect a platform or import a playlist link to see your playlists here.", color = tokens.palette.inkMuted)
                                        }
                                    }
                                } else {
                                    items(syncSnap.playlists, key = { "svpl_${it.service.id}_${it.id}" }) { pl ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(tokens.palette.surface)
                                                .border(1.5.dp, tokens.palette.borderColor.copy(alpha = 0.50f), RoundedCornerShape(16.dp))
                                                .clickable { openPlaylist(pl) }
                                                .padding(12.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(tokens.palette.surface2)
                                                    .border(1.3.dp, tokens.palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                            ) {
                                                if (pl.artworkUrl.startsWith("http")) {
                                                    AsyncImage(model = pl.artworkUrl, contentDescription = pl.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                                } else {
                                                    Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = Color(pl.service.accentHex), modifier = Modifier.size(26.dp))
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(pl.title, fontFamily = tokens.displayFont, fontWeight = FontWeight.Black, fontSize = 15.sp, color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("${pl.service.displayName} \u2022 ${maxOf(pl.trackCount, pl.tracks.size)} tracks", fontFamily = tokens.monoFont, fontSize = 11.sp, color = tokens.palette.inkMuted, maxLines = 1)
                                            }
                                            if (pl.isSavedLocally) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Delete",
                                                    tint = tokens.palette.inkMuted,
                                                    modifier = Modifier
                                                        .size(20.dp)
                                                        .clickable {
                                                            BounzeMultiServicePlaylistEngine.deleteSavedImportedPlaylist(context, pl.id)
                                                            scope.launch { refreshAll() }
                                                        }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StreamingInputBox(
    value: String,
    placeholder: String,
    singleLine: Boolean = true,
    minHeightDp: Int = 44,
    onValueChange: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    Box(
        contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
        modifier = Modifier
            .fillMaxWidth()
            .height(minHeightDp.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.palette.surface2)
            .border(1.3.dp, tokens.palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        if (value.isEmpty()) {
            Text(placeholder, color = tokens.palette.inkMuted, fontSize = 12.5.sp, maxLines = if (singleLine) 1 else 4, overflow = TextOverflow.Ellipsis)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            textStyle = TextStyle(color = tokens.palette.ink, fontSize = 13.5.sp),
            cursorBrush = SolidColor(tokens.palette.ink),
            modifier = Modifier.fillMaxSize()
        )
    }
}
