package com.example.orng.ui.studio

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Headphones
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.audio.AudioTelemetry
import com.example.orng.data.TrackEntity
import com.example.ui.theme.LocalOrngTokens
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

// ─────────────────────────────────────────────────────────────────────────────
// 1990s Transparent Polycarbonate Clear-Shell Walkman Stage — Hardware Models
// ─────────────────────────────────────────────────────────────────────────────

private enum class WalkmanShellTint(
    val displayName: String,
    val shortCode: String,
    val shellFill: Color,
    val shellEdgeBright: Color,
    val shellEdgeDeep: Color,
    val ribHighlight: Color,
    val backdropGlow: Color,
    val switchAccent: Color
) {
    SMOKED_CLEAR(
        displayName = "SMOKED CLEAR",
        shortCode = "SMK",
        shellFill = Color(0xFF4F8796),
        shellEdgeBright = Color(0xFFB8EDF8),
        shellEdgeDeep = Color(0xFF13262E),
        ribHighlight = Color(0x88CCF3FA),
        backdropGlow = Color(0xFF1D4D5E),
        switchAccent = Color(0xFF38BDF8)
    ),
    ATOMIC_PURPLE(
        displayName = "ATOMIC PURPLE",
        shortCode = "ATM",
        shellFill = Color(0xFF7B42BC),
        shellEdgeBright = Color(0xFFE0C3FF),
        shellEdgeDeep = Color(0xFF23113A),
        ribHighlight = Color(0x88E5CCFF),
        backdropGlow = Color(0xFF4C1D95),
        switchAccent = Color(0xFFC084FC)
    ),
    ICE_CYAN(
        displayName = "ICE CYAN",
        shortCode = "ICE",
        shellFill = Color(0xFF1E9BB5),
        shellEdgeBright = Color(0xFFCCFBFF),
        shellEdgeDeep = Color(0xFF0A2E3B),
        ribHighlight = Color(0x99A5F3FC),
        backdropGlow = Color(0xFF0E7490),
        switchAccent = Color(0xFF22D3EE)
    ),
    AMBER_SMOKE(
        displayName = "AMBER SMOKE",
        shortCode = "AMB",
        shellFill = Color(0xFFB56E1E),
        shellEdgeBright = Color(0xFFFDE68A),
        shellEdgeDeep = Color(0xFF2F1B08),
        ribHighlight = Color(0x88FCD34D),
        backdropGlow = Color(0xFF78350F),
        switchAccent = Color(0xFFFBBF24)
    )
}

private object WalkmanHardwareColors {
    val CavityDark = Color(0xFF0A0F14)
    val CavityMid = Color(0xFF121A22)
    val PcbGreenLight = Color(0xFF15633B)
    val PcbGreenMid = Color(0xFF0E472A)
    val PcbGreenDark = Color(0xFF072817)
    val GoldTraceBright = Color(0xFFF3D272)
    val GoldTraceMid = Color(0xFFCFA238)
    val GoldPad = Color(0xFFE8BE54)
    val BrassBright = Color(0xFFF7DF94)
    val BrassMid = Color(0xFFC99B3B)
    val BrassDark = Color(0xFF6B4F19)
    val CopperBright = Color(0xFFE89362)
    val CopperMid = Color(0xFFB66033)
    val CopperDark = Color(0xFF5A2C16)
    val NylonWhite = Color(0xFFF1F5F9)
    val NylonMid = Color(0xFFCBD5E1)
    val NylonShadow = Color(0xFF7B8797)
    val RubberBlack = Color(0xFF15181F)
    val RubberHighlight = Color(0xFF394150)
    val SteelBright = Color(0xFFF8FAFC)
    val SteelMid = Color(0xFF94A3B8)
    val SteelDark = Color(0xFF475569)
    val CapacitorSilver = Color(0xFFE2E8F0)
    val CapacitorBand = Color(0xFF1E3A8A)
    val TapeBrown = Color(0xFF3A2318)
    val TapeSheen = Color(0xFF754A36)
    val LedAmber = Color(0xFFFFB020)
    val LedCyan = Color(0xFF22D3EE)
    val LedEmerald = Color(0xFF34D399)
    val SilkscreenLight = Color(0xFFEBF2FA)
    val SilkscreenSubtle = Color(0xFFA6B4C6)
}

