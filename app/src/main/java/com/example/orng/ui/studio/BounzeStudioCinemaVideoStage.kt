package com.example.orng.ui.studio

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// =================================================================================================
// BOUNZE! CINEMA MUSIC VIDEO STAGE OVERLAY & HUD
// Flagship cinematic video HUD designed for maximum contrast over bright & dark footage,
// auto-hiding studio controls, live lower-third synced lyrics & translations, tactile
// double-tap gesture ripples, SponsorBlock intro indicators, and precision progress telemetry.
// =================================================================================================

private const val CINEMA_HUD_AUTO_HIDE_MS = 3800L
private const val CINEMA_LOCK_BADGE_AUTO_HIDE_MS = 2400L
private const val CINEMA_TOAST_DURATION_MS = 1850L
private const val CINEMA_DOUBLE_TAP_RIPPLE_MS = 640L
private const val CINEMA_DOWNLOAD_PULSE_MS = 2200L

/**
 * Visual presentation styles for the floating lower-third cinema subtitles / synced lyrics ribbon.
 */
private enum class CinemaSubtitleStyle(
    val id: String,
    val shortLabel: String,
    val description: String
) {
    CINEMA_PILL(
        id = "cinema_pill",
        shortLabel = "Pill",
        description = "Frosted obsidian cinema pill with crisp hairline rim"
    ),
    ANAMORPHIC_SHADOW(
        id = "anamorphic_shadow",
        shortLabel = "Film",
        description = "Borderless theatrical film lettering with optical halo"
    ),
    KARAOKE_HIGHLIGHT(
        id = "karaoke_highlight",
        shortLabel = "Glow",
        description = "Luminous studio ribbon with active cadence underline"
    ),
    BROADCAST_BOX(
        id = "broadcast_box",
        shortLabel = "Studio",
        description = "Precision lower-third broadcast caption bar"
    )
}

/**
 * Typography scale options for cinema subtitles.
 */
private enum class CinemaSubtitleScale(
    val label: String,
    val multiplier: Float
) {
    COMPACT("S", 0.88f),
    STANDARD("M", 1.0f),
    THEATER("L", 1.15f)
}

/**
 * Subtle cinema edge framing & matte presets.
 */
private enum class CinemaMattePreset(
    val id: String,
    val shortLabel: String
) {
    CLEAN("clean", "Clean"),
    ANAMORPHIC_239("anamorphic", "2.39:1"),
    VIEWFINDER("viewfinder", "Guides"),
    AMBIENT_HALO("halo", "Halo")
}

/**
 * Interactive double-tap zones across the cinema video surface.
 */
private enum class CinemaDoubleTapZone {
    LEFT_PREV,
    CENTER_TOGGLE,
    RIGHT_NEXT
}

/**
 * Immutable event payload for double-tap gesture feedback ripples.
 */
@Immutable
private data class CinemaDoubleTapEvent(
    val sequenceId: Int,
    val zone: CinemaDoubleTapZone,
    val normalizedTapX: Float,
    val normalizedTapY: Float,
    val label: String
)

/**
 * Immutable floating toast payload for micro-confirmations over the video.
 */
@Immutable
private data class CinemaToastMessage(
    val sequenceId: Int,
    val badge: String,
    val text: String,
    val isAccentHighlight: Boolean = false
)

/**
 * Local cinema HUD user preferences kept lightweight and zero-clutter.
 */
@Immutable
private data class CinemaHudPreferences(
    val subtitleStyle: CinemaSubtitleStyle = CinemaSubtitleStyle.CINEMA_PILL,
    val subtitleScale: CinemaSubtitleScale = CinemaSubtitleScale.STANDARD,
    val mattePreset: CinemaMattePreset = CinemaMattePreset.CLEAN,
    val showAmbientProgressHairline: Boolean = true,
    val showRemainingTime: Boolean = true
)

/**
 * Adaptive cinema color tokens engineered to stay ultra-legible over BOTH pure white
 * and pure black video frames while harmonizing with the active BOUNZE! theme accent.
 */
@Immutable
private data class CinemaResolvedPalette(
    val accent: Color,
    val accentBright: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val glassDark: Color,
    val glassElevated: Color,
    val glassBorder: Color,
    val glassHighlightRim: Color,
    val primaryInk: Color,
    val secondaryInk: Color,
    val mutedInk: Color,
    val sponsorMint: Color,
    val sponsorMintDark: Color,
    val scrimEdgeDeep: Color,
    val scrimEdgeMid: Color,
    val downloadAmber: Color
)

/**
 * Adaptive geometry metrics computed from `BoxWithConstraints` so compact 16:9 portrait
 * slots and wide fullscreen theater stages both stay spacious and collision-free.
 */
@Immutable
private data class CinemaStageLayoutMetrics(
    val maxWidth: Dp,
    val maxHeight: Dp,
    val isCompactHeight: Boolean,
    val isUltraCompact: Boolean,
    val isWideStage: Boolean,
    val horizontalInset: Dp,
    val topBarPaddingTop: Dp,
    val bottomBarPaddingBottom: Dp,
    val centerPlayOrbSize: Dp,
    val centerSkipOrbSize: Dp,
    val centerTransportSpacing: Dp,
    val subtitleBottomWhenHudVisible: Dp,
    val subtitleBottomWhenHudHidden: Dp,
    val subtitleBaseFontSp: Float,
    val translationBaseFontSp: Float,
    val pillHeight: Dp
)

/**
 * Computes responsive layout metrics based on current video stage bounds.
 */
private fun computeCinemaLayoutMetrics(maxWidth: Dp, maxHeight: Dp): CinemaStageLayoutMetrics {
    val isUltraCompact = maxHeight < 185.dp || maxWidth < 310.dp
    val isCompactHeight = maxHeight < 255.dp
    val isWideStage = maxWidth >= 560.dp && maxHeight >= 310.dp

    return CinemaStageLayoutMetrics(
        maxWidth = maxWidth,
        maxHeight = maxHeight,
        isCompactHeight = isCompactHeight,
        isUltraCompact = isUltraCompact,
        isWideStage = isWideStage,
        horizontalInset = when {
            isWideStage -> 18.dp
            isUltraCompact -> 8.dp
            else -> 12.dp
        },
        topBarPaddingTop = when {
            isWideStage -> 14.dp
            isUltraCompact -> 6.dp
            isCompactHeight -> 8.dp
            else -> 12.dp
        },
        bottomBarPaddingBottom = when {
            isWideStage -> 14.dp
            isUltraCompact -> 6.dp
            isCompactHeight -> 8.dp
            else -> 12.dp
        },
        centerPlayOrbSize = when {
            isUltraCompact -> 46.dp
            isCompactHeight -> 54.dp
            isWideStage -> 74.dp
            else -> 64.dp
        },
        centerSkipOrbSize = when {
            isUltraCompact -> 34.dp
            isCompactHeight -> 40.dp
            isWideStage -> 52.dp
            else -> 46.dp
        },
        centerTransportSpacing = when {
            isUltraCompact -> 16.dp
            isCompactHeight -> 22.dp
            isWideStage -> 34.dp
            else -> 26.dp
        },
        subtitleBottomWhenHudVisible = when {
            isUltraCompact -> 38.dp
            isCompactHeight -> 44.dp
            isWideStage -> 70.dp
            else -> 58.dp
        },
        subtitleBottomWhenHudHidden = when {
            isUltraCompact -> 8.dp
            isCompactHeight -> 12.dp
            isWideStage -> 22.dp
            else -> 16.dp
        },
        subtitleBaseFontSp = when {
            isUltraCompact -> 12.5f
            isCompactHeight -> 13.5f
            isWideStage -> 17.5f
            else -> 15.0f
        },
        translationBaseFontSp = when {
            isUltraCompact -> 10.5f
            isCompactHeight -> 11.2f
            isWideStage -> 13.8f
            else -> 12.0f
        },
        pillHeight = when {
            isUltraCompact -> 28.dp
            isCompactHeight -> 30.dp
            isWideStage -> 36.dp
            else -> 32.dp
        }
    )
}

/**
 * Guarantees the cinema HUD accent always pops over obsidian dark cinema glass,
 * lifting overly dark theme accents into a crisp luminous tone.
 */
private fun resolveCinemaPalette(themeAccent: Color): CinemaResolvedPalette {
    val lum = themeAccent.luminance()
    val safeAccent = when {
        lum < 0.22f -> lerp(themeAccent, Color(0xFFCCFF4D), 0.58f)
        lum < 0.36f -> lerp(themeAccent, Color.White, 0.28f)
        else -> themeAccent
    }
    val brightAccent = lerp(safeAccent, Color.White, 0.36f)
    val softAccent = safeAccent.copy(alpha = 0.22f)
    val onAccent = if (safeAccent.luminance() > 0.42f) Color(0xFF0A0C12) else Color(0xFFFAFCFF)

    return CinemaResolvedPalette(
        accent = safeAccent,
        accentBright = brightAccent,
        accentSoft = softAccent,
        onAccent = onAccent,
        glassDark = Color(0xC8080B12),
        glassElevated = Color(0xE00C101A),
        glassBorder = Color(0x33FFFFFF),
        glassHighlightRim = Color(0x52FFFFFF),
        primaryInk = Color(0xFFFCFDFF),
        secondaryInk = Color(0xD6E4EAF6),
        mutedInk = Color(0xA6BAC6DC),
        sponsorMint = Color(0xFF3EF0A6),
        sponsorMintDark = Color(0xFF082218),
        scrimEdgeDeep = Color(0xD604060A),
        scrimEdgeMid = Color(0x6E04060A),
        downloadAmber = Color(0xFFFFD166)
    )
}

/**
 * Formats millisecond playback positions into cinema timecode `MM:SS` or `H:MM:SS`.
 */
