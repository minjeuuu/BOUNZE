/*
 * BOUNZE! Wurlitzer 1015 Bubbler-Inspired Art-Deco Chrome & Neon Jukebox Stage.
 * Licensed under the GNU General Public License v3.0 (see LICENSE and NOTICE).
 */
package com.example.orng.ui.studio

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.audio.AudioTelemetry
import com.example.orng.data.TrackEntity
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private enum class JukeboxNeonColorway(
    val label: String,
    val shortLabel: String,
    val tubePrimary: Color,
    val tubeSecondary: Color,
    val tubeHighlight: Color,
    val stainedRibA: Color,
    val stainedRibB: Color,
    val speakerLamp: Color,
    val cabinetWoodTop: Color,
    val cabinetWoodDeep: Color
) {
    WURLITZER_GOLD(
        label = "WURLITZER GOLD",
        shortLabel = "GOLD",
        tubePrimary = Color(0xFFFFB300),
        tubeSecondary = Color(0xFFFF3D4E),
        tubeHighlight = Color(0xFFFFF1B8),
        stainedRibA = Color(0xFFFFC947),
        stainedRibB = Color(0xFF2CE59B),
        speakerLamp = Color(0xFFFF9A2E),
        cabinetWoodTop = Color(0xFF4A2013),
        cabinetWoodDeep = Color(0xFF1D0B07)
    ),
    MIAMI_VICE(
        label = "MIAMI VICE",
        shortLabel = "MIAMI",
        tubePrimary = Color(0xFFFF2E97),
        tubeSecondary = Color(0xFF00F0FF),
        tubeHighlight = Color(0xFFFFC7EA),
        stainedRibA = Color(0xFF00E5FF),
        stainedRibB = Color(0xFFFF5E8E),
        speakerLamp = Color(0xFFFF3DA8),
        cabinetWoodTop = Color(0xFF28163A),
        cabinetWoodDeep = Color(0xFF10081B)
    ),
    TOKYO_CYBER(
        label = "TOKYO CYBER",
        shortLabel = "TOKYO",
        tubePrimary = Color(0xFF00E5FF),
        tubeSecondary = Color(0xFF7B5CFF),
        tubeHighlight = Color(0xFFD6FAFF),
        stainedRibA = Color(0xFFB6FF2E),
        stainedRibB = Color(0xFF00D4FF),
        speakerLamp = Color(0xFF00D8FF),
        cabinetWoodTop = Color(0xFF132238),
        cabinetWoodDeep = Color(0xFF080E18)
    ),
    VELVET_ROSE(
        label = "VELVET ROSE",
        shortLabel = "ROSE",
        tubePrimary = Color(0xFFFF6BA9),
        tubeSecondary = Color(0xFFFF9B54),
        tubeHighlight = Color(0xFFFFE0EE),
        stainedRibA = Color(0xFFFF8BC2),
        stainedRibB = Color(0xFFFFBD70),
        speakerLamp = Color(0xFFFF7A9E),
        cabinetWoodTop = Color(0xFF3E1826),
        cabinetWoodDeep = Color(0xFF1A0910)
    )
}

private class BubblerParticle(
    var progress: Float,     // 0f (bottom boiler) -> 1f (arch apex)
    val speed: Float,        // base upward speed
    val radiusFrac: Float,   // relative radius
    val wobblePhase: Float,  // lateral phase seed
    val wobbleFreq: Float,   // lateral frequency
    val lateralBias: Float,  // slight offset across tube width
    val isRightSide: Boolean
)

private val ChromeBright = Color(0xFFF3F6FC)
private val ChromeMid = Color(0xFFB3BCCB)
private val ChromeShadow = Color(0xFF424A59)
private val ChromeDeep = Color(0xFF1B1F27)
private val TitleStripCream = Color(0xFFFFF7E3)
private val TitleStripRed = Color(0xFFC62828)
private val TitleStripInk = Color(0xFF1F1612)

