/*
 * Photorealistic machined hardware deck renderers for BOUNZE!.
 * Licensed under the GNU General Public License v3.0 (see LICENSE and NOTICE).
 */
package com.example.orng.ui.studio

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.data.TrackEntity
import com.example.ui.theme.LocalOrngTokens
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// =================================================================================================
// SHARED INDUSTRIAL HARDWARE RENDERING PRIMITIVES
// Engraved BOUNZE! Chassis Badges, Anisotropic Metallic Sweeps, Glass Reflections & Rotary Encoders
// =================================================================================================

/**
 * Recessed machined anodized nameplate strip with genuine 3-pass debossed silkscreen engraving
 * (`BOUNZE // D-50`, `BOUNZE // MZ-R1`, `BOUNZE // KX-90`, `BOUNZE // POD-5G`, `BOUNZE // VU-02`,
 * `BOUNZE // OS-74`), twin stainless micro-rivets, brushed grain, and a recessed status pilot jewel.
 */
@Composable
private fun BounzeEngravedChassisBadge(
    modelCode: String,
    specText: String,
    pilotActive: Boolean,
    pilotColor: Color = Color(0xFFCCFF00),
    lightChassis: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    val modelStyle = remember {
        TextStyle(
            fontFamily = FontFamily.Monospace,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.3.sp,
        )
    }
    val specStyle = remember {
        TextStyle(
            fontFamily = FontFamily.Monospace,
            fontSize = 7.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.7.sp,
        )
    }
    val modelLayout = remember(modelCode, measurer) { measurer.measure(modelCode, modelStyle) }
    val specLayout = remember(specText, measurer) { measurer.measure(specText, specStyle) }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(26.dp),
    ) {
        val w = size.width
        val h = size.height
        val corner = CornerRadius(6.dp.toPx(), 6.dp.toPx())

        // Milled outer pocket recess
        drawRoundRect(
            color = if (lightChassis) Color(0x400F172A) else Color(0xCC06070A),
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = corner,
        )

        val inset = 1.2.dp.toPx()
        val platePos = Offset(inset, inset)
        val plateSize = Size((w - inset * 2f).coerceAtLeast(1f), (h - inset * 2f).coerceAtLeast(1f))
        val plateCorner = CornerRadius(5.dp.toPx(), 5.dp.toPx())

        // Brushed metallic plate fill
        drawRoundRect(
            brush = if (lightChassis) {
                Brush.linearGradient(
                    0.0f to Color(0xFFD6DCE5),
                    0.4f to Color(0xFFC5CDD9),
                    0.8f to Color(0xFFB3BCCB),
                    1.0f to Color(0xFFCFD6E0),
                    start = platePos,
                    end = Offset(w, h),
                )
            } else {
                Brush.linearGradient(
                    0.0f to Color(0xFF282D37),
                    0.35f to Color(0xFF1C2028),
                    0.75f to Color(0xFF14171E),
                    1.0f to Color(0xFF232832),
                    start = platePos,
                    end = Offset(w, h),
                )
            },
            topLeft = platePos,
            size = plateSize,
            cornerRadius = plateCorner,
        )

        // Subtle horizontal brushed-metal micro hairlines
        for (i in 1..4) {
            val ly = platePos.y + plateSize.height * (i / 5f)
            drawLine(
                color = if (lightChassis) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.038f),
                start = Offset(platePos.x + 4.dp.toPx(), ly),
                end = Offset(w - inset - 4.dp.toPx(), ly),
                strokeWidth = 0.7f,
            )
        }

        // Specular chamfered top edge & dark bottom undercut
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = if (lightChassis) 0.55f else 0.22f),
                    Color.Transparent,
                    Color.Black.copy(alpha = if (lightChassis) 0.28f else 0.52f),
                ),
                startY = platePos.y,
                endY = platePos.y + plateSize.height,
            ),
            topLeft = platePos,
            size = plateSize,
            cornerRadius = plateCorner,
            style = Stroke(width = 1.dp.toPx()),
        )

        // Left & right countersunk micro-rivets
        val rivetR = 2.0.dp.toPx()
        val leftRivet = Offset(10.dp.toPx(), h * 0.5f)
        val rightRivet = Offset(w - 10.dp.toPx(), h * 0.5f)
        drawMachinedChassisScrew(leftRivet, rivetR, slotted = true)
        drawMachinedChassisScrew(rightRivet, rivetR, slotted = true)

        // Three-pass debossed laser engraving for modelCode on left flank
        val modelPos = Offset(19.dp.toPx(), (h - modelLayout.size.height) * 0.5f)
        val catchColor = if (lightChassis) Color.White.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.18f)
        val shadowColor = if (lightChassis) Color.Black.copy(alpha = 0.34f) else Color.Black.copy(alpha = 0.80f)
        val coreColor = if (lightChassis) Color(0xFF1E2430).copy(alpha = 0.88f) else Color(0xFFDCE3EE).copy(alpha = 0.90f)

        drawText(modelLayout, catchColor, topLeft = modelPos + Offset(0.7f, 0.9f))
        drawText(modelLayout, shadowColor, topLeft = modelPos - Offset(0.6f, 0.7f))
        drawText(modelLayout, coreColor, topLeft = modelPos)

        // Recessed pilot LED jewel + engraved specText on right flank
        val ledPos = Offset(w - 21.dp.toPx(), h * 0.5f)
        val ledR = 2.4.dp.toPx()
        if (pilotActive) {
            drawCircle(
                Brush.radialGradient(
                    listOf(pilotColor.copy(alpha = 0.52f), Color.Transparent),
                    center = ledPos,
                    radius = ledR * 3.4f,
                ),
                ledR * 3.4f,
                ledPos,
            )
        }
        drawCircle(Color(0xFF090B0E), ledR * 1.3f, ledPos)
        drawCircle(if (pilotActive) pilotColor else Color(0xFF3E4552), ledR, ledPos)
        drawCircle(Color.White.copy(alpha = 0.55f), ledR * 0.32f, ledPos - Offset(ledR * 0.25f, ledR * 0.25f))

        val maxSpecX = ledPos.x - 8.dp.toPx() - specLayout.size.width
        val minSpecX = modelPos.x + modelLayout.size.width + 10.dp.toPx()
        if (maxSpecX >= minSpecX) {
            val specPos = Offset(maxSpecX, (h - specLayout.size.height) * 0.5f)
            drawText(
                specLayout,
                if (lightChassis) Color(0xFF334155).copy(alpha = 0.78f) else Color(0xFF94A3B8).copy(alpha = 0.80f),
                topLeft = specPos,
            )
        }
    }
}

private fun DrawScope.drawMachinedChassisScrew(
    center: Offset,
    radius: Float,
    slotted: Boolean = false,
) {
    drawCircle(Color(0xFF090B0F), radius * 1.32f, center + Offset(0.5f, 0.7f))
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFE8EEF6), Color(0xFF94A0B0), Color(0xFF47505E)),
            center = center - Offset(radius * 0.30f, radius * 0.30f),
            radius = (radius * 1.4f).coerceAtLeast(1f),
        ),
        radius = radius,
        center = center,
    )
    val slot = radius * 0.62f
    drawLine(Color(0xFF181C24), center - Offset(slot, 0f), center + Offset(slot, 0f), strokeWidth = (radius * 0.32f).coerceAtLeast(0.9f), cap = StrokeCap.Round)
    if (!slotted) {
        drawLine(Color(0xFF181C24), center - Offset(0f, slot), center + Offset(0f, slot), strokeWidth = (radius * 0.32f).coerceAtLeast(0.9f), cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawAnisotropicChassisSheen(
    center: Offset,
    radius: Float,
    alpha: Float = 0.14f,
) {
    if (radius <= 1f) return
    drawCircle(
        brush = Brush.sweepGradient(
            0.00f to Color.Transparent,
            0.12f to Color.White.copy(alpha = alpha),
            0.24f to Color.Transparent,
            0.40f to Color.Black.copy(alpha = alpha * 0.8f),
            0.55f to Color.Transparent,
            0.68f to Color.White.copy(alpha = alpha * 0.85f),
            0.82f to Color.Transparent,
            0.94f to Color.Black.copy(alpha = alpha * 0.7f),
            1.00f to Color.Transparent,
            center = center,
        ),
        radius = radius,
        center = center,
    )
}

private fun DrawScope.drawRecessedGlassReflection(
    topLeft: Offset = Offset.Zero,
    boxSize: Size = size,
    cornerRadiusPx: Float = 10.dp.toPx(),
    intensity: Float = 1f,
) {
    val w = boxSize.width
    val h = boxSize.height
    if (w <= 2f || h <= 2f) return
    // Subtle top Fresnel specular glass band
    drawRoundRect(
        brush = Brush.verticalGradient(
            0.00f to Color.White.copy(alpha = 0.16f * intensity),
            0.24f to Color.White.copy(alpha = 0.03f * intensity),
            0.26f to Color.Transparent,
            1.00f to Color.Transparent,
            startY = topLeft.y,
            endY = topLeft.y + h,
        ),
        topLeft = topLeft,
        size = boxSize,
        cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
    )
    // Diagonal studio softbox reflection streak across glass surface
    drawLine(
        brush = Brush.linearGradient(
            listOf(Color.Transparent, Color.White.copy(alpha = 0.14f * intensity), Color.Transparent),
            start = topLeft + Offset(w * 0.08f, h * 0.36f),
            end = topLeft + Offset(w * 0.42f, h * 0.04f),
        ),
        start = topLeft + Offset(w * 0.08f, h * 0.36f),
        end = topLeft + Offset(w * 0.42f, h * 0.04f),
        strokeWidth = (minOf(w, h) * 0.09f).coerceIn(4f, 16f),
        cap = StrokeCap.Round,
    )
    // Recessed inner bevel shadow edge
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent, Color.White.copy(alpha = 0.12f)),
            startY = topLeft.y,
            endY = topLeft.y + h,
        ),
        topLeft = topLeft,
        size = boxSize,
        cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
        style = Stroke(width = 1.4.dp.toPx()),
    )
}

/**
 * Interactive machined aluminum rotary encoder with perimeter knurling, radial detent scale ticks,
 * conical brushed cap, active pointer line, and tactile haptic feedback on each detent step.
 */
