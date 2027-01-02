package com.example.orng.ui.studio

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Wifi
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import coil.compose.AsyncImage
import com.example.orng.PlaybackUiState
import com.example.orng.audio.AudioAnalysisBus
import com.example.orng.widgets.BauhausGridWidgetReceiver
import com.example.orng.widgets.Boombox80sWidgetReceiver
import com.example.orng.widgets.BounzeWidgetArtRenderer
import com.example.orng.widgets.BounzeWidgetRenderState
import com.example.orng.widgets.BounzyMascotWidgetReceiver
import com.example.orng.widgets.CandyBentoWidgetReceiver
import com.example.orng.widgets.CassetteTapeWidgetReceiver
import com.example.orng.widgets.CdJewelCaseWidgetReceiver
import com.example.orng.widgets.CompactVinylWidgetReceiver
import com.example.orng.widgets.CompanionTimerWidgetReceiver
import com.example.orng.widgets.Coverflow3dWidgetReceiver
import com.example.orng.widgets.CrtMonitorWidgetReceiver
import com.example.orng.widgets.DualDjDeckWidgetReceiver
import com.example.orng.widgets.FrostedPillWidgetReceiver
import com.example.orng.widgets.HandheldDmgWidgetReceiver
import com.example.orng.widgets.IpodClassicWidgetReceiver
import com.example.orng.widgets.IpodMediumWidgetReceiver
import com.example.orng.widgets.KaraokeStageWidgetReceiver
import com.example.orng.widgets.LyricPosterWidgetReceiver
import com.example.orng.widgets.LyricsWidgetReceiver
import com.example.orng.widgets.MiniBookshelfWidgetReceiver
import com.example.orng.widgets.MiniDiscDeckWidgetReceiver
import com.example.orng.widgets.MpcDrumPadWidgetReceiver
import com.example.orng.widgets.NeonJukeboxWidgetReceiver
import com.example.orng.widgets.NowPlayingWidgetReceiver
import com.example.orng.widgets.PhotocardHoloWidgetReceiver
import com.example.orng.widgets.PolaroidCardWidgetReceiver
import com.example.orng.widgets.ReelToReelWidgetReceiver
import com.example.orng.widgets.RetroFmRadioWidgetReceiver
import com.example.orng.widgets.RisoPrintWidgetReceiver
import com.example.orng.widgets.SpectrumBarsWidgetReceiver
import com.example.orng.widgets.StudioDeckProWidgetReceiver
import com.example.orng.widgets.SwissPosterWidgetReceiver
import com.example.orng.widgets.TechTelemetryWidgetReceiver
import com.example.orng.widgets.VinylRecordWidgetReceiver
import com.example.orng.widgets.VuConsoleWidgetReceiver
import com.example.orng.widgets.WalkmanDeckWidgetReceiver
import com.example.orng.widgets.WidgetSyncManager
import com.example.orng.widgets.Y2kWindowWidgetReceiver
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private enum class StageBackdropPattern { GRID, DOTS, MESH, BRUSHED }

private data class HardwareWallpaperPreset(
    val id: String,
    val label: String,
    val topColor: Color,
    val midColor: Color,
    val bottomColor: Color,
    val sheenA: Color,
    val sheenB: Color,
    val pattern: StageBackdropPattern,
    val isDark: Boolean
)

private val hardwareWallpapers = listOf(
    HardwareWallpaperPreset(
        id = "MIDNIGHT_SLATE",
        label = "Midnight Slate",
        topColor = Color(0xFF0C1018),
        midColor = Color(0xFF131A26),
        bottomColor = Color(0xFF090C12),
        sheenA = Color(0xFF334155),
        sheenB = Color(0xFF1E293B),
        pattern = StageBackdropPattern.GRID,
        isDark = true
    ),
    HardwareWallpaperPreset(
        id = "STUDIO_CREAM",
        label = "Studio Cream",
        topColor = Color(0xFFF4F1EA),
        midColor = Color(0xFFECE7DC),
        bottomColor = Color(0xFFE3DDD0),
        sheenA = Color(0xFFFFFFFF),
        sheenB = Color(0xFFD6CFC0),
        pattern = StageBackdropPattern.DOTS,
        isDark = false
    ),
    HardwareWallpaperPreset(
        id = "DUSK_MESH",
        label = "Dusk Mesh",
        topColor = Color(0xFF1C1424),
        midColor = Color(0xFF2D1C34),
        bottomColor = Color(0xFF130E18),
        sheenA = Color(0xFFB4536A),
        sheenB = Color(0xFF4C3575),
        pattern = StageBackdropPattern.MESH,
        isDark = true
    ),
    HardwareWallpaperPreset(
        id = "MATTE_GRAPHITE",
        label = "Matte Graphite",
        topColor = Color(0xFF141519),
        midColor = Color(0xFF1B1D23),
        bottomColor = Color(0xFF0E0F12),
        sheenA = Color(0xFF2D313B),
        sheenB = Color(0xFF1E2129),
        pattern = StageBackdropPattern.BRUSHED,
        isDark = true
    )
)

