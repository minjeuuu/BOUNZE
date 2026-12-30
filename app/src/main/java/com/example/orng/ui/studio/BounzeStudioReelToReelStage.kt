package com.example.orng.ui.studio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.audio.AudioTelemetry
import com.example.orng.data.TrackEntity
import com.example.ui.theme.LocalOrngTokens
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class TapeSpeedMode(
    val label: String,
    val shortBadge: String,
    val speedMultiplier: Float,
    val eqCurve: String,
    val freqResponse: String
) {
    IPS_7_5("7.5 IPS", "7.5", 1.0f, "NAB 50µs", "30Hz–18kHz"),
    IPS_15("15 IPS", "15", 1.85f, "IEC 35µs", "25Hz–24kHz"),
    IPS_30("30 IPS MASTER", "30M", 3.10f, "AES MASTER", "20Hz–32kHz")
}

private object ReelDeckPalette {
    // Vertical brushed anodized silver-slate upper deck plate
    val deckSilverLight = Color(0xFFD2D8E0)
    val deckSilverMid = Color(0xFFAEB6C2)
    val deckSilverSlate = Color(0xFF8C95A3)
    val deckSilverDark = Color(0xFF69727F)
    val deckWellDeep = Color(0xFF1F2329)
    val deckWellRim = Color(0xFF424954)

    // Matte obsidian lower head-block housing
    val obsidianTop = Color(0xFF202328)
    val obsidianMid = Color(0xFF15171B)
    val obsidianDeep = Color(0xFF0D0E11)
    val obsidianBorder = Color(0xFF393E47)

    // Machined 10.5" NAB metallic reel & chrome hardware
    val reelBright = Color(0xFFF0F3F8)
    val reelMid = Color(0xFFC0C7D1)
    val reelShadow = Color(0xFF6F7785)
    val reelDeep = Color(0xFF454C56)
    val chromeBright = Color(0xFFF7FAFF)
    val chromeMid = Color(0xFFA7B0BC)
    val chromeDark = Color(0xFF464D58)

    // Magnetic oxide tape pack & taut ribbon
    val oxideBase = Color(0xFF3D2315)
    val oxideDark = Color(0xFF21120A)
    val oxideMid = Color(0xFF54311E)
    val oxideSheen = Color(0xFF7B4A2E)

    // Magnetic heads & brass azimuth screws
    val headMuMetal = Color(0xFFBDC5CE)
    val headShieldCopper = Color(0xFF9E7B4F)
    val headGapDark = Color(0xFF101214)
    val rubberPinch = Color(0xFF18191D)

    // Backlit warm-cream analog VU meters
    val vuCreamBright = Color(0xFFFFF5DC)
    val vuCreamWarm = Color(0xFFF2DFB5)
    val vuCreamEdge = Color(0xFFC9AE7B)
    val vuInkBlack = Color(0xFF191612)
    val vuRedZone = Color(0xFFD42820)
    val vuPeakLedOn = Color(0xFFFF2B20)
    val vuPeakLedOff = Color(0xFF3E1816)

    // Illuminated aluminum transport indicators
    val ledGreen = Color(0xFF38E878)
    val ledAmber = Color(0xFFFFB83D)
    val ledRed = Color(0xFFFF4035)
    val ledIce = Color(0xFF8BE2FF)
}