private fun parseWalkmanHexColor(hex: String, fallback: Color): Color {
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

// ─────────────────────────────────────────────────────────────────────────────
// Public Entrypoint Composable
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun BounzeStudioClearWalkmanStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    bpm: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val haptics = LocalHapticFeedback.current

    // Interactive tactile mechanical slide switches on chassis bezel
    var megaBassEnabled by remember { mutableStateOf(true) }
    var dolbyNrEnabled by remember { mutableStateOf(true) }
    var avlsEnabled by remember { mutableStateOf(false) }
    var shellTintIndex by remember { mutableIntStateOf(0) }
    var latchUnlatched by remember { mutableStateOf(false) }

    val activeTint = WalkmanShellTint.entries[shellTintIndex % WalkmanShellTint.entries.size]

    // Smooth animated shell colorway crossfade when cycling TINT switch
    val animShellFill by animateColorAsState(
        targetValue = activeTint.shellFill,
        animationSpec = tween(320),
        label = "walkmanShellFill"
    )
    val animShellEdgeBright by animateColorAsState(
        targetValue = activeTint.shellEdgeBright,
        animationSpec = tween(320),
        label = "walkmanShellEdgeBright"
    )
    val animShellEdgeDeep by animateColorAsState(
        targetValue = activeTint.shellEdgeDeep,
        animationSpec = tween(320),
        label = "walkmanShellEdgeDeep"
    )
    val animRibHighlight by animateColorAsState(
        targetValue = activeTint.ribHighlight,
        animationSpec = tween(320),
        label = "walkmanRibHighlight"
    )
    val animBackdropGlow by animateColorAsState(
        targetValue = activeTint.backdropGlow,
        animationSpec = tween(320),
        label = "walkmanBackdropGlow"
    )

    // Smooth pinch-roller engagement & side latch travel
    val pinchRollerEngagement by animateFloatAsState(
        targetValue = if (isPlaying && !latchUnlatched) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = Spring.StiffnessMediumLow),
        label = "pinchRollerEngage"
    )
    val latchSlide by animateFloatAsState(
        targetValue = if (latchUnlatched) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "sideLatchSlide"
    )

    // Track colors for J-card fallback
    val seedColor = remember(track.artSeedColorHex) {
        parseWalkmanHexColor(track.artSeedColorHex, Color(0xFF38BDF8))
    }
    val accentColor = remember(track.artAccentColorHex) {
        parseWalkmanHexColor(track.artAccentColorHex, Color(0xFFF59E0B))
    }

    // Continuous 60/120fps mechanical kinematics & PCB beat-pulse state
    var motorAngleDeg by remember { mutableFloatStateOf(0f) }
    var flywheelAngleDeg by remember { mutableFloatStateOf(0f) }
    var gear1Deg by remember { mutableFloatStateOf(0f) }   // 12-tooth driver
    var gear2Deg by remember { mutableFloatStateOf(12f) }  // 18-tooth counter-rotating idler
    var gear3Deg by remember { mutableFloatStateOf(6f) }   // 14-tooth output gear
    var beltPhase by remember { mutableFloatStateOf(0f) }
    var leftSprocketDeg by remember { mutableFloatStateOf(15f) }
    var rightSprocketDeg by remember { mutableFloatStateOf(45f) }
    var pinchRollerDeg by remember { mutableFloatStateOf(0f) }
    var tapeTravelPhase by remember { mutableFloatStateOf(0f) }
    var beatGlow by remember { mutableFloatStateOf(0.25f) }
    var glareDrift by remember { mutableFloatStateOf(0f) }

    val latestTelemetry by rememberUpdatedState(telemetry)
    val latestPlaying by rememberUpdatedState(isPlaying)
    val latestBpm by rememberUpdatedState(bpm.takeIf { it > 20 } ?: track.bpm.takeIf { it > 20 } ?: 108)
    val latestMegaBass by rememberUpdatedState(megaBassEnabled)
    val latestAvls by rememberUpdatedState(avlsEnabled)
    val latestLatch by rememberUpdatedState(latchUnlatched)

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        var clockSec = 0f
        var speedRamp = if (latestPlaying) 1f else 0f

        while (true) {
            withFrameNanos { now ->
                val dt = if (lastNanos == 0L) 0.016f else ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = now
                clockSec = (clockSec + dt) % 3600f

                val tel = latestTelemetry
                val running = latestPlaying && !latestLatch

                // Realistic DC motor spin-up & flywheel spin-down inertia
                val targetSpeed = if (running) 1f else 0f
                val inertiaRate = if (targetSpeed > speedRamp) 6.5f else 2.8f
                speedRamp += (targetSpeed - speedRamp) * (inertiaRate * dt).coerceAtMost(1f)

                if (speedRamp > 0.002f) {
                    val motorSpeed = 420f * speedRamp
                    val flywheelSpeed = 165f * speedRamp
                    // Exact gear tooth meshing ratios:
                    // Gear 1 (12T) -> Gear 2 (18T) rotates in OPPOSITE direction at -12/18
                    // Gear 2 (18T) -> Gear 3 (14T) rotates in ORIGINAL direction at +18/14
                    val g1Speed = 112f * speedRamp
                    val g2Speed = -g1Speed * (12f / 18f)
                    val g3Speed = -g2Speed * (18f / 14f)

                    motorAngleDeg = (motorAngleDeg + motorSpeed * dt) % 360f
                    flywheelAngleDeg = (flywheelAngleDeg + flywheelSpeed * dt) % 360f
                    gear1Deg = (gear1Deg + g1Speed * dt) % 360f
                    gear2Deg = (gear2Deg + g2Speed * dt) % 360f
                    gear3Deg = (gear3Deg + g3Speed * dt) % 360f
                    beltPhase = (beltPhase + 1.85f * speedRamp * dt) % 1f
                    leftSprocketDeg = (leftSprocketDeg + 62f * speedRamp * dt) % 360f
                    rightSprocketDeg = (rightSprocketDeg + 78f * speedRamp * dt) % 360f
                    pinchRollerDeg = (pinchRollerDeg - 210f * speedRamp * dt) % 360f
                    tapeTravelPhase = (tapeTravelPhase + 1.4f * speedRamp * dt) % 1f
                }

                // BPM-synced + telemetry.beatPulse micro-LED glow
                val bpmFreq = latestBpm.coerceIn(50, 210) / 60f
                val syntheticBeat = if (running) {
                    val phase = (clockSec * bpmFreq) % 1f
                    ((1f - phase * 2.6f).coerceAtLeast(0f)).let { it * it }
                } else {
                    0.06f
                }
                val bassBoost = if (latestMegaBass) 1.32f else 0.92f
                val avlsCap = if (latestAvls) 0.72f else 1.0f
                val targetBeat = (((tel.beatPulse * 0.85f + tel.subBassEnergy * 0.35f) * bassBoost)
                    .coerceAtLeast(syntheticBeat * 0.65f))
                    .coerceIn(0.05f, avlsCap)

                beatGlow += (targetBeat - beatGlow) * (if (targetBeat > beatGlow) 24f else 9f).times(dt).coerceAtMost(1f)
                glareDrift = sin(clockSec * 0.45f) * 0.04f
            }
        }
    }

    // Chassis micro-thump when Mega Bass hits a strong beat
    val bassScale by animateFloatAsState(
        targetValue = if (megaBassEnabled && isPlaying && !latchUnlatched) {
            1f + (telemetry.beatPulse * 0.014f * (if (avlsEnabled) 0.5f else 1f))
        } else {
            1f
        },
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessHigh),
        label = "walkmanMegaBassScale"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        animBackdropGlow.copy(alpha = 0.48f),
                        Color(0xFF0A0F16),
                        Color(0xFF05080D)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(animShellEdgeBright.copy(alpha = 0.45f), Color(0x18FFFFFF), Color(0x33000000))
                ),
                shape = RoundedCornerShape(22.dp)
            )
            .padding(horizontal = 10.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        val compact = maxWidth < 340.dp
        val bodyHeight = if (compact) 256.dp else 284.dp

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // 1. TOP EDGE HARDWARE DETAILS (3.5mm Gold Headphone Jack, Mode Label, Shell Tint Pill)
            WalkmanTopEdgeHardwareBar(
                activeTint = activeTint,
                bpm = bpm.takeIf { it > 20 } ?: track.bpm.takeIf { it > 20 } ?: 108,
                isPlaying = isPlaying && !latchUnlatched,
                beatGlow = beatGlow,
                onCycleTint = {
                    shellTintIndex = (shellTintIndex + 1) % WalkmanShellTint.entries.size
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            )

            // 2. MAIN TRANSPARENT SMOKED-POLYCARBONATE WALKMAN BODY
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(bodyHeight)
                    .graphicsLayer {
                        scaleX = bassScale
                        scaleY = bassScale
                    }
            ) {
                // LEFT SIDE: Molded Polycarbonate Volume Thumbwheel Nub
                Canvas(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(8.dp)
                        .height(68.dp)
                ) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFF475569), Color(0xFF1E293B), Color(0xFF64748B), Color(0xFF0F172A))
                        ),
                        topLeft = Offset(0f, 4f),
                        size = Size(size.width, size.height - 8f),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                    // Knurled wheel ribs
                    val ribs = 10
                    val step = (size.height - 16f) / ribs
                    for (r in 0..ribs) {
                        val ry = 8f + r * step
                        drawLine(
                            color = Color(0x88000000),
                            start = Offset(1f, ry),
                            end = Offset(size.width - 1f, ry),
                            strokeWidth = 1.2f
                        )
                    }
                }

                // RIGHT SIDE: Interactive Brushed Metallic Side Latch
                WalkmanBrushedSideLatch(
                    latchSlide = latchSlide,
                    onToggleLatch = {
                        latchUnlatched = !latchUnlatched
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(12.dp)
                        .height(82.dp)
                )

                // MAIN MULTI-LAYERED CLEAR POLYCARBONATE HOUSING
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 7.dp)
                        .clip(RoundedCornerShape(20.dp))
                ) {
                    // LAYER A + B + C: Internal Cavity, Forest-Green PCB, Copper DC Motor,
                    // Brass Flywheel, Interlocking Nylon Gears, Animated Neoprene Belt & Pinch Roller
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawWalkmanInternalCavity(
                            shellEdgeDeep = animShellEdgeDeep
                        )
                        drawWalkmanGreenFiberglassPcb(
                            beatGlow = beatGlow,
                            megaBassOn = megaBassEnabled,
                            dolbyOn = dolbyNrEnabled,
                            avlsOn = avlsEnabled,
                            telemetry = telemetry
                        )
                        drawWalkmanMechanicalDriveTrain(
                            motorAngleDeg = motorAngleDeg,
                            flywheelAngleDeg = flywheelAngleDeg,
                            gear1Deg = gear1Deg,
                            gear2Deg = gear2Deg,
                            gear3Deg = gear3Deg,
                            beltPhase = beltPhase,
                            pinchRollerDeg = pinchRollerDeg,
                            pinchRollerEngagement = pinchRollerEngagement,
                            tapeTravelPhase = tapeTravelPhase,
                            isPlaying = isPlaying && !latchUnlatched
                        )
                    }

                    // LAYER D: Seated Internal Clear-Shell Cassette with Custom Album Art J-Card
                    // & Rotating 6-Tooth White Drive Sprockets
                    WalkmanSeatedClearCassette(
                        track = track,
                        seedColor = seedColor,
                        accentColor = accentColor,
                        leftSprocketDeg = leftSprocketDeg,
                        rightSprocketDeg = rightSprocketDeg,
                        tapeTravelPhase = tapeTravelPhase,
                        isPlaying = isPlaying && !latchUnlatched,
                        bpm = bpm.takeIf { it > 20 } ?: track.bpm.takeIf { it > 20 } ?: 108,
                        dolbyNrEnabled = dolbyNrEnabled,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth(0.84f)
                            .fillMaxHeight(0.60f)
                            .padding(top = 12.dp)
                    )

                    // LAYER E: Translucent Polycarbonate Shell Tint, Molded Internal Ribs,
                    // 4 Corner Brass Threaded Screw Bosses & Diagonal Specular Glass Glare Sweep
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawClearPolycarbonateFrontShell(
                            shellFill = animShellFill,
                            shellEdgeBright = animShellEdgeBright,
                            shellEdgeDeep = animShellEdgeDeep,
                            ribHighlight = animRibHighlight,
                            glareDrift = glareDrift,
                            latchSlide = latchSlide
                        )
                    }

                    // Front-Glass Subtle Printed Silkscreen Emblem (Upper-Left & Lower-Right)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 16.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "BOUNZE WALK-94",
                            color = Color(0xD9FFFFFF),
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 8.5.sp,
                            letterSpacing = 1.0.sp
                        )
                        Text(
                            text = if (latchUnlatched) "LID UNLATCHED" else "CLEAR POLYCARBONATE • STEREO",
                            color = if (latchUnlatched) WalkmanHardwareColors.LedAmber else Color(0xB8E2E8F0),
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 6.5.sp,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }

            // 3. INTERACTIVE TACTILE MECHANICAL SLIDE SWITCH BEZEL DECK
            // (MEGA BASS / DOLBY NR / AVLS / TINT)
            WalkmanMechanicalSwitchBezel(
                megaBassEnabled = megaBassEnabled,
                dolbyNrEnabled = dolbyNrEnabled,
                avlsEnabled = avlsEnabled,
                activeTint = activeTint,
                tintIndex = shellTintIndex,
                onToggleMegaBass = {
                    megaBassEnabled = !megaBassEnabled
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                },
                onToggleDolbyNr = {
                    dolbyNrEnabled = !dolbyNrEnabled
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                },
                onToggleAvls = {
                    avlsEnabled = !avlsEnabled
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                },
                onCycleTint = {
                    shellTintIndex = (shellTintIndex + 1) % WalkmanShellTint.entries.size
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 1. Top Edge Hardware Strip (Gold 3.5mm Jack, Track Metadata, Tint Selector)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun WalkmanTopEdgeHardwareBar(
    activeTint: WalkmanShellTint,
    bpm: Int,
    isPlaying: Boolean,
    beatGlow: Float,
    onCycleTint: () -> Unit
) {
    val tokens = LocalOrngTokens.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(Color(0xFF0E141C))
            .border(0.8.dp, activeTint.shellEdgeBright.copy(alpha = 0.35f), RoundedCornerShape(9.dp))
            .padding(horizontal = 8.dp, vertical = 4.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Gold-plated 3.5mm Headphone Jack Indicator
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Canvas(modifier = Modifier.size(13.dp)) {
                val c = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(WalkmanHardwareColors.BrassBright, WalkmanHardwareColors.BrassMid, WalkmanHardwareColors.BrassDark)
                    ),
                    radius = size.minDimension * 0.48f,
                    center = c
                )
                drawCircle(
                    color = Color(0xFF05070A),
                    radius = size.minDimension * 0.27f,
                    center = c
                )
            }
            Icon(
                imageVector = Icons.Rounded.Headphones,
                contentDescription = null,
                tint = WalkmanHardwareColors.BrassBright,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = "PHONES 3.5mm",
                color = WalkmanHardwareColors.SilkscreenLight,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 7.sp,
                letterSpacing = 0.5.sp
            )
        }

        // Live Beat Pulse + BPM Crystal Clock Readout
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(
                        if (isPlaying) {
                            lerp(WalkmanHardwareColors.LedCyan, WalkmanHardwareColors.LedAmber, beatGlow.coerceIn(0f, 1f))
                        } else {
                            Color(0xFF334155)
                        }
                    )
            )
            Text(
                text = "${bpm} BPM",
                color = WalkmanHardwareColors.SilkscreenSubtle,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 7.5.sp
            )

            // Quick Polycarbonate Shell Tint Badge
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(activeTint.shellFill.copy(alpha = 0.35f))
                    .border(0.8.dp, activeTint.shellEdgeBright.copy(alpha = 0.7f), RoundedCornerShape(5.dp))
                    .clickable(onClick = onCycleTint)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = activeTint.displayName,
                    color = Color.White,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 6.5.sp,
                    letterSpacing = 0.4.sp
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 2A. Interactive Brushed Metallic Side Latch
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun WalkmanBrushedSideLatch(
    latchSlide: Float,
    onToggleLatch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val yOffset by animateDpAsState(
        targetValue = (latchSlide * 8f).dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "sideLatchYOffset"
    )

    Box(
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggleLatch
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .offset(y = yOffset)
        ) {
            val w = size.width
            val h = size.height
            // Brushed aluminum latch tab protruding from right shell edge
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        WalkmanHardwareColors.SteelDark,
                        WalkmanHardwareColors.SteelBright,
                        WalkmanHardwareColors.SteelMid,
                        WalkmanHardwareColors.SteelDark
                    )
                ),
                topLeft = Offset(1f, 6f),
                size = Size(w - 1f, h - 12f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            // Horizontal thumb-grip grooves
            val grooveStart = h * 0.24f
            val grooveEnd = h * 0.76f
            val count = 7
            val step = (grooveEnd - grooveStart) / count
            for (i in 0..count) {
                val gy = grooveStart + i * step
                drawLine(
                    color = Color(0xAA0F172A),
                    start = Offset(2.5f, gy),
                    end = Offset(w - 2f, gy),
                    strokeWidth = 1.2f
                )
                drawLine(
                    color = Color(0x88FFFFFF),
                    start = Offset(2.5f, gy + 1.2f),
                    end = Offset(w - 2f, gy + 1.2f),
                    strokeWidth = 0.8f
                )
            }
            // Latch lock indicator notch
            drawCircle(
                color = if (latchSlide > 0.5f) WalkmanHardwareColors.LedAmber else Color(0xFF0F172A),
                radius = 2f,
                center = Offset(w * 0.55f, h * 0.14f)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 2B. Internal Cavity + Forest-Green Fiberglass PCB with Gold Traces & Parts
// ─────────────────────────────────────────────────────────────────────────────

private fun DrawScope.drawWalkmanInternalCavity(shellEdgeDeep: Color) {
    val w = size.width
    val h = size.height

    // Deep rear translucent cavity floor
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                lerp(WalkmanHardwareColors.CavityMid, shellEdgeDeep, 0.35f),
                WalkmanHardwareColors.CavityDark,
                lerp(WalkmanHardwareColors.CavityDark, shellEdgeDeep, 0.25f)
            )
        ),
        cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx())
    )

    // Internal brushed aluminum chassis sub-frame plate behind cassette bay
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF232C37), Color(0xFF171E27), Color(0xFF2A3442)),
            start = Offset(w * 0.10f, h * 0.08f),
            end = Offset(w * 0.90f, h * 0.65f)
        ),
        topLeft = Offset(w * 0.06f, h * 0.05f),
        size = Size(w * 0.88f, h * 0.60f),
        cornerRadius = CornerRadius(10f, 10f)
    )

    // Stamped mechanical chassis cutouts & relief shadows
    drawRoundRect(
        color = Color(0xFF0B0F15),
        topLeft = Offset(w * 0.10f, h * 0.67f),
        size = Size(w * 0.80f, h * 0.25f),
        cornerRadius = CornerRadius(8f, 8f)
    )
}

