package com.example.orng.ui.studio

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.audio.AudioTelemetry
import com.example.orng.lyrics.LyricLine
import com.example.orng.lyrics.LyricWord
import com.example.ui.theme.LocalOrngTokens
import com.example.ui.theme.OrngThemeTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

// =================================================================================================
// SECTION 1: PUBLIC STAGE-MATCHED LYRICS THEME ENUM, RESOLVER & VIEWPORT ENTRYPOINT
// =================================================================================================

enum class BounzeStageLyricsTheme(val id: String, val label: String) {
    LIQUID_DEPTH("liquid_depth", "Liquid Depth"),
    VINYL_LINER_NOTES("vinyl_liner", "Liner Notes"),
    TAPE_JCARD_MONO("tape_jcard", "Tape J-Card"),
    LCD_DOT_MATRIX("lcd_matrix", "LCD Matrix"),
    EDITORIAL_MAGAZINE("editorial_mag", "Editorial Print"),
    COLLECTIBLE_HALO("collectible_halo", "Halo Card"),
    STAGE_TELEPROMPTER("stage_prompt", "Stage Prompter")
}

fun resolveStageLyricsThemeForStyle(stageStyleId: String): BounzeStageLyricsTheme {
    val normalized = stageStyleId.trim().lowercase(Locale.US)
    if (normalized.isEmpty()) return BounzeStageLyricsTheme.LIQUID_DEPTH

    // Direct theme id match first
    BounzeStageLyricsTheme.entries.firstOrNull {
        it.id.equals(normalized, ignoreCase = true) || it.name.equals(normalized, ignoreCase = true)
    }?.let { return it }

    return when {
        // Vinyl, Turntable, Record, CD, MiniDisc, Photobook stages -> Archival Liner Notes
        normalized.contains("vinyl") ||
            normalized.contains("turntable") ||
            normalized.contains("record") ||
            normalized.contains("lp_photo") ||
            normalized.contains("picture_vinyl") ||
            normalized.contains("coverflow") ||
            normalized.contains("discman") ||
            normalized == "cd" ||
            normalized.startsWith("cd_") ||
            normalized.contains("minidisc") ||
            normalized.contains("book_spread") ||
            normalized == "book" ||
            normalized.contains("liner") -> BounzeStageLyricsTheme.VINYL_LINER_NOTES

        // Cassette, Tape Deck, Clear Walkman, Reel-to-Reel, VU Console -> Fold-out Tape J-Card
        normalized.contains("cassette") ||
            normalized.contains("tape") ||
            normalized.contains("walkman") ||
            normalized.contains("reel") ||
            normalized.contains("jcard") ||
            normalized.contains("vu_console") ||
            normalized.contains("analog_deck") -> BounzeStageLyricsTheme.TAPE_JCARD_MONO

        // Click-wheel handheld, DMG, Retro Radio, Boombox, CRT, Y2K Desktop -> Hardware LCD Matrix
        normalized.contains("ipod") ||
            normalized.contains("click_wheel") ||
            normalized.contains("handheld") ||
            normalized.contains("dmg") ||
            normalized.contains("radio") ||
            normalized.contains("boombox") ||
            normalized.contains("crt") ||
            normalized.contains("stationery") ||
            normalized.contains("y2k") ||
            normalized.contains("lcd") ||
            normalized.contains("matrix") -> BounzeStageLyricsTheme.LCD_DOT_MATRIX

        // Swiss Poster, Bauhaus, Risograph, Zine, Editorial Print -> Editorial Magazine
        normalized.contains("swiss") ||
            normalized.contains("bauhaus") ||
            normalized.contains("riso") ||
            normalized.contains("zine") ||
            normalized.contains("poster") ||
            normalized.contains("editorial") ||
            normalized.contains("curved_arc") ||
            normalized.contains("neobrutal") ||
            normalized.contains("cartoon") ||
            normalized.contains("magazine") -> BounzeStageLyricsTheme.EDITORIAL_MAGAZINE

        // Photocard, Polaroid, Holo Collectible, Soft Pastel -> Collectible Halo
        normalized.contains("holo") ||
            normalized.contains("photocard") ||
            normalized.contains("polaroid") ||
            normalized.contains("collectible") ||
            normalized.contains("halo") ||
            normalized.contains("soft_m3") -> BounzeStageLyricsTheme.COLLECTIBLE_HALO

        // Dual DJ Deck, MPC, Neon Jukebox, Oscilloscope, 3D Terrain, Visualizer -> Stage Teleprompter
        normalized.contains("dual_dj") ||
            normalized.contains("dj_") ||
            normalized == "dj" ||
            normalized.contains("mpc") ||
            normalized.contains("drum") ||
            normalized.contains("jukebox") ||
            normalized.contains("scope") ||
            normalized.contains("oscilloscope") ||
            normalized.contains("retro_d3") ||
            normalized.contains("terrain") ||
            normalized.contains("visualizer") ||
            normalized == "vis" ||
            normalized.contains("prompter") ||
            normalized.contains("concert") ||
            normalized.contains("stage_prompt") -> BounzeStageLyricsTheme.STAGE_TELEPROMPTER

        // Default / Cover / Morph Glow / Fluid Glass / Ambient -> Liquid Depth
        else -> BounzeStageLyricsTheme.LIQUID_DEPTH
    }
}

@Composable
fun BounzeStageMatchedLyricsViewport(
    stageStyleId: String,
    lines: List<LyricLine>,
    translatedByIndex: Map<Int, String> = emptyMap(),
    romanizedByIndex: Map<Int, String> = emptyMap(),
    positionMs: Long,
    isPlaying: Boolean,
    telemetry: AudioTelemetry,
    accentColor: Color,
    isDarkStage: Boolean,
    overrideTheme: BounzeStageLyricsTheme? = null,
    onSeekToMs: (Long) -> Unit,
    onLongPressLine: (Int, LyricLine) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val resolvedTheme = remember(stageStyleId, overrideTheme) {
        overrideTheme ?: resolveStageLyricsThemeForStyle(stageStyleId)
    }

    // Continuous 60/120fps phase clock when playing (freezes gracefully when paused)
    val clockPhase = rememberStageLyricsClock(isPlaying = isPlaying)

    // Precompute structural line timings, stanza boundaries, and gap durations
    val lineSnapshots = remember(lines) { buildStructuralLineMetadata(lines) }

    // Binary-searched active line index with smooth vocal lead-in
    val activeIndex = remember(lineSnapshots, positionMs) {
        resolveActiveLyricIndex(lineSnapshots, positionMs)
    }

    // Instrumental interlude detection for gaps >= 4.5s (both intro and mid-track)
    val interludeState = remember(lineSnapshots, activeIndex, positionMs) {
        computeInterludeState(lineSnapshots, activeIndex, positionMs)
    }

    // Smoothed audio-reactive signals to keep animations fluid and jitter-free
    val smoothBeat by animateFloatAsState(
        targetValue = telemetry.beatPulse.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "stage_lyrics_beat"
    )
    val smoothEnergy by animateFloatAsState(
        targetValue = (telemetry.overallEnergy * 0.55f + telemetry.bassEnergy * 0.45f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "stage_lyrics_energy"
    )

    val resolvedPalette = remember(resolvedTheme, accentColor, isDarkStage, tokens.palette) {
        buildStageLyricsPalette(
            theme = resolvedTheme,
            accent = accentColor,
            isDarkStage = isDarkStage,
            tokens = tokens
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(0.dp))
    ) {
        val metrics = remember(maxWidth, maxHeight) {
            computeStageViewportMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        }

        if (lines.isEmpty()) {
            StageEmptyLyricsCard(
                theme = resolvedTheme,
                palette = resolvedPalette,
                tokens = tokens,
                metrics = metrics,
                clockPhase = clockPhase,
                modifier = Modifier.fillMaxSize()
            )
            return@BoxWithConstraints
        }

        val listState = rememberLazyListState()
        val scrollController = rememberSyncedLyricsScrollController(
            listState = listState,
            activeIndex = activeIndex,
            lineCount = lines.size,
            viewportHeightDp = maxHeight,
            focusAnchorFraction = when (resolvedTheme) {
                BounzeStageLyricsTheme.STAGE_TELEPROMPTER -> 0.28f
                BounzeStageLyricsTheme.COLLECTIBLE_HALO -> 0.34f
                BounzeStageLyricsTheme.EDITORIAL_MAGAZINE -> 0.32f
                BounzeStageLyricsTheme.LCD_DOT_MATRIX -> 0.34f
                else -> 0.36f
            },
            steppedSnap = resolvedTheme == BounzeStageLyricsTheme.LCD_DOT_MATRIX
        )

        val renderContext = StageLyricsRenderContext(
            theme = resolvedTheme,
            lines = lines,
            metadata = lineSnapshots,
            translatedByIndex = translatedByIndex,
            romanizedByIndex = romanizedByIndex,
            activeIndex = activeIndex,
            positionMs = positionMs,
            isPlaying = isPlaying,
            telemetry = telemetry,
            smoothBeat = smoothBeat,
            smoothEnergy = smoothEnergy,
            clockPhase = clockPhase,
            interlude = interludeState,
            palette = resolvedPalette,
            metrics = metrics,
            tokens = tokens,
            listState = listState,
            onSeekToMs = { targetMs ->
                scrollController.resumeAutoSyncImmediately()
                onSeekToMs(targetMs)
            },
            onLongPressLine = onLongPressLine
        )

        when (resolvedTheme) {
            BounzeStageLyricsTheme.LIQUID_DEPTH -> LiquidDepthLyricsStage(ctx = renderContext)
            BounzeStageLyricsTheme.VINYL_LINER_NOTES -> VinylLinerNotesLyricsStage(ctx = renderContext)
            BounzeStageLyricsTheme.TAPE_JCARD_MONO -> TapeJCardMonoLyricsStage(ctx = renderContext)
            BounzeStageLyricsTheme.LCD_DOT_MATRIX -> LcdDotMatrixLyricsStage(ctx = renderContext)
            BounzeStageLyricsTheme.EDITORIAL_MAGAZINE -> EditorialMagazineLyricsStage(ctx = renderContext)
            BounzeStageLyricsTheme.COLLECTIBLE_HALO -> CollectibleHaloLyricsStage(ctx = renderContext)
            BounzeStageLyricsTheme.STAGE_TELEPROMPTER -> StageTeleprompterLyricsStage(ctx = renderContext)
        }

        // Floating Sync Pill shown whenever user manually scrolls away from the active lyric line
        AnimatedVisibility(
            visible = scrollController.isUserBrowsing && activeIndex >= 0,
            enter = fadeIn(tween(200)) + slideInVertically(tween(240)) { it / 2 } + scaleIn(tween(220), initialScale = 0.9f),
            exit = fadeOut(tween(180)) + slideOutVertically(tween(200)) { it / 2 } + scaleOut(tween(180), targetScale = 0.9f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = metrics.horizontalPadding,
                    bottom = if (resolvedTheme == BounzeStageLyricsTheme.STAGE_TELEPROMPTER) 98.dp else 18.dp
                )
        ) {
            StageSyncReturnPill(
                theme = resolvedTheme,
                palette = resolvedPalette,
                tokens = tokens,
                remainingFraction = scrollController.remainingPauseFraction,
                onClick = { scrollController.snapBackToActive() }
            )
        }
    }
}

// =================================================================================================
// SECTION 2: CORE TIMING, WORD SEGMENTATION, INTERLUDE DETECTION & CONTRAST ENGINE
// =================================================================================================

private const val USER_SCROLL_PAUSE_MS = 4500L
private const val INTERLUDE_MIN_GAP_MS = 4500L
private const val ACTIVE_LEAD_ANTICIPATION_MS = 85L

@Immutable
private data class StructuralLineMeta(
    val index: Int,
    val startMs: Long,
    val endMs: Long,
    val durationMs: Long,
    val gapBeforeMs: Long,
    val stanzaBreakBefore: Boolean,
    val isInstrumental: Boolean,
    val sectionLabel: String,
    val displayNumber: Int,
    val wordSpans: List<WeightedWordSpan>
)

@Immutable
private data class WeightedWordSpan(
    val text: String,
    val trailingSpace: String,
    val startFraction: Float,
    val endFraction: Float,
    val startMs: Long,
    val endMs: Long,
    val hasExplicitTiming: Boolean
)

@Immutable
private data class InterludeDisplayState(
    val isActive: Boolean,
    val beforeLineIndex: Int,
    val progress: Float,
    val remainingMs: Long,
    val totalGapMs: Long
)

@Immutable
private data class StageViewportMetrics(
    val maxWidth: Dp,
    val maxHeight: Dp,
    val isCompact: Boolean,
    val isTablet: Boolean,
    val horizontalPadding: Dp,
    val topViewportPad: Dp,
    val bottomViewportPad: Dp,
    val fontScaleFactor: Float,
    val lineSpacingScale: Float
)

@Immutable
private data class StageLyricsPalette(
    val backdropTop: Color,
    val backdropBottom: Color,
    val surfaceCard: Color,
    val surfaceElevated: Color,
    val primaryInk: Color,
    val secondaryInk: Color,
    val mutedInk: Color,
    val accent: Color,
    val accentSecondary: Color,
    val onAccent: Color,
    val ruleColor: Color,
    val scrimColor: Color,
    val glowColor: Color,
    val highlightFill: Color,
    val onHighlightInk: Color,
    val isDark: Boolean
)

private data class StageLyricsRenderContext(
    val theme: BounzeStageLyricsTheme,
    val lines: List<LyricLine>,
    val metadata: List<StructuralLineMeta>,
    val translatedByIndex: Map<Int, String>,
    val romanizedByIndex: Map<Int, String>,
    val activeIndex: Int,
    val positionMs: Long,
    val isPlaying: Boolean,
    val telemetry: AudioTelemetry,
    val smoothBeat: Float,
    val smoothEnergy: Float,
    val clockPhase: Float,
    val interlude: InterludeDisplayState,
    val palette: StageLyricsPalette,
    val metrics: StageViewportMetrics,
    val tokens: OrngThemeTokens,
    val listState: LazyListState,
    val onSeekToMs: (Long) -> Unit,
    val onLongPressLine: (Int, LyricLine) -> Unit
)

@Composable
private fun rememberStageLyricsClock(isPlaying: Boolean): Float {
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    phase = (phase + dt) % 3600f
                }
                lastNanos = frameNanos
            }
        }
    }
    return phase
}

private fun computeStageViewportMetrics(maxWidth: Dp, maxHeight: Dp): StageViewportMetrics {
    val isCompact = maxWidth < 360.dp
    val isTablet = maxWidth >= 600.dp
    val fontScale = when {
        isCompact -> 0.88f
        maxWidth < 410.dp -> 0.96f
        isTablet -> 1.14f
        else -> 1.0f
    }
    val horizontalPad = when {
        isCompact -> 14.dp
        isTablet -> 36.dp
        else -> 20.dp
    }
    val topPad = (maxHeight * 0.14f).coerceIn(28.dp, 96.dp)
    val bottomPad = (maxHeight * 0.36f).coerceIn(110.dp, 260.dp)
    val spacingScale = when {
        isCompact -> 0.86f
        isTablet -> 1.15f
        else -> 1.0f
    }
    return StageViewportMetrics(
        maxWidth = maxWidth,
        maxHeight = maxHeight,
        isCompact = isCompact,
        isTablet = isTablet,
        horizontalPadding = horizontalPad,
        topViewportPad = topPad,
        bottomViewportPad = bottomPad,
        fontScaleFactor = fontScale,
        lineSpacingScale = spacingScale
    )
}

private fun buildStructuralLineMetadata(lines: List<LyricLine>): List<StructuralLineMeta> {
    if (lines.isEmpty()) return emptyList()
    var runningDisplayNum = 0
    return lines.mapIndexed { idx, line ->
        val startMs = line.timestampMs.coerceAtLeast(0L)
        val nextStartMs = lines.getOrNull(idx + 1)?.timestampMs
        val explicitEndMs = line.endTimestampMs.takeIf { it > startMs }
        val inferredEndMs = when {
            explicitEndMs != null -> explicitEndMs
            nextStartMs != null && nextStartMs > startMs -> {
                val gap = nextStartMs - startMs
                if (gap > 8500L) startMs + 5200L else nextStartMs
            }
            else -> startMs + estimateNaturalReadingDurationMs(line.text)
        }
        val durationMs = (inferredEndMs - startMs).coerceIn(650L, 14_000L)
        val prevEndMs = if (idx == 0) {
            0L
        } else {
            val prev = lines[idx - 1]
            val prevStart = prev.timestampMs.coerceAtLeast(0L)
            if (prev.endTimestampMs > prevStart && prev.endTimestampMs <= startMs) {
                prev.endTimestampMs
            } else {
                prevStart
            }
        }
        val gapBeforeMs = (startMs - prevEndMs).coerceAtLeast(0L)
        val stanzaBreakBefore = idx > 0 && (
            gapBeforeMs >= 4200L ||
                line.sectionLabel.isNotBlank() ||
                lines[idx - 1].isInstrumental
            )
        val isInst = line.isInstrumental || line.text.isBlank() || line.text.trim() in setOf("♪", "♫", "•••", "...")
        if (!isInst) runningDisplayNum += 1

        val spans = buildWeightedWordSpans(
            line = line,
            lineStartMs = startMs,
            lineEndMs = startMs + durationMs
        )

        StructuralLineMeta(
            index = idx,
            startMs = startMs,
            endMs = startMs + durationMs,
            durationMs = durationMs,
            gapBeforeMs = gapBeforeMs,
            stanzaBreakBefore = stanzaBreakBefore,
            isInstrumental = isInst,
            sectionLabel = line.sectionLabel.trim(),
            displayNumber = runningDisplayNum.coerceAtLeast(1),
            wordSpans = spans
        )
    }
}

private fun estimateNaturalReadingDurationMs(text: String): Long {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return 2200L
    val charFactor = trimmed.length * 88L
    return charFactor.coerceIn(2200L, 6800L)
}

private fun buildWeightedWordSpans(
    line: LyricLine,
    lineStartMs: Long,
    lineEndMs: Long
): List<WeightedWordSpan> {
    val totalDuration = (lineEndMs - lineStartMs).coerceAtLeast(450L)

    // Path A: Native syllable/word timings from Enhanced LRC or TTML
    if (line.words.isNotEmpty()) {
        val rawWords: List<LyricWord> = line.words.filter { it.text.isNotEmpty() }
        if (rawWords.isNotEmpty()) {
            return rawWords.mapIndexed { idx, word ->
                val wStart = word.timestampMs.coerceAtLeast(lineStartMs)
                val nextStart = rawWords.getOrNull(idx + 1)?.timestampMs
                val wEnd = when {
                    word.endTimestampMs > wStart -> word.endTimestampMs
                    nextStart != null && nextStart > wStart -> nextStart
                    else -> lineEndMs
                }.coerceAtMost(lineEndMs).coerceAtLeast(wStart + 80L)

                val startFrac = ((wStart - lineStartMs).toFloat() / totalDuration.toFloat()).coerceIn(0f, 0.99f)
                val endFrac = ((wEnd - lineStartMs).toFloat() / totalDuration.toFloat()).coerceIn(startFrac + 0.01f, 1f)
                val hasExplicitSpace = word.text.endsWith(" ")
                val needsAutoSpace = !hasExplicitSpace &&
                    idx < rawWords.lastIndex &&
                    !isCjkLikeChar(word.text.last()) &&
                    !isCjkLikeChar(rawWords[idx + 1].text.firstOrNull() ?: ' ')

                WeightedWordSpan(
                    text = word.text,
                    trailingSpace = if (needsAutoSpace) " " else "",
                    startFraction = startFrac,
                    endFraction = endFrac,
                    startMs = wStart,
                    endMs = wEnd,
                    hasExplicitTiming = true
                )
            }
        }
    }

    // Path B: Intelligent phonetic segmentation for line-synced LRC (supports Latin, Cyrillic, Arabic, Hangul, CJK)
    val cleanText = line.text.trim()
    if (cleanText.isEmpty()) return emptyList()

    val tokens = tokenizeLineForKaraokeSweep(cleanText)
    if (tokens.isEmpty()) return emptyList()

    val weights = FloatArray(tokens.size)
    var weightSum = 0f
    tokens.forEachIndexed { idx, pair ->
        val tokenText = pair.first
        val baseLen = tokenText.length.coerceAtLeast(1).toFloat()
        val cjkBonus = if (tokenText.any { isCjkLikeChar(it) }) 1.35f else 1.0f
        val punctuationPause = when {
            tokenText.endsWith(",") || tokenText.endsWith(";") -> 1.25f
            tokenText.endsWith(".") || tokenText.endsWith("!") || tokenText.endsWith("?") -> 1.45f
            else -> 1.0f
        }
        val vowelWeight = 0.72f + (baseLen.pow(0.82f) * 0.42f * cjkBonus)
        val finalWeight = (vowelWeight * punctuationPause).coerceIn(0.6f, 8.5f)
        weights[idx] = finalWeight
        weightSum += finalWeight
    }
    if (weightSum <= 0.001f) weightSum = 1f

    // Reserve a tiny natural release tail (6%) so final word finishes before line transitions
    val activeSpanFrac = 0.94f
    var cursor = 0f
    return tokens.mapIndexed { idx, (wordText, trailing) ->
        val slice = (weights[idx] / weightSum) * activeSpanFrac
        val startFrac = cursor.coerceIn(0f, 0.98f)
        val endFrac = (cursor + slice).coerceIn(startFrac + 0.015f, 1f)
        cursor += slice
        val wStartMs = lineStartMs + (totalDuration * startFrac).toLong()
        val wEndMs = lineStartMs + (totalDuration * endFrac).toLong()
        WeightedWordSpan(
            text = wordText,
            trailingSpace = trailing,
            startFraction = startFrac,
            endFraction = endFrac,
            startMs = wStartMs,
            endMs = wEndMs,
            hasExplicitTiming = false
        )
    }
}

