package com.example.orng.ui

import coil.compose.AsyncImage
import com.example.orng.data.TrackEntity
import com.example.ui.theme.LocalOrngTokens
import androidx.compose.animation.core.Spring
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
import androidx.compose.material3.MaterialTheme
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
        Color(0xFF3E5B66) to Color(0xFFC8FF2E),
        Color(0xFF422830) to Color(0xFFFFD84D),
        Color(0xFF2B2D42) to Color(0xFFA7F3D0),
        Color(0xFF3C2A4D) to Color(0xFFFF9DE2),
        Color(0xFF1F3A3D) to Color(0xFFCCFF00),
        Color(0xFF4A2525) to Color(0xFFFDE68A)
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

private fun bounzeFormatTrackCodec(raw: Any?): String {
    val text = raw?.toString()?.uppercase()?.trim().orEmpty()
    return when {
        text.contains("FLAC") -> "FLAC"
        text.contains("ALAC") -> "ALAC"
        text.contains("WAV") -> "WAV"
        text.contains("DSD") || text.contains("DSF") || text.contains("DFF") -> "DSD"
        text.contains("OPUS") -> "OPUS"
        text.contains("AAC") || text.contains("M4A") -> "AAC"
        text.contains("MP3") || text.contains("MPEG") -> "MP3"
        text.contains("OGG") || text.contains("VORBIS") -> "OGG"
        text.isNotBlank() && text.length <= 8 -> text
        else -> "AUDIO"
    }
}

