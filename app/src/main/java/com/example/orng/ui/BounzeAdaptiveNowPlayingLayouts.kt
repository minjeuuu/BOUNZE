package com.example.orng.ui
import com.example.orng.data.NowPlayingSkin
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.lyrics.LiveVocalSyncSnapshot
import com.example.orng.lyrics.TimedLyricLinePlan
import com.example.orng.lyrics.VoiceSyncGranularity
import java.util.Locale
import coil.compose.AsyncImage
import com.example.ui.theme.LocalOrngTokens
import com.example.orng.data.TrackEntity
import com.example.orng.audio.AudioTelemetry
import com.example.orng.data.RepeatModeState
import com.example.orng.PlaybackUiState
import com.example.orng.data.OrngSettingsState

private fun formatAdaptiveTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val m = totalSec / 60L
    val s = totalSec % 60L
    return if (s < 10L) "$m:0$s" else "$m:$s"
}

private fun formatAdaptiveRemaining(posMs: Long, durMs: Long): String {
    val rem = (durMs - posMs).coerceAtLeast(0L)
    return "-${formatAdaptiveTime(rem)}"
}

@Composable
fun rememberAudioOutputDeviceLabel(): String {
    val dev = rememberActiveAudioOutputDevice()
    return dev.activeExternalName ?: dev.phoneName
}

internal fun buildSpecAndQuality(track: TrackEntity): Pair<String, String> {
    val codec = track.codec.uppercase(Locale.US).ifBlank { "STREAM" }
    val khz = String.format(Locale.US, "%.1f kHz", track.sampleRateHz.coerceAtLeast(44100) / 1000f)
    val isAtmos = codec.contains("ATMOS") || codec.contains("E-AC-3") || codec.contains("EAC3") || codec.contains("AC-4")
    val isLossless = codec in setOf("FLAC", "WAV", "ALAC", "AIFF", "DSD", "DSF", "DFF", "WV", "APE")
    val isHiRes = isLossless && (track.sampleRateHz > 48000 || track.bitDepth > 16)
    val br = if (isLossless && track.bitrateKbps in 1..420) {
        ((track.sampleRateHz.coerceAtLeast(44100) * track.bitDepth.coerceAtLeast(16) * track.channels.coerceIn(1, 2)) / 1000 * 68) / 100
    } else track.bitrateKbps
    val ch = when {
        isAtmos -> "Dolby Atmos"
        track.channels >= 6 -> "5.1"
        track.channels == 1 -> "Mono"
        else -> "Stereo"
    }
    val summary = buildList {
        add(codec)
        if (isLossless && track.bitDepth > 0) add("${track.bitDepth}-bit")
        add(khz)
        if (br > 0) add("$br kbps")
        add(ch)
    }.joinToString(" · ")
    val qualityLbl = when {
        isAtmos -> "Dolby Atmos"
        isHiRes -> "Hi-Res Lossless"
        isLossless -> "Lossless"
        else -> "High quality"
    }
    return summary to qualityLbl
}

/**
 * Pure Neo-Brutalist Tactile Volume Slider.
 */
@Composable
fun BounzeNeoBrutalVolumeBar(
    volume: Float,
    onVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val clamped = volume.coerceIn(0f, 1f)
    var barWidthPx by remember { mutableFloatStateOf(1f) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = Icons.Rounded.VolumeDown,
            contentDescription = "Volume Down",
            tint = tokens.palette.inkMuted,
            modifier = Modifier
                .size(18.dp)
                .clickable { onVolumeChange((clamped - 0.1f).coerceIn(0f, 1f)) }
        )
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .weight(1f)
                .height(22.dp)
                .onSizeChanged { barWidthPx = it.width.coerceAtLeast(1).toFloat() }
                .pointerInput(Unit) {
                    detectTapGestures { offset -> onVolumeChange((offset.x / barWidthPx).coerceIn(0f, 1f)) }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        onVolumeChange((change.position.x / barWidthPx).coerceIn(0f, 1f))
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(tokens.palette.surface2)
                    .border(1.6.dp, tokens.palette.borderColor, CircleShape)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped.coerceAtLeast(0.02f))
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFCCFF00))
                    .border(1.6.dp, Color(0xFF111114), CircleShape)
            )
        }
        Icon(
            imageVector = Icons.Rounded.VolumeUp,
            contentDescription = "Volume Up",
            tint = tokens.palette.inkMuted,
            modifier = Modifier
                .size(18.dp)
                .clickable { onVolumeChange((clamped + 0.1f).coerceIn(0f, 1f)) }
        )
    }
}

