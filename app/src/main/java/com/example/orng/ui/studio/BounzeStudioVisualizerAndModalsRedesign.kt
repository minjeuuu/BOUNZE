/*
 * BOUNZE! Studio Visualizer Suite & Architectural Modal Sheet System.
 * Six 60fps audio-reactive Canvas visualizers with physical ballistics,
 * interactive touch perturbation, calibrated mastering telemetry HUD, and
 * edge-to-edge WCAG-compliant studio modal sheets.
 * Licensed under the GNU General Public License v3.0 (see LICENSE and NOTICE).
 */
package com.example.orng.ui.studio

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.audio.AudioTelemetry
import com.example.ui.theme.LocalOrngTokens
import com.example.ui.theme.OrngThemePalette
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// =================================================================================================
// SECTION 1: PUBLIC VISUALIZER STYLE ENUM & METADATA
// =================================================================================================

enum class BounzeStudioVisualizerStyle(val id: String, val label: String) {
    AURORA_RIBBON("aurora_ribbon", "Aurora Ribbon"),
    LIQUID_MERCURY("liquid_mercury", "Liquid Orb"),
    ANALOG_LED_32("analog_led_32", "32-Band LED"),
    HARMONIC_MANDALA("harmonic_mandala", "Harmonic Ring"),
    DUAL_SCOPE_XY("dual_scope_xy", "Dual Scope XY"),
    VINYL_GROOVE_PULSE("vinyl_pulse", "Groove Pulse")
}

private val BounzeStudioVisualizerStyle.shortCode: String
    get() = when (this) {
        BounzeStudioVisualizerStyle.AURORA_RIBBON -> "AURORA"
        BounzeStudioVisualizerStyle.LIQUID_MERCURY -> "CHROME"
        BounzeStudioVisualizerStyle.ANALOG_LED_32 -> "RTA-32"
        BounzeStudioVisualizerStyle.HARMONIC_MANDALA -> "CYMATIC"
        BounzeStudioVisualizerStyle.DUAL_SCOPE_XY -> "XY-CRT"
        BounzeStudioVisualizerStyle.VINYL_GROOVE_PULSE -> "LACQUER"
    }

private val BounzeStudioVisualizerStyle.telemetryHint: String
    get() = when (this) {
        BounzeStudioVisualizerStyle.AURORA_RIBBON -> "5-Layer Silk Harmonics"
        BounzeStudioVisualizerStyle.LIQUID_MERCURY -> "Polar Fresnel Spline"
        BounzeStudioVisualizerStyle.ANALOG_LED_32 -> "Mastering Peak-Hold RTA"
        BounzeStudioVisualizerStyle.HARMONIC_MANDALA -> "BPM-Locked Polar Rose"
        BounzeStudioVisualizerStyle.DUAL_SCOPE_XY -> "Dual Trace + Goniometer"
        BounzeStudioVisualizerStyle.VINYL_GROOVE_PULSE -> "28-Ring Anisotropic Flex"
    }

private val BounzeStudioVisualizerStyle.iconVector: ImageVector
    get() = when (this) {
        BounzeStudioVisualizerStyle.AURORA_RIBBON -> Icons.Rounded.AutoAwesome
        BounzeStudioVisualizerStyle.LIQUID_MERCURY -> Icons.Rounded.GraphicEq
        BounzeStudioVisualizerStyle.ANALOG_LED_32 -> Icons.Rounded.Equalizer
        BounzeStudioVisualizerStyle.HARMONIC_MANDALA -> Icons.Rounded.Radio
        BounzeStudioVisualizerStyle.DUAL_SCOPE_XY -> Icons.Rounded.Speed
        BounzeStudioVisualizerStyle.VINYL_GROOVE_PULSE -> Icons.Rounded.Album
    }

private fun BounzeStudioVisualizerStyle.nextStyle(): BounzeStudioVisualizerStyle {
    val all = BounzeStudioVisualizerStyle.entries
    return all[(ordinal + 1) % all.size]
}

// =================================================================================================
// SECTION 2: WCAG 2.1 CONTRAST GUARD & STUDIO OPTICAL COLOR ARCHITECTURE
// =================================================================================================

@Stable
private data class BounzeStudioColorScheme(
    val chassisSurface: Color,
    val chassisSurfaceElevated: Color,
    val chassisBorder: Color,
    val chassisInk: Color,
    val chassisInkMuted: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val onAccentPrimary: Color,
    val opticalChamberBgTop: Color,
    val opticalChamberBgMid: Color,
    val opticalChamberBgBottom: Color,
    val opticalChamberRim: Color,
    val emeraldLed: Color,
    val amberLed: Color,
    val crimsonLed: Color,
    val cyanPhosphor: Color,
    val violetAurora: Color,
    val roseHarmonic: Color,
    val silverChrome: Color,
    val hudSurface: Color,
    val hudInk: Color,
    val hudInkMuted: Color,
    val hudBorder: Color
)

private object StudioContrastGuard {
    private val DeepInk = Color(0xFF0C0F14)
    private val CrispWhite = Color(0xFFF9FAFB)

    fun contrastRatio(fg: Color, bg: Color): Float {
        val l1 = fg.luminance()
        val l2 = bg.luminance()
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    fun ensureReadableInk(preferred: Color, background: Color, minRatio: Float = 4.5f): Color {
        if (contrastRatio(preferred, background) >= minRatio) return preferred
        val darkRatio = contrastRatio(DeepInk, background)
        val lightRatio = contrastRatio(CrispWhite, background)
        return if (lightRatio >= darkRatio) CrispWhite else DeepInk
    }

    fun ensureReadableMutedInk(preferred: Color, background: Color, minRatio: Float = 3.8f): Color {
        if (contrastRatio(preferred, background) >= minRatio) return preferred
        val target = ensureReadableInk(preferred, background, 4.5f)
        val blended = lerp(background, target, 0.78f)
        return if (contrastRatio(blended, background) >= minRatio) blended else target
    }

    fun ensureVibrantOpticalAccent(color: Color, fallback: Color): Color {
        val lum = color.luminance()
        return when {
            lum < 0.14f -> lerp(color, Color(0xFF38BDF8), 0.55f)
            lum > 0.90f -> lerp(color, fallback, 0.45f)
            else -> color
        }
    }

    fun buildStudioScheme(palette: OrngThemePalette): BounzeStudioColorScheme {
        val isDark = palette.isDark
        val chassisBg = if (isDark) {
            lerp(palette.surface, Color(0xFF0D1017), 0.35f)
        } else {
            lerp(palette.surface, Color(0xFFFFFFFF), 0.25f)
        }
        val chassisElevated = if (isDark) {
            lerp(palette.surface2, Color(0xFF151B26), 0.4f)
        } else {
            lerp(palette.surface2, Color(0xFFF3F5F9), 0.35f)
        }
        val chassisInk = ensureReadableInk(palette.ink, chassisBg, 7.0f)
        val chassisInkMuted = ensureReadableMutedInk(palette.inkMuted, chassisBg, 4.5f)

        val borderAlpha = if (isDark) 0.22f else 0.18f
        val chassisBorder = if (contrastRatio(palette.borderColor, chassisBg) >= 2.1f) {
            palette.borderColor
        } else {
            chassisInk.copy(alpha = borderAlpha)
        }

        val accentPrimary = palette.accent
        val accentSecondary = palette.accent2
        val onAccent = ensureReadableInk(palette.onAccent, accentPrimary, 4.5f)

        // The optical canvas chamber stays a calibrated dark studio enclosure so additive glow,
        // Fresnel liquid chrome, segmented LED diodes, CRT phosphor trails, and vinyl sheen
        // retain museum-grade optical clarity under both light and dark BOUNZE! app themes.
        val chamberTop = Color(0xFF090C12)
        val chamberMid = Color(0xFF0C111B)
        val chamberBottom = Color(0xFF07090E)
        val chamberRim = if (isDark) {
            Color(0xFF2B3548)
        } else {
            Color(0xFF1E2430)
        }

        val hudSurface = Color(0xFF101520)
        val hudInk = Color(0xFFF3F6FC)
        val hudInkMuted = Color(0xFFA6B4CC)
        val hudBorder = Color(0xFF263043)

        val opticalAccentA = ensureVibrantOpticalAccent(accentPrimary, Color(0xFF38BDF8))
        val opticalAccentB = ensureVibrantOpticalAccent(accentSecondary, Color(0xFFF472B6))

        return BounzeStudioColorScheme(
            chassisSurface = chassisBg,
            chassisSurfaceElevated = chassisElevated,
            chassisBorder = chassisBorder,
            chassisInk = chassisInk,
            chassisInkMuted = chassisInkMuted,
            accentPrimary = accentPrimary,
            accentSecondary = accentSecondary,
            onAccentPrimary = onAccent,
            opticalChamberBgTop = chamberTop,
            opticalChamberBgMid = chamberMid,
            opticalChamberBgBottom = chamberBottom,
            opticalChamberRim = chamberRim,
            emeraldLed = Color(0xFF14F195),
            amberLed = Color(0xFFFFC145),
            crimsonLed = Color(0xFFFF3E66),
            cyanPhosphor = lerp(Color(0xFF22E4FF), opticalAccentA, 0.25f),
            violetAurora = lerp(Color(0xFFA855F7), opticalAccentA, 0.28f),
            roseHarmonic = lerp(Color(0xFFFF5C93), opticalAccentB, 0.30f),
            silverChrome = Color(0xFFE6EEF9),
            hudSurface = hudSurface,
            hudInk = hudInk,
            hudInkMuted = hudInkMuted,
            hudBorder = hudBorder
        )
    }
}

// =================================================================================================
// SECTION 3: 60FPS AUDIO BALLISTICS, PARTICLE POOLS & INTERACTIVE PHYSICS ENGINE
// =================================================================================================

private class AuroraSpark(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var radius: Float,
    var phase: Float,
    var speed: Float,
    var tintIndex: Int,
    var life: Float
)

private class OrbSatelliteDroplet(
    var angle: Float,
    var angularVel: Float,
    var baseOrbit: Float,
    var radialOffset: Float,
    var radialVel: Float,
    var size: Float,
    var phase: Float
)

private class GrooveDustMote(
    var radiusNorm: Float,
    var angle: Float,
    var speedMul: Float,
    var size: Float,
    var alpha: Float
)

private class BeatShockRing(
    var active: Boolean = false,
    var progress: Float = 0f,
    var intensity: Float = 0f,
    var originX: Float = 0.5f,
    var originY: Float = 0.5f
)

@Stable
private class BounzeVisualizerPhysicsState {
    companion object {
        const val FFT_BANDS = 32
        const val WAVE_POINTS = 64
        const val LISSAJOUS_TRAIL = 96
        const val AURORA_SPARKS = 48
        const val ORB_DROPLETS = 16
        const val GROOVE_MOTES = 32
        const val SHOCK_RINGS = 6
    }

    // Observable frame ticker read only inside Canvas draw scope for 60-120fps zero-recomposition animation
    var frameTick by mutableLongStateOf(0L)

    // Smoothly updated telemetry readouts for the lightweight HUD (~15Hz throttled to avoid excess recomposition)
    var hudDbfsText by mutableStateOf("-inf")
    var hudDbfsValue by mutableFloatStateOf(-60f)
    var hudLowEnergy by mutableFloatStateOf(0f)
    var hudMidEnergy by mutableFloatStateOf(0f)
    var hudHighEnergy by mutableFloatStateOf(0f)
    var hudLeftVu by mutableFloatStateOf(0f)
    var hudRightVu by mutableFloatStateOf(0f)
    var hudBeatGlow by mutableFloatStateOf(0f)
    var hudIsClipping by mutableStateOf(false)
    var hudPhaseCorr by mutableFloatStateOf(0.85f)
    var hudInspectedBand by mutableIntStateOf(-1)

    // Core smoothed FFT & Peak-hold buffers
    val smoothedFft = FloatArray(FFT_BANDS)
    val peakHoldFft = FloatArray(FFT_BANDS)
    val peakHoldTimers = FloatArray(FFT_BANDS)
    val peakVelocities = FloatArray(FFT_BANDS)

    // Time-domain stereo oscilloscope & Lissajous buffers
    val smoothedWaveL = FloatArray(WAVE_POINTS)
    val smoothedWaveR = FloatArray(WAVE_POINTS)
    val lissajousX = FloatArray(LISSAJOUS_TRAIL)
    val lissajousY = FloatArray(LISSAJOUS_TRAIL)
    var lissajousHead = 0

    // VU meter ballistics
    var vuLeft = 0f
    var vuRight = 0f
    var vuPeakLeft = 0f
    var vuPeakRight = 0f
    var vuHoldLeft = 0f
    var vuHoldRight = 0f
    var clipHoldTimer = 0f

    // Musical band envelopes
    var subBass = 0f
    var bass = 0f
    var mid = 0f
    var treble = 0f
    var vocal = 0f
    var overall = 0f
    var beatImpact = 0f
    var stereoBalance = 0f // -1 (L) .. +1 (R)
    var phaseCorrelation = 0.85f

    // Continuous phase & kinematic clocks
    var elapsedSec = 0f
    var bpmPhase = 0f
    var vinylAngleDeg = 0f
    var vinylVelocityBoost = 0f
    var mandalaAngleDeg = 0f
    var sheenAngleDeg = 28f
    var beatCooldown = 0f
    private var hudAccumSec = 0f

    // Interactive touch state (normalized 0..1 inside Canvas)
    var touchActive = false
    var touchNormX = 0.5f
    var touchNormY = 0.5f
    var touchEnergy = 0f
    var touchDragDeltaX = 0f
    var touchDragDeltaY = 0f

    // Pre-allocated particle & shockwave pools
    val auroraSparks = Array(AURORA_SPARKS) { idx ->
        val seed = (idx * 37 + 13) % 100
        AuroraSpark(
            x = (idx.toFloat() / AURORA_SPARKS + (seed * 0.003f)) % 1f,
            y = ((idx * 19 + 7) % 100) / 100f,
            vx = ((seed - 50) / 50f) * 0.018f,
            vy = -(0.025f + (idx % 7) * 0.009f),
            radius = 1.2f + (idx % 5) * 0.7f,
            phase = idx * 0.73f,
            speed = 1.2f + (idx % 4) * 0.55f,
            tintIndex = idx % 4,
            life = ((idx * 29) % 100) / 100f
        )
    }

    val orbDroplets = Array(ORB_DROPLETS) { idx ->
        OrbSatelliteDroplet(
            angle = (idx.toFloat() / ORB_DROPLETS) * (2f * PI.toFloat()),
            angularVel = (if (idx % 2 == 0) 1f else -1f) * (0.28f + (idx % 5) * 0.11f),
            baseOrbit = 1.12f + (idx % 4) * 0.08f,
            radialOffset = 0f,
            radialVel = 0f,
            size = 3.2f + (idx % 4) * 1.9f,
            phase = idx * 0.91f
        )
    }

    val grooveMotes = Array(GROOVE_MOTES) { idx ->
        GrooveDustMote(
            radiusNorm = 0.24f + ((idx * 23) % 72) / 100f,
            angle = (idx.toFloat() / GROOVE_MOTES) * 360f,
            speedMul = 0.65f + (idx % 5) * 0.16f,
            size = 0.9f + (idx % 3) * 0.65f,
            alpha = 0.16f + (idx % 4) * 0.09f
        )
    }

    val shockRings = Array(SHOCK_RINGS) { BeatShockRing() }
    private var nextShockIdx = 0

    // Pre-allocated Path objects to prevent per-frame heap allocations during Canvas drawing
    val pathPrimary = Path()
    val pathSecondary = Path()
    val pathTertiary = Path()
    val pathFill = Path()
    val pathClip = Path()

    fun triggerShockRing(intensity: Float, ox: Float = 0.5f, oy: Float = 0.5f) {
        val ring = shockRings[nextShockIdx]
        nextShockIdx = (nextShockIdx + 1) % SHOCK_RINGS
        ring.active = true
        ring.progress = 0f
        ring.intensity = intensity.coerceIn(0.2f, 1f)
        ring.originX = ox.coerceIn(0.05f, 0.95f)
        ring.originY = oy.coerceIn(0.05f, 0.95f)
    }

