package com.example.orng.ui

import coil.compose.AsyncImage
import com.example.orng.data.TrackEntity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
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
import androidx.compose.runtime.Immutable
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

@Immutable
data class BounzeStageAtmosphere(
    val deepWash: Color,
    val midWash: Color,
    val softGlow: Color,
    val accent: Color
)

object BounzeArtColorExtractor {

    private val cache = ConcurrentHashMap<String, BounzeStageAtmosphere>()

    fun fallbackPalette(seedText: String): BounzeStageAtmosphere {
        val presets = listOf(
            BounzeStageAtmosphere(Color(0xFF0E1821), Color(0xFF1E3446), Color(0xFF2E526D), Color(0xFFC8FF2E)),
            BounzeStageAtmosphere(Color(0xFF1A1016), Color(0xFF361D29), Color(0xFF542D3F), Color(0xFFFFD84D)),
            BounzeStageAtmosphere(Color(0xFF101322), Color(0xFF202744), Color(0xFF333F69), Color(0xFF7AF298)),
            BounzeStageAtmosphere(Color(0xFF181020), Color(0xFF311F42), Color(0xFF4B3063), Color(0xFFFF9DE2)),
            BounzeStageAtmosphere(Color(0xFF0C191A), Color(0xFF183436), Color(0xFF285357), Color(0xFFCCFF00)),
            BounzeStageAtmosphere(Color(0xFF1D1111), Color(0xFF3B2020), Color(0xFF5A3131), Color(0xFFFDE68A))
        )
        return presets[abs(seedText.hashCode()) % presets.size]
    }

    suspend fun extractOrFallback(
        context: Context,
        coverModel: Any?,
        seedText: String
    ): BounzeStageAtmosphere {
        val key = coverModel?.toString()?.trim().orEmpty()
        if (key.isBlank()) return fallbackPalette(seedText)
        cache[key]?.let { return it }

        val extracted = withContext(Dispatchers.IO) {
            runCatching {
                val bmp = decodeTinyBitmap(context, key) ?: return@runCatching null
                try {
                    computeAtmosphereFromBitmap(bmp, seedText)
                } finally {
                    bmp.recycle()
                }
            }.getOrNull()
        }

        val result = extracted ?: fallbackPalette(seedText)
        if (cache.size > 120) {
            cache.keys.take(30).forEach { cache.remove(it) }
        }
        cache[key] = result
        return result
    }

    private fun decodeTinyBitmap(context: Context, modelStr: String): Bitmap? {
        val opts = BitmapFactory.Options().apply {
            inSampleSize = 8
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return when {
            modelStr.startsWith("http://") || modelStr.startsWith("https://") -> {
                var conn: HttpURLConnection? = null
                try {
                    conn = (URL(modelStr).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 4500
                        readTimeout = 5000
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "Bounze/1.2 (Android)")
                    }
                    if (conn.responseCode in 200..299) {
                        conn.inputStream.use { BitmapFactory.decodeStream(it, null, opts) }
                    } else null
                } catch (_: Exception) {
                    null
                } finally {
                    conn?.disconnect()
                }
            }
            modelStr.startsWith("content://") -> {
                context.contentResolver.openInputStream(Uri.parse(modelStr))?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                }
            }
            modelStr.startsWith("file://") -> {
                val path = Uri.parse(modelStr).path ?: return null
                if (File(path).exists()) BitmapFactory.decodeFile(path, opts) else null
            }
            File(modelStr).exists() -> BitmapFactory.decodeFile(modelStr, opts)
            else -> null
        }
    }

    private fun computeAtmosphereFromBitmap(bmp: Bitmap, seedText: String): BounzeStageAtmosphere {
        val w = bmp.width.coerceAtLeast(1)
        val h = bmp.height.coerceAtLeast(1)
        val stepX = (w / 14).coerceAtLeast(1)
        val stepY = (h / 14).coerceAtLeast(1)

        var sumR = 0L
        var sumG = 0L
        var sumB = 0L
        var count = 0L

        var bestSatScore = -1f
        var bestR = 200
        var bestG = 255
        var bestB = 46

        val hsv = FloatArray(3)
        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val px = bmp.getPixel(x, y)
                val r = android.graphics.Color.red(px)
                val g = android.graphics.Color.green(px)
                val b = android.graphics.Color.blue(px)
                sumR += r
                sumG += g
                sumB += b
                count++

                android.graphics.Color.RGBToHSV(r, g, b, hsv)
                val sat = hsv[1]
                val value = hsv[2]
                if (value in 0.28f..0.96f && sat > 0.22f) {
                    val score = sat * (1f - abs(value - 0.68f))
                    if (score > bestSatScore) {
                        bestSatScore = score
                        bestR = r
                        bestG = g
                        bestB = b
                    }
                }
                x += stepX
            }
            y += stepY
        }

        if (count == 0L) return fallbackPalette(seedText)
        val avgR = (sumR / count).toInt()
        val avgG = (sumG / count).toInt()
        val avgB = (sumB / count).toInt()

        val baseHsv = FloatArray(3)
        android.graphics.Color.RGBToHSV(
            if (bestSatScore > 0.20f) (avgR * 0.55f + bestR * 0.45f).toInt() else avgR,
            if (bestSatScore > 0.20f) (avgG * 0.55f + bestG * 0.45f).toInt() else avgG,
            if (bestSatScore > 0.20f) (avgB * 0.55f + bestB * 0.45f).toInt() else avgB,
            baseHsv
        )

        val deepRgb = android.graphics.Color.HSVToColor(
            floatArrayOf(baseHsv[0], (baseHsv[1] * 0.72f).coerceIn(0.14f, 0.62f), 0.12f)
        )
        val midRgb = android.graphics.Color.HSVToColor(
            floatArrayOf(baseHsv[0], (baseHsv[1] * 0.78f).coerceIn(0.16f, 0.68f), 0.24f)
        )
        val glowRgb = android.graphics.Color.HSVToColor(
            floatArrayOf(baseHsv[0], (baseHsv[1] * 0.80f).coerceIn(0.18f, 0.72f), 0.38f)
        )

        val accentHsv = FloatArray(3)
        android.graphics.Color.RGBToHSV(bestR, bestG, bestB, accentHsv)
        val accentColor = if (bestSatScore > 0.18f) {
            Color(
                android.graphics.Color.HSVToColor(
                    floatArrayOf(accentHsv[0], accentHsv[1].coerceIn(0.45f, 0.88f), accentHsv[2].coerceIn(0.76f, 0.98f))
                )
            )
        } else {
            Color(0xFFC8FF2E)
        }

        return BounzeStageAtmosphere(
            deepWash = Color(deepRgb),
            midWash = Color(midRgb),
            softGlow = Color(glowRgb),
            accent = accentColor
        )
    }
}