@Composable
fun BounzeStudioNeonJukeboxStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val latestTelemetry by rememberUpdatedState(telemetry)

    var selectedColorway by remember { mutableStateOf(JukeboxNeonColorway.WURLITZER_GOLD) }
    var creditsCount by remember { mutableIntStateOf(4) }
    var selectedSlotCode by remember { mutableStateOf("A-01") }
    var coinFlashAlpha by remember { mutableFloatStateOf(0f) }

    // Mechanical flip-card rack flip animation
    val flipAnim = remember { Animatable(0f) }
    // Subtle record tap shimmer
    var domeShimmer by remember { mutableFloatStateOf(0f) }

    // Animated colorway transitions
    val tubePrimary by animateColorAsState(selectedColorway.tubePrimary, tween(480), label = "tubePrimary")
    val tubeSecondary by animateColorAsState(selectedColorway.tubeSecondary, tween(480), label = "tubeSecondary")
    val tubeHighlight by animateColorAsState(selectedColorway.tubeHighlight, tween(480), label = "tubeHighlight")
    val stainedRibA by animateColorAsState(selectedColorway.stainedRibA, tween(480), label = "stainedRibA")
    val stainedRibB by animateColorAsState(selectedColorway.stainedRibB, tween(480), label = "stainedRibB")
    val speakerLamp by animateColorAsState(selectedColorway.speakerLamp, tween(480), label = "speakerLamp")
    val woodTop by animateColorAsState(selectedColorway.cabinetWoodTop, tween(480), label = "woodTop")
    val woodDeep by animateColorAsState(selectedColorway.cabinetWoodDeep, tween(480), label = "woodDeep")

    // Record-changer tonearm smoothly swings onto the 45 RPM vinyl when playing
    val tonearmEngagement by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessVeryLow
        ),
        label = "jukeboxTonearm"
    )

    // 45 RPM vinyl physics & 60fps champagne bubble simulation state
    var vinylAngleDeg by remember { mutableFloatStateOf(0f) }
    var vinylVelocityDegPerSec by remember { mutableFloatStateOf(if (isPlaying) 270f else 0f) }
    var clockSeconds by remember { mutableFloatStateOf(0f) }
    var bubbleRenderTick by remember { mutableIntStateOf(0) }

    // 36 physics-driven champagne air bubbles (18 left arch tube, 18 right arch tube)
    val bubbles = remember {
        List(36) { idx ->
            val isRight = idx >= 18
            val localIdx = idx % 18
            BubblerParticle(
                progress = (localIdx / 18f + (idx * 0.037f)) % 1f,
                speed = 0.14f + (localIdx % 5) * 0.034f,
                radiusFrac = 0.24f + (localIdx % 4) * 0.14f,
                wobblePhase = idx * 1.37f,
                wobbleFreq = 2.6f + (localIdx % 3) * 0.9f,
                lateralBias = (((idx * 7) % 11) - 5) * 0.065f,
                isRightSide = isRight
            )
        }
    }

    val artSeedColor = remember(track.artSeedColorHex) {
        parseJukeboxSafeHex(track.artSeedColorHex, Color(0xFFFFB300))
    }
    val artAccentColor = remember(track.artAccentColorHex) {
        parseJukeboxSafeHex(track.artAccentColorHex, Color(0xFFFF3D5A))
    }

    // 60fps master animation loop: 45 RPM motor inertia + rising champagne bubbles + sparkle decay
    LaunchedEffect(isPlaying) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) {
                    lastNanos = now
                    return@withFrameNanos
                }
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = now
                clockSeconds += dt

                val t = latestTelemetry
                // 45 RPM = 0.75 rev/sec = 270 deg/sec with realistic motor torque inertia
                val targetVel = if (isPlaying) 270f else 0f
                val accelRate = if (isPlaying) 3.4f else 2.1f
                vinylVelocityDegPerSec += (targetVel - vinylVelocityDegPerSec) * (dt * accelRate).coerceAtMost(1f)
                if (vinylVelocityDegPerSec > 0.2f) {
                    vinylAngleDeg = (vinylAngleDeg + vinylVelocityDegPerSec * dt) % 360f
                }

                // Champagne bubble buoyancy physics accelerated subtly by telemetry.beatPulse
                val beatBoost = 1f + t.beatPulse * 1.15f + t.bassEnergy * 0.45f
                val playSpeedMul = if (isPlaying) 1.0f else 0.45f
                for (b in bubbles) {
                    b.progress += b.speed * dt * beatBoost * playSpeedMul
                    if (b.progress >= 1f) {
                        b.progress -= 1f
                    }
                }
                bubbleRenderTick++

                if (coinFlashAlpha > 0.005f) {
                    coinFlashAlpha = (coinFlashAlpha - dt * 2.2f).coerceAtLeast(0f)
                }
                if (domeShimmer > 0.005f) {
                    domeShimmer = (domeShimmer - dt * 1.9f).coerceAtLeast(0f)
                }
            }
        }
    }

    val bassGlow = (0.28f + telemetry.bassEnergy * 0.52f + telemetry.subBassEnergy * 0.25f + telemetry.beatPulse * 0.22f)
        .coerceIn(0.22f, 1f)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A0810), woodDeep, Color(0xFF070508))
                )
            )
            .border(
                width = 1.4.dp,
                brush = Brush.verticalGradient(
                    listOf(ChromeMid.copy(alpha = 0.65f), tubePrimary.copy(alpha = 0.45f), ChromeShadow)
                ),
                shape = RoundedCornerShape(24.dp)
            )
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        val compact = maxWidth < 365.dp

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. MAIN CATHEDRAL ARCH JUKEBOX BODY (Outer Neon Bubbler Tubes + Fluted Chrome Pilasters + Crystal Vinyl Dome)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 318.dp else 348.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                // Architectural Jukebox Cathedral Frame + Twin Bubbler Tubes + Backlit Stained-Glass Ribs
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Touch tick so Compose redraws bubble positions every frame
                    val frameTick = bubbleRenderTick
                    drawJukeboxCathedralShell(
                        tubePrimary = tubePrimary,
                        tubeSecondary = tubeSecondary,
                        tubeHighlight = tubeHighlight,
                        stainedRibA = stainedRibA,
                        stainedRibB = stainedRibB,
                        woodTop = woodTop,
                        woodDeep = woodDeep,
                        beatPulse = telemetry.beatPulse,
                        midEnergy = telemetry.midEnergy,
                        fftBins = telemetry.fftBins,
                        clockSec = clockSeconds,
                        bubbles = bubbles,
                        frameTick = frameTick
                    )
                }

                // Art-Deco Winged Crown Emblem at Arch Apex
                JukeboxWingedCrownBadge(
                    tubePrimary = tubePrimary,
                    tubeHighlight = tubeHighlight,
                    beatPulse = telemetry.beatPulse,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp)
                )

                // Center Crystal Viewing Dome with Spinning 45 RPM Vinyl + AsyncImage + Record-Changer Tonearm
                JukeboxCrystalVinylDome(
                    track = track,
                    artSeedColor = artSeedColor,
                    artAccentColor = artAccentColor,
                    tubePrimary = tubePrimary,
                    tubeSecondary = tubeSecondary,
                    vinylAngleDeg = vinylAngleDeg,
                    tonearmEngagement = tonearmEngagement,
                    beatPulse = telemetry.beatPulse,
                    domeShimmer = domeShimmer,
                    isPlaying = isPlaying,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = if (compact) 58.dp else 64.dp)
                        .size(if (compact) 168.dp else 184.dp),
                    onDomeTap = {
                        domeShimmer = 1f
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                )

                // Lower Backlit Mechanical Flip-Card Title Strip Selector Rack + 25¢ Hi-Res Coin Escutcheon
                JukeboxTitleStripAndCoinBay(
                    track = track,
                    selectedSlotCode = selectedSlotCode,
                    creditsCount = creditsCount,
                    coinFlashAlpha = coinFlashAlpha,
                    flipProgress = flipAnim.value,
                    tubePrimary = tubePrimary,
                    tubeSecondary = tubeSecondary,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = if (compact) 28.dp else 34.dp, vertical = 6.dp),
                    onFlipCardTap = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val codes = listOf("A-01", "A-04", "B-02", "C-07")
                        val nextIdx = (codes.indexOf(selectedSlotCode) + 1) % codes.size
                        selectedSlotCode = codes[nextIdx]
                        scope.launch {
                            flipAnim.snapTo(0f)
                            flipAnim.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(360, easing = FastOutSlowInEasing)
                            )
                            flipAnim.snapTo(0f)
                        }
                    },
                    onInsertCoin = {
                        creditsCount = (creditsCount + 1).coerceAtMost(99)
                        coinFlashAlpha = 1f
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                )
            }

            // 2. LOWER ART-DECO LOUVERED SPEAKER GRILLE WITH BASS-SYNCED INCANDESCENT LAMP GLOW
            JukeboxArtDecoSpeakerGrille(
                speakerLamp = speakerLamp,
                tubePrimary = tubePrimary,
                tubeSecondary = tubeSecondary,
                woodTop = woodTop,
                woodDeep = woodDeep,
                bassGlow = bassGlow,
                fftBins = telemetry.fftBins,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 86.dp else 94.dp)
            )

            // 3. INTERACTIVE NEON COLORWAY SWITCHER (WURLITZER GOLD / MIAMI VICE / TOKYO CYBER / VELVET ROSE)
            JukeboxNeonColorwayBar(
                selected = selectedColorway,
                onSelect = { colorway ->
                    selectedColorway = colorway
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            )
        }
    }
}

