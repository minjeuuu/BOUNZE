/*
 * Collectible Holographic Photocard & Instant Polaroid Film Now Playing stages for BOUNZE!.
 * Licensed under the GNU General Public License v3.0 (see LICENSE and NOTICE).
 */
package com.example.orng.ui.studio

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FlipCameraAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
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
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlinx.coroutines.launch

// =================================================================================================
// SHARED COLLECTIBLE HELPERS
// =================================================================================================

private fun parseCollectibleHex(hex: String, fallback: Color): Color {
    return try {
        val cleaned = hex.trim().removePrefix("#")
        when (cleaned.length) {
            6 -> Color(android.graphics.Color.parseColor("#$cleaned"))
            8 -> Color(android.graphics.Color.parseColor("#$cleaned"))
            else -> fallback
        }
    } catch (_: Throwable) {
        fallback
    }
}

private fun formatCollectibleDuration(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L)) / 1000L
    val mins = totalSeconds / 60L
    val secs = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

private fun formatCollectorSerial(track: TrackEntity): String {
    val hash = abs(track.id.hashCode() * 31 + track.title.hashCode())
    val edition = (hash % 999) + 1
    val batch = ('A' + (hash % 26))
    return String.format(Locale.US, "%c-%03d / 1000", batch, edition)
}

private fun formatCatalogNo(track: TrackEntity): String {
    val num = if (track.trackNumber > 0) track.trackNumber else (abs(track.id.hashCode()) % 99) + 1
    return String.format(Locale.US, "NO. %03d", num.coerceIn(1, 999))
}

private fun deterministicHash(seed: Int): Float {
    var x = seed xor 0x27d4eb2d
    x = (x xor (x ushr 15)) * 0x85ebca6b.toInt()
    x = (x xor (x ushr 13)) * 0xc2b2ae35.toInt()
    x = x xor (x ushr 16)
    return ((x and 0x7fffffff).toFloat() / 0x7fffffff.toFloat())
}

// =================================================================================================
// 1. HOLOGRAPHIC COLLECTIBLE PHOTOCARD STAGE (3D DRAG-TILTABLE IN RIGID PVC TOPLOADER)
// =================================================================================================

private enum class HoloFoilFinish(val label: String, val badgeCode: String) {
    PRISM_RAINBOW("PRISM RAINBOW", "HOLO-PRISM"),
    STARLIGHT_GLITTER("STARLIGHT GLITTER", "HOLO-STAR"),
    CRACKED_ICE("CRACKED ICE", "HOLO-ICE"),
    GOLD_FOIL("GOLD FOIL", "AU-24K")
}

