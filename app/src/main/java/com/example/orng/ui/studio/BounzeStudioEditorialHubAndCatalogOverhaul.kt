package com.example.orng.ui.studio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.orng.ui.BounzeMascotCanvas
import com.example.orng.ui.BounzyMood
import com.example.ui.theme.LocalOrngTokens
import com.example.ui.theme.OrngThemeTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

// =================================================================================================
// BOUNZE! FLAGSHIP EDITORIAL HUB, ARTIST PROFILE & ALBUM CATALOG COMPONENT SUITE
// Museum-grade editorial surfaces, ambient album-art aura extraction, WCAG contrast solver,
// live Canvas atmospheric backdrops, vinyl-sleeve edition carousel, liner-notes dossier,
// and animated track rows engineered for both Light & Dark BOUNZE! themes.
// =================================================================================================

@Immutable
data class BounzeAlbumVersionOption(
    val id: String,
    val title: String,
    val subtitle: String,
    val year: String,
    val badge: String, // "DELUXE", "REMASTERED", "INSTRUMENTAL", "STANDARD", "LIVE"
    val artUrl: String?
)

// =================================================================================================
// SECTION 1: EDITORIAL COLOR, WCAG CONTRAST SOLVER & ARTWORK AURA ENGINE
// =================================================================================================

@Immutable
private data class BounzeEditorialAuraPalette(
    val primaryBloom: Color,
    val secondaryBloom: Color,
    val tertiaryBloom: Color,
    val deepAtmosphere: Color,
    val highlightAccent: Color
)

@Immutable
private data class BounzeEditorialSurfaceSpec(
    val isDark: Boolean,
    val canvasBg: Color,
    val cardSurface: Color,
    val elevatedSurface: Color,
    val subtlePillSurface: Color,
    val hairlineBorder: Color,
    val strongBorder: Color,
    val primaryInk: Color,
    val secondaryInk: Color,
    val mutedInk: Color,
    val legibleAccent: Color,
    val ctaContainer: Color,
    val ctaInk: Color,
    val scrimBase: Color
)

@Immutable
private data class BounzeEditorialMoodSpec(
    val id: String,
    val label: String,
    val tagline: String,
    val kicker: String,
    val mascotMood: BounzyMood,
    val mascotReactionLine: String,
    val auraTintDark: Color,
    val auraTintLight: Color,
    val glyphKind: EditorialMoodGlyphKind
)

private enum class EditorialMoodGlyphKind {
    ALL,
    FOCUS,
    ENERGIZE,
    CHILL,
    LATE_NIGHT,
    WORKOUT,
    COMMUTE
}

@Immutable
private data class BounzeEditorialEditionVisual(
    val normalizedBadge: String,
    val displayLabel: String,
    val pillBgDark: Color,
    val pillBgLight: Color,
    val pillInkDark: Color,
    val pillInkLight: Color,
    val ringTint: Color,
    val kind: EditorialEditionGlyphKind
)

private enum class EditorialEditionGlyphKind {
    DELUXE,
    REMASTERED,
    INSTRUMENTAL,
    LIVE,
    EXPANDED,
    ACOUSTIC,
    STANDARD
}

@Immutable
private data class BounzeEditorialQualityBadgeSpec(
    val label: String,
    val isLosslessTier: Boolean,
    val isSpatialTier: Boolean,
    val containerColor: Color,
    val borderColor: Color,
    val contentColor: Color
)

private val EditorialMoodCatalog: List<BounzeEditorialMoodSpec> = listOf(
    BounzeEditorialMoodSpec(
        id = "all",
        label = "All",
        tagline = "Curated across your entire soundscape",
        kicker = "FEATURED SELECTION",
        mascotMood = BounzyMood.WAVE_GREETING,
        mascotReactionLine = "READY TO PLAY",
        auraTintDark = Color(0xFFFF6A3D),
        auraTintLight = Color(0xFFE04819),
        glyphKind = EditorialMoodGlyphKind.ALL
    ),
    BounzeEditorialMoodSpec(
        id = "focus",
        label = "Focus",
        tagline = "Deep acoustic clarity & steady cadence",
        kicker = "DEEP FOCUS SESSION",
        mascotMood = BounzyMood.FLOATING_ZEN,
        mascotReactionLine = "LOCKED IN",
        auraTintDark = Color(0xFF47C1BF),
        auraTintLight = Color(0xFF0E7C7B),
        glyphKind = EditorialMoodGlyphKind.FOCUS
    ),
    BounzeEditorialMoodSpec(
        id = "energize",
        label = "Energize",
        tagline = "High-voltage hooks & bright momentum",
        kicker = "HIGH VOLTAGE PICK",
        mascotMood = BounzyMood.FIRE_FLAME_HYPE,
        mascotReactionLine = "FULL VOLTAGE",
        auraTintDark = Color(0xFFFFB703),
        auraTintLight = Color(0xFFC97A00),
        glyphKind = EditorialMoodGlyphKind.ENERGIZE
    ),
    BounzeEditorialMoodSpec(
        id = "chill",
        label = "Chill",
        tagline = "Warm tape textures & unhurried grooves",
        kicker = "WARM LOUNGE EDIT",
        mascotMood = BounzyMood.CHILL_LOFI_SIP,
        mascotReactionLine = "EASY GROOVE",
        auraTintDark = Color(0xFF7BD389),
        auraTintLight = Color(0xFF237A4B),
        glyphKind = EditorialMoodGlyphKind.CHILL
    ),
    BounzeEditorialMoodSpec(
        id = "late_night",
        label = "Late Night",
        tagline = "Velvet sub-bass & after-hours skyline",
        kicker = "AFTER HOURS PRESSING",
        mascotMood = BounzyMood.STAR_GAZER,
        mascotReactionLine = "MIDNIGHT SPIN",
        auraTintDark = Color(0xFF9E7BFF),
        auraTintLight = Color(0xFF5A37C8),
        glyphKind = EditorialMoodGlyphKind.LATE_NIGHT
    ),
    BounzeEditorialMoodSpec(
        id = "workout",
        label = "Workout",
        tagline = "Driving percussion & peak-tempo surge",
        kicker = "PEAK TEMPO DRIVE",
        mascotMood = BounzyMood.RUNNING,
        mascotReactionLine = "KEEP PUSHING",
        auraTintDark = Color(0xFFFF4D6D),
        auraTintLight = Color(0xFFC9184A),
        glyphKind = EditorialMoodGlyphKind.WORKOUT
    ),
    BounzeEditorialMoodSpec(
        id = "commute",
        label = "Commute",
        tagline = "Window-seat motion & crisp stereo horizon",
        kicker = "IN-TRANSIT MIX",
        mascotMood = BounzyMood.SYNTHWAVE_CRUISE,
        mascotReactionLine = "CRUISE MODE",
        auraTintDark = Color(0xFF4EA8DE),
        auraTintLight = Color(0xFF1D6FA5),
        glyphKind = EditorialMoodGlyphKind.COMMUTE
    )
)

private val editorialAuraCache = object : LinkedHashMap<String, BounzeEditorialAuraPalette>(48, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, BounzeEditorialAuraPalette>?): Boolean {
        return size > 48
    }
}

@Synchronized
private fun readCachedEditorialAura(url: String?): BounzeEditorialAuraPalette? =
    url?.takeIf { it.isNotBlank() }?.let { editorialAuraCache[it] }

@Synchronized
private fun writeCachedEditorialAura(url: String, palette: BounzeEditorialAuraPalette) {
    editorialAuraCache[url] = palette
}

private fun editorialRelativeLuminance(color: Color): Float {
    fun linearize(channel: Float): Float {
        return if (channel <= 0.03928f) channel / 12.92f
        else ((channel + 0.055f) / 1.055f).toDouble().pow(2.4).toFloat()
    }
    return 0.2126f * linearize(color.red) +
        0.7152f * linearize(color.green) +
        0.0722f * linearize(color.blue)
}

private fun editorialContrastRatio(foreground: Color, background: Color): Float {
    val l1 = editorialRelativeLuminance(foreground)
    val l2 = editorialRelativeLuminance(background)
    val lighter = max(l1, l2)
    val darker = min(l1, l2)
    return (lighter + 0.05f) / (darker + 0.05f)
}

private fun editorialBestInkOn(
    background: Color,
    lightInk: Color = Color(0xFFFAFAFC),
    darkInk: Color = Color(0xFF101116)
): Color {
    val cLight = editorialContrastRatio(lightInk, background)
    val cDark = editorialContrastRatio(darkInk, background)
    return if (cLight >= cDark) lightInk else darkInk
}

private fun editorialBlend(from: Color, to: Color, fraction: Float): Color {
    val t = fraction.coerceIn(0f, 1f)
    return Color(
        red = from.red + (to.red - from.red) * t,
        green = from.green + (to.green - from.green) * t,
        blue = from.blue + (to.blue - from.blue) * t,
        alpha = from.alpha + (to.alpha - from.alpha) * t
    )
}

private fun editorialAdjustHsl(
    color: Color,
    saturationScale: Float = 1f,
    lightnessDelta: Float = 0f,
    minLightness: Float = 0.08f,
    maxLightness: Float = 0.92f
): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(color.toArgb(), hsl)
    hsl[1] = (hsl[1] * saturationScale).coerceIn(0f, 1f)
    hsl[2] = (hsl[2] + lightnessDelta).coerceIn(minLightness, maxLightness)
    return Color(ColorUtils.HSLToColor(hsl))
}

private fun editorialEnsureLegibleAccent(
    accent: Color,
    background: Color,
    minRatio: Float = 4.6f
): Color {
    if (editorialContrastRatio(accent, background) >= minRatio) return accent
    val bgIsDark = background.luminance() < 0.45f
    var candidate = accent
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(candidate.toArgb(), hsl)
    val step = if (bgIsDark) 0.06f else -0.06f
    for (i in 0..14) {
        hsl[2] = (hsl[2] + step).coerceIn(0.12f, 0.92f)
        if (bgIsDark && hsl[1] < 0.55f) hsl[1] = (hsl[1] + 0.03f).coerceAtMost(0.88f)
        if (!bgIsDark && hsl[1] < 0.45f) hsl[1] = (hsl[1] + 0.03f).coerceAtMost(0.85f)
        candidate = Color(ColorUtils.HSLToColor(hsl))
        if (editorialContrastRatio(candidate, background) >= minRatio) return candidate
    }
    return if (bgIsDark) editorialBlend(accent, Color(0xFFFFFFFF), 0.72f)
    else editorialBlend(accent, Color(0xFF0E1016), 0.65f)
}

private fun resolveEditorialSurfaceSpec(
    tokens: OrngThemeTokens,
    overrideAccent: Color? = null
): BounzeEditorialSurfaceSpec {
    val pal = tokens.palette
    val isDark = pal.isDark || pal.bg.luminance() < 0.36f
    val rawAccent = overrideAccent ?: pal.accent

    val cardSurface = if (isDark) {
        editorialBlend(pal.surface, Color(0xFF14161D), 0.28f)
    } else {
        editorialBlend(pal.surface, Color(0xFFFFFFFF), 0.52f)
    }
    val elevatedSurface = if (isDark) {
        editorialBlend(pal.surface2, Color(0xFF1D202A), 0.35f)
    } else {
        editorialBlend(pal.surface2, Color(0xFFF6F5F9), 0.45f)
    }
    val subtlePillSurface = if (isDark) {
        Color.White.copy(alpha = 0.09f)
    } else {
        Color(0xFF10121A).copy(alpha = 0.065f)
    }
    val hairlineBorder = if (isDark) {
        Color.White.copy(alpha = 0.12f)
    } else {
        Color(0xFF14161F).copy(alpha = 0.11f)
    }
    val strongBorder = if (isDark) {
        Color.White.copy(alpha = 0.20f)
    } else {
        Color(0xFF14161F).copy(alpha = 0.18f)
    }
    val primaryInk = if (editorialContrastRatio(pal.ink, cardSurface) >= 7.0f) {
        pal.ink
    } else {
        if (isDark) Color(0xFFF7F7FA) else Color(0xFF11131A)
    }
    val secondaryInk = editorialBlend(primaryInk, cardSurface, if (isDark) 0.22f else 0.28f)
    val mutedInk = if (editorialContrastRatio(pal.inkMuted, cardSurface) >= 4.5f) {
        pal.inkMuted
    } else {
        editorialBlend(primaryInk, cardSurface, if (isDark) 0.38f else 0.42f)
    }
    val legibleAccent = editorialEnsureLegibleAccent(rawAccent, cardSurface, minRatio = 4.6f)
    val ctaContainer = if (isDark) {
        editorialAdjustHsl(rawAccent, saturationScale = 1.05f, minLightness = 0.48f, maxLightness = 0.72f)
    } else {
        editorialAdjustHsl(rawAccent, saturationScale = 1.05f, minLightness = 0.30f, maxLightness = 0.50f)
    }
    val ctaInk = editorialBestInkOn(ctaContainer)
    val scrimBase = if (isDark) Color(0xFF0A0B10) else Color(0xFF0E1017)

    return BounzeEditorialSurfaceSpec(
        isDark = isDark,
        canvasBg = pal.bg,
        cardSurface = cardSurface,
        elevatedSurface = elevatedSurface,
        subtlePillSurface = subtlePillSurface,
        hairlineBorder = hairlineBorder,
        strongBorder = strongBorder,
        primaryInk = primaryInk,
        secondaryInk = secondaryInk,
        mutedInk = mutedInk,
        legibleAccent = legibleAccent,
        ctaContainer = ctaContainer,
        ctaInk = ctaInk,
        scrimBase = scrimBase
    )
}

