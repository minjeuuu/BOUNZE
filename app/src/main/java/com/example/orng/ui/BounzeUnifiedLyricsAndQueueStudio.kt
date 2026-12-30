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
    var showToolsTray by remember { mutableStateOf(false) }
    var posterLyricsMode by remember { mutableStateOf(false) }
    var terminalLyricsMode by remember { mutableStateOf(false) }
    var motionPreset by remember { mutableStateOf(com.example.orng.ui.studio.BounzeLyricMotionPreset.LIQUID_GLOW) }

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
                                terminalLyricsMode = false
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

        // Collapsible Lyrics Tools Tray (Sync Offset + Vocal Remover)
        AnimatedVisibility(visible = showToolsTray) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(bc.surface)
                    .border(1.6.dp, bc.border, RoundedCornerShape(14.dp))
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
                        fontFamily = tokens.bodyFont,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf("-500" to -500L, "-100" to -100L, "0" to 0L, "+100" to 100L, "+500" to 500L).forEach { (lbl, delta) ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (delta == 0L) tokens.palette.accent else bc.surface2)
                                    .border(1.2.dp, bc.border, RoundedCornerShape(8.dp))
                                    .clickable { onAdjustSyncOffset(delta) }
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                Text(lbl, color = if (delta == 0L) tokens.palette.onAccent else bc.ink, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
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
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf("Off" to 0f, "50%" to 0.50f, "85%" to 0.85f, "Max" to 0.98f).forEach { (lbl, lvl) ->
                            val selectedLvl = kotlin.math.abs(settings.karaokeStrength - lvl) < 0.08f
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selectedLvl) tokens.palette.accent else bc.surface2)
                                    .border(1.2.dp, bc.border, RoundedCornerShape(8.dp))
                                    .clickable { onKaraokeChange(lvl) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(lbl, color = if (selectedLvl) tokens.palette.onAccent else bc.ink, fontFamily = tokens.bodyFont, fontSize = 10.sp, fontWeight = FontWeight.Bold)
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
                                .border(1.2.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                                .clickable {
                                    com.example.orng.ui.studio.BounzeChorusJumpDetector.nextChorusMs(chorusStartsMs, playback.positionMs)?.let(onSeekLyricLine)
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Jump to Chorus", color = tokens.palette.onAccent, fontFamily = tokens.bodyFont, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (terminalLyricsMode) tokens.palette.accent else bc.surface2)
                            .border(1.2.dp, bc.border, RoundedCornerShape(8.dp))
                            .clickable { terminalLyricsMode = !terminalLyricsMode }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(if (terminalLyricsMode) "Mono View: On" else "Mono View", color = if (terminalLyricsMode) tokens.palette.onAccent else bc.ink, fontFamily = tokens.bodyFont, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                com.example.orng.ui.studio.BounzeLyricMotionPresetBar(
                    selected = motionPreset,
                    isDarkBackdrop = bc.isDark,
                    accentColor = tokens.palette.accent,
                    inkColor = bc.ink,
                    onSelect = { motionPreset = it },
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
            } else if (terminalLyricsMode && triLineBundle.items.isNotEmpty()) {
                com.example.orng.ui.studio.BounzeTerminalLyricsView(
                    lines = triLineBundle.items.mapIndexed { idx, item ->
                        com.example.orng.ui.studio.BounzeChorusJumpDetector.TimedLine(
                            timeMs = parsedLyrics.lines.getOrNull(idx)?.timestampMs ?: (idx * 3000L),
                            text = item.line1Original
                        )
                    },
                    activeIndex = activeLyricIdx,
                    trackTitle = track?.title.orEmpty(),
                    trackArtist = track?.artist.orEmpty(),
                    onSeekMs = onSeekLyricLine,
                    modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 6.dp)
                )
            } else if (triLineBundle.items.isEmpty()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                    modifier = Modifier.fillMaxSize().padding(32.dp)
                ) {
                    Text("No synced lyrics yet", color = bc.ink, fontFamily = tokens.displayFont, fontSize = 19.sp, fontWeight = FontWeight.Black)
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(tokens.palette.accent)
                            .border(1.8.dp, tokens.palette.borderColor, CircleShape)
                            .bouncyClick(onClick = onFetchLyrics)
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Text("Find Lyrics", color = tokens.palette.onAccent, fontFamily = tokens.displayFont, fontSize = 13.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
            } else {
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
                        val targetBlurPx = when {
                            isActive || listState.isScrollInProgress || activeLyricIdx < 0 -> 0f
                            distFromActive == 1 -> 2.4f
                            distFromActive == 2 -> 4.6f
                            else -> 6.8f
                        }
                        val opticalBlurPx by animateFloatAsState(
                            targetValue = targetBlurPx,
                            animationSpec = tween(260),
                            label = "lyr_blur_$idx"
                        )

                        val lineScale by animateFloatAsState(
                            targetValue = when {
                                isActive -> 1.02f
                                distFromActive == 1 -> 0.955f
                                else -> 0.925f
                            },
                            animationSpec = spring(dampingRatio = 0.68f, stiffness = 240f),
                            label = "lyr_scale_$idx"
                        )
                        val lineLiftPx by animateFloatAsState(
                            targetValue = if (isActive) -4f else 0f,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
                            label = "lyr_lift_$idx"
                        )
                        val lineAlpha by animateFloatAsState(
                            targetValue = when {
                                isActive -> 1.0f
                                distFromActive == 1 -> if (isPassed) 0.48f else 0.56f
                                distFromActive == 2 -> 0.34f
                                else -> 0.22f
                            },
                            animationSpec = tween(260),
                            label = "lyr_alpha_$idx"
                        )

                        val hasBadArmenianLeak = item.line2Secondary.any { it in '\u0530'..'\u058F' } &&
                            (item.line1Original.any { it in "žćčšđŽĆČŠĐ" } || (track?.artist?.any { it in "žćčšđŽĆČŠĐ" } == true))
                        val showLine2 = showPronunciation &&
                            item.line2Secondary.isNotBlank() &&
                            !hasBadArmenianLeak &&
                            !item.line2Secondary.equals(item.line1Original, ignoreCase = true)
                        val l3 = item.line3Translation.ifBlank { healedTranslations[idx].orEmpty() }
                        val showLine3 = showTranslation && l3.isNotBlank()

                        val parsedLine = parsedLyrics.lines.getOrNull(idx)
                        val prevTsMs = if (idx > 0) parsedLyrics.lines.getOrNull(idx - 1)?.timestampMs ?: 0L else 0L
                        val showInterlude = isActive && ((idx == 0 && tsMs >= 4500L && playback.positionMs < tsMs - 800L) || (idx > 0 && tsMs - prevTsMs >= 7500L && playback.positionMs < tsMs - 1000L))

                        if (showInterlude) {
                            val gapTotal = (tsMs - prevTsMs).coerceAtLeast(1000L)
                            val gapProg = ((playback.positionMs - prevTsMs).toFloat() / gapTotal.toFloat()).coerceIn(0f, 1f)
                            com.example.orng.ui.studio.BounzeInstrumentalInterludeDots(
                                progressFraction = gapProg,
                                isPlaying = playback.isPlaying,
                                accentColor = tokens.palette.accent,
                                mutedColor = bc.inkMuted
                            )
                        }

                        Box(
                            modifier = Modifier.graphicsLayer {
                                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && opticalBlurPx > 0.5f) {
                                    renderEffect = BlurEffect(opticalBlurPx, opticalBlurPx, TileMode.Decal)
                                }
                            }
                        ) {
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
                            positionMs = precisionLyricClock.longValue,
                            isPlaying = playback.isPlaying,
                            primaryInk = bc.ink,
                            mutedInk = bc.inkMuted,
                            accentColor = tokens.palette.accent,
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
        // 1. Clean Top Queue Header Row: Queue | [Up Next | Familiar | Discovery] | Select
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                modifier = Modifier.clickable(onClick = onBackToDeck)
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(qPillBg)
                    .border(0.8.dp, qPillBorder, CircleShape)
                    .padding(3.dp)
            ) {
                listOf(
                    "UP_NEXT" to "Up Next",
                    "FAMILIAR" to "Familiar",
                    "DISCOVERY" to "Discovery"
                ).forEach { (id, lbl) ->
                    val sel = activeTab == id
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (sel) qPillActiveBg else Color.Transparent)
                            .clickable {
                                activeTab = id
                                if (id != "UP_NEXT") {
                                    BounzeSmartQueueBridge.activeAutoDjMode = id
                                    BounzeSmartQueueBridge.onAutoplayModeChanged?.invoke(id)
                                }
                            }
                            .padding(vertical = 6.dp)
                    ) {
                        Text(
                            text = lbl,
                            color = if (sel) qPillActiveInk else bc.inkMuted,
                            fontFamily = tokens.bodyFont,
                            fontSize = 11.5.sp,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Text(
                text = "Edit",
                color = bc.ink,
                fontFamily = tokens.bodyFont,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenQueueManage)
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            )
        }

        // 2. Clean AutoPlay Row with Live Familiar / Discovery Switch
        var liveAutoplayMode by remember { mutableStateOf(BounzeSmartQueueBridge.activeAutoDjMode.ifBlank { "FAMILIAR" }) }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp)
        ) {
            Icon(Icons.Rounded.AllInclusive, contentDescription = null, tint = bc.ink, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("AutoPlay", color = bc.ink, fontFamily = tokens.displayFont, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = when (if (activeTab == "UP_NEXT") liveAutoplayMode else activeTab) {
                        "FAMILIAR" -> "Familiar favorites & known artists first"
                        "DISCOVERY" -> "Fresh unheard songs & new artists first"
                        else -> "Similar music, selected to play next"
                    },
                    color = bc.inkMuted,
                    fontFamily = tokens.bodyFont,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }
            if (activeTab != "UP_NEXT") {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(qPillBg)
                        .border(0.8.dp, qPillBorder, CircleShape)
                        .clickable { refreshNonce++ }
                ) {
                    if (loadingVibe) {
                        CircularProgressIndicator(color = bc.ink, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = bc.ink, modifier = Modifier.size(18.dp))
                    }
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(qPillBg)
                        .border(0.8.dp, qPillBorder, CircleShape)
                        .padding(2.dp)
                ) {
                    listOf("FAMILIAR" to "Familiar", "DISCOVERY" to "Discovery").forEach { (mKey, mLabel) ->
                        val isModeActive = liveAutoplayMode == mKey
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isModeActive) qPillActiveBg else Color.Transparent)
                                .clickable {
                                    liveAutoplayMode = mKey
                                    BounzeSmartQueueBridge.activeAutoDjMode = mKey
                                    BounzeSmartQueueBridge.onAutoplayModeChanged?.invoke(mKey)
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = mLabel,
                                color = if (isModeActive) qPillActiveInk else bc.inkMuted,
                                fontFamily = tokens.bodyFont,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // 2b. Compact AutoMix (Harmonic Crossfade Curve) Strip
        val dspRackState by com.example.orng.audio.BounzeAudiophileEngine.dspState.collectAsState()
        var autoMixActive by remember { mutableStateOf(true) }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 2.dp)
        ) {
            Text(
                text = "AutoMix",
                color = bc.inkMuted,
                fontFamily = tokens.bodyFont,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f)
            ) {
                listOf(
                    "OFF" to "Off",
                    "LOG" to "Smooth",
                    "SCURVE" to "Beat Match"
                ).forEach { (k, lbl) ->
                    val sel = when (k) {
                        "OFF" -> !autoMixActive
                        "LOG" -> autoMixActive && dspRackState.crossfadeCurve == com.example.orng.audio.CrossfadeCurve.LOGARITHMIC
                        else -> autoMixActive && dspRackState.crossfadeCurve == com.example.orng.audio.CrossfadeCurve.S_CURVE
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (sel) qPillActiveBg else qPillBg)
                            .border(0.7.dp, if (sel) Color.Transparent else qPillBorder, CircleShape)
                            .clickable {
                                when (k) {
                                    "OFF" -> {
                                        autoMixActive = false
                                        com.example.orng.audio.BounzeRealDualDeckMashupPlayer.setAutoMixEnabled(false)
                                    }
                                    "LOG" -> {
                                        autoMixActive = true
                                        com.example.orng.audio.BounzeRealDualDeckMashupPlayer.setAutoMixEnabled(true)
                                        com.example.orng.audio.BounzeAudiophileEngine.updateDspState {
                                            it.copy(crossfadeCurve = com.example.orng.audio.CrossfadeCurve.LOGARITHMIC)
                                        }
                                    }
                                    else -> {
                                        autoMixActive = true
                                        com.example.orng.audio.BounzeRealDualDeckMashupPlayer.setAutoMixEnabled(true)
                                        com.example.orng.audio.BounzeAudiophileEngine.updateDspState {
                                            it.copy(crossfadeCurve = com.example.orng.audio.CrossfadeCurve.S_CURVE)
                                        }
                                    }
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = lbl,
                            color = if (sel) qPillActiveInk else bc.inkMuted,
                            fontFamily = tokens.bodyFont,
                            fontSize = 10.5.sp,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // 3. Smooth AnimatedContent Tracklist Area
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                label = "queue_tab_switch"
            ) { tab ->
                if (tab == "UP_NEXT") {
                    val activeRowBg = if (bc.isDark) Color.White.copy(alpha = 0.14f) else tokens.palette.accent.copy(alpha = 0.14f)
                    val activeRowHairline = if (bc.isDark) Color.White.copy(alpha = 0.18f) else tokens.palette.accent.copy(alpha = 0.35f)
                    val eqInf = rememberInfiniteTransition(label = "queue_eq_bars")
                    val eqBar1 by eqInf.animateFloat(
                        initialValue = 0.25f,
                        targetValue = 0.95f,
                        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                        label = "eq1",
                    )
                    val eqBar2 by eqInf.animateFloat(
                        initialValue = 0.85f,
                        targetValue = 0.28f,
                        animationSpec = infiniteRepeatable(tween(340, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                        label = "eq2",
                    )
                    val eqBar3 by eqInf.animateFloat(
                        initialValue = 0.35f,
                        targetValue = 0.90f,
                        animationSpec = infiniteRepeatable(tween(510, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                        label = "eq3",
                    )
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.fillMaxSize().brutalElasticOverscroll()
                    ) {
                        itemsIndexed(playback.queue, key = { idx, t -> "clq_${idx}_${t.id}" }) { idx, qTrack ->
                            val isCur = qTrack.id == track?.id
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isCur) activeRowBg else Color.Transparent)
                                        .then(if (isCur) Modifier.border(0.7.dp, activeRowHairline, RoundedCornerShape(12.dp)) else Modifier)
                                        .clickable { onSelectTrack(qTrack) }
                                        .padding(horizontal = 8.dp, vertical = 7.dp)
                                ) {
                                    Box(modifier = Modifier.size(48.dp)) {
                                        GenerativeAlbumCover(track = qTrack, size = 48.dp, cornerRadius = 8.dp)
                                        if (isCur) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .matchParentSize()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color.Black.copy(alpha = 0.42f))
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.Bottom,
                                                    horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                                                    modifier = Modifier.height(16.dp)
                                                ) {
                                                    val bars = if (playback.isPlaying) listOf(eqBar1, eqBar2, eqBar3) else listOf(0.35f, 0.55f, 0.40f)
                                                    bars.forEach { frac ->
                                                        Box(
                                                            modifier = Modifier
                                                                .width(3.dp)
                                                                .fillMaxHeight(frac)
                                                                .clip(CircleShape)
                                                                .background(Color.White)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = qTrack.title,
                                            color = bc.ink,
                                            fontFamily = tokens.displayFont,
                                            fontSize = 15.sp,
                                            fontWeight = if (isCur) FontWeight.Bold else FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            softWrap = false,
                                        )
                                        Text(
                                            text = qTrack.artist,
                                            color = bc.inkMuted,
                                            fontFamily = tokens.bodyFont,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            softWrap = false,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.DragHandle,
                                        contentDescription = "Reorder",
                                        tint = bc.inkMuted.copy(alpha = 0.72f),
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clickable(onClick = onOpenQueueManage)
                                    )
                                }
                                if (!isCur && idx < playback.queue.lastIndex) {
                                    HorizontalDivider(
                                        color = if (bc.isDark) Color.White.copy(alpha = 0.08f) else bc.border.copy(alpha = 0.14f),
                                        thickness = 0.6.dp,
                                        modifier = Modifier.padding(start = 68.dp, end = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                } else if (loadingVibe && activeRecs.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = bc.ink, strokeWidth = 2.2.dp)
                    }
                } else if (activeRecs.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = if (tab == "FAMILIAR") "Play a few more songs so AutoPlay knows your favorites."
                            else "Tap Refresh to load fresh AutoPlay picks.",
                            color = bc.inkMuted,
                            fontSize = 13.5.sp
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.fillMaxSize().brutalElasticOverscroll()
                    ) {
                        itemsIndexed(activeRecs, key = { idx, rec -> "clv_${tab}_${idx}_${rec.item.videoId}_${rec.item.title}" }) { idx, rec ->
                            val tr = rec.item
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            val list = activeRecs.map { it.item }
                                            BounzeSmartQueueBridge.onPlayVibeQueue?.invoke(tr, list)
                                        }
                                        .padding(horizontal = 8.dp, vertical = 7.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(qPillBg)
                                            .border(0.6.dp, qPillBorder, RoundedCornerShape(8.dp))
                                    ) {
                                        if (tr.thumbnailUrl.startsWith("http")) {
                                            AsyncImage(model = tr.thumbnailUrl, contentDescription = tr.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        } else {
                                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = bc.inkMuted)
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(tr.title, color = bc.ink, fontFamily = tokens.displayFont, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                        Text(tr.artist, color = bc.inkMuted, fontFamily = tokens.bodyFont, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(qPillBg)
                                            .border(0.7.dp, qPillBorder, CircleShape)
                                            .clickable { BounzeSmartQueueBridge.onEnqueueVibeTrack?.invoke(tr, true) }
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Play Next", tint = bc.ink, modifier = Modifier.size(16.dp))
                                    }
                                }
                                if (idx < activeRecs.lastIndex) {
                                    HorizontalDivider(
                                        color = if (bc.isDark) Color.White.copy(alpha = 0.08f) else bc.border.copy(alpha = 0.14f),
                                        thickness = 0.6.dp,
                                        modifier = Modifier.padding(start = 68.dp, end = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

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
