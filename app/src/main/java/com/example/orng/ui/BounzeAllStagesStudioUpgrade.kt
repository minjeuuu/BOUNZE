package com.example.orng.ui

import coil.compose.AsyncImage
import com.example.orng.data.TrackEntity
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private fun studioReadableOn(bg: Color): Color {
    val l = bg.luminance()
    val cDark = (max(l, 0.01f) + 0.05f) / (min(l, 0.01f) + 0.05f)
    val cLight = (max(l, 0.96f) + 0.05f) / (min(l, 0.96f) + 0.05f)
    return if (cLight >= cDark) Color(0xFFFAF9F6) else Color(0xFF111114)
}

private fun studioFormatTime(ms: Long): String {
    val sec = ms.coerceAtLeast(0L) / 1000L
    val m = sec / 60L
    val s = sec % 60L
    return if (s < 10L) "$m:0$s" else "$m:$s"
}

private fun studioResolveCodec(rawFmt: Any?, rawPath: Any?): String {
    val combined = "${rawFmt?.toString().orEmpty()} ${rawPath?.toString().orEmpty()}".uppercase(Locale.US)
    return when {
        combined.contains("FLAC") -> "FLAC"
        combined.contains("ALAC") -> "ALAC"
        combined.contains("WAV") -> "WAV"
        combined.contains("DSD") -> "DSD"
        combined.contains("OPUS") -> "OPUS"
        combined.contains("AAC") || combined.contains("M4A") -> "AAC"
        combined.contains("MP3") -> "MP3"
        else -> "AUDIO"
    }
}

private fun studioTelemetrySummary(track: TrackEntity?): List<String> {
    val codec = studioResolveCodec(track?.codec, track?.uriString)
    val rawRate = (track?.sampleRateHz as? Number)?.toInt() ?: 48000
    val rateKhz = if (rawRate > 1000) rawRate / 1000f else rawRate.toFloat()
    val depth = (track?.bitDepth as? Number)?.toInt() ?: 24
    val rawBr = (track?.bitrateKbps as? Number)?.toInt() ?: 0
    val br = if (rawBr > 10_000) rawBr / 1000 else rawBr
    return buildList {
        add(codec)
        if (depth > 0) add("$depth-bit")
        if (rateKhz > 0f) add(String.format(Locale.US, "%.1f kHz", rateKhz))
        if (br > 0) add("$br kbps")
    }
}

@Composable
private fun StudioStageCoverArt(
    model: Any?,
    fallbackColor: Color,
    modifier: Modifier = Modifier
) {
    if (model != null && model.toString().isNotBlank()) {
        AsyncImage(
            model = model,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier.background(fallbackColor))
    }
}

@Composable
private fun StudioTinyDot(color: Color) {
    Canvas(modifier = Modifier.size(3.dp)) {
        drawCircle(color = color, radius = size.minDimension / 2f)
    }
}

@Composable
private fun StudioTelemetryPill(
    parts: List<String>,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0x52090A0E))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        parts.take(4).forEachIndexed { idx, label ->
            if (idx > 0) {
                Spacer(modifier = Modifier.width(6.dp))
                StudioTinyDot(textColor.copy(alpha = 0.45f))
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                color = textColor.copy(alpha = 0.88f),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun BounzeEdgeToEdgeStageBackdrop(
    track: TrackEntity?,
    modifier: Modifier = Modifier,
    content: @Composable (BounzeStageAtmosphere) -> Unit
) {
    val titleText = track?.title?.toString().orEmpty()
    val artistText = track?.artist?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, "$titleText|$artistText")

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.00f to atmosphere.midWash,
                    0.48f to atmosphere.deepWash,
                    1.00f to Color(0xFF0A0B0F)
                )
            )
    ) {
        content(atmosphere)
    }
}

@Composable
fun BounzeCoverflowVinylStudioStage(
    track: TrackEntity?,
    queue: List<TrackEntity> = emptyList(),
    isPlaying: Boolean,
    envelope: Any? = null,
    reducedMotion: Boolean = false,
    onTogglePlay: () -> Unit = {},
    onNext: () -> Unit = {},
    onPrev: () -> Unit = {},
    onSelectTrack: (TrackEntity) -> Unit = {},
    edgeToEdge: Boolean = true,
    modifier: Modifier = Modifier
) {
    val titleText = track?.title?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = track?.artist?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, "$titleText|$artistText")
    val telemetry = remember(track) { studioTelemetrySummary(track) }

    val currentIndex = remember(track, queue) {
        val tid = track?.id
        if (tid == null) -1 else queue.indexOfFirst { it.id == tid }
    }
    val prevTrack = if (currentIndex > 0) queue.getOrNull(currentIndex - 1) else null
    val nextTrack = if (currentIndex >= 0 && currentIndex < queue.lastIndex) queue.getOrNull(currentIndex + 1) else queue.firstOrNull { it.id != track?.id }

    var discAngle by remember { mutableStateOf(0f) }
    var angularVel by remember { mutableStateOf(if (isPlaying) 42f else 0f) }
    var dragAccum by remember { mutableStateOf(0f) }

    LaunchedEffect(isPlaying, reducedMotion) {
        if (reducedMotion) {
            angularVel = 0f
            return@LaunchedEffect
        }
        val target = if (isPlaying) 42f else 0f
        var lastNs = 0L
        while (isPlaying || angularVel > 0.3f) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    angularVel += (target - angularVel) * (1f - exp(-5.0f * dt))
                    discAngle = (discAngle + dt * angularVel) % 360f
                }
                lastNs = ns
            }
        }
        if (!isPlaying) angularVel = 0f
    }

    val discPeek by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.38f,
        animationSpec = spring(dampingRatio = 0.74f, stiffness = 175f),
        label = "coverflow_disc_peek"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .then(if (edgeToEdge) Modifier else Modifier.clip(RoundedCornerShape(24.dp)))
            .background(
                Brush.verticalGradient(
                    0.0f to atmosphere.midWash,
                    0.56f to atmosphere.deepWash,
                    1.0f to Color(0xFF0A0B0F)
                )
            )
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onDragEnd = {
                        if (dragAccum < -68f) onNext()
                        else if (dragAccum > 68f) onPrev()
                        dragAccum = 0f
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        dragAccum += dragAmount
                    }
                )
            }
            .padding(vertical = 16.dp)
    ) {
        BoxWithConstraints(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(274.dp)
        ) {
            val sleeveSize = minOf(maxWidth * 0.56f, 224.dp)
            val sideSize = sleeveSize * 0.72f

            if (prevTrack != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = (-22).dp)
                        .size(sideSize)
                        .graphicsLayer {
                            rotationY = 38f
                            cameraDistance = 14f * density
                            alpha = 0.58f
                        }
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.5.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                        .clickable { onSelectTrack(prevTrack) }
                ) {
                    StudioStageCoverArt(
                        model = prevTrack.artUri,
                        fallbackColor = atmosphere.deepWash,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            if (nextTrack != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .offset(x = 22.dp)
                        .size(sideSize)
                        .graphicsLayer {
                            rotationY = -38f
                            cameraDistance = 14f * density
                            alpha = 0.58f
                        }
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.5.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                        .clickable { onSelectTrack(nextTrack) }
                ) {
                    StudioStageCoverArt(
                        model = nextTrack.artUri,
                        fallbackColor = atmosphere.deepWash,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                val peekDp = sleeveSize * (0.14f + 0.28f * discPeek)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .offset(x = peekDp)
                        .size(sleeveSize * 0.94f)
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { rotationZ = discAngle }
                    ) {
                        val r = size.minDimension / 2f
                        val c = Offset(size.width / 2f, size.height / 2f)
                        drawCircle(Color(0xFF0E0F14), r, c)
                        for (g in 1..20) {
                            val frac = 0.36f + (g / 20f) * 0.60f
                            drawCircle(
                                color = if (g % 4 == 0) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.45f),
                                radius = r * frac,
                                center = c,
                                style = Stroke(1.1f)
                            )
                        }
                        drawCircle(atmosphere.accent.copy(alpha = 0.85f), r * 0.33f, c)
                        drawCircle(Color(0xFF101116), r * 0.08f, c)
                    }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r = size.minDimension / 2f
                        val c = Offset(size.width / 2f, size.height / 2f)
                        rotate(degrees = -30f, pivot = c) {
                            drawCircle(
                                brush = Brush.sweepGradient(
                                    0.00f to Color.Transparent,
                                    0.08f to Color.White.copy(alpha = 0.22f),
                                    0.17f to Color.Transparent,
                                    0.50f to Color.Transparent,
                                    0.58f to Color.White.copy(alpha = 0.16f),
                                    0.67f to Color.Transparent,
                                    1.00f to Color.Transparent
                                ),
                                radius = r,
                                center = c
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .offset(x = -(sleeveSize * 0.10f * discPeek))
                        .size(sleeveSize)
                        .clip(RoundedCornerShape(16.dp))
                        .border(2.dp, Color.White.copy(alpha = 0.26f), RoundedCornerShape(16.dp))
                        .clickable(onClick = onTogglePlay)
                ) {
                    StudioStageCoverArt(
                        model = coverModel,
                        fallbackColor = atmosphere.midWash,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    0.0f to Color.White.copy(alpha = 0.14f),
                                    0.35f to Color.Transparent,
                                    1.0f to Color.Black.copy(alpha = 0.26f)
                                )
                            )
                    )
                }
            }
        }

        StudioTelemetryPill(telemetry, Color(0xFFFAF9F6))
    }
}

