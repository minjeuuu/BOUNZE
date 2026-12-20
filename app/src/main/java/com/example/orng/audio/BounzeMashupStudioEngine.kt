package com.example.orng.audio

import androidx.compose.runtime.Immutable
import kotlin.math.abs
import kotlin.math.roundToInt

enum class MashupStylePreset(
    val id: String,
    val title: String,
    val tagline: String,
) {
    ROCK_SYNTH_ANTHEM(
        id = "rock_synth_anthem",
        title = "Rock x Synth Anthem",
        tagline = "Soaring vocals layered over driving guitars & synth chords with call-and-response climax",
    ),
    EMOTIONAL_VIBE_BLEND(
        id = "emotional_vibe",
        title = "Emotional Vibe Blend",
        tagline = "Continuous harmonic instrument weaving with seamless lyric echo interplay",
    ),
    CLUB_FLIP(
        id = "club_flip",
        title = "Club Flip",
        tagline = "Vocal A locked cleanly over Instrumental B with Chorus B drop",
    ),
    LYRIC_PING_PONG(
        id = "lyric_ping_pong",
        title = "Lyric Ping-Pong",
        tagline = "Alternating bar-by-bar call-and-response vocal exchange",
    ),
    DUAL_CHORUS_CLIMAX(
        id = "dual_chorus",
        title = "Dual Chorus Climax",
        tagline = "Builds both songs independently into a layered dual-vocal hook",
    ),
    SLOWED_VAPOR_BLEND(
        id = "slowed_vapor",
        title = "Slowed Vapor",
        tagline = "Half-time warm tape glue with deep vocal reverb tails",
    ),
    HYPERPOP_SWITCH(
        id = "hyperpop_switch",
        title = "Hyperpop Switch",
        tagline = "Fast 4-bar beat cuts and energetic stem swaps",
    ),
    ACOUSTIC_DROP(
        id = "acoustic_drop",
        title = "Acoustic Strip & Drop",
        tagline = "Stripped vocal intro exploding into full hybrid instrumental",
    ),
}

enum class MashupVocalSource(val label: String) {
    VOCAL_A("Vocal A"),
    VOCAL_B("Vocal B"),
    DUAL_AB("Both A + B"),
    HARMONY_CHORUS("Layered Harmony A+B"),
    CALL_RESPONSE("A <-> B Exchange"),
    INSTRUMENTAL("Instrumental Only"),
}

enum class MashupBeatSource(val label: String) {
    BEAT_A("Beat A"),
    BEAT_B("Beat B"),
    HYBRID_AB("Hybrid Beat A+B"),
    DRUMS_A_CHORDS_B("Drums A + Chords B"),
    BASS_B_GUITAR_A("Bass B + Lead/Guitar A"),
    FILTERED_B("Low-Pass Beat B"),
    DRUM_BREAK("Drum Strip A+B"),
}

enum class MashupTransitionCurve(val label: String) {
    S_CURVE("S-Curve Crossfade"),
    ECHO_TAIL_BLEND("Vocal Echo Tail Blend"),
    FILTER_SWEEP("High-Pass Filter Sweep"),
    BEAT_CUT("Hard Beat Cut"),
    LINEAR("Linear Blend"),
}

@Immutable
data class MashupCandidateTrack(
    val id: String,
    val title: String,
    val artist: String,
    val bpm: Int,
    val camelotKey: String,
    val durationSec: Int,
    val hookLyricA: String,
    val hookLyricB: String,
    val accentHex: Long,
)

@Immutable
data class MashupSectionBlock(
    val id: String,
    val label: String,
    val bars: Int,
    val vocalSource: MashupVocalSource,
    val beatSource: MashupBeatSource,
    val vocalMixRatio: Float = 0.78f,
    val beatMixRatio: Float = 0.84f,
    val trackACueSec: Int = 0,
    val trackBCueSec: Int = 0,
    val transition: MashupTransitionCurve = MashupTransitionCurve.S_CURVE,
    val exchangeLine: String = "",
) {
    fun durationSec(targetBpm: Int): Float {
        val safeBpm = targetBpm.coerceIn(60, 200)
        return (bars * 4f) * (60f / safeBpm)
    }
}