private fun seededEditorialAuraPalette(
    seedText: String,
    fallbackAccent: Color,
    fallbackAccent2: Color,
    isDark: Boolean
): BounzeEditorialAuraPalette {
    val hash = abs(seedText.ifBlank { "BOUNZE_EDITORIAL" }.hashCode())
    val hueShift = ((hash % 360).toFloat())
    val baseHsl = FloatArray(3)
    ColorUtils.colorToHSL(fallbackAccent.toArgb(), baseHsl)

    val pHue = if (seedText.isBlank()) baseHsl[0] else (baseHsl[0] * 0.45f + hueShift * 0.55f) % 360f
    val sHue = (pHue + 38f + (hash % 44)) % 360f
    val tHue = (pHue + 185f + (hash % 55)) % 360f

    val primary = Color(
        ColorUtils.HSLToColor(
            floatArrayOf(pHue, if (isDark) 0.74f else 0.66f, if (isDark) 0.54f else 0.52f)
        )
    )
    val secondary = editorialBlend(
        Color(
            ColorUtils.HSLToColor(
                floatArrayOf(sHue, if (isDark) 0.68f else 0.58f, if (isDark) 0.48f else 0.56f)
            )
        ),
        fallbackAccent2,
        0.35f
    )
    val tertiary = Color(
        ColorUtils.HSLToColor(
            floatArrayOf(tHue, if (isDark) 0.60f else 0.50f, if (isDark) 0.44f else 0.60f)
        )
    )
    val deep = Color(
        ColorUtils.HSLToColor(
            floatArrayOf(pHue, if (isDark) 0.42f else 0.34f, if (isDark) 0.14f else 0.92f)
        )
    )
    return BounzeEditorialAuraPalette(
        primaryBloom = primary,
        secondaryBloom = secondary,
        tertiaryBloom = tertiary,
        deepAtmosphere = deep,
        highlightAccent = editorialAdjustHsl(primary, saturationScale = 1.12f, lightnessDelta = if (isDark) 0.10f else -0.10f)
    )
}

private suspend fun extractEditorialArtworkAura(
    context: Context,
    artUrl: String,
    isDark: Boolean
): BounzeEditorialAuraPalette? = withContext(Dispatchers.IO) {
    runCatching {
        val loader = ImageLoader(context)
        val request = ImageRequest.Builder(context)
            .data(artUrl)
            .size(84)
            .allowHardware(false)
            .build()
        val result = loader.execute(request) as? SuccessResult ?: return@runCatching null
        val rawBmp = (result.drawable as? BitmapDrawable)?.bitmap ?: return@runCatching null
        val palette = withContext(Dispatchers.Default) {
            quantizeEditorialAuraFromBitmap(rawBmp, isDark)
        }
        if (palette != null) {
            writeCachedEditorialAura(artUrl, palette)
        }
        palette
    }.getOrNull()
}

private fun quantizeEditorialAuraFromBitmap(
    bitmap: Bitmap,
    isDark: Boolean
): BounzeEditorialAuraPalette? {
    val w = bitmap.width
    val h = bitmap.height
    if (w <= 0 || h <= 0) return null
    val safeBmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && bitmap.config == Bitmap.Config.HARDWARE) {
        runCatching { bitmap.copy(Bitmap.Config.ARGB_8888, false) }.getOrNull() ?: return null
    } else {
        bitmap
    }
    val pixels = IntArray(w * h)
    runCatching { safeBmp.getPixels(pixels, 0, w, 0, 0, w, h) }.onFailure { return null }

    class QuantBucket {
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var count = 0
        var satSum = 0f
    }

    val buckets = HashMap<Int, QuantBucket>(192)
    val hsl = FloatArray(3)
    val stride = if (pixels.size > 3600) 2 else 1
    var idx = 0
    while (idx < pixels.size) {
        val px = pixels[idx]
        idx += stride
        val a = (px ushr 24) and 0xFF
        if (a < 180) continue
        val r = (px ushr 16) and 0xFF
        val g = (px ushr 8) and 0xFF
        val b = px and 0xFF
        ColorUtils.RGBToHSL(r, g, b, hsl)
        val l = hsl[2]
        val s = hsl[1]
        if (l < 0.06f || l > 0.95f) continue
        val key = ((r shr 4) shl 8) or ((g shr 4) shl 4) or (b shr 4)
        val bucket = buckets.getOrPut(key) { QuantBucket() }
        bucket.rSum += r
        bucket.gSum += g
        bucket.bSum += b
        bucket.satSum += s
        bucket.count++
    }
    if (buckets.isEmpty()) return null

    val scored = buckets.values
        .map { b ->
            val avgR = (b.rSum / b.count).toInt().coerceIn(0, 255)
            val avgG = (b.gSum / b.count).toInt().coerceIn(0, 255)
            val avgB = (b.bSum / b.count).toInt().coerceIn(0, 255)
            val avgSat = b.satSum / b.count
            val color = Color(avgR, avgG, avgB)
            val score = b.count.toFloat() * (0.45f + avgSat * 2.4f)
            Triple(color, avgSat, score)
        }
        .sortedByDescending { it.third }

    val picked = mutableListOf<Color>()
    for ((col, _, _) in scored) {
        if (picked.isEmpty()) {
            picked.add(col)
        } else if (picked.all { colorHueDistance(it, col) > 26f || colorRgbDistance(it, col) > 0.24f }) {
            picked.add(col)
        }
        if (picked.size >= 3) break
    }
    while (picked.size < 3) {
        val base = picked.first()
        picked.add(
            editorialAdjustHsl(
                base,
                saturationScale = 0.88f,
                lightnessDelta = if (picked.size == 1) 0.14f else -0.14f
            )
        )
    }

    val primary = editorialAdjustHsl(
        picked[0],
        saturationScale = 1.12f,
        minLightness = if (isDark) 0.42f else 0.40f,
        maxLightness = if (isDark) 0.66f else 0.62f
    )
    val secondary = editorialAdjustHsl(
        picked[1],
        saturationScale = 1.04f,
        minLightness = if (isDark) 0.36f else 0.44f,
        maxLightness = if (isDark) 0.64f else 0.68f
    )
    val tertiary = editorialAdjustHsl(
        picked[2],
        saturationScale = 0.96f,
        minLightness = if (isDark) 0.34f else 0.48f,
        maxLightness = if (isDark) 0.62f else 0.72f
    )
    val deep = editorialAdjustHsl(
        picked[0],
        saturationScale = 0.55f,
        minLightness = if (isDark) 0.10f else 0.89f,
        maxLightness = if (isDark) 0.18f else 0.95f
    )
    return BounzeEditorialAuraPalette(
        primaryBloom = primary,
        secondaryBloom = secondary,
        tertiaryBloom = tertiary,
        deepAtmosphere = deep,
        highlightAccent = editorialAdjustHsl(
            primary,
            saturationScale = 1.15f,
            minLightness = if (isDark) 0.54f else 0.34f,
            maxLightness = if (isDark) 0.74f else 0.52f
        )
    )
}

private fun colorHueDistance(a: Color, b: Color): Float {
    val ha = FloatArray(3)
    val hb = FloatArray(3)
    ColorUtils.colorToHSL(a.toArgb(), ha)
    ColorUtils.colorToHSL(b.toArgb(), hb)
    val diff = abs(ha[0] - hb[0])
    return min(diff, 360f - diff)
}

private fun colorRgbDistance(a: Color, b: Color): Float {
    val dr = a.red - b.red
    val dg = a.green - b.green
    val db = a.blue - b.blue
    return kotlin.math.sqrt(dr * dr + dg * dg + db * db)
}

@Composable
private fun rememberEditorialArtworkAura(
    artUrl: String?,
    seedKey: String,
    moodTint: Color,
    isDark: Boolean,
    fallbackAccent: Color,
    fallbackAccent2: Color
): BounzeEditorialAuraPalette {
    val context = LocalContext.current
    val initialFallback = remember(seedKey, isDark, fallbackAccent, fallbackAccent2) {
        seededEditorialAuraPalette(seedKey, fallbackAccent, fallbackAccent2, isDark)
    }
    var extracted by remember(artUrl, isDark) {
        mutableStateOf(readCachedEditorialAura(artUrl) ?: initialFallback)
    }

    LaunchedEffect(artUrl, isDark, seedKey) {
        if (artUrl.isNullOrBlank()) {
            extracted = initialFallback
            return@LaunchedEffect
        }
        val cached = readCachedEditorialAura(artUrl)
        if (cached != null) {
            extracted = cached
            return@LaunchedEffect
        }
        val parsed = extractEditorialArtworkAura(context, artUrl, isDark)
        extracted = parsed ?: initialFallback
    }

    val targetPrimary = editorialBlend(extracted.primaryBloom, moodTint, 0.28f)
    val targetSecondary = editorialBlend(extracted.secondaryBloom, moodTint, 0.18f)
    val targetTertiary = extracted.tertiaryBloom
    val targetDeep = editorialBlend(extracted.deepAtmosphere, moodTint, if (isDark) 0.14f else 0.08f)
    val targetHighlight = editorialBlend(extracted.highlightAccent, moodTint, 0.34f)

    val animPrimary by animateColorAsState(
        targetValue = targetPrimary,
        animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
        label = "editorial_aura_primary"
    )
    val animSecondary by animateColorAsState(
        targetValue = targetSecondary,
        animationSpec = tween(durationMillis = 740, easing = FastOutSlowInEasing),
        label = "editorial_aura_secondary"
    )
    val animTertiary by animateColorAsState(
        targetValue = targetTertiary,
        animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing),
        label = "editorial_aura_tertiary"
    )
    val animDeep by animateColorAsState(
        targetValue = targetDeep,
        animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing),
        label = "editorial_aura_deep"
    )
    val animHighlight by animateColorAsState(
        targetValue = targetHighlight,
        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
        label = "editorial_aura_highlight"
    )

    return BounzeEditorialAuraPalette(
        primaryBloom = animPrimary,
        secondaryBloom = animSecondary,
        tertiaryBloom = animTertiary,
        deepAtmosphere = animDeep,
        highlightAccent = animHighlight
    )
}

private fun resolveEditorialMoodSpec(selectedMoodId: String): BounzeEditorialMoodSpec {
    val norm = selectedMoodId.trim().lowercase().replace("-", "_").replace(" ", "_")
    return EditorialMoodCatalog.firstOrNull { spec ->
        spec.id == norm ||
            spec.label.lowercase().replace(" ", "_") == norm ||
            (norm.contains("night") && spec.id == "late_night") ||
            (norm.contains("work") && spec.id == "workout") ||
            (norm.contains("energy") && spec.id == "energize")
    } ?: EditorialMoodCatalog.first()
}

private fun resolveEditorialEditionVisual(rawBadge: String, fallbackAccent: Color): BounzeEditorialEditionVisual {
    val clean = rawBadge.trim().uppercase()
    return when {
        clean.contains("DELUXE") || clean.contains("SUPER") || clean.contains("COLLECTOR") -> BounzeEditorialEditionVisual(
            normalizedBadge = clean.ifBlank { "DELUXE" },
            displayLabel = clean.ifBlank { "DELUXE" },
            pillBgDark = Color(0xFF2B2314),
            pillBgLight = Color(0xFFFFF3D6),
            pillInkDark = Color(0xFFFFD166),
            pillInkLight = Color(0xFF8C5A00),
            ringTint = Color(0xFFE9B949),
            kind = EditorialEditionGlyphKind.DELUXE
        )
        clean.contains("REMASTER") || clean.contains("ANNIVERSARY") || clean.contains("MASTER") -> BounzeEditorialEditionVisual(
            normalizedBadge = clean.ifBlank { "REMASTERED" },
            displayLabel = clean.ifBlank { "REMASTERED" },
            pillBgDark = Color(0xFF15272C),
            pillBgLight = Color(0xFFE0F7FA),
            pillInkDark = Color(0xFF6CE5E8),
            pillInkLight = Color(0xFF006470),
            ringTint = Color(0xFF38C6D9),
            kind = EditorialEditionGlyphKind.REMASTERED
        )
        clean.contains("INSTRUMENTAL") || clean.contains("KARAOKE") || clean.contains("SCORE") -> BounzeEditorialEditionVisual(
            normalizedBadge = clean.ifBlank { "INSTRUMENTAL" },
            displayLabel = clean.ifBlank { "INSTRUMENTAL" },
            pillBgDark = Color(0xFF221A33),
            pillBgLight = Color(0xFFEEE7FF),
            pillInkDark = Color(0xFFC8A8FF),
            pillInkLight = Color(0xFF5428A8),
            ringTint = Color(0xFFA27BFF),
            kind = EditorialEditionGlyphKind.INSTRUMENTAL
        )
        clean.contains("LIVE") || clean.contains("CONCERT") || clean.contains("SESSION") -> BounzeEditorialEditionVisual(
            normalizedBadge = clean.ifBlank { "LIVE" },
            displayLabel = clean.ifBlank { "LIVE" },
            pillBgDark = Color(0xFF2E161C),
            pillBgLight = Color(0xFFFFE5EC),
            pillInkDark = Color(0xFFFF758F),
            pillInkLight = Color(0xFFA4133C),
            ringTint = Color(0xFFFF4D6D),
            kind = EditorialEditionGlyphKind.LIVE
        )
        clean.contains("EXPAND") || clean.contains("COMPLETE") || clean.contains("BONUS") -> BounzeEditorialEditionVisual(
            normalizedBadge = clean.ifBlank { "EXPANDED" },
            displayLabel = clean.ifBlank { "EXPANDED" },
            pillBgDark = Color(0xFF152B20),
            pillBgLight = Color(0xFFE2F8EC),
            pillInkDark = Color(0xFF6EE7A8),
            pillInkLight = Color(0xFF136F40),
            ringTint = Color(0xFF34D399),
            kind = EditorialEditionGlyphKind.EXPANDED
        )
        clean.contains("ACOUSTIC") || clean.contains("UNPLUGGED") || clean.contains("STRIPPED") -> BounzeEditorialEditionVisual(
            normalizedBadge = clean.ifBlank { "ACOUSTIC" },
            displayLabel = clean.ifBlank { "ACOUSTIC" },
            pillBgDark = Color(0xFF2B1E18),
            pillBgLight = Color(0xFFFFEFE6),
            pillInkDark = Color(0xFFFFA97A),
            pillInkLight = Color(0xFF9C4218),
            ringTint = Color(0xFFF48C56),
            kind = EditorialEditionGlyphKind.ACOUSTIC
        )
        else -> BounzeEditorialEditionVisual(
            normalizedBadge = clean.ifBlank { "STANDARD" },
            displayLabel = clean.ifBlank { "STANDARD" },
            pillBgDark = Color(0xFF1E222B),
            pillBgLight = Color(0xFFECEEF4),
            pillInkDark = Color(0xFFD6DBE6),
            pillInkLight = Color(0xFF2F3545),
            ringTint = fallbackAccent,
            kind = EditorialEditionGlyphKind.STANDARD
        )
    }
}

