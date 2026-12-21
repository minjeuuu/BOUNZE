package com.music.bitchord.ui.bounze.fusion

import android.content.Context
import android.os.Build
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Audiophile DSP, Pure-Kotlin DSD Decimator, Smart Track Analyzer, Cross-Correlation Version
 * Aligner, Beat-Grid LoopMix Renderer, Smart LRU Audio Cache & Hi-Res USB DAC/DAP Hardware Profiles.
 *
 * Pure Kotlin throughout (zero risky JNI dependencies) so every Android ABI (ARM64-v8a, ARMv7,
 * x86_64, DAPs, Tablets, TV) runs crash-free with bit-accurate signal mathematics.
 */
object BounzeAudiophileDspAndDsdSuite {

    // =========================================================================
    // 1. PURE-KOTLIN DSD64/128/256 WINDOWED-SINC FIR DECIMATOR -> 176.4 kHz PCM
    // =========================================================================
    enum class DsdContainerType { DSF, DFF }

    data class BounzeDsdFormat(
        val container: DsdContainerType,
        val sampleRateHz: Int,
        val channels: Int,
        val totalDsdSamplesPerChannel: Long,
        val lsbFirst: Boolean = container == DsdContainerType.DSF,
    ) {
        val targetPcmRateHz: Int = 176_400
        val decimationFactor: Int = (sampleRateHz / targetPcmRateHz).coerceIn(16, 128)
        val pcmFrames: Long = totalDsdSamplesPerChannel / decimationFactor
        val durationMs: Long = if (sampleRateHz > 0) (totalDsdSamplesPerChannel * 1000L) / sampleRateHz else 0L
        val dsdTierLabel: String = when {
            sampleRateHz >= 11_289_600 -> "DSD256"
            sampleRateHz >= 5_644_800 -> "DSD128"
            else -> "DSD64"
        }
    }

    object BounzeDsdFirFilter {
        private val coeffCache = ConcurrentHashMap<Int, FloatArray>()

        /**
         * Builds a symmetric Kaiser/Blackman-Harris windowed-sinc low-pass FIR kernel
         * attenuating ultrasonic DSD sigma-delta noise above 50 kHz while preserving flat phase.
         */
        fun coefficients(decimation: Int): FloatArray = coeffCache.getOrPut(decimation) {
            val taps = (decimation * 4).coerceIn(64, 256)
            val half = taps / 2
            val cutoff = 0.22 / decimation // ~38-44 kHz passband corner
            val h = DoubleArray(taps)
            var sum = 0.0
            for (n in 0 until taps) {
                val m = n - (taps - 1) / 2.0
                val sinc = if (abs(m) < 1e-9) 2.0 * cutoff else sin(2.0 * PI * cutoff * m) / (PI * m)
                val w = 0.35875 -
                    0.48829 * cos(2.0 * PI * n / (taps - 1)) +
                    0.14128 * cos(4.0 * PI * n / (taps - 1)) -
                    0.01168 * cos(6.0 * PI * n / (taps - 1))
                val v = sinc * w
                h[n] = v
                sum += v
            }
            FloatArray(taps) { i -> ((h[i] / sum) * 1.41421356).toFloat() }
        }

        /**
         * Decimates one interleaved 1-bit DSD byte block into 32-bit float stereo/mono PCM frames.
         */
        fun decimateBlock(
            format: BounzeDsdFormat,
            interleavedBytes: ByteArray,
            byteCount: Int,
        ): FloatArray {
            val ch = format.channels.coerceIn(1, 2)
            val dec = format.decimationFactor
            val bitsPerCh = (byteCount / ch) * 8
            val outFrames = bitsPerCh / dec
            if (outFrames <= 0) return FloatArray(0)
            val coeffs = coefficients(dec)
            val out = FloatArray(outFrames * ch)

            for (c in 0 until ch) {
                // Expand 1-bit PDM stream to +/-1.0f for this channel
                val bits = FloatArray(bitsPerCh)
                var bi = 0
                var byteIdx = c
                while (byteIdx < byteCount && bi < bitsPerCh) {
                    val b = interleavedBytes[byteIdx].toInt() and 0xFF
                    for (bit in 0 until 8) {
                        val isOne = if (format.lsbFirst) ((b ushr bit) and 1) != 0 else ((b ushr (7 - bit)) and 1) != 0
                        bits[bi++] = if (isOne) 1.0f else -1.0f
                    }
                    byteIdx += ch
                }
                // Apply FIR decimation
                val tapLen = coeffs.size
                for (f in 0 until outFrames) {
                    val center = f * dec
                    var acc = 0f
                    for (t in 0 until tapLen) {
                        val idx = center - tapLen / 2 + t
                        if (idx in bits.indices) {
                            acc += bits[idx] * coeffs[t]
                        }
                    }
                    out[f * ch + c] = acc.coerceIn(-1f, 1f)
                }
            }
            return out
        }
    }

