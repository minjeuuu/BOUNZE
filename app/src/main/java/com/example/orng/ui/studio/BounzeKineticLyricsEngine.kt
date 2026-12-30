package com.example.orng.ui.studio

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.audio.AudioAnalysisBus
import com.example.orng.lyrics.ExactPhonemeManner
import com.example.orng.lyrics.LiveVocalSyncSnapshot
import com.example.orng.lyrics.SyllableOnsetClass
import com.example.orng.lyrics.TimedLyricLinePlan
import com.example.orng.lyrics.TimedLyricSyllable
import com.example.orng.lyrics.TimedLyricWord
import com.example.orng.lyrics.VocalDeliveryStyle
import com.example.orng.lyrics.VocalFrameState
import com.example.ui.theme.LocalOrngTokens
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

// =================================================================================================
// SECTION 1: PUBLIC MOTION PRESET ENUM & PHYSICS PROFILE SPECIFICATIONS
// =================================================================================================

/**
 * Five signature kinetic typography & vocal-sync animation presets for the BOUNZE! Lyrics Studio.
 * Each preset alters spring physics, spatial depth falloff, word/syllable energy curves,
 * backdrop halo behavior, and typographic emphasis while preserving rock-solid legibility.
 */
enum class BounzeLyricMotionPreset(val id: String, val label: String) {
    LIQUID_GLOW("LIQUID_GLOW", "Liquid Glow"),
    SPRING_POP("SPRING_POP", "Spring Pop"),
    EDITORIAL_WAVE("EDITORIAL_WAVE", "Editorial Wave"),
    KARAOKE_SWEEP("KARAOKE_SWEEP", "Karaoke Sweep"),
    FOCUS_DEPTH("FOCUS_DEPTH", "Focus Depth");

    fun next(): BounzeLyricMotionPreset {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }

    companion object {
        fun fromId(rawId: String?): BounzeLyricMotionPreset {
            if (rawId.isNullOrBlank()) return LIQUID_GLOW
            val normalized = rawId.trim().uppercase()
            return entries.firstOrNull { it.id == normalized || it.name == normalized } ?: LIQUID_GLOW
        }
    }
}

/**
 * Complete spring-physics and optical rendering profile for each [BounzeLyricMotionPreset].
 */
@Immutable
internal data class BounzePresetPhysicsProfile(
    val preset: BounzeLyricMotionPreset,
    val subtitle: String,
    val activeScale: Float,
    val nearScale: Float,
    val midScale: Float,
    val farScale: Float,
    val scaleDamping: Float,
    val scaleStiffness: Float,
    val liftDp: Float,
    val pastAlphaNear: Float,
    val pastAlphaMid: Float,
    val pastAlphaFar: Float,
    val futureAlphaNear: Float,
    val futureAlphaMid: Float,
    val futureAlphaFar: Float,
    val parallaxStepDp: Float,
    val glowRadiusPx: Float,
    val haloIntensity: Float,
    val audioReactivity: Float,
    val activeLetterSpacingSp: Float,
    val inactiveLetterSpacingSp: Float,
    val horizontalEntranceDp: Float,
    val accentRailWidthDp: Float,
    val usesWordChipSpringPop: Boolean,
    val usesKaraokeSweepBar: Boolean,
    val usesEditorialRail: Boolean,
    val usesLiquidAuroraBackdrop: Boolean,
    val usesDepthApertureVignette: Boolean
)

internal fun BounzeLyricMotionPreset.physicsProfile(): BounzePresetPhysicsProfile = when (this) {
    BounzeLyricMotionPreset.LIQUID_GLOW -> BounzePresetPhysicsProfile(
        preset = this,
        subtitle = "Luminous word bloom & silky vocal float",
        activeScale = 1.05f,
        nearScale = 0.965f,
        midScale = 0.945f,
        farScale = 0.93f,
        scaleDamping = 0.78f,
        scaleStiffness = Spring.StiffnessLow,
        liftDp = -3.2f,
        pastAlphaNear = 0.44f,
        pastAlphaMid = 0.34f,
        pastAlphaFar = 0.25f,
        futureAlphaNear = 0.64f,
        futureAlphaMid = 0.50f,
        futureAlphaFar = 0.38f,
        parallaxStepDp = 1.4f,
        glowRadiusPx = 22f,
        haloIntensity = 0.92f,
        audioReactivity = 0.85f,
        activeLetterSpacingSp = 0.12f,
        inactiveLetterSpacingSp = 0f,
        horizontalEntranceDp = 0f,
        accentRailWidthDp = 0f,
        usesWordChipSpringPop = false,
        usesKaraokeSweepBar = false,
        usesEditorialRail = false,
        usesLiquidAuroraBackdrop = true,
        usesDepthApertureVignette = false
    )

    BounzeLyricMotionPreset.SPRING_POP -> BounzePresetPhysicsProfile(
        preset = this,
        subtitle = "Expressive bouncy spring hop per word",
        activeScale = 1.062f,
        nearScale = 0.955f,
        midScale = 0.935f,
        farScale = 0.915f,
        scaleDamping = Spring.DampingRatioMediumBouncy,
        scaleStiffness = Spring.StiffnessMedium,
        liftDp = -5.4f,
        pastAlphaNear = 0.46f,
        pastAlphaMid = 0.36f,
        pastAlphaFar = 0.28f,
        futureAlphaNear = 0.68f,
        futureAlphaMid = 0.54f,
        futureAlphaFar = 0.42f,
        parallaxStepDp = 2.0f,
        glowRadiusPx = 15f,
        haloIntensity = 0.66f,
        audioReactivity = 1.0f,
        activeLetterSpacingSp = 0.08f,
        inactiveLetterSpacingSp = 0f,
        horizontalEntranceDp = 0f,
        accentRailWidthDp = 0f,
        usesWordChipSpringPop = true,
        usesKaraokeSweepBar = false,
        usesEditorialRail = false,
        usesLiquidAuroraBackdrop = false,
        usesDepthApertureVignette = false
    )

    BounzeLyricMotionPreset.EDITORIAL_WAVE -> BounzePresetPhysicsProfile(
        preset = this,
        subtitle = "Magazine typography with staggered cadence",
        activeScale = 1.032f,
        nearScale = 0.975f,
        midScale = 0.962f,
        farScale = 0.95f,
        scaleDamping = 0.86f,
        scaleStiffness = Spring.StiffnessMediumLow,
        liftDp = -1.5f,
        pastAlphaNear = 0.50f,
        pastAlphaMid = 0.40f,
        pastAlphaFar = 0.30f,
        futureAlphaNear = 0.70f,
        futureAlphaMid = 0.56f,
        futureAlphaFar = 0.44f,
        parallaxStepDp = 0.8f,
        glowRadiusPx = 9f,
        haloIntensity = 0.35f,
        audioReactivity = 0.52f,
        activeLetterSpacingSp = 0.22f,
        inactiveLetterSpacingSp = 0.05f,
        horizontalEntranceDp = 8.5f,
        accentRailWidthDp = 3.5f,
        usesWordChipSpringPop = false,
        usesKaraokeSweepBar = false,
        usesEditorialRail = true,
        usesLiquidAuroraBackdrop = false,
        usesDepthApertureVignette = false
    )

    BounzeLyricMotionPreset.KARAOKE_SWEEP -> BounzePresetPhysicsProfile(
        preset = this,
        subtitle = "High-contrast sweep fill & vocal energy pulse",
        activeScale = 1.045f,
        nearScale = 0.96f,
        midScale = 0.945f,
        farScale = 0.93f,
        scaleDamping = 0.80f,
        scaleStiffness = Spring.StiffnessMedium,
        liftDp = -2.4f,
        pastAlphaNear = 0.46f,
        pastAlphaMid = 0.36f,
        pastAlphaFar = 0.26f,
        futureAlphaNear = 0.66f,
        futureAlphaMid = 0.52f,
        futureAlphaFar = 0.40f,
        parallaxStepDp = 1.2f,
        glowRadiusPx = 18f,
        haloIntensity = 0.78f,
        audioReactivity = 1.15f,
        activeLetterSpacingSp = 0.06f,
        inactiveLetterSpacingSp = 0f,
        horizontalEntranceDp = 0f,
        accentRailWidthDp = 0f,
        usesWordChipSpringPop = false,
        usesKaraokeSweepBar = true,
        usesEditorialRail = false,
        usesLiquidAuroraBackdrop = false,
        usesDepthApertureVignette = false
    )

    BounzeLyricMotionPreset.FOCUS_DEPTH -> BounzePresetPhysicsProfile(
        preset = this,
        subtitle = "Cinema depth-of-field distance curve & parallax",
        activeScale = 1.048f,
        nearScale = 0.945f,
        midScale = 0.892f,
        farScale = 0.845f,
        scaleDamping = 0.82f,
        scaleStiffness = Spring.StiffnessLow,
        liftDp = -3.8f,
        pastAlphaNear = 0.50f,
        pastAlphaMid = 0.29f,
        pastAlphaFar = 0.17f,
        futureAlphaNear = 0.64f,
        futureAlphaMid = 0.38f,
        futureAlphaFar = 0.22f,
        parallaxStepDp = 4.6f,
        glowRadiusPx = 16f,
        haloIntensity = 0.62f,
        audioReactivity = 0.65f,
        activeLetterSpacingSp = 0.14f,
        inactiveLetterSpacingSp = -0.18f,
        horizontalEntranceDp = 0f,
        accentRailWidthDp = 0f,
        usesWordChipSpringPop = false,
        usesKaraokeSweepBar = false,
        usesEditorialRail = false,
        usesLiquidAuroraBackdrop = false,
        usesDepthApertureVignette = true
    )
}

// =================================================================================================
// SECTION 2: ADAPTIVE HIGH-CONTRAST COLOR ENGINE (ZERO DARK-ON-DARK / LIGHT-ON-LIGHT)
// =================================================================================================

@Immutable
internal data class BounzeKineticColorScheme(
    val activeSungInk: Color,
    val activeCurrentWordInk: Color,
    val activeUnsungInk: Color,
    val pastLineInk: Color,
    val futureLineInk: Color,
    val pronunciationActiveInk: Color,
    val pronunciationInactiveInk: Color,
    val translationActiveInk: Color,
    val translationInactiveInk: Color,
    val glowColor: Color,
    val sweepHighlightColor: Color,
    val sweepTrackColor: Color,
    val accentRailColor: Color,
    val haloPrimaryColor: Color,
    val haloSecondaryColor: Color,
    val activeCardSurface: Color,
    val activeCardBorder: Color,
    val activeWordPillBg: Color,
    val activeWordPillBorder: Color,
    val rippleTint: Color,
    val microBadgeBg: Color,
    val microBadgeInk: Color
)

/**
 * Computes WCAG relative contrast ratio between two opaque/semi-opaque colors.
 */
private fun wcagContrastRatio(a: Color, b: Color): Float {
    val lumA = a.copy(alpha = 1f).luminance()
    val lumB = b.copy(alpha = 1f).luminance()
    val lighter = max(lumA, lumB)
    val darker = min(lumA, lumB)
    return (lighter + 0.05f) / (darker + 0.05f)
}

/**
 * Guarantees a foreground color meets a minimum contrast ratio against an estimated backdrop.
 * Shifts toward crisp pure white on dark backdrops or deep obsidian ink on light backdrops.
 */
private fun ensureLegibleInk(
    candidate: Color,
    isDarkBackdrop: Boolean,
    minContrast: Float = 5.4f
): Color {
    val backdropAnchor = if (isDarkBackdrop) Color(0xFF0E1016) else Color(0xFFF6F5F1)
    val safeTarget = if (isDarkBackdrop) Color(0xFFF8FAFF) else Color(0xFF10131C)
    val opaque = candidate.copy(alpha = 1f)
    if (wcagContrastRatio(opaque, backdropAnchor) >= minContrast) {
        return opaque
    }
    var adjusted = opaque
    for (step in 1..6) {
        val fraction = step / 6f
        adjusted = lerp(opaque, safeTarget, fraction)
        if (wcagContrastRatio(adjusted, backdropAnchor) >= minContrast) {
            return adjusted
        }
    }
    return safeTarget
}

/**
 * Ensures an accent highlight remains vivid yet clearly visible against both light and dark backdrops.
 * For example, neon acid lime (#CCFF00) looks electric on dark backdrops, whereas on light paper
 * themes we deepen its saturation/luminance so text sweeps and progress bars stay razor-sharp.
 */
private fun adaptAccentForBackdrop(
    accentColor: Color,
    isDarkBackdrop: Boolean
): Color {
    val opaque = accentColor.copy(alpha = 1f)
    val lum = opaque.luminance()
    return if (isDarkBackdrop) {
        when {
            lum < 0.22f -> lerp(opaque, Color(0xFFFFFFFF), 0.42f)
            lum < 0.34f -> lerp(opaque, Color(0xFFFFFFFF), 0.20f)
            else -> opaque
        }
    } else {
        when {
            lum > 0.62f -> lerp(opaque, Color(0xFF131826), 0.56f)
            lum > 0.46f -> lerp(opaque, Color(0xFF131826), 0.34f)
            else -> opaque
        }
    }
}

/**
 * Resolves a complete, theme-harmonized, contrast-verified palette for the kinetic lyric line.
 */
