package com.example.orng.ui.studio
import androidx.compose.ui.text.style.TextOverflow

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.SpatialAudio
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.audio.AudioAnalysisBus
import com.example.orng.audio.BounzeProAudioProcessorsEngine
import com.example.orng.audio.DolbyResonanceProfile
import com.example.orng.audio.OversamplingDitherMode
import com.example.orng.audio.TapeIpsSpeed
import com.example.orng.audio.TubeTopologyMode
import com.example.ui.theme.LocalOrngTokens
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

/**
 * Flagship Multi-Stage Audiophile Processor Rack inside the EQ -> Effects tab:
 * Dolby Resonance Acoustic Field, 3D Binaural HRTF Spatializer, Class-A Tube Harmonic Exciter,
 * Analog Tape Saturation, Sub-Harmonic Bass Synth, True-Peak Mastering Limiter, Bauer Crossfeed
 * & 32-Bit Oversampling/TPDF Dither controls with live high-contrast acoustic curve visualizer.
 */
@Composable
fun BounzeProAudioProcessorsStudioPanel(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val tokens = LocalOrngTokens.current
    val state by BounzeProAudioProcessorsEngine.state.collectAsState()
    val telemetry by AudioAnalysisBus.telemetry.collectAsState()

    LaunchedEffect(Unit) {
        BounzeProAudioProcessorsEngine.hydrate(context)
    }

    val liveTraceAccent = if (tokens.palette.accent.luminance() < 0.35f) {
        Color(0xFF38BDF8)
    } else {
        tokens.palette.accent
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        // 1. DOLBY RESONANCE & LIVE ACOUSTIC RESPONSE CARD
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(tokens.palette.surface)
                .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(20.dp))
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokens.palette.accent)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SpatialAudio,
                            contentDescription = null,
                            tint = tokens.palette.onAccent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "DOLBY RESONANCE & SPATIAL SUITE",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = tokens.palette.ink
                        )
                        Text(
                            text = state.dolbyResonanceProfile.tagline,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.palette.inkMuted
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (state.dolbyResonanceProfile != DolbyResonanceProfile.OFF) Color(0xFF10B981) else tokens.palette.surface2)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (state.dolbyResonanceProfile != DolbyResonanceProfile.OFF) "ACTIVE" else "BYPASS",
                        color = if (state.dolbyResonanceProfile != DolbyResonanceProfile.OFF) Color(0xFF061611) else tokens.palette.inkMuted,
                        fontFamily = tokens.monoFont,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            // High-Contrast Live Harmonic & Spatial Acoustic Curve Scope (always dark OLED screen with bright cyan/accent curve!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0A0D16))
                    .border(1.2.dp, Color(0xFF283147), RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxWidth().height(66.dp)) {
                    val w = size.width
                    val h = size.height
                    val midY = h * 0.54f
                    // Precision studio graticule
                    for (i in 1..3) {
                        val gy = h * (i / 4f)
                        drawLine(Color(0xFF1F293D), Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
                    }
                    // Harmonic contour response path
                    val path = Path()
                    val fillPath = Path()
                    val steps = 48
                    val depth = if (state.dolbyResonanceProfile == DolbyResonanceProfile.OFF) 0.08f else state.dolbyResonanceDepth
                    val air = state.dolbyAirHarmonics
                    val sub = if (state.subHarmonicSynthEnabled) state.subHarmonicIntensity else 0f
                    val tube = if (state.tubeExciterEnabled) state.tubeDrive else 0f
                    val pulse = telemetry.overallEnergy.coerceIn(0.05f, 1f)

                    for (i in 0..steps) {
                        val t = i.toFloat() / steps.toFloat()
                        val x = t * w
                        val lowBump = sin((t * 3.1f).coerceAtMost(PI.toFloat())) * (sub * 0.34f + depth * 0.16f)
                        val midWarmth = sin((t * PI * 1.4).toFloat()) * (tube * 0.24f)
                        val airLift = (t * t) * (air * 0.36f)
                        val liveRipple = sin((t * 14f + pulse * 6f).toDouble()).toFloat() * (pulse * 0.10f)
                        val y = (midY - (lowBump + midWarmth + airLift + liveRipple) * h).coerceIn(6f, h - 6f)
                        if (i == 0) {
                            path.moveTo(x, y)
                            fillPath.moveTo(x, h)
                            fillPath.lineTo(x, y)
                        } else {
                            path.lineTo(x, y)
                            fillPath.lineTo(x, y)
                        }
                    }
                    fillPath.lineTo(w, h)
                    fillPath.close()

                    drawPath(
                        fillPath,
                        brush = Brush.verticalGradient(listOf(liveTraceAccent.copy(alpha = 0.28f), Color.Transparent))
                    )
                    drawPath(
                        path,
                        color = liveTraceAccent,
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                Row(
                    modifier = Modifier.align(Alignment.BottomEnd),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = state.oversamplingMode.label,
                        color = Color(0xFF94A3B8),
                        fontFamily = tokens.monoFont,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (state.deviceSpatializerAvailable) "HW SPATIALIZER READY" else "DSP BINAURAL ENGINE",
                        color = Color(0xFF38BDF8),
                        fontFamily = tokens.monoFont,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            // Profile selector row
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                DolbyResonanceProfile.values().forEach { prof ->
                    val selected = state.dolbyResonanceProfile == prof
                    val bg by animateColorAsState(
                        if (selected) tokens.palette.accent else tokens.palette.surface2,
                        label = "dolby_prof_bg"
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(bg)
                            .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                BounzeProAudioProcessorsEngine.update(context) { it.copy(dolbyResonanceProfile = prof) }
                            }
                            .padding(horizontal = 11.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = prof.label,
                            color = if (selected) tokens.palette.onAccent else tokens.palette.ink,
                            fontFamily = tokens.bodyFont,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (state.dolbyResonanceProfile != DolbyResonanceProfile.OFF) {
                ProcessorSliderRow(
                    label = "Resonance Depth",
                    valueText = "${(state.dolbyResonanceDepth * 100).toInt()}%",
                    value = state.dolbyResonanceDepth,
                    onValueChange = { v -> BounzeProAudioProcessorsEngine.update(context) { it.copy(dolbyResonanceDepth = v) } }
                )
                ProcessorSliderRow(
                    label = "Air & Overhead Harmonics",
                    valueText = "${(state.dolbyAirHarmonics * 100).toInt()}%",
                    value = state.dolbyAirHarmonics,
                    onValueChange = { v -> BounzeProAudioProcessorsEngine.update(context) { it.copy(dolbyAirHarmonics = v) } }
                )
            }
        }

        // 2. BINAURAL 3D SPATIALIZER & BAUER CROSSFEED
        ProcessorModuleCard(
            title = "3D Binaural HRTF & Headphone Stage",
            subtitle = if (state.deviceHeadTrackerAvailable) "Dynamic Head Tracking + Virtual Stage Width" else "Psychoacoustic stereo field & crossfeed relief",
            checked = state.spatializerHrtfEnabled,
            onCheckedChange = { on -> BounzeProAudioProcessorsEngine.update(context) { it.copy(spatializerHrtfEnabled = on) } }
        ) {
            ProcessorSliderRow(
                label = "Soundstage Width",
                valueText = "${(state.spatialStageWidth * 100).toInt()}%",
                value = state.spatialStageWidth,
                onValueChange = { v -> BounzeProAudioProcessorsEngine.update(context) { it.copy(spatialStageWidth = v) } }
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Bauer Headphone Crossfeed", color = tokens.palette.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("Blends L/R speaker angle to prevent ear fatigue", color = tokens.palette.inkMuted, fontSize = 11.sp)
                }
                Switch(
                    checked = state.bauerCrossfeedEnabled,
                    onCheckedChange = { on -> BounzeProAudioProcessorsEngine.update(context) { it.copy(bauerCrossfeedEnabled = on) } }
                )
            }
            if (state.bauerCrossfeedEnabled) {
                ProcessorSliderRow(
                    label = "Crossfeed Blend",
                    valueText = "${(state.bauerCrossfeedLevel * 100).toInt()}%",
                    value = state.bauerCrossfeedLevel,
                    onValueChange = { v -> BounzeProAudioProcessorsEngine.update(context) { it.copy(bauerCrossfeedLevel = v) } }
                )
            }
        }

        // 3. CLASS-A VACUUM TUBE HARMONIC EXCITER
        ProcessorModuleCard(
            title = "Class-A Vacuum Tube Exciter",
            subtitle = "Even-order analog harmonic warmth & vocal bloom",
            checked = state.tubeExciterEnabled,
            onCheckedChange = { on -> BounzeProAudioProcessorsEngine.update(context) { it.copy(tubeExciterEnabled = on) } }
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                TubeTopologyMode.values().forEach { topo ->
                    val sel = state.tubeTopology == topo
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) tokens.palette.accent else tokens.palette.surface2)
                            .border(1.2.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                BounzeProAudioProcessorsEngine.update(context) { it.copy(tubeTopology = topo) }
                            }
                            .padding(vertical = 7.dp, horizontal = 4.dp)
                    ) {
                        Text(
                            text = topo.label,
                            color = if (sel) tokens.palette.onAccent else tokens.palette.ink,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            ProcessorSliderRow(
                label = "Harmonic Saturation Drive",
                valueText = "${(state.tubeDrive * 100).toInt()}%",
                value = state.tubeDrive,
                onValueChange = { v -> BounzeProAudioProcessorsEngine.update(context) { it.copy(tubeDrive = v) } }
            )
        }

        // 4. ANALOG REEL TAPE SATURATION
        ProcessorModuleCard(
            title = "Analog Master Tape Saturation",
            subtitle = "Soft magnetic peak rounding & low-end head bump",
            checked = state.tapeSaturationEnabled,
            onCheckedChange = { on -> BounzeProAudioProcessorsEngine.update(context) { it.copy(tapeSaturationEnabled = on) } }
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                TapeIpsSpeed.values().forEach { ips ->
                    val sel = state.tapeIps == ips
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) tokens.palette.accent else tokens.palette.surface2)
                            .border(1.2.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                BounzeProAudioProcessorsEngine.update(context) { it.copy(tapeIps = ips) }
                            }
                            .padding(vertical = 7.dp)
                    ) {
                        Text(
                            text = ips.label,
                            color = if (sel) tokens.palette.onAccent else tokens.palette.ink,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            ProcessorSliderRow(
                label = "Magnetic Flux Saturation",
                valueText = "${(state.tapeDrive * 100).toInt()}%",
                value = state.tapeDrive,
                onValueChange = { v -> BounzeProAudioProcessorsEngine.update(context) { it.copy(tapeDrive = v) } }
            )
        }

        // 5. SUB-HARMONIC BASS SYNTHESIZER
        ProcessorModuleCard(
            title = "Sub-Harmonic Bass Synthesizer",
            subtitle = "Generates clean psychoacoustic sub-octave extension",
            checked = state.subHarmonicSynthEnabled,
            onCheckedChange = { on -> BounzeProAudioProcessorsEngine.update(context) { it.copy(subHarmonicSynthEnabled = on) } }
        ) {
            ProcessorSliderRow(
                label = "Sub-Octave Intensity",
                valueText = "${(state.subHarmonicIntensity * 100).toInt()}%",
                value = state.subHarmonicIntensity,
                onValueChange = { v -> BounzeProAudioProcessorsEngine.update(context) { it.copy(subHarmonicIntensity = v) } }
            )
            ProcessorSliderRow(
                label = "Center Frequency",
                valueText = "${state.subHarmonicFreqHz} Hz",
                value = ((state.subHarmonicFreqHz - 35f) / 45f).coerceIn(0f, 1f),
                onValueChange = { v ->
                    val hz = (35 + (v * 45f).toInt()).coerceIn(35, 80)
                    BounzeProAudioProcessorsEngine.update(context) { it.copy(subHarmonicFreqHz = hz) }
                }
            )
        }

        // 6. MASTERING TRUE-PEAK LIMITER & HI-RES OVERSAMPLING
        ProcessorModuleCard(
            title = "True-Peak Mastering Limiter & Dither",
            subtitle = "Zero digital clipping headroom protection + Hi-Res filter",
            checked = state.masteringLimiterEnabled,
            onCheckedChange = { on -> BounzeProAudioProcessorsEngine.update(context) { it.copy(masteringLimiterEnabled = on) } }
        ) {
            ProcessorSliderRow(
                label = "Output Ceiling",
                valueText = String.format(Locale.US, "%.1f dBTP", state.limiterCeilingDb),
                value = ((state.limiterCeilingDb + 6f) / 5.9f).coerceIn(0f, 1f),
                onValueChange = { v ->
                    val db = (-6f + v * 5.9f).coerceIn(-6f, -0.1f)
                    BounzeProAudioProcessorsEngine.update(context) { it.copy(limiterCeilingDb = db) }
                }
            )
            Text(
                text = "DAC Oversampling & Dither",
                color = tokens.palette.inkMuted,
                fontFamily = tokens.monoFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                OversamplingDitherMode.values().forEach { mode ->
                    val sel = state.oversamplingMode == mode
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) tokens.palette.accent else tokens.palette.surface2)
                            .border(1.2.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                BounzeProAudioProcessorsEngine.update(context) { it.copy(oversamplingMode = mode) }
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = mode.label,
                            color = if (sel) tokens.palette.onAccent else tokens.palette.ink,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProcessorModuleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    content: @Composable () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(tokens.palette.surface)
            .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = tokens.palette.ink
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.palette.inkMuted
                )
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
        if (checked) {
            content()
        }
    }
}

@Composable
private fun ProcessorSliderRow(
    label: String,
    valueText: String,
    value: Float,
    onValueChange: (Float) -> Unit
) {
    val tokens = LocalOrngTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = tokens.palette.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(valueText, color = tokens.palette.accent, fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black)
        }
        Slider(
            value = value.coerceIn(0f, 1f),
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(
                thumbColor = tokens.palette.accent,
                activeTrackColor = tokens.palette.accent,
                inactiveTrackColor = tokens.palette.surface2
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
