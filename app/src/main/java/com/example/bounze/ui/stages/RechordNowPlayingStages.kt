package com.example.bounze.ui.stages

import coil.compose.AsyncImage
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
private fun StageArtworkImage(
    coverModel: Any?,
    fallbackColor: Color,
    modifier: Modifier = Modifier,
    customArtworkContent: (@Composable (Modifier) -> Unit)? = null
) {
    if (customArtworkContent != null) {
        customArtworkContent(modifier)
        return
    }
    if (coverModel != null) {
        AsyncImage(
            model = coverModel,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier.background(fallbackColor))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RechordOversizedVinylStage(
    state: RechordStageUiState,
    callbacks: RechordStageCallbacks,
    modifier: Modifier = Modifier,
    customArtworkContent: (@Composable (Modifier) -> Unit)? = null
) {
    val bgDeep = remember(state.dominantBackgroundColor) {
        RechordStagePaletteGuard.deepBackdropFrom(state.dominantBackgroundColor)
    }
    val fgPrimary = remember(bgDeep) { RechordStagePaletteGuard.readableTextOn(bgDeep) }
    val fgMuted = remember(bgDeep) { RechordStagePaletteGuard.mutedTextOn(bgDeep) }
    val accentSafe = remember(state.accentColor, bgDeep) {
        RechordStagePaletteGuard.safeAccentOn(state.accentColor, bgDeep)
    }
    val railContainer = fgPrimary.copy(alpha = 0.14f)
    val railBorder = if (state.useBrutalistChrome) RechordStagePaletteGuard.InkBlack else fgPrimary.copy(alpha = 0.22f)

    var discAngle by remember { mutableStateOf(0f) }
    LaunchedEffect(state.isPlaying) {
        var lastFrameNs = 0L
        while (state.isPlaying) {
            withFrameNanos { frameNs ->
                if (lastFrameNs != 0L) {
                    val deltaSec = (frameNs - lastFrameNs) / 1_000_000_000f
                    discAngle = (discAngle + deltaSec * 28f) % 360f
                }
                lastFrameNs = frameNs
            }
        }
    }

    val targetTonearmAngle = if (state.isPlaying) {
        16f + (state.progressFraction * 12f)
    } else {
        2f
    }
    val tonearmAngle by animateFloatAsState(
        targetValue = targetTonearmAngle,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 220f),
        label = "tonearmAngle"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        state.dominantBackgroundColor.copy(alpha = 0.55f),
                        bgDeep,
                        Color(0xFF141114)
                    )
                )
            )
    ) {
        val screenW = maxWidth
        val discSize = screenW * 1.38f

        Box(
            modifier = Modifier
                .size(discSize)
                .offset(x = -(discSize * 0.34f), y = -(discSize * 0.14f))
                .combinedClickable(
                    onClick = {},
                    onLongClick = callbacks.onLongPressStage
                )
        ) {
            if (state.useBrutalistChrome) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = 6.dp, y = 8.dp)
                        .clip(CircleShape)
                        .background(RechordStagePaletteGuard.InkBlack.copy(alpha = 0.78f))
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = discAngle }
                    .clip(CircleShape)
                    .background(Color(0xFF101013))
                    .border(
                        width = if (state.useBrutalistChrome) 3.dp else 1.5.dp,
                        color = if (state.useBrutalistChrome) RechordStagePaletteGuard.InkBlack else Color.White.copy(alpha = 0.18f),
                        shape = CircleShape
                    )
            ) {
                StageArtworkImage(
                    coverModel = state.coverModel,
                    fallbackColor = state.dominantBackgroundColor,
                    modifier = Modifier.fillMaxSize(),
                    customArtworkContent = customArtworkContent
                )

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)

                    when (state.pressingFinish) {
                        VinylPressingFinish.SHIMMER -> {
                            drawCircle(Color(0xA60E0E12), radius = radius, center = center)
                        }
                        VinylPressingFinish.METALLIC -> {
                            drawCircle(
                                brush = Brush.sweepGradient(
                                    colors = listOf(
                                        Color(0x66222228),
                                        Color(0x44FFFFFF),
                                        Color(0x6616161B),
                                        Color(0x44FFFFFF),
                                        Color(0x66222228)
                                    ),
                                    center = center
                                ),
                                radius = radius,
                                center = center
                            )
                        }
                        VinylPressingFinish.GLITTER -> {
                            drawCircle(Color(0x55121218), radius = radius, center = center)
                            for (i in 0 until 42) {
                                val a = (i * 137.5f) * (PI / 180.0)
                                val dist = radius * (0.28f + (i % 10) * 0.066f)
                                val x = center.x + (dist * cos(a)).toFloat()
                                val y = center.y + (dist * sin(a)).toFloat()
                                drawCircle(Color.White.copy(alpha = 0.35f), radius = 2.2f, center = Offset(x, y))
                            }
                        }
                        VinylPressingFinish.PINWHEEL -> {
                            for (sector in 0 until 8 step 2) {
                                drawArc(
                                    color = state.accentColor.copy(alpha = 0.28f),
                                    startAngle = sector * 45f,
                                    sweepAngle = 45f,
                                    useCenter = true,
                                    topLeft = Offset.Zero,
                                    size = size
                                )
                            }
                        }
                        VinylPressingFinish.TRI_COLOR -> {
                            drawArc(state.accentColor.copy(alpha = 0.26f), 0f, 120f, true, Offset.Zero, size)
                            drawArc(Color.White.copy(alpha = 0.16f), 120f, 120f, true, Offset.Zero, size)
                            drawArc(Color.Black.copy(alpha = 0.34f), 240f, 120f, true, Offset.Zero, size)
                        }
                        VinylPressingFinish.PICTURE_DISC -> Unit
                    }

                    val grooveCount = 26
                    for (i in 1..grooveCount) {
                        val frac = 0.32f + (i.toFloat() / grooveCount) * 0.65f
                        drawCircle(
                            color = if (i % 3 == 0) Color.White.copy(alpha = 0.11f) else Color.Black.copy(alpha = 0.24f),
                            radius = radius * frac,
                            center = center,
                            style = Stroke(width = 1.2f)
                        )
                    }

                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.16f),
                                Color.Transparent,
                                Color.White.copy(alpha = 0.12f),
                                Color.Transparent
                            ),
                            center = center
                        ),
                        radius = radius,
                        center = center
                    )

                    drawCircle(
                        color = Color.Black.copy(alpha = 0.55f),
                        radius = radius * 0.992f,
                        center = center,
                        style = Stroke(width = 8f)
                    )
                    drawCircle(Color(0xFF151519), radius = radius * 0.08f, center = center)
                    drawCircle(Color(0xFFECEAE4), radius = radius * 0.028f, center = center)
                }
            }
        }

        Canvas(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 12.dp, end = 6.dp)
                .width(142.dp)
                .height(355.dp)
        ) {
            val pivotCenter = Offset(size.width * 0.72f, size.height * 0.12f)

            drawRoundRect(
                color = Color(0xCC121216),
                topLeft = Offset(pivotCenter.x - 42f, pivotCenter.y - 46f),
                size = Size(84f, 136f),
                cornerRadius = CornerRadius(42f, 42f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFF2F2F5), Color(0xFFB4B6BE), Color(0xFF565963)),
                    center = pivotCenter,
                    radius = 34f
                ),
                radius = 32f,
                center = pivotCenter
            )
            drawCircle(Color(0xFF282A30), radius = 10f, center = pivotCenter)

            rotate(degrees = tonearmAngle, pivot = pivotCenter) {
                val cwStart = Offset(pivotCenter.x + 8f, pivotCenter.y - 52f)
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFFB5B8C0), Color(0xFFF7F7FA), Color(0xFF838792))),
                    topLeft = Offset(cwStart.x - 16f, cwStart.y),
                    size = Size(32f, 40f),
                    cornerRadius = CornerRadius(8f, 8f)
                )

                val elbow = Offset(pivotCenter.x - 10f, size.height * 0.72f)
                val tip = Offset(pivotCenter.x - 46f, size.height * 0.87f)

                val armShadow = Path().apply {
                    moveTo(pivotCenter.x + 5f, pivotCenter.y + 8f)
                    lineTo(elbow.x + 6f, elbow.y + 8f)
                    lineTo(tip.x + 6f, tip.y + 8f)
                }
                drawPath(armShadow, Color.Black.copy(alpha = 0.42f), style = Stroke(width = 16f, cap = StrokeCap.Round, join = StrokeJoin.Round))

                val armPath = Path().apply {
                    moveTo(pivotCenter.x, pivotCenter.y)
                    lineTo(elbow.x, elbow.y)
                    lineTo(tip.x, tip.y)
                }
                drawPath(
                    path = armPath,
                    brush = Brush.horizontalGradient(listOf(Color(0xFFD0D3DA), Color(0xFFFFFFFF), Color(0xFF9EA2AD))),
                    style = Stroke(width = 12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                val headPath = Path().apply {
                    moveTo(elbow.x - 14f, elbow.y + 24f)
                    lineTo(tip.x + 8f, tip.y - 18f)
                    lineTo(tip.x - 12f, tip.y + 18f)
                    lineTo(tip.x - 36f, tip.y + 6f)
                    close()
                }
                drawPath(headPath, Color(0xFF17171B))
                drawPath(headPath, Color(0xFF3E404A), style = Stroke(width = 2.5f, join = StrokeJoin.Round))
                drawCircle(Color(0xFFEAECEF), radius = 3.2f, center = Offset(tip.x - 6f, tip.y - 1f))
                drawCircle(Color(0xFFEAECEF), radius = 3.2f, center = Offset(tip.x - 16f, tip.y + 5f))

                val liftHook = Path().apply {
                    moveTo(tip.x - 24f, tip.y + 12f)
                    quadraticTo(tip.x - 44f, tip.y + 16f, tip.x - 52f, tip.y + 34f)
                }
                drawPath(liftHook, Color(0xFFE4E6EB), style = Stroke(width = 4.5f, cap = StrokeCap.Round))
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 10.dp)
                .width(38.dp)
                .height(4.5.dp)
                .clip(RoundedCornerShape(50))
                .background(fgPrimary.copy(alpha = 0.34f))
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = 152.dp)
        ) {
            RechordCircleControlButton(
                onClick = callbacks.onToggleOrientationOrStage,
                containerColor = railContainer,
                borderColor = railBorder,
                useBrutalistChrome = state.useBrutalistChrome
            ) {
                VectorOrientationIcon(tint = fgPrimary, size = 21.dp)
            }
            RechordCircleControlButton(
                onClick = callbacks.onOpenOverflowMenu,
                containerColor = railContainer,
                borderColor = railBorder,
                useBrutalistChrome = state.useBrutalistChrome
            ) {
                VectorMoreDotsIcon(tint = fgPrimary, size = 21.dp)
            }
            RechordCircleControlButton(
                onClick = callbacks.onToggleLike,
                containerColor = if (state.isLiked) accentSafe else railContainer,
                borderColor = railBorder,
                useBrutalistChrome = state.useBrutalistChrome
            ) {
                VectorHeartIcon(
                    tint = if (state.isLiked) RechordStagePaletteGuard.readableTextOn(accentSafe) else fgPrimary,
                    filled = state.isLiked,
                    size = 21.dp
                )
            }
            RechordCircleControlButton(
                onClick = callbacks.onPrevious,
                containerColor = railContainer,
                borderColor = railBorder,
                useBrutalistChrome = state.useBrutalistChrome
            ) {
                VectorSkipPrevIcon(tint = fgPrimary, size = 21.dp)
            }
            RechordCircleControlButton(
                onClick = callbacks.onTogglePlayPause,
                containerColor = if (state.useBrutalistChrome) accentSafe else railContainer,
                borderColor = railBorder,
                useBrutalistChrome = state.useBrutalistChrome
            ) {
                val iconTint = if (state.useBrutalistChrome) RechordStagePaletteGuard.readableTextOn(accentSafe) else fgPrimary
                if (state.isPlaying) VectorPauseIcon(iconTint, 22.dp) else VectorPlayIcon(iconTint, 22.dp)
            }
            RechordCircleControlButton(
                onClick = callbacks.onNext,
                containerColor = railContainer,
                borderColor = railBorder,
                useBrutalistChrome = state.useBrutalistChrome
            ) {
                VectorSkipNextIcon(tint = fgPrimary, size = 21.dp)
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 74.dp)
            ) {
                Text(
                    text = state.title,
                    color = fgPrimary,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.basicMarquee(initialDelayMillis = 1500)
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = state.artist,
                    color = fgMuted,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = callbacks.onOpenLyrics)
                        .padding(vertical = 4.dp)
                ) {
                    VectorMusicNoteIcon(tint = fgPrimary.copy(alpha = 0.85f), size = 16.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = state.activeLyricLine.ifBlank { "Just the groove for now" },
                        color = fgPrimary.copy(alpha = 0.85f),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            AudioTelemetryStrip(
                state = state,
                textColor = fgMuted,
                onClick = callbacks.onOpenAudioPipeline
            )

            Spacer(modifier = Modifier.height(16.dp))

            RechordBottomUtilityBar(
                state = state,
                iconTint = fgPrimary.copy(alpha = 0.82f),
                mutedText = fgMuted,
                callbacks = callbacks
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RechordFullBleedLpPhotoStage(
    state: RechordStageUiState,
    callbacks: RechordStageCallbacks,
    modifier: Modifier = Modifier,
    customArtworkContent: (@Composable (Modifier) -> Unit)? = null
) {
    val bgDeep = remember(state.dominantBackgroundColor) {
        RechordStagePaletteGuard.deepBackdropFrom(state.dominantBackgroundColor)
    }
    val fgPrimary = remember(bgDeep) { RechordStagePaletteGuard.readableTextOn(bgDeep) }
    val fgMuted = remember(bgDeep) { RechordStagePaletteGuard.mutedTextOn(bgDeep) }
    val accentSafe = remember(state.accentColor, bgDeep) {
        RechordStagePaletteGuard.safeAccentOn(state.accentColor, bgDeep)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(bgDeep)
    ) {
        val heroHeight = maxHeight * 0.56f

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(heroHeight)
                .combinedClickable(
                    onClick = {},
                    onLongClick = callbacks.onLongPressStage
                )
        ) {
            StageArtworkImage(
                coverModel = state.coverModel,
                fallbackColor = state.dominantBackgroundColor,
                modifier = Modifier.fillMaxSize(),
                customArtworkContent = customArtworkContent
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.48f to Color.Transparent,
                            0.76f to state.dominantBackgroundColor.copy(alpha = 0.72f),
                            1.0f to bgDeep
                        )
                    )
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.50f to Color.Transparent,
                        0.62f to state.dominantBackgroundColor.copy(alpha = 0.30f),
                        1.0f to bgDeep
                    )
                )
        )

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 10.dp)
                .width(38.dp)
                .height(4.5.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.45f))
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 14.dp)
        ) {
            AudioTelemetryStrip(
                state = state,
                textColor = fgPrimary.copy(alpha = 0.85f),
                showQualityBadgeBelow = false,
                onClick = callbacks.onOpenAudioPipeline
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.title,
                        color = accentSafe,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.basicMarquee(initialDelayMillis = 1500)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = state.artist,
                        color = accentSafe.copy(alpha = 0.85f),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                RechordCircleControlButton(
                    onClick = callbacks.onToggleLike,
                    containerColor = fgPrimary.copy(alpha = 0.16f),
                    borderColor = if (state.useBrutalistChrome) RechordStagePaletteGuard.InkBlack else fgPrimary.copy(alpha = 0.25f),
                    useBrutalistChrome = state.useBrutalistChrome,
                    size = 44.dp
                ) {
                    VectorStarIcon(
                        tint = if (state.isLiked) accentSafe else fgPrimary,
                        filled = state.isLiked,
                        size = 19.dp
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                RechordCircleControlButton(
                    onClick = callbacks.onOpenOverflowMenu,
                    containerColor = fgPrimary.copy(alpha = 0.16f),
                    borderColor = if (state.useBrutalistChrome) RechordStagePaletteGuard.InkBlack else fgPrimary.copy(alpha = 0.25f),
                    useBrutalistChrome = state.useBrutalistChrome,
                    size = 44.dp
                ) {
                    VectorMoreDotsIcon(tint = fgPrimary, size = 19.dp)
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = state.activeLyricLine.ifBlank { "Just the groove for now" },
                color = accentSafe,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = callbacks.onOpenLyrics)
                    .padding(vertical = 4.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            RechordSlimSeekBar(
                progressFraction = state.progressFraction,
                activeColor = accentSafe,
                trackColor = fgPrimary.copy(alpha = 0.24f),
                onSeekFraction = { frac ->
                    callbacks.onSeekToMs((frac * state.durationMs).toLong())
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = RechordStagePaletteGuard.formatDuration(state.currentPositionMs),
                    color = accentSafe,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium
                )
                if (state.isLossless || state.isHiRes) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = callbacks.onOpenAudioPipeline)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        VectorLosslessWaveIcon(tint = fgPrimary.copy(alpha = 0.9f), size = 16.dp)
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (state.isHiRes) "Hi-Res Lossless" else "Lossless",
                            color = fgPrimary.copy(alpha = 0.9f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Text(
                    text = RechordStagePaletteGuard.formatRemaining(state.currentPositionMs, state.durationMs),
                    color = accentSafe,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(26.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .clickable(onClick = callbacks.onPrevious)
                ) {
                    VectorSkipPrevIcon(tint = accentSafe, size = 38.dp)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .clickable(onClick = callbacks.onTogglePlayPause)
                ) {
                    if (state.isPlaying) {
                        VectorPauseIcon(tint = accentSafe, size = 44.dp)
                    } else {
                        VectorPlayIcon(tint = accentSafe, size = 44.dp)
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .clickable(onClick = callbacks.onNext)
                ) {
                    VectorSkipNextIcon(tint = accentSafe, size = 38.dp)
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            RechordBottomUtilityBar(
                state = state,
                iconTint = accentSafe,
                mutedText = accentSafe.copy(alpha = 0.8f),
                callbacks = callbacks
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RechordCurvedArcLyricsStage(
    state: RechordStageUiState,
    callbacks: RechordStageCallbacks,
    modifier: Modifier = Modifier,
    customArtworkContent: (@Composable (Modifier) -> Unit)? = null
) {
    val bgDeep = remember(state.dominantBackgroundColor) {
        RechordStagePaletteGuard.deepBackdropFrom(state.dominantBackgroundColor)
    }
    val fgPrimary = remember(bgDeep) { RechordStagePaletteGuard.readableTextOn(bgDeep) }
    val fgMuted = remember(bgDeep) { RechordStagePaletteGuard.mutedTextOn(bgDeep) }
    val accentSafe = remember(state.accentColor, bgDeep) {
        RechordStagePaletteGuard.safeAccentOn(state.accentColor, bgDeep)
    }
    val railContainer = fgPrimary.copy(alpha = 0.14f)
    val railBorder = if (state.useBrutalistChrome) RechordStagePaletteGuard.InkBlack else fgPrimary.copy(alpha = 0.22f)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        state.dominantBackgroundColor.copy(alpha = 0.7f),
                        bgDeep,
                        Color(0xFF151215)
                    )
                )
            )
    ) {
        val arcHeaderHeight = maxHeight * 0.44f

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(arcHeaderHeight)
                .pointerInput(state.durationMs) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        callbacks.onSeekToMs((frac * state.durationMs).toLong())
                    }
                }
                .pointerInput(state.durationMs) {
                    detectHorizontalDragGestures { change, _ ->
                        val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        callbacks.onSeekToMs((frac * state.durationMs).toLong())
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        val w = size.width
                        val h = size.height
                        val clipPath = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(w, 0f)
                            lineTo(w, h * 0.72f)
                            quadraticTo(w * 0.56f, h * 0.98f, 0f, h * 0.96f)
                            close()
                        }
                        drawContext.canvas.save()
                        drawContext.canvas.clipPath(clipPath)
                        this@drawWithContent.drawContent()
                        drawContext.canvas.restore()

                        val trackPath = Path().apply {
                            moveTo(w * 0.10f, h * 0.985f)
                            quadraticTo(w * 0.54f, h * 0.98f, w * 0.90f, h * 0.78f)
                        }
                        drawPath(trackPath, color = Color.White.copy(alpha = 0.28f), style = Stroke(width = 6f, cap = StrokeCap.Round))

                        val progressEndX = w * (0.10f + state.progressFraction * 0.80f)
                        val t = state.progressFraction
                        val inv = 1f - t
                        val progressEndY = (inv * inv * (h * 0.985f)) +
                            (2f * inv * t * (h * 0.98f)) +
                            (t * t * (h * 0.78f))
                        val activePath = Path().apply {
                            moveTo(w * 0.10f, h * 0.985f)
                            quadraticTo(
                                w * (0.10f + t * 0.44f),
                                h * (0.985f - t * 0.04f),
                                progressEndX,
                                progressEndY
                            )
                        }
                        drawPath(
                            activePath,
                            color = if (state.useBrutalistChrome) accentSafe else fgPrimary,
                            style = Stroke(width = 7f, cap = StrokeCap.Round)
                        )
                    }
            ) {
                StageArtworkImage(
                    coverModel = state.coverModel,
                    fallbackColor = state.dominantBackgroundColor,
                    modifier = Modifier.fillMaxSize(),
                    customArtworkContent = customArtworkContent
                )
            }

            Text(
                text = RechordStagePaletteGuard.formatDuration(state.currentPositionMs),
                color = fgPrimary.copy(alpha = 0.82f),
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 12.dp, bottom = 2.dp)
            )
            Text(
                text = RechordStagePaletteGuard.formatDuration(state.durationMs),
                color = fgPrimary.copy(alpha = 0.82f),
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = 52.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = arcHeaderHeight + 16.dp, start = 22.dp, end = 86.dp)
        ) {
            Text(
                text = state.activeLyricLine.ifBlank { "Just the groove for now" },
                color = fgPrimary,
                fontSize = 27.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            if (state.romanizationLine.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = state.romanizationLine,
                    color = fgMuted,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (state.nextLyricLine.isNotBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = state.nextLyricLine,
                    color = fgPrimary.copy(alpha = 0.42f),
                    fontSize = 22.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = 152.dp)
        ) {
            RechordCircleControlButton(callbacks.onToggleOrientationOrStage, railContainer, railBorder, state.useBrutalistChrome) {
                VectorOrientationIcon(fgPrimary, 21.dp)
            }
            RechordCircleControlButton(callbacks.onOpenOverflowMenu, railContainer, railBorder, state.useBrutalistChrome) {
                VectorMoreDotsIcon(fgPrimary, 21.dp)
            }
            RechordCircleControlButton(
                callbacks.onToggleLike,
                if (state.isLiked) accentSafe else railContainer,
                railBorder,
                state.useBrutalistChrome
            ) {
                VectorHeartIcon(
                    if (state.isLiked) RechordStagePaletteGuard.readableTextOn(accentSafe) else fgPrimary,
                    state.isLiked,
                    21.dp
                )
            }
            RechordCircleControlButton(callbacks.onPrevious, railContainer, railBorder, state.useBrutalistChrome) {
                VectorSkipPrevIcon(fgPrimary, 21.dp)
            }
            RechordCircleControlButton(
                callbacks.onTogglePlayPause,
                if (state.useBrutalistChrome) accentSafe else railContainer,
                railBorder,
                state.useBrutalistChrome
            ) {
                val tint = if (state.useBrutalistChrome) RechordStagePaletteGuard.readableTextOn(accentSafe) else fgPrimary
                if (state.isPlaying) VectorPauseIcon(tint, 22.dp) else VectorPlayIcon(tint, 22.dp)
            }
            RechordCircleControlButton(callbacks.onNext, railContainer, railBorder, state.useBrutalistChrome) {
                VectorSkipNextIcon(fgPrimary, 21.dp)
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 74.dp)
            ) {
                Text(
                    text = state.title,
                    color = fgPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.basicMarquee(initialDelayMillis = 1500)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = state.artist,
                    color = fgMuted,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            AudioTelemetryStrip(state = state, textColor = fgMuted, onClick = callbacks.onOpenAudioPipeline)
            Spacer(modifier = Modifier.height(16.dp))
            RechordBottomUtilityBar(state = state, iconTint = fgPrimary.copy(alpha = 0.82f), mutedText = fgMuted, callbacks = callbacks)
        }
    }
}

@Composable
private fun RechordSlimSeekBar(
    progressFraction: Float,
    activeColor: Color,
    trackColor: Color,
    onSeekFraction: (Float) -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(24.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onSeekFraction((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    onSeekFraction((change.position.x / size.width.toFloat()).coerceIn(0f, 1f))
                }
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
        ) {
            val rad = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(trackColor, Offset.Zero, size, rad)
            val activeW = (size.width * progressFraction.coerceIn(0f, 1f)).coerceAtLeast(size.height)
            drawRoundRect(activeColor, Offset.Zero, Size(activeW, size.height), rad)
        }
    }
}

@Composable
private fun AudioTelemetryStrip(
    state: RechordStageUiState,
    textColor: Color,
    showQualityBadgeBelow: Boolean = true,
    onClick: () -> Unit
) {
    val parts = buildList {
        add(state.codec.uppercase())
        if (state.bitDepth > 0) add("${state.bitDepth}-bit")
        if (state.sampleRateKhz > 0f) add(String.format("%.1f kHz", state.sampleRateKhz))
        if (state.bitrateKbps > 0) add("${state.bitrateKbps} kbps")
        if (state.channelLabel.isNotBlank()) add(state.channelLabel)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            parts.forEachIndexed { idx, label ->
                if (idx > 0) {
                    Spacer(modifier = Modifier.width(6.dp))
                    VectorDotSeparator(color = textColor.copy(alpha = 0.75f))
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = label,
                    color = textColor,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
        if (showQualityBadgeBelow && (state.isHiRes || state.isLossless)) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                VectorLosslessWaveIcon(tint = textColor, size = 16.dp)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (state.isHiRes) "Hi-Res Lossless" else "Lossless",
                    color = textColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun RechordBottomUtilityBar(
    state: RechordStageUiState,
    iconTint: Color,
    mutedText: Color,
    callbacks: RechordStageCallbacks
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = callbacks.onOpenLyrics)
            ) {
                VectorLyricsQuoteIcon(tint = iconTint, size = 23.dp)
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = callbacks.onOpenOutputPicker)
            ) {
                VectorCastOutputIcon(
                    tint = iconTint,
                    isWiredOrUsb = state.isWiredOrUsbOutput,
                    size = 23.dp
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = callbacks.onOpenQueue)
            ) {
                VectorQueueListIcon(tint = iconTint, size = 23.dp)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = state.outputDeviceName,
            color = mutedText,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable(onClick = callbacks.onOpenAudioPipeline)
                .padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun RechordNowPlayingStageHost(
    layout: RechordStageLayout,
    state: RechordStageUiState,
    callbacks: RechordStageCallbacks,
    modifier: Modifier = Modifier,
    customArtworkContent: (@Composable (Modifier) -> Unit)? = null
) {
    when (layout) {
        RechordStageLayout.OVERSIZED_VINYL -> RechordOversizedVinylStage(
            state = state,
            callbacks = callbacks,
            modifier = modifier,
            customArtworkContent = customArtworkContent
        )
        RechordStageLayout.FULL_BLEED_LP_PHOTO -> RechordFullBleedLpPhotoStage(
            state = state,
            callbacks = callbacks,
            modifier = modifier,
            customArtworkContent = customArtworkContent
        )
        RechordStageLayout.CURVED_ARC_LYRICS -> RechordCurvedArcLyricsStage(
            state = state,
            callbacks = callbacks,
            modifier = modifier,
            customArtworkContent = customArtworkContent
        )
    }
}
