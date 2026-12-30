package com.example.orng.ui.studio

import android.graphics.Paint
import android.graphics.Typeface
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.audio.AudioTelemetry
import com.example.orng.data.LyricsEntity
import com.example.orng.data.TrackEntity
import com.example.orng.ui.BounzeMascotCanvas
import com.example.orng.ui.BounzyMood
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// =================================================================================================
// BOUNZE! STUDIO ARCADE GAMES — SHARED VISUAL PALETTE, HAPTICS & PHYSICS ENGINE
// Pure tactile mobile touch/tap/drag gameplay, 60fps Canvas physics, zero keyboard prompts.
// =================================================================================================

private object ArcadeStudioPalette {
    val StageObsidian = Color(0xFF070911)
    val StageDeepNavy = Color(0xFF0E1326)
    val StageCardDark = Color(0xFF131932)
    val StageElevated = Color(0xFF1B2342)
    val StageRim = Color(0xFF2B3763)

    val NeonCyan = Color(0xFF00F0FF)
    val NeonMagenta = Color(0xFFFF2E97)
    val AcidLime = Color(0xFFCCFF00)
    val StudioGold = Color(0xFFFFD166)
    val EmeraldPop = Color(0xFF2CE89A)
    val CoralAlert = Color(0xFFFF4D6D)
    val ElectricViolet = Color(0xFF9D7BFF)
    val WarmAmber = Color(0xFFFFA94D)

    val CrispWhite = Color(0xFFF6F8FF)
    val CoolSilver = Color(0xFFA5B2D4)
    val DimSlate = Color(0xFF6B789C)

    val LaneColors = listOf(NeonCyan, NeonMagenta, AcidLime, StudioGold)
    val LaneNames = listOf("BASS", "SYNTH", "GROOVE", "SPARK")
    val CircleComboColors = listOf(NeonCyan, NeonMagenta, AcidLime, StudioGold, ElectricViolet)
}

private enum class ArcadeHapticKind {
    LIGHT_TAP,
    PERFECT_HIT,
    COMBO_MILESTONE,
    MISS_THUD,
    VICTORY_FANFARE
}

private fun triggerArcadeHaptic(view: View, kind: ArcadeHapticKind) {
    val code = when (kind) {
        ArcadeHapticKind.LIGHT_TAP -> HapticFeedbackConstants.CLOCK_TICK
        ArcadeHapticKind.PERFECT_HIT -> HapticFeedbackConstants.KEYBOARD_TAP
        ArcadeHapticKind.COMBO_MILESTONE -> HapticFeedbackConstants.CONFIRM
        ArcadeHapticKind.MISS_THUD -> HapticFeedbackConstants.REJECT
        ArcadeHapticKind.VICTORY_FANFARE -> HapticFeedbackConstants.LONG_PRESS
    }
    try {
        view.performHapticFeedback(code)
    } catch (_: Throwable) {
        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    }
}

private enum class ArcadeRank(
    val code: String,
    val label: String,
    val color: Color,
    val glow: Color,
    val mood: BounzyMood
) {
    SS("SS", "STUDIO LEGEND", Color(0xFF00F0FF), Color(0xFFFFD166), BounzyMood.CROWN_CHAMPION),
    S("S", "PLATINUM GROOVE", Color(0xFFFFD166), Color(0xFFFF9F43), BounzyMood.CHAMPION_TROPHY_HOIST),
    A("A", "HEADLINER", Color(0xFF2CE89A), Color(0xFF00F0FF), BounzyMood.CELEBRATE),
    B("B", "SOUNDCHECK PRO", Color(0xFF9D7BFF), Color(0xFFFF2E97), BounzyMood.DANCING_GROOVE),
    C("C", "WARM-UP SET", Color(0xFFFF8C69), Color(0xFFFF4D6D), BounzyMood.HAPPY_BOUNCE)
}

private fun computeArcadeRank(accuracyPct: Int, misses: Int): ArcadeRank = when {
    accuracyPct >= 98 && misses == 0 -> ArcadeRank.SS
    accuracyPct >= 92 -> ArcadeRank.S
    accuracyPct >= 82 -> ArcadeRank.A
    accuracyPct >= 68 -> ArcadeRank.B
    else -> ArcadeRank.C
}

private fun parseSafeHexColor(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    return try {
        val cleaned = hex.trim().removePrefix("#")
        val value = cleaned.toLong(16)
        when (cleaned.length) {
            6 -> Color((0xFF000000L or value).toInt())
            8 -> Color(value.toInt())
            else -> fallback
        }
    } catch (_: Throwable) {
        fallback
    }
}

private enum class ArcadeParticleShape {
    SPARK_DOT,
    STAR_FOUR,
    DIAMOND,
    RING_SHARD
}

private class ArcadeParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var radius: Float,
    var color: Color,
    var life: Float,
    var maxLife: Float,
    var rotation: Float = 0f,
    var rotationSpeed: Float = 0f,
    var drag: Float = 0.94f,
    var gravity: Float = 180f,
    var shape: ArcadeParticleShape = ArcadeParticleShape.SPARK_DOT
)

private class ArcadeShockwave(
    var x: Float,
    var y: Float,
    var startRadius: Float,
    var endRadius: Float,
    var color: Color,
    var strokeWidth: Float,
    var life: Float,
    var maxLife: Float
)

private class ArcadeFloatingJudgement(
    var x: Float,
    var y: Float,
    var primaryText: String,
    var secondaryText: String,
    var color: Color,
    var life: Float,
    var maxLife: Float,
    var scaleBoost: Float = 1f
)

private fun spawnArcadeBurst(
    particles: MutableList<ArcadeParticle>,
    shockwaves: MutableList<ArcadeShockwave>,
    x: Float,
    y: Float,
    primaryColor: Color,
    secondaryColor: Color,
    count: Int,
    speedMin: Float = 120f,
    speedMax: Float = 420f,
    ringEndRadius: Float = 125f,
    addDoubleRing: Boolean = false
) {
    shockwaves.add(
        ArcadeShockwave(
            x = x,
            y = y,
            startRadius = 18f,
            endRadius = ringEndRadius,
            color = primaryColor,
            strokeWidth = 6.5f,
            life = 0.42f,
            maxLife = 0.42f
        )
    )
    if (addDoubleRing) {
        shockwaves.add(
            ArcadeShockwave(
                x = x,
                y = y,
                startRadius = 10f,
                endRadius = ringEndRadius * 1.38f,
                color = secondaryColor,
                strokeWidth = 3.5f,
                life = 0.56f,
                maxLife = 0.56f
            )
        )
    }
    val shapes = ArcadeParticleShape.entries
    for (i in 0 until count) {
        val angle = (2.0 * PI * i / count.coerceAtLeast(1)).toFloat() + (Random.nextFloat() - 0.5f) * 0.45f
        val speed = speedMin + Random.nextFloat() * (speedMax - speedMin)
        val useSecondary = i % 3 == 0
        val life = 0.36f + Random.nextFloat() * 0.44f
        particles.add(
            ArcadeParticle(
                x = x,
                y = y,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed - 40f,
                radius = 3.5f + Random.nextFloat() * 6.5f,
                color = if (useSecondary) secondaryColor else primaryColor,
                life = life,
                maxLife = life,
                rotation = Random.nextFloat() * 360f,
                rotationSpeed = (Random.nextFloat() - 0.5f) * 420f,
                drag = 0.92f + Random.nextFloat() * 0.05f,
                gravity = 210f + Random.nextFloat() * 140f,
                shape = shapes[i % shapes.size]
            )
        )
    }
    // Keep memory bounded under intense bursts
    while (particles.size > 220) {
        particles.removeAt(0)
    }
    while (shockwaves.size > 28) {
        shockwaves.removeAt(0)
    }
}

private fun stepArcadeEffects(
    dt: Float,
    particles: MutableList<ArcadeParticle>,
    shockwaves: MutableList<ArcadeShockwave>,
    judgements: MutableList<ArcadeFloatingJudgement>
) {
    val pIter = particles.iterator()
    while (pIter.hasNext()) {
        val p = pIter.next()
        p.life -= dt
        if (p.life <= 0f) {
            pIter.remove()
            continue
        }
        val dragPow = p.drag.toDouble().pow((dt * 60f).toDouble()).toFloat()
        p.vx *= dragPow
        p.vy = p.vy * dragPow + p.gravity * dt
        p.x += p.vx * dt
        p.y += p.vy * dt
        p.rotation += p.rotationSpeed * dt
    }

    val sIter = shockwaves.iterator()
    while (sIter.hasNext()) {
        val s = sIter.next()
        s.life -= dt
        if (s.life <= 0f) {
            sIter.remove()
        }
    }

    val jIter = judgements.iterator()
    while (jIter.hasNext()) {
        val j = jIter.next()
        j.life -= dt
        if (j.life <= 0f) {
            jIter.remove()
        } else {
            j.y -= 58f * dt
        }
    }
}

private fun DrawScope.drawArcadeEffects(
    particles: List<ArcadeParticle>,
    shockwaves: List<ArcadeShockwave>,
    judgements: List<ArcadeFloatingJudgement>,
    primaryPaint: Paint,
    secondaryPaint: Paint
) {
    // 1. Expanding shockwave rings
    for (s in shockwaves) {
        val t = (1f - (s.life / s.maxLife)).coerceIn(0f, 1f)
        val eased = 1f - (1f - t) * (1f - t)
        val radius = s.startRadius + (s.endRadius - s.startRadius) * eased
        val alpha = (1f - t).pow(1.4f).coerceIn(0f, 1f)
        drawCircle(
            color = s.color.copy(alpha = alpha * 0.25f),
            radius = radius,
            center = Offset(s.x, s.y),
            style = Stroke(width = s.strokeWidth * 2.4f * (1f - t * 0.5f))
        )
        drawCircle(
            color = s.color.copy(alpha = alpha * 0.92f),
            radius = radius,
            center = Offset(s.x, s.y),
            style = Stroke(width = (s.strokeWidth * (1f - t * 0.6f)).coerceAtLeast(1.2f))
        )
    }

    // 2. Particle burst pool
    for (p in particles) {
        val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
        val sz = p.radius * (0.45f + 0.55f * alpha)
        when (p.shape) {
            ArcadeParticleShape.SPARK_DOT -> {
                drawCircle(
                    color = p.color.copy(alpha = alpha * 0.35f),
                    radius = sz * 2.1f,
                    center = Offset(p.x, p.y)
                )
                drawCircle(
                    color = p.color.copy(alpha = alpha),
                    radius = sz,
                    center = Offset(p.x, p.y)
                )
            }
            ArcadeParticleShape.STAR_FOUR -> {
                drawFourPointStar(
                    center = Offset(p.x, p.y),
                    outerRadius = sz * 1.85f,
                    innerRadius = sz * 0.55f,
                    rotationDeg = p.rotation,
                    color = p.color.copy(alpha = alpha)
                )
            }
            ArcadeParticleShape.DIAMOND -> {
                rotate(degrees = p.rotation, pivot = Offset(p.x, p.y)) {
                    val path = Path().apply {
                        moveTo(p.x, p.y - sz * 1.5f)
                        lineTo(p.x + sz * 1.1f, p.y)
                        lineTo(p.x, p.y + sz * 1.5f)
                        lineTo(p.x - sz * 1.1f, p.y)
                        close()
                    }
                    drawPath(path, color = p.color.copy(alpha = alpha))
                }
            }
            ArcadeParticleShape.RING_SHARD -> {
                drawCircle(
                    color = p.color.copy(alpha = alpha),
                    radius = sz * 1.35f,
                    center = Offset(p.x, p.y),
                    style = Stroke(width = 2.2f)
                )
            }
        }
    }

    // 3. Crisp floating judgements
    for (j in judgements) {
        val progress = (1f - (j.life / j.maxLife)).coerceIn(0f, 1f)
        val popScale = if (progress < 0.16f) {
            0.65f + (progress / 0.16f) * 0.52f
        } else {
            1.17f - ((progress - 0.16f) / 0.84f) * 0.22f
        } * j.scaleBoost
        val alpha = if (progress < 0.65f) 1f else ((1f - progress) / 0.35f).coerceIn(0f, 1f)
        val alphaInt = (alpha * 255f).roundToInt().coerceIn(0, 255)

        withTransform({
            scale(scaleX = popScale, scaleY = popScale, pivot = Offset(j.x, j.y))
        }) {
            primaryPaint.color = android.graphics.Color.argb(
                (alphaInt * 0.7f).roundToInt(),
                6,
                8,
                16
            )
            drawContext.canvas.nativeCanvas.drawText(
                j.primaryText,
                j.x,
                j.y + 3f,
                primaryPaint
            )
            primaryPaint.color = j.color.copy(alpha = alpha).toArgb()
            drawContext.canvas.nativeCanvas.drawText(
                j.primaryText,
                j.x,
                j.y,
                primaryPaint
            )
            if (j.secondaryText.isNotBlank()) {
                secondaryPaint.color = ArcadeStudioPalette.CrispWhite.copy(alpha = alpha * 0.92f).toArgb()
                drawContext.canvas.nativeCanvas.drawText(
                    j.secondaryText,
                    j.x,
                    j.y + primaryPaint.textSize * 0.88f,
                    secondaryPaint
                )
            }
        }
    }
}

private fun DrawScope.drawFourPointStar(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    rotationDeg: Float,
    color: Color
) {
    rotate(degrees = rotationDeg, pivot = center) {
        val path = Path().apply {
            for (i in 0 until 8) {
                val r = if (i % 2 == 0) outerRadius else innerRadius
                val angle = (i * PI / 4.0).toFloat()
                val px = center.x + cos(angle) * r
                val py = center.y + sin(angle) * r
                if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }
        drawPath(path = path, color = color)
    }
}

private fun DrawScope.drawStageEqualizerBackdrop(
    fftBins: List<Float>,
    beatPulse: Float,
    accentPrimary: Color,
    accentSecondary: Color,
    bottomY: Float = size.height,
    maxBarHeight: Float = size.height * 0.24f
) {
    val barCount = 24
    val spacing = size.width / barCount
    for (i in 0 until barCount) {
        val raw = if (fftBins.isNotEmpty()) {
            fftBins[(i * fftBins.size / barCount).coerceIn(0, fftBins.lastIndex)]
        } else {
            0.12f
        }
        val amp = (raw * 0.82f + beatPulse * 0.24f + 0.06f).coerceIn(0.05f, 1f)
        val barH = maxBarHeight * amp
        val x = i * spacing + spacing * 0.18f
        val barW = (spacing * 0.64f).coerceAtLeast(3f)
        val barColor = if (i % 2 == 0) accentPrimary else accentSecondary
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    barColor.copy(alpha = 0.26f * amp + 0.05f),
                    barColor.copy(alpha = 0.03f)
                ),
                startY = bottomY - barH,
                endY = bottomY
            ),
            topLeft = Offset(x, bottomY - barH),
            size = Size(barW, barH),
            cornerRadius = CornerRadius(barW * 0.4f, barW * 0.4f)
        )
    }
}