    fun step(
        dtRaw: Float,
        telemetry: AudioTelemetry,
        isPlaying: Boolean,
        bpm: Int,
        sensitivityMul: Float
    ) {
        val dt = dtRaw.coerceIn(0.004f, 0.05f)
        elapsedSec += dt
        val safeBpm = bpm.coerceIn(58, 210)
        val beatsPerSec = safeBpm / 60f
        val gain = sensitivityMul.coerceIn(0.6f, 1.6f)

        // Advance BPM-locked phases smoothly (slower standby drift when paused)
        val motionScale = if (isPlaying) 1f else 0.18f
        bpmPhase = (bpmPhase + dt * beatsPerSec * 2f * PI.toFloat() * motionScale) % (200f * PI.toFloat())
        mandalaAngleDeg = (mandalaAngleDeg + dt * (8.5f + beatsPerSec * 6.5f) * motionScale) % 360f

        // Turntable platter physics (33.33 RPM = 200 deg/sec, scaled smoothly for crisp visual grooves + user nudge)
        val targetVinylSpeed = if (isPlaying) 74f + beatsPerSec * 14f else 6f
        vinylVelocityBoost *= exp(-dt * 4.5f)
        vinylAngleDeg = (vinylAngleDeg + dt * (targetVinylSpeed + vinylVelocityBoost)) % 360f
        sheenAngleDeg = (sheenAngleDeg + dt * (11f * motionScale + abs(vinylVelocityBoost) * 0.08f)) % 360f

        // Touch energy decay
        val targetTouch = if (touchActive) 1f else 0f
        touchEnergy += (targetTouch - touchEnergy) * (1f - exp(-dt * 12f))
        touchDragDeltaX *= exp(-dt * 10f)
        touchDragDeltaY *= exp(-dt * 10f)

        // Ambient breathing fallback when paused or awaiting live audio frames
        val idleWave = 0.055f + 0.035f * sin(elapsedSec * 1.45f)
        val hasSignal = isPlaying && (
            telemetry.overallEnergy > 0.004f ||
                telemetry.rmsLevel > 0.003f ||
                telemetry.peakLevel > 0.004f
            )

        val targetSub = if (hasSignal) (telemetry.subBassEnergy * gain).coerceIn(0f, 1f) else idleWave * 0.9f
        val targetBass = if (hasSignal) (telemetry.bassEnergy * gain).coerceIn(0f, 1f) else idleWave * 1.05f
        val targetMid = if (hasSignal) (telemetry.midEnergy * gain).coerceIn(0f, 1f) else idleWave * 0.85f
        val targetTreble = if (hasSignal) (telemetry.trebleEnergy * gain).coerceIn(0f, 1f) else idleWave * 0.65f
        val rawVocal = if (telemetry.centerVocalEnergy >= 0f) telemetry.centerVocalEnergy else telemetry.midEnergy * 0.85f
        val targetVocal = if (hasSignal) (rawVocal * gain).coerceIn(0f, 1f) else idleWave * 0.7f
        val targetOverall = if (hasSignal) (telemetry.overallEnergy * gain).coerceIn(0f, 1f) else idleWave

        // Asymmetric musical attack/release smoothing
        subBass = asymmetricLerp(subBass, targetSub, dt, attackRate = 24f, releaseRate = 7.5f)
        bass = asymmetricLerp(bass, targetBass, dt, attackRate = 22f, releaseRate = 7.0f)
        mid = asymmetricLerp(mid, targetMid, dt, attackRate = 20f, releaseRate = 8.5f)
        treble = asymmetricLerp(treble, targetTreble, dt, attackRate = 28f, releaseRate = 11.0f)
        vocal = asymmetricLerp(vocal, targetVocal, dt, attackRate = 18f, releaseRate = 7.5f)
        overall = asymmetricLerp(overall, targetOverall, dt, attackRate = 18f, releaseRate = 6.5f)

        val rawBeat = if (hasSignal) (telemetry.beatPulse * gain).coerceIn(0f, 1f) else 0f
        beatImpact = asymmetricLerp(beatImpact, rawBeat, dt, attackRate = 34f, releaseRate = 6.2f)
        beatCooldown = (beatCooldown - dt).coerceAtLeast(0f)
        if (rawBeat > 0.56f && beatCooldown <= 0f) {
            triggerShockRing(rawBeat, 0.5f, 0.5f)
            beatCooldown = (0.34f / beatsPerSec.coerceAtLeast(0.8f)).coerceIn(0.18f, 0.45f)
            // Kick orbiting liquid droplets gently outward on transient beat hit
            for (d in orbDroplets) {
                d.radialVel += (0.55f + rawBeat * 0.95f) * (0.65f + 0.35f * sin(d.phase + elapsedSec))
            }
        }

        // 32-Band FFT ballistics + mastering peak-hold physics
        val srcBins = telemetry.fftBins
        val srcCount = srcBins.size
        for (i in 0 until FFT_BANDS) {
            val normPos = i.toFloat() / (FFT_BANDS - 1).toFloat()
            val rawBin = if (hasSignal && srcCount > 0) {
                val mappedIdx = ((i.toFloat() / FFT_BANDS) * srcCount).toInt().coerceIn(0, srcCount - 1)
                val baseVal = srcBins[mappedIdx] * gain
                // Subtle perceptual tilt boost on upper harmonics so treble bands read clearly on RTA
                val perceptualBoost = 1f + normPos * 0.28f
                (baseVal * perceptualBoost).coerceIn(0f, 1f)
            } else {
                // Organic gentle standby floor ripple when idle
                val wave1 = sin(elapsedSec * 1.9f + i * 0.28f) * 0.5f + 0.5f
                val wave2 = cos(elapsedSec * 1.15f - i * 0.17f) * 0.5f + 0.5f
                val arch = sin(normPos * PI.toFloat()).coerceAtLeast(0.15f)
                (0.03f + (wave1 * 0.045f + wave2 * 0.03f) * arch) * if (isPlaying) 1.3f else 0.7f
            }

            smoothedFft[i] = asymmetricLerp(smoothedFft[i], rawBin, dt, attackRate = 28f, releaseRate = 8.2f)

            if (smoothedFft[i] >= peakHoldFft[i]) {
                peakHoldFft[i] = smoothedFft[i]
                peakHoldTimers[i] = 0.42f
                peakVelocities[i] = 0f
            } else {
                if (peakHoldTimers[i] > 0f) {
                    peakHoldTimers[i] -= dt
                } else {
                    peakVelocities[i] = (peakVelocities[i] + dt * 1.65f).coerceAtMost(1.8f)
                    peakHoldFft[i] = (peakHoldFft[i] - peakVelocities[i] * dt).coerceAtLeast(smoothedFft[i])
                }
            }
        }

        // L/R VU ballistics & stereo field balance
        val rawLeft = if (hasSignal) (max(telemetry.leftVu, telemetry.leftRms * 1.18f) * gain).coerceIn(0f, 1f)
        else idleWave * (0.95f + 0.1f * sin(elapsedSec * 1.7f))
        val rawRight = if (hasSignal) (max(telemetry.rightVu, telemetry.rightRms * 1.18f) * gain).coerceIn(0f, 1f)
        else idleWave * (0.95f + 0.1f * cos(elapsedSec * 1.55f))

        vuLeft = asymmetricLerp(vuLeft, rawLeft, dt, attackRate = 24f, releaseRate = 6.8f)
        vuRight = asymmetricLerp(vuRight, rawRight, dt, attackRate = 24f, releaseRate = 6.8f)

        if (vuLeft >= vuPeakLeft) {
            vuPeakLeft = vuLeft
            vuHoldLeft = 0.65f
        } else if (vuHoldLeft > 0f) {
            vuHoldLeft -= dt
        } else {
            vuPeakLeft = (vuPeakLeft - dt * 0.52f).coerceAtLeast(vuLeft)
        }

        if (vuRight >= vuPeakRight) {
            vuPeakRight = vuRight
            vuHoldRight = 0.65f
        } else if (vuHoldRight > 0f) {
            vuHoldRight -= dt
        } else {
            vuPeakRight = (vuPeakRight - dt * 0.52f).coerceAtLeast(vuRight)
        }

        val targetBalance = ((vuRight - vuLeft) / (vuLeft + vuRight + 0.08f)).coerceIn(-1f, 1f)
        stereoBalance += (targetBalance - stereoBalance) * (1f - exp(-dt * 8f))

        if (telemetry.isClipping || (hasSignal && telemetry.peakLevel >= 0.985f)) {
            clipHoldTimer = 0.9f
        } else {
            clipHoldTimer = (clipHoldTimer - dt).coerceAtLeast(0f)
        }

        // Stereo time-domain waveform + Lissajous XY phase trajectory
        val srcWave = telemetry.waveform
        val waveLen = srcWave.size
        val vocalDominance = telemetry.stereoVocalDominance.coerceIn(0f, 1f)
        val stereoWidth = (1f - vocalDominance * 0.68f).coerceIn(0.18f, 0.95f)
        var corrNum = 0f
        var corrDenL = 0.0001f
        var corrDenR = 0.0001f

        for (i in 0 until WAVE_POINTS) {
            val t = i.toFloat() / (WAVE_POINTS - 1).toFloat()
            val sampleL: Float
            val sampleR: Float
            if (hasSignal && waveLen >= 4) {
                val fIdx = t * (waveLen - 1)
                val idx0 = fIdx.toInt().coerceIn(0, waveLen - 1)
                val idx1 = (idx0 + 1).coerceIn(0, waveLen - 1)
                val frac = fIdx - idx0
                val mono = (srcWave[idx0] * (1f - frac) + srcWave[idx1] * frac) * gain
                // Synthesize realistic phase-shifted stereo difference modulated by L/R RMS & side energy
                val phaseOffsetIdx = ((idx0 + 3) % waveLen)
                val shifted = srcWave[phaseOffsetIdx] * gain
                val sideComp = (shifted - mono) * stereoWidth * 0.85f +
                    sin(t * 4f * PI.toFloat() + elapsedSec * 6.5f) * treble * 0.16f * stereoWidth
                val leftScale = (0.85f + vuLeft * 0.35f).coerceIn(0.6f, 1.3f)
                val rightScale = (0.85f + vuRight * 0.35f).coerceIn(0.6f, 1.3f)
                sampleL = ((mono + sideComp * 0.55f) * leftScale).coerceIn(-1f, 1f)
                sampleR = ((mono - sideComp * 0.55f) * rightScale).coerceIn(-1f, 1f)
            } else {
                val amp = if (isPlaying) 0.14f else 0.075f
                sampleL = (sin(t * 2f * PI.toFloat() * 2f + elapsedSec * 2.4f) * amp +
                    sin(t * 2f * PI.toFloat() * 5f - elapsedSec * 1.6f) * amp * 0.35f)
                sampleR = (cos(t * 2f * PI.toFloat() * 2f + elapsedSec * 2.15f) * amp +
                    sin(t * 2f * PI.toFloat() * 3f + elapsedSec * 1.9f) * amp * 0.30f)
            }
            smoothedWaveL[i] += (sampleL - smoothedWaveL[i]) * (1f - exp(-dt * 26f))
            smoothedWaveR[i] += (sampleR - smoothedWaveR[i]) * (1f - exp(-dt * 26f))
            corrNum += smoothedWaveL[i] * smoothedWaveR[i]
            corrDenL += smoothedWaveL[i] * smoothedWaveL[i]
            corrDenR += smoothedWaveR[i] * smoothedWaveR[i]
        }

        val instantCorr = (corrNum / sqrt(corrDenL * corrDenR)).coerceIn(-1f, 1f)
        phaseCorrelation += (instantCorr - phaseCorrelation) * (1f - exp(-dt * 7f))

        // Push 4 fresh stereo points per frame into Lissajous persistence ring for fluid vector trails
        val stride = WAVE_POINTS / 4
        for (k in 0 until 4) {
            val sIdx = ((k * stride + ((elapsedSec * 45f).toInt() % stride)) % WAVE_POINTS)
            val lVal = smoothedWaveL[sIdx]
            val rVal = smoothedWaveR[sIdx]
            // Classic M/S 45-degree goniometer rotation: X = (L - R) * 0.707, Y = (L + R) * 0.707
            lissajousX[lissajousHead] = ((lVal - rVal) * 0.72f).coerceIn(-1f, 1f)
            lissajousY[lissajousHead] = ((lVal + rVal) * 0.72f).coerceIn(-1f, 1f)
            lissajousHead = (lissajousHead + 1) % LISSAJOUS_TRAIL
        }

        // Update Aurora floating micro-sparks
        val sparkBoost = 1f + overall * 2.4f + beatImpact * 2.8f
        for (s in auroraSparks) {
            s.x += (s.vx + sin(elapsedSec * s.speed + s.phase) * 0.014f) * dt * sparkBoost
            s.y += s.vy * dt * sparkBoost
            s.life += dt * (0.28f + overall * 0.45f)
            if (s.y < -0.04f || s.life > 1f) {
                s.y = 1.02f
                s.x = (s.x + 0.37f) % 1f
                if (s.x < 0f) s.x += 1f
                s.life = 0f
            }
            if (s.x < -0.02f) s.x += 1.04f
            if (s.x > 1.02f) s.x -= 1.04f
        }

        // Update Liquid Mercury orbiting satellite droplets (spring-damper return to liquid sphere)
        for (d in orbDroplets) {
            d.angle = (d.angle + d.angularVel * dt * (0.65f + overall * 1.4f)) % (2f * PI.toFloat())
            val springForce = -d.radialOffset * 18f
            val damping = -d.radialVel * 4.8f
            d.radialVel += (springForce + damping) * dt
            d.radialOffset = (d.radialOffset + d.radialVel * dt).coerceIn(-0.08f, 0.48f)
        }

        // Update Vinyl optical dust motes
        for (m in grooveMotes) {
            m.angle = (m.angle + dt * (18f + overall * 24f) * m.speedMul * motionScale) % 360f
        }

        // Update Beat Shockwave rings
        for (ring in shockRings) {
            if (ring.active) {
                ring.progress += dt * (1.25f + bass * 0.65f)
                if (ring.progress >= 1f) {
                    ring.active = false
                    ring.progress = 0f
                }
            }
        }

        // Throttled HUD state publication (~15fps) so text chips stay smooth & readable without jitter
        hudAccumSec += dt
        if (hudAccumSec >= 0.065f) {
            hudAccumSec = 0f
            val peakRef = max(telemetry.peakLevel, max(vuLeft, vuRight))
            val dbfs = if (peakRef > 0.0008f) {
                (20.0 * log10(peakRef.toDouble())).toFloat().coerceIn(-60f, 0f)
            } else {
                -60f
            }
            hudDbfsValue = dbfs
            hudDbfsText = if (dbfs <= -59.5f) "-60.0" else String.format(Locale.US, "%+.1f", dbfs)
            hudLowEnergy = ((subBass * 0.55f + bass * 0.45f)).coerceIn(0f, 1f)
            hudMidEnergy = mid.coerceIn(0f, 1f)
            hudHighEnergy = treble.coerceIn(0f, 1f)
            hudLeftVu = vuLeft.coerceIn(0f, 1f)
            hudRightVu = vuRight.coerceIn(0f, 1f)
            hudBeatGlow = beatImpact.coerceIn(0f, 1f)
            hudIsClipping = clipHoldTimer > 0f
            hudPhaseCorr = phaseCorrelation
        }

        frameTick++
    }