@Composable
private fun BounzeTactileDetentKnob(
    label: String,
    valueText: String,
    stepIndex: Int,
    stepCount: Int,
    accentColor: Color = Color(0xFFCCFF00),
    knobSize: Dp = 44.dp,
    onStepChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val safeCount = stepCount.coerceAtLeast(2)
    val fraction = (stepIndex.coerceIn(0, safeCount - 1)).toFloat() / (safeCount - 1).toFloat()
    val animatedAngle by animateFloatAsState(
        targetValue = -135f + fraction * 270f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f),
        label = "knob_angle_$label",
    )
    val latestStep by rememberUpdatedState(stepIndex)
    val latestOnChange by rememberUpdatedState(onStepChange)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier,
    ) {
        Text(
            text = label,
            color = Color(0xFF94A3B8),
            fontFamily = tokens.monoFont,
            fontSize = 7.5.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(knobSize)
                .pointerInput(safeCount) {
                    var accumY = 0f
                    detectDragGestures(
                        onDragStart = { accumY = 0f },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            accumY -= dragAmount.y
                            val threshold = 18.dp.toPx()
                            if (abs(accumY) >= threshold) {
                                val delta = if (accumY > 0f) 1 else -1
                                accumY = 0f
                                val next = (latestStep + delta).coerceIn(0, safeCount - 1)
                                if (next != latestStep) {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    latestOnChange(next)
                                }
                            }
                        },
                    )
                }
                .clickable {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    latestOnChange((latestStep + 1) % safeCount)
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width * 0.5f, size.height * 0.5f)
                val outerR = size.minDimension * 0.48f
                val knobR = outerR * 0.72f

                // Radial physical detent scale ticks around bezel
                for (i in 0 until safeCount) {
                    val deg = -135f + (i.toFloat() / (safeCount - 1)) * 270f - 90f
                    val rad = deg * (PI / 180.0).toFloat()
                    val p1 = Offset(c.x + outerR * 0.80f * cos(rad), c.y + outerR * 0.80f * sin(rad))
                    val p2 = Offset(c.x + outerR * 0.98f * cos(rad), c.y + outerR * 0.98f * sin(rad))
                    val isLit = i <= stepIndex
                    drawLine(
                        color = if (isLit) accentColor else Color(0xFF475569),
                        start = p1,
                        end = p2,
                        strokeWidth = if (i == stepIndex) 2.2f else 1.4f,
                        cap = StrokeCap.Round,
                    )
                }

                // Cast drop shadow under machined encoder barrel
                drawCircle(Color.Black.copy(alpha = 0.52f), knobR * 1.05f, c + Offset(1.5f, 2.5f))

                // Knurled outer grip skirt
                drawCircle(Color(0xFF1A1E28), knobR, c)
                for (k in 0 until 18) {
                    val rad = (k * 20.0 + animatedAngle) * PI / 180.0
                    val k1 = Offset(c.x + (knobR * 0.82f * cos(rad)).toFloat(), c.y + (knobR * 0.82f * sin(rad)).toFloat())
                    val k2 = Offset(c.x + (knobR * 0.98f * cos(rad)).toFloat(), c.y + (knobR * 0.98f * sin(rad)).toFloat())
                    drawLine(Color(0xFF94A3B8).copy(alpha = 0.45f), k1, k2, 1.1f)
                }

                // Anisotropic brushed aluminum top cap
                drawCircle(
                    brush = Brush.sweepGradient(
                        0.0f to Color(0xFF64748B),
                        0.25f to Color(0xFFE2E8F0),
                        0.50f to Color(0xFF475569),
                        0.75f to Color(0xFFCBD5E1),
                        1.0f to Color(0xFF64748B),
                        center = c,
                    ),
                    radius = knobR * 0.78f,
                    center = c,
                )
                drawCircle(Color.White.copy(alpha = 0.25f), knobR * 0.78f, c, style = Stroke(1f))

                // Engraved pointer notch on rotating cap
                val ptrRad = (animatedAngle - 90f) * (PI / 180.0).toFloat()
                val pStart = Offset(c.x + knobR * 0.24f * cos(ptrRad), c.y + knobR * 0.24f * sin(ptrRad))
                val pEnd = Offset(c.x + knobR * 0.72f * cos(ptrRad), c.y + knobR * 0.72f * sin(ptrRad))
                drawLine(accentColor, pStart, pEnd, strokeWidth = 2.4f, cap = StrokeCap.Round)
            }
        }
        Text(
            text = valueText,
            color = accentColor,
            fontFamily = tokens.monoFont,
            fontSize = 8.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// =================================================================================================
// 1. PHOTOREALISTIC OPTICAL CD DISCMAN & DIFFRACTION LASER SLED DECK (BOUNZE // D-50)
// =================================================================================================

@Composable
fun BounzePhotorealCdDiscmanStage(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    reducedMotion: Boolean = false,
    onTogglePlay: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    var discAngle by remember { mutableFloatStateOf(0f) }
    var angularSpeed by remember { mutableFloatStateOf(if (isPlaying) 155f else 0f) }
    var lidOpen by remember { mutableStateOf(false) }
    var bassBoostIdx by remember { mutableIntStateOf(1) }
    val bassModes = remember { listOf("FLAT", "BASS +4", "MEGA +8") }
    val latestPlaying by rememberUpdatedState(isPlaying)

    // Smooth optical spindle motor spin-up & coast-down angular inertia
    LaunchedEffect(isPlaying, reducedMotion) {
        if (reducedMotion) {
            angularSpeed = 0f
            return@LaunchedEffect
        }
        var lastNs = 0L
        while (latestPlaying || angularSpeed > 0.6f) {
            withFrameNanos { now ->
                if (lastNs != 0L) {
                    val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    val target = if (latestPlaying) 158f else 0f
                    val rate = if (latestPlaying) 6.4f else 3.2f
                    angularSpeed += (target - angularSpeed) * (1f - exp(-rate * dt))
                    if (!latestPlaying && angularSpeed < 0.8f) angularSpeed = 0f
                    discAngle = (discAngle + angularSpeed * dt) % 360f
                }
                lastNs = now
            }
        }
    }

    val laserTrackFrac by animateFloatAsState(
        targetValue = 0.28f + progress * 0.64f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 220f),
        label = "cd_laser_sled",
    )
    val espBufferFrac by animateFloatAsState(
        targetValue = if (isPlaying) (0.72f + 0.28f * sin(progress * 18f).let { abs(it) }).coerceIn(0.6f, 1f) else 0.18f,
        animationSpec = tween(420),
        label = "cd_esp_buffer",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF141720))
            .border(2.5.dp, Color(0xFF0E1015), RoundedCornerShape(22.dp)),
    ) {
        BounzeArtworkMeshBackdrop(
            artworkUrl = track?.artUri,
            fallbackSeedColor = Color(0xFF334155),
            trackKey = track?.id ?: "cd",
            reducedMotion = reducedMotion,
            modifier = Modifier.matchParentSize(),
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(13.dp),
        ) {
            // Engraved Machined Chassis Brand Plaque
            BounzeEngravedChassisBadge(
                modelCode = "BOUNZE // D-50",
                specText = "1-BIT DAC \u00B7 ESP-45",
                pilotActive = isPlaying,
                pilotColor = Color(0xFFCCFF00),
            )

            // Brushed Titanium Discman Clamshell Chassis
            BoxWithConstraints(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.06f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF3D4555), Color(0xFF242936), Color(0xFF171A23), Color(0xFF313846)),
                        ),
                    )
                    .border(2.4.dp, Color(0xFF0A0C11), RoundedCornerShape(24.dp))
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onTogglePlay()
                    }
                    .padding(14.dp),
            ) {
                val discSize = minOf(maxWidth, maxHeight) * 0.89f

                // Recessed Matte Optical Well, Anisotropic Lid Sheen, Alignment Notches & Corner Torx Screws
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val wellR = size.minDimension * 0.475f

                    drawAnisotropicChassisSheen(c, size.maxDimension * 0.65f, alpha = 0.11f)

                    val pad = 8.dp.toPx()
                    listOf(
                        Offset(pad, pad),
                        Offset(size.width - pad, pad),
                        Offset(pad, size.height - pad),
                        Offset(size.width - pad, size.height - pad),
                    ).forEach { p ->
                        drawMachinedChassisScrew(p, 3.8.dp.toPx(), slotted = false)
                    }

                    // Precision outer lid radial detent index marks around optical porthole
                    for (t in 0 until 36) {
                        val rad = (t * 10.0) * PI / 180.0
                        val r1 = wellR + 3.dp.toPx()
                        val r2 = wellR + if (t % 3 == 0) 6.dp.toPx() else 4.2.dp.toPx()
                        drawLine(
                            color = Color.White.copy(alpha = if (t % 3 == 0) 0.24f else 0.10f),
                            start = Offset(c.x + (r1 * cos(rad)).toFloat(), c.y + (r1 * sin(rad)).toFloat()),
                            end = Offset(c.x + (r2 * cos(rad)).toFloat(), c.y + (r2 * sin(rad)).toFloat()),
                            strokeWidth = if (t % 3 == 0) 1.3f else 0.9f,
                            cap = StrokeCap.Round,
                        )
                    }

                    // Matte recessed circular disc well + milled chamfer ring
                    drawCircle(Color(0xFF090B10), wellR, c)
                    drawCircle(
                        Brush.linearGradient(
                            listOf(Color(0xFF090B10), Color(0xFF64748B), Color(0xFF1E2430)),
                        ),
                        wellR,
                        c,
                        style = Stroke(2.4.dp.toPx()),
                    )
                }

                // Spinning 120mm Compact Disc with Real Iridescent Diffraction & Artwork Print
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(discSize)
                        .graphicsLayer { rotationZ = discAngle }
                        .clip(CircleShape)
                        .border(1.8.dp, Color(0xFFE2E8F0), CircleShape),
                ) {
                    if (!track?.artUri.isNullOrBlank()) {
                        AsyncImage(
                            model = track?.artUri,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.sweepGradient(
                                        listOf(
                                            Color(0xFFCBD5E1),
                                            Color(0xFF94A3B8),
                                            Color(0xFFF8FAFC),
                                            Color(0xFF64748B),
                                            Color(0xFFCBD5E1),
                                        ),
                                    ),
                                ),
                        )
                    }

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension / 2f

                        // Optical polycarbonate anisotropic rainbow diffraction sheen
                        drawCircle(
                            brush = Brush.sweepGradient(
                                0.00f to Color(0x38FFFFFF),
                                0.14f to Color(0x5838BDF8),
                                0.24f to Color(0x52C084FC),
                                0.34f to Color(0x52F472B6),
                                0.44f to Color(0x4AFDE047),
                                0.54f to Color(0x34FFFFFF),
                                0.68f to Color(0x5234D399),
                                0.80f to Color(0x5060A5FA),
                                0.92f to Color(0x48F472B6),
                                1.00f to Color(0x38FFFFFF),
                                center = c,
                            ),
                            radius = r,
                            center = c,
                        )

                        // Concentric optical pit data tracks & lead-in TOC band
                        for (i in 1..24) {
                            val frac = 0.32f + (i / 24f) * 0.65f
                            drawCircle(
                                color = if (i % 4 == 0) Color.White.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.10f),
                                radius = r * frac,
                                center = c,
                                style = Stroke(0.9f),
                            )
                        }
                        // Inner TOC mirror band + transparent polycarbonate clamping ring + machined spindle
                        drawCircle(Color(0xFFE2E8F0).copy(alpha = 0.80f), r * 0.305f, c, style = Stroke(width = r * 0.056f))
                        drawCircle(Color(0xFF0F172A).copy(alpha = 0.84f), r * 0.24f, c)
                        drawCircle(Color(0xFFCBD5E1), r * 0.22f, c, style = Stroke(width = 2.4f))
                        // 3 stainless spring ball-bearings on center chuck
                        for (b in 0 until 3) {
                            val ang = (b * 120.0) * PI / 180.0
                            val bp = Offset(c.x + (r * 0.135f * cos(ang)).toFloat(), c.y + (r * 0.135f * sin(ang)).toFloat())
                            drawCircle(Color(0xFFF8FAFC), r * 0.032f, bp)
                            drawCircle(Color(0xFF334155), r * 0.012f, bp)
                        }
                        drawCircle(
                            Brush.radialGradient(listOf(Color(0xFFFFFFFF), Color(0xFF64748B)), c - Offset(2f, 2f), (r * 0.11f).coerceAtLeast(1f)),
                            r * 0.095f,
                            c,
                        )
                        drawCircle(Color(0xFF0A0C12), r * 0.042f, c)
                    }
                }

                // Optical Laser Pickup Sled, Focusing Objective Lens & Acrylic Lid Glass Reflection
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val r = size.minDimension * 0.45f
                    val sledY = c.y + r * laserTrackFrac
                    if (lidOpen) {
                        // Dual stainless linear guide rails + worm screw
                        drawLine(Color(0xFFCBD5E1), Offset(c.x - 11f, c.y + r * 0.24f), Offset(c.x - 11f, c.y + r * 0.96f), 2.6f)
                        drawLine(Color(0xFFCBD5E1), Offset(c.x + 11f, c.y + r * 0.24f), Offset(c.x + 11f, c.y + r * 0.96f), 2.6f)
                        drawRoundRect(
                            color = Color(0xFF1A202E),
                            topLeft = Offset(c.x - 17f, sledY - 10f),
                            size = Size(34f, 20f),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        )
                        drawRoundRect(
                            color = Color(0xFF64748B),
                            topLeft = Offset(c.x - 17f, sledY - 10f),
                            size = Size(34f, 20f),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                            style = Stroke(1.2f),
                        )
                        // Optical sapphire focusing objective lens
                        drawCircle(Color(0xFF0EA5E9).copy(alpha = 0.72f), 4.6f, Offset(c.x, sledY))
                    }
                    if (isPlaying || angularSpeed > 8f) {
                        val beamAlpha = (angularSpeed / 158f).coerceIn(0.25f, 1f)
                        drawCircle(
                            Brush.radialGradient(
                                listOf(
                                    Color(0xFFff2e63).copy(alpha = 0.85f * beamAlpha),
                                    Color(0xFFff2e63).copy(alpha = 0.28f * beamAlpha),
                                    Color.Transparent,
                                ),
                                Offset(c.x, sledY),
                                18f,
                            ),
                            18f,
                            Offset(c.x, sledY),
                        )
                        drawCircle(Color(0xFFFFE4E6), 2.8f, Offset(c.x, sledY))
                    }
                    // Hinged acrylic window curved glass reflection streaks
                    drawLine(
                        Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.24f), Color.Transparent)),
                        Offset(size.width * 0.14f, size.height * 0.24f),
                        Offset(size.width * 0.46f, size.height * 0.08f),
                        strokeWidth = 10f,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.12f), Color.Transparent)),
                        Offset(size.width * 0.64f, size.height * 0.90f),
                        Offset(size.width * 0.86f, size.height * 0.74f),
                        strokeWidth = 6f,
                        cap = StrokeCap.Round,
                    )
                }

                // Top-left tactile BASS EQ mechanical switch
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (bassBoostIdx > 0) Color(0xFF1A222E) else Color(0xCC0F121A))
                        .border(
                            1.3.dp,
                            if (bassBoostIdx > 0) Color(0xFFCCFF00) else Color(0xFF64748B),
                            RoundedCornerShape(7.dp),
                        )
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            bassBoostIdx = (bassBoostIdx + 1) % bassModes.size
                        }
                        .padding(horizontal = 7.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = bassModes[bassBoostIdx],
                        color = if (bassBoostIdx > 0) Color(0xFFCCFF00) else Color(0xFFCBD5E1),
                        fontFamily = tokens.monoFont,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Top-right Lid / Laser View inspection switch
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (lidOpen) Color(0xFFCCFF00) else Color(0xCC0F121A))
                        .border(1.4.dp, if (lidOpen) Color(0xFF0A0C10) else Color(0xFF94A3B8), RoundedCornerShape(7.dp))
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            lidOpen = !lidOpen
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = if (lidOpen) "LASER VIEW" else "ESP 45s",
                        color = if (lidOpen) Color(0xFF111114) else Color(0xFFE2E8F0),
                        fontFamily = tokens.monoFont,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Recessed Backlit Dot-Matrix LCD Readout Bar with ESP Buffer Segments & Glass Glare
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0D1A14))
                    .border(2.dp, Color(0xFF090B0E), RoundedCornerShape(10.dp)),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isPlaying) "CD-DA PLAY \u00B7 16-BIT 44.1KHZ" else "CD-DA PAUSED \u00B7 SERVO LOCK",
                                color = Color(0xFF6EE7B7),
                                fontFamily = tokens.monoFont,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = track?.title ?: "Optical Disc Ready",
                                color = Color(0xFFD1FAE5),
                                fontFamily = tokens.displayFont,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                        }
                        Text(
                            text = "${formatTime(positionMs)} / ${formatTime(durationMs)}",
                            color = Color(0xFFCCFF00),
                            fontFamily = tokens.monoFont,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    // Anti-shock ESP buffer bar & optical track index ticks
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "ESP",
                            color = Color(0xFF34D399),
                            fontFamily = tokens.monoFont,
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.weight(1f).height(4.dp),
                        ) {
                            val lit = (espBufferFrac * 14f).roundToInt()
                            for (s in 0 until 14) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(1.dp))
                                        .background(if (s < lit) Color(0xFF34D399) else Color(0xFF1A3327)),
                                )
                            }
                        }
                        Text(
                            text = "${(progress * 100f).roundToInt()}%",
                            color = Color(0xFF6EE7B7),
                            fontFamily = tokens.monoFont,
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawRecessedGlassReflection(cornerRadiusPx = 10.dp.toPx(), intensity = 0.65f)
                }
            }
        }
    }
}