@Composable
fun BounzeStudioReelToReelStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    bpm: Int,
    progressFraction: Float = 0.35f,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val haptics = LocalHapticFeedback.current

    val clampedProgress = progressFraction.coerceIn(0.03f, 0.97f)
    val seedColor = remember(track.artSeedColorHex) {
        parseReelHexColorSafe(track.artSeedColorHex, ReelDeckPalette.deckSilverSlate)
    }
    val accentColor = remember(track.artAccentColorHex) {
        parseReelHexColorSafe(track.artAccentColorHex, ReelDeckPalette.ledAmber)
    }

    var tapeSpeed by remember { mutableStateOf(TapeSpeedMode.IPS_15) }
    var highBiasFlux by remember { mutableStateOf(true) }
    var counterZeroOffset by remember(track.id) { mutableIntStateOf(0) }
    var jogImpulse by remember { mutableFloatStateOf(0f) }

    val latestTelemetry by rememberUpdatedState(telemetry)
    val latestIsPlaying by rememberUpdatedState(isPlaying)
    val latestSpeed by rememberUpdatedState(tapeSpeed)
    val latestProgress by rememberUpdatedState(clampedProgress)

    // 60fps mechanical physics state
    var angularVelocityFactor by remember { mutableFloatStateOf(if (isPlaying) 1f else 0f) }
    var leftReelAngleDeg by remember { mutableFloatStateOf(18f) }
    var rightReelAngleDeg by remember { mutableFloatStateOf(74f) }
    var capstanAngleDeg by remember { mutableFloatStateOf(0f) }
    var pinchEngageFraction by remember { mutableFloatStateOf(if (isPlaying) 1f else 0f) }

    // Tension arm spring-damper states
    var leftArmBob by remember { mutableFloatStateOf(0f) }
    var rightArmBob by remember { mutableFloatStateOf(0f) }
    var headFluxGlow by remember { mutableFloatStateOf(0f) }

    // Ballistic VU meter needles + peak clipping LEDs
    var leftVuNeedle by remember { mutableFloatStateOf(0f) }
    var rightVuNeedle by remember { mutableFloatStateOf(0f) }
    var leftPeakHold by remember { mutableFloatStateOf(0f) }
    var rightPeakHold by remember { mutableFloatStateOf(0f) }

    // Odometer cumulative reel counter fallback when track duration is 0
    var cumulativeTapeFeet by remember(track.id) { mutableFloatStateOf(42f) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                val dt = if (lastNanos == 0L) {
                    0.016f
                } else {
                    ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                }
                lastNanos = frameNanos

                val playing = latestIsPlaying
                val speed = latestSpeed
                val prog = latestProgress
                val t = latestTelemetry

                // 1. Flywheel inertia spin-up (medium torque) & spin-down (magnetic brake damping)
                val targetVel = if (playing) speed.speedMultiplier else 0f
                val accelRate = if (playing) 3.4f else 2.2f
                angularVelocityFactor += (targetVel - angularVelocityFactor) *
                    (1f - exp((-accelRate * dt).toDouble()).toFloat())

                // Apply manual reel jog impulse with smooth decay
                val effectiveVel = (angularVelocityFactor + jogImpulse).coerceAtLeast(0f)
                jogImpulse *= exp((-6.5f * dt).toDouble()).toFloat()

                // Differential reel angular speed: smaller pack spins faster for constant linear tape speed
                val leftPackRadiusNorm = 0.44f + (1f - prog) * 0.48f
                val rightPackRadiusNorm = 0.44f + prog * 0.48f
                val baseDegPerSec = 46f

                leftReelAngleDeg = (leftReelAngleDeg + (baseDegPerSec * effectiveVel / leftPackRadiusNorm) * dt) % 360f
                rightReelAngleDeg = (rightReelAngleDeg + (baseDegPerSec * effectiveVel / rightPackRadiusNorm) * dt) % 360f
                capstanAngleDeg = (capstanAngleDeg + (240f * effectiveVel) * dt) % 360f

                // Smooth rubber pinch roller mechanical solenoid engagement
                val targetPinch = if (playing) 1f else 0f
                pinchEngageFraction += (targetPinch - pinchEngageFraction) *
                    (1f - exp((-11f * dt).toDouble()).toFloat())

                // Advance odometer counter when playing
                if (effectiveVel > 0.02f) {
                    cumulativeTapeFeet += effectiveVel * 1.45f * dt
                }

                // 2. Spring-loaded chrome tension arm deflection driven by beatPulse & tape torque
                val beatImpact = if (playing) t.beatPulse.coerceIn(0f, 1f) else 0f
                val torquePull = (effectiveVel / 3.1f).coerceIn(0f, 1f) * 0.25f
                val targetLeftBob = (torquePull + beatImpact * 0.72f + t.subBassEnergy * 0.18f).coerceIn(0f, 1f)
                val targetRightBob = (torquePull + beatImpact * 0.64f + t.bassEnergy * 0.22f).coerceIn(0f, 1f)
                val armRate = 14f
                leftArmBob += (targetLeftBob - leftArmBob) * (1f - exp((-armRate * dt).toDouble()).toFloat())
                rightArmBob += (targetRightBob - rightArmBob) * (1f - exp((-armRate * dt).toDouble()).toFloat())

                // Magnetic repro head flux subtle glow
                val targetFlux = if (playing) {
                    (0.25f + t.overallEnergy * 0.65f + beatImpact * 0.15f).coerceIn(0f, 1f)
                } else {
                    0f
                }
                headFluxGlow += (targetFlux - headFluxGlow) * (1f - exp((-10f * dt).toDouble()).toFloat())

                // 3. Ballistic dual analog VU meter needle dynamics (fast attack, damped analog decay)
                val targetLeftVu = if (playing) {
                    (t.leftVu.coerceIn(0f, 1.15f) * 0.92f + t.leftRms.coerceIn(0f, 1f) * 0.12f).coerceIn(0f, 1f)
                } else {
                    0f
                }
                val targetRightVu = if (playing) {
                    (t.rightVu.coerceIn(0f, 1.15f) * 0.92f + t.rightRms.coerceIn(0f, 1f) * 0.12f).coerceIn(0f, 1f)
                } else {
                    0f
                }

                val vuAttack = 24f
                val vuRelease = 4.6f
                leftVuNeedle += (targetLeftVu - leftVuNeedle) *
                    (1f - exp((-(if (targetLeftVu > leftVuNeedle) vuAttack else vuRelease) * dt).toDouble()).toFloat())
                rightVuNeedle += (targetRightVu - rightVuNeedle) *
                    (1f - exp((-(if (targetRightVu > rightVuNeedle) vuAttack else vuRelease) * dt).toDouble()).toFloat())

                // Peak clipping LED latch with rapid falloff
                val leftClip = playing && (t.isClipping || t.leftVu >= 0.84f || t.peakLevel >= 0.92f)
                val rightClip = playing && (t.isClipping || t.rightVu >= 0.84f || t.peakLevel >= 0.92f)
                leftPeakHold = if (leftClip) 1f else (leftPeakHold - dt * 2.4f).coerceAtLeast(0f)
                rightPeakHold = if (rightClip) 1f else (rightPeakHold - dt * 2.4f).coerceAtLeast(0f)
            }
        }
    }

    // Compute rolling 4-digit tape counter value (synced smoothly with progressFraction)
    val rawCounterValue = remember(clampedProgress, track.durationMs, cumulativeTapeFeet, counterZeroOffset) {
        val base = if (track.durationMs > 0L) {
            val sec = (track.durationMs / 1000f) * clampedProgress
            sec * 0.82f + 12f
        } else {
            cumulativeTapeFeet
        }
        (base - counterZeroOffset).coerceIn(0f, 9999.9f)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(ReelDeckPalette.obsidianDeep)
            .border(
                width = 1.5.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        ReelDeckPalette.deckSilverLight,
                        ReelDeckPalette.deckSilverDark,
                        ReelDeckPalette.obsidianBorder
                    )
                ),
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        // =========================================================================
        // 1. UPPER BRUSHED ANODIZED ALUMINUM OPEN-REEL TRANSPORT DECK
        //    Twin 10.5" NAB Reels + Dynamic Oxide Tape Packs + Complete Tape Path
        //    + Spring Tension Arms + Stainless Guide Rollers + Magnetic Head Bridge
        // =========================================================================
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(266.dp)
                .clickable {
                    jogImpulse = 1.35f
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawOpenReelUpperDeck(
                    leftReelAngleDeg = leftReelAngleDeg,
                    rightReelAngleDeg = rightReelAngleDeg,
                    capstanAngleDeg = capstanAngleDeg,
                    progressFraction = clampedProgress,
                    leftArmBob = leftArmBob,
                    rightArmBob = rightArmBob,
                    pinchEngageFraction = pinchEngageFraction,
                    headFluxGlow = headFluxGlow,
                    highBiasFlux = highBiasFlux
                )
            }

            // Precision engraved studio deck nameplate along top center
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xD815181D))
                    .border(0.75.dp, ReelDeckPalette.deckSilverLight.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 9.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "BOUNZE A-800 MASTER",
                    color = Color(0xFFF0F4FA),
                    fontFamily = tokens.monoFont,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.2.sp
                )
                Text(
                    text = tapeSpeed.eqCurve,
                    color = ReelDeckPalette.ledAmber,
                    fontFamily = tokens.monoFont,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Tappable Head Bridge Flux / Bias badge right over the central head block
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 5.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xE614161B))
                    .border(
                        0.75.dp,
                        if (highBiasFlux) ReelDeckPalette.ledAmber.copy(alpha = 0.85f)
                        else ReelDeckPalette.deckSilverSlate.copy(alpha = 0.6f),
                        RoundedCornerShape(4.dp)
                    )
                    .clickable {
                        highBiasFlux = !highBiasFlux
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (highBiasFlux) "ERASE • REC • REPRO  |  +6dB HIGH FLUX" else "ERASE • REC • REPRO  |  STD BIAS",
                    color = if (highBiasFlux) ReelDeckPalette.ledAmber else Color(0xFFD5DCE6),
                    fontFamily = tokens.monoFont,
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp
                )
            }
        }

        // Machined dark anodized separator channel between upper silver plate & obsidian lower bay
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black,
                            ReelDeckPalette.deckSilverDark.copy(alpha = 0.75f),
                            Color.Black
                        )
                    )
                )
        )

        // =========================================================================
        // 2. LOWER MATTE OBSIDIAN METER & MASTER CONTROL HOUSING
        //    Dual Warm-Cream Analog VU Meters + 4-Digit Mechanical Odometer
        //    + Tape Speed Selector + Studio Master Box Label + Illuminated Transport
        // =========================================================================
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ReelDeckPalette.obsidianTop,
                            ReelDeckPalette.obsidianMid,
                            ReelDeckPalette.obsidianDeep
                        )
                    )
                )
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            // A. DUAL BACKLIT WARM-CREAM ANALOG VU METERS (L / R) + PEAK CLIPPING LEDs
            DualAnalogVuMeterBank(
                leftVu = leftVuNeedle,
                rightVu = rightVuNeedle,
                leftPeakLed = leftPeakHold,
                rightPeakLed = rightPeakHold,
                isPlaying = isPlaying,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
            )

            // B. MIDDLE CONSOLE ROW: 4-DIGIT ROLLING ODOMETER + TAPE-SPEED SELECTOR
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MechanicalRollingOdometer(
                    counterValue = rawCounterValue,
                    onReset = {
                        counterZeroOffset = (rawCounterValue + counterZeroOffset).roundToInt()
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                )

                // Interactive Tape-Speed Selector (7.5 IPS, 15 IPS, 30 IPS MASTER)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = null,
                                tint = ReelDeckPalette.deckSilverLight,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "TAPE SPEED",
                                color = Color(0xFFB7C0CE),
                                fontFamily = tokens.monoFont,
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                        }
                        Text(
                            text = tapeSpeed.freqResponse,
                            color = ReelDeckPalette.ledAmber,
                            fontFamily = tokens.monoFont,
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        TapeSpeedMode.entries.forEach { mode ->
                            val selected = mode == tapeSpeed
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (selected) {
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    ReelDeckPalette.deckSilverLight,
                                                    ReelDeckPalette.deckSilverSlate
                                                )
                                            )
                                        } else {
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color(0xFF282C34),
                                                    Color(0xFF181B20)
                                                )
                                            )
                                        }
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) ReelDeckPalette.ledAmber else ReelDeckPalette.obsidianBorder,
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .clickable {
                                        tapeSpeed = mode
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(4.5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (selected) ReelDeckPalette.ledAmber
                                                else Color(0xFF4A505C)
                                            )
                                    )
                                    Text(
                                        text = if (mode == TapeSpeedMode.IPS_30) "30 IPS" else mode.label,
                                        color = if (selected) Color(0xFF111317) else Color(0xFFDDE3EC),
                                        fontFamily = tokens.monoFont,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.ExtraBold,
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

            // C. EMBEDDED STUDIO MASTER TAPE BOX LABEL (AsyncImage + Codec/Sample-Rate Stamp)
            StudioMasterBoxLabelCard(
                track = track,
                bpm = bpm,
                tapeSpeed = tapeSpeed,
                seedColor = seedColor,
                accentColor = accentColor,
                isPlaying = isPlaying,
                telemetry = telemetry
            )

            // D. ILLUMINATED ALUMINUM TRANSPORT INDICATOR BANK
            IlluminatedAluminumTransportStrip(
                isPlaying = isPlaying,
                highBiasFlux = highBiasFlux,
                tapeSpeed = tapeSpeed,
                isClipping = leftPeakHold > 0.1f || rightPeakHold > 0.1f,
                onToggleBias = {
                    highBiasFlux = !highBiasFlux
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
                onCycleSpeed = {
                    val values = TapeSpeedMode.entries
                    tapeSpeed = values[(values.indexOf(tapeSpeed) + 1) % values.size]
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            )
        }
    }
}