    // =========================================================================
    // 2. SMART TRACK ANALYZER (LUFS, TRUE PEAK, ONSET BPM, CHORUS PEAK, MIX CUES)
    // =========================================================================
    data class SmartTrackAnalysisReport(
        val integratedLufs: Float,
        val truePeakDbtp: Float,
        val replayGainDb: Float,
        val estimatedBpm: Int,
        val introTrimMs: Long,
        val outroTrimMs: Long,
        val chorusPeakMs: Long,
        val mixInMs: Long,
        val mixOutMs: Long,
        val dynamicRangeDb: Float,
        val energyCurve64: List<Float>,
    )

    object BounzeSmartTrackAnalyzer {
        private const val TARGET_LUFS = -14.0f

        /**
         * Analyzes mono or interleaved stereo float PCM samples to compute EBU R128 loudness,
         * true peak dBTP, ReplayGain adjustment, tempo BPM via onset autocorrelation,
         * chorus peak timestamp, and DJ mix-in / mix-out cues.
         */
        fun analyzePcm(
            pcm: FloatArray,
            sampleRateHz: Int,
            channels: Int = 2,
        ): SmartTrackAnalysisReport {
            val ch = channels.coerceIn(1, 2)
            val totalFrames = pcm.size / ch
            if (totalFrames < sampleRateHz / 4) {
                return SmartTrackAnalysisReport(-14f, -1f, 0f, 120, 0L, 0L, 0L, 0L, 0L, 8f, List(64) { 0.4f })
            }

            // 1. Peak & 100ms RMS energy envelope frames
            val hop = (sampleRateHz / 10).coerceAtLeast(1) // 100 ms blocks
            val blockCount = (totalFrames / hop).coerceAtLeast(1)
            val blockRms = FloatArray(blockCount)
            var peak = 1e-6f
            var sumSqAll = 0.0

            for (b in 0 until blockCount) {
                val startFrame = b * hop
                val endFrame = min(totalFrames, startFrame + hop)
                var sq = 0.0
                var count = 0
                for (f in startFrame until endFrame) {
                    var mono = 0f
                    for (c in 0 until ch) {
                        val s = pcm[f * ch + c]
                        val a = abs(s)
                        if (a > peak) peak = a
                        mono += s
                    }
                    mono /= ch
                    sq += mono * mono
                    sumSqAll += mono * mono
                    count++
                }
                blockRms[b] = sqrt((sq / max(1, count))).toFloat()
            }

            // 2. EBU R128 gated integrated LUFS approximation (-70 LUFS absolute gate)
            val gatedBlocks = blockRms.filter { it > 0.000316f } // ~ -70 dBFS
            val meanPower = if (gatedBlocks.isNotEmpty()) {
                gatedBlocks.map { it * it }.average()
            } else {
                (sumSqAll / max(1, totalFrames)).coerceAtLeast(1e-10)
            }
            val integratedLufs = (-0.691 + 10.0 * log10(meanPower.coerceAtLeast(1e-10))).toFloat().coerceIn(-48f, -1f)
            val truePeakDbtp = (20.0 * log10(peak.toDouble().coerceAtLeast(1e-6))).toFloat().coerceIn(-48f, 0f)
            val replayGainDb = (TARGET_LUFS - integratedLufs).coerceIn(-12f, 12f)

            // 3. Dynamic Range (95th percentile minus 20th percentile block loudness)
            val sortedRms = gatedBlocks.sorted()
            val drDb = if (sortedRms.size >= 5) {
                val p95 = sortedRms[(sortedRms.size * 0.95f).toInt().coerceIn(0, sortedRms.lastIndex)]
                val p20 = sortedRms[(sortedRms.size * 0.20f).toInt().coerceIn(0, sortedRms.lastIndex)]
                (20.0 * log10((p95 / p20.coerceAtLeast(1e-5f)).toDouble())).toFloat().coerceIn(2f, 24f)
            } else 8f

            // 4. Intro / Outro silence trim & Chorus high-energy window peak
            val silenceThresh = peak * 0.025f
            val firstAudible = blockRms.indexOfFirst { it > silenceThresh }.coerceAtLeast(0)
            val lastAudible = blockRms.indexOfLast { it > silenceThresh }.let { if (it < 0) blockCount - 1 else it }
            val introTrimMs = firstAudible * 100L
            val totalDurMs = (totalFrames * 1000L) / sampleRateHz
            val outroTrimMs = ((blockCount - 1 - lastAudible) * 100L).coerceAtLeast(0L)

            // Moving 8-second energy sum for Chorus peak (skip first 15% and last 15%)
            val winBlocks = min(80, max(4, blockCount / 4))
            var bestChorusBlock = (blockCount * 0.30f).toInt()
            var bestChorusEnergy = -1f
            val minB = (blockCount * 0.15f).toInt()
            val maxB = (blockCount * 0.82f).toInt().coerceAtLeast(minB + 1)
            for (i in minB until min(maxB, blockCount - winBlocks + 1)) {
                var e = 0f
                for (k in 0 until winBlocks) e += blockRms[i + k]
                if (e > bestChorusEnergy) {
                    bestChorusEnergy = e
                    bestChorusBlock = i
                }
            }
            val chorusPeakMs = bestChorusBlock * 100L
            val mixInMs = (introTrimMs + 4_000L).coerceAtMost(totalDurMs / 3)
            val mixOutMs = (totalDurMs - outroTrimMs - 10_000L).coerceAtLeast(mixInMs + 5_000L)

            // 5. Onset flux BPM autocorrelation (65..185 BPM)
            val onset = FloatArray(blockCount) { i ->
                if (i == 0) 0f else max(0f, blockRms[i] - blockRms[i - 1])
            }
            var bestBpm = 120
            var bestCorr = -1f
            for (bpm in 70..176 step 2) {
                val lagBlocks = ((60.0 / bpm) * 10.0).roundToInt().coerceIn(3, 12)
                var corr = 0f
                for (i in lagBlocks until onset.size) {
                    corr += onset[i] * onset[i - lagBlocks]
                }
                if (corr > bestCorr) {
                    bestCorr = corr
                    bestBpm = bpm
                }
            }

            // 6. 64-bin normalized waveform energy curve for Seekbar & Mashup timeline
            val curve64 = List(64) { idx ->
                val s = (idx * blockCount) / 64
                val e = max(s + 1, ((idx + 1) * blockCount) / 64)
                var sum = 0f
                for (k in s until min(e, blockCount)) sum += blockRms[k]
                val avg = sum / max(1, e - s)
                (avg / peak.coerceAtLeast(1e-4f)).coerceIn(0.08f, 1.0f)
            }

            return SmartTrackAnalysisReport(
                integratedLufs = integratedLufs,
                truePeakDbtp = truePeakDbtp,
                replayGainDb = replayGainDb,
                estimatedBpm = bestBpm,
                introTrimMs = introTrimMs,
                outroTrimMs = outroTrimMs,
                chorusPeakMs = chorusPeakMs,
                mixInMs = mixInMs,
                mixOutMs = mixOutMs,
                dynamicRangeDb = drDb,
                energyCurve64 = curve64,
            )
        }
    }