private data class HardwareWidgetStyleOption(
    val id: String,
    val label: String,
    val modelCode: String,
    val gridSize: String,
    val glanceWidgetId: String?,
    val aspectRatio: Float
)

private val hardwareWidgetStyles = listOf(
    HardwareWidgetStyleOption("ACTIVE", "Active Deck", "BNZ-00", "", null, 656f / 312f),
    HardwareWidgetStyleOption("COMPACT_BAR", "Compact Bar", "BNZ-01", "4x1", "FROSTED_PILL", 656f / 260f),
    HardwareWidgetStyleOption("HARDWARE_DECK", "Hardware Deck", "BNZ-02", "4x2", "STUDIO_DECK_PRO", 656f / 312f),
    HardwareWidgetStyleOption("VINYL_TURNTABLE", "Vinyl Turntable", "BNZ-03", "4x2", "VINYL_RECORD", 656f / 312f),
    HardwareWidgetStyleOption("CASSETTE_MINI", "Cassette Mini", "BNZ-04", "4x2", "CASSETTE_TAPE", 656f / 312f),
    HardwareWidgetStyleOption("LYRIC_STRIP", "Lyric Strip", "BNZ-05", "4x2", "LIVE_LYRICS", 656f / 312f),
    HardwareWidgetStyleOption("SPECTRUM_STUDIO", "Spectrum Studio", "BNZ-06", "4x2", "SPECTRUM_BARS", 656f / 312f)
)

private data class HardwareAccentFinish(
    val id: String,
    val label: String,
    val accent: Color,
    val onAccent: Color
)

private val hardwareAccentFinishes = listOf(
    HardwareAccentFinish("SIGNAL_ORANGE", "Signal Orange", Color(0xFFFF4F00), Color(0xFFFFFFFF)),
    HardwareAccentFinish("ACID_VOLT", "Acid Volt", Color(0xFFCCFF00), Color(0xFF141519)),
    HardwareAccentFinish("STUDIO_CYAN", "Studio Cyan", Color(0xFF38BDF8), Color(0xFF0A0F18)),
    HardwareAccentFinish("PHOSPHOR_MINT", "Phosphor Mint", Color(0xFF22C55E), Color(0xFF08140C)),
    HardwareAccentFinish("COBALT_INK", "Cobalt Ink", Color(0xFF2563EB), Color(0xFFFFFFFF)),
    HardwareAccentFinish("CORAL_PULSE", "Coral Pulse", Color(0xFFFF4D79), Color(0xFFFFFFFF))
)

/**
 * Interactive Hardware Widget Stage for BOUNZE! Widget Studio.
 * Lets users inspect any home-screen widget across realistic dark & light launcher backdrops,
 * switch between Home Deck & Lock Screen surfaces, audition core hardware widget styles and
 * disciplined single-accent finishes in 1:1 fidelity with Android Glance, and pin in 1 tap.
 */