internal fun resolveKineticColorScheme(
    primaryInk: Color,
    mutedInk: Color,
    accentColor: Color,
    isDarkBackdrop: Boolean,
    preset: BounzeLyricMotionPreset
): BounzeKineticColorScheme {
    val safePrimary = ensureLegibleInk(primaryInk, isDarkBackdrop, minContrast = 7.2f)
    val safeMuted = ensureLegibleInk(mutedInk, isDarkBackdrop, minContrast = 4.2f)
    val safeAccent = adaptAccentForBackdrop(accentColor, isDarkBackdrop)

    // Current-word highlight color tailored to preset character
    val currentWordInk = when (preset) {
        BounzeLyricMotionPreset.KARAOKE_SWEEP -> {
            if (isDarkBackdrop) {
                lerp(safePrimary, safeAccent, 0.48f)
            } else {
                lerp(safePrimary, safeAccent, 0.72f)
            }
        }
        BounzeLyricMotionPreset.LIQUID_GLOW -> {
            if (isDarkBackdrop) Color(0xFFFFFFFF) else safePrimary
        }
        BounzeLyricMotionPreset.SPRING_POP -> {
            if (isDarkBackdrop) lerp(Color.White, safeAccent, 0.28f) else safePrimary
        }
        BounzeLyricMotionPreset.EDITORIAL_WAVE -> safePrimary
        BounzeLyricMotionPreset.FOCUS_DEPTH -> if (isDarkBackdrop) Color.White else safePrimary
    }

    val sungInk = when (preset) {
        BounzeLyricMotionPreset.KARAOKE_SWEEP -> {
            if (isDarkBackdrop) lerp(safePrimary, safeAccent, 0.26f)
            else lerp(safePrimary, safeAccent, 0.45f)
        }
        else -> safePrimary
    }

    val unsungAlpha = when (preset) {
        BounzeLyricMotionPreset.KARAOKE_SWEEP -> if (isDarkBackdrop) 0.44f else 0.42f
        BounzeLyricMotionPreset.LIQUID_GLOW -> if (isDarkBackdrop) 0.46f else 0.44f
        BounzeLyricMotionPreset.SPRING_POP -> if (isDarkBackdrop) 0.50f else 0.48f
        BounzeLyricMotionPreset.EDITORIAL_WAVE -> if (isDarkBackdrop) 0.54f else 0.50f
        BounzeLyricMotionPreset.FOCUS_DEPTH -> if (isDarkBackdrop) 0.48f else 0.46f
    }

    val unsungInk = lerp(safePrimary, safeMuted, 0.35f).copy(alpha = unsungAlpha)
    val pastInk = safeMuted.copy(alpha = if (isDarkBackdrop) 0.78f else 0.74f)
    val futureInk = lerp(safePrimary, safeMuted, 0.28f).copy(alpha = if (isDarkBackdrop) 0.88f else 0.84f)

    val pronActive = if (isDarkBackdrop) {
        lerp(safeAccent, Color.White, 0.38f).copy(alpha = 0.94f)
    } else {
        lerp(safeAccent, safePrimary, 0.36f).copy(alpha = 0.92f)
    }
    val pronInactive = safeMuted.copy(alpha = if (isDarkBackdrop) 0.76f else 0.72f)

    val transActive = lerp(safePrimary, safeMuted, 0.25f).copy(alpha = if (isDarkBackdrop) 0.88f else 0.86f)
    val transInactive = safeMuted.copy(alpha = if (isDarkBackdrop) 0.68f else 0.66f)

    val glowTint = if (isDarkBackdrop) {
        lerp(safeAccent, Color.White, 0.24f)
    } else {
        lerp(safeAccent, safePrimary, 0.20f)
    }

    val haloPrimary = if (isDarkBackdrop) {
        safeAccent.copy(alpha = 0.30f)
    } else {
        safeAccent.copy(alpha = 0.18f)
    }
    val haloSecondary = if (isDarkBackdrop) {
        lerp(safeAccent, Color(0xFFFFFFFF), 0.40f).copy(alpha = 0.16f)
    } else {
        lerp(safeAccent, safePrimary, 0.30f).copy(alpha = 0.10f)
    }

    val activeCardSurface = when {
        preset == BounzeLyricMotionPreset.EDITORIAL_WAVE && isDarkBackdrop ->
            Color.White.copy(alpha = 0.055f)
        preset == BounzeLyricMotionPreset.EDITORIAL_WAVE && !isDarkBackdrop ->
            Color.Black.copy(alpha = 0.045f)
        preset == BounzeLyricMotionPreset.KARAOKE_SWEEP && isDarkBackdrop ->
            safeAccent.copy(alpha = 0.085f)
        preset == BounzeLyricMotionPreset.KARAOKE_SWEEP && !isDarkBackdrop ->
            safeAccent.copy(alpha = 0.09f)
        isDarkBackdrop -> Color.White.copy(alpha = 0.04f)
        else -> Color.Black.copy(alpha = 0.032f)
    }

    val activeCardBorder = if (isDarkBackdrop) {
        safeAccent.copy(alpha = 0.24f)
    } else {
        safeAccent.copy(alpha = 0.28f)
    }

    val activeWordPillBg = if (isDarkBackdrop) {
        safeAccent.copy(alpha = 0.20f)
    } else {
        safeAccent.copy(alpha = 0.16f)
    }
    val activeWordPillBorder = if (isDarkBackdrop) {
        safeAccent.copy(alpha = 0.45f)
    } else {
        safeAccent.copy(alpha = 0.42f)
    }

    val microBadgeBg = if (isDarkBackdrop) {
        safeAccent.copy(alpha = 0.18f)
    } else {
        safeAccent.copy(alpha = 0.15f)
    }
    val microBadgeInk = ensureLegibleInk(safeAccent, isDarkBackdrop, minContrast = 4.6f)

    return BounzeKineticColorScheme(
        activeSungInk = sungInk,
        activeCurrentWordInk = ensureLegibleInk(currentWordInk, isDarkBackdrop, minContrast = 5.8f),
        activeUnsungInk = unsungInk,
        pastLineInk = pastInk,
        futureLineInk = futureInk,
        pronunciationActiveInk = pronActive,
        pronunciationInactiveInk = pronInactive,
        translationActiveInk = transActive,
        translationInactiveInk = transInactive,
        glowColor = glowTint,
        sweepHighlightColor = safeAccent,
        sweepTrackColor = if (isDarkBackdrop) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.12f),
        accentRailColor = safeAccent,
        haloPrimaryColor = haloPrimary,
        haloSecondaryColor = haloSecondary,
        activeCardSurface = activeCardSurface,
        activeCardBorder = activeCardBorder,
        activeWordPillBg = activeWordPillBg,
        activeWordPillBorder = activeWordPillBorder,
        rippleTint = safeAccent,
        microBadgeBg = microBadgeBg,
        microBadgeInk = microBadgeInk
    )
}

// =================================================================================================
// SECTION 3: WORD & SYLLABLE TOKENIZER + REAL-TIME VOCAL TIMING SOLVER
// =================================================================================================

@Immutable
internal data class KineticSyllableToken(
    val text: String,
    val startFrac: Float,
    val endFrac: Float,
    val startMs: Long,
    val endMs: Long,
    val onsetClass: SyllableOnsetClass,
    val isSustainedTarget: Boolean,
    val hasTrailingPause: Boolean,
    val isPlosiveBurst: Boolean
)

@Immutable
internal data class KineticWordToken(
    val wordIndex: Int,
    val text: String,
    val trailingSpace: String,
    val startFrac: Float,
    val endFrac: Float,
    val startMs: Long,
    val endMs: Long,
    val syllables: List<KineticSyllableToken>,
    val hasPlosiveOnset: Boolean,
    val isSustainedWord: Boolean
)

@Immutable
internal data class KineticLineTimingSnapshot(
    val lineProgress: Float,
    val activeWordIndex: Int,
    val activeSyllableFill: Float,
    val usesTimedWordPlan: Boolean,
    val usesEnhancedTimestamps: Boolean,
    val deliveryStyle: VocalDeliveryStyle,
    val isVoiceActive: Boolean,
    val isMelismaHolding: Boolean,
    val vocalEnergy: Float,
    val vocalOnsetFlux: Float,
    val syncConfidence: Float,
    val frameState: VocalFrameState,
    val matchedPhonemeTag: String,
    val localTempoRatio: Float
)

/**
 * Checks whether a Unicode character belongs to CJK / Hangul / Kana / Thai / Baybayin scripts
 * where space-delimited English splitting would collapse an entire phrase into one giant token.
 */
private fun isIdeographicOrSyllabicScript(ch: Char): Boolean {
    val code = ch.code
    return (code in 0x3040..0x30FF) || // Hiragana & Katakana
        (code in 0x3400..0x4DBF) ||    // CJK Extension A
        (code in 0x4E00..0x9FFF) ||    // CJK Unified Ideographs
        (code in 0xAC00..0xD7AF) ||    // Hangul Syllables
        (code in 0x1700..0x171F)       // Tagalog / Baybayin
}

/**
 * Computes phonetic duration weight for a fallback text token so longer/multi-vowel words
 * sweep at a natural singing cadence even when word-level timestamps are absent.
 */
private fun estimateTokenAcousticWeight(token: String): Float {
    if (token.isBlank()) return 0.5f
    var weight = 0f
    var vowelCount = 0
    val vowels = "aeiouyAEIOUYáéíóúàèìòùâêîôûäëïöü"
    for (ch in token) {
        when {
            isIdeographicOrSyllabicScript(ch) -> weight += 1.25f
            ch in vowels -> {
                vowelCount++
                weight += 1.05f
            }
            ch.isLetterOrDigit() -> weight += 0.42f
            ch == ',' || ch == ';' -> weight += 0.85f
            ch == '.' || ch == '!' || ch == '?' -> weight += 1.1f
            else -> weight += 0.25f
        }
    }
    return max(0.85f, weight + if (vowelCount == 0) 0.4f else 0f)
}

/**
 * Builds normalized [KineticWordToken] list from an existing [TimedLyricLinePlan] when valid
 * and matching the line text, or falls back to a linguistically weighted synthetic tokenizer.
 */
internal fun resolveKineticWordTokens(
    originalText: String,
    activeLinePlan: TimedLyricLinePlan?
): List<KineticWordToken> {
    val trimmed = originalText.trim()
    if (trimmed.isEmpty()) return emptyList()

    if (activeLinePlan != null && activeLinePlan.words.isNotEmpty()) {
        val planJoined = buildString {
            activeLinePlan.words.forEach { w ->
                append(w.text)
                append(w.trailingSpace)
            }
        }.trim()
        // Use exact timed word plan whenever its length reasonably matches the displayed lyric
        val lengthDelta = abs(planJoined.length - trimmed.length)
        if (planJoined.isNotEmpty() && lengthDelta <= max(6, trimmed.length / 3)) {
            return activeLinePlan.words.map { word: TimedLyricWord ->
                val sylTokens = if (word.syllables.isNotEmpty()) {
                    word.syllables.map { syl: TimedLyricSyllable ->
                        KineticSyllableToken(
                            text = syl.text,
                            startFrac = syl.startFrac.coerceIn(0f, 1f),
                            endFrac = syl.endFrac.coerceIn(syl.startFrac.coerceIn(0f, 1f), 1f),
                            startMs = syl.startMs,
                            endMs = max(syl.startMs + 45L, syl.endMs),
                            onsetClass = syl.onsetClass,
                            isSustainedTarget = syl.isSustainedTarget,
                            hasTrailingPause = syl.hasTrailingPause,
                            isPlosiveBurst = syl.onsetClass == SyllableOnsetClass.PLOSIVE ||
                                syl.phonemeProfile.onsetManner == ExactPhonemeManner.STOP_PLOSIVE ||
                                syl.phonemeProfile.expectsPlosiveBurst > 0.45f
                        )
                    }
                } else {
                    listOf(
                        KineticSyllableToken(
                            text = word.text,
                            startFrac = word.startFrac.coerceIn(0f, 1f),
                            endFrac = word.endFrac.coerceIn(word.startFrac.coerceIn(0f, 1f), 1f),
                            startMs = word.startMs,
                            endMs = max(word.startMs + 60L, word.endMs),
                            onsetClass = SyllableOnsetClass.VOWEL_ONSET,
                            isSustainedTarget = false,
                            hasTrailingPause = false,
                            isPlosiveBurst = false
                        )
                    )
                }

                KineticWordToken(
                    wordIndex = word.wordIndex,
                    text = word.text,
                    trailingSpace = word.trailingSpace,
                    startFrac = word.startFrac.coerceIn(0f, 1f),
                    endFrac = word.endFrac.coerceIn(word.startFrac.coerceIn(0f, 1f), 1f),
                    startMs = word.startMs,
                    endMs = max(word.startMs + 60L, word.endMs),
                    syllables = sylTokens,
                    hasPlosiveOnset = sylTokens.firstOrNull()?.isPlosiveBurst == true,
                    isSustainedWord = sylTokens.any { it.isSustainedTarget }
                )
            }
        }
    }

    // Fallback: smart multilingual word/character chunking with natural phonetic weighting
    val rawPieces = ArrayList<Pair<String, String>>()
    val hasSpaces = trimmed.any { it.isWhitespace() }
    if (hasSpaces) {
        var idx = 0
        val n = trimmed.length
        while (idx < n) {
            val wordStart = idx
            while (idx < n && !trimmed[idx].isWhitespace()) idx++
            val wordText = trimmed.substring(wordStart, idx)
            val spaceStart = idx
            while (idx < n && trimmed[idx].isWhitespace()) idx++
            val trailing = if (idx > spaceStart) " " else ""
            if (wordText.isNotEmpty()) {
                rawPieces.add(wordText to trailing)
            }
        }
    } else {
        // Space-less CJK/Kana/Baybayin phrase: chunk into 2-char lyrical beats for smooth glow sweep
        var idx = 0
        val n = trimmed.length
        while (idx < n) {
            val step = if (isIdeographicOrSyllabicScript(trimmed[idx])) {
                min(2, n - idx)
            } else {
                var end = idx + 1
                while (end < n && !isIdeographicOrSyllabicScript(trimmed[end])) end++
                end - idx
            }
            rawPieces.add(trimmed.substring(idx, idx + step) to "")
            idx += step
        }
    }

    if (rawPieces.isEmpty()) return emptyList()

    val weights = rawPieces.map { estimateTokenAcousticWeight(it.first) }
    val totalWeight = weights.sum().coerceAtLeast(0.01f)
    var runningWeight = 0f
    val lineStartMs = activeLinePlan?.startMs ?: 0L
    val lineDurMs = ((activeLinePlan?.endMs ?: 3200L) - lineStartMs).coerceAtLeast(450L)

    return rawPieces.mapIndexed { idx, (wordText, trailingSpace) ->
        val startFrac = (runningWeight / totalWeight).coerceIn(0f, 1f)
        runningWeight += weights[idx]
        val endFrac = (runningWeight / totalWeight).coerceIn(startFrac, 1f)
        val wStartMs = lineStartMs + (lineDurMs * startFrac).toLong()
        val wEndMs = max(wStartMs + 70L, lineStartMs + (lineDurMs * endFrac).toLong())
        val firstChar = wordText.firstOrNull()?.lowercaseChar() ?: 'a'
        val onset = when (firstChar) {
            'p', 'b', 't', 'd', 'k', 'g', 'c' -> SyllableOnsetClass.PLOSIVE
            's', 'z', 'f', 'v' -> SyllableOnsetClass.SIBILANT
            'm', 'n', 'l', 'r', 'w', 'y' -> SyllableOnsetClass.NASAL_LIQUID
            else -> SyllableOnsetClass.VOWEL_ONSET
        }
        val syntheticSyllable = KineticSyllableToken(
            text = wordText,
            startFrac = startFrac,
            endFrac = endFrac,
            startMs = wStartMs,
            endMs = wEndMs,
            onsetClass = onset,
            isSustainedTarget = idx == rawPieces.lastIndex,
            hasTrailingPause = wordText.endsWith(",") || wordText.endsWith("."),
            isPlosiveBurst = onset == SyllableOnsetClass.PLOSIVE
        )
        KineticWordToken(
            wordIndex = idx,
            text = wordText,
            trailingSpace = trailingSpace,
            startFrac = startFrac,
            endFrac = endFrac,
            startMs = wStartMs,
            endMs = wEndMs,
            syllables = listOf(syntheticSyllable),
            hasPlosiveOnset = onset == SyllableOnsetClass.PLOSIVE,
            isSustainedWord = idx == rawPieces.lastIndex
        )
    }
}

/**
 * Solves the instantaneous progress (0f..1f) and active word index for the currently singing line,
 * blending [TimedLyricLinePlan], [LiveVocalSyncSnapshot], and raw playback [positionMs].
 */
internal fun solveKineticLineTiming(
    isActive: Boolean,
    isPast: Boolean,
    tokens: List<KineticWordToken>,
    activeLinePlan: TimedLyricLinePlan?,
    vocalSnap: LiveVocalSyncSnapshot,
    positionMs: Long
): KineticLineTimingSnapshot {
    if (!isActive) {
        return KineticLineTimingSnapshot(
            lineProgress = if (isPast) 1f else 0f,
            activeWordIndex = if (isPast) tokens.lastIndex else -1,
            activeSyllableFill = if (isPast) 1f else 0f,
            usesTimedWordPlan = false,
            usesEnhancedTimestamps = false,
            deliveryStyle = VocalDeliveryStyle.STANDARD_POP,
            isVoiceActive = false,
            isMelismaHolding = false,
            vocalEnergy = 0f,
            vocalOnsetFlux = 0f,
            syncConfidence = 0f,
            frameState = VocalFrameState.SILENCE,
            matchedPhonemeTag = "",
            localTempoRatio = 1f
        )
    }

    // 1. Compute clock-based progress from activeLinePlan if available
    val clockProgress: Float = if (activeLinePlan != null && activeLinePlan.endMs > activeLinePlan.startMs) {
        val adjustedPosMs = positionMs + vocalSnap.autoDriftMs
        val raw = (adjustedPosMs - activeLinePlan.startMs).toFloat() /
            (activeLinePlan.endMs - activeLinePlan.startMs).coerceAtLeast(180L).toFloat()
        raw.coerceIn(0f, 1f)
    } else {
        vocalSnap.voiceAdjustedProgress.coerceIn(0f, 1f)
    }

    // 2. Blend vocal-engine progress with clock progress weighted by sync confidence
    val hasLiveVocalProgress = vocalSnap.voiceAdjustedProgress > 0.001f || vocalSnap.syncConfidence > 0.12f
    val blendedProgress = when {
        activeLinePlan?.usesEnhancedTimestamps == true -> {
            // Enhanced word/syllable LRC timestamps are already ultra-accurate; nudge lightly with vocal snap
            val vWeight = (vocalSnap.syncConfidence * 0.28f).coerceIn(0f, 0.28f)
            lerpFloat(clockProgress, vocalSnap.voiceAdjustedProgress.coerceIn(0f, 1f), vWeight)
        }
        hasLiveVocalProgress && activeLinePlan != null -> {
            val vWeight = (0.35f + vocalSnap.syncConfidence * 0.50f).coerceIn(0.35f, 0.85f)
            lerpFloat(clockProgress, vocalSnap.voiceAdjustedProgress.coerceIn(0f, 1f), vWeight)
        }
        hasLiveVocalProgress -> vocalSnap.voiceAdjustedProgress.coerceIn(0f, 1f)
        else -> clockProgress
    }.coerceIn(0f, 1f)

    // 3. Determine exact active word index
    val resolvedWordIdx = when {
        vocalSnap.activeWordIndex in tokens.indices && vocalSnap.syncConfidence >= 0.30f -> {
            vocalSnap.activeWordIndex
        }
        activeLinePlan != null && activeLinePlan.usesEnhancedTimestamps && tokens.isNotEmpty() -> {
            val adjustedPos = positionMs + vocalSnap.autoDriftMs
            val byMs = tokens.indexOfLast { adjustedPos >= it.startMs }
            if (byMs >= 0) byMs else 0
        }
        tokens.isNotEmpty() -> {
            val byFrac = tokens.indexOfFirst { blendedProgress >= it.startFrac && blendedProgress <= it.endFrac }
            when {
                byFrac >= 0 -> byFrac
                blendedProgress >= 0.99f -> tokens.lastIndex
                else -> tokens.indexOfLast { blendedProgress >= it.startFrac }.coerceAtLeast(0)
            }
        }
        else -> -1
    }

    return KineticLineTimingSnapshot(
        lineProgress = blendedProgress,
        activeWordIndex = resolvedWordIdx,
        activeSyllableFill = vocalSnap.activeSyllableFill.coerceIn(0f, 1f),
        usesTimedWordPlan = activeLinePlan != null && activeLinePlan.words.isNotEmpty(),
        usesEnhancedTimestamps = activeLinePlan?.usesEnhancedTimestamps == true,
        deliveryStyle = activeLinePlan?.deliveryStyle ?: VocalDeliveryStyle.STANDARD_POP,
        isVoiceActive = vocalSnap.isVoiceActive,
        isMelismaHolding = vocalSnap.isMelismaHolding || vocalSnap.frameState == VocalFrameState.MELISMA_HOLD,
        vocalEnergy = vocalSnap.vocalEnergy.coerceIn(0f, 1f),
        vocalOnsetFlux = vocalSnap.vocalOnsetFlux.coerceIn(0f, 1f),
        syncConfidence = vocalSnap.syncConfidence.coerceIn(0f, 1f),
        frameState = vocalSnap.frameState,
        matchedPhonemeTag = vocalSnap.matchedPhonemeTag,
        localTempoRatio = vocalSnap.localTempoRatio.coerceIn(0.65f, 1.55f)
    )
}