@Composable
private fun ArcadeDifficultyPillBar(
    options: List<String>,
    selectedIndex: Int,
    accentColor: Color,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val tokens = LocalOrngTokens.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ArcadeStudioPalette.StageCardDark)
            .border(1.2.dp, ArcadeStudioPalette.StageRim, RoundedCornerShape(16.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            val bg by animateColorAsState(
                targetValue = if (selected) accentColor else Color.Transparent,
                animationSpec = tween(180),
                label = "diff_pill_bg"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg)
                    .clickable {
                        triggerArcadeHaptic(view, ArcadeHapticKind.LIGHT_TAP)
                        onSelect(idx)
                    }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (selected) ArcadeStudioPalette.StageObsidian else ArcadeStudioPalette.CoolSilver,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ArcadeComboFlameBadge(
    combo: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val inf = rememberInfiniteTransition(label = "combo_flame")
    val flamePulse by inf.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (combo >= 15) 260 else 440, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flame_scale"
    )
    val multiplier = 1 + (combo / 10).coerceAtMost(7)
    val flameColor = when {
        combo >= 25 -> ArcadeStudioPalette.NeonCyan
        combo >= 15 -> ArcadeStudioPalette.NeonMagenta
        combo >= 8 -> ArcadeStudioPalette.StudioGold
        combo >= 3 -> ArcadeStudioPalette.AcidLime
        else -> ArcadeStudioPalette.CoolSilver
    }
    Row(
        modifier = modifier
            .scale(if (combo >= 3) flamePulse else 1f)
            .clip(RoundedCornerShape(999.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        flameColor.copy(alpha = if (combo >= 3) 0.28f else 0.12f),
                        ArcadeStudioPalette.StageCardDark.copy(alpha = 0.92f)
                    )
                )
            )
            .border(
                width = if (combo >= 5) 1.5.dp else 1.dp,
                color = flameColor.copy(alpha = if (combo >= 3) 0.85f else 0.35f),
                shape = RoundedCornerShape(999.dp)
            )
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = flameColor,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = "${combo}x",
            color = ArcadeStudioPalette.CrispWhite,
            fontFamily = tokens.displayFont,
            fontWeight = FontWeight.Black,
            fontSize = 13.sp
        )
        if (multiplier > 1) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(flameColor)
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(
                    text = "M$multiplier",
                    color = ArcadeStudioPalette.StageObsidian,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 9.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ArcadeTrackTransportBar(
    currentTrack: TrackEntity?,
    isPlaying: Boolean,
    bpm: Int,
    latencyMs: Int,
    accentColor: Color,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ArcadeStudioPalette.StageCardDark)
            .border(1.2.dp, ArcadeStudioPalette.StageRim, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(accentColor)
                .clickable {
                    triggerArcadeHaptic(view, ArcadeHapticKind.LIGHT_TAP)
                    onTogglePlay()
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = ArcadeStudioPalette.StageObsidian,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = currentTrack?.title?.ifBlank { "Studio Metronome Groove" } ?: "Studio Metronome Groove",
                color = ArcadeStudioPalette.CrispWhite,
                fontFamily = tokens.bodyFont,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
            Text(
                text = currentTrack?.artist?.ifBlank { "BOUNZE! Live Beat Engine" } ?: "Tap play to sync with your library",
                color = ArcadeStudioPalette.CoolSilver,
                fontFamily = tokens.bodyFont,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(accentColor.copy(alpha = 0.16f))
                    .border(1.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "$bpm BPM",
                    color = accentColor,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (latencyMs >= 0) "+${latencyMs}ms" else "${latencyMs}ms",
                color = ArcadeStudioPalette.DimSlate,
                fontFamily = tokens.monoFont,
                fontSize = 9.sp
            )
        }
    }
}

@Composable
private fun ArcadeResultSummaryOverlay(
    title: String,
    subtitle: String,
    score: Int,
    accuracyPct: Int,
    maxCombo: Int,
    misses: Int,
    statPairs: List<Pair<String, String>>,
    accentColor: Color,
    primaryButtonLabel: String = "PLAY AGAIN",
    onReplay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val rank = computeArcadeRank(accuracyPct, misses)
    val inf = rememberInfiniteTransition(label = "rank_glow")
    val crestScale by inf.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "crest_scale"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ArcadeStudioPalette.StageObsidian.copy(alpha = 0.90f))
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ArcadeStudioPalette.StageElevated,
                            ArcadeStudioPalette.StageCardDark
                        )
                    )
                )
                .border(1.8.dp, rank.color.copy(alpha = 0.72f), RoundedCornerShape(24.dp))
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title.uppercase(Locale.US),
                        color = accentColor,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = rank.label,
                        color = ArcadeStudioPalette.CrispWhite,
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 20.sp
                    )
                    Text(
                        text = subtitle,
                        color = ArcadeStudioPalette.CoolSilver,
                        fontFamily = tokens.bodyFont,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }
                Box(
                    modifier = Modifier
                        .scale(crestScale)
                        .size(62.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(rank.color, rank.glow)
                            )
                        )
                        .border(2.dp, ArcadeStudioPalette.CrispWhite.copy(alpha = 0.85f), RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = rank.code,
                        color = ArcadeStudioPalette.StageObsidian,
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 28.sp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(ArcadeStudioPalette.StageDeepNavy)
                        .border(1.2.dp, rank.color.copy(alpha = 0.45f), RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    BounzeMascotCanvas(
                        mood = rank.mood,
                        accentColor = rank.color,
                        secondaryColor = accentColor,
                        forceLightRim = true,
                        energy = 0.9f,
                        modifier = Modifier.size(62.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ArcadeMiniMetricTile(
                            label = "SCORE",
                            value = String.format(Locale.US, "%,d", score),
                            tint = ArcadeStudioPalette.StudioGold,
                            modifier = Modifier.weight(1f)
                        )
                        ArcadeMiniMetricTile(
                            label = "ACCURACY",
                            value = "$accuracyPct%",
                            tint = ArcadeStudioPalette.NeonCyan,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ArcadeMiniMetricTile(
                            label = "MAX COMBO",
                            value = "${maxCombo}x",
                            tint = ArcadeStudioPalette.AcidLime,
                            modifier = Modifier.weight(1f)
                        )
                        val extra = statPairs.firstOrNull() ?: ("RANK" to rank.code)
                        ArcadeMiniMetricTile(
                            label = extra.first,
                            value = extra.second,
                            tint = ArcadeStudioPalette.NeonMagenta,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (statPairs.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ArcadeStudioPalette.StageDeepNavy)
                        .border(1.dp, ArcadeStudioPalette.StageRim, RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    statPairs.drop(1).take(4).forEach { (k, v) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = v,
                                color = ArcadeStudioPalette.CrispWhite,
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp
                            )
                            Text(
                                text = k,
                                color = ArcadeStudioPalette.CoolSilver,
                                fontFamily = tokens.monoFont,
                                fontSize = 9.sp
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(accentColor, rank.color)
                        )
                    )
                    .clickable {
                        triggerArcadeHaptic(view, ArcadeHapticKind.COMBO_MILESTONE)
                        onReplay()
                    }
                    .padding(vertical = 13.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = ArcadeStudioPalette.StageObsidian,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = primaryButtonLabel,
                        color = ArcadeStudioPalette.StageObsidian,
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp,
                        letterSpacing = 1.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ArcadeMiniMetricTile(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ArcadeStudioPalette.StageDeepNavy)
            .border(1.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(horizontal = 9.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = ArcadeStudioPalette.CoolSilver,
            fontFamily = tokens.monoFont,
            fontSize = 9.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            color = tint,
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.Black,
            fontSize = 14.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}


// =================================================================================================
// GAME 1: BOUNZE! CIRCLE POP — RHYTHM RING ARENA (60FPS CANVAS + APPROACH RINGS + COMBO FLAMES)
// =================================================================================================

private enum class CirclePopDifficulty(
    val label: String,
    val totalCircles: Int,
    val approachSec: Float,
    val beatsPerCircle: Float,
    val perfectMs: Float,
    val greatMs: Float,
    val okMs: Float,
    val missMs: Float,
    val circleRadiusDp: Float,
    val hpDrainPerMiss: Float
) {
    CHILL(
        label = "CHILL",
        totalCircles = 20,
        approachSec = 1.32f,
        beatsPerCircle = 1.5f,
        perfectMs = 115f,
        greatMs = 210f,
        okMs = 310f,
        missMs = 370f,
        circleRadiusDp = 35f,
        hpDrainPerMiss = 0.12f
    ),
    STUDIO(
        label = "STUDIO",
        totalCircles = 30,
        approachSec = 1.02f,
        beatsPerCircle = 1.0f,
        perfectMs = 88f,
        greatMs = 165f,
        okMs = 245f,
        missMs = 300f,
        circleRadiusDp = 31f,
        hpDrainPerMiss = 0.16f
    ),
    EXPERT(
        label = "EXPERT",
        totalCircles = 44,
        approachSec = 0.78f,
        beatsPerCircle = 0.72f,
        perfectMs = 68f,
        greatMs = 132f,
        okMs = 205f,
        missMs = 250f,
        circleRadiusDp = 28f,
        hpDrainPerMiss = 0.21f
    )
}

private enum class CirclePopPhase {
    READY,
    PLAYING,
    FINISHED
}

private class CirclePopTarget(
    val id: Int,
    val nx: Float,
    val ny: Float,
    val spawnSec: Float,
    val hitSec: Float,
    val comboNumber: Int,
    val colorIndex: Int,
    var resolved: Boolean = false
)

private fun generateCirclePopChart(
    difficulty: CirclePopDifficulty,
    bpm: Int,
    seed: Int
): List<CirclePopTarget> {
    val rng = Random(seed)
    val safeBpm = bpm.coerceIn(72, 184)
    val beatSec = 60f / safeBpm.toFloat()
    val targets = ArrayList<CirclePopTarget>(difficulty.totalCircles)
    var curTime = 1.35f
    var colorIndex = 0
    var comboNumber = 1
    var patternMode = rng.nextInt(5)
    var patternStep = 0
    var patternLen = 4 + rng.nextInt(3)
    var anchorX = 0.5f
    var anchorY = 0.5f
    var prevX = 0.5f
    var prevY = 0.5f

    for (i in 0 until difficulty.totalCircles) {
        if (patternStep >= patternLen) {
            patternStep = 0
            patternLen = if (difficulty == CirclePopDifficulty.EXPERT) 4 + rng.nextInt(4) else 4 + rng.nextInt(2)
            patternMode = (patternMode + 1 + rng.nextInt(4)) % 5
            colorIndex = (colorIndex + 1) % ArcadeStudioPalette.CircleComboColors.size
            comboNumber = 1
            anchorX = 0.24f + rng.nextFloat() * 0.52f
            anchorY = 0.24f + rng.nextFloat() * 0.52f
            // Small rhythmic breathing gap between combo phrases
            curTime += beatSec * 0.45f
        }

        val t = if (patternLen > 1) patternStep.toFloat() / (patternLen - 1).toFloat() else 0.5f
        val rawPos = when (patternMode) {
            // Sweeping sine wave ribbon across the arena
            0 -> {
                val x = 0.16f + t * 0.68f
                val y = (0.50f + sin(t * PI.toFloat() * 2f + colorIndex) * 0.28f)
                Offset(x, y)
            }
            // Clockwise circular constellation
            1 -> {
                val angle = (t * 2f * PI.toFloat()) - (PI.toFloat() * 0.5f)
                val rx = 0.28f
                val ry = 0.26f
                Offset(0.50f + cos(angle) * rx, 0.50f + sin(angle) * ry)
            }
            // Sweeping diagonal cascade
            2 -> {
                val flip = if (colorIndex % 2 == 0) 1f else -1f
                val x = (0.50f + flip * (t - 0.5f) * 0.64f)
                val y = 0.20f + t * 0.60f
                Offset(x, y)
            }
            // Diamond / Starburst jumps around anchor
            3 -> {
                val angle = (patternStep * PI.toFloat() * 0.5f) + 0.35f
                Offset(
                    (anchorX + cos(angle) * 0.24f),
                    (anchorY + sin(angle) * 0.24f)
                )
            }
            // Figure-8 infinity groove
            else -> {
                val a = t * 2f * PI.toFloat()
                Offset(
                    0.50f + sin(a) * 0.32f,
                    0.50f + sin(a * 2f) * 0.22f
                )
            }
        }

        var nx = rawPos.x.coerceIn(0.14f, 0.86f)
        var ny = rawPos.y.coerceIn(0.16f, 0.84f)
        // Ensure consecutive circles never awkwardly stack on top of each other
        val dist = hypot(nx - prevX, ny - prevY)
        if (i > 0 && dist < 0.17f) {
            nx = (1f - prevX).coerceIn(0.15f, 0.85f)
            ny = (0.5f + (0.5f - prevY) * 0.7f).coerceIn(0.16f, 0.84f)
        }
        prevX = nx
        prevY = ny

        val stepBeats = when {
            difficulty == CirclePopDifficulty.EXPERT && patternStep % 3 == 2 -> difficulty.beatsPerCircle * 0.68f
            difficulty == CirclePopDifficulty.STUDIO && patternStep == patternLen - 1 -> difficulty.beatsPerCircle * 0.85f
            else -> difficulty.beatsPerCircle
        }
        val hitSec = curTime
        val spawnSec = (hitSec - difficulty.approachSec).coerceAtLeast(0.05f)
        targets.add(
            CirclePopTarget(
                id = i,
                nx = nx,
                ny = ny,
                spawnSec = spawnSec,
                hitSec = hitSec,
                comboNumber = comboNumber,
                colorIndex = colorIndex
            )
        )
        curTime += beatSec * stepBeats
        comboNumber++
        patternStep++
    }
    return targets
}

@Composable
fun BounzeRedesignedCirclePopGame(
    currentTrack: TrackEntity?,
    isPlaying: Boolean,
    telemetry: AudioTelemetry,
    latencyMs: Int,
    onTogglePlay: () -> Unit,
    onRecordScore: (gameKey: String, score: Int, accuracyPct: Int, maxCombo: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val density = LocalDensity.current
    val latestTelemetry by rememberUpdatedState(telemetry)
    val latestLatencyMs by rememberUpdatedState(latencyMs)
    val latestOnRecordScore by rememberUpdatedState(onRecordScore)

    val effectiveBpm = (currentTrack?.bpm ?: 118).takeIf { it in 60..220 } ?: 118
    var difficulty by remember { mutableStateOf(CirclePopDifficulty.STUDIO) }
    var phase by remember { mutableStateOf(CirclePopPhase.READY) }
    var sessionSeed by remember { mutableIntStateOf(101) }

    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var maxCombo by remember { mutableIntStateOf(0) }
    var perfectCount by remember { mutableIntStateOf(0) }
    var greatCount by remember { mutableIntStateOf(0) }
    var okCount by remember { mutableIntStateOf(0) }
    var missCount by remember { mutableIntStateOf(0) }
    var hp by remember { mutableFloatStateOf(1f) }
    var elapsedSec by remember { mutableFloatStateOf(0f) }
    var screenShake by remember { mutableFloatStateOf(0f) }
    var missFlash by remember { mutableFloatStateOf(0f) }
    var scoreRecordedForRun by remember { mutableStateOf(false) }
    var mascotReactMood by remember { mutableStateOf(BounzyMood.GAMER_COMBO) }
    var mascotReactTimer by remember { mutableFloatStateOf(0f) }
    var arenaSize by remember { mutableStateOf(IntSize(1, 1)) }
    var renderTick by remember { mutableLongStateOf(0L) }

    val targets = remember { mutableStateListOf<CirclePopTarget>() }
    val particles = remember { mutableListOf<ArcadeParticle>() }
    val shockwaves = remember { mutableListOf<ArcadeShockwave>() }
    val judgements = remember { mutableListOf<ArcadeFloatingJudgement>() }

    // Pre-allocated Paints for 60fps zero-GC Canvas typography
    val numberPaint = remember(density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = with(density) { 21.sp.toPx() }
        }
    }
    val judgePrimaryPaint = remember(density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = with(density) { 18.sp.toPx() }
        }
    }
    val judgeSecondaryPaint = remember(density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textSize = with(density) { 11.sp.toPx() }
        }
    }

    val totalJudged = perfectCount + greatCount + okCount + missCount
    val accuracyPct = if (totalJudged == 0) {
        100
    } else {
        val weighted = (perfectCount * 1.0f) + (greatCount * 0.7f) + (okCount * 0.4f)
        ((weighted / totalJudged.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    }
    val liveRank = computeArcadeRank(accuracyPct, missCount)
    val animatedHp by animateFloatAsState(
        targetValue = hp.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "circle_hp"
    )

    fun startNewSession(diff: CirclePopDifficulty = difficulty) {
        sessionSeed += 17
        difficulty = diff
        score = 0
        combo = 0
        maxCombo = 0
        perfectCount = 0
        greatCount = 0
        okCount = 0
        missCount = 0
        hp = 1f
        elapsedSec = 0f
        screenShake = 0f
        missFlash = 0f
        scoreRecordedForRun = false
        mascotReactMood = BounzyMood.GAMER_COMBO
        mascotReactTimer = 0f
        particles.clear()
        shockwaves.clear()
        judgements.clear()
        targets.clear()
        targets.addAll(generateCirclePopChart(diff, effectiveBpm, sessionSeed))
        phase = CirclePopPhase.PLAYING
        triggerArcadeHaptic(view, ArcadeHapticKind.COMBO_MILESTONE)
    }

    fun finishRun() {
        if (phase == CirclePopPhase.FINISHED) return
        phase = CirclePopPhase.FINISHED
        if (!scoreRecordedForRun) {
            scoreRecordedForRun = true
            val judged = perfectCount + greatCount + okCount + missCount
            val acc = if (judged == 0) 0 else {
                (((perfectCount * 1f + greatCount * 0.7f + okCount * 0.4f) / judged) * 100f)
                    .roundToInt().coerceIn(0, 100)
            }
            latestOnRecordScore("circle_pop", score, acc, maxCombo)
            triggerArcadeHaptic(view, ArcadeHapticKind.VICTORY_FANFARE)
        }
    }

    fun registerMiss(cx: Float, cy: Float) {
        missCount++
        combo = 0
        hp = (hp - difficulty.hpDrainPerMiss).coerceAtLeast(0f)
        screenShake = 1f
        missFlash = 0.85f
        mascotReactMood = BounzyMood.SAD_CRYING
        mascotReactTimer = 1.15f
        triggerArcadeHaptic(view, ArcadeHapticKind.MISS_THUD)
        spawnArcadeBurst(
            particles = particles,
            shockwaves = shockwaves,
            x = cx,
            y = cy,
            primaryColor = ArcadeStudioPalette.CoralAlert,
            secondaryColor = ArcadeStudioPalette.WarmAmber,
            count = 10,
            speedMin = 70f,
            speedMax = 210f,
            ringEndRadius = 85f,
            addDoubleRing = false
        )
        judgements.add(
            ArcadeFloatingJudgement(
                x = cx,
                y = cy - 12f,
                primaryText = "MISS",
                secondaryText = "COMBO BREAK",
                color = ArcadeStudioPalette.CoralAlert,
                life = 0.78f,
                maxLife = 0.78f,
                scaleBoost = 0.96f
            )
        )
        if (hp <= 0.001f) {
            finishRun()
        }
    }

    fun handleArenaTap(tapOffset: Offset) {
        if (phase != CirclePopPhase.PLAYING) return
        val w = arenaSize.width.toFloat().coerceAtLeast(1f)
        val h = arenaSize.height.toFloat().coerceAtLeast(1f)
        val radiusPx = with(density) { difficulty.circleRadiusDp.dp.toPx() }
        val hitRadiusPx = radiusPx * 1.42f // Comfortable forgiving touch halo on mobile screens
        val latencySec = latestLatencyMs / 1000f
        val now = elapsedSec - latencySec

        // Find the earliest active unresolved circle under the finger
        var bestTarget: CirclePopTarget? = null
        var bestDist = Float.MAX_VALUE
        for (target in targets) {
            if (target.resolved) continue
            if (now < target.spawnSec - 0.05f) continue
            val tx = target.nx * w
            val ty = target.ny * h
            val d = hypot(tapOffset.x - tx, tapOffset.y - ty)
            if (d <= hitRadiusPx) {
                if (bestTarget == null || target.hitSec < bestTarget.hitSec || (abs(target.hitSec - bestTarget.hitSec) < 0.05f && d < bestDist)) {
                    bestTarget = target
                    bestDist = d
                }
            }
        }

        if (bestTarget == null) {
            // Subtle empty-space ripple so every tap feels tactile
            shockwaves.add(
                ArcadeShockwave(
                    x = tapOffset.x,
                    y = tapOffset.y,
                    startRadius = 6f,
                    endRadius = 38f,
                    color = ArcadeStudioPalette.CoolSilver.copy(alpha = 0.45f),
                    strokeWidth = 2.2f,
                    life = 0.24f,
                    maxLife = 0.24f
                )
            )
            return
        }

        val cx = bestTarget.nx * w
        val cy = bestTarget.ny * h
        val deltaMs = abs(now - bestTarget.hitSec) * 1000f

        // If tapped extremely early while approach ring is barely visible, treat as gentle warning ripple
        if (now < bestTarget.hitSec && deltaMs > difficulty.missMs * 1.45f) {
            shockwaves.add(
                ArcadeShockwave(
                    x = cx,
                    y = cy,
                    startRadius = radiusPx,
                    endRadius = radiusPx * 1.35f,
                    color = ArcadeStudioPalette.CoolSilver,
                    strokeWidth = 2.5f,
                    life = 0.22f,
                    maxLife = 0.22f
                )
            )
            return
        }

        bestTarget.resolved = true
        when {
            deltaMs <= difficulty.perfectMs -> {
                perfectCount++
                combo++
                if (combo > maxCombo) maxCombo = combo
                val mult = 1 + (combo / 10).coerceAtMost(7)
                val gained = 300 * mult
                score += gained
                hp = (hp + 0.045f).coerceAtMost(1f)
                mascotReactMood = if (combo >= 10) BounzyMood.FIRE_FLAME_HYPE else BounzyMood.CELEBRATE
                mascotReactTimer = 0.9f
                triggerArcadeHaptic(
                    view,
                    if (combo > 0 && combo % 10 == 0) ArcadeHapticKind.COMBO_MILESTONE else ArcadeHapticKind.PERFECT_HIT
                )
                spawnArcadeBurst(
                    particles = particles,
                    shockwaves = shockwaves,
                    x = cx,
                    y = cy,
                    primaryColor = ArcadeStudioPalette.NeonCyan,
                    secondaryColor = ArcadeStudioPalette.StudioGold,
                    count = 22,
                    speedMin = 150f,
                    speedMax = 470f,
                    ringEndRadius = radiusPx * 3.1f,
                    addDoubleRing = true
                )
                judgements.add(
                    ArcadeFloatingJudgement(
                        x = cx,
                        y = cy - 18f,
                        primaryText = "PERFECT",
                        secondaryText = "+$gained",
                        color = ArcadeStudioPalette.NeonCyan,
                        life = 0.85f,
                        maxLife = 0.85f,
                        scaleBoost = 1.12f
                    )
                )
            }
            deltaMs <= difficulty.greatMs -> {
                greatCount++
                combo++
                if (combo > maxCombo) maxCombo = combo
                val mult = 1 + (combo / 10).coerceAtMost(7)
                val gained = 100 * mult
                score += gained
                hp = (hp + 0.02f).coerceAtMost(1f)
                mascotReactMood = BounzyMood.EXCITED_JUMP
                mascotReactTimer = 0.7f
                triggerArcadeHaptic(view, ArcadeHapticKind.LIGHT_TAP)
                spawnArcadeBurst(
                    particles = particles,
                    shockwaves = shockwaves,
                    x = cx,
                    y = cy,
                    primaryColor = ArcadeStudioPalette.EmeraldPop,
                    secondaryColor = ArcadeStudioPalette.AcidLime,
                    count = 14,
                    speedMin = 120f,
                    speedMax = 350f,
                    ringEndRadius = radiusPx * 2.5f,
                    addDoubleRing = false
                )
                judgements.add(
                    ArcadeFloatingJudgement(
                        x = cx,
                        y = cy - 16f,
                        primaryText = "GREAT",
                        secondaryText = "+$gained",
                        color = ArcadeStudioPalette.EmeraldPop,
                        life = 0.78f,
                        maxLife = 0.78f,
                        scaleBoost = 1.0f
                    )
                )
            }
            deltaMs <= difficulty.okMs -> {
                okCount++
                combo++
                if (combo > maxCombo) maxCombo = combo
                val mult = 1 + (combo / 10).coerceAtMost(7)
                val gained = 50 * mult
                score += gained
                mascotReactMood = BounzyMood.HAPPY_BOUNCE
                mascotReactTimer = 0.6f
                triggerArcadeHaptic(view, ArcadeHapticKind.LIGHT_TAP)
                spawnArcadeBurst(
                    particles = particles,
                    shockwaves = shockwaves,
                    x = cx,
                    y = cy,
                    primaryColor = ArcadeStudioPalette.WarmAmber,
                    secondaryColor = ArcadeStudioPalette.StudioGold,
                    count = 9,
                    speedMin = 90f,
                    speedMax = 240f,
                    ringEndRadius = radiusPx * 2.0f,
                    addDoubleRing = false
                )
                judgements.add(
                    ArcadeFloatingJudgement(
                        x = cx,
                        y = cy - 14f,
                        primaryText = "OK",
                        secondaryText = "+$gained",
                        color = ArcadeStudioPalette.WarmAmber,
                        life = 0.72f,
                        maxLife = 0.72f,
                        scaleBoost = 0.92f
                    )
                )
            }
            else -> {
                registerMiss(cx, cy)
            }
        }
    }

    // 60fps Canvas Physics & Rhythm Clock Loop
    LaunchedEffect(phase, sessionSeed) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nowNanos ->
                val dt = if (lastNanos == 0L) 0.016f else ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = nowNanos

                if (phase == CirclePopPhase.PLAYING) {
                    elapsedSec += dt
                    val latencySec = latestLatencyMs / 1000f
                    val now = elapsedSec - latencySec
                    val w = arenaSize.width.toFloat().coerceAtLeast(1f)
                    val h = arenaSize.height.toFloat().coerceAtLeast(1f)

                    var allResolved = targets.isNotEmpty()
                    for (t in targets) {
                        if (!t.resolved) {
                            val overdueMs = (now - t.hitSec) * 1000f
                            if (overdueMs > difficulty.missMs) {
                                t.resolved = true
                                registerMiss(t.nx * w, t.ny * h)
                            } else {
                                allResolved = false
                            }
                        }
                    }

                    if (allResolved && phase == CirclePopPhase.PLAYING) {
                        val lastHitSec = targets.maxOfOrNull { it.hitSec } ?: 0f
                        if (now > lastHitSec + 0.75f) {
                            finishRun()
                        }
                    }
                }

                if (screenShake > 0f) screenShake = (screenShake - dt * 3.8f).coerceAtLeast(0f)
                if (missFlash > 0f) missFlash = (missFlash - dt * 2.4f).coerceAtLeast(0f)
                if (mascotReactTimer > 0f) {
                    mascotReactTimer = (mascotReactTimer - dt).coerceAtLeast(0f)
                    if (mascotReactTimer <= 0f) {
                        mascotReactMood = when {
                            combo >= 15 -> BounzyMood.FIRE_FLAME_HYPE
                            combo >= 6 -> BounzyMood.DANCING_GROOVE
                            else -> BounzyMood.GAMER_COMBO
                        }
                    }
                }

                stepArcadeEffects(dt, particles, shockwaves, judgements)
                renderTick = nowNanos
            }
        }
    }

    val shakeOffsetX = if (screenShake > 0f) (sin(elapsedSec * 75f) * 10f * screenShake) else 0f
    val shakeOffsetY = if (screenShake > 0f) (cos(elapsedSec * 62f) * 7f * screenShake) else 0f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ArcadeStudioPalette.StageDeepNavy,
                        ArcadeStudioPalette.StageObsidian
                    )
                )
            )
            .border(1.6.dp, ArcadeStudioPalette.StageRim, RoundedCornerShape(26.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Header + Live Mascot + Score & Rank HUD
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(ArcadeStudioPalette.StageCardDark)
                    .border(
                        1.4.dp,
                        if (combo >= 10) ArcadeStudioPalette.NeonCyan else ArcadeStudioPalette.StageRim,
                        RoundedCornerShape(15.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                BounzeMascotCanvas(
                    mood = if (phase == CirclePopPhase.FINISHED) liveRank.mood else mascotReactMood,
                    accentColor = ArcadeStudioPalette.NeonCyan,
                    secondaryColor = ArcadeStudioPalette.NeonMagenta,
                    forceLightRim = true,
                    beatPulse = telemetry.beatPulse,
                    energy = telemetry.overallEnergy.coerceAtLeast(0.45f),
                    modifier = Modifier.size(44.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "CIRCLE POP",
                        color = ArcadeStudioPalette.NeonCyan,
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        letterSpacing = 0.8.sp
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(liveRank.color.copy(alpha = 0.2f))
                            .border(1.dp, liveRank.color, RoundedCornerShape(7.dp))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = liveRank.code,
                            color = liveRank.color,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "%,d", score),
                        color = ArcadeStudioPalette.CrispWhite,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 17.sp
                    )
                    Text(
                        text = "$accuracyPct%",
                        color = ArcadeStudioPalette.StudioGold,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }

            ArcadeComboFlameBadge(combo = combo)
        }

        // Track & BPM Sync Bar
        ArcadeTrackTransportBar(
            currentTrack = currentTrack,
            isPlaying = isPlaying,
            bpm = effectiveBpm,
            latencyMs = latencyMs,
            accentColor = ArcadeStudioPalette.NeonCyan,
            onTogglePlay = onTogglePlay
        )

        // HP & Progress Ribbon
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = if (hp < 0.35f) ArcadeStudioPalette.CoralAlert else ArcadeStudioPalette.NeonMagenta,
                modifier = Modifier.size(15.dp)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(ArcadeStudioPalette.StageCardDark)
                    .border(1.dp, ArcadeStudioPalette.StageRim, RoundedCornerShape(999.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animatedHp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = if (hp < 0.35f) {
                                    listOf(ArcadeStudioPalette.CoralAlert, ArcadeStudioPalette.WarmAmber)
                                } else {
                                    listOf(ArcadeStudioPalette.NeonCyan, ArcadeStudioPalette.EmeraldPop, ArcadeStudioPalette.AcidLime)
                                }
                            )
                        )
                )
            }
            val cleared = targets.count { it.resolved }
            val total = targets.size.coerceAtLeast(difficulty.totalCircles)
            Text(
                text = "$cleared/$total",
                color = ArcadeStudioPalette.CoolSilver,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
        }

        // Main Interactive 60fps Rhythm Ring Arena
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(400.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(ArcadeStudioPalette.StageObsidian)
                .border(
                    width = 1.6.dp,
                    color = if (missFlash > 0.1f) {
                        ArcadeStudioPalette.CoralAlert.copy(alpha = 0.85f)
                    } else if (combo >= 12) {
                        ArcadeStudioPalette.NeonCyan.copy(alpha = 0.72f)
                    } else {
                        ArcadeStudioPalette.StageRim
                    },
                    shape = RoundedCornerShape(22.dp)
                )
                .onSizeChanged { arenaSize = it }
                .pointerInput(phase, difficulty, sessionSeed) {
                    if (phase == CirclePopPhase.PLAYING) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            handleArenaTap(down.position)
                        }
                    }
                }
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = shakeOffsetX
                        translationY = shakeOffsetY
                    }
            ) {
                // Consume tick to guarantee 60fps frame redraws
                val _tick = renderTick
                val beat = latestTelemetry.beatPulse.coerceIn(0f, 1f)
                val center = Offset(size.width * 0.5f, size.height * 0.5f)

                // Deep radial nebula backdrop
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ArcadeStudioPalette.StageElevated.copy(alpha = 0.55f + beat * 0.18f),
                            ArcadeStudioPalette.StageDeepNavy,
                            ArcadeStudioPalette.StageObsidian
                        ),
                        center = center,
                        radius = size.maxDimension * 0.82f
                    )
                )

                // Subtle studio rhythm radar rings pulsing on beat
                val baseRadarR = size.minDimension * 0.18f
                for (ringIdx in 1..3) {
                    val r = baseRadarR * ringIdx + beat * (14f * ringIdx)
                    drawCircle(
                        color = ArcadeStudioPalette.NeonCyan.copy(alpha = 0.055f + beat * 0.04f),
                        radius = r,
                        center = center,
                        style = Stroke(width = 1.4f)
                    )
                }

                // Live FFT equalizer horizon behind the arena
                drawStageEqualizerBackdrop(
                    fftBins = latestTelemetry.fftBins,
                    beatPulse = beat,
                    accentPrimary = ArcadeStudioPalette.NeonCyan,
                    accentSecondary = ArcadeStudioPalette.NeonMagenta,
                    bottomY = size.height,
                    maxBarHeight = size.height * 0.22f
                )

                if (phase == CirclePopPhase.PLAYING) {
                    val now = elapsedSec - (latestLatencyMs / 1000f)
                    val baseRadius = difficulty.circleRadiusDp.dp.toPx()

                    // Collect currently visible circles sorted back-to-front so earliest target sits cleanly on top
                    val visibleTargets = targets.filter { t ->
                        !t.resolved && now >= t.spawnSec && now <= t.hitSec + (difficulty.missMs / 1000f)
                    }

                    // Draw dotted luminous follow-point trails between consecutive combo circles
                    for (i in 0 until visibleTargets.lastIndex) {
                        val a = visibleTargets[i]
                        val b = visibleTargets[i + 1]
                        if (a.colorIndex == b.colorIndex && b.comboNumber == a.comboNumber + 1) {
                            val p1 = Offset(a.nx * size.width, a.ny * size.height)
                            val p2 = Offset(b.nx * size.width, b.ny * size.height)
                            val lineColor = ArcadeStudioPalette.CircleComboColors[a.colorIndex % ArcadeStudioPalette.CircleComboColors.size]
                            val dots = 6
                            for (d in 1 until dots) {
                                val frac = d.toFloat() / dots.toFloat()
                                val px = p1.x + (p2.x - p1.x) * frac
                                val py = p1.y + (p2.y - p1.y) * frac
                                drawCircle(
                                    color = lineColor.copy(alpha = 0.36f),
                                    radius = 3.2f,
                                    center = Offset(px, py)
                                )
                            }
                        }
                    }

                    // Draw targets back-to-front (latest first, next-to-hit on top)
                    for (idx in visibleTargets.lastIndex downTo 0) {
                        val target = visibleTargets[idx]
                        val cx = target.nx * size.width
                        val cy = target.ny * size.height
                        val pos = Offset(cx, cy)
                        val accent = ArcadeStudioPalette.CircleComboColors[target.colorIndex % ArcadeStudioPalette.CircleComboColors.size]

                        val timeLeft = target.hitSec - now
                        val approachProgress = (1f - (timeLeft / difficulty.approachSec)).coerceIn(0f, 1.35f)
                        val appearAlpha = ((now - target.spawnSec) / 0.16f).coerceIn(0f, 1f)
                        val inPerfectWindow = abs(timeLeft) * 1000f <= difficulty.perfectMs
                        val beatRadius = baseRadius * (1f + beat * 0.06f)

                        // Outer soft ambient glow
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.34f * appearAlpha),
                                    Color.Transparent
                                ),
                                center = pos,
                                radius = beatRadius * 1.75f
                            ),
                            radius = beatRadius * 1.75f,
                            center = pos
                        )

                        // Shrinking Approach Ring
                        val approachScale = (2.65f - 1.65f * approachProgress.coerceIn(0f, 1f)).coerceAtLeast(0.86f)
                        val ringColor = if (inPerfectWindow) ArcadeStudioPalette.StudioGold else accent
                        drawCircle(
                            color = ringColor.copy(alpha = (0.35f + approachProgress.coerceIn(0f, 1f) * 0.65f) * appearAlpha),
                            radius = beatRadius * approachScale,
                            center = pos,
                            style = Stroke(width = if (inPerfectWindow) 4.6f else 3.2f)
                        )

                        // Glass sphere fill
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.92f * appearAlpha),
                                    accent.copy(alpha = 0.42f * appearAlpha),
                                    ArcadeStudioPalette.StageCardDark.copy(alpha = 0.94f * appearAlpha)
                                ),
                                center = Offset(cx - beatRadius * 0.22f, cy - beatRadius * 0.22f),
                                radius = beatRadius * 1.1f
                            ),
                            radius = beatRadius,
                            center = pos
                        )

                        // Crisp inner highlight rim
                        drawCircle(
                            color = ArcadeStudioPalette.CrispWhite.copy(alpha = 0.95f * appearAlpha),
                            radius = beatRadius,
                            center = pos,
                            style = Stroke(width = if (inPerfectWindow) 4.2f else 3.0f)
                        )
                        drawCircle(
                            color = accent.copy(alpha = 0.6f * appearAlpha),
                            radius = beatRadius * 0.78f,
                            center = pos,
                            style = Stroke(width = 1.6f)
                        )

                        // Crisp bold center number (1, 2, 3, 4...)
                        numberPaint.color = ArcadeStudioPalette.StageObsidian.copy(alpha = appearAlpha).toArgb()
                        val textY = cy - (numberPaint.descent() + numberPaint.ascent()) * 0.5f
                        drawContext.canvas.nativeCanvas.drawText(
                            target.comboNumber.toString(),
                            cx,
                            textY + 2f,
                            numberPaint
                        )
                        numberPaint.color = ArcadeStudioPalette.CrispWhite.copy(alpha = appearAlpha).toArgb()
                        drawContext.canvas.nativeCanvas.drawText(
                            target.comboNumber.toString(),
                            cx,
                            textY,
                            numberPaint
                        )
                    }
                }

                // Draw particles, shockwaves, and floating judgements
                drawArcadeEffects(
                    particles = particles,
                    shockwaves = shockwaves,
                    judgements = judgements,
                    primaryPaint = judgePrimaryPaint,
                    secondaryPaint = judgeSecondaryPaint
                )

                // Coral miss vignette pulse
                if (missFlash > 0.01f) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.Transparent,
                                ArcadeStudioPalette.CoralAlert.copy(alpha = missFlash * 0.38f)
                            ),
                            center = center,
                            radius = size.maxDimension * 0.68f
                        )
                    )
                }
            }

            // Standby Start Overlay
            androidx.compose.animation.AnimatedVisibility(
                visible = phase == CirclePopPhase.READY,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ArcadeStudioPalette.StageObsidian.copy(alpha = 0.76f))
                        .padding(18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BounzeMascotCanvas(
                            mood = BounzyMood.GAMER_COMBO,
                            accentColor = ArcadeStudioPalette.NeonCyan,
                            secondaryColor = ArcadeStudioPalette.NeonMagenta,
                            forceLightRim = true,
                            beatPulse = telemetry.beatPulse,
                            energy = 0.75f,
                            modifier = Modifier.size(72.dp)
                        )
                        Text(
                            text = "TAP RINGS ON THE BEAT",
                            color = ArcadeStudioPalette.CrispWhite,
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Hit each numbered ring right as the outer circle meets the rim for PERFECT +300 bursts.",
                            color = ArcadeStudioPalette.CoolSilver,
                            fontFamily = tokens.bodyFont,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        ArcadeDifficultyPillBar(
                            options = CirclePopDifficulty.entries.map { it.label },
                            selectedIndex = CirclePopDifficulty.entries.indexOf(difficulty),
                            accentColor = ArcadeStudioPalette.NeonCyan,
                            onSelect = { idx -> difficulty = CirclePopDifficulty.entries[idx] }
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(ArcadeStudioPalette.NeonCyan, ArcadeStudioPalette.AcidLime)
                                    )
                                )
                                .clickable { startNewSession(difficulty) }
                                .padding(vertical = 13.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = ArcadeStudioPalette.StageObsidian,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "START ${difficulty.label} SET",
                                    color = ArcadeStudioPalette.StageObsidian,
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 14.sp,
                                    letterSpacing = 1.sp
                                )
                            }
                        }
                    }
                }
            }

            // Finished Summary Overlay
            androidx.compose.animation.AnimatedVisibility(
                visible = phase == CirclePopPhase.FINISHED,
                enter = fadeIn() + scaleIn(initialScale = 0.94f),
                exit = fadeOut()
            ) {
                ArcadeResultSummaryOverlay(
                    title = "CIRCLE POP • ${difficulty.label}",
                    subtitle = if (hp <= 0.001f) "Stage energy depleted — bounce back stronger!" else "Full rhythm set complete!",
                    score = score,
                    accuracyPct = accuracyPct,
                    maxCombo = maxCombo,
                    misses = missCount,
                    statPairs = listOf(
                        "PERFECT" to "$perfectCount",
                        "PERFECT" to "$perfectCount",
                        "GREAT" to "$greatCount",
                        "OK" to "$okCount",
                        "MISS" to "$missCount"
                    ),
                    accentColor = ArcadeStudioPalette.NeonCyan,
                    primaryButtonLabel = "PLAY AGAIN",
                    onReplay = { startNewSession(difficulty) }
                )
            }
        }

        // Bottom Quick Difficulty & Reset Strip during active play
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ArcadeDifficultyPillBar(
                options = CirclePopDifficulty.entries.map { it.label },
                selectedIndex = CirclePopDifficulty.entries.indexOf(difficulty),
                accentColor = ArcadeStudioPalette.NeonCyan,
                onSelect = { idx ->
                    val nextDiff = CirclePopDifficulty.entries[idx]
                    if (phase == CirclePopPhase.PLAYING) {
                        startNewSession(nextDiff)
                    } else {
                        difficulty = nextDiff
                    }
                },
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ArcadeStudioPalette.StageCardDark)
                    .border(1.2.dp, ArcadeStudioPalette.StageRim, RoundedCornerShape(14.dp))
                    .clickable { startNewSession(difficulty) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Restart",
                    tint = ArcadeStudioPalette.NeonCyan,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}