@Composable
fun BounzeOneUiWidgetPreviewStudio(
    widgetTitle: String,
    widgetGridSize: String,
    playback: PlaybackUiState,
    activeLyricLine: String,
    widgetPreviewContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val telemetry by AudioAnalysisBus.telemetry.collectAsState()

    var previewMode by remember { mutableStateOf("HOME") }
    var selectedWallpaperId by remember { mutableStateOf("MIDNIGHT_SLATE") }
    var selectedStyleId by remember { mutableStateOf("ACTIVE") }
    var selectedAccentId by remember { mutableStateOf("SIGNAL_ORANGE") }
    var simulateMotion by remember(playback.isPlaying) { mutableStateOf(playback.isPlaying) }
    var pinFeedback by remember { mutableStateOf<String?>(null) }

    // Keep the Active Deck slot synced whenever the user picks another widget from the catalog below.
    LaunchedEffect(widgetTitle) {
        selectedStyleId = "ACTIVE"
    }

    LaunchedEffect(pinFeedback) {
        if (pinFeedback != null) {
            delay(2800L)
            pinFeedback = null
        }
    }

    var clockTime by remember { mutableStateOf(SimpleDateFormat("HH:mm", Locale.US).format(Date())) }
    var dateStamp by remember { mutableStateOf(SimpleDateFormat("EEE, MMM d", Locale.US).format(Date()).uppercase(Locale.US)) }
    LaunchedEffect(Unit) {
        while (true) {
            clockTime = SimpleDateFormat("HH:mm", Locale.US).format(Date())
            dateStamp = SimpleDateFormat("EEE, MMM d", Locale.US).format(Date()).uppercase(Locale.US)
            delay(30_000L)
        }
    }

    var motionTick by remember { mutableIntStateOf(0) }
    val isLiveActive = playback.isPlaying || simulateMotion
    LaunchedEffect(isLiveActive, selectedStyleId) {
        if (isLiveActive && selectedStyleId != "ACTIVE") {
            while (true) {
                delay(320L)
                motionTick = (motionTick + 1) % 7200
            }
        }
    }

    val wallpaper = remember(selectedWallpaperId) {
        hardwareWallpapers.firstOrNull { it.id == selectedWallpaperId } ?: hardwareWallpapers.first()
    }
    val activeStyle = remember(selectedStyleId) {
        hardwareWidgetStyles.firstOrNull { it.id == selectedStyleId } ?: hardwareWidgetStyles.first()
    }
    val accentFinish = remember(selectedAccentId) {
        hardwareAccentFinishes.firstOrNull { it.id == selectedAccentId } ?: hardwareAccentFinishes.first()
    }

    val animatedAccent by animateColorAsState(
        targetValue = accentFinish.accent,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "accent_finish_color"
    )
    val animatedOnAccent by animateColorAsState(
        targetValue = accentFinish.onAccent,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "on_accent_finish_color"
    )

    val isAppDark = tokens.palette.isDark
    val chassisBg = if (isAppDark) Color(0xFF141519) else Color(0xFFF4F1EA)
    val chassisWell = if (isAppDark) Color(0xFF1B1D23) else Color(0xFFE9E4D9)
    val chassisHairline = if (isAppDark) Color(0xFF2B2F3A) else Color(0xFF141519)
    val chassisInk = if (isAppDark) Color(0xFFF4F1EA) else Color(0xFF141519)
    val chassisMuted = if (isAppDark) Color(0xFF9399A8) else Color(0xFF57534E)

    val statusInk = if (wallpaper.isDark) Color(0xFFF4F1EA) else Color(0xFF141519)
    val statusMuted = if (wallpaper.isDark) Color(0xFFA0A7B8) else Color(0xFF57534E)

    val track = playback.currentTrack
    val effectiveTitle = if (activeStyle.id == "ACTIVE") widgetTitle else activeStyle.label
    val effectiveGrid = if (activeStyle.id == "ACTIVE") widgetGridSize else activeStyle.gridSize
    val effectiveModelCode = if (activeStyle.id == "ACTIVE") "BNZ-LIVE" else activeStyle.modelCode

    // Cache remote track cover locally so Glance bitmap preview renders real album artwork cleanly
    var cachedArtPath by remember(track?.id, track?.artUri) {
        val raw = track?.artUri.orEmpty()
        val initial = when {
            raw.startsWith("http://", true) || raw.startsWith("https://", true) -> {
                val f = File(context.cacheDir, "widget_stage_${abs(raw.hashCode())}.jpg")
                if (f.exists() && f.length() > 512L) f.absolutePath else null
            }
            raw.isNotBlank() -> raw
            else -> File(context.cacheDir, "widget_cover_active.png").takeIf { it.exists() }?.absolutePath
        }
        mutableStateOf(initial)
    }

    LaunchedEffect(track?.id, track?.artUri) {
        val raw = track?.artUri.orEmpty()
        if (raw.startsWith("http://", true) || raw.startsWith("https://", true)) {
            val cached = File(context.cacheDir, "widget_stage_${abs(raw.hashCode())}.jpg")
            if (!cached.exists() || cached.length() <= 512L) {
                val downloaded = withContext(Dispatchers.IO) {
                    runCatching {
                        val conn = (URL(raw).openConnection() as HttpURLConnection).apply {
                            connectTimeout = 4500
                            readTimeout = 5000
                            instanceFollowRedirects = true
                            setRequestProperty("User-Agent", "BounzeAudioStudio/3.0")
                        }
                        try {
                            if (conn.responseCode in 200..299) {
                                conn.inputStream.use { inp ->
                                    cached.outputStream().use { out -> inp.copyTo(out) }
                                }
                                cached.length() > 512L
                            } else false
                        } finally {
                            conn.disconnect()
                        }
                    }.getOrDefault(false)
                }
                if (downloaded) cachedArtPath = cached.absolutePath
            }
        }
    }

    // Subtle live LED pulse for active playback telemetry
    val ledPulseTransition = rememberInfiniteTransition(label = "stage_led_pulse")
    val ledAlpha by ledPulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "led_alpha"
    )
    val energyScale by animateFloatAsState(
        targetValue = if (isLiveActive) (0.75f + telemetry.overallEnergy.coerceIn(0f, 1f) * 0.45f) else 0.4f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "energy_scale"
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(chassisBg)
            .border(1.dp, chassisHairline, RoundedCornerShape(18.dp))
            .padding(12.dp)
    ) {
        // 1. Hardware Deck Header: Surface Mode Switch + Motion LED + Grid Readout
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(chassisWell)
                    .border(1.dp, chassisHairline.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                    .padding(3.dp)
            ) {
                listOf("HOME" to "HOME DECK", "LOCK" to "LOCK SCREEN").forEach { (id, label) ->
                    val active = previewMode == id
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (active) animatedAccent else Color.Transparent)
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                previewMode = id
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = label,
                            color = if (active) animatedOnAccent else chassisInk,
                            fontFamily = tokens.monoFont,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Interactive live motion toggle pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(chassisWell)
                        .border(1.dp, chassisHairline.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            simulateMotion = !simulateMotion
                        }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(
                                if (isLiveActive) animatedAccent.copy(alpha = ledAlpha)
                                else chassisMuted.copy(alpha = 0.5f)
                            )
                    )
                    Text(
                        text = if (isLiveActive) "LIVE" else "IDLE",
                        color = chassisInk,
                        fontFamily = tokens.monoFont,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(chassisWell)
                        .border(1.dp, chassisHairline.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = effectiveGrid.uppercase(Locale.US),
                        color = chassisMuted,
                        fontFamily = tokens.monoFont,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 2. Widget Style Selector Row
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            StageSectionLabel(
                label = "WIDGET STYLE",
                readout = "$effectiveModelCode • ${effectiveTitle.uppercase(Locale.US)}",
                ink = chassisMuted,
                monoFont = tokens.monoFont
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                hardwareWidgetStyles.forEach { style ->
                    val selected = style.id == selectedStyleId
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) animatedAccent else chassisWell)
                            .border(
                                width = 1.dp,
                                color = if (selected) chassisHairline else chassisHairline.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(9.dp)
                            )
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                selectedStyleId = style.id
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = style.label,
                            color = if (selected) animatedOnAccent else chassisInk,
                            fontFamily = tokens.bodyFont,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 3. Milled Anodized Phone Chassis + Interactive Launcher Stage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF343844),
                            Color(0xFF1A1C23),
                            Color(0xFF0E1015),
                            Color(0xFF282C36)
                        )
                    )
                )
                .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(30.dp))
                .padding(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(25.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(wallpaper.topColor, wallpaper.midColor, wallpaper.bottomColor)
                        )
                    )
                    .border(1.dp, Color(0x22000000), RoundedCornerShape(25.dp))
            ) {
                // Architectural wallpaper finish canvas
                Canvas(modifier = Modifier.matchParentSize()) {
                    when (wallpaper.pattern) {
                        StageBackdropPattern.GRID -> {
                            val step = 22.dp.toPx()
                            val lineColor = Color.White.copy(alpha = 0.045f)
                            var x = step
                            while (x < size.width) {
                                drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                                x += step
                            }
                            var y = step
                            while (y < size.height) {
                                drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                                y += step
                            }
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(animatedAccent.copy(alpha = 0.12f), Color.Transparent),
                                    center = Offset(size.width * 0.82f, size.height * 0.18f),
                                    radius = size.width * 0.62f
                                ),
                                radius = size.width * 0.62f,
                                center = Offset(size.width * 0.82f, size.height * 0.18f)
                            )
                        }
                        StageBackdropPattern.DOTS -> {
                            val step = 16.dp.toPx()
                            val dotColor = Color(0xFF141519).copy(alpha = 0.075f)
                            var y = step * 0.7f
                            while (y < size.height) {
                                var x = step * 0.7f
                                while (x < size.width) {
                                    drawCircle(dotColor, radius = 1.25f, center = Offset(x, y))
                                    x += step
                                }
                                y += step
                            }
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(wallpaper.sheenA.copy(alpha = 0.45f), Color.Transparent),
                                    center = Offset(size.width * 0.18f, size.height * 0.14f),
                                    radius = size.width * 0.7f
                                ),
                                radius = size.width * 0.7f,
                                center = Offset(size.width * 0.18f, size.height * 0.14f)
                            )
                        }
                        StageBackdropPattern.MESH -> {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(wallpaper.sheenA.copy(alpha = 0.30f), Color.Transparent),
                                    center = Offset(size.width * 0.18f, size.height * 0.20f),
                                    radius = size.width * 0.66f
                                ),
                                radius = size.width * 0.66f,
                                center = Offset(size.width * 0.18f, size.height * 0.20f)
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(wallpaper.sheenB.copy(alpha = 0.34f), Color.Transparent),
                                    center = Offset(size.width * 0.84f, size.height * 0.76f),
                                    radius = size.width * 0.70f
                                ),
                                radius = size.width * 0.70f,
                                center = Offset(size.width * 0.84f, size.height * 0.76f)
                            )
                        }
                        StageBackdropPattern.BRUSHED -> {
                            val stride = 4.dp.toPx()
                            var y = 2f
                            var idx = 0
                            while (y < size.height) {
                                val alpha = if (idx % 2 == 0) 0.028f else 0.015f
                                drawLine(
                                    color = Color.White.copy(alpha = alpha),
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1f
                                )
                                y += stride
                                idx++
                            }
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.05f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.20f)
                                    ),
                                    start = Offset(0f, 0f),
                                    end = Offset(size.width, size.height)
                                )
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Minimal Hardware Status Bar + Optical Camera Aperture
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = clockTime,
                            color = statusInk,
                            fontFamily = tokens.monoFont,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )

                        // Machined pinhole camera bezel
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF07090D))
                                .border(1.dp, Color(0xFF2D3340), CircleShape)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(3.5.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF1F2B3D))
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Canvas(modifier = Modifier.size(width = 12.dp, height = 9.dp)) {
                                val bw = size.width / 5.5f
                                for (i in 0 until 4) {
                                    val bh = size.height * (0.35f + i * 0.21f)
                                    val x = i * (bw * 1.38f)
                                    drawRoundRect(
                                        color = statusInk.copy(alpha = if (i < 3) 0.92f else 0.35f),
                                        topLeft = Offset(x, size.height - bh),
                                        size = Size(bw, bh),
                                        cornerRadius = CornerRadius(1.5f, 1.5f)
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Rounded.Wifi,
                                contentDescription = null,
                                tint = statusInk,
                                modifier = Modifier.size(11.5.dp)
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(statusInk.copy(alpha = 0.14f))
                                    .border(1.dp, statusInk.copy(alpha = 0.35f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 4.5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "94",
                                    color = statusInk,
                                    fontFamily = tokens.monoFont,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = previewMode,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                        label = "stage_surface_switch"
                    ) { mode ->
                        if (mode == "HOME") {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                // Clean Technical Date & Model Header
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = dateStamp,
                                            color = statusInk,
                                            fontFamily = tokens.monoFont,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Black,
                                            letterSpacing = 0.6.sp,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = effectiveTitle,
                                            color = statusMuted,
                                            fontFamily = tokens.bodyFont,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(statusInk.copy(alpha = 0.08f))
                                            .border(1.dp, statusInk.copy(alpha = 0.18f), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(animatedAccent)
                                        )
                                        Text(
                                            text = effectiveModelCode,
                                            color = statusInk,
                                            fontFamily = tokens.monoFont,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                // 1:1 LIVE WIDGET STAGE SLOT
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (activeStyle.glanceWidgetId == null) {
                                        widgetPreviewContent()
                                    } else {
                                        HardwareGlanceStylePreview(
                                            context = context,
                                            style = activeStyle,
                                            playback = playback,
                                            isLivePlaying = isLiveActive,
                                            artPath = cachedArtPath,
                                            activeLyricLine = activeLyricLine,
                                            accent = animatedAccent,
                                            onAccent = animatedOnAccent,
                                            wallpaperDark = wallpaper.isDark,
                                            motionTick = motionTick,
                                            onTogglePreviewPlay = {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                simulateMotion = !simulateMotion
                                            }
                                        )
                                    }
                                }

                                // Milled Hardware Launcher App Row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    HardwareLauncherIcon(
                                        label = "BOUNZE",
                                        icon = Icons.Rounded.MusicNote,
                                        chassisDark = wallpaper.isDark,
                                        iconTint = animatedAccent,
                                        labelColor = statusInk
                                    )
                                    HardwareLauncherIcon(
                                        label = "DECK",
                                        icon = Icons.Rounded.Radio,
                                        chassisDark = wallpaper.isDark,
                                        iconTint = statusInk,
                                        labelColor = statusInk
                                    )
                                    HardwareLauncherIcon(
                                        label = "EQ",
                                        icon = Icons.Rounded.Equalizer,
                                        chassisDark = wallpaper.isDark,
                                        iconTint = statusInk,
                                        labelColor = statusInk
                                    )
                                    HardwareLauncherIcon(
                                        label = "VAULT",
                                        icon = Icons.Rounded.LibraryMusic,
                                        chassisDark = wallpaper.isDark,
                                        iconTint = statusInk,
                                        labelColor = statusInk
                                    )
                                }

                                // Page Rail Indicator
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(Modifier.size(4.dp).clip(CircleShape).background(statusInk.copy(alpha = 0.28f)))
                                    Box(Modifier.width(14.dp).height(4.dp).clip(CircleShape).background(animatedAccent))
                                    Box(Modifier.size(4.dp).clip(CircleShape).background(statusInk.copy(alpha = 0.28f)))
                                }

                                // Architectural Bottom Dock
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(
                                            if (wallpaper.isDark) Color(0xCC161820)
                                            else Color(0xDCF7F4EE)
                                        )
                                        .border(
                                            1.dp,
                                            if (wallpaper.isDark) Color.White.copy(alpha = 0.14f)
                                            else Color(0xFF141519).copy(alpha = 0.18f),
                                            RoundedCornerShape(18.dp)
                                        )
                                        .padding(vertical = 7.dp, horizontal = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    HardwareDockButton(Icons.Rounded.Phone, wallpaper.isDark, statusInk)
                                    HardwareDockButton(Icons.Rounded.ChatBubble, wallpaper.isDark, statusInk)
                                    HardwareDockButton(Icons.Rounded.Album, wallpaper.isDark, animatedAccent)
                                    HardwareDockButton(Icons.Rounded.CameraAlt, wallpaper.isDark, statusInk)
                                }
                            }
                        } else {
                            // LOCK SCREEN + HARDWARE NOW BAR PREVIEW
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(11.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = statusMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = clockTime,
                                    color = statusInk,
                                    fontFamily = tokens.displayFont,
                                    fontSize = 44.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = (-1.5).sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = dateStamp,
                                    color = statusMuted,
                                    fontFamily = tokens.monoFont,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (activeStyle.glanceWidgetId == null) {
                                        widgetPreviewContent()
                                    } else {
                                        HardwareGlanceStylePreview(
                                            context = context,
                                            style = activeStyle,
                                            playback = playback,
                                            isLivePlaying = isLiveActive,
                                            artPath = cachedArtPath,
                                            activeLyricLine = activeLyricLine,
                                            accent = animatedAccent,
                                            onAccent = animatedOnAccent,
                                            wallpaperDark = wallpaper.isDark,
                                            motionTick = motionTick,
                                            onTogglePreviewPlay = {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                simulateMotion = !simulateMotion
                                            }
                                        )
                                    }
                                }

                                if (activeLyricLine.isNotBlank()) {
                                    Text(
                                        text = activeLyricLine.substringBefore("|||").trim(),
                                        color = statusInk.copy(alpha = 0.88f),
                                        fontFamily = tokens.bodyFont,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 10.dp)
                                    )
                                }

                                // Lock Screen Hardware Now Bar
                                val barBg = if (wallpaper.isDark) Color(0xEB14161D) else Color(0xF5F7F4EE)
                                val barInk = if (wallpaper.isDark) Color(0xFFF4F1EA) else Color(0xFF141519)
                                val barSub = if (wallpaper.isDark) Color(0xFF9AA1B2) else Color(0xFF57534E)
                                val barBorder = if (wallpaper.isDark) Color(0xFF2E3340) else Color(0xFF141519).copy(alpha = 0.25f)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                                    modifier = Modifier
                                        .fillMaxWidth(0.95f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(barBg)
                                        .border(1.dp, barBorder, RoundedCornerShape(16.dp))
                                        .padding(horizontal = 9.dp, vertical = 7.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFF1D212B))
                                            .border(1.dp, barBorder, RoundedCornerShape(8.dp))
                                    ) {
                                        if (!track?.artUri.isNullOrBlank()) {
                                            AsyncImage(
                                                model = track?.artUri,
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.GraphicEq,
                                                contentDescription = null,
                                                tint = animatedAccent,
                                                modifier = Modifier.size((15f * energyScale.coerceIn(0.85f, 1.15f)).dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track?.title?.ifBlank { "Midnight Velvet" } ?: "Midnight Velvet",
                                            color = barInk,
                                            fontFamily = tokens.bodyFont,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = track?.artist?.ifBlank { "BOUNZE Studio" } ?: "BOUNZE Studio",
                                            color = barSub,
                                            fontFamily = tokens.monoFont,
                                            fontSize = 9.sp,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.SkipPrevious,
                                        contentDescription = null,
                                        tint = barInk.copy(alpha = 0.85f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(animatedAccent)
                                            .clickable {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                simulateMotion = !simulateMotion
                                            }
                                    ) {
                                        Icon(
                                            imageVector = if (isLiveActive) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            tint = animatedOnAccent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = null,
                                        tint = barInk.copy(alpha = 0.85f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Bottom Gesture Indicator Rail
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(86.dp)
                            .height(3.5.dp)
                            .clip(CircleShape)
                            .background(statusInk.copy(alpha = 0.42f))
                    )
                }
            }
        }

        // 4. Wallpaper Tone Switcher Row
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            StageSectionLabel(
                label = "WALLPAPER TONE",
                readout = wallpaper.label.uppercase(Locale.US),
                ink = chassisMuted,
                monoFont = tokens.monoFont
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                hardwareWallpapers.forEach { wp ->
                    val selected = wp.id == selectedWallpaperId
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) chassisBg else chassisWell)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) animatedAccent else chassisHairline.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(9.dp)
                            )
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                selectedWallpaperId = wp.id
                            }
                            .padding(horizontal = 9.dp, vertical = 5.5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(13.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(wp.topColor, wp.midColor, wp.sheenA)))
                                .border(1.dp, chassisHairline.copy(alpha = 0.6f), CircleShape)
                        )
                        Text(
                            text = wp.label,
                            color = chassisInk,
                            fontFamily = tokens.bodyFont,
                            fontSize = 10.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 5. Accent Finish Selector Row
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            StageSectionLabel(
                label = "ACCENT FINISH",
                readout = accentFinish.label.uppercase(Locale.US),
                ink = chassisMuted,
                monoFont = tokens.monoFont
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                hardwareAccentFinishes.forEach { finish ->
                    val selected = finish.id == selectedAccentId
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) chassisBg else chassisWell)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) finish.accent else chassisHairline.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(9.dp)
                            )
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                selectedAccentId = finish.id
                            }
                            .padding(horizontal = 8.dp, vertical = 5.5.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(13.dp)
                                .clip(CircleShape)
                                .background(finish.accent)
                                .border(1.dp, Color(0x55000000), CircleShape)
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = finish.onAccent,
                                    modifier = Modifier.size(9.dp)
                                )
                            }
                        }
                        Text(
                            text = finish.label,
                            color = chassisInk,
                            fontFamily = tokens.bodyFont,
                            fontSize = 10.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 6. 1-Tap Pin to Home Screen Mechanical Action Bar
        val targetReceiver = remember(selectedStyleId, widgetTitle) {
            resolveReceiverClassForStage(activeStyle.glanceWidgetId, widgetTitle)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(11.dp))
                .background(animatedAccent)
                .border(1.dp, Color(0xFF141519), RoundedCornerShape(11.dp))
                .clickable {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    scope.launch {
                        runCatching {
                            WidgetSyncManager.updateStyleAndRefreshAll(
                                context = context,
                                opacity = WidgetSyncManager.getSavedOpacity(context),
                                cornerRadiusDp = WidgetSyncManager.getSavedCornerDp(context),
                                showTechBadge = WidgetSyncManager.getSavedShowBadge(context)
                            )
                        }
                    }
                    pinFeedback = requestOneTapPinWidget(context, targetReceiver)
                }
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = null,
                    tint = animatedOnAccent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = pinFeedback ?: "PIN ${effectiveTitle.uppercase(Locale.US)} TO HOME",
                    color = animatedOnAccent,
                    fontFamily = tokens.monoFont,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(animatedOnAccent.copy(alpha = 0.14f))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "1-TAP",
                    color = animatedOnAccent,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HardwareGlanceStylePreview(
    context: Context,
    style: HardwareWidgetStyleOption,
    playback: PlaybackUiState,
    isLivePlaying: Boolean,
    artPath: String?,
    activeLyricLine: String,
    accent: Color,
    onAccent: Color,
    wallpaperDark: Boolean,
    motionTick: Int,
    onTogglePreviewPlay: () -> Unit
) {
    val widgetId = style.glanceWidgetId ?: "STUDIO_DECK_PRO"
    val track = playback.currentTrack
    val progressFrac = if (playback.durationMs > 0L) {
        (playback.positionMs.toFloat() / playback.durationMs.toFloat()).coerceIn(0.08f, 1f)
    } else {
        if (isLivePlaying) ((0.36f + (motionTick % 120) * 0.005f) % 0.94f).coerceAtLeast(0.18f) else 0.44f
    }
    val remSec = playback.pomodoroRemainingSec.coerceAtLeast(0)
    val timerText = String.format(Locale.US, "%02d:%02d", remSec / 60, remSec % 60)

    val renderSurface = if (wallpaperDark) Color(0xFF141519) else Color(0xFFF4F1EA)
    val renderBg = if (wallpaperDark) Color(0xFF141519) else Color(0xFFF4F1EA)
    val renderInk = if (wallpaperDark) Color(0xFFF4F1EA) else Color(0xFF141519)
    val renderBorder = if (wallpaperDark) Color(0xFF2D3240) else Color(0xFF141519)
    val cornerDp = WidgetSyncManager.getSavedCornerDp(context)
    val opacity = WidgetSyncManager.getSavedOpacity(context)
    val showBadge = WidgetSyncManager.getSavedShowBadge(context)

    val previewBitmap = remember(
        widgetId,
        track?.id,
        track?.title,
        track?.artist,
        artPath,
        isLivePlaying,
        progressFrac,
        activeLyricLine,
        accent,
        onAccent,
        wallpaperDark,
        motionTick,
        opacity,
        cornerDp,
        showBadge
    ) {
        runCatching {
            val state = BounzeWidgetRenderState(
                title = track?.title?.ifBlank { "Midnight Velvet" } ?: "Midnight Velvet",
                artist = track?.artist?.ifBlank { "BOUNZE Studio" } ?: "BOUNZE Studio",
                artPath = artPath,
                isPlaying = isLivePlaying,
                isFavorite = track?.isFavorite == true,
                progressFrac = progressFrac,
                techBadge = track?.technicalBadge?.ifBlank { "FLAC • 24-BIT • 48 kHz" } ?: "FLAC • 24-BIT • 48 kHz",
                lyricCurrent = activeLyricLine.ifBlank { "Synced lyric lines highlight live on your home screen." },
                lyricNext = WidgetSyncManager.liveLyricNext,
                timerText = timerText,
                timerRunning = playback.pomodoroRunning,
                themeBg = renderBg,
                themeSurface = renderSurface,
                themeInk = renderInk,
                themeAccent = accent,
                themeAccent2 = accent,
                themeOnAccent = onAccent,
                themeBorder = renderBorder,
                themeCardHighlight = if (wallpaperDark) Color(0xFF1E222D) else Color(0xFFEAE5DA),
                opacity = opacity,
                cornerRadiusDp = cornerDp,
                showTechBadge = showBadge,
                revision = motionTick
            )
            BounzeWidgetArtRenderer.renderPickerPreview(context, widgetId, state)
        }.getOrNull()
    }

    val shape = RoundedCornerShape(cornerDp.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(style.aspectRatio.coerceIn(0.8f, 3.0f))
            .clip(shape)
            .clickable(onClick = onTogglePreviewPlay)
    ) {
        if (previewBitmap != null && !previewBitmap.isRecycled) {
            Image(
                bitmap = previewBitmap.asImageBitmap(),
                contentDescription = "${style.label} widget preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun StageSectionLabel(
    label: String,
    readout: String,
    ink: Color,
    monoFont: androidx.compose.ui.text.font.FontFamily
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = ink,
            fontFamily = monoFont,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.8.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = readout,
            color = ink.copy(alpha = 0.85f),
            fontFamily = monoFont,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HardwareLauncherIcon(
    label: String,
    icon: ImageVector,
    chassisDark: Boolean,
    iconTint: Color,
    labelColor: Color
) {
    val bg = if (chassisDark) Color(0xCC181B24) else Color(0xE8F7F4EE)
    val border = if (chassisDark) Color.White.copy(alpha = 0.14f) else Color(0xFF141519).copy(alpha = 0.20f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(bg)
                .border(1.dp, border, RoundedCornerShape(12.dp))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = label,
            color = labelColor.copy(alpha = 0.86f),
            fontSize = 8.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.3.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HardwareDockButton(
    icon: ImageVector,
    chassisDark: Boolean,
    tint: Color
) {
    val bg = if (chassisDark) Color(0xFF212531) else Color(0xFFE7E2D7)
    val border = if (chassisDark) Color.White.copy(alpha = 0.10f) else Color(0xFF141519).copy(alpha = 0.14f)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(35.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(10.dp))
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(17.dp)
        )
    }
}

private fun requestOneTapPinWidget(
    context: Context,
    receiverClass: Class<out GlanceAppWidgetReceiver>
): String {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
        return "ADD FROM WIDGET DRAWER"
    }
    val manager = AppWidgetManager.getInstance(context)
        ?: return "USE LAUNCHER WIDGET PICKER"
    if (!manager.isRequestPinAppWidgetSupported) {
        return "USE LAUNCHER WIDGET PICKER"
    }
    val requested = runCatching {
        manager.requestPinAppWidget(ComponentName(context, receiverClass), null, null)
    }.getOrDefault(false)
    return if (requested) "PIN PROMPT SENT TO LAUNCHER" else "OPEN LAUNCHER WIDGET PICKER"
}

private fun resolveReceiverClassForStage(
    explicitGlanceId: String?,
    widgetTitle: String
): Class<out GlanceAppWidgetReceiver> {
    if (explicitGlanceId != null) {
        return when (explicitGlanceId) {
            "STUDIO_DECK_PRO" -> StudioDeckProWidgetReceiver::class.java
            "VINYL_RECORD" -> VinylRecordWidgetReceiver::class.java
            "CASSETTE_TAPE" -> CassetteTapeWidgetReceiver::class.java
            "LIVE_LYRICS" -> LyricsWidgetReceiver::class.java
            "SPECTRUM_BARS" -> SpectrumBarsWidgetReceiver::class.java
            "FROSTED_PILL" -> FrostedPillWidgetReceiver::class.java
            else -> NowPlayingWidgetReceiver::class.java
        }
    }
    val normalized = widgetTitle.lowercase(Locale.US)
    return when {
        "studio deck" in normalized -> StudioDeckProWidgetReceiver::class.java
        "ipod classic wide" in normalized -> IpodMediumWidgetReceiver::class.java
        "ipod" in normalized -> IpodClassicWidgetReceiver::class.java
        "square vinyl" in normalized -> CompactVinylWidgetReceiver::class.java
        "vinyl" in normalized && "coverflow" !in normalized -> VinylRecordWidgetReceiver::class.java
        "cassette" in normalized -> CassetteTapeWidgetReceiver::class.java
        "jewel" in normalized || "discman" in normalized -> CdJewelCaseWidgetReceiver::class.java
        "walkman" in normalized -> WalkmanDeckWidgetReceiver::class.java
        "minidisc" in normalized -> MiniDiscDeckWidgetReceiver::class.java
        "handheld" in normalized || "8-bit" in normalized -> HandheldDmgWidgetReceiver::class.java
        "reel" in normalized -> ReelToReelWidgetReceiver::class.java
        "boombox" in normalized -> Boombox80sWidgetReceiver::class.java
        "fm radio" in normalized -> RetroFmRadioWidgetReceiver::class.java
        "vu console" in normalized -> VuConsoleWidgetReceiver::class.java
        "mpc" in normalized -> MpcDrumPadWidgetReceiver::class.java
        "dual dj" in normalized -> DualDjDeckWidgetReceiver::class.java
        "crt" in normalized -> CrtMonitorWidgetReceiver::class.java
        "jukebox" in normalized -> NeonJukeboxWidgetReceiver::class.java
        "swiss" in normalized -> SwissPosterWidgetReceiver::class.java
        "bauhaus" in normalized -> BauhausGridWidgetReceiver::class.java
        "riso" in normalized -> RisoPrintWidgetReceiver::class.java
        "coverflow" in normalized -> Coverflow3dWidgetReceiver::class.java
        "polaroid" in normalized -> PolaroidCardWidgetReceiver::class.java
        "photocard" in normalized || "holo" in normalized -> PhotocardHoloWidgetReceiver::class.java
        "bounzy" in normalized -> BounzyMascotWidgetReceiver::class.java
        "obsidian" in normalized || "pill" in normalized && "cream" !in normalized -> FrostedPillWidgetReceiver::class.java
        "spectrum" in normalized -> SpectrumBarsWidgetReceiver::class.java
        "y2k" in normalized -> Y2kWindowWidgetReceiver::class.java
        "sector" in normalized || "telemetry" in normalized -> TechTelemetryWidgetReceiver::class.java
        "bento" in normalized -> CandyBentoWidgetReceiver::class.java
        "karaoke" in normalized -> KaraokeStageWidgetReceiver::class.java
        "zine" in normalized -> LyricPosterWidgetReceiver::class.java
        "lyric" in normalized -> LyricsWidgetReceiver::class.java
        "timer" in normalized || "focus" in normalized -> CompanionTimerWidgetReceiver::class.java
        "bookshelf" in normalized || "shelf" in normalized -> MiniBookshelfWidgetReceiver::class.java
        else -> NowPlayingWidgetReceiver::class.java
    }
}