private enum class IpodChassisFinish(val label: String, val bodyTop: Color, val bodyBottom: Color, val wheelBg: Color, val wheelInk: Color) {
    SILVER("SILVER", Color(0xFFE5E8F0), Color(0xFFB8BECB), Color(0xFFFAFBFD), Color(0xFF424754)),
    OBSIDIAN("BLACK", Color(0xFF272A34), Color(0xFF14161D), Color(0xFF1C1E26), Color(0xFFDCE0EA)),
    ACID("ACID", Color(0xFFC8FF2E), Color(0xFF8CC416), Color(0xFF15171D), Color(0xFFC8FF2E))
}

@Composable
fun BounzeIpodClassicStudioStage(
    track: TrackEntity?,
    queue: List<TrackEntity> = emptyList(),
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    volume: Float = 0.75f,
    envelope: Any? = null,
    onTogglePlay: () -> Unit = {},
    onNext: () -> Unit = {},
    onPrev: () -> Unit = {},
    onSeekMs: (Long) -> Unit = {},
    onVolumeChange: (Float) -> Unit = {},
    onSelectTrack: (TrackEntity) -> Unit = {},
    edgeToEdge: Boolean = true,
    modifier: Modifier = Modifier
) {
    val titleText = track?.title?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = track?.artist?.toString().orEmpty()
    val albumText = track?.album?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, "$titleText|$artistText")
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    var finish by remember { mutableStateOf(IpodChassisFinish.SILVER) }
    var showQueueMenu by remember { mutableStateOf(false) }
    var lastWheelAngle by remember { mutableStateOf<Float?>(null) }

    val trackIdx = remember(track, queue) {
        val tid = track?.id
        if (tid == null) 1 else (queue.indexOfFirst { it.id == tid }.coerceAtLeast(0) + 1)
    }
    val totalTracks = queue.size.coerceAtLeast(1)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .then(if (edgeToEdge) Modifier else Modifier.clip(RoundedCornerShape(24.dp)))
            .background(
                Brush.verticalGradient(
                    0.0f to atmosphere.midWash,
                    0.55f to atmosphere.deepWash,
                    1.0f to Color(0xFF0A0B0F)
                )
            )
            .padding(vertical = 14.dp, horizontal = 16.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .width(278.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(Brush.verticalGradient(listOf(finish.bodyTop, finish.bodyBottom)))
                .border(2.dp, Color(0xFF111114), RoundedCornerShape(26.dp))
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0E131A))
                    .border(2.5.dp, Color(0xFF111114), RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (showQueueMenu) "UP NEXT" else "NOW PLAYING",
                        color = Color(0xFF9AC8FF),
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "$trackIdx of $totalTracks  |  VOL ${(volume.coerceIn(0f, 1f) * 100).toInt()}%",
                        color = Color(0xFFFAF9F6).copy(alpha = 0.72f),
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                if (showQueueMenu && queue.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        queue.take(4).forEach { qItem ->
                            val active = qItem.id == track?.id
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(if (active) Color(0xFF2E7CF6) else Color.Transparent)
                                    .clickable {
                                        onSelectTrack(qItem)
                                        showQueueMenu = false
                                    }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = qItem.title.toString(),
                                    color = Color(0xFFFAF9F6),
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.Black else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        StudioStageCoverArt(
                            model = coverModel,
                            fallbackColor = atmosphere.midWash,
                            modifier = Modifier
                                .size(66.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(titleText, color = Color(0xFFFAF9F6), fontSize = 13.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(artistText, color = Color(0xFFC2C8D6), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (albumText.isNotBlank()) {
                                Text(albumText, color = Color(0xFF8A92A4), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF222A38))
                            .pointerInput(durationMs) {
                                detectHorizontalDragGestures { change, _ ->
                                    if (durationMs > 0L) {
                                        val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        onSeekMs((frac * durationMs).toLong())
                                    }
                                }
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .fillMaxHeight()
                                .background(Brush.horizontalGradient(listOf(Color(0xFF56B4FF), atmosphere.accent)))
                        )
                    }
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(studioFormatTime(positionMs), color = Color(0xFF9EA6B8), fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                        Text(studioFormatTime(durationMs), color = Color(0xFF9EA6B8), fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                    }
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(164.dp)
                    .clip(CircleShape)
                    .background(finish.wheelBg)
                    .border(2.dp, Color(0xFF111114), CircleShape)
                    .pointerInput(volume) {
                        detectDragGestures(
                            onDragEnd = { lastWheelAngle = null },
                            onDragCancel = { lastWheelAngle = null },
                            onDrag = { change, _ ->
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val cur = atan2((change.position.y - cy).toDouble(), (change.position.x - cx).toDouble()).toFloat()
                                val prev = lastWheelAngle
                                if (prev != null) {
                                    var delta = cur - prev
                                    if (delta > PI.toFloat()) delta -= (2f * PI.toFloat())
                                    if (delta < -PI.toFloat()) delta += (2f * PI.toFloat())
                                    onVolumeChange((volume + delta * 0.14f).coerceIn(0f, 1f))
                                }
                                lastWheelAngle = cur
                            }
                        )
                    }
            ) {
                Text(
                    text = "MENU",
                    color = finish.wheelInk,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                        .clickable { showQueueMenu = !showQueueMenu }
                )
                Text(
                    text = "PREV",
                    color = finish.wheelInk,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 10.dp)
                        .clickable(onClick = onPrev)
                )
                Text(
                    text = "NEXT",
                    color = finish.wheelInk,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 10.dp)
                        .clickable(onClick = onNext)
                )
                Text(
                    text = if (isPlaying) "PAUSE" else "PLAY",
                    color = finish.wheelInk,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                        .clickable(onClick = onTogglePlay)
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(finish.bodyTop, finish.bodyBottom)))
                        .border(1.8.dp, Color(0xFF111114), CircleShape)
                        .clickable {
                            val all = IpodChassisFinish.values()
                            finish = all[(finish.ordinal + 1) % all.size]
                        }
                ) {
                    Text(
                        text = finish.label.take(3),
                        color = if (finish == IpodChassisFinish.OBSIDIAN) Color(0xFFFAF9F6) else Color(0xFF111114),
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

private enum class BookPaperStyle(val label: String, val pageBg: Color, val ink: Color) {
    IVORY("IVORY", Color(0xFFF6F1E4), Color(0xFF171614)),
    OBSIDIAN("NOIR", Color(0xFF16171E), Color(0xFFFAF9F6)),
    KRAFT("KRAFT", Color(0xFFE7D6BA), Color(0xFF1D1711)),
    ACID("ACID", Color(0xFFC8FF2E), Color(0xFF111114))
}

@Composable
fun BounzeBookSpreadStudioStage(
    track: TrackEntity?,
    queue: List<TrackEntity> = emptyList(),
    activeLyricLine: String = "",
    onSelectTrack: (TrackEntity) -> Unit = {},
    edgeToEdge: Boolean = true,
    modifier: Modifier = Modifier
) {
    val titleText = track?.title?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = track?.artist?.toString().orEmpty()
    val albumText = track?.album?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, "$titleText|$artistText")
    val telemetry = remember(track) { studioTelemetrySummary(track) }
    var paper by remember { mutableStateOf(BookPaperStyle.IVORY) }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .then(if (edgeToEdge) Modifier else Modifier.clip(RoundedCornerShape(24.dp)))
            .background(Brush.verticalGradient(listOf(atmosphere.midWash, atmosphere.deepWash, Color(0xFF0A0B0F))))
            .padding(horizontal = 12.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(254.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(paper.pageBg)
                .border(2.dp, Color(0xFF111114), RoundedCornerShape(14.dp))
        ) {
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(12.dp)
            ) {
                StudioStageCoverArt(
                    model = coverModel,
                    fallbackColor = atmosphere.midWash,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(146.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.5.dp, paper.ink.copy(alpha = 0.28f), RoundedCornerShape(8.dp))
                )
                Column {
                    Text(titleText, color = paper.ink, fontSize = 14.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(artistText, color = paper.ink.copy(alpha = 0.72f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (albumText.isNotBlank()) {
                        Text(albumText, color = paper.ink.copy(alpha = 0.54f), fontSize = 10.sp, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            Box(
                modifier = Modifier
                    .width(2.dp)
                    .fillMaxHeight()
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Black.copy(alpha = 0.24f), Color.Transparent)
                        )
                    )
            )

            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("LINER NOTES", color = paper.ink.copy(alpha = 0.56f), fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(paper.ink.copy(alpha = 0.10f))
                            .clickable {
                                val all = BookPaperStyle.values()
                                paper = all[(paper.ordinal + 1) % all.size]
                            }
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(paper.label, color = paper.ink, fontSize = 8.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
                    }
                }

                if (activeLyricLine.isNotBlank()) {
                    Text(
                        text = activeLyricLine,
                        color = paper.ink,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("SIDE A TRACKLIST", color = paper.ink.copy(alpha = 0.52f), fontSize = 8.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
                    queue.take(4).forEachIndexed { idx, qItem ->
                        val active = qItem.id == track?.id
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (active) atmosphere.accent.copy(alpha = 0.35f) else Color.Transparent)
                                .clickable { onSelectTrack(qItem) }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = String.format(Locale.US, "%02d ", idx + 1),
                                color = paper.ink.copy(alpha = 0.55f),
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = qItem.title.toString(),
                                color = paper.ink,
                                fontSize = 10.sp,
                                fontWeight = if (active) FontWeight.Black else FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        StudioTelemetryPill(telemetry, Color(0xFFFAF9F6))
    }
}

@Composable
fun BounzeEditorialGalleryStudioStage(
    track: TrackEntity?,
    isPlaying: Boolean,
    envelope: Any? = null,
    activeLyric: String = "",
    onTogglePlay: () -> Unit = {},
    edgeToEdge: Boolean = true,
    modifier: Modifier = Modifier
) {
    val titleText = track?.title?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = track?.artist?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, "$titleText|$artistText")
    val fgPrimary = remember(atmosphere.deepWash) { studioReadableOn(atmosphere.deepWash) }
    val telemetry = remember(track) { studioTelemetrySummary(track) }

    val breathScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.045f else 1.0f,
        animationSpec = tween(durationMillis = 850),
        label = "editorial_gallery_breath"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(352.dp)
            .then(if (edgeToEdge) Modifier else Modifier.clip(RoundedCornerShape(24.dp)))
            .background(atmosphere.deepWash)
            .clickable(onClick = onTogglePlay)
    ) {
        StudioStageCoverArt(
            model = coverModel,
            fallbackColor = atmosphere.midWash,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = breathScale
                    scaleY = breathScale
                }
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.00f to Color(0x52000000),
                        0.22f to Color.Transparent,
                        0.56f to Color.Transparent,
                        0.82f to atmosphere.deepWash.copy(alpha = 0.80f),
                        1.00f to atmosphere.deepWash
                    )
                )
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            if (activeLyric.isNotBlank()) {
                Text(
                    text = activeLyric,
                    color = fgPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StudioTelemetryPill(telemetry, fgPrimary)
        }
    }
}

private enum class CassetteShellStyle(val label: String, val shellTint: Color, val edgeTint: Color) {
    SMOKE("SMOKE", Color(0xE01A1C24), Color(0xFF3E4252)),
    FROST("FROST", Color(0xCCE2E6F0), Color(0xFFFFFFFF)),
    AMBER("AMBER", Color(0xCC3C2312), Color(0xFFFFB25E)),
    CHROME("CHROME", Color(0xD8272B36), Color(0xFFB4BCCB)),
    NEON("ACID", Color(0xCC1E2C12), Color(0xFFC8FF2E))
}

@Composable
fun BounzeCassetteDeckStudioStage(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    envelope: Any? = null,
    reducedMotion: Boolean = false,
    onTogglePlay: () -> Unit = {},
    onSeekMs: (Long) -> Unit = {},
    onRewind: () -> Unit = {},
    onFastForward: () -> Unit = {},
    edgeToEdge: Boolean = true,
    modifier: Modifier = Modifier
) {
    val titleText = track?.title?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = track?.artist?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, "$titleText|$artistText")
    val telemetry = remember(track) { studioTelemetrySummary(track) }
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    var shellStyle by remember { mutableStateOf(CassetteShellStyle.SMOKE) }
    var phase by remember { mutableStateOf(0f) }
    var reelVel by remember { mutableStateOf(if (isPlaying) 1f else 0f) }

    LaunchedEffect(isPlaying, reducedMotion) {
        if (reducedMotion) {
            reelVel = 0f
            return@LaunchedEffect
        }
        val target = if (isPlaying) 1f else 0f
        var lastNs = 0L
        while (isPlaying || reelVel > 0.02f) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    reelVel += (target - reelVel) * (1f - exp(-6.0f * dt))
                    phase = (phase + dt * reelVel) % 3600f
                }
                lastNs = ns
            }
        }
        if (!isPlaying) reelVel = 0f
    }

    val leftReelAngle = (phase * 118f) % 360f
    val rightReelAngle = (phase * (92f + progress * 34f)) % 360f
    val vuL = if (isPlaying && !reducedMotion) (0.48f + 0.36f * abs(sin(phase * 6.2f)) + 0.14f * abs(cos(phase * 11.4f))).coerceIn(0.08f, 0.98f) else 0.06f
    val vuR = if (isPlaying && !reducedMotion) (0.46f + 0.34f * abs(cos(phase * 5.7f)) + 0.16f * abs(sin(phase * 12.1f))).coerceIn(0.08f, 0.98f) else 0.06f
    val tapeCounter = ((positionMs / 250L) % 10000L).toInt()
    val containerShape = if (edgeToEdge) RoundedCornerShape(0.dp) else RoundedCornerShape(24.dp)

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(containerShape)
            .background(
                Brush.verticalGradient(
                    0.0f to atmosphere.midWash,
                    0.55f to atmosphere.deepWash,
                    1.0f to Color(0xFF0A0B0F)
                )
            )
            .padding(vertical = 12.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF0A0D0C))
                        .border(1.2.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "%04d", tapeCounter),
                        color = atmosphere.accent,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black
                    )
                }
                Text("CrO2 TYPE II", color = Color(0xFFFAF9F6).copy(alpha = 0.72f), fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x660B0C10))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
                    .clickable {
                        val all = CassetteShellStyle.values()
                        shellStyle = all[(shellStyle.ordinal + 1) % all.size]
                    }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(shellStyle.label, color = atmosphere.accent, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .height(214.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(shellStyle.shellTint)
                .border(2.dp, shellStyle.edgeTint.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                .clickable(onClick = onTogglePlay)
        ) {
            val isFrost = shellStyle == CassetteShellStyle.FROST
            val labelFg = if (isFrost) Color(0xFF14151B) else Color(0xFFFAF9F6)

            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                listOf(Offset(18f, 18f), Offset(w - 18f, 18f), Offset(18f, h - 18f), Offset(w - 18f, h - 18f)).forEach { pt ->
                    drawCircle(Color(0xFF2B2E38), 6.5f, pt)
                    drawLine(Color(0xFF757A89), Offset(pt.x - 4f, pt.y - 4f), Offset(pt.x + 4f, pt.y + 4f), 1.8f)
                }
            }

            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isFrost) Color(0xEEFFFFFF) else Color(0xCC11131A))
                        .border(1.2.dp, atmosphere.accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    StudioStageCoverArt(
                        model = coverModel,
                        fallbackColor = atmosphere.midWash,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(titleText, color = labelFg, fontSize = 13.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(artistText.ifBlank { "SIDE A  STUDIO MASTER" }, color = labelFg.copy(alpha = 0.68f), fontSize = 10.sp, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text("SIDE A", color = atmosphere.accent, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(86.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0A0B0F))
                        .border(1.5.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                        .pointerInput(durationMs) {
                            detectHorizontalDragGestures { change, _ ->
                                if (durationMs > 0L) {
                                    val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    onSeekMs((frac * durationMs).toLong())
                                }
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val cy = h * 0.50f
                        val leftCenter = Offset(w * 0.25f, cy)
                        val rightCenter = Offset(w * 0.75f, cy)
                        val hubR = h * 0.24f
                        val maxPackR = h * 0.44f
                        val leftPackR = hubR + (maxPackR - hubR) * (1f - progress)
                        val rightPackR = hubR + (maxPackR - hubR) * progress

                        drawLine(Color(0xFF4A3628), Offset(leftCenter.x, cy + leftPackR * 0.85f), Offset(rightCenter.x, cy + rightPackR * 0.85f), 3.5f)
                        drawLine(Color(0xFF3A291E), Offset(leftCenter.x, cy - leftPackR * 0.85f), Offset(rightCenter.x, cy - rightPackR * 0.85f), 2.5f)

                        fun drawReel(center: Offset, packR: Float, angleDeg: Float) {
                            drawCircle(Color(0xFF281D16), packR, center)
                            for (ring in 1..4) {
                                val r = hubR + (packR - hubR) * (ring / 4f)
                                drawCircle(Color.White.copy(alpha = 0.06f), r, center, style = Stroke(1f))
                            }
                            drawCircle(Color(0xFFECEEF4), hubR, center)
                            drawCircle(Color(0xFF121319), hubR * 0.62f, center)
                            rotate(degrees = angleDeg, pivot = center) {
                                for (k in 0 until 6) {
                                    val a = (k * 60.0) * (PI / 180.0)
                                    val inner = Offset(center.x + (hubR * 0.35f * cos(a)).toFloat(), center.y + (hubR * 0.35f * sin(a)).toFloat())
                                    val outer = Offset(center.x + (hubR * 0.90f * cos(a)).toFloat(), center.y + (hubR * 0.90f * sin(a)).toFloat())
                                    drawLine(Color(0xFFECEEF4), inner, outer, 4.2f, StrokeCap.Round)
                                }
                            }
                        }

                        drawReel(leftCenter, leftPackR, leftReelAngle)
                        drawReel(rightCenter, rightPackR, rightReelAngle)

                        val barLeft = w * 0.38f
                        val barRight = w * 0.62f
                        drawLine(Color.White.copy(alpha = 0.16f), Offset(barLeft, h * 0.86f), Offset(barRight, h * 0.86f), 4f, StrokeCap.Round)
                        drawLine(atmosphere.accent, Offset(barLeft, h * 0.86f), Offset(barLeft + (barRight - barLeft) * progress, h * 0.86f), 4f, StrokeCap.Round)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("L" to vuL, "R" to vuR).forEach { (ch, level) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xCC0D0E13))
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Text(ch, color = Color(0xFFA8ADBA), fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
                            Canvas(modifier = Modifier.weight(1f).height(10.dp)) {
                                val segs = 12
                                val gap = 3f
                                val segW = (size.width - gap * (segs - 1)) / segs
                                val lit = (level * segs).toInt().coerceIn(0, segs)
                                for (i in 0 until segs) {
                                    val col = when {
                                        i >= lit -> Color.White.copy(alpha = 0.10f)
                                        i >= 10 -> Color(0xFFFF453A)
                                        i >= 8 -> Color(0xFFFFD84D)
                                        else -> atmosphere.accent
                                    }
                                    drawRoundRect(col, Offset(i * (segW + gap), 0f), Size(segW, size.height), CornerRadius(2f, 2f))
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            listOf("REW" to onRewind, (if (isPlaying) "PAUSE" else "PLAY") to onTogglePlay, "FF" to onFastForward).forEachIndexed { idx, (label, act) ->
                val primary = idx == 1
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(if (primary) 1.3f else 1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (primary) atmosphere.accent else Color(0xFF1A1C24))
                        .border(1.dp, if (primary) Color.Transparent else Color.White.copy(alpha = 0.18f), RoundedCornerShape(50))
                        .clickable(onClick = act)
                ) {
                    Text(label, color = if (primary) Color(0xFF111114) else Color(0xFFFAF9F6), fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            StudioTelemetryPill(telemetry, Color(0xFFFAF9F6))
        }
    }
}

private enum class CdTrayStyle(val label: String, val trayColor: Color) {
    CRYSTAL("CRYSTAL", Color(0xFF1B1F29)),
    OBSIDIAN("OBSIDIAN", Color(0xFF0E0F14)),
    PRISM("PRISM", Color(0xFF211C2D)),
    GOLD("GOLD", Color(0xFF282012))
}

@Composable
fun BounzeCdJewelCaseStudioStage(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long = 0L,
    durationMs: Long = 1L,
    envelope: Any? = null,
    reducedMotion: Boolean = false,
    onTogglePlay: () -> Unit = {},
    progressFraction: Float = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f,
    playbackSpeed: Float = 1f,
    onTapOpenLyrics: () -> Unit = {},
    edgeToEdge: Boolean = true,
    modifier: Modifier = Modifier
) {
    val titleText = track?.title?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = track?.artist?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, "$titleText|$artistText")
    val telemetry = remember(track) { studioTelemetrySummary(track) }

    var trayStyle by remember { mutableStateOf(CdTrayStyle.CRYSTAL) }
    var angle by remember { mutableStateOf(0f) }
    var vel by remember { mutableStateOf(if (isPlaying) 54f else 0f) }

    LaunchedEffect(isPlaying, playbackSpeed, reducedMotion) {
        if (reducedMotion) {
            vel = 0f
            return@LaunchedEffect
        }
        val target = if (isPlaying) 54f * playbackSpeed.coerceIn(0.5f, 2.2f) else 0f
        var lastNs = 0L
        while (isPlaying || vel > 0.3f) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    vel += (target - vel) * (1f - exp(-4.8f * dt))
                    angle = (angle + dt * vel) % 360f
                }
                lastNs = ns
            }
        }
        if (!isPlaying) vel = 0f
    }

    val laserOffset by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 140f),
        label = "cd_laser_sled"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(344.dp)
            .then(if (edgeToEdge) Modifier else Modifier.clip(RoundedCornerShape(24.dp)))
            .background(Brush.verticalGradient(listOf(atmosphere.midWash, atmosphere.deepWash, Color(0xFF0A0B0F))))
    ) {
        val caseSize = minOf(maxWidth - 28.dp, 292.dp)
        val discSize = caseSize * 0.85f

        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-8).dp)
                .size(width = caseSize, height = caseSize * 0.92f)
                .clip(RoundedCornerShape(14.dp))
                .background(trayStyle.trayColor.copy(alpha = 0.88f))
                .border(1.5.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(14.dp))
                .clickable(onClick = onTogglePlay)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val spineW = size.width * 0.085f
                drawRect(Color.Black.copy(alpha = 0.34f), Offset.Zero, Size(spineW, size.height))
                for (i in 0..22) {
                    val y = size.height * (i / 22f)
                    drawLine(Color.White.copy(alpha = 0.09f), Offset(0f, y), Offset(spineW, y), 1.4f)
                }
                drawLine(Color.White.copy(alpha = 0.20f), Offset(spineW, 0f), Offset(spineW, size.height), 1.5f)
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = 8.dp)
                    .size(discSize)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = angle }
                        .clip(CircleShape)
                ) {
                    StudioStageCoverArt(
                        model = coverModel,
                        fallbackColor = atmosphere.midWash,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                ) {
                    val r = size.minDimension / 2f
                    val c = Offset(size.width / 2f, size.height / 2f)
                    rotate(degrees = -26f, pivot = c) {
                        val sheenColors = if (trayStyle == CdTrayStyle.GOLD) {
                            listOf(Color.Transparent, Color(0x40FFD84D), Color(0x34FFFFFF), Color.Transparent, Color(0x38FFB84D), Color.Transparent)
                        } else {
                            listOf(Color.Transparent, Color(0x34FF7AE6), Color(0x3874F7FF), Color(0x34D4FF62), Color.Transparent, Color(0x3274F7FF), Color(0x28FF9E7D), Color.Transparent)
                        }
                        drawCircle(Brush.sweepGradient(sheenColors, c), r, c)
                    }
                    drawCircle(Color.White.copy(alpha = 0.32f), r * 0.992f, c, style = Stroke(2.6f))
                    drawCircle(Color(0x55FFFFFF), r * 0.29f, c, style = Stroke(2f))
                    drawCircle(Color(0xAA101218), r * 0.26f, c)
                    drawCircle(Color(0xFF0A0B0F), r * 0.14f, c)
                    drawCircle(Color.White.copy(alpha = 0.35f), r * 0.14f, c, style = Stroke(2f))

                    val laserX = c.x + r * (0.34f + laserOffset * 0.56f)
                    drawCircle(atmosphere.accent.copy(alpha = if (isPlaying) 0.45f else 0.12f), 11f, Offset(laserX, c.y))
                    drawCircle(if (isPlaying) atmosphere.accent else Color(0xFF666B78), 3.2f, Offset(laserX, c.y))
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(14.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0x660B0C10))
                .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(50))
                .clickable {
                    val all = CdTrayStyle.values()
                    trayStyle = all[(trayStyle.ordinal + 1) % all.size]
                }
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(trayStyle.label, color = atmosphere.accent, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        ) {
            StudioTelemetryPill(telemetry, Color(0xFFFAF9F6))
        }
    }
}