    private fun asymmetricLerp(
        current: Float,
        target: Float,
        dt: Float,
        attackRate: Float,
        releaseRate: Float
    ): Float {
        val rate = if (target > current) attackRate else releaseRate
        val factor = 1f - exp(-dt * rate)
        return current + (target - current) * factor
    }
}

// =================================================================================================
// SECTION 4: PUBLIC VISUALIZER STAGE CONTAINER, MICRO-HUD & PILL SELECTOR BAR
// =================================================================================================

@Composable
fun BounzeRedesignedVisualizerCanvasStage(
    selectedStyle: BounzeStudioVisualizerStyle,
    onSelectStyle: (BounzeStudioVisualizerStyle) -> Unit,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    bpm: Int,
    trackTitle: String,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    val scheme = remember(tokens.palette) {
        StudioContrastGuard.buildStudioScheme(tokens.palette)
    }

    val physics = remember { BounzeVisualizerPhysicsState() }

    // Interactive studio controls local to stage
    var sensitivityIndex by remember { mutableIntStateOf(1) } // 0 = 0.80x, 1 = 1.00x, 2 = 1.30x
    val sensitivityValues = remember { floatArrayOf(0.80f, 1.00f, 1.30f) }
    val sensitivityLabels = remember { arrayOf("LO", "1X", "HI") }
    var showReticleGrid by remember { mutableStateOf(true) }

    // Keep latest inputs referenced without restarting the 60fps withFrameNanos loop
    val latestTelemetry by rememberUpdatedState(telemetry)
    val latestIsPlaying by rememberUpdatedState(isPlaying)
    val latestBpm by rememberUpdatedState(bpm)
    val latestSensitivity by rememberUpdatedState(sensitivityValues[sensitivityIndex])
    val latestStyle by rememberUpdatedState(selectedStyle)
    val latestOnSelectStyle by rememberUpdatedState(onSelectStyle)

    // Smooth transition pulse when switching between visualizer engines
    var transitionPulse by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(selectedStyle) {
        transitionPulse = 1f
        physics.hudInspectedBand = -1
        physics.triggerShockRing(0.75f, 0.5f, 0.5f)
    }
    val transitionGlow by animateFloatAsState(
        targetValue = if (transitionPulse > 0.5f) 1f else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        finishedListener = { transitionPulse = 0f },
        label = "visualizerStyleTransition"
    )
    LaunchedEffect(transitionPulse) {
        if (transitionPulse > 0.5f) {
            delay(90)
            transitionPulse = 0f
        }
    }

    // Dedicated 60-120fps physics clock using Compose Choreographer withFrameNanos
    LaunchedEffect(physics) {
        var lastFrameNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                val dt = if (lastFrameNanos == 0L) {
                    1f / 60f
                } else {
                    ((frameNanos - lastFrameNanos) / 1_000_000_000.0).toFloat()
                }
                lastFrameNanos = frameNanos
                physics.step(
                    dtRaw = dt,
                    telemetry = latestTelemetry,
                    isPlaying = latestIsPlaying,
                    bpm = latestBpm,
                    sensitivityMul = latestSensitivity
                )
            }
        }
    }

    val outerRadius = tokens.cardRadius.coerceIn(16.dp, 26.dp)
    val safeBpm = bpm.coerceIn(58, 210)
    val displayTitle = trackTitle.ifBlank { "Studio Signal Monitor" }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (tokens.palette.isDark) 10.dp else 6.dp,
                shape = RoundedCornerShape(outerRadius),
                ambientColor = tokens.shadowColor.copy(alpha = 0.28f),
                spotColor = tokens.shadowColor.copy(alpha = 0.35f)
            )
            .clip(RoundedCornerShape(outerRadius))
            .background(scheme.chassisSurface)
            .border(
                width = 1.25.dp,
                color = scheme.chassisBorder,
                shape = RoundedCornerShape(outerRadius)
            )
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. TOP ARCHITECTURAL STUDIO HEADER
        VisualizerStageHeaderBar(
            trackTitle = displayTitle,
            selectedStyle = selectedStyle,
            isPlaying = isPlaying,
            isClipping = physics.hudIsClipping,
            sensitivityLabel = sensitivityLabels[sensitivityIndex],
            showGrid = showReticleGrid,
            scheme = scheme,
            onCycleSensitivity = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                sensitivityIndex = (sensitivityIndex + 1) % sensitivityValues.size
            },
            onToggleGrid = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                showReticleGrid = !showReticleGrid
            }
        )

        // 2. PRIMARY 60FPS INTERACTIVE OPTICAL CANVAS VIEWPORT
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.42f)
                .defaultMinSize(minHeight = 216.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            scheme.opticalChamberBgTop,
                            scheme.opticalChamberBgMid,
                            scheme.opticalChamberBgBottom
                        )
                    )
                )
                .border(
                    width = 1.2.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.16f),
                            scheme.opticalChamberRim.copy(alpha = 0.72f),
                            Color.Black.copy(alpha = 0.55f)
                        )
                    ),
                    shape = RoundedCornerShape(18.dp)
                )
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { tapOffset ->
                            val nx = (tapOffset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val ny = (tapOffset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                            physics.touchNormX = nx
                            physics.touchNormY = ny
                            physics.touchEnergy = 1f
                            physics.triggerShockRing(0.88f, nx, ny)
                            if (latestStyle == BounzeStudioVisualizerStyle.ANALOG_LED_32) {
                                val band = (((nx - 0.08f) / 0.76f) * 32f).toInt().coerceIn(0, 31)
                                physics.hudInspectedBand = if (physics.hudInspectedBand == band) -1 else band
                            }
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        onDoubleTap = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            latestOnSelectStyle(latestStyle.nextStyle())
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { startOffset ->
                            val nx = (startOffset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val ny = (startOffset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                            physics.touchActive = true
                            physics.touchNormX = nx
                            physics.touchNormY = ny
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        onDragEnd = {
                            physics.touchActive = false
                        },
                        onDragCancel = {
                            physics.touchActive = false
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val nx = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val ny = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                            physics.touchNormX = nx
                            physics.touchNormY = ny
                            physics.touchDragDeltaX = (dragAmount.x / size.width.coerceAtLeast(1))
                            physics.touchDragDeltaY = (dragAmount.y / size.height.coerceAtLeast(1))
                            if (latestStyle == BounzeStudioVisualizerStyle.VINYL_GROOVE_PULSE) {
                                physics.vinylVelocityBoost = (physics.vinylVelocityBoost + dragAmount.x * 1.4f)
                                    .coerceIn(-420f, 420f)
                            } else if (latestStyle == BounzeStudioVisualizerStyle.ANALOG_LED_32) {
                                val band = (((nx - 0.08f) / 0.76f) * 32f).toInt().coerceIn(0, 31)
                                physics.hudInspectedBand = band
                            }
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Bind Canvas invalidation cleanly to the 60fps choreographer frame counter
                val tick = physics.frameTick
                if (tick < 0L || size.width < 2f || size.height < 2f) return@Canvas

                clipRect {
                    when (selectedStyle) {
                        BounzeStudioVisualizerStyle.AURORA_RIBBON -> {
                            drawAuroraRibbonVisualizer(
                                state = physics,
                                scheme = scheme,
                                showGrid = showReticleGrid
                            )
                        }

                        BounzeStudioVisualizerStyle.LIQUID_MERCURY -> {
                            drawLiquidMercuryVisualizer(
                                state = physics,
                                scheme = scheme,
                                showGrid = showReticleGrid
                            )
                        }

                        BounzeStudioVisualizerStyle.ANALOG_LED_32 -> {
                            drawAnalogLed32Visualizer(
                                state = physics,
                                scheme = scheme,
                                showGrid = showReticleGrid
                            )
                        }

                        BounzeStudioVisualizerStyle.HARMONIC_MANDALA -> {
                            drawHarmonicMandalaVisualizer(
                                state = physics,
                                scheme = scheme,
                                showGrid = showReticleGrid
                            )
                        }

                        BounzeStudioVisualizerStyle.DUAL_SCOPE_XY -> {
                            drawDualScopeXyVisualizer(
                                state = physics,
                                scheme = scheme,
                                showGrid = showReticleGrid
                            )
                        }

                        BounzeStudioVisualizerStyle.VINYL_GROOVE_PULSE -> {
                            drawVinylGroovePulseVisualizer(
                                state = physics,
                                scheme = scheme,
                                showGrid = showReticleGrid
                            )
                        }
                    }

                    // Shared optical finishing pass: subtle corner brackets + transition shimmer + vignette
                    drawOpticalStageFinishing(
                        state = physics,
                        scheme = scheme,
                        transitionGlow = transitionGlow,
                        showReticle = showReticleGrid
                    )
                }
            }

            // Subtle floating style callout chip in top-left of viewport (always high-contrast on dark chamber)
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xB80B0F17))
                    .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(
                            if (isPlaying) scheme.emeraldLed else scheme.amberLed.copy(alpha = 0.7f)
                        )
                )
                Text(
                    text = selectedStyle.shortCode,
                    fontFamily = tokens.monoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp,
                    color = scheme.hudInk
                )
                Text(
                    text = "·",
                    fontFamily = tokens.monoFont,
                    fontSize = 10.sp,
                    color = scheme.hudInkMuted
                )
                Text(
                    text = if (selectedStyle == BounzeStudioVisualizerStyle.ANALOG_LED_32 && physics.hudInspectedBand >= 0) {
                        formatBandFrequencyLabel(physics.hudInspectedBand)
                    } else {
                        selectedStyle.telemetryHint
                    },
                    fontFamily = tokens.bodyFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = scheme.hudInkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }

            // Subtle interactive hint in bottom-right corner
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(9.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0x990A0D14))
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Text(
                    text = if (isPlaying) "60FPS · 2X TAP NEXT" else "STANDBY",
                    fontFamily = tokens.monoFont,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.7.sp,
                    color = scheme.hudInkMuted.copy(alpha = 0.85f)
                )
            }
        }

        // 3. LIVE dBFS / BPM / ENERGY MICRO-HUD STRIP
        VisualizerMicroTelemetryHud(
            dbfsText = physics.hudDbfsText,
            dbfsValue = physics.hudDbfsValue,
            bpm = safeBpm,
            isPlaying = isPlaying,
            isClipping = physics.hudIsClipping,
            lowEnergy = physics.hudLowEnergy,
            midEnergy = physics.hudMidEnergy,
            highEnergy = physics.hudHighEnergy,
            leftVu = physics.hudLeftVu,
            rightVu = physics.hudRightVu,
            beatGlow = physics.hudBeatGlow,
            phaseCorr = physics.hudPhaseCorr,
            showPhaseBadge = selectedStyle == BounzeStudioVisualizerStyle.DUAL_SCOPE_XY,
            scheme = scheme
        )

        // 4. CLEAN BOTTOM PILL SELECTOR BAR
        VisualizerStylePillSelectorBar(
            selectedStyle = selectedStyle,
            onSelectStyle = { style ->
                if (style != selectedStyle) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectStyle(style)
                }
            },
            scheme = scheme
        )
    }
}

@Composable
private fun VisualizerStageHeaderBar(
    trackTitle: String,
    selectedStyle: BounzeStudioVisualizerStyle,
    isPlaying: Boolean,
    isClipping: Boolean,
    sensitivityLabel: String,
    showGrid: Boolean,
    scheme: BounzeStudioColorScheme,
    onCycleSensitivity: () -> Unit,
    onToggleGrid: () -> Unit
) {
    val tokens = LocalOrngTokens.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Active visualizer icon badge
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(scheme.accentPrimary)
                .border(1.dp, scheme.chassisBorder.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = selectedStyle.iconVector,
                contentDescription = selectedStyle.label,
                tint = scheme.onAccentPrimary,
                modifier = Modifier.size(18.dp)
            )
        }

        // Title & active engine subtitle
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = trackTitle,
                fontFamily = tokens.displayFont,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.chassisInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = selectedStyle.label.uppercase(Locale.US),
                    fontFamily = tokens.monoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = scheme.chassisInkMuted,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                if (isClipping) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(scheme.crimsonLed)
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "CLIP",
                            fontFamily = tokens.monoFont,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                } else {
                    Text(
                        text = if (isPlaying) "LIVE BUS" else "IDLE",
                        fontFamily = tokens.monoFont,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isPlaying) {
                            StudioContrastGuard.ensureReadableInk(
                                Color(0xFF0E9F6E),
                                scheme.chassisSurface,
                                3.8f
                            )
                        } else {
                            scheme.chassisInkMuted
                        }
                    )
                }
            }
        }

        // Gain sensitivity hardware toggle chip
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(9.dp))
                .background(scheme.chassisSurfaceElevated)
                .border(1.dp, scheme.chassisBorder.copy(alpha = 0.55f), RoundedCornerShape(9.dp))
                .clickable(onClick = onCycleSensitivity)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = "Visualizer Gain",
                tint = scheme.chassisInk,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = sensitivityLabel,
                fontFamily = tokens.monoFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.chassisInk
            )
        }

        // Optical graticule / reticle overlay toggle
        val gridBg = if (showGrid) scheme.accentPrimary else scheme.chassisSurfaceElevated
        val gridTint = if (showGrid) scheme.onAccentPrimary else scheme.chassisInk
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(gridBg)
                .border(1.dp, scheme.chassisBorder.copy(alpha = 0.5f), RoundedCornerShape(9.dp))
                .clickable(onClick = onToggleGrid),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.GridView,
                contentDescription = "Toggle Studio Grid",
                tint = gridTint,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun VisualizerMicroTelemetryHud(
    dbfsText: String,
    dbfsValue: Float,
    bpm: Int,
    isPlaying: Boolean,
    isClipping: Boolean,
    lowEnergy: Float,
    midEnergy: Float,
    highEnergy: Float,
    leftVu: Float,
    rightVu: Float,
    beatGlow: Float,
    phaseCorr: Float,
    showPhaseBadge: Boolean,
    scheme: BounzeStudioColorScheme
) {
    val tokens = LocalOrngTokens.current

    val dbfsColor = when {
        isClipping || dbfsValue > -2.5f -> scheme.crimsonLed
        dbfsValue > -9.0f -> scheme.amberLed
        else -> scheme.emeraldLed
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(scheme.hudSurface)
            .border(1.dp, scheme.hudBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // dBFS Peak Readout
        Column(
            modifier = Modifier.width(68.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = "PEAK dBFS",
                fontFamily = tokens.monoFont,
                fontSize = 8.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp,
                color = scheme.hudInkMuted,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = dbfsText,
                fontFamily = tokens.monoFont,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = dbfsColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Hairline separator
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(22.dp)
                .background(scheme.hudBorder)
        )

        // BPM Sync Indicator with live beat LED
        Column(
            modifier = Modifier.width(54.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(
                            if (isPlaying) {
                                lerp(scheme.hudInkMuted.copy(alpha = 0.45f), scheme.cyanPhosphor, beatGlow)
                            } else {
                                scheme.hudInkMuted.copy(alpha = 0.35f)
                            }
                        )
                )
                Text(
                    text = "BPM",
                    fontFamily = tokens.monoFont,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp,
                    color = scheme.hudInkMuted,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "$bpm",
                fontFamily = tokens.monoFont,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.hudInk,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Hairline separator
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(22.dp)
                .background(scheme.hudBorder)
        )

        // 3-Band Live Energy Mini-Meters (LOW / MID / HIGH)
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MicroEnergyBandBar(
                label = "LOW",
                level = lowEnergy,
                barColor = scheme.roseHarmonic,
                scheme = scheme,
                modifier = Modifier.weight(1f)
            )
            MicroEnergyBandBar(
                label = "MID",
                level = midEnergy,
                barColor = scheme.cyanPhosphor,
                scheme = scheme,
                modifier = Modifier.weight(1f)
            )
            MicroEnergyBandBar(
                label = "HI",
                level = highEnergy,
                barColor = scheme.emeraldLed,
                scheme = scheme,
                modifier = Modifier.weight(1f)
            )
        }

        // Right-side Stereo L/R Mini VU or Phase Correlation badge
        if (showPhaseBadge) {
            val phaseColor = when {
                phaseCorr >= 0.25f -> scheme.emeraldLed
                phaseCorr >= -0.15f -> scheme.amberLed
                else -> scheme.crimsonLed
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = "PHASE",
                    fontFamily = tokens.monoFont,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.hudInkMuted
                )
                Text(
                    text = String.format(Locale.US, "%+.2f", phaseCorr),
                    fontFamily = tokens.monoFont,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = phaseColor
                )
            }
        } else {
            Column(
                modifier = Modifier.width(44.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                MicroStereoRailRow("L", leftVu, scheme)
                MicroStereoRailRow("R", rightVu, scheme)
            }
        }
    }
}

@Composable
private fun MicroEnergyBandBar(
    label: String,
    level: Float,
    barColor: Color,
    scheme: BounzeStudioColorScheme,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val clamped = level.coerceIn(0f, 1f)
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontFamily = tokens.monoFont,
                fontSize = 8.sp,
                fontWeight = FontWeight.SemiBold,
                color = scheme.hudInkMuted
            )
            Text(
                text = "${(clamped * 100f).roundToInt()}",
                fontFamily = tokens.monoFont,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.hudInk
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xFF1D2534))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped.coerceAtLeast(0.04f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(barColor.copy(alpha = 0.72f), barColor)
                        )
                    )
            )
        }
    }
}

@Composable
private fun MicroStereoRailRow(
    channel: String,
    level: Float,
    scheme: BounzeStudioColorScheme
) {
    val tokens = LocalOrngTokens.current
    val clamped = level.coerceIn(0f, 1f)
    val railColor = when {
        clamped > 0.86f -> scheme.crimsonLed
        clamped > 0.65f -> scheme.amberLed
        else -> scheme.emeraldLed
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = channel,
            fontFamily = tokens.monoFont,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            color = scheme.hudInkMuted
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0xFF1D2534))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped.coerceAtLeast(0.05f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(2.dp))
                    .background(railColor)
            )
        }
    }
}

