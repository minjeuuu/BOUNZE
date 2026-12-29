package com.example.orng.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.os.Build
import com.example.orng.online.AudioResolutionQuery
import com.example.orng.online.BounzeMultiSourceAudioResolver
import com.example.orng.online.YouTubeCatalogService
import com.example.orng.online.YouTubeMusicService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

data class DualDeckLiveState(
    val isLoading: Boolean = false,
    val loadingLabel: String = "",
    val isPlaying: Boolean = false,
    val errorMessage: String? = null,
    val deckAReady: Boolean = false,
    val deckBReady: Boolean = false,
    val deckAPosMs: Long = 0L,
    val deckADurMs: Long = 0L,
    val deckBPosMs: Long = 0L,
    val deckBDurMs: Long = 0L,
    val crossfade: Float = 0.5f,          // 0f = Full A, 0.5f = Equal blend, 1f = Full B
    val deckAGain: Float = 0.92f,
    val deckBGain: Float = 0.92f,
    val autoMixEnabled: Boolean = true,
    val activeSectionIndex: Int = 0,
    val activeSectionLabel: String = "",
    val deckABeatOffsetMs: Int = 0,
    val deckBBeatOffsetMs: Int = 0,
    val liveMeterA: Float = 0f,
    val liveMeterB: Float = 0f,
)

/**
 * Real Dual-Deck Synchronized Audio Engine for BOUNZE! Auto-Mashup Studio.
 * Runs two independent Android MediaPlayers concurrently with:
 * - Local URI + YouTube Music / Multi-Source lossless stream resolution
 * - Real PlaybackParams BPM time-stretch & semitone key lock (API 23+)
 * - Equal-power cosine/sine crossfader + automated section stem gain routing
 * - Live beat-sync nudging for locking drum transients by ear
 */
object BounzeRealDualDeckMashupPlayer {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(DualDeckLiveState())
    val state: StateFlow<DualDeckLiveState> = _state.asStateFlow()

    private var playerA: MediaPlayer? = null
    private var playerB: MediaPlayer? = null
    private var loadedPlan: MashupPlan? = null
    private var loadedKey: String = ""
    private var tickerJob: Job? = null
    private var loadJob: Job? = null

    private var smoothedAutoWeightA = 0.85f
    private var smoothedAutoWeightB = 0.85f

    private fun planPairKey(plan: MashupPlan): String =
        "${plan.trackA.id}|${plan.trackA.mediaUri}|${plan.trackA.videoId}::${plan.trackB.id}|${plan.trackB.mediaUri}|${plan.trackB.videoId}"

    fun loadAndTogglePlay(context: Context, plan: MashupPlan) {
        val current = _state.value
        val key = planPairKey(plan)
        if (loadedKey == key && current.deckAReady && current.deckBReady && !current.isLoading) {
            loadedPlan = plan
            if (current.isPlaying) pause() else resume()
            return
        }
        loadAndPlay(context, plan)
    }