@Composable
fun BounzeStudioHoloPhotocardStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current.density
    val seedColor = remember(track.artSeedColorHex) {
        parseCollectibleHex(track.artSeedColorHex, Color(0xFF9C7CF4))
    }
    val accentColor = remember(track.artAccentColorHex) {
        parseCollectibleHex(track.artAccentColorHex, Color(0xFF39D8E8))
    }

    var selectedFinish by remember { mutableStateOf(HoloFoilFinish.PRISM_RAINBOW) }
    var isFlipped by remember(track.id) { mutableStateOf(false) }

    // Drag tilt targets (in degrees)
    var dragRotX by remember { mutableFloatStateOf(0f) }
    var dragRotY by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    // Continuous ambient shimmer & subtle audio-driven breathing motion
    var animTime by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    animTime += dt * if (isPlaying) 1.35f else 0.45f
                }
                lastNanos = nanos
            }
        }
    }

    val idleRotX = if (!isDragging) {
        sin(animTime * 1.15f) * (2.6f + telemetry.bassEnergy * 4.5f)
    } else 0f
    val idleRotY = if (!isDragging) {
        cos(animTime * 0.85f) * (3.8f + telemetry.midEnergy * 5.2f)
    } else 0f

    val smoothRotX by animateFloatAsState(
        targetValue = (dragRotX + idleRotX).coerceIn(-24f, 24f),
        animationSpec = spring(
            dampingRatio = if (isDragging) 0.9f else Spring.DampingRatioMediumBouncy,
            stiffness = if (isDragging) 900f else Spring.StiffnessLow
        ),
        label = "holoRotX"
    )
    val smoothRotY by animateFloatAsState(
        targetValue = (dragRotY + idleRotY).coerceIn(-28f, 28f),
        animationSpec = spring(
            dampingRatio = if (isDragging) 0.9f else Spring.DampingRatioMediumBouncy,
            stiffness = if (isDragging) 900f else Spring.StiffnessLow
        ),
        label = "holoRotY"
    )
    val flipRotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = spring(
            dampingRatio = 0.76f,
            stiffness = 220f
        ),
        label = "holoFlip"
    )

    val showingBack = flipRotation > 90f
    val beatBoost = (telemetry.beatPulse * 0.65f + telemetry.overallEnergy * 0.35f).coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top stage bar: collector status + flip & reset controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFF141620))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = Color(0xFF7BF6FF),
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "${selectedFinish.badgeCode} • ${if (showingBack) "ARCHIVAL BACK" else "TOPLOADER 35PT"}",
                    color = Color(0xFFF2F5FA),
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp,
                    letterSpacing = 0.8.sp
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFF1A1D28))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(999.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            isFlipped = !isFlipped
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FlipCameraAndroid,
                            contentDescription = "Flip photocard",
                            tint = Color(0xFFF4F6FB),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isFlipped) "FRONT" else "FLIP 180°",
                            color = Color(0xFFF4F6FB),
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.5.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // 3D Stage Arena with dynamic tilt shadow
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(368.dp),
            contentAlignment = Alignment.Center
        ) {
            val cardHeight = min(maxHeight.value, 352f).dp
            val cardWidth = (cardHeight.value * 0.685f).dp

            // Dynamic tabletop cast shadow shifting opposite to tilt
            Box(
                modifier = Modifier
                    .width(cardWidth * 0.94f)
                    .height(cardHeight * 0.94f)
                    .offset(
                        x = (-smoothRotY * 0.55f).dp,
                        y = (12f + smoothRotX * 0.45f).dp
                    )
                    .graphicsLayer {
                        alpha = 0.45f
                        rotationX = smoothRotX * 0.4f
                        rotationY = (smoothRotY + flipRotation) * 0.12f
                    }
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.65f),
                                Color.Black.copy(alpha = 0.25f),
                                Color.Transparent
                            )
                        )
                    )
            )

            // Rigid PVC Toploader Sleeve + Collectible Photocard Assembly
            Box(
                modifier = Modifier
                    .width(cardWidth)
                    .height(cardHeight)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = {
                                isDragging = true
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            onDragEnd = {
                                isDragging = false
                                dragRotX = 0f
                                dragRotY = 0f
                            },
                            onDragCancel = {
                                isDragging = false
                                dragRotX = 0f
                                dragRotY = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragRotY = (dragRotY + dragAmount.x * 0.22f).coerceIn(-24f, 24f)
                                dragRotX = (dragRotX - dragAmount.y * 0.22f).coerceIn(-20f, 20f)
                            }
                        )
                    }
                    .pointerInput(track.id) {
                        detectTapGestures(
                            onTap = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                isFlipped = !isFlipped
                            }
                        )
                    }
                    .graphicsLayer {
                        cameraDistance = 15f * density
                        rotationX = smoothRotX
                        rotationY = smoothRotY + flipRotation
                        val scalePulse = 1f + beatBoost * 0.016f
                        scaleX = scalePulse
                        scaleY = scalePulse
                    }
            ) {
                // Outer Rigid Clear PVC Toploader Sleeve (wraps both front and back)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0x55DDF3FF),
                                    Color(0x22FFFFFF),
                                    Color(0x38BCE8FF),
                                    Color(0x45E9F8FF)
                                ),
                                start = Offset(0f, 0f),
                                end = Offset(600f, 900f)
                            )
                        )
                        .border(
                            width = 2.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.85f),
                                    Color(0xFF9CD8FF).copy(alpha = 0.45f),
                                    Color.White.copy(alpha = 0.72f),
                                    Color(0xFF72B5E8).copy(alpha = 0.55f)
                                )
                            ),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .padding(start = 10.dp, end = 10.dp, top = 14.dp, bottom = 11.dp)
                ) {
                    // Inner collectible photocard (2.5 x 3.5 proportions)
                    if (!showingBack) {
                        HoloPhotocardFrontFace(
                            track = track,
                            telemetry = telemetry,
                            finish = selectedFinish,
                            rotX = smoothRotX,
                            rotY = smoothRotY,
                            animTime = animTime,
                            beatBoost = beatBoost,
                            seedColor = seedColor,
                            accentColor = accentColor,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { rotationY = 180f }
                        ) {
                            HoloPhotocardBackFace(
                                track = track,
                                telemetry = telemetry,
                                finish = selectedFinish,
                                rotX = smoothRotX,
                                rotY = -smoothRotY,
                                animTime = animTime,
                                seedColor = seedColor,
                                accentColor = accentColor,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                // Rigid PVC Toploader Seam Rails, Top Loading Lip & Glossy Acrylic Specular Reflection
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(18.dp))
                ) {
                    val w = size.width
                    val h = size.height
                    val sideSeam = 8.5.dp.toPx()
                    val bottomSeam = 8.dp.toPx()

                    // Left & right welded PVC rails (translucent blue-white acrylic thickness)
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0x88E4F7FF),
                                Color(0x28A7D9F5),
                                Color.Transparent
                            ),
                            startX = 0f,
                            endX = sideSeam * 1.45f
                        ),
                        topLeft = Offset(0f, 0f),
                        size = Size(sideSeam * 1.45f, h)
                    )
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0x28A7D9F5),
                                Color(0x88E4F7FF)
                            ),
                            startX = w - sideSeam * 1.45f,
                            endX = w
                        ),
                        topLeft = Offset(w - sideSeam * 1.45f, 0f),
                        size = Size(sideSeam * 1.45f, h)
                    )

                    // Inner welded seam lines
                    drawLine(
                        color = Color.White.copy(alpha = 0.48f),
                        start = Offset(sideSeam, 12.dp.toPx()),
                        end = Offset(sideSeam, h - bottomSeam),
                        strokeWidth = 1.1.dp.toPx()
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.48f),
                        start = Offset(w - sideSeam, 12.dp.toPx()),
                        end = Offset(w - sideSeam, h - bottomSeam),
                        strokeWidth = 1.1.dp.toPx()
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.52f),
                        start = Offset(sideSeam, h - bottomSeam),
                        end = Offset(w - sideSeam, h - bottomSeam),
                        strokeWidth = 1.2.dp.toPx()
                    )

                    // Top rigid sleeve opening notch & double-wall acrylic lip
                    val lipY = 6.dp.toPx()
                    drawLine(
                        color = Color(0xBBEAF8FF),
                        start = Offset(sideSeam, lipY),
                        end = Offset(w - sideSeam, lipY),
                        strokeWidth = 1.4.dp.toPx()
                    )
                    drawLine(
                        color = Color.Black.copy(alpha = 0.25f),
                        start = Offset(sideSeam, lipY + 1.8.dp.toPx()),
                        end = Offset(w - sideSeam, lipY + 1.8.dp.toPx()),
                        strokeWidth = 0.9.dp.toPx()
                    )

                    // Diagonal glossy PVC reflection band tracking tilt angle
                    val tiltShift = (smoothRotY / 24f) * w * 0.65f + (smoothRotX / 20f) * h * 0.28f
                    val sheenStart = Offset(-w * 0.2f + tiltShift, 0f)
                    val sheenEnd = Offset(w * 0.72f + tiltShift, h * 0.85f)
                    drawRect(
                        brush = Brush.linearGradient(
                            0.0f to Color.Transparent,
                            0.36f to Color.Transparent,
                            0.47f to Color.White.copy(alpha = 0.22f),
                            0.51f to Color.White.copy(alpha = 0.34f),
                            0.56f to Color.White.copy(alpha = 0.14f),
                            0.68f to Color.Transparent,
                            1.0f to Color.Transparent,
                            start = sheenStart,
                            end = sheenEnd
                        )
                    )

                    // Corner acrylic specular glints
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.35f),
                        topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
                        size = Size(w - 4.dp.toPx(), h - 4.dp.toPx()),
                        cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Interactive Foil Finish Switcher Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HoloFoilFinish.entries.forEach { finish ->
                val isSelected = finish == selectedFinish
                val chipAccent = when (finish) {
                    HoloFoilFinish.PRISM_RAINBOW -> Color(0xFF6EF3FF)
                    HoloFoilFinish.STARLIGHT_GLITTER -> Color(0xFFD5A6FF)
                    HoloFoilFinish.CRACKED_ICE -> Color(0xFF9AE3FF)
                    HoloFoilFinish.GOLD_FOIL -> Color(0xFFF6CB65)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (isSelected) chipAccent else Color(0xFF171923))
                        .border(
                            width = 1.2.dp,
                            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(999.dp)
                        )
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedFinish = finish
                        }
                        .padding(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = finish.label,
                        color = if (isSelected) Color(0xFF0A0C12) else Color(0xFFE6ECF5),
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.5.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "DRAG TO TILT HOLO FOIL • TAP CARD TO FLIP",
            color = tokens.palette.inkMuted.copy(alpha = 0.78f),
            fontFamily = tokens.monoFont,
            fontSize = 9.sp,
            letterSpacing = 1.1.sp
        )
    }
}

