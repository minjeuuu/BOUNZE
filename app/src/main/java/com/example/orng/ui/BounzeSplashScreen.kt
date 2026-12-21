package com.example.orng.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun NeoBrutalWinkingMascot(
    size: Dp = 128.dp,
    isWinking: Boolean = true,
    beatPulse: Float = 0.4f,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    BounzeMascotCanvas(
        mood = if (isWinking) BounzyMood.WINK_GUIDE else BounzyMood.HAPPY_BOUNCE,
        accentColor = Color(0xFFCCFF00),
        secondaryColor = Color(0xFFFF4D9E),
        forceLightRim = tokens.palette.isDark,
        stableBodyColor = true,
        beatPulse = beatPulse,
        modifier = modifier.size(size)
    )
}

@Composable
fun NeoBrutalVectorMusicNote(
    size: Dp = 24.dp,
    fillColor: Color = Color(0xFFFFD84D),
    inkColor: Color = Color(0xFF111111),
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = (w * 0.11f).coerceAtLeast(2.2f)
        val beamPath = Path().apply {
            moveTo(w * 0.34f, h * 0.21f)
            lineTo(w * 0.87f, h * 0.11f)
            lineTo(w * 0.87f, h * 0.28f)
            lineTo(w * 0.34f, h * 0.38f)
            close()
        }
        drawLine(inkColor, Offset(w * 0.39f, h * 0.76f), Offset(w * 0.39f, h * 0.24f), strokeWidth = stroke * 1.15f, cap = StrokeCap.Round)
        drawLine(inkColor, Offset(w * 0.84f, h * 0.67f), Offset(w * 0.84f, h * 0.14f), strokeWidth = stroke * 1.15f, cap = StrokeCap.Round)
        drawPath(beamPath, color = fillColor)
        drawPath(beamPath, color = inkColor, style = Stroke(width = stroke * 0.85f, join = StrokeJoin.Round))
        drawOval(fillColor, Offset(w * 0.09f, h * 0.66f), Size(w * 0.33f, h * 0.24f))
        drawOval(inkColor, Offset(w * 0.09f, h * 0.66f), Size(w * 0.33f, h * 0.24f), style = Stroke(width = stroke * 0.85f))
        drawOval(fillColor, Offset(w * 0.54f, h * 0.57f), Size(w * 0.33f, h * 0.24f))
        drawOval(inkColor, Offset(w * 0.54f, h * 0.57f), Size(w * 0.33f, h * 0.24f), style = Stroke(width = stroke * 0.85f))
    }
}

/**
 * Kinetic Neo-Brutalist Mascot Splash Screen:
 * Fast (~1.05s), high-energy Swiss color-block shutter wipe, live spinning LP disc,
 * animated squash-and-stretch Bounzy mascot (bounce -> DJ groove -> cheeky wink!) with
 * orbiting Neo-Brutalist vector music notes & starbursts, and snapping BOUNZE! wordmark.
 */