private fun DrawScope.drawWalkmanGreenFiberglassPcb(
    beatGlow: Float,
    megaBassOn: Boolean,
    dolbyOn: Boolean,
    avlsOn: Boolean,
    telemetry: AudioTelemetry
) {
    val w = size.width
    val h = size.height

    // L-Shaped Forest-Green FR-4 Fiberglass PCB along bottom and right perimeter
    val pcbPath = Path().apply {
        moveTo(w * 0.05f, h * 0.67f)
        lineTo(w * 0.78f, h * 0.67f)
        lineTo(w * 0.78f, h * 0.16f)
        lineTo(w * 0.95f, h * 0.16f)
        lineTo(w * 0.95f, h * 0.94f)
        lineTo(w * 0.05f, h * 0.94f)
        close()
    }

    // PCB fiberglass solder-mask fill
    drawPath(
        path = pcbPath,
        brush = Brush.linearGradient(
            colors = listOf(
                WalkmanHardwareColors.PcbGreenLight,
                WalkmanHardwareColors.PcbGreenMid,
                WalkmanHardwareColors.PcbGreenDark
            ),
            start = Offset(w * 0.05f, h * 0.66f),
            end = Offset(w * 0.95f, h * 0.94f)
        )
    )
    // Bright fiberglass board edge outline
    drawPath(
        path = pcbPath,
        color = Color(0x883CA36A),
        style = Stroke(width = 1.4f, join = StrokeJoin.Round)
    )

    // Subtle FR-4 fiberglass weave crosshatch texture on bottom PCB
    val weaveStep = 9f
    var wx = w * 0.07f
    while (wx < w * 0.93f) {
        drawLine(
            color = Color(0x16FFFFFF),
            start = Offset(wx, h * 0.69f),
            end = Offset(wx, h * 0.93f),
            strokeWidth = 0.7f
        )
        wx += weaveStep
    }
    var wy = h * 0.70f
    while (wy < h * 0.93f) {
        drawLine(
            color = Color(0x12000000),
            start = Offset(w * 0.07f, wy),
            end = Offset(w * 0.93f, wy),
            strokeWidth = 0.7f
        )
        wy += weaveStep
    }

    // ── Gold-Plated Copper Circuit Traces (45-degree routed PCB traces) ──
    val traces: List<List<Offset>> = listOf(
        listOf(
            Offset(w * 0.08f, h * 0.73f),
            Offset(w * 0.22f, h * 0.73f),
            Offset(w * 0.26f, h * 0.78f),
            Offset(w * 0.48f, h * 0.78f)
        ),
        listOf(
            Offset(w * 0.10f, h * 0.79f),
            Offset(w * 0.20f, h * 0.79f),
            Offset(w * 0.25f, h * 0.85f),
            Offset(w * 0.56f, h * 0.85f),
            Offset(w * 0.61f, h * 0.80f),
            Offset(w * 0.84f, h * 0.80f)
        ),
        listOf(
            Offset(w * 0.12f, h * 0.89f),
            Offset(w * 0.44f, h * 0.89f),
            Offset(w * 0.49f, h * 0.84f),
            Offset(w * 0.72f, h * 0.84f)
        ),
        // Vertical bus running up right side PCB wing
        listOf(
            Offset(w * 0.83f, h * 0.86f),
            Offset(w * 0.83f, h * 0.23f),
            Offset(w * 0.88f, h * 0.19f)
        ),
        listOf(
            Offset(w * 0.88f, h * 0.88f),
            Offset(w * 0.88f, h * 0.30f),
            Offset(w * 0.92f, h * 0.25f)
        ),
        listOf(
            Offset(w * 0.60f, h * 0.72f),
            Offset(w * 0.79f, h * 0.72f),
            Offset(w * 0.83f, h * 0.66f)
        )
    )

    traces.forEach { pts ->
        val p = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            for (i in 1 until pts.size) {
                lineTo(pts[i].x, pts[i].y)
            }
        }
        drawPath(
            path = p,
            color = WalkmanHardwareColors.GoldTraceMid,
            style = Stroke(width = 2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = p,
            color = WalkmanHardwareColors.GoldTraceBright.copy(alpha = 0.65f),
            style = Stroke(width = 0.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Gold plated through-hole vias at trace terminals
        listOf(pts.first(), pts.last()).forEach { via ->
            drawCircle(color = WalkmanHardwareColors.GoldPad, radius = 3.1f, center = via)
            drawCircle(color = WalkmanHardwareColors.PcbGreenDark, radius = 1.3f, center = via)
        }
    }

    // ── Audio Preamp IC Chip (Center-Bottom PCB) ──
    val icLeft = w * 0.44f
    val icTop = h * 0.76f
    val icW = w * 0.15f
    val icH = h * 0.105f
    // Gull-wing silver IC legs (top & bottom rows)
    for (pin in 0 until 7) {
        val px = icLeft + 4f + pin * ((icW - 8f) / 6f)
        drawLine(
            color = WalkmanHardwareColors.SteelBright,
            start = Offset(px, icTop - 4f),
            end = Offset(px, icTop + icH + 4f),
            strokeWidth = 1.6f
        )
    }
    // Matte black epoxy IC package
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF2A303B), Color(0xFF101318)),
            start = Offset(icLeft, icTop),
            end = Offset(icLeft + icW, icTop + icH)
        ),
        topLeft = Offset(icLeft, icTop),
        size = Size(icW, icH),
        cornerRadius = CornerRadius(2.5f, 2.5f)
    )
    // Pin-1 orientation dimple on IC chip
    drawCircle(
        color = Color(0xFF64748B),
        radius = 1.9f,
        center = Offset(icLeft + 5f, icTop + 5f)
    )

    // ── SMD Resistors (Black/Tan bodies with Silver Solder End Caps) ──
    val smdPositions = listOf(
        Offset(w * 0.12f, h * 0.83f),
        Offset(w * 0.18f, h * 0.83f),
        Offset(w * 0.34f, h * 0.87f),
        Offset(w * 0.65f, h * 0.87f),
        Offset(w * 0.85f, h * 0.42f),
        Offset(w * 0.85f, h * 0.51f)
    )
    smdPositions.forEachIndexed { idx, pos ->
        val rw = if (idx >= 4) 10f else 13f
        val rh = 5.6f
        // Silver solder fillets
        drawRect(
            color = WalkmanHardwareColors.SteelBright,
            topLeft = Offset(pos.x - rw / 2f, pos.y - rh / 2f),
            size = Size(rw, rh)
        )
        // Dark ceramic SMD resistor body
        drawRect(
            color = if (idx % 2 == 0) Color(0xFF171A21) else Color(0xFF3E2D1E),
            topLeft = Offset(pos.x - rw * 0.30f, pos.y - rh / 2f),
            size = Size(rw * 0.60f, rh)
        )
        // Color band micro-stripe
        drawLine(
            color = if (idx % 2 == 0) Color(0xFFE5C158) else Color(0xFFEF4444),
            start = Offset(pos.x, pos.y - rh * 0.45f),
            end = Offset(pos.x, pos.y + rh * 0.45f),
            strokeWidth = 1.2f
        )
    }

    // ── 3 Cylindrical Brushed-Silver Electrolytic Capacitors ──
    val caps = listOf(
        Pair(Offset(w * 0.68f, h * 0.77f), 9.5f),
        Pair(Offset(w * 0.75f, h * 0.82f), 8.2f),
        Pair(Offset(w * 0.87f, h * 0.66f), 7.4f)
    )
    caps.forEach { (center, rad) ->
        // Navy polarity sleeve rim
        drawCircle(
            color = WalkmanHardwareColors.CapacitorBand,
            radius = rad + 1.4f,
            center = center
        )
        // Brushed aluminum top can
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, WalkmanHardwareColors.CapacitorSilver, WalkmanHardwareColors.SteelMid),
                center = Offset(center.x - rad * 0.25f, center.y - rad * 0.25f),
                radius = rad * 1.25f
            ),
            radius = rad,
            center = center
        )
        // Pressed safety vent cross score on top of electrolytic can
        val score = rad * 0.56f
        drawLine(
            color = Color(0xAA475569),
            start = Offset(center.x - score, center.y),
            end = Offset(center.x + score, center.y),
            strokeWidth = 1.0f
        )
        drawLine(
            color = Color(0xAA475569),
            start = Offset(center.x, center.y - score),
            end = Offset(center.x, center.y + score),
            strokeWidth = 1.0f
        )
    }

    // ── Brushed-Steel HC-49S Quartz Crystal Oscillator (Right PCB Wing) ──
    val xtalLeft = w * 0.83f
    val xtalTop = h * 0.24f
    val xtalW = w * 0.095f
    val xtalH = h * 0.12f
    // Metallic oval oscillator flange
    drawRoundRect(
        color = WalkmanHardwareColors.SteelDark,
        topLeft = Offset(xtalLeft - 1.5f, xtalTop - 1.5f),
        size = Size(xtalW + 3f, xtalH + 3f),
        cornerRadius = CornerRadius(xtalW * 0.55f, xtalW * 0.55f)
    )
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                WalkmanHardwareColors.SteelMid,
                Color.White,
                WalkmanHardwareColors.SteelBright,
                WalkmanHardwareColors.SteelDark
            ),
            startX = xtalLeft,
            endX = xtalLeft + xtalW
        ),
        topLeft = Offset(xtalLeft, xtalTop),
        size = Size(xtalW, xtalH),
        cornerRadius = CornerRadius(xtalW * 0.5f, xtalW * 0.5f)
    )
    // Solder lead dots above/below crystal
    drawCircle(color = WalkmanHardwareColors.GoldPad, radius = 2.2f, center = Offset(xtalLeft + xtalW * 0.5f, xtalTop - 3f))
    drawCircle(color = WalkmanHardwareColors.GoldPad, radius = 2.2f, center = Offset(xtalLeft + xtalW * 0.5f, xtalTop + xtalH + 3f))

    // ── Active Glowing Amber/Cyan Micro-LEDs Pulsing to telemetry.beatPulse ──
    val mainLedCenter = Offset(w * 0.87f, h * 0.82f)
    val mainLedColor = lerp(WalkmanHardwareColors.LedCyan, WalkmanHardwareColors.LedAmber, beatGlow.coerceIn(0f, 1f))
    drawPcbMicroLed(
        center = mainLedCenter,
        color = mainLedColor,
        intensity = (0.38f + beatGlow * 0.62f).coerceIn(0.2f, 1f),
        coreRadius = 4.2f
    )

    // Secondary PCB Micro-LEDs reflecting switch states (MEGA BASS / DOLBY / AVLS)
    drawPcbMicroLed(
        center = Offset(w * 0.31f, h * 0.82f),
        color = WalkmanHardwareColors.LedAmber,
        intensity = if (megaBassOn) (0.45f + telemetry.subBassEnergy * 0.55f).coerceIn(0.35f, 1f) else 0.08f,
        coreRadius = 3.0f
    )
    drawPcbMicroLed(
        center = Offset(w * 0.36f, h * 0.82f),
        color = WalkmanHardwareColors.LedCyan,
        intensity = if (dolbyOn) 0.82f else 0.08f,
        coreRadius = 3.0f
    )
    drawPcbMicroLed(
        center = Offset(w * 0.405f, h * 0.82f),
        color = WalkmanHardwareColors.LedEmerald,
        intensity = if (avlsOn) 0.85f else 0.08f,
        coreRadius = 3.0f
    )
}

