package com.example.orng.ui.studio

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.audio.AudioAnalysisBus
import com.example.orng.ui.BounzeMascotCanvas
import com.example.orng.ui.BounzyMood
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

// =================================================================================================
// BOUNZE! CALLIGRAPHIC CURSIVE & KINETIC MICRO-MOTION KIT
// Hardware-grade tactile physics, progressive calligraphic ink-reveal typography, real ballistic
// liquid water-splash ripples, beat-reactive confetti celebration particles, mechanical odometer
// drums, 3D vinyl stack reveals, radial 24-hour rhythm chronographs, and spring press modifiers.
// =================================================================================================

/**
 * Available fountain-pen signature flourish geometries rendered beneath [BounzeAnimatedCursiveHeadline].
 */
enum class BounzeCursiveFlourishStyle {
    FOUNTAIN_RIBBON,
    LOOP_SIGNATURE,
    DOUBLE_SWASH,
    HARMONIC_WAVE,
    CROWN_ACCENT
}

private val CalligraphicNibEasing = CubicBezierEasing(0.22f, 0.92f, 0.28f, 1.0f)

private data class NibSparkTrailPoint(
    val normalizedT: Float,
    val lateralOffsetDp: Float,
    val radiusDp: Float,
    val alpha: Float
)

/**
 * Calligraphic Cursive Script Headline with genuine progressive left-to-right ink brush reveal,
 * feathered wet-ink mask edge, moving luminous fountain-pen nib spark, gentle organic wave
 * baseline, spring scale-in, and tapered multi-pass calligraphic flourish underline.
 *
 * Preserves 100% compatibility with all existing 3-, 4-, and 5-argument call sites.
 */
@Composable
fun BounzeAnimatedCursiveHeadline(
    text: String,
    accentColor: Color,
    inkColor: Color = Color.White,
    subCaption: String = "",
    modifier: Modifier = Modifier,
    fontSizeSp: Float = 46f,
    flourishStyle: BounzeCursiveFlourishStyle = BounzeCursiveFlourishStyle.FOUNTAIN_RIBBON,
    playTriggerKey: Any = text,
    beatPulse: Float = 0f
) {
    // Stage 1: Progressive ink-brush reveal across the letterforms (0f..1f)
    val inkReveal = remember(text, playTriggerKey) { Animatable(0f) }
    // Stage 2: Signature underline flourish draw-on (0f..1f)
    val flourishReveal = remember(text, playTriggerKey) { Animatable(0f) }
    // Stage 3: Tactile spring entrance scale (0.86f -> 1f with subtle overshoot)
    val springScale = remember(text, playTriggerKey) { Animatable(0.86f) }

    LaunchedEffect(text, playTriggerKey) {
        inkReveal.snapTo(0f)
        flourishReveal.snapTo(0f)
        springScale.snapTo(0.86f)
        inkReveal.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 920, easing = CalligraphicNibEasing)
        )
    }

    LaunchedEffect(text, playTriggerKey) {
        springScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.62f,
                stiffness = 340f
            )
        )
    }

    LaunchedEffect(text, playTriggerKey) {
        // Flourish begins slightly after ink crosses the midpoint of the script headline
        kotlinx.coroutines.delay(260L)
        flourishReveal.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 860, easing = CalligraphicNibEasing)
        )
    }

    val inf = rememberInfiniteTransition(label = "bounze_cursive_motion")
    val shimmerShift by inf.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cursive_ink_shimmer"
    )
    val wavePhaseRad by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cursive_organic_wave"
    )

    val clampedBeat = beatPulse.coerceIn(0f, 1f)
    val revealP = inkReveal.value.coerceIn(0f, 1f)
    val flourishP = flourishReveal.value.coerceIn(0f, 1f)
    val entranceScale = springScale.value * (1f + clampedBeat * 0.025f)
    val organicWaveY = sin(wavePhaseRad.toDouble()).toFloat() * 2.4f
    val organicTiltDeg = cos((wavePhaseRad * 0.75f).toDouble()).toFloat() * 0.65f

    val nibSparkOffsets = remember(text) {
        List(7) { i ->
            val angle = i * 1.13f
            NibSparkTrailPoint(
                normalizedT = (i + 1) * 0.018f,
                lateralOffsetDp = sin(angle.toDouble()).toFloat() * (3.5f + (i % 3) * 2.4f),
                radiusDp = (2.6f - i * 0.28f).coerceAtLeast(0.8f),
                alpha = (0.85f - i * 0.11f).coerceIn(0.15f, 0.9f)
            )
        }
    }

    val safeLineHeight = (fontSizeSp * 1.12f).sp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth()
    ) {
        // Progressive Calligraphic Brush-Mask Script Layer
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = entranceScale
                    scaleY = entranceScale
                    translationY = (1f - revealP) * 14f + organicWaveY
                    rotationZ = organicTiltDeg * revealP
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .drawWithContent {
                    drawContent()
                    // Progressive left-to-right calligraphic wet-ink brush reveal mask.
                    // While revealP < 0.999f, we apply a feathered DstIn alpha mask that tracks
                    // the ink pen horizontally with a subtle diagonal calligraphy slant.
                    if (revealP < 0.999f) {
                        val w = size.width
                        val h = size.height
                        val feather = (w * 0.14f).coerceAtLeast(24.dp.toPx())
                        val frontX = (w + feather) * revealP
                        val solidEnd = (frontX - feather).coerceAtLeast(0f)
                        val fadeEnd = frontX.coerceAtLeast(solidEnd + 1f)

                        drawRect(
                            brush = Brush.linearGradient(
                                colorStops = arrayOf(
                                    0f to Color.White,
                                    (solidEnd / w).coerceIn(0f, 1f) to Color.White,
                                    (fadeEnd / w).coerceIn(0f, 1f) to Color.Transparent,
                                    1f to Color.Transparent
                                ),
                                start = Offset(0f, 0f),
                                end = Offset(w, h * 0.12f)
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
                }
        ) {
            // Layer 1: Warm phosphor halo shadow behind script strokes (no heavy muddy drop shadow)
            Text(
                text = text,
                fontFamily = FontFamily.Cursive,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Bold,
                fontSize = fontSizeSp.sp,
                lineHeight = safeLineHeight,
                letterSpacing = 0.75.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = accentColor.copy(alpha = 0.34f + clampedBeat * 0.16f),
                modifier = Modifier.graphicsLayer {
                    translationY = 2.2f
                    scaleX = 1.012f
                }
            )

            // Layer 2: Primary calligraphic ink letterforms
            Text(
                text = text,
                fontFamily = FontFamily.Cursive,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.ExtraBold,
                fontSize = fontSizeSp.sp,
                lineHeight = safeLineHeight,
                letterSpacing = 0.75.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = inkColor
            )

            // Layer 3: Moving luminous nib spark + wet-ink sheen riding the active brush front
            if (revealP in 0.03f..0.97f) {
                Canvas(
                    modifier = Modifier
                        .matchParentSize()
                ) {
                    val w = size.width
                    val h = size.height
                    val nibX = (w * (0.12f + revealP * 0.76f)).coerceIn(w * 0.08f, w * 0.92f)
                    val nibWaveY = h * 0.50f + sin((revealP * 11.5f).toDouble()).toFloat() * (h * 0.15f)
                    val nibCenter = Offset(nibX, nibWaveY)

                    // Outer soft incandescent nib aura
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.92f),
                                accentColor.copy(alpha = 0.52f),
                                Color.Transparent
                            ),
                            center = nibCenter,
                            radius = 18.dp.toPx()
                        ),
                        radius = 18.dp.toPx(),
                        center = nibCenter
                    )

                    // 4-point calligraphic diamond glint at the nib tip
                    drawCalligraphicStarGlint(
                        center = nibCenter,
                        radiusPx = 8.5.dp.toPx(),
                        color = Color.White,
                        accentTint = accentColor,
                        rotationDeg = revealP * 110f
                    )

                    // Trailing micro ink-spark beads behind the moving pen nib
                    nibSparkOffsets.forEach { sp ->
                        val tx = (nibX - w * sp.normalizedT).coerceAtLeast(0f)
                        val ty = nibWaveY + sp.lateralOffsetDp.dp.toPx()
                        drawCircle(
                            color = accentColor.copy(alpha = sp.alpha * 0.75f),
                            radius = sp.radiusDp.dp.toPx(),
                            center = Offset(tx, ty)
                        )
                    }
                }
            }
        }

        // Tapered Fountain-Pen Signature Flourish Underline drawn live with PathMeasure
        Canvas(
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .height(28.dp)
        ) {
            val w = size.width
            val h = size.height
            val fullPath = buildCalligraphicFlourishPath(style = flourishStyle, width = w, height = h)
            val measure = PathMeasure()
            measure.setPath(fullPath, false)
            val totalLen = measure.length
            if (totalLen > 1f && flourishP > 0.01f) {
                val activeLen = totalLen * flourishP
                val seg = Path()
                measure.getSegment(0f, activeLen, seg, true)

                val shimmerBrush = Brush.linearGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.52f),
                        Color.White.copy(alpha = 0.96f),
                        accentColor,
                        accentColor.copy(alpha = 0.62f)
                    ),
                    start = Offset(w * (shimmerShift - 0.35f), 0f),
                    end = Offset(w * (shimmerShift + 0.35f), h)
                )

                // Soft phosphor under-glow
                drawPath(
                    path = seg,
                    color = accentColor.copy(alpha = 0.24f + clampedBeat * 0.14f),
                    style = Stroke(width = 7.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Variable-pressure tapered nib body: thicker in the sweeping belly (0.15..0.72),
                // razor-crisp hairline entry & exit!
                val pressureStart = totalLen * 0.14f
                val pressureEnd = min(activeLen, totalLen * 0.74f)
                if (pressureEnd > pressureStart) {
                    val bellySeg = Path()
                    measure.getSegment(pressureStart, pressureEnd, bellySeg, true)
                    drawPath(
                        path = bellySeg,
                        brush = shimmerBrush,
                        style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                // Primary calligraphic ink hairline stroke
                drawPath(
                    path = seg,
                    brush = shimmerBrush,
                    style = Stroke(width = 2.1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Moving ink-tip spark while flourish is actively drawing
                if (flourishP < 0.985f) {
                    val tip = measure.getPosition(activeLen)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White, accentColor.copy(alpha = 0.55f), Color.Transparent),
                            center = tip,
                            radius = 11.dp.toPx()
                        ),
                        radius = 11.dp.toPx(),
                        center = tip
                    )
                    drawCalligraphicStarGlint(
                        center = tip,
                        radiusPx = 6.dp.toPx(),
                        color = Color.White,
                        accentTint = accentColor,
                        rotationDeg = flourishP * 180f
                    )
                } else {
                    // Subtle resting calligraphic dot accent at the tail
                    val tail = measure.getPosition(totalLen)
                    drawCircle(
                        color = accentColor.copy(alpha = 0.75f),
                        radius = 2.2.dp.toPx(),
                        center = Offset(tail.x + 5.dp.toPx(), tail.y - 2.dp.toPx())
                    )
                }
            }
        }

        if (subCaption.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = subCaption,
                color = inkColor.copy(alpha = 0.74f * revealP),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun buildCalligraphicFlourishPath(
    style: BounzeCursiveFlourishStyle,
    width: Float,
    height: Float
): Path = Path().apply {
    when (style) {
        BounzeCursiveFlourishStyle.FOUNTAIN_RIBBON -> {
            moveTo(width * 0.05f, height * 0.64f)
            cubicTo(width * 0.27f, height * 0.14f, width * 0.56f, height * 0.88f, width * 0.87f, height * 0.34f)
            cubicTo(width * 0.95f, height * 0.19f, width * 0.89f, height * 0.06f, width * 0.78f, height * 0.28f)
            cubicTo(width * 0.66f, height * 0.53f, width * 0.78f, height * 0.84f, width * 0.95f, height * 0.56f)
        }
        BounzeCursiveFlourishStyle.LOOP_SIGNATURE -> {
            moveTo(width * 0.08f, height * 0.66f)
            cubicTo(width * 0.24f, height * 0.26f, width * 0.44f, height * 0.18f, width * 0.52f, height * 0.48f)
            cubicTo(width * 0.58f, height * 0.72f, width * 0.42f, height * 0.86f, width * 0.38f, height * 0.58f)
            cubicTo(width * 0.34f, height * 0.28f, width * 0.68f, height * 0.14f, width * 0.93f, height * 0.44f)
        }
        BounzeCursiveFlourishStyle.DOUBLE_SWASH -> {
            moveTo(width * 0.06f, height * 0.56f)
            cubicTo(width * 0.34f, height * 0.18f, width * 0.66f, height * 0.18f, width * 0.94f, height * 0.46f)
            cubicTo(width * 0.72f, height * 0.64f, width * 0.42f, height * 0.84f, width * 0.18f, height * 0.74f)
            cubicTo(width * 0.45f, height * 0.68f, width * 0.72f, height * 0.66f, width * 0.88f, height * 0.74f)
        }
        BounzeCursiveFlourishStyle.HARMONIC_WAVE -> {
            moveTo(width * 0.04f, height * 0.52f)
            val steps = 6
            val stepW = (width * 0.92f) / steps
            for (i in 0 until steps) {
                val x0 = width * 0.04f + i * stepW
                val x1 = x0 + stepW * 0.5f
                val x2 = x0 + stepW
                val amp = if (i % 2 == 0) height * 0.22f else height * 0.82f
                quadraticBezierTo(x1, amp, x2, height * 0.52f)
            }
        }
        BounzeCursiveFlourishStyle.CROWN_ACCENT -> {
            moveTo(width * 0.12f, height * 0.72f)
            cubicTo(width * 0.32f, height * 0.42f, width * 0.46f, height * 0.22f, width * 0.50f, height * 0.22f)
            cubicTo(width * 0.54f, height * 0.22f, width * 0.68f, height * 0.42f, width * 0.88f, height * 0.72f)
            cubicTo(width * 0.70f, height * 0.56f, width * 0.30f, height * 0.56f, width * 0.16f, height * 0.76f)
        }
    }
}

private fun DrawScope.drawCalligraphicStarGlint(
    center: Offset,
    radiusPx: Float,
    color: Color,
    accentTint: Color,
    rotationDeg: Float = 0f
) {
    rotate(degrees = rotationDeg, pivot = center) {
        val inner = radiusPx * 0.24f
        val star = Path().apply {
            moveTo(center.x, center.y - radiusPx)
            quadraticBezierTo(center.x + inner * 0.3f, center.y - inner * 0.3f, center.x + radiusPx, center.y)
            quadraticBezierTo(center.x + inner * 0.3f, center.y + inner * 0.3f, center.x, center.y + radiusPx)
            quadraticBezierTo(center.x - inner * 0.3f, center.y + inner * 0.3f, center.x - radiusPx, center.y)
            quadraticBezierTo(center.x - inner * 0.3f, center.y - inner * 0.3f, center.x, center.y - radiusPx)
            close()
        }
        drawPath(star, color = accentTint.copy(alpha = 0.55f), style = Stroke(width = 1.6.dp.toPx()))
        drawPath(star, color = color)
    }
}

// =================================================================================================
// TACTILE SPRING SQUASH & REBOUND PRESS MODIFIER
// =================================================================================================

/**
 * Crisp industrial hardware tactile press modifier with spring squash-and-rebound physics,
 * subtle vertical keycap travel depression, optional micro-tilt, and haptic click feedback.
 *
 * Works cleanly when chained with `.clickable(...)` because pointer inspection runs in
 * [PointerEventPass.Initial] without consuming tap events.
 */
fun Modifier.bounzeSpringPress(
    enabled: Boolean = true,
    pressedScale: Float = 0.935f,
    reboundStiffness: Float = 540f,
    dampingRatio: Float = Spring.DampingRatioMediumBouncy,
    elevationDipDp: Dp = 1.8.dp,
    hapticEnabled: Boolean = true,
    onPressChanged: ((Boolean) -> Unit)? = null
): Modifier = composed {
    val view = LocalView.current
    var isPressed by remember { mutableStateOf(false) }

    val animatedScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = dampingRatio,
            stiffness = reboundStiffness
        ),
        label = "bounze_spring_press_scale"
    )

    val animatedDipPx by animateFloatAsState(
        targetValue = if (isPressed && enabled) with(LocalDensity.current) { elevationDipDp.toPx() } else 0f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = 620f
        ),
        label = "bounze_spring_press_dip"
    )

    val squashRatioX = if (animatedScale < 1f) {
        // Subtle tactile squash: horizontal stretches fractionally less than vertical compresses
        1f - (1f - animatedScale) * 0.84f
    } else {
        animatedScale
    }

    this
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                isPressed = true
                onPressChanged?.invoke(true)
                if (hapticEnabled) {
                    runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                }
                waitForUpOrCancellation(pass = PointerEventPass.Initial)
                isPressed = false
                onPressChanged?.invoke(false)
            }
        }
        .graphicsLayer {
            scaleX = squashRatioX
            scaleY = animatedScale
            translationY = animatedDipPx
        }
}

