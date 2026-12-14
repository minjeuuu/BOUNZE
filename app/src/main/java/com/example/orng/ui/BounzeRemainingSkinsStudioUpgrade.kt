package com.example.orng.ui

import coil.compose.AsyncImage
import com.example.orng.data.TrackEntity
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private fun remReadableOn(bg: Color): Color {
    val l = bg.luminance()
    val cDark = (max(l, 0.01f) + 0.05f) / (min(l, 0.01f) + 0.05f)
    val cLight = (max(l, 0.96f) + 0.05f) / (min(l, 0.96f) + 0.05f)
    return if (cLight >= cDark) Color(0xFFFAF9F6) else Color(0xFF111114)
}

private fun remFormatTime(ms: Long): String {
    val sec = ms.coerceAtLeast(0L) / 1000L
    val m = sec / 60L
    val s = sec % 60L
    return if (s < 10L) "$m:0$s" else "$m:$s"
}

private fun remResolveCodec(rawFmt: Any?, rawPath: Any?): String {
    val combined = "${rawFmt?.toString().orEmpty()} ${rawPath?.toString().orEmpty()}".uppercase(Locale.US)
    return when {
        combined.contains("FLAC") -> "FLAC"
        combined.contains("ALAC") -> "ALAC"
        combined.contains("WAV") -> "WAV"
        combined.contains("DSD") -> "DSD"
        combined.contains("OPUS") -> "OPUS"
        combined.contains("AAC") || combined.contains("M4A") -> "AAC"
        combined.contains("MP3") -> "MP3"
        else -> "AUDIO"
    }
}

private fun remTelemetryParts(track: TrackEntity?): List<String> {
    val codec = remResolveCodec(track?.codec, track?.uriString)
    val rawRate = (track?.sampleRateHz as? Number)?.toInt() ?: 48000
    val rateKhz = if (rawRate > 1000) rawRate / 1000f else rawRate.toFloat()
    val depth = (track?.bitDepth as? Number)?.toInt() ?: 24
    val rawBr = (track?.bitrateKbps as? Number)?.toInt() ?: 0
    val br = if (rawBr > 10_000) rawBr / 1000 else rawBr
    return buildList {
        add(codec)
        if (depth > 0) add("$depth-bit")
        if (rateKhz > 0f) add(String.format(Locale.US, "%.1f kHz", rateKhz))
        if (br > 0) add("$br kbps")
    }
}

@Composable
private fun RemCoverArt(
    model: Any?,
    fallbackColor: Color,
    modifier: Modifier = Modifier
) {
    if (model != null && model.toString().isNotBlank()) {
        AsyncImage(
            model = model,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier.background(fallbackColor))
    }
}

@Composable
private fun RemDot(color: Color) {
    Canvas(modifier = Modifier.size(3.dp)) {
        drawCircle(color = color, radius = size.minDimension / 2f)
    }
}