@Composable
fun BounzeCompactInlineScrubber(
    positionMs: Long,
    durationMs: Long,
    centerQualityLabel: String? = null,
    onClickQuality: (() -> Unit)? = null,
    onSeekMs: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val safeDur = durationMs.coerceAtLeast(1L)
    val frac = (positionMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)
    var wPx by remember { mutableFloatStateOf(1f) }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = modifier.fillMaxWidth()) {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp)
                .onSizeChanged { wPx = it.width.coerceAtLeast(1).toFloat() }
                .pointerInput(safeDur) {
                    detectTapGestures { off -> onSeekMs(((off.x / wPx).coerceIn(0f, 1f) * safeDur).toLong()) }
                }
                .pointerInput(safeDur) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        onSeekMs(((change.position.x / wPx).coerceIn(0f, 1f) * safeDur).toLong())
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(tokens.palette.surface2)
                    .border(1.6.dp, tokens.palette.borderColor, CircleShape)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(frac.coerceAtLeast(0.015f))
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFCCFF00))
                    .border(1.6.dp, Color(0xFF111114), CircleShape)
            )
        }
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(formatAdaptiveTime(positionMs), color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            if (!centerQualityLabel.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(enabled = onClickQuality != null) { onClickQuality?.invoke() }
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Icon(Icons.Rounded.Headphones, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(12.dp))
                    Text(centerQualityLabel, color = tokens.palette.inkMuted, fontFamily = tokens.bodyFont, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Text(formatAdaptiveRemaining(positionMs, durationMs), color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * 6-Button Vertical Neo-Brutalist Control Rail matching your screenshot's exact ergonomics!
 */
@Composable
private fun BounzeVerticalRightControlRail(
    isFavorite: Boolean,
    isPlaying: Boolean,
    onOpenStageGrid: () -> Unit,
    onOpenMore: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current

    @Composable
    fun RailButton(
        bg: Color,
        borderColor: Color = tokens.palette.borderColor,
        onClick: () -> Unit,
        content: @Composable BoxScope.() -> Unit
    ) {
        Box(modifier = Modifier.size(46.dp).padding(end = 2.dp, bottom = 2.dp)) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 2.dp, y = 2.dp)
                    .clip(CircleShape)
                    .background(tokens.shadowColor)
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(bg)
                    .border(2.dp, borderColor, CircleShape)
                    .bouncyClick(onClick = onClick),
                content = content
            )
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        RailButton(bg = tokens.palette.surface, onClick = onOpenStageGrid) {
            Icon(Icons.Rounded.GridView, contentDescription = "Now Playing Layouts", tint = tokens.palette.ink, modifier = Modifier.size(19.dp))
        }
        RailButton(bg = tokens.palette.surface, onClick = onOpenMore) {
            Icon(Icons.Rounded.MoreHoriz, contentDescription = "More Options", tint = tokens.palette.ink, modifier = Modifier.size(20.dp))
        }
        RailButton(
            bg = if (isFavorite) Color(0xFFFF9DE2) else tokens.palette.surface,
            borderColor = if (isFavorite) Color(0xFF111114) else tokens.palette.borderColor,
            onClick = onToggleFavorite
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = "Favorite",
                tint = if (isFavorite) Color(0xFF111114) else tokens.palette.ink,
                modifier = Modifier.size(20.dp)
            )
        }
        RailButton(bg = tokens.palette.surface, onClick = onPrev) {
            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = tokens.palette.ink, modifier = Modifier.size(22.dp))
        }
        RailButton(bg = Color(0xFFCCFF00), borderColor = Color(0xFF111114), onClick = onTogglePlay) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = Color(0xFF111114),
                modifier = Modifier.size(24.dp)
            )
        }
        RailButton(bg = tokens.palette.surface, onClick = onNext) {
            Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = tokens.palette.ink, modifier = Modifier.size(22.dp))
        }
    }
}

/**
 * Clean 3-Icon Bottom Footer matching your screenshots:
 * Centered Quality Pill -> 3-Icon Row (Lyrics | Audio Output Device | Queue) -> Connected Device Name!
 */
@Composable
fun BounzeScreenshotExactBottomFooter(
    qualityLabel: String?,
    onClickQuality: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenAudioOutput: () -> Unit,
    onOpenQueue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val outDev = rememberActiveAudioOutputDevice()
    val outputIcon = when (outDev.routeKind) {
        "BLUETOOTH", "WIRED" -> Icons.Rounded.Headphones
        "USB" -> Icons.Rounded.Usb
        else -> Icons.Rounded.Cast
    }
    val deviceLabel = outDev.activeExternalName ?: outDev.phoneName

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 6.dp)
    ) {
        if (!qualityLabel.isNullOrBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onClickQuality)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Icon(Icons.Rounded.Headphones, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(13.dp))
                Text(qualityLabel, color = tokens.palette.inkMuted, fontFamily = tokens.bodyFont, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        Row(
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.palette.surface)
                    .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                    .bouncyClick(onClick = onOpenLyrics)
            ) {
                Icon(Icons.Rounded.Lyrics, contentDescription = "Lyrics", tint = tokens.palette.ink, modifier = Modifier.size(21.dp))
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.palette.surface)
                    .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                    .bouncyClick(onClick = onOpenAudioOutput)
            ) {
                Icon(outputIcon, contentDescription = "Audio Output", tint = tokens.palette.ink, modifier = Modifier.size(21.dp))
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.palette.surface)
                    .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                    .bouncyClick(onClick = onOpenQueue)
            ) {
                Icon(Icons.Rounded.QueueMusic, contentDescription = "Queue", tint = tokens.palette.ink, modifier = Modifier.size(21.dp))
            }
        }

        Text(
            text = deviceLabel,
            color = tokens.palette.inkMuted,
            fontFamily = tokens.bodyFont,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.clickable(onClick = onOpenAudioOutput)
        )
    }
}

