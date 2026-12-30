/*
 * Museum-grade Editorial & Graphic Design Now Playing stages for BOUNZE!:
 * Swiss International Typographic Poster, Bauhaus Constructivist Grid,
 * 2-Ink Off-Register Risograph Print, and Saddle-Stitched Indie Zine Spread.
 * Licensed under the GNU General Public License v3.0 (see LICENSE and NOTICE).
 */
package com.example.orng.ui.studio

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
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
import kotlin.math.min
import kotlin.math.sin

// =================================================================================================
// SHARED EDITORIAL GRAPHIC HELPERS
// =================================================================================================

private fun parseEditorialHex(hex: String, fallback: Color): Color {
    return try {
        val clean = hex.trim().removePrefix("#")
        if (clean.length == 6 || clean.length == 8) {
            Color(android.graphics.Color.parseColor("#$clean"))
        } else fallback
    } catch (_: Throwable) {
        fallback
    }
}

private fun formatEditorialDuration(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L)) / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

private fun editorialHash(seed: Int): Float {
    var x = seed xor 0x3a6f5b1d
    x = (x xor (x ushr 15)) * 0x85ebca6b.toInt()
    x = (x xor (x ushr 13)) * 0xc2b2ae35.toInt()
    x = x xor (x ushr 16)
    return ((x and 0x7fffffff).toFloat() / 0x7fffffff.toFloat())
}

private fun DrawScope.drawCornerCropMarks(
    insetPx: Float,
    armPx: Float,
    color: Color,
    strokePx: Float = 1.1f
) {
    val w = size.width
    val h = size.height
    // Top-left
    drawLine(color, Offset(insetPx, insetPx - armPx * 0.45f), Offset(insetPx, insetPx + armPx), strokePx)
    drawLine(color, Offset(insetPx - armPx * 0.45f, insetPx), Offset(insetPx + armPx, insetPx), strokePx)
    // Top-right
    drawLine(color, Offset(w - insetPx, insetPx - armPx * 0.45f), Offset(w - insetPx, insetPx + armPx), strokePx)
    drawLine(color, Offset(w - insetPx + armPx * 0.45f, insetPx), Offset(w - insetPx - armPx, insetPx), strokePx)
    // Bottom-left
    drawLine(color, Offset(insetPx, h - insetPx + armPx * 0.45f), Offset(insetPx, h - insetPx - armPx), strokePx)
    drawLine(color, Offset(insetPx - armPx * 0.45f, h - insetPx), Offset(insetPx + armPx, h - insetPx), strokePx)
    // Bottom-right
    drawLine(color, Offset(w - insetPx, h - insetPx + armPx * 0.45f), Offset(w - insetPx, h - insetPx - armPx), strokePx)
    drawLine(color, Offset(w - insetPx + armPx * 0.45f, h - insetPx), Offset(w - insetPx - armPx, h - insetPx), strokePx)
}

private fun DrawScope.drawRegistrationTarget(
    center: Offset,
    radius: Float,
    color: Color,
    strokePx: Float = 1f
) {
    drawCircle(color = color, radius = radius, center = center, style = Stroke(strokePx))
    drawCircle(color = color, radius = radius * 0.35f, center = center)
    drawLine(color, Offset(center.x - radius * 1.55f, center.y), Offset(center.x + radius * 1.55f, center.y), strokePx)
    drawLine(color, Offset(center.x, center.y - radius * 1.55f), Offset(center.x, center.y + radius * 1.55f), strokePx)
}

// =================================================================================================
// 1. SWISS INTERNATIONAL TYPOGRAPHIC STYLE POSTER STAGE (MÜLLER-BROCKMANN 12-COLUMN GRID)
// =================================================================================================

private enum class SwissPosterColorway(
    val label: String,
    val paper: Color,
    val ink: Color,
    val mutedInk: Color,
    val accent: Color,
    val onAccent: Color,
    val gridColor: Color
) {
    ZURICH_RED(
        label = "ZURICH RED",
        paper = Color(0xFFF3EFE6),
        ink = Color(0xFF121212),
        mutedInk = Color(0xFF4D4A44),
        accent = Color(0xFFD92B1E),
        onAccent = Color(0xFFF9F7F2),
        gridColor = Color(0xFF121212).copy(alpha = 0.11f)
    ),
    BASEL_COBALT(
        label = "BASEL COBALT",
        paper = Color(0xFFEEF1F5),
        ink = Color(0xFF0E1624),
        mutedInk = Color(0xFF46556E),
        accent = Color(0xFF1547B8),
        onAccent = Color(0xFFF5F8FF),
        gridColor = Color(0xFF1547B8).copy(alpha = 0.12f)
    ),
    SIGNAL_LIME(
        label = "SIGNAL LIME",
        paper = Color(0xFFDCF24A),
        ink = Color(0xFF0F120A),
        mutedInk = Color(0xFF3A4223),
        accent = Color(0xFF12150D),
        onAccent = Color(0xFFDCF24A),
        gridColor = Color(0xFF0F120A).copy(alpha = 0.13f)
    ),
    NOIR_ARCHIVE(
        label = "NOIR ARCHIVE",
        paper = Color(0xFF111216),
        ink = Color(0xFFF3F1EA),
        mutedInk = Color(0xFF9EA3AE),
        accent = Color(0xFFFF462E),
        onAccent = Color(0xFFFFFFFF),
        gridColor = Color(0xFFF3F1EA).copy(alpha = 0.10f)
    )
}

