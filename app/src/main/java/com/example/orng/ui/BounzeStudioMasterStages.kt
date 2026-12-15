package com.example.orng.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import kotlin.math.sin

private fun stageAccentColor(track: TrackEntity?, fallback: Color = Color(0xFFCCFF00)): Color {
    val hex = track?.artAccentColorHex?.trim().orEmpty()
    if (hex.isBlank()) return fallback
    return runCatching {
        Color(android.graphics.Color.parseColor(if (hex.startsWith("#")) hex else "#$hex"))
    }.getOrDefault(fallback)
}

private fun stageSeedColor(track: TrackEntity?, fallback: Color = Color(0xFF2B3042)): Color {
    val hex = track?.artSeedColorHex?.trim().orEmpty()
    if (hex.isBlank()) return fallback
    return runCatching {
        Color(android.graphics.Color.parseColor(if (hex.startsWith("#")) hex else "#$hex"))
    }.getOrDefault(fallback)
}

@Composable
private fun StageArtImage(
    track: TrackEntity?,
    fallbackColor: Color,
    cornerRadius: Dp = 10.dp,
    borderColor: Color = Color(0xFF111114),
    borderWidth: Dp = 1.6.dp,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(shape)
            .background(fallbackColor)
            .border(borderWidth, borderColor, shape)
    ) {
        if (!track?.artUri.isNullOrBlank()) {
            AsyncImage(
                model = track?.artUri,
                contentDescription = track?.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(28.dp))
        }
    }
}

@Composable
private fun StudioStageChassis(
    bgBrush: Brush,
    borderColor: Color = Color(0xFF111114),
    cornerRadius: Dp = 22.dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(modifier = modifier.fillMaxSize().padding(end = 3.dp, bottom = 3.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 3.5.dp, y = 3.5.dp)
                .clip(shape)
                .background(Color(0xFF0A0B0F))
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(bgBrush)
                .border(2.2.dp, borderColor, shape),
            content = content
        )
    }
}

@Composable
private fun rememberSpinAngle(isPlaying: Boolean, degPerSec: Float): Float {
    var angle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying, degPerSec) {
        var lastNs = 0L
        while (isPlaying) {
            withFrameNanos { now ->
                if (lastNs != 0L) {
                    val dt = (now - lastNs) / 1_000_000_000f
                    angle = (angle + dt * degPerSec) % 360f
                }
                lastNs = now
            }
        }
    }
    return angle
}

