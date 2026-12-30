/*
 * BOUNZE! Pro Club Dual-Platter DJ Console Stage (CDJ-3000 / DJM-A9 Architecture).
 * Licensed under the GNU General Public License v3.0 (see LICENSE and NOTICE).
 */
package com.example.orng.ui.studio

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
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
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private val DjChassisTop = Color(0xFF171A21)
private val DjChassisMid = Color(0xFF101319)
private val DjChassisBottom = Color(0xFF0A0C10)
private val DjBevelLight = Color(0xFF313847)
private val DjBevelDark = Color(0xFF050608)
private val DjDeckACyan = Color(0xFF00E5FF)
private val DjDeckACyanDeep = Color(0xFF0077FF)
private val DjDeckBMagenta = Color(0xFFFF3D9A)
private val DjDeckBAmber = Color(0xFFFF9E2C)
private val DjLedGreen = Color(0xFF00E676)
private val DjLedAmber = Color(0xFFFFB300)
private val DjLedRed = Color(0xFFFF1744)
private val DjSilkscreen = Color(0xFFC5CEE0)
private val DjSilkscreenDim = Color(0xFF6B7487)

private val DjLoopLengths = listOf("1/2", "1", "2", "4", "8")

private data class DjHotCueSpec(
    val label: String,
    val color: Color,
    val timeHint: String
)

private val DeckACueSpecs = listOf(
    DjHotCueSpec("CUE 1", Color(0xFF00E5FF), "0:16"),
    DjHotCueSpec("CUE 2", Color(0xFF2979FF), "0:48"),
    DjHotCueSpec("CUE 3", Color(0xFF00E676), "1:20"),
    DjHotCueSpec("CUE 4", Color(0xFFAA66FF), "2:04")
)

private val DeckBCueSpecs = listOf(
    DjHotCueSpec("CUE 1", Color(0xFFFF3D9A), "0:32"),
    DjHotCueSpec("CUE 2", Color(0xFFFF9E2C), "1:04"),
    DjHotCueSpec("CUE 3", Color(0xFFFF5252), "1:48"),
    DjHotCueSpec("CUE 4", Color(0xFFFFD740), "2:30")
)