private fun DrawScope.drawOpenReelUpperDeck(
    leftReelAngleDeg: Float,
    rightReelAngleDeg: Float,
    capstanAngleDeg: Float,
    progressFraction: Float,
    leftArmBob: Float,
    rightArmBob: Float,
    pinchEngageFraction: Float,
    headFluxGlow: Float,
    highBiasFlux: Boolean
) {
    val w = size.width
    val h = size.height

    // 1. Vertical Brushed Anodized Silver-Slate Upper Deck Plate
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                ReelDeckPalette.deckSilverLight,
                ReelDeckPalette.deckSilverMid,
                ReelDeckPalette.deckSilverSlate,
                ReelDeckPalette.deckSilverDark
            )
        )
    )

    // Fine horizontal machined hairline aluminum grain across the anodized plate
    val grainStep = 4.5f
    var gy = 0f
    var gIdx = 0
    while (gy < h * 0.72f) {
        drawLine(
            color = if (gIdx % 2 == 0) {
                Color.White.copy(alpha = 0.08f)
            } else {
                Color.Black.copy(alpha = 0.055f)
            },
            start = Offset(0f, gy),
            end = Offset(w, gy),
            strokeWidth = 1.0f
        )
        gy += grainStep
        gIdx++
    }

    // Matte obsidian recessed lower head-block housing occupying bottom 30% of the transport deck
    val headBlockTop = h * 0.68f
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF1F2228),
                ReelDeckPalette.obsidianMid,
                ReelDeckPalette.obsidianDeep
            ),
            startY = headBlockTop,
            endY = h
        ),
        topLeft = Offset(0f, headBlockTop),
        size = Size(w, h - headBlockTop)
    )
    // Crisp chamfered horizontal aluminum trim ledge above head housing
    drawLine(
        color = Color.White.copy(alpha = 0.55f),
        start = Offset(0f, headBlockTop),
        end = Offset(w, headBlockTop),
        strokeWidth = 2.0f
    )
    drawLine(
        color = Color.Black.copy(alpha = 0.75f),
        start = Offset(0f, headBlockTop + 2f),
        end = Offset(w, headBlockTop + 2f),
        strokeWidth = 2.0f
    )

    // 6 Machined Hex-Socket Allen Mounting Bolts around the upper deck plate
    val boltPositions = listOf(
        Offset(16f, 16f),
        Offset(w * 0.5f, 14f),
        Offset(w - 16f, 16f),
        Offset(16f, headBlockTop - 14f),
        Offset(w - 16f, headBlockTop - 14f),
        Offset(w * 0.5f, headBlockTop - 12f)
    )
    boltPositions.forEach { pos ->
        drawHexSocketBolt(center = pos, radius = 5.2f)
    }

    // Reel & tape-path key geometry
    val reelRadius = minOf(w * 0.235f, h * 0.345f)
    val reelY = h * 0.375f
    val leftReelCenter = Offset(w * 0.255f, reelY)
    val rightReelCenter = Offset(w * 0.745f, reelY)

    // Dynamic brown magnetic oxide tape pack radii:
    // Left supply reel shrinks & right take-up reel grows smoothly with progressFraction!
    val minPackR = reelRadius * 0.43f
    val maxPackR = reelRadius * 0.905f
    val leftPackRadius = minPackR + (maxPackR - minPackR) * (1f - progressFraction)
    val rightPackRadius = minPackR + (maxPackR - minPackR) * progressFraction

    // 2. Recessed circular tape wells under both 10.5" reels
    drawRecessedReelWell(center = leftReelCenter, radius = reelRadius * 1.055f)
    drawRecessedReelWell(center = rightReelCenter, radius = reelRadius * 1.055f)

    // 3. Tension arms, guide rollers, and tape-path anchors
    val tapePlaneY = h * 0.815f
    val leftTensionPivot = Offset(w * 0.145f, h * 0.72f)
    val leftTensionRoller = Offset(
        x = w * 0.095f + leftArmBob * 4.5f,
        y = h * 0.795f - leftArmBob * 6.5f
    )
    val rightTensionPivot = Offset(w * 0.855f, h * 0.72f)
    val rightTensionRoller = Offset(
        x = w * 0.905f - rightArmBob * 4.5f,
        y = h * 0.795f - rightArmBob * 6.5f
    )

    val leftGuideRoller = Offset(w * 0.225f, h * 0.845f)
    val rightGuideRoller = Offset(w * 0.775f, h * 0.845f)

    val capstanCenter = Offset(w * 0.655f, tapePlaneY - 5.5f)
    val pinchRetractOffset = (1f - pinchEngageFraction) * 6.5f
    val pinchRollerCenter = Offset(w * 0.655f, tapePlaneY + 12.5f + pinchRetractOffset)

    // 4. Draw Spring-Loaded Chrome Tension Arms (behind tape ribbon)
    drawSpringTensionArm(
        pivot = leftTensionPivot,
        roller = leftTensionRoller,
        bobAmount = leftArmBob,
        isLeft = true
    )
    drawSpringTensionArm(
        pivot = rightTensionPivot,
        roller = rightTensionRoller,
        bobAmount = rightArmBob,
        isLeft = false
    )

    // 5. Draw Continuous Physical Magnetic Oxide Tape Ribbon along entire path
    val leftTapeExit = Offset(
        x = leftReelCenter.x - leftPackRadius * 0.96f,
        y = leftReelCenter.y + leftPackRadius * 0.24f
    )
    val rightTapeEntry = Offset(
        x = rightReelCenter.x + rightPackRadius * 0.96f,
        y = rightReelCenter.y + rightPackRadius * 0.24f
    )

    val tapePath = Path().apply {
        moveTo(leftTapeExit.x, leftTapeExit.y)
        lineTo(leftTensionRoller.x - 6f, leftTensionRoller.y + 4f)
        quadraticTo(
            leftTensionRoller.x - 2f,
            leftTensionRoller.y + 11f,
            leftGuideRoller.x - 5f,
            leftGuideRoller.y + 7f
        )
        quadraticTo(
            leftGuideRoller.x + 4f,
            leftGuideRoller.y + 8f,
            w * 0.305f,
            tapePlaneY
        )
        // Taut horizontal pass across Erase / Record / Repro magnetic heads & capstan
        lineTo(w * 0.695f, tapePlaneY)
        quadraticTo(
            rightGuideRoller.x - 4f,
            rightGuideRoller.y + 8f,
            rightGuideRoller.x + 5f,
            rightGuideRoller.y + 7f
        )
        quadraticTo(
            rightTensionRoller.x + 2f,
            rightTensionRoller.y + 11f,
            rightTensionRoller.x + 6f,
            rightTensionRoller.y + 4f
        )
        lineTo(rightTapeEntry.x, rightTapeEntry.y)
    }

    // Tape shadow cast onto anodized deck & head housing
    drawPath(
        path = tapePath,
        color = Color.Black.copy(alpha = 0.45f),
        style = Stroke(width = 6.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Primary dark-brown magnetic oxide ribbon
    drawPath(
        path = tapePath,
        color = ReelDeckPalette.oxideBase,
        style = Stroke(width = 3.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Warm copper oxide specular edge sheen
    drawPath(
        path = tapePath,
        color = ReelDeckPalette.oxideSheen.copy(alpha = 0.78f),
        style = Stroke(width = 1.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // 6. Central Brushed Aluminum Magnetic Head Bridge (Erase / Record / Repro + Capstan + Pinch Roller)
    drawCentralMagneticHeadBridge(
        bridgeRect = Rect(
            left = w * 0.285f,
            top = h * 0.695f,
            right = w * 0.715f,
            bottom = h * 0.935f
        ),
        tapePlaneY = tapePlaneY,
        capstanCenter = capstanCenter,
        capstanAngleDeg = capstanAngleDeg,
        pinchRollerCenter = pinchRollerCenter,
        headFluxGlow = headFluxGlow,
        highBiasFlux = highBiasFlux
    )

    // 7. Polished Stainless Steel Guide Rollers & Tension Roller Caps (over tape)
    drawStainlessGuideRoller(center = leftTensionRoller, radius = 8.5f)
    drawStainlessGuideRoller(center = rightTensionRoller, radius = 8.5f)
    drawStainlessGuideRoller(center = leftGuideRoller, radius = 10.5f)
    drawStainlessGuideRoller(center = rightGuideRoller, radius = 10.5f)

    // 8. Twin Oversized 10.5-Inch Machined 3-Slot NAB Metallic Reels with Dynamic Tape Packs
    drawMachined105InchNabReel(
        center = leftReelCenter,
        reelRadius = reelRadius,
        tapePackRadius = leftPackRadius,
        angleDeg = leftReelAngleDeg
    )
    drawMachined105InchNabReel(
        center = rightReelCenter,
        reelRadius = reelRadius,
        tapePackRadius = rightPackRadius,
        angleDeg = rightReelAngleDeg
    )
}

private fun DrawScope.drawRecessedReelWell(
    center: Offset,
    radius: Float
) {
    // Machined sunken circular recess shadow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF15181E),
                ReelDeckPalette.deckWellDeep,
                Color(0xFF313742)
            ),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
    // Specular beveled lip around the recessed well
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.Black.copy(alpha = 0.65f),
                Color.White.copy(alpha = 0.42f)
            ),
            start = Offset(center.x - radius, center.y - radius),
            end = Offset(center.x + radius, center.y + radius)
        ),
        radius = radius,
        center = center,
        style = Stroke(width = 2.0f)
    )
}

private fun DrawScope.drawMachined105InchNabReel(
    center: Offset,
    reelRadius: Float,
    tapePackRadius: Float,
    angleDeg: Float
) {
    // 1. Soft cast drop shadow from 10.5" reel onto the recessed well
    drawCircle(
        color = Color.Black.copy(alpha = 0.48f),
        radius = reelRadius * 1.02f,
        center = Offset(center.x + 3f, center.y + 4.5f)
    )

    // 2. Rear aluminum flange dark backing rim
    drawCircle(
        color = Color(0xFF2B3038),
        radius = reelRadius,
        center = center
    )

    // 3. Dynamic Brown Magnetic Oxide Tape Pack wound onto the precision hub!
    // Visible authentically through the 3 rotating teardrop NAB flange cutouts.
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                ReelDeckPalette.oxideDark,
                ReelDeckPalette.oxideBase,
                ReelDeckPalette.oxideMid,
                ReelDeckPalette.oxideDark
            ),
            center = center,
            radius = tapePackRadius
        ),
        radius = tapePackRadius,
        center = center
    )
    // Concentric wound magnetic tape layer rings & subtle oxide specular band
    val hubBaseR = reelRadius * 0.39f
    val ringCount = ((tapePackRadius - hubBaseR) / 3.2f).toInt().coerceIn(2, 22)
    for (i in 1..ringCount) {
        val r = hubBaseR + (tapePackRadius - hubBaseR) * (i / ringCount.toFloat())
        drawCircle(
            color = if (i % 3 == 0) {
                ReelDeckPalette.oxideSheen.copy(alpha = 0.34f)
            } else {
                ReelDeckPalette.oxideDark.copy(alpha = 0.45f)
            },
            radius = r,
            center = center,
            style = Stroke(width = 1.0f)
        )
    }
    // Crisp outer wound tape edge glint
    drawCircle(
        color = ReelDeckPalette.oxideSheen.copy(alpha = 0.72f),
        radius = tapePackRadius,
        center = center,
        style = Stroke(width = 1.4f)
    )

    // 4. Front 10.5" Machined Aluminum Flange with 3 Symmetrical Teardrop NAB Cutouts
    // Using PathFillType.EvenOdd so cutouts cleanly reveal the rotating tape pack behind!
    val innerCutR = reelRadius * 0.45f
    val outerCutR = reelRadius * 0.875f
    val flangePath = Path().apply {
        fillType = PathFillType.EvenOdd
        addOval(Rect(center = center, radius = reelRadius))

        for (slotIdx in 0 until 3) {
            val baseAngle = angleDeg + slotIdx * 120f
            val halfSpanInner = 23f
            val halfSpanOuter = 31f
            val startInnerRad = Math.toRadians((baseAngle - halfSpanInner).toDouble())
            val endInnerRad = Math.toRadians((baseAngle + halfSpanInner).toDouble())
            val startOuterRad = Math.toRadians((baseAngle - halfSpanOuter).toDouble())
            val endOuterRad = Math.toRadians((baseAngle + halfSpanOuter).toDouble())
            val midRad = Math.toRadians(baseAngle.toDouble())

            val pInStart = Offset(
                center.x + cos(startInnerRad).toFloat() * innerCutR,
                center.y + sin(startInnerRad).toFloat() * innerCutR
            )
            val pOutStart = Offset(
                center.x + cos(startOuterRad).toFloat() * outerCutR,
                center.y + sin(startOuterRad).toFloat() * outerCutR
            )
            val pOutMid = Offset(
                center.x + cos(midRad).toFloat() * (outerCutR * 1.035f),
                center.y + sin(midRad).toFloat() * (outerCutR * 1.035f)
            )
            val pOutEnd = Offset(
                center.x + cos(endOuterRad).toFloat() * outerCutR,
                center.y + sin(endOuterRad).toFloat() * outerCutR
            )
            val pInEnd = Offset(
                center.x + cos(endInnerRad).toFloat() * innerCutR,
                center.y + sin(endInnerRad).toFloat() * innerCutR
            )
            val pInMid = Offset(
                center.x + cos(midRad).toFloat() * (innerCutR * 0.96f),
                center.y + sin(midRad).toFloat() * (innerCutR * 0.96f)
            )

            moveTo(pInStart.x, pInStart.y)
            lineTo(pOutStart.x, pOutStart.y)
            quadraticTo(pOutMid.x, pOutMid.y, pOutEnd.x, pOutEnd.y)
            lineTo(pInEnd.x, pInEnd.y)
            quadraticTo(pInMid.x, pInMid.y, pInStart.x, pInStart.y)
            close()
        }
    }

    // Concentric anisotropic specular brushed aluminum finish on the front flange
    drawPath(
        path = flangePath,
        brush = Brush.sweepGradient(
            colors = listOf(
                ReelDeckPalette.reelBright,
                ReelDeckPalette.reelMid,
                ReelDeckPalette.reelShadow,
                ReelDeckPalette.reelBright,
                ReelDeckPalette.reelMid,
                ReelDeckPalette.reelDeep,
                ReelDeckPalette.reelMid,
                ReelDeckPalette.reelBright
            ),
            center = center
        )
    )

    // Fine lathe-turned concentric sheen rings clipped exclusively to the metal flange
    clipPath(flangePath) {
        for (ring in 1..7) {
            val r = reelRadius * (0.42f + ring * 0.08f)
            drawCircle(
                color = if (ring % 2 == 0) {
                    Color.White.copy(alpha = 0.22f)
                } else {
                    Color.Black.copy(alpha = 0.14f)
                },
                radius = r,
                center = center,
                style = Stroke(width = 1.0f)
            )
        }
    }

    // Crisp beveled outer rim highlight and inner flange edge stroke
    drawPath(
        path = flangePath,
        color = Color.White.copy(alpha = 0.42f),
        style = Stroke(width = 1.25f)
    )
    drawCircle(
        color = ReelDeckPalette.reelDeep.copy(alpha = 0.85f),
        radius = reelRadius,
        center = center,
        style = Stroke(width = 1.5f)
    )

    // 3 small stainless flange assembly screws placed on the 3 spoke bridges
    for (spokeIdx in 0 until 3) {
        val spokeRad = Math.toRadians((angleDeg + spokeIdx * 120f + 60f).toDouble())
        val screwPos = Offset(
            center.x + cos(spokeRad).toFloat() * (reelRadius * 0.415f),
            center.y + sin(spokeRad).toFloat() * (reelRadius * 0.415f)
        )
        drawCircle(
            color = Color(0xFF2B3038),
            radius = 2.6f,
            center = screwPos
        )
        drawCircle(
            color = ReelDeckPalette.chromeBright,
            radius = 1.5f,
            center = Offset(screwPos.x - 0.5f, screwPos.y - 0.5f)
        )
    }

    // 5. Precision Silver NAB Hub Adapter Lock + Center Trident Spindle
    val nabOuterR = reelRadius * 0.355f
    // Anodized matte-black NAB base collar
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF3A3F48), Color(0xFF16181C)),
            center = center,
            radius = nabOuterR
        ),
        radius = nabOuterR,
        center = center
    )
    drawCircle(
        color = ReelDeckPalette.chromeMid.copy(alpha = 0.72f),
        radius = nabOuterR,
        center = center,
        style = Stroke(width = 1.5f)
    )

    // Machined silver aluminum NAB hub ring rotating with the reel
    val nabMetalR = reelRadius * 0.275f
    drawCircle(
        brush = Brush.sweepGradient(
            colors = listOf(
                ReelDeckPalette.chromeBright,
                ReelDeckPalette.chromeMid,
                ReelDeckPalette.chromeDark,
                ReelDeckPalette.chromeBright,
                ReelDeckPalette.chromeMid,
                ReelDeckPalette.chromeBright
            ),
            center = center
        ),
        radius = nabMetalR,
        center = center
    )

    // 3 symmetrical raised silver NAB locking lugs (trident claws)
    rotate(degrees = angleDeg, pivot = center) {
        for (i in 0 until 3) {
            val lugRad = Math.toRadians((i * 120f).toDouble())
            val start = Offset(
                center.x + cos(lugRad).toFloat() * (nabMetalR * 0.38f),
                center.y + sin(lugRad).toFloat() * (nabMetalR * 0.38f)
            )
            val end = Offset(
                center.x + cos(lugRad).toFloat() * (nabOuterR * 0.94f),
                center.y + sin(lugRad).toFloat() * (nabOuterR * 0.94f)
            )
            drawLine(
                color = Color.Black.copy(alpha = 0.55f),
                start = Offset(start.x + 1.5f, start.y + 1.5f),
                end = Offset(end.x + 1.5f, end.y + 1.5f),
                strokeWidth = 5.0f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = ReelDeckPalette.chromeBright,
                start = start,
                end = end,
                strokeWidth = 3.8f,
                cap = StrokeCap.Round
            )
        }
    }

    // Center brushed steel motor spindle cap
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, ReelDeckPalette.chromeMid, ReelDeckPalette.chromeDark),
            center = Offset(center.x - 2f, center.y - 2f),
            radius = reelRadius * 0.13f
        ),
        radius = reelRadius * 0.115f,
        center = center
    )
    drawCircle(
        color = Color(0xFF1A1D22),
        radius = reelRadius * 0.045f,
        center = center
    )
}