private fun resolveQualityBadgeSpec(
    rawBadge: String,
    isDark: Boolean,
    accent: Color
): BounzeEditorialQualityBadgeSpec? {
    val clean = rawBadge.trim().uppercase()
    if (clean.isBlank()) return null
    val isSpatial = clean.contains("ATMOS") || clean.contains("SPATIAL") || clean.contains("360") || clean.contains("DOLBY")
    val isHiRes = clean.contains("HI-RES") || clean.contains("HIRES") || clean.contains("DSD") || clean.contains("24-BIT") || clean.contains("24BIT") || clean.contains("STUDIO") || clean.contains("MASTER")
    val isLossless = isHiRes || clean.contains("FLAC") || clean.contains("ALAC") || clean.contains("LOSSLESS") || clean.contains("WAV") || clean.contains("PCM")

    return when {
        isSpatial -> BounzeEditorialQualityBadgeSpec(
            label = clean,
            isLosslessTier = true,
            isSpatialTier = true,
            containerColor = if (isDark) Color(0xFF182438) else Color(0xFFE6F0FF),
            borderColor = if (isDark) Color(0xFF5FA8FF).copy(alpha = 0.45f) else Color(0xFF1B5EBE).copy(alpha = 0.30f),
            contentColor = if (isDark) Color(0xFF9AC7FF) else Color(0xFF144A9B)
        )
        isHiRes -> BounzeEditorialQualityBadgeSpec(
            label = clean,
            isLosslessTier = true,
            isSpatialTier = false,
            containerColor = if (isDark) Color(0xFF2B2210) else Color(0xFFFFF4D8),
            borderColor = if (isDark) Color(0xFFF6C65B).copy(alpha = 0.48f) else Color(0xFF996600).copy(alpha = 0.32f),
            contentColor = if (isDark) Color(0xFFFFD87A) else Color(0xFF7D5000)
        )
        isLossless -> BounzeEditorialQualityBadgeSpec(
            label = clean,
            isLosslessTier = true,
            isSpatialTier = false,
            containerColor = if (isDark) Color(0xFF122826) else Color(0xFFE0F7F4),
            borderColor = if (isDark) Color(0xFF4FD1C5).copy(alpha = 0.45f) else Color(0xFF0E7A72).copy(alpha = 0.30f),
            contentColor = if (isDark) Color(0xFF7BE7DC) else Color(0xFF0B635C)
        )
        else -> BounzeEditorialQualityBadgeSpec(
            label = clean,
            isLosslessTier = false,
            isSpatialTier = false,
            containerColor = accent.copy(alpha = if (isDark) 0.16f else 0.11f),
            borderColor = accent.copy(alpha = if (isDark) 0.38f else 0.28f),
            contentColor = editorialEnsureLegibleAccent(
                accent,
                if (isDark) Color(0xFF14161D) else Color(0xFFFAFAFC),
                minRatio = 4.6f
            )
        )
    }
}

private fun performEditorialHaptic(view: android.view.View, strong: Boolean = false) {
    runCatching {
        val code = if (strong) HapticFeedbackConstants.VIRTUAL_KEY else HapticFeedbackConstants.CLOCK_TICK
        view.performHapticFeedback(code)
    }
}

private fun editorialInitials(name: String): String {
    val parts = name.trim().split(" ", "-", "_").filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "BZ"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts[0].first()}${parts[1].first()}".uppercase()
    }
}

private fun splitEditorialContributors(raw: String): List<String> {
    if (raw.isBlank()) return emptyList()
    return raw.split(",", "•", ";", "|", "\n")
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .distinct()
}

// =================================================================================================
// SECTION 2: BESPOKE EDITORIAL CANVAS RENDERERS & VECTOR MICRO-GLYPHS
// =================================================================================================

/**
 * Multi-layered atmospheric editorial aura wash that gently drifts behind the hero spotlight.
 * Automatically calibrates luminosity and contrast for Light vs. Dark BOUNZE! themes so
 * typography remains museum-grade crisp in every theme.
 */
@Composable
private fun BounzeEditorialAmbientAuraCanvas(
    aura: BounzeEditorialAuraPalette,
    isDark: Boolean,
    baseSurface: Color,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "editorial_ambient_mesh")
    val driftPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 15000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "editorial_drift_phase"
    )
    val shimmerPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "editorial_shimmer_phase"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Base atmospheric substrate
        val substrateTop = if (isDark) {
            editorialBlend(baseSurface, aura.deepAtmosphere, 0.56f)
        } else {
            editorialBlend(baseSurface, aura.deepAtmosphere, 0.38f)
        }
        val substrateBottom = if (isDark) {
            editorialBlend(baseSurface, Color(0xFF0B0C12), 0.35f)
        } else {
            editorialBlend(baseSurface, Color(0xFFFFFFFF), 0.42f)
        }

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(substrateTop, substrateBottom)
            )
        )

        // Bloom 1: Primary artwork aura orbiting top-right / center-right behind artwork
        val c1x = w * (0.76f + 0.08f * cos(driftPhase))
        val c1y = h * (0.28f + 0.07f * sin(driftPhase * 1.1f))
        val r1 = max(w, h) * (0.78f + 0.06f * shimmerPhase)
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to aura.primaryBloom.copy(alpha = if (isDark) 0.46f else 0.28f),
                    0.42f to aura.primaryBloom.copy(alpha = if (isDark) 0.18f else 0.11f),
                    1.0f to Color.Transparent
                ),
                center = Offset(c1x, c1y),
                radius = r1
            ),
            center = Offset(c1x, c1y),
            radius = r1
        )

        // Bloom 2: Secondary chromatic wash drifting bottom-left
        val c2x = w * (0.18f + 0.09f * sin(driftPhase * 0.85f))
        val c2y = h * (0.76f + 0.08f * cos(driftPhase * 0.9f))
        val r2 = max(w, h) * 0.72f
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to aura.secondaryBloom.copy(alpha = if (isDark) 0.34f else 0.22f),
                    0.48f to aura.secondaryBloom.copy(alpha = if (isDark) 0.11f else 0.07f),
                    1.0f to Color.Transparent
                ),
                center = Offset(c2x, c2y),
                radius = r2
            ),
            center = Offset(c2x, c2y),
            radius = r2
        )

        // Bloom 3: Subtle tertiary rim bloom at top-left
        val c3x = w * (0.14f + 0.05f * cos(driftPhase * 1.4f))
        val c3y = h * (0.14f + 0.05f * sin(driftPhase * 1.2f))
        val r3 = max(w, h) * 0.48f
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to aura.tertiaryBloom.copy(alpha = if (isDark) 0.22f else 0.15f),
                    0.6f to Color.Transparent,
                    1.0f to Color.Transparent
                ),
                center = Offset(c3x, c3y),
                radius = r3
            ),
            center = Offset(c3x, c3y),
            radius = r3
        )

        // Soft diagonal editorial sheen band
        val sheenStart = Offset(w * (-0.1f + shimmerPhase * 0.22f), 0f)
        val sheenEnd = Offset(w * (0.85f + shimmerPhase * 0.15f), h)
        drawRect(
            brush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.0f to Color.Transparent,
                    0.44f to Color.White.copy(alpha = if (isDark) 0.035f else 0.22f),
                    0.54f to Color.White.copy(alpha = if (isDark) 0.06f else 0.34f),
                    0.64f to Color.Transparent,
                    1.0f to Color.Transparent
                ),
                start = sheenStart,
                end = sheenEnd
            )
        )

        // Architectural editorial hairline accents (top-right subtle concentric arcs)
        val arcCenter = Offset(w * 0.92f, h * 0.18f)
        val arcColor = if (isDark) Color.White.copy(alpha = 0.055f) else Color(0xFF14161F).copy(alpha = 0.055f)
        val strokeW = 1.dp.toPx()
        for (ring in 1..4) {
            val radius = min(w, h) * (0.20f + ring * 0.14f)
            drawCircle(
                color = arcColor,
                radius = radius,
                center = arcCenter,
                style = Stroke(width = strokeW)
            )
        }

        // Bottom readability feather so mood strip always reads cleanly
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.Transparent,
                    0.65f to Color.Transparent,
                    1.0f to baseSurface.copy(alpha = if (isDark) 0.42f else 0.56f)
                )
            )
        )
    }
}

/**
 * Photorealistic vinyl-disc and graphic-sleeve fallback canvas when album art is absent or loading.
 */
@Composable
private fun BounzeEditorialVinylSleeveCanvas(
    primaryColor: Color,
    secondaryColor: Color,
    monogram: String,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val minDim = min(w, h)
        val center = Offset(w * 0.5f, h * 0.5f)

        // Sleeve matte gradient base
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    editorialAdjustHsl(primaryColor, saturationScale = 0.95f, minLightness = 0.22f, maxLightness = 0.46f),
                    editorialAdjustHsl(secondaryColor, saturationScale = 0.85f, minLightness = 0.14f, maxLightness = 0.34f)
                ),
                start = Offset.Zero,
                end = Offset(w, h)
            )
        )

        // Subtle geometric diagonal editorial band
        val bandPath = Path().apply {
            moveTo(0f, h * 0.68f)
            lineTo(w * 0.72f, 0f)
            lineTo(w, 0f)
            lineTo(w, h * 0.22f)
            lineTo(w * 0.24f, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = bandPath,
            color = Color.White.copy(alpha = if (isDark) 0.08f else 0.14f)
        )

        // Recessed vinyl pressing disc silhouette
        val discRadius = minDim * 0.39f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF1A1B22),
                    Color(0xFF0E0F14),
                    Color(0xFF161820)
                ),
                center = center,
                radius = discRadius
            ),
            radius = discRadius,
            center = center
        )

        // Micro-grooves
        val grooveStroke = Stroke(width = (minDim * 0.0045f).coerceAtLeast(0.6f))
        var r = discRadius * 0.44f
        while (r < discRadius * 0.95f) {
            drawCircle(
                color = Color.White.copy(alpha = 0.075f),
                radius = r,
                center = center,
                style = grooveStroke
            )
            r += discRadius * 0.075f
        }

        // Specular vinyl reflection wedge
        drawArc(
            brush = Brush.sweepGradient(
                colorStops = arrayOf(
                    0.0f to Color.Transparent,
                    0.08f to Color.White.copy(alpha = 0.20f),
                    0.16f to Color.Transparent,
                    0.50f to Color.Transparent,
                    0.58f to Color.White.copy(alpha = 0.16f),
                    0.66f to Color.Transparent,
                    1.0f to Color.Transparent
                ),
                center = center
            ),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = true,
            topLeft = Offset(center.x - discRadius, center.y - discRadius),
            size = Size(discRadius * 2f, discRadius * 2f)
        )

        // Center record label
        val labelRadius = discRadius * 0.36f
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(primaryColor, secondaryColor),
                start = Offset(center.x - labelRadius, center.y - labelRadius),
                end = Offset(center.x + labelRadius, center.y + labelRadius)
            ),
            radius = labelRadius,
            center = center
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.35f),
            radius = labelRadius * 0.82f,
            center = center,
            style = Stroke(width = (minDim * 0.006f).coerceAtLeast(0.8f))
        )

        // Spindle hole
        drawCircle(
            color = Color(0xFF0A0B0F),
            radius = discRadius * 0.085f,
            center = center
        )

        // Crisp paper sleeve outer inner-edge sheen
        drawRect(
            color = Color.White.copy(alpha = 0.14f),
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

/**
 * Peeking physical vinyl record drawn behind active album edition sleeves.
 */
@Composable
private fun BounzeEditorialPeekingVinylDisc(
    labelAccent: Color,
    isSpinning: Boolean,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "editorial_peeking_vinyl")
    val spinDeg by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "editorial_vinyl_spin"
    )
    val effectiveAngle = if (isSpinning) spinDeg else 28f

    Canvas(modifier = modifier) {
        val d = min(size.width, size.height)
        if (d <= 0f) return@Canvas
        val radius = d * 0.5f
        val center = Offset(size.width * 0.5f, size.height * 0.5f)

        rotate(degrees = effectiveAngle, pivot = center) {
            // Disc base
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF23262F),
                        Color(0xFF101218),
                        Color(0xFF191C24),
                        Color(0xFF0B0C10)
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )

            // Outer bevel rim
            drawCircle(
                color = Color.White.copy(alpha = 0.18f),
                radius = radius - 0.8.dp.toPx(),
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            // Concentric audio grooves
            val grooveCount = 7
            for (i in 1..grooveCount) {
                val gr = radius * (0.44f + (i.toFloat() / grooveCount) * 0.49f)
                drawCircle(
                    color = Color.White.copy(alpha = if (i % 2 == 0) 0.09f else 0.045f),
                    radius = gr,
                    center = center,
                    style = Stroke(width = 0.75.dp.toPx())
                )
            }

            // Specular highlight blades
            drawArc(
                brush = Brush.sweepGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Transparent,
                        0.09f to Color.White.copy(alpha = 0.24f),
                        0.17f to Color.Transparent,
                        0.50f to Color.Transparent,
                        0.59f to Color.White.copy(alpha = 0.20f),
                        0.67f to Color.Transparent,
                        1.0f to Color.Transparent
                    ),
                    center = center
                ),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = true,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f)
            )

            // Pressing center label
            val labelR = radius * 0.36f
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        labelAccent,
                        editorialAdjustHsl(labelAccent, saturationScale = 0.9f, lightnessDelta = -0.14f)
                    ),
                    start = Offset(center.x - labelR, center.y - labelR),
                    end = Offset(center.x + labelR, center.y + labelR)
                ),
                radius = labelR,
                center = center
            )

            // Label tracking rings & spindle marker dot (makes slow spin visibly authentic)
            drawCircle(
                color = Color.White.copy(alpha = 0.42f),
                radius = labelR * 0.78f,
                center = center,
                style = Stroke(width = 0.9.dp.toPx())
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.75f),
                radius = labelR * 0.14f,
                center = Offset(center.x, center.y - labelR * 0.52f)
            )
            drawCircle(
                color = Color(0xFF0A0B0F),
                radius = radius * 0.08f,
                center = center
            )
        }
    }
}

