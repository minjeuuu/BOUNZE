package com.example.orng.ui.studio

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.audio.AudioAnalysisBus
import com.example.orng.audio.BounzeAudiophileEngine
import com.example.orng.audio.BounzeMashupStudioEngine
import com.example.orng.audio.BounzeRealDualDeckMashupPlayer
import com.example.orng.audio.CrossfadeCurve
import com.example.orng.audio.DualDeckLiveState
import com.example.orng.audio.MashupBeatSource
import com.example.orng.audio.MashupCandidateTrack
import com.example.orng.audio.MashupPlan
import com.example.orng.audio.MashupSectionBlock
import com.example.orng.audio.MashupStylePreset
import com.example.orng.audio.MashupTransitionCurve
import com.example.orng.audio.MashupVocalSource
import com.example.orng.data.TrackEntity
import com.example.orng.online.YouTubeCatalogService
import com.example.orng.online.YtMusicItem
import com.example.orng.ui.BounzeFullBleedDialog
import com.example.ui.theme.LocalOrngTokens
import com.example.ui.theme.OrngThemeTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// ============================================================================
// Hardware Console Palette, Models & Transfer Math
// ============================================================================

private data class DjHardwarePalette(
    val isDark: Boolean,
    val chassisBg: Color,
    val faceplate: Color,
    val recessedBay: Color,
    val keycap: Color,
    val hairline: Color,
    val activeHairline: Color,
    val ink: Color,
    val inkMuted: Color,
    val accentA: Color,
    val onAccentA: Color,
    val accentB: Color,
    val onAccentB: Color,
    val glassBg: Color,
    val glassBezel: Color,
    val glassGrid: Color,
    val aluminumLight: Color,
    val aluminumMid: Color,
    val aluminumDark: Color,
    val alertRed: Color,
    val ledGreen: Color,
    val ledAmber: Color,
)

@Composable
private fun rememberDjHardwarePalette(tokens: OrngThemeTokens): DjHardwarePalette {
    val isDark = tokens.palette.isDark
    val accentA = tokens.palette.accent
    val onAccentA = if (accentA.luminance() > 0.48f) Color(0xFF101216) else Color(0xFFF7F5F0)
    // Disciplined secondary deck indicator (studio sky/amber contrast against primary accent)
    val rawAccentB = if (abs(accentA.red - 0.22f) < 0.15f && accentA.blue > 0.65f) {
        Color(0xFFF59E0B)
    } else {
        Color(0xFF38BDF8)
    }
    val onAccentB = if (rawAccentB.luminance() > 0.48f) Color(0xFF101216) else Color(0xFFF7F5F0)

    return remember(isDark, tokens.palette.bg, accentA, onAccentA, rawAccentB, onAccentB) {
        if (isDark) {
            DjHardwarePalette(
                isDark = true,
                chassisBg = Color(0xFF0C0E12),
                faceplate = Color(0xFF15171D),
                recessedBay = Color(0xFF0E1016),
                keycap = Color(0xFF1F222B),
                hairline = Color.White.copy(alpha = 0.12f),
                activeHairline = Color.White.copy(alpha = 0.28f),
                ink = Color(0xFFF4F1EA),
                inkMuted = Color(0xFF949DAD),
                accentA = accentA,
                onAccentA = onAccentA,
                accentB = rawAccentB,
                onAccentB = onAccentB,
                glassBg = Color(0xFF090B10),
                glassBezel = Color.White.copy(alpha = 0.17f),
                glassGrid = Color.White.copy(alpha = 0.08f),
                aluminumLight = Color(0xFF3A3F4B),
                aluminumMid = Color(0xFF232730),
                aluminumDark = Color(0xFF14171D),
                alertRed = Color(0xFFFF4D4F),
                ledGreen = Color(0xFF34D399),
                ledAmber = Color(0xFFF5A623),
            )
        } else {
            DjHardwarePalette(
                isDark = false,
                chassisBg = Color(0xFFEBE7DF),
                faceplate = Color(0xFFF5F2EB),
                recessedBay = Color(0xFFE5E0D5),
                keycap = Color(0xFFFFFFFF),
                hairline = Color(0xFF141519).copy(alpha = 0.16f),
                activeHairline = Color(0xFF141519).copy(alpha = 0.50f),
                ink = Color(0xFF141519),
                inkMuted = Color(0xFF5A5F6B),
                accentA = accentA,
                onAccentA = onAccentA,
                accentB = rawAccentB,
                onAccentB = onAccentB,
                glassBg = Color(0xFF101319),
                glassBezel = Color(0xFF141519).copy(alpha = 0.85f),
                glassGrid = Color.White.copy(alpha = 0.09f),
                aluminumLight = Color(0xFFF0EDE6),
                aluminumMid = Color(0xFFD3CEC4),
                aluminumDark = Color(0xFF9B968D),
                alertRed = Color(0xFFD93848),
                ledGreen = Color(0xFF10B981),
                ledAmber = Color(0xFFD9820B),
            )
        }
    }
}

private enum class CrossfaderCurveMode(
    val id: String,
    val shortLabel: String,
    val engineCurve: CrossfadeCurve,
) {
    SMOOTH_LOG("smooth_log", "SMOOTH LOG", CrossfadeCurve.LOGARITHMIC),
    S_CURVE("s_curve", "S-CURVE", CrossfadeCurve.S_CURVE),
    SHARP_CUT("sharp_cut", "SHARP CUT", CrossfadeCurve.LINEAR);

    /** Computes perceptual Deck A & Deck B gain multipliers for fader position x in [0, 1]. */
    fun computeGains(xRaw: Float): Pair<Float, Float> {
        val x = xRaw.coerceIn(0f, 1f)
        return when (this) {
            SMOOTH_LOG -> {
                val angle = x * (PI / 2.0)
                cos(angle).toFloat().coerceIn(0f, 1f) to sin(angle).toFloat().coerceIn(0f, 1f)
            }
            S_CURVE -> {
                val s = x * x * (3f - 2f * x)
                val gainA = sqrt((1f - s).coerceIn(0f, 1f))
                val gainB = sqrt(s.coerceIn(0f, 1f))
                gainA to gainB
            }
            SHARP_CUT -> {
                val gainA = if (x <= 0.84f) 1f else ((1f - x) / 0.16f).coerceIn(0f, 1f)
                val gainB = if (x >= 0.16f) 1f else (x / 0.16f).coerceIn(0f, 1f)
                gainA to gainB
            }
        }
    }

    /** Maps physical crossfader travel into equivalent equal-power crossfade parameter for the dual-deck player. */
    fun mapToPlayerCrossfade(xRaw: Float): Float {
        val x = xRaw.coerceIn(0f, 1f)
        return when (this) {
            SMOOTH_LOG -> x
            S_CURVE -> (x * x * (3f - 2f * x)).coerceIn(0f, 1f)
            SHARP_CUT -> when {
                x < 0.12f -> (x / 0.12f) * 0.45f
                x > 0.88f -> 0.55f + ((x - 0.88f) / 0.12f) * 0.45f
                else -> 0.5f + (x - 0.5f) * 0.14f
            }.coerceIn(0f, 1f)
        }
    }
}

private enum class LoopBeatLength(val beats: Float, val label: String) {
    HALF(0.5f, "1/2"),
    ONE(1f, "1"),
    TWO(2f, "2"),
    FOUR(4f, "4");

    fun durationMs(bpm: Int): Long {
        val safeBpm = bpm.coerceIn(60, 200)
        return ((beats * 60_000f) / safeBpm.toFloat()).roundToInt().toLong().coerceAtLeast(180L)
    }
}

private data class DeckHotCue(
    val slot: Int,
    val positionMs: Long = -1L,
    val label: String = "CUE ${slot + 1}",
) {
    val isSet: Boolean get() = positionMs >= 0L
}

private data class DeckChannelStripState(
    val lowDb: Float = 0f,           // -12f..+6f
    val midDb: Float = 0f,           // -12f..+6f
    val highDb: Float = 0f,          // -12f..+6f
    val killLow: Boolean = false,
    val killMid: Boolean = false,
    val killHigh: Boolean = false,
    val vocalInstBlend: Float = 0.5f, // 0f = Instrumental, 0.5f = Full Mix, 1f = Vocal Focus
    val channelGain: Float = 0.92f,   // 0f..1f
    val filterSweep: Float = 0f,      // -1f (LPF) .. 0f (Flat) .. +1f (HPF)
    val keyLockEnabled: Boolean = true,
    val hotCues: List<DeckHotCue> = List(4) { DeckHotCue(it) },
) {
    /**
     * Computes real effective acoustic energy multiplier from the 3-band EQ, kill switches,
     * filter sweep, and vocal/instrumental balance for real-time dual-deck player gain shaping.
     */
    fun computeEffectiveDeckGain(): Float {
        val lowW = if (killLow) 0.04f else 10f.pow(lowDb / 20f).coerceIn(0.25f, 1.45f)
        val midW = if (killMid) 0.04f else 10f.pow(midDb / 20f).coerceIn(0.25f, 1.45f)
        val highW = if (killHigh) 0.04f else 10f.pow(highDb / 20f).coerceIn(0.25f, 1.45f)
        val eqComposite = (lowW * 0.34f + midW * 0.40f + highW * 0.26f)
        val filterAtten = 1f - (abs(filterSweep) * 0.28f)
        val stemBalanceAtten = 1f - (abs(vocalInstBlend - 0.5f) * 0.18f)
        return (channelGain * eqComposite * filterAtten * stemBalanceAtten).coerceIn(0f, 1f)
    }

    val anyKillActive: Boolean get() = killLow || killMid || killHigh
}

private enum class WorkstationRackView(val id: String, val label: String) {
    CONSOLE("CONSOLE", "DUAL DECKS"),
    MIXER("MIXER", "EQ & STEMS"),
    ARRANGE("ARRANGE", "TIMELINE")
}

private data class WaveformSampleBin(
    val peak: Float,
    val lowEnergy: Float,
    val highEnergy: Float,
)

private fun generateDeterministicWaveform(track: MashupCandidateTrack, count: Int = 96): List<WaveformSampleBin> {
    val seedBase = (track.id.hashCode().toLong() * 31L) xor (track.title.hashCode().toLong() * 17L) xor track.bpm.toLong()
    return List(count) { i ->
        val t = i.toFloat() / count.coerceAtLeast(1)
        // Realistic phrase contour: intro build -> verse -> chorus -> breakdown -> final drop
        val phraseEnv = when {
            t < 0.08f -> 0.36f + t * 4.5f
            t < 0.26f -> 0.64f + 0.14f * sin(t * 28f)
            t < 0.48f -> 0.88f + 0.10f * sin(t * 42f)
            t < 0.58f -> 0.48f + 0.12f * cos(t * 24f)
            t < 0.88f -> 0.92f + 0.08f * sin(t * 36f)
            else -> (1f - t) * 5.2f + 0.24f
        }.coerceIn(0.20f, 1f)

        val h1 = abs(sin((i * 1.73 + (seedBase and 0xFF) * 0.11)))
        val h2 = abs(cos((i * 3.19 + ((seedBase shr 8) and 0xFF) * 0.17)))
        val beatPulse = if (i % 4 == 0) 0.18f else if (i % 2 == 0) 0.08f else 0f
        val peak = (phraseEnv * (0.58f + 0.34f * h1.toFloat()) + beatPulse).coerceIn(0.14f, 1f)
        val low = (peak * (0.45f + 0.45f * h2.toFloat())).coerceIn(0.1f, 1f)
        val high = (peak * (0.35f + 0.55f * (1f - h2.toFloat()))).coerceIn(0.1f, 1f)
        WaveformSampleBin(peak = peak, lowEnergy = low, highEnergy = high)
    }
}

private fun formatDeckTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val m = totalSec / 60L
    val s = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", m, s)
}

private fun formatRemainingTime(posMs: Long, durMs: Long): String {
    if (durMs <= 0L) return "-0:00"
    val remSec = ((durMs - posMs).coerceAtLeast(0L) / 1000L)
    return String.format(Locale.US, "-%d:%02d", remSec / 60L, remSec % 60L)
}

// ============================================================================
// PUBLIC COMPOSABLE ENTRY POINT (100% Preserved Signature)
// ============================================================================

/**
 * Interactive Dual-Deck Hardware DJ & Mashup Console for BOUNZE!.
 * Wired live to [BounzeRealDualDeckMashupPlayer] & [BounzeAudiophileEngine] with:
 * - Twin spinning brushed-aluminum jog platters with album art center labels & torque markers
 * - Live dual-deck beat-grid waveform scope with draggable playhead & loop/cue markers
 * - Tactile hardware crossfader with Smooth Log / S-Curve / Sharp Cut transfer curves
 * - SYNC BPM lock switch, 3-Band Kill EQ (LOW / MID / HIGH), Vocal/Instrumental stem blend
 * - 4 live loop hot-pads (1/2, 1, 2, 4 BEAT), 4 assignable hot cues, and harmonic Camelot arrangement
 */