@Immutable
data class MashupPlan(
    val trackA: MashupCandidateTrack,
    val trackB: MashupCandidateTrack,
    val style: MashupStylePreset,
    val targetBpm: Int,
    val trackBPitchShiftSemitones: Int,
    val harmonicCompatibilityPercent: Int,
    val vocalIsolationStrength: Float,
    val subBassGlue: Float,
    val crossfadeMs: Int,
    val sections: List<MashupSectionBlock>,
) {
    val totalDurationSec: Int
        get() = sections.sumOf { it.durationSec(targetBpm).toDouble() }.roundToInt()
}

/**
 * Intelligent Auto-Mashup Arrangement & Stem-Routing Engine for BOUNZE!.
 * Computes BPM lock, Camelot harmonic pitch shift, vocal/instrumental stem routing,
 * bar-accurate call-and-response lyric exchange, and post-generation timeline edits.
 */
object BounzeMashupStudioEngine {

    val studioSampleDeck: List<MashupCandidateTrack> = listOf(
        MashupCandidateTrack(
            id = "m_1",
            title = "Neon Overdrive",
            artist = "BOUNZE! Studio",
            bpm = 124,
            camelotKey = "8A",
            durationSec = 196,
            hookLyricA = "Turn the dial up loud across the midnight sky",
            hookLyricB = "Every neon pulse is flashing right on time",
            accentHex = 0xFFCCFF00,
        ),
        MashupCandidateTrack(
            id = "m_2",
            title = "Midnight Cassette",
            artist = "Analog Tape Club",
            bpm = 120,
            camelotKey = "9A",
            durationSec = 204,
            hookLyricA = "Spin the chrome cassette until the morning breaks",
            hookLyricB = "Rewind the golden static on this city train",
            accentHex = 0xFFFF9DE2,
        ),
        MashupCandidateTrack(
            id = "m_3",
            title = "Starlight Symphony",
            artist = "Tokyo Synth Pop",
            bpm = 128,
            camelotKey = "8B",
            durationSec = 212,
            hookLyricA = "Yozora ni hibiku merodi dancing in the rain",
            hookLyricB = "Stardust echoes carry every chorus through the night",
            accentHex = 0xFF7CD4FF,
        ),
        MashupCandidateTrack(
            id = "m_4",
            title = "Velvet Horizon",
            artist = "Seoul Wave",
            bpm = 116,
            camelotKey = "7A",
            durationSec = 188,
            hookLyricA = "Binnaneun bamhaneul araeseo sing it loud",
            hookLyricB = "Hold the rhythm closer as the bass drops down",
            accentHex = 0xFFFFD84D,
        ),
        MashupCandidateTrack(
            id = "m_5",
            title = "Tu primo grande amore",
            artist = "Vincenzo Cantiello",
            bpm = 92,
            camelotKey = "10B",
            durationSec = 179,
            hookLyricA = "Tu primo grande amore che non scorderai",
            hookLyricB = "Every soaring note echoing across the hall",
            accentHex = 0xFFC7B8FF,
        ),
        MashupCandidateTrack(
            id = "m_6",
            title = "Going To Power Burst",
            artist = "R1SE",
            bpm = 132,
            camelotKey = "6A",
            durationSec = 201,
            hookLyricA = "Break through the horizon with full stage energy",
            hookLyricB = "Rising together on the beat drop nonstop",
            accentHex = 0xFF8CFF9B,
        ),
    )

    private fun parseCamelotNumber(key: String): Int =
        key.takeWhile { it.isDigit() }.toIntOrNull()?.coerceIn(1, 12) ?: 8

    private fun parseCamelotMode(key: String): Char =
        key.lastOrNull()?.uppercaseChar()?.takeIf { it == 'A' || it == 'B' } ?: 'A'

    fun computeBestPitchShift(keyA: String, keyB: String): Pair<Int, Int> {
        val nA = parseCamelotNumber(keyA)
        val nB = parseCamelotNumber(keyB)
        val mA = parseCamelotMode(keyA)
        val mB = parseCamelotMode(keyB)
        val wheelDist = minOf((nA - nB + 12) % 12, (nB - nA + 12) % 12)
        val modeBonus = if (mA == mB) 0 else 1
        // Convert Camelot circle-of-fifths step into compact semitone adjustment (-6..+6)
        val rawDiff = ((nA - nB + 12) % 12)
        val fifthsShift = if (rawDiff <= 6) rawDiff else rawDiff - 12
        val semitones = ((fifthsShift * 7) % 12).let { s ->
            when {
                s > 6 -> s - 12
                s < -6 -> s + 12
                else -> s
            }
        }.coerceIn(-4, 4)
        val compat = (100 - wheelDist * 9 - modeBonus * 5).coerceIn(58, 100)
        return semitones to compat
    }

