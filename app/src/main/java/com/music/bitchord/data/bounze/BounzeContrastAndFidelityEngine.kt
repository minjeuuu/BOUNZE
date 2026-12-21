package com.music.bitchord.data.bounze

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

enum class BounzeFidelityTier {
    BIT_PERFECT,
    HI_RES_LOSSLESS,
    LOSSLESS,
    STANDARD
}

data class AudioPipelineReport(
    val fidelityScore: Int,
    val tier: BounzeFidelityTier,
    val outputBadge: String,
    val verdict: String,
    val bitrateKbps: Int,
    val sampleRateHz: Int,
    val bitDepth: Int,
    val codec: String,
    val decoderName: String,
    val resamplerActive: Boolean
)

object BounzeContrastAndFidelityEngine {

    private const val INK_BLACK = 0xFF111114.toInt()
    private const val PAPER_WHITE = 0xFFFAF9F6.toInt()

    fun relativeLuminance(argb: Int): Double {
        val r = linearize(((argb shr 16) and 0xFF) / 255.0)
        val g = linearize(((argb shr 8) and 0xFF) / 255.0)
        val b = linearize((argb and 0xFF) / 255.0)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    private fun linearize(channel: Double): Double =
        if (channel <= 0.03928) channel / 12.92 else ((channel + 0.055) / 1.055).pow(2.4)

    fun contrastRatio(foregroundArgb: Int, backgroundArgb: Int): Double {
        val l1 = relativeLuminance(foregroundArgb)
        val l2 = relativeLuminance(backgroundArgb)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    fun enforceWcagContrast(
        foregroundArgb: Int,
        backgroundArgb: Int,
        minRatio: Double = 4.5
    ): Int {
        if (contrastRatio(foregroundArgb, backgroundArgb) >= minRatio) {
            return foregroundArgb
        }
        val bgDark = relativeLuminance(backgroundArgb) < 0.35
        val target = if (bgDark) PAPER_WHITE else INK_BLACK
        var step = 0.1
        while (step <= 1.0) {
            val blended = blendArgb(foregroundArgb, target, step)
            if (contrastRatio(blended, backgroundArgb) >= minRatio) {
                return blended
            }
            step += 0.1
        }
        return target
    }

    fun requiresDarkModeMascotOutline(backgroundArgb: Int): Boolean =
        relativeLuminance(backgroundArgb) < 0.28

    private fun blendArgb(c1: Int, c2: Int, ratio: Double): Int {
        val inv = 1.0 - ratio
        val a = (((c1 ushr 24) and 0xFF) * inv + ((c2 ushr 24) and 0xFF) * ratio).roundToInt().coerceIn(0, 255)
        val r = (((c1 shr 16) and 0xFF) * inv + ((c2 shr 16) and 0xFF) * ratio).roundToInt().coerceIn(0, 255)
        val g = (((c1 shr 8) and 0xFF) * inv + ((c2 shr 8) and 0xFF) * ratio).roundToInt().coerceIn(0, 255)
        val b = ((c1 and 0xFF) * inv + (c2 and 0xFF) * ratio).roundToInt().coerceIn(0, 255)
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }

    fun resolveAccurateBitrateKbps(
        reportedBitrateBps: Long,
        fileSizeBytes: Long,
        durationMs: Long,
        codec: String
    ): Int {
        val reportedKbps = if (reportedBitrateBps > 0L) (reportedBitrateBps / 1000L).toInt() else 0
        val isLossless = codec.uppercase() in setOf("FLAC", "ALAC", "WAV", "PCM", "APE", "WV", "DSD", "DSF", "DFF")
        if (isLossless && reportedKbps < 250 && fileSizeBytes > 0L && durationMs > 0L) {
            val computed = ((fileSizeBytes * 8.0) / (durationMs / 1000.0) / 1000.0).roundToInt()
            if (computed > reportedKbps) return computed
        }
        if (reportedKbps > 0) return reportedKbps
        if (fileSizeBytes > 0L && durationMs > 0L) {
            return ((fileSizeBytes * 8.0) / (durationMs / 1000.0) / 1000.0).roundToInt()
        }
        return 0
    }

    fun evaluateAudioPipeline(
        codec: String,
        sampleRateHz: Int,
        bitDepth: Int,
        bitrateKbps: Int,
        decoderName: String,
        isUsbDirectBitPerfect: Boolean,
        outputSampleRateHz: Int,
        outputBadge: String
    ): AudioPipelineReport {
        val isLossless = codec.uppercase() in setOf("FLAC", "ALAC", "WAV", "PCM", "APE", "WV", "DSD", "DSF", "DFF")
        val isHiRes = isLossless && (sampleRateHz > 48000 || bitDepth > 16)
        val resamplerActive = outputSampleRateHz > 0 && outputSampleRateHz != sampleRateHz && !isUsbDirectBitPerfect

        val score = when {
            isUsbDirectBitPerfect && isLossless -> 100
            isHiRes && !resamplerActive -> 96
            isLossless && !resamplerActive -> 92
            isLossless -> 85
            bitrateKbps >= 256 -> 78
            bitrateKbps >= 160 -> 72
            else -> 60
        }

        val tier = when {
            isUsbDirectBitPerfect && isLossless -> BounzeFidelityTier.BIT_PERFECT
            isHiRes -> BounzeFidelityTier.HI_RES_LOSSLESS
            isLossless -> BounzeFidelityTier.LOSSLESS
            else -> BounzeFidelityTier.STANDARD
        }

        val verdict = when (tier) {
            BounzeFidelityTier.BIT_PERFECT -> "Exact audio sent to DAC"
            BounzeFidelityTier.HI_RES_LOSSLESS -> "High resolution lossless pipeline active"
            BounzeFidelityTier.LOSSLESS -> "Lossless playback active"
            BounzeFidelityTier.STANDARD -> "Standard compressed stream active"
        }

        return AudioPipelineReport(
            fidelityScore = score,
            tier = tier,
            outputBadge = outputBadge,
            verdict = verdict,
            bitrateKbps = bitrateKbps,
            sampleRateHz = sampleRateHz,
            bitDepth = bitDepth,
            codec = codec.uppercase(),
            decoderName = decoderName,
            resamplerActive = resamplerActive
        )
    }
}