private fun formatCinemaTimecode(ms: Long): String {
    val safeMs = ms.coerceAtLeast(0L)
    val totalSec = safeMs / 1000L
    val hours = totalSec / 3600L
    val minutes = (totalSec % 3600L) / 60L
    val seconds = totalSec % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

/**
 * Formats remaining duration as a signed cinema countdown `-MM:SS`.
 */
private fun formatCinemaRemainingTimecode(positionMs: Long, durationMs: Long): String {
    val remaining = (durationMs - positionMs).coerceAtLeast(0L)
    return "-${formatCinemaTimecode(remaining)}"
}

/**
 * Formats a SponsorBlock intro offset into a compact badge string such as `+0:14` or `+1:02`.
 */
private fun formatSponsorOffsetBadge(offsetMs: Long): String {
    val safeSec = ((offsetMs.coerceAtLeast(0L) + 500L) / 1000L).coerceAtLeast(1L)
    val mins = safeSec / 60L
    val secs = safeSec % 60L
    return if (mins > 0L) {
        String.format(Locale.US, "+%d:%02d", mins, secs)
    } else {
        String.format(Locale.US, "+0:%02d", secs)
    }
}

/**
 * Flagship Cinema Music Video Stage Overlay & HUD for BOUNZE!.
 *
 * Wraps or overlays the active video viewport with:
 * - Adaptive top & bottom optical gradient scrims and optional cinema framing mattes
 * - Smooth tap-to-reveal & auto-hiding studio HUD controls with optional screen touch lock
 * - Clean top cinema control bar (`AUDIO`, track title/artist, SponsorBlock skip badge,
 *   `FILL`/`FIT` aspect switch, `LYRICS` toggle, `PIP`, `SAVE MP4`, and quick style sheet)
 * - Center gesture transport orbs (Previous / Play-Pause Medallion / Next) with tactile
 *   double-tap left/right/center luminous ripple indicators
 * - Live floating lower-third cinema subtitles / synced lyrics ribbon with italic translations
 *   animated via `AnimatedContent`
 * - Precision bottom glowing progress scrubber rail with tabular timestamps & SponsorBlock zone
 */
@Composable
fun BounzeCinemaVideoHudOverlay(
    trackTitle: String,
    trackArtist: String,
    isVideoPlaying: Boolean,
    activeLyricLine: String,
    activeTranslationLine: String = "",
    positionMs: Long,
    durationMs: Long,
    sponsorOffsetMs: Long = 0L,
    showOverlayLyrics: Boolean,
    videoAspectFill: Boolean,
    onToggleOverlayLyrics: () -> Unit,
    onToggleAspectFill: () -> Unit,
    onPrevTrack: () -> Unit,
    onTogglePlay: () -> Unit,
    onNextTrack: () -> Unit,
    onSwitchToAudio: () -> Unit,
    onEnterPip: () -> Unit,
    onDownloadVideo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val haptics = LocalHapticFeedback.current
    val palette = remember(tokens.palette.accent) {
        resolveCinemaPalette(tokens.palette.accent)
    }

    // Interactive HUD visibility & lock states
    var isHudVisible by remember { mutableStateOf(true) }
    var isHudLocked by remember { mutableStateOf(false) }
    var showLockedPrompt by remember { mutableStateOf(false) }
    var isStyleSheetOpen by remember { mutableStateOf(false) }
    var hudInteractionSeq by remember { mutableIntStateOf(0) }
    var lockPromptSeq by remember { mutableIntStateOf(0) }

    // Cinema HUD local aesthetic preferences
    var preferences by remember { mutableStateOf(CinemaHudPreferences()) }

    // Ephemeral feedback layers: double-tap ripple, action toast, download shimmer pulse
    var doubleTapEvent by remember { mutableStateOf<CinemaDoubleTapEvent?>(null) }
    var toastMessage by remember { mutableStateOf<CinemaToastMessage?>(null) }
    var isDownloadPulseActive by remember { mutableStateOf(false) }
    var downloadPulseSeq by remember { mutableIntStateOf(0) }

    // Stage pixel dimensions for accurate double-tap zone math
    var stagePixelSize by remember { mutableStateOf(IntSize.Zero) }

    // Keep latest callbacks accessible inside long-lived pointerInput handlers
    val latestIsPlaying by rememberUpdatedState(isVideoPlaying)
    val latestIsHudVisible by rememberUpdatedState(isHudVisible)
    val latestIsHudLocked by rememberUpdatedState(isHudLocked)
    val latestIsStyleSheetOpen by rememberUpdatedState(isStyleSheetOpen)
    val latestOnPrevTrack by rememberUpdatedState(onPrevTrack)
    val latestOnTogglePlay by rememberUpdatedState(onTogglePlay)
    val latestOnNextTrack by rememberUpdatedState(onNextTrack)

    fun registerHudInteraction() {
        hudInteractionSeq += 1
    }

    fun emitCinemaToast(badge: String, text: String, accentHighlight: Boolean = false) {
        toastMessage = CinemaToastMessage(
            sequenceId = (toastMessage?.sequenceId ?: 0) + 1,
            badge = badge,
            text = text,
            isAccentHighlight = accentHighlight
        )
    }

    // Auto-hide HUD cleanly while video plays (remains gently accessible while paused or editing style)
    LaunchedEffect(isHudVisible, isVideoPlaying, hudInteractionSeq, isHudLocked, isStyleSheetOpen) {
        if (isHudLocked) {
            isHudVisible = false
            isStyleSheetOpen = false
            return@LaunchedEffect
        }
        if (isHudVisible && isVideoPlaying && !isStyleSheetOpen) {
            delay(CINEMA_HUD_AUTO_HIDE_MS)
            isHudVisible = false
        }
    }

    // Auto-hide locked unlock pill
    LaunchedEffect(showLockedPrompt, lockPromptSeq) {
        if (showLockedPrompt) {
            delay(CINEMA_LOCK_BADGE_AUTO_HIDE_MS)
            showLockedPrompt = false
        }
    }

    // Auto-clear ephemeral cinema toast
    LaunchedEffect(toastMessage?.sequenceId) {
        val current = toastMessage ?: return@LaunchedEffect
        delay(CINEMA_TOAST_DURATION_MS)
        if (toastMessage?.sequenceId == current.sequenceId) {
            toastMessage = null
        }
    }

    // Auto-clear double-tap gesture ripple
    LaunchedEffect(doubleTapEvent?.sequenceId) {
        val current = doubleTapEvent ?: return@LaunchedEffect
        delay(CINEMA_DOUBLE_TAP_RIPPLE_MS)
        if (doubleTapEvent?.sequenceId == current.sequenceId) {
            doubleTapEvent = null
        }
    }

    // Download pill confirmation shimmer cycle
    LaunchedEffect(downloadPulseSeq) {
        if (downloadPulseSeq > 0) {
            isDownloadPulseActive = true
            delay(CINEMA_DOWNLOAD_PULSE_MS)
            isDownloadPulseActive = false
        }
    }

    // Normalized progress fraction
    val safeDurationMs = durationMs.coerceAtLeast(0L)
    val safePositionMs = positionMs.coerceIn(0L, if (safeDurationMs > 0L) safeDurationMs else Long.MAX_VALUE)
    val progressFraction = remember(safePositionMs, safeDurationMs) {
        if (safeDurationMs > 0L) {
            (safePositionMs.toFloat() / safeDurationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
    }
    val sponsorFraction = remember(sponsorOffsetMs, safeDurationMs) {
        if (sponsorOffsetMs > 0L && safeDurationMs > 0L) {
            (sponsorOffsetMs.toFloat() / safeDurationMs.toFloat()).coerceIn(0.01f, 0.35f)
        } else {
            0f
        }
    }

    val effectiveHudVisible = isHudVisible && !isHudLocked

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { stagePixelSize = it }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        if (latestIsHudLocked) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showLockedPrompt = true
                            lockPromptSeq += 1
                        } else if (latestIsStyleSheetOpen) {
                            isStyleSheetOpen = false
                            registerHudInteraction()
                        } else {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            isHudVisible = !latestIsHudVisible
                            if (isHudVisible) {
                                registerHudInteraction()
                            }
                        }
                    },
                    onDoubleTap = { tapOffset ->
                        if (latestIsHudLocked) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showLockedPrompt = true
                            lockPromptSeq += 1
                            return@detectTapGestures
                        }
                        val widthPx = stagePixelSize.width.coerceAtLeast(1).toFloat()
                        val heightPx = stagePixelSize.height.coerceAtLeast(1).toFloat()
                        val normX = (tapOffset.x / widthPx).coerceIn(0f, 1f)
                        val normY = (tapOffset.y / heightPx).coerceIn(0f, 1f)

                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        when {
                            normX < 0.34f -> {
                                doubleTapEvent = CinemaDoubleTapEvent(
                                    sequenceId = (doubleTapEvent?.sequenceId ?: 0) + 1,
                                    zone = CinemaDoubleTapZone.LEFT_PREV,
                                    normalizedTapX = normX,
                                    normalizedTapY = normY,
                                    label = "PREV TRACK"
                                )
                                latestOnPrevTrack()
                            }
                            normX > 0.66f -> {
                                doubleTapEvent = CinemaDoubleTapEvent(
                                    sequenceId = (doubleTapEvent?.sequenceId ?: 0) + 1,
                                    zone = CinemaDoubleTapZone.RIGHT_NEXT,
                                    normalizedTapX = normX,
                                    normalizedTapY = normY,
                                    label = "NEXT TRACK"
                                )
                                latestOnNextTrack()
                            }
                            else -> {
                                doubleTapEvent = CinemaDoubleTapEvent(
                                    sequenceId = (doubleTapEvent?.sequenceId ?: 0) + 1,
                                    zone = CinemaDoubleTapZone.CENTER_TOGGLE,
                                    normalizedTapX = normX,
                                    normalizedTapY = normY,
                                    label = if (latestIsPlaying) "PAUSED" else "PLAYING"
                                )
                                latestOnTogglePlay()
                            }
                        }
                        registerHudInteraction()
                    }
                )
            }
    ) {
        val metrics = remember(maxWidth, maxHeight) {
            computeCinemaLayoutMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        }

        // 1. CINEMA EDGE AMBIENT FRAME, SCRIMS & OPTIONAL MATTE / VIEWFINDER OVERLAY
        CinemaAmbientFrameLayer(
            hudVisible = effectiveHudVisible,
            isVideoPlaying = isVideoPlaying,
            mattePreset = preferences.mattePreset,
            palette = palette,
            metrics = metrics,
            modifier = Modifier.fillMaxSize()
        )

        // 2. DOUBLE-TAP GESTURE LUMINOUS RIPPLE LAYER
        CinemaDoubleTapRippleOverlay(
            event = doubleTapEvent,
            palette = palette,
            displayFont = tokens.displayFont,
            monoFont = tokens.monoFont,
            modifier = Modifier.fillMaxSize()
        )

        // 3. LIVE FLOATING CINEMA SUBTITLES / SYNCED LYRICS RIBBON
        // Glides smoothly above the progress scrubber when HUD is revealed, and settles
        // cleanly into the cinema lower-third safe zone when HUD auto-hides.
        val animatedSubtitleBottomPadding by animateDpAsState(
            targetValue = if (effectiveHudVisible) {
                metrics.subtitleBottomWhenHudVisible
            } else {
                metrics.subtitleBottomWhenHudHidden
            },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "cinemaSubtitleLift"
        )

        CinemaFloatingLyricsRibbon(
            showOverlayLyrics = showOverlayLyrics,
            activeLyricLine = activeLyricLine,
            activeTranslationLine = activeTranslationLine,
            isVideoPlaying = isVideoPlaying,
            hudVisible = effectiveHudVisible,
            subtitleStyle = preferences.subtitleStyle,
            subtitleScale = preferences.subtitleScale,
            palette = palette,
            metrics = metrics,
            displayFont = tokens.displayFont,
            bodyFont = tokens.bodyFont,
            monoFont = tokens.monoFont,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    start = metrics.horizontalInset + 6.dp,
                    end = metrics.horizontalInset + 6.dp,
                    bottom = animatedSubtitleBottomPadding
                )
        )

        // 4. TOP CINEMA BAR (AUDIO pill, Track Title/Artist, SponsorBlock badge, FILL/FIT, LYRICS, PIP, SAVE MP4)
        AnimatedVisibility(
            visible = effectiveHudVisible,
            enter = fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                slideInVertically(tween(260, easing = FastOutSlowInEasing)) { -it / 3 },
            exit = fadeOut(tween(260, easing = FastOutLinearInEasing)) +
                slideOutVertically(tween(240, easing = FastOutLinearInEasing)) { -it / 4 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
        ) {
            CinemaTopControlBar(
                trackTitle = trackTitle,
                trackArtist = trackArtist,
                isVideoPlaying = isVideoPlaying,
                sponsorOffsetMs = sponsorOffsetMs,
                showOverlayLyrics = showOverlayLyrics,
                videoAspectFill = videoAspectFill,
                isDownloadPulseActive = isDownloadPulseActive,
                isStyleSheetOpen = isStyleSheetOpen,
                palette = palette,
                metrics = metrics,
                displayFont = tokens.displayFont,
                bodyFont = tokens.bodyFont,
                monoFont = tokens.monoFont,
                onSwitchToAudio = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSwitchToAudio()
                },
                onToggleAspectFill = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    registerHudInteraction()
                    emitCinemaToast(
                        badge = "ASPECT",
                        text = if (videoAspectFill) "FIT TO FRAME" else "FILL CINEMA FRAME",
                        accentHighlight = !videoAspectFill
                    )
                    onToggleAspectFill()
                },
                onToggleOverlayLyrics = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    registerHudInteraction()
                    emitCinemaToast(
                        badge = "LYRICS",
                        text = if (showOverlayLyrics) "SUBTITLES HIDDEN" else "LIVE SUBTITLES ON",
                        accentHighlight = !showOverlayLyrics
                    )
                    onToggleOverlayLyrics()
                },
                onEnterPip = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    registerHudInteraction()
                    emitCinemaToast(
                        badge = "PIP",
                        text = "LAUNCHING FLOATING WINDOW",
                        accentHighlight = true
                    )
                    onEnterPip()
                },
                onDownloadVideo = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    registerHudInteraction()
                    downloadPulseSeq += 1
                    emitCinemaToast(
                        badge = "MP4",
                        text = "PREPARING VIDEO SAVE",
                        accentHighlight = true
                    )
                    onDownloadVideo()
                },
                onSponsorBadgeTap = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    registerHudInteraction()
                    emitCinemaToast(
                        badge = "SYNC",
                        text = "INTRO OFFSET ALIGNED ${formatSponsorOffsetBadge(sponsorOffsetMs)}",
                        accentHighlight = true
                    )
                },
                onToggleStyleSheet = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    isStyleSheetOpen = !isStyleSheetOpen
                    registerHudInteraction()
                },
                onLockHud = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    isStyleSheetOpen = false
                    isHudLocked = true
                    isHudVisible = false
                    showLockedPrompt = true
                    lockPromptSeq += 1
                }
            )
        }

        // 5. CENTER GESTURE TRANSPORT ORBS (PREV / PLAY-PAUSE MEDALLION / NEXT)
        AnimatedVisibility(
            visible = effectiveHudVisible && !isStyleSheetOpen,
            enter = fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                scaleIn(
                    initialScale = 0.88f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                ),
            exit = fadeOut(tween(200, easing = FastOutLinearInEasing)) +
                scaleOut(targetScale = 0.92f, animationSpec = tween(180)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            CinemaCenterTransportCluster(
                isVideoPlaying = isVideoPlaying,
                palette = palette,
                metrics = metrics,
                monoFont = tokens.monoFont,
                onPrevTrack = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    registerHudInteraction()
                    onPrevTrack()
                },
                onTogglePlay = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    registerHudInteraction()
                    onTogglePlay()
                },
                onNextTrack = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    registerHudInteraction()
                    onNextTrack()
                }
            )
        }

        // 6. BOTTOM PRECISION CINEMA PROGRESS SCRUBBER RAIL
        AnimatedVisibility(
            visible = effectiveHudVisible,
            enter = fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 3 },
            exit = fadeOut(tween(260, easing = FastOutLinearInEasing)) +
                slideOutVertically(tween(240, easing = FastOutLinearInEasing)) { it / 4 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            CinemaBottomProgressScrubber(
                positionMs = safePositionMs,
                durationMs = safeDurationMs,
                progressFraction = progressFraction,
                sponsorOffsetMs = sponsorOffsetMs,
                sponsorFraction = sponsorFraction,
                isVideoPlaying = isVideoPlaying,
                videoAspectFill = videoAspectFill,
                showRemainingTime = preferences.showRemainingTime,
                palette = palette,
                metrics = metrics,
                monoFont = tokens.monoFont,
                onToggleTimeDisplayMode = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    registerHudInteraction()
                    preferences = preferences.copy(showRemainingTime = !preferences.showRemainingTime)
                },
                onScrubRailTapped = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    registerHudInteraction()
                }
            )
        }

        // 7. AMBIENT BOTTOM EDGE PROGRESS HAIRLINE (visible subtly when HUD is hidden)
        AnimatedVisibility(
            visible = !effectiveHudVisible && preferences.showAmbientProgressHairline && safeDurationMs > 0L,
            enter = fadeIn(tween(340)),
            exit = fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            CinemaAmbientHairlineProgress(
                progressFraction = progressFraction,
                sponsorFraction = sponsorFraction,
                palette = palette
            )
        }

        // 8. COMPACT CINEMA STYLE STUDIO QUICK SHEET (Subtitle Theme, Scale, Matte Frame)
        AnimatedVisibility(
            visible = effectiveHudVisible && isStyleSheetOpen,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.94f, animationSpec = tween(200)),
            exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.95f, animationSpec = tween(160)),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = metrics.horizontalInset + 8.dp)
        ) {
            CinemaStudioQuickSheet(
                preferences = preferences,
                palette = palette,
                metrics = metrics,
                displayFont = tokens.displayFont,
                monoFont = tokens.monoFont,
                onUpdatePreferences = { updated ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    preferences = updated
                    registerHudInteraction()
                },
                onClose = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    isStyleSheetOpen = false
                    registerHudInteraction()
                }
            )
        }

        // 9. NON-INTRUSIVE FLOATING ACTION TOAST FEEDBACK
        CinemaToastFeedbackPill(
            toast = toastMessage,
            palette = palette,
            metrics = metrics,
            monoFont = tokens.monoFont,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(
                    top = if (effectiveHudVisible) {
                        metrics.topBarPaddingTop + metrics.pillHeight + 14.dp
                    } else {
                        metrics.topBarPaddingTop + 4.dp
                    }
                )
        )

        // 10. HUD TOUCH-LOCK UNLOCK PILL
        AnimatedVisibility(
            visible = isHudLocked && showLockedPrompt,
            enter = fadeIn(tween(180)) + slideInVertically(tween(200)) { -it / 2 },
            exit = fadeOut(tween(220)) + slideOutVertically(tween(200)) { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = metrics.topBarPaddingTop + 4.dp)
        ) {
            CinemaLockedBadgeOverlay(
                palette = palette,
                monoFont = tokens.monoFont,
                onUnlock = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    isHudLocked = false
                    showLockedPrompt = false
                    isHudVisible = true
                    registerHudInteraction()
                    emitCinemaToast(
                        badge = "HUD",
                        text = "CONTROLS UNLOCKED",
                        accentHighlight = true
                    )
                }
            )
        }
    }
}

// =================================================================================================
// SECTION 1: CINEMA EDGE AMBIENT FRAME, OPTICAL SCRIMS & OPTIONAL VIEWFINDER / MATTE OVERLAYS
// =================================================================================================

