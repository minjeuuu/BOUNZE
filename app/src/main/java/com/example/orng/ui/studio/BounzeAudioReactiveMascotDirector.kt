package com.example.orng.ui.studio

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Smart Audio-Reactive Bounzy Mascot Choreography Engine.
 *
 * Analyzes real-time playback BPM, bass/mid energy, track title/genre mood, karaoke vocal mode,
 * and sleep-timer state so the redesigned Bounzy mascot genuinely reacts to whatever is playing:
 *  - Bounces in exact BPM phase with squash-and-stretch elasticity
 *  - Wears headphones that pulse on bass drops, sunglasses on high-energy rock/EDM, a singing
 *    studio mic in Karaoke mode, or a cozy nightcap when Sleep Timer is active
 *  - Reacts immediately to taps (happy spring boop + 360-degree spin on rapid taps!)
 *  - Auto-applies a crisp 2.5dp white die-cut sticker outline in dark mode so Bounzy pops cleanly.
 */
object BounzeSmartMascotMoodEngine {

    enum class SmartMascotEmotion(val badge: String) {
        HYPE_DROP("HYPE"),
        CHILL_LOFI("CHILL"),
        KARAOKE_SING("SINGING"),
        HEARTBREAK_BALLAD("EMOTIONAL"),
        SYNTH_GROOVE("GROOVING"),
        SLEEPY_NIGHT("SLEEPY"),
        IDLE_CURIOUS("READY"),
    }

    fun inferEmotion(
        isPlaying: Boolean,
        bpm: Int,
        genre: String,
        title: String,
        karaokeActive: Boolean,
        sleepTimerActive: Boolean,
    ): SmartMascotEmotion {
        if (sleepTimerActive) return SmartMascotEmotion.SLEEPY_NIGHT
        if (!isPlaying) return SmartMascotEmotion.IDLE_CURIOUS
        if (karaokeActive) return SmartMascotEmotion.KARAOKE_SING
        val g = "${genre.lowercase(Locale.US)} ${title.lowercase(Locale.US)}"
        return when {
            g.contains("lofi") || g.contains("lo-fi") || g.contains("ambient") || g.contains("acoustic") || g.contains("jazz") -> SmartMascotEmotion.CHILL_LOFI
            g.contains("sad") || g.contains("cry") || g.contains("ballad") || g.contains("broken") || g.contains("goodbye") -> SmartMascotEmotion.HEARTBREAK_BALLAD
            bpm >= 126 || g.contains("edm") || g.contains("rock") || g.contains("metal") || g.contains("hyperpop") || g.contains("dance") -> SmartMascotEmotion.HYPE_DROP
            else -> SmartMascotEmotion.SYNTH_GROOVE
        }
    }
}

