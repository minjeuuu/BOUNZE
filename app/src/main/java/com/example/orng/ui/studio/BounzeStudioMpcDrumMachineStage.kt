package com.example.orng.ui.studio

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.audio.AudioTelemetry
import com.example.orng.data.TrackEntity
import com.example.ui.theme.LocalOrngTokens
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Hardware faceplate editions for the BOUNZE! MPC-3000XL studio sampler workstation.
 */
private enum class MpcFaceplateFinish(val label: String) {
    STUDIO_CREAM("STUDIO CREAM"),
    GRAPHITE_PRO("GRAPHITE PRO"),
    GOLD_EDITION("GOLD EDITION")
}

private enum class MpcLcdPage(val label: String) {
    WAVE_FFT("MAIN: WAVE+FFT"),
    MIXER_VU("MIX: STEREO VU"),
    PAD_ASSIGN("PGM: PAD MATRIX")
}

@Immutable
private data class MpcFinishPalette(
    val faceplateTop: Color,
    val faceplateMid: Color,
    val faceplateBottom: Color,
    val faceplateHighlight: Color,
    val faceplateShadow: Color,
    val cheekOuter: Color,
    val cheekInner: Color,
    val cheekRidge: Color,
    val silkscreenInk: Color,
    val silkscreenMuted: Color,
    val accentStripe: Color,
    val accentSecondary: Color,
    val padWellBg: Color,
    val padIdleTop: Color,
    val padIdleBottom: Color,
    val padIdleBorder: Color,
    val padIdleText: Color,
    val screwMetalLight: Color,
    val screwMetalDark: Color,
    val knobSkirt: Color,
    val knobCap: Color,
    val knobPointer: Color,
    val wheelLight: Color,
    val wheelMid: Color,
    val wheelDark: Color,
    val keyIdleBg: Color,
    val keyIdleBorder: Color,
    val keyIdleText: Color,
    val isDarkFaceplate: Boolean
)

private fun paletteForMpcFinish(finish: MpcFaceplateFinish): MpcFinishPalette = when (finish) {
    MpcFaceplateFinish.STUDIO_CREAM -> MpcFinishPalette(
        faceplateTop = Color(0xFFECE6DA),
        faceplateMid = Color(0xFFE0D8C8),
        faceplateBottom = Color(0xFFCFC5B3),
        faceplateHighlight = Color(0xFFFAF6EE),
        faceplateShadow = Color(0xFF9C9280),
        cheekOuter = Color(0xFF23252A),
        cheekInner = Color(0xFF343840),
        cheekRidge = Color(0xFF15171A),
        silkscreenInk = Color(0xFF1D2026),
        silkscreenMuted = Color(0xFF535863),
        accentStripe = Color(0xFF186A9E),
        accentSecondary = Color(0xFFD6492A),
        padWellBg = Color(0xFF1E2025),
        padIdleTop = Color(0xFF9EA2AA),
        padIdleBottom = Color(0xFF7D828C),
        padIdleBorder = Color(0xFFB5B9C0),
        padIdleText = Color(0xFF16191F),
        screwMetalLight = Color(0xFFD9DEE4),
        screwMetalDark = Color(0xFF6B717C),
        knobSkirt = Color(0xFF262A31),
        knobCap = Color(0xFF3E434D),
        knobPointer = Color(0xFFF6F7F9),
        wheelLight = Color(0xFFE8ECEF),
        wheelMid = Color(0xFFBDC3CC),
        wheelDark = Color(0xFF7D8591),
        keyIdleBg = Color(0xFF3A3E47),
        keyIdleBorder = Color(0xFF595F6C),
        keyIdleText = Color(0xFFEAECEF),
        isDarkFaceplate = false
    )
    MpcFaceplateFinish.GRAPHITE_PRO -> MpcFinishPalette(
        faceplateTop = Color(0xFF30343C),
        faceplateMid = Color(0xFF242830),
        faceplateBottom = Color(0xFF1A1D23),
        faceplateHighlight = Color(0xFF474D58),
        faceplateShadow = Color(0xFF0E1014),
        cheekOuter = Color(0xFF121418),
        cheekInner = Color(0xFF20242B),
        cheekRidge = Color(0xFF08090B),
        silkscreenInk = Color(0xFFEBF0F7),
        silkscreenMuted = Color(0xFF95A0B0),
        accentStripe = Color(0xFF00C2FF),
        accentSecondary = Color(0xFFFF6D2E),
        padWellBg = Color(0xFF0D0F13),
        padIdleTop = Color(0xFF5B616E),
        padIdleBottom = Color(0xFF434853),
        padIdleBorder = Color(0xFF737B8B),
        padIdleText = Color(0xFFF1F5FA),
        screwMetalLight = Color(0xFF8C94A3),
        screwMetalDark = Color(0xFF2E323B),
        knobSkirt = Color(0xFF15171C),
        knobCap = Color(0xFF2C3039),
        knobPointer = Color(0xFF00D4FF),
        wheelLight = Color(0xFF8B93A1),
        wheelMid = Color(0xFF555C69),
        wheelDark = Color(0xFF2A2E37),
        keyIdleBg = Color(0xFF181B21),
        keyIdleBorder = Color(0xFF3B414D),
        keyIdleText = Color(0xFFDDE4EE),
        isDarkFaceplate = true
    )
    MpcFaceplateFinish.GOLD_EDITION -> MpcFinishPalette(
        faceplateTop = Color(0xFFE3C886),
        faceplateMid = Color(0xFFCFAF63),
        faceplateBottom = Color(0xFFB28F42),
        faceplateHighlight = Color(0xFFF7E5B4),
        faceplateShadow = Color(0xFF755B24),
        cheekOuter = Color(0xFF1D1712),
        cheekInner = Color(0xFF2E251D),
        cheekRidge = Color(0xFF100C09),
        silkscreenInk = Color(0xFF1A140D),
        silkscreenMuted = Color(0xFF4D3D26),
        accentStripe = Color(0xFFB3261E),
        accentSecondary = Color(0xFF0F7A6B),
        padWellBg = Color(0xFF19140F),
        padIdleTop = Color(0xFFB5A992),
        padIdleBottom = Color(0xFF92846E),
        padIdleBorder = Color(0xFFCFC3AC),
        padIdleText = Color(0xFF1A140D),
        screwMetalLight = Color(0xFFF3DE9F),
        screwMetalDark = Color(0xFF7E642C),
        knobSkirt = Color(0xFF221B14),
        knobCap = Color(0xFF3A2F22),
        knobPointer = Color(0xFFFCE6A8),
        wheelLight = Color(0xFFF5DF9E),
        wheelMid = Color(0xFFC9A654),
        wheelDark = Color(0xFF816425),
        keyIdleBg = Color(0xFF2C231B),
        keyIdleBorder = Color(0xFF564432),
        keyIdleText = Color(0xFFF5E7C4),
        isDarkFaceplate = false
    )
}

@Immutable
private data class MpcPadSpec(
    val number: Int,
    val label: String,
    val ledColor: Color,
    val band: Int, // 0=sub/bass, 1=mid-low, 2=mid-high, 3=treble/fx
    val seqMask: Int // 16-bit step sequencer trigger mask
)

private val MPC_BANK_NAMES = listOf("A", "B", "C", "D")

private val MPC_BANK_COLORS = listOf(
    Color(0xFFFF4B3E), // Bank A crimson-orange
    Color(0xFF00D4FF), // Bank B cyan
    Color(0xFF34E878), // Bank C emerald
    Color(0xFFFFC107)  // Bank D amber
)

/**
 * 4 banks x 16 authentic MPC sampler pads ordered by pad index 0..15 (Pad 01..Pad 16).
 * Display grid places Pad 13..16 on the top row and Pad 01..04 on the bottom row (iconic MPC layout).
 */