    fun loadAndPlay(context: Context, plan: MashupPlan) {
        loadJob?.cancel()
        stopInternal(resetCrossfade = false)
        loadedPlan = plan
        loadedKey = planPairKey(plan)

        _state.update {
            it.copy(
                isLoading = true,
                loadingLabel = "Resolving Deck A & Deck B streams...",
                isPlaying = false,
                errorMessage = null,
                deckAReady = false,
                deckBReady = false,
                activeSectionIndex = 0,
                activeSectionLabel = plan.sections.firstOrNull()?.label.orEmpty(),
            )
        }

        val appCtx = context.applicationContext
        loadJob = scope.launch {
            try {
                val (srcA, srcB) = withContext(Dispatchers.IO) {
                    coroutineScope {
                        val aDef = async { resolvePlayableSource(plan.trackA) }
                        val bDef = async { resolvePlayableSource(plan.trackB) }
                        aDef.await() to bDef.await()
                    }
                }

                if (srcA == null && srcB == null) {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            loadingLabel = "",
                            errorMessage = "Could not load audio streams. Pick local tracks or check your internet connection.",
                        )
                    }
                    return@launch
                }

                _state.update { it.copy(loadingLabel = "Locking BPM (${plan.targetBpm}) & preparing dual decks...") }

                val (mpA, mpB) = withContext(Dispatchers.IO) {
                    coroutineScope {
                        val pADef = async { srcA?.let { prepareMediaPlayer(appCtx, it) } }
                        val pBDef = async { srcB?.let { prepareMediaPlayer(appCtx, it) } }
                        pADef.await() to pBDef.await()
                    }
                }

                if (mpA == null && mpB == null) {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            loadingLabel = "",
                            errorMessage = "Audio decoder could not open either track. Try another song pair.",
                        )
                    }
                    return@launch
                }

                playerA = mpA
                playerB = mpB

                // Jump to initial cue points from first section
                val firstSec = plan.sections.firstOrNull()
                val cueAMs = ((firstSec?.trackACueSec ?: 0) * 1000).coerceIn(0, ((mpA?.duration ?: 0) - 5000).coerceAtLeast(0))
                val cueBMs = ((firstSec?.trackBCueSec ?: 0) * 1000).coerceIn(0, ((mpB?.duration ?: 0) - 5000).coerceAtLeast(0))
                runCatching { if (cueAMs > 0) mpA?.seekTo(cueAMs) }
                runCatching { if (cueBMs > 0) mpB?.seekTo(cueBMs) }

                applyTempoAndPitch(plan)
                applyGains()

                mpA?.isLooping = true
                mpB?.isLooping = true

                mpA?.start()
                mpB?.start()

                _state.update {
                    it.copy(
                        isLoading = false,
                        loadingLabel = "",
                        isPlaying = true,
                        errorMessage = if (mpA == null) "Deck A unavailable (playing Deck B)" else if (mpB == null) "Deck B unavailable (playing Deck A)" else null,
                        deckAReady = mpA != null,
                        deckBReady = mpB != null,
                        deckADurMs = (mpA?.duration ?: 0).toLong().coerceAtLeast(0L),
                        deckBDurMs = (mpB?.duration ?: 0).toLong().coerceAtLeast(0L),
                        deckAPosMs = cueAMs.toLong(),
                        deckBPosMs = cueBMs.toLong(),
                    )
                }

                startTicker()
            } catch (e: Exception) {
                stopInternal(resetCrossfade = false)
                _state.update {
                    it.copy(
                        isLoading = false,
                        loadingLabel = "",
                        isPlaying = false,
                        errorMessage = e.message ?: "Mashup playback failed",
                    )
                }
            }
        }
    }

    fun updatePlanLive(plan: MashupPlan) {
        loadedPlan = plan
        if (_state.value.deckAReady || _state.value.deckBReady) {
            applyTempoAndPitch(plan)
        }
    }

    fun setCrossfade(value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        _state.update { it.copy(crossfade = clamped) }
        applyGains()
    }

    fun setDeckGains(gainA: Float? = null, gainB: Float? = null) {
        _state.update {
            it.copy(
                deckAGain = (gainA ?: it.deckAGain).coerceIn(0f, 1f),
                deckBGain = (gainB ?: it.deckBGain).coerceIn(0f, 1f),
            )
        }
        applyGains()
    }

    fun setAutoMixEnabled(enabled: Boolean) {
        _state.update { it.copy(autoMixEnabled = enabled) }
        applyGains()
    }

    fun jumpToSection(index: Int) {
        val plan = loadedPlan ?: return
        val sec = plan.sections.getOrNull(index) ?: return
        val mpA = playerA
        val mpB = playerB
        if (mpA != null) {
            val durA = mpA.duration.coerceAtLeast(1)
            val targetA = (sec.trackACueSec * 1000).coerceIn(0, (durA - 3000).coerceAtLeast(0))
            runCatching { mpA.seekTo(targetA) }
        }
        if (mpB != null) {
            val durB = mpB.duration.coerceAtLeast(1)
            val targetB = (sec.trackBCueSec * 1000).coerceIn(0, (durB - 3000).coerceAtLeast(0))
            runCatching { mpB.seekTo(targetB) }
        }
        _state.update { it.copy(activeSectionIndex = index, activeSectionLabel = sec.label) }
    }

    fun seekFraction(fraction: Float) {
        val f = fraction.coerceIn(0f, 0.99f)
        playerA?.let { mp ->
            val d = mp.duration
            if (d > 1000) runCatching { mp.seekTo((d * f).toInt()) }
        }
        playerB?.let { mp ->
            val d = mp.duration
            if (d > 1000) runCatching { mp.seekTo((d * f).toInt()) }
        }
    }

    fun nudgeDeckB(deltaMs: Int) {
        val mpB = playerB ?: return
        runCatching {
            val dur = mpB.duration.coerceAtLeast(1)
            val target = (mpB.currentPosition + deltaMs).coerceIn(0, (dur - 500).coerceAtLeast(0))
            mpB.seekTo(target)
            _state.update { it.copy(deckBBeatOffsetMs = it.deckBBeatOffsetMs + deltaMs) }
        }
    }

    fun pause() {
        runCatching { if (playerA?.isPlaying == true) playerA?.pause() }
        runCatching { if (playerB?.isPlaying == true) playerB?.pause() }
        tickerJob?.cancel()
        _state.update { it.copy(isPlaying = false, liveMeterA = 0f, liveMeterB = 0f) }
    }

    fun resume() {
        if (playerA == null && playerB == null) return
        runCatching { playerA?.start() }
        runCatching { playerB?.start() }
        loadedPlan?.let { applyTempoAndPitch(it) }
        applyGains()
        _state.update { it.copy(isPlaying = true) }
        startTicker()
    }

    fun stopAndRelease() {
        loadJob?.cancel()
        stopInternal(resetCrossfade = false)
        loadedKey = ""
        loadedPlan = null
    }

    private fun stopInternal(resetCrossfade: Boolean) {
        tickerJob?.cancel()
        tickerJob = null
        runCatching { playerA?.stop() }
        runCatching { playerA?.release() }
        playerA = null
        runCatching { playerB?.stop() }
        runCatching { playerB?.release() }
        playerB = null
        _state.update {
            it.copy(
                isLoading = false,
                loadingLabel = "",
                isPlaying = false,
                deckAReady = false,
                deckBReady = false,
                deckAPosMs = 0L,
                deckBPosMs = 0L,
                liveMeterA = 0f,
                liveMeterB = 0f,
                crossfade = if (resetCrossfade) 0.5f else it.crossfade,
            )
        }
    }

    private fun applyTempoAndPitch(plan: MashupPlan) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        val speedA = (plan.targetBpm.toFloat() / plan.trackA.bpm.coerceIn(60, 200).toFloat()).coerceIn(0.68f, 1.48f)
        val speedB = (plan.targetBpm.toFloat() / plan.trackB.bpm.coerceIn(60, 200).toFloat()).coerceIn(0.68f, 1.48f)
        val pitchB = 2f.pow(plan.trackBPitchShiftSemitones.coerceIn(-6, 6) / 12f).coerceIn(0.70f, 1.42f)

        playerA?.let { mp ->
            runCatching {
                val params = mp.playbackParams ?: PlaybackParams()
                params.speed = speedA
                params.pitch = 1.0f
                mp.playbackParams = params
            }
        }
        playerB?.let { mp ->
            runCatching {
                val params = mp.playbackParams ?: PlaybackParams()
                params.speed = speedB
                params.pitch = pitchB
                mp.playbackParams = params
            }
        }
    }

    private fun applyGains() {
        val st = _state.value
        // Equal-power crossfade law (constant perceived loudness across the full fader sweep)
        val angle = st.crossfade * (PI / 2.0)
        val cfA = cos(angle).toFloat().coerceIn(0f, 1f)
        val cfB = sin(angle).toFloat().coerceIn(0f, 1f)

        val autoA = if (st.autoMixEnabled) smoothedAutoWeightA else 1.0f
        val autoB = if (st.autoMixEnabled) smoothedAutoWeightB else 1.0f

        val volA = (cfA * st.deckAGain * autoA).coerceIn(0f, 1f)
        val volB = (cfB * st.deckBGain * autoB).coerceIn(0f, 1f)

        runCatching { playerA?.setVolume(volA, volA) }
        runCatching { playerB?.setVolume(volB, volB) }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            var elapsedSec = 0f
            var lastSectionIdx = -1
            while (isActive && _state.value.isPlaying) {
                delay(50L)
                elapsedSec += 0.05f
                val plan = loadedPlan
                val posA = runCatching { playerA?.currentPosition?.toLong() ?: 0L }.getOrDefault(0L)
                val posB = runCatching { playerB?.currentPosition?.toLong() ?: 0L }.getOrDefault(0L)

                var secIdx = _state.value.activeSectionIndex
                var secLabel = _state.value.activeSectionLabel
                var targetA = 0.85f
                var targetB = 0.85f

                if (plan != null && plan.sections.isNotEmpty()) {
                    val totalDur = plan.totalDurationSec.coerceAtLeast(16).toFloat()
                    val loopTime = elapsedSec % totalDur
                    var accum = 0f
                    var foundIdx = 0
                    for (i in plan.sections.indices) {
                        val d = plan.sections[i].durationSec(plan.targetBpm)
                        if (loopTime < accum + d || i == plan.sections.lastIndex) {
                            foundIdx = i
                            break
                        }
                        accum += d
                    }
                    secIdx = foundIdx
                    val sec = plan.sections[foundIdx]
                    secLabel = sec.label

                    if (_state.value.autoMixEnabled) {
                        val beatPhase = ((elapsedSec * plan.targetBpm / 60f) / 8f).toInt() % 2 == 0
                        val weights = when (sec.vocalSource) {
                            MashupVocalSource.VOCAL_A -> when (sec.beatSource) {
                                MashupBeatSource.BEAT_A -> 0.98f to 0.28f
                                else -> 0.88f to 0.78f
                            }
                            MashupVocalSource.VOCAL_B -> when (sec.beatSource) {
                                MashupBeatSource.BEAT_B -> 0.28f to 0.98f
                                else -> 0.76f to 0.90f
                            }
                            MashupVocalSource.CALL_RESPONSE -> if (beatPhase) (0.94f to 0.45f) else (0.45f to 0.94f)
                            MashupVocalSource.DUAL_AB, MashupVocalSource.HARMONY_CHORUS -> 0.86f to 0.86f
                            MashupVocalSource.INSTRUMENTAL -> 0.68f to 0.78f
                        }
                        targetA = weights.first
                        targetB = weights.second

                        if (lastSectionIdx != -1 && lastSectionIdx != foundIdx) {
                            // Smoothly align cue points on section transitions when far away
                            val desiredA = sec.trackACueSec * 1000
                            val desiredB = sec.trackBCueSec * 1000
                            playerA?.let { mp ->
                                if (desiredA > 0 && abs(mp.currentPosition - desiredA) > 45_000 && desiredA < mp.duration - 4000) {
                                    runCatching { mp.seekTo(desiredA) }
                                }
                            }
                            playerB?.let { mp ->
                                if (desiredB > 0 && abs(mp.currentPosition - desiredB) > 45_000 && desiredB < mp.duration - 4000) {
                                    runCatching { mp.seekTo(desiredB) }
                                }
                            }
                        }
                    }
                    lastSectionIdx = foundIdx
                }

                // Smooth gain envelope (zero clicks/pops)
                smoothedAutoWeightA += (targetA - smoothedAutoWeightA) * 0.14f
                smoothedAutoWeightB += (targetB - smoothedAutoWeightB) * 0.14f
                applyGains()

                val bpm = (plan?.targetBpm ?: 120).toFloat()
                val beatOsc = 0.55f + 0.45f * abs(sin(elapsedSec * bpm * PI.toFloat() / 60f))
                val cf = _state.value.crossfade
                val mA = (beatOsc * cos(cf * PI / 2.0).toFloat() * smoothedAutoWeightA * _state.value.deckAGain).coerceIn(0.05f, 1f)
                val mB = (beatOsc * sin(cf * PI / 2.0).toFloat() * smoothedAutoWeightB * _state.value.deckBGain).coerceIn(0.05f, 1f)

                _state.update {
                    it.copy(
                        deckAPosMs = posA,
                        deckBPosMs = posB,
                        activeSectionIndex = secIdx,
                        activeSectionLabel = secLabel,
                        liveMeterA = if (it.deckAReady) mA else 0f,
                        liveMeterB = if (it.deckBReady) mB else 0f,
                    )
                }
            }
        }
    }

    private data class ResolvedDeckSource(
        val uriString: String,
        val headers: Map<String, String> = emptyMap(),
    )

    private suspend fun resolvePlayableSource(track: MashupCandidateTrack): ResolvedDeckSource? {
        if (track.mediaUri.isNotBlank()) {
            return ResolvedDeckSource(track.mediaUri)
        }
        val vid = track.videoId.takeIf { it.length == 11 } ?: run {
            withTimeoutOrNull(4_000L) {
                YouTubeCatalogService.searchOfficialSongs("${track.artist} ${track.title}".trim(), maxItems = 3)
                    .firstOrNull { it.videoId.length == 11 }?.videoId
            }.orEmpty()
        }
        if (vid.length == 11) {
            val yt = withTimeoutOrNull(6_000L) {
                YouTubeMusicService.resolveStreams(vid)
            }
            val url = yt?.audioStreamUrl?.takeIf { it.startsWith("http") }
            if (url != null) {
                val headers = buildMap<String, String> {
                    if (yt.userAgent.isNotBlank()) put("User-Agent", yt.userAgent)
                }
                return ResolvedDeckSource(url, headers)
            }
        }
        val multi = withTimeoutOrNull(5_500L) {
            BounzeMultiSourceAudioResolver.resolveBestPlayableAudio(
                AudioResolutionQuery(
                    title = track.title,
                    artist = track.artist,
                    expectedDurationSec = track.durationSec.toLong(),
                )
            )
        }
        return multi?.streamUrl?.takeIf { it.startsWith("http") }?.let {
            ResolvedDeckSource(it, multi.headers)
        }
    }

    private fun prepareMediaPlayer(context: Context, src: ResolvedDeckSource): MediaPlayer? {
        return runCatching {
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            if (src.uriString.startsWith("http://") || src.uriString.startsWith("https://")) {
                mp.setDataSource(context, Uri.parse(src.uriString), src.headers)
            } else {
                mp.setDataSource(context, Uri.parse(src.uriString))
            }
            mp.prepare()
            mp
        }.getOrNull()
    }
}
