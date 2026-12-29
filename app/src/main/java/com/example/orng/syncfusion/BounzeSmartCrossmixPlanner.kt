package com.example.orng.syncfusion

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min

/**
 * Beat-matched DJ Crossmix & Phrase Transition Planner for BOUNZE!.
 * Evaluates tempo stretch bounds, half/double-time folding, harmonic Camelot key affinity,
 * vocal overlap windows, and confidence-scaled bar lengths to compute clean, musical transitions.
 */
object BounzeSmartCrossmixPlanner {

    const val BEATS_PER_BAR = 4
    const val BEATS_PER_PHRASE = 32
    const val MIN_GRID_CONFIDENCE = 0.20
    const val MAX_SLOW_DOWN = 0.10
    const val MAX_SPEED_UP = 0.25
    const val LAST_PART_SHARE = 0.75
    const val END_GUARD_SEC = 0.30
    const val FADE_CAP_SEC = 20.0
    const val FADE_CAP_SHARE = 0.25

    enum class TransitionStyle {
        GAPLESS,
        SMOOTH_CROSSFADE,
        PHRASE_BLEND,
        BASS_SWAP_BEATMATCH,
        FILTER_ECHO_DROP
    }

    data class BeatGrid(
        val beatSec: Double,
        val downbeatSec: Double,
        val bpm: Double,
        val confidence: Double
    ) {
        val barSec: Double get() = beatSec * BEATS_PER_BAR
        val phraseSec: Double get() = beatSec * BEATS_PER_PHRASE

        fun phraseAtOrBefore(t: Double): Double =
            downbeatSec + floor((t - downbeatSec) / phraseSec) * phraseSec

        fun downbeatAtOrAfter(t: Double): Double =
            downbeatSec + ceil((t - downbeatSec) / barSec) * barSec
    }

    data class TrackMixAnalysis(
        val trackId: String,
        val durationSec: Double,
        val bpm: Double,
        val beatConfidence: Double = 0.65,
        val firstDownbeatSec: Double = 0.0,
        val outroStartSec: Double = 0.0,
        val introEndSec: Double = 0.0,
        val camelotCode: String = "",
        val hasOutroVocals: Boolean = false,
        val hasIntroVocals: Boolean = false,
        val sameAlbumAsNext: Boolean = false
    )

    data class PlannedTransition(
        val style: TransitionStyle,
        val mixOutSec: Double,
        val mixInSec: Double,
        val blendDurationSec: Double,
        val incomingTempoRate: Double,
        val bars: Int?,
        val bassSwapFraction: Double?,
        val reason: String
    )

    interface SongMixListener : AutoCloseable {
        fun analyzeSamples(monoSamples: FloatArray, count: Int)
        fun finish(): TrackHearing?
    }

    data class TrackHearing(
        val framesPerSecond: Float,
        val beatConfidenceCurve: FloatArray,
        val downbeatCurve: FloatArray,
        val vocalPresenceCurve: FloatArray
    )

    fun foldTempoRate(outgoingBpm: Double, incomingBpm: Double): Double {
        if (outgoingBpm <= 0.0 || incomingBpm <= 0.0) return 1.0
        val raw = outgoingBpm / incomingBpm
        return listOf(raw, raw / 2.0, raw * 2.0).minByOrNull { abs(it - 1.0) } ?: 1.0
    }

    fun isStretchMusical(rate: Double): Boolean =
        if (rate >= 1.0) (rate - 1.0) <= MAX_SPEED_UP else (1.0 - rate) <= MAX_SLOW_DOWN

    fun effectiveBlendBars(requestedBars: Int, outConf: Double, inConf: Double): Int {
        val conf = min(outConf, inConf)
        return when {
            conf >= 0.60 -> requestedBars.coerceIn(1, 16)
            conf >= 0.45 -> min(requestedBars, 8).coerceAtLeast(1)
            else -> min(requestedBars, 4).coerceAtLeast(1)
        }
    }

    fun areKeysHarmonic(camelotA: String, camelotB: String): Boolean {
        val a = camelotA.trim().uppercase()
        val b = camelotB.trim().uppercase()
        if (a.length < 2 || b.length < 2) return true
        if (a == b) return true
        val numA = a.dropLast(1).toIntOrNull() ?: return true
        val numB = b.dropLast(1).toIntOrNull() ?: return true
        val modeA = a.last()
        val modeB = b.last()
        if (numA == numB) return true
        val dist = min(abs(numA - numB), 12 - abs(numA - numB))
        return modeA == modeB && dist <= 1
    }