// =================================================================================================
// PLAYFUL LIQUID WATER-SPLASH & CONCENTRIC RIPPLE PHYSICS OVERLAY
// =================================================================================================

private data class LiquidDropletParticle(
    val angleRad: Float,
    val initialSpeedPxPerSec: Float,
    val gravityPxPerSec2: Float,
    val drag: Float,
    val radiusDp: Float,
    val lifetimeSec: Float,
    val delaySec: Float,
    val isSatellite: Boolean,
    val hueMix: Float
)

private data class ActiveWaterSplashBurst(
    val id: Long,
    val originNorm: Offset,
    val startTimeSec: Float,
    val maxRadiusFrac: Float,
    val accentColor: Color,
    val secondaryColor: Color,
    val intensity: Float,
    val droplets: List<LiquidDropletParticle>
)

/**
 * Imperative trigger controller for [BounzeWaterSplashRippleOverlay] allowing parent screens
 * to launch directional liquid ripples on slide flips, taps, or musical beat drops.
 */
@Stable
class BounzeWaterSplashState {
    internal var nonce by mutableIntStateOf(0)
    internal var originNorm by mutableStateOf(Offset(0.5f, 0.5f))
    internal var intensity by mutableFloatStateOf(1f)
    internal var overrideColor by mutableStateOf<Color?>(null)

    fun triggerSplash(
        normalizedOrigin: Offset = Offset(0.5f, 0.5f),
        intensity: Float = 1f,
        tintOverride: Color? = null
    ) {
        originNorm = Offset(
            normalizedOrigin.x.coerceIn(0.05f, 0.95f),
            normalizedOrigin.y.coerceIn(0.05f, 0.95f)
        )
        this.intensity = intensity.coerceIn(0.4f, 1.8f)
        overrideColor = tintOverride
        nonce++
    }
}

@Composable
fun rememberBounzeWaterSplashState(): BounzeWaterSplashState = remember { BounzeWaterSplashState() }

/**
 * Tactile liquid water-splash droplet + expanding concentric caustic ripple ring overlay.
 *
 * Supports:
 * - Programmatic triggers via [triggerNonce] or [splashState]
 * - Optional interactive tap-to-splash via [enableTapSplash]
 * - Beat-reactive subtle harmonic pulse rings when [beatPulse] crosses peak threshold
 */