private fun DrawScope.drawPcbMicroLed(
    center: Offset,
    color: Color,
    intensity: Float,
    coreRadius: Float
) {
    // SMD micro-LED ceramic base pads
    drawRoundRect(
        color = Color(0xFFCBD5E1),
        topLeft = Offset(center.x - coreRadius * 1.45f, center.y - coreRadius * 0.9f),
        size = Size(coreRadius * 2.9f, coreRadius * 1.8f),
        cornerRadius = CornerRadius(1.5f, 1.5f)
    )
    if (intensity > 0.15f) {
        // Multi-layer luminous bloom radiating under polycarbonate shell
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    color.copy(alpha = (0.78f * intensity).coerceIn(0f, 0.85f)),
                    color.copy(alpha = (0.28f * intensity).coerceIn(0f, 0.40f)),
                    Color.Transparent
                ),
                center = center,
                radius = coreRadius * (4.2f + intensity * 2.8f)
            ),
            radius = coreRadius * (4.2f + intensity * 2.8f),
            center = center
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, color),
                center = center,
                radius = coreRadius
            ),
            radius = coreRadius,
            center = center
        )
    } else {
        drawCircle(
            color = color.copy(alpha = 0.25f),
            radius = coreRadius * 0.85f,
            center = center
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 2C. Visible Mechanical Drive Train:
//     Copper DC Motor + Machined Brass Flywheel + Animated Neoprene Belt
//     + Interlocking Counter-Rotating White Nylon Reduction Gears + Pinch Roller
// ─────────────────────────────────────────────────────────────────────────────

private fun DrawScope.drawWalkmanMechanicalDriveTrain(
    motorAngleDeg: Float,
    flywheelAngleDeg: Float,
    gear1Deg: Float,
    gear2Deg: Float,
    gear3Deg: Float,
    beltPhase: Float,
    pinchRollerDeg: Float,
    pinchRollerEngagement: Float,
    tapeTravelPhase: Float,
    isPlaying: Boolean
) {
    val w = size.width
    val h = size.height

    val motorCenter = Offset(w * 0.165f, h * 0.775f)
    val motorBodyR = min(w, h) * 0.088f
    val motorPulleyR = motorBodyR * 0.38f

    val flywheelCenter = Offset(w * 0.355f, h * 0.715f)
    val flywheelR = min(w, h) * 0.098f
    val flywheelGrooveR = flywheelR * 0.78f

    // 1. Red & Black Insulated DC Motor Power Leads routed to Green PCB
    val redWire = Path().apply {
        moveTo(motorCenter.x - motorBodyR * 0.6f, motorCenter.y + motorBodyR * 0.65f)
        quadraticTo(w * 0.12f, h * 0.90f, w * 0.23f, h * 0.88f)
    }
    val blackWire = Path().apply {
        moveTo(motorCenter.x + motorBodyR * 0.2f, motorCenter.y + motorBodyR * 0.85f)
        quadraticTo(w * 0.18f, h * 0.92f, w * 0.27f, h * 0.89f)
    }
    drawPath(redWire, color = Color(0xFFEF4444), style = Stroke(width = 2.4f, cap = StrokeCap.Round))
    drawPath(blackWire, color = Color(0xFF1F2937), style = Stroke(width = 2.4f, cap = StrokeCap.Round))

    // 2. Brushed-Copper Cylindrical DC Drive Motor (with visible copper armature vents)
    drawCircle(
        color = Color(0xAA000000),
        radius = motorBodyR * 1.08f,
        center = Offset(motorCenter.x + 2f, motorCenter.y + 2.5f)
    )
    drawCircle(
        brush = Brush.sweepGradient(
            colors = listOf(
                WalkmanHardwareColors.CopperDark,
                WalkmanHardwareColors.CopperBright,
                WalkmanHardwareColors.CopperMid,
                WalkmanHardwareColors.CopperDark,
                WalkmanHardwareColors.CopperBright,
                WalkmanHardwareColors.CopperDark
            ),
            center = motorCenter
        ),
        radius = motorBodyR,
        center = motorCenter
    )
    // Brushed metallic housing end-cap with cooling slots showing spinning copper armature
    drawCircle(
        color = Color(0xFF2B180E),
        radius = motorBodyR * 0.82f,
        center = motorCenter,
        style = Stroke(width = 1.6f)
    )
    rotate(degrees = motorAngleDeg * 0.45f, pivot = motorCenter) {
        for (slot in 0 until 4) {
            val ang = (slot * 90f) * PI / 180.0
            val p0 = Offset(motorCenter.x + cos(ang).toFloat() * motorBodyR * 0.45f, motorCenter.y + sin(ang).toFloat() * motorBodyR * 0.45f)
            val p1 = Offset(motorCenter.x + cos(ang).toFloat() * motorBodyR * 0.78f, motorCenter.y + sin(ang).toFloat() * motorBodyR * 0.78f)
            drawLine(
                color = Color(0xFFD97706),
                start = p0,
                end = p1,
                strokeWidth = 3.2f,
                cap = StrokeCap.Round
            )
        }
    }

    // 3. Machined Brass Flywheel (Lathe-turned with radial balancing holes)
    drawCircle(
        color = Color(0xAA000000),
        radius = flywheelR * 1.07f,
        center = Offset(flywheelCenter.x + 2f, flywheelCenter.y + 2.5f)
    )
    rotate(degrees = flywheelAngleDeg, pivot = flywheelCenter) {
        drawCircle(
            brush = Brush.sweepGradient(
                colors = listOf(
                    WalkmanHardwareColors.BrassDark,
                    WalkmanHardwareColors.BrassBright,
                    WalkmanHardwareColors.BrassMid,
                    WalkmanHardwareColors.BrassDark,
                    WalkmanHardwareColors.BrassBright,
                    WalkmanHardwareColors.BrassMid,
                    WalkmanHardwareColors.BrassDark
                ),
                center = flywheelCenter
            ),
            radius = flywheelR,
            center = flywheelCenter
        )
        // Concentric lathe-turned machining rings
        for (ring in 1..4) {
            drawCircle(
                color = Color(0x44422B08),
                radius = flywheelR * (0.28f + ring * 0.16f),
                center = flywheelCenter,
                style = Stroke(width = 0.8f)
            )
        }
        // 3 radial balancing drill holes so rotation is super clear
        for (hole in 0 until 3) {
            val ang = (hole * 120f) * PI / 180.0
            val hc = Offset(
                flywheelCenter.x + cos(ang).toFloat() * flywheelR * 0.54f,
                flywheelCenter.y + sin(ang).toFloat() * flywheelR * 0.54f
            )
            drawCircle(color = Color(0xFF1A140A), radius = flywheelR * 0.14f, center = hc)
            drawCircle(
                color = WalkmanHardwareColors.BrassBright.copy(alpha = 0.7f),
                radius = flywheelR * 0.14f,
                center = hc,
                style = Stroke(width = 0.9f)
            )
        }
        // Stainless steel capstan axle pin at flywheel center
        drawCircle(color = WalkmanHardwareColors.SteelBright, radius = flywheelR * 0.16f, center = flywheelCenter)
        drawCircle(color = Color(0xFF0F172A), radius = flywheelR * 0.07f, center = flywheelCenter)
    }

    // 4. Animated Black Neoprene Rubber Drive Belt wrapping tangentially around Motor Pulley & Brass Flywheel
    drawAnimatedNeopreneDriveBelt(
        p1 = motorCenter,
        r1 = motorPulleyR,
        p2 = flywheelCenter,
        r2 = flywheelGrooveR,
        beltPhase = beltPhase,
        isPlaying = isPlaying
    )

    // Spinning brass motor pulley cap drawn over belt hub
    rotate(degrees = motorAngleDeg, pivot = motorCenter) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(WalkmanHardwareColors.BrassBright, WalkmanHardwareColors.BrassMid, WalkmanHardwareColors.BrassDark),
                center = motorCenter,
                radius = motorPulleyR
            ),
            radius = motorPulleyR,
            center = motorCenter
        )
        drawLine(
            color = Color(0xFF1E1408),
            start = Offset(motorCenter.x - motorPulleyR * 0.65f, motorCenter.y),
            end = Offset(motorCenter.x + motorPulleyR * 0.65f, motorCenter.y),
            strokeWidth = 1.6f
        )
    }

    // 5. Interlocking White Nylon Spur Reduction Gears (Rotating smoothly in OPPOSITE directions!)
    val g1Radius = min(w, h) * 0.048f
    val g2Radius = g1Radius * (18f / 12f)
    val g3Radius = g1Radius * (14f / 12f)

    // Position gear centers so pitch circles genuinely mesh!
    val g1Center = Offset(w * 0.505f, h * 0.675f)
    val g2AngleRad = (-18f * PI / 180.0)
    val g2Dist = (g1Radius + g2Radius) * 0.96f
    val g2Center = Offset(
        g1Center.x + cos(g2AngleRad).toFloat() * g2Dist,
        g1Center.y + sin(g2AngleRad).toFloat() * g2Dist
    )
    val g3AngleRad = (24f * PI / 180.0)
    val g3Dist = (g2Radius + g3Radius) * 0.96f
    val g3Center = Offset(
        g2Center.x + cos(g3AngleRad).toFloat() * g3Dist,
        g2Center.y + sin(g3AngleRad).toFloat() * g3Dist
    )

    drawNylonSpurGear(
        center = g2Center,
        pitchRadius = g2Radius,
        toothCount = 18,
        angleDeg = gear2Deg,
        spokes = 5
    )
    drawNylonSpurGear(
        center = g1Center,
        pitchRadius = g1Radius,
        toothCount = 12,
        angleDeg = gear1Deg,
        spokes = 4
    )
    drawNylonSpurGear(
        center = g3Center,
        pitchRadius = g3Radius,
        toothCount = 14,
        angleDeg = gear3Deg,
        spokes = 4
    )

    // 6. Moving Pinch-Roller Assembly & Magnetic Head Carriage (Bottom of Cassette Bay)
    val carriageY = h * 0.625f + (1f - pinchRollerEngagement) * 8.5f
    val rollerCenter = Offset(w * 0.36f, carriageY)
    val rollerR = min(w, h) * 0.036f

    // Stamped steel pinch-roller swing arm
    drawLine(
        color = WalkmanHardwareColors.SteelMid,
        start = Offset(w * 0.25f, carriageY + 6f),
        end = rollerCenter,
        strokeWidth = 4.2f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = WalkmanHardwareColors.SteelBright,
        start = Offset(w * 0.25f, carriageY + 5f),
        end = rollerCenter,
        strokeWidth = 1.6f,
        cap = StrokeCap.Round
    )
    // Pivot post
    drawCircle(color = WalkmanHardwareColors.BrassMid, radius = 3.2f, center = Offset(w * 0.25f, carriageY + 6f))

    // Spinning Black Neoprene Pinch Roller
    rotate(degrees = pinchRollerDeg, pivot = rollerCenter) {
        drawCircle(color = WalkmanHardwareColors.RubberBlack, radius = rollerR, center = rollerCenter)
        drawCircle(
            color = WalkmanHardwareColors.RubberHighlight,
            radius = rollerR * 0.88f,
            center = rollerCenter,
            style = Stroke(width = 1.2f)
        )
        // White nylon roller bushing & subtle radial spin marker
        drawCircle(color = WalkmanHardwareColors.NylonWhite, radius = rollerR * 0.44f, center = rollerCenter)
        drawLine(
            color = Color(0xFF475569),
            start = Offset(rollerCenter.x - rollerR * 0.38f, rollerCenter.y),
            end = Offset(rollerCenter.x + rollerR * 0.38f, rollerCenter.y),
            strokeWidth = 1.3f
        )
    }

    // Stainless Steel Capstan Pin directly adjacent to Pinch Roller
    drawCircle(
        color = WalkmanHardwareColors.SteelBright,
        radius = 3.0f,
        center = Offset(w * 0.36f, h * 0.585f)
    )

    // Center Magnetic Playback Read Head Block (moves upward to kiss tape when playing)
    val headTop = h * 0.605f + (1f - pinchRollerEngagement) * 7.5f
    val headW = w * 0.13f
    val headH = 12f
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(WalkmanHardwareColors.SteelBright, WalkmanHardwareColors.SteelMid, WalkmanHardwareColors.SteelDark)
        ),
        topLeft = Offset(w * 0.50f - headW * 0.5f, headTop),
        size = Size(headW, headH),
        cornerRadius = CornerRadius(3f, 3f)
    )
    // Permalloy dual-channel magnetic gap line
    drawLine(
        color = Color(0xFF0F172A),
        start = Offset(w * 0.50f - 2f, headTop + 1f),
        end = Offset(w * 0.50f - 2f, headTop + headH - 1f),
        strokeWidth = 1.2f
    )
    drawLine(
        color = Color(0xFF0F172A),
        start = Offset(w * 0.50f + 2f, headTop + 1f),
        end = Offset(w * 0.50f + 2f, headTop + headH - 1f),
        strokeWidth = 1.2f
    )
}