/**
 * Art-directed studio portrait backdrop shown when an artist hero photo is unavailable or loading.
 */
@Composable
private fun BounzeEditorialPortraitStageCanvas(
    accentColor: Color,
    artistName: String,
    modifier: Modifier = Modifier
) {
    val seedHue = remember(artistName) { (abs(artistName.hashCode()) % 360).toFloat() }
    val secondary = remember(seedHue, accentColor) {
        editorialBlend(
            Color(ColorUtils.HSLToColor(floatArrayOf((seedHue + 42f) % 360f, 0.58f, 0.28f))),
            accentColor,
            0.35f
        )
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    editorialAdjustHsl(accentColor, saturationScale = 0.72f, minLightness = 0.16f, maxLightness = 0.30f),
                    Color(0xFF141621),
                    editorialAdjustHsl(secondary, saturationScale = 0.65f, minLightness = 0.10f, maxLightness = 0.22f)
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )

        // Studio spotlight radial key-light
        val lightCenter = Offset(w * 0.68f, h * 0.24f)
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to accentColor.copy(alpha = 0.48f),
                    0.52f to accentColor.copy(alpha = 0.14f),
                    1.0f to Color.Transparent
                ),
                center = lightCenter,
                radius = max(w, h) * 0.72f
            ),
            center = lightCenter,
            radius = max(w, h) * 0.72f
        )

        // Concentric studio acoustic rings
        val ringOrigin = Offset(w * 0.5f, h * 0.42f)
        for (i in 1..6) {
            val radius = min(w, h) * (0.14f + i * 0.11f)
            drawCircle(
                color = Color.White.copy(alpha = (0.12f - i * 0.014f).coerceAtLeast(0.025f)),
                radius = radius,
                center = ringOrigin,
                style = Stroke(width = 1.dp.toPx())
            )
        }

        // Stylized editorial artist silhouette bust outline
        val headCenter = Offset(w * 0.5f, h * 0.36f)
        val headRadius = min(w, h) * 0.11f
        drawCircle(
            brush = Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.05f))
            ),
            radius = headRadius,
            center = headCenter
        )
        val shoulderPath = Path().apply {
            val sy = headCenter.y + headRadius * 1.35f
            moveTo(w * 0.26f, h * 0.76f)
            cubicTo(
                w * 0.28f, sy,
                w * 0.72f, sy,
                w * 0.74f, h * 0.76f
            )
            close()
        }
        drawPath(
            path = shoulderPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0.18f), Color.Transparent)
            )
        )
    }
}

/**
 * Live 3-bar animated playing equalizer glyph for active track rows.
 * Renders multi-harmonic bouncing bars with a subtle soft bloom when playing,
 * and settles gracefully into balanced low-profile active bars when paused.
 */
@Composable
private fun BounzeEditorialLiveEqualizerCanvas(
    barColor: Color,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "editorial_track_eq")
    val phaseA by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 780, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "eq_phase_a"
    )
    val phaseB by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 610, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "eq_phase_b"
    )
    val activeScale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "eq_active_scale"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val barCount = 3
        val barWidth = (w * 0.22f).coerceAtLeast(2.2.dp.toPx())
        val gap = (w - barWidth * barCount) / (barCount + 1)
        val corner = CornerRadius(barWidth * 0.5f, barWidth * 0.5f)

        val liveHeights = floatArrayOf(
            0.30f + 0.65f * ((sin(phaseA) * 0.5f + 0.5f) * 0.72f + (cos(phaseB * 1.3f) * 0.5f + 0.5f) * 0.28f),
            0.38f + 0.60f * ((sin(phaseB + 1.4f) * 0.5f + 0.5f) * 0.65f + (sin(phaseA * 1.7f) * 0.5f + 0.5f) * 0.35f),
            0.26f + 0.68f * ((cos(phaseA + 2.3f) * 0.5f + 0.5f) * 0.74f + (sin(phaseB + 0.7f) * 0.5f + 0.5f) * 0.26f)
        )
        val pausedHeights = floatArrayOf(0.28f, 0.44f, 0.24f)

        for (i in 0 until barCount) {
            val frac = pausedHeights[i] + (liveHeights[i] - pausedHeights[i]) * activeScale
            val bh = (h * frac).coerceIn(barWidth, h)
            val left = gap + i * (barWidth + gap)
            val top = h - bh

            if (activeScale > 0.1f) {
                drawRoundRect(
                    color = barColor.copy(alpha = 0.24f * activeScale),
                    topLeft = Offset(left - 1.dp.toPx(), top - 1.dp.toPx()),
                    size = Size(barWidth + 2.dp.toPx(), bh + 2.dp.toPx()),
                    cornerRadius = CornerRadius(barWidth * 0.7f, barWidth * 0.7f)
                )
            }

            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        editorialBlend(barColor, Color.White, 0.20f * activeScale),
                        barColor
                    ),
                    startY = top,
                    endY = h
                ),
                topLeft = Offset(left, top),
                size = Size(barWidth, bh),
                cornerRadius = corner
            )
        }
    }
}

/**
 * Subtle decorative acoustic frequency ribbon used in the Hero Spotlight & Liner Notes Dossier.
 */
@Composable
private fun BounzeEditorialAcousticRibbonCanvas(
    tint: Color,
    secondaryTint: Color,
    barCount: Int = 28,
    animateMotion: Boolean = true,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "editorial_acoustic_ribbon")
    val wavePhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ribbon_wave"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f || barCount <= 0) return@Canvas

        val step = w / barCount.toFloat()
        val barW = (step * 0.44f).coerceIn(1.5.dp.toPx(), 3.2.dp.toPx())
        val phase = if (animateMotion) wavePhase else 0.9f

        for (i in 0 until barCount) {
            val norm = i.toFloat() / (barCount - 1).coerceAtLeast(1)
            val envelope = sin(norm * PI).toFloat().pow(0.65f)
            val harmonic = 0.50f + 0.30f * sin(norm * 11f + phase) + 0.20f * cos(norm * 23f - phase * 1.4f)
            val frac = (0.18f + 0.82f * envelope * harmonic.coerceIn(0.15f, 1f)).coerceIn(0.16f, 1f)
            val bh = h * frac
            val x = i * step + (step - barW) * 0.5f
            val y = (h - bh) * 0.5f
            val col = editorialBlend(tint, secondaryTint, norm)

            drawRoundRect(
                color = col.copy(alpha = 0.35f + 0.55f * envelope),
                topLeft = Offset(x, y),
                size = Size(barW, bh),
                cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f)
            )
        }
    }
}

/**
 * Crisp bespoke magnifying glass search lens glyph.
 */