private fun DrawScope.drawJukeboxCathedralShell(
    tubePrimary: Color,
    tubeSecondary: Color,
    tubeHighlight: Color,
    stainedRibA: Color,
    stainedRibB: Color,
    woodTop: Color,
    woodDeep: Color,
    beatPulse: Float,
    midEnergy: Float,
    fftBins: List<Float>,
    clockSec: Float,
    bubbles: List<BubblerParticle>,
    frameTick: Int
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f

    // Cathedral arch geometry
    val archRadius = min(w * 0.485f, h * 0.44f)
    val archCenterY = archRadius + 6.dp.toPx()
    val leftEdge = cx - archRadius
    val rightEdge = cx + archRadius
    val baseBottomY = h - 2.dp.toPx()

    // Outer ambient neon wall wash behind the jukebox arch
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                tubePrimary.copy(alpha = 0.24f + beatPulse * 0.16f),
                tubeSecondary.copy(alpha = 0.10f),
                Color.Transparent
            ),
            center = Offset(cx, archCenterY * 0.92f),
            radius = archRadius * 1.28f
        ),
        radius = archRadius * 1.28f,
        center = Offset(cx, archCenterY * 0.92f)
    )

    // Cathedral Silhouette Path (semicircular arch + straight mahogany/chrome pilasters)
    val archPath = Path().apply {
        moveTo(leftEdge, baseBottomY)
        lineTo(leftEdge, archCenterY)
        arcTo(
            rect = Rect(leftEdge, archCenterY - archRadius, rightEdge, archCenterY + archRadius),
            startAngleDegrees = 180f,
            sweepAngleDegrees = 180f,
            forceMoveTo = false
        )
        lineTo(rightEdge, baseBottomY)
        close()
    }

    // 1. Mahogany / Ebony Cabinet Interior + Vertical Woodgrain
    clipPath(archPath) {
        drawRect(
            brush = Brush.verticalGradient(
                listOf(woodTop, woodDeep, Color(0xFF0C0605)),
                startY = archCenterY - archRadius,
                endY = baseBottomY
            )
        )
        // Subtle procedural mahogany woodgrain lines
        val grainStep = 6.dp.toPx()
        var gx = leftEdge
        var gIdx = 0
        while (gx < rightEdge) {
            val alpha = if (gIdx % 3 == 0) 0.08f else 0.035f
            drawLine(
                color = Color.Black.copy(alpha = alpha),
                start = Offset(gx, archCenterY - archRadius),
                end = Offset(gx, baseBottomY),
                strokeWidth = 1.4f
            )
            gx += grainStep
            gIdx++
        }

        // 2. Inner Backlit Stained-Glass Arch Ribs (radial Art-Deco cathedral fan)
        val ribOuterR = archRadius * 0.87f
        val ribInnerR = archRadius * 0.62f
        val ribSegments = 12
        val sweepPerSeg = 180f / ribSegments
        for (i in 0 until ribSegments) {
            val startDeg = 180f + i * sweepPerSeg
            val binVal = if (fftBins.isNotEmpty()) {
                fftBins[(i * 2) % fftBins.size].coerceIn(0f, 1f)
            } else {
                0.35f + 0.25f * sin(clockSec * 2.5f + i)
            }
            val ribColor = if (i % 2 == 0) stainedRibA else stainedRibB
            val ribAlpha = (0.36f + midEnergy * 0.24f + binVal * 0.34f).coerceIn(0.25f, 0.92f)

            drawArc(
                color = ribColor.copy(alpha = ribAlpha),
                startAngle = startDeg + 1.2f,
                sweepAngle = sweepPerSeg - 2.4f,
                useCenter = false,
                topLeft = Offset(cx - ribOuterR, archCenterY - ribOuterR),
                size = Size(ribOuterR * 2f, ribOuterR * 2f),
                style = Stroke(width = (ribOuterR - ribInnerR) * 0.55f, cap = StrokeCap.Butt)
            )
            // Chrome lead-came divider between stained-glass segments
            val rad = startDeg * (PI / 180.0)
            drawLine(
                color = ChromeMid.copy(alpha = 0.72f),
                start = Offset(cx + cos(rad).toFloat() * ribInnerR, archCenterY + sin(rad).toFloat() * ribInnerR),
                end = Offset(cx + cos(rad).toFloat() * (ribOuterR + 4f), archCenterY + sin(rad).toFloat() * (ribOuterR + 4f)),
                strokeWidth = 2.2f
            )
        }
    }

    // 3. Heavy Fluted Polished Chrome Pilasters & Outer Arch Rim
    val pilasterWidth = 17.dp.toPx()
    val tubeWidth = 11.dp.toPx()
    val tubeInset = 4.5.dp.toPx()

    // Chrome structural shell backing
    drawPath(
        path = archPath,
        brush = Brush.horizontalGradient(
            listOf(ChromeShadow, ChromeBright, ChromeMid, ChromeBright, ChromeShadow),
            startX = leftEdge,
            endX = rightEdge
        ),
        style = Stroke(width = pilasterWidth, join = StrokeJoin.Round)
    )

    // Recessed dark glass housing channel inside the chrome pilasters
    val glassCenterR = archRadius - tubeInset
    val leftTubeX = cx - glassCenterR
    val rightTubeX = cx + glassCenterR

    val fullTubePath = Path().apply {
        moveTo(leftTubeX, baseBottomY - 6.dp.toPx())
        lineTo(leftTubeX, archCenterY)
        arcTo(
            rect = Rect(leftTubeX, archCenterY - glassCenterR, rightTubeX, archCenterY + glassCenterR),
            startAngleDegrees = 180f,
            sweepAngleDegrees = 180f,
            forceMoveTo = false
        )
        lineTo(rightTubeX, baseBottomY - 6.dp.toPx())
    }

    // Dark tube trough
    drawPath(
        path = fullTubePath,
        color = Color(0xFF140D12),
        style = Stroke(width = tubeWidth + 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // 4. Twin Curved Outer Glass Neon Liquid Tubes (glowing amber/magenta/cyan liquid)
    val liquidPulse = 0.80f + beatPulse * 0.20f
    // Outer soft neon bloom
    drawPath(
        path = fullTubePath,
        brush = Brush.verticalGradient(
            listOf(
                tubeSecondary.copy(alpha = 0.42f * liquidPulse),
                tubePrimary.copy(alpha = 0.48f * liquidPulse),
                tubeSecondary.copy(alpha = 0.42f * liquidPulse)
            ),
            startY = archCenterY - glassCenterR,
            endY = baseBottomY
        ),
        style = Stroke(width = tubeWidth + 9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Core glowing glass liquid column
    drawPath(
        path = fullTubePath,
        brush = Brush.verticalGradient(
            listOf(
                tubeHighlight.copy(alpha = 0.92f),
                tubePrimary.copy(alpha = 0.96f),
                tubeSecondary.copy(alpha = 0.92f),
                tubePrimary.copy(alpha = 0.94f)
            ),
            startY = archCenterY - glassCenterR,
            endY = baseBottomY
        ),
        style = Stroke(width = tubeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Specular glass highlight streak along outer edge of neon tube
    drawPath(
        path = fullTubePath,
        color = Color.White.copy(alpha = 0.36f),
        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // 5. Continuously Rising Animated Champagne Air Bubbles inside both curved glass tubes!
    // Parametric mapping: progress 0.0 -> 0.56 climbs vertical pilaster, 0.56 -> 1.0 curves up to arch apex!
    val colBottomY = baseBottomY - 12.dp.toPx()
    val colHeight = (colBottomY - archCenterY).coerceAtLeast(10f)
    val arcSplit = 0.56f
    val maxBubbleR = tubeWidth * 0.34f
    val beatScale = 1f + beatPulse * 0.22f

    // Prevent unused warning on frameTick while guaranteeing redraw dependency
    val microDrift = (frameTick % 2) * 0.0001f

    for (b in bubbles) {
        val p = (b.progress + microDrift).coerceIn(0f, 1f)
        val wobble = sin(clockSec * b.wobbleFreq + b.wobblePhase) * (tubeWidth * 0.18f) +
            b.lateralBias * tubeWidth

        val pos: Offset = if (p <= arcSplit) {
            val tCol = p / arcSplit
            val y = colBottomY - tCol * colHeight
            val baseX = if (b.isRightSide) rightTubeX else leftTubeX
            Offset(baseX + wobble, y)
        } else {
            val tArc = (p - arcSplit) / (1f - arcSplit)
            // Left tube curves 180° -> 270° (top apex); Right tube curves 0° -> -90° (top apex)
            val angleDeg = if (b.isRightSide) {
                0f - tArc * 86f
            } else {
                180f + tArc * 86f
            }
            val rad = angleDeg * (PI / 180.0)
            val rWobbled = glassCenterR + wobble * 0.7f
            Offset(
                cx + cos(rad).toFloat() * rWobbled,
                archCenterY + sin(rad).toFloat() * rWobbled
            )
        }

        // Fade smoothly as bubbles spawn at boiler & pop near crown apex
        val edgeFade = when {
            p < 0.08f -> p / 0.08f
            p > 0.90f -> (1f - p) / 0.10f
            else -> 1f
        }.coerceIn(0f, 1f)

        val bubbleR = (maxBubbleR * b.radiusFrac * beatScale).coerceAtLeast(1.6.dp.toPx())

        // Translucent champagne bubble body
        drawCircle(
            color = tubeHighlight.copy(alpha = 0.55f * edgeFade),
            radius = bubbleR,
            center = pos
        )
        // Bright bubble meniscus rim
        drawCircle(
            color = Color.White.copy(alpha = 0.85f * edgeFade),
            radius = bubbleR,
            center = pos,
            style = Stroke(width = 1.1f)
        )
        // Crisp upper-left specular sparkle dot
        drawCircle(
            color = Color.White.copy(alpha = 0.95f * edgeFade),
            radius = bubbleR * 0.34f,
            center = Offset(pos.x - bubbleR * 0.32f, pos.y - bubbleR * 0.32f)
        )
    }

    // 6. Decorative Fluted Chrome Clamps / Art-Deco Rib Collars gripping the Bubbler Tubes
    val clampYs = listOf(archCenterY + colHeight * 0.18f, archCenterY + colHeight * 0.58f, colBottomY - 2.dp.toPx())
    val clampW = pilasterWidth * 1.15f
    val clampH = 7.dp.toPx()
    for (cy in clampYs) {
        for (tx in listOf(leftTubeX, rightTubeX)) {
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(ChromeBright, ChromeMid, ChromeShadow)),
                topLeft = Offset(tx - clampW * 0.5f, cy - clampH * 0.5f),
                size = Size(clampW, clampH),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
            drawLine(
                color = ChromeDeep.copy(alpha = 0.7f),
                start = Offset(tx - clampW * 0.44f, cy),
                end = Offset(tx + clampW * 0.44f, cy),
                strokeWidth = 1.2f
            )
        }
    }

    // Inner Polished Chrome Arch Inner Bezel Trim
    val innerTrimR = archRadius * 0.61f
    drawArc(
        brush = Brush.linearGradient(
            listOf(ChromeBright, ChromeShadow, ChromeBright),
            start = Offset(cx - innerTrimR, archCenterY - innerTrimR),
            end = Offset(cx + innerTrimR, archCenterY)
        ),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(cx - innerTrimR, archCenterY - innerTrimR),
        size = Size(innerTrimR * 2f, innerTrimR * 2f),
        style = Stroke(width = 3.5.dp.toPx())
    )
}

@Composable
private fun JukeboxWingedCrownBadge(
    tubePrimary: Color,
    tubeHighlight: Color,
    beatPulse: Float,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current

    Box(
        modifier = modifier
            .width(126.dp)
            .height(34.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.52f

            // Art-Deco stepped chrome sunburst wings (3 tiered bars left & right)
            for (tier in 0..2) {
                val halfSpan = size.width * (0.48f - tier * 0.08f)
                val barY = cy - 6.dp.toPx() + tier * 5.dp.toPx()
                val barH = 3.2.dp.toPx()
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(ChromeShadow, ChromeBright, ChromeMid, ChromeBright, ChromeShadow),
                        startX = cx - halfSpan,
                        endX = cx + halfSpan
                    ),
                    topLeft = Offset(cx - halfSpan, barY),
                    size = Size(halfSpan * 2f, barH),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
            }

            // Central Crown Shield Crest
            val shieldW = 64.dp.toPx()
            val shieldH = 22.dp.toPx()
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(ChromeBright, ChromeMid, ChromeShadow)
                ),
                topLeft = Offset(cx - shieldW * 0.5f, cy - shieldH * 0.5f),
                size = Size(shieldW, shieldH),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
            )
            // Backlit Neon Crest Jewel Interior
            drawRoundRect(
                brush = Brush.radialGradient(
                    listOf(
                        tubeHighlight.copy(alpha = 0.85f + beatPulse * 0.15f),
                        tubePrimary.copy(alpha = 0.90f),
                        Color(0xFF280D14)
                    ),
                    center = Offset(cx, cy),
                    radius = shieldW * 0.52f
                ),
                topLeft = Offset(cx - shieldW * 0.44f, cy - shieldH * 0.38f),
                size = Size(shieldW * 0.88f, shieldH * 0.76f),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
        }

        Text(
            text = "1015 HI-RES",
            color = Color(0xFF1A0A08),
            fontSize = 8.sp,
            fontWeight = FontWeight.Black,
            fontFamily = tokens.monoFont,
            letterSpacing = 0.9.sp
        )
    }
}

@Composable
private fun JukeboxCrystalVinylDome(
    track: TrackEntity,
    artSeedColor: Color,
    artAccentColor: Color,
    tubePrimary: Color,
    tubeSecondary: Color,
    vinylAngleDeg: Float,
    tonearmEngagement: Float,
    beatPulse: Float,
    domeShimmer: Float,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    onDomeTap: () -> Unit
) {
    BoxWithConstraints(
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onDomeTap),
        contentAlignment = Alignment.Center
    ) {
        val domeSize = min(maxWidth.value, maxHeight.value).dp
        val recordSize = domeSize * 0.80f
        val artLabelSize = recordSize * 0.47f

        // 1. Dark Velvet Showcase Chamber + Chrome Platter Rim + Rotating Glossy 45 RPM Vinyl Grooves
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val domeR = size.minDimension * 0.495f
            val vinylR = domeR * 0.80f

            // Crystal Dome Showcase Chamber Dark Velvet Backdrop
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        Color(0xFF271822),
                        Color(0xFF120B12),
                        Color(0xFF070508)
                    ),
                    center = Offset(cx, cy - domeR * 0.25f),
                    radius = domeR * 1.15f
                ),
                radius = domeR,
                center = Offset(cx, cy)
            )

            // Twin warm tungsten showcase spotlights glowing inside top of dome
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(tubePrimary.copy(alpha = 0.32f + beatPulse * 0.16f), Color.Transparent),
                    center = Offset(cx - domeR * 0.56f, cy - domeR * 0.52f),
                    radius = domeR * 0.48f
                ),
                radius = domeR * 0.48f,
                center = Offset(cx - domeR * 0.56f, cy - domeR * 0.52f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(tubeSecondary.copy(alpha = 0.28f + beatPulse * 0.14f), Color.Transparent),
                    center = Offset(cx + domeR * 0.56f, cy - domeR * 0.52f),
                    radius = domeR * 0.48f
                ),
                radius = domeR * 0.48f,
                center = Offset(cx + domeR * 0.56f, cy - domeR * 0.52f)
            )

            // Chrome Mechanical Platter Bezel underneath vinyl
            drawCircle(
                brush = Brush.sweepGradient(
                    listOf(ChromeShadow, ChromeBright, ChromeMid, ChromeShadow, ChromeBright, ChromeShadow),
                    center = Offset(cx, cy)
                ),
                radius = vinylR + 4.dp.toPx(),
                center = Offset(cx, cy)
            )

            // Glossy 45 RPM Black Vinyl Disc
            drawCircle(
                color = Color(0xFF0B0B0E),
                radius = vinylR,
                center = Offset(cx, cy)
            )

            // Anisotropic Vinyl Sheen (subtly wobbles with rotation for real studio lighting feel)
            rotate(degrees = 26f + sin(vinylAngleDeg * (PI / 180.0)).toFloat() * 3.5f, pivot = Offset(cx, cy)) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        0.00f to Color.White.copy(alpha = 0.02f),
                        0.12f to Color.White.copy(alpha = 0.22f + domeShimmer * 0.20f),
                        0.22f to Color.White.copy(alpha = 0.03f),
                        0.50f to Color.White.copy(alpha = 0.02f),
                        0.62f to Color.White.copy(alpha = 0.19f + domeShimmer * 0.18f),
                        0.72f to Color.White.copy(alpha = 0.03f),
                        1.00f to Color.White.copy(alpha = 0.02f),
                        center = Offset(cx, cy)
                    ),
                    radius = vinylR,
                    center = Offset(cx, cy)
                )
            }

            // Fine Concentric 45 RPM Pressing Micro-Grooves
            val grooveCount = 16
            val grooveStartR = vinylR * 0.52f
            val grooveEndR = vinylR * 0.96f
            val grooveStep = (grooveEndR - grooveStartR) / grooveCount
            for (g in 0 until grooveCount) {
                val gr = grooveStartR + g * grooveStep
                val isTrackBreak = g == 5 || g == 11
                drawCircle(
                    color = if (isTrackBreak) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.065f),
                    radius = gr,
                    center = Offset(cx, cy),
                    style = Stroke(width = if (isTrackBreak) 1.3f else 0.7f)
                )
            }
        }

        // 2. Large Center Album Artwork Disc (Spinning at 45 RPM with AsyncImage)
        Box(
            modifier = Modifier
                .size(artLabelSize)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(listOf(artSeedColor, artAccentColor, Color(0xFF1A0D10)))
                )
                .border(1.5.dp, Color(0xFFFFE0A3).copy(alpha = 0.85f), CircleShape)
                .graphicsLayer {
                    rotationZ = vinylAngleDeg
                },
            contentAlignment = Alignment.Center
        ) {
            if (!track.artUri.isNullOrBlank()) {
                AsyncImage(
                    model = track.artUri,
                    contentDescription = "Jukebox 45 RPM album artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Classic Vintage 45 RPM Paper Record Label fallback
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.minDimension * 0.5f
                    drawCircle(
                        color = Color(0xFFFFF4D6).copy(alpha = 0.25f),
                        radius = r * 0.78f,
                        style = Stroke(width = 2f)
                    )
                    drawLine(
                        color = Color(0xFFFFE8A6).copy(alpha = 0.7f),
                        start = Offset(size.width * 0.14f, size.height * 0.5f),
                        end = Offset(size.width * 0.86f, size.height * 0.5f),
                        strokeWidth = 2.4f
                    )
                }
            }
        }

        // 3. Chrome Center Spindle + Articulated Record-Changer Tonearm + Crystal Dome Glass Glare
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val domeR = size.minDimension * 0.495f

            // Machined Chrome 45 RPM Center Spindle & Spider Collar
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(ChromeBright, ChromeMid, ChromeDeep),
                    center = Offset(cx - 2f, cy - 2f),
                    radius = 9.dp.toPx()
                ),
                radius = 7.5.dp.toPx(),
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color(0xFF181C24),
                radius = 2.8.dp.toPx(),
                center = Offset(cx, cy)
            )

            // Articulated Chrome Record-Changer Tonearm (pivots from upper-right dome wall onto record!)
            val pivot = Offset(cx + domeR * 0.72f, cy - domeR * 0.52f)
            // Park angle = 4° (resting outside platter), Playing angle = 29° (tracking 45 RPM groove)
            val armAngleDeg = 4f + tonearmEngagement * 26f + (if (isPlaying) sin(vinylAngleDeg * 0.04f) * 0.6f else 0f)

            // Tonearm Pivot Gimbal Housing
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(ChromeBright, ChromeMid, ChromeShadow),
                    center = Offset(pivot.x - 2f, pivot.y - 2f),
                    radius = 12.dp.toPx()
                ),
                radius = 10.dp.toPx(),
                center = pivot
            )
            drawCircle(
                color = ChromeDeep,
                radius = 4.dp.toPx(),
                center = pivot
            )

            rotate(degrees = armAngleDeg, pivot = pivot) {
                val armLength = domeR * 0.94f
                val headEnd = Offset(pivot.x - armLength * 0.14f, pivot.y + armLength)

                // Soft shadow beneath tonearm
                val shadowArm = Path().apply {
                    moveTo(pivot.x + 2.5f, pivot.y + 3f)
                    quadraticTo(
                        pivot.x + 8.dp.toPx(),
                        pivot.y + armLength * 0.56f,
                        headEnd.x + 2.5f,
                        headEnd.y + 3f
                    )
                }
                drawPath(
                    path = shadowArm,
                    color = Color.Black.copy(alpha = 0.52f),
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                )

                // Curved Chrome S-Tube Tonearm
                val armPath = Path().apply {
                    moveTo(pivot.x, pivot.y)
                    quadraticTo(
                        pivot.x + 6.dp.toPx(),
                        pivot.y + armLength * 0.55f,
                        headEnd.x,
                        headEnd.y
                    )
                }
                drawPath(
                    path = armPath,
                    brush = Brush.linearGradient(
                        listOf(ChromeBright, ChromeMid, ChromeBright),
                        start = pivot,
                        end = headEnd
                    ),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )

                // Vintage Red-Jeweled Art-Deco Cobra Headshell Cartridge
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFFFF5252), Color(0xFFB71C1C))
                    ),
                    topLeft = Offset(headEnd.x - 6.dp.toPx(), headEnd.y - 5.dp.toPx()),
                    size = Size(11.dp.toPx(), 16.dp.toPx()),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                drawRoundRect(
                    color = ChromeBright.copy(alpha = 0.85f),
                    topLeft = Offset(headEnd.x - 6.dp.toPx(), headEnd.y - 5.dp.toPx()),
                    size = Size(11.dp.toPx(), 16.dp.toPx()),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    style = Stroke(width = 1.2f)
                )

                // Glowing stylus tracking point when engaged
                if (tonearmEngagement > 0.72f) {
                    drawCircle(
                        color = tubePrimary.copy(alpha = 0.85f),
                        radius = 2.4.dp.toPx(),
                        center = Offset(headEnd.x - 1.dp.toPx(), headEnd.y + 9.dp.toPx())
                    )
                }
            }

            // Curved Crystal Viewing Dome Specular Highlight Arc
            drawArc(
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.26f + domeShimmer * 0.22f),
                        Color.White.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    start = Offset(cx - domeR * 0.7f, cy - domeR * 0.8f),
                    end = Offset(cx + domeR * 0.2f, cy + domeR * 0.2f)
                ),
                startAngle = 195f,
                sweepAngle = 110f,
                useCenter = true,
                topLeft = Offset(cx - domeR * 0.94f, cy - domeR * 0.94f),
                size = Size(domeR * 1.88f, domeR * 1.88f)
            )

            // Outer Heavy Chrome Viewing Dome Bezel Ring
            drawCircle(
                brush = Brush.linearGradient(
                    listOf(ChromeBright, ChromeShadow, ChromeBright, ChromeMid),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                ),
                radius = domeR - 2.dp.toPx(),
                center = Offset(cx, cy),
                style = Stroke(width = 4.5.dp.toPx())
            )
        }
    }
}

