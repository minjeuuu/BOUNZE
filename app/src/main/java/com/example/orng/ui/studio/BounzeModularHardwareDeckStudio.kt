package com.example.orng.ui.studio

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.MusicNote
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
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
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.audio.AudioTelemetry
import com.example.orng.data.TrackEntity
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// ─────────────────────────────────────────────────────────────────────────────
// BOUNZE! Industrial Hardware Deck Studio — Shared Primitives & Precision Math
// Dieter Rams / Teenage Engineering × Tactile Neobrutalism
// ─────────────────────────────────────────────────────────────────────────────

private fun parseDeckHexColor(hex: String, fallback: Color): Color {
    return try {
        val clean = hex.trim().removePrefix("#")
        val value = clean.toLong(16)
        when (clean.length) {
            6 -> Color((0xFF000000L or value).toInt())
            8 -> Color(value.toInt())
            else -> fallback
        }
    } catch (_: Throwable) {
        fallback
    }
}

private fun formatTabularClockMs(ms: Long, includeTenths: Boolean = false): String {
    val safeMs = ms.coerceAtLeast(0L)
    val totalSeconds = safeMs / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return if (includeTenths) {
        val tenths = (safeMs % 1000L) / 100L
        String.format(Locale.US, "%02d:%02d.%d", minutes, seconds, tenths)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

private fun formatRulerTickTime(ms: Long): String {
    val safeMs = ms.coerceAtLeast(0L)
    val totalSeconds = safeMs / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}

private fun formatSampleRateLabel(sampleRateHz: Int): String {
    val safe = sampleRateHz.coerceAtLeast(8000)
    return if (safe % 1000 == 0) {
        "${safe / 1000}K"
    } else {
        String.format(Locale.US, "%.1fK", safe / 1000f)
    }
}

private fun formatPeakDb(level: Float): String {
    val clamped = level.coerceIn(0.0008f, 1.25f)
    val db = (20f * log10(clamped)).coerceIn(-60f, 3.0f)
    return if (db >= -0.05f) {
        String.format(Locale.US, "+%.1fdB", abs(db))
    } else {
        String.format(Locale.US, "%.1fdB", db)
    }
}

private fun buildSerialCode(trackId: String): String {
    var hash = 2166136261L
    for (ch in trackId) {
        hash = hash xor ch.code.toLong()
        hash = (hash * 16777619L) and 0x7FFFFFFFL
    }
    val num = (hash % 9000L) + 1000L
    return "SN-M01-$num"
}

private fun parseTrackWaveformPeaks(
    peaksJson: String,
    trackSeed: String,
    bpm: Int,
    targetCount: Int
): FloatArray {
    val parsed = ArrayList<Float>(targetCount)
    val trimmed = peaksJson.trim()
    if (trimmed.length > 2 && trimmed.startsWith("[") && trimmed.endsWith("]")) {
        val body = trimmed.substring(1, trimmed.length - 1)
        if (body.isNotBlank()) {
            val tokens = body.split(",")
            for (raw in tokens) {
                val v = raw.trim().toFloatOrNull()
                if (v != null && v.isFinite()) {
                    parsed.add(v.coerceIn(0.06f, 1f))
                }
            }
        }
    }

    if (parsed.size >= 8) {
        return FloatArray(targetCount) { i ->
            val pos = i.toFloat() / (targetCount - 1).coerceAtLeast(1) * (parsed.size - 1)
            val lo = pos.toInt().coerceIn(0, parsed.lastIndex)
            val hi = (lo + 1).coerceIn(0, parsed.lastIndex)
            val frac = pos - lo
            (parsed[lo] * (1f - frac) + parsed[hi] * frac).coerceIn(0.08f, 1f)
        }
    }

    // Deterministic architectural envelope seeded from track identity and tempo
    var seed = 0x517CC1B7L
    for (c in trackSeed) {
        seed = (seed * 31L + c.code.toLong()) and 0x7FFFFFFFL
    }
    val phaseA = ((seed % 360L) / 360f) * (2f * PI.toFloat())
    val phaseB = (((seed / 7L) % 360L) / 360f) * (2f * PI.toFloat())
    val tempoFactor = (bpm.coerceIn(60, 180) / 110f)

    return FloatArray(targetCount) { idx ->
        val t = idx.toFloat() / (targetCount - 1).coerceAtLeast(1)
        // Musical macro-dynamics: intro ramp -> verse -> chorus peak -> bridge dip -> outro taper
        val macroEnvelope = when {
            t < 0.11f -> 0.34f + (t / 0.11f) * 0.30f
            t < 0.34f -> 0.56f + 0.14f * sin((t - 0.11f) * 14f + phaseA)
            t < 0.64f -> 0.78f + 0.16f * sin((t - 0.34f) * 18f + phaseB)
            t < 0.80f -> 0.52f + 0.18f * cos((t - 0.64f) * 16f + phaseA)
            else -> (0.72f * (1f - (t - 0.80f) / 0.22f)).coerceAtLeast(0.18f)
        }
        val transientA = abs(sin(t * 28f * tempoFactor + phaseA)) * 0.24f
        val transientB = abs(cos(t * 63f * tempoFactor + phaseB)) * 0.16f
        val microNoise = (((seed xor (idx.toLong() * 2654435761L)) and 0xFFL) / 255f) * 0.14f
        (macroEnvelope * 0.74f + transientA + transientB + microNoise).coerceIn(0.12f, 0.98f)
    }
}

private data class TimelineSectionMarker(
    val code: String,
    val label: String,
    val startFraction: Float,
    val endFraction: Float
)

private fun buildTrackSectionMarkers(trackId: String): List<TimelineSectionMarker> {
    var seed = 17
    for (c in trackId) {
        seed = (seed * 37 + c.code) and 0x7FFF
    }
    val jitterA = ((seed % 11) - 5) * 0.006f
    val jitterB = (((seed / 13) % 11) - 5) * 0.007f
    val jitterC = (((seed / 29) % 11) - 5) * 0.006f
    val p1 = (0.12f + jitterA).coerceIn(0.08f, 0.16f)
    val p2 = (0.36f + jitterB).coerceIn(0.30f, 0.42f)
    val p3 = (0.66f + jitterC).coerceIn(0.60f, 0.72f)
    val p4 = (0.84f + jitterA * 0.5f).coerceIn(0.80f, 0.89f)
    return listOf(
        TimelineSectionMarker("01", "INTRO", 0.00f, p1),
        TimelineSectionMarker("02", "VERSE", p1, p2),
        TimelineSectionMarker("03", "CHORUS", p2, p3),
        TimelineSectionMarker("04", "BRIDGE", p3, p4),
        TimelineSectionMarker("05", "OUTRO", p4, 1.00f)
    )
}

private fun DrawScope.drawMachinedScrew(
    center: Offset,
    radius: Float,
    metalLight: Color,
    metalDark: Color,
    slotAngleDeg: Float = 38f
) {
    // Countersunk bevel cavity
    drawCircle(
        color = metalDark.copy(alpha = 0.65f),
        radius = radius * 1.18f,
        center = center
    )
    // Machined screw head
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(metalLight, metalDark),
            start = Offset(center.x - radius, center.y - radius),
            end = Offset(center.x + radius, center.y + radius)
        ),
        radius = radius,
        center = center
    )
    // Subtle outer rim highlight
    drawCircle(
        color = Color.White.copy(alpha = 0.18f),
        radius = radius * 0.92f,
        center = center,
        style = Stroke(width = 0.8f)
    )
    // Hex / slotted screwdriver notch
    val rad = slotAngleDeg * (PI.toFloat() / 180f)
    val dx = cos(rad) * radius * 0.64f
    val dy = sin(rad) * radius * 0.64f
    drawLine(
        color = Color.Black.copy(alpha = 0.68f),
        start = Offset(center.x - dx, center.y - dy),
        end = Offset(center.x + dx, center.y + dy),
        strokeWidth = (radius * 0.28f).coerceAtLeast(1.2f),
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawAnodizedChassisSurface(
    baseTop: Color,
    baseBottom: Color,
    topHighlight: Color,
    bottomSeam: Color,
    outerBorder: Color,
    cornerRadiusPx: Float,
    grainAlpha: Float = 0.035f
) {
    val cr = CornerRadius(cornerRadiusPx, cornerRadiusPx)
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(baseTop, baseBottom)
        ),
        cornerRadius = cr
    )
    // Horizontal anodized brushed micro-lines
    val lineStep = 6f
    var y = 8f
    var row = 0
    while (y < size.height - 8f) {
        val alpha = if (row % 2 == 0) grainAlpha else grainAlpha * 0.45f
        drawLine(
            color = if (row % 3 == 0) Color.White.copy(alpha = alpha) else Color.Black.copy(alpha = alpha),
            start = Offset(4f, y),
            end = Offset(size.width - 4f, y),
            strokeWidth = 0.7f
        )
        y += lineStep
        row++
    }
    // Top specular chamfer line
    drawLine(
        color = topHighlight,
        start = Offset(cornerRadiusPx, 1.2f),
        end = Offset(size.width - cornerRadiusPx, 1.2f),
        strokeWidth = 1.4f
    )
    // Bottom recessed seam shadow
    drawLine(
        color = bottomSeam,
        start = Offset(cornerRadiusPx, size.height - 1.2f),
        end = Offset(size.width - cornerRadiusPx, size.height - 1.2f),
        strokeWidth = 1.5f
    )
    // Crisp structural chassis perimeter
    drawRoundRect(
        color = outerBorder,
        cornerRadius = cr,
        style = Stroke(width = 1.6f)
    )
}

private fun DrawScope.drawStatusLed(
    center: Offset,
    radius: Float,
    color: Color,
    isLit: Boolean,
    bezelColor: Color = Color(0xFF0A0C0F)
) {
    drawCircle(
        color = bezelColor,
        radius = radius * 1.38f,
        center = center
    )
    if (isLit) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = 0.55f), Color.Transparent),
                center = center,
                radius = radius * 3.1f
            ),
            radius = radius * 3.1f,
            center = center
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.90f), color, color.copy(alpha = 0.85f)),
                center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
                radius = radius * 1.1f
            ),
            radius = radius,
            center = center
        )
    } else {
        drawCircle(
            color = color.copy(alpha = 0.20f),
            radius = radius,
            center = center
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.12f),
            radius = radius * 0.35f,
            center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f)
        )
    }
}

private enum class HardwareGlyphType {
    PREV,
    PLAY,
    PAUSE,
    NEXT,
    LOOP
}

private fun DrawScope.drawHardwareTransportGlyph(
    type: HardwareGlyphType,
    tint: Color
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val cy = h * 0.5f
    val r = min(w, h) * 0.36f

    when (type) {
        HardwareGlyphType.PLAY -> {
            val path = Path().apply {
                moveTo(cx - r * 0.62f, cy - r * 0.92f)
                lineTo(cx + r * 0.96f, cy)
                lineTo(cx - r * 0.62f, cy + r * 0.92f)
                close()
            }
            drawPath(path = path, color = tint)
        }
        HardwareGlyphType.PAUSE -> {
            val barW = r * 0.44f
            val barH = r * 1.70f
            val gap = r * 0.34f
            drawRoundRect(
                color = tint,
                topLeft = Offset(cx - gap * 0.5f - barW, cy - barH * 0.5f),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(2f, 2f)
            )
            drawRoundRect(
                color = tint,
                topLeft = Offset(cx + gap * 0.5f, cy - barH * 0.5f),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(2f, 2f)
            )
        }
        HardwareGlyphType.PREV -> {
            val barW = r * 0.26f
            val barH = r * 1.48f
            drawRoundRect(
                color = tint,
                topLeft = Offset(cx - r * 0.92f, cy - barH * 0.5f),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(1.5f, 1.5f)
            )
            val tri = Path().apply {
                moveTo(cx + r * 0.88f, cy - r * 0.78f)
                lineTo(cx - r * 0.46f, cy)
                lineTo(cx + r * 0.88f, cy + r * 0.78f)
                close()
            }
            drawPath(path = tri, color = tint)
        }
        HardwareGlyphType.NEXT -> {
            val barW = r * 0.26f
            val barH = r * 1.48f
            drawRoundRect(
                color = tint,
                topLeft = Offset(cx + r * 0.66f, cy - barH * 0.5f),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(1.5f, 1.5f)
            )
            val tri = Path().apply {
                moveTo(cx - r * 0.88f, cy - r * 0.78f)
                lineTo(cx + r * 0.46f, cy)
                lineTo(cx - r * 0.88f, cy + r * 0.78f)
                close()
            }
            drawPath(path = tri, color = tint)
        }
        HardwareGlyphType.LOOP -> {
            val stroke = Stroke(width = (r * 0.24f).coerceAtLeast(2f), cap = StrokeCap.Round, join = StrokeJoin.Round)
            val left = cx - r * 0.86f
            val right = cx + r * 0.86f
            val top = cy - r * 0.52f
            val bottom = cy + r * 0.52f
            val path = Path().apply {
                moveTo(left + r * 0.22f, top)
                lineTo(right - r * 0.22f, top)
                lineTo(right, top + r * 0.26f)
                lineTo(right, bottom - r * 0.26f)
                lineTo(right - r * 0.22f, bottom)
                lineTo(left + r * 0.22f, bottom)
                lineTo(left, bottom - r * 0.26f)
                lineTo(left, top + r * 0.26f)
                close()
            }
            drawPath(path = path, color = tint, style = stroke)
            // Directional arrow chevron on top rail
            val arrow = Path().apply {
                moveTo(cx + r * 0.14f, top - r * 0.30f)
                lineTo(cx + r * 0.48f, top)
                lineTo(cx + r * 0.14f, top + r * 0.30f)
            }
            drawPath(path = arrow, color = tint, style = stroke)
        }
    }
}

