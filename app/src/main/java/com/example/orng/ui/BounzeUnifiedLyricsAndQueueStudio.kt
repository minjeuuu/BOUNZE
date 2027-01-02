package com.example.orng.ui
import androidx.compose.ui.graphics.Brush

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import com.example.orng.ui.studio.BounzeFlagshipQueueConsoleBody
import com.example.orng.ui.studio.PosterExpressiveLyrics
import com.example.orng.ui.studio.StudioLyricLine
import com.example.orng.ui.studio.posterPrepareLines
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.lyrics.LiveVocalSyncSnapshot
import com.example.orng.lyrics.ParsedLyrics
import com.example.orng.lyrics.TimedLyricLinePlan
import com.example.orng.lyrics.VoiceSyncGranularity
import com.example.orng.online.BounzePersonalAlgorithmAndVibeEngine
import com.example.orng.online.BounzeSmartQueueBridge
import com.example.orng.online.SmartQueueVibeBundle
import com.example.orng.online.SmartVibeTrackRecommendation
import com.example.orng.online.YtMusicItem
import java.util.Locale
import coil.compose.AsyncImage
import com.example.ui.theme.LocalOrngTokens
import com.example.orng.data.TrackEntity
import com.example.orng.data.RepeatModeState
import com.example.orng.PlaybackUiState
import com.example.orng.data.OrngSettingsState
import com.example.orng.lyrics.LyricsFetchStatus
import com.example.orng.lyrics.LyricsProvider
import com.example.orng.ui.studio.BounzeArtworkMeshBackdrop

private fun resolveCleanLyricsProviderName(statusMsg: String, prefId: String): String {
    val raw = "$statusMsg $prefId".lowercase(Locale.US)
    return when {
        raw.contains("apple") -> "Apple Music"
        raw.contains("lyricsplus") || raw.contains("youly") -> "LyricsPlus"
        raw.contains("musixmatch") -> "Musixmatch"
        raw.contains("netease") -> "NetEase"
        raw.contains("kugou") -> "KuGou"
        raw.contains("qq") -> "QQ Music"
        raw.contains("lrclib") -> "LRCLIB"
        raw.contains("genius") -> "Genius"
        else -> "BOUNZE Sync"
    }
}

/**
 * UNIFIED PERSISTENT BOTTOM DECK SHARED BY BOTH FULL LYRICS AND QUEUE:
 * Anchors Title/Artist, 5-button circular [Prev | Play | Next | Heart | ...], Audio Spec,
 * Volume Slider, Quality Pill, Mode-Adaptive Footer & Connected Device Name in the exact same spot.
 */

private data class BounzeBackdropContrast(
    val isDark: Boolean,
    val ink: Color,
    val inkMuted: Color,
    val surface: Color,
    val surface2: Color,
    val border: Color,
    val activeAccent: Color,
)

private fun resolveBackdropContrast(top: Color, bottom: Color): BounzeBackdropContrast {
    val avgLum = (top.luminance() + bottom.luminance()) * 0.5f
    val isDark = avgLum < 0.42f
    return if (isDark) {
        BounzeBackdropContrast(
            isDark = true,
            ink = Color(0xFFFAF9F6),
            inkMuted = Color(0xFFC8CEDB),
            surface = Color(0xFF1A1E2B),
            surface2 = Color(0xFF24293A),
            border = Color(0xFF424A60),
            activeAccent = Color(0xFFCCFF00),
        )
    } else {
        BounzeBackdropContrast(
            isDark = false,
            ink = Color(0xFF111114),
            inkMuted = Color(0xFF474B58),
            surface = Color(0xFFFFFDF7),
            surface2 = Color(0xFFF1EFE6),
            border = Color(0xFF111114),
            activeAccent = Color(0xFFCCFF00),
        )
    }
}

