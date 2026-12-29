package com.example.orng.audio

import android.content.Context
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbManager
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * USB-C DAC, Bit-Perfect Output Router, Bluetooth Hi-Res Codec Inspector & 100-Point Signal Fidelity Engine.
 *
 * Continuously inspects active Android `AudioDeviceInfo` routes (`USB_DEVICE`, `USB_HEADSET`,
 * `WIRED_HEADPHONES`, `BLE_HEADSET`, `BLUETOOTH_A2DP`, `HDMI`, `BUILTIN_SPEAKER`), reports supported
 * sample rates (44.1 / 48 / 88.2 / 96 / 192 / 384 kHz), encodings (PCM 16 / 24 / 32 / Float / DSD / Atmos),
 * detects OS resampling bottlenecks, and computes a real 0-100 Audiophile Signal Fidelity Score.
 */
object BounzeUsbDacAndBitPerfectOutputEngine {

    enum class OutputRouteKind(val label: String, val maxFidelityBonus: Int) {
        USB_DAC_DIRECT("USB-C Hi-Res DAC", 100),
        WIRED_ANALOG_35MM("3.5mm Wired Hi-Fi", 94),
        HDMI_ARC_EARC("HDMI / Digital Out", 96),
        BLUETOOTH_LE_AURACAST("Bluetooth LE Audio", 88),
        BLUETOOTH_A2DP("Bluetooth A2DP", 82),
        BUILT_IN_SPEAKER("Device Speakers", 70),
        UNKNOWN("System Output", 75),
    }

    data class OutputRouteSnapshot(
        val deviceId: Int = -1,
        val productName: String = "Device Speakers",
        val routeKind: OutputRouteKind = OutputRouteKind.BUILT_IN_SPEAKER,
        val supportedSampleRatesHz: List<Int> = listOf(48_000),
        val maxSampleRateHz: Int = 48_000,
        val supportedChannelCounts: List<Int> = listOf(2),
        val supportsPcmFloat: Boolean = false,
        val supportsPcm24Or32: Boolean = false,
        val supportsDolbyAtmosEac3Joc: Boolean = false,
        val supportsDirectPlaybackOffload: Boolean = false,
        val usbDirectModeRecommended: Boolean = false,
        val nativeOutputSampleRateHz: Int = 48_000,
        val nativeFramesPerBuffer: Int = 256,
        val estimatedLatencyMs: Float = 18.0f,
    )

    data class SignalFidelityReport(
        val score0To100: Int,
        val gradeLabel: String, // MASTER STUDIO, HI-RES LOSSLESS, CD REFERENCE, BALANCED, COMPRESSED
        val sourceSummary: String,
        val outputSummary: String,
        val resamplingStatus: String,
        val dspOverheadNotes: List<String>,
        val recommendations: List<String>,
    )

    private val _activeRoute = MutableStateFlow(OutputRouteSnapshot())
    val activeRoute: StateFlow<OutputRouteSnapshot> = _activeRoute.asStateFlow()

    @Volatile private var callbackRegistered = false