@Composable
fun BounzeSplashScreen(
    visible: Boolean,
    onFinished: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current

    val shutterReveal = remember { Animatable(0f) }
    val mascotScale = remember { Animatable(0.45f) }
    val mascotDropY = remember { Animatable(-80f) }
    val discSlide = remember { Animatable(0f) }
    val titleRise = remember { Animatable(1f) }
    val barFill = remember { Animatable(0f) }
    var splashMood by remember { mutableStateOf(BounzyMood.HAPPY_BOUNCE) }
    var finishedOnce by remember { mutableStateOf(false) }

    val inf = rememberInfiniteTransition(label = "bounze_splash_lp")
    val discSpin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
        label = "bounze_splash_disc_spin"
    )
    val mascotBeat by inf.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bounze_splash_beat"
    )
    val noteFloat by inf.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bounze_splash_note_float"
    )

    fun completeSplash() {
        if (!finishedOnce) {
            finishedOnce = true
            onFinished()
        }
    }

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        finishedOnce = false
        splashMood = BounzyMood.HAPPY_BOUNCE
        launch { shutterReveal.animateTo(1f, tween(340, easing = FastOutSlowInEasing)) }
        launch { mascotDropY.animateTo(0f, spring(dampingRatio = 0.46f, stiffness = 340f)) }
        launch { mascotScale.animateTo(1f, spring(dampingRatio = 0.44f, stiffness = 320f)) }
        launch {
            delay(80L)
            discSlide.animateTo(1f, spring(dampingRatio = 0.56f, stiffness = 260f))
        }
        launch {
            delay(140L)
            titleRise.animateTo(0f, spring(dampingRatio = 0.62f, stiffness = 350f))
        }
        launch {
            delay(280L)
            splashMood = BounzyMood.DJ_SCRATCH
            delay(460L)
            splashMood = BounzyMood.WINK_GUIDE
        }
        launch {
            barFill.animateTo(1f, tween(1550, easing = FastOutSlowInEasing))
        }
        delay(1750L)
        completeSplash()
    }

    val screenW = LocalConfiguration.current.screenWidthDp
    val isTablet = screenW >= 700
    val stageCardSize = if (isTablet) 186.dp else 154.dp

    AnimatedVisibility(
        visible = visible,
        exit = slideOutVertically(tween(240, easing = FastOutSlowInEasing)) { -it / 5 } + fadeOut(tween(200))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0E1016))
                .clipToBounds()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                    completeSplash()
                }
        ) {
            // Swiss editorial dot-grid + Acid-Lime shutter + concentric beat pulse waves
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val reveal = shutterReveal.value

                drawRect(
                    color = Color(0xFFCCFF00),
                    topLeft = Offset(0f, 0f),
                    size = Size(w * reveal, h * 0.56f)
                )
                drawLine(
                    color = Color(0xFF111111),
                    start = Offset(0f, h * 0.56f),
                    end = Offset(w * reveal, h * 0.56f),
                    strokeWidth = 3.5.dp.toPx()
                )
                // Accent Sky & Magenta Neo-Brutal corner bars + 16-bar live bouncing studio spectrum!
                drawRect(
                    color = Color(0xFF7CD4FF),
                    topLeft = Offset(0f, h * 0.56f),
                    size = Size(w * 0.34f * reveal, 10.dp.toPx())
                )
                drawRect(
                    color = Color(0xFFFF4D9E),
                    topLeft = Offset(w * 0.34f * reveal, h * 0.56f),
                    size = Size(w * 0.66f * reveal, 10.dp.toPx())
                )
                val barCount = 16
                val barTotalW = w * 0.78f
                val barStartX = (w - barTotalW) * 0.5f
                val barGap = 4.dp.toPx()
                val singleBarW = (barTotalW - barGap * (barCount - 1)) / barCount
                val baseY = h * 0.556f
                for (b in 0 until barCount) {
                    val wave = kotlin.math.abs(kotlin.math.sin((b * 0.62f + mascotBeat * 3.4f).toDouble())).toFloat()
                    val barH = (12.dp.toPx() + wave * 54.dp.toPx()) * reveal
                    val bx = barStartX + b * (singleBarW + barGap)
                    drawRect(
                        color = if (b % 3 == 0) Color(0xFF111111) else if (b % 3 == 1) Color(0xFFFF4D9E) else Color(0xFF7CD4FF),
                        topLeft = Offset(bx, baseY - barH),
                        size = Size(singleBarW, barH)
                    )
                }
                // Concentric beat-wave rings behind mascot centerpiece
                val centerPt = Offset(w * 0.5f, h * 0.44f)
                val baseR = minOf(w, h) * 0.24f
                for (ring in 0..2) {
                    val pulseR = baseR * (1.0f + ring * 0.28f + mascotBeat * 0.08f) * reveal
                    drawCircle(
                        color = if (ring == 0) Color(0x28111111) else Color(0x16FFFFFF),
                        radius = pulseR,
                        center = centerPt,
                        style = Stroke(width = 2.2.dp.toPx())
                    )
                }
                val step = 26.dp.toPx()
                var y = step
                while (y < h) {
                    var x = step
                    while (x < w) {
                        val onLime = y < h * 0.56f
                        drawCircle(
                            color = if (onLime) Color(0x18111111) else Color(0x12FFFFFF),
                            radius = 1.6.dp.toPx(),
                            center = Offset(x, y)
                        )
                        x += step
                    }
                    y += step
                }
            }

            // Top editorial metadata bar
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF111111))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "HI-RES AUDIO",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.2.sp,
                            fontSize = 10.sp
                        ),
                        color = Color(0xFFCCFF00)
                    )
                }
                Text(
                    text = "v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp,
                        fontSize = 10.5.sp
                    ),
                    color = Color(0xFF111111)
                )
            }

            // Centerpiece: Spinning Vinyl LP + Live Animated Bounzy Mascot + Orbiting Notes
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(stageCardSize + (if (isTablet) 78.dp else 64.dp))
                        .height(stageCardSize + 24.dp)
                        .graphicsLayer {
                            translationY = mascotDropY.value
                            scaleX = mascotScale.value
                            scaleY = mascotScale.value
                        },
                    contentAlignment = Alignment.CenterStart
                ) {
                    // Spinning matte black LP disc peeking cleanly from the right
                    Canvas(
                        modifier = Modifier
                            .size(stageCardSize - 10.dp)
                            .align(Alignment.CenterStart)
                            .graphicsLayer {
                                translationX = (if (isTablet) 70.dp else 56.dp).toPx() * discSlide.value
                            }
                    ) {
                        val r = size.minDimension * 0.5f
                        val c = Offset(r, r)
                        rotate(discSpin, pivot = c) {
                            drawCircle(Color(0xFF111111), r, c)
                            drawCircle(Color(0xFF1D202C), r * 0.94f, c)
                            drawCircle(Color(0x28FFFFFF), r * 0.78f, c, style = Stroke(1.3.dp.toPx()))
                            drawCircle(Color(0x20FFFFFF), r * 0.60f, c, style = Stroke(1.3.dp.toPx()))
                            drawCircle(Color(0xFFFF4D9E), r * 0.36f, c)
                            drawCircle(Color(0xFF111111), r * 0.36f, c, style = Stroke(2.4.dp.toPx()))
                            drawCircle(Color(0xFF0E1016), r * 0.11f, c)
                        }
                    }

                    // Hard offset shadow behind mascot stage sleeve
                    Box(
                        modifier = Modifier
                            .size(stageCardSize)
                            .offset(x = 7.dp, y = 7.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color(0xFF090A0F))
                    )

                    // Tactile Neo-Brutalist Sleeve showcasing Live Animated Bounzy Mascot
                    Box(
                        modifier = Modifier
                            .size(stageCardSize)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color(0xFF161822))
                            .border(3.2.dp, Color(0xFF111111), RoundedCornerShape(24.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        BounzeMascotCanvas(
                            mood = splashMood,
                            accentColor = Color(0xFFCCFF00),
                            secondaryColor = Color(0xFFFF4D9E),
                            forceLightRim = true,
                            stableBodyColor = true,
                            beatPulse = mascotBeat,
                            modifier = Modifier
                                .size(stageCardSize * 0.84f)
                                .graphicsLayer {
                                    translationY = -mascotBeat * 6f
                                    rotationZ = if (splashMood == BounzyMood.DJ_SCRATCH) -5f else if (splashMood == BounzyMood.WINK_GUIDE) 4f else 0f
                                }
                        )
                    }

                    // Floating Neo-Brutalist vector music note + starburst stickers around Bounzy
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = (-10).dp, y = (-6).dp)
                            .graphicsLayer {
                                translationY = noteFloat
                                rotationZ = 10f
                            }
                    ) {
                        NeoBrutalVectorMusicNote(
                            size = 34.dp,
                            fillColor = Color(0xFFFFD84D),
                            inkColor = Color(0xFF111111)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset(x = (-14).dp, y = 4.dp)
                            .graphicsLayer {
                                translationY = -noteFloat * 0.7f
                            }
                    ) {
                        NeoBrutalCartoonSticker(
                            kind = BrutalStickerKind.STARBURST,
                            size = 36.dp,
                            primaryColor = Color(0xFF7CD4FF),
                            rotationDeg = -14f
                        )
                    }
                }

                Spacer(modifier = Modifier.height(26.dp))

                // Staggered kinetic letter-by-letter bouncing BOUNZE! wordmark with hard shadow
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clipToBounds()
                ) {
                    val letters = "BOUNZE!"
                    val letterColors = listOf(
                        Color(0xFFFAF8F2),
                        Color(0xFFCCFF00),
                        Color(0xFFFAF8F2),
                        Color(0xFF7CD4FF),
                        Color(0xFFFAF8F2),
                        Color(0xFFFF9DE2),
                        Color(0xFFFFD84D)
                    )
                    letters.forEachIndexed { idx, ch ->
                        val phaseWave = kotlin.math.sin((mascotBeat * Math.PI * 2.0 + idx * 0.55)).toFloat()
                        Box {
                            Text(
                                text = ch.toString(),
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = if (isTablet) 66.sp else 54.sp
                                ),
                                color = Color(0xFF000000),
                                modifier = Modifier
                                    .offset(x = 4.dp, y = 4.dp)
                                    .graphicsLayer {
                                        translationY = titleRise.value * (64f + idx * 14f) + phaseWave * 4.5f
                                        alpha = (1f - titleRise.value * 0.85f).coerceIn(0f, 1f)
                                    }
                            )
                            Text(
                                text = ch.toString(),
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = if (isTablet) 66.sp else 54.sp
                                ),
                                color = letterColors[idx % letterColors.size],
                                modifier = Modifier.graphicsLayer {
                                    translationY = titleRise.value * (64f + idx * 14f) + phaseWave * 4.5f
                                    alpha = (1f - titleRise.value * 0.85f).coerceIn(0f, 1f)
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "PLAY  |  SYNC  |  COLLECT  |  STUDIO",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.6.sp,
                        fontSize = 10.5.sp
                    ),
                    color = Color(0xFFCCFF00),
                    modifier = Modifier.graphicsLayer {
                        alpha = (1f - titleRise.value).coerceIn(0f, 1f)
                    }
                )
            }

            // Minimal razor-crisp hairline loader docked at bottom
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 36.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF1C202B))
                        .border(1.6.dp, Color(0xFFCCFF00).copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(barFill.value.coerceIn(0.04f, 1f))
                            .fillMaxHeight()
                            .background(Color(0xFFCCFF00))
                    )
                }
            }
        }
    }
}

@Composable
fun BounzeCreatorSignatureCard(modifier: Modifier = Modifier) {
    val tokens = LocalOrngTokens.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(end = 4.dp, bottom = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 4.dp, y = 4.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF111111))
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFFFFD84D))
                .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BounzeMascotCanvas(
                mood = BounzyMood.WINK_GUIDE,
                accentColor = Color(0xFFCCFF00),
                secondaryColor = Color(0xFFFF4D9E),
                forceLightRim = false,
                stableBodyColor = true,
                modifier = Modifier.size(54.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "MADE BY MATTHEW CORPUZ",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.6.sp
                    ),
                    color = Color(0xFF111111)
                )
                Text(
                    text = "BOUNZE! AUDIO STUDIO",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color(0xFF282433)
                )
            }
            NeoBrutalCartoonSticker(
                kind = BrutalStickerKind.STARBURST,
                size = 34.dp,
                primaryColor = Color(0xFFCCFF00),
                rotationDeg = 10f
            )
        }
    }
}