/**
 * Evaluates smooth progressive fill (0f..1f) for a single word token given timing state and playback clock.
 */
internal fun evaluateWordFillProgress(
    word: KineticWordToken,
    timing: KineticLineTimingSnapshot,
    positionMs: Long,
    autoDriftMs: Long
): Float {
    val adjustedPos = positionMs + autoDriftMs
    if (timing.usesEnhancedTimestamps && word.endMs > word.startMs) {
        val raw = (adjustedPos - word.startMs).toFloat() / (word.endMs - word.startMs).coerceAtLeast(60L).toFloat()
        return smoothStep01(raw)
    }

    if (timing.activeWordIndex >= 0) {
        if (word.wordIndex < timing.activeWordIndex) return 1f
        if (word.wordIndex > timing.activeWordIndex) {
            // Subtle lookahead anticipation just before the word starts
            val span = (word.endFrac - word.startFrac).coerceAtLeast(0.02f)
            val pre = ((timing.lineProgress - (word.startFrac - span * 0.14f)) / (span * 0.14f)).coerceIn(0f, 1f)
            return pre * 0.08f
        }
        // Inside active word: blend fractional progress with vocal engine syllable fill
        val span = (word.endFrac - word.startFrac).coerceAtLeast(0.02f)
        val fracFill = ((timing.lineProgress - word.startFrac) / span).coerceIn(0f, 1f)
        val blended = if (timing.syncConfidence > 0.25f && timing.activeSyllableFill > 0.001f) {
            lerpFloat(fracFill, timing.activeSyllableFill, 0.45f)
        } else {
            fracFill
        }
        return smoothStep01(blended.coerceIn(0.06f, 1f))
    }

    val span = (word.endFrac - word.startFrac).coerceAtLeast(0.02f)
    val raw = (timing.lineProgress - word.startFrac) / span
    return smoothStep01(raw)
}

/**
 * Evaluates smooth progressive fill (0f..1f) for a syllable inside a word.
 */
internal fun evaluateSyllableFillProgress(
    syllable: KineticSyllableToken,
    wordFill: Float,
    syllableIndex: Int,
    syllableCount: Int,
    timing: KineticLineTimingSnapshot,
    positionMs: Long,
    autoDriftMs: Long
): Float {
    if (timing.usesEnhancedTimestamps && syllable.endMs > syllable.startMs) {
        val adjustedPos = positionMs + autoDriftMs
        val raw = (adjustedPos - syllable.startMs).toFloat() /
            (syllable.endMs - syllable.startMs).coerceAtLeast(45L).toFloat()
        return smoothStep01(raw)
    }
    if (syllableCount <= 1) return wordFill
    val sliceSize = 1f / syllableCount.toFloat()
    val localStart = syllableIndex * sliceSize
    val raw = (wordFill - localStart) / sliceSize
    return smoothStep01(raw)
}

// =================================================================================================
// SECTION 4: DISTANCE-FIELD & MOTION PHYSICS CALCULATOR
// =================================================================================================

@Immutable
internal data class KineticLineSpatialTargets(
    val distance: Int,
    val absDistance: Int,
    val isActive: Boolean,
    val isPast: Boolean,
    val isFuture: Boolean,
    val targetScale: Float,
    val targetAlpha: Float,
    val targetTranslationYDp: Float,
    val targetTranslationXDp: Float,
    val targetGlowAlpha: Float,
    val targetCardSurfaceAlpha: Float,
    val targetLetterSpacingSp: Float
)

internal fun computeSpatialTargets(
    lineIndex: Int,
    activeIndex: Int,
    profile: BounzePresetPhysicsProfile
): KineticLineSpatialTargets {
    val distance = lineIndex - activeIndex
    val absDist = abs(distance)
    val isActive = distance == 0
    val isPast = distance < 0
    val isFuture = distance > 0

    val targetScale = when (absDist) {
        0 -> profile.activeScale
        1 -> profile.nearScale
        2 -> profile.midScale
        else -> (profile.farScale - ((absDist - 3).coerceAtMost(4) * 0.012f)).coerceAtLeast(0.80f)
    }

    val targetAlpha = when {
        isActive -> 1.0f
        isPast -> when (absDist) {
            1 -> profile.pastAlphaNear
            2 -> profile.pastAlphaMid
            else -> (profile.pastAlphaFar - ((absDist - 3).coerceAtMost(3) * 0.03f)).coerceAtLeast(0.14f)
        }
        else -> when (absDist) {
            1 -> profile.futureAlphaNear
            2 -> profile.futureAlphaMid
            else -> (profile.futureAlphaFar - ((absDist - 3).coerceAtMost(3) * 0.04f)).coerceAtLeast(0.18f)
        }
    }

    val targetTranslationYDp = when {
        isActive -> profile.liftDp
        else -> {
            // Subtle vertical parallax drift proportional to signed distance
            val clampedSigned = distance.coerceIn(-4, 4).toFloat()
            clampedSigned * profile.parallaxStepDp
        }
    }

    val targetTranslationXDp = when {
        !profile.usesEditorialRail -> 0f
        isActive -> profile.horizontalEntranceDp
        absDist == 1 -> profile.horizontalEntranceDp * 0.25f
        else -> 0f
    }

    val targetGlowAlpha = if (isActive) profile.haloIntensity else 0f
    val targetCardSurfaceAlpha = if (isActive) 1f else 0f
    val targetLetterSpacingSp = if (isActive) {
        profile.activeLetterSpacingSp
    } else {
        profile.inactiveLetterSpacingSp * min(absDist, 3).toFloat() * 0.45f
    }

    return KineticLineSpatialTargets(
        distance = distance,
        absDistance = absDist,
        isActive = isActive,
        isPast = isPast,
        isFuture = isFuture,
        targetScale = targetScale,
        targetAlpha = targetAlpha,
        targetTranslationYDp = targetTranslationYDp,
        targetTranslationXDp = targetTranslationXDp,
        targetGlowAlpha = targetGlowAlpha,
        targetCardSurfaceAlpha = targetCardSurfaceAlpha,
        targetLetterSpacingSp = targetLetterSpacingSp
    )
}

// =================================================================================================
// SECTION 5: LIVE AUDIO TELEMETRY & ORGANIC BREATH PHASE CLOCK
// =================================================================================================

@Immutable
internal data class KineticAudioBreathState(
    val breathPhaseRad: Float,
    val vocalEnergy: Float,
    val bassEnergy: Float,
    val beatPulse: Float,
    val trebleShimmer: Float,
    val spectralBars: List<Float>
)

/**
 * Collects live [AudioAnalysisBus.telemetry] ONLY when the lyric line is active so off-focus
 * lines incur zero extra recompositions during 60–120fps scrolling.
 */
@Composable
internal fun rememberActiveKineticAudioBreath(
    isActive: Boolean,
    isPlaying: Boolean,
    vocalSnap: LiveVocalSyncSnapshot,
    reactivity: Float
): KineticAudioBreathState {
    if (!isActive) {
        return remember {
            KineticAudioBreathState(
                breathPhaseRad = 0f,
                vocalEnergy = 0f,
                bassEnergy = 0f,
                beatPulse = 0f,
                trebleShimmer = 0f,
                spectralBars = emptyList()
            )
        }
    }

    val telemetry by AudioAnalysisBus.telemetry.collectAsState()
    var phaseRad by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dtSec = ((frameNanos - lastNanos) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.05f)
                    phaseRad = (phaseRad + dtSec * 2.55f) % (2f * PI.toFloat())
                }
                lastNanos = frameNanos
            }
        }
    }

    val rawVocal = remember(telemetry, vocalSnap) {
        val busVocal = if (telemetry.centerVocalEnergy >= 0f) {
            telemetry.centerVocalEnergy
        } else {
            telemetry.midEnergy * 0.72f + telemetry.rmsLevel * 0.28f
        }
        max(vocalSnap.vocalEnergy, busVocal).coerceIn(0f, 1f)
    }

    val smoothVocal by animateFloatAsState(
        targetValue = (rawVocal * reactivity).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
        label = "kinetic_vocal_energy"
    )
    val smoothBeat by animateFloatAsState(
        targetValue = (telemetry.beatPulse * reactivity).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
        label = "kinetic_beat_pulse"
    )
    val smoothBass by animateFloatAsState(
        targetValue = (telemetry.bassEnergy * reactivity).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "kinetic_bass_energy"
    )

    val compactBars = remember(telemetry.fftBins, smoothVocal, phaseRad) {
        val bins = telemetry.fftBins
        List(12) { idx ->
            val binVal = if (bins.isNotEmpty()) {
                val mapped = ((idx * bins.size) / 12).coerceIn(0, bins.lastIndex)
                bins[mapped].coerceIn(0f, 1f)
            } else 0f
            val syntheticWave = (0.14f + 0.16f * sin(phaseRad * 1.4f + idx * 0.65f)) *
                (0.35f + smoothVocal * 0.65f)
            max(binVal * 0.85f, syntheticWave).coerceIn(0.06f, 1f)
        }
    }

    return KineticAudioBreathState(
        breathPhaseRad = phaseRad,
        vocalEnergy = smoothVocal,
        bassEnergy = smoothBass,
        beatPulse = smoothBeat,
        trebleShimmer = (telemetry.trebleEnergy * reactivity).coerceIn(0f, 1f),
        spectralBars = compactBars
    )
}

// =================================================================================================
// SECTION 6: MAIN PUBLIC COMPOSABLE — BounzeKineticLyricLineCard
// =================================================================================================

/**
 * Flagship kinetic lyric line renderer supporting 5 distinct motion physics presets, true
 * word-by-word & syllable-level progressive glow sweep, tri-line typography (Original +
 * Romanization/Baybayin + Translation), tap-to-seek haptic ripple, and guaranteed high-contrast
 * legibility across every light & dark BOUNZE! theme.
 */