@Composable
fun BounzeWaterSplashRippleOverlay(
    accentColor: Color,
    secondaryColor: Color = Color(0xFF38BDF8),
    triggerNonce: Int = 0,
    triggerOriginNormalized: Offset = Offset(0.5f, 0.52f),
    splashState: BounzeWaterSplashState? = null,
    enableTapSplash: Boolean = false,
    beatPulse: Float = 0f,
    modifier: Modifier = Modifier
) {
    val bursts = remember { mutableStateListOf<ActiveWaterSplashBurst>() }
    var elapsedSec by remember { mutableFloatStateOf(0f) }
    var nextBurstId by remember { mutableLongStateOf(1L) }
    var lastBeatSplashSec by remember { mutableFloatStateOf(-2f) }

    fun spawnSplash(originNorm: Offset, power: Float, tint: Color) {
        val id = nextBurstId++
        val count = (16 * power).roundToInt().coerceIn(10, 28)
        val droplets = List(count) { i ->
            val seed = ((id * 1103515245L + i * 12345L) and 0x7FFFFFFFL).toInt()
            val u1 = (seed and 0xFF) / 255f
            val u2 = ((seed shr 8) and 0xFF) / 255f
            val u3 = ((seed shr 16) and 0xFF) / 255f
            val baseAngle = (i.toFloat() / count) * (2f * PI.toFloat()) + (u1 - 0.5f) * 0.36f
            LiquidDropletParticle(
                angleRad = baseAngle,
                initialSpeedPxPerSec = (210f + u2 * 320f) * power,
                gravityPxPerSec2 = 380f + u3 * 240f,
                drag = 1.9f + u1 * 1.1f,
                radiusDp = (2.2f + u2 * 3.8f) * power.coerceAtMost(1.3f),
                lifetimeSec = 0.62f + u3 * 0.44f,
                delaySec = if (i % 4 == 0) 0.04f else 0f,
                isSatellite = i % 3 == 0,
                hueMix = u1
            )
        }
        bursts.add(
            ActiveWaterSplashBurst(
                id = id,
                originNorm = originNorm,
                startTimeSec = elapsedSec,
                maxRadiusFrac = (0.44f + 0.14f * power).coerceAtMost(0.75f),
                accentColor = tint,
                secondaryColor = secondaryColor,
                intensity = power,
                droplets = droplets
            )
        )
        while (bursts.size > 7) {
            bursts.removeAt(0)
        }
    }

    LaunchedEffect(triggerNonce) {
        if (triggerNonce > 0) {
            spawnSplash(triggerOriginNormalized, 1.08f, accentColor)
        }
    }

    LaunchedEffect(splashState?.nonce) {
        val st = splashState ?: return@LaunchedEffect
        if (st.nonce > 0) {
            spawnSplash(st.originNorm, st.intensity, st.overrideColor ?: accentColor)
        }
    }

    // Subtle beat-drop micro-ripple when audio telemetry peaks
    LaunchedEffect(beatPulse) {
        if (beatPulse > 0.78f && (elapsedSec - lastBeatSplashSec) > 0.85f) {
            lastBeatSplashSec = elapsedSec
            spawnSplash(
                originNorm = Offset(0.5f, 0.5f),
                power = 0.62f,
                tint = accentColor
            )
        }
    }

    // 60fps simulation frame loop — only active while bursts exist (zero idle battery drain)
    LaunchedEffect(bursts.size) {
        if (bursts.isEmpty()) return@LaunchedEffect
        var lastNs = 0L
        while (bursts.isNotEmpty()) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    elapsedSec += dt
                }
                lastNs = ns
                val now = elapsedSec
                bursts.removeAll { b -> (now - b.startTimeSec) > 1.35f }
            }
        }
    }

    val tapModifier = if (enableTapSplash) {
        Modifier.pointerInput(accentColor, secondaryColor) {
            detectTapGestures { pos ->
                if (size.width > 0 && size.height > 0) {
                    spawnSplash(
                        originNorm = Offset(pos.x / size.width, pos.y / size.height),
                        power = 0.96f,
                        tint = accentColor
                    )
                }
            }
        }
    } else {
        Modifier
    }

    Canvas(modifier = modifier.fillMaxSize().then(tapModifier)) {
        val w = size.width
        val h = size.height
        val minDim = size.minDimension
        val now = elapsedSec

        bursts.forEach { burst ->
            val age = (now - burst.startTimeSec).coerceAtLeast(0f)
            if (age > 1.35f) return@forEach

            val cx = burst.originNorm.x * w
            val cy = burst.originNorm.y * h
            val origin = Offset(cx, cy)
            val maxR = minDim * burst.maxRadiusFrac

            // 1. Expanding concentric caustic liquid ripple rings (3 staggered waves)
            for (ringIdx in 0 until 3) {
                val ringDelay = ringIdx * 0.095f
                val ringDur = 0.96f + ringIdx * 0.12f
                val ringAge = age - ringDelay
                if (ringAge > 0f && ringAge < ringDur) {
                    val t = (ringAge / ringDur).coerceIn(0f, 1f)
                    val eased = 1f - (1f - t).pow(2.6f)
                    val radius = (10.dp.toPx() + maxR * eased * (1f - ringIdx * 0.14f)).coerceAtLeast(1f)
                    val fade = ((1f - t).pow(1.45f) * (0.68f - ringIdx * 0.16f) * burst.intensity).coerceIn(0f, 0.85f)
                    val strokeW = ((3.4f - ringIdx * 0.7f) * (1f - t * 0.55f)).dp.toPx().coerceAtLeast(0.8f)

                    // Primary translucent water ring
                    val ringColor = if (ringIdx == 1) burst.secondaryColor else burst.accentColor
                    drawCircle(
                        color = ringColor.copy(alpha = fade),
                        radius = radius,
                        center = origin,
                        style = Stroke(width = strokeW)
                    )

                    // Specular refractive top-left caustic highlight arc
                    val arcRect = Size(radius * 2f, radius * 2f)
                    val arcTopLeft = Offset(cx - radius, cy - radius)
                    drawArc(
                        color = Color.White.copy(alpha = fade * 0.72f),
                        startAngle = 200f + ringIdx * 24f,
                        sweepAngle = 78f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcRect,
                        style = Stroke(width = strokeW * 0.75f, cap = StrokeCap.Round)
                    )
                    // Secondary opposite counter-caustic shimmer
                    drawArc(
                        color = burst.secondaryColor.copy(alpha = fade * 0.45f),
                        startAngle = 26f + ringIdx * 18f,
                        sweepAngle = 52f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcRect,
                        style = Stroke(width = strokeW * 0.55f, cap = StrokeCap.Round)
                    )
                }
            }

            // 2. Scalloped fluid impact crown collar (short-lived splash crater on impact)
            if (age < 0.34f) {
                val ct = (age / 0.34f).coerceIn(0f, 1f)
                val crownR = 14.dp.toPx() + 48.dp.toPx() * sin((ct * PI * 0.5).toDouble()).toFloat() * burst.intensity
                val crownAlpha = (1f - ct).pow(1.3f) * 0.52f
                val petals = 10
                val crownPath = Path()
                for (k in 0..petals * 4) {
                    val frac = k.toFloat() / (petals * 4)
                    val ang = frac * 2f * PI.toFloat()
                    val scallop = 1f + 0.14f * sin((ang * petals + ct * 4f).toDouble()).toFloat() * (1f - ct)
                    val px = cx + cos(ang) * crownR * scallop
                    val py = cy + sin(ang) * crownR * scallop
                    if (k == 0) crownPath.moveTo(px, py) else crownPath.lineTo(px, py)
                }
                crownPath.close()
                drawPath(
                    path = crownPath,
                    color = Color.White.copy(alpha = crownAlpha * 0.55f),
                    style = Stroke(width = 1.8.dp.toPx(), join = StrokeJoin.Round)
                )
            }

            // 3. Ballistic liquid splash droplets with velocity-aligned teardrop elongation
            burst.droplets.forEach { d ->
                val dAge = age - d.delaySec
                if (dAge <= 0f || dAge >= d.lifetimeSec) return@forEach
                val dtNorm = (dAge / d.lifetimeSec).coerceIn(0f, 1f)

                // Exponential drag integration: x(t) = v0 * (1 - exp(-k*t)) / k
                val k = d.drag.coerceAtLeast(0.4f)
                val dragFactor = (1f - exp((-k * dAge).toDouble()).toFloat()) / k
                val vx0 = cos(d.angleRad) * d.initialSpeedPxPerSec
                val vy0 = sin(d.angleRad) * d.initialSpeedPxPerSec
                val px = cx + vx0 * dragFactor
                val py = cy + vy0 * dragFactor + 0.5f * d.gravityPxPerSec2 * dAge * dAge

                // Instantaneous velocity for teardrop alignment
                val expDecay = exp((-k * dAge).toDouble()).toFloat()
                val vx = vx0 * expDecay
                val vy = vy0 * expDecay + d.gravityPxPerSec2 * dAge
                val speed = hypot(vx.toDouble(), vy.toDouble()).toFloat()
                val headingDeg = (atan2(vy.toDouble(), vx.toDouble()) * 180.0 / PI).toFloat()

                val dropAlpha = ((1f - dtNorm).pow(1.25f) * 0.92f).coerceIn(0f, 0.95f)
                val dropR = d.radiusDp.dp.toPx() * (1f - dtNorm * 0.42f)
                val stretch = (1f + (speed / 420f).coerceIn(0f, 1.35f))
                val dropColor = if (d.hueMix > 0.55f) burst.accentColor else burst.secondaryColor

                withTransform({
                    translate(left = px, top = py)
                    rotate(degrees = headingDeg, pivot = Offset.Zero)
                }) {
                    if (d.isSatellite) {
                        // Crisp round micro-bead
                        drawCircle(
                            color = dropColor.copy(alpha = dropAlpha * 0.85f),
                            radius = dropR * 0.72f,
                            center = Offset.Zero
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = dropAlpha * 0.78f),
                            radius = dropR * 0.28f,
                            center = Offset(-dropR * 0.2f, -dropR * 0.2f)
                        )
                    } else {
                        // Elongated teardrop splash droplet with specular highlight
                        val tear = Path().apply {
                            moveTo(dropR * stretch, 0f)
                            cubicTo(
                                dropR * 0.35f, dropR * 0.95f,
                                -dropR * stretch * 1.15f, dropR * 0.55f,
                                -dropR * stretch * 1.35f, 0f
                            )
                            cubicTo(
                                -dropR * stretch * 1.15f, -dropR * 0.55f,
                                dropR * 0.35f, -dropR * 0.95f,
                                dropR * stretch, 0f
                            )
                            close()
                        }
                        drawPath(tear, color = dropColor.copy(alpha = dropAlpha))
                        drawCircle(
                            color = Color.White.copy(alpha = dropAlpha * 0.82f),
                            radius = (dropR * 0.34f).coerceAtLeast(1f),
                            center = Offset(dropR * 0.28f, -dropR * 0.22f)
                        )
                    }
                }
            }
        }
    }
}

// =================================================================================================
// BEAT-REACTIVE CONFETTI & STUDIO SPARKLE CELEBRATION CANVAS
// =================================================================================================

private enum class CelebrationParticleShape {
    METALLIC_RIBBON,
    STAR_GLINT,
    MINI_VINYL_DOT,
    HARDWARE_DIAMOND,
    SPARK_STREAK
}

private data class CelebrationParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var rotDeg: Float,
    var rotSpeedDeg: Float,
    var tumblePhase: Float,
    var tumbleSpeed: Float,
    var flutterPhase: Float,
    var sizePx: Float,
    var ageSec: Float,
    var maxLifeSec: Float,
    val shape: CelebrationParticleShape,
    val colorIndex: Int
)

/**
 * Celebratory beat-reactive kinetic confetti & sparkle canvas for BOUNZEBACK '26 milestones,
 * archetype reveals, and finale slides.
 *
 * Uses true 60fps physical integration (gravity, aerodynamic flutter, 3D foil tumble, beat impulse).
 */