@Composable
fun BounzeStudioDualDjDeckStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    bpm: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val latestTelemetry by rememberUpdatedState(telemetry)

    val effectiveBpm = remember(bpm, track.bpm) {
        when {
            bpm in 50..220 -> bpm
            track.bpm in 50..220 -> track.bpm
            else -> 126
        }
    }

    val artSeedColor = remember(track.artSeedColorHex) {
        parseDjSafeHexColor(track.artSeedColorHex, DjDeckACyan)
    }
    val artAccentColor = remember(track.artAccentColorHex) {
        parseDjSafeHexColor(track.artAccentColorHex, DjDeckBMagenta)
    }

    // Core animated simulation clock (60fps platter spin + waveform scroll + VU peak hold)
    var platterAngleA by remember { mutableFloatStateOf(0f) }
    var platterAngleB by remember { mutableFloatStateOf(42f) }
    var waveScrollPhase by remember { mutableFloatStateOf(0f) }
    var beatPhase by remember { mutableFloatStateOf(0f) }
    var peakHoldL by remember { mutableFloatStateOf(0f) }
    var peakHoldR by remember { mutableFloatStateOf(0f) }

    // Interactive hardware state
    var syncLocked by remember { mutableStateOf(true) }
    var activeLoopIndex by remember { mutableIntStateOf(2) } // default "2" BARS
    var loopEnabled by remember { mutableStateOf(false) }

    // Scratch nudge physics for both platters (spring recovery on release)
    val scratchOffsetA = remember { Animatable(0f) }
    val scratchOffsetB = remember { Animatable(0f) }
    var isScratchingA by remember { mutableStateOf(false) }
    var isScratchingB by remember { mutableStateOf(false) }

    // DJM Mixer interactive controls
    var eqHi by remember { mutableFloatStateOf(0.54f) }
    var eqMid by remember { mutableFloatStateOf(0.50f) }
    var eqLow by remember { mutableFloatStateOf(0.58f) }
    var colorFx by remember { mutableFloatStateOf(0.50f) }
    var ch1Volume by remember { mutableFloatStateOf(0.86f) }
    var ch2Volume by remember { mutableFloatStateOf(0.78f) }
    var crossfader by remember { mutableFloatStateOf(0.50f) } // 0 = full A, 0.5 = center, 1 = full B

    // Hot Cue pads active & flash timestamps
    val deckACueActive = remember { mutableStateListOf(true, false, true, false) }
    val deckBCueActive = remember { mutableStateListOf(false, true, false, true) }
    val deckACuePulse = remember { mutableStateListOf(0f, 0f, 0f, 0f) }
    val deckBCuePulse = remember { mutableStateListOf(0f, 0f, 0f, 0f) }

    // Rolling waveform history buffer for smooth dual-deck display
    val rollingWaveA = remember { FloatArray(96) { idx -> sin(idx * 0.24f) * 0.25f } }
    val rollingWaveB = remember { FloatArray(96) { idx -> cos(idx * 0.19f) * 0.22f } }
    var waveWriteTick by remember { mutableIntStateOf(0) }

    // 60fps simulation engine
    LaunchedEffect(isPlaying, effectiveBpm) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) {
                    lastNanos = now
                    return@withFrameNanos
                }
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = now

                val beatsPerSecond = effectiveBpm / 60f
                val rpmDegreesPerSec = 200f * (effectiveBpm / 128f) // 33.3 RPM scaled subtly by tempo

                if (isPlaying) {
                    if (!isScratchingA) {
                        platterAngleA = (platterAngleA + rpmDegreesPerSec * dt) % 360f
                    }
                    if (!isScratchingB) {
                        val deckBSpeed = if (syncLocked) rpmDegreesPerSec else rpmDegreesPerSec * 1.018f
                        platterAngleB = (platterAngleB + deckBSpeed * dt) % 360f
                    }
                    waveScrollPhase = (waveScrollPhase + dt * beatsPerSecond * 1.35f) % 1000f
                    beatPhase = (beatPhase + dt * beatsPerSecond) % 4f
                }

                // Decay Hot Cue trigger flashes
                for (i in 0 until 4) {
                    if (deckACuePulse[i] > 0.001f) {
                        deckACuePulse[i] = (deckACuePulse[i] - dt * 2.8f).coerceAtLeast(0f)
                    }
                    if (deckBCuePulse[i] > 0.001f) {
                        deckBCuePulse[i] = (deckBCuePulse[i] - dt * 2.8f).coerceAtLeast(0f)
                    }
                }

                // Update VU peak holds
                val t = latestTelemetry
                val crossGainA = (1f - ((crossfader - 0.5f) * 2f).coerceIn(0f, 1f))
                val crossGainB = (1f - ((0.5f - crossfader) * 2f).coerceIn(0f, 1f))
                val liveL = ((t.leftVu * 0.72f + t.rmsLevel * 0.45f) * ch1Volume * (0.45f + 0.55f * crossGainA)).coerceIn(0f, 1f)
                val liveR = ((t.rightVu * 0.72f + t.rmsLevel * 0.45f) * ch2Volume * (0.45f + 0.55f * crossGainB)).coerceIn(0f, 1f)
                peakHoldL = if (liveL >= peakHoldL) liveL else (peakHoldL - dt * 0.42f).coerceAtLeast(liveL)
                peakHoldR = if (liveR >= peakHoldR) liveR else (peakHoldR - dt * 0.42f).coerceAtLeast(liveR)

                // Shift & ingest waveform samples smoothly
                if (isPlaying) {
                    waveWriteTick++
                    if (waveWriteTick % 2 == 0) {
                        for (i in 0 until rollingWaveA.size - 1) {
                            rollingWaveA[i] = rollingWaveA[i + 1]
                            rollingWaveB[i] = rollingWaveB[i + 1]
                        }
                        val srcWave = t.waveform
                        val energyA = (0.14f + t.bassEnergy * 0.52f + t.midEnergy * 0.32f + t.beatPulse * 0.25f)
                            .coerceIn(0.08f, 1f)
                        val energyB = (0.12f + t.midEnergy * 0.46f + t.trebleEnergy * 0.36f + t.overallEnergy * 0.26f)
                            .coerceIn(0.08f, 1f)
                        val rawSampleA = if (srcWave.isNotEmpty()) {
                            abs(srcWave[waveWriteTick % srcWave.size]).coerceIn(0.08f, 1f)
                        } else {
                            (0.28f + 0.52f * abs(sin(waveScrollPhase * 2.1f)))
                        }
                        val rawSampleB = if (srcWave.isNotEmpty()) {
                            abs(srcWave[(waveWriteTick * 3 + 7) % srcWave.size]).coerceIn(0.08f, 1f)
                        } else {
                            (0.24f + 0.48f * abs(cos(waveScrollPhase * 1.7f)))
                        }
                        rollingWaveA[rollingWaveA.lastIndex] = (rawSampleA * 0.55f + energyA * 0.45f).coerceIn(0.08f, 1f)
                        rollingWaveB[rollingWaveB.lastIndex] = (rawSampleB * 0.55f + energyB * 0.45f).coerceIn(0.08f, 1f)
                    }
                }
            }
        }
    }

    val crossGainA = (1f - ((crossfader - 0.5f) * 2f).coerceIn(0f, 1f))
    val crossGainB = (1f - ((0.5f - crossfader) * 2f).coerceIn(0f, 1f))
    val activeVuL = ((telemetry.leftVu * 0.72f + telemetry.rmsLevel * 0.45f) * ch1Volume * (0.4f + 0.6f * crossGainA))
        .coerceIn(0f, 1f)
    val activeVuR = ((telemetry.rightVu * 0.72f + telemetry.rmsLevel * 0.45f) * ch2Volume * (0.4f + 0.6f * crossGainB))
        .coerceIn(0f, 1f)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(
                    listOf(DjChassisTop, DjChassisMid, DjChassisBottom)
                )
            )
            .border(
                width = 1.5.dp,
                brush = Brush.verticalGradient(
                    listOf(DjBevelLight, Color(0xFF1A1E28), DjBevelDark)
                ),
                shape = RoundedCornerShape(22.dp)
            )
    ) {
        val compact = maxWidth < 370.dp

        // Background brushed anodized aluminum texture + corner hex bolts + divider hairlines
        Canvas(modifier = Modifier.matchParentSize()) {
            drawAnodizedClubFaceplate(
                beatPulse = telemetry.beatPulse,
                crossfader = crossfader
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 8.dp else 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. TOP HARDWARE SILKSCREEN & CLUB TELEMETRY BAR
            DjTopSilkscreenBar(
                track = track,
                effectiveBpm = effectiveBpm,
                syncLocked = syncLocked,
                isClipping = telemetry.isClipping,
                beatPulse = telemetry.beatPulse,
                onToggleSync = {
                    syncLocked = !syncLocked
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            )

            // 2. UPPER DUAL-CHANNEL RGB OVERLAPPING BEAT-GRID WAVEFORM DISPLAY
            DjDualChannelWaveformDisplay(
                track = track,
                telemetry = telemetry,
                rollingWaveA = rollingWaveA,
                rollingWaveB = rollingWaveB,
                waveScrollPhase = waveScrollPhase,
                beatPhase = beatPhase,
                effectiveBpm = effectiveBpm,
                syncLocked = syncLocked,
                activeLoopIndex = activeLoopIndex,
                loopEnabled = loopEnabled,
                colorFx = colorFx,
                crossfader = crossfader,
                onSelectLoop = { idx ->
                    if (activeLoopIndex == idx) {
                        loopEnabled = !loopEnabled
                    } else {
                        activeLoopIndex = idx
                        loopEnabled = true
                    }
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
                onToggleSync = {
                    syncLocked = !syncLocked
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            )

            // 3. MAIN 3-ZONE CLUB CONSOLE: DECK A | DJM MIXER | DECK B
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp),
                verticalAlignment = Alignment.Top
            ) {
                // LEFT DECK A
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DjDeckHeaderStrip(
                        deckLabel = "DECK A",
                        accentColor = DjDeckACyan,
                        isActive = isPlaying && crossGainA > 0.15f,
                        isScratching = isScratchingA,
                        scratchDeg = scratchOffsetA.value,
                        pitchPercent = 0.0f
                    )

                    DjMachinedJogPlatter(
                        deckLabel = "A",
                        accentColor = DjDeckACyan,
                        secondaryColor = DjDeckACyanDeep,
                        artUri = track.artUri,
                        artFallbackA = artSeedColor,
                        artFallbackB = DjDeckACyanDeep,
                        platterRotationDeg = platterAngleA + scratchOffsetA.value,
                        beatPulse = telemetry.beatPulse * crossGainA,
                        isPlaying = isPlaying,
                        isScratching = isScratchingA,
                        cuePositionDeg = (platterAngleA * 0.5f) % 360f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f),
                        onScratchDelta = { deltaDeg ->
                            isScratchingA = true
                            scope.launch {
                                scratchOffsetA.snapTo((scratchOffsetA.value + deltaDeg).coerceIn(-180f, 180f))
                            }
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        onScratchEnd = {
                            isScratchingA = false
                            scope.launch {
                                scratchOffsetA.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            }
                        }
                    )

                    // Deck A Hot Cue Performance Pads (2x2 Matrix)
                    DjHotCuePadGrid(
                        specs = DeckACueSpecs,
                        activeStates = deckACueActive,
                        pulses = deckACuePulse,
                        onPadTap = { padIdx ->
                            deckACueActive[padIdx] = !deckACueActive[padIdx]
                            deckACuePulse[padIdx] = 1f
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    )
                }

                // HAIRLINE BEVEL DIVIDER LEFT
                DjVerticalBevelDivider(modifier = Modifier.height(if (compact) 232.dp else 258.dp))

                // CENTER 2-CHANNEL DJM-A9 MIXER STRIP
                DjCenterMixerStrip(
                    modifier = Modifier.width(if (compact) 104.dp else 118.dp),
                    vuLeft = activeVuL,
                    vuRight = activeVuR,
                    peakHoldL = peakHoldL,
                    peakHoldR = peakHoldR,
                    eqHi = eqHi,
                    eqMid = eqMid,
                    eqLow = eqLow,
                    colorFx = colorFx,
                    ch1Volume = ch1Volume,
                    ch2Volume = ch2Volume,
                    onEqHiChange = { eqHi = it },
                    onEqMidChange = { eqMid = it },
                    onEqLowChange = { eqLow = it },
                    onColorFxChange = { colorFx = it },
                    onCh1VolChange = { ch1Volume = it },
                    onCh2VolChange = { ch2Volume = it }
                )

                // HAIRLINE BEVEL DIVIDER RIGHT
                DjVerticalBevelDivider(modifier = Modifier.height(if (compact) 232.dp else 258.dp))

                // RIGHT DECK B
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DjDeckHeaderStrip(
                        deckLabel = "DECK B",
                        accentColor = DjDeckBMagenta,
                        isActive = isPlaying && crossGainB > 0.15f,
                        isScratching = isScratchingB,
                        scratchDeg = scratchOffsetB.value,
                        pitchPercent = if (syncLocked) 0.0f else 1.8f
                    )

                    DjMachinedJogPlatter(
                        deckLabel = "B",
                        accentColor = DjDeckBMagenta,
                        secondaryColor = DjDeckBAmber,
                        artUri = track.artUri,
                        artFallbackA = artAccentColor,
                        artFallbackB = DjDeckBAmber,
                        platterRotationDeg = platterAngleB + scratchOffsetB.value,
                        beatPulse = telemetry.beatPulse * crossGainB,
                        isPlaying = isPlaying,
                        isScratching = isScratchingB,
                        cuePositionDeg = (platterAngleB * 0.5f + 90f) % 360f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f),
                        onScratchDelta = { deltaDeg ->
                            isScratchingB = true
                            scope.launch {
                                scratchOffsetB.snapTo((scratchOffsetB.value + deltaDeg).coerceIn(-180f, 180f))
                            }
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        onScratchEnd = {
                            isScratchingB = false
                            scope.launch {
                                scratchOffsetB.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            }
                        }
                    )

                    // Deck B Hot Cue Performance Pads (2x2 Matrix)
                    DjHotCuePadGrid(
                        specs = DeckBCueSpecs,
                        activeStates = deckBCueActive,
                        pulses = deckBCuePulse,
                        onPadTap = { padIdx ->
                            deckBCueActive[padIdx] = !deckBCueActive[padIdx]
                            deckBCuePulse[padIdx] = 1f
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    )
                }
            }

            // 4. BOTTOM INTERACTIVE MAGVEL HORIZONTAL CROSSFADER BAY
            DjHorizontalCrossfaderBay(
                crossfader = crossfader,
                beatPulse = telemetry.beatPulse,
                onCrossfaderChange = { newVal ->
                    val crossedCenter = (crossfader < 0.5f && newVal >= 0.5f) || (crossfader > 0.5f && newVal <= 0.5f)
                    crossfader = newVal.coerceIn(0f, 1f)
                    if (crossedCenter) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                },
                onResetCenter = {
                    crossfader = 0.5f
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            )
        }
    }
}

private fun DrawScope.drawAnodizedClubFaceplate(
    beatPulse: Float,
    crossfader: Float
) {
    // Subtle anodized brushed metal horizontal lines
    val step = 4.dp.toPx()
    var y = 0f
    var lineIdx = 0
    while (y < size.height) {
        val alpha = if (lineIdx % 3 == 0) 0.028f else 0.014f
        drawLine(
            color = Color.White.copy(alpha = alpha),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1f
        )
        y += step
        lineIdx++
    }

    // Subtle deck ambient edge glow synced to beatPulse and crossfader position
    val deckAIntensity = (0.06f + beatPulse * 0.07f) * (1f - crossfader * 0.55f)
    val deckBIntensity = (0.06f + beatPulse * 0.07f) * (0.45f + crossfader * 0.55f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(DjDeckACyan.copy(alpha = deckAIntensity), Color.Transparent),
            center = Offset(size.width * 0.16f, size.height * 0.58f),
            radius = size.width * 0.42f
        ),
        radius = size.width * 0.42f,
        center = Offset(size.width * 0.16f, size.height * 0.58f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(DjDeckBMagenta.copy(alpha = deckBIntensity), Color.Transparent),
            center = Offset(size.width * 0.84f, size.height * 0.58f),
            radius = size.width * 0.42f
        ),
        radius = size.width * 0.42f,
        center = Offset(size.width * 0.84f, size.height * 0.58f)
    )

    // Four machined Allen hex screws at corners
    val screwInset = 10.dp.toPx()
    val screwRadius = 3.2.dp.toPx()
    val corners = listOf(
        Offset(screwInset, screwInset),
        Offset(size.width - screwInset, screwInset),
        Offset(screwInset, size.height - screwInset),
        Offset(size.width - screwInset, size.height - screwInset)
    )
    corners.forEach { c ->
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF475063), Color(0xFF1A1F2B)),
                center = Offset(c.x - 1f, c.y - 1f),
                radius = screwRadius
            ),
            radius = screwRadius,
            center = c
        )
        drawCircle(
            color = Color(0xFF0A0C10),
            radius = screwRadius * 0.48f,
            center = c
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.2f),
            radius = screwRadius,
            center = c,
            style = Stroke(width = 0.8f)
        )
    }
}