@Composable
private fun JukeboxTitleStripAndCoinBay(
    track: TrackEntity,
    selectedSlotCode: String,
    creditsCount: Int,
    coinFlashAlpha: Float,
    flipProgress: Float,
    tubePrimary: Color,
    tubeSecondary: Color,
    modifier: Modifier = Modifier,
    onFlipCardTap: () -> Unit,
    onInsertCoin: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val flipScaleY = 1f - sin(flipProgress * PI).toFloat() * 0.82f
    val codecMeta = remember(track.codec, track.sampleRateHz, track.bitDepth) {
        val c = track.codec.ifBlank { "FLAC" }.uppercase()
        val khz = (track.sampleRateHz.takeIf { it > 0 } ?: 48000) / 1000
        val bd = track.bitDepth.takeIf { it > 0 } ?: 24
        "$c · ${khz}kHz/${bd}B"
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.verticalGradient(listOf(Color(0xFF282D38), Color(0xFF14171F)))
            )
            .border(
                width = 1.4.dp,
                brush = Brush.horizontalGradient(listOf(ChromeShadow, ChromeBright, ChromeShadow)),
                shape = RoundedCornerShape(10.dp)
            )
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Backlit Vintage Diner Mechanical Flip-Card Title Strip Rack
        Column(
            modifier = Modifier
                .weight(1f)
                .graphicsLayer {
                    scaleY = flipScaleY.coerceAtLeast(0.15f)
                }
                .clip(RoundedCornerShape(6.dp))
                .background(
                    Brush.verticalGradient(listOf(TitleStripCream, Color(0xFFF3E2BC)))
                )
                .border(1.2.dp, TitleStripRed, RoundedCornerShape(6.dp))
                .clickable(onClick = onFlipCardTap)
                .padding(horizontal = 7.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // Top Diner Strip Row: Selection Code Badge + Track Title
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(TitleStripRed)
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = selectedSlotCode,
                        color = TitleStripCream,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = tokens.monoFont
                    )
                }

                Text(
                    text = track.title.ifBlank { "MIDNIGHT JUKEBOX" }.uppercase(),
                    color = TitleStripInk,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                    softWrap = false,
                )
            }

            // Classic Diner Red Arrow Rule Divider
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.5.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(TitleStripRed, Color(0xFFFF6E40), TitleStripRed)
                        )
                    )
            )

            // Bottom Diner Strip Row: Artist + Hi-Res Codec Tag
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = track.artist.ifBlank { "BOUNZE ORCHESTRA" },
                    color = Color(0xFF4E2318),
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontStyle = FontStyle.Italic,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                    softWrap = false,
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = codecMeta,
                    color = TitleStripRed,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = tokens.monoFont
                )
            }
        }

        // Right: Chrome Coin-Slot Escutcheon ("25¢ HI-RES")
        Column(
            modifier = Modifier
                .width(66.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            lerp(ChromeBright, tubePrimary, coinFlashAlpha * 0.45f),
                            ChromeMid,
                            ChromeShadow
                        )
                    )
                )
                .border(1.dp, ChromeBright.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
                .clickable(onClick = onInsertCoin)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "25¢ HI-RES",
                color = Color(0xFF14171F),
                fontSize = 7.2.sp,
                fontWeight = FontWeight.Black,
                fontFamily = tokens.monoFont,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )

            // Recessed vertical coin slot slit
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .height(10.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF1A1E26))
                    .border(0.8.dp, ChromeBright.copy(alpha = 0.65f), RoundedCornerShape(3.dp)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(7.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(
                            if (coinFlashAlpha > 0.1f) tubePrimary else Color(0xFF040507)
                        )
                )
            }

            Text(
                text = "CR ${creditsCount.toString().padStart(2, '0')}",
                color = if (coinFlashAlpha > 0.1f) Color(0xFF7A0C1E) else Color(0xFF202530),
                fontSize = 7.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = tokens.monoFont
            )
        }
    }
}