private fun DrawScope.drawSpringTensionArm(
    pivot: Offset,
    roller: Offset,
    bobAmount: Float,
    isLeft: Boolean
) {
    // Curved recessed guide slot under the tension arm
    val slotStart = Offset(pivot.x + (if (isLeft) -24f else 24f), pivot.y + 4f)
    val slotEnd = Offset(pivot.x + (if (isLeft) -10f else 10f), pivot.y + 30f)
    drawLine(
        color = Color.Black.copy(alpha = 0.72f),
        start = slotStart,
        end = slotEnd,
        strokeWidth = 6.5f,
        cap = StrokeCap.Round
    )
    // Internal tension spring glint inside slot
    drawLine(
        color = ReelDeckPalette.chromeMid.copy(alpha = 0.45f + bobAmount * 0.35f),
        start = slotStart,
        end = Offset(
            (slotStart.x + slotEnd.x) * 0.5f,
            (slotStart.y + slotEnd.y) * 0.5f
        ),
        strokeWidth = 2.0f,
        cap = StrokeCap.Round
    )

    // Cast shadow of chrome lever arm
    drawLine(
        color = Color.Black.copy(alpha = 0.52f),
        start = Offset(pivot.x + 2f, pivot.y + 3f),
        end = Offset(roller.x + 2f, roller.y + 3f),
        strokeWidth = 7.2f,
        cap = StrokeCap.Round
    )
    // Brushed stainless tension arm lever
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(
                ReelDeckPalette.chromeBright,
                ReelDeckPalette.chromeMid,
                ReelDeckPalette.chromeDark
            ),
            start = pivot,
            end = roller
        ),
        start = pivot,
        end = roller,
        strokeWidth = 5.4f,
        cap = StrokeCap.Round
    )
    // Machined pivot boss
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(ReelDeckPalette.chromeBright, ReelDeckPalette.chromeDark),
            center = Offset(pivot.x - 1.5f, pivot.y - 1.5f),
            radius = 7f
        ),
        radius = 6.0f,
        center = pivot
    )
}