@Composable
private fun CinemaAmbientFrameLayer(
    hudVisible: Boolean,
    isVideoPlaying: Boolean,
    mattePreset: CinemaMattePreset,
    palette: CinemaResolvedPalette,
    metrics: CinemaStageLayoutMetrics,
    modifier: Modifier = Modifier
) {
    val hudAlpha by animateFloatAsState(
        targetValue = if (hudVisible) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (hudVisible) 240 else 320,
            easing = FastOutSlowInEasing
        ),
        label = "cinemaScrimAlpha"
    )

    val ambientTransition = rememberInfiniteTransition(label = "cinemaAmbientBreath")
    val breathingPhase by ambientTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cinemaBreathPhase"
    )
    val effectiveBreath = if (isVideoPlaying) breathingPhase else 0.35f

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        // Optional persistent matte / cinema frame preset (independent of HUD visibility)
        when (mattePreset) {
            CinemaMattePreset.ANAMORPHIC_239 -> {
                drawAnamorphicLetterboxMatte(
                    width = w,
                    height = h,
                    accent = palette.accent,
                    hudAlpha = hudAlpha
                )
            }
            CinemaMattePreset.VIEWFINDER -> {
                drawCinemaViewfinderReticle(
                    width = w,
                    height = h,
                    accent = palette.accent,
                    hudAlpha = hudAlpha,
                    isPlaying = isVideoPlaying,
                    breath = effectiveBreath
                )
            }
            CinemaMattePreset.AMBIENT_HALO -> {
                drawCinemaAmbientHaloFrame(
                    width = w,
                    height = h,
                    accent = palette.accent,
                    breath = effectiveBreath
                )
            }
            CinemaMattePreset.CLEAN -> {
                // Ultra-subtle cinema gate edge depth (barely perceptible, enhances contrast)
                val edgeH = h * 0.08f
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0x28000000), Color.Transparent),
                        startY = 0f,
                        endY = edgeH
                    ),
                    topLeft = Offset.Zero,
                    size = Size(w, edgeH)
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color(0x30000000)),
                        startY = h - edgeH,
                        endY = h
                    ),
                    topLeft = Offset(0f, h - edgeH),
                    size = Size(w, edgeH)
                )
            }
        }

        // Optical top & bottom HUD scrims with perceptual non-linear falloff so white text pops
        // cleanly over bright snow/sky footage while preserving the video center completely untouched.
        if (hudAlpha > 0.005f) {
            val topScrimDepth = (h * if (metrics.isCompactHeight) 0.44f else 0.36f).coerceAtLeast(80.dp.toPx())
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to palette.scrimEdgeDeep.copy(alpha = 0.88f * hudAlpha),
                        0.32f to palette.scrimEdgeMid.copy(alpha = 0.52f * hudAlpha),
                        0.68f to Color(0xFF04060A).copy(alpha = 0.16f * hudAlpha),
                        1.00f to Color.Transparent
                    ),
                    startY = 0f,
                    endY = topScrimDepth
                ),
                topLeft = Offset.Zero,
                size = Size(w, topScrimDepth)
            )

            val bottomScrimDepth = (h * if (metrics.isCompactHeight) 0.48f else 0.40f).coerceAtLeast(88.dp.toPx())
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to Color.Transparent,
                        0.30f to Color(0xFF04060A).copy(alpha = 0.18f * hudAlpha),
                        0.66f to palette.scrimEdgeMid.copy(alpha = 0.58f * hudAlpha),
                        1.00f to palette.scrimEdgeDeep.copy(alpha = 0.92f * hudAlpha)
                    ),
                    startY = h - bottomScrimDepth,
                    endY = h
                ),
                topLeft = Offset(0f, h - bottomScrimDepth),
                size = Size(w, bottomScrimDepth)
            )

            // Subtle radial center-softening vignette behind center transport controls
            val vignetteRadius = max(w, h) * 0.52f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF04060A).copy(alpha = 0.24f * hudAlpha),
                        Color(0xFF04060A).copy(alpha = 0.08f * hudAlpha),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = vignetteRadius
                ),
                radius = vignetteRadius,
                center = Offset(w * 0.5f, h * 0.5f)
            )

            // Delicate luminous top & bottom aperture hairlines
            val hairlineAlpha = (0.14f + 0.06f * effectiveBreath) * hudAlpha
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = hairlineAlpha),
                        palette.accent.copy(alpha = hairlineAlpha * 1.15f),
                        Color.White.copy(alpha = hairlineAlpha),
                        Color.Transparent
                    )
                ),
                start = Offset(w * 0.08f, 1.dp.toPx()),
                end = Offset(w * 0.92f, 1.dp.toPx()),
                strokeWidth = 1.dp.toPx()
            )

            // Precision cinema gate corner micro-brackets
            drawCinemaCornerBrackets(
                width = w,
                height = h,
                inset = (if (metrics.isWideStage) 10.dp else 6.dp).toPx(),
                armLength = (if (metrics.isWideStage) 14.dp else 9.dp).toPx(),
                strokeWidth = 1.25.dp.toPx(),
                color = Color.White.copy(alpha = 0.22f * hudAlpha)
            )
        }
    }
}

private fun DrawScope.drawAnamorphicLetterboxMatte(
    width: Float,
    height: Float,
    accent: Color,
    hudAlpha: Float
) {
    // Target theatrical 2.39:1 aspect ratio inside current frame
    val targetVisibleHeight = (width / 2.39f).coerceIn(height * 0.58f, height * 0.88f)
    val barHeight = ((height - targetVisibleHeight) * 0.5f).coerceAtLeast(8.dp.toPx())
    val matteColor = Color(0xF5030407)

    drawRect(
        color = matteColor,
        topLeft = Offset.Zero,
        size = Size(width, barHeight)
    )
    drawRect(
        color = matteColor,
        topLeft = Offset(0f, height - barHeight),
        size = Size(width, barHeight)
    )

    // Micro optical seam separating the anamorphic gate from the picture
    val seamColor = Color.White.copy(alpha = 0.10f + 0.08f * hudAlpha)
    val seamGlow = accent.copy(alpha = 0.12f * hudAlpha)
    drawLine(
        brush = Brush.horizontalGradient(
            listOf(Color.Transparent, seamColor, seamGlow, seamColor, Color.Transparent)
        ),
        start = Offset(0f, barHeight),
        end = Offset(width, barHeight),
        strokeWidth = 1.dp.toPx()
    )
    drawLine(
        brush = Brush.horizontalGradient(
            listOf(Color.Transparent, seamColor, seamGlow, seamColor, Color.Transparent)
        ),
        start = Offset(0f, height - barHeight),
        end = Offset(width, height - barHeight),
        strokeWidth = 1.dp.toPx()
    )
}

private fun DrawScope.drawCinemaViewfinderReticle(
    width: Float,
    height: Float,
    accent: Color,
    hudAlpha: Float,
    isPlaying: Boolean,
    breath: Float
) {
    val safeMarginX = width * 0.055f
    val safeMarginY = height * 0.075f
    val guideAlpha = 0.24f + 0.16f * hudAlpha
    val guideColor = Color.White.copy(alpha = guideAlpha)
    val strokePx = 1.15.dp.toPx()

    // Rule-of-thirds subtle intersection crosshairs
    val thirdX1 = width / 3f
    val thirdX2 = width * 2f / 3f
    val thirdY1 = height / 3f
    val thirdY2 = height * 2f / 3f
    val crossArm = 5.dp.toPx()

    val intersections = listOf(
        Offset(thirdX1, thirdY1),
        Offset(thirdX2, thirdY1),
        Offset(thirdX1, thirdY2),
        Offset(thirdX2, thirdY2)
    )
    intersections.forEach { pt ->
        drawLine(
            color = guideColor.copy(alpha = guideAlpha * 0.65f),
            start = Offset(pt.x - crossArm, pt.y),
            end = Offset(pt.x + crossArm, pt.y),
            strokeWidth = strokePx,
            cap = StrokeCap.Round
        )
        drawLine(
            color = guideColor.copy(alpha = guideAlpha * 0.65f),
            start = Offset(pt.x, pt.y - crossArm),
            end = Offset(pt.x, pt.y + crossArm),
            strokeWidth = strokePx,
            cap = StrokeCap.Round
        )
    }

    // Center focus bracket reticle (only subtle when HUD hidden so it never collides with play orb)
    val centerAlpha = (1f - hudAlpha) * 0.24f
    if (centerAlpha > 0.02f) {
        val cx = width * 0.5f
        val cy = height * 0.5f
        val r = 12.dp.toPx()
        drawLine(
            color = Color.White.copy(alpha = centerAlpha),
            start = Offset(cx - r, cy),
            end = Offset(cx - r * 0.45f, cy),
            strokeWidth = strokePx
        )
        drawLine(
            color = Color.White.copy(alpha = centerAlpha),
            start = Offset(cx + r * 0.45f, cy),
            end = Offset(cx + r, cy),
            strokeWidth = strokePx
        )
        drawLine(
            color = Color.White.copy(alpha = centerAlpha),
            start = Offset(cx, cy - r),
            end = Offset(cx, cy - r * 0.45f),
            strokeWidth = strokePx
        )
        drawLine(
            color = Color.White.copy(alpha = centerAlpha),
            start = Offset(cx, cy + r * 0.45f),
            end = Offset(cx, cy + r),
            strokeWidth = strokePx
        )
    }

    // Safe-action corner brackets
    drawCinemaCornerBrackets(
        width = width,
        height = height,
        inset = min(safeMarginX, safeMarginY),
        armLength = 15.dp.toPx(),
        strokeWidth = 1.4.dp.toPx(),
        color = guideColor
    )

    // Subtle live cinema gate tally dot in top-right safe area
    val tallyCenter = Offset(width - safeMarginX - 6.dp.toPx(), safeMarginY + 6.dp.toPx())
    val tallyColor = if (isPlaying) accent else Color(0xFFFF6B6B)
    val pulseRadius = 2.6.dp.toPx() * (0.9f + 0.25f * breath)
    drawCircle(
        color = tallyColor.copy(alpha = 0.28f * (0.5f + 0.5f * breath)),
        radius = pulseRadius * 2.2f,
        center = tallyCenter
    )
    drawCircle(
        color = tallyColor.copy(alpha = 0.85f),
        radius = pulseRadius,
        center = tallyCenter
    )
}

private fun DrawScope.drawCinemaAmbientHaloFrame(
    width: Float,
    height: Float,
    accent: Color,
    breath: Float
) {
    val glowAlpha = 0.16f + 0.10f * breath
    val sideDepth = width * 0.12f
    val verticalDepth = height * 0.14f

    // Left edge ambient glow
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(accent.copy(alpha = glowAlpha), Color.Transparent),
            startX = 0f,
            endX = sideDepth
        ),
        topLeft = Offset.Zero,
        size = Size(sideDepth, height)
    )
    // Right edge ambient glow
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, accent.copy(alpha = glowAlpha)),
            startX = width - sideDepth,
            endX = width
        ),
        topLeft = Offset(width - sideDepth, 0f),
        size = Size(sideDepth, height)
    )
    // Top edge whisper halo
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(accent.copy(alpha = glowAlpha * 0.72f), Color.Transparent),
            startY = 0f,
            endY = verticalDepth
        ),
        topLeft = Offset.Zero,
        size = Size(width, verticalDepth)
    )
    // Bottom edge whisper halo
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, accent.copy(alpha = glowAlpha * 0.82f)),
            startY = height - verticalDepth,
            endY = height
        ),
        topLeft = Offset(0f, height - verticalDepth),
        size = Size(width, verticalDepth)
    )

    // Crisp luminous outer cinema frame stroke
    drawRoundRect(
        color = accent.copy(alpha = 0.34f + 0.12f * breath),
        topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
        size = Size(width - 2.dp.toPx(), height - 2.dp.toPx()),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
        style = Stroke(width = 1.5.dp.toPx())
    )
}

private fun DrawScope.drawCinemaCornerBrackets(
    width: Float,
    height: Float,
    inset: Float,
    armLength: Float,
    strokeWidth: Float,
    color: Color
) {
    // Top-left
    drawLine(color, Offset(inset, inset), Offset(inset + armLength, inset), strokeWidth, StrokeCap.Round)
    drawLine(color, Offset(inset, inset), Offset(inset, inset + armLength), strokeWidth, StrokeCap.Round)
    // Top-right
    drawLine(color, Offset(width - inset - armLength, inset), Offset(width - inset, inset), strokeWidth, StrokeCap.Round)
    drawLine(color, Offset(width - inset, inset), Offset(width - inset, inset + armLength), strokeWidth, StrokeCap.Round)
    // Bottom-left
    drawLine(color, Offset(inset, height - inset), Offset(inset + armLength, height - inset), strokeWidth, StrokeCap.Round)
    drawLine(color, Offset(inset, height - inset - armLength), Offset(inset, height - inset), strokeWidth, StrokeCap.Round)
    // Bottom-right
    drawLine(color, Offset(width - inset - armLength, height - inset), Offset(width - inset, height - inset), strokeWidth, StrokeCap.Round)
    drawLine(color, Offset(width - inset, height - inset - armLength), Offset(width - inset, height - inset), strokeWidth, StrokeCap.Round)
}

/**
 * Floating ephemeral toast pill confirming aspect, lyrics, PiP, MP4 save, and SponsorBlock cues.
 */
@Composable
private fun CinemaToastFeedbackPill(
    toast: CinemaToastMessage?,
    palette: CinemaResolvedPalette,
    metrics: CinemaStageLayoutMetrics,
    monoFont: FontFamily,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = toast != null,
        enter = fadeIn(tween(170)) +
            slideInVertically(tween(200, easing = FastOutSlowInEasing)) { -it / 2 } +
            scaleIn(initialScale = 0.92f, animationSpec = tween(180)),
        exit = fadeOut(tween(200)) +
            slideOutVertically(tween(190)) { -it / 3 },
        modifier = modifier
    ) {
        val item = toast ?: return@AnimatedVisibility
        val pillShape = RoundedCornerShape(999.dp)
        Row(
            modifier = Modifier
                .shadow(10.dp, pillShape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(pillShape)
                .background(palette.glassElevated)
                .border(
                    width = 1.dp,
                    color = if (item.isAccentHighlight) {
                        palette.accent.copy(alpha = 0.65f)
                    } else {
                        palette.glassBorder
                    },
                    shape = pillShape
                )
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        if (item.isAccentHighlight) palette.accent else Color(0x28FFFFFF)
                    )
                    .padding(horizontal = 6.dp, vertical = 1.5.dp)
            ) {
                Text(
                    text = item.badge,
                    style = TextStyle(
                        fontFamily = monoFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (metrics.isUltraCompact) 8.5.sp else 9.5.sp,
                        letterSpacing = 0.7.sp
                    ),
                    color = if (item.isAccentHighlight) palette.onAccent else palette.primaryInk
                )
            }
            Text(
                text = item.text,
                style = TextStyle(
                    fontFamily = monoFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (metrics.isUltraCompact) 9.5.sp else 10.5.sp,
                    letterSpacing = 0.4.sp
                ),
                color = palette.primaryInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
        }
    }
}

/**
 * Minimal high-contrast unlock badge displayed briefly when the cinema screen is locked.
 */
