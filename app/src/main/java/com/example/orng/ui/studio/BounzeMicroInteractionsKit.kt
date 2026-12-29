package com.example.orng.ui.studio

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.audio.AudioTelemetry
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun Modifier.bounzeSpringPress(
    enabled: Boolean = true,
    scaleDown: Float = 0.955f,
    enableHaptic: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    var pressed by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (pressed) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = 0.56f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "bounze_spring_press_scale"
    )
    val pressAlpha by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = tween(durationMillis = 90),
        label = "bounze_spring_press_alpha"
    )
    val interactionSource = remember { MutableInteractionSource() }

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            alpha = pressAlpha
        }
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            awaitPointerEventScope {
                while (true) {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    waitForUpOrCancellation()
                    pressed = false
                }
            }
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                if (enableHaptic) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            }
        )
}

fun Modifier.bounzeStaggeredReveal(
    index: Int,
    maxDelayMs: Int = 220,
    slidePx: Float = 20f
): Modifier = composed {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(index) {
        val stagger = (index.coerceIn(0, 10) * 24).coerceAtMost(maxDelayMs).toLong()
        if (stagger > 0L) delay(stagger)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.78f,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }
    this.graphicsLayer {
        val p = progress.value
        alpha = p.coerceIn(0f, 1f)
        translationY = (1f - p) * slidePx
        val s = 0.975f + (0.025f * p)
        scaleX = s
        scaleY = s
    }
}

fun Modifier.bounzeAmbientFloat(
    amplitudePx: Float = 4f,
    periodMs: Int = 2600,
    phaseOffset: Float = 0f
): Modifier = composed {
    val infinite = rememberInfiniteTransition(label = "bounze_ambient_float")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = periodMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bounze_ambient_float_phase"
    )
    this.graphicsLayer {
        translationY = sin(phase + phaseOffset) * amplitudePx
    }
}

@Composable
fun BounzeOdometerNumberText(
    value: Int,
    color: Color,
    fontSize: TextUnit = 14.sp,
    fontWeight: FontWeight = FontWeight.Black,
    fontFamily: FontFamily? = null,
    suffix: String = "",
    modifier: Modifier = Modifier
) {
    val formatted = remember(value, suffix) { "$value$suffix" }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        formatted.forEachIndexed { idx, ch ->
            AnimatedContent(
                targetState = ch,
                transitionSpec = {
                    (slideInVertically(
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)
                    ) { height -> height / 2 } + fadeIn(tween(140)))
                        .togetherWith(
                            slideOutVertically(
                                animationSpec = tween(120)
                            ) { height -> -height / 2 } + fadeOut(tween(110))
                        )
                        .using(SizeTransform(clip = false))
                },
                label = "odometer_char_$idx"
            ) { digit ->
                Text(
                    text = digit.toString(),
                    color = color,
                    fontSize = fontSize,
                    fontWeight = fontWeight,
                    fontFamily = fontFamily
                )
            }
        }
    }
}

@Composable
fun BounzeMicroEqualizerBars(
    isPlaying: Boolean,
    color: Color,
    telemetry: AudioTelemetry? = null,
    barCount: Int = 4,
    modifier: Modifier = Modifier.size(width = 18.dp, height = 14.dp)
) {
    val infinite = rememberInfiniteTransition(label = "bounze_micro_eq")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 820, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bounze_micro_eq_phase"
    )
    val energyBoost by animateFloatAsState(
        targetValue = if (!isPlaying) 0f else ((telemetry?.rms ?: 0.55f).coerceIn(0.28f, 1f)),
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "bounze_micro_eq_energy"
    )

    Canvas(modifier = modifier) {
        val count = barCount.coerceIn(3, 6)
        val gap = size.width * 0.12f
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(1.5f)
        for (i in 0 until count) {
            val wave = if (isPlaying) {
                val offset = i * 1.18f
                val s = (sin(phase * (1.1f + i * 0.15f) + offset) + 1f) * 0.5f
                (0.24f + s * 0.76f * energyBoost).coerceIn(0.20f, 1f)
            } else {
                0.22f
            }
            val barH = size.height * wave
            val x = i * (barWidth + gap)
            val y = size.height - barH
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth * 0.5f, barWidth * 0.5f)
            )
        }
    }
}