@Composable
fun BounzeStudioSwissPosterStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    val seedColor = remember(track.artSeedColorHex) {
        parseEditorialHex(track.artSeedColorHex, Color(0xFFD92B1E))
    }

    var colorway by remember { mutableStateOf(SwissPosterColorway.ZURICH_RED) }
    var showGrid by remember { mutableStateOf(true) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Poster Architectural Sheet
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(388.dp)
                .shadow(12.dp, RoundedCornerShape(4.dp))
                .clip(RoundedCornerShape(4.dp))
                .background(colorway.paper)
                .border(1.2.dp, colorway.ink.copy(alpha = 0.28f), RoundedCornerShape(4.dp))
        ) {
            // Strict 12-Column Mathematical Hairline Grid + 4 Corner Crop Marks Canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val marginX = 16.dp.toPx()
                val marginY = 16.dp.toPx()
                val innerW = w - marginX * 2
                val innerH = h - marginY * 2

                if (showGrid) {
                    val cols = 12
                    val colW = innerW / cols
                    for (c in 0..cols) {
                        val x = marginX + c * colW
                        val isMajor = (c == 0 || c == 4 || c == 8 || c == 12)
                        drawLine(
                            color = if (isMajor) colorway.gridColor.copy(alpha = colorway.gridColor.alpha * 1.65f) else colorway.gridColor,
                            start = Offset(x, marginY),
                            end = Offset(x, h - marginY),
                            strokeWidth = if (isMajor) 1.0f else 0.7f
                        )
                    }
                    val rows = 10
                    val rowH = innerH / rows
                    for (r in 0..rows) {
                        val y = marginY + r * rowH
                        drawLine(
                            color = colorway.gridColor,
                            start = Offset(marginX, y),
                            end = Offset(w - marginX, y),
                            strokeWidth = 0.7f
                        )
                    }
                }

                // Registration Crop Marks in all 4 Corners
                drawCornerCropMarks(
                    insetPx = 9.dp.toPx(),
                    armPx = 11.dp.toPx(),
                    color = colorway.ink.copy(alpha = 0.65f),
                    strokePx = 1.1.dp.toPx()
                )
                // Center top & bottom micro registration crosshairs
                drawRegistrationTarget(
                    center = Offset(w * 0.5f, 8.dp.toPx()),
                    radius = 3.2.dp.toPx(),
                    color = colorway.accent.copy(alpha = 0.85f),
                    strokePx = 0.9.dp.toPx()
                )
            }

            // Disciplined Swiss Asymmetric Layout Grid
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Meta Header Bar (Asymmetrical 3-column Swiss typography)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1.3f)) {
                        Text(
                            text = "MUSIKARCHIV ZÜRICH / ${track.year}",
                            color = colorway.ink,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.sp,
                            letterSpacing = 1.0.sp
                        )
                        Text(
                            text = "GRID 12×10 • ${if (isPlaying) "ACTIVE SIGNAL" else "STANDBY"}",
                            color = colorway.mutedInk,
                            fontFamily = tokens.monoFont,
                            fontSize = 7.5.sp,
                            letterSpacing = 0.7.sp
                        )
                    }

                    // Interactive Grid Guide Toggle Pill
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (showGrid) colorway.accent else colorway.ink.copy(alpha = 0.12f))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showGrid = !showGrid
                            }
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GridView,
                                contentDescription = "Toggle Swiss grid",
                                tint = if (showGrid) colorway.onAccent else colorway.ink,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = if (showGrid) "GRID ON" else "GRID OFF",
                                color = if (showGrid) colorway.onAccent else colorway.ink,
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 7.5.sp,
                                letterSpacing = 0.6.sp
                            )
                        }
                    }
                }

                // Horizontal Heavy Swiss Divider Rule
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.4.dp)
                        .background(colorway.ink)
                )

                // Bold Asymmetrical Swiss Grotesque Masthead
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title.uppercase(Locale.US),
                            color = colorway.ink,
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 24.sp,
                            lineHeight = 23.sp,
                            letterSpacing = (-1.1).sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = track.artist.uppercase(Locale.US),
                            color = colorway.accent,
                            fontFamily = tokens.bodyFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.5.sp,
                            letterSpacing = 0.9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Oversized Swiss Index Numeral
                    val indexNum = String.format(
                        Locale.US,
                        "%02d",
                        if (track.trackNumber > 0) track.trackNumber.coerceAtMost(99) else 1
                    )
                    Text(
                        text = indexNum,
                        color = colorway.ink,
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 36.sp,
                        lineHeight = 32.sp,
                        letterSpacing = (-2.0).sp
                    )
                }

                // Middle Zone: Framed Album Plate (Cols 1-7) + Kinetic 12-Column Vertical Index Bars (Cols 8-12)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(178.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Crisp Framed Album Plate
                    Column(
                        modifier = Modifier
                            .weight(1.18f)
                            .fillMaxHeight()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .border(1.8.dp, colorway.ink)
                                .background(seedColor)
                        ) {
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
                                                colors = listOf(colorway.accent, colorway.ink)
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MusicNote,
                                        contentDescription = null,
                                        tint = colorway.onAccent,
                                        modifier = Modifier.size(44.dp)
                                    )
                                }
                            }

                            // Swiss Accent Corner Tab
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .background(colorway.accent)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "FIG. 01",
                                    color = colorway.onAccent,
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 7.5.sp,
                                    letterSpacing = 0.7.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = track.album.ifBlank { "ARCHIVE EDITION" }.uppercase(Locale.US),
                                color = colorway.mutedInk,
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 7.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                                softWrap = false,
                            )
                            Text(
                                text = formatEditorialDuration(track.durationMs),
                                color = colorway.ink,
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 7.5.sp
                            )
                        }
                    }

                    // Live Kinetic Vertical Index Bars Driven by telemetry.fftBins
                    Column(
                        modifier = Modifier
                            .weight(0.82f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "SPEKTRUM",
                                color = colorway.ink,
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 8.sp,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = "${track.bpm} BPM",
                                color = colorway.accent,
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 8.sp
                            )
                        }

                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(vertical = 4.dp)
                        ) {
                            val w = size.width
                            val h = size.height
                            val bars = 12
                            val gap = 3.dp.toPx()
                            val barW = (w - gap * (bars - 1)) / bars
                            val bins = telemetry.fftBins

                            // Subtle horizontal frequency reference rules
                            for (k in 0..4) {
                                val ry = h * (k / 4f)
                                drawLine(
                                    color = colorway.ink.copy(alpha = 0.14f),
                                    start = Offset(0f, ry),
                                    end = Offset(w, ry),
                                    strokeWidth = 0.8f
                                )
                            }

                            for (i in 0 until bars) {
                                val binVal = if (bins.isNotEmpty()) {
                                    val idx = (i * bins.size) / bars
                                    bins[idx.coerceIn(0, bins.lastIndex)]
                                } else {
                                    0.18f
                                }
                                val idleFloor = if (isPlaying) 0.12f else (0.14f + (i % 4) * 0.06f)
                                val energy = binVal.coerceIn(idleFloor, 1f)
                                val barH = energy * h
                                val x = i * (barW + gap)
                                val isAccentCol = (i % 4 == 0) || (energy > 0.72f)

                                // Geometric vertical Swiss index pillar
                                drawRect(
                                    color = if (isAccentCol) colorway.accent else colorway.ink,
                                    topLeft = Offset(x, h - barH),
                                    size = Size(barW, barH)
                                )
                                // Crisp mathematical top cap tick
                                drawRect(
                                    color = colorway.ink,
                                    topLeft = Offset(x, (h - barH - 4.dp.toPx()).coerceAtLeast(0f)),
                                    size = Size(barW, 1.8.dp.toPx())
                                )
                            }
                        }

                        // Lower right Swiss Technical Block
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.2.dp)
                                .background(colorway.ink)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${track.codec.uppercase(Locale.US)} ${track.bitDepth}B",
                                color = colorway.ink,
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 7.5.sp
                            )
                            Text(
                                text = "${track.sampleRateHz / 1000} kHz",
                                color = colorway.mutedInk,
                                fontFamily = tokens.monoFont,
                                fontSize = 7.5.sp
                            )
                        }
                    }
                }

                // Bottom Swiss 3-Column Index Rule Footer
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colorway.ink.copy(alpha = 0.45f))
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "GENRE: ${track.genre.uppercase(Locale.US)}",
                            color = colorway.mutedInk,
                            fontFamily = tokens.monoFont,
                            fontSize = 7.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                            softWrap = false,
                        )
                        Text(
                            text = "KEY: ${track.musicalKey.ifBlank { "—" }}",
                            color = colorway.ink,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 7.5.sp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "BOUNZE TYPOGRAPHIE",
                            color = colorway.accent,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 7.5.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Interactive Swiss Paper/Ink Colorway Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SwissPosterColorway.entries.forEach { option ->
                val selected = option == colorway
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (selected) option.accent else Color(0xFF1A1C24))
                        .border(
                            width = 1.2.dp,
                            color = if (selected) option.ink else Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(4.dp)
                        )
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            colorway = option
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .background(option.paper)
                                .border(1.dp, option.ink)
                        )
                        Text(
                            text = option.label,
                            color = if (selected) option.onAccent else Color(0xFFECEFF5),
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 9.sp,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }
        }
    }
}

