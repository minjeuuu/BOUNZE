package com.example.orng.ui.studio

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.audio.AudioTelemetry
import com.example.ui.theme.LocalOrngTokens
import com.example.ui.theme.OrngThemeTokens
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// =================================================================================================
// BOUNZE! STUDIO BROADCAST RADIO & LIVE TV CINEMA REDESIGN
// Precision optical-glass FM/DAB+/SW receiver console, tactile streaming directory cards,
// Smart-TV broadcast master control bar, EPG category ribbon, and live RF signal meter.
// Adapts strictly to Light and Dark BOUNZE! theme tokens with verified WCAG contrast ratios.
// =================================================================================================

// -------------------------------------------------------------------------------------------------
// SECTION 1: BROADCAST THEME & WCAG CONTRAST ENGINE
// -------------------------------------------------------------------------------------------------

@Immutable
private data class BroadcastStudioColors(
    val isDark: Boolean,
    val chassisSurface: Color,
    val chassisSurfaceElevated: Color,
    val chassisSubtleFill: Color,
    val chassisBorder: Color,
    val chassisBorderStrong: Color,
    val chassisShadow: Color,
    val chassisBezelHighlight: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkTertiary: Color,
    val accent: Color,
    val accentSecondary: Color,
    val onAccent: Color,
    val activeGlow: Color,
    val activeSurface: Color,
    // Dedicated optical glass cavity palette (always deep studio obsidian so illuminated scales pop)
    val glassCavityTop: Color,
    val glassCavityMid: Color,
    val glassCavityBottom: Color,
    val glassBezelOuter: Color,
    val glassBezelInner: Color,
    val glassInkPrimary: Color,
    val glassInkMuted: Color,
    // Studio broadcast signal colors
    val tallyLiveCrimson: Color,
    val tallyLiveGlow: Color,
    val phosphorCyan: Color,
    val phosphorAmber: Color,
    val phosphorEmerald: Color,
    val favoriteGold: Color,
    val favoriteRose: Color,
    val muteCrimsonSurface: Color,
    val muteCrimsonInk: Color
)

/**
 * Computes WCAG 2.1 contrast ratio between two sRGB colors (1.0 to 21.0).
 */
private fun broadcastContrastRatio(fg: Color, bg: Color): Float {
    val l1 = fg.luminance()
    val l2 = bg.luminance()
    val lighter = max(l1, l2)
    val darker = min(l1, l2)
    return (lighter + 0.05f) / (darker + 0.05f)
}

/**
 * Guarantees legible foreground ink on any target background surface (>= [minRatio]).
 */
private fun ensureBroadcastInk(
    preferred: Color,
    background: Color,
    minRatio: Float = 4.6f
): Color {
    if (broadcastContrastRatio(preferred, background) >= minRatio) return preferred
    val darkInk = Color(0xFF0E1016)
    val lightInk = Color(0xFFF6F8FC)
    val darkRatio = broadcastContrastRatio(darkInk, background)
    val lightRatio = broadcastContrastRatio(lightInk, background)
    return if (darkRatio >= lightRatio) darkInk else lightInk
}

/**
 * Guarantees legible muted/secondary copy (>= 4.2:1) while preserving editorial hierarchy.
 */
private fun ensureBroadcastMutedInk(
    preferred: Color,
    background: Color,
    primaryFallback: Color
): Color {
    if (broadcastContrastRatio(preferred, background) >= 4.2f) return preferred
    val blended = Color(
        red = (preferred.red * 0.45f + primaryFallback.red * 0.55f).coerceIn(0f, 1f),
        green = (preferred.green * 0.45f + primaryFallback.green * 0.55f).coerceIn(0f, 1f),
        blue = (preferred.blue * 0.45f + primaryFallback.blue * 0.55f).coerceIn(0f, 1f),
        alpha = 1f
    )
    return if (broadcastContrastRatio(blended, background) >= 4.2f) blended else primaryFallback.copy(alpha = 0.86f)
}

/**
 * Subtle tonal mix helper for chassis cards and active highlight plates.
 */
private fun mixBroadcastColor(base: Color, tint: Color, amount: Float): Color {
    val t = amount.coerceIn(0f, 1f)
    val inv = 1f - t
    return Color(
        red = (base.red * inv + tint.red * t).coerceIn(0f, 1f),
        green = (base.green * inv + tint.green * t).coerceIn(0f, 1f),
        blue = (base.blue * inv + tint.blue * t).coerceIn(0f, 1f),
        alpha = 1f
    )
}

@Composable
private fun rememberBroadcastStudioColors(tokens: OrngThemeTokens): BroadcastStudioColors {
    val p = tokens.palette
    return remember(
        p.isDark,
        p.bg,
        p.surface,
        p.surface2,
        p.ink,
        p.inkMuted,
        p.accent,
        p.accent2,
        p.onAccent,
        p.borderColor
    ) {
        val chassis = p.surface
        val chassisElevated = if (p.isDark) {
            mixBroadcastColor(p.surface2, Color.White, 0.04f)
        } else {
            mixBroadcastColor(p.surface, p.surface2, 0.42f)
        }
        val subtleFill = if (p.isDark) {
            mixBroadcastColor(p.bg, p.surface2, 0.72f)
        } else {
            mixBroadcastColor(p.bg, p.surface2, 0.65f)
        }
        val safeInk = ensureBroadcastInk(p.ink, chassis, 5.5f)
        val safeSecondary = ensureBroadcastMutedInk(p.inkMuted, chassis, safeInk)
        val safeTertiary = ensureBroadcastMutedInk(
            preferred = mixBroadcastColor(safeSecondary, chassis, 0.18f),
            background = chassis,
            primaryFallback = safeSecondary
        )
        val safeOnAccent = ensureBroadcastInk(p.onAccent, p.accent, 4.6f)
        val borderSoft = if (p.isDark) {
            Color.White.copy(alpha = 0.13f)
        } else {
            Color(0xFF10131C).copy(alpha = 0.14f)
        }
        val borderStrong = if (p.isDark) {
            Color.White.copy(alpha = 0.24f)
        } else {
            Color(0xFF10131C).copy(alpha = 0.26f)
        }
        val activeSurface = mixBroadcastColor(chassis, p.accent, if (p.isDark) 0.14f else 0.10f)
        val tallyCrimson = Color(0xFFFF2E4C)
        val muteSurface = if (p.isDark) Color(0xFF3A131C) else Color(0xFFFFE4E8)
        val muteInk = ensureBroadcastInk(Color(0xFFFF3B57), muteSurface, 4.8f)

        BroadcastStudioColors(
            isDark = p.isDark,
            chassisSurface = chassis,
            chassisSurfaceElevated = chassisElevated,
            chassisSubtleFill = subtleFill,
            chassisBorder = borderSoft,
            chassisBorderStrong = borderStrong,
            chassisShadow = if (p.isDark) Color(0xFF020306) else Color(0xFF121622).copy(alpha = 0.16f),
            chassisBezelHighlight = if (p.isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.85f),
            inkPrimary = safeInk,
            inkSecondary = safeSecondary,
            inkTertiary = safeTertiary,
            accent = p.accent,
            accentSecondary = p.accent2,
            onAccent = safeOnAccent,
            activeGlow = p.accent.copy(alpha = if (p.isDark) 0.42f else 0.30f),
            activeSurface = activeSurface,
            glassCavityTop = Color(0xFF0A0E16),
            glassCavityMid = Color(0xFF0E1522),
            glassCavityBottom = Color(0xFF070A10),
            glassBezelOuter = if (p.isDark) Color(0xFF282E3A) else Color(0xFF2B313F),
            glassBezelInner = Color(0xFF04060A),
            glassInkPrimary = Color(0xFFF3F7FF),
            glassInkMuted = Color(0xFFA2B2C9),
            tallyLiveCrimson = tallyCrimson,
            tallyLiveGlow = Color(0xFFFF4D67),
            phosphorCyan = Color(0xFF3AE8FF),
            phosphorAmber = Color(0xFFFFB84D),
            phosphorEmerald = Color(0xFF4CF2A1),
            favoriteGold = Color(0xFFFFC933),
            favoriteRose = Color(0xFFFF4D7E),
            muteCrimsonSurface = muteSurface,
            muteCrimsonInk = muteInk
        )
    }
}

// -------------------------------------------------------------------------------------------------
// SECTION 1B: CODEC / QUALITY CLASSIFIERS & DETERMINISTIC FREQUENCY / CHANNEL SYNTHESIZERS
// -------------------------------------------------------------------------------------------------

private enum class BroadcastQualityTier {
    LOSSLESS,
    HIRES_AUDIO,
    STANDARD_AUDIO,
    UHD_4K,
    FHD_1080,
    HD_720,
    STREAM_HLS
}

@Immutable
private data class BroadcastQualitySpec(
    val displayLabel: String,
    val tier: BroadcastQualityTier,
    val signalNorm: Float
)

private fun parseAudioQualitySpec(codec: String, bitrate: String): BroadcastQualitySpec {
    val cleanCodec = codec.trim().uppercase(Locale.US)
    val cleanBitrate = bitrate.trim().uppercase(Locale.US)
    val combined = listOf(cleanCodec, cleanBitrate).filter { it.isNotBlank() }.joinToString(" ")
    val numericKbps = Regex("(\\d{2,4})").find(combined)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0

    return when {
        combined.contains("FLAC") || combined.contains("ALAC") || combined.contains("WAV") || combined.contains("LOSSLESS") -> {
            val label = if (numericKbps > 0) "FLAC ${numericKbps}K" else "FLAC LOSSLESS"
            BroadcastQualitySpec(label, BroadcastQualityTier.LOSSLESS, 0.98f)
        }
        combined.contains("AAC") && numericKbps >= 192 -> {
            BroadcastQualitySpec("AAC ${numericKbps}K", BroadcastQualityTier.HIRES_AUDIO, 0.90f)
        }
        combined.contains("OPUS") || combined.contains("OGG") || numericKbps >= 256 -> {
            val label = combined.ifBlank { "HI-RES STREAM" }
            BroadcastQualitySpec(label, BroadcastQualityTier.HIRES_AUDIO, 0.88f)
        }
        combined.isNotBlank() -> {
            val norm = when {
                numericKbps >= 192 -> 0.84f
                numericKbps >= 128 -> 0.74f
                numericKbps > 0 -> 0.62f
                else -> 0.78f
            }
            BroadcastQualitySpec(combined, BroadcastQualityTier.STANDARD_AUDIO, norm)
        }
        else -> BroadcastQualitySpec("FM STREAM", BroadcastQualityTier.STANDARD_AUDIO, 0.76f)
    }
}