@Composable
private fun DjTopSilkscreenBar(
    track: TrackEntity,
    effectiveBpm: Int,
    syncLocked: Boolean,
    isClipping: Boolean,
    beatPulse: Float,
    onToggleSync: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val sampleKhz = (track.sampleRateHz.takeIf { it > 0 } ?: 48000) / 1000
    val bitDepth = track.bitDepth.takeIf { it > 0 } ?: 24
    val keyText = track.musicalKey.ifBlank { "8A" }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (isClipping) DjLedRed else DjDeckACyan.copy(alpha = 0.65f + beatPulse * 0.35f))
            )
            Text(
                text = "CDJ-3000X // DJM-A9",
                color = DjSilkscreen,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                fontFamily = tokens.monoFont,
                letterSpacing = 1.2.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "${sampleKhz}kHz·${bitDepth}B · KEY $keyText",
                color = DjSilkscreenDim,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = tokens.monoFont
            )

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        if (syncLocked) DjDeckACyan.copy(alpha = 0.22f) else Color(0xFF1D222D)
                    )
                    .border(
                        width = 1.dp,
                        color = if (syncLocked) DjDeckACyan else Color(0xFF333B4C),
                        shape = RoundedCornerShape(4.dp)
                    )
                    .clickable(onClick = onToggleSync)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (syncLocked) "SYNC $effectiveBpm" else "FREE $effectiveBpm",
                    color = if (syncLocked) DjDeckACyan else DjSilkscreenDim,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = tokens.monoFont
                )
            }
        }
    }
}

