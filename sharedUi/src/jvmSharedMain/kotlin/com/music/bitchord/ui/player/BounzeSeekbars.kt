package com.music.bitchord.ui.player

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * All 16 interactive BOUNZE! custom seekbar styles — combining every classic
 * BOUNZE! scrubber (Waveform, Bounzy Runner, LED VU Meter, Cassette Tape,
 * Swiss Vernier Ruler, Liquid Sine, Vinyl Stylus, Braun Dot Matrix, Brutal
 * Hatched Slab, Pixel Arcade, Beat Spectrum, Sleek Capsule) plus 4 new studio
 * editions (Heartbeat ECG, Concert Laser, Console Fader, Studio Measure Tape).
 */
enum class BounzeSeekbarStyle(
    val id: String,
    val label: String,
    val tagline: String,
) {
    WAVEFORM("waveform", "Waveform", "Sculpted 48-bar studio contour"),
    APPLE_CAPSULE("apple_capsule", "Sleek Capsule", "Native frosted liquid bar"),
    CARTOON_RUNNER("cartoon_runner", "Bounzy Runner", "Live reactive mascot sprinting along track"),
    LED_VU_METER("led_vu_meter", "LED VU Meter", "28-segment green/amber/red rack ladder"),
    CASSETTE_TAPE("cassette_tape", "Cassette Ribbon", "Dual spinning spools with taut ferric bridge"),
    SWISS_RULER("swiss_ruler", "Swiss Vernier", "Architectural caliper ticks & red pointer"),
    LIQUID_SINE("liquid_sine", "Liquid Sine", "60fps harmonic oscilloscope wave"),
    VINYL_GROOVE("vinyl_groove", "Vinyl Stylus", "Microgroove rail with metallic tonearm head"),
    DOT_MATRIX("dot_matrix", "Braun Dot Matrix", "Precision perforated LED matrix rail"),
    BRUTAL_SLAB("brutal_slab", "Brutal Slab", "Diagonal-hatched Neo-Brutal ink block"),
    PIXEL_ARCADE("pixel_arcade", "Pixel Arcade", "8-bit chiptune stepped rhythm blocks"),
    EQUALIZER_WAVE("equalizer_wave", "Beat Spectrum", "Live bouncing stereo EQ bars"),
    ECG_PULSE("ecg_pulse", "Heartbeat ECG", "Audio-reactive neon clinical pulse trace"),
    NEON_LASER("neon_laser", "Laser Beam", "Dual-core chromatic concert laser"),
    STUDIO_FADER("studio_fader", "Console Fader", "Machined aluminum mixing board fader"),
    MEASURE_TAPE("measure_tape", "Measure Tape", "Studio-yellow millimeter calibration tape");

    companion object {
        fun fromId(id: String?): BounzeSeekbarStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: WAVEFORM
    }
}

@Composable
private fun Modifier.bounzeSeekbarGestures(
    enabled: Boolean,
    onScrub: (Float) -> Unit,
    onScrubFinished: () -> Unit,
): Modifier {
    if (!enabled) return this
    val latestScrub by rememberUpdatedState(onScrub)
    val latestFinish by rememberUpdatedState(onScrubFinished)
    return this
        .pointerInput(Unit) {
            detectTapGestures { offset ->
                val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                latestScrub(frac)
                latestFinish()
            }
        }
        .pointerInput(Unit) {
            detectHorizontalDragGestures(
                onDragEnd = { latestFinish() },
                onDragCancel = { latestFinish() },
                onHorizontalDrag = { change, _ ->
                    change.consume()
                    val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    latestScrub(frac)
                },
            )
        }
}

private fun syntheticContour(seed: Int, count: Int): List<Float> = List(count) { idx ->
    val s = (seed * 0.137f) + idx * 0.41f
    val a = abs(sin(s)) * 0.54f
    val b = abs(cos(s * 0.63f + 1.1f)) * 0.34f
    (0.16f + a + b).coerceIn(0.14f, 0.96f)
}

/**
 * Unified multiplatform-safe router rendering all 16 BOUNZE! Seekbars.
 */