@Composable
private fun EditorialSearchLensGlyph(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val d = min(size.width, size.height)
        if (d <= 0f) return@Canvas
        val stroke = (d * 0.125f).coerceAtLeast(1.5.dp.toPx())
        val lensR = d * 0.31f
        val lensCenter = Offset(size.width * 0.43f, size.height * 0.43f)
        drawCircle(
            color = tint,
            radius = lensR,
            center = lensCenter,
            style = Stroke(width = stroke)
        )
        val angle = (45.0 * PI / 180.0)
        val start = Offset(
            lensCenter.x + (lensR * cos(angle)).toFloat(),
            lensCenter.y + (lensR * sin(angle)).toFloat()
        )
        val end = Offset(size.width * 0.86f, size.height * 0.86f)
        drawLine(
            color = tint,
            start = start,
            end = end,
            strokeWidth = stroke * 1.1f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Crisp bespoke vertical 3-dot overflow glyph for editorial track rows.
 */
@Composable
private fun EditorialOverflowDotsGlyph(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val dotR = (min(size.width, size.height) * 0.105f).coerceAtLeast(1.6.dp.toPx())
        val spread = min(size.width, size.height) * 0.29f
        drawCircle(color = tint, radius = dotR, center = Offset(cx, cy - spread))
        drawCircle(color = tint, radius = dotR, center = Offset(cx, cy))
        drawCircle(color = tint, radius = dotR, center = Offset(cx, cy + spread))
    }
}

/**
 * Crisp animated rotating chevron glyph (points down at 0°, rotates smoothly to up at 180°).
 */
@Composable
private fun EditorialChevronGlyph(
    tint: Color,
    rotationDegrees: Float = 0f,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier.graphicsLayer {
            rotationZ = rotationDegrees
        }
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val stroke = (min(w, h) * 0.14f).coerceAtLeast(1.5.dp.toPx())
        val path = Path().apply {
            moveTo(w * 0.22f, h * 0.36f)
            lineTo(w * 0.50f, h * 0.66f)
            lineTo(w * 0.78f, h * 0.36f)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Crisp editorial verified starburst seal glyph.
 */
@Composable
private fun EditorialVerifiedSealGlyph(
    fillColor: Color,
    checkColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val d = min(size.width, size.height)
        if (d <= 0f) return@Canvas
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val outerR = d * 0.48f
        val innerR = d * 0.37f
        val teeth = 10
        val sealPath = Path()
        for (i in 0 until teeth * 2) {
            val r = if (i % 2 == 0) outerR else innerR
            val angle = (i * PI / teeth) - (PI / 2.0)
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + (r * sin(angle)).toFloat()
            if (i == 0) sealPath.moveTo(x, y) else sealPath.lineTo(x, y)
        }
        sealPath.close()
        drawPath(path = sealPath, color = fillColor)

        val checkPath = Path().apply {
            moveTo(cx - d * 0.17f, cy + d * 0.01f)
            lineTo(cx - d * 0.04f, cy + d * 0.14f)
            lineTo(cx + d * 0.19f, cy - d * 0.13f)
        }
        drawPath(
            path = checkPath,
            color = checkColor,
            style = Stroke(
                width = (d * 0.12f).coerceAtLeast(1.4.dp.toPx()),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

/**
 * Crisp clipboard copy micro-glyph for the Liner Notes Dossier.
 */
@Composable
private fun EditorialCopyGlyph(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val sw = (min(w, h) * 0.115f).coerceAtLeast(1.3.dp.toPx())
        val cr = CornerRadius(min(w, h) * 0.14f, min(w, h) * 0.14f)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.32f, h * 0.28f),
            size = Size(w * 0.54f, h * 0.58f),
            cornerRadius = cr,
            style = Stroke(width = sw)
        )
        val backPath = Path().apply {
            moveTo(w * 0.26f, h * 0.70f)
            lineTo(w * 0.18f, h * 0.70f)
            lineTo(w * 0.18f, h * 0.16f)
            lineTo(w * 0.66f, h * 0.16f)
            lineTo(w * 0.66f, h * 0.24f)
        }
        drawPath(
            path = backPath,
            color = tint.copy(alpha = 0.78f),
            style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Bespoke geometric Canvas icon for each Mood Filter chip.
 */
@Composable
private fun EditorialMoodGlyph(
    kind: EditorialMoodGlyphKind,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val d = min(w, h)
        if (d <= 0f) return@Canvas
        val cx = w * 0.5f
        val cy = h * 0.5f
        val sw = (d * 0.125f).coerceAtLeast(1.4.dp.toPx())

        when (kind) {
            EditorialMoodGlyphKind.ALL -> {
                // Four-point editorial sparkle
                val p = Path().apply {
                    moveTo(cx, h * 0.10f)
                    quadraticTo(cx, cy, w * 0.90f, cy)
                    quadraticTo(cx, cy, cx, h * 0.90f)
                    quadraticTo(cx, cy, w * 0.10f, cy)
                    quadraticTo(cx, cy, cx, h * 0.10f)
                    close()
                }
                drawPath(path = p, color = tint)
            }
            EditorialMoodGlyphKind.FOCUS -> {
                // Concentric precision target rings
                drawCircle(color = tint, radius = d * 0.39f, center = Offset(cx, cy), style = Stroke(width = sw))
                drawCircle(color = tint, radius = d * 0.14f, center = Offset(cx, cy))
            }
            EditorialMoodGlyphKind.ENERGIZE -> {
                // Crisp lightning bolt
                val bolt = Path().apply {
                    moveTo(w * 0.56f, h * 0.10f)
                    lineTo(w * 0.24f, h * 0.54f)
                    lineTo(w * 0.49f, h * 0.54f)
                    lineTo(w * 0.42f, h * 0.90f)
                    lineTo(w * 0.76f, h * 0.44f)
                    lineTo(w * 0.51f, h * 0.44f)
                    close()
                }
                drawPath(path = bolt, color = tint)
            }
            EditorialMoodGlyphKind.CHILL -> {
                // Dual smooth ambient sound waves
                val wave1 = Path().apply {
                    moveTo(w * 0.14f, h * 0.40f)
                    cubicTo(w * 0.34f, h * 0.22f, w * 0.66f, h * 0.58f, w * 0.86f, h * 0.40f)
                }
                val wave2 = Path().apply {
                    moveTo(w * 0.14f, h * 0.66f)
                    cubicTo(w * 0.34f, h * 0.48f, w * 0.66f, h * 0.84f, w * 0.86f, h * 0.66f)
                }
                drawPath(wave1, tint, style = Stroke(width = sw, cap = StrokeCap.Round))
                drawPath(wave2, tint.copy(alpha = 0.72f), style = Stroke(width = sw, cap = StrokeCap.Round))
            }
            EditorialMoodGlyphKind.LATE_NIGHT -> {
                // Crescent moon + companion star
                val moonPath = Path().apply {
                    addArc(
                        oval = Rect(cx - d * 0.34f, cy - d * 0.34f, cx + d * 0.34f, cy + d * 0.34f),
                        startAngleDegrees = 40f,
                        sweepAngleDegrees = 250f
                    )
                    cubicTo(
                        cx - d * 0.04f, cy - d * 0.08f,
                        cx + d * 0.02f, cy + d * 0.22f,
                        cx + d * 0.26f, cy + d * 0.22f
                    )
                }
                drawPath(path = moonPath, color = tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawCircle(color = tint, radius = d * 0.08f, center = Offset(w * 0.74f, h * 0.26f))
            }
            EditorialMoodGlyphKind.WORKOUT -> {
                // Pulse ECG heartbeat peak
                val pulse = Path().apply {
                    moveTo(w * 0.10f, cy)
                    lineTo(w * 0.30f, cy)
                    lineTo(w * 0.42f, h * 0.20f)
                    lineTo(w * 0.56f, h * 0.80f)
                    lineTo(w * 0.68f, cy)
                    lineTo(w * 0.90f, cy)
                }
                drawPath(path = pulse, color = tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            EditorialMoodGlyphKind.COMMUTE -> {
                // Horizon speed arcs / stereo travel waves
                drawLine(
                    color = tint,
                    start = Offset(w * 0.16f, h * 0.76f),
                    end = Offset(w * 0.42f, h * 0.24f),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.84f, h * 0.76f),
                    end = Offset(w * 0.58f, h * 0.24f),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint.copy(alpha = 0.75f),
                    start = Offset(cx, h * 0.34f),
                    end = Offset(cx, h * 0.50f),
                    strokeWidth = sw * 0.9f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint.copy(alpha = 0.75f),
                    start = Offset(cx, h * 0.64f),
                    end = Offset(cx, h * 0.78f),
                    strokeWidth = sw * 0.9f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

/**
 * Bespoke micro-emblem for Album Edition badges (Deluxe, Remastered, Instrumental, Live, etc.).
 */
@Composable
private fun EditorialEditionGlyph(
    kind: EditorialEditionGlyphKind,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val d = min(w, h)
        if (d <= 0f) return@Canvas
        val cx = w * 0.5f
        val cy = h * 0.5f
        val sw = (d * 0.13f).coerceAtLeast(1.2.dp.toPx())

        when (kind) {
            EditorialEditionGlyphKind.DELUXE -> {
                val star = Path().apply {
                    moveTo(cx, h * 0.12f)
                    lineTo(w * 0.62f, h * 0.38f)
                    lineTo(w * 0.88f, cy)
                    lineTo(w * 0.62f, h * 0.62f)
                    lineTo(cx, h * 0.88f)
                    lineTo(w * 0.38f, h * 0.62f)
                    lineTo(w * 0.12f, cy)
                    lineTo(w * 0.38f, h * 0.38f)
                    close()
                }
                drawPath(path = star, color = tint)
            }
            EditorialEditionGlyphKind.REMASTERED -> {
                drawCircle(color = tint, radius = d * 0.38f, center = Offset(cx, cy), style = Stroke(width = sw))
                drawCircle(color = tint, radius = d * 0.18f, center = Offset(cx, cy), style = Stroke(width = sw * 0.85f))
                drawCircle(color = tint, radius = d * 0.06f, center = Offset(cx, cy))
            }
            EditorialEditionGlyphKind.INSTRUMENTAL -> {
                val barW = d * 0.16f
                drawRoundRect(tint, Offset(w * 0.18f, h * 0.44f), Size(barW, h * 0.42f), CornerRadius(barW / 2f, barW / 2f))
                drawRoundRect(tint, Offset(cx - barW * 0.5f, h * 0.16f), Size(barW, h * 0.70f), CornerRadius(barW / 2f, barW / 2f))
                drawRoundRect(tint, Offset(w * 0.82f - barW, h * 0.34f), Size(barW, h * 0.52f), CornerRadius(barW / 2f, barW / 2f))
            }
            EditorialEditionGlyphKind.LIVE -> {
                drawCircle(color = tint, radius = d * 0.16f, center = Offset(cx, cy))
                drawArc(
                    color = tint,
                    startAngle = -48f,
                    sweepAngle = 96f,
                    useCenter = false,
                    topLeft = Offset(cx - d * 0.36f, cy - d * 0.36f),
                    size = Size(d * 0.72f, d * 0.72f),
                    style = Stroke(width = sw, cap = StrokeCap.Round)
                )
                drawArc(
                    color = tint,
                    startAngle = 132f,
                    sweepAngle = 96f,
                    useCenter = false,
                    topLeft = Offset(cx - d * 0.36f, cy - d * 0.36f),
                    size = Size(d * 0.72f, d * 0.72f),
                    style = Stroke(width = sw, cap = StrokeCap.Round)
                )
            }
            EditorialEditionGlyphKind.EXPANDED -> {
                drawLine(tint, Offset(cx, h * 0.18f), Offset(cx, h * 0.82f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.18f, cy), Offset(w * 0.82f, cy), strokeWidth = sw, cap = StrokeCap.Round)
            }
            EditorialEditionGlyphKind.ACOUSTIC -> {
                drawArc(
                    color = tint,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.18f, h * 0.22f),
                    size = Size(w * 0.64f, h * 0.64f),
                    style = Stroke(width = sw, cap = StrokeCap.Round)
                )
                drawCircle(tint, d * 0.14f, Offset(w * 0.24f, h * 0.66f))
                drawCircle(tint, d * 0.14f, Offset(w * 0.76f, h * 0.66f))
            }
            EditorialEditionGlyphKind.STANDARD -> {
                drawCircle(color = tint, radius = d * 0.36f, center = Offset(cx, cy), style = Stroke(width = sw))
                drawCircle(color = tint, radius = d * 0.11f, center = Offset(cx, cy))
            }
        }
    }
}

/**
 * Audiophile Studio Liner Notes archival stamp glyph for the Album Credits Dossier.
 */
@Composable
private fun EditorialLinerNotesStampCanvas(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val d = min(w, h)
        if (d <= 0f) return@Canvas
        val sw = (d * 0.085f).coerceAtLeast(1.3.dp.toPx())
        val pad = d * 0.10f
        drawRoundRect(
            color = tint,
            topLeft = Offset(pad, pad),
            size = Size(w - pad * 2f, h - pad * 2f),
            cornerRadius = CornerRadius(d * 0.18f, d * 0.18f),
            style = Stroke(width = sw)
        )
        // Precision folio lines inside stamp
        drawLine(
            color = tint,
            start = Offset(w * 0.28f, h * 0.34f),
            end = Offset(w * 0.72f, h * 0.34f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint.copy(alpha = 0.78f),
            start = Offset(w * 0.28f, h * 0.52f),
            end = Offset(w * 0.72f, h * 0.52f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint.copy(alpha = 0.58f),
            start = Offset(w * 0.28f, h * 0.70f),
            end = Offset(w * 0.56f, h * 0.70f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Subtle studio Hi-Res lossless waveform emblem used inside codec spec badges.
 */
@Composable
private fun EditorialHiResSealCanvas(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val sw = (min(w, h) * 0.12f).coerceAtLeast(1.2.dp.toPx())
        val heights = floatArrayOf(0.32f, 0.78f, 0.52f, 0.92f, 0.40f)
        val step = w / heights.size
        heights.forEachIndexed { i, frac ->
            val x = step * i + step * 0.5f
            val half = h * frac * 0.44f
            drawLine(
                color = tint,
                start = Offset(x, h * 0.5f - half),
                end = Offset(x, h * 0.5f + half),
                strokeWidth = sw,
                cap = StrokeCap.Round
            )
        }
    }
}

// =================================================================================================
// SECTION 3: COMPONENT 1 — BounzeEditorialHubHeroSpotlight
// Full-bleed rounded editorial banner with ambient color-extracted gradient wash behind
// featuredArtUrl (AsyncImage), time-of-day greeting + listenerName, expressive animated
// BounzeMascotCanvas greeting pill, interactive Mood Filter Strip, and big tactile Play CTA
// + Quick Search pill. Responsive across phones, foldables, and tablets.
// =================================================================================================

@Composable
fun BounzeEditorialHubHeroSpotlight(
    greeting: String,
    listenerName: String,
    featuredTitle: String,
    featuredArtist: String,
    featuredSubtitle: String,
    featuredArtUrl: String?,
    selectedMoodId: String,
    onSelectMood: (String) -> Unit,
    onPlayFeatured: () -> Unit,
    onOpenQuickSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val surfaceSpec = remember(tokens) { resolveEditorialSurfaceSpec(tokens) }
    val activeMood = remember(selectedMoodId) { resolveEditorialMoodSpec(selectedMoodId) }
    val moodTint = if (surfaceSpec.isDark) activeMood.auraTintDark else activeMood.auraTintLight
    val view = LocalView.current

    val aura = rememberEditorialArtworkAura(
        artUrl = featuredArtUrl,
        seedKey = "$featuredTitle|$featuredArtist|${activeMood.id}",
        moodTint = moodTint,
        isDark = surfaceSpec.isDark,
        fallbackAccent = tokens.palette.accent,
        fallbackAccent2 = tokens.palette.accent2
    )

    // Interactive mascot tap reaction choreography
    var mascotTapCount by remember { mutableIntStateOf(0) }
    var showMascotReaction by remember { mutableStateOf(false) }

    LaunchedEffect(mascotTapCount) {
        if (mascotTapCount > 0) {
            showMascotReaction = true
            delay(2200L)
            showMascotReaction = false
        }
    }

    val expressiveMascotMood = remember(activeMood, mascotTapCount, showMascotReaction) {
        if (!showMascotReaction) {
            activeMood.mascotMood
        } else {
            val celebrationCycle = listOf(
                BounzyMood.EXCITED_JUMP,
                BounzyMood.DANCING_GROOVE,
                BounzyMood.VINYL_SPIN_HUG,
                BounzyMood.CELEBRATE,
                BounzyMood.SHADES_COOL
            )
            celebrationCycle[mascotTapCount % celebrationCycle.size]
        }
    }

    val cardShape = RoundedCornerShape(28.dp)
    val heroAccent = editorialEnsureLegibleAccent(
        accent = aura.highlightAccent,
        background = if (surfaceSpec.isDark) Color(0xFF13151E) else Color(0xFFF6F6FA),
        minRatio = 4.6f
    )
    val playCtaFill = if (surfaceSpec.isDark) {
        editorialAdjustHsl(aura.highlightAccent, saturationScale = 1.08f, minLightness = 0.52f, maxLightness = 0.72f)
    } else {
        editorialAdjustHsl(aura.highlightAccent, saturationScale = 1.05f, minLightness = 0.28f, maxLightness = 0.46f)
    }
    val playCtaInk = editorialBestInkOn(playCtaFill)

    val cleanGreeting = greeting.trim().ifBlank { "Good Listening" }
    val cleanListener = listenerName.trim()
    val cleanTitle = featuredTitle.trim().ifBlank { "Today's Featured Mix" }
    val cleanArtist = featuredArtist.trim().ifBlank { "BOUNZE! Editorial" }
    val cleanSubtitle = featuredSubtitle.trim().ifBlank { activeMood.tagline }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (surfaceSpec.isDark) 18.dp else 12.dp,
                shape = cardShape,
                ambientColor = aura.primaryBloom.copy(alpha = if (surfaceSpec.isDark) 0.42f else 0.24f),
                spotColor = aura.primaryBloom.copy(alpha = if (surfaceSpec.isDark) 0.48f else 0.28f)
            )
            .clip(cardShape)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        if (surfaceSpec.isDark) Color.White.copy(alpha = 0.19f) else Color.White.copy(alpha = 0.85f),
                        aura.primaryBloom.copy(alpha = if (surfaceSpec.isDark) 0.34f else 0.24f),
                        surfaceSpec.hairlineBorder
                    )
                ),
                shape = cardShape
            )
    ) {
        val isWideLayout = maxWidth >= 560.dp

        // Full-bleed live animated ambient mesh aura behind entire hero card
        BounzeEditorialAmbientAuraCanvas(
            aura = aura,
            isDark = surfaceSpec.isDark,
            baseSurface = surfaceSpec.cardSurface,
            modifier = Modifier.matchParentSize()
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (isWideLayout) 24.dp else 18.dp,
                    vertical = if (isWideLayout) 22.dp else 18.dp
                ),
            verticalArrangement = Arrangement.spacedBy(if (isWideLayout) 20.dp else 16.dp)
        ) {
            // ── TOP BAR: Editorial Time-of-Day Greeting + Interactive Mascot Pill + Quick Search Pill ──
            EditorialHeroTopBar(
                greeting = cleanGreeting,
                listenerName = cleanListener,
                activeMood = activeMood,
                mascotMood = expressiveMascotMood,
                showMascotReaction = showMascotReaction,
                mascotTapCount = mascotTapCount,
                aura = aura,
                heroAccent = heroAccent,
                surfaceSpec = surfaceSpec,
                tokens = tokens,
                isWideLayout = isWideLayout,
                onTapMascot = {
                    performEditorialHaptic(view, strong = false)
                    mascotTapCount++
                },
                onOpenQuickSearch = {
                    performEditorialHaptic(view, strong = false)
                    onOpenQuickSearch()
                }
            )

            // ── CENTER STAGE: Ambient Album Art Sleeve + Editorial Copy + Big Tactile Play CTA ──
            if (isWideLayout) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EditorialHeroFeaturedCopyColumn(
                        kicker = activeMood.kicker,
                        title = cleanTitle,
                        artist = cleanArtist,
                        subtitle = cleanSubtitle,
                        heroAccent = heroAccent,
                        secondaryTint = aura.secondaryBloom,
                        playCtaFill = playCtaFill,
                        playCtaInk = playCtaInk,
                        surfaceSpec = surfaceSpec,
                        tokens = tokens,
                        isWideLayout = true,
                        onPlayFeatured = {
                            performEditorialHaptic(view, strong = true)
                            onPlayFeatured()
                        },
                        onOpenQuickSearch = {
                            performEditorialHaptic(view, strong = false)
                            onOpenQuickSearch()
                        },
                        modifier = Modifier.weight(1.15f)
                    )

                    EditorialHeroArtworkShowcase(
                        artUrl = featuredArtUrl,
                        title = cleanTitle,
                        artist = cleanArtist,
                        aura = aura,
                        heroAccent = heroAccent,
                        surfaceSpec = surfaceSpec,
                        tokens = tokens,
                        sleeveSize = 188.dp,
                        onClick = {
                            performEditorialHaptic(view, strong = true)
                            onPlayFeatured()
                        },
                        modifier = Modifier.width(224.dp)
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EditorialHeroArtworkShowcase(
                        artUrl = featuredArtUrl,
                        title = cleanTitle,
                        artist = cleanArtist,
                        aura = aura,
                        heroAccent = heroAccent,
                        surfaceSpec = surfaceSpec,
                        tokens = tokens,
                        sleeveSize = 114.dp,
                        onClick = {
                            performEditorialHaptic(view, strong = true)
                            onPlayFeatured()
                        },
                        modifier = Modifier.width(132.dp)
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        EditorialKickerPill(
                            text = activeMood.kicker,
                            accentColor = heroAccent,
                            isDark = surfaceSpec.isDark,
                            tokens = tokens
                        )

                        Text(
                            text = cleanTitle,
                            color = surfaceSpec.primaryInk,
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp,
                            lineHeight = 23.sp,
                            letterSpacing = (-0.4).sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = cleanArtist,
                            color = heroAccent,
                            fontFamily = tokens.bodyFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )

                        Text(
                            text = cleanSubtitle,
                            color = surfaceSpec.secondaryInk,
                            fontFamily = tokens.bodyFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Compact action row: Big Tactile Play CTA + Acoustic Pulse Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EditorialTactilePlayButton(
                        label = "Play Featured",
                        fillColor = playCtaFill,
                        inkColor = playCtaInk,
                        tokens = tokens,
                        onClick = {
                            performEditorialHaptic(view, strong = true)
                            onPlayFeatured()
                        },
                        modifier = Modifier.weight(1f)
                    )

                    EditorialQuickSearchPill(
                        label = "Search",
                        surfaceSpec = surfaceSpec,
                        heroAccent = heroAccent,
                        tokens = tokens,
                        compact = false,
                        onClick = {
                            performEditorialHaptic(view, strong = false)
                            onOpenQuickSearch()
                        }
                    )
                }
            }

            // Hairline architectural divider before Mood Filter Strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                surfaceSpec.hairlineBorder,
                                aura.primaryBloom.copy(alpha = if (surfaceSpec.isDark) 0.30f else 0.22f),
                                surfaceSpec.hairlineBorder,
                                Color.Transparent
                            )
                        )
                    )
            )

            // ── BOTTOM STRIP: Interactive 7-Mood Filter Strip ──
            EditorialHeroMoodFilterStrip(
                selectedMoodId = activeMood.id,
                surfaceSpec = surfaceSpec,
                tokens = tokens,
                onSelectMood = { moodId ->
                    performEditorialHaptic(view, strong = false)
                    onSelectMood(moodId)
                }
            )
        }
    }
}

@Composable
private fun EditorialHeroTopBar(
    greeting: String,
    listenerName: String,
    activeMood: BounzeEditorialMoodSpec,
    mascotMood: BounzyMood,
    showMascotReaction: Boolean,
    mascotTapCount: Int,
    aura: BounzeEditorialAuraPalette,
    heroAccent: Color,
    surfaceSpec: BounzeEditorialSurfaceSpec,
    tokens: OrngThemeTokens,
    isWideLayout: Boolean,
    onTapMascot: () -> Unit,
    onOpenQuickSearch: () -> Unit
) {
    val mascotInteraction = remember { MutableInteractionSource() }
    val mascotPressed by mascotInteraction.collectIsPressedAsState()
    val mascotScale by animateFloatAsState(
        targetValue = if (mascotPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 540f),
        label = "mascot_pill_scale"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Time-of-day editorial greeting lockup
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(heroAccent)
                )
                Text(
                    text = greeting.uppercase(),
                    color = surfaceSpec.mutedInk,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                    letterSpacing = 1.4.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }

            Text(
                text = if (listenerName.isNotBlank()) listenerName else "Your Soundstage",
                color = surfaceSpec.primaryInk,
                fontFamily = tokens.displayFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (isWideLayout) 25.sp else 21.sp,
                letterSpacing = (-0.4).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
        }

        // Right: Expressive animated BounzeMascotCanvas greeting pill (+ quick search icon on wide layout)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val mascotPillBg = if (surfaceSpec.isDark) {
                Color.White.copy(alpha = 0.10f)
            } else {
                Color.White.copy(alpha = 0.80f)
            }
            val mascotPillBorder = if (showMascotReaction) {
                heroAccent.copy(alpha = 0.72f)
            } else {
                surfaceSpec.strongBorder
            }

            Row(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = mascotScale
                        scaleY = mascotScale
                    }
                    .clip(RoundedCornerShape(999.dp))
                    .background(mascotPillBg)
                    .border(1.dp, mascotPillBorder, RoundedCornerShape(999.dp))
                    .clickable(
                        interactionSource = mascotInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = onTapMascot
                    )
                    .padding(start = 6.dp, end = 12.dp, top = 4.dp, bottom = 4.dp)
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = 0.76f,
                            stiffness = 400f
                        )
                    )
                    .semantics {
                        contentDescription = "BOUNZY mascot mood pill: ${activeMood.mascotReactionLine}"
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    aura.primaryBloom.copy(alpha = if (surfaceSpec.isDark) 0.42f else 0.25f),
                                    Color.Transparent
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    BounzeMascotCanvas(
                        mood = mascotMood,
                        accentColor = aura.highlightAccent,
                        secondaryColor = aura.secondaryBloom,
                        forceLightRim = surfaceSpec.isDark,
                        beatPulse = if (showMascotReaction) 0.78f else 0.22f,
                        energy = if (showMascotReaction) 0.85f else 0.48f,
                        choreoSeed = mascotTapCount + activeMood.id.hashCode(),
                        modifier = Modifier.size(30.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    Text(
                        text = if (showMascotReaction) "BOUNZY!" else activeMood.label.uppercase(),
                        color = heroAccent,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 9.sp,
                        letterSpacing = 0.9.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (showMascotReaction) "LET'S SPIN" else activeMood.mascotReactionLine,
                        color = surfaceSpec.primaryInk,
                        fontFamily = tokens.bodyFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (isWideLayout) {
                EditorialQuickSearchPill(
                    label = "Quick Search",
                    surfaceSpec = surfaceSpec,
                    heroAccent = heroAccent,
                    tokens = tokens,
                    compact = false,
                    onClick = onOpenQuickSearch
                )
            }
        }
    }
}

@Composable
private fun EditorialHeroArtworkShowcase(
    artUrl: String?,
    title: String,
    artist: String,
    aura: BounzeEditorialAuraPalette,
    heroAccent: Color,
    surfaceSpec: BounzeEditorialSurfaceSpec,
    tokens: OrngThemeTokens,
    sleeveSize: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.64f, stiffness = 500f),
        label = "hero_art_press"
    )
    val sleeveShape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .height(sleeveSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        // Soft ambient color halo directly behind sleeve
        Box(
            modifier = Modifier
                .size(sleeveSize)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                aura.primaryBloom.copy(alpha = if (surfaceSpec.isDark) 0.56f else 0.34f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = size.maxDimension * 0.72f
                        )
                    )
                }
        )

        // Subtle peeking vinyl pressing behind right edge of sleeve
        BounzeEditorialPeekingVinylDisc(
            labelAccent = aura.highlightAccent,
            isSpinning = true,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(sleeveSize * 0.84f)
                .offset(x = (-2).dp)
        )

        // Main Square Album Sleeve Frame
        Box(
            modifier = Modifier
                .size(sleeveSize)
                .shadow(
                    elevation = if (surfaceSpec.isDark) 14.dp else 10.dp,
                    shape = sleeveShape,
                    ambientColor = Color.Black.copy(alpha = 0.45f),
                    spotColor = aura.primaryBloom.copy(alpha = 0.45f)
                )
                .clip(sleeveShape)
                .background(surfaceSpec.elevatedSurface)
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = if (surfaceSpec.isDark) 0.22f else 0.70f),
                    shape = sleeveShape
                )
        ) {
            BounzeEditorialVinylSleeveCanvas(
                primaryColor = aura.primaryBloom,
                secondaryColor = aura.secondaryBloom,
                monogram = editorialInitials(title.ifBlank { artist }),
                isDark = surfaceSpec.isDark,
                modifier = Modifier.fillMaxSize()
            )

            if (!artUrl.isNullOrBlank()) {
                val request = remember(artUrl, context) {
                    ImageRequest.Builder(context)
                        .data(artUrl)
                        .crossfade(320)
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = "$title artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Subtle specular sleeve glass rim
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.White.copy(alpha = 0.14f),
                                0.24f to Color.Transparent,
                                0.76f to Color.Transparent,
                                1.0f to Color.Black.copy(alpha = 0.28f)
                            )
                        )
                    )
            )

            // Crisp miniature floating play badge on bottom-left corner of artwork
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(0xCC0D0F16))
                    .border(1.dp, Color.White.copy(alpha = 0.26f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun EditorialHeroFeaturedCopyColumn(
    kicker: String,
    title: String,
    artist: String,
    subtitle: String,
    heroAccent: Color,
    secondaryTint: Color,
    playCtaFill: Color,
    playCtaInk: Color,
    surfaceSpec: BounzeEditorialSurfaceSpec,
    tokens: OrngThemeTokens,
    isWideLayout: Boolean,
    onPlayFeatured: () -> Unit,
    onOpenQuickSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        EditorialKickerPill(
            text = kicker,
            accentColor = heroAccent,
            isDark = surfaceSpec.isDark,
            tokens = tokens
        )

        Text(
            text = title,
            color = surfaceSpec.primaryInk,
            fontFamily = tokens.displayFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = if (isWideLayout) 28.sp else 22.sp,
            lineHeight = if (isWideLayout) 32.sp else 26.sp,
            letterSpacing = (-0.6).sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = artist,
                color = heroAccent,
                fontFamily = tokens.bodyFont,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
                softWrap = false,
            )

            BounzeEditorialAcousticRibbonCanvas(
                tint = heroAccent,
                secondaryTint = secondaryTint,
                barCount = 18,
                animateMotion = true,
                modifier = Modifier
                    .width(64.dp)
                    .height(14.dp)
            )
        }

        Text(
            text = subtitle,
            color = surfaceSpec.secondaryInk,
            fontFamily = tokens.bodyFont,
            fontWeight = FontWeight.Medium,
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(2.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EditorialTactilePlayButton(
                label = "Play Featured",
                fillColor = playCtaFill,
                inkColor = playCtaInk,
                tokens = tokens,
                onClick = onPlayFeatured,
                modifier = Modifier.widthIn(min = 176.dp)
            )

            EditorialQuickSearchPill(
                label = "Explore",
                surfaceSpec = surfaceSpec,
                heroAccent = heroAccent,
                tokens = tokens,
                compact = false,
                onClick = onOpenQuickSearch
            )
        }
    }
}

@Composable
private fun EditorialKickerPill(
    text: String,
    accentColor: Color,
    isDark: Boolean,
    tokens: OrngThemeTokens
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(accentColor.copy(alpha = if (isDark) 0.16f else 0.11f))
            .border(
                width = 1.dp,
                color = accentColor.copy(alpha = if (isDark) 0.36f else 0.28f),
                shape = RoundedCornerShape(999.dp)
            )
            .padding(horizontal = 9.dp, vertical = 3.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(11.dp)
        )
        Text(
            text = text,
            color = accentColor,
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 9.5.sp,
            letterSpacing = 1.0.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
        )
    }
}