@Composable
fun BounzeKineticLyricLineCard(
    lineIndex: Int,
    activeIndex: Int,
    originalText: String,
    pronunciationText: String,
    translationText: String,
    showPronunciation: Boolean,
    showTranslation: Boolean,
    baseFontSizeSp: Float,
    motionPreset: BounzeLyricMotionPreset,
    activeLinePlan: TimedLyricLinePlan?,
    vocalSnap: LiveVocalSyncSnapshot,
    positionMs: Long,
    isPlaying: Boolean,
    primaryInk: Color,
    mutedInk: Color,
    accentColor: Color,
    isDarkBackdrop: Boolean,
    onClickSeek: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val profile = remember(motionPreset) { motionPreset.physicsProfile() }
    val spatial = remember(lineIndex, activeIndex, profile) {
        computeSpatialTargets(lineIndex, activeIndex, profile)
    }
    val colors = remember(primaryInk, mutedInk, accentColor, isDarkBackdrop, motionPreset) {
        resolveKineticColorScheme(
            primaryInk = primaryInk,
            mutedInk = mutedInk,
            accentColor = accentColor,
            isDarkBackdrop = isDarkBackdrop,
            preset = motionPreset
        )
    }

    val wordTokens = remember(originalText, activeLinePlan) {
        resolveKineticWordTokens(originalText, activeLinePlan)
    }

    val timing = remember(
        spatial.isActive,
        spatial.isPast,
        wordTokens,
        activeLinePlan,
        vocalSnap,
        positionMs
    ) {
        solveKineticLineTiming(
            isActive = spatial.isActive,
            isPast = spatial.isPast,
            tokens = wordTokens,
            activeLinePlan = activeLinePlan,
            vocalSnap = vocalSnap,
            positionMs = positionMs
        )
    }

    val audioBreath = rememberActiveKineticAudioBreath(
        isActive = spatial.isActive,
        isPlaying = isPlaying,
        vocalSnap = vocalSnap,
        reactivity = profile.audioReactivity
    )

    // Smooth animated line progress for ultra-fluid visual sweep even between discrete updates
    val smoothLineProgress by animateFloatAsState(
        targetValue = timing.lineProgress,
        animationSpec = tween(
            durationMillis = if (spatial.isActive) 85 else 180,
            easing = LinearEasing
        ),
        label = "kinetic_line_progress"
    )

    // Tactile press feedback
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.968f else 1.0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessHigh),
        label = "kinetic_press_scale"
    )

    // Preset-tailored spring animations for scale, alpha, translation, and glow
    val animatedScale by animateFloatAsState(
        targetValue = spatial.targetScale,
        animationSpec = spring(
            dampingRatio = profile.scaleDamping,
            stiffness = profile.scaleStiffness
        ),
        label = "kinetic_spatial_scale"
    )

    val animatedAlpha by animateFloatAsState(
        targetValue = spatial.targetAlpha,
        animationSpec = tween(
            durationMillis = if (spatial.isActive) 220 else 320,
            easing = FastOutSlowInEasing
        ),
        label = "kinetic_spatial_alpha"
    )

    val animatedTranslationYDp by animateDpAsState(
        targetValue = spatial.targetTranslationYDp.dp,
        animationSpec = spring(
            dampingRatio = if (motionPreset == BounzeLyricMotionPreset.SPRING_POP) {
                Spring.DampingRatioMediumBouncy
            } else {
                0.80f
            },
            stiffness = profile.scaleStiffness
        ),
        label = "kinetic_spatial_ty"
    )

    val animatedTranslationXDp by animateDpAsState(
        targetValue = spatial.targetTranslationXDp.dp,
        animationSpec = spring(
            dampingRatio = 0.84f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "kinetic_spatial_tx"
    )

    val animatedGlowAlpha by animateFloatAsState(
        targetValue = spatial.targetGlowAlpha,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "kinetic_glow_alpha"
    )

    val animatedCardSurfaceAlpha by animateFloatAsState(
        targetValue = spatial.targetCardSurfaceAlpha,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "kinetic_card_surface_alpha"
    )

    // Gentle organic floating & vocal breath micro-motion on active lines
    val organicFloatPx = if (spatial.isActive && isPlaying) {
        val waveAmpDp = when (motionPreset) {
            BounzeLyricMotionPreset.LIQUID_GLOW -> 1.8f + audioBreath.vocalEnergy * 1.4f
            BounzeLyricMotionPreset.SPRING_POP -> audioBreath.beatPulse * 2.2f
            BounzeLyricMotionPreset.EDITORIAL_WAVE -> 0.6f
            BounzeLyricMotionPreset.KARAOKE_SWEEP -> audioBreath.vocalEnergy * 1.1f
            BounzeLyricMotionPreset.FOCUS_DEPTH -> 1.2f + audioBreath.vocalEnergy * 0.9f
        }
        with(density) { (sin(audioBreath.breathPhaseRad) * waveAmpDp).dp.toPx() }
    } else {
        0f
    }

    val vocalScalePulse = if (spatial.isActive) {
        when (motionPreset) {
            BounzeLyricMotionPreset.SPRING_POP -> audioBreath.beatPulse * 0.018f + timing.vocalOnsetFlux * 0.012f
            BounzeLyricMotionPreset.LIQUID_GLOW -> audioBreath.vocalEnergy * 0.014f
            BounzeLyricMotionPreset.KARAOKE_SWEEP -> audioBreath.vocalEnergy * 0.012f
            BounzeLyricMotionPreset.FOCUS_DEPTH -> audioBreath.vocalEnergy * 0.010f
            BounzeLyricMotionPreset.EDITORIAL_WAVE -> audioBreath.vocalEnergy * 0.005f
        }
    } else {
        0f
    }

    val cardShape = remember(motionPreset) {
        when (motionPreset) {
            BounzeLyricMotionPreset.EDITORIAL_WAVE -> RoundedCornerShape(14.dp)
            BounzeLyricMotionPreset.KARAOKE_SWEEP -> RoundedCornerShape(18.dp)
            else -> RoundedCornerShape(16.dp)
        }
    }

    val safeBaseFontSp = baseFontSizeSp.coerceIn(15f, 38f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val finalScale = (animatedScale + vocalScalePulse) * pressScale
                scaleX = finalScale
                scaleY = finalScale
                transformOrigin = TransformOrigin(0.08f, 0.5f)
                alpha = animatedAlpha
                translationY = animatedTranslationYDp.toPx() + organicFloatPx
                translationX = animatedTranslationXDp.toPx()
            }
            .clip(cardShape)
            .drawBehind {
                // 1. Subtle active card wash
                if (animatedCardSurfaceAlpha > 0.01f) {
                    drawRoundRect(
                        color = colors.activeCardSurface.copy(
                            alpha = colors.activeCardSurface.alpha * animatedCardSurfaceAlpha
                        ),
                        cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx())
                    )
                }

                // 2. Preset-specific atmospheric backdrop painting (Liquid Aurora / Focus Aperture)
                if (animatedGlowAlpha > 0.01f) {
                    when {
                        profile.usesLiquidAuroraBackdrop -> {
                            drawLiquidGlowAuroraBackdrop(
                                progress = smoothLineProgress,
                                vocalEnergy = audioBreath.vocalEnergy,
                                beatPulse = audioBreath.beatPulse,
                                phaseRad = audioBreath.breathPhaseRad,
                                glowAlpha = animatedGlowAlpha,
                                primaryHalo = colors.haloPrimaryColor,
                                secondaryHalo = colors.haloSecondaryColor,
                                isDarkBackdrop = isDarkBackdrop
                            )
                        }
                        profile.usesDepthApertureVignette -> {
                            drawFocusDepthApertureBackdrop(
                                progress = smoothLineProgress,
                                vocalEnergy = audioBreath.vocalEnergy,
                                glowAlpha = animatedGlowAlpha,
                                primaryHalo = colors.haloPrimaryColor,
                                borderColor = colors.activeCardBorder,
                                isDarkBackdrop = isDarkBackdrop
                            )
                        }
                        profile.usesKaraokeSweepBar -> {
                            drawKaraokeAmbientWash(
                                progress = smoothLineProgress,
                                vocalEnergy = audioBreath.vocalEnergy,
                                glowAlpha = animatedGlowAlpha,
                                sweepTint = colors.sweepHighlightColor,
                                isDarkBackdrop = isDarkBackdrop
                            )
                        }
                    }
                }
            }
            .then(
                if (spatial.isActive && (motionPreset == BounzeLyricMotionPreset.KARAOKE_SWEEP ||
                        motionPreset == BounzeLyricMotionPreset.FOCUS_DEPTH)
                ) {
                    Modifier.border(
                        width = 1.dp,
                        color = colors.activeCardBorder.copy(alpha = colors.activeCardBorder.alpha * animatedCardSurfaceAlpha),
                        shape = cardShape
                    )
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = colors.rippleTint),
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClickSeek()
                }
            )
            .semantics {
                selected = spatial.isActive
                contentDescription = originalText
            }
            .padding(
                horizontal = if (profile.usesEditorialRail) 12.dp else 14.dp,
                vertical = if (spatial.isActive) 12.dp else 9.dp
            )
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            // Left editorial accent rail for EDITORIAL_WAVE
            if (profile.usesEditorialRail) {
                KineticEditorialAccentRail(
                    isActive = spatial.isActive,
                    isPast = spatial.isPast,
                    progress = smoothLineProgress,
                    vocalEnergy = audioBreath.vocalEnergy,
                    accentColor = colors.accentRailColor,
                    mutedColor = colors.sweepTrackColor,
                    railWidth = profile.accentRailWidthDp.dp,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .height(
                            computeEstimatedEditorialRailHeight(
                                originalText = originalText,
                                showPronunciation = showPronunciation && pronunciationText.isNotBlank(),
                                showTranslation = showTranslation && translationText.isNotBlank(),
                                baseFontSizeSp = safeBaseFontSp
                            )
                        )
                )
            }

            // Main Tri-Line Lyric Content Stack
            Column(
                verticalArrangement = Arrangement.spacedBy(
                    when (motionPreset) {
                        BounzeLyricMotionPreset.EDITORIAL_WAVE -> 6.dp
                        BounzeLyricMotionPreset.KARAOKE_SWEEP -> 7.dp
                        else -> 5.dp
                    }
                ),
                modifier = Modifier.weight(1f)
            ) {
                // Optional tasteful micro-header on active Editorial Wave / Karaoke Sweep
                if (spatial.isActive && motionPreset == BounzeLyricMotionPreset.EDITORIAL_WAVE) {
                    KineticEditorialLineHeader(
                        lineIndex = lineIndex,
                        timing = timing,
                        colors = colors,
                        monoFont = tokens.monoFont
                    )
                }

                // 1. PRIMARY ORIGINAL LYRIC LINE (Preset-Specialized Word/Syllable Renderer)
                when {
                    !spatial.isActive -> {
                        KineticInactiveOriginalLine(
                            originalText = originalText,
                            isPast = spatial.isPast,
                            baseFontSizeSp = safeBaseFontSp,
                            letterSpacingSp = spatial.targetLetterSpacingSp,
                            colors = colors,
                            displayFont = tokens.displayFont,
                            bodyFont = tokens.bodyFont,
                            motionPreset = motionPreset
                        )
                    }

                    profile.usesWordChipSpringPop && wordTokens.isNotEmpty() -> {
                        KineticSpringPopWordFlow(
                            wordTokens = wordTokens,
                            timing = timing,
                            positionMs = positionMs,
                            autoDriftMs = vocalSnap.autoDriftMs,
                            audioBreath = audioBreath,
                            baseFontSizeSp = safeBaseFontSp,
                            colors = colors,
                            displayFont = tokens.displayFont,
                            isDarkBackdrop = isDarkBackdrop
                        )
                    }

                    else -> {
                        KineticProgressiveGlowAnnotatedLine(
                            originalText = originalText,
                            wordTokens = wordTokens,
                            timing = timing,
                            smoothLineProgress = smoothLineProgress,
                            positionMs = positionMs,
                            autoDriftMs = vocalSnap.autoDriftMs,
                            audioBreath = audioBreath,
                            profile = profile,
                            baseFontSizeSp = safeBaseFontSp,
                            colors = colors,
                            displayFont = tokens.displayFont,
                            isDarkBackdrop = isDarkBackdrop
                        )
                    }
                }

                // 2. LIVE KARAOKE SWEEP PROGRESS BAR & VOCAL ENERGY RIBBON
                if (spatial.isActive && profile.usesKaraokeSweepBar) {
                    KineticKaraokeSweepRibbon(
                        progress = smoothLineProgress,
                        audioBreath = audioBreath,
                        isMelismaHolding = timing.isMelismaHolding,
                        isVoiceActive = timing.isVoiceActive,
                        isPlaying = isPlaying,
                        colors = colors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp)
                    )
                }

                // 3. PRONUNCIATION / ROMANIZATION / BAYBAYIN LINE
                if (showPronunciation && pronunciationText.isNotBlank()) {
                    KineticPronunciationLine(
                        pronunciationText = pronunciationText.trim(),
                        isActive = spatial.isActive,
                        progress = smoothLineProgress,
                        baseFontSizeSp = safeBaseFontSp,
                        motionPreset = motionPreset,
                        colors = colors,
                        bodyFont = tokens.bodyFont,
                        monoFont = tokens.monoFont
                    )
                }

                // 4. TRANSLATION LINE
                if (showTranslation && translationText.isNotBlank()) {
                    KineticTranslationLine(
                        translationText = translationText.trim(),
                        isActive = spatial.isActive,
                        baseFontSizeSp = safeBaseFontSp,
                        motionPreset = motionPreset,
                        colors = colors,
                        bodyFont = tokens.bodyFont
                    )
                }
            }
        }
    }
}

// =================================================================================================
// SECTION 7: WORD-BY-WORD & SYLLABLE-LEVEL PROGRESSIVE RENDERERS
// =================================================================================================

/**
 * Renders an inactive (past or upcoming) original lyric line with crisp contrast,
 * refined typographic hierarchy, and zero unnecessary per-word recomposition overhead.
 */
@Composable
private fun KineticInactiveOriginalLine(
    originalText: String,
    isPast: Boolean,
    baseFontSizeSp: Float,
    letterSpacingSp: Float,
    colors: BounzeKineticColorScheme,
    displayFont: FontFamily,
    bodyFont: FontFamily,
    motionPreset: BounzeLyricMotionPreset
) {
    val lineColor by animateColorAsState(
        targetValue = if (isPast) colors.pastLineInk else colors.futureLineInk,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "inactive_line_color"
    )
    val fontFamily = if (motionPreset == BounzeLyricMotionPreset.EDITORIAL_WAVE) {
        bodyFont
    } else {
        displayFont
    }

    Text(
        text = originalText,
        color = lineColor,
        fontSize = (baseFontSizeSp * 0.94f).sp,
        lineHeight = (baseFontSizeSp * 1.28f).sp,
        fontWeight = if (isPast) FontWeight.SemiBold else FontWeight.Bold,
        fontFamily = fontFamily,
        letterSpacing = letterSpacingSp.sp,
        style = TextStyle(
            fontWeight = if (isPast) FontWeight.SemiBold else FontWeight.Bold
        )
    )
}

/**
 * Renders the active lyric line with true word-by-word and syllable-level progressive glow
 * using [AnnotatedString], [SpanStyle], and luminous [Shadow] bloom.
 * Powers LIQUID_GLOW, EDITORIAL_WAVE, KARAOKE_SWEEP, and FOCUS_DEPTH.
 */
@Composable
private fun KineticProgressiveGlowAnnotatedLine(
    originalText: String,
    wordTokens: List<KineticWordToken>,
    timing: KineticLineTimingSnapshot,
    smoothLineProgress: Float,
    positionMs: Long,
    autoDriftMs: Long,
    audioBreath: KineticAudioBreathState,
    profile: BounzePresetPhysicsProfile,
    baseFontSizeSp: Float,
    colors: BounzeKineticColorScheme,
    displayFont: FontFamily,
    isDarkBackdrop: Boolean
) {
    val glowBoost = 1f + audioBreath.vocalEnergy * 0.55f + audioBreath.beatPulse * 0.25f
    val melismaBoost = if (timing.isMelismaHolding) 1.35f else 1f
    val baseBlurRadius = (profile.glowRadiusPx * glowBoost * melismaBoost).coerceIn(4f, 40f)

    val annotatedText: AnnotatedString = remember(
        originalText,
        wordTokens,
        timing.activeWordIndex,
        timing.isMelismaHolding,
        smoothLineProgress,
        positionMs,
        autoDriftMs,
        colors,
        profile,
        baseBlurRadius,
        isDarkBackdrop
    ) {
        if (wordTokens.isEmpty()) {
            buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        color = colors.activeCurrentWordInk,
                        fontWeight = FontWeight.ExtraBold,
                        shadow = Shadow(
                            color = colors.glowColor.copy(alpha = if (isDarkBackdrop) 0.52f else 0.26f),
                            offset = Offset(0f, 1.5f),
                            blurRadius = baseBlurRadius
                        )
                    )
                ) {
                    append(originalText)
                }
            }
        } else {
            buildAnnotatedString {
                wordTokens.forEachIndexed { wIdx, word ->
                    val wordFill = evaluateWordFillProgress(
                        word = word,
                        timing = timing.copy(lineProgress = smoothLineProgress),
                        positionMs = positionMs,
                        autoDriftMs = autoDriftMs
                    )
                    val isWordActive = wIdx == timing.activeWordIndex || (wordFill in 0.04f..0.96f)
                    val isWordSung = wordFill >= 0.96f

                    // Editorial Wave adds subtle staggered wave luminance across neighboring words
                    val editorialWaveBoost = if (profile.preset == BounzeLyricMotionPreset.EDITORIAL_WAVE) {
                        val distFromActive = abs(wIdx - timing.activeWordIndex.coerceAtLeast(0))
                        exp(-distFromActive * 0.55f) * 0.24f
                    } else {
                        0f
                    }

                    if (word.syllables.size > 1) {
                        word.syllables.forEachIndexed { sIdx, syl ->
                            val sylFill = evaluateSyllableFillProgress(
                                syllable = syl,
                                wordFill = wordFill,
                                syllableIndex = sIdx,
                                syllableCount = word.syllables.size,
                                timing = timing,
                                positionMs = positionMs,
                                autoDriftMs = autoDriftMs
                            )
                            appendKineticSpan(
                                text = syl.text,
                                fill = (sylFill + editorialWaveBoost).coerceIn(0f, 1f),
                                isActiveToken = isWordActive && sylFill in 0.05f..0.98f,
                                isSungToken = sylFill >= 0.96f,
                                isSustained = syl.isSustainedTarget && timing.isMelismaHolding,
                                colors = colors,
                                profile = profile,
                                glowBlurPx = baseBlurRadius,
                                isDarkBackdrop = isDarkBackdrop
                            )
                        }
                    } else {
                        // Single-syllable or fallback word: progressive character-level sweep inside the active word!
                        val textLen = word.text.length
                        if (isWordActive && textLen >= 3 &&
                            (profile.preset == BounzeLyricMotionPreset.KARAOKE_SWEEP ||
                                profile.preset == BounzeLyricMotionPreset.LIQUID_GLOW)
                        ) {
                            val pivotFloat = wordFill * textLen.toFloat()
                            val fullChars = pivotFloat.toInt().coerceIn(0, textLen)
                            val edgeFrac = (pivotFloat - fullChars.toFloat()).coerceIn(0f, 1f)

                            if (fullChars > 0) {
                                appendKineticSpan(
                                    text = word.text.substring(0, fullChars),
                                    fill = 1f,
                                    isActiveToken = true,
                                    isSungToken = false,
                                    isSustained = word.isSustainedWord && timing.isMelismaHolding,
                                    colors = colors,
                                    profile = profile,
                                    glowBlurPx = baseBlurRadius,
                                    isDarkBackdrop = isDarkBackdrop
                                )
                            }
                            if (fullChars < textLen) {
                                // Leading glowing transition character
                                appendKineticSpan(
                                    text = word.text.substring(fullChars, fullChars + 1),
                                    fill = (0.30f + edgeFrac * 0.70f).coerceIn(0f, 1f),
                                    isActiveToken = true,
                                    isSungToken = false,
                                    isSustained = false,
                                    colors = colors,
                                    profile = profile,
                                    glowBlurPx = baseBlurRadius * 1.15f,
                                    isDarkBackdrop = isDarkBackdrop
                                )
                            }
                            if (fullChars + 1 < textLen) {
                                appendKineticSpan(
                                    text = word.text.substring(fullChars + 1),
                                    fill = (wordFill * 0.25f + editorialWaveBoost).coerceIn(0f, 0.35f),
                                    isActiveToken = false,
                                    isSungToken = false,
                                    isSustained = false,
                                    colors = colors,
                                    profile = profile,
                                    glowBlurPx = baseBlurRadius * 0.35f,
                                    isDarkBackdrop = isDarkBackdrop
                                )
                            }
                        } else {
                            appendKineticSpan(
                                text = word.text,
                                fill = (wordFill + editorialWaveBoost).coerceIn(0f, 1f),
                                isActiveToken = isWordActive,
                                isSungToken = isWordSung,
                                isSustained = word.isSustainedWord && timing.isMelismaHolding,
                                colors = colors,
                                profile = profile,
                                glowBlurPx = baseBlurRadius,
                                isDarkBackdrop = isDarkBackdrop
                            )
                        }
                    }

                    if (word.trailingSpace.isNotEmpty()) {
                        append(word.trailingSpace)
                    }
                }
            }
        }
    }

    Text(
        text = annotatedText,
        fontSize = (baseFontSizeSp * 1.04f).sp,
        lineHeight = (baseFontSizeSp * 1.34f).sp,
        fontFamily = displayFont,
        letterSpacing = profile.activeLetterSpacingSp.sp
    )
}