private fun tokenizeLineForKaraokeSweep(text: String): List<Pair<String, String>> {
    val result = ArrayList<Pair<String, String>>(16)
    val sb = StringBuilder()
    var i = 0
    while (i < text.length) {
        val ch = text[i]
        when {
            ch.isWhitespace() -> {
                if (sb.isNotEmpty()) {
                    result.add(sb.toString() to " ")
                    sb.setLength(0)
                }
            }
            isCjkLikeChar(ch) -> {
                if (sb.isNotEmpty()) {
                    result.add(sb.toString() to "")
                    sb.setLength(0)
                }
                // Group 1-2 CJK glyphs cleanly for fluid character sweep
                val glyph = StringBuilder().append(ch)
                if (i + 1 < text.length && text[i + 1] in "、。！？，；：」』）") {
                    i++
                    glyph.append(text[i])
                }
                result.add(glyph.toString() to "")
            }
            else -> sb.append(ch)
        }
        i++
    }
    if (sb.isNotEmpty()) {
        result.add(sb.toString() to "")
    }
    // Trim trailing space on very last token
    if (result.isNotEmpty() && result.last().second.isNotEmpty()) {
        val last = result.removeAt(result.lastIndex)
        result.add(last.first to "")
    }
    return result
}

private fun isCjkLikeChar(ch: Char): Boolean {
    val code = ch.code
    return (code in 0x3040..0x30FF) || // Hiragana & Katakana
        (code in 0x4E00..0x9FFF) || // CJK Unified Ideographs
        (code in 0x3400..0x4DBF) || // CJK Extension A
        (code in 0xAC00..0xD7AF)    // Hangul Syllables
}

private fun resolveActiveLyricIndex(metadata: List<StructuralLineMeta>, positionMs: Long): Int {
    if (metadata.isEmpty()) return -1
    val effectivePos = positionMs + ACTIVE_LEAD_ANTICIPATION_MS
    if (effectivePos < metadata.first().startMs) {
        return -1
    }
    var low = 0
    var high = metadata.lastIndex
    var match = 0
    while (low <= high) {
        val mid = (low + high) ushr 1
        if (metadata[mid].startMs <= effectivePos) {
            match = mid
            low = mid + 1
        } else {
            high = mid - 1
        }
    }
    return match
}

private fun computeLineProgressFraction(
    meta: StructuralLineMeta,
    positionMs: Long,
    isActive: Boolean,
    isPast: Boolean
): Float {
    if (isPast) return 1f
    if (!isActive) return 0f
    val elapsed = (positionMs - meta.startMs).toFloat()
    val dur = meta.durationMs.coerceAtLeast(350L).toFloat()
    return (elapsed / dur).coerceIn(0f, 1f)
}