private fun parseVideoQualitySpec(rawQuality: String): BroadcastQualitySpec {
    val q = rawQuality.trim().uppercase(Locale.US)
    return when {
        q.contains("4K") || q.contains("2160") || q.contains("UHD") ->
            BroadcastQualitySpec(if (q.length <= 10) q else "4K UHD", BroadcastQualityTier.UHD_4K, 0.99f)
        q.contains("1080") || q.contains("FHD") ->
            BroadcastQualitySpec(if (q.length <= 10) q else "HD 1080P", BroadcastQualityTier.FHD_1080, 0.92f)
        q.contains("720") || q.contains("HD") ->
            BroadcastQualitySpec(if (q.length <= 10) q else "HD 720P", BroadcastQualityTier.HD_720, 0.84f)
        q.contains("HLS") || q.contains("DASH") || q.contains("M3U8") || q.contains("FAST") ->
            BroadcastQualitySpec(q.take(10), BroadcastQualityTier.STREAM_HLS, 0.80f)
        q.isNotBlank() ->
            BroadcastQualitySpec(q.take(10), BroadcastQualityTier.STREAM_HLS, 0.80f)
        else ->
            BroadcastQualitySpec("HD LIVE", BroadcastQualityTier.HD_720, 0.82f)
    }
}

@Composable
private fun qualityPillColors(
    tier: BroadcastQualityTier,
    colors: BroadcastStudioColors
): Pair<Color, Color> {
    val bg = when (tier) {
        BroadcastQualityTier.LOSSLESS, BroadcastQualityTier.UHD_4K ->
            if (colors.isDark) Color(0xFF133327) else Color(0xFFD8F7E8)
        BroadcastQualityTier.HIRES_AUDIO, BroadcastQualityTier.FHD_1080 ->
            if (colors.isDark) Color(0xFF102A3C) else Color(0xFFD9F1FF)
        BroadcastQualityTier.HD_720 ->
            if (colors.isDark) Color(0xFF2F2410) else Color(0xFFFFF0D1)
        BroadcastQualityTier.STANDARD_AUDIO, BroadcastQualityTier.STREAM_HLS ->
            colors.chassisSubtleFill
    }
    val preferredFg = when (tier) {
        BroadcastQualityTier.LOSSLESS, BroadcastQualityTier.UHD_4K ->
            if (colors.isDark) Color(0xFF64F4B0) else Color(0xFF0A663F)
        BroadcastQualityTier.HIRES_AUDIO, BroadcastQualityTier.FHD_1080 ->
            if (colors.isDark) Color(0xFF66E2FF) else Color(0xFF075985)
        BroadcastQualityTier.HD_720 ->
            if (colors.isDark) Color(0xFFFFCA66) else Color(0xFF8A4B00)
        BroadcastQualityTier.STANDARD_AUDIO, BroadcastQualityTier.STREAM_HLS ->
            colors.inkPrimary
    }
    val fg = ensureBroadcastInk(preferredFg, bg, 4.8f)
    return bg to fg
}

/**
 * Deterministically maps any station identity to a realistic FM frequency (87.7 - 107.9 MHz)
 * with 0.1 MHz channel spacing so switching stations glides the physical needle realistically.
 */
private fun computeStationFrequencyMhz(
    stationName: String,
    stationCountry: String,
    stationGenre: String
): Float {
    val seed = "${stationName.trim().lowercase(Locale.US)}|${stationCountry.trim().lowercase(Locale.US)}|${stationGenre.trim().lowercase(Locale.US)}"
    var hash = 2166136261L
    for (ch in seed) {
        hash = hash xor ch.code.toLong()
        hash = (hash * 16777619L) and 0x7FFFFFFFL
    }
    // 203 discrete steps from 87.7 to 107.9 MHz in 0.1 MHz increments
    val step = (hash % 203L).toInt()
    val freq = 87.7f + step * 0.1f
    return (freq * 10f).roundToInt() / 10f
}

/**
 * Computes a DAB+ VHF Band III ensemble block code (e.g., "12B", "11D", "7A") for a frequency.
 */
private fun computeDabBlockLabel(freqMhz: Float): String {
    val blocks = listOf(
        "5A", "5C", "6B", "6D", "7A", "7D", "8B", "8D",
        "9A", "9C", "10B", "10D", "11A", "11C", "11D", "12A", "12B", "12D", "13B", "13F"
    )
    val norm = ((freqMhz - 87.5f) / 20.5f).coerceIn(0f, 0.999f)
    val idx = (norm * blocks.size).toInt().coerceIn(0, blocks.lastIndex)
    return blocks[idx]
}

/**
 * Maps an FM normalized dial position into Shortwave international meter-band MHz (3.5 - 21.5 MHz).
 */
private fun computeSwFrequencyMhz(normPos: Float): Float {
    val mhz = 3.5f + normPos.coerceIn(0f, 1f) * 18.0f
    return (mhz * 100f).roundToInt() / 100f
}

/**
 * Deterministically assigns a crisp 3-digit broadcast channel number (e.g., 104, 418) for TV cards.
 */
private fun computeBroadcastChannelNumber(
    channelName: String,
    group: String,
    country: String
): Int {
    val g = group.trim().lowercase(Locale.US)
    val bandBase = when {
        g.contains("news") -> 100
        g.contains("music") || g.contains("mtv") -> 200
        g.contains("movie") || g.contains("cinema") || g.contains("film") -> 300
        g.contains("sport") -> 400
        g.contains("doc") || g.contains("science") -> 500
        g.contains("kid") || g.contains("anim") -> 600
        g.contains("ent") || g.contains("comedy") -> 700
        else -> 800
    }
    val key = "${channelName.trim().lowercase(Locale.US)}|${country.trim().lowercase(Locale.US)}"
    var h = 5381
    for (c in key) {
        h = ((h shl 5) + h) + c.code
    }
    val offset = (abs(h) % 98) + 1
    return bandBase + offset
}

/**
 * Generates a crisp 2-3 character broadcast callsign monogram for TV fallback badges.
 */
private fun extractChannelMonogram(channelName: String): String {
    val words = channelName
        .trim()
        .split(Regex("[\\s\\-_/+|]+"))
        .filter { it.isNotBlank() }
    if (words.isEmpty()) return "TV"
    if (words.size == 1) {
        return words[0].take(3).uppercase(Locale.US)
    }
    val initials = words.take(3).mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("")
    return initials.ifBlank { "TV" }
}

// -------------------------------------------------------------------------------------------------
// SECTION 2: 60FPS TUNER PHYSICS, SPECTRUM BALLISTICS & RECEIVER BAND MODES
// -------------------------------------------------------------------------------------------------

private enum class BroadcastTunerBand(
    val shortLabel: String,
    val fullLabel: String,
    val unitSuffix: String
) {
    FM("FM", "FM STEREO", "MHz"),
    DAB_PLUS("DAB+", "DAB+ HI-RES", "BLK"),
    SW_WORLD("SW", "SW WORLD", "MHz")
}

private enum class BroadcastSpectrumMode(val label: String) {
    VFD_BARS("VFD 24-CH"),
    SMOOTH_WAVE("OSCILLATOR"),
    MIRROR_STEREO("STEREO MIRROR")
}

@Stable
private class BroadcastTunerPhysicsState {
    var needleNorm by mutableFloatStateOf(0.52f)
    var needleVelocity by mutableFloatStateOf(0f)
    var dragOffsetNorm by mutableFloatStateOf(0f)
    var isDraggingDial by mutableStateOf(false)
    var flywheelAngleDeg by mutableFloatStateOf(0f)
    var scanPhase by mutableFloatStateOf(0f)
    var pulsePhase by mutableFloatStateOf(0f)
    var leftVuSmooth by mutableFloatStateOf(0f)
    var rightVuSmooth by mutableFloatStateOf(0f)
    var signalDbUv by mutableFloatStateOf(62f)
    var frameTick by mutableLongStateOf(0L)

    val barCount: Int = 24
    val smoothedBars: FloatArray = FloatArray(barCount) { 0.06f }
    val peakHoldBars: FloatArray = FloatArray(barCount) { 0.08f }
    val peakFallVelocity: FloatArray = FloatArray(barCount) { 0f }
}