/**
 * Helper that appends a styled word/syllable span into an [AnnotatedString.Builder] with
 * smooth color ramp, weight emphasis, melisma tracking bloom, and soft optical shadow halo.
 */
private fun AnnotatedString.Builder.appendKineticSpan(
    text: String,
    fill: Float,
    isActiveToken: Boolean,
    isSungToken: Boolean,
    isSustained: Boolean,
    colors: BounzeKineticColorScheme,
    profile: BounzePresetPhysicsProfile,
    glowBlurPx: Float,
    isDarkBackdrop: Boolean
) {
    val clampedFill = fill.coerceIn(0f, 1f)
    val spanColor = when {
        isActiveToken -> lerp(colors.activeUnsungInk, colors.activeCurrentWordInk, clampedFill.coerceAtLeast(0.28f))
        isSungToken -> colors.activeSungInk
        clampedFill > 0.02f -> lerp(colors.activeUnsungInk, colors.activeSungInk, clampedFill)
        else -> colors.activeUnsungInk
    }

    val weight = when {
        isActiveToken -> FontWeight.Black
        isSungToken -> FontWeight.ExtraBold
        else -> FontWeight.Bold
    }

    val shadowAlpha = when {
        isActiveToken -> if (isDarkBackdrop) {
            (0.42f + clampedFill * 0.42f).coerceIn(0f, 0.88f)
        } else {
            (0.16f + clampedFill * 0.22f).coerceIn(0f, 0.40f)
        }
        isSungToken && profile.preset == BounzeLyricMotionPreset.LIQUID_GLOW -> {
            if (isDarkBackdrop) 0.30f else 0.12f
        }
        isSungToken && profile.preset == BounzeLyricMotionPreset.KARAOKE_SWEEP -> {
            if (isDarkBackdrop) 0.24f else 0.10f
        }
        else -> 0f
    }

    val shadowObj = if (shadowAlpha > 0.02f) {
        Shadow(
            color = colors.glowColor.copy(alpha = shadowAlpha),
            offset = Offset(0f, if (isActiveToken) 0f else 1.5f),
            blurRadius = if (isActiveToken) glowBlurPx else glowBlurPx * 0.55f
        )
    } else {
        null
    }

    val trackingSp = when {
        isSustained -> (profile.activeLetterSpacingSp + 0.45f).sp
        isActiveToken -> (profile.activeLetterSpacingSp + 0.12f).sp
        else -> profile.activeLetterSpacingSp.sp
    }

    withStyle(
        SpanStyle(
            color = spanColor,
            fontWeight = weight,
            letterSpacing = trackingSp,
            shadow = shadowObj
        )
    ) {
        append(text)
    }
}

/**
 * Dedicated expressive per-word spring-physics renderer for [BounzeLyricMotionPreset.SPRING_POP].
 * Every word is an individually animated spring node that bounces vertically upward, pops in
 * scale on onset (extra impulse for plosives & beat hits), paints a glowing pill highlight
 * behind the active word, and sweeps syllable-by-syllable inside the jumping word.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KineticSpringPopWordFlow(
    wordTokens: List<KineticWordToken>,
    timing: KineticLineTimingSnapshot,
    positionMs: Long,
    autoDriftMs: Long,
    audioBreath: KineticAudioBreathState,
    baseFontSizeSp: Float,
    colors: BounzeKineticColorScheme,
    displayFont: FontFamily,
    isDarkBackdrop: Boolean
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        wordTokens.forEachIndexed { idx, word ->
            val wordFill = evaluateWordFillProgress(
                word = word,
                timing = timing,
                positionMs = positionMs,
                autoDriftMs = autoDriftMs
            )
            val isWordCurrent = idx == timing.activeWordIndex || (wordFill in 0.05f..0.95f)
            val isWordSung = wordFill >= 0.95f

            val plosiveBoost = if (word.hasPlosiveOnset && isWordCurrent) 1.35f else 1.0f
            val beatImpulse = if (isWordCurrent) audioBreath.beatPulse * 2.4f else 0f

            val hopYDp by animateDpAsState(
                targetValue = when {
                    isWordCurrent -> (-4.8f * plosiveBoost - beatImpulse).coerceAtLeast(-9.5f).dp
                    isWordSung -> (-0.6f).dp
                    else -> 0.dp
                },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "spring_pop_hop_$idx"
            )

            val popScale by animateFloatAsState(
                targetValue = when {
                    isWordCurrent -> (1.095f + audioBreath.vocalEnergy * 0.045f + (if (word.hasPlosiveOnset) 0.025f else 0f))
                        .coerceAtMost(1.16f)
                    isWordSung -> 1.01f
                    else -> 0.985f
                },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "spring_pop_scale_$idx"
            )

            val pillAlpha by animateFloatAsState(
                targetValue = if (isWordCurrent) 1f else 0f,
                animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                label = "spring_pop_pill_$idx"
            )

            val wordAnnotated = remember(word, wordFill, isWordCurrent, isWordSung, colors, isDarkBackdrop) {
                buildAnnotatedString {
                    if (word.syllables.size > 1) {
                        word.syllables.forEachIndexed { sIdx, syl ->
                            val sFill = evaluateSyllableFillProgress(
                                syllable = syl,
                                wordFill = wordFill,
                                syllableIndex = sIdx,
                                syllableCount = word.syllables.size,
                                timing = timing,
                                positionMs = positionMs,
                                autoDriftMs = autoDriftMs
                            )
                            val sylColor = when {
                                isWordCurrent -> lerp(colors.activeUnsungInk, colors.activeCurrentWordInk, sFill.coerceAtLeast(0.32f))
                                isWordSung -> colors.activeSungInk
                                else -> colors.activeUnsungInk
                            }
                            withStyle(
                                SpanStyle(
                                    color = sylColor,
                                    fontWeight = if (isWordCurrent) FontWeight.Black else if (isWordSung) FontWeight.ExtraBold else FontWeight.Bold,
                                    shadow = if (isWordCurrent && sFill > 0.1f) {
                                        Shadow(
                                            color = colors.glowColor.copy(alpha = if (isDarkBackdrop) 0.65f else 0.28f),
                                            offset = Offset(0f, 1f),
                                            blurRadius = 16f
                                        )
                                    } else null
                                )
                            ) {
                                append(syl.text)
                            }
                        }
                    } else {
                        val color = when {
                            isWordCurrent -> lerp(colors.activeUnsungInk, colors.activeCurrentWordInk, wordFill.coerceAtLeast(0.38f))
                            isWordSung -> colors.activeSungInk
                            else -> colors.activeUnsungInk
                        }
                        withStyle(
                            SpanStyle(
                                color = color,
                                fontWeight = if (isWordCurrent) FontWeight.Black else if (isWordSung) FontWeight.ExtraBold else FontWeight.Bold,
                                shadow = if (isWordCurrent) {
                                    Shadow(
                                        color = colors.glowColor.copy(alpha = if (isDarkBackdrop) 0.62f else 0.26f),
                                        offset = Offset(0f, 1.5f),
                                        blurRadius = 18f
                                    )
                                } else null
                            )
                        ) {
                            append(word.text)
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = popScale
                        scaleY = popScale
                        translationY = hopYDp.toPx()
                    }
                    .drawBehind {
                        if (pillAlpha > 0.02f) {
                            val padX = 5.dp.toPx()
                            val padY = 2.dp.toPx()
                            val corner = 9.dp.toPx()
                            drawRoundRect(
                                color = colors.activeWordPillBg.copy(
                                    alpha = colors.activeWordPillBg.alpha * pillAlpha
                                ),
                                topLeft = Offset(-padX, -padY),
                                size = Size(size.width + padX * 2f, size.height + padY * 2f),
                                cornerRadius = CornerRadius(corner, corner)
                            )
                            drawRoundRect(
                                color = colors.activeWordPillBorder.copy(
                                    alpha = colors.activeWordPillBorder.alpha * pillAlpha
                                ),
                                topLeft = Offset(-padX, -padY),
                                size = Size(size.width + padX * 2f, size.height + padY * 2f),
                                cornerRadius = CornerRadius(corner, corner),
                                style = Stroke(width = 1.dp.toPx())
                            )
                        }
                    }
            ) {
                Text(
                    text = wordAnnotated,
                    fontSize = (baseFontSizeSp * 1.04f).sp,
                    lineHeight = (baseFontSizeSp * 1.32f).sp,
                    fontFamily = displayFont
                )
            }
        }
    }
}

// =================================================================================================
// SECTION 8: PRESET-SPECIALIZED CANVAS DECORATIONS (AURORA, EDITORIAL RAIL, KARAOKE SWEEP)
// =================================================================================================

/**
 * Multi-layer moving radial aurora bloom behind active [BounzeLyricMotionPreset.LIQUID_GLOW] lines.
 * Horizontally tracks the active word sweep and breathes organically with live vocal energy.
 */
private fun DrawScope.drawLiquidGlowAuroraBackdrop(
    progress: Float,
    vocalEnergy: Float,
    beatPulse: Float,
    phaseRad: Float,
    glowAlpha: Float,
    primaryHalo: Color,
    secondaryHalo: Color,
    isDarkBackdrop: Boolean
) {
    val w = size.width.coerceAtLeast(1f)
    val h = size.height.coerceAtLeast(1f)
    val clampedProgress = progress.coerceIn(0f, 1f)

    // Primary bloom follows the active syllable sweep from left to right
    val centerX = w * (0.12f + clampedProgress * 0.76f)
    val centerY = h * (0.44f + 0.08f * sin(phaseRad))
    val radiusMain = max(w * 0.42f, h * 1.45f) * (0.90f + vocalEnergy * 0.30f + beatPulse * 0.14f)

    val mainStrength = (glowAlpha * (0.68f + vocalEnergy * 0.32f)).coerceIn(0f, 1f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                primaryHalo.copy(alpha = primaryHalo.alpha * mainStrength * (if (isDarkBackdrop) 1.25f else 1.0f)),
                secondaryHalo.copy(alpha = secondaryHalo.alpha * mainStrength * 0.65f),
                Color.Transparent
            ),
            center = Offset(centerX, centerY),
            radius = radiusMain
        ),
        radius = radiusMain,
        center = Offset(centerX, centerY)
    )

    // Secondary trailing silk ripple for depth
    val trailX = w * (0.08f + (clampedProgress * 0.55f))
    val trailY = h * (0.58f - 0.07f * cos(phaseRad * 0.85f))
    val trailRadius = max(w * 0.28f, h * 1.1f) * (0.85f + vocalEnergy * 0.22f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                secondaryHalo.copy(alpha = secondaryHalo.alpha * mainStrength * 0.80f),
                Color.Transparent
            ),
            center = Offset(trailX, trailY),
            radius = trailRadius
        ),
        radius = trailRadius,
        center = Offset(trailX, trailY)
    )
}

/**
 * Cinema optical focus vignette behind active [BounzeLyricMotionPreset.FOCUS_DEPTH] lines.
 */
private fun DrawScope.drawFocusDepthApertureBackdrop(
    progress: Float,
    vocalEnergy: Float,
    glowAlpha: Float,
    primaryHalo: Color,
    borderColor: Color,
    isDarkBackdrop: Boolean
) {
    val w = size.width.coerceAtLeast(1f)
    val h = size.height.coerceAtLeast(1f)
    val focalX = w * (0.20f + progress.coerceIn(0f, 1f) * 0.60f)
    val focalRadius = max(w * 0.52f, h * 1.35f) * (0.92f + vocalEnergy * 0.18f)

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                primaryHalo.copy(alpha = primaryHalo.alpha * glowAlpha * (if (isDarkBackdrop) 0.95f else 0.72f)),
                Color.Transparent
            ),
            center = Offset(focalX, h * 0.50f),
            radius = focalRadius
        ),
        radius = focalRadius,
        center = Offset(focalX, h * 0.50f)
    )

    // Crisp subtle top/bottom lens hairline highlight
    val edgeAlpha = (glowAlpha * (if (isDarkBackdrop) 0.38f else 0.28f)).coerceIn(0f, 1f)
    drawLine(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                borderColor.copy(alpha = edgeAlpha),
                Color.Transparent
            )
        ),
        start = Offset(w * 0.08f, 1.dp.toPx()),
        end = Offset(w * 0.92f, 1.dp.toPx()),
        strokeWidth = 1.dp.toPx()
    )
}

/**
 * Subtle directional ambient light behind active [BounzeLyricMotionPreset.KARAOKE_SWEEP] lines.
 */
private fun DrawScope.drawKaraokeAmbientWash(
    progress: Float,
    vocalEnergy: Float,
    glowAlpha: Float,
    sweepTint: Color,
    isDarkBackdrop: Boolean
) {
    val w = size.width.coerceAtLeast(1f)
    val h = size.height.coerceAtLeast(1f)
    val sweepX = (w * progress.coerceIn(0.02f, 1f)).coerceAtLeast(8f)
    val maxAlpha = if (isDarkBackdrop) 0.16f else 0.11f

    clipRect(left = 0f, top = 0f, right = sweepX, bottom = h) {
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    sweepTint.copy(alpha = maxAlpha * 0.35f * glowAlpha),
                    sweepTint.copy(alpha = maxAlpha * (0.75f + vocalEnergy * 0.45f) * glowAlpha)
                ),
                startX = 0f,
                endX = sweepX
            )
        )
    }
}

/**
 * Vertical animated left accent bar for [BounzeLyricMotionPreset.EDITORIAL_WAVE].
 * Smoothly fills from top to bottom as the line progresses, with a bright luminous lead bead.
 */
@Composable
private fun KineticEditorialAccentRail(
    isActive: Boolean,
    isPast: Boolean,
    progress: Float,
    vocalEnergy: Float,
    accentColor: Color,
    mutedColor: Color,
    railWidth: Dp,
    modifier: Modifier = Modifier
) {
    val animatedFill by animateFloatAsState(
        targetValue = when {
            isActive -> progress.coerceIn(0.08f, 1f)
            isPast -> 1f
            else -> 0.18f
        },
        animationSpec = tween(durationMillis = 120, easing = LinearEasing),
        label = "editorial_rail_fill"
    )
    val activeAlpha by animateFloatAsState(
        targetValue = if (isActive) 1f else if (isPast) 0.45f else 0.25f,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "editorial_rail_alpha"
    )

    Canvas(
        modifier = modifier.width(railWidth + 4.dp)
    ) {
        val barW = railWidth.toPx()
        val barX = (size.width - barW) * 0.5f
        val barH = size.height.coerceAtLeast(14.dp.toPx())
        val corner = CornerRadius(barW * 0.5f, barW * 0.5f)

        // Track background
        drawRoundRect(
            color = mutedColor.copy(alpha = mutedColor.alpha * (if (isActive) 1f else 0.65f)),
            topLeft = Offset(barX, 0f),
            size = Size(barW, barH),
            cornerRadius = corner
        )

        // Dynamic progress fill
        val fillH = (barH * animatedFill).coerceIn(barW, barH)
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.72f * activeAlpha),
                    accentColor.copy(alpha = activeAlpha)
                ),
                startY = 0f,
                endY = fillH
            ),
            topLeft = Offset(barX, 0f),
            size = Size(barW, fillH),
            cornerRadius = corner
        )

        // Luminous active lead bead
        if (isActive) {
            val beadRadius = barW * (0.95f + vocalEnergy * 0.45f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.55f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, fillH),
                    radius = beadRadius * 2.2f
                ),
                radius = beadRadius * 2.2f,
                center = Offset(size.width * 0.5f, fillH)
            )
            drawCircle(
                color = accentColor,
                radius = barW * 0.62f,
                center = Offset(size.width * 0.5f, fillH)
            )
        }
    }
}