private fun computeInterludeState(
    metadata: List<StructuralLineMeta>,
    activeIndex: Int,
    positionMs: Long
): InterludeDisplayState {
    if (metadata.isEmpty()) {
        return InterludeDisplayState(false, -1, 0f, 0L, 0L)
    }

    // Case 1: Intro instrumental gap before the first vocal line
    val first = metadata.first()
    if (activeIndex < 0 && first.startMs >= INTERLUDE_MIN_GAP_MS && positionMs < first.startMs - 250L) {
        val total = first.startMs.coerceAtLeast(1000L)
        val prog = (positionMs.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        val rem = (first.startMs - positionMs).coerceAtLeast(0L)
        return InterludeDisplayState(
            isActive = true,
            beforeLineIndex = 0,
            progress = prog,
            remainingMs = rem,
            totalGapMs = total
        )
    }

    // Case 2: Mid-song instrumental break after current active line finishes and before next line starts
    if (activeIndex in 0 until metadata.lastIndex) {
        val current = metadata[activeIndex]
        val next = metadata[activeIndex + 1]
        val gapStart = if (current.isInstrumental) current.startMs else current.endMs
        val gapTotal = next.startMs - gapStart
        if (gapTotal >= INTERLUDE_MIN_GAP_MS && positionMs >= gapStart && positionMs < next.startMs - 200L) {
            val prog = ((positionMs - gapStart).toFloat() / gapTotal.toFloat()).coerceIn(0f, 1f)
            val rem = (next.startMs - positionMs).coerceAtLeast(0L)
            return InterludeDisplayState(
                isActive = true,
                beforeLineIndex = activeIndex + 1,
                progress = prog,
                remainingMs = rem,
                totalGapMs = gapTotal
            )
        }
    }

    // Case 3: Current line itself is explicitly marked instrumental with duration >= 4.5s
    if (activeIndex in metadata.indices) {
        val current = metadata[activeIndex]
        if (current.isInstrumental && current.durationMs >= INTERLUDE_MIN_GAP_MS && positionMs < current.endMs - 150L) {
            val prog = ((positionMs - current.startMs).toFloat() / current.durationMs.toFloat()).coerceIn(0f, 1f)
            val rem = (current.endMs - positionMs).coerceAtLeast(0L)
            return InterludeDisplayState(
                isActive = true,
                beforeLineIndex = activeIndex,
                progress = prog,
                remainingMs = rem,
                totalGapMs = current.durationMs
            )
        }
    }

    return InterludeDisplayState(false, -1, 0f, 0L, 0L)
}

private fun formatLyricTimecode(ms: Long, includeTenths: Boolean = false): String {
    val safeMs = ms.coerceAtLeast(0L)
    val totalSec = safeMs / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return if (includeTenths) {
        val tenths = (safeMs % 1000L) / 100L
        String.format(Locale.US, "%02d:%02d.%d", mins, secs, tenths)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

private fun resolveTranslationText(
    index: Int,
    line: LyricLine,
    translatedByIndex: Map<Int, String>
): String {
    val fromMap = translatedByIndex[index]?.trim().orEmpty()
    val raw = fromMap.ifBlank { line.translation.trim() }
    if (raw.isBlank() || raw == "__KEEP_ENGLISH__") return ""
    if (raw.equals(line.text.trim(), ignoreCase = true)) return ""
    return raw
}

private fun resolveRomanizationText(
    index: Int,
    line: LyricLine,
    romanizedByIndex: Map<Int, String>
): String {
    val raw = romanizedByIndex[index]?.trim().orEmpty()
    if (raw.isBlank()) return ""
    if (raw.equals(line.text.trim(), ignoreCase = true)) return ""
    return raw
}

private fun buildProgressiveWordAnnotatedString(
    spans: List<WeightedWordSpan>,
    fallbackText: String,
    progress: Float,
    sungColor: Color,
    leadColor: Color,
    unsungColor: Color,
    activeWeight: FontWeight = FontWeight.ExtraBold,
    unsungWeight: FontWeight = FontWeight.SemiBold,
    leadShadow: Shadow? = null
): AnnotatedString {
    if (spans.isEmpty()) {
        return buildAnnotatedString {
            withStyle(SpanStyle(color = lerp(unsungColor, sungColor, progress.coerceIn(0f, 1f)), fontWeight = activeWeight)) {
                append(fallbackText)
            }
        }
    }
    val clampedProgress = progress.coerceIn(0f, 1f)
    return buildAnnotatedString {
        spans.forEach { span ->
            val spanWidth = (span.endFraction - span.startFraction).coerceAtLeast(0.01f)
            val localProg = ((clampedProgress - span.startFraction) / spanWidth).coerceIn(0f, 1f)
            val wordColor = when {
                localProg >= 0.96f -> sungColor
                localProg > 0.02f -> {
                    // Smooth optical sweep through lead accent highlight into full sung ink
                    val eased = smoothStep(localProg)
                    if (eased < 0.5f) {
                        lerp(unsungColor, leadColor, eased * 2f)
                    } else {
                        lerp(leadColor, sungColor, (eased - 0.5f) * 2f)
                    }
                }
                else -> unsungColor
            }
            val weight = if (localProg > 0.15f) activeWeight else unsungWeight
            val shadow = if (localProg in 0.05f..0.95f) leadShadow else null

            withStyle(SpanStyle(color = wordColor, fontWeight = weight, shadow = shadow)) {
                append(span.text)
            }
            if (span.trailingSpace.isNotEmpty()) {
                withStyle(SpanStyle(color = wordColor, fontWeight = weight)) {
                    append(span.trailingSpace)
                }
            }
        }
    }
}

private fun smoothStep(x: Float): Float {
    val t = x.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private fun contrastRatio(a: Color, b: Color): Float {
    val l1 = max(a.luminance(), b.luminance())
    val l2 = min(a.luminance(), b.luminance())
    return (l1 + 0.05f) / (l2 + 0.05f)
}

private fun pickHighContrastInk(background: Color, preferDark: Color = Color(0xFF0E1015), preferLight: Color = Color(0xFFF9F9F6)): Color {
    val darkContrast = contrastRatio(background, preferDark)
    val lightContrast = contrastRatio(background, preferLight)
    return if (darkContrast >= lightContrast) preferDark else preferLight
}

private fun ensureReadableOn(foreground: Color, background: Color, minRatio: Float = 4.6f): Color {
    if (contrastRatio(foreground, background) >= minRatio) return foreground
    val target = pickHighContrastInk(background)
    var best = foreground
    for (step in 1..10) {
        val candidate = lerp(foreground, target, step / 10f)
        best = candidate
        if (contrastRatio(candidate, background) >= minRatio) return candidate
    }
    return best
}

private fun buildStageLyricsPalette(
    theme: BounzeStageLyricsTheme,
    accent: Color,
    isDarkStage: Boolean,
    tokens: OrngThemeTokens
): StageLyricsPalette {
    val safeAccent = if (accent.alpha < 0.5f) tokens.palette.accent else accent.copy(alpha = 1f)
    return when (theme) {
        BounzeStageLyricsTheme.LIQUID_DEPTH -> {
            if (isDarkStage) {
                val bgTop = lerp(Color(0xFF0A0D16), safeAccent, 0.12f)
                val bgBottom = lerp(Color(0xFF06070D), safeAccent, 0.06f)
                val readableAccent = ensureReadableOn(safeAccent, bgTop, 4.2f)
                StageLyricsPalette(
                    backdropTop = bgTop,
                    backdropBottom = bgBottom,
                    surfaceCard = Color(0xFF141926),
                    surfaceElevated = Color(0xFF1C2334),
                    primaryInk = Color(0xFFFBFCFF),
                    secondaryInk = Color(0xFFD5DDF0),
                    mutedInk = Color(0xFF9AA6C2),
                    accent = readableAccent,
                    accentSecondary = lerp(readableAccent, Color(0xFF8BE9FF), 0.35f),
                    onAccent = pickHighContrastInk(readableAccent),
                    ruleColor = Color(0xFF2D364D),
                    scrimColor = bgBottom,
                    glowColor = safeAccent,
                    highlightFill = safeAccent.copy(alpha = 0.18f),
                    onHighlightInk = Color(0xFFFFFFFF),
                    isDark = true
                )
            } else {
                val bgTop = lerp(Color(0xFFF6F7FB), safeAccent, 0.08f)
                val bgBottom = lerp(Color(0xFFECEFF6), safeAccent, 0.05f)
                val readableAccent = ensureReadableOn(safeAccent, bgTop, 4.5f)
                StageLyricsPalette(
                    backdropTop = bgTop,
                    backdropBottom = bgBottom,
                    surfaceCard = Color(0xFFFFFFFF),
                    surfaceElevated = Color(0xFFF3F5FA),
                    primaryInk = Color(0xFF0E1220),
                    secondaryInk = Color(0xFF343B4F),
                    mutedInk = Color(0xFF5D667E),
                    accent = readableAccent,
                    accentSecondary = lerp(readableAccent, Color(0xFF2563EB), 0.28f),
                    onAccent = pickHighContrastInk(readableAccent),
                    ruleColor = Color(0xFFD5DBE8),
                    scrimColor = bgBottom,
                    glowColor = safeAccent,
                    highlightFill = safeAccent.copy(alpha = 0.16f),
                    onHighlightInk = Color(0xFF0E1220),
                    isDark = false
                )
            }
        }

        BounzeStageLyricsTheme.VINYL_LINER_NOTES -> {
            if (isDarkStage) {
                // Archival charcoal cotton sleeve paper with warm amber ink ribbon
                val bgTop = Color(0xFF191614)
                val bgBottom = Color(0xFF12100E)
                val warmHighlight = lerp(Color(0xFFD6A456), safeAccent, 0.25f)
                StageLyricsPalette(
                    backdropTop = bgTop,
                    backdropBottom = bgBottom,
                    surfaceCard = Color(0xFF221E1B),
                    surfaceElevated = Color(0xFF2C2723),
                    primaryInk = Color(0xFFF6EFE2),
                    secondaryInk = Color(0xFFD8CCB8),
                    mutedInk = Color(0xFFA69884),
                    accent = ensureReadableOn(warmHighlight, bgTop, 4.8f),
                    accentSecondary = Color(0xFFE7C78C),
                    onAccent = Color(0xFF161310),
                    ruleColor = Color(0xFF3E362E),
                    scrimColor = bgBottom,
                    glowColor = warmHighlight,
                    highlightFill = warmHighlight.copy(alpha = 0.24f),
                    onHighlightInk = Color(0xFFFDF8EE),
                    isDark = true
                )
            } else {
                // Classic cream 12" LP gatefold lyric insert sheet
                val bgTop = Color(0xFFF6EFE1)
                val bgBottom = Color(0xFFECE2CE)
                val highlighterYellow = lerp(Color(0xFFF4D06F), safeAccent, 0.22f)
                val warmInkAccent = ensureReadableOn(lerp(Color(0xFF8B4513), safeAccent, 0.35f), bgTop, 5.0f)
                StageLyricsPalette(
                    backdropTop = bgTop,
                    backdropBottom = bgBottom,
                    surfaceCard = Color(0xFFFAF5E9),
                    surfaceElevated = Color(0xFFEFE6D4),
                    primaryInk = Color(0xFF1B1713),
                    secondaryInk = Color(0xFF3E352B),
                    mutedInk = Color(0xFF6A5E50),
                    accent = warmInkAccent,
                    accentSecondary = Color(0xFFC05621),
                    onAccent = Color(0xFFFFFBF2),
                    ruleColor = Color(0xFFCBBCA3),
                    scrimColor = bgBottom,
                    glowColor = highlighterYellow,
                    highlightFill = highlighterYellow.copy(alpha = 0.56f),
                    onHighlightInk = Color(0xFF16120E),
                    isDark = false
                )
            }
        }

        BounzeStageLyricsTheme.TAPE_JCARD_MONO -> {
            if (isDarkStage) {
                // Matte dark ferric cassette J-Card with warm amber VFD phosphor glow
                val bgTop = Color(0xFF111215)
                val bgBottom = Color(0xFF0A0B0D)
                val phosphorAmber = lerp(Color(0xFFFFB23F), safeAccent, 0.20f)
                val phosphorMint = Color(0xFF64F4AC)
                StageLyricsPalette(
                    backdropTop = bgTop,
                    backdropBottom = bgBottom,
                    surfaceCard = Color(0xFF191B20),
                    surfaceElevated = Color(0xFF22252C),
                    primaryInk = Color(0xFFF3EFE6),
                    secondaryInk = Color(0xFFC8C2B5),
                    mutedInk = Color(0xFF8B8880),
                    accent = ensureReadableOn(phosphorAmber, bgTop, 5.5f),
                    accentSecondary = phosphorMint,
                    onAccent = Color(0xFF12100C),
                    ruleColor = Color(0xFF32363F),
                    scrimColor = bgBottom,
                    glowColor = phosphorAmber,
                    highlightFill = phosphorAmber.copy(alpha = 0.16f),
                    onHighlightInk = Color(0xFFFFE5B4),
                    isDark = true
                )
            } else {
                // Vintage cardstock cassette J-Card insert with burnt orange ledger ink
                val bgTop = Color(0xFFF4F1E8)
                val bgBottom = Color(0xFFE9E4D7)
                val cassetteOrange = ensureReadableOn(lerp(Color(0xFFD9531E), safeAccent, 0.22f), bgTop, 4.8f)
                StageLyricsPalette(
                    backdropTop = bgTop,
                    backdropBottom = bgBottom,
                    surfaceCard = Color(0xFFFAF8F2),
                    surfaceElevated = Color(0xFFEBE6D9),
                    primaryInk = Color(0xFF17181B),
                    secondaryInk = Color(0xFF3B3D42),
                    mutedInk = Color(0xFF676A70),
                    accent = cassetteOrange,
                    accentSecondary = Color(0xFF1B7F5C),
                    onAccent = Color(0xFFFFFBF6),
                    ruleColor = Color(0xFFC7C1B2),
                    scrimColor = bgBottom,
                    glowColor = cassetteOrange,
                    highlightFill = Color(0xFFFFE1B8),
                    onHighlightInk = Color(0xFF1A140F),
                    isDark = false
                )
            }
        }

        BounzeStageLyricsTheme.LCD_DOT_MATRIX -> {
            if (isDarkStage) {
                // Backlit amber/lime VFD hardware matrix display
                val bgTop = Color(0xFF0A140E)
                val bgBottom = Color(0xFF060C08)
                val lcdGlow = lerp(Color(0xFF9DF23A), safeAccent, 0.24f)
                val lcdBarFill = ensureReadableOn(lcdGlow, bgTop, 6.0f)
                StageLyricsPalette(
                    backdropTop = bgTop,
                    backdropBottom = bgBottom,
                    surfaceCard = Color(0xFF101F16),
                    surfaceElevated = Color(0xFF162B1E),
                    primaryInk = Color(0xFFD8F7A8),
                    secondaryInk = Color(0xFFA6D276),
                    mutedInk = Color(0xFF6E9652),
                    accent = lcdBarFill,
                    accentSecondary = Color(0xFFFFC845),
                    onAccent = Color(0xFF08120B),
                    ruleColor = Color(0xFF264532),
                    scrimColor = bgBottom,
                    glowColor = lcdBarFill,
                    highlightFill = lcdBarFill,
                    onHighlightInk = Color(0xFF071109),
                    isDark = true
                )
            } else {
                // Classic olive-sage reflective dot-matrix LCD panel (inverted dark bar on lit sage)
                val bgTop = Color(0xFFCADC9F)
                val bgBottom = Color(0xFFBBD08D)
                val lcdInkDark = Color(0xFF0F2611)
                val lcdInkMuted = Color(0xFF3A5934)
                val lcdHighlightBar = Color(0xFF163518)
                StageLyricsPalette(
                    backdropTop = bgTop,
                    backdropBottom = bgBottom,
                    surfaceCard = Color(0xFFC2D696),
                    surfaceElevated = Color(0xFFB4C886),
                    primaryInk = lcdInkDark,
                    secondaryInk = Color(0xFF244323),
                    mutedInk = lcdInkMuted,
                    accent = lcdHighlightBar,
                    accentSecondary = Color(0xFF2C5E26),
                    onAccent = Color(0xFFDDF0B2),
                    ruleColor = Color(0xFF8AA463),
                    scrimColor = bgBottom,
                    glowColor = Color(0xFF9BBC0F),
                    highlightFill = lcdHighlightBar,
                    onHighlightInk = Color(0xFFE3F5BA),
                    isDark = false
                )
            }
        }

        BounzeStageLyricsTheme.EDITORIAL_MAGAZINE -> {
            if (isDarkStage) {
                val bgTop = Color(0xFF0F1013)
                val bgBottom = Color(0xFF0B0C0F)
                val swissRedAccent = ensureReadableOn(lerp(safeAccent, Color(0xFFFF4D3D), 0.25f), bgTop, 4.8f)
                StageLyricsPalette(
                    backdropTop = bgTop,
                    backdropBottom = bgBottom,
                    surfaceCard = Color(0xFF181A20),
                    surfaceElevated = Color(0xFF22252E),
                    primaryInk = Color(0xFFFCFCFA),
                    secondaryInk = Color(0xFFD5D7DD),
                    mutedInk = Color(0xFF9498A5),
                    accent = swissRedAccent,
                    accentSecondary = Color(0xFFFFD84D),
                    onAccent = pickHighContrastInk(swissRedAccent),
                    ruleColor = Color(0xFF303440),
                    scrimColor = bgBottom,
                    glowColor = swissRedAccent,
                    highlightFill = swissRedAccent.copy(alpha = 0.14f),
                    onHighlightInk = Color(0xFFFFFFFF),
                    isDark = true
                )
            } else {
                val bgTop = Color(0xFFFBFBF7)
                val bgBottom = Color(0xFFF2F1EA)
                val swissInkAccent = ensureReadableOn(lerp(safeAccent, Color(0xFFD92D20), 0.30f), bgTop, 4.8f)
                StageLyricsPalette(
                    backdropTop = bgTop,
                    backdropBottom = bgBottom,
                    surfaceCard = Color(0xFFFFFFFF),
                    surfaceElevated = Color(0xFFF0EFE7),
                    primaryInk = Color(0xFF0D0E12),
                    secondaryInk = Color(0xFF2C2E36),
                    mutedInk = Color(0xFF5D606C),
                    accent = swissInkAccent,
                    accentSecondary = Color(0xFF1D4ED8),
                    onAccent = pickHighContrastInk(swissInkAccent),
                    ruleColor = Color(0xFFD4D2C7),
                    scrimColor = bgBottom,
                    glowColor = swissInkAccent,
                    highlightFill = swissInkAccent.copy(alpha = 0.11f),
                    onHighlightInk = Color(0xFF0D0E12),
                    isDark = false
                )
            }
        }

        BounzeStageLyricsTheme.COLLECTIBLE_HALO -> {
            if (isDarkStage) {
                val bgTop = lerp(Color(0xFF110F1D), safeAccent, 0.10f)
                val bgBottom = lerp(Color(0xFF090812), safeAccent, 0.05f)
                val holoAccent = ensureReadableOn(lerp(safeAccent, Color(0xFFFF9CE6), 0.35f), bgTop, 4.8f)
                StageLyricsPalette(
                    backdropTop = bgTop,
                    backdropBottom = bgBottom,
                    surfaceCard = Color(0xFF1D1A30),
                    surfaceElevated = Color(0xFF272340),
                    primaryInk = Color(0xFFFDFBFF),
                    secondaryInk = Color(0xFFDCD6F2),
                    mutedInk = Color(0xFFA29BC2),
                    accent = holoAccent,
                    accentSecondary = Color(0xFF7BE8FF),
                    onAccent = pickHighContrastInk(holoAccent),
                    ruleColor = Color(0xFF393359),
                    scrimColor = bgBottom,
                    glowColor = holoAccent,
                    highlightFill = Color(0xFF262140).copy(alpha = 0.84f),
                    onHighlightInk = Color(0xFFFFFFFF),
                    isDark = true
                )
            } else {
                val bgTop = lerp(Color(0xFFF9F5FF), safeAccent, 0.07f)
                val bgBottom = lerp(Color(0xFFF1ECFB), safeAccent, 0.05f)
                val holoAccent = ensureReadableOn(lerp(safeAccent, Color(0xFF9333EA), 0.32f), bgTop, 4.8f)
                StageLyricsPalette(
                    backdropTop = bgTop,
                    backdropBottom = bgBottom,
                    surfaceCard = Color(0xFFFFFFFF),
                    surfaceElevated = Color(0xFFF4EFFD),
                    primaryInk = Color(0xFF161124),
                    secondaryInk = Color(0xFF3B3252),
                    mutedInk = Color(0xFF6B6285),
                    accent = holoAccent,
                    accentSecondary = Color(0xFF0284C7),
                    onAccent = Color(0xFFFFFFFF),
                    ruleColor = Color(0xFFDDD4F2),
                    scrimColor = bgBottom,
                    glowColor = holoAccent,
                    highlightFill = Color(0xFFFFFFFF).copy(alpha = 0.86f),
                    onHighlightInk = Color(0xFF161124),
                    isDark = false
                )
            }
        }

        BounzeStageLyricsTheme.STAGE_TELEPROMPTER -> {
            if (isDarkStage) {
                val bgTop = Color(0xFF07080C)
                val bgBottom = Color(0xFF040508)
                val stageAccent = ensureReadableOn(safeAccent, bgTop, 5.2f)
                StageLyricsPalette(
                    backdropTop = bgTop,
                    backdropBottom = bgBottom,
                    surfaceCard = Color(0xFF12151E),
                    surfaceElevated = Color(0xFF1A1F2C),
                    primaryInk = Color(0xFFFFFFFF),
                    secondaryInk = Color(0xFFD6DCE8),
                    mutedInk = Color(0xFF8B95AA),
                    accent = stageAccent,
                    accentSecondary = Color(0xFF00F0FF),
                    onAccent = pickHighContrastInk(stageAccent),
                    ruleColor = Color(0xFF283042),
                    scrimColor = bgBottom,
                    glowColor = stageAccent,
                    highlightFill = stageAccent.copy(alpha = 0.16f),
                    onHighlightInk = Color(0xFFFFFFFF),
                    isDark = true
                )
            } else {
                val bgTop = Color(0xFFF3F5F9)
                val bgBottom = Color(0xFFE7EBF3)
                val stageAccent = ensureReadableOn(safeAccent, bgTop, 5.0f)
                StageLyricsPalette(
                    backdropTop = bgTop,
                    backdropBottom = bgBottom,
                    surfaceCard = Color(0xFFFFFFFF),
                    surfaceElevated = Color(0xFFEEF1F8),
                    primaryInk = Color(0xFF0A0D14),
                    secondaryInk = Color(0xFF2A3142),
                    mutedInk = Color(0xFF5A6378),
                    accent = stageAccent,
                    accentSecondary = Color(0xFF0369A1),
                    onAccent = pickHighContrastInk(stageAccent),
                    ruleColor = Color(0xFFCFD6E4),
                    scrimColor = bgBottom,
                    glowColor = stageAccent,
                    highlightFill = stageAccent.copy(alpha = 0.14f),
                    onHighlightInk = Color(0xFF0A0D14),
                    isDark = false
                )
            }
        }
    }
}

// =================================================================================================
// SECTION 3: USER-SCROLL PAUSE GUARD, SYNC PILL, EDGE SCRIMS & INTERACTION PRIMITIVES
// =================================================================================================

private class SyncedLyricsScrollController(
    val isUserBrowsing: Boolean,
    val remainingPauseFraction: Float,
    val snapBackToActive: () -> Unit,
    val resumeAutoSyncImmediately: () -> Unit
)

@Composable
private fun rememberSyncedLyricsScrollController(
    listState: LazyListState,
    activeIndex: Int,
    lineCount: Int,
    viewportHeightDp: Dp,
    focusAnchorFraction: Float,
    steppedSnap: Boolean
): SyncedLyricsScrollController {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var isProgrammaticScroll by remember { mutableStateOf(false) }
    var isUserBrowsing by remember { mutableStateOf(false) }
    var pauseUntilMs by remember { mutableLongStateOf(0L) }
    var remainingFraction by remember { mutableFloatStateOf(0f) }

    val anchorOffsetPx = remember(viewportHeightDp, focusAnchorFraction, density) {
        with(density) { -(viewportHeightDp * focusAnchorFraction).roundToPx() }
    }

    // Detect user-initiated scrolling on LazyListState
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { scrolling ->
                if (scrolling && !isProgrammaticScroll) {
                    isUserBrowsing = true
                    pauseUntilMs = System.currentTimeMillis() + USER_SCROLL_PAUSE_MS
                    remainingFraction = 1f
                } else if (!scrolling && isUserBrowsing) {
                    // Restart 4.5-second hold timer from the moment the user lifts their finger
                    pauseUntilMs = System.currentTimeMillis() + USER_SCROLL_PAUSE_MS
                    remainingFraction = 1f
                }
            }
    }

    // Countdown timer while user browsing is active
    LaunchedEffect(isUserBrowsing, pauseUntilMs) {
        if (!isUserBrowsing) {
            remainingFraction = 0f
            return@LaunchedEffect
        }
        while (isUserBrowsing) {
            val now = System.currentTimeMillis()
            val left = pauseUntilMs - now
            if (left <= 0L && !listState.isScrollInProgress) {
                isUserBrowsing = false
                remainingFraction = 0f
                break
            }
            remainingFraction = (left.toFloat() / USER_SCROLL_PAUSE_MS.toFloat()).coerceIn(0f, 1f)
            delay(80L)
        }
    }

    // Auto-scroll to active lyric line whenever activeIndex advances and user isn't browsing
    LaunchedEffect(activeIndex, isUserBrowsing, lineCount, anchorOffsetPx, steppedSnap) {
        if (isUserBrowsing || activeIndex !in 0 until lineCount) return@LaunchedEffect
        isProgrammaticScroll = true
        try {
            if (steppedSnap) {
                listState.scrollToItem(index = activeIndex, scrollOffset = anchorOffsetPx)
            } else {
                listState.animateScrollToItem(index = activeIndex, scrollOffset = anchorOffsetPx)
            }
        } catch (_: Throwable) {
            // Ignore cancellation when activeIndex updates rapidly during scrub
        } finally {
            isProgrammaticScroll = false
        }
    }

    val snapBack: () -> Unit = {
        isUserBrowsing = false
        remainingFraction = 0f
        if (activeIndex in 0 until lineCount) {
            scope.launch {
                isProgrammaticScroll = true
                try {
                    listState.animateScrollToItem(index = activeIndex, scrollOffset = anchorOffsetPx)
                } finally {
                    isProgrammaticScroll = false
                }
            }
        }
    }

    val resumeImmediate: () -> Unit = {
        isUserBrowsing = false
        remainingFraction = 0f
    }

    return SyncedLyricsScrollController(
        isUserBrowsing = isUserBrowsing,
        remainingPauseFraction = remainingFraction,
        snapBackToActive = snapBack,
        resumeAutoSyncImmediately = resumeImmediate
    )
}

@Composable
private fun StageSyncReturnPill(
    theme: BounzeStageLyricsTheme,
    palette: StageLyricsPalette,
    tokens: OrngThemeTokens,
    remainingFraction: Float,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val shape = when (theme) {
        BounzeStageLyricsTheme.LCD_DOT_MATRIX,
        BounzeStageLyricsTheme.TAPE_JCARD_MONO,
        BounzeStageLyricsTheme.EDITORIAL_MAGAZINE -> RoundedCornerShape(8.dp)
        BounzeStageLyricsTheme.VINYL_LINER_NOTES -> RoundedCornerShape(10.dp)
        else -> CircleShape
    }
    val labelText = when (theme) {
        BounzeStageLyricsTheme.LCD_DOT_MATRIX -> "SYNC"
        BounzeStageLyricsTheme.TAPE_JCARD_MONO -> "[SYNC]"
        BounzeStageLyricsTheme.STAGE_TELEPROMPTER -> "LIVE SYNC"
        else -> "Sync"
    }
    val labelFont = when (theme) {
        BounzeStageLyricsTheme.LCD_DOT_MATRIX,
        BounzeStageLyricsTheme.TAPE_JCARD_MONO -> tokens.monoFont
        BounzeStageLyricsTheme.VINYL_LINER_NOTES -> FontFamily.Serif
        else -> tokens.displayFont
    }
    val bgColor = when (theme) {
        BounzeStageLyricsTheme.LCD_DOT_MATRIX -> palette.highlightFill
        else -> palette.accent
    }
    val fgColor = when (theme) {
        BounzeStageLyricsTheme.LCD_DOT_MATRIX -> palette.onHighlightInk
        else -> palette.onAccent
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        modifier = Modifier
            .clip(shape)
            .background(bgColor)
            .border(1.4.dp, fgColor.copy(alpha = 0.25f), shape)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 13.dp, vertical = 8.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(18.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokePx = 2.dp.toPx()
                drawArc(
                    color = fgColor.copy(alpha = 0.24f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokePx)
                )
                drawArc(
                    color = fgColor,
                    startAngle = -90f,
                    sweepAngle = 360f * remainingFraction.coerceIn(0f, 1f),
                    useCenter = false,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "Sync to active lyric",
                tint = fgColor,
                modifier = Modifier.size(11.dp)
            )
        }
        Text(
            text = labelText,
            color = fgColor,
            fontFamily = labelFont,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = if (theme == BounzeStageLyricsTheme.LCD_DOT_MATRIX || theme == BounzeStageLyricsTheme.TAPE_JCARD_MONO) 1.sp else 0.3.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StageEdgeFadeScrims(
    topColor: Color,
    bottomColor: Color,
    topHeight: Dp = 44.dp,
    bottomHeight: Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(topHeight)
                .background(
                    Brush.verticalGradient(
                        0.0f to topColor.copy(alpha = 0.96f),
                        0.45f to topColor.copy(alpha = 0.62f),
                        1.0f to Color.Transparent
                    )
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(bottomHeight)
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.55f to bottomColor.copy(alpha = 0.72f),
                        1.0f to bottomColor.copy(alpha = 0.98f)
                    )
                )
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.stageLyricTapTarget(
    onTap: () -> Unit,
    onLongPress: () -> Unit
): Modifier {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    return this.combinedClickable(
        interactionSource = interactionSource,
        indication = null,
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onTap()
        },
        onLongClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onLongPress()
        }
    )
}

@Composable
private fun StageEmptyLyricsCard(
    theme: BounzeStageLyricsTheme,
    palette: StageLyricsPalette,
    tokens: OrngThemeTokens,
    metrics: StageViewportMetrics,
    clockPhase: Float,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .background(Brush.verticalGradient(listOf(palette.backdropTop, palette.backdropBottom)))
            .padding(metrics.horizontalPadding)
    ) {
        val cardShape = when (theme) {
            BounzeStageLyricsTheme.LCD_DOT_MATRIX,
            BounzeStageLyricsTheme.EDITORIAL_MAGAZINE -> RoundedCornerShape(10.dp)
            BounzeStageLyricsTheme.TAPE_JCARD_MONO -> RoundedCornerShape(12.dp)
            else -> RoundedCornerShape(22.dp)
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .widthIn(max = 360.dp)
                .clip(cardShape)
                .background(palette.surfaceCard.copy(alpha = 0.92f))
                .border(1.4.dp, palette.ruleColor, cardShape)
                .padding(horizontal = 24.dp, vertical = 26.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(palette.accent.copy(alpha = 0.16f))
                    .border(1.2.dp, palette.accent.copy(alpha = 0.5f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer {
                            translationY = sin(clockPhase * 2.2f) * 2.5f
                        }
                )
            }
            Text(
                text = when (theme) {
                    BounzeStageLyricsTheme.VINYL_LINER_NOTES -> "Liner Notes Pending"
                    BounzeStageLyricsTheme.TAPE_JCARD_MONO -> "NO TIMED LYRIC TRACK"
                    BounzeStageLyricsTheme.LCD_DOT_MATRIX -> "NO SYNCED DATA"
                    BounzeStageLyricsTheme.EDITORIAL_MAGAZINE -> "INSTRUMENTAL EDITION"
                    BounzeStageLyricsTheme.COLLECTIBLE_HALO -> "Quiet Instrumental"
                    BounzeStageLyricsTheme.STAGE_TELEPROMPTER -> "NO CUE SHEET LOADED"
                    else -> "No Synced Lyrics"
                },
                color = palette.primaryInk,
                fontFamily = when (theme) {
                    BounzeStageLyricsTheme.VINYL_LINER_NOTES -> FontFamily.Serif
                    BounzeStageLyricsTheme.TAPE_JCARD_MONO,
                    BounzeStageLyricsTheme.LCD_DOT_MATRIX -> tokens.monoFont
                    else -> tokens.displayFont
                },
                fontSize = (18f * metrics.fontScaleFactor).sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Timed lyrics will lock onto the ${theme.label} stage as soon as a synced track is ready.",
                color = palette.mutedInk,
                fontFamily = tokens.bodyFont,
                fontSize = (12.5f * metrics.fontScaleFactor).sp,
                lineHeight = (18f * metrics.fontScaleFactor).sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

// =================================================================================================
// SECTION 4: THEME 1 — LIQUID DEPTH (FLUID OPTICAL DEPTH, WORD SWEEP & INTERLUDE ORBS)
// =================================================================================================

@Composable
private fun LiquidDepthLyricsStage(ctx: StageLyricsRenderContext) {
    val pal = ctx.palette
    val metrics = ctx.metrics

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(pal.backdropTop, pal.backdropBottom)))
    ) {
        // Ambient drifting radial optical aura anchored around the reading focal zone
        LiquidDepthAmbientAuraCanvas(
            accentColor = pal.glowColor,
            secondaryColor = pal.accentSecondary,
            isDark = pal.isDark,
            clockPhase = ctx.clockPhase,
            smoothEnergy = ctx.smoothEnergy,
            smoothBeat = ctx.smoothBeat,
            modifier = Modifier.fillMaxSize()
        )

        LazyColumn(
            state = ctx.listState,
            contentPadding = PaddingValues(
                start = metrics.horizontalPadding,
                end = metrics.horizontalPadding,
                top = metrics.topViewportPad,
                bottom = metrics.bottomViewportPad
            ),
            verticalArrangement = Arrangement.spacedBy((22f * metrics.lineSpacingScale).dp),
            modifier = Modifier.fillMaxSize()
        ) {
            itemsIndexed(
                items = ctx.lines,
                key = { idx, line -> "liq_${idx}_${line.timestampMs}" }
            ) { idx, line ->
                val meta = ctx.metadata[idx]
                val isActive = idx == ctx.activeIndex
                val isPast = ctx.activeIndex >= 0 && idx < ctx.activeIndex
                val dist = if (ctx.activeIndex < 0) idx else abs(idx - ctx.activeIndex)

                val romanized = resolveRomanizationText(idx, line, ctx.romanizedByIndex)
                val translated = resolveTranslationText(idx, line, ctx.translatedByIndex)

                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Render 3-dot liquid interlude pulse directly before the upcoming line during gaps >= 4.5s
                    if (ctx.interlude.isActive && ctx.interlude.beforeLineIndex == idx) {
                        LiquidInterludeDotsRow(
                            progress = ctx.interlude.progress,
                            remainingMs = ctx.interlude.remainingMs,
                            isPlaying = ctx.isPlaying,
                            clockPhase = ctx.clockPhase,
                            smoothBeat = ctx.smoothBeat,
                            palette = pal,
                            tokens = ctx.tokens
                        )
                    }

                    // Subtle stanza breather gap when a new verse/chorus starts
                    if (meta.stanzaBreakBefore && idx > 0) {
                        LiquidStanzaDivider(
                            sectionLabel = meta.sectionLabel,
                            palette = pal,
                            tokens = ctx.tokens
                        )
                    }

                    if (!meta.isInstrumental) {
                        LiquidDepthLyricRow(
                            line = line,
                            meta = meta,
                            romanized = romanized,
                            translated = translated,
                            isActive = isActive,
                            isPast = isPast,
                            distance = dist,
                            positionMs = ctx.positionMs,
                            clockPhase = ctx.clockPhase,
                            smoothBeat = ctx.smoothBeat,
                            smoothEnergy = ctx.smoothEnergy,
                            palette = pal,
                            metrics = metrics,
                            tokens = ctx.tokens,
                            onTap = { ctx.onSeekToMs(meta.startMs) },
                            onLongPress = { ctx.onLongPressLine(idx, line) }
                        )
                    }
                }
            }
        }

        StageEdgeFadeScrims(
            topColor = pal.backdropTop,
            bottomColor = pal.scrimColor,
            topHeight = 46.dp,
            bottomHeight = 76.dp
        )
    }
}

@Composable
private fun LiquidDepthAmbientAuraCanvas(
    accentColor: Color,
    secondaryColor: Color,
    isDark: Boolean,
    clockPhase: Float,
    smoothEnergy: Float,
    smoothBeat: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        // Primary optical lobe anchored near the golden vocal reading band (y ~ 36%)
        val primaryX = w * (0.34f + sin(clockPhase * 0.42f) * 0.10f)
        val primaryY = h * (0.37f + cos(clockPhase * 0.31f) * 0.04f)
        val primaryRadius = (min(w, h) * (0.62f + smoothEnergy * 0.14f + smoothBeat * 0.06f)).coerceAtLeast(60f)
        val primaryAlpha = if (isDark) (0.20f + smoothEnergy * 0.12f) else (0.14f + smoothEnergy * 0.08f)

        drawCircle(
            brush = Brush.radialGradient(
                0.0f to accentColor.copy(alpha = primaryAlpha),
                0.48f to accentColor.copy(alpha = primaryAlpha * 0.42f),
                1.0f to Color.Transparent,
                center = Offset(primaryX, primaryY),
                radius = primaryRadius
            ),
            radius = primaryRadius,
            center = Offset(primaryX, primaryY)
        )

        // Secondary drifting counter-lobe for fluid depth parallax
        val secondaryX = w * (0.76f + cos(clockPhase * 0.36f) * 0.09f)
        val secondaryY = h * (0.64f + sin(clockPhase * 0.27f) * 0.06f)
        val secondaryRadius = (min(w, h) * (0.48f + smoothEnergy * 0.10f)).coerceAtLeast(50f)
        val secondaryAlpha = if (isDark) (0.12f + smoothBeat * 0.07f) else (0.09f + smoothBeat * 0.04f)

        drawCircle(
            brush = Brush.radialGradient(
                0.0f to secondaryColor.copy(alpha = secondaryAlpha),
                0.55f to secondaryColor.copy(alpha = secondaryAlpha * 0.30f),
                1.0f to Color.Transparent,
                center = Offset(secondaryX, secondaryY),
                radius = secondaryRadius
            ),
            radius = secondaryRadius,
            center = Offset(secondaryX, secondaryY)
        )
    }
}

@Composable
private fun LiquidStanzaDivider(
    sectionLabel: String,
    palette: StageLyricsPalette,
    tokens: OrngThemeTokens
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .width(24.dp)
                .height(2.dp)
                .clip(CircleShape)
                .background(palette.accent.copy(alpha = 0.48f))
        )
        if (sectionLabel.isNotBlank()) {
            Text(
                text = sectionLabel.uppercase(Locale.US),
                color = palette.mutedInk.copy(alpha = 0.78f),
                fontFamily = tokens.monoFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun LiquidInterludeDotsRow(
    progress: Float,
    remainingMs: Long,
    isPlaying: Boolean,
    clockPhase: Float,
    smoothBeat: Float,
    palette: StageLyricsPalette,
    tokens: OrngThemeTokens
) {
    val remSec = ceil(remainingMs / 1000.0).toInt().coerceAtLeast(1)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Canvas(
            modifier = Modifier
                .width(68.dp)
                .height(26.dp)
        ) {
            val cy = size.height * 0.5f
            val dotSpacing = 20.dp.toPx()
            val startX = 11.dp.toPx()
            val baseRadius = 4.6.dp.toPx()

            for (dot in 0 until 3) {
                val dotStart = dot / 3f
                val dotEnd = (dot + 1) / 3f
                val fillFrac = ((progress - dotStart) / (dotEnd - dotStart)).coerceIn(0f, 1f)
                val wave = if (isPlaying) sin(clockPhase * 4.4f - dot * 1.15f) else 0f
                val radius = baseRadius * (0.86f + fillFrac * 0.34f + wave * 0.11f + smoothBeat * 0.10f)
                val x = startX + dot * dotSpacing
                val y = cy + wave * 2.4.dp.toPx()

                // Soft luminous halo behind each active liquid orb
                if (fillFrac > 0.05f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.0f to palette.glowColor.copy(alpha = 0.42f * fillFrac),
                            1.0f to Color.Transparent,
                            center = Offset(x, y),
                            radius = radius * 2.6f
                        ),
                        radius = radius * 2.6f,
                        center = Offset(x, y)
                    )
                }

                val dotColor = lerp(
                    palette.mutedInk.copy(alpha = 0.32f),
                    palette.accent,
                    smoothStep(fillFrac)
                )
                drawCircle(
                    color = dotColor,
                    radius = radius,
                    center = Offset(x, y)
                )
            }
        }

        Text(
            text = "${remSec}s",
            color = palette.mutedInk.copy(alpha = 0.72f),
            fontFamily = tokens.monoFont,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp
        )
    }
}

@Composable
private fun LiquidDepthLyricRow(
    line: LyricLine,
    meta: StructuralLineMeta,
    romanized: String,
    translated: String,
    isActive: Boolean,
    isPast: Boolean,
    distance: Int,
    positionMs: Long,
    clockPhase: Float,
    smoothBeat: Float,
    smoothEnergy: Float,
    palette: StageLyricsPalette,
    metrics: StageViewportMetrics,
    tokens: OrngThemeTokens,
    onTap: () -> Unit,
    onLongPress: () -> Unit
) {
    val lineProgress = computeLineProgressFraction(meta, positionMs, isActive, isPast)

    val targetAlpha = when {
        isActive -> 1.0f
        distance == 1 -> if (isPast) 0.44f else 0.58f
        distance == 2 -> if (isPast) 0.30f else 0.40f
        distance == 3 -> 0.24f
        else -> 0.17f
    }
    val animatedAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "liq_alpha_${meta.index}"
    )

    val targetScale = when {
        isActive -> 1.0f + (smoothBeat * 0.014f)
        distance == 1 -> 0.96f
        else -> 0.93f
    }
    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = 0.74f, stiffness = 260f),
        label = "liq_scale_${meta.index}"
    )

    val activeFontSp = (28.5f * metrics.fontScaleFactor).coerceIn(24f, 32f)
    val inactiveFontSp = (20.5f * metrics.fontScaleFactor).coerceIn(18f, 23f)
    val fontSizeSp by animateFloatAsState(
        targetValue = if (isActive) activeFontSp else inactiveFontSp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 280f),
        label = "liq_fs_${meta.index}"
    )

    val indicatorWidth by animateDpAsState(
        targetValue = if (isActive) 4.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 320f),
        label = "liq_bar_${meta.index}"
    )

    val lineHeightSp = (fontSizeSp * 1.28f).sp
    val sungInk = palette.primaryInk
    val leadInk = lerp(palette.primaryInk, palette.accent, if (palette.isDark) 0.45f else 0.55f)
    val unsungInk = palette.primaryInk.copy(alpha = if (palette.isDark) 0.38f else 0.36f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = animatedAlpha
                scaleX = animatedScale
                scaleY = animatedScale
                transformOrigin = TransformOrigin(0f, 0.5f)
            }
            .stageLyricTapTarget(onTap = onTap, onLongPress = onLongPress)
    ) {
        // Soft radial luminous aura directly behind the active line
        if (isActive) {
            Canvas(
                modifier = Modifier
                    .matchParentSize()
            ) {
                val w = size.width
                val h = size.height
                if (w > 2f && h > 2f) {
                    val sweepX = w * (0.14f + lineProgress * 0.72f)
                    val auraRadius = max(w * 0.58f, h * 1.4f)
                    val auraAlpha = if (palette.isDark) (0.20f + smoothEnergy * 0.12f) else (0.15f + smoothEnergy * 0.08f)
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            0.0f to palette.glowColor.copy(alpha = auraAlpha),
                            0.55f to palette.accentSecondary.copy(alpha = auraAlpha * 0.34f),
                            1.0f to Color.Transparent,
                            center = Offset(sweepX, h * 0.45f),
                            radius = auraRadius
                        ),
                        cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx())
                    )

                    // Subtle liquid wave reflection along bottom edge of active stanza
                    val waveY = h - 2.dp.toPx()
                    val progW = (w * lineProgress).coerceIn(0f, w)
                    if (progW > 4f) {
                        drawLine(
                            brush = Brush.horizontalGradient(
                                0.0f to palette.accent.copy(alpha = 0.05f),
                                0.7f to palette.accent.copy(alpha = 0.52f),
                                1.0f to palette.accentSecondary.copy(alpha = 0.85f)
                            ),
                            start = Offset(10.dp.toPx(), waveY),
                            end = Offset(max(12.dp.toPx(), progW), waveY),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(if (isActive) 12.dp else 0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (isActive) 10.dp else 2.dp,
                    vertical = if (isActive) 10.dp else 4.dp
                )
        ) {
            if (indicatorWidth > 0.5.dp) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .width(indicatorWidth)
                        .height(26.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(palette.accent, palette.accentSecondary)
                            )
                        )
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                // Primary vocal line with progressive word-by-word sweep when active
                if (isActive) {
                    val annotated = remember(meta.wordSpans, line.text, lineProgress, sungInk, leadInk, unsungInk, clockPhase) {
                        val glowShadow = if (palette.isDark) {
                            Shadow(
                                color = palette.glowColor.copy(alpha = 0.55f),
                                offset = Offset.Zero,
                                blurRadius = 14f
                            )
                        } else null
                        buildProgressiveWordAnnotatedString(
                            spans = meta.wordSpans,
                            fallbackText = line.text,
                            progress = lineProgress,
                            sungColor = sungInk,
                            leadColor = leadInk,
                            unsungColor = unsungInk,
                            activeWeight = FontWeight.Black,
                            unsungWeight = FontWeight.Bold,
                            leadShadow = glowShadow
                        )
                    }
                    Text(
                        text = annotated,
                        fontFamily = tokens.displayFont,
                        fontSize = fontSizeSp.sp,
                        lineHeight = lineHeightSp,
                        letterSpacing = (-0.4).sp,
                        textAlign = TextAlign.Start
                    )
                } else {
                    Text(
                        text = line.text,
                        color = if (isPast) palette.secondaryInk else palette.primaryInk,
                        fontFamily = tokens.displayFont,
                        fontSize = fontSizeSp.sp,
                        lineHeight = lineHeightSp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.25).sp,
                        textAlign = TextAlign.Start
                    )
                }

                // Romanization line cleanly separated underneath (zero collision)
                if (romanized.isNotBlank()) {
                    val romSize = (if (isActive) 13.5f else 11.5f) * metrics.fontScaleFactor
                    Text(
                        text = romanized,
                        color = if (isActive) palette.accent.copy(alpha = 0.92f) else palette.mutedInk.copy(alpha = 0.78f),
                        fontFamily = tokens.bodyFont,
                        fontSize = romSize.sp,
                        lineHeight = (romSize * 1.38f).sp,
                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                        letterSpacing = 0.25.sp
                    )
                }

                // Translation line cleanly separated underneath
                if (translated.isNotBlank()) {
                    val trSize = (if (isActive) 15.0f else 12.5f) * metrics.fontScaleFactor
                    Text(
                        text = translated,
                        color = if (isActive) palette.secondaryInk else palette.mutedInk.copy(alpha = 0.74f),
                        fontFamily = tokens.bodyFont,
                        fontSize = trSize.sp,
                        lineHeight = (trSize * 1.42f).sp,
                        fontWeight = if (isActive) FontWeight.Medium else FontWeight.Normal
                    )
                }
            }
        }
    }
}