@Composable
private fun DjDualChannelWaveformDisplay(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    rollingWaveA: FloatArray,
    rollingWaveB: FloatArray,
    waveScrollPhase: Float,
    beatPhase: Float,
    effectiveBpm: Int,
    syncLocked: Boolean,
    activeLoopIndex: Int,
    loopEnabled: Boolean,
    colorFx: Float,
    crossfader: Float,
    onSelectLoop: (Int) -> Unit,
    onToggleSync: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val keyLabel = track.musicalKey.ifBlank { "8A" }
    val activeBeatInt = beatPhase.toInt().coerceIn(0, 3)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF05070B))
            .border(
                width = 1.2.dp,
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF283040), Color(0xFF121620))
                ),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Screen Header Row: Track Title + Beat Phase LEDs + BPM/Key Readout
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title.ifBlank { "CLUB MASTER SESSION" },
                    color = Color(0xFFF3F6FC),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
                Text(
                    text = track.artist.ifBlank { "BOUNZE PRO DECK" },
                    color = DjDeckACyan.copy(alpha = 0.85f),
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }

            // 4-Beat Phase Alignment Meter
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 6.dp)
            ) {
                for (b in 0 until 4) {
                    val lit = b == activeBeatInt
                    val blockColor = when {
                        lit && b == 0 -> DjLedRed
                        lit -> DjDeckACyan
                        else -> Color(0xFF1D2433)
                    }
                    Box(
                        modifier = Modifier
                            .width(10.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(1.5.dp))
                            .background(blockColor)
                    )
                }
            }

            // BPM + Key Telemetry Box
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF111827))
                        .border(0.8.dp, DjDeckBAmber.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = keyLabel,
                        color = DjDeckBAmber,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = tokens.monoFont
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (syncLocked) DjDeckACyan.copy(alpha = 0.16f) else Color(0xFF141821))
                        .border(
                            0.8.dp,
                            if (syncLocked) DjDeckACyan else DjSilkscreenDim.copy(alpha = 0.5f),
                            RoundedCornerShape(4.dp)
                        )
                        .clickable(onClick = onToggleSync)
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "$effectiveBpm.0 BPM",
                        color = if (syncLocked) Color.White else DjSilkscreen,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = tokens.monoFont
                    )
                }
            }
        }

        // Overlapping Dual-Channel RGB Beat-Grid Waveform Canvas
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF030508))
        ) {
            val w = size.width
            val h = size.height
            val midY = h * 0.5f
            val playheadX = w * 0.34f

            // Subtle OLED scanline grid
            drawLine(
                color = Color.White.copy(alpha = 0.08f),
                start = Offset(0f, midY),
                end = Offset(w, midY),
                strokeWidth = 1f
            )

            // Active Loop Highlight Region
            if (loopEnabled) {
                val loopBars = when (activeLoopIndex) {
                    0 -> 0.5f
                    1 -> 1f
                    2 -> 2f
                    3 -> 4f
                    else -> 8f
                }
                val loopWidthPx = (w * (0.09f + loopBars * 0.055f)).coerceAtMost(w - playheadX - 8f)
                drawRect(
                    brush = Brush.horizontalGradient(
                        listOf(
                            DjDeckBAmber.copy(alpha = 0.22f),
                            DjDeckACyan.copy(alpha = 0.14f)
                        ),
                        startX = playheadX,
                        endX = playheadX + loopWidthPx
                    ),
                    topLeft = Offset(playheadX, 0f),
                    size = Size(loopWidthPx, h)
                )
                drawLine(
                    color = DjDeckBAmber,
                    start = Offset(playheadX, 0f),
                    end = Offset(playheadX, h),
                    strokeWidth = 2f
                )
                drawLine(
                    color = DjDeckBAmber,
                    start = Offset(playheadX + loopWidthPx, 0f),
                    end = Offset(playheadX + loopWidthPx, h),
                    strokeWidth = 2f
                )
            }

            // Beat-grid vertical phase ticks synced to BPM
            val beatSpacing = w / 8f
            val scrollPx = (waveScrollPhase * beatSpacing) % beatSpacing
            var gridIndex = 0
            var gx = -scrollPx
            while (gx <= w + beatSpacing) {
                if (gx >= 0f) {
                    val isDownbeat = ((gridIndex + beatPhase.toInt()) % 4 == 0)
                    drawLine(
                        color = if (isDownbeat) DjLedRed.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.20f),
                        start = Offset(gx, 0f),
                        end = Offset(gx, h),
                        strokeWidth = if (isDownbeat) 1.5f else 0.9f
                    )
                    // Small beat-grid triangles at top & bottom
                    if (isDownbeat) {
                        val tri = Path().apply {
                            moveTo(gx - 3.5f, 0f)
                            lineTo(gx + 3.5f, 0f)
                            lineTo(gx, 5f)
                            close()
                        }
                        drawPath(tri, color = DjLedRed)
                    }
                }
                gx += beatSpacing
                gridIndex++
            }

            // Frequency-colored RGB dual-deck overlapping waveforms
            val count = rollingWaveA.size
            val barStep = w / count.toFloat()
            val deckAAlpha = (0.45f + (1f - crossfader) * 0.55f).coerceIn(0.35f, 1f)
            val deckBAlpha = (0.45f + crossfader * 0.55f).coerceIn(0.35f, 1f)
            val filterTilt = (colorFx - 0.5f) * 2f // -1 LPF warm, +1 HPF bright

            for (i in 0 until count) {
                val x = i * barStep + barStep * 0.5f
                val ampA = (rollingWaveA[i] * (0.72f + telemetry.bassEnergy * 0.38f)).coerceIn(0.06f, 0.96f)
                val ampB = (rollingWaveB[i] * (0.70f + telemetry.midEnergy * 0.38f)).coerceIn(0.06f, 0.94f)

                val halfH_A = ampA * (h * 0.44f)
                val halfH_B = ampB * (h * 0.40f)

                // Deck A upper + mirrored cyan/cobalt/white RGB bar
                val colorA = when {
                    ampA > 0.72f -> lerp(DjDeckACyan, Color(0xFFE0F7FA), 0.55f)
                    filterTilt < -0.25f -> lerp(DjDeckACyanDeep, Color(0xFF00B0FF), 0.4f)
                    else -> lerp(DjDeckACyanDeep, DjDeckACyan, ampA)
                }.copy(alpha = deckAAlpha)

                drawLine(
                    color = colorA,
                    start = Offset(x, midY - halfH_A),
                    end = Offset(x, midY + halfH_A * 0.38f),
                    strokeWidth = (barStep * 0.72f).coerceAtLeast(1.4f),
                    cap = StrokeCap.Round
                )

                // Deck B overlapping lower-weighted magenta/amber RGB bar
                val colorB = when {
                    ampB > 0.72f -> lerp(DjDeckBAmber, Color(0xFFFFF3E0), 0.45f)
                    filterTilt > 0.25f -> lerp(DjDeckBMagenta, Color(0xFFFF80AB), 0.5f)
                    else -> lerp(DjDeckBMagenta, DjDeckBAmber, ampB * 0.8f)
                }.copy(alpha = deckBAlpha * 0.85f)

                drawLine(
                    color = colorB,
                    start = Offset(x, midY - halfH_B * 0.35f),
                    end = Offset(x, midY + halfH_B),
                    strokeWidth = (barStep * 0.65f).coerceAtLeast(1.2f),
                    cap = StrokeCap.Round
                )
            }

            // Crisp White Center Playhead Needle with glow
            drawLine(
                color = Color.White.copy(alpha = 0.28f),
                start = Offset(playheadX, 0f),
                end = Offset(playheadX, h),
                strokeWidth = 6f
            )
            drawLine(
                color = Color.White,
                start = Offset(playheadX, 0f),
                end = Offset(playheadX, h),
                strokeWidth = 2f
            )

            // Subtle glass screen reflection diagonally across OLED
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.08f),
                        Color.Transparent,
                        Color.Transparent
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w * 0.65f, h * 0.9f)
                )
            )
        }

        // Interactive Loop Length Bar (1/2, 1, 2, 4, 8 BARS) + Live Loop Badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (loopEnabled) "LOOP ACTIVE" else "AUTO LOOP",
                color = if (loopEnabled) DjDeckBAmber else DjSilkscreenDim,
                fontSize = 8.sp,
                fontWeight = FontWeight.Black,
                fontFamily = tokens.monoFont,
                letterSpacing = 0.8.sp
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DjLoopLengths.forEachIndexed { idx, label ->
                    val selected = idx == activeLoopIndex
                    val activeColor = if (loopEnabled) DjDeckBAmber else DjDeckACyan
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (selected) activeColor.copy(alpha = if (loopEnabled) 0.28f else 0.16f)
                                else Color(0xFF101520)
                            )
                            .border(
                                width = 0.9.dp,
                                color = if (selected) activeColor else Color(0xFF252D3D),
                                shape = RoundedCornerShape(4.dp)
                            )
                            .clickable { onSelectLoop(idx) }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "$label B",
                            color = if (selected) Color.White else DjSilkscreenDim,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = tokens.monoFont
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DjDeckHeaderStrip(
    deckLabel: String,
    accentColor: Color,
    isActive: Boolean,
    isScratching: Boolean,
    scratchDeg: Float,
    pitchPercent: Float
) {
    val tokens = LocalOrngTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(if (isActive) accentColor else Color(0xFF2B3242))
            )
            Text(
                text = deckLabel,
                color = if (isActive) Color.White else DjSilkscreenDim,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Black,
                fontFamily = tokens.monoFont,
                letterSpacing = 0.8.sp
            )
        }

        Text(
            text = if (isScratching) {
                "NUDGE ${if (scratchDeg >= 0f) "+" else ""}${scratchDeg.roundToInt()}°"
            } else {
                val sign = if (pitchPercent >= 0f) "+" else ""
                "$sign${"%.1f".format(pitchPercent)}%"
            },
            color = if (isScratching) accentColor else DjSilkscreenDim,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = tokens.monoFont
        )
    }
}

