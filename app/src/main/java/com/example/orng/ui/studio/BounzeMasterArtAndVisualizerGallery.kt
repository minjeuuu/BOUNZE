package com.example.orng.ui.studio
import androidx.compose.ui.text.style.TextOverflow

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.ui.BounzeFullBleedDialog
import com.example.ui.theme.LocalOrngTokens
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * 16 Signature Neo-Editorial Brutalist Art Boards & Real-Time Audio Visualizers for BOUNZE!.
 *
 * Adds 8 studio visualizers + 8 collectible illustrated Neo-Brutal art prints:
 *  Visualizers: 3D Terrain Mesh, Analog Tape Oscillograph, Harmonic Camelot Mandala,
 *               Neon Tokyo Skyline EQ, Cassette Magnetic Flux Field, Swiss Typographic Matrix,
 *               Liquid Mercury Ripple Spectrum, Bounzy Beat Choreography Stage.
 *  Art Prints:  Manila Jeepney Neon Sound, Shibuya Vinyl Bar 1984, Seoul Cassette Arcade,
 *               Bauhaus Brass Horn, Riso Acid Cat Turntable, Brutalist Concrete Boombox,
 *               Midnight Analog Synthesizer, Cyberpunk MiniDisc Shrine.
 */
object BounzeMasterArtAndVisualizerCatalog {

    data class MasterVisualBoard(
        val id: String,
        val title: String,
        val category: String, // VISUALIZER or ART_PRINT
        val subtitle: String,
        val accent: Color,
    )

    val boards: List<MasterVisualBoard> = listOf(
        // 8 Flagship Audio Visualizers
        MasterVisualBoard("vis_terrain_3d", "Brutalist 3D Terrain", "VISUALIZER", "Perspective wireframe frequency hills", Color(0xFFCCFF00)),
        MasterVisualBoard("vis_tape_osc", "Tape Oscillograph", "VISUALIZER", "Twin-trace warm amber phosphor wave", Color(0xFFFFD84D)),
        MasterVisualBoard("vis_camelot", "Camelot Mandala", "VISUALIZER", "12-spoke harmonic radial petals", Color(0xFFFF76B8)),
        MasterVisualBoard("vis_tokyo_eq", "Tokyo Skyline EQ", "VISUALIZER", "Neon city towers dancing on sub-bass", Color(0xFF7CD4FF)),
        MasterVisualBoard("vis_mag_flux", "Magnetic Flux Field", "VISUALIZER", "Dual-pole cassette dipole flux lines", Color(0xFFC7B8FF)),
        MasterVisualBoard("vis_swiss_grid", "Swiss Pulse Matrix", "VISUALIZER", "Kinetic International Style dot grid", Color(0xFFCCFF00)),
        MasterVisualBoard("vis_mercury", "Mercury Ripple", "VISUALIZER", "Concentric liquid chrome shockwaves", Color(0xFF00F5B8)),
        MasterVisualBoard("vis_bounzy_stage", "Bounzy Beat Stage", "VISUALIZER", "Spotlight concert floor + EQ risers", Color(0xFFFF9DE2)),
        // 8 Collectible Neo-Brutal Art Prints
        MasterVisualBoard("art_jeepney", "Manila Jeepney Sound", "ART_PRINT", "Chrome grille, neon strips & bass horns", Color(0xFFFFD84D)),
        MasterVisualBoard("art_shibuya_84", "Shibuya Vinyl Bar '84", "ART_PRINT", "Warm amber jazz kissa wax rack", Color(0xFFFF8A65)),
        MasterVisualBoard("art_seoul_tape", "Seoul Cassette Arcade", "ART_PRINT", "Pastel pop boombox & neon sign", Color(0xFFFF76B8)),
        MasterVisualBoard("art_bauhaus_horn", "Bauhaus Brass Horn", "ART_PRINT", "Primary geometric acoustic sculpture", Color(0xFF7CD4FF)),
        MasterVisualBoard("art_riso_cat", "Riso Acid Turntable", "ART_PRINT", "2-ink halftone vinyl booth print", Color(0xFFCCFF00)),
        MasterVisualBoard("art_concrete_box", "Concrete Boombox", "ART_PRINT", "Monolithic brutalist twin-woofer tower", Color(0xFF8CFF9B)),
        MasterVisualBoard("art_midnight_synth", "Midnight Analog Synth", "ART_PRINT", "Patch cables, knobs & octave keys", Color(0xFFC7B8FF)),
        MasterVisualBoard("art_minidisc", "Cyber MiniDisc Shrine", "ART_PRINT", "Prism optical shutter & laser grid", Color(0xFF00F5B8)),
    )
}