@Composable
fun BounzeConfettiSparkleCelebrationCanvas(
    accentColor: Color,
    secondaryColor: Color = Color(0xFFF472B6),
    tertiaryColor: Color = Color(0xFF38BDF8),
    burstNonce: Int = 0,
    ambientMode: Boolean = false,
    beatPulse: Float = 0f,
    intensity: Float = 1f,
    modifier: Modifier = Modifier
) {
    val palette = remember(accentColor, secondaryColor, tertiaryColor) {
        listOf(
            accentColor,
            secondaryColor,
            tertiaryColor,
            Color(0xFFFBBF24),
            Color(0xFFF4F1EA)
        )
    }

    val particles = remember { mutableStateListOf<CelebrationParticle>() }
    var canvasWidthPx by remember { mutableFloatStateOf(1080f) }
    var canvasHeightPx by remember { mutableFloatStateOf(1600f) }
    var rngSeed by remember { mutableLongStateOf(0x5EED1234L) }

    fun nextFloat01(): Float {
        rngSeed = (rngSeed * 6364136223846793005L + 1442695040888963407L)
        return ((rngSeed ushr 33).toInt() and 0x7FFFFFFF).toFloat() / 2147483647f
    }

    fun spawnBurst(count: Int, originXFrac: Float, originYFrac: Float, upwardBoost: Float) {
        val shapes = CelebrationParticleShape.values()
        val ox = canvasWidthPx * originXFrac
        val oy = canvasHeightPx * originYFrac
        repeat(count) { idx ->
            val angle = (-PI * 0.85 + nextFloat01() * PI * 0.70).toFloat()
            val speed = (340f + nextFloat01() * 580f) * upwardBoost
            particles.add(
                CelebrationParticle(
                    x = ox + (nextFloat01() - 0.5f) * canvasWidthPx * 0.24f,
                    y = oy + (nextFloat01() - 0.5f) * 32f,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed,
                    rotDeg = nextFloat01() * 360f,
                    rotSpeedDeg = (nextFloat01() - 0.5f) * 340f,
                    tumblePhase = nextFloat01() * 6.28f,
                    tumbleSpeed = 3.2f + nextFloat01() * 5.8f,
                    flutterPhase = nextFloat01() * 6.28f,
                    sizePx = (10f + nextFloat01() * 14f) * intensity.coerceIn(0.75f, 1.35f),
                    ageSec = 0f,
                    maxLifeSec = 2.1f + nextFloat01() * 1.45f,
                    shape = shapes[(idx + (nextFloat01() * shapes.size).toInt()) % shapes.size],
                    colorIndex = idx % 5
                )
            )
        }
        while (particles.size > 110) {
            particles.removeAt(0)
        }
    }

    // Trigger dual side-angled celebration cannons on burstNonce changes
    LaunchedEffect(burstNonce) {
        if (burstNonce > 0) {
            val perSide = (24 * intensity).roundToInt().coerceIn(14, 40)
            spawnBurst(perSide, originXFrac = 0.22f, originYFrac = 0.34f, upwardBoost = 1.05f)
            spawnBurst(perSide, originXFrac = 0.78f, originYFrac = 0.34f, upwardBoost = 1.05f)
        }
    }

    // Frame stepper
    var frameTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(ambientMode, burstNonce, particles.size > 0) {
        var lastNs = 0L
        var ambientAccum = 0f
        while (ambientMode || particles.isNotEmpty()) {
            withFrameNanos { ns ->
                val dt = if (lastNs == 0L) 0.016f else ((ns - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.045f)
                lastNs = ns

                if (ambientMode) {
                    ambientAccum += dt
                    if (ambientAccum >= 0.26f && particles.size < 46) {
                        ambientAccum = 0f
                        val shapes = CelebrationParticleShape.values()
                        particles.add(
                            CelebrationParticle(
                                x = nextFloat01() * canvasWidthPx,
                                y = -20f,
                                vx = (nextFloat01() - 0.5f) * 65f,
                                vy = 80f + nextFloat01() * 115f,
                                rotDeg = nextFloat01() * 360f,
                                rotSpeedDeg = (nextFloat01() - 0.5f) * 160f,
                                tumblePhase = nextFloat01() * 6.28f,
                                tumbleSpeed = 2.4f + nextFloat01() * 3.8f,
                                flutterPhase = nextFloat01() * 6.28f,
                                sizePx = 9f + nextFloat01() * 11f,
                                ageSec = 0f,
                                maxLifeSec = 4.6f + nextFloat01() * 2.2f,
                                shape = shapes[(nextFloat01() * shapes.size).toInt().coerceIn(0, shapes.lastIndex)],
                                colorIndex = (nextFloat01() * 5f).toInt().coerceIn(0, 4)
                            )
                        )
                    }
                }

                val gravity = if (ambientMode) 115f else 540f
                val iter = particles.listIterator()
                while (iter.hasNext()) {
                    val p = iter.next()
                    p.ageSec += dt
                    if (p.ageSec >= p.maxLifeSec || p.y > canvasHeightPx + 60f) {
                        iter.remove()
                    } else {
                        val dragFactor = exp((-0.85 * dt).toDouble()).toFloat()
                        p.vx *= dragFactor
                        p.vy = p.vy * dragFactor + gravity * dt
                        p.flutterPhase += dt * 4.4f
                        val flutterX = sin(p.flutterPhase.toDouble()).toFloat() * 48f * dt
                        p.x += p.vx * dt + flutterX
                        p.y += p.vy * dt
                        p.rotDeg = (p.rotDeg + p.rotSpeedDeg * dt) % 360f
                        p.tumblePhase += p.tumbleSpeed * dt
                    }
                }
                frameTick++
            }
        }
    }

    val clampedBeat = beatPulse.coerceIn(0f, 1f)

    Canvas(modifier = modifier.fillMaxSize()) {
        // Touch frameTick so Compose redraws on physics updates
        @Suppress("UNUSED_VARIABLE")
        val tick = frameTick
        if (size.width > 0f && size.height > 0f) {
            canvasWidthPx = size.width
            canvasHeightPx = size.height
        }

        particles.forEach { p ->
            val lifeFrac = (p.ageSec / p.maxLifeSec).coerceIn(0f, 1f)
            val alpha = when {
                lifeFrac < 0.08f -> lifeFrac / 0.08f
                lifeFrac > 0.72f -> (1f - lifeFrac) / 0.28f
                else -> 1f
            }.coerceIn(0f, 1f) * 0.92f

            val baseColor = palette[p.colorIndex % palette.size].copy(alpha = alpha)
            val beatBoost = 1f + clampedBeat * 0.16f
            val sz = p.sizePx * beatBoost
            val tumbleCos = cos(p.tumblePhase.toDouble()).toFloat().coerceIn(-1f, 1f)

            withTransform({
                translate(left = p.x, top = p.y)
                rotate(degrees = p.rotDeg, pivot = Offset.Zero)
            }) {
                when (p.shape) {
                    CelebrationParticleShape.METALLIC_RIBBON -> {
                        val ribbonW = sz * 1.35f
                        val ribbonH = (sz * 0.52f * abs(tumbleCos).coerceAtLeast(0.18f))
                        drawRoundRect(
                            color = baseColor,
                            topLeft = Offset(-ribbonW * 0.5f, -ribbonH * 0.5f),
                            size = Size(ribbonW, ribbonH),
                            cornerRadius = CornerRadius(ribbonH * 0.3f, ribbonH * 0.3f)
                        )
                        if (tumbleCos > 0.25f) {
                            drawLine(
                                color = Color.White.copy(alpha = alpha * 0.65f),
                                start = Offset(-ribbonW * 0.35f, 0f),
                                end = Offset(ribbonW * 0.35f, 0f),
                                strokeWidth = 1.2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    CelebrationParticleShape.STAR_GLINT -> {
                        drawCalligraphicStarGlint(
                            center = Offset.Zero,
                            radiusPx = sz * 0.72f,
                            color = baseColor,
                            accentTint = Color.White.copy(alpha = alpha * 0.8f),
                            rotationDeg = 0f
                        )
                    }
                    CelebrationParticleShape.MINI_VINYL_DOT -> {
                        val r = sz * 0.42f
                        drawCircle(color = baseColor, radius = r, center = Offset.Zero)
                        drawCircle(
                            color = Color(0xFF111319).copy(alpha = alpha * 0.75f),
                            radius = r * 0.36f,
                            center = Offset.Zero
                        )
                    }
                    CelebrationParticleShape.HARDWARE_DIAMOND -> {
                        val r = sz * 0.58f
                        val wScale = abs(tumbleCos).coerceAtLeast(0.28f)
                        val diamond = Path().apply {
                            moveTo(0f, -r)
                            lineTo(r * 0.74f * wScale, 0f)
                            lineTo(0f, r)
                            lineTo(-r * 0.74f * wScale, 0f)
                            close()
                        }
                        drawPath(diamond, color = baseColor)
                    }
                    CelebrationParticleShape.SPARK_STREAK -> {
                        val len = sz * 1.45f
                        drawLine(
                            brush = Brush.linearGradient(
                                colors = listOf(Color.Transparent, baseColor, Color.White.copy(alpha = alpha)),
                                start = Offset(-len * 0.5f, 0f),
                                end = Offset(len * 0.5f, 0f)
                            ),
                            start = Offset(-len * 0.5f, 0f),
                            end = Offset(len * 0.5f, 0f),
                            strokeWidth = 2.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}

// =================================================================================================
// MECHANICAL HARDWARE ODOMETER STAT COUNTER (SPLIT-FLAP / ROLLING DRUM)
// =================================================================================================

/**
 * Hardware-grade animated rolling odometer counter for minutes, plays, BPM, and percentages.
 * Animates smoothly from zero (or previous value) with decelerating drum roll physics and
 * tabular monospace alignment so digits never jitter horizontally.
 */
@Composable
fun BounzeKineticOdometerCounter(
    targetValue: Long,
    accentColor: Color,
    textColor: Color = Color(0xFFF4F1EA),
    fontFamily: FontFamily = FontFamily.Monospace,
    fontSizeSp: Float = 54f,
    prefix: String = "",
    suffix: String = "",
    durationMs: Int = 1150,
    triggerKey: Any = targetValue,
    modifier: Modifier = Modifier
) {
    val anim = remember(triggerKey) { Animatable(0f) }
    val safeTarget = targetValue.coerceAtLeast(0L)

    LaunchedEffect(safeTarget, triggerKey) {
        anim.snapTo(0f)
        anim.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = durationMs,
                easing = CubicBezierEasing(0.16f, 0.94f, 0.24f, 1.0f)
            )
        )
    }

    val p = anim.value.coerceIn(0f, 1f)
    val currentVal = (safeTarget * p).roundToInt().toLong().coerceAtMost(safeTarget)
    val formatted = remember(currentVal) {
        formatOdometerWithCommas(currentVal)
    }
    val settleGlow = (1f - abs(p - 0.92f) / 0.14f).coerceIn(0f, 1f)

    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
    ) {
        if (prefix.isNotEmpty()) {
            Text(
                text = prefix,
                color = accentColor,
                fontFamily = fontFamily,
                fontSize = (fontSizeSp * 0.44f).sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(bottom = 8.dp, end = 3.dp)
            )
        }
        Text(
            text = formatted,
            color = textColor,
            fontFamily = fontFamily,
            fontSize = fontSizeSp.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-1.2).sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.graphicsLayer {
                val pop = 1f + settleGlow * 0.04f
                scaleX = pop
                scaleY = pop
            }
        )
        if (suffix.isNotEmpty()) {
            Text(
                text = suffix,
                color = accentColor,
                fontFamily = fontFamily,
                fontSize = (fontSizeSp * 0.34f).sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(bottom = 9.dp, start = 4.dp)
            )
        }
    }
}

private fun formatOdometerWithCommas(value: Long): String {
    val raw = value.toString()
    if (raw.length <= 3) return raw
    val sb = StringBuilder(raw.length + raw.length / 3)
    var count = 0
    for (i in raw.length - 1 downTo 0) {
        if (count > 0 && count % 3 == 0) sb.append(',')
        sb.append(raw[i])
        count++
    }
    return sb.reverse().toString()
}

// =================================================================================================
// BEAT-SYNCED HARDWARE LED / PHOSPHOR EQUALIZER BARS
// =================================================================================================

/**
 * Tactile multi-band audio-reactive equalizer with ballistic peak-hold caps.
 * Reacts live to [AudioAnalysisBus.telemetry] when available, or smoothly locks to [bpm] groove
 * cadence when the built-in preview MediaPlayer is actively playing.
 */
@Composable
fun BounzeBeatSyncedEqualizerBars(
    isPlaying: Boolean,
    accentColor: Color,
    secondaryColor: Color = Color(0xFFF4F1EA),
    barCount: Int = 12,
    bpm: Int = 118,
    height: Dp = 26.dp,
    showPeakCaps: Boolean = true,
    modifier: Modifier = Modifier
) {
    val telemetry by AudioAnalysisBus.telemetry.collectAsState()
    val safeBars = barCount.coerceIn(4, 28)
    val levels = remember(safeBars) { FloatArray(safeBars) { 0.12f } }
    val peaks = remember(safeBars) { FloatArray(safeBars) { 0.16f } }
    var elapsedSec by remember { mutableFloatStateOf(0f) }
    var redrawTick by remember { mutableIntStateOf(0) }

    val safeBpm = bpm.coerceIn(64, 196)
    val beatHz = safeBpm / 60f

    LaunchedEffect(isPlaying, safeBpm) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                val dt = if (lastNs == 0L) 0.016f else ((ns - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNs = ns
                elapsedSec += dt

                val fft = telemetry.fftBins
                val liveAudioEnergy = telemetry.overallEnergy
                val useRealFft = fft.isNotEmpty() && liveAudioEnergy > 0.04f

                val kickEnvelope = if (isPlaying) {
                    val phase = (elapsedSec * beatHz) % 1f
                    exp((-phase * 5.2f).toDouble()).toFloat()
                } else {
                    0f
                }

                for (i in 0 until safeBars) {
                    val normIdx = i.toFloat() / (safeBars - 1).coerceAtLeast(1)
                    val target = if (!isPlaying) {
                        0.08f
                    } else if (useRealFft) {
                        val binIdx = (normIdx * (fft.size - 1)).roundToInt().coerceIn(0, fft.lastIndex)
                        (fft[binIdx] * 1.15f + 0.10f).coerceIn(0.10f, 1.0f)
                    } else {
                        // Expressive musical harmonic spectrum synced to the track's real BPM
                        val bassWeight = (1f - normIdx * 0.65f) * kickEnvelope * 0.68f
                        val harmonicA = 0.5f + 0.5f * sin((elapsedSec * (3.1f + i * 0.72f) + i * 0.9f).toDouble()).toFloat()
                        val harmonicB = 0.5f + 0.5f * cos((elapsedSec * (5.4f + i * 0.45f) - i * 1.15f).toDouble()).toFloat()
                        val midCurve = sin((normIdx * PI).toDouble()).toFloat() * 0.34f
                        (0.14f + bassWeight + harmonicA * 0.32f + harmonicB * 0.18f + midCurve * kickEnvelope)
                            .coerceIn(0.10f, 0.98f)
                    }

                    // Fast attack, smooth physical decay
                    val current = levels[i]
                    val rate = if (target > current) 18f else 7.5f
                    val next = current + (target - current) * (dt * rate).coerceIn(0f, 1f)
                    levels[i] = next

                    if (next >= peaks[i]) {
                        peaks[i] = next
                    } else {
                        peaks[i] = (peaks[i] - dt * 0.52f).coerceAtLeast(next)
                    }
                }
                redrawTick++
            }
        }
    }

    Canvas(modifier = modifier.height(height)) {
        @Suppress("UNUSED_VARIABLE")
        val tick = redrawTick
        val w = size.width
        val h = size.height
        val gap = (w * 0.04f).coerceIn(1.8.dp.toPx(), 4.dp.toPx())
        val barW = ((w - gap * (safeBars - 1)) / safeBars).coerceAtLeast(2.dp.toPx())
        val corner = CornerRadius(barW * 0.36f, barW * 0.36f)

        for (i in 0 until safeBars) {
            val x = i * (barW + gap)
            val lv = levels[i].coerceIn(0.06f, 1f)
            val barH = (h * lv).coerceAtLeast(3.dp.toPx())
            val topY = h - barH

            // Recessed track slot
            drawRoundRect(
                color = Color.White.copy(alpha = 0.08f),
                topLeft = Offset(x, 0f),
                size = Size(barW, h),
                cornerRadius = corner
            )

            // Illuminated phosphor bar
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(secondaryColor, accentColor, accentColor.copy(alpha = 0.65f)),
                    startY = topY,
                    endY = h
                ),
                topLeft = Offset(x, topY),
                size = Size(barW, barH),
                cornerRadius = corner
            )

            // Ballistic peak-hold LED cap
            if (showPeakCaps && isPlaying) {
                val peakY = (h * (1f - peaks[i].coerceIn(0.08f, 1f))).coerceIn(0f, h - 2.dp.toPx())
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.92f),
                    topLeft = Offset(x, peakY),
                    size = Size(barW, 2.dp.toPx()),
                    cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                )
            }
        }
    }
}

// =================================================================================================
// KINETIC 3D VINYL DISC & FAN-OUT COVER STACK REVEAL
// =================================================================================================

/**
 * Tactile 3D fanned sleeve + spinning micro-grooved 12" vinyl disc reveal.
 * Supports real album artwork URIs via Coil [AsyncImage] with an industrial geometric vinyl
 * sleeve fallback when artwork is unavailable, plus horizontal drag-to-scratch impulse physics!
 */
@Composable
fun BounzeVinylCoverStackReveal(
    coverUrls: List<String>,
    accentColor: Color,
    isPlaying: Boolean,
    centerLabelText: String = "BOUNZE!",
    size: Dp = 186.dp,
    modifier: Modifier = Modifier
) {
    val fanAnim = remember(coverUrls.size) { Animatable(0f) }
    var spinAngleDeg by remember { mutableFloatStateOf(0f) }
    var scratchVelocityDeg by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(coverUrls.size) {
        fanAnim.snapTo(0f)
        fanAnim.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.64f, stiffness = 210f)
        )
    }

    LaunchedEffect(isPlaying) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                val dt = if (lastNs == 0L) 0.016f else ((ns - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNs = ns
                val baseSpeed = if (isPlaying) 52f else 8f
                spinAngleDeg = (spinAngleDeg + (baseSpeed + scratchVelocityDeg) * dt) % 360f
                scratchVelocityDeg *= exp((-4.5f * dt).toDouble()).toFloat()
                if (abs(scratchVelocityDeg) < 0.2f) scratchVelocityDeg = 0f
            }
        }
    }

    val fan = fanAnim.value.coerceIn(0f, 1.15f)
    val sleeveSize = size * 0.72f
    val discSize = size * 0.68f
    val primaryArt = coverUrls.getOrNull(0)
    val backArt1 = coverUrls.getOrNull(1)
    val backArt2 = coverUrls.getOrNull(2)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .width(size * 1.38f)
            .height(size)
            .pointerInput(Unit) {
                detectHorizontalDragGestures { _, dragAmount ->
                    scratchVelocityDeg = (scratchVelocityDeg + dragAmount * 4.2f).coerceIn(-460f, 460f)
                }
            }
    ) {
        // Back-left fanned sleeve #3
        Box(
            modifier = Modifier
                .size(sleeveSize * 0.86f)
                .graphicsLayer {
                    translationX = -size.toPx() * 0.27f * fan
                    translationY = 8.dp.toPx() * fan
                    rotationZ = -13f * fan
                    alpha = 0.58f * fan.coerceIn(0f, 1f)
                }
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF1D2230))
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
        ) {
            if (!backArt2.isNullOrBlank()) {
                AsyncImage(
                    model = backArt2,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                VinylPlaceholderSleeveArt(accentColor = accentColor.copy(alpha = 0.55f), variant = 2)
            }
        }

        // Back-right fanned sleeve #2
        Box(
            modifier = Modifier
                .size(sleeveSize * 0.90f)
                .graphicsLayer {
                    translationX = -size.toPx() * 0.14f * fan
                    translationY = 4.dp.toPx() * fan
                    rotationZ = -6.5f * fan
                    alpha = 0.78f * fan.coerceIn(0f, 1f)
                }
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF181C28))
                .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(18.dp))
        ) {
            if (!backArt1.isNullOrBlank()) {
                AsyncImage(
                    model = backArt1,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                VinylPlaceholderSleeveArt(accentColor = accentColor.copy(alpha = 0.75f), variant = 1)
            }
        }

        // Spinning 12" Micro-Grooved Vinyl LP emerging from right side of primary sleeve
        Canvas(
            modifier = Modifier
                .size(discSize)
                .graphicsLayer {
                    translationX = size.toPx() * 0.28f * fan
                    rotationZ = spinAngleDeg
                }
        ) {
            val r = this.size.minDimension * 0.5f
            val c = Offset(this.size.width * 0.5f, this.size.height * 0.5f)

            // Matte obsidian vinyl body
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF20222A), Color(0xFF0E1015), Color(0xFF191C24)),
                    center = c,
                    radius = r
                ),
                radius = r,
                center = c
            )

            // Specular anisotropic vinyl sheen wedge
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.14f),
                        Color.Transparent,
                        accentColor.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = c
                ),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = true
            )

            // Concentric pressed micro-grooves
            for (g in 4..10) {
                val frac = 0.38f + g * 0.056f
                drawCircle(
                    color = Color.White.copy(alpha = if (g % 3 == 0) 0.11f else 0.05f),
                    radius = r * frac,
                    center = c,
                    style = Stroke(width = 0.8.dp.toPx())
                )
            }

            // Outer rim bevel
            drawCircle(
                color = Color.White.copy(alpha = 0.22f),
                radius = r - 1.dp.toPx(),
                center = c,
                style = Stroke(width = 1.2.dp.toPx())
            )

            // Center label disc
            drawCircle(color = accentColor, radius = r * 0.34f, center = c)
            drawCircle(
                color = Color(0xFF111319),
                radius = r * 0.26f,
                center = c,
                style = Stroke(width = 1.4.dp.toPx())
            )
            // Spindle index marker dot (shows rotation clearly!)
            drawCircle(
                color = Color(0xFF111319),
                radius = r * 0.05f,
                center = Offset(c.x, c.y - r * 0.18f)
            )
            // Center spindle hole
            drawCircle(color = Color(0xFF0E1015), radius = r * 0.085f, center = c)
            drawCircle(
                color = Color.White.copy(alpha = 0.45f),
                radius = r * 0.085f,
                center = c,
                style = Stroke(width = 1.dp.toPx())
            )
        }

        // Foreground Primary Sleeve
        Box(
            contentAlignment = Alignment.BottomStart,
            modifier = Modifier
                .size(sleeveSize)
                .graphicsLayer {
                    translationX = -size.toPx() * 0.06f * fan
                    scaleX = 0.92f + 0.08f * fan.coerceIn(0f, 1f)
                    scaleY = 0.92f + 0.08f * fan.coerceIn(0f, 1f)
                }
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF151822))
                .border(1.4.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
        ) {
            if (!primaryArt.isNullOrBlank()) {
                AsyncImage(
                    model = primaryArt,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                VinylPlaceholderSleeveArt(accentColor = accentColor, variant = 0)
            }

            // Crisp silkscreened catalog spine stamp at bottom-left
            Box(
                modifier = Modifier
                    .padding(8.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xCC111319))
                    .border(0.8.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = centerLabelText,
                    color = Color(0xFFF4F1EA),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun VinylPlaceholderSleeveArt(
    accentColor: Color,
    variant: Int
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF1A1E2B), Color(0xFF10131C)),
                start = Offset.Zero,
                end = Offset(w, h)
            )
        )
        // Precision Swiss industrial geometric rings
        val cx = w * (0.5f + (variant - 1) * 0.12f)
        val cy = h * 0.46f
        for (i in 1..4) {
            drawCircle(
                color = accentColor.copy(alpha = (0.34f - i * 0.06f).coerceAtLeast(0.06f)),
                radius = size.minDimension * (0.14f * i),
                center = Offset(cx, cy),
                style = Stroke(width = 1.6.dp.toPx())
            )
        }
        drawCircle(
            color = accentColor,
            radius = size.minDimension * 0.10f,
            center = Offset(cx, cy)
        )
        // Fine technical grid hairlines
        drawLine(
            color = Color.White.copy(alpha = 0.09f),
            start = Offset(0f, h * 0.78f),
            end = Offset(w, h * 0.78f),
            strokeWidth = 1.dp.toPx()
        )
    }
}

