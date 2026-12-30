package com.example.orng.audiofusion.playback.analysis

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.util.LruCache
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Full-Track Static Forensic Audio Analysis Engine for BOUNZE!.
 *
 * Decodes the entire audio track (local file, MediaStore content:// URI, or HTTP stream)
 * in a single fast background pass via MediaExtractor + MediaCodec, feeding every decoded PCM
 * sample into:
 * - [SpectrumMeter] (4096..16384-pt Blackman-Harris STFT -> 800x256 static full-song Spectrogram + 1024-pt Long-Term Spectrum)
 * - [ChannelMeter] (Peak dBFS, RMS dBFS, Pleasurize Dynamic Range DR, DC offset, clipped runs, overs)
 * - [TruePeakMeter] (ITU-R BS.1770-4 4x oversampled 48-tap polyphase True Peak dBTP + inter-sample overs)
 * - [LoudnessMeter] (ITU-R BS.1770-4 K-weighted Integrated LUFS, EBU R128 gating, LRA, full loudness curve)
 * - [FidelityCheck] (Genuine Lossless / Lossy Transcode / Upsampled Hi-Res / Lossy Stream verdict + brick-wall cutoff Hz + Mastering /100)
 * - [AnalysisStore] (Compressed disk cache so reopening a previously analyzed song is instant)
 */
object BounzeFullTrackAudioAnalyzer {

    sealed interface AnalysisState {
        val key: String

        data class Reading(
            override val key: String,
            val progress: Float,
            val decodedMs: Long,
            val totalMs: Long,
            val preview: ByteArray?,
        ) : AnalysisState

        data class Done(
            override val key: String,
            val report: AudioReport,
        ) : AnalysisState

        data class Failed(
            override val key: String,
            val reason: String,
        ) : AnalysisState
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val memoryCache = LruCache<String, AudioReport>(6)
    private var diskStore: AnalysisStore? = null
    private var activeJob: Job? = null

    private val _state = MutableStateFlow<AnalysisState?>(null)
    val state: StateFlow<AnalysisState?> = _state.asStateFlow()

    private val LosslessCodecs = setOf("FLAC", "ALAC", "WAV", "AIFF", "PCM", "APE", "WV", "DSD")

    private fun storeFor(context: Context): AnalysisStore {
        return diskStore ?: synchronized(this) {
            diskStore ?: AnalysisStore(context.applicationContext).also { diskStore = it }
        }
    }

    fun cacheKeyFor(trackId: String, uriString: String): String =
        "${trackId}_${uriString.hashCode()}"

    fun startAnalysis(
        context: Context,
        trackId: String,
        uriString: String,
        codecHint: String = "",
        durationMsHint: Long = 0L,
        forceRescan: Boolean = false,
    ) {
        val key = cacheKeyFor(trackId, uriString)
        val current = _state.value
        if (!forceRescan && current != null && current.key == key && (current is AnalysisState.Done || current is AnalysisState.Reading)) {
            return
        }

        if (!forceRescan) {
            memoryCache.get(key)?.let { cached ->
                _state.value = AnalysisState.Done(key, cached)
                return
            }
        }

        activeJob?.cancel()
        val appCtx = context.applicationContext
        activeJob = scope.launch {
            if (!forceRescan) {
                storeFor(appCtx).read(key)?.let { onDisk ->
                    memoryCache.put(key, onDisk)
                    _state.value = AnalysisState.Done(key, onDisk)
                    return@launch
                }
            }

            _state.value = AnalysisState.Reading(
                key = key,
                progress = 0.01f,
                decodedMs = 0L,
                totalMs = durationMsHint.coerceAtLeast(1L),
                preview = null,
            )

            try {
                val report = decodeAndAnalyzeWholeTrack(
                    context = appCtx,
                    uriString = uriString,
                    codecHint = codecHint,
                    durationMsHint = durationMsHint,
                    onProgress = { prog, decodedMs, totalMs, preview ->
                        _state.value = AnalysisState.Reading(
                            key = key,
                            progress = prog.coerceIn(0.01f, 0.99f),
                            decodedMs = decodedMs,
                            totalMs = totalMs,
                            preview = preview,
                        )
                    },
                    isStillActive = { isActive },
                )
                memoryCache.put(key, report)
                runCatching { storeFor(appCtx).write(key, report) }
                _state.value = AnalysisState.Done(key, report)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = AnalysisState.Failed(
                    key = key,
                    reason = e.message?.take(140) ?: "Unable to decode audio source for full-track spectrogram.",
                )
            }
        }
    }

    fun cancelActive() {
        activeJob?.cancel()
        activeJob = null
    }

    private fun resolveCodecLabel(mime: String, hint: String): String {
        val m = mime.lowercase()
        val h = hint.uppercase()
        return when {
            m.contains("flac") || h.contains("FLAC") -> "FLAC"
            m.contains("alac") || h.contains("ALAC") -> "ALAC"
            m.contains("opus") || h.contains("OPUS") -> "OPUS"
            m.contains("vorbis") || h.contains("OGG") -> "VORBIS"
            m.contains("mp4a") || m.contains("aac") || h.contains("AAC") || h.contains("M4A") -> "AAC"
            m.contains("mpeg") || h.contains("MP3") -> "MP3"
            m.contains("raw") || h.contains("WAV") || h.contains("PCM") -> "WAV"
            m.contains("eac3") || h.contains("ATMOS") -> "E-AC-3"
            h.isNotBlank() -> h
            else -> mime.substringAfter('/').uppercase().ifBlank { "PCM" }
        }
    }

    private fun decodeAndAnalyzeWholeTrack(
        context: Context,
        uriString: String,
        codecHint: String,
        durationMsHint: Long,
        onProgress: (Float, Long, Long, ByteArray?) -> Unit,
        isStillActive: () -> Boolean,
    ): AudioReport {
        val startedAt = SystemClock.elapsedRealtime()
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        var pass: WholeSongMeterPass? = null

        try {
            val trimmed = uriString.trim()
            if (trimmed.isBlank()) {
                throw IllegalArgumentException("No readable audio path for this track.")
            }
            var sizeBytes = -1L
            when {
                trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true) -> {
                    extractor.setDataSource(trimmed, mapOf("User-Agent" to "BOUNZE/1.3.0 (Android)"))
                }
                trimmed.startsWith("content://", true) -> {
                    val uri = Uri.parse(trimmed)
                    runCatching {
                        context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                            if (afd.length > 0L) sizeBytes = afd.length
                        }
                    }
                    extractor.setDataSource(context, uri, null)
                }
                trimmed.startsWith("file://", true) -> {
                    val path = Uri.parse(trimmed).path ?: trimmed.removePrefix("file://")
                    val f = File(path)
                    if (f.exists()) sizeBytes = f.length()
                    extractor.setDataSource(path)
                }
                else -> {
                    val f = File(trimmed)
                    if (f.exists()) sizeBytes = f.length()
                    extractor.setDataSource(trimmed)
                }
            }

            var audioTrackIdx = -1
            var trackFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIdx = i
                    trackFormat = fmt
                    break
                }
            }
            if (audioTrackIdx < 0 || trackFormat == null) {
                throw IllegalStateException("No audio track found in media source.")
            }
            extractor.selectTrack(audioTrackIdx)

            val mime = trackFormat.getString(MediaFormat.KEY_MIME).orEmpty()
            val sampleRate = if (trackFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                trackFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8_000)
            } else 44_100
            val channels = if (trackFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                trackFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 8)
            } else 2
            val durationUs = if (trackFormat.containsKey(MediaFormat.KEY_DURATION)) {
                trackFormat.getLong(MediaFormat.KEY_DURATION)
            } else durationMsHint * 1_000L
            val expectedDurationMs = (durationUs / 1_000L).coerceAtLeast(durationMsHint.coerceAtLeast(1_000L))
            val statedBitrate = if (trackFormat.containsKey(MediaFormat.KEY_BIT_RATE)) {
                trackFormat.getInteger(MediaFormat.KEY_BIT_RATE).takeIf { it > 0 }
            } else null
            val sourceBits = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && trackFormat.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                when (trackFormat.getInteger(MediaFormat.KEY_PCM_ENCODING)) {
                    AudioFormat.ENCODING_PCM_FLOAT -> 32
                    AudioFormat.ENCODING_PCM_24BIT_PACKED -> 24
                    AudioFormat.ENCODING_PCM_32BIT -> 32
                    AudioFormat.ENCODING_PCM_8BIT -> 8
                    else -> 16
                }
            } else null

            val codecLabel = resolveCodecLabel(mime, codecHint)
            val isLossless = codecLabel in LosslessCodecs
            val expectedFrames = (expectedDurationMs * sampleRate) / 1_000L

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(trackFormat, null, null, 0)
            codec.start()

            var activeSampleRate = sampleRate
            var activeChannels = channels
            var activeEncoding = AudioFormat.ENCODING_PCM_16BIT

            pass = WholeSongMeterPass(
                sampleRate = activeSampleRate,
                channels = activeChannels,
                codecName = codecLabel,
                mime = mime,
                sizeBytes = sizeBytes,
                statedBitrate = statedBitrate,
                sourceBits = sourceBits,
                decodedEncoding = activeEncoding,
                lossless = isLossless,
                expectedFrames = expectedFrames,
            )

            val bufferInfo = MediaCodec.BufferInfo()
            var inputEos = false
            var outputEos = false
            var floatScratch = FloatArray(16_384)
            var lastUiReportAt = SystemClock.elapsedRealtime()

            while (!outputEos && isStillActive()) {
                if (!inputEos) {
                    val inIdx = codec.dequeueInputBuffer(8_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val readSize = extractor.readSampleData(inBuf, 0)
                            if (readSize < 0) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputEos = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, readSize, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 8_000L)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = codec.outputFormat
                        val newRate = if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8_000)
                        } else activeSampleRate
                        val newCh = if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 8)
                        } else activeChannels
                        val newEnc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && outFmt.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                            outFmt.getInteger(MediaFormat.KEY_PCM_ENCODING)
                        } else AudioFormat.ENCODING_PCM_16BIT

                        if (newRate != activeSampleRate || newCh != activeChannels || newEnc != activeEncoding) {
                            activeSampleRate = newRate
                            activeChannels = newCh
                            activeEncoding = newEnc
                            pass?.close()
                            pass = WholeSongMeterPass(
                                sampleRate = activeSampleRate,
                                channels = activeChannels,
                                codecName = codecLabel,
                                mime = mime,
                                sizeBytes = sizeBytes,
                                statedBitrate = statedBitrate,
                                sourceBits = sourceBits,
                                decodedEncoding = activeEncoding,
                                lossless = isLossless,
                                expectedFrames = (expectedDurationMs * activeSampleRate) / 1_000L,
                            )
                        }
                    }
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && bufferInfo.size > 0) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            val pcm = outBuf.slice().order(ByteOrder.LITTLE_ENDIAN)
                            val sampleCount = when (activeEncoding) {
                                AudioFormat.ENCODING_PCM_FLOAT -> bufferInfo.size / 4
                                AudioFormat.ENCODING_PCM_32BIT -> bufferInfo.size / 4
                                AudioFormat.ENCODING_PCM_24BIT_PACKED -> bufferInfo.size / 3
                                AudioFormat.ENCODING_PCM_8BIT -> bufferInfo.size
                                else -> bufferInfo.size / 2
                            }
                            if (sampleCount > 0) {
                                if (floatScratch.size < sampleCount) {
                                    floatScratch = FloatArray(sampleCount)
                                }
                                when (activeEncoding) {
                                    AudioFormat.ENCODING_PCM_FLOAT -> {
                                        val fb = pcm.asFloatBuffer()
                                        fb.get(floatScratch, 0, sampleCount)
                                    }
                                    AudioFormat.ENCODING_PCM_32BIT -> {
                                        val ib = pcm.asIntBuffer()
                                        for (i in 0 until sampleCount) {
                                            floatScratch[i] = ib.get(i) / 2_147_483_648f
                                        }
                                    }
                                    AudioFormat.ENCODING_PCM_24BIT_PACKED -> {
                                        for (i in 0 until sampleCount) {
                                            val b0 = pcm.get().toInt() and 0xFF
                                            val b1 = pcm.get().toInt() and 0xFF
                                            val b2 = pcm.get().toInt()
                                            val v = (b2 shl 16) or (b1 shl 8) or b0
                                            floatScratch[i] = v / 8_388_608f
                                        }
                                    }
                                    AudioFormat.ENCODING_PCM_8BIT -> {
                                        for (i in 0 until sampleCount) {
                                            floatScratch[i] = ((pcm.get().toInt() and 0xFF) - 128) / 128f
                                        }
                                    }
                                    else -> {
                                        val sb = pcm.asShortBuffer()
                                        for (i in 0 until sampleCount) {
                                            floatScratch[i] = sb.get(i) / 32_768f
                                        }
                                    }
                                }
                                val framesInBuf = sampleCount / activeChannels
                                if (framesInBuf > 0) {
                                    pass?.add(floatScratch, framesInBuf)
                                }
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputEos = true
                        }
                        val now = SystemClock.elapsedRealtime()
                        if (now - lastUiReportAt >= 200L) {
                            lastUiReportAt = now
                            val currentPass = pass
                            if (currentPass != null) {
                                val decodedMs = currentPass.decodedMs
                                val prog = (decodedMs.toFloat() / expectedDurationMs.toFloat()).coerceIn(0.02f, 0.98f)
                                onProgress(prog, decodedMs, expectedDurationMs, currentPass.spectrogramPreview())
                            }
                        }
                    }
                }
            }

            if (!isStillActive()) throw CancellationException()
            val tookMs = (SystemClock.elapsedRealtime() - startedAt).coerceAtLeast(1L)
            return (pass ?: error("Audio decoder produced no PCM frames")).finish(tookMs)
        } catch (t: Throwable) {
            pass?.close()
            throw t
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private class WholeSongMeterPass(
        private val sampleRate: Int,
        private val channels: Int,
        private val codecName: String,
        private val mime: String,
        private val sizeBytes: Long,
        private val statedBitrate: Int?,
        private val sourceBits: Int?,
        private val decodedEncoding: Int,
        private val lossless: Boolean,
        expectedFrames: Long,
    ) {
        private val levels = Array(channels) { ChannelMeter(sampleRate) }
        private val truePeaks = Array(channels) { TruePeakMeter() }
        private val loudness = LoudnessMeter(sampleRate, channels)
        private val spectrum = SpectrumMeter(sampleRate, channels, expectedFrames)
        private var frames = 0L

        @Volatile private var previewAsked = false
        @Volatile private var latestPreview: ByteArray? = null
        private val spectrumLane = AnalysisLane("bounze-spectrum-lane") { block, count ->
            spectrum.add(block, count)
            if (previewAsked) {
                previewAsked = false
                latestPreview = spectrum.preview()
            }
        }

        private var gridBits = 0
        private var offGrid = 0L
        private var sumLeft = 0.0
        private var sumRight = 0.0
        private var leftSquares = 0.0
        private var rightSquares = 0.0
        private var crossProducts = 0.0
        private var secondLeft = 0.0
        private var secondRight = 0.0
        private var secondCross = 0.0
        private var secondFill = 0
        private var outOfPhaseSeconds = 0

        private var firstLoud = -1L
        private var lastLoud = -1L
        private val gapWindow = max(1, sampleRate / 20)
        private var windowPeak = 0f
        private var windowFill = 0
        private var quietWindows = 0
        private var gaps = 0
        private var gapFrames = 0L

        val decodedMs: Long get() = frames * 1_000L / sampleRate

        fun add(samples: FloatArray, count: Int) {
            spectrumLane.submit(samples, count * channels, count)
            for (c in 0 until channels) {
                levels[c].add(samples, c, channels, count, frames)
                truePeaks[c].add(samples, c, channels, count, frames)
            }
            loudness.add(samples, count)
            if (lossless) readGrid(samples, count * channels)
            readStereoAndSilence(samples, count)
            frames += count
        }

        fun spectrogramPreview(): ByteArray? {
            previewAsked = true
            return latestPreview
        }

        fun close() {
            spectrumLane.close()
        }

        private fun readGrid(samples: FloatArray, count: Int) {
            for (i in 0 until count) {
                val scaled = samples[i] * 8_388_608f
                val rounded = Math.round(scaled)
                if (abs(scaled - rounded) > 0.001f) offGrid++ else gridBits = gridBits or abs(rounded)
            }
        }

        private fun readStereoAndSilence(samples: FloatArray, count: Int) {
            for (f in 0 until count) {
                val base = f * channels
                var loudest = 0f
                for (c in 0 until channels) loudest = max(loudest, abs(samples[base + c]))
                if (loudest > SILENCE_LEVEL) {
                    if (firstLoud < 0) firstLoud = frames + f
                    lastLoud = frames + f
                }
                if (loudest > windowPeak) windowPeak = loudest
                if (++windowFill == gapWindow) closeGapWindow()
                if (channels < 2) continue
                val l = samples[base].toDouble()
                val r = samples[base + 1].toDouble()
                sumLeft += l
                sumRight += r
                leftSquares += l * l
                rightSquares += r * r
                crossProducts += l * r
                secondLeft += l * l
                secondRight += r * r
                secondCross += l * r
                if (++secondFill == sampleRate) closeSecond()
            }
        }

        private fun closeSecond() {
            val energy = (secondLeft + secondRight) / (2.0 * sampleRate)
            if (energy > 1e-5 && secondLeft > 0.0 && secondRight > 0.0) {
                val corr = secondCross / sqrt(secondLeft * secondRight)
                if (corr < -0.2) outOfPhaseSeconds++
            }
            secondLeft = 0.0
            secondRight = 0.0
            secondCross = 0.0
            secondFill = 0
        }

        private fun closeGapWindow() {
            if (windowPeak > SILENCE_LEVEL) {
                if (firstLoud >= 0 && quietWindows.toLong() * gapWindow >= sampleRate * 3L / 2) {
                    gaps++
                    gapFrames += quietWindows.toLong() * gapWindow
                }
                quietWindows = 0
            } else if (firstLoud >= 0) {
                quietWindows++
            }
            windowPeak = 0f
            windowFill = 0
        }

        fun finish(tookMs: Long): AudioReport {
            spectrumLane.finish()
            val durationMs = frames * 1_000L / sampleRate
            val perChannel = levels.map { it.finish() }
            val loudest = perChannel.indices.maxByOrNull { levels[it].peak } ?: 0
            val peak = levels.maxOf { it.peak }
            val tpIdx = truePeaks.indices.maxByOrNull { truePeaks[it].peak } ?: 0
            val truePeak = max(truePeaks[tpIdx].peak, peak)
            val squares = levels.sumOf { it.sumSquares }
            val dr = perChannel.map { it.dr }.average().takeIf { !it.isNaN() }?.roundToInt() ?: 0
            val (average, peakPower) = spectrum.longTerm()

            return AudioReport(
                file = FileFacts(
                    codec = codecName,
                    mime = mime,
                    sampleRate = sampleRate,
                    channels = channels,
                    durationMs = durationMs,
                    frames = frames,
                    sizeBytes = sizeBytes,
                    statedBitrate = statedBitrate,
                    sourceBits = sourceBits,
                    decodedEncoding = decodedEncoding,
                    lossless = lossless,
                ),
                levels = Levels(
                    channels = perChannel,
                    peakDb = ChannelMeter.db(peak.toDouble()),
                    peakAtMs = perChannel[loudest].peakAtMs,
                    truePeakDb = ChannelMeter.db(truePeak.toDouble()),
                    truePeakAtMs = truePeaks[tpIdx].peakAt * 1_000L / sampleRate,
                    interSampleOvers = truePeaks.sumOf { it.overs },
                    rmsDb = ChannelMeter.db(sqrt(squares / (frames.coerceAtLeast(1) * channels))),
                    dr = dr,
                    effectiveBits = effectiveBits(),
                ),
                loudness = loudness.finish(curveStepMs = 1_000),
                stereo = buildStereo(),
                tone = FidelityCheck.tone(average, spectrum.binHz),
                spectrum = spectrum.spectrum(),
                spectrogram = spectrum.spectrogram(),
                fidelity = FidelityCheck.judge(average, peakPower, spectrum.binHz, sampleRate, lossless),
                mastering = FidelityCheck.mastering(dr, ChannelMeter.db(truePeak.toDouble()), perChannel.sumOf { it.clippedRuns }, durationMs),
                silence = Silence(
                    leadingMs = if (firstLoud < 0) durationMs else firstLoud * 1_000L / sampleRate,
                    trailingMs = if (lastLoud < 0) 0L else (frames - 1 - lastLoud).coerceAtLeast(0L) * 1_000L / sampleRate,
                    gaps = gaps,
                    gapsMs = gapFrames * 1_000L / sampleRate,
                ),
                music = null,
                tookMs = tookMs,
            )
        }

        private fun effectiveBits(): Int? {
            if (!lossless || gridBits == 0) return null
            val samples = frames * channels
            if (offGrid > samples / 1_000) return null
            return 24 - Integer.numberOfTrailingZeros(gridBits)
        }

        private fun buildStereo(): Stereo? {
            if (channels < 2 || frames == 0L) return null
            val n = frames.toDouble()
            val varL = n * leftSquares - sumLeft * sumLeft
            val varR = n * rightSquares - sumRight * sumRight
            val corr = if (varL > 0.0 && varR > 0.0) {
                ((n * crossProducts - sumLeft * sumRight) / sqrt(varL * varR)).toFloat().coerceIn(-1f, 1f)
            } else 1f
            val lRms = sqrt(leftSquares / n)
            val rRms = sqrt(rightSquares / n)
            val balDb = if (lRms > 1e-12 && rRms > 1e-12) (20.0 * log10(lRms / rRms)).toFloat() else 0f
            val midSq = (leftSquares + rightSquares + 2.0 * crossProducts) * 0.25
            val sideSq = (leftSquares + rightSquares - 2.0 * crossProducts) * 0.25
            val sideToMidDb = if (midSq > 1e-12 && sideSq > 1e-12) (10.0 * log10(sideSq / midSq)).toFloat() else -96f
            return Stereo(
                correlation = corr,
                balanceDb = balDb,
                sideToMidDb = sideToMidDb,
                outOfPhaseSeconds = outOfPhaseSeconds,
                effectivelyMono = corr > 0.995f && sideToMidDb < -40f,
            )
        }

        companion object {
            private const val SILENCE_LEVEL = 0.001f // -60 dBFS
        }
    }
}