@Composable
fun BounzeMasterVisualBoardCanvas(
    boardId: String,
    isPlaying: Boolean,
    bassEnergy: Float = 0.55f,
    midEnergy: Float = 0.48f,
    trebleEnergy: Float = 0.42f,
    modifier: Modifier = Modifier,
) {
    var phase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, boardId) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNs != 0L) {
                    val dt = (now - lastNs) / 1_000_000_000f
                    phase += dt * if (isPlaying) 2.4f else 0.45f
                }
                lastNs = now
            }
        }
    }

    Canvas(modifier = modifier) {
        when (boardId) {
            "vis_terrain_3d" -> drawTerrain3dVisualizer(phase, bassEnergy, midEnergy)
            "vis_tape_osc" -> drawTapeOscillograph(phase, bassEnergy, trebleEnergy)
            "vis_camelot" -> drawCamelotMandala(phase, bassEnergy, midEnergy)
            "vis_tokyo_eq" -> drawTokyoSkylineEq(phase, bassEnergy, midEnergy)
            "vis_mag_flux" -> drawMagneticFluxField(phase, bassEnergy)
            "vis_swiss_grid" -> drawSwissPulseMatrix(phase, bassEnergy, midEnergy)
            "vis_mercury" -> drawMercuryRipple(phase, bassEnergy)
            "vis_bounzy_stage" -> drawBounzyStageVisualizer(phase, bassEnergy)
            "art_jeepney" -> drawManilaJeepneyArt(phase, bassEnergy)
            "art_shibuya_84" -> drawShibuyaVinylArt(phase)
            "art_seoul_tape" -> drawSeoulCassetteArt(phase, bassEnergy)
            "art_bauhaus_horn" -> drawBauhausHornArt(phase)
            "art_riso_cat" -> drawRisoTurntableArt(phase)
            "art_concrete_box" -> drawConcreteBoomboxArt(phase, bassEnergy)
            "art_midnight_synth" -> drawMidnightSynthArt(phase, midEnergy)
            else -> drawCyberMiniDiscArt(phase, trebleEnergy)
        }
    }
}