private fun DrawScope.drawAnimatedNeopreneDriveBelt(
    p1: Offset,
    r1: Float,
    p2: Offset,
    r2: Float,
    beltPhase: Float,
    isPlaying: Boolean
) {
    val dx = p2.x - p1.x
    val dy = p2.y - p1.y
    val dist = hypot(dx, dy).coerceAtLeast(1f)
    val baseAngle = atan2(dy, dx)
    val sinAlpha = ((r2 - r1) / dist).coerceIn(-0.92f, 0.92f)
    val alpha = kotlin.math.asin(sinAlpha)

    // Upper and lower external tangent angles
    val topNormal = baseAngle - (PI / 2.0).toFloat() - alpha
    val botNormal = baseAngle + (PI / 2.0).toFloat() + alpha

    val t1Top = Offset(p1.x + cos(topNormal) * r1, p1.y + sin(topNormal) * r1)
    val t2Top = Offset(p2.x + cos(topNormal) * r2, p2.y + sin(topNormal) * r2)
    val t1Bot = Offset(p1.x + cos(botNormal) * r1, p1.y + sin(botNormal) * r1)
    val t2Bot = Offset(p2.x + cos(botNormal) * r2, p2.y + sin(botNormal) * r2)

    // Neoprene belt dark rubber base strokes
    drawLine(
        color = WalkmanHardwareColors.RubberBlack,
        start = t1Top,
        end = t2Top,
        strokeWidth = 4.6f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = WalkmanHardwareColors.RubberBlack,
        start = t1Bot,
        end = t2Bot,
        strokeWidth = 4.6f,
        cap = StrokeCap.Round
    )
    // Belt groove loops around both pulleys
    drawCircle(
        color = WalkmanHardwareColors.RubberBlack,
        radius = r2,
        center = p2,
        style = Stroke(width = 4.4f)
    )
    drawCircle(
        color = WalkmanHardwareColors.RubberBlack,
        radius = r1,
        center = p1,
        style = Stroke(width = 4.2f)
    )

    // Animated neoprene belt motion ticks travelling along upper & lower spans
    val tickCount = 6
    for (i in 0 until tickCount) {
        val fracTop = ((i / tickCount.toFloat()) + beltPhase).mod(1f)
        val fracBot = ((i / tickCount.toFloat()) - beltPhase).mod(1f)

        val ptTop = Offset(
            t1Top.x + (t2Top.x - t1Top.x) * fracTop,
            t1Top.y + (t2Top.y - t1Top.y) * fracTop
        )
        val ptBot = Offset(
            t1Bot.x + (t2Bot.x - t1Bot.x) * fracBot,
            t1Bot.y + (t2Bot.y - t1Bot.y) * fracBot
        )
        val tickColor = if (isPlaying) Color(0xAA64748B) else Color(0x55475569)
        drawCircle(color = tickColor, radius = 1.4f, center = ptTop)
        drawCircle(color = tickColor, radius = 1.4f, center = ptBot)
    }
}