@Composable
private fun rememberBroadcastTunerPhysicsState(
    targetFreqMhz: Float,
    isPlaying: Boolean,
    isBuffering: Boolean,
    telemetry: AudioTelemetry,
    baseSignalNorm: Float
): BroadcastTunerPhysicsState {
    val state = remember { BroadcastTunerPhysicsState() }
    val targetNorm = ((targetFreqMhz - 87.5f) / 20.5f).coerceIn(0.02f, 0.98f)

    // Keep latest telemetry accessible inside the 60fps frame loop without restarting it
    val latestTelemetry = remember { mutableStateOf(telemetry) }
    val latestPlaying = remember { mutableStateOf(isPlaying) }
    val latestBuffering = remember { mutableStateOf(isBuffering) }
    val latestTargetNorm = remember { mutableFloatStateOf(targetNorm) }
    val latestBaseSignal = remember { mutableFloatStateOf(baseSignalNorm) }

    latestTelemetry.value = telemetry
    latestPlaying.value = isPlaying
    latestBuffering.value = isBuffering
    latestTargetNorm.floatValue = targetNorm
    latestBaseSignal.floatValue = baseSignalNorm

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                val dt = if (lastNanos == 0L) {
                    0.016f
                } else {
                    ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
                }
                lastNanos = frameNanos

                val playing = latestPlaying.value
                val buffering = latestBuffering.value
                val tel = latestTelemetry.value
                val target = (latestTargetNorm.floatValue + state.dragOffsetNorm).coerceIn(0.01f, 0.99f)

                // Critically-damped flywheel spring physics for the tuning needle
                val stiffness = if (state.isDraggingDial) 260f else 115f
                val damping = if (state.isDraggingDial) 26f else 15.5f
                val disp = target - state.needleNorm
                val accel = disp * stiffness - state.needleVelocity * damping
                state.needleVelocity += accel * dt
                state.needleNorm = (state.needleNorm + state.needleVelocity * dt).coerceIn(0.01f, 0.99f)

                // Rotate thumbwheel proportionally to needle motion
                state.flywheelAngleDeg = (state.flywheelAngleDeg + state.needleVelocity * dt * 1150f) % 360f

                // Advance continuous radar/scan phases
                state.scanPhase = (state.scanPhase + dt * (if (buffering) 1.55f else 0.42f)) % 1f
                state.pulsePhase = (state.pulsePhase + dt * (if (playing) 2.4f else 0.9f)) % (2f * PI.toFloat())

                // Smooth Stereo VU ballistics (fast attack, musical release)
                val targetLeft = if (playing) {
                    max(tel.leftVu, tel.overallEnergy * 0.82f + 0.08f * sin(state.pulsePhase * 1.7f).coerceAtLeast(0f))
                        .coerceIn(0f, 1f)
                } else {
                    0.03f
                }
                val targetRight = if (playing) {
                    max(tel.rightVu, tel.overallEnergy * 0.78f + 0.08f * cos(state.pulsePhase * 1.5f).coerceAtLeast(0f))
                        .coerceIn(0f, 1f)
                } else {
                    0.03f
                }
                val leftRate = if (targetLeft > state.leftVuSmooth) 18f else 6.5f
                val rightRate = if (targetRight > state.rightVuSmooth) 18f else 6.5f
                state.leftVuSmooth += (targetLeft - state.leftVuSmooth) * (1f - kotlin.math.exp(-leftRate * dt))
                state.rightVuSmooth += (targetRight - state.rightVuSmooth) * (1f - kotlin.math.exp(-rightRate * dt))

                // Signal carrier dBuV subtle organic drift + de-tune dip when dragging off-station
                val detunePenalty = (abs(state.dragOffsetNorm) * 48f).coerceAtMost(34f)
                val rawSignal = if (buffering) {
                    44f + 16f * sin(state.pulsePhase * 2.2f)
                } else if (playing) {
                    (42f + latestBaseSignal.floatValue * 34f) +
                        tel.overallEnergy * 4.5f +
                        sin(state.pulsePhase * 0.7f) * 1.1f - detunePenalty
                } else {
                    38f + latestBaseSignal.floatValue * 22f - detunePenalty
                }
                state.signalDbUv += (rawSignal.coerceIn(14f, 82f) - state.signalDbUv) * (1f - kotlin.math.exp(-7f * dt))

                // 24-bar FFT spectrum ballistics with real telemetry.fftBins + graceful idle shimmer
                val bins = tel.fftBins
                val hasRealEnergy = playing && (bins.any { it > 0.015f } || tel.overallEnergy > 0.015f)
                for (i in 0 until state.barCount) {
                    val normIdx = i.toFloat() / (state.barCount - 1).coerceAtLeast(1)
                    val targetBar = when {
                        buffering -> {
                            val dist = abs(normIdx - state.scanPhase)
                            val wrapDist = min(dist, 1f - dist)
                            (0.10f + (1f - (wrapDist * 4.5f).coerceIn(0f, 1f)) * 0.62f)
                        }
                        hasRealEnergy -> {
                            val srcPos = normIdx * (bins.size - 1).coerceAtLeast(0)
                            val i0 = floor(srcPos).toInt().coerceIn(0, (bins.size - 1).coerceAtLeast(0))
                            val i1 = ceil(srcPos).toInt().coerceIn(0, (bins.size - 1).coerceAtLeast(0))
                            val frac = srcPos - i0
                            val binVal = if (bins.isNotEmpty()) {
                                bins[i0] * (1f - frac) + bins[i1] * frac
                            } else {
                                0f
                            }
                            // Gentle tonal tilt so treble bars remain lively on radio streams
                            val trebleBoost = 1f + normIdx * 0.35f
                            val harmonicFloor = if (binVal < 0.04f && tel.overallEnergy > 0.02f) {
                                (tel.overallEnergy * (0.45f + 0.35f * sin(state.pulsePhase * 2.1f + i * 0.65f)))
                                    .coerceAtLeast(0.05f)
                            } else {
                                0f
                            }
                            max(binVal * trebleBoost, harmonicFloor).coerceIn(0.05f, 1f)
                        }
                        playing -> {
                            // Stream playing before DSP audio tap warms up: live organic carrier activity
                            val wave1 = 0.5f + 0.5f * sin(state.pulsePhase * 1.9f + i * 0.48f)
                            val wave2 = 0.5f + 0.5f * cos(state.pulsePhase * 1.3f - i * 0.72f)
                            val bell = 1f - abs(normIdx - 0.42f) * 0.85f
                            (0.12f + (wave1 * 0.55f + wave2 * 0.45f) * 0.46f * bell).coerceIn(0.06f, 0.85f)
                        }
                        else -> {
                            // Standby calm micro-floor
                            0.05f + 0.03f * (0.5f + 0.5f * sin(state.pulsePhase * 0.8f + i * 0.4f))
                        }
                    }

                    val cur = state.smoothedBars[i]
                    val rate = if (targetBar > cur) 22f else 8.5f
                    val next = (cur + (targetBar - cur) * (1f - kotlin.math.exp(-rate * dt))).coerceIn(0.04f, 1f)
                    state.smoothedBars[i] = next

                    if (next >= state.peakHoldBars[i]) {
                        state.peakHoldBars[i] = next
                        state.peakFallVelocity[i] = 0f
                    } else {
                        state.peakFallVelocity[i] += 0.95f * dt
                        state.peakHoldBars[i] = max(next, state.peakHoldBars[i] - state.peakFallVelocity[i] * dt)
                    }
                }

                state.frameTick++
            }
        }
    }
    return state
}

// -------------------------------------------------------------------------------------------------
// SECTION 3: REUSABLE TACTILE BROADCAST HARDWARE PRIMITIVES
// -------------------------------------------------------------------------------------------------

@Composable
private fun BroadcastTallyBeaconCanvas(
    isActive: Boolean,
    isBuffering: Boolean,
    activeColor: Color,
    standbyColor: Color,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "broadcast_tally_beacon")
    val pulse by inf.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isBuffering) 460 else 980, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tally_pulse"
    )
    Canvas(modifier = modifier) {
        val center = Offset(size.width * 0.5f, size.height * 0.5f)
        val radius = min(size.width, size.height) * 0.32f
        val lampColor = if (isActive || isBuffering) activeColor else standbyColor

        if (isActive || isBuffering) {
            // Outer optical bloom halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        lampColor.copy(alpha = 0.55f * pulse),
                        lampColor.copy(alpha = 0.16f * pulse),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius * 2.55f
                ),
                radius = radius * 2.55f,
                center = center
            )
        }

        // Machined lamp bezel socket
        drawCircle(
            color = Color(0xFF141720),
            radius = radius * 1.18f,
            center = center
        )

        // Illuminated glass dome
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (isActive || isBuffering) 0.92f else 0.28f),
                    lampColor.copy(alpha = if (isActive || isBuffering) 0.95f else 0.55f),
                    lampColor.copy(alpha = if (isActive || isBuffering) 0.72f else 0.25f)
                ),
                center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
                radius = radius * 1.3f
            ),
            radius = radius,
            center = center
        )
    }
}

@Composable
private fun BroadcastRotaryTuningKnobCanvas(
    angleDeg: Float,
    accentColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val c = Offset(size.width * 0.5f, size.height * 0.5f)
        val outerR = min(size.width, size.height) * 0.48f
        val innerR = outerR * 0.76f

        // Drop shadow
        drawCircle(
            color = Color.Black.copy(alpha = if (isDark) 0.48f else 0.22f),
            radius = outerR,
            center = Offset(c.x, c.y + 2.dp.toPx())
        )

        // Outer metallic knurled ring
        drawCircle(
            brush = Brush.linearGradient(
                colors = if (isDark) {
                    listOf(Color(0xFF475063), Color(0xFF1B202A), Color(0xFF343B4B))
                } else {
                    listOf(Color(0xFFE4E8F0), Color(0xFF9AA4B5), Color(0xFFD5DCE8))
                },
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            ),
            radius = outerR,
            center = c
        )

        // Knurling flutes rotated by flywheel angle
        val fluteCount = 24
        withTransform({ rotate(degrees = angleDeg, pivot = c) }) {
            for (i in 0 until fluteCount) {
                val theta = (i * (360f / fluteCount)) * (PI.toFloat() / 180f)
                val sx = c.x + cos(theta) * (outerR * 0.80f)
                val sy = c.y + sin(theta) * (outerR * 0.80f)
                val ex = c.x + cos(theta) * (outerR * 0.97f)
                val ey = c.y + sin(theta) * (outerR * 0.97f)
                drawLine(
                    color = if (isDark) Color.Black.copy(alpha = 0.55f) else Color(0xFF3E4656).copy(alpha = 0.45f),
                    start = Offset(sx, sy),
                    end = Offset(ex, ey),
                    strokeWidth = 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // Brushed inner aluminum cap
        drawCircle(
            brush = Brush.radialGradient(
                colors = if (isDark) {
                    listOf(Color(0xFF373F4E), Color(0xFF1D222D))
                } else {
                    listOf(Color(0xFFF7F9FC), Color(0xFFC8D0DE))
                },
                center = Offset(c.x - innerR * 0.25f, c.y - innerR * 0.25f),
                radius = innerR * 1.35f
            ),
            radius = innerR,
            center = c
        )

        // Hairline chamfer ring
        drawCircle(
            color = Color.White.copy(alpha = if (isDark) 0.16f else 0.72f),
            radius = innerR,
            center = c,
            style = Stroke(width = 1.dp.toPx())
        )

        // Rotating index dimple & luminous marker
        withTransform({ rotate(degrees = angleDeg, pivot = c) }) {
            val markerPos = Offset(c.x, c.y - innerR * 0.56f)
            drawCircle(
                color = accentColor.copy(alpha = 0.35f),
                radius = 4.2.dp.toPx(),
                center = markerPos
            )
            drawCircle(
                color = accentColor,
                radius = 2.2.dp.toPx(),
                center = markerPos
            )
        }
    }
}

@Composable
private fun BroadcastQualityPill(
    label: String,
    tier: BroadcastQualityTier,
    colors: BroadcastStudioColors,
    monoFont: FontFamily,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val (bg, fg) = qualityPillColors(tier, colors)
    val shape = RoundedCornerShape(if (compact) 6.dp else 8.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(
                width = 1.dp,
                color = fg.copy(alpha = if (colors.isDark) 0.32f else 0.24f),
                shape = shape
            )
            .padding(
                horizontal = if (compact) 6.dp else 8.dp,
                vertical = if (compact) 2.5.dp else 3.5.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = monoFont,
            fontWeight = FontWeight.Bold,
            fontSize = if (compact) 9.5.sp else 10.sp,
            letterSpacing = 0.5.sp,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
        )
    }
}

@Composable
private fun BroadcastMetadataChip(
    text: String,
    colors: BroadcastStudioColors,
    bodyFont: FontFamily,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    accentTint: Color? = null
) {
    if (text.isBlank()) return
    val bg = if (accentTint != null) {
        mixBroadcastColor(colors.chassisSubtleFill, accentTint, if (colors.isDark) 0.20f else 0.14f)
    } else {
        colors.chassisSubtleFill
    }
    val fg = if (accentTint != null) {
        ensureBroadcastInk(accentTint, bg, 4.6f)
    } else {
        ensureBroadcastInk(colors.inkSecondary, bg, 4.5f)
    }
    val shape = RoundedCornerShape(7.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, colors.chassisBorder, shape)
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(11.dp)
            )
        }
        Text(
            text = text,
            fontFamily = bodyFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.5.sp,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
        )
    }
}