@Composable
private fun VisualizerStylePillSelectorBar(
    selectedStyle: BounzeStudioVisualizerStyle,
    onSelectStyle: (BounzeStudioVisualizerStyle) -> Unit,
    scheme: BounzeStudioColorScheme
) {
    val tokens = LocalOrngTokens.current
    val scrollState = rememberScrollState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BounzeStudioVisualizerStyle.entries.forEach { style ->
            val isSelected = style == selectedStyle
            val containerColor by animateColorAsState(
                targetValue = if (isSelected) scheme.accentPrimary else scheme.chassisSurfaceElevated,
                animationSpec = tween(durationMillis = 200),
                label = "pillBg_${style.id}"
            )
            val contentColor by animateColorAsState(
                targetValue = if (isSelected) scheme.onAccentPrimary else scheme.chassisInk,
                animationSpec = tween(durationMillis = 200),
                label = "pillInk_${style.id}"
            )
            val borderColor by animateColorAsState(
                targetValue = if (isSelected) scheme.accentPrimary else scheme.chassisBorder.copy(alpha = 0.55f),
                animationSpec = tween(durationMillis = 200),
                label = "pillBorder_${style.id}"
            )

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(containerColor)
                    .border(
                        width = if (isSelected) 1.4.dp else 1.dp,
                        color = borderColor,
                        shape = RoundedCornerShape(999.dp)
                    )
                    .clickable(
                        role = Role.Tab,
                        onClick = { onSelectStyle(style) }
                    )
                    .padding(horizontal = 12.dp, vertical = 7.5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = style.iconVector,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = style.label,
                    fontFamily = tokens.bodyFont,
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = contentColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun formatBandFrequencyLabel(bandIndex: Int): String {
    val freqHz = 28.0 * (16000.0 / 28.0).pow(bandIndex.coerceIn(0, 31) / 31.0)
    return if (freqHz >= 1000.0) {
        String.format(Locale.US, "BAND %02d · %.1fkHz", bandIndex + 1, freqHz / 1000.0)
    } else {
        String.format(Locale.US, "BAND %02d · %dHz", bandIndex + 1, freqHz.roundToInt())
    }
}

// =================================================================================================
// SECTION 5: VISUALIZER 1 — AURORA_RIBBON (LAYERED SILK HARMONIC WAVES & FLOATING MICRO-SPARKS)
// =================================================================================================

private fun DrawScope.drawAuroraRibbonVisualizer(
    state: BounzeVisualizerPhysicsState,
    scheme: BounzeStudioColorScheme,
    showGrid: Boolean
) {
    val w = size.width
    val h = size.height
    val horizonY = h * 0.78f
    val t = state.elapsedSec

    // 1. Atmospheric twilight sky dome + subtle aurora ambient bloom
    drawRect(
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to Color(0xFF040710),
                0.38f to Color(0xFF081022),
                0.76f to Color(0xFF0B162C),
                1.00f to Color(0xFF04070D)
            )
        ),
        size = size
    )

    // Reactive atmospheric zenith glow pulsing gently to sub-bass & beat impact
    val zenithGlowAlpha = (0.14f + state.subBass * 0.24f + state.beatImpact * 0.16f).coerceIn(0f, 0.55f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                scheme.violetAurora.copy(alpha = zenithGlowAlpha),
                scheme.cyanPhosphor.copy(alpha = zenithGlowAlpha * 0.45f),
                Color.Transparent
            ),
            center = Offset(w * (0.48f + sin(t * 0.25f) * 0.12f), h * 0.28f),
            radius = max(w, h) * 0.72f
        ),
        radius = max(w, h) * 0.72f,
        center = Offset(w * (0.48f + sin(t * 0.25f) * 0.12f), h * 0.28f),
        blendMode = BlendMode.Screen
    )

    // 2. Subtle atmospheric grid / harmonic meridian ticks when enabled
    if (showGrid) {
        val gridColor = Color(0xFF56709C).copy(alpha = 0.11f)
        for (i in 1..3) {
            val gy = horizonY * (i / 4f)
            drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
        }
        val cols = 8
        for (c in 1 until cols) {
            val gx = w * (c.toFloat() / cols)
            drawLine(gridColor.copy(alpha = 0.08f), Offset(gx, 0f), Offset(gx, horizonY), strokeWidth = 1f)
        }
    }

    // 3. Five depth-sorted translucent silk harmonic ribbon sheets
    // Each ribbon integrates distinct frequency ranges + harmonic interference + interactive touch lift
    val ribbonCount = 5
    val segments = 44
    val touchPx = state.touchNormX * w
    val touchPy = state.touchNormY * h

    for (layer in 0 until ribbonCount) {
        val depthNorm = layer.toFloat() / (ribbonCount - 1).toFloat() // 0 = farthest back, 1 = foreground
        val bandEnergy = when (layer) {
            0 -> state.subBass * 0.9f + state.bass * 0.3f
            1 -> state.bass * 0.85f + state.mid * 0.25f
            2 -> state.mid * 0.9f + state.vocal * 0.35f
            3 -> state.vocal * 0.8f + state.treble * 0.4f
            else -> state.treble * 0.95f + state.beatImpact * 0.35f
        }.coerceIn(0f, 1.15f)

        val baseY = h * (0.44f + depthNorm * 0.24f)
        val curtainHeight = h * (0.36f - depthNorm * 0.07f + bandEnergy * 0.16f)
        val phaseSpeed = 0.55f + layer * 0.28f
        val spatialFreq = 1.65f + layer * 0.58f
        val binOffset = layer * 5

        val primaryColor = when (layer) {
            0 -> Color(0xFF4F46E5) // Deep Indigo silk
            1 -> scheme.violetAurora
            2 -> scheme.cyanPhosphor
            3 -> scheme.emeraldLed
            else -> scheme.roseHarmonic
        }
        val secondaryColor = when (layer) {
            0 -> scheme.violetAurora
            1 -> scheme.cyanPhosphor
            2 -> scheme.emeraldLed
            3 -> scheme.cyanPhosphor
            else -> Color(0xFFFFD166)
        }

        val strokePath = state.pathPrimary
        val fillPath = state.pathFill
        strokePath.reset()
        fillPath.reset()

        var prevX = 0f
        var prevY = baseY

        for (s in 0..segments) {
            val u = s.toFloat() / segments.toFloat()
            val x = u * w
            val binIdx = ((u * 18f + binOffset).toInt()).coerceIn(0, BounzeVisualizerPhysicsState.FFT_BANDS - 1)
            val binVal = state.smoothedFft[binIdx]
            val env = sin(u * PI.toFloat()).coerceAtLeast(0f).pow(0.65f)

            val waveA = sin(u * spatialFreq * 2f * PI.toFloat() + t * phaseSpeed + layer * 1.1f)
            val waveB = cos(u * (spatialFreq * 1.85f) * 2f * PI.toFloat() - t * (phaseSpeed * 0.72f) + layer * 0.7f)
            val harmonicLift = (waveA * 0.62f + waveB * 0.38f) * (16f + bandEnergy * h * 0.14f)
            val spectralCrest = -binVal * env * h * (0.15f + (1f - depthNorm) * 0.08f)

            // Interactive magnetic silk lift near touch point
            val dxTouch = (x - touchPx) / (w * 0.24f)
            val touchInfluence = exp(-(dxTouch * dxTouch)) * state.touchEnergy
            val touchPull = (touchPy - baseY) * 0.32f * touchInfluence

            val y = (baseY + harmonicLift * env + spectralCrest + touchPull).coerceIn(h * 0.09f, horizonY - 6f)

            if (s == 0) {
                strokePath.moveTo(x, y)
                fillPath.moveTo(x, horizonY)
                fillPath.lineTo(x, y)
            } else {
                val midX = (prevX + x) * 0.5f
                strokePath.cubicTo(midX, prevY, midX, y, x, y)
                fillPath.cubicTo(midX, prevY, midX, y, x, y)
            }
            prevX = x
            prevY = y
        }

        // Complete vertical silk curtain polygon extending upward into luminous aurora fade
        fillPath.lineTo(w, horizonY)
        fillPath.close()

        val curtainAlpha = (0.16f + bandEnergy * 0.18f + (1f - depthNorm) * 0.08f).coerceIn(0.10f, 0.42f)
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    primaryColor.copy(alpha = curtainAlpha),
                    secondaryColor.copy(alpha = curtainAlpha * 0.52f),
                    Color.Transparent
                ),
                startY = (baseY - curtainHeight).coerceIn(0f, (horizonY - 2f).coerceAtLeast(1f)),
                endY = horizonY
            ),
            blendMode = BlendMode.Screen
        )

        // Additive volumetric ribbon glow pass (wide soft halo)
        drawPath(
            path = strokePath,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    primaryColor.copy(alpha = 0.06f),
                    primaryColor.copy(alpha = 0.30f + bandEnergy * 0.25f),
                    secondaryColor.copy(alpha = 0.36f + bandEnergy * 0.25f),
                    primaryColor.copy(alpha = 0.08f)
                )
            ),
            style = Stroke(
                width = 9.5f + depthNorm * 5f + state.beatImpact * 4f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            ),
            blendMode = BlendMode.Plus
        )

        // Crisp luminous silk filament crest
        drawPath(
            path = strokePath,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    primaryColor.copy(alpha = 0.22f),
                    lerp(primaryColor, Color.White, 0.45f).copy(alpha = 0.78f + depthNorm * 0.18f),
                    lerp(secondaryColor, Color.White, 0.52f).copy(alpha = 0.85f),
                    secondaryColor.copy(alpha = 0.22f)
                )
            ),
            style = Stroke(
                width = 1.6f + depthNorm * 1.15f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            ),
            blendMode = BlendMode.Screen
        )
    }

    // 4. Mirror-lake horizon reflection plane along bottom 22% of the optical stage
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                scheme.cyanPhosphor.copy(alpha = 0.14f + state.overall * 0.15f),
                scheme.violetAurora.copy(alpha = 0.09f + state.bass * 0.12f),
                Color(0xFF03050A)
            ),
            startY = horizonY,
            endY = h
        ),
        topLeft = Offset(0f, horizonY),
        size = Size(w, h - horizonY)
    )

    // Luminous horizon baseline with beat shimmer ripples
    drawLine(
        brush = Brush.horizontalGradient(
            listOf(
                Color.Transparent,
                scheme.cyanPhosphor.copy(alpha = 0.45f + state.beatImpact * 0.35f),
                Color.White.copy(alpha = 0.60f),
                scheme.violetAurora.copy(alpha = 0.45f),
                Color.Transparent
            )
        ),
        start = Offset(0f, horizonY),
        end = Offset(w, horizonY),
        strokeWidth = 1.4f
    )

    // Shimmering water reflection scanlines beneath horizon
    val rippleRows = 7
    for (r in 0 until rippleRows) {
        val frac = (r + 1f) / (rippleRows + 1f)
        val ry = horizonY + (h - horizonY) * frac
        val drift = sin(t * 2.2f + r * 1.3f) * w * 0.08f
        val span = w * (0.62f - frac * 0.34f + state.overall * 0.18f)
        val startX = (w - span) * 0.5f + drift
        drawLine(
            brush = Brush.horizontalGradient(
                listOf(
                    Color.Transparent,
                    scheme.cyanPhosphor.copy(alpha = (1f - frac) * (0.18f + state.mid * 0.22f)),
                    scheme.emeraldLed.copy(alpha = (1f - frac) * (0.14f + state.treble * 0.20f)),
                    Color.Transparent
                ),
                startX = startX,
                endX = startX + span
            ),
            start = Offset(startX, ry),
            end = Offset(startX + span, ry),
            strokeWidth = 1.2f
        )
    }

    // 5. Floating luminous micro-sparks rising through the aurora currents
    for (spark in state.auroraSparks) {
        val sx = spark.x * w
        val sy = spark.y * horizonY
        val twinkle = 0.45f + 0.55f * sin(t * (3.2f + spark.speed) + spark.phase)
        val fadeEdge = sin(spark.life.coerceIn(0f, 1f) * PI.toFloat()).coerceIn(0f, 1f)
        val alpha = (twinkle * fadeEdge * (0.55f + state.treble * 0.45f + state.beatImpact * 0.35f)).coerceIn(0f, 1f)
        if (alpha <= 0.03f) continue

        val sparkTint = when (spark.tintIndex) {
            0 -> scheme.cyanPhosphor
            1 -> scheme.emeraldLed
            2 -> scheme.roseHarmonic
            else -> Color(0xFFFDE68A)
        }
        val r = spark.radius * (0.85f + state.beatImpact * 0.65f)
        // Soft spark halo
        drawCircle(
            color = sparkTint.copy(alpha = alpha * 0.34f),
            radius = r * 3.4f,
            center = Offset(sx, sy),
            blendMode = BlendMode.Plus
        )
        // Crisp hot spark core
        drawCircle(
            color = lerp(sparkTint, Color.White, 0.65f).copy(alpha = alpha),
            radius = r,
            center = Offset(sx, sy),
            blendMode = BlendMode.Screen
        )
    }

    // 6. Expanding shockwave rings on strong beat or tap interaction
    drawBeatShockRings(state, scheme.cyanPhosphor, scheme.violetAurora)
}

// =================================================================================================
// SECTION 6: VISUALIZER 2 — LIQUID_MERCURY (MORPHING POLAR-SPLINE CHROME SPHERE + FRESNEL RIM)
// =================================================================================================

private fun DrawScope.drawLiquidMercuryVisualizer(
    state: BounzeVisualizerPhysicsState,
    scheme: BounzeStudioColorScheme,
    showGrid: Boolean
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val cy = h * 0.5f
    val minDim = min(w, h)
    val t = state.elapsedSec

    // 1. Studio darkroom cyclorama backdrop with circular softbox ambient reflection
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF151C2B),
                Color(0xFF0A0E17),
                Color(0xFF05070B)
            ),
            center = Offset(cx, cy * 0.92f),
            radius = max(w, h) * 0.76f
        ),
        size = size
    )

    // Optional studio optical coordinate ring & crosshairs
    if (showGrid) {
        val reticleColor = Color(0xFF8EA4C8).copy(alpha = 0.14f)
        drawCircle(reticleColor, radius = minDim * 0.39f, center = Offset(cx, cy), style = Stroke(1f))
        drawCircle(
            color = reticleColor.copy(alpha = 0.10f),
            radius = minDim * 0.45f,
            center = Offset(cx, cy),
            style = Stroke(1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 8f), t * 14f))
        )
        drawLine(reticleColor.copy(alpha = 0.09f), Offset(cx - minDim * 0.47f, cy), Offset(cx + minDim * 0.47f, cy), 1f)
        drawLine(reticleColor.copy(alpha = 0.09f), Offset(cx, cy - minDim * 0.47f), Offset(cx, cy + minDim * 0.47f), 1f)
    }

    // 2. Chromatic ambient aura behind the mercury sphere pulsing to bass & vocals
    val baseRadius = minDim * (0.245f + state.subBass * 0.045f + state.beatImpact * 0.032f)
    val auraRadius = baseRadius * (1.82f + state.bass * 0.35f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                scheme.cyanPhosphor.copy(alpha = 0.22f + state.vocal * 0.20f),
                scheme.violetAurora.copy(alpha = 0.15f + state.bass * 0.16f),
                Color.Transparent
            ),
            center = Offset(cx, cy),
            radius = auraRadius
        ),
        radius = auraRadius,
        center = Offset(cx, cy),
        blendMode = BlendMode.Screen
    )

    // 3. Compute 72-point organic polar-Fourier closed spline for morphing liquid chrome
    val pointsCount = 72
    val touchAngle = atan2((state.touchNormY * h) - cy, (state.touchNormX * w) - cx)
    val touchDistNorm = (hypot((state.touchNormX * w) - cx, (state.touchNormY * h) - cy) / (minDim * 0.5f))
        .coerceIn(0f, 1.5f)

    val outerPath = state.pathPrimary
    val innerCausticA = state.pathSecondary
    val innerCausticB = state.pathTertiary
    outerPath.reset()
    innerCausticA.reset()
    innerCausticB.reset()

    var firstX = 0f; var firstY = 0f
    var prevX = 0f; var prevY = 0f
    var caFirstX = 0f; var caFirstY = 0f
    var caPrevX = 0f; var caPrevY = 0f
    var cbFirstX = 0f; var cbFirstY = 0f
    var cbPrevX = 0f; var cbPrevY = 0f

    val bassDeform = 0.06f + state.bass * 0.18f + state.subBass * 0.12f
    val vocalRipple = 0.025f + state.vocal * 0.11f + state.mid * 0.07f
    val trebleMicro = 0.01f + state.treble * 0.055f

    for (i in 0..pointsCount) {
        val idx = i % pointsCount
        val theta = (idx.toFloat() / pointsCount) * (2f * PI.toFloat())

        // Symmetrical FFT sampling around the sphere circumference
        val fftMirror = if (idx < pointsCount / 2) {
            (idx.toFloat() / (pointsCount / 2)) * 31f
        } else {
            ((pointsCount - idx).toFloat() / (pointsCount / 2)) * 31f
        }
        val bin = state.smoothedFft[fftMirror.toInt().coerceIn(0, 31)]

        val lobe2 = cos(2f * theta + t * 1.45f) * bassDeform * 0.55f
        val lobe3 = sin(3f * theta - t * 1.95f) * bassDeform * 0.48f
        val lobe5 = cos(5f * theta + t * 2.65f) * vocalRipple * 0.72f
        val lobe7 = sin(7f * theta - t * 3.40f) * trebleMicro * 0.85f
        val fftBump = bin * 0.135f

        // Magnetic gravity pull toward interactive finger touch
        val dAngle = atan2(sin(theta - touchAngle), cos(theta - touchAngle))
        val touchLobe = exp(-(dAngle * dAngle) * 3.8f) * state.touchEnergy * (0.20f * touchDistNorm.coerceAtMost(1.1f))

        val rNorm = (1f + lobe2 + lobe3 + lobe5 + lobe7 + fftBump + touchLobe).coerceIn(0.68f, 1.48f)
        val r = baseRadius * rNorm

        val x = cx + cos(theta) * r
        val y = cy + sin(theta) * r

        // Shifted internal chrome caustic contours (simulating liquid metal HDRI studio reflections)
        val rCa = r * 0.76f
        val cax = cx - baseRadius * 0.12f + cos(theta + 0.18f) * rCa * (0.94f + 0.06f * sin(3f * theta + t * 1.8f))
        val cay = cy - baseRadius * 0.14f + sin(theta + 0.18f) * rCa * (0.90f + 0.08f * cos(2f * theta - t * 1.5f))

        val rCb = r * 0.52f
        val cbx = cx + baseRadius * 0.10f + cos(theta - 0.25f) * rCb
        val cby = cy + baseRadius * 0.11f + sin(theta - 0.25f) * rCb

        if (i == 0) {
            firstX = x; firstY = y
            outerPath.moveTo(x, y)
            caFirstX = cax; caFirstY = cay
            innerCausticA.moveTo(cax, cay)
            cbFirstX = cbx; cbFirstY = cby
            innerCausticB.moveTo(cbx, cby)
        } else {
            val midX = (prevX + x) * 0.5f
            val midY = (prevY + y) * 0.5f
            outerPath.cubicTo(prevX, prevY, midX, midY, x, y)

            val caMidX = (caPrevX + cax) * 0.5f
            val caMidY = (caPrevY + cay) * 0.5f
            innerCausticA.cubicTo(caPrevX, caPrevY, caMidX, caMidY, cax, cay)

            val cbMidX = (cbPrevX + cbx) * 0.5f
            val cbMidY = (cbPrevY + cby) * 0.5f
            innerCausticB.cubicTo(cbPrevX, cbPrevY, cbMidX, cbMidY, cbx, cby)
        }
        prevX = x; prevY = y
        caPrevX = cax; caPrevY = cay
        cbPrevX = cbx; cbPrevY = cby
    }
    outerPath.cubicTo(prevX, prevY, firstX, firstY, firstX, firstY)
    outerPath.close()
    innerCausticA.close()
    innerCausticB.close()

    // 4. Orbiting liquid chrome micro-droplets with surface-tension liquid tether filaments
    for (d in state.orbDroplets) {
        val orbitR = baseRadius * (d.baseOrbit + d.radialOffset + state.bass * 0.08f)
        val dx = cx + cos(d.angle) * orbitR
        val dy = cy + sin(d.angle) * orbitR
        val dropletRadius = d.size * (0.85f + state.beatImpact * 0.45f)

        // When close to the main sphere, render a glistening liquid surface-tension bridge
        if (d.radialOffset < 0.22f) {
            val anchorX = cx + cos(d.angle) * (baseRadius * 0.94f)
            val anchorY = cy + sin(d.angle) * (baseRadius * 0.94f)
            val bridgeAlpha = ((0.22f - d.radialOffset) / 0.22f * 0.48f).coerceIn(0f, 0.5f)
            drawLine(
                brush = Brush.linearGradient(
                    listOf(
                        scheme.silverChrome.copy(alpha = bridgeAlpha),
                        scheme.cyanPhosphor.copy(alpha = bridgeAlpha * 0.7f)
                    ),
                    start = Offset(anchorX, anchorY),
                    end = Offset(dx, dy)
                ),
                start = Offset(anchorX, anchorY),
                end = Offset(dx, dy),
                strokeWidth = dropletRadius * 0.65f,
                cap = StrokeCap.Round
            )
        }

        // Droplet chrome sphere fill + specular highlight pinpoint
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White,
                    Color(0xFFB8C7DC),
                    Color(0xFF39465D),
                    Color(0xFF141A24)
                ),
                center = Offset(dx - dropletRadius * 0.3f, dy - dropletRadius * 0.3f),
                radius = dropletRadius * 1.45f
            ),
            radius = dropletRadius,
            center = Offset(dx, dy)
        )
        drawCircle(
            color = scheme.cyanPhosphor.copy(alpha = 0.55f),
            radius = dropletRadius,
            center = Offset(dx, dy),
            style = Stroke(width = 0.8f)
        )
    }

    // 5. Photoreal liquid chrome body clipped inside the morphing spline
    // Base metallic gunmetal-to-silver studio reflection gradient
    drawPath(
        path = outerPath,
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to Color(0xFFFCFDFE),
                0.18f to Color(0xFFC9D6E8),
                0.42f to Color(0xFF54637C),
                0.68f to Color(0xFF19202D),
                0.88f to Color(0xFF2F3E58),
                1.00f to Color(0xFF8EA7CC)
            ),
            center = Offset(cx - baseRadius * 0.30f, cy - baseRadius * 0.32f),
            radius = baseRadius * 1.48f
        ),
        style = Fill
    )

    // Internal liquid metal HDRI reflection bands clipped cleanly inside the orb
    clipPath(outerPath) {
        // Upper studio horizon chrome sheen sweep
        drawPath(
            path = innerCausticA,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.62f),
                    scheme.cyanPhosphor.copy(alpha = 0.32f + state.vocal * 0.24f),
                    Color(0xFF0E1420).copy(alpha = 0.45f),
                    scheme.violetAurora.copy(alpha = 0.30f + state.bass * 0.25f)
                ),
                start = Offset(cx - baseRadius, cy - baseRadius),
                end = Offset(cx + baseRadius, cy + baseRadius)
            ),
            blendMode = BlendMode.Screen
        )

        // Lower warm iridescent bounce reflection
        drawPath(
            path = innerCausticB,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    scheme.roseHarmonic.copy(alpha = 0.30f + state.beatImpact * 0.30f),
                    Color(0xFFFFD8A8).copy(alpha = 0.36f)
                ),
                start = Offset(cx - baseRadius * 0.4f, cy - baseRadius * 0.2f),
                end = Offset(cx + baseRadius * 0.9f, cy + baseRadius * 0.9f)
            ),
            blendMode = BlendMode.Screen
        )

        // Studio curved softbox window highlight on top-left shoulder
        val highlightCenter = Offset(
            cx - baseRadius * (0.34f - sin(t * 0.9f) * 0.04f),
            cy - baseRadius * (0.36f - cos(t * 0.7f) * 0.04f)
        )
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.85f),
                    Color.White.copy(alpha = 0.35f),
                    Color.Transparent
                ),
                center = highlightCenter,
                radius = baseRadius * 0.42f
            ),
            topLeft = Offset(highlightCenter.x - baseRadius * 0.36f, highlightCenter.y - baseRadius * 0.24f),
            size = Size(baseRadius * 0.72f, baseRadius * 0.44f),
            blendMode = BlendMode.Screen
        )
    }

    // 6. Specular Fresnel Rim Light (outer atmospheric glow + razor-sharp metallic edge)
    drawPath(
        path = outerPath,
        brush = Brush.sweepGradient(
            colorStops = arrayOf(
                0.00f to scheme.cyanPhosphor.copy(alpha = 0.55f),
                0.22f to Color.White.copy(alpha = 0.82f),
                0.45f to scheme.violetAurora.copy(alpha = 0.55f),
                0.68f to scheme.roseHarmonic.copy(alpha = 0.62f),
                0.86f to scheme.emeraldLed.copy(alpha = 0.45f),
                1.00f to scheme.cyanPhosphor.copy(alpha = 0.55f)
            ),
            center = Offset(cx, cy)
        ),
        style = Stroke(width = 6.5f + state.beatImpact * 4.5f, join = StrokeJoin.Round),
        blendMode = BlendMode.Plus
    )

    drawPath(
        path = outerPath,
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.96f),
                scheme.cyanPhosphor.copy(alpha = 0.85f),
                scheme.violetAurora.copy(alpha = 0.75f),
                Color.White.copy(alpha = 0.88f)
            ),
            start = Offset(cx - baseRadius, cy - baseRadius),
            end = Offset(cx + baseRadius, cy + baseRadius)
        ),
        style = Stroke(width = 2.1f, join = StrokeJoin.Round)
    )

    // 7. Outer polar vocal/energy telemetry ticks
    val tickCount = 36
    val tickBaseR = minDim * 0.405f
    for (k in 0 until tickCount) {
        val ang = (k.toFloat() / tickCount) * 2f * PI.toFloat() + t * 0.14f
        val bin = state.smoothedFft[(k * 31) / tickCount]
        val tickLen = 3.5f + bin * 12f
        val cosA = cos(ang)
        val sinA = sin(ang)
        drawLine(
            color = lerp(Color(0xFF475569), scheme.cyanPhosphor, bin).copy(alpha = 0.25f + bin * 0.60f),
            start = Offset(cx + cosA * tickBaseR, cy + sinA * tickBaseR),
            end = Offset(cx + cosA * (tickBaseR + tickLen), cy + sinA * (tickBaseR + tickLen)),
            strokeWidth = 1.6f,
            cap = StrokeCap.Round
        )
    }

    drawBeatShockRings(state, Color.White, scheme.cyanPhosphor)
}

