package com.example.orng.ui
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.draw.rotate

import android.graphics.drawable.BitmapDrawable
import android.view.HapticFeedbackConstants
import androidx.compose.ui.platform.LocalContext
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.audio.AudioTelemetry
import com.example.orng.data.AudioImporter
import com.example.orng.data.NowPlayingSkin
import com.example.orng.data.TrackEntity
import com.example.ui.theme.AlbumArtPastelExtractor
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

private data class SkinAudioEnvelope(
    val bass: Float = 0f,
    val mid: Float = 0f,
    val treble: Float = 0f,
    val beat: Float = 0f,
    val leftVu: Float = 0f,
    val rightVu: Float = 0f,
    val rms: Float = 0f,
    val isClipping: Boolean = false,
    val history: List<Float> = List(24) { 0f }
)

@Composable
private fun rememberSkinAudioEnvelope(
    telemetry: AudioTelemetry,
    isPlaying: Boolean
): SkinAudioEnvelope {
    val latest by rememberUpdatedState(telemetry)
    var sBass by remember { mutableFloatStateOf(0f) }
    var sMid by remember { mutableFloatStateOf(0f) }
    var sTreble by remember { mutableFloatStateOf(0f) }
    var sBeat by remember { mutableFloatStateOf(0f) }
    var sLeft by remember { mutableFloatStateOf(0f) }
    var sRight by remember { mutableFloatStateOf(0f) }
    var sRms by remember { mutableFloatStateOf(0f) }
    val ring = remember { mutableStateListOf<Float>().apply { repeat(24) { add(0f) } } }

    LaunchedEffect(isPlaying) {
        var peakRef = 0.36f
        while (true) {
            if (isPlaying) {
                val t = latest
                val rawPeak = maxOf(t.bassEnergy, t.midEnergy, t.trebleEnergy, t.rms, t.leftVu, t.rightVu)
                peakRef = max(0.24f, max(rawPeak, peakRef * 0.992f))
                val gain = (1f / peakRef).coerceIn(1f, 3.0f)

                val tb = (t.bassEnergy * gain).coerceIn(0f, 1f)
                val tm = (t.midEnergy * gain).coerceIn(0f, 1f)
                val tt = (t.trebleEnergy * gain).coerceIn(0f, 1f)
                val tl = (t.leftVu * gain).coerceIn(0f, 1f)
                val tr = (t.rightVu * gain).coerceIn(0f, 1f)
                val tBeat = max(t.beatPulse, if (tb > 0.72f) tb else 0f).coerceIn(0f, 1f)
                val tRms = ((tb + tm + tt) / 3f).coerceIn(0f, 1f)

                sBass = if (tb > sBass) sBass + (tb - sBass) * 0.52f else sBass * 0.84f
                sMid = if (tm > sMid) sMid + (tm - sMid) * 0.48f else sMid * 0.85f
                sTreble = if (tt > sTreble) sTreble + (tt - sTreble) * 0.56f else sTreble * 0.82f
                sBeat = if (tBeat > sBeat) sBeat + (tBeat - sBeat) * 0.64f else sBeat * 0.80f
                sLeft = if (tl > sLeft) sLeft + (tl - sLeft) * 0.50f else sLeft * 0.84f
                sRight = if (tr > sRight) sRight + (tr - sRight) * 0.50f else sRight * 0.84f
                sRms = if (tRms > sRms) sRms + (tRms - sRms) * 0.48f else sRms * 0.86f

                ring.removeAt(0)
                ring.add((sRms * 0.65f + sBass * 0.35f).coerceIn(0f, 1f))
            } else {
                sBass *= 0.84f
                sMid *= 0.84f
                sTreble *= 0.84f
                sBeat *= 0.80f
                sLeft *= 0.84f
                sRight *= 0.84f
                sRms *= 0.84f
                if (ring.lastOrNull()?.let { it > 0.01f } == true) {
                    ring.removeAt(0)
                    ring.add(0f)
                }
            }
            delay(16L)
        }
    }

    return SkinAudioEnvelope(
        bass = sBass,
        mid = sMid,
        treble = sTreble,
        beat = sBeat,
        leftVu = sLeft,
        rightVu = sRight,
        rms = sRms,
        isClipping = isPlaying && latest.isClipping,
        history = ring.toList()
    )
}

@Composable
fun NowPlayingSkinDeck(
    skin: NowPlayingSkin,
    track: TrackEntity?,
    queue: List<TrackEntity>,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    playbackSpeed: Float,
    volume: Float,
    telemetry: AudioTelemetry,
    pomodoroText: String,
    reducedMotion: Boolean,
    activeLyricLine: String,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSelectTrack: (TrackEntity) -> Unit,
    onSwipeDownToLibrary: () -> Unit = {},
    companionBuddyId: String = "mochi_cat",
    moodState: com.example.orng.companion.CompanionMoodState? = null
) {
    val envelope = rememberSkinAudioEnvelope(telemetry = telemetry, isPlaying = isPlaying)
    var swipeAccumX by remember { mutableFloatStateOf(0f) }
    var swipeAccumY by remember { mutableFloatStateOf(0f) }
    val swipeModifier = if (skin == NowPlayingSkin.IPOD_CLASSIC) {
        Modifier.fillMaxSize()
    } else {
        Modifier
            .fillMaxSize()
            .pointerInput(skin) {
                detectHorizontalDragGestures(
                    onDragStart = { swipeAccumX = 0f },
                    onHorizontalDrag = { _, dragAmount -> swipeAccumX += dragAmount },
                    onDragEnd = {
                        if (swipeAccumX < -90f) onNext()
                        else if (swipeAccumX > 90f) onPrev()
                        swipeAccumX = 0f
                    }
                )
            }
            .pointerInput(skin) {
                detectVerticalDragGestures(
                    onDragStart = { swipeAccumY = 0f },
                    onVerticalDrag = { _, dragAmount -> swipeAccumY += dragAmount },
                    onDragEnd = {
                        if (swipeAccumY > 110f) onSwipeDownToLibrary()
                        swipeAccumY = 0f
                    }
                )
            }
    }
    Box(modifier = swipeModifier, contentAlignment = Alignment.Center) {
        when (skin) {
            NowPlayingSkin.SOFT_M3,
            NowPlayingSkin.POWERAMP_PRO,
            NowPlayingSkin.HYBRID_POWER_APPLE,
            NowPlayingSkin.APPLE_GLASS -> BrutalFramedCoverSkin(
                track = track,
                isPlaying = isPlaying,
                envelope = envelope,
                activeLyric = activeLyricLine,
                reducedMotion = reducedMotion,
                onTogglePlay = onTogglePlay
            )
            NowPlayingSkin.STATIONERY -> StationeryCardSkin(
                track = track,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                pomodoroText = pomodoroText,
                activeLyric = activeLyricLine,
                envelope = envelope,
                onTogglePlay = onTogglePlay,
                onNext = onNext,
                onPrev = onPrev,
                onSeekMs = onSeekMs
            )
            NowPlayingSkin.NEOBRUTAL_CREAM -> NeobrutalCreamSkin(
                track = track,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                envelope = envelope,
                onTogglePlay = onTogglePlay,
                onNext = onNext,
                onPrev = onPrev,
                onSeekMs = onSeekMs
            )
            NowPlayingSkin.COVERFLOW_VINYL -> CoverflowVinylSkin(
                track = track,
                queue = queue,
                isPlaying = isPlaying,
                envelope = envelope,
                reducedMotion = reducedMotion,
                onTogglePlay = onTogglePlay,
                onNext = onNext,
                onPrev = onPrev,
                onSelectTrack = onSelectTrack
            )
            NowPlayingSkin.IPOD_CLASSIC -> IpodClassicSkin(
                track = track,
                queue = queue,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                volume = volume,
                envelope = envelope,
                onTogglePlay = onTogglePlay,
                onNext = onNext,
                onPrev = onPrev,
                onSeekMs = onSeekMs,
                onVolumeChange = onVolumeChange,
                onSelectTrack = onSelectTrack
            )
            NowPlayingSkin.VINYL_TURNTABLE -> BounzeTurntableSkinUpgrade(
                track = track,
                isPlaying = isPlaying,
                playbackSpeed = playbackSpeed,
                positionMs = positionMs,
                durationMs = durationMs,
                envelope = envelope,
                reducedMotion = reducedMotion,
                activeLyricLine = activeLyricLine,
                onTogglePlay = onTogglePlay,
                onSpeedChange = onSpeedChange
            )
            NowPlayingSkin.CASSETTE_DECK -> CassetteDeckSkin(
                track = track,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                envelope = envelope,
                reducedMotion = reducedMotion,
                onTogglePlay = onTogglePlay,
                onSeekMs = onSeekMs,
                onRewind = { onSeekMs((positionMs - 10_000L).coerceAtLeast(0L)) },
                onFastForward = { onSeekMs((positionMs + 10_000L).coerceAtMost(durationMs)) }
            )
            NowPlayingSkin.CD_DISCMAN -> CdDiscmanSkin(
                track = track,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                envelope = envelope,
                reducedMotion = reducedMotion,
                onTogglePlay = onTogglePlay
            )
            NowPlayingSkin.MINIDISC -> MiniDiscSkin(
                track = track,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                envelope = envelope,
                onTogglePlay = onTogglePlay,
                onSeekMs = onSeekMs,
                onNext = onNext,
                onPrev = onPrev
            )
            NowPlayingSkin.BOOK_SPREAD -> BookSpreadSkin(
                track = track,
                queue = queue,
                activeLyricLine = activeLyricLine,
                onSelectTrack = onSelectTrack
            )
            NowPlayingSkin.EDITORIAL -> EditorialGallerySkin(
                track = track,
                isPlaying = isPlaying,
                envelope = envelope,
                activeLyric = activeLyricLine,
                onTogglePlay = onTogglePlay
            )
        }
    }
}

// 1. brutal framed cover skin (live spectrum + stereo scope switcher)

@Composable
private fun BrutalFramedCoverSkin(
    track: TrackEntity?,
    isPlaying: Boolean,
    envelope: SkinAudioEnvelope,
    activeLyric: String,
    reducedMotion: Boolean,
    onTogglePlay: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    var scopeMode by remember { mutableStateOf(false) }
    val pulseScale = if (isPlaying && !reducedMotion) (1f + envelope.beat * 0.025f) else 1f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        OrngCard(
            containerColor = tokens.palette.surface,
            modifier = Modifier
                .fillMaxWidth()
                .bouncyClick { onTogglePlay() }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        envelope.isClipping -> Color(0xFFFF3B5C)
                                        isPlaying && envelope.beat > 0.45f -> Color(0xFFCCFF00)
                                        isPlaying -> Color(0xFF7CD4FF)
                                        else -> Color(0xFFFF6B57)
                                    }
                                )
                                .border(1.4.dp, tokens.palette.borderColor, CircleShape)
                        )
                        val isRadioTrack = track?.id?.startsWith("stream_") == true
                        Text(
                            text = when {
                                isRadioTrack && isPlaying -> "ON AIR | RADIO"
                                isPlaying -> "PLAYING | ${track?.bitDepth ?: 24}-BIT"
                                else -> "STANDBY"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp
                            ),
                            color = tokens.palette.ink,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OrngPillBadge(
                            text = "${track?.codec ?: "HI-RES"} | ${track?.bpm ?: 120} BPM",
                            bgColor = Color(0xFFFFD84D),
                            contentColor = Color(0xFF111111),
                            useMono = true
                        )
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val artSize = minOf(maxWidth - 8.dp, 268.dp)
                    Box(
                        modifier = Modifier
                            .size(artSize)
                            .graphicsLayer { scaleX = pulseScale; scaleY = pulseScale }
                            .padding(end = 5.dp, bottom = 5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 5.dp, y = 5.dp)
                                .background(tokens.shadowColor, RoundedCornerShape(14.dp))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(14.dp))
                                .border(2.6.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                        ) {
                            GenerativeAlbumCover(
                                track = track,
                                size = artSize,
                                cornerRadius = 14.dp,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (activeLyric.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(8.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xE8111111))
                                        .border(1.6.dp, Color(0xFFCCFF00), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 9.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = activeLyric,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                        color = Color(0xFFCCFF00),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                }

                // Interactive tap-to-toggle 24-Band Spectrum / Stereo Waveform Scope
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF101118))
                        .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            scopeMode = !scopeMode
                        }
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    if (scopeMode) {
                        val cy = size.height * 0.5f
                        val path = Path()
                        val pts = envelope.history.size
                        for (i in 0 until pts) {
                            val x = (i.toFloat() / (pts - 1).coerceAtLeast(1)) * size.width
                            val v = envelope.history[i]
                            val sign = if (i % 2 == 0) 1f else -1f
                            val y = cy + sign * v * (size.height * 0.44f)
                            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawLine(Color.White.copy(alpha = 0.16f), Offset(0f, cy), Offset(size.width, cy), 1.5f)
                        drawPath(path, Color(0xFFCCFF00), style = Stroke(3.5f, cap = StrokeCap.Round))
                    } else {
                        val bars = 24
                        val gap = 2.dp.toPx()
                        val bw = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(2f)
                        val colors = listOf(Color(0xFFCCFF00), Color(0xFFFFD84D), Color(0xFFFF9DE2), Color(0xFF7CD4FF))
                        for (i in 0 until bars) {
                            val hist = envelope.history.getOrElse(i) { envelope.rms }
                            val band = when {
                                i < 8 -> envelope.bass * 0.65f + hist * 0.35f
                                i < 16 -> envelope.mid * 0.65f + hist * 0.35f
                                else -> envelope.treble * 0.65f + hist * 0.35f
                            }
                            val level = if (isPlaying) (0.14f + band * 0.86f).coerceIn(0.14f, 1f) else 0.12f
                            val bh = size.height * level
                            drawRoundRect(
                                color = colors[i % colors.size],
                                topLeft = Offset(i * (bw + gap), size.height - bh),
                                size = Size(bw, bh),
                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                            )
                        }
                    }
                }
            }
        }
    }
}