// =================================================================================================
// 2. PHOTOREALISTIC MINIDISC CARTRIDGE & SLIDING STAINLESS SHUTTER DECK (BOUNZE // MZ-R1)
// =================================================================================================

@Composable
fun BounzePhotorealMiniDiscStage(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    reducedMotion: Boolean = false,
    onTogglePlay: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    var discAngle by remember { mutableFloatStateOf(0f) }
    var angularSpeed by remember { mutableFloatStateOf(if (isPlaying) 140f else 0f) }
    var shellTintIndex by remember { mutableIntStateOf(0) }
    var forceShutterOpen by remember { mutableStateOf(false) }
    val latestPlaying by rememberUpdatedState(isPlaying)

    val shellPalettes = remember {
        listOf(
            "SMOKED ICE" to Color(0xFF1F2937),
            "COBALT MD" to Color(0xFF1D4ED8),
            "EMERALD MD" to Color(0xFF047857),
            "AMBER MD" to Color(0xFFB45309),
            "VIOLET MD" to Color(0xFF6D28D9),
        )
    }

    LaunchedEffect(isPlaying, reducedMotion) {
        if (reducedMotion) {
            angularSpeed = 0f
            return@LaunchedEffect
        }
        var lastNs = 0L
        while (latestPlaying || angularSpeed > 0.6f) {
            withFrameNanos { now ->
                if (lastNs != 0L) {
                    val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    val target = if (latestPlaying) 142f else 0f
                    val rate = if (latestPlaying) 7.0f else 3.8f
                    angularSpeed += (target - angularSpeed) * (1f - exp(-rate * dt))
                    if (!latestPlaying && angularSpeed < 0.8f) angularSpeed = 0f
                    discAngle = (discAngle + angularSpeed * dt) % 360f
                }
                lastNs = now
            }
        }
    }

    val shutterOpen = isPlaying || forceShutterOpen
    val shutterSlide by animateFloatAsState(
        targetValue = if (shutterOpen) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 190f),
        label = "md_shutter_slide",
    )
    val (shellLabel, shellBase) = shellPalettes[shellTintIndex]

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF12141B))
            .border(2.5.dp, Color(0xFF0B0D12), RoundedCornerShape(22.dp)),
    ) {
        BounzeArtworkMeshBackdrop(
            artworkUrl = track?.artUri,
            fallbackSeedColor = shellBase,
            trackKey = track?.id ?: "md",
            reducedMotion = reducedMotion,
            modifier = Modifier.matchParentSize(),
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(13.dp),
        ) {
            // Engraved Machined Chassis Brand Plaque
            BounzeEngravedChassisBadge(
                modelCode = "BOUNZE // MZ-R1",
                specText = "ATRAC3 \u00B7 MDLP",
                pilotActive = isPlaying,
                pilotColor = Color(0xFFFF9F43),
            )

            // 68x72mm Translucent Polycarbonate MiniDisc Shell
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .aspectRatio(1.04f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                shellBase.copy(alpha = 0.90f),
                                shellBase.copy(alpha = 0.72f),
                                Color(0xE00E121B),
                            ),
                        ),
                    )
                    .border(2.6.dp, Color(0xFF0A0B0F), RoundedCornerShape(16.dp))
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onTogglePlay()
                    }
                    .padding(12.dp),
            ) {
                // Internal Spinning Magneto-Optical Disc, Molded Polycarbonate Ribs & Brushed Sliding Shutter
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width * 0.52f, size.height * 0.53f)
                    val r = size.minDimension * 0.425f

                    // Internal molded shell reinforcement ribs visible through translucent polycarbonate
                    for (rib in 0..3) {
                        val ry = size.height * (0.12f + rib * 0.24f)
                        drawLine(
                            Color.White.copy(alpha = 0.06f),
                            Offset(4.dp.toPx(), ry),
                            Offset(size.width - 4.dp.toPx(), ry),
                            strokeWidth = 1.5f,
                        )
                    }

                    // Spinning 64mm Magneto-Optical disc
                    rotate(degrees = discAngle, pivot = c) {
                        drawCircle(Color(0x55000000), r, c)
                        drawCircle(
                            Brush.sweepGradient(
                                0.00f to Color(0x7038BDF8),
                                0.22f to Color(0x70F472B6),
                                0.46f to Color(0x66FACC15),
                                0.70f to Color(0x7034D399),
                                0.88f to Color(0x66818CF8),
                                1.00f to Color(0x7038BDF8),
                                center = c,
                            ),
                            r * 0.96f,
                            c,
                        )
                        for (ring in 1..12) {
                            drawCircle(Color.White.copy(alpha = 0.14f), r * (0.32f + ring * 0.052f), c, style = Stroke(0.95f))
                        }
                        // Magnetic stainless clamping hub
                        drawCircle(
                            Brush.radialGradient(
                                listOf(Color(0xFFF8FAFC), Color(0xFF94A3B8), Color(0xFF475569)),
                                center = c - Offset(r * 0.06f, r * 0.06f),
                                radius = (r * 0.28f).coerceAtLeast(1f),
                            ),
                            r * 0.24f,
                            c,
                        )
                        drawCircle(Color(0xFF1E293B), r * 0.095f, c)
                    }

                    // Molded top-left directional insert arrow + write-protect grip ribs
                    val arrow = Path().apply {
                        moveTo(14.dp.toPx(), 5.dp.toPx())
                        lineTo(22.dp.toPx(), 15.dp.toPx())
                        lineTo(6.dp.toPx(), 15.dp.toPx())
                        close()
                    }
                    drawPath(arrow, Color.White.copy(alpha = 0.52f))
                    for (g in 0..3) {
                        val gy = size.height * 0.78f + g * 4.5.dp.toPx()
                        drawLine(Color.White.copy(alpha = 0.22f), Offset(6.dp.toPx(), gy), Offset(18.dp.toPx(), gy), 1.6f, StrokeCap.Round)
                    }

                    // Right-side Brushed Stainless Sliding Shutter Plate + Exposed Optical Magnetic Head Bay
                    val shutterW = size.width * 0.27f
                    val shutterH = size.height * 0.60f
                    val shutterX = size.width - shutterW - 4.dp.toPx()
                    val bayY = size.height * 0.14f
                    val shutterY = bayY + (shutterSlide * size.height * 0.20f)

                    // Exposed MO optical pickup bay behind shutter
                    drawRoundRect(
                        color = Color(0xFF080A0F),
                        topLeft = Offset(shutterX + 4.dp.toPx(), bayY + 4.dp.toPx()),
                        size = Size(shutterW - 8.dp.toPx(), shutterH * 0.78f),
                        cornerRadius = CornerRadius(6f, 6f),
                    )
                    // Optical laser/magnetic read head glint inside exposed bay when shutter slides open
                    if (shutterSlide > 0.25f) {
                        val headY = bayY + shutterH * (0.20f + progress * 0.42f)
                        val headX = shutterX + shutterW * 0.50f
                        drawRoundRect(
                            color = Color(0xFF283040),
                            topLeft = Offset(headX - 7.dp.toPx(), headY - 5.dp.toPx()),
                            size = Size(14.dp.toPx(), 10.dp.toPx()),
                            cornerRadius = CornerRadius(3f, 3f),
                        )
                        if (isPlaying) {
                            drawCircle(
                                Brush.radialGradient(
                                    listOf(Color(0xCCFF9F43), Color(0x33FF9F43), Color.Transparent),
                                    Offset(headX, headY),
                                    12.dp.toPx(),
                                ),
                                12.dp.toPx(),
                                Offset(headX, headY),
                            )
                            drawCircle(Color(0xFFFFF7ED), 2.2.dp.toPx(), Offset(headX, headY))
                        }
                    }

                    // Brushed stainless steel sliding shutter body
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            0.00f to Color(0xFF8B95A5),
                            0.28f to Color(0xFFF8FAFC),
                            0.62f to Color(0xFFCBD5E1),
                            1.00f to Color(0xFF64748B),
                        ),
                        topLeft = Offset(shutterX, shutterY),
                        size = Size(shutterW, shutterH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    )
                    // Fine vertical brushed-steel hairlines on shutter plate
                    for (s in 1..5) {
                        val sx = shutterX + shutterW * (s / 6f)
                        drawLine(
                            Color.Black.copy(alpha = 0.08f),
                            Offset(sx, shutterY + 4.dp.toPx()),
                            Offset(sx, shutterY + shutterH - 4.dp.toPx()),
                            0.8f,
                        )
                    }
                    drawRoundRect(
                        color = Color(0xFF0F172A),
                        topLeft = Offset(shutterX, shutterY),
                        size = Size(shutterW, shutterH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        style = Stroke(2.dp.toPx()),
                    )
                    // Shutter laser readout window slot
                    drawRoundRect(
                        color = Color(0xFF0A0D13),
                        topLeft = Offset(shutterX + shutterW * 0.22f, shutterY + shutterH * 0.24f),
                        size = Size(shutterW * 0.56f, shutterH * 0.48f),
                        cornerRadius = CornerRadius(4f, 4f),
                    )
                    // Subtle polycarbonate shell specular reflection
                    drawRecessedGlassReflection(cornerRadiusPx = 12.dp.toPx(), intensity = 0.55f)
                }

                // Left Artwork Label Bay + Metallic Spine Strip
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxWidth(0.65f)
                        .fillMaxHeight(0.84f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFF6F2E9))
                        .border(2.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                        .padding(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "MD-80 \u00B7 BOUNZE",
                            color = Color(0xFF111114),
                            fontFamily = tokens.monoFont,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFFCCFF00))
                                .border(1.dp, Color(0xFF111114), RoundedCornerShape(4.dp))
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    shellTintIndex = (shellTintIndex + 1) % shellPalettes.size
                                }
                                .padding(horizontal = 5.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = shellLabel,
                                color = Color(0xFF111114),
                                fontFamily = tokens.monoFont,
                                fontSize = 7.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .border(1.6.dp, Color(0xFF111114), RoundedCornerShape(6.dp)),
                    ) {
                        LayoutArtwork(track?.artUri, Modifier.fillMaxSize())
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = track?.title ?: "MiniDisc Studio",
                            color = Color(0xFF111114),
                            fontFamily = tokens.displayFont,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (forceShutterOpen) Color(0xFF111114) else Color(0xFFE5DFD2))
                                .border(1.dp, Color(0xFF111114), RoundedCornerShape(4.dp))
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    forceShutterOpen = !forceShutterOpen
                                }
                                .padding(horizontal = 5.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = if (shutterOpen) "OPEN" else "LOCK",
                                color = if (forceShutterOpen) Color(0xFFFF9F43) else Color(0xFF111114),
                                fontFamily = tokens.monoFont,
                                fontSize = 6.5.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Orange-Amber Recessed Dot-Matrix MDLP OLED Strip with Glass Glare
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF18100A))
                    .border(2.dp, Color(0xFF0A0B0F), RoundedCornerShape(10.dp)),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = if (isPlaying) "ATRAC3 TYPE-S \u00B7 SHUTTER OPEN" else "MD STANDBY \u00B7 SHUTTER LOCKED",
                        color = Color(0xFFFF9F43),
                        fontFamily = tokens.monoFont,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${formatTime(positionMs)} / ${formatTime(durationMs)}",
                        color = Color(0xFFFFD84D),
                        fontFamily = tokens.monoFont,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawRecessedGlassReflection(cornerRadiusPx = 10.dp.toPx(), intensity = 0.55f)
                }
            }
        }
    }
}