private fun bounzeExtractTelemetryParts(track: TrackEntity?): Triple<List<String>, Boolean, Boolean> {
    val codec = bounzeFormatTrackCodec(track?.codec)
    val rawRate = (track?.sampleRateHz as? Number)?.toInt() ?: 44100
    val rateKhz = if (rawRate > 1000) rawRate / 1000f else rawRate.toFloat()
    val depth = (track?.bitDepth as? Number)?.toInt() ?: 16
    val rawBr = (track?.bitrateKbps as? Number)?.toInt() ?: 0
    val brKbps = if (rawBr > 10_000) rawBr / 1000 else rawBr
    val isLossless = codec in setOf("FLAC", "ALAC", "WAV", "DSD")
    val isHiRes = isLossless && (rawRate > 48000 || depth > 16)
    val parts = buildList {
        add(codec)
        if (depth > 0) add("$depth-bit")
        if (rateKhz > 0f) add(String.format("%.1f kHz", rateKhz))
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
private fun BounzeMusicNoteVector(color: Color) {
    Canvas(modifier = Modifier.size(15.dp)) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.11f
        drawCircle(color, w * 0.15f, Offset(w * 0.25f, h * 0.76f))
        drawCircle(color, w * 0.15f, Offset(w * 0.72f, h * 0.68f))
        drawLine(color, Offset(w * 0.36f, h * 0.74f), Offset(w * 0.36f, h * 0.22f), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.83f, h * 0.66f), Offset(w * 0.83f, h * 0.16f), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.36f, h * 0.22f), Offset(w * 0.83f, h * 0.16f), stroke * 1.25f, StrokeCap.Round)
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
        red = (baseWash.red * 0.42f).coerceIn(0.06f, 0.24f),
        green = (baseWash.green * 0.42f).coerceIn(0.06f, 0.24f),
        blue = (baseWash.blue * 0.42f).coerceIn(0.07f, 0.26f),
        alpha = 1f
    )
    val fgPrimary = remember(deepWash) { bounzeReadableOn(deepWash) }
    val fgMuted = fgPrimary.copy(alpha = 0.74f)
    val (telemetryParts, isLossless, isHiRes) = remember(track) { bounzeExtractTelemetryParts(track) }

    var pressing by remember { mutableStateOf(BounzeVinylPressingMode.PICTURE) }
    var discAngle by remember { mutableStateOf(0f) }

    LaunchedEffect(isPlaying, playbackSpeed, reducedMotion) {
        var lastNs = 0L
        while (isPlaying && !reducedMotion) {
            withFrameNanos { nowNs ->
                if (lastNs != 0L) {
                    val dt = (nowNs - lastNs) / 1_000_000_000f
                    discAngle = (discAngle + dt * 28f * playbackSpeed.coerceIn(0.5f, 2f)) % 360f
                }
                lastNs = nowNs
            }
        }
    }

    val tonearmAngle by animateFloatAsState(
        targetValue = if (isPlaying) 15f + (progressFraction.coerceIn(0f, 1f) * 13f) else 1.5f,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = 210f),
        label = "bounze_oversized_tonearm"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(baseWash.copy(alpha = 0.65f), deepWash, Color(0xFF141114))
                )
            )
            .border(2.5.dp, Color(0xFF111114), RoundedCornerShape(22.dp))
    ) {
        val discDiameter = maxWidth * 1.36f

        Box(
            modifier = Modifier
                .size(discDiameter)
                .offset(x = -(discDiameter * 0.34f), y = -(discDiameter * 0.13f))
                .clickable {
                    val all = BounzeVinylPressingMode.values()
                    pressing = all[(pressing.ordinal + 1) % all.size]
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset(x = 5.dp, y = 7.dp)
                    .clip(CircleShape)
                    .background(Color(0xCC0D0D10))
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
                        BounzeVinylPressingMode.SHIMMER -> drawCircle(Color(0xA60E0E12), r, c)
                        BounzeVinylPressingMode.METALLIC -> drawCircle(
                            brush = Brush.sweepGradient(
                                listOf(Color(0x66222228), Color(0x44FFFFFF), Color(0x6616161B), Color(0x44FFFFFF), Color(0x66222228)),
                                center = c
                            ),
                            radius = r,
                            center = c
                        )
                        BounzeVinylPressingMode.GLITTER -> {
                            drawCircle(Color(0x55121218), r, c)
                            for (i in 0 until 40) {
                                val a = (i * 137.5f) * (PI / 180.0)
                                val d = r * (0.28f + (i % 10) * 0.066f)
                                drawCircle(
                                    Color.White.copy(alpha = 0.36f),
                                    2.2f,
                                    Offset(c.x + (d * cos(a)).toFloat(), c.y + (d * sin(a)).toFloat())
                                )
                            }
                        }
                        BounzeVinylPressingMode.PINWHEEL -> {
                            for (sector in 0 until 8 step 2) {
                                drawArc(accentRaw.copy(alpha = 0.26f), sector * 45f, 45f, true, Offset.Zero, size)
                            }
                        }
                        BounzeVinylPressingMode.TRICOLOR -> {
                            drawArc(accentRaw.copy(alpha = 0.26f), 0f, 120f, true, Offset.Zero, size)
                            drawArc(Color.White.copy(alpha = 0.16f), 120f, 120f, true, Offset.Zero, size)
                            drawArc(Color.Black.copy(alpha = 0.34f), 240f, 120f, true, Offset.Zero, size)
                        }
                        BounzeVinylPressingMode.PICTURE -> Unit
                    }

                    for (i in 1..26) {
                        val frac = 0.30f + (i / 26f) * 0.67f
                        drawCircle(
                            color = if (i % 3 == 0) Color.White.copy(alpha = 0.11f) else Color.Black.copy(alpha = 0.24f),
                            radius = r * frac,
                            center = c,
                            style = Stroke(width = 1.2f)
                        )
                    }

                    drawCircle(
                        brush = Brush.sweepGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.16f), Color.Transparent, Color.White.copy(alpha = 0.11f), Color.Transparent),
                            center = c
                        ),
                        radius = r,
                        center = c
                    )
                    drawCircle(Color.Black.copy(alpha = 0.58f), r * 0.992f, c, style = Stroke(width = 7f))
                    drawCircle(Color(0xFF151519), r * 0.078f, c)
                    drawCircle(Color(0xFFECEAE4), r * 0.026f, c)
                }
            }
        }

        Canvas(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 10.dp, end = 6.dp)
                .width(126.dp)
                .height(290.dp)
        ) {
            val pivot = Offset(size.width * 0.72f, size.height * 0.14f)

            drawRoundRect(
                color = Color(0xCC121216),
                topLeft = Offset(pivot.x - 34f, pivot.y - 38f),
                size = Size(68f, 112f),
                cornerRadius = CornerRadius(34f, 34f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFF5F5F8), Color(0xFFB4B6BE), Color(0xFF565963)),
                    center = pivot,
                    radius = 28f
                ),
                radius = 26f,
                center = pivot
            )
            drawCircle(Color(0xFF282A30), 8f, pivot)

            rotate(degrees = tonearmAngle, pivot = pivot) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFFB5B8C0), Color(0xFFF7F7FA), Color(0xFF838792))),
                    topLeft = Offset(pivot.x - 10f, pivot.y - 44f),
                    size = Size(26f, 34f),
                    cornerRadius = CornerRadius(7f, 7f)
                )

                val elbow = Offset(pivot.x - 8f, size.height * 0.72f)
                val tip = Offset(pivot.x - 40f, size.height * 0.87f)

                val shadowPath = Path().apply {
                    moveTo(pivot.x + 5f, pivot.y + 7f)
                    lineTo(elbow.x + 5f, elbow.y + 7f)
                    lineTo(tip.x + 5f, tip.y + 7f)
                }
                drawPath(shadowPath, Color.Black.copy(alpha = 0.42f), style = Stroke(width = 14f, cap = StrokeCap.Round, join = StrokeJoin.Round))

                val armPath = Path().apply {
                    moveTo(pivot.x, pivot.y)
                    lineTo(elbow.x, elbow.y)
                    lineTo(tip.x, tip.y)
                }
                drawPath(
                    path = armPath,
                    brush = Brush.horizontalGradient(listOf(Color(0xFFD0D3DA), Color(0xFFFFFFFF), Color(0xFF9EA2AD))),
                    style = Stroke(width = 10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                val head = Path().apply {
                    moveTo(elbow.x - 12f, elbow.y + 20f)
                    lineTo(tip.x + 7f, tip.y - 16f)
                    lineTo(tip.x - 10f, tip.y + 16f)
                    lineTo(tip.x - 32f, tip.y + 6f)
                    close()
                }
                drawPath(head, Color(0xFF17171B))
                drawPath(head, Color(0xFF3E404A), style = Stroke(width = 2.2f, join = StrokeJoin.Round))
                drawCircle(Color(0xFFEAECEF), 2.8f, Offset(tip.x - 5f, tip.y - 1f))
                drawCircle(Color(0xFFEAECEF), 2.8f, Offset(tip.x - 14f, tip.y + 4f))

                val hook = Path().apply {
                    moveTo(tip.x - 20f, tip.y + 10f)
                    quadraticTo(tip.x - 38f, tip.y + 14f, tip.x - 44f, tip.y + 29f)
                }
                drawPath(hook, Color(0xFFE4E6EB), style = Stroke(width = 4f, cap = StrokeCap.Round))
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(Color.Transparent, deepWash.copy(alpha = 0.92f), Color(0xF0141114)))
                )
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onTapOpenLyrics)
                    .padding(vertical = 3.dp)
            ) {
                BounzeMusicNoteVector(fgPrimary.copy(alpha = 0.88f))
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = activeLyricLine.ifBlank { "Just the groove for now" },
                    color = fgPrimary.copy(alpha = 0.88f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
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
                            color = fgMuted,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium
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
                            fontWeight = FontWeight.Bold
                        )
                    }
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
    val albumText = (track?.album)?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val (baseWash, accentRaw) = remember(titleText, artistText) {
        bounzeSeedPalette("$titleText|$artistText")
    }
    val deepWash = Color(
        red = (baseWash.red * 0.56f).coerceIn(0.10f, 0.34f),
        green = (baseWash.green * 0.56f).coerceIn(0.10f, 0.36f),
        blue = (baseWash.blue * 0.56f).coerceIn(0.12f, 0.38f),
        alpha = 1f
    )
    val fgPrimary = remember(deepWash) { bounzeReadableOn(deepWash) }
    val (telemetryParts, isLossless, isHiRes) = remember(track) { bounzeExtractTelemetryParts(track) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(22.dp))
            .background(deepWash)
            .border(2.5.dp, Color(0xFF111114), RoundedCornerShape(22.dp))
    ) {
        val artHeight = maxHeight * 0.72f

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(artHeight)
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
                            0.52f to Color.Transparent,
                            0.82f to baseWash.copy(alpha = 0.72f),
                            1.0f to deepWash
                        )
                    )
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.58f to Color.Transparent,
                        0.84f to deepWash.copy(alpha = 0.88f),
                        1.0f to Color(0xFF171A1E)
                    )
                )
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                telemetryParts.take(4).forEachIndexed { idx, item ->
                    if (idx > 0) {
                        Spacer(modifier = Modifier.width(6.dp))
                        BounzeSmallDot(fgPrimary.copy(alpha = 0.75f))
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = item,
                        color = fgPrimary.copy(alpha = 0.88f),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium,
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
                        color = fgPrimary.copy(alpha = 0.92f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = titleText,
                    color = accentRaw,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (artistText.isNotBlank()) {
                    Text(
                        text = if (albumText.isNotBlank()) "$artistText" else artistText,
                        color = accentRaw.copy(alpha = 0.85f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = activeLyricLine.ifBlank { "Just the groove for now" },
                color = fgPrimary.copy(alpha = 0.90f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onTapOpenLyrics)
                    .padding(vertical = 2.dp)
            )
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
    ) {
        val arcHeight = maxHeight * 0.56f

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
                color = fgPrimary.copy(alpha = 0.82f),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 10.dp, bottom = 2.dp)
            )
            Text(
                text = bounzeFormatTime(durationMs),
                color = fgPrimary.copy(alpha = 0.82f),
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
                .clickable(onClick = onTapOpenLyrics)
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Text(
                text = activeLyricLine.ifBlank { "Just the groove for now" },
                color = fgPrimary,
                fontSize = 20.sp,
                lineHeight = 27.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = titleText,
                color = fgPrimary.copy(alpha = 0.92f),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (artistText.isNotBlank()) {
                Text(
                    text = artistText,
                    color = fgPrimary.copy(alpha = 0.68f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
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
    envelope: SkinAudioEnvelope,
    reducedMotion: Boolean,
    activeLyricLine: String = "",
    onTogglePlay: () -> Unit,
    onSpeedChange: (Float) -> Unit
) {
    val playFrac = (positionMs.toFloat() / durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        BounzeOversizedVinylDeckStage(
            track = track,
            isPlaying = isPlaying,
            progressFraction = playFrac,
            activeLyricLine = activeLyricLine,
            playbackSpeed = playbackSpeed,
            reducedMotion = reducedMotion,
            onTapOpenLyrics = onTogglePlay,
            modifier = Modifier
                .fillMaxWidth()
                .height(355.dp)
        )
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