    fun planTransition(
        outgoing: TrackMixAnalysis,
        incoming: TrackMixAnalysis,
        requestedBars: Int = 8,
        earliestOutSec: Double = 0.0
    ): PlannedTransition {
        val safeOutDur = outgoing.durationSec.coerceAtLeast(1.0)
        val safeInDur = incoming.durationSec.coerceAtLeast(1.0)

        if (outgoing.sameAlbumAsNext || safeOutDur < 30.0 || safeInDur < 20.0) {
            return PlannedTransition(
                style = TransitionStyle.GAPLESS,
                mixOutSec = (safeOutDur - END_GUARD_SEC).coerceAtLeast(0.0),
                mixInSec = 0.0,
                blendDurationSec = 0.0,
                incomingTempoRate = 1.0,
                bars = null,
                bassSwapFraction = null,
                reason = if (outgoing.sameAlbumAsNext) "Same album gapless join" else "Short track gapless join"
            )
        }

        val gridsValid = outgoing.bpm > 45.0 && incoming.bpm > 45.0 &&
            outgoing.beatConfidence >= MIN_GRID_CONFIDENCE &&
            incoming.beatConfidence >= MIN_GRID_CONFIDENCE

        val foldedRate = if (gridsValid) foldTempoRate(outgoing.bpm, incoming.bpm) else 1.0
        val beatMatchable = gridsValid && isStretchMusical(foldedRate)
        val harmonic = areKeysHarmonic(outgoing.camelotCode, incoming.camelotCode)
        val vocalClash = outgoing.hasOutroVocals && incoming.hasIntroVocals

        val maxFadeSec = min(FADE_CAP_SEC, safeOutDur * FADE_CAP_SHARE)
        val minOutFloor = maxOf(earliestOutSec, safeOutDur * LAST_PART_SHARE)

        if (beatMatchable) {
            val outGrid = BeatGrid(60.0 / outgoing.bpm, outgoing.firstDownbeatSec, outgoing.bpm, outgoing.beatConfidence)
            val bars = effectiveBlendBars(requestedBars, outgoing.beatConfidence, incoming.beatConfidence)
            val targetBlend = (bars * outGrid.barSec).coerceAtMost(maxFadeSec)
            val actualBars = (targetBlend / outGrid.barSec).toInt().coerceIn(1, bars)
            val blendSec = actualBars * outGrid.barSec

            val naturalOut = if (outgoing.outroStartSec > minOutFloor && outgoing.outroStartSec < safeOutDur - blendSec) {
                outGrid.downbeatAtOrAfter(outgoing.outroStartSec)
            } else {
                outGrid.phraseAtOrBefore((safeOutDur - END_GUARD_SEC - blendSec).coerceAtLeast(minOutFloor))
            }.coerceIn(minOutFloor, (safeOutDur - END_GUARD_SEC - 1.5).coerceAtLeast(minOutFloor))

            val mixIn = incoming.introEndSec.coerceIn(0.0, min(12.0, safeInDur * 0.15))

            val style = when {
                harmonic && !vocalClash -> TransitionStyle.BASS_SWAP_BEATMATCH
                !vocalClash -> TransitionStyle.PHRASE_BLEND
                else -> TransitionStyle.FILTER_ECHO_DROP
            }
            return PlannedTransition(
                style = style,
                mixOutSec = naturalOut,
                mixInSec = mixIn,
                blendDurationSec = blendSec.coerceAtMost((safeOutDur - naturalOut - END_GUARD_SEC).coerceAtLeast(1.5)),
                incomingTempoRate = foldedRate,
                bars = actualBars,
                bassSwapFraction = if (style == TransitionStyle.BASS_SWAP_BEATMATCH) 0.50 else null,
                reason = when (style) {
                    TransitionStyle.BASS_SWAP_BEATMATCH -> "Tempo & key locked ($actualBars bars)"
                    TransitionStyle.PHRASE_BLEND -> "Beat-aligned phrase blend ($actualBars bars)"
                    else -> "Vocal-safe echo drop ($actualBars bars)"
                }
            )
        }

        val fallbackFade = min(6.0, maxFadeSec)
        val outPos = (safeOutDur - END_GUARD_SEC - fallbackFade).coerceAtLeast(minOutFloor)
        return PlannedTransition(
            style = TransitionStyle.SMOOTH_CROSSFADE,
            mixOutSec = outPos,
            mixInSec = 0.0,
            blendDurationSec = (safeOutDur - END_GUARD_SEC - outPos).coerceAtLeast(1.5),
            incomingTempoRate = 1.0,
            bars = null,
            bassSwapFraction = null,
            reason = "Smooth equal-power crossfade"
        )
    }
}
