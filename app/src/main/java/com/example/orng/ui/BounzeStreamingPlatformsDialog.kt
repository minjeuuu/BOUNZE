package com.example.orng.ui
import android.webkit.JavascriptInterface

import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.orng.online.BounzeMultiServicePlaylistEngine
import com.example.orng.online.ConnectedServicePlaylist
import com.example.orng.online.ConnectedServicesSyncSnapshot
import com.example.orng.online.StreamingServiceSource
import com.example.orng.online.YtMusicItem
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.launch
import java.util.Locale

private data class PlatformAuthConfig(
    val loginUrl: String,
    val headerBg: Color,
    val manualPrompt: String
)

private fun platformAuthConfigFor(svc: StreamingServiceSource): PlatformAuthConfig = when (svc) {
    StreamingServiceSource.SPOTIFY -> PlatformAuthConfig(
        loginUrl = "https://accounts.spotify.com/login?continue=https%3A%2F%2Fopen.spotify.com%2F",
        headerBg = Color(0xFF1DB954),
        manualPrompt = "Optional: paste Spotify token or public playlist URL"
    )
    StreamingServiceSource.APPLE_MUSIC -> PlatformAuthConfig(
        loginUrl = "https://music.apple.com/login",
        headerBg = Color(0xFFFA2D48),
        manualPrompt = "Optional: paste Apple Music user token or playlist URL"
    )
    StreamingServiceSource.DEEZER -> PlatformAuthConfig(
        loginUrl = "https://www.deezer.com/login",
        headerBg = Color(0xFFA238FF),
        manualPrompt = "Optional: enter Deezer numeric User ID or profile URL"
    )
    StreamingServiceSource.QOBUZ -> PlatformAuthConfig(
        loginUrl = "https://play.qobuz.com/login",
        headerBg = Color(0xFF00A8E8),
        manualPrompt = "Optional: paste Qobuz auth token or playlist URL"
    )
    StreamingServiceSource.TIDAL -> PlatformAuthConfig(
        loginUrl = "https://listen.tidal.com/login",
        headerBg = Color(0xFF111318),
        manualPrompt = "Optional: paste Tidal access token or playlist URL"
    )
    StreamingServiceSource.AMAZON_MUSIC -> PlatformAuthConfig(
        loginUrl = "https://music.amazon.com/",
        headerBg = Color(0xFF00C2EE),
        manualPrompt = "Optional: paste Amazon Music playlist URL"
    )
    StreamingServiceSource.AUDIOMACK -> PlatformAuthConfig(
        loginUrl = "https://audiomack.com/login",
        headerBg = Color(0xFFFFA200),
        manualPrompt = "Optional: enter Audiomack username (e.g. yourname)"
    )
    StreamingServiceSource.SOUNDCLOUD -> PlatformAuthConfig(
        loginUrl = "https://soundcloud.com/signin",
        headerBg = Color(0xFFFF5500),
        manualPrompt = "Optional: enter SoundCloud username or set URL"
    )
    StreamingServiceSource.NETEASE -> PlatformAuthConfig(
        loginUrl = "https://music.163.com/",
        headerBg = Color(0xFFE60026),
        manualPrompt = "Optional: enter NetEase numeric UID or playlist URL"
    )
    StreamingServiceSource.QQ_MUSIC -> PlatformAuthConfig(
        loginUrl = "https://y.qq.com/",
        headerBg = Color(0xFF31C27C),
        manualPrompt = "Optional: paste QQ Music playlist URL"
    )
    else -> PlatformAuthConfig(
        loginUrl = "https://accounts.google.com/ServiceLogin?service=youtube&continue=https%3A%2F%2Fmusic.youtube.com%2F",
        headerBg = Color(0xFFFF0000),
        manualPrompt = "Optional: paste public YouTube Music playlist URL"
    )
}

