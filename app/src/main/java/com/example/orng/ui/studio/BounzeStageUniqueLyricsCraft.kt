package com.example.orng.ui.studio

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalOrngTokens
import java.util.Locale
import kotlin.math.abs

// ==============================================================================
// 1. FRAME-STEERED ZERO-JITTER LYRIC SYNC CLOCK
// ==============================================================================

data class BounzeLyricClockSample(
    val positionMs: Long,
    val sampledAtMs: Double,
    val discontinuity: Long,
    val isPlaying: Boolean,
)

/**
 * High-precision frame-steered lyric playhead clock.
 *
 * Runs smoothly on every display frame (`withFrameNanos`) and is gently steered by
 * player position readings instead of snapping abruptly on periodic polling ticks:
 * - Timestamps readings at capture time so frame stalls never pull lyrics backward.
 * - Learns actual playback rate (0.25x..4.0x) across a rolling 4-second window.
 * - Rejects isolated stale/noisy readings while gliding smoothly over seeks (260ms).
 * - Never freezes or reverses during normal continuous playback.
 */
class BounzePrecisionLyricClock(startMs: Long) {
    var displayedMs: Double = startMs.toDouble()
        private set

    private var lastNowMs = Double.NaN
    private var lastReportMs = Long.MIN_VALUE
    private var lastSampledAtMs = Double.NaN
    private var heldAtMs = Double.NEGATIVE_INFINITY
    private var heldDiscontinuity: Long? = null
    private var lastDiscontinuity: Long? = null
    private var jumpPending = false

    private var anchorAtMs = Double.NaN
    private var anchorMs = 0.0
    private var rate = 1.0

    private val historyAt = DoubleArray(HISTORY_CAPACITY)
    private val historyMs = DoubleArray(HISTORY_CAPACITY)
    private var historySize = 0
    private var rateSettled = false

    private var suspectAtMs = Double.NaN
    private var suspectMs = 0L
    private var rejections = 0

    private var glideStartMs = Double.NaN
    private var glideOffsetMs = 0.0
    private var correctionGlide = false

    fun restart() {
        lastNowMs = Double.NaN
        jumpPending = false
        glideStartMs = Double.NaN
        clearSuspect()
    }

    fun hold(
        positionMs: Long,
        nowMs: Double,
        discontinuity: Long? = lastDiscontinuity,
        preserveDisplay: Boolean = false,
    ) {
        restart()
        if (!preserveDisplay) displayedMs = positionMs.toDouble()
        heldAtMs = nowMs
        heldDiscontinuity = discontinuity
    }

    fun observe(sample: BounzeLyricClockSample, nowMs: Double, active: Boolean = true): Long? {
        if (sample.isPlaying) {
            if (active) return null
            restart()
            displayedMs = sample.positionMs.toDouble()
            heldAtMs = Double.NEGATIVE_INFINITY
            heldDiscontinuity = null
        } else {
            val sameDisc = (heldDiscontinuity ?: lastDiscontinuity) == sample.discontinuity
            hold(sample.positionMs, nowMs, sample.discontinuity, preserveDisplay = active && sameDisc)
        }
        return displayedMs.toLong()
    }

    fun frame(nowMs: Double, sample: BounzeLyricClockSample): Long {
        observe(sample, nowMs)?.let { return it }
        return frame(nowMs, sample.positionMs, sample.sampledAtMs, sample.discontinuity)
    }

    fun frame(nowMs: Double, reportedMs: Long, sampledAtMs: Double, discontinuity: Long): Long {
        val firstOfRun = lastNowMs.isNaN()
        if (discontinuity != lastDiscontinuity) {
            if (lastDiscontinuity != null && !firstOfRun) jumpPending = true
            lastDiscontinuity = discontinuity
        }
        val isNew = reportedMs != lastReportMs ||
            (!sampledAtMs.isNaN() && sampledAtMs != lastSampledAtMs)
        lastReportMs = reportedMs
        lastSampledAtMs = sampledAtMs

        if (firstOfRun) {
            lastNowMs = nowMs
            val resuming = heldDiscontinuity == discontinuity
            heldDiscontinuity = null
            val takenAt = when {
                sampledAtMs.isNaN() || sampledAtMs <= heldAtMs -> nowMs
                else -> minOf(sampledAtMs, nowMs)
            }
            anchor(takenAt, reportedMs)
            val target = targetAt(nowMs)
            if (!resuming || target >= displayedMs) displayedMs = target
            return displayedMs.toLong()
        }

        val dt = (nowMs - lastNowMs).coerceAtLeast(0.0)
        lastNowMs = nowMs
        advance(nowMs, dt)

        if (isNew) {
            val takenAt = if (sampledAtMs.isNaN()) nowMs else minOf(sampledAtMs, nowMs)
            val prevTarget = targetAt(nowMs)
            if (takenAt >= anchorAtMs || jumpPending) take(nowMs, takenAt, reportedMs)
            if (correctionGlide && !glideStartMs.isNaN() && targetAt(nowMs) < prevTarget) {
                glideStartMs = Double.NaN
            }
        }
        return displayedMs.toLong()
    }

