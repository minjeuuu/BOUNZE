package com.example.orng.ui.studio

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Path
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.orng.data.TrackEntity
import com.example.ui.theme.LocalOrngTokens
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Tactile 270-Degree Rotary Karaoke Vocal Attenuation & Key-Transpose Dial.
 * Drives BOUNZE!'s 2048-pt STFT Vocal Remover with smooth rotary touch gestures,
 * haptic notch detents, live dB vocal reduction readout, and 1-tap studio snaps.
 */
@Composable
fun BounzeRotaryKaraokeDialCard(
    vocalRemovalStrength: Float, // 0f = Original Vocals, 1f = Full Instrumental
    pitchSemitones: Float,       // -6f..+6f
    onStrengthChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    var lastSnapStep by remember { mutableFloatStateOf((vocalRemovalStrength * 20f).roundToInt().toFloat()) }

    val dbAttenuation = -(vocalRemovalStrength.coerceIn(0f, 1f) * 36f)
    val vocalStatusLabel = when {
        vocalRemovalStrength < 0.08f -> "Original Mix"
        vocalRemovalStrength < 0.45f -> "Guide Vocal"
        vocalRemovalStrength < 0.80f -> "Duet Balance"
        else -> "Instrumental"
    }
    val uvrInf = rememberInfiniteTransition(label = "uvr_stem_motion")
    val uvrPhase by uvrInf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "uvr_phase",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF131620))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
            .padding(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("UVR Vocal Separator", color = Color(0xFFFF9DE2), fontFamily = tokens.bodyFont, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                Text(vocalStatusLabel, color = Color(0xFFFAF9F6), fontFamily = tokens.displayFont, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFFCCFF00))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text(
                    text = String.format(Locale.US, "%.1f dB", dbAttenuation),
                    color = Color(0xFF111114),
                    fontFamily = tokens.monoFont,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }

        // Live Moving UVR Dual-Stem Separation Visualizer (Vocal Envelope vs Instrumental Bed)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF0A0D14))
                .padding(horizontal = 6.dp, vertical = 6.dp),
        ) {
            val midY = size.height * 0.5f
            val vocalGain = (1f - vocalRemovalStrength.coerceIn(0f, 1f)).coerceAtLeast(0.08f)
            val instGain = (0.45f + vocalRemovalStrength.coerceIn(0f, 1f) * 0.55f)
            val steps = 48
            val instPath = Path()
            val vocalPath = Path()
            for (i in 0..steps) {
                val frac = i / steps.toFloat()
                val x = frac * size.width
                val env = sin(frac * PI).toFloat()
                val yInst = midY + sin(frac * 10f + uvrPhase) * (size.height * 0.34f * instGain * env)
                val yVoc = midY + cos(frac * 14f - uvrPhase * 1.35f) * (size.height * 0.34f * vocalGain * env)
                if (i == 0) {
                    instPath.moveTo(x, yInst)
                    vocalPath.moveTo(x, yVoc)
                } else {
                    instPath.lineTo(x, yInst)
                    vocalPath.lineTo(x, yVoc)
                }
            }
            drawPath(instPath, color = Color(0xFFCCFF00).copy(alpha = 0.85f), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
            drawPath(vocalPath, color = Color(0xFFFF6BB5).copy(alpha = 0.30f + vocalGain * 0.65f), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
        }

        // Interactive 270-Degree Machined Rotary Knob
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(188.dp)
                .pointerInput(vocalRemovalStrength) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val angleDeg = Math.toDegrees(atan2((change.position.y - cy).toDouble(), (change.position.x - cx).toDouble())).toFloat()
                        // Map 135 deg (bottom-left) clockwise through 405 deg (bottom-right) -> 0..1
                        val norm = ((angleDeg - 135f + 720f) % 360f)
                        if (norm <= 275f) {
                            val nextVal = (norm / 270f).coerceIn(0f, 1f)
                            val step = (nextVal * 20f).roundToInt().toFloat()
                            if (step != lastSnapStep) {
                                lastSnapStep = step
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                            onStrengthChange(nextVal)
                        }
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension * 0.44f

                // Outer tick ring (270 degrees: 135 deg -> 405 deg)
                for (i in 0..24) {
                    val deg = 135.0 + (i / 24.0) * 270.0
                    val rad = deg * PI / 180.0
                    val lit = (i / 24f) <= vocalRemovalStrength
                    val p1 = Offset(c.x + (r * 0.98f * cos(rad)).toFloat(), c.y + (r * 0.98f * sin(rad)).toFloat())
                    val p2 = Offset(c.x + (r * 1.10f * cos(rad)).toFloat(), c.y + (r * 1.10f * sin(rad)).toFloat())
                    drawLine(
                        color = if (lit) Color(0xFFCCFF00) else Color(0xFF333B52),
                        start = p1,
                        end = p2,
                        strokeWidth = if (i % 6 == 0) 3.4f else 1.8f,
                        cap = StrokeCap.Round,
                    )
                }

                // Track arc + Active neon arc
                drawArc(
                    color = Color(0xFF23283A),
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset(c.x - r * 0.86f, c.y - r * 0.86f),
                    size = Size(r * 1.72f, r * 1.72f),
                    style = Stroke(width = 10f, cap = StrokeCap.Round),
                )
                drawArc(
                    brush = Brush.sweepGradient(listOf(Color(0xFF7CD4FF), Color(0xFFCCFF00), Color(0xFFFF48B0)), center = c),
                    startAngle = 135f,
                    sweepAngle = 270f * vocalRemovalStrength.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = Offset(c.x - r * 0.86f, c.y - r * 0.86f),
                    size = Size(r * 1.72f, r * 1.72f),
                    style = Stroke(width = 10f, cap = StrokeCap.Round),
                )

                // Machined Knurled Aluminum Dial Cap
                drawCircle(Color(0xFF0A0B0F), r * 0.68f, c + Offset(3f, 4f))
                drawCircle(
                    brush = Brush.linearGradient(listOf(Color(0xFF394156), Color(0xFF1A1E2B), Color(0xFF10131C))),
                    radius = r * 0.66f,
                    center = c,
                )
                drawCircle(Color(0xFF64748B), r * 0.66f, c, style = Stroke(2.2f))

                // Glowing Indicator Needle Dot
                val indRad = (135.0 + vocalRemovalStrength.coerceIn(0f, 1f) * 270.0) * PI / 180.0
                val dotPos = Offset(c.x + (r * 0.46f * cos(indRad)).toFloat(), c.y + (r * 0.46f * sin(indRad)).toFloat())
                drawCircle(Color(0xFFCCFF00), 6.5f, dotPos)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = if (vocalRemovalStrength > 0.5f) Icons.Rounded.MicOff else Icons.Rounded.RecordVoiceOver,
                    contentDescription = null,
                    tint = Color(0xFFCCFF00),
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = "${(vocalRemovalStrength * 100f).roundToInt()}%",
                    color = Color.White,
                    fontFamily = tokens.monoFont,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                )
            }
        }

        // Preset Snap Row
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("OFF" to 0f, "GUIDE" to 0.40f, "DUET" to 0.72f, "INST" to 0.98f).forEach { (lbl, v) ->
                val active = kotlin.math.abs(vocalRemovalStrength - v) < 0.08f
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) Color(0xFFCCFF00) else Color(0xFF202534))
                        .border(1.6.dp, if (active) Color(0xFF111114) else Color(0xFF3A4158), RoundedCornerShape(8.dp))
                        .clickable { onStrengthChange(v) }
                        .padding(vertical = 7.dp),
                ) {
                    Text(lbl, color = if (active) Color(0xFF111114) else Color(0xFFE2E8F0), fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                }
            }
        }

        // Vocal Key Transpose Bar (-6 to +6 semitones)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF1B2030))
                .border(1.4.dp, Color(0xFF333B52), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp),
        ) {
            Text(
                text = "KEY SHIFT: ${if (pitchSemitones >= 0f) "+${pitchSemitones.roundToInt()}" else "${pitchSemitones.roundToInt()}"} ST",
                color = Color(0xFFFAF9F6),
                fontFamily = tokens.monoFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("-1" to -1f, "0" to 0f, "+1" to 1f).forEach { (lbl, step) ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (step == 0f) Color(0xFF7CD4FF) else Color(0xFF282F44))
                            .clickable {
                                val next = if (step == 0f) 0f else (pitchSemitones + step).coerceIn(-6f, 6f)
                                onPitchChange(next)
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(lbl, color = if (step == 0f) Color(0xFF111114) else Color.White, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}

/**
 * Editorial Song Credits & Liner Notes Sheet (Performed By, Songwriters, Producers, Label,
 * ISRC/Catalog, Audio Specs, and Copyright Colophon).
 */
@Composable
fun BounzeSongCreditsSheetDialog(
    track: TrackEntity,
    writers: List<String> = emptyList(),
    producers: List<String> = emptyList(),
    recordLabel: String = "",
    isrc: String = "",
    releaseDate: String = "",
    onDismiss: () -> Unit,
    onOpenArtist: (String) -> Unit = {},
) {
    val tokens = LocalOrngTokens.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xC8090A0F))
                .clickable(onClick = onDismiss)
                .padding(14.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(tokens.palette.surface)
                    .border(2.6.dp, tokens.palette.borderColor, RoundedCornerShape(22.dp))
                    .clickable(enabled = false, onClick = {})
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("SONG CREDITS & LINER NOTES", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                        Text(track.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 18.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(tokens.palette.surface2)
                            .border(1.8.dp, tokens.palette.borderColor, CircleShape)
                            .clickable(onClick = onDismiss),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.palette.ink, modifier = Modifier.size(18.dp))
                    }
                }

                CreditRowBlock("PERFORMED BY", listOf(track.artist), onTapPerson = onOpenArtist)
                CreditRowBlock("ALBUM / RELEASE", listOf(track.album.ifBlank { "Single" }))
                if (writers.isNotEmpty()) CreditRowBlock("WRITTEN & COMPOSED BY", writers, onTapPerson = onOpenArtist)
                if (producers.isNotEmpty()) CreditRowBlock("PRODUCED & ENGINEERED BY", producers, onTapPerson = onOpenArtist)
                CreditRowBlock(
                    "AUDIO MASTERING SPEC",
                    listOf("${track.codec.ifBlank { "PCM" }.uppercase(Locale.US)} | ${track.bitDepth}-bit | ${track.sampleRateHz / 1000f} kHz | ${track.bitrateKbps} kbps | ${track.bpm} BPM"),
                )
                if (recordLabel.isNotBlank() || releaseDate.isNotBlank() || isrc.isNotBlank()) {
                    val meta = listOfNotNull(
                        recordLabel.takeIf { it.isNotBlank() }?.let { "Label: $it" },
                        releaseDate.takeIf { it.isNotBlank() }?.let { "Released: $it" },
                        isrc.takeIf { it.isNotBlank() }?.let { "ISRC: $it" },
                    )
                    CreditRowBlock("RELEASE COLOPHON", meta)
                }
            }
        }
    }
}

@Composable
private fun CreditRowBlock(
    heading: String,
    items: List<String>,
    onTapPerson: ((String) -> Unit)? = null,
) {
    val tokens = LocalOrngTokens.current
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.palette.surface2)
            .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
            .padding(12.dp),
    ) {
        Text(heading, color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black)
        items.forEach { name ->
            Text(
                text = name,
                color = tokens.palette.ink,
                fontFamily = tokens.displayFont,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                modifier = if (onTapPerson != null) Modifier.clickable { onTapPerson(name) } else Modifier,
            )
        }
    }
}