@Composable
fun BounzePlatformBrandLogo(
    service: StreamingServiceSource,
    modifier: Modifier = Modifier
) {
    val bgColor = when (service) {
        StreamingServiceSource.YOUTUBE_MUSIC -> Color(0xFFFF0000)
        StreamingServiceSource.SPOTIFY -> Color(0xFF1DB954)
        StreamingServiceSource.APPLE_MUSIC -> Color(0xFFFA2D48)
        StreamingServiceSource.DEEZER -> Color(0xFFA238FF)
        StreamingServiceSource.QOBUZ -> Color(0xFF0B132B)
        StreamingServiceSource.TIDAL -> Color(0xFF111116)
        StreamingServiceSource.AMAZON_MUSIC -> Color(0xFF00A8E1)
        StreamingServiceSource.AUDIOMACK -> Color(0xFFFFA200)
        StreamingServiceSource.SOUNDCLOUD -> Color(0xFFFF5500)
        StreamingServiceSource.NETEASE -> Color(0xFFE60026)
        StreamingServiceSource.QQ_MUSIC -> Color(0xFF31C27C)
        StreamingServiceSource.CUSTOM_IMPORT -> Color(0xFFCCFF00)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(44.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(bgColor)
            .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(13.dp))
    ) {
        Canvas(modifier = Modifier.size(26.dp)) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.5f
            when (service) {
                StreamingServiceSource.YOUTUBE_MUSIC -> {
                    drawCircle(Color.White, radius = w * 0.44f, center = Offset(cx, cy), style = Stroke(width = w * 0.085f))
                    val tri = Path().apply {
                        moveTo(w * 0.40f, h * 0.30f)
                        lineTo(w * 0.72f, h * 0.50f)
                        lineTo(w * 0.40f, h * 0.70f)
                        close()
                    }
                    drawPath(tri, Color.White)
                }
                StreamingServiceSource.SPOTIFY -> {
                    val wave1 = Path().apply {
                        moveTo(w * 0.14f, h * 0.34f)
                        quadraticTo(w * 0.50f, h * 0.21f, w * 0.86f, h * 0.37f)
                    }
                    val wave2 = Path().apply {
                        moveTo(w * 0.20f, h * 0.54f)
                        quadraticTo(w * 0.50f, h * 0.43f, w * 0.80f, h * 0.56f)
                    }
                    val wave3 = Path().apply {
                        moveTo(w * 0.26f, h * 0.73f)
                        quadraticTo(w * 0.50f, h * 0.65f, w * 0.74f, h * 0.74f)
                    }
                    drawPath(wave1, Color(0xFF111111), style = Stroke(width = w * 0.115f, cap = StrokeCap.Round))
                    drawPath(wave2, Color(0xFF111111), style = Stroke(width = w * 0.095f, cap = StrokeCap.Round))
                    drawPath(wave3, Color(0xFF111111), style = Stroke(width = w * 0.080f, cap = StrokeCap.Round))
                }
                StreamingServiceSource.APPLE_MUSIC -> {
                    // Beamed studio music note
                    drawLine(Color.White, Offset(w * 0.36f, h * 0.70f), Offset(w * 0.36f, h * 0.24f), strokeWidth = w * 0.095f, cap = StrokeCap.Round)
                    drawLine(Color.White, Offset(w * 0.74f, h * 0.62f), Offset(w * 0.74f, h * 0.18f), strokeWidth = w * 0.095f, cap = StrokeCap.Round)
                    val beam = Path().apply {
                        moveTo(w * 0.36f, h * 0.24f)
                        lineTo(w * 0.74f, h * 0.18f)
                        lineTo(w * 0.74f, h * 0.32f)
                        lineTo(w * 0.36f, h * 0.38f)
                        close()
                    }
                    drawPath(beam, Color.White)
                    drawCircle(Color.White, radius = w * 0.135f, center = Offset(w * 0.27f, h * 0.74f))
                    drawCircle(Color.White, radius = w * 0.135f, center = Offset(w * 0.65f, h * 0.66f))
                }
                StreamingServiceSource.DEEZER -> {
                    // Geometric heart / frequency silhouette
                    val heart = Path().apply {
                        moveTo(cx, h * 0.84f)
                        cubicTo(w * 0.08f, h * 0.56f, w * 0.10f, h * 0.16f, cx, h * 0.34f)
                        cubicTo(w * 0.90f, h * 0.16f, w * 0.92f, h * 0.56f, cx, h * 0.84f)
                        close()
                    }
                    drawPath(heart, Color.White)
                }
                StreamingServiceSource.QOBUZ -> {
                    // Vinyl disc Q emblem
                    drawCircle(Color(0xFF00D4FF), radius = w * 0.39f, center = Offset(cx, cy), style = Stroke(width = w * 0.12f))
                    drawCircle(Color.White, radius = w * 0.11f, center = Offset(cx, cy))
                    drawLine(Color.White, Offset(cx + w * 0.14f, cy + h * 0.14f), Offset(w * 0.88f, h * 0.88f), strokeWidth = w * 0.11f, cap = StrokeCap.Round)
                }
                StreamingServiceSource.TIDAL -> {
                    // Iconic 4-diamond cluster
                    fun diamond(dx: Float, dy: Float, s: Float) {
                        val p = Path().apply {
                            moveTo(dx, dy - s)
                            lineTo(dx + s, dy)
                            lineTo(dx, dy + s)
                            lineTo(dx - s, dy)
                            close()
                        }
                        drawPath(p, Color.White)
                    }
                    val d = w * 0.145f
                    diamond(cx - d * 2f, cy - d * 0.6f, d)
                    diamond(cx, cy - d * 0.6f, d)
                    diamond(cx + d * 2f, cy - d * 0.6f, d)
                    diamond(cx, cy + d * 1.4f, d)
                }
                StreamingServiceSource.AMAZON_MUSIC -> {
                    // Signature curved smile arrow + clean arc
                    val smile = Path().apply {
                        moveTo(w * 0.14f, h * 0.56f)
                        quadraticTo(cx, h * 0.84f, w * 0.84f, h * 0.56f)
                    }
                    drawPath(smile, Color.White, style = Stroke(width = w * 0.105f, cap = StrokeCap.Round))
                    val arrow = Path().apply {
                        moveTo(w * 0.72f, h * 0.50f)
                        lineTo(w * 0.88f, h * 0.54f)
                        lineTo(w * 0.80f, h * 0.70f)
                    }
                    drawPath(arrow, Color.White, style = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    // Subtle musical wave above smile
                    val topWave = Path().apply {
                        moveTo(w * 0.24f, h * 0.38f)
                        quadraticTo(cx, h * 0.22f, w * 0.76f, h * 0.38f)
                    }
                    drawPath(topWave, Color.White.copy(alpha = 0.85f), style = Stroke(width = w * 0.075f, cap = StrokeCap.Round))
                }
                StreamingServiceSource.AUDIOMACK -> {
                    // Iconic Audiomack M-waveform pulse
                    val pulse = Path().apply {
                        moveTo(w * 0.10f, h * 0.66f)
                        lineTo(w * 0.28f, h * 0.32f)
                        lineTo(w * 0.44f, h * 0.68f)
                        lineTo(w * 0.62f, h * 0.24f)
                        lineTo(w * 0.78f, h * 0.68f)
                        lineTo(w * 0.90f, h * 0.46f)
                    }
                    drawPath(pulse, Color(0xFF111111), style = Stroke(width = w * 0.115f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
                StreamingServiceSource.SOUNDCLOUD -> {
                    // Left equalizer stripes + right cloud dome
                    drawLine(Color.White, Offset(w * 0.14f, h * 0.68f), Offset(w * 0.14f, h * 0.48f), strokeWidth = w * 0.075f, cap = StrokeCap.Round)
                    drawLine(Color.White, Offset(w * 0.26f, h * 0.68f), Offset(w * 0.26f, h * 0.38f), strokeWidth = w * 0.075f, cap = StrokeCap.Round)
                    drawLine(Color.White, Offset(w * 0.38f, h * 0.68f), Offset(w * 0.38f, h * 0.30f), strokeWidth = w * 0.075f, cap = StrokeCap.Round)
                    drawCircle(Color.White, radius = w * 0.20f, center = Offset(w * 0.62f, h * 0.48f))
                    drawCircle(Color.White, radius = w * 0.14f, center = Offset(w * 0.78f, h * 0.58f))
                    drawRoundRect(Color.White, Offset(w * 0.48f, h * 0.50f), Size(w * 0.42f, h * 0.22f), CornerRadius(w * 0.11f, w * 0.11f))
                }
                StreamingServiceSource.NETEASE -> {
                    // Classic music clef in circular emblem
                    drawCircle(Color.White, radius = w * 0.38f, center = Offset(cx, cy), style = Stroke(width = w * 0.095f))
                    drawCircle(Color.White, radius = w * 0.14f, center = Offset(cx, cy + h * 0.06f), style = Stroke(width = w * 0.085f))
                    drawLine(Color.White, Offset(cx + w * 0.10f, cy + h * 0.06f), Offset(cx + w * 0.10f, h * 0.22f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
                }
                StreamingServiceSource.QQ_MUSIC -> {
                    // Bright yellow beamed note on emerald badge
                    drawLine(Color(0xFFFFE64D), Offset(w * 0.56f, h * 0.70f), Offset(w * 0.56f, h * 0.20f), strokeWidth = w * 0.11f, cap = StrokeCap.Round)
                    val flag = Path().apply {
                        moveTo(w * 0.56f, h * 0.20f)
                        quadraticTo(w * 0.84f, h * 0.28f, w * 0.76f, h * 0.46f)
                    }
                    drawPath(flag, Color(0xFFFFE64D), style = Stroke(width = w * 0.11f, cap = StrokeCap.Round))
                    drawCircle(Color(0xFFFFE64D), radius = w * 0.18f, center = Offset(w * 0.42f, h * 0.72f))
                }
                StreamingServiceSource.CUSTOM_IMPORT -> {
                    drawLine(Color(0xFF111111), Offset(cx, h * 0.22f), Offset(cx, h * 0.78f), strokeWidth = w * 0.12f, cap = StrokeCap.Round)
                    drawLine(Color(0xFF111111), Offset(w * 0.22f, cy), Offset(w * 0.78f, cy), strokeWidth = w * 0.12f, cap = StrokeCap.Round)
                }
            }
        }
    }
}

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

    var signingInService by remember { mutableStateOf<StreamingServiceSource?>(null) }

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
                        "CONNECT ACCOUNTS & IMPORT PLAYLISTS",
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
                                        openedTracks.firstOrNull()?.let { first -> com.example.orng.online.BounzeSmartQueueBridge.onPlayTrackWithQueue?.invoke(first, openedTracks) ?: playItemWithMemory(first) }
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
                                        val shuf = openedTracks.shuffled(); shuf.firstOrNull()?.let { first -> com.example.orng.online.BounzeSmartQueueBridge.onPlayTrackWithQueue?.invoke(first, shuf) ?: playItemWithMemory(first) }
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
                                                .clickable { com.example.orng.online.BounzeSmartQueueBridge.onPlayTrackWithQueue?.invoke(tr, openedTracks) ?: playItemWithMemory(tr) }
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
                                                Text(tr.title, fontFamily = tokens.displayFont, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                                Text(tr.artist, fontSize = 12.sp, color = tokens.palette.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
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
                                    .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                                    .clickable { activeTab = idx }
                                    .padding(vertical = 9.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp,
                                    color = if (sel) Color(0xFF111111) else tokens.palette.ink,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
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

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(end = 2.dp, bottom = 2.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .matchParentSize()
                                                .offset(x = 2.5.dp, y = 2.5.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(tokens.shadowColor)
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(tokens.palette.surface)
                                                .border(
                                                    width = if (connected) 2.2.dp else 1.8.dp,
                                                    color = if (connected) Color(svc.accentHex) else tokens.palette.borderColor,
                                                    shape = RoundedCornerShape(16.dp)
                                                )
                                                .clickable {
                                                    signingInService = svc
                                                }
                                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                                            ) {
                                                BounzePlatformBrandLogo(service = svc)
                                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(
                                                        text = svc.displayName,
                                                        fontFamily = tokens.displayFont,
                                                        fontWeight = FontWeight.Black,
                                                        fontSize = 15.5.sp,
                                                        color = tokens.palette.ink,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        softWrap = false,
                                                    )
                                                    Text(
                                                        text = if (connected) "Signed in \u2022 Tap to manage or sign out" else svc.credentialHint,
                                                        fontFamily = tokens.bodyFont,
                                                        fontSize = 12.sp,
                                                        color = tokens.palette.inkMuted,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        softWrap = false,
                                                    )
                                                }
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(if (connected) Color(0xFFCCFF00) else Color(0xFF7CD4FF))
                                                    .border(1.6.dp, Color(0xFF111111), CircleShape)
                                                    .padding(horizontal = 11.dp, vertical = 6.dp)
                                            ) {
                                                if (connected) {
                                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(13.dp))
                                                }
                                                Text(
                                                    text = if (connected) "LINKED" else "SIGN IN",
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 9.5.sp,
                                                    color = Color(0xFF111111)
                                                )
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
                                            .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
                                            .padding(16.dp)
                                    ) {
                                        Text("IMPORT FROM PLAYLIST LINK", fontFamily = tokens.displayFont, fontWeight = FontWeight.Black, fontSize = 16.sp, color = tokens.palette.ink)
                                        Text(
                                            "Paste any public playlist link from your favorite music platform to import and play it right inside BOUNZE.",
                                            fontFamily = tokens.bodyFont,
                                            fontSize = 12.5.sp,
                                            color = tokens.palette.inkMuted
                                        )
                                        StreamingInputBox(
                                            value = importUrl,
                                            placeholder = "Paste playlist link (https://...)",
                                            onValueChange = { importUrl = it }
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(tokens.palette.surface2)
                                                    .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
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
                                                                onShowToast("Could not read playlist link. Make sure it is public or paste tracklist below.")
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
                                            .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
                                            .padding(16.dp)
                                    ) {
                                        Text("IMPORT FROM TEXT / M3U / CSV", fontFamily = tokens.displayFont, fontWeight = FontWeight.Black, fontSize = 16.sp, color = tokens.palette.ink)
                                        Text("Paste lines like \"Artist - Song Title\", M3U8 files, or CSV exports.", fontFamily = tokens.bodyFont, fontSize = 12.5.sp, color = tokens.palette.inkMuted)
                                        StreamingInputBox(
                                            value = importTitle,
                                            placeholder = "Playlist Name",
                                            onValueChange = { importTitle = it }
                                        )
                                        StreamingInputBox(
                                            value = importTracklistText,
                                            placeholder = "Artist - Song Title\nArtist 2 - Song Title 2",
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
                                            Text("Sign in to a platform or import a playlist link to see your playlists here.", color = tokens.palette.inkMuted)
                                        }
                                    }
                                } else {
                                    itemsIndexed(syncSnap.playlists, key = { i, it -> "svpl_${it.service.id}_${it.id}_$i" }) { _, pl ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(tokens.palette.surface)
                                                .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                                                .clickable { openPlaylist(pl) }
                                                .padding(12.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(tokens.palette.surface2)
                                                    .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                                            ) {
                                                if (pl.artworkUrl.startsWith("http")) {
                                                    AsyncImage(model = pl.artworkUrl, contentDescription = pl.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                                } else {
                                                    Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = Color(pl.service.accentHex), modifier = Modifier.size(26.dp))
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(pl.title, fontFamily = tokens.displayFont, fontWeight = FontWeight.Black, fontSize = 15.sp, color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                                Text("${pl.service.displayName} \u2022 ${maxOf(pl.trackCount, pl.tracks.size)} tracks", fontFamily = tokens.bodyFont, fontSize = 11.5.sp, color = tokens.palette.inkMuted, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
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

    // In-App WebView Sign-In Screen
    val targetSvc = signingInService
    if (targetSvc != null) {
        val alreadyLinked = syncSnap.connectedServices.contains(targetSvc) ||
            BounzeMultiServicePlaylistEngine.isServiceConnected(context, targetSvc)
        BounzePlatformWebSignInDialog(
            service = targetSvc,
            isCurrentlyConnected = alreadyLinked,
            onConnected = { primary, extra ->
                if (targetSvc != StreamingServiceSource.YOUTUBE_MUSIC) {
                    BounzeMultiServicePlaylistEngine.saveServiceCredential(context, targetSvc, primary, extra)
                }
                signingInService = null
                scope.launch {
                    refreshAll()
                    onShowToast("Signed in to ${targetSvc.displayName}!")
                }
            },
            onDisconnect = {
                BounzeMultiServicePlaylistEngine.clearServiceCredential(context, targetSvc)
                signingInService = null
                scope.launch {
                    refreshAll()
                    onShowToast("Signed out of ${targetSvc.displayName}")
                }
            },
            onDismiss = { signingInService = null }
        )
    }
}

@Composable
private fun BounzePlatformWebSignInDialog(
    service: StreamingServiceSource,
    isCurrentlyConnected: Boolean,
    onConnected: (primary: String, extra: String) -> Unit,
    onDisconnect: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val ctxApp = LocalContext.current
    val scope = rememberCoroutineScope()
    val cfg = remember(service) { platformAuthConfigFor(service) }
    var statusText by remember(service) { mutableStateOf("Sign in to ${service.displayName} below") }
    var loadProgress by remember(service) { mutableIntStateOf(15) }
    var useDesktopUa by remember(service) { mutableStateOf(false) }
    var showManualFallback by remember(service) { mutableStateOf(false) }
    var manualPrimary by remember(service) { mutableStateOf("") }
    var manualExtra by remember(service) { mutableStateOf("") }
    var capturedOnce by remember(service) { mutableStateOf(false) }
    var capturedExtra by remember(service) { mutableStateOf("") }
    var webViewRef by remember(service) { mutableStateOf<WebView?>(null) }

    fun buildSafeUa(ctx: android.content.Context, desktop: Boolean): String {
        return if (desktop) {
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
        } else {
            val nativeUa = runCatching { WebSettings.getDefaultUserAgent(ctx) }.getOrDefault("")
            nativeUa
                .replace("; wv", "")
                .replace(Regex("""Version/\d+\.\d+\s+"""), "")
                .ifBlank {
                    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
                }
        }
    }

    fun deliverAuth(view: WebView?, primary: String, extra: String = capturedExtra) {
        val clean = primary.trim().trim('"')
        if (!capturedOnce && clean.isNotBlank()) {
            capturedOnce = true
            view?.post {
                statusText = "Connected! Syncing ${service.displayName}..."
                onConnected(clean, extra.trim())
            }
        }
    }

    fun triggerLiveWebSync(view: WebView?, manualTap: Boolean) {
        val wv = view ?: return
        val curUrl = wv.url.orEmpty()
        val cm = CookieManager.getInstance()
        val cookies = runCatching { cm.getCookie(curUrl).orEmpty() }.getOrDefault("")

        when (service) {
            StreamingServiceSource.YOUTUBE_MUSIC -> {
                val c1 = runCatching { cm.getCookie("https://music.youtube.com").orEmpty() }.getOrDefault("")
                val c2 = runCatching { cm.getCookie("https://www.youtube.com").orEmpty() }.getOrDefault("")
                val merged = listOf(c1, c2, cookies).filter { it.isNotBlank() }.joinToString("; ")
                val sapisid = com.example.orng.online.YouTubePersonalLibraryClient.extractSapisidFromCookie(merged)
                val onYtm = curUrl.contains("music.youtube.com", true) && !curUrl.contains("accounts.google.com", true)
                if (sapisid.isNotBlank() && (onYtm || manualTap)) {
                    if (!capturedOnce) {
                        capturedOnce = true
                        statusText = "Syncing real YouTube Music playlists & likes..."
                        com.example.orng.online.YouTubePersonalLibraryClient.saveYouTubeMusicCookies(ctxApp, merged)
                        scope.launch {
                            com.example.orng.online.YouTubePersonalLibraryClient.fetchFullPersonalLibrary(ctxApp)
                            onConnected("ytm_cookie_ready", "")
                        }
                    }
                } else if (manualTap) {
                    statusText = "Finish signing in to Google on YouTube Music, then tap SYNC."
                }
            }
            StreamingServiceSource.SPOTIFY -> {
                statusText = "Pulling your real Spotify playlists & Liked Songs..."
                wv.evaluateJavascript(
                    """(async function(){
                        try {
                          const tr = await fetch('https://open.spotify.com/get_access_token?reason=transport&productType=web_player',{credentials:'include'});
                          const td = await tr.json();
                          const tok = td && td.accessToken ? td.accessToken : '';
                          if (!tok || td.isAnonymous) { window.BounzeSyncBridge.onStatus('Sign in to Spotify first, then tap SYNC.'); return; }
                          window.BounzeSyncBridge.onToken(tok, '');
                          const hdr = { Authorization: 'Bearer ' + tok };
                          const out = [];
                          const lr = await fetch('https://api.spotify.com/v1/me/tracks?limit=50', { headers: hdr });
                          if (lr.ok) {
                            const ld = await lr.json();
                            const lTracks = (ld.items||[]).map(x => x.track).filter(Boolean).map(t => ({
                              title: t.name||'',
                              artist: (t.artists||[]).map(a=>a.name).join(', '),
                              album: (t.album&&t.album.name)||'',
                              durationSec: Math.round((t.duration_ms||0)/1000),
                              thumbnailUrl: (t.album&&t.album.images&&t.album.images[0]&&t.album.images[0].url)||''
                            }));
                            if (lTracks.length) out.push({ id:'sp_liked', title:'Liked Songs', subtitle:'Spotify Library', isLiked:true, trackCount:ld.total||lTracks.length, artworkUrl:lTracks[0].thumbnailUrl||'', tracks:lTracks });
                          }
                          const pr = await fetch('https://api.spotify.com/v1/me/playlists?limit=40', { headers: hdr });
                          if (pr.ok) {
                            const pd = await pr.json();
                            for (const p of (pd.items||[])) {
                              out.push({
                                id: 'sp_' + p.id,
                                title: p.name||'',
                                subtitle: (p.owner&&p.owner.display_name)||'Spotify Playlist',
                                trackCount: (p.tracks&&p.tracks.total)||0,
                                artworkUrl: (p.images&&p.images[0]&&p.images[0].url)||'',
                                sourceUrl: (p.external_urls&&p.external_urls.spotify)||'',
                                tracks: []
                              });
                            }
                          }
                          window.BounzeSyncBridge.onPlaylistsSynced(JSON.stringify(out), tok, '');
                        } catch(e) { window.BounzeSyncBridge.onStatus('Open open.spotify.com signed in, then tap SYNC.'); }
                    })();""",
                    null
                )
            }
            StreamingServiceSource.DEEZER -> {
                statusText = "Reading your real Deezer profile & playlists..."
                wv.evaluateJavascript(
                    """(async function(){
                        try {
                          const r = await fetch('https://www.deezer.com/ajax/gw-light.php?method=deezer.getUserData&input=3&api_version=1.0&api_token=', { credentials:'include' });
                          const d = await r.json();
                          const uid = d && d.results && d.results.USER && d.results.USER.USER_ID ? String(d.results.USER.USER_ID) : '';
                          if (uid && uid !== '0') {
                            window.BounzeSyncBridge.onToken(uid, '');
                          } else {
                            window.BounzeSyncBridge.onStatus('Sign in to Deezer first, then tap SYNC.');
                          }
                        } catch(e) { window.BounzeSyncBridge.onStatus('Sign in to Deezer first, then tap SYNC.'); }
                    })();""",
                    null
                )
            }
            StreamingServiceSource.APPLE_MUSIC -> {
                val mMut = Regex("""media-user-token=([^;]+)""").find(cookies)
                if (mMut != null && mMut.groupValues[1].length > 25) {
                    deliverAuth(wv, mMut.groupValues[1], capturedExtra)
                } else if (manualTap) {
                    statusText = "Sign in to Apple Music & open Library, then tap SYNC."
                }
            }
            else -> {
                if (manualTap) {
                    statusText = "Finish signing in & open your Library page, or tap MANUAL to paste a playlist link."
                }
            }
        }
    }

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = false) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                BrutalModalTopHeader(
                    title = "SIGN IN TO ${service.displayName.uppercase(Locale.US)}",
                    subtitle = statusText.uppercase(Locale.US),
                    headerBg = cfg.headerBg,
                    onClose = onDismiss
                )

                if (loadProgress in 1..99 && !showManualFallback) {
                    Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(Color(0xFF14161D))) {
                        Box(modifier = Modifier.fillMaxWidth(loadProgress / 100f).height(3.dp).background(Color(0xFFCCFF00)))
                    }
                }

                if (showManualFallback) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(20.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            BounzePlatformBrandLogo(service = service)
                            Column {
                                Text("MANUAL LINK OR ACCOUNT ID", fontFamily = tokens.displayFont, fontWeight = FontWeight.Black, fontSize = 16.sp, color = tokens.palette.ink)
                                Text(cfg.manualPrompt, fontFamily = tokens.bodyFont, fontSize = 12.sp, color = tokens.palette.inkMuted)
                            }
                        }
                        StreamingInputBox(value = manualPrimary, placeholder = cfg.manualPrompt, onValueChange = { manualPrimary = it })
                        if (service == StreamingServiceSource.APPLE_MUSIC || service == StreamingServiceSource.QOBUZ) {
                            StreamingInputBox(
                                value = manualExtra,
                                placeholder = if (service == StreamingServiceSource.APPLE_MUSIC) "Optional Developer JWT" else "Optional App ID",
                                onValueChange = { manualExtra = it }
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(13.dp))
                                .background(Color(0xFFCCFF00))
                                .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(13.dp))
                                .clickable(enabled = manualPrimary.isNotBlank()) {
                                    onConnected(manualPrimary.trim(), manualExtra.trim())
                                }
                                .padding(vertical = 12.dp)
                        ) {
                            Text("CONNECT ${service.displayName.uppercase(Locale.US)}", fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 11.5.sp, color = Color(0xFF111111))
                        }
                    }
                } else {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth().background(Color(0xFF14161D))) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                    setBackgroundColor(android.graphics.Color.parseColor("#14161D"))
                                    isFocusable = true
                                    isFocusableInTouchMode = true
                                    webViewRef = this

                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.databaseEnabled = true
                                    settings.useWideViewPort = true
                                    settings.loadWithOverviewMode = true
                                    settings.javaScriptCanOpenWindowsAutomatically = true
                                    settings.setSupportMultipleWindows(false)
                                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                    settings.userAgentString = buildSafeUa(ctx, useDesktopUa)

                                    val cm = CookieManager.getInstance()
                                    cm.setAcceptCookie(true)
                                    cm.setAcceptThirdPartyCookies(this, true)

                                    addJavascriptInterface(
                                        object {
                                            @JavascriptInterface
                                            fun onToken(primary: String, extra: String) {
                                                deliverAuth(this@apply, primary, extra)
                                            }

                                            @JavascriptInterface
                                            fun onPlaylistsSynced(jsonPayload: String, primary: String, extra: String) {
                                                val saved = BounzeMultiServicePlaylistEngine.ingestWebViewSyncedPlaylistsJson(
                                                    ctxApp,
                                                    service,
                                                    jsonPayload
                                                )
                                                post {
                                                    statusText = "Synced $saved real playlists from ${service.displayName}!"
                                                }
                                                deliverAuth(this@apply, primary.ifBlank { "synced_$saved" }, extra)
                                            }

                                            @JavascriptInterface
                                            fun onStatus(msg: String) {
                                                post { statusText = msg }
                                            }
                                        },
                                        "BounzeSyncBridge"
                                    )

                                    webChromeClient = object : WebChromeClient() {
                                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                            loadProgress = newProgress
                                        }
                                    }

                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                            val target = request?.url?.toString().orEmpty()
                                            if (target.startsWith("intent://", true) ||
                                                target.startsWith("market://", true) ||
                                                target.contains("play.google.com/store", true) ||
                                                target.startsWith("spotify://", true) ||
                                                target.startsWith("deezer://", true) ||
                                                target.startsWith("tidal://", true) ||
                                                target.startsWith("audiomack://", true) ||
                                                target.startsWith("soundcloud://", true) ||
                                                target.startsWith("vnd.youtube", true)
                                            ) {
                                                return true
                                            }
                                            return false
                                        }

                                        override fun shouldInterceptRequest(
                                            view: WebView?,
                                            request: WebResourceRequest?
                                        ): WebResourceResponse? {
                                            val url = request?.url?.toString().orEmpty()
                                            val hdrs = request?.requestHeaders.orEmpty()
                                            fun hdr(name: String): String =
                                                hdrs.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value.orEmpty().trim()

                                            when (service) {
                                                StreamingServiceSource.SPOTIFY -> {
                                                    if (url.contains("api.spotify.com/", true) || url.contains("api-partner.spotify.com/", true)) {
                                                        val auth = hdr("Authorization")
                                                        if (auth.startsWith("Bearer ", true) && auth.length > 40) {
                                                            deliverAuth(view, auth.removePrefix("Bearer ").trim())
                                                        }
                                                    }
                                                }
                                                StreamingServiceSource.APPLE_MUSIC -> {
                                                    if (url.contains("api.music.apple.com/", true) || url.contains("amp-api.music.apple.com/", true)) {
                                                        val auth = hdr("Authorization")
                                                        if (auth.startsWith("Bearer ", true) && auth.length > 40) {
                                                            capturedExtra = auth.removePrefix("Bearer ").trim()
                                                        }
                                                        val mut = hdr("Music-User-Token").ifBlank { hdr("media-user-token") }
                                                        if (mut.length > 25 && capturedExtra.isNotBlank()) {
                                                            deliverAuth(view, mut, capturedExtra)
                                                        }
                                                    }
                                                }
                                                StreamingServiceSource.QOBUZ -> {
                                                    if (url.contains("qobuz.com/api.json/", true)) {
                                                        val appId = hdr("X-App-Id")
                                                        if (appId.isNotBlank()) capturedExtra = appId
                                                        val tok = hdr("X-User-Auth-Token")
                                                        if (tok.length > 12) deliverAuth(view, tok, capturedExtra)
                                                    }
                                                }
                                                StreamingServiceSource.TIDAL -> {
                                                    if (url.contains("api.tidal.com/", true) || url.contains("listen.tidal.com/v1/", true)) {
                                                        val auth = hdr("Authorization")
                                                        if (auth.startsWith("Bearer ", true) && auth.length > 30) {
                                                            deliverAuth(view, auth.removePrefix("Bearer ").trim())
                                                        }
                                                    }
                                                }
                                                StreamingServiceSource.DEEZER -> {
                                                    val mUid = Regex("""/user/(\d{4,15})""").find(url)
                                                    if (mUid != null) deliverAuth(view, mUid.groupValues[1])
                                                }
                                                StreamingServiceSource.NETEASE -> {
                                                    val mUid = Regex("""[?&]uid=(\d{4,15})""").find(url)
                                                    if (mUid != null) deliverAuth(view, mUid.groupValues[1])
                                                }
                                                StreamingServiceSource.SOUNDCLOUD -> {
                                                    if (url.contains("api-v2.soundcloud.com/me", true)) {
                                                        val auth = hdr("Authorization")
                                                        if (auth.length > 20) deliverAuth(view, auth)
                                                    }
                                                }
                                                else -> Unit
                                            }
                                            return super.shouldInterceptRequest(view, request)
                                        }

                                        override fun onPageFinished(view: WebView?, url: String?) {
                                            super.onPageFinished(view, url)
                                            loadProgress = 100
                                            val u = url.orEmpty()
                                            if (service == StreamingServiceSource.YOUTUBE_MUSIC && u.contains("music.youtube.com", true)) {
                                                triggerLiveWebSync(view, manualTap = false)
                                            } else if (service == StreamingServiceSource.SPOTIFY && u.contains("open.spotify.com", true) && !u.contains("login", true)) {
                                                triggerLiveWebSync(view, manualTap = false)
                                            } else if (service == StreamingServiceSource.DEEZER && u.contains("deezer.com", true) && !u.contains("login", true)) {
                                                triggerLiveWebSync(view, manualTap = false)
                                            } else if (service == StreamingServiceSource.APPLE_MUSIC && u.contains("music.apple.com", true)) {
                                                triggerLiveWebSync(view, manualTap = false)
                                            } else if (service == StreamingServiceSource.QQ_MUSIC) {
                                                val cookies = runCatching { CookieManager.getInstance().getCookie(u).orEmpty() }.getOrDefault("")
                                                val mUin = Regex("""(?:uin|wxuin)=o?(\d{5,15})""").find(cookies)
                                                if (mUin != null) deliverAuth(view, mUin.groupValues[1])
                                            } else if (service == StreamingServiceSource.AUDIOMACK && u.contains("audiomack.com/", true) && !u.contains("/login", true)) {
                                                val cookies = runCatching { CookieManager.getInstance().getCookie(u).orEmpty() }.getOrDefault("")
                                                if (cookies.contains("am_user", true)) {
                                                    val slug = u.substringAfter("audiomack.com/").substringBefore("/").substringBefore("?")
                                                    if (slug.length >= 2 && slug !in setOf("trending", "top-songs", "playlists", "search")) {
                                                        deliverAuth(view, slug)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    loadUrl(cfg.loginUrl)
                                }
                            }
                        )
                    }
                }

                // Bottom Sign-In Utility Bar (Real SYNC LIBRARY button — ZERO fake linked placeholders!)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.palette.surface)
                        .border(1.8.dp, tokens.palette.borderColor)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (useDesktopUa) Color(0xFFCCFF00) else tokens.palette.surface2)
                            .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                            .clickable {
                                showManualFallback = false
                                useDesktopUa = !useDesktopUa
                                webViewRef?.let { wv ->
                                    wv.settings.userAgentString = buildSafeUa(wv.context, useDesktopUa)
                                    wv.loadUrl(cfg.loginUrl)
                                }
                            }
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                    ) {
                        Text(if (useDesktopUa) "DESKTOP" else "MOBILE", fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp, color = if (useDesktopUa) Color(0xFF111111) else tokens.palette.ink)
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (showManualFallback) Color(0xFFFF9DE2) else tokens.palette.surface2)
                            .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                            .clickable { showManualFallback = !showManualFallback }
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                    ) {
                        Text(if (showManualFallback) "WEB SIGN IN" else "MANUAL", fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp, color = if (showManualFallback) Color(0xFF111111) else tokens.palette.ink)
                    }

                    Spacer(Modifier.weight(1f))

                    if (isCurrentlyConnected) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFFF6B6B))
                                .border(1.4.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                .clickable(onClick = onDisconnect)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("SIGN OUT", fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp, color = Color(0xFF111111), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFCCFF00))
                                .border(1.4.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                .clickable { triggerLiveWebSync(webViewRef, manualTap = true) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("SYNC LIBRARY", fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp, color = Color(0xFF111111), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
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
            .border(1.4.dp, tokens.palette.borderColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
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