    private fun take(nowMs: Double, takenAt: Double, reportedMs: Long) {
        if (jumpPending) {
            jumpPending = false
            clearSuspect()
            anchor(takenAt, reportedMs)
            jumpTo(nowMs)
            return
        }
        val elapsed = takenAt - anchorAtMs
        if (abs(reportedMs - (anchorMs + elapsed * rate)) <= tolerance(elapsed)) {
            clearSuspect()
            anchor(takenAt, reportedMs, continues = true)
            return
        }
        val sinceSuspect = takenAt - suspectAtMs
        val agrees = !suspectAtMs.isNaN() && sinceSuspect >= 0 &&
            abs(reportedMs - (suspectMs + sinceSuspect * rate)) <= tolerance(sinceSuspect)
        rejections++
        if (agrees) {
            val firstAt = suspectAtMs
            val first = suspectMs
            clearSuspect()
            anchor(firstAt, first)
            anchor(takenAt, reportedMs, continues = true)
        } else if (rejections > MAX_REJECTIONS) {
            clearSuspect()
            anchor(takenAt, reportedMs)
        } else {
            suspectAtMs = takenAt
            suspectMs = reportedMs
        }
    }

    private fun tolerance(elapsedMs: Double): Double =
        OUTLIER_MS + abs(elapsedMs) * if (rateSettled) RATE_SLACK else UNSETTLED_RATE_SLACK

    private fun anchor(atMs: Double, positionMs: Long, continues: Boolean = false) {
        anchorAtMs = atMs
        anchorMs = positionMs.toDouble()
        if (!continues) historySize = 0
        if (historySize == HISTORY_CAPACITY) {
            historyAt.copyInto(historyAt, 0, 1, HISTORY_CAPACITY)
            historyMs.copyInto(historyMs, 0, 1, HISTORY_CAPACITY)
            historySize--
        }
        historyAt[historySize] = atMs
        historyMs[historySize] = anchorMs
        historySize++
        learnRate()
    }

    private fun learnRate() {
        val newest = historySize - 1
        if (newest < 1) return
        var oldest = 0
        while (oldest < newest && historyAt[newest] - historyAt[oldest] > RATE_WINDOW_MS) oldest++
        val span = historyAt[newest] - historyAt[oldest]
        if (span >= MIN_RATE_SPAN_MS) {
            rate = ((historyMs[newest] - historyMs[oldest]) / span).coerceIn(MIN_RATE, MAX_RATE)
            rateSettled = true
            return
        }
        val pairSpan = historyAt[newest] - historyAt[newest - 1]
        if (!rateSettled && pairSpan >= MIN_PAIR_SPAN_MS) {
            val measured = ((historyMs[newest] - historyMs[newest - 1]) / pairSpan)
                .coerceIn(MIN_RATE, MAX_RATE)
            rate += (measured - rate) * PAIR_LEARNING
        }
    }

    private fun clearSuspect() {
        suspectAtMs = Double.NaN
        rejections = 0
    }