// 2. Y2K stationery pop-up window skin (interactive theme bar + EQ)

@Composable
private fun StationeryCardSkin(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    pomodoroText: String,
    activeLyric: String,
    envelope: SkinAudioEnvelope,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeekMs: (Long) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    var paletteIdx by remember { mutableIntStateOf(0) }
    var showTelemetryDrawer by remember { mutableStateOf(false) }

    val y2kPalettes = remember {
        listOf(
            Triple(Color(0xFFCBAEE9), Color(0xFFEC72B6), Color(0xFF2B133D)),
            Triple(Color(0xFF9DF5C8), Color(0xFFCCFF00), Color(0xFF102A1E)),
            Triple(Color(0xFF9EE4FF), Color(0xFFFFD84D), Color(0xFF112238)),
            Triple(Color(0xFFFFB5D8), Color(0xFF7CD4FF), Color(0xFF331126))
        )
    }
    val (headerColor, playColor, deepInk) = y2kPalettes[paletteIdx % y2kPalettes.size]
    val creamBody = if (tokens.palette.isDark) Color(0xFF1B1C26) else Color(0xFFFAF9EC)
    val bodyInk = if (tokens.palette.isDark) Color(0xFFF6F7FB) else deepInk
    val bodyMuted = if (tokens.palette.isDark) Color(0xFFB4BBD0) else deepInk.copy(alpha = 0.78f)
    val frameOutline = if (tokens.palette.isDark) headerColor else deepInk

    Box(modifier = Modifier.fillMaxWidth().padding(end = 6.dp, bottom = 6.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 6.dp, y = 6.dp)
                .background(Color(0xFF111111), RoundedCornerShape(14.dp))
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(creamBody)
                .border(2.6.dp, frameOutline, RoundedCornerShape(14.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerColor)
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        paletteIdx = (paletteIdx + 1) % y2kPalettes.size
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                    repeat(3) {
                        Box(Modifier.width(3.dp).height(14.dp).background(deepInk))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${track?.codec ?: "HI-RES"} | $pomodoroText",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp
                        ),
                        color = deepInk,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { showTelemetryDrawer = !showTelemetryDrawer },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(Modifier.width(10.dp).height(2.4.dp).background(deepInk))
                    }
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .border(2.dp, deepInk)
                            .clickable { showTelemetryDrawer = !showTelemetryDrawer }
                    )
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cycle Theme",
                        tint = deepInk,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            Box(Modifier.fillMaxWidth().height(2.4.dp).background(frameOutline))

            AnimatedVisibility(visible = showTelemetryDrawer) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF11131A))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "BASS ${(envelope.bass * 100).toInt()}% | MID ${(envelope.mid * 100).toInt()}% | HIGH ${(envelope.treble * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                        color = Color(0xFFCCFF00)
                    )
                    Text(
                        text = "${track?.sampleRateHz ?: 48000}HZ",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                        color = headerColor
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(2.2.dp, frameOutline, RoundedCornerShape(10.dp))
                    ) {
                        GenerativeAlbumCover(track = track, size = 76.dp, cornerRadius = 10.dp)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = track?.title ?: "Y2K Desktop Deck",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = bodyInk,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.fillMaxWidth().basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 1500),
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = track?.artist ?: "BOUNZE! Audio",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = bodyMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                        // Mini live pixel EQ inside Y2K window
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(16.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF111219))
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            val cols = 14
                            val gap = 2.dp.toPx()
                            val bw = ((size.width - gap * (cols - 1)) / cols).coerceAtLeast(2f)
                            for (i in 0 until cols) {
                                val hVal = envelope.history.getOrElse((i * 1.6f).toInt().coerceIn(0, 23)) { envelope.rms }
                                val bh = size.height * (if (isPlaying) (0.18f + hVal * 0.82f) else 0.14f)
                                drawRect(if (i % 2 == 0) headerColor else playColor, Offset(i * (bw + gap), size.height - bh), Size(bw, bh))
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BrutalMechanicalButton(
                        onClick = onPrev,
                        containerColor = headerColor,
                        borderColor = Color(0xFF111111),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(RetroMuseIcons.SkipPrevTwin, contentDescription = "Previous", tint = deepInk, modifier = Modifier.size(22.dp))
                    }
                    BrutalMechanicalButton(
                        onClick = onTogglePlay,
                        containerColor = playColor,
                        borderColor = Color(0xFF111111),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) RetroMuseIcons.PauseSolid else RetroMuseIcons.PlaySolid,
                            contentDescription = "Play Pause",
                            tint = Color(0xFF111111),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    BrutalMechanicalButton(
                        onClick = onNext,
                        containerColor = headerColor,
                        borderColor = Color(0xFF111111),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(RetroMuseIcons.SkipNextTwin, contentDescription = "Next", tint = deepInk, modifier = Modifier.size(22.dp))
                    }
                }

                BrutalElasticScrubber(
                    positionMs = positionMs,
                    durationMs = durationMs,
                    onScrubbingChanged = {},
                    onSeekMs = onSeekMs
                )

                if (activeLyric.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(headerColor.copy(alpha = if (tokens.palette.isDark) 0.24f else 0.45f), RoundedCornerShape(10.dp))
                            .border(2.dp, frameOutline, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = activeLyric,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                            color = bodyInk,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

// 3. neobrutal cream pill deck (interactive frame color + stereo leds)

@Composable
private fun NeobrutalCreamSkin(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    envelope: SkinAudioEnvelope,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeekMs: (Long) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    var frameIdx by remember { mutableIntStateOf(0) }
    val frameColors = listOf(Color(0xFFCBB6FF), Color(0xFFCCFF00), Color(0xFFFF9DE2), Color(0xFF7CD4FF), Color(0xFFFFD84D))
    val activeFrame = frameColors[frameIdx % frameColors.size]
    val innerFace = if (tokens.palette.isDark) Color(0xFF171923) else Color(0xFFF8F4E3)
    val ink = if (tokens.palette.isDark) Color(0xFFF8F9FC) else Color(0xFF141218)
    val mutedInk = if (tokens.palette.isDark) Color(0xFFB4BBD0) else Color(0xFF474354)
    val hardOutline = Color(0xFF111111)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(activeFrame)
            .border(2.6.dp, hardOutline, RoundedCornerShape(22.dp))
            .clickable {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                frameIdx = (frameIdx + 1) % frameColors.size
            }
            .padding(12.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth().padding(end = 5.dp, bottom = 5.dp)) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 5.dp, y = 5.dp)
                    .background(hardOutline, RoundedCornerShape(18.dp))
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(innerFace)
                    .border(2.4.dp, hardOutline, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Left Channel LED VU Column
                    VerticalMiniVuColumn(level = envelope.leftVu, accent = Color(0xFFCCFF00))
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(2.2.dp, hardOutline, RoundedCornerShape(12.dp))
                    ) {
                        GenerativeAlbumCover(track = track, size = 76.dp, cornerRadius = 12.dp)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = track?.title ?: "Cream Pill Deck",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = ink,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.fillMaxWidth().basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 1500),
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = track?.artist ?: "BOUNZE! Audio",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = mutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                        OrngPillBadge(
                            text = "${track?.codec ?: "HI-RES"} | ${track?.bpm ?: 120} BPM",
                            bgColor = activeFrame,
                            contentColor = Color(0xFF111111),
                            useMono = true
                        )
                    }
                    // Right Channel LED VU Column
                    VerticalMiniVuColumn(level = envelope.rightVu, accent = Color(0xFFFF9DE2))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BrutalMechanicalButton(
                        onClick = onPrev,
                        containerColor = Color(0xFFFFD84D),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(RetroMuseIcons.SkipPrevTwin, contentDescription = "Previous", tint = Color(0xFF111111), modifier = Modifier.size(22.dp))
                    }
                    BrutalMechanicalButton(
                        onClick = onTogglePlay,
                        containerColor = Color(0xFFCCFF00),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) RetroMuseIcons.PauseSolid else RetroMuseIcons.PlaySolid,
                            contentDescription = "Play Pause",
                            tint = Color(0xFF111111),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    BrutalMechanicalButton(
                        onClick = onNext,
                        containerColor = Color(0xFFFF9DE2),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(RetroMuseIcons.SkipNextTwin, contentDescription = "Next", tint = Color(0xFF111111), modifier = Modifier.size(22.dp))
                    }
                }

                BrutalElasticScrubber(
                    positionMs = positionMs,
                    durationMs = durationMs,
                    onScrubbingChanged = {},
                    onSeekMs = onSeekMs
                )
            }
        }
    }
}

@Composable
private fun VerticalMiniVuColumn(level: Float, accent: Color) {
    Column(
        modifier = Modifier
            .width(10.dp)
            .height(68.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF111218))
            .padding(2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        val litCount = (level.coerceIn(0f, 1f) * 7f).toInt()
        for (seg in 6 downTo 0) {
            val isLit = seg < litCount
            val col = when {
                !isLit -> Color(0xFF282B38)
                seg >= 6 -> Color(0xFFFF4D6D)
                seg >= 4 -> Color(0xFFFFD84D)
                else -> accent
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(col)
            )
        }
    }
}

// 4. 3D coverflow vinyl rack (peeking spinning lp behind center sleeve)

/**
 * Persistent frame-clock rotary platter integrator with realistic turntable coast-down inertia:
 * When playback pauses, the vinyl/disc/reel smoothly coasts to a stop and STAYS at its exact
 * current rotation angle instead of snapping back to 0°! Resuming accelerates cleanly from
 * that exact angle.
 */
@Composable
internal fun rememberPersistentSpinAngle(
    isSpinning: Boolean,
    reducedMotion: Boolean,
    degreesPerSecond: Float
): Float {
    var angle by remember { mutableFloatStateOf(0f) }
    var currentVelocity by remember { mutableFloatStateOf(0f) }
    val latestSpinning by rememberUpdatedState(isSpinning && !reducedMotion)
    val latestTargetSpeed by rememberUpdatedState(degreesPerSecond)

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    val targetVel = if (latestSpinning) latestTargetSpeed else 0f
                    // Smooth motor spin-up & turntable coast-down inertia
                    val accelRate = if (targetVel > currentVelocity) 6.5f else 4.2f
                    currentVelocity += (targetVel - currentVelocity) * (accelRate * dt).coerceAtMost(1f)
                    if (kotlin.math.abs(currentVelocity) < 0.35f && !latestSpinning) {
                        currentVelocity = 0f
                    }
                    if (currentVelocity != 0f) {
                        angle = (angle + currentVelocity * dt) % 360f
                    }
                }
                lastNanos = now
            }
        }
    }
    return angle
}

/**
 * Extracts a clean, collector-edition translucent vinyl pressing pigment directly from the
 * active track's real album artwork (works for local MediaStore AND online YouTube/Deezer art!).
 */
private object AlbumVinylColorCache {
    private val cache = java.util.concurrent.ConcurrentHashMap<String, Color>()
    // Shared toggle so both VinylTurntableSkin & CoverflowVinylSkin stay in sync: false = Clean 180g Black, true = Album Color Vinyl
    var useAlbumMatchedColor = mutableStateOf(false)
    // Shared mode for VinylTurntableSkin: false = Classic Sleeve + Platter, true = Oversized Off-Center Picture-Disc
    var oversizedPictureDisc = mutableStateOf(false)

