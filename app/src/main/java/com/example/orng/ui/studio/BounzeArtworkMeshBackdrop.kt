package com.example.orng.ui.studio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private val BounzeMeshFallbackColors = listOf(
    Color(0xFF284152),
    Color(0xFFD76D77),
    Color(0xFF2B5876),
    Color(0xFFFFAF7B),
)

private const val MESH_BLOB_ALPHA = 0.85f
private const val MESH_FADE_CURVE_STOPS = 8
private const val MESH_DRIFT_RADIANS = (PI * 0.45f).toFloat()

/** Four luminous mesh colors sampled from album art, wrapped so backdrops can skip recomposition. */
@Immutable
data class BounzeMeshPalette(val colors: List<Color>)

/**
 * Battery-smart 4-blob album-cover mesh gradient backdrop.
 * Blobs drift softly for [driftMillis] when the player opens or [trackKey] changes,
 * then settle cleanly so the GPU does not re-blur continuously while idle.
 * Color transitions on track skips crossfade smoothly in Oklab over [colorFadeMillis].
 */
@Composable
fun BounzeMeshGradientBackground(
    palette: BounzeMeshPalette,
    modifier: Modifier = Modifier,
    trackKey: Any? = null,
    driftMillis: Int = 8_000,
    continuous: Boolean = false,
    blurRadius: Dp = 64.dp,
    animated: Boolean = true,
    colorFadeMillis: Int = 1_400,
    paused: Boolean = false,
    reducedMotion: Boolean = false,
) {
    val tuned = remember(palette) { palette.tunedSlots() }
    val colorSpec: AnimationSpec<Color> = if (reducedMotion || !animated) snap() else tween(colorFadeMillis)

    val animatedColors = tuned.mapIndexed { index, color ->
        animateColorAsState(color, colorSpec, label = "bounzeMeshColor$index")
    }
    val baseColor by animateColorAsState(tuned.first().meshDimmed(), colorSpec, label = "bounzeMeshBase")

    val phase = remember { Animatable(0f) }
    LaunchedEffect(trackKey, reducedMotion, continuous, animated, paused) {
        when {
            !animated || reducedMotion -> phase.snapTo(0f)
            paused -> Unit
            continuous -> while (isActive) {
                phase.animateTo(
                    targetValue = phase.value + (2f * PI).toFloat(),
                    animationSpec = tween(durationMillis = 28_000, easing = LinearEasing),
                )
            }
            else -> {
                phase.animateTo(
                    targetValue = phase.value + MESH_DRIFT_RADIANS,
                    animationSpec = tween(durationMillis = driftMillis, easing = FastOutSlowInEasing),
                )
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .graphicsLayer {
                scaleX = 1.3f
                scaleY = 1.3f
            }
            .background(baseColor)
            .blur(blurRadius),
    ) {
        val anchors = listOf(
            Offset(0.20f, 0.25f),
            Offset(0.80f, 0.20f),
            Offset(0.75f, 0.80f),
            Offset(0.25f, 0.75f),
        )
        val speeds = listOf(1f, -0.7f, 0.85f, -1.15f)
        val drift = phase.value
        val radius = size.maxDimension * 0.62f

        animatedColors.forEachIndexed { index, slotState ->
            val color = slotState.value
            val anchor = anchors[index]
            val center = Offset(
                x = (anchor.x + 0.16f * cos(drift * speeds[index] + index * 1.7f)) * size.width,
                y = (anchor.y + 0.16f * sin(drift * speeds[index] * 0.9f + index * 2.3f)) * size.height,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = Array(MESH_FADE_CURVE_STOPS + 1) { i ->
                        val t = i / MESH_FADE_CURVE_STOPS.toFloat()
                        t to color.copy(alpha = MESH_BLOB_ALPHA * (1f - meshSmootherStep(t)))
                    },
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
            )
        }

        // Gentle vertical scrim so foreground lyrics and typography stay legible over bright sleeves.
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Black.copy(alpha = 0.12f),
                    Color.Black.copy(alpha = 0.42f),
                ),
            ),
        )
    }
}

/**
 * Convenience composable that loads [artworkUrl] via Coil 2, quantizes 4 distinct dominant colors
 * off the main thread (with LRU caching), and renders [BounzeMeshGradientBackground].
 */
@Composable
fun BounzeArtworkMeshBackdrop(
    artworkUrl: String?,
    fallbackSeedColor: Color,
    modifier: Modifier = Modifier,
    trackKey: Any? = artworkUrl,
    continuous: Boolean = false,
    reducedMotion: Boolean = false,
) {
    val palette = rememberBounzeArtworkMeshPalette(
        artworkUrl = artworkUrl,
        fallbackSeedColor = fallbackSeedColor,
    )
    BounzeMeshGradientBackground(
        palette = palette,
        modifier = modifier,
        trackKey = trackKey,
        continuous = continuous,
        reducedMotion = reducedMotion,
    )
}

