package com.music.bitchord.data.bounze

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class PiecewiseAlignedLrcBundle(
    val alignedLrcText: String,
    val originalTimestampsMs: LongArray,
    val alignedTimestampsMs: LongArray,
    val tempoScale: Float,
    val globalOffsetMs: Long,
    val sectionCount: Int,
    val confidence: Float
)

/**
 * 25ms Full-Song Piecewise Multi-Anchor Vocal-to-LRC Dynamic Time Warper.
 *
 * 1. Decodes the entire local/offline audio file (up to 8 minutes at 25ms resolution) using
 *    hardware MediaExtractor + MediaCodec, isolating center-panned lead vocals (280-3100 Hz)
 *    while suppressing sub-bass (<180 Hz), wide stereo instruments, and high-frequency cymbals.
 * 2. Solves global offset + tempo scale (a*t + b) across the entire song span.
 * 3. Segments the lyrics into musical sections (verses, choruses, bridges) and runs Viterbi
 *    Dynamic Programming so every section locks independently onto its true sung vocals.
 * 4. Performs per-line vocal-onset snapping (+-450ms at 25ms steps) while preserving strict
 *    monotonicity and enhanced <mm:ss.xx> word timestamps.
 */
object BounzePiecewiseVocalAligner {

    private const val BUCKET_MS = 25L
    private const val MAX_DECODE_MS = 480_000L // 8 minutes full-song coverage
    private const val MIN_DECODE_MS = 12_000L
    private const val MAX_CACHE = 96

    private val cache = ConcurrentHashMap<String, PiecewiseAlignedLrcBundle>()

    fun canAnalyzeUri(uriString: String?): Boolean {
        if (uriString.isNullOrBlank()) return false
        val low = uriString.trim().lowercase()
        return low.startsWith("content://") || low.startsWith("file://") || uriString.startsWith("/")
    }

    suspend fun alignFullSong(
        context: Context,
        trackId: String,
        uriString: String?,
        rawLrcText: String
    ): PiecewiseAlignedLrcBundle? = withContext(Dispatchers.IO) {
        if (trackId.isBlank() || !canAnalyzeUri(uriString) || rawLrcText.isBlank()) return@withContext null
        val parsed = LrcParser.parse(rawLrcText)
        if (!parsed.isSynced || parsed.lines.size < 4) return@withContext null

        val key = "v2_25ms|$trackId|${uriString.hashCode()}|${rawLrcText.hashCode()}|${rawLrcText.length}"
        cache[key]?.let { return@withContext it }

        val aligned = runCatching {
            val env = decodeFullVocalEnvelope(context, uriString!!) ?: return@runCatching null
            if (env.vocal.size < 400) return@runCatching null
            computePiecewiseAlignment(env, parsed)
        }.getOrNull() ?: return@withContext null

        if (cache.size >= MAX_CACHE) cache.clear()
        cache[key] = aligned
        aligned
    }

    fun remapCompanionLrc(
        companionLrcText: String,
        aligned: PiecewiseAlignedLrcBundle
    ): String {
        if (companionLrcText.isBlank()) return ""
        val parsed = LrcParser.parse(companionLrcText)
        if (!parsed.isSynced || parsed.lines.isEmpty() || aligned.originalTimestampsMs.isEmpty()) {
            return companionLrcText
        }
        val orig = aligned.originalTimestampsMs
        val warped = aligned.alignedTimestampsMs
        return buildString {
            parsed.lines.forEachIndexed { idx, line ->
                val targetTs = mapTimestampLinear(line.timestampMs, orig, warped, idx)
                append('[').append(LrcParser.formatTimestamp(targetTs)).append(']')
                append(line.text)
                append('\n')
            }
        }.trimEnd()
    }

    private fun mapTimestampLinear(
        tsMs: Long,
        orig: LongArray,
        warped: LongArray,
        hintIdx: Int
    ): Long {
        if (hintIdx in orig.indices && abs(orig[hintIdx] - tsMs) <= 250L) {
            return warped[hintIdx]
        }
        var bestIdx = 0
        var bestDist = Long.MAX_VALUE
        for (i in orig.indices) {
            val d = abs(orig[i] - tsMs)
            if (d < bestDist) {
                bestDist = d
                bestIdx = i
            }
        }
        if (bestDist <= 400L) return warped[bestIdx]
        val delta = warped[bestIdx] - orig[bestIdx]
        return (tsMs + delta).coerceAtLeast(0L)
    }