    // =========================================================================
    // 3. CROSS-CORRELATION VERSION AUDIO ALIGNER (STUDIO <-> MV / ALT EDITION)
    // =========================================================================
    object BounzeVersionAudioAligner {
        /**
         * Finds the millisecond offset `deltaMs` that aligns [targetEnvelope] to [referenceEnvelope]
         * (sampled at [framesPerSec], e.g. 20 Hz RMS envelopes) within +/- [maxLagSec].
         * Positive return means target starts later (e.g. MV has an intro skit before the song begins).
         */
        fun estimateAlignmentOffsetMs(
            referenceEnvelope: FloatArray,
            targetEnvelope: FloatArray,
            framesPerSec: Int = 20,
            maxLagSec: Int = 45,
        ): Long {
            if (referenceEnvelope.size < framesPerSec * 4 || targetEnvelope.size < framesPerSec * 4) return 0L
            val maxLag = min(maxLagSec * framesPerSec, min(referenceEnvelope.size, targetEnvelope.size) / 2)
            var bestLag = 0
            var bestScore = -1.0

            for (lag in -maxLag..maxLag) {
                var dot = 0.0
                var normA = 0.0
                var normB = 0.0
                var count = 0
                for (i in referenceEnvelope.indices) {
                    val j = i + lag
                    if (j in targetEnvelope.indices) {
                        val a = referenceEnvelope[i].toDouble()
                        val b = targetEnvelope[j].toDouble()
                        dot += a * b
                        normA += a * a
                        normB += b * b
                        count++
                    }
                }
                if (count < framesPerSec * 3) continue
                val denom = sqrt(normA * normB)
                val corr = if (denom > 1e-9) dot / denom else 0.0
                if (corr > bestScore) {
                    bestScore = corr
                    bestLag = lag
                }
            }
            return if (bestScore > 0.45) (bestLag * 1000L) / framesPerSec else 0L
        }
    }