// =================================================================================================
// GAME 2: BOUNZE! MELOBEAT — 4-LANE 3D PERSPECTIVE RHYTHM HIGHWAY (MULTI-TOUCH CHORDS + LASER BEAMS)
// =================================================================================================

private enum class MeloBeatDifficulty(
    val label: String,
    val totalBeats: Int,
    val travelSec: Float,
    val chordChance: Float,
    val eighthNoteChance: Float,
    val perfectMs: Float,
    val greatMs: Float,
    val goodMs: Float,
    val missMs: Float
) {
    CHILL(
        label = "CHILL",
        totalBeats = 40,
        travelSec = 1.65f,
        chordChance = 0.08f,
        eighthNoteChance = 0.16f,
        perfectMs = 98f,
        greatMs = 175f,
        goodMs = 255f,
        missMs = 310f
    ),
    STUDIO(
        label = "STUDIO",
        totalBeats = 54,
        travelSec = 1.32f,
        chordChance = 0.20f,
        eighthNoteChance = 0.36f,
        perfectMs = 78f,
        greatMs = 148f,
        goodMs = 215f,
        missMs = 265f
    ),
    EXPERT(
        label = "EXPERT",
        totalBeats = 72,
        travelSec = 1.05f,
        chordChance = 0.30f,
        eighthNoteChance = 0.58f,
        perfectMs = 64f,
        greatMs = 122f,
        goodMs = 185f,
        missMs = 230f
    )
}