// =================================================================================================
// SECTION 5: THEME 2 — VINYL LINER NOTES (ARCHIVAL GATEFOLD SHEET, SERIF & STYLUS MARKER)
// =================================================================================================

@Composable
private fun VinylLinerNotesLyricsStage(ctx: StageLyricsRenderContext) {
    val pal = ctx.palette
    val metrics = ctx.metrics
    val currentLineNumber = if (ctx.activeIndex in ctx.metadata.indices) ctx.metadata[ctx.activeIndex].displayNumber else 0
    val totalLines = ctx.metadata.count { !it.isInstrumental }.coerceAtLeast(1)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(pal.backdropTop, pal.backdropBottom)))
    ) {
        // Tactile archival paper cotton-rag texture + thin registration margin rules
        VinylLinerPaperCanvas(
            palette = pal,
            gutterWidthDp = if (metrics.isCompact) 42.dp else 54.dp,
            modifier = Modifier.fillMaxSize()
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // Archival folio top strip with registration stamps
            VinylLinerFolioHeader(
                currentLineNumber = currentLineNumber,
                totalLines = totalLines,
                positionMs = ctx.positionMs,
                isPlaying = ctx.isPlaying,
                clockPhase = ctx.clockPhase,
                palette = pal,
                metrics = metrics,
                tokens = ctx.tokens
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                LazyColumn(
                    state = ctx.listState,
                    contentPadding = PaddingValues(
                        start = metrics.horizontalPadding,
                        end = metrics.horizontalPadding,
                        top = 20.dp,
                        bottom = metrics.bottomViewportPad
                    ),
                    verticalArrangement = Arrangement.spacedBy((18f * metrics.lineSpacingScale).dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(
                        items = ctx.lines,
                        key = { idx, line -> "vnl_${idx}_${line.timestampMs}" }
                    ) { idx, line ->
                        val meta = ctx.metadata[idx]
                        val isActive = idx == ctx.activeIndex
                        val isPast = ctx.activeIndex >= 0 && idx < ctx.activeIndex
                        val dist = if (ctx.activeIndex < 0) idx else abs(idx - ctx.activeIndex)

                        val romanized = resolveRomanizationText(idx, line, ctx.romanizedByIndex)
                        val translated = resolveTranslationText(idx, line, ctx.translatedByIndex)

                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (ctx.interlude.isActive && ctx.interlude.beforeLineIndex == idx) {
                                VinylInterludeOrnament(
                                    progress = ctx.interlude.progress,
                                    remainingMs = ctx.interlude.remainingMs,
                                    isPlaying = ctx.isPlaying,
                                    clockPhase = ctx.clockPhase,
                                    palette = pal,
                                    tokens = ctx.tokens
                                )
                            }

                            if (meta.stanzaBreakBefore && idx > 0) {
                                VinylStanzaRule(
                                    sectionLabel = meta.sectionLabel,
                                    palette = pal,
                                    tokens = ctx.tokens
                                )
                            }

                            if (!meta.isInstrumental) {
                                VinylLinerLyricRow(
                                    line = line,
                                    meta = meta,
                                    romanized = romanized,
                                    translated = translated,
                                    isActive = isActive,
                                    isPast = isPast,
                                    distance = dist,
                                    positionMs = ctx.positionMs,
                                    isPlaying = ctx.isPlaying,
                                    clockPhase = ctx.clockPhase,
                                    smoothBeat = ctx.smoothBeat,
                                    palette = pal,
                                    metrics = metrics,
                                    tokens = ctx.tokens,
                                    onTap = { ctx.onSeekToMs(meta.startMs) },
                                    onLongPress = { ctx.onLongPressLine(idx, line) }
                                )
                            }
                        }
                    }
                }

                StageEdgeFadeScrims(
                    topColor = pal.backdropTop,
                    bottomColor = pal.scrimColor,
                    topHeight = 28.dp,
                    bottomHeight = 68.dp
                )
            }
        }
    }
}

@Composable
private fun VinylLinerPaperCanvas(
    palette: StageLyricsPalette,
    gutterWidthDp: Dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 2f || h <= 2f) return@Canvas

        // Deterministic subtle paper-grain texture dots (zero allocations per frame)
        val grainColor = if (palette.isDark) Color(0xFFFFFFFF).copy(alpha = 0.032f) else Color(0xFF4A3820).copy(alpha = 0.045f)
        val step = 18.dp.toPx()
        var rowIdx = 0
        var y = 6f
        while (y < h) {
            var colIdx = 0
            var x = 8f
            while (x < w) {
                val hash = ((rowIdx * 73856093) xor (colIdx * 19349663)) and 0xFF
                if (hash < 92) {
                    val ox = ((hash and 0x0F) - 8) * 0.7f
                    val oy = (((hash ushr 4) and 0x0F) - 8) * 0.7f
                    val dotR = if (hash < 32) 1.15f else 0.75f
                    drawCircle(
                        color = grainColor,
                        radius = dotR,
                        center = Offset(x + ox, y + oy)
                    )
                }
                x += step
                colIdx++
            }
            y += step
            rowIdx++
        }

        // Crisp archival margin registration rule separating index gutter from lyric sheet
        val marginX = gutterWidthDp.toPx() + 14.dp.toPx()
        drawLine(
            color = palette.ruleColor.copy(alpha = 0.52f),
            start = Offset(marginX, 46.dp.toPx()),
            end = Offset(marginX, h - 18.dp.toPx()),
            strokeWidth = 0.9.dp.toPx()
        )
        // Secondary fine double-rule hair
        drawLine(
            color = palette.ruleColor.copy(alpha = 0.22f),
            start = Offset(marginX + 3.dp.toPx(), 46.dp.toPx()),
            end = Offset(marginX + 3.dp.toPx(), h - 18.dp.toPx()),
            strokeWidth = 0.6.dp.toPx()
        )

        // Corner archival printer registration crosshairs
        val inset = 10.dp.toPx()
        val arm = 6.dp.toPx()
        val regColor = palette.ruleColor.copy(alpha = 0.65f)
        val corners = listOf(
            Offset(inset, inset),
            Offset(w - inset, inset),
            Offset(inset, h - inset),
            Offset(w - inset, h - inset)
        )
        corners.forEach { pt ->
            drawLine(regColor, Offset(pt.x - arm, pt.y), Offset(pt.x + arm, pt.y), 0.9.dp.toPx())
            drawLine(regColor, Offset(pt.x, pt.y - arm), Offset(pt.x, pt.y + arm), 0.9.dp.toPx())
        }
    }
}

@Composable
private fun VinylLinerFolioHeader(
    currentLineNumber: Int,
    totalLines: Int,
    positionMs: Long,
    isPlaying: Boolean,
    clockPhase: Float,
    palette: StageLyricsPalette,
    metrics: StageViewportMetrics,
    tokens: OrngThemeTokens
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = metrics.horizontalPadding)
            .padding(top = 12.dp, bottom = 6.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Mini rotating LP center-spindle glyph
                Canvas(modifier = Modifier.size(16.dp)) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val r = size.minDimension * 0.48f
                    drawCircle(color = palette.primaryInk.copy(alpha = 0.85f), radius = r, center = c, style = Stroke(1.3.dp.toPx()))
                    rotate(degrees = if (isPlaying) (clockPhase * 95f) % 360f else 0f, pivot = c) {
                        drawArc(
                            color = palette.accent,
                            startAngle = -35f,
                            sweepAngle = 70f,
                            useCenter = false,
                            topLeft = Offset(c.x - r * 0.65f, c.y - r * 0.65f),
                            size = Size(r * 1.3f, r * 1.3f),
                            style = Stroke(1.4.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    drawCircle(color = palette.accent, radius = 1.8.dp.toPx(), center = c)
                }
                Text(
                    text = "SIDE A  ·  LINER NOTES  ·  33⅓ RPM",
                    color = palette.mutedInk,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.3.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }

            Text(
                text = String.format(Locale.US, "%02d/%02d · %s", currentLineNumber, totalLines, formatLyricTimecode(positionMs)),
                color = palette.mutedInk,
                fontFamily = tokens.monoFont,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.height(7.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(palette.ruleColor.copy(alpha = 0.72f))
        )
    }
}

@Composable
private fun VinylStanzaRule(
    sectionLabel: String,
    palette: StageLyricsPalette,
    tokens: OrngThemeTokens
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 52.dp, top = 4.dp, bottom = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .width(18.dp)
                .height(1.dp)
                .background(palette.ruleColor)
        )
        Text(
            text = if (sectionLabel.isNotBlank()) "§ ${sectionLabel.uppercase(Locale.US)}" else "§",
            color = palette.mutedInk.copy(alpha = 0.8f),
            fontFamily = FontFamily.Serif,
            fontStyle = FontStyle.Italic,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.8.sp
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(0.8.dp)
                .background(palette.ruleColor.copy(alpha = 0.45f))
        )
    }
}