private fun DrawScope.drawNylonSpurGear(
    center: Offset,
    pitchRadius: Float,
    toothCount: Int,
    angleDeg: Float,
    spokes: Int
) {
    val addendum = (pitchRadius * 0.18f).coerceIn(2.2f, 4.5f)
    val rootR = (pitchRadius - addendum * 0.8f).coerceAtLeast(4f)
    val tipR = pitchRadius + addendum

    // Drop shadow underneath gear
    drawCircle(
        color = Color(0x66000000),
        radius = tipR,
        center = Offset(center.x + 1.5f, center.y + 2f)
    )

    rotate(degrees = angleDeg, pivot = center) {
        // Involute-style spur gear tooth contour path
        val gearPath = Path()
        val stepRad = (2.0 * PI / toothCount).toFloat()
        for (i in 0 until toothCount) {
            val baseA = i * stepRad
            val a0 = baseA
            val a1 = baseA + stepRad * 0.22f
            val a2 = baseA + stepRad * 0.34f
            val a3 = baseA + stepRad * 0.62f
            val a4 = baseA + stepRad * 0.74f

            val p0 = Offset(center.x + cos(a0) * rootR, center.y + sin(a0) * rootR)
            val p1 = Offset(center.x + cos(a1) * rootR, center.y + sin(a1) * rootR)
            val p2 = Offset(center.x + cos(a2) * tipR, center.y + sin(a2) * tipR)
            val p3 = Offset(center.x + cos(a3) * tipR, center.y + sin(a3) * tipR)
            val p4 = Offset(center.x + cos(a4) * rootR, center.y + sin(a4) * rootR)

            if (i == 0) {
                gearPath.moveTo(p0.x, p0.y)
            } else {
                gearPath.lineTo(p0.x, p0.y)
            }
            gearPath.lineTo(p1.x, p1.y)
            gearPath.lineTo(p2.x, p2.y)
            gearPath.lineTo(p3.x, p3.y)
            gearPath.lineTo(p4.x, p4.y)
        }
        gearPath.close()

        // Molded white acetal/nylon gear body
        drawPath(
            path = gearPath,
            brush = Brush.radialGradient(
                colors = listOf(
                    WalkmanHardwareColors.NylonWhite,
                    WalkmanHardwareColors.NylonMid,
                    WalkmanHardwareColors.NylonWhite
                ),
                center = Offset(center.x - pitchRadius * 0.25f, center.y - pitchRadius * 0.25f),
                radius = tipR * 1.3f
            )
        )
        drawPath(
            path = gearPath,
            color = WalkmanHardwareColors.NylonShadow.copy(alpha = 0.7f),
            style = Stroke(width = 0.8f, join = StrokeJoin.Round)
        )

        // Recessed gear web & spokes
        val webR = rootR * 0.74f
        drawCircle(color = Color(0xFF94A3B8), radius = webR, center = center)
        drawCircle(color = Color(0xFF1F2937), radius = webR * 0.86f, center = center)

        for (s in 0 until spokes) {
            val sAng = (s * (360f / spokes)) * PI / 180.0
            drawLine(
                color = WalkmanHardwareColors.NylonWhite,
                start = center,
                end = Offset(center.x + cos(sAng).toFloat() * webR, center.y + sin(sAng).toFloat() * webR),
                strokeWidth = (pitchRadius * 0.16f).coerceIn(1.8f, 3.6f),
                cap = StrokeCap.Round
            )
        }

        // Center nylon boss + brass axle pin
        drawCircle(color = WalkmanHardwareColors.NylonWhite, radius = pitchRadius * 0.30f, center = center)
        drawCircle(color = WalkmanHardwareColors.BrassMid, radius = pitchRadius * 0.15f, center = center)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 2D. Seated Internal Clear-Shell Cassette with Album Art J-Card & 6-Tooth Sprockets
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun WalkmanSeatedClearCassette(
    track: TrackEntity,
    seedColor: Color,
    accentColor: Color,
    leftSprocketDeg: Float,
    rightSprocketDeg: Float,
    tapeTravelPhase: Float,
    isPlaying: Boolean,
    bpm: Int,
    dolbyNrEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0x88111822))
            .border(
                width = 1.1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0x99E2E8F0), Color(0x3364748B), Color(0x66CBD5E1))
                ),
                shape = RoundedCornerShape(10.dp)
            )
            .padding(6.dp)
    ) {
        // Underlying Cassette Mechanical Layer: Magnetic Tape Packs, 6-Tooth White Sprockets & Tape Strip
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Clear cassette corner micro-screws
            val screwPts = listOf(
                Offset(7f, 7f),
                Offset(w - 7f, 7f),
                Offset(7f, h - 7f),
                Offset(w - 7f, h - 7f)
            )
            screwPts.forEach { sp ->
                drawCircle(color = WalkmanHardwareColors.SteelMid, radius = 2.6f, center = sp)
                drawCircle(color = Color(0xFF0F172A), radius = 1.1f, center = sp)
            }

            // Twin Magnetic Tape Packs + Rotating 6-Tooth White Drive Sprockets
            val spoolY = h * 0.62f
            val leftSpool = Offset(w * 0.25f, spoolY)
            val rightSpool = Offset(w * 0.75f, spoolY)
            val leftPackR = min(w * 0.17f, h * 0.30f)
            val rightPackR = leftPackR * 0.84f
            val hubR = leftPackR * 0.54f

            drawWalkmanTapeSprocket(
                center = leftSpool,
                packRadius = leftPackR,
                hubRadius = hubR,
                angleDeg = leftSprocketDeg
            )
            drawWalkmanTapeSprocket(
                center = rightSpool,
                packRadius = rightPackR,
                hubRadius = hubR,
                angleDeg = rightSprocketDeg
            )

            // Taut Horizontal Magnetic Tape Ribbon across lower guide rollers
            val tapeY = h * 0.91f
            drawLine(
                color = WalkmanHardwareColors.TapeBrown,
                start = Offset(w * 0.10f, tapeY),
                end = Offset(w * 0.90f, tapeY),
                strokeWidth = 3.2f,
                cap = StrokeCap.Round
            )
            if (isPlaying) {
                val startX = w * 0.14f
                val spanW = w * 0.72f
                for (i in 0 until 7) {
                    val frac = ((i / 7f) + tapeTravelPhase).mod(1f)
                    val tx = startX + frac * spanW
                    drawLine(
                        color = WalkmanHardwareColors.TapeSheen,
                        start = Offset(tx, tapeY),
                        end = Offset((tx + 8f).coerceAtMost(startX + spanW), tapeY),
                        strokeWidth = 1.5f
                    )
                }
            }
            // Twin lower white nylon tape guide rollers inside cassette shell
            drawCircle(color = WalkmanHardwareColors.NylonWhite, radius = 3.4f, center = Offset(w * 0.11f, tapeY))
            drawCircle(color = WalkmanHardwareColors.NylonWhite, radius = 3.4f, center = Offset(w * 0.89f, tapeY))
            // Trapezoidal lower magnetic-head bridge frame
            val bridgePath = Path().apply {
                moveTo(w * 0.22f, h)
                lineTo(w * 0.28f, h * 0.83f)
                lineTo(w * 0.72f, h * 0.83f)
                lineTo(w * 0.78f, h)
            }
            drawPath(
                path = bridgePath,
                color = Color(0x66CBD5E1),
                style = Stroke(width = 1.1f)
            )
        }

        // Upper Custom Album Artwork J-Card Label Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .align(Alignment.TopCenter)
                .clip(RoundedCornerShape(6.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xEE111824),
                            lerp(Color(0xEE182232), seedColor, 0.22f),
                            Color(0xEE101620)
                        )
                    )
                )
                .border(0.8.dp, Color(0x88FFFFFF), RoundedCornerShape(6.dp))
                .padding(horizontal = 5.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Crisp Embedded Album Art J-Card Thumbnail
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Brush.linearGradient(listOf(seedColor, accentColor)))
                    .border(0.8.dp, Color(0xCCFFFFFF), RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Album,
                    contentDescription = null,
                    tint = Color(0xAAFFFFFF),
                    modifier = Modifier.size(20.dp)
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

            // Authentic 1990s Cassette J-Card Printed Index Lines
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SIDE A • C-90 CrO2",
                        color = accentColor,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 6.2.sp,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = if (dolbyNrEnabled) "NR-B • ${bpm}BPM" else "${bpm}BPM",
                        color = WalkmanHardwareColors.SilkscreenSubtle,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 6.sp
                    )
                }
                Text(
                    text = track.title.ifBlank { "CLEAR SHELL TAPE" },
                    color = Color.White,
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
                Text(
                    text = track.artist.ifBlank { "BOUNZE STUDIO" },
                    color = Color(0xFFD1DCE8),
                    fontFamily = tokens.bodyFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = 7.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }
        }
    }
}

