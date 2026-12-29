package com.example.orng.syncfusion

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.data.TrackEntity
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.min

/**
 * Predictive Smart Track Buffering Planner & Seek-Glide Physics for BOUNZE!:
 * Plans contiguous byte ranges ahead of the playhead and dynamically scales chunk sizes
 * for hi-res FLAC / lossless streams vs low-latency mobile networks.
 */
object BounzeSmartTrackBufferEngine {

    enum class BufferTier(val initialChunkBytes: Int, val maxChunkBytes: Int, val aheadBudgetBytes: Long) {
        BALANCED(256 * 1024, 1024 * 1024, 8L * 1024 * 1024),
        LOSSLESS_HI_RES(512 * 1024, 2 * 1024 * 1024, 24L * 1024 * 1024),
        DATA_SAVER(128 * 1024, 512 * 1024, 4L * 1024 * 1024)
    }

    data class BufferWindowPlan(
        val startByte: Long,
        val endByteExclusive: Long,
        val chunkBytes: Int,
        val shouldPrefetchNextTrack: Boolean
    )

    private val _activeTier = MutableStateFlow(BufferTier.LOSSLESS_HI_RES)
    val activeTier: StateFlow<BufferTier> = _activeTier.asStateFlow()

    fun setTier(tier: BufferTier) {
        _activeTier.value = tier
    }

    fun planWindow(
        currentByteOffset: Long,
        totalBytes: Long,
        currentPositionMs: Long,
        durationMs: Long,
        tier: BufferTier = _activeTier.value
    ): BufferWindowPlan {
        val safeStart = currentByteOffset.coerceAtLeast(0L)
        val chunk = tier.maxChunkBytes
        val end = if (totalBytes > 0L) {
            min(totalBytes, safeStart + tier.aheadBudgetBytes)
        } else {
            safeStart + chunk.toLong()
        }
        val remainingMs = (durationMs - currentPositionMs).coerceAtLeast(0L)
        val shouldPrefetch = durationMs > 0L && remainingMs in 1L..28_000L
        return BufferWindowPlan(
            startByte = safeStart,
            endByteExclusive = end.coerceAtLeast(safeStart),
            chunkBytes = chunk,
            shouldPrefetchNextTrack = shouldPrefetch
        )
    }

    /** Smoothly interpolates drag-scrub glide velocity so seeking feels weighted and exact. */
    fun glideInterpolatedMs(currentMs: Long, targetMs: Long, damping: Float = 0.28f): Long {
        val delta = targetMs - currentMs
        if (kotlin.math.abs(delta) < 120L) return targetMs
        return currentMs + (delta * damping.coerceIn(0.08f, 0.85f)).toLong()
    }
}

/**
 * Clean Lock Screen Now Playing Card for BOUNZE!:
 * Shows cover art, track title & artist, progress bar, favorite, transport, and quick lyrics toggle
 * in BOUNZE!'s active theme without clutter.
 */
@Composable
fun BounzeLockScreenNowPlayingCard(
    track: TrackEntity,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    isLiked: Boolean,
    onToggleLike: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onToggleLyrics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val frac = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(tokens.palette.surface)
            .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(22.dp))
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.palette.surface2)
                    .border(1.5.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
            ) {
                if (!track.artUri.isNullOrBlank()) {
                    AsyncImage(
                        model = track.artUri,
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    color = tokens.palette.ink,
                    fontFamily = tokens.displayFont,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.artist,
                    color = tokens.palette.inkMuted,
                    fontFamily = tokens.bodyFont,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = "Favorite",
                tint = if (isLiked) tokens.palette.accent else tokens.palette.inkMuted,
                modifier = Modifier
                    .size(22.dp)
                    .clickable(onClick = onToggleLike)
            )
        }

        // Clean progress bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape)
                .background(tokens.palette.surface2)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(frac)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(tokens.palette.accent)
            )
        }

        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Rounded.Lyrics,
                contentDescription = "Lyrics",
                tint = tokens.palette.inkMuted,
                modifier = Modifier.size(22.dp).clickable(onClick = onToggleLyrics)
            )
            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = "Previous",
                tint = tokens.palette.ink,
                modifier = Modifier.size(28.dp).clickable(onClick = onPrevious)
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(tokens.palette.accent)
                    .border(1.8.dp, tokens.palette.borderColor, CircleShape)
                    .clickable(onClick = onTogglePlay)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = tokens.palette.onAccent,
                    modifier = Modifier.size(26.dp)
                )
            }
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = "Next",
                tint = tokens.palette.ink,
                modifier = Modifier.size(28.dp).clickable(onClick = onNext)
            )
            Spacer(Modifier.size(22.dp))
        }
    }
}