// ==============================================================================
// 1. RETRO RADIO — Braun / Tivoli Walnut & Matte Graphite Hi-Fi Tuner
// ==============================================================================
@Composable
fun StudioBraunRadioStage(
    track: TrackEntity?,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    bpm: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val bass = telemetry.bassEnergy.coerceIn(0f, 1f)
    val mid = telemetry.midEnergy.coerceIn(0f, 1f)
    val needlePos by animateFloatAsState(
        targetValue = if (isPlaying) (0.28f + mid * 0.56f + bass * 0.14f).coerceIn(0.12f, 0.92f) else 0.24f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 220f),
        label = "radio_needle"
    )

    StudioStageChassis(
        bgBrush = Brush.verticalGradient(listOf(Color(0xFF5A3B24), Color(0xFF3E2616), Color(0xFF29180E))),
        modifier = modifier
    ) {
        // Inner anodized dark-champagne aluminum faceplate inset inside walnut wood cabinet
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(11.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF20222A), Color(0xFF15171D))))
                .border(1.5.dp, Color(0x55E2E8F0), RoundedCornerShape(15.dp))
                .padding(14.dp)
        ) {
            // Top warm backlit glass FM frequency tuning window
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF2A2116), Color(0xFF1D160E))))
                    .border(1.6.dp, Color(0xFF0A0B0E), RoundedCornerShape(10.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
                    val w = size.width
                    val h = size.height
                    // Warm amber backlight glow
                    drawRect(
                        brush = Brush.horizontalGradient(
                            listOf(Color(0x22FFB703), Color(0x55FFD166), Color(0x22FFB703))
                        )
                    )
                    // Crisp horizontal frequency rail & precision ticks
                    drawLine(Color(0x99FDE68A), Offset(0f, h * 0.62f), Offset(w, h * 0.62f), strokeWidth = 1.6f)
                    for (i in 0..24) {
                        val x = (i / 24f) * w
                        val tall = i % 4 == 0
                        drawLine(
                            Color(if (tall) 0xFFFDE68A else 0x88FDE68A),
                            Offset(x, h * if (tall) 0.30f else 0.45f),
                            Offset(x, h * 0.62f),
                            strokeWidth = if (tall) 2.0f else 1.2f
                        )
                    }
                    // Glowing vermilion tuning needle
                    val nx = w * needlePos
                    drawLine(Color(0x66FF4D4D), Offset(nx, 0f), Offset(nx, h), strokeWidth = 7f, cap = StrokeCap.Round)
                    drawLine(Color(0xFFFF3B30), Offset(nx, 2f), Offset(nx, h - 2f), strokeWidth = 2.6f, cap = StrokeCap.Round)
                }
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    listOf("88", "92", "96", "100", "104", "108 MHz").forEach { freq ->
                        Text(freq, color = Color(0xFFFDE68A).copy(alpha = 0.85f), fontFamily = tokens.monoFont, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Middle: Machined Perforated Braun Speaker Grille + Crisp Framed Album Cover Window
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                // Circular perforated aluminum speaker grille with subtle bass diaphragm glow
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF101218))
                        .border(1.4.dp, Color(0x33FFFFFF), RoundedCornerShape(14.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.5f
                        val maxR = size.minDimension * 0.46f
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color(0xFFFFB703).copy(alpha = 0.14f + bass * 0.28f), Color.Transparent),
                                center = Offset(cx, cy),
                                radius = maxR * (0.85f + bass * 0.20f)
                            ),
                            radius = maxR,
                            center = Offset(cx, cy)
                        )
                        val rows = 9
                        val step = size.minDimension / (rows + 1)
                        for (r in 1..rows) {
                            for (c in 1..rows) {
                                val px = c * step
                                val py = r * step
                                val dist = kotlin.math.hypot((px - cx).toDouble(), (py - cy).toDouble()).toFloat()
                                if (dist <= maxR) {
                                    drawCircle(Color(0xFF07080B), radius = step * 0.25f, center = Offset(px, py))
                                    drawCircle(Color(0x28FFFFFF), radius = step * 0.25f, center = Offset(px, py), style = Stroke(0.8f))
                                }
                            }
                        }
                    }
                }

                // Right column: Crisp Cover Art + Twin Knurled Brushed Aluminum Rotary Dials
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                ) {
                    StageArtImage(
                        track = track,
                        fallbackColor = stageSeedColor(track),
                        cornerRadius = 12.dp,
                        borderColor = Color(0x66FFFFFF),
                        modifier = Modifier.weight(1f).aspectRatio(1f)
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf("VOL" to (45f + bass * 110f), "TUNE" to (needlePos * 260f)).forEach { (lbl, deg) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Canvas(modifier = Modifier.size(38.dp)) {
                                    val c = Offset(size.width / 2f, size.height / 2f)
                                    val r = size.minDimension * 0.46f
                                    drawCircle(Color(0x99000000), r + 1.5f, c + Offset(1.5f, 2f))
                                    drawCircle(
                                        brush = Brush.sweepGradient(
                                            listOf(Color(0xFFE5E7EB), Color(0xFF6B7280), Color(0xFFF9FAFB), Color(0xFF4B5563), Color(0xFFE5E7EB)),
                                            center = c
                                        ),
                                        radius = r,
                                        center = c
                                    )
                                    drawCircle(Color(0xFF1F222A), r * 0.72f, c)
                                    val rad = (deg - 135f) * (PI / 180.0)
                                    drawLine(
                                        Color(0xFFFFB703),
                                        Offset(c.x + (r * 0.25f * cos(rad)).toFloat(), c.y + (r * 0.25f * sin(rad)).toFloat()),
                                        Offset(c.x + (r * 0.66f * cos(rad)).toFloat(), c.y + (r * 0.66f * sin(rad)).toFloat()),
                                        strokeWidth = 2.4f,
                                        cap = StrokeCap.Round
                                    )
                                }
                                Text(lbl, color = Color(0xFF9CA3AF), fontFamily = tokens.monoFont, fontSize = 8.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            }

            // Bottom engraved model plate
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("BOUNZE MODEL-T3 STEREO", color = Color(0xFF94A3B8), fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                Text(if (isPlaying) "FM STEREO · $bpm BPM" else "STANDBY", color = if (isPlaying) Color(0xFFCCFF00) else Color(0xFF64748B), fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

// ==============================================================================
// 2. REEL-TO-REEL — Revox B77 Brushed Aluminum Studio Master Tape Deck
// ==============================================================================
@Composable
fun StudioReelToReelStage(
    track: TrackEntity?,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    bpm: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val spin = rememberSpinAngle(isPlaying, degPerSec = 52f)
    val leftVu by animateFloatAsState(if (isPlaying) (0.25f + telemetry.bassEnergy * 0.70f).coerceIn(0.1f, 0.95f) else 0.08f, spring(0.6f, 220f), label = "r2r_l")
    val rightVu by animateFloatAsState(if (isPlaying) (0.22f + telemetry.midEnergy * 0.72f).coerceIn(0.1f, 0.95f) else 0.08f, spring(0.6f, 220f), label = "r2r_r")

    StudioStageChassis(
        bgBrush = Brush.verticalGradient(listOf(Color(0xFFDCE1E9), Color(0xFFB7BFC9), Color(0xFF959EA9))),
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxSize().padding(14.dp)
        ) {
            // Top Dual 3-Spoke Precision Metallic NAB Reels
            Box(modifier = Modifier.fillMaxWidth().weight(1.15f)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val reelR = minOf(w * 0.255f, h * 0.45f)
                    val leftC = Offset(w * 0.26f, h * 0.46f)
                    val rightC = Offset(w * 0.74f, h * 0.46f)

                    // Dark magnetic tape ribbon threaded down across chrome tension rollers
                    val rollerL = Offset(w * 0.14f, h * 0.90f)
                    val rollerR = Offset(w * 0.86f, h * 0.90f)
                    val tapePath = Path().apply {
                        moveTo(leftC.x - reelR * 0.72f, leftC.y + reelR * 0.42f)
                        lineTo(rollerL.x, rollerL.y)
                        lineTo(rollerR.x, rollerR.y)
                        lineTo(rightC.x + reelR * 0.72f, rightC.y + reelR * 0.42f)
                    }
                    drawPath(tapePath, Color(0xFF2A1E17), style = Stroke(width = 3.2f, join = StrokeJoin.Round))

                    // Stainless tension rollers
                    listOf(rollerL, rollerR).forEach { rc ->
                        drawCircle(Color(0xFF1F242D), 9.dp.toPx(), rc)
                        drawCircle(Color(0xFFE2E8F0), 6.dp.toPx(), rc)
                        drawCircle(Color(0xFF334155), 2.5.dp.toPx(), rc)
                    }

                    // Draw precision 3-spoke NAB reel
                    fun drawNabReel(center: Offset, angleDeg: Float, tapeFill: Float) {
                        // Drop shadow
                        drawCircle(Color(0x55000000), reelR + 2f, center + Offset(3f, 5f))
                        // Magnetic tape pack behind flange
                        drawCircle(Color(0xFF281D16), reelR * tapeFill, center)
                        // Machined silver aluminum flange
                        drawCircle(
                            brush = Brush.sweepGradient(
                                listOf(Color(0xFFF8FAFC), Color(0xFF94A3B8), Color(0xFFE2E8F0), Color(0xFF64748B), Color(0xFFF8FAFC)),
                                center = center
                            ),
                            radius = reelR,
                            center = center
                        )
                        drawCircle(Color(0xFF1E242D), reelR, center, style = Stroke(2.2f))

                        // 3 authentic trapezoidal NAB cutout windows showing dark magnetic tape beneath
                        rotate(angleDeg, pivot = center) {
                            for (k in 0..2) {
                                rotate(k * 120f, pivot = center) {
                                    val cut = Path().apply {
                                        moveTo(center.x - reelR * 0.14f, center.y - reelR * 0.36f)
                                        lineTo(center.x + reelR * 0.14f, center.y - reelR * 0.36f)
                                        lineTo(center.x + reelR * 0.27f, center.y - reelR * 0.84f)
                                        lineTo(center.x - reelR * 0.27f, center.y - reelR * 0.84f)
                                        close()
                                    }
                                    drawPath(cut, Color(0xFF1C140F))
                                    drawPath(cut, Color(0x88000000), style = Stroke(1.6f))
                                }
                            }
                            // Center NAB locking hub + 3 screws
                            drawCircle(Color(0xFF151820), reelR * 0.26f, center)
                            drawCircle(Color(0xFFE2E8F0), reelR * 0.13f, center)
                            drawCircle(Color(0xFF111114), reelR * 0.06f, center)
                        }
                    }

                    drawNabReel(leftC, spin, 0.90f)
                    drawNabReel(rightC, spin * 1.06f + 42f, 0.78f)
                }
            }

            // Lower Dark Anodized Head Block + Centered Album Cover + Dual Warm VU Meters
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Color(0xFF161820))
                    .border(1.8.dp, Color(0xFF0A0B0E), RoundedCornerShape(13.dp))
                    .padding(10.dp)
            ) {
                MiniWarmVuBox(level = leftVu, label = "L", modifier = Modifier.weight(1f).fillMaxHeight())
                StageArtImage(
                    track = track,
                    fallbackColor = stageSeedColor(track),
                    cornerRadius = 9.dp,
                    borderColor = Color(0x88E2E8F0),
                    modifier = Modifier.size(66.dp)
                )
                MiniWarmVuBox(level = rightVu, label = "R", modifier = Modifier.weight(1f).fillMaxHeight())
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
            ) {
                Text("REVOX MASTER · 15 IPS", color = Color(0xFF1E293B), fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                Text(if (isPlaying) "PLAYING · $bpm BPM" else "PAUSED", color = Color(0xFF0F172A), fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
private fun MiniWarmVuBox(level: Float, label: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFFFF3C4), Color(0xFFFDE08D))))
            .border(1.4.dp, Color(0xFF090A0D), RoundedCornerShape(8.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            val w = size.width
            val h = size.height
            val pivot = Offset(w * 0.5f, h * 1.08f)
            val rad = minOf(w * 0.54f, h * 0.90f)
            drawArc(Color(0xFF374151), startAngle = 215f, sweepAngle = 72f, useCenter = false, topLeft = Offset(pivot.x - rad, pivot.y - rad), size = Size(rad * 2, rad * 2), style = Stroke(2.2f))
            drawArc(Color(0xFFDC2626), startAngle = 287f, sweepAngle = 38f, useCenter = false, topLeft = Offset(pivot.x - rad, pivot.y - rad), size = Size(rad * 2, rad * 2), style = Stroke(2.8f))
            val needleDeg = -46f + (level.coerceIn(0f, 1f) * 92f)
            val a = (needleDeg - 90f) * (PI / 180.0)
            drawLine(
                Color(0xFF111114),
                pivot,
                Offset(pivot.x + (rad * 0.96f * cos(a)).toFloat(), pivot.y + (rad * 0.96f * sin(a)).toFloat()),
                strokeWidth = 2.2f,
                cap = StrokeCap.Round
            )
            drawCircle(Color(0xFF111114), 4f, pivot)
        }
        Text(
            text = "VU $label",
            color = Color(0xFF1F2937),
            fontFamily = FontFamily.Monospace,
            fontSize = 7.5.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 5.dp, vertical = 2.dp)
        )
    }
}

// ==============================================================================
// 3. BOOMBOX — Brushed Titanium Twin-Woofer Stereo Ghettoblaster
// ==============================================================================
@Composable
fun StudioHiFiBoomboxStage(
    track: TrackEntity?,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val bass = if (isPlaying) telemetry.bassEnergy.coerceIn(0f, 1f) else 0f
    val coneScale by animateFloatAsState(1f + bass * 0.085f, spring(0.45f, 450f), label = "bb_cone")
    val accent = stageAccentColor(track, Color(0xFFCCFF00))

    StudioStageChassis(
        bgBrush = Brush.verticalGradient(listOf(Color(0xFF3A3F4B), Color(0xFF20232C), Color(0xFF14161D))),
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxSize().padding(13.dp)
        ) {
            // Top Chrome Carry Bridge + 12-Segment Live Stereo Peak LED Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0E1016))
                    .border(1.4.dp, Color(0x44FFFFFF), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text("M90 HI-FI", color = Color(0xFFE2E8F0), fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f).height(10.dp)) {
                    val lit = ((telemetry.overallEnergy.coerceIn(0f, 1f) * 12f).toInt()).coerceIn(if (isPlaying) 2 else 0, 12)
                    for (i in 0 until 12) {
                        val on = i < lit
                        val col = when {
                            i >= 10 -> Color(0xFFFF3B30)
                            i >= 7 -> Color(0xFFFFD60A)
                            else -> Color(0xFFCCFF00)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (on) col else Color(0xFF232734))
                        )
                    }
                }
            }

            // Middle: Twin Realistic Ribbed Woofers flanking Center Illuminated Album Deck Bay
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp)
            ) {
                WooferConeDriver(coneScale = coneScale, ringAccent = accent, modifier = Modifier.weight(1f).aspectRatio(1f))
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(0.95f)
                ) {
                    StageArtImage(
                        track = track,
                        fallbackColor = stageSeedColor(track),
                        cornerRadius = 11.dp,
                        borderColor = Color(0x99FFFFFF),
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                    )
                    Text(
                        text = track?.title.orEmpty().uppercase(Locale.US),
                        color = Color.White,
                        fontFamily = tokens.monoFont,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                WooferConeDriver(coneScale = coneScale, ringAccent = accent, modifier = Modifier.weight(1f).aspectRatio(1f))
            }

            // Bottom Chrome Tactile Deck Keys
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().height(22.dp)) {
                listOf("REC", "REW", "PLAY", "FF", "STOP", "EJECT").forEach { key ->
                    val isPlayKey = key == "PLAY" && isPlaying
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(5.dp))
                            .background(
                                Brush.verticalGradient(
                                    if (isPlayKey) listOf(Color(0xFFCCFF00), Color(0xFF99CC00))
                                    else listOf(Color(0xFFE2E8F0), Color(0xFF94A3B8))
                                )
                            )
                            .border(1.2.dp, Color(0xFF111114), RoundedCornerShape(5.dp))
                    ) {
                        Text(key, color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 7.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}

@Composable
private fun WooferConeDriver(coneScale: Float, ringAccent: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.48f
        // Brushed chrome outer trim ring
        drawCircle(
            brush = Brush.sweepGradient(listOf(Color(0xFFF8FAFC), Color(0xFF64748B), Color(0xFFE2E8F0), Color(0xFF475569), Color(0xFFF8FAFC)), center = c),
            radius = r,
            center = c
        )
        // Rubber surround
        drawCircle(Color(0xFF0E1015), r * 0.90f, c)
        // Animated ribbed paper cone
        val cr = r * 0.78f * coneScale.coerceIn(0.95f, 1.09f)
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFF333845), Color(0xFF181B24), Color(0xFF0B0D12)), center = c, radius = cr),
            radius = cr,
            center = c
        )
        for (i in 1..4) {
            drawCircle(Color(0x33FFFFFF), cr * (0.38f + i * 0.13f), c, style = Stroke(1.2f))
        }
        // Metallic center dust cap
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFCBD5E1), Color(0xFF334155), Color(0xFF0F172A)), center = c - Offset(cr * 0.10f, cr * 0.10f), radius = cr * 0.34f),
            radius = cr * 0.28f,
            center = c
        )
        drawCircle(ringAccent.copy(alpha = 0.55f), r * 0.93f, c, style = Stroke(1.6f))
    }
}