    fun computeTargetBpm(bpmA: Int, bpmB: Int, style: MashupStylePreset): Int {
        val adjB = when {
            bpmB * 2 <= bpmA + 14 && bpmB * 2 >= bpmA - 14 -> bpmB * 2
            bpmB / 2 >= bpmA - 14 && bpmB / 2 <= bpmA + 14 -> bpmB / 2
            else -> bpmB
        }
        val avg = ((bpmA + adjB) / 2f).roundToInt()
        return when (style) {
            MashupStylePreset.SLOWED_VAPOR_BLEND -> (avg * 0.84f).roundToInt().coerceIn(72, 118)
            MashupStylePreset.HYPERPOP_SWITCH -> (avg * 1.12f).roundToInt().coerceIn(118, 168)
            else -> avg.coerceIn(84, 152)
        }
    }

    fun generateAutoMashup(
        trackA: MashupCandidateTrack,
        trackB: MashupCandidateTrack,
        style: MashupStylePreset = MashupStylePreset.CLUB_FLIP,
    ): MashupPlan {
        val targetBpm = computeTargetBpm(trackA.bpm, trackB.bpm, style)
        val (pitchShift, compat) = computeBestPitchShift(trackA.camelotKey, trackB.camelotKey)

        val sections = when (style) {
            MashupStylePreset.ROCK_SYNTH_ANTHEM -> listOf(
                MashupSectionBlock("rs1", "Atmospheric Chord Intro", 8, MashupVocalSource.INSTRUMENTAL, MashupBeatSource.DRUMS_A_CHORDS_B, 0.0f, 0.86f, 0, 0, MashupTransitionCurve.ECHO_TAIL_BLEND, "Warm chords from ${trackB.title} bloom beneath ${trackA.title} rhythm pulse"),
                MashupSectionBlock("rs2", "Verse 1 Guitar x Synth Bed", 16, MashupVocalSource.VOCAL_A, MashupBeatSource.DRUMS_A_CHORDS_B, 0.88f, 0.84f, 14, 16, MashupTransitionCurve.S_CURVE, "A vocal glides seamlessly over matched B chords: ${trackA.hookLyricA}"),
                MashupSectionBlock("rs3", "Pre-Chorus Tension Lift", 8, MashupVocalSource.CALL_RESPONSE, MashupBeatSource.BASS_B_GUITAR_A, 0.86f, 0.88f, 42, 40, MashupTransitionCurve.FILTER_SWEEP, "Lyric dialogue rises together: ${trackA.title} answers ${trackB.title}"),
                MashupSectionBlock("rs4", "Anthem Layered Chorus I", 16, MashupVocalSource.HARMONY_CHORUS, MashupBeatSource.HYBRID_AB, 0.92f, 0.95f, 58, 56, MashupTransitionCurve.ECHO_TAIL_BLEND, "Lead hook A harmonized with B counter-melody over full rock-synth drop"),
                MashupSectionBlock("rs5", "Verse 2 Bassline Weave", 16, MashupVocalSource.VOCAL_B, MashupBeatSource.BASS_B_GUITAR_A, 0.88f, 0.86f, 86, 84, MashupTransitionCurve.S_CURVE, "B vocal rides A lead guitar & drums: ${trackB.hookLyricA}"),
                MashupSectionBlock("rs6", "Emotional Acapella Bridge", 8, MashupVocalSource.CALL_RESPONSE, MashupBeatSource.FILTERED_B, 0.94f, 0.56f, 118, 114, MashupTransitionCurve.ECHO_TAIL_BLEND, "Soaring echo-tail vocal exchange before final impact"),
                MashupSectionBlock("rs7", "Final Climactic Dual Hook", 16, MashupVocalSource.HARMONY_CHORUS, MashupBeatSource.HYBRID_AB, 0.95f, 0.98f, 138, 136, MashupTransitionCurve.FILTER_SWEEP, "Peak harmonic fusion: both choruses & full stereo instrumentation locked"),
                MashupSectionBlock("rs8", "Resonant Reverb Outro", 8, MashupVocalSource.VOCAL_A, MashupBeatSource.DRUMS_A_CHORDS_B, 0.62f, 0.68f, 166, 164, MashupTransitionCurve.ECHO_TAIL_BLEND, "Sustained final chord & echoing lyric fade"),
            )
            MashupStylePreset.EMOTIONAL_VIBE_BLEND -> listOf(
                MashupSectionBlock("ev1", "Ambient Synth & Strings", 8, MashupVocalSource.INSTRUMENTAL, MashupBeatSource.FILTERED_B, 0.0f, 0.78f, 0, 4, MashupTransitionCurve.ECHO_TAIL_BLEND, "Lush harmonic bed establishes shared Camelot mood"),
                MashupSectionBlock("ev2", "Intimate Opening Verse", 16, MashupVocalSource.VOCAL_A, MashupBeatSource.DRUMS_A_CHORDS_B, 0.88f, 0.76f, 16, 18, MashupTransitionCurve.S_CURVE, "Vocal A breathes softly over Track B harmonic chords"),
                MashupSectionBlock("ev3", "Duet Pre-Chorus Interplay", 8, MashupVocalSource.CALL_RESPONSE, MashupBeatSource.BASS_B_GUITAR_A, 0.88f, 0.82f, 44, 42, MashupTransitionCurve.ECHO_TAIL_BLEND, "Seamless emotional line-by-line vocal weave"),
                MashupSectionBlock("ev4", "Full Harmonic Chorus", 16, MashupVocalSource.HARMONY_CHORUS, MashupBeatSource.HYBRID_AB, 0.92f, 0.90f, 62, 60, MashupTransitionCurve.S_CURVE, "Both hooks lock in lush stereo harmony"),
                MashupSectionBlock("ev5", "Reflective Bridge Swap", 12, MashupVocalSource.VOCAL_B, MashupBeatSource.DRUMS_A_CHORDS_B, 0.90f, 0.74f, 98, 96, MashupTransitionCurve.ECHO_TAIL_BLEND, "Track B carries the bridge over Track A's signature riff"),
                MashupSectionBlock("ev6", "Cathartic Finale & Tail", 16, MashupVocalSource.HARMONY_CHORUS, MashupBeatSource.HYBRID_AB, 0.94f, 0.92f, 130, 128, MashupTransitionCurve.ECHO_TAIL_BLEND, "Full emotional resolution with soft acoustic reverb decay"),
            )
            MashupStylePreset.CLUB_FLIP -> listOf(
                MashupSectionBlock("s1", "Intro Groove", 8, MashupVocalSource.INSTRUMENTAL, MashupBeatSource.BEAT_B, 0.0f, 0.90f, 0, 0, MashupTransitionCurve.FILTER_SWEEP, "Instrumental B opens the floor"),
                MashupSectionBlock("s2", "Verse 1 Flip", 16, MashupVocalSource.VOCAL_A, MashupBeatSource.BEAT_B, 0.86f, 0.82f, 16, 16, MashupTransitionCurve.S_CURVE, "A: ${trackA.hookLyricA}"),
                MashupSectionBlock("s3", "Pre-Chorus Trade", 8, MashupVocalSource.CALL_RESPONSE, MashupBeatSource.HYBRID_AB, 0.84f, 0.80f, 44, 42, MashupTransitionCurve.FILTER_SWEEP, "A <-> B: ${trackA.title} trades bars with ${trackB.title}"),
                MashupSectionBlock("s4", "Chorus Drop", 16, MashupVocalSource.DUAL_AB, MashupBeatSource.BEAT_B, 0.88f, 0.92f, 58, 56, MashupTransitionCurve.BEAT_CUT, "A+B: ${trackA.hookLyricB} / ${trackB.hookLyricA}"),
                MashupSectionBlock("s5", "Verse 2 Reversal", 16, MashupVocalSource.VOCAL_B, MashupBeatSource.BEAT_A, 0.86f, 0.84f, 88, 86, MashupTransitionCurve.S_CURVE, "B: ${trackB.hookLyricB}"),
                MashupSectionBlock("s6", "Filtered Bridge", 8, MashupVocalSource.VOCAL_A, MashupBeatSource.FILTERED_B, 0.92f, 0.62f, 122, 118, MashupTransitionCurve.FILTER_SWEEP, "Isolated Vocal A over warm low-pass Beat B"),
                MashupSectionBlock("s7", "Final Dual Climax", 16, MashupVocalSource.DUAL_AB, MashupBeatSource.HYBRID_AB, 0.92f, 0.95f, 142, 140, MashupTransitionCurve.BEAT_CUT, "Full vocal & instrumental mashup drop"),
                MashupSectionBlock("s8", "Studio Outro", 8, MashupVocalSource.INSTRUMENTAL, MashupBeatSource.BEAT_A, 0.20f, 0.72f, 168, 166, MashupTransitionCurve.LINEAR, "Smooth Beat A tail fadeout"),
            )
            MashupStylePreset.LYRIC_PING_PONG -> listOf(
                MashupSectionBlock("p1", "Drum Cue Intro", 4, MashupVocalSource.INSTRUMENTAL, MashupBeatSource.DRUM_BREAK, 0.0f, 0.88f, 0, 0, MashupTransitionCurve.BEAT_CUT, "Beat-matched drum pick-up"),
                MashupSectionBlock("p2", "Ping-Pong Verse A/B", 16, MashupVocalSource.CALL_RESPONSE, MashupBeatSource.BEAT_B, 0.90f, 0.80f, 18, 16, MashupTransitionCurve.BEAT_CUT, "4 bars A -> 4 bars B rapid vocal exchange"),
                MashupSectionBlock("p3", "Hook Answer", 8, MashupVocalSource.VOCAL_B, MashupBeatSource.BEAT_A, 0.88f, 0.82f, 48, 46, MashupTransitionCurve.S_CURVE, "B answers A over Beat A"),
                MashupSectionBlock("p4", "Double-Time Exchange", 16, MashupVocalSource.CALL_RESPONSE, MashupBeatSource.HYBRID_AB, 0.92f, 0.88f, 64, 62, MashupTransitionCurve.FILTER_SWEEP, "2 bars A <-> 2 bars B call-and-response"),
                MashupSectionBlock("p5", "Stacked Chorus", 16, MashupVocalSource.DUAL_AB, MashupBeatSource.HYBRID_AB, 0.90f, 0.92f, 96, 94, MashupTransitionCurve.BEAT_CUT, "Both choruses harmonize at target BPM"),
                MashupSectionBlock("p6", "Echo Outro", 8, MashupVocalSource.VOCAL_A, MashupBeatSource.FILTERED_B, 0.74f, 0.65f, 144, 142, MashupTransitionCurve.LINEAR, "Vocal A ad-lib echo fade"),
            )
            MashupStylePreset.DUAL_CHORUS_CLIMAX -> listOf(
                MashupSectionBlock("d1", "Track A Opening", 8, MashupVocalSource.VOCAL_A, MashupBeatSource.BEAT_A, 0.88f, 0.82f, 12, 0, MashupTransitionCurve.S_CURVE, "Opens cleanly with Track A"),
                MashupSectionBlock("d2", "Track B Entry", 8, MashupVocalSource.VOCAL_B, MashupBeatSource.BEAT_B, 0.88f, 0.82f, 32, 16, MashupTransitionCurve.FILTER_SWEEP, "Transitions seamlessly into Track B"),
                MashupSectionBlock("d3", "Tension Build", 8, MashupVocalSource.CALL_RESPONSE, MashupBeatSource.FILTERED_B, 0.85f, 0.76f, 52, 44, MashupTransitionCurve.FILTER_SWEEP, "Rising filter tension across both vocals"),
                MashupSectionBlock("d4", "Mega Chorus I", 16, MashupVocalSource.DUAL_AB, MashupBeatSource.HYBRID_AB, 0.92f, 0.94f, 64, 58, MashupTransitionCurve.BEAT_CUT, "Dual chorus harmony lock"),
                MashupSectionBlock("d5", "Vocal B Solo Bridge", 8, MashupVocalSource.VOCAL_B, MashupBeatSource.BEAT_A, 0.90f, 0.75f, 112, 108, MashupTransitionCurve.S_CURVE, "Vocal B shines over Beat A"),
                MashupSectionBlock("d6", "Mega Chorus Finale", 16, MashupVocalSource.DUAL_AB, MashupBeatSource.HYBRID_AB, 0.95f, 0.96f, 136, 132, MashupTransitionCurve.BEAT_CUT, "Full climax with layered harmonies"),
            )
            MashupStylePreset.SLOWED_VAPOR_BLEND -> listOf(
                MashupSectionBlock("v1", "Warm Tape Intro", 8, MashupVocalSource.INSTRUMENTAL, MashupBeatSource.FILTERED_B, 0.0f, 0.78f, 0, 4, MashupTransitionCurve.LINEAR, "Half-time analog tape swell"),
                MashupSectionBlock("v2", "Dreamy Vocal A", 16, MashupVocalSource.VOCAL_A, MashupBeatSource.FILTERED_B, 0.84f, 0.76f, 20, 22, MashupTransitionCurve.S_CURVE, "Pitched warm vocal A over lush beat B"),
                MashupSectionBlock("v3", "Floating Exchange", 16, MashupVocalSource.CALL_RESPONSE, MashupBeatSource.HYBRID_AB, 0.80f, 0.74f, 56, 54, MashupTransitionCurve.S_CURVE, "Slow-motion lyric trade"),
                MashupSectionBlock("v4", "Vapor Chorus", 16, MashupVocalSource.DUAL_AB, MashupBeatSource.BEAT_A, 0.86f, 0.82f, 92, 90, MashupTransitionCurve.LINEAR, "Warm dual-chorus tape wash"),
                MashupSectionBlock("v5", "Midnight Fade", 8, MashupVocalSource.INSTRUMENTAL, MashupBeatSource.FILTERED_B, 0.15f, 0.62f, 150, 148, MashupTransitionCurve.LINEAR, "Gentle tape slowdown outro"),
            )
            MashupStylePreset.HYPERPOP_SWITCH -> listOf(
                MashupSectionBlock("h1", "Glitch Drop", 4, MashupVocalSource.VOCAL_A, MashupBeatSource.BEAT_B, 0.92f, 0.90f, 14, 12, MashupTransitionCurve.BEAT_CUT, "Instant high-energy stem drop"),
                MashupSectionBlock("h2", "4-Bar Chop B", 4, MashupVocalSource.VOCAL_B, MashupBeatSource.BEAT_A, 0.92f, 0.90f, 26, 24, MashupTransitionCurve.BEAT_CUT, "Snap cut to Vocal B + Beat A"),
                MashupSectionBlock("h3", "Rapid Ping-Pong", 8, MashupVocalSource.CALL_RESPONSE, MashupBeatSource.DRUM_BREAK, 0.94f, 0.88f, 44, 42, MashupTransitionCurve.BEAT_CUT, "Chopped call-and-response exchange"),
                MashupSectionBlock("h4", "Overdrive Hook", 16, MashupVocalSource.DUAL_AB, MashupBeatSource.HYBRID_AB, 0.94f, 0.96f, 64, 62, MashupTransitionCurve.FILTER_SWEEP, "Full hyperpop dual-vocal peak"),
                MashupSectionBlock("h5", "Beat Flip Reprise", 8, MashupVocalSource.VOCAL_A, MashupBeatSource.BEAT_B, 0.90f, 0.92f, 118, 116, MashupTransitionCurve.BEAT_CUT, "High-tempo closing flip"),
            )
            MashupStylePreset.ACOUSTIC_DROP -> listOf(
                MashupSectionBlock("a1", "Stripped Vocal A", 8, MashupVocalSource.VOCAL_A, MashupBeatSource.FILTERED_B, 0.94f, 0.42f, 10, 8, MashupTransitionCurve.LINEAR, "Intimate isolated vocal opening"),
                MashupSectionBlock("a2", "Duet Verse", 16, MashupVocalSource.CALL_RESPONSE, MashupBeatSource.BEAT_A, 0.88f, 0.68f, 36, 34, MashupTransitionCurve.S_CURVE, "Vocal A and Vocal B weave together"),
                MashupSectionBlock("a3", "Full Beat Explosion", 16, MashupVocalSource.DUAL_AB, MashupBeatSource.HYBRID_AB, 0.92f, 0.95f, 66, 64, MashupTransitionCurve.BEAT_CUT, "Massive chorus percussion drop"),
                MashupSectionBlock("a4", "Vocal B Encore", 12, MashupVocalSource.VOCAL_B, MashupBeatSource.BEAT_B, 0.90f, 0.86f, 110, 108, MashupTransitionCurve.S_CURVE, "Soaring Vocal B reprise"),
                MashupSectionBlock("a5", "Acoustic Resolve", 8, MashupVocalSource.VOCAL_A, MashupBeatSource.FILTERED_B, 0.82f, 0.48f, 152, 150, MashupTransitionCurve.LINEAR, "Intimate stripped ending"),
            )
        }

        return MashupPlan(
            trackA = trackA,
            trackB = trackB,
            style = style,
            targetBpm = targetBpm,
            trackBPitchShiftSemitones = pitchShift,
            harmonicCompatibilityPercent = compat,
            vocalIsolationStrength = 0.86f,
            subBassGlue = 0.72f,
            crossfadeMs = if (style == MashupStylePreset.HYPERPOP_SWITCH) 180 else 650,
            sections = sections,
        )
    }
}