@Composable
private fun EditorialTactilePlayButton(
    label: String,
    fillColor: Color,
    inkColor: Color,
    tokens: OrngThemeTokens,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = 560f),
        label = "play_cta_scale"
    )
    val pillShape = RoundedCornerShape(999.dp)

    Box(
        modifier = modifier
            .height(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = 8.dp,
                shape = pillShape,
                ambientColor = fillColor.copy(alpha = 0.40f),
                spotColor = fillColor.copy(alpha = 0.48f)
            )
            .clip(pillShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        editorialBlend(fillColor, Color.White, 0.12f),
                        fillColor
                    )
                )
            )
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.24f),
                shape = pillShape
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = inkColor,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                color = inkColor,
                fontFamily = tokens.bodyFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.5.sp,
                letterSpacing = 0.15.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EditorialQuickSearchPill(
    label: String,
    surfaceSpec: BounzeEditorialSurfaceSpec,
    heroAccent: Color,
    tokens: OrngThemeTokens,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.60f, stiffness = 540f),
        label = "quick_search_scale"
    )
    val pillShape = RoundedCornerShape(999.dp)
    val bg = if (surfaceSpec.isDark) {
        Color.White.copy(alpha = 0.11f)
    } else {
        Color.White.copy(alpha = 0.84f)
    }

    Row(
        modifier = modifier
            .height(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(pillShape)
            .background(bg)
            .border(1.dp, surfaceSpec.strongBorder, pillShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = if (compact) 14.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        EditorialSearchLensGlyph(
            tint = heroAccent,
            modifier = Modifier.size(16.dp)
        )
        if (!compact) {
            Text(
                text = label,
                color = surfaceSpec.primaryInk,
                fontFamily = tokens.bodyFont,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EditorialHeroMoodFilterStrip(
    selectedMoodId: String,
    surfaceSpec: BounzeEditorialSurfaceSpec,
    tokens: OrngThemeTokens,
    onSelectMood: (String) -> Unit
) {
    val listState = rememberLazyListState()

    LaunchedEffect(selectedMoodId) {
        val index = EditorialMoodCatalog.indexOfFirst { it.id == selectedMoodId }
        if (index >= 0) {
            runCatching { listState.animateScrollToItem(index = (index - 1).coerceAtLeast(0)) }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "MOOD CHANNELS",
                color = surfaceSpec.mutedInk,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.4.sp
            )
            Text(
                text = "${EditorialMoodCatalog.size} PRESETS",
                color = surfaceSpec.mutedInk,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 9.5.sp,
                letterSpacing = 0.8.sp
            )
        }

        LazyRow(
            state = listState,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(end = 4.dp)
        ) {
            items(
                items = EditorialMoodCatalog,
                key = { it.id }
            ) { mood ->
                val isSelected = mood.id == selectedMoodId
                EditorialMoodChip(
                    mood = mood,
                    isSelected = isSelected,
                    surfaceSpec = surfaceSpec,
                    tokens = tokens,
                    onClick = { onSelectMood(mood.id) }
                )
            }
        }
    }
}

@Composable
private fun EditorialMoodChip(
    mood: BounzeEditorialMoodSpec,
    isSelected: Boolean,
    surfaceSpec: BounzeEditorialSurfaceSpec,
    tokens: OrngThemeTokens,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.60f, stiffness = 540f),
        label = "mood_chip_scale_${mood.id}"
    )

    val activeFill = if (surfaceSpec.isDark) mood.auraTintDark else mood.auraTintLight
    val activeInk = editorialBestInkOn(activeFill)
    val inactiveFill = if (surfaceSpec.isDark) {
        Color.White.copy(alpha = 0.085f)
    } else {
        Color.White.copy(alpha = 0.76f)
    }

    val containerColor by animateColorAsState(
        targetValue = if (isSelected) activeFill else inactiveFill,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "mood_bg_${mood.id}"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) activeInk else surfaceSpec.primaryInk,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "mood_ink_${mood.id}"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) {
            editorialBlend(activeFill, Color.White, 0.25f)
        } else {
            surfaceSpec.hairlineBorder
        },
        animationSpec = tween(durationMillis = 240),
        label = "mood_border_${mood.id}"
    )
    val glyphTint = if (isSelected) {
        activeInk
    } else {
        editorialEnsureLegibleAccent(
            accent = activeFill,
            background = if (surfaceSpec.isDark) Color(0xFF1A1C26) else Color(0xFFF6F6FA),
            minRatio = 4.2f
        )
    }

    Row(
        modifier = Modifier
            .height(36.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(999.dp))
            .background(containerColor)
            .border(
                width = if (isSelected) 1.25.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(999.dp)
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        EditorialMoodGlyph(
            kind = mood.glyphKind,
            tint = glyphTint,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = mood.label,
            color = contentColor,
            fontFamily = tokens.bodyFont,
            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
            fontSize = 12.5.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// =================================================================================================
// SECTION 4: COMPONENT 2 — BounzeEditorialExpandableAboutArtistCard
// True full-bleed artist photography card (AsyncImage with smooth multi-stop vertical editorial
// scrim so white text is 100% crisp), "ABOUT ARTIST" masthead, Origin / Active Years / Listener
// stats pills, clean 3-line biography preview with smooth "Read More" / "Show Less" animated
// expansion revealing the full editorial dossier.
// =================================================================================================

@Composable
fun BounzeEditorialExpandableAboutArtistCard(
    artistName: String,
    heroImageModel: Any?,
    editorialBio: String,
    originOrGenre: String = "",
    activeYears: String = "",
    monthlyListenersLabel: String = "",
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val surfaceSpec = remember(tokens, accentColor) {
        resolveEditorialSurfaceSpec(tokens, overrideAccent = accentColor)
    }
    val context = LocalContext.current
    val view = LocalView.current

    var isExpanded by remember(artistName, editorialBio) { mutableStateOf(false) }

    val cleanArtist = artistName.trim().ifBlank { "Artist" }
    val cleanBio = editorialBio.trim()
    val cleanOrigin = originOrGenre.trim()
    val cleanYears = activeYears.trim()
    val cleanListeners = monthlyListenersLabel.trim()

    val statPills = remember(cleanOrigin, cleanYears, cleanListeners) {
        buildList {
            if (cleanListeners.isNotBlank()) add(Triple("LISTENERS", cleanListeners, 0))
            if (cleanOrigin.isNotBlank()) add(Triple("ORIGIN / SOUND", cleanOrigin, 1))
            if (cleanYears.isNotBlank()) add(Triple("ACTIVE ERA", cleanYears, 2))
        }
    }

    val chevronDeg by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "about_artist_chevron"
    )
    val toggleInteraction = remember { MutableInteractionSource() }
    val togglePressed by toggleInteraction.collectIsPressedAsState()
    val toggleScale by animateFloatAsState(
        targetValue = if (togglePressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 540f),
        label = "about_artist_toggle_scale"
    )

    // Calibrated deep obsidian editorial tone tinted subtly by artist accentColor
    val deepInkTint = remember(accentColor) {
        editorialBlend(Color(0xFF0A0B10), accentColor, 0.14f)
    }
    val onScrimAccent = remember(accentColor, deepInkTint) {
        editorialEnsureLegibleAccent(accentColor, deepInkTint, minRatio = 5.0f)
    }
    val cardShape = RoundedCornerShape(26.dp)

    // Extract a crisp pull-quote sentence when biography has multiple sentences
    val editorialExcerpt = remember(cleanBio) {
        val firstSentenceEnd = cleanBio.indexOfAny(charArrayOf('.', '!', '?'))
        if (firstSentenceEnd in 24..140) {
            cleanBio.substring(0, firstSentenceEnd + 1).trim()
        } else {
            ""
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (surfaceSpec.isDark) 18.dp else 12.dp,
                shape = cardShape,
                ambientColor = accentColor.copy(alpha = 0.28f),
                spotColor = Color.Black.copy(alpha = 0.36f)
            )
            .clip(cardShape)
            .background(deepInkTint)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.24f),
                        accentColor.copy(alpha = 0.35f),
                        Color.White.copy(alpha = 0.10f)
                    )
                ),
                shape = cardShape
            )
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = 340f
                )
            )
    ) {
        val isWide = maxWidth >= 560.dp
        val portraitHeight = if (isWide) 356.dp else 306.dp

        Column(modifier = Modifier.fillMaxWidth()) {
            // ── FULL-BLEED ARTIST PHOTOGRAPHY STAGE ──
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(portraitHeight)
            ) {
                // Studio art-directed fallback always sits beneath AsyncImage
                BounzeEditorialPortraitStageCanvas(
                    accentColor = accentColor,
                    artistName = cleanArtist,
                    modifier = Modifier.fillMaxSize()
                )

                if (heroImageModel != null) {
                    val request = remember(heroImageModel, context) {
                        ImageRequest.Builder(context)
                            .data(heroImageModel)
                            .crossfade(360)
                            .build()
                    }
                    AsyncImage(
                        model = request,
                        contentDescription = "$cleanArtist editorial portrait",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Multi-stop smooth vertical editorial scrim guaranteeing WCAG AAA white legibility
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.00f to Color.Black.copy(alpha = 0.42f),
                                    0.22f to Color.Black.copy(alpha = 0.10f),
                                    0.46f to Color.Black.copy(alpha = 0.18f),
                                    0.68f to deepInkTint.copy(alpha = 0.72f),
                                    0.86f to deepInkTint.copy(alpha = 0.94f),
                                    1.00f to deepInkTint
                                )
                            )
                        )
                )

                // Top Masthead Overlay Row: "ABOUT ARTIST" + Artist Monogram Crest
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0x990B0D14))
                            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 11.dp, vertical = 5.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(10.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(onScrimAccent)
                        )
                        Text(
                            text = "ABOUT ARTIST",
                            color = Color(0xFFFAFAFC),
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.sp,
                            letterSpacing = 1.5.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        EditorialVerifiedSealGlyph(
                            fillColor = onScrimAccent,
                            checkColor = editorialBestInkOn(onScrimAccent),
                            modifier = Modifier.size(13.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0x880B0D14))
                            .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = editorialInitials(cleanArtist),
                            color = Color(0xFFF5F6FA),
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            letterSpacing = 0.6.sp
                        )
                    }
                }

                // Bottom Portrait Overlay: Artist Display Lockup + Editorial Stats Strip
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = cleanArtist,
                        color = Color(0xFFFFFFFF),
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (isWide) 32.sp else 26.sp,
                        lineHeight = if (isWide) 36.sp else 30.sp,
                        letterSpacing = (-0.6).sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (statPills.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            statPills.forEach { (_, value, kind) ->
                                EditorialArtistStatGlassPill(
                                    value = value,
                                    accentColor = onScrimAccent,
                                    iconKind = kind,
                                    tokens = tokens
                                )
                            }
                        }
                    }
                }
            }

            // ── EXPANDABLE EDITORIAL BIOGRAPHY & FULL DOSSIER BODY ──
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(deepInkTint)
                    .padding(horizontal = 20.dp)
                    .padding(top = 4.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Accent editorial rule
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(onScrimAccent)
                    )
                    Text(
                        text = if (isExpanded) "FULL EDITORIAL DOSSIER" else "EDITORIAL NOTES",
                        color = Color(0xFFC5C9D8),
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.4.sp
                    )
                }

                // Biography text: crisp 3-line preview when collapsed, complete dossier when expanded
                Text(
                    text = cleanBio,
                    color = Color(0xFFF2F4FA),
                    fontFamily = tokens.bodyFont,
                    fontWeight = FontWeight.Normal,
                    fontSize = 14.5.sp,
                    lineHeight = 22.sp,
                    maxLines = if (isExpanded) Int.MAX_VALUE else 3,
                    overflow = TextOverflow.Ellipsis
                )

                // Expanded Editorial Dossier Details: Pull-quote + Structured Artist Profile Fact Grid
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = fadeIn(tween(260)) + expandVertically(
                        animationSpec = spring(dampingRatio = 0.80f, stiffness = 360f)
                    ),
                    exit = fadeOut(tween(180)) + shrinkVertically(
                        animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (editorialExcerpt.isNotBlank() && cleanBio.length > editorialExcerpt.length + 24) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(alpha = 0.06f))
                                    .border(1.dp, onScrimAccent.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(42.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(onScrimAccent)
                                )
                                Text(
                                    text = "“$editorialExcerpt”",
                                    color = Color(0xFFE7EAF5),
                                    fontFamily = tokens.bodyFont,
                                    fontWeight = FontWeight.Medium,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        if (statPills.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color.White.copy(alpha = 0.055f))
                                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "ARTIST PROFILE SHEET",
                                    color = onScrimAccent,
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp,
                                    letterSpacing = 1.3.sp
                                )

                                statPills.forEachIndexed { index, (label, value, _) ->
                                    if (index > 0) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(1.dp)
                                                .background(Color.White.copy(alpha = 0.08f))
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = label,
                                            color = Color(0xFFB4B9CB),
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 10.5.sp,
                                            letterSpacing = 0.9.sp
                                        )
                                        Text(
                                            text = value,
                                            color = Color(0xFFFFFFFF),
                                            fontFamily = tokens.bodyFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            textAlign = TextAlign.End,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(start = 12.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Subtle acoustic editorial signature bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "BOUNZE! EDITORIAL ARCHIVE",
                                color = Color(0xFF9EA4B8),
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 9.5.sp,
                                letterSpacing = 1.2.sp
                            )
                            BounzeEditorialAcousticRibbonCanvas(
                                tint = onScrimAccent,
                                secondaryTint = Color.White.copy(alpha = 0.65f),
                                barCount = 16,
                                animateMotion = false,
                                modifier = Modifier
                                    .width(56.dp)
                                    .height(12.dp)
                            )
                        }
                    }
                }

                // Smooth "Read More" / "Show Less" pill toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = toggleScale
                                scaleY = toggleScale
                            }
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                            .border(
                                width = 1.dp,
                                color = if (isExpanded) onScrimAccent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(999.dp)
                            )
                            .clickable(
                                interactionSource = toggleInteraction,
                                indication = null,
                                role = Role.Button
                            ) {
                                performEditorialHaptic(view, strong = false)
                                isExpanded = !isExpanded
                            }
                            .padding(horizontal = 15.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isExpanded) "Show Less" else "Read More",
                            color = Color(0xFFFFFFFF),
                            fontFamily = tokens.bodyFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        EditorialChevronGlyph(
                            tint = onScrimAccent,
                            rotationDegrees = chevronDeg,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    if (!isExpanded && cleanBio.length > 140) {
                        val approxReadSec = ((cleanBio.split(" ").size / 3.2f).roundToInt()).coerceAtLeast(10)
                        Text(
                            text = "${approxReadSec}s READ",
                            color = Color(0xFF9EA4B8),
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            letterSpacing = 0.9.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialArtistStatGlassPill(
    value: String,
    accentColor: Color,
    iconKind: Int,
    tokens: OrngThemeTokens
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0xA610131C))
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(999.dp))
            .padding(horizontal = 11.dp, vertical = 5.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        when (iconKind) {
            0 -> Icon(
                imageVector = Icons.Rounded.Headphones,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(13.dp)
            )
            1 -> Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(13.dp)
            )
            else -> Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(13.dp)
            )
        }
        Text(
            text = value,
            color = Color(0xFFFAFAFC),
            fontFamily = tokens.bodyFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
        )
    }
}

