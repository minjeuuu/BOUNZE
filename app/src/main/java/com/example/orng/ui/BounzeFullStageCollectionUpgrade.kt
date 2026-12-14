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
import androidx.compose.foundation.gestures.detectDragGestures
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
import kotlin.math.sin

@Composable
private fun FullStageArt(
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

private fun fullStageCodecLine(track: TrackEntity?): String {
    val combined = "${track?.codec?.toString().orEmpty()} ${track?.uriString?.toString().orEmpty()}".uppercase(Locale.US)
    val codec = when {
        combined.contains("FLAC") -> "FLAC"
        combined.contains("ALAC") -> "ALAC"
        combined.contains("WAV") -> "WAV"
        combined.contains("DSD") -> "DSD"
        combined.contains("OPUS") -> "OPUS"
        combined.contains("AAC") || combined.contains("M4A") -> "AAC"
        combined.contains("MP3") -> "MP3"
        else -> "AUDIO"
    }
    val rawRate = (track?.sampleRateHz as? Number)?.toInt() ?: 48000
    val rateKhz = if (rawRate > 1000) rawRate / 1000f else rawRate.toFloat()
    val depth = (track?.bitDepth as? Number)?.toInt() ?: 24
    val rawBr = (track?.bitrateKbps as? Number)?.toInt() ?: 0
    val br = if (rawBr > 10_000) rawBr / 1000 else rawBr
    return buildList {
        add(codec)
        if (depth > 0) add("${depth}B")
        if (rateKhz > 0f) add(String.format(Locale.US, "%.1fkHz", rateKhz))
        if (br > 0) add("${br}k")
    }.joinToString("  |  ")
}

private enum class RadioCabinetStyle(val label: String, val topCol: Color, val botCol: Color, val dialGlow: Color) {
    WALNUT("WALNUT", Color(0xFF472A18), Color(0xFF1F120A), Color(0xFFFFD875)),
    SILVER("SILVER", Color(0xFF4A505E), Color(0xFF1C1F27), Color(0xFF7CD4FF)),
    STEALTH("NOIR", Color(0xFF20222B), Color(0xFF0E1015), Color(0xFFC8FF2E)),
    ACID("ACID", Color(0xFF253512), Color(0xFF0E1508), Color(0xFFC8FF2E))
}

@Composable
fun BounzeRetroRadioStudioStage(
    track: TrackEntity?,
    telemetry: Any? = null,
    isPlaying: Boolean,
    bpm: Int = 120,
    modifier: Modifier = Modifier
) {
    val titleText = track?.title?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = track?.artist?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, "$titleText|$artistText")

    var cabinet by remember { mutableStateOf(RadioCabinetStyle.WALNUT) }
    var dialFrac by remember { mutableStateOf(0.58f) }
    var phase by remember { mutableStateOf(0f) }

    LaunchedEffect(isPlaying, bpm) {
        if (!isPlaying) return@LaunchedEffect
        val spd = bpm.coerceIn(60, 200) / 120f
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    phase = (phase + ((ns - lastNs) / 1_000_000_000f) * spd) % 3600f
                }
                lastNs = ns
            }
        }
    }

    val freqMhz = 88.0f + dialFrac * 20.0f
    val tubePulse = if (isPlaying) 0.55f + 0.40f * abs(sin(phase * 3.8f)) else 0.25f

    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(cabinet.topCol, cabinet.botCol, atmosphere.deepWash)))
            .padding(14.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                FullStageArt(
                    model = coverModel,
                    fallbackColor = atmosphere.midWash,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.5.dp, cabinet.dialGlow.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                )
                Column {
                    Text(
                        text = String.format(Locale.US, "FM %.1f MHz  STEREO", freqMhz),
                        color = cabinet.dialGlow,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black
                    )
                    Text(titleText, color = Color(0xFFFAF9F6), fontSize = 14.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x880B0C10))
                    .border(1.dp, cabinet.dialGlow.copy(alpha = 0.55f), RoundedCornerShape(50))
                    .clickable {
                        val all = RadioCabinetStyle.values()
                        cabinet = all[(cabinet.ordinal + 1) % all.size]
                    }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(cabinet.label, color = cabinet.dialGlow, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0A0D0E))
                .border(2.dp, cabinet.dialGlow.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        dialFrac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0.04f, 0.96f)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(
                    Brush.horizontalGradient(
                        listOf(
                            cabinet.dialGlow.copy(alpha = 0.14f),
                            cabinet.dialGlow.copy(alpha = 0.04f),
                            cabinet.dialGlow.copy(alpha = 0.14f)
                        )
                    )
                )
                for (i in 0..40) {
                    val x = w * (0.04f + 0.92f * (i / 40f))
                    val major = i % 5 == 0
                    val topY = if (major) h * 0.22f else h * 0.36f
                    drawLine(
                        color = cabinet.dialGlow.copy(alpha = if (major) 0.92f else 0.40f),
                        start = Offset(x, topY),
                        end = Offset(x, h * 0.70f),
                        strokeWidth = if (major) 2.5f else 1.2f
                    )
                }
                val needleX = w * (0.04f + 0.92f * dialFrac)
                drawLine(Color(0xFFFF4D3D).copy(alpha = 0.35f), Offset(needleX, 6f), Offset(needleX, h - 6f), 10f, StrokeCap.Round)
                drawLine(Color(0xFFFF4D3D), Offset(needleX, 6f), Offset(needleX, h - 6f), 3.2f, StrokeCap.Round)
            }
            Text(
                text = "DRAG TUNER DIAL",
                color = cabinet.dialGlow.copy(alpha = 0.55f),
                fontSize = 8.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 5.dp)
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(top = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1.25f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF101218))
                    .border(1.5.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val cols = 14
                    val rows = 6
                    val dx = w / (cols + 1)
                    val dy = h / (rows + 1)
                    for (c in 1..cols) {
                        for (r in 1..rows) {
                            drawCircle(Color(0xFF282B36), minOf(dx, dy) * 0.24f, Offset(c * dx, r * dy))
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0B0C11))
                    .border(1.5.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                    .padding(8.dp)
            ) {
                repeat(3) { idx ->
                    val glow = (tubePulse * (0.82f + 0.18f * abs(sin(phase * 3f + idx)))).coerceIn(0.2f, 1f)
                    Canvas(modifier = Modifier.width(24.dp).fillMaxHeight()) {
                        val cx = size.width / 2f
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.16f),
                            topLeft = Offset(2f, 4f),
                            size = Size(size.width - 4f, size.height - 16f),
                            cornerRadius = CornerRadius(12f, 12f),
                            style = Stroke(1.8f)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color(0xFFFFB24D).copy(alpha = glow), Color(0xFFFF5A1F).copy(alpha = glow * 0.45f), Color.Transparent),
                                center = Offset(cx, size.height * 0.46f),
                                radius = size.width * 0.85f
                            ),
                            radius = size.width * 0.85f,
                            center = Offset(cx, size.height * 0.46f)
                        )
                        drawLine(Color(0xFFFFE5A8).copy(alpha = glow), Offset(cx, size.height * 0.24f), Offset(cx, size.height * 0.66f), 2.4f, StrokeCap.Round)
                    }
                }
            }
        }
    }
}