private enum class MiniDiscTint(val label: String, val tint: Color) {
    COBALT("COBALT", Color(0xCC162844)),
    SMOKE("SMOKE", Color(0xD91A1D25)),
    LIME("ACID", Color(0xCC1E3218)),
    CRYSTAL("CRYSTAL", Color(0xCC2C3140))
}

@Composable
fun BounzeMiniDiscDeckStudioStage(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long = 0L,
    durationMs: Long = 1L,
    envelope: Any? = null,
    reducedMotion: Boolean = false,
    onTogglePlay: () -> Unit = {},
    onSeekMs: (Long) -> Unit = {},
    onNext: () -> Unit = {},
    onPrev: () -> Unit = {},
    edgeToEdge: Boolean = true,
    modifier: Modifier = Modifier
) {
    val titleText = track?.title?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = track?.artist?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, "$titleText|$artistText")
    val telemetry = remember(track) { studioTelemetrySummary(track) }
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    var mdTint by remember { mutableStateOf(MiniDiscTint.COBALT) }
    var phase by remember { mutableStateOf(0f) }

    LaunchedEffect(isPlaying, reducedMotion) {
        if (!isPlaying || reducedMotion) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    phase = (phase + ((ns - lastNs) / 1_000_000_000f)) % 3600f
                }
                lastNs = ns
            }
        }
    }

    val shutterOpen by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 190f),
        label = "md_shutter"
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .then(if (edgeToEdge) Modifier else Modifier.clip(RoundedCornerShape(24.dp)))
            .background(Brush.verticalGradient(listOf(atmosphere.midWash, atmosphere.deepWash, Color(0xFF0A0B0F))))
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF090D0D))
                .border(1.2.dp, atmosphere.accent.copy(alpha = 0.40f), RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("ATRAC HI-MD  LP2", color = atmosphere.accent, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
                    Text(titleText, color = Color(0xFFFAF9F6), fontSize = 13.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Canvas(modifier = Modifier.width(68.dp).height(24.dp)) {
                    val bars = 10
                    val gap = 3f
                    val bw = (size.width - gap * (bars - 1)) / bars
                    for (i in 0 until bars) {
                        val hFrac = if (isPlaying && !reducedMotion) (0.20f + 0.78f * abs(sin(phase * 5.2f + i * 0.72f))).coerceIn(0.12f, 1f) else 0.14f
                        val bh = size.height * hFrac
                        drawRoundRect(atmosphere.accent, Offset(i * (bw + gap), size.height - bh), Size(bw, bh), CornerRadius(2f, 2f))
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.12f))
                    .pointerInput(durationMs) {
                        detectHorizontalDragGestures { change, _ ->
                            if (durationMs > 0L) {
                                val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                onSeekMs((frac * durationMs).toLong())
                            }
                        }
                    }
            ) {
                Box(modifier = Modifier.fillMaxWidth(progress).fillMaxHeight().background(atmosphere.accent))
            }
        }

        Box(
            modifier = Modifier
                .size(204.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(mdTint.tint)
                .border(2.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                .clickable(onClick = onTogglePlay)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(164.dp)
                    .graphicsLayer { rotationZ = (phase * 140f) % 360f }
                    .clip(CircleShape)
            ) {
                StudioStageCoverArt(
                    model = coverModel,
                    fallbackColor = atmosphere.midWash,
                    modifier = Modifier.fillMaxSize()
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.minDimension / 2f
                    val c = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(Color(0x55FFFFFF), r * 0.22f, c)
                    drawCircle(Color(0xFF121319), r * 0.11f, c)
                }
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val shutterW = size.width * 0.30f
                val slideY = shutterOpen * size.height * 0.14f
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFF9EA3B0), Color(0xFFECEEF4), Color(0xFF7B808E))),
                    topLeft = Offset(size.width - shutterW - 10f, 8f + slideY),
                    size = Size(shutterW, size.height * 0.74f),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                drawRoundRect(
                    color = Color(0xFF14151B),
                    topLeft = Offset(size.width - shutterW * 0.68f - 10f, size.height * 0.30f + slideY),
                    size = Size(shutterW * 0.36f, size.height * 0.24f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x800B0C10))
                    .clickable {
                        val all = MiniDiscTint.values()
                        mdTint = all[(mdTint.ordinal + 1) % all.size]
                    }
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(mdTint.label, color = atmosphere.accent, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("PREV" to onPrev, (if (isPlaying) "PAUSE" else "PLAY") to onTogglePlay, "NEXT" to onNext).forEachIndexed { idx, (label, act) ->
                val primary = idx == 1
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(if (primary) 1.3f else 1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (primary) atmosphere.accent else Color(0xFF1A1C24))
                        .border(1.dp, if (primary) Color.Transparent else Color.White.copy(alpha = 0.18f), RoundedCornerShape(50))
                        .clickable(onClick = act)
                ) {
                    Text(label, color = if (primary) Color(0xFF111114) else Color(0xFFFAF9F6), fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
                }
            }
        }

        StudioTelemetryPill(telemetry, Color(0xFFFAF9F6))
    }
}

