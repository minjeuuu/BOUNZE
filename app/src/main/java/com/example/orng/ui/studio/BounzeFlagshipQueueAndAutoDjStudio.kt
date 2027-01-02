package com.example.orng.ui.studio

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.PlaybackUiState
import com.example.orng.audio.BounzeAudiophileEngine
import com.example.orng.audio.BounzeRealDualDeckMashupPlayer
import com.example.orng.audio.CrossfadeCurve
import com.example.orng.audio.DualDeckLiveState
import com.example.orng.audio.ProDspRackState
import com.example.orng.data.TrackEntity
import com.example.orng.online.BounzeArtistChannelNormalizer
import com.example.orng.online.BounzeSmartQueueBridge
import com.example.orng.online.SmartVibeTrackRecommendation
import com.example.orng.online.YtMusicItem
import com.example.orng.ui.GenerativeAlbumCover
import com.example.orng.ui.brutalElasticOverscroll
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// ==============================================================================
// FLAGSHIP QUEUE, AUTOMIX & SMART AUTO-DJ CONSOLE
// Tactile Hardware Precision • Recessed Oscilloscope Curves • Zero Visual Noise
// ==============================================================================

/**
 * Resolved color & material system for the Flagship Queue Console.
 * Adapts cleanly to both deep dark artwork backdrops (matte anodized aluminum)
 * and warm studio light backdrops (bone / studio cream with milled ink hairlines).
 */
@Immutable
private data class QueueConsoleTokens(
    val isDark: Boolean,
    val ink: Color,
    val inkMuted: Color,
    val inkSubtle: Color,
    val hairline: Color,
    val hairlineStrong: Color,
    val chassisSurface: Color,
    val chassisElevated: Color,
    val recessedWell: Color,
    val activePillBg: Color,
    val activePillInk: Color,
    val accent: Color,
    val onAccent: Color,
    val deckACurveColor: Color,
    val deckBCurveColor: Color,
    val overlapFillColor: Color,
    val dividerColor: Color,
    val heroFill: Color,
    val heroBorder: Color,
    val swipeJumpRail: Color,
    val swipeQueueRail: Color,
    val confirmGreen: Color,
)

@Composable
private fun rememberQueueConsoleTokens(
    isDarkBackdrop: Boolean,
    ink: Color,
    inkMuted: Color,
    border: Color,
): QueueConsoleTokens {
    val orng = LocalOrngTokens.current
    val accent = orng.palette.accent
    val onAccent = orng.palette.onAccent
    val success = orng.palette.success
    return remember(isDarkBackdrop, ink, inkMuted, border, accent, onAccent, success) {
        if (isDarkBackdrop) {
            QueueConsoleTokens(
                isDark = true,
                ink = ink,
                inkMuted = inkMuted,
                inkSubtle = ink.copy(alpha = 0.44f),
                hairline = Color.White.copy(alpha = 0.12f),
                hairlineStrong = Color.White.copy(alpha = 0.22f),
                chassisSurface = Color(0xFF141519).copy(alpha = 0.56f),
                chassisElevated = Color.White.copy(alpha = 0.10f),
                recessedWell = Color(0xFF0A0B0E).copy(alpha = 0.68f),
                activePillBg = Color(0xFFF4F1EA),
                activePillInk = Color(0xFF101116),
                accent = accent,
                onAccent = onAccent,
                deckACurveColor = Color(0xFFF4F1EA),
                deckBCurveColor = accent,
                overlapFillColor = accent.copy(alpha = 0.20f),
                dividerColor = Color.White.copy(alpha = 0.08f),
                heroFill = Color.White.copy(alpha = 0.11f),
                heroBorder = Color.White.copy(alpha = 0.20f),
                swipeJumpRail = accent.copy(alpha = 0.26f),
                swipeQueueRail = Color.White.copy(alpha = 0.16f),
                confirmGreen = success,
            )
        } else {
            QueueConsoleTokens(
                isDark = false,
                ink = ink,
                inkMuted = inkMuted,
                inkSubtle = ink.copy(alpha = 0.42f),
                hairline = border.copy(alpha = 0.26f),
                hairlineStrong = border.copy(alpha = 0.46f),
                chassisSurface = Color(0xFFF4F1EA).copy(alpha = 0.84f),
                chassisElevated = Color(0xFFFFFFFF).copy(alpha = 0.78f),
                recessedWell = Color(0xFF141519).copy(alpha = 0.90f),
                activePillBg = Color(0xFF141519),
                activePillInk = Color(0xFFF4F1EA),
                accent = accent,
                onAccent = onAccent,
                deckACurveColor = Color(0xFFF4F1EA),
                deckBCurveColor = accent,
                overlapFillColor = accent.copy(alpha = 0.26f),
                dividerColor = border.copy(alpha = 0.16f),
                heroFill = Color(0xFFFFFFFF).copy(alpha = 0.74f),
                heroBorder = border.copy(alpha = 0.36f),
                swipeJumpRail = accent.copy(alpha = 0.22f),
                swipeQueueRail = Color(0xFF141519).copy(alpha = 0.12f),
                confirmGreen = success,
            )
        }
    }
}

/**
 * The 4 modes of the tactile queue console switch.
 */
private enum class QueueConsoleTab(
    val id: String,
    val label: String,
    val compactLabel: String,
) {
    UP_NEXT("UP_NEXT", "Up Next", "Up Next"),
    FAMILIAR("FAMILIAR", "Familiar", "Familiar"),
    DISCOVERY("DISCOVERY", "Discovery", "Discover"),
    PREVIEW("PREVIEW", "Preview", "Preview");

    companion object {
        fun fromId(raw: String): QueueConsoleTab =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: UP_NEXT
    }
}

/**
 * Quick inline filter presets for the Up Next tracklist.
 */
private enum class QueueFilterMode(val label: String) {
    ALL("All"),
    LOSSLESS("Lossless"),
    HI_RES("Hi-Res"),
    FAVORITES("Favorites"),
}

/**
 * AutoMix curve presets mapped to [CrossfadeCurve] & [BounzeRealDualDeckMashupPlayer].
 */
private enum class AutoMixCurveMode(
    val id: String,
    val label: String,
    val telemetryCode: String,
    val detailHint: String,
) {
    OFF("OFF", "Off", "CUT", "Gapless direct splice • 0.0s overlap"),
    SMOOTH("LOG", "Smooth", "LOG", "Equal-power logarithmic crossfade"),
    BEAT_MATCH("SCURVE", "Beat Match", "S-CRV", "Harmonic S-curve phrase beat-sync");
}

/**
 * Pre-computed snapshot of the queue around the active playing track.
 */
@Immutable
private data class QueueTelemetrySnapshot(
    val allTracks: List<TrackEntity>,
    val currentTrack: TrackEntity?,
    val currentIndex: Int,
    val historyTracks: List<TrackEntity>,
    val upNextTracks: List<TrackEntity>,
    val nextTrack: TrackEntity?,
    val totalTrackCount: Int,
    val remainingTrackCount: Int,
    val remainingRuntimeMs: Long,
    val totalRuntimeMs: Long,
    val losslessCount: Int,
    val hiResCount: Int,
    val favoriteCount: Int,
    val averageBpm: Int,
)

/**
 * BPM & key compatibility analysis between Deck A (current) and Deck B (next).
 */
@Immutable
private data class BpmCompatibilityInfo(
    val bpmA: Int,
    val bpmB: Int,
    val deltaBpm: Int,
    val verdict: String,
    val isLocked: Boolean,
    val keyPairLabel: String,
)

private val LOSSLESS_CODECS = setOf("FLAC", "ALAC", "WAV", "AIFF", "DSD", "DSF", "DFF", "PCM", "APE", "WV")

private fun isTrackLossless(track: TrackEntity): Boolean {
    val upper = track.codec.trim().uppercase(Locale.US)
    return upper in LOSSLESS_CODECS || track.isHiRes
}

private fun formatQueueRuntimeCompact(durationMs: Long): String {
    val totalSec = (durationMs / 1000L).coerceAtLeast(0L)
    if (totalSec <= 0L) return "0m"
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    return when {
        hours > 0L && mins > 0L -> "${hours}h ${mins}m"
        hours > 0L -> "${hours}h"
        mins > 0L -> "${mins}m"
        else -> "${totalSec}s"
    }
}

private fun formatTrackDurationMmSs(durationMs: Long): String {
    val totalSec = (durationMs / 1000L).coerceAtLeast(0L)
    if (totalSec <= 0L) return "--:--"
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.US, "%d:%02d", mins, secs)
    }
}

private fun formatSecDurationMmSs(durationSec: Long): String =
    formatTrackDurationMmSs(durationSec.coerceAtLeast(0L) * 1000L)

private fun formatCodecTelemetryChip(track: TrackEntity): String {
    val codec = track.codec.trim().uppercase(Locale.US).ifBlank { "STREAM" }
    val khz = when {
        track.sampleRateHz <= 0 -> ""
        track.sampleRateHz % 1000 == 0 -> "${track.sampleRateHz / 1000}kHz"
        else -> String.format(Locale.US, "%.1fkHz", track.sampleRateHz / 1000f)
    }
    val bit = if (track.bitDepth > 0 && isTrackLossless(track)) "${track.bitDepth}B" else ""
    return listOf(codec, bit, khz).filter { it.isNotBlank() }.joinToString(" • ")
}

private fun formatTrackShortFidelityTag(track: TrackEntity): String? {
    if (track.isHiRes) return "HR"
    val upper = track.codec.trim().uppercase(Locale.US)
    if (upper in LOSSLESS_CODECS) return upper.take(4)
    return null
}

private fun normalizeArtistLabel(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return "Unknown Artist"
    return BounzeArtistChannelNormalizer.normalizeArtistName(trimmed).ifBlank { trimmed }
}

private fun trackToYtItemForBridge(track: TrackEntity): YtMusicItem {
    val normalizedArtist = normalizeArtistLabel(track.artist)
    return YtMusicItem(
        videoId = if (track.id.startsWith("yt_")) track.id.removePrefix("yt_") else "local_${track.id}",
        title = track.title,
        artist = normalizedArtist,
        album = track.album,
        durationSec = (track.durationMs / 1000L).coerceAtLeast(0L),
        thumbnailUrl = track.artUri.orEmpty(),
        isVideo = false,
    )
}

private fun buildQueueTelemetry(
    currentTrack: TrackEntity?,
    playback: PlaybackUiState,
): QueueTelemetrySnapshot {
    val queue = playback.queue
    val resolvedIdx = when {
        currentTrack != null -> {
            val byId = queue.indexOfFirst { it.id == currentTrack.id }
            if (byId >= 0) byId else playback.queueIndex.coerceIn(-1, queue.lastIndex)
        }
        queue.isNotEmpty() -> playback.queueIndex.coerceIn(0, queue.lastIndex)
        else -> -1
    }
    val effectiveCurrent = currentTrack ?: queue.getOrNull(resolvedIdx)
    val history = if (resolvedIdx > 0) queue.subList(0, resolvedIdx) else emptyList()
    val upNext = if (resolvedIdx >= 0 && resolvedIdx + 1 < queue.size) {
        queue.subList(resolvedIdx + 1, queue.size)
    } else if (resolvedIdx < 0) {
        queue
    } else {
        emptyList()
    }
    val currentRemaining = if (effectiveCurrent != null) {
        val total = max(effectiveCurrent.durationMs, playback.durationMs)
        (total - playback.positionMs).coerceAtLeast(0L)
    } else {
        0L
    }
    val upNextMs = upNext.sumOf { it.durationMs.coerceAtLeast(0L) }
    val totalMs = queue.sumOf { it.durationMs.coerceAtLeast(0L) }
    val losslessCount = queue.count { isTrackLossless(it) }
    val hiResCount = queue.count { it.isHiRes }
    val favoriteCount = queue.count { it.isFavorite }
    val validBpms = queue.map { it.bpm }.filter { it in 55..210 }
    val avgBpm = if (validBpms.isNotEmpty()) validBpms.sum() / validBpms.size else (effectiveCurrent?.bpm ?: 0)

    return QueueTelemetrySnapshot(
        allTracks = queue,
        currentTrack = effectiveCurrent,
        currentIndex = resolvedIdx,
        historyTracks = history,
        upNextTracks = upNext,
        nextTrack = upNext.firstOrNull(),
        totalTrackCount = queue.size,
        remainingTrackCount = upNext.size,
        remainingRuntimeMs = currentRemaining + upNextMs,
        totalRuntimeMs = totalMs,
        losslessCount = losslessCount,
        hiResCount = hiResCount,
        favoriteCount = favoriteCount,
        averageBpm = avgBpm,
    )
}

private fun analyzeBpmCompatibility(
    deckA: TrackEntity?,
    deckB: TrackEntity?,
): BpmCompatibilityInfo {
    val bpmA = deckA?.bpm?.takeIf { it in 50..220 } ?: 104
    val bpmB = deckB?.bpm?.takeIf { it in 50..220 } ?: bpmA
    val directDelta = abs(bpmA - bpmB)
    val halfDoubleDelta = min(abs(bpmA * 2 - bpmB), abs(bpmA - bpmB * 2))
    val verdict = when {
        deckA == null || deckB == null -> "STANDBY"
        directDelta <= 3 -> "BPM LOCKED"
        directDelta <= 8 -> "SMOOTH SYNC"
        halfDoubleDelta <= 5 -> "HALF/DBL SYNC"
        else -> "FREE BLEND"
    }
    val keyA = deckA?.musicalKey?.trim().orEmpty().ifBlank { "—" }
    val keyB = deckB?.musicalKey?.trim().orEmpty().ifBlank { "—" }
    val keyPair = if (keyA == "—" && keyB == "—") "KEY AUTO" else "$keyA → $keyB"
    return BpmCompatibilityInfo(
        bpmA = bpmA,
        bpmB = bpmB,
        deltaBpm = bpmB - bpmA,
        verdict = verdict,
        isLocked = directDelta <= 6 || halfDoubleDelta <= 5,
        keyPairLabel = keyPair,
    )
}

/**
 * Extracts or deterministically synthesizes normalized waveform envelope bars (0.12f..1f)
 * from [TrackEntity.waveformPeaksJson] so the Preview Transition Bridge renders real audio shapes.
 */