private val MPC_PAD_BANKS: List<List<MpcPadSpec>> = listOf(
    // BANK A: Classic Drum Kit + Chopped Sample Deck
    listOf(
        MpcPadSpec(1, "KICK 808", Color(0xFFFF3B30), 0, 0b0000_0100_0000_0001),
        MpcPadSpec(2, "SNARE", Color(0xFFFF8A00), 1, 0b0001_0000_0001_0000),
        MpcPadSpec(3, "CLAP", Color(0xFFFFCC00), 2, 0b0001_0000_0000_0000),
        MpcPadSpec(4, "HI-HAT", Color(0xFF00E5FF), 3, 0b0101_0101_0101_0101),
        MpcPadSpec(5, "CHOP 1", Color(0xFF34E878), 1, 0b0000_0000_0000_0001),
        MpcPadSpec(6, "CHOP 2", Color(0xFF2CE0A5), 1, 0b0000_0000_0000_1000),
        MpcPadSpec(7, "CHOP 3", Color(0xFF00C2FF), 2, 0b0000_0001_0000_0000),
        MpcPadSpec(8, "CHOP 4", Color(0xFF6B8CFF), 2, 0b0010_0000_0000_0000),
        MpcPadSpec(9, "VOX", Color(0xFFE056FD), 2, 0b0000_0010_0000_0100),
        MpcPadSpec(10, "BASS", Color(0xFFFF5252), 0, 0b0000_0100_0100_0001),
        MpcPadSpec(11, "STAB", Color(0xFFFFD43B), 2, 0b0000_0000_0100_0000),
        MpcPadSpec(12, "PERC", Color(0xFF26DE81), 3, 0b0010_0010_0010_0010),
        MpcPadSpec(13, "OPEN HH", Color(0xFF45AAF2), 3, 0b0100_0000_0100_0000),
        MpcPadSpec(14, "RIMSHOT", Color(0xFFFD9644), 1, 0b0000_1000_0000_0010),
        MpcPadSpec(15, "CRASH", Color(0xFFA55EEA), 3, 0b0000_0000_0000_0001),
        MpcPadSpec(16, "FX", Color(0xFFFF6B81), 3, 0b1000_0000_0000_0000)
    ),
    // BANK B: Boom-Bap & Vinyl Breaks
    listOf(
        MpcPadSpec(1, "SUB KICK", Color(0xFFFF3838), 0, 0b0000_0100_0001_0001),
        MpcPadSpec(2, "CRK SNR", Color(0xFFFF9F1A), 1, 0b0001_0000_0001_0000),
        MpcPadSpec(3, "SHAKER", Color(0xFF32FF7E), 3, 0b1010_1010_1010_1010),
        MpcPadSpec(4, "RIDE", Color(0xFF18DCFF), 3, 0b0001_0001_0001_0001),
        MpcPadSpec(5, "BREAK 1", Color(0xFFFFAF40), 1, 0b0000_0001_0000_0001),
        MpcPadSpec(6, "BREAK 2", Color(0xFFFFFA65), 1, 0b0001_0000_0100_0000),
        MpcPadSpec(7, "HORN", Color(0xFFFF4D4D), 2, 0b0000_0000_0000_0100),
        MpcPadSpec(8, "RHODES", Color(0xFF7EFFF5), 2, 0b0000_0100_0000_0001),
        MpcPadSpec(9, "TOM LO", Color(0xFFFF6B6B), 0, 0b0100_0000_0000_0000),
        MpcPadSpec(10, "TOM HI", Color(0xFFFECA57), 1, 0b0010_0000_0000_0000),
        MpcPadSpec(11, "TAMB", Color(0xFF48DBFB), 3, 0b0001_0100_0001_0100),
        MpcPadSpec(12, "COWBELL", Color(0xFF1DD1A1), 3, 0b0000_1000_0000_1000),
        MpcPadSpec(13, "SCRATCH", Color(0xFFFF9FF3), 2, 0b1000_0000_0010_0000),
        MpcPadSpec(14, "VINYL FX", Color(0xFF54A0FF), 3, 0b0000_0010_0000_0000),
        MpcPadSpec(15, "BASS 2", Color(0xFFEE5253), 0, 0b0000_0001_0000_0100),
        MpcPadSpec(16, "SIREN", Color(0xFFF368E0), 3, 0b0000_0000_1000_0000)
    ),
    // BANK C: Melodic & Synth Stabs
    listOf(
        MpcPadSpec(1, "CHORD 1", Color(0xFF00D2D3), 1, 0b0000_0000_0000_0001),
        MpcPadSpec(2, "CHORD 2", Color(0xFF54A0FF), 1, 0b0000_0000_0001_0000),
        MpcPadSpec(3, "CHORD 3", Color(0xFF5F27CD), 2, 0b0000_0001_0000_0000),
        MpcPadSpec(4, "CHORD 4", Color(0xFFFF6B6B), 2, 0b0001_0000_0000_0000),
        MpcPadSpec(5, "ARP LO", Color(0xFF1DD1A1), 1, 0b0010_0010_0010_0010),
        MpcPadSpec(6, "ARP HI", Color(0xFF48DBFB), 3, 0b0100_0100_0100_0100),
        MpcPadSpec(7, "LEAD 1", Color(0xFFFECA57), 2, 0b0000_1000_0000_0001),
        MpcPadSpec(8, "LEAD 2", Color(0xFFFF9F43), 2, 0b0010_0000_0000_1000),
        MpcPadSpec(9, "PLUCK", Color(0xFF00E5FF), 3, 0b0101_0000_0101_0000),
        MpcPadSpec(10, "WARM PAD", Color(0xFFA29BFE), 1, 0b0000_0001_0000_0001),
        MpcPadSpec(11, "BELL", Color(0xFF81ECEC), 3, 0b0000_0100_0000_0100),
        MpcPadSpec(12, "ORGAN", Color(0xFFFF7675), 2, 0b0001_0000_0100_0000),
        MpcPadSpec(13, "VOX AHH", Color(0xFFFD79A8), 2, 0b0000_0010_0000_0000),
        MpcPadSpec(14, "VOX OOH", Color(0xFFE84393), 2, 0b0010_0000_0000_0000),
        MpcPadSpec(15, "SUB 808", Color(0xFFFF3838), 0, 0b0000_0100_0000_0001),
        MpcPadSpec(16, "RISER", Color(0xFF55EFC4), 3, 0b1000_0000_0000_0000)
    ),
    // BANK D: Dub Studio FX & Foley
    listOf(
        MpcPadSpec(1, "TAPE STP", Color(0xFFFF5252), 0, 0b0000_0000_0000_0001),
        MpcPadSpec(2, "REWIND", Color(0xFFFFB142), 2, 0b0001_0000_0000_0000),
        MpcPadSpec(3, "DUB DLY", Color(0xFF33D9B2), 2, 0b0000_0100_0000_0100),
        MpcPadSpec(4, "LASER", Color(0xFF34ACE0), 3, 0b0010_0000_0010_0000),
        MpcPadSpec(5, "IMPACT", Color(0xFFFF3F34), 0, 0b0000_0000_0000_0001),
        MpcPadSpec(6, "DROP", Color(0xFFFF5E57), 0, 0b0000_0001_0000_0000),
        MpcPadSpec(7, "SWEEP", Color(0xFF0BE881), 3, 0b0100_0000_0100_0000),
        MpcPadSpec(8, "AIRHORN", Color(0xFFFFDD59), 2, 0b0000_0000_1000_0000),
        MpcPadSpec(9, "BONGO L", Color(0xFFFFA801), 1, 0b0001_0010_0001_0010),
        MpcPadSpec(10, "BONGO H", Color(0xFFFFD32A), 1, 0b0100_1000_0100_1000),
        MpcPadSpec(11, "SNAP", Color(0xFF00D8D6), 3, 0b0001_0000_0001_0000),
        MpcPadSpec(12, "CLICK", Color(0xFF4BCFFA), 3, 0b1010_1010_1010_1010),
        MpcPadSpec(13, "RAIN", Color(0xFF575FCF), 3, 0b0011_0011_0011_0011),
        MpcPadSpec(14, "CROWD", Color(0xFFEF5777), 2, 0b0000_1000_0000_0000),
        MpcPadSpec(15, "GHOST", Color(0xFF9C88FF), 2, 0b0100_0000_0000_0010),
        MpcPadSpec(16, "OUTRO", Color(0xFF7BED9F), 3, 0b1000_0000_0000_0000)
    )
)

/**
 * Photorealistic MPC2000XL / MPC3000 studio sampler workstation stage.
 * Features interactive faceplate finishes, tilted cyan backlit dot-matrix LCD with live waveform &
 * 16-bar FFT spectrum, 16 velocity-sensitive pressure-lit rubber drum pads synced to BPM & live
 * audio bands, brushed aluminum data wheel, 4 Q-Link rotary knobs, and glowing Bank/Function keys.
 */