@Composable
private fun CinemaLockedBadgeOverlay(
    palette: CinemaResolvedPalette,
    monoFont: FontFamily,
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "unlockPillScale"
    )
    val shape = RoundedCornerShape(999.dp)

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .shadow(12.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .background(palette.glassElevated)
            .border(1.2.dp, palette.accent.copy(alpha = 0.75f), shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onUnlock
            )
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CinemaPadlockGlyph(
            isLocked = true,
            tint = palette.accent,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = "HUD LOCKED  •  TAP TO UNLOCK",
            style = TextStyle(
                fontFamily = monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 10.5.sp,
                letterSpacing = 0.6.sp
            ),
            color = palette.primaryInk,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// =================================================================================================
// SECTION 2: TOP CINEMA CONTROL BAR & COMPACT CINEMA STYLE STUDIO QUICK SHEET
// =================================================================================================

@Composable
private fun CinemaTopControlBar(
    trackTitle: String,
    trackArtist: String,
    isVideoPlaying: Boolean,
    sponsorOffsetMs: Long,
    showOverlayLyrics: Boolean,
    videoAspectFill: Boolean,
    isDownloadPulseActive: Boolean,
    isStyleSheetOpen: Boolean,
    palette: CinemaResolvedPalette,
    metrics: CinemaStageLayoutMetrics,
    displayFont: FontFamily,
    bodyFont: FontFamily,
    monoFont: FontFamily,
    onSwitchToAudio: () -> Unit,
    onToggleAspectFill: () -> Unit,
    onToggleOverlayLyrics: () -> Unit,
    onEnterPip: () -> Unit,
    onDownloadVideo: () -> Unit,
    onSponsorBadgeTap: () -> Unit,
    onToggleStyleSheet: () -> Unit,
    onLockHud: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeTitle = trackTitle.ifBlank { "Now Playing" }
    val safeArtist = trackArtist.ifBlank { "Music Video" }
    val showSponsorBadge = sponsorOffsetMs > 0L

    if (metrics.isWideStage) {
        // Single expansive theater bar for landscape & tablet stages
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(
                    start = metrics.horizontalInset,
                    end = metrics.horizontalInset,
                    top = metrics.topBarPaddingTop
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CinemaAudioReturnPill(
                palette = palette,
                pillHeight = metrics.pillHeight,
                monoFont = monoFont,
                compact = false,
                onClick = onSwitchToAudio
            )

            CinemaTrackIdentityHeader(
                title = safeTitle,
                artist = safeArtist,
                isVideoPlaying = isVideoPlaying,
                palette = palette,
                displayFont = displayFont,
                bodyFont = bodyFont,
                compact = false,
                modifier = Modifier.weight(1f)
            )

            if (showSponsorBadge) {
                CinemaSponsorSkipBadge(
                    sponsorOffsetMs = sponsorOffsetMs,
                    palette = palette,
                    pillHeight = metrics.pillHeight,
                    monoFont = monoFont,
                    compact = false,
                    onClick = onSponsorBadgeTap
                )
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                CinemaActionPillButton(
                    label = if (videoAspectFill) "FILL" else "FIT",
                    isActive = videoAspectFill,
                    palette = palette,
                    pillHeight = metrics.pillHeight,
                    monoFont = monoFont,
                    contentDesc = if (videoAspectFill) "Switch to Fit aspect" else "Switch to Fill aspect",
                    onClick = onToggleAspectFill,
                    leadingGlyph = { tint ->
                        CinemaAspectModeGlyph(
                            isFill = videoAspectFill,
                            tint = tint,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                )

                CinemaActionPillButton(
                    label = "LYRICS",
                    isActive = showOverlayLyrics,
                    palette = palette,
                    pillHeight = metrics.pillHeight,
                    monoFont = monoFont,
                    contentDesc = if (showOverlayLyrics) "Hide cinema subtitles" else "Show cinema subtitles",
                    onClick = onToggleOverlayLyrics,
                    leadingGlyph = { tint ->
                        CinemaSubtitlesGlyph(
                            enabled = showOverlayLyrics,
                            tint = tint,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                )

                CinemaActionPillButton(
                    label = "PIP",
                    isActive = false,
                    palette = palette,
                    pillHeight = metrics.pillHeight,
                    monoFont = monoFont,
                    contentDesc = "Enter Picture in Picture",
                    onClick = onEnterPip,
                    leadingGlyph = { tint ->
                        CinemaPipLaunchGlyph(
                            tint = tint,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                )

                CinemaDownloadMp4Pill(
                    isPulsing = isDownloadPulseActive,
                    palette = palette,
                    pillHeight = metrics.pillHeight,
                    monoFont = monoFont,
                    onClick = onDownloadVideo
                )

                CinemaIconCircleButton(
                    size = metrics.pillHeight,
                    isActive = isStyleSheetOpen,
                    palette = palette,
                    contentDesc = "Cinema HUD Style Options",
                    onClick = onToggleStyleSheet
                ) { tint ->
                    CinemaApertureSettingsGlyph(
                        tint = tint,
                        modifier = Modifier.size(15.dp)
                    )
                }

                CinemaIconCircleButton(
                    size = metrics.pillHeight,
                    isActive = false,
                    palette = palette,
                    contentDesc = "Lock Cinema HUD",
                    onClick = onLockHud
                ) { tint ->
                    CinemaPadlockGlyph(
                        isLocked = false,
                        tint = tint,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    } else if (metrics.isUltraCompact) {
        // Ultra-compact single-row scrollable cinema rail so center play orb stays unobstructed
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(
                    start = metrics.horizontalInset,
                    end = metrics.horizontalInset,
                    top = metrics.topBarPaddingTop
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CinemaAudioReturnPill(
                palette = palette,
                pillHeight = metrics.pillHeight,
                monoFont = monoFont,
                compact = true,
                onClick = onSwitchToAudio
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (showSponsorBadge) {
                    CinemaSponsorSkipBadge(
                        sponsorOffsetMs = sponsorOffsetMs,
                        palette = palette,
                        pillHeight = metrics.pillHeight,
                        monoFont = monoFont,
                        compact = true,
                        onClick = onSponsorBadgeTap
                    )
                }
                CinemaActionPillButton(
                    label = if (videoAspectFill) "FILL" else "FIT",
                    isActive = videoAspectFill,
                    palette = palette,
                    pillHeight = metrics.pillHeight,
                    monoFont = monoFont,
                    compact = true,
                    contentDesc = "Toggle Video Aspect",
                    onClick = onToggleAspectFill,
                    leadingGlyph = { tint ->
                        CinemaAspectModeGlyph(
                            isFill = videoAspectFill,
                            tint = tint,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                )
                CinemaActionPillButton(
                    label = "LYRICS",
                    isActive = showOverlayLyrics,
                    palette = palette,
                    pillHeight = metrics.pillHeight,
                    monoFont = monoFont,
                    compact = true,
                    contentDesc = "Toggle Overlay Lyrics",
                    onClick = onToggleOverlayLyrics,
                    leadingGlyph = { tint ->
                        CinemaSubtitlesGlyph(
                            enabled = showOverlayLyrics,
                            tint = tint,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                )
                CinemaActionPillButton(
                    label = "PIP",
                    isActive = false,
                    palette = palette,
                    pillHeight = metrics.pillHeight,
                    monoFont = monoFont,
                    compact = true,
                    contentDesc = "Picture in Picture",
                    onClick = onEnterPip,
                    leadingGlyph = { tint ->
                        CinemaPipLaunchGlyph(
                            tint = tint,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                )
                CinemaDownloadMp4Pill(
                    isPulsing = isDownloadPulseActive,
                    palette = palette,
                    pillHeight = metrics.pillHeight,
                    monoFont = monoFont,
                    compact = true,
                    onClick = onDownloadVideo
                )
            }
        }
    } else {
        // Balanced two-tier portrait 16:9 cinema bar:
        // Tier 1: AUDIO return pill + Track Title & Artist + SponsorBlock badge + Tune/Lock
        // Tier 2: Crisp horizontal pill rail (FILL/FIT, LYRICS, PIP, SAVE MP4)
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(
                    start = metrics.horizontalInset,
                    end = metrics.horizontalInset,
                    top = metrics.topBarPaddingTop
                ),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CinemaAudioReturnPill(
                    palette = palette,
                    pillHeight = metrics.pillHeight,
                    monoFont = monoFont,
                    compact = true,
                    onClick = onSwitchToAudio
                )

                CinemaTrackIdentityHeader(
                    title = safeTitle,
                    artist = safeArtist,
                    isVideoPlaying = isVideoPlaying,
                    palette = palette,
                    displayFont = displayFont,
                    bodyFont = bodyFont,
                    compact = true,
                    modifier = Modifier.weight(1f)
                )

                if (showSponsorBadge) {
                    CinemaSponsorSkipBadge(
                        sponsorOffsetMs = sponsorOffsetMs,
                        palette = palette,
                        pillHeight = 26.dp,
                        monoFont = monoFont,
                        compact = true,
                        onClick = onSponsorBadgeTap
                    )
                }

                CinemaIconCircleButton(
                    size = 28.dp,
                    isActive = isStyleSheetOpen,
                    palette = palette,
                    contentDesc = "Cinema HUD Style Options",
                    onClick = onToggleStyleSheet
                ) { tint ->
                    CinemaApertureSettingsGlyph(
                        tint = tint,
                        modifier = Modifier.size(13.dp)
                    )
                }

                CinemaIconCircleButton(
                    size = 28.dp,
                    isActive = false,
                    palette = palette,
                    contentDesc = "Lock Cinema HUD",
                    onClick = onLockHud
                ) { tint ->
                    CinemaPadlockGlyph(
                        isLocked = false,
                        tint = tint,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CinemaActionPillButton(
                    label = if (videoAspectFill) "FILL" else "FIT",
                    isActive = videoAspectFill,
                    palette = palette,
                    pillHeight = 27.dp,
                    monoFont = monoFont,
                    compact = true,
                    contentDesc = if (videoAspectFill) "Switch to Fit aspect" else "Switch to Fill aspect",
                    onClick = onToggleAspectFill,
                    leadingGlyph = { tint ->
                        CinemaAspectModeGlyph(
                            isFill = videoAspectFill,
                            tint = tint,
                            modifier = Modifier.size(12.5.dp)
                        )
                    }
                )

                CinemaActionPillButton(
                    label = "LYRICS",
                    isActive = showOverlayLyrics,
                    palette = palette,
                    pillHeight = 27.dp,
                    monoFont = monoFont,
                    compact = true,
                    contentDesc = if (showOverlayLyrics) "Hide cinema subtitles" else "Show cinema subtitles",
                    onClick = onToggleOverlayLyrics,
                    leadingGlyph = { tint ->
                        CinemaSubtitlesGlyph(
                            enabled = showOverlayLyrics,
                            tint = tint,
                            modifier = Modifier.size(12.5.dp)
                        )
                    }
                )

                CinemaActionPillButton(
                    label = "PIP",
                    isActive = false,
                    palette = palette,
                    pillHeight = 27.dp,
                    monoFont = monoFont,
                    compact = true,
                    contentDesc = "Enter Picture in Picture",
                    onClick = onEnterPip,
                    leadingGlyph = { tint ->
                        CinemaPipLaunchGlyph(
                            tint = tint,
                            modifier = Modifier.size(12.5.dp)
                        )
                    }
                )

                CinemaDownloadMp4Pill(
                    isPulsing = isDownloadPulseActive,
                    palette = palette,
                    pillHeight = 27.dp,
                    monoFont = monoFont,
                    compact = true,
                    onClick = onDownloadVideo
                )
            }
        }
    }
}

/**
 * Tactile glass back-to-audio switcher pill (`AUDIO`).
 */
@Composable
private fun CinemaAudioReturnPill(
    palette: CinemaResolvedPalette,
    pillHeight: Dp,
    monoFont: FontFamily,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "audioPillScale"
    )
    val shape = RoundedCornerShape(999.dp)

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .height(pillHeight)
            .shadow(6.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xE8161C29), Color(0xDC090C14))
                )
            )
            .border(1.1.dp, palette.glassHighlightRim, shape)
            .semantics { contentDescription = "Switch back to Audio mode" }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = if (compact) 9.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        CinemaAudioHeadphonesGlyph(
            tint = palette.accent,
            modifier = Modifier.size(if (compact) 13.dp else 15.dp)
        )
        Text(
            text = "AUDIO",
            style = TextStyle(
                fontFamily = monoFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (compact) 9.5.sp else 10.5.sp,
                letterSpacing = 0.7.sp
            ),
            color = palette.primaryInk,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Crisp high-contrast track title & artist stack with live animated harmonic pulse indicator.
 */
@Composable
private fun CinemaTrackIdentityHeader(
    title: String,
    artist: String,
    isVideoPlaying: Boolean,
    palette: CinemaResolvedPalette,
    displayFont: FontFamily,
    bodyFont: FontFamily,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val textOpticalShadow = remember {
        Shadow(
            color = Color(0xCC000000),
            offset = Offset(0f, 1.5f),
            blurRadius = 6f
        )
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CinemaLiveEqualizerMiniGlyph(
                isPlaying = isVideoPlaying,
                tint = if (isVideoPlaying) palette.accent else palette.mutedInk,
                modifier = Modifier.size(width = 11.dp, height = 10.dp)
            )
            Text(
                text = title,
                style = TextStyle(
                    fontFamily = displayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 12.5.sp else 14.5.sp,
                    letterSpacing = 0.1.sp,
                    shadow = textOpticalShadow
                ),
                color = palette.primaryInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
        }
        Text(
            text = artist,
            style = TextStyle(
                fontFamily = bodyFont,
                fontWeight = FontWeight.Medium,
                fontSize = if (compact) 10.5.sp else 11.8.sp,
                shadow = textOpticalShadow
            ),
            color = palette.secondaryInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 17.dp),
            softWrap = false,
        )
    }
}

/**
 * Luminous emerald SponsorBlock intro-skip indicator badge displayed when `sponsorOffsetMs > 0L`.
 */
@Composable
private fun CinemaSponsorSkipBadge(
    sponsorOffsetMs: Long,
    palette: CinemaResolvedPalette,
    pillHeight: Dp,
    monoFont: FontFamily,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "sponsorBadgeScale"
    )
    val shape = RoundedCornerShape(999.dp)
    val offsetLabel = remember(sponsorOffsetMs) { formatSponsorOffsetBadge(sponsorOffsetMs) }

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .height(pillHeight)
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        palette.sponsorMintDark.copy(alpha = 0.92f),
                        Color(0xE00A2E20)
                    )
                )
            )
            .border(1.1.dp, palette.sponsorMint.copy(alpha = 0.72f), shape)
            .semantics { contentDescription = "Sponsor intro offset $offsetLabel" }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = if (compact) 7.dp else 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        CinemaSponsorShieldGlyph(
            tint = palette.sponsorMint,
            modifier = Modifier.size(if (compact) 11.5.dp else 13.dp)
        )
        Text(
            text = if (compact) "SB $offsetLabel" else "SKIP $offsetLabel",
            style = TextStyle(
                fontFamily = monoFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (compact) 8.8.sp else 9.8.sp,
                letterSpacing = 0.5.sp,
                fontFeatureSettings = "tnum"
            ),
            color = palette.sponsorMint,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Reusable frosted glass cinema action pill (`FILL`/`FIT`, `LYRICS`, `PIP`).
 */
@Composable
private fun CinemaActionPillButton(
    label: String,
    isActive: Boolean,
    palette: CinemaResolvedPalette,
    pillHeight: Dp,
    monoFont: FontFamily,
    contentDesc: String,
    onClick: () -> Unit,
    compact: Boolean = false,
    leadingGlyph: @Composable (Color) -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "actionPillScale"
    )
    val shape = RoundedCornerShape(999.dp)
    val contentTint = if (isActive) palette.onAccent else palette.primaryInk

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .height(pillHeight)
            .clip(shape)
            .background(
                if (isActive) {
                    Brush.verticalGradient(
                        colors = listOf(palette.accentBright, palette.accent)
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(Color(0xD4141926), palette.glassDark)
                    )
                }
            )
            .border(
                width = 1.dp,
                color = if (isActive) palette.accentBright.copy(alpha = 0.9f) else palette.glassBorder,
                shape = shape
            )
            .semantics { contentDescription = contentDesc }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = if (compact) 8.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        leadingGlyph(contentTint)
        Text(
            text = label,
            style = TextStyle(
                fontFamily = monoFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (compact) 9.sp else 10.sp,
                letterSpacing = 0.6.sp
            ),
            color = contentTint,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Dedicated `SAVE MP4` cinema pill with tactile download confirmation shimmer state.
 */
@Composable
private fun CinemaDownloadMp4Pill(
    isPulsing: Boolean,
    palette: CinemaResolvedPalette,
    pillHeight: Dp,
    monoFont: FontFamily,
    onClick: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "saveMp4Scale"
    )
    val shape = RoundedCornerShape(999.dp)
    val borderColor = if (isPulsing) palette.downloadAmber else palette.glassBorder
    val iconTint = if (isPulsing) palette.downloadAmber else palette.primaryInk

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .height(pillHeight)
            .clip(shape)
            .background(
                if (isPulsing) {
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xE6261E0D), Color(0xE618140C))
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(Color(0xD4141926), palette.glassDark)
                    )
                }
            )
            .border(1.dp, borderColor, shape)
            .semantics { contentDescription = "Save MP4 video" }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = if (compact) 8.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        CinemaDownloadMp4Glyph(
            isAnimating = isPulsing,
            tint = iconTint,
            modifier = Modifier.size(if (compact) 12.5.dp else 14.dp)
        )
        Text(
            text = if (isPulsing) "SAVING..." else "SAVE MP4",
            style = TextStyle(
                fontFamily = monoFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (compact) 9.sp else 10.sp,
                letterSpacing = 0.6.sp
            ),
            color = if (isPulsing) palette.downloadAmber else palette.primaryInk,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Circular dark frosted glass micro-button for Cinema Studio Settings and HUD Lock.
 */
@Composable
private fun CinemaIconCircleButton(
    size: Dp,
    isActive: Boolean,
    palette: CinemaResolvedPalette,
    contentDesc: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    glyph: @Composable (Color) -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "circleIconScale"
    )
    val tint = if (isActive) palette.onAccent else palette.primaryInk

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .size(size)
            .clip(CircleShape)
            .background(if (isActive) palette.accent else palette.glassDark)
            .border(
                width = 1.dp,
                color = if (isActive) palette.accentBright else palette.glassBorder,
                shape = CircleShape
            )
            .semantics { contentDescription = contentDesc }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        glyph(tint)
    }
}

/**
 * Compact floating Cinema HUD Studio sheet for tuning subtitle style, subtitle size,
 * anamorphic/viewfinder framing, and ambient hairline progress without leaving the video.
 */
@Composable
private fun CinemaStudioQuickSheet(
    preferences: CinemaHudPreferences,
    palette: CinemaResolvedPalette,
    metrics: CinemaStageLayoutMetrics,
    displayFont: FontFamily,
    monoFont: FontFamily,
    onUpdatePreferences: (CinemaHudPreferences) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(18.dp)
    val compact = metrics.isCompactHeight

    Column(
        modifier = modifier
            .widthIn(max = 390.dp)
            .fillMaxWidth()
            .shadow(20.dp, cardShape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(cardShape)
            .background(Color(0xEE090C14))
            .border(1.2.dp, palette.glassHighlightRim, cardShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {} // Consume taps inside sheet so stage does not dismiss
            )
            .padding(horizontal = 14.dp, vertical = if (compact) 10.dp else 13.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                CinemaApertureSettingsGlyph(
                    tint = palette.accent,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "CINEMA STAGE STUDIO",
                    style = TextStyle(
                        fontFamily = displayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        letterSpacing = 0.8.sp
                    ),
                    color = palette.primaryInk
                )
            }
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color(0x22FFFFFF))
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close Cinema Studio",
                    tint = palette.primaryInk,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        // Subtitle Style Selector
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = "SUBTITLE STYLE",
                style = TextStyle(
                    fontFamily = monoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp
                ),
                color = palette.mutedInk
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CinemaSubtitleStyle.entries.forEach { style ->
                    val selected = preferences.subtitleStyle == style
                    CinemaStudioChip(
                        label = style.shortLabel,
                        selected = selected,
                        palette = palette,
                        monoFont = monoFont,
                        onClick = {
                            onUpdatePreferences(preferences.copy(subtitleStyle = style))
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Frame Matte Selector + Subtitle Size Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1.45f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "FRAME MATTE",
                    style = TextStyle(
                        fontFamily = monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 0.8.sp
                    ),
                    color = palette.mutedInk
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    CinemaMattePreset.entries.forEach { matte ->
                        CinemaStudioChip(
                            label = matte.shortLabel,
                            selected = preferences.mattePreset == matte,
                            palette = palette,
                            monoFont = monoFont,
                            onClick = {
                                onUpdatePreferences(preferences.copy(mattePreset = matte))
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(0.85f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "SIZE",
                    style = TextStyle(
                        fontFamily = monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 0.8.sp
                    ),
                    color = palette.mutedInk
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CinemaSubtitleScale.entries.forEach { scale ->
                        CinemaStudioChip(
                            label = scale.label,
                            selected = preferences.subtitleScale == scale,
                            palette = palette,
                            monoFont = monoFont,
                            onClick = {
                                onUpdatePreferences(preferences.copy(subtitleScale = scale))
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Ambient Edge Progress Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0x14FFFFFF))
                .border(0.8.dp, palette.glassBorder, RoundedCornerShape(10.dp))
                .clickable {
                    onUpdatePreferences(
                        preferences.copy(
                            showAmbientProgressHairline = !preferences.showAmbientProgressHairline
                        )
                    )
                }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "AMBIENT EDGE PROGRESS BAR",
                style = TextStyle(
                    fontFamily = monoFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 9.5.sp,
                    letterSpacing = 0.6.sp
                ),
                color = palette.secondaryInk,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (preferences.showAmbientProgressHairline) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = if (preferences.showAmbientProgressHairline) "ON" else "OFF",
                    style = TextStyle(
                        fontFamily = monoFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 9.5.sp
                    ),
                    color = if (preferences.showAmbientProgressHairline) palette.accent else palette.mutedInk
                )
            }
        }
    }
}

@Composable
private fun CinemaStudioChip(
    label: String,
    selected: Boolean,
    palette: CinemaResolvedPalette,
    monoFont: FontFamily,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(9.dp)
    Box(
        modifier = modifier
            .height(27.dp)
            .clip(shape)
            .background(if (selected) palette.accent else Color(0x1AFFFFFF))
            .border(
                width = 1.dp,
                color = if (selected) palette.accentBright else Color(0x24FFFFFF),
                shape = shape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = monoFont,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                fontSize = 9.2.sp,
                letterSpacing = 0.3.sp
            ),
            color = if (selected) palette.onAccent else palette.primaryInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
        )
    }
}

// =================================================================================================
// SECTION 3: CENTER GESTURE TRANSPORT & DOUBLE-TAP LUMINOUS RIPPLE STAGE
// =================================================================================================

/**
 * Full-stage luminous double-tap gesture feedback layer:
 * - Left third double-tap: curved cinema wing flash + cascading triple rewind chevrons + `PREV TRACK`
 * - Right third double-tap: curved cinema wing flash + cascading triple forward chevrons + `NEXT TRACK`
 * - Center double-tap: expanding optical shutter pulse ring + `PLAYING` / `PAUSED`
 */
@Composable
private fun CinemaDoubleTapRippleOverlay(
    event: CinemaDoubleTapEvent?,
    palette: CinemaResolvedPalette,
    displayFont: FontFamily,
    monoFont: FontFamily,
    modifier: Modifier = Modifier
) {
    val activeEvent = event ?: return
    val progress = remember(activeEvent.sequenceId) { Animatable(0f) }

    LaunchedEffect(activeEvent.sequenceId) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = CINEMA_DOUBLE_TAP_RIPPLE_MS.toInt(),
                easing = FastOutSlowInEasing
            )
        )
    }

    val p = progress.value
    val fadeEnvelope = when {
        p < 0.16f -> (p / 0.16f)
        p > 0.68f -> (1f - ((p - 0.68f) / 0.32f)).coerceIn(0f, 1f)
        else -> 1f
    }

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f || fadeEnvelope <= 0.005f) return@Canvas

            when (activeEvent.zone) {
                CinemaDoubleTapZone.LEFT_PREV -> {
                    // Curved cinema wing flash along left edge
                    val wingCenter = Offset(-w * 0.14f, h * 0.5f)
                    val wingRadius = max(w * 0.48f, h * 0.62f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.accent.copy(alpha = 0.24f * fadeEnvelope),
                                Color.White.copy(alpha = 0.13f * fadeEnvelope),
                                Color.Transparent
                            ),
                            center = wingCenter,
                            radius = wingRadius
                        ),
                        radius = wingRadius,
                        center = wingCenter
                    )

                    // Expanding tap ripple ring originating at finger position
                    val tapOrigin = Offset(
                        x = (activeEvent.normalizedTapX * w).coerceIn(w * 0.06f, w * 0.34f),
                        y = (activeEvent.normalizedTapY * h).coerceIn(h * 0.18f, h * 0.82f)
                    )
                    val maxRipple = min(w, h) * 0.34f
                    val rippleRadius = maxRipple * (0.22f + 0.78f * p)
                    drawCircle(
                        color = palette.accent.copy(alpha = 0.48f * (1f - p) * fadeEnvelope),
                        radius = rippleRadius,
                        center = tapOrigin,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.28f * (1f - p) * fadeEnvelope),
                        radius = rippleRadius * 0.68f,
                        center = tapOrigin,
                        style = Stroke(width = 1.2.dp.toPx())
                    )

                    // Cascading triple left-pointing kinetic chevrons
                    drawKineticChevrons(
                        center = Offset(w * 0.19f, h * 0.47f),
                        pointingRight = false,
                        progress = p,
                        envelope = fadeEnvelope,
                        accent = palette.accentBright
                    )
                }

                CinemaDoubleTapZone.RIGHT_NEXT -> {
                    // Curved cinema wing flash along right edge
                    val wingCenter = Offset(w * 1.14f, h * 0.5f)
                    val wingRadius = max(w * 0.48f, h * 0.62f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.accent.copy(alpha = 0.24f * fadeEnvelope),
                                Color.White.copy(alpha = 0.13f * fadeEnvelope),
                                Color.Transparent
                            ),
                            center = wingCenter,
                            radius = wingRadius
                        ),
                        radius = wingRadius,
                        center = wingCenter
                    )

                    // Expanding tap ripple ring originating at finger position
                    val tapOrigin = Offset(
                        x = (activeEvent.normalizedTapX * w).coerceIn(w * 0.66f, w * 0.94f),
                        y = (activeEvent.normalizedTapY * h).coerceIn(h * 0.18f, h * 0.82f)
                    )
                    val maxRipple = min(w, h) * 0.34f
                    val rippleRadius = maxRipple * (0.22f + 0.78f * p)
                    drawCircle(
                        color = palette.accent.copy(alpha = 0.48f * (1f - p) * fadeEnvelope),
                        radius = rippleRadius,
                        center = tapOrigin,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.28f * (1f - p) * fadeEnvelope),
                        radius = rippleRadius * 0.68f,
                        center = tapOrigin,
                        style = Stroke(width = 1.2.dp.toPx())
                    )

                    // Cascading triple right-pointing kinetic chevrons
                    drawKineticChevrons(
                        center = Offset(w * 0.81f, h * 0.47f),
                        pointingRight = true,
                        progress = p,
                        envelope = fadeEnvelope,
                        accent = palette.accentBright
                    )
                }

                CinemaDoubleTapZone.CENTER_TOGGLE -> {
                    val center = Offset(w * 0.5f, h * 0.5f)
                    val baseR = min(w, h) * 0.16f
                    val expandedR = baseR * (0.75f + 1.15f * p)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.accent.copy(alpha = 0.24f * (1f - p) * fadeEnvelope),
                                Color.Transparent
                            ),
                            center = center,
                            radius = expandedR * 1.25f
                        ),
                        radius = expandedR * 1.25f,
                        center = center
                    )
                    drawCircle(
                        color = palette.accentBright.copy(alpha = 0.62f * (1f - p)),
                        radius = expandedR,
                        center = center,
                        style = Stroke(width = 2.2.dp.toPx())
                    )
                }
            }
        }

        // Crisp floating kinetic zone label
        val labelAlignment = when (activeEvent.zone) {
            CinemaDoubleTapZone.LEFT_PREV -> Alignment.CenterStart
            CinemaDoubleTapZone.RIGHT_NEXT -> Alignment.CenterEnd
            CinemaDoubleTapZone.CENTER_TOGGLE -> Alignment.Center
        }
        val horizontalPadding = when (activeEvent.zone) {
            CinemaDoubleTapZone.CENTER_TOGGLE -> 0.dp
            else -> 22.dp
        }

        Box(
            modifier = Modifier
                .align(labelAlignment)
                .padding(horizontal = horizontalPadding)
                .offset(y = if (activeEvent.zone == CinemaDoubleTapZone.CENTER_TOGGLE) 48.dp else 28.dp)
                .graphicsLayer {
                    alpha = fadeEnvelope
                    val shift = (1f - p) * 6f
                    translationX = when (activeEvent.zone) {
                        CinemaDoubleTapZone.LEFT_PREV -> shift
                        CinemaDoubleTapZone.RIGHT_NEXT -> -shift
                        CinemaDoubleTapZone.CENTER_TOGGLE -> 0f
                    }
                }
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0xC8070A10))
                .border(1.dp, palette.accent.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = activeEvent.label,
                style = TextStyle(
                    fontFamily = if (activeEvent.zone == CinemaDoubleTapZone.CENTER_TOGGLE) displayFont else monoFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp
                ),
                color = palette.primaryInk
            )
        }
    }
}