@Composable
fun BounzeSeekbarRouter(
    styleId: String,
    progress: Float,
    isPlaying: Boolean,
    accent: Color,
    ink: Color,
    trackSeed: Int = 7,
    enabled: Boolean = true,
    onScrub: (Float) -> Unit,
    onScrubFinished: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val style = BounzeSeekbarStyle.fromId(styleId)
    val clamped = progress.coerceIn(0f, 1f)
    val inf = rememberInfiniteTransition(label = "bounzeSeekbarInf")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
        label = "seekbarPhase",
    )
    val spin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing), RepeatMode.Restart),
        label = "seekbarSpin",
    )
    val livePhase = if (isPlaying) phase else 0.4f
    val liveSpin = if (isPlaying) spin else 0f
    val mutedTrack = ink.copy(alpha = 0.22f)
    val contrastInk = if (accent.luminance() > 0.48f) Color(0xFF101116) else Color.White

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp)
            .bounzeSeekbarGestures(enabled = enabled, onScrub = onScrub, onScrubFinished = onScrubFinished),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cy = h * 0.5f
            val playX = (w * clamped).coerceIn(4f, (w - 4f).coerceAtLeast(4f))

            when (style) {
                BounzeSeekbarStyle.APPLE_CAPSULE -> {
                    val barH = 6.dp.toPx()
                    val r = CornerRadius(barH / 2f, barH / 2f)
                    drawRoundRect(
                        color = mutedTrack,
                        topLeft = Offset(0f, cy - barH / 2f),
                        size = Size(w, barH),
                        cornerRadius = r,
                    )
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(accent, accent.copy(alpha = 0.82f), Color.White.copy(alpha = 0.9f))),
                        topLeft = Offset(0f, cy - barH / 2f),
                        size = Size(playX, barH),
                        cornerRadius = r,
                    )
                    drawCircle(Color.White, radius = 6.5.dp.toPx(), center = Offset(playX, cy))
                    drawCircle(accent, radius = 3.2.dp.toPx(), center = Offset(playX, cy))
                }

                BounzeSeekbarStyle.WAVEFORM -> {
                    val bars = 46
                    val peaks = syntheticContour(trackSeed, bars)
                    val slot = w / bars
                    val barW = (slot * 0.62f).coerceAtLeast(2.2f)
                    for (i in 0 until bars) {
                        val x = i * slot + (slot - barW) * 0.5f
                        val frac = i.toFloat() / (bars - 1).coerceAtLeast(1)
                        val played = frac <= clamped
                        val pulse = if (played && isPlaying) 1f + 0.10f * sin(livePhase * 2f + i * 0.5f) else 1f
                        val bh = (h * 0.78f * peaks[i] * pulse).coerceIn(4.dp.toPx(), h * 0.86f)
                        drawRoundRect(
                            color = if (played) accent else mutedTrack,
                            topLeft = Offset(x, cy - bh * 0.5f),
                            size = Size(barW, bh),
                            cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f),
                        )
                    }
                    // Crisp studio playhead needle
                    drawRoundRect(
                        color = ink,
                        topLeft = Offset(playX - 1.5.dp.toPx(), h * 0.08f),
                        size = Size(3.dp.toPx(), h * 0.84f),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                    )
                }

                BounzeSeekbarStyle.CARTOON_RUNNER -> {
                    val trackY = h * 0.66f
                    // Road rail
                    drawRoundRect(
                        color = mutedTrack,
                        topLeft = Offset(0f, trackY - 3.dp.toPx()),
                        size = Size(w, 6.dp.toPx()),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    )
                    // Trail behind Bounzy
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(0f, trackY - 3.dp.toPx()),
                        size = Size(playX, 6.dp.toPx()),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    )
                    // Little beat dust puffs behind runner
                    if (isPlaying) {
                        for (d in 1..3) {
                            val dx = (playX - d * 11.dp.toPx()).coerceAtLeast(4f)
                            val dr = (3.6f - d * 0.8f).dp.toPx() * (0.7f + 0.3f * abs(sin(livePhase * 2f + d)))
                            drawCircle(accent.copy(alpha = 0.55f / d), dr, Offset(dx, trackY - 2.dp.toPx()))
                        }
                    }
                    // Live bouncing Bounzy mascot sprite at playhead!
                    val bounce = if (isPlaying) abs(sin(livePhase * 2.6f)) * 5.5.dp.toPx() else 0f
                    val bodyR = 9.5.dp.toPx()
                    val bx = playX.coerceIn(bodyR + 2f, (w - bodyR - 2f).coerceAtLeast(bodyR + 2f))
                    val by = trackY - bodyR - bounce
                    // Headphones arch
                    drawArc(
                        color = ink,
                        startAngle = 195f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(bx - bodyR * 1.15f, by - bodyR * 1.15f),
                        size = Size(bodyR * 2.3f, bodyR * 2.1f),
                        style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round),
                    )
                    // Mascot body
                    drawCircle(accent, bodyR, Offset(bx, by))
                    drawCircle(Color(0xFF101116), bodyR, Offset(bx, by), style = Stroke(2.dp.toPx()))
                    // Expressive eyes
                    drawCircle(Color(0xFF101116), 1.8.dp.toPx(), Offset(bx - 2.6.dp.toPx(), by - 1.dp.toPx()))
                    drawCircle(Color(0xFF101116), 1.8.dp.toPx(), Offset(bx + 3.0.dp.toPx(), by - 1.dp.toPx()))
                    // Cheeky smile
                    drawArc(
                        color = Color(0xFF101116),
                        startAngle = 18f,
                        sweepAngle = 144f,
                        useCenter = false,
                        topLeft = Offset(bx - 3.6.dp.toPx(), by - 1.dp.toPx()),
                        size = Size(7.2.dp.toPx(), 5.5.dp.toPx()),
                        style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round),
                    )
                }

                BounzeSeekbarStyle.LED_VU_METER -> {
                    val segs = 28
                    val slot = w / segs
                    val segW = (slot * 0.72f).coerceAtLeast(3f)
                    val segH = 14.dp.toPx()
                    for (i in 0 until segs) {
                        val frac = i.toFloat() / (segs - 1).coerceAtLeast(1)
                        val lit = frac <= clamped
                        val segColor = when {
                            frac > 0.84f -> Color(0xFFFF3B30)
                            frac > 0.64f -> Color(0xFFFFCC00)
                            else -> Color(0xFF22E568)
                        }
                        drawRoundRect(
                            color = if (lit) segColor else segColor.copy(alpha = 0.18f),
                            topLeft = Offset(i * slot + (slot - segW) * 0.5f, cy - segH * 0.5f),
                            size = Size(segW, segH),
                            cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx()),
                        )
                    }
                }

                BounzeSeekbarStyle.CASSETTE_TAPE -> {
                    val reelR = 11.dp.toPx()
                    val leftC = Offset(reelR + 4.dp.toPx(), cy)
                    val rightC = Offset(w - reelR - 4.dp.toPx(), cy)
                    val bridgeStart = leftC.x + reelR
                    val bridgeEnd = (rightC.x - reelR).coerceAtLeast(bridgeStart + 8f)
                    val tapeX = bridgeStart + (bridgeEnd - bridgeStart) * clamped

                    // Ferric tape ribbon bridge
                    drawLine(mutedTrack, Offset(bridgeStart, cy), Offset(bridgeEnd, cy), strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(Color(0xFF8D5524), Offset(bridgeStart, cy), Offset(tapeX, cy), strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(accent, Offset(bridgeStart, cy), Offset(tapeX, cy), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
                    // Playhead capstan roller
                    drawCircle(ink, 5.5.dp.toPx(), Offset(tapeX, cy))
                    drawCircle(accent, 2.5.dp.toPx(), Offset(tapeX, cy))

                    // Spinning left & right spools
                    listOf(leftC to liveSpin, rightC to liveSpin * 1.25f).forEach { (c, deg) ->
                        drawCircle(Color(0xFF191B22), reelR, c)
                        drawCircle(accent, reelR, c, style = Stroke(2.dp.toPx()))
                        for (s in 0..2) {
                            val a = (deg + s * 120f) * PI / 180.0
                            drawLine(
                                color = Color.White,
                                start = c,
                                end = Offset(c.x + (cos(a) * reelR * 0.72f).toFloat(), c.y + (sin(a) * reelR * 0.72f).toFloat()),
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                        drawCircle(Color(0xFF101116), reelR * 0.25f, c)
                    }
                }

                BounzeSeekbarStyle.SWISS_RULER -> {
                    val baseY = h * 0.64f
                    drawLine(mutedTrack, Offset(0f, baseY), Offset(w, baseY), strokeWidth = 2.dp.toPx())
                    drawLine(ink, Offset(0f, baseY), Offset(playX, baseY), strokeWidth = 2.5.dp.toPx())
                    val ticks = 40
                    for (i in 0..ticks) {
                        val x = w * (i.toFloat() / ticks)
                        val major = i % 5 == 0
                        val tickH = if (major) 12.dp.toPx() else 6.dp.toPx()
                        val passed = x <= playX
                        drawLine(
                            color = if (passed) ink else mutedTrack,
                            start = Offset(x, baseY),
                            end = Offset(x, baseY - tickH),
                            strokeWidth = if (major) 2.dp.toPx() else 1.2.dp.toPx(),
                        )
                    }
                    // Red vernier caliper pointer
                    val tri = Path().apply {
                        moveTo(playX, baseY + 1.dp.toPx())
                        lineTo(playX - 5.dp.toPx(), baseY + 9.dp.toPx())
                        lineTo(playX + 5.dp.toPx(), baseY + 9.dp.toPx())
                        close()
                    }
                    drawPath(tri, Color(0xFFFF3358))
                    drawLine(Color(0xFFFF3358), Offset(playX, baseY - 14.dp.toPx()), Offset(playX, baseY + 2.dp.toPx()), strokeWidth = 2.2.dp.toPx())
                }

                BounzeSeekbarStyle.LIQUID_SINE -> {
                    // Animated liquid sine wave up to playX, calm straight line after playX
                    val p = Path()
                    val steps = 64
                    for (i in 0..steps) {
                        val x = playX * (i.toFloat() / steps)
                        val amp = 7.5.dp.toPx() * (if (isPlaying) 1f else 0.45f)
                        val y = cy + sin(x * 0.055f - livePhase * 2.2f) * amp
                        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                    }
                    drawLine(mutedTrack, Offset(playX, cy), Offset(w, cy), strokeWidth = 3.5.dp.toPx(), cap = StrokeCap.Round)
                    drawPath(p, accent, style = Stroke(3.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawCircle(Color.White, 6.dp.toPx(), Offset(playX, cy))
                    drawCircle(accent, 3.2.dp.toPx(), Offset(playX, cy))
                }

                BounzeSeekbarStyle.VINYL_GROOVE -> {
                    // 3 concentric micro-groove horizontal rails
                    for (g in -1..1) {
                        val gy = cy + g * 4.5.dp.toPx()
                        drawLine(mutedTrack, Offset(0f, gy), Offset(w, gy), strokeWidth = 1.4.dp.toPx())
                        drawLine(accent.copy(alpha = if (g == 0) 1f else 0.48f), Offset(0f, gy), Offset(playX, gy), strokeWidth = if (g == 0) 2.6.dp.toPx() else 1.4.dp.toPx())
                    }
                    // Metallic cartridge headshell tracking the groove
                    val headW = 14.dp.toPx()
                    val headH = 12.dp.toPx()
                    drawRoundRect(
                        color = Color(0xFFDCE2EC),
                        topLeft = Offset(playX - headW * 0.5f, cy - headH * 0.5f),
                        size = Size(headW, headH),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    )
                    drawRoundRect(
                        color = Color(0xFF101116),
                        topLeft = Offset(playX - headW * 0.5f, cy - headH * 0.5f),
                        size = Size(headW, headH),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                        style = Stroke(1.8.dp.toPx()),
                    )
                    drawCircle(Color(0xFFFF3358), 2.5.dp.toPx(), Offset(playX, cy))
                }

                BounzeSeekbarStyle.DOT_MATRIX -> {
                    val cols = 30
                    val rows = 3
                    val dx = w / cols
                    val dy = 7.dp.toPx()
                    val r = (minOf(dx * 0.30f, 2.5.dp.toPx())).coerceAtLeast(1.8f)
                    for (c in 0 until cols) {
                        val frac = c.toFloat() / (cols - 1).coerceAtLeast(1)
                        val lit = frac <= clamped
                        for (row in 0 until rows) {
                            val y = cy + (row - 1) * dy
                            val centerRow = row == 1
                            val col = when {
                                lit && centerRow -> accent
                                lit -> accent.copy(alpha = 0.65f)
                                else -> mutedTrack
                            }
                            drawCircle(col, if (lit && centerRow) r * 1.15f else r, Offset(c * dx + dx * 0.5f, y))
                        }
                    }
                }

                BounzeSeekbarStyle.BRUTAL_SLAB -> {
                    val slabH = 16.dp.toPx()
                    val top = cy - slabH * 0.5f
                    val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    // Hard offset shadow
                    drawRoundRect(
                        color = Color(0xFF0A0A0D),
                        topLeft = Offset(3.dp.toPx(), top + 3.dp.toPx()),
                        size = Size(w - 3.dp.toPx(), slabH),
                        cornerRadius = corner,
                    )
                    drawRoundRect(
                        color = mutedTrack,
                        topLeft = Offset(0f, top),
                        size = Size(w - 3.dp.toPx(), slabH),
                        cornerRadius = corner,
                    )
                    // Diagonal hatched fill inside played portion
                    clipRect(left = 0f, top = top, right = playX.coerceAtMost(w - 3.dp.toPx()), bottom = top + slabH) {
                        drawRoundRect(
                            color = accent,
                            topLeft = Offset(0f, top),
                            size = Size(w - 3.dp.toPx(), slabH),
                            cornerRadius = corner,
                        )
                        val step = 10.dp.toPx()
                        var hx = -slabH
                        while (hx < playX + slabH) {
                            drawLine(
                                color = contrastInk.copy(alpha = 0.28f),
                                start = Offset(hx, top + slabH),
                                end = Offset(hx + slabH, top),
                                strokeWidth = 2.dp.toPx(),
                            )
                            hx += step
                        }
                    }
                    drawRoundRect(
                        color = ink,
                        topLeft = Offset(0f, top),
                        size = Size(w - 3.dp.toPx(), slabH),
                        cornerRadius = corner,
                        style = Stroke(2.dp.toPx()),
                    )
                }

                BounzeSeekbarStyle.PIXEL_ARCADE -> {
                    val blocks = 24
                    val slot = w / blocks
                    val bw = (slot * 0.78f).coerceAtLeast(4f)
                    for (i in 0 until blocks) {
                        val frac = i.toFloat() / (blocks - 1).coerceAtLeast(1)
                        val lit = frac <= clamped
                        val stepLevel = ((i * 5 + 3) % 4)
                        val bh = (8 + stepLevel * 4).dp.toPx()
                        drawRect(
                            color = if (lit) (if (i % 4 == 0) Color(0xFFFF4D9E) else accent) else mutedTrack,
                            topLeft = Offset(i * slot, cy - bh * 0.5f),
                            size = Size(bw, bh),
                        )
                    }
                    drawRect(
                        color = Color.White,
                        topLeft = Offset(playX - 3.dp.toPx(), cy - 11.dp.toPx()),
                        size = Size(6.dp.toPx(), 22.dp.toPx()),
                    )
                }

                BounzeSeekbarStyle.EQUALIZER_WAVE -> {
                    val bars = 34
                    val slot = w / bars
                    val bw = (slot * 0.64f).coerceAtLeast(2.5f)
                    for (i in 0 until bars) {
                        val frac = i.toFloat() / (bars - 1).coerceAtLeast(1)
                        val lit = frac <= clamped
                        val wave = if (isPlaying) {
                            0.24f + 0.72f * abs(sin(livePhase * 2.0f + i * 0.45f))
                        } else {
                            0.28f + 0.45f * abs(sin(i * 0.6f))
                        }
                        val bh = h * 0.76f * wave
                        drawRoundRect(
                            color = if (lit) accent else mutedTrack,
                            topLeft = Offset(i * slot + (slot - bw) * 0.5f, h * 0.88f - bh),
                            size = Size(bw, bh),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                        )
                    }
                }

                BounzeSeekbarStyle.ECG_PULSE -> {
                    drawLine(mutedTrack, Offset(playX, cy), Offset(w, cy), strokeWidth = 2.2.dp.toPx())
                    val ecg = Path()
                    val steps = 80
                    for (i in 0..steps) {
                        val x = playX * (i.toFloat() / steps)
                        val cycle = ((x / 34.dp.toPx()) + (if (isPlaying) livePhase * 0.35f else 0f)) % 1f
                        val spike = when {
                            cycle in 0.38f..0.44f -> -11.dp.toPx()
                            cycle in 0.44f..0.50f -> 8.dp.toPx()
                            cycle in 0.50f..0.56f -> -4.dp.toPx()
                            else -> 0f
                        }
                        val y = cy + spike
                        if (i == 0) ecg.moveTo(x, y) else ecg.lineTo(x, y)
                    }
                    drawPath(ecg, accent, style = Stroke(2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawCircle(accent.copy(alpha = 0.30f), 9.dp.toPx(), Offset(playX, cy))
                    drawCircle(Color.White, 4.dp.toPx(), Offset(playX, cy))
                }

                BounzeSeekbarStyle.NEON_LASER -> {
                    drawLine(mutedTrack, Offset(0f, cy), Offset(w, cy), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                    // Outer neon bloom + hot white laser core
                    drawLine(accent.copy(alpha = 0.32f), Offset(0f, cy), Offset(playX, cy), strokeWidth = 11.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(accent, Offset(0f, cy), Offset(playX, cy), strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(Color.White, Offset(0f, cy), Offset(playX, cy), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                    // Flare spark cross at head
                    val spark = 8.dp.toPx()
                    drawLine(Color.White, Offset(playX - spark, cy), Offset(playX + spark, cy), strokeWidth = 1.6.dp.toPx())
                    drawLine(Color.White, Offset(playX, cy - spark), Offset(playX, cy + spark), strokeWidth = 1.6.dp.toPx())
                    drawCircle(accent, 4.dp.toPx(), Offset(playX, cy))
                }

                BounzeSeekbarStyle.STUDIO_FADER -> {
                    // Dual machined aluminum fader track slots
                    drawRoundRect(
                        color = mutedTrack,
                        topLeft = Offset(0f, cy - 5.dp.toPx()),
                        size = Size(w, 10.dp.toPx()),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                    )
                    drawLine(Color(0xFF0A0B0E), Offset(4.dp.toPx(), cy), Offset(w - 4.dp.toPx(), cy), strokeWidth = 3.dp.toPx())
                    drawLine(accent, Offset(4.dp.toPx(), cy), Offset(playX, cy), strokeWidth = 3.dp.toPx())
                    // Machined knurled studio fader cap
                    val capW = 16.dp.toPx()
                    val capH = 22.dp.toPx()
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFFE6EBF2), Color(0xFF9EA6B4), Color(0xFFD2D8E2))),
                        topLeft = Offset(playX - capW * 0.5f, cy - capH * 0.5f),
                        size = Size(capW, capH),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    )
                    drawRoundRect(
                        color = Color(0xFF14161C),
                        topLeft = Offset(playX - capW * 0.5f, cy - capH * 0.5f),
                        size = Size(capW, capH),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        style = Stroke(1.6.dp.toPx()),
                    )
                    drawLine(Color(0xFF14161C), Offset(playX, cy - capH * 0.36f), Offset(playX, cy + capH * 0.36f), strokeWidth = 2.dp.toPx())
                }

                BounzeSeekbarStyle.MEASURE_TAPE -> {
                    val tapeH = 16.dp.toPx()
                    val top = cy - tapeH * 0.5f
                    drawRoundRect(
                        color = Color(0xFFFFD84D).copy(alpha = 0.26f),
                        topLeft = Offset(0f, top),
                        size = Size(w, tapeH),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    )
                    drawRoundRect(
                        color = Color(0xFFFFD84D),
                        topLeft = Offset(0f, top),
                        size = Size(playX, tapeH),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    )
                    val marks = 36
                    for (i in 0..marks) {
                        val x = w * (i.toFloat() / marks)
                        val tall = i % 4 == 0
                        val mh = if (tall) tapeH * 0.62f else tapeH * 0.36f
                        drawLine(
                            color = Color(0xFF111114),
                            start = Offset(x, top),
                            end = Offset(x, top + mh),
                            strokeWidth = if (tall) 1.8.dp.toPx() else 1.1.dp.toPx(),
                        )
                    }
                    drawRoundRect(
                        color = Color(0xFF111114),
                        topLeft = Offset(0f, top),
                        size = Size(w, tapeH),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                        style = Stroke(1.8.dp.toPx()),
                    )
                }
            }
        }
    }
}
