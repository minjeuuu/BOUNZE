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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    if (isLightBg) listOf(stageBg, stageBg)
                    else listOf(
                        Color(
                            red = (accent.red * 0.24f + 0.05f).coerceIn(0f, 1f),
                            green = (accent.green * 0.24f + 0.05f).coerceIn(0f, 1f),
                            blue = (accent.blue * 0.24f + 0.07f).coerceIn(0f, 1f),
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
                    .padding(horizontal = if (preview) 8.dp else 18.dp, vertical = if (preview) 6.dp else 10.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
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
                            BounzeStageCleanTopBar(
                                ink = ink,
                                onMenu = onMenu,
                                preview = preview,
                            )
                            Spacer(Modifier.height(6.dp))
                            BounzeStageTrackAndControls(
                                args = args,
                                ink = ink,
                                mutedInk = mutedInk,
                                accent = brutalAccent,
                                onAccent = onBrutalAccent,
                                isLightBg = isLightBg,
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
                    .padding(horizontal = if (preview) 8.dp else 20.dp, vertical = if (preview) 6.dp else 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                BounzeStageCleanTopBar(
                    ink = ink,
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
                        isLightBg = isLightBg,
                        compact = preview,
                    )
                }
            }
        }
    }
}

/**
 * Clean minimal top bar with zero distracting stage-name pills.
 * Long-pressing anywhere on the deck still opens the Layout Picker seamlessly.
 */