private fun DrawScope.drawKineticChevrons(
    center: Offset,
    pointingRight: Boolean,
    progress: Float,
    envelope: Float,
    accent: Color
) {
    val dir = if (pointingRight) 1f else -1f
    val chevronSize = 9.5.dp.toPx()
    val spacing = 11.dp.toPx()
    val strokePx = 2.6.dp.toPx()

    // Draw 3 sequential chevrons with phase wave moving in skip direction
    for (idx in 0 until 3) {
        val waveCenter = progress * 1.4f - idx * 0.22f
        val localPulse = (1f - abs(waveCenter - 0.35f) * 2.1f).coerceIn(0.22f, 1f)
        val xOffset = (idx - 1) * spacing * dir + (progress * 5.dp.toPx() * dir)
        val cx = center.x + xOffset
        val cy = center.y

        val path = Path().apply {
            moveTo(cx - chevronSize * 0.45f * dir, cy - chevronSize * 0.65f)
            lineTo(cx + chevronSize * 0.45f * dir, cy)
            lineTo(cx - chevronSize * 0.45f * dir, cy + chevronSize * 0.65f)
        }

        // Soft accent outer glow
        drawPath(
            path = path,
            color = accent.copy(alpha = 0.34f * localPulse * envelope),
            style = Stroke(
                width = strokePx * 2.2f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
        // Crisp luminous white chevron core
        drawPath(
            path = path,
            color = Color.White.copy(alpha = 0.94f * localPulse * envelope),
            style = Stroke(
                width = strokePx,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

/**
 * Center cinema transport cluster: Previous Track glass orb, flagship Play/Pause
 * shutter-ring medallion, and Next Track glass orb.
 */
@Composable
private fun CinemaCenterTransportCluster(
    isVideoPlaying: Boolean,
    palette: CinemaResolvedPalette,
    metrics: CinemaStageLayoutMetrics,
    monoFont: FontFamily,
    onPrevTrack: () -> Unit,
    onTogglePlay: () -> Unit,
    onNextTrack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (metrics.isCompactHeight) 6.dp else 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(metrics.centerTransportSpacing)
        ) {
            CinemaSkipOrbButton(
                orbSize = metrics.centerSkipOrbSize,
                isNext = false,
                palette = palette,
                onClick = onPrevTrack
            )

            CinemaPlayPauseMedallion(
                orbSize = metrics.centerPlayOrbSize,
                isVideoPlaying = isVideoPlaying,
                palette = palette,
                onClick = onTogglePlay
            )

            CinemaSkipOrbButton(
                orbSize = metrics.centerSkipOrbSize,
                isNext = true,
                palette = palette,
                onClick = onNextTrack
            )
        }

        // Subtle paused status pill beneath medallion when paused (never on ultra-compact stages)
        AnimatedVisibility(
            visible = !isVideoPlaying && !metrics.isUltraCompact,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.92f),
            exit = fadeOut(tween(150))
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xC0070910))
                    .border(0.9.dp, palette.glassBorder, RoundedCornerShape(999.dp))
                    .padding(horizontal = 9.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                )
                Text(
                    text = "PAUSED  •  DOUBLE-TAP SIDES TO SKIP",
                    style = TextStyle(
                        fontFamily = monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (metrics.isCompactHeight) 8.2.sp else 9.sp,
                        letterSpacing = 0.7.sp
                    ),
                    color = palette.secondaryInk,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Circular frosted glass Previous / Next track orb with specular top crescent and tactile spring.
 */
@Composable
private fun CinemaSkipOrbButton(
    orbSize: Dp,
    isNext: Boolean,
    palette: CinemaResolvedPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.86f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "skipOrbScale"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .size(orbSize)
            .shadow(12.dp, CircleShape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(CircleShape)
            .semantics {
                contentDescription = if (isNext) "Next track" else "Previous track"
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        // Multi-layered optical frosted glass disc
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.5f
            val c = Offset(size.width * 0.5f, size.height * 0.5f)

            // Deep obsidian translucent core
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xD8151A28), Color(0xCC070A12)),
                    center = Offset(c.x, c.y - r * 0.18f),
                    radius = r * 1.15f
                ),
                radius = r,
                center = c
            )

            // Top glass specular sheen crescent
            drawArc(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isPressed) 0.42f else 0.28f),
                        Color.Transparent
                    )
                ),
                startAngle = 205f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(1.5.dp.toPx(), 1.5.dp.toPx()),
                size = Size(size.width - 3.dp.toPx(), size.height - 3.dp.toPx()),
                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
            )

            // Outer glass bezel ring
            drawCircle(
                color = if (isPressed) palette.accent.copy(alpha = 0.8f) else palette.glassBorder,
                radius = r - 0.8.dp.toPx(),
                center = c,
                style = Stroke(width = 1.1.dp.toPx())
            )
        }

        Icon(
            imageVector = if (isNext) Icons.Rounded.SkipNext else Icons.Rounded.SkipPrevious,
            contentDescription = null,
            tint = palette.primaryInk,
            modifier = Modifier.size(orbSize * 0.50f)
        )
    }
}