@Composable
private fun DjMachinedJogPlatter(
    deckLabel: String,
    accentColor: Color,
    secondaryColor: Color,
    artUri: String?,
    artFallbackA: Color,
    artFallbackB: Color,
    platterRotationDeg: Float,
    beatPulse: Float,
    isPlaying: Boolean,
    isScratching: Boolean,
    cuePositionDeg: Float,
    modifier: Modifier = Modifier,
    onScratchDelta: (Float) -> Unit,
    onScratchEnd: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val touchGlow by animateFloatAsState(
        targetValue = if (isScratching) 1f else 0f,
        animationSpec = tween(160),
        label = "jogTouchGlow"
    )

    BoxWithConstraints(
        modifier = modifier
            .pointerInput(deckLabel) {
                var prevAngle: Float? = null
                detectDragGestures(
                    onDragStart = { offset ->
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.5f
                        prevAngle = atan2(offset.y - cy, offset.x - cx) * (180f / PI.toFloat())
                    },
                    onDragEnd = {
                        prevAngle = null
                        onScratchEnd()
                    },
                    onDragCancel = {
                        prevAngle = null
                        onScratchEnd()
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.5f
                        val currAngle = atan2(change.position.y - cy, change.position.x - cx) * (180f / PI.toFloat())
                        val last = prevAngle
                        val delta = if (last != null) {
                            var d = currAngle - last
                            while (d > 180f) d -= 360f
                            while (d < -180f) d += 360f
                            d
                        } else {
                            (dragAmount.x - dragAmount.y) * 0.65f
                        }
                        prevAngle = currAngle
                        onScratchDelta(delta * 1.15f)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        val platterDiameter = min(maxWidth.value, maxHeight.value).dp
        val oledDiameter = platterDiameter * 0.48f

        // 1. Machined Aluminum Capacitive Platter + Knurled Outer Ring + LED Ring + Strobe Dots
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val outerR = min(size.width, size.height) * 0.49f

            // Recessed platter well drop shadow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.92f), Color(0xFF0A0D13)),
                    center = Offset(cx, cy),
                    radius = outerR * 1.03f
                ),
                radius = outerR * 1.02f,
                center = Offset(cx, cy)
            )

            // Outer glowing ambient LED ring halo
            val ringPulseAlpha = (0.36f + beatPulse * 0.34f + touchGlow * 0.30f).coerceIn(0f, 1f)
            drawCircle(
                color = accentColor.copy(alpha = ringPulseAlpha * 0.42f),
                radius = outerR * 0.97f,
                center = Offset(cx, cy),
                style = Stroke(width = outerR * 0.11f)
            )

            // Knurled Outer Grip Ring (72 machined aluminum radial flutes rotating with platter)
            val knurlOuterR = outerR * 0.95f
            val knurlInnerR = outerR * 0.84f
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color(0xFF394150),
                        Color(0xFF171C26),
                        Color(0xFF535E72),
                        Color(0xFF1A202B),
                        Color(0xFF394150)
                    ),
                    center = Offset(cx, cy)
                ),
                radius = knurlOuterR,
                center = Offset(cx, cy)
            )

            rotate(degrees = platterRotationDeg, pivot = Offset(cx, cy)) {
                val notchCount = 60
                for (i in 0 until notchCount) {
                    val angleRad = (i * (360f / notchCount)) * (PI / 180.0)
                    val cosA = cos(angleRad).toFloat()
                    val sinA = sin(angleRad).toFloat()
                    val isDimple = i % 2 == 0
                    drawLine(
                        color = if (isDimple) Color.White.copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.65f),
                        start = Offset(cx + cosA * knurlInnerR, cy + sinA * knurlInnerR),
                        end = Offset(cx + cosA * knurlOuterR, cy + sinA * knurlOuterR),
                        strokeWidth = if (isDimple) 1.6f else 2.2f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Illuminated LED Platter Perimeter Ring (sharp cyan/magenta tube)
            val ledRingR = outerR * 0.82f
            drawCircle(
                color = Color(0xFF0A0D14),
                radius = ledRingR + outerR * 0.03f,
                center = Offset(cx, cy)
            )
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.72f + touchGlow * 0.28f),
                        secondaryColor.copy(alpha = 0.65f + beatPulse * 0.3f),
                        accentColor.copy(alpha = 0.95f),
                        accentColor.copy(alpha = 0.72f + touchGlow * 0.28f)
                    ),
                    center = Offset(cx, cy)
                ),
                radius = ledRingR,
                center = Offset(cx, cy),
                style = Stroke(width = outerR * 0.045f)
            )

            // Brushed Capacitive Top Aluminum Platter Surface
            val topPlateR = outerR * 0.77f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF232833),
                        Color(0xFF141821),
                        Color(0xFF0D1017)
                    ),
                    center = Offset(cx - topPlateR * 0.22f, cy - topPlateR * 0.22f),
                    radius = topPlateR * 1.25f
                ),
                radius = topPlateR,
                center = Offset(cx, cy)
            )

            // Fine concentric spun-aluminum lathe grooves on capacitive deck top
            for (g in 1..6) {
                val gr = topPlateR * (0.64f + g * 0.055f)
                drawCircle(
                    color = Color.White.copy(alpha = 0.045f),
                    radius = gr,
                    center = Offset(cx, cy),
                    style = Stroke(width = 0.8f)
                )
            }

            // Strobe Pitch Dots Ring (36 illuminated dots spinning with platter phase)
            val strobeR = outerR * 0.69f
            rotate(degrees = platterRotationDeg, pivot = Offset(cx, cy)) {
                val dotCount = 36
                for (i in 0 until dotCount) {
                    val rad = (i * (360f / dotCount)) * (PI / 180.0)
                    val dx = cx + cos(rad).toFloat() * strobeR
                    val dy = cy + sin(rad).toFloat() * strobeR
                    val isCardinal = i % 9 == 0
                    drawCircle(
                        color = if (isCardinal) {
                            Color.White.copy(alpha = 0.9f)
                        } else {
                            accentColor.copy(alpha = if (isPlaying) 0.75f else 0.35f)
                        },
                        radius = if (isCardinal) 2.1f else 1.35f,
                        center = Offset(dx, dy)
                    )
                }
            }

            // Inner OLED Bezel Collar
            val bezelR = outerR * 0.54f
            drawCircle(
                color = Color(0xFF05070A),
                radius = bezelR,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color(0xFF394256),
                radius = bezelR,
                center = Offset(cx, cy),
                style = Stroke(width = 1.4f)
            )
        }

        // 2. Inner Spinning OLED Album Art Disc (AsyncImage + rich procedural fallback)
        Box(
            modifier = Modifier
                .size(oledDiameter)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(artFallbackA, artFallbackB, Color(0xFF090C12))
                    )
                )
                .graphicsLayer {
                    rotationZ = platterRotationDeg
                },
            contentAlignment = Alignment.Center
        ) {
            if (!artUri.isNullOrBlank()) {
                AsyncImage(
                    model = artUri,
                    contentDescription = "Deck $deckLabel artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Crisp fallback club vinyl label graphics
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.minDimension * 0.5f
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.35f),
                        radius = r * 0.72f,
                        style = Stroke(width = 1.5f)
                    )
                    drawArc(
                        color = accentColor.copy(alpha = 0.75f),
                        startAngle = -45f,
                        sweepAngle = 120f,
                        useCenter = false,
                        style = Stroke(width = 4f, cap = StrokeCap.Round)
                    )
                }
            }

            // Dark subtle OLED vignette so white cue needle always has high contrast
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.12f),
                                Color.Black.copy(alpha = 0.42f)
                            )
                        )
                    )
            )
        }

        // 3. Static-Glass OLED Overlay: Rotating White Cue-Point Needle, Progress Arc & Spindle Cap
        Canvas(modifier = Modifier.size(oledDiameter)) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val r = size.minDimension * 0.5f

            // Slip-ring illuminated arc inside OLED rim
            drawArc(
                color = accentColor.copy(alpha = 0.85f),
                startAngle = -90f,
                sweepAngle = 210f + beatPulse * 35f,
                useCenter = false,
                topLeft = Offset(3f, 3f),
                size = Size(size.width - 6f, size.height - 6f),
                style = Stroke(width = 2.4f, cap = StrokeCap.Round)
            )

            // Rotating crisp white cue-point needle synced to platter rotation
            rotate(degrees = platterRotationDeg, pivot = Offset(cx, cy)) {
                drawLine(
                    color = Color.White,
                    start = Offset(cx, cy - r * 0.22f),
                    end = Offset(cx, cy - r * 0.94f),
                    strokeWidth = 2.6f,
                    cap = StrokeCap.Round
                )
                // Cue marker diamond at tip
                drawCircle(
                    color = accentColor,
                    radius = 2.6f,
                    center = Offset(cx, cy - r * 0.90f)
                )
            }

            // Secondary cue memory marker dot
            rotate(degrees = cuePositionDeg, pivot = Offset(cx, cy)) {
                drawCircle(
                    color = DjDeckBAmber,
                    radius = 2.2f,
                    center = Offset(cx, cy - r * 0.88f)
                )
            }

            // Machined Center Spindle Hub
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFF475166), Color(0xFF151922)),
                    center = Offset(cx - 2f, cy - 2f),
                    radius = r * 0.22f
                ),
                radius = r * 0.18f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color(0xFF07090D),
                radius = r * 0.08f,
                center = Offset(cx, cy)
            )

            // Subtle curved OLED glass glare
            drawArc(
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.18f), Color.Transparent),
                    start = Offset(0f, 0f),
                    end = Offset(size.width * 0.6f, size.height * 0.6f)
                ),
                startAngle = 190f,
                sweepAngle = 120f,
                useCenter = true
            )
        }
    }
}