// ==============================================================================
// 4. DRUM MACHINE — Akai MPC / OP-1 Field Anodized Studio Sampler
// ==============================================================================
@Composable
fun StudioSamplerDeckStage(
    track: TrackEntity?,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    bpm: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    var tappedPad by remember { mutableIntStateOf(-1) }
    val bands = telemetry.frequencyBands

    StudioStageChassis(
        bgBrush = Brush.verticalGradient(listOf(Color(0xFF252832), Color(0xFF161820))),
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize().padding(14.dp)
        ) {
            // Top OLED Display with Album Thumbnail + 20-Bar Live FFT + 4 Color-Coded OP-1 Encoders
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().height(76.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(11.dp))
                        .background(Color(0xFF090B10))
                        .border(1.6.dp, Color(0xFF334155), RoundedCornerShape(11.dp))
                        .padding(8.dp)
                ) {
                    StageArtImage(track = track, fallbackColor = stageSeedColor(track), cornerRadius = 7.dp, modifier = Modifier.size(56.dp))
                    Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.weight(1f).fillMaxHeight()) {
                        Text("${bpm} BPM · ${track?.codec?.ifBlank { "STUDIO" } ?: "STUDIO"}", color = Color(0xFFCCFF00), fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black, maxLines = 1)
                        Canvas(modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 4.dp)) {
                            val count = 18
                            val gap = 3f
                            val bw = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
                            for (i in 0 until count) {
                                val raw = if (bands.isNotEmpty()) bands[(i * bands.size) / count] else (if (isPlaying) 0.25f else 0.08f)
                                val bh = (size.height * raw.coerceIn(0.10f, 1f))
                                drawRoundRect(
                                    color = if (i % 3 == 0) Color(0xFF7CD4FF) else Color(0xFFCCFF00),
                                    topLeft = Offset(i * (bw + gap), size.height - bh),
                                    size = Size(bw, bh),
                                    cornerRadius = CornerRadius(2f, 2f)
                                )
                            }
                        }
                    }
                }
                // 4 OP-1 Style Color-Coded Encoders (2x2 stack)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(Color(0xFF7CD4FF) to Color(0xFFCCFF00), Color(0xFFFF9DE2) to Color(0xFFFFE66D)).forEach { (c1, c2) ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(c1, c2).forEach { col ->
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(col)
                                        .border(1.8.dp, Color(0xFF0A0B0F), CircleShape)
                                ) {
                                    Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF14161D)))
                                }
                            }
                        }
                    }
                }
            }

            // 4x4 Recessed Silicone Velocity Pad Matrix
            val padColors = listOf(Color(0xFFCCFF00), Color(0xFF7CD4FF), Color(0xFFFF9DE2), Color(0xFFFFE66D))
            Column(verticalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                for (r in 0 until 4) {
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                        for (c in 0 until 4) {
                            val idx = r * 4 + c
                            val energy = if (bands.isNotEmpty()) bands[(idx * bands.size) / 16].coerceIn(0f, 1f)
                            else if (isPlaying) telemetry.overallEnergy.coerceIn(0f, 1f) else 0f
                            val isLit = (isPlaying && energy > 0.34f) || tappedPad == idx
                            val padAccent = padColors[r]
                            Box(
                                contentAlignment = Alignment.BottomEnd,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (isLit) padAccent else Color(0xFF2C303D))
                                    .border(
                                        width = if (isLit) 2.dp else 1.4.dp,
                                        color = if (isLit) Color.White.copy(alpha = 0.85f) else Color(0xFF0E1016),
                                        shape = RoundedCornerShape(9.dp)
                                    )
                                    .clickable { tappedPad = if (tappedPad == idx) -1 else idx }
                                    .padding(5.dp)
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%02d", idx + 1),
                                    color = if (isLit) Color(0xFF111114) else Color(0xFF64748B),
                                    fontFamily = tokens.monoFont,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==============================================================================
// 5. CRT MONITOR — Sony PVM-14M4U Broadcast Reference Monitor
// ==============================================================================
@Composable
fun StudioTrinitronCrtStage(
    track: TrackEntity?,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    bpm: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val pulse = if (isPlaying) telemetry.beatPulse.coerceIn(0f, 1f) else 0f

    StudioStageChassis(
        bgBrush = Brush.verticalGradient(listOf(Color(0xFF2A2D35), Color(0xFF1B1D24), Color(0xFF13151B))),
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize().padding(14.dp)
        ) {
            // Deep Recessed Curved Aperture-Grille Glass CRT Tube
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF050608))
                    .border(3.5.dp, Color(0xFF0A0B0F), RoundedCornerShape(22.dp))
            ) {
                if (!track?.artUri.isNullOrBlank()) {
                    AsyncImage(
                        model = track?.artUri,
                        contentDescription = track?.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                // Authentic subtle PVM scanlines + curved CRT phosphor glass glare + corner vignette
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    var y = 0f
                    while (y < h) {
                        drawLine(Color.Black.copy(alpha = 0.24f), Offset(0f, y), Offset(w, y), strokeWidth = 1.4f)
                        y += 4.5f
                    }
                    // Curved glass highlight along upper-left bevel
                    val glare = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(w * 0.55f, 0f)
                        lineTo(w * 0.16f, h * 0.42f)
                        lineTo(0f, h * 0.30f)
                        close()
                    }
                    drawPath(glare, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.16f), Color.Transparent)))
                    drawRect(
                        brush = Brush.radialGradient(
                            0.65f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.52f),
                            center = Offset(w / 2f, h / 2f),
                            radius = maxOf(w, h) * 0.68f
                        )
                    )
                }
                // Crisp Green Phosphor Broadcast OSD (top-right)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xAA05070A))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isPlaying) "CH 01 · STEREO · $bpm BPM" else "CH 01 · PAUSE",
                        color = Color(0xFF4ADE80),
                        fontFamily = tokens.monoFont,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            // Bottom Sony PVM Control Chin (Tally LED + Model Plate + Tactile Switches)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (isPlaying) Color(0xFFFF3B30).copy(alpha = 0.7f + pulse * 0.3f) else Color(0xFF475569))
                    )
                    Text("PVM-14M4U · TRINITRON", color = Color(0xFFCBD5E1), fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    repeat(4) { i ->
                        Box(
                            modifier = Modifier
                                .size(width = 16.dp, height = 10.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (i == 0 && isPlaying) Color(0xFFCCFF00) else Color(0xFF3F4554))
                                .border(1.dp, Color(0xFF0A0B0F), RoundedCornerShape(3.dp))
                        )
                    }
                }
            }
        }
    }
}