@Composable
fun BounzeStudioMpcDrumMachineStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    bpm: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    val monoFont = tokens.monoFont
    val displayFont = tokens.displayFont

    // Hardware edition & LCD page state
    var finish by remember { mutableStateOf(MpcFaceplateFinish.STUDIO_CREAM) }
    val palette = remember(finish) { paletteForMpcFinish(finish) }
    var lcdPage by remember { mutableStateOf(MpcLcdPage.WAVE_FFT) }

    // Sampler workstation interactive state
    var activeBank by remember { mutableIntStateOf(0) } // 0..3 => Bank A..D
    var is16Level by remember { mutableStateOf(false) }
    var isFullLevel by remember { mutableStateOf(true) }
    var isNoteRepeat by remember { mutableStateOf(false) }
    var swingPercent by remember { mutableIntStateOf(54) }
    var dataWheelAngle by remember { mutableFloatStateOf(28f) }

    // 4 Q-Link rotary knob normalized values (0f..1f)
    var qTune by remember { mutableFloatStateOf(0.50f) }
    var qFilter by remember { mutableFloatStateOf(0.76f) }
    var qDecay by remember { mutableFloatStateOf(0.62f) }
    var qDrive by remember { mutableFloatStateOf(0.38f) }

    // Last interacted parameter / pad readout for the LCD status bar
    var lastTrigPadIndex by remember { mutableIntStateOf(0) }
    var lastTrigLabel by remember { mutableStateOf("A01 KICK 808") }
    var lastTrigVelocity by remember { mutableIntStateOf(112) }
    var lcdStatusOverride by remember { mutableStateOf<String?>(null) }
    var statusOverrideTimer by remember { mutableFloatStateOf(0f) }

    // High-frequency animation arrays (zero GC churn per frame)
    val padManualGlow = remember { FloatArray(16) { 0f } }
    val padAutoGlow = remember { FloatArray(16) { 0f } }
    val padPressDepth = remember { FloatArray(16) { 0f } }
    val fftPeakHold = remember { FloatArray(16) { 0f } }
    val fftSmoothed = remember { FloatArray(16) { 0f } }

    var velocityMeter by remember { mutableFloatStateOf(0.24f) }
    var sequencerStep by remember { mutableIntStateOf(0) }
    var sequencerBar by remember { mutableIntStateOf(1) }
    var beatFlash by remember { mutableFloatStateOf(0f) }
    var waveScrollPhase by remember { mutableFloatStateOf(0f) }
    var frameTick by remember { mutableIntStateOf(0) }

    // Keep latest inputs accessible inside the 60fps loop
    val latestTelemetry by rememberUpdatedState(telemetry)
    val latestPlaying by rememberUpdatedState(isPlaying)
    val latestBpm by rememberUpdatedState(bpm.coerceIn(55, 220))
    val latestBank by rememberUpdatedState(activeBank)
    val latestNoteRepeat by rememberUpdatedState(isNoteRepeat)
    val latestLastPad by rememberUpdatedState(lastTrigPadIndex)
    val latestFullLevel by rememberUpdatedState(isFullLevel)

    // Trigger helper for manual pad hits
    val triggerPad: (Int, Float) -> Unit = { padIdx, hitVelNorm ->
        val safeIdx = padIdx.coerceIn(0, 15)
        val velNorm = if (isFullLevel) 1f else hitVelNorm.coerceIn(0.35f, 1f)
        val velMidi = (velNorm * 127f).roundToInt().coerceIn(24, 127)
        val bankPads = MPC_PAD_BANKS[activeBank]
        val spec = bankPads[safeIdx]
        padManualGlow[safeIdx] = 1f
        padPressDepth[safeIdx] = 1f
        lastTrigPadIndex = safeIdx
        lastTrigVelocity = velMidi
        val padCode = "${MPC_BANK_NAMES[activeBank]}${String.format(Locale.US, "%02d", spec.number)}"
        lastTrigLabel = "$padCode ${spec.label}"
        velocityMeter = max(velocityMeter, velNorm)
        lcdStatusOverride = "TRIG $padCode ${spec.label} [V:$velMidi]"
        statusOverrideTimer = 2.4f
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    // 60fps studio clock, pad halo decay, FFT peak hold & BPM sequencer loop
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        var stepAccumSec = 0f
        var currentStep = 0
        var currentBar = 1
        while (true) {
            withFrameNanos { now ->
                val dt = if (lastNanos == 0L) 0.016f
                else ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = now

                val t = latestTelemetry
                val playing = latestPlaying
                val safeBpm = latestBpm.toFloat()
                val stepDurSec = 60f / (safeBpm * 4f) // 16th note duration

                // Status override decay
                if (statusOverrideTimer > 0f) {
                    statusOverrideTimer = (statusOverrideTimer - dt).coerceAtLeast(0f)
                    if (statusOverrideTimer <= 0f) {
                        lcdStatusOverride = null
                    }
                }

                // Step sequencer clock advance
                var stepped = false
                if (playing) {
                    waveScrollPhase = (waveScrollPhase + dt * (1.8f + t.overallEnergy * 2.4f)) % 1000f
                    stepAccumSec += dt
                    if (stepAccumSec >= stepDurSec) {
                        stepAccumSec -= stepDurSec
                        currentStep = (currentStep + 1) % 16
                        if (currentStep == 0) {
                            currentBar = (currentBar % 99) + 1
                        }
                        sequencerStep = currentStep
                        sequencerBar = currentBar
                        stepped = true
                        if (currentStep % 4 == 0) {
                            beatFlash = 1f
                        }
                    }
                } else {
                    waveScrollPhase = (waveScrollPhase + dt * 0.25f) % 1000f
                }

                // Decay beat flash & velocity meter
                beatFlash = max(beatFlash - dt * 4.5f, if (playing) t.beatPulse * 0.9f else 0f)
                val targetAudioVel = if (playing) {
                    (t.peakLevel * 0.85f + t.beatPulse * 0.35f).coerceIn(0f, 1f)
                } else 0.06f
                velocityMeter = max(velocityMeter - dt * 1.9f, targetAudioVel)

                // Update 16-pad organic illumination + manual halo decay
                val bankPads = MPC_PAD_BANKS[latestBank]
                val bass = t.bassEnergy.coerceIn(0f, 1f)
                val sub = t.subBassEnergy.coerceIn(0f, 1f)
                val mid = t.midEnergy.coerceIn(0f, 1f)
                val treble = t.trebleEnergy.coerceIn(0f, 1f)
                val beat = t.beatPulse.coerceIn(0f, 1f)

                for (i in 0 until 16) {
                    // Smooth decay of user tap halo & press depth
                    padManualGlow[i] = (padManualGlow[i] - dt * 2.15f).coerceAtLeast(0f)
                    padPressDepth[i] = (padPressDepth[i] - dt * 8.5f).coerceAtLeast(0f)

                    // Note repeat pulses the last tapped pad every 16th note while playing
                    if (stepped && latestNoteRepeat && i == latestLastPad) {
                        padManualGlow[i] = if (latestFullLevel) 1f else 0.88f
                        velocityMeter = max(velocityMeter, if (latestFullLevel) 0.98f else 0.84f)
                    }

                    // Organic sequencer + audio-band illumination while playing
                    if (playing) {
                        val spec = bankPads[i]
                        val stepBit = (spec.seqMask shr currentStep) and 1
                        val bandEnergy = when (spec.band) {
                            0 -> max(bass, sub)
                            1 -> (bass * 0.35f + mid * 0.75f).coerceIn(0f, 1f)
                            2 -> (mid * 0.7f + treble * 0.35f).coerceIn(0f, 1f)
                            else -> treble
                        }
                        val binVal = if (t.fftBins.isNotEmpty()) {
                            t.fftBins[(i * 2) % t.fftBins.size].coerceIn(0f, 1f)
                        } else bandEnergy

                        val targetAuto = when {
                            stepped && stepBit == 1 -> (0.62f + bandEnergy * 0.38f + beat * 0.25f).coerceIn(0f, 1f)
                            stepBit == 1 -> (0.28f + bandEnergy * 0.55f + binVal * 0.25f).coerceIn(0f, 1f)
                            else -> (bandEnergy * 0.32f + binVal * 0.28f - 0.14f).coerceIn(0f, 0.72f)
                        }
                        if (targetAuto > padAutoGlow[i]) {
                            padAutoGlow[i] = lerpFloat(padAutoGlow[i], targetAuto, (dt * 18f).coerceAtMost(1f))
                        } else {
                            padAutoGlow[i] = (padAutoGlow[i] - dt * 2.9f).coerceAtLeast(targetAuto * 0.35f)
                        }
                    } else {
                        padAutoGlow[i] = (padAutoGlow[i] - dt * 3.5f).coerceAtLeast(0f)
                    }
                }

                // Update 16-bar mini FFT spectrum + peak-hold dots
                val bins = t.fftBins
                for (i in 0 until 16) {
                    val rawBin = if (playing) {
                        val b0 = bins.getOrElse(i * 2) { 0f }
                        val b1 = bins.getOrElse(i * 2 + 1) { b0 }
                        val measured = ((b0 + b1) * 0.5f).coerceIn(0f, 1f)
                        // Subtle floor vitality if telemetry is quiet during playback
                        val floorRipple = (0.08f + 0.06f * sin(waveScrollPhase * 2.2f + i * 0.55f)) *
                            (0.4f + t.overallEnergy)
                        max(measured, floorRipple.coerceIn(0f, 0.22f))
                    } else {
                        0.03f
                    }
                    fftSmoothed[i] = if (rawBin > fftSmoothed[i]) {
                        lerpFloat(fftSmoothed[i], rawBin, (dt * 22f).coerceAtMost(1f))
                    } else {
                        (fftSmoothed[i] - dt * 1.9f).coerceAtLeast(rawBin)
                    }
                    if (fftSmoothed[i] >= fftPeakHold[i]) {
                        fftPeakHold[i] = fftSmoothed[i]
                    } else {
                        fftPeakHold[i] = (fftPeakHold[i] - dt * 0.52f).coerceAtLeast(fftSmoothed[i])
                    }
                }

                frameTick = (frameTick + 1) and 0x7FFFFFFF
            }
        }
    }

    // Smooth animated transition of outer chassis tone when switching finishes
    val animFaceTop by animateColorAsState(palette.faceplateTop, tween(280), label = "mpcTop")
    val animFaceBot by animateColorAsState(palette.faceplateBottom, tween(280), label = "mpcBot")

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top hardware finish micro-switch bar
        MpcFinishSelectorStrip(
            selected = finish,
            onSelect = { next ->
                finish = next
                lcdStatusOverride = "FINISH: ${next.label}"
                statusOverrideTimer = 1.8f
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
            monoFont = monoFont
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Main MPC-3000XL Hardware Chassis with Rubber Side Cheeks & Powder-Coated Faceplate
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(18.dp),
                    ambientColor = Color.Black.copy(alpha = 0.55f),
                    spotColor = Color.Black.copy(alpha = 0.65f)
                )
                .clip(RoundedCornerShape(18.dp))
                .background(palette.cheekOuter)
        ) {
            // Photorealistic aluminum faceplate, angled rubber side cheeks, grain, vents, & screws
            Canvas(modifier = Modifier.matchParentSize()) {
                drawMpcChassisAndFaceplate(
                    palette = palette.copy(
                        faceplateTop = animFaceTop,
                        faceplateBottom = animFaceBot
                    )
                )
            }

            // Inner Faceplate Content inside the rubber side cheeks
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                // Top Silkscreen Header + Stereo Output LED Ladder
                MpcTopHeaderStrip(
                    palette = palette,
                    telemetry = telemetry,
                    isPlaying = isPlaying,
                    beatFlash = beatFlash,
                    frameTick = frameTick,
                    displayFont = displayFont,
                    monoFont = monoFont
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Tilted Recessed Cobalt-Cyan Backlit Dot-Matrix LCD Screen
                MpcTiltedBacklitLcd(
                    track = track,
                    telemetry = telemetry,
                    palette = palette,
                    lcdPage = lcdPage,
                    isPlaying = isPlaying,
                    bpm = bpm.coerceIn(55, 220),
                    swingPercent = swingPercent,
                    activeBank = activeBank,
                    is16Level = is16Level,
                    isFullLevel = isFullLevel,
                    isNoteRepeat = isNoteRepeat,
                    sequencerStep = sequencerStep,
                    sequencerBar = sequencerBar,
                    velocityMeter = velocityMeter,
                    lastTrigLabel = lastTrigLabel,
                    lastTrigVelocity = lastTrigVelocity,
                    statusOverride = lcdStatusOverride,
                    fftSmoothed = fftSmoothed,
                    fftPeakHold = fftPeakHold,
                    waveScrollPhase = waveScrollPhase,
                    frameTick = frameTick,
                    monoFont = monoFont,
                    onCyclePage = {
                        val pages = MpcLcdPage.entries
                        lcdPage = pages[(lcdPage.ordinal + 1) % pages.size]
                        lcdStatusOverride = "LCD: ${lcdPage.label}"
                        statusOverrideTimer = 1.6f
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Lower Studio Deck: Left 4x4 Interactive Velocity Pad Matrix + Right Control Column
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    // LEFT (62%): 4x4 Iconic Velocity-Sensitive Pressure-Lit Drum Pad Grid
                    Column(
                        modifier = Modifier.weight(0.62f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "16 VELOCITY / PRESSURE PADS",
                                color = palette.silkscreenInk,
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = monoFont,
                                letterSpacing = 0.7.sp
                            )
                            Text(
                                text = "BANK ${MPC_BANK_NAMES[activeBank]}",
                                color = palette.accentStripe,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = monoFont
                            )
                        }

                        Spacer(modifier = Modifier.height(3.dp))

                        MpcDrumPadMatrix4x4(
                            palette = palette,
                            activeBank = activeBank,
                            is16Level = is16Level,
                            padManualGlow = padManualGlow,
                            padAutoGlow = padAutoGlow,
                            padPressDepth = padPressDepth,
                            frameTick = frameTick,
                            monoFont = monoFont,
                            onPadHit = triggerPad
                        )
                    }

                    // RIGHT (38%): 4 Q-Link Knobs + Brushed Aluminum Data Wheel + Bank & Function Keys
                    Column(
                        modifier = Modifier.weight(0.38f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // 2x2 Q-Link Studio Rotary Knobs (TUNE, FILTER, DECAY, DRIVE)
                        Text(
                            text = "Q-LINK REALTIME",
                            color = palette.silkscreenInk,
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = monoFont,
                            letterSpacing = 0.6.sp,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            MpcRotaryQLinkKnob(
                                label = "TUNE",
                                value = qTune,
                                accentColor = palette.accentStripe,
                                palette = palette,
                                monoFont = monoFont,
                                onValueChange = { v ->
                                    qTune = v
                                    val semi = ((v - 0.5f) * 24f).roundToInt()
                                    val sign = if (semi >= 0) "+" else ""
                                    lcdStatusOverride = "Q-LINK TUNE: ${sign}${semi} ST"
                                    statusOverrideTimer = 1.6f
                                }
                            )
                            MpcRotaryQLinkKnob(
                                label = "FILTER",
                                value = qFilter,
                                accentColor = Color(0xFF00D4FF),
                                palette = palette,
                                monoFont = monoFont,
                                onValueChange = { v ->
                                    qFilter = v
                                    val hz = (180f * (100f).pow(v)).roundToInt()
                                    lcdStatusOverride = "Q-LINK LPF: ${hz} Hz"
                                    statusOverrideTimer = 1.6f
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            MpcRotaryQLinkKnob(
                                label = "DECAY",
                                value = qDecay,
                                accentColor = Color(0xFF34E878),
                                palette = palette,
                                monoFont = monoFont,
                                onValueChange = { v ->
                                    qDecay = v
                                    lcdStatusOverride = "Q-LINK DECAY: ${(v * 100f).roundToInt()}%"
                                    statusOverrideTimer = 1.6f
                                }
                            )
                            MpcRotaryQLinkKnob(
                                label = "DRIVE",
                                value = qDrive,
                                accentColor = palette.accentSecondary,
                                palette = palette,
                                monoFont = monoFont,
                                onValueChange = { v ->
                                    qDrive = v
                                    lcdStatusOverride = "Q-LINK DRIVE: +${String.format(Locale.US, "%.1f", v * 12f)}dB"
                                    statusOverrideTimer = 1.6f
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Brushed Aluminum Data Entry Jog Wheel with Concave Finger Dimple
                        MpcDataEntryJogWheel(
                            angleDeg = dataWheelAngle,
                            palette = palette,
                            monoFont = monoFont,
                            onRotateDelta = { deltaDeg ->
                                dataWheelAngle = (dataWheelAngle + deltaDeg) % 360f
                                val nextSwing = (swingPercent + if (deltaDeg > 0f) 1 else -1).coerceIn(50, 75)
                                if (nextSwing != swingPercent) {
                                    swingPercent = nextSwing
                                    lcdStatusOverride = "TIMING SWING: $nextSwing%"
                                    statusOverrideTimer = 1.6f
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Bank A / B / C / D Rubber Keys with Status LEDs
                        Text(
                            text = "PAD BANK",
                            color = palette.silkscreenMuted,
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = monoFont,
                            letterSpacing = 0.7.sp
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            for (b in 0 until 4) {
                                MpcIlluminatedRubberKey(
                                    label = MPC_BANK_NAMES[b],
                                    isActive = activeBank == b,
                                    ledColor = MPC_BANK_COLORS[b],
                                    palette = palette,
                                    monoFont = monoFont,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        activeBank = b
                                        lcdStatusOverride = "ACTIVE BANK: ${MPC_BANK_NAMES[b]}"
                                        statusOverrideTimer = 1.6f
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Performance Mode Glowing Rubber Keys (16-LEVEL, FULL LEVEL, NOTE REPEAT)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            MpcIlluminatedRubberKey(
                                label = "16 LEVEL",
                                isActive = is16Level,
                                ledColor = Color(0xFFFFC107),
                                palette = palette,
                                monoFont = monoFont,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    is16Level = !is16Level
                                    lcdStatusOverride = if (is16Level) "16-LEVEL: VELOCITY SCALE" else "16-LEVEL: OFF"
                                    statusOverrideTimer = 1.8f
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            )
                            MpcIlluminatedRubberKey(
                                label = "FULL LEVEL",
                                isActive = isFullLevel,
                                ledColor = Color(0xFFFF3B30),
                                palette = palette,
                                monoFont = monoFont,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    isFullLevel = !isFullLevel
                                    lcdStatusOverride = if (isFullLevel) "FULL LEVEL: MAX 127" else "FULL LEVEL: DYNAMIC"
                                    statusOverrideTimer = 1.8f
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            )
                            MpcIlluminatedRubberKey(
                                label = "NOTE REPEAT",
                                isActive = isNoteRepeat,
                                ledColor = Color(0xFF00E676),
                                palette = palette,
                                monoFont = monoFont,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    isNoteRepeat = !isNoteRepeat
                                    lcdStatusOverride = if (isNoteRepeat) "NOTE REPEAT: 1/16 LOCK" else "NOTE REPEAT: OFF"
                                    statusOverrideTimer = 1.8f
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Bottom 16-Step Sequencer LED Strip & Studio Silkscreen Footer
                MpcStepSequencerFooterStrip(
                    palette = palette,
                    sequencerStep = sequencerStep,
                    isPlaying = isPlaying,
                    beatFlash = beatFlash,
                    track = track,
                    monoFont = monoFont
                )
            }
        }
    }
}

@Composable
private fun MpcFinishSelectorStrip(
    selected: MpcFaceplateFinish,
    onSelect: (MpcFaceplateFinish) -> Unit,
    monoFont: FontFamily
) {
    val tokens = LocalOrngTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MpcFaceplateFinish.entries.forEach { edition ->
            val isSelected = edition == selected
            val chipBg = when {
                isSelected && edition == MpcFaceplateFinish.STUDIO_CREAM -> Color(0xFFE6DFD1)
                isSelected && edition == MpcFaceplateFinish.GRAPHITE_PRO -> Color(0xFF232730)
                isSelected && edition == MpcFaceplateFinish.GOLD_EDITION -> Color(0xFFD5B66B)
                else -> tokens.palette.surface2.copy(alpha = 0.72f)
            }
            val chipText = when {
                isSelected && edition == MpcFaceplateFinish.GRAPHITE_PRO -> Color(0xFF00D4FF)
                isSelected -> Color(0xFF1A1815)
                else -> tokens.palette.inkMuted
            }
            val chipBorder = if (isSelected) {
                if (edition == MpcFaceplateFinish.GRAPHITE_PRO) Color(0xFF00D4FF) else Color(0xFF23252A)
            } else {
                tokens.palette.borderColor.copy(alpha = 0.45f)
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(chipBg)
                    .border(1.dp, chipBorder, RoundedCornerShape(6.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelect(edition) }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = edition.label,
                    color = chipText,
                    fontSize = 8.5.sp,
                    fontWeight = if (isSelected) FontWeight.Black else FontWeight.SemiBold,
                    fontFamily = monoFont,
                    letterSpacing = 0.6.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Draws the full MPC chassis: rubberized side cheeks with grip grooves, powder-coated/anodized
 * aluminum faceplate with vertical satin sheen, subtle brushed micro-grain, recessed chassis vents,
 * and 4 corner machined Phillips-head screws with specular metallic reflections.
 */
private fun DrawScope.drawMpcChassisAndFaceplate(palette: MpcFinishPalette) {
    val w = size.width
    val h = size.height
    val cheekW = 11.dp.toPx()

    // 1. Angled rubberized side cheeks (full backing)
    drawRect(
        brush = Brush.horizontalGradient(
            0f to palette.cheekRidge,
            0.03f to palette.cheekInner,
            0.05f to palette.cheekOuter,
            0.95f to palette.cheekOuter,
            0.97f to palette.cheekInner,
            1f to palette.cheekRidge
        )
    )

    // Left & right cheek horizontal grip ridges
    val ridgeSpacing = 9.dp.toPx()
    var ry = 20.dp.toPx()
    while (ry < h - 20.dp.toPx()) {
        drawLine(
            color = Color.White.copy(alpha = 0.05f),
            start = Offset(2.dp.toPx(), ry),
            end = Offset(cheekW - 2.dp.toPx(), ry),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = Color.Black.copy(alpha = 0.45f),
            start = Offset(2.dp.toPx(), ry + 1.5.dp.toPx()),
            end = Offset(cheekW - 2.dp.toPx(), ry + 1.5.dp.toPx()),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = Color.White.copy(alpha = 0.05f),
            start = Offset(w - cheekW + 2.dp.toPx(), ry),
            end = Offset(w - 2.dp.toPx(), ry),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = Color.Black.copy(alpha = 0.45f),
            start = Offset(w - cheekW + 2.dp.toPx(), ry + 1.5.dp.toPx()),
            end = Offset(w - 2.dp.toPx(), ry + 1.5.dp.toPx()),
            strokeWidth = 1.dp.toPx()
        )
        ry += ridgeSpacing
    }

    // 2. Main recessed powder-coated / anodized aluminum faceplate
    val plateLeft = cheekW
    val plateTop = 3.dp.toPx()
    val plateW = w - cheekW * 2f
    val plateH = h - 6.dp.toPx()
    val corner = CornerRadius(8.dp.toPx(), 8.dp.toPx())

    drawRoundRect(
        brush = Brush.verticalGradient(
            0f to palette.faceplateTop,
            0.48f to palette.faceplateMid,
            1f to palette.faceplateBottom
        ),
        topLeft = Offset(plateLeft, plateTop),
        size = Size(plateW, plateH),
        cornerRadius = corner
    )

    // Subtle horizontal brushed-aluminum satin grain bands
    clipRect(plateLeft, plateTop, plateLeft + plateW, plateTop + plateH) {
        val grainStep = 3.dp.toPx()
        var gy = plateTop
        var idx = 0
        while (gy < plateTop + plateH) {
            val alpha = if (idx % 3 == 0) 0.025f else 0.012f
            val color = if (idx % 2 == 0) Color.White.copy(alpha = alpha) else Color.Black.copy(alpha = alpha)
            drawLine(
                color = color,
                start = Offset(plateLeft, gy),
                end = Offset(plateLeft + plateW, gy),
                strokeWidth = 0.8.dp.toPx()
            )
            gy += grainStep
            idx++
        }

        // Studio diagonal ambient specular reflection
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    palette.faceplateHighlight.copy(alpha = 0.22f),
                    Color.Transparent,
                    palette.faceplateShadow.copy(alpha = 0.16f)
                ),
                start = Offset(plateLeft, plateTop),
                end = Offset(plateLeft + plateW, plateTop + plateH)
            ),
            topLeft = Offset(plateLeft, plateTop),
            size = Size(plateW, plateH)
        )
    }

    // Chamfered aluminum faceplate bevel outline
    drawRoundRect(
        color = palette.faceplateHighlight.copy(alpha = 0.65f),
        topLeft = Offset(plateLeft + 0.8.dp.toPx(), plateTop + 0.8.dp.toPx()),
        size = Size(plateW - 1.6.dp.toPx(), plateH - 1.6.dp.toPx()),
        cornerRadius = corner,
        style = Stroke(width = 1.dp.toPx())
    )
    drawRoundRect(
        color = palette.faceplateShadow.copy(alpha = 0.7f),
        topLeft = Offset(plateLeft, plateTop),
        size = Size(plateW, plateH),
        cornerRadius = corner,
        style = Stroke(width = 1.2.dp.toPx())
    )

    // Classic studio silkscreen accent stripe under the header
    val stripeY = plateTop + 31.dp.toPx()
    drawLine(
        color = palette.accentStripe.copy(alpha = 0.85f),
        start = Offset(plateLeft + 10.dp.toPx(), stripeY),
        end = Offset(plateLeft + plateW - 10.dp.toPx(), stripeY),
        strokeWidth = 1.5.dp.toPx()
    )
    drawLine(
        color = palette.accentSecondary.copy(alpha = 0.75f),
        start = Offset(plateLeft + 10.dp.toPx(), stripeY + 2.5.dp.toPx()),
        end = Offset(plateLeft + plateW * 0.42f, stripeY + 2.5.dp.toPx()),
        strokeWidth = 1.dp.toPx()
    )

    // 4 Corner recessed Phillips chassis screws
    val screwR = 3.2.dp.toPx()
    val insetX = plateLeft + 6.5.dp.toPx()
    val rightX = plateLeft + plateW - 6.5.dp.toPx()
    val topY = plateTop + 7.dp.toPx()
    val botY = plateTop + plateH - 7.dp.toPx()
    val screwCenters = listOf(
        Offset(insetX, topY),
        Offset(rightX, topY),
        Offset(insetX, botY),
        Offset(rightX, botY)
    )
    screwCenters.forEachIndexed { i, c ->
        drawRecessedPhillipsScrew(
            center = c,
            radius = screwR,
            lightColor = palette.screwMetalLight,
            darkColor = palette.screwMetalDark,
            angleDeg = 18f + i * 29f
        )
    }
}

private fun DrawScope.drawRecessedPhillipsScrew(
    center: Offset,
    radius: Float,
    lightColor: Color,
    darkColor: Color,
    angleDeg: Float
) {
    // Countersunk shadow well
    drawCircle(
        color = Color.Black.copy(alpha = 0.42f),
        radius = radius * 1.18f,
        center = center + Offset(0.4f, 0.7f)
    )
    // Machined domed head
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(lightColor, darkColor),
            center = center - Offset(radius * 0.35f, radius * 0.35f),
            radius = radius * 1.35f
        ),
        radius = radius,
        center = center
    )
    // Cross slot
    rotate(degrees = angleDeg, pivot = center) {
        val arm = radius * 0.62f
        drawLine(
            color = Color(0xFF14161A).copy(alpha = 0.82f),
            start = Offset(center.x - arm, center.y),
            end = Offset(center.x + arm, center.y),
            strokeWidth = radius * 0.28f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFF14161A).copy(alpha = 0.82f),
            start = Offset(center.x, center.y - arm),
            end = Offset(center.x, center.y + arm),
            strokeWidth = radius * 0.28f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun MpcTopHeaderStrip(
    palette: MpcFinishPalette,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    beatFlash: Float,
    frameTick: Int,
    displayFont: FontFamily,
    monoFont: FontFamily
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Brand Silkscreen
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "BOUNZE!",
                    color = palette.accentSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = displayFont,
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "MPC-3000XL",
                    color = palette.silkscreenInk,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = monoFont,
                    letterSpacing = 0.5.sp
                )
            }
            Text(
                text = "MIDI PRODUCTION CENTER • 32-BIT SAMPLER",
                color = palette.silkscreenMuted,
                fontSize = 6.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = monoFont,
                letterSpacing = 0.5.sp
            )
        }

        // Right Stereo Output LED Ladder + Beat Sync LED
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Live Beat Sync Pulse LED
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(
                        lerp(
                            Color(0xFF361210),
                            Color(0xFFFF3B30),
                            if (isPlaying) (0.25f + beatFlash * 0.75f).coerceIn(0f, 1f) else 0.12f
                        )
                    )
                    .border(0.8.dp, Color.Black.copy(alpha = 0.6f), CircleShape)
            )

            // Recessed L/R Stereo Peak LED Ladder
            Canvas(
                modifier = Modifier
                    .width(74.dp)
                    .height(14.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF121418))
            ) {
                @Suppress("UNUSED_VARIABLE")
                val tick = frameTick
                val segs = 10
                val padX = 3.dp.toPx()
                val gap = 1.5.dp.toPx()
                val segW = (size.width - padX * 2f - gap * (segs - 1)) / segs
                val segH = (size.height - 5.dp.toPx()) / 2f
                val leftLvl = if (isPlaying) telemetry.leftVu.coerceIn(0f, 1f) else 0.04f
                val rightLvl = if (isPlaying) telemetry.rightVu.coerceIn(0f, 1f) else 0.04f

                for (i in 0 until segs) {
                    val threshold = (i + 1) / segs.toFloat()
                    val litColor = when {
                        i >= 8 -> Color(0xFFFF3B30)
                        i >= 6 -> Color(0xFFFFC107)
                        else -> Color(0xFF00E676)
                    }
                    val dimColor = litColor.copy(alpha = 0.16f)
                    val x = padX + i * (segW + gap)

                    drawRoundRect(
                        color = if (leftLvl >= threshold - 0.05f) litColor else dimColor,
                        topLeft = Offset(x, 2.dp.toPx()),
                        size = Size(segW, segH),
                        cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                    )
                    drawRoundRect(
                        color = if (rightLvl >= threshold - 0.05f) litColor else dimColor,
                        topLeft = Offset(x, 3.dp.toPx() + segH),
                        size = Size(segW, segH),
                        cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                    )
                }
            }
        }
    }
}

/**
 * Iconic tilted recessed cobalt-cyan backlit dot-matrix LCD display.
 * Renders live scrolling audio waveform, 16-bar mini FFT spectrum with peak-hold dots,
 * BPM/Swing/Bank/Bar readouts, live velocity meter, and a framed album artwork thumbnail.
 */
@Composable
private fun MpcTiltedBacklitLcd(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    palette: MpcFinishPalette,
    lcdPage: MpcLcdPage,
    isPlaying: Boolean,
    bpm: Int,
    swingPercent: Int,
    activeBank: Int,
    is16Level: Boolean,
    isFullLevel: Boolean,
    isNoteRepeat: Boolean,
    sequencerStep: Int,
    sequencerBar: Int,
    velocityMeter: Float,
    lastTrigLabel: String,
    lastTrigVelocity: Int,
    statusOverride: String?,
    fftSmoothed: FloatArray,
    fftPeakHold: FloatArray,
    waveScrollPhase: Float,
    frameTick: Int,
    monoFont: FontFamily,
    onCyclePage: () -> Unit
) {
    val lcdBgTop = Color(0xFF0B4670)
    val lcdBgMid = Color(0xFF105D91)
    val lcdBgBot = Color(0xFF0A3D63)
    val lcdInkBright = Color(0xFFD6F7FF)
    val lcdInkMid = Color(0xFF7CE0FF)
    val lcdInkDim = Color(0xFF2882B3)

    // Outer recessed tilt bezel hood
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF111317), Color(0xFF22262E), Color(0xFF14171C))
                )
            )
            .border(
                width = 1.5.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.Black.copy(alpha = 0.85f),
                        palette.faceplateHighlight.copy(alpha = 0.55f)
                    )
                ),
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onCyclePage
            )
            .padding(6.dp)
    ) {
        // Inner cyan backlit dot-matrix LCD glass panel
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(
                    Brush.verticalGradient(listOf(lcdBgTop, lcdBgMid, lcdBgBot))
                )
                .border(1.dp, Color(0xFF06253D), RoundedCornerShape(5.dp))
        ) {
            // Backlit LCD Canvas: dot-matrix grid, waveform, 16-bar FFT, mixer VU, velocity meter, glass sheen
            Canvas(modifier = Modifier.fillMaxSize()) {
                @Suppress("UNUSED_VARIABLE")
                val tick = frameTick
                val w = size.width
                val h = size.height

                // Backlight radial center glow
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF2CB5E8).copy(alpha = 0.24f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.45f, h * 0.5f),
                        radius = w * 0.65f
                    )
                )

                // Top & bottom LCD divider rules
                val topBarH = 19.dp.toPx()
                val botBarY = h - 18.dp.toPx()
                drawLine(
                    color = lcdInkMid.copy(alpha = 0.55f),
                    start = Offset(6.dp.toPx(), topBarH),
                    end = Offset(w - 6.dp.toPx(), topBarH),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = lcdInkMid.copy(alpha = 0.45f),
                    start = Offset(6.dp.toPx(), botBarY),
                    end = Offset(w - 6.dp.toPx(), botBarY),
                    strokeWidth = 1.dp.toPx()
                )

                // Right column vertical divider (separates wave/FFT from artwork & velocity meter)
                val rightColX = w - 92.dp.toPx()
                drawLine(
                    color = lcdInkDim.copy(alpha = 0.65f),
                    start = Offset(rightColX, topBarH + 2.dp.toPx()),
                    end = Offset(rightColX, botBarY - 2.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )

                val graphLeft = 7.dp.toPx()
                val graphRight = rightColX - 6.dp.toPx()
                val graphW = (graphRight - graphLeft).coerceAtLeast(40f)
                val graphTop = topBarH + 4.dp.toPx()
                val graphBot = botBarY - 4.dp.toPx()
                val graphH = (graphBot - graphTop).coerceAtLeast(30f)

                when (lcdPage) {
                    MpcLcdPage.WAVE_FFT -> {
                        // Upper half: Scrolling live audio waveform
                        val waveH = graphH * 0.46f
                        val waveCenterY = graphTop + waveH * 0.5f
                        drawLine(
                            color = lcdInkDim.copy(alpha = 0.55f),
                            start = Offset(graphLeft, waveCenterY),
                            end = Offset(graphRight, waveCenterY),
                            strokeWidth = 0.8.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
                        )

                        val samples = telemetry.waveform
                        val count = max(samples.size, 32)
                        val wavePath = Path()
                        for (i in 0 until count) {
                            val frac = i / (count - 1f)
                            val x = graphLeft + frac * graphW
                            val rawSample = if (samples.isNotEmpty()) {
                                samples[(i + (waveScrollPhase * 8f).toInt()) % samples.size]
                            } else 0f
                            val synthetic = if (isPlaying) {
                                sin(waveScrollPhase * 5.2f + i * 0.62f) *
                                    (0.14f + telemetry.overallEnergy * 0.42f)
                            } else {
                                sin(waveScrollPhase * 1.4f + i * 0.3f) * 0.04f
                            }
                            val v = (rawSample * 0.82f + synthetic * 0.48f).coerceIn(-1f, 1f)
                            val y = waveCenterY - v * (waveH * 0.46f)
                            if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                        }
                        drawPath(
                            path = wavePath,
                            color = lcdInkBright,
                            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Square, join = StrokeJoin.Miter)
                        )

                        // Playhead cursor line inside waveform
                        val playheadX = graphLeft + ((sequencerStep / 16f) * graphW)
                        drawLine(
                            color = Color(0xFFFFFFFF).copy(alpha = if (isPlaying) 0.78f else 0.32f),
                            start = Offset(playheadX, graphTop),
                            end = Offset(playheadX, graphTop + waveH),
                            strokeWidth = 1.dp.toPx()
                        )

                        // Lower half: 16-bar dot-matrix mini FFT spectrum with peak-hold dots
                        val fftTop = graphTop + waveH + 5.dp.toPx()
                        val fftH = (graphBot - fftTop).coerceAtLeast(16f)
                        val bars = 16
                        val barGap = 2.dp.toPx()
                        val barW = (graphW - barGap * (bars - 1)) / bars
                        val rows = 8
                        val rowGap = 1.2.dp.toPx()
                        val rowH = (fftH - rowGap * (rows - 1)) / rows

                        for (b in 0 until bars) {
                            val bx = graphLeft + b * (barW + barGap)
                            val level = fftSmoothed[b].coerceIn(0f, 1f)
                            val litRows = (level * rows).roundToInt().coerceIn(0, rows)
                            val peakRow = (fftPeakHold[b] * rows).roundToInt().coerceIn(0, rows - 1)

                            for (r in 0 until rows) {
                                val ry = fftTop + (rows - 1 - r) * (rowH + rowGap)
                                val isLit = r < litRows
                                val isPeak = r == peakRow && fftPeakHold[b] > 0.08f
                                val cellColor = when {
                                    isPeak -> Color(0xFFFFFFFF)
                                    isLit && r >= rows - 2 -> lcdInkBright
                                    isLit -> lcdInkMid
                                    else -> lcdInkDim.copy(alpha = 0.28f)
                                }
                                drawRect(
                                    color = cellColor,
                                    topLeft = Offset(bx, ry),
                                    size = Size(barW, rowH)
                                )
                            }
                        }
                    }

                    MpcLcdPage.MIXER_VU -> {
                        // 8-channel dot-matrix mixer meters
                        val chCount = 8
                        val chGap = 4.dp.toPx()
                        val chW = (graphW - chGap * (chCount - 1)) / chCount
                        val chEnergies = listOf(
                            telemetry.subBassEnergy,
                            telemetry.bassEnergy,
                            telemetry.leftVu,
                            telemetry.midEnergy,
                            telemetry.rightVu,
                            telemetry.trebleEnergy,
                            telemetry.rmsLevel,
                            telemetry.peakLevel
                        )
                        for (c in 0 until chCount) {
                            val cx = graphLeft + c * (chW + chGap)
                            val lvl = if (isPlaying) chEnergies[c].coerceIn(0.06f, 1f) else 0.08f
                            drawRect(
                                color = lcdInkDim.copy(alpha = 0.3f),
                                topLeft = Offset(cx, graphTop + 2.dp.toPx()),
                                size = Size(chW, graphH - 6.dp.toPx())
                            )
                            val fillH = (graphH - 6.dp.toPx()) * lvl
                            drawRect(
                                color = if (lvl > 0.8f) lcdInkBright else lcdInkMid,
                                topLeft = Offset(cx, graphBot - 4.dp.toPx() - fillH),
                                size = Size(chW, fillH)
                            )
                        }
                    }

                    MpcLcdPage.PAD_ASSIGN -> {
                        // Mini 4x4 LCD pad trigger monitor mirroring active pads
                        val cellGap = 3.dp.toPx()
                        val cellW = (graphW - cellGap * 3f) / 4f
                        val cellH = (graphH - cellGap * 3f) / 4f
                        for (row in 0 until 4) {
                            for (col in 0 until 4) {
                                val padIdx = (3 - row) * 4 + col
                                val active = (padIdx == (sequencerStep % 16) && isPlaying)
                                val cx = graphLeft + col * (cellW + cellGap)
                                val cy = graphTop + row * (cellH + cellGap)
                                drawRect(
                                    color = if (active) lcdInkBright else lcdInkDim.copy(alpha = 0.38f),
                                    topLeft = Offset(cx, cy),
                                    size = Size(cellW, cellH)
                                )
                                drawRect(
                                    color = lcdInkMid.copy(alpha = 0.65f),
                                    topLeft = Offset(cx, cy),
                                    size = Size(cellW, cellH),
                                    style = Stroke(width = 0.8.dp.toPx())
                                )
                            }
                        }
                    }
                }

                // Velocity Peak Meter bar in bottom-right LCD area
                val velX = rightColX + 6.dp.toPx()
                val velW = w - velX - 7.dp.toPx()
                val velY = botBarY - 12.dp.toPx()
                val velH = 6.dp.toPx()
                drawRect(
                    color = lcdInkDim.copy(alpha = 0.35f),
                    topLeft = Offset(velX, velY),
                    size = Size(velW, velH)
                )
                drawRect(
                    color = if (velocityMeter > 0.82f) Color.White else lcdInkBright,
                    topLeft = Offset(velX, velY),
                    size = Size(velW * velocityMeter.coerceIn(0.05f, 1f), velH)
                )

                // Authentic LCD dot-matrix pixel grid scanline overlay
                val stepPx = 3.dp.toPx()
                var gx = 0f
                while (gx < w) {
                    drawLine(
                        color = Color(0xFF041D30).copy(alpha = 0.16f),
                        start = Offset(gx, 0f),
                        end = Offset(gx, h),
                        strokeWidth = 0.5.dp.toPx()
                    )
                    gx += stepPx
                }
                var gy = 0f
                while (gy < h) {
                    drawLine(
                        color = Color(0xFF041D30).copy(alpha = 0.18f),
                        start = Offset(0f, gy),
                        end = Offset(w, gy),
                        strokeWidth = 0.5.dp.toPx()
                    )
                    gy += stepPx
                }

                // Top inner hood shadow + diagonal glass reflection
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.36f),
                        0.12f to Color.Transparent
                    ),
                    size = Size(w, h)
                )
                val sheen = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(w * 0.42f, 0f)
                    lineTo(w * 0.14f, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(
                    path = sheen,
                    color = Color.White.copy(alpha = 0.06f)
                )
            }

            // Crisp LCD Dot-Matrix Text & Framed Album Artwork Overlay
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 7.dp, vertical = 3.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top LCD Status Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .background(lcdInkBright, RoundedCornerShape(2.dp))
                                .padding(horizontal = 4.dp, vertical = 0.5.dp)
                        ) {
                            Text(
                                text = "BNK ${MPC_BANK_NAMES[activeBank]}",
                                color = Color(0xFF093657),
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = monoFont
                            )
                        }
                        Text(
                            text = "BPM:${bpm}.0",
                            color = lcdInkBright,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = monoFont
                        )
                        Text(
                            text = "SWG:${swingPercent}%",
                            color = lcdInkMid,
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = monoFont
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isFullLevel) {
                            Text(
                                text = "FULL",
                                color = Color.White,
                                fontSize = 7.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = monoFont
                            )
                        }
                        if (is16Level) {
                            Text(
                                text = "16L",
                                color = Color(0xFFFFF59D),
                                fontSize = 7.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = monoFont
                            )
                        }
                        if (isNoteRepeat) {
                            Text(
                                text = "RPT",
                                color = Color(0xFFA7FFEB),
                                fontSize = 7.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = monoFont
                            )
                        }
                        Text(
                            text = String.format(
                                Locale.US,
                                "%02d.%d.%02d",
                                sequencerBar,
                                (sequencerStep / 4) + 1,
                                (sequencerStep % 4) * 24
                            ),
                            color = lcdInkBright,
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = monoFont
                        )
                    }
                }

                // Middle Right Column: Framed Album Artwork Thumbnail + Codec/Velocity Label
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .width(84.dp)
                            .padding(top = 4.dp, end = 1.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Framed Album Art inside LCD
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFF072A45))
                                .border(1.2.dp, lcdInkBright.copy(alpha = 0.85f), RoundedCornerShape(3.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!track.artUri.isNullOrBlank()) {
                                AsyncImage(
                                    model = track.artUri,
                                    contentDescription = track.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Album,
                                    contentDescription = null,
                                    tint = lcdInkMid,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            // Subtle cyan LCD tint wash over art corners
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0xFF105D91).copy(alpha = 0.16f))
                            )
                        }

                        Spacer(modifier = Modifier.height(3.dp))

                        Text(
                            text = "${track.codec.uppercase(Locale.US)} ${track.bitDepth}B/${track.sampleRateHz / 1000}K",
                            color = lcdInkMid,
                            fontSize = 6.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = monoFont,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )

                        Text(
                            text = "VEL ${String.format(Locale.US, "%03d", lastTrigVelocity)}",
                            color = lcdInkBright,
                            fontSize = 7.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = monoFont,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Bottom LCD Track & Trigger Readout Line
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = statusOverride ?: "${track.title.uppercase(Locale.US)} - ${track.artist.uppercase(Locale.US)}",
                        color = lcdInkBright,
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = monoFont,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                        softWrap = false,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (statusOverride == null) lastTrigLabel else lcdPage.label,
                        color = lcdInkMid,
                        fontSize = 7.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = monoFont,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * 4x4 grid of 16 interactive pressure-lit translucent silicone rubber drum pads.
 * Bottom-left is Pad 01 and top-right is Pad 16, matching classic MPC studio hardware ergonomics.
 */
@Composable
private fun MpcDrumPadMatrix4x4(
    palette: MpcFinishPalette,
    activeBank: Int,
    is16Level: Boolean,
    padManualGlow: FloatArray,
    padAutoGlow: FloatArray,
    padPressDepth: FloatArray,
    frameTick: Int,
    monoFont: FontFamily,
    onPadHit: (Int, Float) -> Unit
) {
    val bankPads = MPC_PAD_BANKS[activeBank]
    val bankPrefix = MPC_BANK_NAMES[activeBank]

    // Recessed dark pad matrix frame
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(palette.padWellBg)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.Black.copy(alpha = 0.85f), palette.faceplateHighlight.copy(alpha = 0.45f))
                ),
                shape = RoundedCornerShape(8.dp)
            )
            .padding(5.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Row 0 = Pads 13..16 (top), Row 3 = Pads 01..04 (bottom)
        for (visualRow in 0 until 4) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                for (col in 0 until 4) {
                    val padIndex = (3 - visualRow) * 4 + col
                    val spec = bankPads[padIndex]
                    MpcRubberDrumPad(
                        spec = spec,
                        bankPrefix = bankPrefix,
                        palette = palette,
                        is16Level = is16Level,
                        padIndex = padIndex,
                        manualGlow = padManualGlow[padIndex],
                        autoGlow = padAutoGlow[padIndex],
                        pressDepth = padPressDepth[padIndex],
                        frameTick = frameTick,
                        monoFont = monoFont,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f),
                        onHit = { velNorm -> onPadHit(padIndex, velNorm) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MpcRubberDrumPad(
    spec: MpcPadSpec,
    bankPrefix: String,
    palette: MpcFinishPalette,
    is16Level: Boolean,
    padIndex: Int,
    manualGlow: Float,
    autoGlow: Float,
    pressDepth: Float,
    frameTick: Int,
    monoFont: FontFamily,
    modifier: Modifier = Modifier,
    onHit: (Float) -> Unit
) {
    val combinedGlow = max(manualGlow, autoGlow * 0.85f).coerceIn(0f, 1f)
    val activeLedColor = if (is16Level) {
        lerp(Color(0xFF00D4FF), Color(0xFFFF3B30), padIndex / 15f)
    } else {
        spec.ledColor
    }
    val offsetY = (pressDepth * 1.6f).dp
    val padCode = "$bankPrefix${String.format(Locale.US, "%02d", spec.number)}"

    Box(
        modifier = modifier
            .offset(y = offsetY)
            .pointerInput(padIndex, is16Level) {
                detectTapGestures(
                    onPress = { tapOffset ->
                        // Closer to center = higher velocity sensitivity
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.5f
                        val dist = sqrt((tapOffset.x - cx).pow(2) + (tapOffset.y - cy).pow(2))
                        val maxDist = max(cx, cy).coerceAtLeast(1f)
                        val velocityNorm = if (is16Level) {
                            (0.25f + (padIndex / 15f) * 0.75f).coerceIn(0.25f, 1f)
                        } else {
                            (1f - (dist / maxDist) * 0.42f).coerceIn(0.45f, 1f)
                        }
                        onHit(velocityNorm)
                        tryAwaitRelease()
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            @Suppress("UNUSED_VARIABLE")
            val tick = frameTick
            val w = size.width
            val h = size.height
            val cr = CornerRadius(5.dp.toPx(), 5.dp.toPx())

            // Under-pad decaying RGB halo bloom spilling into the recessed bezel gap
            if (combinedGlow > 0.04f) {
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            activeLedColor.copy(alpha = (combinedGlow * 0.88f).coerceIn(0f, 0.95f)),
                            activeLedColor.copy(alpha = (combinedGlow * 0.35f).coerceIn(0f, 0.4f)),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.5f, h * 0.5f),
                        radius = w * 0.85f
                    ),
                    topLeft = Offset(-2.dp.toPx(), -2.dp.toPx()),
                    size = Size(w + 4.dp.toPx(), h + 4.dp.toPx()),
                    cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                )
            }

            // Translucent rubber body color blended with under-pad LED bloom
            val topRubber = lerp(palette.padIdleTop, activeLedColor, (combinedGlow * 0.72f).coerceIn(0f, 0.78f))
            val botRubber = lerp(palette.padIdleBottom, activeLedColor.copy(alpha = 0.92f), (combinedGlow * 0.55f).coerceIn(0f, 0.65f))

            // Sculpted rubber pad block
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(topRubber, botRubber)),
                topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                size = Size(w - 2.dp.toPx(), h - 2.dp.toPx()),
                cornerRadius = cr
            )

            // Center translucent silicone under-glow hotspot when tapped or beat-triggered
            if (combinedGlow > 0.08f) {
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = (manualGlow * 0.55f + combinedGlow * 0.22f).coerceIn(0f, 0.72f)),
                            activeLedColor.copy(alpha = (combinedGlow * 0.45f).coerceIn(0f, 0.5f)),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.5f, h * 0.5f),
                        radius = w * 0.62f
                    ),
                    topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                    size = Size(w - 2.dp.toPx(), h - 2.dp.toPx()),
                    cornerRadius = cr
                )
            }

            // Crisp glowing RGB perimeter rim
            val rimColor = lerp(
                palette.padIdleBorder.copy(alpha = 0.7f),
                Color.White.copy(alpha = 0.95f),
                (manualGlow * 0.75f + combinedGlow * 0.25f).coerceIn(0f, 1f)
            )
            drawRoundRect(
                color = if (combinedGlow > 0.12f) lerp(activeLedColor, rimColor, 0.45f) else rimColor,
                topLeft = Offset(1.2.dp.toPx(), 1.2.dp.toPx()),
                size = Size(w - 2.4.dp.toPx(), h - 2.4.dp.toPx()),
                cornerRadius = cr,
                style = Stroke(width = if (combinedGlow > 0.2f) 1.5.dp.toPx() else 1.dp.toPx())
            )

            // Top rubber specular highlight edge
            drawLine(
                color = Color.White.copy(alpha = 0.32f),
                start = Offset(4.dp.toPx(), 2.2.dp.toPx()),
                end = Offset(w - 4.dp.toPx(), 2.2.dp.toPx()),
                strokeWidth = 1.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // High-contrast pad corner index & sample label
        val labelInk = if (combinedGlow > 0.42f) {
            Color(0xFF0E1014)
        } else {
            palette.padIdleText
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 3.dp, vertical = 3.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = padCode,
                color = labelInk.copy(alpha = 0.85f),
                fontSize = 6.5.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = monoFont,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = spec.label,
                color = labelInk,
                fontSize = 6.8.sp,
                fontWeight = FontWeight.Black,
                fontFamily = monoFont,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
                softWrap = false,
            )
        }
    }
}

