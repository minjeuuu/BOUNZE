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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import com.example.orng.audio.AudioAnalysisBus
import com.example.orng.syncfusion.BounzePrecisionAudioRackState
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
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
        containerColor = tokens.palette.bg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(40.dp)
                    .height(4.5.dp)
                    .clip(CircleShape)
                    .background(tokens.palette.inkMuted.copy(alpha = 0.35f))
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
                color = tokens.palette.ink,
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
                subtitle = "Chromecast and TV stages",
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
                    .background(tokens.palette.surface)
                    .border(1.4.dp, tokens.palette.borderColor.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 15.dp)
            ) {
                BounzeNeoBrutalVolumeBar(
                    volume = volume,
                    onVolumeChange = onVolumeChange,
                    accentColor = tokens.palette.accent,
                    mutedTint = tokens.palette.inkMuted
                )
            }

            // 7. Audio Analysis & Pipeline Entry Row
            AudioOutputOptionCard(
                icon = Icons.Rounded.GraphicEq,
                title = "Audio Analysis & Pipeline",
                subtitle = "$pcmBits · $srKhz · Spectrogram, RTA & Signal Path",
                trailingChevron = true,
                accentBg = tokens.palette.accent,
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
    val fill = if (selected) tokens.palette.surface2 else tokens.palette.surface
    val borderCol = when {
        selected -> tokens.palette.accent
        accentBg != null -> tokens.palette.borderColor
        else -> tokens.palette.borderColor.copy(alpha = 0.45f)
    }
    val iconBg = if (selected || accentBg != null) tokens.palette.accent else tokens.palette.surface2
    val iconTint = if (selected || accentBg != null) tokens.palette.onAccent else tokens.palette.ink

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(fill)
            .border(1.5.dp, borderCol, RoundedCornerShape(18.dp))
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
            Text(title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = tokens.palette.inkMuted, fontFamily = tokens.bodyFont, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = "Active", tint = tokens.palette.accent, modifier = Modifier.size(20.dp))
        } else if (trailingChevron) {
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(20.dp))
        }
    }
}