// =================================================================================================
// 3. PHOTOREALISTIC AUDIOPHILE CASSETTE DECK (TRUE CONSERVATION OF TAPE RADIUS) — BOUNZE // KX-90
// =================================================================================================

@Composable
fun BounzePhotorealCassetteStage(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    leftVu: Float = 0.45f,
    rightVu: Float = 0.48f,
    reducedMotion: Boolean = false,
    onTogglePlay: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0.25f
    var reelPhase by remember { mutableFloatStateOf(0f) }
    var reelVelocity by remember { mutableFloatStateOf(if (isPlaying) 92f else 0f) }
    var tapeTypeIdx by remember { mutableIntStateOf(0) }
    var nrModeIdx by remember { mutableIntStateOf(0) }
    var peakHoldL by remember { mutableFloatStateOf(0f) }
    var peakHoldR by remember { mutableFloatStateOf(0f) }
    val latestPlaying by rememberUpdatedState(isPlaying)
    val latestLeftVu by rememberUpdatedState(leftVu)
    val latestRightVu by rememberUpdatedState(rightVu)

    val tapeStocks = remember {
        listOf(
            "TYPE IV METAL" to Color(0xFF23201E),
            "TYPE II CHROME" to Color(0xFF33261E),
            "TYPE I FERRIC" to Color(0xFF5A331C),
        )
    }
    val nrModes = remember { listOf("HX-PRO", "NR-B", "NR-C") }

    // Smooth dual-capstan tape reel inertia & stereo LED peak-hold ballistic decay
    LaunchedEffect(isPlaying, reducedMotion) {
        if (reducedMotion) {
            reelVelocity = 0f
            return@LaunchedEffect
        }
        var lastNs = 0L
        while (latestPlaying || reelVelocity > 0.5f || peakHoldL > 0.02f || peakHoldR > 0.02f) {
            withFrameNanos { now ->
                if (lastNs != 0L) {
                    val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    val targetVel = if (latestPlaying) 94f else 0f
                    reelVelocity += (targetVel - reelVelocity) * (1f - exp(-7.2f * dt))
                    if (!latestPlaying && reelVelocity < 0.6f) reelVelocity = 0f
                    reelPhase = (reelPhase + reelVelocity * dt) % 3600f

                    val curL = if (latestPlaying) latestLeftVu.coerceIn(0f, 1f) else 0f
                    val curR = if (latestPlaying) latestRightVu.coerceIn(0f, 1f) else 0f
                    peakHoldL = if (curL >= peakHoldL) curL else (peakHoldL - dt * 0.42f).coerceAtLeast(0f)
                    peakHoldR = if (curR >= peakHoldR) curR else (peakHoldR - dt * 0.42f).coerceAtLeast(0f)
                }
                lastNs = now
            }
        }
    }

    val smoothLedL by animateFloatAsState(
        targetValue = if (isPlaying) leftVu.coerceIn(0.06f, 1f) else 0.04f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 360f),
        label = "cassette_led_l",
    )
    val smoothLedR by animateFloatAsState(
        targetValue = if (isPlaying) rightVu.coerceIn(0.06f, 1f) else 0.04f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 360f),
        label = "cassette_led_r",
    )

    val (stockLabel, magneticTapeColor) = tapeStocks[tapeTypeIdx]

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF14161E))
            .border(2.5.dp, Color(0xFF0A0B0F), RoundedCornerShape(22.dp)),
    ) {
        BounzeArtworkMeshBackdrop(
            artworkUrl = track?.artUri,
            fallbackSeedColor = Color(0xFF273043),
            trackKey = track?.id ?: "cassette",
            reducedMotion = reducedMotion,
            modifier = Modifier.matchParentSize(),
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(13.dp),
        ) {
            // Engraved Machined Cassette Deck Chassis Nameplate
            BounzeEngravedChassisBadge(
                modelCode = "BOUNZE // KX-90",
                specText = "3-HEAD \u00B7 DUAL CAPSTAN",
                pilotActive = isPlaying,
                pilotColor = Color(0xFFCCFF00),
            )

            // Smoked Polycarbonate Cassette Shell (1.56:1 authentic Compact Cassette ratio)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.56f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF2D3342), Color(0xFF1B1F2A), Color(0xFF10131B)),
                        ),
                    )
                    .border(2.8.dp, Color(0xFF090A0E), RoundedCornerShape(16.dp))
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onTogglePlay()
                    },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // 5 Recessed Phillips Machined Screws
                    listOf(
                        Offset(w * 0.055f, h * 0.085f),
                        Offset(w * 0.945f, h * 0.085f),
                        Offset(w * 0.055f, h * 0.915f),
                        Offset(w * 0.945f, h * 0.915f),
                        Offset(w * 0.500f, h * 0.880f),
                    ).forEach { p ->
                        drawMachinedChassisScrew(p, 3.6.dp.toPx(), slotted = false)
                    }

                    // Internal lower corner tape guide rollers visible through smoked shell
                    listOf(
                        Offset(w * 0.125f, h * 0.845f),
                        Offset(w * 0.875f, h * 0.845f),
                    ).forEach { roller ->
                        drawCircle(Color(0xFF090B10), 6.dp.toPx(), roller)
                        drawCircle(Color(0xFF64748B).copy(alpha = 0.65f), 4.2.dp.toPx(), roller)
                        drawCircle(Color(0xFF1E293B), 1.8.dp.toPx(), roller)
                    }

                    // Recessed Inspection Window
                    val winLeft = w * 0.14f
                    val winTop = h * 0.38f
                    val winW = w * 0.72f
                    val winH = h * 0.35f
                    drawRoundRect(
                        color = Color(0xFF07090E),
                        topLeft = Offset(winLeft, winTop),
                        size = Size(winW, winH),
                        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                    )

                    // True Area-Conserving Tape Pack Radii (Left unwinds -> Right winds)
                    val leftCenter = Offset(w * 0.305f, winTop + winH * 0.50f)
                    val rightCenter = Offset(w * 0.695f, winTop + winH * 0.50f)
                    val hubR = winH * 0.25f
                    val minPack = hubR * 1.18f
                    val maxPack = winH * 0.47f
                    val rLeft = sqrt(maxPack * maxPack - progress * (maxPack * maxPack - minPack * minPack))
                    val rRight = sqrt(minPack * minPack + progress * (maxPack * maxPack - minPack * minPack))

                    // Tape Pack Winding Rings with oxide luster
                    drawCircle(magneticTapeColor, rLeft, leftCenter)
                    for (wrap in 1..4) {
                        val wf = 0.62f + wrap * 0.088f
                        if (rLeft * wf > hubR * 1.04f) {
                            drawCircle(Color.White.copy(alpha = 0.065f), rLeft * wf, leftCenter, style = Stroke(1.0f))
                        }
                    }
                    drawCircle(magneticTapeColor, rRight, rightCenter)
                    for (wrap in 1..4) {
                        val wf = 0.62f + wrap * 0.088f
                        if (rRight * wf > hubR * 1.04f) {
                            drawCircle(Color.White.copy(alpha = 0.065f), rRight * wf, rightCenter, style = Stroke(1.0f))
                        }
                    }

                    // Angular speed inversely proportional to tape pack radius (constant linear velocity!)
                    val leftDeg = (reelPhase * (maxPack / rLeft.coerceAtLeast(minPack))) % 360f
                    val rightDeg = (reelPhase * (maxPack / rRight.coerceAtLeast(minPack))) % 360f

                    drawCassetteToothedHub(leftCenter, hubR, leftDeg)
                    drawCassetteToothedHub(rightCenter, hubR, rightDeg)

                    // Center measurement scale ticks inside inspection window
                    val scaleY = winTop + winH * 0.50f
                    for (t in 0..8) {
                        val tx = w * 0.42f + (t / 8f) * (w * 0.16f)
                        val tickH = if (t % 4 == 0) 7.5.dp.toPx() else 4.dp.toPx()
                        drawLine(
                            Color(0xFFE2E8F0).copy(alpha = if (t % 4 == 0) 0.72f else 0.40f),
                            Offset(tx, scaleY - tickH),
                            Offset(tx, scaleY + tickH),
                            1.3f,
                        )
                    }

                    // Window acrylic cover glass glare & bezel frame
                    drawRecessedGlassReflection(
                        topLeft = Offset(winLeft, winTop),
                        boxSize = Size(winW, winH),
                        cornerRadiusPx = 12.dp.toPx(),
                        intensity = 0.80f,
                    )
                    drawRoundRect(
                        color = Color(0xFF64748B),
                        topLeft = Offset(winLeft, winTop),
                        size = Size(winW, winH),
                        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                        style = Stroke(1.8.dp.toPx()),
                    )

                    // Bottom Trapezoid Head Bridge, Capstan Holes & Copper/Felt Pressure Pad
                    val bridge = Path().apply {
                        moveTo(w * 0.21f, h)
                        lineTo(w * 0.25f, h * 0.78f)
                        lineTo(w * 0.75f, h * 0.78f)
                        lineTo(w * 0.79f, h)
                        close()
                    }
                    drawPath(bridge, Color(0xFF1F2430))
                    drawPath(bridge, Color(0xFF475569), style = Stroke(1.6.dp.toPx()))
                    // Capstan guide holes + steel shafts
                    listOf(Offset(w * 0.32f, h * 0.90f), Offset(w * 0.68f, h * 0.90f)).forEach { cap ->
                        drawCircle(Color(0xFF07090D), 5.6.dp.toPx(), cap)
                        drawCircle(Color(0xFF94A3B8), 2.0.dp.toPx(), cap)
                    }
                    // Copper spring leaf + cream felt pressure pad
                    drawRoundRect(
                        color = Color(0xFFD97706),
                        topLeft = Offset(w * 0.455f, h * 0.82f),
                        size = Size(w * 0.09f, h * 0.045f),
                        cornerRadius = CornerRadius(2f, 2f),
                    )
                    drawRoundRect(
                        color = Color(0xFFF3EFE4),
                        topLeft = Offset(w * 0.476f, h * 0.825f),
                        size = Size(w * 0.048f, h * 0.032f),
                        cornerRadius = CornerRadius(1.5f, 1.5f),
                    )
                }

                // Top Editorial Foil Label with Live Artwork + Side A + Tape Bias Selector
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp, start = 20.dp, end = 20.dp)
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFF6F2E9))
                        .border(2.dp, Color(0xFF111114), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .border(1.5.dp, Color(0xFF111114), RoundedCornerShape(5.dp)),
                    ) {
                        LayoutArtwork(track?.artUri, Modifier.fillMaxSize())
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SIDE A \u00B7 C-90 \u00B7 $stockLabel",
                            color = Color(0xFF475569),
                            fontFamily = tokens.monoFont,
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = track?.title ?: "Analog Master Tape",
                            color = Color(0xFF111114),
                            fontFamily = tokens.displayFont,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFCCFF00))
                            .border(1.4.dp, Color(0xFF111114), RoundedCornerShape(6.dp))
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                tapeTypeIdx = (tapeTypeIdx + 1) % tapeStocks.size
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "BIAS",
                            color = Color(0xFF111114),
                            fontFamily = tokens.monoFont,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Dual Stereo 14-Segment Ballistic Peak-Hold LED Strip + NR Selector
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0E1017))
                    .border(2.dp, Color(0xFF090A0E), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xFF1D222E))
                        .border(1.dp, Color(0xFFCCFF00).copy(alpha = 0.65f), RoundedCornerShape(5.dp))
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            nrModeIdx = (nrModeIdx + 1) % nrModes.size
                        }
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = nrModes[nrModeIdx],
                        color = Color(0xFFCCFF00),
                        fontFamily = tokens.monoFont,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                    CassettePeakHoldLedBar(level = smoothLedL, peakHold = peakHoldL)
                    CassettePeakHoldLedBar(level = smoothLedR, peakHold = peakHoldR)
                }
                Text(
                    text = formatTime(positionMs),
                    color = Color(0xFFFAF9F6),
                    fontFamily = tokens.monoFont,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun DrawScope.drawCassetteToothedHub(center: Offset, hubR: Float, angleDeg: Float) {
    drawCircle(
        Brush.radialGradient(listOf(Color(0xFFF8FAFC), Color(0xFFCBD5E1)), center - Offset(1f, 1f), hubR.coerceAtLeast(1f)),
        hubR,
        center,
    )
    drawCircle(Color(0xFF11131A), hubR * 0.68f, center)
    rotate(degrees = angleDeg, pivot = center) {
        for (tooth in 0 until 6) {
            val a = (tooth * 60.0) * PI / 180.0
            val inner = Offset(center.x + (hubR * 0.42f * cos(a)).toFloat(), center.y + (hubR * 0.42f * sin(a)).toFloat())
            val outer = Offset(center.x + (hubR * 0.72f * cos(a)).toFloat(), center.y + (hubR * 0.72f * sin(a)).toFloat())
            drawLine(Color(0xFFF8FAFC), inner, outer, strokeWidth = 3.2f, cap = StrokeCap.Round)
        }
    }
    drawCircle(Color(0xFF0A0B0F), hubR * 0.34f, center)
}

@Composable
private fun CassettePeakHoldLedBar(level: Float, peakHold: Float) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxWidth().height(5.5.dp)) {
        val segments = 14
        val lit = (level.coerceIn(0f, 1f) * segments).roundToInt()
        val peakIdx = (peakHold.coerceIn(0f, 1f) * (segments - 1)).roundToInt()
        for (i in 0 until segments) {
            val isPeakCap = peakHold > 0.08f && i == peakIdx && i >= lit
            val activeCol = when {
                i >= 12 -> Color(0xFFFF4D6D)
                i >= 9 -> Color(0xFFFFD84D)
                else -> Color(0xFFCCFF00)
            }
            val col = when {
                i < lit -> activeCol
                isPeakCap -> activeCol.copy(alpha = 0.88f)
                else -> Color(0xFF232836)
            }
            Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(1.5.dp)).background(col))
        }
    }
}