@Composable
private fun RemTelemetryStrip(
    parts: List<String>,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0x52090A0E))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        parts.take(4).forEachIndexed { idx, label ->
            if (idx > 0) {
                Spacer(modifier = Modifier.width(6.dp))
                RemDot(textColor.copy(alpha = 0.45f))
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                color = textColor.copy(alpha = 0.88f),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

private enum class StudioProViewMode(val label: String) {
    SCOPE("SCOPE"),
    RTA("24-RTA"),
    DISC("LP DISC")
}

@Composable
fun BounzeStudioProDeckStage(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long = 0L,
    durationMs: Long = 1L,
    playbackSpeed: Float = 1f,
    envelope: Any? = null,
    activeLyric: String = "",
    reducedMotion: Boolean = false,
    onTogglePlay: () -> Unit = {},
    edgeToEdge: Boolean = true,
    modifier: Modifier = Modifier
) {
    val titleText = track?.title?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = track?.artist?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, "$titleText|$artistText")
    val telemetry = remember(track) { remTelemetryParts(track) }
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    var mode by remember { mutableStateOf(StudioProViewMode.SCOPE) }
    var phase by remember { mutableStateOf(0f) }

    LaunchedEffect(isPlaying, reducedMotion) {
        if (!isPlaying || reducedMotion) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    phase = (phase + ((ns - lastNs) / 1_000_000_000f)) % 3600f
                }
                lastNs = ns
            }
        }
    }

    if (mode == StudioProViewMode.DISC) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(352.dp)
        ) {
            BounzeOversizedVinylDeckStage(
                track = track,
                isPlaying = isPlaying,
                progressFraction = progress,
                playbackSpeed = playbackSpeed,
                reducedMotion = reducedMotion,
                edgeToEdge = edgeToEdge,
                onTapOpenLyrics = onTogglePlay,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(14.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x880B0C10))
                    .border(1.dp, atmosphere.accent.copy(alpha = 0.65f), RoundedCornerShape(50))
                    .clickable { mode = StudioProViewMode.SCOPE }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text("CONSOLE", color = atmosphere.accent, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
            }
        }
        return
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .then(if (edgeToEdge) Modifier else Modifier.clip(RoundedCornerShape(24.dp)))
            .background(
                Brush.verticalGradient(
                    0.0f to atmosphere.midWash,
                    0.52f to atmosphere.deepWash,
                    1.0f to Color(0xFF0A0B0F)
                )
            )
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onTogglePlay)
            ) {
                RemCoverArt(
                    model = coverModel,
                    fallbackColor = atmosphere.midWash,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.5.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isPlaying) "MASTERING BUS LIVE" else "STUDIO STANDBY",
                        color = atmosphere.accent,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black
                    )
                    Text(titleText, color = Color(0xFFFAF9F6), fontSize = 15.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(artistText, color = Color(0xFFFAF9F6).copy(alpha = 0.72f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StudioProViewMode.values().forEach { item ->
                    val active = item == mode
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (active) atmosphere.accent else Color(0x660B0C10))
                            .border(1.dp, if (active) Color.Transparent else Color.White.copy(alpha = 0.18f), RoundedCornerShape(50))
                            .clickable { mode = item }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = item.label,
                            color = if (active) Color(0xFF111114) else Color(0xFFFAF9F6),
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(198.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF07090D))
                .border(1.5.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
                .clickable(onClick = onTogglePlay)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cy = h / 2f

                for (gx in 1..7) {
                    val x = w * (gx / 8f)
                    drawLine(Color.White.copy(alpha = 0.06f), Offset(x, 0f), Offset(x, h), 1f)
                }
                for (gy in 1..3) {
                    val y = h * (gy / 4f)
                    drawLine(Color.White.copy(alpha = 0.06f), Offset(0f, y), Offset(w, y), 1f)
                }

                if (mode == StudioProViewMode.SCOPE) {
                    val leftWave = Path()
                    val rightWave = Path()
                    val pts = 84
                    val amp = if (isPlaying && !reducedMotion) h * 0.34f else h * 0.04f
                    for (i in 0..pts) {
                        val f = i.toFloat() / pts
                        val x = w * f
                        val env = sin(f * PI).toFloat()
                        val yL = cy + amp * env * (0.64f * sin(f * 16f + phase * 7.8f) + 0.36f * cos(f * 29f - phase * 11.2f))
                        val yR = cy + amp * 0.85f * env * (0.58f * cos(f * 14f - phase * 6.9f) + 0.42f * sin(f * 25f + phase * 10.4f))
                        if (i == 0) {
                            leftWave.moveTo(x, yL)
                            rightWave.moveTo(x, yR)
                        } else {
                            leftWave.lineTo(x, yL)
                            rightWave.lineTo(x, yR)
                        }
                    }
                    drawPath(rightWave, Color(0xFF7CD4FF).copy(alpha = 0.24f), style = Stroke(7f, cap = StrokeCap.Round))
                    drawPath(rightWave, Color(0xFF7CD4FF).copy(alpha = 0.80f), style = Stroke(2.2f, cap = StrokeCap.Round))
                    drawPath(leftWave, atmosphere.accent.copy(alpha = 0.28f), style = Stroke(9f, cap = StrokeCap.Round))
                    drawPath(leftWave, atmosphere.accent, style = Stroke(2.8f, cap = StrokeCap.Round))
                } else {
                    val bands = 24
                    val pad = 16f
                    val gap = 4f
                    val usableW = w - pad * 2f
                    val bw = (usableW - gap * (bands - 1)) / bands
                    val baseY = h - 18f
                    val maxH = h - 40f
                    for (i in 0 until bands) {
                        val arch = 1f - abs(i - 10.5f) / 16f
                        val energy = if (isPlaying && !reducedMotion) {
                            (0.14f + 0.82f * arch * abs(sin(phase * 5.6f + i * 0.52f))).coerceIn(0.08f, 0.98f)
                        } else {
                            0.08f
                        }
                        val bh = maxH * energy
                        val x = pad + i * (bw + gap)
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                listOf(atmosphere.accent, atmosphere.softGlow.copy(alpha = 0.85f)),
                                startY = baseY - bh,
                                endY = baseY
                            ),
                            topLeft = Offset(x, baseY - bh),
                            size = Size(bw, bh),
                            cornerRadius = CornerRadius(3f, 3f)
                        )
                        drawRect(
                            color = Color.White.copy(alpha = 0.88f),
                            topLeft = Offset(x, (baseY - bh - 6f).coerceAtLeast(10f)),
                            size = Size(bw, 2.5f)
                        )
                    }
                }
            }

            if (activeLyric.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC07090D))))
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = activeLyric,
                        color = Color(0xFFFAF9F6).copy(alpha = 0.90f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            RemTelemetryStrip(telemetry, Color(0xFFFAF9F6))
        }
    }
}