// =================================================================================================
// SECTION 7: VISUALIZER 3 — ANALOG_LED_32 (32-BAND MASTERING LED RTA + PEAK HOLD + TWIN L/R VU)
// =================================================================================================

private fun DrawScope.drawAnalogLed32Visualizer(
    state: BounzeVisualizerPhysicsState,
    scheme: BounzeStudioColorScheme,
    showGrid: Boolean
) {
    val w = size.width
    val h = size.height

    // 1. Anodized mastering rack face recessed behind studio smoked glass
    drawRect(
        brush = Brush.verticalGradient(
            listOf(
                Color(0xFF0A0D13),
                Color(0xFF0E131D),
                Color(0xFF080A10)
            )
        ),
        size = size
    )

    val padTop = h * 0.17f
    val padBottom = h * 0.13f
    val padLeft = w * 0.085f
    val padRight = w * 0.035f
    val vuBayWidth = w * 0.135f
    val vuGap = w * 0.025f

    val rtaLeft = padLeft
    val rtaRight = w - padRight - vuBayWidth - vuGap
    val rtaWidth = (rtaRight - rtaLeft).coerceAtLeast(60f)
    val rtaTop = padTop
    val rtaBottom = h - padBottom
    val rtaHeight = (rtaBottom - rtaTop).coerceAtLeast(60f)

    // Recessed RTA well frame
    drawRoundRect(
        color = Color(0xFF06080C),
        topLeft = Offset(rtaLeft - 4f, rtaTop - 5f),
        size = Size(rtaWidth + 8f, rtaHeight + 10f),
        cornerRadius = CornerRadius(8f, 8f)
    )
    drawRoundRect(
        color = Color(0xFF232C3D),
        topLeft = Offset(rtaLeft - 4f, rtaTop - 5f),
        size = Size(rtaWidth + 8f, rtaHeight + 10f),
        cornerRadius = CornerRadius(8f, 8f),
        style = Stroke(width = 1.1f)
    )

    // 2. Left dB scale calibration rails (+3, 0, -6, -12, -24, -48 dB ticks) & optional horizontal lines
    val dbTickFractions = floatArrayOf(0.05f, 0.16f, 0.34f, 0.54f, 0.76f, 0.94f)
    for (idx in dbTickFractions.indices) {
        val frac = dbTickFractions[idx]
        val ty = rtaTop + rtaHeight * frac
        val isZeroDb = idx == 1
        val isRedZone = idx == 0

        // Calibrated left-edge dB tick bar
        val tickColor = when {
            isRedZone -> scheme.crimsonLed.copy(alpha = 0.85f)
            isZeroDb -> scheme.amberLed.copy(alpha = 0.90f)
            else -> Color(0xFF7B8CA8).copy(alpha = 0.65f)
        }
        val tickLen = if (isZeroDb || isRedZone) w * 0.036f else w * 0.025f
        drawLine(
            color = tickColor,
            start = Offset(rtaLeft - 8f - tickLen, ty),
            end = Offset(rtaLeft - 8f, ty),
            strokeWidth = if (isZeroDb) 1.8f else 1.2f,
            cap = StrokeCap.Round
        )

        // Small precision dB indicator dot on the far left chassis rail
        drawCircle(
            color = tickColor.copy(alpha = if (isZeroDb || isRedZone) 0.85f else 0.45f),
            radius = if (isZeroDb) 2.2f else 1.5f,
            center = Offset(rtaLeft - 12f - tickLen, ty)
        )

        if (showGrid) {
            drawLine(
                color = if (isZeroDb) {
                    scheme.amberLed.copy(alpha = 0.18f)
                } else {
                    Color(0xFF475569).copy(alpha = 0.13f)
                },
                start = Offset(rtaLeft, ty),
                end = Offset(rtaRight, ty),
                strokeWidth = if (isZeroDb) 1.1f else 0.8f,
                pathEffect = if (isZeroDb) null else PathEffect.dashPathEffect(floatArrayOf(4f, 6f))
            )
        }
    }

    // 3. 32-Band Segmented LED Bar Matrix with Emerald -> Amber -> Crimson Zones & Peak Hold Caps
    val bands = BounzeVisualizerPhysicsState.FFT_BANDS
    val segmentsPerBand = 20
    val colPitch = rtaWidth / bands.toFloat()
    val colGap = (colPitch * 0.24f).coerceIn(1.2f, 3.2f)
    val barW = (colPitch - colGap).coerceAtLeast(2.2f)

    val rowPitch = rtaHeight / segmentsPerBand.toFloat()
    val rowGap = (rowPitch * 0.24f).coerceIn(1.1f, 2.8f)
    val segH = (rowPitch - rowGap).coerceAtLeast(1.8f)
    val segRadius = CornerRadius(min(barW, segH) * 0.30f, min(barW, segH) * 0.30f)

    val inspectedBand = state.hudInspectedBand

    for (band in 0 until bands) {
        val level = state.smoothedFft[band].coerceIn(0f, 1f)
        val peak = state.peakHoldFft[band].coerceIn(level, 1f)
        val litSegments = (level * segmentsPerBand).roundToInt().coerceIn(0, segmentsPerBand)
        val peakSegment = ((peak * segmentsPerBand).roundToInt() - 1).coerceIn(0, segmentsPerBand - 1)
        val bx = rtaLeft + band * colPitch + colGap * 0.5f
        val isInspected = band == inspectedBand

        // Highlight column backdrop when user taps/drags across frequency spectrum
        if (isInspected) {
            drawRect(
                color = scheme.cyanPhosphor.copy(alpha = 0.14f),
                topLeft = Offset(bx - colGap * 0.45f, rtaTop - 2f),
                size = Size(barW + colGap * 0.9f, rtaHeight + 4f)
            )
        }

        for (seg in 0 until segmentsPerBand) {
            val segY = rtaBottom - (seg + 1) * rowPitch + rowGap * 0.5f
            val isLit = seg < litSegments
            val isPeakCap = peak > 0.05f && seg == peakSegment

            val segBaseColor = when {
                seg >= 17 -> scheme.crimsonLed
                seg >= 13 -> scheme.amberLed
                else -> lerp(Color(0xFF0ED383), scheme.emeraldLed, seg / 12f)
            }

            if (isLit) {
                // Soft vertical/radial LED diode bloom behind active segment
                drawRoundRect(
                    color = segBaseColor.copy(alpha = 0.24f),
                    topLeft = Offset(bx - 1.4f, segY - 1.1f),
                    size = Size(barW + 2.8f, segH + 2.2f),
                    cornerRadius = segRadius,
                    blendMode = BlendMode.Plus
                )
                // Illuminated diode body
                drawRoundRect(
                    color = segBaseColor.copy(alpha = if (isInspected) 1f else 0.94f),
                    topLeft = Offset(bx, segY),
                    size = Size(barW, segH),
                    cornerRadius = segRadius
                )
                // Inner bright LED filament specular core
                if (segH >= 2.6f && barW >= 3.2f) {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.34f),
                        topLeft = Offset(bx + barW * 0.18f, segY + segH * 0.22f),
                        size = Size(barW * 0.64f, segH * 0.36f),
                        cornerRadius = CornerRadius(1f, 1f)
                    )
                }
            } else if (isPeakCap) {
                // Floating gravity peak-hold cap with luminous top edge
                val peakColor = lerp(segBaseColor, Color.White, 0.38f)
                drawRoundRect(
                    color = segBaseColor.copy(alpha = 0.42f),
                    topLeft = Offset(bx - 1.5f, segY - 1.2f),
                    size = Size(barW + 3f, segH + 2.4f),
                    cornerRadius = segRadius,
                    blendMode = BlendMode.Plus
                )
                drawRoundRect(
                    color = peakColor,
                    topLeft = Offset(bx, segY),
                    size = Size(barW, segH),
                    cornerRadius = segRadius
                )
            } else {
                // Unlit recessed physical LED housing
                drawRoundRect(
                    color = if (isInspected) Color(0xFF1F2B3D) else Color(0xFF141A24),
                    topLeft = Offset(bx, segY),
                    size = Size(barW, segH),
                    cornerRadius = segRadius
                )
            }
        }

        // Bottom octave ruler notches (every 4th band gets an accent calibration tick)
        val isOctaveMarker = band % 4 == 0 || band == bands - 1
        val notchY = rtaBottom + 7f
        val notchH = if (isOctaveMarker) 7.5f else 3.5f
        drawLine(
            color = if (isInspected) {
                scheme.cyanPhosphor
            } else if (isOctaveMarker) {
                Color(0xFF8FA4C4).copy(alpha = 0.72f)
            } else {
                Color(0xFF475569).copy(alpha = 0.40f)
            },
            start = Offset(bx + barW * 0.5f, notchY),
            end = Offset(bx + barW * 0.5f, notchY + notchH),
            strokeWidth = if (isOctaveMarker) 1.5f else 1f,
            cap = StrokeCap.Round
        )
    }

    // 4. Twin L/R Mastering VU Rail on Right Chassis Bay
    val vuLeftX = rtaRight + vuGap
    drawRoundRect(
        color = Color(0xFF06080C),
        topLeft = Offset(vuLeftX - 3f, rtaTop - 5f),
        size = Size(vuBayWidth + 6f, rtaHeight + 10f),
        cornerRadius = CornerRadius(8f, 8f)
    )
    drawRoundRect(
        color = Color(0xFF283449),
        topLeft = Offset(vuLeftX - 3f, rtaTop - 5f),
        size = Size(vuBayWidth + 6f, rtaHeight + 10f),
        cornerRadius = CornerRadius(8f, 8f),
        style = Stroke(width = 1.1f)
    )

    val vuChannelGap = (vuBayWidth * 0.14f).coerceAtLeast(3.5f)
    val vuBarW = ((vuBayWidth - vuChannelGap * 3f) * 0.5f).coerceAtLeast(6f)
    val leftRailX = vuLeftX + vuChannelGap
    val rightRailX = leftRailX + vuBarW + vuChannelGap
    val vuSegments = 24
    val vuRowPitch = rtaHeight / vuSegments.toFloat()
    val vuSegH = (vuRowPitch * 0.72f).coerceAtLeast(1.8f)

    // Clip LED indicators above L and R rails
    val clipLedRadius = (vuBarW * 0.28f).coerceIn(2.2f, 4.2f)
    val clipLedY = rtaTop - 11f
    val leftClipActive = state.clipHoldTimer > 0f || state.vuLeft > 0.96f
    val rightClipActive = state.clipHoldTimer > 0f || state.vuRight > 0.96f

    drawCircle(
        color = if (leftClipActive) scheme.crimsonLed else Color(0xFF2A1820),
        radius = clipLedRadius,
        center = Offset(leftRailX + vuBarW * 0.5f, clipLedY)
    )
    if (leftClipActive) {
        drawCircle(
            color = scheme.crimsonLed.copy(alpha = 0.45f),
            radius = clipLedRadius * 2.5f,
            center = Offset(leftRailX + vuBarW * 0.5f, clipLedY),
            blendMode = BlendMode.Plus
        )
    }
    drawCircle(
        color = if (rightClipActive) scheme.crimsonLed else Color(0xFF2A1820),
        radius = clipLedRadius,
        center = Offset(rightRailX + vuBarW * 0.5f, clipLedY)
    )
    if (rightClipActive) {
        drawCircle(
            color = scheme.crimsonLed.copy(alpha = 0.45f),
            radius = clipLedRadius * 2.5f,
            center = Offset(rightRailX + vuBarW * 0.5f, clipLedY),
            blendMode = BlendMode.Plus
        )
    }

    drawVerticalVuRail(
        x = leftRailX,
        barWidth = vuBarW,
        topY = rtaTop,
        bottomY = rtaBottom,
        segments = vuSegments,
        rowPitch = vuRowPitch,
        segH = vuSegH,
        level = state.vuLeft,
        peak = state.vuPeakLeft,
        scheme = scheme
    )
    drawVerticalVuRail(
        x = rightRailX,
        barWidth = vuBarW,
        topY = rtaTop,
        bottomY = rtaBottom,
        segments = vuSegments,
        rowPitch = vuRowPitch,
        segH = vuSegH,
        level = state.vuRight,
        peak = state.vuPeakRight,
        scheme = scheme
    )

    // Bottom L / R stereo balance indicator bar beneath the Twin VU rail
    val balBarY = rtaBottom + 9f
    val balCenter = vuLeftX + vuBayWidth * 0.5f
    drawLine(
        color = Color(0xFF334155),
        start = Offset(vuLeftX + 3f, balBarY),
        end = Offset(vuLeftX + vuBayWidth - 3f, balBarY),
        strokeWidth = 2.6f,
        cap = StrokeCap.Round
    )
    val balDotX = balCenter + state.stereoBalance * (vuBayWidth * 0.40f)
    drawCircle(
        color = scheme.cyanPhosphor,
        radius = 2.8f,
        center = Offset(balDotX, balBarY)
    )

    // 5. Subtle protective glass diagonal reflection sheen across studio analyzer face
    val glassPath = state.pathSecondary
    glassPath.reset()
    glassPath.moveTo(0f, 0f)
    glassPath.lineTo(w * 0.55f, 0f)
    glassPath.lineTo(w * 0.22f, h)
    glassPath.lineTo(0f, h)
    glassPath.close()
    drawPath(
        path = glassPath,
        brush = Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.045f),
                Color.White.copy(alpha = 0.012f),
                Color.Transparent
            ),
            start = Offset(0f, 0f),
            end = Offset(w * 0.48f, h * 0.72f)
        )
    )
}

