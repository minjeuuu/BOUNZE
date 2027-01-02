package com.example.orng.ui.studio

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.orng.data.TrackEntity
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class ScopeMonitorMode(val label: String) {
    DUAL("DUAL"),
    INST("INST"),
    VOX("VOX"),
    CANCEL("DIFF"),
}

private enum class VocalAmbiencePreset(
    val id: String,
    val label: String,
    val shortCode: String,
    val decaySec: Float,
    val preDelayMs: Int,
    val defaultWet: Float,
    val isEchoTaps: Boolean,
) {
    DRY("dry", "DRY", "BYP", 0.00f, 0, 0.00f, false),
    SLAP_ECHO("echo", "ECHO", "DLY", 0.36f, 88, 0.38f, true),
    STUDIO_ROOM("room", "ROOM", "RM1", 1.15f, 18, 0.44f, false),
    CONCERT_HALL("hall", "HALL", "HL2", 2.55f, 34, 0.56f, false),
}

private data class KaraokeHardwarePalette(
    val chassis: Color,
    val chassisRaised: Color,
    val chassisWell: Color,
    val scopeWell: Color,
    val hairline: Color,
    val hairlineStrong: Color,
    val specularTop: Color,
    val ink: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val accent: Color,
    val onAccent: Color,
    val vocalTrace: Color,
    val amberLed: Color,
)

private val DefaultKaraokeHardwarePalette = KaraokeHardwarePalette(
    chassis = Color(0xFF141519),
    chassisRaised = Color(0xFF1D2027),
    chassisWell = Color(0xFF0E1014),
    scopeWell = Color(0xFF080A0D),
    hairline = Color(0xFF2B2F3B),
    hairlineStrong = Color(0xFF3E4556),
    specularTop = Color.White.copy(alpha = 0.08f),
    ink = Color(0xFFF3F1EA),
    inkSecondary = Color(0xFFB7BCC8),
    inkMuted = Color(0xFF7B8191),
    accent = Color(0xFFC8FF2E),
    onAccent = Color(0xFF101215),
    vocalTrace = Color(0xFFFF5A8A),
    amberLed = Color(0xFFF5B638),
)

private val ChromaticNotes = listOf("C", "C#", "D", "Eb", "E", "F", "F#", "G", "Ab", "A", "Bb", "B")

/**
 * Tactile 270-Degree Rotary Karaoke Vocal Attenuation, Dual-Stem Envelope Oscilloscope,
 * Key-Transpose Stepper (-6..+6 ST), and Echo/Hall Vocal Ambience Hardware Console.
 * Drives BOUNZE!'s 2048-pt STFT Vocal Separator with continuous rotary drag gestures,
 * physical haptic detents, live dB vocal reduction readout, and 1-tap studio snaps.
 */
@Composable
fun BounzeRotaryKaraokeDialCard(
    vocalRemovalStrength: Float, // 0f = Original Vocals, 1f = Full Instrumental
    pitchSemitones: Float,       // -6f..+6f
    onStrengthChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val hw = DefaultKaraokeHardwarePalette

    val clampedStrength = vocalRemovalStrength.coerceIn(0f, 1f)
    val clampedPitch = pitchSemitones.coerceIn(-6f, 6f)
    val animatedStrength by animateFloatAsState(
        targetValue = clampedStrength,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "rotary_dial_damping",
    )

    var lastSnapStep by remember { mutableFloatStateOf((clampedStrength * 20f).roundToInt().toFloat()) }
    var scopeMode by remember { mutableStateOf(ScopeMonitorMode.DUAL) }
    var formantLock by remember { mutableStateOf(true) }
    var ambiencePreset by remember { mutableStateOf(VocalAmbiencePreset.DRY) }
    var ambienceWet by remember { mutableFloatStateOf(0.0f) }

    val dbAttenuation = -(clampedStrength * 36f)
    val vocalStageLabel = when {
        clampedStrength < 0.06f -> "0% Original"
        clampedStrength < 0.38f -> "Lead Softened"
        clampedStrength < 0.62f -> "50% Backing"
        clampedStrength < 0.92f -> "Duet Bed"
        else -> "100% Instrumental"
    }

    val scopeInf = rememberInfiniteTransition(label = "karaoke_scope_motion")
    val wavePhase by scopeInf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "karaoke_wave_phase",
    )
    val meterBreath by scopeInf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1450, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "karaoke_meter_breath",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(hw.chassis)
            .border(1.3.dp, hw.hairlineStrong, RoundedCornerShape(18.dp)),
    ) {
        // Milled top specular hairline & 4 corner chassis hex screws
        Canvas(modifier = Modifier.matchParentSize()) {
            drawLine(
                color = hw.specularTop,
                start = Offset(16.dp.toPx(), 1.dp.toPx()),
                end = Offset(size.width - 16.dp.toPx(), 1.dp.toPx()),
                strokeWidth = 1.dp.toPx(),
            )
            val r = 2.dp.toPx()
            val inset = 8.dp.toPx()
            val screw = hw.hairlineStrong.copy(alpha = 0.6f)
            drawCircle(screw, r, Offset(inset, inset))
            drawCircle(screw, r, Offset(size.width - inset, inset))
            drawCircle(screw, r, Offset(inset, size.height - inset))
            drawCircle(screw, r, Offset(size.width - inset, size.height - inset))
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(13.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 15.dp, vertical = 14.dp),
        ) {
            // 1. Machined Studio Faceplate Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (clampedStrength > 0.04f) hw.accent else hw.inkMuted),
                        )
                        Text(
                            text = "STFT-2048 // VOCAL ISOLATOR",
                            color = hw.inkMuted,
                            fontFamily = tokens.monoFont,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = vocalStageLabel,
                        color = hw.ink,
                        fontFamily = tokens.displayFont,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Calibrated dB Attenuation VFD Pill
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(hw.scopeWell)
                        .border(1.dp, if (clampedStrength > 0.04f) hw.accent.copy(alpha = 0.7f) else hw.hairline, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "VOX ATTEN",
                        color = hw.inkMuted,
                        fontFamily = tokens.monoFont,
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = String.format(Locale.US, "%+.1f dB", dbAttenuation),
                        color = if (clampedStrength > 0.04f) hw.accent else hw.ink,
                        fontFamily = tokens.monoFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // 2. Live Animated Dual-Stem Vocal vs Instrumental Envelope Oscilloscope
            DualStemEnvelopeOscilloscope(
                hw = hw,
                strength = animatedStrength,
                wavePhase = wavePhase,
                meterBreath = meterBreath,
                scopeMode = scopeMode,
                onSelectScopeMode = { next ->
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    scopeMode = next
                },
            )

            // 3. Precision 270-Degree Knurled Aluminum Rotary Vocal Dial
            RotaryVocalEncoderDeck(
                hw = hw,
                strength = clampedStrength,
                animatedStrength = animatedStrength,
                onDragStrength = { nextVal ->
                    val step = (nextVal * 20f).roundToInt().toFloat()
                    if (step != lastSnapStep) {
                        lastSnapStep = step
                        val isAnchor = step == 0f || step == 10f || step == 20f
                        view.performHapticFeedback(
                            if (isAnchor) HapticFeedbackConstants.KEYBOARD_TAP else HapticFeedbackConstants.CLOCK_TICK
                        )
                    }
                    onStrengthChange(nextVal)
                },
            )

            // 4. Tactile Mechanical Detent Preset Keycaps (0% -> 50% -> 75% -> 100%)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                listOf(
                    "0% ORIG" to 0.0f,
                    "50% BACK" to 0.50f,
                    "75% DUET" to 0.75f,
                    "100% INST" to 1.0f,
                ).forEach { (lbl, target) ->
                    val isActive = abs(clampedStrength - target) < 0.07f
                    KaraokePresetKeycap(
                        label = lbl,
                        active = isActive,
                        hw = hw,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            lastSnapStep = (target * 20f).roundToInt().toFloat()
                            onStrengthChange(target)
                        },
                    )
                }
            }

            // 5. Tactile Pitch / Key Semi-Tone Stepper (-6 .. +6 ST) + Formant Lock
            PitchSemitoneStepperDeck(
                hw = hw,
                pitchSemitones = clampedPitch,
                formantLock = formantLock,
                onPitchChange = { nextSt ->
                    val clamped = nextSt.roundToInt().coerceIn(-6, 6).toFloat()
                    if (clamped != clampedPitch) {
                        view.performHapticFeedback(
                            if (clamped == 0f) HapticFeedbackConstants.KEYBOARD_TAP else HapticFeedbackConstants.CLOCK_TICK
                        )
                    }
                    onPitchChange(clamped)
                },
                onToggleFormantLock = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    formantLock = !formantLock
                },
            )

            // 6. Echo / Hall Vocal Ambience Toggle Deck + Impulse Tail Preview
            VocalAmbienceHardwareDeck(
                hw = hw,
                selectedPreset = ambiencePreset,
                wetMix = ambienceWet,
                onSelectPreset = { next ->
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    ambiencePreset = next
                    ambienceWet = next.defaultWet
                },
                onWetChange = { nextWet ->
                    ambienceWet = nextWet.coerceIn(0f, 1f)
                    if (ambienceWet < 0.03f) {
                        ambiencePreset = VocalAmbiencePreset.DRY
                    } else if (ambiencePreset == VocalAmbiencePreset.DRY) {
                        ambiencePreset = VocalAmbiencePreset.STUDIO_ROOM
                    }
                },
            )
        }
    }
}