@Composable
fun BounzeLiquidGlassLpStage(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long = 0L,
    durationMs: Long = 1L,
    envelope: Any? = null,
    activeLyric: String = "",
    reducedMotion: Boolean = false,
    onTogglePlay: () -> Unit = {},
    edgeToEdge: Boolean = true,
    modifier: Modifier = Modifier
) {
    val titleText = track?.title?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = track?.artist?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, "$titleText|$artistText")
    val fgPrimary = remember(atmosphere.deepWash) { remReadableOn(atmosphere.deepWash) }
    val telemetry = remember(track) { remTelemetryParts(track) }

    var shimmerPhase by remember { mutableStateOf(0f) }
    var showLyricGlass by remember { mutableStateOf(true) }

    LaunchedEffect(isPlaying, reducedMotion) {
        if (!isPlaying || reducedMotion) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    shimmerPhase = (shimmerPhase + ((ns - lastNs) / 1_000_000_000f) * 0.22f) % 2f
                }
                lastNs = ns
            }
        }
    }

    val breathScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.045f else 1.0f,
        animationSpec = tween(durationMillis = 850),
        label = "liquid_glass_lp_breath"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(366.dp)
            .then(if (edgeToEdge) Modifier else Modifier.clip(RoundedCornerShape(24.dp)))
            .background(atmosphere.deepWash)
            .clickable(onClick = onTogglePlay)
    ) {
        RemCoverArt(
            model = coverModel,
            fallbackColor = atmosphere.midWash,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = breathScale
                    scaleY = breathScale
                }
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val sweep = size.width * (shimmerPhase - 0.5f)
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.14f), Color.Transparent),
                    start = Offset(sweep - 110f, 0f),
                    end = Offset(sweep + 110f, size.height)
                )
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.00f to Color(0x52000000),
                        0.20f to Color.Transparent,
                        0.56f to Color.Transparent,
                        0.80f to atmosphere.deepWash.copy(alpha = 0.78f),
                        1.00f to atmosphere.deepWash
                    )
                )
        )

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(14.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0x55FFFFFF))
                .border(1.dp, Color.White.copy(alpha = 0.42f), RoundedCornerShape(50))
                .clickable { showLyricGlass = !showLyricGlass }
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = if (showLyricGlass) "GLASS ON" else "PURE LP",
                color = Color(0xFF111114),
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            if (showLyricGlass && activeLyric.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0x3DFFFFFF))
                        .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = activeLyric,
                        color = fgPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            RemTelemetryStrip(telemetry, fgPrimary)
        }
    }
}