@Composable
private fun TactileHardwareButton(
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
    hapticType: HapticFeedbackType = HapticFeedbackType.TextHandleMove,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    content: @Composable () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "tactile_hw_btn_scale"
    )
    val shape = RoundedCornerShape(cornerRadius)
    val safeContentColor = ensureBroadcastInk(contentColor, containerColor, 4.5f)

    Surface(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                haptic.performHapticFeedback(hapticType)
                onClick()
            },
        shape = shape,
        color = containerColor,
        contentColor = safeContentColor,
        border = BorderStroke(1.2.dp, borderColor),
        shadowElevation = if (isPressed) 0.dp else 2.dp
    ) {
        Box(
            modifier = Modifier.padding(contentPadding),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

// -------------------------------------------------------------------------------------------------
// SECTION 4: 60FPS WORLD RADIO OPTICAL GLASS FREQUENCY DIAL & 24-BAR FFT SPECTRUM CANVASES
// -------------------------------------------------------------------------------------------------

@Composable
private fun WorldRadioGlassDialCanvas(
    band: BroadcastTunerBand,
    physics: BroadcastTunerPhysicsState,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    isBuffering: Boolean,
    colors: BroadcastStudioColors,
    onStepPrevStation: () -> Unit,
    onStepNextStation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val phosphorPrimary = when (band) {
        BroadcastTunerBand.FM -> colors.phosphorCyan
        BroadcastTunerBand.DAB_PLUS -> colors.phosphorAmber
        BroadcastTunerBand.SW_WORLD -> colors.phosphorEmerald
    }
    val needleCoreColor = when (band) {
        BroadcastTunerBand.FM -> Color(0xFFFFB84D)
        BroadcastTunerBand.DAB_PLUS -> Color(0xFF3AE8FF)
        BroadcastTunerBand.SW_WORLD -> Color(0xFFFF6B57)
    }

    // Native paint objects cached once per composition for zero GC churn at 60fps
    val scaleLabelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
    }
    val subLabelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.LEFT
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
    }
    val rightLabelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
    }

    var accumulatedDragPx by remember { mutableFloatStateOf(0f) }
    var lastDetentStep by remember { mutableIntStateOf(0) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colors.glassBezelOuter)
            .border(
                width = 1.5.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.22f),
                        Color.Black.copy(alpha = 0.45f)
                    )
                ),
                shape = RoundedCornerShape(14.dp)
            )
            .padding(3.dp)
            .clip(RoundedCornerShape(11.dp))
            .pointerInput(band) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        physics.isDraggingDial = true
                        accumulatedDragPx = 0f
                        lastDetentStep = 0
                    },
                    onDragEnd = {
                        val thresholdPx = size.width * 0.14f
                        if (accumulatedDragPx > thresholdPx) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onStepNextStation()
                        } else if (accumulatedDragPx < -thresholdPx) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onStepPrevStation()
                        }
                        physics.isDraggingDial = false
                        physics.dragOffsetNorm = 0f
                        accumulatedDragPx = 0f
                    },
                    onDragCancel = {
                        physics.isDraggingDial = false
                        physics.dragOffsetNorm = 0f
                        accumulatedDragPx = 0f
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        accumulatedDragPx += dragAmount
                        val normDelta = (accumulatedDragPx / size.width.coerceAtLeast(1)) * 0.65f
                        physics.dragOffsetNorm = normDelta.coerceIn(-0.18f, 0.18f)
                        val detentStep = (accumulatedDragPx / 26f).roundToInt()
                        if (detentStep != lastDetentStep) {
                            lastDetentStep = detentStep
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Read frameTick so Compose invalidates the draw phase cleanly at 60fps
            val tick = physics.frameTick
            val w = size.width
            val h = size.height
            val padX = 16.dp.toPx()
            val usableW = (w - padX * 2f).coerceAtLeast(1f)
            val needleX = padX + physics.needleNorm.coerceIn(0f, 1f) * usableW

            // 1. Deep optical glass cavity backdrop with warm edge-lit lamp vignette
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        colors.glassCavityTop,
                        colors.glassCavityMid,
                        colors.glassCavityBottom
                    )
                )
            )
            // Subtle warm/cyan edge lamp glow anchored near the active needle
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        phosphorPrimary.copy(alpha = if (isPlaying) 0.16f else 0.08f),
                        phosphorPrimary.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    center = Offset(needleX, h * 0.54f),
                    radius = w * 0.42f
                ),
                radius = w * 0.42f,
                center = Offset(needleX, h * 0.54f)
            )

            // 2. Subtle architectural instrument grid lines behind the dial scale
            val gridStepX = usableW / 20f
            for (g in 0..20) {
                val gx = padX + g * gridStepX
                drawLine(
                    color = Color.White.copy(alpha = if (g % 5 == 0) 0.045f else 0.02f),
                    start = Offset(gx, 22.dp.toPx()),
                    end = Offset(gx, h - 14.dp.toPx()),
                    strokeWidth = 0.75.dp.toPx()
                )
            }

            // 3. Live carrier RF waveform ribbon subtly breathing across the scale mid-band
            drawCarrierWaveBackdrop(
                padX = padX,
                usableW = usableW,
                centerY = h * 0.56f,
                amplitudeMax = h * 0.13f,
                waveform = telemetry.waveform,
                energy = telemetry.overallEnergy,
                pulsePhase = physics.pulsePhase,
                isPlaying = isPlaying,
                isBuffering = isBuffering,
                tint = phosphorPrimary
            )

            // 4. Top instrument telemetry header inside the glass bay
            val topY = 12.dp.toPx()
            // 4a. Stereo Beacon ("ST" dual-ring lamp)
            val stX = padX + 4.dp.toPx()
            val stereoLocked = isPlaying && !isBuffering && abs(physics.dragOffsetNorm) < 0.05f
            val stPulse = 0.78f + 0.22f * sin(physics.pulsePhase * 1.4f)
            if (stereoLocked) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            colors.tallyLiveGlow.copy(alpha = 0.58f * stPulse),
                            Color.Transparent
                        ),
                        center = Offset(stX, topY),
                        radius = 10.dp.toPx()
                    ),
                    radius = 10.dp.toPx(),
                    center = Offset(stX, topY)
                )
            }
            drawCircle(
                color = if (stereoLocked) colors.tallyLiveCrimson else Color(0xFF323948),
                radius = 3.2.dp.toPx(),
                center = Offset(stX, topY)
            )
            subLabelPaint.textSize = 8.8.sp.toPx()
            subLabelPaint.color = (if (stereoLocked) Color(0xFFFF8A9B) else colors.glassInkMuted.copy(alpha = 0.65f)).toArgb()
            drawContext.canvas.nativeCanvas.drawText(
                if (stereoLocked) "ST LOCK" else if (isBuffering) "SEEKING" else "MONO",
                stX + 7.dp.toPx(),
                topY + 3.dp.toPx(),
                subLabelPaint
            )

            // 4b. Center-Tuning Null Meter (classic analog micro-arc tuning balance gauge)
            val nullCenterX = w * 0.5f
            val nullArcWidth = 54.dp.toPx()
            drawLine(
                color = Color.White.copy(alpha = 0.16f),
                start = Offset(nullCenterX - nullArcWidth * 0.5f, topY + 1.dp.toPx()),
                end = Offset(nullCenterX + nullArcWidth * 0.5f, topY + 1.dp.toPx()),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Center zero-detune notch
            drawLine(
                color = phosphorPrimary.copy(alpha = 0.75f),
                start = Offset(nullCenterX, topY - 3.dp.toPx()),
                end = Offset(nullCenterX, topY + 5.dp.toPx()),
                strokeWidth = 1.4.dp.toPx(),
                cap = StrokeCap.Round
            )
            val detunePx = (physics.dragOffsetNorm / 0.18f).coerceIn(-1f, 1f) * (nullArcWidth * 0.45f)
            val lockJitter = if (isBuffering) sin(physics.pulsePhase * 4.5f) * (nullArcWidth * 0.34f) else 0f
            val indicatorX = nullCenterX + detunePx + lockJitter
            drawCircle(
                color = if (abs(detunePx + lockJitter) < 5.dp.toPx() && isPlaying) colors.phosphorEmerald else colors.phosphorAmber,
                radius = 2.6.dp.toPx(),
                center = Offset(indicatorX, topY + 1.dp.toPx())
            )

            // 4c. Live 7-bar RF Signal Strength Meter ("SIG" + dBuV readout)
            val sigRightX = w - padX
            val barCount = 7
            val barW = 3.2.dp.toPx()
            val barGap = 2.2.dp.toPx()
            val sigNorm = ((physics.signalDbUv - 18f) / 60f).coerceIn(0.08f, 1f)
            val activeBars = (sigNorm * barCount).roundToInt().coerceIn(1, barCount)
            val barsStartX = sigRightX - (barCount * (barW + barGap))
            for (b in 0 until barCount) {
                val bx = barsStartX + b * (barW + barGap)
                val barH = (4.dp.toPx() + b * 1.15.dp.toPx())
                val isLit = b < activeBars && (isPlaying || isBuffering || b < 3)
                val barCol = when {
                    !isLit -> Color.White.copy(alpha = 0.12f)
                    b >= 5 -> colors.phosphorEmerald
                    b >= 3 -> phosphorPrimary
                    else -> colors.phosphorAmber
                }
                drawRoundRect(
                    color = barCol,
                    topLeft = Offset(bx, topY + 4.dp.toPx() - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(1.2.dp.toPx(), 1.2.dp.toPx())
                )
            }
            rightLabelPaint.textSize = 8.4.sp.toPx()
            rightLabelPaint.color = colors.glassInkMuted.copy(alpha = 0.85f).toArgb()
            drawContext.canvas.nativeCanvas.drawText(
                "${physics.signalDbUv.roundToInt()} dBµV",
                barsStartX - 5.dp.toPx(),
                topY + 3.dp.toPx(),
                rightLabelPaint
            )

            // 5. Horizontal illuminated dial rail & frequency scale markings
            val railTopY = h * 0.44f
            val railBottomY = h * 0.80f
            drawLine(
                color = phosphorPrimary.copy(alpha = 0.30f),
                start = Offset(padX, railBottomY),
                end = Offset(w - padX, railBottomY),
                strokeWidth = 1.2.dp.toPx()
            )
            drawLine(
                color = Color.White.copy(alpha = 0.09f),
                start = Offset(padX, railTopY - 8.dp.toPx()),
                end = Offset(w - padX, railTopY - 8.dp.toPx()),
                strokeWidth = 0.8.dp.toPx()
            )

            // Draw Band-specific calibrated frequency scale ticks & typography
            when (band) {
                BroadcastTunerBand.FM -> {
                    // 87.5 to 108.0 MHz => 20.5 MHz span; tick every 0.25 MHz (82 steps)
                    val totalTicks = 82
                    for (t in 0..totalTicks) {
                        val freq = 87.5f + t * 0.25f
                        val frac = (freq - 87.5f) / 20.5f
                        val x = padX + frac * usableW
                        val isEvenMhz = abs(freq - freq.roundToInt()) < 0.01f && (freq.roundToInt() % 2 == 0)
                        val isWholeMhz = abs(freq - freq.roundToInt()) < 0.01f
                        val isHalfMhz = abs((freq * 2f) - (freq * 2f).roundToInt()) < 0.01f

                        val proximity = (1f - (abs(x - needleX) / (usableW * 0.16f)).coerceIn(0f, 1f))
                        val tickH = when {
                            isEvenMhz -> 14.dp.toPx()
                            isWholeMhz -> 10.dp.toPx()
                            isHalfMhz -> 7.dp.toPx()
                            else -> 4.dp.toPx()
                        }
                        val tickColor = when {
                            proximity > 0.25f -> phosphorPrimary.copy(alpha = (0.55f + proximity * 0.45f).coerceIn(0f, 1f))
                            isEvenMhz -> colors.glassInkPrimary.copy(alpha = 0.82f)
                            isWholeMhz -> colors.glassInkMuted.copy(alpha = 0.56f)
                            else -> colors.glassInkMuted.copy(alpha = 0.28f)
                        }
                        drawLine(
                            color = tickColor,
                            start = Offset(x, railBottomY),
                            end = Offset(x, railBottomY - tickH),
                            strokeWidth = if (isEvenMhz) 1.6.dp.toPx() else 1.dp.toPx(),
                            cap = StrokeCap.Round
                        )

                        if (isEvenMhz) {
                            val labelVal = freq.roundToInt().toString()
                            scaleLabelPaint.textSize = (if (proximity > 0.35f) 10.6.sp else 9.5.sp).toPx()
                            scaleLabelPaint.color = (if (proximity > 0.35f) {
                                Color.White
                            } else {
                                colors.glassInkPrimary.copy(alpha = 0.78f)
                            }).toArgb()
                            drawContext.canvas.nativeCanvas.drawText(
                                labelVal,
                                x,
                                railBottomY - 19.dp.toPx(),
                                scaleLabelPaint
                            )
                        }
                    }
                }

                BroadcastTunerBand.DAB_PLUS -> {
                    val ensembles = listOf("5A", "6B", "7A", "8B", "9C", "10D", "11C", "12B", "13F")
                    val subSteps = 64
                    for (s in 0..subSteps) {
                        val frac = s.toFloat() / subSteps
                        val x = padX + frac * usableW
                        val isMajor = s % 8 == 0
                        val isMid = s % 4 == 0
                        val proximity = (1f - (abs(x - needleX) / (usableW * 0.16f)).coerceIn(0f, 1f))
                        val tickH = when {
                            isMajor -> 14.dp.toPx()
                            isMid -> 8.5.dp.toPx()
                            else -> 4.5.dp.toPx()
                        }
                        drawLine(
                            color = if (proximity > 0.25f) {
                                phosphorPrimary.copy(alpha = 0.6f + proximity * 0.4f)
                            } else if (isMajor) {
                                colors.phosphorAmber.copy(alpha = 0.85f)
                            } else {
                                colors.glassInkMuted.copy(alpha = 0.32f)
                            },
                            start = Offset(x, railBottomY),
                            end = Offset(x, railBottomY - tickH),
                            strokeWidth = if (isMajor) 1.7.dp.toPx() else 1.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        if (isMajor) {
                            val labelIdx = (s / 8).coerceIn(0, ensembles.lastIndex)
                            scaleLabelPaint.textSize = (if (proximity > 0.35f) 10.6.sp else 9.5.sp).toPx()
                            scaleLabelPaint.color = (if (proximity > 0.35f) {
                                Color.White
                            } else {
                                colors.phosphorAmber.copy(alpha = 0.88f)
                            }).toArgb()
                            drawContext.canvas.nativeCanvas.drawText(
                                ensembles[labelIdx],
                                x,
                                railBottomY - 19.dp.toPx(),
                                scaleLabelPaint
                            )
                        }
                    }
                }

                BroadcastTunerBand.SW_WORLD -> {
                    // Highlight international meter-bands along the SW dial
                    val meterBands = listOf(
                        Triple(0.10f, 0.21f, "49m"),
                        Triple(0.30f, 0.41f, "31m"),
                        Triple(0.49f, 0.59f, "25m"),
                        Triple(0.68f, 0.78f, "19m"),
                        Triple(0.84f, 0.94f, "16m")
                    )
                    for ((startF, endF, tag) in meterBands) {
                        val bx = padX + startF * usableW
                        val bw = (endF - startF) * usableW
                        drawRoundRect(
                            color = colors.phosphorEmerald.copy(alpha = 0.16f),
                            topLeft = Offset(bx, railBottomY - 6.dp.toPx()),
                            size = Size(bw, 6.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                        scaleLabelPaint.textSize = 7.8.sp.toPx()
                        scaleLabelPaint.color = colors.phosphorEmerald.copy(alpha = 0.72f).toArgb()
                        drawContext.canvas.nativeCanvas.drawText(
                            tag,
                            bx + bw * 0.5f,
                            railBottomY + 10.dp.toPx(),
                            scaleLabelPaint
                        )
                    }
                    val swMarks = listOf("3.5", "6.0", "9.5", "11.8", "15.2", "17.8", "21.5")
                    val subSteps = 60
                    for (s in 0..subSteps) {
                        val frac = s.toFloat() / subSteps
                        val x = padX + frac * usableW
                        val isMajor = s % 10 == 0
                        val proximity = (1f - (abs(x - needleX) / (usableW * 0.16f)).coerceIn(0f, 1f))
                        val tickH = if (isMajor) 14.dp.toPx() else if (s % 5 == 0) 8.dp.toPx() else 4.dp.toPx()
                        drawLine(
                            color = if (proximity > 0.25f) colors.phosphorEmerald else colors.glassInkMuted.copy(alpha = if (isMajor) 0.75f else 0.30f),
                            start = Offset(x, railBottomY),
                            end = Offset(x, railBottomY - tickH),
                            strokeWidth = if (isMajor) 1.5.dp.toPx() else 0.9.dp.toPx()
                        )
                        if (isMajor) {
                            val idx = (s / 10).coerceIn(0, swMarks.lastIndex)
                            scaleLabelPaint.textSize = (if (proximity > 0.35f) 10.4.sp else 9.2.sp).toPx()
                            scaleLabelPaint.color = (if (proximity > 0.35f) Color.White else colors.glassInkPrimary.copy(alpha = 0.80f)).toArgb()
                            drawContext.canvas.nativeCanvas.drawText(
                                swMarks[idx],
                                x,
                                railBottomY - 19.dp.toPx(),
                                scaleLabelPaint
                            )
                        }
                    }
                }
            }

            // 6. Buffering Radar Sweep Beam when stream is buffering
            if (isBuffering) {
                val sweepX = padX + physics.scanPhase * usableW
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            phosphorPrimary.copy(alpha = 0.30f),
                            Color.Transparent
                        ),
                        startX = sweepX - 36.dp.toPx(),
                        endX = sweepX + 36.dp.toPx()
                    ),
                    topLeft = Offset(padX, 22.dp.toPx()),
                    size = Size(usableW, h - 28.dp.toPx())
                )
            }

            // 7. Precision Illuminated Tuning Needle Carriage (cast shadow + bloom + filament core)
            val needleTop = 21.dp.toPx()
            val needleBottom = h - 7.dp.toPx()

            // Cast drop shadow onto scale backplate
            drawLine(
                color = Color.Black.copy(alpha = 0.55f),
                start = Offset(needleX + 3.dp.toPx(), needleTop + 2.dp.toPx()),
                end = Offset(needleX + 3.dp.toPx(), needleBottom),
                strokeWidth = 3.2.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Wide soft optical bloom
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        needleCoreColor.copy(alpha = 0.36f),
                        Color.Transparent
                    ),
                    startX = needleX - 16.dp.toPx(),
                    endX = needleX + 16.dp.toPx()
                ),
                topLeft = Offset(needleX - 16.dp.toPx(), needleTop),
                size = Size(32.dp.toPx(), needleBottom - needleTop)
            )
            // Outer amber/cyan translucent needle body
            drawLine(
                color = needleCoreColor.copy(alpha = 0.92f),
                start = Offset(needleX, needleTop),
                end = Offset(needleX, needleBottom),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
            // White-hot inner laser filament
            drawLine(
                color = Color.White.copy(alpha = 0.95f),
                start = Offset(needleX, needleTop + 2.dp.toPx()),
                end = Offset(needleX, needleBottom - 2.dp.toPx()),
                strokeWidth = 1.15.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Top & bottom metallic needle carriage sliders
            val carriageW = 9.dp.toPx()
            val carriageH = 4.dp.toPx()
            drawRoundRect(
                color = Color(0xFFD6DCE8),
                topLeft = Offset(needleX - carriageW * 0.5f, needleTop - 1.dp.toPx()),
                size = Size(carriageW, carriageH),
                cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
            )
            drawRoundRect(
                color = needleCoreColor,
                topLeft = Offset(needleX - carriageW * 0.38f, needleBottom - carriageH + 1.dp.toPx()),
                size = Size(carriageW * 0.76f, carriageH),
                cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
            )

            // 8. Fine drag-hint micro caption along bottom edge
            if (band != BroadcastTunerBand.SW_WORLD) {
                subLabelPaint.textSize = 7.4.sp.toPx()
                subLabelPaint.color = colors.glassInkMuted.copy(alpha = 0.52f).toArgb()
                drawContext.canvas.nativeCanvas.drawText(
                    if (physics.isDraggingDial) "RELEASE TO TUNE STATION" else "SLIDE DIAL TO SEEK · ${band.fullLabel}",
                    padX,
                    h - 3.5.dp.toPx(),
                    subLabelPaint
                )
            }

            // 9. Optical anti-reflective glass reflection sweep & inner bezel shadow
            val sheenPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(w * 0.46f, 0f)
                lineTo(w * 0.24f, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = sheenPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.08f),
                        Color.White.copy(alpha = 0.02f),
                        Color.Transparent
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w * 0.35f, h)
                )
            )
            // Top recessed shadow lip
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.52f), Color.Transparent),
                    startY = 0f,
                    endY = 9.dp.toPx()
                ),
                topLeft = Offset.Zero,
                size = Size(w, 9.dp.toPx())
            )
            // Bottom hairline glass glint
            drawLine(
                color = Color.White.copy(alpha = 0.11f),
                start = Offset(0f, h - 0.5.dp.toPx()),
                end = Offset(w, h - 0.5.dp.toPx()),
                strokeWidth = 1.dp.toPx()
            )

            // Avoid unused warning on tick
            if (tick < 0L) drawCircle(Color.Transparent, 0f)
        }
    }
}