    private fun advance(nowMs: Double, dt: Double) {
        val target = targetAt(nowMs)
        val step = dt * rate
        val error = target - (displayedMs + step)
        when {
            !glideStartMs.isNaN() -> {
                val progress = (nowMs - glideStartMs) / GLIDE_MS
                if (progress >= 1.0) {
                    displayedMs = target
                    glideStartMs = Double.NaN
                } else {
                    displayedMs = target + glideOffsetMs * (1.0 - clockSmoothStep(progress))
                }
            }
            error <= -LOST_MS || error >= LOST_MS -> displayedMs = target
            error >= GLIDE_FROM_MS -> {
                startGlide(nowMs - dt, displayedMs - (target - step), correction = true)
                displayedMs = target + glideOffsetMs * (1.0 - clockSmoothStep(dt / GLIDE_MS))
            }
            else -> {
                val closing = error * (dt / (dt + CORRECTION_MS))
                displayedMs += step + closing.coerceIn(-MAX_SLOW * step, MAX_SLEW * step)
            }
        }
    }

    private fun jumpTo(nowMs: Double) {
        val offset = displayedMs - targetAt(nowMs)
        if (abs(offset) > GLIDE_MAX_MS) {
            displayedMs = targetAt(nowMs)
            glideStartMs = Double.NaN
        } else {
            startGlide(nowMs, offset)
        }
    }

    private fun startGlide(startMs: Double, offsetMs: Double, correction: Boolean = false) {
        glideStartMs = startMs
        glideOffsetMs = offsetMs
        correctionGlide = correction
    }

    private fun targetAt(atMs: Double): Double = anchorMs + (atMs - anchorAtMs) * rate

    companion object {
        private const val OUTLIER_MS = 250.0
        private const val RATE_SLACK = 0.2
        private const val UNSETTLED_RATE_SLACK = 0.75
        private const val MAX_REJECTIONS = 2
        private const val MIN_RATE_SPAN_MS = 900.0
        private const val RATE_WINDOW_MS = 4_000.0
        private const val HISTORY_CAPACITY = 16
        private const val MIN_PAIR_SPAN_MS = 300.0
        private const val PAIR_LEARNING = 0.5
        private const val MIN_RATE = 0.25
        private const val MAX_RATE = 4.0
        private const val CORRECTION_MS = 600.0
        private const val MAX_SLEW = 0.25
        private const val MAX_SLOW = 0.5
        private const val GLIDE_FROM_MS = 300.0
        private const val GLIDE_MS = 260.0
        private const val GLIDE_MAX_MS = 2_000.0
        private const val LOST_MS = 3_000.0
    }
}

private fun clockSmoothStep(fraction: Double): Double {
    val t = fraction.coerceIn(0.0, 1.0)
    return t * t * (3.0 - 2.0 * t)
}

/**
 * Composable driver for [BounzePrecisionLyricClock]. Returns a [MutableLongState]
 * that advances smoothly on every display frame while playing and freezes cleanly on pause.
 */
@Composable
fun rememberBounzePrecisionLyricClock(
    trackKey: Any?,
    positionMs: Long,
    offsetMs: Long,
    isPlaying: Boolean,
    active: Boolean = true,
): MutableLongState {
    val adjustedMs = (positionMs + offsetMs).coerceAtLeast(0L)
    val clock = remember(trackKey) { BounzePrecisionLyricClock(adjustedMs) }
    val outState = remember(trackKey) { mutableLongStateOf(adjustedMs) }

    val latestSample = remember(trackKey) {
        mutableLongStateOf(0L)
    }
    val sampledAtRef = remember(trackKey) { DoubleArray(1) { System.nanoTime() / 1_000_000.0 } }
    val discRef = remember(trackKey) { LongArray(1) { 0L } }
    val prevRawPos = remember(trackKey) { LongArray(1) { adjustedMs } }

    LaunchedEffect(adjustedMs, isPlaying) {
        val nowMs = System.nanoTime() / 1_000_000.0
        val delta = abs(adjustedMs - prevRawPos[0])
        if (delta > 1_400L) {
            discRef[0]++
        }
        prevRawPos[0] = adjustedMs
        latestSample.longValue = adjustedMs
        sampledAtRef[0] = nowMs
        if (!isPlaying || !active) {
            val sample = BounzeLyricClockSample(adjustedMs, nowMs, discRef[0], isPlaying)
            clock.observe(sample, nowMs, active = active)?.let { outState.longValue = it }
        }
    }

    val curPlaying by rememberUpdatedState(isPlaying)
    LaunchedEffect(trackKey, isPlaying, active) {
        if (!isPlaying || !active) return@LaunchedEffect
        clock.restart()
        while (curPlaying) {
            withFrameNanos { frameNanos ->
                val nowMs = frameNanos / 1_000_000.0
                val sample = BounzeLyricClockSample(
                    positionMs = latestSample.longValue,
                    sampledAtMs = sampledAtRef[0],
                    discontinuity = discRef[0],
                    isPlaying = curPlaying,
                )
                outState.longValue = clock.frame(nowMs, sample).coerceAtLeast(0L)
            }
        }
    }

    return outState
}