/**
 * Interactive studio Q-Link rotary knob with machined skirt, radial calibration ticks,
 * glowing LED value arc, and vertical drag / tap-step adjustment.
 */
@Composable
private fun MpcRotaryQLinkKnob(
    label: String,
    value: Float,
    accentColor: Color,
    palette: MpcFinishPalette,
    monoFont: FontFamily,
    onValueChange: (Float) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val latestVal by rememberUpdatedState(value)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(46.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .pointerInput(label) {
                    detectTapGestures {
                        val stepped = ((latestVal + 0.2f) % 1.01f).coerceIn(0f, 1f)
                        onValueChange(stepped)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }
                .pointerInput(label) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val next = (latestVal - dragAmount.y * 0.006f + dragAmount.x * 0.004f).coerceIn(0f, 1f)
                        onValueChange(next)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width * 0.5f, size.height * 0.5f)
                val outerR = size.minDimension * 0.48f
                val knobR = size.minDimension * 0.34f

                // 270° radial calibration tick marks (135° to 405°)
                val ticks = 9
                for (i in 0 until ticks) {
                    val frac = i / (ticks - 1f)
                    val deg = 135f + frac * 270f
                    val rad = (deg * PI / 180.0).toFloat()
                    val inner = Offset(c.x + cos(rad) * (knobR + 2.dp.toPx()), c.y + sin(rad) * (knobR + 2.dp.toPx()))
                    val outer = Offset(c.x + cos(rad) * outerR, c.y + sin(rad) * outerR)
                    drawLine(
                        color = if (frac <= value + 0.03f) accentColor else palette.silkscreenMuted.copy(alpha = 0.5f),
                        start = inner,
                        end = outer,
                        strokeWidth = 1.1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Glowing LED sweep ring
                drawArc(
                    color = accentColor.copy(alpha = 0.85f),
                    startAngle = 135f,
                    sweepAngle = 270f * value.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = Offset(c.x - knobR - 2.dp.toPx(), c.y - knobR - 2.dp.toPx()),
                    size = Size((knobR + 2.dp.toPx()) * 2f, (knobR + 2.dp.toPx()) * 2f),
                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                )

                // Knob drop shadow
                drawCircle(
                    color = Color.Black.copy(alpha = 0.45f),
                    radius = knobR * 1.04f,
                    center = c + Offset(0.8.dp.toPx(), 1.6.dp.toPx())
                )

                // Machined skirt
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(palette.knobCap, palette.knobSkirt),
                        start = Offset(c.x - knobR, c.y - knobR),
                        end = Offset(c.x + knobR, c.y + knobR)
                    ),
                    radius = knobR,
                    center = c
                )

                // Top anodized cap
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.knobCap.copy(alpha = 0.95f), palette.knobSkirt),
                        center = c - Offset(knobR * 0.25f, knobR * 0.25f),
                        radius = knobR * 1.1f
                    ),
                    radius = knobR * 0.78f,
                    center = c
                )

                // High-contrast pointer indicator line
                val pointerDeg = 135f + value.coerceIn(0f, 1f) * 270f
                val pRad = (pointerDeg * PI / 180.0).toFloat()
                drawLine(
                    color = palette.knobPointer,
                    start = Offset(c.x + cos(pRad) * (knobR * 0.22f), c.y + sin(pRad) * (knobR * 0.22f)),
                    end = Offset(c.x + cos(pRad) * (knobR * 0.88f), c.y + sin(pRad) * (knobR * 0.88f)),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
        Text(
            text = label,
            color = palette.silkscreenInk,
            fontSize = 6.8.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = monoFont,
            letterSpacing = 0.4.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Iconic brushed-aluminum rotary DATA entry jog wheel with metallic sweep reflections,
 * knurled outer perimeter, and rotating concave finger dimple.
 */
@Composable
private fun MpcDataEntryJogWheel(
    angleDeg: Float,
    palette: MpcFinishPalette,
    monoFont: FontFamily,
    onRotateDelta: (Float) -> Unit
) {
    val latestAngle by rememberUpdatedState(angleDeg)
    val smoothAngle by animateFloatAsState(
        targetValue = angleDeg,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dataWheel"
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(66.dp)
                .pointerInput(Unit) {
                    detectTapGestures {
                        onRotateDelta(18f)
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.5f
                        val prevPos = change.previousPosition
                        val curPos = change.position
                        val a1 = atan2(prevPos.y - cy, prevPos.x - cx)
                        val a2 = atan2(curPos.y - cy, curPos.x - cx)
                        var diff = ((a2 - a1) * 180.0 / PI).toFloat()
                        if (diff > 180f) diff -= 360f
                        if (diff < -180f) diff += 360f
                        if (abs(diff) < 0.5f) {
                            diff = (dragAmount.x - dragAmount.y) * 0.8f
                        }
                        onRotateDelta(diff)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width * 0.5f, size.height * 0.5f)
                val r = size.minDimension * 0.47f

                // Recessed circular well
                drawCircle(
                    color = Color.Black.copy(alpha = 0.55f),
                    radius = r + 2.dp.toPx(),
                    center = c + Offset(0f, 1.dp.toPx())
                )

                // Outer knurled rim
                drawCircle(
                    color = palette.wheelDark,
                    radius = r,
                    center = c
                )

                // Knurl ridges around outer circumference
                val ridges = 32
                for (i in 0 until ridges) {
                    val deg = smoothAngle + i * (360f / ridges)
                    val rad = (deg * PI / 180.0).toFloat()
                    drawLine(
                        color = if (i % 2 == 0) palette.wheelLight.copy(alpha = 0.5f) else Color.Black.copy(alpha = 0.45f),
                        start = Offset(c.x + cos(rad) * (r * 0.87f), c.y + sin(rad) * (r * 0.87f)),
                        end = Offset(c.x + cos(rad) * r, c.y + sin(rad) * r),
                        strokeWidth = 1.2.dp.toPx()
                    )
                }

                // Brushed aluminum conical sweep face
                val faceR = r * 0.86f
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            palette.wheelLight,
                            palette.wheelMid,
                            palette.wheelDark,
                            palette.wheelLight,
                            palette.wheelMid,
                            palette.wheelDark,
                            palette.wheelLight
                        ),
                        center = c
                    ),
                    radius = faceR,
                    center = c
                )

                // Fine concentric lathe-turned grooves
                for (g in 1..4) {
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.08f),
                        radius = faceR * (g * 0.21f),
                        center = c,
                        style = Stroke(width = 0.6.dp.toPx())
                    )
                }

                // Rim bevel highlight
                drawCircle(
                    color = Color.White.copy(alpha = 0.42f),
                    radius = faceR,
                    center = c,
                    style = Stroke(width = 1.dp.toPx())
                )

                // Rotating concave finger dimple
                val dimpleRad = (smoothAngle * PI / 180.0).toFloat()
                val dimpleDist = faceR * 0.54f
                val dimpleCenter = Offset(
                    c.x + cos(dimpleRad) * dimpleDist,
                    c.y + sin(dimpleRad) * dimpleDist
                )
                val dimpleR = faceR * 0.26f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.wheelDark.copy(alpha = 0.92f),
                            palette.wheelMid.copy(alpha = 0.8f),
                            palette.wheelLight.copy(alpha = 0.9f)
                        ),
                        center = dimpleCenter - Offset(dimpleR * 0.28f, dimpleR * 0.28f),
                        radius = dimpleR * 1.45f
                    ),
                    radius = dimpleR,
                    center = dimpleCenter
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.32f),
                    radius = dimpleR,
                    center = dimpleCenter,
                    style = Stroke(width = 0.8.dp.toPx())
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "DATA / SWING",
            color = palette.silkscreenInk,
            fontSize = 6.8.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = monoFont,
            letterSpacing = 0.5.sp
        )
    }
}