    private data class FullVocalEnvelope(
        val vocal: FloatArray,
        val onset: FloatArray,
        val silence: FloatArray,
        val durationMs: Long
    )

    private data class SectionSpan(
        val startLineIdx: Int,
        val endLineIdx: Int // exclusive
    )

    private fun computePiecewiseAlignment(
        env: FullVocalEnvelope,
        parsed: ParsedLyrics
    ): PiecewiseAlignedLrcBundle? {
        val lines = parsed.lines
        val n = lines.size
        val embOff = parsed.embeddedOffsetMs
        val origTs = LongArray(n) { (lines[it].timestampMs + embOff).coerceAtLeast(0L) }
        val lineDurs = LongArray(n) { i ->
            val nextTs = origTs.getOrNull(i + 1) ?: (origTs[i] + 3_600L)
            val wordCount = lines[i].text.trim().split(Regex("\\s+")).count { it.isNotBlank() }.coerceIn(1, 18)
            val estVocalDur = (wordCount * 350L + 420L).coerceIn(650L, 5_600L)
            min((nextTs - origTs[i]).coerceAtLeast(420L), estVocalDur)
        }

        // Stage 1: Coarse-to-fine global offset + tempo drift search
        val scales = floatArrayOf(0.980f, 0.988f, 0.994f, 0.997f, 1.0f, 1.003f, 1.006f, 1.012f, 1.020f)
        val zeroScore = scoreTransform(env, origTs, lineDurs, 1.0f, 0L)
        var bestScale = 1.0f
        var bestOffsetMs = 0L
        var bestGlobalScore = zeroScore

        for (sc in scales) {
            var off = -18_000L
            while (off <= 22_000L) {
                val s = scoreTransform(env, origTs, lineDurs, sc, off)
                val prior = (if (sc == 1.0f) 0.015f else 0f) - (abs(off) / 600_000f)
                if (s + prior > bestGlobalScore) {
                    bestGlobalScore = s + prior
                    bestScale = sc
                    bestOffsetMs = off
                }
                off += 150L
            }
        }
        val refineCenter = bestOffsetMs
        var fineOff = refineCenter - 250L
        while (fineOff <= refineCenter + 250L) {
            val s = scoreTransform(env, origTs, lineDurs, bestScale, fineOff)
            val prior = (if (bestScale == 1.0f) 0.015f else 0f) - (abs(fineOff) / 600_000f)
            if (s + prior > bestGlobalScore) {
                bestGlobalScore = s + prior
                bestOffsetMs = fineOff
            }
            fineOff += 25L
        }

        val rawBestScore = scoreTransform(env, origTs, lineDurs, bestScale, bestOffsetMs)
        val acceptGlobal = rawBestScore >= 0.24f && (rawBestScore - zeroScore) >= 0.040f
        val baseScale = if (acceptGlobal) bestScale else 1.0f
        val baseOffsetMs = if (acceptGlobal) bestOffsetMs else 0L

        val basePred = LongArray(n) { i ->
            ((origTs[i] * baseScale).toLong() + baseOffsetMs).coerceAtLeast(0L)
        }

        // Stage 2: Split song into natural musical sections (instrumental breaks >= 2.4s or every 6 lines)
        val sections = mutableListOf<SectionSpan>()
        var secStart = 0
        for (i in 1 until n) {
            val gap = origTs[i] - origTs[i - 1]
            val count = i - secStart
            if ((gap >= 2_400L && count >= 2) || count >= 6) {
                sections.add(SectionSpan(secStart, i))
                secStart = i
            }
        }
        if (secStart < n) sections.add(SectionSpan(secStart, n))

        // Viterbi DP over section shifts [-3200ms .. +3200ms] in 50ms steps (129 states)
        val stepMs = 50L
        val halfSteps = 64
        val numStates = halfSteps * 2 + 1
        val secCount = sections.size

        val dpScore = Array(secCount) { FloatArray(numStates) { -1e9f } }
        val dpBack = Array(secCount) { IntArray(numStates) { halfSteps } }

        for (sIdx in 0 until secCount) {
            val span = sections[sIdx]
            val emission = FloatArray(numStates)
            for (st in 0 until numStates) {
                val shiftMs = (st - halfSteps) * stepMs
                val rawE = scoreSection(env, basePred, lineDurs, span, shiftMs)
                val zeroPrior = -abs(shiftMs) / 22_000f
                emission[st] = rawE + zeroPrior
            }
            if (sIdx == 0) {
                for (st in 0 until numStates) dpScore[0][st] = emission[st]
            } else {
                val prevEnd = sections[sIdx - 1].endLineIdx - 1
                val curStart = span.startLineIdx
                val interSectionGap = origTs[curStart] - origTs[prevEnd]
                val smoothWeight = if (interSectionGap >= 3_200L) 0.000032f else 0.00011f
                for (st in 0 until numStates) {
                    var bestPrevVal = -1e9f
                    var bestPrevSt = halfSteps
                    for (pst in 0 until numStates) {
                        val diffMs = abs(st - pst) * stepMs
                        if (diffMs > 2_400L && interSectionGap < 3_200L) continue
                        val candidate = dpScore[sIdx - 1][pst] - diffMs * smoothWeight
                        if (candidate > bestPrevVal) {
                            bestPrevVal = candidate
                            bestPrevSt = pst
                        }
                    }
                    dpScore[sIdx][st] = bestPrevVal + emission[st]
                    dpBack[sIdx][st] = bestPrevSt
                }
            }
        }

        val sectionShiftsMs = LongArray(secCount)
        var bestLastSt = halfSteps
        var bestLastScore = -1e9f
        for (st in 0 until numStates) {
            if (dpScore[secCount - 1][st] > bestLastScore) {
                bestLastScore = dpScore[secCount - 1][st]
                bestLastSt = st
            }
        }
        var curSt = bestLastSt
        for (sIdx in secCount - 1 downTo 0) {
            sectionShiftsMs[sIdx] = (curSt - halfSteps) * stepMs
            curSt = dpBack[sIdx][curSt]
        }

        val sectionPred = LongArray(n)
        for (sIdx in 0 until secCount) {
            val span = sections[sIdx]
            val secShift = sectionShiftsMs[sIdx]
            val s0 = scoreSection(env, basePred, lineDurs, span, 0L)
            val sOpt = scoreSection(env, basePred, lineDurs, span, secShift)
            val appliedShift = if (sOpt >= 0.22f && (sOpt - s0) >= 0.035f) secShift else 0L
            for (i in span.startLineIdx until span.endLineIdx) {
                sectionPred[i] = (basePred[i] + appliedShift).coerceAtLeast(0L)
            }
        }

        // Stage 3: Per-line vocal-onset micro-locking (+-450ms at 25ms precision) with strict monotonicity
        val finalTs = LongArray(n)
        val maxIdx = env.vocal.size - 1
        for (i in 0 until n) {
            val pred = sectionPred[i]
            val predBucket = (pred / BUCKET_MS).toInt()
            var snapped = pred
            if (predBucket in 12..(maxIdx - 20)) {
                val baseLineScore = scoreSingleLineOnset(env, predBucket)
                var bestB = predBucket
                var bestS = baseLineScore
                val searchRadius = 18 // +-450ms at 25ms buckets
                for (d in -searchRadius..searchRadius) {
                    val b = predBucket + d
                    if (b !in 10..(maxIdx - 18)) continue
                    val cand = scoreSingleLineOnset(env, b) - abs(d) * 0.0055f
                    if (cand > bestS) {
                        bestS = cand
                        bestB = b
                    }
                }
                if (bestS >= baseLineScore + 0.065f && bestS >= 0.32f) {
                    snapped = bestB * BUCKET_MS
                }
            }
            if (i > 0 && snapped < finalTs[i - 1] + 200L) {
                snapped = finalTs[i - 1] + 200L
            }
            finalTs[i] = snapped.coerceAtLeast(0L)
        }

        // Reconstruct aligned LRC preserving all <mm:ss.xx> enhanced word timings
        val rebuilt = buildString {
            for (i in 0 until n) {
                val ln = lines[i]
                val origLineStart = origTs[i]
                val newLineStart = finalTs[i]

                val origSpan = if (i + 1 < n) (origTs[i + 1] - origLineStart).coerceAtLeast(400L) else 3_600L
                val newSpan = if (i + 1 < n) (finalTs[i + 1] - newLineStart).coerceAtLeast(400L) else origSpan
                val localRatio = (newSpan.toFloat() / origSpan.toFloat()).coerceIn(0.75f, 1.35f)

                append('[').append(LrcParser.formatTimestamp(newLineStart)).append(']')
                if (ln.words.isNotEmpty()) {
                    var prevWordTs = newLineStart
                    ln.words.forEach { w ->
                        val relMs = (w.timestampMs + embOff - origLineStart).coerceAtLeast(0L)
                        val warpedWordTs = (newLineStart + (relMs * localRatio).toLong()).coerceAtLeast(prevWordTs)
                        prevWordTs = warpedWordTs
                        append('<').append(LrcParser.formatTimestamp(warpedWordTs)).append('>')
                        append(w.text)
                    }
                } else {
                    append(ln.text)
                }
                append('\n')
            }
        }.trimEnd()

        val finalScore = scoreExactArray(env, finalTs, lineDurs)
        return PiecewiseAlignedLrcBundle(
            alignedLrcText = rebuilt,
            originalTimestampsMs = LongArray(n) { lines[it].timestampMs },
            alignedTimestampsMs = finalTs,
            tempoScale = baseScale,
            globalOffsetMs = baseOffsetMs,
            sectionCount = secCount,
            confidence = finalScore.coerceIn(0f, 1f)
        )
    }