private fun DrawScope.drawVerticalVuRail(
    x: Float,
    barWidth: Float,
    topY: Float,
    bottomY: Float,
    segments: Int,
    rowPitch: Float,
    segH: Float,
    level: Float,
    peak: Float,
    scheme: BounzeStudioColorScheme
) {
    val lit = (level.coerceIn(0f, 1f) * segments).roundToInt().coerceIn(0, segments)
    val peakIdx = ((peak.coerceIn(0f, 1f) * segments).roundToInt() - 1).coerceIn(0, segments - 1)
    val r = CornerRadius(1.8f, 1.8f)

    for (s in 0 until segments) {
        val y = bottomY - (s + 1) * rowPitch + (rowPitch - segH) * 0.5f
        val segColor = when {
            s >= segments - 4 -> scheme.crimsonLed
            s >= segments - 9 -> scheme.amberLed
            else -> scheme.emeraldLed
        }
        val isLit = s < lit
        val isPeak = peak > 0.05f && s == peakIdx

        if (isLit) {
            drawRoundRect(
                color = segColor.copy(alpha = 0.28f),
                topLeft = Offset(x - 1f, y - 0.8f),
                size = Size(barWidth + 2f, segH + 1.6f),
                cornerRadius = r,
                blendMode = BlendMode.Plus
            )
            drawRoundRect(
                color = segColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, segH),
                cornerRadius = r
            )
        } else if (isPeak) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.92f),
                topLeft = Offset(x, y),
                size = Size(barWidth, segH),
                cornerRadius = r
            )
        } else {
            drawRoundRect(
                color = Color(0xFF151C28),
                topLeft = Offset(x, y),
                size = Size(barWidth, segH),
                cornerRadius = r
            )
        }
    }
}

// =================================================================================================
// SECTION 8: VISUALIZER 4 — HARMONIC_MANDALA (BPM-LOCKED POLAR SYMMETRY ROSE & RADIAL PETALS)
// =================================================================================================

private fun DrawScope.drawHarmonicMandalaVisualizer(
    state: BounzeVisualizerPhysicsState,
    scheme: BounzeStudioColorScheme,
    showGrid: Boolean
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val cy = h * 0.5f
    val minDim = min(w, h)
    val maxR = minDim * 0.44f
    val t = state.elapsedSec

    // 1. Deep nocturnal observatory backdrop with central harmonic glow
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF131326),
                Color(0xFF0A0D18),
                Color(0xFF05070C)
            ),
            center = Offset(cx, cy),
            radius = max(w, h) * 0.72f
        ),
        size = size
    )

    // Central cymatic ambient aura pulsing to BPM & sub-bass
    val auraR = maxR * (1.18f + state.beatImpact * 0.25f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                scheme.violetAurora.copy(alpha = 0.22f + state.bass * 0.20f),
                scheme.roseHarmonic.copy(alpha = 0.14f + state.mid * 0.16f),
                scheme.cyanPhosphor.copy(alpha = 0.08f),
                Color.Transparent
            ),
            center = Offset(cx, cy),
            radius = auraR
        ),
        radius = auraR,
        center = Offset(cx, cy),
        blendMode = BlendMode.Screen
    )

    // 2. Polar Astrolabe Harmonic Ratio Grid (1:1, 3:2, 2:1, 3:1 concentric circles & 12 spokes)
    if (showGrid) {
        val gridInk = Color(0xFF8196BD).copy(alpha = 0.13f)
        val ratios = floatArrayOf(0.28f, 0.52f, 0.76f, 0.98f)
        for (ratio in ratios) {
            drawCircle(
                color = gridInk,
                radius = maxR * ratio,
                center = Offset(cx, cy),
                style = Stroke(width = 0.9f)
            )
        }
        val spokes = 12
        for (s in 0 until spokes) {
            val ang = (s.toFloat() / spokes) * 2f * PI.toFloat() + Math.toRadians(state.mandalaAngleDeg.toDouble()).toFloat() * 0.2f
            drawLine(
                color = gridInk.copy(alpha = 0.10f),
                start = Offset(cx + cos(ang) * maxR * 0.16f, cy + sin(ang) * maxR * 0.16f),
                end = Offset(cx + cos(ang) * maxR * 1.03f, cy + sin(ang) * maxR * 1.03f),
                strokeWidth = 0.85f
            )
        }
    }

    val touchTwist = (state.touchNormX - 0.5f) * 1.4f * state.touchEnergy
    val touchBloom = 1f + state.touchEnergy * 0.14f
    val rotRad = Math.toRadians(state.mandalaAngleDeg.toDouble()).toFloat()

    // 3. Layer A — Outer 8-Fold Sub-Bass Translucent Lotus Petals
    val lotusPoints = 96
    val lotusPath = state.pathPrimary
    lotusPath.reset()
    val lotusBaseR = maxR * (0.58f + state.subBass * 0.16f) * touchBloom
    for (i in 0..lotusPoints) {
        val idx = i % lotusPoints
        val theta = (idx.toFloat() / lotusPoints) * 2f * PI.toFloat()
        val petalWave = abs(cos(4f * (theta + rotRad * 0.45f + touchTwist)))
        val bassHarm = 0.72f + petalWave * (0.34f + state.bass * 0.34f + state.beatImpact * 0.18f)
        val r = (lotusBaseR * bassHarm).coerceAtMost(maxR * 1.02f)
        val px = cx + cos(theta) * r
        val py = cy + sin(theta) * r
        if (i == 0) lotusPath.moveTo(px, py) else lotusPath.lineTo(px, py)
    }
    lotusPath.close()

    drawPath(
        path = lotusPath,
        brush = Brush.radialGradient(
            colors = listOf(
                scheme.violetAurora.copy(alpha = 0.08f),
                scheme.violetAurora.copy(alpha = 0.24f + state.bass * 0.16f),
                scheme.roseHarmonic.copy(alpha = 0.12f)
            ),
            center = Offset(cx, cy),
            radius = maxR
        ),
        blendMode = BlendMode.Screen
    )
    drawPath(
        path = lotusPath,
        brush = Brush.sweepGradient(
            listOf(
                scheme.violetAurora.copy(alpha = 0.75f),
                scheme.roseHarmonic.copy(alpha = 0.85f),
                scheme.cyanPhosphor.copy(alpha = 0.75f),
                scheme.violetAurora.copy(alpha = 0.75f)
            ),
            center = Offset(cx, cy)
        ),
        style = Stroke(width = 2.0f + state.beatImpact * 1.8f, join = StrokeJoin.Round),
        blendMode = BlendMode.Screen
    )

    // 4. Layer B — 32-Fold Mirrored Radial FFT Frequency Petals (rotating with BPM)
    val petalCount = 32
    val innerRingR = maxR * (0.30f + state.vocal * 0.05f)
    for (p in 0 until petalCount) {
        val symBinIdx = if (p < petalCount / 2) p * 2 else (petalCount - 1 - p) * 2
        val bin = state.smoothedFft[symBinIdx.coerceIn(0, 31)]
        val peak = state.peakHoldFft[symBinIdx.coerceIn(0, 31)]

        val ang = (p.toFloat() / petalCount) * 2f * PI.toFloat() + rotRad
        val petalSpan = maxR * (0.14f + bin * 0.56f) * touchBloom
        val outerR = (innerRingR + petalSpan).coerceAtMost(maxR * 1.04f)
        val halfSpread = (PI.toFloat() / petalCount) * (0.58f + bin * 0.26f)

        val cosA = cos(ang); val sinA = sin(ang)
        val pBaseL = Offset(cx + cos(ang - halfSpread) * innerRingR, cy + sin(ang - halfSpread) * innerRingR)
        val pBaseR = Offset(cx + cos(ang + halfSpread) * innerRingR, cy + sin(ang + halfSpread) * innerRingR)
        val pTip = Offset(cx + cosA * outerR, cy + sinA * outerR)

        val petalColor = when {
            p % 4 == 0 -> scheme.cyanPhosphor
            p % 4 == 1 -> scheme.emeraldLed
            p % 4 == 2 -> scheme.roseHarmonic
            else -> scheme.violetAurora
        }

        // Translucent teardrop frequency petal
        val pPath = state.pathFill
        pPath.reset()
        pPath.moveTo(pBaseL.x, pBaseL.y)
        val ctrlR = innerRingR + petalSpan * 0.62f
        pPath.cubicTo(
            cx + cos(ang - halfSpread * 0.85f) * ctrlR,
            cy + sin(ang - halfSpread * 0.85f) * ctrlR,
            cx + cos(ang - halfSpread * 0.25f) * outerR,
            cy + sin(ang - halfSpread * 0.25f) * outerR,
            pTip.x,
            pTip.y
        )
        pPath.cubicTo(
            cx + cos(ang + halfSpread * 0.25f) * outerR,
            cy + sin(ang + halfSpread * 0.25f) * outerR,
            cx + cos(ang + halfSpread * 0.85f) * ctrlR,
            cy + sin(ang + halfSpread * 0.85f) * ctrlR,
            pBaseR.x,
            pBaseR.y
        )
        pPath.close()

        drawPath(
            path = pPath,
            color = petalColor.copy(alpha = 0.14f + bin * 0.34f),
            blendMode = BlendMode.Screen
        )
        drawPath(
            path = pPath,
            color = lerp(petalColor, Color.White, 0.32f).copy(alpha = 0.42f + bin * 0.52f),
            style = Stroke(width = 1.15f, join = StrokeJoin.Round),
            blendMode = BlendMode.Screen
        )

        // Floating harmonic peak pearl at the peak-hold radial distance
        val peakR = (innerRingR + maxR * (0.16f + peak * 0.56f)).coerceAtMost(maxR * 1.06f)
        val pearlCenter = Offset(cx + cosA * peakR, cy + sinA * peakR)
        drawCircle(
            color = petalColor.copy(alpha = 0.35f),
            radius = 3.6f + bin * 2.5f,
            center = pearlCenter,
            blendMode = BlendMode.Plus
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.72f + bin * 0.28f),
            radius = 1.5f + bin * 1.0f,
            center = pearlCenter
        )
    }

    // 5. Layer C — Inner Counter-Rotating 6-Fold Rhodonea Cymatic Rose (Vocal + Mid Reactive)
    val rosePoints = 120
    val rosePath = state.pathSecondary
    rosePath.reset()
    val roseAmp = maxR * (0.34f + state.mid * 0.18f + state.vocal * 0.14f)
    for (i in 0..rosePoints) {
        val idx = i % rosePoints
        val theta = (idx.toFloat() / rosePoints) * 2f * PI.toFloat()
        val kFold = 3f // 6-petal rose for sin(3*theta)
        val r = roseAmp * (0.36f + 0.64f * abs(sin(kFold * (theta - rotRad * 1.35f - touchTwist))))
        val rx = cx + cos(theta) * r
        val ry = cy + sin(theta) * r
        if (i == 0) rosePath.moveTo(rx, ry) else rosePath.lineTo(rx, ry)
    }
    rosePath.close()

    drawPath(
        path = rosePath,
        color = scheme.cyanPhosphor.copy(alpha = 0.22f + state.vocal * 0.25f),
        style = Stroke(width = 5.5f, join = StrokeJoin.Round),
        blendMode = BlendMode.Plus
    )
    drawPath(
        path = rosePath,
        brush = Brush.sweepGradient(
            listOf(
                scheme.cyanPhosphor,
                Color.White,
                scheme.emeraldLed,
                scheme.roseHarmonic,
                scheme.cyanPhosphor
            ),
            center = Offset(cx, cy)
        ),
        style = Stroke(width = 1.75f, join = StrokeJoin.Round)
    )

    // 6. Layer D — 16-Node Treble Starlight Geometric Filigree Ring
    val nodes = 16
    val filigreeR = maxR * (0.46f + state.treble * 0.14f)
    val filigreePath = state.pathTertiary
    filigreePath.reset()
    for (n in 0..nodes) {
        val idx = (n * 5) % nodes // Star-polygon chord stepping {16/5}
        val a = (idx.toFloat() / nodes) * 2f * PI.toFloat() - rotRad * 0.7f
        val r = filigreeR * (0.94f + 0.06f * sin(t * 4f + idx))
        val nx = cx + cos(a) * r
        val ny = cy + sin(a) * r
        if (n == 0) filigreePath.moveTo(nx, ny) else filigreePath.lineTo(nx, ny)
    }
    drawPath(
        path = filigreePath,
        color = scheme.amberLed.copy(alpha = 0.16f + state.treble * 0.32f),
        style = Stroke(width = 1.0f),
        blendMode = BlendMode.Screen
    )

    // 7. Central Harmonic Core Jewel + BPM Phase Pointer
    val coreR = maxR * (0.145f + state.beatImpact * 0.045f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White,
                scheme.cyanPhosphor,
                scheme.violetAurora.copy(alpha = 0.65f),
                Color(0xFF0A0F1A)
            ),
            center = Offset(cx, cy),
            radius = coreR
        ),
        radius = coreR,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.85f),
        radius = coreR,
        center = Offset(cx, cy),
        style = Stroke(width = 1.5f)
    )

    // Rotating BPM clock hand inside core jewel
    val bpmHandAngle = state.bpmPhase - (PI.toFloat() * 0.5f)
    drawLine(
        color = Color(0xFF0B101B),
        start = Offset(cx, cy),
        end = Offset(cx + cos(bpmHandAngle) * coreR * 0.72f, cy + sin(bpmHandAngle) * coreR * 0.72f),
        strokeWidth = 2.0f,
        cap = StrokeCap.Round
    )

    drawBeatShockRings(state, scheme.roseHarmonic, scheme.cyanPhosphor)
}

// =================================================================================================
// SECTION 9: VISUALIZER 5 — DUAL_SCOPE_XY (STEREO OSCILLOSCOPE + LISSAJOUS XY PHASE PLOT)
// =================================================================================================