@Composable
private fun DualStemEnvelopeOscilloscope(
    hw: KaraokeHardwarePalette,
    strength: Float,
    wavePhase: Float,
    meterBreath: Float,
    scopeMode: ScopeMonitorMode,
    onSelectScopeMode: (ScopeMonitorMode) -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val vocalGain = (1f - strength).coerceAtLeast(0.05f)
    val instGain = (0.48f + strength * 0.52f).coerceIn(0.45f, 1f)

    Column(
        verticalArrangement = Arrangement.spacedBy(7.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(hw.scopeWell)
            .border(1.2.dp, hw.hairlineStrong, RoundedCornerShape(13.dp))
            .padding(10.dp),
    ) {
        // Scope Header Legend + Mode Pills
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(hw.accent))
                    Text(
                        text = "INST ${(instGain * 100f).roundToInt()}%",
                        color = hw.accent,
                        fontFamily = tokens.monoFont,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(hw.vocalTrace))
                    Text(
                        text = "VOX ${(vocalGain * 100f).roundToInt()}%",
                        color = hw.vocalTrace,
                        fontFamily = tokens.monoFont,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                ScopeMonitorMode.entries.forEach { mode ->
                    val on = mode == scopeMode
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (on) hw.accent else hw.chassisRaised)
                            .clickable { onSelectScopeMode(mode) }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = mode.label,
                            color = if (on) hw.onAccent else hw.inkMuted,
                            fontFamily = tokens.monoFont,
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Dual-Stem Phosphor Oscilloscope + Right-Side Live Dual VU Bars
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(78.dp),
        ) {
            val meterReserve = 30.dp.toPx()
            val scopeW = (size.width - meterReserve).coerceAtLeast(60f)
            val midY = size.height * 0.5f
            val gridLine = Color.White.copy(alpha = 0.06f)
            val dashed = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)

            // Graticule grid
            drawLine(gridLine, Offset(0f, midY), Offset(scopeW, midY), 1f)
            drawLine(gridLine, Offset(0f, size.height * 0.22f), Offset(scopeW, size.height * 0.22f), 1f, pathEffect = dashed)
            drawLine(gridLine, Offset(0f, size.height * 0.78f), Offset(scopeW, size.height * 0.78f), 1f, pathEffect = dashed)
            for (g in 1..5) {
                val gx = scopeW * (g / 6f)
                drawLine(gridLine, Offset(gx, 0f), Offset(gx, size.height), 1f)
            }

            // Build Dual-Stem Envelope Paths
            val steps = 64
            val instTop = Path()
            val instFill = Path()
            val voxTop = Path()
            val voxFill = Path()
            val diffPath = Path()

            for (i in 0..steps) {
                val frac = i / steps.toFloat()
                val x = frac * scopeW
                val window = sin(frac * PI).toFloat().pow(0.85f)

                val instRaw = (
                    sin(frac * 9.5f + wavePhase) * 0.55f +
                        sin(frac * 21f - wavePhase * 1.4f) * 0.28f +
                        cos(frac * 5f + wavePhase * 0.5f) * 0.17f
                    )
                val voxRaw = (
                    cos(frac * 13.5f - wavePhase * 1.3f) * 0.52f +
                        sin(frac * 29f + wavePhase * 1.85f) * 0.30f +
                        sin(frac * 7.5f - wavePhase * 0.7f) * 0.18f
                    )

                val instAmp = size.height * 0.42f * instGain * window
                val voxAmp = size.height * 0.42f * vocalGain * window

                val yInst = midY + instRaw * instAmp
                val yVox = midY + voxRaw * voxAmp
                val yDiff = midY + (instRaw * instGain - voxRaw * vocalGain) * size.height * 0.36f * window

                if (i == 0) {
                    instTop.moveTo(x, yInst)
                    instFill.moveTo(x, midY)
                    instFill.lineTo(x, yInst)
                    voxTop.moveTo(x, yVox)
                    voxFill.moveTo(x, midY)
                    voxFill.lineTo(x, yVox)
                    diffPath.moveTo(x, yDiff)
                } else {
                    instTop.lineTo(x, yInst)
                    instFill.lineTo(x, yInst)
                    voxTop.lineTo(x, yVox)
                    voxFill.lineTo(x, yVox)
                    diffPath.lineTo(x, yDiff)
                }
            }
            instFill.lineTo(scopeW, midY)
            instFill.close()
            voxFill.lineTo(scopeW, midY)
            voxFill.close()

            val showInst = scopeMode == ScopeMonitorMode.DUAL || scopeMode == ScopeMonitorMode.INST
            val showVox = scopeMode == ScopeMonitorMode.DUAL || scopeMode == ScopeMonitorMode.VOX

            if (scopeMode == ScopeMonitorMode.CANCEL) {
                drawPath(
                    path = diffPath,
                    color = Color(0xFF7DD3FC),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                )
            } else {
                if (showInst) {
                    drawPath(instFill, color = hw.accent.copy(alpha = 0.14f))
                    drawPath(
                        path = instTop,
                        color = hw.accent.copy(alpha = 0.92f),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
                if (showVox) {
                    drawPath(voxFill, color = hw.vocalTrace.copy(alpha = 0.12f * vocalGain + 0.04f))
                    drawPath(
                        path = voxTop,
                        color = hw.vocalTrace.copy(alpha = (0.28f + vocalGain * 0.72f).coerceIn(0.25f, 1f)),
                        style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }

            // Right-Side Dual Segmented Peak Meters (INST | VOX)
            val dividerX = scopeW + 6.dp.toPx()
            drawLine(hw.hairline, Offset(dividerX, 2f), Offset(dividerX, size.height - 2f), 1.dp.toPx())

            val barW = 7.dp.toPx()
            val instBarX = dividerX + 5.dp.toPx()
            val voxBarX = instBarX + barW + 4.dp.toPx()
            val ledCount = 10
            val ledGap = 2.dp.toPx()
            val ledH = (size.height - ledGap * (ledCount - 1)) / ledCount

            val instLevel = (instGain * (0.76f + 0.20f * abs(sin(meterBreath)))).coerceIn(0.1f, 1f)
            val voxLevel = (vocalGain * (0.74f + 0.22f * abs(cos(meterBreath * 1.25f)))).coerceIn(0.05f, 1f)
            val instLit = (instLevel * ledCount).roundToInt()
            val voxLit = (voxLevel * ledCount).roundToInt()

            for (seg in 0 until ledCount) {
                val y = size.height - (seg + 1) * ledH - seg * ledGap
                drawRoundRect(
                    color = if (seg < instLit) hw.accent else Color(0xFF1D222E),
                    topLeft = Offset(instBarX, y),
                    size = Size(barW, ledH),
                    cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
                )
                drawRoundRect(
                    color = if (seg < voxLit) hw.vocalTrace else Color(0xFF1D222E),
                    topLeft = Offset(voxBarX, y),
                    size = Size(barW, ledH),
                    cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
                )
            }
        }
    }
}

@Composable
private fun RotaryVocalEncoderDeck(
    hw: KaraokeHardwarePalette,
    strength: Float,
    animatedStrength: Float,
    onDragStrength: (Float) -> Unit,
) {
    val tokens = LocalOrngTokens.current

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = "50% BACKING",
            color = if (abs(strength - 0.5f) < 0.08f) hw.accent else hw.inkMuted,
            fontFamily = tokens.monoFont,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.9.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(204.dp)
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val angleDeg = Math.toDegrees(
                            atan2((change.position.y - cy).toDouble(), (change.position.x - cx).toDouble())
                        ).toFloat()
                        val norm = ((angleDeg - 135f + 720f) % 360f)
                        if (norm <= 278f) {
                            onDragStrength((norm / 270f).coerceIn(0f, 1f))
                        } else if (norm >= 340f) {
                            onDragStrength(0f)
                        }
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension * 0.43f

                // Outer calibrated 36-tick ring (135 deg -> 405 deg)
                val totalTicks = 36
                for (i in 0..totalTicks) {
                    val frac = i / totalTicks.toFloat()
                    val deg = 135.0 + frac * 270.0
                    val rad = deg * PI / 180.0
                    val isMajor = i == 0 || i == totalTicks / 2 || i == totalTicks
                    val isSubMajor = i % 6 == 0
                    val lit = frac <= animatedStrength + 0.01f
                    val innerR = r * if (isMajor) 0.93f else 0.97f
                    val outerR = r * if (isMajor) 1.12f else if (isSubMajor) 1.08f else 1.04f

                    drawLine(
                        color = when {
                            lit -> hw.accent
                            isMajor -> hw.inkSecondary.copy(alpha = 0.65f)
                            else -> Color(0xFF33394A)
                        },
                        start = Offset(c.x + (innerR * cos(rad)).toFloat(), c.y + (innerR * sin(rad)).toFloat()),
                        end = Offset(c.x + (outerR * cos(rad)).toFloat(), c.y + (outerR * sin(rad)).toFloat()),
                        strokeWidth = if (isMajor) 3.dp.toPx() else if (isSubMajor) 2.dp.toPx() else 1.2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }

                // Recessed Arc Track + Active Signal Lime Sweep Arc
                val arcR = r * 0.85f
                drawArc(
                    color = Color(0xFF222631),
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset(c.x - arcR, c.y - arcR),
                    size = Size(arcR * 2f, arcR * 2f),
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round),
                )
                if (animatedStrength > 0.005f) {
                    drawArc(
                        color = hw.accent,
                        startAngle = 135f,
                        sweepAngle = 270f * animatedStrength.coerceIn(0f, 1f),
                        useCenter = false,
                        topLeft = Offset(c.x - arcR, c.y - arcR),
                        size = Size(arcR * 2f, arcR * 2f),
                        style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round),
                    )
                }

                // Recessed Encoder Well Shadow
                drawCircle(Color(0xFF07080B), r * 0.72f, c + Offset(0f, 3.dp.toPx()))

                // Knurled Aluminum Outer Grip Rim (48 micro flutes around circumference)
                val knobR = r * 0.69f
                drawCircle(Color(0xFF242934), knobR, c)
                for (k in 0 until 48) {
                    val kRad = (k / 48.0) * 2.0 * PI
                    val p1 = Offset(c.x + (knobR * 0.92f * cos(kRad)).toFloat(), c.y + (knobR * 0.92f * sin(kRad)).toFloat())
                    val p2 = Offset(c.x + (knobR * cos(kRad)).toFloat(), c.y + (knobR * sin(kRad)).toFloat())
                    drawLine(
                        color = if (k % 2 == 0) Color(0xFF3E4554) else Color(0xFF14171E),
                        start = p1,
                        end = p2,
                        strokeWidth = 1.4.dp.toPx(),
                    )
                }

                // Concave Machined Top Cap with Subtle Directional Specular Bevel
                val capR = knobR * 0.87f
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF2D3240), Color(0xFF191C24), Color(0xFF111319)),
                        start = Offset(c.x - capR, c.y - capR),
                        end = Offset(c.x + capR, c.y + capR),
                    ),
                    radius = capR,
                    center = c,
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = capR,
                    center = c,
                    style = Stroke(width = 1.1.dp.toPx()),
                )

                // Illuminated Precision Indicator Bar & Detent Pip
                val indRad = (135.0 + animatedStrength.coerceIn(0f, 1f) * 270.0) * PI / 180.0
                val barStart = Offset(c.x + (capR * 0.56f * cos(indRad)).toFloat(), c.y + (capR * 0.56f * sin(indRad)).toFloat())
                val barEnd = Offset(c.x + (capR * 0.92f * cos(indRad)).toFloat(), c.y + (capR * 0.92f * sin(indRad)).toFloat())
                drawLine(
                    color = hw.accent,
                    start = barStart,
                    end = barEnd,
                    strokeWidth = 3.2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawCircle(
                    color = hw.accent.copy(alpha = 0.28f),
                    radius = 6.dp.toPx(),
                    center = barEnd,
                )
            }

            // Center Tabular Percentage & Mic State Readout
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = if (strength >= 0.5f) Icons.Rounded.MicOff else Icons.Rounded.RecordVoiceOver,
                    contentDescription = null,
                    tint = if (strength >= 0.08f) hw.accent else hw.inkSecondary,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${(strength * 100f).roundToInt()}%",
                    color = hw.ink,
                    fontFamily = tokens.monoFont,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "ROTATE",
                    color = hw.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Bottom Silkscreened Scale Endpoints (0% Original <-> 100% Instrumental)
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
        ) {
            Text(
                text = "0% ORIGINAL",
                color = if (strength < 0.08f) hw.accent else hw.inkMuted,
                fontFamily = tokens.monoFont,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "100% INSTRUMENTAL",
                color = if (strength > 0.92f) hw.accent else hw.inkMuted,
                fontFamily = tokens.monoFont,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun KaraokePresetKeycap(
    label: String,
    active: Boolean,
    hw: KaraokeHardwarePalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "preset_key_scale",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(9.dp))
            .background(if (active) hw.accent else hw.chassisRaised)
            .border(
                width = if (active) 1.4.dp else 1.dp,
                color = if (active) hw.accent else hw.hairline,
                shape = RoundedCornerShape(9.dp),
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 8.dp, horizontal = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .width(16.dp)
                .height(2.5.dp)
                .clip(CircleShape)
                .background(if (active) hw.onAccent else hw.hairlineStrong),
        )
        Text(
            text = label,
            color = if (active) hw.onAccent else hw.ink,
            fontFamily = tokens.monoFont,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PitchSemitoneStepperDeck(
    hw: KaraokeHardwarePalette,
    pitchSemitones: Float,
    formantLock: Boolean,
    onPitchChange: (Float) -> Unit,
    onToggleFormantLock: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val stInt = pitchSemitones.roundToInt().coerceIn(-6, 6)
    val pitchRatio = 2.0.pow(stInt / 12.0)
    val targetNote = ChromaticNotes[(stInt + 12) % 12]

    Column(
        verticalArrangement = Arrangement.spacedBy(9.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(hw.chassisWell)
            .border(1.dp, hw.hairline, RoundedCornerShape(12.dp))
            .padding(11.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = if (stInt != 0) hw.accent else hw.inkMuted,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = "KEY SHIFT ${if (stInt >= 0) "+$stInt" else "$stInt"} ST",
                    color = hw.ink,
                    fontFamily = tokens.monoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "C→$targetNote · ${String.format(Locale.US, "%.3fx", pitchRatio)}",
                    color = hw.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Formant Preservation Hardware Toggle
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (formantLock) hw.accent.copy(alpha = 0.18f) else hw.chassisRaised)
                    .border(
                        width = 1.dp,
                        color = if (formantLock) hw.accent.copy(alpha = 0.8f) else hw.hairline,
                        shape = RoundedCornerShape(5.dp),
                    )
                    .clickable(onClick = onToggleFormantLock)
                    .padding(horizontal = 7.dp, vertical = 3.dp),
            ) {
                Text(
                    text = if (formantLock) "FORMANT ON" else "FORMANT OFF",
                    color = if (formantLock) hw.accent else hw.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Direct-Tap 13-LED Semitone Ruler (-6 .. 0 .. +6)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(hw.scopeWell)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val tappedSt = (frac * 12f).roundToInt() - 6
                        onPitchChange(tappedSt.toFloat())
                    }
                }
                .padding(horizontal = 6.dp, vertical = 4.dp),
        ) {
            val steps = 13 // -6..+6
            val gap = 3.dp.toPx()
            val segW = (size.width - gap * (steps - 1)) / steps
            for (i in 0 until steps) {
                val stVal = i - 6
                val x = i * (segW + gap)
                val isCenter = stVal == 0
                val isSelected = stVal == stInt
                val isBetween = (stInt > 0 && stVal in 1..stInt) || (stInt < 0 && stVal in stInt..-1)

                val color = when {
                    isSelected -> hw.accent
                    isBetween -> hw.accent.copy(alpha = 0.45f)
                    isCenter -> hw.inkSecondary.copy(alpha = 0.6f)
                    else -> Color(0xFF212633)
                }
                val topInset = if (isCenter || isSelected) 0f else size.height * 0.18f
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, topInset),
                    size = Size(segW, size.height - topInset * 2f),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                )
            }
        }

        // Tactile Stepper Keycaps (-6 .. +6 ST)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            StepperPushButton(
                label = "-1 ST",
                icon = Icons.Rounded.Remove,
                hw = hw,
                highlighted = false,
                modifier = Modifier.weight(1f),
                onClick = { onPitchChange((stInt - 1).coerceIn(-6, 6).toFloat()) },
            )
            StepperPushButton(
                label = "0 RESET",
                icon = Icons.Rounded.Tune,
                hw = hw,
                highlighted = stInt == 0,
                modifier = Modifier.weight(1f),
                onClick = { onPitchChange(0f) },
            )
            StepperPushButton(
                label = "+1 ST",
                icon = Icons.Rounded.Add,
                hw = hw,
                highlighted = false,
                modifier = Modifier.weight(1f),
                onClick = { onPitchChange((stInt + 1).coerceIn(-6, 6).toFloat()) },
            )
        }
    }
}

