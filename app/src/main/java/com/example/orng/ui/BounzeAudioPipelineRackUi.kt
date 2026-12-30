package com.example.orng.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.audio.BounzeStudioMasteringEngine
import com.example.orng.audio.StudioMasteringPreset
import com.example.ui.theme.LocalOrngTokens
import com.example.orng.data.TrackEntity
import java.util.Locale

@Composable
fun BounzeAudioPipelineRackPanel(
    track: TrackEntity?,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    LaunchedEffect(Unit) { BounzeStudioMasteringEngine.init(context) }

    val cfg by BounzeStudioMasteringEngine.config.collectAsState()
    val outLabel = rememberAudioOutputDeviceLabel()

    val srcCodec = track?.codec?.uppercase(Locale.US)?.ifBlank { "STREAM" } ?: "PCM"
    val srcKhz = String.format(Locale.US, "%.1fk", (track?.sampleRateHz?.takeIf { it > 0 } ?: 48000) / 1000f)

    Box(modifier = modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 3.dp, y = 3.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(tokens.shadowColor)
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(tokens.palette.surface)
                .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
                .padding(14.dp)
        ) {
            // 1. Header + Bit-Perfect Direct Bypass Switch
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFCCFF00))
                            .border(1.6.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                    ) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = Color(0xFF111114), modifier = Modifier.size(19.dp))
                    }
                    Column {
                        Text(
                            text = "STUDIO AUDIO PIPELINE",
                            color = tokens.palette.ink,
                            fontFamily = tokens.displayFont,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (cfg.bitPerfectBypass) "PURE BIT-PERFECT BYPASS" else "64-BIT FLOAT | ${cfg.activeStageCount()} ACTIVE STAGES",
                            color = tokens.palette.inkMuted,
                            fontFamily = tokens.monoFont,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (cfg.bitPerfectBypass) Color(0xFF7CD4FF) else tokens.palette.surface2)
                        .border(1.8.dp, tokens.palette.borderColor, CircleShape)
                        .clickable {
                            BounzeStudioMasteringEngine.update(context) {
                                it.copy(
                                    activePresetId = if (!it.bitPerfectBypass) StudioMasteringPreset.BIT_PERFECT.id else "custom",
                                    bitPerfectBypass = !it.bitPerfectBypass
                                )
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = if (cfg.bitPerfectBypass) Color(0xFF111114) else tokens.palette.inkMuted, modifier = Modifier.size(13.dp))
                    Text(
                        text = if (cfg.bitPerfectBypass) "BIT-PERFECT ON" else "DIRECT",
                        color = if (cfg.bitPerfectBypass) Color(0xFF111114) else tokens.palette.ink,
                        fontFamily = tokens.monoFont,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            // 2. Live 4-Node Signal Flow Strip (Source -> 64-Bit DSP -> Mastering -> Output DAC)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF11131A))
                    .border(1.8.dp, Color(0xFF111114), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                PipelineStageNode(top = srcCodec, bot = srcKhz, accent = Color(0xFF7CD4FF), modifier = Modifier.weight(1f))
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Color(0xFF64748B), modifier = Modifier.size(14.dp))
                PipelineStageNode(
                    top = if (cfg.bitPerfectBypass) "BYPASS" else "64-BIT",
                    bot = if (cfg.bitPerfectBypass) "UNITY" else "MASTER",
                    accent = Color(0xFFCCFF00),
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Color(0xFF64748B), modifier = Modifier.size(14.dp))
                PipelineStageNode(
                    top = BounzeStudioMasteringEngine.liveOutputEncodingLabel.substringBefore(" "),
                    bot = if (BounzeStudioMasteringEngine.liveOutputEncodingLabel.contains("Float")) "FLOAT" else "TPDF",
                    accent = Color(0xFFFF9DE2),
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Color(0xFF64748B), modifier = Modifier.size(14.dp))
                PipelineStageNode(top = "DAC OUT", bot = outLabel.take(9).uppercase(Locale.US), accent = Color(0xFFFFE66D), modifier = Modifier.weight(1.1f))
            }

            // 3. 6 One-Tap Studio Mastering Presets
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                StudioMasteringPreset.entries.forEach { preset ->
                    val sel = cfg.activePresetId == preset.id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) Color(0xFFCCFF00) else tokens.palette.surface2)
                            .border(if (sel) 2.dp else 1.4.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                            .clickable { BounzeStudioMasteringEngine.applyPreset(context, preset) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = preset.label,
                            color = if (sel) Color(0xFF111114) else tokens.palette.ink,
                            fontFamily = tokens.monoFont,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            // 4. 7 Precision Real-Time Mastering Sliders (disabled visually in Bit-Perfect mode)
            if (!cfg.bitPerfectBypass) {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.fillMaxWidth()) {
                    MasteringProcessorSlider(
                        label = "SUB-BASS HARMONIC EXCITER",
                        hint = "38-95 Hz",
                        value = cfg.subBassExciter,
                        accent = Color(0xFFCCFF00),
                        onChange = { v -> BounzeStudioMasteringEngine.update(context) { it.copy(activePresetId = "custom", subBassExciter = v) } }
                    )
                    MasteringProcessorSlider(
                        label = "CLASS-A TUBE & TAPE WARMTH",
                        hint = "Triode",
                        value = cfg.tubeWarmth,
                        accent = Color(0xFFFFE66D),
                        onChange = { v -> BounzeStudioMasteringEngine.update(context) { it.copy(activePresetId = "custom", tubeWarmth = v) } }
                    )
                    MasteringProcessorSlider(
                        label = "CRYSTAL AIR & SHEEN",
                        hint = "10.5 kHz+",
                        value = cfg.crystalAir,
                        accent = Color(0xFF7CD4FF),
                        onChange = { v -> BounzeStudioMasteringEngine.update(context) { it.copy(activePresetId = "custom", crystalAir = v) } }
                    )
                    MasteringProcessorSlider(
                        label = "3-BAND MULTIBAND CLARITY",
                        hint = "Studio Glue",
                        value = cfg.multibandClarity,
                        accent = Color(0xFFFF9DE2),
                        onChange = { v -> BounzeStudioMasteringEngine.update(context) { it.copy(activePresetId = "custom", multibandClarity = v) } }
                    )
                    MasteringProcessorSlider(
                        label = "VOCAL CENTER FOCUS",
                        hint = "Mid-Side",
                        value = cfg.vocalFocus,
                        accent = Color(0xFFCCFF00),
                        onChange = { v -> BounzeStudioMasteringEngine.update(context) { it.copy(activePresetId = "custom", vocalFocus = v) } }
                    )
                    MasteringProcessorSlider(
                        label = "BS2B HEADPHONE CROSSFEED",
                        hint = "700 Hz",
                        value = cfg.crossfeedBs2b,
                        accent = Color(0xFF7CD4FF),
                        onChange = { v -> BounzeStudioMasteringEngine.update(context) { it.copy(activePresetId = "custom", crossfeedBs2b = v) } }
                    )
                    MasteringProcessorSlider(
                        label = "HAAS ACOUSTIC SOUNDSTAGE",
                        hint = "3D Depth",
                        value = cfg.soundstageHaas,
                        accent = Color(0xFFFF9DE2),
                        onChange = { v -> BounzeStudioMasteringEngine.update(context) { it.copy(activePresetId = "custom", soundstageHaas = v) } }
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(tokens.palette.surface2)
                        .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(11.dp))
                        .padding(10.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFF7CD4FF), modifier = Modifier.size(18.dp))
                    Text(
                        text = "All EQ, coloration & mastering processors are cleanly bypassed for bit-transparent DAC playback.",
                        color = tokens.palette.ink,
                        fontSize = 11.5.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun PipelineStageNode(
    top: String,
    bot: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(Color(0xFF1C202B))
            .padding(horizontal = 4.dp, vertical = 4.dp)
    ) {
        Text(top, color = accent, fontFamily = tokens.monoFont, fontSize = 8.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
        Text(bot, color = Color.White, fontFamily = tokens.monoFont, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
    }
}

@Composable
private fun MasteringProcessorSlider(
    label: String,
    hint: String,
    value: Float,
    accent: Color,
    onChange: (Float) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val v = value.coerceIn(0f, 1f)
    var wPx by remember { mutableFloatStateOf(1f) }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(label, color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black)
                Text(hint, color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 8.sp)
            }
            Text(
                text = "${(v * 100).toInt()}%",
                color = tokens.palette.ink,
                fontFamily = tokens.monoFont,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.clickable { onChange(0f) }
            )
        }
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp)
                .onSizeChanged { wPx = it.width.coerceAtLeast(1).toFloat() }
                .pointerInput(Unit) {
                    detectTapGestures { off -> onChange((off.x / wPx).coerceIn(0f, 1f)) }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { ch, _ ->
                        ch.consume()
                        onChange((ch.position.x / wPx).coerceIn(0f, 1f))
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .clip(CircleShape)
                    .background(tokens.palette.surface2)
                    .border(1.5.dp, tokens.palette.borderColor, CircleShape)
            )
            if (v > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(v.coerceAtLeast(0.03f))
                        .height(9.dp)
                        .clip(CircleShape)
                        .background(accent)
                        .border(1.5.dp, Color(0xFF111114), CircleShape)
                )
            }
        }
    }
}