// ==============================================================================
// 2. UNIQUE PER-STAGE INLINE LYRICS ARCHITECTURE (6 DISTINCT HANDCRAFTED VOICES)
// ==============================================================================

enum class BounzeStageLyricFamily {
    OPTICAL_FLUID,   // Full Cover, Morph Glow, LP Photo, Curved Arc
    VINYL_LINER,     // Picture Vinyl, Vinyl Turntable, Photobook, Coverflow
    TAPE_COUNTER,    // Cassette, Reel-to-Reel, Walkman, VU Console, Retro Radio, Boombox
    POSTER_DISPLAY,  // Swiss Poster, Bauhaus, Riso, Zine, Editorial, Stationery, Cartoon
    STUDIO_PHOSPHOR, // CRT TV, Handheld DMG, Visualizer, Dot Scope, Retro D3, Neon Jukebox, Drum, Dual DJ
    MINIMAL_SLEEVE,  // iPod Classic, CD Discman, MiniDisc, Holo Card, Polaroid
}

fun resolveStageLyricFamily(stageMode: String, activeSkinName: String = ""): BounzeStageLyricFamily {
    val m = stageMode.uppercase(Locale.US)
    val s = activeSkinName.uppercase(Locale.US)
    return when {
        m == "PICTURE_VINYL" -> BounzeStageLyricFamily.VINYL_LINER
        m == "SKIN" && (s.contains("VINYL") || s.contains("BOOK") || s.contains("COVERFLOW")) ->
            BounzeStageLyricFamily.VINYL_LINER
        m in setOf("REEL_TO_REEL", "CLEAR_WALKMAN", "VU_CONSOLE", "RETRO_RADIO", "BOOMBOX") ||
            (m == "SKIN" && s.contains("CASSETTE")) ->
            BounzeStageLyricFamily.TAPE_COUNTER
        m in setOf("SWISS_POSTER", "BAUHAUS_GRID", "RISO_PRINT", "ZINE_POSTER", "CARTOON") ||
            (m == "SKIN" && (s.contains("EDITORIAL") || s.contains("STATIONERY"))) ->
            BounzeStageLyricFamily.POSTER_DISPLAY
        m in setOf("CRT_TV", "HANDHELD_DMG", "VISUALIZER", "DOT_MATRIX_SCOPE", "RETRO_D3", "NEON_JUKEBOX", "DRUM_MACHINE", "DUAL_DJ") ->
            BounzeStageLyricFamily.STUDIO_PHOSPHOR
        m in setOf("HOLO_CARD", "POLAROID") ||
            (m == "SKIN" && (s.contains("IPOD") || s.contains("CD") || s.contains("MINIDISC"))) ->
            BounzeStageLyricFamily.MINIMAL_SLEEVE
        else -> BounzeStageLyricFamily.OPTICAL_FLUID
    }
}

private fun formatCompactCounterMs(ms: Long): String {
    val sec = (ms.coerceAtLeast(0L) / 1000L)
    val m = sec / 60L
    val s = sec % 60L
    return String.format(Locale.US, "%02d:%02d", m, s)
}

/**
 * Renders a restrained, typographically unique inline live-lyric ribbon tailored to each
 * Now Playing stage family — zero heavy neon frames or fake telemetry clutter.
 */