@Composable
private fun BounzeStageCleanTopBar(
    ink: Color,
    onMenu: () -> Unit,
    preview: Boolean,
) {
    if (preview) {
        Spacer(Modifier.height(4.dp))
        return
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .width(38.dp)
                .height(4.5.dp)
                .clip(CircleShape)
                .background(ink.copy(alpha = 0.26f)),
        )
        IconButton(
            onClick = onMenu,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(34.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreHoriz,
                contentDescription = "More",
                tint = ink.copy(alpha = 0.78f),
                modifier = Modifier.size(22.dp),
            )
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
    isLightBg: Boolean,
    compact: Boolean,
) = with(args) {
    val isHardwareDeck = layout in setOf(
        NowPlayingLayout.PICTURE_LP,
        NowPlayingLayout.CD_JEWEL,
        NowPlayingLayout.WALKMAN,
        NowPlayingLayout.REEL_TO_REEL,
        NowPlayingLayout.MINIDISC,
        NowPlayingLayout.IPOD_CLASSIC,
        NowPlayingLayout.BOOMBOX,
        NowPlayingLayout.STUDIO_RACK,
        NowPlayingLayout.CASSETTE_CLEAR,
        NowPlayingLayout.VINYL_GATEFOLD,
    )
    val isPrintEditorial = layout in setOf(
        NowPlayingLayout.POLAROID,
        NowPlayingLayout.NEOBRUTAL_ART,
        NowPlayingLayout.SWISS_GRID,
        NowPlayingLayout.HALFTONE_ZINE,
        NowPlayingLayout.ALBUM_BOOKLET,
        NowPlayingLayout.PHOTOCARD,
        NowPlayingLayout.VHS_SLEEVE,
    )
    val buttonShape = when {
        isHardwareDeck -> CircleShape
        isPrintEditorial -> RoundedCornerShape(18.dp)
        else -> CircleShape
    }
    val playBg = when {
        isLightBg -> Color(0xFF111114)
        isHardwareDeck -> Color.White.copy(alpha = 0.94f)
        else -> accent
    }
    val playFg = when {
        isLightBg -> Color.White
        isHardwareDeck -> Color(0xFF111114)
        else -> onAccent
    }

    val seekbarStyleId by PlayerSettings.bounzeSeekbarStyle.collectAsStateWithLifecycle()
    val shownFrac = shown().coerceIn(0f, 1f)
    val elapsedMs = (shownFrac * durationMs).toLong()
    val remainMs = (durationMs - elapsedMs).coerceAtLeast(0L)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp),
    ) {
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
                    fontWeight = if (isPrintEditorial) FontWeight.Black else FontWeight.Bold,
                    fontSize = if (compact) 14.sp else 21.sp,
                    letterSpacing = (-0.3).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = song.artist,
                    color = mutedInk,
                    fontWeight = FontWeight.Medium,
                    fontSize = if (compact) 11.sp else 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!preview) {
                IconButton(onClick = onFavorite) {
                    Icon(
                        imageVector = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (liked) Color(0xFFFA2D48) else ink.copy(alpha = 0.80f),
                    )
                }
            }
        }

        BounzeSeekbarRouter(
            styleId = seekbarStyleId,
            progress = shownFrac,
            isPlaying = isPlaying && !reduceAnimation,
            accent = if (isLightBg) Color(0xFF111114) else accent,
            ink = ink,
            trackSeed = song.title.hashCode().let { if (it == 0) 7 else it },
            enabled = canSeek && !preview,
            onScrub = onScrub,
            onScrubFinished = onScrubFinished,
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 26.dp else 38.dp),
        )

        if (!compact && durationMs > 0L) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatTime(elapsedMs),
                    color = mutedInk,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                )
                Text(
                    text = "-${formatTime(remainMs)}",
                    color = mutedInk,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onPrevious, enabled = previousEnabled && !preview) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = "Previous",
                    tint = ink.copy(alpha = if (previousEnabled) 0.92f else 0.35f),
                    modifier = Modifier.size(if (compact) 26.dp else 36.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(if (compact) 46.dp else 64.dp)
                    .clip(buttonShape)
                    .background(playBg)
                    .then(
                        if (isPrintEditorial) Modifier.border(2.dp, Color(0xFF111114), buttonShape)
                        else Modifier.border(1.dp, Color.White.copy(alpha = 0.22f), buttonShape),
                    )
                    .clickable(enabled = !preview, onClick = onPlayPause),
                contentAlignment = Alignment.Center,
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = playFg, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                } else {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play or Pause",
                        tint = playFg,
                        modifier = Modifier.size(if (compact) 26.dp else 34.dp),
                    )
                }
            }
            IconButton(onClick = onNext, enabled = nextEnabled && !preview) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next",
                    tint = ink.copy(alpha = if (nextEnabled) 0.92f else 0.35f),
                    modifier = Modifier.size(if (compact) 26.dp else 36.dp),
                )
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
            // Photorealistic 12" Picture-Disc LP with studio specular glare cones & S-curved chrome tonearm
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .fillMaxSize(0.90f)
                        .aspectRatio(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    // Platter shadow rim
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(Color(0xFF0A0B0E))
                            .border(2.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                            .padding(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .rotate(spinDeg)
                                .clip(CircleShape)
                                .background(Color(0xFF121216)),
                        ) {
                            AsyncImage(
                                model = coverModel,
                                contentDescription = title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(CircleShape),
                            )
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val c = Offset(size.width / 2f, size.height / 2f)
                                // Realistic vinyl light cones
                                drawCircle(
                                    brush = Brush.sweepGradient(
                                        listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = 0.22f),
                                            Color.Transparent,
                                            Color.Transparent,
                                            Color.White.copy(alpha = 0.16f),
                                            Color.Transparent,
                                        ),
                                        center = c,
                                    ),
                                    radius = size.minDimension * 0.5f,
                                    center = c,
                                )
                                for (i in 1..14) {
                                    drawCircle(
                                        Color.Black.copy(alpha = if (i % 3 == 0) 0.28f else 0.14f),
                                        radius = size.minDimension * (0.16f + i * 0.023f),
                                        center = c,
                                        style = Stroke(1.1f),
                                    )
                                }
                                // Pressed center vinyl ring + machined steel spindle
                                drawCircle(accent.copy(alpha = 0.92f), radius = size.minDimension * 0.13f, center = c)
                                drawCircle(Color.Black.copy(alpha = 0.5f), radius = size.minDimension * 0.13f, center = c, style = Stroke(2f))
                                drawCircle(Color(0xFFDCE2EC), radius = size.minDimension * 0.036f, center = c)
                                drawCircle(Color(0xFF111114), radius = size.minDimension * 0.018f, center = c)
                            }
                        }
                    }
                    // Articulated brushed-aluminum S-shaped gimbal tonearm + counterweight + headshell
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val pivot = Offset(size.width * 0.89f, size.height * 0.12f)
                        val counter = Offset(size.width * 0.93f, size.height * 0.05f)
                        val elbow = if (isPlaying) Offset(size.width * 0.80f, size.height * 0.42f)
                        else Offset(size.width * 0.91f, size.height * 0.36f)
                        val tip = if (isPlaying) Offset(size.width * 0.67f, size.height * 0.56f)
                        else Offset(size.width * 0.87f, size.height * 0.50f)

                        // Soft drop shadow
                        drawLine(Color.Black.copy(alpha = 0.45f), pivot + Offset(4f, 6f), elbow + Offset(4f, 6f), strokeWidth = 9f, cap = StrokeCap.Round)
                        drawLine(Color.Black.copy(alpha = 0.45f), elbow + Offset(4f, 6f), tip + Offset(4f, 6f), strokeWidth = 8f, cap = StrokeCap.Round)

                        // Counterweight & gimbal base
                        drawLine(Color(0xFF9EA6B6), counter, pivot, strokeWidth = 10f, cap = StrokeCap.Round)
                        drawCircle(Color(0xFF22252E), size.minDimension * 0.072f, pivot)
                        drawCircle(Color(0xFFD4DAE5), size.minDimension * 0.052f, pivot)
                        drawCircle(Color(0xFF111114), size.minDimension * 0.022f, pivot)

                        // S-tube aluminum arm
                        drawLine(Color(0xFFE6EBF5), pivot, elbow, strokeWidth = 7f, cap = StrokeCap.Round)
                        drawLine(Color(0xFFD0D6E2), elbow, tip, strokeWidth = 6.5f, cap = StrokeCap.Round)
                        // Headshell cartridge
                        drawCircle(Color(0xFF1A1D26), 11f, tip)
                        drawCircle(accent, 5.5f, tip)
                    }
                }
            }
        }

        NowPlayingLayout.CD_JEWEL -> {
            // Photorealistic Clear Polycarbonate CD Jewel Case with ridged hinge spine & rainbow optical CD
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .fillMaxSize(0.88f)
                        .aspectRatio(1.08f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF222632), Color(0xFF141720), Color(0xFF1D2230)),
                            ),
                        )
                        .border(2.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .padding(8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    // Authentic clear multi-ridge jewel case left hinge spine
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxHeight()
                            .width(20.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFF11131A))
                            .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(3.dp))
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        repeat(18) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.75f)
                                    .height(1.5.dp)
                                    .background(Color.White.copy(alpha = 0.24f)),
                            )
                        }
                    }

                    // Spinning rainbow holographic compact disc inside molded dark tray
                    Box(
                        modifier = Modifier
                            .padding(start = 22.dp)
                            .fillMaxSize(0.90f)
                            .aspectRatio(1f)
                            .rotate(spinDeg * 1.4f)
                            .clip(CircleShape)
                            .background(
                                Brush.sweepGradient(
                                    listOf(
                                        Color(0xFFE2E8F0),
                                        Color(0xFF67E8F9),
                                        Color(0xFFF472B6),
                                        Color(0xFFD9F99D),
                                        Color(0xFFC084FC),
                                        Color(0xFFE2E8F0),
                                    ),
                                ),
                            )
                            .border(2.dp, Color.White.copy(alpha = 0.8f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        AsyncImage(
                            model = coverModel,
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(0.84f).clip(CircleShape),
                        )
                        // Translucent inner polycarbonate mirror ring + tray hub teeth
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val c = Offset(size.width / 2f, size.height / 2f)
                            drawCircle(Color.White.copy(alpha = 0.26f), size.minDimension * 0.18f, c, style = Stroke(4f))
                            drawCircle(Color(0xFF141720), size.minDimension * 0.11f, c)
                            for (t in 0..7) {
                                val a = (t * 45.0) * PI / 180.0
                                drawLine(
                                    Color.White.copy(alpha = 0.55f),
                                    Offset(c.x + (cos(a) * size.minDimension * 0.06f).toFloat(), c.y + (sin(a) * size.minDimension * 0.06f).toFloat()),
                                    Offset(c.x + (cos(a) * size.minDimension * 0.11f).toFloat(), c.y + (sin(a) * size.minDimension * 0.11f).toFloat()),
                                    strokeWidth = 2.5f,
                                )
                            }
                        }
                    }

                    // Diagonal polycarbonate jewel-lid reflection streak
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.14f),
                            start = Offset(size.width * 0.14f, 0f),
                            end = Offset(size.width * 0.88f, size.height * 0.42f),
                            strokeWidth = 28f,
                        )
                    }
                }
            }
        }

        NowPlayingLayout.WALKMAN -> {
            // Iconic brushed anodized cobalt-blue TPS-L2 portable cassette player
            Box(
                modifier = modifier
                    .fillMaxHeight(0.92f)
                    .aspectRatio(0.72f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF28466E), Color(0xFF1A2F4D), Color(0xFF122138)),
                        ),
                    )
                    .border(2.dp, Color(0xFF7FA6D6).copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                    .padding(12.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    // Brushed silver aluminum top faceplate + HOT LINE orange switch
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFFD6DBE4), Color(0xFFF0F3F8), Color(0xFFB5BCC8)),
                                ),
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "STEREO CASSETTE",
                            color = Color(0xFF162030),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = if (preview) 6.sp else 9.sp,
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFFFF6B2B))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "HOT LINE",
                                color = Color.White,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black,
                                fontSize = if (preview) 5.sp else 7.sp,
                            )
                        }
                    }

                    // Recessed polycarbonate cassette viewing bay with live album art & twin spools
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 10.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0A0F18))
                            .border(2.dp, Color(0xFF8FA8C8).copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                    ) {
                        AsyncImage(
                            model = coverModel,
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            alpha = 0.32f,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val r = (size.minDimension * 0.22f).coerceAtLeast(16f)
                            val topReel = Offset(size.width * 0.5f, size.height * 0.30f)
                            val botReel = Offset(size.width * 0.5f, size.height * 0.70f)
                            // Magnetic tape loop
                            drawLine(Color(0xFF6B4226), Offset(topReel.x - r * 0.9f, topReel.y), Offset(botReel.x - r * 0.9f, botReel.y), 3.5f)
                            drawLine(Color(0xFF6B4226), Offset(topReel.x + r * 0.9f, topReel.y), Offset(botReel.x + r * 0.9f, botReel.y), 3.5f)
                            listOf(topReel to spinDeg, botReel to spinDeg * 1.18f).forEach { (c, deg) ->
                                drawCircle(Color(0xFF171C24), r * 1.38f, c)
                                drawCircle(Color(0xFFD8DEE9), r, c, style = Stroke(3.5f))
                                for (k in 0..5) {
                                    val rad = (deg + k * 60f) * PI / 180.0
                                    drawLine(
                                        Color.White,
                                        Offset(c.x + (cos(rad) * r * 0.3f).toFloat(), c.y + (sin(rad) * r * 0.3f).toFloat()),
                                        Offset(c.x + (cos(rad) * r * 0.9f).toFloat(), c.y + (sin(rad) * r * 0.9f).toFloat()),
                                        strokeWidth = 3f,
                                    )
                                }
                                drawCircle(Color(0xFF0B0E14), r * 0.28f, c)
                            }
                            // Diagonal acrylic reflection streak
                            drawLine(
                                Color.White.copy(alpha = 0.16f),
                                Offset(size.width * 0.12f, size.height * 0.08f),
                                Offset(size.width * 0.88f, size.height * 0.36f),
                                strokeWidth = 14f,
                            )
                        }
                    }

                    // Bottom embossed logo badge + battery LED
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (isPlaying) Color(0xFFFF3B30) else Color(0xFF4A2525)),
                            )
                            Text(
                                text = "BATT / PLAY",
                                color = Color(0xFFB5C7E0),
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (preview) 5.sp else 8.sp,
                            )
                        }
                        Text(
                            text = "TPS-L2",
                            color = Color.White.copy(alpha = 0.85f),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = if (preview) 6.sp else 10.sp,
                        )
                    }
                }
            }
        }

        NowPlayingLayout.REEL_TO_REEL -> {
            // Studer/Revox 15 IPS Studio Master Reel-to-Reel Deck with dual warm analog VU meters
            Column(
                modifier = modifier
                    .fillMaxSize(0.95f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF2B2C30), Color(0xFF1C1D20), Color(0xFF151518)),
                        ),
                    )
                    .border(2.dp, Color(0xFF8B909C).copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Twin 10.5" NAB Aluminum Master Reels
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.62f),
                ) {
                    val r = (minOf(size.width * 0.22f, size.height * 0.44f)).coerceAtLeast(22f)
                    val leftC = Offset(size.width * 0.27f, size.height * 0.46f)
                    val rightC = Offset(size.width * 0.73f, size.height * 0.46f)
                    val guideL = Offset(size.width * 0.16f, size.height * 0.88f)
                    val guideR = Offset(size.width * 0.84f, size.height * 0.88f)
                    val head = Offset(size.width * 0.50f, size.height * 0.90f)
                    // Ferric master tape path across guides & headblock
                    drawLine(Color(0xFF5A3724), Offset(leftC.x - r * 0.85f, leftC.y + r * 0.3f), guideL, 3.5f)
                    drawLine(Color(0xFF5A3724), guideL, head, 3.5f)
                    drawLine(Color(0xFF5A3724), head, guideR, 3.5f)
                    drawLine(Color(0xFF5A3724), guideR, Offset(rightC.x + r * 0.85f, rightC.y + r * 0.3f), 3.5f)
                    // Tension rollers & brushed headblock
                    listOf(guideL, guideR).forEach { g ->
                        drawCircle(Color(0xFFC8CDD6), 7f, g)
                        drawCircle(Color(0xFF181A1F), 3f, g)
                    }
                    drawRoundRect(
                        color = Color(0xFFB4BAC6),
                        topLeft = Offset(head.x - 24f, head.y - 11f),
                        size = Size(48f, 18f),
                        cornerRadius = CornerRadius(4f, 4f),
                    )
                    // Aluminum 3-spoke NAB flanges
                    listOf(leftC to spinDeg, rightC to spinDeg * 0.94f).forEach { (c, deg) ->
                        drawCircle(Color(0xFF3E2A1E), r * 0.96f, c)
                        drawCircle(Color(0xFFD5DAE3), r, c, style = Stroke(5f))
                        drawCircle(Color(0xFFC4C9D4), r * 0.42f, c)
                        for (spoke in 0..2) {
                            val a = (deg + spoke * 120f) * PI / 180.0
                            drawLine(
                                Color(0xFFE6EAF2),
                                Offset(c.x + (cos(a) * r * 0.38f).toFloat(), c.y + (sin(a) * r * 0.38f).toFloat()),
                                Offset(c.x + (cos(a) * r * 0.95f).toFloat(), c.y + (sin(a) * r * 0.95f).toFloat()),
                                strokeWidth = 10f,
                                cap = StrokeCap.Butt,
                            )
                        }
                        drawCircle(Color(0xFF1C1D22), r * 0.16f, c)
                    }
                }

                // Lower Studio Deck Panel: Twin Backlit Warm-Amber VU Meters + Mini Sleeve
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.38f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF121316))
                        .border(1.5.dp, Color(0xFF474A54), RoundedCornerShape(10.dp))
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
                            .clip(RoundedCornerShape(6.dp))
                            .border(1.5.dp, Color(0xFF6B707D), RoundedCornerShape(6.dp)),
                    )
                    listOf(0f, 0.85f).forEach { phaseOffset ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFFFFD27D), Color(0xFFF3AF4A)),
                                    ),
                                )
                                .border(1.5.dp, Color(0xFF2C2214), RoundedCornerShape(6.dp)),
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                                val pivot = Offset(size.width * 0.5f, size.height * 0.95f)
                                val needleLen = size.height * 0.82f
                                val swing = if (isPlaying) {
                                    -0.55f + 0.95f * ((sin(beatPhase * 1.7f + phaseOffset) + 1f) * 0.5f)
                                } else -0.68f
                                val angle = (-PI / 2.0) + swing.toDouble()
                                // Scale arc
                                drawArc(
                                    color = Color(0xFF2B2113),
                                    startAngle = 215f,
                                    sweepAngle = 75f,
                                    useCenter = false,
                                    topLeft = Offset(size.width * 0.1f, size.height * 0.25f),
                                    size = Size(size.width * 0.8f, size.height * 0.9f),
                                    style = Stroke(2f),
                                )
                                drawArc(
                                    color = Color(0xFFD92B2B),
                                    startAngle = 290f,
                                    sweepAngle = 35f,
                                    useCenter = false,
                                    topLeft = Offset(size.width * 0.1f, size.height * 0.25f),
                                    size = Size(size.width * 0.8f, size.height * 0.9f),
                                    style = Stroke(2.5f),
                                )
                                drawLine(
                                    color = Color(0xFF1A140C),
                                    start = pivot,
                                    end = Offset(
                                        pivot.x + (cos(angle) * needleLen).toFloat(),
                                        pivot.y + (sin(angle) * needleLen).toFloat(),
                                    ),
                                    strokeWidth = 2.6f,
                                    cap = StrokeCap.Round,
                                )
                            }
                        }
                    }
                }
            }
        }

        NowPlayingLayout.MINIDISC -> {
            // Sony MZ-R Brushed-Titanium Square Optical MiniDisc Player + Cyan Backlit LCD
            Box(
                modifier = modifier
                    .fillMaxSize(0.88f)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFFDCE1EA), Color(0xFFA8B1C0), Color(0xFF838C9C)),
                        ),
                    )
                    .border(2.5.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                    .padding(14.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    // Recessed cyan-backlit segmented LCD readout bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF0A2433))
                            .border(2.dp, Color(0xFF566070), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (isPlaying) "MDLP  SP  STEREO" else "MDLP  PAUSE",
                            color = Color(0xFF52F3FF),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = if (preview) 6.sp else 10.sp,
                        )
                        Text(
                            text = "ATRAC3+",
                            color = Color(0xFF9AF7FF),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (preview) 6.sp else 9.sp,
                        )
                    }

                    // Translucent MiniDisc cartridge bay + metallic sliding shutter + spinning optical disc
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 10.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF151922))
                            .border(2.dp, Color(0xFF6B7485), RoundedCornerShape(12.dp))
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // MiniDisc album cartridge label
                        AsyncImage(
                            model = coverModel,
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .weight(0.56f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.5.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(8.dp)),
                        )
                        // Sliding silver shutter revealing spinning holographic MD platter
                        Box(
                            modifier = Modifier
                                .weight(0.44f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF0B0E14)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.92f)
                                    .aspectRatio(1f)
                                    .rotate(spinDeg * 1.6f)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.sweepGradient(
                                            listOf(
                                                Color(0xFF6EE7F9),
                                                Color(0xFFC084FC),
                                                Color(0xFFF472B6),
                                                Color(0xFFCCFF00),
                                                Color(0xFF6EE7F9),
                                            ),
                                        ),
                                    )
                                    .border(2.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(if (preview) 16.dp else 28.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFD0D6E0))
                                        .border(2.dp, Color(0xFF39414E), CircleShape),
                                )
                            }
                        }
                    }

                    // Bottom engraved aluminum footer
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "MINIDISC WALKMAN",
                            color = Color(0xFF1F2633),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = if (preview) 6.sp else 9.sp,
                        )
                        Text(
                            text = "MZ-R900",
                            color = Color(0xFF2C3648),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (preview) 6.sp else 9.sp,
                        )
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