private fun DrawScope.drawDualScopeXyVisualizer(
    state: BounzeVisualizerPhysicsState,
    scheme: BounzeStudioColorScheme,
    showGrid: Boolean
) {
    val w = size.width
    val h = size.height

    // 1. Dark phosphor OLED laboratory chassis
    drawRect(
        brush = Brush.verticalGradient(
            listOf(
                Color(0xFF05090D),
                Color(0xFF081018),
                Color(0xFF04070B)
            )
        ),
        size = size
    )

    val padX = w * 0.032f
    val padTop = h * 0.16f
    val padBottom = h * 0.10f
    val midGap = w * 0.028f

    val usableW = w - padX * 2f - midGap
    val scopeW = usableW * 0.585f
    val xyW = usableW - scopeW
    val bayH = (h - padTop - padBottom).coerceAtLeast(60f)

    val scopeRect = Rect(
        left = padX,
        top = padTop,
        right = padX + scopeW,
        bottom = padTop + bayH
    )
    val xyRect = Rect(
        left = scopeRect.right + midGap,
        top = padTop,
        right = scopeRect.right + midGap + xyW,
        bottom = padTop + bayH
    )

    // =============================================================================================
    // LEFT BAY: DUAL-TRACE TRIGGER-STABILIZED STEREO OSCILLOSCOPE
    // =============================================================================================
    drawRoundRect(
        color = Color(0xFF04080C),
        topLeft = scopeRect.topLeft,
        size = scopeRect.size,
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        color = Color(0xFF1F3042),
        topLeft = scopeRect.topLeft,
        size = scopeRect.size,
        cornerRadius = CornerRadius(10f, 10f),
        style = Stroke(width = 1.2f)
    )

    // Precision 8x6 oscilloscope graticule with center-axis sub-ticks
    val scopeCenterY = scopeRect.center.y
    val scopeCenterX = scopeRect.center.x
    if (showGrid) {
        val gratColor = Color(0xFF28506B).copy(alpha = 0.42f)
        val cols = 8
        val rows = 6
        for (c in 1 until cols) {
            val gx = scopeRect.left + scopeRect.width * (c.toFloat() / cols)
            drawLine(
                color = if (c == cols / 2) gratColor.copy(alpha = 0.68f) else gratColor,
                start = Offset(gx, scopeRect.top + 3f),
                end = Offset(gx, scopeRect.bottom - 3f),
                strokeWidth = if (c == cols / 2) 1.15f else 0.75f
            )
        }
        for (r in 1 until rows) {
            val gy = scopeRect.top + scopeRect.height * (r.toFloat() / rows)
            drawLine(
                color = if (r == rows / 2) gratColor.copy(alpha = 0.68f) else gratColor,
                start = Offset(scopeRect.left + 3f, gy),
                end = Offset(scopeRect.right - 3f, gy),
                strokeWidth = if (r == rows / 2) 1.15f else 0.75f
            )
        }
        // Fine vernier sub-ticks along central X and Y axes
        val subTicksX = 40
        for (st in 1 until subTicksX) {
            val tx = scopeRect.left + scopeRect.width * (st.toFloat() / subTicksX)
            drawLine(
                color = Color(0xFF3E789B).copy(alpha = 0.55f),
                start = Offset(tx, scopeCenterY - 3f),
                end = Offset(tx, scopeCenterY + 3f),
                strokeWidth = 0.8f
            )
        }
        val subTicksY = 24
        for (st in 1 until subTicksY) {
            val ty = scopeRect.top + scopeRect.height * (st.toFloat() / subTicksY)
            drawLine(
                color = Color(0xFF3E789B).copy(alpha = 0.55f),
                start = Offset(scopeCenterX - 3f, ty),
                end = Offset(scopeCenterX + 3f, ty),
                strokeWidth = 0.8f
            )
        }
    }

    // Rising-edge zero-crossing trigger stabilization search
    val waveLen = BounzeVisualizerPhysicsState.WAVE_POINTS
    var triggerIdx = 0
    for (i in 1 until waveLen / 2) {
        if (state.smoothedWaveL[i - 1] <= 0f && state.smoothedWaveL[i] > 0f) {
            triggerIdx = i
            break
        }
    }
    val visibleSamples = (waveLen * 3) / 4
    val traceAmp = scopeRect.height * 0.40f

    val pathL = state.pathPrimary
    val pathR = state.pathSecondary
    val fillL = state.pathFill
    pathL.reset()
    pathR.reset()
    fillL.reset()

    var prevLx = 0f; var prevLy = scopeCenterY
    var prevRx = 0f; var prevRy = scopeCenterY

    for (k in 0 until visibleSamples) {
        val u = k.toFloat() / (visibleSamples - 1).toFloat()
        val x = scopeRect.left + 4f + u * (scopeRect.width - 8f)
        val idx = (triggerIdx + k) % waveLen
        val yL = (scopeCenterY - state.smoothedWaveL[idx] * traceAmp)
            .coerceIn(scopeRect.top + 5f, scopeRect.bottom - 5f)
        val yR = (scopeCenterY - state.smoothedWaveR[idx] * traceAmp)
            .coerceIn(scopeRect.top + 5f, scopeRect.bottom - 5f)

        if (k == 0) {
            pathL.moveTo(x, yL)
            pathR.moveTo(x, yR)
            fillL.moveTo(x, scopeCenterY)
            fillL.lineTo(x, yL)
        } else {
            val midX = (prevLx + x) * 0.5f
            pathL.cubicTo(midX, prevLy, midX, yL, x, yL)
            pathR.cubicTo(midX, prevRy, midX, yR, x, yR)
            fillL.cubicTo(midX, prevLy, midX, yL, x, yL)
        }
        prevLx = x; prevLy = yL
        prevRx = x; prevRy = yR
    }
    fillL.lineTo(scopeRect.right - 4f, scopeCenterY)
    fillL.close()

    clipRect(scopeRect.left, scopeRect.top, scopeRect.right, scopeRect.bottom) {
        // Subtle phosphor fill beneath Channel A
        drawPath(
            path = fillL,
            brush = Brush.verticalGradient(
                listOf(
                    scheme.cyanPhosphor.copy(alpha = 0.14f),
                    Color.Transparent,
                    scheme.cyanPhosphor.copy(alpha = 0.12f)
                ),
                startY = scopeRect.top,
                endY = scopeRect.bottom
            )
        )

        // Channel B (Right) — Warm Amber/Rose CRT trace (bloom + bright beam core)
        drawPath(
            path = pathR,
            color = scheme.amberLed.copy(alpha = 0.28f),
            style = Stroke(width = 7.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            blendMode = BlendMode.Plus
        )
        drawPath(
            path = pathR,
            color = lerp(scheme.amberLed, Color.White, 0.28f),
            style = Stroke(width = 1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Channel A (Left) — Cyan/Emerald CRT trace (bloom + hot white-cyan electron beam)
        drawPath(
            path = pathL,
            color = scheme.cyanPhosphor.copy(alpha = 0.34f),
            style = Stroke(width = 8.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            blendMode = BlendMode.Plus
        )
        drawPath(
            path = pathL,
            color = lerp(scheme.cyanPhosphor, Color.White, 0.42f),
            style = Stroke(width = 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Interactive touch measurement crosshair inside scope bay
        if (state.touchEnergy > 0.05f) {
            val tx = (state.touchNormX * w).coerceIn(scopeRect.left + 4f, scopeRect.right - 4f)
            val ty = (state.touchNormY * h).coerceIn(scopeRect.top + 4f, scopeRect.bottom - 4f)
            val crossColor = Color.White.copy(alpha = 0.42f * state.touchEnergy)
            drawLine(
                color = crossColor,
                start = Offset(tx, scopeRect.top),
                end = Offset(tx, scopeRect.bottom),
                strokeWidth = 1f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
            )
            drawLine(
                color = crossColor,
                start = Offset(scopeRect.left, ty),
                end = Offset(scopeRect.right, ty),
                strokeWidth = 1f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
            )
        }
    }

    // Trigger chevron indicator on left scope bezel
    val trigPath = state.pathTertiary
    trigPath.reset()
    trigPath.moveTo(scopeRect.left + 1f, scopeCenterY - 4.5f)
    trigPath.lineTo(scopeRect.left + 7f, scopeCenterY)
    trigPath.lineTo(scopeRect.left + 1f, scopeCenterY + 4.5f)
    trigPath.close()
    drawPath(trigPath, color = scheme.emeraldLed)

    // =============================================================================================
    // RIGHT BAY: REAL-TIME LISSAJOUS XY GONIOMETER + PHASE CORRELATION BAR
    // =============================================================================================
    drawRoundRect(
        color = Color(0xFF04080C),
        topLeft = xyRect.topLeft,
        size = xyRect.size,
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        color = Color(0xFF1F3042),
        topLeft = xyRect.topLeft,
        size = xyRect.size,
        cornerRadius = CornerRadius(10f, 10f),
        style = Stroke(width = 1.2f)
    )

    val phaseBarHeight = 14f
    val gonioAreaH = (xyRect.height - phaseBarHeight - 10f).coerceAtLeast(48f)
    val gonioCenter = Offset(xyRect.center.x, xyRect.top + gonioAreaH * 0.5f + 4f)
    val gonioR = (min(xyRect.width, gonioAreaH) * 0.43f).coerceAtLeast(22f)

    // Goniometer circular calibration bezel + M/S & +L/+R 45-degree stereo axes
    val axisColor = Color(0xFF315875).copy(alpha = 0.55f)
    drawCircle(
        color = axisColor,
        radius = gonioR,
        center = gonioCenter,
        style = Stroke(width = 1.0f)
    )
    drawCircle(
        color = axisColor.copy(alpha = 0.32f),
        radius = gonioR * 0.55f,
        center = gonioCenter,
        style = Stroke(width = 0.8f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 5f)))
    )
    // Vertical Mono (M) & Horizontal Side (S) axes
    drawLine(
        color = axisColor.copy(alpha = 0.45f),
        start = Offset(gonioCenter.x, gonioCenter.y - gonioR),
        end = Offset(gonioCenter.x, gonioCenter.y + gonioR),
        strokeWidth = 0.9f
    )
    drawLine(
        color = axisColor.copy(alpha = 0.45f),
        start = Offset(gonioCenter.x - gonioR, gonioCenter.y),
        end = Offset(gonioCenter.x + gonioR, gonioCenter.y),
        strokeWidth = 0.9f
    )
    // +L / +R 45-degree diagonal stereo axes
    val diag = gonioR * 0.7071f
    drawLine(
        color = scheme.cyanPhosphor.copy(alpha = 0.25f),
        start = Offset(gonioCenter.x - diag, gonioCenter.y - diag),
        end = Offset(gonioCenter.x + diag, gonioCenter.y + diag),
        strokeWidth = 0.9f
    )
    drawLine(
        color = scheme.amberLed.copy(alpha = 0.25f),
        start = Offset(gonioCenter.x + diag, gonioCenter.y - diag),
        end = Offset(gonioCenter.x - diag, gonioCenter.y + diag),
        strokeWidth = 0.9f
    )

    // 96-Sample Phosphor Persistence Lissajous Vector Trail
    val trailLen = BounzeVisualizerPhysicsState.LISSAJOUS_TRAIL
    var prevPt: Offset? = null
    for (age in 0 until trailLen) {
        val ringIdx = (state.lissajousHead + age) % trailLen
        val recency = age.toFloat() / (trailLen - 1).toFloat() // 0 = oldest, 1 = hottest electron beam
        val px = gonioCenter.x + state.lissajousX[ringIdx] * gonioR * 0.95f
        val py = gonioCenter.y - state.lissajousY[ringIdx] * gonioR * 0.95f
        val pt = Offset(px, py)

        if (prevPt != null) {
            val segAlpha = (recency * recency * 0.88f).coerceIn(0.03f, 0.92f)
            val segColor = lerp(scheme.emeraldLed, scheme.cyanPhosphor, recency)
            // Outer phosphor trail bloom
            drawLine(
                color = segColor.copy(alpha = segAlpha * 0.34f),
                start = prevPt,
                end = pt,
                strokeWidth = 2.6f + recency * 3.8f,
                cap = StrokeCap.Round,
                blendMode = BlendMode.Plus
            )
            // Crisp electron trace
            drawLine(
                color = lerp(segColor, Color.White, recency * 0.45f).copy(alpha = segAlpha),
                start = prevPt,
                end = pt,
                strokeWidth = 1.1f + recency * 1.1f,
                cap = StrokeCap.Round
            )
        }
        prevPt = pt
    }

    // Hot phosphor beam head glow
    if (prevPt != null) {
        drawCircle(
            color = scheme.emeraldLed.copy(alpha = 0.55f),
            radius = 5.5f + state.beatImpact * 3.5f,
            center = prevPt,
            blendMode = BlendMode.Plus
        )
        drawCircle(
            color = Color.White,
            radius = 2.2f,
            center = prevPt
        )
    }

    // Bottom Integrated Stereo Phase Correlation Meter (-1 .. 0 .. +1)
    val corrLeft = xyRect.left + 8f
    val corrRight = xyRect.right - 8f
    val corrW = (corrRight - corrLeft).coerceAtLeast(24f)
    val corrY = xyRect.bottom - 11f
    val corrMidX = corrLeft + corrW * 0.5f

    // Track rail
    drawRoundRect(
        color = Color(0xFF111A26),
        topLeft = Offset(corrLeft, corrY - 3.5f),
        size = Size(corrW, 7f),
        cornerRadius = CornerRadius(3.5f, 3.5f)
    )
    // Center 0-phase tick
    drawLine(
        color = Color(0xFF64748B),
        start = Offset(corrMidX, corrY - 5.5f),
        end = Offset(corrMidX, corrY + 5.5f),
        strokeWidth = 1.2f
    )

    val corrVal = state.phaseCorrelation.coerceIn(-1f, 1f)
    val corrColor = when {
        corrVal >= 0.25f -> scheme.emeraldLed
        corrVal >= -0.15f -> scheme.amberLed
        else -> scheme.crimsonLed
    }
    val corrEndX = corrMidX + corrVal * (corrW * 0.48f)
    val barStart = min(corrMidX, corrEndX)
    val barWidth = abs(corrEndX - corrMidX).coerceAtLeast(2.5f)

    drawRoundRect(
        color = corrColor.copy(alpha = 0.88f),
        topLeft = Offset(barStart, corrY - 2.6f),
        size = Size(barWidth, 5.2f),
        cornerRadius = CornerRadius(2.6f, 2.6f)
    )
    drawCircle(
        color = Color.White,
        radius = 3.2f,
        center = Offset(corrEndX, corrY)
    )
}

// =================================================================================================
// SECTION 10: VISUALIZER 6 — VINYL_GROOVE_PULSE (CONCENTRIC HI-FI GROOVES & ANISOTROPIC SHEEN)
// =================================================================================================

private fun DrawScope.drawVinylGroovePulseVisualizer(
    state: BounzeVisualizerPhysicsState,
    scheme: BounzeStudioColorScheme,
    showGrid: Boolean
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.46f
    val cy = h * 0.50f
    val minDim = min(w, h)
    val platterR = minDim * 0.445f
    val discR = platterR * 0.945f
    val labelR = discR * 0.325f
    val t = state.elapsedSec

    // 1. Milled studio turntable plinth backdrop with warm ambient spotlight falloff
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF171A22),
                Color(0xFF0C0E14),
                Color(0xFF06070B)
            ),
            center = Offset(cx, cy),
            radius = max(w, h) * 0.78f
        ),
        size = size
    )

    // Subtle concentric plinth machining lines when studio grid is enabled
    if (showGrid) {
        val plinthGrid = Color(0xFF6B7A94).copy(alpha = 0.08f)
        drawCircle(plinthGrid, radius = platterR * 1.07f, center = Offset(cx, cy), style = Stroke(1f))
        drawCircle(plinthGrid, radius = platterR * 1.15f, center = Offset(cx, cy), style = Stroke(0.8f))
    }

    // 2. Platter under-glow & deep drop shadow pulsing subtly to sub-bass impact
    val subGlowAlpha = (0.14f + state.subBass * 0.28f + state.beatImpact * 0.20f).coerceIn(0f, 0.55f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                scheme.amberLed.copy(alpha = subGlowAlpha * 0.85f),
                scheme.roseHarmonic.copy(alpha = subGlowAlpha * 0.55f),
                Color.Transparent
            ),
            center = Offset(cx, cy),
            radius = platterR * (1.22f + state.subBass * 0.14f)
        ),
        radius = platterR * (1.22f + state.subBass * 0.14f),
        center = Offset(cx, cy),
        blendMode = BlendMode.Screen
    )

    // Machined aluminum platter outer rim
    drawCircle(
        brush = Brush.linearGradient(
            listOf(
                Color(0xFF3E485B),
                Color(0xFF181D27),
                Color(0xFF2D3546),
                Color(0xFF10131B)
            ),
            start = Offset(cx - platterR, cy - platterR),
            end = Offset(cx + platterR, cy + platterR)
        ),
        radius = platterR,
        center = Offset(cx, cy)
    )

    // Rotating machined strobe speed dots around outer platter bevel (72 dots)
    val strobeCount = 72
    val strobeRingR = platterR * 0.972f
    val rotRad = Math.toRadians(state.vinylAngleDeg.toDouble()).toFloat()
    for (s in 0 until strobeCount) {
        val a = (s.toFloat() / strobeCount) * 2f * PI.toFloat() + rotRad
        val sx = cx + cos(a) * strobeRingR
        val sy = cy + sin(a) * strobeRingR
        // Strobe lamp illumination cone near bottom-left edge (~145 deg)
        val lampDist = abs(atan2(sin(a - 2.52f), cos(a - 2.52f)))
        val lampGlow = exp(-(lampDist * lampDist) * 7.5f)
        val dotColor = lerp(Color(0xFF55627A), Color(0xFFFF6A4D), lampGlow)
        drawCircle(
            color = dotColor.copy(alpha = 0.42f + lampGlow * 0.56f),
            radius = if (s % 2 == 0) 1.55f else 1.05f,
            center = Offset(sx, sy)
        )
    }

    // 3. Obsidian 12-inch vinyl lacquer base disc
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to Color(0xFF13161E),
                0.55f to Color(0xFF0A0C11),
                0.88f to Color(0xFF10131B),
                0.97f to Color(0xFF1D222E),
                1.00f to Color(0xFF080A0E)
            ),
            center = Offset(cx, cy),
            radius = discR
        ),
        radius = discR,
        center = Offset(cx, cy)
    )

    // 4. 28 Concentric Audio-Reactive Hi-Fi Micro-Grooves flexing organically to sub-bass & FFT
    val grooveCount = 28
    val grooveInner = labelR * 1.13f
    val grooveOuter = discR * 0.965f
    val grooveSpan = (grooveOuter - grooveInner).coerceAtLeast(16f)
    val ringSegments = 72
    val groovePath = state.pathPrimary

    for (g in 0 until grooveCount) {
        val frac = g.toFloat() / (grooveCount - 1).toFloat() // 0 = innermost (sub-bass), 1 = outermost (treble)
        val baseR = grooveInner + frac * grooveSpan
        val binIdx = (frac * 31f).toInt().coerceIn(0, 31)
        val binEnergy = state.smoothedFft[binIdx]

        // Inner grooves flex strongly to sub-bass/kick; outer grooves ripple with mid/treble harmonics
        val subFlexWeight = (1f - frac * 0.65f)
        val harmonicOrder = if (g % 3 == 0) 3f else if (g % 3 == 1) 4f else 2f
        val flexAmp = (0.4f + (state.subBass * subFlexWeight * 4.2f) + (binEnergy * 3.4f) + (state.beatImpact * 2.2f))
            .coerceAtMost(grooveSpan * 0.14f)

        val isTrackDivider = g == 8 || g == 17 || g == 24 // Classic mastered LP lead-in / track gap bands
        val grooveAlpha = if (isTrackDivider) {
            0.34f + binEnergy * 0.35f
        } else {
            0.13f + binEnergy * 0.38f + state.subBass * 0.12f
        }

        val grooveTint = when {
            isTrackDivider -> lerp(Color(0xFF9FB4D6), scheme.cyanPhosphor, binEnergy)
            frac < 0.35f -> lerp(Color(0xFF3E485C), scheme.roseHarmonic, binEnergy * 0.85f)
            frac < 0.72f -> lerp(Color(0xFF374357), scheme.cyanPhosphor, binEnergy * 0.75f)
            else -> lerp(Color(0xFF3A4459), scheme.amberLed, binEnergy * 0.70f)
        }

        groovePath.reset()
        val phaseShift = rotRad * (if (g % 2 == 0) 1f else -0.8f) + g * 0.42f
        for (s in 0..ringSegments) {
            val idx = s % ringSegments
            val theta = (idx.toFloat() / ringSegments) * 2f * PI.toFloat()
            val organicFlex = sin(harmonicOrder * theta + phaseShift) * flexAmp * 0.65f +
                cos((harmonicOrder + 2f) * theta - t * 2.4f + g * 0.25f) * flexAmp * 0.35f
            val r = (baseR + organicFlex).coerceIn(grooveInner * 0.96f, discR * 0.985f)
            val gx = cx + cos(theta) * r
            val gy = cy + sin(theta) * r
            if (s == 0) groovePath.moveTo(gx, gy) else groovePath.lineTo(gx, gy)
        }
        groovePath.close()

        drawPath(
            path = groovePath,
            color = grooveTint.copy(alpha = grooveAlpha.coerceIn(0.08f, 0.86f)),
            style = Stroke(
                width = if (isTrackDivider) 1.55f else 0.95f + binEnergy * 0.75f,
                join = StrokeJoin.Round
            )
        )
    }

    // 5. Rotating Dual-Lobe Anisotropic Vinyl Specular Sheen (Classic Bowtie Lacquer Reflection)
    val sheenWobble = sin(t * 1.35f) * 8f + state.beatImpact * 6f
    val sheenAngle = state.sheenAngleDeg + sheenWobble
    val discClip = state.pathClip
    discClip.reset()
    discClip.addOval(
        Rect(
            left = cx - discR,
            top = cy - discR,
            right = cx + discR,
            bottom = cy + discR
        )
    )

    clipPath(discClip) {
        rotate(degrees = sheenAngle, pivot = Offset(cx, cy)) {
            drawCircle(
                brush = Brush.sweepGradient(
                    colorStops = arrayOf(
                        0.00f to Color.Transparent,
                        0.06f to Color.White.copy(alpha = 0.22f + state.overall * 0.14f),
                        0.10f to scheme.cyanPhosphor.copy(alpha = 0.16f + state.treble * 0.14f),
                        0.16f to Color.Transparent,
                        0.44f to Color.Transparent,
                        0.51f to Color.White.copy(alpha = 0.24f + state.overall * 0.14f),
                        0.55f to scheme.roseHarmonic.copy(alpha = 0.15f + state.bass * 0.14f),
                        0.62f to Color.Transparent,
                        1.00f to Color.Transparent
                    ),
                    center = Offset(cx, cy)
                ),
                radius = discR,
                center = Offset(cx, cy),
                blendMode = BlendMode.Screen
            )
        }

        // Expanding sub-bass shimmer ring rippling outward from the center label across grooves
        for (ring in state.shockRings) {
            if (!ring.active) continue
            val r = labelR + (discR - labelR) * ring.progress
            val alpha = (1f - ring.progress) * ring.intensity * 0.48f
            drawCircle(
                color = scheme.cyanPhosphor.copy(alpha = alpha),
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = 2.6f * (1f - ring.progress * 0.5f)),
                blendMode = BlendMode.Plus
            )
        }
    }

    // Outer beveled vinyl edge highlight
    drawCircle(
        color = Color.White.copy(alpha = 0.20f),
        radius = discR,
        center = Offset(cx, cy),
        style = Stroke(width = 1.2f)
    )

    // 6. Floating Optical Dust Motes catching the anisotropic lacquer light
    for (mote in state.grooveMotes) {
        val mr = labelR + (discR - labelR) * mote.radiusNorm
        val ma = Math.toRadians((mote.angle + state.vinylAngleDeg * 0.35f).toDouble()).toFloat()
        val mx = cx + cos(ma) * mr
        val my = cy + sin(ma) * mr
        // Brighten motes as they pass through the dual-lobe sheen cones
        val sheenRad = Math.toRadians(sheenAngle.toDouble()).toFloat()
        val coneAlign = abs(cos(ma - sheenRad)).pow(4f)
        val moteAlpha = (mote.alpha * (0.25f + coneAlign * 1.4f)).coerceIn(0.04f, 0.78f)
        drawCircle(
            color = Color.White.copy(alpha = moteAlpha),
            radius = mote.size,
            center = Offset(mx, my),
            blendMode = BlendMode.Screen
        )
    }

    // 7. High-Contrast Studio Center Mastering Label & Brushed-Steel Spindle
    rotate(degrees = state.vinylAngleDeg, pivot = Offset(cx, cy)) {
        // Outer label foil rim
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    scheme.accentPrimary,
                    lerp(scheme.accentPrimary, Color(0xFF0E131D), 0.32f),
                    lerp(scheme.accentSecondary, Color(0xFF141824), 0.45f)
                ),
                center = Offset(cx - labelR * 0.22f, cy - labelR * 0.22f),
                radius = labelR * 1.25f
            ),
            radius = labelR,
            center = Offset(cx, cy)
        )
        // Concentric silver mastering stamp rings on label
        drawCircle(
            color = Color.White.copy(alpha = 0.72f),
            radius = labelR * 0.90f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.1f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.32f),
            radius = labelR * 0.62f,
            center = Offset(cx, cy),
            style = Stroke(width = 0.9f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f)))
        )
        // Rotation index stripe so the eye perceives smooth 33 RPM spin velocity immediately
        drawLine(
            color = Color.White.copy(alpha = 0.85f),
            start = Offset(cx + labelR * 0.28f, cy),
            end = Offset(cx + labelR * 0.84f, cy),
            strokeWidth = 2.4f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = scheme.amberLed,
            radius = 3.0f,
            center = Offset(cx - labelR * 0.56f, cy)
        )
    }

    // Center spindle shadow + brushed chrome spindle pin
    val spindleR = (labelR * 0.16f).coerceIn(4.5f, 8.5f)
    drawCircle(
        color = Color.Black.copy(alpha = 0.75f),
        radius = spindleR * 1.45f,
        center = Offset(cx, cy)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White,
                Color(0xFFB8C4D6),
                Color(0xFF475569)
            ),
            center = Offset(cx - spindleR * 0.3f, cy - spindleR * 0.3f),
            radius = spindleR * 1.3f
        ),
        radius = spindleR,
        center = Offset(cx, cy)
    )

    // 8. Precision Studio Tonearm Silhouette + Optical Stylus Tracking LED on Right Flank
    val pivotCenter = Offset(w * 0.875f, h * 0.225f)
    val pivotR = minDim * 0.068f
    val armSway = sin(t * 0.75f) * 3.5f + state.bass * 2.5f
    val stylusTarget = Offset(
        cx + discR * 0.70f,
        cy + discR * 0.38f + armSway
    )

    // Tonearm gimbal housing base
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF4A5568), Color(0xFF1A202C), Color(0xFF0B0E14)),
            center = Offset(pivotCenter.x - pivotR * 0.2f, pivotCenter.y - pivotR * 0.2f),
            radius = pivotR * 1.3f
        ),
        radius = pivotR,
        center = pivotCenter
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.26f),
        radius = pivotR,
        center = pivotCenter,
        style = Stroke(width = 1.1f)
    )

    // S-curved brushed titanium tonearm tube
    val elbow = Offset(
        pivotCenter.x - (pivotCenter.x - stylusTarget.x) * 0.22f,
        pivotCenter.y + (stylusTarget.y - pivotCenter.y) * 0.56f
    )
    val armPath = state.pathSecondary
    armPath.reset()
    armPath.moveTo(pivotCenter.x, pivotCenter.y)
    armPath.cubicTo(
        pivotCenter.x - 4f,
        pivotCenter.y + (stylusTarget.y - pivotCenter.y) * 0.35f,
        elbow.x + 8f,
        elbow.y + 8f,
        stylusTarget.x,
        stylusTarget.y
    )

    // Tonearm soft drop shadow
    drawPath(
        path = armPath,
        color = Color.Black.copy(alpha = 0.55f),
        style = Stroke(width = 6.5f, cap = StrokeCap.Round)
    )
    // Brushed metallic tonearm body
    drawPath(
        path = armPath,
        brush = Brush.linearGradient(
            listOf(Color(0xFFD6E0EE), Color(0xFF6B7B93), Color(0xFFB5C3D8)),
            start = pivotCenter,
            end = stylusTarget
        ),
        style = Stroke(width = 3.4f, cap = StrokeCap.Round)
    )

    // Headshell cartridge & luminous optical stylus contact glow
    drawCircle(
        color = scheme.roseHarmonic.copy(alpha = 0.38f + state.beatImpact * 0.42f),
        radius = 8.5f + state.bass * 5.5f,
        center = stylusTarget,
        blendMode = BlendMode.Plus
    )
    drawCircle(
        color = Color(0xFF1F2735),
        radius = 4.6f,
        center = stylusTarget
    )
    drawCircle(
        color = lerp(scheme.roseHarmonic, Color.White, 0.4f),
        radius = 2.0f,
        center = stylusTarget
    )
}