// =================================================================================================
// 24-HOUR HARDWARE LISTENING RHYTHM CHRONOGRAPH DIAL
// =================================================================================================

/**
 * Interactive 24-hour radial chronograph visualizer mapping listening density across every hour
 * of the day. Features machined bezel ticks, peak-hour phosphor sector, sweep needle, and tap
 * inspection of any hour slot.
 */
@Composable
fun BounzeRadialClockVisualizer(
    hourlyActivity24: List<Int>,
    accentColor: Color,
    peakHourLabel: String,
    selectedHour: Int? = null,
    onSelectHour: ((Int) -> Unit)? = null,
    size: Dp = 216.dp,
    modifier: Modifier = Modifier
) {
    val safeHours = remember(hourlyActivity24) {
        List(24) { idx -> hourlyActivity24.getOrElse(idx) { 0 }.coerceAtLeast(0) }
    }
    val maxVal = remember(safeHours) { (safeHours.maxOrNull() ?: 1).coerceAtLeast(1) }
    val peakIdx = remember(safeHours) { safeHours.indices.maxByOrNull { safeHours[it] } ?: 21 }

    val revealAnim = remember(safeHours) { Animatable(0f) }
    LaunchedEffect(safeHours) {
        revealAnim.snapTo(0f)
        revealAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1050, easing = CalligraphicNibEasing)
        )
    }

    val inf = rememberInfiniteTransition(label = "chronograph_sweep")
    val sweepDeg by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "chronograph_radar_sweep"
    )

    val activeIdx = selectedHour?.coerceIn(0, 23) ?: peakIdx
    val activeCount = safeHours[activeIdx]
    val activeHourText = remember(activeIdx) { format24HourShort(activeIdx) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .pointerInput(onSelectHour) {
                if (onSelectHour == null) return@pointerInput
                detectTapGestures { pos ->
                    val cx = this.size.width * 0.5f
                    val cy = this.size.height * 0.5f
                    val angleRad = atan2((pos.y - cy).toDouble(), (pos.x - cx).toDouble())
                    val degFromTop = ((angleRad * 180.0 / PI) + 90.0 + 360.0) % 360.0
                    val hour = floor(degFromTop / 15.0).toInt().coerceIn(0, 23)
                    onSelectHour(hour)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = this.size.minDimension * 0.5f
            val c = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
            val reveal = revealAnim.value.coerceIn(0f, 1f)

            // Machined recessed dial face
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF1A1F2E), Color(0xFF10131D)),
                    center = c,
                    radius = r
                ),
                radius = r,
                center = c
            )

            // Outer calibrated bezel ring & inner reference rings
            drawCircle(
                color = Color.White.copy(alpha = 0.16f),
                radius = r - 1.5.dp.toPx(),
                center = c,
                style = Stroke(width = 1.4.dp.toPx())
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = r * 0.66f,
                center = c,
                style = Stroke(
                    width = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 7f))
                )
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.10f),
                radius = r * 0.38f,
                center = c,
                style = Stroke(width = 1.dp.toPx())
            )

            // Subtle rotating radar sweep arc
            drawArc(
                brush = Brush.sweepGradient(
                    colorStops = arrayOf(
                        0f to Color.Transparent,
                        0.82f to Color.Transparent,
                        0.96f to accentColor.copy(alpha = 0.18f),
                        1f to accentColor.copy(alpha = 0.32f)
                    ),
                    center = c
                ),
                startAngle = sweepDeg - 90f,
                sweepAngle = 360f,
                useCenter = true
            )

            // 24 radial spoke energy bars
            val innerR = r * 0.42f
            val maxBarLen = r * 0.48f
            for (h in 0 until 24) {
                val deg = h * 15f - 90f
                val rad = (deg * PI / 180.0).toFloat()
                val norm = (safeHours[h].toFloat() / maxVal.toFloat()).coerceIn(0.08f, 1f)
                val barLen = maxBarLen * norm * reveal
                val isHighlighted = h == activeIdx
                val isPeak = h == peakIdx

                val startPt = Offset(c.x + cos(rad) * innerR, c.y + sin(rad) * innerR)
                val endPt = Offset(c.x + cos(rad) * (innerR + barLen), c.y + sin(rad) * (innerR + barLen))

                val barColor = when {
                    isHighlighted -> Color.White
                    isPeak -> accentColor
                    norm > 0.65f -> accentColor.copy(alpha = 0.82f)
                    else -> accentColor.copy(alpha = 0.36f)
                }

                drawLine(
                    color = barColor,
                    start = startPt,
                    end = endPt,
                    strokeWidth = if (isHighlighted || isPeak) 4.4.dp.toPx() else 2.8.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Cardinal hour bezel ticks (00, 06, 12, 18)
                val tickOuter = r - 4.dp.toPx()
                val tickInner = if (h % 6 == 0) r - 11.dp.toPx() else r - 7.5.dp.toPx()
                drawLine(
                    color = if (h % 6 == 0) Color.White.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.22f),
                    start = Offset(c.x + cos(rad) * tickInner, c.y + sin(rad) * tickInner),
                    end = Offset(c.x + cos(rad) * tickOuter, c.y + sin(rad) * tickOuter),
                    strokeWidth = if (h % 6 == 0) 1.6.dp.toPx() else 0.9.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Center machined hub plate
            drawCircle(color = Color(0xFF121520), radius = r * 0.35f, center = c)
            drawCircle(
                color = accentColor.copy(alpha = 0.55f),
                radius = r * 0.35f,
                center = c,
                style = Stroke(width = 1.4.dp.toPx())
            )
        }

        // Center tabular chronograph readout
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = if (selectedHour != null) "HOUR" else "PEAK",
                color = accentColor,
                fontFamily = FontFamily.Monospace,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (selectedHour != null) activeHourText else peakHourLabel.substringBefore(" "),
                color = Color(0xFFF4F1EA),
                fontFamily = FontFamily.Monospace,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${activeCount}x",
                color = Color(0xFF94A3B8),
                fontFamily = FontFamily.Monospace,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun format24HourShort(hour: Int): String = when {
    hour == 0 -> "12 AM"
    hour < 12 -> "$hour AM"
    hour == 12 -> "12 PM"
    else -> "${hour - 12} PM"
}

// =================================================================================================
// HARMONIC OSCILLOSCOPE HAIRLINE DIVIDER & LIQUID TRANSITION CURTAIN
// =================================================================================================

/**
 * Precision oscilloscope wave hairline divider for framing industrial hardware sections.
 */
@Composable
fun BounzeHarmonicWaveDivider(
    accentColor: Color,
    isAnimated: Boolean = true,
    amplitudeDp: Dp = 4.dp,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "harmonic_divider")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "harmonic_divider_phase"
    )

    Canvas(modifier = modifier.fillMaxWidth().height(amplitudeDp * 2.6f)) {
        val w = size.width
        val cy = size.height * 0.5f
        val amp = amplitudeDp.toPx()
        val p = if (isAnimated) phase else 0f

        val wave = Path()
        val segments = 64
        for (i in 0..segments) {
            val frac = i.toFloat() / segments
            val x = frac * w
            val envelope = sin((frac * PI).toDouble()).toFloat().pow(1.4f)
            val y = cy + sin((frac * 18.0 + p).toDouble()).toFloat() * amp * envelope
            if (i == 0) wave.moveTo(x, y) else wave.lineTo(x, y)
        }

        drawPath(
            path = wave,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    accentColor.copy(alpha = 0.72f),
                    Color.White.copy(alpha = 0.85f),
                    accentColor.copy(alpha = 0.72f),
                    Color.Transparent
                )
            ),
            style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