private enum class MeloBeatPhase {
    READY,
    PLAYING,
    FINISHED
}

private class MeloBeatNote(
    val id: Int,
    val lane: Int,
    val hitSec: Float,
    val isAccentStar: Boolean = false,
    var resolved: Boolean = false
)

private fun generateMeloBeatChart(
    difficulty: MeloBeatDifficulty,
    bpm: Int,
    seed: Int
): List<MeloBeatNote> {
    val rng = Random(seed)
    val safeBpm = bpm.coerceIn(76, 188)
    val beatSec = 60f / safeBpm.toFloat()
    val notes = ArrayList<MeloBeatNote>()
    var noteId = 0
    var curLane = rng.nextInt(4)
    var direction = if (rng.nextBoolean()) 1 else -1
    val startOffset = 1.65f

    for (beatIdx in 0 until difficulty.totalBeats) {
        val t = startOffset + beatIdx * beatSec
        val barBeat = beatIdx % 4

        // Musical staircase / syncopation movement
        if (beatIdx % 8 == 0) {
            direction = -direction
        }
        val moveRoll = rng.nextFloat()
        curLane = when {
            moveRoll < 0.52f -> (curLane + direction + 4) % 4
            moveRoll < 0.80f -> rng.nextInt(4)
            else -> curLane
        }

        val isDownbeatStar = (barBeat == 0 && beatIdx > 0)
        notes.add(
            MeloBeatNote(
                id = noteId++,
                lane = curLane,
                hitSec = t,
                isAccentStar = isDownbeatStar
            )
        )

        // Occasional two-thumb chord on strong beats
        if ((barBeat == 0 || barBeat == 2) && rng.nextFloat() < difficulty.chordChance) {
            val secondLane = when (curLane) {
                0 -> if (rng.nextBoolean()) 2 else 3
                1 -> 3
                2 -> 0
                else -> if (rng.nextBoolean()) 0 else 1
            }
            notes.add(
                MeloBeatNote(
                    id = noteId++,
                    lane = secondLane,
                    hitSec = t,
                    isAccentStar = isDownbeatStar
                )
            )
        }

        // Eighth-note groove off-beat fill
        if (beatIdx < difficulty.totalBeats - 1 && rng.nextFloat() < difficulty.eighthNoteChance) {
            val offLane = (curLane + if (rng.nextBoolean()) 1 else 3) % 4
            notes.add(
                MeloBeatNote(
                    id = noteId++,
                    lane = offLane,
                    hitSec = t + beatSec * 0.5f,
                    isAccentStar = false
                )
            )
            curLane = offLane
        }
    }
    return notes.sortedWith(compareBy<MeloBeatNote> { it.hitSec }.thenBy { it.lane })
}

// Perspective projection helper: maps normalized highway depth u in [0..1] (0 = horizon, 1 = hit line)
// to screen Y and left/right highway edge X with foreshortening curve.
private data class HighwaySlice(
    val y: Float,
    val leftX: Float,
    val rightX: Float,
    val width: Float,
    val depthScale: Float
)

private fun projectHighwaySlice(
    u: Float,
    canvasW: Float,
    horizonY: Float,
    hitLineY: Float
): HighwaySlice {
    val clamped = u.coerceIn(0f, 1.18f)
    // True perspective foreshortening exponent
    val persp = clamped.toDouble().pow(1.88).toFloat()
    val y = horizonY + (hitLineY - horizonY) * persp
    val topHalfW = canvasW * 0.145f
    val bottomHalfW = canvasW * 0.465f
    val halfW = topHalfW + (bottomHalfW - topHalfW) * persp
    val cx = canvasW * 0.5f
    val depthScale = (0.31f + 0.69f * persp).coerceAtLeast(0.24f)
    return HighwaySlice(
        y = y,
        leftX = cx - halfW,
        rightX = cx + halfW,
        width = halfW * 2f,
        depthScale = depthScale
    )
}