private fun DrawScope.drawCarrierWaveBackdrop(
    padX: Float,
    usableW: Float,
    centerY: Float,
    amplitudeMax: Float,
    waveform: List<Float>,
    energy: Float,
    pulsePhase: Float,
    isPlaying: Boolean,
    isBuffering: Boolean,
    tint: Color
) {
    val samples = 48
    val path = Path()
    val hasWave = isPlaying && waveform.any { abs(it) > 0.01f }
    val activeAmp = when {
        isBuffering -> amplitudeMax * 0.45f
        isPlaying -> amplitudeMax * (0.28f + energy.coerceIn(0f, 1f) * 0.72f)
        else -> amplitudeMax * 0.14f
    }

    for (i in 0..samples) {
        val frac = i.toFloat() / samples
        val x = padX + frac * usableW
        // Taper amplitude cleanly at both edges of the glass bay
        val env = sin(frac * PI.toFloat())
        val raw = if (hasWave && waveform.isNotEmpty()) {
            val idx = ((frac * (waveform.size - 1)).roundToInt()).coerceIn(0, waveform.lastIndex)
            waveform[idx].coerceIn(-1f, 1f)
        } else {
            val f1 = sin(frac * 18f + pulsePhase * 2.2f)
            val f2 = cos(frac * 9f - pulsePhase * 1.4f) * 0.45f
            (f1 * 0.65f + f2 * 0.35f)
        }
        val y = centerY + raw * activeAmp * env
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }

    drawPath(
        path = path,
        color = tint.copy(alpha = if (isPlaying) 0.24f else 0.10f),
        style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

@Composable
private fun WorldRadioSpectrumAnalyzerCanvas(
    physics: BroadcastTunerPhysicsState,
    spectrumMode: BroadcastSpectrumMode,
    band: BroadcastTunerBand,
    isPlaying: Boolean,
    colors: BroadcastStudioColors,
    onCycleMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val baseTint = when (band) {
        BroadcastTunerBand.FM -> colors.phosphorCyan
        BroadcastTunerBand.DAB_PLUS -> colors.phosphorAmber
        BroadcastTunerBand.SW_WORLD -> colors.phosphorEmerald
    }
    val peakTint = when (band) {
        BroadcastTunerBand.FM -> Color(0xFFFFD166)
        BroadcastTunerBand.DAB_PLUS -> Color(0xFFFF5E7E)
        BroadcastTunerBand.SW_WORLD -> Color(0xFF7AF5FF)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF070A11))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(10.dp))
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCycleMode()
            }
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val tick = physics.frameTick
            val w = size.width
            val h = size.height

            // Reserve slim stereo L / R VU meter rails on outer edges
            val vuRailW = 5.dp.toPx()
            val sidePad = 11.dp.toPx()
            val innerLeft = sidePad
            val innerRight = w - sidePad
            val innerW = (innerRight - innerLeft).coerceAtLeast(1f)

            // Draw Left & Right stereo micro-VU rails
            drawStereoMicroVuRail(
                x = 1.dp.toPx(),
                width = vuRailW,
                height = h,
                level = physics.leftVuSmooth,
                lowColor = colors.phosphorEmerald,
                midColor = colors.phosphorAmber,
                peakColor = colors.tallyLiveCrimson
            )
            drawStereoMicroVuRail(
                x = w - vuRailW - 1.dp.toPx(),
                width = vuRailW,
                height = h,
                level = physics.rightVuSmooth,
                lowColor = colors.phosphorEmerald,
                midColor = colors.phosphorAmber,
                peakColor = colors.tallyLiveCrimson
            )

            // Subtle horizontal dB floor reference lines
            drawLine(
                color = Color.White.copy(alpha = 0.06f),
                start = Offset(innerLeft, h * 0.5f),
                end = Offset(innerRight, h * 0.5f),
                strokeWidth = 0.7.dp.toPx()
            )

            val bars = physics.barCount
            val gap = 2.6.dp.toPx()
            val barW = ((innerW - gap * (bars - 1)) / bars).coerceAtLeast(2.dp.toPx())

            when (spectrumMode) {
                BroadcastSpectrumMode.VFD_BARS -> {
                    val segments = 8
                    val segGap = 1.5.dp.toPx()
                    val segH = ((h - segGap * (segments - 1)) / segments).coerceAtLeast(1.5.dp.toPx())
                    for (i in 0 until bars) {
                        val x = innerLeft + i * (barW + gap)
                        val level = physics.smoothedBars[i].coerceIn(0f, 1f)
                        val peak = physics.peakHoldBars[i].coerceIn(0f, 1f)
                        val litSegments = (level * segments).roundToInt().coerceIn(if (isPlaying) 1 else 0, segments)
                        val peakSeg = (peak * segments).roundToInt().coerceIn(0, segments - 1)

                        for (s in 0 until segments) {
                            val y = h - (s + 1) * segH - s * segGap
                            val isLit = s < litSegments
                            val isPeakCap = isPlaying && s == peakSeg && peak > 0.14f
                            val segColor = when {
                                isPeakCap -> peakTint
                                !isLit -> Color.White.copy(alpha = 0.055f)
                                s >= 6 -> colors.tallyLiveGlow
                                s >= 4 -> colors.phosphorAmber
                                else -> baseTint
                            }
                            drawRoundRect(
                                color = segColor,
                                topLeft = Offset(x, y),
                                size = Size(barW, segH),
                                cornerRadius = CornerRadius(1.2.dp.toPx(), 1.2.dp.toPx())
                            )
                        }
                    }
                }

                BroadcastSpectrumMode.SMOOTH_WAVE -> {
                    val strokePath = Path()
                    val fillPath = Path()
                    for (i in 0 until bars) {
                        val x = innerLeft + (i.toFloat() / (bars - 1).coerceAtLeast(1)) * innerW
                        val y = h - physics.smoothedBars[i].coerceIn(0.04f, 1f) * (h * 0.92f)
                        if (i == 0) {
                            strokePath.moveTo(x, y)
                            fillPath.moveTo(x, h)
                            fillPath.lineTo(x, y)
                        } else {
                            val prevX = innerLeft + ((i - 1).toFloat() / (bars - 1).coerceAtLeast(1)) * innerW
                            val prevY = h - physics.smoothedBars[i - 1].coerceIn(0.04f, 1f) * (h * 0.92f)
                            val midX = (prevX + x) * 0.5f
                            strokePath.cubicTo(midX, prevY, midX, y, x, y)
                            fillPath.cubicTo(midX, prevY, midX, y, x, y)
                        }
                    }
                    fillPath.lineTo(innerRight, h)
                    fillPath.close()

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(baseTint.copy(alpha = 0.42f), Color.Transparent)
                        )
                    )
                    drawPath(
                        path = strokePath,
                        color = baseTint,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    // Draw floating peak dots along wave crests
                    for (i in 0 until bars step 2) {
                        val x = innerLeft + (i.toFloat() / (bars - 1).coerceAtLeast(1)) * innerW
                        val py = h - physics.peakHoldBars[i].coerceIn(0.06f, 1f) * (h * 0.92f)
                        drawCircle(
                            color = peakTint.copy(alpha = 0.85f),
                            radius = 1.6.dp.toPx(),
                            center = Offset(x, py)
                        )
                    }
                }

                BroadcastSpectrumMode.MIRROR_STEREO -> {
                    val midY = h * 0.5f
                    for (i in 0 until bars) {
                        val x = innerLeft + i * (barW + gap)
                        val level = physics.smoothedBars[i].coerceIn(0.05f, 1f)
                        val halfH = level * (h * 0.46f)
                        val barCol = if (level > 0.72f) peakTint else baseTint
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    barCol.copy(alpha = 0.92f),
                                    baseTint.copy(alpha = 0.55f),
                                    barCol.copy(alpha = 0.92f)
                                ),
                                startY = midY - halfH,
                                endY = midY + halfH
                            ),
                            topLeft = Offset(x, midY - halfH),
                            size = Size(barW, (halfH * 2f).coerceAtLeast(2.dp.toPx())),
                            cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                        )
                    }
                }
            }

            if (tick < 0L) drawCircle(Color.Transparent, 0f)
        }

        // Crisp micro mode tag in top-right corner of the FFT bay
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xCC0D1320))
                .padding(horizontal = 5.dp, vertical = 1.5.dp)
        ) {
            Text(
                text = spectrumMode.label,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 7.5.sp,
                letterSpacing = 0.6.sp,
                color = Color(0xFFB5C7E0)
            )
        }
    }
}

