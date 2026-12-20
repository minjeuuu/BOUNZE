package com.example.orng.ui
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBarsPadding

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.orng.audio.BounzeAudiophileEngine
import com.example.orng.audio.BounzeStudioMasteringEngine
import com.example.orng.audio.LiveAudioSignalPath
import java.util.Locale
import coil.compose.AsyncImage
import com.example.ui.theme.LocalOrngTokens
import com.example.orng.data.TrackEntity
import com.example.orng.audio.AudioTelemetry
import com.example.orng.data.RepeatModeState
import com.example.orng.PlaybackUiState
import com.example.orng.data.OrngSettingsState

data class ActiveAudioOutputDevice(
    val phoneName: String,
    val activeExternalName: String?,
    val routeKind: String, // "PHONE", "BLUETOOTH", "USB", "WIRED"
    val bluetoothCodec: String
)

@Composable
fun rememberActiveAudioOutputDevice(): ActiveAudioOutputDevice {
    val context = LocalContext.current
    return remember(context) {
        val phoneLabel = "${Build.MODEL.take(20)}'s Phone"
        runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val devices = am?.getDevices(AudioManager.GET_DEVICES_OUTPUTS).orEmpty()
            val usb = devices.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_USB_HEADSET || it.type == AudioDeviceInfo.TYPE_USB_DEVICE
            }
            val bt = devices.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    (Build.VERSION.SDK_INT >= 31 && it.type == AudioDeviceInfo.TYPE_BLE_HEADSET)
            }
            val wired = devices.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES || it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET
            }
            when {
                usb != null -> ActiveAudioOutputDevice(phoneLabel, usb.productName?.toString()?.ifBlank { "USB Hi-Res DAC" } ?: "USB Hi-Res DAC", "USB", "Direct PCM")
                bt != null -> ActiveAudioOutputDevice(phoneLabel, bt.productName?.toString()?.ifBlank { "Bluetooth Audio" } ?: "Bluetooth Audio", "BLUETOOTH", "A2DP / AAC")
                wired != null -> ActiveAudioOutputDevice(phoneLabel, "Wired Headphones", "WIRED", "Direct Analog")
                else -> ActiveAudioOutputDevice(phoneLabel, null, "PHONE", "Internal Speaker")
            }
        }.getOrDefault(ActiveAudioOutputDevice(phoneLabel, null, "PHONE", "Internal Speaker"))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BounzeAudioOutputSheet(
    track: TrackEntity?,
    volume: Float,
    onVolumeChange: (Float) -> Unit,
    onOpenCast: () -> Unit,
    onOpenListenTogether: () -> Unit,
    onOpenAudioPipeline: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val outDev = rememberActiveAudioOutputDevice()
    val masterCfg by BounzeStudioMasteringEngine.config.collectAsState()
    val spatialOn = !masterCfg.bitPerfectBypass && masterCfg.soundstageHaas > 0.25f

    val pcmBits = if (BounzeStudioMasteringEngine.liveOutputEncodingLabel.contains("32")) "32-bit Float" else "16-bit PCM"
    val srKhz = "${(BounzeStudioMasteringEngine.liveSampleRateHz.takeIf { it > 0 } ?: 48000) / 1000} kHz"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF151821),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(40.dp)
                    .height(4.5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.28f))
            )
        },
        contentWindowInsets = { WindowInsets(0) }
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .padding(bottom = 14.dp)
        ) {
            Text(
                text = "Audio output",
                color = Color.White,
                fontFamily = tokens.displayFont,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            // 1. Phone Speaker Row
            AudioOutputOptionCard(
                icon = Icons.Rounded.Smartphone,
                title = outDev.phoneName,
                subtitle = if (outDev.routeKind == "PHONE") "Playing here" else null,
                selected = outDev.routeKind == "PHONE",
                onClick = onDismiss
            )

            // 2. Active External Output (Bluetooth / USB DAC / Wired)
            if (outDev.activeExternalName != null) {
                AudioOutputOptionCard(
                    icon = when (outDev.routeKind) {
                        "USB" -> Icons.Rounded.Usb
                        else -> Icons.Rounded.Headphones
                    },
                    title = outDev.activeExternalName,
                    subtitle = "Playing here · ${outDev.bluetoothCodec}",
                    selected = true,
                    onClick = onDismiss
                )
            }

            // 3. Cast
            AudioOutputOptionCard(
                icon = Icons.Rounded.Cast,
                title = "Cast",
                subtitle = "Chromecast and BOUNZE TV stages",
                trailingChevron = true,
                onClick = { onDismiss(); onOpenCast() }
            )

            // 4. Listen Together (Jam Party)
            AudioOutputOptionCard(
                icon = Icons.Rounded.Group,
                title = "Listen together",
                subtitle = "Share a code and play the same music, in time",
                trailingChevron = true,
                onClick = { onDismiss(); onOpenListenTogether() }
            )

            // 5. Spatial Audio Live Toggle
            AudioOutputOptionCard(
                icon = Icons.Rounded.SurroundSound,
                title = "Spatial audio",
                subtitle = if (spatialOn) "Active · Haas 3D Soundstage + BS2B Crossfeed" else "Widens stereo tracks for a more immersive feel",
                selected = spatialOn,
                onClick = {
                    BounzeStudioMasteringEngine.update(context) { cur ->
                        if (spatialOn) {
                            cur.copy(activePresetId = "custom", soundstageHaas = 0.0f, crossfeedBs2b = 0.0f)
                        } else {
                            cur.copy(activePresetId = "headphone_stage", bitPerfectBypass = false, soundstageHaas = 0.46f, crossfeedBs2b = 0.36f)
                        }
                    }
                }
            )

            // 6. Sleek Studio Volume Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF1E222E))
                    .border(1.2.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 15.dp)
            ) {
                BounzeNeoBrutalVolumeBar(
                    volume = volume,
                    onVolumeChange = onVolumeChange,
                    accentColor = Color(0xFFB9C6F6),
                    mutedTint = Color(0xFF94A3B8)
                )
            }

            // 7. Audio Pipeline Entry Row
            AudioOutputOptionCard(
                icon = Icons.Rounded.GraphicEq,
                title = "Audio Pipeline",
                subtitle = "$pcmBits · $srKhz · ${masterCfg.activeSummaryLabel()}",
                trailingChevron = true,
                accentBg = Color(0xFFCCFF00),
                onClick = { onDismiss(); onOpenAudioPipeline() }
            )
        }
    }
}