@Composable
fun BounzeReelToReelStudioStage(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    playbackSpeed: Float = 1f,
    reducedMotion: Boolean = false,
    onTogglePlay: () -> Unit = {},
    onSpeedChange: (Float) -> Unit = {},
    edgeToEdge: Boolean = true,
    modifier: Modifier = Modifier
) {
    val titleText = track?.title?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = track?.artist?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, "$titleText|$artistText")
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    var phase by remember { mutableStateOf(0f) }
    LaunchedEffect(isPlaying, playbackSpeed, reducedMotion) {
        if (!isPlaying || reducedMotion) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    phase = (phase + dt * playbackSpeed.coerceIn(0.5f, 2.2f)) % 3600f
                }
                lastNs = ns
            }
        }
    }

    val leftAngle = (phase * 78f) % 360f
    val rightAngle = (phase * (64f + progress * 24f)) % 360f
    val vuNeedleL = if (isPlaying && !reducedMotion) -38f + 72f * abs(sin(phase * 4.8f)) else -44f
    val vuNeedleR = if (isPlaying && !reducedMotion) -38f + 72f * abs(cos(phase * 4.4f)) else -44f

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .then(if (edgeToEdge) Modifier else Modifier.clip(RoundedCornerShape(24.dp)))
            .background(Brush.verticalGradient(listOf(Color(0xFF23252E), Color(0xFF15171E), Color(0xFF0B0C10))))
            .padding(vertical = 12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clickable(onClick = onTogglePlay)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cy = h * 0.48f
                val reelR = minOf(w * 0.22f, h * 0.42f)
                val leftC = Offset(w * 0.26f, cy)
                val rightC = Offset(w * 0.74f, cy)
                val headCenter = Offset(w * 0.50f, h * 0.85f)

                drawLine(Color(0xFF4F3828), Offset(leftC.x - reelR * 0.75f, cy + reelR * 0.65f), Offset(headCenter.x - 36f, headCenter.y), 3.5f)
                drawLine(Color(0xFF4F3828), Offset(headCenter.x + 36f, headCenter.y), Offset(rightC.x + reelR * 0.75f, cy + reelR * 0.65f), 3.5f)

                fun drawNabReel(c: Offset, angle: Float, fillFrac: Float) {
                    val packR = reelR * (0.42f + 0.50f * fillFrac)
                    drawCircle(Color(0xFF261C15), packR, c)
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0xFFD8DCE6), Color(0xFF8B909E), Color(0xFF4B4F5B)), c, reelR),
                        radius = reelR,
                        center = c,
                        style = Stroke(width = reelR * 0.14f)
                    )
                    rotate(degrees = angle, pivot = c) {
                        for (s in 0 until 3) {
                            val a = (s * 120.0) * (PI / 180.0)
                            val pEnd = Offset(c.x + (reelR * 0.92f * cos(a)).toFloat(), c.y + (reelR * 0.92f * sin(a)).toFloat())
                            drawLine(Color(0xFFC5C9D4), c, pEnd, reelR * 0.16f, StrokeCap.Butt)
                        }
                    }
                    drawCircle(Color(0xFF14151B), reelR * 0.24f, c)
                    drawCircle(atmosphere.accent, reelR * 0.08f, c)
                }

                drawNabReel(leftC, leftAngle, 1f - progress)
                drawNabReel(rightC, rightAngle, progress)

                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFF7D828F), Color(0xFFECEEF4), Color(0xFF6B707D))),
                    topLeft = Offset(headCenter.x - 42f, headCenter.y - 18f),
                    size = Size(84f, 34f),
                    cornerRadius = CornerRadius(8f, 8f)
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            listOf("VU LEFT" to vuNeedleL, "VU RIGHT" to vuNeedleR).forEach { (lbl, deg) ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF2B2214))
                        .border(1.5.dp, Color(0xFF7B6742), RoundedCornerShape(10.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val pivot = Offset(size.width / 2f, size.height * 0.92f)
                        drawArc(
                            color = Color(0xFFFFD885).copy(alpha = 0.55f),
                            startAngle = 215f,
                            sweepAngle = 110f,
                            useCenter = false,
                            topLeft = Offset(size.width * 0.14f, size.height * 0.20f),
                            size = Size(size.width * 0.72f, size.height * 1.1f),
                            style = Stroke(3f, cap = StrokeCap.Round)
                        )
                        rotate(degrees = deg, pivot = pivot) {
                            drawLine(Color(0xFFFF5A36), pivot, Offset(pivot.x, size.height * 0.18f), 3.2f, StrokeCap.Round)
                        }
                        drawCircle(Color(0xFF141210), 6f, pivot)
                    }
                    Text(lbl, color = Color(0xFFFFE5A8), fontSize = 8.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.TopStart).padding(horizontal = 7.dp, vertical = 4.dp))
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            listOf(1.0f to "7.5 IPS", 1.35f to "15 IPS", 1.75f to "30 IPS").forEach { (spd, label) ->
                val active = abs(playbackSpeed - spd) < 0.12f
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (active) atmosphere.accent else Color(0xFF1B1D26))
                        .clickable { onSpeedChange(spd) }
                ) {
                    Text(label, color = if (active) Color(0xFF111114) else Color(0xFFFAF9F6), fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

private enum class PolaroidStock(val label: String, val frameBg: Color, val ink: Color) {
    CLASSIC("CLASSIC", Color(0xFFFAF8F2), Color(0xFF151519)),
    NOIR("NOIR", Color(0xFF14151B), Color(0xFFFAF9F6)),
    CHROME("CHROME", Color(0xFFDDE2EC), Color(0xFF111218)),
    ACID("ACID", Color(0xFFC8FF2E), Color(0xFF111114))
}

@Composable
fun BounzePolaroidInstantStage(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    reducedMotion: Boolean = false,
    onTapOpenLyrics: () -> Unit = {},
    edgeToEdge: Boolean = true,
    modifier: Modifier = Modifier
) {
    val titleText = track?.title?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = track?.artist?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, "$titleText|$artistText")
    var stock by remember { mutableStateOf(PolaroidStock.CLASSIC) }
    var swayPhase by remember { mutableStateOf(0f) }

    LaunchedEffect(isPlaying, reducedMotion) {
        if (!isPlaying || reducedMotion) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    swayPhase = (swayPhase + ((ns - lastNs) / 1_000_000_000f)) % 3600f
                }
                lastNs = ns
            }
        }
    }

    val tiltDeg = if (isPlaying && !reducedMotion) sin(swayPhase * 0.9f) * 2.2f else -1.5f

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .height(344.dp)
            .then(if (edgeToEdge) Modifier else Modifier.clip(RoundedCornerShape(24.dp)))
            .background(Brush.verticalGradient(listOf(atmosphere.softGlow.copy(alpha = 0.72f), atmosphere.deepWash, Color(0xFF0A0B0F))))
            .padding(vertical = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .width(268.dp)
                .graphicsLayer { rotationZ = tiltDeg }
                .clip(RoundedCornerShape(10.dp))
                .background(stock.frameBg)
                .border(2.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                .clickable(onClick = onTapOpenLyrics)
                .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 16.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth().height(232.dp).clip(RoundedCornerShape(6.dp))) {
                StudioStageCoverArt(model = coverModel, fallbackColor = atmosphere.midWash, modifier = Modifier.fillMaxSize())
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val sweepX = size.width * ((swayPhase * 0.14f) % 1.6f - 0.3f)
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.16f), Color.Transparent),
                            start = Offset(sweepX - 70f, 0f),
                            end = Offset(sweepX + 70f, size.height)
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(titleText, color = stock.ink, fontSize = 15.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(artistText, color = stock.ink.copy(alpha = 0.70f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(studioFormatTime(positionMs), color = stock.ink.copy(alpha = 0.65f), fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(14.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0x660B0C10))
                .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(50))
                .clickable {
                    val all = PolaroidStock.values()
                    stock = all[(stock.ordinal + 1) % all.size]
                }
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(stock.label, color = atmosphere.accent, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
        }
    }
}