private fun DrawScope.drawStereoMicroVuRail(
    x: Float,
    width: Float,
    height: Float,
    level: Float,
    lowColor: Color,
    midColor: Color,
    peakColor: Color
) {
    val segs = 10
    val gap = 1.4.dp.toPx()
    val segH = ((height - gap * (segs - 1)) / segs).coerceAtLeast(1.2.dp.toPx())
    val lit = (level.coerceIn(0f, 1f) * segs).roundToInt()
    for (s in 0 until segs) {
        val y = height - (s + 1) * segH - s * gap
        val col = when {
            s >= lit -> Color.White.copy(alpha = 0.08f)
            s >= 8 -> peakColor
            s >= 5 -> midColor
            else -> lowColor
        }
        drawRoundRect(
            color = col,
            topLeft = Offset(x, y),
            size = Size(width, segH),
            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
        )
    }
}

// -------------------------------------------------------------------------------------------------
// SECTION 5: PUBLIC WORLD RADIO TUNER CONSOLE & STATION CARD COMPOSABLES
// -------------------------------------------------------------------------------------------------

@Composable
fun BounzeRedesignedWorldRadioTunerConsole(
    stationName: String,
    stationCountry: String,
    stationGenre: String,
    stationBitrate: String,
    stationCodec: String,
    isPlaying: Boolean,
    isBuffering: Boolean,
    detectedSongTitle: String,
    detectedSongArtist: String,
    telemetry: AudioTelemetry,
    onTogglePlay: () -> Unit,
    onPrevStation: () -> Unit,
    onNextStation: () -> Unit,
    onIdentifySong: () -> Unit,
    onToggleFavorite: () -> Unit,
    isFavorite: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val colors = rememberBroadcastStudioColors(tokens)
    val haptic = LocalHapticFeedback.current

    var activeBand by remember { mutableStateOf(BroadcastTunerBand.FM) }
    var spectrumMode by remember { mutableStateOf(BroadcastSpectrumMode.VFD_BARS) }

    val qualitySpec = remember(stationCodec, stationBitrate) {
        parseAudioQualitySpec(stationCodec, stationBitrate)
    }
    val targetFreqMhz = remember(stationName, stationCountry, stationGenre) {
        computeStationFrequencyMhz(stationName, stationCountry, stationGenre)
    }
    val physics = rememberBroadcastTunerPhysicsState(
        targetFreqMhz = targetFreqMhz,
        isPlaying = isPlaying,
        isBuffering = isBuffering,
        telemetry = telemetry,
        baseSignalNorm = qualitySpec.signalNorm
    )

    val liveDialFreqMhz = (87.5f + physics.needleNorm * 20.5f).coerceIn(87.5f, 108.0f)
    val digitalReadout = when (activeBand) {
        BroadcastTunerBand.FM -> String.format(Locale.US, "%.1f", liveDialFreqMhz)
        BroadcastTunerBand.DAB_PLUS -> computeDabBlockLabel(liveDialFreqMhz)
        BroadcastTunerBand.SW_WORLD -> String.format(Locale.US, "%.2f", computeSwFrequencyMhz(physics.needleNorm))
    }

    val consoleShape = RoundedCornerShape(22.dp)
    val borderColor by animateColorAsState(
        targetValue = if (isPlaying) colors.accent.copy(alpha = 0.55f) else colors.chassisBorderStrong,
        animationSpec = tween(320),
        label = "radio_console_border"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (colors.isDark) 10.dp else 6.dp,
                shape = consoleShape,
                ambientColor = colors.chassisShadow,
                spotColor = if (isPlaying) colors.activeGlow else colors.chassisShadow
            ),
        shape = consoleShape,
        color = colors.chassisSurface,
        border = BorderStroke(1.5.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            colors.chassisSurfaceElevated,
                            colors.chassisSurface
                        )
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. TOP BROADCAST TELEMETRY & BAND MODE RAIL
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Tally status lamp + live status pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val statusBg = when {
                        isBuffering -> if (colors.isDark) Color(0xFF33250B) else Color(0xFFFFF1D0)
                        isPlaying -> if (colors.isDark) Color(0xFF3B111A) else Color(0xFFFFE1E7)
                        else -> colors.chassisSubtleFill
                    }
                    val statusPreferredInk = when {
                        isBuffering -> colors.phosphorAmber
                        isPlaying -> colors.tallyLiveCrimson
                        else -> colors.inkSecondary
                    }
                    val statusInk = ensureBroadcastInk(statusPreferredInk, statusBg, 4.6f)

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(statusBg)
                            .border(1.dp, statusInk.copy(alpha = 0.30f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        BroadcastTallyBeaconCanvas(
                            isActive = isPlaying,
                            isBuffering = isBuffering,
                            activeColor = if (isBuffering) colors.phosphorAmber else colors.tallyLiveCrimson,
                            standbyColor = colors.inkTertiary,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = when {
                                isBuffering -> "SYNCING"
                                isPlaying -> "ON AIR"
                                else -> "STANDBY"
                            },
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.sp,
                            letterSpacing = 0.9.sp,
                            color = statusInk
                        )
                    }

                    BroadcastQualityPill(
                        label = qualitySpec.displayLabel,
                        tier = qualitySpec.tier,
                        colors = colors,
                        monoFont = tokens.monoFont,
                        compact = true
                    )
                }

                // Interactive Band Selector (FM / DAB+ / SW)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(colors.chassisSubtleFill)
                        .border(1.dp, colors.chassisBorder, RoundedCornerShape(9.dp))
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BroadcastTunerBand.entries.forEach { band ->
                        val selected = band == activeBand
                        val pillBg = if (selected) colors.accent else Color.Transparent
                        val pillInk = if (selected) colors.onAccent else ensureBroadcastInk(colors.inkSecondary, colors.chassisSubtleFill, 4.4f)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(pillBg)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    activeBand = band
                                }
                                .padding(horizontal = 7.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = band.shortLabel,
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.5.sp,
                                letterSpacing = 0.5.sp,
                                color = pillInk
                            )
                        }
                    }
                }
            }

            // 2. STATION IDENTITY HEADER + DIGITAL FREQUENCY READOUT + ROTARY FLYWHEEL KNOB
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = stationName.ifBlank { "World Radio Receiver" },
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 19.sp,
                        lineHeight = 22.sp,
                        color = colors.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BroadcastMetadataChip(
                            text = stationCountry.ifBlank { "Global" },
                            colors = colors,
                            bodyFont = tokens.bodyFont,
                            leadingIcon = Icons.Rounded.Public
                        )
                        if (stationGenre.isNotBlank()) {
                            BroadcastMetadataChip(
                                text = stationGenre,
                                colors = colors,
                                bodyFont = tokens.bodyFont,
                                leadingIcon = Icons.Rounded.Radio,
                                accentTint = colors.accent
                            )
                        }
                    }
                }

                // Digital frequency LCD capsule + machined rotary flywheel thumbwheel
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val lcdAccent = when (activeBand) {
                        BroadcastTunerBand.FM -> colors.phosphorCyan
                        BroadcastTunerBand.DAB_PLUS -> colors.phosphorAmber
                        BroadcastTunerBand.SW_WORLD -> colors.phosphorEmerald
                    }
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0A0E17))
                            .border(1.dp, lcdAccent.copy(alpha = 0.38f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = digitalReadout,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            letterSpacing = 0.6.sp,
                            color = lcdAccent,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = activeBand.unitSuffix,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.5.sp,
                            letterSpacing = 0.9.sp,
                            color = colors.glassInkMuted
                        )
                    }

                    BroadcastRotaryTuningKnobCanvas(
                        angleDeg = physics.flywheelAngleDeg,
                        accentColor = colors.accent,
                        isDark = colors.isDark,
                        modifier = Modifier
                            .size(40.dp)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onNextStation()
                            }
                    )
                }
            }

            // 3. RECESSED OPTICAL GLASS FREQUENCY DIAL + 24-BAR AUDIO FFT SPECTRUM BAY
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                WorldRadioGlassDialCanvas(
                    band = activeBand,
                    physics = physics,
                    telemetry = telemetry,
                    isPlaying = isPlaying,
                    isBuffering = isBuffering,
                    colors = colors,
                    onStepPrevStation = onPrevStation,
                    onStepNextStation = onNextStation,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp)
                )

                WorldRadioSpectrumAnalyzerCanvas(
                    physics = physics,
                    spectrumMode = spectrumMode,
                    band = activeBand,
                    isPlaying = isPlaying,
                    colors = colors,
                    onCycleMode = {
                        val entries = BroadcastSpectrumMode.entries
                        val nextIdx = (entries.indexOf(spectrumMode) + 1) % entries.size
                        spectrumMode = entries[nextIdx]
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                )
            }

            // 4. INTEGRATED "ON AIR / LIVE ID" SONG RECOGNITION BANNER
            WorldRadioLiveSongIdBanner(
                detectedSongTitle = detectedSongTitle,
                detectedSongArtist = detectedSongArtist,
                isPlaying = isPlaying,
                isBuffering = isBuffering,
                onIdentifySong = onIdentifySong,
                colors = colors,
                tokens = tokens
            )

            // 5. TACTILE BROADCAST TRANSPORT STRIP
            WorldRadioTransportDeck(
                isPlaying = isPlaying,
                isBuffering = isBuffering,
                isFavorite = isFavorite,
                onTogglePlay = onTogglePlay,
                onPrevStation = onPrevStation,
                onNextStation = onNextStation,
                onToggleFavorite = onToggleFavorite,
                colors = colors,
                tokens = tokens
            )

            // 6. COMPACT STUDIO AUDIO TELEMETRY FOOTER BAR
            WorldRadioTelemetryFooterStrip(
                telemetry = telemetry,
                physics = physics,
                isPlaying = isPlaying,
                colors = colors,
                monoFont = tokens.monoFont
            )
        }
    }
}