    private fun scoreSingleLineOnset(env: FullVocalEnvelope, startBucket: Int): Float {
        // Lower vocal energy right before phrase (-225ms..-25ms) -> sharp attack (0..+50ms) -> sustained vocal (+25ms..+400ms)
        var preSum = 0f
        for (k in 1..8) preSum += env.vocal[startBucket - k]
        val preAvg = preSum / 8f

        val onsetPeak = max(env.onset[startBucket], max(env.onset[startBucket + 1], env.onset[startBucket - 1]))

        var postSum = 0f
        for (k in 0..15) postSum += env.vocal[startBucket + k]
        val postAvg = postSum / 16f

        val contrast = (postAvg - preAvg).coerceIn(-0.4f, 0.95f)
        return postAvg * 0.44f + onsetPeak * 0.36f + contrast * 0.38f
    }

    private fun scoreTransform(
        env: FullVocalEnvelope,
        origTs: LongArray,
        lineDurs: LongArray,
        scale: Float,
        offsetMs: Long
    ): Float {
        val len = env.vocal.size
        var acc = 0f
        var count = 0
        for (i in origTs.indices) {
            val stMs = (origTs[i] * scale).toLong() + offsetMs
            if (stMs < 0L) continue
            val b = (stMs / BUCKET_MS).toInt()
            if (b !in 4 until (len - 12)) continue
            val durBuckets = (lineDurs[i] / BUCKET_MS).toInt().coerceIn(8, 180)
            val endB = min(len - 1, b + durBuckets)
            var vSum = 0f
            for (k in b until endB) vSum += env.vocal[k]
            val vAvg = vSum / max(1, endB - b)
            val onsetHit = max(env.onset[b], max(env.onset[b + 1], env.onset[b - 1]))
            val preQuiet = env.silence[max(0, b - 4)]
            acc += vAvg * 0.56f + onsetHit * 0.28f + preQuiet * 0.16f
            count++
        }
        return if (count >= 3) acc / count else 0f
    }