// ==============================================================================
// 6. HOLO PHOTOCARD — Collector Museum Lenticular Iridescent Card
// ==============================================================================
@Composable
fun StudioHoloPhotocardStage(
    track: TrackEntity?,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val inf = rememberInfiniteTransition(label = "holo_foil")
    val sweep by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Reverse),
        label = "holo_sweep"
    )
    val tiltDeg = if (isPlaying) ((sweep - 0.5f) * 6.5f) else 0f

    StudioStageChassis(
        bgBrush = Brush.radialGradient(listOf(stageSeedColor(track, Color(0xFF1F2333)).copy(alpha = 0.85f), Color(0xFF0C0D12))),
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize().padding(18.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(0.72f)
                    .graphicsLayer {
                        rotationZ = -2.2f + tiltDeg * 0.35f
                        rotationY = tiltDeg * 1.4f
                        cameraDistance = 14f * density
                    }
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF14161E))
                    .border(
                        width = 2.6.dp,
                        brush = Brush.linearGradient(
                            listOf(Color(0xFFFF9DE2), Color(0xFF7CD4FF), Color(0xFFCCFF00), Color(0xFFFFE66D), Color(0xFFFF9DE2))
                        ),
                        shape = RoundedCornerShape(18.dp)
                    )
            ) {
                if (!track?.artUri.isNullOrBlank()) {
                    AsyncImage(
                        model = track?.artUri,
                        contentDescription = track?.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                // Iridescent prismatic holo foil sweep
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val bandX = -w * 0.4f + sweep * w * 1.8f
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0x367CD4FF),
                                Color(0x48FF9DE2),
                                Color(0x42CCFF00),
                                Color.Transparent
                            ),
                            start = Offset(bandX - w * 0.35f, 0f),
                            end = Offset(bandX + w * 0.35f, h)
                        )
                    )
                }
                // Sleek bottom glass foil edition strip
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE60B0C11))))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text("EDITION № 001 · FOIL", color = Color(0xFFCCFF00), fontFamily = tokens.monoFont, fontSize = 8.sp, fontWeight = FontWeight.Black)
                    Text(track?.title.orEmpty(), color = Color.White, fontFamily = tokens.displayFont, fontSize = 14.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track?.artist.orEmpty(), color = Color(0xFFCBD5E1), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

// ==============================================================================
// 7. POLAROID — Archival Instant Film Print on Dark Gallery Mat
// ==============================================================================
@Composable
fun StudioInstantFilmStage(
    track: TrackEntity?,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val sway by animateFloatAsState(if (isPlaying) -2.4f + telemetry.beatPulse * 1.2f else -2.4f, spring(0.6f, 180f), label = "pol_sway")

    StudioStageChassis(
        bgBrush = Brush.radialGradient(listOf(stageSeedColor(track, Color(0xFF28262C)).copy(alpha = 0.72f), Color(0xFF111115))),
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(18.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(0.82f)
                    .rotate(sway)
                    .padding(end = 4.dp, bottom = 5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 5.dp, y = 7.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xAA040507))
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFF6F2E9))
                        .border(1.4.dp, Color(0xFFD6CEC0), RoundedCornerShape(6.dp))
                        .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(0xFF16161A))
                    ) {
                        if (!track?.artUri.isNullOrBlank()) {
                            AsyncImage(model = track?.artUri, contentDescription = track?.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        }
                        // Glossy emulsion light reflection
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.14f), Color.Transparent, Color.Black.copy(alpha = 0.16f))))
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = track?.title.orEmpty(),
                        color = Color(0xFF1A1918),
                        fontFamily = FontFamily.Serif,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track?.artist.orEmpty(),
                        color = Color(0xFF57534E),
                        fontFamily = tokens.monoFont,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// ==============================================================================