/**
 * Samples and caches a 4-color [BounzeMeshPalette] from [artworkUrl] using Coil 2 software decode.
 */
@Composable
fun rememberBounzeArtworkMeshPalette(
    artworkUrl: String?,
    fallbackSeedColor: Color = Color(0xFF284152),
): BounzeMeshPalette {
    val context = LocalContext.current
    val seedFallback = remember(fallbackSeedColor) {
        BounzeMeshPalette(listOf(fallbackSeedColor).expandedToFour())
    }
    var palette by remember(artworkUrl) {
        mutableStateOf(cachedBounzeMeshPalette(artworkUrl) ?: seedFallback)
    }
    LaunchedEffect(artworkUrl) {
        val url = artworkUrl?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        cachedBounzeMeshPalette(url)?.let {
            palette = it
            return@LaunchedEffect
        }
        val extracted = extractBounzeMeshPalette(context, url)
        if (extracted != null) {
            palette = extracted
        }
    }
    return palette
}

/** Editorial ambient palette deck for surfaces without album artwork. */
val BounzeEditorialMeshPalettes: List<BounzeMeshPalette> = listOf(
    BounzeMeshPalette(listOf(Color(0xFFFA2D48), Color(0xFF7B2FF7), Color(0xFFFF7A45), Color(0xFF2E1A8A))),
    BounzeMeshPalette(listOf(Color(0xFFFF4E8A), Color(0xFFFF9A3C), Color(0xFFE0245E), Color(0xFF6A1B9A))),
    BounzeMeshPalette(listOf(Color(0xFF1E88E5), Color(0xFF00BFA5), Color(0xFF5E35B1), Color(0xFF0D47A1))),
    BounzeMeshPalette(listOf(Color(0xFF00C853), Color(0xFF00B8D4), Color(0xFF7C4DFF), Color(0xFF1A237E))),
    BounzeMeshPalette(listOf(Color(0xFFD500F9), Color(0xFFFF4081), Color(0xFF651FFF), Color(0xFF4A148C))),
    BounzeMeshPalette(listOf(Color(0xFFFFB300), Color(0xFFFF5252), Color(0xFFF06292), Color(0xFF6D2E46))),
)

@Composable
fun rememberCyclingBounzeMeshPalette(
    palettes: List<BounzeMeshPalette> = BounzeEditorialMeshPalettes,
    stepMillis: Long = 3_600L,
    running: Boolean = true,
    reducedMotion: Boolean = false,
): BounzeMeshPalette {
    var index by remember { mutableIntStateOf(0) }
    LaunchedEffect(running, reducedMotion, stepMillis, palettes.size) {
        if (!running || reducedMotion || palettes.size <= 1) return@LaunchedEffect
        while (isActive) {
            delay(stepMillis)
            index = (index + 1) % palettes.size
        }
    }
    return palettes[index.coerceIn(0, (palettes.size - 1).coerceAtLeast(0))]
}

private val bounzeMeshPaletteCache = object : LinkedHashMap<String, BounzeMeshPalette>(16, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, BounzeMeshPalette>): Boolean = size > 24
}

@Synchronized
private fun cachedBounzeMeshPalette(url: String?): BounzeMeshPalette? = url?.let(bounzeMeshPaletteCache::get)

@Synchronized
private fun putBounzeMeshPalette(url: String, palette: BounzeMeshPalette) {
    bounzeMeshPaletteCache[url] = palette
}

private suspend fun extractBounzeMeshPalette(context: Context, artworkUrl: String): BounzeMeshPalette? {
    return withContext(Dispatchers.IO) {
        runCatching {
            val loader = ImageLoader(context)
            val request = ImageRequest.Builder(context)
                .data(artworkUrl)
                .size(96)
                .allowHardware(false)
                .build()
            val result = loader.execute(request) as? SuccessResult ?: return@runCatching null
            val bmp = (result.drawable as? BitmapDrawable)?.bitmap ?: return@runCatching null
            val colors = withContext(Dispatchers.Default) { quantizeMeshColors(bmp) }
            val mesh = BounzeMeshPalette(colors)
            putBounzeMeshPalette(artworkUrl, mesh)
            mesh
        }.getOrNull()
    }
}

/**
 * Fast 3D RGB bucket histogram quantizer running in <2ms on downsampled artwork.
 * Filters out near-black/near-white unless the entire sleeve is monochrome, then
 * selects 4 perceptually distinct hues sorted by vibrancy and population.
 */