    private fun scoreSection(
        env: FullVocalEnvelope,
        basePred: LongArray,
        lineDurs: LongArray,
        span: SectionSpan,
        shiftMs: Long
    ): Float {
        val len = env.vocal.size
        var acc = 0f
        var count = 0
        for (i in span.startLineIdx until span.endLineIdx) {
            val stMs = basePred[i] + shiftMs
            if (stMs < 0L) continue
            val b = (stMs / BUCKET_MS).toInt()
            if (b !in 4 until (len - 12)) continue
            val durBuckets = (lineDurs[i] / BUCKET_MS).toInt().coerceIn(8, 180)
            val endB = min(len - 1, b + durBuckets)
            var vSum = 0f
            for (k in b until endB) vSum += env.vocal[k]
            val vAvg = vSum / max(1, endB - b)
            val onsetHit = max(env.onset[b], max(env.onset[b + 1], env.onset[b - 1]))
            val preDip = (vAvg - env.vocal[max(0, b - 4)]).coerceIn(-0.3f, 0.85f)
            acc += vAvg * 0.50f + onsetHit * 0.30f + preDip * 0.20f
            count++
        }
        return if (count >= 1) acc / count else 0f
    }

    private fun scoreExactArray(
        env: FullVocalEnvelope,
        tsArr: LongArray,
        lineDurs: LongArray
    ): Float {
        val len = env.vocal.size
        var acc = 0f
        var count = 0
        for (i in tsArr.indices) {
            val b = (tsArr[i] / BUCKET_MS).toInt()
            if (b !in 4 until (len - 12)) continue
            val durBuckets = (lineDurs[i] / BUCKET_MS).toInt().coerceIn(8, 180)
            val endB = min(len - 1, b + durBuckets)
            var vSum = 0f
            for (k in b until endB) vSum += env.vocal[k]
            val vAvg = vSum / max(1, endB - b)
            val onsetHit = max(env.onset[b], env.onset[b + 1])
            acc += vAvg * 0.62f + onsetHit * 0.38f
            count++
        }
        return if (count >= 3) acc / count else 0f
    }