@Composable
fun BounzeUnifiedBottomTransportDeck(
    activeScreen: String, // "LYRICS" or "QUEUE"
    track: TrackEntity?,
    playback: PlaybackUiState,
    isShuffleOn: Boolean,
    repeatMode: RepeatModeState,
    onBackToDeck: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenAudioOutput: () -> Unit,
    onOpenSignalPath: () -> Unit,
    onOpenTrackMenu: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onCycleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSeekMs: ((Long) -> Unit)? = null
) {
    val tokens = LocalOrngTokens.current
    val outDev = rememberActiveAudioOutputDevice()
    val outputIcon = when (outDev.routeKind) {
        "BLUETOOTH", "WIRED" -> Icons.Rounded.Headphones
        "USB" -> Icons.Rounded.Usb
        else -> Icons.Rounded.Cast
    }
    val deviceLabel = outDev.activeExternalName ?: outDev.phoneName
    val (_, qualityLbl) = remember(track?.id, track?.codec, track?.sampleRateHz, track?.bitDepth, track?.bitrateKbps) {
        if (track != null) buildSpecAndQuality(track) else ("PCM | 48.0 kHz | Stereo" to "High quality")
    }

    val deckPal = rememberDynamicNowPlayingPalette(track)
    val bc = remember(deckPal.canvasTop, deckPal.canvasBottom) { resolveBackdropContrast(deckPal.canvasTop, deckPal.canvasBottom) }
    val pillFill = if (bc.isDark) Color.White.copy(alpha = 0.12f) else bc.surface
    val pillActiveFill = if (bc.isDark) Color.White.copy(alpha = 0.24f) else tokens.palette.accent
    val pillActiveInk = if (bc.isDark) Color.White else tokens.palette.onAccent
    val pillBorder = if (bc.isDark) Color.White.copy(alpha = 0.16f) else bc.border.copy(alpha = 0.35f)
    val safeDur = playback.durationMs.coerceAtLeast(1L)
    val progressFrac = (playback.positionMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0.0f to Color.Transparent,
                    0.22f to (if (bc.isDark) Color.Black.copy(alpha = 0.28f) else deckPal.canvasBottom.copy(alpha = 0.85f)),
                    1.0f to (if (bc.isDark) Color.Black.copy(alpha = 0.52f) else deckPal.canvasBottom.copy(alpha = 0.96f))
                )
            )
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 6.dp, bottom = 8.dp)
    ) {
        // 1. Hairline Expanding Capsule Scrubber + Elapsed / Quality / Remaining
        if (onSeekMs != null) {
            BounzeThinCapsuleSlider(
                value = progressFrac,
                onValueChange = { f -> onSeekMs((f * safeDur).toLong()) },
                idleHeight = 5.5.dp,
                activeHeight = 10.dp,
                activeColor = if (bc.isDark) Color.White.copy(alpha = 0.90f) else tokens.palette.ink,
                inactiveColor = if (bc.isDark) Color.White.copy(alpha = 0.22f) else tokens.palette.ink.copy(alpha = 0.16f)
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(if (bc.isDark) Color.White.copy(alpha = 0.20f) else tokens.palette.ink.copy(alpha = 0.14f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFrac)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(if (bc.isDark) Color.White.copy(alpha = 0.88f) else tokens.palette.ink)
                )
            }
        }

        // 2. Clean Borderless Transport Row: [Fav] [Prev] [Play/Pause] [Next] [More]
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
        ) {
            val fav = track?.isFavorite == true
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .bouncyClick(onClick = onToggleFavorite)
            ) {
                Icon(
                    imageVector = if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (fav) (if (bc.isDark) tokens.palette.accent else Color(0xFFE11D48)) else bc.inkMuted,
                    modifier = Modifier.size(21.dp)
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .bouncyClick(onClick = onPrev)
            ) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = bc.ink, modifier = Modifier.size(31.dp))
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(if (bc.isDark) Color.White else tokens.palette.accent)
                    .then(if (!bc.isDark) Modifier.border(1.4.dp, tokens.palette.borderColor, CircleShape) else Modifier)
                    .bouncyClick(onClick = onTogglePlay)
            ) {
                Icon(
                    imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (playback.isPlaying) "Pause" else "Play",
                    tint = if (bc.isDark) Color(0xFF0E1016) else tokens.palette.onAccent,
                    modifier = Modifier.size(30.dp)
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .bouncyClick(onClick = onNext)
            ) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = bc.ink, modifier = Modifier.size(31.dp))
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .bouncyClick(onClick = onOpenTrackMenu)
            ) {
                Icon(Icons.Rounded.MoreHoriz, contentDescription = "More Options", tint = bc.inkMuted, modifier = Modifier.size(22.dp))
            }
        }

        // 3. Slim Mode-Adaptive Bottom Row (Lyrics | Output or Queue Controls | Queue)
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
        ) {
            val lyricsActive = activeScreen == "LYRICS"
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (lyricsActive) pillActiveFill else pillFill)
                    .border(0.8.dp, pillBorder, CircleShape)
                    .bouncyClick { if (lyricsActive) onBackToDeck() else onOpenLyrics() }
            ) {
                Icon(Icons.Rounded.Lyrics, contentDescription = "Lyrics", tint = if (lyricsActive) pillActiveInk else bc.ink, modifier = Modifier.size(19.dp))
            }

            if (activeScreen == "QUEUE") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 14.dp)
                        .clip(CircleShape)
                        .background(pillFill)
                        .border(0.8.dp, pillBorder, CircleShape)
                        .padding(3.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(CircleShape)
                            .background(if (isShuffleOn) pillActiveFill else Color.Transparent)
                            .bouncyClick(onClick = onCycleShuffle)
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", tint = if (isShuffleOn) pillActiveInk else bc.ink, modifier = Modifier.size(18.dp))
                    }
                    val repOn = repeatMode != RepeatModeState.OFF
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(CircleShape)
                            .background(if (repOn) pillActiveFill else Color.Transparent)
                            .bouncyClick(onClick = onCycleRepeat)
                    ) {
                        Icon(
                            imageVector = if (repeatMode == RepeatModeState.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            contentDescription = "Repeat",
                            tint = if (repOn) pillActiveInk else bc.ink,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(CircleShape)
                            .bouncyClick(onClick = onOpenAudioOutput)
                    ) {
                        Icon(outputIcon, contentDescription = "Audio Output", tint = bc.ink, modifier = Modifier.size(18.dp))
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(pillFill)
                        .border(0.8.dp, pillBorder, CircleShape)
                        .clickable(onClick = onOpenSignalPath)
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Icon(outputIcon, contentDescription = null, tint = bc.inkMuted, modifier = Modifier.size(14.dp))
                    Text(
                        text = "$qualityLbl · $deviceLabel",
                        color = bc.inkMuted,
                        fontFamily = tokens.bodyFont,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }
            }

            val queueActive = activeScreen == "QUEUE"
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (queueActive) pillActiveFill else pillFill)
                    .border(0.8.dp, pillBorder, CircleShape)
                    .bouncyClick { if (queueActive) onBackToDeck() else onOpenQueue() }
            ) {
                Icon(Icons.Rounded.QueueMusic, contentDescription = "Queue", tint = if (queueActive) pillActiveInk else bc.ink, modifier = Modifier.size(19.dp))
            }
        }
    }
}