/**
 * UNIVERSAL FULLSCREEN ADAPTIVE NOW PLAYING DECK SHELL FOR ALL 33 STAGE STYLES!
 * Routes every single stage style to its exact tailored fullscreen layout without removing a single variation:
 *  - CURVED_ARC -> Full-Bleed Curved Cover + Giant Live Synced Hero Lyrics + Right Vertical Control Rail
 *  - COVER / LP_PHOTO / EDITORIAL -> Full-Bleed Hero Art + Title/Heart/··· + Lyric + Scrubber + Big Transport + Volume
 *  - IPOD_CLASSIC -> Fullscreen Interactive iPod Classic + Clean 3-Icon Footer
 *  - ALL OTHER 29 STAGES (Vinyl, Cassette, CD, MiniDisc, Photocard, Polaroid, Retro Radio, Reel-to-Reel, Boombox,
 *    Drum Pad, CRT, DMG, VU Console, Walkman, Dual DJ, Neon Jukebox, Swiss/Bauhaus/Riso/Zine, Photobook, Coverflow,
 *    Y2K Desktop, 28 Visualizers, Retro D3, Dot-Matrix Scope, 40 Neo-Brutal Art Boards)
 *      -> Fullscreen Upper Stage + Asymmetric Track/Lyric Left + 6-Button Vertical Control Rail Right + Spec + Volume + 3-Icon Footer!
 */
@Composable
fun BounzeAdaptiveNowPlayingDeckShell(
    stageMode: String,
    activeSkin: NowPlayingSkin,
    track: TrackEntity,
    playback: PlaybackUiState,
    activeLyricLine: String,
    firstLyricFallback: String,
    activeLinePlan: TimedLyricLinePlan?,
    vocalSnap: LiveVocalSyncSnapshot,
    onCollapse: () -> Unit,
    onOpenStageGrid: () -> Unit,
    onOpenTrackMenu: () -> Unit,
    onOpenSignalPath: () -> Unit,
    onOpenAudioOutput: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSelectMode: (String) -> Unit,
    stageContent: @Composable () -> Unit
) {
    when {
        stageMode == "CURVED_ARC" -> {
            BounzeCurvedArcHeroLyricsLayout(
                track = track,
                playback = playback,
                activeLyricLine = activeLyricLine,
                firstLyricFallback = firstLyricFallback,
                activeLinePlan = activeLinePlan,
                vocalSnap = vocalSnap,
                onCollapse = onCollapse,
                onOpenStageGrid = onOpenStageGrid,
                onOpenTrackMenu = onOpenTrackMenu,
                onOpenSignalPath = onOpenSignalPath,
                onOpenAudioOutput = onOpenAudioOutput,
                onToggleFavorite = onToggleFavorite,
                onPrev = onPrev,
                onTogglePlay = onTogglePlay,
                onNext = onNext,
                onSeekMs = onSeekMs,
                onVolumeChange = onVolumeChange,
                onSelectMode = onSelectMode
            )
        }
        stageMode == "COVER" || stageMode == "LP_PHOTO" || (stageMode == "SKIN" && activeSkin == NowPlayingSkin.EDITORIAL) -> {
            BounzeFullscreenHeroCoverLayout(
                stageMode = stageMode,
                track = track,
                playback = playback,
                activeLyricLine = activeLyricLine,
                firstLyricFallback = firstLyricFallback,
                onCollapse = onCollapse,
                onOpenStageGrid = onOpenStageGrid,
                onOpenTrackMenu = onOpenTrackMenu,
                onOpenSignalPath = onOpenSignalPath,
                onOpenAudioOutput = onOpenAudioOutput,
                onToggleFavorite = onToggleFavorite,
                onPrev = onPrev,
                onTogglePlay = onTogglePlay,
                onNext = onNext,
                onSeekMs = onSeekMs,
                onVolumeChange = onVolumeChange,
                onSelectMode = onSelectMode,
                stageContent = stageContent
            )
        }
        stageMode == "SKIN" && activeSkin == NowPlayingSkin.IPOD_CLASSIC -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    stageContent()
                }
                BounzeScreenshotExactBottomFooter(
                    qualityLabel = null,
                    onClickQuality = onOpenSignalPath,
                    onOpenLyrics = { onSelectMode("LYRICS") },
                    onOpenAudioOutput = onOpenAudioOutput,
                    onOpenQueue = { onSelectMode("QUEUE") }
                )
            }
        }
        else -> {
            BounzeFullscreenVerticalRailLayout(
                stageMode = stageMode,
                activeSkinName = activeSkin.name,
                track = track,
                playback = playback,
                activeLyricLine = activeLyricLine,
                firstLyricFallback = firstLyricFallback,
                onCollapse = onCollapse,
                onOpenStageGrid = onOpenStageGrid,
                onOpenTrackMenu = onOpenTrackMenu,
                onOpenSignalPath = onOpenSignalPath,
                onOpenAudioOutput = onOpenAudioOutput,
                onToggleFavorite = onToggleFavorite,
                onPrev = onPrev,
                onTogglePlay = onTogglePlay,
                onNext = onNext,
                onSeekMs = onSeekMs,
                onVolumeChange = onVolumeChange,
                onSelectMode = onSelectMode,
                stageContent = stageContent
            )
        }
    }
}