// =================================================================================================
// 4. PHOTOREALISTIC CLICK-WHEEL PORTABLE DECK (INTERACTIVE TACTILE CLICK-WHEEL!) — BOUNZE // POD-5G
// =================================================================================================

@Composable
fun BounzePhotorealIpodClassicStage(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onPrev: () -> Unit = {},
    onTogglePlay: () -> Unit = {},
    onNext: () -> Unit = {},
    onSeekMs: (Long) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    var faceplateIdx by remember { mutableIntStateOf(0) }
    var wheelTouching by remember { mutableStateOf(false) }
    var wheelFingerAngleDeg by remember { mutableFloatStateOf(-90f) }
    var wheelDetentIndex by remember { mutableIntStateOf(0) }
    var centerPressed by remember { mutableStateOf(false) }
    var lastScrubDeltaSec by remember { mutableIntStateOf(0) }
    val latestPositionMs by rememberUpdatedState(positionMs)
    val latestDurationMs by rememberUpdatedState(durationMs)
    val latestOnSeekMs by rememberUpdatedState(onSeekMs)

    val faceplates = remember {
        listOf(
            "SILVER" to listOf(Color(0xFFE6E9EE), Color(0xFFD0D5DE), Color(0xFFA2ABB8)),
            "SPACE BLACK" to listOf(Color(0xFF282C36), Color(0xFF1A1D26), Color(0xFF11131A)),
            "ACID EDITION" to listOf(Color(0xFFCCFF00), Color(0xFFB5E800), Color(0xFF91BC00)),
            "TITANIUM" to listOf(Color(0xFF98A0AC), Color(0xFF7B8390), Color(0xFF565E6A)),
        )
    }
    val (plateName, plateGrad) = faceplates[faceplateIdx]
    val darkPlate = faceplateIdx == 1 || faceplateIdx == 3

    val wheelGlowAlpha by animateFloatAsState(
        targetValue = if (wheelTouching) 1f else 0f,
        animationSpec = tween(180),
        label = "clickwheel_touch_glow",
    )
    val centerScale by animateFloatAsState(
        targetValue = if (centerPressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 520f),
        label = "clickwheel_center_press",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(plateGrad))
                .border(2.8.dp, Color(0xFF0E1015), RoundedCornerShape(28.dp))
                .padding(horizontal = 15.dp, vertical = 14.dp),
        ) {
            // Engraved Machined Chassis Brand Plaque ("BOUNZE // POD-5G")
            BounzeEngravedChassisBadge(
                modelCode = "BOUNZE // POD-5G",
                specText = "160GB \u00B7 $plateName",
                pilotActive = isPlaying,
                pilotColor = if (faceplateIdx == 2) Color(0xFF111114) else Color(0xFFCCFF00),
                lightChassis = !darkPlate && faceplateIdx != 2,
            )

            // Recessed Glossy TFT LCD Display with Specular Glass Cover Reflection
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(174.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFFAFAFC))
                    .border(2.6.dp, Color(0xFF111114), RoundedCornerShape(12.dp)),
            ) {
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                ) {
                    // Classic Top LCD Status Bar with Live Scrub Indicator & Battery Icon
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFFE6ECF4), Color(0xFFCBD5E1))))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = when {
                                wheelTouching -> "WHEEL SCRUB ${if (lastScrubDeltaSec >= 0) "+" else ""}${lastScrubDeltaSec}s"
                                isPlaying -> "Now Playing"
                                else -> "Paused"
                            },
                            color = if (wheelTouching) Color(0xFF1D4ED8) else Color(0xFF111114),
                            fontFamily = tokens.monoFont,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                text = plateName,
                                color = Color(0xFF334155),
                                fontFamily = tokens.monoFont,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    faceplateIdx = (faceplateIdx + 1) % faceplates.size
                                },
                            )
                            // Mini classic LCD battery gauge
                            Box(
                                modifier = Modifier
                                    .width(16.dp)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(2.dp))
                                    .padding(1.2.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.84f)
                                        .fillMaxHeight()
                                        .background(Color(0xFF16A34A)),
                                )
                            }
                        }
                    }

                    // Split Artwork + Track Info
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(82.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .border(1.8.dp, Color(0xFF111114), RoundedCornerShape(6.dp)),
                        ) {
                            LayoutArtwork(track?.artUri, Modifier.fillMaxSize())
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                            Text(
                                text = track?.title ?: "BOUNZE Portable",
                                color = Color(0xFF0F172A),
                                fontFamily = tokens.displayFont,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = track?.artist ?: "Digital Audio",
                                color = Color(0xFF475569),
                                fontFamily = tokens.bodyFont,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                            Text(
                                text = track?.album.orEmpty().ifBlank { "Lossless Library" },
                                color = Color(0xFF64748B),
                                fontFamily = tokens.bodyFont,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                        }
                    }

                    // Glossy Classic Scrubber Bar with Diamond Playhead
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFFE2E8F0))
                                .border(1.2.dp, Color(0xFF94A3B8), RoundedCornerShape(3.dp)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress)
                                    .fillMaxHeight()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color(0xFF93C5FD),
                                                Color(0xFF3B82F6),
                                                Color(0xFF1D4ED8),
                                            ),
                                        ),
                                    ),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = formatTime(positionMs),
                                color = Color(0xFF111114),
                                fontFamily = tokens.monoFont,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "-${formatTime((durationMs - positionMs).coerceAtLeast(0L))}",
                                color = Color(0xFF475569),
                                fontFamily = tokens.monoFont,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                // Subtle glossy TFT cover glass reflection
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawRecessedGlassReflection(cornerRadiusPx = 12.dp.toPx(), intensity = 0.72f)
                }
            }

            // Genuine Interactive Capacitive Rotary Click-Wheel with 24 Detent Ticks, Touch-Arc Glow & Haptics
            var lastWheelAngle by remember { mutableFloatStateOf(0f) }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(192.dp)
                    .clip(CircleShape)
                    .background(if (darkPlate) Color(0xFF151821) else Color(0xFFFDFDFD))
                    .border(2.4.dp, Color(0xFF111114), CircleShape)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { pt ->
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val ang = atan2(pt.y - cy, pt.x - cx)
                                lastWheelAngle = ang
                                wheelFingerAngleDeg = ang * (180f / PI.toFloat())
                                wheelTouching = true
                                lastScrubDeltaSec = 0
                            },
                            onDragEnd = { wheelTouching = false },
                            onDragCancel = { wheelTouching = false },
                            onDrag = { change, _ ->
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val dx = change.position.x - cx
                                val dy = change.position.y - cy
                                val dist = sqrt(dx * dx + dy * dy)
                                // Only track annular capacitive ring outside center select button
                                if (dist < size.width * 0.18f) return@detectDragGestures
                                change.consume()
                                val cur = atan2(dy, dx)
                                wheelFingerAngleDeg = cur * (180f / PI.toFloat())
                                var delta = cur - lastWheelAngle
                                if (delta > PI) delta -= (2.0 * PI).toFloat()
                                if (delta < -PI) delta += (2.0 * PI).toFloat()
                                if (abs(delta) >= 0.13f) {
                                    lastWheelAngle = cur
                                    val stepDir = if (delta > 0f) 1 else -1
                                    wheelDetentIndex = (wheelDetentIndex + stepDir + 24) % 24
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    val dur = latestDurationMs
                                    if (dur > 0L) {
                                        val shiftMs = (delta * 9_500f).toLong()
                                        lastScrubDeltaSec += (shiftMs / 1000L).toInt()
                                        latestOnSeekMs((latestPositionMs + shiftMs).coerceIn(0L, dur))
                                    }
                                }
                            },
                        )
                    },
            ) {
                // Physical capacitive ring radial detent ticks + live finger-tracking luminous sweep arc
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val outerR = size.minDimension / 2f
                    val tickOuter = outerR - 3.dp.toPx()
                    val tickInner = outerR - 7.dp.toPx()

                    // Subtle recessed capacitive track ring
                    drawCircle(
                        color = if (darkPlate) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.05f),
                        radius = outerR * 0.68f,
                        center = c,
                        style = Stroke(width = outerR * 0.42f),
                    )

                    // 24 physical perimeter detent tick marks
                    for (t in 0 until 24) {
                        val deg = t * 15f
                        val rad = deg * (PI / 180.0).toFloat()
                        val isActiveTick = wheelTouching && t == wheelDetentIndex
                        val tickColor = when {
                            isActiveTick -> Color(0xFFCCFF00)
                            darkPlate -> Color.White.copy(alpha = if (t % 6 == 0) 0.24f else 0.10f)
                            else -> Color(0xFF1E293B).copy(alpha = if (t % 6 == 0) 0.24f else 0.09f)
                        }
                        drawLine(
                            color = tickColor,
                            start = Offset(c.x + tickInner * cos(rad), c.y + tickInner * sin(rad)),
                            end = Offset(c.x + tickOuter * cos(rad), c.y + tickOuter * sin(rad)),
                            strokeWidth = if (isActiveTick) 2.4f else 1.2f,
                            cap = StrokeCap.Round,
                        )
                    }

                    // Active capacitive touch-arc highlight following finger position
                    if (wheelGlowAlpha > 0.02f) {
                        val arcR = outerR * 0.72f
                        drawArc(
                            color = Color(0xFFCCFF00).copy(alpha = 0.62f * wheelGlowAlpha),
                            startAngle = wheelFingerAngleDeg - 26f,
                            sweepAngle = 52f,
                            useCenter = false,
                            topLeft = c - Offset(arcR, arcR),
                            size = Size(arcR * 2f, arcR * 2f),
                            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                }

                val wheelInk = if (darkPlate) Color(0xFFE2E8F0) else Color(0xFF334155)
                Text(
                    text = "MENU",
                    color = wheelInk,
                    fontFamily = tokens.monoFont,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 15.dp)
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            faceplateIdx = (faceplateIdx + 1) % faceplates.size
                        },
                )
                Icon(
                    imageVector = Icons.Rounded.FastRewind,
                    contentDescription = "Previous",
                    tint = wheelInk,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 16.dp)
                        .size(22.dp)
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onPrev()
                        },
                )
                Icon(
                    imageVector = Icons.Rounded.FastForward,
                    contentDescription = "Next",
                    tint = wheelInk,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 16.dp)
                        .size(22.dp)
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onNext()
                        },
                )
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = "Play Pause",
                    tint = wheelInk,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp)
                        .size(22.dp)
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onTogglePlay()
                        },
                )

                // Recessed Machined Aluminum Center Select Button with Spring Compression & Haptics
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .graphicsLayer {
                            scaleX = centerScale
                            scaleY = centerScale
                        }
                        .clip(CircleShape)
                        .background(Brush.linearGradient(plateGrad))
                        .border(2.2.dp, Color(0xFF111114), CircleShape)
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                centerPressed = true
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                var cancelled = false
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!ch.pressed) break
                                    if ((ch.position - down.position).getDistance() > size.width * 0.6f) {
                                        cancelled = true
                                    }
                                }
                                centerPressed = false
                                if (!cancelled) onTogglePlay()
                            }
                        },
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawAnisotropicChassisSheen(
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = size.minDimension / 2f,
                            alpha = 0.16f,
                        )
                    }
                }
            }
        }
    }
}