@Composable
private fun HoloPhotocardFrontFace(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    finish: HoloFoilFinish,
    rotX: Float,
    rotY: Float,
    animTime: Float,
    beatBoost: Float,
    seedColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val foilBorderBrush = remember(finish, rotY) {
        when (finish) {
            HoloFoilFinish.PRISM_RAINBOW -> Brush.linearGradient(
                colors = listOf(
                    Color(0xFFFF6EC7),
                    Color(0xFFFFE45E),
                    Color(0xFF5CF2B8),
                    Color(0xFF56CCF2),
                    Color(0xFFB388FF)
                )
            )
            HoloFoilFinish.STARLIGHT_GLITTER -> Brush.linearGradient(
                colors = listOf(
                    Color(0xFFEBD9FF),
                    Color(0xFF9DF0FF),
                    Color(0xFFFFC1E3),
                    Color(0xFFFFFFFF)
                )
            )
            HoloFoilFinish.CRACKED_ICE -> Brush.linearGradient(
                colors = listOf(
                    Color(0xFFE5F9FF),
                    Color(0xFF81D4FA),
                    Color(0xFFC9EEFF),
                    Color(0xFF7C9CFF)
                )
            )
            HoloFoilFinish.GOLD_FOIL -> Brush.linearGradient(
                colors = listOf(
                    Color(0xFFFFE594),
                    Color(0xFFD19A36),
                    Color(0xFFFFF1BD),
                    Color(0xFF9A6A1C)
                )
            )
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0E1018))
            .border(2.dp, foilBorderBrush, RoundedCornerShape(12.dp))
    ) {
        // Base Artwork Layer
        if (!track.artUri.isNullOrBlank()) {
            AsyncImage(
                model = track.artUri,
                contentDescription = track.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(seedColor, accentColor, Color(0xFF141726))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.25f),
                    modifier = Modifier.size(92.dp)
                )
            }
        }

        // Bottom dark legibility scrim for collector nameplate
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.42f)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xAA0B0D14),
                            Color(0xEB090B12)
                        )
                    )
                )
        )

        // Multi-angle Holographic Foil Diffraction Shader Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawHoloFoilEffect(
                finish = finish,
                rotX = rotX,
                rotY = rotY,
                animTime = animTime,
                beatBoost = beatBoost,
                treble = telemetry.trebleEnergy,
                trackSeed = track.id.hashCode()
            )
        }

        // Top-left embossed collector stamp (NO. 001 / HI-RES)
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xB80A0D16))
                .border(
                    width = 1.dp,
                    brush = foilBorderBrush,
                    shape = RoundedCornerShape(6.dp)
                )
                .padding(horizontal = 7.dp, vertical = 4.dp)
        ) {
            Text(
                text = "${formatCatalogNo(track)} / ${if (track.isHiRes) "HI-RES" else "STUDIO"}",
                color = if (finish == HoloFoilFinish.GOLD_FOIL) Color(0xFFFFE8A3) else Color(0xFFF4F8FF),
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 8.5.sp,
                letterSpacing = 0.9.sp
            )
            Text(
                text = "BOUNZE COLLECTOR ED.",
                color = Color(0xFFB5C4DB),
                fontFamily = tokens.monoFont,
                fontSize = 7.sp,
                letterSpacing = 0.7.sp
            )
        }

        // Top-right embossed circular authenticity seal
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .size(34.dp)
                .clip(CircleShape)
                .background(Color(0x990D101B))
                .border(1.4.dp, foilBorderBrush, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "BZ",
                    color = if (finish == HoloFoilFinish.GOLD_FOIL) Color(0xFFFFE596) else Color.White,
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 9.5.sp,
                    lineHeight = 9.5.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${track.year % 100}",
                    color = Color(0xFFD6E2F5),
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 7.sp,
                    lineHeight = 7.sp
                )
            }
        }

        // Bottom Collector Foil Nameplate + Live Audio Pulse Bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp)
        ) {
            // Subtle live 16-bar micro foil spectrum
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
            ) {
                val bins = telemetry.fftBins
                val bars = 18
                val gap = 2.5.dp.toPx()
                val bw = (size.width - gap * (bars - 1)) / bars
                for (i in 0 until bars) {
                    val raw = if (bins.isNotEmpty()) bins[(i * bins.size) / bars] else 0.12f
                    val h = (raw.coerceIn(0.08f, 1f) * size.height)
                    val barColor = if (finish == HoloFoilFinish.GOLD_FOIL) {
                        Color(0xFFFFDC7A)
                    } else {
                        Color.hsv(((i * 18f + rotY * 4f + animTime * 40f) % 360f + 360f) % 360f, 0.55f, 1f)
                    }
                    drawRoundRect(
                        color = barColor.copy(alpha = 0.85f),
                        topLeft = Offset(i * (bw + gap), size.height - h),
                        size = Size(bw, h),
                        cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = track.title.uppercase(Locale.US),
                color = Color.White,
                fontFamily = tokens.displayFont,
                fontWeight = FontWeight.Black,
                fontSize = 14.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                letterSpacing = 0.4.sp,
                softWrap = false,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = track.artist,
                    color = Color(0xFFD6DFEE),
                    fontFamily = tokens.bodyFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                    softWrap = false,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(0.8.dp, foilBorderBrush, RoundedCornerShape(4.dp))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${track.codec.uppercase(Locale.US)} ${track.bitDepth}B",
                        color = Color.White,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.sp
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawHoloFoilEffect(
    finish: HoloFoilFinish,
    rotX: Float,
    rotY: Float,
    animTime: Float,
    beatBoost: Float,
    treble: Float,
    trackSeed: Int
) {
    val w = size.width
    val h = size.height
    val normX = (rotY / 24f).coerceIn(-1f, 1f)
    val normY = (rotX / 20f).coerceIn(-1f, 1f)
    val sweepOffset = (normX * 0.7f + normY * 0.35f + sin(animTime * 0.9f) * 0.14f)

    when (finish) {
        HoloFoilFinish.PRISM_RAINBOW -> {
            // Primary multi-angle rainbow diffraction sweep
            val shiftPx = sweepOffset * w * 1.1f
            drawRect(
                brush = Brush.linearGradient(
                    0.00f to Color.Transparent,
                    0.18f to Color(0xFFFF4EDB).copy(alpha = 0.22f + beatBoost * 0.14f),
                    0.34f to Color(0xFFFFD84D).copy(alpha = 0.26f + beatBoost * 0.14f),
                    0.50f to Color(0xFF42F5C5).copy(alpha = 0.30f + beatBoost * 0.16f),
                    0.66f to Color(0xFF4FB8FF).copy(alpha = 0.26f + beatBoost * 0.14f),
                    0.82f to Color(0xFFB36BFF).copy(alpha = 0.22f + beatBoost * 0.12f),
                    1.00f to Color.Transparent,
                    start = Offset(-w * 0.45f + shiftPx, -h * 0.15f),
                    end = Offset(w * 1.15f + shiftPx, h * 1.15f)
                ),
                blendMode = BlendMode.Screen
            )

            // Secondary counter-angle iridescent refraction ribbon
            val shift2 = -sweepOffset * w * 0.85f
            drawRect(
                brush = Brush.linearGradient(
                    0.0f to Color.Transparent,
                    0.40f to Color(0xFF63F5FF).copy(alpha = 0.15f + beatBoost * 0.12f),
                    0.52f to Color.White.copy(alpha = 0.22f + beatBoost * 0.12f),
                    0.64f to Color(0xFFFF75D8).copy(alpha = 0.16f + beatBoost * 0.10f),
                    1.0f to Color.Transparent,
                    start = Offset(w + shift2, 0f),
                    end = Offset(shift2, h)
                ),
                blendMode = BlendMode.Screen
            )

            // Fine horizontal micro-diffraction grating lines
            val lineStep = 6.dp.toPx()
            var y = 0f
            while (y < h) {
                drawLine(
                    color = Color.White.copy(alpha = 0.045f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 0.7f
                )
                y += lineStep
            }

            // Micro prism glints
            drawSparkleConstellation(
                count = 20,
                seed = trackSeed + 17,
                rotX = rotX,
                rotY = rotY,
                animTime = animTime,
                intensity = 0.55f + beatBoost * 0.45f,
                goldTint = false
            )
        }

        HoloFoilFinish.STARLIGHT_GLITTER -> {
            // Pearlescent lilac-cyan holographic mist
            val cx = w * (0.5f + normX * 0.38f)
            val cy = h * (0.45f + normY * 0.35f)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFFFFF).copy(alpha = 0.28f + beatBoost * 0.14f),
                        Color(0xFFD5A6FF).copy(alpha = 0.22f),
                        Color(0xFF6EE7FF).copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = max(w, h) * 0.78f
                ),
                blendMode = BlendMode.Screen
            )

            // Dense micro-glitter dust field
            for (i in 0 until 78) {
                val px = deterministicHash(trackSeed + i * 13) * w
                val py = deterministicHash(trackSeed + i * 29 + 7) * h
                val phase = deterministicHash(trackSeed + i * 41) * 6.283f
                val angleFactor = sin(phase + normX * 5.2f + normY * 4.1f + animTime * 2.2f)
                if (angleFactor > 0.28f) {
                    val alpha = ((angleFactor - 0.28f) / 0.72f) * (0.72f + treble * 0.28f)
                    val radius = (1.1f + deterministicHash(i * 19) * 1.9f).dp.toPx()
                    val hue = ((i * 37f + rotY * 6f) % 360f + 360f) % 360f
                    drawCircle(
                        color = Color.hsv(hue, 0.35f, 1f).copy(alpha = alpha.coerceIn(0f, 1f)),
                        radius = radius,
                        center = Offset(px, py),
                        blendMode = BlendMode.Screen
                    )
                }
            }

            // Prominent 4-point starlight sparkles
            drawSparkleConstellation(
                count = 28,
                seed = trackSeed + 91,
                rotX = rotX,
                rotY = rotY,
                animTime = animTime * 1.35f,
                intensity = 0.85f + treble * 0.15f,
                goldTint = false
            )
        }

        HoloFoilFinish.CRACKED_ICE -> {
            // Faceted polygonal ice shards with independent specular normals
            val cols = 5
            val rows = 7
            val cellW = w / cols
            val cellH = h / rows
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val idx = r * cols + c
                    val jx = (deterministicHash(trackSeed + idx * 17) - 0.5f) * cellW * 0.42f
                    val jy = (deterministicHash(trackSeed + idx * 31) - 0.5f) * cellH * 0.42f
                    val x0 = c * cellW
                    val y0 = r * cellH
                    val x1 = x0 + cellW
                    val y1 = y0 + cellH
                    val mx = x0 + cellW * 0.5f + jx
                    val my = y0 + cellH * 0.5f + jy

                    val normalX = deterministicHash(trackSeed + idx * 53) * 2f - 1f
                    val normalY = deterministicHash(trackSeed + idx * 67) * 2f - 1f
                    val dot = (normalX * normX + normalY * normY + sin(animTime + idx) * 0.2f)
                    val spec = ((dot + 0.55f) * 0.65f).coerceIn(0f, 1f)

                    val facetHue = ((185f + idx * 23f + normX * 95f) % 360f + 360f) % 360f
                    val shardColorA = Color.hsv(facetHue, 0.45f, 1f)
                        .copy(alpha = (spec * (0.28f + beatBoost * 0.18f)).coerceIn(0.02f, 0.45f))
                    val shardColorB = Color.hsv((facetHue + 42f) % 360f, 0.35f, 1f)
                        .copy(alpha = ((1f - spec) * (0.22f + beatBoost * 0.14f)).coerceIn(0.02f, 0.36f))

                    val triA = Path().apply {
                        moveTo(x0, y0)
                        lineTo(x1, y0)
                        lineTo(mx, my)
                        close()
                    }
                    val triB = Path().apply {
                        moveTo(x1, y0)
                        lineTo(x1, y1)
                        lineTo(mx, my)
                        close()
                    }
                    val triC = Path().apply {
                        moveTo(x0, y0)
                        lineTo(mx, my)
                        lineTo(x0, y1)
                        close()
                    }
                    drawPath(triA, color = shardColorA, blendMode = BlendMode.Screen)
                    drawPath(triB, color = shardColorB, blendMode = BlendMode.Screen)
                    drawPath(triC, color = shardColorA.copy(alpha = shardColorA.alpha * 0.65f), blendMode = BlendMode.Screen)

                    // Crisp crystalline facet edge lines
                    drawLine(
                        color = Color.White.copy(alpha = 0.14f + spec * 0.24f),
                        start = Offset(x0, y0),
                        end = Offset(mx, my),
                        strokeWidth = 0.85f
                    )
                    drawLine(
                        color = Color(0xFFB3EEFF).copy(alpha = 0.12f + spec * 0.20f),
                        start = Offset(x1, y0),
                        end = Offset(mx, my),
                        strokeWidth = 0.85f
                    )
                }
            }
            drawSparkleConstellation(
                count = 14,
                seed = trackSeed + 503,
                rotX = rotX,
                rotY = rotY,
                animTime = animTime,
                intensity = 0.7f,
                goldTint = false
            )
        }

        HoloFoilFinish.GOLD_FOIL -> {
            // Brushed 24K gold metallic sweep
            val shift = sweepOffset * w * 0.95f
            drawRect(
                brush = Brush.linearGradient(
                    0.00f to Color(0xFF8C5B12).copy(alpha = 0.16f),
                    0.28f to Color(0xFFFFD86E).copy(alpha = 0.26f + beatBoost * 0.14f),
                    0.46f to Color(0xFFFFF6C7).copy(alpha = 0.36f + beatBoost * 0.16f),
                    0.62f to Color(0xFFD99A2E).copy(alpha = 0.24f),
                    0.85f to Color(0xFFFFE38E).copy(alpha = 0.18f),
                    1.00f to Color.Transparent,
                    start = Offset(-w * 0.3f + shift, 0f),
                    end = Offset(w * 0.95f + shift, h)
                ),
                blendMode = BlendMode.Screen
            )

            // Brushed metallic diagonal grain lines
            val step = 5.5.dp.toPx()
            var d = -h
            while (d < w + h) {
                drawLine(
                    color = Color(0xFFFFE9A6).copy(alpha = 0.06f),
                    start = Offset(d, 0f),
                    end = Offset(d + h * 0.45f, h),
                    strokeWidth = 0.75f
                )
                d += step
            }

            // Embossed gold filigree inner corner brackets
            val pad = 12.dp.toPx()
            val arm = 22.dp.toPx()
            val goldStroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Butt)
            val goldColor = Color(0xFFFFE599).copy(alpha = 0.78f)
            // Bottom-right decorative corner bracket
            drawLine(goldColor, Offset(w - pad - arm, h - pad), Offset(w - pad, h - pad), goldStroke.width)
            drawLine(goldColor, Offset(w - pad, h - pad - arm), Offset(w - pad, h - pad), goldStroke.width)

            drawSparkleConstellation(
                count = 18,
                seed = trackSeed + 777,
                rotX = rotX,
                rotY = rotY,
                animTime = animTime,
                intensity = 0.75f + beatBoost * 0.25f,
                goldTint = true
            )
        }
    }
}