@Composable
private fun DjHotCuePadGrid(
    specs: List<DjHotCueSpec>,
    activeStates: List<Boolean>,
    pulses: List<Float>,
    onPadTap: (Int) -> Unit
) {
    val tokens = LocalOrngTokens.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        for (row in 0 until 2) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                for (col in 0 until 2) {
                    val idx = row * 2 + col
                    val spec = specs[idx]
                    val isLit = activeStates[idx]
                    val pulse = pulses[idx]
                    val fillAlpha = when {
                        pulse > 0.05f -> 0.42f + pulse * 0.48f
                        isLit -> 0.24f
                        else -> 0.08f
                    }
                    val borderAlpha = when {
                        pulse > 0.05f -> 1f
                        isLit -> 0.90f
                        else -> 0.35f
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        spec.color.copy(alpha = fillAlpha),
                                        Color(0xFF10131A)
                                    )
                                )
                            )
                            .border(
                                width = if (isLit || pulse > 0.1f) 1.3.dp else 0.9.dp,
                                color = spec.color.copy(alpha = borderAlpha),
                                shape = RoundedCornerShape(6.dp)
                            )
                            .clickable { onPadTap(idx) }
                            .padding(horizontal = 4.dp, vertical = 3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = spec.label,
                                color = if (isLit || pulse > 0.1f) Color.White else DjSilkscreenDim,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = tokens.monoFont
                            )
                            Text(
                                text = spec.timeHint,
                                color = spec.color.copy(alpha = if (isLit) 0.95f else 0.55f),
                                fontSize = 7.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = tokens.monoFont
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DjCenterMixerStrip(
    modifier: Modifier = Modifier,
    vuLeft: Float,
    vuRight: Float,
    peakHoldL: Float,
    peakHoldR: Float,
    eqHi: Float,
    eqMid: Float,
    eqLow: Float,
    colorFx: Float,
    ch1Volume: Float,
    ch2Volume: Float,
    onEqHiChange: (Float) -> Unit,
    onEqMidChange: (Float) -> Unit,
    onEqLowChange: (Float) -> Unit,
    onColorFxChange: (Float) -> Unit,
    onCh1VolChange: (Float) -> Unit,
    onCh2VolChange: (Float) -> Unit
) {
    val tokens = LocalOrngTokens.current

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0C0E14))
            .border(1.dp, Color(0xFF1F2533), RoundedCornerShape(10.dp))
            .padding(horizontal = 5.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Mixer Silkscreen Header
        Text(
            text = "DJM MIX",
            color = DjSilkscreen,
            fontSize = 8.sp,
            fontWeight = FontWeight.Black,
            fontFamily = tokens.monoFont,
            letterSpacing = 1.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )

        // Upper Section: Twin 10-Segment LED Meters Flanking 3-Band EQ + Color FX Knobs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Channel 10-Segment Club LED Meter
            DjTenSegmentVuColumn(
                level = vuLeft,
                peakHold = peakHoldL,
                modifier = Modifier
                    .width(12.dp)
                    .height(148.dp)
            )

            // Center EQ Rotary Stack (HI, MID, LOW, COLOR FX)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                DjRotaryEqKnob(
                    label = "HI",
                    value = eqHi,
                    accentColor = DjSilkscreen,
                    size = 26.dp,
                    onValueChange = onEqHiChange
                )
                DjRotaryEqKnob(
                    label = "MID",
                    value = eqMid,
                    accentColor = DjSilkscreen,
                    size = 26.dp,
                    onValueChange = onEqMidChange
                )
                DjRotaryEqKnob(
                    label = "LOW",
                    value = eqLow,
                    accentColor = DjSilkscreen,
                    size = 26.dp,
                    onValueChange = onEqLowChange
                )
                DjRotaryEqKnob(
                    label = "FX",
                    value = colorFx,
                    accentColor = if (colorFx < 0.48f) DjDeckACyan else if (colorFx > 0.52f) DjDeckBAmber else DjDeckACyan,
                    size = 28.dp,
                    isColorFx = true,
                    onValueChange = onColorFxChange
                )
            }

            // Right Channel 10-Segment Club LED Meter
            DjTenSegmentVuColumn(
                level = vuRight,
                peakHold = peakHoldR,
                modifier = Modifier
                    .width(12.dp)
                    .height(148.dp)
            )
        }

        // Lower Section: Twin Vertical Channel Volume Faders (CH 1 & CH 2)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DjVerticalChannelFader(
                label = "CH1",
                value = ch1Volume,
                accentColor = DjDeckACyan,
                onValueChange = onCh1VolChange
            )
            DjVerticalChannelFader(
                label = "CH2",
                value = ch2Volume,
                accentColor = DjDeckBMagenta,
                onValueChange = onCh2VolChange
            )
        }
    }
}