private enum class PhosphorMode(val label: String, val beam: Color) {
    ACID("ACID", Color(0xFFC8FF2E)),
    GREEN("PHOSPHOR", Color(0xFF47FF8A)),
    AMBER("AMBER", Color(0xFFFFB84D)),
    CYAN("CYAN", Color(0xFF66E6FF))
}

@Composable
fun BounzeCrtOscilloscopeStage(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    reducedMotion: Boolean = false,
    onTapOpenLyrics: () -> Unit = {},
    edgeToEdge: Boolean = true,
    modifier: Modifier = Modifier
) {
    val titleText = track?.title?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = track?.artist?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val telemetry = remember(track) { studioTelemetrySummary(track) }

    var phosphor by remember { mutableStateOf(PhosphorMode.ACID) }
    var phase by remember { mutableStateOf(0f) }

    LaunchedEffect(isPlaying, reducedMotion) {
        if (!isPlaying || reducedMotion) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    phase = (phase + ((ns - lastNs) / 1_000_000_000f)) % 3600f
                }
                lastNs = ns
            }
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .then(if (edgeToEdge) Modifier else Modifier.clip(RoundedCornerShape(24.dp)))
            .background(Color(0xFF0A0D0E))
            .padding(14.dp)
            .clickable(onClick = onTapOpenLyrics)
    ) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                StudioStageCoverArt(
                    model = coverModel,
                    fallbackColor = Color(0xFF1A2024),
                    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(8.dp)).border(1.2.dp, phosphor.beam.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                )
                Column {
                    Text(titleText, color = phosphor.beam, fontSize = 13.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(artistText.ifBlank { "DUAL-TRACE SCOPE" }, color = phosphor.beam.copy(alpha = 0.65f), fontSize = 10.sp, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(phosphor.beam.copy(alpha = 0.16f))
                    .border(1.dp, phosphor.beam.copy(alpha = 0.65f), RoundedCornerShape(50))
                    .clickable {
                        val all = PhosphorMode.values()
                        phosphor = all[(phosphor.ordinal + 1) % all.size]
                    }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(phosphor.label, color = phosphor.beam, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
            }
        }

        Box(modifier = Modifier.fillMaxWidth().height(144.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF050809)).border(1.5.dp, phosphor.beam.copy(alpha = 0.35f), RoundedCornerShape(14.dp))) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cy = h / 2f
                for (gx in 1..7) {
                    val x = w * (gx / 8f)
                    drawLine(phosphor.beam.copy(alpha = 0.10f), Offset(x, 0f), Offset(x, h), 1f)
                }
                for (gy in 1..3) {
                    val y = h * (gy / 4f)
                    drawLine(phosphor.beam.copy(alpha = 0.10f), Offset(0f, y), Offset(w, y), 1f)
                }
                val wave = Path()
                val pts = 72
                val amp = if (isPlaying && !reducedMotion) h * 0.34f else h * 0.04f
                for (i in 0..pts) {
                    val f = i.toFloat() / pts
                    val x = w * f
                    val env = sin(f * PI).toFloat()
                    val y = cy + amp * env * (0.62f * sin(f * 18f + phase * 8.5f) + 0.38f * cos(f * 31f - phase * 12.2f))
                    if (i == 0) wave.moveTo(x, y) else wave.lineTo(x, y)
                }
                drawPath(wave, phosphor.beam.copy(alpha = 0.28f), style = Stroke(8f, cap = StrokeCap.Round))
                drawPath(wave, phosphor.beam, style = Stroke(2.8f, cap = StrokeCap.Round))
            }
        }

        Box(modifier = Modifier.fillMaxWidth().height(68.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF050809)).border(1.2.dp, phosphor.beam.copy(alpha = 0.28f), RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 8.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val bands = 20
                val gap = 4f
                val bw = (size.width - gap * (bands - 1)) / bands
                for (i in 0 until bands) {
                    val energy = if (isPlaying && !reducedMotion) (0.16f + 0.78f * abs(sin(phase * 5.8f + i * 0.55f)) * (1f - abs(i - 9f) / 14f)).coerceIn(0.10f, 0.96f) else 0.08f
                    val bh = size.height * energy
                    val x = i * (bw + gap)
                    drawRoundRect(phosphor.beam.copy(alpha = 0.85f), Offset(x, size.height - bh), Size(bw, bh), CornerRadius(2.5f, 2.5f))
                    drawRect(Color.White.copy(alpha = 0.85f), Offset(x, (size.height - bh - 5f).coerceAtLeast(0f)), Size(bw, 2.5f))
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            StudioTelemetryPill(telemetry, phosphor.beam)
        }
    }
}