private fun DrawScope.drawWalkmanTapeSprocket(
    center: Offset,
    packRadius: Float,
    hubRadius: Float,
    angleDeg: Float
) {
    // Wound dark-brown magnetic tape pack
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF1A0F0A),
                WalkmanHardwareColors.TapeBrown,
                Color(0xFF291710),
                Color(0xFF140C08)
            ),
            center = center,
            radius = packRadius
        ),
        radius = packRadius,
        center = center
    )
    // Fine wound tape layer sheen lines
    for (ring in 1..3) {
        val r = hubRadius + (packRadius - hubRadius) * (ring / 3.5f)
        drawCircle(
            color = Color(0x3AA67355),
            radius = r,
            center = center,
            style = Stroke(width = 0.7f)
        )
    }

    // Rotating 6-tooth white nylon cassette drive sprocket
    rotate(degrees = angleDeg, pivot = center) {
        drawCircle(
            color = WalkmanHardwareColors.NylonWhite,
            radius = hubRadius,
            center = center
        )
        drawCircle(
            color = Color(0xFF10161E),
            radius = hubRadius * 0.62f,
            center = center
        )
        // 6 distinct inward drive teeth
        for (tooth in 0 until 6) {
            val ang = (tooth * 60f) * PI / 180.0
            val p0 = Offset(
                center.x + cos(ang).toFloat() * hubRadius * 0.34f,
                center.y + sin(ang).toFloat() * hubRadius * 0.34f
            )
            val p1 = Offset(
                center.x + cos(ang).toFloat() * hubRadius * 0.88f,
                center.y + sin(ang).toFloat() * hubRadius * 0.88f
            )
            drawLine(
                color = WalkmanHardwareColors.NylonWhite,
                start = p0,
                end = p1,
                strokeWidth = (hubRadius * 0.24f).coerceAtLeast(1.8f),
                cap = StrokeCap.Butt
            )
        }
        // Subtle drive spindle notch indicator
        drawCircle(
            color = WalkmanHardwareColors.BrassMid,
            radius = hubRadius * 0.22f,
            center = center
        )
        drawCircle(
            color = WalkmanHardwareColors.LedAmber,
            radius = 1.6f,
            center = Offset(center.x, center.y - hubRadius * 0.82f)
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 2E. Translucent Polycarbonate Shell Overlay:
//     Shell Tint + Molded Internal Ribs + 4 Brass Screw Bosses + Specular Glare
// ─────────────────────────────────────────────────────────────────────────────

private fun DrawScope.drawClearPolycarbonateFrontShell(
    shellFill: Color,
    shellEdgeBright: Color,
    shellEdgeDeep: Color,
    ribHighlight: Color,
    glareDrift: Float,
    latchSlide: Float
) {
    val w = size.width
    val h = size.height
    val corner = CornerRadius(20.dp.toPx(), 20.dp.toPx())

    // 1. Translucent smoked-polycarbonate body tint (kept delicately clear so internals shine through!)
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                shellFill.copy(alpha = 0.24f),
                shellFill.copy(alpha = 0.11f),
                shellEdgeDeep.copy(alpha = 0.22f),
                shellFill.copy(alpha = 0.18f)
            ),
            start = Offset.Zero,
            end = Offset(w, h)
        ),
        cornerRadius = corner
    )

    // 2. Crisp Molded Internal Polycarbonate Stiffening Ribs & Wall Refraction Edges
    // Perimeter internal wall thickness rib
    drawRoundRect(
        color = ribHighlight.copy(alpha = 0.34f),
        topLeft = Offset(7.dp.toPx(), 7.dp.toPx()),
        size = Size(w - 14.dp.toPx(), h - 14.dp.toPx()),
        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
        style = Stroke(width = 1.5.dp.toPx())
    )

    // Horizontal internal molding partition rib separating cassette bay from mechanical drive bay
    val ribY = h * 0.655f
    drawLine(
        color = ribHighlight.copy(alpha = 0.42f),
        start = Offset(10.dp.toPx(), ribY),
        end = Offset(w - 10.dp.toPx(), ribY),
        strokeWidth = 2.0f
    )
    drawLine(
        color = Color(0x44000000),
        start = Offset(10.dp.toPx(), ribY + 2.2f),
        end = Offset(w - 10.dp.toPx(), ribY + 2.2f),
        strokeWidth = 1.4f
    )

    // Molded vertical internal structural gusset ribs near side walls
    listOf(w * 0.055f, w * 0.945f).forEach { rx ->
        for (i in 0 until 3) {
            val gy = h * (0.24f + i * 0.22f)
            drawLine(
                color = ribHighlight.copy(alpha = 0.36f),
                start = Offset(rx, gy),
                end = Offset(if (rx < w * 0.5f) rx + 10f else rx - 10f, gy),
                strokeWidth = 1.6f,
                cap = StrokeCap.Round
            )
        }
    }

    // 3. Diagonal Specular Glass Glare Reflection Sweep across Transparent Acrylic Shell
    val sweepShift = w * glareDrift
    val mainGlare = Path().apply {
        moveTo(w * 0.08f + sweepShift, 0f)
        lineTo(w * 0.32f + sweepShift, 0f)
        lineTo(w * 0.04f + sweepShift, h)
        lineTo(-w * 0.14f + sweepShift, h)
        close()
    }
    drawPath(
        path = mainGlare,
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0x36FFFFFF),
                Color(0x14FFFFFF),
                Color(0x02FFFFFF)
            ),
            start = Offset(w * 0.10f + sweepShift, 0f),
            end = Offset(w * 0.25f + sweepShift, h * 0.85f)
        )
    )
    // Secondary crisp narrow specular reflection streak
    val thinGlare = Path().apply {
        moveTo(w * 0.40f + sweepShift, 0f)
        lineTo(w * 0.45f + sweepShift, 0f)
        lineTo(w * 0.16f + sweepShift, h)
        lineTo(w * 0.11f + sweepShift, h)
        close()
    }
    drawPath(
        path = thinGlare,
        brush = Brush.linearGradient(
            colors = listOf(Color(0x26FFFFFF), Color(0x05FFFFFF)),
            start = Offset(w * 0.42f + sweepShift, 0f),
            end = Offset(w * 0.14f + sweepShift, h)
        )
    )

    // 4. 4 Machined Brass Threaded Screw Bosses in All 4 Corners
    val bossInset = 13.dp.toPx()
    val bossCenters = listOf(
        Offset(bossInset, bossInset),
        Offset(w - bossInset, bossInset),
        Offset(bossInset, h - bossInset),
        Offset(w - bossInset, h - bossInset)
    )
    bossCenters.forEach { center ->
        // Translucent molded polycarbonate boss sleeve
        drawCircle(
            color = ribHighlight.copy(alpha = 0.45f),
            radius = 7.4.dp.toPx(),
            center = center,
            style = Stroke(width = 1.6.dp.toPx())
        )
        // Knurled machined brass threaded insert ring
        drawCircle(
            brush = Brush.sweepGradient(
                colors = listOf(
                    WalkmanHardwareColors.BrassDark,
                    WalkmanHardwareColors.BrassBright,
                    WalkmanHardwareColors.BrassMid,
                    WalkmanHardwareColors.BrassDark,
                    WalkmanHardwareColors.BrassBright
                ),
                center = center
            ),
            radius = 5.4.dp.toPx(),
            center = center
        )
        // Recessed stainless Phillips screw head
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, WalkmanHardwareColors.SteelMid, WalkmanHardwareColors.SteelDark),
                center = Offset(center.x - 1f, center.y - 1f),
                radius = 3.8.dp.toPx()
            ),
            radius = 3.3.dp.toPx(),
            center = center
        )
        val cross = 1.7.dp.toPx()
        drawLine(
            color = Color(0xFF1E293B),
            start = Offset(center.x - cross, center.y),
            end = Offset(center.x + cross, center.y),
            strokeWidth = 1.1.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFF1E293B),
            start = Offset(center.x, center.y - cross),
            end = Offset(center.x, center.y + cross),
            strokeWidth = 1.1.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // 5. Outer Refractive Polycarbonate Shell Rim Bevel
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                shellEdgeBright.copy(alpha = 0.88f),
                shellFill.copy(alpha = 0.55f),
                shellEdgeDeep.copy(alpha = 0.82f),
                shellEdgeBright.copy(alpha = 0.72f)
            ),
            start = Offset.Zero,
            end = Offset(w, h)
        ),
        style = Stroke(width = 3.0.dp.toPx()),
        cornerRadius = corner
    )

    // Subtle glowing seam highlight on right edge when side latch is unlatched
    if (latchSlide > 0.05f) {
        drawLine(
            color = WalkmanHardwareColors.LedAmber.copy(alpha = latchSlide * 0.75f),
            start = Offset(w - 2.dp.toPx(), h * 0.16f),
            end = Offset(w - 2.dp.toPx(), h * 0.84f),
            strokeWidth = 2.4.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 3. Interactive Tactile Mechanical Slide Switch Bezel Deck
//    (MEGA BASS / DOLBY NR / AVLS / TINT)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun WalkmanMechanicalSwitchBezel(
    megaBassEnabled: Boolean,
    dolbyNrEnabled: Boolean,
    avlsEnabled: Boolean,
    activeTint: WalkmanShellTint,
    tintIndex: Int,
    onToggleMegaBass: () -> Unit,
    onToggleDolbyNr: () -> Unit,
    onToggleAvls: () -> Unit,
    onCycleTint: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF1A222D), Color(0xFF10151D), Color(0xFF0A0E14))
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        activeTint.shellEdgeBright.copy(alpha = 0.45f),
                        Color(0x33CBD5E1),
                        activeTint.shellEdgeBright.copy(alpha = 0.45f)
                    )
                ),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 7.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WalkmanBinarySlideSwitch(
            label = "MEGA BASS",
            isOn = megaBassEnabled,
            activeColor = WalkmanHardwareColors.LedAmber,
            onToggle = onToggleMegaBass,
            modifier = Modifier.weight(1f)
        )
        WalkmanBinarySlideSwitch(
            label = "DOLBY NR",
            isOn = dolbyNrEnabled,
            activeColor = WalkmanHardwareColors.LedCyan,
            onToggle = onToggleDolbyNr,
            modifier = Modifier.weight(1f)
        )
        WalkmanBinarySlideSwitch(
            label = "AVLS",
            isOn = avlsEnabled,
            activeColor = WalkmanHardwareColors.LedEmerald,
            onToggle = onToggleAvls,
            modifier = Modifier.weight(1f)
        )
        WalkmanTintCycleSwitch(
            activeTint = activeTint,
            tintIndex = tintIndex,
            onCycle = onCycleTint,
            modifier = Modifier.weight(1.08f)
        )
    }
}