@Composable
private fun StepperPushButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    hw: KaraokeHardwarePalette,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "stepper_scale",
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        modifier = modifier
            .height(34.dp)
            .scale(scale)
            .clip(RoundedCornerShape(8.dp))
            .background(if (highlighted) hw.accent else hw.chassisRaised)
            .border(1.dp, if (highlighted) hw.accent else hw.hairline, RoundedCornerShape(8.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (highlighted) hw.onAccent else hw.ink,
            modifier = Modifier.size(13.dp),
        )
        Text(
            text = label,
            color = if (highlighted) hw.onAccent else hw.ink,
            fontFamily = tokens.monoFont,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun VocalAmbienceHardwareDeck(
    hw: KaraokeHardwarePalette,
    selectedPreset: VocalAmbiencePreset,
    wetMix: Float,
    onSelectPreset: (VocalAmbiencePreset) -> Unit,
    onWetChange: (Float) -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val isWet = selectedPreset != VocalAmbiencePreset.DRY && wetMix > 0.02f

    Column(
        verticalArrangement = Arrangement.spacedBy(9.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(hw.chassisWell)
            .border(1.dp, hw.hairline, RoundedCornerShape(12.dp))
            .padding(11.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SurroundSound,
                    contentDescription = null,
                    tint = if (isWet) hw.accent else hw.inkMuted,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = "VOCAL AMBIENCE",
                    color = hw.ink,
                    fontFamily = tokens.monoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = if (isWet) {
                    String.format(Locale.US, "RT60 %.2fs · %dms · %d%%", selectedPreset.decaySec, selectedPreset.preDelayMs, (wetMix * 100f).roundToInt())
                } else {
                    "BYPASS · 0%"
                },
                color = if (isWet) hw.accent else hw.inkMuted,
                fontFamily = tokens.monoFont,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // 4 Mechanical Ambience Mode Switches (DRY | ECHO | ROOM | HALL)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            VocalAmbiencePreset.entries.forEach { preset ->
                val active = preset == selectedPreset
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) hw.accent else hw.chassisRaised)
                        .border(1.dp, if (active) hw.accent else hw.hairline, RoundedCornerShape(8.dp))
                        .clickable { onSelectPreset(preset) }
                        .padding(vertical = 7.dp, horizontal = 4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(if (active) hw.onAccent else hw.inkMuted.copy(alpha = 0.45f)),
                    )
                    Text(
                        text = preset.label,
                        color = if (active) hw.onAccent else hw.ink,
                        fontFamily = tokens.monoFont,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Expandable Impulse-Response Curve & Tactile Wet Fader when Ambience Active
        AnimatedVisibility(
            visible = isWet,
            enter = expandVertically(tween(200)) + fadeIn(tween(150)),
            exit = shrinkVertically(tween(160)) + fadeOut(tween(120)),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                // Impulse Response Acoustic Tail Preview Canvas
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(hw.scopeWell)
                        .border(1.dp, hw.hairline, RoundedCornerShape(7.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                ) {
                    val baseY = size.height
                    drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, baseY - 1f), Offset(size.width, baseY - 1f), 1f)

                    if (selectedPreset.isEchoTaps) {
                        // Discrete rhythmic slap-echo delay taps
                        val taps = 8
                        for (t in 0 until taps) {
                            val frac = t / (taps - 1f)
                            val x = 6.dp.toPx() + frac * (size.width - 12.dp.toPx())
                            val amp = exp(-t * 0.42f) * (0.35f + wetMix * 0.65f)
                            val topY = baseY - amp * size.height * 0.92f
                            drawLine(
                                color = if (t == 0) hw.ink else hw.accent.copy(alpha = (0.3f + amp * 0.7f).coerceIn(0.25f, 1f)),
                                start = Offset(x, baseY),
                                end = Offset(x, topY),
                                strokeWidth = 3.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                    } else {
                        // Smooth exponential room/hall diffuse reverb tail
                        val decayRate = if (selectedPreset == VocalAmbiencePreset.CONCERT_HALL) 2.2f else 4.2f
                        val bars = 32
                        val stepW = size.width / bars
                        for (i in 0 until bars) {
                            val frac = i / bars.toFloat()
                            val shimmer = 0.85f + 0.15f * sin(i * 2.1f)
                            val amp = exp(-frac * decayRate) * shimmer * (0.30f + wetMix * 0.70f)
                            val x = i * stepW + stepW * 0.5f
                            val topY = baseY - amp * size.height * 0.92f
                            drawLine(
                                color = hw.accent.copy(alpha = (0.25f + amp * 0.75f).coerceIn(0.2f, 1f)),
                                start = Offset(x, baseY),
                                end = Offset(x, topY),
                                strokeWidth = (stepW * 0.55f).coerceAtLeast(2f),
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                }

                // Tactile Horizontal Wet-Mix Hardware Fader
                var lastWetTick by remember { mutableFloatStateOf((wetMix * 10f).roundToInt().toFloat()) }
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(hw.scopeWell)
                        .border(1.dp, hw.hairline, RoundedCornerShape(7.dp))
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val v = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onWetChange(v)
                            }
                        }
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                val v = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val tick = (v * 10f).roundToInt().toFloat()
                                if (tick != lastWetTick) {
                                    lastWetTick = tick
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                }
                                onWetChange(v)
                            }
                        },
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp)) {
                        val cy = size.height / 2f
                        drawLine(Color(0xFF262C3B), Offset(0f, cy), Offset(size.width, cy), 4.dp.toPx(), StrokeCap.Round)
                        val thumbX = size.width * wetMix.coerceIn(0f, 1f)
                        drawLine(hw.accent, Offset(0f, cy), Offset(thumbX, cy), 4.dp.toPx(), StrokeCap.Round)
                        // Machined fader cap
                        val capW = 14.dp.toPx()
                        val capH = 18.dp.toPx()
                        drawRoundRect(
                            color = hw.ink,
                            topLeft = Offset((thumbX - capW / 2f).coerceIn(0f, size.width - capW), cy - capH / 2f),
                            size = Size(capW, capH),
                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                        )
                        val centerLineX = (thumbX).coerceIn(capW / 2f, size.width - capW / 2f)
                        drawLine(
                            color = hw.onAccent,
                            start = Offset(centerLineX, cy - 5.dp.toPx()),
                            end = Offset(centerLineX, cy + 5.dp.toPx()),
                            strokeWidth = 1.5.dp.toPx(),
                        )
                    }
                }
            }
        }
    }
}