private fun DrawScope.drawSparkleConstellation(
    count: Int,
    seed: Int,
    rotX: Float,
    rotY: Float,
    animTime: Float,
    intensity: Float,
    goldTint: Boolean
) {
    val w = size.width
    val h = size.height
    for (i in 0 until count) {
        val sx = (0.07f + deterministicHash(seed + i * 23) * 0.86f) * w
        val sy = (0.07f + deterministicHash(seed + i * 37 + 5) * 0.80f) * h
        val phase = deterministicHash(seed + i * 59) * 6.283f
        val pulse = sin(phase + animTime * 2.4f + rotY * 0.19f + rotX * 0.14f)
        if (pulse > 0.32f) {
            val strength = ((pulse - 0.32f) / 0.68f * intensity).coerceIn(0f, 1f)
            val arm = (4.5f + deterministicHash(seed + i * 11) * 7.5f).dp.toPx() * (0.65f + strength * 0.55f)
            val color = if (goldTint) {
                Color(0xFFFFF2B8).copy(alpha = strength)
            } else {
                Color.White.copy(alpha = strength)
            }
            // 4-point star glint
            drawLine(color, Offset(sx - arm, sy), Offset(sx + arm, sy), strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)
            drawLine(color, Offset(sx, sy - arm), Offset(sx, sy + arm), strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(
                color = color.copy(alpha = strength * 0.5f),
                radius = arm * 0.36f,
                center = Offset(sx, sy),
                blendMode = BlendMode.Screen
            )
        }
    }
}

@Composable
private fun HoloPhotocardBackFace(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    finish: HoloFoilFinish,
    rotX: Float,
    rotY: Float,
    animTime: Float,
    seedColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val foilColor = when (finish) {
        HoloFoilFinish.GOLD_FOIL -> Color(0xFFF6CB65)
        HoloFoilFinish.CRACKED_ICE -> Color(0xFF9BE7FF)
        HoloFoilFinish.STARLIGHT_GLITTER -> Color(0xFFE0B8FF)
        HoloFoilFinish.PRISM_RAINBOW -> Color(0xFF7BF5E2)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF12141E),
                        Color(0xFF0D0F18),
                        Color(0xFF151826)
                    )
                )
            )
            .border(1.8.dp, foilColor.copy(alpha = 0.72f), RoundedCornerShape(12.dp))
    ) {
        // Security guilloche micro-wave background + metallic shimmer
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Concentric archival security guilloche waves
            val waveCount = 10
            for (k in 0 until waveCount) {
                val p = Path()
                val baseY = h * (0.12f + k * 0.085f)
                val steps = 36
                for (s in 0..steps) {
                    val t = s.toFloat() / steps
                    val x = t * w
                    val y = baseY + sin(t * PI.toFloat() * 4f + k * 0.7f) * 6.dp.toPx()
                    if (s == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                drawPath(
                    path = p,
                    color = foilColor.copy(alpha = 0.065f),
                    style = Stroke(width = 0.9.dp.toPx())
                )
            }

            // Subtle foil reflection sweep on card back
            val shift = (rotY / 24f) * w * 0.8f
            drawRect(
                brush = Brush.linearGradient(
                    0.0f to Color.Transparent,
                    0.44f to foilColor.copy(alpha = 0.14f),
                    0.52f to Color.White.copy(alpha = 0.18f),
                    0.60f to foilColor.copy(alpha = 0.10f),
                    1.0f to Color.Transparent,
                    start = Offset(-w * 0.3f + shift, 0f),
                    end = Offset(w * 0.9f + shift, h)
                ),
                blendMode = BlendMode.Screen
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header row: Archival Edition + Serial Number
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "BOUNZE! STUDIO ARCHIVE",
                        color = foilColor,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 8.5.sp,
                        letterSpacing = 1.1.sp
                    )
                    Text(
                        text = "CERTIFIED PHONOGRAPHIC CARD",
                        color = Color(0xFF93A1B8),
                        fontFamily = tokens.monoFont,
                        fontSize = 7.sp,
                        letterSpacing = 0.6.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(foilColor.copy(alpha = 0.15f))
                        .border(0.8.dp, foilColor.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = formatCollectorSerial(track),
                        color = Color.White,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 7.5.sp
                    )
                }
            }

            // Stylized Calligraphic Artist Signature Wave Box
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0A0C12))
                    .border(0.9.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "ARTIST AUTOGRAPH IMPRINT",
                    color = Color(0xFF7F8DA6),
                    fontFamily = tokens.monoFont,
                    fontSize = 7.sp,
                    letterSpacing = 1.0.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    drawCalligraphicSignature(
                        artist = track.artist,
                        strokeColor = foilColor,
                        sheenOffset = (rotY / 24f) + sin(animTime) * 0.25f,
                        energy = telemetry.overallEnergy
                    )
                }
                Text(
                    text = "— ${track.artist}",
                    color = Color(0xFFD6DFEE),
                    fontFamily = tokens.bodyFont,
                    fontStyle = FontStyle.Italic,
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.End),
                    softWrap = false,
                )
            }

            // Archival Metadata Dossier Grid
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.04f))
                    .border(0.8.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ArchivalSpecRow("TITLE", track.title, tokens.monoFont)
                ArchivalSpecRow("ALBUM", track.album.ifBlank { "STUDIO SINGLE" }, tokens.monoFont)
                ArchivalSpecRow(
                    "SIGNAL",
                    "${track.codec.uppercase(Locale.US)} • ${track.bitDepth}b / ${track.sampleRateHz / 1000}kHz",
                    tokens.monoFont
                )
                ArchivalSpecRow(
                    "TEMPO",
                    "${if (track.bpm > 0) "${track.bpm} BPM" else "FREE"} • ${track.musicalKey.ifBlank { "KEY N/A" }} • ${formatCollectibleDuration(track.durationMs)}",
                    tokens.monoFont
                )
            }

            // Bottom Authentic Vector Barcode & Catalog Code
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                ) {
                    drawCollectorBarcode(
                        seed = track.id.hashCode() xor track.title.hashCode(),
                        barColor = Color(0xFFE8EEF8)
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                val catalogId = track.isrc.ifBlank {
                    "BZ-${track.year}-${abs(track.id.hashCode() % 899999 + 100000)}"
                }
                Text(
                    text = catalogId.uppercase(Locale.US),
                    color = Color(0xFF9AA8BE),
                    fontFamily = tokens.monoFont,
                    fontSize = 8.sp,
                    letterSpacing = 2.0.sp
                )
            }
        }
    }
}