private fun DrawScope.drawSpeakerPerforationMatrix(
    holeColor: Color,
    pulseAccent: Color,
    energy: Float,
    cols: Int = 9,
    rows: Int = 5
) {
    val padX = size.width * 0.10f
    val padY = size.height * 0.14f
    val stepX = (size.width - padX * 2f) / (cols - 1).coerceAtLeast(1)
    val stepY = (size.height - padY * 2f) / (rows - 1).coerceAtLeast(1)
    val centerCol = (cols - 1) * 0.5f
    val centerRow = (rows - 1) * 0.5f
    val maxDist = sqrt(centerCol * centerCol + centerRow * centerRow).coerceAtLeast(1f)
    val baseRadius = (min(stepX, stepY) * 0.26f).coerceIn(1.5f, 3.2f)

    for (r in 0 until rows) {
        for (c in 0 until cols) {
            val dx = c - centerCol
            val dy = r - centerRow
            val normDist = sqrt(dx * dx + dy * dy) / maxDist
            val x = padX + c * stepX
            val y = padY + r * stepY
            val reactiveFactor = ((1f - normDist) * energy).coerceIn(0f, 1f)
            // Micro countersunk lip
            drawCircle(
                color = Color.White.copy(alpha = 0.09f),
                radius = baseRadius * 1.18f,
                center = Offset(x, y + 0.6f)
            )
            // Acoustic perforation hole
            drawCircle(
                color = holeColor,
                radius = baseRadius,
                center = Offset(x, y)
            )
            if (reactiveFactor > 0.14f) {
                drawCircle(
                    color = pulseAccent.copy(alpha = (reactiveFactor * 0.52f).coerceIn(0f, 0.55f)),
                    radius = baseRadius * 0.55f,
                    center = Offset(x, y)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// STAGE 1: BounzeModularSynthDeckStage — Machined Modular Hardware Audio Deck
// ─────────────────────────────────────────────────────────────────────────────

private enum class ModularChassisEdition(
    val shortLabel: String,
    val code: String,
    val chassisTop: Color,
    val chassisBottom: Color,
    val chassisBevelTop: Color,
    val chassisSeamBottom: Color,
    val chassisBorder: Color,
    val panelRecess: Color,
    val panelHairline: Color,
    val inkPrimary: Color,
    val inkMuted: Color,
    val accent: Color,
    val accentOnKey: Color,
    val keycapTop: Color,
    val keycapBottom: Color,
    val keycapWell: Color,
    val keycapInk: Color,
    val knobRimLight: Color,
    val knobRimDark: Color,
    val knobCapTop: Color,
    val knobCapBottom: Color,
    val screwLight: Color,
    val screwDark: Color,
    val vfdGlassBg: Color,
    val vfdPhosphorPrimary: Color,
    val vfdPhosphorSecondary: Color,
    val speakerHole: Color
) {
    GRAPHITE(
        shortLabel = "GRAPHITE",
        code = "ED-01",
        chassisTop = Color(0xFF1C1E24),
        chassisBottom = Color(0xFF121418),
        chassisBevelTop = Color(0xFF343844),
        chassisSeamBottom = Color(0xFF07080A),
        chassisBorder = Color(0xFF2B2F39),
        panelRecess = Color(0xFF0E1014),
        panelHairline = Color(0xFF2B2F3A),
        inkPrimary = Color(0xFFEDEAE2),
        inkMuted = Color(0xFF8C92A0),
        accent = Color(0xFFFF4D1A),
        accentOnKey = Color(0xFFFDFBF7),
        keycapTop = Color(0xFF282B33),
        keycapBottom = Color(0xFF1A1C22),
        keycapWell = Color(0xFF090A0D),
        keycapInk = Color(0xFFEBE8E0),
        knobRimLight = Color(0xFF474C59),
        knobRimDark = Color(0xFF17191F),
        knobCapTop = Color(0xFF2E323C),
        knobCapBottom = Color(0xFF1B1E25),
        screwLight = Color(0xFF5A6070),
        screwDark = Color(0xFF1D2027),
        vfdGlassBg = Color(0xFF080D10),
        vfdPhosphorPrimary = Color(0xFF5BF5B0),
        vfdPhosphorSecondary = Color(0xFFFF7A3D),
        speakerHole = Color(0xFF08090C)
    ),
    STUDIO_BONE(
        shortLabel = "BONE",
        code = "ED-02",
        chassisTop = Color(0xFFF5F2EB),
        chassisBottom = Color(0xFFE6E1D6),
        chassisBevelTop = Color(0xFFFFFFFF),
        chassisSeamBottom = Color(0xFFB8B1A2),
        chassisBorder = Color(0xFFC8C1B2),
        panelRecess = Color(0xFFDDD7C9),
        panelHairline = Color(0xFFC2BBA9),
        inkPrimary = Color(0xFF17181C),
        inkMuted = Color(0xFF5F6169),
        accent = Color(0xFFE84818),
        accentOnKey = Color(0xFFFCFBF8),
        keycapTop = Color(0xFFFAF7F0),
        keycapBottom = Color(0xFFE4DEC8),
        keycapWell = Color(0xFFABA495),
        keycapInk = Color(0xFF1A1C21),
        knobRimLight = Color(0xFFFFFFFF),
        knobRimDark = Color(0xFFB5AE9F),
        knobCapTop = Color(0xFFF2EEE5),
        knobCapBottom = Color(0xFFD5CFC1),
        screwLight = Color(0xFFD8D2C5),
        screwDark = Color(0xFF8C8678),
        vfdGlassBg = Color(0xFF111518),
        vfdPhosphorPrimary = Color(0xFFFF9B30),
        vfdPhosphorSecondary = Color(0xFF57E2C2),
        speakerHole = Color(0xFF2B2C30)
    ),
    FIELD_ALUMINUM(
        shortLabel = "ALU",
        code = "ED-03",
        chassisTop = Color(0xFFD8DCE2),
        chassisBottom = Color(0xFFC0C6CF),
        chassisBevelTop = Color(0xFFF4F6F9),
        chassisSeamBottom = Color(0xFF8C939E),
        chassisBorder = Color(0xFFA2A9B5),
        panelRecess = Color(0xFFB5BCC6),
        panelHairline = Color(0xFF98A0AC),
        inkPrimary = Color(0xFF15181E),
        inkMuted = Color(0xFF4C5360),
        accent = Color(0xFF1B5BFF),
        accentOnKey = Color(0xFFF8FAFF),
        keycapTop = Color(0xFFE9ECF1),
        keycapBottom = Color(0xFFCFD5DE),
        keycapWell = Color(0xFF7D8591),
        keycapInk = Color(0xFF171A21),
        knobRimLight = Color(0xFFF1F4F8),
        knobRimDark = Color(0xFF8A929E),
        knobCapTop = Color(0xFFE2E6EC),
        knobCapBottom = Color(0xFFB8C0CB),
        screwLight = Color(0xFFE2E6EC),
        screwDark = Color(0xFF737B88),
        vfdGlassBg = Color(0xFF0A0F16),
        vfdPhosphorPrimary = Color(0xFF6AE4FF),
        vfdPhosphorSecondary = Color(0xFFFFAA3B),
        speakerHole = Color(0xFF252A33)
    ),
    SIGNAL_ORANGE(
        shortLabel = "SIGNAL",
        code = "ED-04",
        chassisTop = Color(0xFFEA4C1D),
        chassisBottom = Color(0xFFCC3B12),
        chassisBevelTop = Color(0xFFFF7A4F),
        chassisSeamBottom = Color(0xFF802108),
        chassisBorder = Color(0xFFA82D0B),
        panelRecess = Color(0xFF18191D),
        panelHairline = Color(0xFFAD310D),
        inkPrimary = Color(0xFF141417),
        inkMuted = Color(0xFF3E160A),
        accent = Color(0xFFF4F1EA),
        accentOnKey = Color(0xFF141417),
        keycapTop = Color(0xFF24262C),
        keycapBottom = Color(0xFF16181D),
        keycapWell = Color(0xFF5D1906),
        keycapInk = Color(0xFFF3EFE6),
        knobRimLight = Color(0xFF424652),
        knobRimDark = Color(0xFF13151A),
        knobCapTop = Color(0xFF2A2D35),
        knobCapBottom = Color(0xFF17191F),
        screwLight = Color(0xFF3A3E48),
        screwDark = Color(0xFF14161A),
        vfdGlassBg = Color(0xFF0A0B0E),
        vfdPhosphorPrimary = Color(0xFFFFB443),
        vfdPhosphorSecondary = Color(0xFF5BF5B0),
        speakerHole = Color(0xFF3C1408)
    )
}

private enum class ModularScopeMode(val label: String) {
    DUAL("DUAL"),
    SCOPE("WAVE"),
    FFT_24("FFT-24"),
    PHASE("XY-PH")
}

@Composable
fun BounzeModularSynthDeckStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    bpm: Int,
    progressFraction: Float,
    onSeekFraction: (Float) -> Unit = {},
    onTogglePlay: () -> Unit = {},
    onPrev: () -> Unit = {},
    onNext: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val haptics = LocalHapticFeedback.current
    val monoFont = tokens.monoFont
    val displayFont = tokens.displayFont

    // Hardware edition & display state
    var edition by remember { mutableStateOf(ModularChassisEdition.GRAPHITE) }
    var scopeMode by remember { mutableStateOf(ModularScopeMode.DUAL) }
    var loopEnabled by remember { mutableStateOf(false) }

    // Interactive rotary encoder parameters (normalized 0f..1f)
    var driveAmount by remember { mutableFloatStateOf(0.32f) }  // 0.0 .. +12.0 dB harmonic saturation
    var widthAmount by remember { mutableFloatStateOf(0.56f) }  // 0% .. 200% stereo field spread
    var toneAmount by remember { mutableFloatStateOf(0.64f) }   // 0.8 kHz .. 16.0 kHz filter tilt

    // Scrub gesture overlay state
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(progressFraction.coerceIn(0f, 1f)) }
    val activeProgress = if (isScrubbing) scrubFraction else progressFraction.coerceIn(0f, 1f)

    // Smooth animated chassis palette transitions when switching anodized editions
    val chassisTop by animateColorAsState(edition.chassisTop, tween(260), label = "modChassisTop")
    val chassisBottom by animateColorAsState(edition.chassisBottom, tween(260), label = "modChassisBot")
    val chassisBorder by animateColorAsState(edition.chassisBorder, tween(260), label = "modChassisBorder")
    val panelRecess by animateColorAsState(edition.panelRecess, tween(260), label = "modPanelRecess")
    val inkPrimary by animateColorAsState(edition.inkPrimary, tween(220), label = "modInkPrimary")
    val inkMuted by animateColorAsState(edition.inkMuted, tween(220), label = "modInkMuted")
    val accentColor by animateColorAsState(edition.accent, tween(240), label = "modAccent")
    val vfdPrimary by animateColorAsState(edition.vfdPhosphorPrimary, tween(240), label = "modVfdPrim")
    val vfdSecondary by animateColorAsState(edition.vfdPhosphorSecondary, tween(240), label = "modVfdSec")

    // Real-time 24-bar FFT & stereo scope physics buffers
    val fftBars = remember { mutableStateListOf<Float>().apply { repeat(24) { add(0.05f) } } }
    val fftPeaks = remember { mutableStateListOf<Float>().apply { repeat(24) { add(0.07f) } } }
    val fftPeakHold = remember { FloatArray(24) }
    val waveLeft = remember { mutableStateListOf<Float>().apply { repeat(48) { add(0f) } } }
    val waveRight = remember { mutableStateListOf<Float>().apply { repeat(48) { add(0f) } } }

    var vuLeftSmooth by remember { mutableFloatStateOf(0f) }
    var vuRightSmooth by remember { mutableFloatStateOf(0f) }
    var clipLatchTimer by remember { mutableFloatStateOf(0f) }
    var beatClockPhase by remember { mutableFloatStateOf(0f) }
    var subBassBreath by remember { mutableFloatStateOf(0f) }
    var animClock by remember { mutableFloatStateOf(0f) }

    val latestTelemetry by rememberUpdatedState(telemetry)
    val latestPlaying by rememberUpdatedState(isPlaying)
    val latestBpm by rememberUpdatedState(bpm.coerceIn(50, 220))
    val latestDrive by rememberUpdatedState(driveAmount)
    val latestWidth by rememberUpdatedState(widthAmount)
    val latestTone by rememberUpdatedState(toneAmount)

    // 60/120fps Hardware DSP Telemetry Ballistics Loop
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (lastNanos == 0L) 0.016f else ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = now
                animClock = (animClock + dt) % 3600f

                val tel = latestTelemetry
                val playing = latestPlaying
                val driveGain = 1.0f + latestDrive * 1.45f
                val stereoSpread = 0.25f + latestWidth * 1.50f
                val toneTilt = (latestTone - 0.5f) * 0.90f

                // Beat LED phase accumulator synchronized to track BPM
                if (playing) {
                    val beatsPerSec = latestBpm / 60f
                    beatClockPhase = (beatClockPhase + dt * beatsPerSec) % 1f
                }

                // Clip indicator hold latch (stays illuminated 0.85s after a real clip peak)
                if (tel.isClipping || (playing && tel.peakLevel > 0.94f && latestDrive > 0.78f)) {
                    clipLatchTimer = 0.85f
                } else {
                    clipLatchTimer = (clipLatchTimer - dt).coerceAtLeast(0f)
                }

                // Ballistic stereo VU smoothing
                val idleFloor = if (playing) 0.08f + 0.04f * sin(animClock * 5.2f) else 0f
                val targetL = if (playing) {
                    ((tel.leftVu * 0.84f + tel.rmsLevel * 0.28f + idleFloor) * (0.85f + latestDrive * 0.30f)).coerceIn(0f, 1f)
                } else 0f
                val targetR = if (playing) {
                    ((tel.rightVu * 0.84f + tel.rmsLevel * 0.28f + idleFloor * 0.92f) * (0.85f + latestDrive * 0.30f)).coerceIn(0f, 1f)
                } else 0f

                val vuAtk = (dt * 26f).coerceAtMost(1f)
                val vuRel = (dt * 8.5f).coerceAtMost(1f)
                vuLeftSmooth += (targetL - vuLeftSmooth) * if (targetL > vuLeftSmooth) vuAtk else vuRel
                vuRightSmooth += (targetR - vuRightSmooth) * if (targetR > vuRightSmooth) vuAtk else vuRel

                val targetBreath = if (playing) {
                    (tel.subBassEnergy * 0.72f + tel.beatPulse * 0.38f + idleFloor * 0.5f).coerceIn(0f, 1f)
                } else 0f
                subBassBreath += (targetBreath - subBassBreath) * (dt * 14f).coerceAtMost(1f)

                // Resample 32-bin telemetry FFT into 24 precision hardware analyzer bars with tone tilt
                val bins = tel.fftBins
                for (i in 0 until 24) {
                    val normBand = i / 23f
                    val srcPos = normBand * (bins.size - 1).coerceAtLeast(1)
                    val lo = srcPos.toInt().coerceIn(0, (bins.size - 1).coerceAtLeast(0))
                    val hi = (lo + 1).coerceIn(0, (bins.size - 1).coerceAtLeast(0))
                    val frac = srcPos - lo
                    val rawBin = if (bins.isNotEmpty()) {
                        bins[lo] * (1f - frac) + bins[hi] * frac
                    } else 0f

                    // Spectral tilt driven by the physical TONE encoder
                    val tiltMultiplier = (1f + (normBand - 0.5f) * toneTilt).coerceIn(0.45f, 1.55f)
                    val harmonicRipple = if (playing) {
                        val energyFloor = (tel.overallEnergy * 0.35f + 0.06f)
                        (abs(sin(animClock * (3.2f + i * 0.41f) + i * 0.7f)) * energyFloor * 0.42f)
                    } else 0f

                    val targetBar = if (playing) {
                        ((rawBin * 0.92f + harmonicRipple) * tiltMultiplier * (0.85f + latestDrive * 0.28f)).coerceIn(0.04f, 1f)
                    } else {
                        0.02f
                    }

                    val cur = fftBars[i]
                    val rate = if (targetBar > cur) (dt * 30f).coerceAtMost(1f) else (dt * 9.5f).coerceAtMost(1f)
                    val next = cur + (targetBar - cur) * rate
                    fftBars[i] = next

                    if (next >= fftPeaks[i]) {
                        fftPeaks[i] = next
                        fftPeakHold[i] = 0.42f
                    } else {
                        fftPeakHold[i] = (fftPeakHold[i] - dt).coerceAtLeast(0f)
                        if (fftPeakHold[i] <= 0f) {
                            fftPeaks[i] = (fftPeaks[i] - dt * 0.52f).coerceAtLeast(next)
                        }
                    }
                }

                // Synthesize stereo scope traces from telemetry.waveform + Drive / Width / Tone encoders
                val rawWave = tel.waveform
                val baseAmp = if (playing) {
                    (0.24f + tel.rmsLevel * 0.62f + tel.beatPulse * 0.18f).coerceIn(0.14f, 0.95f)
                } else 0.02f
                val freqScale = 1.6f + latestTone * 2.8f

                for (i in 0 until 48) {
                    val u = i / 47f
                    val window = sin(u * PI.toFloat()).coerceIn(0f, 1f)
                    val srcPos = u * (rawWave.size - 1).coerceAtLeast(1)
                    val lo = srcPos.toInt().coerceIn(0, (rawWave.size - 1).coerceAtLeast(0))
                    val hi = (lo + 1).coerceIn(0, (rawWave.size - 1).coerceAtLeast(0))
                    val frac = srcPos - lo
                    val sample = if (rawWave.isNotEmpty()) {
                        rawWave[lo] * (1f - frac) + rawWave[hi] * frac
                    } else 0f

                    val carrierL = sin(u * PI.toFloat() * 2f * freqScale + animClock * 8.5f) * baseAmp * 0.52f
                    val carrierR = sin(u * PI.toFloat() * 2f * freqScale + animClock * 8.5f + stereoSpread * 1.15f) * baseAmp * 0.48f

                    val rawL = (sample * 0.72f + carrierL) * driveGain * window
                    val rawR = (sample * 0.65f * (1f - latestWidth * 0.25f) + carrierR) * driveGain * window

                    // Soft tube/diode saturation curve from DRIVE encoder
                    val satL = (rawL / (1f + abs(rawL) * (0.4f + latestDrive * 1.2f))).coerceIn(-0.96f, 0.96f)
                    val satR = (rawR / (1f + abs(rawR) * (0.4f + latestDrive * 1.2f))).coerceIn(-0.96f, 0.96f)

                    val smoothRate = (dt * 24f).coerceAtMost(1f)
                    waveLeft[i] = waveLeft[i] + (satL - waveLeft[i]) * smoothRate
                    waveRight[i] = waveRight[i] + (satR - waveRight[i]) * smoothRate
                }
            }
        }
    }

    val trackSeedColor = remember(track.artSeedColorHex) {
        parseDeckHexColor(track.artSeedColorHex, Color(0xFF4F6BFF))
    }
    val serialNumber = remember(track.id) { buildSerialCode(track.id) }
    val beatLedLit = isPlaying && (beatClockPhase < 0.20f || telemetry.beatPulse > 0.58f)
    val clipLedLit = clipLatchTimer > 0f

    val safeDurationMs = track.durationMs.coerceAtLeast(1000L)
    val displayPosMs = (activeProgress * safeDurationMs).toLong()

    // Outer Machined Anodized Chassis Container
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .drawBehind {
                drawAnodizedChassisSurface(
                    baseTop = chassisTop,
                    baseBottom = chassisBottom,
                    topHighlight = edition.chassisBevelTop,
                    bottomSeam = edition.chassisSeamBottom,
                    outerBorder = chassisBorder,
                    cornerRadiusPx = 18.dp.toPx(),
                    grainAlpha = if (edition == ModularChassisEdition.STUDIO_BONE) 0.022f else 0.036f
                )
                // Four machined corner hex-socket mounting bolts
                val inset = 13.dp.toPx()
                val screwR = 4.2.dp.toPx()
                drawMachinedScrew(Offset(inset, inset), screwR, edition.screwLight, edition.screwDark, 34f)
                drawMachinedScrew(Offset(size.width - inset, inset), screwR, edition.screwLight, edition.screwDark, -28f)
                drawMachinedScrew(Offset(inset, size.height - inset), screwR, edition.screwLight, edition.screwDark, 72f)
                drawMachinedScrew(Offset(size.width - inset, size.height - inset), screwR, edition.screwLight, edition.screwDark, 15f)
            }
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ── 1. SILKSCREENED INSTRUMENT HEADER & LED TELEMETRY RAIL ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 6.dp, height = 16.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(accentColor)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "BOUNZE // MOD-01",
                            color = inkPrimary,
                            fontFamily = monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            letterSpacing = 1.4.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${track.codec.uppercase(Locale.US)} · ${track.bitDepth}B · ${formatSampleRateLabel(track.sampleRateHz)} · ${bpm.coerceIn(40, 240)} BPM",
                            color = inkMuted,
                            fontFamily = monoFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 9.5.sp,
                            letterSpacing = 0.6.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Hardware LED Cluster: HI-RES / LOCK / CLIP
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(panelRecess.copy(alpha = 0.85f))
                        .border(1.dp, edition.panelHairline, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    ModularLedIndicatorChip(
                        label = if (track.isHiRes) "HI-RES" else "PCM",
                        ledColor = Color(0xFF4ADE80),
                        isLit = true,
                        labelColor = Color(0xFFD5DAE4),
                        monoFont = monoFont
                    )
                    ModularLedIndicatorChip(
                        label = "SYNC",
                        ledColor = Color(0xFFFBBF24),
                        isLit = beatLedLit,
                        labelColor = Color(0xFFD5DAE4),
                        monoFont = monoFont
                    )
                    ModularLedIndicatorChip(
                        label = "CLIP",
                        ledColor = Color(0xFFFF3B30),
                        isLit = clipLedLit,
                        labelColor = Color(0xFFD5DAE4),
                        monoFont = monoFont
                    )
                }
            }

            // ── 2. ANODIZED CHASSIS EDITION SELECTOR RAIL ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(panelRecess.copy(alpha = 0.65f))
                    .border(1.dp, edition.panelHairline, RoundedCornerShape(8.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ModularChassisEdition.entries.forEach { candidate ->
                    val selected = candidate == edition
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (selected) accentColor else Color.Transparent
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (!selected) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    edition = candidate
                                }
                            }
                            .padding(vertical = 5.dp, horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = candidate.shortLabel,
                            color = if (selected) edition.accentOnKey else Color(0xFFB4BAC6),
                            fontFamily = monoFont,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 9.5.sp,
                            letterSpacing = 0.8.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // ── 3. RECESSED ARTWORK WINDOW + METADATA + SPEAKER PERFORATION MATRIX ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Machined Recessed Album Artwork Window
                Box(
                    modifier = Modifier
                        .size(78.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(edition.keycapWell)
                        .border(1.2.dp, edition.panelHairline, RoundedCornerShape(10.dp))
                        .padding(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(7.dp))
                            .background(trackSeedColor.copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!track.artUri.isNullOrBlank()) {
                            AsyncImage(
                                model = track.artUri,
                                contentDescription = track.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Album,
                                contentDescription = null,
                                tint = inkPrimary.copy(alpha = 0.72f),
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        // Subtle recessed optical glass top edge sheen
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawLine(
                                color = Color.White.copy(alpha = 0.24f),
                                start = Offset(4f, 1f),
                                end = Offset(size.width - 4f, 1f),
                                strokeWidth = 1.2f
                            )
                            drawRoundRect(
                                color = Color.Black.copy(alpha = 0.34f),
                                cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                                style = Stroke(width = 1.5f)
                            )
                        }
                    }
                }

                // Silkscreened Track Specification Block
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = track.title.ifBlank { "UNTITLED PROGRAM" },
                        color = inkPrimary,
                        fontFamily = displayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist.ifBlank { "STUDIO MASTER" },
                        color = inkMuted,
                        fontFamily = monoFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(panelRecess.copy(alpha = 0.85f))
                                .border(0.8.dp, edition.panelHairline, RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (track.musicalKey.isNotBlank()) "KEY ${track.musicalKey}" else serialNumber,
                                color = Color(0xFFDCE1EC),
                                fontFamily = monoFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 9.sp,
                                letterSpacing = 0.5.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(panelRecess.copy(alpha = 0.85f))
                                .border(0.8.dp, edition.panelHairline, RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (isPlaying) "RUN" else "HOLD",
                                color = if (isPlaying) vfdPrimary else Color(0xFF9EA5B4),
                                fontFamily = monoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                letterSpacing = 0.8.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Precision Dieter Rams Dot-Matrix Acoustic Grille
                Box(
                    modifier = Modifier
                        .size(width = 66.dp, height = 66.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(0.9.dp, edition.panelHairline.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawSpeakerPerforationMatrix(
                            holeColor = edition.speakerHole,
                            pulseAccent = accentColor,
                            energy = subBassBreath,
                            cols = 7,
                            rows = 7
                        )
                    }
                }
            }

            // ── 4. RECESSED GLASS VFD PHOSPHOR SCOPE + 24-BAR FFT + SCRUB GROOVE ──
            ModularVfdPhosphorWindow(
                edition = edition,
                scopeMode = scopeMode,
                onSelectMode = { mode ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scopeMode = mode
                },
                fftBars = fftBars,
                fftPeaks = fftPeaks,
                waveLeft = waveLeft,
                waveRight = waveRight,
                vuLeft = vuLeftSmooth,
                vuRight = vuRightSmooth,
                isClipping = clipLedLit,
                isPlaying = isPlaying,
                progressFraction = activeProgress,
                displayPosMs = displayPosMs,
                durationMs = safeDurationMs,
                vfdPrimary = vfdPrimary,
                vfdSecondary = vfdSecondary,
                monoFont = monoFont,
                onScrubStart = { frac ->
                    isScrubbing = true
                    scrubFraction = frac
                },
                onScrubMove = { frac ->
                    scrubFraction = frac
                },
                onScrubEnd = { frac ->
                    isScrubbing = false
                    scrubFraction = frac
                    onSeekFraction(frac)
                }
            )

            // ── 5. INTERACTIVE MACHINED ROTARY ENCODERS (DRIVE / WIDTH / TONE) ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(panelRecess.copy(alpha = 0.42f))
                    .border(1.dp, edition.panelHairline.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MachinedRotaryEncoder(
                    label = "DRIVE",
                    value = driveAmount,
                    defaultResetValue = 0.32f,
                    readoutText = String.format(Locale.US, "+%.1f dB", driveAmount * 12f),
                    edition = edition,
                    accentColor = accentColor,
                    inkPrimary = inkPrimary,
                    inkMuted = inkMuted,
                    monoFont = monoFont,
                    onValueChange = { driveAmount = it },
                    modifier = Modifier.weight(1f)
                )
                MachinedRotaryEncoder(
                    label = "WIDTH",
                    value = widthAmount,
                    defaultResetValue = 0.56f,
                    readoutText = "${(widthAmount * 200f).roundToInt()}%",
                    edition = edition,
                    accentColor = accentColor,
                    inkPrimary = inkPrimary,
                    inkMuted = inkMuted,
                    monoFont = monoFont,
                    onValueChange = { widthAmount = it },
                    modifier = Modifier.weight(1f)
                )
                MachinedRotaryEncoder(
                    label = "TONE",
                    value = toneAmount,
                    defaultResetValue = 0.64f,
                    readoutText = String.format(Locale.US, "%.1fkHz", 0.8f + toneAmount * 15.2f),
                    edition = edition,
                    accentColor = accentColor,
                    inkPrimary = inkPrimary,
                    inkMuted = inkMuted,
                    monoFont = monoFont,
                    onValueChange = { toneAmount = it },
                    modifier = Modifier.weight(1f)
                )
            }

            // ── 6. PHYSICAL MECHANICAL TRANSPORT KEYCAP BANK (PREV / PLAY / NEXT / LOOP) ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MechanicalTransportKeycap(
                    legend = "PREV",
                    glyph = HardwareGlyphType.PREV,
                    isActive = false,
                    isPrimaryAccent = false,
                    ledColor = vfdPrimary,
                    edition = edition,
                    accentColor = accentColor,
                    monoFont = monoFont,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onPrev()
                    },
                    modifier = Modifier.weight(1f)
                )
                MechanicalTransportKeycap(
                    legend = if (isPlaying) "PAUSE" else "PLAY",
                    glyph = if (isPlaying) HardwareGlyphType.PAUSE else HardwareGlyphType.PLAY,
                    isActive = isPlaying,
                    isPrimaryAccent = true,
                    ledColor = Color(0xFF4ADE80),
                    edition = edition,
                    accentColor = accentColor,
                    monoFont = monoFont,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onTogglePlay()
                    },
                    modifier = Modifier.weight(1.45f)
                )
                MechanicalTransportKeycap(
                    legend = "NEXT",
                    glyph = HardwareGlyphType.NEXT,
                    isActive = false,
                    isPrimaryAccent = false,
                    ledColor = vfdPrimary,
                    edition = edition,
                    accentColor = accentColor,
                    monoFont = monoFont,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onNext()
                    },
                    modifier = Modifier.weight(1f)
                )
                MechanicalTransportKeycap(
                    legend = "LOOP",
                    glyph = HardwareGlyphType.LOOP,
                    isActive = loopEnabled,
                    isPrimaryAccent = false,
                    ledColor = Color(0xFFFBBF24),
                    edition = edition,
                    accentColor = accentColor,
                    monoFont = monoFont,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        loopEnabled = !loopEnabled
                    },
                    modifier = Modifier.weight(0.95f)
                )
            }
        }
    }
}

