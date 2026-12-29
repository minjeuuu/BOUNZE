package com.example.orng.ui.studio

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.audio.AudioAnalysisBus
import com.example.orng.ui.BounzeMascotCanvas
import com.example.orng.ui.BounzyMood
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Calligraphic Cursive Script Headline with animated fountain-pen draw-on flourish,
 * subtle ink shimmer sweep, and flowing letterform reveal for BOUNZEBACK '26 & Editorial Stories.
 */
@Composable
fun BounzeAnimatedCursiveHeadline(
    text: String,
    accentColor: Color,
    inkColor: Color = Color.White,
    subCaption: String = "",
    modifier: Modifier = Modifier
) {
    val drawProgress = remember(text) { Animatable(0f) }
    LaunchedEffect(text) {
        drawProgress.snapTo(0f)
        drawProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1050, easing = FastOutSlowInEasing)
        )
    }

    val inf = rememberInfiniteTransition(label = "cursive_shimmer")
    val shimmerShift by inf.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cursive_shimmer_shift"
    )
    val floatY by inf.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cursive_float_y"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth()
    ) {
        // Calligraphic Italic Script Display with soft kinetic entrance & ink-shimmer glow
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val p = drawProgress.value
                    alpha = p.coerceIn(0f, 1f)
                    translationY = (1f - p) * 18f + floatY
                    scaleX = 0.92f + p * 0.08f
                    scaleY = 0.92f + p * 0.08f
                }
        ) {
            // Soft luminous halo behind script text
            Text(
                text = text,
                fontFamily = FontFamily.Cursive,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Bold,
                fontSize = 46.sp,
                lineHeight = 50.sp,
                letterSpacing = 0.8.sp,
                textAlign = TextAlign.Center,
                color = accentColor.copy(alpha = 0.32f),
                modifier = Modifier.graphicsLayer {
                    translationY = 2.5f
                    scaleX = 1.015f
                }
            )
            Text(
                text = text,
                fontFamily = FontFamily.Cursive,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 46.sp,
                lineHeight = 50.sp,
                letterSpacing = 0.8.sp,
                textAlign = TextAlign.Center,
                color = inkColor
            )
        }

        // Animated Fountain-Pen Signature Flourish Underline drawn live with PathMeasure!
        Canvas(
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .height(26.dp)
        ) {
            val w = size.width
            val h = size.height
            val fullFlourish = Path().apply {
                moveTo(w * 0.06f, h * 0.62f)
                cubicTo(w * 0.28f, h * 0.14f, w * 0.56f, h * 0.88f, w * 0.88f, h * 0.34f)
                cubicTo(w * 0.96f, h * 0.20f, w * 0.90f, h * 0.06f, w * 0.78f, h * 0.28f)
                cubicTo(w * 0.66f, h * 0.52f, w * 0.78f, h * 0.84f, w * 0.95f, h * 0.58f)
            }
            val measure = PathMeasure()
            measure.setPath(fullFlourish, false)
            val seg = Path()
            val p = drawProgress.value.coerceIn(0f, 1f)
            if (p > 0.01f) {
                measure.getSegment(0f, measure.length * p, seg, true)
                val shimmerBrush = Brush.linearGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.55f),
                        Color.White,
                        accentColor,
                        accentColor.copy(alpha = 0.65f)
                    ),
                    start = Offset(w * (shimmerShift - 0.35f), 0f),
                    end = Offset(w * (shimmerShift + 0.35f), h)
                )
                // Soft outer glow stroke
                drawPath(
                    path = seg,
                    color = accentColor.copy(alpha = 0.26f),
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                // Crisp calligraphic nib stroke
                drawPath(
                    path = seg,
                    brush = shimmerBrush,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                // Moving ink sparkle at pen tip during draw-on
                if (p < 0.98f) {
                    val tip = measure.getPosition(measure.length * p)
                    drawCircle(Color.White, radius = 4.dp.toPx(), center = tip)
                    drawCircle(accentColor.copy(alpha = 0.45f), radius = 9.dp.toPx(), center = tip)
                }
            }
        }

        if (subCaption.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = subCaption,
                color = inkColor.copy(alpha = 0.72f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
        }
    }
}

private enum class FloatingStudioObjectKind { VINYL_DISC, MUSIC_NOTE, STARBURST, SOUND_RING, CASSETTE_MINI, PRISM_DIAMOND }

private data class FloatingStudioParticle(
    val kind: FloatingStudioObjectKind,
    val xFrac: Float,
    val yFrac: Float,
    val sizeDp: Float,
    val speedFactor: Float,
    val phaseRad: Float,
    val rotSpeedDeg: Float,
    val alphaBase: Float
)