@Composable
fun rememberBounzeStageAtmosphere(
    coverModel: Any?,
    seedText: String
): BounzeStageAtmosphere {
    val context = LocalContext.current
    val initial = remember(seedText) { BounzeArtColorExtractor.fallbackPalette(seedText) }
    val state by produceState(initialValue = initial, key1 = coverModel, key2 = seedText) {
        value = BounzeArtColorExtractor.extractOrFallback(context, coverModel, seedText)
    }
    return state
}

private enum class BounzeVinylPressingMode(val shortLabel: String) {
    PICTURE("PICTURE"),
    SHIMMER("SHIMMER"),
    METALLIC("METALLIC"),
    GLITTER("GLITTER"),
    PINWHEEL("PINWHEEL"),
    TRICOLOR("TRI-COLOR")
}

private fun bounzeReadableOn(bg: Color): Color {
    val lBg = bg.luminance()
    val darkC = (max(lBg, 0.01f) + 0.05f) / (min(lBg, 0.01f) + 0.05f)
    val lightC = (max(lBg, 0.96f) + 0.05f) / (min(lBg, 0.96f) + 0.05f)
    return if (lightC >= darkC) Color(0xFFFAF9F6) else Color(0xFF111114)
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
        else -> "AUDIO"
    }
}

private fun bounzeExtractTelemetryParts(track: TrackEntity?): Triple<List<String>, Boolean, Boolean> {
    val codec = bounzeResolveCodecLabel(track?.codec, track?.uriString)
    val rawRate = (track?.sampleRateHz as? Number)?.toInt() ?: 48000
    val rateKhz = if (rawRate > 1000) rawRate / 1000f else rawRate.toFloat()
    val depth = (track?.bitDepth as? Number)?.toInt() ?: 16
    val rawBr = (track?.bitrateKbps as? Number)?.toInt() ?: 0
    val brKbps = if (rawBr > 10_000) rawBr / 1000 else rawBr
    val isLossless = codec in setOf("FLAC", "ALAC", "WAV", "DSD")
    val isHiRes = isLossless && (rawRate > 48000 || depth > 16)
    val parts = buildList {
        add(codec)
        if (depth > 0 && (isLossless || depth >= 24)) add("$depth-bit")
        if (rateKhz > 0f) add(String.format(Locale.US, "%.1f kHz", rateKhz))
        if (brKbps > 0) add("$brKbps kbps")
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
    Canvas(modifier = Modifier.size(3.dp)) {
        drawCircle(color = color, radius = size.minDimension / 2f)
    }
}

@Composable
private fun BounzeWaveIcon(color: Color) {
    Canvas(modifier = Modifier.size(15.dp)) {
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
private fun BounzeAudiophileTelemetryStrip(
    parts: List<String>,
    isLossless: Boolean,
    isHiRes: Boolean,
    textColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        modifier = modifier
    ) {
        if (isLossless || isHiRes) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(accentColor.copy(alpha = 0.16f))
                    .border(1.dp, accentColor.copy(alpha = 0.42f), RoundedCornerShape(50))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                BounzeWaveIcon(accentColor)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (isHiRes) "Hi-Res" else "Lossless",
                    color = accentColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color(0x4D0A0B0F))
                .padding(horizontal = 10.dp, vertical = 3.dp)
        ) {
            parts.take(4).forEachIndexed { idx, item ->
                if (idx > 0) {
                    Spacer(modifier = Modifier.width(6.dp))
                    BounzeSmallDot(textColor.copy(alpha = 0.45f))
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = item,
                    color = textColor.copy(alpha = 0.86f),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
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
    reducedMotion: Boolean = false,
    edgeToEdge: Boolean = true
) {
    val titleText = (track?.title)?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = (track?.artist)?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, "$titleText|$artistText")
    val fgPrimary = remember(atmosphere.deepWash) { bounzeReadableOn(atmosphere.deepWash) }
    val (telemetryParts, isLossless, isHiRes) = remember(track) { bounzeExtractTelemetryParts(track) }

    var pressing by remember { mutableStateOf(BounzeVinylPressingMode.PICTURE) }
    var discAngle by remember { mutableStateOf(0f) }
    var angularVel by remember { mutableStateOf(if (isPlaying) 25f else 0f) }

    LaunchedEffect(isPlaying, playbackSpeed, reducedMotion) {
        if (reducedMotion) {
            angularVel = 0f
            return@LaunchedEffect
        }
        val targetVel = if (isPlaying) 25f * playbackSpeed.coerceIn(0.5f, 2.2f) else 0f
        var lastNs = 0L
        while (isPlaying || angularVel > 0.25f) {
            withFrameNanos { nowNs ->
                if (lastNs != 0L) {
                    val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    val ease = 1f - exp(-5.2f * dt)
                    angularVel += (targetVel - angularVel) * ease
                    discAngle = (discAngle + dt * angularVel) % 360f
                }
                lastNs = nowNs
            }
        }
        if (!isPlaying) angularVel = 0f
    }

    val clampedProgress = progressFraction.coerceIn(0f, 1f)
    val tonearmAngle by animateFloatAsState(
        targetValue = if (isPlaying) 19f + clampedProgress * 15.5f else 2f,
        animationSpec = spring(dampingRatio = 0.76f, stiffness = 175f),
        label = "bounze_picture_disc_tonearm"
    )

    val containerModifier = if (edgeToEdge) {
        modifier.fillMaxSize()
    } else {
        modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
    }

    BoxWithConstraints(
        modifier = containerModifier.background(
            Brush.verticalGradient(
                0.0f to atmosphere.midWash,
                0.55f to atmosphere.deepWash,
                1.0f to Color(0xFF0A0B0F)
            )
        )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(atmosphere.softGlow.copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(size.width * 0.28f, size.height * 0.44f),
                    radius = size.maxDimension * 0.72f
                ),
                radius = size.maxDimension * 0.72f,
                center = Offset(size.width * 0.28f, size.height * 0.44f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(atmosphere.accent.copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.18f),
                    radius = size.maxDimension * 0.45f
                ),
                radius = size.maxDimension * 0.45f,
                center = Offset(size.width * 0.88f, size.height * 0.18f)
            )
        }

        val discDiameter = minOf(maxWidth * 1.24f, maxHeight * 1.06f)
        val discOffsetX = -(discDiameter * 0.24f)
        val discOffsetY = (maxHeight - discDiameter) * 0.42f

        Box(
            modifier = Modifier
                .size(discDiameter)
                .offset(x = discOffsetX, y = discOffsetY)
                .clickable {
                    val all = BounzeVinylPressingMode.values()
                    pressing = all[(pressing.ordinal + 1) % all.size]
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xCC000000), Color(0x66000000), Color.Transparent),
                        center = Offset(size.width * 0.52f, size.height * 0.53f),
                        radius = r * 1.05f
                    ),
                    radius = r * 1.05f,
                    center = Offset(size.width * 0.52f, size.height * 0.53f)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = discAngle }
                    .clip(CircleShape)
                    .background(Color(0xFF0E0E12))
            ) {
                BounzeStageCoverArt(
                    model = coverModel,
                    fallbackColor = atmosphere.midWash,
                    modifier = Modifier.fillMaxSize()
                )

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.minDimension / 2f
                    val c = Offset(size.width / 2f, size.height / 2f)

                    when (pressing) {
                        BounzeVinylPressingMode.SHIMMER -> {
                            drawCircle(atmosphere.deepWash.copy(alpha = 0.52f), r, c)
                        }
                        BounzeVinylPressingMode.METALLIC -> {
                            drawCircle(
                                brush = Brush.sweepGradient(
                                    listOf(
                                        Color(0x521C1E26),
                                        Color(0x45FFFFFF),
                                        Color(0x52111218),
                                        Color(0x45FFFFFF),
                                        Color(0x521C1E26)
                                    ),
                                    center = c
                                ),
                                radius = r,
                                center = c
                            )
                        }
                        BounzeVinylPressingMode.GLITTER -> {
                            drawCircle(Color(0x360C0D12), r, c)
                            for (i in 0 until 64) {
                                val a = (i * 137.508f) * (PI / 180.0)
                                val d = r * (0.20f + ((i * 19) % 100) * 0.0076f)
                                drawCircle(
                                    color = if (i % 3 == 0) atmosphere.accent.copy(alpha = 0.48f) else Color.White.copy(alpha = 0.42f),
                                    radius = if (i % 4 == 0) 2.6f else 1.5f,
                                    center = Offset(c.x + (d * cos(a)).toFloat(), c.y + (d * sin(a)).toFloat())
                                )
                            }
                        }
                        BounzeVinylPressingMode.PINWHEEL -> {
                            for (sector in 0 until 12 step 2) {
                                drawArc(atmosphere.accent.copy(alpha = 0.22f), sector * 30f, 30f, true, Offset.Zero, size)
                            }
                        }
                        BounzeVinylPressingMode.TRICOLOR -> {
                            drawArc(atmosphere.accent.copy(alpha = 0.24f), 0f, 120f, true, Offset.Zero, size)
                            drawArc(Color.White.copy(alpha = 0.14f), 120f, 120f, true, Offset.Zero, size)
                            drawArc(Color.Black.copy(alpha = 0.30f), 240f, 120f, true, Offset.Zero, size)
                        }
                        BounzeVinylPressingMode.PICTURE -> Unit
                    }

                    for (i in 1..40) {
                        val frac = 0.22f + (i / 40f) * 0.75f
                        drawCircle(
                            color = if (i % 4 == 0) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.22f),
                            radius = r * frac,
                            center = c,
                            style = Stroke(width = 1.0f)
                        )
                    }
                    drawCircle(Color.Black.copy(alpha = 0.36f), r * 0.21f, c, style = Stroke(width = 3f))
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            ) {
                val r = size.minDimension / 2f
                val c = Offset(size.width / 2f, size.height / 2f)

                rotate(degrees = -28f, pivot = c) {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            0.00f to Color.Transparent,
                            0.08f to Color.White.copy(alpha = 0.18f),
                            0.16f to Color.Transparent,
                            0.50f to Color.Transparent,
                            0.58f to Color.White.copy(alpha = 0.15f),
                            0.66f to Color.Transparent,
                            1.00f to Color.Transparent
                        ),
                        radius = r,
                        center = c
                    )
                }

                drawCircle(Color.Black.copy(alpha = 0.56f), r * 0.992f, c, style = Stroke(width = 6f))
                drawCircle(Color.White.copy(alpha = 0.16f), r * 0.980f, c, style = Stroke(width = 1.4f))

                drawCircle(Color(0xFF101116), r * 0.084f, c)
                drawCircle(Color(0xFF2D303A), r * 0.072f, c, style = Stroke(width = 2.2f))
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFFFFFF), Color(0xFFB5B9C4), Color(0xFF4F535E)),
                        center = Offset(c.x - 2f, c.y - 2f),
                        radius = r * 0.036f
                    ),
                    radius = r * 0.030f,
                    center = c
                )
            }
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val pivot = Offset(size.width * 0.875f, size.height * 0.17f)

            drawRoundRect(
                color = Color(0xD90E0F14),
                topLeft = Offset(pivot.x - 32f, pivot.y - 36f),
                size = Size(64f, 108f),
                cornerRadius = CornerRadius(32f, 32f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.12f),
                topLeft = Offset(pivot.x - 32f, pivot.y - 36f),
                size = Size(64f, 108f),
                cornerRadius = CornerRadius(32f, 32f),
                style = Stroke(width = 1.6f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFFAFAFD), Color(0xFFA9ADB8), Color(0xFF3E424D)),
                    center = Offset(pivot.x - 4f, pivot.y - 4f),
                    radius = 27f
                ),
                radius = 24f,
                center = pivot
            )
            drawCircle(Color(0xFF1C1E25), 9f, pivot)
            drawCircle(Color(0xFFE1E4EC), 3.2f, pivot)

            rotate(degrees = tonearmAngle, pivot = pivot) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFF8F94A0), Color(0xFFF6F7FA), Color(0xFF6B707C))),
                    topLeft = Offset(pivot.x - 11f, pivot.y - 44f),
                    size = Size(22f, 30f),
                    cornerRadius = CornerRadius(5f, 5f)
                )

                val mid = Offset(pivot.x - size.width * 0.035f, size.height * 0.62f)
                val tip = Offset(pivot.x - size.width * 0.175f, size.height * 0.76f)

                val shadowPath = Path().apply {
                    moveTo(pivot.x + 8f, pivot.y + 10f)
                    quadraticTo(pivot.x + 14f, size.height * 0.42f, mid.x + 8f, mid.y + 10f)
                    lineTo(tip.x + 8f, tip.y + 10f)
                }
                drawPath(
                    shadowPath,
                    Color.Black.copy(alpha = 0.42f),
                    style = Stroke(width = 14f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                val armPath = Path().apply {
                    moveTo(pivot.x, pivot.y)
                    quadraticTo(pivot.x + 6f, size.height * 0.41f, mid.x, mid.y)
                    lineTo(tip.x, tip.y)
                }
                drawPath(
                    armPath,
                    Brush.horizontalGradient(listOf(Color(0xFFBFC3CD), Color(0xFFFFFFFF), Color(0xFF868B97))),
                    style = Stroke(width = 9.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    armPath,
                    Color.White.copy(alpha = 0.55f),
                    style = Stroke(width = 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                val headshell = Path().apply {
                    moveTo(mid.x - 6f, mid.y + 16f)
                    lineTo(tip.x + 12f, tip.y - 12f)
                    lineTo(tip.x - 8f, tip.y + 20f)
                    lineTo(tip.x - 30f, tip.y + 8f)
                    close()
                }
                drawPath(headshell, Color(0xFF14151B))
                drawPath(headshell, Color(0xFF474B57), style = Stroke(width = 2f, join = StrokeJoin.Round))
                drawCircle(Color(0xFFE8EBF2), 2.6f, Offset(tip.x - 5f, tip.y + 2f))
                drawCircle(Color(0xFFE8EBF2), 2.6f, Offset(tip.x - 14f, tip.y + 7f))
                drawCircle(if (isPlaying) atmosphere.accent else Color(0xFF6B707D), 3.4f, Offset(tip.x - 17f, tip.y + 16f))

                val lift = Path().apply {
                    moveTo(tip.x - 16f, tip.y + 10f)
                    quadraticTo(tip.x - 34f, tip.y + 14f, tip.x - 40f, tip.y + 28f)
                }
                drawPath(lift, Color(0xFFDCE0E8), style = Stroke(width = 3.5f, cap = StrokeCap.Round))
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(14.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0x660B0C10))
                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(50))
                .clickable {
                    val all = BounzeVinylPressingMode.values()
                    pressing = all[(pressing.ordinal + 1) % all.size]
                }
                .padding(horizontal = 11.dp, vertical = 5.dp)
        ) {
            Text(
                text = pressing.shortLabel,
                color = atmosphere.accent,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.65f to atmosphere.deepWash.copy(alpha = 0.80f),
                        1.0f to atmosphere.deepWash.copy(alpha = 0.98f)
                    )
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            BounzeAudiophileTelemetryStrip(
                parts = telemetryParts,
                isLossless = isLossless,
                isHiRes = isHiRes,
                textColor = fgPrimary,
                accentColor = atmosphere.accent
            )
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
    activeLyricLine: String = "",
    edgeToEdge: Boolean = true
) {
    val titleText = (track?.title)?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = (track?.artist)?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, "$titleText|$artistText")
    val fgPrimary = remember(atmosphere.deepWash) { bounzeReadableOn(atmosphere.deepWash) }
    val (telemetryParts, isLossless, isHiRes) = remember(track) { bounzeExtractTelemetryParts(track) }

    val breathScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.035f else 1.0f,
        animationSpec = tween(durationMillis = 900),
        label = "lp_photo_breath"
    )

    val containerModifier = if (edgeToEdge) {
        modifier.fillMaxSize()
    } else {
        modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
    }

    Box(
        modifier = containerModifier
            .background(atmosphere.deepWash)
            .clickable(onClick = onTapOpenLyrics)
    ) {
        BounzeStageCoverArt(
            model = coverModel,
            fallbackColor = atmosphere.midWash,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = breathScale
                    scaleY = breathScale
                }
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.00f to Color(0x52000000),
                        0.18f to Color.Transparent,
                        0.56f to Color.Transparent,
                        0.78f to atmosphere.deepWash.copy(alpha = 0.72f),
                        0.93f to atmosphere.deepWash.copy(alpha = 0.94f),
                        1.00f to atmosphere.deepWash
                    )
                )
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            BounzeAudiophileTelemetryStrip(
                parts = telemetryParts,
                isLossless = isLossless,
                isHiRes = isHiRes,
                textColor = fgPrimary,
                accentColor = atmosphere.accent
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
    activeLyricLine: String = "",
    edgeToEdge: Boolean = true,
    onSeekFraction: ((Float) -> Unit)? = null
) {
    val titleText = (track?.title)?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = (track?.artist)?.toString().orEmpty()
    val albumText = (track?.album)?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, "$titleText|$artistText")
    val fgPrimary = remember(atmosphere.deepWash) { bounzeReadableOn(atmosphere.deepWash) }
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    val containerModifier = if (edgeToEdge) {
        modifier.fillMaxSize()
    } else {
        modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
    }

    BoxWithConstraints(
        modifier = containerModifier
            .background(
                Brush.verticalGradient(
                    0.0f to atmosphere.midWash,
                    0.68f to atmosphere.deepWash,
                    1.0f to Color(0xFF0A0B0F)
                )
            )
            .clickable(onClick = onTapOpenLyrics)
    ) {
        val arcHeight = maxHeight * 0.72f

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(arcHeight)
                .then(
                    if (onSeekFraction != null) {
                        Modifier.pointerInput(Unit) {
                            detectHorizontalDragGestures { change, _ ->
                                val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                onSeekFraction(frac)
                            }
                        }
                    } else Modifier
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        val w = size.width
                        val h = size.height
                        val p0 = Offset(0f, h * 0.90f)
                        val p1 = Offset(w * 0.50f, h * 1.03f)
                        val p2 = Offset(w, h * 0.78f)

                        val clipPath = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(w, 0f)
                            lineTo(p2.x, p2.y)
                            quadraticTo(p1.x, p1.y, p0.x, p0.y)
                            close()
                        }
                        drawContext.canvas.save()
                        drawContext.canvas.clipPath(clipPath)
                        this@drawWithContent.drawContent()
                        drawRect(
                            Brush.verticalGradient(
                                0.0f to Color(0x45000000),
                                0.24f to Color.Transparent,
                                0.78f to Color.Transparent,
                                1.0f to Color(0x44000000)
                            )
                        )
                        drawContext.canvas.restore()

                        fun quadPoint(t: Float): Offset {
                            val inv = 1f - t
                            val x = inv * inv * p0.x + 2f * inv * t * p1.x + t * t * p2.x
                            val y = inv * inv * p0.y + 2f * inv * t * p1.y + t * t * p2.y
                            return Offset(x, y + 8f)
                        }

                        val trackStart = 0.07f
                        val trackEnd = 0.93f
                        val fullArc = Path()
                        val steps = 32
                        for (s in 0..steps) {
                            val t = trackStart + (trackEnd - trackStart) * (s.toFloat() / steps)
                            val pt = quadPoint(t)
                            if (s == 0) fullArc.moveTo(pt.x, pt.y) else fullArc.lineTo(pt.x, pt.y)
                        }
                        drawPath(fullArc, fgPrimary.copy(alpha = 0.24f), style = Stroke(width = 4.5f, cap = StrokeCap.Round))

                        val activeArc = Path()
                        val activeSteps = 28
                        val endT = trackStart + (trackEnd - trackStart) * progress
                        var thumb = quadPoint(trackStart)
                        for (s in 0..activeSteps) {
                            val t = trackStart + (endT - trackStart) * (s.toFloat() / activeSteps)
                            val pt = quadPoint(t)
                            if (s == 0) activeArc.moveTo(pt.x, pt.y) else activeArc.lineTo(pt.x, pt.y)
                            if (s == activeSteps) thumb = pt
                        }
                        drawPath(activeArc, atmosphere.accent, style = Stroke(width = 6f, cap = StrokeCap.Round))
                        drawCircle(atmosphere.accent.copy(alpha = 0.30f), 14f, thumb)
                        drawCircle(Color(0xFFFAF9F6), 7.5f, thumb)
                        drawCircle(atmosphere.accent, 4.5f, thumb)
                    }
            ) {
                BounzeStageCoverArt(
                    model = coverModel,
                    fallbackColor = atmosphere.midWash,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Text(
                text = bounzeFormatTime(positionMs),
                color = fgPrimary.copy(alpha = 0.82f),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 14.dp, bottom = 0.dp)
            )
            Text(
                text = bounzeFormatTime(durationMs),
                color = fgPrimary.copy(alpha = 0.82f),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = 36.dp)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Text(
                text = titleText,
                color = fgPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val subLine = listOf(artistText, albumText).filter { it.isNotBlank() }.distinct().joinToString(" | ")
            if (subLine.isNotBlank()) {
                Text(
                    text = subLine,
                    color = fgPrimary.copy(alpha = 0.72f),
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
    envelope: Any? = null,
    reducedMotion: Boolean,
    activeLyricLine: String = "",
    onTogglePlay: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    edgeToEdge: Boolean = true
) {
    val titleText = (track?.title)?.toString().orEmpty()
    val artistText = (track?.artist)?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, "$titleText|$artistText")
    var colorVinyl by remember { mutableStateOf(false) }
    var spinAngle by remember { mutableStateOf(0f) }
    var angularVel by remember { mutableStateOf(if (isPlaying) 64f else 0f) }

    LaunchedEffect(isPlaying, playbackSpeed, reducedMotion) {
        if (reducedMotion) {
            angularVel = 0f
            return@LaunchedEffect
        }
        val targetVel = if (isPlaying) 64f * playbackSpeed.coerceIn(0.5f, 2.2f) else 0f
        var lastNs = 0L
        while (isPlaying || angularVel > 0.35f) {
            withFrameNanos { nowNs ->
                if (lastNs != 0L) {
                    val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    val ease = 1f - exp(-4.8f * dt)
                    angularVel += (targetVel - angularVel) * ease
                    spinAngle = (spinAngle + dt * angularVel) % 360f
                }
                lastNs = nowNs
            }
        }
        if (!isPlaying) angularVel = 0f
    }

    val playFrac = (positionMs.toFloat() / durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
    val armAngle by animateFloatAsState(
        targetValue = if (isPlaying) 22f + playFrac * 18.5f else 2f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 175f),
        label = "classic_turntable_arm"
    )

    val plinthShape = if (edgeToEdge) RoundedCornerShape(0.dp) else RoundedCornerShape(22.dp)

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(338.dp)
                .clip(plinthShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            atmosphere.midWash.copy(alpha = 0.55f),
                            Color(0xFF191A22),
                            Color(0xFF101117)
                        )
                    )
                )
                .clickable(onClick = onTogglePlay)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                for (i in 0..40) {
                    val y = size.height * (i / 40f)
                    drawLine(
                        Color.White.copy(alpha = if (i % 2 == 0) 0.018f else 0.008f),
                        Offset(0f, y),
                        Offset(size.width, y),
                        1f
                    )
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(atmosphere.accent.copy(alpha = if (isPlaying) 0.45f else 0.12f), Color.Transparent),
                        center = Offset(size.width * 0.08f, size.height * 0.84f),
                        radius = 48f
                    ),
                    radius = 48f,
                    center = Offset(size.width * 0.08f, size.height * 0.84f)
                )
                drawCircle(
                    color = if (isPlaying) atmosphere.accent else Color(0xFF4A4D58),
                    radius = 5.5f,
                    center = Offset(size.width * 0.08f, size.height * 0.84f)
                )
            }

            val platterSize = minOf(maxWidth - 40.dp, 298.dp)
            val labelSize = platterSize * 0.37f

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 14.dp)
                    .size(platterSize)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.minDimension / 2f
                    val c = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(Color(0xB8000000), r * 1.01f, Offset(c.x + 5f, c.y + 8f))
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFF565A66), Color(0xFF343742), Color(0xFF20222A)),
                            center = c,
                            radius = r
                        ),
                        radius = r,
                        center = c
                    )
                    for (dot in 0 until 60) {
                        val a = (dot * 6.0) * (PI / 180.0)
                        val dx = c.x + (r * 0.968f * cos(a)).toFloat()
                        val dy = c.y + (r * 0.968f * sin(a)).toFloat()
                        drawCircle(Color(0xFFE0E3EC).copy(alpha = 0.78f), 1.9f, Offset(dx, dy))
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(platterSize * 0.925f)
                        .graphicsLayer { rotationZ = spinAngle }
                        .clip(CircleShape)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r = size.minDimension / 2f
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val vinylBase = if (colorVinyl) atmosphere.softGlow else Color(0xFF0E0E12)
                        drawCircle(vinylBase, r, c)
                        for (g in 1..32) {
                            val frac = 0.42f + (g / 32f) * 0.55f
                            val isRunout = g <= 3
                            drawCircle(
                                color = if (isRunout) Color.White.copy(alpha = 0.05f)
                                else if (g % 4 == 0) Color.White.copy(alpha = 0.11f)
                                else Color.Black.copy(alpha = 0.42f),
                                radius = r * frac,
                                center = c,
                                style = Stroke(1.1f)
                            )
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(labelSize)
                            .clip(CircleShape)
                            .border(2.dp, Color(0xFF0C0C10), CircleShape)
                    ) {
                        BounzeStageCoverArt(
                            model = coverModel,
                            fallbackColor = atmosphere.midWash,
                            modifier = Modifier.fillMaxSize()
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val r = size.minDimension / 2f
                            val c = Offset(size.width / 2f, size.height / 2f)
                            drawCircle(Color.Black.copy(alpha = 0.22f), r * 0.34f, c, style = Stroke(2f))
                            drawCircle(Color(0xFF14151B), r * 0.17f, c)
                            drawCircle(
                                brush = Brush.radialGradient(listOf(Color(0xFFFFFFFF), Color(0xFF8F94A2)), c, r * 0.10f),
                                radius = r * 0.09f,
                                center = c
                            )
                        }
                    }
                }

                Canvas(
                    modifier = Modifier
                        .size(platterSize * 0.925f)
                        .clip(CircleShape)
                ) {
                    val r = size.minDimension / 2f
                    val c = Offset(size.width / 2f, size.height / 2f)
                    rotate(degrees = -34f, pivot = c) {
                        drawCircle(
                            brush = Brush.sweepGradient(
                                0.00f to Color.Transparent,
                                0.07f to Color.White.copy(alpha = 0.19f),
                                0.15f to Color.Transparent,
                                0.50f to Color.Transparent,
                                0.57f to Color.White.copy(alpha = 0.16f),
                                0.65f to Color.Transparent,
                                1.00f to Color.Transparent
                            ),
                            radius = r,
                            center = c
                        )
                    }
                    drawCircle(Color.White.copy(alpha = 0.12f), r * 0.992f, c, style = Stroke(1.5f))
                }
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val pivot = Offset(size.width * 0.885f, size.height * 0.20f)
                drawCircle(Color(0xB8000000), 28f, Offset(pivot.x + 4f, pivot.y + 5f))
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFFF6F7FB), Color(0xFF9EA3B0), Color(0xFF3E424D)), Offset(pivot.x - 4f, pivot.y - 4f), 26f),
                    radius = 25f,
                    center = pivot
                )
                drawCircle(Color(0xFF1D1F27), 9f, pivot)
                drawCircle(Color(0xFFE4E7F0), 3.2f, pivot)

                rotate(degrees = armAngle, pivot = pivot) {
                    val bend = Offset(pivot.x - size.width * 0.03f, size.height * 0.62f)
                    val stylus = Offset(pivot.x - size.width * 0.165f, size.height * 0.77f)

                    val arm = Path().apply {
                        moveTo(pivot.x, pivot.y)
                        quadraticTo(pivot.x + 12f, size.height * 0.42f, bend.x, bend.y)
                        lineTo(stylus.x, stylus.y)
                    }
                    drawPath(arm, Color.Black.copy(alpha = 0.45f), style = Stroke(12f, cap = StrokeCap.Round))
                    drawPath(
                        arm,
                        Brush.horizontalGradient(listOf(Color(0xFFC5C9D2), Color(0xFFFFFFFF), Color(0xFF838895))),
                        style = Stroke(8.5f, cap = StrokeCap.Round)
                    )
                    drawRoundRect(
                        color = Color(0xFF121318),
                        topLeft = Offset(stylus.x - 16f, stylus.y - 6f),
                        size = Size(24f, 30f),
                        cornerRadius = CornerRadius(5f, 5f)
                    )
                    drawCircle(if (isPlaying) atmosphere.accent else Color(0xFF676B78), 3.6f, Offset(stylus.x - 4f, stylus.y + 18f))
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(14.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (colorVinyl) atmosphere.accent else Color(0x88181A22))
                    .border(1.dp, if (colorVinyl) Color.Transparent else Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
                    .clickable { colorVinyl = !colorVinyl }
                    .padding(horizontal = 11.dp, vertical = 5.dp)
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(1.0f to "33 1/3 RPM", 1.35f to "45 RPM", 1.75f to "78 RPM").forEach { (spd, label) ->
                val active = abs(playbackSpeed - spd) < 0.12f
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (active) atmosphere.accent else Color(0xFF1B1C24))
                        .border(1.dp, if (active) Color.Transparent else Color.White.copy(alpha = 0.16f), RoundedCornerShape(50))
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

@Composable
fun BounzeCdPrismStage(
    track: TrackEntity?,
    isPlaying: Boolean,
    playbackSpeed: Float = 1f,
    reducedMotion: Boolean = false,
    onTapOpenLyrics: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val titleText = (track?.title)?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = (track?.artist)?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, "$titleText|$artistText")
    val fgPrimary = remember(atmosphere.deepWash) { bounzeReadableOn(atmosphere.deepWash) }
    val (telemetryParts, isLossless, isHiRes) = remember(track) { bounzeExtractTelemetryParts(track) }

    var angle by remember { mutableStateOf(0f) }
    var vel by remember { mutableStateOf(if (isPlaying) 48f else 0f) }

    LaunchedEffect(isPlaying, playbackSpeed, reducedMotion) {
        if (reducedMotion) {
            vel = 0f
            return@LaunchedEffect
        }
        val target = if (isPlaying) 48f * playbackSpeed.coerceIn(0.5f, 2.2f) else 0f
        var lastNs = 0L
        while (isPlaying || vel > 0.35f) {
            withFrameNanos { nowNs ->
                if (lastNs != 0L) {
                    val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    vel += (target - vel) * (1f - exp(-5.0f * dt))
                    angle = (angle + dt * vel) % 360f
                }
                lastNs = nowNs
            }
        }
        if (!isPlaying) vel = 0f
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(atmosphere.midWash, atmosphere.deepWash, Color(0xFF0A0B0F)))
            )
            .clickable(onClick = onTapOpenLyrics)
    ) {
        val discSize = minOf(maxWidth * 0.84f, maxHeight * 0.78f)

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-8).dp)
                .size(discSize)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = angle }
                    .clip(CircleShape)
            ) {
                BounzeStageCoverArt(
                    model = coverModel,
                    fallbackColor = atmosphere.midWash,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            ) {
                val r = size.minDimension / 2f
                val c = Offset(size.width / 2f, size.height / 2f)
                rotate(degrees = -22f, pivot = c) {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            listOf(
                                Color.Transparent,
                                Color(0x28FF7AE6),
                                Color(0x3074F7FF),
                                Color(0x28D4FF62),
                                Color.Transparent,
                                Color(0x2674F7FF),
                                Color(0x22FF9E7D),
                                Color.Transparent
                            ),
                            center = c
                        ),
                        radius = r,
                        center = c
                    )
                }
                drawCircle(Color.White.copy(alpha = 0.28f), r * 0.992f, c, style = Stroke(3f))
                drawCircle(Color(0x66FFFFFF), r * 0.28f, c, style = Stroke(2.2f))
                drawCircle(Color(0xAA14161D), r * 0.25f, c)
                drawCircle(Color(0xFF0A0B0F), r * 0.14f, c)
                drawCircle(Color.White.copy(alpha = 0.30f), r * 0.14f, c, style = Stroke(2f))
            }
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            BounzeAudiophileTelemetryStrip(
                parts = telemetryParts,
                isLossless = isLossless,
                isHiRes = isHiRes,
                textColor = fgPrimary,
                accentColor = atmosphere.accent
            )
        }
    }
}