@Composable
fun BounzeRedesignedMeloBeatGame(
    currentTrack: TrackEntity?,
    isPlaying: Boolean,
    telemetry: AudioTelemetry,
    latencyMs: Int,
    onTogglePlay: () -> Unit,
    onRecordScore: (gameKey: String, score: Int, accuracyPct: Int, maxCombo: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val density = LocalDensity.current
    val latestTelemetry by rememberUpdatedState(telemetry)
    val latestLatencyMs by rememberUpdatedState(latencyMs)
    val latestOnRecordScore by rememberUpdatedState(onRecordScore)

    val effectiveBpm = (currentTrack?.bpm ?: 122).takeIf { it in 64..220 } ?: 122
    val beatSec = 60f / effectiveBpm.toFloat()

    var difficulty by remember { mutableStateOf(MeloBeatDifficulty.STUDIO) }
    var phase by remember { mutableStateOf(MeloBeatPhase.READY) }
    var sessionSeed by remember { mutableIntStateOf(307) }

    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var maxCombo by remember { mutableIntStateOf(0) }
    var perfectCount by remember { mutableIntStateOf(0) }
    var greatCount by remember { mutableIntStateOf(0) }
    var goodCount by remember { mutableIntStateOf(0) }
    var missCount by remember { mutableIntStateOf(0) }
    var hp by remember { mutableFloatStateOf(1f) }
    var elapsedSec by remember { mutableFloatStateOf(0f) }
    var scoreRecordedForRun by remember { mutableStateOf(false) }
    var highwaySize by remember { mutableStateOf(IntSize(1, 1)) }
    var renderTick by remember { mutableLongStateOf(0L) }
    var mascotMood by remember { mutableStateOf(BounzyMood.DANCING_GROOVE) }
    var mascotTimer by remember { mutableFloatStateOf(0f) }
    var missShake by remember { mutableFloatStateOf(0f) }

    // Per-lane active touch & laser beam glow envelopes
    val lanePressed = remember { mutableStateListOf(false, false, false, false) }
    val laneBeamIntensity = remember { mutableStateListOf(0f, 0f, 0f, 0f) }
    val laneHitFlash = remember { mutableStateListOf(0f, 0f, 0f, 0f) }

    val notes = remember { mutableStateListOf<MeloBeatNote>() }
    val particles = remember { mutableListOf<ArcadeParticle>() }
    val shockwaves = remember { mutableListOf<ArcadeShockwave>() }
    val judgements = remember { mutableListOf<ArcadeFloatingJudgement>() }

    val laneIcons: List<ImageVector> = remember {
        listOf(
            Icons.Rounded.GraphicEq,
            Icons.Rounded.MusicNote,
            Icons.Rounded.Equalizer,
            Icons.Rounded.Star
        )
    }

    val judgePrimaryPaint = remember(density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = with(density) { 21.sp.toPx() }
        }
    }
    val judgeSecondaryPaint = remember(density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textSize = with(density) { 12.sp.toPx() }
        }
    }
    val comboCenterPaint = remember(density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = with(density) { 38.sp.toPx() }
        }
    }
    val comboSubPaint = remember(density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textSize = with(density) { 10.sp.toPx() }
        }
    }

    val totalJudged = perfectCount + greatCount + goodCount + missCount
    val accuracyPct = if (totalJudged == 0) {
        100
    } else {
        val weighted = (perfectCount * 1f) + (greatCount * 0.72f) + (goodCount * 0.42f)
        ((weighted / totalJudged.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    }
    val liveRank = computeArcadeRank(accuracyPct, missCount)
    val feverMode = combo >= 15
    val animatedHp by animateFloatAsState(
        targetValue = hp.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "melobeat_hp"
    )

    fun startRun(diff: MeloBeatDifficulty = difficulty) {
        sessionSeed += 29
        difficulty = diff
        score = 0
        combo = 0
        maxCombo = 0
        perfectCount = 0
        greatCount = 0
        goodCount = 0
        missCount = 0
        hp = 1f
        elapsedSec = 0f
        missShake = 0f
        scoreRecordedForRun = false
        mascotMood = BounzyMood.DANCING_GROOVE
        mascotTimer = 0f
        for (i in 0..3) {
            lanePressed[i] = false
            laneBeamIntensity[i] = 0f
            laneHitFlash[i] = 0f
        }
        particles.clear()
        shockwaves.clear()
        judgements.clear()
        notes.clear()
        notes.addAll(generateMeloBeatChart(diff, effectiveBpm, sessionSeed))
        phase = MeloBeatPhase.PLAYING
        triggerArcadeHaptic(view, ArcadeHapticKind.COMBO_MILESTONE)
    }

    fun finishRun() {
        if (phase == MeloBeatPhase.FINISHED) return
        phase = MeloBeatPhase.FINISHED
        if (!scoreRecordedForRun) {
            scoreRecordedForRun = true
            val judged = perfectCount + greatCount + goodCount + missCount
            val acc = if (judged == 0) 0 else {
                (((perfectCount * 1f + greatCount * 0.72f + goodCount * 0.42f) / judged) * 100f)
                    .roundToInt().coerceIn(0, 100)
            }
            latestOnRecordScore("melobeat", score, acc, maxCombo)
            triggerArcadeHaptic(view, ArcadeHapticKind.VICTORY_FANFARE)
        }
    }

    fun laneReceptorPoint(lane: Int): Offset {
        val w = highwaySize.width.toFloat().coerceAtLeast(1f)
        val h = highwaySize.height.toFloat().coerceAtLeast(1f)
        val hitSlice = projectHighwaySlice(1f, w, h * 0.14f, h * 0.87f)
        val laneW = hitSlice.width / 4f
        return Offset(hitSlice.leftX + laneW * (lane + 0.5f), hitSlice.y)
    }

    fun registerLaneMiss(lane: Int) {
        missCount++
        combo = 0
        hp = (hp - 0.11f).coerceAtLeast(0f)
        missShake = 1f
        mascotMood = BounzyMood.SAD_CRYING
        mascotTimer = 1.0f
        triggerArcadeHaptic(view, ArcadeHapticKind.MISS_THUD)
        val pt = laneReceptorPoint(lane)
        judgements.add(
            ArcadeFloatingJudgement(
                x = highwaySize.width * 0.5f,
                y = highwaySize.height * 0.56f,
                primaryText = "MISS",
                secondaryText = ArcadeStudioPalette.LaneNames[lane],
                color = ArcadeStudioPalette.CoralAlert,
                life = 0.70f,
                maxLife = 0.70f,
                scaleBoost = 0.94f
            )
        )
        shockwaves.add(
            ArcadeShockwave(
                x = pt.x,
                y = pt.y,
                startRadius = 10f,
                endRadius = 62f,
                color = ArcadeStudioPalette.CoralAlert,
                strokeWidth = 3.5f,
                life = 0.30f,
                maxLife = 0.30f
            )
        )
        if (hp <= 0.001f) {
            finishRun()
        }
    }

    fun triggerLaneTap(lane: Int) {
        if (lane !in 0..3) return
        laneBeamIntensity[lane] = 1f
        if (phase != MeloBeatPhase.PLAYING) {
            triggerArcadeHaptic(view, ArcadeHapticKind.LIGHT_TAP)
            return
        }

        val now = elapsedSec - (latestLatencyMs / 1000f)
        val candidate = notes.firstOrNull { n ->
            !n.resolved && n.lane == lane && abs(n.hitSec - now) * 1000f <= difficulty.missMs
        }

        val pt = laneReceptorPoint(lane)
        val laneColor = ArcadeStudioPalette.LaneColors[lane]

        if (candidate == null) {
            triggerArcadeHaptic(view, ArcadeHapticKind.LIGHT_TAP)
            shockwaves.add(
                ArcadeShockwave(
                    x = pt.x,
                    y = pt.y,
                    startRadius = 12f,
                    endRadius = 46f,
                    color = laneColor.copy(alpha = 0.5f),
                    strokeWidth = 2.4f,
                    life = 0.22f,
                    maxLife = 0.22f
                )
            )
            return
        }

        candidate.resolved = true
        val deltaMs = abs(candidate.hitSec - now) * 1000f
        laneHitFlash[lane] = 1f

        when {
            deltaMs <= difficulty.perfectMs -> {
                perfectCount++
                combo++
                if (combo > maxCombo) maxCombo = combo
                val mult = 1 + (combo / 10).coerceAtMost(8)
                val starBonus = if (candidate.isAccentStar) 150 else 0
                val gained = (300 + starBonus) * mult
                score += gained
                hp = (hp + 0.032f).coerceAtMost(1f)
                mascotMood = if (combo >= 15) BounzyMood.FIRE_FLAME_HYPE else BounzyMood.RAVE_BASS_DROP
                mascotTimer = 0.85f
                triggerArcadeHaptic(
                    view,
                    if (combo % 10 == 0) ArcadeHapticKind.COMBO_MILESTONE else ArcadeHapticKind.PERFECT_HIT
                )
                spawnArcadeBurst(
                    particles = particles,
                    shockwaves = shockwaves,
                    x = pt.x,
                    y = pt.y,
                    primaryColor = laneColor,
                    secondaryColor = ArcadeStudioPalette.CrispWhite,
                    count = if (candidate.isAccentStar) 24 else 16,
                    speedMin = 140f,
                    speedMax = 450f,
                    ringEndRadius = 96f,
                    addDoubleRing = true
                )
                judgements.add(
                    ArcadeFloatingJudgement(
                        x = highwaySize.width * 0.5f,
                        y = highwaySize.height * 0.54f,
                        primaryText = if (candidate.isAccentStar) "STAR PERFECT!" else "PERFECT",
                        secondaryText = "+$gained",
                        color = laneColor,
                        life = 0.72f,
                        maxLife = 0.72f,
                        scaleBoost = if (candidate.isAccentStar) 1.18f else 1.08f
                    )
                )
            }
            deltaMs <= difficulty.greatMs -> {
                greatCount++
                combo++
                if (combo > maxCombo) maxCombo = combo
                val mult = 1 + (combo / 10).coerceAtMost(8)
                val gained = 150 * mult
                score += gained
                hp = (hp + 0.015f).coerceAtMost(1f)
                mascotMood = BounzyMood.EXCITED_JUMP
                mascotTimer = 0.7f
                triggerArcadeHaptic(view, ArcadeHapticKind.LIGHT_TAP)
                spawnArcadeBurst(
                    particles = particles,
                    shockwaves = shockwaves,
                    x = pt.x,
                    y = pt.y,
                    primaryColor = ArcadeStudioPalette.EmeraldPop,
                    secondaryColor = laneColor,
                    count = 11,
                    speedMin = 100f,
                    speedMax = 310f,
                    ringEndRadius = 74f,
                    addDoubleRing = false
                )
                judgements.add(
                    ArcadeFloatingJudgement(
                        x = highwaySize.width * 0.5f,
                        y = highwaySize.height * 0.55f,
                        primaryText = "GREAT",
                        secondaryText = "+$gained",
                        color = ArcadeStudioPalette.EmeraldPop,
                        life = 0.66f,
                        maxLife = 0.66f,
                        scaleBoost = 0.98f
                    )
                )
            }
            deltaMs <= difficulty.goodMs -> {
                goodCount++
                combo++
                if (combo > maxCombo) maxCombo = combo
                val mult = 1 + (combo / 10).coerceAtMost(8)
                val gained = 75 * mult
                score += gained
                mascotMood = BounzyMood.HAPPY_BOUNCE
                mascotTimer = 0.55f
                triggerArcadeHaptic(view, ArcadeHapticKind.LIGHT_TAP)
                spawnArcadeBurst(
                    particles = particles,
                    shockwaves = shockwaves,
                    x = pt.x,
                    y = pt.y,
                    primaryColor = ArcadeStudioPalette.WarmAmber,
                    secondaryColor = ArcadeStudioPalette.StudioGold,
                    count = 7,
                    speedMin = 80f,
                    speedMax = 220f,
                    ringEndRadius = 56f,
                    addDoubleRing = false
                )
                judgements.add(
                    ArcadeFloatingJudgement(
                        x = highwaySize.width * 0.5f,
                        y = highwaySize.height * 0.56f,
                        primaryText = "GOOD",
                        secondaryText = "+$gained",
                        color = ArcadeStudioPalette.WarmAmber,
                        life = 0.62f,
                        maxLife = 0.62f,
                        scaleBoost = 0.90f
                    )
                )
            }
            else -> {
                registerLaneMiss(lane)
            }
        }
    }

    // 60fps Highway Scroll & Physics Engine
    LaunchedEffect(phase, sessionSeed) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nowNanos ->
                val dt = if (lastNanos == 0L) 0.016f else ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = nowNanos

                if (phase == MeloBeatPhase.PLAYING) {
                    elapsedSec += dt
                    val now = elapsedSec - (latestLatencyMs / 1000f)

                    var allResolved = notes.isNotEmpty()
                    for (n in notes) {
                        if (!n.resolved) {
                            val overdueMs = (now - n.hitSec) * 1000f
                            if (overdueMs > difficulty.missMs) {
                                n.resolved = true
                                registerLaneMiss(n.lane)
                            } else {
                                allResolved = false
                            }
                        }
                    }

                    if (allResolved && phase == MeloBeatPhase.PLAYING) {
                        val lastNote = notes.maxOfOrNull { it.hitSec } ?: 0f
                        if (now > lastNote + 0.85f) {
                            finishRun()
                        }
                    }
                } else {
                    // Keep idle beat grid gently gliding in standby preview
                    elapsedSec += dt * 0.55f
                }

                for (i in 0..3) {
                    val decayTarget = if (lanePressed[i]) 0.72f else 0f
                    if (laneBeamIntensity[i] > decayTarget) {
                        laneBeamIntensity[i] = (laneBeamIntensity[i] - dt * 4.4f).coerceAtLeast(decayTarget)
                    } else if (lanePressed[i]) {
                        laneBeamIntensity[i] = 0.72f
                    }
                    if (laneHitFlash[i] > 0f) {
                        laneHitFlash[i] = (laneHitFlash[i] - dt * 5.2f).coerceAtLeast(0f)
                    }
                }

                if (missShake > 0f) missShake = (missShake - dt * 4.2f).coerceAtLeast(0f)
                if (mascotTimer > 0f) {
                    mascotTimer = (mascotTimer - dt).coerceAtLeast(0f)
                    if (mascotTimer <= 0f) {
                        mascotMood = when {
                            combo >= 15 -> BounzyMood.FIRE_FLAME_HYPE
                            combo >= 6 -> BounzyMood.RAVE_BASS_DROP
                            else -> BounzyMood.DANCING_GROOVE
                        }
                    }
                }

                stepArcadeEffects(dt, particles, shockwaves, judgements)
                renderTick = nowNanos
            }
        }
    }

    val shakeX = if (missShake > 0f) sin(elapsedSec * 85f) * 8f * missShake else 0f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ArcadeStudioPalette.StageDeepNavy,
                        ArcadeStudioPalette.StageObsidian
                    )
                )
            )
            .border(
                width = if (feverMode) 2.dp else 1.6.dp,
                color = if (feverMode) ArcadeStudioPalette.NeonMagenta else ArcadeStudioPalette.StageRim,
                shape = RoundedCornerShape(26.dp)
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header HUD with Reacting Bounzy, Score, Rank & Combo Flame
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(ArcadeStudioPalette.StageCardDark)
                    .border(
                        1.4.dp,
                        if (feverMode) ArcadeStudioPalette.NeonMagenta else ArcadeStudioPalette.StageRim,
                        RoundedCornerShape(15.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                BounzeMascotCanvas(
                    mood = if (phase == MeloBeatPhase.FINISHED) liveRank.mood else mascotMood,
                    accentColor = ArcadeStudioPalette.NeonMagenta,
                    secondaryColor = ArcadeStudioPalette.AcidLime,
                    forceLightRim = true,
                    beatPulse = telemetry.beatPulse,
                    energy = telemetry.bassEnergy.coerceAtLeast(0.45f),
                    modifier = Modifier.size(44.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "MELOBEAT 4D",
                        color = ArcadeStudioPalette.NeonMagenta,
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        letterSpacing = 0.8.sp
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(liveRank.color.copy(alpha = 0.2f))
                            .border(1.dp, liveRank.color, RoundedCornerShape(7.dp))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = if (feverMode) "FEVER ${liveRank.code}" else liveRank.code,
                            color = liveRank.color,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "%,d", score),
                        color = ArcadeStudioPalette.CrispWhite,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 17.sp
                    )
                    Text(
                        text = "$accuracyPct%",
                        color = ArcadeStudioPalette.AcidLime,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }

            ArcadeComboFlameBadge(combo = combo)
        }

        // Track & BPM Transport Strip
        ArcadeTrackTransportBar(
            currentTrack = currentTrack,
            isPlaying = isPlaying,
            bpm = effectiveBpm,
            latencyMs = latencyMs,
            accentColor = ArcadeStudioPalette.NeonMagenta,
            onTogglePlay = onTogglePlay
        )

        // Stage HP Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Speed,
                contentDescription = null,
                tint = if (feverMode) ArcadeStudioPalette.StudioGold else ArcadeStudioPalette.NeonMagenta,
                modifier = Modifier.size(16.dp)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(ArcadeStudioPalette.StageCardDark)
                    .border(1.dp, ArcadeStudioPalette.StageRim, RoundedCornerShape(999.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animatedHp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = if (feverMode) {
                                    listOf(ArcadeStudioPalette.NeonCyan, ArcadeStudioPalette.NeonMagenta, ArcadeStudioPalette.StudioGold)
                                } else {
                                    listOf(ArcadeStudioPalette.NeonMagenta, ArcadeStudioPalette.AcidLime)
                                }
                            )
                        )
                )
            }
            val doneNotes = notes.count { it.resolved }
            val totalNotes = notes.size.coerceAtLeast(1)
            Text(
                text = "$doneNotes/$totalNotes",
                color = ArcadeStudioPalette.CoolSilver,
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
        }

        // 3D Perspective Highway Canvas + Integrated Multi-Touch Receptor Deck
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(418.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(ArcadeStudioPalette.StageObsidian)
                .border(
                    width = 1.6.dp,
                    color = if (feverMode) ArcadeStudioPalette.StudioGold.copy(alpha = 0.8f) else ArcadeStudioPalette.StageRim,
                    shape = RoundedCornerShape(22.dp)
                )
        ) {
            // 3D Highway Canvas (upper 78% + overlays down to receptors)
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { highwaySize = it }
                    .graphicsLayer { translationX = shakeX }
            ) {
                val _tick = renderTick
                val w = size.width
                val h = size.height
                val horizonY = h * 0.14f
                val hitLineY = h * 0.87f
                val bass = latestTelemetry.bassEnergy.coerceIn(0f, 1f)
                val mid = latestTelemetry.midEnergy.coerceIn(0f, 1f)
                val treble = latestTelemetry.trebleEnergy.coerceIn(0f, 1f)
                val beat = latestTelemetry.beatPulse.coerceIn(0f, 1f)

                // Deep synthwave sky gradient above the horizon
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF160D2E),
                            ArcadeStudioPalette.StageDeepNavy,
                            ArcadeStudioPalette.StageObsidian
                        ),
                        startY = 0f,
                        endY = h
                    )
                )

                // Horizon glow portal reacting to bass + beatPulse
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            (if (feverMode) ArcadeStudioPalette.StudioGold else ArcadeStudioPalette.NeonMagenta)
                                .copy(alpha = 0.34f + bass * 0.28f),
                            ArcadeStudioPalette.NeonCyan.copy(alpha = 0.14f + mid * 0.15f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.5f, horizonY),
                        radius = w * 0.56f
                    ),
                    radius = w * 0.56f,
                    center = Offset(w * 0.5f, horizonY)
                )

                // Horizon live FFT spectrum bars
                drawStageEqualizerBackdrop(
                    fftBins = latestTelemetry.fftBins,
                    beatPulse = beat,
                    accentPrimary = ArcadeStudioPalette.NeonMagenta,
                    accentSecondary = ArcadeStudioPalette.NeonCyan,
                    bottomY = horizonY + 4f,
                    maxBarHeight = horizonY * 0.92f
                )

                val topSlice = projectHighwaySlice(0f, w, horizonY, hitLineY)
                val botSlice = projectHighwaySlice(1.06f, w, horizonY, hitLineY)
                val hitSlice = projectHighwaySlice(1f, w, horizonY, hitLineY)

                // Trapezoid Highway Asphalt Surface
                val deckPath = Path().apply {
                    moveTo(topSlice.leftX, topSlice.y)
                    lineTo(topSlice.rightX, topSlice.y)
                    lineTo(botSlice.rightX, botSlice.y)
                    lineTo(botSlice.leftX, botSlice.y)
                    close()
                }
                drawPath(
                    path = deckPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0B0E1E),
                            Color(0xFF10162E),
                            Color(0xFF0A0E1D)
                        ),
                        startY = topSlice.y,
                        endY = botSlice.y
                    )
                )

                // Subtle alternating lane tint strips + glowing laser lane flash beams on tap
                for (lane in 0..3) {
                    val f0 = lane / 4f
                    val f1 = (lane + 1) / 4f
                    val tl = topSlice.leftX + topSlice.width * f0
                    val tr = topSlice.leftX + topSlice.width * f1
                    val bl = botSlice.leftX + botSlice.width * f0
                    val br = botSlice.leftX + botSlice.width * f1
                    val laneColor = ArcadeStudioPalette.LaneColors[lane]
                    val energyBoost = when (lane) {
                        0 -> bass
                        1 -> mid
                        2 -> beat
                        else -> treble
                    }

                    val lanePath = Path().apply {
                        moveTo(tl, topSlice.y)
                        lineTo(tr, topSlice.y)
                        lineTo(br, botSlice.y)
                        lineTo(bl, botSlice.y)
                        close()
                    }
                    // Ambient lane glow reacting to frequency band
                    drawPath(
                        path = lanePath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                laneColor.copy(alpha = 0.02f + energyBoost * 0.05f),
                                laneColor.copy(alpha = 0.07f + energyBoost * 0.09f)
                            ),
                            startY = topSlice.y,
                            endY = botSlice.y
                        )
                    )

                    // Laser beam flash shooting up the lane when pressed or hit!
                    val beam = max(laneBeamIntensity[lane], laneHitFlash[lane])
                    if (beam > 0.02f) {
                        drawPath(
                            path = lanePath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    laneColor.copy(alpha = 0.04f * beam),
                                    laneColor.copy(alpha = 0.26f * beam),
                                    laneColor.copy(alpha = 0.62f * beam)
                                ),
                                startY = topSlice.y,
                                endY = botSlice.y
                            )
                        )
                        // Center bright laser core line
                        val tMid = (tl + tr) * 0.5f
                        val bMid = (bl + br) * 0.5f
                        drawLine(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    ArcadeStudioPalette.CrispWhite.copy(alpha = 0.72f * beam)
                                ),
                                startY = topSlice.y,
                                endY = hitSlice.y
                            ),
                            start = Offset(tMid, topSlice.y),
                            end = Offset(bMid, hitSlice.y),
                            strokeWidth = 5f * beam + 1.5f
                        )
                    }
                }

                // Scrolling 3D Beat-Grid Measure Lines synced to BPM
                val now = elapsedSec - (latestLatencyMs / 1000f)
                val travel = difficulty.travelSec
                val firstBeatIndex = ((now - 0.1f) / beatSec).toInt().coerceAtLeast(0)
                val lastBeatIndex = ((now + travel) / beatSec).toInt() + 1
                for (bIdx in firstBeatIndex..lastBeatIndex) {
                    val bTime = bIdx * beatSec
                    val u = 1f - ((bTime - now) / travel)
                    if (u in 0.02f..1.04f) {
                        val sl = projectHighwaySlice(u, w, horizonY, hitLineY)
                        val isMeasure = bIdx % 4 == 0
                        val lineAlpha = (u * 0.7f).coerceIn(0.06f, 0.72f)
                        drawLine(
                            color = if (isMeasure) {
                                ArcadeStudioPalette.CrispWhite.copy(alpha = lineAlpha * 0.68f)
                            } else {
                                ArcadeStudioPalette.NeonCyan.copy(alpha = lineAlpha * 0.28f)
                            },
                            start = Offset(sl.leftX, sl.y),
                            end = Offset(sl.rightX, sl.y),
                            strokeWidth = if (isMeasure) 2.4f * sl.depthScale else 1.2f * sl.depthScale
                        )
                    }
                }

                // Perspective Lane Divider Rails
                for (div in 0..4) {
                    val frac = div / 4f
                    val tx = topSlice.leftX + topSlice.width * frac
                    val bx = botSlice.leftX + botSlice.width * frac
                    val isEdge = (div == 0 || div == 4)
                    val railColor = when {
                        isEdge && feverMode -> ArcadeStudioPalette.StudioGold
                        isEdge -> ArcadeStudioPalette.NeonCyan.copy(alpha = 0.75f + beat * 0.25f)
                        else -> ArcadeStudioPalette.StageRim.copy(alpha = 0.72f)
                    }
                    drawLine(
                        color = railColor,
                        start = Offset(tx, topSlice.y),
                        end = Offset(bx, botSlice.y),
                        strokeWidth = if (isEdge) 3.6f + bass * 2.4f else 1.4f,
                        cap = StrokeCap.Round
                    )
                }

                // Glowing Hit-Line Receptor Bar across all 4 lanes
                drawLine(
                    color = ArcadeStudioPalette.CrispWhite.copy(alpha = 0.26f + beat * 0.22f),
                    start = Offset(hitSlice.leftX - 8f, hitSlice.y),
                    end = Offset(hitSlice.rightX + 8f, hitSlice.y),
                    strokeWidth = 10f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = if (feverMode) ArcadeStudioPalette.StudioGold else ArcadeStudioPalette.CrispWhite,
                    start = Offset(hitSlice.leftX, hitSlice.y),
                    end = Offset(hitSlice.rightX, hitSlice.y),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )

                // Draw Receptor Target Rings right on the Hit Line
                val hitLaneW = hitSlice.width / 4f
                for (lane in 0..3) {
                    val cx = hitSlice.leftX + hitLaneW * (lane + 0.5f)
                    val laneColor = ArcadeStudioPalette.LaneColors[lane]
                    val pressedScale = if (lanePressed[lane]) 0.88f else 1f
                    val flash = laneHitFlash[lane]
                    val padW = hitLaneW * 0.76f * pressedScale
                    val padH = 18f * pressedScale

                    drawRoundRect(
                        color = laneColor.copy(alpha = 0.20f + flash * 0.55f + (if (lanePressed[lane]) 0.30f else 0f)),
                        topLeft = Offset(cx - padW * 0.5f, hitSlice.y - padH * 0.5f),
                        size = Size(padW, padH),
                        cornerRadius = CornerRadius(padH * 0.5f, padH * 0.5f)
                    )
                    drawRoundRect(
                        color = if (lanePressed[lane] || flash > 0.2f) ArcadeStudioPalette.CrispWhite else laneColor,
                        topLeft = Offset(cx - padW * 0.5f, hitSlice.y - padH * 0.5f),
                        size = Size(padW, padH),
                        cornerRadius = CornerRadius(padH * 0.5f, padH * 0.5f),
                        style = Stroke(width = if (lanePressed[lane]) 3.4f else 2.2f)
                    )
                }

                // Draw Incoming 3D Perspective Notes (sorted far-to-near so nearer notes overlap cleanly)
                if (phase == MeloBeatPhase.PLAYING) {
                    for (note in notes) {
                        if (note.resolved) continue
                        val timeUntilHit = note.hitSec - now
                        if (timeUntilHit > travel || timeUntilHit < -(difficulty.missMs / 1000f)) continue
                        val u = 1f - (timeUntilHit / travel)
                        if (u < 0.01f) continue

                        val sl = projectHighwaySlice(u, w, horizonY, hitLineY)
                        val laneW = sl.width / 4f
                        val cx = sl.leftX + laneW * (note.lane + 0.5f)
                        val noteW = laneW * 0.78f
                        val noteH = (20f * sl.depthScale).coerceAtLeast(5f)
                        val laneColor = ArcadeStudioPalette.LaneColors[note.lane]
                        val alpha = (u * 3.5f).coerceIn(0f, 1f)

                        // Soft neon bloom under note
                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    laneColor.copy(alpha = 0.45f * alpha),
                                    Color.Transparent
                                ),
                                center = Offset(cx, sl.y),
                                radius = noteW * 0.72f
                            ),
                            topLeft = Offset(cx - noteW * 0.72f, sl.y - noteH * 1.15f),
                            size = Size(noteW * 1.44f, noteH * 2.3f)
                        )

                        // 3D Beveled Note Capsule
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    ArcadeStudioPalette.CrispWhite.copy(alpha = 0.95f * alpha),
                                    laneColor.copy(alpha = alpha),
                                    laneColor.copy(alpha = 0.78f * alpha)
                                ),
                                startY = sl.y - noteH * 0.55f,
                                endY = sl.y + noteH * 0.55f
                            ),
                            topLeft = Offset(cx - noteW * 0.5f, sl.y - noteH * 0.5f),
                            size = Size(noteW, noteH),
                            cornerRadius = CornerRadius(noteH * 0.48f, noteH * 0.48f)
                        )

                        // Inner specular highlight bar
                        drawRoundRect(
                            color = ArcadeStudioPalette.CrispWhite.copy(alpha = 0.82f * alpha),
                            topLeft = Offset(cx - noteW * 0.34f, sl.y - noteH * 0.24f),
                            size = Size(noteW * 0.68f, (noteH * 0.28f).coerceAtLeast(1.8f)),
                            cornerRadius = CornerRadius(4f, 4f)
                        )

                        // Gold star emblem on downbeat accent notes
                        if (note.isAccentStar) {
                            drawFourPointStar(
                                center = Offset(cx, sl.y),
                                outerRadius = (noteH * 0.72f).coerceAtLeast(6f),
                                innerRadius = (noteH * 0.28f).coerceAtLeast(2.5f),
                                rotationDeg = elapsedSec * 90f,
                                color = ArcadeStudioPalette.StudioGold.copy(alpha = alpha)
                            )
                        }
                    }
                }

                // Rising Center Combo Counter on Highway
                if (phase == MeloBeatPhase.PLAYING && combo >= 3) {
                    val comboY = h * 0.36f
                    val comboColor = if (feverMode) ArcadeStudioPalette.StudioGold else ArcadeStudioPalette.CrispWhite
                    comboCenterPaint.color = comboColor.copy(alpha = 0.88f).toArgb()
                    drawContext.canvas.nativeCanvas.drawText(
                        combo.toString(),
                        w * 0.5f,
                        comboY,
                        comboCenterPaint
                    )
                    comboSubPaint.color = (if (feverMode) ArcadeStudioPalette.NeonMagenta else ArcadeStudioPalette.NeonCyan).toArgb()
                    drawContext.canvas.nativeCanvas.drawText(
                        if (feverMode) "OVERDRIVE COMBO" else "COMBO",
                        w * 0.5f,
                        comboY + 18f,
                        comboSubPaint
                    )
                }

                // Particles, shockwaves, and judgements
                drawArcadeEffects(
                    particles = particles,
                    shockwaves = shockwaves,
                    judgements = judgements,
                    primaryPaint = judgePrimaryPaint,
                    secondaryPaint = judgeSecondaryPaint
                )
            }

            // Full-Width Multi-Touch Ergonomic Thumb Receptor Deck along bottom of arena!
            // Supports simultaneous 2-finger chords with zero keyboard labels.
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(94.dp)
                    .pointerInput(phase, difficulty, sessionSeed) {
                        val activePointerLanes = mutableMapOf<Long, Int>()
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                val widthPx = size.width.toFloat().coerceAtLeast(1f)
                                for (change in event.changes) {
                                    val pid = change.id.value
                                    val lane = ((change.position.x / widthPx) * 4f).toInt().coerceIn(0, 3)
                                    when (event.type) {
                                        PointerEventType.Press -> {
                                            if (change.pressed && !activePointerLanes.containsKey(pid)) {
                                                activePointerLanes[pid] = lane
                                                lanePressed[lane] = true
                                                triggerLaneTap(lane)
                                            }
                                        }
                                        PointerEventType.Release, PointerEventType.Exit -> {
                                            if (!change.pressed) {
                                                val oldLane = activePointerLanes.remove(pid)
                                                if (oldLane != null) {
                                                    lanePressed[oldLane] = activePointerLanes.values.contains(oldLane)
                                                }
                                            }
                                        }
                                        PointerEventType.Move -> {
                                            if (!change.pressed) {
                                                val oldLane = activePointerLanes.remove(pid)
                                                if (oldLane != null) {
                                                    lanePressed[oldLane] = activePointerLanes.values.contains(oldLane)
                                                }
                                            }
                                        }
                                        else -> Unit
                                    }
                                }
                            }
                        }
                    }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    for (lane in 0..3) {
                        val laneColor = ArcadeStudioPalette.LaneColors[lane]
                        val pressed = lanePressed[lane]
                        val flash = laneHitFlash[lane]
                        val scale by animateFloatAsState(
                            targetValue = if (pressed) 0.93f else 1f,
                            animationSpec = spring(stiffness = Spring.StiffnessHigh),
                            label = "lane_pad_scale_$lane"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(0.84f)
                                .scale(scale)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            laneColor.copy(alpha = if (pressed) 0.62f else 0.22f + flash * 0.35f),
                                            ArcadeStudioPalette.StageCardDark.copy(alpha = 0.94f)
                                        )
                                    )
                                )
                                .border(
                                    width = if (pressed) 2.2.dp else 1.4.dp,
                                    color = if (pressed) ArcadeStudioPalette.CrispWhite else laneColor.copy(alpha = 0.78f),
                                    shape = RoundedCornerShape(16.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = laneIcons[lane],
                                    contentDescription = ArcadeStudioPalette.LaneNames[lane],
                                    tint = if (pressed) ArcadeStudioPalette.CrispWhite else laneColor,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = ArcadeStudioPalette.LaneNames[lane],
                                    color = if (pressed) ArcadeStudioPalette.CrispWhite else laneColor.copy(alpha = 0.9f),
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.sp,
                                    letterSpacing = 0.6.sp
                                )
                            }
                        }
                    }
                }
            }

            // Standby Overlay
            androidx.compose.animation.AnimatedVisibility(
                visible = phase == MeloBeatPhase.READY,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ArcadeStudioPalette.StageObsidian.copy(alpha = 0.78f))
                        .padding(18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BounzeMascotCanvas(
                            mood = BounzyMood.RAVE_BASS_DROP,
                            accentColor = ArcadeStudioPalette.NeonMagenta,
                            secondaryColor = ArcadeStudioPalette.AcidLime,
                            forceLightRim = true,
                            beatPulse = telemetry.beatPulse,
                            energy = 0.85f,
                            modifier = Modifier.size(72.dp)
                        )
                        Text(
                            text = "4-LANE TOUCH HIGHWAY",
                            color = ArcadeStudioPalette.CrispWhite,
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Tap the 4 color-coded studio pads as notes cross the glowing hit bar. Multi-touch chords supported!",
                            color = ArcadeStudioPalette.CoolSilver,
                            fontFamily = tokens.bodyFont,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        ArcadeDifficultyPillBar(
                            options = MeloBeatDifficulty.entries.map { it.label },
                            selectedIndex = MeloBeatDifficulty.entries.indexOf(difficulty),
                            accentColor = ArcadeStudioPalette.NeonMagenta,
                            onSelect = { idx -> difficulty = MeloBeatDifficulty.entries[idx] }
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(ArcadeStudioPalette.NeonMagenta, ArcadeStudioPalette.StudioGold)
                                    )
                                )
                                .clickable { startRun(difficulty) }
                                .padding(vertical = 13.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = ArcadeStudioPalette.StageObsidian,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "DROP THE BEAT • ${difficulty.label}",
                                    color = ArcadeStudioPalette.StageObsidian,
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 14.sp,
                                    letterSpacing = 0.8.sp
                                )
                            }
                        }
                    }
                }
            }

            // Summary Overlay
            androidx.compose.animation.AnimatedVisibility(
                visible = phase == MeloBeatPhase.FINISHED,
                enter = fadeIn() + scaleIn(initialScale = 0.94f),
                exit = fadeOut()
            ) {
                ArcadeResultSummaryOverlay(
                    title = "MELOBEAT • ${difficulty.label}",
                    subtitle = if (hp <= 0.001f) "Highway overloaded — try locking onto the downbeat!" else "Clean 4-lane set complete!",
                    score = score,
                    accuracyPct = accuracyPct,
                    maxCombo = maxCombo,
                    misses = missCount,
                    statPairs = listOf(
                        "PERFECT" to "$perfectCount",
                        "PERFECT" to "$perfectCount",
                        "GREAT" to "$greatCount",
                        "GOOD" to "$goodCount",
                        "MISS" to "$missCount"
                    ),
                    accentColor = ArcadeStudioPalette.NeonMagenta,
                    primaryButtonLabel = "PLAY AGAIN",
                    onReplay = { startRun(difficulty) }
                )
            }
        }

        // Quick Difficulty & Restart Footer
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ArcadeDifficultyPillBar(
                options = MeloBeatDifficulty.entries.map { it.label },
                selectedIndex = MeloBeatDifficulty.entries.indexOf(difficulty),
                accentColor = ArcadeStudioPalette.NeonMagenta,
                onSelect = { idx ->
                    val nextDiff = MeloBeatDifficulty.entries[idx]
                    if (phase == MeloBeatPhase.PLAYING) {
                        startRun(nextDiff)
                    } else {
                        difficulty = nextDiff
                    }
                },
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ArcadeStudioPalette.StageCardDark)
                    .border(1.2.dp, ArcadeStudioPalette.StageRim, RoundedCornerShape(14.dp))
                    .clickable { startRun(difficulty) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Restart",
                    tint = ArcadeStudioPalette.NeonMagenta,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}