private fun computeEstimatedEditorialRailHeight(
    originalText: String,
    showPronunciation: Boolean,
    showTranslation: Boolean,
    baseFontSizeSp: Float
): Dp {
    val estimatedLines = ((originalText.length / 24) + 1).coerceIn(1, 3)
    var h = estimatedLines * (baseFontSizeSp * 1.15f)
    if (showPronunciation) h += baseFontSizeSp * 0.85f
    if (showTranslation) h += baseFontSizeSp * 0.85f
    return h.coerceIn(28f, 118f).dp
}

/**
 * Magazine-grade editorial micro-caption above the active line in [BounzeLyricMotionPreset.EDITORIAL_WAVE].
 */
@Composable
private fun KineticEditorialLineHeader(
    lineIndex: Int,
    timing: KineticLineTimingSnapshot,
    colors: BounzeKineticColorScheme,
    monoFont: FontFamily
) {
    val lineTag = remember(lineIndex) {
        String.format(Locale.US, "%02d", (lineIndex + 1).coerceAtLeast(1))
    }
    val statusCaption = when {
        timing.isMelismaHolding -> "SUSTAIN"
        timing.usesEnhancedTimestamps -> "SYLLABLE LOCK"
        timing.isVoiceActive -> "LIVE VOCAL"
        else -> "NOW SINGING"
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = lineTag,
            color = colors.microBadgeInk,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            fontFamily = monoFont,
            letterSpacing = 1.2.sp
        )
        Box(
            modifier = Modifier
                .width(14.dp)
                .height(1.2.dp)
                .background(colors.accentRailColor.copy(alpha = 0.65f))
        )
        Text(
            text = statusCaption,
            color = colors.microBadgeInk.copy(alpha = 0.88f),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = monoFont,
            letterSpacing = 1.4.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
        )
        if (timing.matchedPhonemeTag.isNotBlank() && timing.syncConfidence >= 0.45f) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(colors.microBadgeBg)
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(
                    text = timing.matchedPhonemeTag,
                    color = colors.microBadgeInk,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = monoFont
                )
            }
        }
    }
}

/**
 * High-contrast left-to-right vocal sweep fill bar + live 12-bar miniature vocal energy pulse
 * synced to [AudioAnalysisBus.telemetry] for [BounzeLyricMotionPreset.KARAOKE_SWEEP].
 */
@Composable
private fun KineticKaraokeSweepRibbon(
    progress: Float,
    audioBreath: KineticAudioBreathState,
    isMelismaHolding: Boolean,
    isVoiceActive: Boolean,
    isPlaying: Boolean,
    colors: BounzeKineticColorScheme,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.height(14.dp)
    ) {
        // Left-to-right high-contrast vocal sweep track + luminous moving cursor
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
        ) {
            val w = size.width.coerceAtLeast(1f)
            val h = size.height
            val trackH = 4.dp.toPx()
            val trackTop = (h - trackH) * 0.5f
            val radius = CornerRadius(trackH * 0.5f, trackH * 0.5f)
            val clamped = progress.coerceIn(0f, 1f)
            val fillW = (w * clamped).coerceIn(trackH, w)

            // Base track
            drawRoundRect(
                color = colors.sweepTrackColor,
                topLeft = Offset(0f, trackTop),
                size = Size(w, trackH),
                cornerRadius = radius
            )

            // Vocal sweep fill gradient
            val pulseBoost = if (isMelismaHolding) 1f else (0.78f + audioBreath.vocalEnergy * 0.22f)
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        colors.sweepHighlightColor.copy(alpha = 0.65f),
                        colors.sweepHighlightColor.copy(alpha = pulseBoost.coerceIn(0f, 1f)),
                        lerp(colors.sweepHighlightColor, Color.White, 0.35f)
                    ),
                    startX = 0f,
                    endX = fillW
                ),
                topLeft = Offset(0f, trackTop),
                size = Size(fillW, trackH),
                cornerRadius = radius
            )

            // Luminous spark head at the exact vocal cursor
            val headCenter = Offset(fillW, h * 0.5f)
            val haloR = (5.5f + audioBreath.vocalEnergy * 4.5f + audioBreath.beatPulse * 2.5f).dp.toPx()
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.sweepHighlightColor.copy(alpha = if (isVoiceActive || isPlaying) 0.58f else 0.28f),
                        Color.Transparent
                    ),
                    center = headCenter,
                    radius = haloR
                ),
                radius = haloR,
                center = headCenter
            )
            drawCircle(
                color = lerp(colors.sweepHighlightColor, Color.White, 0.45f),
                radius = (2.4f + audioBreath.vocalEnergy * 0.9f).dp.toPx(),
                center = headCenter
            )
        }

        // Miniature live vocal formant energy pulse strip (10 symmetric micro-bars)
        Canvas(
            modifier = Modifier
                .width(46.dp)
                .height(12.dp)
        ) {
            val barCount = 10
            val gap = 2.dp.toPx()
            val barW = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(1.5f)
            val bars = audioBreath.spectralBars
            val centerY = size.height * 0.5f

            for (i in 0 until barCount) {
                val rawEnergy = if (bars.isNotEmpty()) {
                    bars[i % bars.size]
                } else {
                    0.18f
                }
                val boosted = (rawEnergy * (0.45f + audioBreath.vocalEnergy * 0.85f) +
                    audioBreath.beatPulse * 0.18f).coerceIn(0.14f, 1f)
                val barH = (size.height * boosted).coerceAtLeast(2.dp.toPx())
                val x = i * (barW + gap)
                val barAlpha = if (isPlaying) (0.45f + boosted * 0.55f) else 0.35f

                drawRoundRect(
                    color = colors.sweepHighlightColor.copy(alpha = barAlpha),
                    topLeft = Offset(x, centerY - barH * 0.5f),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f)
                )
            }
        }
    }
}

// =================================================================================================
// SECTION 9: CRISP TRI-LINE PRONUNCIATION (ROMANIZATION / BAYBAYIN) & TRANSLATION RENDERERS
// =================================================================================================

/**
 * Renders the pronunciation / Romanization / Baybayin sub-line with subtle progressive sweep
 * synced to the active line progress and crisp visual separation from both Original & Translation.
 */
@Composable
private fun KineticPronunciationLine(
    pronunciationText: String,
    isActive: Boolean,
    progress: Float,
    baseFontSizeSp: Float,
    motionPreset: BounzeLyricMotionPreset,
    colors: BounzeKineticColorScheme,
    bodyFont: FontFamily,
    monoFont: FontFamily
) {
    val pronSizeSp = (baseFontSizeSp * 0.62f).coerceIn(11.5f, 20f)
    val pronFont = if (motionPreset == BounzeLyricMotionPreset.EDITORIAL_WAVE) monoFont else bodyFont

    if (!isActive) {
        Text(
            text = pronunciationText,
            color = colors.pronunciationInactiveInk,
            fontSize = pronSizeSp.sp,
            lineHeight = (pronSizeSp * 1.32f).sp,
            fontWeight = FontWeight.Medium,
            fontFamily = pronFont,
            letterSpacing = 0.25.sp
        )
        return
    }

    // Active line: progressive soft highlight sweep across pronunciation words
    val words = remember(pronunciationText) { pronunciationText.split(Regex("\\s+")).filter { it.isNotEmpty() } }
    val annotatedPron = remember(words, progress, colors) {
        if (words.isEmpty()) {
            AnnotatedString(pronunciationText)
        } else {
            buildAnnotatedString {
                val total = words.size.toFloat()
                words.forEachIndexed { idx, token ->
                    val start = idx / total
                    val end = (idx + 1) / total
                    val fill = ((progress - start) / (end - start).coerceAtLeast(0.05f)).coerceIn(0f, 1f)
                    val color = lerp(
                        colors.pronunciationActiveInk.copy(alpha = 0.54f),
                        colors.pronunciationActiveInk,
                        smoothStep01(fill)
                    )
                    withStyle(
                        SpanStyle(
                            color = color,
                            fontWeight = if (fill in 0.1f..0.95f) FontWeight.Bold else FontWeight.SemiBold
                        )
                    ) {
                        append(token)
                    }
                    if (idx < words.lastIndex) append(" ")
                }
            }
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (motionPreset == BounzeLyricMotionPreset.EDITORIAL_WAVE) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(colors.accentRailColor.copy(alpha = 0.85f))
            )
        }
        Text(
            text = annotatedPron,
            fontSize = (pronSizeSp * 1.04f).sp,
            lineHeight = (pronSizeSp * 1.36f).sp,
            fontFamily = pronFont,
            letterSpacing = if (motionPreset == BounzeLyricMotionPreset.EDITORIAL_WAVE) 0.45.sp else 0.25.sp
        )
    }
}

/**
 * Renders the translation sub-line with refined editorial hierarchy and guaranteed contrast.
 */
@Composable
private fun KineticTranslationLine(
    translationText: String,
    isActive: Boolean,
    baseFontSizeSp: Float,
    motionPreset: BounzeLyricMotionPreset,
    colors: BounzeKineticColorScheme,
    bodyFont: FontFamily
) {
    val transSizeSp = (baseFontSizeSp * 0.64f).coerceIn(12f, 21f)
    val inkColor by animateColorAsState(
        targetValue = if (isActive) colors.translationActiveInk else colors.translationInactiveInk,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "translation_ink"
    )

    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = if (motionPreset == BounzeLyricMotionPreset.EDITORIAL_WAVE) 2.dp else 0.dp)
    ) {
        if (isActive && motionPreset == BounzeLyricMotionPreset.EDITORIAL_WAVE) {
            Text(
                text = "—",
                color = colors.accentRailColor.copy(alpha = 0.78f),
                fontSize = transSizeSp.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = bodyFont
            )
        }
        Text(
            text = translationText,
            color = inkColor,
            fontSize = transSizeSp.sp,
            lineHeight = (transSizeSp * 1.36f).sp,
            fontWeight = if (isActive) FontWeight.Medium else FontWeight.Normal,
            fontStyle = if (motionPreset == BounzeLyricMotionPreset.EDITORIAL_WAVE) {
                FontStyle.Italic
            } else {
                FontStyle.Normal
            },
            fontFamily = bodyFont,
            letterSpacing = 0.1.sp
        )
    }
}

// =================================================================================================
// SECTION 10: PUBLIC COMPOSABLE — BounzeInstrumentalInterludeDots
// =================================================================================================

/**
 * Animated instrumental interlude breathing dots (`● ● ●`) with staggered organic wave phase,
 * progressive 3-dot countdown fill showing when the next vocal line enters, soft radial halo,
 * subtle horizontal energy bridge filament, and live music-reactive pulse.
 */