/**
 * 60fps Audio-Reactive Floating Studio Objects Backdrop:
 * Smoothly drifts translucent vinyl discs, musical notes, starburst sparks, soundwave rings,
 * mini cassettes, and prism diamonds with subtle depth parallax and beat-reactive breathing.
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
        List(particleCount.coerceIn(6, 24)) { idx ->
            val h = ((idx + 1) * 2654435761L).toInt()
            val xF = ((h and 0xFF) / 255f).coerceIn(0.06f, 0.94f)
            val yF = (((h shr 8) and 0xFF) / 255f).coerceIn(0.05f, 0.95f)
            val sz = 14f + (((h shr 16) and 0x1F) * 0.9f)
            val sp = 0.25f + (((h shr 21) and 0x0F) / 24f)
            val ph = (idx * 0.93f) % (2f * PI.toFloat())
            val rot = if (idx % 2 == 0) 14f + (idx % 5) * 6f else -(12f + (idx % 4) * 7f)
            FloatingStudioParticle(
                kind = kinds[idx % kinds.size],
                xFrac = xF,
                yFrac = yF,
                sizeDp = sz,
                speedFactor = sp,
                phaseRad = ph,
                rotSpeedDeg = rot,
                alphaBase = 0.14f + (idx % 4) * 0.045f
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

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        particles.forEachIndexed { idx, p ->
            val driftX = sin((elapsedSec * p.speedFactor + p.phaseRad).toDouble()).toFloat() * 18.dp.toPx()
            val driftY = cos((elapsedSec * p.speedFactor * 0.8f + p.phaseRad).toDouble()).toFloat() * 22.dp.toPx()
            val cx = (p.xFrac * w + driftX).coerceIn(0f, w)
            val cy = (p.yFrac * h + driftY).coerceIn(0f, h)
            val radius = p.sizeDp.dp.toPx() * (1f + beatKick * 0.14f)
            val tint = (if (idx % 2 == 0) accentColor else secondaryColor).copy(
                alpha = (p.alphaBase + beatKick * 0.10f).coerceIn(0.08f, 0.42f)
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
    val sw = (r * 0.11f).coerceIn(1.2.dp.toPx(), 2.8.dp.toPx())
    when (kind) {
        FloatingStudioObjectKind.VINYL_DISC -> {
            drawCircle(color, radius = r, center = center, style = Stroke(width = sw))
            drawCircle(color.copy(alpha = color.alpha * 0.65f), radius = r * 0.66f, center = center, style = Stroke(width = sw * 0.65f))
            drawCircle(color, radius = r * 0.28f, center = center)
        }
        FloatingStudioObjectKind.MUSIC_NOTE -> {
            val headCenter = Offset(center.x - r * 0.25f, center.y + r * 0.42f)
            drawCircle(color, radius = r * 0.28f, center = headCenter)
            val stemTop = Offset(headCenter.x + r * 0.24f, center.y - r * 0.65f)
            drawLine(color, Offset(headCenter.x + r * 0.24f, headCenter.y), stemTop, strokeWidth = sw, cap = StrokeCap.Round)
            val flag = Path().apply {
                moveTo(stemTop.x, stemTop.y)
                cubicTo(stemTop.x + r * 0.65f, stemTop.y + r * 0.12f, stemTop.x + r * 0.55f, stemTop.y + r * 0.55f, stemTop.x + r * 0.18f, stemTop.y + r * 0.64f)
            }
            drawPath(flag, color, style = Stroke(width = sw, cap = StrokeCap.Round))
        }
        FloatingStudioObjectKind.STARBURST -> {
            val pts = 8
            val path = Path()
            for (i in 0 until pts * 2) {
                val angle = (i * PI / pts).toFloat()
                val rad = if (i % 2 == 0) r else r * 0.36f
                val px = center.x + cos(angle) * rad
                val py = center.y + sin(angle) * rad
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
            drawPath(path, color)
        }
        FloatingStudioObjectKind.SOUND_RING -> {
            drawCircle(color, radius = r, center = center, style = Stroke(width = sw))
            drawCircle(color.copy(alpha = color.alpha * 0.55f), radius = r * 0.55f, center = center, style = Stroke(width = sw * 0.8f))
        }
        FloatingStudioObjectKind.CASSETTE_MINI -> {
            val cw = r * 1.65f
            val ch = r * 1.05f
            drawRoundRect(
                color = color,
                topLeft = Offset(center.x - cw * 0.5f, center.y - ch * 0.5f),
                size = Size(cw, ch),
                cornerRadius = CornerRadius(r * 0.22f, r * 0.22f),
                style = Stroke(width = sw)
            )
            drawCircle(color, radius = r * 0.18f, center = Offset(center.x - cw * 0.22f, center.y))
            drawCircle(color, radius = r * 0.18f, center = Offset(center.x + cw * 0.22f, center.y))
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
        }
    }
}

/**
 * Interactive Tap-to-Cheer Bouncy Mascot Companion with burst celebration particles!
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
    var cheerNonce by remember { mutableIntStateOf(0) }
    var activeMood by remember(defaultMood) { mutableStateOf(defaultMood) }
    val burstProgress = remember { Animatable(1f) }

    LaunchedEffect(cheerNonce) {
        if (cheerNonce > 0) {
            activeMood = if (cheerNonce % 2 == 1) BounzyMood.CELEBRATE else BounzyMood.EXCITED_JUMP
            burstProgress.snapTo(0f)
            burstProgress.animateTo(1f, tween(680, easing = FastOutSlowInEasing))
            activeMood = defaultMood
        }
    }

    val hopScale by animateFloatAsState(
        targetValue = if (burstProgress.value < 0.45f) 1.18f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 420f),
        label = "mascot_tap_hop"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = hopScale
                scaleY = hopScale
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                cheerNonce++
            }
    ) {
        val bp = burstProgress.value
        if (bp < 0.98f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
                val maxR = this.size.minDimension * 0.55f
                val alpha = (1f - bp).coerceIn(0f, 1f)
                for (i in 0 until 8) {
                    val ang = (i * 45.0) * PI / 180.0
                    val dist = maxR * (0.4f + bp * 0.65f)
                    val px = c.x + cos(ang).toFloat() * dist
                    val py = c.y + sin(ang).toFloat() * dist
                    drawCircle(
                        color = (if (i % 2 == 0) accentColor else secondaryColor).copy(alpha = alpha),
                        radius = (3.5.dp.toPx() * (1f - bp * 0.5f)),
                        center = Offset(px, py)
                    )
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