// ==============================================================================
// LAYOUT 1: FULLSCREEN VERTICAL-RAIL LAYOUT (ALL 29 Hardware, Vinyl, Cassette, CD, MiniDisc, Cards, Visualizers!)
// ==============================================================================
@Composable
fun BounzeFullscreenVerticalRailLayout(
    stageMode: String,
    activeSkinName: String,
    track: TrackEntity,
    playback: PlaybackUiState,
    activeLyricLine: String,
    firstLyricFallback: String,
    onCollapse: () -> Unit,
    onOpenStageGrid: () -> Unit,
    onOpenTrackMenu: () -> Unit,
    onOpenSignalPath: () -> Unit,
    onOpenAudioOutput: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSelectMode: (String) -> Unit,
    stageContent: @Composable () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val (specSummary, qualityLbl) = remember(track.id, track.codec, track.sampleRateHz, track.bitDepth, track.bitrateKbps) {
        buildSpecAndQuality(track)
    }
    val lyricPreview = activeLyricLine.trim().ifBlank { firstLyricFallback }.ifBlank { "Tap for live lyrics" }
    val sourceSubtitle = track.album.takeIf { it.isNotBlank() && !it.equals(track.title, true) }
        ?: track.folderLabel.ifBlank { "Top songs" }
    val stageFriendly = remember(stageMode, activeSkinName) {
        resolveStageFriendlyLabel(stageMode, activeSkinName)
    }
    val isEdgeBleedStage = stageMode == "PICTURE_VINYL" ||
        (stageMode == "SKIN" && activeSkinName in setOf("CASSETTE_DECK", "CD_DISCMAN", "MINIDISC", "VINYL_TURNTABLE"))

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // FULLSCREEN UPPER STAGE HERO (takes ~54% of total screen height!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .then(if (isEdgeBleedStage) Modifier else Modifier.statusBarsPadding().padding(horizontal = 10.dp, vertical = 2.dp))
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                stageContent()
            }
            // Minimal subtle top drag handle + collapse trigger (never crowds the stage!)
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 6.dp)
                    .width(42.dp)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(tokens.palette.ink.copy(alpha = 0.35f))
                    .clickable(onClick = onCollapse)
            )
        }

        // LOWER ASYMMETRIC SECTION: Track Credits + Live Lyric + Scrubber LEFT | 6-Button Vertical Rail RIGHT
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = track.title,
                            color = tokens.palette.ink,
                            fontFamily = tokens.displayFont,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track.artist,
                            color = tokens.palette.inkMuted,
                            fontFamily = tokens.bodyFont,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Playing from $sourceSubtitle",
                            color = tokens.palette.inkMuted.copy(alpha = 0.85f),
                            fontFamily = tokens.bodyFont,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Single Clean Tappable Live Lyric Line `>`
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokens.palette.surface)
                            .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                            .bouncyClick { onSelectMode("LYRICS") }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = lyricPreview,
                            color = tokens.palette.ink,
                            fontFamily = tokens.bodyFont,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Open Lyrics", tint = tokens.palette.inkMuted, modifier = Modifier.size(16.dp))
                    }

                    BounzeCompactInlineScrubber(
                        positionMs = playback.positionMs,
                        durationMs = playback.durationMs,
                        onSeekMs = onSeekMs
                    )
                }

                BounzeVerticalRightControlRail(
                    isFavorite = track.isFavorite,
                    isPlaying = playback.isPlaying,
                    onOpenStageGrid = onOpenStageGrid,
                    onOpenMore = onOpenTrackMenu,
                    onToggleFavorite = onToggleFavorite,
                    onPrev = onPrev,
                    onTogglePlay = onTogglePlay,
                    onNext = onNext
                )
            }

            // Centered Crisp Audio Spec Line (tappable -> Opens Vertical Timeline Audio Pipeline!)
            Text(
                text = "$specSummary  ·  $stageFriendly",
                color = tokens.palette.inkMuted,
                fontFamily = tokens.bodyFont,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clickable(onClick = onOpenSignalPath)
            )

            BounzeNeoBrutalVolumeBar(
                volume = playback.volume,
                onVolumeChange = onVolumeChange
            )

            BounzeScreenshotExactBottomFooter(
                qualityLabel = qualityLbl,
                onClickQuality = onOpenSignalPath,
                onOpenLyrics = { onSelectMode("LYRICS") },
                onOpenAudioOutput = onOpenAudioOutput,
                onOpenQueue = { onSelectMode("QUEUE") }
            )
        }
    }
}