private fun DrawScope.drawTerrain3dVisualizer(phase: Float, bass: Float, mid: Float) {
    drawRect(Color(0xFF0B0E17))
    val rows = 10
    val cols = 18
    for (r in 0 until rows) {
        val depth = (r + 1f) / rows
        val yBase = size.height * (0.28f + depth * 0.66f)
        val p = Path()
        for (c in 0..cols) {
            val frac = c.toFloat() / cols
            val x = frac * size.width
            val wave = sin(frac * PI * 4.0 + phase + r * 0.65).toFloat() * (14f + bass * 38f) * depth
            val peak = cos(frac * PI * 2.0 - phase * 0.8 + r * 0.4).toFloat() * (10f + mid * 24f) * depth
            val y = yBase - abs(wave + peak)
            if (c == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        drawPath(
            path = p,
            color = if (r % 2 == 0) Color(0xFFCCFF00).copy(alpha = 0.35f + depth * 0.65f) else Color(0xFF7CD4FF).copy(alpha = 0.28f + depth * 0.55f),
            style = Stroke(width = 2.2f + depth * 2f),
        )
    }
}

private fun DrawScope.drawTapeOscillograph(phase: Float, bass: Float, treble: Float) {
    drawRect(Color(0xFF14100C))
    for (i in 1..7) {
        drawLine(Color(0x22FFD84D), Offset(0f, size.height * i / 8f), Offset(size.width, size.height * i / 8f), 1.5f)
        drawLine(Color(0x22FFD84D), Offset(size.width * i / 8f, 0f), Offset(size.width * i / 8f, size.height), 1.5f)
    }
    val p1 = Path()
    val p2 = Path()
    for (i in 0..64) {
        val f = i / 64f
        val x = f * size.width
        val y1 = size.height * 0.42f + sin(f * PI * 6.0 + phase * 1.4).toFloat() * size.height * (0.14f + bass * 0.14f)
        val y2 = size.height * 0.58f + cos(f * PI * 9.0 - phase * 1.8).toFloat() * size.height * (0.10f + treble * 0.14f)
        if (i == 0) { p1.moveTo(x, y1); p2.moveTo(x, y2) } else { p1.lineTo(x, y1); p2.lineTo(x, y2) }
    }
    drawPath(p1, Color(0xFFFFD84D), style = Stroke(4.5f, cap = StrokeCap.Round))
    drawPath(p2, Color(0xFFFF76B8), style = Stroke(3.2f, cap = StrokeCap.Round))
}

private fun DrawScope.drawCamelotMandala(phase: Float, bass: Float, mid: Float) {
    drawRect(Color(0xFF110F1D))
    val c = Offset(size.width / 2f, size.height / 2f)
    val maxR = size.minDimension * 0.42f
    val colors = listOf(Color(0xFFCCFF00), Color(0xFFFF76B8), Color(0xFF7CD4FF), Color(0xFFFFD84D))
    for (k in 0 until 12) {
        val ang = (k * 30.0) * PI / 180.0 + phase * 0.35
        val len = maxR * (0.48f + 0.45f * abs(sin(phase + k * 0.55f)) * (0.6f + bass * 0.6f))
        val end = Offset(c.x + (cos(ang) * len).toFloat(), c.y + (sin(ang) * len).toFloat())
        drawLine(colors[k % colors.size], c, end, strokeWidth = 6f, cap = StrokeCap.Round)
        drawCircle(colors[(k + 1) % colors.size], 8f + mid * 8f, end)
    }
    drawCircle(Color(0xFF111114), maxR * 0.20f, c)
    drawCircle(Color(0xFFCCFF00), maxR * 0.20f, c, style = Stroke(4f))
}

private fun DrawScope.drawTokyoSkylineEq(phase: Float, bass: Float, mid: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0E1329), Color(0xFF281236))))
    drawCircle(Color(0xFFFF4D8D), size.minDimension * 0.20f, Offset(size.width * 0.72f, size.height * 0.28f))
    val bars = 14
    val bw = size.width / bars
    for (i in 0 until bars) {
        val hFrac = (0.22f + 0.62f * abs(sin(phase * 1.2f + i * 0.65f)) * (0.6f + if (i % 2 == 0) bass else mid)).coerceIn(0.18f, 0.86f)
        val bh = size.height * hFrac
        val col = if (i % 3 == 0) Color(0xFF7CD4FF) else if (i % 3 == 1) Color(0xFFFF76B8) else Color(0xFFCCFF00)
        drawRect(Color(0xFF11131E), Offset(i * bw + 3f, size.height - bh), Size(bw - 6f, bh))
        drawRect(col, Offset(i * bw + 3f, size.height - bh), Size(bw - 6f, bh), style = Stroke(2.4f))
        // Lit windows
        var wy = size.height - bh + 12f
        while (wy < size.height - 12f) {
            drawRect(col.copy(alpha = 0.65f), Offset(i * bw + 9f, wy), Size((bw - 18f).coerceAtLeast(4f), 6f))
            wy += 16f
        }
    }
}

