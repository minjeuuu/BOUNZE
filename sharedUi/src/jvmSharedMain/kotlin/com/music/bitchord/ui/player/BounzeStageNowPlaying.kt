package com.music.bitchord.ui.player

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.data.settings.NowPlayingLayout
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders all 13 dedicated BOUNZE! Neo-Editorial Brutalist, Realistic Hardware,
 * Art Print, Live Visualizer, and Animated DJ Bounzy Mascot Now Playing Stages
 * directly inside Now Playing and the live Layout Picker (portrait & phone landscape).
 */
@Composable
internal fun BounzeStageNowPlaying(
    args: AlternateNowPlayingArgs,
    coverModel: Any?,
) = with(args) {
    val accent = artworkBackdrop.takeUnless { it == Color.Unspecified || it == Color.Black }
        ?: Color(0xFFCCFF00)
    val stageBg = when (layout) {
        NowPlayingLayout.POLAROID,
        NowPlayingLayout.NEOBRUTAL_ART,
        NowPlayingLayout.SWISS_GRID,
        NowPlayingLayout.HALFTONE_ZINE,
        NowPlayingLayout.ALBUM_BOOKLET -> Color(0xFFF6F2E7)
        NowPlayingLayout.DOT_MATRIX,
        NowPlayingLayout.OSC_SCOPE -> Color(0xFF070D08)
        NowPlayingLayout.IPOD_CLASSIC -> Color(0xFFE7E8EC)
        NowPlayingLayout.GAME_CARTRIDGE -> Color(0xFF1A1432)
        else -> Color(0xFF101116)
    }
    val isLightBg = stageBg.luminance() > 0.45f
    val ink = if (isLightBg) Color(0xFF111114) else Color(0xFFF6F6F9)
    val mutedInk = if (isLightBg) Color(0xFF4B4E59) else Color(0xFFA7ABB8)
    val brutalAccent = if (isLightBg) Color(0xFFCCFF00) else accent
    val onBrutalAccent = if (brutalAccent.luminance() > 0.45f) Color(0xFF0E0E12) else Color.White

    val inf = rememberInfiniteTransition(label = "bounzeStageInf")
    val spin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(6800, easing = LinearEasing), RepeatMode.Restart),
        label = "discSpin",
    )
    val beatPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "beatPhase",
    )
    val activeSpin = if (isPlaying && !reduceAnimation) spin else 0f

    val stageTitle = nowPlayingLayoutLabel(layout).uppercase()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    if (isLightBg) listOf(stageBg, stageBg)
                    else listOf(
                        Color(
                            red = (accent.red * 0.22f + 0.05f).coerceIn(0f, 1f),
                            green = (accent.green * 0.22f + 0.05f).coerceIn(0f, 1f),
                            blue = (accent.blue * 0.22f + 0.06f).coerceIn(0f, 1f),
                        ),
                        stageBg,
                    ),
                ),
            )
            .then(if (!preview) Modifier.windowInsetsPadding(WindowInsets.safeDrawing) else Modifier),
    ) {
        val compactLandscape = landscape || (maxWidth > maxHeight && maxWidth >= 460.dp)

        if (compactLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (preview) 8.dp else 16.dp, vertical = if (preview) 6.dp else 10.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(0.48f)
                        .fillMaxHeight()
                        .openLayoutOnHold(onOpenPicker),
                    contentAlignment = Alignment.Center,
                ) {
                    BounzeStageVisualDeck(
                        layout = layout,
                        coverModel = coverModel,
                        title = song.title,
                        artist = song.artist,
                        accent = brutalAccent,
                        ink = ink,
                        spinDeg = activeSpin,
                        beatPhase = beatPhase,
                        isPlaying = isPlaying,
                        preview = preview,
                        lyrics = lyrics,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(0.52f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center,
                ) {
                    when (pane) {
                        PlayerPane.Lyrics -> lyricsPane(true)
                        PlayerPane.Queue -> queuePane(true)
                        PlayerPane.Main -> Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            BounzeStageHeaderPill(
                                label = stageTitle,
                                accent = brutalAccent,
                                onAccent = onBrutalAccent,
                                onOpenPicker = onOpenPicker,
                                onMenu = onMenu,
                                preview = preview,
                            )
                            Spacer(Modifier.height(8.dp))
                            BounzeStageTrackAndControls(
                                args = args,
                                ink = ink,
                                mutedInk = mutedInk,
                                accent = brutalAccent,
                                onAccent = onBrutalAccent,
                                compact = true,
                            )
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (preview) 8.dp else 18.dp, vertical = if (preview) 6.dp else 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                BounzeStageHeaderPill(
                    label = stageTitle,
                    accent = brutalAccent,
                    onAccent = onBrutalAccent,
                    onOpenPicker = onOpenPicker,
                    onMenu = onMenu,
                    preview = preview,
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = if (preview) 4.dp else 10.dp)
                        .openLayoutOnHold(onOpenPicker),
                    contentAlignment = Alignment.Center,
                ) {
                    when (pane) {
                        PlayerPane.Lyrics -> lyricsPane(true)
                        PlayerPane.Queue -> queuePane(true)
                        PlayerPane.Main -> BounzeStageVisualDeck(
                            layout = layout,
                            coverModel = coverModel,
                            title = song.title,
                            artist = song.artist,
                            accent = brutalAccent,
                            ink = ink,
                            spinDeg = activeSpin,
                            beatPhase = beatPhase,
                            isPlaying = isPlaying,
                            preview = preview,
                            lyrics = lyrics,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                if (pane == PlayerPane.Main) {
                    BounzeStageTrackAndControls(
                        args = args,
                        ink = ink,
                        mutedInk = mutedInk,
                        accent = brutalAccent,
                        onAccent = onBrutalAccent,
                        compact = preview,
                    )
                }
            }
        }
    }
}

@Composable
private fun BounzeStageHeaderPill(
    label: String,
    accent: Color,
    onAccent: Color,
    onOpenPicker: (() -> Unit)?,
    onMenu: () -> Unit,
    preview: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(accent)
                .border(2.dp, Color(0xFF111114), RoundedCornerShape(8.dp))
                .then(if (onOpenPicker != null && !preview) Modifier.clickable { onOpenPicker() } else Modifier)
                .padding(horizontal = if (preview) 6.dp else 10.dp, vertical = if (preview) 3.dp else 5.dp),
        ) {
            Text(
                text = "BOUNZE! | $label",
                color = onAccent,
                fontWeight = FontWeight.Black,
                fontSize = if (preview) 8.sp else 11.sp,
                letterSpacing = 0.8.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!preview) {
            IconButton(onClick = onMenu) {
                Icon(Icons.Rounded.MoreHoriz, contentDescription = "More", tint = accent)
            }
        }
    }
}

@Composable
private fun BounzeStageTrackAndControls(
    args: AlternateNowPlayingArgs,
    ink: Color,
    mutedInk: Color,
    accent: Color,
    onAccent: Color,
    compact: Boolean,
) = with(args) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp),
    ) {
        // Live synced lyric line right above track controls
        if (!compact && layout != NowPlayingLayout.CURVED_ARC) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                lyrics()
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    color = ink,
                    fontWeight = FontWeight.Black,
                    fontSize = if (compact) 14.sp else 20.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = song.artist,
                    color = mutedInk,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (compact) 11.sp else 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!preview) {
                IconButton(onClick = onFavorite) {
                    Icon(
                        imageVector = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (liked) Color(0xFFFF3358) else ink,
                    )
                }
            }
        }

        // Crisp Neo-Brutalist scrubber
        Slider(
            value = shown().coerceIn(0f, 1f),
            onValueChange = onScrub,
            onValueChangeFinished = onScrubFinished,
            enabled = canSeek && !preview,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = mutedInk.copy(alpha = 0.28f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 22.dp else 28.dp),
        )

        // Tactile Neo-Brutalist transport row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onPrevious, enabled = previousEnabled && !preview) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = ink, modifier = Modifier.size(if (compact) 26.dp else 34.dp))
            }
            Box(
                modifier = Modifier
                    .size(if (compact) 46.dp else 62.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent)
                    .border(2.5.dp, Color(0xFF111114), RoundedCornerShape(14.dp))
                    .clickable(enabled = !preview, onClick = onPlayPause),
                contentAlignment = Alignment.Center,
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = onAccent, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                } else {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play or Pause",
                        tint = onAccent,
                        modifier = Modifier.size(if (compact) 26.dp else 34.dp),
                    )
                }
            }
            IconButton(onClick = onNext, enabled = nextEnabled && !preview) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = ink, modifier = Modifier.size(if (compact) 26.dp else 34.dp))
            }
        }

        if (!preview) {
            volume?.invoke()
            actions(compact)
        }
    }
}

