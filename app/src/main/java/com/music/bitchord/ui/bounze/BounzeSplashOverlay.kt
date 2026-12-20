package com.music.bitchord.ui.bounze

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.ui.theme.BounzeCubeMark
import com.music.bitchord.ui.theme.BounzyMascot
import com.music.bitchord.ui.theme.LocalBounzeTokens
import com.music.bitchord.ui.theme.bounzeBrutalSurface
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Completely redesigned kinetic Neo-Editorial Brutalist splash overlay for BOUNZE!.
 *
 * Non-blocking: renders over the already-hydrating main shell with bouncy 3D cube
 * pop-in, halftone graphic backdrop, winking Bounzy mascot cameo, and crisp fade-out
 * in ~950ms so cold launch stays fast and unforgettable.
 */
@Composable
fun BounzeSplashOverlay(
    modifier: Modifier = Modifier,
) {
    val tokens = LocalBounzeTokens.current
    var visible by remember { mutableStateOf(true) }
    var mascotWink by remember { mutableStateOf(false) }

    val cubeScale = remember { Animatable(0.45f) }
    val cubeRotate = remember { Animatable(-16f) }
    val wordmarkShift = remember { Animatable(32f) }

    LaunchedEffect(Unit) {
        launch {
            cubeScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.52f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
        launch {
            cubeRotate.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.62f,
                    stiffness = Spring.StiffnessLow,
                ),
            )
        }
        launch {
            wordmarkShift.animateTo(
                targetValue = 0f,
                animationSpec = tween(420, easing = FastOutSlowInEasing),
            )
        }
        delay(420)
        mascotWink = true
        delay(560)
        visible = false
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(tween(260)) + scaleOut(tween(260), targetScale = 1.06f),
        modifier = modifier.fillMaxSize(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.canvas),
            contentAlignment = Alignment.Center,
        ) {
            // Subtle brutalist grid-paper print pattern
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 36.dp.toPx()
                val gridInk = tokens.border.copy(alpha = 0.16f)
                var x = 0f
                while (x < size.width) {
                    drawLine(gridInk, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += step
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(gridInk, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += step
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.padding(24.dp),
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    Box(
                        modifier = Modifier
                            .scale(cubeScale.value)
                            .rotate(cubeRotate.value)
                            .bounzeBrutalSurface(
                                background = tokens.card,
                                borderColor = tokens.ink,
                                shadowColor = tokens.accent,
                                borderWidth = 3.dp,
                                shadowOffset = 7.dp,
                                cornerRadius = 22.dp,
                            )
                            .padding(20.dp),
                    ) {
                        BounzeCubeMark(modifier = Modifier.size(92.dp))
                    }

                    BounzyMascot(
                        modifier = Modifier
                            .offset(x = 22.dp, y = 16.dp)
                            .size(56.dp),
                        winking = mascotWink,
                    )
                }

                Spacer(Modifier.height(4.dp))

                Row(
                    modifier = Modifier
                        .offset(y = wordmarkShift.value.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(tokens.accent)
                        .border(2.5.dp, Color(0xFF0E0E12), RoundedCornerShape(10.dp))
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "BOUNZE!",
                        color = tokens.onAccent,
                        fontWeight = FontWeight.Black,
                        fontSize = 30.sp,
                        letterSpacing = 2.5.sp,
                    )
                }

                Text(
                    text = "HI-RES AUDIO  |  LIVE GLOBE  |  NEO-BRUTAL STUDIO",
                    color = tokens.mutedInk,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    letterSpacing = 1.4.sp,
                )
            }
        }
    }
}