// ==============================================================================
// LAYOUT 2: FULLSCREEN HERO COVER LAYOUT (Default Cover Art / LP Photo / Editorial Poster)
// ==============================================================================
@Composable
fun BounzeFullscreenHeroCoverLayout(
    stageMode: String,
    track: TrackEntity,
    playback: PlaybackUiState,
    activeLyricLine: String,
    firstLyricFallback: String,
    onCollapse: () -> Unit,
    onOpenStageGrid: () -> Unit,
    onOpenTrackMenu: () -> Unit,
    onOpenSignalPath: () -> Unit,
    onOpenAudioOutput: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSelectMode: (String) -> Unit,
    stageContent: @Composable () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val (specSummary, qualityLbl) = remember(track.id, track.codec, track.sampleRateHz, track.bitDepth, track.bitrateKbps) {
        buildSpecAndQuality(track)
    }
    val lyricPreview = activeLyricLine.trim().ifBlank { firstLyricFallback }.ifBlank { "Tap for live lyrics" }
    val sourceSubtitle = track.album.takeIf { it.isNotBlank() && !it.equals(track.title, true) }
        ?: track.folderLabel.ifBlank { "Top songs" }

    val coverMotionUrl by produceState(initialValue = "", key1 = track.id, key2 = track.artist, key3 = track.album) {
        value = if (stageMode == "COVER") {
            runCatching {
                com.example.orng.online.BounzeRichMetadataAndArtEngine.fetchTrackAnimatedCoverUrl(
                    artistName = track.artist,
                    albumTitle = track.album,
                    trackTitle = track.title
                )
            }.getOrDefault("")
        } else ""
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Upper 48% Edge-to-Edge Full-Bleed Cover Art Hero!
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (stageMode == "COVER") {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(tokens.palette.surface2)
                ) {
                    if (!track.artUri.isNullOrBlank()) {
                        AsyncImage(
                            model = track.artUri,
                            contentDescription = track.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    if (coverMotionUrl.startsWith("http")) {
                        BounzeAnimatedCanvasPlayer(
                            hlsUrl = coverMotionUrl,
                            isPlaying = playback.isPlaying,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    // Crisp Neo-Brutalist bottom edge divider separating full-bleed art from opaque studio deck
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(2.4.dp)
                            .background(tokens.palette.borderColor)
                    )
                }
            } else {
                Box(modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 10.dp)) {
                    stageContent()
                }
            }

            // Clean Top Drag Handle + "Playing from..." label
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 6.dp)
                    .clickable(onClick = onCollapse)
            ) {
                Box(Modifier.width(42.dp).height(5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.85f)).border(1.dp, Color(0xFF111114), CircleShape))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xD811131A))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text("Playing from $sourceSubtitle", color = Color.White, fontFamily = tokens.bodyFont, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }

        // Lower Spacious Controls matching 1000018327.jpg in crisp BOUNZE! Neo-Brutalism
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Text(
                text = specSummary,
                color = tokens.palette.inkMuted,
                fontFamily = tokens.bodyFont,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clickable(onClick = onOpenSignalPath)
            )

            // Title & Artist Left | Heart + More Circles Right
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(track.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 23.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track.artist, color = tokens.palette.inkMuted, fontFamily = tokens.bodyFont, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (track.isFavorite) Color(0xFFFF9DE2) else tokens.palette.surface)
                        .border(2.dp, tokens.palette.borderColor, CircleShape)
                        .bouncyClick(onClick = onToggleFavorite)
                ) {
                    Icon(
                        imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (track.isFavorite) Color(0xFF111114) else tokens.palette.ink,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(tokens.palette.surface)
                        .border(2.dp, tokens.palette.borderColor, CircleShape)
                        .bouncyClick(onClick = onOpenTrackMenu)
                ) {
                    Icon(Icons.Rounded.MoreHoriz, contentDescription = "More Options", tint = tokens.palette.ink, modifier = Modifier.size(21.dp))
                }
            }

            // Live Lyric Preview Row `>`
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectMode("LYRICS") }
                    .padding(vertical = 2.dp)
            ) {
                Text(
                    text = lyricPreview,
                    color = tokens.palette.ink,
                    fontFamily = tokens.bodyFont,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Rounded.ChevronRight, contentDescription = "Open Lyrics", tint = tokens.palette.inkMuted, modifier = Modifier.size(18.dp))
            }

            // Full-Width Scrubber with centered Quality badge right between timestamps!
            BounzeCompactInlineScrubber(
                positionMs = playback.positionMs,
                durationMs = playback.durationMs,
                centerQualityLabel = qualityLbl,
                onClickQuality = onOpenSignalPath,
                onSeekMs = onSeekMs
            )

            // Large Bold 3-Button Transport (Prev | Play/Pause | Next)
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(tokens.palette.surface)
                        .border(2.dp, tokens.palette.borderColor, CircleShape)
                        .bouncyClick(onClick = onPrev)
                ) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = tokens.palette.ink, modifier = Modifier.size(30.dp))
                }
                Box(modifier = Modifier.size(72.dp).padding(end = 3.dp, bottom = 3.dp)) {
                    Box(Modifier.matchParentSize().offset(x = 3.dp, y = 3.dp).clip(CircleShape).background(tokens.shadowColor))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(Color(0xFFCCFF00))
                            .border(2.4.dp, Color(0xFF111114), CircleShape)
                            .bouncyClick(onClick = onTogglePlay)
                    ) {
                        Icon(
                            imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playback.isPlaying) "Pause" else "Play",
                            tint = Color(0xFF111114),
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(tokens.palette.surface)
                        .border(2.dp, tokens.palette.borderColor, CircleShape)
                        .bouncyClick(onClick = onNext)
                ) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = tokens.palette.ink, modifier = Modifier.size(30.dp))
                }
            }

            BounzeNeoBrutalVolumeBar(
                volume = playback.volume,
                onVolumeChange = onVolumeChange
            )

            BounzeScreenshotExactBottomFooter(
                qualityLabel = null,
                onClickQuality = onOpenSignalPath,
                onOpenLyrics = { onSelectMode("LYRICS") },
                onOpenAudioOutput = onOpenAudioOutput,
                onOpenQueue = { onSelectMode("QUEUE") }
            )
        }
    }
}