@Composable
fun BounzeInstrumentalInterludeDots(
    progressFraction: Float,
    isPlaying: Boolean,
    accentColor: Color,
    mutedColor: Color,
    modifier: Modifier = Modifier
) {
    val clampedProgress = progressFraction.coerceIn(0f, 1f)
    val smoothProgress by animateFloatAsState(
        targetValue = clampedProgress,
        animationSpec = tween(durationMillis = 140, easing = LinearEasing),
        label = "interlude_progress"
    )

    val telemetry by AudioAnalysisBus.telemetry.collectAsState()
    val smoothBeat by animateFloatAsState(
        targetValue = telemetry.beatPulse.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "interlude_beat"
    )
    val smoothBass by animateFloatAsState(
        targetValue = telemetry.bassEnergy.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "interlude_bass"
    )

    var wavePhaseRad by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nowNanos ->
                if (lastNanos != 0L) {
                    val dt = ((nowNanos - lastNanos) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.05f)
                    wavePhaseRad = (wavePhaseRad + dt * 3.25f) % (2f * PI.toFloat())
                }
                lastNanos = nowNanos
            }
        }
    }

    // Subtle anticipation lift in the final 16% before the next lyric line starts
    val anticipationPulse = if (smoothProgress > 0.84f) {
        val local = ((smoothProgress - 0.84f) / 0.16f).coerceIn(0f, 1f)
        sin(local * PI.toFloat()) * 0.24f
    } else {
        0f
    }

    val safeAccent = accentColor.copy(alpha = 1f)
    val safeMuted = mutedColor.copy(alpha = mutedColor.alpha.coerceIn(0.28f, 0.65f))

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .height(34.dp)
            .width(96.dp)
            .semantics {
                contentDescription = "Instrumental interlude ${(clampedProgress * 100f).roundToInt()} percent"
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val h = size.height
            val centerY = h * 0.52f
            val startX = 18.dp.toPx()
            val spacing = 26.dp.toPx()
            val baseDotRadius = 4.8.dp.toPx()

            val dotCenters = Array(3) { i ->
                val phaseOffset = i * 0.92f
                val breathSin = if (isPlaying) sin(wavePhaseRad - phaseOffset) else 0f
                val dotStart = i / 3f
                val dotEnd = (i + 1) / 3f
                val dotFill = smoothStep01((smoothProgress - dotStart) / (dotEnd - dotStart))
                val liftPx = (-breathSin * (2.6.dp.toPx() + smoothBass * 1.6.dp.toPx())) *
                    (0.45f + dotFill * 0.55f)
                Offset(startX + i * spacing, centerY + liftPx)
            }

            // Subtle energy bridge filament linking active dots
            for (i in 0 until 2) {
                val bridgeProgress = smoothStep01((smoothProgress - (i + 0.35f) / 3f) / 0.30f)
                val p0 = dotCenters[i]
                val p1 = dotCenters[i + 1]
                drawLine(
                    color = safeMuted.copy(alpha = safeMuted.alpha * 0.42f),
                    start = p0,
                    end = p1,
                    strokeWidth = 1.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
                if (bridgeProgress > 0.02f) {
                    val endPt = Offset(
                        x = lerpFloat(p0.x, p1.x, bridgeProgress),
                        y = lerpFloat(p0.y, p1.y, bridgeProgress)
                    )
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                safeAccent.copy(alpha = 0.55f),
                                safeAccent.copy(alpha = 0.85f)
                            ),
                            start = p0,
                            end = endPt
                        ),
                        start = p0,
                        end = endPt,
                        strokeWidth = 2.0.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            // Draw the 3 organic breathing dots with radial countdown halos
            for (i in 0 until 3) {
                val center = dotCenters[i]
                val phaseOffset = i * 0.92f
                val breathNorm = if (isPlaying) (0.5f + 0.5f * sin(wavePhaseRad - phaseOffset)) else 0.5f

                val dotStart = i / 3f
                val dotEnd = (i + 1) / 3f
                val dotFill = smoothStep01((smoothProgress - dotStart) / (dotEnd - dotStart))
                val isCurrentlyFilling = dotFill in 0.03f..0.97f

                val radiusScale = 0.78f +
                    dotFill * 0.30f +
                    breathNorm * (0.14f + smoothBeat * 0.14f) +
                    anticipationPulse
                val dotRadius = baseDotRadius * radiusScale

                // Soft multi-layer radial halo behind filled & active dots
                val haloAlpha = (dotFill * 0.42f + (if (isCurrentlyFilling) 0.22f else 0f) +
                    anticipationPulse * 0.5f).coerceIn(0f, 0.72f)
                if (haloAlpha > 0.02f) {
                    val haloRadius = dotRadius * (2.55f + breathNorm * 0.55f + smoothBeat * 0.45f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                safeAccent.copy(alpha = haloAlpha),
                                safeAccent.copy(alpha = haloAlpha * 0.32f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = haloRadius
                        ),
                        radius = haloRadius,
                        center = center
                    )
                }

                // Base dot ring (unfilled muted core)
                val blendedDotColor = lerp(safeMuted, safeAccent, dotFill)
                drawCircle(
                    color = blendedDotColor,
                    radius = dotRadius,
                    center = center
                )

                // Specular inner sheen on lit dots
                if (dotFill > 0.25f) {
                    drawCircle(
                        color = Color.White.copy(alpha = (0.35f * dotFill).coerceIn(0f, 0.45f)),
                        radius = dotRadius * 0.42f,
                        center = Offset(center.x - dotRadius * 0.22f, center.y - dotRadius * 0.24f)
                    )
                }

                // Crisp progress ring around the currently filling dot
                if (isCurrentlyFilling) {
                    val ringRadius = dotRadius + 2.6.dp.toPx()
                    drawArc(
                        color = safeAccent.copy(alpha = 0.85f),
                        startAngle = -90f,
                        sweepAngle = 360f * dotFill,
                        useCenter = false,
                        topLeft = Offset(center.x - ringRadius, center.y - ringRadius),
                        size = Size(ringRadius * 2f, ringRadius * 2f),
                        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
        }
    }
}

// =================================================================================================
// SECTION 11: PUBLIC COMPOSABLE — BounzeLyricMotionPresetBar
// =================================================================================================

/**
 * Tactile horizontal preset selector bar for switching between all 5 [BounzeLyricMotionPreset]
 * engines. Each chip renders a custom animated mini-Canvas icon previewing its signature physics
 * (Liquid Glow orb, Spring Pop hop, Editorial Wave rail, Karaoke Sweep bar, Focus Depth rings)
 * with guaranteed high-contrast legibility on both light and dark backdrops.
 */
@Composable
fun BounzeLyricMotionPresetBar(
    selected: BounzeLyricMotionPreset,
    isDarkBackdrop: Boolean,
    accentColor: Color,
    inkColor: Color,
    onSelect: (BounzeLyricMotionPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    val scrollState = rememberScrollState()

    val safeAccent = remember(accentColor, isDarkBackdrop) {
        adaptAccentForBackdrop(accentColor, isDarkBackdrop)
    }
    val safeInk = remember(inkColor, isDarkBackdrop) {
        ensureLegibleInk(inkColor, isDarkBackdrop, minContrast = 6.0f)
    }
    val onSelectedPillInk = remember(safeAccent) {
        if (safeAccent.luminance() > 0.46f) Color(0xFF0E1118) else Color(0xFFF9FBFF)
    }

    // Gentle shared phase clock for the active preset's miniature kinetic glyph
    var iconPhaseRad by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = ((now - lastNanos) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.05f)
                    iconPhaseRad = (iconPhaseRad + dt * 2.8f) % (2f * PI.toFloat())
                }
                lastNanos = now
            }
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        BounzeLyricMotionPreset.entries.forEach { preset ->
            val isSelected = preset == selected
            val chipInteraction = remember(preset) { MutableInteractionSource() }
            val isPressed by chipInteraction.collectIsPressedAsState()

            val chipScale by animateFloatAsState(
                targetValue = when {
                    isPressed -> 0.94f
                    isSelected -> 1.03f
                    else -> 1.0f
                },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "preset_chip_scale_${preset.id}"
            )

            val containerColor by animateColorAsState(
                targetValue = when {
                    isSelected -> safeAccent
                    isDarkBackdrop -> Color.White.copy(alpha = 0.09f)
                    else -> Color.Black.copy(alpha = 0.065f)
                },
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                label = "preset_chip_bg_${preset.id}"
            )

            val borderColor by animateColorAsState(
                targetValue = when {
                    isSelected -> lerp(safeAccent, Color.White, if (isDarkBackdrop) 0.25f else 0.0f)
                    isDarkBackdrop -> Color.White.copy(alpha = 0.18f)
                    else -> Color.Black.copy(alpha = 0.14f)
                },
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                label = "preset_chip_border_${preset.id}"
            )

            val labelColor by animateColorAsState(
                targetValue = if (isSelected) onSelectedPillInk else safeInk.copy(alpha = 0.88f),
                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                label = "preset_chip_ink_${preset.id}"
            )

            val pillShape = RoundedCornerShape(999.dp)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = chipScale
                        scaleY = chipScale
                    }
                    .clip(pillShape)
                    .background(containerColor)
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = borderColor,
                        shape = pillShape
                    )
                    .clickable(
                        interactionSource = chipInteraction,
                        indication = ripple(bounded = true, color = if (isSelected) onSelectedPillInk else safeAccent),
                        role = Role.Tab,
                        onClick = {
                            if (!isSelected) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(preset)
                            }
                        }
                    )
                    .semantics {
                        this.selected = isSelected
                        contentDescription = "Lyrics motion preset ${preset.label}"
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                BounzePresetMiniGlyph(
                    preset = preset,
                    isSelected = isSelected,
                    phaseRad = iconPhaseRad,
                    tint = labelColor,
                    accent = if (isSelected) onSelectedPillInk else safeAccent,
                    modifier = Modifier.size(16.dp)
                )

                Text(
                    text = preset.label,
                    color = labelColor,
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    fontFamily = tokens.bodyFont,
                    letterSpacing = 0.15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )

                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = labelColor,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

/**
 * Custom live-animated miniature Canvas glyph representing each [BounzeLyricMotionPreset]
 * inside [BounzeLyricMotionPresetBar].
 */
@Composable
private fun BounzePresetMiniGlyph(
    preset: BounzeLyricMotionPreset,
    isSelected: Boolean,
    phaseRad: Float,
    tint: Color,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val anim = if (isSelected) phaseRad else 0.7f

        when (preset) {
            BounzeLyricMotionPreset.LIQUID_GLOW -> {
                val pulse = 0.85f + 0.20f * sin(anim)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.55f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = w * 0.55f * pulse
                    ),
                    radius = w * 0.55f * pulse,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = tint,
                    radius = w * 0.24f * pulse,
                    center = Offset(cx, cy)
                )
            }

            BounzeLyricMotionPreset.SPRING_POP -> {
                val spacing = w * 0.28f
                for (i in -1..1) {
                    val hop = abs(sin(anim * 1.2f + i * 0.85f)) * h * 0.24f
                    drawCircle(
                        color = if (i == 0) accent else tint.copy(alpha = 0.85f),
                        radius = w * 0.11f,
                        center = Offset(cx + i * spacing, cy + h * 0.10f - hop)
                    )
                }
            }

            BounzeLyricMotionPreset.EDITORIAL_WAVE -> {
                val railX = w * 0.18f
                drawLine(
                    color = accent,
                    start = Offset(railX, h * 0.16f),
                    end = Offset(railX, h * 0.84f),
                    strokeWidth = 2.0.dp.toPx(),
                    cap = StrokeCap.Round
                )
                val lineYs = floatArrayOf(0.28f, 0.52f, 0.74f)
                val lineLens = floatArrayOf(0.56f, 0.44f, 0.34f)
                for (i in 0..2) {
                    val shift = if (isSelected) sin(anim + i * 0.7f) * w * 0.05f else 0f
                    drawLine(
                        color = tint.copy(alpha = 1f - i * 0.22f),
                        start = Offset(w * 0.34f + shift, h * lineYs[i]),
                        end = Offset(w * (0.34f + lineLens[i]) + shift, h * lineYs[i]),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            BounzeLyricMotionPreset.KARAOKE_SWEEP -> {
                val sweep = 0.25f + 0.65f * (0.5f + 0.5f * sin(anim))
                drawLine(
                    color = tint.copy(alpha = 0.32f),
                    start = Offset(w * 0.10f, cy),
                    end = Offset(w * 0.90f, cy),
                    strokeWidth = 2.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
                val headX = w * (0.10f + 0.80f * sweep)
                drawLine(
                    color = accent,
                    start = Offset(w * 0.10f, cy),
                    end = Offset(headX, cy),
                    strokeWidth = 2.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = tint,
                    radius = 2.4.dp.toPx(),
                    center = Offset(headX, cy)
                )
            }

            BounzeLyricMotionPreset.FOCUS_DEPTH -> {
                val breathe = 0.92f + 0.10f * sin(anim)
                drawCircle(
                    color = tint.copy(alpha = 0.32f),
                    radius = w * 0.44f * breathe,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.2.dp.toPx())
                )
                drawCircle(
                    color = tint.copy(alpha = 0.62f),
                    radius = w * 0.28f * breathe,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.4.dp.toPx())
                )
                drawCircle(
                    color = accent,
                    radius = w * 0.13f,
                    center = Offset(cx, cy)
                )
            }
        }
    }
}

// =================================================================================================
// SECTION 12: STUDIO VOCAL-SYNC TELEMETRY RIBBON & INTERACTIVE STAGE UTILITIES
// =================================================================================================

/**
 * Compact, high-contrast Vocal Sync Studio status bar showing real-time vocal alignment lock,
 * active delivery style (Ballad / Pop / Rapid), syllable cadence, and a live micro-oscilloscope
 * driven by [AudioAnalysisBus.telemetry]. Ideal above or below the kinetic lyrics viewport.
 */
@Composable
fun BounzeKineticVocalSyncRibbon(
    vocalSnap: LiveVocalSyncSnapshot,
    activeLinePlan: TimedLyricLinePlan?,
    motionPreset: BounzeLyricMotionPreset,
    isPlaying: Boolean,
    isDarkBackdrop: Boolean,
    accentColor: Color,
    inkColor: Color,
    onCyclePreset: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    val telemetry by AudioAnalysisBus.telemetry.collectAsState()

    val safeAccent = remember(accentColor, isDarkBackdrop) {
        adaptAccentForBackdrop(accentColor, isDarkBackdrop)
    }
    val safeInk = remember(inkColor, isDarkBackdrop) {
        ensureLegibleInk(inkColor, isDarkBackdrop, minContrast = 6.0f)
    }

    val containerBg = if (isDarkBackdrop) {
        Color.White.copy(alpha = 0.075f)
    } else {
        Color.Black.copy(alpha = 0.055f)
    }
    val containerBorder = if (isDarkBackdrop) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color.Black.copy(alpha = 0.11f)
    }

    val confidencePct = (vocalSnap.syncConfidence * 100f).roundToInt().coerceIn(0, 100)
    val stateLabel = when (vocalSnap.frameState) {
        VocalFrameState.MELISMA_HOLD -> "MELISMA HOLD"
        VocalFrameState.VOCAL_ATTACK -> "ONSET LOCK"
        VocalFrameState.VOCAL_SUSTAIN -> "VOCAL SYNC"
        VocalFrameState.BREATH_PAUSE -> "BREATH GAP"
        VocalFrameState.INSTRUMENTAL_ONLY -> "INSTRUMENTAL"
        VocalFrameState.SILENCE -> if (isPlaying) "LISTENING" else "PAUSED"
    }

    val deliveryLabel = when (activeLinePlan?.deliveryStyle) {
        VocalDeliveryStyle.SOFT_BALLAD -> "BALLAD"
        VocalDeliveryStyle.FAST_RAP_EDM -> "RAPID FLOW"
        VocalDeliveryStyle.STANDARD_POP, null -> "STUDIO"
    }

    val energyLevel by animateFloatAsState(
        targetValue = max(vocalSnap.vocalEnergy, telemetry.rmsLevel).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "ribbon_vocal_energy"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(containerBg)
            .border(1.dp, containerBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        // Live pulsing vocal lock indicator dot
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(18.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width * 0.5f, size.height * 0.5f)
                val activePulse = if (vocalSnap.isVoiceActive && isPlaying) 1f else 0.35f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            safeAccent.copy(alpha = 0.55f * activePulse),
                            Color.Transparent
                        ),
                        center = center,
                        radius = size.minDimension * (0.45f + energyLevel * 0.35f)
                    ),
                    radius = size.minDimension * (0.45f + energyLevel * 0.35f),
                    center = center
                )
                drawCircle(
                    color = if (vocalSnap.isVoiceActive) safeAccent else safeInk.copy(alpha = 0.45f),
                    radius = 3.5.dp.toPx(),
                    center = center
                )
            }
        }

        // State & delivery telemetry text
        Column(
            verticalArrangement = Arrangement.spacedBy(1.dp),
            modifier = Modifier.weight(1f)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stateLabel,
                    color = safeInk,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = tokens.monoFont,
                    letterSpacing = 0.9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
                Text(
                    text = "·",
                    color = safeInk.copy(alpha = 0.45f),
                    fontSize = 10.sp
                )
                Text(
                    text = deliveryLabel,
                    color = safeAccent,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = tokens.monoFont,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            val wordDetail = when {
                vocalSnap.exactWordText.isNotBlank() ->
                    "Word: ${vocalSnap.exactWordText} (${confidencePct}%)"
                activeLinePlan?.usesEnhancedTimestamps == true ->
                    "Enhanced syllable grid · ${motionPreset.label}"
                else ->
                    "Confidence ${confidencePct}% · ${motionPreset.label}"
            }
            Text(
                text = wordDetail,
                color = safeInk.copy(alpha = 0.70f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = tokens.bodyFont,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
        }

        // Live miniature vocal waveform oscilloscope
        Canvas(
            modifier = Modifier
                .width(54.dp)
                .height(20.dp)
        ) {
            val wave = telemetry.waveform
            val w = size.width
            val h = size.height
            val midY = h * 0.5f

            if (wave.size >= 4) {
                val path = Path()
                val sampleCount = min(wave.size, 24)
                for (i in 0 until sampleCount) {
                    val x = (i.toFloat() / (sampleCount - 1).coerceAtLeast(1)) * w
                    val amp = wave[i].coerceIn(-1f, 1f) * (h * 0.44f) * (0.45f + energyLevel * 0.85f)
                    val y = midY + amp
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = safeAccent.copy(alpha = if (isPlaying) 0.92f else 0.40f),
                    style = Stroke(
                        width = 1.7.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            } else {
                drawLine(
                    color = safeAccent.copy(alpha = 0.45f),
                    start = Offset(0f, midY),
                    end = Offset(w, midY),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // Optional quick preset cycler button
        if (onCyclePreset != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(safeAccent.copy(alpha = if (isDarkBackdrop) 0.18f else 0.14f))
                    .clickable(
                        role = Role.Button,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCyclePreset()
                        }
                    )
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "Cycle lyrics motion preset",
                    tint = safeAccent,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

/**
 * Interactive Kinetic Lyrics Studio Calibration Card allowing listeners to preview all 5 motion
 * presets live with an animated sample syllable sweep, font-size readout, and preset description.
 */
@Composable
fun BounzeKineticPresetShowcaseCard(
    selectedPreset: BounzeLyricMotionPreset,
    isDarkBackdrop: Boolean,
    accentColor: Color,
    primaryInk: Color,
    mutedInk: Color,
    onSelectPreset: (BounzeLyricMotionPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val profile = remember(selectedPreset) { selectedPreset.physicsProfile() }
    val safeAccent = remember(accentColor, isDarkBackdrop) {
        adaptAccentForBackdrop(accentColor, isDarkBackdrop)
    }
    val safeInk = remember(primaryInk, isDarkBackdrop) {
        ensureLegibleInk(primaryInk, isDarkBackdrop, minContrast = 6.5f)
    }

    // Continuous synthetic 3.6-second demo clock so the user sees the selected preset animate live
    var demoProgress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(selectedPreset) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = ((now - lastNanos) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.05f)
                    demoProgress = (demoProgress + dt / 3.6f) % 1f
                }
                lastNanos = now
            }
        }
    }

    val demoPosMs = (demoProgress * 3600f).toLong()
    val demoWords = remember {
        listOf("Feel", "every", "syllable", "glow", "in", "motion")
    }
    val demoPlan = remember(demoWords) {
        val count = demoWords.size
        val timedWords = demoWords.mapIndexed { i, text ->
            val sf = i.toFloat() / count
            val ef = (i + 1).toFloat() / count
            val sMs = (sf * 3600f).toLong()
            val eMs = (ef * 3600f).toLong()
            val syl = TimedLyricSyllable(
                text = text,
                startMs = sMs,
                endMs = eMs,
                startFrac = sf,
                endFrac = ef,
                weight = 1f,
                wordIndex = i,
                syllableIndexInWord = 0,
                isLastInWord = true,
                onsetClass = if (i % 2 == 0) SyllableOnsetClass.PLOSIVE else SyllableOnsetClass.VOWEL_ONSET,
                isSustainedTarget = i == demoWords.lastIndex
            )
            TimedLyricWord(
                wordIndex = i,
                text = text,
                trailingSpace = if (i < demoWords.lastIndex) " " else "",
                startMs = sMs,
                endMs = eMs,
                startFrac = sf,
                endFrac = ef,
                syllables = listOf(syl)
            )
        }
        TimedLyricLinePlan(
            lineIndex = 1,
            startMs = 0L,
            endMs = 3600L,
            words = timedWords,
            syllables = timedWords.flatMap { it.syllables },
            usesEnhancedTimestamps = true,
            expectedSyllablesPerSec = 3.0f,
            deliveryStyle = VocalDeliveryStyle.STANDARD_POP
        )
    }

    val demoSnap = remember(demoProgress, demoWords) {
        val wIdx = (demoProgress * demoWords.size).toInt().coerceIn(0, demoWords.lastIndex)
        val localFill = ((demoProgress * demoWords.size) - wIdx).coerceIn(0f, 1f)
        LiveVocalSyncSnapshot(
            vocalEnergy = 0.45f + 0.35f * abs(sin(demoProgress * PI.toFloat() * 4f)),
            vocalOnsetFlux = if (localFill < 0.2f) 0.72f else 0.15f,
            isVoiceActive = true,
            voiceAdjustedProgress = demoProgress,
            activeWordIndex = wIdx,
            activeSyllableIndex = wIdx,
            activeSyllableFill = localFill,
            syncConfidence = 0.94f,
            frameState = if (wIdx == demoWords.lastIndex) VocalFrameState.MELISMA_HOLD else VocalFrameState.VOCAL_SUSTAIN,
            isMelismaHolding = wIdx == demoWords.lastIndex,
            exactWordText = demoWords[wIdx],
            matchedPhonemeTag = "V-O"
        )
    }

    val cardBg = if (isDarkBackdrop) Color(0xFF131620).copy(alpha = 0.88f) else Color(0xFFFAF9F5)
    val cardBorder = if (isDarkBackdrop) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.12f)

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(cardBg)
            .border(1.2.dp, cardBorder, RoundedCornerShape(22.dp))
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = safeAccent,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "KINETIC LYRICS STUDIO",
                        color = safeInk,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = tokens.monoFont,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = profile.subtitle,
                        color = safeInk.copy(alpha = 0.68f),
                        fontSize = 11.sp,
                        fontFamily = tokens.bodyFont
                    )
                }
            }

            BounzeInstrumentalInterludeDots(
                progressFraction = demoProgress,
                isPlaying = true,
                accentColor = safeAccent,
                mutedColor = safeInk.copy(alpha = 0.34f)
            )
        }

        // Live 3-line kinetic stage preview (Past, Active, Upcoming)
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(if (isDarkBackdrop) Color.Black.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.03f))
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            BounzeKineticLyricLineCard(
                lineIndex = 0,
                activeIndex = 1,
                originalText = "Midnight echoes fade into the skyline",
                pronunciationText = "",
                translationText = "",
                showPronunciation = false,
                showTranslation = false,
                baseFontSizeSp = 17f,
                motionPreset = selectedPreset,
                activeLinePlan = null,
                vocalSnap = demoSnap,
                positionMs = demoPosMs,
                isPlaying = true,
                primaryInk = primaryInk,
                mutedInk = mutedInk,
                accentColor = accentColor,
                isDarkBackdrop = isDarkBackdrop,
                onClickSeek = {}
            )

            BounzeKineticLyricLineCard(
                lineIndex = 1,
                activeIndex = 1,
                originalText = "Feel every syllable glow in motion",
                pronunciationText = "fiːl ˈev-ri ˈsɪl-ə-bəl ɡloʊ ɪn ˈmoʊ-ʃən",
                translationText = "Synced word-by-word to every vocal breath",
                showPronunciation = true,
                showTranslation = true,
                baseFontSizeSp = 21f,
                motionPreset = selectedPreset,
                activeLinePlan = demoPlan,
                vocalSnap = demoSnap,
                positionMs = demoPosMs,
                isPlaying = true,
                primaryInk = primaryInk,
                mutedInk = mutedInk,
                accentColor = accentColor,
                isDarkBackdrop = isDarkBackdrop,
                onClickSeek = {}
            )

            BounzeKineticLyricLineCard(
                lineIndex = 2,
                activeIndex = 1,
                originalText = "Every chorus rises like a wave",
                pronunciationText = "",
                translationText = "",
                showPronunciation = false,
                showTranslation = false,
                baseFontSizeSp = 17f,
                motionPreset = selectedPreset,
                activeLinePlan = null,
                vocalSnap = demoSnap,
                positionMs = demoPosMs,
                isPlaying = true,
                primaryInk = primaryInk,
                mutedInk = mutedInk,
                accentColor = accentColor,
                isDarkBackdrop = isDarkBackdrop,
                onClickSeek = {}
            )
        }

        // Preset selector strip
        BounzeLyricMotionPresetBar(
            selected = selectedPreset,
            isDarkBackdrop = isDarkBackdrop,
            accentColor = accentColor,
            inkColor = primaryInk,
            onSelect = onSelectPreset
        )
    }
}