    suspend fun sampleVinylColor(context: android.content.Context, track: TrackEntity?): Color? {
        val uri = track?.artUri?.takeIf { it.isNotBlank() } ?: return null
        val key = "${track.id}|$uri"
        cache[key]?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val req = ImageRequest.Builder(context)
                    .data(uri)
                    .size(48)
                    .memoryCachePolicy(coil.request.CachePolicy.DISABLED)
                    .allowHardware(false)
                    .build()
                val res = context.imageLoader.execute(req)
                val bmp = ((res as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap ?: return@runCatching null
                val hsv = FloatArray(3)
                var bestColor = 0
                var bestScore = -1f
                var rSum = 0L; var gSum = 0L; var bSum = 0L; var cnt = 0L
                val step = (minOf(bmp.width, bmp.height) / 16).coerceAtLeast(1)
                var y = 0
                while (y < bmp.height) {
                    var x = 0
                    while (x < bmp.width) {
                        val px = bmp.getPixel(x, y)
                        if (android.graphics.Color.alpha(px) > 180) {
                            android.graphics.Color.colorToHSV(px, hsv)
                            val sat = hsv[1]
                            val v = hsv[2]
                            // Prefer rich vibrant artwork hues, ignoring pure black/white borders
                            if (v in 0.18f..0.94f) {
                                rSum += android.graphics.Color.red(px)
                                gSum += android.graphics.Color.green(px)
                                bSum += android.graphics.Color.blue(px)
                                cnt++
                                val score = sat * 2.2f + (1f - abs(v - 0.58f)) * 0.8f
                                if (sat >= 0.24f && score > bestScore) {
                                    bestScore = score
                                    bestColor = px
                                }
                            }
                        }
                        x += step
                    }
                    y += step
                }
                val chosen = if (bestScore > 0f) {
                    bestColor
                } else if (cnt > 0L) {
                    android.graphics.Color.rgb((rSum / cnt).toInt(), (gSum / cnt).toInt(), (bSum / cnt).toInt())
                } else return@runCatching null

                // Tone faithfully to the real album cover color (vibrant collector vinyl pigment!)
                android.graphics.Color.colorToHSV(chosen, hsv)
                hsv[1] = hsv[1].coerceIn(0.46f, 0.88f)
                hsv[2] = hsv[2].coerceIn(0.36f, 0.72f)
                val out = Color(android.graphics.Color.HSVToColor(hsv))
                if (cache.size > 64) cache.clear()
                cache[key] = out
                out
            }.getOrNull()
        }
    }
}

@Composable
private fun rememberAlbumVinylPressingColor(track: TrackEntity?): Color {
    val context = LocalContext.current
    val fallback = remember(track?.artSeedColorHex) {
        val raw = AlbumArtPastelExtractor.hexToColor(track?.artSeedColorHex ?: "#D946EF", Color(0xFFD946EF))
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(
            android.graphics.Color.rgb((raw.red * 255).toInt(), (raw.green * 255).toInt(), (raw.blue * 255).toInt()),
            hsv
        )
        hsv[1] = hsv[1].coerceIn(0.55f, 0.84f)
        hsv[2] = hsv[2].coerceIn(0.42f, 0.64f)
        Color(android.graphics.Color.HSVToColor(hsv))
    }
    var extracted by remember(track?.id, track?.artUri) { mutableStateOf<Color?>(null) }
    LaunchedEffect(track?.id, track?.artUri) {
        extracted = AlbumVinylColorCache.sampleVinylColor(context, track)
    }
    return extracted ?: fallback
}