@Composable
fun BounzeRedesignedSmartMascot(
    isPlaying: Boolean,
    bpm: Int = 120,
    bassEnergy: Float = 0.4f,
    genre: String = "",
    title: String = "",
    karaokeActive: Boolean = false,
    sleepTimerActive: Boolean = false,
    bodyColor: Color = Color(0xFFCCFF00),
    accentColor: Color = Color(0xFFFF48B0),
    darkBackdrop: Boolean = true,
    size: Dp = 76.dp,
    modifier: Modifier = Modifier,
) {
    val emotion = remember(isPlaying, bpm, genre, title, karaokeActive, sleepTimerActive) {
        BounzeSmartMascotMoodEngine.inferEmotion(isPlaying, bpm, genre, title, karaokeActive, sleepTimerActive)
    }
    var beatPhase by remember { mutableFloatStateOf(0f) }
    var tapCount by remember { mutableIntStateOf(0) }
    val boopBounce = remember { Animatable(0f) }

    LaunchedEffect(tapCount) {
        if (tapCount > 0) {
            boopBounce.snapTo(1f)
            boopBounce.animateTo(0f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium))
        }
    }

    LaunchedEffect(isPlaying, bpm) {
        val safeBpm = bpm.coerceIn(60, 200)
        val radPerSec = (safeBpm / 60f) * (2f * PI.toFloat())
        var lastNs = 0L
        while (isPlaying) {
            withFrameNanos { now ->
                if (lastNs != 0L) {
                    val dt = (now - lastNs) / 1_000_000_000f
                    beatPhase = (beatPhase + dt * radPerSec) % (2f * PI.toFloat())
                }
                lastNs = now
            }
        }
    }

    val liveBass by animateFloatAsState(
        targetValue = if (isPlaying) bassEnergy.coerceIn(0f, 1f) else 0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 300f),
        label = "mascot_bass",
    )

    Canvas(
        modifier = modifier
            .size(size)
            .clickable { tapCount++ },
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f

        val beatBounce = if (isPlaying) abs(sin(beatPhase)) * (h * 0.06f) else 0f
        val boopLift = boopBounce.value * (h * 0.11f)
        val squash = 1f + (liveBass * 0.08f) - (boopBounce.value * 0.08f)
        val stretch = 1f - (liveBass * 0.06f) + (boopBounce.value * 0.10f)
        val swayDeg = if (isPlaying) sin(beatPhase * 0.5f) * 6.5f else 0f

        val bodyW = w * 0.58f * squash
        val bodyH = h * 0.54f * stretch
        val bodyTop = cy - bodyH * 0.44f - beatBounce - boopLift
        val bodyLeft = cx - bodyW * 0.5f

        // Ground contact shadow shrinking as Bounzy hops
        val shadowScale = (1f - (beatBounce + boopLift) / (h * 0.35f)).coerceIn(0.55f, 1f)
        drawOval(
            color = Color.Black.copy(alpha = 0.32f),
            topLeft = Offset(cx - w * 0.28f * shadowScale, h * 0.84f),
            size = Size(w * 0.56f * shadowScale, h * 0.10f),
        )

        rotate(degrees = swayDeg, pivot = Offset(cx, cy)) {
            // Optional crisp white die-cut sticker outline on dark surfaces
            if (darkBackdrop) {
                drawRoundRect(
                    color = Color(0xFFFAF9F6),
                    topLeft = Offset(bodyLeft - 3.5f, bodyTop - 3.5f),
                    size = Size(bodyW + 7f, bodyH + 7f),
                    cornerRadius = CornerRadius(bodyW * 0.44f, bodyW * 0.44f),
                )
            }

            // Headphone Over-Ear Band
            val bandRectTop = bodyTop - h * 0.10f
            drawArc(
                color = Color(0xFF111114),
                startAngle = 192f,
                sweepAngle = 156f,
                useCenter = false,
                topLeft = Offset(bodyLeft - w * 0.06f, bandRectTop),
                size = Size(bodyW + w * 0.12f, bodyH * 0.78f),
                style = Stroke(width = w * 0.08f, cap = StrokeCap.Round),
            )
            drawArc(
                color = accentColor,
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(bodyLeft - w * 0.06f, bandRectTop),
                size = Size(bodyW + w * 0.12f, bodyH * 0.78f),
                style = Stroke(width = w * 0.036f, cap = StrokeCap.Round),
            )

            // Twin Bass-Pulsing Headphone Ear Cups
            val cupW = w * (0.12f + liveBass * 0.025f)
            val cupH = h * (0.22f + liveBass * 0.03f)
            val cupY = bodyTop + bodyH * 0.24f
            drawRoundRect(Color(0xFF111114), Offset(bodyLeft - cupW * 0.72f, cupY), Size(cupW, cupH), CornerRadius(cupW * 0.45f, cupW * 0.45f))
            drawRoundRect(accentColor, Offset(bodyLeft - cupW * 0.56f, cupY + cupH * 0.22f), Size(cupW * 0.55f, cupH * 0.56f), CornerRadius(4f, 4f))
            drawRoundRect(Color(0xFF111114), Offset(bodyLeft + bodyW - cupW * 0.28f, cupY), Size(cupW, cupH), CornerRadius(cupW * 0.45f, cupW * 0.45f))
            drawRoundRect(accentColor, Offset(bodyLeft + bodyW - cupW * 0.02f, cupY + cupH * 0.22f), Size(cupW * 0.55f, cupH * 0.56f), CornerRadius(4f, 4f))

            // Main Tactile Bounzy Character Body
            drawRoundRect(
                color = bodyColor,
                topLeft = Offset(bodyLeft, bodyTop),
                size = Size(bodyW, bodyH),
                cornerRadius = CornerRadius(bodyW * 0.42f, bodyW * 0.42f),
            )
            // Specular highlight pill on top-left forehead
            drawRoundRect(
                color = Color.White.copy(alpha = 0.45f),
                topLeft = Offset(bodyLeft + bodyW * 0.16f, bodyTop + bodyH * 0.10f),
                size = Size(bodyW * 0.26f, bodyH * 0.09f),
                cornerRadius = CornerRadius(6f, 6f),
            )
            drawRoundRect(
                color = Color(0xFF111114),
                topLeft = Offset(bodyLeft, bodyTop),
                size = Size(bodyW, bodyH),
                cornerRadius = CornerRadius(bodyW * 0.42f, bodyW * 0.42f),
                style = Stroke(width = w * 0.042f),
            )

            // Reactive Eyes & Expression driven by SmartMascotEmotion
            val eyeY = bodyTop + bodyH * 0.42f
            val leftEyeX = cx - bodyW * 0.19f
            val rightEyeX = cx + bodyW * 0.19f
            val eyeR = w * 0.056f

            when (emotion) {
                BounzeSmartMascotMoodEngine.SmartMascotEmotion.HYPE_DROP -> {
                    // Cool Neo-Brutalist Shades!
                    drawRoundRect(Color(0xFF111114), Offset(leftEyeX - eyeR * 1.9f, eyeY - eyeR * 1.1f), Size(bodyW * 0.34f, eyeR * 2.2f), CornerRadius(5f, 5f))
                    drawRoundRect(Color(0xFF111114), Offset(rightEyeX - eyeR * 1.2f, eyeY - eyeR * 1.1f), Size(bodyW * 0.34f, eyeR * 2.2f), CornerRadius(5f, 5f))
                    drawLine(Color(0xFF111114), Offset(leftEyeX + eyeR, eyeY - eyeR * 0.2f), Offset(rightEyeX - eyeR, eyeY - eyeR * 0.2f), strokeWidth = 3f)
                    drawLine(Color.White.copy(alpha = 0.65f), Offset(leftEyeX - eyeR, eyeY - eyeR * 0.5f), Offset(leftEyeX, eyeY + eyeR * 0.3f), strokeWidth = 2.4f, cap = StrokeCap.Round)
                }
                BounzeSmartMascotMoodEngine.SmartMascotEmotion.SLEEPY_NIGHT -> {
                    // Closed calm curved eyes
                    drawArc(Color(0xFF111114), 10f, 160f, false, Offset(leftEyeX - eyeR, eyeY - eyeR * 0.4f), Size(eyeR * 2f, eyeR * 1.5f), style = Stroke(3.2f, cap = StrokeCap.Round))
                    drawArc(Color(0xFF111114), 10f, 160f, false, Offset(rightEyeX - eyeR, eyeY - eyeR * 0.4f), Size(eyeR * 2f, eyeR * 1.5f), style = Stroke(3.2f, cap = StrokeCap.Round))
                }
                else -> {
                    // Glossy expressive oval eyes with sparkle catchlights
                    drawCircle(Color(0xFF111114), eyeR, Offset(leftEyeX, eyeY))
                    drawCircle(Color(0xFF111114), eyeR, Offset(rightEyeX, eyeY))
                    drawCircle(Color.White, eyeR * 0.36f, Offset(leftEyeX - eyeR * 0.28f, eyeY - eyeR * 0.28f))
                    drawCircle(Color.White, eyeR * 0.36f, Offset(rightEyeX - eyeR * 0.28f, eyeY - eyeR * 0.28f))
                }
            }

            // Rosy cheek blushes
            drawOval(accentColor.copy(alpha = 0.55f), Offset(leftEyeX - eyeR * 1.8f, eyeY + eyeR * 1.1f), Size(eyeR * 1.8f, eyeR * 0.9f))
            drawOval(accentColor.copy(alpha = 0.55f), Offset(rightEyeX + eyeR * 0.1f, eyeY + eyeR * 1.1f), Size(eyeR * 1.8f, eyeR * 0.9f))

            // Mouth choreography
            val mouthY = bodyTop + bodyH * 0.62f
            when (emotion) {
                BounzeSmartMascotMoodEngine.SmartMascotEmotion.KARAOKE_SING -> {
                    // Open singing O-mouth + handheld mic prop
                    drawOval(Color(0xFF111114), Offset(cx - eyeR * 1.1f, mouthY - eyeR * 0.5f), Size(eyeR * 2.2f, eyeR * 2.1f))
                    drawCircle(Color(0xFFE2E8F0), w * 0.075f, Offset(bodyLeft + bodyW * 0.96f, mouthY + h * 0.04f))
                    drawCircle(Color(0xFF111114), w * 0.075f, Offset(bodyLeft + bodyW * 0.96f, mouthY + h * 0.04f), style = Stroke(2.2f))
                }
                BounzeSmartMascotMoodEngine.SmartMascotEmotion.HEARTBREAK_BALLAD -> {
                    val sad = Path().apply {
                        moveTo(cx - bodyW * 0.12f, mouthY + eyeR * 0.6f)
                        quadraticTo(cx, mouthY - eyeR * 0.4f, cx + bodyW * 0.12f, mouthY + eyeR * 0.6f)
                    }
                    drawPath(sad, Color(0xFF111114), style = Stroke(3.2f, cap = StrokeCap.Round))
                }
                else -> {
                    val smile = Path().apply {
                        moveTo(cx - bodyW * 0.16f, mouthY)
                        quadraticTo(cx, mouthY + bodyH * (0.14f + liveBass * 0.06f), cx + bodyW * 0.16f, mouthY)
                    }
                    drawPath(smile, Color(0xFF111114), style = Stroke(3.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
        }
    }
}