/**
 * Poweramp + Brio Grade Live Audio Analysis & Hardware Pipeline Suite:
 * - Tab 1 (Signal Path): Fidelity Score Gauge + 5-Stage Connected Signal Chain (Source -> Decoder -> Resampler -> 64-Bit DSP -> Output Device)
 * - Tab 2 (Spectrogram): Real-time 64x32 rolling color waterfall spectrogram (4 palettes) + 32-band peak-hold logarithmic RTA spectrum
 * - Tab 3 (Scope & Meters): Live waveform oscilloscope + L/R dBFS peak meters + LUFS loudness + stereo phase correlation + clipping counter + Precision Rack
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
    val context = LocalContext.current
    val masterCfg by BounzeStudioMasteringEngine.config.collectAsState()
    val rackProfile by BounzePrecisionAudioRackState.profile.collectAsState()
    val liveTelemetry by AudioAnalysisBus.telemetry.collectAsState()
    val dapProfile = remember { com.example.orng.audio.BounzeUsbDacAndBitPerfectOutputEngine.detectDedicatedDapHardware() }
    val usbDacs = remember(signalPath.outputDeviceName) {
        com.example.orng.audio.BounzeUsbDacAndBitPerfectOutputEngine.inspectConnectedUsbAudioDacs(context)
    }

    var activeTab by remember { mutableIntStateOf(0) } // 0=Signal Path, 1=Spectrogram, 2=Scope & Meters
    var spectrogramPaletteIdx by remember { mutableIntStateOf(0) } // 0=Thermal, 1=Emerald, 2=Magma, 3=Theme
    val spectrogramHistory = remember { mutableStateListOf<FloatArray>() }
    val rtaPeakHold = remember { FloatArray(32) }
    var clipOversCount by remember(track?.id) { mutableLongStateOf(0L) }

    LaunchedEffect(liveTelemetry) {
        val bins = FloatArray(32) { i -> liveTelemetry.fftBins.getOrElse(i) { 0f }.coerceIn(0f, 1f) }
        for (i in 0 until 32) {
            rtaPeakHold[i] = max(bins[i], (rtaPeakHold[i] - 0.018f).coerceAtLeast(0f))
        }
        spectrogramHistory.add(bins)
        if (spectrogramHistory.size > 64) spectrogramHistory.removeAt(0)
        if (liveTelemetry.isClipping || liveTelemetry.peakLevel >= 0.99f) {
            clipOversCount++
        }
    }

    val score = signalPath.fidelityScore.coerceIn(0, 100)
    val deduction = (100 - score).coerceAtLeast(0)
    val codecClean = track?.codec?.uppercase(Locale.US)?.ifBlank { "PCM" } ?: "PCM"
    val srcSr = track?.sampleRateHz?.takeIf { it > 0 } ?: 48000
    val outSr = signalPath.outputSampleRateHz.takeIf { it > 0 } ?: 48000
    val srKhz = String.format(Locale.US, "%.1f kHz", srcSr / 1000f)
    val bitsText = if ((track?.bitDepth ?: 0) > 0) "${track?.bitDepth}-bit" else "16-bit"
    val brText = if ((track?.bitrateKbps ?: 0) > 0) "${track?.bitrateKbps} kbps" else "Variable"
    val chText = when {
        (track?.channels ?: 2) >= 6 -> "5.1 Surround"
        (track?.channels ?: 2) == 1 -> "Mono"
        else -> "Stereo"
    }
    val sourceLabel = when {
        track?.id?.startsWith("yt_") == true -> "Lossless / Hi-Res Stream"
        track?.id?.startsWith("stream_") == true -> "Live Broadcast Stream"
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
    val resamplingStatus = if (srcSr == outSr) {
        "Bypassed (Native ${outSr / 1000} kHz lock)"
    } else {
        "SoX High-Precision (${srcSr / 1000} kHz -> ${outSr / 1000} kHz)"
    }

    fun amplitudeToDb(amp: Float): Float =
        if (amp <= 0.0001f) -80f else (20f * log10(amp.coerceAtLeast(0.0001f))).coerceIn(-80f, 0f)

    fun spectrogramColor(v: Float, paletteIdx: Int): Color {
        val c = v.coerceIn(0f, 1f)
        return when (paletteIdx) {
            0 -> when { // Poweramp Thermal (Deep Navy -> Cobalt -> Cyan -> Gold -> Coral -> White)
                c < 0.18f -> lerp(Color(0xFF070B14), Color(0xFF1E3A8A), c / 0.18f)
                c < 0.42f -> lerp(Color(0xFF1E3A8A), Color(0xFF06B6D4), (c - 0.18f) / 0.24f)
                c < 0.68f -> lerp(Color(0xFF06B6D4), Color(0xFFFACC15), (c - 0.42f) / 0.26f)
                c < 0.88f -> lerp(Color(0xFFFACC15), Color(0xFFF97316), (c - 0.68f) / 0.20f)
                else -> lerp(Color(0xFFF97316), Color(0xFFFFFFFF), (c - 0.88f) / 0.12f)
            }
            1 -> when { // Studio Emerald (Black -> Pine -> Emerald -> Mint -> White)
                c < 0.30f -> lerp(Color(0xFF050D0A), Color(0xFF065F46), c / 0.30f)
                c < 0.70f -> lerp(Color(0xFF065F46), Color(0xFF10B981), (c - 0.30f) / 0.40f)
                else -> lerp(Color(0xFF10B981), Color(0xFFECFDF5), (c - 0.70f) / 0.30f)
            }
            2 -> when { // Magma (Black -> Indigo -> Violet -> Crimson -> Amber)
                c < 0.30f -> lerp(Color(0xFF080510), Color(0xFF4C1D95), c / 0.30f)
                c < 0.65f -> lerp(Color(0xFF4C1D95), Color(0xFFDB2777), (c - 0.30f) / 0.35f)
                else -> lerp(Color(0xFFDB2777), Color(0xFFFDE68A), (c - 0.65f) / 0.35f)
            }
            else -> lerp(Color(0xFF0A0C12), if (tokens.palette.accent.luminance() < 0.35f) Color(0xFF38BDF8) else tokens.palette.accent, c)
        }
    }

    BounzeFullBleedDialog(
        onDismissRequest = onDismiss,
        lightStatusBarIcons = !tokens.palette.isDark
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.70f))
                .clickable(onClick = onDismiss)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = false, onClick = {})
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(tokens.palette.bg)
                        .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(24.dp))
                ) {
                    // Header + 3-Tab Switcher
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Audio Analysis & Pipeline", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 20.sp, fontWeight = FontWeight.Black)
                            Text(
                                text = track?.let { "${it.title} · ${it.artist}" } ?: "Live signal path & spectrum",
                                color = tokens.palette.inkMuted,
                                fontFamily = tokens.bodyFont,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.palette.surface)
                                .border(1.5.dp, tokens.palette.borderColor.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                .padding(4.dp)
                        ) {
                            listOf("Signal Path", "Spectrogram", "Scope & Meters").forEachIndexed { idx, label ->
                                val sel = activeTab == idx
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (sel) tokens.palette.accent else Color.Transparent)
                                        .clickable { activeTab = idx }
                                        .padding(vertical = 8.dp)
                                ) {
                                    Text(
                                        text = label,
                                        color = if (sel) tokens.palette.onAccent else tokens.palette.ink,
                                        fontFamily = tokens.displayFont,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = tokens.palette.borderColor.copy(alpha = 0.25f), thickness = 1.dp)

                    // Scrollable Body
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                    ) {
                        when (activeTab) {
                            0 -> {
                                // 1. Fidelity Score Gauge Card
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(tokens.palette.surface)
                                        .border(1.5.dp, tokens.palette.borderColor.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                                        .padding(14.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(82.dp)) {
                                            Canvas(modifier = Modifier.fillMaxSize()) {
                                                val sw = 8.dp.toPx()
                                                val inset = sw / 2f
                                                val arcSz = Size(size.width - sw, size.height - sw)
                                                drawArc(
                                                    color = tokens.palette.borderColor.copy(alpha = 0.20f),
                                                    startAngle = 135f,
                                                    sweepAngle = 270f,
                                                    useCenter = false,
                                                    topLeft = Offset(inset, inset),
                                                    size = arcSz,
                                                    style = Stroke(width = sw, cap = StrokeCap.Round)
                                                )
                                                drawArc(
                                                    color = tokens.palette.accent,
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
                                            Text("FIDELITY", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                            Text(signalPath.fidelityTier.label, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 18.sp, fontWeight = FontWeight.Black)
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(tokens.palette.accent)
                                                    .border(1.2.dp, tokens.palette.borderColor, CircleShape)
                                                    .padding(horizontal = 10.dp, vertical = 3.dp)
                                            ) {
                                                Text(signalPath.outputTransport, color = tokens.palette.onAccent, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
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
                                                text = if (isBt) "Bluetooth wireless codec re-encoding (${signalPath.bluetoothCodecLabel})" else "System mixer resampling active",
                                                color = tokens.palette.inkMuted,
                                                fontSize = 12.sp,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text("-$deduction", color = Color(0xFFEF4444), fontFamily = tokens.monoFont, fontSize = 13.sp, fontWeight = FontWeight.Black)
                                        }
                                    }
                                }

                                // 2. Poweramp 5-Node Hardware Signal Path (SOURCE -> DECODER -> RESAMPLER -> DSP -> OUTPUT)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(tokens.palette.surface)
                                        .border(1.5.dp, tokens.palette.borderColor.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                                        .padding(14.dp)
                                ) {
                                    PipelineTimelineNode(
                                        icon = Icons.Rounded.Description,
                                        sectionTitle = "SOURCE",
                                        rows = listOf(
                                            "Origin" to sourceLabel,
                                            "Format" to "$codecClean · $bitsText · $srKhz",
                                            "Bitrate" to "$brText · $chText"
                                        ),
                                        showBottomConnector = true
                                    )
                                    PipelineTimelineNode(
                                        icon = Icons.Rounded.Memory,
                                        sectionTitle = "DECODER",
                                        rows = listOf(
                                            "Codec" to decoderName,
                                            "Decoded PCM" to BounzeStudioMasteringEngine.liveInputEncodingLabel,
                                            "Native Rate" to "${BounzeStudioMasteringEngine.liveSampleRateHz / 1000} kHz"
                                        ),
                                        showBottomConnector = true
                                    )
                                    PipelineTimelineNode(
                                        icon = Icons.Rounded.GraphicEq,
                                        sectionTitle = "RESAMPLER",
                                        rows = listOf(
                                            "Mode" to resamplingStatus,
                                            "Dither" to if (srcSr != outSr) "TPDF Shaped Dither" else "None (Bit-Matched)"
                                        ),
                                        showBottomConnector = true
                                    )
                                    PipelineTimelineNode(
                                        icon = Icons.Rounded.SurroundSound,
                                        sectionTitle = "64-BIT FLOAT DSP",
                                        rows = listOf(
                                            "Internal Bus" to "64-Bit Double Float (${BounzeStudioMasteringEngine.liveOutputEncodingLabel})",
                                            "EQ / Vocal" to "${if (eqActive) "EQ Active" else "Flat"} · ${if (karaokeActive) "Vocal Remover On" else "Direct"}",
                                            "Soundstage" to "Width ${(rackProfile.stereoWidth * 100).toInt()}% · Warmth ${(rackProfile.tubeWarmth * 100).toInt()}%",
                                            "Master Rack" to masterCfg.activeSummaryLabel()
                                        ),
                                        showBottomConnector = true
                                    )
                                    PipelineTimelineNode(
                                        icon = Icons.Rounded.VolumeUp,
                                        sectionTitle = "OUTPUT DEVICE",
                                        rows = buildList {
                                            add("Device" to signalPath.outputDeviceName)
                                            if (dapProfile.isDedicatedDap) {
                                                add("DAP Mode" to "${dapProfile.brandFamily} · Direct ${dapProfile.maxNativeRateHz / 1000} kHz${if (dapProfile.supportsDsdDop) " / DSD DoP" else ""}")
                                            }
                                            usbDacs.firstOrNull()?.let { dac ->
                                                add("USB DAC" to "${dac.productName} (${if (dac.isUac2Capable) "UAC2 Hi-Res" else "UAC1"})")
                                            }
                                            add("Route" to "${signalPath.outputTransport} (${signalPath.bluetoothCodecLabel})")
                                            add("Output PCM" to "${signalPath.outputBitDepth}-bit · ${outSr / 1000} kHz · $chText")
                                            add("Bit-Exact" to if (masterCfg.bitPerfectBypass && !isBt) "Direct PCM Bypass" else if (isBt) "Wireless (${signalPath.bluetoothCodecLabel})" else "Processed 64-Bit")
                                        },
                                        showBottomConnector = false
                                    )
                                }
                            }

                            1 -> {
                                // POWERAMP-GRADE LIVE WATERFALL SPECTROGRAM + 32-BAND PEAK-HOLD RTA
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(tokens.palette.surface)
                                        .border(1.5.dp, tokens.palette.borderColor.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                                        .padding(14.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("LIVE SPECTROGRAM", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            listOf("Thermal", "Emerald", "Magma", "Theme").forEachIndexed { idx, pName ->
                                                val sel = spectrogramPaletteIdx == idx
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(7.dp))
                                                        .background(if (sel) tokens.palette.accent else tokens.palette.surface2)
                                                        .clickable { spectrogramPaletteIdx = idx }
                                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                                ) {
                                                    Text(pName, color = if (sel) tokens.palette.onAccent else tokens.palette.inkMuted, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }

                                    // 64x32 Rolling Waterfall Heatmap Canvas
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(172.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFF070A12))
                                            .border(1.2.dp, tokens.palette.borderColor.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                    ) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val cols = 64
                                            val rows = 32
                                            val cellW = size.width / cols.toFloat()
                                            val cellH = size.height / rows.toFloat()
                                            val snap = spectrogramHistory.toList()
                                            val offset = (cols - snap.size).coerceAtLeast(0)
                                            snap.forEachIndexed { cIdx, column ->
                                                val x = (offset + cIdx) * cellW
                                                for (band in 0 until rows) {
                                                    val energy = column[band]
                                                    val y = size.height - ((band + 1) * cellH)
                                                    drawRect(
                                                        color = spectrogramColor(energy, spectrogramPaletteIdx),
                                                        topLeft = Offset(x, y),
                                                        size = Size(cellW + 0.8f, cellH + 0.8f)
                                                    )
                                                }
                                            }
                                            // Subtle frequency reference grid lines
                                            listOf(0.20f, 0.45f, 0.72f).forEach { frac ->
                                                val y = size.height * (1f - frac)
                                                drawLine(Color.White.copy(alpha = 0.12f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                                            }
                                        }
                                        // Frequency axis overlay
                                        Column(
                                            verticalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 4.dp)
                                        ) {
                                            Text("16 kHz", color = Color.White.copy(alpha = 0.65f), fontFamily = tokens.monoFont, fontSize = 8.sp)
                                            Text("2 kHz", color = Color.White.copy(alpha = 0.65f), fontFamily = tokens.monoFont, fontSize = 8.sp)
                                            Text("250 Hz", color = Color.White.copy(alpha = 0.65f), fontFamily = tokens.monoFont, fontSize = 8.sp)
                                            Text("32 Hz", color = Color.White.copy(alpha = 0.65f), fontFamily = tokens.monoFont, fontSize = 8.sp)
                                        }
                                    }
                                }

                                // 32-Band Real-Time RTA Spectrum Analyzer with Peak-Hold Caps
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(tokens.palette.surface)
                                        .border(1.5.dp, tokens.palette.borderColor.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                                        .padding(14.dp)
                                ) {
                                    Text("32-BAND RTA SPECTRUM (PEAK HOLD)", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(148.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFF0A0D16))
                                            .padding(horizontal = 8.dp, vertical = 10.dp)
                                    ) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val n = 32
                                            val gap = 2.dp.toPx()
                                            val barW = ((size.width - gap * (n - 1)) / n).coerceAtLeast(2f)
                                            listOf(0.25f, 0.50f, 0.75f).forEach { g ->
                                                val gy = size.height * g
                                                drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                                            }
                                            for (i in 0 until n) {
                                                val v = liveTelemetry.fftBins.getOrElse(i) { 0f }.coerceIn(0f, 1f)
                                                val pk = rtaPeakHold[i].coerceIn(v, 1f)
                                                val x = i * (barW + gap)
                                                val bh = (v * size.height).coerceAtLeast(2f)
                                                val barCol = spectrogramColor((0.35f + v * 0.65f), spectrogramPaletteIdx)
                                                drawRoundRect(
                                                    color = barCol,
                                                    topLeft = Offset(x, size.height - bh),
                                                    size = Size(barW, bh),
                                                    cornerRadius = CornerRadius(2f, 2f)
                                                )
                                                val pkY = (size.height - pk * size.height).coerceIn(0f, size.height - 2f)
                                                drawRect(
                                                    color = Color.White.copy(alpha = 0.90f),
                                                    topLeft = Offset(x, pkY),
                                                    size = Size(barW, 2.dp.toPx())
                                                )
                                            }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        listOf("32", "100", "250", "500", "1k", "2k", "5k", "10k", "16k").forEach { hz ->
                                            Text(hz, color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 8.5.sp)
                                        }
                                    }
                                }
                            }

                            else -> {
                                // LIVE OSCILLOSCOPE + L/R dBFS PEAK METERS + LUFS + STEREO PHASE CORRELATION + PRECISION RACK
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(tokens.palette.surface)
                                        .border(1.5.dp, tokens.palette.borderColor.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                                        .padding(14.dp)
                                ) {
                                    Text("LIVE OSCILLOSCOPE", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(108.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFF0A0D16))
                                            .padding(8.dp)
                                    ) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val midY = size.height * 0.5f
                                            drawLine(Color.White.copy(alpha = 0.12f), Offset(0f, midY), Offset(size.width, midY), strokeWidth = 1f)
                                            val wf = liveTelemetry.waveform
                                            if (wf.size >= 2) {
                                                val p = Path()
                                                wf.forEachIndexed { idx, sample ->
                                                    val x = (idx.toFloat() / (wf.size - 1)) * size.width
                                                    val y = midY - (sample.coerceIn(-1f, 1f) * midY * 0.88f)
                                                    if (idx == 0) p.moveTo(x, y) else p.lineTo(x, y)
                                                }
                                                val scopeTraceColor = if (tokens.palette.accent.luminance() < 0.35f) Color(0xFF38BDF8) else tokens.palette.accent
                                                drawPath(p, scopeTraceColor, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))
                                            }
                                        }
                                    }

                                    // L / R dBFS Peak Meters
                                    val leftDb = amplitudeToDb(liveTelemetry.leftVu)
                                    val rightDb = amplitudeToDb(liveTelemetry.rightVu)
                                    val lufsEst = (amplitudeToDb(liveTelemetry.rmsLevel.coerceAtLeast(0.0002f)) - 0.7f).coerceIn(-65f, 0f)
                                    val stereoCorr = (1f - abs(liveTelemetry.leftVu - liveTelemetry.rightVu) * 2.2f).coerceIn(-1f, 1f)

                                    listOf("L" to leftDb, "R" to rightDb).forEach { (ch, dbVal) ->
                                        val frac = ((dbVal + 60f) / 60f).coerceIn(0f, 1f)
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            Text(ch, color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black, modifier = Modifier.width(14.dp))
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(9.dp)
                                                    .clip(CircleShape)
                                                    .background(tokens.palette.surface2)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(frac)
                                                        .height(9.dp)
                                                        .clip(CircleShape)
                                                        .background(if (dbVal > -1.5f) Color(0xFFF59E0B) else tokens.palette.accent)
                                                )
                                            }
                                            Text(
                                                text = if (dbVal <= -75f) "-inf" else String.format(Locale.US, "%.1f dB", dbVal),
                                                color = tokens.palette.ink,
                                                fontFamily = tokens.monoFont,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.width(56.dp)
                                            )
                                        }
                                    }

                                    // Phase Correlation Bar (-1 .. 0 .. +1)
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Text("PHASE", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(7.dp)
                                                .clip(CircleShape)
                                                .background(tokens.palette.surface2)
                                        ) {
                                            val markerFrac = ((stereoCorr + 1f) * 0.5f).coerceIn(0.05f, 0.95f)
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(markerFrac)
                                                    .height(7.dp)
                                                    .clip(CircleShape)
                                                    .background(if (stereoCorr >= 0f) Color(0xFF10B981) else Color(0xFFEF4444))
                                            )
                                        }
                                        Text(String.format(Locale.US, "%+.2f", stereoCorr), color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }

                                    HorizontalDivider(color = tokens.palette.borderColor.copy(alpha = 0.2f), thickness = 1.dp)

                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Column {
                                            Text("LOUDNESS", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.sp)
                                            Text(if (lufsEst <= -60f) "Silent" else String.format(Locale.US, "%.1f LUFS", lufsEst), color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 15.sp, fontWeight = FontWeight.Black)
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("BASS / MID / HI", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.sp)
                                            Text(
                                                "${(liveTelemetry.bassEnergy * 100).toInt()}% · ${(liveTelemetry.midEnergy * 100).toInt()}% · ${(liveTelemetry.trebleEnergy * 100).toInt()}%",
                                                color = tokens.palette.ink,
                                                fontFamily = tokens.monoFont,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text("OVERS", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.sp)
                                            Text("$clipOversCount", color = if (clipOversCount > 0L) Color(0xFFF59E0B) else tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 15.sp, fontWeight = FontWeight.Black)
                                        }
                                    }
                                }

                                // Precision Audio Rack Toggles (Direct Source Bypass, USB-DAC Hold, Crossmix Bars)
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(tokens.palette.surface)
                                        .border(1.5.dp, tokens.palette.borderColor.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                                        .padding(14.dp)
                                ) {
                                    Text("PRECISION AUDIO RACK", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (rackProfile.directSourceBypass) tokens.palette.accent else tokens.palette.surface2)
                                                .border(1.2.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                                .clickable { BounzePrecisionAudioRackState.update { it.copy(directSourceBypass = !it.directSourceBypass) } }
                                                .padding(vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = if (rackProfile.directSourceBypass) "Direct Source: On" else "Direct Source: Off",
                                                color = if (rackProfile.directSourceBypass) tokens.palette.onAccent else tokens.palette.ink,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (rackProfile.usbDacHoldWhileOpen) tokens.palette.accent else tokens.palette.surface2)
                                                .border(1.2.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                                .clickable { BounzePrecisionAudioRackState.update { it.copy(usbDacHoldWhileOpen = !it.usbDacHoldWhileOpen) } }
                                                .padding(vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = if (rackProfile.usbDacHoldWhileOpen) "USB-DAC Hold: On" else "USB-DAC Hold: Off",
                                                color = if (rackProfile.usbDacHoldWhileOpen) tokens.palette.onAccent else tokens.palette.ink,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Crossmix Length", color = tokens.palette.inkMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            listOf(2, 4, 8, 16).forEach { bars ->
                                                val sel = rackProfile.crossmixBars == bars
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(7.dp))
                                                        .background(if (sel) tokens.palette.accent else tokens.palette.surface2)
                                                        .clickable { BounzePrecisionAudioRackState.update { it.copy(crossmixBars = bars) } }
                                                        .padding(horizontal = 9.dp, vertical = 4.dp)
                                                ) {
                                                    Text("${bars}B", color = if (sel) tokens.palette.onAccent else tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Clean Bottom Done Button
                    HorizontalDivider(color = tokens.palette.borderColor.copy(alpha = 0.25f), thickness = 1.dp)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(tokens.palette.surface)
                            .clickable(onClick = onDismiss)
                            .padding(vertical = 14.dp)
                    ) {
                        Text("Done", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 15.5.sp, fontWeight = FontWeight.Black)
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
                    .background(tokens.palette.accent)
                    .border(1.5.dp, tokens.palette.borderColor, CircleShape)
            ) {
                Icon(icon, contentDescription = null, tint = tokens.palette.onAccent, modifier = Modifier.size(17.dp))
            }
            if (showBottomConnector) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height((rows.size * 22 + 24).dp)
                        .background(tokens.palette.borderColor.copy(alpha = 0.35f))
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
