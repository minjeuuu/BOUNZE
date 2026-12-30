package com.example.orng.ui.studio

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// ─────────────────────────────────────────────────────────────────────────────
// 1980s Chrome & Gunmetal Hi-Fi Stereo Boombox Stage — Hardware Models
// ─────────────────────────────────────────────────────────────────────────────

private enum class BoomboxEqPreset(
    val label: String,
    val shortLabel: String,
    val bandWeights: FloatArray,
    val bassBoostFactor: Float,
    val ledColor: Color
) {
    FLAT(
        label = "FLAT",
        shortLabel = "FLAT",
        bandWeights = floatArrayOf(1.00f, 1.00f, 1.00f, 1.00f, 1.00f, 1.00f, 1.00f, 1.00f, 1.00f, 1.00f),
        bassBoostFactor = 1.00f,
        ledColor = Color(0xFF4ADE80)
    ),
    BASS_BOOST(
        label = "BASS BOOST",
        shortLabel = "BASS+",
        bandWeights = floatArrayOf(1.48f, 1.42f, 1.28f, 1.10f, 0.94f, 0.92f, 0.96f, 1.04f, 1.12f, 1.16f),
        bassBoostFactor = 1.38f,
        ledColor = Color(0xFFFF6B35)
    ),
    LOUDNESS(
        label = "LOUDNESS",
        shortLabel = "LOUD",
        bandWeights = floatArrayOf(1.36f, 1.28f, 1.12f, 0.92f, 0.86f, 0.88f, 1.04f, 1.20f, 1.32f, 1.38f),
        bassBoostFactor = 1.24f,
        ledColor = Color(0xFFFBBF24)
    ),
    CLUB(
        label = "CLUB",
        shortLabel = "CLUB",
        bandWeights = floatArrayOf(1.44f, 1.38f, 1.20f, 1.02f, 1.08f, 1.16f, 1.22f, 1.28f, 1.30f, 1.24f),
        bassBoostFactor = 1.32f,
        ledColor = Color(0xFF38BDF8)
    )
}

private enum class BoomboxPianoKey(
    val code: String,
    val glyph: String,
    val isRecordAccent: Boolean = false
) {
    REC("REC", "●", isRecordAccent = true),
    PLAY("PLAY", "▶"),
    REW("REW", "◀◀"),
    FF("FF", "▶▶"),
    STOP_EJECT("STOP", "■⏏"),
    PAUSE("PAUSE", "❚❚")
}

private enum class BoomboxTapeDirection(val symbol: String, val label: String) {
    FORWARD("►", "SIDE A"),
    REVERSE("◄", "SIDE B")
}

private object BoomboxPalette {
    val ChassisDeep = Color(0xFF14171D)
    val ChassisGunmetal = Color(0xFF232833)
    val ChassisMid = Color(0xFF303746)
    val ChassisLight = Color(0xFF475063)
    val ChromeBright = Color(0xFFF1F5F9)
    val ChromeSilver = Color(0xFFCBD5E1)
    val ChromeMid = Color(0xFF94A3B8)
    val ChromeDark = Color(0xFF475569)
    val ChromeShadow = Color(0xFF1E242E)
    val PaperConeDark = Color(0xFF1A1D24)
    val PaperConeMid = Color(0xFF2B303C)
    val PaperConeLight = Color(0xFF3C4352)
    val RubberSurround = Color(0xFF111318)
    val SilkscreenWhite = Color(0xFFE6ECF5)
    val SilkscreenMuted = Color(0xFF9AA5B8)
    val LedGreen = Color(0xFF22C55E)
    val LedGreenBright = Color(0xFF6EF79C)
    val LedAmber = Color(0xFFF59E0B)
    val LedAmberBright = Color(0xFFFDE047)
    val LedRed = Color(0xFFEF4444)
    val LedRedBright = Color(0xFFFF6B6B)
    val PiezoCyan = Color(0xFF7DD3FC)
    val CassetteTint = Color(0xFF121A24)
    val MagneticTape = Color(0xFF3A2419)
    val MagneticTapeSheen = Color(0xFF6E4735)
}

private fun parseBoomboxHexColor(hex: String, fallback: Color): Color {
    return try {
        val clean = hex.trim().removePrefix("#")
        val value = clean.toLong(16)
        when (clean.length) {
            6 -> Color((0xFF000000L or value).toInt())
            8 -> Color(value.toInt())
            else -> fallback
        }
    } catch (_: Throwable) {
        fallback
    }
}

private val EqBandFrequencies = listOf("60", "125", "250", "500", "1K", "2K", "4K", "8K", "12K", "16K")