private fun DrawScope.drawStainlessGuideRoller(
    center: Offset,
    radius: Float
) {
    // Contact shadow
    drawCircle(
        color = Color.Black.copy(alpha = 0.55f),
        radius = radius * 1.08f,
        center = Offset(center.x + 2f, center.y + 2.5f)
    )
    // Outer polished stainless flange
    drawCircle(
        brush = Brush.sweepGradient(
            colors = listOf(
                ReelDeckPalette.chromeBright,
                ReelDeckPalette.chromeMid,
                ReelDeckPalette.chromeDark,
                ReelDeckPalette.chromeBright,
                ReelDeckPalette.chromeMid,
                ReelDeckPalette.chromeBright
            ),
            center = center
        ),
        radius = radius,
        center = center
    )
    // Inner dark recessed bearing ring
    drawCircle(
        color = Color(0xFF282D35),
        radius = radius * 0.52f,
        center = center
    )
    // Polished steel center axle pin
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, ReelDeckPalette.chromeMid),
            center = Offset(center.x - 1f, center.y - 1f),
            radius = radius * 0.34f
        ),
        radius = radius * 0.30f,
        center = center
    )
}

private fun DrawScope.drawCentralMagneticHeadBridge(
    bridgeRect: Rect,
    tapePlaneY: Float,
    capstanCenter: Offset,
    capstanAngleDeg: Float,
    pinchRollerCenter: Offset,
    headFluxGlow: Float,
    highBiasFlux: Boolean
) {
    // Outer brushed aluminum magnetic head-block escutcheon bridge
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                ReelDeckPalette.deckSilverLight,
                ReelDeckPalette.deckSilverMid,
                ReelDeckPalette.deckSilverDark
            ),
            startY = bridgeRect.top,
            endY = bridgeRect.bottom
        ),
        topLeft = bridgeRect.topLeft,
        size = bridgeRect.size,
        cornerRadius = CornerRadius(7f, 7f)
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.45f),
        topLeft = bridgeRect.topLeft,
        size = bridgeRect.size,
        cornerRadius = CornerRadius(7f, 7f),
        style = Stroke(width = 1.2f)
    )

    // Recessed dark magnetic head cutaway bay window
    val bayRect = Rect(
        left = bridgeRect.left + 8f,
        top = bridgeRect.top + 6f,
        right = bridgeRect.right - 8f,
        bottom = bridgeRect.bottom - 16f
    )
    drawRoundRect(
        color = Color(0xFF0E1014),
        topLeft = bayRect.topLeft,
        size = bayRect.size,
        cornerRadius = CornerRadius(4f, 4f)
    )
    drawRoundRect(
        color = Color(0xFF454C57),
        topLeft = bayRect.topLeft,
        size = bayRect.size,
        cornerRadius = CornerRadius(4f, 4f),
        style = Stroke(width = 1.0f)
    )

    // Draw 3 precision magnetic heads: ERASE, RECORD, REPRO sitting flush against the tape plane
    val headXs = listOf(
        bayRect.left + bayRect.width * 0.16f,
        bayRect.left + bayRect.width * 0.41f,
        bayRect.left + bayRect.width * 0.66f
    )
    headXs.forEachIndexed { idx, hx ->
        val isRepro = idx == 2
        val headW = bayRect.width * 0.16f
        val headH = bayRect.height * 0.64f
        val headTop = tapePlaneY - headH * 0.88f

        // Copper-gold mu-metal shield can
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    ReelDeckPalette.headShieldCopper.copy(alpha = 0.72f),
                    ReelDeckPalette.headMuMetal,
                    Color.White.copy(alpha = 0.88f),
                    ReelDeckPalette.chromeDark
                ),
                startX = hx - headW / 2f,
                endX = hx + headW / 2f
            ),
            topLeft = Offset(hx - headW / 2f, headTop),
            size = Size(headW, headH),
            cornerRadius = CornerRadius(4f, 4f)
        )

        // Precision vertical magnetic head-gap hairline
        drawLine(
            color = ReelDeckPalette.headGapDark,
            start = Offset(hx, headTop + 4f),
            end = Offset(hx, headTop + headH - 2f),
            strokeWidth = 1.6f
        )

        // Brass azimuth adjustment screw at top of each head stack
        drawCircle(
            color = Color(0xFFD9B262),
            radius = 2.6f,
            center = Offset(hx, headTop + 4.5f)
        )

        // Subtle audio-reactive magnetic flux glow at the REPRO head gap when playing
        if (isRepro && headFluxGlow > 0.05f) {
            val fluxColor = if (highBiasFlux) ReelDeckPalette.ledAmber else ReelDeckPalette.ledIce
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        fluxColor.copy(alpha = 0.52f * headFluxGlow),
                        Color.Transparent
                    ),
                    center = Offset(hx, tapePlaneY),
                    radius = headW * 0.95f
                ),
                radius = headW * 0.95f,
                center = Offset(hx, tapePlaneY)
            )
        }
    }

    // Rotating Stainless Steel Capstan Shaft (right side of head bay)
    val capR = 5.6f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, ReelDeckPalette.chromeMid, ReelDeckPalette.chromeDark),
            center = Offset(capstanCenter.x - 1.5f, capstanCenter.y - 1.5f),
            radius = capR
        ),
        radius = capR,
        center = capstanCenter
    )
    // Spinning radial witness mark on capstan shaft
    val capRad = Math.toRadians(capstanAngleDeg.toDouble())
    drawLine(
        color = Color(0xFF1F2329),
        start = capstanCenter,
        end = Offset(
            capstanCenter.x + cos(capRad).toFloat() * (capR * 0.85f),
            capstanCenter.y + sin(capRad).toFloat() * (capR * 0.85f)
        ),
        strokeWidth = 1.5f,
        cap = StrokeCap.Round
    )

    // Black Neoprene Rubber Pinch Roller pressing tape against capstan
    val pinchR = 11.2f
    drawCircle(
        color = Color.Black.copy(alpha = 0.55f),
        radius = pinchR * 1.06f,
        center = Offset(pinchRollerCenter.x + 1.5f, pinchRollerCenter.y + 2f)
    )
    // Matte black neoprene tire
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF33363E), ReelDeckPalette.rubberPinch, Color(0xFF0A0B0D)),
            center = Offset(pinchRollerCenter.x - 2f, pinchRollerCenter.y - 2f),
            radius = pinchR
        ),
        radius = pinchR,
        center = pinchRollerCenter
    )
    // Machined aluminum pinch roller core hub
    drawCircle(
        brush = Brush.sweepGradient(
            colors = listOf(
                ReelDeckPalette.chromeBright,
                ReelDeckPalette.chromeMid,
                ReelDeckPalette.chromeDark,
                ReelDeckPalette.chromeBright
            ),
            center = pinchRollerCenter
        ),
        radius = pinchR * 0.50f,
        center = pinchRollerCenter
    )
    // Rotating witness dot on pinch roller hub
    val pinchRad = Math.toRadians((-capstanAngleDeg * 0.45f).toDouble())
    drawCircle(
        color = Color(0xFF1E2228),
        radius = 1.5f,
        center = Offset(
            pinchRollerCenter.x + cos(pinchRad).toFloat() * (pinchR * 0.30f),
            pinchRollerCenter.y + sin(pinchRad).toFloat() * (pinchR * 0.30f)
        )
    )
}