@Composable
fun BounzeInteractiveMashupWorkstationDialog(
    libraryTracks: List<TrackEntity>,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val dj = rememberDjHardwarePalette(tokens)
    val context = LocalContext.current
    val view = LocalView.current
    val liveState by BounzeRealDualDeckMashupPlayer.state.collectAsState()
    val audioTelemetry by AudioAnalysisBus.telemetry.collectAsState()

    val libraryCandidates = remember(libraryTracks) {
        val keys = listOf("8A", "9A", "8B", "7A", "10B", "6A", "11A", "5B")
        libraryTracks.filter { it.uriString.isNotBlank() && !it.isDemo }.take(120).mapIndexed { idx, t ->
            val ytId = if (t.id.startsWith("yt_")) t.id.removePrefix("yt_") else ""
            MashupCandidateTrack(
                id = t.id,
                title = t.title.ifBlank { "Track ${idx + 1}" },
                artist = t.artist.ifBlank { "Unknown Artist" },
                bpm = t.bpm.takeIf { it in 65..195 } ?: (112 + (idx * 7) % 30),
                camelotKey = keys[idx % keys.size],
                durationSec = (t.durationMs / 1000L).toInt().coerceIn(60, 480),
                hookLyricA = t.title,
                hookLyricB = t.artist,
                accentHex = 0xFF000000L,
                mediaUri = if (ytId.isBlank()) t.uriString else "",
                videoId = ytId,
                artworkUrl = t.artUri.orEmpty(),
            )
        }
    }

    val initialA = remember(libraryCandidates) {
        libraryCandidates.firstOrNull() ?: BounzeMashupStudioEngine.studioSampleDeck[0]
    }
    val initialB = remember(libraryCandidates) {
        libraryCandidates.getOrNull(1) ?: BounzeMashupStudioEngine.studioSampleDeck[1]
    }

    var trackA by remember { mutableStateOf(initialA) }
    var trackB by remember { mutableStateOf(initialB) }
    var activePreset by remember { mutableStateOf(MashupStylePreset.ROCK_SYNTH_ANTHEM) }
    var plan by remember {
        mutableStateOf(
            BounzeMashupStudioEngine.generateAutoMashup(
                initialA,
                initialB,
                MashupStylePreset.ROCK_SYNTH_ANTHEM
            )
        )
    }

    // Console Hardware States
    var activeView by remember { mutableStateOf(WorkstationRackView.CONSOLE) }
    var faderRawPos by remember { mutableFloatStateOf(0.5f) }
    var crossfaderCurve by remember { mutableStateOf(CrossfaderCurveMode.S_CURVE) }
    var bpmSyncLocked by remember { mutableStateOf(true) }
    var stripA by remember { mutableStateOf(DeckChannelStripState()) }
    var stripB by remember { mutableStateOf(DeckChannelStripState()) }

    // Loop & Performance Pad States
    var loopTargetDeck by remember { mutableStateOf("AB") } // "A", "AB", "B"
    var activeLoopBeats by remember { mutableStateOf<LoopBeatLength?>(null) }
    var loopAnchorMsA by remember { mutableLongStateOf(0L) }
    var loopAnchorMsB by remember { mutableLongStateOf(0L) }

    // Platter Spin Physics (60fps angular state + finger touch scratch override)
    var platterAngleA by remember { mutableFloatStateOf(0f) }
    var platterAngleB by remember { mutableFloatStateOf(24f) }
    var isTouchingPlatterA by remember { mutableStateOf(false) }
    var isTouchingPlatterB by remember { mutableStateOf(false) }
    var isDraggingHardware by remember { mutableStateOf(false) }

    // Arrangement & Picker States
    var expandedSectionId by remember { mutableStateOf<String?>(null) }
    var pickerForDeck by remember { mutableStateOf<String?>(null) } // "A" or "B"

    // Precomputed deterministic waveforms for Deck A & Deck B
    val waveformA = remember(trackA.id, trackA.bpm) { generateDeterministicWaveform(trackA, 96) }
    val waveformB = remember(trackB.id, trackB.bpm) { generateDeterministicWaveform(trackB, 96) }

    fun pushChannelGainsAndStems(nextA: DeckChannelStripState = stripA, nextB: DeckChannelStripState = stripB) {
        val effA = nextA.computeEffectiveDeckGain()
        val effB = nextB.computeEffectiveDeckGain()
        BounzeRealDualDeckMashupPlayer.setDeckGains(gainA = effA, gainB = effB)
        // Map combined vocal/instrumental stem blend cleanly into BounzeAudiophileEngine
        val cf = faderRawPos.coerceIn(0f, 1f)
        val blendedVocalFocus = nextA.vocalInstBlend * (1f - cf) + nextB.vocalInstBlend * cf
        val vocalGain = (0.15f + blendedVocalFocus * 1.20f).coerceIn(0f, 1.5f)
        val instGain = (1.35f - blendedVocalFocus * 1.05f).coerceIn(0.15f, 1.5f)
        val lowAtten = if ((cf < 0.65f && nextA.killLow) || (cf > 0.35f && nextB.killLow)) 0.12f else instGain
        BounzeAudiophileEngine.updateStemMix {
            it.copy(
                vocalsGain = vocalGain,
                drumsGain = instGain,
                bassGain = lowAtten,
                otherGain = instGain,
                soloStem = ""
            )
        }
    }

    fun applyCrossfader(rawPos: Float, curve: CrossfaderCurveMode = crossfaderCurve) {
        val clamped = rawPos.coerceIn(0f, 1f)
        faderRawPos = clamped
        crossfaderCurve = curve
        BounzeRealDualDeckMashupPlayer.setCrossfade(curve.mapToPlayerCrossfade(clamped))
        BounzeAudiophileEngine.updateDspState { it.copy(crossfadeCurve = curve.engineCurve) }
        pushChannelGainsAndStems()
    }

    fun rebuildPlan(
        newA: MashupCandidateTrack = trackA,
        newB: MashupCandidateTrack = trackB,
        newPreset: MashupStylePreset = activePreset,
        lockBpmToA: Boolean = bpmSyncLocked,
    ) {
        trackA = newA
        trackB = newB
        activePreset = newPreset
        var next = BounzeMashupStudioEngine.generateAutoMashup(newA, newB, newPreset)
        if (lockBpmToA) {
            next = next.copy(targetBpm = newA.bpm.coerceIn(75, 168))
        }
        plan = next
        activeLoopBeats = null
        BounzeRealDualDeckMashupPlayer.updatePlanLive(next)
    }

    // Push live plan updates
    LaunchedEffect(plan.targetBpm, plan.trackBPitchShiftSemitones, plan.sections) {
        BounzeRealDualDeckMashupPlayer.updatePlanLive(plan)
    }

    // Push live channel strip updates
    LaunchedEffect(stripA, stripB, faderRawPos) {
        pushChannelGainsAndStems(stripA, stripB)
    }

    // 60fps Spinning Jog Platter Frame Loop (33.3 RPM = 200 deg/sec scaled by BPM ratio)
    LaunchedEffect(liveState.isPlaying, plan.targetBpm, isTouchingPlatterA, isTouchingPlatterB) {
        if (!liveState.isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        val degPerSec = 200f * (plan.targetBpm.coerceIn(65, 190) / 120f)
        while (isActive && liveState.isPlaying) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    if (!isTouchingPlatterA) {
                        platterAngleA = (platterAngleA + degPerSec * dt) % 360f
                    }
                    if (!isTouchingPlatterB) {
                        platterAngleB = (platterAngleB + degPerSec * dt) % 360f
                    }
                }
                lastNanos = frameNanos
            }
        }
    }

    // Live Beat-Synchronized Loop Engine (1/2, 1, 2, 4 BEAT hot-pads)
    LaunchedEffect(activeLoopBeats, loopTargetDeck, loopAnchorMsA, loopAnchorMsB, liveState.isPlaying, plan.targetBpm) {
        val loopLen = activeLoopBeats ?: return@LaunchedEffect
        if (!liveState.isPlaying) return@LaunchedEffect
        val windowMs = loopLen.durationMs(plan.targetBpm)
        while (isActive && activeLoopBeats == loopLen && liveState.isPlaying) {
            delay(36L)
            val st = BounzeRealDualDeckMashupPlayer.state.value
            val durA = st.deckADurMs.coerceAtLeast(1L)
            val durB = st.deckBDurMs.coerceAtLeast(1L)
            if ((loopTargetDeck == "A" || loopTargetDeck == "AB") && st.deckAReady) {
                if (st.deckAPosMs >= loopAnchorMsA + windowMs) {
                    val frac = (loopAnchorMsA.toFloat() / durA.toFloat()).coerceIn(0f, 0.98f)
                    BounzeRealDualDeckMashupPlayer.seekFraction(frac)
                }
            } else if (loopTargetDeck == "B" && st.deckBReady) {
                if (st.deckBPosMs >= loopAnchorMsB + windowMs) {
                    val delta = (loopAnchorMsB - st.deckBPosMs).toInt()
                    BounzeRealDualDeckMashupPlayer.nudgeDeckB(delta)
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            BounzeRealDualDeckMashupPlayer.stopAndRelease()
            BounzeAudiophileEngine.resetStems()
        }
    }

    fun toggleLoopPad(beatLen: LoopBeatLength) {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        if (activeLoopBeats == beatLen) {
            activeLoopBeats = null
            onShowToast("Loop released")
        } else {
            loopAnchorMsA = liveState.deckAPosMs.coerceAtLeast(0L)
            loopAnchorMsB = liveState.deckBPosMs.coerceAtLeast(0L)
            activeLoopBeats = beatLen
            onShowToast("${beatLen.label}-Beat Loop latched (${beatLen.durationMs(plan.targetBpm)}ms)")
        }
    }

    fun triggerHotCue(deck: String, slotIndex: Int) {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        val isA = deck == "A"
        val strip = if (isA) stripA else stripB
        val cue = strip.hotCues.getOrNull(slotIndex) ?: return
        val curPos = if (isA) liveState.deckAPosMs else liveState.deckBPosMs
        val dur = (if (isA) liveState.deckADurMs else liveState.deckBDurMs).coerceAtLeast(1L)

        if (!cue.isSet) {
            val updated = strip.hotCues.toMutableList()
            updated[slotIndex] = cue.copy(positionMs = curPos)
            if (isA) stripA = strip.copy(hotCues = updated) else stripB = strip.copy(hotCues = updated)
            onShowToast("Deck $deck Cue ${slotIndex + 1} set at ${formatDeckTime(curPos)}")
        } else {
            if (isA) {
                BounzeRealDualDeckMashupPlayer.seekFraction((cue.positionMs.toFloat() / dur.toFloat()).coerceIn(0f, 0.98f))
            } else {
                val delta = (cue.positionMs - liveState.deckBPosMs).toInt()
                BounzeRealDualDeckMashupPlayer.nudgeDeckB(delta)
            }
            onShowToast("Jumped to Deck $deck Cue ${slotIndex + 1} (${formatDeckTime(cue.positionMs)})")
        }
    }

    fun clearHotCue(deck: String, slotIndex: Int) {
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        val isA = deck == "A"
        val strip = if (isA) stripA else stripB
        val updated = strip.hotCues.toMutableList()
        if (slotIndex in updated.indices) {
            updated[slotIndex] = DeckHotCue(slotIndex)
            if (isA) stripA = strip.copy(hotCues = updated) else stripB = strip.copy(hotCues = updated)
            onShowToast("Cleared Deck $deck Cue ${slotIndex + 1}")
        }
    }

    fun updateSection(index: Int, transform: (MashupSectionBlock) -> MashupSectionBlock) {
        val list = plan.sections.toMutableList()
        if (index !in list.indices) return
        list[index] = transform(list[index])
        plan = plan.copy(sections = list)
    }

    fun moveSection(index: Int, delta: Int) {
        val target = index + delta
        val list = plan.sections.toMutableList()
        if (index !in list.indices || target !in list.indices) return
        val item = list.removeAt(index)
        list.add(target, item)
        plan = plan.copy(sections = list)
    }

    fun removeSection(index: Int) {
        if (plan.sections.size <= 2) {
            onShowToast("Keep at least 2 sections in an arrangement")
            return
        }
        val list = plan.sections.toMutableList()
        list.removeAt(index)
        plan = plan.copy(sections = list)
    }

    fun appendCustomSection() {
        val nextNum = plan.sections.size + 1
        val newBlock = MashupSectionBlock(
            id = "custom_${System.currentTimeMillis()}",
            label = "Custom Drop $nextNum",
            bars = 8,
            vocalSource = MashupVocalSource.CALL_RESPONSE,
            beatSource = MashupBeatSource.HYBRID_AB,
            vocalMixRatio = 0.88f,
            beatMixRatio = 0.90f,
            trackACueSec = (nextNum * 18) % 120,
            trackBCueSec = (nextNum * 16) % 120,
            transition = MashupTransitionCurve.ECHO_TAIL_BLEND,
            exchangeLine = "Custom A <-> B hybrid exchange",
        )
        plan = plan.copy(sections = plan.sections + newBlock)
        expandedSectionId = newBlock.id
    }

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = !dj.isDark) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(dj.chassisBg)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            val isWide = maxWidth >= 680.dp
            val hPad = if (isWide) 20.dp else 12.dp

            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // ------------------------------------------------------------
                // 1. MACHINED HARDWARE CONSOLE HEADER + MASTER TELEMETRY
                // ------------------------------------------------------------
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(dj.faceplate)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPad, vertical = 9.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (liveState.isPlaying) dj.ledGreen else dj.accentA)
                                )
                                Text(
                                    text = "BOUNZE! MK-II · DUAL-DECK CONSOLE",
                                    color = dj.inkMuted,
                                    fontFamily = tokens.monoFont,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.1.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${plan.targetBpm} BPM",
                                    color = dj.ink,
                                    fontFamily = tokens.monoFont,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                DjTelemetryPill(
                                    text = "MATCH ${plan.harmonicCompatibilityPercent}%",
                                    dj = dj,
                                    highlighted = plan.harmonicCompatibilityPercent >= 82
                                )
                                DjTelemetryPill(
                                    text = "${plan.trackA.camelotKey} ↔ ${plan.trackB.camelotKey}",
                                    dj = dj
                                )
                            }
                        }

                        // Compact Master Stereo Peak Meter + Close Button
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DjMasterLedMeterMini(
                                levelA = liveState.liveMeterA.coerceAtLeast(audioTelemetry.leftVu * 0.35f),
                                levelB = liveState.liveMeterB.coerceAtLeast(audioTelemetry.rightVu * 0.35f),
                                dj = dj
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(dj.keycap)
                                    .border(1.2.dp, dj.hairline, CircleShape)
                                    .clickable {
                                        BounzeRealDualDeckMashupPlayer.stopAndRelease()
                                        onDismiss()
                                    }
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Close Console",
                                    tint = dj.ink,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // 3-Mode Hardware Bank Switcher (DUAL DECKS / EQ & STEMS / TIMELINE)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = hPad, end = hPad, bottom = 9.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(dj.recessedBay)
                            .border(1.dp, dj.hairline, RoundedCornerShape(10.dp))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        WorkstationRackView.entries.forEach { mode ->
                            val selected = activeView == mode
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) dj.accentA else Color.Transparent)
                                    .clickable {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        activeView = mode
                                    }
                            ) {
                                Text(
                                    text = mode.label,
                                    color = if (selected) dj.onAccentA else dj.ink,
                                    fontFamily = tokens.monoFont,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.7.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.1.dp)
                            .background(dj.hairline)
                    )
                }

                // ------------------------------------------------------------
                // 2. SCROLLABLE HARDWARE RACK BODY
                // ------------------------------------------------------------
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    userScrollEnabled = !isDraggingHardware,
                    contentPadding = PaddingValues(horizontal = hPad, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Live Status / Stream Resolution Banner
                    if (liveState.isLoading || !liveState.errorMessage.isNullOrBlank()) {
                        item(key = "live_status_banner") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(dj.faceplate)
                                    .border(1.1.dp, dj.hairline, RoundedCornerShape(11.dp))
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                            ) {
                                if (liveState.isLoading) {
                                    CircularProgressIndicator(
                                        color = dj.accentA,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = if (liveState.isLoading) liveState.loadingLabel else liveState.errorMessage.orEmpty(),
                                    color = dj.ink,
                                    fontFamily = tokens.monoFont,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    when (activeView) {
                        WorkstationRackView.CONSOLE -> {
                            // A. TWIN SPINNING BRUSHED-ALUMINUM JOG PLATTERS
                            item(key = "twin_jog_platters") {
                                TwinJogPlattersBay(
                                    trackA = plan.trackA,
                                    trackB = plan.trackB,
                                    liveState = liveState,
                                    targetBpm = plan.targetBpm,
                                    platterAngleA = platterAngleA,
                                    platterAngleB = platterAngleB,
                                    isTouchingA = isTouchingPlatterA,
                                    isTouchingB = isTouchingPlatterB,
                                    stripA = stripA,
                                    stripB = stripB,
                                    dj = dj,
                                    onTouchPlatterA = { touching ->
                                        isTouchingPlatterA = touching
                                        isDraggingHardware = touching
                                    },
                                    onTouchPlatterB = { touching ->
                                        isTouchingPlatterB = touching
                                        isDraggingHardware = touching
                                    },
                                    onJogScratchA = { deltaDeg ->
                                        platterAngleA = (platterAngleA + deltaDeg) % 360f
                                        val dur = liveState.deckADurMs.coerceAtLeast(1L)
                                        val deltaMs = (deltaDeg * 14f).toLong()
                                        val targetPos = (liveState.deckAPosMs + deltaMs).coerceIn(0L, dur - 500L)
                                        BounzeRealDualDeckMashupPlayer.seekFraction(targetPos.toFloat() / dur.toFloat())
                                    },
                                    onJogScratchB = { deltaDeg ->
                                        platterAngleB = (platterAngleB + deltaDeg) % 360f
                                        val deltaMs = (deltaDeg * 14f).roundToInt()
                                        BounzeRealDualDeckMashupPlayer.nudgeDeckB(deltaMs)
                                    },
                                    onLoadDeckA = { pickerForDeck = "A" },
                                    onLoadDeckB = { pickerForDeck = "B" },
                                    onSwapDecks = {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        val prevStripA = stripA
                                        stripA = stripB
                                        stripB = prevStripA
                                        rebuildPlan(newA = trackB, newB = trackA)
                                        if (liveState.isPlaying) {
                                            BounzeRealDualDeckMashupPlayer.loadAndPlay(context, plan)
                                        }
                                        onShowToast("Swapped Deck A ↔ Deck B")
                                    }
                                )
                            }

                            // B. LIVE DUAL-DECK BEAT-GRID WAVEFORM STRIP WITH DRAGGABLE PLAYHEAD
                            item(key = "beat_grid_waveform_strip") {
                                DualBeatGridWaveformScope(
                                    trackA = plan.trackA,
                                    trackB = plan.trackB,
                                    waveformA = waveformA,
                                    waveformB = waveformB,
                                    liveState = liveState,
                                    targetBpm = plan.targetBpm,
                                    activeLoopBeats = activeLoopBeats,
                                    loopAnchorMsA = loopAnchorMsA,
                                    loopAnchorMsB = loopAnchorMsB,
                                    loopTargetDeck = loopTargetDeck,
                                    cuesA = stripA.hotCues,
                                    cuesB = stripB.hotCues,
                                    dj = dj,
                                    onSeekFraction = { frac ->
                                        BounzeRealDualDeckMashupPlayer.seekFraction(frac)
                                    },
                                    onInteractionChange = { dragging -> isDraggingHardware = dragging }
                                )
                            }

                            // C. TACTILE HARDWARE CROSSFADER + CURVE SELECTOR + SYNC BPM LOCK
                            item(key = "hardware_crossfader_bay") {
                                HardwareCrossfaderConsole(
                                    faderRawPos = faderRawPos,
                                    curveMode = crossfaderCurve,
                                    bpmSyncLocked = bpmSyncLocked,
                                    autoMixEnabled = liveState.autoMixEnabled,
                                    targetBpm = plan.targetBpm,
                                    deckABpm = plan.trackA.bpm,
                                    deckBBpm = plan.trackB.bpm,
                                    deckBOffsetMs = liveState.deckBBeatOffsetMs,
                                    dj = dj,
                                    onFaderChange = { applyCrossfader(it, crossfaderCurve) },
                                    onCurveSelect = { curve ->
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        applyCrossfader(faderRawPos, curve)
                                        onShowToast("Crossfader curve: ${curve.shortLabel}")
                                    },
                                    onToggleSyncBpm = {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        val nextLock = !bpmSyncLocked
                                        bpmSyncLocked = nextLock
                                        if (nextLock) {
                                            val syncedBpm = trackA.bpm.coerceIn(75, 168)
                                            plan = plan.copy(targetBpm = syncedBpm)
                                            BounzeRealDualDeckMashupPlayer.updatePlanLive(plan)
                                            onShowToast("SYNC BPM locked to $syncedBpm BPM")
                                        } else {
                                            val freeBpm = BounzeMashupStudioEngine.computeTargetBpm(trackA.bpm, trackB.bpm, activePreset)
                                            plan = plan.copy(targetBpm = freeBpm)
                                            BounzeRealDualDeckMashupPlayer.updatePlanLive(plan)
                                            onShowToast("SYNC BPM unlocked (free master $freeBpm BPM)")
                                        }
                                    },
                                    onToggleAutoMix = {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        BounzeRealDualDeckMashupPlayer.setAutoMixEnabled(!liveState.autoMixEnabled)
                                    },
                                    onNudgeDeckB = { deltaMs ->
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        BounzeRealDualDeckMashupPlayer.nudgeDeckB(deltaMs)
                                        onShowToast("Deck B nudged ${if (deltaMs > 0) "+$deltaMs" else "$deltaMs"}ms")
                                    },
                                    onInteractionChange = { dragging -> isDraggingHardware = dragging }
                                )
                            }

                            // D. 4 LIVE CUE / LOOP HOT-PAD SWITCHES (1/2, 1, 2, 4 BEAT + HOT CUES)
                            item(key = "performance_hot_pads") {
                                PerformanceHotPadMatrix(
                                    targetBpm = plan.targetBpm,
                                    loopTargetDeck = loopTargetDeck,
                                    activeLoopBeats = activeLoopBeats,
                                    cuesA = stripA.hotCues,
                                    cuesB = stripB.hotCues,
                                    liveState = liveState,
                                    dj = dj,
                                    onSelectLoopTarget = { tgt ->
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        loopTargetDeck = tgt
                                    },
                                    onToggleLoop = { beatLen -> toggleLoopPad(beatLen) },
                                    onExitLoop = {
                                        activeLoopBeats = null
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    },
                                    onTriggerCue = { deck, slot -> triggerHotCue(deck, slot) },
                                    onClearCue = { deck, slot -> clearHotCue(deck, slot) },
                                    onQuickMixStab = { action ->
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        when (action) {
                                            "DROP_A" -> {
                                                applyCrossfader(0f)
                                                stripA = stripA.copy(killLow = false, killMid = false, killHigh = false)
                                                onShowToast("Hard cut to Deck A")
                                            }
                                            "DROP_B" -> {
                                                applyCrossfader(1f)
                                                stripB = stripB.copy(killLow = false, killMid = false, killHigh = false)
                                                onShowToast("Hard cut to Deck B")
                                            }
                                            "CENTER" -> {
                                                applyCrossfader(0.5f)
                                                onShowToast("50/50 Dual Blend")
                                            }
                                            "KILL_BASS" -> {
                                                val nextKill = !(stripA.killLow && stripB.killLow)
                                                stripA = stripA.copy(killLow = nextKill)
                                                stripB = stripB.copy(killLow = nextKill)
                                                onShowToast(if (nextKill) "Master LOW killed" else "Master LOW restored")
                                            }
                                        }
                                    }
                                )
                            }

                            // E. COMPACT QUICK-ACCESS 3-BAND KILL EQ & STEM BLEND PREVIEW
                            item(key = "inline_eq_and_stems") {
                                DualDeckEqAndStemBay(
                                    trackA = plan.trackA,
                                    trackB = plan.trackB,
                                    stripA = stripA,
                                    stripB = stripB,
                                    dj = dj,
                                    onUpdateStripA = { stripA = it },
                                    onUpdateStripB = { stripB = it },
                                    onInteractionChange = { dragging -> isDraggingHardware = dragging }
                                )
                            }
                        }

                        WorkstationRackView.MIXER -> {
                            // Full Dedicated 3-Band Kill EQ + Vocal/Instrumental Stem Blend + Crossfader
                            item(key = "mixer_full_eq_stems") {
                                DualDeckEqAndStemBay(
                                    trackA = plan.trackA,
                                    trackB = plan.trackB,
                                    stripA = stripA,
                                    stripB = stripB,
                                    dj = dj,
                                    onUpdateStripA = { stripA = it },
                                    onUpdateStripB = { stripB = it },
                                    onInteractionChange = { dragging -> isDraggingHardware = dragging }
                                )
                            }
                            item(key = "mixer_crossfader_repeat") {
                                HardwareCrossfaderConsole(
                                    faderRawPos = faderRawPos,
                                    curveMode = crossfaderCurve,
                                    bpmSyncLocked = bpmSyncLocked,
                                    autoMixEnabled = liveState.autoMixEnabled,
                                    targetBpm = plan.targetBpm,
                                    deckABpm = plan.trackA.bpm,
                                    deckBBpm = plan.trackB.bpm,
                                    deckBOffsetMs = liveState.deckBBeatOffsetMs,
                                    dj = dj,
                                    onFaderChange = { applyCrossfader(it, crossfaderCurve) },
                                    onCurveSelect = { curve ->
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        applyCrossfader(faderRawPos, curve)
                                    },
                                    onToggleSyncBpm = {
                                        bpmSyncLocked = !bpmSyncLocked
                                        if (bpmSyncLocked) {
                                            plan = plan.copy(targetBpm = trackA.bpm.coerceIn(75, 168))
                                            BounzeRealDualDeckMashupPlayer.updatePlanLive(plan)
                                        }
                                    },
                                    onToggleAutoMix = {
                                        BounzeRealDualDeckMashupPlayer.setAutoMixEnabled(!liveState.autoMixEnabled)
                                    },
                                    onNudgeDeckB = { deltaMs ->
                                        BounzeRealDualDeckMashupPlayer.nudgeDeckB(deltaMs)
                                    },
                                    onInteractionChange = { dragging -> isDraggingHardware = dragging }
                                )
                            }
                            item(key = "mixer_tempo_pitch_card") {
                                MasterTempoAndPitchRack(
                                    plan = plan,
                                    dj = dj,
                                    onTargetBpmChange = { bpm ->
                                        bpmSyncLocked = false
                                        plan = plan.copy(targetBpm = bpm.coerceIn(75, 168))
                                    },
                                    onPitchShiftChange = { st ->
                                        plan = plan.copy(trackBPitchShiftSemitones = st.coerceIn(-6, 6))
                                    },
                                    onVocalIsoChange = { iso ->
                                        plan = plan.copy(vocalIsolationStrength = iso.coerceIn(0.3f, 1f))
                                    },
                                    onSubGlueChange = { glue ->
                                        plan = plan.copy(subBassGlue = glue.coerceIn(0f, 1f))
                                    }
                                )
                            }
                        }

                        WorkstationRackView.ARRANGE -> {
                            // Harmonic Camelot Compatibility Wheel + Style Presets + Tempo/Key + Arrangement Blocks
                            item(key = "harmonic_camelot_wheel") {
                                CamelotHarmonicMonitorCard(
                                    plan = plan,
                                    dj = dj,
                                    onAutoMatchKey = {
                                        val (bestShift, _) = BounzeMashupStudioEngine.computeBestPitchShift(
                                            plan.trackA.camelotKey,
                                            plan.trackB.camelotKey
                                        )
                                        plan = plan.copy(trackBPitchShiftSemitones = bestShift)
                                        onShowToast("Matched Deck B pitch: ${if (bestShift >= 0) "+$bestShift" else "$bestShift"} st")
                                    }
                                )
                            }

                            item(key = "arrangement_style_presets") {
                                ArrangementStylePresetRail(
                                    activePreset = activePreset,
                                    dj = dj,
                                    onSelectPreset = { preset ->
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        rebuildPlan(newPreset = preset)
                                    }
                                )
                            }

                            item(key = "arrangement_tempo_pitch") {
                                MasterTempoAndPitchRack(
                                    plan = plan,
                                    dj = dj,
                                    onTargetBpmChange = { bpm ->
                                        bpmSyncLocked = false
                                        plan = plan.copy(targetBpm = bpm.coerceIn(75, 168))
                                    },
                                    onPitchShiftChange = { st ->
                                        plan = plan.copy(trackBPitchShiftSemitones = st.coerceIn(-6, 6))
                                    },
                                    onVocalIsoChange = { iso ->
                                        plan = plan.copy(vocalIsolationStrength = iso.coerceIn(0.3f, 1f))
                                    },
                                    onSubGlueChange = { glue ->
                                        plan = plan.copy(subBassGlue = glue.coerceIn(0f, 1f))
                                    }
                                )
                            }

                            item(key = "arrangement_timeline_bar") {
                                InteractiveArrangementTimelineCard(
                                    plan = plan,
                                    liveState = liveState,
                                    dj = dj,
                                    onJumpSection = { idx ->
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        if (liveState.isPlaying) {
                                            BounzeRealDualDeckMashupPlayer.jumpToSection(idx)
                                        }
                                        expandedSectionId = plan.sections.getOrNull(idx)?.id
                                    },
                                    onAddSection = { appendCustomSection() }
                                )
                            }

                            itemsIndexed(plan.sections, key = { _, s -> s.id }) { idx, sec ->
                                val expanded = expandedSectionId == sec.id
                                val isPlayingHere = liveState.isPlaying && liveState.activeSectionIndex == idx
                                ArrangementSectionHardwareCard(
                                    index = idx,
                                    section = sec,
                                    expanded = expanded,
                                    isPlayingHere = isPlayingHere,
                                    dj = dj,
                                    onClick = {
                                        expandedSectionId = if (expanded) null else sec.id
                                        if (liveState.isPlaying) {
                                            BounzeRealDualDeckMashupPlayer.jumpToSection(idx)
                                        }
                                    },
                                    onMoveUp = { moveSection(idx, -1) },
                                    onMoveDown = { moveSection(idx, 1) },
                                    onDelete = { removeSection(idx) },
                                    onUpdateVocal = { v -> updateSection(idx) { it.copy(vocalSource = v) } },
                                    onUpdateBeat = { b -> updateSection(idx) { it.copy(beatSource = b) } },
                                    onUpdateTransition = { tr -> updateSection(idx) { it.copy(transition = tr) } }
                                )
                            }
                        }
                    }
                }

                // ------------------------------------------------------------
                // 3. BOTTOM REAL-AUDIO HARDWARE TRANSPORT CONSOLE
                // ------------------------------------------------------------
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.1.dp)
                        .background(dj.hairline)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(dj.faceplate)
                        .padding(horizontal = hPad, vertical = 10.dp)
                ) {
                    // CUE / SYNC RESET BUTTON
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(dj.keycap)
                            .border(1.2.dp, dj.hairline, RoundedCornerShape(11.dp))
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                activeLoopBeats = null
                                BounzeRealDualDeckMashupPlayer.jumpToSection(0)
                                onShowToast("Cued both decks to section 1")
                            }
                    ) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = "Cue Reset",
                            tint = dj.ink,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // PRIMARY PLAY / PAUSE LIVE MASHUP BAR
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(dj.accentA)
                            .border(1.3.dp, dj.activeHairline, RoundedCornerShape(12.dp))
                            .clickable(enabled = !liveState.isLoading) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                BounzeRealDualDeckMashupPlayer.loadAndTogglePlay(context, plan)
                            }
                    ) {
                        if (liveState.isLoading) {
                            CircularProgressIndicator(
                                color = dj.onAccentA,
                                strokeWidth = 2.2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "SYNCING DECKS...",
                                color = dj.onAccentA,
                                fontFamily = tokens.monoFont,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Icon(
                                if (liveState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = dj.onAccentA,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = if (liveState.isPlaying) "PAUSE LIVE CONSOLE" else "PLAY DUAL-DECK MIX",
                                color = dj.onAccentA,
                                fontFamily = tokens.monoFont,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.6.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // STOP & RELEASE BUTTON
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (liveState.isPlaying) dj.alertRed.copy(alpha = 0.16f) else dj.keycap)
                            .border(
                                width = 1.2.dp,
                                color = if (liveState.isPlaying) dj.alertRed.copy(alpha = 0.55f) else dj.hairline,
                                shape = RoundedCornerShape(11.dp)
                            )
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                activeLoopBeats = null
                                BounzeRealDualDeckMashupPlayer.stopAndRelease()
                            }
                    ) {
                        Icon(
                            Icons.Rounded.Stop,
                            contentDescription = "Stop",
                            tint = if (liveState.isPlaying) dj.alertRed else dj.ink,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
    }

    // Track Picker Sheet for Deck A & Deck B
    val activeDeckPick = pickerForDeck
    if (activeDeckPick != null) {
        val referenceOtherTrack = if (activeDeckPick == "A") trackB else trackA
        MashupHardwareTrackPickerDialog(
            deckTag = activeDeckPick,
            otherDeckTrack = referenceOtherTrack,
            libraryCandidates = libraryCandidates,
            dj = dj,
            onSelect = { chosen ->
                pickerForDeck = null
                if (activeDeckPick == "A") {
                    stripA = stripA.copy(hotCues = List(4) { DeckHotCue(it) })
                    rebuildPlan(newA = chosen)
                } else {
                    stripB = stripB.copy(hotCues = List(4) { DeckHotCue(it) })
                    rebuildPlan(newB = chosen)
                }
                BounzeRealDualDeckMashupPlayer.loadAndPlay(context, plan)
                onShowToast("Loaded ${chosen.title} onto Deck $activeDeckPick")
            },
            onDismiss = { pickerForDeck = null }
        )
    }
}

// ============================================================================
// MODULE 1: TWIN SPINNING BRUSHED-ALUMINUM JOG PLATTERS
// ============================================================================

@Composable
private fun TwinJogPlattersBay(
    trackA: MashupCandidateTrack,
    trackB: MashupCandidateTrack,
    liveState: DualDeckLiveState,
    targetBpm: Int,
    platterAngleA: Float,
    platterAngleB: Float,
    isTouchingA: Boolean,
    isTouchingB: Boolean,
    stripA: DeckChannelStripState,
    stripB: DeckChannelStripState,
    dj: DjHardwarePalette,
    onTouchPlatterA: (Boolean) -> Unit,
    onTouchPlatterB: (Boolean) -> Unit,
    onJogScratchA: (Float) -> Unit,
    onJogScratchB: (Float) -> Unit,
    onLoadDeckA: () -> Unit,
    onLoadDeckB: () -> Unit,
    onSwapDecks: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(dj.faceplate)
            .border(1.2.dp, dj.hairline, RoundedCornerShape(16.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Section header with SWAP DECKS tactile keycap
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(dj.accentA)
                )
                Text(
                    text = "DIRECT-DRIVE JOG PLATTERS",
                    color = dj.ink,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(dj.keycap)
                    .border(1.dp, dj.hairline, RoundedCornerShape(7.dp))
                    .clickable(onClick = onSwapDecks)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(
                    Icons.Rounded.SwapHoriz,
                    contentDescription = "Swap Decks",
                    tint = dj.ink,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "SWAP A↔B",
                    color = dj.ink,
                    fontFamily = tokens.monoFont,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            BrushedAluminumJogDeckUnit(
                deckTag = "DECK A",
                track = trackA,
                positionMs = liveState.deckAPosMs,
                durationMs = liveState.deckADurMs.takeIf { it > 0L } ?: (trackA.durationSec * 1000L),
                meterLevel = liveState.liveMeterA,
                isPlaying = liveState.isPlaying && liveState.deckAReady,
                targetBpm = targetBpm,
                platterAngleDeg = platterAngleA,
                isTouching = isTouchingA,
                anyKillActive = stripA.anyKillActive,
                accent = dj.accentA,
                onAccent = dj.onAccentA,
                dj = dj,
                onTouchState = onTouchPlatterA,
                onJogDeltaDeg = onJogScratchA,
                onPickTrack = onLoadDeckA,
                modifier = Modifier.weight(1f)
            )
            BrushedAluminumJogDeckUnit(
                deckTag = "DECK B",
                track = trackB,
                positionMs = liveState.deckBPosMs,
                durationMs = liveState.deckBDurMs.takeIf { it > 0L } ?: (trackB.durationSec * 1000L),
                meterLevel = liveState.liveMeterB,
                isPlaying = liveState.isPlaying && liveState.deckBReady,
                targetBpm = targetBpm,
                platterAngleDeg = platterAngleB,
                isTouching = isTouchingB,
                anyKillActive = stripB.anyKillActive,
                accent = dj.accentB,
                onAccent = dj.onAccentB,
                dj = dj,
                onTouchState = onTouchPlatterB,
                onJogDeltaDeg = onJogScratchB,
                onPickTrack = onLoadDeckB,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BrushedAluminumJogDeckUnit(
    deckTag: String,
    track: MashupCandidateTrack,
    positionMs: Long,
    durationMs: Long,
    meterLevel: Float,
    isPlaying: Boolean,
    targetBpm: Int,
    platterAngleDeg: Float,
    isTouching: Boolean,
    anyKillActive: Boolean,
    accent: Color,
    onAccent: Color,
    dj: DjHardwarePalette,
    onTouchState: (Boolean) -> Unit,
    onJogDeltaDeg: (Float) -> Unit,
    onPickTrack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val latestTouch by rememberUpdatedState(onTouchState)
    val latestJog by rememberUpdatedState(onJogDeltaDeg)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(13.dp))
            .background(dj.recessedBay)
            .border(1.1.dp, if (isTouching) accent else dj.hairline, RoundedCornerShape(13.dp))
            .padding(9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        // Top Deck Tag + Key + Load Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(accent)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = deckTag,
                        color = onAccent,
                        fontFamily = tokens.monoFont,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = track.camelotKey,
                    color = dj.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(dj.keycap)
                    .border(1.dp, dj.hairline, RoundedCornerShape(5.dp))
                    .clickable(onClick = onPickTrack)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "LOAD",
                    color = dj.ink,
                    fontFamily = tokens.monoFont,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Spinning Brushed-Aluminum Jog Platter with Album Art Center Label & Vinyl Torque Marker
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .aspectRatio(1f)
                .pointerInput(Unit) {
                    var lastHapticDeg = 0f
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        down.consume()
                        latestTouch(true)
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.5f
                        var prevPos = down.position
                        try {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                change.consume()
                                if (!change.pressed) break
                                val pos = change.position
                                val dx = pos.x - prevPos.x
                                val dy = pos.y - prevPos.y
                                val rx = pos.x - cx
                                val ry = pos.y - cy
                                val r = hypot(rx.toDouble(), ry.toDouble()).toFloat().coerceAtLeast(18f)
                                // Tangential angular increment (singularity-free!)
                                val tangential = (rx * dy - ry * dx) / r
                                val deltaDeg = (tangential / (size.width * 0.34f)) * 57.2958f
                                if (abs(deltaDeg) > 0.25f) {
                                    latestJog(deltaDeg.coerceIn(-22f, 22f))
                                    lastHapticDeg += abs(deltaDeg)
                                    if (lastHapticDeg >= 24f) {
                                        lastHapticDeg = 0f
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    }
                                    prevPos = pos
                                }
                            }
                        } finally {
                            latestTouch(false)
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val outerR = size.minDimension * 0.49f
                val aluminumR = outerR * 0.90f
                val grooveOuterR = outerR * 0.80f
                val labelR = outerR * 0.45f

                // Outer milled strobe bezel
                drawCircle(
                    color = dj.glassBg,
                    radius = outerR,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = if (isTouching) accent else dj.hairline,
                    radius = outerR,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.6.dp.toPx())
                )

                // Rotating platter body
                rotate(degrees = platterAngleDeg, pivot = Offset(cx, cy)) {
                    // 36 machined strobe timing dots on outer perimeter
                    for (i in 0 until 36) {
                        val rad = (i * 10f) * (PI.toFloat() / 180f)
                        val dotR = outerR * 0.945f
                        val isQuarter = i % 9 == 0
                        drawCircle(
                            color = if (isQuarter) accent.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.24f),
                            radius = if (isQuarter) 2.2.dp.toPx() else 1.2.dp.toPx(),
                            center = Offset(cx + cos(rad) * dotR, cy + sin(rad) * dotR)
                        )
                    }

                    // Brushed aluminum conical sweep sheen
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                dj.aluminumMid,
                                dj.aluminumLight,
                                dj.aluminumDark,
                                dj.aluminumMid,
                                dj.aluminumLight,
                                dj.aluminumDark,
                                dj.aluminumMid
                            ),
                            center = Offset(cx, cy)
                        ),
                        radius = aluminumR,
                        center = Offset(cx, cy)
                    )

                    // Recessed dark vinyl micro-groove track
                    drawCircle(
                        color = Color(0xFF101218),
                        radius = grooveOuterR,
                        center = Offset(cx, cy)
                    )
                    for (g in 1..6) {
                        val gr = labelR + ((grooveOuterR - labelR) * (g / 6.5f))
                        drawCircle(
                            color = Color.White.copy(alpha = if (g % 2 == 0) 0.11f else 0.05f),
                            radius = gr,
                            center = Offset(cx, cy),
                            style = Stroke(width = 0.9.dp.toPx())
                        )
                    }

                    // Rotating Vinyl Torque Marker (high-contrast radial index bar + LED pip)
                    drawLine(
                        color = Color(0xFFF4F1EA),
                        start = Offset(cx, cy - labelR - 2.dp.toPx()),
                        end = Offset(cx, cy - grooveOuterR + 2.dp.toPx()),
                        strokeWidth = 3.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = accent,
                        radius = 3.5.dp.toPx(),
                        center = Offset(cx, cy - (grooveOuterR + aluminumR) * 0.5f)
                    )
                }

                // Fixed top 12-o'clock cue phase reference notch
                drawLine(
                    color = accent,
                    start = Offset(cx, cy - outerR + 1.dp.toPx()),
                    end = Offset(cx, cy - outerR + 6.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Subtle live beat progress arc around label ring
                val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
                val arcR = labelR + 3.dp.toPx()
                drawArc(
                    color = accent.copy(alpha = if (isPlaying) 0.90f else 0.40f),
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    topLeft = Offset(cx - arcR, cy - arcR),
                    size = Size(arcR * 2f, arcR * 2f),
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Spinning Circular Album Art Center Label
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize(0.43f)
                    .graphicsLayer { rotationZ = platterAngleDeg }
                    .clip(CircleShape)
                    .background(dj.faceplate)
                    .border(1.4.dp, accent, CircleShape)
            ) {
                if (track.artworkUrl.isNotBlank()) {
                    AsyncImage(
                        model = track.artworkUrl,
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                // Center machined brass/steel turntable spindle pin
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dj.glassBg)
                        .border(1.5.dp, Color(0xFFE5E7EB), CircleShape)
                )
            }
        }

        // Track Title + Artist + Live Timecode & BPM
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onPickTrack),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = track.title,
                color = dj.ink,
                fontFamily = tokens.displayFont,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist,
                color = dj.inkMuted,
                fontSize = 10.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Live Timecode + Pitch Ratio + Kill Status
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${formatDeckTime(positionMs)} / ${formatRemainingTime(positionMs, durationMs)}",
                color = dj.ink,
                fontFamily = tokens.monoFont,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            val pitchPct = ((targetBpm - track.bpm).toFloat() / track.bpm.coerceAtLeast(60).toFloat()) * 100f
            Text(
                text = if (anyKillActive) "EQ KILL" else String.format(Locale.US, "%+.1f%%", pitchPct),
                color = if (anyKillActive) dj.alertRed else accent,
                fontFamily = tokens.monoFont,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Segmented Deck LED Audio Meter
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(dj.glassBg)
                .padding(1.dp)
        ) {
            val segs = 14
            val gap = 2f
            val w = ((size.width - gap * (segs - 1)) / segs).coerceAtLeast(2f)
            val litCount = (meterLevel.coerceIn(0f, 1f) * segs).roundToInt()
            for (i in 0 until segs) {
                val frac = i.toFloat() / segs
                val col = when {
                    i >= litCount -> Color.White.copy(alpha = 0.08f)
                    frac > 0.85f -> dj.alertRed
                    frac > 0.65f -> dj.ledAmber
                    else -> accent
                }
                drawRoundRect(
                    color = col,
                    topLeft = Offset(i * (w + gap), 0f),
                    size = Size(w, size.height),
                    cornerRadius = CornerRadius(1.5f, 1.5f)
                )
            }
        }
    }
}

// ============================================================================
// MODULE 2: LIVE DUAL-DECK BEAT-GRID WAVEFORM STRIP WITH DRAGGABLE PLAYHEAD
// ============================================================================

@Composable
private fun DualBeatGridWaveformScope(
    trackA: MashupCandidateTrack,
    trackB: MashupCandidateTrack,
    waveformA: List<WaveformSampleBin>,
    waveformB: List<WaveformSampleBin>,
    liveState: DualDeckLiveState,
    targetBpm: Int,
    activeLoopBeats: LoopBeatLength?,
    loopAnchorMsA: Long,
    loopAnchorMsB: Long,
    loopTargetDeck: String,
    cuesA: List<DeckHotCue>,
    cuesB: List<DeckHotCue>,
    dj: DjHardwarePalette,
    onSeekFraction: (Float) -> Unit,
    onInteractionChange: (Boolean) -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val latestSeek by rememberUpdatedState(onSeekFraction)
    val latestInteract by rememberUpdatedState(onInteractionChange)

    val durA = liveState.deckADurMs.takeIf { it > 0L } ?: (trackA.durationSec * 1000L).coerceAtLeast(1000L)
    val durB = liveState.deckBDurMs.takeIf { it > 0L } ?: (trackB.durationSec * 1000L).coerceAtLeast(1000L)
    val liveFracA = (liveState.deckAPosMs.toFloat() / durA.toFloat()).coerceIn(0f, 1f)
    val liveFracB = (liveState.deckBPosMs.toFloat() / durB.toFloat()).coerceIn(0f, 1f)

    var scrubbingFrac by remember { mutableStateOf<Float?>(null) }
    val displayFracA = scrubbingFrac ?: liveFracA
    val displayFracB = scrubbingFrac ?: liveFracB

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(dj.faceplate)
            .border(1.2.dp, dj.hairline, RoundedCornerShape(14.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "BEAT-GRID WAVEFORM SCOPE",
                color = dj.ink,
                fontFamily = tokens.monoFont,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.9.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            val barNow = (((displayFracA * durA) / (60_000f / targetBpm.coerceIn(60, 200))) / 4f).toInt() + 1
            Text(
                text = if (activeLoopBeats != null) {
                    "LOOP ${activeLoopBeats.label}B · BAR $barNow"
                } else {
                    "BAR $barNow · DRAG PLAYHEAD"
                },
                color = if (activeLoopBeats != null) dj.accentA else dj.inkMuted,
                fontFamily = tokens.monoFont,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Recessed Obsidian Glass Dual-Channel Waveform Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(106.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(dj.glassBg)
                .border(1.3.dp, dj.glassBezel, RoundedCornerShape(11.dp))
                .pointerInput(Unit) {
                    var lastBeatBucket = -1
                    detectTapGestures { offset ->
                        val f = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 0.99f)
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        latestSeek(f)
                    }
                }
                .pointerInput(Unit) {
                    var lastBeatBucket = -1
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            latestInteract(true)
                            scrubbingFrac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 0.99f)
                        },
                        onDragEnd = {
                            scrubbingFrac?.let { latestSeek(it) }
                            scrubbingFrac = null
                            latestInteract(false)
                        },
                        onDragCancel = {
                            scrubbingFrac = null
                            latestInteract(false)
                        }
                    ) { change, _ ->
                        change.consume()
                        val f = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 0.99f)
                        scrubbingFrac = f
                        val bucket = (f * 32f).roundToInt()
                        if (bucket != lastBeatBucket) {
                            lastBeatBucket = bucket
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val laneSplitY = h * 0.5f
                val laneMidA = h * 0.26f
                val laneMidB = h * 0.74f
                val maxBarHalfH = h * 0.20f

                // Beat-Grid Bar Lines (32 grid beats, every 4th = bold bar downbeat)
                val gridBeats = 32
                for (b in 1 until gridBeats) {
                    val bx = (b.toFloat() / gridBeats) * w
                    val isDownbeat = b % 4 == 0
                    drawLine(
                        color = if (isDownbeat) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.07f),
                        start = Offset(bx, 0f),
                        end = Offset(bx, h),
                        strokeWidth = if (isDownbeat) 1.3f else 0.8f
                    )
                }

                // Center lane divider hairline
                drawLine(
                    color = Color.White.copy(alpha = 0.18f),
                    start = Offset(0f, laneSplitY),
                    end = Offset(w, laneSplitY),
                    strokeWidth = 1f
                )

                // Active Loop Bracket Overlay
                if (activeLoopBeats != null) {
                    val loopMs = activeLoopBeats.durationMs(targetBpm)
                    if (loopTargetDeck == "A" || loopTargetDeck == "AB") {
                        val x0 = (loopAnchorMsA.toFloat() / durA.toFloat()).coerceIn(0f, 0.98f) * w
                        val x1 = ((loopAnchorMsA + loopMs).toFloat() / durA.toFloat()).coerceIn(0.02f, 1f) * w
                        val lw = (x1 - x0).coerceAtLeast(10f)
                        drawRect(
                            color = dj.accentA.copy(alpha = 0.24f),
                            topLeft = Offset(x0, 0f),
                            size = Size(lw, if (loopTargetDeck == "AB") h else laneSplitY)
                        )
                        drawLine(dj.accentA, Offset(x0, 0f), Offset(x0, if (loopTargetDeck == "AB") h else laneSplitY), 2f)
                        drawLine(dj.accentA, Offset(x0 + lw, 0f), Offset(x0 + lw, if (loopTargetDeck == "AB") h else laneSplitY), 2f)
                    } else if (loopTargetDeck == "B") {
                        val x0 = (loopAnchorMsB.toFloat() / durB.toFloat()).coerceIn(0f, 0.98f) * w
                        val x1 = ((loopAnchorMsB + loopMs).toFloat() / durB.toFloat()).coerceIn(0.02f, 1f) * w
                        val lw = (x1 - x0).coerceAtLeast(10f)
                        drawRect(
                            color = dj.accentB.copy(alpha = 0.24f),
                            topLeft = Offset(x0, laneSplitY),
                            size = Size(lw, laneSplitY)
                        )
                    }
                }

                // Draw Deck A Waveform Envelope (top lane)
                val countA = waveformA.size.coerceAtLeast(1)
                val stepA = w / countA
                val barWA = (stepA * 0.68f).coerceAtLeast(1.5f)
                for (i in 0 until countA) {
                    val bin = waveformA[i]
                    val x = i * stepA
                    val passed = (i.toFloat() / countA) <= displayFracA
                    val hh = bin.peak * maxBarHalfH
                    val baseCol = if (passed) dj.accentA else dj.accentA.copy(alpha = 0.34f)
                    drawRoundRect(
                        color = baseCol,
                        topLeft = Offset(x, laneMidA - hh),
                        size = Size(barWA, hh * 2f),
                        cornerRadius = CornerRadius(1.5f, 1.5f)
                    )
                    // Inner high-density core peak
                    val coreH = bin.lowEnergy * maxBarHalfH * 0.56f
                    drawRoundRect(
                        color = if (passed) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.16f),
                        topLeft = Offset(x, laneMidA - coreH),
                        size = Size(barWA, coreH * 2f),
                        cornerRadius = CornerRadius(1f, 1f)
                    )
                }

                // Draw Deck B Waveform Envelope (bottom lane)
                val countB = waveformB.size.coerceAtLeast(1)
                val stepB = w / countB
                val barWB = (stepB * 0.68f).coerceAtLeast(1.5f)
                for (i in 0 until countB) {
                    val bin = waveformB[i]
                    val x = i * stepB
                    val passed = (i.toFloat() / countB) <= displayFracB
                    val hh = bin.peak * maxBarHalfH
                    val baseCol = if (passed) dj.accentB else dj.accentB.copy(alpha = 0.34f)
                    drawRoundRect(
                        color = baseCol,
                        topLeft = Offset(x, laneMidB - hh),
                        size = Size(barWB, hh * 2f),
                        cornerRadius = CornerRadius(1.5f, 1.5f)
                    )
                    val coreH = bin.lowEnergy * maxBarHalfH * 0.56f
                    drawRoundRect(
                        color = if (passed) Color.White.copy(alpha = 0.50f) else Color.White.copy(alpha = 0.15f),
                        topLeft = Offset(x, laneMidB - coreH),
                        size = Size(barWB, coreH * 2f),
                        cornerRadius = CornerRadius(1f, 1f)
                    )
                }

                // Pinned Hot Cue Flags on Deck A & Deck B
                cuesA.filter { it.isSet }.forEach { cue ->
                    val cx = (cue.positionMs.toFloat() / durA.toFloat()).coerceIn(0f, 1f) * w
                    drawLine(dj.ledAmber, Offset(cx, 0f), Offset(cx, laneSplitY), 1.8f)
                    drawCircle(dj.ledAmber, radius = 3.5.dp.toPx(), center = Offset(cx, 7.dp.toPx()))
                }
                cuesB.filter { it.isSet }.forEach { cue ->
                    val cx = (cue.positionMs.toFloat() / durB.toFloat()).coerceIn(0f, 1f) * w
                    drawLine(dj.ledAmber, Offset(cx, laneSplitY), Offset(cx, h), 1.8f)
                    drawCircle(dj.ledAmber, radius = 3.5.dp.toPx(), center = Offset(cx, h - 7.dp.toPx()))
                }

                // Draggable Laser Playhead Cursor
                val playheadX = (displayFracA * w).coerceIn(2f, w - 2f)
                drawLine(
                    color = Color.White.copy(alpha = 0.28f),
                    start = Offset(playheadX, 0f),
                    end = Offset(playheadX, h),
                    strokeWidth = 6.dp.toPx()
                )
                drawLine(
                    color = Color.White,
                    start = Offset(playheadX, 0f),
                    end = Offset(playheadX, h),
                    strokeWidth = 2.dp.toPx()
                )
                drawCircle(
                    color = dj.accentA,
                    radius = 4.5.dp.toPx(),
                    center = Offset(playheadX, laneSplitY)
                )
            }

            // Lane A / Lane B Silkscreen Tags
            Text(
                text = "A",
                color = dj.accentA,
                fontFamily = tokens.monoFont,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 6.dp, top = 4.dp)
            )
            Text(
                text = "B",
                color = dj.accentB,
                fontFamily = tokens.monoFont,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 6.dp, bottom = 4.dp)
            )

            // Live Scrubbing Timecode Pill
            if (scrubbingFrac != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color.Black.copy(alpha = 0.78f))
                        .border(1.dp, dj.accentA, RoundedCornerShape(5.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = formatDeckTime((displayFracA * durA).toLong()),
                        color = Color.White,
                        fontFamily = tokens.monoFont,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// ============================================================================
// MODULE 3: TACTILE HARDWARE CROSSFADER + CURVE SELECTOR + SYNC BPM LOCK
// ============================================================================

@Composable
private fun HardwareCrossfaderConsole(
    faderRawPos: Float,
    curveMode: CrossfaderCurveMode,
    bpmSyncLocked: Boolean,
    autoMixEnabled: Boolean,
    targetBpm: Int,
    deckABpm: Int,
    deckBBpm: Int,
    deckBOffsetMs: Int,
    dj: DjHardwarePalette,
    onFaderChange: (Float) -> Unit,
    onCurveSelect: (CrossfaderCurveMode) -> Unit,
    onToggleSyncBpm: () -> Unit,
    onToggleAutoMix: () -> Unit,
    onNudgeDeckB: (Int) -> Unit,
    onInteractionChange: (Boolean) -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val latestOnFader by rememberUpdatedState(onFaderChange)
    val latestInteract by rememberUpdatedState(onInteractionChange)

    val (gainA, gainB) = curveMode.computeGains(faderRawPos)
    var wasCentered by remember { mutableStateOf(abs(faderRawPos - 0.5f) < 0.03f) }

    fun emitFader(raw: Float) {
        val clamped = raw.coerceIn(0f, 1f)
        val snapped = if (abs(clamped - 0.5f) < 0.032f) 0.5f else clamped
        val nowCenter = abs(snapped - 0.5f) < 0.01f
        if (nowCenter && !wasCentered) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        wasCentered = nowCenter
        latestOnFader(snapped)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(dj.faceplate)
            .border(1.2.dp, dj.hairline, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header + SYNC BPM Lock Switch + Auto-Mix Switch
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // SYNC BPM Hardware Lock Switch
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                modifier = Modifier
                    .weight(1.1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (bpmSyncLocked) dj.accentA else dj.keycap)
                    .border(
                        width = if (bpmSyncLocked) 1.4.dp else 1.dp,
                        color = if (bpmSyncLocked) dj.activeHairline else dj.hairline,
                        shape = RoundedCornerShape(9.dp)
                    )
                    .clickable(onClick = onToggleSyncBpm)
                    .padding(horizontal = 8.dp)
            ) {
                Icon(
                    Icons.Rounded.Sync,
                    contentDescription = "Sync BPM",
                    tint = if (bpmSyncLocked) dj.onAccentA else dj.ink,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = if (bpmSyncLocked) "SYNC BPM LOCK" else "SYNC BPM OFF",
                    color = if (bpmSyncLocked) dj.onAccentA else dj.ink,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // AUTO-MIX Hardware Switch
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(0.9f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (autoMixEnabled) dj.accentB else dj.keycap)
                    .border(
                        width = if (autoMixEnabled) 1.4.dp else 1.dp,
                        color = if (autoMixEnabled) dj.activeHairline else dj.hairline,
                        shape = RoundedCornerShape(9.dp)
                    )
                    .clickable(onClick = onToggleAutoMix)
                    .padding(horizontal = 8.dp)
            ) {
                Text(
                    text = if (autoMixEnabled) "AUTO-MIX ON" else "MANUAL MIX",
                    color = if (autoMixEnabled) dj.onAccentB else dj.ink,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Crossfader Curve Selector + Live Transfer Curve Oscilloscope
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                CrossfaderCurveMode.entries.forEach { mode ->
                    val selected = curveMode == mode
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) dj.accentA else dj.keycap)
                            .border(
                                width = if (selected) 1.3.dp else 1.dp,
                                color = if (selected) dj.activeHairline else dj.hairline,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable { onCurveSelect(mode) }
                            .padding(horizontal = 4.dp)
                    ) {
                        Text(
                            text = mode.shortLabel,
                            color = if (selected) dj.onAccentA else dj.ink,
                            fontFamily = tokens.monoFont,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Miniature Transfer Curve Canvas Preview
            Canvas(
                modifier = Modifier
                    .width(56.dp)
                    .height(32.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(dj.glassBg)
                    .border(1.dp, dj.glassBezel, RoundedCornerShape(7.dp))
                    .padding(4.dp)
            ) {
                val steps = 20
                val pathA = Path()
                val pathB = Path()
                for (i in 0..steps) {
                    val x = i.toFloat() / steps
                    val (gA, gB) = curveMode.computeGains(x)
                    val px = x * size.width
                    val pyA = (1f - gA) * size.height
                    val pyB = (1f - gB) * size.height
                    if (i == 0) {
                        pathA.moveTo(px, pyA)
                        pathB.moveTo(px, pyB)
                    } else {
                        pathA.lineTo(px, pyA)
                        pathB.lineTo(px, pyB)
                    }
                }
                drawPath(pathA, dj.accentA, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
                drawPath(pathB, dj.accentB, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
                val curX = faderRawPos * size.width
                drawLine(Color.White.copy(alpha = 0.65f), Offset(curX, 0f), Offset(curX, size.height), 1.2f)
            }
        }

        // Crossfader Balance Readout Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "A ${(gainA * 100).roundToInt()}%",
                color = dj.accentA,
                fontFamily = tokens.monoFont,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            val mixStatus = when {
                faderRawPos <= 0.12f -> "DECK A SOLO"
                faderRawPos >= 0.88f -> "DECK B SOLO"
                abs(faderRawPos - 0.5f) < 0.04f -> "CENTER BLEND"
                faderRawPos < 0.5f -> "A-BIASED BLEND"
                else -> "B-BIASED BLEND"
            }
            Text(
                text = mixStatus,
                color = dj.ink,
                fontFamily = tokens.monoFont,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.7.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "B ${(gainB * 100).roundToInt()}%",
                color = dj.accentB,
                fontFamily = tokens.monoFont,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Physical Machined Hardware Crossfader Rail & Cap
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(dj.recessedBay)
                .border(1.2.dp, dj.hairline, RoundedCornerShape(12.dp))
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { offset ->
                            val pad = 22.dp.toPx()
                            val travel = (size.width - pad * 2f).coerceAtLeast(1f)
                            emitFader(((offset.x - pad) / travel).coerceIn(0f, 1f))
                        },
                        onDoubleTap = {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            emitFader(0.5f)
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { latestInteract(true) },
                        onDragEnd = { latestInteract(false) },
                        onDragCancel = { latestInteract(false) }
                    ) { change, _ ->
                        change.consume()
                        val pad = 22.dp.toPx()
                        val travel = (size.width - pad * 2f).coerceAtLeast(1f)
                        emitFader(((change.position.x - pad) / travel).coerceIn(0f, 1f))
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val padX = 24.dp.toPx()
                val trackW = (size.width - padX * 2f).coerceAtLeast(1f)
                val cy = size.height * 0.5f

                // Engraved calibration ticks
                for (i in 0..10) {
                    val tx = padX + (i / 10f) * trackW
                    val isCenter = i == 5
                    val isEnd = i == 0 || i == 10
                    val tickHalf = when {
                        isCenter -> 16.dp.toPx()
                        isEnd -> 13.dp.toPx()
                        else -> 8.dp.toPx()
                    }
                    drawLine(
                        color = if (isCenter) dj.accentA.copy(alpha = 0.75f) else dj.inkMuted.copy(alpha = 0.35f),
                        start = Offset(tx, cy - tickHalf),
                        end = Offset(tx, cy + tickHalf),
                        strokeWidth = if (isCenter) 2.dp.toPx() else 1.1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Recessed milled crossfader slot
                drawRoundRect(
                    color = dj.glassBg,
                    topLeft = Offset(padX, cy - 4.dp.toPx()),
                    size = Size(trackW, 8.dp.toPx()),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )

                // Active split fill toward A and B
                val capCenterX = padX + faderRawPos * trackW
                drawRoundRect(
                    color = dj.accentA.copy(alpha = 0.65f),
                    topLeft = Offset(padX, cy - 2.dp.toPx()),
                    size = Size((capCenterX - padX).coerceAtLeast(0f), 4.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
                drawRoundRect(
                    color = dj.accentB.copy(alpha = 0.65f),
                    topLeft = Offset(capCenterX, cy - 2.dp.toPx()),
                    size = Size((padX + trackW - capCenterX).coerceAtLeast(0f), 4.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )

                // Machined Metallic Crossfader Cap with Center Grip Groove
                val capW = 34.dp.toPx()
                val capH = 38.dp.toPx()
                val capLeft = (capCenterX - capW * 0.5f).coerceIn(4.dp.toPx(), size.width - capW - 4.dp.toPx())
                val capTop = cy - capH * 0.5f

                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(dj.aluminumDark, dj.aluminumLight, dj.aluminumMid, dj.aluminumDark),
                        startX = capLeft,
                        endX = capLeft + capW
                    ),
                    topLeft = Offset(capLeft, capTop),
                    size = Size(capW, capH),
                    cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                )
                drawRoundRect(
                    color = dj.activeHairline,
                    topLeft = Offset(capLeft, capTop),
                    size = Size(capW, capH),
                    cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                    style = Stroke(width = 1.4.dp.toPx())
                )
                // Illuminated center tactile grip bar
                drawLine(
                    color = if (abs(faderRawPos - 0.5f) < 0.04f) dj.accentA else dj.ink,
                    start = Offset(capLeft + capW * 0.5f, capTop + 7.dp.toPx()),
                    end = Offset(capLeft + capW * 0.5f, capTop + capH - 7.dp.toPx()),
                    strokeWidth = 2.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // Beat-Phase Nudge Bar + Deck BPM Delta
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(-150 to "-150ms", -50 to "-50ms", 50 to "+50ms", 150 to "+150ms").forEach { (ms, lbl) ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(dj.keycap)
                        .border(1.dp, dj.hairline, RoundedCornerShape(7.dp))
                        .clickable { onNudgeDeckB(ms) }
                ) {
                    Text(
                        text = lbl,
                        color = dj.ink,
                        fontFamily = tokens.monoFont,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(dj.recessedBay)
                    .border(1.dp, dj.hairline, RoundedCornerShape(7.dp))
                    .padding(horizontal = 7.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "A:$deckABpm B:$deckBBpm · ${if (deckBOffsetMs >= 0) "+$deckBOffsetMs" else "$deckBOffsetMs"}ms",
                    color = dj.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ============================================================================
// MODULE 4: DUAL-DECK 3-BAND KILL EQ (LOW / MID / HIGH) + VOCAL/INST STEM BLEND
// ============================================================================

@Composable
private fun DualDeckEqAndStemBay(
    trackA: MashupCandidateTrack,
    trackB: MashupCandidateTrack,
    stripA: DeckChannelStripState,
    stripB: DeckChannelStripState,
    dj: DjHardwarePalette,
    onUpdateStripA: (DeckChannelStripState) -> Unit,
    onUpdateStripB: (DeckChannelStripState) -> Unit,
    onInteractionChange: (Boolean) -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(dj.faceplate)
            .border(1.2.dp, dj.hairline, RoundedCornerShape(16.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.Tune, contentDescription = null, tint = dj.accentA, modifier = Modifier.size(14.dp))
                Text(
                    text = "3-BAND KILL EQ & STEM BLEND",
                    color = dj.ink,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.9.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(dj.keycap)
                    .border(1.dp, dj.hairline, RoundedCornerShape(6.dp))
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onUpdateStripA(stripA.copy(lowDb = 0f, midDb = 0f, highDb = 0f, killLow = false, killMid = false, killHigh = false, vocalInstBlend = 0.5f, filterSweep = 0f))
                        onUpdateStripB(stripB.copy(lowDb = 0f, midDb = 0f, highDb = 0f, killLow = false, killMid = false, killHigh = false, vocalInstBlend = 0.5f, filterSweep = 0f))
                    }
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "RESET EQ",
                    color = dj.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            DeckEqChannelStrip(
                deckTag = "DECK A",
                trackTitle = trackA.title,
                strip = stripA,
                accent = dj.accentA,
                onAccent = dj.onAccentA,
                dj = dj,
                onUpdate = onUpdateStripA,
                onInteractionChange = onInteractionChange,
                modifier = Modifier.weight(1f)
            )
            DeckEqChannelStrip(
                deckTag = "DECK B",
                trackTitle = trackB.title,
                strip = stripB,
                accent = dj.accentB,
                onAccent = dj.onAccentB,
                dj = dj,
                onUpdate = onUpdateStripB,
                onInteractionChange = onInteractionChange,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DeckEqChannelStrip(
    deckTag: String,
    trackTitle: String,
    strip: DeckChannelStripState,
    accent: Color,
    onAccent: Color,
    dj: DjHardwarePalette,
    onUpdate: (DeckChannelStripState) -> Unit,
    onInteractionChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(dj.recessedBay)
            .border(1.dp, dj.hairline, RoundedCornerShape(12.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Channel Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(accent)
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text(
                    text = deckTag,
                    color = onAccent,
                    fontFamily = tokens.monoFont,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = trackTitle,
                color = dj.inkMuted,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 6.dp)
            )
        }

        // 3 Rotary Band Encoders (LOW / MID / HIGH) + Backlit KILL Switches
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            DjEqBandColumn(
                bandLabel = "LOW",
                valueDb = strip.lowDb,
                killed = strip.killLow,
                accent = accent,
                dj = dj,
                onChangeDb = { db -> onUpdate(strip.copy(lowDb = db)) },
                onToggleKill = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onUpdate(strip.copy(killLow = !strip.killLow))
                },
                onInteractionChange = onInteractionChange,
                modifier = Modifier.weight(1f)
            )
            DjEqBandColumn(
                bandLabel = "MID",
                valueDb = strip.midDb,
                killed = strip.killMid,
                accent = accent,
                dj = dj,
                onChangeDb = { db -> onUpdate(strip.copy(midDb = db)) },
                onToggleKill = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onUpdate(strip.copy(killMid = !strip.killMid))
                },
                onInteractionChange = onInteractionChange,
                modifier = Modifier.weight(1f)
            )
            DjEqBandColumn(
                bandLabel = "HIGH",
                valueDb = strip.highDb,
                killed = strip.killHigh,
                accent = accent,
                dj = dj,
                onChangeDb = { db -> onUpdate(strip.copy(highDb = db)) },
                onToggleKill = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onUpdate(strip.copy(killHigh = !strip.killHigh))
                },
                onInteractionChange = onInteractionChange,
                modifier = Modifier.weight(1f)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(dj.hairline)
        )

        // Vocal / Instrumental Stem Blend Fader + Quick Isolate Buttons
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "STEM BLEND",
                    color = dj.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                val stemLbl = when {
                    strip.vocalInstBlend <= 0.15f -> "INST"
                    strip.vocalInstBlend >= 0.85f -> "VOCAL"
                    else -> "${(strip.vocalInstBlend * 100).roundToInt()}% VOC"
                }
                Text(
                    text = stemLbl,
                    color = accent,
                    fontFamily = tokens.monoFont,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HardwareHorizontalMicroFader(
                value = strip.vocalInstBlend,
                accent = accent,
                bipolarCenter = true,
                dj = dj,
                onChange = { v -> onUpdate(strip.copy(vocalInstBlend = v)) },
                onReset = { onUpdate(strip.copy(vocalInstBlend = 0.5f)) },
                onInteractionChange = onInteractionChange
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("INST" to 0f, "MIX" to 0.5f, "VOC" to 1f).forEach { (lbl, target) ->
                    val active = abs(strip.vocalInstBlend - target) < 0.12f
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(22.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (active) accent else dj.keycap)
                            .border(0.9.dp, if (active) dj.activeHairline else dj.hairline, RoundedCornerShape(5.dp))
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onUpdate(strip.copy(vocalInstBlend = target))
                            }
                    ) {
                        Text(
                            text = lbl,
                            color = if (active) onAccent else dj.ink,
                            fontFamily = tokens.monoFont,
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Color Filter (LPF <-> HPF) + Channel Trim Gain
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "FILTER",
                    color = dj.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                val fltLbl = when {
                    strip.filterSweep < -0.08f -> "LPF ${(-strip.filterSweep * 100).roundToInt()}%"
                    strip.filterSweep > 0.08f -> "HPF ${(strip.filterSweep * 100).roundToInt()}%"
                    else -> "FLAT"
                }
                Text(
                    text = fltLbl,
                    color = if (abs(strip.filterSweep) > 0.08f) accent else dj.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HardwareHorizontalMicroFader(
                value = ((strip.filterSweep + 1f) * 0.5f).coerceIn(0f, 1f),
                accent = accent,
                bipolarCenter = true,
                dj = dj,
                onChange = { v -> onUpdate(strip.copy(filterSweep = (v * 2f - 1f).coerceIn(-1f, 1f))) },
                onReset = { onUpdate(strip.copy(filterSweep = 0f)) },
                onInteractionChange = onInteractionChange
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "TRIM",
                    color = dj.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${(strip.channelGain * 100).roundToInt()}%",
                    color = dj.ink,
                    fontFamily = tokens.monoFont,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HardwareHorizontalMicroFader(
                value = strip.channelGain,
                accent = accent,
                bipolarCenter = false,
                dj = dj,
                onChange = { v -> onUpdate(strip.copy(channelGain = v.coerceIn(0f, 1f))) },
                onReset = { onUpdate(strip.copy(channelGain = 0.92f)) },
                onInteractionChange = onInteractionChange
            )
        }
    }
}

@Composable
private fun DjEqBandColumn(
    bandLabel: String,
    valueDb: Float,
    killed: Boolean,
    accent: Color,
    dj: DjHardwarePalette,
    onChangeDb: (Float) -> Unit,
    onToggleKill: () -> Unit,
    onInteractionChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val norm = ((valueDb + 12f) / 18f).coerceIn(0f, 1f)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = bandLabel,
            color = if (killed) dj.alertRed else dj.inkMuted,
            fontFamily = tokens.monoFont,
            fontSize = 8.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        DjCompactRotaryKnob(
            value = norm,
            killed = killed,
            accent = accent,
            dj = dj,
            onValueChange = { v ->
                val rawDb = (v * 18f - 12f).coerceIn(-12f, 6f)
                val snapped = if (abs(rawDb) < 0.6f) 0f else rawDb
                onChangeDb(snapped)
            },
            onReset = { onChangeDb(0f) },
            onInteractionChange = onInteractionChange
        )
        Text(
            text = if (killed) "KILL" else String.format(Locale.US, "%+.0fdB", valueDb),
            color = if (killed) dj.alertRed else dj.ink,
            fontFamily = tokens.monoFont,
            fontSize = 7.5.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        // Mechanical KILL Switch Keycap
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .height(22.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(if (killed) dj.alertRed else dj.keycap)
                .border(
                    width = if (killed) 1.2.dp else 0.9.dp,
                    color = if (killed) dj.alertRed else dj.hairline,
                    shape = RoundedCornerShape(5.dp)
                )
                .clickable(onClick = onToggleKill)
        ) {
            Text(
                text = "KILL",
                color = if (killed) Color.White else dj.inkMuted,
                fontFamily = tokens.monoFont,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DjCompactRotaryKnob(
    value: Float,
    killed: Boolean,
    accent: Color,
    dj: DjHardwarePalette,
    onValueChange: (Float) -> Unit,
    onReset: () -> Unit,
    onInteractionChange: (Boolean) -> Unit,
) {
    val view = LocalView.current
    val clamped = value.coerceIn(0f, 1f)
    var isSpinning by remember { mutableStateOf(false) }
    var localVal by remember { mutableFloatStateOf(clamped) }
    LaunchedEffect(clamped, isSpinning) {
        if (!isSpinning) localVal = clamped
    }
    val latestOnChange by rememberUpdatedState(onValueChange)
    val latestOnReset by rememberUpdatedState(onReset)
    val latestInteract by rememberUpdatedState(onInteractionChange)

    Box(
        modifier = Modifier
            .size(44.dp)
            .pointerInput(Unit) {
                var lastTapMs = 0L
                var lastBucket = -1
                val verticalSweep = 110.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    down.consume()
                    latestInteract(true)
                    isSpinning = true
                    val startPos = down.position
                    var prevPos = startPos
                    var curVal = localVal
                    var moved = false
                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            change.consume()
                            if (!change.pressed) break
                            val pos = change.position
                            if (!moved && hypot((pos.x - startPos.x).toDouble(), (pos.y - startPos.y).toDouble()) < 3.dp.toPx()) continue
                            moved = true
                            val dy = pos.y - prevPos.y
                            val dx = pos.x - prevPos.x
                            val delta = ((-dy + dx * 0.3f) / verticalSweep).coerceIn(-0.10f, 0.10f)
                            curVal = (curVal + delta).coerceIn(0f, 1f)
                            localVal = curVal
                            val bucket = (curVal * 12f).roundToInt()
                            if (bucket != lastBucket) {
                                lastBucket = bucket
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                            latestOnChange(curVal)
                            prevPos = pos
                        }
                    } finally {
                        isSpinning = false
                        latestInteract(false)
                    }
                    if (!moved) {
                        val now = System.currentTimeMillis()
                        if (now - lastTapMs < 320L) {
                            lastTapMs = 0L
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            localVal = 12f / 18f
                            latestOnReset()
                        } else {
                            lastTapMs = now
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val arcR = size.minDimension * 0.44f
            val bodyR = size.minDimension * 0.34f
            val activeCol = if (killed) dj.alertRed.copy(alpha = 0.45f) else accent

            // Arc rail
            drawArc(
                color = dj.inkMuted.copy(alpha = 0.22f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(cx - arcR, cy - arcR),
                size = Size(arcR * 2f, arcR * 2f),
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
            )
            // Zero dB marker (at 12/18 = 0.667)
            val zeroAng = (135f + 0.667f * 270f) * (PI.toFloat() / 180f)
            drawCircle(
                color = dj.ink.copy(alpha = 0.45f),
                radius = 1.5.dp.toPx(),
                center = Offset(cx + cos(zeroAng) * arcR, cy + sin(zeroAng) * arcR)
            )
            drawArc(
                color = activeCol,
                startAngle = 135f,
                sweepAngle = localVal * 270f,
                useCenter = false,
                topLeft = Offset(cx - arcR, cy - arcR),
                size = Size(arcR * 2f, arcR * 2f),
                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
            )
            // Machined knob cap
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(dj.aluminumLight, dj.aluminumDark),
                    startY = cy - bodyR,
                    endY = cy + bodyR
                ),
                radius = bodyR,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = if (isSpinning) accent else dj.activeHairline,
                radius = bodyR,
                center = Offset(cx, cy),
                style = Stroke(width = 1.1.dp.toPx())
            )
            // Pointer notch
            val pAng = (135f + localVal * 270f) * (PI.toFloat() / 180f)
            drawLine(
                color = if (killed) dj.alertRed else activeCol,
                start = Offset(cx + cos(pAng) * (bodyR * 0.25f), cy + sin(pAng) * (bodyR * 0.25f)),
                end = Offset(cx + cos(pAng) * (bodyR * 0.82f), cy + sin(pAng) * (bodyR * 0.82f)),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun HardwareHorizontalMicroFader(
    value: Float,
    accent: Color,
    bipolarCenter: Boolean,
    dj: DjHardwarePalette,
    onChange: (Float) -> Unit,
    onReset: () -> Unit,
    onInteractionChange: (Boolean) -> Unit,
) {
    val view = LocalView.current
    val latestOnChange by rememberUpdatedState(onChange)
    val latestOnReset by rememberUpdatedState(onReset)
    val latestInteract by rememberUpdatedState(onInteractionChange)
    val clamped = value.coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(dj.glassBg.copy(alpha = if (dj.isDark) 0.9f else 0.14f))
            .border(0.9.dp, dj.hairline, RoundedCornerShape(6.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { off ->
                        val f = (off.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val snapped = if (bipolarCenter && abs(f - 0.5f) < 0.05f) 0.5f else f
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        latestOnChange(snapped)
                    },
                    onDoubleTap = {
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        latestOnReset()
                    }
                )
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { latestInteract(true) },
                    onDragEnd = { latestInteract(false) },
                    onDragCancel = { latestInteract(false) }
                ) { change, _ ->
                    change.consume()
                    val f = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val snapped = if (bipolarCenter && abs(f - 0.5f) < 0.045f) 0.5f else f
                    latestOnChange(snapped)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pad = 8.dp.toPx()
            val w = (size.width - pad * 2f).coerceAtLeast(1f)
            val cy = size.height * 0.5f

            drawLine(
                color = dj.inkMuted.copy(alpha = 0.30f),
                start = Offset(pad, cy),
                end = Offset(pad + w, cy),
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round
            )
            if (bipolarCenter) {
                val midX = pad + w * 0.5f
                drawLine(
                    color = dj.ink.copy(alpha = 0.35f),
                    start = Offset(midX, 3.dp.toPx()),
                    end = Offset(midX, size.height - 3.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
                val targetX = pad + clamped * w
                drawLine(
                    color = accent,
                    start = Offset(minOf(midX, targetX), cy),
                    end = Offset(maxOf(midX, targetX), cy),
                    strokeWidth = 2.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
            } else {
                drawLine(
                    color = accent,
                    start = Offset(pad, cy),
                    end = Offset(pad + clamped * w, cy),
                    strokeWidth = 2.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            val thumbX = pad + clamped * w
            drawRoundRect(
                color = dj.keycap,
                topLeft = Offset(thumbX - 6.dp.toPx(), 3.dp.toPx()),
                size = Size(12.dp.toPx(), size.height - 6.dp.toPx()),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
            drawRoundRect(
                color = accent,
                topLeft = Offset(thumbX - 6.dp.toPx(), 3.dp.toPx()),
                size = Size(12.dp.toPx(), size.height - 6.dp.toPx()),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                style = Stroke(width = 1.2.dp.toPx())
            )
        }
    }
}

// ============================================================================
// MODULE 5: 4 LIVE CUE / LOOP HOT-PAD SWITCHES (1/2, 1, 2, 4 BEAT + CUES)
// ============================================================================

@Composable
private fun PerformanceHotPadMatrix(
    targetBpm: Int,
    loopTargetDeck: String,
    activeLoopBeats: LoopBeatLength?,
    cuesA: List<DeckHotCue>,
    cuesB: List<DeckHotCue>,
    liveState: DualDeckLiveState,
    dj: DjHardwarePalette,
    onSelectLoopTarget: (String) -> Unit,
    onToggleLoop: (LoopBeatLength) -> Unit,
    onExitLoop: () -> Unit,
    onTriggerCue: (String, Int) -> Unit,
    onClearCue: (String, Int) -> Unit,
    onQuickMixStab: (String) -> Unit,
) {
    val tokens = LocalOrngTokens.current
    var activePadDeck by remember { mutableStateOf("A") } // "A" or "B" for Hot Cues
    val activeCues = if (activePadDeck == "A") cuesA else cuesB
    val activeDeckAccent = if (activePadDeck == "A") dj.accentA else dj.accentB
    val activeDeckOnAccent = if (activePadDeck == "A") dj.onAccentA else dj.onAccentB

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(dj.faceplate)
            .border(1.2.dp, dj.hairline, RoundedCornerShape(16.dp))
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // Header: Auto-Loop Bank + Deck Target Selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.Loop, contentDescription = null, tint = dj.accentA, modifier = Modifier.size(15.dp))
                Text(
                    text = "LIVE LOOP & HOT-CUE PADS",
                    color = dj.ink,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.9.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("A" to "A", "AB" to "A+B", "B" to "B").forEach { (id, lbl) ->
                    val sel = loopTargetDeck == id
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (sel) dj.accentA else dj.keycap)
                            .border(1.dp, if (sel) dj.activeHairline else dj.hairline, RoundedCornerShape(6.dp))
                            .clickable { onSelectLoopTarget(id) }
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = lbl,
                            color = if (sel) dj.onAccentA else dj.inkMuted,
                            fontFamily = tokens.monoFont,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 4 LIVE BEAT-LOOP HOT-PAD SWITCHES: 1/2, 1, 2, 4 BEAT
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            LoopBeatLength.entries.forEach { beatLen ->
                val isLatched = activeLoopBeats == beatLen
                val msDur = beatLen.durationMs(targetBpm)
                SiliconeHardwarePad(
                    topLabel = "${beatLen.label} BEAT",
                    bottomLabel = if (isLatched) "LOOPING" else "${msDur}ms",
                    active = isLatched,
                    accent = dj.accentA,
                    onAccent = dj.onAccentA,
                    dj = dj,
                    onClick = { onToggleLoop(beatLen) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Active Loop Release Strip (visible when loop is latched)
        AnimatedVisibility(visible = activeLoopBeats != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(dj.accentA.copy(alpha = 0.14f))
                    .border(1.dp, dj.accentA, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LOOP ${activeLoopBeats?.label ?: ""} BEAT LATCHED · TARGET $loopTargetDeck",
                    color = dj.ink,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(dj.accentA)
                        .clickable(onClick = onExitLoop)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "EXIT LOOP",
                        color = dj.onAccentA,
                        fontFamily = tokens.monoFont,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 4 ASSIGNABLE HOT-CUE PADS (Per Deck A / Deck B)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "HOT CUES (HOLD TO CLEAR)",
                color = dj.inkMuted,
                fontFamily = tokens.monoFont,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("A" to "DECK A", "B" to "DECK B").forEach { (id, lbl) ->
                    val sel = activePadDeck == id
                    val col = if (id == "A") dj.accentA else dj.accentB
                    val onCol = if (id == "A") dj.onAccentA else dj.onAccentB
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (sel) col else dj.keycap)
                            .border(0.9.dp, if (sel) dj.activeHairline else dj.hairline, RoundedCornerShape(5.dp))
                            .clickable { activePadDeck = id }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = lbl,
                            color = if (sel) onCol else dj.inkMuted,
                            fontFamily = tokens.monoFont,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            activeCues.forEach { cue ->
                SiliconeHardwarePad(
                    topLabel = "CUE ${cue.slot + 1}",
                    bottomLabel = if (cue.isSet) formatDeckTime(cue.positionMs) else "TAP SET",
                    active = cue.isSet,
                    accent = activeDeckAccent,
                    onAccent = activeDeckOnAccent,
                    dj = dj,
                    onClick = { onTriggerCue(activePadDeck, cue.slot) },
                    onLongPress = { onClearCue(activePadDeck, cue.slot) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 4 Instant Performance Cut & Kill Triggers
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "DROP_A" to "CUT A",
                "CENTER" to "50/50",
                "DROP_B" to "CUT B",
                "KILL_BASS" to "BASS KILL"
            ).forEach { (id, lbl) ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(dj.keycap)
                        .border(1.dp, dj.hairline, RoundedCornerShape(7.dp))
                        .clickable { onQuickMixStab(id) }
                ) {
                    Text(
                        text = lbl,
                        color = dj.ink,
                        fontFamily = tokens.monoFont,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SiliconeHardwarePad(
    topLabel: String,
    bottomLabel: String,
    active: Boolean,
    accent: Color,
    onAccent: Color,
    dj: DjHardwarePalette,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow),
        label = "pad_scale"
    )
    val shape = RoundedCornerShape(10.dp)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .height(56.dp)
            .scale(scale)
            .clip(shape)
            .background(if (active) accent else dj.keycap)
            .border(
                width = if (active) 1.5.dp else 1.1.dp,
                color = if (active) dj.activeHairline else dj.hairline,
                shape = shape
            )
            .pointerInput(onClick, onLongPress) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        tryAwaitRelease()
                        pressed = false
                    },
                    onTap = { onClick() },
                    onLongPress = { onLongPress?.invoke() }
                )
            }
            .padding(horizontal = 5.dp, vertical = 6.dp)
    ) {
        // Illuminated top LED status strip on the silicone pad
        Box(
            modifier = Modifier
                .fillMaxWidth(0.55f)
                .height(3.dp)
                .clip(CircleShape)
                .background(if (active) onAccent else accent.copy(alpha = 0.45f))
        )
        Text(
            text = topLabel,
            color = if (active) onAccent else dj.ink,
            fontFamily = tokens.monoFont,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = bottomLabel,
            color = if (active) onAccent.copy(alpha = 0.82f) else dj.inkMuted,
            fontFamily = tokens.monoFont,
            fontSize = 7.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// ============================================================================
// MODULE 6: CAMELOT HARMONIC COMPATIBILITY WHEEL
// ============================================================================

@Composable
private fun CamelotHarmonicMonitorCard(
    plan: MashupPlan,
    dj: DjHardwarePalette,
    onAutoMatchKey: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val numA = plan.trackA.camelotKey.takeWhile { it.isDigit() }.toIntOrNull()?.coerceIn(1, 12) ?: 8
    val numB = plan.trackB.camelotKey.takeWhile { it.isDigit() }.toIntOrNull()?.coerceIn(1, 12) ?: 9
    val modeA = plan.trackA.camelotKey.lastOrNull()?.uppercaseChar() ?: 'A'
    val modeB = plan.trackB.camelotKey.lastOrNull()?.uppercaseChar() ?: 'A'

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(dj.faceplate)
            .border(1.2.dp, dj.hairline, RoundedCornerShape(16.dp))
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 12-Sector Camelot Wheel Instrument
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(116.dp)
                .clip(CircleShape)
                .background(dj.glassBg)
                .border(1.2.dp, dj.glassBezel, CircleShape)
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val outerR = size.minDimension * 0.47f
                val innerR = size.minDimension * 0.30f

                for (n in 1..12) {
                    val startDeg = -90f + (n - 1) * 30f - 15f
                    val isAOuter = n == numA && modeA == 'B'
                    val isAInner = n == numA && modeA == 'A'
                    val isBOuter = n == numB && modeB == 'B'
                    val isBInner = n == numB && modeB == 'A'

                    val outerColor = when {
                        isAOuter && isBOuter -> dj.ledGreen
                        isAOuter -> dj.accentA
                        isBOuter -> dj.accentB
                        else -> Color.White.copy(alpha = 0.10f)
                    }
                    val innerColor = when {
                        isAInner && isBInner -> dj.ledGreen
                        isAInner -> dj.accentA
                        isBInner -> dj.accentB
                        else -> Color.White.copy(alpha = 0.06f)
                    }

                    drawArc(
                        color = outerColor,
                        startAngle = startDeg + 1.5f,
                        sweepAngle = 27f,
                        useCenter = false,
                        topLeft = Offset(cx - outerR, cy - outerR),
                        size = Size(outerR * 2f, outerR * 2f),
                        style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Butt)
                    )
                    drawArc(
                        color = innerColor,
                        startAngle = startDeg + 1.5f,
                        sweepAngle = 27f,
                        useCenter = false,
                        topLeft = Offset(cx - innerR, cy - innerR),
                        size = Size(innerR * 2f, innerR * 2f),
                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Butt)
                    )
                }

                // Connecting harmonic vector between Deck A & Deck B positions
                val angA = (-90f + (numA - 1) * 30f) * (PI.toFloat() / 180f)
                val angB = (-90f + (numB - 1) * 30f) * (PI.toFloat() / 180f)
                val rA = if (modeA == 'B') outerR else innerR
                val rB = if (modeB == 'B') outerR else innerR
                drawLine(
                    color = Color.White.copy(alpha = 0.55f),
                    start = Offset(cx + cos(angA) * rA, cy + sin(angA) * rA),
                    end = Offset(cx + cos(angB) * rB, cy + sin(angB) * rB),
                    strokeWidth = 1.6.dp.toPx()
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${plan.harmonicCompatibilityPercent}%",
                    color = Color(0xFFF4F1EA),
                    fontFamily = tokens.monoFont,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "HARMONIC",
                    color = Color(0xFF94A3B8),
                    fontFamily = tokens.monoFont,
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "CAMELOT KEY BRIDGE",
                color = dj.inkMuted,
                fontFamily = tokens.monoFont,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.9.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DjTelemetryPill(text = "A: ${plan.trackA.camelotKey}", dj = dj, highlighted = true)
                DjTelemetryPill(text = "B: ${plan.trackB.camelotKey}", dj = dj)
                val shiftTxt = if (plan.trackBPitchShiftSemitones >= 0) "+${plan.trackBPitchShiftSemitones}st" else "${plan.trackBPitchShiftSemitones}st"
                DjTelemetryPill(text = shiftTxt, dj = dj)
            }
            Text(
                text = "Total mix duration: ${formatDeckTime(plan.totalDurationSec * 1000L)} · ${plan.sections.size} sections",
                color = dj.inkMuted,
                fontFamily = tokens.monoFont,
                fontSize = 9.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(dj.keycap)
                    .border(1.1.dp, dj.hairline, RoundedCornerShape(8.dp))
                    .clickable(onClick = onAutoMatchKey)
            ) {
                Text(
                    text = "AUTO-SNAP HARMONIC PITCH",
                    color = dj.ink,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ============================================================================
// MODULE 7: ARRANGEMENT STYLE PRESETS, MASTER TEMPO & EDITABLE TIMELINE
// ============================================================================

@Composable
private fun ArrangementStylePresetRail(
    activePreset: MashupStylePreset,
    dj: DjHardwarePalette,
    onSelectPreset: (MashupStylePreset) -> Unit,
) {
    val tokens = LocalOrngTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(dj.faceplate)
            .border(1.1.dp, dj.hairline, RoundedCornerShape(14.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(
            text = "ARRANGEMENT ARCHITECTURE",
            color = dj.inkMuted,
            fontFamily = tokens.monoFont,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.9.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            MashupStylePreset.entries.forEach { preset ->
                val active = activePreset == preset
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (active) dj.accentA else dj.keycap)
                        .border(
                            width = if (active) 1.3.dp else 1.dp,
                            color = if (active) dj.activeHairline else dj.hairline,
                            shape = RoundedCornerShape(9.dp)
                        )
                        .clickable { onSelectPreset(preset) }
                        .padding(horizontal = 11.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = preset.title,
                        color = if (active) dj.onAccentA else dj.ink,
                        fontFamily = tokens.displayFont,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Text(
            text = activePreset.tagline,
            color = dj.inkMuted,
            fontSize = 10.5.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MasterTempoAndPitchRack(
    plan: MashupPlan,
    dj: DjHardwarePalette,
    onTargetBpmChange: (Int) -> Unit,
    onPitchShiftChange: (Int) -> Unit,
    onVocalIsoChange: (Float) -> Unit,
    onSubGlueChange: (Float) -> Unit,
) {
    val tokens = LocalOrngTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(dj.faceplate)
            .border(1.1.dp, dj.hairline, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Text(
            text = "MASTER CLOCK, PITCH & GLUE",
            color = dj.inkMuted,
            fontFamily = tokens.monoFont,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.9.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )

        // Master BPM Slider
        LabeledHardwareSliderRow(
            label = "MASTER TEMPO LOCK",
            readout = "${plan.targetBpm} BPM",
            fraction = ((plan.targetBpm - 75f) / 93f).coerceIn(0f, 1f),
            accent = dj.accentA,
            bipolar = false,
            dj = dj,
            onFractionChange = { f -> onTargetBpmChange((75f + f * 93f).roundToInt()) },
            onReset = { onTargetBpmChange(plan.trackA.bpm.coerceIn(75, 168)) }
        )

        // Deck B Pitch Shift (-6..+6 semitones)
        val stLabel = if (plan.trackBPitchShiftSemitones >= 0) "+${plan.trackBPitchShiftSemitones} st" else "${plan.trackBPitchShiftSemitones} st"
        LabeledHardwareSliderRow(
            label = "DECK B PITCH SHIFT",
            readout = stLabel,
            fraction = ((plan.trackBPitchShiftSemitones + 6f) / 12f).coerceIn(0f, 1f),
            accent = dj.accentB,
            bipolar = true,
            dj = dj,
            onFractionChange = { f -> onPitchShiftChange((f * 12f - 6f).roundToInt()) },
            onReset = { onPitchShiftChange(0) }
        )

        // Vocal Isolation Depth
        LabeledHardwareSliderRow(
            label = "VOCAL STEM ISOLATION",
            readout = "${(plan.vocalIsolationStrength * 100).roundToInt()}%",
            fraction = ((plan.vocalIsolationStrength - 0.3f) / 0.7f).coerceIn(0f, 1f),
            accent = dj.accentA,
            bipolar = false,
            dj = dj,
            onFractionChange = { f -> onVocalIsoChange(0.3f + f * 0.7f) },
            onReset = { onVocalIsoChange(0.86f) }
        )

        // Sub-Bass Bus Glue
        LabeledHardwareSliderRow(
            label = "SUB-BASS BUS GLUE",
            readout = "${(plan.subBassGlue * 100).roundToInt()}%",
            fraction = plan.subBassGlue.coerceIn(0f, 1f),
            accent = dj.accentB,
            bipolar = false,
            dj = dj,
            onFractionChange = { f -> onSubGlueChange(f) },
            onReset = { onSubGlueChange(0.72f) }
        )
    }
}

@Composable
private fun LabeledHardwareSliderRow(
    label: String,
    readout: String,
    fraction: Float,
    accent: Color,
    bipolar: Boolean,
    dj: DjHardwarePalette,
    onFractionChange: (Float) -> Unit,
    onReset: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = dj.ink,
                fontFamily = tokens.monoFont,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = readout,
                color = accent,
                fontFamily = tokens.monoFont,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
        HardwareHorizontalMicroFader(
            value = fraction,
            accent = accent,
            bipolarCenter = bipolar,
            dj = dj,
            onChange = onFractionChange,
            onReset = onReset,
            onInteractionChange = {}
        )
    }
}

@Composable
private fun InteractiveArrangementTimelineCard(
    plan: MashupPlan,
    liveState: DualDeckLiveState,
    dj: DjHardwarePalette,
    onJumpSection: (Int) -> Unit,
    onAddSection: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(dj.faceplate)
            .border(1.1.dp, dj.hairline, RoundedCornerShape(14.dp))
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ARRANGEMENT TIMELINE (${plan.sections.size})",
                color = dj.ink,
                fontFamily = tokens.monoFont,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(dj.keycap)
                    .border(1.dp, dj.hairline, RoundedCornerShape(7.dp))
                    .clickable(onClick = onAddSection)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = dj.ink, modifier = Modifier.size(13.dp))
                Text(
                    text = "ADD BLOCK",
                    color = dj.ink,
                    fontFamily = tokens.monoFont,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Tappable Multi-Lane Arrangement Scope (Vocal top lane, Beat bottom lane)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(dj.glassBg)
                .border(1.1.dp, dj.glassBezel, RoundedCornerShape(9.dp))
                .pointerInput(plan.sections.size) {
                    detectTapGestures { offset ->
                        val count = plan.sections.size.coerceAtLeast(1)
                        val idx = ((offset.x / size.width.coerceAtLeast(1)) * count).toInt().coerceIn(0, count - 1)
                        onJumpSection(idx)
                    }
                }
        ) {
            val count = plan.sections.size.coerceAtLeast(1)
            val segW = size.width / count
            plan.sections.forEachIndexed { idx, sec ->
                val x0 = idx * segW
                val isActive = idx == liveState.activeSectionIndex && liveState.isPlaying
                val vocAlpha = when (sec.vocalSource) {
                    MashupVocalSource.INSTRUMENTAL -> 0.14f
                    MashupVocalSource.VOCAL_A -> if (isActive) 0.96f else 0.62f
                    else -> if (isActive) 0.92f else 0.56f
                }
                val vocCol = when (sec.vocalSource) {
                    MashupVocalSource.VOCAL_A -> dj.accentA.copy(alpha = vocAlpha)
                    MashupVocalSource.VOCAL_B -> dj.accentB.copy(alpha = vocAlpha)
                    else -> Color(0xFFF4F1EA).copy(alpha = vocAlpha * 0.72f)
                }
                val beatCol = when (sec.beatSource) {
                    MashupBeatSource.BEAT_A -> dj.accentA.copy(alpha = if (isActive) 0.76f else 0.36f)
                    MashupBeatSource.BEAT_B -> dj.accentB.copy(alpha = if (isActive) 0.76f else 0.36f)
                    else -> dj.ledGreen.copy(alpha = if (isActive) 0.80f else 0.40f)
                }
                if (isActive) {
                    drawRect(
                        color = Color.White.copy(alpha = 0.08f),
                        topLeft = Offset(x0, 0f),
                        size = Size(segW, size.height)
                    )
                }
                drawRoundRect(
                    color = vocCol,
                    topLeft = Offset(x0 + 3f, 6f),
                    size = Size((segW - 6f).coerceAtLeast(4f), size.height * 0.36f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    color = beatCol,
                    topLeft = Offset(x0 + 3f, size.height * 0.52f),
                    size = Size((segW - 6f).coerceAtLeast(4f), size.height * 0.36f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
        }
    }
}

@Composable
private fun ArrangementSectionHardwareCard(
    index: Int,
    section: MashupSectionBlock,
    expanded: Boolean,
    isPlayingHere: Boolean,
    dj: DjHardwarePalette,
    onClick: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
    onUpdateVocal: (MashupVocalSource) -> Unit,
    onUpdateBeat: (MashupBeatSource) -> Unit,
    onUpdateTransition: (MashupTransitionCurve) -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val shape = RoundedCornerShape(13.dp)
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isPlayingHere) dj.recessedBay else dj.faceplate)
            .border(
                width = if (isPlayingHere || expanded) 1.6.dp else 1.1.dp,
                color = if (isPlayingHere) dj.accentA else dj.hairline,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(11.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = "${index + 1}. ${section.label}",
                    color = dj.ink,
                    fontFamily = tokens.displayFont,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${section.vocalSource.label} · ${section.beatSource.label} · ${section.bars} bars",
                    color = if (isPlayingHere) dj.accentA else dj.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(dj.keycap)
                        .border(0.9.dp, dj.hairline, CircleShape)
                        .clickable(onClick = onMoveUp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move Up", tint = dj.ink, modifier = Modifier.size(14.dp))
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(dj.keycap)
                        .border(0.9.dp, dj.hairline, CircleShape)
                        .clickable(onClick = onMoveDown),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move Down", tint = dj.ink, modifier = Modifier.size(14.dp))
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(dj.keycap)
                        .border(0.9.dp, dj.hairline, CircleShape)
                        .clickable(onClick = onDelete),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = dj.alertRed, modifier = Modifier.size(14.dp))
                }
            }
        }

        if (expanded) {
            Text(
                text = "VOCAL ROUTING",
                color = dj.inkMuted,
                fontFamily = tokens.monoFont,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                MashupVocalSource.entries.forEach { v ->
                    val on = section.vocalSource == v
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (on) dj.accentA else dj.keycap)
                            .border(1.dp, if (on) dj.activeHairline else dj.hairline, RoundedCornerShape(7.dp))
                            .clickable { onUpdateVocal(v) }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = v.label,
                            color = if (on) dj.onAccentA else dj.ink,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Text(
                text = "BEAT / INSTRUMENTAL ROUTING",
                color = dj.inkMuted,
                fontFamily = tokens.monoFont,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                MashupBeatSource.entries.forEach { b ->
                    val on = section.beatSource == b
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (on) dj.accentB else dj.keycap)
                            .border(1.dp, if (on) dj.activeHairline else dj.hairline, RoundedCornerShape(7.dp))
                            .clickable { onUpdateBeat(b) }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = b.label,
                            color = if (on) dj.onAccentB else dj.ink,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Text(
                text = "TRANSITION CURVE",
                color = dj.inkMuted,
                fontFamily = tokens.monoFont,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                MashupTransitionCurve.entries.forEach { tr ->
                    val on = section.transition == tr
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (on) dj.accentA else dj.keycap)
                            .border(1.dp, if (on) dj.activeHairline else dj.hairline, RoundedCornerShape(7.dp))
                            .clickable { onUpdateTransition(tr) }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = tr.label,
                            color = if (on) dj.onAccentA else dj.ink,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// MODULE 8: EASY TRACK PICKER SHEET FOR DECK A & DECK B
// ============================================================================

@Composable
private fun MashupHardwareTrackPickerDialog(
    deckTag: String,
    otherDeckTrack: MashupCandidateTrack,
    libraryCandidates: List<MashupCandidateTrack>,
    dj: DjHardwarePalette,
    onSelect: (MashupCandidateTrack) -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val scope = rememberCoroutineScope()
    val deckAccent = if (deckTag == "A") dj.accentA else dj.accentB
    val deckOnAccent = if (deckTag == "A") dj.onAccentA else dj.onAccentB

    var tab by remember { mutableStateOf(if (libraryCandidates.isNotEmpty()) "LIBRARY" else "STUDIO") }
    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var onlineResults by remember { mutableStateOf<List<YtMusicItem>>(emptyList()) }

    val filteredLibrary = remember(libraryCandidates, query) {
        val q = query.trim().lowercase(Locale.US)
        if (q.isBlank()) libraryCandidates
        else libraryCandidates.filter {
            it.title.lowercase(Locale.US).contains(q) || it.artist.lowercase(Locale.US).contains(q)
        }
    }

    val filteredStudio = remember(query) {
        val q = query.trim().lowercase(Locale.US)
        if (q.isBlank()) BounzeMashupStudioEngine.studioSampleDeck
        else BounzeMashupStudioEngine.studioSampleDeck.filter {
            it.title.lowercase(Locale.US).contains(q) || it.artist.lowercase(Locale.US).contains(q)
        }
    }

    fun runOnlineSearch() {
        val q = query.trim()
        if (q.length < 2) return
        searching = true
        scope.launch {
            onlineResults = runCatching {
                YouTubeCatalogService.searchOfficialSongs(q, maxItems = 18)
            }.getOrDefault(emptyList())
            searching = false
        }
    }

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = !dj.isDark) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(dj.chassisBg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = "LOAD TRACK · DECK $deckTag",
                        color = deckAccent,
                        fontFamily = tokens.monoFont,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Matching against ${otherDeckTrack.title} (${otherDeckTrack.bpm} BPM · ${otherDeckTrack.camelotKey})",
                        color = dj.inkMuted,
                        fontFamily = tokens.monoFont,
                        fontSize = 9.5.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(dj.keycap)
                        .border(1.2.dp, dj.hairline, CircleShape)
                        .clickable(onClick = onDismiss)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = dj.ink, modifier = Modifier.size(18.dp))
                }
            }

            // 3 Source Tabs: MY LIBRARY / STUDIO DECK / ONLINE
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(dj.recessedBay)
                    .border(1.dp, dj.hairline, RoundedCornerShape(10.dp))
                    .padding(3.dp)
            ) {
                listOf(
                    "LIBRARY" to "LIBRARY (${libraryCandidates.size})",
                    "STUDIO" to "STUDIO (${BounzeMashupStudioEngine.studioSampleDeck.size})",
                    "ONLINE" to "ONLINE"
                ).forEach { (id, lbl) ->
                    val active = tab == id
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) deckAccent else Color.Transparent)
                            .clickable { tab = id }
                    ) {
                        Text(
                            text = lbl,
                            color = if (active) deckOnAccent else dj.ink,
                            fontFamily = tokens.monoFont,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Recessed Hardware Search Input
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(dj.faceplate)
                        .border(1.2.dp, dj.hairline, RoundedCornerShape(11.dp))
                        .padding(horizontal = 12.dp)
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = dj.inkMuted, modifier = Modifier.size(18.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(
                            color = dj.ink,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        cursorBrush = SolidColor(deckAccent),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (query.isEmpty()) {
                                Text(
                                    text = if (tab == "ONLINE") "Search any song or artist..." else "Filter tracks by title or artist...",
                                    color = dj.inkMuted,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            inner()
                        }
                    )
                    if (query.isNotEmpty()) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Clear",
                            tint = dj.inkMuted,
                            modifier = Modifier
                                .size(17.dp)
                                .clickable { query = "" }
                        )
                    }
                }

                if (tab == "ONLINE") {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(deckAccent)
                            .border(1.2.dp, dj.activeHairline, RoundedCornerShape(11.dp))
                            .clickable { runOnlineSearch() }
                    ) {
                        if (searching) {
                            CircularProgressIndicator(color = deckOnAccent, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        } else {
                            Icon(Icons.Rounded.Search, contentDescription = "Search", tint = deckOnAccent, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            // Track Results List
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.weight(1f)
            ) {
                when (tab) {
                    "LIBRARY" -> {
                        if (filteredLibrary.isEmpty()) {
                            item {
                                EmptyPickerNotice(
                                    message = "No matching library tracks found — switch to Studio Deck or Online Search.",
                                    dj = dj
                                )
                            }
                        } else {
                            itemsIndexed(filteredLibrary, key = { idx, item -> "lib_${idx}_${item.id}" }) { _, item ->
                                val (_, compat) = BounzeMashupStudioEngine.computeBestPitchShift(otherDeckTrack.camelotKey, item.camelotKey)
                                HardwareTrackPickerRow(
                                    title = item.title,
                                    artist = item.artist,
                                    artworkUrl = item.artworkUrl,
                                    bpmLabel = "${item.bpm} BPM · ${item.camelotKey}",
                                    compatPercent = compat,
                                    accent = deckAccent,
                                    dj = dj,
                                    onClick = { onSelect(item) }
                                )
                            }
                        }
                    }
                    "STUDIO" -> {
                        itemsIndexed(filteredStudio, key = { idx, item -> "stu_${idx}_${item.id}" }) { _, item ->
                            val (_, compat) = BounzeMashupStudioEngine.computeBestPitchShift(otherDeckTrack.camelotKey, item.camelotKey)
                            HardwareTrackPickerRow(
                                title = item.title,
                                artist = item.artist,
                                artworkUrl = item.artworkUrl,
                                bpmLabel = "${item.bpm} BPM · ${item.camelotKey}",
                                compatPercent = compat,
                                accent = deckAccent,
                                dj = dj,
                                onClick = { onSelect(item) }
                            )
                        }
                    }
                    else -> {
                        if (onlineResults.isEmpty() && !searching) {
                            item {
                                EmptyPickerNotice(
                                    message = "Type any song or artist above and tap the search button to load live streams.",
                                    dj = dj
                                )
                            }
                        } else {
                            itemsIndexed(onlineResults, key = { idx, item -> "yt_${idx}_${item.videoId}" }) { idx, item ->
                                val keys = listOf("8A", "9A", "8B", "7A", "10B", "6A")
                                val estKey = keys[idx % keys.size]
                                val estBpm = 118 + (idx * 5) % 24
                                val (_, compat) = BounzeMashupStudioEngine.computeBestPitchShift(otherDeckTrack.camelotKey, estKey)
                                HardwareTrackPickerRow(
                                    title = item.title,
                                    artist = item.artist,
                                    artworkUrl = item.thumbnailUrl,
                                    bpmLabel = "STREAM · $estKey",
                                    compatPercent = compat,
                                    accent = deckAccent,
                                    dj = dj,
                                    onClick = {
                                        onSelect(
                                            MashupCandidateTrack(
                                                id = "yt_${item.videoId}",
                                                title = item.title,
                                                artist = item.artist,
                                                bpm = estBpm,
                                                camelotKey = estKey,
                                                durationSec = item.durationSec.toInt().coerceIn(90, 360),
                                                hookLyricA = item.title,
                                                hookLyricB = item.artist,
                                                accentHex = 0xFF000000L,
                                                mediaUri = "",
                                                videoId = item.videoId,
                                                artworkUrl = item.thumbnailUrl,
                                            )
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyPickerNotice(message: String, dj: DjHardwarePalette) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(dj.faceplate)
            .border(1.dp, dj.hairline, RoundedCornerShape(12.dp))
            .padding(14.dp)
    ) {
        Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = dj.inkMuted, modifier = Modifier.size(20.dp))
        Text(
            text = message,
            color = dj.inkMuted,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun HardwareTrackPickerRow(
    title: String,
    artist: String,
    artworkUrl: String,
    bpmLabel: String,
    compatPercent: Int,
    accent: Color,
    dj: DjHardwarePalette,
    onClick: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(dj.faceplate)
            .border(1.1.dp, dj.hairline, RoundedCornerShape(11.dp))
            .clickable(onClick = onClick)
            .padding(9.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(dj.recessedBay)
                .border(0.9.dp, dj.hairline, RoundedCornerShape(8.dp))
        ) {
            if (artworkUrl.isNotBlank()) {
                AsyncImage(
                    model = artworkUrl,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = dj.inkMuted, modifier = Modifier.size(18.dp))
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                color = dj.ink,
                fontFamily = tokens.displayFont,
                fontWeight = FontWeight.Black,
                fontSize = 13.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = artist,
                color = dj.inkMuted,
                fontSize = 11.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = bpmLabel,
                color = accent,
                fontFamily = tokens.monoFont,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (compatPercent >= 82) dj.ledGreen.copy(alpha = 0.20f) else dj.recessedBay)
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(
                    text = "$compatPercent% MATCH",
                    color = if (compatPercent >= 82) dj.ledGreen else dj.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ============================================================================
// SHARED COMPACT HARDWARE INDICATORS
// ============================================================================

@Composable
private fun DjTelemetryPill(
    text: String,
    dj: DjHardwarePalette,
    highlighted: Boolean = false,
) {
    val tokens = LocalOrngTokens.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(if (highlighted) dj.accentA.copy(alpha = 0.18f) else dj.recessedBay)
            .border(
                width = 0.9.dp,
                color = if (highlighted) dj.accentA.copy(alpha = 0.65f) else dj.hairline,
                shape = RoundedCornerShape(5.dp)
            )
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            color = if (highlighted) dj.accentA else dj.inkMuted,
            fontFamily = tokens.monoFont,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DjMasterLedMeterMini(
    levelA: Float,
    levelB: Float,
    dj: DjHardwarePalette,
    height: Dp = 32.dp,
) {
    Canvas(
        modifier = Modifier
            .width(16.dp)
            .height(height)
            .clip(RoundedCornerShape(4.dp))
            .background(dj.glassBg)
            .border(0.9.dp, dj.glassBezel, RoundedCornerShape(4.dp))
            .padding(2.dp)
    ) {
        val segs = 8
        val gap = 1.5f
        val segH = ((size.height - gap * (segs - 1)) / segs).coerceAtLeast(1.5f)
        val colW = (size.width - 2f) * 0.5f

        fun drawBar(level: Float, x0: Float, accent: Color) {
            val lit = (level.coerceIn(0f, 1f) * segs).roundToInt()
            for (i in 0 until segs) {
                val segFromBottom = i
                val yTop = size.height - (segFromBottom + 1) * segH - segFromBottom * gap
                val frac = (segFromBottom + 1).toFloat() / segs
                val col = when {
                    segFromBottom >= lit -> Color.White.copy(alpha = 0.10f)
                    frac > 0.85f -> dj.alertRed
                    frac > 0.65f -> dj.ledAmber
                    else -> accent
                }
                drawRoundRect(
                    color = col,
                    topLeft = Offset(x0, yTop),
                    size = Size(colW, segH),
                    cornerRadius = CornerRadius(1f, 1f)
                )
            }
        }
        drawBar(levelA, 0f, dj.accentA)
        drawBar(levelB, colW + 2f, dj.accentB)
    }
}