private fun DrawScope.drawMagneticFluxField(phase: Float, bass: Float) {
    drawRect(Color(0xFF10121B))
    val pL = Offset(size.width * 0.28f, size.height * 0.5f)
    val pR = Offset(size.width * 0.72f, size.height * 0.5f)
    for (r in 1..6) {
        val rad = size.minDimension * (0.08f + r * 0.065f) + sin(phase + r).toFloat() * (6f + bass * 10f)
        drawCircle(Color(0xFFC7B8FF).copy(alpha = 0.65f - r * 0.08f), rad, pL, style = Stroke(2.5f))
        drawCircle(Color(0xFF7CD4FF).copy(alpha = 0.65f - r * 0.08f), rad, pR, style = Stroke(2.5f))
    }
    drawCircle(Color(0xFFCCFF00), 18f, pL)
    drawCircle(Color(0xFFFF76B8), 18f, pR)
}

private fun DrawScope.drawSwissPulseMatrix(phase: Float, bass: Float, mid: Float) {
    drawRect(Color(0xFFFAF6EE))
    val cols = 9
    val rows = 7
    val cw = size.width / cols
    val ch = size.height / rows
    for (r in 0 until rows) for (c in 0 until cols) {
        val wave = abs(sin(phase + r * 0.55f + c * 0.45f))
        val rad = (minOf(cw, ch) * 0.14f) + wave * (minOf(cw, ch) * (0.24f + bass * 0.12f))
        val col = when ((r + c) % 3) {
            0 -> Color(0xFF111114)
            1 -> Color(0xFFCCFF00)
            else -> Color(0xFFFF48B0)
        }
        drawCircle(col, rad, Offset(c * cw + cw * 0.5f, r * ch + ch * 0.5f))
        if (col != Color(0xFF111114)) {
            drawCircle(Color(0xFF111114), rad, Offset(c * cw + cw * 0.5f, r * ch + ch * 0.5f), style = Stroke(2.2f))
        }
    }
}

private fun DrawScope.drawMercuryRipple(phase: Float, bass: Float) {
    drawRect(Color(0xFF0A1118))
    val c = Offset(size.width / 2f, size.height / 2f)
    for (i in 0 until 8) {
        val frac = ((phase * 0.25f + i / 8f) % 1f)
        val r = frac * size.minDimension * 0.52f
        val alpha = (1f - frac).coerceIn(0f, 1f)
        drawCircle(Color(0xFF00F5B8).copy(alpha = alpha), r, c, style = Stroke(width = 3f + bass * 5f))
    }
    drawCircle(Color(0xFFCCFF00), size.minDimension * (0.09f + bass * 0.05f), c)
}

private fun DrawScope.drawBounzyStageVisualizer(phase: Float, bass: Float) {
    drawRect(Color(0xFF131522))
    // Twin diagonal concert spotlights
    val beamL = Path().apply { moveTo(0f, 0f); lineTo(size.width * 0.65f, size.height); lineTo(size.width * 0.25f, size.height); close() }
    val beamR = Path().apply { moveTo(size.width, 0f); lineTo(size.width * 0.75f, size.height); lineTo(size.width * 0.35f, size.height); close() }
    drawPath(beamL, Color(0x28CCFF00))
    drawPath(beamR, Color(0x28FF76B8))
    // Floor stage risers
    drawRect(Color(0xFF1F2438), Offset(0f, size.height * 0.74f), Size(size.width, size.height * 0.26f))
    drawLine(Color(0xFFCCFF00), Offset(0f, size.height * 0.74f), Offset(size.width, size.height * 0.74f), 4f)
    // Bouncing mini Bounzy silhouette
    val hop = abs(sin(phase * 1.8f)) * size.height * (0.10f + bass * 0.08f)
    val bw = size.minDimension * 0.28f
    val bh = size.minDimension * 0.24f
    val tl = Offset(size.width * 0.5f - bw * 0.5f, size.height * 0.70f - bh - hop)
    drawRoundRect(Color(0xFFCCFF00), tl, Size(bw, bh), CornerRadius(bw * 0.36f, bw * 0.36f))
    drawRoundRect(Color(0xFF111114), tl, Size(bw, bh), CornerRadius(bw * 0.36f, bw * 0.36f), style = Stroke(4f))
}

