package com.example.orng.ui.studio

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.data.TrackEntity
import com.example.orng.lyrics.UniversalLyricLine
import com.example.ui.theme.LocalOrngTokens

/**
 * Syllable-Reactive Glow Lyric Line Renderer, Spring-Physics Morphing Cover Art,
 * and Dual-Pane Flagship Landscape Studio Stage for Tablets, Landscape Phones, and Android TV.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BounzeSyllableGlowLyricLine(
    line: UniversalLyricLine,
    positionMs: Long,
    isActive: Boolean,
    isPast: Boolean,
    accentColor: Color = Color(0xFFCCFF00),
    activeInk: Color = Color.White,
    inactiveInk: Color = Color.White.copy(alpha = 0.36f),
    onSeekMs: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val scale by animateFloatAsState(
        targetValue = if (isActive) 1.04f else 0.96f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "glow_line_scale",
    )
    val lineStart = line.startTimeMs ?: 0L

    Column(
        horizontalAlignment = if (line.isOppositeAligned) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = when {
                    isActive -> 1f
                    isPast -> 0.44f
                    else -> 0.62f
                }
            }
            .clip(RoundedCornerShape(14.dp))
            .clickable { onSeekMs(lineStart) }
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        if (line.words.isNotEmpty() && isActive) {
            FlowRow(
                horizontalArrangement = if (line.isOppositeAligned) Arrangement.End else Arrangement.Start,
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                line.words.forEach { w ->
                    val dur = (w.endMs - w.startMs).coerceAtLeast(120L)
                    val progress = ((positionMs - w.startMs).toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                    val liftDp by animateDpAsState(
                        targetValue = if (progress in 0.01f..0.99f) (-2.5).dp else 0.dp,
                        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
                        label = "word_lift",
                    )
                    Text(
                        text = w.text,
                        color = activeInk,
                        fontFamily = tokens.displayFont,
                        fontSize = 25.sp,
                        lineHeight = 31.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier
                            .offset(y = liftDp)
                            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                            .drawWithContent {
                                drawContent()
                                val sweepX = size.width * progress
                                val feather = (size.width * 0.16f).coerceAtLeast(8f)
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            accentColor,
                                            activeInk,
                                            inactiveInk,
                                        ),
                                        startX = (sweepX - feather).coerceAtLeast(0f),
                                        endX = (sweepX + feather).coerceAtLeast(1f),
                                    ),
                                    blendMode = BlendMode.SrcIn,
                                )
                            },
                    )
                }
            }
        } else {
            Text(
                text = line.text,
                color = if (isActive) accentColor else inactiveInk,
                fontFamily = tokens.displayFont,
                fontSize = if (isActive) 25.sp else 20.sp,
                lineHeight = if (isActive) 31.sp else 26.sp,
                fontWeight = if (isActive) FontWeight.Black else FontWeight.Bold,
                textAlign = if (line.isOppositeAligned) TextAlign.End else TextAlign.Start,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (!line.romanization.isNullOrBlank()) {
            Text(
                text = line.romanization,
                color = if (isActive) Color(0xFF7CD4FF) else inactiveInk.copy(alpha = 0.85f),
                fontFamily = tokens.monoFont,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                textAlign = if (line.isOppositeAligned) TextAlign.End else TextAlign.Start,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (!line.translation.isNullOrBlank()) {
            Text(
                text = line.translation,
                color = if (isActive) Color.White.copy(alpha = 0.86f) else inactiveInk.copy(alpha = 0.72f),
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = if (line.isOppositeAligned) TextAlign.End else TextAlign.Start,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        line.backgroundLines.forEach { bg ->
            Text(
                text = "(${bg.text})",
                color = if (isActive) Color(0xFFFF9DE2) else inactiveInk.copy(alpha = 0.6f),
                fontFamily = tokens.displayFont,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                textAlign = if (line.isOppositeAligned) TextAlign.End else TextAlign.Start,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * Spring-Physics Morphing Album Artwork Frame (breathes with playback state and morphs cleanly
 * between full-stage cover and compact studio thumbnail with hard Neo-Editorial offset shadow).
 */