@Composable
private fun VinylInterludeOrnament(
    progress: Float,
    remainingMs: Long,
    isPlaying: Boolean,
    clockPhase: Float,
    palette: StageLyricsPalette,
    tokens: OrngThemeTokens
) {
    val remSec = ceil(remainingMs / 1000.0).toInt().coerceAtLeast(1)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 52.dp, top = 6.dp, bottom = 6.dp)
    ) {
        Canvas(modifier = Modifier.size(20.dp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension * 0.46f
            drawCircle(color = palette.ruleColor, radius = r, center = c, style = Stroke(1.2.dp.toPx()))
            drawArc(
                color = palette.accent,
                startAngle = -90f,
                sweepAngle = 360f * progress,
                useCenter = false,
                topLeft = Offset(c.x - r, c.y - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
            )
            rotate(degrees = if (isPlaying) (clockPhase * 120f) % 360f else 0f, pivot = c) {
                for (spoke in 0 until 3) {
                    val ang = (spoke * 120.0) * PI / 180.0
                    drawLine(
                        color = palette.accent,
                        start = c,
                        end = Offset(c.x + (cos(ang) * r * 0.55f).toFloat(), c.y + (sin(ang) * r * 0.55f).toFloat()),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
        Text(
            text = "Instrumental Groove  ·  ${remSec}s",
            color = palette.mutedInk,
            fontFamily = FontFamily.Serif,
            fontStyle = FontStyle.Italic,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun VinylLinerLyricRow(
    line: LyricLine,
    meta: StructuralLineMeta,
    romanized: String,
    translated: String,
    isActive: Boolean,
    isPast: Boolean,
    distance: Int,
    positionMs: Long,
    isPlaying: Boolean,
    clockPhase: Float,
    smoothBeat: Float,
    palette: StageLyricsPalette,
    metrics: StageViewportMetrics,
    tokens: OrngThemeTokens,
    onTap: () -> Unit,
    onLongPress: () -> Unit
) {
    val progress = computeLineProgressFraction(meta, positionMs, isActive, isPast)
    val gutterWidth = if (metrics.isCompact) 36.dp else 44.dp

    val targetAlpha = when {
        isActive -> 1.0f
        distance == 1 -> if (isPast) 0.54f else 0.68f
        distance == 2 -> 0.44f
        else -> 0.30f
    }
    val rowAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(260),
        label = "vnl_alpha_${meta.index}"
    )

    val activeSp = (23.5f * metrics.fontScaleFactor).coerceIn(20f, 27f)
    val inactiveSp = (18.0f * metrics.fontScaleFactor).coerceIn(16f, 21f)
    val fontSizeSp by animateFloatAsState(
        targetValue = if (isActive) activeSp else inactiveSp,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 300f),
        label = "vnl_fs_${meta.index}"
    )

    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = rowAlpha }
            .stageLyricTapTarget(onTap = onTap, onLongPress = onLongPress)
            .padding(vertical = if (isActive) 6.dp else 2.dp)
    ) {
        // Left archival gutter: tabular index stamp (01, 02...) + stylus needle indicator on active line
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .width(gutterWidth)
                .padding(top = 5.dp)
        ) {
            Text(
                text = String.format(Locale.US, "%02d", meta.displayNumber),
                color = if (isActive) palette.accent else palette.mutedInk.copy(alpha = 0.72f),
                fontFamily = tokens.monoFont,
                fontSize = 11.sp,
                fontWeight = if (isActive) FontWeight.Black else FontWeight.Medium,
                letterSpacing = 0.8.sp
            )

            if (isActive) {
                Canvas(
                    modifier = Modifier
                        .width(24.dp)
                        .height(16.dp)
                ) {
                    val needleY = size.height * 0.5f + if (isPlaying) sin(clockPhase * 5.2f) * 1.4.dp.toPx() else 0f
                    val tipX = size.width - 4.dp.toPx()
                    // Tonearm stem
                    drawLine(
                        color = palette.accent.copy(alpha = 0.65f),
                        start = Offset(2.dp.toPx(), needleY - 3.dp.toPx()),
                        end = Offset(tipX, needleY),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    // Stylus diamond pulse halo
                    drawCircle(
                        color = palette.glowColor.copy(alpha = 0.34f + smoothBeat * 0.22f),
                        radius = (5.5f + smoothBeat * 2.2f).dp.toPx(),
                        center = Offset(tipX, needleY)
                    )
                    // Stylus needle dot
                    drawCircle(
                        color = palette.accent,
                        radius = 3.2.dp.toPx(),
                        center = Offset(tipX, needleY)
                    )
                }
            }
        }

        // Right sheet column: Highlighter ink ribbon behind active serif line + romanization & translation
        Box(modifier = Modifier.weight(1f)) {
            if (isActive) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height
                    if (w > 4f && h > 4f) {
                        val ribbonW = (w * (0.14f + progress * 0.86f)).coerceIn(28f, w)
                        // Warm archival highlighter ink ribbon with subtle hand-brushed skew
                        val path = Path().apply {
                            moveTo(0f, 3.dp.toPx())
                            lineTo(ribbonW, 1.dp.toPx())
                            lineTo((ribbonW - 4.dp.toPx()).coerceAtLeast(4f), h - 2.dp.toPx())
                            lineTo(2.dp.toPx(), h)
                            close()
                        }
                        drawPath(
                            path = path,
                            brush = Brush.horizontalGradient(
                                0.0f to palette.highlightFill,
                                0.82f to palette.highlightFill.copy(alpha = palette.highlightFill.alpha * 0.92f),
                                1.0f to palette.highlightFill.copy(alpha = palette.highlightFill.alpha * 0.42f)
                            )
                        )
                        // Fine brass ink underline rule tracking progress
                        drawLine(
                            color = palette.accent.copy(alpha = 0.72f),
                            start = Offset(0f, h - 1.dp.toPx()),
                            end = Offset(ribbonW, h - 1.dp.toPx()),
                            strokeWidth = 1.6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isActive) 8.dp else 2.dp, vertical = if (isActive) 6.dp else 1.dp)
            ) {
                if (isActive) {
                    val annotated = remember(meta.wordSpans, line.text, progress, palette) {
                        buildProgressiveWordAnnotatedString(
                            spans = meta.wordSpans,
                            fallbackText = line.text,
                            progress = progress,
                            sungColor = palette.onHighlightInk,
                            leadColor = palette.accent,
                            unsungColor = palette.onHighlightInk.copy(alpha = 0.48f),
                            activeWeight = FontWeight.Bold,
                            unsungWeight = FontWeight.Normal
                        )
                    }
                    Text(
                        text = annotated,
                        fontFamily = FontFamily.Serif,
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * 1.36f).sp,
                        letterSpacing = 0.1.sp
                    )
                } else {
                    Text(
                        text = line.text,
                        color = if (isPast) palette.secondaryInk else palette.primaryInk,
                        fontFamily = FontFamily.Serif,
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * 1.38f).sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.1.sp
                    )
                }

                if (romanized.isNotBlank()) {
                    val romSp = (if (isActive) 12.5f else 11.0f) * metrics.fontScaleFactor
                    Text(
                        text = romanized,
                        color = if (isActive) palette.accent else palette.mutedInk,
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic,
                        fontSize = romSp.sp,
                        lineHeight = (romSp * 1.42f).sp
                    )
                }

                if (translated.isNotBlank()) {
                    val trSp = (if (isActive) 13.5f else 12.0f) * metrics.fontScaleFactor
                    Text(
                        text = translated,
                        color = if (isActive) palette.secondaryInk else palette.mutedInk.copy(alpha = 0.84f),
                        fontFamily = tokens.bodyFont,
                        fontSize = trSp.sp,
                        lineHeight = (trSp * 1.44f).sp,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        }
    }
}

// =================================================================================================
// SECTION 6: THEME 3 — TAPE J-CARD MONO (CASSETTE INSERT, TIMESTAMPS, VFD GLOW & DUAL REELS)
// =================================================================================================

@Composable
private fun TapeJCardMonoLyricsStage(ctx: StageLyricsRenderContext) {
    val pal = ctx.palette
    val metrics = ctx.metrics
    val tapeCounter = remember(ctx.positionMs) {
        ((ctx.positionMs / 420L) % 9999L).toInt().coerceAtLeast(0)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(pal.backdropTop, pal.backdropBottom)))
    ) {
        // Magnetic tape perforation rule marks + J-Card fold creases + ledger lines
        TapeJCardBackdropCanvas(
            palette = pal,
            leftRailDp = 12.dp,
            modifier = Modifier.fillMaxSize()
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // Cassette J-Card index card top strip with live stereo VU bars & tape counter
            TapeJCardHeaderStrip(
                tapeCounter = tapeCounter,
                positionMs = ctx.positionMs,
                isPlaying = ctx.isPlaying,
                leftVu = ctx.telemetry.leftVu,
                rightVu = ctx.telemetry.rightVu,
                palette = pal,
                metrics = metrics,
                tokens = ctx.tokens
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                LazyColumn(
                    state = ctx.listState,
                    contentPadding = PaddingValues(
                        start = metrics.horizontalPadding + 6.dp,
                        end = metrics.horizontalPadding,
                        top = 18.dp,
                        bottom = metrics.bottomViewportPad
                    ),
                    verticalArrangement = Arrangement.spacedBy((14f * metrics.lineSpacingScale).dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(
                        items = ctx.lines,
                        key = { idx, line -> "tape_${idx}_${line.timestampMs}" }
                    ) { idx, line ->
                        val meta = ctx.metadata[idx]
                        val isActive = idx == ctx.activeIndex
                        val isPast = ctx.activeIndex >= 0 && idx < ctx.activeIndex
                        val dist = if (ctx.activeIndex < 0) idx else abs(idx - ctx.activeIndex)

                        val romanized = resolveRomanizationText(idx, line, ctx.romanizedByIndex)
                        val translated = resolveTranslationText(idx, line, ctx.translatedByIndex)

                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (ctx.interlude.isActive && ctx.interlude.beforeLineIndex == idx) {
                                TapeInterludeLeaderStrip(
                                    progress = ctx.interlude.progress,
                                    remainingMs = ctx.interlude.remainingMs,
                                    isPlaying = ctx.isPlaying,
                                    clockPhase = ctx.clockPhase,
                                    palette = pal,
                                    tokens = ctx.tokens
                                )
                            }

                            if (meta.stanzaBreakBefore && idx > 0) {
                                TapeStanzaPerforationRow(
                                    sectionLabel = meta.sectionLabel,
                                    palette = pal,
                                    tokens = ctx.tokens
                                )
                            }

                            if (!meta.isInstrumental) {
                                TapeJCardLyricRow(
                                    line = line,
                                    meta = meta,
                                    romanized = romanized,
                                    translated = translated,
                                    isActive = isActive,
                                    isPast = isPast,
                                    distance = dist,
                                    positionMs = ctx.positionMs,
                                    isPlaying = ctx.isPlaying,
                                    clockPhase = ctx.clockPhase,
                                    smoothEnergy = ctx.smoothEnergy,
                                    palette = pal,
                                    metrics = metrics,
                                    tokens = ctx.tokens,
                                    onTap = { ctx.onSeekToMs(meta.startMs) },
                                    onLongPress = { ctx.onLongPressLine(idx, line) }
                                )
                            }
                        }
                    }
                }

                StageEdgeFadeScrims(
                    topColor = pal.backdropTop,
                    bottomColor = pal.scrimColor,
                    topHeight = 24.dp,
                    bottomHeight = 64.dp
                )
            }
        }
    }
}

@Composable
private fun TapeJCardBackdropCanvas(
    palette: StageLyricsPalette,
    leftRailDp: Dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 4f || h <= 4f) return@Canvas

        val perfX = leftRailDp.toPx()
        val perfDashH = 7.dp.toPx()
        val perfGap = 6.dp.toPx()
        val perfColor = palette.ruleColor.copy(alpha = 0.72f)

        // Left J-Card fold perforation ticks + sprocket holes
        var y = 52.dp.toPx()
        var holeIdx = 0
        while (y < h - 16.dp.toPx()) {
            drawLine(
                color = perfColor,
                start = Offset(perfX, y),
                end = Offset(perfX, (y + perfDashH).coerceAtMost(h - 16.dp.toPx())),
                strokeWidth = 1.3.dp.toPx(),
                cap = StrokeCap.Round
            )
            if (holeIdx % 3 == 0) {
                drawRoundRect(
                    color = palette.ruleColor.copy(alpha = 0.36f),
                    topLeft = Offset(3.dp.toPx(), y + 1.dp.toPx()),
                    size = Size(5.dp.toPx(), 5.dp.toPx()),
                    cornerRadius = CornerRadius(1.2.dp.toPx(), 1.2.dp.toPx())
                )
            }
            y += perfDashH + perfGap
            holeIdx++
        }

        // Right-edge subtle calibration millimeter ticks
        val rightX = w - 6.dp.toPx()
        var ry = 56.dp.toPx()
        var tickIdx = 0
        while (ry < h - 16.dp.toPx()) {
            val tickLen = if (tickIdx % 5 == 0) 6.dp.toPx() else 3.dp.toPx()
            drawLine(
                color = palette.ruleColor.copy(alpha = if (tickIdx % 5 == 0) 0.50f else 0.25f),
                start = Offset(rightX - tickLen, ry),
                end = Offset(rightX, ry),
                strokeWidth = 0.9.dp.toPx()
            )
            ry += 10.dp.toPx()
            tickIdx++
        }

        // Subtle horizontal fold crease line near 38% height like an unfolded 3-panel J-Card
        val foldY = h * 0.38f
        drawLine(
            color = palette.ruleColor.copy(alpha = 0.22f),
            start = Offset(perfX + 6.dp.toPx(), foldY),
            end = Offset(w - 14.dp.toPx(), foldY),
            strokeWidth = 0.8.dp.toPx()
        )
    }
}

@Composable
private fun TapeJCardHeaderStrip(
    tapeCounter: Int,
    positionMs: Long,
    isPlaying: Boolean,
    leftVu: Float,
    rightVu: Float,
    palette: StageLyricsPalette,
    metrics: StageViewportMetrics,
    tokens: OrngThemeTokens
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = metrics.horizontalPadding + 4.dp, end = metrics.horizontalPadding, top = 10.dp, bottom = 6.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(palette.accent)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "CrO₂",
                        color = palette.onAccent,
                        fontFamily = tokens.monoFont,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.6.sp
                    )
                }
                Text(
                    text = if (isPlaying) "PLAY · 70µs" else "STOP · 70µs",
                    color = palette.mutedInk,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Live mini stereo VFD VU meter bars
                Canvas(
                    modifier = Modifier
                        .width(46.dp)
                        .height(14.dp)
                ) {
                    val segs = 8
                    val gap = 1.8.dp.toPx()
                    val segW = (size.width - gap * (segs - 1)) / segs
                    val barH = (size.height - 3.dp.toPx()) / 2f
                    val levels = floatArrayOf(leftVu.coerceIn(0f, 1f), rightVu.coerceIn(0f, 1f))
                    for (ch in 0..1) {
                        val yTop = ch * (barH + 3.dp.toPx())
                        val litCount = (levels[ch] * segs).roundToInt()
                        for (s in 0 until segs) {
                            val lit = s < litCount
                            val segColor = when {
                                !lit -> palette.ruleColor.copy(alpha = 0.35f)
                                s >= 6 -> Color(0xFFFF5A36)
                                else -> palette.accent
                            }
                            drawRoundRect(
                                color = segColor,
                                topLeft = Offset(s * (segW + gap), yTop),
                                size = Size(segW, barH),
                                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                            )
                        }
                    }
                }

                Text(
                    text = String.format(Locale.US, "CNT %04d", tapeCounter),
                    color = palette.accent,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.2.dp)
                .background(palette.ruleColor.copy(alpha = 0.78f))
        )
    }
}

@Composable
private fun TapeStanzaPerforationRow(
    sectionLabel: String,
    palette: StageLyricsPalette,
    tokens: OrngThemeTokens
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
    ) {
        Text(
            text = if (sectionLabel.isNotBlank()) "── ${sectionLabel.uppercase(Locale.US)}" else "────────",
            color = palette.mutedInk.copy(alpha = 0.72f),
            fontFamily = tokens.monoFont,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.1.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(palette.ruleColor.copy(alpha = 0.45f))
        )
    }
}

@Composable
private fun TapeInterludeLeaderStrip(
    progress: Float,
    remainingMs: Long,
    isPlaying: Boolean,
    clockPhase: Float,
    palette: StageLyricsPalette,
    tokens: OrngThemeTokens
) {
    val remSec = ceil(remainingMs / 1000.0).toInt().coerceAtLeast(1)
    val chevronPhase = ((clockPhase * 4f).toInt() % 3).coerceAtLeast(0)
    val arrows = when (chevronPhase) {
        0 -> ">  "
        1 -> ">> "
        else -> ">>>"
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(palette.surfaceCard.copy(alpha = 0.85f))
            .border(1.dp, palette.ruleColor, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        TapeMiniDualReelCanvas(
            isPlaying = isPlaying,
            clockPhase = clockPhase,
            accentColor = palette.accent,
            hubColor = palette.primaryInk,
            modifier = Modifier
                .width(34.dp)
                .height(16.dp)
        )
        Text(
            text = "TAPE RUN $arrows ${remSec}s",
            color = palette.accent,
            fontFamily = tokens.monoFont,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(palette.ruleColor.copy(alpha = 0.45f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progress.coerceIn(0.04f, 1f))
                    .background(palette.accent)
            )
        }
    }
}

@Composable
private fun TapeMiniDualReelCanvas(
    isPlaying: Boolean,
    clockPhase: Float,
    accentColor: Color,
    hubColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val h = size.height
        val w = size.width
        val r = (h * 0.44f).coerceAtLeast(3f)
        val leftCenter = Offset(r + 1.5.dp.toPx(), h * 0.5f)
        val rightCenter = Offset(w - r - 1.5.dp.toPx(), h * 0.5f)
        val angleDeg = if (isPlaying) (clockPhase * 210f) % 360f else 0f

        // Connecting magnetic tape bridge between dual reels
        drawLine(
            color = accentColor.copy(alpha = 0.55f),
            start = Offset(leftCenter.x, leftCenter.y + r * 0.65f),
            end = Offset(rightCenter.x, rightCenter.y + r * 0.65f),
            strokeWidth = 1.2.dp.toPx()
        )

        listOf(leftCenter, rightCenter).forEach { center ->
            drawCircle(
                color = accentColor.copy(alpha = 0.25f),
                radius = r,
                center = center
            )
            drawCircle(
                color = accentColor,
                radius = r,
                center = center,
                style = Stroke(1.3.dp.toPx())
            )
            rotate(degrees = angleDeg, pivot = center) {
                for (tooth in 0 until 3) {
                    val rad = (tooth * 120.0) * PI / 180.0
                    drawLine(
                        color = hubColor,
                        start = center,
                        end = Offset(
                            center.x + (cos(rad) * r * 0.72f).toFloat(),
                            center.y + (sin(rad) * r * 0.72f).toFloat()
                        ),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
            drawCircle(color = accentColor, radius = 1.6.dp.toPx(), center = center)
        }
    }
}

@Composable
private fun TapeJCardLyricRow(
    line: LyricLine,
    meta: StructuralLineMeta,
    romanized: String,
    translated: String,
    isActive: Boolean,
    isPast: Boolean,
    distance: Int,
    positionMs: Long,
    isPlaying: Boolean,
    clockPhase: Float,
    smoothEnergy: Float,
    palette: StageLyricsPalette,
    metrics: StageViewportMetrics,
    tokens: OrngThemeTokens,
    onTap: () -> Unit,
    onLongPress: () -> Unit
) {
    val progress = computeLineProgressFraction(meta, positionMs, isActive, isPast)
    val gutterWidth = if (metrics.isCompact) 58.dp else 66.dp

    val targetAlpha = when {
        isActive -> 1.0f
        distance == 1 -> if (isPast) 0.52f else 0.68f
        distance == 2 -> 0.42f
        else -> 0.28f
    }
    val rowAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(220),
        label = "tape_alpha_${meta.index}"
    )

    val activeSp = (19.5f * metrics.fontScaleFactor).coerceIn(17f, 23f)
    val inactiveSp = (15.5f * metrics.fontScaleFactor).coerceIn(13.5f, 18f)
    val fontSizeSp by animateFloatAsState(
        targetValue = if (isActive) activeSp else inactiveSp,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 320f),
        label = "tape_fs_${meta.index}"
    )

    val cardShape = RoundedCornerShape(10.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = rowAlpha }
            .clip(cardShape)
            .then(
                if (isActive) {
                    Modifier
                        .background(palette.highlightFill)
                        .border(1.2.dp, palette.accent.copy(alpha = 0.62f), cardShape)
                } else {
                    Modifier
                }
            )
            .stageLyricTapTarget(onTap = onTap, onLongPress = onLongPress)
    ) {
        // Warm VFD phosphor ambient glow sweeping across active cassette ledger row
        if (isActive) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                if (w > 4f && h > 4f) {
                    val glowX = w * (0.12f + progress * 0.78f)
                    val glowAlpha = if (palette.isDark) (0.24f + smoothEnergy * 0.12f) else 0.14f
                    drawRect(
                        brush = Brush.radialGradient(
                            0.0f to palette.glowColor.copy(alpha = glowAlpha),
                            1.0f to Color.Transparent,
                            center = Offset(glowX, h * 0.5f),
                            radius = max(w * 0.45f, h * 1.4f)
                        )
                    )
                    // Bottom oxide tape progress trace
                    drawLine(
                        color = palette.accent.copy(alpha = 0.85f),
                        start = Offset(0f, h - 1.5.dp.toPx()),
                        end = Offset(w * progress, h - 1.5.dp.toPx()),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isActive) 10.dp else 4.dp, vertical = if (isActive) 10.dp else 4.dp)
        ) {
            // Left monospace timestamp gutter + mini dual-reel spinner when active
            Column(
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .width(gutterWidth)
                    .padding(top = 3.dp)
            ) {
                Text(
                    text = "[${formatLyricTimecode(meta.startMs)}]",
                    color = if (isActive) palette.accent else palette.mutedInk.copy(alpha = 0.76f),
                    fontFamily = tokens.monoFont,
                    fontSize = if (metrics.isCompact) 10.sp else 11.sp,
                    fontWeight = if (isActive) FontWeight.Black else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )

                if (isActive) {
                    TapeMiniDualReelCanvas(
                        isPlaying = isPlaying,
                        clockPhase = clockPhase,
                        accentColor = palette.accent,
                        hubColor = palette.onHighlightInk,
                        modifier = Modifier
                            .width(36.dp)
                            .height(16.dp)
                    )
                }
            }

            // Right J-Card lyric text column
            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (isActive) {
                    val vfdShadow = if (palette.isDark) {
                        Shadow(
                            color = palette.glowColor.copy(alpha = 0.65f),
                            offset = Offset.Zero,
                            blurRadius = 10f
                        )
                    } else null
                    val annotated = remember(meta.wordSpans, line.text, progress, palette) {
                        buildProgressiveWordAnnotatedString(
                            spans = meta.wordSpans,
                            fallbackText = line.text,
                            progress = progress,
                            sungColor = palette.onHighlightInk,
                            leadColor = palette.accent,
                            unsungColor = palette.onHighlightInk.copy(alpha = 0.45f),
                            activeWeight = FontWeight.Black,
                            unsungWeight = FontWeight.SemiBold,
                            leadShadow = vfdShadow
                        )
                    }
                    Text(
                        text = annotated,
                        fontFamily = tokens.monoFont,
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * 1.38f).sp,
                        letterSpacing = (-0.2).sp
                    )
                } else {
                    Text(
                        text = line.text,
                        color = if (isPast) palette.secondaryInk else palette.primaryInk,
                        fontFamily = tokens.monoFont,
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * 1.40f).sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-0.2).sp
                    )
                }

                if (romanized.isNotBlank()) {
                    val romSp = (if (isActive) 11.5f else 10.5f) * metrics.fontScaleFactor
                    Text(
                        text = "// $romanized",
                        color = if (isActive) palette.accentSecondary else palette.mutedInk,
                        fontFamily = tokens.monoFont,
                        fontSize = romSp.sp,
                        lineHeight = (romSp * 1.42f).sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                if (translated.isNotBlank()) {
                    val trSp = (if (isActive) 13.0f else 11.5f) * metrics.fontScaleFactor
                    Text(
                        text = translated,
                        color = if (isActive) palette.secondaryInk else palette.mutedInk.copy(alpha = 0.82f),
                        fontFamily = tokens.bodyFont,
                        fontSize = trSp.sp,
                        lineHeight = (trSp * 1.42f).sp,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        }
    }
}

// =================================================================================================
// SECTION 7: THEME 4 — LCD DOT MATRIX (BACKLIT HARDWARE FRAME, PIXEL GRID & INVERTED ACTIVE BAR)
// =================================================================================================

@Composable
private fun LcdDotMatrixLyricsStage(ctx: StageLyricsRenderContext) {
    val pal = ctx.palette
    val metrics = ctx.metrics
    val activeNum = if (ctx.activeIndex in ctx.metadata.indices) ctx.metadata[ctx.activeIndex].displayNumber else 0
    val totalNum = ctx.metadata.count { !it.isInstrumental }.coerceAtLeast(1)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (pal.isDark) Color(0xFF060807) else Color(0xFF778462))
            .padding(horizontal = if (metrics.isCompact) 8.dp else 12.dp, vertical = 8.dp)
    ) {
        val screenShape = RoundedCornerShape(12.dp)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(screenShape)
                .background(Brush.verticalGradient(listOf(pal.backdropTop, pal.backdropBottom)))
                .border(2.2.dp, pal.ruleColor, screenShape)
        ) {
            // Subtle hardware LCD dot-matrix pixel grid + recessed inner bezel shadow
            LcdPixelGridOverlayCanvas(
                palette = pal,
                modifier = Modifier.fillMaxSize()
            )

            Column(modifier = Modifier.fillMaxSize()) {
                // Scrolling hardware LCD timecode + spectrum header bar
                LcdStatusMatrixHeader(
                    positionMs = ctx.positionMs,
                    isPlaying = ctx.isPlaying,
                    activeNum = activeNum,
                    totalNum = totalNum,
                    fftBins = ctx.telemetry.fftBins,
                    clockPhase = ctx.clockPhase,
                    palette = pal,
                    tokens = ctx.tokens
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    LazyColumn(
                        state = ctx.listState,
                        contentPadding = PaddingValues(
                            start = 10.dp,
                            end = 10.dp,
                            top = 12.dp,
                            bottom = metrics.bottomViewportPad
                        ),
                        verticalArrangement = Arrangement.spacedBy((10f * metrics.lineSpacingScale).dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(
                            items = ctx.lines,
                            key = { idx, line -> "lcd_${idx}_${line.timestampMs}" }
                        ) { idx, line ->
                            val meta = ctx.metadata[idx]
                            val isActive = idx == ctx.activeIndex
                            val isPast = ctx.activeIndex >= 0 && idx < ctx.activeIndex
                            val dist = if (ctx.activeIndex < 0) idx else abs(idx - ctx.activeIndex)

                            val romanized = resolveRomanizationText(idx, line, ctx.romanizedByIndex)
                            val translated = resolveTranslationText(idx, line, ctx.translatedByIndex)

                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (ctx.interlude.isActive && ctx.interlude.beforeLineIndex == idx) {
                                    LcdInterludeMatrixBar(
                                        progress = ctx.interlude.progress,
                                        remainingMs = ctx.interlude.remainingMs,
                                        palette = pal,
                                        tokens = ctx.tokens
                                    )
                                }

                                if (meta.stanzaBreakBefore && idx > 0) {
                                    LcdStanzaSeparatorRow(
                                        sectionLabel = meta.sectionLabel,
                                        palette = pal,
                                        tokens = ctx.tokens
                                    )
                                }

                                if (!meta.isInstrumental) {
                                    LcdMatrixLyricRow(
                                        line = line,
                                        meta = meta,
                                        romanized = romanized,
                                        translated = translated,
                                        isActive = isActive,
                                        isPast = isPast,
                                        distance = dist,
                                        positionMs = ctx.positionMs,
                                        isPlaying = ctx.isPlaying,
                                        clockPhase = ctx.clockPhase,
                                        palette = pal,
                                        metrics = metrics,
                                        tokens = ctx.tokens,
                                        onTap = { ctx.onSeekToMs(meta.startMs) },
                                        onLongPress = { ctx.onLongPressLine(idx, line) }
                                    )
                                }
                            }
                        }
                    }

                    StageEdgeFadeScrims(
                        topColor = pal.backdropTop,
                        bottomColor = pal.scrimColor,
                        topHeight = 16.dp,
                        bottomHeight = 48.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun LcdPixelGridOverlayCanvas(
    palette: StageLyricsPalette,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 4f || h <= 4f) return@Canvas

        val pitch = 6.dp.toPx()
        val gridAlpha = if (palette.isDark) 0.055f else 0.065f
        val lineColor = if (palette.isDark) palette.accent.copy(alpha = gridAlpha) else palette.primaryInk.copy(alpha = gridAlpha)

        // Horizontal LCD scan rows
        var y = pitch
        while (y < h) {
            drawLine(
                color = lineColor,
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 0.7f
            )
            y += pitch
        }

        // Vertical dot-matrix column pitch
        var x = pitch
        while (x < w) {
            drawLine(
                color = lineColor.copy(alpha = gridAlpha * 0.7f),
                start = Offset(x, 0f),
                end = Offset(x, h),
                strokeWidth = 0.7f
            )
            x += pitch
        }

        // Subtle recessed inner screen bevel at top and left edges
        drawRect(
            brush = Brush.verticalGradient(
                0.0f to Color.Black.copy(alpha = if (palette.isDark) 0.28f else 0.14f),
                0.04f to Color.Transparent
            )
        )
    }
}

@Composable
private fun LcdStatusMatrixHeader(
    positionMs: Long,
    isPlaying: Boolean,
    activeNum: Int,
    totalNum: Int,
    fftBins: List<Float>,
    clockPhase: Float,
    palette: StageLyricsPalette,
    tokens: OrngThemeTokens
) {
    val blinkOn = !isPlaying || ((clockPhase * 2f).toInt() % 2 == 0)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surfaceElevated.copy(alpha = 0.72f))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    contentDescription = null,
                    tint = palette.primaryInk,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = formatLyricTimecode(positionMs, includeTenths = true),
                    color = palette.primaryInk,
                    fontFamily = tokens.monoFont,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (blinkOn) "●" else "○",
                    color = palette.accent,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.sp
                )
            }

            // Mini 10-band stepped LCD spectrum analyzer
            Canvas(
                modifier = Modifier
                    .width(64.dp)
                    .height(14.dp)
            ) {
                val bands = 10
                val gap = 1.5.dp.toPx()
                val bw = (size.width - gap * (bands - 1)) / bands
                val rows = 4
                val cellH = (size.height - 1.dp.toPx() * (rows - 1)) / rows
                for (b in 0 until bands) {
                    val binIdx = (b * 3).coerceIn(0, (fftBins.size - 1).coerceAtLeast(0))
                    val amp = fftBins.getOrElse(binIdx) { 0f }.coerceIn(0f, 1f)
                    val litRows = (amp * rows + if (isPlaying) 0.35f else 0f).toInt().coerceIn(0, rows)
                    val bx = b * (bw + gap)
                    for (r in 0 until rows) {
                        val rowFromBottom = rows - 1 - r
                        val isLit = rowFromBottom < litRows
                        drawRect(
                            color = if (isLit) palette.primaryInk else palette.ruleColor.copy(alpha = 0.32f),
                            topLeft = Offset(bx, r * (cellH + 1.dp.toPx())),
                            size = Size(bw, cellH)
                        )
                    }
                }
            }

            Text(
                text = String.format(Locale.US, "LN %02d/%02d", activeNum, totalNum),
                color = palette.primaryInk,
                fontFamily = tokens.monoFont,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(palette.ruleColor)
        )
    }
}