@Composable
fun BounzeLikeHeartMicroBurst(
    liked: Boolean,
    activeColor: Color = Color(0xFFFF4D6D),
    inactiveColor: Color = Color(0xFF9AA3B5),
    sizeDp: Dp = 24.dp,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val scaleAnim = remember { Animatable(1f) }
    val burstProgress = remember { Animatable(0f) }

    LaunchedEffect(liked) {
        if (liked) {
            scaleAnim.snapTo(0.72f)
            burstProgress.snapTo(0f)
            scaleAnim.animateTo(
                targetValue = 1.24f,
                animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessHigh)
            )
            scaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMedium)
            )
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
        } else {
            scaleAnim.animateTo(0.88f, tween(80))
            scaleAnim.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium))
        }
    }

    val tint by animateColorAsState(
        targetValue = if (liked) activeColor else inactiveColor,
        animationSpec = tween(180),
        label = "bounze_heart_tint"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(sizeDp + 12.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggle()
            }
    ) {
        Canvas(
            modifier = Modifier
                .size(sizeDp + 10.dp)
                .graphicsLayer {
                    scaleX = scaleAnim.value
                    scaleY = scaleAnim.value
                }
        ) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val bp = burstProgress.value
            if (liked && bp in 0.02f..0.96f) {
                val fade = (1f - bp).coerceIn(0f, 1f)
                val ringRadius = size.minDimension * (0.28f + bp * 0.24f)
                drawCircle(
                    color = activeColor.copy(alpha = fade * 0.45f),
                    radius = ringRadius,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.2f * fade)
                )
                for (i in 0 until 8) {
                    val angle = (i * 45f) * (PI.toFloat() / 180f)
                    val dist = size.minDimension * (0.24f + bp * 0.28f)
                    val px = cx + cos(angle) * dist
                    val py = cy + sin(angle) * dist
                    drawCircle(
                        color = if (i % 2 == 0) activeColor.copy(alpha = fade) else Color(0xFFFFD84D).copy(alpha = fade),
                        radius = (3.4f * fade).coerceAtLeast(0.8f),
                        center = Offset(px, py)
                    )
                }
            }

            val hw = size.minDimension * 0.34f
            val path = Path().apply {
                moveTo(cx, cy + hw * 0.88f)
                cubicTo(
                    cx - hw * 1.25f, cy + hw * 0.16f,
                    cx - hw * 1.05f, cy - hw * 0.92f,
                    cx, cy - hw * 0.26f
                )
                cubicTo(
                    cx + hw * 1.05f, cy - hw * 0.92f,
                    cx + hw * 1.25f, cy + hw * 0.16f,
                    cx, cy + hw * 0.88f
                )
                close()
            }
            if (liked) {
                drawPath(path = path, color = tint)
            } else {
                drawPath(
                    path = path,
                    color = tint,
                    style = Stroke(width = size.minDimension * 0.085f, cap = StrokeCap.Round)
                )
            }
        }
    }
}

@Composable
fun BounzeLivePulseBeacon(
    color: Color,
    isActive: Boolean = true,
    sizeDp: Dp = 10.dp,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "bounze_live_beacon")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bounze_live_beacon_pulse"
    )
    Canvas(modifier = modifier.size(sizeDp * 2f)) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val coreR = size.minDimension * 0.24f
        if (isActive) {
            drawCircle(
                color = color.copy(alpha = (1f - pulse) * 0.55f),
                radius = coreR + pulse * (size.minDimension * 0.26f),
                center = Offset(cx, cy)
            )
        }
        drawCircle(
            color = if (isActive) color else color.copy(alpha = 0.42f),
            radius = coreR,
            center = Offset(cx, cy)
        )
    }
}

@Composable
fun BounzeSpringSwitchCapsule(
    checked: Boolean,
    accentColor: Color,
    trackOffColor: Color,
    borderColor: Color,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 2.dp,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMedium),
        label = "bounze_switch_thumb_x"
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) accentColor else trackOffColor,
        animationSpec = tween(180),
        label = "bounze_switch_track"
    )
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .width(46.dp)
            .height(26.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(1.8.dp, borderColor, CircleShape)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            }
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(20.dp)
                .clip(CircleShape)
                .background(if (checked) Color(0xFF111114) else Color.White)
                .border(1.5.dp, borderColor, CircleShape)
        )
    }
}

@Composable
fun BounzeShimmerGlintOverlay(
    tint: Color = Color.White,
    periodMs: Int = 3600,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "bounze_glint_overlay")
    val sweep by infinite.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = periodMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bounze_glint_sweep"
    )
    Canvas(modifier = modifier) {
        val bandW = size.width * 0.32f
        val startX = sweep * size.width
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    tint.copy(alpha = 0.11f),
                    Color.Transparent
                ),
                start = Offset(startX - bandW, 0f),
                end = Offset(startX + bandW, size.height)
            )
        )
    }
}

@Composable
fun BounzeScrollReadingHairline(
    progress: Float,
    color: Color,
    trackColor: Color = Color.Transparent,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(2.dp)
) {
    val smoothProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "bounze_scroll_hairline"
    )
    Box(
        modifier = modifier.background(trackColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(smoothProgress)
                .background(color)
        )
    }
}