// 8. HANDHELD DMG — Analogue Pocket Precision Aluminum Handheld
// ==============================================================================
@Composable
fun StudioPocketSynthStage(
    track: TrackEntity?,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    bpm: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val bands = telemetry.frequencyBands

    StudioStageChassis(
        bgBrush = Brush.verticalGradient(listOf(Color(0xFFE7E5DD), Color(0xFFD4D0C5))),
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxSize().padding(14.dp)
        ) {
            // Recessed Dark Glass Pocket Bezel + High-Contrast Backlit LCD
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF1A1D24))
                    .border(2.dp, Color(0xFF0A0B0F), RoundedCornerShape(14.dp))
                    .padding(10.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF9BBC0F))
                        .border(1.6.dp, Color(0xFF0F380F), RoundedCornerShape(8.dp))
                        .padding(10.dp)
                ) {
                    StageArtImage(
                        track = track,
                        fallbackColor = Color(0xFF306230),
                        cornerRadius = 6.dp,
                        borderColor = Color(0xFF0F380F),
                        modifier = Modifier.fillMaxHeight().aspectRatio(1f)
                    )
                    Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.weight(1f).fillMaxHeight()) {
                        Column {
                            Text("DMG-01 HI-FI", color = Color(0xFF0F380F), fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                            Text(track?.title.orEmpty(), color = Color(0xFF0F380F), fontFamily = tokens.monoFont, fontSize = 11.5.sp, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Canvas(modifier = Modifier.fillMaxWidth().height(42.dp)) {
                            val cols = 10
                            val gap = 3f
                            val bw = ((size.width - gap * (cols - 1)) / cols).coerceAtLeast(3f)
                            for (i in 0 until cols) {
                                val v = if (bands.isNotEmpty()) bands[(i * bands.size) / cols].coerceIn(0.12f, 1f) else if (isPlaying) 0.35f else 0.14f
                                val blocks = (v * 6).toInt().coerceIn(1, 6)
                                val bh = (size.height - 10f) / 6f
                                for (b in 0 until blocks) {
                                    drawRect(
                                        color = Color(0xFF0F380F),
                                        topLeft = Offset(i * (bw + gap), size.height - (b + 1) * (bh + 1.5f)),
                                        size = Size(bw, bh)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Tactile Cross D-Pad + Angled Berry A/B Actuators
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp, start = 6.dp, end = 6.dp)
            ) {
                // Precision Cross D-Pad
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(54.dp)) {
                    Box(Modifier.width(50.dp).height(17.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF1F222A)).border(1.4.dp, Color(0xFF0A0B0F), RoundedCornerShape(4.dp)))
                    Box(Modifier.width(17.dp).height(50.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF1F222A)).border(1.4.dp, Color(0xFF0A0B0F), RoundedCornerShape(4.dp)))
                    Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF2D313D)))
                }
                Text(if (isPlaying) "$bpm BPM" else "PAUSE", color = Color(0xFF475569), fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.offset(y = 6.dp).size(26.dp).clip(CircleShape).background(Color(0xFF9D174D)).border(1.8.dp, Color(0xFF111114), CircleShape))
                    Box(Modifier.offset(y = (-6).dp).size(26.dp).clip(CircleShape).background(Color(0xFF9D174D)).border(1.8.dp, Color(0xFF111114), CircleShape))
                }
            }
        }
    }
}

// ==============================================================================
// 9. ANALOG VU CONSOLE — McIntosh Obsidian-Glass Dual Illuminated VU Amplifier
// ==============================================================================
@Composable
fun StudioMcIntoshVuStage(
    track: TrackEntity?,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val leftLvl by animateFloatAsState(if (isPlaying) (0.20f + telemetry.bassEnergy * 0.76f).coerceIn(0.08f, 0.96f) else 0.04f, spring(0.55f, 240f), label = "mc_l")
    val rightLvl by animateFloatAsState(if (isPlaying) (0.18f + telemetry.midEnergy * 0.78f).coerceIn(0.08f, 0.96f) else 0.04f, spring(0.55f, 240f), label = "mc_r")

    StudioStageChassis(
        bgBrush = Brush.verticalGradient(listOf(Color(0xFF10131A), Color(0xFF090B10))),
        borderColor = Color(0xFF2E3545),
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxSize().padding(14.dp)
        ) {
            // Twin Iconic Illuminated Sapphire-Blue / Warm-Amber Power Output Meters
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().weight(1f)) {
                listOf("LEFT CHANNEL" to leftLvl, "RIGHT CHANNEL" to rightLvl).forEach { (lbl, lvl) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.radialGradient(listOf(Color(0xFF1D4ED8), Color(0xFF172554), Color(0xFF0B132B))))
                            .border(1.8.dp, Color(0xFF94A3B8), RoundedCornerShape(12.dp))
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                            val w = size.width
                            val h = size.height
                            val pivot = Offset(w * 0.5f, h * 0.96f)
                            val r = minOf(w * 0.58f, h * 0.84f)
                            drawArc(Color(0xFFE0F2FE), 210f, 82f, false, Offset(pivot.x - r, pivot.y - r), Size(r * 2, r * 2), style = Stroke(2.4f))
                            drawArc(Color(0xFFFF4D6D), 292f, 38f, false, Offset(pivot.x - r, pivot.y - r), Size(r * 2, r * 2), style = Stroke(3.2f))
                            for (t in 0..8) {
                                val deg = -55f + t * 13.75f
                                val a = (deg - 90f) * (PI / 180.0)
                                drawLine(
                                    if (t >= 6) Color(0xFFFF4D6D) else Color(0xFFE0F2FE),
                                    Offset(pivot.x + (r * 0.86f * cos(a)).toFloat(), pivot.y + (r * 0.86f * sin(a)).toFloat()),
                                    Offset(pivot.x + (r * 1.03f * cos(a)).toFloat(), pivot.y + (r * 1.03f * sin(a)).toFloat()),
                                    strokeWidth = 2f
                                )
                            }
                            val nDeg = -52f + lvl * 104f
                            val na = (nDeg - 90f) * (PI / 180.0)
                            drawLine(Color(0xFFFF4D4D), pivot, Offset(pivot.x + (r * 0.95f * cos(na)).toFloat(), pivot.y + (r * 0.95f * sin(na)).toFloat()), strokeWidth = 2.6f, cap = StrokeCap.Round)
                            drawCircle(Color(0xFF0A0B0F), 7f, pivot)
                            drawCircle(Color(0xFFCBD5E1), 3.5f, pivot)
                        }
                        Text(lbl, color = Color(0xFFBAE6FD), fontFamily = tokens.monoFont, fontSize = 7.5.sp, fontWeight = FontWeight.Black, modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp))
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Lower Control Strip: Knurled Brass/Silver Knobs + Centered Album Art Medallion
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().height(72.dp)
            ) {
                Text("BOUNZE\nMC-462", color = Color(0xFF4ADE80), fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                StageArtImage(
                    track = track,
                    fallbackColor = stageSeedColor(track),
                    cornerRadius = 10.dp,
                    borderColor = Color(0x88E2E8F0),
                    modifier = Modifier.size(66.dp)
                )
                Column(horizontalAlignment = Alignment.End) {
                    Text(track?.codec?.ifBlank { "HI-RES" } ?: "HI-RES", color = Color(0xFF7CD4FF), fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                    Text("${(track?.sampleRateHz ?: 48000) / 1000} kHz", color = Color(0xFF94A3B8), fontFamily = tokens.monoFont, fontSize = 8.5.sp)
                }
            }
        }
    }
}