private fun quantizeMeshColors(bitmap: Bitmap): List<Color> {
    val w = bitmap.width
    val h = bitmap.height
    if (w <= 0 || h <= 0) return BounzeMeshFallbackColors
    val pixels = IntArray(w * h)
    val safeBmp = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O && bitmap.config == Bitmap.Config.HARDWARE) {
        runCatching { bitmap.copy(Bitmap.Config.ARGB_8888, false) }.getOrNull() ?: return emptyList()
    } else {
        bitmap
    }
    runCatching { safeBmp.getPixels(pixels, 0, w, 0, 0, w, h) }.onFailure { return emptyList() }

    // 5-bit per channel quantization (32x32x32 buckets)
    class Bucket {
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var count = 0
    }

    val filtered = HashMap<Int, Bucket>(256)
    val allBuckets = HashMap<Int, Bucket>(256)
    val hsl = FloatArray(3)

    val step = if (pixels.size > 4096) 2 else 1
    var i = 0
    while (i < pixels.size) {
        val px = pixels[i]
        val a = (px ushr 24) and 0xFF
        if (a >= 160) {
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF
            val key = ((r ushr 3) shl 10) or ((g ushr 3) shl 5) or (b ushr 3)
            val allB = allBuckets.getOrPut(key) { Bucket() }
            allB.rSum += r
            allB.gSum += g
            allB.bSum += b
            allB.count++

            ColorUtils.RGBToHSL(r, g, b, hsl)
            if (hsl[2] in 0.08f..0.90f && hsl[1] >= 0.14f) {
                val filB = filtered.getOrPut(key) { Bucket() }
                filB.rSum += r
                filB.gSum += g
                filB.bSum += b
                filB.count++
            }
        }
        i += step
    }

    val source = if (filtered.isNotEmpty()) filtered else allBuckets
    if (source.isEmpty()) return BounzeMeshFallbackColors

    val ranked = source.values
        .map { b ->
            val r = (b.rSum / b.count).toInt().coerceIn(0, 255)
            val g = (b.gSum / b.count).toInt().coerceIn(0, 255)
            val bl = (b.bSum / b.count).toInt().coerceIn(0, 255)
            ColorUtils.RGBToHSL(r, g, bl, hsl)
            val vibrancyBoost = 1f + hsl[1] * 1.4f
            Color(r, g, bl) to (b.count * vibrancyBoost)
        }
        .sortedByDescending { it.second }
        .map { it.first }

    val distinct = ranked.distinctEnough()
    return when {
        distinct.isEmpty() -> BounzeMeshFallbackColors
        distinct.size >= 4 -> distinct.take(4)
        else -> distinct.expandedToFour()
    }
}

private fun meshSmootherStep(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * x * (x * (x * 6f - 15f) + 10f)
}

private fun BounzeMeshPalette.tunedSlots(): List<Color> =
    (colors.ifEmpty { BounzeMeshFallbackColors } + BounzeMeshFallbackColors).take(4).map { it.meshTuned() }

private fun List<Color>.distinctEnough(): List<Color> {
    val kept = mutableListOf<Color>()
    forEach { color -> if (kept.none { it.isCloseTo(color) }) kept += color }
    return kept
}

private fun Color.isCloseTo(other: Color): Boolean {
    val a = toHslArray()
    val b = other.toHslArray()
    val hueGap = abs(a[0] - b[0]).let { min(it, 360f - it) }
    return hueGap < 15f && abs(a[2] - b[2]) < 0.12f
}

private fun List<Color>.expandedToFour(): List<Color> {
    if (isEmpty()) return BounzeMeshFallbackColors
    val out = toMutableList()
    var step = 1
    while (out.size < 4) {
        out += this[(out.size - size) % size].meshShifted(24f * step, 0.12f * step)
        step++
    }
    return out
}

private fun Color.meshShifted(hue: Float, lightness: Float): Color {
    val hsl = toHslArray()
    hsl[0] = (hsl[0] + hue) % 360f
    hsl[2] = (hsl[2] + lightness).coerceIn(0.20f, 0.70f)
    return Color(ColorUtils.HSLToColor(hsl))
}

private fun Color.toHslArray(): FloatArray =
    FloatArray(3).also { ColorUtils.colorToHSL(toArgb(), it) }

private fun Color.meshTuned(): Color {
    val hsl = toHslArray()
    hsl[1] = (hsl[1] * 1.35f).coerceAtMost(1f)
    hsl[2] = hsl[2].coerceIn(0.28f, 0.58f)
    return Color(ColorUtils.HSLToColor(hsl))
}

private fun Color.meshDimmed(): Color {
    val hsl = toHslArray()
    hsl[2] = 0.12f
    return Color(ColorUtils.HSLToColor(hsl))
}