// =================================================================================================
// 5. PHOTOREALISTIC DUAL AMBER ANALOG VU METER STUDIO RACK CONSOLE (BOUNZE // VU-02)
// =================================================================================================

@Composable
fun BounzePhotorealDualVuConsoleStage(
    track: TrackEntity?,
    isPlaying: Boolean,
    leftVu: Float,
    rightVu: Float,
    reducedMotion: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    var trimStep by remember { mutableIntStateOf(2) } // -6dB, -3dB, 0dB, +3dB, +6dB
    var lampThemeIdx by remember { mutableIntStateOf(0) }
    var peakNeedleL by remember { mutableFloatStateOf(0.02f) }
    var peakNeedleR by remember { mutableFloatStateOf(0.02f) }

    val trimLabels = remember { listOf("-6dB", "-3dB", "0dB", "+3dB", "+6dB") }
    val trimGains = remember { listOf(0.65f, 0.82f, 1.00f, 1.18f, 1.35f) }
    val lampThemes = remember {
        listOf(
            "AMBER" to listOf(Color(0xFFFFF2C6), Color(0xFFF6C667), Color(0xFFB57822)),
            "CREAM" to listOf(Color(0xFFFFFBF0), Color(0xFFECE2C8), Color(0xFFC7B896)),
            "EMERALD" to listOf(Color(0xFFD8FFE8), Color(0xFF7BE8B4), Color(0xFF1F7A56)),
            "ICE" to listOf(Color(0xFFE0F7FF), Color(0xFF7DD3FC), Color(0xFF2563EB)),
        )
    }

    val gainMul = trimGains[trimStep]
    val targetL = if (isPlaying) (leftVu * gainMul).coerceIn(0.04f, 1.0f) else 0.02f
    val targetR = if (isPlaying) (rightVu * gainMul).coerceIn(0.04f, 1.0f) else 0.02f
    val latestTargetL by rememberUpdatedState(targetL)
    val latestTargetR by rememberUpdatedState(targetR)
    val latestPlaying by rememberUpdatedState(isPlaying)

    // True ballistic peak-hold trailing needle decay
    LaunchedEffect(isPlaying, reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        var lastNs = 0L
        while (latestPlaying || peakNeedleL > 0.03f || peakNeedleR > 0.03f) {
            withFrameNanos { now ->
                if (lastNs != 0L) {
                    val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    val curL = latestTargetL
                    val curR = latestTargetR
                    peakNeedleL = if (curL >= peakNeedleL) curL else (peakNeedleL - dt * 0.24f).coerceAtLeast(0.02f)
                    peakNeedleR = if (curR >= peakNeedleR) curR else (peakNeedleR - dt * 0.24f).coerceAtLeast(0.02f)
                }
                lastNs = now
            }
        }
    }

    val smoothL by animateFloatAsState(
        targetValue = targetL,
        animationSpec = spring(dampingRatio = 0.48f, stiffness = 220f),
        label = "vu_ballistic_l",
    )
    val smoothR by animateFloatAsState(
        targetValue = targetR,
        animationSpec = spring(dampingRatio = 0.48f, stiffness = 220f),
        label = "vu_ballistic_r",
    )
    val (lampName, lampColors) = lampThemes[lampThemeIdx]

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF282D38), Color(0xFF161921))))
            .border(2.8.dp, Color(0xFF0A0B0F), RoundedCornerShape(20.dp)),
    ) {
        // 4 Recessed 19-Inch Studio Rackmount Corner Bolts
        Canvas(modifier = Modifier.matchParentSize()) {
            val m = 9.dp.toPx()
            listOf(
                Offset(m, m),
                Offset(size.width - m, m),
                Offset(m, size.height - m),
                Offset(size.width - m, size.height - m),
            ).forEach { pt ->
                drawMachinedChassisScrew(pt, 3.2.dp.toPx(), slotted = true)
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            // Engraved Machined Console Brand Plaque ("BOUNZE // VU-02")
            BounzeEngravedChassisBadge(
                modelCode = "BOUNZE // VU-02",
                specText = "MASTERING \u00B7 +4dBu",
                pilotActive = isPlaying,
                pilotColor = Color(0xFF22C55E),
            )

            // Rackmount Track Identification Strip
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .border(1.6.dp, Color(0xFFCCFF00), RoundedCornerShape(6.dp)),
                    ) {
                        LayoutArtwork(track?.artUri, Modifier.fillMaxSize())
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "STEREO REFERENCE BUS \u00B7 ${trimLabels[trimStep]}",
                            color = Color(0xFFCCFF00),
                            fontFamily = tokens.monoFont,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = track?.title ?: "Dual Analog Console",
                            color = Color(0xFFFAF9F6),
                            fontFamily = tokens.displayFont,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                    }
                }
                val peakDb = (-20f + maxOf(smoothL, smoothR) * 23f).roundToInt()
                Text(
                    text = "${if (peakDb > 0) "+" else ""}${peakDb}dB",
                    color = if (peakDb >= 0) Color(0xFFFF4D6D) else Color(0xFFCBD5E1),
                    fontFamily = tokens.monoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Twin Backlit Incandescent Glass VU Meters with Floating Peak-Hold Needles
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().height(152.dp),
            ) {
                SingleAnalogVuGlassMeter(
                    channel = "L CH",
                    level = smoothL,
                    peakLevel = peakNeedleL,
                    lampGradient = lampColors,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                SingleAnalogVuGlassMeter(
                    channel = "R CH",
                    level = smoothR,
                    peakLevel = peakNeedleR,
                    lampGradient = lampColors,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }

            // Stereo Phase Correlation Strip + Interactive Knurled Rotary Trim & Lamp Encoders
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0E1017))
                    .border(1.6.dp, Color(0xFF2B3242), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                BounzeTactileDetentKnob(
                    label = "CAL TRIM",
                    valueText = trimLabels[trimStep],
                    stepIndex = trimStep,
                    stepCount = trimLabels.size,
                    accentColor = Color(0xFFCCFF00),
                    knobSize = 38.dp,
                    onStepChange = { trimStep = it },
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "-1",
                            color = Color(0xFFFF4D6D),
                            fontFamily = tokens.monoFont,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "PHASE CORR",
                            color = Color(0xFF94A3B8),
                            fontFamily = tokens.monoFont,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "+1",
                            color = Color(0xFFCCFF00),
                            fontFamily = tokens.monoFont,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    val corr = (0.64f + ((smoothL - smoothR) * 0.25f)).coerceIn(0.25f, 0.96f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1E293B)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(corr)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF60A5FA), Color(0xFFCCFF00)),
                                    ),
                                ),
                        )
                    }
                    Text(
                        text = if (isPlaying) "SYNC LOCK \u00B7 24-BIT" else "STANDBY \u00B7 ZEROED",
                        color = Color(0xFF64748B),
                        fontFamily = tokens.monoFont,
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BounzeTactileDetentKnob(
                    label = "LAMP",
                    valueText = lampName,
                    stepIndex = lampThemeIdx,
                    stepCount = lampThemes.size,
                    accentColor = Color(0xFFFFB84D),
                    knobSize = 38.dp,
                    onStepChange = { lampThemeIdx = it },
                )
            }
        }
    }
}

