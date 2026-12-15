package com.example.orng.ui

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
import androidx.compose.material.icons.rounded.Info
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
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val devices = am?.getDevices(AudioManager.GET_DEVICES_OUTPUTS).orEmpty()
            val bt = devices.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    (Build.VERSION.SDK_INT >= 31 && it.type == AudioDeviceInfo.TYPE_BLE_HEADSET)
            }
            val usb = devices.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_USB_HEADSET || it.type == AudioDeviceInfo.TYPE_USB_DEVICE
            }
            val wired = devices.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES || it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET
            }
            when {
                bt != null -> bt.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Bluetooth Audio"
                usb != null -> usb.productName?.toString()?.takeIf { it.isNotBlank() } ?: "USB Hi-Res DAC"
                wired != null -> "Wired Headphones"
                else -> "${Build.MODEL.take(18)} · Speaker"
            }
        }.getOrDefault("This Phone")
    }
}

private fun buildCompactAudioSpec(track: TrackEntity): Pair<String, String?> {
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
    val badge = when {
        isAtmos -> "Dolby Atmos"
        isHiRes -> "Hi-Res Lossless"
        isLossless -> "Lossless"
        else -> null
    }
    return summary to badge
}

/**
 * Tactile Pure Neo-Brutalist Volume Slider (Zero Material blur, crisp offset bar + high-contrast thumb).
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
                    detectTapGestures { offset ->
                        onVolumeChange((offset.x / barWidthPx).coerceIn(0f, 1f))
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        onVolumeChange((change.position.x / barWidthPx).coerceIn(0f, 1f))
                    }
                }
        ) {
            // Solid Neo-Brutalist Track
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(tokens.palette.surface2)
                    .border(1.6.dp, tokens.palette.borderColor, CircleShape)
            )
            // Electric Lime Fill Bar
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

/**
 * Compact Neo-Brutalist Inline Progress Scrubber (used on asymmetric Vertical-Rail stages & Queue Deck).
 */
@Composable
fun BounzeCompactInlineScrubber(
    positionMs: Long,
    durationMs: Long,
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
                    detectTapGestures { off ->
                        onSeekMs(((off.x / wPx).coerceIn(0f, 1f) * safeDur).toLong())
                    }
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
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = formatAdaptiveTime(positionMs),
                color = tokens.palette.inkMuted,
                fontFamily = tokens.monoFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = formatAdaptiveRemaining(positionMs, durationMs),
                color = tokens.palette.inkMuted,
                fontFamily = tokens.monoFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * 6-Button Vertical Neo-Brutalist Control Rail (Signature UX for Oversized Vinyl & Curved Arc layouts!).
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
        iconTint: Color,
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
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        RailButton(bg = tokens.palette.surface, iconTint = tokens.palette.ink, onClick = onOpenStageGrid) {
            Icon(Icons.Rounded.GridView, contentDescription = "Switch Stage Layout", tint = tokens.palette.ink, modifier = Modifier.size(19.dp))
        }
        RailButton(bg = tokens.palette.surface, iconTint = tokens.palette.ink, onClick = onOpenMore) {
            Icon(Icons.Rounded.MoreHoriz, contentDescription = "More Options", tint = tokens.palette.ink, modifier = Modifier.size(20.dp))
        }
        RailButton(
            bg = if (isFavorite) Color(0xFFFF9DE2) else tokens.palette.surface,
            iconTint = if (isFavorite) Color(0xFF111114) else tokens.palette.ink,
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
        RailButton(bg = tokens.palette.surface, iconTint = tokens.palette.ink, onClick = onPrev) {
            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = tokens.palette.ink, modifier = Modifier.size(22.dp))
        }
        RailButton(
            bg = Color(0xFFCCFF00),
            iconTint = Color(0xFF111114),
            borderColor = Color(0xFF111114),
            onClick = onTogglePlay
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = Color(0xFF111114),
                modifier = Modifier.size(24.dp)
            )
        }
        RailButton(bg = tokens.palette.surface, iconTint = tokens.palette.ink, onClick = onNext) {
            Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = tokens.palette.ink, modifier = Modifier.size(22.dp))
        }
    }
}

/**
 * Clean Pure Neo-Brutalist Bottom Utility Dock + Live Output Device Name (Lyrics | Cast/Output | EQ | Queue).
 */