// ==============================================================================
// 10. CLEAR WALKMAN — Translucent Polycarbonate Shell + PCB + Spinning Cassette
// ==============================================================================
@Composable
fun StudioTransparentWalkmanStage(
    track: TrackEntity?,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    bpm: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val spin = rememberSpinAngle(isPlaying, degPerSec = 70f)

    StudioStageChassis(
        bgBrush = Brush.linearGradient(listOf(Color(0xFF232833), Color(0xFF171A22), Color(0xFF1E242E))),
        borderColor = Color(0xFF64748B),
        modifier = modifier
    ) {
        // Internal realistic PCB copper traces & gold test pads visible through smoked clear shell
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val trace = Color(0x2E7CD4FF)
            val pad = Color(0x66FBBF24)
            drawLine(trace, Offset(w * 0.08f, h * 0.14f), Offset(w * 0.34f, h * 0.14f), strokeWidth = 2.2f)
            drawLine(trace, Offset(w * 0.34f, h * 0.14f), Offset(w * 0.42f, h * 0.24f), strokeWidth = 2.2f)
            drawLine(trace, Offset(w * 0.92f, h * 0.86f), Offset(w * 0.62f, h * 0.86f), strokeWidth = 2.2f)
            drawLine(trace, Offset(w * 0.12f, h * 0.88f), Offset(w * 0.36f, h * 0.88f), strokeWidth = 2.2f)
            listOf(Offset(w * 0.08f, h * 0.14f), Offset(w * 0.92f, h * 0.86f), Offset(w * 0.12f, h * 0.88f), Offset(w * 0.88f, h * 0.14f)).forEach { pt ->
                drawCircle(pad, 4.5f, pt)
                drawCircle(Color(0xFF111318), 2f, pt)
            }
        }

        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxSize().padding(15.dp)
        ) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("WM-CLEAR · AUTO REVERSE", color = Color(0xFFCBD5E1), fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                Text(if (isPlaying) "● PLAY" else "■ STOP", color = if (isPlaying) Color(0xFFCCFF00) else Color(0xFF94A3B8), fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
            }

            // Centered Crystal-Clear Cassette Deck Window with Album Art Label + Rotating Hex Spindles
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 10.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xAA0C0E13))
                    .border(1.8.dp, Color(0x66FFFFFF), RoundedCornerShape(16.dp))
                    .padding(12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxSize()
                ) {
                    StageArtImage(track = track, fallbackColor = stageSeedColor(track), cornerRadius = 10.dp, borderColor = Color(0x88FFFFFF), modifier = Modifier.fillMaxHeight().aspectRatio(1f))
                    Canvas(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        val w = size.width
                        val h = size.height
                        val topC = Offset(w * 0.5f, h * 0.28f)
                        val botC = Offset(w * 0.5f, h * 0.72f)
                        val r = minOf(w * 0.36f, h * 0.21f)
                        listOf(topC to spin, botC to (spin * 1.1f + 30f)).forEach { (c, a) ->
                            drawCircle(Color(0xFF281D16), r * 1.18f, c)
                            drawCircle(Color(0xFFF1F5F9), r * 0.65f, c)
                            rotate(a, pivot = c) {
                                for (k in 0 until 6) {
                                    val rad = k * 60.0 * PI / 180.0
                                    drawLine(
                                        Color(0xFF111318),
                                        c,
                                        Offset(c.x + (r * 0.58f * cos(rad)).toFloat(), c.y + (r * 0.58f * sin(rad)).toFloat()),
                                        strokeWidth = 3f,
                                        cap = StrokeCap.Round
                                    )
                                }
                            }
                            drawCircle(Color(0xFF111318), r * 0.24f, c)
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(track?.title.orEmpty(), color = Color.White, fontFamily = tokens.displayFont, fontSize = 12.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                Text("CR-O2 · $bpm", color = Color(0xFF7CD4FF), fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

// ==============================================================================
// 11. SWISS POSTER — Architectural International Typographic Grid
// ==============================================================================
@Composable
fun StudioSwissPosterStage(
    track: TrackEntity?,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val accent = Color(0xFFE63946)

    StudioStageChassis(
        bgBrush = Brush.verticalGradient(listOf(Color(0xFFF5F3EC), Color(0xFFEBE7DC))),
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("BOUNZE ARCHIVE // 01", color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black)
                Box(Modifier.size(10.dp).clip(CircleShape).background(if (isPlaying) accent else Color(0xFF111114)))
            }
            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxWidth().height(2.dp).background(Color(0xFF111114)))
            Spacer(Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                StageArtImage(
                    track = track,
                    fallbackColor = stageSeedColor(track),
                    cornerRadius = 4.dp,
                    borderColor = Color(0xFF111114),
                    borderWidth = 2.dp,
                    modifier = Modifier.fillMaxHeight().aspectRatio(1f)
                )
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = track?.title.orEmpty().uppercase(Locale.US),
                            color = Color(0xFF111114),
                            fontFamily = tokens.displayFont,
                            fontSize = 18.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track?.artist.orEmpty(),
                            color = Color(0xFF475569),
                            fontFamily = tokens.bodyFont,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    // Kinetic Swiss vermilion energy bar
                    Box(Modifier.fillMaxWidth().height(10.dp).background(Color(0xFF111114))) {
                        Box(
                            Modifier
                                .fillMaxHeight()
                                .fillMaxWidth((0.25f + telemetry.overallEnergy * 0.75f).coerceIn(0.2f, 1f))
                                .background(accent)
                        )
                    }
                }
            }
        }
    }
}

// ==============================================================================
// 12. BAUHAUS GRID — Dessau Archival Exhibition Composition
// ==============================================================================
@Composable
fun StudioBauhausStage(
    track: TrackEntity?,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val pulse = if (isPlaying) telemetry.bassEnergy.coerceIn(0f, 1f) else 0f

    StudioStageChassis(
        bgBrush = Brush.verticalGradient(listOf(Color(0xFFF3EFE3), Color(0xFFE7E0CE))),
        modifier = modifier
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(Color(0xFF1D4ED8), radius = minOf(w, h) * (0.28f + pulse * 0.04f), center = Offset(w * 0.84f, h * 0.22f))
            drawRect(Color(0xFFEAB308), topLeft = Offset(0f, h * 0.72f), size = Size(w * 0.42f, h * 0.28f))
            drawCircle(Color(0xFFDC2626), radius = minOf(w, h) * 0.16f, center = Offset(w * 0.16f, h * 0.18f))
            drawLine(Color(0xFF111114), Offset(w * 0.12f, 0f), Offset(w * 0.12f, h), strokeWidth = 3f)
            drawLine(Color(0xFF111114), Offset(0f, h * 0.72f), Offset(w, h * 0.72f), strokeWidth = 3f)
        }
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(22.dp)) {
            StageArtImage(
                track = track,
                fallbackColor = stageSeedColor(track),
                cornerRadius = 6.dp,
                borderColor = Color(0xFF111114),
                borderWidth = 3.dp,
                modifier = Modifier.fillMaxHeight(0.76f).aspectRatio(1f)
            )
        }
        Text(
            text = "BAUHAUS · ${track?.artist.orEmpty().uppercase(Locale.US)}",
            color = Color(0xFF111114),
            fontFamily = tokens.monoFont,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.BottomEnd).padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}