// ─────────────────────────────────────────────────────────────────────────────
// Public Entrypoint Composable
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun BounzeStudioBoomboxStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val haptics = LocalHapticFeedback.current

    // Interactive hardware controls
    var eqPreset by remember { mutableStateOf(BoomboxEqPreset.BASS_BOOST) }
    var tapeDirection by remember { mutableStateOf(BoomboxTapeDirection.FORWARD) }
    var antennasExtended by remember { mutableStateOf(false) }
    var grilleMeshEnabled by remember { mutableStateOf(true) }
    var pressedKey by remember { mutableStateOf(if (isPlaying) BoomboxPianoKey.PLAY else BoomboxPianoKey.PAUSE) }
    var doorEjected by remember { mutableStateOf(false) }
    var recArmed by remember { mutableStateOf(false) }

    // Rotary aluminum knob states
    var balanceKnob by remember { mutableFloatStateOf(0f) }   // -1f (L) .. +1f (R)
    var bassKnob by remember { mutableFloatStateOf(0.68f) }   // 0f .. 1f
    var trebleKnob by remember { mutableFloatStateOf(0.58f) } // 0f .. 1f

    // Keep transport key synced cleanly with playback state unless user engaged FF/REW/EJECT
    LaunchedEffect(isPlaying) {
        if (!doorEjected && pressedKey != BoomboxPianoKey.FF && pressedKey != BoomboxPianoKey.REW) {
            pressedKey = if (isPlaying) BoomboxPianoKey.PLAY else BoomboxPianoKey.PAUSE
        }
    }

    // Track seed palette for cassette label fallback & subtle accent bounce
    val seedColor = remember(track.artSeedColorHex) {
        parseBoomboxHexColor(track.artSeedColorHex, Color(0xFF60A5FA))
    }
    val accentColor = remember(track.artAccentColorHex) {
        parseBoomboxHexColor(track.artAccentColorHex, Color(0xFFF59E0B))
    }

    // Smooth hardware animations
    val antennaProgress by animateFloatAsState(
        targetValue = if (antennasExtended) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
        label = "boomboxAntenna"
    )
    val ejectTilt by animateFloatAsState(
        targetValue = if (doorEjected) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "boomboxDoorEject"
    )

    // Real-time physics state updated at display refresh rate
    val eqBarLevels = remember { mutableStateListOf<Float>().apply { repeat(10) { add(0.08f) } } }
    val eqPeakLevels = remember { mutableStateListOf<Float>().apply { repeat(10) { add(0.10f) } } }
    val eqPeakHoldTimers = remember { FloatArray(10) }

    var leftWooferExcursion by remember { mutableFloatStateOf(0f) }
    var rightWooferExcursion by remember { mutableFloatStateOf(0f) }
    var tweeterShimmer by remember { mutableFloatStateOf(0f) }
    var leftSpoolAngle by remember { mutableFloatStateOf(18f) }
    var rightSpoolAngle by remember { mutableFloatStateOf(64f) }
    var tapeLinearPhase by remember { mutableFloatStateOf(0f) }
    var ambientClock by remember { mutableFloatStateOf(0f) }

    val latestTelemetry by rememberUpdatedState(telemetry)
    val latestPlaying by rememberUpdatedState(isPlaying)
    val latestPreset by rememberUpdatedState(eqPreset)
    val latestBalance by rememberUpdatedState(balanceKnob)
    val latestBass by rememberUpdatedState(bassKnob)
    val latestTreble by rememberUpdatedState(trebleKnob)
    val latestKey by rememberUpdatedState(pressedKey)
    val latestDirection by rememberUpdatedState(tapeDirection)
    val latestEjected by rememberUpdatedState(doorEjected)

    // 60/120fps Hardware Physics & Ballistic EQ Loop
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (lastNanos == 0L) 0.016f else ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = now
                ambientClock = (ambientClock + dt) % 3600f

                val tel = latestTelemetry
                val playing = latestPlaying && !latestEjected
                val preset = latestPreset

                // Balance channel multipliers
                val leftBal = (1f - latestBalance.coerceAtLeast(0f) * 0.65f).coerceIn(0.25f, 1.25f)
                val rightBal = (1f + latestBalance.coerceAtMost(0f) * 0.65f).coerceIn(0.25f, 1.25f)
                val bassGain = (0.55f + latestBass * 0.95f) * preset.bassBoostFactor
                val trebleGain = 0.45f + latestTreble * 1.10f

                // Compute organic idle breathing when playing with low telemetry so woofers stay tactile
                val idlePulse = if (playing) {
                    (0.10f + 0.06f * sin(ambientClock * 6.4f) + 0.04f * sin(ambientClock * 13.2f)).coerceAtLeast(0f)
                } else {
                    0f
                }

                // Target physical woofer excursions driven by subBass + bass + stereo VU + beatPulse
                val lowEndCore = (tel.subBassEnergy * 0.62f + tel.bassEnergy * 0.48f + tel.beatPulse * 0.30f)
                val targetLeft = if (playing) {
                    ((lowEndCore * 0.72f + tel.leftVu * 0.44f + idlePulse) * leftBal * bassGain).coerceIn(0f, 1.25f)
                } else {
                    0f
                }
                val targetRight = if (playing) {
                    ((lowEndCore * 0.72f + tel.rightVu * 0.44f + idlePulse) * rightBal * bassGain).coerceIn(0f, 1.25f)
                } else {
                    0f
                }

                // Fast attack, taut paper-cone suspension decay
                val attackRate = 28f
                val decayRate = 11f
                leftWooferExcursion += (targetLeft - leftWooferExcursion) *
                    (if (targetLeft > leftWooferExcursion) attackRate else decayRate).times(dt).coerceAtMost(1f)
                rightWooferExcursion += (targetRight - rightWooferExcursion) *
                    (if (targetRight > rightWooferExcursion) attackRate else decayRate).times(dt).coerceAtMost(1f)

                // Piezo tweeter high-frequency shimmer
                val targetTweeter = if (playing) {
                    ((tel.trebleEnergy * 0.85f + tel.midEnergy * 0.25f + tel.peakLevel * 0.20f) * trebleGain)
                        .coerceIn(0f, 1.15f)
                } else {
                    0f
                }
                tweeterShimmer += (targetTweeter - tweeterShimmer) * (16f * dt).coerceAtMost(1f)

                // 10-band LED Graphic EQ with authentic peak-hold LEDs
                val bins = tel.fftBins
                val binCount = bins.size
                for (band in 0 until 10) {
                    val rawSample = if (binCount >= 10) {
                        val startIdx = (band * binCount) / 10
                        val endIdx = (((band + 1) * binCount) / 10).coerceAtLeast(startIdx + 1).coerceAtMost(binCount)
                        var sum = 0f
                        for (i in startIdx until endIdx) {
                            sum += bins[i]
                        }
                        sum / (endIdx - startIdx).toFloat()
                    } else if (binCount > 0) {
                        bins[band % binCount]
                    } else {
                        0f
                    }

                    // Band tilt from Bass & Treble knobs
                    val bandNorm = band / 9f
                    val knobWeight = (1f - bandNorm) * (0.65f + latestBass * 0.70f) +
                        bandNorm * (0.65f + latestTreble * 0.70f)

                    val synthWave = if (playing) {
                        val harmonic = 0.5f + 0.5f * sin(ambientClock * (3.2f + band * 0.85f) + band * 1.1f)
                        (tel.overallEnergy * 0.35f + 0.08f) * harmonic
                    } else {
                        0f
                    }

                    val targetLevel = if (playing) {
                        ((rawSample * 1.18f + synthWave * 0.32f) * preset.bandWeights[band] * knobWeight)
                            .coerceIn(0.05f, 1f)
                    } else {
                        0.03f
                    }

                    val cur = eqBarLevels[band]
                    val next = if (targetLevel > cur) {
                        cur + (targetLevel - cur) * (24f * dt).coerceAtMost(1f)
                    } else {
                        cur + (targetLevel - cur) * (8.5f * dt).coerceAtMost(1f)
                    }
                    eqBarLevels[band] = next

                    // Peak-hold cap physics
                    if (next >= eqPeakLevels[band]) {
                        eqPeakLevels[band] = next
                        eqPeakHoldTimers[band] = 0.42f
                    } else {
                        if (eqPeakHoldTimers[band] > 0f) {
                            eqPeakHoldTimers[band] -= dt
                        } else {
                            eqPeakLevels[band] = (eqPeakLevels[band] - dt * 0.52f).coerceAtLeast(next)
                        }
                    }
                }

                // Dual cassette spool angular kinematics
                val dirSign = if (latestDirection == BoomboxTapeDirection.FORWARD) 1f else -1f
                val transportSpeed = when {
                    latestEjected -> 0f
                    latestKey == BoomboxPianoKey.FF -> 5.2f * dirSign
                    latestKey == BoomboxPianoKey.REW -> -5.2f * dirSign
                    latestKey == BoomboxPianoKey.STOP_EJECT || latestKey == BoomboxPianoKey.PAUSE -> 0f
                    playing -> 1.0f * dirSign
                    else -> 0f
                }
                if (abs(transportSpeed) > 0.001f) {
                    leftSpoolAngle = (leftSpoolAngle + transportSpeed * 68f * dt) % 360f
                    rightSpoolAngle = (rightSpoolAngle + transportSpeed * 84f * dt) % 360f
                    tapeLinearPhase = (tapeLinearPhase + transportSpeed * 1.6f * dt) % 1f
                }
            }
        }
    }

    // Outer responsive container
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        lerp(Color(0xFF1A202C), seedColor, 0.14f),
                        Color(0xFF0B0E14),
                        Color(0xFF06080C)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(Color(0x55FFFFFF), Color(0x18FFFFFF), Color(0x33000000))
                ),
                shape = RoundedCornerShape(22.dp)
            )
            .padding(horizontal = 10.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        val compactMode = maxWidth < 340.dp

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // 1. TOP CARRY HANDLE + FOLDING TELESCOPING WHIP ANTENNAS
            BoomboxTopHandleAndAntennas(
                antennaProgress = antennaProgress,
                onToggleAntennas = {
                    antennasExtended = !antennasExtended
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compactMode) 44.dp else 52.dp)
            )

            // 2. MAIN SCULPTED 1980s CHROME-AND-GUNMETAL CHASSIS
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .drawBehind {
                        drawBoomboxChassisBackdrop(
                            beatPulse = telemetry.beatPulse,
                            overallEnergy = telemetry.overallEnergy,
                            accentColor = accentColor
                        )
                    }
                    .padding(horizontal = 9.dp, vertical = 8.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // 2A. UPPER CHROME BRAND BEZEL & LED STATUS BAR
                    BoomboxTopBrandBezel(
                        track = track,
                        isPlaying = isPlaying && !doorEjected,
                        isClipping = telemetry.isClipping,
                        beatPulse = telemetry.beatPulse,
                        grilleMeshEnabled = grilleMeshEnabled,
                        onToggleGrille = {
                            grilleMeshEnabled = !grilleMeshEnabled
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    )

                    // 2B. MAIN FACEPLATE: LEFT WOOFER + CENTER DECK + RIGHT WOOFER
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // LEFT SPEAKER COLUMN (Piezo Horn Tweeter + Oversized Ribbed Paper-Cone Woofer)
                        BoomboxSpeakerColumn(
                            channelLabel = "L",
                            wooferExcursion = leftWooferExcursion,
                            tweeterShimmer = tweeterShimmer,
                            beatPulse = telemetry.beatPulse,
                            grilleMeshEnabled = grilleMeshEnabled,
                            isLeftSide = true,
                            onTapSpeaker = {
                                grilleMeshEnabled = !grilleMeshEnabled
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            modifier = Modifier.weight(0.95f)
                        )

                        // CENTER CONSOLE DECK (10-Band LED EQ + Translucent Cassette Door + Silkscreen)
                        Column(
                            modifier = Modifier.weight(1.26f),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // 10-Band Segmented LED Graphic Equalizer + Preset Switch
                            BoomboxGraphicEqualizerModule(
                                barLevels = eqBarLevels,
                                peakLevels = eqPeakLevels,
                                selectedPreset = eqPreset,
                                onSelectPreset = { next ->
                                    eqPreset = next
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            )

                            // Center Translucent Tinted Cassette Door with Spinning Spools & Album Art
                            BoomboxCassetteDeckWindow(
                                track = track,
                                seedColor = seedColor,
                                accentColor = accentColor,
                                leftSpoolAngle = leftSpoolAngle,
                                rightSpoolAngle = rightSpoolAngle,
                                tapeLinearPhase = tapeLinearPhase,
                                ejectTilt = ejectTilt,
                                direction = tapeDirection,
                                isPlaying = isPlaying && !doorEjected,
                                onFlipAutoReverse = {
                                    tapeDirection = if (tapeDirection == BoomboxTapeDirection.FORWARD) {
                                        BoomboxTapeDirection.REVERSE
                                    } else {
                                        BoomboxTapeDirection.FORWARD
                                    }
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            )
                        }

                        // RIGHT SPEAKER COLUMN (Piezo Horn Tweeter + Oversized Ribbed Paper-Cone Woofer)
                        BoomboxSpeakerColumn(
                            channelLabel = "R",
                            wooferExcursion = rightWooferExcursion,
                            tweeterShimmer = tweeterShimmer,
                            beatPulse = telemetry.beatPulse,
                            grilleMeshEnabled = grilleMeshEnabled,
                            isLeftSide = false,
                            onTapSpeaker = {
                                grilleMeshEnabled = !grilleMeshEnabled
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            modifier = Modifier.weight(0.95f)
                        )
                    }

                    // 2C. LOWER CONTROL APRON: CHROME PIANO-KEY TRANSPORT + ROTARY ALUMINUM KNOBS
                    BoomboxLowerControlApron(
                        pressedKey = pressedKey,
                        recArmed = recArmed,
                        doorEjected = doorEjected,
                        balanceKnob = balanceKnob,
                        bassKnob = bassKnob,
                        trebleKnob = trebleKnob,
                        onPressKey = { key ->
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            when (key) {
                                BoomboxPianoKey.REC -> {
                                    recArmed = !recArmed
                                }
                                BoomboxPianoKey.STOP_EJECT -> {
                                    doorEjected = !doorEjected
                                    pressedKey = if (doorEjected) BoomboxPianoKey.STOP_EJECT else BoomboxPianoKey.PLAY
                                }
                                BoomboxPianoKey.PLAY -> {
                                    doorEjected = false
                                    pressedKey = BoomboxPianoKey.PLAY
                                }
                                BoomboxPianoKey.PAUSE -> {
                                    doorEjected = false
                                    pressedKey = BoomboxPianoKey.PAUSE
                                }
                                BoomboxPianoKey.FF -> {
                                    doorEjected = false
                                    pressedKey = if (pressedKey == BoomboxPianoKey.FF) BoomboxPianoKey.PLAY else BoomboxPianoKey.FF
                                }
                                BoomboxPianoKey.REW -> {
                                    doorEjected = false
                                    pressedKey = if (pressedKey == BoomboxPianoKey.REW) BoomboxPianoKey.PLAY else BoomboxPianoKey.REW
                                }
                            }
                        },
                        onBalanceChange = { balanceKnob = it.coerceIn(-1f, 1f) },
                        onBassChange = { bassKnob = it.coerceIn(0f, 1f) },
                        onTrebleChange = { trebleKnob = it.coerceIn(0f, 1f) },
                        onKnobTick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    )
                }
            }

            // 3. RUBBER ISOLATION FEET + HI-FI TELEMETRY RIBBON
            BoomboxFeetAndTelemetryStrip(
                track = track,
                telemetry = telemetry,
                eqPreset = eqPreset,
                direction = tapeDirection,
                monoFont = tokens.monoFont
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 1. Sculpted Carry Handle & Twin Folding Chrome Telescoping Whip Antennas
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun BoomboxTopHandleAndAntennas(
    antennaProgress: Float,
    onToggleAntennas: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggleAntennas
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Twin telescoping chrome whip antennas anchored near top outer rim
            val leftPivot = Offset(w * 0.14f, h * 0.90f)
            val rightPivot = Offset(w * 0.86f, h * 0.90f)

            // When folded (0f): lie almost horizontal along the top bezel; when extended (1f): sweep outward
            val leftAngleRad = ((-8f - 46f * antennaProgress) * PI / 180.0).toFloat()
            val rightAngleRad = ((-172f + 46f * antennaProgress) * PI / 180.0).toFloat()
            val antennaLen = w * (0.28f + 0.10f * antennaProgress)

            drawTelescopingAntenna(
                pivot = leftPivot,
                angleRad = leftAngleRad,
                length = antennaLen
            )
            drawTelescopingAntenna(
                pivot = rightPivot,
                angleRad = rightAngleRad,
                length = antennaLen
            )

            // Raised brushed-steel carry handle arch
            val handleLeftX = w * 0.18f
            val handleRightX = w * 0.82f
            val handleTopY = h * 0.22f
            val handleBottomY = h * 0.96f
            val barThickness = (h * 0.22f).coerceIn(8f, 15f)

            // Handle cast drop shadow
            drawRoundRect(
                color = Color(0x70000000),
                topLeft = Offset(handleLeftX + 3f, handleTopY + 5f),
                size = Size(handleRightX - handleLeftX, barThickness),
                cornerRadius = CornerRadius(barThickness * 0.45f, barThickness * 0.45f)
            )

            // Left & Right heavy chrome uprights
            val uprightWidth = barThickness * 1.05f
            listOf(handleLeftX, handleRightX - uprightWidth).forEach { x ->
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            BoomboxPalette.ChromeDark,
                            BoomboxPalette.ChromeBright,
                            BoomboxPalette.ChromeMid,
                            BoomboxPalette.ChromeDark
                        ),
                        startX = x,
                        endX = x + uprightWidth
                    ),
                    topLeft = Offset(x, handleTopY + barThickness * 0.35f),
                    size = Size(uprightWidth, handleBottomY - handleTopY),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                // Chrome mounting bracket collar at base
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(BoomboxPalette.ChromeBright, BoomboxPalette.ChromeDark)
                    ),
                    topLeft = Offset(x - 4f, handleBottomY - 9f),
                    size = Size(uprightWidth + 8f, 10f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }

            // Main horizontal brushed-steel carry crossbar
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        BoomboxPalette.ChromeBright,
                        BoomboxPalette.ChromeSilver,
                        BoomboxPalette.ChromeMid,
                        BoomboxPalette.ChromeDark
                    ),
                    startY = handleTopY,
                    endY = handleTopY + barThickness
                ),
                topLeft = Offset(handleLeftX, handleTopY),
                size = Size(handleRightX - handleLeftX, barThickness),
                cornerRadius = CornerRadius(barThickness * 0.48f, barThickness * 0.48f)
            )

            // Top specular hairline along carry handle
            drawLine(
                color = Color(0xCCFFFFFF),
                start = Offset(handleLeftX + 10f, handleTopY + 2.2f),
                end = Offset(handleRightX - 10f, handleTopY + 2.2f),
                strokeWidth = 1.6f,
                cap = StrokeCap.Round
            )

            // Knurled center rubber/gunmetal grip sleeve
            val gripLeft = w * 0.36f
            val gripWidth = w * 0.28f
            val gripTop = handleTopY - 2f
            val gripHeight = barThickness + 4f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF3E4554), Color(0xFF171A22), Color(0xFF282E3A)),
                    startY = gripTop,
                    endY = gripTop + gripHeight
                ),
                topLeft = Offset(gripLeft, gripTop),
                size = Size(gripWidth, gripHeight),
                cornerRadius = CornerRadius(6f, 6f)
            )
            // Knurled vertical grip grooves
            val grooveCount = 18
            val grooveStep = (gripWidth - 12f) / grooveCount
            for (i in 0..grooveCount) {
                val gx = gripLeft + 6f + i * grooveStep
                drawLine(
                    color = Color(0x88000000),
                    start = Offset(gx, gripTop + 2f),
                    end = Offset(gx, gripTop + gripHeight - 2f),
                    strokeWidth = 1.3f
                )
                drawLine(
                    color = Color(0x33FFFFFF),
                    start = Offset(gx + 1.2f, gripTop + 2.5f),
                    end = Offset(gx + 1.2f, gripTop + gripHeight - 2.5f),
                    strokeWidth = 0.8f
                )
            }
            // Grip end chrome ferrules
            drawRect(
                color = BoomboxPalette.ChromeBright,
                topLeft = Offset(gripLeft - 2f, gripTop + 1f),
                size = Size(3.5f, gripHeight - 2f)
            )
            drawRect(
                color = BoomboxPalette.ChromeBright,
                topLeft = Offset(gripLeft + gripWidth - 1.5f, gripTop + 1f),
                size = Size(3.5f, gripHeight - 2f)
            )
        }
    }
}