@Composable
private fun WorldRadioLiveSongIdBanner(
    detectedSongTitle: String,
    detectedSongArtist: String,
    isPlaying: Boolean,
    isBuffering: Boolean,
    onIdentifySong: () -> Unit,
    colors: BroadcastStudioColors,
    tokens: OrngThemeTokens
) {
    val hasDetected = detectedSongTitle.isNotBlank() || detectedSongArtist.isNotBlank()
    val bannerBg = if (hasDetected) {
        mixBroadcastColor(colors.chassisSubtleFill, colors.accent, if (colors.isDark) 0.16f else 0.10f)
    } else {
        colors.chassisSubtleFill
    }
    val bannerBorder = if (hasDetected) {
        colors.accent.copy(alpha = 0.42f)
    } else {
        colors.chassisBorder
    }
    val safePrimaryInk = ensureBroadcastInk(colors.inkPrimary, bannerBg, 5.2f)
    val safeSecondaryInk = ensureBroadcastMutedInk(colors.inkSecondary, bannerBg, safePrimaryInk)
    val shape = RoundedCornerShape(14.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bannerBg)
            .border(1.1.dp, bannerBorder, shape)
            .padding(horizontal = 11.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Live concentric acoustic radar indicator
        AcousticRadarPulseCanvas(
            isActive = isPlaying || hasDetected,
            pulseColor = if (hasDetected) colors.phosphorEmerald else colors.accent,
            modifier = Modifier.size(34.dp)
        )

        // Detected Song RDS metadata column
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = if (hasDetected) "ON AIR · LIVE ID" else "RDS · LIVE ID",
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 9.sp,
                    letterSpacing = 0.9.sp,
                    color = ensureBroadcastInk(
                        if (hasDetected) colors.phosphorEmerald else colors.accent,
                        bannerBg,
                        4.5f
                    )
                )
                if (isBuffering) {
                    Text(
                        text = "• BUFFERING",
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.5.sp,
                        color = safeSecondaryInk
                    )
                }
            }
            AnimatedContent(
                targetState = Pair(detectedSongTitle, detectedSongArtist),
                transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                label = "radio_detected_song_anim"
            ) { (title, artist) ->
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = title.ifBlank {
                            if (isPlaying) "Tap Identify to recognize track" else "Tune in to detect live track"
                        },
                        fontFamily = tokens.bodyFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = safePrimaryInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                    Text(
                        text = artist.ifBlank {
                            if (isPlaying) "Listening to live broadcast stream" else "Acoustic fingerprint ready"
                        },
                        fontFamily = tokens.bodyFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        color = safeSecondaryInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }
            }
        }

        // Crisp 1-tap Identify Song tactile button
        TactileHardwareButton(
            onClick = onIdentifySong,
            containerColor = colors.accent,
            contentColor = colors.onAccent,
            borderColor = colors.accent.copy(alpha = 0.85f),
            cornerRadius = 11.dp,
            hapticType = HapticFeedbackType.LongPress,
            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "Identify Song",
                    tint = colors.onAccent,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "ID",
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    letterSpacing = 0.8.sp,
                    color = colors.onAccent
                )
            }
        }
    }
}