// =================================================================================================
// HARDWARE SONG CREDITS & MASTERING DOSSIER DIALOG
// =================================================================================================

private data class DossierColors(
    val isDark: Boolean,
    val scrim: Color,
    val sheet: Color,
    val plate: Color,
    val plateWell: Color,
    val displayWell: Color,
    val hairline: Color,
    val hairlineStrong: Color,
    val ink: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val displayInk: Color,
    val displayMuted: Color,
    val accent: Color,
    val onAccent: Color,
)

private fun resolveDossierColors(isDark: Boolean): DossierColors {
    return if (isDark) {
        DossierColors(
            isDark = true,
            scrim = Color(0xD407080C),
            sheet = Color(0xFF141519),
            plate = Color(0xFF1C1F26),
            plateWell = Color(0xFF101216),
            displayWell = Color(0xFF0A0C10),
            hairline = Color(0xFF2B303D),
            hairlineStrong = Color(0xFF424A5C),
            ink = Color(0xFFF3F1EA),
            inkSecondary = Color(0xFFBCC1CE),
            inkMuted = Color(0xFF7D8494),
            displayInk = Color(0xFFF4F2EB),
            displayMuted = Color(0xFF838A9B),
            accent = Color(0xFFC8FF2E),
            onAccent = Color(0xFF101215),
        )
    } else {
        DossierColors(
            isDark = false,
            scrim = Color(0xBC0A0B0F),
            sheet = Color(0xFFF4F1EA),
            plate = Color(0xFFFCFBF7),
            plateWell = Color(0xFFE9E4D8),
            displayWell = Color(0xFF15171C),
            hairline = Color(0xFFD2CBB9),
            hairlineStrong = Color(0xFF181A20),
            ink = Color(0xFF14161B),
            inkSecondary = Color(0xFF3E424D),
            inkMuted = Color(0xFF6A6F7B),
            displayInk = Color(0xFFF4F2EB),
            displayMuted = Color(0xFF8C93A4),
            accent = Color(0xFFC8FF2E),
            onAccent = Color(0xFF121417),
        )
    }
}