private enum class DrumKitTheme(val label: String, val accent: Color, val padActive: Color) {
    TR808("808", Color(0xFFFF6B35), Color(0xFFFFD84D)),
    TR909("909", Color(0xFF7CD4FF), Color(0xFFFF7AA8)),
    MPC("MPC", Color(0xFFFAF9F6), Color(0xFFFF5A36)),
    ACID("ACID", Color(0xFFC8FF2E), Color(0xFF7AF298))
}

@Composable
fun BounzeDrumMachineStudioStage(
    track: TrackEntity?,
    telemetry: Any? = null,
    isPlaying: Boolean,
    bpm: Int = 120,
    modifier: Modifier = Modifier
) {
    val titleText = track?.title?.toString().orEmpty().ifBlank { "Now Playing" }
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, titleText)

    var kit by remember { mutableStateOf(DrumKitTheme.TR808) }
    var activeStep by remember { mutableStateOf(0) }
    var grid by remember {
        mutableStateOf(
            listOf(
                listOf(true, false, false, false, true, false, false, false, true, false, false, false, true, false, false, false),
                listOf(false, false, false, false, true, false, false, false, false, false, false, false, true, false, false, true),
                listOf(true, false, true, false, true, false, true, false, true, false, true, false, true, false, true, true),
                listOf(false, false, false, true, false, false, false, false, false, false, true, false, false, false, false, false)
            )
        )
    }

    LaunchedEffect(isPlaying, bpm) {
        if (!isPlaying) return@LaunchedEffect
        val stepPeriodSec = 60f / (bpm.coerceIn(60, 200) * 4f)
        var accum = 0f
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    accum += ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.1f)
                    if (accum >= stepPeriodSec) {
                        accum -= stepPeriodSec
                        activeStep = (activeStep + 1) % 16
                    }
                }
                lastNs = ns
            }
        }
    }

    val laneLabels = listOf("BD", "SD", "CH", "CP")

    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1E2028), Color(0xFF121319), atmosphere.deepWash)))
            .padding(14.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                FullStageArt(
                    model = coverModel,
                    fallbackColor = atmosphere.midWash,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.5.dp, kit.accent, RoundedCornerShape(8.dp))
                )
                Column {
                    Text("STEP SEQUENCER  $bpm BPM", color = kit.accent, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
                    Text(titleText, color = Color(0xFFFAF9F6), fontSize = 13.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(kit.accent.copy(alpha = 0.18f))
                    .border(1.dp, kit.accent, RoundedCornerShape(50))
                    .clickable {
                        val all = DrumKitTheme.values()
                        kit = all[(kit.ordinal + 1) % all.size]
                    }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(kit.label, color = kit.accent, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 10.dp)
        ) {
            grid.forEachIndexed { rowIdx, steps ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Text(
                        text = laneLabels[rowIdx],
                        color = kit.accent,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.width(24.dp)
                    )
                    steps.forEachIndexed { colIdx, enabled ->
                        val isPlayhead = isPlaying && colIdx == activeStep
                        val bg = when {
                            enabled && isPlayhead -> Color(0xFFFFFFFF)
                            enabled -> if (colIdx % 4 == 0) kit.accent else kit.padActive
                            isPlayhead -> Color.White.copy(alpha = 0.25f)
                            colIdx % 4 == 0 -> Color(0xFF282C38)
                            else -> Color(0xFF1A1D26)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(4.dp))
                                .background(bg)
                                .border(
                                    width = if (isPlayhead) 1.5.dp else 0.7.dp,
                                    color = if (isPlayhead) kit.accent else Color.White.copy(alpha = 0.10f),
                                    shape = RoundedCornerShape(4.dp)
                                )
                                .clickable {
                                    grid = grid.mapIndexed { r, row ->
                                        if (r != rowIdx) row else row.mapIndexed { c, v -> if (c == colIdx) !v else v }
                                    }
                                }
                        )
                    }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("TAP PADS TO PROGRAM", color = Color(0xFFA0A6B4), fontSize = 9.sp, fontFamily = FontFamily.Monospace)
            Text(
                text = String.format(Locale.US, "STEP %02d / 16", activeStep + 1),
                color = kit.accent,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black
            )
        }
    }
}