private fun DrawScope.drawTelescopingAntenna(
    pivot: Offset,
    angleRad: Float,
    length: Float
) {
    val dx = cos(angleRad)
    val dy = sin(angleRad)
    // Draw 3 stepped chrome segments from thickest base to slender tip
    val segFractions = floatArrayOf(0f, 0.36f, 0.70f, 1.0f)
    val segWidths = floatArrayOf(5.8f, 4.2f, 2.7f)

    for (s in 0 until 3) {
        val p0 = Offset(pivot.x + dx * length * segFractions[s], pivot.y + dy * length * segFractions[s])
        val p1 = Offset(pivot.x + dx * length * segFractions[s + 1], pivot.y + dy * length * segFractions[s + 1])
        // Dark metallic base stroke
        drawLine(
            color = BoomboxPalette.ChromeDark,
            start = p0,
            end = p1,
            strokeWidth = segWidths[s] + 1.4f,
            cap = StrokeCap.Round
        )
        // Bright chrome core
        drawLine(
            color = BoomboxPalette.ChromeBright,
            start = p0,
            end = p1,
            strokeWidth = segWidths[s] * 0.68f,
            cap = StrokeCap.Round
        )
        // Telescoping collar ring at joint
        if (s > 0) {
            drawCircle(
                color = BoomboxPalette.ChromeSilver,
                radius = segWidths[s] * 0.72f,
                center = p0
            )
        }
    }

    // Chrome ball-tip finial
    val tip = Offset(pivot.x + dx * length, pivot.y + dy * length)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, BoomboxPalette.ChromeMid, BoomboxPalette.ChromeDark),
            center = Offset(tip.x - 1.2f, tip.y - 1.2f),
            radius = 5.5f
        ),
        radius = 4.6f,
        center = tip
    )

    // Chrome pivot knuckle mounted on top chassis rim
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(BoomboxPalette.ChromeBright, BoomboxPalette.ChromeDark),
            center = Offset(pivot.x - 1.5f, pivot.y - 1.5f),
            radius = 8f
        ),
        radius = 6.2f,
        center = pivot
    )
    drawCircle(
        color = Color(0xFF0E1117),
        radius = 2.0f,
        center = pivot
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// 2. Sculpted Gunmetal Chassis Background, Chrome Trim & Corner Bumper Screws
// ─────────────────────────────────────────────────────────────────────────────

private fun DrawScope.drawBoomboxChassisBackdrop(
    beatPulse: Float,
    overallEnergy: Float,
    accentColor: Color
) {
    val w = size.width
    val h = size.height
    val corner = CornerRadius(16.dp.toPx(), 16.dp.toPx())

    // Base sculpted gunmetal enclosure gradient
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF3A4252),
                BoomboxPalette.ChassisGunmetal,
                BoomboxPalette.ChassisDeep,
                Color(0xFF1C212B),
                Color(0xFF101318)
            )
        ),
        cornerRadius = corner
    )

    // Subtle horizontal brushed-aluminum micro-grain lines
    val grainStep = 6f
    var y = 8f
    while (y < h - 8f) {
        drawLine(
            color = if (((y / grainStep).toInt() % 2) == 0) Color(0x0BFFFFFF) else Color(0x0C000000),
            start = Offset(10f, y),
            end = Offset(w - 10f, y),
            strokeWidth = 1f
        )
        y += grainStep
    }

    // Subtle beat-reactive chrome rim reflection bounce
    if (beatPulse > 0.04f || overallEnergy > 0.08f) {
        val alpha = (beatPulse * 0.16f + overallEnergy * 0.08f).coerceIn(0f, 0.22f)
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(accentColor.copy(alpha = alpha), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.45f),
                radius = w * 0.65f
            ),
            cornerRadius = corner
        )
    }

    // Outer brushed-chrome bezel frame
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                BoomboxPalette.ChromeBright,
                BoomboxPalette.ChromeMid,
                BoomboxPalette.ChromeDark,
                BoomboxPalette.ChromeBright,
                BoomboxPalette.ChromeMid
            ),
            start = Offset.Zero,
            end = Offset(w, h)
        ),
        style = Stroke(width = 3.2.dp.toPx()),
        cornerRadius = corner
    )

    // Inner recessed chrome pinstripe
    drawRoundRect(
        color = Color(0x66FFFFFF),
        topLeft = Offset(5.dp.toPx(), 5.dp.toPx()),
        size = Size(w - 10.dp.toPx(), h - 10.dp.toPx()),
        style = Stroke(width = 0.8.dp.toPx()),
        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
    )

    // 4 Corner Protective Bumper Plates with Recessed Phillips Screws
    val padInset = 11.dp.toPx()
    val corners = listOf(
        Offset(padInset, padInset),
        Offset(w - padInset, padInset),
        Offset(padInset, h - padInset),
        Offset(w - padInset, h - padInset)
    )
    corners.forEach { center ->
        // Dark protective bumper washer
        drawCircle(
            color = Color(0xFF0C0E13),
            radius = 5.4.dp.toPx(),
            center = center
        )
        // Stainless screw head
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(BoomboxPalette.ChromeBright, BoomboxPalette.ChromeMid, BoomboxPalette.ChromeDark),
                center = Offset(center.x - 1.5f, center.y - 1.5f),
                radius = 4.2.dp.toPx()
            ),
            radius = 3.5.dp.toPx(),
            center = center
        )
        // Phillips cross slot
        val slot = 1.9.dp.toPx()
        drawLine(
            color = Color(0xFF1A1F28),
            start = Offset(center.x - slot, center.y - slot * 0.2f),
            end = Offset(center.x + slot, center.y + slot * 0.2f),
            strokeWidth = 1.1.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFF1A1F28),
            start = Offset(center.x + slot * 0.2f, center.y - slot),
            end = Offset(center.x - slot * 0.2f, center.y + slot),
            strokeWidth = 1.1.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 2A. Upper Chrome Brand Bezel + Glowing Red POWER / STEREO LEDs
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun BoomboxTopBrandBezel(
    track: TrackEntity,
    isPlaying: Boolean,
    isClipping: Boolean,
    beatPulse: Float,
    grilleMeshEnabled: Boolean,
    onToggleGrille: () -> Unit
) {
    val tokens = LocalOrngTokens.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF161A22),
                        Color(0xFF222836),
                        Color(0xFF161A22)
                    )
                )
            )
            .border(
                width = 0.8.dp,
                color = Color(0x55CBD5E1),
                shape = RoundedCornerShape(7.dp)
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left LED Cluster: POWER + STEREO
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            BoomboxIndicatorLed(
                label = "PWR",
                isLit = true,
                litColor = BoomboxPalette.LedRedBright,
                glowStrength = 0.85f
            )
            BoomboxIndicatorLed(
                label = "STEREO",
                isLit = isPlaying,
                litColor = BoomboxPalette.LedRed,
                glowStrength = (0.55f + beatPulse * 0.45f).coerceIn(0.4f, 1f)
            )
        }

        // Center Brushed-Chrome Nameplate
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "BOUNZE! GF-9900 HI-FI",
                color = BoomboxPalette.ChromeBright,
                fontFamily = tokens.displayFont,
                fontWeight = FontWeight.Black,
                fontSize = 10.sp,
                letterSpacing = 1.1.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "METAL CrO2 • 4-SPEAKER SUPER WOOFER",
                color = BoomboxPalette.SilkscreenMuted,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Medium,
                fontSize = 6.5.sp,
                letterSpacing = 0.7.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Right LED + Grille Mesh Toggle Badge
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BoomboxIndicatorLed(
                label = "PEAK",
                isLit = isClipping || beatPulse > 0.62f,
                litColor = BoomboxPalette.LedAmberBright,
                glowStrength = if (isClipping) 1f else beatPulse
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (grilleMeshEnabled) Color(0xFF2D3648) else Color(0xFF151922))
                    .border(0.7.dp, Color(0x66CBD5E1), RoundedCornerShape(4.dp))
                    .clickable(onClick = onToggleGrille)
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (grilleMeshEnabled) "MESH" else "OPEN",
                    color = BoomboxPalette.SilkscreenWhite,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 6.5.sp
                )
            }
        }
    }
}

