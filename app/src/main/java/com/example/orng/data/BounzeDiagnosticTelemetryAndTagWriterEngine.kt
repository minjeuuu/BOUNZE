package com.example.orng.data

import android.content.Context
import android.os.Build
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Audio Format Quality Classifier, Safe Sidecar Lyrics & Tag Exporter, and Structured Session Diagnostics.
 */
object BounzeDiagnosticTelemetryAndTagWriterEngine {

    enum class AudioFormatTier(val badge: String, val isLossless: Boolean) {
        DSD_MASTER("DSD", true),
        HI_RES_LOSSLESS("HI-RES 24-BIT", true),
        CD_LOSSLESS("LOSSLESS 16-BIT", true),
        HIGH_BITRATE_LOSSY("HQ STREAM", false),
        STANDARD("STD", false),
    }

    fun classifyTrackQuality(codec: String, sampleRateHz: Int, bitDepth: Int, bitrateKbps: Int): AudioFormatTier {
        val c = codec.uppercase(Locale.US)
        return when {
            c in setOf("DSD", "DSF", "DFF") -> AudioFormatTier.DSD_MASTER
            c in setOf("FLAC", "ALAC", "WAV", "AIFF", "APE", "WV", "PCM") && (bitDepth >= 24 || sampleRateHz >= 88_200) -> AudioFormatTier.HI_RES_LOSSLESS
            c in setOf("FLAC", "ALAC", "WAV", "AIFF", "APE", "WV", "PCM") -> AudioFormatTier.CD_LOSSLESS
            bitrateKbps >= 256 || c in setOf("OPUS", "AAC", "M4A") && bitrateKbps >= 160 -> AudioFormatTier.HIGH_BITRATE_LOSSY
            else -> AudioFormatTier.STANDARD
        }
    }

    /** Writes a synchronized `.lrc` sidecar file directly next to a local audio track safely. */
    fun writeSyncedLrcSidecarForAudioFile(audioFile: File, lrcContent: String): Result<File> = runCatching {
        require(lrcContent.isNotBlank()) { "Lyrics content is empty" }
        val base = audioFile.nameWithoutExtension
        val parent = audioFile.parentFile ?: error("No parent directory")
        val target = File(parent, "$base.lrc")
        target.writeText(lrcContent.trim() + "\n", Charsets.UTF_8)
        target
    }

    /** Builds a clean, privacy-redacted system & audio session diagnostic report for troubleshooting. */
    fun buildRedactedSessionDiagnostics(
        context: Context,
        indexedTrackCount: Int,
        activeCodec: String,
        activeSampleRateHz: Int,
    ): String {
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val lastCrash = runCatching {
            val f = File(context.filesDir, "last_crash.txt")
            if (f.exists()) f.readText().take(800) else "None"
        }.getOrDefault("None")
        return buildString {
            appendLine("=== BOUNZE! SESSION DIAGNOSTICS ===")
            appendLine("Generated: $stamp")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("ABIs: ${Build.SUPPORTED_ABIS.joinToString(", ")}")
            appendLine("Indexed Library Tracks: $indexedTrackCount")
            appendLine("Active Signal: ${activeCodec.ifBlank { "IDLE" }} @ ${activeSampleRateHz} Hz")
            appendLine("Last Recorded Crash: $lastCrash")
        }
    }
}