/**
 * Hardware Song-Credits & Mastering Dossier Sheet (Performed By, Release/Catalog,
 * Songwriters, Production & Engineering, Audio Mastering Telemetry, ISRC Barcode, and Liner Notes).
 */
@Composable
fun BounzeSongCreditsSheetDialog(
    track: TrackEntity,
    writers: List<String> = emptyList(),
    producers: List<String> = emptyList(),
    recordLabel: String = "",
    isrc: String = "",
    releaseDate: String = "",
    onDismiss: () -> Unit,
    onOpenArtist: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val view = LocalView.current
    val tokens = LocalOrngTokens.current
    val colors = remember(tokens.palette.isDark) { resolveDossierColors(tokens.palette.isDark) }

    var copiedSpec by remember { mutableStateOf(false) }
    var copiedIsrc by remember { mutableStateOf(false) }

    LaunchedEffect(copiedSpec) {
        if (copiedSpec) {
            delay(1800L)
            copiedSpec = false
        }
    }
    LaunchedEffect(copiedIsrc) {
        if (copiedIsrc) {
            delay(1800L)
            copiedIsrc = false
        }
    }

    // Consolidate explicit args + TrackEntity embedded metadata cleanly without duplicates
    val performers = remember(track.artist, track.albumArtist) {
        buildList {
            if (track.artist.isNotBlank()) add(track.artist.trim())
            if (track.albumArtist.isNotBlank() && !track.albumArtist.equals(track.artist, ignoreCase = true)) {
                add(track.albumArtist.trim())
            }
        }.ifEmpty { listOf("Unknown Artist") }
    }

    val mergedWriters = remember(writers, track.composer, track.lyricist, track.arranger) {
        (writers + splitCreditNames(track.composer) + splitCreditNames(track.lyricist) + splitCreditNames(track.arranger))
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase(Locale.US) }
    }

    val mergedProducers = remember(producers, track.producer, track.engineer) {
        (producers + splitCreditNames(track.producer) + splitCreditNames(track.engineer))
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase(Locale.US) }
    }

    val resolvedLabel = remember(recordLabel, track.distributor) {
        recordLabel.ifBlank { track.distributor }.trim()
    }
    val resolvedIsrc = remember(isrc, track.isrc) {
        isrc.ifBlank { track.isrc }.trim().uppercase(Locale.US)
    }
    val resolvedReleaseDate = remember(releaseDate, track.releaseDate, track.year) {
        releaseDate.ifBlank { track.releaseDate }.ifBlank { if (track.year > 1900) "${track.year}" else "" }.trim()
    }
    val resolvedMoodTags = remember(track.moodTags) {
        track.moodTags.split(",").map { it.trim() }.filter { it.isNotBlank() }.take(5)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(colors.scrim)
                .statusBarsPadding()
                .navigationBarsPadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                )
                .padding(horizontal = 14.dp, vertical = 18.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.sheet)
                    .border(1.5.dp, colors.hairlineStrong, RoundedCornerShape(20.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                // Archival corner screws & top milled highlight
                Canvas(modifier = Modifier.matchParentSize()) {
                    val r = 2.dp.toPx()
                    val inset = 8.dp.toPx()
                    val screw = colors.hairlineStrong.copy(alpha = 0.45f)
                    drawCircle(screw, r, Offset(inset, inset))
                    drawCircle(screw, r, Offset(size.width - inset, inset))
                    drawCircle(screw, r, Offset(inset, size.height - inset))
                    drawCircle(screw, r, Offset(size.width - inset, size.height - inset))
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                ) {
                    // 1. Dossier Header Masthead
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "BNZ-ARCH // CREDITS DOSSIER",
                                    color = colors.inkMuted,
                                    fontFamily = tokens.monoFont,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (track.isHiRes) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(colors.accent)
                                            .padding(horizontal = 5.dp, vertical = 1.5.dp),
                                    ) {
                                        Text(
                                            text = "HI-RES",
                                            color = colors.onAccent,
                                            fontFamily = tokens.monoFont,
                                            fontSize = 7.5.sp,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            Text(
                                text = track.title.ifBlank { "Untitled Master" },
                                color = colors.ink,
                                fontFamily = tokens.displayFont,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${track.artist.ifBlank { "Unknown Artist" }} · ${track.album.ifBlank { "Single" }}",
                                color = colors.inkSecondary,
                                fontFamily = tokens.bodyFont,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Spacer(Modifier.width(10.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (copiedSpec) colors.accent else colors.plate)
                                    .border(1.2.dp, colors.hairlineStrong, RoundedCornerShape(9.dp))
                                    .clickable {
                                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                        val summary = buildCreditsPlainText(
                                            track = track,
                                            writers = mergedWriters,
                                            producers = mergedProducers,
                                            label = resolvedLabel,
                                            isrc = resolvedIsrc,
                                            releaseDate = resolvedReleaseDate,
                                        )
                                        copyPlainText(context, "BOUNZE Track Credits", summary)
                                        copiedSpec = true
                                    }
                                    .padding(horizontal = 9.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = if (copiedSpec) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy Credits",
                                        tint = if (copiedSpec) colors.onAccent else colors.ink,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = if (copiedSpec) "COPIED" else "SPEC",
                                        color = if (copiedSpec) colors.onAccent else colors.ink,
                                        fontFamily = tokens.monoFont,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(colors.plate)
                                    .border(1.2.dp, colors.hairlineStrong, RoundedCornerShape(9.dp))
                                    .clickable {
                                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                        onDismiss()
                                    },
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close",
                                    tint = colors.ink,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                    }

                    // 2. Technical Mastering Telemetry Plate + Nyquist / Dynamic Range Scope
                    MasteringTelemetryPlate(
                        track = track,
                        colors = colors,
                    )

                    // 3. Section 01: Performed By
                    DossierCreditSection(
                        index = "01",
                        heading = "PERFORMED BY",
                        colors = colors,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            performers.forEach { person ->
                                TappableCreditPersonRow(
                                    name = person,
                                    roleTag = if (person.equals(track.artist, ignoreCase = true)) "PRIMARY" else "ALBUM",
                                    colors = colors,
                                    onClick = {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        onOpenArtist(person)
                                    },
                                )
                            }
                        }
                    }

                    // 4. Section 02: Release & Catalog Index
                    DossierCreditSection(
                        index = "02",
                        heading = "RELEASE & CATALOG",
                        colors = colors,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            CatalogKeyValueRow("ALBUM", track.album.ifBlank { "Single" }, colors)
                            CatalogKeyValueRow(
                                "DISC / TRACK",
                                "D${track.discNumber.ifBlank { "1" }} · TRK ${String.format(Locale.US, "%02d", track.trackNumber.coerceAtLeast(1))}",
                                colors,
                            )
                            CatalogKeyValueRow("DURATION", formatCreditsDuration(track.durationMs), colors)
                            CatalogKeyValueRow("GENRE", track.genre.ifBlank { "Unclassified" }, colors)
                            if (resolvedReleaseDate.isNotBlank()) {
                                CatalogKeyValueRow("RELEASED", resolvedReleaseDate, colors)
                            }
                            if (track.folderLabel.isNotBlank()) {
                                CatalogKeyValueRow("VAULT", track.folderLabel, colors)
                            }
                        }
                    }

                    // 5. Section 03: Songwriters & Composers
                    if (mergedWriters.isNotEmpty()) {
                        DossierCreditSection(
                            index = "03",
                            heading = "WRITTEN & COMPOSED BY",
                            colors = colors,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                mergedWriters.forEach { writer ->
                                    TappableCreditPersonRow(
                                        name = writer,
                                        roleTag = "WRITER",
                                        colors = colors,
                                        onClick = {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            onOpenArtist(writer)
                                        },
                                    )
                                }
                            }
                        }
                    }

                    // 6. Section 04: Production & Engineering
                    if (mergedProducers.isNotEmpty()) {
                        DossierCreditSection(
                            index = "04",
                            heading = "PRODUCED & ENGINEERED BY",
                            colors = colors,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                mergedProducers.forEach { prod ->
                                    TappableCreditPersonRow(
                                        name = prod,
                                        roleTag = "STUDIO",
                                        colors = colors,
                                        onClick = {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            onOpenArtist(prod)
                                        },
                                    )
                                }
                            }
                        }
                    }

                    // 7. Section 05: Rights, Label & Procedural ISRC Barcode
                    if (resolvedLabel.isNotBlank() || resolvedIsrc.isNotBlank() || track.copyright.isNotBlank()) {
                        DossierCreditSection(
                            index = "05",
                            heading = "COLOPHON & RIGHTS",
                            colors = colors,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                if (resolvedLabel.isNotBlank()) {
                                    CatalogKeyValueRow("LABEL", resolvedLabel, colors)
                                }
                                if (track.copyright.isNotBlank()) {
                                    CatalogKeyValueRow("COPYRIGHT", track.copyright, colors)
                                }
                                if (resolvedIsrc.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(colors.plateWell)
                                            .border(1.dp, colors.hairline, RoundedCornerShape(9.dp))
                                            .clickable {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                copyPlainText(context, "ISRC", resolvedIsrc)
                                                copiedIsrc = true
                                            }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (copiedIsrc) "ISRC COPIED" else "ISRC CATALOG CODE",
                                                color = colors.inkMuted,
                                                fontFamily = tokens.monoFont,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = resolvedIsrc,
                                                color = colors.ink,
                                                fontFamily = tokens.monoFont,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Black,
                                                letterSpacing = 1.1.sp,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        IsrcBarcodeCanvas(
                                            seed = resolvedIsrc,
                                            barColor = colors.ink,
                                            modifier = Modifier.size(width = 86.dp, height = 26.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 8. Section 06: Studio Liner Notes & Mood Stamp Tags
                    if (track.linerNotes.isNotBlank() || resolvedMoodTags.isNotEmpty()) {
                        DossierCreditSection(
                            index = "06",
                            heading = "LINER NOTES & TAGS",
                            colors = colors,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (track.linerNotes.isNotBlank()) {
                                    Text(
                                        text = track.linerNotes.trim(),
                                        color = colors.inkSecondary,
                                        fontFamily = tokens.bodyFont,
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp,
                                    )
                                }
                                if (resolvedMoodTags.isNotEmpty()) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        resolvedMoodTags.take(4).forEach { tag ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(colors.plateWell)
                                                    .border(1.dp, colors.hairline, RoundedCornerShape(6.dp))
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                            ) {
                                                Text(
                                                    text = tag.uppercase(Locale.US),
                                                    color = colors.ink,
                                                    fontFamily = tokens.monoFont,
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MasteringTelemetryPlate(
    track: TrackEntity,
    colors: DossierColors,
) {
    val tokens = LocalOrngTokens.current
    val codecLabel = track.codec.ifBlank { "PCM" }.uppercase(Locale.US)
    val bitDepth = track.bitDepth.coerceAtLeast(16)
    val sampleHz = track.sampleRateHz.coerceAtLeast(44100)
    val sampleKhzLabel = if (sampleHz % 1000 == 0) "${sampleHz / 1000} kHz" else String.format(Locale.US, "%.1f kHz", sampleHz / 1000f)
    val nyquistKhz = sampleHz / 2000f
    val dynamicRangeDb = (bitDepth * 6.02f).roundToInt().coerceIn(96, 192)
    val channelLabel = if (track.channels == 1) "MONO 1.0" else "STEREO 2.0"

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(colors.displayWell)
            .border(1.2.dp, colors.hairlineStrong, RoundedCornerShape(13.dp))
            .padding(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = "MASTERING TELEMETRY",
                    color = colors.displayMuted,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "NYQUIST ${String.format(Locale.US, "%.1f", nyquistKhz)} kHz · DR ${dynamicRangeDb} dB",
                color = colors.accent,
                fontFamily = tokens.monoFont,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // 2x4 Tabular Mastering Spec Grid
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            MasteringSpecCell("CODEC", codecLabel, colors, Modifier.weight(1f))
            MasteringSpecCell("DEPTH", "$bitDepth-BIT", colors, Modifier.weight(1f))
            MasteringSpecCell("RATE", sampleKhzLabel, colors, Modifier.weight(1f))
            MasteringSpecCell("BITRATE", "${track.bitrateKbps.coerceAtLeast(128)}k", colors, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            MasteringSpecCell("STAGE", channelLabel, colors, Modifier.weight(1f))
            MasteringSpecCell("TEMPO", "${track.bpm.coerceAtLeast(60)} BPM", colors, Modifier.weight(1f))
            MasteringSpecCell("KEY", track.musicalKey.ifBlank { "—" }, colors, Modifier.weight(1f))
            MasteringSpecCell("R-GAIN", String.format(Locale.US, "%+.1f dB", track.replayGainDb), colors, Modifier.weight(1f))
        }

        // Miniature Bandwidth Ceiling & Dynamic Headroom Bar
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp),
        ) {
            val segments = 24
            val gap = 2.dp.toPx()
            val segW = (size.width - gap * (segments - 1)) / segments
            val fillFrac = ((sampleHz.toFloat() / 96_000f) * 0.55f + (bitDepth.toFloat() / 32f) * 0.45f).coerceIn(0.32f, 1f)
            val litCount = (fillFrac * segments).roundToInt()

            for (i in 0 until segments) {
                val x = i * (segW + gap)
                val lit = i < litCount
                drawRoundRect(
                    color = if (lit) colors.accent.copy(alpha = 0.45f + (i / segments.toFloat()) * 0.55f) else Color(0xFF212633),
                    topLeft = Offset(x, 0f),
                    size = Size(segW, size.height),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                )
            }
        }
    }
}

@Composable
private fun MasteringSpecCell(
    label: String,
    value: String,
    colors: DossierColors,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(7.dp))
            .padding(horizontal = 7.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            color = colors.displayMuted,
            fontFamily = tokens.monoFont,
            fontSize = 7.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            color = colors.displayInk,
            fontFamily = tokens.monoFont,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DossierCreditSection(
    index: String,
    heading: String,
    colors: DossierColors,
    content: @Composable () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(colors.plate)
            .border(1.dp, colors.hairline, RoundedCornerShape(13.dp))
            .padding(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = index,
                color = colors.inkMuted,
                fontFamily = tokens.monoFont,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                modifier = Modifier
                    .size(width = 1.dp, height = 9.dp)
                    .background(colors.hairlineStrong),
            )
            Text(
                text = heading,
                color = colors.inkMuted,
                fontFamily = tokens.monoFont,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.9.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
        content()
    }
}

@Composable
private fun TappableCreditPersonRow(
    name: String,
    roleTag: String,
    colors: DossierColors,
    onClick: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(colors.plateWell)
            .border(1.dp, colors.hairline, RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                color = colors.ink,
                fontFamily = tokens.displayFont,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = roleTag,
                color = colors.inkMuted,
                fontFamily = tokens.monoFont,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Open Artist",
                tint = colors.inkSecondary,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

@Composable
private fun CatalogKeyValueRow(
    label: String,
    value: String,
    colors: DossierColors,
) {
    val tokens = LocalOrngTokens.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp),
    ) {
        Text(
            text = label,
            color = colors.inkMuted,
            fontFamily = tokens.monoFont,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            color = colors.ink,
            fontFamily = tokens.monoFont,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun IsrcBarcodeCanvas(
    seed: String,
    barColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        var hash = 2166136261L
        seed.forEach { ch -> hash = (hash xor ch.code.toLong()) * 16777619L }

        val bars = 26
        val slot = size.width / bars
        for (i in 0 until bars) {
            val isGuard = i == 0 || i == 1 || i == bars - 2 || i == bars - 1
            val bit = ((hash ushr (i % 48)) xor (i.toLong() * 13L)) and 3L
            val draw = isGuard || bit != 0L
            if (draw) {
                val widthFactor = if (isGuard) 0.52f else if (bit == 3L) 0.78f else 0.44f
                drawRect(
                    color = barColor,
                    topLeft = Offset(i * slot, 0f),
                    size = Size((slot * widthFactor).coerceAtLeast(1.2f), size.height),
                )
            }
        }
    }
}

private fun splitCreditNames(raw: String): List<String> {
    if (raw.isBlank()) return emptyList()
    return raw.split(",", ";", "/", "&")
        .map { it.trim() }
        .filter { it.isNotBlank() }
}

private fun formatCreditsDuration(durationMs: Long): String {
    val totalSec = (durationMs / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

private fun copyPlainText(context: Context, label: String, text: String) {
    runCatching {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        manager?.setPrimaryClip(ClipData.newPlainText(label, text))
    }
}

private fun buildCreditsPlainText(
    track: TrackEntity,
    writers: List<String>,
    producers: List<String>,
    label: String,
    isrc: String,
    releaseDate: String,
): String {
    return buildString {
        appendLine("BOUNZE! MASTER CREDITS DOSSIER")
        appendLine("Title: ${track.title}")
        appendLine("Artist: ${track.artist}")
        appendLine("Album: ${track.album.ifBlank { "Single" }}")
        appendLine("Audio: ${track.technicalBadge} | ${track.bpm} BPM")
        if (writers.isNotEmpty()) appendLine("Writers: ${writers.joinToString(", ")}")
        if (producers.isNotEmpty()) appendLine("Producers: ${producers.joinToString(", ")}")
        if (label.isNotBlank()) appendLine("Label: $label")
        if (releaseDate.isNotBlank()) appendLine("Released: $releaseDate")
        if (isrc.isNotBlank()) appendLine("ISRC: $isrc")
    }.trim()
}