private fun DrawScope.drawManilaJeepneyArt(phase: Float, bass: Float) {
    drawRect(Color(0xFF161925))
    // Classic stainless chrome jeepney grille + twin headlights + colorful neon roof stripe
    drawRoundRect(Color(0xFFFFD84D), Offset(size.width * 0.14f, size.height * 0.14f), Size(size.width * 0.72f, size.height * 0.72f), CornerRadius(24f, 24f))
    drawRoundRect(Color(0xFF111114), Offset(size.width * 0.14f, size.height * 0.14f), Size(size.width * 0.72f, size.height * 0.72f), CornerRadius(24f, 24f), style = Stroke(5f))
    // Windshield
    drawRoundRect(Color(0xFF1E293B), Offset(size.width * 0.22f, size.height * 0.24f), Size(size.width * 0.56f, size.height * 0.22f), CornerRadius(12f, 12f))
    // Vertical chrome radiator bars
    for (i in 0..6) {
        val x = size.width * (0.34f + i * 0.052f)
        drawLine(Color(0xFF111114), Offset(x, size.height * 0.54f), Offset(x, size.height * 0.78f), 5f, cap = StrokeCap.Round)
    }
    // Glowing bass-pulsing headlights
    val lampR = size.minDimension * (0.065f + bass * 0.02f)
    drawCircle(Color(0xFFCCFF00), lampR, Offset(size.width * 0.24f, size.height * 0.66f))
    drawCircle(Color(0xFFCCFF00), lampR, Offset(size.width * 0.76f, size.height * 0.66f))
    drawCircle(Color(0xFF111114), lampR, Offset(size.width * 0.24f, size.height * 0.66f), style = Stroke(4f))
    drawCircle(Color(0xFF111114), lampR, Offset(size.width * 0.76f, size.height * 0.66f), style = Stroke(4f))
}

private fun DrawScope.drawShibuyaVinylArt(phase: Float) {
    drawRect(Color(0xFF2B1C14))
    val c = Offset(size.width * 0.5f, size.height * 0.52f)
    val r = size.minDimension * 0.36f
    drawCircle(Color(0xFF111114), r, c)
    for (g in 1..4) drawCircle(Color(0x33FFD84D), r * (0.38f + g * 0.13f), c, style = Stroke(2f))
    drawCircle(Color(0xFFFF8A65), r * 0.30f, c)
    drawCircle(Color(0xFFFAF6EE), r * 0.07f, c)
    // Tonearm
    drawLine(Color(0xFFE2E8F0), Offset(size.width * 0.82f, size.height * 0.20f), Offset(c.x + r * 0.45f, c.y + sin(phase).toFloat() * 6f), 6f, cap = StrokeCap.Round)
}

private fun DrawScope.drawSeoulCassetteArt(phase: Float, bass: Float) {
    drawRect(Color(0xFFFFE4F4))
    val body = RectFHelper(size.width * 0.12f, size.height * 0.20f, size.width * 0.76f, size.height * 0.60f)
    drawRoundRect(Color(0xFF111114), Offset(body.x + 8f, body.y + 8f), Size(body.w, body.h), CornerRadius(18f, 18f))
    drawRoundRect(Color(0xFFFF76B8), Offset(body.x, body.y), Size(body.w, body.h), CornerRadius(18f, 18f))
    drawRoundRect(Color(0xFF111114), Offset(body.x, body.y), Size(body.w, body.h), CornerRadius(18f, 18f), style = Stroke(5f))
    drawRoundRect(Color(0xFF161925), Offset(body.x + body.w * 0.14f, body.y + body.h * 0.28f), Size(body.w * 0.72f, body.h * 0.38f), CornerRadius(10f, 10f))
    val spoolR = body.h * (0.14f + bass * 0.02f)
    drawCircle(Color(0xFFCCFF00), spoolR, Offset(body.x + body.w * 0.33f, body.y + body.h * 0.47f))
    drawCircle(Color(0xFF7CD4FF), spoolR, Offset(body.x + body.w * 0.67f, body.y + body.h * 0.47f))
}

