package com.example.orng.ui

import coil.compose.AsyncImage
import com.example.orng.data.TrackEntity
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private enum class BounzeVinylPressingMode(val shortLabel: String) {
    PICTURE("PICTURE"),
    SHIMMER("SHIMMER"),
    METALLIC("METAL"),
    GLITTER("GLITTER"),
    PINWHEEL("PINWHEEL"),
    TRICOLOR("TRICOLOR")
}

private fun bounzeReadableOn(bg: Color): Color {
    val lBg = bg.luminance()
    val darkC = (max(lBg, 0.01f) + 0.05f) / (min(lBg, 0.01f) + 0.05f)
    val lightC = (max(lBg, 0.96f) + 0.05f) / (min(lBg, 0.96f) + 0.05f)
    return if (lightC >= darkC) Color(0xFFFAF9F6) else Color(0xFF111114)
}

private fun bounzeSeedPalette(seedText: String): Pair<Color, Color> {
    val palettes = listOf(
        Color(0xFF284152) to Color(0xFFC8FF2E),
        Color(0xFF3E242E) to Color(0xFFFFD84D),
        Color(0xFF23283D) to Color(0xFF7AF298),
        Color(0xFF362445) to Color(0xFFFF9DE2),
        Color(0xFF1B3538) to Color(0xFFCCFF00),
        Color(0xFF3F2323) to Color(0xFFFDE68A)
    )
    val idx = abs(seedText.hashCode()) % palettes.size
    return palettes[idx]
}

private fun bounzeFormatTime(ms: Long): String {
    val totalSec = ms.coerceAtLeast(0L) / 1000L
    val m = totalSec / 60L
    val s = totalSec % 60L
    return if (s < 10L) "$m:0$s" else "$m:$s"
}

private fun bounzeResolveCodecLabel(rawFmt: Any?, rawPath: Any?): String {
    val combined = "${rawFmt?.toString().orEmpty()} ${rawPath?.toString().orEmpty()}".uppercase(Locale.US)
    return when {
        combined.contains("FLAC") -> "FLAC"
        combined.contains("ALAC") -> "ALAC"
        combined.contains("WAV") -> "WAV"
        combined.contains("DSD") || combined.contains(".DSF") || combined.contains(".DFF") -> "DSD"
        combined.contains("OPUS") || combined.contains(".WEBM") -> "OPUS"
        combined.contains("M4A") || combined.contains("AAC") -> "AAC"
        combined.contains("MP3") -> "MP3"
        combined.contains("OGG") || combined.contains("VORBIS") -> "OGG"
        else -> "STREAM"
    }
}

private fun bounzeExtractTelemetryParts(track: TrackEntity?): Triple<List<String>, Boolean, Boolean> {
    val codec = bounzeResolveCodecLabel(track?.codec, "")
    val rawRate = (track?.sampleRateHz as? Number)?.toInt() ?: 48000
    val rateKhz = if (rawRate > 1000) rawRate / 1000f else rawRate.toFloat()
    val depth = (track?.bitDepth as? Number)?.toInt() ?: 16
    val rawBr = (track?.bitrateKbps as? Number)?.toInt() ?: 0
    val brKbps = if (rawBr > 10_000) rawBr / 1000 else rawBr
    val isLossless = codec in setOf("FLAC", "ALAC", "WAV", "DSD")
    val isHiRes = isLossless && (rawRate > 48000 || depth > 16)
    val parts = buildList {
        add(codec)
        if (depth > 0 && isLossless) add("$depth-bit")
        if (rateKhz > 0f) add(String.format(Locale.US, "%.1f kHz", rateKhz))
        if (brKbps > 0) add("$brKbps kbps")
        add("Stereo")
    }
    return Triple(parts, isLossless, isHiRes)
}

@Composable
private fun BounzeStageCoverArt(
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
private fun BounzeSmallDot(color: Color) {
    Canvas(modifier = Modifier.size(3.5.dp)) {
        drawCircle(color = color, radius = size.minDimension / 2f)
    }
}

@Composable
private fun BounzeWaveIcon(color: Color) {
    Canvas(modifier = Modifier.size(16.dp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.06f, h * 0.56f)
            cubicTo(w * 0.18f, h * 0.14f, w * 0.28f, h * 0.86f, w * 0.40f, h * 0.50f)
            cubicTo(w * 0.50f, h * 0.14f, w * 0.60f, h * 0.86f, w * 0.72f, h * 0.50f)
            cubicTo(w * 0.82f, h * 0.22f, w * 0.90f, h * 0.72f, w * 0.96f, h * 0.46f)
        }
        drawPath(path, color = color, style = Stroke(width = h * 0.12f, cap = StrokeCap.Round))
    }
}