@Composable
fun BounzeStageUniqueInlineLyrics(
    stageMode: String,
    activeSkinName: String,
    lyricLine: String,
    nextLyricLine: String,
    positionMs: Long,
    isPlaying: Boolean,
    beatPulse: Float,
    stageInk: Color,
    stageMuted: Color,
    onOpenLyrics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val isDarkMesh = tokens.palette.isDark || tokens.isIosGlass
    val family = remember(stageMode, activeSkinName) { resolveStageLyricFamily(stageMode, activeSkinName) }
    val displayLine = lyricLine.trim().ifBlank { "Lyrics" }
    val secondaryLine = nextLyricLine.trim().takeIf { it.isNotBlank() && !it.equals(displayLine, ignoreCase = true) }

    val pulseInf = rememberInfiniteTransition(label = "stage_lyric_pulse")
    val softGlow by pulseInf.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "stage_lyric_glow",
    )
    val energyScale by animateFloatAsState(
        targetValue = if (isPlaying) (0.72f + beatPulse.coerceIn(0f, 1f) * 0.28f) else 0.40f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "stage_lyric_energy",
    )

    val glassBg = if (isDarkMesh) Color.White.copy(alpha = 0.10f) else tokens.palette.surface
    val glassBorder = if (isDarkMesh) Color.White.copy(alpha = 0.15f) else tokens.palette.borderColor.copy(alpha = 0.28f)
    val ink = if (isDarkMesh) Color.White.copy(alpha = 0.94f) else stageInk
    val muted = if (isDarkMesh) Color.White.copy(alpha = 0.56f) else stageMuted

    when (family) {
        // 1. OPTICAL FLUID: Apple/editorial frosted glass pill with smooth vertical glide + upcoming preview
        BounzeStageLyricFamily.OPTICAL_FLUID -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(glassBg)
                    .border(0.8.dp, glassBorder, RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpenLyrics)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(
                            (if (isDarkMesh) Color.White else tokens.palette.accent)
                                .copy(alpha = if (isPlaying) softGlow else 0.35f)
                        )
                )
                AnimatedContent(
                    targetState = displayLine to secondaryLine,
                    transitionSpec = {
                        (fadeIn(tween(240)) + slideInVertically(tween(260)) { it / 4 }) togetherWith
                            (fadeOut(tween(180)) + slideOutVertically(tween(200)) { -it / 4 })
                    },
                    label = "fluid_inline_lyric",
                    modifier = Modifier.weight(1f),
                ) { (cur, next) ->
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = cur,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = tokens.bodyFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                            ),
                            color = ink,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (next != null) {
                            Text(
                                text = next,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = tokens.bodyFont,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 11.5.sp,
                                ),
                                color = muted,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Open Lyrics",
                    tint = muted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        // 2. VINYL LINER: Warm archival sleeve liner-note italic serif typography
        BounzeStageLyricFamily.VINYL_LINER -> {
            val warmInk = if (isDarkMesh) Color(0xFFF6EFE0) else stageInk
            val warmMuted = if (isDarkMesh) Color(0xFFD8CCB4).copy(alpha = 0.65f) else stageMuted
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isDarkMesh) Color(0xFF1F1A14).copy(alpha = 0.48f) else tokens.palette.surface.copy(alpha = 0.85f))
                    .border(0.8.dp, warmMuted.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenLyrics)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                AnimatedContent(
                    targetState = displayLine,
                    transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(180)) },
                    label = "vinyl_liner_lyric",
                ) { line ->
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = FontFamily.Serif,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.sp,
                            letterSpacing = 0.2.sp,
                        ),
                        color = warmInk,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (secondaryLine != null) {
                    Text(
                        text = secondaryLine,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Serif,
                            fontSize = 11.sp,
                        ),
                        color = warmMuted,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // 3. TAPE COUNTER: Crisp analog deck readout with tabular MM:SS counter + warm ivory lyric line
        BounzeStageLyricFamily.TAPE_COUNTER -> {
            val amber = if (isDarkMesh) Color(0xFFF6C46D) else tokens.palette.ink
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isDarkMesh) Color(0xFF141310).copy(alpha = 0.62f) else tokens.palette.surface)
                    .border(0.8.dp, amber.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenLyrics)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
            ) {
                Text(
                    text = formatCompactCounterMs(positionMs),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.6.sp,
                    ),
                    color = amber.copy(alpha = 0.85f),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(14.dp)
                        .background(amber.copy(alpha = 0.28f))
                )
                AnimatedContent(
                    targetState = displayLine,
                    transitionSpec = {
                        (fadeIn(tween(200)) + slideInVertically(tween(220)) { it / 3 }) togetherWith
                            (fadeOut(tween(150)) + slideOutVertically(tween(160)) { -it / 3 })
                    },
                    label = "tape_inline_lyric",
                    modifier = Modifier.weight(1f),
                ) { line ->
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = tokens.bodyFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.5.sp,
                        ),
                        color = ink,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Open Lyrics",
                    tint = amber.copy(alpha = 0.65f),
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        // 4. POSTER DISPLAY: Expressive concert-poster typography with 1.24x highlighted key word
        BounzeStageLyricFamily.POSTER_DISPLAY -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(glassBg)
                    .border(0.8.dp, glassBorder, RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenLyrics)
                    .padding(horizontal = 14.dp, vertical = 9.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(20.dp)
                        .clip(CircleShape)
                        .background(if (isDarkMesh) tokens.palette.accent else tokens.palette.ink)
                )
                AnimatedContent(
                    targetState = displayLine,
                    transitionSpec = {
                        (fadeIn(tween(220)) + slideInVertically(tween(240)) { it / 3 }) togetherWith
                            fadeOut(tween(160))
                    },
                    label = "poster_inline_lyric",
                    modifier = Modifier.weight(1f),
                ) { line ->
                    val words = remember(line) { line.split(' ').filter { it.isNotBlank() } }
                    val keyIdx = remember(words) {
                        words.withIndex()
                            .filter { it.value.length >= 3 }
                            .minByOrNull { it.value.length }?.index ?: -1
                    }
                    val styled = remember(words, keyIdx, ink, tokens.palette.accent, isDarkMesh) {
                        buildAnnotatedString {
                            words.forEachIndexed { idx, w ->
                                if (idx > 0) append(' ')
                                if (idx == keyIdx && words.size > 1) {
                                    withStyle(
                                        SpanStyle(
                                            fontWeight = FontWeight.Black,
                                            fontSize = 15.5.sp,
                                            color = if (isDarkMesh) tokens.palette.accent else ink,
                                        )
                                    ) { append(w) }
                                } else {
                                    withStyle(
                                        SpanStyle(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            color = ink,
                                        )
                                    ) { append(w) }
                                }
                            }
                        }
                    }
                    Text(
                        text = styled,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = tokens.displayFont,
                            letterSpacing = (-0.025).em,
                        ),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Open Lyrics",
                    tint = muted,
                    modifier = Modifier.size(17.dp),
                )
            }
        }

        // 5. STUDIO PHOSPHOR: High-contrast OLED readout with beat-reactive hairline meter
        BounzeStageLyricFamily.STUDIO_PHOSPHOR -> {
            val accent = if (isDarkMesh) tokens.palette.accent else tokens.palette.ink
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isDarkMesh) Color(0xFF0C1018).copy(alpha = 0.68f) else tokens.palette.surface)
                    .border(0.8.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenLyrics)
                    .padding(horizontal = 13.dp, vertical = 9.dp),
            ) {
                Canvas(modifier = Modifier.size(width = 14.dp, height = 14.dp)) {
                    val barW = size.width / 4.2f
                    val gap = barW * 0.45f
                    val heights = listOf(0.45f, 0.92f, 0.65f)
                    heights.forEachIndexed { idx, base ->
                        val h = (size.height * (base * energyScale)).coerceAtLeast(3f)
                        drawRoundRect(
                            color = accent,
                            topLeft = Offset(idx * (barW + gap), size.height - h),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                        )
                    }
                }
                AnimatedContent(
                    targetState = displayLine,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                    label = "phosphor_inline_lyric",
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    0.0f to Color.Black,
                                    0.90f to Color.Black,
                                    1.0f to Color.Transparent,
                                ),
                                blendMode = BlendMode.DstIn,
                            )
                        },
                ) { line ->
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = tokens.bodyFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                        ),
                        color = ink,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Open Lyrics",
                    tint = muted,
                    modifier = Modifier.size(17.dp),
                )
            }
        }

        // 6. MINIMAL SLEEVE: Ultra-clean frameless sleeve caption
        BounzeStageLyricFamily.MINIMAL_SLEEVE -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(glassBg)
                    .border(0.8.dp, glassBorder, CircleShape)
                    .clickable(onClick = onOpenLyrics)
                    .padding(horizontal = 15.dp, vertical = 9.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = muted,
                    modifier = Modifier.size(14.dp),
                )
                AnimatedContent(
                    targetState = displayLine,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                    label = "minimal_sleeve_lyric",
                    modifier = Modifier.weight(1f),
                ) { line ->
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = tokens.bodyFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.5.sp,
                        ),
                        color = ink,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Open Lyrics",
                    tint = muted,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