@Composable
fun BounzeAdaptiveBottomUtilityFooter(
    activeMode: String,
    outputDeviceLabel: String,
    onSelectMode: (String) -> Unit,
    onOpenCastOutput: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 6.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            val btns = listOf(
                Triple("LYRICS", Icons.Rounded.Lyrics, "Lyrics"),
                Triple("CAST", Icons.Rounded.Cast, "Output"),
                Triple("EQ", Icons.Rounded.Tune, "Audio FX"),
                Triple("QUEUE", Icons.Rounded.QueueMusic, "Queue")
            )
            btns.forEach { (key, icon, cd) ->
                val selected = activeMode == key
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) Color(0xFFCCFF00) else tokens.palette.surface)
                        .border(if (selected) 2.dp else 1.6.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                        .bouncyClick {
                            if (key == "CAST") onOpenCastOutput() else onSelectMode(key)
                        }
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = cd,
                        tint = if (selected) Color(0xFF111114) else tokens.palette.ink,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        Text(
            text = outputDeviceLabel,
            color = tokens.palette.inkMuted,
            fontFamily = tokens.monoFont,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.clickable(onClick = onOpenCastOutput)
        )
    }
}

// ==============================================================================
// LAYOUT A: OVERSIZED VINYL + RIGHT VERTICAL CONTROL RAIL (PICTURE_VINYL / VINYL_TURNTABLE)
// ==============================================================================
@Composable
fun BounzeVinylRailNowPlayingLayout(
    track: TrackEntity,
    playback: PlaybackUiState,
    telemetry: AudioTelemetry,
    activeLyricLine: String,
    firstLyricFallback: String,
    onCollapse: () -> Unit,
    onOpenStageGrid: () -> Unit,
    onOpenTrackMenu: () -> Unit,
    onOpenSignalPath: () -> Unit,
    onOpenCastOutput: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSelectMode: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val outputLabel = rememberAudioOutputDeviceLabel()
    val progFrac = if (playback.durationMs > 0L) {
        (playback.positionMs.toFloat() / playback.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val (specSummary, specBadge) = remember(track.id, track.codec, track.sampleRateHz, track.bitDepth, track.bitrateKbps) {
        buildCompactAudioSpec(track)
    }
    val lyricPreview = activeLyricLine.trim().ifBlank { firstLyricFallback }.ifBlank { "Tap for live lyrics" }
    val sourceSubtitle = track.album.takeIf { it.isNotBlank() && !it.equals(track.title, true) }
        ?: track.folderLabel.ifBlank { "Your Queue" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Minimal Floating Top Bar (Collapse left, Stage Pill center)
        Box(modifier = Modifier.fillMaxWidth().padding(top = 4.dp).height(38.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tokens.palette.surface)
                    .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                    .bouncyClick(onClick = onCollapse)
            ) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Collapse", tint = tokens.palette.ink, modifier = Modifier.size(20.dp))
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(CircleShape)
                    .background(tokens.palette.surface)
                    .border(1.8.dp, tokens.palette.borderColor, CircleShape)
                    .bouncyClick(onClick = onOpenStageGrid)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("Picture Disc LP", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 11.5.sp, fontWeight = FontWeight.Black)
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(14.dp))
            }
        }

        // Upper Oversized 1:1 Vinyl Stage (takes generous vertical hero share!)
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            BounzeOversizedVinylDeckStage(
                track = track,
                telemetry = telemetry,
                isPlaying = playback.isPlaying,
                progressFraction = progFrac,
                onTapOpenLyrics = { onSelectMode("LYRICS") },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Lower-Middle Asymmetric Split: Track Meta + Live Lyric + Scrubber LEFT | 6-Button Vertical Rail RIGHT
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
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
                        fontFamily = tokens.monoFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Single Tappable Live Lyric Line
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(tokens.palette.surface)
                        .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(11.dp))
                        .bouncyClick { onSelectMode("LYRICS") }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = if (tokens.palette.isDark) Color(0xFFCCFF00) else tokens.palette.ink, modifier = Modifier.size(14.dp))
                    Text(
                        text = lyricPreview,
                        color = tokens.palette.ink,
                        fontFamily = tokens.bodyFont,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(16.dp))
                }

                BounzeCompactInlineScrubber(
                    positionMs = playback.positionMs,
                    durationMs = playback.durationMs,
                    onSeekMs = onSeekMs
                )

                // Compact Audio Quality Spec Chip
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.clickable(onClick = onOpenSignalPath)
                ) {
                    if (specBadge != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (specBadge.contains("Atmos")) Color(0xFF7CD4FF) else Color(0xFFCCFF00))
                                .border(1.2.dp, Color(0xFF111114), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(specBadge, color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                        }
                    }
                    Text(
                        text = specSummary,
                        color = tokens.palette.inkMuted,
                        fontFamily = tokens.bodyFont,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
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

        BounzeNeoBrutalVolumeBar(
            volume = playback.volume,
            onVolumeChange = onVolumeChange
        )

        BounzeAdaptiveBottomUtilityFooter(
            activeMode = "DECK",
            outputDeviceLabel = outputLabel,
            onSelectMode = onSelectMode,
            onOpenCastOutput = onOpenCastOutput
        )
    }
}