@Composable
private fun JukeboxArtDecoSpeakerGrille(
    speakerLamp: Color,
    tubePrimary: Color,
    tubeSecondary: Color,
    woodTop: Color,
    woodDeep: Color,
    bassGlow: Float,
    fftBins: List<Float>,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp, topStart = 8.dp, topEnd = 8.dp))
            .border(
                width = 1.5.dp,
                brush = Brush.horizontalGradient(listOf(ChromeShadow, ChromeBright, ChromeMid, ChromeBright, ChromeShadow)),
                shape = RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp, topStart = 8.dp, topEnd = 8.dp)
            )
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.52f

        // 1. Mahogany Speaker Cabinet Enclosure
        drawRect(
            brush = Brush.verticalGradient(listOf(woodTop, woodDeep, Color(0xFF0A0505)))
        )

        // 2. Central Acoustic Grille Opening with Bass-Synced Incandescent Vacuum-Lamp Glow
        val grillePadX = w * 0.12f
        val grillePadY = 8.dp.toPx()
        val grilleW = w - grillePadX * 2f
        val grilleH = h - grillePadY * 2f

        drawRoundRect(
            color = Color(0xFF140B0A),
            topLeft = Offset(grillePadX, grillePadY),
            size = Size(grilleW, grilleH),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
        )

        // Warm incandescent lamp aura pulsing directly with telemetry.bassEnergy
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFF0C4).copy(alpha = (0.45f + bassGlow * 0.45f).coerceIn(0f, 1f)),
                    speakerLamp.copy(alpha = (0.42f + bassGlow * 0.42f).coerceIn(0f, 0.95f)),
                    tubeSecondary.copy(alpha = 0.24f * bassGlow),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = grilleW * 0.55f
            ),
            topLeft = Offset(grillePadX, grillePadY),
            size = Size(grilleW, grilleH)
        )

        // Woven Golden Acoustic Grille Cloth Texture
        val clothStep = 5.dp.toPx()
        var clothX = grillePadX + clothStep
        while (clothX < grillePadX + grilleW) {
            drawLine(
                color = Color(0xFF281510).copy(alpha = 0.45f),
                start = Offset(clothX, grillePadY),
                end = Offset(clothX, grillePadY + grilleH),
                strokeWidth = 1f
            )
            clothX += clothStep
        }

        // Subtle FFT reactive glow bars softly peeking behind horizontal chrome louver slats
        val slatCount = 6
        val slatGap = grilleH / (slatCount + 1)
        for (i in 1..slatCount) {
            val sy = grillePadY + slatGap * i
            val binEnergy = if (fftBins.isNotEmpty()) {
                fftBins[(i * 3) % fftBins.size].coerceIn(0f, 1f)
            } else {
                bassGlow
            }
            val glowSpan = grilleW * (0.42f + 0.48f * (bassGlow * 0.65f + binEnergy * 0.35f))

            // Warm neon underside bounce along each slat
            drawLine(
                color = speakerLamp.copy(alpha = 0.38f + binEnergy * 0.35f),
                start = Offset(cx - glowSpan * 0.5f, sy + 2.dp.toPx()),
                end = Offset(cx + glowSpan * 0.5f, sy + 2.dp.toPx()),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Polished Horizontal Chrome Louver Fin
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(ChromeShadow, ChromeBright, ChromeMid, ChromeBright, ChromeShadow),
                    startX = grillePadX + 4.dp.toPx(),
                    endX = grillePadX + grilleW - 4.dp.toPx()
                ),
                start = Offset(grillePadX + 4.dp.toPx(), sy),
                end = Offset(grillePadX + grilleW - 4.dp.toPx(), sy),
                strokeWidth = 3.2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Iconic Wurlitzer 1015 Central Art-Deco Chrome V-Chevron Ornament
        val chevronW = grilleW * 0.30f
        val chevronTopY = grillePadY + 3.dp.toPx()
        val chevronBotY = grillePadY + grilleH - 3.dp.toPx()
        for (v in 0..1) {
            val offsetV = v * 9.dp.toPx()
            val vPath = Path().apply {
                moveTo(cx - chevronW * 0.5f + offsetV, chevronTopY)
                lineTo(cx, chevronBotY - offsetV * 0.55f)
                lineTo(cx + chevronW * 0.5f - offsetV, chevronTopY)
            }
            drawPath(
                path = vPath,
                brush = Brush.verticalGradient(listOf(ChromeBright, ChromeMid, ChromeShadow)),
                style = Stroke(width = if (v == 0) 4.dp.toPx() else 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        // Flanking Vertical Neon Side Pilaster Foot Accents
        val footPad = w * 0.055f
        for (fx in listOf(footPad, w - footPad)) {
            drawLine(
                color = tubePrimary.copy(alpha = 0.65f + bassGlow * 0.35f),
                start = Offset(fx, grillePadY + 4.dp.toPx()),
                end = Offset(fx, grillePadY + grilleH - 4.dp.toPx()),
                strokeWidth = 5.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White.copy(alpha = 0.65f),
                start = Offset(fx - 1f, grillePadY + 6.dp.toPx()),
                end = Offset(fx - 1f, grillePadY + grilleH - 6.dp.toPx()),
                strokeWidth = 1.4.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Outer Chrome Frame Rim around Speaker Grille
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(ChromeShadow, ChromeBright, ChromeShadow)),
            topLeft = Offset(grillePadX, grillePadY),
            size = Size(grilleW, grilleH),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
            style = Stroke(width = 2.4.dp.toPx())
        )
    }
}

@Composable
private fun JukeboxNeonColorwayBar(
    selected: JukeboxNeonColorway,
    onSelect: (JukeboxNeonColorway) -> Unit
) {
    val tokens = LocalOrngTokens.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF100C14))
            .border(1.dp, Color(0xFF2B2335), RoundedCornerShape(12.dp))
            .padding(horizontal = 5.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        JukeboxNeonColorway.entries.forEach { preset ->
            val isSelected = preset == selected
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (isSelected) {
                            Brush.horizontalGradient(
                                listOf(
                                    preset.tubePrimary.copy(alpha = 0.28f),
                                    preset.tubeSecondary.copy(alpha = 0.24f)
                                )
                            )
                        } else {
                            Brush.horizontalGradient(
                                listOf(Color(0xFF181420), Color(0xFF14101B))
                            )
                        }
                    )
                    .border(
                        width = if (isSelected) 1.3.dp else 0.8.dp,
                        color = if (isSelected) preset.tubePrimary else Color(0xFF2F283A),
                        shape = RoundedCornerShape(8.dp)
                    )
                    .clickable { onSelect(preset) }
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(preset.tubePrimary, preset.tubeSecondary))
                        )
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = preset.shortLabel,
                    color = if (isSelected) Color.White else Color(0xFFA79EB5),
                    fontSize = 8.sp,
                    fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold,
                    fontFamily = tokens.monoFont,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    softWrap = false,
                )
            }
        }
    }
}

private fun parseJukeboxSafeHex(hex: String, fallback: Color): Color {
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