@Composable
private fun SingleAnalogVuGlassMeter(
    channel: String,
    level: Float,
    peakLevel: Float,
    lampGradient: List<Color>,
    modifier: Modifier = Modifier,
) {
    val peakHot = level > 0.82f
    val measurer = rememberTextMeasurer()
    val vuStampStyle = remember {
        TextStyle(
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.2.sp,
        )
    }
    val vuStamp = remember(measurer) { measurer.measure("VU", vuStampStyle) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Brush.radialGradient(lampGradient))
            .border(2.6.dp, Color(0xFF0A0C11), RoundedCornerShape(12.dp)),
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(7.dp)) {
            if (size.minDimension <= 1f) return@Canvas
            val pivot = Offset(size.width * 0.50f, size.height * 1.14f)
            val arcR = size.minDimension * 0.96f
            val lampBloomR = (size.width * 0.42f).coerceAtLeast(1f)

            // Dual bottom tungsten lamp bloom spots illuminating meter card
            drawCircle(
                Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.32f), Color.Transparent),
                    Offset(size.width * 0.28f, size.height * 0.92f),
                    lampBloomR,
                ),
                lampBloomR,
                Offset(size.width * 0.28f, size.height * 0.92f),
            )
            drawCircle(
                Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.32f), Color.Transparent),
                    Offset(size.width * 0.72f, size.height * 0.92f),
                    lampBloomR,
                ),
                lampBloomR,
                Offset(size.width * 0.72f, size.height * 0.92f),
            )

            // Primary dB scale arcs (-20..0dB black, 0..+3dB crimson red)
            drawArc(
                color = Color(0xFF1C1917),
                startAngle = 224f,
                sweepAngle = 62f,
                useCenter = false,
                topLeft = Offset(pivot.x - arcR, pivot.y - arcR),
                size = Size(arcR * 2f, arcR * 2f),
                style = Stroke(width = 3.2f, cap = StrokeCap.Round),
            )
            drawArc(
                color = Color(0xFFDC2626),
                startAngle = 286f,
                sweepAngle = 30f,
                useCenter = false,
                topLeft = Offset(pivot.x - arcR, pivot.y - arcR),
                size = Size(arcR * 2f, arcR * 2f),
                style = Stroke(width = 4.6f, cap = StrokeCap.Round),
            )

            // Secondary modulation % inner scale arc
            val innerArcR = arcR * 0.80f
            drawArc(
                color = Color(0xFF1C1917).copy(alpha = 0.45f),
                startAngle = 226f,
                sweepAngle = 86f,
                useCenter = false,
                topLeft = Offset(pivot.x - innerArcR, pivot.y - innerArcR),
                size = Size(innerArcR * 2f, innerArcR * 2f),
                style = Stroke(width = 1.4f, cap = StrokeCap.Round),
            )

            // Calibrated scale ticks
            for (t in 0..12) {
                val deg = 224.0 + t * (92.0 / 12.0)
                val rad = deg * PI / 180.0
                val isRed = deg >= 286.0
                val major = t % 2 == 0
                val p1 = Offset(
                    pivot.x + (arcR * (if (major) 0.85f else 0.90f) * cos(rad)).toFloat(),
                    pivot.y + (arcR * (if (major) 0.85f else 0.90f) * sin(rad)).toFloat(),
                )
                val p2 = Offset(
                    pivot.x + (arcR * 1.03f * cos(rad)).toFloat(),
                    pivot.y + (arcR * 1.03f * sin(rad)).toFloat(),
                )
                drawLine(
                    if (isRed) Color(0xFFDC2626) else Color(0xFF1C1917),
                    p1,
                    p2,
                    strokeWidth = if (major) 2.2f else 1.2f,
                )
            }

            // Center printed "VU" meter card stamp
            drawText(
                vuStamp,
                Color(0xFF1C1917).copy(alpha = 0.72f),
                topLeft = Offset((size.width - vuStamp.size.width) * 0.5f, size.height * 0.46f),
            )

            // Floating translucent crimson peak-hold ghost needle
            if (peakLevel > level + 0.03f) {
                val pkDeg = 224f + peakLevel.coerceIn(0f, 1f) * 92f
                val pkRad = pkDeg * PI / 180.0
                val pkStart = Offset(pivot.x + (arcR * 0.72f * cos(pkRad)).toFloat(), pivot.y + (arcR * 0.72f * sin(pkRad)).toFloat())
                val pkTip = Offset(pivot.x + (arcR * 1.02f * cos(pkRad)).toFloat(), pivot.y + (arcR * 1.02f * sin(pkRad)).toFloat())
                drawLine(Color(0xFFDC2626).copy(alpha = 0.62f), pkStart, pkTip, strokeWidth = 1.8f, cap = StrokeCap.Round)
            }

            // Ballistic Needle + Cast Shadow on Backlit Card
            val needleDeg = 224f + level.coerceIn(0f, 1f) * 92f
            val nRad = needleDeg * PI / 180.0
            val tip = Offset(pivot.x + (arcR * 1.02f * cos(nRad)).toFloat(), pivot.y + (arcR * 1.02f * sin(nRad)).toFloat())
            drawLine(Color.Black.copy(alpha = 0.26f), pivot + Offset(3.2f, 2.2f), tip + Offset(3.2f, 2.2f), strokeWidth = 3.0f, cap = StrokeCap.Round)
            drawLine(Color(0xFF111114), pivot, tip, strokeWidth = 2.4f, cap = StrokeCap.Round)

            // Pivot jewel cover & recessed brass zero-adjust screw
            drawCircle(Color(0xFF1A1816), 9.5.dp.toPx(), pivot)
            drawCircle(Color(0xFFD97706), 3.dp.toPx(), Offset(pivot.x, size.height - 4.dp.toPx()))
        }

        // Curved Glass Bezel Reflection Overlay
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRecessedGlassReflection(cornerRadiusPx = 12.dp.toPx(), intensity = 0.85f)
        }

        // Channel Stamp & Crimson Peak Overload LED
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            Text(
                text = channel,
                color = Color(0xFF1C1917),
                fontFamily = FontFamily.Monospace,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (peakHot) Color(0xFFFF2E4C) else Color(0xFF5C282C))
                    .border(1.dp, Color(0xFF1C1917), CircleShape),
            )
        }
    }
}

// =================================================================================================
// 6. PHOTOREALISTIC CRT PHOSPHOR OSCILLOSCOPE & XY PHASE MONITOR (BOUNZE // OS-74)
// =================================================================================================