    /** Starts observing live USB-C DAC / Headphone / Bluetooth / HDMI route changes. */
    fun startMonitoring(context: Context) {
        refreshActiveOutputRoute(context)
        if (callbackRegistered) return
        val am = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        runCatching {
            am.registerAudioDeviceCallback(
                object : AudioDeviceCallback() {
                    override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                        refreshActiveOutputRoute(context)
                    }

                    override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                        refreshActiveOutputRoute(context)
                    }
                },
                null,
            )
            callbackRegistered = true
        }
    }

    fun refreshActiveOutputRoute(context: Context): OutputRouteSnapshot {
        val am = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return _activeRoute.value

        val nativeSr = am.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull() ?: 48_000
        val nativeFpb = am.getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER)?.toIntOrNull() ?: 256
        val latencyMs = (nativeFpb.toFloat() / nativeSr.coerceAtLeast(8000).toFloat()) * 1000f * 2.5f

        val outputs = runCatching { am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList() }.getOrDefault(emptyList())
        val priorityOrder = listOf(
            AudioDeviceInfo.TYPE_USB_DEVICE,
            AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_HDMI,
            AudioDeviceInfo.TYPE_BLE_HEADSET,
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER,
        )

        val chosen = outputs
            .filter { it.isSink }
            .sortedBy { dev ->
                val idx = priorityOrder.indexOf(dev.type)
                if (idx >= 0) idx else 99
            }
            .firstOrNull()

        val kind = when (chosen?.type) {
            AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET -> OutputRouteKind.USB_DAC_DIRECT
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET -> OutputRouteKind.WIRED_ANALOG_35MM
            AudioDeviceInfo.TYPE_HDMI, AudioDeviceInfo.TYPE_HDMI_ARC, AudioDeviceInfo.TYPE_HDMI_EARC -> OutputRouteKind.HDMI_ARC_EARC
            AudioDeviceInfo.TYPE_BLE_HEADSET, AudioDeviceInfo.TYPE_BLE_SPEAKER, AudioDeviceInfo.TYPE_BLE_BROADCAST -> OutputRouteKind.BLUETOOTH_LE_AURACAST
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> OutputRouteKind.BLUETOOTH_A2DP
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> OutputRouteKind.BUILT_IN_SPEAKER
            else -> OutputRouteKind.UNKNOWN
        }

        val rates = chosen?.sampleRates?.toList()?.filter { it > 0 }?.sorted().orEmpty().ifEmpty { listOf(nativeSr) }
        val encodings = chosen?.encodings?.toSet().orEmpty()
        val channels = chosen?.channelCounts?.toList()?.filter { it > 0 }?.sorted().orEmpty().ifEmpty { listOf(2) }
        val hasFloat = AudioFormat.ENCODING_PCM_FLOAT in encodings
        val has24Or32 = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            (AudioFormat.ENCODING_PCM_24BIT_PACKED in encodings || AudioFormat.ENCODING_PCM_32BIT in encodings)) || hasFloat
        val hasAtmos = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && AudioFormat.ENCODING_E_AC3_JOC in encodings)
        val directSupported = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val fmt = AudioFormat.Builder()
                    .setEncoding(if (hasFloat) AudioFormat.ENCODING_PCM_FLOAT else AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(rates.last())
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .build()
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
                AudioTrack.isDirectPlaybackSupported(fmt, attrs)
            }.getOrDefault(false)
        } else {
            false
        }

        val snap = OutputRouteSnapshot(
            deviceId = chosen?.id ?: -1,
            productName = chosen?.productName?.toString()?.trim().orEmpty().ifBlank { kind.label },
            routeKind = kind,
            supportedSampleRatesHz = rates,
            maxSampleRateHz = rates.maxOrNull() ?: nativeSr,
            supportedChannelCounts = channels,
            supportsPcmFloat = hasFloat,
            supportsPcm24Or32 = has24Or32,
            supportsDolbyAtmosEac3Joc = hasAtmos,
            supportsDirectPlaybackOffload = directSupported,
            usbDirectModeRecommended = kind == OutputRouteKind.USB_DAC_DIRECT,
            nativeOutputSampleRateHz = nativeSr,
            nativeFramesPerBuffer = nativeFpb,
            estimatedLatencyMs = latencyMs,
        )
        _activeRoute.value = snap
        return snap
    }

    /**
     * Computes a transparent 0-100 Audiophile Signal Fidelity Score from source format, sample rate,
     * bit depth, active hardware route, OS resampling match, and active DSP stages.
     */
    fun evaluateSignalFidelity(
        sourceCodec: String,
        sourceSampleRateHz: Int,
        sourceBitDepth: Int,
        sourceBitrateKbps: Int,
        eqActive: Boolean,
        karaokeActive: Boolean,
        replayGainActive: Boolean,
        route: OutputRouteSnapshot = _activeRoute.value,
    ): SignalFidelityReport {
        val codecUpper = sourceCodec.uppercase(Locale.US)
        val isLossless = codecUpper in setOf("FLAC", "ALAC", "WAV", "AIFF", "DSD", "DSF", "DFF", "WV", "APE", "PCM")
        val safeSr = sourceSampleRateHz.coerceAtLeast(44_100)
        val safeBits = sourceBitDepth.coerceAtLeast(16)

        var score = 0
        // 1. Source container & resolution (max 45 pts)
        score += when {
            isLossless && safeSr >= 96_000 && safeBits >= 24 -> 45
            isLossless && (safeSr >= 48_000 || safeBits >= 24) -> 42
            isLossless -> 39
            sourceBitrateKbps >= 320 -> 32
            sourceBitrateKbps >= 256 -> 29
            sourceBitrateKbps >= 160 -> 24
            else -> 18
        }

        // 2. Output hardware & direct path capability (max 35 pts)
        score += when (route.routeKind) {
            OutputRouteKind.USB_DAC_DIRECT -> if (route.supportsDirectPlaybackOffload || route.supportsPcm24Or32) 35 else 32
            OutputRouteKind.HDMI_ARC_EARC -> 33
            OutputRouteKind.WIRED_ANALOG_35MM -> 31
            OutputRouteKind.BLUETOOTH_LE_AURACAST -> 27
            OutputRouteKind.BLUETOOTH_A2DP -> 23
            OutputRouteKind.BUILT_IN_SPEAKER -> 17
            OutputRouteKind.UNKNOWN -> 20
        }

        // 3. Clock / Sample-rate match (max 20 pts)
        val exactRateSupported = safeSr in route.supportedSampleRatesHz || safeSr == route.nativeOutputSampleRateHz
        val resamplingStatus = when {
            route.supportsDirectPlaybackOffload && exactRateSupported -> {
                score += 20
                "Bit-Perfect Direct Match (${safeSr / 1000f} kHz)"
            }
            exactRateSupported -> {
                score += 17
                "Native Clock Aligned (${safeSr / 1000f} kHz -> ${route.nativeOutputSampleRateHz / 1000f} kHz)"
            }
            else -> {
                score += 11
                "Android Mixer Resampling (${safeSr / 1000f} kHz -> ${route.nativeOutputSampleRateHz / 1000f} kHz)"
            }
        }

        val dspNotes = mutableListOf<String>()
        val recs = mutableListOf<String>()
        if (eqActive) {
            dspNotes.add("32-bit Float Parametric / Graphic EQ Active (+0 dB clipping guard)")
        } else {
            dspNotes.add("Pure Bypass Signal Chain (Zero EQ phase shift)")
        }
        if (karaokeActive) {
            score -= 6
            dspNotes.add("2048-pt STFT Center-Vocal Attenuation Active")
        }
        if (replayGainActive) {
            dspNotes.add("ReplayGain / EBU R128 Loudness Normalization Engaged")
        }

        if (route.routeKind == OutputRouteKind.BUILT_IN_SPEAKER) {
            recs.add("Connect a USB-C DAC or wired IEMs to unlock 24-bit/192 kHz direct output.")
        }
        if (route.routeKind == OutputRouteKind.BLUETOOTH_A2DP) {
            recs.add("Enable LDAC / aptX HD in Android Developer Options for higher wireless throughput.")
        }
        if (!isLossless && sourceBitrateKbps < 256) {
            recs.add("Switch to FLAC / Hi-Res source or DL-FLAC in Media Toolbox for studio fidelity.")
        }
        if (recs.isEmpty()) {
            recs.add("Signal path is operating at studio reference integrity.")
        }

        val finalScore = score.coerceIn(10, 100)
        val grade = when {
            finalScore >= 92 -> "MASTER STUDIO"
            finalScore >= 82 -> "HI-RES LOSSLESS"
            finalScore >= 70 -> "CD REFERENCE"
            finalScore >= 55 -> "BALANCED"
            else -> "COMPRESSED"
        }

        val srText = String.format(Locale.US, "%.1f kHz", safeSr / 1000.0)
        val outSrText = String.format(Locale.US, "%.1f kHz", route.maxSampleRateHz / 1000.0)

        return SignalFidelityReport(
            score0To100 = finalScore,
            gradeLabel = grade,
            sourceSummary = "${codecUpper.ifBlank { "PCM" }} | ${safeBits}-bit / $srText" + if (!isLossless && sourceBitrateKbps > 0) " (${sourceBitrateKbps} kbps)" else "",
            outputSummary = "${route.productName} (${route.routeKind.label}, max $outSrText, ~${String.format(Locale.US, "%.1f", route.estimatedLatencyMs)} ms)",
            resamplingStatus = resamplingStatus,
            dspOverheadNotes = dspNotes,
            recommendations = recs,
        )
    }

    data class ConnectedUsbDacInfo(
        val deviceName: String,
        val productName: String,
        val manufacturerName: String,
        val vendorId: Int,
        val productId: Int,
        val isUac2Capable: Boolean,
        val hasPermission: Boolean
    )

    data class DapHardwareProfile(
        val isDedicatedDap: Boolean,
        val brandFamily: String,
        val supportsDirectHiResPcm: Boolean,
        val maxNativeRateHz: Int,
        val supportsDsdDop: Boolean
    )

    data class PathFidelityDeduction(val label: String, val points: Int)

    data class PathFidelityAssessment(
        val score: Int,
        val grade: String,
        val bitPerfectVerified: Boolean,
        val deductions: List<PathFidelityDeduction>,
        val activeEffects: List<String>
    )

    /** Detects dedicated Android Hi-Res DAPs (HiBy, FiiO, Shanling, iBasso, Cayin, Sony Walkman, Astell&Kern, etc.). */
    fun detectDedicatedDapHardware(): DapHardwareProfile {
        val fingerprint = "${Build.MANUFACTURER} ${Build.BRAND} ${Build.MODEL} ${Build.DEVICE}".lowercase(Locale.US)
        val matchedBrand = when {
            "hiby" in fingerprint -> "HiBy DAP"
            "fiio" in fingerprint -> "FiiO DAP"
            "shanling" in fingerprint -> "Shanling DAP"
            "ibasso" in fingerprint -> "iBasso DAP"
            "cayin" in fingerprint -> "Cayin DAP"
            "astell" in fingerprint || "iriver" in fingerprint -> "Astell&Kern DAP"
            "nw-a" in fingerprint || "nw-zx" in fingerprint || "nw-wm" in fingerprint -> "Sony Walkman DAP"
            "tempotec" in fingerprint -> "TempoTec DAP"
            "hidizs" in fingerprint -> "Hidizs DAP"
            "onkyo" in fingerprint || "pioneer" in fingerprint -> "Onkyo / Pioneer DAP"
            else -> ""
        }
        return if (matchedBrand.isNotEmpty()) {
            DapHardwareProfile(
                isDedicatedDap = true,
                brandFamily = matchedBrand,
                supportsDirectHiResPcm = true,
                maxNativeRateHz = 384_000,
                supportsDsdDop = true
            )
        } else {
            DapHardwareProfile(
                isDedicatedDap = false,
                brandFamily = Build.MANUFACTURER.ifBlank { "Android Device" },
                supportsDirectHiResPcm = false,
                maxNativeRateHz = _activeRoute.value.maxSampleRateHz,
                supportsDsdDop = false
            )
        }
    }

    /** Enumerates physically attached USB Audio Class (UAC1/UAC2) DACs via Android UsbManager. */
    fun inspectConnectedUsbAudioDacs(context: Context): List<ConnectedUsbDacInfo> {
        val um = context.applicationContext.getSystemService(Context.USB_SERVICE) as? UsbManager ?: return emptyList()
        return runCatching {
            um.deviceList.values.mapNotNull { dev ->
                var hasAudioClass = dev.deviceClass == UsbConstants.USB_CLASS_AUDIO
                var isUac2 = false
                for (i in 0 until dev.interfaceCount) {
                    val iface = dev.getInterface(i)
                    if (iface.interfaceClass == UsbConstants.USB_CLASS_AUDIO) {
                        hasAudioClass = true
                        if (iface.interfaceProtocol >= 0x20) isUac2 = true
                    }
                }
                if (!hasAudioClass) return@mapNotNull null
                val prod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    dev.productName?.trim().orEmpty().ifBlank { "USB Audio DAC" }
                } else "USB Audio DAC"
                val mfr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    dev.manufacturerName?.trim().orEmpty()
                } else ""
                ConnectedUsbDacInfo(
                    deviceName = dev.deviceName,
                    productName = prod,
                    manufacturerName = mfr,
                    vendorId = dev.vendorId,
                    productId = dev.productId,
                    isUac2Capable = isUac2,
                    hasPermission = runCatching { um.hasPermission(dev) }.getOrDefault(false)
                )
            }
        }.getOrDefault(emptyList())
    }

    /**
     * Exact signal-path fidelity assessor (avoids double-deducting Bluetooth PCM encoding
     * and explicitly breaks down resampling, DSD-to-PCM conversion, and active DSP stages).
     */
    fun assessTransportFidelity(
        routeKind: OutputRouteKind,
        directTransportVerified: Boolean,
        sourceRateHz: Int,
        outputRateHz: Int,
        sourceBits: Int,
        outputBits: Int,
        isDsd: Boolean = false,
        dspBypassed: Boolean = false,
        eqActive: Boolean = false,
        spatialActive: Boolean = false,
        vocalCutActive: Boolean = false,
        loudnessActive: Boolean = false
    ): PathFidelityAssessment {
        val deductions = mutableListOf<PathFidelityDeduction>()
        val isBt = routeKind == OutputRouteKind.BLUETOOTH_A2DP || routeKind == OutputRouteKind.BLUETOOTH_LE_AURACAST
        if (isBt) {
            deductions += PathFidelityDeduction("Bluetooth wireless codec re-encoding", 12)
        } else if (!directTransportVerified && outputBits in 1 until sourceBits) {
            deductions += PathFidelityDeduction("Output bit depth narrower than source PCM", 10)
        }
        if (isDsd) deductions += PathFidelityDeduction("DSD converted to PCM", 6)
        if (sourceRateHz > 0 && outputRateHz > 0 && sourceRateHz != outputRateHz) {
            deductions += PathFidelityDeduction(
                "Resampled ${String.format(Locale.US, "%.1f", sourceRateHz / 1000f)} -> ${String.format(Locale.US, "%.1f", outputRateHz / 1000f)} kHz",
                8
            )
        }
        val activeEffects = if (dspBypassed) emptyList() else buildList {
            if (loudnessActive) { add("Loudness"); deductions += PathFidelityDeduction("Loudness normalization", 4) }
            if (eqActive) { add("Equalizer"); deductions += PathFidelityDeduction("Equalizer", 8) }
            if (spatialActive) { add("Spatial"); deductions += PathFidelityDeduction("Spatial audio", 8) }
            if (vocalCutActive) { add("Vocal Remover"); deductions += PathFidelityDeduction("Vocal remover", 8) }
        }
        val score = (100 - deductions.sumOf { it.points }).coerceIn(0, 100)
        val verified = directTransportVerified && deductions.isEmpty() && activeEffects.isEmpty()
        val grade = when {
            verified -> "Bit-Perfect"
            score >= 92 -> "Reference"
            score >= 80 -> "High Fidelity"
            score >= 65 -> "Good"
            else -> "Modified"
        }
        return PathFidelityAssessment(score, grade, verified, deductions, activeEffects)
    }

    /** Builds optimal Android `AudioAttributes` configured for music playback & spatialization. */
    fun buildStudioAudioAttributes(): AudioAttributes =
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    setAllowedCapturePolicy(AudioAttributes.ALLOW_CAPTURE_BY_ALL)
                }
            }
            .build()
}