@Composable
private fun AcousticRadarPulseCanvas(
    isActive: Boolean,
    pulseColor: Color,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "acoustic_radar_pulse")
    val ring1 by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar_ring_1"
    )
    val ring2 by inf.animateFloat(
        initialValue = 0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar_ring_2"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width * 0.5f, size.height * 0.5f)
            val maxR = min(size.width, size.height) * 0.48f

            // Subtle circular backing disc
            drawCircle(
                color = pulseColor.copy(alpha = if (isActive) 0.14f else 0.08f),
                radius = maxR,
                center = c
            )

            if (isActive) {
                val r1 = (ring1 % 1f)
                val r2 = (ring2 % 1f)
                drawCircle(
                    color = pulseColor.copy(alpha = (1f - r1) * 0.65f),
                    radius = maxR * (0.34f + r1 * 0.64f),
                    center = c,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                drawCircle(
                    color = pulseColor.copy(alpha = (1f - r2) * 0.55f),
                    radius = maxR * (0.34f + r2 * 0.64f),
                    center = c,
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }

            // Inner radar center ring
            drawCircle(
                color = pulseColor.copy(alpha = 0.35f),
                radius = maxR * 0.42f,
                center = c,
                style = Stroke(width = 1.dp.toPx())
            )
        }
        Icon(
            imageVector = Icons.Rounded.GraphicEq,
            contentDescription = null,
            tint = pulseColor,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun WorldRadioTransportDeck(
    isPlaying: Boolean,
    isBuffering: Boolean,
    isFavorite: Boolean,
    onTogglePlay: () -> Unit,
    onPrevStation: () -> Unit,
    onNextStation: () -> Unit,
    onToggleFavorite: () -> Unit,
    colors: BroadcastStudioColors,
    tokens: OrngThemeTokens
) {
    val favScale by animateFloatAsState(
        targetValue = if (isFavorite) 1.12f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "radio_fav_scale"
    )
    val inf = rememberInfiniteTransition(label = "radio_buffering_spin")
    val bufferAngle by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1050, easing = LinearEasing)),
        label = "radio_buffer_angle"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // PREV STATION button
        TactileHardwareButton(
            onClick = onPrevStation,
            containerColor = colors.chassisSurfaceElevated,
            contentColor = colors.inkPrimary,
            borderColor = colors.chassisBorderStrong,
            cornerRadius = 13.dp,
            modifier = Modifier
                .weight(1f)
                .height(48.dp),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = "Previous Station",
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "PREV",
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                    letterSpacing = 0.6.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // HERO PLAY / PAUSE button with live buffering arc ring
        TactileHardwareButton(
            onClick = onTogglePlay,
            containerColor = colors.accent,
            contentColor = colors.onAccent,
            borderColor = colors.accent,
            cornerRadius = 15.dp,
            hapticType = HapticFeedbackType.LongPress,
            modifier = Modifier
                .weight(1.45f)
                .height(50.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                    if (isBuffering) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            withTransform({ rotate(bufferAngle, pivot = center) }) {
                                drawArc(
                                    color = colors.onAccent,
                                    startAngle = 0f,
                                    sweepAngle = 250f,
                                    useCenter = false,
                                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                        }
                    } else {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause Radio" else "Play Radio",
                            tint = colors.onAccent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Text(
                    text = when {
                        isBuffering -> "TUNING"
                        isPlaying -> "PAUSE"
                        else -> "TUNE IN"
                    },
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    letterSpacing = 0.9.sp,
                    color = colors.onAccent,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // NEXT STATION button
        TactileHardwareButton(
            onClick = onNextStation,
            containerColor = colors.chassisSurfaceElevated,
            contentColor = colors.inkPrimary,
            borderColor = colors.chassisBorderStrong,
            cornerRadius = 13.dp,
            modifier = Modifier
                .weight(1f)
                .height(48.dp),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "NEXT",
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                    letterSpacing = 0.6.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next Station",
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // FAVORITE heart toggle button
        val favBg = if (isFavorite) {
            mixBroadcastColor(colors.chassisSurfaceElevated, colors.favoriteRose, if (colors.isDark) 0.24f else 0.14f)
        } else {
            colors.chassisSurfaceElevated
        }
        val favInk = if (isFavorite) {
            ensureBroadcastInk(colors.favoriteRose, favBg, 4.5f)
        } else {
            colors.inkSecondary
        }
        TactileHardwareButton(
            onClick = onToggleFavorite,
            containerColor = favBg,
            contentColor = favInk,
            borderColor = if (isFavorite) colors.favoriteRose.copy(alpha = 0.55f) else colors.chassisBorderStrong,
            cornerRadius = 13.dp,
            hapticType = HapticFeedbackType.LongPress,
            modifier = Modifier
                .size(48.dp),
            contentPadding = PaddingValues(0.dp)
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (isFavorite) "Remove Favorite" else "Add Favorite",
                tint = favInk,
                modifier = Modifier
                    .size(21.dp)
                    .scale(favScale)
            )
        }
    }
}

@Composable
private fun WorldRadioTelemetryFooterStrip(
    telemetry: AudioTelemetry,
    physics: BroadcastTunerPhysicsState,
    isPlaying: Boolean,
    colors: BroadcastStudioColors,
    monoFont: FontFamily
) {
    val vuAvg = ((physics.leftVuSmooth + physics.rightVuSmooth) * 0.5f).coerceIn(0.001f, 1f)
    val dbApprox = (-48f + vuAvg * 48f).roundToInt().coerceIn(-48, 0)
    val bassPct = (telemetry.bassEnergy.coerceIn(0f, 1f) * 100f).roundToInt()
    val midPct = (telemetry.midEnergy.coerceIn(0f, 1f) * 100f).roundToInt()
    val airPct = (telemetry.trebleEnergy.coerceIn(0f, 1f) * 100f).roundToInt()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(colors.chassisSubtleFill)
            .border(1.dp, colors.chassisBorder, RoundedCornerShape(9.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = if (isPlaying) "OUT ${if (dbApprox == 0) "0" else dbApprox} dBFS" else "OUT MUTED",
            fontFamily = monoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 9.5.sp,
            color = colors.inkSecondary
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TelemetryBandMicroBar("LOW", if (isPlaying) max(bassPct, 12) else 0, colors.phosphorCyan, colors, monoFont)
            TelemetryBandMicroBar("MID", if (isPlaying) max(midPct, 10) else 0, colors.phosphorAmber, colors, monoFont)
            TelemetryBandMicroBar("AIR", if (isPlaying) max(airPct, 8) else 0, colors.phosphorEmerald, colors, monoFont)
        }
    }
}

@Composable
private fun TelemetryBandMicroBar(
    label: String,
    percent: Int,
    barColor: Color,
    colors: BroadcastStudioColors,
    monoFont: FontFamily
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            fontFamily = monoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 8.5.sp,
            color = colors.inkTertiary
        )
        Box(
            modifier = Modifier
                .width(24.dp)
                .height(5.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(colors.chassisBorder)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth((percent / 100f).coerceIn(0f, 1f))
                    .clip(RoundedCornerShape(999.dp))
                    .background(barColor)
            )
        }
    }
}

// -------------------------------------------------------------------------------------------------
// SECTION 5B: PUBLIC REDESIGNED RADIO STATION CARD
// -------------------------------------------------------------------------------------------------

@Composable
fun BounzeRedesignedRadioStationCard(
    name: String,
    country: String,
    genre: String,
    codecAndBitrate: String,
    isActive: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val colors = rememberBroadcastStudioColors(tokens)
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val cardScale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
        label = "radio_station_card_scale"
    )
    val containerColor by animateColorAsState(
        targetValue = if (isActive) colors.activeSurface else colors.chassisSurface,
        animationSpec = tween(240),
        label = "radio_station_card_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isActive) colors.accent else colors.chassisBorder,
        animationSpec = tween(240),
        label = "radio_station_card_border"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isActive) 1.7.dp else 1.dp,
        animationSpec = tween(240),
        label = "radio_station_card_bw"
    )
    val favScale by animateFloatAsState(
        targetValue = if (isFavorite) 1.12f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "radio_station_fav_scale"
    )

    val freqMhz = remember(name, country, genre) {
        computeStationFrequencyMhz(name, country, genre)
    }
    val qualitySpec = remember(codecAndBitrate) {
        parseAudioQualitySpec(codecAndBitrate, "")
    }
    val safePrimaryInk = ensureBroadcastInk(colors.inkPrimary, containerColor, 5.2f)
    val safeSecondaryInk = ensureBroadcastMutedInk(colors.inkSecondary, containerColor, safePrimaryInk)
    val cardShape = RoundedCornerShape(16.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .scale(cardScale)
            .then(
                if (isActive) {
                    Modifier.shadow(
                        elevation = 6.dp,
                        shape = cardShape,
                        ambientColor = colors.activeGlow,
                        spotColor = colors.activeGlow
                    )
                } else {
                    Modifier
                }
            )
            .clip(cardShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        shape = cardShape,
        color = containerColor,
        border = BorderStroke(borderWidth, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left Broadcast Frequency / Live 3-Bar Equalizer Medallion
            val badgeBg = if (isActive) colors.accent else colors.chassisSubtleFill
            val badgeFg = if (isActive) colors.onAccent else ensureBroadcastInk(colors.inkPrimary, badgeBg, 4.8f)

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(badgeBg)
                    .border(
                        width = 1.dp,
                        color = if (isActive) colors.accent else colors.chassisBorderStrong,
                        shape = RoundedCornerShape(13.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                when {
                    isActive && isPlaying -> {
                        LiveStationMiniEqualizerCanvas(
                            barColor = badgeFg,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    isActive -> {
                        Icon(
                            imageVector = Icons.Rounded.Radio,
                            contentDescription = "Active Station",
                            tint = badgeFg,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    else -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1f", freqMhz),
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.5.sp,
                                color = badgeFg,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "MHz",
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 7.5.sp,
                                color = ensureBroadcastMutedInk(colors.inkTertiary, badgeBg, badgeFg),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Center Station Metadata Column
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = name.ifBlank { "Untitled Station" },
                        fontFamily = tokens.bodyFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = safePrimaryInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                        softWrap = false,
                    )
                    if (isActive) {
                        val liveBg = if (isPlaying) colors.tallyLiveCrimson else colors.accent
                        val liveInk = ensureBroadcastInk(Color.White, liveBg, 4.6f)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(liveBg)
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (isPlaying) "LIVE" else "TUNED",
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 8.sp,
                                letterSpacing = 0.7.sp,
                                color = liveInk
                            )
                        }
                    }
                }

                // Country + Genre + Quality Codec/Bitrate Pill Row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BroadcastQualityPill(
                        label = qualitySpec.displayLabel,
                        tier = qualitySpec.tier,
                        colors = colors,
                        monoFont = tokens.monoFont,
                        compact = true
                    )

                    val metaLine = listOf(country.trim(), genre.trim())
                        .filter { it.isNotBlank() }
                        .joinToString(" · ")
                    if (metaLine.isNotBlank()) {
                        Text(
                            text = metaLine,
                            fontFamily = tokens.bodyFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp,
                            color = safeSecondaryInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                            softWrap = false,
                        )
                    }
                }
            }

            // Right Tactile Favorite Heart Action
            val favTint = if (isFavorite) {
                ensureBroadcastInk(colors.favoriteRose, containerColor, 3.8f)
            } else {
                safeSecondaryInk
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (isFavorite) colors.favoriteRose.copy(alpha = if (colors.isDark) 0.18f else 0.12f)
                        else Color.Transparent
                    )
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleFavorite()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (isFavorite) "Remove from favorites" else "Favorite station",
                    tint = favTint,
                    modifier = Modifier
                        .size(20.dp)
                        .scale(favScale)
                )
            }
        }
    }
}

@Composable
private fun LiveStationMiniEqualizerCanvas(
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "station_mini_eq")
    val bar1 by inf.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.96f,
        animationSpec = infiniteRepeatable(
            animation = tween(420, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq_bar_1"
    )
    val bar2 by inf.animateFloat(
        initialValue = 0.92f,
        targetValue = 0.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(360, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq_bar_2"
    )
    val bar3 by inf.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.88f,
        animationSpec = infiniteRepeatable(
            animation = tween(510, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq_bar_3"
    )

    Canvas(modifier = modifier) {
        val heights = floatArrayOf(bar1, bar2, bar3)
        val gap = 3.2.dp.toPx()
        val barW = ((size.width - gap * 2f) / 3f).coerceAtLeast(2.5.dp.toPx())
        for (i in 0..2) {
            val h = (size.height * heights[i]).coerceAtLeast(4.dp.toPx())
            val x = i * (barW + gap)
            val y = size.height - h
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, y),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f)
            )
        }
    }
}