@Composable
private fun ArchivalSpecRow(
    label: String,
    value: String,
    monoFont: androidx.compose.ui.text.font.FontFamily
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = Color(0xFF7D8CA6),
            fontFamily = monoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 7.5.sp,
            letterSpacing = 0.8.sp
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            color = Color(0xFFEDF2FA),
            fontFamily = monoFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 8.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
            softWrap = false,
        )
    }
}

private fun DrawScope.drawCalligraphicSignature(
    artist: String,
    strokeColor: Color,
    sheenOffset: Float,
    energy: Float
) {
    val w = size.width
    val h = size.height
    val seed = artist.hashCode()
    val sigPath = Path()
    val segments = 9
    val startX = w * 0.08f
    val endX = w * 0.90f
    val span = endX - startX

    sigPath.moveTo(startX, h * 0.65f)
    for (i in 0 until segments) {
        val t0 = i.toFloat() / segments
        val t1 = (i + 1).toFloat() / segments
        val c1x = startX + (t0 + 0.03f + deterministicHash(seed + i * 19) * 0.06f) * span
        val c1y = h * (0.10f + deterministicHash(seed + i * 31) * 0.82f)
        val c2x = startX + (t0 + 0.06f + deterministicHash(seed + i * 43) * 0.07f) * span
        val c2y = h * (0.12f + deterministicHash(seed + i * 59) * 0.78f)
        val ex = startX + t1 * span
        val ey = h * (0.28f + deterministicHash(seed + i * 71) * 0.46f)
        sigPath.cubicTo(c1x, c1y, c2x, c2y, ex, ey)
    }

    // Flourish underline stroke
    val flourish = Path().apply {
        moveTo(w * 0.14f, h * 0.84f)
        quadraticTo(w * 0.50f, h * (0.68f - energy * 0.08f), w * 0.88f, h * 0.78f)
    }

    val brush = Brush.linearGradient(
        colors = listOf(
            strokeColor.copy(alpha = 0.72f),
            Color.White,
            strokeColor.copy(alpha = 0.88f)
        ),
        start = Offset(w * (0.1f + sheenOffset * 0.4f), 0f),
        end = Offset(w * (0.9f + sheenOffset * 0.4f), h)
    )

    // Soft foil glow behind signature
    drawPath(
        path = sigPath,
        color = strokeColor.copy(alpha = 0.25f),
        style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = sigPath,
        brush = brush,
        style = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = flourish,
        brush = brush,
        style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawCollectorBarcode(seed: Int, barColor: Color) {
    val w = size.width
    val h = size.height
    val modules = 54
    val unitW = w / modules
    for (i in 0 until modules) {
        val isGuard = (i in 0..2) || (i in (modules - 3) until modules) || (i == modules / 2)
        val drawBar = if (isGuard) {
            i % 2 == 0
        } else {
            deterministicHash(seed + i * 17) > 0.44f
        }
        if (drawBar) {
            val barH = if (isGuard) h else h * 0.86f
            val thick = if (!isGuard && deterministicHash(seed + i * 29) > 0.72f) unitW * 1.15f else unitW * 0.72f
            drawRect(
                color = barColor,
                topLeft = Offset(i * unitW, 0f),
                size = Size(thick, barH)
            )
        }
    }
}

// =================================================================================================
// 2. INSTANT POLAROID SX-70 / 600 FILM STAGE (CHEMICAL DEVELOPMENT + ARCHIVAL BACK)
// =================================================================================================

private enum class PolaroidFilmStock(
    val label: String,
    val frameBg: Color,
    val frameBorder: Color,
    val inkColor: Color,
    val subInkColor: Color,
    val isMetallic: Boolean = false,
    val isDuochrome: Boolean = false
) {
    SX70_CREAM(
        label = "SX-70 CREAM",
        frameBg = Color(0xFFF4EFE4),
        frameBorder = Color(0xFFDDD4C2),
        inkColor = Color(0xFF1D1E24),
        subInkColor = Color(0xFF5D5950)
    ),
    BLACK_FRAME(
        label = "BLACK FRAME",
        frameBg = Color(0xFF17181D),
        frameBorder = Color(0xFF2E313B),
        inkColor = Color(0xFFF1F3F8),
        subInkColor = Color(0xFF9BA4B5)
    ),
    DUOCHROME(
        label = "DUOCHROME",
        frameBg = Color(0xFFEBE7DD),
        frameBorder = Color(0xFFCFC8B8),
        inkColor = Color(0xFF1F2B34),
        subInkColor = Color(0xFF5A6873),
        isDuochrome = true
    ),
    METALLIC(
        label = "METALLIC",
        frameBg = Color(0xFFCBB48A),
        frameBorder = Color(0xFF9E8458),
        inkColor = Color(0xFF19150F),
        subInkColor = Color(0xFF473A26),
        isMetallic = true
    )
}

@Composable
fun BounzeStudioPolaroidFilmStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current.density
    val scope = rememberCoroutineScope()

    val seedColor = remember(track.artSeedColorHex) {
        parseCollectibleHex(track.artSeedColorHex, Color(0xFF7B8FA6))
    }
    val accentColor = remember(track.artAccentColorHex) {
        parseCollectibleHex(track.artAccentColorHex, Color(0xFFD99562))
    }

    var selectedStock by remember { mutableStateOf(PolaroidFilmStock.SX70_CREAM) }
    var isFlipped by remember(track.id) { mutableStateOf(false) }

    // Chemical instant film development progress (0f = fresh milky opacifier, 1f = fully developed)
    val developProgress = remember { Animatable(0f) }
    var redevTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(track.id, redevTrigger) {
        developProgress.snapTo(0f)
        developProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2850)
        )
    }

    // Subtle 3D drag tilt state
    var dragRotX by remember { mutableFloatStateOf(0f) }
    var dragRotY by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val smoothRotX by animateFloatAsState(
        targetValue = dragRotX.coerceIn(-18f, 18f),
        animationSpec = spring(
            dampingRatio = if (isDragging) 0.9f else Spring.DampingRatioMediumBouncy,
            stiffness = if (isDragging) 850f else Spring.StiffnessLow
        ),
        label = "polaroidRotX"
    )
    val smoothRotY by animateFloatAsState(
        targetValue = dragRotY.coerceIn(-20f, 20f),
        animationSpec = spring(
            dampingRatio = if (isDragging) 0.9f else Spring.DampingRatioMediumBouncy,
            stiffness = if (isDragging) 850f else Spring.StiffnessLow
        ),
        label = "polaroidRotY"
    )
    val flipRotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 210f),
        label = "polaroidFlip"
    )
    val showingBack = flipRotation > 90f
    val devValue = developProgress.value

    // Warm architectural studio mat container
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF2B2723),
                        Color(0xFF211E1B),
                        Color(0xFF1A1715)
                    )
                )
            )
            .border(1.dp, Color(0xFF474038), RoundedCornerShape(22.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Studio mat top header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (devValue < 0.99f) Color(0xFFFFA53B)
                            else if (isPlaying) Color(0xFF5CE08A)
                            else Color(0xFF8C857B)
                        )
                )
                Text(
                    text = if (devValue < 0.99f) {
                        "DEVELOPING ${(devValue * 100).toInt()}%"
                    } else {
                        "SX-70 INTEGRAL • ${selectedStock.label}"
                    },
                    color = Color(0xFFE7DFD3),
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp,
                    letterSpacing = 0.8.sp
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                // Re-develop chemical bloom button
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFF342F2A))
                        .border(1.dp, Color(0xFF5A5147), RoundedCornerShape(999.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (isFlipped) isFlipped = false
                            redevTrigger++
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Re-develop film",
                            tint = Color(0xFFE8DFD2),
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "DEV",
                            color = Color(0xFFE8DFD2),
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp
                        )
                    }
                }

                // Flip Polaroid button
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFF342F2A))
                        .border(1.dp, Color(0xFF5A5147), RoundedCornerShape(999.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            isFlipped = !isFlipped
                        }
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FlipCameraAndroid,
                            contentDescription = "Flip Polaroid",
                            tint = Color(0xFFE8DFD2),
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (isFlipped) "PRINT" else "BACK",
                            color = Color(0xFFE8DFD2),
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Architectural Studio Cutting Mat Surface + Resting Polaroid Print
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(354.dp),
            contentAlignment = Alignment.Center
        ) {
            // Subtle architectural studio cutting mat grid lines & drafting ticks behind the print
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 22.dp.toPx()
                val gridColor = Color(0xFFE8DCC9).copy(alpha = 0.055f)
                var x = 0f
                while (x <= size.width) {
                    drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 0.8f)
                    x += step
                }
                var y = 0f
                while (y <= size.height) {
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.8f)
                    y += step
                }
                // Warm overhead studio lamp radial glow
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x28FFE4BA),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.35f, size.height * 0.22f),
                        radius = size.maxDimension * 0.72f
                    )
                )
            }

            val printHeight = min(maxHeight.value - 12f, 336f).dp
            // Classic Polaroid SX-70 / 600 outer aspect ratio is 3.5 : 4.2 (~0.833)
            val printWidth = (printHeight.value * 0.833f).dp
            val restingAngle = if (isFlipped) 1.8f else -2.2f

            // Grounded soft studio contact shadow
            Box(
                modifier = Modifier
                    .width(printWidth)
                    .height(printHeight)
                    .offset(
                        x = (5f - smoothRotY * 0.45f).dp,
                        y = (10f + smoothRotX * 0.4f).dp
                    )
                    .graphicsLayer {
                        rotationZ = restingAngle
                        alpha = 0.56f
                    }
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
            )

            // Interactive 3D Polaroid Sheet
            Box(
                modifier = Modifier
                    .width(printWidth)
                    .height(printHeight)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = {
                                isDragging = true
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            onDragEnd = {
                                isDragging = false
                                dragRotX = 0f
                                dragRotY = 0f
                            },
                            onDragCancel = {
                                isDragging = false
                                dragRotX = 0f
                                dragRotY = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragRotY = (dragRotY + dragAmount.x * 0.20f).coerceIn(-18f, 18f)
                                dragRotX = (dragRotX - dragAmount.y * 0.20f).coerceIn(-16f, 16f)
                            }
                        )
                    }
                    .pointerInput(track.id) {
                        detectTapGestures(
                            onTap = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                isFlipped = !isFlipped
                            },
                            onDoubleTap = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                scope.launch {
                                    isFlipped = false
                                    redevTrigger++
                                }
                            }
                        )
                    }
                    .graphicsLayer {
                        cameraDistance = 15f * density
                        rotationZ = restingAngle
                        rotationX = smoothRotX
                        rotationY = smoothRotY + flipRotation
                    }
            ) {
                if (!showingBack) {
                    PolaroidFrontPrint(
                        track = track,
                        telemetry = telemetry,
                        stock = selectedStock,
                        devProgress = devValue,
                        rotX = smoothRotX,
                        rotY = smoothRotY,
                        seedColor = seedColor,
                        accentColor = accentColor,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { rotationY = 180f }
                    ) {
                        PolaroidArchivalBack(
                            track = track,
                            stock = selectedStock,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Interactive Film Stock Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PolaroidFilmStock.entries.forEach { stock ->
                val isSelected = stock == selectedStock
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (isSelected) Color(0xFFF3EBDC) else Color(0xFF2D2925))
                        .border(
                            width = 1.1.dp,
                            color = if (isSelected) Color(0xFFFFD88F) else Color(0xFF524A42),
                            shape = RoundedCornerShape(999.dp)
                        )
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedStock = stock
                        }
                        .padding(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(stock.frameBg)
                                .border(0.8.dp, Color.Black.copy(alpha = 0.35f), CircleShape)
                        )
                        Text(
                            text = stock.label,
                            color = if (isSelected) Color(0xFF191613) else Color(0xFFE5DDD0),
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 9.5.sp,
                            letterSpacing = 0.4.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "TAP TO FLIP ARCHIVAL BACK • DOUBLE-TAP TO RE-DEVELOP",
            color = Color(0xFFA79C8E),
            fontFamily = tokens.monoFont,
            fontSize = 8.5.sp,
            letterSpacing = 0.9.sp
        )
    }
}

@Composable
private fun PolaroidFrontPrint(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    stock: PolaroidFilmStock,
    devProgress: Float,
    rotX: Float,
    rotY: Float,
    seedColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current

    val frameBackgroundBrush = remember(stock) {
        if (stock.isMetallic) {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFFE4CFA2),
                    Color(0xFFBFA473),
                    Color(0xFFDDC595),
                    Color(0xFFA48858)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    stock.frameBg,
                    stock.frameBg.copy(
                        red = (stock.frameBg.red * 0.97f).coerceIn(0f, 1f),
                        green = (stock.frameBg.green * 0.97f).coerceIn(0f, 1f),
                        blue = (stock.frameBg.blue * 0.96f).coerceIn(0f, 1f)
                    )
                )
            )
        }
    }

    // Duochrome color matrix for vintage cyan-sepia emulsion look
    val duochromeFilter = remember(stock) {
        if (stock.isDuochrome) {
            val sat = ColorMatrix().apply { setToSaturation(0.18f) }
            ColorFilter.colorMatrix(sat)
        } else null
    }

    Box(
        modifier = modifier
            .shadow(10.dp, RoundedCornerShape(4.dp))
            .clip(RoundedCornerShape(4.dp))
            .background(frameBackgroundBrush)
            .border(1.dp, stock.frameBorder, RoundedCornerShape(4.dp))
    ) {
        // Matte cotton paper fiber speckles + chemical pod seam embossing
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val speckleColor = if (stock == PolaroidFilmStock.BLACK_FRAME) {
                Color.White.copy(alpha = 0.045f)
            } else {
                Color(0xFF6B5E4E).copy(alpha = 0.085f)
            }
            for (i in 0 until 95) {
                val px = deterministicHash(track.id.hashCode() + i * 19) * w
                val py = deterministicHash(track.id.hashCode() + i * 37 + 11) * h
                val r = (0.5f + deterministicHash(i * 13) * 0.9f).dp.toPx()
                drawCircle(color = speckleColor, radius = r, center = Offset(px, py))
            }

            if (stock.isMetallic) {
                // Fine metallic horizontal brushed grain
                var y = 0f
                val step = 3.dp.toPx()
                while (y < h) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.07f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 0.6f
                    )
                    y += step
                }
            }

            // Subtle bottom chemical trap strip seam
            val seamY = h - 7.dp.toPx()
            drawLine(
                color = Color.Black.copy(alpha = 0.07f),
                start = Offset(8.dp.toPx(), seamY),
                end = Offset(w - 8.dp.toPx(), seamY),
                strokeWidth = 0.8.dp.toPx()
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 13.dp, end = 13.dp, top = 14.dp, bottom = 10.dp)
        ) {
            // 1:1 Integral Emulsion Window (recessed image well)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFF1A2226))
                    .border(1.dp, Color.Black.copy(alpha = 0.28f), RoundedCornerShape(2.dp))
            ) {
                // Underlying Album Photograph
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            // Chemical emergence curve: image blooms into full contrast
                            alpha = ((devProgress - 0.12f) / 0.88f).coerceIn(0f, 1f)
                        }
                ) {
                    if (!track.artUri.isNullOrBlank()) {
                        AsyncImage(
                            model = track.artUri,
                            contentDescription = track.title,
                            contentScale = ContentScale.Crop,
                            colorFilter = duochromeFilter,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(seedColor, accentColor, Color(0xFF232732))
                                    )
                                )
                        )
                    }
                }

                // Chemical Development Opacifier + Duochrome Tint + Glossy Emulsion Sheen Canvas
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Stage 1-2: Milky teal-slate Polaroid opacifier clearing from center outward
                    if (devProgress < 0.995f) {
                        val fogAlpha = (1f - devProgress).coerceIn(0f, 1f)
                        val tealCast = Color(0xFF6B8587).copy(alpha = fogAlpha * 0.88f)
                        val milkyCream = Color(0xFFC5CFCB).copy(alpha = (fogAlpha * fogAlpha) * 0.92f)
                        drawRect(color = tealCast)
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    milkyCream
                                ),
                                center = Offset(w * 0.5f, h * 0.5f),
                                radius = w * (0.28f + devProgress * 0.72f)
                            )
                        )
                    }

                    // Duochrome warm amber-slate emulsion wash
                    if (stock.isDuochrome) {
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color(0x40E2A857),
                                    Color(0x32335C6E)
                                )
                            ),
                            blendMode = BlendMode.Overlay
                        )
                    }

                    // Classic analog film edge vignette + subtle warm emulsion cast
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.28f)
                            ),
                            center = Offset(w * 0.5f, h * 0.5f),
                            radius = w * 0.78f
                        )
                    )

                    // Glossy diagonal instant film reflection sheen responding to tilt & audio energy
                    val shift = (rotY / 18f) * w * 0.55f + (rotX / 16f) * h * 0.25f
                    val glossAlpha = (0.19f + telemetry.overallEnergy * 0.08f).coerceIn(0.16f, 0.30f)
                    drawRect(
                        brush = Brush.linearGradient(
                            0.00f to Color.Transparent,
                            0.30f to Color.Transparent,
                            0.44f to Color.White.copy(alpha = glossAlpha * 0.65f),
                            0.49f to Color.White.copy(alpha = glossAlpha),
                            0.55f to Color.White.copy(alpha = glossAlpha * 0.35f),
                            0.68f to Color.Transparent,
                            1.00f to Color.Transparent,
                            start = Offset(-w * 0.2f + shift, 0f),
                            end = Offset(w * 0.85f + shift, h)
                        )
                    )

                    // Recessed inner border shadow (top & left edge)
                    drawLine(
                        color = Color.Black.copy(alpha = 0.38f),
                        start = Offset(0f, 0.5f),
                        end = Offset(w, 0.5f),
                        strokeWidth = 2.dp.toPx()
                    )
                    drawLine(
                        color = Color.Black.copy(alpha = 0.28f),
                        start = Offset(0.5f, 0f),
                        end = Offset(0.5f, h),
                        strokeWidth = 1.6.dp.toPx()
                    )
                }

                // Retro Quartz Date Stamp in lower-right corner of the photo emulsion
                val dateStamp = remember(track.year, track.releaseDate) {
                    if (track.releaseDate.length >= 10) {
                        val parts = track.releaseDate.take(10).split("-", "/")
                        if (parts.size == 3) "'${parts[0].takeLast(2)} ${parts[1]} ${parts[2]}"
                        else "'${track.year % 100} 04 26"
                    } else {
                        String.format(Locale.US, "'%02d %02d %02d", track.year % 100, (track.trackNumber.coerceIn(1, 12)), 18)
                    }
                }
                Text(
                    text = dateStamp,
                    color = Color(0xFFFF7A2E).copy(alpha = (devProgress * 0.90f).coerceIn(0f, 0.90f)),
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 1.2.sp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(horizontal = 7.dp, vertical = 5.dp)
                )
            }

            // Classic Wide Polaroid Chin — Handwritten Ink Caption + Exposure Pulse
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 10.dp, start = 3.dp, end = 3.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = track.title,
                        color = stock.inkColor,
                        fontFamily = tokens.bodyFont,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        letterSpacing = 0.2.sp,
                        softWrap = false,
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = "${track.artist}  —  ${track.album.ifBlank { "Studio Tape" }}",
                        color = stock.subInkColor,
                        fontFamily = tokens.bodyFont,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }

                // Bottom micro ink note + audio exposure indicator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${track.bpm} BPM • ${track.codec.uppercase(Locale.US)} ${track.sampleRateHz / 1000}kHz",
                        color = stock.subInkColor.copy(alpha = 0.85f),
                        fontFamily = tokens.monoFont,
                        fontSize = 8.sp,
                        letterSpacing = 0.6.sp
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        val pulseAlpha = (0.35f + telemetry.beatPulse * 0.65f).coerceIn(0.35f, 1f)
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE0573B).copy(alpha = pulseAlpha))
                        )
                        Text(
                            text = formatCollectibleDuration(track.durationMs),
                            color = stock.subInkColor,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PolaroidArchivalBack(
    track: TrackEntity,
    stock: PolaroidFilmStock,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current

    Box(
        modifier = modifier
            .shadow(10.dp, RoundedCornerShape(4.dp))
            .clip(RoundedCornerShape(4.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF282A2E),
                        Color(0xFF202226),
                        Color(0xFF191B1E)
                    )
                )
            )
            .border(1.dp, Color(0xFF42464E), RoundedCornerShape(4.dp))
    ) {
        // Authentic Polaroid Back Markings: 3 chemical reagent pod bumps + foil contact strips
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Subtle matte cardstock noise speckles
            for (i in 0 until 60) {
                val px = deterministicHash(i * 43 + 9) * w
                val py = deterministicHash(i * 61 + 3) * h
                drawCircle(
                    color = Color.White.copy(alpha = 0.03f),
                    radius = 0.9.dp.toPx(),
                    center = Offset(px, py)
                )
            }

            // Top silver metallic foil test contact pads
            val padY = 10.dp.toPx()
            drawRoundRect(
                color = Color(0xFF9EA5B0).copy(alpha = 0.45f),
                topLeft = Offset(14.dp.toPx(), padY),
                size = Size(24.dp.toPx(), 7.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
            drawRoundRect(
                color = Color(0xFF9EA5B0).copy(alpha = 0.45f),
                topLeft = Offset(w - 38.dp.toPx(), padY),
                size = Size(24.dp.toPx(), 7.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )

            // Iconic 3-pocket chemical reagent pod emboss at the bottom of the back sheet
            val podTop = h - 38.dp.toPx()
            val podHeight = 24.dp.toPx()
            val podGap = 8.dp.toPx()
            val podMargin = 16.dp.toPx()
            val podWidth = (w - podMargin * 2 - podGap * 2) / 3f
            for (p in 0 until 3) {
                val left = podMargin + p * (podWidth + podGap)
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF343840),
                            Color(0xFF23262C),
                            Color(0xFF15171A)
                        ),
                        startY = podTop,
                        endY = podTop + podHeight
                    ),
                    topLeft = Offset(left, podTop),
                    size = Size(podWidth, podHeight),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.09f),
                    topLeft = Offset(left, podTop),
                    size = Size(podWidth, podHeight),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    style = Stroke(width = 0.9.dp.toPx())
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 16.dp, top = 26.dp, bottom = 46.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Stenciled Film Batch Header
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "BOUNZE INSTANT INTEGRAL FILM",
                    color = Color(0xFFB8BFC9),
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.5.sp,
                    letterSpacing = 1.4.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "STOCK: ${stock.label}  •  ISO 640  •  DO NOT BEND",
                    color = Color(0xFF7A818D),
                    fontFamily = tokens.monoFont,
                    fontSize = 7.sp,
                    letterSpacing = 0.9.sp
                )
            }

            // Handwritten-style taped archival liner note slip
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFFF3ECE0))
                    .border(0.8.dp, Color(0xFFD5CAB7), RoundedCornerShape(4.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ARCHIVAL SESSION NOTE",
                        color = Color(0xFF7B6F5E),
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 7.5.sp,
                        letterSpacing = 1.0.sp
                    )
                    Text(
                        text = formatCatalogNo(track),
                        color = Color(0xFFC24A34),
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 8.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color(0xFFDAD0BF))
                )

                Text(
                    text = "\"${track.title}\"",
                    color = Color(0xFF1C1A17),
                    fontFamily = tokens.bodyFont,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Recorded by ${track.artist} for ${track.album.ifBlank { "Studio Archive" }} (${track.year}).",
                    color = Color(0xFF474138),
                    fontFamily = tokens.bodyFont,
                    fontStyle = FontStyle.Italic,
                    fontSize = 10.5.sp,
                    lineHeight = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    PolaroidSpecChip("CODEC", track.codec.uppercase(Locale.US), tokens.monoFont)
                    PolaroidSpecChip("RATE", "${track.sampleRateHz / 1000}kHz/${track.bitDepth}b", tokens.monoFont)
                    PolaroidSpecChip("TEMPO", "${track.bpm} BPM", tokens.monoFont)
                }
            }

            // Bottom batch number stencil
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "BATCH ${abs(track.id.hashCode() % 8999 + 1000)}-${track.year}",
                    color = Color(0xFF767D88),
                    fontFamily = tokens.monoFont,
                    fontSize = 7.5.sp,
                    letterSpacing = 1.1.sp
                )
                Text(
                    text = "KEY ${track.musicalKey.ifBlank { "—"}} • ${formatCollectibleDuration(track.durationMs)}",
                    color = Color(0xFF9EA6B3),
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 7.5.sp
                )
            }
        }
    }
}

@Composable
private fun PolaroidSpecChip(
    label: String,
    value: String,
    monoFont: androidx.compose.ui.text.font.FontFamily
) {
    Column {
        Text(
            text = label,
            color = Color(0xFF8C7F6C),
            fontFamily = monoFont,
            fontSize = 6.5.sp,
            letterSpacing = 0.8.sp
        )
        Text(
            text = value,
            color = Color(0xFF1F1D19),
            fontFamily = monoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 8.5.sp
        )
    }
}