/**
 * Shared museum-grade Vinyl LP disc renderer supporting BOTH:
 * Clean Glossy 180g Jet-Black Vinyl (`#090A0D`)
 * Collector Album-Color-Matched Pressed Vinyl (pigment sampled straight from the album cover!)
 * Features realistic stationary 2-lobe diagonal studio lacquer sheen while concentric micro-grooves
 * and track-gap bands spin smoothly underneath.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStudioVinylDisc(
    center: Offset,
    radius: Float,
    spinDeg: Float,
    useAlbumColor: Boolean,
    albumVinylColor: Color,
    labelRingColor: Color
) {
    // Pure Jet-Black (#07080B) OR Pure Album-Cover Color | zero outer outline or gray side ring
    val baseBody = if (useAlbumColor) albumVinylColor else Color(0xFF07080B)
    val outerShade = if (useAlbumColor) {
        Color(
            red = (albumVinylColor.red * 0.84f).coerceIn(0f, 1f),
            green = (albumVinylColor.green * 0.84f).coerceIn(0f, 1f),
            blue = (albumVinylColor.blue * 0.84f).coerceIn(0f, 1f),
            alpha = 1f
        )
    } else {
        Color(0xFF050608)
    }
    val innerSheen = if (useAlbumColor) {
        Color(
            red = (albumVinylColor.red * 1.12f).coerceIn(0f, 1f),
            green = (albumVinylColor.green * 1.12f).coerceIn(0f, 1f),
            blue = (albumVinylColor.blue * 1.12f).coerceIn(0f, 1f),
            alpha = 1f
        )
    } else {
        Color(0xFF101218)
    }
    val deadWaxColor = if (useAlbumColor) {
        Color(
            red = (albumVinylColor.red * 0.88f).coerceIn(0f, 1f),
            green = (albumVinylColor.green * 0.88f).coerceIn(0f, 1f),
            blue = (albumVinylColor.blue * 0.88f).coerceIn(0f, 1f),
            alpha = 1f
        )
    } else {
        Color(0xFF0C0D12)
    }

    // 1. Seamless pure vinyl body (clean edge-to-edge pure black or pure album color)
    drawCircle(
        brush = Brush.radialGradient(
            0.0f to deadWaxColor,
            0.44f to deadWaxColor,
            0.54f to innerSheen,
            0.88f to baseBody,
            1.0f to outerShade,
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )

    // 2. Subtle spinning micro-grooves + track-gap bands
    rotate(spinDeg, pivot = center) {
        val grooveFracs = floatArrayOf(
            0.93f, 0.90f, 0.87f, 0.84f, 0.81f, 0.78f, 0.75f, 0.72f,
            0.69f, 0.66f, 0.63f, 0.60f, 0.57f, 0.54f, 0.51f, 0.48f
        )
        grooveFracs.forEachIndexed { idx, frac ->
            val isTrackGap = idx == 4 || idx == 9 || idx == 13
            drawCircle(
                color = if (useAlbumColor) {
                    Color.Black.copy(alpha = if (isTrackGap) 0.18f else 0.085f)
                } else {
                    Color.White.copy(alpha = if (isTrackGap) 0.11f else 0.045f)
                },
                radius = radius * frac,
                center = center,
                style = Stroke(width = if (isTrackGap) 1.6f else 0.85f)
            )
        }
    }

    // 3. Smooth dead-wax run-out band around center label
    drawCircle(deadWaxColor, radius = radius * 0.435f, center = center)

    // 4. STATIONARY 2-LOBE DIAGONAL STUDIO LIGHT SHEEN (Authentic glossy lacquer light | never spins!)
    drawCircle(
        brush = Brush.sweepGradient(
            0.00f to Color.Transparent,
            0.09f to Color.White.copy(alpha = if (useAlbumColor) 0.24f else 0.18f),
            0.16f to Color.White.copy(alpha = if (useAlbumColor) 0.07f else 0.05f),
            0.25f to Color.Transparent,
            0.50f to Color.Transparent,
            0.59f to Color.White.copy(alpha = if (useAlbumColor) 0.22f else 0.16f),
            0.66f to Color.White.copy(alpha = if (useAlbumColor) 0.06f else 0.04f),
            0.75f to Color.Transparent,
            1.00f to Color.Transparent,
            center = center
        ),
        radius = radius * 0.985f,
        center = center
    )

    // 5. Center label backing ring only (zero ugly outer rim or side outline!)
    drawCircle(labelRingColor, radius = radius * 0.385f, center = center)
}

@Composable
private fun CoverflowVinylSkin(
    track: TrackEntity?,
    queue: List<TrackEntity>,
    isPlaying: Boolean,
    envelope: SkinAudioEnvelope,
    reducedMotion: Boolean,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSelectTrack: (TrackEntity) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val safeQueue = remember(queue, track) { queue.ifEmpty { listOfNotNull(track) } }
    val currentIdx = remember(safeQueue, track?.id) {
        safeQueue.indexOfFirst { it.id == track?.id }.coerceAtLeast(0)
    }
    val discSpin = rememberPersistentSpinAngle(
        isSpinning = isPlaying,
        reducedMotion = reducedMotion,
        degreesPerSecond = 112f
    )
    val vinylPeekOffset by animateFloatAsState(
        targetValue = if (isPlaying) 44f else 14f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "cf_vinyl_peek_off"
    )
    var useColorVinyl by AlbumVinylColorCache.useAlbumMatchedColor
    val albumVinylColor = rememberAlbumVinylPressingColor(track)

    FullscreenSkinPlate(containerColor = tokens.palette.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OrngPillBadge(
                    text = "COVERFLOW RACK",
                    bgColor = Color(0xFFFFD84D),
                    contentColor = Color(0xFF111111),
                    useMono = true
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NeoBrutalOptionPill(
                        label = if (useColorVinyl) "COLOR LP" else "BLACK LP",
                        selected = useColorVinyl,
                        selectedColor = albumVinylColor,
                        onClick = { useColorVinyl = !useColorVinyl }
                    )
                    OrngPillBadge(
                        text = "${currentIdx + 1}/${safeQueue.size.coerceAtLeast(1)}",
                        bgColor = Color(0xFFCCFF00),
                        contentColor = Color(0xFF111111),
                        useMono = true
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
                contentAlignment = Alignment.Center
            ) {
                val offsets = listOf(-2, -1, 1, 2, 0)
                offsets.forEach { rel ->
                    val idx = currentIdx + rel
                    val item = safeQueue.getOrNull(idx)
                    if (item != null) {
                        val isCenter = rel == 0
                        val targetScale = if (isCenter) (1.0f + envelope.beat * 0.03f) else if (abs(rel) == 1) 0.78f else 0.62f
                        val scale by animateFloatAsState(
                            targetValue = targetScale,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
                            label = "sleeve_scale_$rel"
                        )
                        val rotY by animateFloatAsState(
                            targetValue = -rel * 28f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "sleeve_rot_$rel"
                        )
                        val tx by animateFloatAsState(
                            targetValue = rel * 74f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "sleeve_tx_$rel"
                        )
                        Box(
                            modifier = Modifier
                                .graphicsLayer {
                                    translationX = tx.dp.toPx()
                                    rotationY = rotY
                                    scaleX = scale
                                    scaleY = scale
                                    cameraDistance = 12f * density
                                }
                                .padding(end = if (isCenter) 5.dp else 0.dp, bottom = if (isCenter) 5.dp else 0.dp)
                                .bouncyClick {
                                    if (isCenter) onTogglePlay() else onSelectTrack(item)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            // Peeking museum-grade 180g Black / Album-Color spinning LP behind the active center sleeve
                            if (isCenter) {
                                Box(
                                    modifier = Modifier
                                        .requiredSize(144.dp)
                                        .aspectRatio(1f)
                                        .offset(x = vinylPeekOffset.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val c = Offset(size.width * 0.5f, size.height * 0.5f)
                                        val r = size.minDimension * 0.485f
                                        drawStudioVinylDisc(
                                            center = c,
                                            radius = r,
                                            spinDeg = discSpin,
                                            useAlbumColor = useColorVinyl,
                                            albumVinylColor = albumVinylColor,
                                            labelRingColor = if (useColorVinyl) Color(0xFFFFFBF0) else albumVinylColor
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .requiredSize(50.dp)
                                            .aspectRatio(1f)
                                            .graphicsLayer { rotationZ = discSpin }
                                            .clip(CircleShape)
                                            .border(1.8.dp, Color(0xFFFAF3EA), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        GenerativeAlbumCover(track = item, size = 50.dp, cornerRadius = 50.dp, showBorder = false, modifier = Modifier.requiredSize(50.dp).aspectRatio(1f))
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF111111))
                                                .border(1.5.dp, Color(0xFFEAE5DA), CircleShape)
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(152.dp)
                                        .offset(x = 5.dp, y = 5.dp)
                                        .background(Color(0xFF111111), RoundedCornerShape(14.dp))
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(152.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(if (isCenter) 2.6.dp else 2.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
                            ) {
                                GenerativeAlbumCover(track = item, size = 152.dp, cornerRadius = 14.dp)
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrutalMechanicalButton(
                    onClick = onPrev,
                    containerColor = tokens.palette.surface2,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = tokens.palette.ink)
                }
                BrutalMechanicalButton(
                    onClick = onTogglePlay,
                    containerColor = Color(0xFFCCFF00),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp)
                ) {
                    Icon(
                        if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play Pause",
                        tint = Color(0xFF111111)
                    )
                }
                BrutalMechanicalButton(
                    onClick = onNext,
                    containerColor = tokens.palette.surface2,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = tokens.palette.ink)
                }
            }
        }
    }
}

// 5. ipod classic click-wheel (4 shell editions + 5 lcd modes)

@Composable
private fun IpodClassicSkin(
    track: TrackEntity?,
    queue: List<TrackEntity>,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    volume: Float,
    envelope: SkinAudioEnvelope,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSelectTrack: (TrackEntity) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    var photorealStudioMode by remember { mutableStateOf(false) }
    if (photorealStudioMode) {
        Box(modifier = Modifier.fillMaxSize()) {
            com.example.orng.ui.studio.BounzePhotorealIpodClassicStage(
                track = track,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                onPrev = onPrev,
                onTogglePlay = onTogglePlay,
                onNext = onNext,
                onSeekMs = onSeekMs,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xD8111319))
                    .border(1.4.dp, Color(0xFFCCFF00), RoundedCornerShape(8.dp))
                    .clickable { photorealStudioMode = false }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text("CLASSIC", color = Color(0xFFCCFF00), fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
        }
        return
    }
    var menuMode by remember { mutableStateOf("NOW_PLAYING") }
    var wheelIndex by remember { mutableIntStateOf(0) }
    var shellIdx by remember(tokens.palette.isDark) { mutableIntStateOf(if (tokens.palette.isDark) 1 else 0) }
    var lastAngle by remember { mutableFloatStateOf(0f) }
    var tickAccum by remember { mutableFloatStateOf(0f) }

    val safeDur = durationMs.coerceAtLeast(1L)
    val progressFrac = (positionMs.toFloat() / safeDur).coerceIn(0f, 1f)
    val trackIdx = (queue.indexOfFirst { it.id == track?.id }.coerceAtLeast(0) + 1)

    data class IpodShellTheme(
        val top: Color, val mid: Color, val bot: Color,
        val wheelBg: Color, val wheelRing: Color, val wheelInk: Color, val centerBg: Color
    )
    val shells = remember {
        listOf(
            IpodShellTheme(Color(0xFFF0F2F6), Color(0xFFE0E4EC), Color(0xFFCCD2DC), Color(0xFFFAFAFC), Color(0xFFC2C7D1), Color(0xFF606778), Color(0xFFE2E6EE)),
            IpodShellTheme(Color(0xFF343844), Color(0xFF23262F), Color(0xFF161820), Color(0xFF14161C), Color(0xFF424756), Color(0xFFDCE0EA), Color(0xFF2C303B)),
            IpodShellTheme(Color(0xFFD8FF38), Color(0xFFCCFF00), Color(0xFFB5E600), Color(0xFF14161C), Color(0xFF111111), Color(0xFFCCFF00), Color(0xFF23262F)),
            IpodShellTheme(Color(0xFFFFB8E6), Color(0xFFFF9DE2), Color(0xFFF07BC9), Color(0xFFFFF8FC), Color(0xFF111111), Color(0xFF3B1933), Color(0xFFFFD8F1))
        )
    }
    val shell = shells[shellIdx % shells.size]
    val bezelInk = Color(0xFF111111)

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().padding(vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        val podHeight = (maxHeight - 6.dp).coerceIn(240.dp, 500.dp)
        val podWidth = minOf(maxWidth - 10.dp, (podHeight * 0.62f).coerceIn(228.dp, 316.dp))
        val screenHeight = (podHeight * 0.43f).coerceIn(132.dp, 206.dp)
        val wheelDiameter = minOf(podWidth * 0.74f, (podHeight - screenHeight - 36.dp).coerceAtLeast(132.dp))
        val centerDiameter = wheelDiameter * 0.34f
        val artSide = (screenHeight * 0.54f).coerceIn(60.dp, 98.dp)

        Box(
            modifier = Modifier
                .width(podWidth)
                .height(podHeight)
                .padding(end = 6.dp, bottom = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 6.dp, y = 6.dp)
                    .background(bezelInk, RoundedCornerShape(30.dp))
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(30.dp))
                    .background(Brush.verticalGradient(listOf(shell.top, shell.mid, shell.bot)))
                    .border(2.8.dp, bezelInk, RoundedCornerShape(30.dp))
            ) {
                // Anodized brushed aluminum chassis sheen & edge chamfer specular highlight
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.linearGradient(
                            0.0f to Color.White.copy(alpha = 0.22f),
                            0.28f to Color.Transparent,
                            0.65f to Color.White.copy(alpha = 0.08f),
                            1.0f to Color.Black.copy(alpha = 0.16f)
                        )
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.28f),
                        topLeft = Offset(3.dp.toPx(), 3.dp.toPx()),
                        size = Size(size.width - 6.dp.toPx(), size.height - 6.dp.toPx()),
                        cornerRadius = CornerRadius(27.dp.toPx(), 27.dp.toPx()),
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 15.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(screenHeight)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0E1014))
                        .border(2.6.dp, bezelInk, RoundedCornerShape(10.dp))
                        .padding(3.5.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(7.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE7EFF8)))),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFFF7F9FC), Color(0xFFDDE4EE), Color(0xFFC9D2DF))
                                    )
                                )
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    shellIdx = (shellIdx + 1) % shells.size
                                }
                                .padding(horizontal = 8.dp, vertical = 3.5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when (menuMode) {
                                    "COVER_FLOW" -> "Cover Flow"
                                    "QUEUE_LIST" -> "Up Next (${queue.size})"
                                    "SPECTRUM" -> "Live Spectrum"
                                    "VOLUME" -> "Volume"
                                    else -> "Now Playing"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp
                                ),
                                color = Color(0xFF1A1D24),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                    contentDescription = null,
                                    tint = Color(0xFF1D6CE0),
                                    modifier = Modifier.size(12.dp)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .width(18.dp)
                                            .height(9.dp)
                                            .border(1.2.dp, Color(0xFF3A4150), RoundedCornerShape(1.5.dp))
                                            .padding(1.2.dp)
                                    ) {
                                        Box(
                                            Modifier
                                                .fillMaxWidth(0.84f)
                                                .fillMaxHeight()
                                                .background(Brush.verticalGradient(listOf(Color(0xFF6FE87A), Color(0xFF28B446))))
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .width(2.dp)
                                            .height(4.dp)
                                            .background(Color(0xFF3A4150))
                                    )
                                }
                            }
                        }
                        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFA6B0C0)))

                        val safeList = queue.ifEmpty { listOfNotNull(track) }
                        val selIdx = wheelIndex.coerceIn(0, (safeList.size - 1).coerceAtLeast(0))

                        when (menuMode) {
                            "SPECTRUM" -> {
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    val bars = 16
                                    val gap = 3f
                                    val bw = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(2f)
                                    for (i in 0 until bars) {
                                        val v = envelope.history.getOrElse((i * 1.4f).toInt().coerceIn(0, 23)) { envelope.rms }
                                        val bh = (size.height * (0.14f + v * 0.86f)).coerceAtLeast(4f)
                                        val col = if (i % 2 == 0) Color(0xFF1D74F5) else Color(0xFF28B446)
                                        drawRoundRect(col, Offset(i * (bw + gap), size.height - bh), Size(bw, bh), CornerRadius(3f, 3f))
                                    }
                                }
                            }

                            "COVER_FLOW" -> {
                                val centerTrack = safeList.getOrNull(selIdx)
                                Column(
                                    modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        safeList.getOrNull(selIdx - 1)?.let { leftT ->
                                            Box(modifier = Modifier.graphicsLayer { rotationY = 38f; scaleX = 0.76f; scaleY = 0.76f }) {
                                                GenerativeAlbumCover(leftT, size = artSide * 0.8f, cornerRadius = 4.dp)
                                            }
                                        }
                                        centerTrack?.let {
                                            Box(
                                                modifier = Modifier
                                                    .padding(horizontal = 4.dp)
                                                    .border(1.5.dp, Color(0xFF1A1D24), RoundedCornerShape(4.dp))
                                            ) {
                                                GenerativeAlbumCover(it, size = artSide, cornerRadius = 4.dp)
                                            }
                                        }
                                        safeList.getOrNull(selIdx + 1)?.let { rightT ->
                                            Box(modifier = Modifier.graphicsLayer { rotationY = -38f; scaleX = 0.76f; scaleY = 0.76f }) {
                                                GenerativeAlbumCover(rightT, size = artSide * 0.8f, cornerRadius = 4.dp)
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = centerTrack?.title ?: "No Track",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 10.sp),
                                        color = Color(0xFF14171F),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        softWrap = false,
                                    )
                                }
                            }

                            "QUEUE_LIST" -> {
                                val windowStart = (selIdx - 1).coerceAtLeast(0)
                                val visibleSlice = safeList.drop(windowStart).take(4)
                                Column(
                                    modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 3.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    visibleSlice.forEachIndexed { localIdx, item ->
                                        val globalIdx = windowStart + localIdx
                                        val highlighted = globalIdx == selIdx
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    if (highlighted) Brush.horizontalGradient(listOf(Color(0xFF287AF6), Color(0xFF145DD1)))
                                                    else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                                )
                                                .clickable {
                                                    onSelectTrack(item)
                                                    menuMode = "NOW_PLAYING"
                                                }
                                                .padding(horizontal = 8.dp, vertical = 3.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${globalIdx + 1}. ${item.title}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (highlighted) FontWeight.Black else FontWeight.SemiBold,
                                                    fontSize = 10.sp
                                                ),
                                                color = if (highlighted) Color.White else Color(0xFF1A1D24),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                                softWrap = false,
                                            )
                                            Text(
                                                text = formatDurationMs(item.durationMs),
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 8.5.sp),
                                                color = if (highlighted) Color.White.copy(alpha = 0.9f) else Color(0xFF5D667A)
                                            )
                                        }
                                    }
                                }
                            }

                            "VOLUME" -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        "Volume ${(volume * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                        color = Color(0xFF14171F)
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(12.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xFFD5DCE8))
                                            .border(1.2.dp, Color(0xFF8C97AB), RoundedCornerShape(6.dp))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(volume.coerceIn(0f, 1f))
                                                .fillMaxHeight()
                                                .background(Brush.horizontalGradient(listOf(Color(0xFF1D74F5), Color(0xFF56C2FF))))
                                        )
                                    }
                                }
                            }

                            else -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Box(
                                            modifier = Modifier
                                                .size(artSide)
                                                .graphicsLayer { rotationY = 12f; cameraDistance = 12f * density }
                                                .clip(RoundedCornerShape(4.dp))
                                                .border(1.2.dp, Color(0xFF8D97A8), RoundedCornerShape(4.dp))
                                        ) {
                                            GenerativeAlbumCover(track, size = artSide, cornerRadius = 4.dp)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .width(artSide * 0.9f)
                                                .height(4.dp)
                                                .background(
                                                    Brush.verticalGradient(listOf(Color(0x33111111), Color.Transparent))
                                                )
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = track?.title ?: "No Track Loaded",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black, fontSize = 12.5.sp),
                                            color = Color(0xFF11141A),
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.fillMaxWidth().basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 1500),
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = track?.artist ?: "BOUNZE! Pod",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                            color = Color(0xFF475063),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            softWrap = false,
                                        )
                                        Text(
                                            text = track?.album ?: "$trackIdx of ${queue.size.coerceAtLeast(1)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = Color(0xFF6B758A),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }

                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 9.dp, vertical = 4.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Brush.verticalGradient(listOf(Color(0xFFC8D0DE), Color(0xFFE3E8F0))))
                                    .border(1.dp, Color(0xFF9EA9BC), RoundedCornerShape(5.dp))
                                    .pointerInput(safeDur) {
                                        detectTapGestures { pos ->
                                            val f = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                            onSeekMs((f * safeDur).toLong())
                                        }
                                    }
                                    .pointerInput(safeDur) {
                                        detectHorizontalDragGestures { change, _ ->
                                            change.consume()
                                            val f = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                            onSeekMs((f * safeDur).toLong())
                                        }
                                    }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progressFrac)
                                        .fillMaxHeight()
                                        .background(Brush.verticalGradient(listOf(Color(0xFF66B9FF), Color(0xFF1A6FE8))))
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(formatDurationMs(positionMs), style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Bold), color = Color(0xFF2B3240))
                                Text("$trackIdx of ${queue.size.coerceAtLeast(1)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Bold), color = Color(0xFF5D667A))
                                Text("-${formatDurationMs((durationMs - positionMs).coerceAtLeast(0L))}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Bold), color = Color(0xFF2B3240))
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .size(wheelDiameter)
                        .clip(CircleShape)
                        .background(shell.wheelBg)
                        .border(2.2.dp, shell.wheelRing, CircleShape)
                        .padding(1.dp)
                        .border(1.6.dp, bezelInk, CircleShape)
                        .testTag("ipod_click_wheel")
                        .pointerInput(menuMode, volume, queue.size) {
                            detectDragGestures(
                                onDragStart = { off ->
                                    val cx = size.width / 2f
                                    val cy = size.height / 2f
                                    lastAngle = atan2(off.y - cy, off.x - cx)
                                    tickAccum = 0f
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val cx = size.width / 2f
                                    val cy = size.height / 2f
                                    val ang = atan2(change.position.y - cy, change.position.x - cx)
                                    var delta = ang - lastAngle
                                    if (delta > PI) delta -= (2f * PI).toFloat()
                                    if (delta < -PI) delta += (2f * PI).toFloat()
                                    lastAngle = ang
                                    tickAccum += delta

                                    if ((menuMode == "COVER_FLOW" || menuMode == "QUEUE_LIST") && queue.isNotEmpty()) {
                                        if (tickAccum > 0.26f) {
                                            wheelIndex = (wheelIndex + 1) % queue.size
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            tickAccum = 0f
                                        } else if (tickAccum < -0.26f) {
                                            wheelIndex = (wheelIndex - 1 + queue.size) % queue.size
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            tickAccum = 0f
                                        }
                                    } else {
                                        menuMode = "VOLUME"
                                        if (abs(tickAccum) > 0.16f) {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            tickAccum = 0f
                                        }
                                        onVolumeChange((volume + delta * 0.22f).coerceIn(0f, 1f))
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "MENU",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp,
                            letterSpacing = 1.sp
                        ),
                        color = shell.wheelInk,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                menuMode = when (menuMode) {
                                    "NOW_PLAYING" -> "COVER_FLOW"
                                    "COVER_FLOW" -> "QUEUE_LIST"
                                    "QUEUE_LIST" -> "SPECTRUM"
                                    "SPECTRUM" -> "VOLUME"
                                    else -> "NOW_PLAYING"
                                }
                            }
                    )
                    IconButton(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onPrev()
                        },
                        modifier = Modifier.align(Alignment.CenterStart).padding(start = 4.dp)
                    ) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = shell.wheelInk, modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onNext()
                        },
                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp)
                    ) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = shell.wheelInk, modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onTogglePlay()
                        },
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp)
                    ) {
                        Icon(
                            if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play Pause",
                            tint = shell.wheelInk,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(centerDiameter)
                            .clip(CircleShape)
                            .background(Brush.verticalGradient(listOf(shell.bot, shell.centerBg, shell.top)))
                            .border(2.dp, bezelInk, CircleShape)
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                if (menuMode == "COVER_FLOW" || menuMode == "QUEUE_LIST") {
                                    queue.getOrNull(wheelIndex)?.let { onSelectTrack(it) }
                                    menuMode = "NOW_PLAYING"
                                } else {
                                    menuMode = if (menuMode == "NOW_PLAYING") "SPECTRUM" else "NOW_PLAYING"
                                }
                            }
                    )
                }
            }
            }
        }
    }
}

// 6. pure audiophile hi-fi vinyl turntable (brushed platter + real grooves)

@Composable
private fun VinylTurntableSkin(
    track: TrackEntity?,
    isPlaying: Boolean,
    playbackSpeed: Float,
    positionMs: Long,
    durationMs: Long,
    envelope: SkinAudioEnvelope,
    reducedMotion: Boolean,
    activeLyricLine: String = "",
    onTogglePlay: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onSeekMs: (Long) -> Unit = {}
) {
    val tokens = LocalOrngTokens.current
    val activeSpin = rememberPersistentSpinAngle(
        isSpinning = isPlaying,
        reducedMotion = reducedMotion,
        degreesPerSecond = 112f * playbackSpeed.coerceIn(0.5f, 2f)
    )
    val playFrac = (positionMs.toFloat() / durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
    val tonearmAngle by animateFloatAsState(
        targetValue = if (isPlaying) 21f + playFrac * 15f else 3f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessLow),
        label = "audiophile_tonearm"
    )
    val sleevePop by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f + envelope.beat * 0.022f else 0.988f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 420f),
        label = "vinyl_sleeve_pop"
    )
    var useAlbumColorVinyl by AlbumVinylColorCache.useAlbumMatchedColor
    var oversizedMode by AlbumVinylColorCache.oversizedPictureDisc
    val albumVinylColor = rememberAlbumVinylPressingColor(track)

    FullscreenSkinPlate(containerColor = tokens.palette.surface) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Spacious Single-Row Vinyl Controls: Mode Toggle + Color/Black LP + 33 / 45 / 78 RPM
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (isPlaying) Color(0xFFCCFF00) else Color(0xFF6B655B))
                            .border(1.5.dp, tokens.palette.borderColor, CircleShape)
                    )
                    // 1-Tap Stage Mode Switch: SLEEVE (Classic Sleeve + Disc) vs FULL ART (Oversized Picture-Disc)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (oversizedMode) Color(0xFFCCFF00) else Color(0xFF111111))
                            .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                            .bouncyClick { oversizedMode = !oversizedMode }
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (oversizedMode) "FULL ART" else "SLEEVE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.5.sp
                            ),
                            color = if (oversizedMode) Color(0xFF111111) else Color(0xFFCCFF00),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!oversizedMode) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (useAlbumColorVinyl) albumVinylColor else Color(0xFF111111))
                                .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                .bouncyClick { useAlbumColorVinyl = !useAlbumColorVinyl }
                                .padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(if (useAlbumColorVinyl) Color(0xFFFFFBF0) else albumVinylColor)
                                    .border(1.2.dp, Color(0xFF111111), CircleShape)
                            )
                            Text(
                                text = if (useAlbumColorVinyl) "COLOR" else "BLACK",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.5.sp
                                ),
                                color = if (useAlbumColorVinyl) {
                                    AlbumArtPastelExtractor.ensureReadableInk(Color(0xFF111111), albumVinylColor)
                                } else {
                                    Color(0xFFCCFF00)
                                },
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf(
                        Triple("33", playbackSpeed in 0.92f..1.08f, 1.0f),
                        Triple("45", playbackSpeed in 1.25f..1.48f, 1.35f),
                        Triple("78", playbackSpeed > 1.55f, 1.65f)
                    ).forEachIndexed { idx, (lbl, sel, spd) ->
                        val activeBg = when (idx) {
                            0 -> Color(0xFFCCFF00)
                            1 -> Color(0xFFFFD84D)
                            else -> Color(0xFFFF9DE2)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) activeBg else tokens.palette.surface2)
                                .border(2.dp, if (sel) Color(0xFF111111) else tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                .bouncyClick { onSpeedChange(spd) }
                                .padding(horizontal = 9.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp
                                ),
                                color = if (sel) Color(0xFF111111) else tokens.palette.ink,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (oversizedMode) {
                val vCtx = LocalContext.current
                LaunchedEffect(Unit) {
                    com.example.orng.ui.studio.BounzeHardwareStageSettings.ensureLoaded(vCtx)
                }
                var showPressingPicker by remember { mutableStateOf(false) }
                val washBg = androidx.compose.ui.graphics.lerp(
                    if (tokens.palette.isDark) Color(0xFF0E1017) else Color(0xFFF3EFE4),
                    albumVinylColor,
                    if (tokens.palette.isDark) 0.24f else 0.16f
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(332.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(washBg)
                            .border(2.4.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
                            .clickable { onTogglePlay() }
                    ) {
                        com.example.orng.ui.studio.VinylArtwork(
                            artwork = track?.artUri?.takeIf { it.isNotBlank() },
                            isPlaying = isPlaying,
                            shown = { playFrac },
                            modifier = Modifier.fillMaxSize(),
                            trackKey = track?.id ?: "default_vinyl",
                            palette = albumVinylColor,
                            showArm = true,
                            landscape = false,
                            wholeDisc = true,
                            durationMs = durationMs,
                            onSeekFraction = { frac ->
                                if (durationMs > 0L) onSeekMs((frac * durationMs).toLong())
                            },
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (showPressingPicker) Color(0xFFCCFF00) else Color(0xE611131B))
                                .border(1.8.dp, if (showPressingPicker) Color(0xFF111114) else Color(0xFFCCFF00), RoundedCornerShape(10.dp))
                                .clickable { showPressingPicker = !showPressingPicker }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = if (showPressingPicker) "HIDE WAX" else "16 WAX PRESSINGS",
                                color = if (showPressingPicker) Color(0xFF111114) else Color(0xFFCCFF00),
                                fontFamily = tokens.monoFont,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (showPressingPicker) {
                        com.example.orng.ui.studio.BounzeVinylPressingCustomizerStrip(
                            context = vCtx,
                            artwork = track?.artUri?.takeIf { it.isNotBlank() },
                            paletteColor = albumVinylColor
                        )
                    }
                }
            } else {
                // Restored Beloved Classic Audiophile Turntable: Peeking Square Album Sleeve + Spinning 180g/Color LP + S-Shaped Tonearm
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(276.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (tokens.palette.isDark) Color(0xFF15171F) else Color(0xFFF3EFE4))
                        .border(2.6.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
                        .padding(horizontal = 8.dp)
                        .bouncyClick { onTogglePlay() },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val pad = 12.dp.toPx()
                        val screwR = 3.2.dp.toPx()
                        val corners = listOf(
                            Offset(pad, pad),
                            Offset(size.width - pad, pad),
                            Offset(pad, size.height - pad),
                            Offset(size.width - pad, size.height - pad)
                        )
                        corners.forEach { pt ->
                            drawCircle(Color(0xFF111111), radius = screwR, center = pt)
                            drawCircle(Color(0xFFD6CFC2), radius = screwR * 0.45f, center = pt)
                        }
                    }

                    val discSize = minOf(maxWidth * 0.59f, maxHeight * 0.90f)
                    val sleeveSize = discSize * 0.92f
                    val assemblyWidth = minOf(maxWidth, discSize * 1.56f)

                    Box(
                        modifier = Modifier
                            .width(assemblyWidth)
                            .height(discSize),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .requiredSize(discSize)
                                .aspectRatio(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val r = size.minDimension * 0.495f
                                val c = Offset(size.width * 0.5f, size.height * 0.5f)
                                drawCircle(Color(0x38000000), radius = r * 0.985f, center = Offset(c.x + 3.dp.toPx(), c.y + 4.dp.toPx()))
                                drawStudioVinylDisc(
                                    center = c,
                                    radius = r * 0.985f,
                                    spinDeg = activeSpin,
                                    useAlbumColor = useAlbumColorVinyl,
                                    albumVinylColor = albumVinylColor,
                                    labelRingColor = if (useAlbumColorVinyl) Color(0xFFFFFBF0) else albumVinylColor
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .requiredSize(discSize * 0.37f)
                                    .aspectRatio(1f)
                                    .graphicsLayer { rotationZ = activeSpin }
                                    .clip(CircleShape)
                                    .border(2.2.dp, Color(0xFFFAF3EA), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                GenerativeAlbumCover(
                                    track = track,
                                    size = discSize * 0.37f,
                                    cornerRadius = discSize * 0.37f,
                                    showBorder = false,
                                    modifier = Modifier.requiredSize(discSize * 0.37f).aspectRatio(1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(13.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFEAE5DA))
                                        .border(2.dp, Color(0xFF141317), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(4.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF141317))
                                    )
                                }
                            }
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val r = size.minDimension * 0.48f
                                val pivot = Offset(size.width * 0.93f, size.height * 0.14f)
                                // Machined gimbal pedestal + knurled anti-skate ring
                                drawCircle(Color(0x55000000), radius = 19f, center = pivot + Offset(3f, 4f))
                                drawCircle(
                                    brush = Brush.sweepGradient(
                                        listOf(Color(0xFF2B2E38), Color(0xFF94A3B8), Color(0xFF1A1C22), Color(0xFFCBD5E1), Color(0xFF2B2E38)),
                                        center = pivot
                                    ),
                                    radius = 17.5f,
                                    center = pivot
                                )
                                drawCircle(Color(0xFF111111), radius = 13.5f, center = pivot)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        listOf(Color(0xFFFFFFFF), Color(0xFFDAD5C9), Color(0xFF64748B)),
                                        center = pivot - Offset(2.5f, 2.5f),
                                        radius = 12f
                                    ),
                                    radius = 11.2f,
                                    center = pivot
                                )
                                drawCircle(Color(0xFF111111), radius = 4.6f, center = pivot)
                                // Floating 3D tonearm cast shadow onto vinyl surface
                                rotate(tonearmAngle, pivot = pivot) {
                                    val sOff = Offset(5.5f, 7.5f)
                                    val elbow = Offset(pivot.x - r * 0.08f, pivot.y + r * 0.54f)
                                    val tip = Offset(pivot.x - r * 0.33f, pivot.y + r * 0.89f)
                                    drawLine(Color(0x40000000), pivot + sOff, elbow + sOff, strokeWidth = 9.5f, cap = StrokeCap.Round)
                                    drawLine(Color(0x40000000), elbow + sOff, tip + sOff, strokeWidth = 8.0f, cap = StrokeCap.Round)
                                    drawRoundRect(
                                        color = Color(0x45000000),
                                        topLeft = Offset(tip.x - 11f, tip.y - 7f) + sOff,
                                        size = Size(23f, 16f),
                                        cornerRadius = CornerRadius(4f, 4f)
                                    )
                                }
                                rotate(tonearmAngle, pivot = pivot) {
                                    val counterTop = Offset(pivot.x + r * 0.04f, pivot.y - r * 0.19f)
                                    val elbow = Offset(pivot.x - r * 0.08f, pivot.y + r * 0.54f)
                                    val tip = Offset(pivot.x - r * 0.33f, pivot.y + r * 0.89f)
                                    // Knurled tungsten counterweight + brass tracking gauge collar
                                    drawLine(Color(0xFF1E2028), counterTop, pivot, strokeWidth = 12.5f, cap = StrokeCap.Round)
                                    drawLine(Color(0xFFE5C97B), Offset(pivot.x + r * 0.02f, pivot.y - r * 0.10f), pivot, strokeWidth = 12.2f, cap = StrokeCap.Butt)
                                    drawLine(Color(0x88FFFFFF), Offset(pivot.x + r * 0.025f, pivot.y - r * 0.16f), Offset(pivot.x + r * 0.005f, pivot.y - r * 0.03f), strokeWidth = 2.2f, cap = StrokeCap.Round)
                                    // Chrome S-tube + specular highlight edge
                                    drawLine(Color(0xFF111111), pivot, elbow, strokeWidth = 8.4f, cap = StrokeCap.Round)
                                    drawLine(Color(0xFFE8E4D9), pivot, elbow, strokeWidth = 5.4f, cap = StrokeCap.Round)
                                    drawLine(Color(0xCCFFFFFF), pivot + Offset(-1.2f, 0f), elbow + Offset(-1.2f, 0f), strokeWidth = 1.6f, cap = StrokeCap.Round)
                                    drawLine(Color(0xFF111111), elbow, tip, strokeWidth = 7.0f, cap = StrokeCap.Round)
                                    drawLine(Color(0xFFE8E4D9), elbow, tip, strokeWidth = 4.2f, cap = StrokeCap.Round)
                                    drawLine(Color(0xCCFFFFFF), elbow + Offset(-1f, 0f), tip + Offset(-1f, 0f), strokeWidth = 1.4f, cap = StrokeCap.Round)
                                    // Finger lift lever + machined headshell + ruby tracking LED
                                    drawLine(
                                        Color(0xFFE2E8F0),
                                        Offset(tip.x + 4f, tip.y - 2f),
                                        Offset(tip.x + 16f, tip.y - 8.5f),
                                        strokeWidth = 2.8f,
                                        cap = StrokeCap.Round
                                    )
                                    drawRoundRect(
                                        color = Color(0xFF111111),
                                        topLeft = Offset(tip.x - 11.5f, tip.y - 7.5f),
                                        size = Size(23f, 16f),
                                        cornerRadius = CornerRadius(4f, 4f)
                                    )
                                    drawRoundRect(
                                        color = if (isPlaying) Color(0xFFFFC300) else Color(0xFFFF6B57),
                                        topLeft = Offset(tip.x - 8.5f, tip.y - 4.5f),
                                        size = Size(17f, 10f),
                                        cornerRadius = CornerRadius(3f, 3f)
                                    )
                                    if (isPlaying) {
                                        drawCircle(Color(0x70CCFF00), radius = 7.5f, center = Offset(tip.x - 4f, tip.y + 7f))
                                        drawCircle(Color(0xFFCCFF00), radius = 2.6f, center = Offset(tip.x - 4f, tip.y + 7f))
                                    }
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = 4.dp)
                                .size(sleeveSize)
                                .graphicsLayer {
                                    scaleX = sleevePop
                                    scaleY = sleevePop
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .offset(x = 5.dp, y = 5.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF111111))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                            ) {
                                GenerativeAlbumCover(
                                    track = track,
                                    size = sleeveSize,
                                    cornerRadius = 10.dp,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }

            // Synced Live Lyrics Bar right beneath the Vinyl Stage
            if (activeLyricLine.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF111111))
                        .border(2.2.dp, Color(0xFFCCFF00), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(16.dp))
                    Text(
                        text = activeLyricLine,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            BrutalMillimeterFader(
                label = "ANALOG TEMPO CONTROL",
                valueText = String.format(Locale.US, "%.2fx", playbackSpeed),
                value = playbackSpeed.coerceIn(0.5f, 1.8f),
                valueRange = 0.5f..1.8f,
                onValueChange = onSpeedChange,
                accentColor = Color(0xFFCCFF00)
            )
        }
    }
}

// 7. translucent cassette deck (4 shell colors + live spool mass + VU)

@Composable
private fun CassetteDeckSkin(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    envelope: SkinAudioEnvelope,
    reducedMotion: Boolean,
    onTogglePlay: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onRewind: () -> Unit,
    onFastForward: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    var photorealStudioMode by remember { mutableStateOf(false) }
    if (photorealStudioMode) {
        Box(modifier = Modifier.fillMaxSize()) {
            com.example.orng.ui.studio.BounzePhotorealCassetteStage(
                track = track,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                leftVu = envelope.bass.coerceIn(0.08f, 1f),
                rightVu = envelope.mid.coerceIn(0.08f, 1f),
                reducedMotion = reducedMotion,
                onTogglePlay = onTogglePlay,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xD8111319))
                    .border(1.4.dp, Color(0xFFCCFF00), RoundedCornerShape(8.dp))
                    .clickable { photorealStudioMode = false }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text("CLASSIC", color = Color(0xFFCCFF00), fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
        }
        return
    }
    var shellIdx by remember { mutableIntStateOf(0) }
    val safeDur = durationMs.coerceAtLeast(1L)
    val frac = (positionMs.toFloat() / safeDur).coerceIn(0f, 1f)
    val tapeCounter = String.format(Locale.US, "%03d", ((positionMs / 1000L) % 1000L).toInt())
    val reelAngle = rememberPersistentSpinAngle(
        isSpinning = isPlaying,
        reducedMotion = reducedMotion,
        degreesPerSecond = 175f
    )
    val seed = AlbumArtPastelExtractor.hexToColor(track?.artSeedColorHex ?: "#7CD4FF", tokens.palette.accent2)
    val shellSpecs = remember(seed) {
        listOf(
            Triple("METAL-IV", listOf(Color(0xFF3E4452), Color(0xFF1F232D), Color(0xFF11131A)), Color(0xFFCCFF00)),
            Triple("TITANIUM", listOf(Color(0xFFDCE2EC), Color(0xFFA7B1C2), Color(0xFF647084)), Color(0xFF111114)),
            Triple("CLEAR LIME", listOf(Color(0xFF2B3B1E), Color(0xFF182214), Color(0xFF0E140C)), Color(0xFFCCFF00)),
            Triple("STUDIO SEED", listOf(seed.copy(alpha = 0.85f), Color(0xFF1E222E), Color(0xFF11131A)), Color(0xFFFFE66D))
        )
    }
    val (shellName, shellColors, shellAccent) = shellSpecs[shellIdx % shellSpecs.size]

    // FULLSCREEN OVERSIZED CASSETTE DECK (dramatic hardware presence just like the Oversized Vinyl!)
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(seed.copy(alpha = 0.35f), Color(0xFF12141B), Color(0xFF0A0B0F))))
            .clickable { onTogglePlay() }
    ) {
        val deckW = (maxWidth * 1.16f).coerceAtLeast(320.dp)
        val deckH = (maxHeight * 0.78f).coerceIn(220.dp, 310.dp)

        // Cast drop shadow under angled oversized cassette
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = (-18).dp, y = 10.dp)
                .width(deckW)
                .height(deckH)
                .rotate(-4.5f)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xB8030407))
        )

        // Precision-Molded Brushed Metal & Smoked Acrylic Type-IV Cassette Shell
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = (-26).dp, y = 0.dp)
                .width(deckW)
                .height(deckH)
                .rotate(-4.5f)
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.linearGradient(shellColors))
                .border(2.6.dp, Color(0x88E2E8F0), RoundedCornerShape(22.dp))
        ) {
            // Brushed aluminum micro-lines + 5 machined recessed Phillips corner screws + magnetic bridge details
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                // Subtle brushed metal highlight streaks
                drawRect(
                    brush = Brush.linearGradient(
                        0.0f to Color.White.copy(alpha = 0.16f),
                        0.32f to Color.Transparent,
                        0.68f to Color.White.copy(alpha = 0.08f),
                        1.0f to Color.Black.copy(alpha = 0.25f)
                    )
                )
                // Inner molded shell recess border
                drawRoundRect(
                    color = Color(0x45FFFFFF),
                    topLeft = Offset(8.dp.toPx(), 8.dp.toPx()),
                    size = Size(w - 16.dp.toPx(), h - 16.dp.toPx()),
                    cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                    style = Stroke(width = 1.4.dp.toPx())
                )
                // 5 realistic machined stainless-steel Phillips screws
                val ins = 16.dp.toPx()
                val sr = 5.2.dp.toPx()
                val screws = listOf(
                    Offset(ins, ins), Offset(w - ins, ins),
                    Offset(ins, h - ins), Offset(w - ins, h - ins),
                    Offset(w * 0.50f, h - ins * 0.85f)
                )
                screws.forEach { pt ->
                    drawCircle(Color(0xAA07080B), sr + 1.5f, pt + Offset(1f, 1.2f))
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0xFFFFFFFF), Color(0xFF94A3B8), Color(0xFF334155)), center = pt - Offset(1.5f, 1.5f), radius = sr * 1.4f),
                        radius = sr,
                        center = pt
                    )
                    drawLine(Color(0xFF1E293B), pt - Offset(sr * 0.55f, 0f), pt + Offset(sr * 0.55f, 0f), strokeWidth = 1.6f)
                    drawLine(Color(0xFF1E293B), pt - Offset(0f, sr * 0.55f), pt + Offset(0f, sr * 0.55f), strokeWidth = 1.6f)
                }
            }

            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 34.dp, end = 22.dp, top = 16.dp, bottom = 14.dp)
            ) {
                // Upper Textured J-Card Album Art Label (tap to cycle all 4 shell finishes!)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(Color(0xFFFAF6EC))
                        .border(2.dp, Color(0xFF111114), RoundedCornerShape(11.dp))
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            shellIdx = (shellIdx + 1) % shellSpecs.size
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    GenerativeAlbumCover(track = track, size = 46.dp, cornerRadius = 7.dp)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("SIDE A | C-90 $shellName", color = Color(0xFF475569), fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                            Text("CNT $tapeCounter", color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                        }
                        Text(
                            text = track?.title ?: "CASSETTE MASTER",
                            color = Color(0xFF111114),
                            fontFamily = tokens.displayFont,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                        Text(
                            text = track?.artist ?: "BOUNZE! ANALOG",
                            color = Color(0xFF334155),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                    }
                }

                // Deep Smoked Acrylic Central Window with Dynamic Ferric Tape Spools & Spinning 6-Tooth Chrome Hubs
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 10.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF0A0C12))
                        .border(2.dp, Color(0x88CBD5E1), RoundedCornerShape(14.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val leftC = Offset(w * 0.27f, h * 0.50f)
                        val rightC = Offset(w * 0.73f, h * 0.50f)
                        val hubR = minOf(w * 0.135f, h * 0.34f)
                        val leftPackR = hubR * (1.28f + (1f - frac) * 0.62f)
                        val rightPackR = hubR * (1.28f + frac * 0.62f)

                        // Precision ferric-oxide tape path across twin brass guide rollers & central copper magnetic head
                        val guideY = h * 0.86f
                        val leftGuide = Offset(w * 0.14f, guideY)
                        val rightGuide = Offset(w * 0.86f, guideY)
                        val headCenter = Offset(w * 0.50f, h * 0.88f)
                        drawLine(Color(0xFF3E2416), Offset(leftC.x - leftPackR * 0.65f, leftC.y + leftPackR * 0.65f), leftGuide, strokeWidth = 3.0f)
                        drawLine(Color(0xFF4B2B1A), leftGuide, rightGuide, strokeWidth = 3.4f)
                        drawLine(Color(0xFF3E2416), Offset(rightC.x + rightPackR * 0.65f, rightC.y + rightPackR * 0.65f), rightGuide, strokeWidth = 3.0f)
                        // Twin machined brass guide rollers
                        listOf(leftGuide, rightGuide).forEach { gp ->
                            drawCircle(Color(0xFFD4AF37), 5.5f, gp)
                            drawCircle(Color(0xFF111114), 2.2f, gp)
                        }
                        // Central magnetic read head block + copper coil gleam + felt pressure pad
                        drawRoundRect(
                            color = Color(0xFF64748B),
                            topLeft = Offset(headCenter.x - 16f, headCenter.y - 6f),
                            size = Size(32f, 12f),
                            cornerRadius = CornerRadius(3f, 3f)
                        )
                        drawRect(color = Color(0xFFD97706), topLeft = Offset(headCenter.x - 8f, headCenter.y - 3f), size = Size(16f, 6f))
                        // Subtle acrylic window diagonal glass sheen
                        drawLine(
                            color = Color.White.copy(alpha = 0.09f),
                            start = Offset(w * 0.08f, h * 0.05f),
                            end = Offset(w * 0.34f, h * 0.95f),
                            strokeWidth = 18.dp.toPx()
                        )

                        fun drawTapeSpool(center: Offset, packR: Float, deg: Float) {
                            // Ferric oxide tape roll with subtle concentric sheen
                            drawCircle(Color(0xFF2E1C13), packR, center)
                            drawCircle(Color(0xFF4A2E20), packR * 0.86f, center, style = Stroke(1.4f))
                            drawCircle(Color(0xFF1A0F0A), packR, center, style = Stroke(2.2f))
                            // Machined white/chrome cassette drive hub
                            drawCircle(
                                brush = Brush.sweepGradient(listOf(Color(0xFFF8FAFC), Color(0xFF94A3B8), Color(0xFFFFFFFF), Color(0xFF64748B), Color(0xFFF8FAFC)), center = center),
                                radius = hubR,
                                center = center
                            )
                            drawCircle(Color(0xFF0D1017), hubR * 0.58f, center)
                            // 6 precision drive teeth rotating live
                            rotate(deg, pivot = center) {
                                for (k in 0 until 6) {
                                    val rad = k * 60.0 * PI / 180.0
                                    drawLine(
                                        Color(0xFFF8FAFC),
                                        Offset(center.x + (hubR * 0.34f * cos(rad)).toFloat(), center.y + (hubR * 0.34f * sin(rad)).toFloat()),
                                        Offset(center.x + (hubR * 0.64f * cos(rad)).toFloat(), center.y + (hubR * 0.64f * sin(rad)).toFloat()),
                                        strokeWidth = 3.2f,
                                        cap = StrokeCap.Round
                                    )
                                }
                            }
                        }

                        drawTapeSpool(leftC, leftPackR, -reelAngle)
                        drawTapeSpool(rightC, rightPackR, -reelAngle * 1.08f + 22f)

                        // Center window measurement gauge ticks
                        for (t in 0..8) {
                            val tx = w * 0.38f + (t / 8f) * (w * 0.24f)
                            drawLine(Color(0x88E2E8F0), Offset(tx, h * 0.42f), Offset(tx, h * 0.58f), strokeWidth = if (t % 4 == 0) 2f else 1f)
                        }

                        // Realistic diagonal acrylic glass glare streak
                        val glare = Path().apply {
                            moveTo(w * 0.08f, 0f); lineTo(w * 0.36f, 0f); lineTo(w * 0.16f, h); lineTo(0f, h); close()
                        }
                        drawPath(glare, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.14f), Color.Transparent)))
                    }
                }

                // Bottom Authentic Trapezoidal Magnetic Tape-Head Bridge (Dual Chrome Capstan Holes + Guide Pins + Copper-Spring Felt Pressure Pad!)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF2D3342), Color(0xFF151822))))
                        .border(1.6.dp, Color(0x66E2E8F0), RoundedCornerShape(9.dp))
                        .padding(horizontal = 10.dp)
                ) {
                    // Left capstan + guide pin holes
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(12.dp).clip(CircleShape).background(Color(0xFF0A0C10)).border(1.8.dp, Color(0xFFCBD5E1), CircleShape))
                        Box(Modifier.size(7.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF0A0C10)).border(1.2.dp, Color(0xFF94A3B8), RoundedCornerShape(2.dp)))
                    }
                    // Center Magnetic Head Aperture with Copper Leaf Spring + Felt Pressure Pad & Interactive REW/PLAY/FF
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("REW", color = Color(0xFFE2E8F0), fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black, modifier = Modifier.clickable(onClick = onRewind), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Box(
                                modifier = Modifier
                                    .width(34.dp)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color(0xFFD97706))
                                    .border(1.dp, Color(0xFFFDE68A), RoundedCornerShape(2.dp))
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(shellAccent)
                                    .padding(horizontal = 7.dp, vertical = 1.5.dp)
                                    .clickable(onClick = onTogglePlay)
                            ) {
                                Text(if (isPlaying) "PLAY" else "STOP", color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 7.5.sp, fontWeight = FontWeight.Black)
                            }
                        }
                        Text("FF", color = Color(0xFFE2E8F0), fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black, modifier = Modifier.clickable(onClick = onFastForward))
                    }
                    // Right guide pin + capstan holes
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(7.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF0A0C10)).border(1.2.dp, Color(0xFF94A3B8), RoundedCornerShape(2.dp)))
                        Box(Modifier.size(12.dp).clip(CircleShape).background(Color(0xFF0A0C10)).border(1.8.dp, Color(0xFFCBD5E1), CircleShape))
                    }
                }
            }
        }

        // Top-Left Interactive Shell Finish Switch Pill
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 14.dp, top = 12.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xE614161E))
                .border(1.8.dp, Color(0x88E2E8F0), RoundedCornerShape(10.dp))
                .clickable {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    shellIdx = (shellIdx + 1) % shellSpecs.size
                }
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(shellName, color = Color(0xFFCCFF00), fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
        }
    }
}

// 8. portable cd discman (3D hinged lid + live laser tracking)

@Composable
private fun CdDiscmanSkin(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    envelope: SkinAudioEnvelope,
    reducedMotion: Boolean,
    onTogglePlay: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    var photorealStudioMode by remember { mutableStateOf(false) }
    if (photorealStudioMode) {
        Box(modifier = Modifier.fillMaxSize()) {
            com.example.orng.ui.studio.BounzePhotorealCdDiscmanStage(
                track = track,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                reducedMotion = reducedMotion,
                onTogglePlay = onTogglePlay,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xD8111319))
                    .border(1.4.dp, Color(0xFFCCFF00), RoundedCornerShape(8.dp))
                    .clickable { photorealStudioMode = false }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text("CLASSIC", color = Color(0xFFCCFF00), fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
        }
        return
    }
    var lidOpen by remember { mutableStateOf(false) }
    var espEnabled by remember { mutableStateOf(true) }
    val activeDeg = rememberPersistentSpinAngle(
        isSpinning = isPlaying && !lidOpen,
        reducedMotion = reducedMotion,
        degreesPerSecond = 145f
    )
    val playFrac = (positionMs.toFloat() / durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
    val lidRotationX by animateFloatAsState(
        targetValue = if (lidOpen) -52f else 0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessLow),
        label = "cd_lid_hinge"
    )
    val laserPulse by animateFloatAsState(
        targetValue = if (isPlaying && !lidOpen) 0.55f + envelope.beat * 0.45f else 0.18f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "cd_laser_pulse"
    )

    // FULLSCREEN OVERSIZED BRUSHED-TITANIUM CD DISCMAN
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(Color(0xFF282D38), Color(0xFF151820), Color(0xFF0A0B0F))))
    ) {
        val discSize = (minOf(maxWidth, maxHeight) * 1.06f).coerceAtLeast(250.dp)
        val leftOff = -(discSize * 0.16f)

        // Brushed Titanium Outer Clamshell Rim
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = leftOff - 8.dp)
                .requiredSize(discSize + 24.dp)
                .aspectRatio(1f)
                .clip(CircleShape)
                .background(
                    Brush.sweepGradient(
                        listOf(Color(0xFFE2E8F0), Color(0xFF64748B), Color(0xFFF8FAFC), Color(0xFF475569), Color(0xFFE2E8F0))
                    )
                )
                .border(2.4.dp, Color(0xFF0F172A), CircleShape)
        )

        // Optical Laser Sled & Dark Disc Tray Bay
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = leftOff)
                .requiredSize(discSize + 8.dp)
                .aspectRatio(1f)
                .clip(CircleShape)
                .background(Color(0xFF0B0D13))
                .border(2.dp, Color(0xFF1E293B), CircleShape)
        ) {
            // Spinning 1:1 Compact Disc with Album Art Print + Iridescent Optical Refraction + Stainless Spindle Clamp
            Box(
                modifier = Modifier
                    .requiredSize(discSize)
                    .aspectRatio(1f)
                    .graphicsLayer {
                        rotationZ = activeDeg
                        rotationX = lidRotationX * 0.35f
                        cameraDistance = 14f * density
                    }
                    .clip(CircleShape)
                    .background(Color(0xFF161922))
                    .border(2.dp, Color(0xAAE2E8F0), CircleShape)
                    .clickable { onTogglePlay() }
            ) {
                if (!track?.artUri.isNullOrBlank()) {
                    AsyncImage(model = track?.artUri, contentDescription = track?.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val r = size.minDimension * 0.5f
                    // Concentric microscopic polycarbonate optical data grooves
                    for (ring in 1..22) {
                        val frac = 0.33f + (ring / 22f) * 0.64f
                        drawCircle(
                            color = if (ring % 4 == 0) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.10f),
                            radius = r * frac,
                            center = c,
                            style = Stroke(width = 0.9f)
                        )
                    }
                    // Realistic prismatic CD rainbow diffraction bands + radial mirror specular gleam
                    drawCircle(
                        brush = Brush.sweepGradient(
                            0.00f to Color.Transparent,
                            0.12f to Color(0x527CD4FF),
                            0.22f to Color(0x52FF9DE2),
                            0.32f to Color(0x52CCFF00),
                            0.42f to Color(0x36FFFFFF),
                            0.50f to Color.Transparent,
                            0.62f to Color(0x457CD4FF),
                            0.72f to Color(0x45FF9DE2),
                            0.82f to Color(0x36FFFFFF),
                            1.00f to Color.Transparent,
                            center = c
                        ),
                        radius = r,
                        center = c
                    )
                    // Translucent inner polycarbonate mirror band + 3-ball stainless clamping hub
                    drawCircle(Color(0xB8E2E8F0), r * 0.30f, c)
                    drawCircle(Color(0xFF94A3B8), r * 0.30f, c, style = Stroke(2.2f))
                    drawCircle(Color(0xFF1E293B), r * 0.20f, c)
                    drawCircle(
                        brush = Brush.sweepGradient(listOf(Color(0xFFF8FAFC), Color(0xFF475569), Color(0xFFFFFFFF), Color(0xFF334155), Color(0xFFF8FAFC)), center = c),
                        radius = r * 0.14f,
                        center = c
                    )
                    for (k in 0..2) {
                        val a = k * 120.0 * PI / 180.0
                        drawCircle(Color(0xFFF8FAFC), r * 0.024f, Offset(c.x + (r * 0.105f * cos(a)).toFloat(), c.y + (r * 0.105f * sin(a)).toFloat()))
                    }
                    drawCircle(Color(0xFF0A0C12), r * 0.055f, c)
                }
            }
        }

        // Right-Side Twin Parallel Chrome Laser Guide Rails & Machined Optical Sled Carriage
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val railX = w * 0.87f
            val railTop = h * 0.22f
            val railBot = h * 0.78f
            // Twin brushed steel sled guide rails
            drawLine(Color(0xFF475569), Offset(railX - 5.dp.toPx(), railTop), Offset(railX - 5.dp.toPx(), railBot), strokeWidth = 3.5f, cap = StrokeCap.Round)
            drawLine(Color(0xFFCBD5E1), Offset(railX - 5.dp.toPx(), railTop), Offset(railX - 5.dp.toPx(), railBot), strokeWidth = 1.4f, cap = StrokeCap.Round)
            drawLine(Color(0xFF64748B), Offset(railX + 5.dp.toPx(), railTop), Offset(railX + 5.dp.toPx(), railBot), strokeWidth = 4.5f, cap = StrokeCap.Round)
            drawLine(Color(0xFFF1F5F9), Offset(railX + 5.dp.toPx(), railTop), Offset(railX + 5.dp.toPx(), railBot), strokeWidth = 1.6f, cap = StrokeCap.Round)
            val headY = railTop + (railBot - railTop) * playFrac
            // Brushed aluminum laser pickup carriage block
            drawRoundRect(
                color = Color(0xFF1E293B),
                topLeft = Offset(railX - 12.dp.toPx(), headY - 11.dp.toPx()),
                size = Size(24.dp.toPx(), 22.dp.toPx()),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
            )
            drawRoundRect(
                color = Color(0xFF94A3B8),
                topLeft = Offset(railX - 12.dp.toPx(), headY - 11.dp.toPx()),
                size = Size(24.dp.toPx(), 22.dp.toPx()),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                style = Stroke(1.6f)
            )
            drawCircle(Color(0xFF00E5FF).copy(alpha = laserPulse * 0.50f), 17.dp.toPx(), Offset(railX, headY))
            drawCircle(Color(0xFF0B1120), 6.5.dp.toPx(), Offset(railX, headY))
            drawCircle(Color(0xFF00E5FF), 4.2.dp.toPx(), Offset(railX, headY))
            drawCircle(Color.White, 1.8.dp.toPx(), Offset(railX - 1.dp.toPx(), headY - 1.dp.toPx()))
        }

        // Top Interactive Controls (LID OPEN / ESP 45S preserved 100%!)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 14.dp, top = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (lidOpen) Color(0xFFFFD84D) else Color(0xE614161E))
                    .border(1.8.dp, Color(0x88E2E8F0), RoundedCornerShape(10.dp))
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        lidOpen = !lidOpen
                    }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(if (lidOpen) "LID OPEN" else "CD-DA", color = if (lidOpen) Color(0xFF111114) else Color(0xFF7CD4FF), fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (espEnabled) Color(0xFFCCFF00) else Color(0xE614161E))
                    .border(1.8.dp, Color(0x88E2E8F0), RoundedCornerShape(10.dp))
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        espEnabled = !espEnabled
                    }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(if (espEnabled) "ESP 45S" else "DIRECT", color = if (espEnabled) Color(0xFF111114) else Color.White, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

// 9. hi-md minidisc skin (sliding shutter + live oled spectrum)

@Composable
private fun MiniDiscSkin(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    envelope: SkinAudioEnvelope,
    onTogglePlay: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    var photorealStudioMode by remember { mutableStateOf(false) }
    if (photorealStudioMode) {
        Box(modifier = Modifier.fillMaxSize()) {
            com.example.orng.ui.studio.BounzePhotorealMiniDiscStage(
                track = track,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                reducedMotion = false,
                onTogglePlay = onTogglePlay,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xD8111319))
                    .border(1.4.dp, Color(0xFFCCFF00), RoundedCornerShape(8.dp))
                    .clickable { photorealStudioMode = false }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text("CLASSIC", color = Color(0xFFCCFF00), fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
        }
        return
    }
    var shutterOpen by remember { mutableStateOf(true) }
    val activeDeg = rememberPersistentSpinAngle(
        isSpinning = isPlaying,
        reducedMotion = false,
        degreesPerSecond = 165f
    )
    val shutterSlide by animateFloatAsState(
        targetValue = if (shutterOpen) 0.56f else 0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "md_shutter_slide"
    )

    // FULLSCREEN OVERSIZED SONY HI-MD MAGNESIUM-ALLOY MINIDISC
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(Color(0xFF1E2D38), Color(0xFF111620), Color(0xFF0A0B0F))))
    ) {
        val caddySide = (minOf(maxWidth, maxHeight) * 0.90f).coerceAtLeast(240.dp)

        // Cast drop shadow under MD cartridge
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(x = 6.dp, y = 8.dp)
                .size(caddySide)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xAA030508))
        )

        // Translucent Smoked-Cyan & Brushed-Magnesium MiniDisc Caddy
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(caddySide)
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF283B4A), Color(0xFF161E29), Color(0xFF232C3C))))
                .border(2.6.dp, Color(0x99CBD5E1), RoundedCornerShape(22.dp))
                .padding(14.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxSize()
            ) {
                // Left Printed Album Art MD Sticker
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0D1117))
                        .border(1.8.dp, Color(0x55E2E8F0), RoundedCornerShape(12.dp))
                        .clickable { onTogglePlay() }
                        .padding(8.dp)
                ) {
                    Text("HI-MD | 80", color = Color(0xFF7CD4FF), fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 6.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .border(1.4.dp, Color(0x66FFFFFF), RoundedCornerShape(9.dp))
                    ) {
                        if (!track?.artUri.isNullOrBlank()) {
                            AsyncImage(model = track?.artUri, contentDescription = track?.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        }
                    }
                    Text(track?.title ?: "MINIDISC", color = Color.White, fontFamily = tokens.displayFont, fontSize = 11.5.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                }

                // Right Magneto-Optical Bay + Interactive Sliding Brushed-Aluminum Shutter!
                Box(
                    modifier = Modifier
                        .weight(0.74f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF080A0F))
                        .border(1.8.dp, Color(0x7794A3B8), RoundedCornerShape(12.dp))
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            shutterOpen = !shutterOpen
                        }
                ) {
                    // Spinning Metallic Magneto-Optical Disc visible behind shutter
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Offset(size.width * 0.15f, size.height * 0.50f)
                        val r = size.height * 0.44f
                        rotate(activeDeg, pivot = c) {
                            drawCircle(
                                brush = Brush.sweepGradient(
                                    listOf(Color(0xFF94A3B8), Color(0xFF00E5FF), Color(0xFFE2E8F0), Color(0xFFC7B8FF), Color(0xFF64748B), Color(0xFF94A3B8)),
                                    center = c
                                ),
                                radius = r,
                                center = c
                            )
                            // Concentric magneto-optical pit tracks
                            for (ring in 1..14) {
                                val frac = 0.30f + (ring / 14f) * 0.68f
                                drawCircle(
                                    color = if (ring % 3 == 0) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.14f),
                                    radius = r * frac,
                                    center = c,
                                    style = Stroke(1.0f)
                                )
                            }
                        }
                        drawCircle(Color(0xFF0B0E14), r * 0.25f, c)
                        drawCircle(Color(0xFFE2E8F0), r * 0.25f, c, style = Stroke(2.2f))
                        drawCircle(Color(0xFF94A3B8), r * 0.14f, c)
                    }

                    // Sliding Brushed Stainless-Steel Shutter Plate with tactile grip ribs & latch notch
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(1f - shutterSlide * 0.72f)
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF94A3B8), Color(0xFFF8FAFC), Color(0xFFCBD5E1), Color(0xFF64748B))
                                )
                            )
                            .border(1.6.dp, Color(0xFF1E293B))
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            // Machined metallic grip grooves near bottom lip of sliding shutter
                            val lipY = size.height - 14.dp.toPx()
                            if (lipY > 12.dp.toPx()) {
                                for (g in 0..2) {
                                    val gy = lipY + g * 3.5.dp.toPx()
                                    drawLine(Color(0x661E293B), Offset(size.width * 0.20f, gy), Offset(size.width * 0.80f, gy), strokeWidth = 1.4f)
                                    drawLine(Color(0x88FFFFFF), Offset(size.width * 0.20f, gy + 1.2f), Offset(size.width * 0.80f, gy + 1.2f), strokeWidth = 1.0f)
                                }
                            }
                        }
                        Text(
                            text = if (shutterOpen) "SHUTTER OPEN" else "MD LOCK",
                            color = Color(0xFF111114),
                            fontFamily = tokens.monoFont,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }
        }

        // Top-Left Shutter Toggle Pill
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 14.dp, top = 12.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (shutterOpen) Color(0xFFCCFF00) else Color(0xE614161E))
                .border(1.8.dp, Color(0x88E2E8F0), RoundedCornerShape(10.dp))
                .clickable {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    shutterOpen = !shutterOpen
                }
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(if (shutterOpen) "SHUTTER OPEN" else "SHUTTER CLOSED", color = if (shutterOpen) Color(0xFF111114) else Color.White, fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black)
        }
    }
}

// 10. collector photobook spread (unpacks dedicated credits cleanly)

@Composable
private fun BookSpreadSkin(
    track: TrackEntity?,
    queue: List<TrackEntity>,
    activeLyricLine: String,
    onSelectTrack: (TrackEntity) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val credits = remember(track?.id, track?.linerNotes, track?.composer, track?.producer, track?.distributor) {
        track?.let { AudioImporter.parseStructuredCredits(it) }
    }
    var pageTurned by remember { mutableStateOf(false) }
    val rotY by animateFloatAsState(
        targetValue = if (pageTurned) 180f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "book_flip"
    )
    val showBackSpread = rotY > 90f
    val pageBg = if (tokens.palette.isDark) tokens.palette.surface2 else Color(0xFFF6EFE0)
    val backPageBg = if (tokens.palette.isDark) Color(0xFF201D2A) else Color(0xFFFFF4DC)
    val cardBg = if (tokens.palette.isDark) tokens.palette.surface else Color(0xFFFDF8EE)
    val ink = tokens.palette.ink

    FullscreenSkinPlate(containerColor = cardBg) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = Color(0xFFFF6B57), modifier = Modifier.size(18.dp))
                    Text(
                        text = if (showBackSpread) "PG. 03-04 | CREDITS" else "PG. 01-02 | COVER",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = ink,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BrutalMechanicalButton(
                    onClick = { pageTurned = !pageTurned },
                    containerColor = if (pageTurned) Color(0xFF7CD4FF) else Color(0xFFFFD84D),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (pageTurned) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(13.dp))
                            Text("COVER", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp), color = Color(0xFF111111))
                        } else {
                            Text("CREDITS", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp), color = Color(0xFF111111))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(13.dp))
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(194.dp)
                    .graphicsLayer {
                        rotationY = if (showBackSpread) rotY - 180f else rotY
                        cameraDistance = 12f * density
                    }
                    .clickable { pageTurned = !pageTurned },
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!showBackSpread) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(pageBg, RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp, topEnd = 3.dp, bottomEnd = 3.dp))
                            .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp, topEnd = 3.dp, bottomEnd = 3.dp))
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .size(116.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                        ) {
                            GenerativeAlbumCover(track, size = 116.dp, cornerRadius = 8.dp)
                        }
                        Text(
                            text = "${track?.album?.ifBlank { "SINGLE" } ?: "EDITION"} | ${track?.year ?: 2026}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                            color = tokens.palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(8.dp)
                            .fillMaxHeight()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0x55111111),
                                        Color(0x22111111),
                                        Color(0x70111111),
                                        Color(0x22111111),
                                        Color(0x55111111)
                                    )
                                )
                            )
                    ) {
                        // Woven crimson silk bookmark ribbon descending along the center spine
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .width(3.2.dp)
                                .fillMaxHeight(0.86f)
                                .background(Color(0xFFE11D48))
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(pageBg, RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = 10.dp, bottomEnd = 10.dp))
                            .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = 10.dp, bottomEnd = 10.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OrngPillBadge(text = "TRACKLIST", bgColor = Color(0xFFCCFF00), contentColor = Color(0xFF111111), useMono = true)
                        queue.take(5).forEachIndexed { idx, item ->
                            Text(
                                text = "${idx + 1}. ${item.title}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (item.id == track?.id) FontWeight.Black else FontWeight.SemiBold
                                ),
                                color = if (item.id == track?.id) Color(0xFFFF4D9E) else ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable { onSelectTrack(item) },
                                softWrap = false,
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(backPageBg, RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp, topEnd = 3.dp, bottomEnd = 3.dp))
                            .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp, topEnd = 3.dp, bottomEnd = 3.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        OrngPillBadge(text = "CREDITS & SPEC", bgColor = Color(0xFF7CD4FF), contentColor = Color(0xFF111111), useMono = true)
                        Text(
                            text = "ARTIST: ${credits?.albumArtist?.ifBlank { track?.artist } ?: " - "}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                            color = ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                        Text(
                            text = "COMP: ${credits?.composer?.ifBlank { " - " } ?: " - "}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.sp),
                            color = tokens.palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                        Text(
                            text = "PROD: ${credits?.producer?.ifBlank { "Studio Master" } ?: " - "}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.sp),
                            color = tokens.palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                        Text(
                            text = "LABEL: ${credits?.distributor?.ifBlank { "Independent" } ?: " - "}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.sp),
                            color = tokens.palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "${track?.codec ?: "FLAC"} | ${track?.bitDepth ?: 24}-BIT | ${track?.bpm ?: 120} BPM",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                            color = tokens.palette.accent,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(8.dp)
                            .fillMaxHeight()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0x55111111),
                                        Color(0x22111111),
                                        Color(0x70111111),
                                        Color(0x22111111),
                                        Color(0x55111111)
                                    )
                                )
                            )
                    ) {
                        // Woven crimson silk bookmark ribbon descending along the center spine
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .width(3.2.dp)
                                .fillMaxHeight(0.86f)
                                .background(Color(0xFFE11D48))
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(backPageBg, RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = 10.dp, bottomEnd = 10.dp))
                            .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = 10.dp, bottomEnd = 10.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OrngPillBadge(
                            text = if (activeLyricLine.isNotBlank()) "LIVE LYRIC" else "LINER NOTES",
                            bgColor = Color(0xFFFF9DE2),
                            contentColor = Color(0xFF111111),
                            useMono = true
                        )
                        Text(
                            text = activeLyricLine.ifBlank {
                                credits?.userNotes?.ifBlank {
                                    "\"${track?.title ?: "Edition"}\" | ${track?.genre?.ifBlank { "Hi-Res" } ?: "Hi-Res"} collector pressing."
                                } ?: "Tap any track to view its collector booklet."
                            },
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = ink,
                            maxLines = 6,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

// 11. editorial museum gallery skin (interactive frame + live spectrum)

@Composable
private fun EditorialGallerySkin(
    track: TrackEntity?,
    isPlaying: Boolean,
    envelope: SkinAudioEnvelope,
    activeLyric: String,
    onTogglePlay: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    var frameMode by remember { mutableIntStateOf(0) }
    val pulse by animateFloatAsState(
        targetValue = if (isPlaying) 1f + envelope.beat * 0.03f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "editorial_pulse"
    )
    val frameBg = when (frameMode % 3) {
        1 -> Color(0xFF14151E)
        2 -> Color(0xFFFFF6DE)
        else -> tokens.palette.surface
    }
    val bannerAccent = when (frameMode % 3) {
        1 -> Color(0xFFFF9DE2)
        2 -> Color(0xFF7CD4FF)
        else -> Color(0xFFCCFF00)
    }

    FullscreenSkinPlate(containerColor = frameBg) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF111111), RoundedCornerShape(8.dp))
                    .clickable { frameMode = (frameMode + 1) % 3 }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "EXHIBITION NO. ${track?.trackNumber ?: 1}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                    color = bannerAccent,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${track?.year ?: 2026} | ${track?.codec ?: "HI-RES"}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { scaleX = pulse; scaleY = pulse }
                    .bouncyClick { onTogglePlay() },
                contentAlignment = Alignment.Center
            ) {
                Box(modifier = Modifier.size(198.dp).padding(end = 5.dp, bottom = 5.dp)) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 5.dp, y = 5.dp)
                            .background(Color(0xFF111111), RoundedCornerShape(6.dp))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(6.dp))
                            .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(6.dp))
                    ) {
                        GenerativeAlbumCover(track, size = 198.dp, cornerRadius = 6.dp)
                    }
                }
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF111111))
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                val cols = 20
                val cw = size.width / cols
                for (i in 0 until cols) {
                    val v = envelope.history.getOrElse(i) { envelope.rms }
                    val w = (cw - 2f).coerceAtLeast(2f)
                    val h = size.height * (if (isPlaying) (0.25f + v * 0.75f) else 0.18f)
                    drawRect(bannerAccent, Offset(i * cw + 1f, size.height - h), Size(w, h))
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (activeLyric.isNotBlank()) Color(0xFFFFD84D) else Color.Transparent)
                    .then(
                        if (activeLyric.isNotBlank()) Modifier.border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 8.dp)
                        else Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
            ) {
                com.example.orng.ui.studio.PosterExpressiveTitle(
                    text = activeLyric.ifBlank { track?.title ?: "BOUNZE!" },
                    baseSize = if (activeLyric.isNotBlank()) 22.sp else 28.sp,
                    color = when {
                        activeLyric.isNotBlank() -> Color(0xFF111114)
                        frameMode % 3 == 1 -> Color(0xFFFAF9F6)
                        else -> tokens.palette.ink
                    },
                    fontFamily = tokens.displayFont,
                    reduceMotion = false,
                    modifier = Modifier.fillMaxWidth().height(64.dp),
                )
            }
        }
    }
}

@Composable
private fun FullscreenSkinPlate(
    containerColor: Color,
    content: @Composable () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(22.dp))
            .background(containerColor)
            .border(1.5.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
    ) {
        content()
    }
}