@Composable
private fun LcdStanzaSeparatorRow(
    sectionLabel: String,
    palette: StageLyricsPalette,
    tokens: OrngThemeTokens
) {
    val label = if (sectionLabel.isNotBlank()) "=== ${sectionLabel.uppercase(Locale.US)} ===" else "----------------"
    Text(
        text = label,
        color = palette.mutedInk,
        fontFamily = tokens.monoFont,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        softWrap = false,
    )
}

@Composable
private fun LcdInterludeMatrixBar(
    progress: Float,
    remainingMs: Long,
    palette: StageLyricsPalette,
    tokens: OrngThemeTokens
) {
    val remSec = ceil(remainingMs / 1000.0).toInt().coerceAtLeast(1)
    val totalCells = 12
    val filled = (progress * totalCells).roundToInt().coerceIn(0, totalCells)
    val barText = buildString {
        append('[')
        repeat(filled) { append('■') }
        repeat(totalCells - filled) { append('□') }
        append(']')
    }
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.2.dp, palette.ruleColor, RoundedCornerShape(4.dp))
            .background(palette.surfaceCard.copy(alpha = 0.85f))
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Text(
            text = "INSTRUMENTAL",
            color = palette.primaryInk,
            fontFamily = tokens.monoFont,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.1.sp
        )
        Text(
            text = "$barText ${remSec}s",
            color = palette.primaryInk,
            fontFamily = tokens.monoFont,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LcdMatrixLyricRow(
    line: LyricLine,
    meta: StructuralLineMeta,
    romanized: String,
    translated: String,
    isActive: Boolean,
    isPast: Boolean,
    distance: Int,
    positionMs: Long,
    isPlaying: Boolean,
    clockPhase: Float,
    palette: StageLyricsPalette,
    metrics: StageViewportMetrics,
    tokens: OrngThemeTokens,
    onTap: () -> Unit,
    onLongPress: () -> Unit
) {
    val progress = computeLineProgressFraction(meta, positionMs, isActive, isPast)

    // Stepped mechanical opacity levels (quantized crisp LCD contrast tiers)
    val steppedAlpha = when {
        isActive -> 1.0f
        distance == 1 -> if (isPast) 0.68f else 0.80f
        distance == 2 -> 0.54f
        else -> 0.38f
    }

    val activeSp = (19.0f * metrics.fontScaleFactor).coerceIn(16.5f, 22.5f)
    val inactiveSp = (15.5f * metrics.fontScaleFactor).coerceIn(13.5f, 18f)
    val textSp = if (isActive) activeSp else inactiveSp

    // Quantized progress in 10 mechanical steps for authentic LCD segment progression
    val quantizedProgress = (floor(progress * 10f) / 10f).coerceIn(0f, 1f)
    val cursorChar = if (isActive && (!isPlaying || (clockPhase * 3.2f).toInt() % 2 == 0)) "▶" else "▸"

    val barShape = RoundedCornerShape(4.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = steppedAlpha }
            .clip(barShape)
            .background(if (isActive) palette.highlightFill else Color.Transparent)
            .then(
                if (isActive) {
                    Modifier.border(1.4.dp, palette.onHighlightInk.copy(alpha = 0.25f), barShape)
                } else {
                    Modifier.border(0.7.dp, palette.ruleColor.copy(alpha = 0.35f), barShape)
                }
            )
            .stageLyricTapTarget(onTap = onTap, onLongPress = onLongPress)
    ) {
        // Stepped segmented progress strip at bottom of inverted LCD bar
        if (isActive) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val segs = 16
                val gap = 2.dp.toPx()
                val segW = (size.width - 16.dp.toPx() - gap * (segs - 1)) / segs
                val litSegs = (progress * segs).roundToInt().coerceIn(0, segs)
                val barY = size.height - 4.5.dp.toPx()
                for (s in 0 until segs) {
                    drawRect(
                        color = if (s < litSegs) {
                            palette.onHighlightInk.copy(alpha = 0.85f)
                        } else {
                            palette.onHighlightInk.copy(alpha = 0.18f)
                        },
                        topLeft = Offset(8.dp.toPx() + s * (segW + gap), barY),
                        size = Size(segW.coerceAtLeast(1f), 2.5.dp.toPx())
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 9.dp,
                    end = 9.dp,
                    top = if (isActive) 9.dp else 6.dp,
                    bottom = if (isActive) 12.dp else 6.dp
                )
        ) {
            Text(
                text = if (isActive) cursorChar else String.format(Locale.US, "%02d", meta.displayNumber),
                color = if (isActive) palette.onHighlightInk else palette.mutedInk,
                fontFamily = tokens.monoFont,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.padding(top = 3.dp)
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (isActive) {
                    // Inverted crisp high-contrast LCD bar ink with stepped word progression
                    val annotated = remember(meta.wordSpans, line.text, quantizedProgress, palette) {
                        buildProgressiveWordAnnotatedString(
                            spans = meta.wordSpans,
                            fallbackText = line.text,
                            progress = quantizedProgress,
                            sungColor = palette.onHighlightInk,
                            leadColor = palette.onHighlightInk,
                            unsungColor = palette.onHighlightInk.copy(alpha = 0.56f),
                            activeWeight = FontWeight.Black,
                            unsungWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = annotated,
                        fontFamily = tokens.monoFont,
                        fontSize = textSp.sp,
                        lineHeight = (textSp * 1.34f).sp,
                        letterSpacing = 0.2.sp
                    )
                } else {
                    Text(
                        text = line.text,
                        color = if (isPast) palette.secondaryInk else palette.primaryInk,
                        fontFamily = tokens.monoFont,
                        fontSize = textSp.sp,
                        lineHeight = (textSp * 1.36f).sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.15.sp
                    )
                }

                if (romanized.isNotBlank()) {
                    val romSp = (if (isActive) 11.0f else 10.0f) * metrics.fontScaleFactor
                    Text(
                        text = romanized,
                        color = if (isActive) palette.onHighlightInk.copy(alpha = 0.82f) else palette.mutedInk,
                        fontFamily = tokens.monoFont,
                        fontSize = romSp.sp,
                        lineHeight = (romSp * 1.38f).sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (translated.isNotBlank()) {
                    val trSp = (if (isActive) 12.5f else 11.5f) * metrics.fontScaleFactor
                    Text(
                        text = translated,
                        color = if (isActive) palette.onHighlightInk.copy(alpha = 0.90f) else palette.secondaryInk,
                        fontFamily = tokens.bodyFont,
                        fontSize = trSp.sp,
                        lineHeight = (trSp * 1.38f).sp,
                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

// =================================================================================================
// SECTION 8: THEME 5 — EDITORIAL MAGAZINE (SWISS COLUMN GRID, GIANT PULL-QUOTE & HAIRLINES)
// =================================================================================================

@Composable
private fun EditorialMagazineLyricsStage(ctx: StageLyricsRenderContext) {
    val pal = ctx.palette
    val metrics = ctx.metrics
    val activeNum = if (ctx.activeIndex in ctx.metadata.indices) ctx.metadata[ctx.activeIndex].displayNumber else 0
    val totalNum = ctx.metadata.count { !it.isInstrumental }.coerceAtLeast(1)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(pal.backdropTop, pal.backdropBottom)))
    ) {
        // Architectural Swiss International column grid + risograph halftone corner motif
        EditorialSwissGridCanvas(
            palette = pal,
            leftRailDp = if (metrics.isCompact) 48.dp else 64.dp,
            modifier = Modifier.fillMaxSize()
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // Bold Swiss magazine masthead bar
            EditorialMastheadHeader(
                activeNum = activeNum,
                totalNum = totalNum,
                positionMs = ctx.positionMs,
                smoothEnergy = ctx.smoothEnergy,
                palette = pal,
                metrics = metrics,
                tokens = ctx.tokens
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                LazyColumn(
                    state = ctx.listState,
                    contentPadding = PaddingValues(
                        start = metrics.horizontalPadding,
                        end = metrics.horizontalPadding,
                        top = 18.dp,
                        bottom = metrics.bottomViewportPad
                    ),
                    verticalArrangement = Arrangement.spacedBy((18f * metrics.lineSpacingScale).dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(
                        items = ctx.lines,
                        key = { idx, line -> "ed_${idx}_${line.timestampMs}" }
                    ) { idx, line ->
                        val meta = ctx.metadata[idx]
                        val isActive = idx == ctx.activeIndex
                        val isPast = ctx.activeIndex >= 0 && idx < ctx.activeIndex
                        val dist = if (ctx.activeIndex < 0) idx else abs(idx - ctx.activeIndex)

                        val romanized = resolveRomanizationText(idx, line, ctx.romanizedByIndex)
                        val translated = resolveTranslationText(idx, line, ctx.translatedByIndex)

                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (ctx.interlude.isActive && ctx.interlude.beforeLineIndex == idx) {
                                EditorialInterludePullBar(
                                    progress = ctx.interlude.progress,
                                    remainingMs = ctx.interlude.remainingMs,
                                    palette = pal,
                                    tokens = ctx.tokens
                                )
                            }

                            if (meta.stanzaBreakBefore && idx > 0) {
                                EditorialStanzaHairline(
                                    sectionLabel = meta.sectionLabel,
                                    stanzaNumber = meta.displayNumber,
                                    palette = pal,
                                    tokens = ctx.tokens
                                )
                            }

                            if (!meta.isInstrumental) {
                                EditorialMagazineLyricRow(
                                    line = line,
                                    meta = meta,
                                    romanized = romanized,
                                    translated = translated,
                                    isActive = isActive,
                                    isPast = isPast,
                                    distance = dist,
                                    positionMs = ctx.positionMs,
                                    palette = pal,
                                    metrics = metrics,
                                    tokens = ctx.tokens,
                                    onTap = { ctx.onSeekToMs(meta.startMs) },
                                    onLongPress = { ctx.onLongPressLine(idx, line) }
                                )
                            }
                        }
                    }
                }

                StageEdgeFadeScrims(
                    topColor = pal.backdropTop,
                    bottomColor = pal.scrimColor,
                    topHeight = 26.dp,
                    bottomHeight = 72.dp
                )
            }
        }
    }
}

@Composable
private fun EditorialSwissGridCanvas(
    palette: StageLyricsPalette,
    leftRailDp: Dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 4f || h <= 4f) return@Canvas

        // Asymmetric vertical column guides (Swiss 12-unit proportion)
        val railX = leftRailDp.toPx() + 18.dp.toPx()
        val col2X = railX + (w - railX) * 0.52f
        val guideColor = palette.ruleColor.copy(alpha = if (palette.isDark) 0.24f else 0.36f)

        drawLine(guideColor, Offset(railX, 50.dp.toPx()), Offset(railX, h), strokeWidth = 0.8.dp.toPx())
        drawLine(guideColor.copy(alpha = guideColor.alpha * 0.45f), Offset(col2X, 50.dp.toPx()), Offset(col2X, h), strokeWidth = 0.6.dp.toPx())

        // Risograph halftone dot cluster in top-right corner for print craft texture
        val dotPitch = 9.dp.toPx()
        val clusterW = 72.dp.toPx()
        val clusterH = 54.dp.toPx()
        val originX = w - clusterW - 8.dp.toPx()
        val originY = 56.dp.toPx()
        var gy = 0f
        while (gy < clusterH) {
            var gx = 0f
            while (gx < clusterW) {
                val nx = gx / clusterW
                val ny = 1f - (gy / clusterH)
                val falloff = (nx * ny).coerceIn(0f, 1f)
                if (falloff > 0.14f) {
                    drawCircle(
                        color = palette.accent.copy(alpha = falloff * (if (palette.isDark) 0.18f else 0.14f)),
                        radius = (0.7f + falloff * 1.9f).dp.toPx(),
                        center = Offset(originX + gx, originY + gy)
                    )
                }
                gx += dotPitch
            }
            gy += dotPitch
        }
    }
}

@Composable
private fun EditorialMastheadHeader(
    activeNum: Int,
    totalNum: Int,
    positionMs: Long,
    smoothEnergy: Float,
    palette: StageLyricsPalette,
    metrics: StageViewportMetrics,
    tokens: OrngThemeTokens
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = metrics.horizontalPadding)
            .padding(top = 12.dp, bottom = 6.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .background(palette.accent)
                )
                Text(
                    text = "FOLIO // EDITORIAL LYRIC EDITION",
                    color = palette.primaryInk,
                    fontFamily = tokens.displayFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.4.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = String.format(Locale.US, "FIG.%02d/%02d", activeNum, totalNum),
                    color = palette.accent,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = formatLyricTimecode(positionMs),
                    color = palette.mutedInk,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(modifier = Modifier.height(7.dp))
        // Bold double-weight Swiss header rule with reactive accent indicator segment
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(palette.primaryInk.copy(alpha = 0.85f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth((0.18f + smoothEnergy * 0.45f).coerceIn(0.18f, 0.85f))
                    .background(palette.accent)
            )
        }
    }
}

@Composable
private fun EditorialStanzaHairline(
    sectionLabel: String,
    stanzaNumber: Int,
    palette: StageLyricsPalette,
    tokens: OrngThemeTokens
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.9.dp)
                .background(palette.ruleColor)
        )
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (sectionLabel.isNotBlank()) sectionLabel.uppercase(Locale.US) else "STANZA ${String.format(Locale.US, "%02d", stanzaNumber)}",
                color = palette.mutedInk,
                fontFamily = tokens.monoFont,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp
            )
            Text(
                text = "——",
                color = palette.accent,
                fontFamily = tokens.monoFont,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}

@Composable
private fun EditorialInterludePullBar(
    progress: Float,
    remainingMs: Long,
    palette: StageLyricsPalette,
    tokens: OrngThemeTokens
) {
    val remSec = ceil(remainingMs / 1000.0).toInt().coerceAtLeast(1)
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "§ INSTRUMENTAL BREAK",
                color = palette.accent,
                fontFamily = tokens.monoFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.8.sp
            )
            Text(
                text = String.format(Locale.US, "%02d SEC", remSec),
                color = palette.primaryInk,
                fontFamily = tokens.monoFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(palette.ruleColor.copy(alpha = 0.55f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progress.coerceIn(0.03f, 1f))
                    .background(palette.accent)
            )
        }
    }
}