@Composable
private fun DjTenSegmentVuColumn(
    level: Float,
    peakHold: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val segments = 10
        val gap = 2.2.dp.toPx()
        val segH = (size.height - gap * (segments - 1)) / segments
        val litCount = (level.coerceIn(0f, 1f) * segments).roundToInt()
        val peakIdx = ((peakHold.coerceIn(0f, 1f) * (segments - 1))).roundToInt()

        for (i in 0 until segments) {
            // i = 0 is bottom segment, i = 9 is top red clip segment
            val y = size.height - (i + 1) * segH - i * gap
            val baseColor = when {
                i >= 8 -> DjLedRed
                i >= 6 -> DjLedAmber
                else -> DjLedGreen
            }
            val isLit = i < litCount
            val isPeak = i == peakIdx && peakHold > 0.08f

            // Recessed LED bezel housing
            drawRoundRect(
                color = Color(0xFF151923),
                topLeft = Offset(0f, y),
                size = Size(size.width, segH),
                cornerRadius = CornerRadius(2f, 2f)
            )

            if (isLit || isPeak) {
                drawRoundRect(
                    color = baseColor.copy(alpha = if (isLit) 0.96f else 0.82f),
                    topLeft = Offset(1f, y + 0.8f),
                    size = Size(size.width - 2f, segH - 1.6f),
                    cornerRadius = CornerRadius(1.5f, 1.5f)
                )
            } else {
                drawRoundRect(
                    color = baseColor.copy(alpha = 0.14f),
                    topLeft = Offset(1f, y + 0.8f),
                    size = Size(size.width - 2f, segH - 1.6f),
                    cornerRadius = CornerRadius(1.5f, 1.5f)
                )
            }
        }
    }
}

@Composable
private fun DjRotaryEqKnob(
    label: String,
    value: Float,
    accentColor: Color,
    size: Dp,
    isColorFx: Boolean = false,
    onValueChange: (Float) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    val currentValue by rememberUpdatedState(value)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Canvas(
            modifier = Modifier
                .size(size)
                .pointerInput(label) {
                    detectTapGestures(
                        onDoubleTap = {
                            onValueChange(0.5f)
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    )
                }
                .pointerInput(label) {
                    detectVerticalDragGestures { change, dragAmount ->
                        change.consume()
                        val prev = currentValue
                        val next = (prev - dragAmount * 0.006f).coerceIn(0f, 1f)
                        val crossedMid = (prev < 0.5f && next >= 0.5f) || (prev > 0.5f && next <= 0.5f)
                        onValueChange(next)
                        if (crossedMid) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                }
        ) {
            val cx = this.size.width * 0.5f
            val cy = this.size.height * 0.5f
            val r = min(this.size.width, this.size.height) * 0.46f

            // Calibrated outer tick arc (-135° to +135°)
            for (t in 0..8) {
                val deg = -135f + t * (270f / 8f)
                val rad = (deg - 90f) * (PI / 180.0)
                val tickOuter = r * 1.07f
                val tickInner = r * 0.92f
                val isCenter = t == 4
                drawLine(
                    color = if (isCenter) Color.White.copy(alpha = 0.85f) else DjSilkscreenDim.copy(alpha = 0.55f),
                    start = Offset(cx + cos(rad).toFloat() * tickInner, cy + sin(rad).toFloat() * tickInner),
                    end = Offset(cx + cos(rad).toFloat() * tickOuter, cy + sin(rad).toFloat() * tickOuter),
                    strokeWidth = if (isCenter) 1.5f else 0.9f
                )
            }

            // Color FX dual-zone LED collar
            if (isColorFx) {
                val sweep = (value - 0.5f) * 260f
                drawArc(
                    color = accentColor.copy(alpha = 0.85f),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(cx - r * 0.94f, cy - r * 0.94f),
                    size = Size(r * 1.88f, r * 1.88f),
                    style = Stroke(width = 2.2f, cap = StrokeCap.Round)
                )
            }

            // Rubberized dark skirt
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFF2F3646), Color(0xFF0E1117)),
                    center = Offset(cx - 2f, cy - 2f),
                    radius = r * 0.88f
                ),
                radius = r * 0.85f,
                center = Offset(cx, cy)
            )

            // Brushed metallic knob cap
            drawCircle(
                brush = Brush.linearGradient(
                    listOf(
                        if (isColorFx) Color(0xFF566278) else Color(0xFF3E4658),
                        Color(0xFF1A1F2A)
                    ),
                    start = Offset(cx - r * 0.6f, cy - r * 0.6f),
                    end = Offset(cx + r * 0.6f, cy + r * 0.6f)
                ),
                radius = r * 0.68f,
                center = Offset(cx, cy)
            )

            // Crisp pointer indicator line (-135° to +135°)
            val pointerDeg = -135f + value * 270f
            rotate(degrees = pointerDeg, pivot = Offset(cx, cy)) {
                drawLine(
                    color = if (isColorFx) accentColor else Color.White,
                    start = Offset(cx, cy - r * 0.15f),
                    end = Offset(cx, cy - r * 0.66f),
                    strokeWidth = 2.1f,
                    cap = StrokeCap.Round
                )
            }
        }

        Text(
            text = label,
            color = if (isColorFx) accentColor else DjSilkscreenDim,
            fontSize = 6.8.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = tokens.monoFont
        )
    }
}