/**
 * Flagship center Play / Pause cinema medallion with rotating precision shutter ticks,
 * luminous adaptive halo, specular obsidian glass core, and smooth morphing glyph.
 */
@Composable
private fun CinemaPlayPauseMedallion(
    orbSize: Dp,
    isVideoPlaying: Boolean,
    palette: CinemaResolvedPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.89f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "playMedallionScale"
    )

    val shutterTransition = rememberInfiniteTransition(label = "cinemaShutterRing")
    val shutterAngle by shutterTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shutterAngle"
    )
    val glowPulse by shutterTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "medallionGlowPulse"
    )

    val effectiveAngle = if (isVideoPlaying) shutterAngle else 0f
    val haloAlpha = if (isVideoPlaying) 0.34f + 0.16f * glowPulse else 0.42f

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .size(orbSize)
            .shadow(18.dp, CircleShape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(CircleShape)
            .semantics {
                contentDescription = if (isVideoPlaying) "Pause music video" else "Play music video"
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.5f
            val c = Offset(size.width * 0.5f, size.height * 0.5f)

            // Outer ambient accent halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.accent.copy(alpha = haloAlpha),
                        Color(0xE80A0D16)
                    ),
                    center = c,
                    radius = r
                ),
                radius = r,
                center = c
            )

            // Frosted obsidian inner disc
            val innerR = r * 0.87f
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xEB1A2133),
                        Color(0xE8090C14)
                    )
                ),
                radius = innerR,
                center = c
            )

            // Rotating precision 24-tick cinema camera shutter ring
            rotate(degrees = effectiveAngle, pivot = c) {
                val tickCount = 24
                val outerTickR = r - 2.2.dp.toPx()
                for (i in 0 until tickCount) {
                    val isCardinal = i % 6 == 0
                    val innerTickR = outerTickR - (if (isCardinal) 4.dp else 2.2.dp).toPx()
                    val rad = (i * (360.0 / tickCount)) * (PI / 180.0)
                    val cosA = cos(rad).toFloat()
                    val sinA = sin(rad).toFloat()
                    drawLine(
                        color = if (isCardinal) {
                            palette.accentBright.copy(alpha = if (isVideoPlaying) 0.92f else 0.55f)
                        } else {
                            Color.White.copy(alpha = if (isVideoPlaying) 0.28f else 0.16f)
                        },
                        start = Offset(c.x + innerTickR * cosA, c.y + innerTickR * sinA),
                        end = Offset(c.x + outerTickR * cosA, c.y + outerTickR * sinA),
                        strokeWidth = (if (isCardinal) 1.6.dp else 1.0.dp).toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            // Luminous accent perimeter bezel
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        palette.accent.copy(alpha = 0.85f),
                        Color.White.copy(alpha = 0.45f),
                        palette.accentBright.copy(alpha = 0.9f),
                        Color.White.copy(alpha = 0.25f),
                        palette.accent.copy(alpha = 0.85f)
                    ),
                    center = c
                ),
                radius = r - 1.dp.toPx(),
                center = c,
                style = Stroke(width = 1.6.dp.toPx())
            )

            // Upper glass specular crescent highlight
            drawArc(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.36f), Color.Transparent)
                ),
                startAngle = 210f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = Offset(c.x - innerR * 0.88f, c.y - innerR * 0.88f),
                size = Size(innerR * 1.76f, innerR * 1.76f),
                style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        AnimatedContent(
            targetState = isVideoPlaying,
            transitionSpec = {
                (fadeIn(tween(150)) + scaleIn(initialScale = 0.72f, animationSpec = tween(180))) togetherWith
                    (fadeOut(tween(120)) + scaleOut(targetScale = 0.72f, animationSpec = tween(140)))
            },
            label = "cinemaPlayPauseIconMorph"
        ) { playing ->
            Icon(
                imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = palette.primaryInk,
                modifier = Modifier
                    .size(orbSize * 0.48f)
                    .offset(x = if (playing) 0.dp else 1.5.dp)
            )
        }
    }
}

// =================================================================================================
// SECTION 4: LIVE FLOATING CINEMA SUBTITLES / SYNCED LYRICS RIBBON
// =================================================================================================

@Immutable
private data class CinemaLyricDisplayPayload(
    val primaryLine: String,
    val translationLine: String
)

@Composable
private fun CinemaFloatingLyricsRibbon(
    showOverlayLyrics: Boolean,
    activeLyricLine: String,
    activeTranslationLine: String,
    isVideoPlaying: Boolean,
    hudVisible: Boolean,
    subtitleStyle: CinemaSubtitleStyle,
    subtitleScale: CinemaSubtitleScale,
    palette: CinemaResolvedPalette,
    metrics: CinemaStageLayoutMetrics,
    displayFont: FontFamily,
    bodyFont: FontFamily,
    monoFont: FontFamily,
    modifier: Modifier = Modifier
) {
    val cleanPrimary = remember(activeLyricLine) { activeLyricLine.trim() }
    val cleanTranslation = remember(activeTranslationLine) { activeTranslationLine.trim() }
    val hasActiveLine = cleanPrimary.isNotEmpty()

    // On ultra-compact stages with HUD open, dim subtitles slightly so center transport owns focus
    val ribbonAlpha by animateFloatAsState(
        targetValue = when {
            !showOverlayLyrics -> 0f
            metrics.isUltraCompact && hudVisible -> 0.55f
            else -> 1f
        },
        animationSpec = tween(220),
        label = "subtitleRibbonAlpha"
    )

    AnimatedVisibility(
        visible = showOverlayLyrics && (hasActiveLine || hudVisible),
        enter = fadeIn(tween(240, easing = FastOutSlowInEasing)) +
            slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 3 },
        exit = fadeOut(tween(200)) +
            slideOutVertically(tween(200)) { it / 4 },
        modifier = modifier.graphicsLayer { alpha = ribbonAlpha }
    ) {
        val payload = CinemaLyricDisplayPayload(
            primaryLine = cleanPrimary,
            translationLine = cleanTranslation
        )
        val primaryFontSize = (metrics.subtitleBaseFontSp * subtitleScale.multiplier).sp
        val translationFontSize = (metrics.translationBaseFontSp * subtitleScale.multiplier).sp
        val primaryLineHeight = (metrics.subtitleBaseFontSp * subtitleScale.multiplier * 1.28f).sp
        val translationLineHeight = (metrics.translationBaseFontSp * subtitleScale.multiplier * 1.24f).sp

        AnimatedContent(
            targetState = payload,
            transitionSpec = {
                (fadeIn(tween(250, easing = FastOutSlowInEasing)) +
                    slideInVertically(tween(270, easing = FastOutSlowInEasing)) { fullH ->
                        (fullH * 0.28f).toInt().coerceAtLeast(8)
                    } +
                    scaleIn(initialScale = 0.97f, animationSpec = tween(250))) togetherWith
                    (fadeOut(tween(180, easing = FastOutLinearInEasing)) +
                        slideOutVertically(tween(200, easing = FastOutLinearInEasing)) { fullH ->
                            -(fullH * 0.22f).toInt().coerceAtLeast(6)
                        })
            },
            contentAlignment = Alignment.Center,
            label = "cinemaFloatingLyricTransition"
        ) { state ->
            if (state.primaryLine.isEmpty()) {
                // Minimal instrumental / awaiting-lyric cadence indicator (only visible while HUD is open)
                CinemaInstrumentalCadencePill(
                    isVideoPlaying = isVideoPlaying,
                    palette = palette,
                    monoFont = monoFont
                )
            } else {
                when (subtitleStyle) {
                    CinemaSubtitleStyle.CINEMA_PILL -> {
                        CinemaPillSubtitleCard(
                            primaryLine = state.primaryLine,
                            translationLine = state.translationLine,
                            primaryFontSize = primaryFontSize,
                            primaryLineHeight = primaryLineHeight,
                            translationFontSize = translationFontSize,
                            translationLineHeight = translationLineHeight,
                            compact = metrics.isCompactHeight,
                            palette = palette,
                            displayFont = displayFont,
                            bodyFont = bodyFont
                        )
                    }
                    CinemaSubtitleStyle.ANAMORPHIC_SHADOW -> {
                        CinemaFilmShadowSubtitle(
                            primaryLine = state.primaryLine,
                            translationLine = state.translationLine,
                            primaryFontSize = primaryFontSize,
                            primaryLineHeight = primaryLineHeight,
                            translationFontSize = translationFontSize,
                            translationLineHeight = translationLineHeight,
                            compact = metrics.isCompactHeight,
                            palette = palette,
                            displayFont = displayFont,
                            bodyFont = bodyFont
                        )
                    }
                    CinemaSubtitleStyle.KARAOKE_HIGHLIGHT -> {
                        CinemaKaraokeHighlightSubtitle(
                            primaryLine = state.primaryLine,
                            translationLine = state.translationLine,
                            isVideoPlaying = isVideoPlaying,
                            primaryFontSize = primaryFontSize,
                            primaryLineHeight = primaryLineHeight,
                            translationFontSize = translationFontSize,
                            translationLineHeight = translationLineHeight,
                            compact = metrics.isCompactHeight,
                            palette = palette,
                            displayFont = displayFont,
                            bodyFont = bodyFont
                        )
                    }
                    CinemaSubtitleStyle.BROADCAST_BOX -> {
                        CinemaBroadcastLowerThird(
                            primaryLine = state.primaryLine,
                            translationLine = state.translationLine,
                            primaryFontSize = primaryFontSize,
                            primaryLineHeight = primaryLineHeight,
                            translationFontSize = translationFontSize,
                            translationLineHeight = translationLineHeight,
                            compact = metrics.isCompactHeight,
                            palette = palette,
                            displayFont = displayFont,
                            bodyFont = bodyFont,
                            monoFont = monoFont
                        )
                    }
                }
            }
        }
    }
}

/**
 * Default flagship Cinema Subtitle Pill: frosted dark translucent obsidian capsule with
 * hairline specular rim, subtle accent cadence marker, crisp white active lyric line,
 * and delicate italic translation line underneath.
 */