@Composable
fun BounzePosterEditorialStage(
    track: TrackEntity?,
    isPlaying: Boolean,
    progressFraction: Float,
    onTapOpenLyrics: () -> Unit = {},
    edgeToEdge: Boolean = true,
    modifier: Modifier = Modifier
) {
    BounzeLpPhotoStage(
        track = track,
        isPlaying = isPlaying,
        progressFraction = progressFraction,
        onTapOpenLyrics = onTapOpenLyrics,
        edgeToEdge = edgeToEdge,
        modifier = modifier
    )
}

@Composable
fun BounzeBoomboxStudioStage(
    track: TrackEntity?,
    isPlaying: Boolean,
    reducedMotion: Boolean = false,
    onTogglePlay: () -> Unit = {},
    edgeToEdge: Boolean = true,
    modifier: Modifier = Modifier
) {
    val titleText = track?.title?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = track?.artist?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val atmosphere = rememberBounzeStageAtmosphere(coverModel, "$titleText|$artistText")
    val telemetry = remember(track) { studioTelemetrySummary(track) }

    var phase by remember { mutableStateOf(0f) }
    LaunchedEffect(isPlaying, reducedMotion) {
        if (!isPlaying || reducedMotion) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    phase = (phase + ((ns - lastNs) / 1_000_000_000f)) % 3600f
                }
                lastNs = ns
            }
        }
    }

    val bassPulse = if (isPlaying && !reducedMotion) (abs(sin(phase * 7.8f)) * 0.08f) else 0f

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .then(if (edgeToEdge) Modifier else Modifier.clip(RoundedCornerShape(24.dp)))
            .background(Brush.verticalGradient(listOf(atmosphere.midWash, Color(0xFF14151C), Color(0xFF0A0B0F))))
            .padding(14.dp)
            .clickable(onClick = onTogglePlay)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF1A1C24))
                .border(2.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 14.dp)
        ) {
            listOf(0, 1).forEach { side ->
                if (side == 1) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.weight(1f).fillMaxHeight().padding(horizontal = 8.dp)
                    ) {
                        StudioStageCoverArt(
                            model = coverModel,
                            fallbackColor = atmosphere.midWash,
                            modifier = Modifier.size(74.dp).clip(RoundedCornerShape(10.dp)).border(1.5.dp, atmosphere.accent.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        )
                        Canvas(modifier = Modifier.fillMaxWidth().height(34.dp)) {
                            val bars = 8
                            val gap = 3f
                            val bw = (size.width - gap * (bars - 1)) / bars
                            for (b in 0 until bars) {
                                val f = if (isPlaying && !reducedMotion) (0.20f + 0.78f * abs(sin(phase * 6.4f + b * 0.8f))).coerceIn(0.12f, 1f) else 0.12f
                                val bh = size.height * f
                                drawRoundRect(atmosphere.accent, Offset(b * (bw + gap), size.height - bh), Size(bw, bh), CornerRadius(2f, 2f))
                            }
                        }
                    }
                }
                Canvas(modifier = Modifier.size(104.dp).graphicsLayer { scaleX = 1f + bassPulse; scaleY = 1f + bassPulse }) {
                    val r = size.minDimension / 2f
                    val c = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(Color(0xFF0C0D12), r, c)
                    drawCircle(Color(0xFF3E4250), r * 0.94f, c, style = Stroke(5f))
                    drawCircle(Color(0xFF1F222C), r * 0.78f, c)
                    drawCircle(Color(0xFF14161D), r * 0.42f, c)
                    drawCircle(atmosphere.accent.copy(alpha = 0.22f + bassPulse * 2.5f), r * 0.34f, c, style = Stroke(3f))
                    drawCircle(Color(0xFF2D313E), r * 0.24f, c)
                }
            }
        }

        StudioTelemetryPill(telemetry, Color(0xFFFAF9F6))
    }
}