// ==============================================================================
// 13. RISO PRINT — Authentic 2-Ink Japanese Risograph Art Print
// ==============================================================================
@Composable
fun StudioRisographStage(
    track: TrackEntity?,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val shift = if (isPlaying) (4f + telemetry.beatPulse * 4f) else 4f

    StudioStageChassis(
        bgBrush = Brush.verticalGradient(listOf(Color(0xFFFAF6EE), Color(0xFFF1E9DA))),
        modifier = modifier
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val m = 14.dp.toPx()
            val cLen = 8.dp.toPx()
            // Authentic printer crop & registration marks in all 4 corners
            listOf(Offset(m, m), Offset(w - m, m), Offset(m, h - m), Offset(w - m, h - m)).forEach { p ->
                drawLine(Color(0xFF111114), p - Offset(cLen, 0f), p + Offset(cLen, 0f), strokeWidth = 1.6f)
                drawLine(Color(0xFF111114), p - Offset(0f, cLen), p + Offset(0f, cLen), strokeWidth = 1.6f)
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize().padding(22.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).aspectRatio(1f)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = (-shift).dp, y = (-shift * 0.7f).dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0x9900B4D8))
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = shift.dp, y = (shift * 0.7f).dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0x99FF4D9E))
                )
                StageArtImage(
                    track = track,
                    fallbackColor = stageSeedColor(track),
                    cornerRadius = 8.dp,
                    borderColor = Color(0xFF111114),
                    borderWidth = 2.2.dp,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "RISO 2-INK // ${track?.title.orEmpty().uppercase(Locale.US)}",
                color = Color(0xFF111114),
                fontFamily = tokens.monoFont,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ==============================================================================
// 14. DUAL DJ DECK — Pioneer CDJ / Technics Obsidian Club Booth
// ==============================================================================
@Composable
fun StudioDualTurntableStage(
    track: TrackEntity?,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    bpm: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val spin = rememberSpinAngle(isPlaying, degPerSec = 56f)
    val bass = if (isPlaying) telemetry.bassEnergy.coerceIn(0f, 1f) else 0f

    StudioStageChassis(
        bgBrush = Brush.verticalGradient(listOf(Color(0xFF1B1E28), Color(0xFF11131A))),
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize().padding(14.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("DECK A · SYNC", color = Color(0xFF7CD4FF), fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                Text("$bpm.0 BPM", color = Color(0xFFCCFF00), fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                Text("DECK B · MASTER", color = Color(0xFFFF9DE2), fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp)
            ) {
                // Left Jog Platter with Spinning Album Center
                Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).aspectRatio(1f)) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension * 0.48f
                        drawCircle(Color(0xFF0A0C10), r, c)
                        drawCircle(Color(0xFF7CD4FF).copy(alpha = 0.7f + bass * 0.3f), r * 0.94f, c, style = Stroke(3.2f))
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize(0.76f)
                            .rotate(spin)
                            .clip(CircleShape)
                            .border(2.dp, Color(0xFF111114), CircleShape)
                    ) {
                        if (!track?.artUri.isNullOrBlank()) {
                            AsyncImage(model = track?.artUri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        }
                    }
                }

                // Center Mixer Column (Dual Vertical LED Ladders)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.width(26.dp).fillMaxHeight(0.85f)) {
                    listOf(telemetry.bassEnergy, telemetry.midEnergy).forEach { lvl ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f).fillMaxHeight()) {
                            val lit = ((lvl.coerceIn(0f, 1f) * 10f).toInt()).coerceIn(if (isPlaying) 2 else 0, 10)
                            for (i in 9 downTo 0) {
                                val on = i < lit
                                val col = when {
                                    i >= 8 -> Color(0xFFFF3B30)
                                    i >= 5 -> Color(0xFFFFE66D)
                                    else -> Color(0xFFCCFF00)
                                }
                                Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(2.dp)).background(if (on) col else Color(0xFF232734)))
                            }
                        }
                    }
                }

                // Right Illuminated Phase Jog Platter
                Canvas(modifier = Modifier.weight(1f).aspectRatio(1f)) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val r = size.minDimension * 0.48f
                    drawCircle(Color(0xFF0A0C10), r, c)
                    drawCircle(Color(0xFFFF9DE2).copy(alpha = 0.7f + bass * 0.3f), r * 0.94f, c, style = Stroke(3.2f))
                    rotate(-spin * 0.9f, pivot = c) {
                        for (k in 0 until 12) {
                            val rad = k * 30.0 * PI / 180.0
                            drawLine(
                                Color(0x55FFFFFF),
                                Offset(c.x + (r * 0.60f * cos(rad)).toFloat(), c.y + (r * 0.60f * sin(rad)).toFloat()),
                                Offset(c.x + (r * 0.84f * cos(rad)).toFloat(), c.y + (r * 0.84f * sin(rad)).toFloat()),
                                strokeWidth = 2f
                            )
                        }
                    }
                    drawCircle(Color(0xFF181C26), r * 0.52f, c)
                    drawCircle(Color(0xFFCCFF00), r * 0.14f, c)
                }
            }

            // Crossfader Rail
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().height(20.dp)) {
                Box(Modifier.fillMaxWidth(0.55f).height(4.dp).clip(CircleShape).background(Color(0xFF090B10)))
                Box(Modifier.width(24.dp).height(16.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFFE2E8F0)).border(1.4.dp, Color(0xFF111114), RoundedCornerShape(4.dp)))
            }
        }
    }
}