private fun DrawScope.drawHexSocketBolt(
    center: Offset,
    radius: Float
) {
    // Countersunk shadow
    drawCircle(
        color = Color.Black.copy(alpha = 0.45f),
        radius = radius * 1.15f,
        center = Offset(center.x + 0.8f, center.y + 1.0f)
    )
    // Anodized steel bolt head
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(ReelDeckPalette.chromeBright, ReelDeckPalette.chromeDark),
            center = Offset(center.x - radius * 0.3f, center.y - radius * 0.3f),
            radius = radius * 1.2f
        ),
        radius = radius,
        center = center
    )
    // Hexagonal Allen socket recess
    val hexPath = Path().apply {
        for (i in 0 until 6) {
            val rad = Math.toRadians((i * 60f - 30f).toDouble())
            val x = center.x + cos(rad).toFloat() * (radius * 0.54f)
            val y = center.y + sin(rad).toFloat() * (radius * 0.54f)
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    drawPath(hexPath, color = Color(0xFF1C2026))
}

@Composable
private fun DualAnalogVuMeterBank(
    leftVu: Float,
    rightVu: Float,
    leftPeakLed: Float,
    rightPeakLed: Float,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0A0B0E))
            .border(
                width = 1.4.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        ReelDeckPalette.deckSilverLight.copy(alpha = 0.72f),
                        ReelDeckPalette.obsidianBorder
                    )
                ),
                shape = RoundedCornerShape(10.dp)
            )
            .padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        SingleWarmCreamVuMeter(
            channelLabel = "CH 1 • LEFT",
            vuLevel = leftVu,
            peakLedLevel = leftPeakLed,
            isPlaying = isPlaying,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
        SingleWarmCreamVuMeter(
            channelLabel = "CH 2 • RIGHT",
            vuLevel = rightVu,
            peakLedLevel = rightPeakLed,
            isPlaying = isPlaying,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
    }
}