// =================================================================================================
// SECTION 5: COMPONENT 3 — BounzeEditorialAlbumVersionsCarousel
// Crisp horizontal carousel of Alternate Editions (Deluxe, Remastered, Instrumental, Live,
// Expanded, Standard) with subtle vinyl-sleeve elevation, peeking spinning vinyl pressing on
// the active edition, curated year & edition badge pills, and an active indicator ring.
// =================================================================================================

@Composable
fun BounzeEditorialAlbumVersionsCarousel(
    versions: List<BounzeAlbumVersionOption>,
    activeVersionId: String,
    onSelectVersion: (BounzeAlbumVersionOption) -> Unit,
    modifier: Modifier = Modifier
) {
    if (versions.isEmpty()) return

    val tokens = LocalOrngTokens.current
    val surfaceSpec = remember(tokens) { resolveEditorialSurfaceSpec(tokens) }
    val view = LocalView.current
    val listState = rememberLazyListState()

    val activeVersion = remember(versions, activeVersionId) {
        versions.firstOrNull { it.id == activeVersionId } ?: versions.first()
    }

    LaunchedEffect(activeVersionId, versions.size) {
        val activeIdx = versions.indexOfFirst { it.id == activeVersionId }
        if (activeIdx >= 0) {
            runCatching { listState.animateScrollToItem(index = activeIdx) }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val isWide = maxWidth >= 560.dp
        val sleeveDim = if (isWide) 172.dp else 148.dp

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ── SECTION HEADER: Masthead + Edition Count + Active Edition Pill ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Album,
                            contentDescription = null,
                            tint = surfaceSpec.legibleAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "OTHER EDITIONS",
                            color = surfaceSpec.mutedInk,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.5.sp,
                            letterSpacing = 1.4.sp
                        )
                    }
                    Text(
                        text = "Pressings & Alternate Versions",
                        color = surfaceSpec.primaryInk,
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (isWide) 20.sp else 18.sp,
                        letterSpacing = (-0.3).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }

                // Active edition count & status pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(surfaceSpec.subtlePillSurface)
                        .border(1.dp, surfaceSpec.hairlineBorder, RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(surfaceSpec.legibleAccent)
                    )
                    Text(
                        text = "${versions.size} ${if (versions.size == 1) "EDITION" else "EDITIONS"}",
                        color = surfaceSpec.secondaryInk,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp
                    )
                }
            }

            // ── HORIZONTAL VINYL-SLEEVE CAROUSEL ──
            LazyRow(
                state = listState,
                horizontalArrangement = Arrangement.spacedBy(if (isWide) 18.dp else 14.dp),
                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp)
            ) {
                items(
                    items = versions,
                    key = { it.id }
                ) { option ->
                    val isActive = option.id == activeVersion.id
                    EditorialAlbumVersionSleeveCard(
                        option = option,
                        isActive = isActive,
                        sleeveDim = sleeveDim,
                        surfaceSpec = surfaceSpec,
                        tokens = tokens,
                        onClick = {
                            performEditorialHaptic(view, strong = !isActive)
                            onSelectVersion(option)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorialAlbumVersionSleeveCard(
    option: BounzeAlbumVersionOption,
    isActive: Boolean,
    sleeveDim: Dp,
    surfaceSpec: BounzeEditorialSurfaceSpec,
    tokens: OrngThemeTokens,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 520f),
        label = "version_card_scale_${option.id}"
    )

    val visual = remember(option.badge, surfaceSpec.legibleAccent) {
        resolveEditorialEditionVisual(option.badge, surfaceSpec.legibleAccent)
    }
    val ringColor = editorialEnsureLegibleAccent(
        accent = visual.ringTint,
        background = surfaceSpec.cardSurface,
        minRatio = 3.8f
    )
    val badgeBg = if (surfaceSpec.isDark) visual.pillBgDark else visual.pillBgLight
    val badgeInk = if (surfaceSpec.isDark) visual.pillInkDark else visual.pillInkLight

    val vinylPeekOffset by animateDpAsState(
        targetValue = if (isActive) 22.dp else 6.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
        label = "vinyl_peek_${option.id}"
    )
    val cardBorderColor by animateColorAsState(
        targetValue = if (isActive) ringColor.copy(alpha = 0.72f) else surfaceSpec.hairlineBorder,
        animationSpec = tween(durationMillis = 280),
        label = "version_border_${option.id}"
    )
    val cardSurfaceFill by animateColorAsState(
        targetValue = if (isActive) {
            editorialBlend(surfaceSpec.cardSurface, ringColor, if (surfaceSpec.isDark) 0.11f else 0.06f)
        } else {
            surfaceSpec.cardSurface
        },
        animationSpec = tween(durationMillis = 280),
        label = "version_bg_${option.id}"
    )

    val outerShape = RoundedCornerShape(20.dp)
    val sleeveShape = RoundedCornerShape(14.dp)
    val cardWidth = sleeveDim + 34.dp

    Column(
        modifier = Modifier
            .width(cardWidth)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (isActive) 12.dp else 4.dp,
                shape = outerShape,
                ambientColor = if (isActive) ringColor.copy(alpha = 0.34f) else Color.Black.copy(alpha = 0.14f),
                spotColor = if (isActive) ringColor.copy(alpha = 0.42f) else Color.Black.copy(alpha = 0.18f)
            )
            .clip(outerShape)
            .background(cardSurfaceFill)
            .border(
                width = if (isActive) 1.5.dp else 1.dp,
                color = cardBorderColor,
                shape = outerShape
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // ── VINYL-SLEEVE ARTWORK STAGE WITH PEEKING VINYL DISC ──
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(sleeveDim),
            contentAlignment = Alignment.CenterStart
        ) {
            // Peeking vinyl record disc slides smoothly out when edition is active
            BounzeEditorialPeekingVinylDisc(
                labelAccent = visual.ringTint,
                isSpinning = isActive,
                modifier = Modifier
                    .size(sleeveDim * 0.86f)
                    .align(Alignment.CenterStart)
                    .offset(x = (sleeveDim * 0.14f) + vinylPeekOffset)
            )

            // Outer active indicator ring + square album sleeve
            Box(
                modifier = Modifier
                    .size(sleeveDim)
                    .shadow(
                        elevation = if (isActive) 10.dp else 5.dp,
                        shape = sleeveShape,
                        ambientColor = Color.Black.copy(alpha = 0.45f),
                        spotColor = ringColor.copy(alpha = 0.35f)
                    )
                    .clip(sleeveShape)
                    .background(surfaceSpec.elevatedSurface)
                    .border(
                        width = if (isActive) 2.2.dp else 1.dp,
                        color = if (isActive) ringColor else Color.White.copy(alpha = if (surfaceSpec.isDark) 0.16f else 0.72f),
                        shape = sleeveShape
                    )
            ) {
                BounzeEditorialVinylSleeveCanvas(
                    primaryColor = visual.ringTint,
                    secondaryColor = editorialAdjustHsl(visual.ringTint, lightnessDelta = -0.18f),
                    monogram = editorialInitials(option.title),
                    isDark = surfaceSpec.isDark,
                    modifier = Modifier.fillMaxSize()
                )

                if (!option.artUrl.isNullOrBlank()) {
                    val req = remember(option.artUrl, context) {
                        ImageRequest.Builder(context)
                            .data(option.artUrl)
                            .crossfade(280)
                            .build()
                    }
                    AsyncImage(
                        model = req,
                        contentDescription = "${option.title} (${visual.displayLabel})",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Subtle top & bottom photographic edge protection
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Black.copy(alpha = 0.30f),
                                    0.32f to Color.Transparent,
                                    0.68f to Color.Transparent,
                                    1.0f to Color.Black.copy(alpha = 0.38f)
                                )
                            )
                        )
                )

                // Top-left curated Edition Badge Pill
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(7.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(badgeBg.copy(alpha = 0.94f))
                        .border(0.8.dp, badgeInk.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 6.5.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    EditorialEditionGlyph(
                        kind = visual.kind,
                        tint = badgeInk,
                        modifier = Modifier.size(10.dp)
                    )
                    Text(
                        text = visual.displayLabel,
                        color = badgeInk,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 8.5.sp,
                        letterSpacing = 0.7.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Bottom-right Active Selection Seal
                if (isActive) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(7.dp)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(ringColor)
                            .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Active edition",
                            tint = editorialBestInkOn(ringColor),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        // ── EDITION METADATA FOOTER ──
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = option.title.ifBlank { "Album Edition" },
                color = if (isActive) surfaceSpec.primaryInk else surfaceSpec.primaryInk.copy(alpha = 0.92f),
                fontFamily = tokens.bodyFont,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                lineHeight = 17.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )

            Text(
                text = option.subtitle.ifBlank { visual.displayLabel },
                color = surfaceSpec.mutedInk,
                fontFamily = tokens.bodyFont,
                fontWeight = FontWeight.Medium,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Year pill
                val cleanYear = option.year.trim().ifBlank { "ARCHIVE" }
                Text(
                    text = cleanYear,
                    color = if (isActive) ringColor else surfaceSpec.mutedInk,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.5.sp,
                    letterSpacing = 0.8.sp
                )

                Text(
                    text = if (isActive) "ACTIVE" else "SELECT",
                    color = if (isActive) ringColor else surfaceSpec.mutedInk.copy(alpha = 0.80f),
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp,
                    letterSpacing = 0.9.sp
                )
            }

            // Active selection indicator underline bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 3.dp)
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (isActive) ringColor else surfaceSpec.hairlineBorder)
            )
        }
    }
}
