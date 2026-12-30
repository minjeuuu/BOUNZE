/*
 * Hardware Field Dot-Matrix 48x30 LED Oscilloscope & True 3D Perspective Retro Vector Terrain
 * Now Playing stages for BOUNZE!.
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
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.audio.AudioTelemetry
import com.example.orng.data.TrackEntity
import com.example.ui.theme.LocalOrngTokens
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

// =================================================================================================
// 1. FIELD MACHINED ALUMINUM 48×30 LED DOT-MATRIX OSCILLOSCOPE STAGE
// =================================================================================================

private const val MATRIX_COLS = 48
private const val MATRIX_ROWS = 30

private enum class DotScopeMode(val label: String, val shortTag: String) {
    WAVEFORM("WAVEFORM", "CH1-TIME"),
    XY_LISSAJOUS("XY LISSAJOUS", "XY-PHASE"),
    PEAK_FFT("PEAK FFT", "SPEC-48"),
    STEREO_PHASE("STEREO PHASE", "L/R-CORR")
}

private enum class DotPhosphorColor(
    val label: String,
    val core: Color,
    val hotCenter: Color,
    val halo: Color,
    val unlit: Color
) {
    AMBER(
        label = "AMBER",
        core = Color(0xFFFFA31A),
        hotCenter = Color(0xFFFFE7B3),
        halo = Color(0xFFFF6D00),
        unlit = Color(0xFF1F1912)
    ),
    CYAN(
        label = "CYAN",
        core = Color(0xFF00E5FF),
        hotCenter = Color(0xFFD1FAFF),
        halo = Color(0xFF0088D1),
        unlit = Color(0xFF111D22)
    ),
    ACID_LIME(
        label = "ACID LIME",
        core = Color(0xFFB7FF2B),
        hotCenter = Color(0xFFEDFFC7),
        halo = Color(0xFF66C700),
        unlit = Color(0xFF182011)
    ),
    CRIMSON(
        label = "CRIMSON",
        core = Color(0xFFFF365B),
        hotCenter = Color(0xFFFFD1DA),
        halo = Color(0xFFC9002B),
        unlit = Color(0xFF211216)
    )
}

@Composable
fun BounzeStudioDotMatrixScopeStage(
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    track: TrackEntity,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current

    var scopeMode by remember { mutableStateOf(DotScopeMode.WAVEFORM) }
    var phosphor by remember { mutableStateOf(DotPhosphorColor.AMBER) }

    // Interactive machined rotary encoder dial states
    var gainLevel by remember { mutableFloatStateOf(1.15f) } // 0.45f .. 2.20f
    var persistLevel by remember { mutableFloatStateOf(0.76f) } // 0.35f .. 0.93f

    // Phosphor framebuffer (48 x 30) + FFT peak-hold caps (48)
    val matrixBuffer = remember { FloatArray(MATRIX_COLS * MATRIX_ROWS) }
    val fftPeaks = remember { FloatArray(MATRIX_COLS) }
    var frameCounter by remember { mutableLongStateOf(0L) }

    val latestTelemetry by rememberUpdatedState(telemetry)
    val latestPlaying by rememberUpdatedState(isPlaying)
    val latestMode by rememberUpdatedState(scopeMode)
    val latestGain by rememberUpdatedState(gainLevel)
    val latestPersist by rememberUpdatedState(persistLevel)

    // Real-time 60fps phosphor persistence & trace rasterizer
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        var clock = 0f
        while (true) {
            withFrameNanos { nanos ->
                val dt = if (lastNanos == 0L) 0.016f else ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
                lastNanos = nanos
                clock += dt * if (latestPlaying) 2.6f else 0.7f

                val tel = latestTelemetry
                val decayFactor = (latestPersist * (1f - dt * 4.5f)).coerceIn(0.28f, 0.94f)
                for (i in matrixBuffer.indices) {
                    val v = matrixBuffer[i] * decayFactor
                    matrixBuffer[i] = if (v < 0.02f) 0f else v
                }

                when (latestMode) {
                    DotScopeMode.WAVEFORM -> {
                        rasterizeWaveformToMatrix(
                            buffer = matrixBuffer,
                            waveform = tel.waveform,
                            energy = tel.overallEnergy,
                            bass = tel.bassEnergy,
                            gain = latestGain,
                            clock = clock,
                            isPlaying = latestPlaying
                        )
                    }
                    DotScopeMode.XY_LISSAJOUS -> {
                        rasterizeLissajousToMatrix(
                            buffer = matrixBuffer,
                            tel = tel,
                            gain = latestGain,
                            clock = clock,
                            isPlaying = latestPlaying
                        )
                    }
                    DotScopeMode.PEAK_FFT -> {
                        rasterizePeakFftToMatrix(
                            buffer = matrixBuffer,
                            peaks = fftPeaks,
                            fftBins = tel.fftBins,
                            gain = latestGain,
                            dt = dt,
                            clock = clock,
                            isPlaying = latestPlaying
                        )
                    }
                    DotScopeMode.STEREO_PHASE -> {
                        rasterizeStereoPhaseToMatrix(
                            buffer = matrixBuffer,
                            tel = tel,
                            gain = latestGain,
                            clock = clock,
                            isPlaying = latestPlaying
                        )
                    }
                }
                frameCounter++
            }
        }
    }

    // Live dBFS readout computed safely from RMS level
    val dbfs = remember(telemetry.rmsLevel) {
        if (telemetry.rmsLevel <= 0.001f) -60.0f
        else (20f * log10(telemetry.rmsLevel.coerceIn(0.001f, 1f))).coerceIn(-60f, 0f)
    }

    // Machined Anodized Aluminum Hardware Chassis
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(14.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFDDDFE2),
                        Color(0xFFCFD2D6),
                        Color(0xFFC2C6CB)
                    )
                )
            )
            .border(
                width = 1.6.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.85f),
                        Color(0xFF9EA4AC),
                        Color(0xFF7D838C)
                    )
                ),
                shape = RoundedCornerShape(20.dp)
            )
            .padding(horizontal = 13.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // Top Chassis Plate: Recessed Hex Screws + Laser-Etched Model Name + Speaker Micro-Grille
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MachinedHexScrew()
                Column {
                    Text(
                        text = "BZ-48 FIELD SCOPE",
                        color = Color(0xFF1F2227),
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp,
                        letterSpacing = 1.1.sp
                    )
                    Text(
                        text = "${scopeMode.shortTag} • 48×30 LED MATRIX",
                        color = Color(0xFF565B64),
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 7.5.sp,
                        letterSpacing = 0.7.sp
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Machined acoustic perforation grille dots
                Canvas(modifier = Modifier.size(width = 38.dp, height = 14.dp)) {
                    val cols = 6
                    val rows = 2
                    val dx = size.width / (cols - 1)
                    val dy = size.height / (rows)
                    for (r in 0 until rows) {
                        for (c in 0 until cols) {
                            drawCircle(
                                color = Color(0xFF3E424A),
                                radius = 1.3.dp.toPx(),
                                center = Offset(c * dx, dy * 0.5f + r * dy)
                            )
                        }
                    }
                }
                MachinedHexScrew()
            }
        }

        // Recessed Deep-Obsidian Glass Bezel Housing the 48×30 Discrete Circular LED Display
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(216.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF07080A))
                .border(2.2.dp, Color(0xFF2B2F36), RoundedCornerShape(10.dp))
                .padding(6.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Bind frameCounter read inside Canvas DrawScope so Compose redraws smoothly each frame
                val tick = frameCounter
                if (tick >= 0L) {
                    drawDotMatrixOscilloscope(
                        buffer = matrixBuffer,
                        phosphor = phosphor,
                        mode = scopeMode
                    )
                }
            }

            // Corner engraved glass bezel micro-tags
            Text(
                text = scopeMode.label,
                color = phosphor.core.copy(alpha = 0.78f),
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 7.5.sp,
                letterSpacing = 0.8.sp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
            Text(
                text = if (isPlaying) "TRIG AUTO" else "HOLD",
                color = if (telemetry.isClipping) Color(0xFFFF4055) else phosphor.core.copy(alpha = 0.72f),
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 7.5.sp,
                letterSpacing = 0.8.sp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }

        // Live Precision Telemetry Footer Bar (dBFS / RMS / BPM / CLIP)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF14161B))
                .border(1.dp, Color(0xFF393E47), RoundedCornerShape(6.dp))
                .padding(horizontal = 9.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ScopeTelemetryCell("dBFS", String.format(Locale.US, "%5.1f", dbfs), phosphor.core, tokens.monoFont)
            ScopeTelemetryCell("RMS", String.format(Locale.US, "%02d%%", (telemetry.rmsLevel * 100).roundToInt().coerceIn(0, 99)), Color(0xFFEDF2F7), tokens.monoFont)
            ScopeTelemetryCell("PEAK", String.format(Locale.US, "%02d%%", (telemetry.peakLevel * 100).roundToInt().coerceIn(0, 99)), Color(0xFFEDF2F7), tokens.monoFont)
            ScopeTelemetryCell("BPM", if (track.bpm > 0) "${track.bpm}" else "---", Color(0xFFFF8F2B), tokens.monoFont)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (telemetry.isClipping) Color(0xFFFF365B) else Color(0xFF2B313B))
                )
                Text(
                    text = "CLIP",
                    color = if (telemetry.isClipping) Color(0xFFFF365B) else Color(0xFF7D8592),
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 7.5.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Tactile Hardware Mode Switcher Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DotScopeMode.entries.forEach { modeOption ->
                val selected = modeOption == scopeMode
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (selected) Color(0xFF1E2128) else Color(0xFFE7E9EC))
                        .border(
                            width = 1.2.dp,
                            color = if (selected) phosphor.core else Color(0xFF9EA4AE),
                            shape = RoundedCornerShape(6.dp)
                        )
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scopeMode = modeOption
                        }
                        .padding(horizontal = 9.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (selected) phosphor.core else Color(0xFFA7ADB7))
                        )
                        Text(
                            text = modeOption.label,
                            color = if (selected) Color(0xFFF6F8FA) else Color(0xFF23262D),
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 8.5.sp,
                            letterSpacing = 0.4.sp
                        )
                    }
                }
            }
        }

        // Bottom Control Deck: Interactive Phosphor Color Buttons + Dual Machined Rotary Encoder Dials
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Phosphor LED Color Selector Grid (2x2 compact tactile hardware keys)
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = "PHOSPHOR",
                    color = Color(0xFF474C55),
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 7.5.sp,
                    letterSpacing = 0.9.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    DotPhosphorColor.entries.take(2).forEach { col ->
                        PhosphorKeyButton(
                            phosphor = col,
                            selected = col == phosphor,
                            monoFont = tokens.monoFont,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                phosphor = col
                            }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    DotPhosphorColor.entries.drop(2).forEach { col ->
                        PhosphorKeyButton(
                            phosphor = col,
                            selected = col == phosphor,
                            monoFont = tokens.monoFont,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                phosphor = col
                            }
                        )
                    }
                }
            }

            // Dual Tactile Machined Aluminum Rotary Encoder Dials (GAIN + PERSIST)
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MachinedRotaryEncoderDial(
                    label = "GAIN",
                    valueText = String.format(Locale.US, "%.1f×", gainLevel),
                    normalizedValue = ((gainLevel - 0.45f) / 1.75f).coerceIn(0f, 1f),
                    accentColor = Color(0xFFFF6D1F),
                    monoFont = tokens.monoFont,
                    onDelta = { delta ->
                        gainLevel = (gainLevel + delta * 1.4f).coerceIn(0.45f, 2.20f)
                    },
                    onTapStep = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        gainLevel = when {
                            gainLevel < 0.9f -> 1.15f
                            gainLevel < 1.55f -> 1.75f
                            else -> 0.65f
                        }
                    }
                )

                MachinedRotaryEncoderDial(
                    label = "DECAY",
                    valueText = "${(persistLevel * 100).roundToInt()}%",
                    normalizedValue = ((persistLevel - 0.35f) / 0.58f).coerceIn(0f, 1f),
                    accentColor = phosphor.core,
                    monoFont = tokens.monoFont,
                    onDelta = { delta ->
                        persistLevel = (persistLevel + delta * 0.55f).coerceIn(0.35f, 0.93f)
                    },
                    onTapStep = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        persistLevel = when {
                            persistLevel < 0.62f -> 0.78f
                            persistLevel < 0.84f -> 0.91f
                            else -> 0.48f
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun MachinedHexScrew() {
    Canvas(modifier = Modifier.size(11.dp)) {
        val r = size.minDimension * 0.5f
        val c = Offset(r, r)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFB5BAC2), Color(0xFF7D838D)),
                center = Offset(r * 0.75f, r * 0.75f),
                radius = r * 1.2f
            ),
            radius = r,
            center = c
        )
        drawCircle(color = Color(0xFF3E424A), radius = r * 0.46f, center = c)
        drawLine(
            color = Color(0xFF1F2227),
            start = Offset(c.x - r * 0.35f, c.y),
            end = Offset(c.x + r * 0.35f, c.y),
            strokeWidth = 1.1.dp.toPx()
        )
    }
}

@Composable
private fun ScopeTelemetryCell(
    label: String,
    value: String,
    valueColor: Color,
    monoFont: androidx.compose.ui.text.font.FontFamily
) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            color = Color(0xFF777F8C),
            fontFamily = monoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 6.5.sp,
            letterSpacing = 0.7.sp
        )
        Text(
            text = value,
            color = valueColor,
            fontFamily = monoFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 9.sp
        )
    }
}

@Composable
private fun PhosphorKeyButton(
    phosphor: DotPhosphorColor,
    selected: Boolean,
    monoFont: androidx.compose.ui.text.font.FontFamily,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(74.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(if (selected) Color(0xFF1B1E24) else Color(0xFFE7E9EC))
            .border(
                width = 1.1.dp,
                color = if (selected) phosphor.core else Color(0xFFA2A8B2),
                shape = RoundedCornerShape(5.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 5.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(phosphor.core)
            )
            Text(
                text = phosphor.label.split(" ").first(),
                color = if (selected) Color(0xFFF4F6FA) else Color(0xFF23262D),
                fontFamily = monoFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 7.5.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MachinedRotaryEncoderDial(
    label: String,
    valueText: String,
    normalizedValue: Float,
    accentColor: Color,
    monoFont: androidx.compose.ui.text.font.FontFamily,
    onDelta: (Float) -> Unit,
    onTapStep: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val delta = (dragAmount.x - dragAmount.y) / 140f
                            onDelta(delta)
                        }
                    )
                }
                .clickable(onClick = onTapStep),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(48.dp)) {
                val r = size.minDimension * 0.5f
                val center = Offset(r, r)

                // Recessed encoder well shadow
                drawCircle(
                    color = Color(0xFF565B64),
                    radius = r,
                    center = center
                )

                // Machined brushed aluminum knob body
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFF2F4F7),
                            Color(0xFFC5C9D0),
                            Color(0xFF9EA4AE)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height)
                    ),
                    radius = r * 0.88f,
                    center = center
                )

                // Radial CNC knurling notches around rim
                val ticks = 24
                for (i in 0 until ticks) {
                    val ang = (i * 360f / ticks) * PI.toFloat() / 180f
                    val p0 = Offset(center.x + cos(ang) * r * 0.72f, center.y + sin(ang) * r * 0.72f)
                    val p1 = Offset(center.x + cos(ang) * r * 0.87f, center.y + sin(ang) * r * 0.87f)
                    drawLine(
                        color = Color(0xFF6B717C).copy(alpha = 0.45f),
                        start = p0,
                        end = p1,
                        strokeWidth = 0.9.dp.toPx()
                    )
                }

                // Inner cap chamfer
                drawCircle(
                    color = Color(0xFFE4E7EB),
                    radius = r * 0.64f,
                    center = center
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.7f),
                    radius = r * 0.64f,
                    center = center,
                    style = Stroke(width = 0.9.dp.toPx())
                )

                // Active arc sweep indicator (-135° to +135°)
                val angleDeg = -135f + normalizedValue * 270f
                val angleRad = (angleDeg - 90f) * PI.toFloat() / 180f
                val dotPos = Offset(
                    center.x + cos(angleRad) * r * 0.42f,
                    center.y + sin(angleRad) * r * 0.42f
                )
                drawCircle(
                    color = accentColor,
                    radius = 3.2.dp.toPx(),
                    center = dotPos
                )
            }
        }
        Text(
            text = "$label $valueText",
            color = Color(0xFF2B2F36),
            fontFamily = monoFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 7.5.sp,
            letterSpacing = 0.4.sp
        )
    }
}

// --- Matrix Rasterizers ---

private fun plotDot(buffer: FloatArray, col: Int, row: Int, intensity: Float) {
    if (col in 0 until MATRIX_COLS && row in 0 until MATRIX_ROWS) {
        val idx = row * MATRIX_COLS + col
        buffer[idx] = max(buffer[idx], intensity.coerceIn(0f, 1f))
    }
}

private fun plotLineToMatrix(
    buffer: FloatArray,
    x0: Int,
    y0: Int,
    x1: Int,
    y1: Int,
    intensity: Float
) {
    val steps = max(abs(x1 - x0), abs(y1 - y0)).coerceAtLeast(1)
    for (s in 0..steps) {
        val t = s.toFloat() / steps
        val x = (x0 + (x1 - x0) * t).roundToInt()
        val y = (y0 + (y1 - y0) * t).roundToInt()
        plotDot(buffer, x, y, intensity)
        plotDot(buffer, x, y - 1, intensity * 0.25f)
        plotDot(buffer, x, y + 1, intensity * 0.25f)
    }
}

private fun rasterizeWaveformToMatrix(
    buffer: FloatArray,
    waveform: List<Float>,
    energy: Float,
    bass: Float,
    gain: Float,
    clock: Float,
    isPlaying: Boolean
) {
    val midRow = (MATRIX_ROWS - 1) * 0.5f
    val hasSignal = waveform.isNotEmpty() && waveform.any { abs(it) > 0.015f }
    var prevY = midRow.roundToInt()

    for (x in 0 until MATRIX_COLS) {
        val normX = x.toFloat() / (MATRIX_COLS - 1)
        val sample = if (hasSignal) {
            val fIdx = normX * (waveform.size - 1)
            val i0 = fIdx.toInt().coerceIn(0, waveform.lastIndex)
            val i1 = (i0 + 1).coerceIn(0, waveform.lastIndex)
            val frac = fIdx - i0
            val raw = waveform[i0] * (1f - frac) + waveform[i1] * frac
            raw * gain
        } else {
            val amp = if (isPlaying) (0.28f + energy * 0.42f + bass * 0.25f) else 0.22f
            (sin(normX * PI.toFloat() * 4f + clock * 2.2f) * 0.65f +
                sin(normX * PI.toFloat() * 9f - clock * 3.4f) * 0.35f) * amp * gain
        }
        val y = (midRow - sample.coerceIn(-1f, 1f) * (midRow - 1.5f)).roundToInt()
            .coerceIn(0, MATRIX_ROWS - 1)
        if (x > 0) {
            plotLineToMatrix(buffer, x - 1, prevY, x, y, 1.0f)
        } else {
            plotDot(buffer, x, y, 1.0f)
        }
        prevY = y
    }
}

private fun rasterizeLissajousToMatrix(
    buffer: FloatArray,
    tel: AudioTelemetry,
    gain: Float,
    clock: Float,
    isPlaying: Boolean
) {
    val cx = (MATRIX_COLS - 1) * 0.5f
    val cy = (MATRIX_ROWS - 1) * 0.5f
    val rx = (MATRIX_COLS * 0.42f) * gain.coerceIn(0.55f, 1.35f)
    val ry = (MATRIX_ROWS * 0.42f) * gain.coerceIn(0.55f, 1.35f)

    val freqA = 2f + (tel.bassEnergy * 2.5f)
    val freqB = 3f + (tel.trebleEnergy * 2.5f)
    val phaseShift = clock * 1.15f + (tel.leftRms - tel.rightRms) * 2.2f
    val ampScale = if (isPlaying) (0.48f + tel.overallEnergy * 0.52f).coerceIn(0.45f, 1f) else 0.55f

    val samples = 110
    val wave = tel.waveform
    for (s in 0 until samples) {
        val t = (s.toFloat() / samples) * PI.toFloat() * 2f
        val waveMod = if (wave.isNotEmpty()) {
            wave[s % wave.size] * 0.32f
        } else 0f
        val lx = (sin(t * freqA + phaseShift) + waveMod) * ampScale
        val ly = (sin(t * freqB) + waveMod * cos(t)) * ampScale
        val col = (cx + lx.coerceIn(-1f, 1f) * rx).roundToInt()
        val row = (cy - ly.coerceIn(-1f, 1f) * ry).roundToInt()
        plotDot(buffer, col, row, 0.95f)
    }
}

private fun rasterizePeakFftToMatrix(
    buffer: FloatArray,
    peaks: FloatArray,
    fftBins: List<Float>,
    gain: Float,
    dt: Float,
    clock: Float,
    isPlaying: Boolean
) {
    val hasBins = fftBins.isNotEmpty() && fftBins.any { it > 0.01f }
    for (c in 0 until MATRIX_COLS) {
        val raw = if (hasBins) {
            val fIdx = (c.toFloat() / (MATRIX_COLS - 1)) * (fftBins.size - 1)
            val i0 = fIdx.toInt().coerceIn(0, fftBins.lastIndex)
            val i1 = (i0 + 1).coerceIn(0, fftBins.lastIndex)
            val frac = fIdx - i0
            (fftBins[i0] * (1f - frac) + fftBins[i1] * frac) * gain
        } else {
            val wave = abs(sin(c * 0.24f + clock * 1.4f) * cos(c * 0.11f - clock * 0.9f))
            (if (isPlaying) wave * 0.55f else wave * 0.24f) * gain
        }
        val level = raw.coerceIn(0f, 1f)
        val heightRows = (level * (MATRIX_ROWS - 2)).roundToInt()

        // Gravity peak-hold cap
        if (level > peaks[c]) {
            peaks[c] = level
        } else {
            peaks[c] = (peaks[c] - dt * 0.42f).coerceAtLeast(0f)
        }

        // Fill vertical LED column (2-column paired bands with 1-dot spacing every 3rd col for crispness)
        val isDivider = (c % 3 == 2)
        if (!isDivider) {
            for (r in 0 until heightRows) {
                val row = MATRIX_ROWS - 1 - r
                val lum = 0.58f + (r.toFloat() / MATRIX_ROWS) * 0.42f
                plotDot(buffer, c, row, lum)
            }
            val peakRow = (MATRIX_ROWS - 1 - (peaks[c] * (MATRIX_ROWS - 2)).roundToInt())
                .coerceIn(0, MATRIX_ROWS - 1)
            plotDot(buffer, c, peakRow, 1.0f)
        }
    }
}

private fun rasterizeStereoPhaseToMatrix(
    buffer: FloatArray,
    tel: AudioTelemetry,
    gain: Float,
    clock: Float,
    isPlaying: Boolean
) {
    // Upper 22 rows: Stereo Phase Goniometer Diamond (M/S polar scatter)
    val cx = (MATRIX_COLS - 1) * 0.5f
    val cy = 11.5f
    val rad = 10.5f * gain.coerceIn(0.6f, 1.3f)

    // Subtle diamond reference guide dots
    for (k in -8..8 step 2) {
        plotDot(buffer, (cx + k).roundToInt(), (cy - (8 - abs(k))).roundToInt(), 0.22f)
        plotDot(buffer, (cx + k).roundToInt(), (cy + (8 - abs(k))).roundToInt(), 0.22f)
    }

    val lLevel = if (isPlaying) max(tel.leftVu, tel.leftRms).coerceIn(0.12f, 1f) else 0.18f
    val rLevel = if (isPlaying) max(tel.rightVu, tel.rightRms).coerceIn(0.12f, 1f) else 0.18f
    val wave = tel.waveform

    for (i in 0 until 44) {
        val t = (i.toFloat() / 44f) * PI.toFloat() * 2f
        val sample = if (wave.isNotEmpty()) wave[i % wave.size] else sin(t * 2f + clock) * 0.5f
        val l = (sample * lLevel + sin(t + clock * 2f) * 0.25f * lLevel)
        val r = (sample * rLevel + cos(t * 1.5f - clock * 1.8f) * 0.25f * rLevel)
        // Mid = (L + R) / sqrt(2), Side = (L - R) / sqrt(2)
        val mid = (l + r) * 0.707f
        val side = (l - r) * 0.707f
        val col = (cx + side.coerceIn(-1f, 1f) * rad * 1.3f).roundToInt()
        val row = (cy - mid.coerceIn(-1f, 1f) * rad * 0.9f).roundToInt()
        plotDot(buffer, col, row, 0.95f)
    }

    // Bottom 5 rows: Dual Horizontal L & R Stereo LED VU Meters
    val lCols = (lLevel * gain * (MATRIX_COLS - 4)).roundToInt().coerceIn(2, MATRIX_COLS - 2)
    val rCols = (rLevel * gain * (MATRIX_COLS - 4)).roundToInt().coerceIn(2, MATRIX_COLS - 2)
    for (c in 1 until lCols) {
        plotDot(buffer, c, MATRIX_ROWS - 4, 0.92f)
    }
    for (c in 1 until rCols) {
        plotDot(buffer, c, MATRIX_ROWS - 2, 0.92f)
    }
}

private fun DrawScope.drawDotMatrixOscilloscope(
    buffer: FloatArray,
    phosphor: DotPhosphorColor,
    mode: DotScopeMode
) {
    val w = size.width
    val h = size.height
    val cellW = w / MATRIX_COLS
    val cellH = h / MATRIX_ROWS
    val dotRadius = min(cellW, cellH) * 0.36f

    // Subtle precision graticule lines etched beneath LED matrix
    val gratColor = phosphor.core.copy(alpha = 0.09f)
    val vDivs = 8
    val hDivs = 6
    for (i in 1 until vDivs) {
        val x = w * (i.toFloat() / vDivs)
        drawLine(gratColor, Offset(x, 0f), Offset(x, h), strokeWidth = 0.75f)
    }
    for (j in 1 until hDivs) {
        val y = h * (j.toFloat() / hDivs)
        drawLine(gratColor, Offset(0f, y), Offset(w, y), strokeWidth = 0.75f)
    }
    // Center hairline axes
    drawLine(phosphor.core.copy(alpha = 0.16f), Offset(0f, h * 0.5f), Offset(w, h * 0.5f), strokeWidth = 1f)
    if (mode == DotScopeMode.XY_LISSAJOUS || mode == DotScopeMode.STEREO_PHASE) {
        drawLine(phosphor.core.copy(alpha = 0.16f), Offset(w * 0.5f, 0f), Offset(w * 0.5f, h), strokeWidth = 1f)
    }

    // Pass 1: Draw all 48×30 discrete circular LED sockets (unlit & base lit bodies)
    for (r in 0 until MATRIX_ROWS) {
        val cy = (r + 0.5f) * cellH
        val rowOffset = r * MATRIX_COLS
        for (c in 0 until MATRIX_COLS) {
            val cx = (c + 0.5f) * cellW
            val v = buffer[rowOffset + c]
            if (v <= 0.03f) {
                drawCircle(
                    color = phosphor.unlit,
                    radius = dotRadius * 0.86f,
                    center = Offset(cx, cy)
                )
            } else {
                // Soft outer phosphor bloom halo
                if (v > 0.25f) {
                    drawCircle(
                        color = phosphor.halo.copy(alpha = (v * 0.34f).coerceIn(0f, 0.42f)),
                        radius = dotRadius * (1.85f + v * 0.55f),
                        center = Offset(cx, cy),
                        blendMode = BlendMode.Screen
                    )
                }
                // Main LED emitter circle
                drawCircle(
                    color = phosphor.core.copy(alpha = (0.28f + v * 0.72f).coerceIn(0f, 1f)),
                    radius = dotRadius,
                    center = Offset(cx, cy)
                )
                // Bright hot phosphor filament center
                if (v > 0.55f) {
                    drawCircle(
                        color = phosphor.hotCenter.copy(alpha = ((v - 0.55f) / 0.45f).coerceIn(0f, 0.95f)),
                        radius = dotRadius * 0.52f,
                        center = Offset(cx, cy)
                    )
                }
            }
        }
    }
}

// =================================================================================================
// 2. TRUE 3D PERSPECTIVE PROJECTION RETRO VECTOR TERRAIN STAGE (SYNTHWAVE / VECTOR / CYBER / SOLAR)
// =================================================================================================

private const val TERRAIN_Z_SLICES = 22
private const val TERRAIN_X_COLS = 25
private const val STAR_COUNT = 68

private enum class RetroD3Palette(
    val label: String,
    val skyTop: Color,
    val skyMid: Color,
    val horizonGlow: Color,
    val sunTop: Color,
    val sunBottom: Color,
    val terrainWire: Color,
    val terrainFill: Color,
    val floorGrid: Color,
    val starColor: Color,
    val hudInk: Color
) {
    SYNTHWAVE(
        label = "SYNTHWAVE",
        skyTop = Color(0xFF070312),
        skyMid = Color(0xFF1A0933),
        horizonGlow = Color(0xFFFF2A85),
        sunTop = Color(0xFFFFEB5C),
        sunBottom = Color(0xFFFF2478),
        terrainWire = Color(0xFFFF42B3),
        terrainFill = Color(0xFF120624),
        floorGrid = Color(0xFF00F0FF),
        starColor = Color(0xFFE7D6FF),
        hudInk = Color(0xFF00F0FF)
    ),
    VECTOR_GREEN(
        label = "VECTOR GREEN",
        skyTop = Color(0xFF020804),
        skyMid = Color(0xFF05180B),
        horizonGlow = Color(0xFF14D95A),
        sunTop = Color(0xFFC4FFD1),
        sunBottom = Color(0xFF18D958),
        terrainWire = Color(0xFF39FF74),
        terrainFill = Color(0xFF031208),
        floorGrid = Color(0xFF18C952),
        starColor = Color(0xFFB5FFCA),
        hudInk = Color(0xFF39FF74)
    ),
    CYBER_ICE(
        label = "CYBER ICE",
        skyTop = Color(0xFF030916),
        skyMid = Color(0xFF091B36),
        horizonGlow = Color(0xFF33C4FF),
        sunTop = Color(0xFFE8FAFF),
        sunBottom = Color(0xFF288CFF),
        terrainWire = Color(0xFF8BE8FF),
        terrainFill = Color(0xFF061326),
        floorGrid = Color(0xFF3D7BFF),
        starColor = Color(0xFFD6F4FF),
        hudInk = Color(0xFF8BE8FF)
    ),
    SOLAR_GOLD(
        label = "SOLAR GOLD",
        skyTop = Color(0xFF0F0603),
        skyMid = Color(0xFF291206),
        horizonGlow = Color(0xFFFF881A),
        sunTop = Color(0xFFFFF4B8),
        sunBottom = Color(0xFFFF5912),
        terrainWire = Color(0xFFFFC233),
        terrainFill = Color(0xFF1A0B04),
        floorGrid = Color(0xFFFF7A29),
        starColor = Color(0xFFFFE7B3),
        hudInk = Color(0xFFFFC233)
    )
}

private enum class RetroD3CameraPreset(val label: String, val camHeight: Float, val pitchShift: Float) {
    CRUISE("CRUISE", 3.4f, 0.0f),
    LOW_PASS("LOW PASS", 2.2f, -0.05f),
    CANYON("HIGH VIEW", 4.9f, 0.07f)
}

private class Star3D(
    var x: Float,
    var y: Float,
    var z: Float,
    val brightness: Float
)

@Composable
fun BounzeStudioRetroD3Stage(
    telemetry: AudioTelemetry,
    isPlaying: Boolean,
    trackTitle: String,
    bpm: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current

    var palette by remember { mutableStateOf(RetroD3Palette.SYNTHWAVE) }
    var cameraPreset by remember { mutableStateOf(RetroD3CameraPreset.CRUISE) }

    // Interactive subtle camera pan/pitch drag
    var dragYaw by remember { mutableFloatStateOf(0f) }
    var dragPitch by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val smoothYaw by animateFloatAsState(
        targetValue = dragYaw.coerceIn(-2.2f, 2.2f),
        animationSpec = spring(
            dampingRatio = if (isDragging) 0.9f else Spring.DampingRatioMediumBouncy,
            stiffness = if (isDragging) 800f else Spring.StiffnessLow
        ),
        label = "d3Yaw"
    )
    val smoothPitch by animateFloatAsState(
        targetValue = (dragPitch + cameraPreset.pitchShift).coerceIn(-0.14f, 0.14f),
        animationSpec = spring(
            dampingRatio = if (isDragging) 0.9f else Spring.DampingRatioMediumBouncy,
            stiffness = if (isDragging) 800f else Spring.StiffnessLow
        ),
        label = "d3Pitch"
    )

    // Persistent 3D scrolling heightmap ring buffer [zSlice][xCol]
    val terrainRows = remember {
        Array(TERRAIN_Z_SLICES) { slice ->
            FloatArray(TERRAIN_X_COLS) { col ->
                seedMountainHeight(col, slice * 0.45f, emptyList())
            }
        }
    }
    val stars = remember {
        Array(STAR_COUNT) { i ->
            val sx = ((d3Hash(i * 19 + 3) * 2f) - 1f) * 24f
            val sy = (0.8f + d3Hash(i * 37 + 11) * 14f)
            val sz = 2f + d3Hash(i * 53 + 7) * 34f
            val br = 0.45f + d3Hash(i * 71) * 0.55f
            Star3D(sx, sy, sz, br)
        }
    }

    var scrollPhase by remember { mutableFloatStateOf(0f) }
    var totalElapsed by remember { mutableFloatStateOf(0f) }
    var renderTick by remember { mutableLongStateOf(0L) }

    val latestTelemetry by rememberUpdatedState(telemetry)
    val latestPlaying by rememberUpdatedState(isPlaying)
    val latestBpm by rememberUpdatedState(bpm)

    // True 60fps 3D Terrain & Starfield Simulation Loop
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        var rowSeq = 100f
        while (true) {
            withFrameNanos { nanos ->
                val dt = if (lastNanos == 0L) 0.016f else ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
                lastNanos = nanos

                val tel = latestTelemetry
                val bpmFactor = (latestBpm.coerceIn(60, 190) / 118f)
                val speed = if (latestPlaying) {
                    (4.4f * bpmFactor + tel.beatPulse * 2.1f + tel.overallEnergy * 1.4f)
                } else {
                    1.15f
                }

                totalElapsed += dt
                scrollPhase += dt * speed

                // Advance terrain rows whenever scrollPhase crosses 1.0 depth unit
                while (scrollPhase >= 1f) {
                    scrollPhase -= 1f
                    rowSeq += 0.55f
                    // Shift rows toward camera (index 0 is nearest, TERRAIN_Z_SLICES-1 is horizon)
                    for (z in 0 until TERRAIN_Z_SLICES - 1) {
                        val dst = terrainRows[z]
                        val src = terrainRows[z + 1]
                        for (x in 0 until TERRAIN_X_COLS) {
                            dst[x] = src[x]
                        }
                    }
                    // Extrude new horizon ridge row dynamically from telemetry.fftBins
                    val newHorizon = terrainRows[TERRAIN_Z_SLICES - 1]
                    for (x in 0 until TERRAIN_X_COLS) {
                        newHorizon[x] = seedMountainHeight(x, rowSeq, tel.fftBins)
                    }
                }

                // Advance 3D starfield particles toward camera
                val starSpeed = if (latestPlaying) (6.5f + tel.beatPulse * 9.5f) else 1.8f
                for (i in stars.indices) {
                    val st = stars[i]
                    st.z -= dt * starSpeed
                    if (st.z < 1.2f) {
                        st.z = 35f + d3Hash(i * 17 + (totalElapsed * 100).toInt()) * 6f
                        st.x = ((d3Hash(i * 29 + (totalElapsed * 53).toInt()) * 2f) - 1f) * 24f
                        st.y = 1.2f + d3Hash(i * 43 + (totalElapsed * 31).toInt()) * 13f
                    }
                }
                renderTick++
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 3D Viewport Bezel Frame
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(344.dp)
                .shadow(14.dp, RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .background(palette.skyTop)
                .border(1.6.dp, palette.hudInk.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = {
                            isDragging = true
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        onDragEnd = {
                            isDragging = false
                            dragYaw = 0f
                            dragPitch = 0f
                        },
                        onDragCancel = {
                            isDragging = false
                            dragYaw = 0f
                            dragPitch = 0f
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            dragYaw = (dragYaw + dragAmount.x * 0.012f).coerceIn(-2.2f, 2.2f)
                            dragPitch = (dragPitch + dragAmount.y * 0.0005f).coerceIn(-0.12f, 0.12f)
                        }
                    )
                }
        ) {
            // True 3D Perspective Camera Projection Canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                val frame = renderTick
                if (frame >= 0L) {
                    drawRetroD3World(
                        palette = palette,
                        terrainRows = terrainRows,
                        stars = stars,
                        scrollPhase = scrollPhase,
                        elapsed = totalElapsed,
                        camHeight = cameraPreset.camHeight,
                        camX = smoothYaw,
                        pitchOffset = smoothPitch,
                        telemetry = telemetry,
                        isPlaying = isPlaying
                    )
                }
            }

            // Top Vector HUD Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.52f))
                        .border(1.dp, palette.hudInk.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        tint = palette.hudInk,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "D3 TERRAIN • ${if (bpm > 0) "$bpm BPM" else "SYNC"}",
                        color = palette.hudInk,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 8.5.sp,
                        letterSpacing = 0.8.sp
                    )
                }

                // Interactive Camera Preset Switcher Button
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.52f))
                        .border(1.dp, palette.terrainWire.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val nextIdx = (cameraPreset.ordinal + 1) % RetroD3CameraPreset.entries.size
                            cameraPreset = RetroD3CameraPreset.entries[nextIdx]
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "CAM: ${cameraPreset.label}",
                        color = Color.White,
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.sp,
                        letterSpacing = 0.7.sp
                    )
                }
            }

            // Bottom Retro HUD Telemetry Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.72f)
                            )
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = trackTitle.uppercase(Locale.US),
                        color = Color.White,
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        letterSpacing = 0.6.sp,
                        softWrap = false,
                    )
                    Text(
                        text = "DRAG TO BANK CAMERA • ${palette.label} SHADER",
                        color = palette.hudInk.copy(alpha = 0.85f),
                        fontFamily = tokens.monoFont,
                        fontSize = 7.5.sp,
                        letterSpacing = 0.8.sp
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = String.format(
                        Locale.US,
                        "BASS %02d  HI %02d",
                        (telemetry.bassEnergy * 99).roundToInt().coerceIn(0, 99),
                        (telemetry.trebleEnergy * 99).roundToInt().coerceIn(0, 99)
                    ),
                    color = palette.terrainWire,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Interactive Shader Palette Switcher Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RetroD3Palette.entries.forEach { option ->
                val selected = option == palette
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (selected) option.terrainWire else Color(0xFF151822))
                        .border(
                            width = 1.2.dp,
                            color = if (selected) Color.White else option.terrainWire.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(999.dp)
                        )
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            palette = option
                        }
                        .padding(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (selected) option.skyTop else option.terrainWire)
                        )
                        Text(
                            text = option.label,
                            color = if (selected) Color(0xFF0A0B10) else Color(0xFFEEF2F8),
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

private fun d3Hash(seed: Int): Float {
    var x = seed xor 0x45d9f3b
    x = (x xor (x ushr 16)) * 0x45d9f3b
    x = (x xor (x ushr 16)) * 0x45d9f3b
    x = x xor (x ushr 16)
    return ((x and 0x7fffffff).toFloat() / 0x7fffffff.toFloat())
}

private fun seedMountainHeight(col: Int, rowSeq: Float, fftBins: List<Float>): Float {
    val centerCol = (TERRAIN_X_COLS - 1) * 0.5f
    val distFromCenter = abs(col - centerCol) / centerCol // 0 at road center, 1 at outer canyon edge
    // Keep central road corridor flat so perspective floor grid shines cleanly
    if (distFromCenter < 0.24f) return 0f

    val valleyRamp = ((distFromCenter - 0.24f) / 0.76f).coerceIn(0f, 1f)
    val shapedRamp = valleyRamp * valleyRamp * 1.15f + valleyRamp * 0.45f

    // Map distance from canyon edge to FFT frequency bin
    val binVal = if (fftBins.isNotEmpty()) {
        val binIdx = ((1f - valleyRamp) * (fftBins.size - 1)).toInt().coerceIn(0, fftBins.lastIndex)
        fftBins[binIdx]
    } else {
        0.24f
    }

    // Multi-octave procedural ridge noise + FFT audio extrusion
    val ridgeA = abs(sin(col * 0.62f + rowSeq * 0.85f))
    val ridgeB = abs(cos(col * 1.18f - rowSeq * 0.48f)) * 0.55f
    val audioExtrude = binVal * 4.4f
    return ((ridgeA * 2.1f + ridgeB * 1.4f + audioExtrude) * shapedRamp).coerceIn(0f, 7.6f)
}

private fun DrawScope.drawRetroD3World(
    palette: RetroD3Palette,
    terrainRows: Array<FloatArray>,
    stars: Array<Star3D>,
    scrollPhase: Float,
    elapsed: Float,
    camHeight: Float,
    camX: Float,
    pitchOffset: Float,
    telemetry: AudioTelemetry,
    isPlaying: Boolean
) {
    val w = size.width
    val h = size.height
    val horizonY = h * (0.44f + pitchOffset)
    val vanishX = w * 0.5f - camX * w * 0.055f
    val focal = w * 0.62f

    // Subtle audio-reactive camera bob
    val camBob = sin(elapsed * 2.8f) * 0.14f + telemetry.subBassEnergy * 0.28f
    val effectiveCamY = camHeight + camBob

    // 1. Deep Atmospheric Sky Gradient + Horizon Glow
    drawRect(
        brush = Brush.verticalGradient(
            0.00f to palette.skyTop,
            0.42f to palette.skyMid,
            0.52f to palette.horizonGlow.copy(alpha = 0.42f + telemetry.beatPulse * 0.18f),
            0.60f to palette.skyTop,
            1.00f to palette.skyTop
        )
    )

    // 2. Floating 3D Starfield Particles Pulsing to beatPulse
    val starPulse = 1f + telemetry.beatPulse * 0.85f + telemetry.trebleEnergy * 0.5f
    for (i in stars.indices) {
        val st = stars[i]
        val z = st.z.coerceAtLeast(0.8f)
        val sx = vanishX + ((st.x - camX) / z) * focal
        val sy = horizonY - ((st.y) / z) * focal
        if (sx in 0f..w && sy in 0f..horizonY) {
            val depthAlpha = ((1f - z / 38f) * st.brightness).coerceIn(0.15f, 1f)
            val radius = (0.75f + (1f - z / 38f) * 1.75f * starPulse).dp.toPx()
            drawCircle(
                color = palette.starColor.copy(alpha = depthAlpha),
                radius = radius,
                center = Offset(sx, sy)
            )
            // Subtle hyperspace warp tail when beat hits hard
            if (isPlaying && telemetry.beatPulse > 0.35f && z < 18f) {
                val zPrev = z + 1.4f
                val px = vanishX + ((st.x - camX) / zPrev) * focal
                val py = horizonY - ((st.y) / zPrev) * focal
                drawLine(
                    color = palette.starColor.copy(alpha = depthAlpha * 0.45f),
                    start = Offset(px, py),
                    end = Offset(sx, sy),
                    strokeWidth = 1.dp.toPx()
                )
            }
        }
    }

    // 3. Glowing Retro Sun Disc Anchored on Horizon with Classic Horizontal Scan Slices
    val sunRadius = (min(w, h) * 0.215f) * (1f + telemetry.subBassEnergy * 0.06f)
    val sunCenter = Offset(vanishX, horizonY - sunRadius * 0.36f)
    // Outer sun halo bloom
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.horizonGlow.copy(alpha = 0.45f + telemetry.beatPulse * 0.22f),
                palette.horizonGlow.copy(alpha = 0.14f),
                Color.Transparent
            ),
            center = sunCenter,
            radius = sunRadius * 2.15f
        ),
        radius = sunRadius * 2.15f,
        center = sunCenter
    )

    // Sun body clipped cleanly above horizon with retro horizontal slice cutouts
    clipRect(left = 0f, top = 0f, right = w, bottom = horizonY + 2f) {
        drawCircle(
            brush = Brush.verticalGradient(
                colors = listOf(palette.sunTop, palette.sunBottom),
                startY = sunCenter.y - sunRadius,
                endY = sunCenter.y + sunRadius
            ),
            radius = sunRadius,
            center = sunCenter
        )
        // Classic synthwave horizontal scanline slices across lower half of sun
        val sliceCount = 7
        for (s in 0 until sliceCount) {
            val frac = (s + 0.35f) / sliceCount
            val sliceY = sunCenter.y + frac * sunRadius * 0.92f
            val sliceH = (1.6f + frac * 5.2f).dp.toPx()
            drawRect(
                color = palette.skyMid.copy(alpha = 0.92f),
                topLeft = Offset(sunCenter.x - sunRadius - 4f, sliceY),
                size = Size(sunRadius * 2f + 8f, sliceH)
            )
        }
    }

    // Horizon neon bloom bar
    drawLine(
        color = palette.horizonGlow.copy(alpha = 0.85f),
        start = Offset(0f, horizonY),
        end = Offset(w, horizonY),
        strokeWidth = 2.dp.toPx()
    )

    // 4. Perspective 3D Floor Grid Converging at Live Vanishing Point
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                palette.terrainFill,
                palette.skyTop
            ),
            startY = horizonY,
            endY = h
        ),
        topLeft = Offset(0f, horizonY),
        size = Size(w, h - horizonY)
    )

    val worldHalfWidth = 22f
    val zStep = 1.65f
    val zMin = 1.6f

    // Longitudinal perspective floor grid rays converging cleanly to vanishing point
    val floorCols = 14
    for (c in -floorCols..floorCols) {
        val wx = c * 1.85f
        val xNear = vanishX + ((wx - camX) / zMin) * focal
        val yNear = horizonY + (effectiveCamY / zMin) * focal
        val xFar = vanishX + ((wx - camX) / (zMin + TERRAIN_Z_SLICES * zStep)) * focal
        val yFar = horizonY + (effectiveCamY / (zMin + TERRAIN_Z_SLICES * zStep)) * focal
        val isCenterLane = (c == -2 || c == 2)
        drawLine(
            color = palette.floorGrid.copy(alpha = if (isCenterLane) 0.72f else 0.34f),
            start = Offset(xFar, yFar),
            end = Offset(xNear, yNear),
            strokeWidth = if (isCenterLane) 1.5.dp.toPx() else 0.9.dp.toPx()
        )
    }

    // Transverse scrolling speed grid lines locked to scrollPhase
    for (zIdx in 0 until TERRAIN_Z_SLICES) {
        val z = zMin + (zIdx + (1f - scrollPhase)) * zStep
        val sy = horizonY + (effectiveCamY / z) * focal
        if (sy in horizonY..h) {
            val fade = (1f - (zIdx.toFloat() / TERRAIN_Z_SLICES)).coerceIn(0.08f, 0.92f)
            drawLine(
                color = palette.floorGrid.copy(alpha = fade * 0.65f),
                start = Offset(0f, sy),
                end = Offset(w, sy),
                strokeWidth = (0.7f + fade * 1.1f).dp.toPx()
            )
        }
    }

    // 5. True 3D Projected Wireframe Mountain Valley Terrain (Painter's Algorithm Back-to-Front)
    val projectedRows = Array(TERRAIN_Z_SLICES) { Array(TERRAIN_X_COLS) { Offset.Zero } }
    for (zIdx in 0 until TERRAIN_Z_SLICES) {
        val z = zMin + (zIdx + (1f - scrollPhase)) * zStep
        val rowHeights = terrainRows[zIdx]
        val outRow = projectedRows[zIdx]
        for (xIdx in 0 until TERRAIN_X_COLS) {
            val normX = (xIdx.toFloat() / (TERRAIN_X_COLS - 1)) * 2f - 1f
            val wx = normX * worldHalfWidth
            val wy = rowHeights[xIdx]
            val sx = vanishX + ((wx - camX) / z) * focal
            val sy = horizonY + ((effectiveCamY - wy) / z) * focal
            outRow[xIdx] = Offset(sx, sy)
        }
    }

    // Draw back-to-front so closer mountain ridges cleanly occlude distant peaks & sun
    for (zIdx in (TERRAIN_Z_SLICES - 2) downTo 0) {
        val farRow = projectedRows[zIdx + 1]
        val nearRow = projectedRows[zIdx]
        val depthNorm = 1f - (zIdx.toFloat() / (TERRAIN_Z_SLICES - 1))
        val wireAlpha = (0.18f + depthNorm * 0.82f).coerceIn(0.18f, 1f)
        val wireStroke = (0.75f + depthNorm * 1.15f).dp.toPx()

        // Fill solid dark mountain quads on left & right canyon flanks (skip flat road center)
        for (xIdx in 0 until TERRAIN_X_COLS - 1) {
            val h0 = terrainRows[zIdx][xIdx]
            val h1 = terrainRows[zIdx][xIdx + 1]
            val h2 = terrainRows[zIdx + 1][xIdx]
            val h3 = terrainRows[zIdx + 1][xIdx + 1]
            if (h0 > 0.02f || h1 > 0.02f || h2 > 0.02f || h3 > 0.02f) {
                val quad = Path().apply {
                    moveTo(farRow[xIdx].x, farRow[xIdx].y)
                    lineTo(farRow[xIdx + 1].x, farRow[xIdx + 1].y)
                    lineTo(nearRow[xIdx + 1].x, nearRow[xIdx + 1].y)
                    lineTo(nearRow[xIdx].x, nearRow[xIdx].y)
                    close()
                }
                drawPath(quad, color = palette.terrainFill)
                // Longitudinal wireframe depth edge
                drawLine(
                    color = palette.terrainWire.copy(alpha = wireAlpha * 0.55f),
                    start = farRow[xIdx],
                    end = nearRow[xIdx],
                    strokeWidth = wireStroke * 0.78f
                )
            }
        }

        // Crisp glowing transverse wireframe elevation ridge across this depth slice
        val ridgePath = Path()
        var started = false
        for (xIdx in 0 until TERRAIN_X_COLS) {
            val pt = nearRow[xIdx]
            if (!started) {
                ridgePath.moveTo(pt.x, pt.y)
                started = true
            } else {
                ridgePath.lineTo(pt.x, pt.y)
            }
        }
        drawPath(
            path = ridgePath,
            color = palette.terrainWire.copy(alpha = wireAlpha),
            style = Stroke(width = wireStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    // 6. Subtle CRT Micro-Scanline Glass Finish
    val scanStep = 4.dp.toPx()
    var sy = 0f
    while (sy < h) {
        drawLine(
            color = Color.Black.copy(alpha = 0.13f),
            start = Offset(0f, sy),
            end = Offset(w, sy),
            strokeWidth = 1f
        )
        sy += scanStep
    }
}