@Composable
private fun SingleWarmCreamVuMeter(
    channelLabel: String,
    vuLevel: Float,
    peakLedLevel: Float,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(ReelDeckPalette.vuCreamWarm)
            .border(1.2.dp, Color(0xFF282B32), RoundedCornerShape(7.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Warm incandescent backlit cream dial card
            val lampBoost = if (isPlaying) 1f else 0.84f
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ReelDeckPalette.vuCreamBright.copy(alpha = lampBoost),
                        ReelDeckPalette.vuCreamWarm,
                        ReelDeckPalette.vuCreamEdge
                    ),
                    center = Offset(w * 0.5f, h * 0.25f),
                    radius = w * 0.85f
                )
            )

            // Recessed bezel inner drop shadow along top & sides
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to Color.Black.copy(alpha = 0.36f),
                    0.16f to Color.Transparent,
                    0.86f to Color.Transparent,
                    1.0f to Color.Black.copy(alpha = 0.24f)
                )
            )

            // Meter arc geometry
            val pivot = Offset(w * 0.5f, h * 1.14f)
            val arcR = h * 0.88f
            val startDeg = -134f
            val totalSweep = 88f
            val zeroDbFrac = 0.72f
            val arcTopLeft = Offset(pivot.x - arcR, pivot.y - arcR)
            val arcSize = Size(arcR * 2f, arcR * 2f)

            // Black scale arc (-20 dB to 0 dB)
            drawArc(
                color = ReelDeckPalette.vuInkBlack,
                startAngle = startDeg,
                sweepAngle = totalSweep * zeroDbFrac,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = 2.0f, cap = StrokeCap.Butt)
            )
            // Crimson-red overload scale arc (0 dB to +3 dB)
            drawArc(
                color = ReelDeckPalette.vuRedZone,
                startAngle = startDeg + totalSweep * zeroDbFrac,
                sweepAngle = totalSweep * (1f - zeroDbFrac),
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = 4.2f, cap = StrokeCap.Butt)
            )

            // Fine graduated dB tick marks
            val tickFractions = listOf(0.0f, 0.14f, 0.28f, 0.42f, 0.54f, 0.64f, 0.72f, 0.82f, 0.91f, 1.0f)
            tickFractions.forEachIndexed { idx, frac ->
                val rad = Math.toRadians((startDeg + totalSweep * frac).toDouble())
                val isRed = frac >= zeroDbFrac
                val isMajor = idx % 2 == 0 || frac == zeroDbFrac
                val rIn = arcR - (if (isMajor) 10f else 6f)
                val rOut = arcR + (if (isRed) 3.5f else 2f)
                drawLine(
                    color = if (isRed) ReelDeckPalette.vuRedZone else ReelDeckPalette.vuInkBlack,
                    start = Offset(pivot.x + cos(rad).toFloat() * rIn, pivot.y + sin(rad).toFloat() * rIn),
                    end = Offset(pivot.x + cos(rad).toFloat() * rOut, pivot.y + sin(rad).toFloat() * rOut),
                    strokeWidth = if (isMajor) 1.9f else 1.2f
                )
            }

            // Secondary % modulation subtle inner arc
            val innerArcR = arcR - 13f
            drawArc(
                color = ReelDeckPalette.vuInkBlack.copy(alpha = 0.42f),
                startAngle = startDeg,
                sweepAngle = totalSweep * zeroDbFrac,
                useCenter = false,
                topLeft = Offset(pivot.x - innerArcR, pivot.y - innerArcR),
                size = Size(innerArcR * 2f, innerArcR * 2f),
                style = Stroke(width = 1.0f)
            )

            // Damped ballistic VU needle + shadow
            val clampedVu = vuLevel.coerceIn(0f, 1f)
            val needleRad = Math.toRadians((startDeg + totalSweep * clampedVu).toDouble())
            val needleTip = Offset(
                pivot.x + cos(needleRad).toFloat() * (arcR + 4f),
                pivot.y + sin(needleRad).toFloat() * (arcR + 4f)
            )
            // Cast shadow onto cream card
            drawLine(
                color = Color.Black.copy(alpha = 0.24f),
                start = Offset(pivot.x + 2.5f, pivot.y),
                end = Offset(needleTip.x + 2.5f, needleTip.y + 2f),
                strokeWidth = 2.6f,
                cap = StrokeCap.Round
            )
            // Tapered black-crimson precision VU needle
            drawLine(
                color = if (clampedVu >= zeroDbFrac) ReelDeckPalette.vuRedZone else Color(0xFF1A1714),
                start = pivot,
                end = needleTip,
                strokeWidth = 2.1f,
                cap = StrokeCap.Round
            )

            // Half-round matte black pivot cover dome at bottom center
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF3A3D45), Color(0xFF111216)),
                    center = Offset(w * 0.5f, h * 0.96f),
                    radius = h * 0.24f
                ),
                radius = h * 0.21f,
                center = Offset(w * 0.5f, h * 1.02f)
            )

            // Recessed Red Peak Clipping LED in upper-right corner
            val ledCenter = Offset(w - 13f, 13f)
            drawCircle(
                color = Color(0xFF282B31),
                radius = 5.4f,
                center = ledCenter
            )
            if (peakLedLevel > 0.05f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ReelDeckPalette.vuPeakLedOn.copy(alpha = 0.78f * peakLedLevel),
                            Color.Transparent
                        ),
                        center = ledCenter,
                        radius = 15f
                    ),
                    radius = 15f,
                    center = ledCenter
                )
            }
            drawCircle(
                color = if (peakLedLevel > 0.05f) {
                    ReelDeckPalette.vuPeakLedOn
                } else {
                    ReelDeckPalette.vuPeakLedOff
                },
                radius = 3.8f,
                center = ledCenter
            )
            if (peakLedLevel > 0.25f) {
                drawCircle(
                    color = Color(0xFFFFC5B8),
                    radius = 1.4f,
                    center = Offset(ledCenter.x - 1f, ledCenter.y - 1f)
                )
            }

            // Diagonal glass pane reflection streak over meter face
            val glassGlare = Path().apply {
                moveTo(w * 0.12f, 0f)
                lineTo(w * 0.30f, 0f)
                lineTo(w * 0.08f, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = glassGlare,
                color = Color.White.copy(alpha = 0.18f)
            )
        }

        // Crisp dark-ink printed VU scale numerals & channel legend over warm cream face
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 7.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "-20",
                    color = ReelDeckPalette.vuInkBlack,
                    fontFamily = tokens.monoFont,
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "-7",
                    color = ReelDeckPalette.vuInkBlack,
                    fontFamily = tokens.monoFont,
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "0",
                    color = ReelDeckPalette.vuInkBlack,
                    fontFamily = tokens.monoFont,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "+3",
                    color = ReelDeckPalette.vuRedZone,
                    fontFamily = tokens.monoFont,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "VU",
                    color = ReelDeckPalette.vuInkBlack.copy(alpha = 0.85f),
                    fontFamily = tokens.displayFont,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = channelLabel,
                    color = ReelDeckPalette.vuInkBlack.copy(alpha = 0.72f),
                    fontFamily = tokens.monoFont,
                    fontSize = 6.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun MechanicalRollingOdometer(
    counterValue: Float,
    onReset: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val whole = floor(counterValue.toDouble()).toInt().coerceIn(0, 9999)
    val frac = (counterValue - whole).coerceIn(0f, 0.999f)

    val d3 = (whole / 1000) % 10
    val d2 = (whole / 100) % 10
    val d1 = (whole / 10) % 10
    val d0 = whole % 10

    Column(
        verticalArrangement = Arrangement.spacedBy(3.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = "TAPE COUNTER",
                color = Color(0xFFB7C0CE),
                fontFamily = tokens.monoFont,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF282C34))
                    .border(0.7.dp, ReelDeckPalette.obsidianBorder, RoundedCornerShape(4.dp))
                    .clickable(onClick = onReset)
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reset counter",
                        tint = Color(0xFFD5DCE6),
                        modifier = Modifier.size(8.dp)
                    )
                    Text(
                        text = "ZERO",
                        color = Color(0xFFD5DCE6),
                        fontFamily = tokens.monoFont,
                        fontSize = 6.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Recessed 4-drum mechanical odometer bezel
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF07080A))
                .border(1.2.dp, ReelDeckPalette.deckSilverDark, RoundedCornerShape(6.dp))
                .padding(horizontal = 4.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OdometerDrumWheel(digit = d3, scrollFraction = 0f, isTenthsAccent = false)
            OdometerDrumWheel(digit = d2, scrollFraction = 0f, isTenthsAccent = false)
            OdometerDrumWheel(digit = d1, scrollFraction = if (d0 == 9) frac else 0f, isTenthsAccent = false)
            OdometerDrumWheel(digit = d0, scrollFraction = frac, isTenthsAccent = true)
        }
    }
}