// =================================================================================================
// GAME 3: BOUNZE! LYRIC BLANK — EDITORIAL LYRIC QUIZ + 10S COUNTDOWN + REACTING BOUNZY
// =================================================================================================

private data class LyricBlankQuestion(
    val trackTitle: String,
    val artistName: String,
    val accentColor: Color,
    val isFromLibrary: Boolean,
    val previousLine: String,
    val prefixText: String,
    val missingWord: String,
    val suffixText: String,
    val options: List<String>
)

private val LyricStopWords = setOf(
    "that", "with", "this", "from", "your", "they", "have", "been", "just", "into",
    "what", "when", "where", "will", "would", "could", "should", "there", "their",
    "about", "which", "them", "then", "than", "some", "more", "like", "know", "only",
    "over", "such", "also", "very", "here", "were", "does", "dont", "cant", "wont",
    "yeah", "whoa", "ohhh", "oohs", "aahh", "laaa", "naaa", "make", "made", "take"
)

private val LyricDistractorBank = listOf(
    "midnight", "echoes", "velvet", "horizon", "silver", "heartbeat", "thunder",
    "skyline", "rhythm", "daydream", "starlight", "whispers", "gravity", "static",
    "neon", "forever", "shadows", "symphony", "embers", "mirrors", "frequency",
    "ocean", "sunrise", "melody", "electric", "memory", "crimson", "crystal",
    "golden", "magnetic", "wonder", "velocity", "aurora", "compass", "lantern",
    "prism", "groove", "cascade", "voyage", "phantom", "solstice", "spark",
    "velour", "tempo", "canyon", "breeze", "shimmer", "pulse", "harmony", "orbit"
)