private enum class HoloFoilEdition(val label: String, val colors: List<Color>, val borderCol: Color) {
    PRISM("PRISM", listOf(Color(0x00FFFFFF), Color(0x52FF6BE6), Color(0x585EEBFF), Color(0x52C8FF2E), Color(0x00FFFFFF)), Color(0xFF7CD4FF)),
    GOLD("GOLD", listOf(Color(0x00FFFFFF), Color(0x58FFD84D), Color(0x66FFF4B8), Color(0x52FF9436), Color(0x00FFFFFF)), Color(0xFFFFD84D)),
    ICE("ICE", listOf(Color(0x00FFFFFF), Color(0x55B8F2FF), Color(0x66FFFFFF), Color(0x508BA8FF), Color(0x00FFFFFF)), Color(0xFFDCEBFF)),
    NOIR("NOIR", listOf(Color(0x00FFFFFF), Color(0x45FFFFFF), Color(0x52C8FF2E), Color(0x45FFFFFF), Color(0x00FFFFFF)), Color(0xFFC8FF2E))
}

@Composable
fun BounzeHoloCardStudioStage(
    track: TrackEntity?,
    telemetry: Any? = null,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val titleText = track?.title?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = track?.artist?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, "$titleText|$artistText")

    var edition by remember { mutableStateOf(HoloFoilEdition.PRISM) }
    var targetTiltX by remember { mutableStateOf(0f) }
    var targetTiltY by remember { mutableStateOf(0f) }
    var shimmerPhase by remember { mutableStateOf(0f) }

    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    shimmerPhase = (shimmerPhase + ((ns - lastNs) / 1_000_000_000f)) % 3600f
                }
                lastNs = ns
            }
        }
    }

    val animTiltX by animateFloatAsState(
        targetValue = targetTiltX,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 180f),
        label = "holo_tilt_x"
    )
    val animTiltY by animateFloatAsState(
        targetValue = targetTiltY,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 180f),
        label = "holo_tilt_y"
    )

    val autoYaw = if (isPlaying) sin(shimmerPhase * 1.1f) * 6f else 0f
    val autoPitch = if (isPlaying) cos(shimmerPhase * 0.85f) * 4f else 0f
    val effectiveX = animTiltX + autoPitch
    val effectiveY = animTiltY + autoYaw

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(atmosphere.midWash, atmosphere.deepWash, Color(0xFF090A0E))))
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        targetTiltX = 0f
                        targetTiltY = 0f
                    },
                    onDragCancel = {
                        targetTiltX = 0f
                        targetTiltY = 0f
                    },
                    onDrag = { _, drag ->
                        targetTiltY = (targetTiltY + drag.x * 0.14f).coerceIn(-22f, 22f)
                        targetTiltX = (targetTiltX - drag.y * 0.14f).coerceIn(-18f, 18f)
                    }
                )
            }
            .padding(16.dp)
    ) {
        Box(
            modifier = Modifier
                .width(236.dp)
                .height(312.dp)
                .graphicsLayer {
                    rotationX = effectiveX
                    rotationY = effectiveY
                    cameraDistance = 14f * density
                }
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF12141B))
                .border(2.2.dp, edition.borderCol.copy(alpha = 0.80f), RoundedCornerShape(20.dp))
        ) {
            FullStageArt(
                model = coverModel,
                fallbackColor = atmosphere.midWash,
                modifier = Modifier.fillMaxSize()
            )

            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val shift = (effectiveY / 22f) * w * 0.65f + sin(shimmerPhase * 1.2f) * w * 0.25f
                drawRect(
                    brush = Brush.linearGradient(
                        colors = edition.colors,
                        start = Offset(shift - w * 0.4f, 0f),
                        end = Offset(shift + w * 0.9f, h)
                    )
                )
                for (i in 0 until 26) {
                    val sx = ((i * 53) % 100) / 100f * w
                    val sy = ((i * 37) % 100) / 100f * h
                    val twinkle = abs(sin(shimmerPhase * 3.4f + i + effectiveY * 0.15f))
                    if (twinkle > 0.65f) {
                        drawCircle(Color.White.copy(alpha = (twinkle - 0.5f) * 1.4f), 2.5f, Offset(sx, sy))
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xD90A0B0F))))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "COLLECTOR EDITION  //  ${edition.label}",
                    color = edition.borderCol,
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black
                )
                Text(titleText, color = Color(0xFFFAF9F6), fontSize = 15.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(artistText, color = Color(0xFFFAF9F6).copy(alpha = 0.78f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .clip(RoundedCornerShape(50))
                .background(Color(0x800B0C10))
                .border(1.dp, edition.borderCol.copy(alpha = 0.65f), RoundedCornerShape(50))
                .clickable {
                    val all = HoloFoilEdition.values()
                    edition = all[(edition.ordinal + 1) % all.size]
                }
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(edition.label, color = edition.borderCol, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
        }
    }
}

private enum class DmgShellTheme(val label: String, val body: Color, val lcdBg: Color, val lcdInk: Color, val btnCol: Color) {
    CLASSIC("DMG", Color(0xFFD5D2C6), Color(0xFF9BBC0F), Color(0xFF0F380F), Color(0xFF8B1D4E)),
    POCKET("POCKET", Color(0xFFE5E8F0), Color(0xFFBFD4A8), Color(0xFF182818), Color(0xFF1F222C)),
    PURPLE("ATOMIC", Color(0xFF4A3678), Color(0xFF95C49F), Color(0xFF102418), Color(0xFFC8FF2E)),
    ACID("ACID", Color(0xFF1A1D24), Color(0xFF18260E), Color(0xFFC8FF2E), Color(0xFFC8FF2E))
}

@Composable
fun BounzeHandheldDmgStudioStage(
    track: TrackEntity?,
    telemetry: Any? = null,
    isPlaying: Boolean,
    bpm: Int = 120,
    modifier: Modifier = Modifier
) {
    val titleText = track?.title?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = track?.artist?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, "$titleText|$artistText")

    var shell by remember { mutableStateOf(DmgShellTheme.CLASSIC) }
    var visMode by remember { mutableStateOf(0) }
    var phase by remember { mutableStateOf(0f) }

    LaunchedEffect(isPlaying, bpm) {
        if (!isPlaying) return@LaunchedEffect
        val spd = bpm.coerceIn(60, 200) / 120f
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    phase = (phase + ((ns - lastNs) / 1_000_000_000f) * spd) % 3600f
                }
                lastNs = ns
            }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(atmosphere.midWash, atmosphere.deepWash, Color(0xFF0A0B0F))))
            .padding(14.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .width(274.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 46.dp))
                .background(shell.body)
                .border(2.2.dp, Color(0xFF111114), RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 46.dp))
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.25f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF454954))
                    .border(2.dp, Color(0xFF111114), RoundedCornerShape(12.dp))
                    .padding(10.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(if (isPlaying) Color(0xFFFF3B30) else Color(0xFF552222)))
                        Text("DOT MATRIX STEREO", color = Color(0xFFD5D9E2), fontSize = 7.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
                    }
                    Text("${bpm}BPM", color = Color(0xFFD5D9E2), fontSize = 7.sp, fontFamily = FontFamily.Monospace)
                }

                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(6.dp))
                        .background(shell.lcdBg)
                        .border(1.5.dp, Color(0xFF1A221A), RoundedCornerShape(6.dp))
                        .padding(8.dp)
                ) {
                    Text(titleText.uppercase(Locale.US), color = shell.lcdInk, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Canvas(modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 4.dp)) {
                        val cols = 14
                        val rows = 8
                        val cw = size.width / cols
                        val ch = size.height / rows
                        for (c in 0 until cols) {
                            val lvl = if (isPlaying) {
                                if (visMode == 0) {
                                    (0.18f + 0.78f * abs(sin(phase * 6.2f + c * 0.55f))).coerceIn(0.12f, 1f)
                                } else {
                                    (0.5f + 0.42f * sin(phase * 5.2f + c * 0.7f)).coerceIn(0.1f, 0.95f)
                                }
                            } else 0.14f
                            for (r in 0 until rows) {
                                val normR = 1f - (r.toFloat() / (rows - 1))
                                val lit = if (visMode == 0) normR <= lvl else abs(normR - lvl) <= 0.18f
                                drawRect(
                                    color = if (lit) shell.lcdInk else shell.lcdInk.copy(alpha = 0.14f),
                                    topLeft = Offset(c * cw + 2f, r * ch + 2f),
                                    size = Size(cw - 4f, ch - 4f)
                                )
                            }
                        }
                    }
                    Text(artistText.ifBlank { "8-BIT AUDIO ENGINE" }.uppercase(Locale.US), color = shell.lcdInk.copy(alpha = 0.8f), fontSize = 9.sp, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 4.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(64.dp)
                        .clickable { visMode = (visMode + 1) % 2 }
                ) {
                    Box(modifier = Modifier.width(20.dp).height(60.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF1A1C22)))
                    Box(modifier = Modifier.width(60.dp).height(20.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF1A1C22)))
                    Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(Color(0xFF2D303B)))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .offset(y = 8.dp)
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(shell.btnCol)
                            .border(1.8.dp, Color(0xFF111114), CircleShape)
                            .clickable { visMode = (visMode + 1) % 2 }
                    ) {
                        Text("B", color = if (shell == DmgShellTheme.ACID || shell == DmgShellTheme.PURPLE) Color(0xFF111114) else Color(0xFFFAF9F6), fontSize = 11.sp, fontWeight = FontWeight.Black)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .offset(y = (-6).dp)
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(shell.btnCol)
                            .border(1.8.dp, Color(0xFF111114), CircleShape)
                            .clickable {
                                val all = DmgShellTheme.values()
                                shell = all[(shell.ordinal + 1) % all.size]
                            }
                    ) {
                        Text("A", color = if (shell == DmgShellTheme.ACID || shell == DmgShellTheme.PURPLE) Color(0xFF111114) else Color(0xFFFAF9F6), fontSize = 11.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}

private enum class SwissPosterEdition(val label: String, val bg: Color, val ink: Color) {
    ZURICH("ZURICH", Color(0xFFF3EEE2), Color(0xFF111114)),
    NOIR("NOIR", Color(0xFF101116), Color(0xFFFAF9F6)),
    ALBUM("TINT", Color(0xFF182230), Color(0xFFFAF9F6)),
    ACID("ACID", Color(0xFFC8FF2E), Color(0xFF111114))
}

@Composable
fun BounzeSwissPosterStudioStage(
    track: TrackEntity?,
    telemetry: Any? = null,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val titleText = track?.title?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = track?.artist?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, "$titleText|$artistText")

    var edition by remember { mutableStateOf(SwissPosterEdition.ZURICH) }
    var spin by remember { mutableStateOf(0f) }

    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    spin = (spin + ((ns - lastNs) / 1_000_000_000f) * 28f) % 360f
                }
                lastNs = ns
            }
        }
    }

    val canvasBg = if (edition == SwissPosterEdition.ALBUM) atmosphere.deepWash else edition.bg

    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxSize()
            .background(canvasBg)
            .padding(16.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "SWISS GRID  //  ${fullStageCodecLine(track)}",
                color = edition.ink.copy(alpha = 0.65f),
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(edition.ink)
                    .clickable {
                        val all = SwissPosterEdition.values()
                        edition = all[(edition.ordinal + 1) % all.size]
                    }
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(edition.label, color = canvasBg, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
            }
        }

        Box(modifier = Modifier.fillMaxWidth().height(1.5.dp).background(edition.ink.copy(alpha = 0.25f)))

        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 10.dp)
        ) {
            FullStageArt(
                model = coverModel,
                fallbackColor = atmosphere.midWash,
                modifier = Modifier
                    .weight(1.15f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .border(2.dp, edition.ink, RoundedCornerShape(8.dp))
            )
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(0.85f)
                    .fillMaxHeight()
            ) {
                Canvas(
                    modifier = Modifier
                        .size(104.dp)
                        .graphicsLayer { rotationZ = spin }
                ) {
                    val r = size.minDimension / 2f
                    val c = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(edition.ink, r, c)
                    drawArc(atmosphere.accent, 0f, 120f, true, Offset.Zero, size)
                    drawCircle(canvasBg, r * 0.28f, c)
                    drawCircle(edition.ink, r * 0.10f, c)
                }
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = titleText.uppercase(Locale.US),
                        color = edition.ink,
                        fontSize = 18.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = artistText.uppercase(Locale.US),
                        color = edition.ink.copy(alpha = 0.70f),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private enum class BauhausPalette(val label: String, val bg: Color, val c1: Color, val c2: Color, val c3: Color, val ink: Color) {
    DESSAU("DESSAU", Color(0xFFF4EFE4), Color(0xFFD93829), Color(0xFF1C539E), Color(0xFFF2B824), Color(0xFF141418)),
    WEIMAR("WEIMAR", Color(0xFF12141A), Color(0xFFFF5247), Color(0xFF47A8FF), Color(0xFFC8FF2E), Color(0xFFFAF9F6)),
    MONO("MONO", Color(0xFF141418), Color(0xFFFAF9F6), Color(0xFF6B707D), Color(0xFFC8FF2E), Color(0xFFFAF9F6))
}

@Composable
fun BounzeBauhausKineticGridStage(
    track: TrackEntity?,
    telemetry: Any? = null,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val titleText = track?.title?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = track?.artist?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, "$titleText|$artistText")

    var palette by remember { mutableStateOf(BauhausPalette.DESSAU) }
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
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val shift = if (isPlaying) sin(phase * 1.4f) * 24f else 0f
            val rot = if (isPlaying) (phase * 24f) % 360f else 0f

            drawArc(
                color = palette.c1,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(-w * 0.25f + shift, -h * 0.20f),
                size = Size(w * 0.85f, w * 0.85f)
            )
            drawRect(
                color = palette.c2,
                topLeft = Offset(w * 0.62f, h * 0.52f - shift * 0.5f),
                size = Size(w * 0.42f, h * 0.55f)
            )
            rotate(degrees = rot, pivot = Offset(w * 0.22f, h * 0.78f)) {
                drawCircle(palette.c3, w * 0.20f, Offset(w * 0.22f, h * 0.78f))
                drawLine(palette.ink, Offset(w * 0.02f, h * 0.78f), Offset(w * 0.42f, h * 0.78f), 4f)
            }
            drawLine(palette.ink.copy(alpha = 0.28f), Offset(0f, h * 0.52f), Offset(w, h * 0.52f), 2f)
            drawLine(palette.ink.copy(alpha = 0.28f), Offset(w * 0.62f, 0f), Offset(w * 0.62f, h), 2f)
        }

        FullStageArt(
            model = coverModel,
            fallbackColor = atmosphere.midWash,
            modifier = Modifier
                .align(Alignment.Center)
                .size(196.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(3.dp, palette.ink, RoundedCornerShape(14.dp))
        )

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(14.dp)
                .clip(RoundedCornerShape(50))
                .background(palette.ink)
                .clickable {
                    val all = BauhausPalette.values()
                    palette = all[(palette.ordinal + 1) % all.size]
                }
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(palette.label, color = palette.bg, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(14.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.bg.copy(alpha = 0.90f))
                .border(1.8.dp, palette.ink, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Text(titleText, color = palette.ink, fontSize = 14.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(artistText, color = palette.ink.copy(alpha = 0.72f), fontSize = 11.sp, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private enum class RisoInkPair(val label: String, val paper: Color, val inkA: Color, val inkB: Color) {
    FLUORO("FLUORO", Color(0xFFF6F1E4), Color(0xFFFF3E7F), Color(0xFF1D4ED8)),
    COBALT("COBALT", Color(0xFFF2F5FA), Color(0xFF1643B8), Color(0xFFFF7A29)),
    CRIMSON("CRIMSON", Color(0xFF14151B), Color(0xFFFF455B), Color(0xFFC8FF2E)),
    MONO("MONO", Color(0xFFEAE6DC), Color(0xFF141519), Color(0xFF5A6270))
}

@Composable
fun BounzeRisoPrintStudioStage(
    track: TrackEntity?,
    telemetry: Any? = null,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val titleText = track?.title?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = track?.artist?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, "$titleText|$artistText")

    var pair by remember { mutableStateOf(RisoInkPair.FLUORO) }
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

    val drift = if (isPlaying) sin(phase * 2.2f) * 4f else 2f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(pair.paper)
            .padding(16.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val step = 22f
            var y = 10f
            while (y < h) {
                var x = 10f
                while (x < w) {
                    drawCircle(pair.inkB.copy(alpha = 0.08f), 2.1f, Offset(x, y))
                    x += step
                }
                y += step
            }
            val m = 10f
            listOf(Offset(m, m), Offset(w - m, m), Offset(m, h - m), Offset(w - m, h - m)).forEach { pt ->
                drawLine(pair.inkA, Offset(pt.x - 8f, pt.y), Offset(pt.x + 8f, pt.y), 1.8f)
                drawLine(pair.inkA, Offset(pt.x, pt.y - 8f), Offset(pt.x, pt.y + 8f), 1.8f)
            }
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-14).dp)
        ) {
            Box(
                modifier = Modifier
                    .offset(x = (-drift - 4f).dp, y = (-drift - 3f).dp)
                    .size(204.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(pair.inkA.copy(alpha = 0.65f))
            )
            Box(
                modifier = Modifier
                    .offset(x = (drift + 4f).dp, y = (drift + 3f).dp)
                    .size(204.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(pair.inkB.copy(alpha = 0.55f))
            )
            FullStageArt(
                model = coverModel,
                fallbackColor = atmosphere.midWash,
                modifier = Modifier
                    .size(204.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(2.2.dp, pair.inkA, RoundedCornerShape(10.dp))
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .clip(RoundedCornerShape(50))
                .background(pair.inkA)
                .clickable {
                    val all = RisoInkPair.values()
                    pair = all[(pair.ordinal + 1) % all.size]
                }
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text("RISO  ${pair.label}", color = Color(0xFFFAF9F6), fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Text(titleText.uppercase(Locale.US), color = pair.inkB, fontSize = 16.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(artistText.uppercase(Locale.US), color = pair.inkA, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun BounzeDualDjDeckStudioStage(
    track: TrackEntity?,
    telemetry: Any? = null,
    isPlaying: Boolean,
    bpm: Int = 120,
    modifier: Modifier = Modifier
) {
    val titleText = track?.title?.toString().orEmpty().ifBlank { "Now Playing" }
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, titleText)

    var crossfader by remember { mutableStateOf(0.5f) }
    var scratchA by remember { mutableStateOf(0f) }
    var scratchB by remember { mutableStateOf(0f) }
    var phase by remember { mutableStateOf(0f) }

    LaunchedEffect(isPlaying, bpm) {
        if (!isPlaying) return@LaunchedEffect
        val spd = bpm.coerceIn(60, 200) / 120f
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    phase = (phase + ((ns - lastNs) / 1_000_000_000f) * spd) % 3600f
                }
                lastNs = ns
            }
        }
    }

    val rotA = (phase * 78f + scratchA) % 360f
    val rotB = (phase * 64f + scratchB) % 360f

    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF191B23), Color(0xFF0E1016), atmosphere.deepWash)))
            .padding(14.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("BOUNZE DJ-2000", color = atmosphere.accent, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
            Text("$bpm BPM  |  SYNC", color = Color(0xFFFAF9F6), fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 8.dp)
        ) {
            listOf(Triple("DECK A", rotA, Color(0xFF7CD4FF)), Triple("DECK B", rotB, atmosphere.accent)).forEachIndexed { idx, (lbl, angle, ringCol) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(134.dp)
                            .pointerInput(idx) {
                                detectDragGestures { _, drag ->
                                    if (idx == 0) scratchA += drag.x * 0.9f else scratchB += drag.x * 0.9f
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val r = size.minDimension / 2f
                            val c = Offset(size.width / 2f, size.height / 2f)
                            drawCircle(Color(0xFF090A0E), r, c)
                            drawCircle(ringCol.copy(alpha = if (isPlaying) 0.85f else 0.30f), r * 0.93f, c, style = Stroke(5f))
                            rotate(degrees = angle, pivot = c) {
                                drawLine(ringCol, c, Offset(c.x, c.y - r * 0.86f), 4f, StrokeCap.Round)
                            }
                        }
                        FullStageArt(
                            model = coverModel,
                            fallbackColor = atmosphere.midWash,
                            modifier = Modifier
                                .size(68.dp)
                                .graphicsLayer { rotationZ = angle }
                                .clip(CircleShape)
                                .border(2.dp, ringCol, CircleShape)
                        )
                    }
                    Text(lbl, color = ringCol, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0A0B0F))
                    .border(1.2.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, _ ->
                            crossfader = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0.06f, 0.94f)
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cy = size.height / 2f
                    drawLine(Color.White.copy(alpha = 0.22f), Offset(20f, cy), Offset(size.width - 20f, cy), 4f, StrokeCap.Round)
                    val knobX = 20f + (size.width - 40f) * crossfader
                    drawRoundRect(
                        color = atmosphere.accent,
                        topLeft = Offset(knobX - 14f, 4f),
                        size = Size(28f, size.height - 8f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("A  100%", color = Color(0xFF7CD4FF), fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                Text("DRAG CROSSFADER & JOG WHEELS", color = Color(0xFF9EA4B4), fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                Text("B  100%", color = atmosphere.accent, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
            }
        }
    }
}

private enum class JukeboxNeonTheme(val label: String, val outer: Color, val inner: Color) {
    VAPOR("VAPOR", Color(0xFFFF4FD8), Color(0xFF5CEBFF)),
    MIAMI("MIAMI", Color(0xFFFF6E40), Color(0xFF40E0D0)),
    ACID("ACID", Color(0xFFC8FF2E), Color(0xFFFF4FD8)),
    AMBER("CLASSIC", Color(0xFFFFB84D), Color(0xFFFF5A36))
}

@Composable
fun BounzeNeonJukeboxStudioStage(
    track: TrackEntity?,
    telemetry: Any? = null,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val titleText = track?.title?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = track?.artist?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, "$titleText|$artistText")

    var neon by remember { mutableStateOf(JukeboxNeonTheme.VAPOR) }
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

    val pulse = if (isPlaying) 0.65f + 0.35f * abs(sin(phase * 3.6f)) else 0.40f

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0E0A18), atmosphere.deepWash, Color(0xFF07070C))))
            .padding(14.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val archRect = Size(w * 0.86f, h * 1.12f)
            val archTopLeft = Offset(w * 0.07f, h * 0.06f)

            drawArc(
                color = neon.outer.copy(alpha = 0.25f * pulse),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = archTopLeft,
                size = archRect,
                style = Stroke(24f, cap = StrokeCap.Round)
            )
            drawArc(
                color = neon.outer.copy(alpha = pulse),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = archTopLeft,
                size = archRect,
                style = Stroke(6f, cap = StrokeCap.Round)
            )
            drawArc(
                color = neon.inner.copy(alpha = pulse * 0.9f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(archTopLeft.x + 18f, archTopLeft.y + 18f),
                size = Size(archRect.width - 36f, archRect.height - 36f),
                style = Stroke(4.5f, cap = StrokeCap.Round)
            )

            for (b in 0 until 6) {
                val frac = ((phase * 0.45f + b * 0.17f) % 1f)
                val by = h * (0.92f - frac * 0.44f)
                drawCircle(neon.inner.copy(alpha = 0.55f), 4f, Offset(w * 0.13f, by))
                drawCircle(neon.outer.copy(alpha = 0.55f), 4f, Offset(w * 0.87f, by))
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(top = 24.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(164.dp)
            ) {
                FullStageArt(
                    model = coverModel,
                    fallbackColor = atmosphere.midWash,
                    modifier = Modifier
                        .size(154.dp)
                        .graphicsLayer { rotationZ = (phase * 42f) % 360f }
                        .clip(CircleShape)
                        .border(3.dp, neon.inner, CircleShape)
                )
                Box(modifier = Modifier.size(22.dp).clip(CircleShape).background(Color(0xFF0A0B0F)).border(2.dp, neon.outer, CircleShape))
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 24.dp)) {
                Text(titleText, color = Color(0xFFFAF9F6), fontSize = 15.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(artistText, color = neon.inner, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .clip(RoundedCornerShape(50))
                .background(Color(0x880B0C10))
                .border(1.dp, neon.outer, RoundedCornerShape(50))
                .clickable {
                    val all = JukeboxNeonTheme.values()
                    neon = all[(neon.ordinal + 1) % all.size]
                }
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(neon.label, color = neon.outer, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
fun BounzeZinePosterStudioStage(
    track: TrackEntity?,
    telemetry: Any? = null,
    isPlaying: Boolean,
    beatPulseBorderEnabled: Boolean = false,
    onTapOpenLyrics: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val titleText = track?.title?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = track?.artist?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, "$titleText|$artistText")

    var spin by remember { mutableStateOf(0f) }
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    spin = (spin + ((ns - lastNs) / 1_000_000_000f) * 20f) % 360f
                }
                lastNs = ns
            }
        }
    }

    val breath by animateFloatAsState(
        targetValue = if (isPlaying) 1.04f else 1.0f,
        animationSpec = tween(850),
        label = "zine_breath"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(atmosphere.deepWash)
            .clickable(onClick = onTapOpenLyrics)
    ) {
        FullStageArt(
            model = coverModel,
            fallbackColor = atmosphere.midWash,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = breath
                    scaleY = breath
                }
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.00f to Color(0x66000000),
                        0.24f to Color.Transparent,
                        0.58f to Color.Transparent,
                        0.84f to atmosphere.deepWash.copy(alpha = 0.85f),
                        1.00f to atmosphere.deepWash
                    )
                )
        )

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Text(
                text = "BOUNZE ZINE",
                color = Color(0xFFFAF9F6),
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .graphicsLayer { rotationZ = spin }
                    .clip(CircleShape)
                    .background(atmosphere.accent)
                    .border(2.dp, Color(0xFF111114), CircleShape)
            ) {
                Text("HI-FI", color = Color(0xFF111114), fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Text(
                text = fullStageCodecLine(track),
                color = atmosphere.accent,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black
            )
            Text(
                text = titleText,
                color = Color(0xFFFAF9F6),
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = artistText,
                color = Color(0xFFFAF9F6).copy(alpha = 0.80f),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