@Composable
private fun OdometerDrumWheel(
    digit: Int,
    scrollFraction: Float,
    isTenthsAccent: Boolean
) {
    val tokens = LocalOrngTokens.current
    val nextDigit = (digit + 1) % 10
    val drumHeight = 25.dp

    Box(
        modifier = Modifier
            .width(19.dp)
            .height(drumHeight)
            .clip(RoundedCornerShape(3.dp))
            .background(
                Brush.verticalGradient(
                    0.0f to Color(0xFF0B0C0F),
                    0.26f to (if (isTenthsAccent) Color(0xFF2C251C) else Color(0xFF22252C)),
                    0.50f to (if (isTenthsAccent) Color(0xFF3A3124) else Color(0xFF2B2F37)),
                    0.74f to (if (isTenthsAccent) Color(0xFF262018) else Color(0xFF1F2229)),
                    1.0f to Color(0xFF090A0D)
                )
            )
            .border(0.6.dp, Color(0xFF474E5A), RoundedCornerShape(3.dp)),
        contentAlignment = Alignment.Center
    ) {
        // Smooth cylindrical rolling transition when approaching next integer
        val slideOffsetDp = (scrollFraction * 20f).dp
        Text(
            text = digit.toString(),
            color = if (isTenthsAccent) ReelDeckPalette.ledAmber else Color(0xFFF3F6FA),
            fontFamily = tokens.monoFont,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = slideOffsetDp)
        )
        if (scrollFraction > 0.12f) {
            Text(
                text = nextDigit.toString(),
                color = (if (isTenthsAccent) ReelDeckPalette.ledAmber else Color(0xFFF3F6FA))
                    .copy(alpha = scrollFraction.coerceIn(0f, 1f)),
                fontFamily = tokens.monoFont,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = (20f - scrollFraction * 20f).dp)
            )
        }
    }
}

@Composable
private fun StudioMasterBoxLabelCard(
    track: TrackEntity,
    bpm: Int,
    tapeSpeed: TapeSpeedMode,
    seedColor: Color,
    accentColor: Color,
    isPlaying: Boolean,
    telemetry: AudioTelemetry
) {
    val tokens = LocalOrngTokens.current

    // Authentic archival 10.5" master tape box proof strip mounted in lower obsidian chassis
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF1C2026),
                        Color(0xFF16191F),
                        Color(0xFF1D2027)
                    )
                )
            )
            .border(
                width = 1.dp,
                color = ReelDeckPalette.obsidianBorder,
                shape = RoundedCornerShape(9.dp)
            )
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Framed Album Cover Proof inside brushed aluminum mounting clips
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            seedColor.copy(alpha = 0.85f),
                            accentColor.copy(alpha = 0.85f)
                        )
                    )
                )
                .border(1.5.dp, ReelDeckPalette.deckSilverLight.copy(alpha = 0.8f), RoundedCornerShape(6.dp)),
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
                    tint = Color(0xFFF4F7FC),
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        // Studio Master Tape Box Technical Metadata Sheet
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MASTER REEL BOX LABEL",
                    color = ReelDeckPalette.ledAmber,
                    fontFamily = tokens.monoFont,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.0.sp
                )
                val khzLabel = if (track.sampleRateHz % 1000 == 0) {
                    "${track.sampleRateHz / 1000}kHz"
                } else {
                    String.format(Locale.ROOT, "%.1fkHz", track.sampleRateHz / 1000f)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF282E38))
                        .border(0.6.dp, ReelDeckPalette.deckSilverSlate.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "${track.codec.uppercase(Locale.ROOT)} • ${track.bitDepth}B/$khzLabel",
                        color = Color(0xFFEAF0F8),
                        fontFamily = tokens.monoFont,
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = track.title.ifBlank { "Untitled Studio Master" },
                color = Color(0xFFF6F8FC),
                fontFamily = tokens.displayFont,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = buildString {
                        append(track.artist.ifBlank { "Master Tape Archive" })
                        if (track.album.isNotBlank()) {
                            append(" • ")
                            append(track.album)
                        }
                    },
                    color = Color(0xFFB5BFCE),
                    fontFamily = tokens.bodyFont,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                    softWrap = false,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${bpm} BPM • ${tapeSpeed.shortBadge} IPS",
                    color = if (isPlaying) ReelDeckPalette.ledGreen else Color(0xFF9EA8B8),
                    fontFamily = tokens.monoFont,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun IlluminatedAluminumTransportStrip(
    isPlaying: Boolean,
    highBiasFlux: Boolean,
    tapeSpeed: TapeSpeedMode,
    isClipping: Boolean,
    onToggleBias: () -> Unit,
    onCycleSpeed: () -> Unit
) {
    val tokens = LocalOrngTokens.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0E1014))
            .border(0.9.dp, ReelDeckPalette.obsidianBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AluminumIlluminatedKey(
            label = "PLAY",
            isLit = isPlaying,
            ledColor = ReelDeckPalette.ledGreen,
            icon = Icons.Rounded.PlayArrow,
            modifier = Modifier.weight(1f)
        )
        AluminumIlluminatedKey(
            label = "STANDBY",
            isLit = !isPlaying,
            ledColor = ReelDeckPalette.ledAmber,
            icon = Icons.Rounded.Pause,
            modifier = Modifier.weight(1f)
        )
        AluminumIlluminatedKey(
            label = if (highBiasFlux) "HI-FLUX" else "STD BIAS",
            isLit = highBiasFlux,
            ledColor = ReelDeckPalette.ledIce,
            icon = Icons.Rounded.GraphicEq,
            onClick = onToggleBias,
            modifier = Modifier.weight(1f)
        )
        AluminumIlluminatedKey(
            label = if (isClipping) "PEAK!" else tapeSpeed.shortBadge + " IPS",
            isLit = isClipping || tapeSpeed == TapeSpeedMode.IPS_30,
            ledColor = if (isClipping) ReelDeckPalette.ledRed else ReelDeckPalette.ledAmber,
            icon = Icons.Rounded.Speed,
            onClick = onCycleSpeed,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun AluminumIlluminatedKey(
    label: String,
    isLit: Boolean,
    ledColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val tokens = LocalOrngTokens.current

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(
                if (isLit) {
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF39404A),
                            Color(0xFF232830)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF22262D),
                            Color(0xFF15181D)
                        )
                    )
                }
            )
            .border(
                width = 1.dp,
                color = if (isLit) ledColor.copy(alpha = 0.90f) else Color(0xFF3D434F),
                shape = RoundedCornerShape(6.dp)
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            // Illuminated translucent aluminum top status bar
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(if (isLit) ledColor else Color(0xFF3D434F))
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isLit) ledColor else Color(0xFF9EA7B6),
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = label,
                    color = if (isLit) Color(0xFFF6F9FD) else Color(0xFFAAB3C2),
                    fontFamily = tokens.monoFont,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun parseReelHexColorSafe(hex: String, fallback: Color): Color {
    return try {
        val clean = hex.trim().removePrefix("#")
        when (clean.length) {
            6 -> Color(("FF$clean").toLong(16))
            8 -> Color(clean.toLong(16))
            else -> fallback
        }
    } catch (_: Throwable) {
        fallback
    }
}