@Composable
private fun DjVerticalChannelFader(
    label: String,
    value: Float,
    accentColor: Color,
    onValueChange: (Float) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    val currentValue by rememberUpdatedState(value)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Canvas(
            modifier = Modifier
                .width(34.dp)
                .height(66.dp)
                .pointerInput(label) {
                    detectVerticalDragGestures { change, dragAmount ->
                        change.consume()
                        val next = (currentValue - dragAmount / size.height.toFloat()).coerceIn(0f, 1f)
                        onValueChange(next)
                    }
                }
                .pointerInput(label) {
                    detectTapGestures(
                        onDoubleTap = {
                            onValueChange(0.85f)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    )
                }
        ) {
            val cx = size.width * 0.5f
            val padY = 8.dp.toPx()
            val trackH = size.height - padY * 2f

            // Scale tick marks left & right of slot
            for (t in 0..5) {
                val ty = padY + (trackH / 5f) * t
                val isMajor = t == 0 || t == 2 || t == 5
                val tickW = if (isMajor) 5.dp.toPx() else 3.dp.toPx()
                drawLine(
                    color = if (isMajor) DjSilkscreen.copy(alpha = 0.65f) else DjSilkscreenDim.copy(alpha = 0.4f),
                    start = Offset(cx - 5.dp.toPx() - tickW, ty),
                    end = Offset(cx - 5.dp.toPx(), ty),
                    strokeWidth = 1f
                )
                drawLine(
                    color = if (isMajor) DjSilkscreen.copy(alpha = 0.65f) else DjSilkscreenDim.copy(alpha = 0.4f),
                    start = Offset(cx + 5.dp.toPx(), ty),
                    end = Offset(cx + 5.dp.toPx() + tickW, ty),
                    strokeWidth = 1f
                )
            }

            // Recessed fader channel slot
            drawRoundRect(
                color = Color(0xFF040507),
                topLeft = Offset(cx - 2.2.dp.toPx(), padY),
                size = Size(4.4.dp.toPx(), trackH),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )

            // Subtle active level glow in slot
            val thumbY = padY + (1f - value) * trackH
            drawLine(
                color = accentColor.copy(alpha = 0.55f),
                start = Offset(cx, padY + trackH),
                end = Offset(cx, thumbY),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )

            // P-Lock Metallic-Black Fader Cap
            val capW = 20.dp.toPx()
            val capH = 12.dp.toPx()
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF434C5E), Color(0xFF191D26), Color(0xFF2B3140))
                ),
                topLeft = Offset(cx - capW * 0.5f, thumbY - capH * 0.5f),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
            drawRoundRect(
                color = Color(0xFF080A0E),
                topLeft = Offset(cx - capW * 0.5f, thumbY - capH * 0.5f),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                style = Stroke(width = 1f)
            )
            // White center hairline pointer on fader cap
            drawLine(
                color = Color.White,
                start = Offset(cx - capW * 0.42f, thumbY),
                end = Offset(cx + capW * 0.42f, thumbY),
                strokeWidth = 1.8f,
                cap = StrokeCap.Round
            )
        }

        Text(
            text = label,
            color = accentColor.copy(alpha = 0.85f),
            fontSize = 7.sp,
            fontWeight = FontWeight.Black,
            fontFamily = tokens.monoFont
        )
    }
}

@Composable
private fun DjHorizontalCrossfaderBay(
    crossfader: Float,
    beatPulse: Float,
    onCrossfaderChange: (Float) -> Unit,
    onResetCenter: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val currentCrossfader by rememberUpdatedState(crossfader)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0B0D13))
            .border(1.dp, Color(0xFF202636), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "◄ DECK A",
                color = DjDeckACyan.copy(alpha = 0.55f + (1f - crossfader) * 0.45f),
                fontSize = 8.sp,
                fontWeight = FontWeight.Black,
                fontFamily = tokens.monoFont,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "MAGVEL CROSSFADER",
                color = DjSilkscreenDim,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = tokens.monoFont,
                letterSpacing = 1.2.sp
            )
            Text(
                text = "DECK B ►",
                color = DjDeckBMagenta.copy(alpha = 0.55f + crossfader * 0.45f),
                fontSize = 8.sp,
                fontWeight = FontWeight.Black,
                fontFamily = tokens.monoFont
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, dragAmount ->
                        change.consume()
                        val usableWidth = (size.width - 36.dp.toPx()).coerceAtLeast(1f)
                        val delta = dragAmount / usableWidth
                        onCrossfaderChange((currentCrossfader + delta).coerceIn(0f, 1f))
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { onResetCenter() }
                    )
                }
        ) {
            val padX = 18.dp.toPx()
            val trackW = size.width - padX * 2f
            val cy = size.height * 0.52f

            // Crisp calibrated scale ticks above and below crossfader slot
            val tickCount = 12
            for (i in 0..tickCount) {
                val tx = padX + (trackW / tickCount) * i
                val isCenter = i == tickCount / 2
                val isEdge = i == 0 || i == tickCount
                val tickH = when {
                    isCenter -> 6.dp.toPx()
                    isEdge -> 5.dp.toPx()
                    i % 2 == 0 -> 4.dp.toPx()
                    else -> 2.5.dp.toPx()
                }
                val tickColor = when {
                    isCenter -> Color.White.copy(alpha = 0.9f)
                    i < tickCount / 2 -> DjDeckACyan.copy(alpha = 0.55f)
                    else -> DjDeckBMagenta.copy(alpha = 0.55f)
                }
                drawLine(
                    color = tickColor,
                    start = Offset(tx, cy - 6.dp.toPx() - tickH),
                    end = Offset(tx, cy - 6.dp.toPx()),
                    strokeWidth = if (isCenter) 1.6f else 1f
                )
                drawLine(
                    color = tickColor,
                    start = Offset(tx, cy + 6.dp.toPx()),
                    end = Offset(tx, cy + 6.dp.toPx() + tickH),
                    strokeWidth = if (isCenter) 1.6f else 1f
                )
            }

            // Recessed dark crossfader rail slot
            drawRoundRect(
                color = Color(0xFF030406),
                topLeft = Offset(padX, cy - 3.dp.toPx()),
                size = Size(trackW, 6.dp.toPx()),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )

            // Illuminated A/B dual rail bleed
            val knobX = padX + crossfader * trackW
            drawLine(
                color = DjDeckACyan.copy(alpha = 0.5f + beatPulse * 0.25f),
                start = Offset(padX + 2f, cy),
                end = Offset(knobX, cy),
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = DjDeckBMagenta.copy(alpha = 0.5f + beatPulse * 0.25f),
                start = Offset(knobX, cy),
                end = Offset(padX + trackW - 2f, cy),
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Machined Aluminum Magvel Crossfader Cap
            val capW = 18.dp.toPx()
            val capH = 26.dp.toPx()
            // Cap shadow
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.72f),
                topLeft = Offset(knobX - capW * 0.5f + 2f, cy - capH * 0.5f + 2f),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    listOf(Color(0xFF4B5569), Color(0xFF1A1F2A), Color(0xFF394254)),
                    startX = knobX - capW * 0.5f,
                    endX = knobX + capW * 0.5f
                ),
                topLeft = Offset(knobX - capW * 0.5f, cy - capH * 0.5f),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            drawRoundRect(
                color = Color(0xFF6C7891).copy(alpha = 0.55f),
                topLeft = Offset(knobX - capW * 0.5f, cy - capH * 0.5f),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                style = Stroke(width = 1f)
            )
            // Crisp vertical white alignment hairline
            drawLine(
                color = Color.White,
                start = Offset(knobX, cy - capH * 0.42f),
                end = Offset(knobX, cy + capH * 0.42f),
                strokeWidth = 2.2f,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun DjVerticalBevelDivider(modifier: Modifier = Modifier) {
    Row(modifier = modifier.width(2.dp)) {
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(DjBevelDark)
        )
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(DjBevelLight.copy(alpha = 0.55f))
        )
    }
}

private fun parseDjSafeHexColor(hex: String, fallback: Color): Color {
    val clean = hex.trim().removePrefix("#")
    if (clean.length != 6 && clean.length != 8) return fallback
    return try {
        val parsed = clean.toLong(16)
        if (clean.length == 6) {
            Color((0xFF000000L or parsed).toInt())
        } else {
            Color(parsed.toInt())
        }
    } catch (_: Throwable) {
        fallback
    }
}