    private fun decodeFullVocalEnvelope(context: Context, uriString: String): FullVocalEnvelope? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            when {
                uriString.startsWith("content://", ignoreCase = true) -> {
                    extractor.setDataSource(context, Uri.parse(uriString), null)
                }
                uriString.startsWith("file://", ignoreCase = true) -> {
                    val path = Uri.parse(uriString).path ?: return null
                    if (!File(path).exists()) return null
                    extractor.setDataSource(path)
                }
                else -> {
                    if (!File(uriString).exists()) return null
                    extractor.setDataSource(uriString)
                }
            }

            var audioTrackIdx = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIdx = i
                    format = fmt
                    break
                }
            }
            if (audioTrackIdx < 0 || format == null) return null

            extractor.selectTrack(audioTrackIdx)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            var sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) format.getInteger(MediaFormat.KEY_SAMPLE_RATE) else 44100
            var channels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) format.getInteger(MediaFormat.KEY_CHANNEL_COUNT) else 2
            val trackDurUs = if (format.containsKey(MediaFormat.KEY_DURATION)) format.getLong(MediaFormat.KEY_DURATION) else 0L
            val targetDurMs = if (trackDurUs > 0L) min(trackDurUs / 1000L, MAX_DECODE_MS) else MAX_DECODE_MS
            if (targetDurMs < MIN_DECODE_MS) return null

            val bucketCount = ((targetDurMs / BUCKET_MS).toInt() + 8).coerceIn(480, 19_500)
            val vocalSumSq = DoubleArray(bucketCount)
            val bassSumSq = DoubleArray(bucketCount)
            val sideSumSq = DoubleArray(bucketCount)
            val highSumSq = DoubleArray(bucketCount)
            val counts = IntArray(bucketCount)

            // 2nd-order Butterworth bandpass for lead vocal formants (~280 Hz - 3,100 Hz)
            // + lowpass (< 180 Hz) for kick/bass rejection + highpass diff (> 5 kHz) for cymbal/hi-hat rejection
            var bpB0 = 0.0; var bpB1 = 0.0; var bpB2 = 0.0; var bpA1 = 0.0; var bpA2 = 0.0
            var lpAlpha = 0.025
            fun updateCoeffs(sr: Int) {
                val fs = sr.coerceIn(8000, 192000).toDouble()
                val f0 = 1150.0
                val q = 0.65
                val w0 = 2.0 * PI * f0 / fs
                val alpha = sin(w0) / (2.0 * q)
                val a0 = 1.0 + alpha
                bpB0 = alpha / a0
                bpB1 = 0.0
                bpB2 = -alpha / a0
                bpA1 = (-2.0 * cos(w0)) / a0
                bpA2 = (1.0 - alpha) / a0
                val rc = 1.0 / (2.0 * PI * 180.0)
                val dt = 1.0 / fs
                lpAlpha = dt / (rc + dt)
            }
            updateCoeffs(sampleRate)

            var x1 = 0.0; var x2 = 0.0; var y1 = 0.0; var y2 = 0.0
            var bassLp = 0.0
            var prevMid = 0.0

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val info = MediaCodec.BufferInfo()
            var inputEos = false
            var outputEos = false
            var decodedFrames = 0L
            val maxFrames = (targetDurMs * sampleRate) / 1000L

            while (!outputEos && decodedFrames < maxFrames) {
                if (!inputEos) {
                    val inIdx = codec.dequeueInputBuffer(8_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val sz = extractor.readSampleData(inBuf, 0)
                            if (sz < 0 || extractor.sampleTime > targetDurMs * 1000L) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputEos = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, sz, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(info, 8_000L)
                when {
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            val totalShorts = shortBuf.remaining()
                            val ch = channels.coerceIn(1, 8)
                            val frameStep = if (sampleRate >= 44100) 2 else 1
                            var idx = 0
                            while (idx + ch <= totalShorts && decodedFrames < maxFrames) {
                                val l = shortBuf.get(idx) / 32768.0
                                val r = if (ch >= 2) shortBuf.get(idx + 1) / 32768.0 else l
                                val mid = 0.5 * (l + r)
                                val side = 0.5 * (l - r)
                                val high = mid - prevMid
                                prevMid = mid

                                val bp = bpB0 * mid + bpB1 * x1 + bpB2 * x2 - bpA1 * y1 - bpA2 * y2
                                x2 = x1; x1 = mid; y2 = y1; y1 = bp
                                bassLp += lpAlpha * (mid - bassLp)

                                val bIdx = ((decodedFrames * 1000L) / (sampleRate.toLong() * BUCKET_MS)).toInt()
                                if (bIdx in 0 until bucketCount) {
                                    vocalSumSq[bIdx] += bp * bp
                                    bassSumSq[bIdx] += bassLp * bassLp
                                    sideSumSq[bIdx] += side * side
                                    highSumSq[bIdx] += high * high
                                    counts[bIdx]++
                                }

                                idx += ch * frameStep
                                decodedFrames += frameStep
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputEos = true
                        }
                    }
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val newFmt = codec.outputFormat
                        if (newFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = newFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                            updateCoeffs(sampleRate)
                        }
                        if (newFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channels = newFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                    }
                }
            }

            var actualBuckets = 0
            for (i in bucketCount - 1 downTo 0) {
                if (counts[i] > 0) {
                    actualBuckets = i + 1
                    break
                }
            }
            if (actualBuckets < 400) return null

            val rawVocal = FloatArray(actualBuckets)
            var peakVocal = 1e-5f
            for (i in 0 until actualBuckets) {
                val c = counts[i].coerceAtLeast(1)
                val vRms = sqrt(vocalSumSq[i] / c).toFloat()
                val bRms = sqrt(bassSumSq[i] / c).toFloat()
                val sRms = sqrt(sideSumSq[i] / c).toFloat()
                val hRms = sqrt(highSumSq[i] / c).toFloat()
                // Center-panned vocal dominance: suppress kicks, wide stereo synths, and hi-hats/cymbals
                val isolated = (vRms - 0.32f * sRms).coerceAtLeast(0f)
                val tonalMask = (vRms / (vRms + 0.50f * bRms + 0.35f * hRms + 1e-4f)).coerceIn(0.22f, 1.0f)
                val v = isolated * tonalMask
                rawVocal[i] = v
                if (v > peakVocal) peakVocal = v
            }

            // Local dynamic gain + log compression so quiet intros and loud choruses both lock crisply
            val vocal = FloatArray(actualBuckets)
            val onset = FloatArray(actualBuckets)
            val silence = FloatArray(actualBuckets)
            val invPeak = 1f / peakVocal

            for (i in 0 until actualBuckets) {
                val norm = (rawVocal[i] * invPeak).coerceIn(0f, 1f)
                vocal[i] = sqrt(norm)
            }
            for (i in 2 until actualBuckets) {
                val diff = (vocal[i] - 0.5f * (vocal[i - 1] + vocal[i - 2])).coerceAtLeast(0f)
                onset[i] = (diff * 2.8f).coerceIn(0f, 1f)
                silence[i] = (1f - vocal[i] * 1.45f).coerceIn(0f, 1f)
            }
            FullVocalEnvelope(vocal, onset, silence, actualBuckets * BUCKET_MS)
        } catch (_: Exception) {
            null
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }
}