@Composable
private fun EditorialMagazineLyricRow(
    line: LyricLine,
    meta: StructuralLineMeta,
    romanized: String,
    translated: String,
    isActive: Boolean,
    isPast: Boolean,
    distance: Int,
    positionMs: Long,
    palette: StageLyricsPalette,
    metrics: StageViewportMetrics,
    tokens: OrngThemeTokens,
    onTap: () -> Unit,
    onLongPress: () -> Unit
) {
    val progress = computeLineProgressFraction(meta, positionMs, isActive, isPast)
    val leftRailW = if (metrics.isCompact) 42.dp else 54.dp

    val targetAlpha = when {
        isActive -> 1.0f
        distance == 1 -> if (isPast) 0.50f else 0.66f
        distance == 2 -> 0.38f
        else -> 0.25f
    }
    val rowAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(250),
        label = "ed_alpha_${meta.index}"
    )

    // Giant editorial pull-quote scale on active line
    val activeSp = (31.5f * metrics.fontScaleFactor).coerceIn(26f, 36f)
    val inactiveSp = (18.5f * metrics.fontScaleFactor).coerceIn(16f, 21f)
    val fontSizeSp by animateFloatAsState(
        targetValue = if (isActive) activeSp else inactiveSp,
        animationSpec = spring(dampingRatio = 0.76f, stiffness = 290f),
        label = "ed_fs_${meta.index}"
    )

    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = rowAlpha }
            .stageLyricTapTarget(onTap = onTap, onLongPress = onLongPress)
            .padding(vertical = if (isActive) 8.dp else 3.dp)
    ) {
        // Asymmetric Swiss narrow left metadata column
        Column(
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .width(leftRailW)
                .padding(top = if (isActive) 6.dp else 3.dp)
        ) {
            Text(
                text = String.format(Locale.US, "%02d", meta.displayNumber),
                color = if (isActive) palette.accent else palette.mutedInk,
                fontFamily = tokens.displayFont,
                fontSize = if (isActive) 15.sp else 11.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.3).sp
            )
            Text(
                text = formatLyricTimecode(meta.startMs),
                color = palette.mutedInk.copy(alpha = if (isActive) 0.92f else 0.65f),
                fontFamily = tokens.monoFont,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            if (isActive) {
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .width(24.dp)
                        .height(3.dp)
                        .background(palette.accent)
                )
            }
        }

        // Bold wide right editorial column with vertical accent pull-quote rule on active line
        Box(modifier = Modifier.weight(1f)) {
            if (isActive) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val h = size.height
                    // Vertical accent rule bar tracking line progress down the left edge
                    drawRect(
                        color = palette.ruleColor.copy(alpha = 0.45f),
                        topLeft = Offset(0f, 2.dp.toPx()),
                        size = Size(3.5.dp.toPx(), (h - 4.dp.toPx()).coerceAtLeast(4f))
                    )
                    drawRect(
                        color = palette.accent,
                        topLeft = Offset(0f, 2.dp.toPx()),
                        size = Size(3.5.dp.toPx(), ((h - 4.dp.toPx()) * progress.coerceIn(0.12f, 1f)).coerceAtLeast(8f))
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = if (isActive) 14.dp else 0.dp)
            ) {
                // Condensed uppercase romanization eyebrow above main pull-quote
                if (romanized.isNotBlank()) {
                    val romSp = (if (isActive) 10.5f else 9.5f) * metrics.fontScaleFactor
                    Text(
                        text = romanized.uppercase(Locale.US),
                        color = if (isActive) palette.accent else palette.mutedInk,
                        fontFamily = tokens.monoFont,
                        fontSize = romSp.sp,
                        lineHeight = (romSp * 1.38f).sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.35.sp
                    )
                }

                // Giant pull-quote headline on active line
                if (isActive) {
                    val annotated = remember(meta.wordSpans, line.text, progress, palette) {
                        buildProgressiveWordAnnotatedString(
                            spans = meta.wordSpans,
                            fallbackText = line.text,
                            progress = progress,
                            sungColor = palette.primaryInk,
                            leadColor = palette.accent,
                            unsungColor = palette.primaryInk.copy(alpha = 0.36f),
                            activeWeight = FontWeight.Black,
                            unsungWeight = FontWeight.ExtraBold
                        )
                    }
                    Text(
                        text = annotated,
                        fontFamily = tokens.displayFont,
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * 1.16f).sp,
                        letterSpacing = (-0.75).sp
                    )
                } else {
                    Text(
                        text = line.text,
                        color = if (isPast) palette.secondaryInk else palette.primaryInk,
                        fontFamily = tokens.displayFont,
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * 1.28f).sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp
                    )
                }

                // High-contrast editorial translation caption box/strip underneath
                if (translated.isNotBlank()) {
                    val trSp = (if (isActive) 13.5f else 11.8f) * metrics.fontScaleFactor
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isActive) {
                                    Modifier
                                        .background(palette.surfaceElevated.copy(alpha = 0.92f))
                                        .border(1.dp, palette.ruleColor)
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                } else {
                                    Modifier.padding(top = 1.dp)
                                }
                            )
                    ) {
                        Text(
                            text = translated,
                            color = if (isActive) palette.primaryInk else palette.mutedInk,
                            fontFamily = tokens.bodyFont,
                            fontSize = trSp.sp,
                            lineHeight = (trSp * 1.40f).sp,
                            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

// =================================================================================================
// SECTION 9: THEME 6 — COLLECTIBLE HALO (CENTERED POETIC CAPSULE & HOLOGRAPHIC RAINBOW SHIMMER)
// =================================================================================================

@Composable
private fun CollectibleHaloLyricsStage(ctx: StageLyricsRenderContext) {
    val pal = ctx.palette
    val metrics = ctx.metrics

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(pal.backdropTop, pal.backdropBottom)))
    ) {
        // Subtle celestial bokeh sparkles & diagonal iridescent foil shimmer
        CollectibleHaloAmbientCanvas(
            palette = pal,
            clockPhase = ctx.clockPhase,
            smoothEnergy = ctx.smoothEnergy,
            smoothBeat = ctx.smoothBeat,
            modifier = Modifier.fillMaxSize()
        )

        LazyColumn(
            state = ctx.listState,
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(
                start = metrics.horizontalPadding,
                end = metrics.horizontalPadding,
                top = metrics.topViewportPad,
                bottom = metrics.bottomViewportPad
            ),
            verticalArrangement = Arrangement.spacedBy((18f * metrics.lineSpacingScale).dp),
            modifier = Modifier.fillMaxSize()
        ) {
            itemsIndexed(
                items = ctx.lines,
                key = { idx, line -> "holo_${idx}_${line.timestampMs}" }
            ) { idx, line ->
                val meta = ctx.metadata[idx]
                val isActive = idx == ctx.activeIndex
                val isPast = ctx.activeIndex >= 0 && idx < ctx.activeIndex
                val dist = if (ctx.activeIndex < 0) idx else abs(idx - ctx.activeIndex)

                val romanized = resolveRomanizationText(idx, line, ctx.romanizedByIndex)
                val translated = resolveTranslationText(idx, line, ctx.translatedByIndex)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (ctx.interlude.isActive && ctx.interlude.beforeLineIndex == idx) {
                        CollectibleHaloInterludeStars(
                            progress = ctx.interlude.progress,
                            remainingMs = ctx.interlude.remainingMs,
                            isPlaying = ctx.isPlaying,
                            clockPhase = ctx.clockPhase,
                            smoothBeat = ctx.smoothBeat,
                            palette = pal,
                            tokens = ctx.tokens
                        )
                    }

                    if (meta.stanzaBreakBefore && idx > 0) {
                        CollectibleStanzaFiligree(
                            sectionLabel = meta.sectionLabel,
                            palette = pal,
                            tokens = ctx.tokens
                        )
                    }

                    if (!meta.isInstrumental) {
                        CollectibleHaloLyricCard(
                            line = line,
                            meta = meta,
                            romanized = romanized,
                            translated = translated,
                            isActive = isActive,
                            isPast = isPast,
                            distance = dist,
                            positionMs = ctx.positionMs,
                            clockPhase = ctx.clockPhase,
                            smoothBeat = ctx.smoothBeat,
                            palette = pal,
                            metrics = metrics,
                            tokens = ctx.tokens,
                            onTap = { ctx.onSeekToMs(meta.startMs) },
                            onLongPress = { ctx.onLongPressLine(idx, line) }
                        )
                    }
                }
            }
        }

        StageEdgeFadeScrims(
            topColor = pal.backdropTop,
            bottomColor = pal.scrimColor,
            topHeight = 46.dp,
            bottomHeight = 76.dp
        )
    }
}

@Composable
private fun CollectibleHaloAmbientCanvas(
    palette: StageLyricsPalette,
    clockPhase: Float,
    smoothEnergy: Float,
    smoothBeat: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 4f || h <= 4f) return@Canvas

        // Soft floating holographic bokeh glow behind center focal card
        val glowCenter = Offset(w * 0.5f, h * 0.38f)
        val glowR = min(w, h) * (0.56f + smoothEnergy * 0.12f)
        drawCircle(
            brush = Brush.radialGradient(
                0.0f to palette.accent.copy(alpha = if (palette.isDark) 0.18f else 0.12f),
                0.45f to palette.accentSecondary.copy(alpha = if (palette.isDark) 0.10f else 0.07f),
                1.0f to Color.Transparent,
                center = glowCenter,
                radius = glowR
            ),
            radius = glowR,
            center = glowCenter
        )

        // Subtle diagonal iridescent prism light beam sweeping across canvas
        val sweepOffset = ((clockPhase * 0.18f) % 1.6f) - 0.3f
        val beamX = w * sweepOffset
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFFFF9DE2).copy(alpha = if (palette.isDark) 0.07f else 0.09f),
                    Color(0xFF7BE8FF).copy(alpha = if (palette.isDark) 0.07f else 0.09f),
                    Color(0xFFFFE57F).copy(alpha = if (palette.isDark) 0.06f else 0.08f),
                    Color.Transparent
                ),
                start = Offset(beamX - 120f, 0f),
                end = Offset(beamX + 180f, h)
            ),
            start = Offset(beamX - 60f, 0f),
            end = Offset(beamX + 120f, h),
            strokeWidth = 96.dp.toPx()
        )

        // Delicate twinkling 4-point collectible foil stars around the perimeter
        val starCoords = listOf(
            Offset(w * 0.14f, h * 0.18f),
            Offset(w * 0.86f, h * 0.22f),
            Offset(w * 0.12f, h * 0.62f),
            Offset(w * 0.88f, h * 0.56f),
            Offset(w * 0.22f, h * 0.80f),
            Offset(w * 0.78f, h * 0.76f)
        )
        starCoords.forEachIndexed { idx, pt ->
            val twinkle = 0.45f + 0.55f * sin(clockPhase * 2.4f + idx * 1.3f)
            val arm = (4.2f + twinkle * 3.4f + smoothBeat * 1.8f).dp.toPx()
            val starColor = if (idx % 2 == 0) palette.accent else palette.accentSecondary
            drawFourPointSparkle(
                center = pt,
                armLength = arm,
                color = starColor.copy(alpha = (0.28f + twinkle * 0.42f))
            )
        }
    }
}

private fun DrawScope.drawFourPointSparkle(
    center: Offset,
    armLength: Float,
    color: Color
) {
    val inner = armLength * 0.24f
    val path = Path().apply {
        moveTo(center.x, center.y - armLength)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + armLength, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + armLength)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - armLength, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path = path, color = color)
}

@Composable
private fun CollectibleStanzaFiligree(
    sectionLabel: String,
    palette: StageLyricsPalette,
    tokens: OrngThemeTokens
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .width(22.dp)
                .height(1.dp)
                .background(palette.ruleColor.copy(alpha = 0.6f))
        )
        Text(
            text = if (sectionLabel.isNotBlank()) "✦ ${sectionLabel.uppercase(Locale.US)} ✦" else "✦",
            color = palette.accent.copy(alpha = 0.85f),
            fontFamily = tokens.monoFont,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.4.sp
        )
        Box(
            modifier = Modifier
                .width(22.dp)
                .height(1.dp)
                .background(palette.ruleColor.copy(alpha = 0.6f))
        )
    }
}

@Composable
private fun CollectibleHaloInterludeStars(
    progress: Float,
    remainingMs: Long,
    isPlaying: Boolean,
    clockPhase: Float,
    smoothBeat: Float,
    palette: StageLyricsPalette,
    tokens: OrngThemeTokens
) {
    val remSec = ceil(remainingMs / 1000.0).toInt().coerceAtLeast(1)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .clip(CircleShape)
            .background(palette.highlightFill.copy(alpha = 0.72f))
            .border(1.dp, palette.accent.copy(alpha = 0.45f), CircleShape)
            .padding(horizontal = 16.dp, vertical = 7.dp)
    ) {
        Canvas(
            modifier = Modifier
                .width(56.dp)
                .height(20.dp)
        ) {
            val cy = size.height * 0.5f
            for (i in 0 until 3) {
                val segStart = i / 3f
                val segEnd = (i + 1) / 3f
                val fill = ((progress - segStart) / (segEnd - segStart)).coerceIn(0f, 1f)
                val pulse = if (isPlaying) sin(clockPhase * 4.2f - i * 1.1f) else 0f
                val arm = (4.5f + fill * 3.4f + pulse * 0.9f + smoothBeat * 1.2f).dp.toPx()
                val x = 10.dp.toPx() + i * 18.dp.toPx()
                val col = when (i) {
                    0 -> Color(0xFFFF8CE0)
                    1 -> Color(0xFF7BE8FF)
                    else -> Color(0xFFFFDF73)
                }
                drawFourPointSparkle(
                    center = Offset(x, cy),
                    armLength = arm,
                    color = lerp(palette.mutedInk.copy(alpha = 0.35f), col, fill)
                )
            }
        }
        Text(
            text = "${remSec}s",
            color = palette.primaryInk,
            fontFamily = tokens.monoFont,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun CollectibleHaloLyricCard(
    line: LyricLine,
    meta: StructuralLineMeta,
    romanized: String,
    translated: String,
    isActive: Boolean,
    isPast: Boolean,
    distance: Int,
    positionMs: Long,
    clockPhase: Float,
    smoothBeat: Float,
    palette: StageLyricsPalette,
    metrics: StageViewportMetrics,
    tokens: OrngThemeTokens,
    onTap: () -> Unit,
    onLongPress: () -> Unit
) {
    val progress = computeLineProgressFraction(meta, positionMs, isActive, isPast)

    // Floating scale-depth and graceful opacity roll-off around the active collectible capsule
    val targetScale = when {
        isActive -> 1.0f + smoothBeat * 0.015f
        distance == 1 -> 0.93f
        distance == 2 -> 0.87f
        else -> 0.83f
    }
    val cardScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 240f),
        label = "holo_scale_${meta.index}"
    )

    val targetAlpha = when {
        isActive -> 1.0f
        distance == 1 -> if (isPast) 0.52f else 0.64f
        distance == 2 -> 0.36f
        else -> 0.22f
    }
    val cardAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(280),
        label = "holo_alpha_${meta.index}"
    )

    val activeSp = (24.5f * metrics.fontScaleFactor).coerceIn(21f, 29f)
    val inactiveSp = (18.5f * metrics.fontScaleFactor).coerceIn(16f, 21f)
    val fontSizeSp by animateFloatAsState(
        targetValue = if (isActive) activeSp else inactiveSp,
        animationSpec = spring(dampingRatio = 0.76f, stiffness = 280f),
        label = "holo_fs_${meta.index}"
    )

    val capsuleShape = RoundedCornerShape(24.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
                alpha = cardAlpha
                transformOrigin = TransformOrigin(0.5f, 0.5f)
            }
            .clip(capsuleShape)
            .then(
                if (isActive) {
                    Modifier.background(palette.highlightFill)
                } else {
                    Modifier
                }
            )
            .stageLyricTapTarget(onTap = onTap, onLongPress = onLongPress)
    ) {
        // Holographic rainbow edge shimmer + iridescent inner foil sweep on the active capsule
        if (isActive) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                if (w > 6f && h > 6f) {
                    val cornerPx = 24.dp.toPx()
                    val cx = w * 0.5f
                    val cy = h * 0.5f

                    // Rotating rainbow holographic sheen gradient around capsule perimeter
                    val holoColors = listOf(
                        Color(0xFFFF88DC),
                        Color(0xFF8BE9FF),
                        Color(0xFFA8FF9E),
                        Color(0xFFFFE57F),
                        Color(0xFFC29BFF),
                        Color(0xFFFF88DC)
                    )

                    withTransform({
                        rotate(degrees = (clockPhase * 38f) % 360f, pivot = Offset(cx, cy))
                    }) {
                        // Subtle inner iridescent prism gloss
                        drawRect(
                            brush = Brush.sweepGradient(
                                colors = holoColors.map { it.copy(alpha = if (palette.isDark) 0.10f else 0.12f) },
                                center = Offset(cx, cy)
                            ),
                            topLeft = Offset(-w, -h),
                            size = Size(w * 3f, h * 3f)
                        )
                    }

                    // Crisp animated holographic rainbow border shimmer
                    val shift = (clockPhase * 0.32f) % 1f
                    val borderBrush = Brush.linearGradient(
                        colors = holoColors,
                        start = Offset(w * (shift - 0.5f), 0f),
                        end = Offset(w * (shift + 0.85f), h)
                    )
                    drawRoundRect(
                        brush = borderBrush,
                        topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                        size = Size(w - 2.dp.toPx(), h - 2.dp.toPx()),
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                        style = Stroke(width = 1.9.dp.toPx())
                    )

                    // Thin glowing inner progress arc along bottom capsule rim
                    val trackPad = 24.dp.toPx()
                    val trackW = (w - trackPad * 2f).coerceAtLeast(12f)
                    drawLine(
                        brush = borderBrush,
                        start = Offset(trackPad, h - 5.dp.toPx()),
                        end = Offset(trackPad + trackW * progress, h - 5.dp.toPx()),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    // Twin corner diamond glints
                    drawFourPointSparkle(
                        center = Offset(15.dp.toPx(), 15.dp.toPx()),
                        armLength = (4.2f + smoothBeat * 2.2f).dp.toPx(),
                        color = Color(0xFFFFA8EA).copy(alpha = 0.85f)
                    )
                    drawFourPointSparkle(
                        center = Offset(w - 15.dp.toPx(), h - 15.dp.toPx()),
                        armLength = (4.2f + smoothBeat * 2.2f).dp.toPx(),
                        color = Color(0xFF7BE8FF).copy(alpha = 0.85f)
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (isActive) 22.dp else 10.dp,
                    vertical = if (isActive) 18.dp else 5.dp
                )
        ) {
            if (isActive) {
                val haloShadow = if (palette.isDark) {
                    Shadow(
                        color = palette.accent.copy(alpha = 0.48f),
                        offset = Offset.Zero,
                        blurRadius = 12f
                    )
                } else null
                val annotated = remember(meta.wordSpans, line.text, progress, palette) {
                    buildProgressiveWordAnnotatedString(
                        spans = meta.wordSpans,
                        fallbackText = line.text,
                        progress = progress,
                        sungColor = palette.onHighlightInk,
                        leadColor = palette.accent,
                        unsungColor = palette.onHighlightInk.copy(alpha = 0.42f),
                        activeWeight = FontWeight.Black,
                        unsungWeight = FontWeight.Bold,
                        leadShadow = haloShadow
                    )
                }
                Text(
                    text = annotated,
                    fontFamily = tokens.displayFont,
                    fontSize = fontSizeSp.sp,
                    lineHeight = (fontSizeSp * 1.32f).sp,
                    textAlign = TextAlign.Center,
                    letterSpacing = (-0.25).sp
                )
            } else {
                Text(
                    text = line.text,
                    color = if (isPast) palette.secondaryInk else palette.primaryInk,
                    fontFamily = tokens.displayFont,
                    fontSize = fontSizeSp.sp,
                    lineHeight = (fontSizeSp * 1.34f).sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    letterSpacing = (-0.15).sp
                )
            }

            if (romanized.isNotBlank()) {
                val romSp = (if (isActive) 12.5f else 11.0f) * metrics.fontScaleFactor
                Text(
                    text = romanized,
                    color = if (isActive) palette.accent else palette.mutedInk,
                    fontFamily = tokens.bodyFont,
                    fontSize = romSp.sp,
                    lineHeight = (romSp * 1.40f).sp,
                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
            }

            if (isActive && (romanized.isNotBlank() || translated.isNotBlank())) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(1.dp)
                            .background(palette.accent.copy(alpha = 0.45f))
                    )
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = palette.accent.copy(alpha = 0.8f),
                        modifier = Modifier.size(10.dp)
                    )
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(1.dp)
                            .background(palette.accentSecondary.copy(alpha = 0.45f))
                    )
                }
            }

            if (translated.isNotBlank()) {
                val trSp = (if (isActive) 14.0f else 12.0f) * metrics.fontScaleFactor
                Text(
                    text = translated,
                    color = if (isActive) palette.secondaryInk else palette.mutedInk.copy(alpha = 0.82f),
                    fontFamily = tokens.bodyFont,
                    fontSize = trSp.sp,
                    lineHeight = (trSp * 1.42f).sp,
                    fontWeight = if (isActive) FontWeight.Medium else FontWeight.Normal,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

// =================================================================================================
// SECTION 10: THEME 7 — STAGE TELEPROMPTER (CONCERT JUMBO LINE, BEAT COUNTDOWN & NEXT CUE STRIP)
// =================================================================================================

@Composable
private fun StageTeleprompterLyricsStage(ctx: StageLyricsRenderContext) {
    val pal = ctx.palette
    val metrics = ctx.metrics
    val activeNum = if (ctx.activeIndex in ctx.metadata.indices) ctx.metadata[ctx.activeIndex].displayNumber else 0
    val totalNum = ctx.metadata.count { !it.isInstrumental }.coerceAtLeast(1)

    // Resolve the next upcoming non-instrumental lyric line for the pinned NEXT cue strip
    val nextCueIndex = remember(ctx.metadata, ctx.activeIndex) {
        val searchFrom = (ctx.activeIndex + 1).coerceAtLeast(0)
        var found = -1
        for (i in searchFrom until ctx.metadata.size) {
            if (!ctx.metadata[i].isInstrumental) {
                found = i
                break
            }
        }
        found
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(pal.backdropTop, pal.backdropBottom)))
    ) {
        // Pro stage monitor HUD frame, corner tally lamps & subtle beat-reactive perimeter pulse
        StageTeleprompterHudCanvas(
            palette = pal,
            isPlaying = ctx.isPlaying,
            smoothBeat = ctx.smoothBeat,
            smoothEnergy = ctx.smoothEnergy,
            clockPhase = ctx.clockPhase,
            modifier = Modifier.fillMaxSize()
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // Live concert monitor top HUD strip: ON AIR lamp, timecode, stereo peak bar & cue index
            StageTeleprompterTopBar(
                positionMs = ctx.positionMs,
                isPlaying = ctx.isPlaying,
                activeNum = activeNum,
                totalNum = totalNum,
                leftVu = ctx.telemetry.leftVu,
                rightVu = ctx.telemetry.rightVu,
                smoothBeat = ctx.smoothBeat,
                clockPhase = ctx.clockPhase,
                palette = pal,
                metrics = metrics,
                tokens = ctx.tokens
            )

            // Main scrollable high-contrast centered stage cue list
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                LazyColumn(
                    state = ctx.listState,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    contentPadding = PaddingValues(
                        start = metrics.horizontalPadding,
                        end = metrics.horizontalPadding,
                        top = 20.dp,
                        bottom = (metrics.bottomViewportPad * 0.78f).coerceAtLeast(96.dp)
                    ),
                    verticalArrangement = Arrangement.spacedBy((22f * metrics.lineSpacingScale).dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(
                        items = ctx.lines,
                        key = { idx, line -> "prmpt_${idx}_${line.timestampMs}" }
                    ) { idx, line ->
                        val meta = ctx.metadata[idx]
                        val isActive = idx == ctx.activeIndex
                        val isPast = ctx.activeIndex >= 0 && idx < ctx.activeIndex
                        val dist = if (ctx.activeIndex < 0) idx else abs(idx - ctx.activeIndex)

                        val romanized = resolveRomanizationText(idx, line, ctx.romanizedByIndex)
                        val translated = resolveTranslationText(idx, line, ctx.translatedByIndex)

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (ctx.interlude.isActive && ctx.interlude.beforeLineIndex == idx) {
                                StageTeleprompterInterludeBanner(
                                    progress = ctx.interlude.progress,
                                    remainingMs = ctx.interlude.remainingMs,
                                    isPlaying = ctx.isPlaying,
                                    smoothBeat = ctx.smoothBeat,
                                    clockPhase = ctx.clockPhase,
                                    palette = pal,
                                    tokens = ctx.tokens
                                )
                            }

                            if (meta.stanzaBreakBefore && idx > 0 && meta.sectionLabel.isNotBlank()) {
                                StagePrompterSectionTag(
                                    sectionLabel = meta.sectionLabel,
                                    palette = pal,
                                    tokens = ctx.tokens
                                )
                            }

                            if (!meta.isInstrumental) {
                                StageTeleprompterLyricRow(
                                    line = line,
                                    meta = meta,
                                    romanized = romanized,
                                    translated = translated,
                                    isActive = isActive,
                                    isPast = isPast,
                                    distance = dist,
                                    positionMs = ctx.positionMs,
                                    isPlaying = ctx.isPlaying,
                                    smoothBeat = ctx.smoothBeat,
                                    smoothEnergy = ctx.smoothEnergy,
                                    palette = pal,
                                    metrics = metrics,
                                    tokens = ctx.tokens,
                                    onTap = { ctx.onSeekToMs(meta.startMs) },
                                    onLongPress = { ctx.onLongPressLine(idx, line) }
                                )
                            }
                        }
                    }
                }

                StageEdgeFadeScrims(
                    topColor = pal.backdropTop,
                    bottomColor = pal.scrimColor,
                    topHeight = 26.dp,
                    bottomHeight = 52.dp
                )
            }

            // Dedicated crisp upcoming-line cue strip labeled NEXT (pinned cleanly below list, zero overlap)
            StageTeleprompterNextCueStrip(
                nextLine = if (nextCueIndex in ctx.lines.indices) ctx.lines[nextCueIndex] else null,
                nextMeta = if (nextCueIndex in ctx.metadata.indices) ctx.metadata[nextCueIndex] else null,
                nextTranslation = if (nextCueIndex in ctx.lines.indices) {
                    resolveTranslationText(nextCueIndex, ctx.lines[nextCueIndex], ctx.translatedByIndex)
                } else "",
                palette = pal,
                metrics = metrics,
                tokens = ctx.tokens,
                onTapSeekNext = {
                    if (nextCueIndex in ctx.metadata.indices) {
                        ctx.onSeekToMs(ctx.metadata[nextCueIndex].startMs)
                    }
                }
            )
        }
    }
}