@Composable
private fun WalkmanBinarySlideSwitch(
    label: String,
    isOn: Boolean,
    activeColor: Color,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val slideFrac by animateFloatAsState(
        targetValue = if (isOn) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessHigh),
        label = "walkmanSwitchSlide"
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(Color(0xFF131922))
            .border(
                width = 0.8.dp,
                color = if (isOn) activeColor.copy(alpha = 0.65f) else Color(0x3364748B),
                shape = RoundedCornerShape(7.dp)
            )
            .clickable(onClick = onToggle)
            .padding(horizontal = 5.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Label + Micro-LED dot
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(4.5.dp)
                    .clip(CircleShape)
                    .background(if (isOn) activeColor else Color(0xFF334155))
            )
            Text(
                text = label,
                color = if (isOn) Color.White else WalkmanHardwareColors.SilkscreenSubtle,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 6.sp,
                letterSpacing = 0.3.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Tactile Recessed Mechanical Slide Track + Ribbed Metallic Thumb
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
        ) {
            val w = size.width
            val h = size.height
            // Deep recessed switch channel
            drawRoundRect(
                color = Color(0xFF06080C),
                topLeft = Offset(0f, 1f),
                size = Size(w, h - 2f),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            // Subtle accent under-bar revealed when switched ON
            if (slideFrac > 0.05f) {
                drawRoundRect(
                    color = activeColor.copy(alpha = 0.55f * slideFrac),
                    topLeft = Offset(2f, 3f),
                    size = Size((w * 0.45f) * slideFrac, h - 6f),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
            }

            // Sliding knurled metallic switch cap
            val thumbW = w * 0.50f
            val thumbX = 1.5f + (w - thumbW - 3f) * slideFrac
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        WalkmanHardwareColors.SteelBright,
                        WalkmanHardwareColors.SteelMid,
                        WalkmanHardwareColors.SteelDark
                    )
                ),
                topLeft = Offset(thumbX, 2f),
                size = Size(thumbW, h - 4f),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
            // 3 tactile knurled grip ridges on slider thumb
            for (r in 1..3) {
                val gx = thumbX + thumbW * (r / 4f)
                drawLine(
                    color = Color(0xAA0F172A),
                    start = Offset(gx, 4f),
                    end = Offset(gx, h - 4f),
                    strokeWidth = 1.1f
                )
                drawLine(
                    color = Color(0x88FFFFFF),
                    start = Offset(gx + 1f, 4f),
                    end = Offset(gx + 1f, h - 4f),
                    strokeWidth = 0.7f
                )
            }
        }

        Text(
            text = if (isOn) "ON" else "OFF",
            color = if (isOn) activeColor else Color(0xFF64748B),
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 5.8.sp
        )
    }
}

@Composable
private fun WalkmanTintCycleSwitch(
    activeTint: WalkmanShellTint,
    tintIndex: Int,
    onCycle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val stepFrac by animateFloatAsState(
        targetValue = (tintIndex % WalkmanShellTint.entries.size) / 3f,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = Spring.StiffnessMedium),
        label = "walkmanTintStep"
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(Color(0xFF131922))
            .border(
                width = 0.9.dp,
                color = activeTint.switchAccent.copy(alpha = 0.75f),
                shape = RoundedCornerShape(7.dp)
            )
            .clickable(onClick = onCycle)
            .padding(horizontal = 5.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(4.5.dp)
                    .clip(CircleShape)
                    .background(activeTint.switchAccent)
            )
            Text(
                text = "TINT",
                color = Color.White,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 6.sp,
                letterSpacing = 0.4.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // 4-Position Polycarbonate Tint Selector Slide Track
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
        ) {
            val w = size.width
            val h = size.height
            drawRoundRect(
                color = Color(0xFF06080C),
                topLeft = Offset(0f, 1f),
                size = Size(w, h - 2f),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            // 4 color detent pips visible inside switch channel
            val tints = WalkmanShellTint.entries
            for (i in tints.indices) {
                val px = 7f + ((w - 14f) * (i / 3f))
                drawCircle(
                    color = tints[i].switchAccent.copy(alpha = 0.7f),
                    radius = 2.0f,
                    center = Offset(px, h * 0.5f)
                )
            }
            // Sliding tinted acrylic thumb cap
            val thumbW = w * 0.34f
            val thumbX = 1.5f + (w - thumbW - 3f) * stepFrac
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(activeTint.shellEdgeBright, activeTint.switchAccent, activeTint.shellEdgeDeep)
                ),
                topLeft = Offset(thumbX, 2f),
                size = Size(thumbW, h - 4f),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
            // Center grip notch
            drawLine(
                color = Color(0xCCFFFFFF),
                start = Offset(thumbX + thumbW * 0.5f, 4f),
                end = Offset(thumbX + thumbW * 0.5f, h - 4f),
                strokeWidth = 1.4f,
                cap = StrokeCap.Round
            )
        }

        Text(
            text = activeTint.shortCode,
            color = activeTint.switchAccent,
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 5.8.sp
        )
    }
}