// ==============================================================================
// SCREEN 1: UNCLUTTERED FULL KINETIC LYRICS SCREEN (Pure Neo-Brutalism)
// ==============================================================================
@Composable
fun BounzeStudioFullLyricsScreen(
    track: TrackEntity?,
    playback: PlaybackUiState,
    settings: OrngSettingsState,
    triLineBundle: TriLineParsedBundle,
    parsedLyrics: ParsedLyrics,
    healedTranslations: Map<Int, String>,
    activeLyricIdx: Int,
    playerActiveLinePlan: TimedLyricLinePlan?,
    playerVocalSnap: LiveVocalSyncSnapshot,
    offsetMs: Long,
    showTranslation: Boolean,
    showPronunciation: Boolean,
    lyricsFetchStatus: LyricsFetchStatus,
    isShuffleOn: Boolean,
    repeatMode: RepeatModeState,
    onReturnFromLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenAudioOutput: () -> Unit,
    onOpenSignalPath: () -> Unit,
    onOpenTrackMenu: () -> Unit,
    onOpenLyricsSource: () -> Unit,
    onOpenLyricStory: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onCycleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleTranslation: () -> Unit,
    onTogglePronunciationClick: () -> Unit,
    onAdjustSyncOffset: (Long) -> Unit,
    onKaraokeChange: (Float) -> Unit,
    onFetchLyrics: () -> Unit,
    onSeekLyricLine: (Long) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val listState = rememberLazyListState()
    val stageLyricFamily = remember(settings.nowPlayingStageMode, settings.activeSkinId) {
        com.example.orng.ui.studio.resolveStageLyricFamily(settings.nowPlayingStageMode, settings.activeSkinId)
    }
    var showToolsTray by remember { mutableStateOf(false) }
    var posterLyricsMode by remember(stageLyricFamily) {
        mutableStateOf(stageLyricFamily == com.example.orng.ui.studio.BounzeStageLyricFamily.POSTER_DISPLAY)
    }
    var motionPreset by remember(stageLyricFamily) {
        mutableStateOf(
            when (stageLyricFamily) {
                com.example.orng.ui.studio.BounzeStageLyricFamily.VINYL_LINER -> com.example.orng.ui.studio.BounzeLyricMotionPreset.EDITORIAL_WAVE
                com.example.orng.ui.studio.BounzeStageLyricFamily.TAPE_COUNTER -> com.example.orng.ui.studio.BounzeLyricMotionPreset.KARAOKE_SWEEP
                com.example.orng.ui.studio.BounzeStageLyricFamily.STUDIO_PHOSPHOR -> com.example.orng.ui.studio.BounzeLyricMotionPreset.SPRING_POP
                com.example.orng.ui.studio.BounzeStageLyricFamily.MINIMAL_SLEEVE -> com.example.orng.ui.studio.BounzeLyricMotionPreset.FOCUS_DEPTH
                else -> com.example.orng.ui.studio.BounzeLyricMotionPreset.LIQUID_GLOW
            }
        )
    }

    // Frame-steered zero-jitter lyric clock driving both Concert Poster and Fluid word-sync modes
    val precisionLyricClock = com.example.orng.ui.studio.rememberBounzePrecisionLyricClock(
        trackKey = track?.id ?: "lyrics_idle",
        positionMs = playback.positionMs,
        offsetMs = offsetMs,
        isPlaying = playback.isPlaying,
        active = true
    )

    val posterEntries = remember(triLineBundle.items, parsedLyrics.lines, showTranslation, showPronunciation, healedTranslations.size) {
        if (triLineBundle.items.isEmpty()) emptyList()
        else {
            val leadLines = triLineBundle.items.mapIndexed { idx, item ->
                val ts = parsedLyrics.lines.getOrNull(idx)?.timestampMs ?: (idx * 3200L)
                StudioLyricLine(timeMs = ts, text = item.line1Original)
            }
            val subLines = if (showTranslation || showPronunciation) {
                triLineBundle.items.mapIndexed { idx, item ->
                    val ts = parsedLyrics.lines.getOrNull(idx)?.timestampMs ?: (idx * 3200L)
                    val sub = when {
                        showTranslation -> item.line3Translation.ifBlank { healedTranslations[idx].orEmpty() }.ifBlank { if (showPronunciation) item.line2Secondary else "" }
                        showPronunciation -> item.line2Secondary
                        else -> ""
                    }
                    StudioLyricLine(timeMs = ts, text = sub)
                }
            } else null
            posterPrepareLines(lines = leadLines, subLines = subLines, subAlpha = 0.62f)
        }
    }
    val chorusStartsMs = remember(triLineBundle.items, parsedLyrics.lines) {
        com.example.orng.ui.studio.BounzeChorusJumpDetector.detectChorusStartsMs(
            triLineBundle.items.mapIndexed { idx, item ->
                com.example.orng.ui.studio.BounzeChorusJumpDetector.TimedLine(
                    timeMs = parsedLyrics.lines.getOrNull(idx)?.timestampMs ?: (idx * 3000L),
                    text = item.line1Original
                )
            }
        )
    }

    val providerName = remember(lyricsFetchStatus.message, settings.preferredLyricsProviderId) {
        resolveCleanLyricsProviderName(lyricsFetchStatus.message, settings.preferredLyricsProviderId)
    }

    // Adaptive lead-ahead golden-ratio scroll: smoothly glides active line to ~26% focal height
    // and respects manual user scrolling before softly re-centering
    var userScrolledAtMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            userScrolledAtMs = android.os.SystemClock.uptimeMillis()
        }
    }
    LaunchedEffect(activeLyricIdx, posterLyricsMode) {
        if (posterLyricsMode || activeLyricIdx < 0 || activeLyricIdx >= triLineBundle.items.size) return@LaunchedEffect
        val sinceUserScroll = android.os.SystemClock.uptimeMillis() - userScrolledAtMs
        if (userScrolledAtMs > 0L && sinceUserScroll < 3_200L) return@LaunchedEffect
        runCatching {
            val viewportH = listState.layoutInfo.viewportSize.height
            val focalOffsetPx = -(viewportH * 0.24f).toInt()
            listState.animateScrollToItem(
                index = activeLyricIdx,
                scrollOffset = focalOffsetPx
            )
        }
    }

    val dynPal = rememberDynamicNowPlayingPalette(track)
    val bc = remember(dynPal.canvasTop, dynPal.canvasBottom) { resolveBackdropContrast(dynPal.canvasTop, dynPal.canvasBottom) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(dynPal.canvasTop, dynPal.canvasBottom)))
    ) {
        if (bc.isDark) {
            BounzeArtworkMeshBackdrop(
                artworkUrl = track?.artUri,
                fallbackSeedColor = dynPal.canvasTop,
                trackKey = track?.id ?: "lyrics",
                modifier = Modifier.matchParentSize(),
            )
        }
        Column(modifier = Modifier.fillMaxSize()) {
            // Sleek Editorial Top Header: Mini Cover + Track Title/Artist + 1-Tap Kinetic Motion Pill + Tools & Share
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(bc.surface2)
                    .border(1.8.dp, bc.border, RoundedCornerShape(11.dp))
                    .clickable(onClick = onReturnFromLyrics)
            ) {
                if (!track?.artUri.isNullOrBlank()) {
                    AsyncImage(
                        model = track?.artUri,
                        contentDescription = "Back to Stage",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = bc.inkMuted, modifier = Modifier.align(Alignment.Center))
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onReturnFromLyrics)
            ) {
                Text(
                    text = track?.title.orEmpty().ifBlank { LocalBounzeStrings.current.nowPlayingLyrics },
                    color = bc.ink,
                    fontFamily = tokens.displayFont,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
                Text(
                    text = track?.artist.orEmpty().ifBlank { providerName },
                    color = bc.inkMuted,
                    fontFamily = tokens.bodyFont,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }

            val headerPillFill = if (bc.isDark) Color.White.copy(alpha = 0.13f) else bc.surface
            val headerPillBorder = if (bc.isDark) Color.White.copy(alpha = 0.18f) else bc.border.copy(alpha = 0.35f)
            val lyricsStyleLabel = if (posterLyricsMode) "Poster" else motionPreset.label
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (posterLyricsMode) (if (bc.isDark) Color.White else tokens.palette.accent) else headerPillFill)
                        .border(0.8.dp, headerPillBorder, CircleShape)
                        .bouncyClick {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            val presets = com.example.orng.ui.studio.BounzeLyricMotionPreset.values()
                            if (posterLyricsMode) {
                                posterLyricsMode = false
                                motionPreset = presets.first()
                            } else if (motionPreset.ordinal == presets.lastIndex) {
                                posterLyricsMode = true
                            } else {
                                motionPreset = presets[motionPreset.ordinal + 1]
                            }
                        }
                        .padding(horizontal = 11.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = lyricsStyleLabel,
                        color = if (posterLyricsMode) (if (bc.isDark) Color(0xFF0E1016) else tokens.palette.onAccent) else bc.ink,
                        fontFamily = tokens.bodyFont,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (showToolsTray) (if (bc.isDark) Color.White else tokens.palette.accent) else headerPillFill)
                        .border(0.8.dp, headerPillBorder, CircleShape)
                        .bouncyClick { showToolsTray = !showToolsTray }
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Sync & Karaoke Tools", tint = if (showToolsTray) (if (bc.isDark) Color(0xFF0E1016) else tokens.palette.onAccent) else bc.ink, modifier = Modifier.size(17.dp))
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(headerPillFill)
                        .border(0.8.dp, headerPillBorder, CircleShape)
                        .bouncyClick(onClick = onOpenLyricStory)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share Lyric Card", tint = bc.ink, modifier = Modifier.size(16.dp))
                }
            }
        }

        // Collapsible Lyrics Tools Tray (Sync Offset + Vocal Remover + Pure Motion Modes)
        AnimatedVisibility(visible = showToolsTray) {
            Column(
                verticalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (bc.isDark) Color(0xD9141519) else bc.surface)
                    .border(
                        width = 1.dp,
                        color = if (bc.isDark) Color.White.copy(alpha = 0.14f) else bc.border.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Sync ${if (offsetMs >= 0L) "+$offsetMs" else "$offsetMs"} ms",
                        color = bc.ink,
                        fontFamily = tokens.monoFont,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf("-500" to -500L, "-100" to -100L, "0" to 0L, "+100" to 100L, "+500" to 500L).forEach { (lbl, delta) ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (delta == 0L) tokens.palette.accent else bc.surface2)
                                    .border(1.dp, if (bc.isDark) Color.White.copy(alpha = 0.14f) else bc.border.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                    .clickable {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        onAdjustSyncOffset(delta)
                                    }
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = lbl,
                                    color = if (delta == 0L) tokens.palette.onAccent else bc.ink,
                                    fontFamily = tokens.monoFont,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val karaokeOn = settings.karaokeStrength > 0.05f
                    Text(
                        text = if (karaokeOn) "Vocal Remover ${(settings.karaokeStrength * 100).toInt()}%" else "Vocal Remover",
                        color = bc.ink,
                        fontFamily = tokens.bodyFont,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf("Off" to 0f, "50%" to 0.50f, "85%" to 0.85f, "Max" to 0.98f).forEach { (lbl, lvl) ->
                            val selectedLvl = kotlin.math.abs(settings.karaokeStrength - lvl) < 0.08f
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selectedLvl) tokens.palette.accent else bc.surface2)
                                    .border(1.dp, if (bc.isDark) Color.White.copy(alpha = 0.14f) else bc.border.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                    .clickable {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        onKaraokeChange(lvl)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = lbl,
                                    color = if (selectedLvl) tokens.palette.onAccent else bc.ink,
                                    fontFamily = tokens.bodyFont,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (chorusStartsMs.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(tokens.palette.accent)
                                .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    com.example.orng.ui.studio.BounzeChorusJumpDetector.nextChorusMs(chorusStartsMs, playback.positionMs)?.let(onSeekLyricLine)
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Jump to Chorus",
                                color = tokens.palette.onAccent,
                                fontFamily = tokens.bodyFont,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (posterLyricsMode) tokens.palette.accent else bc.surface2)
                            .border(1.dp, if (bc.isDark) Color.White.copy(alpha = 0.14f) else bc.border.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                posterLyricsMode = !posterLyricsMode
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (posterLyricsMode) "Concert Poster: On" else "Concert Poster",
                            color = if (posterLyricsMode) tokens.palette.onAccent else bc.ink,
                            fontFamily = tokens.bodyFont,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                com.example.orng.ui.studio.BounzeLyricMotionPresetBar(
                    selected = motionPreset,
                    isDarkBackdrop = bc.isDark,
                    accentColor = tokens.palette.accent,
                    inkColor = bc.ink,
                    onSelect = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        posterLyricsMode = false
                        motionPreset = it
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Main Flagship Lyrics Viewport: Concert Poster Kinetic Mode OR Optical Depth-Blur Fluid Mode
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (posterLyricsMode && posterEntries.isNotEmpty()) {
                PosterExpressiveLyrics(
                    entries = posterEntries,
                    clock = precisionLyricClock,
                    color = bc.ink,
                    fontFamily = tokens.displayFont,
                    baseSize = (settings.lyricsFontSizeSp.coerceIn(22f, 34f) * 1.18f).sp,
                    reduceMotion = settings.reducedMotion,
                    reduceBlur = settings.reducedMotion,
                    dimAlpha = if (bc.isDark) 0.34f else 0.28f,
                    verticalCenter = true,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 58.dp)
                )
            } else if (triLineBundle.items.isEmpty()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                    modifier = Modifier.fillMaxSize().padding(32.dp)
                ) {
                    Text(
                        text = "No synced lyrics yet",
                        color = bc.ink,
                        fontFamily = tokens.displayFont,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(tokens.palette.accent)
                            .border(1.8.dp, tokens.palette.borderColor, CircleShape)
                            .bouncyClick(onClick = onFetchLyrics)
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "Find Lyrics",
                            color = tokens.palette.onAccent,
                            fontFamily = tokens.displayFont,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            } else {
                val activeGlowPulse by rememberInfiniteTransition(label = "lyric_active_glow").animateFloat(
                    initialValue = 0.86f,
                    targetValue = 1.0f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1900, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "lyric_glow_breath"
                )
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(22.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0.0f to Color.Transparent,
                                    0.07f to Color.Black,
                                    0.84f to Color.Black,
                                    1.0f to Color.Transparent
                                ),
                                blendMode = BlendMode.DstIn
                            )
                        }
                        .brutalElasticOverscroll()
                ) {
                    itemsIndexed(triLineBundle.items, key = { idx, item -> "flyr_${idx}_${item.line1Original.hashCode()}" }) { idx, item ->
                        val isActive = idx == activeLyricIdx
                        val isPassed = activeLyricIdx >= 0 && idx < activeLyricIdx
                        val distFromActive = if (activeLyricIdx < 0) 0 else kotlin.math.abs(idx - activeLyricIdx)
                        val tsMs = parsedLyrics.lines.getOrNull(idx)?.timestampMs ?: 0L
                        val nextTsMs = parsedLyrics.lines.getOrNull(idx + 1)?.timestampMs
                            ?: (if (tsMs > 0L) tsMs + 4200L else playback.durationMs.coerceAtLeast(tsMs + 3600L))
                        val targetBlurPx = when {
                            isActive || listState.isScrollInProgress || activeLyricIdx < 0 || settings.reducedMotion -> 0f
                            distFromActive == 1 -> 2.1f
                            distFromActive == 2 -> 4.2f
                            else -> 6.4f
                        }
                        val opticalBlurPx by animateFloatAsState(
                            targetValue = targetBlurPx,
                            animationSpec = tween(260),
                            label = "lyr_blur_$idx"
                        )

                        val lineScale by animateFloatAsState(
                            targetValue = when {
                                isActive -> 1.025f
                                distFromActive == 1 -> 0.965f
                                else -> 0.935f
                            },
                            animationSpec = spring(dampingRatio = 0.68f, stiffness = 240f),
                            label = "lyr_scale_$idx"
                        )
                        val lineLiftPx by animateFloatAsState(
                            targetValue = if (isActive) -3.5f else 0f,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
                            label = "lyr_lift_$idx"
                        )
                        val lineAlpha by animateFloatAsState(
                            targetValue = when {
                                isActive -> 1.0f
                                distFromActive == 1 -> if (isPassed) 0.52f else 0.64f
                                distFromActive == 2 -> 0.38f
                                else -> 0.24f
                            },
                            animationSpec = tween(260),
                            label = "lyr_alpha_$idx"
                        )

                        val clockNowMs = precisionLyricClock.longValue
                        val rawLineProgress = if (isActive) {
                            val planStart = playerActiveLinePlan?.startMs ?: tsMs
                            val planEnd = (playerActiveLinePlan?.endMs ?: nextTsMs).coerceAtLeast(planStart + 400L)
                            val timeFrac = ((clockNowMs - planStart).toFloat() / (planEnd - planStart).toFloat()).coerceIn(0f, 1f)
                            // When synced LRC timestamps exist, obey exact timestamp timing 1:1 without heuristic drift
                            if (parsedLyrics.isSynced || tsMs > 0L) {
                                timeFrac
                            } else {
                                val voiceProg = playerVocalSnap.voiceAdjustedProgress.coerceIn(0f, 1f)
                                if (voiceProg > 0.02f) (timeFrac * 0.65f + voiceProg * 0.35f).coerceIn(0f, 1f) else timeFrac
                            }
                        } else if (isPassed) 1f else 0f
                        val smoothSweepProgress by animateFloatAsState(
                            targetValue = rawLineProgress,
                            animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
                            label = "lyr_sweep_$idx"
                        )
                        val activeGlowStrength by animateFloatAsState(
                            targetValue = if (isActive) (0.14f + playerVocalSnap.vocalEnergy.coerceIn(0f, 1f) * 0.14f) * activeGlowPulse else 0f,
                            animationSpec = tween(220),
                            label = "lyr_glow_$idx"
                        )

                        val hasBadArmenianLeak = item.line2Secondary.any { it in '\u0530'..'\u058F' } &&
                            (item.line1Original.any { it in "žćčšđŽĆČŠĐ" } || (track?.artist?.any { it in "žćčšđŽĆČŠĐ" } == true))
                        val showLine2 = showPronunciation &&
                            item.line2Secondary.isNotBlank() &&
                            !hasBadArmenianLeak &&
                            !item.line2Secondary.equals(item.line1Original, ignoreCase = true)
                        val l3 = item.line3Translation.ifBlank { healedTranslations[idx].orEmpty() }
                        val showLine3 = showTranslation && l3.isNotBlank()

                        val prevTsMs = if (idx > 0) parsedLyrics.lines.getOrNull(idx - 1)?.timestampMs ?: 0L else 0L
                        val showInterlude = isActive && (
                            (idx == 0 && tsMs >= 4200L && clockNowMs < tsMs - 650L) ||
                                (idx > 0 && tsMs - prevTsMs >= 6500L && clockNowMs < tsMs - 700L)
                            )

                        androidx.compose.animation.AnimatedVisibility(visible = showInterlude) {
                            val gapTotal = (tsMs - prevTsMs).coerceAtLeast(1000L)
                            val gapProg = ((clockNowMs - prevTsMs).toFloat() / gapTotal.toFloat()).coerceIn(0f, 1f)
                            val remainingSec = ((tsMs - clockNowMs).coerceAtLeast(0L) / 1000L).toInt()
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp)
                            ) {
                                com.example.orng.ui.studio.BounzeInstrumentalInterludeDots(
                                    progressFraction = gapProg,
                                    isPlaying = playback.isPlaying,
                                    accentColor = tokens.palette.accent,
                                    mutedColor = bc.ink.copy(alpha = if (bc.isDark) 0.56f else 0.48f)
                                )
                                Text(
                                    text = String.format(Locale.US, "0:%02d", remainingSec),
                                    color = bc.ink.copy(alpha = if (bc.isDark) 0.62f else 0.58f),
                                    fontFamily = tokens.monoFont,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        // Stage-native distinct lyric visual treatment per active stage family
                        val stageAccentInk = when (stageLyricFamily) {
                            com.example.orng.ui.studio.BounzeStageLyricFamily.TAPE_COUNTER -> Color(0xFFFFB84D)
                            com.example.orng.ui.studio.BounzeStageLyricFamily.STUDIO_PHOSPHOR -> Color(0xFF4BE3B0)
                            com.example.orng.ui.studio.BounzeStageLyricFamily.VINYL_LINER -> Color(0xFFF3E2C4)
                            else -> tokens.palette.accent
                        }
                        val secondaryContrastInk = when {
                            isActive -> bc.ink.copy(alpha = if (bc.isDark) 0.82f else 0.76f)
                            distFromActive == 1 -> bc.ink.copy(alpha = if (bc.isDark) 0.58f else 0.54f)
                            else -> bc.inkMuted
                        }
                        val glowColor = if (bc.isDark) stageAccentInk else dynPal.canvasBottom
                        val tsSecTotal = (tsMs / 1000L).coerceAtLeast(0L)
                        val stagePrefixTag = when (stageLyricFamily) {
                            com.example.orng.ui.studio.BounzeStageLyricFamily.VINYL_LINER -> String.format(Locale.US, "%02d", idx + 1)
                            com.example.orng.ui.studio.BounzeStageLyricFamily.TAPE_COUNTER -> String.format(Locale.US, "%02d:%02d", tsSecTotal / 60L, tsSecTotal % 60L)
                            com.example.orng.ui.studio.BounzeStageLyricFamily.STUDIO_PHOSPHOR -> String.format(Locale.US, "%02d:%02d", tsSecTotal / 60L, tsSecTotal % 60L)
                            else -> ""
                        }

                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    scaleX = lineScale
                                    scaleY = lineScale
                                    translationY = lineLiftPx
                                    alpha = lineAlpha
                                    transformOrigin = TransformOrigin(0f, 0.5f)
                                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && opticalBlurPx > 0.5f) {
                                        renderEffect = BlurEffect(opticalBlurPx, opticalBlurPx, TileMode.Decal)
                                    }
                                }
                                .then(
                                    when (stageLyricFamily) {
                                        com.example.orng.ui.studio.BounzeStageLyricFamily.STUDIO_PHOSPHOR -> Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isActive) Color(0xFF0A1412).copy(alpha = 0.72f) else Color.Transparent)
                                            .border(
                                                width = if (isActive) 1.dp else 0.dp,
                                                color = if (isActive) stageAccentInk.copy(alpha = 0.45f) else Color.Transparent,
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .padding(horizontal = if (isActive) 10.dp else 0.dp, vertical = if (isActive) 8.dp else 0.dp)
                                        com.example.orng.ui.studio.BounzeStageLyricFamily.TAPE_COUNTER -> Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isActive) Color(0xFF1A140C).copy(alpha = 0.65f) else Color.Transparent)
                                            .padding(horizontal = if (isActive) 10.dp else 0.dp, vertical = if (isActive) 6.dp else 0.dp)
                                        else -> Modifier
                                    }
                                )
                                .drawWithContent {
                                    if (activeGlowStrength > 0.01f) {
                                        val sweepX = (size.width * smoothSweepProgress).coerceIn(size.width * 0.14f, size.width)
                                        drawRoundRect(
                                            brush = Brush.horizontalGradient(
                                                colors = listOf(
                                                    glowColor.copy(alpha = activeGlowStrength * 0.90f),
                                                    glowColor.copy(alpha = activeGlowStrength * 0.42f),
                                                    Color.Transparent
                                                ),
                                                startX = 0f,
                                                endX = (sweepX + size.width * 0.28f).coerceAtMost(size.width * 1.15f)
                                            ),
                                            topLeft = androidx.compose.ui.geometry.Offset(-10.dp.toPx(), -4.dp.toPx()),
                                            size = androidx.compose.ui.geometry.Size(size.width + 16.dp.toPx(), size.height + 8.dp.toPx()),
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx(), 14.dp.toPx())
                                        )
                                    }
                                    drawContent()
                                    if (isActive && smoothSweepProgress > 0.01f) {
                                        val barY = size.height + 5.dp.toPx()
                                        val trackColor = if (bc.isDark) Color.White.copy(alpha = 0.11f) else bc.ink.copy(alpha = 0.10f)
                                        drawLine(
                                            color = trackColor,
                                            start = androidx.compose.ui.geometry.Offset(0f, barY),
                                            end = androidx.compose.ui.geometry.Offset(size.width * 0.62f, barY),
                                            strokeWidth = 2.dp.toPx(),
                                            cap = androidx.compose.ui.graphics.StrokeCap.Round
                                        )
                                        drawLine(
                                            brush = Brush.horizontalGradient(
                                                colors = listOf(
                                                    stageAccentInk.copy(alpha = 0.72f),
                                                    if (bc.isDark) Color.White else stageAccentInk
                                                )
                                            ),
                                            start = androidx.compose.ui.geometry.Offset(0f, barY),
                                            end = androidx.compose.ui.geometry.Offset(size.width * 0.62f * smoothSweepProgress, barY),
                                            strokeWidth = 2.2.dp.toPx(),
                                            cap = androidx.compose.ui.graphics.StrokeCap.Round
                                        )
                                    }
                                }
                        ) {
                            if (stagePrefixTag.isNotEmpty()) {
                                Text(
                                    text = stagePrefixTag,
                                    color = if (isActive) stageAccentInk else bc.inkMuted.copy(alpha = 0.55f),
                                    fontFamily = tokens.monoFont,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                com.example.orng.ui.studio.BounzeKineticLyricLineCard(
                                    lineIndex = idx,
                                    activeIndex = activeLyricIdx,
                                    originalText = item.line1Original,
                                    pronunciationText = if (showLine2) item.line2Secondary else "",
                                    translationText = if (showLine3) l3 else "",
                                    showPronunciation = showLine2,
                                    showTranslation = showLine3,
                                    baseFontSizeSp = settings.lyricsFontSizeSp.coerceIn(18f, 34f),
                                    motionPreset = motionPreset,
                                    activeLinePlan = if (isActive) playerActiveLinePlan else null,
                                    vocalSnap = playerVocalSnap,
                                    positionMs = clockNowMs,
                                    isPlaying = playback.isPlaying,
                                    primaryInk = if (isActive && stageLyricFamily == com.example.orng.ui.studio.BounzeStageLyricFamily.STUDIO_PHOSPHOR) stageAccentInk else bc.ink,
                                    mutedInk = secondaryContrastInk,
                                    accentColor = stageAccentInk,
                                    isDarkBackdrop = bc.isDark,
                                    onClickSeek = {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        if (tsMs > 0L) onSeekLyricLine(tsMs)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Soft Floating Action Strip at bottom of Lyrics Viewport (Pronunciation | Provider | Translate)
            val floatPillFill = if (bc.isDark) Color.White.copy(alpha = 0.13f) else bc.surface
            val floatPillActive = if (bc.isDark) Color.White else tokens.palette.accent
            val floatPillActiveInk = if (bc.isDark) Color(0xFF0E1016) else tokens.palette.onAccent
            val floatPillBorder = if (bc.isDark) Color.White.copy(alpha = 0.18f) else bc.border.copy(alpha = 0.35f)
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (showPronunciation) floatPillActive else floatPillFill)
                        .border(0.8.dp, floatPillBorder, CircleShape)
                        .bouncyClick(onClick = onTogglePronunciationClick)
                ) {
                    Icon(Icons.Rounded.Language, contentDescription = "Pronunciation", tint = if (showPronunciation) floatPillActiveInk else bc.ink, modifier = Modifier.size(18.dp))
                }

                Text(
                    text = "Lyrics · $providerName",
                    color = bc.inkMuted,
                    fontFamily = tokens.bodyFont,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onOpenLyricsSource)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (showTranslation) floatPillActive else floatPillFill)
                        .border(0.8.dp, floatPillBorder, CircleShape)
                        .bouncyClick(onClick = onToggleTranslation)
                ) {
                    Icon(Icons.Rounded.Translate, contentDescription = "Translate", tint = if (showTranslation) floatPillActiveInk else bc.ink, modifier = Modifier.size(17.dp))
                }
            }
        }

        // Unified Slim Translucent Bottom Deck with Inline Scrubber
        BounzeUnifiedBottomTransportDeck(
            activeScreen = "LYRICS",
            track = track,
            playback = playback,
            isShuffleOn = isShuffleOn,
            repeatMode = repeatMode,
            onBackToDeck = onReturnFromLyrics,
            onOpenLyrics = onReturnFromLyrics,
            onOpenQueue = onOpenQueue,
            onOpenAudioOutput = onOpenAudioOutput,
            onOpenSignalPath = onOpenSignalPath,
            onOpenTrackMenu = onOpenTrackMenu,
            onToggleFavorite = onToggleFavorite,
            onPrev = onPrev,
            onTogglePlay = onTogglePlay,
            onNext = onNext,
            onVolumeChange = onVolumeChange,
            onCycleShuffle = onCycleShuffle,
            onCycleRepeat = onCycleRepeat,
            onSeekMs = onSeekLyricLine
        )
        }
    }
}