// =================================================================================================
// SECTION 13: INTERLUDE COUNTDOWN BANNER & INSTRUMENTAL BREAK CONNECTOR
// =================================================================================================

/**
 * Full-width instrumental break card pairing [BounzeInstrumentalInterludeDots] with a subtle
 * countdown capsule showing remaining seconds before the next sung lyric line enters.
 */
@Composable
fun BounzeInstrumentalBreakConnectorCard(
    progressFraction: Float,
    remainingMs: Long,
    nextLinePreview: String,
    isPlaying: Boolean,
    isDarkBackdrop: Boolean,
    accentColor: Color,
    inkColor: Color,
    onSkipToNextLine: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    val safeAccent = remember(accentColor, isDarkBackdrop) {
        adaptAccentForBackdrop(accentColor, isDarkBackdrop)
    }
    val safeInk = remember(inkColor, isDarkBackdrop) {
        ensureLegibleInk(inkColor, isDarkBackdrop, minContrast = 5.8f)
    }

    val remainingSec = ((remainingMs.coerceAtLeast(0L) + 500L) / 1000L).toInt()
    val countdownLabel = if (remainingSec > 0) "VOCALS IN ${remainingSec}s" else "VOCALS ENTERING"
    val cardShape = RoundedCornerShape(16.dp)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(
                if (isDarkBackdrop) Color.White.copy(alpha = 0.055f)
                else Color.Black.copy(alpha = 0.042f)
            )
            .border(
                width = 1.dp,
                color = safeAccent.copy(alpha = if (isDarkBackdrop) 0.24f else 0.22f),
                shape = cardShape
            )
            .then(
                if (onSkipToNextLine != null) {
                    Modifier.clickable(
                        role = Role.Button,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSkipToNextLine()
                        }
                    )
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        BounzeInstrumentalInterludeDots(
            progressFraction = progressFraction,
            isPlaying = isPlaying,
            accentColor = safeAccent,
            mutedColor = safeInk.copy(alpha = 0.32f)
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.weight(1f)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = safeAccent,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = countdownLabel,
                    color = safeAccent,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = tokens.monoFont,
                    letterSpacing = 1.1.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (nextLinePreview.isNotBlank()) {
                Text(
                    text = nextLinePreview.trim(),
                    color = safeInk.copy(alpha = 0.72f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = tokens.bodyFont,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }
        }
    }
}

// =================================================================================================
// SECTION 14: VOCAL CADENCE & SYLLABLE TIMELINE VISUALIZER STRIP
// =================================================================================================

/**
 * Interactive word-timing timeline visualizer for a [TimedLyricLinePlan], letting listeners
 * see each word's relative duration block, current vocal cursor, onset class spikes, and
 * melisma hold zones. Pure Compose Canvas, 100% reactive to live timing.
 */
@Composable
fun BounzeKineticWordTimelineStrip(
    activeLinePlan: TimedLyricLinePlan?,
    vocalSnap: LiveVocalSyncSnapshot,
    positionMs: Long,
    isDarkBackdrop: Boolean,
    accentColor: Color,
    inkColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val safeAccent = remember(accentColor, isDarkBackdrop) {
        adaptAccentForBackdrop(accentColor, isDarkBackdrop)
    }
    val safeInk = remember(inkColor, isDarkBackdrop) {
        ensureLegibleInk(inkColor, isDarkBackdrop, minContrast = 5.6f)
    }

    val plan = activeLinePlan ?: return
    if (plan.words.isEmpty()) return

    val lineProgress = remember(plan, vocalSnap, positionMs) {
        val dur = (plan.endMs - plan.startMs).coerceAtLeast(180L).toFloat()
        val clock = ((positionMs + vocalSnap.autoDriftMs - plan.startMs).toFloat() / dur).coerceIn(0f, 1f)
        if (plan.usesEnhancedTimestamps) clock
        else lerpFloat(clock, vocalSnap.voiceAdjustedProgress.coerceIn(0f, 1f), 0.55f)
    }

    val smoothProgress by animateFloatAsState(
        targetValue = lineProgress,
        animationSpec = tween(durationMillis = 80, easing = LinearEasing),
        label = "timeline_strip_progress"
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = safeAccent,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = "WORD CADENCE",
                    color = safeInk.copy(alpha = 0.78f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = tokens.monoFont,
                    letterSpacing = 1.1.sp
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Speed,
                    contentDescription = null,
                    tint = safeInk.copy(alpha = 0.56f),
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = "${String.format(Locale.US, "%.1f", plan.expectedSyllablesPerSec)} syl/s",
                    color = safeInk.copy(alpha = 0.72f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = tokens.monoFont
                )
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
        ) {
            val w = size.width.coerceAtLeast(1f)
            val h = size.height
            val gapPx = 2.5.dp.toPx()
            val trackRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())

            plan.words.forEach { word ->
                val x0 = (word.startFrac.coerceIn(0f, 1f) * w) + gapPx * 0.5f
                val x1 = (word.endFrac.coerceIn(word.startFrac, 1f) * w) - gapPx * 0.5f
                val segW = (x1 - x0).coerceAtLeast(3.dp.toPx())
                val isCurrent = word.wordIndex == vocalSnap.activeWordIndex
                val segFill = ((smoothProgress - word.startFrac) /
                    (word.endFrac - word.startFrac).coerceAtLeast(0.02f)).coerceIn(0f, 1f)

                val segTop = if (isCurrent) 2.dp.toPx() else 5.dp.toPx()
                val segH = if (isCurrent) h - 4.dp.toPx() else h - 10.dp.toPx()

                // Unfilled word block
                drawRoundRect(
                    color = safeInk.copy(alpha = if (isDarkBackdrop) 0.16f else 0.12f),
                    topLeft = Offset(x0, segTop),
                    size = Size(segW, segH),
                    cornerRadius = trackRadius
                )

                // Filled portion of word block
                if (segFill > 0.01f) {
                    drawRoundRect(
                        color = if (isCurrent) {
                            safeAccent
                        } else {
                            safeAccent.copy(alpha = 0.58f)
                        },
                        topLeft = Offset(x0, segTop),
                        size = Size((segW * segFill).coerceAtLeast(2.dp.toPx()), segH),
                        cornerRadius = trackRadius
                    )
                }

                // Plosive onset micro-tick
                val firstSyl = word.syllables.firstOrNull()
                if (firstSyl != null && firstSyl.onsetClass == SyllableOnsetClass.PLOSIVE) {
                    drawCircle(
                        color = if (segFill > 0.05f) Color.White.copy(alpha = 0.85f) else safeInk.copy(alpha = 0.35f),
                        radius = 1.4.dp.toPx(),
                        center = Offset(x0 + 2.5.dp.toPx(), segTop + segH * 0.5f)
                    )
                }
            }

            // Moving live playhead cursor
            val cursorX = (w * smoothProgress).coerceIn(1.dp.toPx(), w - 1.dp.toPx())
            drawLine(
                color = if (isDarkBackdrop) Color.White else safeInk,
                start = Offset(cursorX, 0f),
                end = Offset(cursorX, h),
                strokeWidth = 1.8.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

// =================================================================================================
// SECTION 15: KINETIC STAGE FOCUS EDGE MASK & HELPER MATH UTILITIES
// =================================================================================================

/**
 * Computes a smooth top/bottom optical fade brush for wrapping a kinetic lyrics LazyColumn so
 * entering and exiting lines dissolve seamlessly into both light and dark BOUNZE! backdrops.
 */
@Composable
fun BounzeKineticLyricsEdgeFadeOverlay(
    backdropColor: Color,
    topFadeHeight: Dp = 28.dp,
    bottomFadeHeight: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(topFadeHeight)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            backdropColor.copy(alpha = 0.94f),
                            backdropColor.copy(alpha = 0.48f),
                            Color.Transparent
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(bottomFadeHeight)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            backdropColor.copy(alpha = 0.52f),
                            backdropColor.copy(alpha = 0.96f)
                        )
                    )
                )
        )
    }
}

/**
 * Ambient reactive stage aura canvas that sits gently behind the entire lyrics viewport,
 * pulsing subtly with live vocal energy and beat hits without ever competing with text contrast.
 */
@Composable
fun BounzeKineticLyricsAmbientStageAura(
    motionPreset: BounzeLyricMotionPreset,
    isPlaying: Boolean,
    isDarkBackdrop: Boolean,
    accentColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier
) {
    val telemetry by AudioAnalysisBus.telemetry.collectAsState()
    val safeAccent = remember(accentColor, isDarkBackdrop) {
        adaptAccentForBackdrop(accentColor, isDarkBackdrop)
    }
    val safeSecondary = remember(secondaryColor, isDarkBackdrop) {
        adaptAccentForBackdrop(secondaryColor, isDarkBackdrop)
    }

    var orbitPhase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = ((now - lastNanos) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.05f)
                    orbitPhase = (orbitPhase + dt * 0.48f) % (2f * PI.toFloat())
                }
                lastNanos = now
            }
        }
    }

    val smoothEnergy by animateFloatAsState(
        targetValue = (telemetry.overallEnergy * 0.65f + telemetry.beatPulse * 0.35f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "stage_aura_energy"
    )

    val intensityMultiplier = when (motionPreset) {
        BounzeLyricMotionPreset.LIQUID_GLOW -> 1.15f
        BounzeLyricMotionPreset.KARAOKE_SWEEP -> 1.0f
        BounzeLyricMotionPreset.SPRING_POP -> 0.90f
        BounzeLyricMotionPreset.FOCUS_DEPTH -> 0.78f
        BounzeLyricMotionPreset.EDITORIAL_WAVE -> 0.52f
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width.coerceAtLeast(1f)
        val h = size.height.coerceAtLeast(1f)
        val baseAlpha = (if (isDarkBackdrop) 0.16f else 0.10f) * intensityMultiplier * (0.68f + smoothEnergy * 0.55f)

        val orb1Center = Offset(
            x = w * (0.26f + 0.18f * cos(orbitPhase)),
            y = h * (0.34f + 0.14f * sin(orbitPhase * 0.85f))
        )
        val orb1Radius = max(w, h) * (0.58f + smoothEnergy * 0.14f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    safeAccent.copy(alpha = baseAlpha.coerceIn(0f, 0.28f)),
                    Color.Transparent
                ),
                center = orb1Center,
                radius = orb1Radius
            ),
            radius = orb1Radius,
            center = orb1Center
        )

        val orb2Center = Offset(
            x = w * (0.76f - 0.16f * sin(orbitPhase * 1.1f)),
            y = h * (0.68f + 0.12f * cos(orbitPhase * 0.75f))
        )
        val orb2Radius = max(w, h) * (0.52f + smoothEnergy * 0.12f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    safeSecondary.copy(alpha = (baseAlpha * 0.78f).coerceIn(0f, 0.22f)),
                    Color.Transparent
                ),
                center = orb2Center,
                radius = orb2Radius
            ),
            radius = orb2Radius,
            center = orb2Center
        )
    }
}

// =================================================================================================
// SECTION 16: PURE MATH INTERPOLATION & EASING HELPERS
// =================================================================================================

private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float {
    val t = fraction.coerceIn(0f, 1f)
    return start + (stop - start) * t
}

private fun smoothStep01(x: Float): Float {
    val t = x.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private fun easeOutCubic01(x: Float): Float {
    val t = 1f - x.coerceIn(0f, 1f)
    return 1f - t * t * t
}

private fun easeOutBack01(x: Float): Float {
    val t = x.coerceIn(0f, 1f) - 1f
    val c1 = 1.70158f
    val c3 = c1 + 1f
    return (1f + c3 * t.pow(3) + c1 * t.pow(2)).coerceIn(0f, 1.18f)
}
