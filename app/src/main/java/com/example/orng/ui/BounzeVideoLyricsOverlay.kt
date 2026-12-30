package com.example.orng.ui

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.online.BounzeLyricsSyncStore
import com.example.orng.online.BounzePrecisionLyricsFetcher
import com.example.orng.online.PrecisionLyricLine
import com.example.orng.online.PrecisionLyricsBundle

@Composable
fun rememberInterpolatedPlaybackPositionMs(
    reportedPositionMs: Long,
    isPlaying: Boolean,
    playbackSpeed: Float = 1f,
    durationMs: Long = 0L
): Long {
    var anchorPosMs by remember { mutableLongStateOf(reportedPositionMs) }
    var anchorRealtimeMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var livePosMs by remember { mutableLongStateOf(reportedPositionMs) }

    LaunchedEffect(reportedPositionMs, isPlaying) {
        anchorPosMs = reportedPositionMs
        anchorRealtimeMs = SystemClock.elapsedRealtime()
        livePosMs = reportedPositionMs
    }

    LaunchedEffect(isPlaying, playbackSpeed, durationMs) {
        if (!isPlaying) return@LaunchedEffect
        val speed = playbackSpeed.coerceIn(0.25f, 3.0f)
        while (true) {
            withFrameNanos {
                val elapsed = (SystemClock.elapsedRealtime() - anchorRealtimeMs).coerceAtLeast(0L)
                val est = anchorPosMs + (elapsed * speed).toLong()
                livePosMs = if (durationMs > 0L) est.coerceIn(0L, durationMs) else est
            }
        }
    }

    return livePosMs
}

fun findActivePrecisionLineIndex(lines: List<PrecisionLyricLine>, effectivePosMs: Long): Int {
    if (lines.isEmpty()) return -1
    var lo = 0
    var hi = lines.lastIndex
    var ans = -1
    while (lo <= hi) {
        val mid = (lo + hi) ushr 1
        if (lines[mid].timeMs <= effectivePosMs + 60L) {
            ans = mid
            lo = mid + 1
        } else {
            hi = mid - 1
        }
    }
    return ans
}