@Composable
fun BounzeMorphingStudioCover(
    artworkModel: Any?,
    title: String,
    isPlaying: Boolean,
    cornerRadius: Dp = 20.dp,
    shadowColor: Color = Color(0xFFCCFF00),
    modifier: Modifier = Modifier,
) {
    val scale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.92f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessLow),
        label = "morph_cover_scale",
    )
    val shadowOffset by animateDpAsState(
        targetValue = if (isPlaying) 6.dp else 3.dp,
        animationSpec = tween(240, easing = FastOutSlowInEasing),
        label = "morph_shadow_dp",
    )

    Box(modifier = modifier.scale(scale).padding(end = 6.dp, bottom = 6.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowOffset, y = shadowOffset)
                .clip(RoundedCornerShape(cornerRadius))
                .background(shadowColor)
                .border(2.2.dp, Color(0xFF111114), RoundedCornerShape(cornerRadius)),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(cornerRadius))
                .background(Color(0xFF161923))
                .border(2.6.dp, Color(0xFF111114), RoundedCornerShape(cornerRadius)),
        ) {
            AsyncImage(
                model = artworkModel,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * Dual-Pane Flagship Landscape Studio Player Stage (left: Morphing Cover + Neo-Brutal Controls,
 * right: Live Auto-Scrolling Syllable Glow Lyrics Timeline).
 */
@Composable
fun BounzeFlagshipLandscapeStudioStage(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    lyricLines: List<UniversalLyricLine>,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSeekMs: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val listState = rememberLazyListState()
    val activeIdx = lyricLines.indexOfLast { (it.startTimeMs ?: Long.MAX_VALUE) <= positionMs }.coerceAtLeast(0)

    LaunchedEffect(activeIdx) {
        if (lyricLines.isNotEmpty() && activeIdx in lyricLines.indices) {
            runCatching { listState.animateScrollToItem((activeIdx - 1).coerceAtLeast(0)) }
        }
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(22.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0C0E14))
            .padding(horizontal = 24.dp, vertical = 18.dp),
    ) {
        // Left Pane: Cover + Track Details + Transport
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            modifier = Modifier.weight(0.44f).fillMaxHeight(),
        ) {
            BounzeMorphingStudioCover(
                artworkModel = track?.artUri?.takeIf { it.isNotBlank() } ?: track?.uriString,
                title = track?.title.orEmpty(),
                isPlaying = isPlaying,
                modifier = Modifier.fillMaxWidth(0.76f).aspectRatio(1f),
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = track?.title?.ifBlank { "No Track Loaded" } ?: "BOUNZE! Studio",
                    color = Color.White,
                    fontFamily = tokens.displayFont,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
                Text(
                    text = track?.artist?.ifBlank { "Unknown Artist" } ?: "Select a song to start",
                    color = Color(0xFFCCFF00),
                    fontFamily = tokens.monoFont,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                LandscapeTransportBtn(Icons.Rounded.SkipPrevious, Color(0xFF1E2230), Color.White, 46.dp, onPrev)
                LandscapeTransportBtn(
                    if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    Color(0xFFCCFF00),
                    Color(0xFF111114),
                    58.dp,
                    onTogglePlay,
                )
                LandscapeTransportBtn(Icons.Rounded.SkipNext, Color(0xFF1E2230), Color.White, 46.dp, onNext)
            }
        }

        // Right Pane: Syllable Glow Lyrics Feed
        Box(
            modifier = Modifier
                .weight(0.56f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF131622))
                .border(2.2.dp, Color(0xFF282E42), RoundedCornerShape(22.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            if (lyricLines.isEmpty()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Text("SYNCED LYRICS READY", color = Color(0xFFCCFF00), fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 11.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("Play any song to display syllable-timed lyrics here.", color = Color.White.copy(alpha = 0.65f), fontSize = 13.sp)
                }
            } else {
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    itemsIndexed(lyricLines) { idx, line ->
                        BounzeSyllableGlowLyricLine(
                            line = line,
                            positionMs = positionMs,
                            isActive = idx == activeIdx,
                            isPast = idx < activeIdx,
                            onSeekMs = onSeekMs,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LandscapeTransportBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    bg: Color,
    tint: Color,
    size: Dp,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .border(2.dp, Color(0xFF111114), CircleShape)
            .clickable(onClick = onClick),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.48f))
    }
}