@Composable
fun BounzeEditorialHiFiArcStage(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    envelope: Any? = null,
    activeLyric: String = "",
    onTogglePlay: () -> Unit = {},
    onSeekMs: (Long) -> Unit = {},
    edgeToEdge: Boolean = true,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(366.dp)
    ) {
        BounzeCurvedArcCoverStage(
            track = track,
            isPlaying = isPlaying,
            positionMs = positionMs,
            durationMs = durationMs,
            activeLyricLine = activeLyric,
            onTapOpenLyrics = onTogglePlay,
            edgeToEdge = edgeToEdge,
            onSeekFraction = { frac ->
                if (durationMs > 0L) onSeekMs((frac * durationMs).toLong())
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun BounzeSoftAtmosphereStage(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long = 0L,
    durationMs: Long = 1L,
    playbackSpeed: Float = 1f,
    envelope: Any? = null,
    activeLyric: String = "",
    reducedMotion: Boolean = false,
    onTogglePlay: () -> Unit = {},
    edgeToEdge: Boolean = true,
    modifier: Modifier = Modifier
) {
    val titleText = track?.title?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = track?.artist?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, "$titleText|$artistText")
    val telemetry = remember(track) { remTelemetryParts(track) }
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    var pictureDiscView by remember { mutableStateOf(false) }
    var orbPhase by remember { mutableStateOf(0f) }

    LaunchedEffect(isPlaying, reducedMotion) {
        if (!isPlaying || reducedMotion) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    orbPhase = (orbPhase + ((ns - lastNs) / 1_000_000_000f)) % 3600f
                }
                lastNs = ns
            }
        }
    }

    if (pictureDiscView) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(356.dp)
        ) {
            BounzeOversizedVinylDeckStage(
                track = track,
                isPlaying = isPlaying,
                progressFraction = progress,
                playbackSpeed = playbackSpeed,
                reducedMotion = reducedMotion,
                edgeToEdge = edgeToEdge,
                onTapOpenLyrics = onTogglePlay,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(14.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x780B0C10))
                    .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(50))
                    .clickable { pictureDiscView = false }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text("AURA LP", color = atmosphere.accent, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
            }
        }
        return
    }

    val coverScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.03f else 0.96f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 170f),
        label = "soft_aura_cover_scale"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(356.dp)
            .then(if (edgeToEdge) Modifier else Modifier.clip(RoundedCornerShape(24.dp)))
            .background(
                Brush.verticalGradient(
                    0.0f to atmosphere.midWash,
                    0.56f to atmosphere.deepWash,
                    1.0f to Color(0xFF0A0B0F)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val c1 = Offset(w * (0.26f + 0.14f * cos(orbPhase * 0.7f)), h * (0.30f + 0.10f * sin(orbPhase * 0.6f)))
            val c2 = Offset(w * (0.74f + 0.12f * sin(orbPhase * 0.55f)), h * (0.62f + 0.12f * cos(orbPhase * 0.65f)))
            val c3 = Offset(w * 0.50f, h * (0.46f + 0.08f * sin(orbPhase * 0.9f)))

            drawCircle(Brush.radialGradient(listOf(atmosphere.softGlow.copy(alpha = 0.58f), Color.Transparent), c1, w * 0.65f), w * 0.65f, c1)
            drawCircle(Brush.radialGradient(listOf(atmosphere.accent.copy(alpha = 0.24f), Color.Transparent), c2, w * 0.55f), w * 0.55f, c2)
            drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent), c3, w * 0.45f), w * 0.45f, c3)
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(14.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0x660B0C10))
                .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(50))
                .clickable { pictureDiscView = true }
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text("PICTURE DISC", color = atmosphere.accent, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(234.dp)
                    .graphicsLayer {
                        scaleX = coverScale
                        scaleY = coverScale
                    }
                    .clip(RoundedCornerShape(26.dp))
                    .border(1.5.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(26.dp))
                    .clickable(onClick = onTogglePlay)
            ) {
                RemCoverArt(
                    model = coverModel,
                    fallbackColor = atmosphere.midWash,
                    modifier = Modifier.fillMaxSize()
                )
            }
            RemTelemetryStrip(telemetry, Color(0xFFFAF9F6))
        }
    }
}

private enum class Y2kWindowPalette(val label: String, val chromeTop: Color, val chromeBot: Color, val bodyBg: Color, val ink: Color) {
    AERO("AERO", Color(0xFF5FA8FF), Color(0xFF2858B8), Color(0xE8F3F7FF), Color(0xFF121622)),
    CHROME("CHROME", Color(0xFFD8DEE9), Color(0xFF9EA6B6), Color(0xEE181B24), Color(0xFFFAF9F6)),
    ACID("ACID", Color(0xFFC8FF2E), Color(0xFF93D800), Color(0xF0121419), Color(0xFFFAF9F6)),
    NOIR("NOIR", Color(0xFF2A2E3B), Color(0xFF151822), Color(0xF011131A), Color(0xFFFAF9F6))
}