// ==============================================================================
// LAYOUT 3: FULLSCREEN CURVED ARC + GIANT HERO LYRICS + RIGHT VERTICAL RAIL (CURVED_ARC)
// ==============================================================================
@Composable
fun BounzeCurvedArcHeroLyricsLayout(
    track: TrackEntity,
    playback: PlaybackUiState,
    activeLyricLine: String,
    firstLyricFallback: String,
    activeLinePlan: TimedLyricLinePlan?,
    vocalSnap: LiveVocalSyncSnapshot,
    onCollapse: () -> Unit,
    onOpenStageGrid: () -> Unit,
    onOpenTrackMenu: () -> Unit,
    onOpenSignalPath: () -> Unit,
    onOpenAudioOutput: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSelectMode: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val safeDur = playback.durationMs.coerceAtLeast(1L)
    val progFrac = (playback.positionMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)
    val (specSummary, qualityLbl) = remember(track.id, track.codec, track.sampleRateHz, track.bitDepth, track.bitrateKbps) {
        buildSpecAndQuality(track)
    }
    val heroLyricText = activeLyricLine.trim().ifBlank { firstLyricFallback }.ifBlank { "Instrumental" }
    val sourceSubtitle = track.album.takeIf { it.isNotBlank() && !it.equals(track.title, true) }
        ?: track.folderLabel.ifBlank { "Top songs" }

    val arcMotionUrl by produceState(initialValue = "", key1 = track.id, key2 = track.artist, key3 = track.album) {
        value = runCatching {
            com.example.orng.online.BounzeRichMetadataAndArtEngine.fetchTrackAnimatedCoverUrl(
                artistName = track.artist,
                albumTitle = track.album,
                trackTitle = track.title
            )
        }.getOrDefault("")
    }

    val arcClipShape = remember {
        GenericShape { size, _ ->
            val w = size.width
            val h = size.height
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(w, h * 0.78f)
            quadraticTo(w * 0.54f, h * 1.02f, 0f, h * 0.94f)
            close()
        }
    }

    var arcWidthPx by remember { mutableFloatStateOf(1f) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Upper 44% Edge-to-Edge Curved Arc Artwork + Interactive Curved Progress Bar + Curved Timestamps
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.45f)
                .onSizeChanged { arcWidthPx = it.width.coerceAtLeast(1).toFloat() }
                .pointerInput(safeDur) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        onSeekMs(((change.position.x / arcWidthPx).coerceIn(0f, 1f) * safeDur).toLong())
                    }
                }
        ) {
            Box(modifier = Modifier.fillMaxSize().clip(arcClipShape).background(tokens.palette.surface2)) {
                if (!track.artUri.isNullOrBlank()) {
                    AsyncImage(model = track.artUri, contentDescription = track.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
                if (arcMotionUrl.startsWith("http")) {
                    BounzeAnimatedCanvasPlayer(hlsUrl = arcMotionUrl, isPlaying = playback.isPlaying, modifier = Modifier.fillMaxSize())
                }
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val p0 = Offset(0f, h * 0.94f)
                val p1 = Offset(w * 0.54f, h * 1.02f)
                val p2 = Offset(w, h * 0.78f)

                val fullCurve = Path().apply { moveTo(p0.x, p0.y); quadraticTo(p1.x, p1.y, p2.x, p2.y) }
                drawPath(fullCurve, Color(0xFF111114), style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round))
                drawPath(fullCurve, tokens.palette.surface2, style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round))

                val steps = 42
                val maxStep = (steps * progFrac).toInt().coerceAtLeast(1)
                val progPath = Path()
                for (i in 0..maxStep) {
                    val t = (i.toFloat() / steps.toFloat()).coerceAtMost(progFrac)
                    val inv = 1f - t
                    val x = inv * inv * p0.x + 2f * inv * t * p1.x + t * t * p2.x
                    val y = inv * inv * p0.y + 2f * inv * t * p1.y + t * t * p2.y
                    if (i == 0) progPath.moveTo(x, y) else progPath.lineTo(x, y)
                }
                drawPath(progPath, Color(0xFFCCFF00), style = Stroke(width = 4.2.dp.toPx(), cap = StrokeCap.Round))
            }

            // Minimal top drag handle
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 6.dp)
                    .width(42.dp)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.85f))
                    .clickable(onClick = onCollapse)
            )

            // Curved timestamps matching 1000018329.jpg
            Text(
                text = formatAdaptiveTime(playback.positionMs),
                color = tokens.palette.inkMuted,
                fontFamily = tokens.monoFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 10.dp, bottom = 2.dp)
            )
            Text(
                text = formatAdaptiveTime(playback.durationMs),
                color = tokens.palette.inkMuted,
                fontFamily = tokens.monoFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = 36.dp)
            )
        }

        // Lower 55%: GIANT HERO LYRICS + Track Credits LEFT | 6-Button Vertical Rail RIGHT + Spec + Volume + Footer
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.55f)
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.weight(1f).fillMaxHeight().padding(top = 6.dp, bottom = 4.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clickable { onSelectMode("LYRICS") }
                    ) {
                        AnimatedContent(
                            targetState = heroLyricText,
                            transitionSpec = {
                                (fadeIn(tween(260)) + slideInVertically(tween(280)) { it / 3 })
                                    .togetherWith(fadeOut(tween(190)) + slideOutVertically(tween(210)) { -it / 3 })
                            },
                            label = "curved_arc_hero_lyric_glide"
                        ) { animatedText ->
                            if (activeLinePlan != null && animatedText == heroLyricText) {
                                VoiceSyncedSyllableLine(
                                    plan = activeLinePlan,
                                    fallbackText = animatedText,
                                    snapshot = vocalSnap,
                                    granularity = VoiceSyncGranularity.SYLLABLE,
                                    isActiveLine = true,
                                    isPassedLine = false,
                                    fontSize = 28.sp,
                                    activeColor = if (tokens.palette.isDark) Color(0xFFCCFF00) else tokens.palette.ink,
                                    sungColor = tokens.palette.ink,
                                    upcomingColor = tokens.palette.inkMuted.copy(alpha = 0.46f),
                                    activePillBg = Color.Transparent,
                                    activePillInk = if (tokens.palette.isDark) Color(0xFFCCFF00) else tokens.palette.ink
                                )
                            } else {
                                Text(
                                    text = animatedText,
                                    color = tokens.palette.ink,
                                    fontFamily = tokens.displayFont,
                                    fontSize = 28.sp,
                                    lineHeight = 34.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(track.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 22.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(track.artist, color = tokens.palette.inkMuted, fontFamily = tokens.bodyFont, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Playing from $sourceSubtitle", color = tokens.palette.inkMuted.copy(alpha = 0.85f), fontFamily = tokens.bodyFont, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                BounzeVerticalRightControlRail(
                    isFavorite = track.isFavorite,
                    isPlaying = playback.isPlaying,
                    onOpenStageGrid = onOpenStageGrid,
                    onOpenMore = onOpenTrackMenu,
                    onToggleFavorite = onToggleFavorite,
                    onPrev = onPrev,
                    onTogglePlay = onTogglePlay,
                    onNext = onNext
                )
            }

            Text(
                text = specSummary,
                color = tokens.palette.inkMuted,
                fontFamily = tokens.bodyFont,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 6.dp)
                    .clickable(onClick = onOpenSignalPath)
            )
            Spacer(Modifier.height(4.dp))
            BounzeNeoBrutalVolumeBar(volume = playback.volume, onVolumeChange = onVolumeChange)
            Spacer(Modifier.height(4.dp))
            BounzeScreenshotExactBottomFooter(
                qualityLabel = qualityLbl,
                onClickQuality = onOpenSignalPath,
                onOpenLyrics = { onSelectMode("LYRICS") },
                onOpenAudioOutput = onOpenAudioOutput,
                onOpenQueue = { onSelectMode("QUEUE") }
            )
        }
    }
}