private fun DrawScope.drawBauhausHornArt(phase: Float) {
    drawRect(Color(0xFFFAF6EE))
    drawCircle(Color(0xFFFFD84D), size.minDimension * 0.30f, Offset(size.width * 0.34f, size.height * 0.48f))
    val horn = Path().apply {
        moveTo(size.width * 0.34f, size.height * 0.48f)
        lineTo(size.width * 0.84f, size.height * 0.20f)
        lineTo(size.width * 0.84f, size.height * 0.76f)
        close()
    }
    drawPath(horn, Color(0xFF2563EB))
    drawPath(horn, Color(0xFF111114), style = Stroke(5f, join = StrokeJoin.Round))
    drawRect(Color(0xFFE11D48), Offset(size.width * 0.14f, size.height * 0.70f), Size(size.width * 0.30f, size.height * 0.16f))
    drawRect(Color(0xFF111114), Offset(size.width * 0.14f, size.height * 0.70f), Size(size.width * 0.30f, size.height * 0.16f), style = Stroke(4f))
}

private fun DrawScope.drawRisoTurntableArt(phase: Float) {
    drawRect(Color(0xFFFFFDF4))
    for (y in 0..10) for (x in 0..10) {
        drawCircle(Color(0x26FF48B0), 3.2f, Offset(x * size.width / 10f, y * size.height / 10f))
    }
    drawCircle(Color(0xFFCCFF00), size.minDimension * 0.34f, Offset(size.width * 0.48f, size.height * 0.50f))
    drawCircle(Color(0xFF111114), size.minDimension * 0.34f, Offset(size.width * 0.52f, size.height * 0.52f), style = Stroke(5f))
    drawCircle(Color(0xFFFF48B0), size.minDimension * 0.12f, Offset(size.width * 0.50f, size.height * 0.51f))
}

private fun DrawScope.drawConcreteBoomboxArt(phase: Float, bass: Float) {
    drawRect(Color(0xFFD6D3CD))
    val wR = size.minDimension * (0.20f + bass * 0.03f)
    listOf(0.28f, 0.72f).forEach { xf ->
        val ctr = Offset(size.width * xf, size.height * 0.54f)
        drawCircle(Color(0xFF14161F), wR, ctr)
        drawCircle(Color(0xFF8CFF9B), wR * 0.55f, ctr, style = Stroke(4f))
        drawCircle(Color(0xFFCCFF00), wR * 0.24f, ctr)
    }
    drawRect(Color(0xFF111114), Offset(size.width * 0.24f, size.height * 0.16f), Size(size.width * 0.52f, 10f))
}

private fun DrawScope.drawMidnightSynthArt(phase: Float, mid: Float) {
    drawRect(Color(0xFF111322))
    val keys = 10
    val kw = (size.width * 0.80f) / keys
    val startX = size.width * 0.10f
    for (i in 0 until keys) {
        val lit = ((phase * 3).toInt() % keys) == i
        drawRoundRect(if (lit) Color(0xFFCCFF00) else Color(0xFFFAF6EE), Offset(startX + i * kw, size.height * 0.50f), Size(kw - 4f, size.height * 0.36f), CornerRadius(6f, 6f))
        drawRoundRect(Color(0xFF111114), Offset(startX + i * kw, size.height * 0.50f), Size(kw - 4f, size.height * 0.36f), CornerRadius(6f, 6f), style = Stroke(3f))
    }
    for (k in 0..3) {
        drawCircle(Color(0xFFC7B8FF), 14f, Offset(size.width * (0.22f + k * 0.18f), size.height * 0.30f))
        drawCircle(Color(0xFF111114), 14f, Offset(size.width * (0.22f + k * 0.18f), size.height * 0.30f), style = Stroke(3f))
    }
}