@Composable
private fun StageTeleprompterHudCanvas(
    palette: StageLyricsPalette,
    isPlaying: Boolean,
    smoothBeat: Float,
    smoothEnergy: Float,
    clockPhase: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 6f || h <= 6f) return@Canvas

        // Subtle live beat-reactive stage wash behind upper-center jumbo cue
        val washCenter = Offset(w * 0.5f, h * 0.36f)
        val washR = min(w, h) * (0.58f + smoothBeat * 0.14f)
        val washAlpha = if (palette.isDark) (0.14f + smoothBeat * 0.12f) else (0.09f + smoothBeat * 0.06f)
        drawCircle(
            brush = Brush.radialGradient(
                0.0f to palette.glowColor.copy(alpha = washAlpha),
                0.6f to palette.accentSecondary.copy(alpha = washAlpha * 0.28f),
                1.0f to Color.Transparent,
                center = washCenter,
                radius = washR
            ),
            radius = washR,
            center = washCenter
        )

        // Stage monitor sightline corner brackets (left & right focal markers at 36% viewport height)
        val sightY = h * 0.36f
        val bracketColor = palette.accent.copy(alpha = (0.35f + smoothBeat * 0.45f).coerceIn(0.25f, 0.9f))
        val strokePx = 2.dp.toPx()
        val inset = 8.dp.toPx()
        val chev = 7.dp.toPx()

        // Left sightline chevron pointing inward >
        val leftPath = Path().apply {
            moveTo(inset, sightY - chev)
            lineTo(inset + chev, sightY)
            lineTo(inset, sightY + chev)
        }
        drawPath(leftPath, color = bracketColor, style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round))

        // Right sightline chevron pointing inward <
        val rightPath = Path().apply {
            moveTo(w - inset, sightY - chev)
            lineTo(w - inset - chev, sightY)
            lineTo(w - inset, sightY + chev)
        }
        drawPath(rightPath, color = bracketColor, style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round))

        // Vertical side energy bars pulsing subtly along outer stage bezel
        val barH = (h * 0.22f * (0.28f + smoothEnergy * 0.72f)).coerceAtLeast(16.dp.toPx())
        val barAlpha = if (isPlaying) (0.32f + smoothBeat * 0.48f) else 0.16f
        val pulseShimmer = 0.85f + 0.15f * sin(clockPhase * 4f)
        drawLine(
            color = palette.accent.copy(alpha = barAlpha * pulseShimmer),
            start = Offset(2.dp.toPx(), sightY - barH * 0.5f),
            end = Offset(2.dp.toPx(), sightY + barH * 0.5f),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = palette.accentSecondary.copy(alpha = barAlpha * pulseShimmer),
            start = Offset(w - 2.dp.toPx(), sightY - barH * 0.5f),
            end = Offset(w - 2.dp.toPx(), sightY + barH * 0.5f),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun StageTeleprompterTopBar(
    positionMs: Long,
    isPlaying: Boolean,
    activeNum: Int,
    totalNum: Int,
    leftVu: Float,
    rightVu: Float,
    smoothBeat: Float,
    clockPhase: Float,
    palette: StageLyricsPalette,
    metrics: StageViewportMetrics,
    tokens: OrngThemeTokens
) {
    val tallyColor = if (isPlaying) Color(0xFFFF3B30) else palette.mutedInk
    val tallyPulse = if (isPlaying) (0.65f + 0.35f * sin(clockPhase * 5f)) else 0.5f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surfaceCard.copy(alpha = 0.90f))
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = metrics.horizontalPadding, vertical = 9.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(tallyColor.copy(alpha = tallyPulse))
                )
                Text(
                    text = if (isPlaying) "ON STAGE" else "STANDBY",
                    color = palette.primaryInk,
                    fontFamily = tokens.monoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.4.sp
                )
                Text(
                    text = formatLyricTimecode(positionMs, includeTenths = true),
                    color = palette.accent,
                    fontFamily = tokens.monoFont,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.6.sp
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Stereo stage output peak bars
                Canvas(
                    modifier = Modifier
                        .width(44.dp)
                        .height(12.dp)
                ) {
                    val levels = floatArrayOf(leftVu.coerceIn(0f, 1f), rightVu.coerceIn(0f, 1f))
                    val barH = 4.dp.toPx()
                    for (ch in 0..1) {
                        val y = ch * (barH + 4.dp.toPx())
                        drawRoundRect(
                            color = palette.ruleColor.copy(alpha = 0.5f),
                            topLeft = Offset(0f, y),
                            size = Size(size.width, barH),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                        val fillW = (size.width * (levels[ch] * 0.85f + smoothBeat * 0.15f)).coerceIn(2f, size.width)
                        drawRoundRect(
                            brush = Brush.horizontalGradient(listOf(palette.accent, palette.accentSecondary)),
                            topLeft = Offset(0f, y),
                            size = Size(fillW, barH),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }
                }

                Text(
                    text = String.format(Locale.US, "CUE %02d/%02d", activeNum, totalNum),
                    color = palette.mutedInk,
                    fontFamily = tokens.monoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.2.dp)
                .background(palette.ruleColor)
        )
    }
}

@Composable
private fun StagePrompterSectionTag(
    sectionLabel: String,
    palette: StageLyricsPalette,
    tokens: OrngThemeTokens
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(palette.surfaceElevated)
            .border(1.dp, palette.accent.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 3.dp)
    ) {
        Text(
            text = sectionLabel.uppercase(Locale.US),
            color = palette.accent,
            fontFamily = tokens.monoFont,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.6.sp
        )
    }
}

@Composable
private fun StageTeleprompterInterludeBanner(
    progress: Float,
    remainingMs: Long,
    isPlaying: Boolean,
    smoothBeat: Float,
    clockPhase: Float,
    palette: StageLyricsPalette,
    tokens: OrngThemeTokens
) {
    val remSec = ceil(remainingMs / 1000.0).toInt().coerceAtLeast(1)
    val activeLamp = if (isPlaying) ((clockPhase * 2.2f).toInt() % 4).coerceAtLeast(0) else -1

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 420.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surfaceCard)
            .border(1.4.dp, palette.accent.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "INSTRUMENTAL  ·  CUE IN ${String.format(Locale.US, "%02d", remSec)}s",
                color = palette.primaryInk,
                fontFamily = tokens.monoFont,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.3.sp
            )
        }

        // 4-beat flashing concert cue lamps
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (lamp in 0 until 4) {
                val lit = lamp == activeLamp || (progress > (lamp + 1) / 4f)
                val lampScale = if (lamp == activeLamp) (1f + smoothBeat * 0.22f) else 1f
                Box(
                    modifier = Modifier
                        .size((10f * lampScale).dp)
                        .clip(CircleShape)
                        .background(if (lit) palette.accent else palette.ruleColor.copy(alpha = 0.55f))
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(palette.ruleColor.copy(alpha = 0.5f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progress.coerceIn(0.03f, 1f))
                    .background(Brush.horizontalGradient(listOf(palette.accent, palette.accentSecondary)))
            )
        }
    }
}

@Composable
private fun StageTeleprompterLyricRow(
    line: LyricLine,
    meta: StructuralLineMeta,
    romanized: String,
    translated: String,
    isActive: Boolean,
    isPast: Boolean,
    distance: Int,
    positionMs: Long,
    isPlaying: Boolean,
    smoothBeat: Float,
    smoothEnergy: Float,
    palette: StageLyricsPalette,
    metrics: StageViewportMetrics,
    tokens: OrngThemeTokens,
    onTap: () -> Unit,
    onLongPress: () -> Unit
) {
    val progress = computeLineProgressFraction(meta, positionMs, isActive, isPast)
    val remainingLineMs = (meta.endMs - positionMs).coerceAtLeast(0L)

    // Subtle beat-driven jumbo pulse strictly bounded so text never clips or collides
    val targetScale = when {
        isActive -> 1.0f + (smoothBeat * 0.030f)
        distance == 1 -> 0.92f
        else -> 0.86f
    }
    val rowScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 360f),
        label = "prmpt_scale_${meta.index}"
    )

    val targetAlpha = when {
        isActive -> 1.0f
        distance == 1 -> if (isPast) 0.34f else 0.56f
        distance == 2 -> 0.28f
        else -> 0.18f
    }
    val rowAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(220),
        label = "prmpt_alpha_${meta.index}"
    )

    // Ultra-legible jumbo active font size scaling cleanly with screen width
    val activeSp = (33.0f * metrics.fontScaleFactor).coerceIn(27f, 38f)
    val inactiveSp = (19.5f * metrics.fontScaleFactor).coerceIn(17f, 23f)
    val fontSizeSp by animateFloatAsState(
        targetValue = if (isActive) activeSp else inactiveSp,
        animationSpec = spring(dampingRatio = 0.76f, stiffness = 320f),
        label = "prmpt_fs_${meta.index}"
    )

    val activeBorderColor by animateColorAsState(
        targetValue = if (isActive) {
            lerp(palette.accent.copy(alpha = 0.58f), palette.accent, smoothBeat)
        } else {
            Color.Transparent
        },
        animationSpec = tween(160),
        label = "prmpt_bdr_${meta.index}"
    )

    val cardShape = RoundedCornerShape(18.dp)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 580.dp)
            .graphicsLayer {
                scaleX = rowScale
                scaleY = rowScale
                alpha = rowAlpha
                transformOrigin = TransformOrigin(0.5f, 0.5f)
            }
            .clip(cardShape)
            .then(
                if (isActive) {
                    Modifier
                        .background(palette.surfaceCard.copy(alpha = 0.94f))
                        .border(1.8.dp, activeBorderColor, cardShape)
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                } else {
                    Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                }
            )
            .stageLyricTapTarget(onTap = onTap, onLongPress = onLongPress)
    ) {
        if (isActive) {
            val prompterShadow = if (palette.isDark) {
                Shadow(
                    color = palette.glowColor.copy(alpha = 0.42f + smoothBeat * 0.25f),
                    offset = Offset.Zero,
                    blurRadius = 14f
                )
            } else null
            val annotated = remember(meta.wordSpans, line.text, progress, palette, smoothBeat) {
                buildProgressiveWordAnnotatedString(
                    spans = meta.wordSpans,
                    fallbackText = line.text,
                    progress = progress,
                    sungColor = palette.primaryInk,
                    leadColor = palette.accent,
                    unsungColor = palette.primaryInk.copy(alpha = 0.42f),
                    activeWeight = FontWeight.Black,
                    unsungWeight = FontWeight.ExtraBold,
                    leadShadow = prompterShadow
                )
            }
            Text(
                text = annotated,
                fontFamily = tokens.displayFont,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * 1.20f).sp,
                textAlign = TextAlign.Center,
                letterSpacing = (-0.5).sp
            )
        } else {
            Text(
                text = line.text,
                color = if (isPast) palette.mutedInk else palette.primaryInk,
                fontFamily = tokens.displayFont,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * 1.30f).sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                letterSpacing = (-0.2).sp
            )
        }

        if (romanized.isNotBlank()) {
            val romSp = (if (isActive) 13.5f else 11.5f) * metrics.fontScaleFactor
            Text(
                text = romanized,
                color = if (isActive) palette.accent else palette.mutedInk,
                fontFamily = tokens.monoFont,
                fontSize = romSp.sp,
                lineHeight = (romSp * 1.38f).sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }

        if (translated.isNotBlank()) {
            val trSp = (if (isActive) 15.0f else 12.5f) * metrics.fontScaleFactor
            Text(
                text = translated,
                color = if (isActive) palette.secondaryInk else palette.mutedInk.copy(alpha = 0.8f),
                fontFamily = tokens.bodyFont,
                fontSize = trSp.sp,
                lineHeight = (trSp * 1.40f).sp,
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                textAlign = TextAlign.Center
            )
        }

        // Dedicated live beat-progress countdown bar underneath the active jumbo line
        if (isActive) {
            StageBeatProgressCountdownBar(
                progress = progress,
                remainingMs = remainingLineMs,
                isPlaying = isPlaying,
                smoothBeat = smoothBeat,
                smoothEnergy = smoothEnergy,
                palette = palette,
                tokens = tokens
            )
        }
    }
}

@Composable
private fun StageBeatProgressCountdownBar(
    progress: Float,
    remainingMs: Long,
    isPlaying: Boolean,
    smoothBeat: Float,
    smoothEnergy: Float,
    palette: StageLyricsPalette,
    tokens: OrngThemeTokens
) {
    val remText = String.format(Locale.US, "-%.1fs", (remainingMs / 1000f).coerceAtLeast(0f))
    Column(
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
        ) {
            val w = size.width
            val h = size.height
            if (w <= 4f) return@Canvas
            val trackH = 5.dp.toPx()
            val trackTop = (h - trackH) * 0.5f
            val corner = CornerRadius(trackH * 0.5f, trackH * 0.5f)

            // Track bed
            drawRoundRect(
                color = palette.ruleColor.copy(alpha = 0.65f),
                topLeft = Offset(0f, trackTop),
                size = Size(w, trackH),
                cornerRadius = corner
            )

            // Progressive countdown fill
            val fillW = (w * progress.coerceIn(0f, 1f)).coerceAtLeast(4.dp.toPx())
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    0.0f to palette.accent,
                    0.75f to palette.accentSecondary,
                    1.0f to Color.White.copy(alpha = if (palette.isDark) 0.95f else 0.65f)
                ),
                topLeft = Offset(0f, trackTop),
                size = Size(fillW, trackH),
                cornerRadius = corner
            )

            // 4-beat cadence ruler divider notches
            for (beatTick in 1..3) {
                val tx = w * (beatTick / 4f)
                drawLine(
                    color = palette.backdropTop.copy(alpha = 0.85f),
                    start = Offset(tx, trackTop),
                    end = Offset(tx, trackTop + trackH),
                    strokeWidth = 1.6.dp.toPx()
                )
            }

            // Glowing playhead spark reacting to live beatPulse
            val headR = (3.4f + smoothBeat * 2.2f + smoothEnergy * 0.8f).dp.toPx()
            val headX = fillW.coerceIn(headR, w - headR)
            if (isPlaying) {
                drawCircle(
                    color = palette.accent.copy(alpha = 0.35f + smoothBeat * 0.30f),
                    radius = headR * 1.9f,
                    center = Offset(headX, h * 0.5f)
                )
            }
            drawCircle(
                color = palette.primaryInk,
                radius = headR * 0.72f,
                center = Offset(headX, h * 0.5f)
            )
        }

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "BEAT SYNC",
                color = palette.mutedInk,
                fontFamily = tokens.monoFont,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            )
            Text(
                text = remText,
                color = palette.accent,
                fontFamily = tokens.monoFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.6.sp
            )
        }
    }
}

@Composable
private fun StageTeleprompterNextCueStrip(
    nextLine: LyricLine?,
    nextMeta: StructuralLineMeta?,
    nextTranslation: String,
    palette: StageLyricsPalette,
    metrics: StageViewportMetrics,
    tokens: OrngThemeTokens,
    onTapSeekNext: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.backdropBottom.copy(alpha = 0.96f))
            .padding(horizontal = metrics.horizontalPadding, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(palette.surfaceElevated)
                .border(1.4.dp, palette.ruleColor, shape)
                .clickable(enabled = nextMeta != null) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTapSeekNext()
                }
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(palette.accent)
                    .padding(horizontal = 9.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "NEXT",
                    color = palette.onAccent,
                    fontFamily = tokens.monoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.4.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = nextLine?.text?.ifBlank { "End of lyric cue sheet" } ?: "End of lyric cue sheet",
                    color = palette.primaryInk,
                    fontFamily = tokens.displayFont,
                    fontSize = (14.5f * metrics.fontScaleFactor).sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
                if (nextTranslation.isNotBlank()) {
                    Text(
                        text = nextTranslation,
                        color = palette.mutedInk,
                        fontFamily = tokens.bodyFont,
                        fontSize = (11.5f * metrics.fontScaleFactor).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }
            }

            if (nextMeta != null) {
                Text(
                    text = formatLyricTimecode(nextMeta.startMs),
                    color = palette.accent,
                    fontFamily = tokens.monoFont,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