@Composable
private fun AudioOutputOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    selected: Boolean = false,
    trailingChevron: Boolean = false,
    accentBg: Color? = null,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val fill = when {
        accentBg != null -> Color(0xFF222736)
        selected -> Color(0xFF292E3E)
        else -> Color(0xFF1E222E)
    }
    val borderCol = when {
        selected -> Color(0xFFCCFF00).copy(alpha = 0.65f)
        accentBg != null -> Color(0xFF7CD4FF).copy(alpha = 0.45f)
        else -> Color.White.copy(alpha = 0.08f)
    }
    val iconBg = if (selected) Color(0xFFCCFF00) else Color(0xFF2C3142)
    val iconTint = if (selected) Color(0xFF111114) else Color.White

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(fill)
            .border(1.2.dp, borderCol, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(iconBg)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = Color.White, fontFamily = tokens.displayFont, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = Color(0xFF94A3B8), fontFamily = tokens.bodyFont, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = "Active", tint = Color(0xFFCCFF00), modifier = Modifier.size(20.dp))
        } else if (trailingChevron) {
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(20.dp))
        }
    }
}

/**
 * Upgraded Vertical Timeline Audio Pipeline Modal (matching your screenshot cleanly in pure Neo-Brutalism):
 * Circular Fidelity Score Gauge + Live Deduction Row + 4-Node Connected Signal Path Timeline
 * (TRACK INFO -> DECODER -> DSP -> OUTPUT DEVICE) + Done Button.
 */