@Composable
fun BounzePhotorealCrtOscilloscopeStage(
    track: TrackEntity?,
    isPlaying: Boolean,
    leftVu: Float,
    rightVu: Float,
    reducedMotion: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    var phase by remember { mutableFloatStateOf(0f) }
    var prevPhase by remember { mutableFloatStateOf(0f) }
    var traceModeIdx by remember { mutableIntStateOf(0) } // 0 = WAVEFORM, 1 = XY PHASE, 2 = ENVELOPE
    var phosphorIdx by remember { mutableIntStateOf(0) }
    var timeDivStep by remember { mutableIntStateOf(2) } // 0..4 sweep speed
    var gainStep by remember { mutableIntStateOf(2) }    // 0..4 vertical gain
    val latestPlaying by rememberUpdatedState(isPlaying)
    val latestTimeStep by rememberUpdatedState(timeDivStep)

    val timeDivLabels = remember { listOf("0.5ms", "1ms", "2ms", "5ms", "10ms") }
    val timeDivSpeeds = remember { listOf(10.5f, 8.2f, 6.4f, 4.4f, 2.8f) }
    val gainLabels = remember { listOf("0.5V", "1V", "2V", "5V", "10V") }
    val gainScales = remember { listOf(0.58f, 0.78f, 1.00f, 1.24f, 1.45f) }

    val phosphors = remember {
        listOf(
            "P31 GREEN" to Color(0xFF39FF88),
            "P11 CYAN" to Color(0xFF00E5FF),
            "P1 AMBER" to Color(0xFFFFB020),
            "ACID LIME" to Color(0xFFCCFF00),
        )
    }

    LaunchedEffect(isPlaying, reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        var lastNs = 0L
        while (latestPlaying) {
            withFrameNanos { now ->
                if (lastNs != 0L) {
                    val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    prevPhase = phase
                    val speed = timeDivSpeeds[latestTimeStep]
                    phase = (phase + dt * speed) % 628f
                }
                lastNs = now
            }
        }
    }

    val (phosphorName, beamColor) = phosphors[phosphorIdx]
    val gainMul = gainScales[gainStep]
    val modeLabel = when (traceModeIdx) {
        1 -> "XY LISSAJOUS"
        2 -> "DUAL ENVELOPE"
        else -> "DUAL TRACE"
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF232833), Color(0xFF151820))))
            .border(2.8.dp, Color(0xFF090B0E), RoundedCornerShape(22.dp)),
    ) {
        // Recessed Instrument Corner Fasteners
        Canvas(modifier = Modifier.matchParentSize()) {
            val m = 9.dp.toPx()
            listOf(
                Offset(m, m),
                Offset(size.width - m, m),
                Offset(m, size.height - m),
                Offset(size.width - m, size.height - m),
            ).forEach { pt ->
                drawMachinedChassisScrew(pt, 3.0.dp.toPx(), slotted = false)
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            // Engraved Machined Laboratory Instrument Nameplate ("BOUNZE // OS-74")
            BounzeEngravedChassisBadge(
                modelCode = "BOUNZE // OS-74",
                specText = "100MHz \u00B7 DUAL-BEAM",
                pilotActive = isPlaying,
                pilotColor = beamColor,
            )

            // Curved Cathode-Ray Tube Screen with Graticule Sub-Ticks, Persistence Afterglow & Bloom
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(212.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF040A07))
                    .border(3.2.dp, Color(0xFF090B0E), RoundedCornerShape(18.dp))
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        traceModeIdx = (traceModeIdx + 1) % 3
                    },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val cx = w / 2f
                    val cy = h / 2f

                    // Illuminated laboratory graticule grid (10x8 divisions)
                    for (i in 1 until 10) {
                        val x = (i / 10f) * w
                        drawLine(beamColor.copy(alpha = if (i == 5) 0.24f else 0.10f), Offset(x, 0f), Offset(x, h), 1f)
                    }
                    for (j in 1 until 8) {
                        val y = (j / 8f) * h
                        drawLine(beamColor.copy(alpha = if (j == 4) 0.24f else 0.10f), Offset(0f, y), Offset(w, y), 1f)
                    }
                    // Precision center-axis sub-division calibration ticks (5 ticks per major div)
                    for (sx in 1 until 50) {
                        val x = (sx / 50f) * w
                        val tickH = if (sx % 5 == 0) 5.dp.toPx() else 2.5.dp.toPx()
                        drawLine(beamColor.copy(alpha = 0.24f), Offset(x, cy - tickH), Offset(x, cy + tickH), 1f)
                    }
                    for (sy in 1 until 40) {
                        val y = (sy / 40f) * h
                        val tickW = if (sy % 5 == 0) 5.dp.toPx() else 2.5.dp.toPx()
                        drawLine(beamColor.copy(alpha = 0.24f), Offset(cx - tickW, y), Offset(cx + tickW, y), 1f)
                    }

                    val ampL = ((0.16f + leftVu * 0.68f) * gainMul).coerceIn(0.10f, 0.92f)
                    val ampR = ((0.16f + rightVu * 0.68f) * gainMul).coerceIn(0.10f, 0.92f)
                    val freqMul = 0.72f + timeDivStep * 0.28f

                    fun buildTracePath(pPhase: Float, channelOffset: Float, amp: Float): Pair<Path, Offset> {
                        val path = Path()
                        var lastPt = Offset(cx, cy)
                        when (traceModeIdx) {
                            1 -> {
                                // XY Lissajous vector harmonic loop
                                val pts = 160
                                for (k in 0..pts) {
                                    val t = (k / pts.toFloat()) * (2f * PI.toFloat())
                                    val lx = cx + sin(t * 2f + pPhase) * cos(t + pPhase * 0.35f) * (w * 0.37f * ampL)
                                    val ly = cy + sin(t * 3f + pPhase * 1.25f) * (h * 0.39f * ampR)
                                    lastPt = Offset(lx, ly)
                                    if (k == 0) path.moveTo(lx, ly) else path.lineTo(lx, ly)
                                }
                            }
                            2 -> {
                                // Carrier-modulated dual stereo envelope
                                val pts = 110
                                for (k in 0..pts) {
                                    val frac = k / pts.toFloat()
                                    val x = frac * w
                                    val env = sin(frac * PI.toFloat())
                                    val carrier = sin(frac * 46f * freqMul + pPhase * 2.8f + channelOffset)
                                    val mod = 0.55f + 0.45f * cos(frac * 9f - pPhase * 1.2f)
                                    val y = cy + carrier * mod * env * (h * 0.40f * amp)
                                    lastPt = Offset(x, y)
                                    if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                }
                            }
                            else -> {
                                // Classic analog dual-channel time-domain waveform
                                val pts = 110
                                for (k in 0..pts) {
                                    val frac = k / pts.toFloat()
                                    val x = frac * w
                                    val env = sin(frac * PI.toFloat())
                                    val wave = (
                                        sin(frac * 18f * freqMul + pPhase * 2.2f + channelOffset) * 0.54f +
                                            sin(frac * 37f * freqMul - pPhase * 1.6f) * 0.28f +
                                            cos(frac * 9f * freqMul + pPhase * 0.9f) * 0.24f
                                        ) * env * (h * 0.40f * amp)
                                    val y = cy + wave
                                    lastPt = Offset(x, y)
                                    if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                }
                            }
                        }
                        return path to lastPt
                    }

                    // Phosphor persistence afterglow trail (previous frame ghost)
                    val (ghostTrace, _) = buildTracePath(prevPhase - 0.14f, 0f, ampL)
                    drawPath(ghostTrace, beamColor.copy(alpha = 0.14f), style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round))

                    // Secondary CH2 trace in Waveform / Envelope modes
                    if (traceModeIdx != 1) {
                        val (ch2Trace, _) = buildTracePath(phase, 1.55f, ampR * 0.78f)
                        drawPath(ch2Trace, beamColor.copy(alpha = 0.24f), style = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }

                    // Primary CH1 / XY trace with multi-pass additive phosphor bloom + white-hot core
                    val (mainTrace, beamSpot) = buildTracePath(phase, 0f, ampL)
                    drawPath(mainTrace, beamColor.copy(alpha = 0.22f), style = Stroke(width = 11.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(mainTrace, beamColor.copy(alpha = 0.58f), style = Stroke(width = 4.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(mainTrace, Color.White.copy(alpha = 0.94f), style = Stroke(width = 1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round))

                    // Glowing cathode electron impact head spot
                    if (isPlaying) {
                        drawCircle(
                            Brush.radialGradient(
                                listOf(Color.White, beamColor.copy(alpha = 0.55f), Color.Transparent),
                                beamSpot,
                                12f,
                            ),
                            12f,
                            beamSpot,
                        )
                    }

                    // Subtle CRT aperture scanlines
                    var yScan = 0f
                    while (yScan < h) {
                        drawLine(Color.Black.copy(alpha = 0.22f), Offset(0f, yScan), Offset(w, yScan), 1f)
                        yScan += 4f
                    }

                    // Curved glass bezel vignette & Fresnel glass glare
                    drawRect(
                        Brush.radialGradient(
                            listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.66f)),
                            center = Offset(cx, cy),
                            radius = (size.maxDimension * 0.62f).coerceAtLeast(1f),
                        ),
                    )
                    drawRecessedGlassReflection(cornerRadiusPx = 18.dp.toPx(), intensity = 0.72f)
                }

                // Crisp top-left & top-right CRT telemetry overlays
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = "$modeLabel \u00B7 $phosphorName",
                        color = beamColor,
                        fontFamily = tokens.monoFont,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${timeDivLabels[timeDivStep]} \u00B7 ${gainLabels[gainStep]}",
                        color = beamColor.copy(alpha = 0.80f),
                        fontFamily = tokens.monoFont,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (!track?.title.isNullOrBlank()) {
                    Text(
                        text = track?.title.orEmpty(),
                        color = beamColor.copy(alpha = 0.72f),
                        fontFamily = tokens.monoFont,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }
            }

            // Hardware Oscilloscope Front-Panel Rotary Knobs & Mechanical Function Keys
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0E1118))
                    .border(1.6.dp, Color(0xFF283040), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                BounzeTactileDetentKnob(
                    label = "TIME/DIV",
                    valueText = timeDivLabels[timeDivStep],
                    stepIndex = timeDivStep,
                    stepCount = timeDivLabels.size,
                    accentColor = beamColor,
                    knobSize = 40.dp,
                    onStepChange = { timeDivStep = it },
                )
                BounzeTactileDetentKnob(
                    label = "V/DIV",
                    valueText = gainLabels[gainStep],
                    stepIndex = gainStep,
                    stepCount = gainLabels.size,
                    accentColor = beamColor,
                    knobSize = 40.dp,
                    onStepChange = { gainStep = it },
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (traceModeIdx == 0) Color(0xFFCCFF00) else Color(0xFF232836))
                                .border(1.5.dp, Color(0xFF090B0E), RoundedCornerShape(8.dp))
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    traceModeIdx = 0
                                }
                                .padding(vertical = 7.dp, horizontal = 4.dp),
                        ) {
                            Text(
                                text = "WAVE",
                                color = if (traceModeIdx == 0) Color(0xFF111114) else Color(0xFFE2E8F0),
                                fontFamily = tokens.monoFont,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (traceModeIdx == 1) Color(0xFFCCFF00) else Color(0xFF232836))
                                .border(1.5.dp, Color(0xFF090B0E), RoundedCornerShape(8.dp))
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    traceModeIdx = 1
                                }
                                .padding(vertical = 7.dp, horizontal = 4.dp),
                        ) {
                            Text(
                                text = "XY",
                                color = if (traceModeIdx == 1) Color(0xFF111114) else Color(0xFFE2E8F0),
                                fontFamily = tokens.monoFont,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (traceModeIdx == 2) Color(0xFFCCFF00) else Color(0xFF232836))
                                .border(1.5.dp, Color(0xFF090B0E), RoundedCornerShape(8.dp))
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    traceModeIdx = 2
                                }
                                .padding(vertical = 7.dp, horizontal = 4.dp),
                        ) {
                            Text(
                                text = "ENV",
                                color = if (traceModeIdx == 2) Color(0xFF111114) else Color(0xFFE2E8F0),
                                fontFamily = tokens.monoFont,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(beamColor)
                                .border(1.5.dp, Color(0xFF090B0E), RoundedCornerShape(8.dp))
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    phosphorIdx = (phosphorIdx + 1) % phosphors.size
                                }
                                .padding(vertical = 7.dp, horizontal = 4.dp),
                        ) {
                            Text(
                                text = phosphorName.substringBefore(" "),
                                color = Color(0xFF111114),
                                fontFamily = tokens.monoFont,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