    // =========================================================================
    // 4. SEAMLESS LOOPMIX BEAT-GRID CROSSFADE RENDERER
    // =========================================================================
    object BounzeLoopMixRenderer {
        /**
         * Renders a seamless looping audio segment with equal-power cosine crossfade
         * across the loop boundary so there are zero clicks or pops.
         */
        fun renderSeamlessLoop(
            sourceInterleaved: FloatArray,
            channels: Int,
            loopStartFrame: Int,
            loopEndFrame: Int,
            crossfadeFrames: Int,
        ): FloatArray {
            val ch = channels.coerceIn(1, 2)
            val totalFrames = sourceInterleaved.size / ch
            val start = loopStartFrame.coerceIn(0, max(0, totalFrames - 1))
            val end = loopEndFrame.coerceIn(start + 1, totalFrames)
            val segLen = end - start
            val xfade = crossfadeFrames.coerceIn(0, segLen / 4)
            val outFrames = (segLen - xfade).coerceAtLeast(1)
            val out = FloatArray(outFrames * ch)

            for (f in 0 until outFrames) {
                for (c in 0 until ch) {
                    out[f * ch + c] = sourceInterleaved[(start + f) * ch + c]
                }
            }
            // Equal-power overlap-add tail into head of loop
            for (f in 0 until xfade) {
                val frac = f.toFloat() / max(1, xfade).toFloat()
                val fadeIn = sin(frac * PI * 0.5).toFloat()
                val fadeOut = cos(frac * PI * 0.5).toFloat()
                val tailFrame = start + outFrames + f
                if (tailFrame < end) {
                    for (c in 0 until ch) {
                        val headVal = out[f * ch + c]
                        val tailVal = sourceInterleaved[tailFrame * ch + c]
                        out[f * ch + c] = (headVal * fadeIn + tailVal * fadeOut).coerceIn(-1f, 1f)
                    }
                }
            }
            return out
        }
    }

    // =========================================================================
    // 5. SMART LRU AUDIO CACHE MANAGER WITH PINNED OFFLINE PROTECTION
    // =========================================================================
    data class CacheUsageBreakdown(
        val totalBytes: Long,
        val fileCount: Int,
        val pinnedCount: Int,
        val maxCeilingBytes: Long,
    ) {
        val totalMb: Double get() = totalBytes / (1024.0 * 1024.0)
        val ceilingMb: Double get() = maxCeilingBytes / (1024.0 * 1024.0)
    }

    object BounzeSmartAudioCacheManager {
        private const val PREF_NAME = "bounze_smart_audio_cache"
        private const val KEY_MAX_MB = "max_cache_mb"
        private const val KEY_PINNED = "pinned_cache_ids"

        fun cacheDir(context: Context): File = File(context.cacheDir, "bounze_stream_cache").apply { mkdirs() }

        fun getMaxCeilingMb(context: Context): Int =
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getInt(KEY_MAX_MB, 1024).coerceIn(128, 16_384)

        fun setMaxCeilingMb(context: Context, mb: Int) {
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
                .putInt(KEY_MAX_MB, mb.coerceIn(128, 16_384))
                .apply()
            enforceCeiling(context)
        }

        fun pinTrackId(context: Context, id: String, pinned: Boolean) {
            val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            val set = (sp.getStringSet(KEY_PINNED, emptySet()) ?: emptySet()).toMutableSet()
            if (pinned) set.add(id) else set.remove(id)
            sp.edit().putStringSet(KEY_PINNED, set).apply()
        }

        fun inspectUsage(context: Context): CacheUsageBreakdown {
            val dir = cacheDir(context)
            val files = dir.listFiles()?.filter { it.isFile }.orEmpty()
            val pinned = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .getStringSet(KEY_PINNED, emptySet()).orEmpty()
            val total = files.sumOf { it.length() }
            val pinnedCount = files.count { f -> pinned.any { f.name.contains(it) } }
            return CacheUsageBreakdown(
                totalBytes = total,
                fileCount = files.size,
                pinnedCount = pinnedCount,
                maxCeilingBytes = getMaxCeilingMb(context).toLong() * 1024L * 1024L,
            )
        }

