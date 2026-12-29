package com.example.orng.syncfusion

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * High-Fidelity Audiophile DSP & DAC Signal Chain Controller for BOUNZE!:
 * Coordinates Tube Warmth harmonic saturation, Stereo Width soundstage expansion,
 * Binaural Spatial headroom, USB-DAC direct output hold, LDAC 990kbps Bluetooth awareness,
 * and Beat-Matched Crossmix bar duration.
 */
object BounzePrecisionAudioRackState {

    data class AudioRackProfile(
        val tubeWarmth: Float = 0.0f,         // 0f..1f even-order analog warmth
        val stereoWidth: Float = 1.0f,        // 0.5f..1.8f stereo image spread
        val binauralSpatial: Boolean = false,
        val directSourceBypass: Boolean = true,
        val usbDacHoldWhileOpen: Boolean = true,
        val crossmixBars: Int = 8,            // 1, 2, 4, 8, 16 bars
        val liveNotificationLyrics: Boolean = true,
        val preserveTabScrollState: Boolean = true
    )

    private val _profile = MutableStateFlow(AudioRackProfile())
    val profile: StateFlow<AudioRackProfile> = _profile.asStateFlow()

    fun update(transform: (AudioRackProfile) -> AudioRackProfile) {
        _profile.value = transform(_profile.value)
    }

    fun formatSignalSummary(
        codec: String,
        sampleRateHz: Int,
        bitDepth: Int,
        isBluetoothLdac: Boolean = false,
        isUsbDac: Boolean = false
    ): String {
        val khz = String.format(java.util.Locale.US, "%.1f kHz", sampleRateHz.coerceAtLeast(44100) / 1000f)
        val path = when {
            isUsbDac -> "USB-DAC Direct"
            isBluetoothLdac -> "LDAC Hi-Res"
            _profile.value.directSourceBypass -> "Direct Source"
            else -> "System Mixer"
        }
        val cleanCodec = codec.uppercase(java.util.Locale.US).ifBlank { "PCM" }
        return "$cleanCodec · ${bitDepth.coerceAtLeast(16)}-bit / $khz · $path"
    }
}