@Composable
private fun CinemaPillSubtitleCard(
    primaryLine: String,
    translationLine: String,
    primaryFontSize: TextUnit,
    primaryLineHeight: TextUnit,
    translationFontSize: TextUnit,
    translationLineHeight: TextUnit,
    compact: Boolean,
    palette: CinemaResolvedPalette,
    displayFont: FontFamily,
    bodyFont: FontFamily
) {
    val shape = RoundedCornerShape(if (compact) 14.dp else 18.dp)
    val opticalShadow = remember {
        Shadow(
            color = Color(0xCC000000),
            offset = Offset(0f, 1.5f),
            blurRadius = 5f
        )
    }

    Box(
        modifier = Modifier
            .widthIn(max = 580.dp)
            .shadow(14.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xD60C101A),
                        Color(0xCC06080E)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0x42FFFFFF),
                        Color(0x18FFFFFF)
                    )
                ),
                shape = shape
            )
            .padding(
                horizontal = if (compact) 13.dp else 18.dp,
                vertical = if (compact) 6.dp else 9.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 3.5.dp)
        ) {
            Text(
                text = primaryLine,
                style = TextStyle(
                    fontFamily = displayFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = primaryFontSize,
                    lineHeight = primaryLineHeight,
                    letterSpacing = 0.15.sp,
                    shadow = opticalShadow
                ),
                color = palette.primaryInk,
                textAlign = TextAlign.Center,
                maxLines = if (compact) 2 else 3,
                overflow = TextOverflow.Ellipsis
            )

            if (translationLine.isNotEmpty()) {
                Text(
                    text = translationLine,
                    style = TextStyle(
                        fontFamily = bodyFont,
                        fontWeight = FontWeight.Normal,
                        fontStyle = FontStyle.Italic,
                        fontSize = translationFontSize,
                        lineHeight = translationLineHeight,
                        letterSpacing = 0.1.sp,
                        shadow = opticalShadow
                    ),
                    color = palette.secondaryInk.copy(alpha = 0.88f),
                    textAlign = TextAlign.Center,
                    maxLines = if (compact) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Theatrical borderless film subtitles using layered optical shadows so pure white lettering
 * floats effortlessly over bright skies or dark concert stages without a container box.
 */
@Composable
private fun CinemaFilmShadowSubtitle(
    primaryLine: String,
    translationLine: String,
    primaryFontSize: TextUnit,
    primaryLineHeight: TextUnit,
    translationFontSize: TextUnit,
    translationLineHeight: TextUnit,
    compact: Boolean,
    palette: CinemaResolvedPalette,
    displayFont: FontFamily,
    bodyFont: FontFamily
) {
    val deepFilmShadow = remember {
        Shadow(
            color = Color(0xF5000000),
            offset = Offset(0f, 2f),
            blurRadius = 10f
        )
    }

    Column(
        modifier = Modifier
            .widthIn(max = 580.dp)
            .padding(horizontal = 10.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = primaryLine,
            style = TextStyle(
                fontFamily = displayFont,
                fontWeight = FontWeight.Bold,
                fontSize = primaryFontSize,
                lineHeight = primaryLineHeight,
                letterSpacing = 0.25.sp,
                shadow = deepFilmShadow
            ),
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = if (compact) 2 else 3,
            overflow = TextOverflow.Ellipsis
        )
        if (translationLine.isNotEmpty()) {
            Text(
                text = translationLine,
                style = TextStyle(
                    fontFamily = bodyFont,
                    fontWeight = FontWeight.Medium,
                    fontStyle = FontStyle.Italic,
                    fontSize = translationFontSize,
                    lineHeight = translationLineHeight,
                    shadow = deepFilmShadow
                ),
                color = palette.accentBright.copy(alpha = 0.94f),
                textAlign = TextAlign.Center,
                maxLines = if (compact) 1 else 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Luminous studio karaoke ribbon featuring an animated accent sheen bar beneath the active line.
 */
@Composable
private fun CinemaKaraokeHighlightSubtitle(
    primaryLine: String,
    translationLine: String,
    isVideoPlaying: Boolean,
    primaryFontSize: TextUnit,
    primaryLineHeight: TextUnit,
    translationFontSize: TextUnit,
    translationLineHeight: TextUnit,
    compact: Boolean,
    palette: CinemaResolvedPalette,
    displayFont: FontFamily,
    bodyFont: FontFamily
) {
    val shimmerTransition = rememberInfiniteTransition(label = "karaokeSubtitleSweep")
    val sweep by shimmerTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "karaokeSweepFrac"
    )
    val shape = RoundedCornerShape(16.dp)

    Column(
        modifier = Modifier
            .widthIn(max = 580.dp)
            .shadow(14.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .background(Color(0xD8090C14))
            .border(1.1.dp, palette.accent.copy(alpha = 0.48f), shape)
            .padding(
                horizontal = if (compact) 14.dp else 18.dp,
                vertical = if (compact) 6.dp else 9.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = primaryLine,
            style = TextStyle(
                fontFamily = displayFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = primaryFontSize,
                lineHeight = primaryLineHeight,
                letterSpacing = 0.18.sp,
                shadow = Shadow(Color(0xCC000000), Offset(0f, 1.5f), 6f)
            ),
            color = palette.primaryInk,
            textAlign = TextAlign.Center,
            maxLines = if (compact) 2 else 3,
            overflow = TextOverflow.Ellipsis
        )

        // Luminous kinetic cadence bar
        Canvas(
            modifier = Modifier
                .width(if (compact) 72.dp else 108.dp)
                .height(2.5.dp)
        ) {
            val w = size.width
            val h = size.height
            drawRoundRect(
                color = Color.White.copy(alpha = 0.16f),
                cornerRadius = CornerRadius(h, h),
                size = size
            )
            val beamPos = if (isVideoPlaying) sweep * w else w * 0.5f
            val beamHalf = w * 0.34f
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        palette.accent,
                        palette.accentBright,
                        palette.accent,
                        Color.Transparent
                    ),
                    startX = beamPos - beamHalf,
                    endX = beamPos + beamHalf
                ),
                cornerRadius = CornerRadius(h, h),
                size = size
            )
        }

        if (translationLine.isNotEmpty()) {
            Text(
                text = translationLine,
                style = TextStyle(
                    fontFamily = bodyFont,
                    fontWeight = FontWeight.Normal,
                    fontStyle = FontStyle.Italic,
                    fontSize = translationFontSize,
                    lineHeight = translationLineHeight
                ),
                color = palette.secondaryInk,
                textAlign = TextAlign.Center,
                maxLines = if (compact) 1 else 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Precision studio broadcast lower-third bar with vertical accent edge tab and `SYNC` micro-tag.
 */
@Composable
private fun CinemaBroadcastLowerThird(
    primaryLine: String,
    translationLine: String,
    primaryFontSize: TextUnit,
    primaryLineHeight: TextUnit,
    translationFontSize: TextUnit,
    translationLineHeight: TextUnit,
    compact: Boolean,
    palette: CinemaResolvedPalette,
    displayFont: FontFamily,
    bodyFont: FontFamily,
    monoFont: FontFamily
) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .widthIn(max = 580.dp)
            .shadow(12.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .background(Color(0xDE070A10))
            .border(1.dp, Color(0x2EFFFFFF), shape),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left solid cinema accent spine
        Box(
            modifier = Modifier
                .width(3.5.dp)
                .height(if (translationLine.isNotEmpty()) (if (compact) 36.dp else 48.dp) else (if (compact) 24.dp else 32.dp))
                .background(palette.accent)
        )
        Column(
            modifier = Modifier.padding(
                horizontal = if (compact) 10.dp else 14.dp,
                vertical = if (compact) 5.dp else 7.dp
            ),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!compact) {
                    Text(
                        text = "CC",
                        style = TextStyle(
                            fontFamily = monoFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 8.5.sp,
                            letterSpacing = 0.6.sp
                        ),
                        color = palette.accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(palette.accentSoft)
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
                Text(
                    text = primaryLine,
                    style = TextStyle(
                        fontFamily = displayFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = primaryFontSize,
                        lineHeight = primaryLineHeight
                    ),
                    color = palette.primaryInk,
                    maxLines = if (compact) 2 else 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (translationLine.isNotEmpty()) {
                Text(
                    text = translationLine,
                    style = TextStyle(
                        fontFamily = bodyFont,
                        fontStyle = FontStyle.Italic,
                        fontSize = translationFontSize,
                        lineHeight = translationLineHeight
                    ),
                    color = palette.secondaryInk.copy(alpha = 0.86f),
                    maxLines = if (compact) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Minimal breathing instrumental pill shown only when subtitles are enabled, HUD is open,
 * and the current timestamp falls inside an instrumental break.
 */
@Composable
private fun CinemaInstrumentalCadencePill(
    isVideoPlaying: Boolean,
    palette: CinemaResolvedPalette,
    monoFont: FontFamily
) {
    val dotTransition = rememberInfiniteTransition(label = "instrumentalDots")
    val phase by dotTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "instrumentalPhase"
    )
    val shape = RoundedCornerShape(999.dp)

    Row(
        modifier = Modifier
            .clip(shape)
            .background(Color(0xA6070A12))
            .border(0.8.dp, Color(0x28FFFFFF), shape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        for (i in 0 until 3) {
            val wave = if (isVideoPlaying) {
                0.45f + 0.55f * ((sin((phase * 2.0 * PI) - i * 1.1) + 1.0) * 0.5).toFloat()
            } else {
                0.4f
            }
            Box(
                modifier = Modifier
                    .size(4.5.dp)
                    .graphicsLayer {
                        alpha = wave
                        scaleX = 0.82f + 0.32f * wave
                        scaleY = 0.82f + 0.32f * wave
                    }
                    .clip(CircleShape)
                    .background(palette.accent)
            )
        }
        Spacer(modifier = Modifier.width(2.dp))
        Text(
            text = "SYNCED LYRICS ACTIVE",
            style = TextStyle(
                fontFamily = monoFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 8.5.sp,
                letterSpacing = 0.7.sp
            ),
            color = palette.mutedInk,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// =================================================================================================
// SECTION 5: BOTTOM PRECISION CINEMA PROGRESS SCRUBBER & AMBIENT EDGE HAIRLINE
// =================================================================================================

@Composable
private fun CinemaBottomProgressScrubber(
    positionMs: Long,
    durationMs: Long,
    progressFraction: Float,
    sponsorOffsetMs: Long,
    sponsorFraction: Float,
    isVideoPlaying: Boolean,
    videoAspectFill: Boolean,
    showRemainingTime: Boolean,
    palette: CinemaResolvedPalette,
    metrics: CinemaStageLayoutMetrics,
    monoFont: FontFamily,
    onToggleTimeDisplayMode: () -> Unit,
    onScrubRailTapped: () -> Unit,
    modifier: Modifier = Modifier
) {
    val smoothProgress by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 180, easing = LinearEasing),
        label = "cinemaProgressSmooth"
    )
    val elapsedLabel = remember(positionMs) { formatCinemaTimecode(positionMs) }
    val rightTimeLabel = remember(positionMs, durationMs, showRemainingTime) {
        if (durationMs <= 0L) {
            "--:--"
        } else if (showRemainingTime) {
            formatCinemaRemainingTimecode(positionMs, durationMs)
        } else {
            formatCinemaTimecode(durationMs)
        }
    }
    val textShadow = remember {
        Shadow(color = Color(0xCC000000), offset = Offset(0f, 1f), blurRadius = 4f)
    }
    val compact = metrics.isCompactHeight

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = metrics.horizontalInset,
                end = metrics.horizontalInset,
                bottom = metrics.bottomBarPaddingBottom
            ),
        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
    ) {
        // Tabular Cinema Telemetry Row (Elapsed • Cinema Status Metadata • Remaining/Total)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Elapsed tabular timecode pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = elapsedLabel,
                    style = TextStyle(
                        fontFamily = monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 10.5.sp else 12.sp,
                        letterSpacing = 0.5.sp,
                        fontFeatureSettings = "tnum",
                        shadow = textShadow
                    ),
                    color = palette.primaryInk
                )
                if (!metrics.isUltraCompact) {
                    Text(
                        text = "/",
                        style = TextStyle(
                            fontFamily = monoFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = if (compact) 9.5.sp else 10.5.sp
                        ),
                        color = palette.mutedInk
                    )
                    Text(
                        text = if (durationMs > 0L) formatCinemaTimecode(durationMs) else "--:--",
                        style = TextStyle(
                            fontFamily = monoFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = if (compact) 10.sp else 11.sp,
                            letterSpacing = 0.4.sp,
                            fontFeatureSettings = "tnum",
                            shadow = textShadow
                        ),
                        color = palette.secondaryInk.copy(alpha = 0.82f)
                    )
                }
            }

            // Center subtle cinema stream telemetry badge (hidden on ultra-narrow widths)
            if (!metrics.isUltraCompact) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0x9E070A12))
                        .border(0.75.dp, Color(0x26FFFFFF), RoundedCornerShape(999.dp))
                        .padding(horizontal = 8.dp, vertical = 2.5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(if (isVideoPlaying) palette.accent else palette.mutedInk)
                    )
                    Text(
                        text = if (videoAspectFill) "CINEMA • FILL" else "CINEMA • FIT",
                        style = TextStyle(
                            fontFamily = monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.5.sp,
                            letterSpacing = 0.7.sp
                        ),
                        color = palette.secondaryInk
                    )
                    if (sponsorOffsetMs > 0L) {
                        Box(
                            modifier = Modifier
                                .size(3.dp)
                                .clip(CircleShape)
                                .background(palette.sponsorMint)
                        )
                        Text(
                            text = "SB",
                            style = TextStyle(
                                fontFamily = monoFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 8.5.sp,
                                letterSpacing = 0.6.sp
                            ),
                            color = palette.sponsorMint,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Right remaining / total toggleable tabular timecode
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onToggleTimeDisplayMode
                    )
                    .padding(horizontal = 3.dp, vertical = 1.dp)
            ) {
                Text(
                    text = rightTimeLabel,
                    style = TextStyle(
                        fontFamily = monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 10.5.sp else 12.sp,
                        letterSpacing = 0.5.sp,
                        fontFeatureSettings = "tnum",
                        shadow = textShadow
                    ),
                    color = palette.secondaryInk
                )
            }
        }

        // Precision Glowing Progress Rail Canvas
        CinemaPrecisionProgressCanvas(
            progress = smoothProgress,
            sponsorFraction = sponsorFraction,
            isVideoPlaying = isVideoPlaying,
            palette = palette,
            compact = compact,
            onTapRail = onScrubRailTapped
        )
    }
}

/**
 * Custom Compose Canvas precision cinema scrubber rail featuring recessed dark glass track,
 * buffered ghost glow, emerald SponsorBlock intro zone, subtle quarter ticks, multi-pass
 * glowing progress fill, and a radiant playhead reticle.
 */
@Composable
private fun CinemaPrecisionProgressCanvas(
    progress: Float,
    sponsorFraction: Float,
    isVideoPlaying: Boolean,
    palette: CinemaResolvedPalette,
    compact: Boolean,
    onTapRail: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "playheadPulse")
    val playheadHalo by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "playheadHaloPhase"
    )
    val effectiveHalo = if (isVideoPlaying) playheadHalo else 0.25f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (compact) 18.dp else 22.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTapRail
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
        ) {
            val w = size.width
            val h = size.height
            if (w <= 4f) return@Canvas

            val trackHeight = (if (compact) 3.8.dp else 4.6.dp).toPx()
            val trackTop = (h - trackHeight) * 0.5f
            val centerY = h * 0.5f
            val corner = CornerRadius(trackHeight * 0.5f, trackHeight * 0.5f)
            val clampedProgress = progress.coerceIn(0f, 1f)
            val headX = (w * clampedProgress).coerceIn(trackHeight * 0.5f, w - trackHeight * 0.5f)

            // 1. Subtle drop shadow groove beneath track for legibility on pure-white scenes
            drawRoundRect(
                color = Color(0x88000000),
                topLeft = Offset(0f, trackTop - 1.dp.toPx()),
                size = Size(w, trackHeight + 2.dp.toPx()),
                cornerRadius = CornerRadius(trackHeight, trackHeight)
            )

            // 2. Base recessed frosted glass rail
            drawRoundRect(
                color = Color(0x40FFFFFF),
                topLeft = Offset(0f, trackTop),
                size = Size(w, trackHeight),
                cornerRadius = corner
            )

            // 3. Soft buffered-ahead ghost sheen (+9% ahead of playhead)
            val bufferedFrac = (clampedProgress + 0.09f).coerceAtMost(1f)
            if (bufferedFrac > clampedProgress) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.30f),
                            Color.White.copy(alpha = 0.14f)
                        ),
                        startX = headX,
                        endX = w * bufferedFrac
                    ),
                    topLeft = Offset(0f, trackTop),
                    size = Size(w * bufferedFrac, trackHeight),
                    cornerRadius = corner
                )
            }

            // 4. Quarter-point micro chapter precision notches
            val tickHeight = trackHeight * 0.55f
            for (q in 1..3) {
                val tx = w * (q * 0.25f)
                drawLine(
                    color = Color(0x55000000),
                    start = Offset(tx, centerY - tickHeight * 0.5f),
                    end = Offset(tx, centerY + tickHeight * 0.5f),
                    strokeWidth = 1.dp.toPx()
                )
            }

            // 5. SponsorBlock synced intro region highlight (when sponsorOffsetMs > 0L)
            if (sponsorFraction > 0.005f) {
                val sponsorWidth = (w * sponsorFraction).coerceAtLeast(6.dp.toPx())
                drawRoundRect(
                    color = palette.sponsorMint.copy(alpha = 0.72f),
                    topLeft = Offset(0f, trackTop),
                    size = Size(sponsorWidth, trackHeight),
                    cornerRadius = corner
                )
            }

            // 6. Multi-pass glowing active progress fill
            if (headX > 1f) {
                // Soft outer bloom glow around active track
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            palette.accent.copy(alpha = 0.22f),
                            palette.accentBright.copy(alpha = 0.42f)
                        ),
                        startX = 0f,
                        endX = headX
                    ),
                    topLeft = Offset(0f, trackTop - 2.2.dp.toPx()),
                    size = Size(headX, trackHeight + 4.4.dp.toPx()),
                    cornerRadius = CornerRadius(trackHeight, trackHeight)
                )

                // Crisp luminous active progress core
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            palette.accent,
                            palette.accentBright
                        ),
                        startX = 0f,
                        endX = headX
                    ),
                    topLeft = Offset(0f, trackTop),
                    size = Size(headX, trackHeight),
                    cornerRadius = corner
                )
            }

            // 7. Precision luminous playhead orb with expanding halo
            val baseOrbR = (if (compact) 4.6.dp else 5.6.dp).toPx()
            val haloR = baseOrbR * (1.65f + 0.55f * effectiveHalo)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.accentBright.copy(alpha = 0.55f * (0.7f + 0.3f * effectiveHalo)),
                        Color.Transparent
                    ),
                    center = Offset(headX, centerY),
                    radius = haloR
                ),
                radius = haloR,
                center = Offset(headX, centerY)
            )
            // Dark optical contrast ring around knob
            drawCircle(
                color = Color(0xCC06080E),
                radius = baseOrbR + 1.1.dp.toPx(),
                center = Offset(headX, centerY)
            )
            // Accent ring + pure white pinpoint core
            drawCircle(
                color = palette.accentBright,
                radius = baseOrbR,
                center = Offset(headX, centerY)
            )
            drawCircle(
                color = Color.White,
                radius = baseOrbR * 0.52f,
                center = Offset(headX, centerY)
            )
        }
    }
}