@Composable
fun BounzeTimelineAudioPipelineDialog(
    track: TrackEntity?,
    signalPath: LiveAudioSignalPath,
    eqActive: Boolean,
    karaokeActive: Boolean,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val masterCfg by BounzeStudioMasteringEngine.config.collectAsState()
    val score = signalPath.fidelityScore.coerceIn(0, 100)
    val deduction = (100 - score).coerceAtLeast(0)
    val codecClean = track?.codec?.uppercase(Locale.US)?.ifBlank { "PCM" } ?: "PCM"
    val srKhz = String.format(Locale.US, "%.0f kHz", (track?.sampleRateHz?.takeIf { it > 0 } ?: 48000) / 1000f)
    val bitsText = if ((track?.bitDepth ?: 0) > 0) "${track?.bitDepth}-bit" else "—"
    val brText = if ((track?.bitrateKbps ?: 0) > 0) "${track?.bitrateKbps} kbps" else "—"
    val chText = when {
        (track?.channels ?: 2) >= 6 -> "5.1 Surround"
        (track?.channels ?: 2) == 1 -> "Mono"
        else -> "Stereo"
    }
    val sourceLabel = when {
        track?.id?.startsWith("yt_") == true -> "YouTube / Hi-Res Stream"
        track?.id?.startsWith("stream_") == true -> "Live Radio Stream"
        else -> "Local Storage"
    }
    val decoderName = when {
        codecClean.contains("FLAC") -> "c2.android.flac.decoder"
        codecClean.contains("OPUS") -> "c2.android.opus.decoder"
        codecClean.contains("AAC") -> "c2.android.aac.decoder"
        codecClean.contains("ATMOS") || codecClean.contains("E-AC-3") -> "c2.dolby.eac3-joc.decoder"
        codecClean.contains("MP3") -> "c2.android.mp3.decoder"
        else -> "c2.android.pcm.decoder"
    }
    val isBt = signalPath.outputTransport.contains("Bluetooth", ignoreCase = true)

    BounzeFullBleedDialog(
        onDismissRequest = onDismiss,
        lightStatusBarIcons = false
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xBA090B10))
                .clickable(onClick = onDismiss)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 18.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = false, onClick = {})
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(Color(0xFF171A24))
                        .border(1.4.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(26.dp))
                ) {
                    // Sleek Centered Header matching 1000018323.jpg
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp)
                    ) {
                        Text("Audio Pipeline", color = Color.White, fontFamily = tokens.displayFont, fontSize = 21.sp, fontWeight = FontWeight.Black)
                        Text("Live signal path, decoder to output", color = Color(0xFF94A3B8), fontFamily = tokens.bodyFont, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.08f)))

                    // Scrollable Body
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                    ) {
                        // 1. Fidelity Score Gauge Card
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFF1F2330))
                                .border(1.2.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
                                .padding(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                // Circular Arc Gauge
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(82.dp)) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val sw = 8.dp.toPx()
                                        val inset = sw / 2f
                                        val arcSz = Size(size.width - sw, size.height - sw)
                                        drawArc(
                                            color = tokens.palette.borderColor.copy(alpha = 0.22f),
                                            startAngle = 135f,
                                            sweepAngle = 270f,
                                            useCenter = false,
                                            topLeft = Offset(inset, inset),
                                            size = arcSz,
                                            style = Stroke(width = sw, cap = StrokeCap.Round)
                                        )
                                        drawArc(
                                            color = Color(signalPath.fidelityTier.accentHex),
                                            startAngle = 135f,
                                            sweepAngle = 270f * (score / 100f),
                                            useCenter = false,
                                            topLeft = Offset(inset, inset),
                                            size = arcSz,
                                            style = Stroke(width = sw, cap = StrokeCap.Round)
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("$score", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 24.sp, fontWeight = FontWeight.Black)
                                        Text("/ 100", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                                    Text("FIDELITY", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                                    Text(signalPath.fidelityTier.label, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 18.sp, fontWeight = FontWeight.Black)
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color(0xFF7CD4FF))
                                            .border(1.4.dp, Color(0xFF111114), CircleShape)
                                            .padding(horizontal = 10.dp, vertical = 3.dp)
                                    ) {
                                        Text(signalPath.outputTransport, color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                                    }
                                }
                            }

                            if (deduction > 0) {
                                HorizontalDivider(color = tokens.palette.borderColor.copy(alpha = 0.2f), thickness = 1.dp)
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (isBt) "Bluetooth re-encodes decoded PCM" else "Android audio mixer resampling active",
                                        color = tokens.palette.inkMuted,
                                        fontSize = 12.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text("-$deduction", color = Color(0xFFFF6B57), fontFamily = tokens.monoFont, fontSize = 13.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }

                        // 2. Vertical 4-Node Connected Timeline (TRACK INFO -> DECODER -> DSP -> OUTPUT DEVICE)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFF1F2330))
                                .border(1.2.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
                                .padding(14.dp)
                        ) {
                            PipelineTimelineNode(
                                icon = Icons.Rounded.Description,
                                sectionTitle = "TRACK INFO",
                                rows = listOf(
                                    "Source" to sourceLabel,
                                    "Format" to codecClean,
                                    "Bit Depth" to bitsText,
                                    "Sample Rate" to srKhz,
                                    "Bitrate" to brText,
                                    "Channels" to chText
                                ),
                                showBottomConnector = true
                            )
                            PipelineTimelineNode(
                                icon = Icons.Rounded.Memory,
                                sectionTitle = "DECODER",
                                rows = listOf(
                                    "Decoder Name" to decoderName,
                                    "Input PCM" to BounzeStudioMasteringEngine.liveInputEncodingLabel,
                                    "Sample Rate" to "${BounzeStudioMasteringEngine.liveSampleRateHz / 1000} kHz"
                                ),
                                showBottomConnector = true
                            )
                            PipelineTimelineNode(
                                icon = Icons.Rounded.GraphicEq,
                                sectionTitle = "DSP & MASTERING",
                                rows = listOf(
                                    "PCM Format" to BounzeStudioMasteringEngine.liveOutputEncodingLabel,
                                    "Internal Precision" to "64-Bit Double Float",
                                    "Mastering Rack" to masterCfg.activeSummaryLabel(),
                                    "EQ / Karaoke" to "${if (eqActive) "EQ Active" else "Flat"} · ${if (karaokeActive) "Karaoke On" else "Studio"}",
                                    "Output API" to "AudioTrack",
                                    "Bit-Exact" to if (masterCfg.bitPerfectBypass && !isBt) "Yes — Direct PCM" else if (isBt) "No — Bluetooth (${signalPath.bluetoothCodecLabel}) re-encode" else "Processed (64-Bit Mastering)"
                                ),
                                showBottomConnector = true
                            )
                            PipelineTimelineNode(
                                icon = Icons.Rounded.VolumeUp,
                                sectionTitle = "OUTPUT DEVICE",
                                rows = listOf(
                                    "Device Name" to signalPath.outputDeviceName,
                                    "Route" to signalPath.outputTransport,
                                    "AudioTrack" to "${BounzeStudioMasteringEngine.liveOutputEncodingLabel} / ${signalPath.outputSampleRateHz / 1000} kHz / $chText",
                                    "Codec" to signalPath.bluetoothCodecLabel,
                                    "Output Bit Depth" to "${signalPath.outputBitDepth}-bit"
                                ),
                                showBottomConnector = false
                            )
                        }
                    }

                    // Clean Bottom Done Button
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.10f)))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1B1F2B))
                            .clickable(onClick = onDismiss)
                            .padding(vertical = 15.dp)
                    ) {
                        Text("Done", color = Color.White, fontFamily = tokens.displayFont, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PipelineTimelineNode(
    icon: ImageVector,
    sectionTitle: String,
    rows: List<Pair<String, String>>,
    showBottomConnector: Boolean
) {
    val tokens = LocalOrngTokens.current
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(34.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF11131A))
                    .border(1.8.dp, Color(0xFFCCFF00), CircleShape)
            ) {
                Icon(icon, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(17.dp))
            }
            if (showBottomConnector) {
                Box(
                    modifier = Modifier
                        .width(2.2.dp)
                        .height((rows.size * 22 + 26).dp)
                        .background(tokens.palette.borderColor.copy(alpha = 0.45f))
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (showBottomConnector) 16.dp else 4.dp)
        ) {
            Text(sectionTitle, color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
            rows.forEach { (k, v) ->
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("$k:", color = tokens.palette.ink, fontFamily = tokens.bodyFont, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                    Text(v, color = tokens.palette.inkMuted, fontFamily = tokens.bodyFont, fontSize = 12.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            if (showBottomConnector) {
                Spacer(Modifier.height(6.dp))
                HorizontalDivider(color = tokens.palette.borderColor.copy(alpha = 0.16f), thickness = 1.dp)
            }
        }
    }
}