/**
 * Playful liquid surface-tension wave curtain that sweeps cleanly across a stage whenever
 * [transitionNonce] increments (such as flipping between BOUNZEBACK '26 slides).
 */
@Composable
fun BounzeLiquidTransitionCurtain(
    transitionNonce: Int,
    direction: Int = 1,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val sweep = remember { Animatable(1f) }
    LaunchedEffect(transitionNonce) {
        if (transitionNonce > 0) {
            sweep.snapTo(0f)
            sweep.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
        }
    }

    val p = sweep.value
    if (p >= 0.995f) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val bandAlpha = sin((p * PI).toDouble()).toFloat() * 0.28f
        val forward = direction >= 0
        val frontX = if (forward) w * (1.15f - p * 1.30f) else w * (-0.15f + p * 1.30f)
        val bandW = w * 0.26f

        val crestPath = Path().apply {
            moveTo(frontX, 0f)
            val steps = 16
            for (i in 0..steps) {
                val fy = i.toFloat() / steps
                val y = fy * h
                val ripple = sin((fy * 10.0 + p * 14.0).toDouble()).toFloat() * 14.dp.toPx()
                lineTo(frontX + ripple, y)
            }
            val backX = if (forward) frontX + bandW else frontX - bandW
            lineTo(backX, h)
            lineTo(backX, 0f)
            close()
        }

        drawPath(
            path = crestPath,
            brush = Brush.horizontalGradient(
                colors = if (forward) {
                    listOf(Color.White.copy(alpha = bandAlpha * 1.2f), accentColor.copy(alpha = bandAlpha), Color.Transparent)
                } else {
                    listOf(Color.Transparent, accentColor.copy(alpha = bandAlpha), Color.White.copy(alpha = bandAlpha * 1.2f))
                },
                startX = min(frontX, if (forward) frontX + bandW else frontX - bandW),
                endX = max(frontX, if (forward) frontX + bandW else frontX - bandW)
            )
        )
    }
}