private fun resolveTrackEnvelopeBars(
    track: TrackEntity?,
    barCount: Int,
    fromTail: Boolean,
): FloatArray {
    val out = FloatArray(barCount)
    val rawJson = track?.waveformPeaksJson.orEmpty()
    val parsed = ArrayList<Float>(64)
    if (rawJson.length > 4) {
        val sb = StringBuilder(12)
        for (i in rawJson.indices) {
            val c = rawJson[i]
            if (c in '0'..'9' || c == '.' || c == '-') {
                sb.append(c)
            } else if (sb.isNotEmpty()) {
                sb.toString().toFloatOrNull()?.let { v ->
                    parsed.add(v.coerceIn(0.05f, 1f))
                }
                sb.setLength(0)
            }
        }
        if (sb.isNotEmpty()) {
            sb.toString().toFloatOrNull()?.let { v -> parsed.add(v.coerceIn(0.05f, 1f)) }
        }
    }
    if (parsed.size >= 8) {
        val windowSize = (parsed.size / 3).coerceAtLeast(8).coerceAtMost(parsed.size)
        val startIdx = if (fromTail) (parsed.size - windowSize).coerceAtLeast(0) else 0
        for (i in 0 until barCount) {
            val frac = i.toFloat() / (barCount - 1).coerceAtLeast(1)
            val sampleIdx = (startIdx + (frac * (windowSize - 1))).roundToInt().coerceIn(0, parsed.lastIndex)
            out[i] = parsed[sampleIdx].coerceIn(0.14f, 1f)
        }
        return out
    }
    // Deterministic seeded musical contour when waveform peaks haven't been analyzed yet
    val seed = ((track?.id?.hashCode() ?: 1337) xor (track?.bpm ?: 96) * 31)
    for (i in 0 until barCount) {
        val t = i.toFloat() / (barCount - 1).coerceAtLeast(1)
        val phaseA = (seed and 0xFF) * 0.07f + t * 9.5f
        val phaseB = ((seed ushr 8) and 0xFF) * 0.11f + t * 19.2f
        val harmonic = 0.48f + 0.26f * sin(phaseA) + 0.15f * cos(phaseB)
        // Natural phrase taper at track tail or intro build-in
        val phraseShape = if (fromTail) {
            1f - (t * t * 0.42f)
        } else {
            0.54f + (t * 0.46f)
        }
        out[i] = (harmonic * phraseShape).coerceIn(0.16f, 0.96f)
    }
    return out
}

/**
 * Evaluates real Deck A outgoing gain and Deck B incoming gain at normalized transition t in [0, 1].
 */
private fun evaluateCrossfadeGains(
    mode: AutoMixCurveMode,
    t: Float,
): Pair<Float, Float> {
    val u = t.coerceIn(0f, 1f)
    return when (mode) {
        AutoMixCurveMode.OFF -> {
            if (u < 0.5f) 1f to 0f else 0f to 1f
        }
        AutoMixCurveMode.SMOOTH -> {
            // Equal-power logarithmic/cosine fade preserving perceived loudness across the splice
            val gainA = sqrt((1f - u).coerceIn(0f, 1f))
            val gainB = sqrt(u)
            gainA to gainB
        }
        AutoMixCurveMode.BEAT_MATCH -> {
            // Smooth cubic S-curve overlap with tight beat-matched midpoint crossover
            val s = u * u * (3f - 2f * u)
            val gainA = cos(s * (PI.toFloat() * 0.5f)).coerceIn(0f, 1f)
            val gainB = sin(s * (PI.toFloat() * 0.5f)).coerceIn(0f, 1f)
            gainA to gainB
        }
    }
}

/**
 * Soft vertical edge fade for scrollable queue lists so tracks dissolve cleanly into the chassis.
 */
private fun Modifier.queueFadingEdges(
    topFade: Dp = 12.dp,
    bottomFade: Dp = 28.dp,
): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithCache {
        val h = size.height.coerceAtLeast(1f)
        val topStop = (topFade.toPx() / h).coerceIn(0f, 0.25f)
        val bottomStop = (1f - (bottomFade.toPx() / h)).coerceIn(0.55f, 1f)
        val maskBrush = Brush.verticalGradient(
            0f to Color.Transparent,
            topStop to Color.Black,
            bottomStop to Color.Black,
            1f to Color.Transparent,
        )
        onDrawWithContent {
            drawContent()
            drawRect(brush = maskBrush, blendMode = BlendMode.DstIn)
        }
    }

// ==============================================================================
// PUBLIC EXPORTED COMPOSABLE
// ==============================================================================