@Composable
fun BounzeY2kWindowStudioStage(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    pomodoroText: String = "",
    activeLyric: String = "",
    envelope: Any? = null,
    onTogglePlay: () -> Unit = {},
    onNext: () -> Unit = {},
    onPrev: () -> Unit = {},
    onSeekMs: (Long) -> Unit = {},
    edgeToEdge: Boolean = true,
    modifier: Modifier = Modifier
) {
    val titleText = track?.title?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = track?.artist?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, "$titleText|$artistText")
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    var palette by remember { mutableStateOf(Y2kWindowPalette.AERO) }
    var phase by remember { mutableStateOf(0f) }

    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    phase = (phase + ((ns - lastNs) / 1_000_000_000f)) % 3600f
                }
                lastNs = ns
            }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .then(if (edgeToEdge) Modifier else Modifier.clip(RoundedCornerShape(24.dp)))
            .background(
                Brush.verticalGradient(
                    0.0f to atmosphere.midWash,
                    0.56f to atmosphere.deepWash,
                    1.0f to Color(0xFF0A0B0F)
                )
            )
            .padding(horizontal = 14.dp, vertical = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.bodyBg)
                .border(2.2.dp, Color(0xFF111114), RoundedCornerShape(16.dp))
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(palette.chromeTop, palette.chromeBot)))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(0xFFFF5F56)).border(1.dp, Color(0xFF111114), CircleShape))
                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(0xFFFFBD2E)).border(1.dp, Color(0xFF111114), CircleShape))
                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF27C93F)).border(1.dp, Color(0xFF111114), CircleShape))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "BOUNZE.EXE",
                        color = if (palette == Y2kWindowPalette.ACID || palette == Y2kWindowPalette.CHROME) Color(0xFF111114) else Color(0xFFFAF9F6),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (pomodoroText.isNotBlank() && pomodoroText != "00:00") {
                        Text(
                            text = pomodoroText,
                            color = if (palette == Y2kWindowPalette.ACID || palette == Y2kWindowPalette.CHROME) Color(0xFF111114) else Color(0xFFFAF9F6),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF111114))
                            .clickable {
                                val all = Y2kWindowPalette.values()
                                palette = all[(palette.ordinal + 1) % all.size]
                            }
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(palette.label, color = atmosphere.accent, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RemCoverArt(
                        model = coverModel,
                        fallbackColor = atmosphere.midWash,
                        modifier = Modifier
                            .size(98.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(2.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                            .clickable(onClick = onTogglePlay)
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(titleText, color = palette.ink, fontSize = 16.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(artistText, color = palette.ink.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(30.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF0C0E14))
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            val bars = 14
                            val gap = 3f
                            val bw = (size.width - gap * (bars - 1)) / bars
                            for (i in 0 until bars) {
                                val f = if (isPlaying) (0.18f + 0.80f * abs(sin(phase * 6.0f + i * 0.65f))).coerceIn(0.12f, 1f) else 0.14f
                                val bh = size.height * f
                                drawRoundRect(atmosphere.accent, Offset(i * (bw + gap), size.height - bh), Size(bw, bh), CornerRadius(2f, 2f))
                            }
                        }
                    }
                }

                if (activeLyric.isNotBlank()) {
                    Text(
                        text = activeLyric,
                        color = palette.ink.copy(alpha = 0.84f),
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(50))
                            .background(palette.ink.copy(alpha = 0.15f))
                            .border(1.5.dp, Color(0xFF111114), RoundedCornerShape(50))
                            .pointerInput(durationMs) {
                                detectHorizontalDragGestures { change, _ ->
                                    if (durationMs > 0L) {
                                        val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        onSeekMs((frac * durationMs).toLong())
                                    }
                                }
                            }
                    ) {
                        Box(modifier = Modifier.fillMaxWidth(progress).fillMaxHeight().background(atmosphere.accent))
                    }
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(remFormatTime(positionMs), color = palette.ink.copy(alpha = 0.72f), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        Text(remFormatTime(durationMs), color = palette.ink.copy(alpha = 0.72f), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("PREV" to onPrev, (if (isPlaying) "PAUSE" else "PLAY") to onTogglePlay, "NEXT" to onNext).forEachIndexed { idx, (label, act) ->
                        val primary = idx == 1
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(if (primary) 1.3f else 1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (primary) atmosphere.accent else Color(0xFF1B1D26))
                                .border(2.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                                .clickable(onClick = act)
                        ) {
                            Text(
                                text = label,
                                color = if (primary) Color(0xFF111114) else Color(0xFFFAF9F6),
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class CreamPaletteStyle(val label: String, val bg: Color, val cardBg: Color, val ink: Color) {
    CREAM("CREAM", Color(0xFFF6EFE2), Color(0xFFFFFBF2), Color(0xFF141418)),
    TINT("TINT", Color(0xFF171C24), Color(0xFF212834), Color(0xFFFAF9F6)),
    NOIR("NOIR", Color(0xFF111116), Color(0xFF1C1C24), Color(0xFFFAF9F6))
}

@Composable
fun BounzeNeobrutalCreamStudioStage(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    envelope: Any? = null,
    onTogglePlay: () -> Unit = {},
    onNext: () -> Unit = {},
    onPrev: () -> Unit = {},
    onSeekMs: (Long) -> Unit = {},
    edgeToEdge: Boolean = true,
    modifier: Modifier = Modifier
) {
    val titleText = track?.title?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = track?.artist?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, "$titleText|$artistText")
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    var style by remember { mutableStateOf(CreamPaletteStyle.CREAM) }
    var discAngle by remember { mutableStateOf(0f) }

    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    discAngle = (discAngle + ((ns - lastNs) / 1_000_000_000f) * 44f) % 360f
                }
                lastNs = ns
            }
        }
    }

    val surfaceBg = if (style == CreamPaletteStyle.TINT) atmosphere.deepWash else style.bg

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .then(if (edgeToEdge) Modifier else Modifier.clip(RoundedCornerShape(24.dp)))
            .background(surfaceBg)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "BOUNZE EDITION",
                color = style.ink.copy(alpha = 0.65f),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(atmosphere.accent)
                    .border(2.dp, Color(0xFF111114), RoundedCornerShape(50))
                    .clickable {
                        val all = CreamPaletteStyle.values()
                        style = all[(style.ordinal + 1) % all.size]
                    }
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(style.label, color = Color(0xFF111114), fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
            }
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(194.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .offset(x = 64.dp)
                    .size(168.dp)
                    .graphicsLayer { rotationZ = discAngle }
            ) {
                val r = size.minDimension / 2f
                val c = Offset(size.width / 2f, size.height / 2f)
                drawCircle(Color(0xFF111115), r, c)
                for (g in 1..14) {
                    drawCircle(Color.White.copy(alpha = 0.12f), r * (0.38f + g * 0.042f), c, style = Stroke(1.1f))
                }
                drawCircle(atmosphere.accent, r * 0.30f, c)
                drawCircle(Color(0xFF111114), r * 0.09f, c)
            }

            Box(
                modifier = Modifier
                    .offset(x = (-22).dp)
                    .size(width = 204.dp, height = 180.dp)
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 5.dp, y = 5.dp)
                        .clip(RoundedCornerShape(90.dp))
                        .background(Color(0xFF111114))
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(90.dp))
                        .border(2.5.dp, Color(0xFF111114), RoundedCornerShape(90.dp))
                        .clickable(onClick = onTogglePlay)
                ) {
                    RemCoverArt(model = coverModel, fallbackColor = atmosphere.midWash, modifier = Modifier.fillMaxSize())
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .clip(RoundedCornerShape(50))
                .background(style.cardBg)
                .border(2.dp, Color(0xFF111114), RoundedCornerShape(50))
                .pointerInput(durationMs) {
                    detectHorizontalDragGestures { change, _ ->
                        if (durationMs > 0L) {
                            val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            onSeekMs((frac * durationMs).toLong())
                        }
                    }
                }
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val bars = 32
                val gap = 3f
                val bw = (size.width - gap * (bars - 1)) / bars
                val playedCount = (progress * bars).toInt()
                for (i in 0 until bars) {
                    val hFrac = (0.30f + 0.68f * abs(sin(i * 0.72f + 0.6f))).coerceIn(0.24f, 1f)
                    val bh = size.height * hFrac
                    val col = if (i <= playedCount) atmosphere.accent else style.ink.copy(alpha = 0.24f)
                    drawRoundRect(col, Offset(i * (bw + gap), (size.height - bh) / 2f), Size(bw, bh), CornerRadius(3f, 3f))
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("PREV" to onPrev, (if (isPlaying) "PAUSE" else "PLAY") to onTogglePlay, "NEXT" to onNext).forEachIndexed { idx, (label, act) ->
                val primary = idx == 1
                Box(modifier = Modifier.weight(if (primary) 1.35f else 1f).height(42.dp)) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 3.dp, y = 3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF111114))
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .matchParentSize()
                            .clip(RoundedCornerShape(50))
                            .background(if (primary) atmosphere.accent else style.cardBg)
                            .border(2.dp, Color(0xFF111114), RoundedCornerShape(50))
                            .clickable(onClick = act)
                    ) {
                        Text(
                            text = label,
                            color = if (primary) Color(0xFF111114) else style.ink,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    }
}