@Composable
private fun BoomboxIndicatorLed(
    label: String,
    isLit: Boolean,
    litColor: Color,
    glowStrength: Float
) {
    val tokens = LocalOrngTokens.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Canvas(modifier = Modifier.size(9.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            // Chrome LED bezel ring
            drawCircle(
                color = BoomboxPalette.ChromeMid,
                radius = size.minDimension * 0.48f,
                center = center
            )
            drawCircle(
                color = Color(0xFF111318),
                radius = size.minDimension * 0.38f,
                center = center
            )
            if (isLit) {
                // Outer luminous halo
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            litColor.copy(alpha = (0.72f * glowStrength).coerceIn(0.2f, 0.85f)),
                            Color.Transparent
                        ),
                        center = center,
                        radius = size.minDimension * 0.95f
                    ),
                    radius = size.minDimension * 0.95f,
                    center = center
                )
                // Bright LED dome
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, litColor, litColor.copy(alpha = 0.7f)),
                        center = Offset(center.x - 1f, center.y - 1f),
                        radius = size.minDimension * 0.36f
                    ),
                    radius = size.minDimension * 0.34f,
                    center = center
                )
            } else {
                drawCircle(
                    color = litColor.copy(alpha = 0.22f),
                    radius = size.minDimension * 0.32f,
                    center = center
                )
            }
        }
        Text(
            text = label,
            color = if (isLit) BoomboxPalette.SilkscreenWhite else BoomboxPalette.SilkscreenMuted,
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 6.5.sp,
            letterSpacing = 0.4.sp
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 2B-1. Speaker Column: Horn-Loaded Piezo Tweeter + Ribbed Paper-Cone Woofer
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun BoomboxSpeakerColumn(
    channelLabel: String,
    wooferExcursion: Float,
    tweeterShimmer: Float,
    beatPulse: Float,
    grilleMeshEnabled: Boolean,
    isLeftSide: Boolean,
    onTapSpeaker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF191E28), Color(0xFF11151D), Color(0xFF191E28))
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0x66CBD5E1), Color(0x2294A3B8), Color(0x55475569))
                ),
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTapSpeaker
            )
            .padding(horizontal = 4.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Upper Horn-Loaded Metallic Piezo Tweeter Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (isLeftSide) Arrangement.SpaceBetween else Arrangement.SpaceBetween
        ) {
            if (!isLeftSide) {
                Text(
                    text = "PIEZO\nHORN",
                    color = BoomboxPalette.SilkscreenMuted,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 5.5.sp,
                    lineHeight = 6.5.sp,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.padding(start = 2.dp)
                )
            }

            // Metallic Horn-Loaded Piezo Tweeter Canvas
            Canvas(
                modifier = Modifier
                    .size(34.dp)
            ) {
                drawPiezoHornTweeter(shimmer = tweeterShimmer)
            }

            if (isLeftSide) {
                Text(
                    text = "PIEZO\nHORN",
                    color = BoomboxPalette.SilkscreenMuted,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 5.5.sp,
                    lineHeight = 6.5.sp,
                    textAlign = TextAlign.End,
                    modifier = Modifier.padding(end = 2.dp)
                )
            }
        }

        // Oversized Circular Ribbed Paper-Cone Woofer with Real Excursion & Acoustic Mesh
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .padding(1.dp)
        ) {
            drawPhotorealBoomboxWoofer(
                excursion = wooferExcursion,
                beatPulse = beatPulse,
                grilleMeshEnabled = grilleMeshEnabled
            )
        }

        // Bass Reflex Port Slot + Channel Silkscreen
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "CH-$channelLabel",
                color = BoomboxPalette.ChromeSilver,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 6.5.sp
            )
            // Sculpted Bass Reflex Vent Port
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF06070A))
                    .border(0.6.dp, Color(0x5594A3B8), RoundedCornerShape(3.dp))
            )
            Text(
                text = "8Ω",
                color = BoomboxPalette.SilkscreenMuted,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Medium,
                fontSize = 6.sp
            )
        }
    }
}