// =================================================================================================
// 60FPS DEPTH-LAYERED AUDIO-REACTIVE FLOATING STUDIO OBJECTS OVERLAY
// =================================================================================================

private enum class FloatingStudioObjectKind {
    VINYL_DISC,
    MUSIC_NOTE,
    STARBURST,
    SOUND_RING,
    CASSETTE_MINI,
    PRISM_DIAMOND,
    WAVE_GLYPH,
    HEADPHONE_ARC
}

@Immutable
private data class FloatingStudioParticle(
    val kind: FloatingStudioObjectKind,
    val xFrac: Float,
    val yFrac: Float,
    val sizeDp: Float,
    val depthLayer: Float, // 0.45f far .. 1.0f near
    val speedFactor: Float,
    val phaseRad: Float,
    val rotSpeedDeg: Float,
    val alphaBase: Float
)

/**
 * 60fps Audio-Reactive Floating Studio Objects Backdrop:
 * Smoothly drifts depth-layered translucent vinyl discs, musical notes, starburst sparks,
 * soundwave rings, mini cassettes, prism diamonds, wave glyphs, and studio headphone arcs with
 * parallax depth planes and real-time beat-reactive breathing.
 *
 * Preserves 100% compatibility with existing callers (`BounzeSplashScreen`, `BounzeBounzeback26DeluxeDeck`).
 */
@Composable
fun BounzeFloatingStudioObjectsOverlay(
    accentColor: Color,
    secondaryColor: Color = Color(0xFFA78BFA),
    particleCount: Int = 14,
    modifier: Modifier = Modifier
) {
    val telemetry by AudioAnalysisBus.telemetry.collectAsState()
    var elapsedSec by remember { mutableFloatStateOf(0f) }

    val particles = remember(particleCount) {
        val kinds = FloatingStudioObjectKind.values()
        List(particleCount.coerceIn(6, 26)) { idx ->
            val h = ((idx + 1) * 2654435761L).toInt()
            val xF = ((h and 0xFF) / 255f).coerceIn(0.06f, 0.94f)
            val yF = (((h shr 8) and 0xFF) / 255f).coerceIn(0.05f, 0.95f)
            val depth = 0.50f + ((idx % 4) * 0.16f)
            val sz = (13f + (((h shr 16) and 0x1F) * 0.88f)) * depth
            val sp = (0.22f + (((h shr 21) and 0x0F) / 26f)) * depth
            val ph = (idx * 0.93f) % (2f * PI.toFloat())
            val rot = if (idx % 2 == 0) (12f + (idx % 5) * 5.5f) else -(11f + (idx % 4) * 6.5f)
            FloatingStudioParticle(
                kind = kinds[idx % kinds.size],
                xFrac = xF,
                yFrac = yF,
                sizeDp = sz,
                depthLayer = depth,
                speedFactor = sp,
                phaseRad = ph,
                rotSpeedDeg = rot,
                alphaBase = (0.11f + (idx % 4) * 0.042f) * depth
            )
        }
    }

    LaunchedEffect(Unit) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    elapsedSec += dt
                }
                lastNs = ns
            }
        }
    }

    val beatKick = telemetry.beatPulse.coerceIn(0f, 1f)
    val bassLift = telemetry.bassEnergy.coerceIn(0f, 1f)

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        particles.forEachIndexed { idx, p ->
            val driftScale = p.depthLayer
            val driftX = sin((elapsedSec * p.speedFactor + p.phaseRad).toDouble()).toFloat() * 19.dp.toPx() * driftScale
            val driftY = cos((elapsedSec * p.speedFactor * 0.82f + p.phaseRad).toDouble()).toFloat() * 23.dp.toPx() * driftScale
            val cx = (p.xFrac * w + driftX).coerceIn(0f, w)
            val cy = (p.yFrac * h + driftY).coerceIn(0f, h)
            val radius = p.sizeDp.dp.toPx() * (1f + beatKick * 0.14f + bassLift * 0.06f)
            val tint = (if (idx % 2 == 0) accentColor else secondaryColor).copy(
                alpha = (p.alphaBase + beatKick * 0.11f).coerceIn(0.07f, 0.44f)
            )
            val rotDeg = (elapsedSec * p.rotSpeedDeg) % 360f

            rotate(degrees = rotDeg, pivot = Offset(cx, cy)) {
                drawFloatingStudioObject(p.kind, Offset(cx, cy), radius, tint)
            }
        }
    }
}

private fun DrawScope.drawFloatingStudioObject(
    kind: FloatingStudioObjectKind,
    center: Offset,
    r: Float,
    color: Color
) {
    val sw = (r * 0.11f).coerceIn(1.1.dp.toPx(), 2.6.dp.toPx())
    when (kind) {
        FloatingStudioObjectKind.VINYL_DISC -> {
            drawCircle(color, radius = r, center = center, style = Stroke(width = sw))
            drawCircle(color.copy(alpha = color.alpha * 0.65f), radius = r * 0.68f, center = center, style = Stroke(width = sw * 0.65f))
            drawCircle(color.copy(alpha = color.alpha * 0.40f), radius = r * 0.48f, center = center, style = Stroke(width = sw * 0.5f))
            drawCircle(color, radius = r * 0.26f, center = center)
        }
        FloatingStudioObjectKind.MUSIC_NOTE -> {
            val headCenter = Offset(center.x - r * 0.24f, center.y + r * 0.42f)
            drawCircle(color, radius = r * 0.28f, center = headCenter)
            val stemTop = Offset(headCenter.x + r * 0.24f, center.y - r * 0.65f)
            drawLine(color, Offset(headCenter.x + r * 0.24f, headCenter.y), stemTop, strokeWidth = sw, cap = StrokeCap.Round)
            val flag = Path().apply {
                moveTo(stemTop.x, stemTop.y)
                cubicTo(
                    stemTop.x + r * 0.65f, stemTop.y + r * 0.12f,
                    stemTop.x + r * 0.55f, stemTop.y + r * 0.55f,
                    stemTop.x + r * 0.18f, stemTop.y + r * 0.64f
                )
            }
            drawPath(flag, color, style = Stroke(width = sw, cap = StrokeCap.Round))
        }
        FloatingStudioObjectKind.STARBURST -> {
            val pts = 4
            val path = Path()
            for (i in 0 until pts * 2) {
                val angle = (i * PI / pts).toFloat()
                val rad = if (i % 2 == 0) r else r * 0.30f
                val px = center.x + cos(angle) * rad
                val py = center.y + sin(angle) * rad
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
            drawPath(path, color)
        }
        FloatingStudioObjectKind.SOUND_RING -> {
            drawCircle(color, radius = r, center = center, style = Stroke(width = sw))
            drawCircle(color.copy(alpha = color.alpha * 0.55f), radius = r * 0.58f, center = center, style = Stroke(width = sw * 0.78f))
            drawCircle(color.copy(alpha = color.alpha * 0.85f), radius = r * 0.16f, center = center)
        }
        FloatingStudioObjectKind.CASSETTE_MINI -> {
            val cw = r * 1.66f
            val ch = r * 1.06f
            drawRoundRect(
                color = color,
                topLeft = Offset(center.x - cw * 0.5f, center.y - ch * 0.5f),
                size = Size(cw, ch),
                cornerRadius = CornerRadius(r * 0.22f, r * 0.22f),
                style = Stroke(width = sw)
            )
            drawCircle(color, radius = r * 0.18f, center = Offset(center.x - cw * 0.22f, center.y))
            drawCircle(color, radius = r * 0.18f, center = Offset(center.x + cw * 0.22f, center.y))
            drawLine(
                color = color.copy(alpha = color.alpha * 0.65f),
                start = Offset(center.x - cw * 0.22f, center.y + ch * 0.28f),
                end = Offset(center.x + cw * 0.22f, center.y + ch * 0.28f),
                strokeWidth = sw * 0.8f,
                cap = StrokeCap.Round
            )
        }
        FloatingStudioObjectKind.PRISM_DIAMOND -> {
            val diamond = Path().apply {
                moveTo(center.x, center.y - r)
                lineTo(center.x + r * 0.72f, center.y)
                lineTo(center.x, center.y + r)
                lineTo(center.x - r * 0.72f, center.y)
                close()
            }
            drawPath(diamond, color, style = Stroke(width = sw, join = StrokeJoin.Round))
            drawLine(
                color = color.copy(alpha = color.alpha * 0.55f),
                start = Offset(center.x, center.y - r),
                end = Offset(center.x, center.y + r),
                strokeWidth = sw * 0.65f
            )
        }
        FloatingStudioObjectKind.WAVE_GLYPH -> {
            val wave = Path().apply {
                moveTo(center.x - r, center.y)
                cubicTo(
                    center.x - r * 0.45f, center.y - r * 0.85f,
                    center.x + r * 0.45f, center.y + r * 0.85f,
                    center.x + r, center.y
                )
            }
            drawPath(wave, color, style = Stroke(width = sw, cap = StrokeCap.Round))
        }
        FloatingStudioObjectKind.HEADPHONE_ARC -> {
            val rectSize = Size(r * 1.55f, r * 1.45f)
            drawArc(
                color = color,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(center.x - rectSize.width * 0.5f, center.y - rectSize.height * 0.45f),
                size = rectSize,
                style = Stroke(width = sw, cap = StrokeCap.Round)
            )
            drawRoundRect(
                color = color,
                topLeft = Offset(center.x - rectSize.width * 0.55f, center.y + r * 0.08f),
                size = Size(r * 0.28f, r * 0.56f),
                cornerRadius = CornerRadius(r * 0.14f, r * 0.14f)
            )
            drawRoundRect(
                color = color,
                topLeft = Offset(center.x + rectSize.width * 0.27f, center.y + r * 0.08f),
                size = Size(r * 0.28f, r * 0.56f),
                cornerRadius = CornerRadius(r * 0.14f, r * 0.14f)
            )
        }
    }
}

// =================================================================================================
// INTERACTIVE TAP-TO-CHEER BOUNCY MASCOT STAGE COMPANION
// =================================================================================================

/**
 * Interactive Tap-to-Cheer BOUNZY Mascot Companion with spring squash-and-rebound physics,
 * beat-synced micro-bounce, concentric liquid cheer ripple, and celebratory burst droplets!
 *
 * Preserves 100% compatibility with all existing callers.
 */
@Composable
fun BounzeInteractiveMascotStageCompanion(
    defaultMood: BounzyMood,
    accentColor: Color,
    secondaryColor: Color,
    size: Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val telemetry by AudioAnalysisBus.telemetry.collectAsState()
    var cheerNonce by remember { mutableIntStateOf(0) }
    var activeMood by remember(defaultMood) { mutableStateOf(defaultMood) }
    val burstProgress = remember { Animatable(1f) }

    LaunchedEffect(cheerNonce) {
        if (cheerNonce > 0) {
            activeMood = when (cheerNonce % 3) {
                1 -> BounzyMood.CELEBRATE
                2 -> BounzyMood.EXCITED_JUMP
                else -> BounzyMood.DANCING_GROOVE
            }
            burstProgress.snapTo(0f)
            burstProgress.animateTo(1f, tween(760, easing = FastOutSlowInEasing))
            activeMood = defaultMood
        }
    }

    val hopScale by animateFloatAsState(
        targetValue = if (burstProgress.value < 0.42f) 1.20f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 430f),
        label = "mascot_tap_hop"
    )
    val beatLift = telemetry.beatPulse.coerceIn(0f, 1f) * 3.5f

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .bounzeSpringPress(pressedScale = 0.88f, hapticEnabled = false)
            .graphicsLayer {
                scaleX = hopScale
                scaleY = hopScale
                translationY = -beatLift
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                runCatching { view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) }
                cheerNonce++
            }
    ) {
        val bp = burstProgress.value
        if (bp < 0.985f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
                val maxR = this.size.minDimension * 0.58f
                val alpha = (1f - bp).coerceIn(0f, 1f)

                // Expanding liquid ring on tap cheer
                drawCircle(
                    color = accentColor.copy(alpha = alpha * 0.62f),
                    radius = maxR * (0.35f + bp * 0.72f),
                    center = c,
                    style = Stroke(width = (2.4.dp.toPx() * (1f - bp * 0.5f)).coerceAtLeast(1f))
                )

                // 10 radial burst droplets & micro stars
                for (i in 0 until 10) {
                    val ang = (i * 36.0) * PI / 180.0
                    val dist = maxR * (0.36f + bp * 0.74f)
                    val px = c.x + cos(ang).toFloat() * dist
                    val py = c.y + sin(ang).toFloat() * dist
                    val tint = (if (i % 2 == 0) accentColor else secondaryColor).copy(alpha = alpha)
                    if (i % 3 == 0) {
                        drawCalligraphicStarGlint(
                            center = Offset(px, py),
                            radiusPx = (4.2.dp.toPx() * (1f - bp * 0.45f)).coerceAtLeast(1f),
                            color = Color.White.copy(alpha = alpha),
                            accentTint = tint,
                            rotationDeg = bp * 90f
                        )
                    } else {
                        drawCircle(
                            color = tint,
                            radius = (3.4.dp.toPx() * (1f - bp * 0.52f)).coerceAtLeast(1f),
                            center = Offset(px, py)
                        )
                    }
                }
            }
        }
        BounzeMascotCanvas(
            mood = activeMood,
            accentColor = accentColor,
            secondaryColor = secondaryColor,
            modifier = Modifier.fillMaxSize()
        )
    }
}