@Composable
fun BounzeFlagshipQueueConsoleBody(
    track: TrackEntity?,
    playback: PlaybackUiState,
    activeTab: String,
    onSelectTab: (String) -> Unit,
    familiarRecs: List<SmartVibeTrackRecommendation>,
    discoveryRecs: List<SmartVibeTrackRecommendation>,
    loadingVibe: Boolean,
    onRefreshVibe: () -> Unit,
    isDarkBackdrop: Boolean,
    ink: Color,
    inkMuted: Color,
    border: Color,
    onSelectTrack: (TrackEntity) -> Unit,
    onOpenQueueManage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ct = rememberQueueConsoleTokens(
        isDarkBackdrop = isDarkBackdrop,
        ink = ink,
        inkMuted = inkMuted,
        border = border,
    )
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val currentTab = remember(activeTab) { QueueConsoleTab.fromId(activeTab) }
    val telemetry = remember(track?.id, track?.durationMs, playback.queue, playback.queueIndex, playback.positionMs, playback.durationMs) {
        buildQueueTelemetry(track, playback)
    }

    // Live audio engine telemetry & AutoMix state
    val dspState by BounzeAudiophileEngine.dspState.collectAsState()
    val dualDeckState by BounzeRealDualDeckMashupPlayer.state.collectAsState()

    var autoMixMode by remember(dualDeckState.autoMixEnabled, dspState.crossfadeCurve, dspState.beatMatchedAutomix) {
        mutableStateOf(
            when {
                !dualDeckState.autoMixEnabled -> AutoMixCurveMode.OFF
                dspState.crossfadeCurve == CrossfadeCurve.LOGARITHMIC && !dspState.beatMatchedAutomix -> AutoMixCurveMode.SMOOTH
                else -> AutoMixCurveMode.BEAT_MATCH
            }
        )
    }

    var liveAutoplayMode by remember {
        mutableStateOf(BounzeSmartQueueBridge.activeAutoDjMode.ifBlank { "FAMILIAR" })
    }
    var autoMixInspectorExpanded by remember { mutableStateOf(false) }

    // Filter & quick search state for Up Next
    var filterTrayVisible by remember { mutableStateOf(false) }
    var filterMode by remember { mutableStateOf(QueueFilterMode.ALL) }
    var filterQuery by remember { mutableStateOf("") }
    var showHistorySection by remember { mutableStateOf(false) }

    // Checkmark spring confirmation map for "+ Play Next" actions across feeds & swipes
    val recentlyQueuedIds = remember { mutableStateMapOf<String, Long>() }

    // Shared LazyListState for Up Next so Jump-to-Playing stays rock-solid
    val upNextListState = rememberLazyListState()

    // Filtered Up Next list
    val filteredUpNext = remember(telemetry.upNextTracks, filterMode, filterQuery) {
        val q = filterQuery.trim().lowercase(Locale.US)
        telemetry.upNextTracks.filter { item ->
            val modePass = when (filterMode) {
                QueueFilterMode.ALL -> true
                QueueFilterMode.LOSSLESS -> isTrackLossless(item)
                QueueFilterMode.HI_RES -> item.isHiRes
                QueueFilterMode.FAVORITES -> item.isFavorite
            }
            if (!modePass) return@filter false
            if (q.isEmpty()) return@filter true
            val normalizedArtist = normalizeArtistLabel(item.artist).lowercase(Locale.US)
            item.title.lowercase(Locale.US).contains(q) ||
                normalizedArtist.contains(q) ||
                item.album.lowercase(Locale.US).contains(q) ||
                item.codec.lowercase(Locale.US).contains(q)
        }
    }

    val isFilterActive = filterMode != QueueFilterMode.ALL || filterQuery.isNotBlank()

    // Sync AutoMix changes to real BOUNZE audio engines
    val onSelectAutoMixMode: (AutoMixCurveMode) -> Unit = remember {
        { mode ->
            autoMixMode = mode
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            when (mode) {
                AutoMixCurveMode.OFF -> {
                    BounzeRealDualDeckMashupPlayer.setAutoMixEnabled(false)
                    BounzeAudiophileEngine.updateDspState {
                        it.copy(beatMatchedAutomix = false)
                    }
                }
                AutoMixCurveMode.SMOOTH -> {
                    BounzeRealDualDeckMashupPlayer.setAutoMixEnabled(true)
                    BounzeAudiophileEngine.updateDspState {
                        it.copy(
                            crossfadeCurve = CrossfadeCurve.LOGARITHMIC,
                            beatMatchedAutomix = false,
                        )
                    }
                }
                AutoMixCurveMode.BEAT_MATCH -> {
                    BounzeRealDualDeckMashupPlayer.setAutoMixEnabled(true)
                    BounzeAudiophileEngine.updateDspState {
                        it.copy(
                            crossfadeCurve = CrossfadeCurve.S_CURVE,
                            beatMatchedAutomix = true,
                        )
                    }
                }
            }
        }
    }

    val onSwitchAutoDjMode: (String) -> Unit = remember {
        { modeKey ->
            liveAutoplayMode = modeKey
            BounzeSmartQueueBridge.activeAutoDjMode = modeKey
            BounzeSmartQueueBridge.onAutoplayModeChanged?.invoke(modeKey)
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    val onMarkQueued: (String) -> Unit = remember {
        { itemKey ->
            recentlyQueuedIds[itemKey] = System.currentTimeMillis()
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    // Track visibility of Current Playing Hero Card for Jump-to-Playing capsule & ribbon button
    val currentHeroKey = "hero_now_playing_${telemetry.currentTrack?.id.orEmpty()}"
    val isCurrentTrackVisible by remember(upNextListState, currentHeroKey, currentTab) {
        derivedStateOf {
            if (currentTab != QueueConsoleTab.UP_NEXT || telemetry.currentTrack == null) {
                true
            } else {
                val visible = upNextListState.layoutInfo.visibleItemsInfo
                visible.isEmpty() || visible.any { it.key == currentHeroKey }
            }
        }
    }
    val currentHeroScrollTargetIndex = remember(showHistorySection, telemetry.historyTracks.size) {
        if (showHistorySection && telemetry.historyTracks.isNotEmpty()) {
            // History toggle + History rows + Now Playing Hero
            1 + telemetry.historyTracks.size
        } else if (telemetry.historyTracks.isNotEmpty()) {
            // Collapsed history pill + Now Playing Hero
            1
        } else {
            0
        }
    }
    val isCurrentTrackAboveViewport by remember(upNextListState, currentHeroScrollTargetIndex) {
        derivedStateOf {
            upNextListState.firstVisibleItemIndex > currentHeroScrollTargetIndex
        }
    }

    val jumpToPlaying: () -> Unit = remember(currentHeroScrollTargetIndex, currentTab) {
        {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            if (currentTab != QueueConsoleTab.UP_NEXT) {
                onSelectTab(QueueConsoleTab.UP_NEXT.id)
            }
            scope.launch {
                upNextListState.animateScrollToItem(currentHeroScrollTargetIndex)
            }
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // 1. Hardware Queue Telemetry & Utility Ribbon
        QueueTelemetryUtilityRibbon(
            telemetry = telemetry,
            isPlaying = playback.isPlaying,
            isFilterActive = isFilterActive,
            filterTrayVisible = filterTrayVisible,
            showJumpChip = !isCurrentTrackVisible && telemetry.currentTrack != null,
            onToggleFilterTray = {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                if (currentTab != QueueConsoleTab.UP_NEXT) {
                    onSelectTab(QueueConsoleTab.UP_NEXT.id)
                }
                filterTrayVisible = !filterTrayVisible
            },
            onJumpToPlaying = jumpToPlaying,
            onOpenQueueManage = {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onOpenQueueManage()
            },
            ct = ct,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        )

        // 1b. Collapsible Inline Filter & Quick-Search Tray
        AnimatedVisibility(
            visible = filterTrayVisible && currentTab == QueueConsoleTab.UP_NEXT,
            enter = fadeIn(tween(170)) + expandVertically(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)),
            exit = fadeOut(tween(130)) + shrinkVertically(tween(160)),
        ) {
            QueueInlineFilterTray(
                filterMode = filterMode,
                filterQuery = filterQuery,
                matchedCount = filteredUpNext.size,
                totalUpNextCount = telemetry.upNextTracks.size,
                telemetry = telemetry,
                onSelectFilter = { mode ->
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    filterMode = mode
                },
                onQueryChange = { filterQuery = it },
                onClearAll = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    filterMode = QueueFilterMode.ALL
                    filterQuery = ""
                },
                ct = ct,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            )
        }

        // 2. 4-Mode Tactile Segmented Switch (Up Next | Familiar | Discovery | Preview)
        QueueFourModeSegmentedSwitch(
            activeTab = currentTab,
            upNextCount = telemetry.totalTrackCount,
            familiarCount = familiarRecs.size,
            discoveryCount = discoveryRecs.size,
            onSelectTab = { nextTab ->
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onSelectTab(nextTab.id)
                if (nextTab == QueueConsoleTab.FAMILIAR || nextTab == QueueConsoleTab.DISCOVERY) {
                    liveAutoplayMode = nextTab.id
                    BounzeSmartQueueBridge.activeAutoDjMode = nextTab.id
                    BounzeSmartQueueBridge.onAutoplayModeChanged?.invoke(nextTab.id)
                }
            },
            ct = ct,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        )

        // 3. Interactive AutoPlay + AutoMix Console Strip (with live crossfade curve mini-canvas)
        AutoPlayAndAutoMixConsoleStrip(
            activeTab = currentTab,
            liveAutoplayMode = liveAutoplayMode,
            autoMixMode = autoMixMode,
            dspState = dspState,
            dualDeckState = dualDeckState,
            isPlaying = playback.isPlaying,
            loadingVibe = loadingVibe,
            inspectorExpanded = autoMixInspectorExpanded,
            currentTrack = telemetry.currentTrack,
            nextTrack = telemetry.nextTrack,
            onSwitchAutoDjMode = onSwitchAutoDjMode,
            onRefreshVibe = {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onRefreshVibe()
            },
            onSelectAutoMixMode = onSelectAutoMixMode,
            onToggleInspector = {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                autoMixInspectorExpanded = !autoMixInspectorExpanded
            },
            ct = ct,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        )

        // 4. Primary Animated Tab Viewport
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            AnimatedContent(
                targetState = currentTab,
                transitionSpec = {
                    fadeIn(tween(190, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(130, easing = FastOutSlowInEasing))
                },
                label = "flagship_queue_console_viewport",
                modifier = Modifier.fillMaxSize(),
            ) { tab ->
                when (tab) {
                    QueueConsoleTab.UP_NEXT -> {
                        UpNextFlagshipTracklist(
                            telemetry = telemetry,
                            filteredUpNext = filteredUpNext,
                            isFilterActive = isFilterActive,
                            playback = playback,
                            listState = upNextListState,
                            currentHeroKey = currentHeroKey,
                            showHistorySection = showHistorySection,
                            onToggleHistorySection = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                showHistorySection = !showHistorySection
                            },
                            recentlyQueuedIds = recentlyQueuedIds,
                            onSelectTrack = { chosen ->
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onSelectTrack(chosen)
                            },
                            onSwipePlayNext = { chosen ->
                                val yt = trackToYtItemForBridge(chosen)
                                val handled = BounzeSmartQueueBridge.onEnqueueVibeTrack != null
                                BounzeSmartQueueBridge.onEnqueueVibeTrack?.invoke(yt, true)
                                onMarkQueued(chosen.id)
                                if (!handled) onOpenQueueManage()
                            },
                            onOpenQueueManage = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onOpenQueueManage()
                            },
                            onClearFilter = {
                                filterMode = QueueFilterMode.ALL
                                filterQuery = ""
                            },
                            ct = ct,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    QueueConsoleTab.FAMILIAR -> {
                        AutoDjVibeFeedList(
                            mode = QueueConsoleTab.FAMILIAR,
                            recs = familiarRecs,
                            loadingVibe = loadingVibe,
                            seedTrack = telemetry.currentTrack,
                            recentlyQueuedIds = recentlyQueuedIds,
                            onRefreshVibe = onRefreshVibe,
                            onMarkQueued = onMarkQueued,
                            ct = ct,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    QueueConsoleTab.DISCOVERY -> {
                        AutoDjVibeFeedList(
                            mode = QueueConsoleTab.DISCOVERY,
                            recs = discoveryRecs,
                            loadingVibe = loadingVibe,
                            seedTrack = telemetry.currentTrack,
                            recentlyQueuedIds = recentlyQueuedIds,
                            onRefreshVibe = onRefreshVibe,
                            onMarkQueued = onMarkQueued,
                            ct = ct,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    QueueConsoleTab.PREVIEW -> {
                        PlayingNextPreviewDeck(
                            telemetry = telemetry,
                            playback = playback,
                            autoMixMode = autoMixMode,
                            dualDeckState = dualDeckState,
                            dspState = dspState,
                            familiarRecs = familiarRecs,
                            discoveryRecs = discoveryRecs,
                            liveAutoplayMode = liveAutoplayMode,
                            onSelectAutoMixMode = onSelectAutoMixMode,
                            onSelectTrack = { chosen ->
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onSelectTrack(chosen)
                            },
                            onOpenQueueManage = onOpenQueueManage,
                            ct = ct,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            // Floating "Jump to Playing" Hardware Capsule when scrolled away from Now Playing
            androidx.compose.animation.AnimatedVisibility(
                visible = currentTab == QueueConsoleTab.UP_NEXT &&
                    !isCurrentTrackVisible &&
                    telemetry.currentTrack != null,
                enter = slideInVertically(
                    initialOffsetY = { it / 2 },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                ) + fadeIn(tween(170)),
                exit = slideOutVertically(
                    targetOffsetY = { it / 2 },
                    animationSpec = tween(150),
                ) + fadeOut(tween(130)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp),
            ) {
                telemetry.currentTrack?.let { active ->
                    JumpToPlayingFloatingCapsule(
                        track = active,
                        isPlaying = playback.isPlaying,
                        isAboveViewport = isCurrentTrackAboveViewport,
                        onClick = jumpToPlaying,
                        ct = ct,
                    )
                }
            }
        }
    }
}

// ==============================================================================
// SECTION 1: HARDWARE QUEUE TELEMETRY & UTILITY RIBBON
// ==============================================================================

@Composable
private fun QueueTelemetryUtilityRibbon(
    telemetry: QueueTelemetrySnapshot,
    isPlaying: Boolean,
    isFilterActive: Boolean,
    filterTrayVisible: Boolean,
    showJumpChip: Boolean,
    onToggleFilterTray: () -> Unit,
    onJumpToPlaying: () -> Unit,
    onOpenQueueManage: () -> Unit,
    ct: QueueConsoleTokens,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val pulseTransition = rememberInfiniteTransition(label = "telemetry_led_pulse")
    val ledAlpha by pulseTransition.animateFloat(
        initialValue = 0.42f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(920, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "led_alpha",
    )

    val trackCountLabel = if (telemetry.totalTrackCount == 1) {
        "1 TRACK"
    } else {
        "${telemetry.totalTrackCount} TRACKS"
    }
    val remainingLabel = formatQueueRuntimeCompact(telemetry.remainingRuntimeMs)
    val fidelityChipLabel = when {
        telemetry.hiResCount > 0 -> "${telemetry.hiResCount} HI-RES"
        telemetry.losslessCount > 0 -> "${telemetry.losslessCount} LOSSLESS"
        else -> null
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(ct.chassisSurface)
            .border(0.75.dp, ct.hairline, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp),
    ) {
        // Live signal LED indicator
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(
                    if (isPlaying) ct.accent.copy(alpha = ledAlpha) else ct.inkSubtle
                )
        )

        // Track count + remaining runtime readout
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = trackCountLabel,
                color = ct.ink,
                fontFamily = tokens.monoFont,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )

            Box(
                modifier = Modifier
                    .size(2.5.dp)
                    .clip(CircleShape)
                    .background(ct.inkSubtle)
            )

            Text(
                text = remainingLabel,
                color = ct.inkMuted,
                fontFamily = tokens.monoFont,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.4.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )

            if (fidelityChipLabel != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(ct.chassisElevated)
                        .border(0.6.dp, ct.hairline, RoundedCornerShape(5.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = fidelityChipLabel,
                        color = ct.ink,
                        fontFamily = tokens.monoFont,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.5.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Quick Jump-to-Playing chip when scrolled away
        AnimatedVisibility(
            visible = showJumpChip,
            enter = fadeIn(tween(140)) + scaleIn(initialScale = 0.9f),
            exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.9f),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(ct.activePillBg)
                    .clickable(onClick = onJumpToPlaying)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = "Jump to playing",
                    tint = ct.activePillInk,
                    modifier = Modifier.size(11.dp),
                )
                Text(
                    text = "NOW",
                    color = ct.activePillInk,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Tactile Filter Toggle Chip
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(
                    when {
                        filterTrayVisible || isFilterActive -> ct.activePillBg
                        else -> Color.Transparent
                    }
                )
                .border(
                    width = 0.6.dp,
                    color = if (filterTrayVisible || isFilterActive) Color.Transparent else ct.hairline,
                    shape = RoundedCornerShape(6.dp),
                )
                .clickable(onClick = onToggleFilterTray)
                .padding(horizontal = 7.dp, vertical = 3.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.FilterList,
                contentDescription = "Filter queue",
                tint = if (filterTrayVisible || isFilterActive) ct.activePillInk else ct.inkMuted,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = if (isFilterActive) "ACTIVE" else "FILTER",
                color = if (filterTrayVisible || isFilterActive) ct.activePillInk else ct.inkMuted,
                fontFamily = tokens.monoFont,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Queue Manage / Reorder button
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable(onClick = onOpenQueueManage)
                .padding(horizontal = 5.dp, vertical = 3.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = "Manage queue",
                tint = ct.inkMuted,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@Composable
private fun QueueInlineFilterTray(
    filterMode: QueueFilterMode,
    filterQuery: String,
    matchedCount: Int,
    totalUpNextCount: Int,
    telemetry: QueueTelemetrySnapshot,
    onSelectFilter: (QueueFilterMode) -> Unit,
    onQueryChange: (String) -> Unit,
    onClearAll: () -> Unit,
    ct: QueueConsoleTokens,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ct.chassisSurface)
            .border(0.75.dp, ct.hairline, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp),
    ) {
        // Inline Hardware Search Field
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (ct.isDark) Color.Black.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.72f))
                .border(0.65.dp, ct.hairline, RoundedCornerShape(8.dp))
                .padding(horizontal = 9.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = ct.inkMuted,
                modifier = Modifier.size(14.dp),
            )
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier.weight(1f),
            ) {
                if (filterQuery.isEmpty()) {
                    Text(
                        text = "Filter upcoming title, artist, album or codec…",
                        color = ct.inkSubtle,
                        fontFamily = tokens.bodyFont,
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = filterQuery,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = ct.ink,
                        fontFamily = tokens.bodyFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    cursorBrush = SolidColor(ct.accent),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Text(
                text = "$matchedCount/$totalUpNextCount",
                color = ct.inkMuted,
                fontFamily = tokens.monoFont,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            if (filterQuery.isNotEmpty() || filterMode != QueueFilterMode.ALL) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(ct.chassisElevated)
                        .clickable(onClick = onClearAll),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear filter",
                        tint = ct.ink,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }

        // Hardware Filter Keycaps
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(QueueFilterMode.entries, key = { it.name }) { mode ->
                val selected = filterMode == mode
                val countBadge = when (mode) {
                    QueueFilterMode.ALL -> telemetry.upNextTracks.size
                    QueueFilterMode.LOSSLESS -> telemetry.upNextTracks.count { isTrackLossless(it) }
                    QueueFilterMode.HI_RES -> telemetry.upNextTracks.count { it.isHiRes }
                    QueueFilterMode.FAVORITES -> telemetry.upNextTracks.count { it.isFavorite }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (selected) ct.activePillBg else ct.chassisElevated)
                        .border(
                            width = 0.65.dp,
                            color = if (selected) Color.Transparent else ct.hairline,
                            shape = CircleShape,
                        )
                        .clickable { onSelectFilter(mode) }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = mode.label,
                        color = if (selected) ct.activePillInk else ct.inkMuted,
                        fontFamily = tokens.bodyFont,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = countBadge.toString(),
                        color = if (selected) ct.activePillInk.copy(alpha = 0.72f) else ct.inkSubtle,
                        fontFamily = tokens.monoFont,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

// ==============================================================================
// SECTION 2: 4-MODE TACTILE SEGMENTED SWITCH
// Smooth spring-gliding hardware indicator pill • Zero chunky borders • Tabular counts
// ==============================================================================

@Composable
private fun QueueFourModeSegmentedSwitch(
    activeTab: QueueConsoleTab,
    upNextCount: Int,
    familiarCount: Int,
    discoveryCount: Int,
    onSelectTab: (QueueConsoleTab) -> Unit,
    ct: QueueConsoleTokens,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val tabs = QueueConsoleTab.entries
    val selectedIndex = tabs.indexOf(activeTab).coerceIn(0, tabs.lastIndex)

    BoxWithConstraints(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(ct.chassisSurface)
            .border(0.75.dp, ct.hairline, RoundedCornerShape(12.dp))
            .padding(3.dp),
    ) {
        val slotWidth = maxWidth / tabs.size
        val indicatorOffset by animateDpAsState(
            targetValue = slotWidth * selectedIndex,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
            label = "segmented_pill_offset",
        )
        val useCompactLabels = maxWidth < 340.dp

        // Sliding tactile pill beneath labels
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(slotWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(9.dp))
                .background(ct.activePillBg)
                .border(
                    width = 0.5.dp,
                    color = if (ct.isDark) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(9.dp),
                ),
        )

        // 4 clickable hardware slots
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxSize(),
        ) {
            tabs.forEach { tab ->
                val isSelected = tab == activeTab
                val countText = when (tab) {
                    QueueConsoleTab.UP_NEXT -> upNextCount.takeIf { it > 0 }?.toString()
                    QueueConsoleTab.FAMILIAR -> familiarCount.takeIf { it > 0 }?.toString()
                    QueueConsoleTab.DISCOVERY -> discoveryCount.takeIf { it > 0 }?.toString()
                    QueueConsoleTab.PREVIEW -> null
                }
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) ct.activePillInk else ct.inkMuted,
                    animationSpec = tween(160),
                    label = "tab_ink_${tab.id}",
                )
                val badgeColor by animateColorAsState(
                    targetValue = if (isSelected) ct.activePillInk.copy(alpha = 0.65f) else ct.inkSubtle,
                    animationSpec = tween(160),
                    label = "tab_badge_${tab.id}",
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(9.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { onSelectTab(tab) }
                        .padding(horizontal = 4.dp),
                ) {
                    Text(
                        text = if (useCompactLabels) tab.compactLabel else tab.label,
                        color = textColor,
                        fontFamily = tokens.bodyFont,
                        fontSize = if (useCompactLabels) 10.5.sp else 11.2.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (countText != null && !useCompactLabels) {
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = countText,
                            color = badgeColor,
                            fontFamily = tokens.monoFont,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

// ==============================================================================
// SECTION 3: INTERACTIVE AUTOPLAY + AUTOMIX CONSOLE STRIP
// Real-time Crossfade Curve Mini-Canvas + Expandable Oscilloscope Inspector
// ==============================================================================

@Composable
private fun AutoPlayAndAutoMixConsoleStrip(
    activeTab: QueueConsoleTab,
    liveAutoplayMode: String,
    autoMixMode: AutoMixCurveMode,
    dspState: ProDspRackState,
    dualDeckState: DualDeckLiveState,
    isPlaying: Boolean,
    loadingVibe: Boolean,
    inspectorExpanded: Boolean,
    currentTrack: TrackEntity?,
    nextTrack: TrackEntity?,
    onSwitchAutoDjMode: (String) -> Unit,
    onRefreshVibe: () -> Unit,
    onSelectAutoMixMode: (AutoMixCurveMode) -> Unit,
    onToggleInspector: () -> Unit,
    ct: QueueConsoleTokens,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val effectiveDjMode = when (activeTab) {
        QueueConsoleTab.FAMILIAR -> "FAMILIAR"
        QueueConsoleTab.DISCOVERY -> "DISCOVERY"
        else -> liveAutoplayMode
    }

    val spinInf = rememberInfiniteTransition(label = "vibe_refresh_spin")
    val refreshAngle by spinInf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "refresh_spin_deg",
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ct.chassisSurface)
            .border(0.75.dp, ct.hairline, RoundedCornerShape(14.dp)),
    ) {
        // Row A: AutoPlay / Auto-DJ Router
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ct.chassisElevated)
                    .border(0.6.dp, ct.hairline, RoundedCornerShape(8.dp)),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AllInclusive,
                    contentDescription = null,
                    tint = ct.ink,
                    modifier = Modifier.size(16.dp),
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(1.dp),
                modifier = Modifier.weight(1f),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "AutoPlay",
                        color = ct.ink,
                        fontFamily = tokens.displayFont,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (effectiveDjMode == "DISCOVERY") "DISCOVERY" else "FAMILIAR",
                        color = ct.inkSubtle,
                        fontFamily = tokens.monoFont,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = when (effectiveDjMode) {
                        "DISCOVERY" -> "Fresh unheard artists & deep-cut transitions"
                        else -> "Familiar favorites & known catalog first"
                    },
                    color = ct.inkMuted,
                    fontFamily = tokens.bodyFont,
                    fontSize = 11.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Familiar / Discovery hardware toggle pill
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(ct.chassisElevated)
                    .border(0.65.dp, ct.hairline, CircleShape)
                    .padding(2.dp),
            ) {
                listOf("FAMILIAR" to "Familiar", "DISCOVERY" to "Discovery").forEach { (key, label) ->
                    val active = effectiveDjMode == key
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (active) ct.activePillBg else Color.Transparent)
                            .clickable { onSwitchAutoDjMode(key) }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = label,
                            color = if (active) ct.activePillInk else ct.inkMuted,
                            fontFamily = tokens.bodyFont,
                            fontSize = 10.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Refresh Auto-DJ Feed icon button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(ct.chassisElevated)
                    .border(0.65.dp, ct.hairline, CircleShape)
                    .clickable(enabled = !loadingVibe, onClick = onRefreshVibe),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Refresh AutoPlay recommendations",
                    tint = ct.ink,
                    modifier = Modifier
                        .size(15.dp)
                        .graphicsLayer {
                            rotationZ = if (loadingVibe) refreshAngle else 0f
                        },
                )
            }
        }

        // Hairline milled groove separating AutoPlay & AutoMix rows
        HorizontalDivider(
            color = ct.dividerColor,
            thickness = 0.65.dp,
            modifier = Modifier.padding(horizontal = 12.dp),
        )

        // Row B: AutoMix Curve Selector + Live Visual Crossfade Curve Mini-Canvas
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(1.dp),
                modifier = Modifier.widthIn(min = 52.dp),
            ) {
                Text(
                    text = "AutoMix",
                    color = ct.ink,
                    fontFamily = tokens.bodyFont,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = autoMixMode.telemetryCode,
                    color = ct.inkSubtle,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // 3-way hardware curve selector (Off | Smooth | Beat Match)
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f),
            ) {
                AutoMixCurveMode.entries.forEach { mode ->
                    val selected = autoMixMode == mode
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(if (mode == AutoMixCurveMode.BEAT_MATCH) 1.32f else 0.92f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) ct.activePillBg else ct.chassisElevated)
                            .border(
                                width = 0.65.dp,
                                color = if (selected) Color.Transparent else ct.hairline,
                                shape = RoundedCornerShape(8.dp),
                            )
                            .clickable { onSelectAutoMixMode(mode) }
                            .padding(horizontal = 5.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = mode.label,
                            color = if (selected) ct.activePillInk else ct.inkMuted,
                            fontFamily = tokens.bodyFont,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Live Recessed Oscilloscope Crossfade Curve Mini-Canvas (tap to expand inspector)
            Box(
                modifier = Modifier
                    .width(86.dp)
                    .height(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ct.recessedWell)
                    .border(
                        width = 0.8.dp,
                        color = if (inspectorExpanded) ct.accent.copy(alpha = 0.72f) else ct.hairlineStrong,
                        shape = RoundedCornerShape(8.dp),
                    )
                    .clickable(onClick = onToggleInspector),
            ) {
                AutoMixCrossfadeCurveCanvas(
                    mode = autoMixMode,
                    crossfadePosition = dualDeckState.crossfade,
                    isPlaying = isPlaying,
                    deckAColor = ct.deckACurveColor,
                    deckBColor = ct.deckBCurveColor,
                    overlapFill = ct.overlapFillColor,
                    modifier = Modifier.fillMaxSize(),
                )
                Icon(
                    imageVector = if (inspectorExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = "Inspect crossfade curve",
                    tint = Color.White.copy(alpha = 0.56f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
                        .size(11.dp),
                )
            }
        }

        // Expandable AutoMix Oscilloscope & Scrubber Drawer
        AnimatedVisibility(
            visible = inspectorExpanded,
            enter = fadeIn(tween(180)) + expandVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            ),
            exit = fadeOut(tween(130)) + shrinkVertically(tween(160)),
        ) {
            AutoMixCurveInspectorDrawer(
                mode = autoMixMode,
                dspState = dspState,
                dualDeckState = dualDeckState,
                isPlaying = isPlaying,
                currentTrack = currentTrack,
                nextTrack = nextTrack,
                ct = ct,
            )
        }
    }
}

/**
 * Recessed mini-oscilloscope Canvas plotting real mathematical crossfade curves:
 * - OFF: razor-clean 0ms gapless splice step
 * - SMOOTH: equal-power logarithmic fade (`sqrt(1-t)` / `sqrt(t)`) with translucent overlap region
 * - BEAT_MATCH: cubic Hermite S-curve with beat-grid vertical tick marks & animated sweep cursor
 */
@Composable
private fun AutoMixCrossfadeCurveCanvas(
    mode: AutoMixCurveMode,
    crossfadePosition: Float,
    isPlaying: Boolean,
    deckAColor: Color,
    deckBColor: Color,
    overlapFill: Color,
    modifier: Modifier = Modifier,
) {
    // Smoothly morph curve parameters when switching modes
    val morphSmooth by animateFloatAsState(
        targetValue = when (mode) {
            AutoMixCurveMode.OFF -> 0f
            AutoMixCurveMode.SMOOTH -> 1f
            AutoMixCurveMode.BEAT_MATCH -> 2f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "curve_morph_state",
    )

    val sweepInf = rememberInfiniteTransition(label = "crossfade_sweep")
    val liveSweep by sweepInf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "crossfade_playhead",
    )

    Canvas(modifier = modifier.padding(horizontal = 5.dp, vertical = 4.dp)) {
        val w = size.width
        val h = size.height
        if (w <= 2f || h <= 2f) return@Canvas

        // Calibration hairline grid
        val gridColor = Color.White.copy(alpha = 0.09f)
        drawLine(gridColor, Offset(0f, h * 0.5f), Offset(w, h * 0.5f), strokeWidth = 0.7f)
        drawLine(gridColor, Offset(w * 0.5f, 0f), Offset(w * 0.5f, h), strokeWidth = 0.7f)

        // Beat-grid micro ticks when Beat Match is active
        if (morphSmooth > 1.25f) {
            val beatAlpha = ((morphSmooth - 1.25f) / 0.75f).coerceIn(0f, 1f) * 0.24f
            val tickColor = deckBColor.copy(alpha = beatAlpha)
            for (b in 1..7) {
                val bx = w * (b / 8f)
                val tickH = if (b % 2 == 0) h * 0.26f else h * 0.14f
                drawLine(tickColor, Offset(bx, h - tickH), Offset(bx, h), strokeWidth = 0.9f)
            }
        }

        val steps = 36
        val pathA = Path()
        val pathB = Path()
        val overlapPath = Path()

        fun sampleBlended(t: Float): Pair<Float, Float> {
            val (offA, offB) = evaluateCrossfadeGains(AutoMixCurveMode.OFF, t)
            val (logA, logB) = evaluateCrossfadeGains(AutoMixCurveMode.SMOOTH, t)
            val (scA, scB) = evaluateCrossfadeGains(AutoMixCurveMode.BEAT_MATCH, t)
            return if (morphSmooth <= 1f) {
                val f = morphSmooth.coerceIn(0f, 1f)
                (offA + (logA - offA) * f) to (offB + (logB - offB) * f)
            } else {
                val f = (morphSmooth - 1f).coerceIn(0f, 1f)
                (logA + (scA - logA) * f) to (logB + (scB - logB) * f)
            }
        }

        overlapPath.moveTo(0f, h)
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = t * w
            val (gA, gB) = sampleBlended(t)
            val yA = h * (1f - gA * 0.86f) - h * 0.06f
            val yB = h * (1f - gB * 0.86f) - h * 0.06f
            val yOverlap = h * (1f - min(gA, gB) * 0.86f) - h * 0.06f

            if (i == 0) {
                pathA.moveTo(x, yA)
                pathB.moveTo(x, yB)
            } else {
                pathA.lineTo(x, yA)
                pathB.lineTo(x, yB)
            }
            overlapPath.lineTo(x, yOverlap)
        }
        overlapPath.lineTo(w, h)
        overlapPath.close()

        // Shaded overlap region between outgoing and incoming curves
        if (morphSmooth > 0.08f) {
            drawPath(
                path = overlapPath,
                color = overlapFill.copy(alpha = overlapFill.alpha * morphSmooth.coerceIn(0f, 1f)),
            )
        }

        // Deck A outgoing envelope
        drawPath(
            path = pathA,
            color = deckAColor.copy(alpha = 0.82f),
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        // Deck B incoming envelope
        drawPath(
            path = pathB,
            color = deckBColor.copy(alpha = 0.96f),
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        // Live sweep cursor or manual crossfader marker
        val markerT = if (isPlaying && mode != AutoMixCurveMode.OFF) liveSweep else crossfadePosition.coerceIn(0.05f, 0.95f)
        val mx = markerT * w
        drawLine(
            color = Color.White.copy(alpha = 0.55f),
            start = Offset(mx, 0f),
            end = Offset(mx, h),
            strokeWidth = 0.9.dp.toPx(),
        )
        val (mA, mB) = sampleBlended(markerT)
        drawCircle(
            color = deckBColor,
            radius = 2.1.dp.toPx(),
            center = Offset(mx, h * (1f - mB * 0.86f) - h * 0.06f),
        )
        drawCircle(
            color = deckAColor,
            radius = 1.8.dp.toPx(),
            center = Offset(mx, h * (1f - mA * 0.86f) - h * 0.06f),
        )
    }
}

@Composable
private fun AutoMixCurveInspectorDrawer(
    mode: AutoMixCurveMode,
    dspState: ProDspRackState,
    dualDeckState: DualDeckLiveState,
    isPlaying: Boolean,
    currentTrack: TrackEntity?,
    nextTrack: TrackEntity?,
    ct: QueueConsoleTokens,
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val bpmInfo = remember(currentTrack?.id, nextTrack?.id, currentTrack?.bpm, nextTrack?.bpm) {
        analyzeBpmCompatibility(currentTrack, nextTrack)
    }
    var localCrossfade by remember(dualDeckState.crossfade) { mutableFloatStateOf(dualDeckState.crossfade) }
    var lastDetentBucket by remember { mutableIntStateOf((dualDeckState.crossfade * 4f).roundToInt()) }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = 11.dp),
    ) {
        HorizontalDivider(color = ct.dividerColor, thickness = 0.65.dp)

        // Header telemetry line: mode hint + BPM lock badge
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = mode.detailHint,
                color = ct.inkMuted,
                fontFamily = tokens.bodyFont,
                fontSize = 11.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(ct.chassisElevated)
                    .border(0.6.dp, ct.hairline, RoundedCornerShape(6.dp))
                    .padding(horizontal = 7.dp, vertical = 2.5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(if (bpmInfo.isLocked) ct.confirmGreen else ct.inkMuted)
                )
                Text(
                    text = bpmInfo.verdict,
                    color = ct.ink,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Interactive Recessed Dual-Deck Crossfade Oscilloscope (draggable crossfade bias)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(ct.recessedWell)
                .border(0.8.dp, ct.hairlineStrong, RoundedCornerShape(10.dp))
                .pointerInput(mode) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val nextVal = (change.position.x / w).coerceIn(0f, 1f)
                        localCrossfade = nextVal
                        BounzeRealDualDeckMashupPlayer.setCrossfade(nextVal)
                        val bucket = (nextVal * 4f).roundToInt()
                        if (bucket != lastDetentBucket) {
                            lastDetentBucket = bucket
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                    }
                },
        ) {
            val (gainA, gainB) = evaluateCrossfadeGains(mode, localCrossfade)
            val deckAPct = (gainA * 100f).roundToInt()
            val deckBPct = (gainB * 100f).roundToInt()

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
            ) {
                val w = size.width
                val h = size.height
                if (w <= 4f || h <= 4f) return@Canvas

                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
                val gridLine = Color.White.copy(alpha = 0.10f)
                // Horizontal dB reference lines (0dB, -6dB, -inf)
                drawLine(gridLine, Offset(0f, 0f), Offset(w, 0f), strokeWidth = 0.7f)
                drawLine(gridLine, Offset(0f, h * 0.5f), Offset(w, h * 0.5f), strokeWidth = 0.7f, pathEffect = dashEffect)
                drawLine(gridLine, Offset(0f, h), Offset(w, h), strokeWidth = 0.7f)

                // Beat grid ruler along bottom
                val beats = 16
                for (b in 0..beats) {
                    val bx = w * (b.toFloat() / beats)
                    val major = b % 4 == 0
                    drawLine(
                        color = Color.White.copy(alpha = if (major) 0.22f else 0.09f),
                        start = Offset(bx, h - if (major) 10.dp.toPx() else 5.dp.toPx()),
                        end = Offset(bx, h),
                        strokeWidth = if (major) 1.2f else 0.8f,
                    )
                }

                // Plot Deck A, Deck B, and overlap shaded polygon
                val samples = 64
                val pA = Path()
                val pB = Path()
                val pOverlap = Path()
                pOverlap.moveTo(0f, h)
                for (i in 0..samples) {
                    val t = i.toFloat() / samples
                    val x = t * w
                    val (gA, gB) = evaluateCrossfadeGains(mode, t)
                    val yA = h * (1f - gA * 0.90f)
                    val yB = h * (1f - gB * 0.90f)
                    val yMin = h * (1f - min(gA, gB) * 0.90f)
                    if (i == 0) {
                        pA.moveTo(x, yA)
                        pB.moveTo(x, yB)
                    } else {
                        pA.lineTo(x, yA)
                        pB.lineTo(x, yB)
                    }
                    pOverlap.lineTo(x, yMin)
                }
                pOverlap.lineTo(w, h)
                pOverlap.close()

                if (mode != AutoMixCurveMode.OFF) {
                    drawPath(
                        path = pOverlap,
                        brush = Brush.verticalGradient(
                            colors = listOf(ct.overlapFillColor.copy(alpha = 0.34f), Color.Transparent),
                        ),
                    )
                }

                drawPath(
                    path = pA,
                    color = ct.deckACurveColor.copy(alpha = 0.88f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                drawPath(
                    path = pB,
                    color = ct.deckBCurveColor,
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )

                // Interactive draggable crossfader cursor
                val cx = localCrossfade.coerceIn(0f, 1f) * w
                drawLine(
                    color = Color.White.copy(alpha = 0.82f),
                    start = Offset(cx, 0f),
                    end = Offset(cx, h),
                    strokeWidth = 1.3.dp.toPx(),
                )
                val (cA, cB) = evaluateCrossfadeGains(mode, localCrossfade)
                drawCircle(
                    color = ct.deckACurveColor,
                    radius = 3.5.dp.toPx(),
                    center = Offset(cx, h * (1f - cA * 0.90f)),
                )
                drawCircle(
                    color = ct.deckBCurveColor,
                    radius = 4.dp.toPx(),
                    center = Offset(cx, h * (1f - cB * 0.90f)),
                )
            }

            // Corner silkscreen telemetry overlays
            Text(
                text = "A ${deckAPct}%",
                color = ct.deckACurveColor.copy(alpha = 0.86f),
                fontFamily = tokens.monoFont,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
            )
            Text(
                text = "DRAG BIAS • ${if (isPlaying) "LIVE" else "CUE"}",
                color = Color.White.copy(alpha = 0.44f),
                fontFamily = tokens.monoFont,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 5.dp),
            )
            Text(
                text = "B ${deckBPct}%",
                color = ct.deckBCurveColor,
                fontFamily = tokens.monoFont,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
            )
        }

        // Bottom hardware micro-switches wired directly to BounzeAudiophileEngine
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            HardwareMicroToggleChip(
                label = "Gapless",
                active = dspState.gaplessPlayback,
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    BounzeAudiophileEngine.updateDspState { it.copy(gaplessPlayback = !it.gaplessPlayback) }
                },
                ct = ct,
                modifier = Modifier.weight(1f),
            )
            HardwareMicroToggleChip(
                label = "Trim Silence",
                active = dspState.silenceTrimming,
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    BounzeAudiophileEngine.updateDspState { it.copy(silenceTrimming = !it.silenceTrimming) }
                },
                ct = ct,
                modifier = Modifier.weight(1f),
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(ct.chassisElevated)
                    .border(0.6.dp, ct.hairline, RoundedCornerShape(8.dp))
                    .padding(horizontal = 9.dp, vertical = 5.dp),
            ) {
                Text(
                    text = "${bpmInfo.bpmA}→${bpmInfo.bpmB} BPM",
                    color = ct.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun HardwareMicroToggleChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    ct: QueueConsoleTokens,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) ct.activePillBg else ct.chassisElevated)
            .border(
                width = 0.6.dp,
                color = if (active) Color.Transparent else ct.hairline,
                shape = RoundedCornerShape(8.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(if (active) ct.accent else ct.inkSubtle)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            color = if (active) ct.activePillInk else ct.inkMuted,
            fontFamily = tokens.bodyFont,
            fontSize = 10.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ==============================================================================
// SECTION 4: UP NEXT FLAGSHIP TRACKLIST
// Current Track Hero Card • Borderless Tactile Swipe Rows • Jump-to-Playing Capsule
// ==============================================================================

@Composable
private fun UpNextFlagshipTracklist(
    telemetry: QueueTelemetrySnapshot,
    filteredUpNext: List<TrackEntity>,
    isFilterActive: Boolean,
    playback: PlaybackUiState,
    listState: LazyListState,
    currentHeroKey: String,
    showHistorySection: Boolean,
    onToggleHistorySection: () -> Unit,
    recentlyQueuedIds: Map<String, Long>,
    onSelectTrack: (TrackEntity) -> Unit,
    onSwipePlayNext: (TrackEntity) -> Unit,
    onOpenQueueManage: () -> Unit,
    onClearFilter: () -> Unit,
    ct: QueueConsoleTokens,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current

    if (telemetry.allTracks.isEmpty()) {
        QueueEmptyHardwareState(
            icon = Icons.Rounded.QueueMusic,
            title = "Queue is clear",
            subtitle = "Select any track or tap Familiar / Discovery above to spin up a continuous mix.",
            actionLabel = "Manage Queue",
            onAction = onOpenQueueManage,
            ct = ct,
            modifier = modifier,
        )
        return
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 74.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .queueFadingEdges(topFade = 8.dp, bottomFade = 28.dp)
            .brutalElasticOverscroll(),
    ) {
        // Collapsible Previously Played History Drawer
        if (telemetry.historyTracks.isNotEmpty()) {
            item(key = "queue_history_toggle") {
                CollapsibleHistoryToggleRow(
                    historyCount = telemetry.historyTracks.size,
                    expanded = showHistorySection,
                    onClick = onToggleHistorySection,
                    ct = ct,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            if (showHistorySection) {
                itemsIndexed(
                    items = telemetry.historyTracks,
                    key = { idx, item -> "hist_${idx}_${item.id}" },
                ) { idx, histTrack ->
                    HistoryQueueTrackRow(
                        track = histTrack,
                        onClick = { onSelectTrack(histTrack) },
                        showDivider = idx < telemetry.historyTracks.lastIndex,
                        ct = ct,
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }

        // Current Track Hero Card with Frosted Glow, Live 3-Bar Equalizer & Codec Hairline Chip
        telemetry.currentTrack?.let { current ->
            item(key = currentHeroKey) {
                CurrentPlayingHeroCard(
                    track = current,
                    playback = playback,
                    onTapHero = { onSelectTrack(current) },
                    onOpenQueueManage = onOpenQueueManage,
                    ct = ct,
                    modifier = Modifier.padding(top = 2.dp, bottom = 6.dp),
                )
            }
        }

        // Crisp "UP NEXT • X TRACKS" Section Divider
        item(key = "up_next_section_divider") {
            val upNextRuntime = remember(filteredUpNext) {
                formatQueueRuntimeCompact(filteredUpNext.sumOf { it.durationMs.coerceAtLeast(0L) })
            }
            QueueSectionDividerRow(
                label = if (isFilterActive) {
                    "MATCHING UP NEXT • ${filteredUpNext.size}"
                } else {
                    "UP NEXT • ${telemetry.upNextTracks.size} ${if (telemetry.upNextTracks.size == 1) "TRACK" else "TRACKS"}"
                },
                trailingReadout = upNextRuntime,
                actionLabel = if (isFilterActive) "Reset" else "Reorder",
                onAction = if (isFilterActive) onClearFilter else onOpenQueueManage,
                ct = ct,
                modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
            )
        }

        if (filteredUpNext.isEmpty()) {
            item(key = "up_next_empty_state") {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 26.dp, horizontal = 12.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ct.chassisSurface)
                        .border(0.7.dp, ct.hairline, RoundedCornerShape(14.dp))
                        .padding(horizontal = 18.dp, vertical = 20.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = if (isFilterActive) "No matching tracks in Up Next" else "End of manual queue",
                            color = ct.ink,
                            fontFamily = tokens.displayFont,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (isFilterActive) {
                                "Clear the active filter to view all ${telemetry.upNextTracks.size} queued tracks."
                            } else {
                                "AutoPlay will seamlessly transition into your selected Familiar or Discovery feed."
                            },
                            color = ct.inkMuted,
                            fontFamily = tokens.bodyFont,
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (isFilterActive) {
                            Spacer(Modifier.height(4.dp))
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(ct.activePillBg)
                                    .clickable(onClick = onClearFilter)
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = "Clear Filter",
                                    color = ct.activePillInk,
                                    fontFamily = tokens.bodyFont,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        } else {
            itemsIndexed(
                items = filteredUpNext,
                key = { idx, item -> "upnext_${idx}_${item.id}" },
            ) { idx, qTrack ->
                val isMarkedQueued = recentlyQueuedIds.containsKey(qTrack.id)
                SwipeableUpNextTrackRow(
                    track = qTrack,
                    positionNumber = idx + 1,
                    isFirstUpNext = idx == 0 && !isFilterActive,
                    wasQueuedFeedback = isMarkedQueued,
                    showDivider = idx < filteredUpNext.lastIndex,
                    onJumpToTrack = { onSelectTrack(qTrack) },
                    onSwipePlayNext = { onSwipePlayNext(qTrack) },
                    onOpenQueueManage = onOpenQueueManage,
                    ct = ct,
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

@Composable
private fun CollapsibleHistoryToggleRow(
    historyCount: Int,
    expanded: Boolean,
    onClick: () -> Unit,
    ct: QueueConsoleTokens,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ct.chassisSurface.copy(alpha = 0.65f))
            .border(0.65.dp, ct.hairline, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.History,
            contentDescription = null,
            tint = ct.inkMuted,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = "PREVIOUSLY PLAYED",
            color = ct.inkMuted,
            fontFamily = tokens.monoFont,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.7.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "$historyCount",
            color = ct.inkSubtle,
            fontFamily = tokens.monoFont,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(
            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = if (expanded) "Collapse history" else "Expand history",
            tint = ct.inkMuted,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun HistoryQueueTrackRow(
    track: TrackEntity,
    onClick: () -> Unit,
    showDivider: Boolean,
    ct: QueueConsoleTokens,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val normalizedArtist = remember(track.artist) { normalizeArtistLabel(track.artist) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 6.dp, vertical = 6.dp)
                .alpha(0.62f),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(0.6.dp, ct.hairline, RoundedCornerShape(8.dp)),
            ) {
                GenerativeAlbumCover(
                    track = track,
                    size = 42.dp,
                    cornerRadius = 8.dp,
                    showBorder = false,
                )
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(1.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = track.title,
                    color = ct.ink,
                    fontFamily = tokens.bodyFont,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = normalizedArtist,
                    color = ct.inkMuted,
                    fontFamily = tokens.bodyFont,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = formatTrackDurationMmSs(track.durationMs),
                color = ct.inkSubtle,
                fontFamily = tokens.monoFont,
                fontSize = 10.5.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (showDivider) {
            HorizontalDivider(
                color = ct.dividerColor,
                thickness = 0.55.dp,
                modifier = Modifier.padding(start = 60.dp, end = 6.dp),
            )
        }
    }
}

/**
 * Current Track Hero Card:
 * Subtle frosted halo, 56dp cover with live 3-bar equalizer overlay, normalized artist,
 * codec/sample-rate hairline chip, and live bottom progress track with elapsed/remaining readout.
 */
@Composable
private fun CurrentPlayingHeroCard(
    track: TrackEntity,
    playback: PlaybackUiState,
    onTapHero: () -> Unit,
    onOpenQueueManage: () -> Unit,
    ct: QueueConsoleTokens,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val normalizedArtist = remember(track.artist) { normalizeArtistLabel(track.artist) }
    val codecChip = remember(track.codec, track.sampleRateHz, track.bitDepth) {
        formatCodecTelemetryChip(track)
    }
    val totalMs = max(track.durationMs, playback.durationMs).coerceAtLeast(1L)
    val progressFraction = (playback.positionMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
    val remainingMs = (totalMs - playback.positionMs).coerceAtLeast(0L)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ct.heroFill)
            .border(0.85.dp, ct.heroBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onTapHero),
    ) {
        // Subtle restrained ambient sheen at top-left edge (never loud neon)
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            ct.accent.copy(alpha = if (ct.isDark) 0.14f else 0.11f),
                            Color.Transparent,
                        ),
                        center = Offset(90f, 60f),
                        radius = 420f,
                    ),
                ),
        )

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 11.dp, end = 10.dp, top = 11.dp, bottom = 10.dp),
            ) {
                // 56dp Artwork + Live 3-Bar Equalizer Overlay
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(0.75.dp, ct.hairlineStrong, RoundedCornerShape(10.dp)),
                ) {
                    GenerativeAlbumCover(
                        track = track,
                        size = 56.dp,
                        cornerRadius = 10.dp,
                        showBorder = false,
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .matchParentSize()
                            .background(Color.Black.copy(alpha = 0.44f)),
                    ) {
                        LiveEqualizerBarsCanvas(
                            isPlaying = playback.isPlaying,
                            barColor = Color.White,
                            modifier = Modifier.size(width = 22.dp, height = 18.dp),
                        )
                    }
                }

                // Title, Normalized Artist, and Hairline Codec + BPM Telemetry Chips
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "NOW PLAYING",
                            color = ct.accent,
                            fontFamily = tokens.monoFont,
                            fontSize = 8.8.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (track.bpm in 55..215) {
                            Text(
                                text = "• ${track.bpm} BPM",
                                color = ct.inkSubtle,
                                fontFamily = tokens.monoFont,
                                fontSize = 8.8.sp,
                                fontWeight = FontWeight.SemiBold,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Text(
                        text = track.title,
                        color = ct.ink,
                        fontFamily = tokens.displayFont,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Text(
                        text = normalizedArtist,
                        color = ct.inkMuted,
                        fontFamily = tokens.bodyFont,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 2.dp),
                    ) {
                        // Codec / Sample-Rate Hairline Chip
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(ct.chassisSurface)
                                .border(0.6.dp, ct.hairline, RoundedCornerShape(5.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = codecChip,
                                color = ct.ink,
                                fontFamily = tokens.monoFont,
                                fontSize = 8.8.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.4.sp,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Text(
                            text = "-${formatTrackDurationMmSs(remainingMs)}",
                            color = ct.inkSubtle,
                            fontFamily = tokens.monoFont,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Medium,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Queue Manage / Order Quick Icon
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(ct.chassisSurface)
                        .border(0.65.dp, ct.hairline, CircleShape)
                        .clickable(onClick = onOpenQueueManage),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QueueMusic,
                        contentDescription = "Manage queue order",
                        tint = ct.ink,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            // Hairline Live Progress Track along Hero Bottom Edge
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(ct.dividerColor),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction)
                        .fillMaxHeight()
                        .background(ct.accent),
                )
            }
        }
    }
}

/**
 * Crisp 3-bar Canvas-rendered equalizer overlay for artwork thumbnails.
 * Runs smooth asynchronous harmonic oscillation when playing, settles cleanly when paused.
 */
@Composable
private fun LiveEqualizerBarsCanvas(
    isPlaying: Boolean,
    barColor: Color,
    modifier: Modifier = Modifier,
) {
    val inf = rememberInfiniteTransition(label = "eq_three_bars")
    val b1 by inf.animateFloat(
        initialValue = 0.24f,
        targetValue = 0.96f,
        animationSpec = infiniteRepeatable(
            animation = tween(390, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "eq_b1",
    )
    val b2 by inf.animateFloat(
        initialValue = 0.92f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(310, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "eq_b2",
    )
    val b3 by inf.animateFloat(
        initialValue = 0.36f,
        targetValue = 0.88f,
        animationSpec = infiniteRepeatable(
            animation = tween(470, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "eq_b3",
    )

    val h1 by animateFloatAsState(
        targetValue = if (isPlaying) b1 else 0.34f,
        animationSpec = tween(140),
        label = "eq_settle_1",
    )
    val h2 by animateFloatAsState(
        targetValue = if (isPlaying) b2 else 0.56f,
        animationSpec = tween(140),
        label = "eq_settle_2",
    )
    val h3 by animateFloatAsState(
        targetValue = if (isPlaying) b3 else 0.38f,
        animationSpec = tween(140),
        label = "eq_settle_3",
    )

    Canvas(modifier = modifier) {
        val barWidth = (size.width * 0.21f).coerceAtLeast(2.2.dp.toPx())
        val gap = (size.width - barWidth * 3f) / 2f
        val radius = CornerRadius(barWidth * 0.5f, barWidth * 0.5f)
        val heights = floatArrayOf(h1, h2, h3)

        for (i in 0..2) {
            val bh = (size.height * heights[i]).coerceAtLeast(barWidth)
            val left = i * (barWidth + gap)
            val top = size.height - bh
            drawRoundRect(
                color = barColor,
                topLeft = Offset(left, top),
                size = Size(barWidth, bh),
                cornerRadius = radius,
            )
        }
    }
}

@Composable
private fun QueueSectionDividerRow(
    label: String,
    trailingReadout: String,
    actionLabel: String,
    onAction: () -> Unit,
    ct: QueueConsoleTokens,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
    ) {
        Text(
            text = label,
            color = ct.inkMuted,
            fontFamily = tokens.monoFont,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(0.65.dp)
                .background(ct.dividerColor),
        )
        Text(
            text = trailingReadout,
            color = ct.inkSubtle,
            fontFamily = tokens.monoFont,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Medium,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(ct.chassisSurface)
                .border(0.6.dp, ct.hairline, RoundedCornerShape(6.dp))
                .clickable(onClick = onAction)
                .padding(horizontal = 8.dp, vertical = 3.dp),
        ) {
            Text(
                text = actionLabel,
                color = ct.ink,
                fontFamily = tokens.bodyFont,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Clean borderless Up Next track row with:
 * - 48dp square rounded cover (`GenerativeAlbumCover`, hairline frame)
 * - Normalized artist via [BounzeArtistChannelNormalizer.normalizeArtistName]
 * - Tabular duration readout + quiet monochrome lossless/Hi-Res micro-tag
 * - Real tactile horizontal swipe gesture (Swipe Right = Jump Now, Swipe Left = Play Next)
 *   with haptic threshold tick and spring recoil
 * - Subtle inset hairline divider and crisp drag-reorder handle tapping into [onOpenQueueManage]
 */
@Composable
private fun SwipeableUpNextTrackRow(
    track: TrackEntity,
    positionNumber: Int,
    isFirstUpNext: Boolean,
    wasQueuedFeedback: Boolean,
    showDivider: Boolean,
    onJumpToTrack: () -> Unit,
    onSwipePlayNext: () -> Unit,
    onOpenQueueManage: () -> Unit,
    ct: QueueConsoleTokens,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val normalizedArtist = remember(track.artist) { normalizeArtistLabel(track.artist) }
    val fidelityTag = remember(track.codec, track.bitDepth, track.sampleRateHz) {
        formatTrackShortFidelityTag(track)
    }
    val durationLabel = remember(track.durationMs) { formatTrackDurationMmSs(track.durationMs) }

    val thresholdPx = with(density) { 68.dp.toPx() }
    val maxSwipePx = with(density) { 96.dp.toPx() }
    val offsetX = remember(track.id) { Animatable(0f) }
    var crossedThreshold by remember(track.id) { mutableStateOf(false) }

    val handleInteraction = remember { MutableInteractionSource() }
    val handlePressed by handleInteraction.collectIsPressedAsState()
    val handleScale by animateFloatAsState(
        targetValue = if (handlePressed) 1.18f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "drag_handle_scale",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp)),
        ) {
            // Tactile Swipe Reveal Underlay (Right = Jump Now, Left = Play Next)
            val currentOffset = offsetX.value
            if (abs(currentOffset) > 1.5f) {
                val swipingRight = currentOffset > 0f
                val progress = (abs(currentOffset) / thresholdPx).coerceIn(0f, 1f)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (swipingRight) Arrangement.Start else Arrangement.End,
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            if (swipingRight) {
                                ct.swipeJumpRail.copy(alpha = ct.swipeJumpRail.alpha * (0.4f + 0.6f * progress))
                            } else {
                                ct.swipeQueueRail.copy(alpha = ct.swipeQueueRail.alpha * (0.4f + 0.6f * progress))
                            }
                        )
                        .padding(horizontal = 16.dp),
                ) {
                    val iconScale = 0.84f + 0.24f * progress
                    if (swipingRight) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Jump now",
                            tint = ct.ink,
                            modifier = Modifier
                                .size(18.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                },
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (progress >= 1f) "RELEASE TO PLAY" else "JUMP NOW",
                            color = ct.ink,
                            fontFamily = tokens.monoFont,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else {
                        Text(
                            text = if (progress >= 1f) "RELEASE PLAY NEXT" else "PLAY NEXT",
                            color = ct.ink,
                            fontFamily = tokens.monoFont,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.PlaylistAdd,
                            contentDescription = "Play next",
                            tint = ct.ink,
                            modifier = Modifier
                                .size(18.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                },
                        )
                    }
                }
            }

            // Foreground Borderless Track Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (abs(offsetX.value) > 1.5f) {
                            if (ct.isDark) Color(0xFF17191F).copy(alpha = 0.94f)
                            else Color(0xFFF4F1EA).copy(alpha = 0.96f)
                        } else {
                            Color.Transparent
                        }
                    )
                    .pointerInput(track.id) {
                        detectHorizontalDragGestures(
                            onDragStart = { crossedThreshold = false },
                            onDragEnd = {
                                val finalX = offsetX.value
                                scope.launch {
                                    if (finalX >= thresholdPx) {
                                        onJumpToTrack()
                                    } else if (finalX <= -thresholdPx) {
                                        onSwipePlayNext()
                                    }
                                    offsetX.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium,
                                        ),
                                    )
                                }
                                crossedThreshold = false
                            },
                            onDragCancel = {
                                crossedThreshold = false
                                scope.launch {
                                    offsetX.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMedium,
                                        ),
                                    )
                                }
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                val target = (offsetX.value + dragAmount * 0.82f).coerceIn(-maxSwipePx, maxSwipePx)
                                val nowCrossed = abs(target) >= thresholdPx
                                if (nowCrossed && !crossedThreshold) {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                }
                                crossedThreshold = nowCrossed
                                scope.launch { offsetX.snapTo(target) }
                            },
                        )
                    }
                    .clickable(onClick = onJumpToTrack)
                    .padding(horizontal = 6.dp, vertical = 7.dp),
            ) {
                // 48dp Square Rounded Cover + Subtle "NEXT" indicator on index 1
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .border(0.65.dp, ct.hairline, RoundedCornerShape(9.dp)),
                ) {
                    GenerativeAlbumCover(
                        track = track,
                        size = 48.dp,
                        cornerRadius = 9.dp,
                        showBorder = false,
                    )
                    if (isFirstUpNext) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(3.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF101116).copy(alpha = 0.82f))
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = "NEXT",
                                color = Color(0xFFF4F1EA),
                                fontFamily = tokens.monoFont,
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Title + Normalized Artist + Quiet Fidelity Micro-Tag
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = track.title,
                            color = ct.ink,
                            fontFamily = tokens.displayFont,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (wasQueuedFeedback) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Queued next",
                                tint = ct.confirmGreen,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = String.format(Locale.US, "%02d", positionNumber),
                            color = ct.inkSubtle,
                            fontFamily = tokens.monoFont,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = normalizedArtist,
                            color = ct.inkMuted,
                            fontFamily = tokens.bodyFont,
                            fontSize = 12.2.sp,
                            fontWeight = FontWeight.Normal,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (fidelityTag != null) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(ct.chassisSurface)
                                    .border(0.55.dp, ct.hairline, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                            ) {
                                Text(
                                    text = fidelityTag,
                                    color = ct.inkMuted,
                                    fontFamily = tokens.monoFont,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.4.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Duration Readout
                Text(
                    text = durationLabel,
                    color = ct.inkSubtle,
                    fontFamily = tokens.monoFont,
                    fontSize = 10.8.sp,
                    fontWeight = FontWeight.Medium,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )

                // Crisp Drag-Reorder Handle tapping into onOpenQueueManage
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(
                            interactionSource = handleInteraction,
                            indication = null,
                            onClick = onOpenQueueManage,
                        ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DragHandle,
                        contentDescription = "Reorder queue",
                        tint = ct.inkMuted.copy(alpha = 0.78f),
                        modifier = Modifier
                            .size(19.dp)
                            .graphicsLayer {
                                scaleX = handleScale
                                scaleY = handleScale
                            },
                    )
                }
            }
        }

        // Subtle inset hairline divider aligned with text start
        if (showDivider) {
            HorizontalDivider(
                color = ct.dividerColor,
                thickness = 0.55.dp,
                modifier = Modifier.padding(start = 66.dp, end = 8.dp),
            )
        }
    }
}

/**
 * Floating "Jump to Playing" hardware capsule shown whenever the user scrolls away from Now Playing.
 */
@Composable
private fun JumpToPlayingFloatingCapsule(
    track: TrackEntity,
    isPlaying: Boolean,
    isAboveViewport: Boolean,
    onClick: () -> Unit,
    ct: QueueConsoleTokens,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .clip(CircleShape)
            .background(ct.activePillBg)
            .border(0.85.dp, ct.hairlineStrong, CircleShape)
            .clickable(onClick = onClick)
            .padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape),
        ) {
            GenerativeAlbumCover(
                track = track,
                size = 26.dp,
                cornerRadius = 13.dp,
                showBorder = false,
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .matchParentSize()
                    .background(Color.Black.copy(alpha = 0.42f)),
            ) {
                LiveEqualizerBarsCanvas(
                    isPlaying = isPlaying,
                    barColor = Color.White,
                    modifier = Modifier.size(width = 12.dp, height = 10.dp),
                )
            }
        }

        Text(
            text = "Jump to Playing",
            color = ct.activePillInk,
            fontFamily = tokens.bodyFont,
            fontSize = 11.8.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )

        Icon(
            imageVector = if (isAboveViewport) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
            contentDescription = null,
            tint = ct.activePillInk,
            modifier = Modifier.size(16.dp),
        )
    }
}

// ==============================================================================
// SECTION 5: FAMILIAR & DISCOVERY AUTO-DJ FEEDS
// Quiet Monochrome Reason Micro-Labels • Full-Mix Tap • 1-Tap "+" Spring Checkmark
// ==============================================================================

@Composable
private fun AutoDjVibeFeedList(
    mode: QueueConsoleTab,
    recs: List<SmartVibeTrackRecommendation>,
    loadingVibe: Boolean,
    seedTrack: TrackEntity?,
    recentlyQueuedIds: Map<String, Long>,
    onRefreshVibe: () -> Unit,
    onMarkQueued: (String) -> Unit,
    ct: QueueConsoleTokens,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    var selectedReasonFilter by remember(mode) { mutableStateOf("ALL") }

    // Extract distinct quiet reason tags for monochrome micro-filter bar
    val reasonTags = remember(recs) {
        val unique = recs.mapNotNull { rec ->
            rec.reasonTag.trim().uppercase(Locale.US).takeIf { it.isNotBlank() }
        }.distinct()
        if (unique.size >= 2) listOf("ALL") + unique.take(6) else emptyList()
    }

    // Reset filter if current tag no longer exists after refresh
    LaunchedEffect(reasonTags) {
        if (selectedReasonFilter != "ALL" && selectedReasonFilter !in reasonTags) {
            selectedReasonFilter = "ALL"
        }
    }

    val displayedRecs = remember(recs, selectedReasonFilter) {
        if (selectedReasonFilter == "ALL") {
            recs
        } else {
            recs.filter { it.reasonTag.trim().equals(selectedReasonFilter, ignoreCase = true) }
        }
    }

    val fullYtList = remember(displayedRecs) { displayedRecs.map { it.item } }

    if (loadingVibe && recs.isEmpty()) {
        AutoDjLoadingSkeletonList(
            mode = mode,
            seedTrack = seedTrack,
            ct = ct,
            modifier = modifier,
        )
        return
    }

    if (recs.isEmpty()) {
        QueueEmptyHardwareState(
            icon = if (mode == QueueConsoleTab.FAMILIAR) Icons.Rounded.Equalizer else Icons.Rounded.AutoAwesome,
            title = if (mode == QueueConsoleTab.FAMILIAR) {
                "Building your Familiar mix"
            } else {
                "Ready for fresh Discovery"
            },
            subtitle = if (mode == QueueConsoleTab.FAMILIAR) {
                "Play a few more tracks or refresh to surface favorites, known artists, and matching eras."
            } else {
                "Tap Refresh to pull unheard tracks and adjacent artists calibrated to what is playing."
            },
            actionLabel = "Refresh Picks",
            onAction = onRefreshVibe,
            ct = ct,
            modifier = modifier,
        )
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .queueFadingEdges(topFade = 8.dp, bottomFade = 24.dp)
            .brutalElasticOverscroll(),
    ) {
        // Feed Header Strip with "Play Mix" + Seed Context
        item(key = "autodj_header_${mode.id}") {
            AutoDjFeedHeaderBar(
                mode = mode,
                trackCount = displayedRecs.size,
                seedTrack = seedTrack,
                loadingVibe = loadingVibe,
                onPlayFullMix = {
                    val first = fullYtList.firstOrNull() ?: return@AutoDjFeedHeaderBar
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    val bridgePlay = BounzeSmartQueueBridge.onPlayVibeQueue
                        ?: BounzeSmartQueueBridge.onPlayTrackWithQueue
                    bridgePlay?.invoke(first, fullYtList)
                },
                onRefresh = onRefreshVibe,
                ct = ct,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }

        // Optional Quiet Monochrome Reason Filter Strip
        if (reasonTags.isNotEmpty()) {
            item(key = "autodj_reason_filters_${mode.id}") {
                AutoDjReasonFilterStrip(
                    tags = reasonTags,
                    selectedTag = selectedReasonFilter,
                    onSelectTag = { tag ->
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        selectedReasonFilter = tag
                    },
                    ct = ct,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
        }

        // Recommendation Track Rows
        itemsIndexed(
            items = displayedRecs,
            key = { idx, rec -> "vibe_${mode.id}_${idx}_${rec.item.videoId}_${rec.item.title}" },
        ) { idx, rec ->
            val itemKey = rec.item.videoId.ifBlank { "${rec.item.title}_${rec.item.artist}" }
            val isQueued = recentlyQueuedIds.containsKey(itemKey)
            AutoDjRecommendationRow(
                rec = rec,
                rankIndex = idx + 1,
                isQueued = isQueued,
                showDivider = idx < displayedRecs.lastIndex,
                onPlayFromHere = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    val bridgePlay = BounzeSmartQueueBridge.onPlayVibeQueue
                        ?: BounzeSmartQueueBridge.onPlayTrackWithQueue
                    bridgePlay?.invoke(rec.item, fullYtList)
                },
                onEnqueuePlayNext = {
                    BounzeSmartQueueBridge.onEnqueueVibeTrack?.invoke(rec.item, true)
                    onMarkQueued(itemKey)
                },
                ct = ct,
                modifier = Modifier.animateItem(),
            )
        }
    }
}

@Composable
private fun AutoDjFeedHeaderBar(
    mode: QueueConsoleTab,
    trackCount: Int,
    seedTrack: TrackEntity?,
    loadingVibe: Boolean,
    onPlayFullMix: () -> Unit,
    onRefresh: () -> Unit,
    ct: QueueConsoleTokens,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val seedArtist = remember(seedTrack?.artist) {
        seedTrack?.artist?.let { normalizeArtistLabel(it) }.orEmpty()
    }
    val subtitle = when {
        seedTrack != null && seedArtist.isNotBlank() -> "Seeded from ${seedTrack.title} • $seedArtist"
        mode == QueueConsoleTab.FAMILIAR -> "Known artists, recurring eras & saved favorites"
        else -> "Adjacent sonic signatures & unheard catalog picks"
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ct.chassisSurface)
            .border(0.7.dp, ct.hairline, RoundedCornerShape(12.dp))
            .padding(horizontal = 11.dp, vertical = 9.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.weight(1f),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = if (mode == QueueConsoleTab.FAMILIAR) "FAMILIAR MIX" else "DISCOVERY MIX",
                    color = ct.ink,
                    fontFamily = tokens.monoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "• $trackCount PICKS",
                    color = ct.inkSubtle,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = subtitle,
                color = ct.inkMuted,
                fontFamily = tokens.bodyFont,
                fontSize = 11.5.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Instant "Play Mix" tactile capsule
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .clip(CircleShape)
                .background(ct.activePillBg)
                .clickable(onClick = onPlayFullMix)
                .padding(horizontal = 11.dp, vertical = 6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Play full mix",
                tint = ct.activePillInk,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = "Play Mix",
                color = ct.activePillInk,
                fontFamily = tokens.bodyFont,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (loadingVibe) {
            CircularProgressIndicator(
                color = ct.ink,
                strokeWidth = 1.8.dp,
                modifier = Modifier.size(16.dp),
            )
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(ct.chassisElevated)
                    .border(0.6.dp, ct.hairline, CircleShape)
                    .clickable(onClick = onRefresh),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Refresh mix",
                    tint = ct.inkMuted,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
private fun AutoDjReasonFilterStrip(
    tags: List<String>,
    selectedTag: String,
    onSelectTag: (String) -> Unit,
    ct: QueueConsoleTokens,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        items(tags, key = { "reason_chip_$it" }) { tag ->
            val selected = tag == selectedTag
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (selected) ct.activePillBg else ct.chassisSurface)
                    .border(
                        width = 0.6.dp,
                        color = if (selected) Color.Transparent else ct.hairline,
                        shape = RoundedCornerShape(7.dp),
                    )
                    .clickable { onSelectTag(tag) }
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
                Text(
                    text = tag,
                    color = if (selected) ct.activePillInk else ct.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    letterSpacing = 0.5.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Tactile Auto-DJ Recommendation Row:
 * - Quiet monochrome reason micro-label (`SAME ERA`, `FAVORITE ARTIST`, `FRESH DISCOVERY`)
 * - Tap row to play full mix starting from this track (`BounzeSmartQueueBridge.onPlayVibeQueue`)
 * - 1-tap `+` Play Next button with spring checkmark transition (`BounzeSmartQueueBridge.onEnqueueVibeTrack`)
 * - Subtle right-swipe gesture to quick-enqueue Play Next
 */
@Composable
private fun AutoDjRecommendationRow(
    rec: SmartVibeTrackRecommendation,
    rankIndex: Int,
    isQueued: Boolean,
    showDivider: Boolean,
    onPlayFromHere: () -> Unit,
    onEnqueuePlayNext: () -> Unit,
    ct: QueueConsoleTokens,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val item = rec.item
    val normalizedArtist = remember(item.artist) { normalizeArtistLabel(item.artist) }
    val reasonClean = remember(rec.reasonTag, rec.bucket) {
        rec.reasonTag.trim().uppercase(Locale.US).ifBlank {
            if (rec.bucket.equals("DISCOVERY", ignoreCase = true)) "FRESH DISCOVERY" else "FAMILIAR PICK"
        }
    }
    val matchScore = remember(rec.similarityScore) { rec.similarityScore.coerceIn(50, 99) }
    val durationText = remember(item.durationSec) {
        if (item.durationSec > 0L) formatSecDurationMmSs(item.durationSec) else ""
    }

    val thresholdPx = with(density) { 64.dp.toPx() }
    val maxSwipePx = with(density) { 88.dp.toPx() }
    val offsetX = remember(item.videoId, rankIndex) { Animatable(0f) }
    var ticked by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp)),
        ) {
            if (offsetX.value > 1.5f) {
                val p = (offsetX.value / thresholdPx).coerceIn(0f, 1f)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start,
                    modifier = Modifier
                        .matchParentSize()
                        .background(ct.swipeQueueRail.copy(alpha = ct.swipeQueueRail.alpha * (0.4f + 0.6f * p)))
                        .padding(horizontal = 16.dp),
                ) {
                    Icon(
                        imageVector = if (p >= 1f) Icons.Rounded.Check else Icons.Rounded.PlaylistAdd,
                        contentDescription = "Play Next",
                        tint = ct.ink,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (p >= 1f) "RELEASE PLAY NEXT" else "PLAY NEXT",
                        color = ct.ink,
                        fontFamily = tokens.monoFont,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (offsetX.value > 1.5f) {
                            if (ct.isDark) Color(0xFF17191F).copy(alpha = 0.94f)
                            else Color(0xFFF4F1EA).copy(alpha = 0.96f)
                        } else {
                            Color.Transparent
                        }
                    )
                    .pointerInput(item.videoId, rankIndex) {
                        detectHorizontalDragGestures(
                            onDragStart = { ticked = false },
                            onDragEnd = {
                                val finalX = offsetX.value
                                scope.launch {
                                    if (finalX >= thresholdPx) {
                                        onEnqueuePlayNext()
                                    }
                                    offsetX.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium,
                                        ),
                                    )
                                }
                                ticked = false
                            },
                            onDragCancel = {
                                ticked = false
                                scope.launch { offsetX.animateTo(0f) }
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                if (offsetX.value == 0f && dragAmount < 0f) return@detectHorizontalDragGestures
                                change.consume()
                                val next = (offsetX.value + dragAmount * 0.82f).coerceIn(0f, maxSwipePx)
                                val nowCrossed = next >= thresholdPx
                                if (nowCrossed && !ticked) {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                }
                                ticked = nowCrossed
                                scope.launch { offsetX.snapTo(next) }
                            },
                        )
                    }
                    .clickable(onClick = onPlayFromHere)
                    .padding(horizontal = 6.dp, vertical = 7.dp),
            ) {
                // 48dp Square Rounded Thumbnail
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(ct.chassisSurface)
                        .border(0.65.dp, ct.hairline, RoundedCornerShape(9.dp)),
                ) {
                    if (item.thumbnailUrl.startsWith("http", ignoreCase = true)) {
                        AsyncImage(
                            model = item.thumbnailUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = ct.inkMuted,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                // Title, Normalized Artist, and Quiet Monochrome Reason Micro-Label
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = item.title,
                        color = ct.ink,
                        fontFamily = tokens.displayFont,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Text(
                        text = if (durationText.isNotBlank()) "$normalizedArtist • $durationText" else normalizedArtist,
                        color = ct.inkMuted,
                        fontFamily = tokens.bodyFont,
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )

                    // Quiet monochrome micro-label + subtle tabular affinity readout
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 1.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(ct.chassisSurface)
                                .border(0.55.dp, ct.hairline, RoundedCornerShape(4.dp))
                                .padding(horizontal = 5.dp, vertical = 1.5.dp),
                        ) {
                            Text(
                                text = reasonClean,
                                color = ct.inkMuted,
                                fontFamily = tokens.monoFont,
                                fontSize = 8.2.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.5.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = "${matchScore}%",
                            color = ct.inkSubtle,
                            fontFamily = tokens.monoFont,
                            fontSize = 8.8.sp,
                            fontWeight = FontWeight.Medium,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // 1-Tap "+" Play Next Button with Spring Checkmark Feedback
                PlayNextSpringActionButton(
                    isQueued = isQueued,
                    onClick = onEnqueuePlayNext,
                    ct = ct,
                )
            }
        }

        if (showDivider) {
            HorizontalDivider(
                color = ct.dividerColor,
                thickness = 0.55.dp,
                modifier = Modifier.padding(start = 66.dp, end = 8.dp),
            )
        }
    }
}

/**
 * Tactile 1-tap `+` Play Next button that springs into a crisp checkmark upon queueing.
 */
@Composable
private fun PlayNextSpringActionButton(
    isQueued: Boolean,
    onClick: () -> Unit,
    ct: QueueConsoleTokens,
) {
    val scaleAnim = remember { Animatable(1f) }
    LaunchedEffect(isQueued) {
        if (isQueued) {
            scaleAnim.snapTo(0.76f)
            scaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    val containerBg by animateColorAsState(
        targetValue = if (isQueued) ct.activePillBg else ct.chassisSurface,
        animationSpec = tween(180),
        label = "play_next_btn_bg",
    )
    val iconTint by animateColorAsState(
        targetValue = if (isQueued) ct.activePillInk else ct.ink,
        animationSpec = tween(180),
        label = "play_next_btn_ink",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(34.dp)
            .graphicsLayer {
                scaleX = scaleAnim.value
                scaleY = scaleAnim.value
            }
            .clip(CircleShape)
            .background(containerBg)
            .border(
                width = 0.7.dp,
                color = if (isQueued) Color.Transparent else ct.hairline,
                shape = CircleShape,
            )
            .clickable(onClick = onClick),
    ) {
        AnimatedContent(
            targetState = isQueued,
            transitionSpec = {
                (scaleIn(initialScale = 0.5f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(tween(120))) togetherWith
                    (scaleOut(targetScale = 0.6f) + fadeOut(tween(90)))
            },
            label = "play_next_check_icon",
        ) { queued ->
            Icon(
                imageVector = if (queued) Icons.Rounded.Check else Icons.Rounded.Add,
                contentDescription = if (queued) "Added to Play Next" else "Play Next",
                tint = iconTint,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

@Composable
private fun AutoDjLoadingSkeletonList(
    mode: QueueConsoleTab,
    seedTrack: TrackEntity?,
    ct: QueueConsoleTokens,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val pulseInf = rememberInfiniteTransition(label = "skeleton_pulse")
    val shimmerAlpha by pulseInf.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.68f,
        animationSpec = infiniteRepeatable(
            animation = tween(780, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "skeleton_alpha",
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(ct.chassisSurface)
                .border(0.65.dp, ct.hairline, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp),
        ) {
            CircularProgressIndicator(
                color = ct.ink,
                strokeWidth = 1.8.dp,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = if (mode == QueueConsoleTab.FAMILIAR) {
                    "Curating Familiar mix${seedTrack?.let { " around ${it.title}" }.orEmpty()}…"
                } else {
                    "Scanning fresh Discovery transitions…"
                },
                color = ct.inkMuted,
                fontFamily = tokens.bodyFont,
                fontSize = 12.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }

        repeat(6) { idx ->
            val phaseAlpha = (shimmerAlpha - idx * 0.04f).coerceIn(0.18f, 0.72f)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .alpha(phaseAlpha),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(ct.chassisElevated),
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.68f - (idx % 3) * 0.08f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(ct.chassisElevated),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.44f + (idx % 2) * 0.1f)
                            .height(9.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(ct.chassisSurface),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(ct.chassisSurface),
                )
            }
        }
    }
}

// ==============================================================================
// SECTION 6: MODE 4 — "PLAYING NEXT PREVIEW" DUAL-DECK TRANSITION CONSOLE
// Live Waveform Overlap Canvas • BPM / Key Compatibility • Upcoming Chain ETA
// ==============================================================================

@Composable
private fun PlayingNextPreviewDeck(
    telemetry: QueueTelemetrySnapshot,
    playback: PlaybackUiState,
    autoMixMode: AutoMixCurveMode,
    dualDeckState: DualDeckLiveState,
    dspState: ProDspRackState,
    familiarRecs: List<SmartVibeTrackRecommendation>,
    discoveryRecs: List<SmartVibeTrackRecommendation>,
    liveAutoplayMode: String,
    onSelectAutoMixMode: (AutoMixCurveMode) -> Unit,
    onSelectTrack: (TrackEntity) -> Unit,
    onOpenQueueManage: () -> Unit,
    ct: QueueConsoleTokens,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current

    val deckA = telemetry.currentTrack
    val deckB = telemetry.nextTrack
    val fallbackNextRec = remember(familiarRecs, discoveryRecs, liveAutoplayMode) {
        if (liveAutoplayMode == "DISCOVERY") {
            discoveryRecs.firstOrNull() ?: familiarRecs.firstOrNull()
        } else {
            familiarRecs.firstOrNull() ?: discoveryRecs.firstOrNull()
        }
    }

    val bpmInfo = remember(deckA?.id, deckB?.id, deckA?.bpm, deckB?.bpm) {
        analyzeBpmCompatibility(deckA, deckB)
    }

    val tailBarsA = remember(deckA?.id, deckA?.waveformPeaksJson) {
        resolveTrackEnvelopeBars(deckA, barCount = 32, fromTail = true)
    }
    val introBarsB = remember(deckB?.id, deckB?.waveformPeaksJson) {
        resolveTrackEnvelopeBars(deckB, barCount = 32, fromTail = false)
    }

    // Interactive transition scrubber inside Preview canvas
    var previewPosition by remember(deckA?.id, deckB?.id) { mutableFloatStateOf(0.5f) }
    var isSimulatingPreview by remember(deckA?.id, deckB?.id) { mutableStateOf(false) }

    LaunchedEffect(isSimulatingPreview) {
        if (!isSimulatingPreview) return@LaunchedEffect
        val start = if (previewPosition >= 0.96f) 0f else previewPosition
        previewPosition = start
        while (isSimulatingPreview) {
            delay(24L)
            previewPosition += 0.0085f
            if (previewPosition >= 1f) {
                previewPosition = 0f
                isSimulatingPreview = false
            }
        }
    }

    val currentRemainingMs = if (deckA != null) {
        (max(deckA.durationMs, playback.durationMs) - playback.positionMs).coerceAtLeast(0L)
    } else {
        0L
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .queueFadingEdges(topFade = 8.dp, bottomFade = 24.dp)
            .brutalElasticOverscroll(),
    ) {
        // Deck A (Outgoing / Now Playing) Card
        item(key = "preview_deck_a") {
            PreviewDeckHardwareCard(
                deckLabel = "DECK A • NOW PLAYING",
                track = deckA,
                fallbackRec = null,
                trailingEta = "ENDS IN ${formatTrackDurationMmSs(currentRemainingMs)}",
                isActivePlaying = playback.isPlaying,
                accentIndicator = ct.deckACurveColor,
                onClick = { deckA?.let(onSelectTrack) },
                ct = ct,
            )
        }

        // Harmonic Transition Bridge Canvas (Deck A Tail -> Crossfade Curve -> Deck B Intro)
        item(key = "preview_transition_bridge") {
            TransitionBridgeCard(
                autoMixMode = autoMixMode,
                bpmInfo = bpmInfo,
                tailBarsA = tailBarsA,
                introBarsB = introBarsB,
                previewPosition = previewPosition,
                isSimulating = isSimulatingPreview,
                gaplessEnabled = dspState.gaplessPlayback,
                crossfadeSetting = dualDeckState.crossfade,
                onPositionScrub = { pos ->
                    isSimulatingPreview = false
                    previewPosition = pos
                    BounzeRealDualDeckMashupPlayer.setCrossfade(pos)
                },
                onToggleSimulate = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    isSimulatingPreview = !isSimulatingPreview
                },
                onSelectAutoMixMode = onSelectAutoMixMode,
                ct = ct,
            )
        }

        // Deck B (Incoming / Playing Next) Card
        item(key = "preview_deck_b") {
            PreviewDeckHardwareCard(
                deckLabel = if (deckB != null) "DECK B • PLAYING NEXT" else "DECK B • AUTO-DJ HANDOFF",
                track = deckB,
                fallbackRec = if (deckB == null) fallbackNextRec else null,
                trailingEta = if (deckB != null) "QUEUED #01" else "AUTO-DJ",
                isActivePlaying = false,
                accentIndicator = ct.deckBCurveColor,
                onClick = {
                    if (deckB != null) {
                        onSelectTrack(deckB)
                    } else if (fallbackNextRec != null) {
                        val list = (if (liveAutoplayMode == "DISCOVERY") discoveryRecs else familiarRecs).map { it.item }
                        val bridgePlay = BounzeSmartQueueBridge.onPlayVibeQueue
                            ?: BounzeSmartQueueBridge.onPlayTrackWithQueue
                        bridgePlay?.invoke(fallbackNextRec.item, list)
                    }
                },
                ct = ct,
            )
        }

        // Upcoming Listening Timeline (Next 5 in chain with cumulative ETA offsets)
        val previewChain = telemetry.upNextTracks.take(5)
        if (previewChain.isNotEmpty()) {
            item(key = "preview_chain_header") {
                QueueSectionDividerRow(
                    label = "UPCOMING CHAIN • NEXT ${previewChain.size}",
                    trailingReadout = "TIMELINE",
                    actionLabel = "Edit",
                    onAction = onOpenQueueManage,
                    ct = ct,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            item(key = "preview_chain_card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ct.chassisSurface)
                        .border(0.75.dp, ct.hairline, RoundedCornerShape(14.dp))
                        .padding(vertical = 4.dp),
                ) {
                    var cumulativeEtaMs = currentRemainingMs
                    previewChain.forEachIndexed { idx, upcoming ->
                        val etaText = "IN ${formatQueueRuntimeCompact(cumulativeEtaMs)}"
                        cumulativeEtaMs += upcoming.durationMs.coerceAtLeast(0L)
                        val normalizedArtist = normalizeArtistLabel(upcoming.artist)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectTrack(upcoming) }
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = String.format(Locale.US, "%02d", idx + 1),
                                color = if (idx == 0) ct.accent else ct.inkSubtle,
                                fontFamily = tokens.monoFont,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )

                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .border(0.6.dp, ct.hairline, RoundedCornerShape(7.dp)),
                            ) {
                                GenerativeAlbumCover(
                                    track = upcoming,
                                    size = 36.dp,
                                    cornerRadius = 7.dp,
                                    showBorder = false,
                                )
                            }

                            Column(
                                verticalArrangement = Arrangement.spacedBy(1.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = upcoming.title,
                                    color = ct.ink,
                                    fontFamily = tokens.bodyFont,
                                    fontSize = 13.sp,
                                    fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = normalizedArtist,
                                    color = ct.inkMuted,
                                    fontFamily = tokens.bodyFont,
                                    fontSize = 11.2.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(ct.chassisElevated)
                                    .border(0.55.dp, ct.hairline, RoundedCornerShape(5.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.5.dp),
                            ) {
                                Text(
                                    text = etaText,
                                    color = ct.inkMuted,
                                    fontFamily = tokens.monoFont,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        if (idx < previewChain.lastIndex) {
                            HorizontalDivider(
                                color = ct.dividerColor,
                                thickness = 0.55.dp,
                                modifier = Modifier.padding(start = 58.dp, end = 11.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewDeckHardwareCard(
    deckLabel: String,
    track: TrackEntity?,
    fallbackRec: SmartVibeTrackRecommendation?,
    trailingEta: String,
    isActivePlaying: Boolean,
    accentIndicator: Color,
    onClick: () -> Unit,
    ct: QueueConsoleTokens,
) {
    val tokens = LocalOrngTokens.current
    val title = track?.title ?: fallbackRec?.item?.title ?: "No track queued"
    val artist = when {
        track != null -> normalizeArtistLabel(track.artist)
        fallbackRec != null -> normalizeArtistLabel(fallbackRec.item.artist)
        else -> "Queue or enable AutoPlay to continue"
    }
    val metaLine = when {
        track != null -> {
            val bpmPart = if (track.bpm in 55..215) "${track.bpm} BPM" else ""
            val keyPart = track.musicalKey.trim()
            val codecPart = formatCodecTelemetryChip(track)
            listOf(codecPart, bpmPart, keyPart).filter { it.isNotBlank() }.joinToString(" • ")
        }
        fallbackRec != null -> fallbackRec.reasonTag.uppercase(Locale.US).ifBlank { "AUTO-DJ PICK" }
        else -> "STANDBY"
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ct.chassisSurface)
            .border(0.75.dp, ct.hairline, RoundedCornerShape(14.dp))
            .clickable(enabled = track != null || fallbackRec != null, onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 10.dp),
    ) {
        // Artwork Slot
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(ct.chassisElevated)
                .border(0.7.dp, ct.hairlineStrong, RoundedCornerShape(9.dp)),
        ) {
            when {
                track != null -> {
                    GenerativeAlbumCover(
                        track = track,
                        size = 50.dp,
                        cornerRadius = 9.dp,
                        showBorder = false,
                    )
                    if (isActivePlaying) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .matchParentSize()
                                .background(Color.Black.copy(alpha = 0.42f)),
                        ) {
                            LiveEqualizerBarsCanvas(
                                isPlaying = true,
                                barColor = Color.White,
                                modifier = Modifier.size(width = 18.dp, height = 14.dp),
                            )
                        }
                    }
                }
                fallbackRec != null && fallbackRec.item.thumbnailUrl.startsWith("http", ignoreCase = true) -> {
                    AsyncImage(
                        model = fallbackRec.item.thumbnailUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                else -> {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = ct.inkMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.weight(1f),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accentIndicator),
                )
                Text(
                    text = deckLabel,
                    color = ct.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = trailingEta,
                    color = ct.inkSubtle,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Text(
                text = title,
                color = ct.ink,
                fontFamily = tokens.displayFont,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = artist,
                color = ct.inkMuted,
                fontFamily = tokens.bodyFont,
                fontSize = 12.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = metaLine,
                color = ct.inkSubtle,
                fontFamily = tokens.monoFont,
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.4.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TransitionBridgeCard(
    autoMixMode: AutoMixCurveMode,
    bpmInfo: BpmCompatibilityInfo,
    tailBarsA: FloatArray,
    introBarsB: FloatArray,
    previewPosition: Float,
    isSimulating: Boolean,
    gaplessEnabled: Boolean,
    crossfadeSetting: Float,
    onPositionScrub: (Float) -> Unit,
    onToggleSimulate: () -> Unit,
    onSelectAutoMixMode: (AutoMixCurveMode) -> Unit,
    ct: QueueConsoleTokens,
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    var lastBucket by remember { mutableIntStateOf((previewPosition * 6f).roundToInt()) }

    val (liveA, liveB) = evaluateCrossfadeGains(autoMixMode, previewPosition)

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ct.chassisSurface)
            .border(0.75.dp, ct.hairline, RoundedCornerShape(14.dp))
            .padding(11.dp),
    ) {
        // Top telemetry strip: BPM sync verdict + Key pair + Simulate button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = Icons.Rounded.SwapHoriz,
                contentDescription = null,
                tint = ct.ink,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "TRANSITION BRIDGE",
                color = ct.ink,
                fontFamily = tokens.monoFont,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(ct.chassisElevated)
                    .border(0.55.dp, ct.hairline, RoundedCornerShape(5.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "${bpmInfo.verdict} • ${bpmInfo.keyPairLabel}",
                    color = ct.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.weight(1f))

            // Preview Sweep Play/Pause button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isSimulating) ct.activePillBg else ct.chassisElevated)
                    .border(
                        width = 0.6.dp,
                        color = if (isSimulating) Color.Transparent else ct.hairline,
                        shape = CircleShape,
                    )
                    .clickable(onClick = onToggleSimulate)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Icon(
                    imageVector = if (isSimulating) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = "Preview transition",
                    tint = if (isSimulating) ct.activePillInk else ct.ink,
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = if (isSimulating) "STOP" else "SWEEP",
                    color = if (isSimulating) ct.activePillInk else ct.ink,
                    fontFamily = tokens.monoFont,
                    fontSize = 8.8.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Recessed Dual-Waveform + Crossfade Curve Interactive Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(ct.recessedWell)
                .border(0.85.dp, ct.hairlineStrong, RoundedCornerShape(10.dp))
                .pointerInput(autoMixMode) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val p = (change.position.x / w).coerceIn(0f, 1f)
                        onPositionScrub(p)
                        val bucket = (p * 6f).roundToInt()
                        if (bucket != lastBucket) {
                            lastBucket = bucket
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                    }
                },
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 12.dp),
            ) {
                val w = size.width
                val h = size.height
                if (w <= 4f || h <= 4f) return@Canvas

                val midY = h * 0.52f
                val halfAmp = h * 0.38f

                // Centerline & quadrant calibration hairlines
                drawLine(Color.White.copy(alpha = 0.12f), Offset(0f, midY), Offset(w, midY), strokeWidth = 0.8f)
                drawLine(Color.White.copy(alpha = 0.08f), Offset(w * 0.5f, 0f), Offset(w * 0.5f, h), strokeWidth = 0.8f)

                // Draw Deck A tail bars (upper half, weighted by Deck A outgoing curve)
                val barCount = tailBarsA.size.coerceAtLeast(1)
                val slotW = w / barCount
                val barW = (slotW * 0.56f).coerceAtLeast(1.6.dp.toPx())
                for (i in 0 until barCount) {
                    val t = i.toFloat() / (barCount - 1).coerceAtLeast(1)
                    val (gA, gB) = evaluateCrossfadeGains(autoMixMode, t)
                    val x = i * slotW + (slotW - barW) * 0.5f

                    val ampA = (tailBarsA[i] * (0.24f + 0.76f * gA) * halfAmp).coerceAtLeast(2f)
                    drawRoundRect(
                        color = ct.deckACurveColor.copy(alpha = 0.22f + 0.56f * gA),
                        topLeft = Offset(x, midY - ampA),
                        size = Size(barW, ampA),
                        cornerRadius = CornerRadius(barW * 0.4f, barW * 0.4f),
                    )

                    val ampB = (introBarsB[i.coerceIn(0, introBarsB.lastIndex)] * (0.24f + 0.76f * gB) * halfAmp).coerceAtLeast(2f)
                    drawRoundRect(
                        color = ct.deckBCurveColor.copy(alpha = 0.22f + 0.66f * gB),
                        topLeft = Offset(x, midY + 1.5f),
                        size = Size(barW, ampB),
                        cornerRadius = CornerRadius(barW * 0.4f, barW * 0.4f),
                    )
                }

                // Superimpose crisp mathematical Deck A & Deck B gain curves
                val steps = 64
                val pA = Path()
                val pB = Path()
                for (i in 0..steps) {
                    val t = i.toFloat() / steps
                    val x = t * w
                    val (gA, gB) = evaluateCrossfadeGains(autoMixMode, t)
                    val yA = h * (1f - gA * 0.88f) - h * 0.04f
                    val yB = h * (1f - gB * 0.88f) - h * 0.04f
                    if (i == 0) {
                        pA.moveTo(x, yA)
                        pB.moveTo(x, yB)
                    } else {
                        pA.lineTo(x, yA)
                        pB.lineTo(x, yB)
                    }
                }
                drawPath(
                    path = pA,
                    color = ct.deckACurveColor.copy(alpha = 0.90f),
                    style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round),
                )
                drawPath(
                    path = pB,
                    color = ct.deckBCurveColor,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                )

                // Playhead scrub needle
                val px = previewPosition.coerceIn(0f, 1f) * w
                drawLine(
                    color = Color.White.copy(alpha = 0.92f),
                    start = Offset(px, 0f),
                    end = Offset(px, h),
                    strokeWidth = 1.4.dp.toPx(),
                )
                drawCircle(
                    color = Color.White,
                    radius = 3.2.dp.toPx(),
                    center = Offset(px, midY),
                )
            }

            // Corner silkscreen telemetry
            Text(
                text = "OUT ${(liveA * 100f).roundToInt()}%",
                color = ct.deckACurveColor.copy(alpha = 0.88f),
                fontFamily = tokens.monoFont,
                fontSize = 8.8.sp,
                fontWeight = FontWeight.Bold,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
            Text(
                text = "IN ${(liveB * 100f).roundToInt()}%",
                color = ct.deckBCurveColor,
                fontFamily = tokens.monoFont,
                fontSize = 8.8.sp,
                fontWeight = FontWeight.Bold,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
            Text(
                text = if (gaplessEnabled) "GAPLESS LOCKED • BIAS ${(crossfadeSetting * 100f).roundToInt()}%" else "STANDARD SPLICE",
                color = Color.White.copy(alpha = 0.45f),
                fontFamily = tokens.monoFont,
                fontSize = 8.2.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 3.dp),
            )
        }

        // Bottom quick curve compare buttons inside Preview deck
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            AutoMixCurveMode.entries.forEach { mode ->
                val selected = autoMixMode == mode
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) ct.activePillBg else ct.chassisElevated)
                        .border(
                            width = 0.6.dp,
                            color = if (selected) Color.Transparent else ct.hairline,
                            shape = RoundedCornerShape(8.dp),
                        )
                        .clickable { onSelectAutoMixMode(mode) }
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "${mode.label} (${mode.telemetryCode})",
                        color = if (selected) ct.activePillInk else ct.inkMuted,
                        fontFamily = tokens.monoFont,
                        fontSize = 9.2.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

// ==============================================================================
// SECTION 7: SHARED EMPTY HARDWARE STATE
// ==============================================================================

@Composable
private fun QueueEmptyHardwareState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit,
    ct: QueueConsoleTokens,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ct.chassisSurface)
                .border(0.75.dp, ct.hairline, RoundedCornerShape(16.dp))
                .padding(horizontal = 20.dp, vertical = 24.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ct.chassisElevated)
                    .border(0.65.dp, ct.hairline, RoundedCornerShape(12.dp)),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = ct.ink,
                    modifier = Modifier.size(22.dp),
                )
            }
            Text(
                text = title,
                color = ct.ink,
                fontFamily = tokens.displayFont,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                color = ct.inkMuted,
                fontFamily = tokens.bodyFont,
                fontSize = 12.5.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(ct.activePillBg)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    text = actionLabel,
                    color = ct.activePillInk,
                    fontFamily = tokens.bodyFont,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