// =================================================================================================
// SECTION 11: SHARED OPTICAL STAGE FINISHING & BEAT SHOCKWAVE PRIMITIVES
// =================================================================================================

private fun DrawScope.drawBeatShockRings(
    state: BounzeVisualizerPhysicsState,
    primaryTint: Color,
    secondaryTint: Color
) {
    val w = size.width
    val h = size.height
    val maxR = max(w, h) * 0.56f
    for (ring in state.shockRings) {
        if (!ring.active) continue
        val p = ring.progress.coerceIn(0f, 1f)
        val eased = 1f - (1f - p) * (1f - p)
        val radius = 14f + eased * maxR
        val alpha = ((1f - p) * (1f - p) * ring.intensity * 0.55f).coerceIn(0f, 0.6f)
        if (alpha <= 0.01f) continue
        val center = Offset(ring.originX * w, ring.originY * h)
        val ringColor = lerp(primaryTint, secondaryTint, p)
        drawCircle(
            color = ringColor.copy(alpha = alpha),
            radius = radius,
            center = center,
            style = Stroke(width = (3.4f * (1f - p * 0.65f)).coerceAtLeast(0.8f)),
            blendMode = BlendMode.Plus
        )
    }
}

private fun DrawScope.drawOpticalStageFinishing(
    state: BounzeVisualizerPhysicsState,
    scheme: BounzeStudioColorScheme,
    transitionGlow: Float,
    showReticle: Boolean
) {
    val w = size.width
    val h = size.height

    // Subtle dark optical edge vignette for physical glass-bezel depth
    drawRect(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to Color.Transparent,
                0.74f to Color.Transparent,
                1.00f to Color.Black.copy(alpha = 0.42f)
            ),
            center = Offset(w * 0.5f, h * 0.5f),
            radius = max(w, h) * 0.72f
        ),
        size = size
    )

    // Precision architectural corner ticks when reticle mode is active
    if (showReticle) {
        val m = 8f
        val len = 10f
        val tickColor = Color.White.copy(alpha = 0.16f + state.beatImpact * 0.08f)
        // Top-Left
        drawLine(tickColor, Offset(m, m), Offset(m + len, m), 1.1f)
        drawLine(tickColor, Offset(m, m), Offset(m, m + len), 1.1f)
        // Top-Right
        drawLine(tickColor, Offset(w - m, m), Offset(w - m - len, m), 1.1f)
        drawLine(tickColor, Offset(w - m, m), Offset(w - m, m + len), 1.1f)
        // Bottom-Left
        drawLine(tickColor, Offset(m, h - m), Offset(m + len, h - m), 1.1f)
        drawLine(tickColor, Offset(m, h - m), Offset(m, h - m - len), 1.1f)
        // Bottom-Right
        drawLine(tickColor, Offset(w - m, h - m), Offset(w - m - len, h - m), 1.1f)
        drawLine(tickColor, Offset(w - m, h - m), Offset(w - m, h - m - len), 1.1f)
    }

    // Soft optical crossfade flash when switching visualizer engines
    if (transitionGlow > 0.01f) {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    scheme.cyanPhosphor.copy(alpha = transitionGlow * 0.22f),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 0.5f),
                radius = max(w, h) * 0.65f
            ),
            size = size,
            blendMode = BlendMode.Screen
        )
    }
}

// =================================================================================================
// SECTION 12: PUBLIC ARCHITECTURAL STUDIO MODAL SHEET FRAME & COHESIVE MODAL COMPONENTS
// =================================================================================================

@Composable
fun BounzeRedesignedModalSheetFrame(
    title: String,
    subtitle: String = "",
    badgeText: String = "",
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    val palette = tokens.palette
    val isDark = palette.isDark

    // Calibrated high-contrast architectural sheet surfaces guaranteed WCAG AA/AAA on Light & Dark BOUNZE! themes
    val sheetBg = remember(palette) {
        if (isDark) {
            lerp(palette.surface, Color(0xFF0E121B), 0.30f)
        } else {
            lerp(palette.surface, Color(0xFFFFFFFF), 0.35f)
        }
    }
    val sheetElevatedBg = remember(palette) {
        if (isDark) {
            lerp(palette.surface2, Color(0xFF171E2C), 0.35f)
        } else {
            lerp(palette.surface2, Color(0xFFF1F4F9), 0.35f)
        }
    }
    val titleInk = remember(palette, sheetBg) {
        StudioContrastGuard.ensureReadableInk(palette.ink, sheetBg, 7.0f)
    }
    val subtitleInk = remember(palette, sheetBg) {
        StudioContrastGuard.ensureReadableMutedInk(palette.inkMuted, sheetBg, 4.5f)
    }
    val closeBtnInk = remember(palette, sheetElevatedBg) {
        StudioContrastGuard.ensureReadableInk(palette.ink, sheetElevatedBg, 6.0f)
    }
    val badgeBg = palette.accent
    val badgeInk = remember(palette, badgeBg) {
        StudioContrastGuard.ensureReadableInk(palette.onAccent, badgeBg, 4.5f)
    }
    val borderStrokeColor = remember(palette, sheetBg) {
        if (StudioContrastGuard.contrastRatio(palette.borderColor, sheetBg) >= 2.0f) {
            palette.borderColor
        } else {
            titleInk.copy(alpha = if (isDark) 0.22f else 0.16f)
        }
    }
    val grabberColor = remember(titleInk, isDark) {
        titleInk.copy(alpha = if (isDark) 0.28f else 0.22f)
    }

    val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .shadow(
                elevation = if (isDark) 20.dp else 14.dp,
                shape = sheetShape,
                ambientColor = tokens.shadowColor.copy(alpha = 0.32f),
                spotColor = tokens.shadowColor.copy(alpha = 0.40f)
            )
            .clip(sheetShape)
            .border(
                width = 1.25.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        if (isDark) Color.White.copy(alpha = 0.22f) else borderStrokeColor.copy(alpha = 0.65f),
                        borderStrokeColor.copy(alpha = 0.45f),
                        borderStrokeColor.copy(alpha = 0.18f)
                    )
                ),
                shape = sheetShape
            ),
        color = sheetBg,
        shape = sheetShape
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.00f to if (isDark) {
                                lerp(sheetBg, palette.accent, 0.06f)
                            } else {
                                lerp(sheetBg, Color.White, 0.45f)
                            },
                            0.22f to sheetBg,
                            1.00f to sheetBg
                        )
                    )
                )
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Top subtle specular accent edge & ergonomic drag grabber pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(4.5.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(grabberColor)
                )
            }

            // Architectural Modal Header (Optional Badge + Title + Subtitle + Tactile Close Button)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 16.dp, top = 6.dp, bottom = 14.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (badgeText.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(badgeBg)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = badgeText.uppercase(Locale.US),
                                    fontFamily = tokens.monoFont,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.9.sp,
                                    color = badgeInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false,
                                )
                            }
                        }
                    }

                    Text(
                        text = title,
                        fontFamily = tokens.displayFont,
                        fontSize = 20.sp,
                        lineHeight = 25.sp,
                        fontWeight = FontWeight.Bold,
                        color = titleInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            fontFamily = tokens.bodyFont,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Normal,
                            color = subtitleInk,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Tactile high-contrast circular Close button with haptic feedback
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(sheetElevatedBg)
                        .border(
                            width = 1.dp,
                            color = borderStrokeColor.copy(alpha = 0.65f),
                            shape = CircleShape
                        )
                        .clickable(
                            role = Role.Button,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDismiss()
                            }
                        )
                        .semantics { contentDescription = "Close modal sheet" },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = closeBtnInk,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Crisp architectural header divider with subtle central accent keyline
            BounzeModalArchitecturalDivider(
                accentColor = palette.accent,
                lineColor = borderStrokeColor.copy(alpha = if (isDark) 0.42f else 0.30f)
            )

            // Main Sheet Body Content Slot (with clean horizontal & bottom safe spacing)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content
            )
        }
    }
}

@Composable
private fun BounzeModalArchitecturalDivider(
    accentColor: Color,
    lineColor: Color
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(2.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(lineColor)
        )
        Box(
            modifier = Modifier
                .padding(start = 20.dp)
                .width(42.dp)
                .height(2.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(accentColor)
        )
    }
}

/**
 * Cohesive internal studio card container aligned with [BounzeRedesignedModalSheetFrame]
 * styling for structured sections inside studio inspector & mastering sheets.
 */
@Composable
internal fun BounzeStudioModalSectionCard(
    sectionTitle: String,
    sectionTag: String = "",
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalOrngTokens.current
    val palette = tokens.palette
    val cardBg = if (palette.isDark) {
        lerp(palette.surface2, Color(0xFF141925), 0.35f)
    } else {
        lerp(palette.surface2, Color(0xFFF5F7FB), 0.35f)
    }
    val headingInk = StudioContrastGuard.ensureReadableInk(palette.ink, cardBg, 6.5f)
    val mutedInk = StudioContrastGuard.ensureReadableMutedInk(palette.inkMuted, cardBg, 4.5f)
    val cardBorder = if (StudioContrastGuard.contrastRatio(palette.borderColor, cardBg) >= 1.9f) {
        palette.borderColor.copy(alpha = 0.55f)
    } else {
        headingInk.copy(alpha = if (palette.isDark) 0.16f else 0.12f)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = sectionTitle,
                fontFamily = tokens.displayFont,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = headingInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
            if (sectionTag.isNotBlank()) {
                Text(
                    text = sectionTag.uppercase(Locale.US),
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                    color = mutedInk,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        content()
    }
}

/**
 * Compact calibrated telemetry chip for displaying dBFS, BPM, sample rate, or DSP state
 * inside studio modal headers and drawers with guaranteed WCAG contrast.
 */
@Composable
internal fun BounzeStudioModalMetricChip(
    label: String,
    value: String,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val palette = tokens.palette
    val chipBg = if (highlighted) {
        palette.accent
    } else if (palette.isDark) {
        lerp(palette.surface2, Color(0xFF182030), 0.4f)
    } else {
        lerp(palette.surface2, Color(0xFFEEF2F8), 0.4f)
    }
    val valueInk = if (highlighted) {
        StudioContrastGuard.ensureReadableInk(palette.onAccent, chipBg, 4.5f)
    } else {
        StudioContrastGuard.ensureReadableInk(palette.ink, chipBg, 6.5f)
    }
    val labelInk = if (highlighted) {
        valueInk.copy(alpha = 0.80f)
    } else {
        StudioContrastGuard.ensureReadableMutedInk(palette.inkMuted, chipBg, 4.2f)
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(chipBg)
            .border(
                width = 1.dp,
                color = if (highlighted) palette.accent else valueInk.copy(alpha = 0.14f),
                shape = RoundedCornerShape(11.dp)
            )
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label.uppercase(Locale.US),
            fontFamily = tokens.monoFont,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.7.sp,
            color = labelInk,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            fontFamily = tokens.monoFont,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = valueInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
        )
    }
}