// =================================================================================================
// HARDWARE TEMPO PENDULUM TACHOMETER, SEGMENTED METERS & STORY RAILS
// =================================================================================================

/**
 * Mechanical BPM metronome / sonic tachometer arc dial synced directly to [bpm].
 * Displays calibrated radial scale ticks, swinging phosphor pendulum needle, and tempo zone stamp.
 */
@Composable
fun BounzeTempoPendulumGauge(
    bpm: Int,
    accentColor: Color,
    isPlaying: Boolean = true,
    size: Dp = 204.dp,
    modifier: Modifier = Modifier
) {
    val safeBpm = bpm.coerceIn(55, 200)
    val halfBeatMs = ((60_000f / safeBpm).roundToInt()).coerceIn(240, 1200)
    val inf = rememberInfiniteTransition(label = "bounze_tempo_pendulum")
    val swingAngle by inf.animateFloat(
        initialValue = -34f,
        targetValue = 34f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = halfBeatMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pendulum_swing_deg"
    )
    val activeNeedleDeg = if (isPlaying) swingAngle else 0f
    val zoneLabel = remember(safeBpm) {
        when {
            safeBpm < 85 -> "VELVET BALLAD"
            safeBpm < 105 -> "CHILL POCKET"
            safeBpm < 126 -> "MID-TEMPO GROOVE"
            safeBpm < 146 -> "KINETIC DRIVE"
            else -> "HYPER SPRINT"
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val pivot = Offset(w * 0.5f, h * 0.78f)
            val arcR = min(w * 0.44f, h * 0.64f)

            // Recessed dial housing arc
            drawArc(
                color = Color.White.copy(alpha = 0.10f),
                startAngle = 212f,
                sweepAngle = 116f,
                useCenter = false,
                topLeft = Offset(pivot.x - arcR, pivot.y - arcR),
                size = Size(arcR * 2f, arcR * 2f),
                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
            )

            // Active tempo-zone phosphor arc proportional to BPM (55..200)
            val bpmFrac = ((safeBpm - 55f) / 145f).coerceIn(0.08f, 1f)
            drawArc(
                brush = Brush.horizontalGradient(
                    colors = listOf(accentColor.copy(alpha = 0.45f), accentColor, Color.White)
                ),
                startAngle = 212f,
                sweepAngle = 116f * bpmFrac,
                useCenter = false,
                topLeft = Offset(pivot.x - arcR, pivot.y - arcR),
                size = Size(arcR * 2f, arcR * 2f),
                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
            )

            // Calibrated scale ticks along tachometer arc
            val tickCount = 17
            for (t in 0..tickCount) {
                val frac = t.toFloat() / tickCount
                val deg = 212f + frac * 116f
                val rad = (deg * PI / 180.0).toFloat()
                val major = t % 4 == 0
                val inner = arcR - (if (major) 15.dp.toPx() else 10.dp.toPx())
                val outer = arcR - 5.dp.toPx()
                drawLine(
                    color = if (major) Color.White.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.25f),
                    start = Offset(pivot.x + cos(rad) * inner, pivot.y + sin(rad) * inner),
                    end = Offset(pivot.x + cos(rad) * outer, pivot.y + sin(rad) * outer),
                    strokeWidth = if (major) 1.8.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Swinging weighted mechanical pendulum needle
            rotate(degrees = activeNeedleDeg, pivot = pivot) {
                val tip = Offset(pivot.x, pivot.y - arcR + 4.dp.toPx())
                // Phosphor trail glow
                drawLine(
                    color = accentColor.copy(alpha = 0.30f),
                    start = pivot,
                    end = tip,
                    strokeWidth = 6.dp.toPx(),
                    cap = StrokeCap.Round
                )
                // Brushed aluminum shaft
                drawLine(
                    color = Color(0xFFF4F1EA),
                    start = pivot,
                    end = tip,
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                // Sliding counterweight block positioned according to BPM
                val weightY = pivot.y - arcR * (0.36f + bpmFrac * 0.42f)
                drawRoundRect(
                    color = accentColor,
                    topLeft = Offset(pivot.x - 8.dp.toPx(), weightY - 5.dp.toPx()),
                    size = Size(16.dp.toPx(), 10.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
                drawCircle(color = Color.White, radius = 3.2.dp.toPx(), center = tip)
            }

            // Machined brass/anodized pivot cap
            drawCircle(color = Color(0xFF141720), radius = 11.dp.toPx(), center = pivot)
            drawCircle(
                color = accentColor,
                radius = 11.dp.toPx(),
                center = pivot,
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(color = Color.White, radius = 3.dp.toPx(), center = pivot)
        }

        // Bottom silkscreened zone badge
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 2.dp)
        ) {
            Text(
                text = zoneLabel,
                color = accentColor,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Precision segmented hardware meter bar with smooth spring fill animation, tabular monospace
 * label/value header, and subtle graduated division ticks.
 */
@Composable
fun BounzeHardwareMeterBar(
    label: String,
    valueText: String,
    fraction: Float,
    accentColor: Color,
    triggerKey: Any = label,
    barHeight: Dp = 10.dp,
    modifier: Modifier = Modifier
) {
    val anim = remember(triggerKey) { Animatable(0f) }
    val clamped = fraction.coerceIn(0.04f, 1f)

    LaunchedEffect(clamped, triggerKey) {
        anim.snapTo(0f)
        anim.animateTo(
            targetValue = clamped,
            animationSpec = tween(durationMillis = 820, easing = CalligraphicNibEasing)
        )
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = label,
                color = Color(0xFFF4F1EA),
                fontFamily = FontFamily.Monospace,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            Text(
                text = valueText,
                color = accentColor,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .clip(CircleShape)
        ) {
            val w = size.width
            val h = size.height
            val fillW = (w * anim.value.coerceIn(0f, 1f)).coerceAtLeast(h)

            // Recessed track channel
            drawRoundRect(
                color = Color(0xFF222738),
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = CornerRadius(h * 0.5f, h * 0.5f)
            )

            // Active phosphor bar fill
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(accentColor.copy(alpha = 0.72f), accentColor, Color.White.copy(alpha = 0.92f)),
                    startX = 0f,
                    endX = fillW
                ),
                topLeft = Offset.Zero,
                size = Size(fillW, h),
                cornerRadius = CornerRadius(h * 0.5f, h * 0.5f)
            )

            // Graduated hardware tick notches across the bar
            val segments = 10
            for (s in 1 until segments) {
                val tx = w * (s.toFloat() / segments)
                drawLine(
                    color = Color(0xFF111319).copy(alpha = 0.45f),
                    start = Offset(tx, 0f),
                    end = Offset(tx, h),
                    strokeWidth = 1.2.dp.toPx()
                )
            }
        }
    }
}

/**
 * Interactive segmented story progress rail with active-segment fill animation and tap-to-jump.
 */
@Composable
fun BounzeStoryProgressRail(
    totalSlides: Int,
    currentIndex: Int,
    currentSlideProgress: Float,
    accentColor: Color,
    onSelectSlide: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth()
    ) {
        for (i in 0 until totalSlides) {
            val fillFrac = when {
                i < currentIndex -> 1f
                i == currentIndex -> currentSlideProgress.coerceIn(0.08f, 1f)
                else -> 0f
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(14.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelectSlide(i) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.6.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                ) {
                    if (fillFrac > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fillFrac)
                                .height(3.6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (i == currentIndex) accentColor else accentColor.copy(alpha = 0.80f)
                                )
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact circular 25-second preview progress ring for the floating Music On / Mute controller pill.
 */
@Composable
fun BounzeAudioPreviewProgressRing(
    progress: Float,
    isPlaying: Boolean,
    accentColor: Color,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val stroke = 2.2.dp.toPx()
        val inset = stroke * 0.6f
        val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
        val topLeft = Offset(inset, inset)

        drawArc(
            color = Color.White.copy(alpha = 0.18f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke)
        )

        if (isPlaying) {
            val sweep = (progress.coerceIn(0.02f, 1f)) * 360f
            drawArc(
                color = accentColor,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
    }
}
