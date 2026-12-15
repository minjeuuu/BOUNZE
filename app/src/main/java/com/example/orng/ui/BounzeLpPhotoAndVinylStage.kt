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
import androidx.compose.runtime.produceState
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
    PICTURE("Picture"),
    SHIMMER("Shimmer"),
    METALLIC("Metallic"),
    GLITTER("Glitter"),
    PINWHEEL("Pinwheel"),
    TRICOLOR("Tricolor")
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
        red = (baseWash.red * 0.42f).coerceIn(0.06f, 0.20f),
        green = (baseWash.green * 0.42f).coerceIn(0.06f, 0.20f),
        blue = (baseWash.blue * 0.44f).coerceIn(0.07f, 0.23f),
        alpha = 1f
    )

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
        targetValue = if (isPlaying) 19f + (progressFraction.coerceIn(0f, 1f) * 14f) else 3f,
        animationSpec = spring(dampingRatio = 0.74f, stiffness = 200f),
        label = "bounze_picture_disc_tonearm"
    )

    // Neo-brutalist offset shadow frame housing the full-bleed vinyl turntable deck
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(end = 3.dp, bottom = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset(x = 3.5.dp, y = 3.5.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF0E0F14))
        )
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.radialGradient(
                        colors = listOf(baseWash.copy(alpha = 0.88f), deepWash, Color(0xFF0F1015))
                    )
                )
                .border(2.5.dp, Color(0xFF111114), RoundedCornerShape(22.dp))
        ) {
            val discDiameter = maxWidth * 1.24f

            // Spinning 180g Picture-Disc LP anchored upper-left
            Box(
                modifier = Modifier
                    .size(discDiameter)
                    .offset(x = -(discDiameter * 0.28f), y = -(discDiameter * 0.08f))
                    .clickable {
                        val all = BounzeVinylPressingMode.values()
                        pressing = all[(pressing.ordinal + 1) % all.size]
                    }
            ) {
                // Deep turntable platter cast shadow
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = 8.dp, y = 10.dp)
                        .clip(CircleShape)
                        .background(Color(0xD8050609))
                )

                // Brushed aluminum platter rim peeking subtly behind 180g disc
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = 1.5.dp, y = 2.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF282B34))
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = discAngle }
                        .clip(CircleShape)
                        .background(Color(0xFF0D0E12))
                        .border(2.5.dp, Color(0xFF0A0B0E), CircleShape)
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
                            BounzeVinylPressingMode.SHIMMER -> drawCircle(Color(0x880D0D12), r, c)
                            BounzeVinylPressingMode.METALLIC -> drawCircle(
                                brush = Brush.sweepGradient(
                                    listOf(Color(0x50222228), Color(0x42FFFFFF), Color(0x5016161B), Color(0x42FFFFFF), Color(0x50222228)),
                                    center = c
                                ),
                                radius = r,
                                center = c
                            )
                            BounzeVinylPressingMode.GLITTER -> {
                                drawCircle(Color(0x40121218), r, c)
                                for (i in 0 until 48) {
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

                        // 42 high-density concentric micro-grooves + track-band lead-out rings
                        for (i in 1..42) {
                            val frac = 0.24f + (i / 42f) * 0.73f
                            val isBandGap = (i == 12 || i == 25 || i == 37)
                            drawCircle(
                                color = when {
                                    isBandGap -> Color.Black.copy(alpha = 0.34f)
                                    i % 3 == 0 -> Color.White.copy(alpha = 0.11f)
                                    else -> Color.Black.copy(alpha = 0.20f)
                                },
                                radius = r * frac,
                                center = c,
                                style = Stroke(width = if (isBandGap) 2.2f else 1.0f)
                            )
                        }

                        // Dual-lobe studio lacquer specular light catch
                        drawCircle(
                            brush = Brush.sweepGradient(
                                0.00f to Color.Transparent,
                                0.10f to Color.White.copy(alpha = 0.22f),
                                0.19f to Color.Transparent,
                                0.50f to Color.Transparent,
                                0.60f to Color.White.copy(alpha = 0.15f),
                                0.69f to Color.Transparent,
                                1.00f to Color.Transparent,
                                center = c
                            ),
                            radius = r * 0.98f,
                            center = c
                        )
                        // Thick 180g beveled outer vinyl edge & machined metal spindle
                        drawCircle(Color(0xDD090A0D), r * 0.990f, c, style = Stroke(width = 9f))
                        drawCircle(Color.White.copy(alpha = 0.16f), r * 0.976f, c, style = Stroke(width = 1.4f))
                        drawCircle(Color(0xFF14151A), r * 0.086f, c)
                        drawCircle(Color(0xFFB5BAC6), r * 0.036f, c)
                        drawCircle(Color(0xFF1A1C22), r * 0.017f, c)
                    }
                }
            }

            // Realistic Brushed-Aluminum & Chrome Turntable Tonearm Assembly (right edge)
            Canvas(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .fillMaxSize()
            ) {
                val pivot = Offset(size.width * 0.875f, size.height * 0.165f)
                val unit = (size.minDimension / 340f).coerceIn(0.8f, 1.55f)

                // 1. Matte-black pill gimbal plinth base + cast drop shadow
                drawRoundRect(
                    color = Color(0x66000000),
                    topLeft = Offset(pivot.x - 32f * unit + 5f, pivot.y - 38f * unit + 7f),
                    size = Size(64f * unit, 114f * unit),
                    cornerRadius = CornerRadius(32f * unit, 32f * unit)
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF20222A), Color(0xFF101116))),
                    topLeft = Offset(pivot.x - 32f * unit, pivot.y - 38f * unit),
                    size = Size(64f * unit, 114f * unit),
                    cornerRadius = CornerRadius(32f * unit, 32f * unit)
                )
                drawRoundRect(
                    color = Color(0x38FFFFFF),
                    topLeft = Offset(pivot.x - 32f * unit, pivot.y - 38f * unit),
                    size = Size(64f * unit, 114f * unit),
                    cornerRadius = CornerRadius(32f * unit, 32f * unit),
                    style = Stroke(width = 1.8f * unit)
                )

                // Side metallic cueing lift lever with white tip
                val leverStart = Offset(pivot.x + 14f * unit, pivot.y + 26f * unit)
                val leverEnd = Offset(pivot.x + 34f * unit, pivot.y + 42f * unit)
                drawLine(Color(0xFFD5DAE4), leverStart, leverEnd, strokeWidth = 3.2f * unit, cap = StrokeCap.Round)
                drawCircle(Color(0xFFF6F7FA), 4.2f * unit, leverEnd)

                // 2. Concentric machined brushed-aluminum gimbal collar & bearing housing
                drawCircle(Color(0x55000000), 27f * unit, Offset(pivot.x + 2f, pivot.y + 3f))
                drawCircle(
                    brush = Brush.sweepGradient(
                        listOf(Color(0xFFE7EBF2), Color(0xFF7B818E), Color(0xFFF8F9FC), Color(0xFF5D626E), Color(0xFFE7EBF2)),
                        center = pivot
                    ),
                    radius = 25.5f * unit,
                    center = pivot
                )
                drawCircle(Color(0xFF1A1C22), 20f * unit, pivot)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFF3F5F8), Color(0xFFB1B6C2), Color(0xFF555A66)),
                        center = Offset(pivot.x - 4f * unit, pivot.y - 4f * unit),
                        radius = 22f * unit
                    ),
                    radius = 17.5f * unit,
                    center = pivot
                )

                rotate(degrees = tonearmAngle, pivot = pivot) {
                    // 3. Machined brushed-aluminum gimbal bridge block over pivot
                    val blockRectTop = Offset(pivot.x - 14f * unit, pivot.y - 16f * unit)
                    val blockSize = Size(30f * unit, 32f * unit)
                    drawRoundRect(
                        color = Color(0x50000000),
                        topLeft = Offset(blockRectTop.x + 3f, blockRectTop.y + 4f),
                        size = blockSize,
                        cornerRadius = CornerRadius(10f * unit, 10f * unit)
                    )
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            listOf(Color(0xFFA7ADB9), Color(0xFFF7F8FB), Color(0xFFD0D5DF), Color(0xFF888E9B))
                        ),
                        topLeft = blockRectTop,
                        size = blockSize,
                        cornerRadius = CornerRadius(10f * unit, 10f * unit)
                    )
                    drawRoundRect(
                        color = Color(0xFF1A1C22),
                        topLeft = blockRectTop,
                        size = blockSize,
                        cornerRadius = CornerRadius(10f * unit, 10f * unit),
                        style = Stroke(width = 1.6f * unit)
                    )
                    // Dual recessed gimbal pivot screws
                    drawCircle(Color(0xFF2B2F39), 3.6f * unit, Offset(pivot.x + 2f * unit, pivot.y - 5.5f * unit))
                    drawCircle(Color(0xFF8C92A0), 2.2f * unit, Offset(pivot.x + 2f * unit, pivot.y + 6.5f * unit))

                    // 4. Knurled cylindrical metallic counterweight behind pivot
                    val cwTop = Offset(pivot.x - 11f * unit, pivot.y - 49f * unit)
                    val cwSize = Size(22f * unit, 31f * unit)
                    drawRoundRect(
                        color = Color(0x55000000),
                        topLeft = Offset(cwTop.x + 3f, cwTop.y + 4f),
                        size = cwSize,
                        cornerRadius = CornerRadius(6f * unit, 6f * unit)
                    )
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            listOf(Color(0xFF8A909D), Color(0xFFF6F7FA), Color(0xFFCFD4DE), Color(0xFF676C78))
                        ),
                        topLeft = cwTop,
                        size = cwSize,
                        cornerRadius = CornerRadius(6f * unit, 6f * unit)
                    )
                    // Counterweight tracking-force scale ring & cap
                    drawLine(
                        color = Color(0xFF252832),
                        start = Offset(cwTop.x + 1f, cwTop.y + 8f * unit),
                        end = Offset(cwTop.x + cwSize.width - 1f, cwTop.y + 8f * unit),
                        strokeWidth = 2.4f * unit
                    )
                    drawLine(
                        color = Color(0xFF252832),
                        start = Offset(cwTop.x + 1f, cwTop.y + 23f * unit),
                        end = Offset(cwTop.x + cwSize.width - 1f, cwTop.y + 23f * unit),
                        strokeWidth = 2.2f * unit
                    )

                    // 5. Realistic S-Curved Polished Chrome Tonearm Tube + Cast Shadow on Vinyl
                    val armStart = Offset(pivot.x + 1f * unit, pivot.y + 14f * unit)
                    val elbow = Offset(pivot.x - size.width * 0.032f, size.height * 0.625f)
                    val neck = Offset(pivot.x - size.width * 0.088f, size.height * 0.705f)
                    val tip = Offset(pivot.x - size.width * 0.145f, size.height * 0.765f)

                    val shadowPath = Path().apply {
                        moveTo(armStart.x + 8f * unit, armStart.y + 9f * unit)
                        lineTo(elbow.x + 8f * unit, elbow.y + 9f * unit)
                        quadraticTo(neck.x + 8f * unit, neck.y + 9f * unit, tip.x + 8f * unit, tip.y + 9f * unit)
                    }
                    drawPath(
                        shadowPath,
                        Color.Black.copy(alpha = 0.42f),
                        style = Stroke(width = 12f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    val armPath = Path().apply {
                        moveTo(armStart.x, armStart.y)
                        lineTo(elbow.x, elbow.y)
                        quadraticTo(neck.x, neck.y, tip.x, tip.y)
                    }
                    // Dark crisp edge contour
                    drawPath(
                        armPath,
                        Color(0xFF14161B),
                        style = Stroke(width = 11.2f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    // Brushed chrome tube body
                    drawPath(
                        armPath,
                        brush = Brush.horizontalGradient(
                            listOf(Color(0xFF9EA4B0), Color(0xFFFFFFFF), Color(0xFFC8CDD8), Color(0xFF7B818E))
                        ),
                        style = Stroke(width = 8.4f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    // Razor-thin specular chrome highlight ridge
                    val specPath = Path().apply {
                        moveTo(armStart.x - 1.4f * unit, armStart.y)
                        lineTo(elbow.x - 1.4f * unit, elbow.y)
                        quadraticTo(neck.x - 1.4f * unit, neck.y, tip.x - 1.4f * unit, tip.y)
                    }
                    drawPath(
                        specPath,
                        Color.White.copy(alpha = 0.85f),
                        style = Stroke(width = 2.0f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    // 6. Machined silver locking collar nut at headshell junction
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0xFFFFFFFF), Color(0xFF8C92A0)), center = neck, radius = 9f * unit),
                        radius = 7.2f * unit,
                        center = neck
                    )
                    drawCircle(Color(0xFF181A20), 7.2f * unit, neck, style = Stroke(width = 1.6f * unit))

                    // 7. Angled Matte-Black Headshell + Dual Silver Screws + Curved Finger Lift + Stylus Tip
                    val head = Path().apply {
                        moveTo(neck.x - 5f * unit, neck.y - 6f * unit)
                        lineTo(neck.x + 11f * unit, neck.y + 6f * unit)
                        lineTo(tip.x + 3f * unit, tip.y + 20f * unit)
                        lineTo(tip.x - 17f * unit, tip.y + 10f * unit)
                        close()
                    }
                    drawPath(head, Color(0xFF121318))
                    drawPath(head, Color(0xFF474C5A), style = Stroke(width = 1.8f * unit, join = StrokeJoin.Round))

                    // Dual silver cartridge mounting screws
                    drawCircle(Color(0xFFEFF2F7), 2.5f * unit, Offset(tip.x - 1f * unit, tip.y + 4f * unit))
                    drawCircle(Color(0xFFEFF2F7), 2.5f * unit, Offset(tip.x - 9f * unit, tip.y + 0f * unit))

                    // Curved chrome finger-lift hook
                    val hook = Path().apply {
                        moveTo(tip.x - 13f * unit, tip.y + 10f * unit)
                        quadraticTo(tip.x - 27f * unit, tip.y + 13f * unit, tip.x - 32f * unit, tip.y + 26f * unit)
                    }
                    drawPath(hook, Color(0xFFE6E9F0), style = Stroke(width = 3.2f * unit, cap = StrokeCap.Round))

                    // Crisp stylus needle tip touching the groove
                    drawCircle(Color(0xFFF8FAFC), 2.8f * unit, Offset(tip.x - 6f * unit, tip.y + 17f * unit))
                }
            }

            // Crisp Neo-Brutalist Pressing Selector Pill (clean geometric sans-serif, zero monospace!)
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 2.dp, y = 2.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0A0B0E))
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xE614151B))
                        .border(1.8.dp, Color(0xFFFAF9F6).copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        .clickable {
                            val all = BounzeVinylPressingMode.values()
                            pressing = all[(pressing.ordinal + 1) % all.size]
                        }
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = pressing.shortLabel,
                        color = accentRaw,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.2.sp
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
    val (baseWash, _) = remember(titleText, artistText) {
        bounzeSeedPalette("$titleText|$artistText")
    }
    val deepWash = Color(
        red = (baseWash.red * 0.48f).coerceIn(0.08f, 0.28f),
        green = (baseWash.green * 0.48f).coerceIn(0.08f, 0.28f),
        blue = (baseWash.blue * 0.50f).coerceIn(0.10f, 0.30f),
        alpha = 1f
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(end = 3.dp, bottom = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset(x = 3.5.dp, y = 3.5.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF0E0F14))
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(22.dp))
                .background(deepWash)
                .border(2.5.dp, Color(0xFF111114), RoundedCornerShape(22.dp))
                .clickable(onClick = onTapOpenLyrics)
        ) {
            val animatedCoverUrl by produceState(
                initialValue = "",
                key1 = track?.id,
                key2 = track?.artist,
                key3 = track?.album
            ) {
                value = if (track != null) {
                    runCatching {
                        com.example.orng.online.BounzeRichMetadataAndArtEngine.fetchTrackAnimatedCoverUrl(
                            artistName = track.artist,
                            albumTitle = track.album,
                            trackTitle = track.title
                        )
                    }.getOrDefault("")
                } else ""
            }
            BounzeStageCoverArt(
                model = coverModel,
                fallbackColor = baseWash,
                modifier = Modifier.fillMaxSize()
            )
            if (animatedCoverUrl.startsWith("http")) {
                BounzeAnimatedCanvasPlayer(
                    hlsUrl = animatedCoverUrl,
                    isPlaying = isPlaying,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.72f to Color.Transparent,
                            1.0f to deepWash.copy(alpha = 0.58f)
                        )
                    )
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
                val arcMotionUrl by produceState(initialValue = "", key1 = track?.id, key2 = track?.artist, key3 = track?.album) {
            value = if (track != null) runCatching {
                com.example.orng.online.BounzeRichMetadataAndArtEngine.fetchTrackAnimatedCoverUrl(track.artist, track.album, track.title)
            }.getOrDefault("") else ""
        }
        BounzeStageCoverArt(
                    model = coverModel,
                    fallbackColor = baseWash,
                    modifier = Modifier.fillMaxSize()
                )
        if (arcMotionUrl.startsWith("http")) {
            BounzeAnimatedCanvasPlayer(
                hlsUrl = arcMotionUrl,
                isPlaying = isPlaying,
                modifier = Modifier.fillMaxSize()
            )
        }
            }
            Text(
                text = bounzeFormatTime(positionMs),
                color = fgPrimary.copy(alpha = 0.85f),
                fontSize = 11.sp,
                fontFamily = FontFamily.SansSerif,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 10.dp, bottom = 2.dp)
            )
            Text(
                text = bounzeFormatTime(durationMs),
                color = fgPrimary.copy(alpha = 0.85f),
                fontSize = 11.sp,
                fontFamily = FontFamily.SansSerif,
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
                    fontFamily = FontFamily.SansSerif,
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
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