// =================================================================================================
// 2. BAUHAUS CONSTRUCTIVIST GEOMETRIC GRID STAGE (WEIMAR / DESSAU / KINETIC)
// =================================================================================================

private enum class BauhausCompositionMode(val label: String, val subtitle: String) {
    WEIMAR("WEIMAR", "1919 ORBITAL"),
    DESSAU("DESSAU", "1925 ARCHITECTURAL"),
    KINETIC("KINETIC", "DYNAMIC COMPASS")
}

@Composable
fun BounzeStudioBauhausGridStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    val seedColor = remember(track.artSeedColorHex) {
        parseEditorialHex(track.artSeedColorHex, Color(0xFF1B4B9C))
    }

    var mode by remember { mutableStateOf(BauhausCompositionMode.WEIMAR) }

    // Smooth continuous geometric clock for Constructivist orbit & compass drift
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying, mode) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    val speed = when (mode) {
                        BauhausCompositionMode.WEIMAR -> if (isPlaying) 0.9f else 0.25f
                        BauhausCompositionMode.DESSAU -> if (isPlaying) 0.65f else 0.18f
                        BauhausCompositionMode.KINETIC -> if (isPlaying) 1.55f else 0.42f
                    }
                    phase += dt * speed
                }
                lastNanos = nanos
            }
        }
    }

    val smoothSubBass by animateFloatAsState(
        targetValue = telemetry.subBassEnergy.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 360f),
        label = "bauhausSubBass"
    )
    val smoothMid by animateFloatAsState(
        targetValue = telemetry.midEnergy.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 300f),
        label = "bauhausMid"
    )
    val smoothTreble by animateFloatAsState(
        targetValue = telemetry.trebleEnergy.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f),
        label = "bauhausTreble"
    )

    // Classic Bauhaus Material Palette
    val bauhausPaper = Color(0xFFF2EBD9)
    val bauhausInk = Color(0xFF141416)
    val bauhausVermilion = Color(0xFFD93829)
    val bauhausUltramarine = Color(0xFF1B4B9C)
    val bauhausOchre = Color(0xFFE6A817)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(388.dp)
                .shadow(12.dp, RoundedCornerShape(4.dp))
                .clip(RoundedCornerShape(4.dp))
                .background(bauhausPaper)
                .border(2.dp, bauhausInk, RoundedCornerShape(4.dp))
        ) {
            // Kinetic Constructivist Bauhaus Geometric Composition Canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cx = w * 0.5f
                val cy = h * 0.46f

                // Subtle drafting graph under-layer
                val step = 28.dp.toPx()
                var gx = step
                while (gx < w) {
                    drawLine(bauhausInk.copy(alpha = 0.06f), Offset(gx, 0f), Offset(gx, h), 0.8f)
                    gx += step
                }
                var gy = step
                while (gy < h) {
                    drawLine(bauhausInk.copy(alpha = 0.06f), Offset(0f, gy), Offset(w, gy), 0.8f)
                    gy += step
                }

                when (mode) {
                    BauhausCompositionMode.WEIMAR -> {
                        // Ultramarine horizontal architectural beam sliding with midEnergy
                        val beamShift = sin(phase * 0.9f) * 18.dp.toPx() + smoothMid * 26.dp.toPx()
                        drawRect(
                            color = bauhausUltramarine,
                            topLeft = Offset(0f, cy - 52.dp.toPx() + beamShift * 0.35f),
                            size = Size(w * (0.58f + smoothMid * 0.14f), 42.dp.toPx())
                        )

                        // Vermilion primary circle expanding with subBassEnergy
                        val redRadius = (58f + smoothSubBass * 28f).dp.toPx()
                        val redCenter = Offset(
                            w * 0.74f + cos(phase * 0.7f) * 10.dp.toPx(),
                            h * 0.25f + sin(phase * 0.7f) * 10.dp.toPx()
                        )
                        drawCircle(
                            color = bauhausVermilion,
                            radius = redRadius,
                            center = redCenter
                        )

                        // Ochre equilateral triangle orbiting/rotating with trebleEnergy
                        val triRadius = (46f + smoothTreble * 22f).dp.toPx()
                        val triCenter = Offset(w * 0.23f, h * 0.67f - smoothTreble * 14.dp.toPx())
                        rotate(degrees = phase * 18f + smoothTreble * 34f, pivot = triCenter) {
                            val tri = Path().apply {
                                for (k in 0 until 3) {
                                    val ang = (-90f + k * 120f) * PI.toFloat() / 180f
                                    val px = triCenter.x + cos(ang) * triRadius
                                    val py = triCenter.y + sin(ang) * triRadius
                                    if (k == 0) moveTo(px, py) else lineTo(px, py)
                                }
                                close()
                            }
                            drawPath(tri, color = bauhausOchre)
                            drawPath(tri, color = bauhausInk, style = Stroke(2.dp.toPx()))
                        }

                        // Diagonal compass rule + drafting arc
                        drawLine(
                            color = bauhausInk,
                            start = Offset(w * 0.08f, h * 0.82f),
                            end = Offset(w * 0.92f, h * 0.14f),
                            strokeWidth = 2.2.dp.toPx()
                        )
                        drawCircle(
                            color = bauhausInk,
                            radius = (112f + smoothSubBass * 10f).dp.toPx(),
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.6.dp.toPx())
                        )
                    }

                    BauhausCompositionMode.DESSAU -> {
                        // Strict orthogonal architectural slabs sliding on X/Y axes
                        val slabSlideX = smoothMid * 34.dp.toPx()
                        val slabSlideY = smoothSubBass * 22.dp.toPx()

                        // Large ochre vertical monolith
                        drawRect(
                            color = bauhausOchre,
                            topLeft = Offset(w * 0.68f, 18.dp.toPx() + slabSlideY),
                            size = Size(w * 0.24f, h * 0.60f)
                        )
                        // Ultramarine horizontal base girder
                        drawRect(
                            color = bauhausUltramarine,
                            topLeft = Offset(14.dp.toPx() + slabSlideX * 0.4f, h * 0.62f),
                            size = Size(w * 0.64f, 36.dp.toPx())
                        )
                        // Vermilion quarter-circle Bauhaus corner arc
                        val arcR = (96f + smoothSubBass * 24f).dp.toPx()
                        drawArc(
                            color = bauhausVermilion,
                            startAngle = 0f,
                            sweepAngle = 90f,
                            useCenter = true,
                            topLeft = Offset(-arcR + 28.dp.toPx(), -arcR + 34.dp.toPx()),
                            size = Size(arcR * 2f, arcR * 2f)
                        )
                        // Heavy black orthogonal steel girders
                        drawRect(
                            color = bauhausInk,
                            topLeft = Offset(w * 0.14f, 0f),
                            size = Size(8.dp.toPx(), h * 0.78f)
                        )
                        drawRect(
                            color = bauhausInk,
                            topLeft = Offset(0f, h * 0.20f),
                            size = Size(w, 6.dp.toPx())
                        )
                        // Treble tick dots along the girder
                        val dots = 8
                        for (i in 0 until dots) {
                            val active = i < (smoothTreble * dots + 1).toInt()
                            drawCircle(
                                color = if (active) bauhausVermilion else bauhausInk.copy(alpha = 0.25f),
                                radius = 3.5.dp.toPx(),
                                center = Offset(w * 0.22f + i * 16.dp.toPx(), h * 0.14f)
                            )
                        }
                    }

                    BauhausCompositionMode.KINETIC -> {
                        // Concentric orbiting planetary rings + rotating diagonal compass arms
                        val orbitR = 114.dp.toPx()
                        drawCircle(
                            color = bauhausInk.copy(alpha = 0.22f),
                            radius = orbitR,
                            center = Offset(cx, cy),
                            style = Stroke(
                                width = 1.6.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                            )
                        )
                        drawCircle(
                            color = bauhausInk.copy(alpha = 0.4f),
                            radius = orbitR * 0.72f,
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.4.dp.toPx())
                        )

                        // Orbiting vermilion bass sphere
                        val redAng = phase * 1.1f
                        val redPos = Offset(
                            cx + cos(redAng) * orbitR,
                            cy + sin(redAng) * orbitR * 0.85f
                        )
                        drawCircle(
                            color = bauhausVermilion,
                            radius = (26f + smoothSubBass * 22f).dp.toPx(),
                            center = redPos
                        )

                        // Counter-orbiting ultramarine mid slab
                        val blueAng = -phase * 0.85f + 1.8f
                        val bluePos = Offset(
                            cx + cos(blueAng) * (orbitR * 0.88f),
                            cy + sin(blueAng) * (orbitR * 0.78f)
                        )
                        rotate(degrees = blueAng * 57.3f, pivot = bluePos) {
                            val rw = (58f + smoothMid * 28f).dp.toPx()
                            val rh = 24.dp.toPx()
                            drawRect(
                                color = bauhausUltramarine,
                                topLeft = Offset(bluePos.x - rw * 0.5f, bluePos.y - rh * 0.5f),
                                size = Size(rw, rh)
                            )
                        }

                        // Orbiting ochre treble triangle
                        val yelAng = phase * 1.45f + 3.7f
                        val yelPos = Offset(
                            cx + cos(yelAng) * (orbitR * 0.94f),
                            cy + sin(yelAng) * (orbitR * 0.82f)
                        )
                        rotate(degrees = yelAng * 57.3f, pivot = yelPos) {
                            val r = (24f + smoothTreble * 18f).dp.toPx()
                            val p = Path().apply {
                                moveTo(yelPos.x, yelPos.y - r)
                                lineTo(yelPos.x + r * 0.9f, yelPos.y + r * 0.75f)
                                lineTo(yelPos.x - r * 0.9f, yelPos.y + r * 0.75f)
                                close()
                            }
                            drawPath(p, color = bauhausOchre)
                            drawPath(p, color = bauhausInk, style = Stroke(1.8.dp.toPx()))
                        }

                        // Sweeping compass needle through center
                        val needleAng = phase * 0.6f + smoothMid * 0.8f
                        drawLine(
                            color = bauhausInk,
                            start = Offset(cx - cos(needleAng) * 145.dp.toPx(), cy - sin(needleAng) * 145.dp.toPx()),
                            end = Offset(cx + cos(needleAng) * 145.dp.toPx(), cy + sin(needleAng) * 145.dp.toPx()),
                            strokeWidth = 2.4.dp.toPx()
                        )
                    }
                }
            }

            // Top Bauhaus Workshop Header Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .background(bauhausInk)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "BAUHAUS ARCHIV // ${mode.subtitle}",
                        color = bauhausPaper,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 8.5.sp,
                        letterSpacing = 1.0.sp
                    )
                }

                // Primary Triad Color Key (Red Circle, Blue Block, Yellow Triangle-Dot)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(bauhausPaper.copy(alpha = 0.92f))
                        .border(1.2.dp, bauhausInk)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(bauhausVermilion))
                    Box(modifier = Modifier.size(9.dp).background(bauhausUltramarine))
                    Box(modifier = Modifier.size(9.dp).clip(CutCornerShape(topStart = 5.dp, topEnd = 5.dp)).background(bauhausOchre))
                }
            }

            // Crisp Geometric Album Artwork Window (shape adapts to Weimar / Dessau / Kinetic)
            val windowShape = when (mode) {
                BauhausCompositionMode.WEIMAR -> CircleShape
                BauhausCompositionMode.DESSAU -> RoundedCornerShape(0.dp)
                BauhausCompositionMode.KINETIC -> CutCornerShape(22.dp)
            }
            val windowScale = 1f + telemetry.beatPulse * 0.032f
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(
                        x = when (mode) {
                            BauhausCompositionMode.WEIMAR -> (-8).dp
                            BauhausCompositionMode.DESSAU -> 6.dp
                            BauhausCompositionMode.KINETIC -> 0.dp
                        },
                        y = (-14).dp
                    )
                    .size(168.dp)
                    .graphicsLayer {
                        scaleX = windowScale
                        scaleY = windowScale
                    }
                    .shadow(10.dp, windowShape)
                    .clip(windowShape)
                    .background(seedColor)
                    .border(3.5.dp, bauhausInk, windowShape)
            ) {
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
                                    colors = listOf(bauhausUltramarine, bauhausVermilion)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = bauhausPaper,
                            modifier = Modifier.size(56.dp)
                        )
                    }
                }
            }

            // Bottom Constructivist Typography & Telemetry Plinth
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(bauhausInk)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title.uppercase(Locale.US),
                        color = bauhausPaper,
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        letterSpacing = 0.4.sp,
                        softWrap = false,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${track.artist.uppercase(Locale.US)}  •  ${track.album.ifBlank { "WORKSHOP" }.uppercase(Locale.US)}",
                        color = bauhausOchre,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Live Sub / Mid / Treble Bar Trio
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.height(28.dp)
                ) {
                    BauhausEnergyBar(smoothSubBass, bauhausVermilion)
                    BauhausEnergyBar(smoothMid, bauhausUltramarine)
                    BauhausEnergyBar(smoothTreble, bauhausOchre)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Interactive Bauhaus Composition Mode Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BauhausCompositionMode.entries.forEachIndexed { idx, option ->
                if (idx > 0) Spacer(modifier = Modifier.width(8.dp))
                val selected = option == mode
                val accent = when (option) {
                    BauhausCompositionMode.WEIMAR -> bauhausVermilion
                    BauhausCompositionMode.DESSAU -> bauhausUltramarine
                    BauhausCompositionMode.KINETIC -> bauhausOchre
                }
                val textColor = when {
                    !selected -> Color(0xFFECEFF5)
                    option == BauhausCompositionMode.KINETIC -> bauhausInk
                    else -> Color.White
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (selected) accent else Color(0xFF1A1C24))
                        .border(1.3.dp, if (selected) bauhausPaper else Color.White.copy(alpha = 0.16f), RoundedCornerShape(3.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            mode = option
                        }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = option.label,
                        color = textColor,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.9.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun BauhausEnergyBar(level: Float, color: Color) {
    val barHeight = (6f + level.coerceIn(0f, 1f) * 22f).dp
    Box(
        modifier = Modifier
            .width(7.dp)
            .height(barHeight)
            .background(color)
    )
}

// =================================================================================================
// 3. 2-INK OFF-REGISTER RISOGRAPH PRINT STAGE (HALFTONE BEN-DAY DOTS + DRUM COVERAGE METER)
// =================================================================================================

private enum class RisoDrumPair(
    val label: String,
    val drumAName: String,
    val drumBName: String,
    val inkA: Color,
    val inkB: Color,
    val overprintInk: Color
) {
    PINK_AQUA(
        label = "PINK + AQUA",
        drumAName = "FLUO PINK",
        drumBName = "AQUA",
        inkA = Color(0xFFFF48B0),
        inkB = Color(0xFF00A9B5),
        overprintInk = Color(0xFF421F5E)
    ),
    FLUORO_COBALT(
        label = "FLUORO + COBALT",
        drumAName = "FLUO ORANGE",
        drumBName = "COBALT",
        inkA = Color(0xFFFF6C2F),
        inkB = Color(0xFF284DD4),
        overprintInk = Color(0xFF3E1C3D)
    ),
    SUNFLOWER_VIOLET(
        label = "SUNFLOWER + VIOLET",
        drumAName = "SUNFLOWER",
        drumBName = "VIOLET",
        inkA = Color(0xFFF5B700),
        inkB = Color(0xFF6B32A8),
        overprintInk = Color(0xFF4D2A19)
    ),
    RED_TEAL(
        label = "RED + TEAL",
        drumAName = "BRIGHT RED",
        drumBName = "TEAL",
        inkA = Color(0xFFE63946),
        inkB = Color(0xFF00838A),
        overprintInk = Color(0xFF2B1C24)
    )
}

@Composable
fun BounzeStudioRisographPrintStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    val risoPaper = Color(0xFFF4EDE0)
    val risoCharcoal = Color(0xFF1F1D1B)

    var drumPair by remember { mutableStateOf(RisoDrumPair.PINK_AQUA) }
    var misregisterLevel by remember { mutableIntStateOf(1) } // 0 = TIGHT, 1 = OFFSET, 2 = WILD

    val baseOffsetDp = when (misregisterLevel) {
        0 -> 2.2f
        1 -> 4.6f
        else -> 7.8f
    }
    val beatJitter = telemetry.beatPulse * 2.4f
    val shiftDp = baseOffsetDp + beatJitter

    // Live 2-channel ink-drum coverage metrics
    val drumACoverage = (0.38f + telemetry.bassEnergy * 0.42f + telemetry.overallEnergy * 0.16f).coerceIn(0.18f, 0.98f)
    val drumBCoverage = (0.34f + telemetry.trebleEnergy * 0.40f + telemetry.midEnergy * 0.22f).coerceIn(0.16f, 0.96f)

    // Desaturated high-contrast halftone base filter for authentic stencil feel
    val stencilMatrix = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.25f) })
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Uncoated Archival Risograph Sheet
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(388.dp)
                .shadow(11.dp, RoundedCornerShape(4.dp))
                .clip(RoundedCornerShape(4.dp))
                .background(risoPaper)
                .border(1.dp, Color(0xFFD6CCBA), RoundedCornerShape(4.dp))
        ) {
            // Archival Uncoated Paper Fiber Grain + Corner Registration Crosshairs + Accent Halftone
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Warm uncoated Munken paper grain speckles
                for (i in 0 until 120) {
                    val px = editorialHash(track.id.hashCode() + i * 23) * w
                    val py = editorialHash(track.id.hashCode() + i * 41 + 7) * h
                    val r = (0.45f + editorialHash(i * 17) * 0.85f).dp.toPx()
                    drawCircle(
                        color = Color(0xFF7B6C58).copy(alpha = 0.09f),
                        radius = r,
                        center = Offset(px, py)
                    )
                }

                // Off-register background halftone Ben-Day banner block in upper-right corner
                val dotPitch = 7.dp.toPx()
                val zoneLeft = w * 0.54f
                val zoneTop = 18.dp.toPx()
                val zoneW = w * 0.40f
                val zoneH = 110.dp.toPx()
                var dy = zoneTop
                var rowIdx = 0
                while (dy < zoneTop + zoneH) {
                    var dx = zoneLeft + if (rowIdx % 2 == 0) 0f else dotPitch * 0.5f
                    while (dx < zoneLeft + zoneW) {
                        val binIndex = ((dx - zoneLeft) / zoneW * 16f).toInt().coerceIn(0, 31)
                        val binVal = telemetry.fftBins.getOrElse(binIndex) { 0.25f }
                        val dotR = (1.1f + binVal * 1.45f).dp.toPx()
                        drawCircle(
                            color = drumPair.inkA.copy(alpha = 0.28f),
                            radius = dotR,
                            center = Offset(dx, dy)
                        )
                        drawCircle(
                            color = drumPair.inkB.copy(alpha = 0.22f),
                            radius = dotR * 0.88f,
                            center = Offset(dx + shiftDp.dp.toPx() * 0.65f, dy + shiftDp.dp.toPx() * 0.45f)
                        )
                        dx += dotPitch
                    }
                    dy += dotPitch
                    rowIdx++
                }

                // Authentic Printer Registration Crosshairs in 4 Margins
                val regInset = 12.dp.toPx()
                val regR = 4.2.dp.toPx()
                drawRegistrationTarget(Offset(regInset, regInset), regR, drumPair.inkA, 1.dp.toPx())
                drawRegistrationTarget(Offset(w - regInset, regInset), regR, drumPair.inkB, 1.dp.toPx())
                drawRegistrationTarget(Offset(regInset, h - regInset), regR, drumPair.inkB, 1.dp.toPx())
                drawRegistrationTarget(Offset(w - regInset, h - regInset), regR, drumPair.inkA, 1.dp.toPx())
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header: Riso Press Stamp + Interactive Misregister Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "RISOGRAPH MZ-1070 • 2-DRUM EDITION",
                            color = drumPair.overprintInk,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 8.sp,
                            letterSpacing = 0.9.sp
                        )
                        Text(
                            text = "${drumPair.drumAName} / ${drumPair.drumBName}",
                            color = drumPair.inkB,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 7.5.sp
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(drumPair.inkA.copy(alpha = 0.18f))
                            .border(1.dp, drumPair.inkA, RoundedCornerShape(3.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                misregisterLevel = (misregisterLevel + 1) % 3
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        val regLabel = when (misregisterLevel) {
                            0 -> "REG: TIGHT"
                            1 -> "REG: OFFSET"
                            else -> "REG: WILD"
                        }
                        Text(
                            text = regLabel,
                            color = drumPair.overprintInk,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 7.5.sp,
                            letterSpacing = 0.6.sp
                        )
                    }
                }

                // Off-Register 2-Ink Stencil Title Block (Ink A & Ink B plates visibly offset!)
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Shadow Plate A (shifted up-left)
                    Text(
                        text = track.title.uppercase(Locale.US),
                        color = drumPair.inkA.copy(alpha = 0.78f),
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 21.sp,
                        lineHeight = 21.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.offset(x = (-shiftDp * 0.45f).dp, y = (-shiftDp * 0.35f).dp),
                        softWrap = false,
                    )
                    // Shadow Plate B (shifted down-right)
                    Text(
                        text = track.title.uppercase(Locale.US),
                        color = drumPair.inkB.copy(alpha = 0.78f),
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 21.sp,
                        lineHeight = 21.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.offset(x = (shiftDp * 0.45f).dp, y = (shiftDp * 0.35f).dp),
                        softWrap = false,
                    )
                    // Overprint core registration pass
                    Text(
                        text = track.title.uppercase(Locale.US),
                        color = drumPair.overprintInk.copy(alpha = 0.92f),
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 21.sp,
                        lineHeight = 21.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }

                // Center Print Plate: Visible Misaligned Color Plates + Halftone Ben-Day Screen Over Artwork
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(186.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Misregistered Layered Cover Frame
                    Box(
                        modifier = Modifier
                            .size(172.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        // Off-register Ink A plate
                        Box(
                            modifier = Modifier
                                .size(156.dp)
                                .offset(x = (-shiftDp).dp, y = (-shiftDp * 0.75f).dp)
                                .background(drumPair.inkA.copy(alpha = 0.78f))
                        )
                        // Off-register Ink B plate
                        Box(
                            modifier = Modifier
                                .size(156.dp)
                                .offset(x = shiftDp.dp, y = (shiftDp * 0.75f).dp)
                                .background(drumPair.inkB.copy(alpha = 0.78f))
                        )
                        // Main Halftone-Screened Album Print
                        Box(
                            modifier = Modifier
                                .size(156.dp)
                                .background(risoCharcoal)
                                .border(1.4.dp, drumPair.overprintInk)
                        ) {
                            if (!track.artUri.isNullOrBlank()) {
                                AsyncImage(
                                    model = track.artUri,
                                    contentDescription = track.title,
                                    contentScale = ContentScale.Crop,
                                    colorFilter = stencilMatrix,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(drumPair.inkA, drumPair.inkB)
                                            )
                                        )
                                )
                            }

                            // Dual-Angle Ben-Day Halftone Dot Screen Overlay (15° Ink A + 75° Ink B)
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height
                                // Duotone screen wash
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            drumPair.inkA.copy(alpha = 0.34f),
                                            drumPair.inkB.copy(alpha = 0.34f)
                                        )
                                    ),
                                    blendMode = BlendMode.Screen
                                )

                                // Angled Ben-Day Halftone Dots modulated by audio energy
                                val pitch = 6.5.dp.toPx()
                                val dotScale = 1f + telemetry.beatPulse * 0.28f
                                clipRect {
                                    rotate(degrees = 15f, pivot = Offset(w * 0.5f, h * 0.5f)) {
                                        var y = -h * 0.25f
                                        while (y < h * 1.25f) {
                                            var x = -w * 0.25f
                                            while (x < w * 1.25f) {
                                                drawCircle(
                                                    color = drumPair.inkA.copy(alpha = 0.24f),
                                                    radius = 1.15.dp.toPx() * dotScale,
                                                    center = Offset(x, y)
                                                )
                                                x += pitch
                                            }
                                            y += pitch
                                        }
                                    }
                                    rotate(degrees = 75f, pivot = Offset(w * 0.5f, h * 0.5f)) {
                                        var y = -h * 0.25f
                                        while (y < h * 1.25f) {
                                            var x = -w * 0.25f
                                            while (x < w * 1.25f) {
                                                drawCircle(
                                                    color = drumPair.inkB.copy(alpha = 0.20f),
                                                    radius = 1.05.dp.toPx() * dotScale,
                                                    center = Offset(x + 1.8.dp.toPx(), y)
                                                )
                                                x += pitch
                                            }
                                            y += pitch
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Right Column: Live 2-Channel Ink-Drum Coverage Meter + Track Credits
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = track.artist.uppercase(Locale.US),
                                color = drumPair.overprintInk,
                                fontFamily = tokens.bodyFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = track.album.ifBlank { "PRINT RUN #01" },
                                color = risoCharcoal.copy(alpha = 0.72f),
                                fontFamily = tokens.monoFont,
                                fontSize = 8.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                        }

                        // Live Ink-Drum Coverage Meter
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, drumPair.overprintInk.copy(alpha = 0.45f))
                                .background(risoPaper.copy(alpha = 0.86f))
                                .padding(7.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "INK-DRUM COVERAGE",
                                color = drumPair.overprintInk,
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 7.sp,
                                letterSpacing = 0.7.sp
                            )
                            RisoDrumCoverageRow(
                                label = "DRUM A",
                                coverage = drumACoverage,
                                color = drumPair.inkA,
                                textColor = risoCharcoal,
                                monoFont = tokens.monoFont
                            )
                            RisoDrumCoverageRow(
                                label = "DRUM B",
                                coverage = drumBCoverage,
                                color = drumPair.inkB,
                                textColor = risoCharcoal,
                                monoFont = tokens.monoFont
                            )
                        }

                        // Print Run Specs
                        Text(
                            text = "${track.bpm} BPM • ${track.codec.uppercase(Locale.US)}\n${if (isPlaying) "PRESS RUNNING" else "INK DRYING"}",
                            color = drumPair.overprintInk.copy(alpha = 0.85f),
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 7.5.sp,
                            lineHeight = 10.sp
                        )
                    }
                }

                // Bottom 2-Drum Step-Wedge Density Calibration Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        listOf(0.25f, 0.5f, 0.75f, 1f).forEach { alpha ->
                            Box(
                                modifier = Modifier
                                    .size(width = 14.dp, height = 7.dp)
                                    .background(drumPair.inkA.copy(alpha = alpha))
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        listOf(0.25f, 0.5f, 0.75f, 1f).forEach { alpha ->
                            Box(
                                modifier = Modifier
                                    .size(width = 14.dp, height = 7.dp)
                                    .background(drumPair.inkB.copy(alpha = alpha))
                            )
                        }
                    }
                    Text(
                        text = "SOY INK • 150GSM MUNKEN",
                        color = risoCharcoal.copy(alpha = 0.7f),
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 7.5.sp,
                        letterSpacing = 0.7.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Interactive 2-Ink Drum Pair Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RisoDrumPair.entries.forEach { pair ->
                val selected = pair == drumPair
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (selected) Color(0xFFF4EDE0) else Color(0xFF1A1C24))
                        .border(
                            width = 1.2.dp,
                            color = if (selected) pair.inkA else Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(999.dp)
                        )
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            drumPair = pair
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(modifier = Modifier.size(14.dp, 9.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(pair.inkA)
                            )
                            Box(
                                modifier = Modifier
                                    .offset(x = 5.dp)
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(pair.inkB.copy(alpha = 0.85f))
                            )
                        }
                        Text(
                            text = pair.label,
                            color = if (selected) Color(0xFF1A1816) else Color(0xFFECEFF5),
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 9.sp,
                            letterSpacing = 0.4.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RisoDrumCoverageRow(
    label: String,
    coverage: Float,
    color: Color,
    textColor: Color,
    monoFont: androidx.compose.ui.text.font.FontFamily
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                color = textColor,
                fontFamily = monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 7.sp
            )
            Text(
                text = "${(coverage * 100).toInt()}%",
                color = color,
                fontFamily = monoFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 7.sp
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .background(textColor.copy(alpha = 0.10f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(coverage.coerceIn(0.05f, 1f))
                    .fillMaxHeight()
                    .background(color)
            )
        }
    }
}

// =================================================================================================
// 4. DOUBLE-PAGE INDIE MUSIC ZINE SPREAD STAGE (SADDLE-STITCH STAPLES + LYRICS CALLOUT)
// =================================================================================================

@Composable
fun BounzeStudioZineSpreadStage(
    track: TrackEntity,
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    onTapOpenLyrics: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    val seedColor = remember(track.artSeedColorHex) {
        parseEditorialHex(track.artSeedColorHex, Color(0xFF33394D))
    }

    val zinePaper = Color(0xFFF6F2E9)
    val zineInk = Color(0xFF161618)
    val zineMuted = Color(0xFF5A564E)
    val zineHighlighter = Color(0xFFFFE548)
    val zineStampRed = Color(0xFFD63230)

    val beatLift by animateFloatAsState(
        targetValue = telemetry.beatPulse.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 450f),
        label = "zineBeatLift"
    )

    // Studio table surface framing the open double-page zine spread
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF19191E))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
            .padding(horizontal = 10.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        // Open Double-Page Spread Sheet
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(354.dp)
                .shadow(14.dp, RoundedCornerShape(3.dp))
                .clip(RoundedCornerShape(3.dp))
                .background(zinePaper)
                .border(1.dp, Color(0xFFD1C9BA), RoundedCornerShape(3.dp))
        ) {
            // Left Page & Right Page Content Row
            Row(modifier = Modifier.fillMaxSize()) {
                // =========================================================================
                // LEFT PAGE (PG. 01): STAMPED ISSUE HEADER + HALFTONE TAPED COVER
                // =========================================================================
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(start = 11.dp, end = 14.dp, top = 11.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Tilted Stamped Underground Press Header
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .rotate(-1.8f)
                            .border(1.5.dp, zineStampRed)
                            .background(zineStampRed.copy(alpha = 0.08f))
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Column {
                            Text(
                                text = "ISSUE № 26 / BOUNZE PRESS",
                                color = zineStampRed,
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 7.5.sp,
                                letterSpacing = 0.6.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                            Text(
                                text = "LIMITED XEROX EDITION • ${track.year}",
                                color = zineInk,
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 6.5.sp,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }

                    // Halftone-Framed Cover Art with DIY Translucent Masking Tape Corners
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.95f)
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize(0.90f)
                                .rotate(-1.4f)
                                .background(zineInk)
                                .border(1.8.dp, zineInk)
                        ) {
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
                                        .background(seedColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MusicNote,
                                        contentDescription = null,
                                        tint = zinePaper,
                                        modifier = Modifier.size(40.dp)
                                    )
                                }
                            }

                            // Subtle newsprint halftone dot overlay on cover
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val pitch = 6.dp.toPx()
                                var y = 0f
                                while (y < size.height) {
                                    var x = 0f
                                    while (x < size.width) {
                                        drawCircle(
                                            color = Color.Black.copy(alpha = 0.13f),
                                            radius = 0.9.dp.toPx(),
                                            center = Offset(x, y)
                                        )
                                        x += pitch
                                    }
                                    y += pitch
                                }
                            }
                        }

                        // Top-left masking tape strip
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .offset(x = 2.dp, y = 4.dp)
                                .rotate(-32f)
                                .size(width = 34.dp, height = 11.dp)
                                .background(Color(0xCCE6DCB8))
                                .border(0.5.dp, Color(0x99B8AA84))
                        )
                        // Bottom-right masking tape strip
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .offset(x = (-2).dp, y = (-4).dp)
                                .rotate(-28f)
                                .size(width = 34.dp, height = 11.dp)
                                .background(Color(0xCCE6DCB8))
                                .border(0.5.dp, Color(0x99B8AA84))
                        )

                        // Live Beat-Reactive Ink Stamp Seal
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .offset(x = 2.dp, y = (-2).dp)
                                .graphicsLayer {
                                    val s = 1f + beatLift * 0.08f
                                    scaleX = s
                                    scaleY = s
                                    rotationZ = -10f
                                }
                                .clip(CircleShape)
                                .background(zineHighlighter)
                                .border(1.4.dp, zineInk, CircleShape)
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (isPlaying) "ON AIR" else "SIDE A",
                                color = zineInk,
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 7.sp
                            )
                        }
                    }

                    // Left Page Editorial Pull-Quote + Folio Number
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "\"ANALOG TAPE ARCHIVE — ${track.genre.uppercase(Locale.US)}\"",
                            color = zineInk,
                            fontFamily = tokens.bodyFont,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 8.5.sp,
                            lineHeight = 11.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "PG. 01",
                                color = zineMuted,
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 7.sp
                            )
                            Text(
                                text = "MONO / STEREO",
                                color = zineMuted,
                                fontFamily = tokens.monoFont,
                                fontSize = 7.sp
                            )
                        }
                    }
                }

                // =========================================================================
                // RIGHT PAGE (PG. 02): EDITORIAL DOSSIER, MINI SPECTRUM, BARCODE & LYRICS CTA
                // =========================================================================
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(start = 14.dp, end = 11.dp, top = 11.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Editorial Track Dossier Headline
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "TRACK DOSSIER",
                                color = zineMuted,
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 7.sp,
                                letterSpacing = 0.9.sp
                            )
                            Text(
                                text = "PG. 02",
                                color = zineMuted,
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 7.sp
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.5.dp)
                                .background(zineInk)
                        )

                        Text(
                            text = track.title.uppercase(Locale.US),
                            color = zineInk,
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 14.5.sp,
                            lineHeight = 15.5.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        // Cut-out Yellow Highlighter Artist Strip
                        Box(
                            modifier = Modifier
                                .background(zineHighlighter)
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = track.artist.uppercase(Locale.US),
                                color = zineInk,
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 8.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                        }
                    }

                    // Structured Editorial Spec Table
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, zineInk.copy(alpha = 0.35f))
                            .padding(horizontal = 6.dp, vertical = 5.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        ZineDossierRow("ALBUM", track.album.ifBlank { "ZINE DEMO" }, zineInk, zineMuted, tokens.monoFont)
                        ZineDossierRow("TEMPO", "${track.bpm} BPM / ${track.musicalKey.ifBlank { "—" }}", zineInk, zineMuted, tokens.monoFont)
                        ZineDossierRow("SIGNAL", "${track.codec.uppercase(Locale.US)} ${track.bitDepth}b/${track.sampleRateHz / 1000}k", zineInk, zineMuted, tokens.monoFont)
                        ZineDossierRow("LENGTH", formatEditorialDuration(track.durationMs), zineInk, zineMuted, tokens.monoFont)
                    }

                    // Live Mini Xeroxed Audio-Spectrum Strip
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "LIVE SIGNAL TRACE",
                            color = zineMuted,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 6.5.sp,
                            letterSpacing = 0.8.sp
                        )
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp)
                                .background(zineInk.copy(alpha = 0.06f))
                                .border(0.8.dp, zineInk.copy(alpha = 0.35f))
                                .padding(horizontal = 3.dp, vertical = 2.dp)
                        ) {
                            val bars = 16
                            val gap = 2.dp.toPx()
                            val bw = (size.width - gap * (bars - 1)) / bars
                            val bins = telemetry.fftBins
                            for (i in 0 until bars) {
                                val raw = if (bins.isNotEmpty()) bins[(i * bins.size) / bars] else 0.16f
                                val h = raw.coerceIn(0.12f, 1f) * size.height
                                drawRect(
                                    color = if (raw > 0.65f) zineStampRed else zineInk,
                                    topLeft = Offset(i * (bw + gap), size.height - h),
                                    size = Size(bw, h)
                                )
                            }
                        }
                    }

                    // Authentic UPC-Style Vector Barcode
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(24.dp)
                        ) {
                            val modules = 44
                            val unitW = size.width / modules
                            val seed = track.id.hashCode() xor 0x51a7
                            for (i in 0 until modules) {
                                val guard = (i in 0..2) || (i in (modules - 3) until modules) || (i == modules / 2)
                                val on = if (guard) i % 2 == 0 else editorialHash(seed + i * 19) > 0.43f
                                if (on) {
                                    drawRect(
                                        color = zineInk,
                                        topLeft = Offset(i * unitW, 0f),
                                        size = Size(unitW * 0.78f, if (guard) size.height else size.height * 0.84f)
                                    )
                                }
                            }
                        }
                        val upc = String.format(
                            Locale.US,
                            "0 78426 %05d %d",
                            abs(track.id.hashCode() % 99999),
                            abs(track.title.hashCode() % 9)
                        )
                        Text(
                            text = upc,
                            color = zineInk,
                            fontFamily = tokens.monoFont,
                            fontSize = 7.sp,
                            letterSpacing = 1.1.sp
                        )
                    }

                    // Interactive Tap-to-Open-Lyrics Callout Stamp
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(2.dp))
                            .background(zineInk)
                            .border(1.2.dp, zineStampRed, RoundedCornerShape(2.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onTapOpenLyrics()
                            }
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "OPEN LYRICS SHEET →",
                            color = zineHighlighter,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 8.5.sp,
                            letterSpacing = 0.9.sp
                        )
                    }
                }
            }

            // Center Saddle-Stitch Gutter Crease Shadow + Metallic Wire Staples Overlay
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val midX = w * 0.5f
                val gutterW = 24.dp.toPx()

                // Realistic curved page-fold crease shadow in center spine
                drawRect(
                    brush = Brush.horizontalGradient(
                        0.00f to Color.Transparent,
                        0.32f to Color.Black.copy(alpha = 0.08f),
                        0.48f to Color.Black.copy(alpha = 0.28f),
                        0.50f to Color.Black.copy(alpha = 0.36f),
                        0.52f to Color.White.copy(alpha = 0.16f),
                        0.68f to Color.Black.copy(alpha = 0.07f),
                        1.00f to Color.Transparent,
                        startX = midX - gutterW * 0.5f,
                        endX = midX + gutterW * 0.5f
                    ),
                    topLeft = Offset(midX - gutterW * 0.5f, 0f),
                    size = Size(gutterW, h)
                )

                // Hairline center fold crease
                drawLine(
                    color = Color.Black.copy(alpha = 0.35f),
                    start = Offset(midX, 0f),
                    end = Offset(midX, h),
                    strokeWidth = 0.9.dp.toPx()
                )

                // Two metallic saddle-stitch wire staples binding the center spine
                val staplePositions = listOf(h * 0.26f, h * 0.74f)
                val stapleLen = 22.dp.toPx()
                staplePositions.forEach { sy ->
                    // Staple shadow
                    drawLine(
                        color = Color.Black.copy(alpha = 0.45f),
                        start = Offset(midX + 1.2.dp.toPx(), sy - stapleLen * 0.5f),
                        end = Offset(midX + 1.2.dp.toPx(), sy + stapleLen * 0.5f),
                        strokeWidth = 2.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    // Metallic silver staple wire
                    drawLine(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFF9EA4AE), Color(0xFFF3F6FA), Color(0xFF777D88)),
                            startY = sy - stapleLen * 0.5f,
                            endY = sy + stapleLen * 0.5f
                        ),
                        start = Offset(midX, sy - stapleLen * 0.5f),
                        end = Offset(midX, sy + stapleLen * 0.5f),
                        strokeWidth = 2.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

@Composable
private fun ZineDossierRow(
    label: String,
    value: String,
    ink: Color,
    muted: Color,
    monoFont: androidx.compose.ui.text.font.FontFamily
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = muted,
            fontFamily = monoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 6.5.sp
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = value,
            color = ink,
            fontFamily = monoFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 7.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
            softWrap = false,
        )
    }
}