@Composable
private fun BounzeStageVisualDeck(
    layout: NowPlayingLayout,
    coverModel: Any?,
    title: String,
    artist: String,
    accent: Color,
    ink: Color,
    spinDeg: Float,
    beatPhase: Float,
    isPlaying: Boolean,
    preview: Boolean,
    lyrics: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (layout) {
        NowPlayingLayout.PICTURE_LP -> {
            // 1:1 Circular Picture-Disc LP + Brushed Metallic Tonearm
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .fillMaxSize(0.88f)
                        .aspectRatio(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .rotate(spinDeg)
                            .clip(CircleShape)
                            .background(Color(0xFF121216))
                            .border(3.dp, accent, CircleShape),
                    ) {
                        AsyncImage(
                            model = coverModel,
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val c = Offset(size.width / 2f, size.height / 2f)
                            for (i in 1..8) {
                                drawCircle(
                                    Color.White.copy(alpha = 0.14f),
                                    radius = size.minDimension * (0.14f + i * 0.044f),
                                    center = c,
                                    style = Stroke(1.1f),
                                )
                            }
                            drawCircle(accent, radius = size.minDimension * 0.13f, center = c)
                            drawCircle(Color(0xFF111114), radius = size.minDimension * 0.042f, center = c)
                        }
                    }
                    // Articulated metallic right-edge tonearm
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val pivot = Offset(size.width * 0.88f, size.height * 0.12f)
                        val tip = if (isPlaying) Offset(size.width * 0.66f, size.height * 0.54f)
                        else Offset(size.width * 0.85f, size.height * 0.44f)
                        drawCircle(Color(0xFFD4D8E2), size.minDimension * 0.055f, pivot)
                        drawCircle(Color(0xFF111114), size.minDimension * 0.055f, pivot, style = Stroke(3f))
                        drawLine(Color(0xFFE2E6F0), pivot, tip, strokeWidth = 8f, cap = StrokeCap.Round)
                        drawCircle(accent, 9f, tip)
                    }
                }
            }
        }

        NowPlayingLayout.CD_JEWEL -> {
            // Clear CD Jewel Case with spinning metallic optical disc
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .fillMaxSize(0.86f)
                        .aspectRatio(1.06f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF1A1D26))
                        .border(2.5.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .padding(10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    // Left ridged spine
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxHeight()
                            .width(16.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(accent.copy(alpha = 0.9f))
                            .border(1.5.dp, Color.Black, RoundedCornerShape(4.dp)),
                    )
                    Box(
                        modifier = Modifier
                            .padding(start = 16.dp)
                            .fillMaxSize(0.88f)
                            .aspectRatio(1f)
                            .rotate(spinDeg * 1.4f)
                            .clip(CircleShape)
                            .background(
                                Brush.sweepGradient(
                                    listOf(
                                        Color(0xFFD8DEE9), Color(0xFF88C0D0),
                                        Color(0xFFF48FB1), Color(0xFFCCFF00),
                                        Color(0xFFD8DEE9),
                                    ),
                                ),
                            )
                            .border(2.5.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        AsyncImage(
                            model = coverModel,
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(0.76f).clip(CircleShape),
                        )
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1A1D26))
                                .border(3.dp, Color.White, CircleShape),
                        )
                    }
                }
            }
        }

        NowPlayingLayout.WALKMAN, NowPlayingLayout.REEL_TO_REEL, NowPlayingLayout.MINIDISC -> {
            // Realistic hardware deck (Clear Walkman / Dual-Reel Studio Tape / Metallic MiniDisc)
            Box(
                modifier = modifier
                    .padding(6.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        when (layout) {
                            NowPlayingLayout.WALKMAN -> Color(0xFF162436)
                            NowPlayingLayout.REEL_TO_REEL -> Color(0xFF1F1D1B)
                            else -> Color(0xFF191D24)
                        },
                    )
                    .border(3.dp, accent, RoundedCornerShape(18.dp))
                    .padding(14.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AsyncImage(
                            model = coverModel,
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(if (preview) 34.dp else 56.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(2.dp, accent, RoundedCornerShape(8.dp)),
                        )
                        Text(
                            text = when (layout) {
                                NowPlayingLayout.WALKMAN -> "BOUNZE! CLEAR WALKMAN"
                                NowPlayingLayout.REEL_TO_REEL -> "STUDIO 15 IPS MASTER"
                                else -> "MD-HI-RES ATRAC"
                            },
                            color = accent,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = if (preview) 7.sp else 11.sp,
                        )
                    }

                    Canvas(modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 8.dp)) {
                        val r = (size.minDimension * 0.34f).coerceAtLeast(18f)
                        val leftC = Offset(size.width * 0.28f, size.height * 0.52f)
                        val rightC = Offset(size.width * 0.72f, size.height * 0.52f)
                        // Tape bridge
                        drawLine(Color(0xFF5D4037), Offset(leftC.x, leftC.y + r * 0.85f), Offset(rightC.x, rightC.y + r * 0.85f), strokeWidth = 4f)
                        listOf(leftC, rightC).forEach { c ->
                            drawCircle(Color(0xFF0A0B0E), r * 1.15f, c)
                            drawCircle(accent, r, c, style = Stroke(4f))
                            for (s in 0..5) {
                                val a = (spinDeg + s * 60f) * PI / 180.0
                                drawLine(
                                    Color.White,
                                    c,
                                    Offset(c.x + (cos(a) * r * 0.88f).toFloat(), c.y + (sin(a) * r * 0.88f).toFloat()),
                                    strokeWidth = 3f,
                                )
                            }
                            drawCircle(Color(0xFF111114), r * 0.25f, c)
                        }
                    }
                }
            }
        }

        NowPlayingLayout.PHOTOCARD -> {
            // Holographic K-Pop Collector Photocard Stage
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight(0.92f)
                        .aspectRatio(0.68f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF15151C))
                        .border(
                            width = 3.5.dp,
                            brush = Brush.linearGradient(
                                listOf(Color(0xFFCCFF00), Color(0xFFFF6EC7), Color(0xFF00E5FF), Color(0xFFFFD84D)),
                            ),
                            shape = RoundedCornerShape(18.dp),
                        ),
                ) {
                    AsyncImage(
                        model = coverModel,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    // Animated holographic foil sheen
                    val sheenX = ((sin(beatPhase) + 1f) * 0.5f)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    0f to Color.Transparent,
                                    (sheenX * 0.8f).coerceIn(0.1f, 0.85f) to Color.White.copy(alpha = 0.22f),
                                    1f to Color.Transparent,
                                ),
                            ),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.65f))
                            .padding(10.dp),
                    ) {
                        Text(
                            text = "${artist.uppercase()}  |  OFFICIAL COLLECTOR CARD",
                            color = Color(0xFFCCFF00),
                            fontWeight = FontWeight.Black,
                            fontSize = if (preview) 7.sp else 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        NowPlayingLayout.POLAROID -> {
            // Instant Polaroid Frame with Handwritten Liner Stamp
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight(0.92f)
                        .aspectRatio(0.82f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White)
                        .border(3.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AsyncImage(
                        model = coverModel,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .border(2.dp, Color(0xFF111114), RoundedCornerShape(4.dp)),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = title,
                        color = Color(0xFF111114),
                        fontWeight = FontWeight.Black,
                        fontSize = if (preview) 9.sp else 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = artist,
                        color = Color(0xFF525563),
                        fontFamily = FontFamily.Monospace,
                        fontSize = if (preview) 7.sp else 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        NowPlayingLayout.RETRO_3D -> {
            // Bold 3D Stacked Print Slab
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Box(modifier = Modifier.fillMaxSize(0.86f).aspectRatio(1f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 12.dp, top = 12.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF111114)),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 6.dp, top = 6.dp, end = 6.dp, bottom = 6.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accent)
                            .border(3.dp, Color(0xFF111114), RoundedCornerShape(14.dp)),
                    )
                    AsyncImage(
                        model = coverModel,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(end = 12.dp, bottom = 12.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(3.dp, Color(0xFF111114), RoundedCornerShape(14.dp)),
                    )
                }
            }
        }

        NowPlayingLayout.NEOBRUTAL_ART -> {
            // Signature Neo-Editorial Brutalist Art Print Stage with riso halftone dots,
            // corner registration marks, triple offset print slabs, and rotating vinyl seal
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 22.dp.toPx()
                    var gx = 0f
                    while (gx < size.width) {
                        drawLine(Color(0xFF111114).copy(alpha = 0.08f), Offset(gx, 0f), Offset(gx, size.height), 1.2f)
                        gx += step
                    }
                    var gy = 0f
                    while (gy < size.height) {
                        drawLine(Color(0xFF111114).copy(alpha = 0.08f), Offset(0f, gy), Offset(size.width, gy), 1.2f)
                        gy += step
                    }
                    // Halftone dot clusters in opposite corners
                    val dotStep = 14.dp.toPx()
                    val beatScale = 1f + 0.18f * kotlin.math.abs(sin(beatPhase))
                    for (r in 0 until 5) {
                        for (c in 0 until (5 - r)) {
                            val dr = (2.2f + (4 - r) * 0.85f) * beatScale
                            drawCircle(Color(0xFFFF4D9E).copy(alpha = 0.45f), dr, Offset(14f + c * dotStep, 14f + r * dotStep))
                            drawCircle(Color(0xFF2563EB).copy(alpha = 0.40f), dr, Offset(size.width - 14f - c * dotStep, size.height - 14f - r * dotStep))
                        }
                    }
                    // Swiss print registration crosshairs
                    val regInset = 12.dp.toPx()
                    val regR = 5.dp.toPx()
                    listOf(
                        Offset(size.width - regInset, regInset),
                        Offset(regInset, size.height - regInset),
                    ).forEach { pt ->
                        drawCircle(Color(0xFF111114), regR, pt, style = Stroke(1.8f))
                        drawLine(Color(0xFF111114), pt - Offset(regR * 1.6f, 0f), pt + Offset(regR * 1.6f, 0f), 1.5f)
                        drawLine(Color(0xFF111114), pt - Offset(0f, regR * 1.6f), pt + Offset(0f, regR * 1.6f), 1.5f)
                    }
                }

                Box(modifier = Modifier.fillMaxSize(0.84f).aspectRatio(1f)) {
                    // Deep ink drop block
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 14.dp, top = 14.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF111114)),
                    )
                    // Secondary riso magenta slab
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 8.dp, top = 8.dp, end = 6.dp, bottom = 6.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFFF76B8))
                            .border(2.5.dp, Color(0xFF111114), RoundedCornerShape(14.dp)),
                    )
                    // Acid-lime offset frame
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 4.dp, top = 4.dp, end = 10.dp, bottom = 10.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFCCFF00))
                            .border(2.5.dp, Color(0xFF111114), RoundedCornerShape(14.dp)),
                    )
                    // Unobstructed crisp album cover
                    AsyncImage(
                        model = coverModel,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(end = 14.dp, bottom = 14.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(3.dp, Color(0xFF111114), RoundedCornerShape(14.dp)),
                    )
                    // Rotating Neo-Brutalist press seal outside top-right corner
                    if (!preview) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 0.dp, end = 0.dp)
                                .size(46.dp)
                                .rotate(spinDeg * 0.4f)
                                .clip(CircleShape)
                                .background(Color(0xFFCCFF00))
                                .border(2.5.dp, Color(0xFF111114), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "BNZ",
                                color = Color(0xFF111114),
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp,
                            )
                        }
                    }
                }
            }
        }

        NowPlayingLayout.DOT_MATRIX -> {
            // Monochrome Thermal / Dot-Matrix LED Deck
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF071108))
                    .border(2.5.dp, Color(0xFFCCFF00), RoundedCornerShape(14.dp))
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                AsyncImage(
                    model = coverModel,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(if (preview) 62.dp else 130.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(2.dp, Color(0xFFCCFF00), RoundedCornerShape(8.dp)),
                )
                Canvas(modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 10.dp)) {
                    val cols = 20
                    val rows = 8
                    val dx = size.width / cols
                    val dy = size.height / rows
                    val r = (minOf(dx, dy) * 0.34f).coerceAtLeast(2f)
                    for (c in 0 until cols) {
                        val level = ((sin(beatPhase * 1.4f + c * 0.55f) + 1f) * 0.5f * rows).toInt()
                        for (row in 0 until rows) {
                            val lit = (rows - 1 - row) <= level
                            drawCircle(
                                color = if (lit) Color(0xFFCCFF00) else Color(0xFF1A2E1B),
                                radius = r,
                                center = Offset(c * dx + dx / 2f, row * dy + dy / 2f),
                            )
                        }
                    }
                }
            }
        }

        NowPlayingLayout.CURVED_ARC -> {
            // Sweeping Curved-Arc Full-Bleed Header + Giant Kinetic Lyrics
            Column(
                modifier = modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.56f)
                        .clip(RoundedCornerShape(bottomStart = 64.dp, bottomEnd = 64.dp, topStart = 16.dp, topEnd = 16.dp))
                        .border(
                            2.5.dp,
                            accent,
                            RoundedCornerShape(bottomStart = 64.dp, bottomEnd = 64.dp, topStart = 16.dp, topEnd = 16.dp),
                        ),
                ) {
                    AsyncImage(
                        model = coverModel,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.44f),
                    contentAlignment = Alignment.Center,
                ) {
                    lyrics()
                }
            }
        }

        NowPlayingLayout.VISUALIZER -> {
            // 60fps Audio-Reactive Spectrum + Stereo Waveform Lab
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF0A0C12))
                    .border(2.5.dp, accent, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AsyncImage(
                    model = coverModel,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(if (preview) 56.dp else 112.dp)
                        .clip(CircleShape)
                        .border(2.5.dp, accent, CircleShape),
                )
                Canvas(modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 12.dp)) {
                    val bars = 28
                    val slotW = size.width / bars
                    val barW = slotW * 0.68f
                    for (i in 0 until bars) {
                        val energy = if (isPlaying) {
                            ((sin(beatPhase * 1.6f + i * 0.42f) + cos(beatPhase * 0.9f - i * 0.25f) + 2f) * 0.22f + 0.12f)
                        } else {
                            0.18f
                        }.coerceIn(0.10f, 0.96f)
                        val bh = size.height * energy
                        val color = if (i % 4 == 0) Color(0xFFFF4D9E) else accent
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(i * slotW, size.height - bh),
                            size = Size(barW, bh),
                            cornerRadius = CornerRadius(4f, 4f),
                        )
                    }
                    // Oscilloscope sine wave overlay
                    val wave = Path()
                    val pts = 48
                    for (p in 0..pts) {
                        val x = size.width * (p.toFloat() / pts)
                        val y = size.height * 0.35f + sin(beatPhase * 2f + p * 0.35f) * size.height * 0.14f
                        if (p == 0) wave.moveTo(x, y) else wave.lineTo(x, y)
                    }
                    drawPath(wave, Color.White.copy(alpha = 0.85f), style = Stroke(3f, cap = StrokeCap.Round))
                }
            }
        }

        NowPlayingLayout.BOUNZY_DJ -> {
            // Animated Live DJ Bounzy Mascot Stage with Spinning Decks!
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF131520))
                    .border(3.dp, Color(0xFFCCFF00), RoundedCornerShape(18.dp))
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Live animated DJ Bounzy canvas right on stage
                Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.44f
                    val bodyW = size.minDimension * 0.48f
                    val bodyH = bodyW * 0.88f
                    val bounceY = if (isPlaying) sin(beatPhase * 2f) * 10f else 0f

                    // Headphone arc
                    drawArc(
                        color = Color(0xFFFF4D9E),
                        startAngle = 190f,
                        sweepAngle = 160f,
                        useCenter = false,
                        topLeft = Offset(cx - bodyW * 0.56f, cy - bodyH * 0.68f + bounceY),
                        size = Size(bodyW * 1.12f, bodyH * 0.88f),
                        style = Stroke(width = 10f, cap = StrokeCap.Round),
                    )
                    // White sticker rim + Acid Lime chunky Bounzy body
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(cx - bodyW / 2f - 4f, cy - bodyH / 2f + bounceY - 4f),
                        size = Size(bodyW + 8f, bodyH + 8f),
                        cornerRadius = CornerRadius(bodyW * 0.28f, bodyW * 0.28f),
                    )
                    drawRoundRect(
                        color = Color(0xFFCCFF00),
                        topLeft = Offset(cx - bodyW / 2f, cy - bodyH / 2f + bounceY),
                        size = Size(bodyW, bodyH),
                        cornerRadius = CornerRadius(bodyW * 0.26f, bodyW * 0.26f),
                    )
                    drawRoundRect(
                        color = Color(0xFF111114),
                        topLeft = Offset(cx - bodyW / 2f, cy - bodyH / 2f + bounceY),
                        size = Size(bodyW, bodyH),
                        cornerRadius = CornerRadius(bodyW * 0.26f, bodyW * 0.26f),
                        style = Stroke(4.5f),
                    )
                    // Cool DJ sunglasses + grin
                    drawRoundRect(
                        color = Color(0xFF111114),
                        topLeft = Offset(cx - bodyW * 0.36f, cy - bodyH * 0.14f + bounceY),
                        size = Size(bodyW * 0.30f, bodyH * 0.20f),
                        cornerRadius = CornerRadius(8f, 8f),
                    )
                    drawRoundRect(
                        color = Color(0xFF111114),
                        topLeft = Offset(cx + bodyW * 0.06f, cy - bodyH * 0.14f + bounceY),
                        size = Size(bodyW * 0.30f, bodyH * 0.20f),
                        cornerRadius = CornerRadius(8f, 8f),
                    )
                    drawLine(
                        Color(0xFF111114),
                        Offset(cx - bodyW * 0.06f, cy - bodyH * 0.06f + bounceY),
                        Offset(cx + bodyW * 0.06f, cy - bodyH * 0.06f + bounceY),
                        strokeWidth = 5f,
                    )
                    drawArc(
                        color = Color(0xFF111114),
                        startAngle = 15f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(cx - bodyW * 0.18f, cy + bodyH * 0.08f + bounceY),
                        size = Size(bodyW * 0.36f, bodyH * 0.20f),
                        style = Stroke(4.5f, cap = StrokeCap.Round),
                    )

                    // Dual spinning DJ turntables below Bounzy
                    val deckY = size.height * 0.84f
                    val deckR = size.minDimension * 0.14f
                    listOf(size.width * 0.28f, size.width * 0.72f).forEach { dx ->
                        val c = Offset(dx, deckY)
                        drawCircle(Color(0xFF0A0A0D), deckR, c)
                        drawCircle(accent, deckR, c, style = Stroke(3.5f))
                        val a = spinDeg * PI / 180.0
                        drawLine(Color.White, c, Offset(c.x + (cos(a) * deckR * 0.8f).toFloat(), c.y + (sin(a) * deckR * 0.8f).toFloat()), 3f)
                    }
                }
                Text(
                    text = "DJ BOUNZY LIVE ON THE DECKS",
                    color = Color(0xFFCCFF00),
                    fontWeight = FontWeight.Black,
                    fontSize = if (preview) 8.sp else 11.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }

        NowPlayingLayout.IPOD_CLASSIC -> {
            // Tactile Click-Wheel Classic Digital Audio Player
            Column(
                modifier = modifier
                    .fillMaxSize(0.90f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFFD9DCE2))
                    .border(3.dp, Color(0xFF111114), RoundedCornerShape(24.dp))
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.50f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF0F131A))
                        .border(2.5.dp, Color(0xFF111114), RoundedCornerShape(8.dp))
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        model = coverModel,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxHeight()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .border(1.5.dp, accent, RoundedCornerShape(4.dp)),
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "NOW PLAYING",
                            color = Color(0xFFCCFF00),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (preview) 6.sp else 9.sp,
                        )
                        Text(
                            text = title,
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = if (preview) 8.sp else 13.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = artist,
                            color = Color(0xFFA7ABB8),
                            fontSize = if (preview) 6.sp else 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .weight(0.46f)
                        .aspectRatio(1f)
                        .clip(CircleShape)
                        .background(Color(0xFFFDFDFD))
                        .border(3.dp, Color(0xFF111114), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "MENU",
                        color = Color(0xFF222228),
                        fontWeight = FontWeight.Black,
                        fontSize = if (preview) 6.sp else 9.sp,
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize(0.38f)
                            .clip(CircleShape)
                            .background(Color(0xFFCCFF00))
                            .border(2.5.dp, Color(0xFF111114), CircleShape),
                    )
                }
            }
        }

        NowPlayingLayout.BOOMBOX -> {
            // Twin-Woofer Street Boombox with Center Cassette Deck
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF1B1C22))
                    .border(3.dp, accent, RoundedCornerShape(16.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "BOUNZE! STEREO BLAST",
                        color = Color(0xFFCCFF00),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = if (preview) 6.sp else 10.sp,
                    )
                    Box(
                        modifier = Modifier
                            .size(if (preview) 6.dp else 9.dp)
                            .clip(CircleShape)
                            .background(if (isPlaying) Color(0xFF22C55E) else Color(0xFFFF4D6D)),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val pulse = if (isPlaying) 1f + sin(beatPhase * 2f) * 0.06f else 1f
                    repeat(2) { side ->
                        if (side == 1) {
                            AsyncImage(
                                model = coverModel,
                                contentDescription = title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .weight(1.1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(2.5.dp, Color(0xFFCCFF00), RoundedCornerShape(8.dp)),
                            )
                        }
                        Canvas(
                            modifier = Modifier
                                .weight(0.9f)
                                .aspectRatio(1f),
                        ) {
                            val r = size.minDimension * 0.46f * pulse
                            drawCircle(Color(0xFF0A0A0D), r, center)
                            drawCircle(accent, r, center, style = Stroke(4f))
                            drawCircle(Color(0xFF2B2E38), r * 0.68f, center, style = Stroke(3f))
                            drawCircle(Color(0xFF14151B), r * 0.34f, center)
                            drawCircle(Color(0xFFCCFF00), r * 0.16f, center)
                        }
                    }
                }
            }
        }

        NowPlayingLayout.JUKEBOX -> {
            // Neon Cathedral Arch Jukebox with Glowing Tube Pillars
            Box(
                modifier = modifier
                    .fillMaxSize(0.92f)
                    .clip(RoundedCornerShape(topStart = 90.dp, topEnd = 90.dp, bottomStart = 14.dp, bottomEnd = 14.dp))
                    .background(Color(0xFF181020))
                    .border(3.5.dp, Color(0xFFFFC700), RoundedCornerShape(topStart = 90.dp, topEnd = 90.dp, bottomStart = 14.dp, bottomEnd = 14.dp))
                    .padding(14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "BOUNZE! JUKEBOX 45",
                        color = Color(0xFFFFC700),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = if (preview) 7.sp else 11.sp,
                    )
                    AsyncImage(
                        model = coverModel,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(CircleShape)
                            .border(3.dp, accent, CircleShape)
                            .rotate(spinDeg * 0.65f),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFCCFF00))
                            .border(2.dp, Color(0xFF111114), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "A-12 | $title",
                            color = Color(0xFF111114),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = if (preview) 7.sp else 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        NowPlayingLayout.VINYL_GATEFOLD -> {
            // Double Gatefold LP Sleeve with Sliding Vinyl Pressing
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize(0.76f)
                        .align(Alignment.CenterEnd)
                        .aspectRatio(1f)
                        .clip(CircleShape)
                        .background(Color(0xFF0A0A0D))
                        .border(2.5.dp, accent, CircleShape)
                        .rotate(spinDeg),
                    contentAlignment = Alignment.Center,
                ) {
                    AsyncImage(
                        model = coverModel,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize(0.36f)
                            .clip(CircleShape)
                            .border(2.dp, Color.White, CircleShape),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxHeight(0.84f)
                        .aspectRatio(1f)
                        .align(Alignment.CenterStart)
                        .clip(RoundedCornerShape(8.dp))
                        .border(3.dp, Color(0xFF111114), RoundedCornerShape(8.dp)),
                ) {
                    AsyncImage(
                        model = coverModel,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        NowPlayingLayout.STUDIO_RACK -> {
            // 19-Inch Mastering Rack Unit with Twin Analog VU Meters & Knobs
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF14161B))
                    .border(3.dp, Color(0xFF525866), RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "BOUNZE! MASTERING RACK 64-BIT",
                        color = Color(0xFFCCFF00),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = if (preview) 6.sp else 10.sp,
                    )
                    Text(
                        text = "0.0 dBTP",
                        color = Color(0xFF38BDF8),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (preview) 6.sp else 10.sp,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AsyncImage(
                        model = coverModel,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxHeight()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .border(2.dp, accent, RoundedCornerShape(6.dp)),
                    )
                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF201D14))
                            .border(2.dp, Color(0xFF111114), RoundedCornerShape(6.dp)),
                    ) {
                        val needleL = -0.6f + (if (isPlaying) sin(beatPhase * 2.1f) * 0.55f else -0.25f)
                        val needleR = -0.5f + (if (isPlaying) cos(beatPhase * 1.8f) * 0.52f else -0.25f)
                        listOf(needleL to size.height * 0.44f, needleR to size.height * 0.92f).forEach { (ang, baseY) ->
                            val cx = size.width * 0.5f
                            drawArc(
                                color = Color(0xFFFFD166),
                                startAngle = 210f,
                                sweepAngle = 120f,
                                useCenter = false,
                                topLeft = Offset(cx - size.width * 0.42f, baseY - size.height * 0.34f),
                                size = Size(size.width * 0.84f, size.height * 0.68f),
                                style = Stroke(3f),
                            )
                            val rad = (-90.0 + ang * 45.0) * PI / 180.0
                            drawLine(
                                color = Color(0xFFFF3358),
                                start = Offset(cx, baseY),
                                end = Offset(cx + (cos(rad) * size.width * 0.36f).toFloat(), baseY + (sin(rad) * size.height * 0.34f).toFloat()),
                                strokeWidth = 3.5f,
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                }
            }
        }

        NowPlayingLayout.GAME_CARTRIDGE -> {
            // Retro Handheld Cartridge Shell with Sticker Label & Ribbed Grip
            Column(
                modifier = modifier
                    .fillMaxSize(0.88f)
                    .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 24.dp, bottomStart = 10.dp, bottomEnd = 10.dp))
                    .background(Color(0xFF7B61FF))
                    .border(3.dp, Color(0xFF111114), RoundedCornerShape(topStart = 12.dp, topEnd = 24.dp, bottomStart = 10.dp, bottomEnd = 10.dp))
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (preview) 12.dp else 20.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF563ED6))
                        .border(2.dp, Color(0xFF111114), RoundedCornerShape(50)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "BOUNZE! AUDIO PAK",
                        color = Color(0xFFCCFF00),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = if (preview) 6.sp else 9.sp,
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .border(2.5.dp, Color(0xFF111114), RoundedCornerShape(8.dp)),
                ) {
                    AsyncImage(
                        model = coverModel,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        NowPlayingLayout.VHS_SLEEVE -> {
            // Hi-Fi Stereo VHS Cardboard Slipcase with Spine Stripes
            Row(
                modifier = modifier
                    .fillMaxSize(0.92f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF121216))
                    .border(3.dp, Color(0xFFFFD166), RoundedCornerShape(8.dp)),
            ) {
                Column(
                    modifier = Modifier
                        .width(if (preview) 18.dp else 34.dp)
                        .fillMaxHeight()
                        .background(Color(0xFFFF3358))
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("VHS", color = Color.White, fontWeight = FontWeight.Black, fontSize = if (preview) 6.sp else 9.sp)
                    Box(Modifier.fillMaxWidth().height(4.dp).background(Color(0xFFFFD166)))
                    Box(Modifier.fillMaxWidth().height(4.dp).background(Color(0xFFCCFF00)))
                    Text("HI-FI", color = Color.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = if (preview) 5.sp else 8.sp)
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    AsyncImage(
                        model = coverModel,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF111114))
                            .border(1.5.dp, Color(0xFFCCFF00), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text("SP | STEREO", color = Color(0xFFCCFF00), fontFamily = FontFamily.Monospace, fontSize = if (preview) 6.sp else 9.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }

        NowPlayingLayout.SWISS_GRID -> {
            // International Typographic Swiss Print Grid Poster
            Column(
                modifier = modifier
                    .fillMaxSize(0.92f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFFDFBF5))
                    .border(3.dp, Color(0xFF111114), RoundedCornerShape(8.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("NO. 01", color = Color(0xFF111114), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = if (preview) 7.sp else 11.sp)
                    Text("BOUNZE! EDITION", color = Color(0xFFFF3358), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = if (preview) 7.sp else 11.sp)
                }
                Box(Modifier.fillMaxWidth().height(2.dp).background(Color(0xFF111114)))
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AsyncImage(
                        model = coverModel,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1.3f)
                            .fillMaxHeight()
                            .border(2.5.dp, Color(0xFF111114)),
                    )
                    Column(
                        modifier = Modifier.weight(0.7f).fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(Modifier.fillMaxWidth().height(28.dp).background(Color(0xFFCCFF00)).border(2.dp, Color(0xFF111114)))
                        Text(
                            text = title.uppercase(),
                            color = Color(0xFF111114),
                            fontWeight = FontWeight.Black,
                            fontSize = if (preview) 8.sp else 14.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = artist.uppercase(),
                            color = Color(0xFF4B4E59),
                            fontFamily = FontFamily.Monospace,
                            fontSize = if (preview) 6.sp else 10.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        NowPlayingLayout.HALFTONE_ZINE -> {
            // Risograph Halftone Punk Zine Cutout Stage
            Box(
                modifier = modifier
                    .fillMaxSize(0.92f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFFF3B0))
                    .border(3.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                    .padding(12.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 18f
                    var y = 8f
                    while (y < size.height) {
                        var x = 8f
                        while (x < size.width) {
                            drawCircle(Color(0xFF111114).copy(alpha = 0.14f), 2.5f, Offset(x, y))
                            x += step
                        }
                        y += step
                    }
                }
                AsyncImage(
                    model = coverModel,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxSize(0.80f)
                        .aspectRatio(1f)
                        .rotate(-3f)
                        .border(3.5.dp, Color(0xFF111114)),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .background(Color(0xFFFF4D8D))
                        .border(2.dp, Color(0xFF111114))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text("RISO PRINT", color = Color.White, fontWeight = FontWeight.Black, fontSize = if (preview) 6.sp else 10.sp)
                }
            }
        }

        NowPlayingLayout.KINETIC_TYPE -> {
            // Kinetic Scrolling Editorial Typography Wall + Inset Cover
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0E0E12))
                    .border(3.dp, Color(0xFFCCFF00), RoundedCornerShape(14.dp))
                    .padding(12.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    repeat(4) { row ->
                        Text(
                            text = "${title.uppercase()}  /  ${artist.uppercase()}  /  BOUNZE!",
                            color = if (row % 2 == 0) Color(0xFFCCFF00).copy(alpha = 0.25f) else Color.White.copy(alpha = 0.16f),
                            fontWeight = FontWeight.Black,
                            fontSize = if (preview) 12.sp else 24.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Clip,
                        )
                    }
                }
                AsyncImage(
                    model = coverModel,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxSize(0.64f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .border(3.dp, Color(0xFFCCFF00), RoundedCornerShape(10.dp)),
                )
            }
        }

        NowPlayingLayout.CASSETTE_CLEAR -> {
            // Translucent Smoke Shell Type-II Chrome Cassette with Dual Rotating Hubs
            Column(
                modifier = modifier
                    .fillMaxSize(0.92f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF1E222B))
                    .border(3.dp, Color(0xFF38BDF8), RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFCCFF00))
                        .border(2.dp, Color(0xFF111114), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("TYPE II CHROME", color = Color(0xFF111114), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = if (preview) 6.sp else 9.sp)
                    Text("C-90", color = Color(0xFF111114), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = if (preview) 6.sp else 9.sp)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf(spinDeg, spinDeg * 1.15f).forEach { deg ->
                        Box(
                            modifier = Modifier
                                .size(if (preview) 40.dp else 72.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF0A0A0D))
                                .border(2.5.dp, Color(0xFF38BDF8), CircleShape)
                                .rotate(deg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (preview) 14.dp else 24.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .border(2.dp, Color(0xFF111114), CircleShape),
                            )
                        }
                    }
                }
                AsyncImage(
                    model = coverModel,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (preview) 28.dp else 46.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .border(2.dp, Color(0xFF111114), RoundedCornerShape(6.dp)),
                )
            }
        }

        NowPlayingLayout.OSC_SCOPE -> {
            // Phosphor Green CRT Lissajous & Stereo Oscilloscope Stage
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF041007))
                    .border(3.dp, Color(0xFF22FF66), RoundedCornerShape(16.dp))
                    .padding(10.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // CRT graticule grid
                    val grid = Color(0xFF22FF66).copy(alpha = 0.16f)
                    for (i in 1..7) {
                        val x = size.width * i / 8f
                        drawLine(grid, Offset(x, 0f), Offset(x, size.height), 1.5f)
                        val y = size.height * i / 8f
                        drawLine(grid, Offset(0f, y), Offset(size.width, y), 1.5f)
                    }
                    // Lissajous phase trace
                    val path = Path()
                    val steps = 90
                    for (i in 0..steps) {
                        val t = i.toFloat() / steps * (2f * PI.toFloat())
                        val lx = size.width * 0.5f + sin(t * 2f + beatPhase) * size.width * 0.38f
                        val ly = size.height * 0.5f + sin(t * 3f + beatPhase * 1.4f) * size.height * 0.34f
                        if (i == 0) path.moveTo(lx, ly) else path.lineTo(lx, ly)
                    }
                    drawPath(path, Color(0xFF22FF66), style = Stroke(3.5f, cap = StrokeCap.Round))
                }
                AsyncImage(
                    model = coverModel,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(if (preview) 34.dp else 56.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(2.dp, Color(0xFF22FF66), RoundedCornerShape(8.dp)),
                )
            }
        }

        NowPlayingLayout.SPECTROGRAM -> {
            // Thermal Waterfall Heat-Map Spectrogram Deck
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF0B0A14))
                    .border(3.dp, Color(0xFFFF6B35), RoundedCornerShape(16.dp))
                    .padding(10.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cols = 20
                    val rows = 12
                    val cw = size.width / cols
                    val rh = size.height / rows
                    for (c in 0 until cols) {
                        for (r in 0 until rows) {
                            val heat = ((sin(beatPhase * 1.5f + c * 0.45f - r * 0.35f) + 1f) * 0.5f)
                                .coerceIn(0.08f, 1f)
                            val col = when {
                                heat > 0.78f -> Color(0xFFFFF066)
                                heat > 0.54f -> Color(0xFFFF5E3A)
                                heat > 0.30f -> Color(0xFF9B2CFF)
                                else -> Color(0xFF1B1438)
                            }
                            drawRect(
                                color = col.copy(alpha = if (isPlaying) 0.85f else 0.35f),
                                topLeft = Offset(c * cw + 1f, r * rh + 1f),
                                size = Size(cw - 2f, rh - 2f),
                            )
                        }
                    }
                }
                AsyncImage(
                    model = coverModel,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxSize(0.56f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .border(3.dp, Color.White, RoundedCornerShape(10.dp)),
                )
            }
        }

        NowPlayingLayout.CLUB_LASER -> {
            // Concert Stage Laser Fan Array with Center Album Spotlight
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF07070C))
                    .border(3.dp, Color(0xFF00E5FF), RoundedCornerShape(16.dp)),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val originL = Offset(size.width * 0.15f, 0f)
                    val originR = Offset(size.width * 0.85f, 0f)
                    for (i in 0 until 6) {
                        val sweep = sin(beatPhase + i * 0.55f) * size.width * 0.35f
                        drawLine(
                            color = Color(0xFF00E5FF).copy(alpha = 0.55f),
                            start = originL,
                            end = Offset(size.width * (0.2f + i * 0.14f) + sweep, size.height),
                            strokeWidth = 4f,
                        )
                        drawLine(
                            color = Color(0xFFFF4D9E).copy(alpha = 0.50f),
                            start = originR,
                            end = Offset(size.width * (0.8f - i * 0.14f) - sweep, size.height),
                            strokeWidth = 4f,
                        )
                    }
                }
                AsyncImage(
                    model = coverModel,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxSize(0.62f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .border(3.dp, Color(0xFFCCFF00), RoundedCornerShape(12.dp)),
                )
            }
        }

        NowPlayingLayout.LIQUID_NEON -> {
            // Multi-Harmonic Neon Equalizer Ribbon Frame
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF0B0A16))
                    .border(3.dp, Color(0xFFFF4D9E), RoundedCornerShape(16.dp))
                    .padding(10.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val colors = listOf(Color(0xFFCCFF00), Color(0xFF00E5FF), Color(0xFFFF4D9E))
                    colors.forEachIndexed { idx, color ->
                        val p = Path()
                        for (xStep in 0..40) {
                            val x = size.width * xStep / 40f
                            val y = size.height * (0.28f + idx * 0.22f) +
                                sin(beatPhase * (1.2f + idx * 0.4f) + xStep * 0.28f) * size.height * 0.11f
                            if (xStep == 0) p.moveTo(x, y) else p.lineTo(x, y)
                        }
                        drawPath(p, color, style = Stroke(5f, cap = StrokeCap.Round))
                    }
                }
                AsyncImage(
                    model = coverModel,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxSize(0.58f)
                        .aspectRatio(1f)
                        .clip(CircleShape)
                        .border(3.dp, Color.White, CircleShape)
                        .rotate(spinDeg * 0.4f),
                )
            }
        }

        NowPlayingLayout.KARAOKE_STAGE -> {
            // Spotlight Karaoke Vocal Booth Stage with Mic & Pitch Guide Bars
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF140D24))
                    .border(3.dp, Color(0xFFFF4D9E), RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "KARAOKE VOCAL STAGE",
                        color = Color(0xFFCCFF00),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = if (preview) 6.sp else 10.sp,
                    )
                    Text(
                        text = "TRI-LINE READY",
                        color = Color(0xFFFF4D9E),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = if (preview) 6.sp else 9.sp,
                    )
                }
                AsyncImage(
                    model = coverModel,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .border(2.5.dp, Color(0xFFCCFF00), RoundedCornerShape(12.dp)),
                )
                Canvas(modifier = Modifier.fillMaxWidth().height(if (preview) 20.dp else 34.dp)) {
                    for (i in 0 until 8) {
                        val barY = size.height * (0.2f + ((i * 37) % 60) / 100f)
                        val barW = size.width / 10f
                        val active = ((beatPhase * 2f).toInt() % 8) == i
                        drawRoundRect(
                            color = if (active) Color(0xFFCCFF00) else Color(0xFFFF4D9E).copy(alpha = 0.55f),
                            topLeft = Offset(i * (size.width / 8f) + 3f, barY),
                            size = Size(barW, 7f),
                            cornerRadius = CornerRadius(4f, 4f),
                        )
                    }
                }
            }
        }

        NowPlayingLayout.ALBUM_BOOKLET -> {
            // Open Two-Page Physical Liner Notes Booklet Spread
            Row(
                modifier = modifier
                    .fillMaxSize(0.92f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFBF8EE))
                    .border(3.dp, Color(0xFF111114), RoundedCornerShape(10.dp)),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AsyncImage(
                        model = coverModel,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(4.dp))
                            .border(2.dp, Color(0xFF111114), RoundedCornerShape(4.dp)),
                    )
                }
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .fillMaxHeight()
                        .background(Color(0xFF111114)),
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "LINER NOTES",
                        color = Color(0xFFFF3358),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = if (preview) 6.sp else 9.sp,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = title,
                            color = Color(0xFF111114),
                            fontWeight = FontWeight.Black,
                            fontSize = if (preview) 8.sp else 14.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = artist,
                            color = Color(0xFF4B4E59),
                            fontWeight = FontWeight.Bold,
                            fontSize = if (preview) 6.sp else 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = "BOUNZE! ARCHIVE PRESSING",
                        color = Color(0xFF111114),
                        fontFamily = FontFamily.Monospace,
                        fontSize = if (preview) 5.sp else 8.sp,
                    )
                }
            }
        }

        else -> {
            AsyncImage(
                model = coverModel,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = modifier
                    .fillMaxSize(0.86f)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .border(3.dp, accent, RoundedCornerShape(14.dp)),
            )
        }
    }
}