// ==============================================================================
// QUEUE MODE ENHANCEMENTS (Preserved & Polished!)
// ==============================================================================
@Composable
fun BounzeQueueMiniNowPlayingHeader(
    track: TrackEntity?,
    onBackToDeck: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenTrackMenu: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    if (track == null) return
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.palette.surface)
            .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onBackToDeck)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        GenerativeAlbumCover(track = track, size = 44.dp, cornerRadius = 9.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(track.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 14.5.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist, color = tokens.palette.inkMuted, fontFamily = tokens.bodyFont, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (track.isFavorite) Color(0xFFFF9DE2) else tokens.palette.surface2)
                .border(1.6.dp, tokens.palette.borderColor, CircleShape)
                .bouncyClick(onClick = onToggleFavorite)
        ) {
            Icon(
                imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = "Favorite",
                tint = if (track.isFavorite) Color(0xFF111114) else tokens.palette.ink,
                modifier = Modifier.size(17.dp)
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(tokens.palette.surface2)
                .border(1.6.dp, tokens.palette.borderColor, CircleShape)
                .bouncyClick(onClick = onOpenTrackMenu)
        ) {
            Icon(Icons.Rounded.MoreHoriz, contentDescription = "Options", tint = tokens.palette.ink, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun BounzeQueuePersistentTransportDeck(
    playback: PlaybackUiState,
    activeLyricLine: String,
    isShuffleOn: Boolean,
    repeatMode: RepeatModeState,
    onOpenLyrics: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onCycleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onBackToDeck: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val outputLabel = rememberAudioOutputDeviceLabel()

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(tokens.palette.surface)
            .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        if (activeLyricLine.isNotBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenLyrics)
            ) {
                Text(activeLyricLine, color = tokens.palette.ink, fontFamily = tokens.bodyFont, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Icon(Icons.Rounded.ChevronRight, contentDescription = "Open Lyrics", tint = tokens.palette.inkMuted, modifier = Modifier.size(16.dp))
            }
        }

        BounzeCompactInlineScrubber(positionMs = playback.positionMs, durationMs = playback.durationMs, onSeekMs = onSeekMs)

        Row(horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(44.dp).clip(CircleShape).background(tokens.palette.surface2).border(1.8.dp, tokens.palette.borderColor, CircleShape).bouncyClick(onClick = onPrev)) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = tokens.palette.ink, modifier = Modifier.size(24.dp))
            }
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(56.dp).clip(CircleShape).background(Color(0xFFCCFF00)).border(2.2.dp, Color(0xFF111114), CircleShape).bouncyClick(onClick = onTogglePlay)) {
                Icon(if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Play/Pause", tint = Color(0xFF111114), modifier = Modifier.size(30.dp))
            }
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(44.dp).clip(CircleShape).background(tokens.palette.surface2).border(1.8.dp, tokens.palette.borderColor, CircleShape).bouncyClick(onClick = onNext)) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = tokens.palette.ink, modifier = Modifier.size(24.dp))
            }
        }

        BounzeNeoBrutalVolumeBar(volume = playback.volume, onVolumeChange = onVolumeChange)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(tokens.palette.surface2).border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp)).bouncyClick(onClick = onOpenLyrics)) {
                Icon(Icons.Rounded.Lyrics, contentDescription = "Lyrics", tint = tokens.palette.ink, modifier = Modifier.size(18.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f).clip(RoundedCornerShape(11.dp)).background(tokens.palette.surface2).border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(11.dp)).padding(3.dp)) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).height(32.dp).clip(RoundedCornerShape(8.dp)).background(if (isShuffleOn) Color(0xFFCCFF00) else Color.Transparent).bouncyClick(onClick = onCycleShuffle)) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", tint = if (isShuffleOn) Color(0xFF111114) else tokens.palette.ink, modifier = Modifier.size(17.dp))
                }
                val repActive = repeatMode != RepeatModeState.OFF
                Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).height(32.dp).clip(RoundedCornerShape(8.dp)).background(if (repActive) Color(0xFF7CD4FF) else Color.Transparent).bouncyClick(onClick = onCycleRepeat)) {
                    Icon(if (repeatMode == RepeatModeState.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, contentDescription = "Repeat", tint = if (repActive) Color(0xFF111114) else tokens.palette.ink, modifier = Modifier.size(17.dp))
                }
                Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).height(32.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFFFFE66D)).bouncyClick(onClick = onBackToDeck)) {
                    Icon(Icons.Rounded.AllInclusive, contentDescription = "AutoPlay", tint = Color(0xFF111114), modifier = Modifier.size(17.dp))
                }
            }
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFFCCFF00)).border(1.6.dp, Color(0xFF111114), RoundedCornerShape(10.dp)).bouncyClick(onClick = onBackToDeck)) {
                Icon(Icons.Rounded.Album, contentDescription = "Stage", tint = Color(0xFF111114), modifier = Modifier.size(18.dp))
            }
        }

        Text(outputLabel, color = tokens.palette.inkMuted, fontFamily = tokens.bodyFont, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}