private data class CuratedLyricTemplate(
    val title: String,
    val artist: String,
    val hex: String,
    val prevLine: String,
    val activeLine: String,
    val targetWord: String
)

private val CuratedStudioLyricSessions = listOf(
    CuratedLyricTemplate(
        title = "Midnight Cassette",
        artist = "Velvet Frequency",
        hex = "#00F0FF",
        prevLine = "Streetlights hum in stereo down the avenue",
        activeLine = "We chase the silver skyline until the dawn breaks through",
        targetWord = "skyline"
    ),
    CuratedLyricTemplate(
        title = "Analog Heartbeat",
        artist = "Studio Nova",
        hex = "#FF2E97",
        prevLine = "Drop the needle gently on a rainy afternoon",
        activeLine = "Every spinning groove holds a golden melody in tune",
        targetWord = "melody"
    ),
    CuratedLyricTemplate(
        title = "Zero Gravity Groove",
        artist = "Orbit Club",
        hex = "#CCFF00",
        prevLine = "Turn the faders upward till the sub begins to glide",
        activeLine = "Floating past all gravity with rhythm on our side",
        targetWord = "gravity"
    ),
    CuratedLyricTemplate(
        title = "Neon Raincheck",
        artist = "Pastel Transit",
        hex = "#FFD166",
        prevLine = "Reflections paint the pavement in electric violet light",
        activeLine = "Soft radio whispers carry echoes through the night",
        targetWord = "echoes"
    ),
    CuratedLyricTemplate(
        title = "Prism Overdrive",
        artist = "Kinetik Tape",
        hex = "#9D7BFF",
        prevLine = "Count it in on four before the synthesizers bloom",
        activeLine = "A thousand bright sparks illuminate the studio room",
        targetWord = "sparks"
    ),
    CuratedLyricTemplate(
        title = "Amber Horizon",
        artist = "Coastline FM",
        hex = "#FF8C69",
        prevLine = "Windows rolled down low beside the quiet ocean tide",
        activeLine = "Chasing every sunrise with the bassline amplified",
        targetWord = "sunrise"
    ),
    CuratedLyricTemplate(
        title = "Crystal Static",
        artist = "Lumen & Friends",
        hex = "#2CE89A",
        prevLine = "Dialing past the stations from a distant summer night",
        activeLine = "Through the silver static shines a lantern burning bright",
        targetWord = "lantern"
    ),
    CuratedLyricTemplate(
        title = "Starlight Reverb",
        artist = "Echo Avenue",
        hex = "#00F0FF",
        prevLine = "Every chord hangs longer in the velvet studio air",
        activeLine = "Lost inside a daydream while the speakers pull us there",
        targetWord = "daydream"
    ),
    CuratedLyricTemplate(
        title = "Magnetic Tempo",
        artist = "Bounze Collective",
        hex = "#FF2E97",
        prevLine = "Hands up when the snare snaps tight against the floor",
        activeLine = "Feel that sudden thunder shaking every closed door",
        targetWord = "thunder"
    ),
    CuratedLyricTemplate(
        title = "Solstice Tape",
        artist = "Golden Hour Trio",
        hex = "#FFD166",
        prevLine = "Polaroids and headphones scattered on the wooden deck",
        activeLine = "Keep the fragile memory spinning on the final track",
        targetWord = "memory"
    ),
    CuratedLyricTemplate(
        title = "Aurora Signal",
        artist = "Nightshift Synth",
        hex = "#9D7BFF",
        prevLine = "Tuning up the oscillator high above the town",
        activeLine = "Paint a neon aurora before the curtain comes down",
        targetWord = "aurora"
    ),
    CuratedLyricTemplate(
        title = "Velvet Compass",
        artist = "Metro Lo-Fi",
        hex = "#CCFF00",
        prevLine = "Following the vinyl crackle past the midnight train",
        activeLine = "Music is the compass guiding us right through the rain",
        targetWord = "compass"
    )
)

private val LrcTimestampRegex = Regex("\\[\\d{1,3}:\\d{2}(?:[.:]\\d{1,3})?]")
private val EnhancedWordTagRegex = Regex("<\\d{1,3}:\\d{2}(?:[.:]\\d{1,3})?>")
private val MetadataLineRegex = Regex("^\\[[a-zA-Z]{2,8}:.*]$")

private fun cleanLrcTextToLines(lrcText: String): List<String> {
    if (lrcText.isBlank()) return emptyList()
    return lrcText.lineSequence()
        .map { it.trim() }
        .filter { it.isNotBlank() && !MetadataLineRegex.matches(it) }
        .map { raw ->
            raw.replace(LrcTimestampRegex, "")
                .replace(EnhancedWordTagRegex, "")
                .replace(Regex("\\s+"), " ")
                .trim()
        }
        .filter { line ->
            line.length in 18..96 &&
                !line.startsWith("(") &&
                !line.startsWith("[") &&
                !line.contains("http", ignoreCase = true) &&
                line.split(' ').count { it.length >= 3 } >= 4
        }
        .distinct()
        .toList()
}

private fun buildLyricBlankQuestions(
    tracks: List<TrackEntity>,
    lyrics: List<LyricsEntity>,
    seed: Int,
    roundCount: Int = 10
): List<LyricBlankQuestion> {
    val rng = Random(seed)
    val trackMap = tracks.associateBy { it.id }
    val allLibraryWords = mutableSetOf<String>()
    val parsedCandidates = mutableListOf<Triple<TrackEntity?, List<String>, Int>>()

    for (lyric in lyrics) {
        val lines = cleanLrcTextToLines(lyric.lrcText)
        if (lines.size >= 2) {
            parsedCandidates.add(Triple(trackMap[lyric.trackId], lines, lines.size))
            for (line in lines) {
                line.split(Regex("[^A-Za-z']+")).forEach { token ->
                    val cleaned = token.trim('\'')
                    if (cleaned.length in 4..11 && cleaned.all { it.isLetter() } &&
                        cleaned.lowercase(Locale.US) !in LyricStopWords
                    ) {
                        allLibraryWords.add(cleaned)
                    }
                }
            }
        }
    }

    val questions = mutableListOf<LyricBlankQuestion>()
    val usedLines = mutableSetOf<String>()
    val shuffledCandidates = parsedCandidates.shuffled(rng)

    // 1. Harvest real library lyrics first
    for ((track, lines, _) in shuffledCandidates) {
        if (questions.size >= roundCount) break
        val indices = (1 until lines.size).shuffled(rng)
        var pickedForTrack = 0
        for (idx in indices) {
            if (questions.size >= roundCount || pickedForTrack >= 2) break
            val activeLine = lines[idx]
            if (activeLine in usedLines) continue
            val prevLine = lines[idx - 1]
            val q = makeQuestionFromLine(
                trackTitle = track?.title?.ifBlank { "Library Track" } ?: "Library Track",
                artistName = track?.artist?.ifBlank { "Your Collection" } ?: "Your Collection",
                accentColor = parseSafeHexColor(track?.artAccentColorHex, ArcadeStudioPalette.NeonCyan),
                isFromLibrary = true,
                prevLine = prevLine,
                activeLine = activeLine,
                forcedTargetWord = null,
                wordPool = allLibraryWords,
                rng = rng
            )
            if (q != null) {
                questions.add(q)
                usedLines.add(activeLine)
                pickedForTrack++
            }
        }
    }

    // 2. Smoothly top up with curated BOUNZE! Studio Sessions if library has < 10 lyric rounds
    if (questions.size < roundCount) {
        val curated = CuratedStudioLyricSessions.shuffled(rng)
        for (tpl in curated) {
            if (questions.size >= roundCount) break
            val q = makeQuestionFromLine(
                trackTitle = tpl.title,
                artistName = tpl.artist,
                accentColor = parseSafeHexColor(tpl.hex, ArcadeStudioPalette.NeonCyan),
                isFromLibrary = false,
                prevLine = tpl.prevLine,
                activeLine = tpl.activeLine,
                forcedTargetWord = tpl.targetWord,
                wordPool = allLibraryWords,
                rng = rng
            )
            if (q != null) {
                questions.add(q)
            }
        }
    }

    return questions.take(roundCount)
}

private fun makeQuestionFromLine(
    trackTitle: String,
    artistName: String,
    accentColor: Color,
    isFromLibrary: Boolean,
    prevLine: String,
    activeLine: String,
    forcedTargetWord: String?,
    wordPool: Set<String>,
    rng: Random
): LyricBlankQuestion? {
    val wordRegex = Regex("[A-Za-z]{4,12}")
    val matches = wordRegex.findAll(activeLine).toList()
    val chosenMatch = if (forcedTargetWord != null) {
        matches.firstOrNull { it.value.equals(forcedTargetWord, ignoreCase = true) }
    } else {
        matches.filter { m ->
            val lower = m.value.lowercase(Locale.US)
            lower !in LyricStopWords && m.value.length in 5..11
        }.ifEmpty {
            matches.filter { it.value.lowercase(Locale.US) !in LyricStopWords }
        }.randomOrNull(rng)
    } ?: return null

    val missing = chosenMatch.value
    val prefix = activeLine.substring(0, chosenMatch.range.first)
    val suffix = activeLine.substring(chosenMatch.range.last + 1)

    // Match capitalization style for authentic distractors
    val isCapitalized = missing.first().isUpperCase()
    fun matchCase(w: String): String {
        val lower = w.lowercase(Locale.US)
        return if (isCapitalized) lower.replaceFirstChar { it.uppercaseChar() } else lower
    }

    val distractorSet = linkedSetOf<String>()
    val targetLower = missing.lowercase(Locale.US)

    val combinedPool = (wordPool.toList().shuffled(rng) + LyricDistractorBank.shuffled(rng))
    for (cand in combinedPool) {
        if (distractorSet.size >= 3) break
        val lower = cand.lowercase(Locale.US)
        if (lower != targetLower && !lower.contains(targetLower) && !targetLower.contains(lower)) {
            distractorSet.add(matchCase(cand))
        }
    }
    if (distractorSet.size < 3) return null

    val options = (distractorSet.toList() + missing).shuffled(rng)
    return LyricBlankQuestion(
        trackTitle = trackTitle,
        artistName = artistName,
        accentColor = accentColor,
        isFromLibrary = isFromLibrary,
        previousLine = prevLine,
        prefixText = prefix,
        missingWord = missing,
        suffixText = suffix,
        options = options
    )
}