@Composable
private fun ModularLedIndicatorChip(
    label: String,
    ledColor: Color,
    isLit: Boolean,
    labelColor: Color,
    monoFont: FontFamily
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Canvas(modifier = Modifier.size(8.dp)) {
            drawStatusLed(
                center = center,
                radius = size.minDimension * 0.34f,
                color = ledColor,
                isLit = isLit
            )
        }
        Text(
            text = label,
            color = if (isLit) labelColor else labelColor.copy(alpha = 0.55f),
            fontFamily = monoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 8.5.sp,
            letterSpacing = 0.6.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ModularVfdPhosphorWindow(
    edition: ModularChassisEdition,
    scopeMode: ModularScopeMode,
    onSelectMode: (ModularScopeMode) -> Unit,
    fftBars: List<Float>,
    fftPeaks: List<Float>,
    waveLeft: List<Float>,
    waveRight: List<Float>,
    vuLeft: Float,
    vuRight: Float,
    isClipping: Boolean,
    isPlaying: Boolean,
    progressFraction: Float,
    displayPosMs: Long,
    durationMs: Long,
    vfdPrimary: Color,
    vfdSecondary: Color,
    monoFont: FontFamily,
    onScrubStart: (Float) -> Unit,
    onScrubMove: (Float) -> Unit,
    onScrubEnd: (Float) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var lastDetentBucket by remember { mutableIntStateOf(-1) }
    val latestProgress by rememberUpdatedState(progressFraction)
    val latestOnScrubStart by rememberUpdatedState(onScrubStart)
    val latestOnScrubMove by rememberUpdatedState(onScrubMove)
    val latestOnScrubEnd by rememberUpdatedState(onScrubEnd)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF06080A))
            .border(1.4.dp, edition.panelHairline, RoundedCornerShape(12.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Recessed Glass VFD Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(edition.vfdGlassBg)
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val gridColor = vfdPrimary.copy(alpha = 0.09f)

                // Phosphor calibration graticule grid
                val vDivs = 8
                val hDivs = 4
                for (i in 1 until vDivs) {
                    val x = w * i / vDivs
                    drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 0.9f)
                }
                for (j in 1 until hDivs) {
                    val y = h * j / hDivs
                    drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 0.9f)
                }
                // Center axis hairline
                drawLine(
                    color = vfdPrimary.copy(alpha = 0.17f),
                    start = Offset(0f, h * 0.5f),
                    end = Offset(w, h * 0.5f),
                    strokeWidth = 1f
                )

                val vuAreaHeight = 20.dp.toPx()
                val scopeBottom = h - vuAreaHeight - 4.dp.toPx()

                clipRect(0f, 0f, w, scopeBottom) {
                    when (scopeMode) {
                        ModularScopeMode.DUAL -> {
                            drawVfd24BarFft(
                                bars = fftBars,
                                peaks = fftPeaks,
                                topY = 8.dp.toPx(),
                                bottomY = scopeBottom - 4.dp.toPx(),
                                primary = vfdPrimary,
                                secondary = vfdSecondary,
                                alphaScale = 0.52f
                            )
                            drawVfdStereoWaveform(
                                waveLeft = waveLeft,
                                waveRight = waveRight,
                                topY = 6.dp.toPx(),
                                bottomY = scopeBottom - 6.dp.toPx(),
                                primary = vfdPrimary,
                                secondary = vfdSecondary
                            )
                        }
                        ModularScopeMode.SCOPE -> {
                            drawVfdStereoWaveform(
                                waveLeft = waveLeft,
                                waveRight = waveRight,
                                topY = 8.dp.toPx(),
                                bottomY = scopeBottom - 8.dp.toPx(),
                                primary = vfdPrimary,
                                secondary = vfdSecondary,
                                strokeBoost = 1.25f
                            )
                        }
                        ModularScopeMode.FFT_24 -> {
                            drawVfd24BarFft(
                                bars = fftBars,
                                peaks = fftPeaks,
                                topY = 10.dp.toPx(),
                                bottomY = scopeBottom - 4.dp.toPx(),
                                primary = vfdPrimary,
                                secondary = vfdSecondary,
                                alphaScale = 1.0f
                            )
                        }
                        ModularScopeMode.PHASE -> {
                            drawVfdPhaseLissajous(
                                waveLeft = waveLeft,
                                waveRight = waveRight,
                                topY = 6.dp.toPx(),
                                bottomY = scopeBottom - 6.dp.toPx(),
                                primary = vfdPrimary,
                                secondary = vfdSecondary
                            )
                        }
                    }
                }

                // Dual Stereo Segmented VFD VU Strip along bottom of glass window
                drawVfdStereoVuRail(
                    leftLevel = vuLeft,
                    rightLevel = vuRight,
                    topY = scopeBottom + 3.dp.toPx(),
                    height = vuAreaHeight - 4.dp.toPx(),
                    primary = vfdPrimary,
                    secondary = vfdSecondary,
                    isClipping = isClipping
                )

                // Subtle CRT/VFD horizontal phosphor scanlines
                var sy = 2f
                while (sy < h) {
                    drawLine(
                        color = Color.Black.copy(alpha = 0.16f),
                        start = Offset(0f, sy),
                        end = Offset(w, sy),
                        strokeWidth = 0.8f
                    )
                    sy += 4.5f
                }

                // Anti-reflective diagonal optical glass sheen
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.08f),
                            Color.Transparent,
                            Color.Transparent,
                            Color.White.copy(alpha = 0.03f)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(w * 0.72f, h * 0.85f)
                    )
                )
            }

            // Top-left & Top-right crisp VFD status micro-legends inside the glass
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "VFD // ${scopeMode.label}",
                    color = vfdPrimary.copy(alpha = 0.85f),
                    fontFamily = monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.5.sp,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isPlaying) "L/R ${formatPeakDb(max(vuLeft, vuRight))}" else "STANDBY",
                    color = vfdSecondary.copy(alpha = 0.9f),
                    fontFamily = monoFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 8.5.sp,
                    letterSpacing = 0.5.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Scope Mode Micro-Selector + Live Timecode Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                ModularScopeMode.entries.forEach { mode ->
                    val selected = mode == scopeMode
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (selected) vfdPrimary.copy(alpha = 0.22f) else Color(0xFF13161C))
                            .border(
                                width = 0.9.dp,
                                color = if (selected) vfdPrimary.copy(alpha = 0.85f) else Color(0xFF272C36),
                                shape = RoundedCornerShape(4.dp)
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelectMode(mode) }
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = mode.label,
                            color = if (selected) vfdPrimary else Color(0xFF8890A0),
                            fontFamily = monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.5.sp,
                            letterSpacing = 0.6.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Text(
                text = "${formatTabularClockMs(displayPosMs)} / ${formatTabularClockMs(durationMs)}",
                color = Color(0xFFDDE2EC),
                fontFamily = monoFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp,
                letterSpacing = 0.5.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Scrubbable Precision Machined Progress Groove
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0E1116))
                .border(0.9.dp, Color(0xFF242933), RoundedCornerShape(6.dp))
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        latestOnScrubEnd(frac)
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            lastDetentBucket = (frac * 20f).toInt()
                            latestOnScrubStart(frac)
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val bucket = (frac * 20f).toInt()
                            if (bucket != lastDetentBucket) {
                                lastDetentBucket = bucket
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            latestOnScrubMove(frac)
                        },
                        onDragEnd = {
                            latestOnScrubEnd(latestProgress)
                        },
                        onDragCancel = {
                            latestOnScrubEnd(latestProgress)
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val padX = 10.dp.toPx()
                val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                val trackY = size.height * 0.56f

                // Calibrated ruler ticks above the milled groove
                val tickCount = 24
                for (i in 0..tickCount) {
                    val tx = padX + usableW * (i.toFloat() / tickCount)
                    val isMajor = i % 6 == 0
                    val tickH = if (isMajor) 5.dp.toPx() else 2.5.dp.toPx()
                    drawLine(
                        color = if (isMajor) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.13f),
                        start = Offset(tx, 3.dp.toPx()),
                        end = Offset(tx, 3.dp.toPx() + tickH),
                        strokeWidth = if (isMajor) 1.1f else 0.8f
                    )
                }

                // Milled dark channel groove
                drawRoundRect(
                    color = Color(0xFF040507),
                    topLeft = Offset(padX, trackY - 3.dp.toPx()),
                    size = Size(usableW, 6.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )

                // Phosphor active fill
                val fillW = usableW * progressFraction.coerceIn(0f, 1f)
                if (fillW > 1f) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(vfdPrimary.copy(alpha = 0.72f), vfdPrimary)
                        ),
                        topLeft = Offset(padX, trackY - 2.2.dp.toPx()),
                        size = Size(fillW, 4.4.dp.toPx()),
                        cornerRadius = CornerRadius(2.2.dp.toPx(), 2.2.dp.toPx())
                    )
                }

                // Machined precision cursor block
                val cursorX = padX + fillW
                val cursorW = 10.dp.toPx()
                val cursorH = 14.dp.toPx()
                drawRoundRect(
                    color = Color(0xFFEBE8E0),
                    topLeft = Offset(cursorX - cursorW * 0.5f, trackY - cursorH * 0.5f),
                    size = Size(cursorW, cursorH),
                    cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
                )
                drawLine(
                    color = vfdSecondary,
                    start = Offset(cursorX, trackY - cursorH * 0.34f),
                    end = Offset(cursorX, trackY + cursorH * 0.34f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

private fun DrawScope.drawVfd24BarFft(
    bars: List<Float>,
    peaks: List<Float>,
    topY: Float,
    bottomY: Float,
    primary: Color,
    secondary: Color,
    alphaScale: Float
) {
    val count = bars.size.coerceAtMost(24)
    if (count == 0) return
    val padX = 8.dp.toPx()
    val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
    val usableH = (bottomY - topY).coerceAtLeast(1f)
    val slotW = usableW / count
    val barW = (slotW * 0.66f).coerceAtLeast(2.5f)
    val segCount = 12
    val segGap = 1.6f
    val segH = ((usableH - segGap * (segCount - 1)) / segCount).coerceAtLeast(1.5f)

    for (i in 0 until count) {
        val level = bars[i].coerceIn(0f, 1f)
        val peak = peaks.getOrElse(i) { level }.coerceIn(0f, 1f)
        val x = padX + i * slotW + (slotW - barW) * 0.5f
        val litSegs = (level * segCount).roundToInt().coerceIn(0, segCount)

        for (s in 0 until segCount) {
            val segY = bottomY - (s + 1) * segH - s * segGap
            val isLit = s < litSegs
            val segColor = when {
                s >= segCount - 2 -> Color(0xFFFF4D3D)
                s >= segCount - 4 -> secondary
                else -> primary
            }
            if (isLit) {
                drawRoundRect(
                    color = segColor.copy(alpha = (0.88f * alphaScale).coerceIn(0.15f, 0.95f)),
                    topLeft = Offset(x, segY),
                    size = Size(barW, segH),
                    cornerRadius = CornerRadius(1.2f, 1.2f)
                )
            } else if (alphaScale > 0.7f) {
                drawRoundRect(
                    color = primary.copy(alpha = 0.06f),
                    topLeft = Offset(x, segY),
                    size = Size(barW, segH),
                    cornerRadius = CornerRadius(1.2f, 1.2f)
                )
            }
        }

        // Ballistic peak-hold phosphor cap
        val peakY = (bottomY - peak * usableH).coerceIn(topY, bottomY - 2f)
        drawRoundRect(
            color = if (peak > 0.84f) Color(0xFFFF5A4E) else secondary.copy(alpha = 0.92f),
            topLeft = Offset(x, peakY),
            size = Size(barW, 2.2.dp.toPx()),
            cornerRadius = CornerRadius(1f, 1f)
        )
    }
}

private fun DrawScope.drawVfdStereoWaveform(
    waveLeft: List<Float>,
    waveRight: List<Float>,
    topY: Float,
    bottomY: Float,
    primary: Color,
    secondary: Color,
    strokeBoost: Float = 1f
) {
    val n = min(waveLeft.size, waveRight.size)
    if (n < 2) return
    val padX = 6.dp.toPx()
    val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
    val midY = (topY + bottomY) * 0.5f
    val amp = (bottomY - topY) * 0.44f

    val pathL = Path()
    val pathR = Path()
    for (i in 0 until n) {
        val x = padX + usableW * (i.toFloat() / (n - 1))
        val yL = midY - waveLeft[i] * amp
        val yR = midY - waveRight[i] * amp
        if (i == 0) {
            pathL.moveTo(x, yL)
            pathR.moveTo(x, yR)
        } else {
            val prevX = padX + usableW * ((i - 1).toFloat() / (n - 1))
            val ctrlX = (prevX + x) * 0.5f
            val prevYL = midY - waveLeft[i - 1] * amp
            val prevYR = midY - waveRight[i - 1] * amp
            pathL.quadraticTo(prevX, prevYL, ctrlX, (prevYL + yL) * 0.5f)
            pathR.quadraticTo(prevX, prevYR, ctrlX, (prevYR + yR) * 0.5f)
        }
    }

    // Right channel secondary phosphor halo + crisp trace
    drawPath(
        path = pathR,
        color = secondary.copy(alpha = 0.24f),
        style = Stroke(width = 4.6f * strokeBoost, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = pathR,
        color = secondary.copy(alpha = 0.82f),
        style = Stroke(width = 1.6f * strokeBoost, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Left channel primary phosphor glow + core beam
    drawPath(
        path = pathL,
        color = primary.copy(alpha = 0.28f),
        style = Stroke(width = 5.4f * strokeBoost, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = pathL,
        color = primary,
        style = Stroke(width = 2.0f * strokeBoost, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawVfdPhaseLissajous(
    waveLeft: List<Float>,
    waveRight: List<Float>,
    topY: Float,
    bottomY: Float,
    primary: Color,
    secondary: Color
) {
    val n = min(waveLeft.size, waveRight.size)
    if (n < 2) return
    val cx = size.width * 0.5f
    val cy = (topY + bottomY) * 0.5f
    val radius = min(size.width * 0.36f, (bottomY - topY) * 0.44f)

    // Calibration goniometer diamond & crosshairs
    drawCircle(
        color = primary.copy(alpha = 0.16f),
        radius = radius,
        center = Offset(cx, cy),
        style = Stroke(width = 1f)
    )
    drawLine(
        color = primary.copy(alpha = 0.14f),
        start = Offset(cx - radius, cy - radius),
        end = Offset(cx + radius, cy + radius),
        strokeWidth = 0.9f
    )
    drawLine(
        color = primary.copy(alpha = 0.14f),
        start = Offset(cx + radius, cy - radius),
        end = Offset(cx - radius, cy + radius),
        strokeWidth = 0.9f
    )

    val trace = Path()
    for (i in 0 until n) {
        val l = waveLeft[i]
        val r = waveRight[i]
        // Mid/Side rotated 45 deg standard broadcast stereo goniometer projection
        val x = cx + (l - r) * 0.707f * radius
        val y = cy - (l + r) * 0.707f * radius
        if (i == 0) trace.moveTo(x, y) else trace.lineTo(x, y)
    }
    drawPath(
        path = trace,
        color = primary.copy(alpha = 0.25f),
        style = Stroke(width = 5.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = trace,
        color = primary,
        style = Stroke(width = 1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Bright phosphor beam head dot
    val lastL = waveLeft.last()
    val lastR = waveRight.last()
    drawCircle(
        color = secondary,
        radius = 3.2f,
        center = Offset(
            cx + (lastL - lastR) * 0.707f * radius,
            cy - (lastL + lastR) * 0.707f * radius
        )
    )
}

private fun DrawScope.drawVfdStereoVuRail(
    leftLevel: Float,
    rightLevel: Float,
    topY: Float,
    height: Float,
    primary: Color,
    secondary: Color,
    isClipping: Boolean
) {
    val padX = 8.dp.toPx()
    val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
    val rowH = (height - 3.dp.toPx()) * 0.5f
    val segs = 28
    val gap = 1.8f
    val segW = ((usableW - gap * (segs - 1)) / segs).coerceAtLeast(2f)

    fun drawRow(y: Float, level: Float) {
        val lit = (level.coerceIn(0f, 1f) * segs).roundToInt()
        for (i in 0 until segs) {
            val sx = padX + i * (segW + gap)
            val color = when {
                i >= segs - 3 -> if (isClipping) Color(0xFFFF3B30) else Color(0xFFFF5247)
                i >= segs - 7 -> secondary
                else -> primary
            }
            drawRoundRect(
                color = if (i < lit) color else primary.copy(alpha = 0.08f),
                topLeft = Offset(sx, y),
                size = Size(segW, rowH),
                cornerRadius = CornerRadius(1f, 1f)
            )
        }
    }

    drawRow(topY, leftLevel)
    drawRow(topY + rowH + 3.dp.toPx(), rightLevel)
}

@Composable
private fun MachinedRotaryEncoder(
    label: String,
    value: Float,
    defaultResetValue: Float,
    readoutText: String,
    edition: ModularChassisEdition,
    accentColor: Color,
    inkPrimary: Color,
    inkMuted: Color,
    monoFont: FontFamily,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val latestValue by rememberUpdatedState(value)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    var lastDetentStep by remember { mutableIntStateOf((value * 24f).roundToInt()) }
    var isDragging by remember { mutableStateOf(false) }

    val knobScale by animateFloatAsState(
        targetValue = if (isDragging) 1.045f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "rotaryScale_$label"
    )

    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            color = inkMuted,
            fontFamily = monoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            letterSpacing = 1.0.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )

        Box(
            modifier = Modifier
                .size(66.dp)
                .graphicsLayer {
                    scaleX = knobScale
                    scaleY = knobScale
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            lastDetentStep = (defaultResetValue * 24f).roundToInt()
                            latestOnValueChange(defaultResetValue)
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = {
                            isDragging = true
                            lastDetentStep = (latestValue * 24f).roundToInt()
                        },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            val delta = -dragAmount / 180f
                            val updated = (latestValue + delta).coerceIn(0f, 1f)
                            val detent = (updated * 24f).roundToInt()
                            if (detent != lastDetentStep) {
                                lastDetentStep = detent
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            latestOnValueChange(updated)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val outerR = size.minDimension * 0.47f
                val knobR = size.minDimension * 0.34f
                val startDeg = 135f
                val sweepDeg = 270f

                // 25 radial calibrated tick marks around the encoder perimeter
                val ticks = 24
                val activeIndex = (value * ticks).roundToInt()
                for (i in 0..ticks) {
                    val deg = startDeg + sweepDeg * (i.toFloat() / ticks)
                    val rad = deg * (PI.toFloat() / 180f)
                    val isMajor = i % 6 == 0
                    val r0 = outerR - (if (isMajor) 5.5.dp.toPx() else 3.6.dp.toPx())
                    val r1 = outerR
                    val lit = i <= activeIndex
                    drawLine(
                        color = when {
                            lit -> accentColor
                            isMajor -> inkMuted.copy(alpha = 0.58f)
                            else -> inkMuted.copy(alpha = 0.28f)
                        },
                        start = Offset(cx + cos(rad) * r0, cy + sin(rad) * r0),
                        end = Offset(cx + cos(rad) * r1, cy + sin(rad) * r1),
                        strokeWidth = if (isMajor) 1.7f else 1.1f,
                        cap = StrokeCap.Round
                    )
                }

                // Recessed knob shadow skirt
                drawCircle(
                    color = Color.Black.copy(alpha = 0.42f),
                    radius = knobR * 1.07f,
                    center = Offset(cx, cy + 2.dp.toPx())
                )

                // Knurled metallic outer barrel
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(edition.knobRimLight, edition.knobRimDark),
                        start = Offset(cx - knobR, cy - knobR),
                        end = Offset(cx + knobR, cy + knobR)
                    ),
                    radius = knobR,
                    center = Offset(cx, cy)
                )

                // Subtle milled knurling notches around barrel circumference
                val knurlCount = 28
                for (k in 0 until knurlCount) {
                    val a = (k * (360f / knurlCount)) * (PI.toFloat() / 180f)
                    drawLine(
                        color = Color.Black.copy(alpha = 0.24f),
                        start = Offset(cx + cos(a) * (knobR * 0.87f), cy + sin(a) * (knobR * 0.87f)),
                        end = Offset(cx + cos(a) * knobR, cy + sin(a) * knobR),
                        strokeWidth = 1f
                    )
                }

                // Concentric brushed top cap
                val capR = knobR * 0.80f
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(edition.knobCapTop, edition.knobCapBottom),
                        start = Offset(cx - capR, cy - capR),
                        end = Offset(cx + capR, cy + capR)
                    ),
                    radius = capR,
                    center = Offset(cx, cy)
                )

                // Top-left specular machined bevel ring
                drawCircle(
                    color = Color.White.copy(alpha = 0.22f),
                    radius = capR * 0.96f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1f)
                )

                // Carved high-contrast indicator notch rotated to exact angle
                val pointerDeg = startDeg + sweepDeg * value.coerceIn(0f, 1f)
                val pointerRad = pointerDeg * (PI.toFloat() / 180f)
                val pStart = Offset(
                    cx + cos(pointerRad) * (capR * 0.22f),
                    cy + sin(pointerRad) * (capR * 0.22f)
                )
                val pEnd = Offset(
                    cx + cos(pointerRad) * (capR * 0.88f),
                    cy + sin(pointerRad) * (capR * 0.88f)
                )
                drawLine(
                    color = Color.Black.copy(alpha = 0.48f),
                    start = Offset(pStart.x, pStart.y + 1f),
                    end = Offset(pEnd.x, pEnd.y + 1f),
                    strokeWidth = 3.2f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = accentColor,
                    start = pStart,
                    end = pEnd,
                    strokeWidth = 2.4f,
                    cap = StrokeCap.Round
                )
            }
        }

        // Tabular silkscreened numeric parameter readout
        Text(
            text = readoutText,
            color = inkPrimary,
            fontFamily = monoFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 9.5.sp,
            letterSpacing = 0.4.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MechanicalTransportKeycap(
    legend: String,
    glyph: HardwareGlyphType,
    isActive: Boolean,
    isPrimaryAccent: Boolean,
    ledColor: Color,
    edition: ModularChassisEdition,
    accentColor: Color,
    monoFont: FontFamily,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isPressed by remember { mutableStateOf(false) }
    val latestOnClick by rememberUpdatedState(onClick)

    // Real physical mechanical plunger travel depth
    val travelDp by animateDpAsState(
        targetValue = if (isPressed) 3.2.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessHigh),
        label = "keyTravel_$legend"
    )
    val baseSkirtDp by animateDpAsState(
        targetValue = if (isPressed) 1.dp else 4.2.dp,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessHigh),
        label = "keySkirt_$legend"
    )

    val capTopColor = if (isPrimaryAccent) accentColor else edition.keycapTop
    val capBottomColor = if (isPrimaryAccent) lerp(accentColor, Color.Black, 0.18f) else edition.keycapBottom
    val contentTint = if (isPrimaryAccent) edition.accentOnKey else edition.keycapInk

    // Milled keywell housing
    Box(
        modifier = modifier
            .height(58.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(edition.keycapWell)
            .border(1.dp, edition.panelHairline, RoundedCornerShape(10.dp))
            .padding(3.dp)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitFirstDown(requireUnconsumed = false)
                        isPressed = true
                        val up = waitForUpOrCancellation()
                        isPressed = false
                        if (up != null) {
                            latestOnClick()
                        }
                    }
                }
            }
    ) {
        // Plunger cap that physically compresses down into the keywell
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = travelDp, bottom = baseSkirtDp)
                .clip(RoundedCornerShape(7.dp))
                .background(
                    brush = Brush.verticalGradient(listOf(capTopColor, capBottomColor))
                )
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = if (isPressed) 0.08f else 0.22f),
                    shape = RoundedCornerShape(7.dp)
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Integrated recessed LED light-pipe slit along top of keycap
                Box(
                    modifier = Modifier
                        .width(18.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            if (isActive) ledColor else Color.Black.copy(alpha = 0.32f)
                        )
                )

                // Precision geometric vector glyph drawn on Canvas
                Canvas(modifier = Modifier.size(16.dp)) {
                    drawHardwareTransportGlyph(type = glyph, tint = contentTint)
                }

                // Silkscreened keycap legend
                Text(
                    text = legend,
                    color = contentTint.copy(alpha = 0.92f),
                    fontFamily = monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.5.sp,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// STAGE 2: BounzeTimelineScrubStage — Editorial Architectural Timeline Sheet
// ─────────────────────────────────────────────────────────────────────────────

private enum class TimelineSheetFinish(
    val label: String,
    val sheetTop: Color,
    val sheetBottom: Color,
    val sheetBorder: Color,
    val frameOuter: Color,
    val frameInnerBg: Color,
    val hairline: Color,
    val hairlineStrong: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val accent: Color,
    val onAccent: Color,
    val waveUnplayed: Color,
    val wavePlayed: Color,
    val timelineWell: Color,
    val needleCapTop: Color,
    val needleCapBottom: Color
) {
    STUDIO_SHEET(
        label = "BONE",
        sheetTop = Color(0xFFF6F3EC),
        sheetBottom = Color(0xFFECE7DC),
        sheetBorder = Color(0xFFC9C2B3),
        frameOuter = Color(0xFF9E988B),
        frameInnerBg = Color(0xFFE3DDD0),
        hairline = Color(0xFFD1CABE),
        hairlineStrong = Color(0xFF1A1C21),
        inkPrimary = Color(0xFF15161A),
        inkSecondary = Color(0xFF3A3D45),
        inkMuted = Color(0xFF6B6E77),
        accent = Color(0xFFE54517),
        onAccent = Color(0xFFFCFBF8),
        waveUnplayed = Color(0xFFC4BDB0),
        wavePlayed = Color(0xFF1B1D22),
        timelineWell = Color(0xFFEAE5DA),
        needleCapTop = Color(0xFF282B33),
        needleCapBottom = Color(0xFF131519)
    ),
    DARKROOM_PROOF(
        label = "SLATE",
        sheetTop = Color(0xFF17191F),
        sheetBottom = Color(0xFF101216),
        sheetBorder = Color(0xFF2A2E38),
        frameOuter = Color(0xFF424856),
        frameInnerBg = Color(0xFF0C0D11),
        hairline = Color(0xFF262A34),
        hairlineStrong = Color(0xFFE9E6DE),
        inkPrimary = Color(0xFFF0EDE5),
        inkSecondary = Color(0xFFBDC2CE),
        inkMuted = Color(0xFF7D8494),
        accent = Color(0xFFFF5A26),
        onAccent = Color(0xFFFCFBF8),
        waveUnplayed = Color(0xFF323744),
        wavePlayed = Color(0xFFE8E4DC),
        timelineWell = Color(0xFF0D0F13),
        needleCapTop = Color(0xFFF3EFE6),
        needleCapBottom = Color(0xFFC9C3B7)
    )
}

private enum class TimelineDensityMode(val label: String, val barCount: Int) {
    FULL("1X", 76),
    DETAIL("2X", 112)
}

@Composable
fun BounzeTimelineScrubStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onSeekFraction: (Float) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val haptics = LocalHapticFeedback.current
    val monoFont = tokens.monoFont
    val displayFont = tokens.displayFont
    val bodyFont = tokens.bodyFont

    var sheetFinish by remember(tokens.palette.isDark) {
        mutableStateOf(
            if (tokens.palette.isDark) TimelineSheetFinish.DARKROOM_PROOF else TimelineSheetFinish.STUDIO_SHEET
        )
    }
    var densityMode by remember { mutableStateOf(TimelineDensityMode.FULL) }

    val safeDurationMs = max(durationMs, track.durationMs).coerceAtLeast(1000L)
    val liveFraction = (positionMs.coerceIn(0L, safeDurationMs).toFloat() / safeDurationMs.toFloat()).coerceIn(0f, 1f)

    var isDraggingNeedle by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(liveFraction) }
    val activeFraction = if (isDraggingNeedle) dragFraction else liveFraction
    val displayElapsedMs = (activeFraction * safeDurationMs).toLong().coerceIn(0L, safeDurationMs)
    val displayRemainingMs = (safeDurationMs - displayElapsedMs).coerceAtLeast(0L)

    // Smooth animated editorial palette colors
    val sheetTop by animateColorAsState(sheetFinish.sheetTop, tween(240), label = "tlSheetTop")
    val sheetBottom by animateColorAsState(sheetFinish.sheetBottom, tween(240), label = "tlSheetBot")
    val sheetBorder by animateColorAsState(sheetFinish.sheetBorder, tween(240), label = "tlSheetBorder")
    val hairline by animateColorAsState(sheetFinish.hairline, tween(240), label = "tlHairline")
    val inkPrimary by animateColorAsState(sheetFinish.inkPrimary, tween(220), label = "tlInkPrim")
    val inkSecondary by animateColorAsState(sheetFinish.inkSecondary, tween(220), label = "tlInkSec")
    val inkMuted by animateColorAsState(sheetFinish.inkMuted, tween(220), label = "tlInkMuted")
    val accentColor by animateColorAsState(sheetFinish.accent, tween(220), label = "tlAccent")
    val timelineWell by animateColorAsState(sheetFinish.timelineWell, tween(240), label = "tlWell")

    // Deterministic high-resolution track waveform peaks & architectural section markers
    val waveformPeaks = remember(track.id, track.waveformPeaksJson, track.bpm, densityMode) {
        parseTrackWaveformPeaks(
            peaksJson = track.waveformPeaksJson,
            trackSeed = track.id,
            bpm = track.bpm,
            targetCount = densityMode.barCount
        )
    }
    val sections = remember(track.id) { buildTrackSectionMarkers(track.id) }
    val currentSection = remember(activeFraction, sections) {
        sections.lastOrNull { activeFraction >= it.startFraction } ?: sections.first()
    }

    // Subtle real-time pulse bars (20 calibrated micro-meters) & stereo balance needle
    val pulseMeters = remember { mutableStateListOf<Float>().apply { repeat(20) { add(0.06f) } } }
    var beatPulseSmooth by remember { mutableFloatStateOf(0f) }
    var stereoBalanceSmooth by remember { mutableFloatStateOf(0f) }
    var sleevePulseSmooth by remember { mutableFloatStateOf(0f) }
    var clockPhase by remember { mutableFloatStateOf(0f) }

    val latestTelemetry by rememberUpdatedState(telemetry)
    val latestPlaying by rememberUpdatedState(isPlaying)

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (lastNanos == 0L) 0.016f else ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = now
                clockPhase = (clockPhase + dt) % 3600f

                val tel = latestTelemetry
                val playing = latestPlaying
                val bins = tel.fftBins

                val targetBeat = if (playing) (tel.beatPulse * 0.85f + tel.subBassEnergy * 0.35f).coerceIn(0f, 1f) else 0f
                beatPulseSmooth += (targetBeat - beatPulseSmooth) * (dt * 18f).coerceAtMost(1f)
                sleevePulseSmooth += (targetBeat - sleevePulseSmooth) * (dt * 10f).coerceAtMost(1f)

                val targetBal = if (playing) (tel.rightVu - tel.leftVu).coerceIn(-1f, 1f) else 0f
                stereoBalanceSmooth += (targetBal - stereoBalanceSmooth) * (dt * 12f).coerceAtMost(1f)

                for (i in 0 until 20) {
                    val u = i / 19f
                    val srcPos = u * (bins.size - 1).coerceAtLeast(1)
                    val lo = srcPos.toInt().coerceIn(0, (bins.size - 1).coerceAtLeast(0))
                    val hi = (lo + 1).coerceIn(0, (bins.size - 1).coerceAtLeast(0))
                    val frac = srcPos - lo
                    val raw = if (bins.isNotEmpty()) bins[lo] * (1f - frac) + bins[hi] * frac else 0f
                    val shimmer = if (playing) {
                        (0.05f + 0.04f * abs(sin(clockPhase * (3.6f + i * 0.32f) + i)))
                    } else 0f
                    val target = if (playing) {
                        (raw * 0.88f + tel.rmsLevel * 0.16f + shimmer).coerceIn(0.05f, 1f)
                    } else 0.04f
                    val cur = pulseMeters[i]
                    val rate = if (target > cur) (dt * 24f).coerceAtMost(1f) else (dt * 8f).coerceAtMost(1f)
                    pulseMeters[i] = cur + (target - cur) * rate
                }
            }
        }
    }

    val trackSeedColor = remember(track.artSeedColorHex) {
        parseDeckHexColor(track.artSeedColorHex, Color(0xFF3E4A61))
    }

    // Main Architectural Editorial Sheet Surface
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(listOf(sheetTop, sheetBottom)))
            .border(1.4.dp, sheetBorder, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // ── 1. ARCHITECTURAL SPECIFICATION HEADER RAIL ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "BOUNZE // SHEET-02",
                        color = inkPrimary,
                        fontFamily = monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.4.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${track.codec.uppercase(Locale.US)} · ${track.bitDepth}BIT · ${formatSampleRateLabel(track.sampleRateHz)} · SEC ${currentSection.code} ${currentSection.label}",
                        color = inkMuted,
                        fontFamily = monoFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 9.sp,
                        letterSpacing = 0.6.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Sheet Finish & Density Micro-Switches
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(timelineWell)
                            .border(0.9.dp, hairline, RoundedCornerShape(5.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                densityMode = if (densityMode == TimelineDensityMode.FULL) {
                                    TimelineDensityMode.DETAIL
                                } else {
                                    TimelineDensityMode.FULL
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "RES ${densityMode.label}",
                            color = inkSecondary,
                            fontFamily = monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            letterSpacing = 0.6.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(accentColor)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                sheetFinish = if (sheetFinish == TimelineSheetFinish.STUDIO_SHEET) {
                                    TimelineSheetFinish.DARKROOM_PROOF
                                } else {
                                    TimelineSheetFinish.STUDIO_SHEET
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = sheetFinish.label,
                            color = sheetFinish.onAccent,
                            fontFamily = monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            letterSpacing = 0.7.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Crisp architectural horizontal rule
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(hairline)
            )

            // ── 2. LARGE CRISP ALBUM SLEEVE WITH HAIRLINE METAL FRAME + EDITORIAL METADATA ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Large Framed Architectural Sleeve
                ArchitecturalAlbumSleeve(
                    artUri = track.artUri,
                    title = track.title,
                    fallbackColor = trackSeedColor,
                    finish = sheetFinish,
                    accentColor = accentColor,
                    beatEnergy = sleevePulseSmooth,
                    modifier = Modifier.size(134.dp)
                )

                // Swiss Architectural Catalog Block
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (isPlaying) accentColor else inkMuted.copy(alpha = 0.45f))
                        )
                        Text(
                            text = if (isPlaying) "PLAYING MASTER" else "CUE STANDBY",
                            color = if (isPlaying) accentColor else inkMuted,
                            fontFamily = monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            letterSpacing = 0.9.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = track.title.ifBlank { "UNTITLED RECORDING" },
                        color = inkPrimary,
                        fontFamily = displayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = track.artist.ifBlank { "UNKNOWN ARTIST" },
                        color = inkSecondary,
                        fontFamily = bodyFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (track.album.isNotBlank()) {
                        Text(
                            text = track.album,
                            color = inkMuted,
                            fontFamily = monoFont,
                            fontWeight = FontWeight.Normal,
                            fontSize = 10.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    // Hairline metadata index table
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(hairline)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ArchitecturalMetaCell(
                            label = "TEMPO",
                            value = "${track.bpm.coerceIn(40, 240)}",
                            inkPrimary = inkPrimary,
                            inkMuted = inkMuted,
                            monoFont = monoFont,
                            modifier = Modifier.weight(1f)
                        )
                        ArchitecturalMetaCell(
                            label = "YEAR",
                            value = track.year.toString(),
                            inkPrimary = inkPrimary,
                            inkMuted = inkMuted,
                            monoFont = monoFont,
                            modifier = Modifier.weight(1f)
                        )
                        ArchitecturalMetaCell(
                            label = "TRACK",
                            value = String.format(Locale.US, "#%02d", track.trackNumber.coerceAtLeast(1)),
                            inkPrimary = inkPrimary,
                            inkMuted = inkMuted,
                            monoFont = monoFont,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // ── 3. BIG TABULAR ELAPSED / REMAINING COUNTERS ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(timelineWell)
                    .border(1.dp, hairline, RoundedCornerShape(10.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = if (isDraggingNeedle) "SCRUB CUE" else "ELAPSED",
                        color = if (isDraggingNeedle) accentColor else inkMuted,
                        fontFamily = monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.5.sp,
                        letterSpacing = 1.1.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formatTabularClockMs(displayElapsedMs, includeTenths = true),
                        color = if (isDraggingNeedle) accentColor else inkPrimary,
                        fontFamily = monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 23.sp,
                        letterSpacing = (-0.5).sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Vertical calibrated hairline divider + percentage stamp
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(12.dp)
                            .background(hairline)
                    )
                    Text(
                        text = String.format(Locale.US, "%02.0f%%", activeFraction * 100f),
                        color = inkMuted,
                        fontFamily = monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(12.dp)
                            .background(hairline)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = "REMAINING",
                        color = inkMuted,
                        fontFamily = monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.5.sp,
                        letterSpacing = 1.1.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "-${formatTabularClockMs(displayRemainingMs, includeTenths = true)}",
                        color = inkSecondary,
                        fontFamily = monoFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 23.sp,
                        letterSpacing = (-0.5).sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // ── 4. SECTION MARKERS RAIL (INTRO / VERSE / CHORUS / BRIDGE / OUTRO) ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                sections.forEach { sec ->
                    val isCurrent = sec == currentSection
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (isCurrent) accentColor.copy(alpha = 0.14f) else timelineWell
                            )
                            .border(
                                width = if (isCurrent) 1.2.dp else 0.8.dp,
                                color = if (isCurrent) accentColor else hairline,
                                shape = RoundedCornerShape(6.dp)
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                dragFraction = sec.startFraction
                                onSeekFraction(sec.startFraction)
                            }
                            .padding(vertical = 5.dp, horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = sec.label,
                            color = if (isCurrent) accentColor else inkMuted,
                            fontFamily = monoFont,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                            fontSize = 8.5.sp,
                            letterSpacing = 0.5.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // ── 5. HORIZONTAL TACTILE WAVEFORM TIMELINE + DRAGGABLE NEEDLE + RULER TICKS ──
            ArchitecturalWaveformTimeline(
                waveformPeaks = waveformPeaks,
                sections = sections,
                progressFraction = activeFraction,
                durationMs = safeDurationMs,
                isDragging = isDraggingNeedle,
                liveEnergy = beatPulseSmooth,
                finish = sheetFinish,
                accentColor = accentColor,
                hairline = hairline,
                inkMuted = inkMuted,
                timelineWell = timelineWell,
                monoFont = monoFont,
                onScrubStart = { frac ->
                    isDraggingNeedle = true
                    dragFraction = frac
                },
                onScrubMove = { frac ->
                    dragFraction = frac
                },
                onScrubEnd = { frac ->
                    isDraggingNeedle = false
                    dragFraction = frac
                    onSeekFraction(frac)
                }
            )

            // ── 6. SUBTLE AUDIO-REACTIVE PULSE BARS + PRECISION NUDGE CONTROLS ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(timelineWell)
                    .border(0.9.dp, hairline, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // -10s Precision Step Back
                TimelineNudgeChip(
                    label = "-10S",
                    inkColor = inkPrimary,
                    bgColor = sheetTop,
                    borderColor = hairline,
                    monoFont = monoFont,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val delta = 10_000f / safeDurationMs.toFloat()
                        val target = (activeFraction - delta).coerceIn(0f, 1f)
                        dragFraction = target
                        onSeekFraction(target)
                    }
                )

                // 20-Bar Subtle Audio-Reactive Architectural Pulse Strip
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(26.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val count = pulseMeters.size
                        val gap = 3.dp.toPx()
                        val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(1.8f)
                        val baselineY = size.height - 2.dp.toPx()
                        val maxBarH = (size.height - 5.dp.toPx()).coerceAtLeast(2f)

                        // Baseline architectural datum hairline
                        drawLine(
                            color = hairline,
                            start = Offset(0f, baselineY),
                            end = Offset(size.width, baselineY),
                            strokeWidth = 0.9f
                        )

                        for (i in 0 until count) {
                            val amp = pulseMeters[i].coerceIn(0.04f, 1f)
                            val bh = (amp * maxBarH).coerceAtLeast(2f)
                            val x = i * (barW + gap)
                            val isHot = amp > 0.72f
                            drawRoundRect(
                                color = if (isHot) accentColor else inkSecondary.copy(alpha = 0.55f + amp * 0.40f),
                                topLeft = Offset(x, baselineY - bh),
                                size = Size(barW, bh),
                                cornerRadius = CornerRadius(1.2f, 1.2f)
                            )
                        }

                        // Tiny stereo balance marker dot along top edge
                        val balX = size.width * (0.5f + stereoBalanceSmooth * 0.35f)
                        drawCircle(
                            color = accentColor.copy(alpha = if (isPlaying) 0.9f else 0.3f),
                            radius = 2.dp.toPx(),
                            center = Offset(balX, 2.dp.toPx())
                        )
                    }
                }

                // +10s Precision Step Forward
                TimelineNudgeChip(
                    label = "+10S",
                    inkColor = inkPrimary,
                    bgColor = sheetTop,
                    borderColor = hairline,
                    monoFont = monoFont,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val delta = 10_000f / safeDurationMs.toFloat()
                        val target = (activeFraction + delta).coerceIn(0f, 1f)
                        dragFraction = target
                        onSeekFraction(target)
                    }
                )
            }
        }
    }
}

@Composable
private fun ArchitecturalAlbumSleeve(
    artUri: String?,
    title: String,
    fallbackColor: Color,
    finish: TimelineSheetFinish,
    accentColor: Color,
    beatEnergy: Float,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(finish.frameInnerBg)
            .border(1.2.dp, finish.frameOuter, RoundedCornerShape(8.dp))
            .padding(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(4.dp))
                .background(fallbackColor.copy(alpha = 0.42f))
                .border(0.8.dp, finish.hairlineStrong.copy(alpha = 0.25f), RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (!artUri.isNullOrBlank()) {
                AsyncImage(
                    model = artUri,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = finish.inkPrimary.copy(alpha = 0.6f),
                    modifier = Modifier.size(38.dp)
                )
            }
        }

        // Architectural registration corner crosshairs + hairline anodized frame highlights
        Canvas(modifier = Modifier.fillMaxSize()) {
            val tick = 5.dp.toPx()
            val cColor = finish.inkMuted.copy(alpha = 0.65f)
            val sw = 1f

            // Top-left crosshair
            drawLine(cColor, Offset(0f, 2f), Offset(tick, 2f), sw)
            drawLine(cColor, Offset(2f, 0f), Offset(2f, tick), sw)
            // Top-right crosshair
            drawLine(cColor, Offset(size.width - tick, 2f), Offset(size.width, 2f), sw)
            drawLine(cColor, Offset(size.width - 2f, 0f), Offset(size.width - 2f, tick), sw)
            // Bottom-left crosshair
            drawLine(cColor, Offset(0f, size.height - 2f), Offset(tick, size.height - 2f), sw)
            drawLine(cColor, Offset(2f, size.height - tick), Offset(2f, size.height), sw)
            // Bottom-right crosshair
            drawLine(cColor, Offset(size.width - tick, size.height - 2f), Offset(size.width, size.height - 2f), sw)
            drawLine(cColor, Offset(size.width - 2f, size.height - tick), Offset(size.width - 2f, size.height), sw)

            // Subtle audio-reactive accent index line on the bottom metal bezel
            val barW = size.width * (0.18f + beatEnergy * 0.42f).coerceIn(0.18f, 0.72f)
            drawLine(
                color = accentColor.copy(alpha = 0.45f + beatEnergy * 0.55f),
                start = Offset((size.width - barW) * 0.5f, size.height - 0.5f),
                end = Offset((size.width + barW) * 0.5f, size.height - 0.5f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun ArchitecturalMetaCell(
    label: String,
    value: String,
    inkPrimary: Color,
    inkMuted: Color,
    monoFont: FontFamily,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(
            text = label,
            color = inkMuted,
            fontFamily = monoFont,
            fontWeight = FontWeight.Medium,
            fontSize = 8.sp,
            letterSpacing = 0.7.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            color = inkPrimary,
            fontFamily = monoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 10.5.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ArchitecturalWaveformTimeline(
    waveformPeaks: FloatArray,
    sections: List<TimelineSectionMarker>,
    progressFraction: Float,
    durationMs: Long,
    isDragging: Boolean,
    liveEnergy: Float,
    finish: TimelineSheetFinish,
    accentColor: Color,
    hairline: Color,
    inkMuted: Color,
    timelineWell: Color,
    monoFont: FontFamily,
    onScrubStart: (Float) -> Unit,
    onScrubMove: (Float) -> Unit,
    onScrubEnd: (Float) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var lastSectionIndex by remember { mutableIntStateOf(-1) }
    val latestProgress by rememberUpdatedState(progressFraction)
    val latestOnScrubStart by rememberUpdatedState(onScrubStart)
    val latestOnScrubMove by rememberUpdatedState(onScrubMove)
    val latestOnScrubEnd by rememberUpdatedState(onScrubEnd)

    val needleHeadScale by animateFloatAsState(
        targetValue = if (isDragging) 1.18f else 1.0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
        label = "needleScale"
    )

    // Calibrated ruler timestamps (5 evenly spaced stops from 0:00 to total duration)
    val rulerLabels = remember(durationMs) {
        List(5) { idx ->
            val ms = (durationMs * (idx / 4f)).toLong()
            formatRulerTickTime(ms)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(timelineWell)
            .border(1.dp, hairline, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Tactile Waveform + Draggable Needle Head Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(94.dp)
                .pointerInput(sections) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        latestOnScrubEnd(frac)
                    }
                }
                .pointerInput(sections) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            lastSectionIndex = sections.indexOfLast { frac >= it.startFraction }
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            latestOnScrubStart(frac)
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val secIdx = sections.indexOfLast { frac >= it.startFraction }
                            if (secIdx != lastSectionIndex) {
                                lastSectionIndex = secIdx
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            latestOnScrubMove(frac)
                        },
                        onDragEnd = {
                            latestOnScrubEnd(latestProgress)
                        },
                        onDragCancel = {
                            latestOnScrubEnd(latestProgress)
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val needleTopRoom = 14.dp.toPx()
                val rulerHeight = 14.dp.toPx()
                val waveTop = needleTopRoom + 4.dp.toPx()
                val waveBottom = h - rulerHeight - 4.dp.toPx()
                val waveMidY = (waveTop + waveBottom) * 0.5f
                val maxHalfH = (waveBottom - waveTop) * 0.46f

                val clampedProg = progressFraction.coerceIn(0f, 1f)
                val needleX = w * clampedProg

                // Architectural section boundary vertical hairlines
                sections.forEachIndexed { idx, sec ->
                    if (idx > 0) {
                        val sx = w * sec.startFraction
                        drawLine(
                            color = hairline,
                            start = Offset(sx, waveTop - 4.dp.toPx()),
                            end = Offset(sx, waveBottom + 4.dp.toPx()),
                            strokeWidth = 1f
                        )
                        // Small top registration notch
                        drawRect(
                            color = accentColor.copy(alpha = 0.55f),
                            topLeft = Offset(sx - 1.5.dp.toPx(), waveTop - 4.dp.toPx()),
                            size = Size(3.dp.toPx(), 3.dp.toPx())
                        )
                    }
                }

                // Center zero-crossing hairline
                drawLine(
                    color = hairline.copy(alpha = 0.7f),
                    start = Offset(0f, waveMidY),
                    end = Offset(w, waveMidY),
                    strokeWidth = 0.8f
                )

                // Tactile high-resolution architectural waveform bars
                val count = waveformPeaks.size
                if (count > 0) {
                    val slotW = w / count
                    val barW = (slotW * 0.58f).coerceIn(1.6f, 4.2f)
                    for (i in 0 until count) {
                        val barCenterX = i * slotW + slotW * 0.5f
                        val barFrac = i.toFloat() / (count - 1).coerceAtLeast(1)
                        val isPlayed = barCenterX <= needleX
                        val distToNeedle = abs(barFrac - clampedProg)
                        // Live audio-reactive modulation right near the playhead needle
                        val playheadLift = if (distToNeedle < 0.045f) {
                            (1f - distToNeedle / 0.045f) * liveEnergy * 0.24f
                        } else 0f

                        val amp = (waveformPeaks[i] + playheadLift).coerceIn(0.08f, 1f)
                        val halfH = (amp * maxHalfH).coerceAtLeast(2.dp.toPx())
                        val barColor = when {
                            distToNeedle < 0.015f -> accentColor
                            isPlayed -> finish.wavePlayed
                            else -> finish.waveUnplayed
                        }

                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(barCenterX - barW * 0.5f, waveMidY - halfH),
                            size = Size(barW, halfH * 2f),
                            cornerRadius = CornerRadius(barW * 0.45f, barW * 0.45f)
                        )
                    }
                }

                // Calibrated Minute / Second Architectural Ruler Ticks along bottom rail
                val rulerTopY = h - rulerHeight
                drawLine(
                    color = hairline,
                    start = Offset(0f, rulerTopY),
                    end = Offset(w, rulerTopY),
                    strokeWidth = 1f
                )
                val totalSeconds = (durationMs / 1000L).coerceAtLeast(10L)
                val minorStepSec = when {
                    totalSeconds > 360L -> 15L
                    totalSeconds > 150L -> 10L
                    else -> 5L
                }
                val majorStepSec = if (totalSeconds > 240L) 60L else 30L
                var s = 0L
                while (s <= totalSeconds) {
                    val tx = w * (s.toFloat() / totalSeconds.toFloat())
                    val isMajor = s % majorStepSec == 0L
                    val tickH = if (isMajor) 9.dp.toPx() else 4.5.dp.toPx()
                    drawLine(
                        color = if (isMajor) finish.inkSecondary.copy(alpha = 0.72f) else inkMuted.copy(alpha = 0.42f),
                        start = Offset(tx, rulerTopY),
                        end = Offset(tx, rulerTopY + tickH),
                        strokeWidth = if (isMajor) 1.3f else 0.9f
                    )
                    s += minorStepSec
                }

                // Precision Draggable Needle Cursor
                val capW = 14.dp.toPx() * needleHeadScale
                val capH = 11.dp.toPx() * needleHeadScale
                val clampedNeedleX = needleX.coerceIn(capW * 0.5f, w - capW * 0.5f)

                // Subtle vertical shadow behind razor line
                drawLine(
                    color = Color.Black.copy(alpha = 0.20f),
                    start = Offset(needleX + 1.2f, capH),
                    end = Offset(needleX + 1.2f, h),
                    strokeWidth = 2.dp.toPx()
                )
                // Razor precision vertical hairline
                drawLine(
                    color = accentColor,
                    start = Offset(needleX, capH * 0.7f),
                    end = Offset(needleX, h),
                    strokeWidth = 1.8.dp.toPx()
                )
                // Knurled machined needle head cap
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(finish.needleCapTop, finish.needleCapBottom),
                        startY = 0f,
                        endY = capH
                    ),
                    topLeft = Offset(clampedNeedleX - capW * 0.5f, 0f),
                    size = Size(capW, capH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
                // Center accent index groove on needle cap
                drawLine(
                    color = accentColor,
                    start = Offset(clampedNeedleX, 2.dp.toPx()),
                    end = Offset(clampedNeedleX, capH - 2.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                // Bottom precision tip diamond / dot on ruler
                drawCircle(
                    color = accentColor,
                    radius = 3.dp.toPx() * needleHeadScale,
                    center = Offset(needleX, rulerTopY)
                )
            }
        }

        // Ruler Tabular Timestamp Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            rulerLabels.forEach { stamp ->
                Text(
                    text = stamp,
                    color = inkMuted,
                    fontFamily = monoFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = 8.5.sp,
                    letterSpacing = 0.4.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TimelineNudgeChip(
    label: String,
    inkColor: Color,
    bgColor: Color,
    borderColor: Color,
    monoFont: FontFamily,
    onClick: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val latestOnClick by rememberUpdatedState(onClick)
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessHigh),
        label = "nudgeScale_$label"
    )

    Box(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(6.dp))
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitFirstDown(requireUnconsumed = false)
                        pressed = true
                        val up = waitForUpOrCancellation()
                        pressed = false
                        if (up != null) latestOnClick()
                    }
                }
            }
            .padding(horizontal = 9.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = inkColor,
            fontFamily = monoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 9.5.sp,
            letterSpacing = 0.6.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// STAGE 3: BounzeBedsideClockDeckStage — Dieter Rams Nightstand Clock & Deck
// ─────────────────────────────────────────────────────────────────────────────

private enum class BedsidePhosphorMode(
    val label: String,
    val housingTop: Color,
    val housingBottom: Color,
    val housingBevelTop: Color,
    val housingSeamBottom: Color,
    val housingBorder: Color,
    val dialRecessBg: Color,
    val dialBorder: Color,
    val phosphorPrimary: Color,
    val phosphorSecondary: Color,
    val phosphorMuted: Color,
    val secondRingAccent: Color,
    val switchTop: Color,
    val switchBottom: Color,
    val switchWell: Color,
    val switchInk: Color,
    val defaultBrightness: Float,
    val isNocturnal: Boolean
) {
    AMBER(
        label = "AMBER",
        housingTop = Color(0xFF1A1B1F),
        housingBottom = Color(0xFF111216),
        housingBevelTop = Color(0xFF30333B),
        housingSeamBottom = Color(0xFF060708),
        housingBorder = Color(0xFF282B33),
        dialRecessBg = Color(0xFF0A0B0D),
        dialBorder = Color(0xFF262930),
        phosphorPrimary = Color(0xFFFFA53B),
        phosphorSecondary = Color(0xFFFFD18A),
        phosphorMuted = Color(0xFF8C6233),
        secondRingAccent = Color(0xFFFF6B2B),
        switchTop = Color(0xFF25272E),
        switchBottom = Color(0xFF17191E),
        switchWell = Color(0xFF08090B),
        switchInk = Color(0xFFFFB861),
        defaultBrightness = 0.88f,
        isNocturnal = false
    ),
    ICE(
        label = "ICE",
        housingTop = Color(0xFF141820),
        housingBottom = Color(0xFF0D1016),
        housingBevelTop = Color(0xFF2A3240),
        housingSeamBottom = Color(0xFF05070A),
        housingBorder = Color(0xFF242B37),
        dialRecessBg = Color(0xFF070B11),
        dialBorder = Color(0xFF1E2633),
        phosphorPrimary = Color(0xFF7BE8FF),
        phosphorSecondary = Color(0xFFC9F5FF),
        phosphorMuted = Color(0xFF3E6F7E),
        secondRingAccent = Color(0xFF38BDF8),
        switchTop = Color(0xFF1E242E),
        switchBottom = Color(0xFF13171F),
        switchWell = Color(0xFF06080C),
        switchInk = Color(0xFFA7F0FF),
        defaultBrightness = 0.85f,
        isNocturnal = false
    ),
    BONE(
        label = "BONE",
        housingTop = Color(0xFFF5F2EB),
        housingBottom = Color(0xFFE7E2D7),
        housingBevelTop = Color(0xFFFFFFFF),
        housingSeamBottom = Color(0xFFB9B2A3),
        housingBorder = Color(0xFFC8C1B2),
        dialRecessBg = Color(0xFFFAF7F1),
        dialBorder = Color(0xFFCCC5B7),
        phosphorPrimary = Color(0xFF181A1F),
        phosphorSecondary = Color(0xFF3E424D),
        phosphorMuted = Color(0xFF7D7E84),
        secondRingAccent = Color(0xFFE84C1C),
        switchTop = Color(0xFFFDFBF6),
        switchBottom = Color(0xFFE5DFD2),
        switchWell = Color(0xFFBEB7A8),
        switchInk = Color(0xFF181A1F),
        defaultBrightness = 1.00f,
        isNocturnal = false
    ),
    DIM_NIGHT(
        label = "DIM",
        housingTop = Color(0xFF0C0D10),
        housingBottom = Color(0xFF07080A),
        housingBevelTop = Color(0xFF1A1C21),
        housingSeamBottom = Color(0xFF030304),
        housingBorder = Color(0xFF191B20),
        dialRecessBg = Color(0xFF050507),
        dialBorder = Color(0xFF16181D),
        phosphorPrimary = Color(0xFFB85432),
        phosphorSecondary = Color(0xFF94472E),
        phosphorMuted = Color(0xFF542A1C),
        secondRingAccent = Color(0xFF9E3B22),
        switchTop = Color(0xFF15161A),
        switchBottom = Color(0xFF0D0E11),
        switchWell = Color(0xFF040406),
        switchInk = Color(0xFFB85C3D),
        defaultBrightness = 0.42f,
        isNocturnal = true
    )
}

private enum class BedsideSleepTimer(val label: String, val minutes: Int) {
    OFF("SLP OFF", 0),
    M15("15M", 15),
    M30("30M", 30),
    M60("60M", 60)
}

private data class LiveWallClockSnapshot(
    val hour24: Int,
    val hour12: Int,
    val minute: Int,
    val second: Int,
    val millisecond: Int,
    val isPm: Boolean,
    val dayLabel: String,
    val dateLabel: String
)

private fun readCurrentWallClock(): LiveWallClockSnapshot {
    val cal = Calendar.getInstance()
    val hour24 = cal.get(Calendar.HOUR_OF_DAY)
    val raw12 = cal.get(Calendar.HOUR)
    val hour12 = if (raw12 == 0) 12 else raw12
    val minute = cal.get(Calendar.MINUTE)
    val second = cal.get(Calendar.SECOND)
    val millisecond = cal.get(Calendar.MILLISECOND)
    val isPm = cal.get(Calendar.AM_PM) == Calendar.PM

    val dayName = when (cal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.SUNDAY -> "SUN"
        Calendar.MONDAY -> "MON"
        Calendar.TUESDAY -> "TUE"
        Calendar.WEDNESDAY -> "WED"
        Calendar.THURSDAY -> "THU"
        Calendar.FRIDAY -> "FRI"
        Calendar.SATURDAY -> "SAT"
        else -> "DAY"
    }
    val monthName = when (cal.get(Calendar.MONTH)) {
        Calendar.JANUARY -> "JAN"
        Calendar.FEBRUARY -> "FEB"
        Calendar.MARCH -> "MAR"
        Calendar.APRIL -> "APR"
        Calendar.MAY -> "MAY"
        Calendar.JUNE -> "JUN"
        Calendar.JULY -> "JUL"
        Calendar.AUGUST -> "AUG"
        Calendar.SEPTEMBER -> "SEP"
        Calendar.OCTOBER -> "OCT"
        Calendar.NOVEMBER -> "NOV"
        Calendar.DECEMBER -> "DEC"
        else -> "MON"
    }
    val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
    return LiveWallClockSnapshot(
        hour24 = hour24,
        hour12 = hour12,
        minute = minute,
        second = second,
        millisecond = millisecond,
        isPm = isPm,
        dayLabel = dayName,
        dateLabel = String.format(Locale.US, "%02d %s", dayOfMonth, monthName)
    )
}

@Composable
fun BounzeBedsideClockDeckStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onTogglePlay: () -> Unit = {},
    onNext: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val haptics = LocalHapticFeedback.current
    val monoFont = tokens.monoFont
    val displayFont = tokens.displayFont

    var phosphorMode by remember { mutableStateOf(BedsidePhosphorMode.AMBER) }
    var use24Hour by remember { mutableStateOf(true) }
    var brightness by remember { mutableFloatStateOf(BedsidePhosphorMode.AMBER.defaultBrightness) }
    var sleepTimer by remember { mutableStateOf(BedsideSleepTimer.OFF) }
    var sleepRemainingSec by remember { mutableLongStateOf(0L) }

    // Live wall-clock synced from Calendar.getInstance() every second + smooth analog sweep
    var wallClock by remember { mutableStateOf(readCurrentWallClock()) }
    var smoothSecondFloat by remember {
        mutableFloatStateOf(wallClock.second + wallClock.millisecond / 1000f)
    }

    // Exact 1-second Calendar.getInstance() wall-clock tick & sleep countdown
    LaunchedEffect(sleepTimer) {
        sleepRemainingSec = sleepTimer.minutes * 60L
    }

    LaunchedEffect(Unit) {
        while (true) {
            val snap = readCurrentWallClock()
            wallClock = snap
            if (sleepRemainingSec > 0L) {
                sleepRemainingSec = (sleepRemainingSec - 1L).coerceAtLeast(0L)
            }
            val sleepMs = (1000L - snap.millisecond).coerceIn(120L, 1000L)
            delay(sleepMs)
        }
    }

    // Continuous 60fps sweeping second ring + subtle bedside audio breath
    var audioAuraSmooth by remember { mutableFloatStateOf(0f) }
    val latestTelemetry by rememberUpdatedState(telemetry)
    val latestPlaying by rememberUpdatedState(isPlaying)
    val latestNocturnal by rememberUpdatedState(phosphorMode.isNocturnal)

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (lastNanos == 0L) 0.016f else ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = now

                val cal = Calendar.getInstance()
                val sec = cal.get(Calendar.SECOND)
                val ms = cal.get(Calendar.MILLISECOND)
                smoothSecondFloat = sec + ms / 1000f

                val tel = latestTelemetry
                val targetAura = if (latestPlaying) {
                    val scale = if (latestNocturnal) 0.35f else 1.0f
                    ((tel.rmsLevel * 0.65f + tel.beatPulse * 0.35f) * scale).coerceIn(0f, 1f)
                } else 0f
                audioAuraSmooth += (targetAura - audioAuraSmooth) * (dt * 9f).coerceAtMost(1f)
            }
        }
    }

    // Smoothly animated phosphor palette
    val housingTop by animateColorAsState(phosphorMode.housingTop, tween(280), label = "bedHousingTop")
    val housingBottom by animateColorAsState(phosphorMode.housingBottom, tween(280), label = "bedHousingBot")
    val housingBorder by animateColorAsState(phosphorMode.housingBorder, tween(280), label = "bedHousingBorder")
    val dialRecessBg by animateColorAsState(phosphorMode.dialRecessBg, tween(280), label = "bedDialBg")
    val dialBorder by animateColorAsState(phosphorMode.dialBorder, tween(280), label = "bedDialBorder")
    val phosphorPrimaryRaw by animateColorAsState(phosphorMode.phosphorPrimary, tween(260), label = "bedPhosPrim")
    val phosphorMutedRaw by animateColorAsState(phosphorMode.phosphorMuted, tween(260), label = "bedPhosMuted")
    val secondAccentRaw by animateColorAsState(phosphorMode.secondRingAccent, tween(260), label = "bedSecAccent")

    // Apply physical dimmer luminance scaling (Bone keeps full ink readability, dark modes dim smoothly)
    val dimAlpha = if (phosphorMode == BedsidePhosphorMode.BONE) {
        (0.55f + brightness * 0.45f).coerceIn(0.55f, 1f)
    } else {
        (0.24f + brightness * 0.76f).coerceIn(0.24f, 1f)
    }
    val phosphorPrimary = phosphorPrimaryRaw.copy(alpha = dimAlpha)
    val phosphorMuted = phosphorMutedRaw.copy(alpha = (dimAlpha * 0.85f).coerceIn(0.22f, 1f))
    val secondAccent = secondAccentRaw.copy(alpha = dimAlpha)

    val safeDurationMs = max(durationMs, track.durationMs).coerceAtLeast(1000L)
    val progressFrac = (positionMs.coerceIn(0L, safeDurationMs).toFloat() / safeDurationMs.toFloat()).coerceIn(0f, 1f)
    val trackSeedColor = remember(track.artSeedColorHex) {
        parseDeckHexColor(track.artSeedColorHex, Color(0xFF434C5E))
    }

    val displayedHour = if (use24Hour) wallClock.hour24 else wallClock.hour12
    val hourStr = String.format(Locale.US, "%02d", displayedHour)
    val minuteStr = String.format(Locale.US, "%02d", wallClock.minute)
    val secondStr = String.format(Locale.US, "%02d", wallClock.second)
    val colonVisible = (wallClock.second % 2 == 0) || !isPlaying

    // Dieter Rams Nightstand Audio Clock Chassis
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .drawBehind {
                drawAnodizedChassisSurface(
                    baseTop = housingTop,
                    baseBottom = housingBottom,
                    topHighlight = phosphorMode.housingBevelTop,
                    bottomSeam = phosphorMode.housingSeamBottom,
                    outerBorder = housingBorder,
                    cornerRadiusPx = 20.dp.toPx(),
                    grainAlpha = if (phosphorMode == BedsidePhosphorMode.BONE) 0.018f else 0.025f
                )
            }
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ── 1. SILKSCREENED NIGHTSTAND HEADER & CLOCK UTILITY CONTROLS ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = "BOUNZE // CLOCK-03",
                        color = phosphorPrimary,
                        fontFamily = monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp,
                        letterSpacing = 1.4.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${wallClock.dayLabel} · ${wallClock.dateLabel} · ${if (use24Hour) "24H" else if (wallClock.isPm) "12H PM" else "12H AM"}",
                        color = phosphorMuted,
                        fontFamily = monoFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 9.sp,
                        letterSpacing = 0.7.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 12H / 24H Format Switch
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(dialRecessBg)
                            .border(0.9.dp, dialBorder, RoundedCornerShape(5.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                use24Hour = !use24Hour
                            }
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (use24Hour) "24H" else "12H",
                            color = phosphorPrimary,
                            fontFamily = monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.5.sp,
                            letterSpacing = 0.6.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Sleep Timer Pill (Cycles OFF -> 15M -> 30M -> 60M)
                    val sleepArmed = sleepTimer != BedsideSleepTimer.OFF && sleepRemainingSec > 0L
                    val sleepLabel = if (sleepArmed) {
                        val m = sleepRemainingSec / 60L
                        val s = sleepRemainingSec % 60L
                        String.format(Locale.US, "Z %02d:%02d", m, s)
                    } else {
                        "SLP OFF"
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (sleepArmed) secondAccent.copy(alpha = 0.18f) else dialRecessBg)
                            .border(
                                width = 0.9.dp,
                                color = if (sleepArmed) secondAccent else dialBorder,
                                shape = RoundedCornerShape(5.dp)
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val entries = BedsideSleepTimer.entries
                                sleepTimer = entries[(sleepTimer.ordinal + 1) % entries.size]
                            }
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = sleepLabel,
                            color = if (sleepArmed) secondAccent else phosphorMuted,
                            fontFamily = monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.5.sp,
                            letterSpacing = 0.5.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // ── 2. RECESSED DIETER RAMS PRECISION DIAL: OVERSIZED TABULAR CLOCK + SWEEPING SECOND RING ──
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(dialRecessBg)
                    .border(1.3.dp, dialBorder, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                // Analog Sweeping Second Ring + 60 Calibrated Precision Ticks Canvas
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    val ringR = min(size.width, size.height) * 0.42f

                    // Subtle audio-reactive concentric breathing halo (suppressed gently in Dim Night)
                    if (audioAuraSmooth > 0.02f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    secondAccent.copy(alpha = (audioAuraSmooth * 0.14f).coerceIn(0f, 0.16f)),
                                    Color.Transparent
                                ),
                                center = Offset(cx, cy),
                                radius = ringR * 1.18f
                            ),
                            radius = ringR * 1.18f,
                            center = Offset(cx, cy)
                        )
                    }

                    // Recessed precision perimeter track hairline
                    drawCircle(
                        color = phosphorMuted.copy(alpha = 0.22f),
                        radius = ringR,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.2.dp.toPx())
                    )

                    // 60 Dieter Rams calibrated second ticks
                    for (t in 0 until 60) {
                        val deg = -90f + t * 6f
                        val rad = deg * (PI.toFloat() / 180f)
                        val isCardinal = t % 15 == 0
                        val isFiveSec = t % 5 == 0
                        val tickLen = when {
                            isCardinal -> 9.dp.toPx()
                            isFiveSec -> 6.5.dp.toPx()
                            else -> 3.5.dp.toPx()
                        }
                        val outerR = ringR + 2.dp.toPx()
                        val innerR = outerR - tickLen
                        val passed = t <= wallClock.second
                        val tickColor = when {
                            isCardinal -> phosphorPrimary.copy(alpha = if (passed) 0.92f else 0.45f)
                            isFiveSec -> phosphorPrimary.copy(alpha = if (passed) 0.72f else 0.30f)
                            else -> phosphorMuted.copy(alpha = if (passed) 0.55f else 0.22f)
                        }
                        drawLine(
                            color = tickColor,
                            start = Offset(cx + cos(rad) * innerR, cy + sin(rad) * innerR),
                            end = Offset(cx + cos(rad) * outerR, cy + sin(rad) * outerR),
                            strokeWidth = when {
                                isCardinal -> 2.1.dp.toPx()
                                isFiveSec -> 1.5.dp.toPx()
                                else -> 0.9.dp.toPx()
                            },
                            cap = StrokeCap.Round
                        )
                    }

                    // Smooth continuous sweeping second arc
                    val sweepDeg = (smoothSecondFloat / 60f) * 360f
                    val arcTopLeft = Offset(cx - ringR, cy - ringR)
                    val arcSize = Size(ringR * 2f, ringR * 2f)
                    drawArc(
                        color = secondAccent.copy(alpha = 0.24f),
                        startAngle = -90f,
                        sweepAngle = sweepDeg,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = secondAccent,
                        startAngle = -90f,
                        sweepAngle = sweepDeg,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Signature precision Braun sweeping second tip pip
                    val tipRad = (-90f + sweepDeg) * (PI.toFloat() / 180f)
                    val tipPos = Offset(cx + cos(tipRad) * ringR, cy + sin(tipRad) * ringR)
                    drawCircle(
                        color = secondAccent.copy(alpha = 0.35f),
                        radius = 7.dp.toPx(),
                        center = tipPos
                    )
                    drawCircle(
                        color = secondAccent,
                        radius = 3.5.dp.toPx(),
                        center = tipPos
                    )
                }

                // Oversized Tabular Digital Clock Readout nested inside the sweeping ring
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (isPlaying) "ON AIR" else "QUIET",
                        color = if (isPlaying) secondAccent else phosphorMuted,
                        fontFamily = monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.5.sp,
                        letterSpacing = 1.6.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = hourStr,
                            color = phosphorPrimary,
                            fontFamily = monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 46.sp,
                            letterSpacing = (-1.5).sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = ":",
                            color = phosphorPrimary.copy(alpha = if (colonVisible) dimAlpha else dimAlpha * 0.22f),
                            fontFamily = monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 42.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 1.dp)
                        )
                        Text(
                            text = minuteStr,
                            color = phosphorPrimary,
                            fontFamily = monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 46.sp,
                            letterSpacing = (-1.5).sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "SEC $secondStr",
                            color = secondAccent,
                            fontFamily = monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 1.0.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!use24Hour) {
                            Text(
                                text = if (wallClock.isPm) "PM" else "AM",
                                color = phosphorMuted,
                                fontFamily = monoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 0.8.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // ── 3. PHOSPHOR MODE SELECTOR (AMBER / ICE / BONE / DIM) + LUMINANCE DIMMER RAIL ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1.35f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(dialRecessBg)
                        .border(0.9.dp, dialBorder, RoundedCornerShape(8.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    BedsidePhosphorMode.entries.forEach { mode ->
                        val selected = mode == phosphorMode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(5.dp))
                                .background(
                                    if (selected) secondAccent.copy(alpha = 0.22f) else Color.Transparent
                                )
                                .border(
                                    width = if (selected) 1.dp else 0.dp,
                                    color = if (selected) secondAccent else Color.Transparent,
                                    shape = RoundedCornerShape(5.dp)
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    if (!selected) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        phosphorMode = mode
                                        brightness = mode.defaultBrightness
                                    }
                                }
                                .padding(vertical = 5.dp, horizontal = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                color = if (selected) phosphorPrimary else phosphorMuted,
                                fontFamily = monoFont,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 8.5.sp,
                                letterSpacing = 0.5.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Compact Tactile Luminance Dimmer Fader
                BedsideDimmerSlider(
                    brightness = brightness,
                    accentColor = secondAccent,
                    trackBg = dialRecessBg,
                    borderColor = dialBorder,
                    labelColor = phosphorMuted,
                    monoFont = monoFont,
                    onBrightnessChange = { brightness = it },
                    modifier = Modifier.weight(0.95f)
                )
            }

            // ── 4. COMPACT CRISP ALBUM ART SQUARE + TRACK READOUT + SUBTLE PROGRESS HAIRLINE ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(dialRecessBg)
                    .border(0.9.dp, dialBorder, RoundedCornerShape(10.dp))
                    .padding(9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Crisp Flush Album Art Square
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(trackSeedColor.copy(alpha = if (phosphorMode.isNocturnal) 0.25f else 0.42f))
                        .border(1.dp, dialBorder, RoundedCornerShape(7.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (!track.artUri.isNullOrBlank()) {
                        AsyncImage(
                            model = track.artUri,
                            contentDescription = track.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    alpha = if (phosphorMode.isNocturnal) {
                                        (0.35f + brightness * 0.45f).coerceIn(0.35f, 0.80f)
                                    } else {
                                        (0.68f + brightness * 0.32f).coerceIn(0.68f, 1f)
                                    }
                                }
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Album,
                            contentDescription = null,
                            tint = phosphorMuted,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                // Track Info + Subtle Hairline Progress Bar
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = track.title.ifBlank { "NIGHTSTAND AUDIO" },
                        color = phosphorPrimary,
                        fontFamily = displayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist.ifBlank { "AMBIENT PROGRAM" },
                        color = phosphorMuted,
                        fontFamily = monoFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Subtle Precision Playback Hairline
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cy = size.height * 0.5f
                            val fillW = size.width * progressFrac
                            drawLine(
                                color = phosphorMuted.copy(alpha = 0.28f),
                                start = Offset(0f, cy),
                                end = Offset(size.width, cy),
                                strokeWidth = 1.6.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            if (fillW > 1f) {
                                drawLine(
                                    color = secondAccent,
                                    start = Offset(0f, cy),
                                    end = Offset(fillW, cy),
                                    strokeWidth = 2.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                            drawCircle(
                                color = phosphorPrimary,
                                radius = 2.6.dp.toPx(),
                                center = Offset(fillW.coerceIn(2.6.dp.toPx(), size.width - 2.6.dp.toPx()), cy)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatTabularClockMs(positionMs),
                            color = phosphorMuted,
                            fontFamily = monoFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 8.5.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formatTabularClockMs(safeDurationMs),
                            color = phosphorMuted,
                            fontFamily = monoFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 8.5.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // ── 5. BIG SINGLE-TAP NIGHTSTAND HARDWARE SWITCHES (PLAY/PAUSE & NEXT) ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BedsideHardwareSwitch(
                    label = if (isPlaying) "PAUSE" else "PLAY",
                    glyph = if (isPlaying) HardwareGlyphType.PAUSE else HardwareGlyphType.PLAY,
                    isEngaged = isPlaying,
                    mode = phosphorMode,
                    accentColor = secondAccent,
                    inkColor = phosphorPrimary,
                    monoFont = monoFont,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onTogglePlay()
                    },
                    modifier = Modifier.weight(1.55f)
                )

                BedsideHardwareSwitch(
                    label = "NEXT",
                    glyph = HardwareGlyphType.NEXT,
                    isEngaged = false,
                    mode = phosphorMode,
                    accentColor = secondAccent,
                    inkColor = phosphorPrimary,
                    monoFont = monoFont,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onNext()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BedsideDimmerSlider(
    brightness: Float,
    accentColor: Color,
    trackBg: Color,
    borderColor: Color,
    labelColor: Color,
    monoFont: FontFamily,
    onBrightnessChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var lastNotch by remember { mutableIntStateOf((brightness * 10f).roundToInt()) }
    val latestOnBrightnessChange by rememberUpdatedState(onBrightnessChange)

    Row(
        modifier = modifier
            .height(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(trackBg)
            .border(0.9.dp, borderColor, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "DIM",
            color = labelColor,
            fontFamily = monoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            letterSpacing = 0.6.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0.15f, 1f)
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        latestOnBrightnessChange(frac)
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0.15f, 1f)
                        val notch = (frac * 10f).roundToInt()
                        if (notch != lastNotch) {
                            lastNotch = notch
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        latestOnBrightnessChange(frac)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cy = size.height * 0.5f
                val norm = brightness.coerceIn(0.15f, 1f)
                val fillW = size.width * norm
                drawLine(
                    color = borderColor,
                    start = Offset(0f, cy),
                    end = Offset(size.width, cy),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = accentColor,
                    start = Offset(0f, cy),
                    end = Offset(fillW, cy),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = accentColor,
                    radius = 4.5.dp.toPx(),
                    center = Offset(fillW.coerceIn(4.5.dp.toPx(), size.width - 4.5.dp.toPx()), cy)
                )
            }
        }
    }
}

@Composable
private fun BedsideHardwareSwitch(
    label: String,
    glyph: HardwareGlyphType,
    isEngaged: Boolean,
    mode: BedsidePhosphorMode,
    accentColor: Color,
    inkColor: Color,
    monoFont: FontFamily,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    val latestOnClick by rememberUpdatedState(onClick)

    val topTravel by animateDpAsState(
        targetValue = if (pressed) 3.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.64f, stiffness = Spring.StiffnessHigh),
        label = "bedSwTravel_$label"
    )
    val bottomSkirt by animateDpAsState(
        targetValue = if (pressed) 1.dp else 4.dp,
        animationSpec = spring(dampingRatio = 0.64f, stiffness = Spring.StiffnessHigh),
        label = "bedSwSkirt_$label"
    )

    Box(
        modifier = modifier
            .height(58.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(mode.switchWell)
            .border(1.dp, mode.dialBorder, RoundedCornerShape(12.dp))
            .padding(3.dp)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitFirstDown(requireUnconsumed = false)
                        pressed = true
                        val up = waitForUpOrCancellation()
                        pressed = false
                        if (up != null) latestOnClick()
                    }
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = topTravel, bottom = bottomSkirt)
                .clip(RoundedCornerShape(9.dp))
                .background(Brush.verticalGradient(listOf(mode.switchTop, mode.switchBottom)))
                .border(
                    width = 1.dp,
                    color = if (isEngaged) accentColor.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(9.dp)
                )
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Flush tactile LED indicator pip on switch face
                Box(
                    modifier = Modifier
                        .size(width = 4.dp, height = 18.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (isEngaged) accentColor else mode.phosphorMuted.copy(alpha = 0.30f))
                )

                Canvas(modifier = Modifier.size(18.dp)) {
                    drawHardwareTransportGlyph(
                        type = glyph,
                        tint = if (isEngaged) accentColor else inkColor
                    )
                }

                Text(
                    text = label,
                    color = if (isEngaged) accentColor else inkColor,
                    fontFamily = monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.3.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