private fun DrawScope.drawPiezoHornTweeter(shimmer: Float) {
    val w = size.width
    val h = size.height
    val center = Offset(w * 0.5f, h * 0.5f)
    val outerR = size.minDimension * 0.47f

    // Brushed chrome octagonal/round outer tweeter flange
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(BoomboxPalette.ChromeBright, BoomboxPalette.ChromeMid, BoomboxPalette.ChromeDark),
            start = Offset.Zero,
            end = Offset(w, h)
        ),
        radius = outerR,
        center = center
    )

    // Horn-loaded parabolic throat cavity
    val throatR = outerR * 0.80f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF0A0D12), Color(0xFF28303E), Color(0xFF5A6577)),
            center = center,
            radius = throatR
        ),
        radius = throatR,
        center = center
    )

    // Concentric machined acoustic horn waveguide rings
    for (ring in 1..3) {
        val r = throatR * (ring / 3.5f)
        drawCircle(
            color = Color(0x66E2E8F0),
            radius = r,
            center = center,
            style = Stroke(width = 0.8f)
        )
    }

    // 4 Radial acoustic phase vanes
    for (i in 0 until 4) {
        val angle = (i * 90f + 45f) * PI / 180.0
        val p0 = Offset(center.x + cos(angle).toFloat() * throatR * 0.26f, center.y + sin(angle).toFloat() * throatR * 0.26f)
        val p1 = Offset(center.x + cos(angle).toFloat() * throatR * 0.94f, center.y + sin(angle).toFloat() * throatR * 0.94f)
        drawLine(
            color = Color(0xAA94A3B8),
            start = p0,
            end = p1,
            strokeWidth = 1.4f,
            cap = StrokeCap.Round
        )
    }

    // Treble shimmer energy glow inside horn throat
    if (shimmer > 0.03f) {
        val glowAlpha = (shimmer * 0.65f).coerceIn(0f, 0.78f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = glowAlpha),
                    BoomboxPalette.PiezoCyan.copy(alpha = glowAlpha * 0.7f),
                    Color.Transparent
                ),
                center = center,
                radius = throatR * (0.65f + shimmer * 0.35f)
            ),
            radius = throatR,
            center = center
        )
    }

    // Metallic silver piezo bullet phase plug at center
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, BoomboxPalette.ChromeSilver, BoomboxPalette.ChromeDark),
            center = Offset(center.x - 1.5f, center.y - 1.5f),
            radius = outerR * 0.28f
        ),
        radius = outerR * 0.25f,
        center = center
    )
}