@Composable
fun BounzeRedesignedLyricFillGame(
    tracks: List<TrackEntity>,
    lyrics: List<LyricsEntity>,
    onRecordScore: (gameKey: String, score: Int, accuracyPct: Int, maxCombo: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val latestOnRecordScore by rememberUpdatedState(onRecordScore)

    val roundLimit = 10
    val secondsPerRound = 10f

    var sessionSeed by remember { mutableIntStateOf(419) }
    val questions = remember(tracks, lyrics, sessionSeed) {
        buildLyricBlankQuestions(tracks, lyrics, sessionSeed, roundLimit)
    }

    var roundIndex by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var maxStreak by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var wrongCount by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<String?>(null) }
    var timedOut by remember { mutableStateOf(false) }
    var timeLeftSec by remember { mutableFloatStateOf(secondsPerRound) }
    var finished by remember { mutableStateOf(false) }
    var scoreRecorded by remember { mutableStateOf(false) }
    var lastEarnedPoints by remember { mutableIntStateOf(0) }
    var renderTick by remember { mutableLongStateOf(0L) }

    val particles = remember { mutableListOf<ArcadeParticle>() }
    val shockwaves = remember { mutableListOf<ArcadeShockwave>() }
    val judgements = remember { mutableListOf<ArcadeFloatingJudgement>() }
    var cardBoxSize by remember { mutableStateOf(IntSize(1, 1)) }

    val currentQ = questions.getOrNull(roundIndex)
    val answered = selectedOption != null || timedOut
    val isCorrect = selectedOption != null && currentQ != null &&
        selectedOption.equals(currentQ.missingWord, ignoreCase = true)

    val answeredTotal = correctCount + wrongCount
    val accuracyPct = if (answeredTotal == 0) 100 else {
        ((correctCount.toFloat() / answeredTotal.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    }

    fun restartGame() {
        sessionSeed += 37
        roundIndex = 0
        score = 0
        streak = 0
        maxStreak = 0
        correctCount = 0
        wrongCount = 0
        selectedOption = null
        timedOut = false
        timeLeftSec = secondsPerRound
        finished = false
        scoreRecorded = false
        lastEarnedPoints = 0
        particles.clear()
        shockwaves.clear()
        judgements.clear()
        triggerArcadeHaptic(view, ArcadeHapticKind.LIGHT_TAP)
    }

    fun advanceToNextRound() {
        if (roundIndex + 1 >= questions.size) {
            finished = true
            if (!scoreRecorded) {
                scoreRecorded = true
                val finalAcc = if (questions.isEmpty()) 0 else {
                    ((correctCount.toFloat() / questions.size.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
                }
                latestOnRecordScore("lyric_blank", score, finalAcc, maxStreak)
                triggerArcadeHaptic(view, ArcadeHapticKind.VICTORY_FANFARE)
            }
        } else {
            roundIndex++
            selectedOption = null
            timedOut = false
            timeLeftSec = secondsPerRound
            lastEarnedPoints = 0
        }
    }

    fun submitAnswer(choice: String) {
        if (answered || finished || currentQ == null) return
        selectedOption = choice
        val right = choice.equals(currentQ.missingWord, ignoreCase = true)
        if (right) {
            correctCount++
            streak++
            if (streak > maxStreak) maxStreak = streak
            val speedBonus = (timeLeftSec * 15f).roundToInt()
            val streakMult = 1 + (streak / 3).coerceAtMost(4)
            val gained = (120 + speedBonus) * streakMult
            score += gained
            lastEarnedPoints = gained
            triggerArcadeHaptic(
                view,
                if (streak >= 3) ArcadeHapticKind.COMBO_MILESTONE else ArcadeHapticKind.PERFECT_HIT
            )
            spawnArcadeBurst(
                particles = particles,
                shockwaves = shockwaves,
                x = cardBoxSize.width * 0.5f,
                y = cardBoxSize.height * 0.45f,
                primaryColor = ArcadeStudioPalette.EmeraldPop,
                secondaryColor = ArcadeStudioPalette.StudioGold,
                count = 24,
                speedMin = 110f,
                speedMax = 380f,
                ringEndRadius = 140f,
                addDoubleRing = true
            )
        } else {
            wrongCount++
            streak = 0
            lastEarnedPoints = 0
            triggerArcadeHaptic(view, ArcadeHapticKind.MISS_THUD)
        }
    }

    // 60fps smooth 10-second countdown & celebration particle physics
    LaunchedEffect(roundIndex, answered, finished, sessionSeed) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nowNanos ->
                val dt = if (lastNanos == 0L) 0.016f else ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = nowNanos

                if (!finished && !answered && currentQ != null) {
                    timeLeftSec = (timeLeftSec - dt).coerceAtLeast(0f)
                    if (timeLeftSec <= 0f) {
                        timedOut = true
                        wrongCount++
                        streak = 0
                        lastEarnedPoints = 0
                        triggerArcadeHaptic(view, ArcadeHapticKind.MISS_THUD)
                    }
                }
                stepArcadeEffects(dt, particles, shockwaves, judgements)
                renderTick = nowNanos
            }
        }
    }

    // Auto-advance briefly after revealing answer so flow feels crisp and arcade-paced
    LaunchedEffect(roundIndex, answered, finished) {
        if (answered && !finished) {
            delay(1450L)
            advanceToNextRound()
        }
    }

    val mascotMood = when {
        finished -> computeArcadeRank(accuracyPct, wrongCount).mood
        !answered -> BounzyMood.SEARCH_DETECTIVE
        isCorrect && streak >= 4 -> BounzyMood.CROWN_CHAMPION
        isCorrect -> BounzyMood.CELEBRATE
        else -> BounzyMood.SAD_CRYING
    }

    val mascotCaption = when {
        finished -> "Set complete!"
        !answered && timeLeftSec <= 3.0f -> "Hurry! Clock's ticking!"
        !answered -> "Which word fits the verse?"
        isCorrect && streak >= 3 -> "ON FIRE! +$lastEarnedPoints pts!"
        isCorrect -> "Nailed it! +$lastEarnedPoints pts!"
        timedOut -> "Time's up! Word: ${currentQ?.missingWord.orEmpty()}"
        else -> "So close! It was \"${currentQ?.missingWord.orEmpty()}\""
    }

    val timerFraction = (timeLeftSec / secondsPerRound).coerceIn(0f, 1f)
    val timerColor = when {
        timerFraction > 0.50f -> ArcadeStudioPalette.NeonCyan
        timerFraction > 0.25f -> ArcadeStudioPalette.StudioGold
        else -> ArcadeStudioPalette.CoralAlert
    }

    val inf = rememberInfiniteTransition(label = "lyric_pulse")
    val blankGlow by inf.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "blank_pill_glow"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ArcadeStudioPalette.StageDeepNavy,
                        ArcadeStudioPalette.StageObsidian
                    )
                )
            )
            .border(1.6.dp, ArcadeStudioPalette.StageRim, RoundedCornerShape(26.dp))
            .onSizeChanged { cardBoxSize = it }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Studio HUD Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "LYRIC BLANK",
                            color = ArcadeStudioPalette.StudioGold,
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            letterSpacing = 0.8.sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(ArcadeStudioPalette.StageElevated)
                                .border(1.dp, ArcadeStudioPalette.StudioGold.copy(alpha = 0.55f), RoundedCornerShape(7.dp))
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "ROUND ${(roundIndex + 1).coerceAtMost(questions.size)}/${questions.size}",
                                color = ArcadeStudioPalette.StudioGold,
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = String.format(Locale.US, "%,d PTS", score),
                            color = ArcadeStudioPalette.CrispWhite,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "$accuracyPct% ACC",
                            color = ArcadeStudioPalette.EmeraldPop,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ArcadeComboFlameBadge(combo = streak)
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(ArcadeStudioPalette.StageCardDark)
                            .border(1.dp, ArcadeStudioPalette.StageRim, CircleShape)
                            .clickable { restartGame() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "New Set",
                            tint = ArcadeStudioPalette.CoolSilver,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            // Reacting Bounzy Detective / Celebrate / Sad Stage Ribbon
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(ArcadeStudioPalette.StageCardDark)
                    .border(
                        width = 1.3.dp,
                        color = when {
                            answered && isCorrect -> ArcadeStudioPalette.EmeraldPop.copy(alpha = 0.75f)
                            answered && !isCorrect -> ArcadeStudioPalette.CoralAlert.copy(alpha = 0.75f)
                            else -> ArcadeStudioPalette.StageRim
                        },
                        shape = RoundedCornerShape(18.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BounzeMascotCanvas(
                    mood = mascotMood,
                    accentColor = currentQ?.accentColor ?: ArcadeStudioPalette.StudioGold,
                    secondaryColor = ArcadeStudioPalette.NeonCyan,
                    forceLightRim = true,
                    energy = if (answered && isCorrect) 0.95f else 0.55f,
                    modifier = Modifier.size(56.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            answered && isCorrect -> "BOUNZY CHEERS!"
                            answered && !isCorrect -> "BOUNZY FEELS IT..."
                            else -> "BOUNZY LISTENS"
                        },
                        color = when {
                            answered && isCorrect -> ArcadeStudioPalette.EmeraldPop
                            answered && !isCorrect -> ArcadeStudioPalette.CoralAlert
                            else -> ArcadeStudioPalette.NeonCyan
                        },
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = mascotCaption,
                        color = ArcadeStudioPalette.CrispWhite,
                        fontFamily = tokens.bodyFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                // Numeric 10s countdown badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(timerColor.copy(alpha = 0.16f))
                        .border(1.2.dp, timerColor.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = String.format(Locale.US, "%.1fs", timeLeftSec),
                        color = timerColor,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp
                    )
                }
            }

            // Smooth 10-second animated countdown progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(ArcadeStudioPalette.StageCardDark)
                    .border(1.dp, ArcadeStudioPalette.StageRim, RoundedCornerShape(999.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(timerFraction)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(timerColor, timerColor.copy(alpha = 0.65f))
                            )
                        )
                )
            }

            // Sleek Frosted Editorial Lyric Card
            if (currentQ != null) {
                val cardAccent = currentQ.accentColor
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    cardAccent.copy(alpha = 0.18f),
                                    ArcadeStudioPalette.StageCardDark,
                                    ArcadeStudioPalette.StageElevated.copy(alpha = 0.85f)
                                )
                            )
                        )
                        .border(
                            width = 1.5.dp,
                            color = cardAccent.copy(alpha = 0.52f),
                            shape = RoundedCornerShape(22.dp)
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Track attribution pill row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(cardAccent.copy(alpha = 0.22f))
                                    .border(1.dp, cardAccent.copy(alpha = 0.65f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = cardAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = currentQ.trackTitle,
                                    color = ArcadeStudioPalette.CrispWhite,
                                    fontFamily = tokens.bodyFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false,
                                )
                                Text(
                                    text = currentQ.artistName,
                                    color = ArcadeStudioPalette.CoolSilver,
                                    fontFamily = tokens.bodyFont,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false,
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (currentQ.isFromLibrary) ArcadeStudioPalette.EmeraldPop.copy(alpha = 0.18f)
                                    else ArcadeStudioPalette.ElectricViolet.copy(alpha = 0.22f)
                                )
                                .border(
                                    1.dp,
                                    if (currentQ.isFromLibrary) ArcadeStudioPalette.EmeraldPop.copy(alpha = 0.6f)
                                    else ArcadeStudioPalette.ElectricViolet.copy(alpha = 0.65f),
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = if (currentQ.isFromLibrary) "YOUR LYRICS" else "STUDIO SET",
                                color = if (currentQ.isFromLibrary) ArcadeStudioPalette.EmeraldPop else ArcadeStudioPalette.CrispWhite,
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp
                            )
                        }
                    }

                    // Previous context lyric line
                    Text(
                        text = "\"${currentQ.previousLine}\"",
                        color = ArcadeStudioPalette.CoolSilver.copy(alpha = 0.78f),
                        fontFamily = tokens.bodyFont,
                        fontStyle = FontStyle.Italic,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )

                    // Active Lyric Line with Glowing Highlighted Blank Pill
                    val blankDisplay = if (answered) " ${currentQ.missingWord} " else "  ________  "
                    val blankColor = when {
                        !answered -> ArcadeStudioPalette.StudioGold.copy(alpha = blankGlow)
                        isCorrect -> ArcadeStudioPalette.EmeraldPop
                        else -> ArcadeStudioPalette.CoralAlert
                    }
                    val blankBg = when {
                        !answered -> ArcadeStudioPalette.StudioGold.copy(alpha = 0.22f)
                        isCorrect -> ArcadeStudioPalette.EmeraldPop.copy(alpha = 0.26f)
                        else -> ArcadeStudioPalette.CoralAlert.copy(alpha = 0.26f)
                    }

                    Text(
                        text = buildAnnotatedString {
                            withStyle(
                                SpanStyle(
                                    color = ArcadeStudioPalette.CrispWhite,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            ) {
                                append(currentQ.prefixText)
                            }
                            withStyle(
                                SpanStyle(
                                    color = blankColor,
                                    background = blankBg,
                                    fontWeight = FontWeight.Black
                                )
                            ) {
                                append(blankDisplay)
                            }
                            withStyle(
                                SpanStyle(
                                    color = ArcadeStudioPalette.CrispWhite,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            ) {
                                append(currentQ.suffixText)
                            }
                        },
                        fontFamily = tokens.bodyFont,
                        fontSize = 19.sp,
                        lineHeight = 27.sp
                    )
                }

                // 4 Tactile Touch Answer Buttons (2x2 clean grid, zero keyboard hints)
                val optionPairs = currentQ.options.chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    optionPairs.forEachIndexed { rowIdx, rowChoices ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            rowChoices.forEachIndexed { colIdx, choice ->
                                val globalIdx = rowIdx * 2 + colIdx
                                val isThisCorrect = choice.equals(currentQ.missingWord, ignoreCase = true)
                                val isThisSelected = selectedOption == choice
                                val bgTarget = when {
                                    !answered -> ArcadeStudioPalette.StageCardDark
                                    isThisCorrect -> ArcadeStudioPalette.EmeraldPop.copy(alpha = 0.28f)
                                    isThisSelected && !isThisCorrect -> ArcadeStudioPalette.CoralAlert.copy(alpha = 0.28f)
                                    else -> ArcadeStudioPalette.StageCardDark.copy(alpha = 0.55f)
                                }
                                val borderTarget = when {
                                    !answered -> ArcadeStudioPalette.StageRim
                                    isThisCorrect -> ArcadeStudioPalette.EmeraldPop
                                    isThisSelected && !isThisCorrect -> ArcadeStudioPalette.CoralAlert
                                    else -> ArcadeStudioPalette.StageRim.copy(alpha = 0.4f)
                                }
                                val animBg by animateColorAsState(bgTarget, tween(200), label = "opt_bg_$globalIdx")
                                val animBorder by animateColorAsState(borderTarget, tween(200), label = "opt_bd_$globalIdx")
                                val scale by animateFloatAsState(
                                    targetValue = if (answered && isThisCorrect) 1.03f else 1f,
                                    animationSpec = spring(dampingRatio = 0.55f),
                                    label = "opt_sc_$globalIdx"
                                )
                                val dotColor = ArcadeStudioPalette.LaneColors[globalIdx % ArcadeStudioPalette.LaneColors.size]

                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .scale(scale)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(animBg)
                                        .border(
                                            width = if (answered && (isThisCorrect || isThisSelected)) 2.dp else 1.3.dp,
                                            color = animBorder,
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .clickable(enabled = !answered && !finished) {
                                            submitAnswer(choice)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    answered && isThisCorrect -> ArcadeStudioPalette.EmeraldPop
                                                    answered && isThisSelected -> ArcadeStudioPalette.CoralAlert
                                                    else -> dotColor.copy(alpha = 0.22f)
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        when {
                                            answered && isThisCorrect -> Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = ArcadeStudioPalette.StageObsidian,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            answered && isThisSelected -> Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = null,
                                                tint = ArcadeStudioPalette.StageObsidian,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            else -> Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(dotColor)
                                            )
                                        }
                                    }
                                    Text(
                                        text = choice,
                                        color = if (answered && !isThisCorrect && !isThisSelected) {
                                            ArcadeStudioPalette.CoolSilver.copy(alpha = 0.55f)
                                        } else {
                                            ArcadeStudioPalette.CrispWhite
                                        },
                                        fontFamily = tokens.bodyFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Round progress dots footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until questions.size) {
                    val active = i == roundIndex && !finished
                    val passed = i < roundIndex || finished
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(6.dp)
                            .width(if (active) 20.dp else 6.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                when {
                                    active -> ArcadeStudioPalette.StudioGold
                                    passed -> ArcadeStudioPalette.EmeraldPop.copy(alpha = 0.72f)
                                    else -> ArcadeStudioPalette.StageRim
                                }
                            )
                    )
                }
            }
        }

        // Celebration Particle Overlay Canvas (pointer-transparent)
        Canvas(modifier = Modifier.matchParentSize()) {
            val _tick = renderTick
            if (particles.isNotEmpty() || shockwaves.isNotEmpty()) {
                for (s in shockwaves) {
                    val t = (1f - (s.life / s.maxLife)).coerceIn(0f, 1f)
                    val radius = s.startRadius + (s.endRadius - s.startRadius) * t
                    val alpha = (1f - t).coerceIn(0f, 1f)
                    drawCircle(
                        color = s.color.copy(alpha = alpha * 0.7f),
                        radius = radius,
                        center = Offset(s.x, s.y),
                        style = Stroke(width = s.strokeWidth * (1f - t * 0.5f))
                    )
                }
                for (p in particles) {
                    val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
                    drawFourPointStar(
                        center = Offset(p.x, p.y),
                        outerRadius = p.radius * 1.6f,
                        innerRadius = p.radius * 0.55f,
                        rotationDeg = p.rotation,
                        color = p.color.copy(alpha = alpha)
                    )
                }
            }
        }

        // 10-Round Victory Summary Overlay
        androidx.compose.animation.AnimatedVisibility(
            visible = finished,
            enter = fadeIn() + scaleIn(initialScale = 0.94f),
            exit = fadeOut(),
            modifier = Modifier.matchParentSize()
        ) {
            ArcadeResultSummaryOverlay(
                title = "LYRIC BLANK • 10 ROUNDS",
                subtitle = "You nailed $correctCount of ${questions.size} lyric blanks!",
                score = score,
                accuracyPct = accuracyPct,
                maxCombo = maxStreak,
                misses = wrongCount,
                statPairs = listOf(
                    "RIGHT" to "$correctCount/${questions.size}",
                    "CORRECT" to "$correctCount",
                    "MISSED" to "$wrongCount",
                    "BEST STREAK" to "${maxStreak}x"
                ),
                accentColor = ArcadeStudioPalette.StudioGold,
                primaryButtonLabel = "NEW 10-ROUND SET",
                onReplay = { restartGame() }
            )
        }
    }
}