private fun DrawScope.drawCyberMiniDiscArt(phase: Float, treble: Float) {
    drawRect(Color(0xFF0A141A))
    drawRoundRect(Color(0xFF1B2B36), Offset(size.width * 0.16f, size.height * 0.16f), Size(size.width * 0.68f, size.height * 0.68f), CornerRadius(20f, 20f))
    drawRoundRect(Color(0xFF00F5B8), Offset(size.width * 0.16f, size.height * 0.16f), Size(size.width * 0.68f, size.height * 0.68f), CornerRadius(20f, 20f), style = Stroke(4.5f))
    drawCircle(Color(0xFF7CD4FF), size.minDimension * 0.22f, Offset(size.width * 0.48f, size.height * 0.52f), style = Stroke(4f))
    // Sliding metallic shutter
    drawRect(Color(0xFFE2E8F0), Offset(size.width * 0.62f, size.height * 0.22f), Size(size.width * 0.16f, size.height * 0.56f))
}

private data class RectFHelper(val x: Float, val y: Float, val w: Float, val h: Float)

@Composable
fun BounzeMasterArtAndVisualizerGalleryDialog(
    isPlaying: Boolean,
    onSelectBoard: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    var filterCat by remember { mutableStateOf("ALL") }
    var activeBoard by remember { mutableStateOf(BounzeMasterArtAndVisualizerCatalog.boards.first()) }
    val filtered = remember(filterCat) {
        if (filterCat == "ALL") BounzeMasterArtAndVisualizerCatalog.boards
        else BounzeMasterArtAndVisualizerCatalog.boards.filter { it.category == filterCat }
    }

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = !tokens.palette.isDark) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.palette.bg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text("NEO-BRUTAL ART & VISUALIZERS", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                    Text("16 Signature Live Boards", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 21.sp, fontWeight = FontWeight.Black)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(tokens.palette.surface).border(2.dp, tokens.palette.borderColor, CircleShape).clickable(onClick = onDismiss),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.palette.ink)
                }
            }

            Spacer(Modifier.height(10.dp))

            // Large Live Interactive Stage Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(2.4.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp)),
            ) {
                BounzeMasterVisualBoardCanvas(
                    boardId = activeBoard.id,
                    isPlaying = isPlaying || true,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(activeBoard.accent)
                        .border(1.5.dp, Color(0xFF111114), RoundedCornerShape(8.dp))
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                    Text("${activeBoard.title} | ${activeBoard.subtitle}", color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                }
            }

            Spacer(Modifier.height(10.dp))

            // Filter Pills
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ALL" to "ALL (16)", "VISUALIZER" to "VISUALIZERS (8)", "ART_PRINT" to "ART PRINTS (8)").forEach { (id, lbl) ->
                    val on = filterCat == id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (on) Color(0xFFCCFF00) else tokens.palette.surface)
                            .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(9.dp))
                            .clickable { filterCat = id }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(lbl, color = if (on) Color(0xFF111114) else tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                items(filtered.chunked(2), key = { it.first().id }) { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { board ->
                            val selected = activeBoard.id == board.id
                            Column(
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(tokens.palette.surface)
                                    .border(if (selected) 2.6.dp else 1.5.dp, if (selected) board.accent else tokens.palette.borderColor, RoundedCornerShape(14.dp))
                                    .clickable {
                                        activeBoard = board
                                        onSelectBoard(board.id)
                                    }
                                    .padding(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1.45f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.4.dp, Color(0xFF111114), RoundedCornerShape(10.dp)),
                                ) {
                                    BounzeMasterVisualBoardCanvas(boardId = board.id, isPlaying = selected, modifier = Modifier.fillMaxSize())
                                }
                                Text(board.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 12.5.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                Text(board.subtitle, color = tokens.palette.inkMuted, fontSize = 10.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