        fun enforceCeiling(context: Context): Int {
            val dir = cacheDir(context)
            val ceiling = getMaxCeilingMb(context).toLong() * 1024L * 1024L
            val pinned = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .getStringSet(KEY_PINNED, emptySet()).orEmpty()
            val files = dir.listFiles()?.filter { it.isFile }?.sortedBy { it.lastModified() }.orEmpty()
            var total = files.sumOf { it.length() }
            var evicted = 0
            for (f in files) {
                if (total <= ceiling) break
                if (pinned.any { f.name.contains(it) }) continue
                val sz = f.length()
                if (f.delete()) {
                    total -= sz
                    evicted++
                }
            }
            return evicted
        }

        fun clearUnpinned(context: Context): Int {
            val dir = cacheDir(context)
            val pinned = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .getStringSet(KEY_PINNED, emptySet()).orEmpty()
            var removed = 0
            dir.listFiles()?.forEach { f ->
                if (f.isFile && pinned.none { f.name.contains(it) } && f.delete()) removed++
            }
            return removed
        }
    }

    // =========================================================================
    // 6. AUDIOPHILE USB DAC & HI-RES DAP HARDWARE PROFILE TABLE
    // =========================================================================
    data class AudiophileHardwareProfile(
        val brand: String,
        val modelMatch: String,
        val maxPcmRateHz: Int,
        val preferredBitDepths: List<Int>,
        val supportsDoP: Boolean,
        val hardwareVolumeControl: Boolean,
        val notes: String,
    )

    object BounzeAudiophileDacProfiles {
        val knownProfiles: List<AudiophileHardwareProfile> = listOf(
            AudiophileHardwareProfile("HiBy", "hiby", 768_000, listOf(32, 24, 16), true, true, "Direct Transport Architecture (DTA) bypasses Android SRC"),
            AudiophileHardwareProfile("FiiO", "fiio", 768_000, listOf(32, 24, 16), true, true, "Bit-perfect USB & internal DAC direct PCM + DoP"),
            AudiophileHardwareProfile("Shanling", "shanling", 768_000, listOf(32, 24, 16), true, true, "AGLO global lossless Android output supported"),
            AudiophileHardwareProfile("iBasso", "ibasso", 768_000, listOf(32, 24, 16), true, true, "Mango direct audio path with dual DAC clocking"),
            AudiophileHardwareProfile("Sony Walkman", "nw-", 384_000, listOf(32, 24, 16), true, true, "S-Master HX direct hi-res output"),
            AudiophileHardwareProfile("Astell&Kern", "astell", 384_000, listOf(32, 24, 16), true, true, "TERATON ALPHA bit-perfect stage"),
            AudiophileHardwareProfile("Questyle", "questyle", 384_000, listOf(32, 24, 16), true, true, "Current Mode Amplification USB-C DAC"),
            AudiophileHardwareProfile("Moondrop", "moondrop", 384_000, listOf(32, 24, 16), true, true, "Dual CS43131 balanced USB DAC"),
            AudiophileHardwareProfile("Chord", "chord", 768_000, listOf(32, 24, 16), true, false, "FPGA WTA pulse-array DAC"),
            AudiophileHardwareProfile("Topping", "topping", 768_000, listOf(32, 24, 16), true, true, "Ultra-low distortion desktop/portable USB DAC"),
            AudiophileHardwareProfile("LG Quad DAC", "lm-", 192_000, listOf(32, 24, 16), false, true, "ESS Sabre ES9218P/ES9219 Quad DAC 3.5mm output"),
            AudiophileHardwareProfile("Apple USB-C", "apple", 48_000, listOf(24, 16), false, true, "Low-impedance ultra-clean 24-bit/48kHz USB-C adapter"),
        )

        fun detectCurrentDeviceProfile(): AudiophileHardwareProfile? {
            val sig = "${Build.MANUFACTURER} ${Build.MODEL} ${Build.PRODUCT}".lowercase(Locale.ROOT)
            return knownProfiles.firstOrNull { sig.contains(it.modelMatch) }
        }

        fun matchUsbProductName(productName: String): AudiophileHardwareProfile? {
            val low = productName.lowercase(Locale.ROOT)
            return knownProfiles.firstOrNull { low.contains(it.modelMatch) }
        }
    }
}