private fun DrawScope.drawPhotorealBoomboxWoofer(
    excursion: Float,
    beatPulse: Float,
    grilleMeshEnabled: Boolean
) {
    val w = size.width
    val h = size.height
    val center = Offset(w * 0.5f, h * 0.5f)
    val maxR = size.minDimension * 0.49f

    // Physical forward-pump scaling & subtle bass air-wave ring
    val clampedExc = excursion.coerceIn(0f, 1.25f)
    val coneScale = 1f + clampedExc * 0.068f
    val dustCapScale = 1f + clampedExc * 0.115f

    // Subtle acoustic pressure ring on heavy bass kick
    if (clampedExc > 0.28f) {
        val ringAlpha = ((clampedExc - 0.28f) * 0.42f).coerceIn(0f, 0.36f)
        drawCircle(
            color = Color(0xFF93C5FD).copy(alpha = ringAlpha),
            radius = maxR * (0.98f + clampedExc * 0.03f),
            center = center,
            style = Stroke(width = 2.2f)
        )
    }

    // 1. Heavy Sculpted Chrome Outer Speaker Trim Ring
    drawCircle(
        brush = Brush.sweepGradient(
            colors = listOf(
                BoomboxPalette.ChromeDark,
                BoomboxPalette.ChromeBright,
                BoomboxPalette.ChromeMid,
                BoomboxPalette.ChromeDark,
                BoomboxPalette.ChromeBright,
                BoomboxPalette.ChromeSilver,
                BoomboxPalette.ChromeDark
            ),
            center = center
        ),
        radius = maxR,
        center = center
    )
    // Inner dark chamfer lip
    drawCircle(
        color = Color(0xFF0A0C10),
        radius = maxR * 0.915f,
        center = center
    )

    // 4 Chrome Mounting Screws on Speaker Ring
    val screwR = maxR * 0.955f
    for (i in 0 until 4) {
        val ang = (45f + i * 90f) * PI / 180.0
        val sc = Offset(center.x + cos(ang).toFloat() * screwR, center.y + sin(ang).toFloat() * screwR)
        drawCircle(color = Color(0xFF101319), radius = maxR * 0.052f, center = sc)
        drawCircle(color = BoomboxPalette.ChromeSilver, radius = maxR * 0.036f, center = sc)
    }

    // 2. Rolled Black Rubber Accordion Surround (compresses dynamically with excursion)
    val surroundOuterR = maxR * 0.90f
    val surroundInnerR = maxR * (0.76f + clampedExc * 0.014f)
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.76f to Color(0xFF0A0B0F),
                0.85f to Color(0xFF2E3440),
                0.92f to Color(0xFF151820),
                1.00f to Color(0xFF090B0E)
            ),
            center = center,
            radius = surroundOuterR
        ),
        radius = surroundOuterR,
        center = center
    )

    // Specular rubber arc highlight along upper-left surround roll
    drawArc(
        color = Color(0x44FFFFFF),
        startAngle = 200f,
        sweepAngle = 78f,
        useCenter = false,
        topLeft = Offset(center.x - maxR * 0.84f, center.y - maxR * 0.84f),
        size = Size(maxR * 1.68f, maxR * 1.68f),
        style = Stroke(width = maxR * 0.045f, cap = StrokeCap.Round)
    )

    // 3. Ribbed Pressed-Paper Woofer Cone (scales physically outward with subBass/bass excursion)
    val coneR = surroundInnerR * coneScale.coerceAtMost(1.06f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF12151C),
                BoomboxPalette.PaperConeMid,
                BoomboxPalette.PaperConeLight,
                BoomboxPalette.PaperConeDark
            ),
            center = Offset(center.x - coneR * 0.12f, center.y - coneR * 0.14f),
            radius = coneR * 1.15f
        ),
        radius = coneR,
        center = center
    )

    // 7 Concentric Suspension Corrugations (Realistic ribbed paper cone rings)
    val ribCount = 7
    for (rIdx in 1..ribCount) {
        val frac = 0.34f + (rIdx / ribCount.toFloat()) * 0.62f
        val ribR = coneR * frac
        // Shadow trough of corrugation
        drawCircle(
            color = Color(0x9907090D),
            radius = ribR,
            center = center,
            style = Stroke(width = (maxR * 0.024f).coerceAtLeast(1.2f))
        )
        // Lit ridge highlight of corrugation
        drawCircle(
            color = Color(0x36CBD5E1),
            radius = (ribR - maxR * 0.016f).coerceAtLeast(1f),
            center = Offset(center.x - 0.6f, center.y - 0.6f),
            style = Stroke(width = (maxR * 0.011f).coerceAtLeast(0.7f))
        )
    }

    // Subtle radial paper fiber spokes for tactile realism
    for (s in 0 until 24) {
        val ang = (s * 15f) * PI / 180.0
        val innerP = Offset(center.x + cos(ang).toFloat() * coneR * 0.36f, center.y + sin(ang).toFloat() * coneR * 0.36f)
        val outerP = Offset(center.x + cos(ang).toFloat() * coneR * 0.96f, center.y + sin(ang).toFloat() * coneR * 0.96f)
        drawLine(
            color = Color(0x14FFFFFF),
            start = innerP,
            end = outerP,
            strokeWidth = 0.7f
        )
    }

    // 4. Brushed Silver Center Dust Cap (scales with higher parallax for authentic 3D excursion)
    val capR = maxR * 0.255f * dustCapScale.coerceAtMost(1.13f)
    // Dust cap cast shadow ring
    drawCircle(
        color = Color(0xAA050608),
        radius = capR * 1.10f,
        center = Offset(center.x + 1.5f, center.y + 2.2f)
    )
    // Metallic silver dome gradient
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFFFFF),
                BoomboxPalette.ChromeBright,
                BoomboxPalette.ChromeMid,
                BoomboxPalette.ChromeDark,
                Color(0xFF1F2633)
            ),
            center = Offset(center.x - capR * 0.32f, center.y - capR * 0.34f),
            radius = capR * 1.35f
        ),
        radius = capR,
        center = center
    )
    // Machined metallic collar around dust cap
    drawCircle(
        color = Color(0xAA0F131A),
        radius = capR,
        center = center,
        style = Stroke(width = 1.4f)
    )
    // Specular studio crescent reflection on silver dome
    drawArc(
        color = Color(0xCCFFFFFF),
        startAngle = 212f,
        sweepAngle = 64f,
        useCenter = false,
        topLeft = Offset(center.x - capR * 0.70f, center.y - capR * 0.70f),
        size = Size(capR * 1.40f, capR * 1.40f),
        style = Stroke(width = (capR * 0.16f).coerceAtLeast(1.4f), cap = StrokeCap.Round)
    )

    // 5. Radial Acoustic Mesh Protective Grille Overlay (when enabled)
    if (grilleMeshEnabled) {
        val meshR = maxR * 0.89f
        // Fine dark-steel acoustic wire concentric rings
        for (mRing in 1..4) {
            drawCircle(
                color = Color(0x52CBD5E1),
                radius = meshR * (0.40f + mRing * 0.145f),
                center = center,
                style = Stroke(width = 0.85f)
            )
        }
        // Fine radial acoustic mesh lattice spokes
        for (i in 0 until 18) {
            val ang = (i * 20f) * PI / 180.0
            val p0 = Offset(center.x + cos(ang).toFloat() * (capR * 1.18f), center.y + sin(ang).toFloat() * (capR * 1.18f))
            val p1 = Offset(center.x + cos(ang).toFloat() * meshR, center.y + sin(ang).toFloat() * meshR)
            drawLine(
                color = Color(0x3ACBD5E1),
                start = p0,
                end = p1,
                strokeWidth = 0.8f
            )
        }
        // Iconic 80s twin chrome vertical speaker protector bars across outer rim
        val barOffset = maxR * 0.64f
        val barHalfLen = maxR * 0.56f
        listOf(-barOffset, barOffset).forEach { ox ->
            drawLine(
                color = Color(0x99E2E8F0),
                start = Offset(center.x + ox, center.y - barHalfLen),
                end = Offset(center.x + ox, center.y + barHalfLen),
                strokeWidth = 1.6f,
                cap = StrokeCap.Round
            )
        }
    }

    // Subtle rim beat sheen
    if (beatPulse > 0.18f) {
        drawCircle(
            color = Color.White.copy(alpha = (beatPulse * 0.18f).coerceAtMost(0.22f)),
            radius = maxR * 0.94f,
            center = center,
            style = Stroke(width = 1.2f)
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 2B-2. Center Console Module A: 10-Band Segmented LED Graphic Equalizer
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun BoomboxGraphicEqualizerModule(
    barLevels: List<Float>,
    peakLevels: List<Float>,
    selectedPreset: BoomboxEqPreset,
    onSelectPreset: (BoomboxEqPreset) -> Unit
) {
    val tokens = LocalOrngTokens.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0A0D12))
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0x88CBD5E1), Color(0x33475569))
                ),
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 5.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        // Header Silkscreen
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "10-BAND SPECTRUM EQ",
                color = BoomboxPalette.SilkscreenMuted,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 6.sp,
                letterSpacing = 0.6.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = selectedPreset.label,
                color = selectedPreset.ledColor,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 6.2.sp,
                letterSpacing = 0.5.sp
            )
        }

        // Recessed Smoked-Glass 10-Band Segmented LED Matrix Canvas
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Color(0xFF05070A))
        ) {
            val w = size.width
            val h = size.height
            val padX = 4.dp.toPx()
            val padTop = 3.dp.toPx()
            val padBottom = 3.dp.toPx()

            val bandCount = 10
            val segmentsPerBand = 9
            val usableW = w - padX * 2f
            val usableH = h - padTop - padBottom
            val colGap = 2.4.dp.toPx()
            val colW = ((usableW - colGap * (bandCount - 1)) / bandCount).coerceAtLeast(3f)
            val segGap = 1.5.dp.toPx()
            val segH = ((usableH - segGap * (segmentsPerBand - 1)) / segmentsPerBand).coerceAtLeast(2f)

            // Faint dB reference grid lines (+12 / 0 / -12)
            listOf(0.16f, 0.50f, 0.84f).forEach { frac ->
                val ly = padTop + usableH * frac
                drawLine(
                    color = Color(0x1EFFFFFF),
                    start = Offset(2f, ly),
                    end = Offset(w - 2f, ly),
                    strokeWidth = 0.7f
                )
            }

            for (band in 0 until bandCount) {
                val level = barLevels.getOrElse(band) { 0f }.coerceIn(0f, 1f)
                val peak = peakLevels.getOrElse(band) { 0f }.coerceIn(0f, 1f)
                val litSegments = (level * segmentsPerBand + 0.35f).toInt().coerceIn(0, segmentsPerBand)
                val peakSeg = ((peak * segmentsPerBand).toInt() - 1).coerceIn(0, segmentsPerBand - 1)
                val x = padX + band * (colW + colGap)

                for (seg in 0 until segmentsPerBand) {
                    val y = padTop + (segmentsPerBand - 1 - seg) * (segH + segGap)
                    val baseColor = when {
                        seg >= 7 -> BoomboxPalette.LedRedBright
                        seg >= 4 -> BoomboxPalette.LedAmberBright
                        else -> BoomboxPalette.LedGreenBright
                    }
                    val dimColor = when {
                        seg >= 7 -> Color(0xFF2B1115)
                        seg >= 4 -> Color(0xFF28200D)
                        else -> Color(0xFF0E2417)
                    }

                    val isLit = seg < litSegments
                    val isPeakCap = seg == peakSeg && peak > 0.14f

                    if (isLit || isPeakCap) {
                        // Subtle LED bloom halo
                        drawRoundRect(
                            color = baseColor.copy(alpha = if (isPeakCap) 0.42f else 0.25f),
                            topLeft = Offset(x - 1f, y - 0.8f),
                            size = Size(colW + 2f, segH + 1.6f),
                            cornerRadius = CornerRadius(2f, 2f)
                        )
                        // Crisp glowing LED segment
                        drawRoundRect(
                            color = if (isPeakCap && !isLit) Color.White else baseColor,
                            topLeft = Offset(x, y),
                            size = Size(colW, segH),
                            cornerRadius = CornerRadius(1.2f, 1.2f)
                        )
                    } else {
                        drawRoundRect(
                            color = dimColor,
                            topLeft = Offset(x, y),
                            size = Size(colW, segH),
                            cornerRadius = CornerRadius(1.2f, 1.2f)
                        )
                    }
                }
            }

            // Smoked acrylic diagonal glare reflection across EQ glass
            val glarePath = Path().apply {
                moveTo(0f, 0f)
                lineTo(w * 0.42f, 0f)
                lineTo(w * 0.18f, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = glarePath,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0x1CFFFFFF), Color(0x03FFFFFF)),
                    start = Offset.Zero,
                    end = Offset(w * 0.35f, h)
                )
            )
        }

        // Frequency Silkscreen Ticks
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf("60", "250", "1K", "4K", "16K").forEach { hz ->
                Text(
                    text = hz,
                    color = BoomboxPalette.SilkscreenMuted,
                    fontFamily = tokens.monoFont,
                    fontSize = 5.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Interactive 4-Way EQ Preset Switch Row (FLAT / BASS BOOST / LOUDNESS / CLUB)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            BoomboxEqPreset.entries.forEach { preset ->
                val isSelected = preset == selectedPreset
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) Color(0xFF283142) else Color(0xFF141821),
                    animationSpec = tween(160),
                    label = "eqBtnBg"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(4.dp))
                        .background(bgColor)
                        .border(
                            width = if (isSelected) 1.dp else 0.6.dp,
                            color = if (isSelected) preset.ledColor else Color(0x4464748B),
                            shape = RoundedCornerShape(4.dp)
                        )
                        .clickable { onSelectPreset(preset) }
                        .padding(vertical = 2.5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(3.5.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) preset.ledColor else Color(0xFF334155))
                        )
                        Text(
                            text = preset.shortLabel,
                            color = if (isSelected) Color.White else BoomboxPalette.SilkscreenMuted,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 5.8.sp,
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

// ─────────────────────────────────────────────────────────────────────────────
// 2B-3. Center Console Module B: Translucent Tinted Cassette Door & Spools
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun BoomboxCassetteDeckWindow(
    track: TrackEntity,
    seedColor: Color,
    accentColor: Color,
    leftSpoolAngle: Float,
    rightSpoolAngle: Float,
    tapeLinearPhase: Float,
    ejectTilt: Float,
    direction: BoomboxTapeDirection,
    isPlaying: Boolean,
    onFlipAutoReverse: () -> Unit
) {
    val tokens = LocalOrngTokens.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .graphicsLayer {
                // Realistic mechanical door tilt when STOP/EJECT is engaged
                rotationX = -ejectTilt * 14f
                translationY = ejectTilt * 3f
                cameraDistance = 12f * density
            }
            .clip(RoundedCornerShape(8.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF1A222E), Color(0xFF0E131B), Color(0xFF181F2A))
                )
            )
            .border(
                width = 1.4.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        BoomboxPalette.ChromeBright,
                        BoomboxPalette.ChromeDark,
                        BoomboxPalette.ChromeSilver
                    )
                ),
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onFlipAutoReverse)
            .padding(5.dp)
    ) {
        // Underlying Cassette Mechanical Bay Canvas (Spools, Magnetic Tape Strip, Head Bridge)
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawBoomboxCassetteInterior(
                leftSpoolAngle = leftSpoolAngle,
                rightSpoolAngle = rightSpoolAngle,
                tapeLinearPhase = tapeLinearPhase,
                isPlaying = isPlaying
            )
        }

        // Top Silkscreen Bar: AUTO REVERSE / METAL CrO2 + Direction Arrow LEDs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "AUTO REVERSE",
                color = BoomboxPalette.ChromeSilver,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 5.8.sp,
                letterSpacing = 0.5.sp
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "◄",
                    color = if (direction == BoomboxTapeDirection.REVERSE && isPlaying) BoomboxPalette.LedGreenBright else Color(0xFF3B4554),
                    fontSize = 6.5.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "►",
                    color = if (direction == BoomboxTapeDirection.FORWARD && isPlaying) BoomboxPalette.LedGreenBright else Color(0xFF3B4554),
                    fontSize = 6.5.sp,
                    fontWeight = FontWeight.Black
                )
            }
            Text(
                text = "METAL CrO2",
                color = Color(0xFFFBBF24),
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 5.6.sp,
                letterSpacing = 0.4.sp
            )
        }

        // Center Embedded Album Art Badge (seated between the twin spinning spools)
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(36.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(
                    Brush.linearGradient(listOf(seedColor, accentColor))
                )
                .border(1.dp, Color(0xBBFFFFFF), RoundedCornerShape(5.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Album,
                contentDescription = null,
                tint = Color(0x99FFFFFF),
                modifier = Modifier.size(18.dp)
            )
            if (!track.artUri.isNullOrBlank()) {
                AsyncImage(
                    model = track.artUri,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Bottom Silkscreen Marking Strip inside Tinted Door
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(Color(0xAA0A0D13), RoundedCornerShape(3.dp))
                .padding(horizontal = 4.dp, vertical = 1.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = track.title.ifBlank { "UNTITLED TAPE" }.uppercase(),
                color = BoomboxPalette.SilkscreenWhite,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 6.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
                softWrap = false,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = direction.label,
                color = BoomboxPalette.LedAmberBright,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 5.5.sp
            )
        }

        // Translucent Tinted Acrylic Glass Glare Overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val glare = Path().apply {
                moveTo(w * 0.08f, 0f)
                lineTo(w * 0.34f, 0f)
                lineTo(w * 0.14f, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = glare,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0x28FFFFFF), Color(0x04FFFFFF)),
                    start = Offset(0f, 0f),
                    end = Offset(w * 0.3f, h)
                )
            )
        }
    }
}