/**
 * Ultra-minimal 2dp ambient progress hairline hugging the very bottom edge when the HUD
 * auto-hides — provides effortless spatial awareness with zero visual intrusion.
 */
@Composable
private fun CinemaAmbientHairlineProgress(
    progressFraction: Float,
    sponsorFraction: Float,
    palette: CinemaResolvedPalette,
    modifier: Modifier = Modifier
) {
    val smoothFrac by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 220, easing = LinearEasing),
        label = "ambientHairlineProgress"
    )
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(2.4.dp)
    ) {
        val w = size.width
        val h = size.height
        if (w <= 1f) return@Canvas

        drawRect(
            color = Color(0x38000000),
            topLeft = Offset.Zero,
            size = Size(w, h)
        )
        if (sponsorFraction > 0.005f) {
            drawRect(
                color = palette.sponsorMint.copy(alpha = 0.48f),
                topLeft = Offset.Zero,
                size = Size(w * sponsorFraction, h)
            )
        }
        val activeW = w * smoothFrac
        if (activeW > 0.5f) {
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        palette.accent.copy(alpha = 0.62f),
                        palette.accentBright.copy(alpha = 0.88f)
                    ),
                    startX = 0f,
                    endX = activeW
                ),
                topLeft = Offset.Zero,
                size = Size(activeW, h)
            )
        }
    }
}

// =================================================================================================
// SECTION 6: BESPOKE FORGED CINEMA VECTOR CANVAS GLYPHS
// Crisp resolution-independent Compose Canvas icons engineered specifically for the
// BOUNZE! Cinema HUD — zero icon-pack mismatches, razor-sharp strokes at every DPI.
// =================================================================================================

/**
 * Sleek studio headphones arch + dual acoustic earcups for the `AUDIO` return pill.
 */
@Composable
private fun CinemaAudioHeadphonesGlyph(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Headband arch
        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.14f, h * 0.14f),
            size = Size(w * 0.72f, h * 0.72f),
            style = stroke
        )
        // Left earcup capsule
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.10f, h * 0.48f),
            size = Size(w * 0.21f, h * 0.36f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
        )
        // Right earcup capsule
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.69f, h * 0.48f),
            size = Size(w * 0.21f, h * 0.36f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
        )
        // Center mini sound wave dot
        drawLine(
            color = tint.copy(alpha = 0.85f),
            start = Offset(w * 0.50f, h * 0.56f),
            end = Offset(w * 0.50f, h * 0.78f),
            strokeWidth = w * 0.10f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint.copy(alpha = 0.65f),
            start = Offset(w * 0.39f, h * 0.62f),
            end = Offset(w * 0.39f, h * 0.72f),
            strokeWidth = w * 0.09f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint.copy(alpha = 0.65f),
            start = Offset(w * 0.61f, h * 0.62f),
            end = Offset(w * 0.61f, h * 0.72f),
            strokeWidth = w * 0.09f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Dynamic cinema aspect mode glyph:
 * - `isFill = true`: expanding outward diagonal corner brackets (Full-bleed Fill)
 * - `isFill = false`: crisp widescreen inner letterbox frame (Fit)
 */
@Composable
private fun CinemaAspectModeGlyph(
    isFill: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.115f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        if (isFill) {
            // Outer expanding corner brackets
            val m = w * 0.12f
            val arm = w * 0.25f
            // Top-left
            drawLine(tint, Offset(m, m), Offset(m + arm, m), sw, StrokeCap.Round)
            drawLine(tint, Offset(m, m), Offset(m, m + arm), sw, StrokeCap.Round)
            // Top-right
            drawLine(tint, Offset(w - m, m), Offset(w - m - arm, m), sw, StrokeCap.Round)
            drawLine(tint, Offset(w - m, m), Offset(w - m, m + arm), sw, StrokeCap.Round)
            // Bottom-left
            drawLine(tint, Offset(m, h - m), Offset(m + arm, h - m), sw, StrokeCap.Round)
            drawLine(tint, Offset(m, h - m), Offset(m, h - m - arm), sw, StrokeCap.Round)
            // Bottom-right
            drawLine(tint, Offset(w - m, h - m), Offset(w - m - arm, h - m), sw, StrokeCap.Round)
            drawLine(tint, Offset(w - m, h - m), Offset(w - m, h - m - arm), sw, StrokeCap.Round)

            // Center solid cinema frame core
            drawRoundRect(
                color = tint.copy(alpha = 0.85f),
                topLeft = Offset(w * 0.32f, h * 0.32f),
                size = Size(w * 0.36f, h * 0.36f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
            )
        } else {
            // Outer screen bezel
            drawRoundRect(
                color = tint,
                topLeft = Offset(w * 0.10f, h * 0.18f),
                size = Size(w * 0.80f, h * 0.64f),
                cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
                style = stroke
            )
            // Inner letterbox picture bar
            drawRoundRect(
                color = tint.copy(alpha = 0.85f),
                topLeft = Offset(w * 0.24f, h * 0.34f),
                size = Size(w * 0.52f, h * 0.32f),
                cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
            )
        }
    }
}

/**
 * Cinema subtitles / synced captions glyph with dual lyric lines & optional diagonal muted slash.
 */
@Composable
private fun CinemaSubtitlesGlyph(
    enabled: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.11f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Cinema frame outline
        drawRoundRect(
            color = tint.copy(alpha = if (enabled) 1f else 0.72f),
            topLeft = Offset(w * 0.10f, h * 0.18f),
            size = Size(w * 0.80f, h * 0.64f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
            style = stroke
        )
        // Primary lyric bar
        drawLine(
            color = tint,
            start = Offset(w * 0.25f, h * 0.48f),
            end = Offset(w * 0.75f, h * 0.48f),
            strokeWidth = sw * 1.05f,
            cap = StrokeCap.Round
        )
        // Secondary translation bar (shorter)
        drawLine(
            color = tint.copy(alpha = 0.76f),
            start = Offset(w * 0.34f, h * 0.65f),
            end = Offset(w * 0.66f, h * 0.65f),
            strokeWidth = sw * 0.9f,
            cap = StrokeCap.Round
        )

        if (!enabled) {
            drawLine(
                color = tint.copy(alpha = 0.9f),
                start = Offset(w * 0.18f, h * 0.82f),
                end = Offset(w * 0.82f, h * 0.18f),
                strokeWidth = sw * 1.05f,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Picture-in-Picture nested floating window launch icon.
 */
@Composable
private fun CinemaPipLaunchGlyph(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.11f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Outer cinema screen border
        drawRoundRect(
            color = tint.copy(alpha = 0.88f),
            topLeft = Offset(w * 0.10f, h * 0.16f),
            size = Size(w * 0.80f, h * 0.68f),
            cornerRadius = CornerRadius(w * 0.11f, w * 0.11f),
            style = stroke
        )
        // Bottom-right solid floating PiP viewport
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.46f, h * 0.46f),
            size = Size(w * 0.36f, h * 0.28f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
        )
        // Subtle directional pop-in arrow from top-left toward PiP tile
        drawLine(
            color = tint.copy(alpha = 0.85f),
            start = Offset(w * 0.25f, h * 0.31f),
            end = Offset(w * 0.42f, h * 0.44f),
            strokeWidth = sw * 0.9f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Crisp MP4 download tray + downward arrow with gentle vertical bounce while saving.
 */
@Composable
private fun CinemaDownloadMp4Glyph(
    isAnimating: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "mp4ArrowBounce")
    val arrowShift by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mp4ArrowShift"
    )
    val dyFrac = if (isAnimating) (arrowShift - 0.5f) * 0.14f else 0f

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.12f
        val dy = h * dyFrac

        // Downward arrow shaft
        drawLine(
            color = tint,
            start = Offset(w * 0.50f, h * 0.14f + dy),
            end = Offset(w * 0.50f, h * 0.62f + dy),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
        // Arrowhead chevron
        val head = Path().apply {
            moveTo(w * 0.30f, h * 0.45f + dy)
            lineTo(w * 0.50f, h * 0.65f + dy)
            lineTo(w * 0.70f, h * 0.45f + dy)
        }
        drawPath(
            path = head,
            color = tint,
            style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Cinema save tray cradle
        val tray = Path().apply {
            moveTo(w * 0.16f, h * 0.66f)
            lineTo(w * 0.16f, h * 0.82f)
            lineTo(w * 0.84f, h * 0.82f)
            lineTo(w * 0.84f, h * 0.66f)
        }
        drawPath(
            path = tray,
            color = tint,
            style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * SponsorBlock precision shield containing a fast-forward skip chevron.
 */
@Composable
private fun CinemaSponsorShieldGlyph(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.11f

        val shield = Path().apply {
            moveTo(w * 0.50f, h * 0.08f)
            lineTo(w * 0.86f, h * 0.24f)
            lineTo(w * 0.82f, h * 0.58f)
            quadraticTo(w * 0.74f, h * 0.82f, w * 0.50f, h * 0.92f)
            quadraticTo(w * 0.26f, h * 0.82f, w * 0.18f, h * 0.58f)
            lineTo(w * 0.14f, h * 0.24f)
            close()
        }
        drawPath(
            path = shield,
            color = tint.copy(alpha = 0.22f)
        )
        drawPath(
            path = shield,
            color = tint,
            style = Stroke(width = sw, join = StrokeJoin.Round)
        )
        // Forward skip chevron inside shield
        val skip = Path().apply {
            moveTo(w * 0.36f, h * 0.36f)
            lineTo(w * 0.56f, h * 0.50f)
            lineTo(w * 0.36f, h * 0.64f)
        }
        drawPath(
            path = skip,
            color = tint,
            style = Stroke(width = sw * 0.95f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.64f, h * 0.37f),
            end = Offset(w * 0.64f, h * 0.63f),
            strokeWidth = sw * 0.95f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * 6-blade cinema camera lens aperture iris icon for the Cinema Stage Studio drawer.
 */
@Composable
private fun CinemaApertureSettingsGlyph(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val c = Offset(w * 0.5f, h * 0.5f)
        val outerR = size.minDimension * 0.42f
        val innerR = size.minDimension * 0.17f
        val sw = size.minDimension * 0.095f

        // Outer lens barrel ring
        drawCircle(
            color = tint,
            radius = outerR,
            center = c,
            style = Stroke(width = sw)
        )
        // Inner iris opening
        drawCircle(
            color = tint,
            radius = innerR,
            center = c,
            style = Stroke(width = sw * 0.85f)
        )
        // 6 tangential cinema aperture shutter blades
        for (i in 0 until 6) {
            val angleDeg = i * 60.0
            val rad1 = angleDeg * (PI / 180.0)
            val rad2 = (angleDeg + 42.0) * (PI / 180.0)
            val start = Offset(
                c.x + innerR * cos(rad1).toFloat(),
                c.y + innerR * sin(rad1).toFloat()
            )
            val end = Offset(
                c.x + outerR * cos(rad2).toFloat(),
                c.y + outerR * sin(rad2).toFloat()
            )
            drawLine(
                color = tint.copy(alpha = 0.88f),
                start = start,
                end = end,
                strokeWidth = sw * 0.8f,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Crisp precision padlock icon supporting both locked and unlocked shackle states.
 */
@Composable
private fun CinemaPadlockGlyph(
    isLocked: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.12f

        // Shackle arch
        val shackleTop = if (isLocked) h * 0.14f else h * 0.10f
        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = if (isLocked) 180f else 145f,
            useCenter = false,
            topLeft = Offset(w * 0.27f, shackleTop),
            size = Size(w * 0.46f, h * 0.44f),
            style = Stroke(width = sw, cap = StrokeCap.Round)
        )
        // Left shackle stem
        drawLine(
            color = tint,
            start = Offset(w * 0.27f, shackleTop + h * 0.22f),
            end = Offset(w * 0.27f, h * 0.48f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
        if (isLocked) {
            drawLine(
                color = tint,
                start = Offset(w * 0.73f, shackleTop + h * 0.22f),
                end = Offset(w * 0.73f, h * 0.48f),
                strokeWidth = sw,
                cap = StrokeCap.Round
            )
        }

        // Padlock body
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.18f, h * 0.46f),
            size = Size(w * 0.64f, h * 0.44f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
        )
        // Keyhole pin
        drawCircle(
            color = Color(0xFF0A0D16),
            radius = w * 0.085f,
            center = Offset(w * 0.50f, h * 0.67f)
        )
    }
}

/**
 * Animated 3-bar miniature live equalizer indicator beside the cinema track title.
 */
@Composable
private fun CinemaLiveEqualizerMiniGlyph(
    isPlaying: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val eqTransition = rememberInfiniteTransition(label = "cinemaMiniEq")
    val phase by eqTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cinemaMiniEqPhase"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val barWidth = (w * 0.22f).coerceAtLeast(1.8.dp.toPx())
        val gap = (w - barWidth * 3f) / 2f

        val heights = if (isPlaying) {
            listOf(
                0.35f + 0.62f * abs(sin(phase * PI * 2.0)).toFloat(),
                0.42f + 0.55f * abs(sin((phase + 0.31f) * PI * 2.0)).toFloat(),
                0.28f + 0.68f * abs(sin((phase + 0.64f) * PI * 2.0)).toFloat()
            )
        } else {
            listOf(0.32f, 0.52f, 0.26f)
        }

        heights.forEachIndexed { idx, frac ->
            val bh = (h * frac).coerceAtLeast(barWidth)
            val bx = idx * (barWidth + gap)
            drawRoundRect(
                color = tint,
                topLeft = Offset(bx, h - bh),
                size = Size(barWidth, bh),
                cornerRadius = CornerRadius(barWidth * 0.5f, barWidth * 0.5f)
            )
        }
    }
}