@Composable
fun BounzeVideoLyricsOverlay(
    trackId: String,
    trackTitle: String,
    trackArtist: String,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    playbackSpeed: Float = 1f,
    visible: Boolean,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onClose: () -> Unit,
    onSeekToMs: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var bundle by remember(trackId, trackTitle, trackArtist) { mutableStateOf<PrecisionLyricsBundle?>(null) }
    var isLoading by remember(trackId, trackTitle, trackArtist) { mutableStateOf(false) }
    var showRoma by remember { mutableStateOf(true) }
    var showTrans by remember { mutableStateOf(true) }
    var userOffsetMs by remember(trackId, trackTitle, trackArtist) {
        mutableLongStateOf(
            BounzeLyricsSyncStore.getSavedOffsetMs(context, trackId, trackTitle, trackArtist, isVideoMode = true)
        )
    }

    LaunchedEffect(visible, trackId, trackTitle, trackArtist, durationMs) {
        if (!visible || trackTitle.isBlank()) return@LaunchedEffect
        if (bundle != null) return@LaunchedEffect
        isLoading = true
        val fetched = runCatching {
            BounzePrecisionLyricsFetcher.fetchBestSyncedLyrics(
                title = trackTitle,
                artist = trackArtist,
                durationMs = durationMs,
                targetLang = "en",
                isVideoMode = true
            )
        }.getOrNull()
        bundle = fetched
        if (fetched != null &&
            !BounzeLyricsSyncStore.hasSavedOffset(context, trackId, trackTitle, trackArtist, isVideoMode = true) &&
            fetched.recommendedVideoIntroOffsetMs != 0L
        ) {
            userOffsetMs = fetched.recommendedVideoIntroOffsetMs
        }
        isLoading = false
    }

    val livePosMs = rememberInterpolatedPlaybackPositionMs(
        reportedPositionMs = positionMs,
        isPlaying = isPlaying,
        playbackSpeed = playbackSpeed,
        durationMs = durationMs
    )
    val effectivePosMs = (livePosMs - userOffsetMs).coerceAtLeast(0L)
    val lines = bundle?.lines.orEmpty()
    val activeIdx = remember(lines, effectivePosMs) { findActivePrecisionLineIndex(lines, effectivePosMs) }

    fun updateOffset(newOffset: Long) {
        val clamped = newOffset.coerceIn(-30_000L, 30_000L)
        userOffsetMs = clamped
        BounzeLyricsSyncStore.saveOffsetMs(context, trackId, trackTitle, trackArtist, isVideoMode = true, offsetMs = clamped)
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        if (expanded) {
            val listState = rememberLazyListState()
            LaunchedEffect(activeIdx) {
                if (activeIdx >= 0 && activeIdx < lines.size) {
                    runCatching { listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0)) }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xE80A0C12))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "VIDEO LYRICS  //  ${bundle?.sourceName ?: "SYNCING"}",
                            color = Color(0xFFCCFF00),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = trackTitle,
                            color = Color(0xFFFAF9F6),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        VideoLyricChip("ROMA", showRoma) { showRoma = !showRoma }
                        VideoLyricChip("TRANS", showTrans) { showTrans = !showTrans }
                        VideoLyricChip("MINI", false, onToggleExpanded)
                        VideoLyricChip("X", false, onClose)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF151822))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    VideoLyricChip("-250", false) { updateOffset(userOffsetMs - 250L) }
                    VideoLyricChip("-50", false) { updateOffset(userOffsetMs - 50L) }
                    Text(
                        text = "${if (userOffsetMs >= 0) "+" else ""}${userOffsetMs}ms",
                        color = Color(0xFFCCFF00),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { updateOffset(0L) }
                    )
                    VideoLyricChip("+50", false) { updateOffset(userOffsetMs + 50L) }
                    VideoLyricChip("+250", false) { updateOffset(userOffsetMs + 250L) }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("LOADING SYNCED LYRICS...", color = Color(0xFFCCFF00), fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }
                } else if (lines.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("NO SYNCED LYRICS FOUND FOR THIS VIDEO", color = Color(0xFFA0A6B4), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) {
                        itemsIndexed(lines) { idx, line ->
                            val isActive = idx == activeIdx
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isActive) Color(0xFF1B212E) else Color.Transparent)
                                    .border(
                                        width = if (isActive) 1.2.dp else 0.dp,
                                        color = if (isActive) Color(0xFFCCFF00).copy(alpha = 0.65f) else Color.Transparent,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        val targetSeek = (line.timeMs + userOffsetMs).coerceAtLeast(0L)
                                        onSeekToMs(targetSeek)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                RenderPrecisionLyricText(
                                    line = line,
                                    effectivePosMs = effectivePosMs,
                                    isActive = isActive
                                )
                                if (showRoma && line.romanization.isNotBlank()) {
                                    Text(
                                        text = line.romanization,
                                        color = if (isActive) Color(0xFF7CD4FF) else Color(0xFF7CD4FF).copy(alpha = 0.55f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                if (showTrans && line.translation.isNotBlank()) {
                                    Text(
                                        text = line.translation,
                                        color = if (isActive) Color(0xFFE6E9F0) else Color(0xFFA6ACBA).copy(alpha = 0.65f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val activeLine = if (activeIdx in lines.indices) lines[activeIdx] else null
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.verticalGradient(listOf(Color(0xB80A0C12), Color(0xE00A0C12)))
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
                        .clickable(onClick = onToggleExpanded)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    if (isLoading) {
                        Text("SYNCING LYRICS...", color = Color(0xFFCCFF00), fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    } else if (activeLine != null) {
                        RenderPrecisionLyricText(
                            line = activeLine,
                            effectivePosMs = effectivePosMs,
                            isActive = true,
                            centered = true
                        )
                        if (showRoma && activeLine.romanization.isNotBlank()) {
                            Text(
                                text = activeLine.romanization,
                                color = Color(0xFF7CD4FF),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                        }
                        if (showTrans && activeLine.translation.isNotBlank()) {
                            Text(
                                text = activeLine.translation,
                                color = Color(0xFFFAF9F6).copy(alpha = 0.84f),
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                        }
                    } else {
                        Text(
                            text = if (lines.isEmpty()) "TAP FOR LYRICS & SYNC" else "...",
                            color = Color(0xFFFAF9F6).copy(alpha = 0.65f),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RenderPrecisionLyricText(
    line: PrecisionLyricLine,
    effectivePosMs: Long,
    isActive: Boolean,
    centered: Boolean = false
) {
    if (isActive && line.words.isNotEmpty()) {
        val annotated = buildAnnotatedString {
            for (w in line.words) {
                val sung = effectivePosMs >= w.startMs
                withStyle(
                    SpanStyle(
                        color = if (sung) Color(0xFFCCFF00) else Color(0xFFFAF9F6).copy(alpha = 0.62f),
                        fontWeight = if (sung) FontWeight.Black else FontWeight.SemiBold
                    )
                ) {
                    append(w.text)
                }
            }
        }
        Text(
            text = annotated,
            fontSize = 15.sp,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start,
            modifier = Modifier.fillMaxWidth()
        )
    } else {
        Text(
            text = line.text,
            color = if (isActive) Color(0xFFCCFF00) else Color(0xFFFAF9F6).copy(alpha = 0.72f),
            fontSize = if (isActive) 15.sp else 13.sp,
            fontWeight = if (isActive) FontWeight.Black else FontWeight.Medium,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun VideoLyricChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) Color(0xFFCCFF00) else Color(0xFF202432))
            .border(1.dp, if (active) Color.Transparent else Color.White.copy(alpha = 0.20f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            color = if (active) Color(0xFF111114) else Color(0xFFFAF9F6),
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black
        )
    }
}