private fun DrawScope.drawBoomboxCassetteInterior(
    leftSpoolAngle: Float,
    rightSpoolAngle: Float,
    tapeLinearPhase: Float,
    isPlaying: Boolean
) {
    val w = size.width
    val h = size.height
    val spoolY = h * 0.50f
    val leftCenter = Offset(w * 0.21f, spoolY)
    val rightCenter = Offset(w * 0.79f, spoolY)
    val packOuterR = min(w * 0.19f, h * 0.34f)
    val hubR = packOuterR * 0.50f

    // Internal smoked cassette shell body outline
    drawRoundRect(
        color = Color(0xFF151C26),
        topLeft = Offset(2f, h * 0.13f),
        size = Size(w - 4f, h * 0.74f),
        cornerRadius = CornerRadius(4f, 4f)
    )

    // Left & Right Magnetic Tape Packs + Rotating 6-Tooth White Spools
    drawCassetteSpoolPack(
        center = leftCenter,
        packRadius = packOuterR * 0.96f,
        hubRadius = hubR,
        angleDeg = leftSpoolAngle
    )
    drawCassetteSpoolPack(
        center = rightCenter,
        packRadius = packOuterR * 0.84f,
        hubRadius = hubR,
        angleDeg = rightSpoolAngle
    )

    // Lower Magnetic Tape Ribbon running across guide rollers & read head
    val tapeY = h * 0.82f
    drawLine(
        color = BoomboxPalette.MagneticTape,
        start = Offset(leftCenter.x - packOuterR * 0.65f, tapeY),
        end = Offset(rightCenter.x + packOuterR * 0.65f, tapeY),
        strokeWidth = 3.2f,
        cap = StrokeCap.Round
    )
    // Moving specular sheen ticks along magnetic tape strip
    if (isPlaying) {
        val spanStart = leftCenter.x - packOuterR * 0.55f
        val spanEnd = rightCenter.x + packOuterR * 0.55f
        val spanW = spanEnd - spanStart
        for (i in 0 until 6) {
            val frac = ((i / 6f) + tapeLinearPhase).mod(1f)
            val tx = spanStart + frac * spanW
            drawLine(
                color = BoomboxPalette.MagneticTapeSheen,
                start = Offset(tx, tapeY),
                end = Offset((tx + 7f).coerceAtMost(spanEnd), tapeY),
                strokeWidth = 1.6f
            )
        }
    }

    // Twin silver guide rollers & center metallic magnetic head block
    listOf(w * 0.12f, w * 0.88f).forEach { gx ->
        drawCircle(
            color = BoomboxPalette.ChromeSilver,
            radius = 3.2f,
            center = Offset(gx, tapeY)
        )
    }
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(BoomboxPalette.ChromeBright, BoomboxPalette.ChromeDark)
        ),
        topLeft = Offset(w * 0.44f, tapeY - 4f),
        size = Size(w * 0.12f, 7f),
        cornerRadius = CornerRadius(1.5f, 1.5f)
    )
}

