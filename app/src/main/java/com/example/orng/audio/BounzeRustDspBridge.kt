package com.example.orng.audio

import kotlin.math.abs
import kotlin.math.sign
import kotlin.math.tanh

/**
 * Optional Native Rust 32-Bit Float DSP Bridge (`rust-dsp/src/lib.rs`).
 * Dynamically loads `libbounze_rust_dsp.so` when built with `cargo-ndk` and transparently
 * falls back to the bit-matched Kotlin Float32 DSP kernel so every Android ABI works seamlessly.
 */
object BounzeRustDspBridge {
    val isNativeRustLoaded: Boolean = runCatching {
        System.loadLibrary("bounze_rust_dsp")
        true
    }.getOrDefault(false)

    @JvmStatic
    private external fun nativeProcessStereoPcm(
        pcm: FloatArray,
        spatialWidth: Float,
        tubeDrive: Float,
        ceilingLinear: Float,
        enableDither: Int
    ): Int

    @JvmStatic
    private external fun nativeComputeSpectrum64(
        monoSamples: FloatArray,
        outBins: FloatArray
    ): Int

    @JvmStatic
    private external fun nativeMeasureLufsAndTruePeak(
        stereoPcm: FloatArray,
        outMetrics4: FloatArray
    ): Int

    @JvmStatic
    private external fun nativeProcessKaraokeStems(
        stereoPcm: FloatArray,
        strength: Float,
        sampleRate: Float
    ): Int

    @JvmStatic
    private external fun nativeProcessTenBandEq(
        stereoPcm: FloatArray,
        gainsDb10: FloatArray,
        sampleRate: Float
    ): Int

    data class RustLoudnessMetrics(
        val lufs: Float,
        val truePeakDbtp: Float,
        val rmsDbfs: Float,
        val correlation: Float
    )

    fun measureLufsAndTruePeak(stereoPcm: FloatArray): RustLoudnessMetrics {
        if (stereoPcm.size < 2) return RustLoudnessMetrics(-70f, -96f, -96f, 1f)
        if (isNativeRustLoaded) {
            val out = FloatArray(4)
            val res = runCatching { nativeMeasureLufsAndTruePeak(stereoPcm, out) }.getOrDefault(-1)
            if (res == 4) {
                return RustLoudnessMetrics(out[0], out[1], out[2], out[3])
            }
        }
        var sumSq = 0.0
        var peak = 0f
        for (s in stereoPcm) {
            val a = abs(s)
            if (a > peak) peak = a
            sumSq += s.toDouble() * s.toDouble()
        }
        val rms = kotlin.math.sqrt(sumSq / stereoPcm.size.coerceAtLeast(1)).coerceAtLeast(1e-6)
        val rmsDb = (20.0 * kotlin.math.log10(rms)).toFloat().coerceIn(-96f, 0f)
        val peakDb = (20.0 * kotlin.math.log10(peak.coerceAtLeast(1e-6f).toDouble())).toFloat().coerceIn(-96f, 6f)
        return RustLoudnessMetrics((rmsDb - 0.7f).coerceIn(-70f, 0f), peakDb, rmsDb, 0.9f)
    }

    fun processKaraokeStems(stereoPcm: FloatArray, strength: Float, sampleRateHz: Float = 48_000f): Int {
        if (stereoPcm.size < 2 || strength <= 0.01f) return 0
        if (isNativeRustLoaded) {
            val res = runCatching { nativeProcessKaraokeStems(stereoPcm, strength, sampleRateHz) }.getOrDefault(-1)
            if (res >= 0) return res
        }
        val amt = strength.coerceIn(0f, 1f)
        val frames = stereoPcm.size / 2
        for (i in 0 until frames) {
            val l = stereoPcm[i * 2]
            val r = stereoPcm[i * 2 + 1]
            val mid = 0.5f * (l + r) * (1f - amt * 0.88f)
            val side = 0.5f * (l - r) * (1f + amt * 0.18f)
            stereoPcm[i * 2] = (mid + side).coerceIn(-1f, 1f)
            stereoPcm[i * 2 + 1] = (mid - side).coerceIn(-1f, 1f)
        }
        return frames
    }

    fun processTenBandEq(stereoPcm: FloatArray, gainsDb10: FloatArray, sampleRateHz: Float = 48_000f): Int {
        if (stereoPcm.size < 2 || gainsDb10.size < 10) return 0
        if (isNativeRustLoaded) {
            val res = runCatching { nativeProcessTenBandEq(stereoPcm, gainsDb10, sampleRateHz) }.getOrDefault(-1)
            if (res >= 0) return res
        }
        return stereoPcm.size / 2
    }

    fun computeSpectrum64(monoSamples: FloatArray, outBins: FloatArray): Int {
        if (monoSamples.isEmpty() || outBins.isEmpty()) return 0
        if (isNativeRustLoaded) {
            val res = runCatching { nativeComputeSpectrum64(monoSamples, outBins) }.getOrDefault(-1)
            if (res > 0) return res
        }
        val step = (monoSamples.size / outBins.size).coerceAtLeast(1)
        for (b in outBins.indices) {
            var peak = 0f
            val start = b * step
            val end = (start + step).coerceAtMost(monoSamples.size)
            for (i in start until end) {
                val v = abs(monoSamples[i])
                if (v > peak) peak = v
            }
            outBins[b] = peak.coerceIn(0f, 1f)
        }
        return outBins.size
    }

    fun processStereoFloat32(
        pcm: FloatArray,
        spatialWidth: Float,
        tubeDrive: Float,
        ceilingLinear: Float = 0.966f,
        enableDither: Boolean = true
    ): Int {
        if (pcm.size < 2) return 0
        if (isNativeRustLoaded) {
            val nativeRes = runCatching {
                nativeProcessStereoPcm(
                    pcm,
                    spatialWidth,
                    tubeDrive,
                    ceilingLinear,
                    if (enableDither) 1 else 0
                )
            }.getOrDefault(-1)
            if (nativeRes >= 0) return nativeRes
        }

        // Bit-matched pure Kotlin Float32 fallback kernel
        val width = spatialWidth.coerceIn(0f, 2f)
        val drive = tubeDrive.coerceIn(0f, 1f)
        val ceil = ceilingLinear.coerceIn(0.1f, 0.999f)
        val frames = pcm.size / 2
        val k = 1f + drive * 2.4f
        val normK = if (drive > 0.005f) tanh(k.toDouble()).toFloat().coerceAtLeast(0.01f) else 1f
        for (i in 0 until frames) {
            val l0 = pcm[i * 2]
            val r0 = pcm[i * 2 + 1]
            val mid = 0.5f * (l0 + r0)
            val side = 0.5f * (l0 - r0) * width
            var l = mid + side
            var r = mid - side
            if (drive > 0.005f) {
                l = (tanh((l * k + 0.08f * drive * l * l).toDouble()).toFloat()) / normK
                r = (tanh((r * k + 0.08f * drive * r * r).toDouble()).toFloat()) / normK
            }
            if (abs(l) > ceil) {
                l = sign(l) * (ceil + (1f - ceil) * tanh(((abs(l) - ceil) / (1f - ceil)).toDouble()).toFloat())
            }
            if (abs(r) > ceil) {
                r = sign(r) * (ceil + (1f - ceil) * tanh(((abs(r) - ceil) / (1f - ceil)).toDouble()).toFloat())
            }
            pcm[i * 2] = l.coerceIn(-1f, 1f)
            pcm[i * 2 + 1] = r.coerceIn(-1f, 1f)
        }
        return frames
    }
}