// ==============================================================================
// 15. NEON JUKEBOX — Sleek Tokyo Listening-Bar Chrome & Neon Showcase
// ==============================================================================
@Composable
fun StudioTokyoNeonStage(
    track: TrackEntity?,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val glow = if (isPlaying) (0.65f + telemetry.beatPulse.coerceIn(0f, 1f) * 0.35f) else 0.45f

    StudioStageChassis(
        bgBrush = Brush.verticalGradient(listOf(Color(0xFF0E1022), Color(0xFF160E24), Color(0xFF090A12))),
        borderColor = Color(0xFF7CD4FF),
        modifier = modifier
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Outer glowing magenta & lime neon arch tubing
            drawRoundRect(
                color = Color(0xFFFF4D9E).copy(alpha = 0.25f * glow),
                topLeft = Offset(10.dp.toPx(), 10.dp.toPx()),
                size = Size(w - 20.dp.toPx(), h - 20.dp.toPx()),
                cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                style = Stroke(width = 10.dp.toPx())
            )
            drawRoundRect(
                color = Color(0xFFFF7AD9).copy(alpha = glow),
                topLeft = Offset(10.dp.toPx(), 10.dp.toPx()),
                size = Size(w - 20.dp.toPx(), h - 20.dp.toPx()),
                cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                style = Stroke(width = 2.6.dp.toPx())
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize().padding(24.dp)
        ) {
            StageArtImage(
                track = track,
                fallbackColor = stageSeedColor(track),
                cornerRadius = 14.dp,
                borderColor = Color(0xFFCCFF00),
                borderWidth = 2.2.dp,
                modifier = Modifier.weight(1f).aspectRatio(1f)
            )
            Spacer(Modifier.height(10.dp))
            Text("HI-FI LISTENING BAR · STEREO", color = Color(0xFF7CD4FF), fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
        }
    }
}

// ==============================================================================
// 16. ZINE POSTER — Clean Modern Indie Label Magazine Spread
// ==============================================================================
@Composable
fun StudioGalleryZineStage(
    track: TrackEntity?,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    onTapOpenLyrics: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current

    StudioStageChassis(
        bgBrush = Brush.verticalGradient(listOf(Color(0xFFFDFBF5), Color(0xFFF3EEE3))),
        modifier = modifier.clickable(onClick = onTapOpenLyrics)
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxSize().padding(14.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF111114))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text("BOUNZE ZINE", color = Color(0xFFCCFF00), fontFamily = tokens.displayFont, fontSize = 11.sp, fontWeight = FontWeight.Black)
                Text("ISSUE 01 // HI-RES", color = Color.White, fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
            }

            Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 10.dp)) {
                StageArtImage(
                    track = track,
                    fallbackColor = stageSeedColor(track),
                    cornerRadius = 10.dp,
                    borderColor = Color(0xFF111114),
                    borderWidth = 2.2.dp,
                    modifier = Modifier.fillMaxHeight().aspectRatio(1f)
                )
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(track?.title.orEmpty(), color = Color(0xFF111114), fontFamily = tokens.displayFont, fontSize = 14.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track?.artist.orEmpty(), color = Color(0xFF475569), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xFFCCFF00))
                        .border(1.4.dp, Color(0xFF111114), RoundedCornerShape(7.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(if (isPlaying) "LIVE" else "PAUSED", color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

// ==============================================================================
// 17. DOT MATRIX SCOPE — Tektronix Pitch-Black OLED Oscilloscope
// ==============================================================================
@Composable
fun StudioOledScopeStage(
    track: TrackEntity?,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val phase = rememberSpinAngle(isPlaying, degPerSec = 240f) * (PI.toFloat() / 180f)
    val bass = if (isPlaying) telemetry.bassEnergy.coerceIn(0.08f, 1f) else 0.06f
    val mid = if (isPlaying) telemetry.midEnergy.coerceIn(0.06f, 1f) else 0.04f

    StudioStageChassis(
        bgBrush = Brush.verticalGradient(listOf(Color(0xFF07090D), Color(0xFF0B1014))),
        borderColor = Color(0xFF22C55E),
        modifier = modifier
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            val w = size.width
            val h = size.height
            val cy = h * 0.54f
            // Precision oscilloscope graticule grid
            for (c in 0..8) {
                val x = (c / 8f) * w
                drawLine(Color(0x224ADE80), Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
            }
            for (r in 0..6) {
                val y = (r / 6f) * h
                drawLine(Color(0x224ADE80), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
            }

            // Smooth multi-harmonic glowing phosphor waveform
            val path = Path()
            val pts = 96
            for (i in 0..pts) {
                val t = i / pts.toFloat()
                val x = t * w
                val env = sin(t * PI).toFloat()
                val yOff = (
                    sin(t * 12f + phase) * (h * 0.24f * bass) +
                        sin(t * 26f - phase * 1.6f) * (h * 0.14f * mid)
                    ) * env
                val y = cy + yOff
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, Color(0x44CCFF00), style = Stroke(width = 10f, cap = StrokeCap.Round))
            drawPath(path, Color(0xFFCCFF00), style = Stroke(width = 3.2f, cap = StrokeCap.Round))
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.align(Alignment.TopStart).padding(14.dp)
        ) {
            StageArtImage(track = track, fallbackColor = Color(0xFF111827), cornerRadius = 8.dp, borderColor = Color(0xFFCCFF00), modifier = Modifier.size(42.dp))
            Column {
                Text("OLED SCOPE · ${(track?.sampleRateHz ?: 48000) / 1000}kHz", color = Color(0xFFCCFF00), fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                Text(track?.title.orEmpty(), color = Color.White, fontFamily = tokens.displayFont, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

// ==============================================================================
// 18. RETRO D3 — Clean Perspective 3D Horizon Spectrum + Floating Album Medallion
// ==============================================================================
@Composable
fun StudioSynthwaveHorizonStage(
    track: TrackEntity?,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    bpm: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val accent = stageAccentColor(track, Color(0xFF7CD4FF))
    val bands = telemetry.frequencyBands

    StudioStageChassis(
        bgBrush = Brush.verticalGradient(listOf(Color(0xFF0A0D1A), Color(0xFF191332), Color(0xFF0B0C14))),
        borderColor = accent,
        modifier = modifier
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val horizonY = h * 0.62f
            // Luminous horizon halo
            drawCircle(
                brush = Brush.radialGradient(listOf(accent.copy(alpha = 0.45f), Color.Transparent), center = Offset(w * 0.5f, horizonY), radius = w * 0.44f),
                radius = w * 0.44f,
                center = Offset(w * 0.5f, horizonY)
            )
            // Perspective 3D grid floor
            for (r in 0..6) {
                val frac = (r / 6f)
                val y = horizonY + frac * frac * (h - horizonY)
                drawLine(accent.copy(alpha = 0.38f), Offset(0f, y), Offset(w, y), strokeWidth = 1.4f)
            }
            for (c in -5..5) {
                drawLine(
                    accent.copy(alpha = 0.34f),
                    Offset(w * 0.5f + c * w * 0.06f, horizonY),
                    Offset(w * 0.5f + c * w * 0.24f, h),
                    strokeWidth = 1.4f
                )
            }
            // Crisp horizon reactive spectrum bars
            val barCount = 24
            val bw = w / (barCount * 1.4f)
            for (i in 0 until barCount) {
                val raw = if (bands.isNotEmpty()) bands[(i * bands.size) / barCount].coerceIn(0.06f, 1f) else if (isPlaying) 0.25f else 0.08f
                val bh = h * 0.22f * raw
                val bx = (w * 0.08f) + i * ((w * 0.84f) / barCount)
                drawRoundRect(
                    color = if (i % 2 == 0) Color(0xFFCCFF00) else accent,
                    topLeft = Offset(bx, horizonY - bh),
                    size = Size(bw, bh),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 18.dp)
        ) {
            StageArtImage(
                track = track,
                fallbackColor = stageSeedColor(track),
                cornerRadius = 14.dp,
                borderColor = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(134.dp)
            )
            Spacer(Modifier.height(6.dp))
            Text("3D SPECTRUM · $bpm BPM", color = Color(0xFFCCFF00), fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
        }
    }
}