private fun DrawScope.drawCassetteSpoolPack(
    center: Offset,
    packRadius: Float,
    hubRadius: Float,
    angleDeg: Float
) {
    // Dark wound ferric/CrO2 magnetic tape pack
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF1F130D),
                BoomboxPalette.MagneticTape,
                Color(0xFF281710),
                Color(0xFF150D09)
            ),
            center = center,
            radius = packRadius
        ),
        radius = packRadius,
        center = center
    )

    // Subtle concentric wound-tape rings
    for (r in 1..3) {
        val rad = hubRadius + (packRadius - hubRadius) * (r / 3.5f)
        drawCircle(
            color = Color(0x33B07A5B),
            radius = rad,
            center = center,
            style = Stroke(width = 0.7f)
        )
    }

    // Rotating 6-tooth white nylon cassette hub
    rotate(degrees = angleDeg, pivot = center) {
        drawCircle(
            color = Color(0xFFE8EDF5),
            radius = hubRadius,
            center = center
        )
        drawCircle(
            color = Color(0xFF161B24),
            radius = hubRadius * 0.56f,
            center = center
        )
        // 6 inward drive splines
        for (i in 0 until 6) {
            val ang = (i * 60f) * PI / 180.0
            val p0 = Offset(center.x + cos(ang).toFloat() * hubRadius * 0.34f, center.y + sin(ang).toFloat() * hubRadius * 0.34f)
            val p1 = Offset(center.x + cos(ang).toFloat() * hubRadius * 0.86f, center.y + sin(ang).toFloat() * hubRadius * 0.86f)
            drawLine(
                color = Color(0xFFE8EDF5),
                start = p0,
                end = p1,
                strokeWidth = (hubRadius * 0.22f).coerceAtLeast(1.4f),
                cap = StrokeCap.Butt
            )
        }
        // Index dot so rotation is unmistakable at a glance
        drawCircle(
            color = Color(0xFFFF6B35),
            radius = (hubRadius * 0.16f).coerceAtLeast(1.3f),
            center = Offset(center.x, center.y - hubRadius * 0.78f)
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 2C. Lower Apron: Chrome Piano-Key Transport Deck + Rotary Aluminum Knobs
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun BoomboxLowerControlApron(
    pressedKey: BoomboxPianoKey,
    recArmed: Boolean,
    doorEjected: Boolean,
    balanceKnob: Float,
    bassKnob: Float,
    trebleKnob: Float,
    onPressKey: (BoomboxPianoKey) -> Unit,
    onBalanceChange: (Float) -> Unit,
    onBassChange: (Float) -> Unit,
    onTrebleChange: (Float) -> Unit,
    onKnobTick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF151922), Color(0xFF1F2532), Color(0xFF11141B))
                )
            )
            .border(
                width = 0.9.dp,
                color = Color(0x44CBD5E1),
                shape = RoundedCornerShape(9.dp)
            )
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        // Tactile Chrome Piano-Key Transport Deck Bar
        Row(
            modifier = Modifier
                .weight(1.22f)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF090B0F))
                .border(0.8.dp, Color(0x55475569), RoundedCornerShape(6.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.5.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            BoomboxPianoKey.entries.forEach { key ->
                val isEngaged = when (key) {
                    BoomboxPianoKey.REC -> recArmed
                    BoomboxPianoKey.STOP_EJECT -> doorEjected
                    else -> pressedKey == key && !doorEjected
                }
                BoomboxChromePianoKeyButton(
                    key = key,
                    isEngaged = isEngaged,
                    onClick = { onPressKey(key) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Rotary Aluminum Knobs Cluster (BALANCE / BASS / TREBLE)
        Row(
            modifier = Modifier.weight(0.98f),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BoomboxRotaryAluminumKnob(
                label = "BAL",
                normalizedValue = (balanceKnob + 1f) * 0.5f,
                bipolar = true,
                onValueChange = { norm -> onBalanceChange(norm * 2f - 1f) },
                onTick = onKnobTick
            )
            BoomboxRotaryAluminumKnob(
                label = "BASS",
                normalizedValue = bassKnob,
                bipolar = false,
                onValueChange = onBassChange,
                onTick = onKnobTick
            )
            BoomboxRotaryAluminumKnob(
                label = "TREB",
                normalizedValue = trebleKnob,
                bipolar = false,
                onValueChange = onTrebleChange,
                onTick = onKnobTick
            )
        }
    }
}

@Composable
private fun BoomboxChromePianoKeyButton(
    key: BoomboxPianoKey,
    isEngaged: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val depressOffset by animateDpAsState(
        targetValue = if (isEngaged) 3.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessHigh),
        label = "pianoKeyOffset"
    )

    Box(
        modifier = modifier
            .height(34.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.TopCenter
    ) {
        // Recessed shadow well
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xFF040508))
        )

        // Sculpted Chrome Piano Key Body
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .offset(y = depressOffset)
                .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                .background(
                    Brush.verticalGradient(
                        colors = if (isEngaged) {
                            listOf(
                                Color(0xFF94A3B8),
                                Color(0xFFCBD5E1),
                                Color(0xFF64748B)
                            )
                        } else {
                            listOf(
                                Color(0xFFF8FAFC),
                                Color(0xFFD5DEE9),
                                Color(0xFF94A3B8),
                                Color(0xFF475569)
                            )
                        }
                    )
                )
                .border(
                    width = 0.7.dp,
                    color = if (isEngaged) Color(0xFF38BDF8) else Color(0xAAFFFFFF),
                    shape = RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = key.glyph,
                color = if (key.isRecordAccent) Color(0xFFDC2626) else Color(0xFF0F172A),
                fontSize = 8.sp,
                fontWeight = FontWeight.Black,
                lineHeight = 9.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = key.code,
                color = Color(0xFF1E293B),
                fontFamily = tokens.monoFont,
                fontSize = 5.2.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 6.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BoomboxRotaryAluminumKnob(
    label: String,
    normalizedValue: Float,
    bipolar: Boolean,
    onValueChange: (Float) -> Unit,
    onTick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val latestValue by rememberUpdatedState(normalizedValue)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Canvas(
            modifier = Modifier
                .size(34.dp)
                .pointerInput(Unit) {
                    detectTapGestures {
                        val next = when {
                            bipolar -> {
                                when {
                                    latestValue < 0.35f -> 0.5f
                                    latestValue < 0.65f -> 0.85f
                                    else -> 0.15f
                                }
                            }
                            else -> {
                                val stepped = ((latestValue * 4f).toInt() + 1) % 5
                                stepped / 4f
                            }
                        }
                        onValueChange(next)
                        onTick()
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { _, dragAmount ->
                        val updated = (latestValue + dragAmount / 120f).coerceIn(0f, 1f)
                        onValueChange(updated)
                    }
                }
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension * 0.48f
            val knobR = outerR * 0.76f

            // Radial calibration tick marks (-135 deg to +135 deg)
            val tickCount = 9
            for (i in 0 until tickCount) {
                val frac = i / (tickCount - 1).toFloat()
                val deg = -135f + frac * 270f
                val rad = (deg - 90f) * PI / 180.0
                val p0 = Offset(center.x + cos(rad).toFloat() * (knobR + 1.8f), center.y + sin(rad).toFloat() * (knobR + 1.8f))
                val p1 = Offset(center.x + cos(rad).toFloat() * outerR, center.y + sin(rad).toFloat() * outerR)
                val isCenterTick = bipolar && i == 4
                drawLine(
                    color = if (isCenterTick) BoomboxPalette.LedAmberBright else Color(0x88CBD5E1),
                    start = p0,
                    end = p1,
                    strokeWidth = if (isCenterTick) 1.6f else 1.0f,
                    cap = StrokeCap.Round
                )
            }

            // Knob drop shadow
            drawCircle(
                color = Color(0xAA000000),
                radius = knobR * 1.05f,
                center = Offset(center.x + 1.5f, center.y + 2f)
            )

            // Knurled dark-aluminum outer skirt
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        BoomboxPalette.ChromeDark,
                        BoomboxPalette.ChromeSilver,
                        BoomboxPalette.ChromeDark,
                        BoomboxPalette.ChromeBright,
                        BoomboxPalette.ChromeDark
                    ),
                    center = center
                ),
                radius = knobR,
                center = center
            )

            // Machined brushed-aluminum top face
            val faceR = knobR * 0.80f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFF8FAFC),
                        BoomboxPalette.ChromeSilver,
                        BoomboxPalette.ChromeMid
                    ),
                    center = Offset(center.x - faceR * 0.25f, center.y - faceR * 0.25f),
                    radius = faceR * 1.4f
                ),
                radius = faceR,
                center = center
            )

            // Engraved rotary indicator line
            val pointerDeg = -135f + normalizedValue.coerceIn(0f, 1f) * 270f
            val pRad = (pointerDeg - 90f) * PI / 180.0
            drawLine(
                color = Color(0xFF0F172A),
                start = Offset(center.x + cos(pRad).toFloat() * faceR * 0.22f, center.y + sin(pRad).toFloat() * faceR * 0.22f),
                end = Offset(center.x + cos(pRad).toFloat() * faceR * 0.90f, center.y + sin(pRad).toFloat() * faceR * 0.90f),
                strokeWidth = 2.1f,
                cap = StrokeCap.Round
            )
            // Bright indicator notch dot at rim
            drawCircle(
                color = Color(0xFFFF6B35),
                radius = 1.6f,
                center = Offset(center.x + cos(pRad).toFloat() * faceR * 0.78f, center.y + sin(pRad).toFloat() * faceR * 0.78f)
            )
        }

        Text(
            text = label,
            color = BoomboxPalette.SilkscreenWhite,
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 6.2.sp,
            letterSpacing = 0.5.sp
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 3. Rubber Isolation Feet + High-Contrast Hi-Fi Telemetry Ribbon
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun BoomboxFeetAndTelemetryStrip(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    eqPreset: BoomboxEqPreset,
    direction: BoomboxTapeDirection,
    monoFont: androidx.compose.ui.text.font.FontFamily
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        // Sculpted rubber isolation feet under outer boombox edges
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            repeat(2) {
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF2B313D), Color(0xFF090B0E))
                            )
                        )
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Crisp high-contrast status telemetry strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF0E121A))
                .border(0.7.dp, Color(0x33CBD5E1), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = eqPreset.ledColor,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "${track.artist.ifBlank { "BOUNZE HI-FI" }} — ${track.title.ifBlank { "STEREO DECK" }}",
                    color = BoomboxPalette.SilkscreenWhite,
                    fontFamily = monoFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 8.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            val vuLeftPct = (telemetry.leftVu * 100f).toInt().coerceIn(0, 99)
            val vuRightPct = (telemetry.rightVu * 100f).toInt().coerceIn(0, 99)
            Text(
                text = "L$vuLeftPct R$vuRightPct • ${track.codec.uppercase()} • ${direction.symbol}",
                color = BoomboxPalette.ChromeSilver,
                fontFamily = monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 7.5.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
