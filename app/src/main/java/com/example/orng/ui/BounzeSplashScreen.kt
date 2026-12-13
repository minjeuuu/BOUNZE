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
 * Editorial Neo-Brutalist Kinetic Splash:
 * Fast (< 950 ms), tactile Swiss color-block wipe, peeking spinning LP sleeve with the
 * minimal Acid Face emblem, and monumental baseline-clipped BOUNZE wordmark.
 */
@Composable
fun BounzeSplashScreen(
    visible: Boolean,
    onFinished: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val shutterReveal = remember { Animatable(0f) }
    val sleeveScale = remember { Animatable(0.76f) }
    val discSlide = remember { Animatable(0f) }
    val titleRise = remember { Animatable(1f) }
    val barFill = remember { Animatable(0f) }
    val winkProgress = remember { Animatable(0f) }
    var finishedOnce by remember { mutableStateOf(false) }

    val inf = rememberInfiniteTransition(label = "bounze_splash_lp")
    val discSpin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "bounze_splash_disc_spin"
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
        launch { shutterReveal.animateTo(1f, tween(340, easing = FastOutSlowInEasing)) }
        launch { sleeveScale.animateTo(1f, spring(dampingRatio = 0.54f, stiffness = Spring.StiffnessMedium)) }
        launch {
            delay(90L)
            discSlide.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 280f))
        }
        launch {
            delay(130L)
            titleRise.animateTo(0f, spring(dampingRatio = 0.66f, stiffness = 360f))
        }
        launch {
            delay(220L)
            winkProgress.animateTo(1f, tween(140, easing = FastOutSlowInEasing))
        }
        launch {
            barFill.animateTo(1f, tween(780, easing = FastOutSlowInEasing))
        }
        delay(920L)
        completeSplash()
    }

    val screenW = LocalConfiguration.current.screenWidthDp
    val isTablet = screenW >= 700
    val sleeveSize = if (isTablet) 168.dp else 138.dp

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
            // Swiss editorial dot-grid + bold Acid-Lime architectural color-block shutter
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val reveal = shutterReveal.value

                // Top color-block band sweeping smoothly from left
                drawRect(
                    color = Color(0xFFCCFF00),
                    topLeft = Offset(0f, 0f),
                    size = Size(w * reveal, h * 0.56f)
                )
                // Crisp structural divider seam
                drawLine(
                    color = Color(0xFF111111),
                    start = Offset(0f, h * 0.56f),
                    end = Offset(w * reveal, h * 0.56f),
                    strokeWidth = 3.5.dp.toPx()
                )
                // Subtle tactile architectural grid dots
                val step = 26.dp.toPx()
                var y = step
                while (y < h) {
                    var x = step
                    while (x < w) {
                        val onLime = y < h * 0.56f
                        drawCircle(
                            color = if (onLime) Color(0x16111111) else Color(0x12FFFFFF),
                            radius = 1.6.dp.toPx(),
                            center = Offset(x, y)
                        )
                        x += step
                    }
                    y += step
                }
            }

            // Top editorial edition metadata bar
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

            // Centerpiece: Tactile Vinyl Sleeve with Peeking Spinning LP + Minimal Acid Face Mark
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(sleeveSize + (if (isTablet) 70.dp else 56.dp))
                        .height(sleeveSize + 10.dp)
                        .graphicsLayer {
                            scaleX = sleeveScale.value
                            scaleY = sleeveScale.value
                        },
                    contentAlignment = Alignment.CenterStart
                ) {
                    // Spinning matte black LP disc peeking cleanly from the right of the sleeve
                    Canvas(
                        modifier = Modifier
                            .size(sleeveSize - 8.dp)
                            .align(Alignment.CenterStart)
                            .graphicsLayer {
                                translationX = (if (isTablet) 66.dp else 52.dp).toPx() * discSlide.value
                            }
                    ) {
                        val r = size.minDimension * 0.5f
                        val c = Offset(r, r)
                        rotate(discSpin, pivot = c) {
                            drawCircle(Color(0xFF111111), r, c)
                            drawCircle(Color(0xFF1D202C), r * 0.94f, c)
                            drawCircle(Color(0x28FFFFFF), r * 0.78f, c, style = Stroke(1.2.dp.toPx()))
                            drawCircle(Color(0x20FFFFFF), r * 0.60f, c, style = Stroke(1.2.dp.toPx()))
                            drawCircle(Color(0xFFFF4D9E), r * 0.36f, c)
                            drawCircle(Color(0xFF111111), r * 0.36f, c, style = Stroke(2.4.dp.toPx()))
                            drawCircle(Color(0xFF0E1016), r * 0.11f, c)
                        }
                    }

                    // Hard offset shadow behind record sleeve
                    Box(
                        modifier = Modifier
                            .size(sleeveSize)
                            .offset(x = 7.dp, y = 7.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFF111111))
                    )

                    // Crisp Square Vinyl Sleeve featuring the redesigned minimal winking Acid Face
                    Box(
                        modifier = Modifier
                            .size(sleeveSize)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFFFAF8F2))
                            .border(3.2.dp, Color(0xFF111111), RoundedCornerShape(22.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(18.dp)) {
                            val w = size.width
                            val h = size.height
                            val ink = Color(0xFF111111)
                            val strokeW = (w * 0.085f).coerceAtLeast(5.dp.toPx())

                            // Clean vertical capsule left eye
                            val eyeW = w * 0.16f
                            val eyeH = h * 0.27f
                            drawRoundRect(
                                color = ink,
                                topLeft = Offset(w * 0.22f, h * 0.24f),
                                size = Size(eyeW, eyeH),
                                cornerRadius = CornerRadius(eyeW * 0.5f, eyeW * 0.5f)
                            )
                            drawCircle(
                                color = Color.White,
                                radius = eyeW * 0.22f,
                                center = Offset(w * 0.28f, h * 0.32f)
                            )

                            // Animated right eye transitioning into crisp playful wink arc
                            val winkPath = Path().apply {
                                val lift = h * 0.12f * winkProgress.value
                                moveTo(w * 0.58f, h * 0.39f)
                                quadraticTo(w * 0.70f, h * 0.39f - lift, w * 0.82f, h * 0.39f)
                            }
                            drawPath(
                                path = winkPath,
                                color = ink,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )

                            // Crisp confident curved smile
                            val smilePath = Path().apply {
                                moveTo(w * 0.27f, h * 0.64f)
                                quadraticTo(w * 0.50f, h * 0.84f, w * 0.73f, h * 0.64f)
                            }
                            drawPath(
                                path = smilePath,
                                color = ink,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(34.dp))

                // Monumental baseline-clipped BOUNZE editorial wordmark
                Box(modifier = Modifier.clipToBounds()) {
                    Text(
                        text = "BOUNZE!",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black,
                            fontSize = if (isTablet) 64.sp else 52.sp,
                            letterSpacing = (-1.6).sp
                        ),
                        color = Color(0xFFFAF8F2),
                        modifier = Modifier.graphicsLayer {
                            translationY = titleRise.value * 72f
                            alpha = (1f - titleRise.value * 0.85f).coerceIn(0f, 1f)
                        }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "PLAY  |  SYNC  |  COLLECT",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 3.sp,
                        fontSize = 11.sp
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
                    text = "MATTHEW CORPUZ",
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