// ==============================================================================
// LAYOUT B: CURVED ARC ARTWORK + GIANT HERO LYRICS + RIGHT VERTICAL CONTROL RAIL (CURVED_ARC)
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
    onOpenCastOutput: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSelectMode: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val outputLabel = rememberAudioOutputDeviceLabel()
    val safeDur = playback.durationMs.coerceAtLeast(1L)
    val progFrac = (playback.positionMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)
    val (specSummary, specBadge) = remember(track.id, track.codec, track.sampleRateHz, track.bitDepth, track.bitrateKbps) {
        buildCompactAudioSpec(track)
    }
    val heroLyricText = activeLyricLine.trim().ifBlank { firstLyricFallback }.ifBlank { "Instrumental" }
    val sourceSubtitle = track.album.takeIf { it.isNotBlank() && !it.equals(track.title, true) }
        ?: track.folderLabel.ifBlank { "Your Queue" }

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
            lineTo(w, h * 0.80f)
            quadraticTo(w * 0.56f, h * 1.02f, 0f, h * 0.96f)
            close()
        }
    }

    var arcWidthPx by remember { mutableFloatStateOf(1f) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Upper 42% Edge-to-Edge Curved Arc Artwork + Interactive Curved Lime Progress Bar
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
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(arcClipShape)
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
                if (arcMotionUrl.startsWith("http")) {
                    BounzeAnimatedCanvasPlayer(
                        hlsUrl = arcMotionUrl,
                        isPlaying = playback.isPlaying,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Bold Neo-Brutalist Curved Border & Live Progress Arc hugging the bottom curve!
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val p0 = Offset(0f, h * 0.96f)
                val p1 = Offset(w * 0.56f, h * 1.02f)
                val p2 = Offset(w, h * 0.80f)

                val fullCurve = Path().apply {
                    moveTo(p0.x, p0.y)
                    quadraticTo(p1.x, p1.y, p2.x, p2.y)
                }
                drawPath(fullCurve, Color(0xFF111114), style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round))
                drawPath(fullCurve, tokens.palette.surface2, style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round))

                // Sample partial quadratic Bezier curve from 0..progFrac for exact curved progress fill!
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

            // Top Collapse & Stage Pill Floating cleanly over upper safe area
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(tokens.palette.surface)
                        .border(2.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                        .bouncyClick(onClick = onCollapse)
                ) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Collapse", tint = tokens.palette.ink, modifier = Modifier.size(20.dp))
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(tokens.palette.surface)
                        .border(2.dp, Color(0xFF111114), CircleShape)
                        .bouncyClick(onClick = onOpenStageGrid)
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    Text("Curved Arc", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 11.sp, fontWeight = FontWeight.Black)
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(14.dp))
                }
            }
        }

        // Lower 55%: GIANT HERO SYNCED LYRICS + Track Meta LEFT | 6-Button Vertical Control Rail RIGHT
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.55f)
                .padding(horizontal = 16.dp, vertical = 8.dp)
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
                    // Giant Hero Synced Lyric Spotlight (tap to enter Full Lyrics Studio!)
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clickable { onSelectMode("LYRICS") }
                    ) {
                        if (activeLinePlan != null) {
                            VoiceSyncedSyllableLine(
                                plan = activeLinePlan,
                                fallbackText = heroLyricText,
                                snapshot = vocalSnap,
                                granularity = VoiceSyncGranularity.SYLLABLE,
                                isActiveLine = true,
                                isPassedLine = false,
                                fontSize = 26.sp,
                                activeColor = if (tokens.palette.isDark) Color(0xFFCCFF00) else tokens.palette.ink,
                                sungColor = tokens.palette.ink,
                                upcomingColor = tokens.palette.inkMuted.copy(alpha = 0.45f),
                                activePillBg = if (tokens.palette.isDark) Color.Transparent else Color(0xFFCCFF00),
                                activePillInk = if (tokens.palette.isDark) Color(0xFFCCFF00) else Color(0xFF111114)
                            )
                        } else {
                            Text(
                                text = heroLyricText,
                                color = tokens.palette.ink,
                                fontFamily = tokens.displayFont,
                                fontSize = 26.sp,
                                lineHeight = 32.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Track Credits anchored cleanly below Hero Lyrics
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = track.title,
                            color = tokens.palette.ink,
                            fontFamily = tokens.displayFont,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track.artist,
                            color = tokens.palette.inkMuted,
                            fontFamily = tokens.bodyFont,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.clickable(onClick = onOpenSignalPath)
                        ) {
                            Text(
                                text = "${formatAdaptiveTime(playback.positionMs)} / ${formatAdaptiveTime(playback.durationMs)} · $sourceSubtitle",
                                color = tokens.palette.inkMuted,
                                fontFamily = tokens.monoFont,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (specBadge != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(if (specBadge.contains("Atmos")) Color(0xFF7CD4FF) else Color(0xFFCCFF00))
                                        .border(1.dp, Color(0xFF111114), RoundedCornerShape(5.dp))
                                        .padding(horizontal = 5.dp, vertical = 1.5.dp)
                                ) {
                                    Text(specBadge, color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 8.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }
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

            Spacer(Modifier.height(8.dp))
            BounzeNeoBrutalVolumeBar(
                volume = playback.volume,
                onVolumeChange = onVolumeChange
            )
            Spacer(Modifier.height(6.dp))
            BounzeAdaptiveBottomUtilityFooter(
                activeMode = "DECK",
                outputDeviceLabel = outputLabel,
                onSelectMode = onSelectMode,
                onOpenCastOutput = onOpenCastOutput
            )
        }
    }
}

// ==============================================================================
// QUEUE MODE ENHANCEMENTS: Mini Now-Playing Header + Persistent Bottom Transport & Shuffle/Repeat Bar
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
                Text(
                    text = activeLyricLine,
                    color = tokens.palette.ink,
                    fontFamily = tokens.bodyFont,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Rounded.ChevronRight, contentDescription = "Open Lyrics", tint = tokens.palette.inkMuted, modifier = Modifier.size(16.dp))
            }
        }

        BounzeCompactInlineScrubber(
            positionMs = playback.positionMs,
            durationMs = playback.durationMs,
            onSeekMs = onSeekMs
        )

        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(tokens.palette.surface2)
                    .border(1.8.dp, tokens.palette.borderColor, CircleShape)
                    .bouncyClick(onClick = onPrev)
            ) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = tokens.palette.ink, modifier = Modifier.size(24.dp))
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFCCFF00))
                    .border(2.2.dp, Color(0xFF111114), CircleShape)
                    .bouncyClick(onClick = onTogglePlay)
            ) {
                Icon(
                    imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (playback.isPlaying) "Pause" else "Play",
                    tint = Color(0xFF111114),
                    modifier = Modifier.size(30.dp)
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(tokens.palette.surface2)
                    .border(1.8.dp, tokens.palette.borderColor, CircleShape)
                    .bouncyClick(onClick = onNext)
            ) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = tokens.palette.ink, modifier = Modifier.size(24.dp))
            }
        }

        BounzeNeoBrutalVolumeBar(
            volume = playback.volume,
            onVolumeChange = onVolumeChange
        )

        // Signature Segmented Queue Action Strip: Lyrics | [Shuffle | Repeat | AutoPlay] | Back to Stage
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tokens.palette.surface2)
                    .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                    .bouncyClick(onClick = onOpenLyrics)
            ) {
                Icon(Icons.Rounded.Lyrics, contentDescription = "Lyrics", tint = tokens.palette.ink, modifier = Modifier.size(18.dp))
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(11.dp))
                    .background(tokens.palette.surface2)
                    .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(11.dp))
                    .padding(3.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isShuffleOn) Color(0xFFCCFF00) else Color.Transparent)
                        .bouncyClick(onClick = onCycleShuffle)
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", tint = if (isShuffleOn) Color(0xFF111114) else tokens.palette.ink, modifier = Modifier.size(17.dp))
                }
                val repActive = repeatMode != RepeatModeState.OFF
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (repActive) Color(0xFF7CD4FF) else Color.Transparent)
                        .bouncyClick(onClick = onCycleRepeat)
                ) {
                    Icon(
                        if (repeatMode == RepeatModeState.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repeat",
                        tint = if (repActive) Color(0xFF111114) else tokens.palette.ink,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFFFE66D))
                        .bouncyClick(onClick = onBackToDeck)
                ) {
                    Icon(Icons.Rounded.AllInclusive, contentDescription = "AutoPlay Vibe Active", tint = Color(0xFF111114), modifier = Modifier.size(17.dp))
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFCCFF00))
                    .border(1.6.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                    .bouncyClick(onClick = onBackToDeck)
            ) {
                Icon(Icons.Rounded.Album, contentDescription = "Back to Stage", tint = Color(0xFF111114), modifier = Modifier.size(18.dp))
            }
        }

        Text(
            text = outputLabel,
            color = tokens.palette.inkMuted,
            fontFamily = tokens.monoFont,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}