@Composable
fun BounzeOversizedVinylDeckStage(
    track: TrackEntity?,
    telemetry: Any? = null,
    isPlaying: Boolean,
    progressFraction: Float,
    onTapOpenLyrics: () -> Unit = {},
    modifier: Modifier = Modifier,
    activeLyricLine: String = "",
    playbackSpeed: Float = 1f,
    reducedMotion: Boolean = false
) {
    val titleText = (track?.title)?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = (track?.artist)?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val (baseWash, accentRaw) = remember(titleText, artistText) {
        bounzeSeedPalette("$titleText|$artistText")
    }
    val deepWash = Color(
        red = (baseWash.red * 0.46f).coerceIn(0.06f, 0.22f),
        green = (baseWash.green * 0.46f).coerceIn(0.06f, 0.22f),
        blue = (baseWash.blue * 0.48f).coerceIn(0.07f, 0.25f),
        alpha = 1f
    )
    val fgPrimary = remember(deepWash) { bounzeReadableOn(deepWash) }
    val fgMuted = fgPrimary.copy(alpha = 0.76f)
    val (telemetryParts, isLossless, isHiRes) = remember(track) { bounzeExtractTelemetryParts(track) }

    var pressing by remember { mutableStateOf(BounzeVinylPressingMode.PICTURE) }
    var discAngle by remember { mutableStateOf(0f) }

    LaunchedEffect(isPlaying, playbackSpeed, reducedMotion) {
        var lastNs = 0L
        while (isPlaying && !reducedMotion) {
            withFrameNanos { nowNs ->
                if (lastNs != 0L) {
                    val dt = (nowNs - lastNs) / 1_000_000_000f
                    discAngle = (discAngle + dt * 26f * playbackSpeed.coerceIn(0.5f, 2f)) % 360f
                }
                lastNs = nowNs
            }
        }
    }

    val tonearmAngle by animateFloatAsState(
        targetValue = if (isPlaying) 21f + (progressFraction.coerceIn(0f, 1f) * 14f) else 4f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 210f),
        label = "bounze_picture_disc_tonearm"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(baseWash.copy(alpha = 0.85f), deepWash, Color(0xFF101014))
                )
            )
            .border(2.5.dp, Color(0xFF111114), RoundedCornerShape(22.dp))
    ) {
        val discDiameter = maxWidth * 1.18f

        Box(
            modifier = Modifier
                .size(discDiameter)
                .offset(x = -(discDiameter * 0.26f), y = -(discDiameter * 0.08f))
                .clickable {
                    val all = BounzeVinylPressingMode.values()
                    pressing = all[(pressing.ordinal + 1) % all.size]
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset(x = 6.dp, y = 7.dp)
                    .clip(CircleShape)
                    .background(Color(0xC809090C))
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = discAngle }
                    .clip(CircleShape)
                    .background(Color(0xFF101014))
                    .border(3.dp, Color(0xFF111114), CircleShape)
            ) {
                BounzeStageCoverArt(
                    model = coverModel,
                    fallbackColor = baseWash,
                    modifier = Modifier.fillMaxSize()
                )

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.minDimension / 2f
                    val c = Offset(size.width / 2f, size.height / 2f)

                    when (pressing) {
                        BounzeVinylPressingMode.SHIMMER -> drawCircle(Color(0x9A0D0D12), r, c)
                        BounzeVinylPressingMode.METALLIC -> drawCircle(
                            brush = Brush.sweepGradient(
                                listOf(Color(0x55222228), Color(0x40FFFFFF), Color(0x5516161B), Color(0x40FFFFFF), Color(0x55222228)),
                                center = c
                            ),
                            radius = r,
                            center = c
                        )
                        BounzeVinylPressingMode.GLITTER -> {
                            drawCircle(Color(0x44121218), r, c)
                            for (i in 0 until 44) {
                                val a = (i * 137.5f) * (PI / 180.0)
                                val d = r * (0.24f + (i % 10) * 0.070f)
                                drawCircle(
                                    Color.White.copy(alpha = 0.36f),
                                    2.2f,
                                    Offset(c.x + (d * cos(a)).toFloat(), c.y + (d * sin(a)).toFloat())
                                )
                            }
                        }
                        BounzeVinylPressingMode.PINWHEEL -> {
                            for (sector in 0 until 8 step 2) {
                                drawArc(accentRaw.copy(alpha = 0.24f), sector * 45f, 45f, true, Offset.Zero, size)
                            }
                        }
                        BounzeVinylPressingMode.TRICOLOR -> {
                            drawArc(accentRaw.copy(alpha = 0.24f), 0f, 120f, true, Offset.Zero, size)
                            drawArc(Color.White.copy(alpha = 0.14f), 120f, 120f, true, Offset.Zero, size)
                            drawArc(Color.Black.copy(alpha = 0.30f), 240f, 120f, true, Offset.Zero, size)
                        }
                        BounzeVinylPressingMode.PICTURE -> Unit
                    }

                    for (i in 1..28) {
                        val frac = 0.26f + (i / 28f) * 0.71f
                        drawCircle(
                            color = if (i % 3 == 0) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.22f),
                            radius = r * frac,
                            center = c,
                            style = Stroke(width = 1.2f)
                        )
                    }

                    drawCircle(
                        brush = Brush.sweepGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.17f), Color.Transparent, Color.White.copy(alpha = 0.12f), Color.Transparent),
                            center = c
                        ),
                        radius = r,
                        center = c
                    )
                    drawCircle(Color.Black.copy(alpha = 0.62f), r * 0.992f, c, style = Stroke(width = 7f))
                    drawCircle(Color(0xFF141418), r * 0.082f, c)
                    drawCircle(Color(0xFFECEAE4), r * 0.028f, c)
                }
            }
        }

        Canvas(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .fillMaxSize()
        ) {
            val pivot = Offset(size.width * 0.87f, size.height * 0.15f)

            drawRoundRect(
                color = Color(0xCC111116),
                topLeft = Offset(pivot.x - 28f, pivot.y - 32f),
                size = Size(56f, 94f),
                cornerRadius = CornerRadius(28f, 28f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFF7F7FA), Color(0xFFB5B8C2), Color(0xFF565A65)),
                    center = pivot,
                    radius = 24f
                ),
                radius = 22f,
                center = pivot
            )
            drawCircle(Color(0xFF23252C), 7f, pivot)

            rotate(degrees = tonearmAngle, pivot = pivot) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFFB4B7C0), Color(0xFFF8F8FB), Color(0xFF818590))),
                    topLeft = Offset(pivot.x - 10f, pivot.y - 38f),
                    size = Size(22f, 28f),
                    cornerRadius = CornerRadius(6f, 6f)
                )

                val elbow = Offset(pivot.x - size.width * 0.04f, size.height * 0.61f)
                val tip = Offset(pivot.x - size.width * 0.17f, size.height * 0.74f)

                val shadowPath = Path().apply {
                    moveTo(pivot.x + 5f, pivot.y + 7f)
                    lineTo(elbow.x + 5f, elbow.y + 7f)
                    lineTo(tip.x + 5f, tip.y + 7f)
                }
                drawPath(shadowPath, Color.Black.copy(alpha = 0.44f), style = Stroke(width = 13f, cap = StrokeCap.Round, join = StrokeJoin.Round))

                val armPath = Path().apply {
                    moveTo(pivot.x, pivot.y)
                    lineTo(elbow.x, elbow.y)
                    lineTo(tip.x, tip.y)
                }
                drawPath(
                    path = armPath,
                    brush = Brush.horizontalGradient(listOf(Color(0xFFD2D5DC), Color(0xFFFFFFFF), Color(0xFF9EA2AD))),
                    style = Stroke(width = 9.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                val head = Path().apply {
                    moveTo(elbow.x - 8f, elbow.y + 18f)
                    lineTo(tip.x + 12f, tip.y - 12f)
                    lineTo(tip.x - 6f, tip.y + 18f)
                    lineTo(tip.x - 28f, tip.y + 8f)
                    close()
                }
                drawPath(head, Color(0xFF15151A))
                drawPath(head, Color(0xFF424550), style = Stroke(width = 2.2f, join = StrokeJoin.Round))
                drawCircle(Color(0xFFEAECEF), 2.8f, Offset(tip.x - 4f, tip.y + 1f))
                drawCircle(Color(0xFFEAECEF), 2.8f, Offset(tip.x - 13f, tip.y + 6f))

                val hook = Path().apply {
                    moveTo(tip.x - 16f, tip.y + 10f)
                    quadraticTo(tip.x - 32f, tip.y + 14f, tip.x - 38f, tip.y + 27f)
                }
                drawPath(hook, Color(0xFFE4E6EB), style = Stroke(width = 3.8f, cap = StrokeCap.Round))
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xCC111114))
                .border(1.5.dp, Color(0xFFFAF9F6).copy(alpha = 0.25f), RoundedCornerShape(50))
                .clickable {
                    val all = BounzeVinylPressingMode.values()
                    pressing = all[(pressing.ordinal + 1) % all.size]
                }
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = pressing.shortLabel,
                color = accentRaw,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE0111116))))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                telemetryParts.take(4).forEachIndexed { idx, item ->
                    if (idx > 0) {
                        Spacer(modifier = Modifier.width(5.dp))
                        BounzeSmallDot(fgMuted)
                        Spacer(modifier = Modifier.width(5.dp))
                    }
                    Text(
                        text = item,
                        color = fgPrimary.copy(alpha = 0.88f),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            if (isLossless || isHiRes) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BounzeWaveIcon(accentRaw)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isHiRes) "Hi-Res" else "Lossless",
                        color = accentRaw,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
fun BounzeLpPhotoStage(
    track: TrackEntity?,
    telemetry: Any? = null,
    isPlaying: Boolean,
    progressFraction: Float,
    onTapOpenLyrics: () -> Unit = {},
    modifier: Modifier = Modifier,
    activeLyricLine: String = ""
) {
    val titleText = (track?.title)?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = (track?.artist)?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val (baseWash, accentRaw) = remember(titleText, artistText) {
        bounzeSeedPalette("$titleText|$artistText")
    }
    val deepWash = Color(
        red = (baseWash.red * 0.48f).coerceIn(0.08f, 0.28f),
        green = (baseWash.green * 0.48f).coerceIn(0.08f, 0.28f),
        blue = (baseWash.blue * 0.50f).coerceIn(0.10f, 0.30f),
        alpha = 1f
    )
    val fgPrimary = remember(deepWash) { bounzeReadableOn(deepWash) }
    val (telemetryParts, isLossless, isHiRes) = remember(track) { bounzeExtractTelemetryParts(track) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(22.dp))
            .background(deepWash)
            .border(2.5.dp, Color(0xFF111114), RoundedCornerShape(22.dp))
            .clickable(onClick = onTapOpenLyrics)
    ) {
        BounzeStageCoverArt(
            model = coverModel,
            fallbackColor = baseWash,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.60f to Color.Transparent,
                        0.84f to deepWash.copy(alpha = 0.78f),
                        1.0f to deepWash.copy(alpha = 0.96f)
                    )
                )
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                telemetryParts.take(4).forEachIndexed { idx, item ->
                    if (idx > 0) {
                        Spacer(modifier = Modifier.width(6.dp))
                        BounzeSmallDot(fgPrimary.copy(alpha = 0.78f))
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = item,
                        color = fgPrimary.copy(alpha = 0.92f),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
            if (isLossless || isHiRes) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BounzeWaveIcon(accentRaw)
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isHiRes) "Hi-Res Lossless" else "Lossless",
                        color = accentRaw,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
fun BounzeCurvedArcCoverStage(
    track: TrackEntity?,
    telemetry: Any? = null,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onTapOpenLyrics: () -> Unit = {},
    modifier: Modifier = Modifier,
    activeLyricLine: String = ""
) {
    val titleText = (track?.title)?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = (track?.artist)?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val (baseWash, accentRaw) = remember(titleText, artistText) {
        bounzeSeedPalette("$titleText|$artistText")
    }
    val deepWash = Color(
        red = (baseWash.red * 0.44f).coerceIn(0.08f, 0.28f),
        green = (baseWash.green * 0.44f).coerceIn(0.08f, 0.28f),
        blue = (baseWash.blue * 0.44f).coerceIn(0.09f, 0.30f),
        alpha = 1f
    )
    val fgPrimary = remember(deepWash) { bounzeReadableOn(deepWash) }
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(baseWash.copy(alpha = 0.65f), deepWash, Color(0xFF151215))))
            .border(2.5.dp, Color(0xFF111114), RoundedCornerShape(22.dp))
            .clickable(onClick = onTapOpenLyrics)
    ) {
        val arcHeight = maxHeight * 0.66f

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(arcHeight)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        val w = size.width
                        val h = size.height
                        val clipPath = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(w, 0f)
                            lineTo(w, h * 0.72f)
                            quadraticTo(w * 0.56f, h * 0.98f, 0f, h * 0.95f)
                            close()
                        }
                        drawContext.canvas.save()
                        drawContext.canvas.clipPath(clipPath)
                        this@drawWithContent.drawContent()
                        drawContext.canvas.restore()

                        val trackArc = Path().apply {
                            moveTo(w * 0.10f, h * 0.98f)
                            quadraticTo(w * 0.54f, h * 0.97f, w * 0.90f, h * 0.78f)
                        }
                        drawPath(trackArc, Color.White.copy(alpha = 0.28f), style = Stroke(width = 5f, cap = StrokeCap.Round))

                        val inv = 1f - progress
                        val endX = w * (0.10f + progress * 0.80f)
                        val endY = (inv * inv * (h * 0.98f)) + (2f * inv * progress * (h * 0.97f)) + (progress * progress * (h * 0.78f))
                        val activeArc = Path().apply {
                            moveTo(w * 0.10f, h * 0.98f)
                            quadraticTo(w * (0.10f + progress * 0.44f), h * (0.98f - progress * 0.04f), endX, endY)
                        }
                        drawPath(activeArc, accentRaw, style = Stroke(width = 6f, cap = StrokeCap.Round))
                    }
            ) {
                BounzeStageCoverArt(
                    model = coverModel,
                    fallbackColor = baseWash,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Text(
                text = bounzeFormatTime(positionMs),
                color = fgPrimary.copy(alpha = 0.85f),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 10.dp, bottom = 2.dp)
            )
            Text(
                text = bounzeFormatTime(durationMs),
                color = fgPrimary.copy(alpha = 0.85f),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 10.dp, bottom = 38.dp)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Text(
                text = titleText,
                color = fgPrimary,
                fontSize = 21.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (artistText.isNotBlank()) {
                Text(
                    text = artistText,
                    color = fgPrimary.copy(alpha = 0.74f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun BounzeTurntableSkinUpgrade(
    track: TrackEntity?,
    isPlaying: Boolean,
    playbackSpeed: Float,
    positionMs: Long,
    durationMs: Long,
    envelope: Any? = null,
    reducedMotion: Boolean,
    activeLyricLine: String = "",
    onTogglePlay: () -> Unit,
    onSpeedChange: (Float) -> Unit
) {
    val titleText = (track?.title)?.toString().orEmpty()
    val artistText = (track?.artist)?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val (accentVinyl, highlightColor) = remember(titleText, artistText) {
        bounzeSeedPalette("$titleText|$artistText")
    }
    var colorVinyl by remember { mutableStateOf(false) }
    var spinAngle by remember { mutableStateOf(0f) }

    LaunchedEffect(isPlaying, playbackSpeed, reducedMotion) {
        var lastNs = 0L
        while (isPlaying && !reducedMotion) {
            withFrameNanos { nowNs ->
                if (lastNs != 0L) {
                    val dt = (nowNs - lastNs) / 1_000_000_000f
                    spinAngle = (spinAngle + dt * 66f * playbackSpeed.coerceIn(0.5f, 2f)) % 360f
                }
                lastNs = nowNs
            }
        }
    }

    val playFrac = (positionMs.toFloat() / durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
    val armAngle by animateFloatAsState(
        targetValue = if (isPlaying) 24f + playFrac * 18f else 3f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 200f),
        label = "classic_turntable_arm"
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(322.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(listOf(Color(0xFF22232B), Color(0xFF14151B)))
                )
                .border(2.5.dp, Color(0xFF111114), RoundedCornerShape(22.dp))
                .clickable(onClick = onTogglePlay)
        ) {
            val platterSize = minOf(maxWidth - 36.dp, 286.dp)
            val labelSize = platterSize * 0.42f

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 12.dp)
                    .size(platterSize)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.minDimension / 2f
                    val c = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(Color(0xFF0A0A0D), r, Offset(c.x + 4f, c.y + 6f))
                    drawCircle(Color(0xFF3E414C), r, c)
                    for (dot in 0 until 48) {
                        val a = (dot * 7.5) * (PI / 180.0)
                        val dx = c.x + (r * 0.965f * cos(a)).toFloat()
                        val dy = c.y + (r * 0.965f * sin(a)).toFloat()
                        drawCircle(Color(0xFFD5D8E0), 2f, Offset(dx, dy))
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(platterSize * 0.93f)
                        .graphicsLayer { rotationZ = spinAngle }
                        .clip(CircleShape)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r = size.minDimension / 2f
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val vinylBase = if (colorVinyl) accentVinyl else Color(0xFF111115)
                        drawCircle(vinylBase, r, c)
                        for (g in 1..22) {
                            val frac = 0.44f + (g / 22f) * 0.53f
                            drawCircle(
                                color = if (g % 3 == 0) Color.White.copy(alpha = 0.13f) else Color.Black.copy(alpha = 0.42f),
                                radius = r * frac,
                                center = c,
                                style = Stroke(1.3f)
                            )
                        }
                        drawCircle(
                            brush = Brush.sweepGradient(
                                listOf(Color.Transparent, Color.White.copy(alpha = 0.20f), Color.Transparent, Color.White.copy(alpha = 0.14f), Color.Transparent),
                                center = c
                            ),
                            radius = r,
                            center = c
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(labelSize)
                            .clip(CircleShape)
                            .border(2.5.dp, Color(0xFF111114), CircleShape)
                    ) {
                        BounzeStageCoverArt(
                            model = coverModel,
                            fallbackColor = accentVinyl,
                            modifier = Modifier.fillMaxSize()
                        )
                        Canvas(modifier = Modifier.size(22.dp)) {
                            drawCircle(Color(0xFF121216), size.minDimension / 2f)
                            drawCircle(Color(0xFFFAF9F6), size.minDimension * 0.26f)
                        }
                    }
                }
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val pivot = Offset(size.width * 0.88f, size.height * 0.19f)
                drawCircle(Color(0xFF0C0C10), 26f, Offset(pivot.x + 3f, pivot.y + 4f))
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFFF3F4F8), Color(0xFF9EA3B0), Color(0xFF454954)), pivot, 26f),
                    radius = 24f,
                    center = pivot
                )
                drawCircle(Color(0xFF1E2028), 8f, pivot)

                rotate(degrees = armAngle, pivot = pivot) {
                    val bend = Offset(pivot.x - size.width * 0.03f, size.height * 0.62f)
                    val stylus = Offset(pivot.x - size.width * 0.16f, size.height * 0.77f)

                    val arm = Path().apply {
                        moveTo(pivot.x, pivot.y)
                        quadraticTo(pivot.x + 12f, size.height * 0.42f, bend.x, bend.y)
                        lineTo(stylus.x, stylus.y)
                    }
                    drawPath(arm, Color.Black.copy(alpha = 0.45f), style = Stroke(12f, cap = StrokeCap.Round))
                    drawPath(
                        arm,
                        Brush.horizontalGradient(listOf(Color(0xFFC9CDD6), Color(0xFFFFFFFF), Color(0xFF8C919E))),
                        style = Stroke(8.5f, cap = StrokeCap.Round)
                    )
                    drawRoundRect(
                        color = Color(0xFF141418),
                        topLeft = Offset(stylus.x - 16f, stylus.y - 6f),
                        size = Size(24f, 30f),
                        cornerRadius = CornerRadius(5f, 5f)
                    )
                    drawCircle(highlightColor, 3.5f, Offset(stylus.x - 4f, stylus.y + 18f))
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (colorVinyl) highlightColor else Color(0xFF282934))
                    .border(2.dp, Color(0xFF111114), RoundedCornerShape(50))
                    .clickable { colorVinyl = !colorVinyl }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (colorVinyl) "COLOR LP" else "180G BLACK",
                    color = if (colorVinyl) Color(0xFF111114) else Color(0xFFFAF9F6),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(1.0f to "33 RPM", 1.35f to "45 RPM", 1.75f to "78 RPM").forEach { (spd, label) ->
                val active = abs(playbackSpeed - spd) < 0.12f
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) Color(0xFFC8FF2E) else Color(0xFF1B1B20))
                        .border(2.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                        .clickable { onSpeedChange(spd) }
                ) {
                    Text(
                        text = label,
                        color = if (active) Color(0xFF111114) else Color(0xFFFAF9F6),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