// ==============================================================================
// SCREEN 2: ULTRA-CLEAN STREAMLINED QUEUE SCREEN (Pure Neo-Brutalism)
// ==============================================================================
@Composable
fun BounzeStudioCleanQueueScreen(
    track: TrackEntity?,
    playback: PlaybackUiState,
    isShuffleOn: Boolean,
    repeatMode: RepeatModeState,
    onSelectTrack: (TrackEntity) -> Unit,
    onOpenQueueManage: () -> Unit,
    onBackToDeck: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenAudioOutput: () -> Unit,
    onOpenSignalPath: () -> Unit,
    onOpenTrackMenu: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onCycleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current

    var activeTab by remember { mutableStateOf("UP_NEXT") } // UP_NEXT, FAMILIAR, DISCOVERY
    var refreshNonce by remember { mutableIntStateOf(0) }
    var vibeBundle by remember { mutableStateOf<SmartQueueVibeBundle?>(null) }
    var loadingVibe by remember { mutableStateOf(false) }

    val seedTrack = remember(playback.queue, track?.id) {
        track ?: playback.queue.firstOrNull()
    }

    LaunchedEffect(seedTrack?.id, seedTrack?.title, seedTrack?.artist, refreshNonce) {
        val seed = seedTrack ?: return@LaunchedEffect
        loadingVibe = true
        val localPool = playback.queue.map { q ->
            YtMusicItem(
                videoId = if (q.id.startsWith("yt_")) q.id.removePrefix("yt_") else "local_${q.id}",
                title = q.title,
                artist = q.artist,
                album = q.album,
                durationSec = (q.durationMs / 1000L).coerceAtLeast(0L),
                thumbnailUrl = q.artUri.orEmpty(),
                isVideo = false
            )
        }
        vibeBundle = runCatching {
            BounzePersonalAlgorithmAndVibeEngine.buildSmartQueueRecommendations(
                context = context,
                seedVideoId = if (seed.id.startsWith("yt_")) seed.id.removePrefix("yt_") else "",
                seedTitle = seed.title,
                seedArtist = seed.artist,
                seedGenre = seed.genre,
                localLibraryPool = localPool,
                forceRefresh = refreshNonce > 0
            )
        }.getOrNull()
        loadingVibe = false
    }

    val activeRecs: List<SmartVibeTrackRecommendation> = when (activeTab) {
        "FAMILIAR" -> vibeBundle?.familiarTracks.orEmpty()
        "DISCOVERY" -> vibeBundle?.discoveryTracks.orEmpty()
        else -> emptyList()
    }

    val dynPal = rememberDynamicNowPlayingPalette(track)
    val bc = remember(dynPal.canvasTop, dynPal.canvasBottom) { resolveBackdropContrast(dynPal.canvasTop, dynPal.canvasBottom) }
    val totalQueueMin = remember(playback.queue) { (playback.queue.sumOf { (it.durationMs / 1000L).coerceAtLeast(0L) } / 60L).toInt() }
    val losslessCount = remember(playback.queue) {
        playback.queue.count { it.codec.uppercase(Locale.US) in setOf("FLAC", "ALAC", "WAV", "DSD") }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(dynPal.canvasTop, dynPal.canvasBottom)))
    ) {
        if (bc.isDark) {
            BounzeArtworkMeshBackdrop(
                artworkUrl = track?.artUri,
                fallbackSeedColor = dynPal.canvasTop,
                trackKey = track?.id ?: "queue",
                modifier = Modifier.matchParentSize(),
            )
        }
        Column(modifier = Modifier.fillMaxSize()) {
        val qPillBg = if (bc.isDark) Color.White.copy(alpha = 0.12f) else bc.surface
        val qPillActiveBg = if (bc.isDark) Color.White else tokens.palette.accent
        val qPillActiveInk = if (bc.isDark) Color(0xFF0E1016) else tokens.palette.onAccent
        val qPillBorder = if (bc.isDark) Color.White.copy(alpha = 0.16f) else bc.border.copy(alpha = 0.35f)
        // 1. Clean Top Queue Header Row: Queue | Edit
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Text(
                text = "Queue",
                color = bc.ink,
                fontFamily = tokens.displayFont,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable(onClick = onBackToDeck)
            )
            Text(
                text = "Edit",
                color = bc.ink,
                fontFamily = tokens.bodyFont,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenQueueManage)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }

        // 2 & 3. Flagship 4-Mode Queue, AutoMix Oscilloscope & Smart Auto-DJ Console Body
        BounzeFlagshipQueueConsoleBody(
            track = track,
            playback = playback,
            activeTab = activeTab,
            onSelectTab = { activeTab = it },
            familiarRecs = vibeBundle?.familiarTracks.orEmpty(),
            discoveryRecs = vibeBundle?.discoveryTracks.orEmpty(),
            loadingVibe = loadingVibe,
            onRefreshVibe = { refreshNonce++ },
            isDarkBackdrop = bc.isDark,
            ink = bc.ink,
            inkMuted = bc.inkMuted,
            border = bc.border,
            onSelectTrack = onSelectTrack,
            onOpenQueueManage = onOpenQueueManage,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )

        HorizontalDivider(
            color = if (bc.isDark) Color.White.copy(alpha = 0.10f) else bc.border.copy(alpha = 0.16f),
            thickness = 0.6.dp,
        )

        // 4. Exact Same Unified Persistent Bottom Deck with [Shuffle | Repeat | AutoPlay]!
        BounzeUnifiedBottomTransportDeck(
            activeScreen = "QUEUE",
            track = track,
            playback = playback,
            isShuffleOn = isShuffleOn,
            repeatMode = repeatMode,
            onBackToDeck = onBackToDeck,
            onOpenLyrics = onOpenLyrics,
            onOpenQueue = onBackToDeck,
            onOpenAudioOutput = onOpenAudioOutput,
            onOpenSignalPath = onOpenSignalPath,
            onOpenTrackMenu = onOpenTrackMenu,
            onToggleFavorite = onToggleFavorite,
            onPrev = onPrev,
            onTogglePlay = onTogglePlay,
            onNext = onNext,
            onVolumeChange = onVolumeChange,
            onCycleShuffle = onCycleShuffle,
            onCycleRepeat = onCycleRepeat
        )
        }
    }
}