/**
 * Tactile backlit studio rubber key with embedded status LED strip.
 */
@Composable
private fun MpcIlluminatedRubberKey(
    label: String,
    isActive: Boolean,
    ledColor: Color,
    palette: MpcFinishPalette,
    monoFont: FontFamily,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bgColor = if (isActive) {
        lerp(palette.keyIdleBg, ledColor, 0.28f)
    } else {
        palette.keyIdleBg
    }
    val borderColor = if (isActive) ledColor else palette.keyIdleBorder

    Box(
        modifier = modifier
            .height(22.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(4.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            // Embedded pinpoint status LED
            Box(
                modifier = Modifier
                    .size(4.5.dp)
                    .clip(CircleShape)
                    .background(
                        if (isActive) ledColor else ledColor.copy(alpha = 0.22f)
                    )
            )
            Text(
                text = label,
                color = if (isActive) Color.White else palette.keyIdleText,
                fontSize = 6.8.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = monoFont,
                maxLines = 1,
                overflow = TextOverflow.Clip,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun MpcStepSequencerFooterStrip(
    palette: MpcFinishPalette,
    sequencerStep: Int,
    isPlaying: Boolean,
    beatFlash: Float,
    track: TrackEntity,
    monoFont: FontFamily
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        // 16-Step Sequencer Chaser LED Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF14161B))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (step in 0 until 16) {
                val isQuarter = step % 4 == 0
                val isCurrent = isPlaying && step == sequencerStep
                val ledColor = when {
                    isCurrent && isQuarter -> Color(0xFFFF3B30)
                    isCurrent -> Color(0xFF00E5FF)
                    isQuarter -> Color(0xFF6B2824)
                    else -> Color(0xFF282E38)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(if (isQuarter) 5.dp else 3.5.dp)
                        .clip(RoundedCornerShape(1.5.dp))
                        .background(ledColor)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = palette.accentStripe.copy(alpha = 0.85f + beatFlash * 0.15f),
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = "STEREO OUT • 64-VOICE POLY • TAP PADS OR DRAG KNOBS",
                    color = palette.silkscreenMuted,
                    fontSize = 6.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = monoFont,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }
            Text(
                text = if (track.musicalKey.isNotBlank()) "KEY ${track.musicalKey}" else "SYNC INT",
                color = palette.silkscreenInk,
                fontSize = 6.8.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = monoFont
            )
        }
    }
}

private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction
