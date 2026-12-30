package com.example.orng.ui.studio

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.data.TrackEntity
import com.example.ui.theme.LocalOrngTokens
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

// =================================================================================================
// 1. PHOTOREALISTIC OPTICAL CD DISCMAN & DIFFRACTION LASER SLED DECK
// =================================================================================================

@Composable
fun BounzePhotorealCdDiscmanStage(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    reducedMotion: Boolean = false,
    onTogglePlay: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    var discAngle by remember { mutableFloatStateOf(0f) }
    var lidOpen by remember { mutableStateOf(false) }

    LaunchedEffect(isPlaying, reducedMotion) {
        var lastNs = 0L
        while (isPlaying && !reducedMotion) {
            withFrameNanos { now ->
                if (lastNs != 0L) {
                    val dt = (now - lastNs) / 1_000_000_000f
                    discAngle = (discAngle + dt * 155f) % 360f
                }
                lastNs = now
            }
        }
    }

    val laserTrackFrac by animateFloatAsState(
        targetValue = 0.28f + progress * 0.64f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 220f),
        label = "cd_laser_sled",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF151822))
            .border(2.5.dp, Color(0xFF111114), RoundedCornerShape(22.dp)),
    ) {
        BounzeArtworkMeshBackdrop(
            artworkUrl = track?.artUri,
            fallbackSeedColor = Color(0xFF334155),
            trackKey = track?.id ?: "cd",
            reducedMotion = reducedMotion,
            modifier = Modifier.matchParentSize(),
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            // Brushed Titanium Discman Clamshell Chassis
            BoxWithConstraints(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.06f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF3B4252), Color(0xFF232834), Color(0xFF171A24), Color(0xFF2E3440)),
                        ),
                    )
                    .border(2.4.dp, Color(0xFF0B0D12), RoundedCornerShape(24.dp))
                    .clickable(onClick = onTogglePlay)
                    .padding(14.dp),
            ) {
                val discSize = minOf(maxWidth, maxHeight) * 0.90f

                // Recessed Matte Optical Well + Corner Torx Screws
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val pad = 8.dp.toPx()
                    listOf(
                        Offset(pad, pad),
                        Offset(size.width - pad, pad),
                        Offset(pad, size.height - pad),
                        Offset(size.width - pad, size.height - pad),
                    ).forEach { p ->
                        drawCircle(Color(0xFF0F1117), 5.dp.toPx(), p)
                        drawCircle(
                            Brush.radialGradient(listOf(Color(0xFFE2E8F0), Color(0xFF475569)), p - Offset(1f, 1f), 4.dp.toPx()),
                            3.6.dp.toPx(),
                            p,
                        )
                        drawLine(Color(0xFF1E293B), p - Offset(2.2f, 0f), p + Offset(2.2f, 0f), strokeWidth = 1.4f)
                        drawLine(Color(0xFF1E293B), p - Offset(0f, 2.2f), p + Offset(0f, 2.2f), strokeWidth = 1.4f)
                    }
                    // Matte circular well recess
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val wellR = size.minDimension * 0.47f
                    drawCircle(Color(0xFF0A0C11), wellR, c)
                    drawCircle(Color(0xFF475569), wellR, c, style = Stroke(2.2f))
                }

                // Spinning 120mm Compact Disc with Real Iridescent Diffraction & Artwork Print
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(discSize)
                        .graphicsLayer { rotationZ = discAngle }
                        .clip(CircleShape)
                        .border(2.dp, Color(0xFFE2E8F0), CircleShape),
                ) {
                    if (!track?.artUri.isNullOrBlank()) {
                        AsyncImage(
                            model = track?.artUri,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(Brush.sweepGradient(listOf(Color(0xFFCBD5E1), Color(0xFF94A3B8), Color(0xFFF8FAFC), Color(0xFF64748B), Color(0xFFCBD5E1)))),
                        )
                    }

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension / 2f

                        // Optical polycarbonate rainbow diffraction sheen
                        drawCircle(
                            brush = Brush.sweepGradient(
                                0.00f to Color(0x36FFFFFF),
                                0.14f to Color(0x5238BDF8),
                                0.24f to Color(0x4CC084FC),
                                0.34f to Color(0x4CF472B6),
                                0.44f to Color(0x46FDE047),
                                0.54f to Color(0x30FFFFFF),
                                0.68f to Color(0x4E34D399),
                                0.80f to Color(0x4C60A5FA),
                                0.92f to Color(0x44F472B6),
                                1.00f to Color(0x36FFFFFF),
                                center = c,
                            ),
                            radius = r,
                            center = c,
                        )

                        // Concentric optical pit data rings
                        for (i in 1..22) {
                            val frac = 0.33f + (i / 22f) * 0.64f
                            drawCircle(
                                color = if (i % 4 == 0) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.10f),
                                radius = r * frac,
                                center = c,
                                style = Stroke(0.9f),
                            )
                        }

                        // Mirror matrix ring + transparent polycarbonate clamping ring + machined spindle
                        drawCircle(Color(0xFFE2E8F0).copy(alpha = 0.78f), r * 0.30f, c, style = Stroke(width = r * 0.055f))
                        drawCircle(Color(0xFF0F172A).copy(alpha = 0.82f), r * 0.24f, c)
                        drawCircle(Color(0xFFCBD5E1), r * 0.22f, c, style = Stroke(width = 2.4f))
                        // 3 stainless spring ball-bearings on spindle hub
                        for (b in 0 until 3) {
                            val ang = (b * 120.0) * PI / 180.0
                            val bp = Offset(c.x + (r * 0.13f * cos(ang)).toFloat(), c.y + (r * 0.13f * sin(ang)).toFloat())
                            drawCircle(Color(0xFFF8FAFC), r * 0.032f, bp)
                        }
                        drawCircle(
                            Brush.radialGradient(listOf(Color(0xFFFFFFFF), Color(0xFF64748B)), c - Offset(2f, 2f), r * 0.11f),
                            r * 0.095f,
                            c,
                        )
                        drawCircle(Color(0xFF0A0C12), r * 0.042f, c)
                    }
                }

                // Optical Laser Pickup Sled & 780nm Ruby Read Beam Overlay
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val r = size.minDimension * 0.45f
                    val sledY = c.y + r * laserTrackFrac
                    // Dual steel guide rails (subtle hint at bottom of optical well)
                    if (lidOpen) {
                        drawLine(Color(0xFF94A3B8), Offset(c.x - 10f, c.y + r * 0.25f), Offset(c.x - 10f, c.y + r * 0.96f), 2.5f)
                        drawLine(Color(0xFF94A3B8), Offset(c.x + 10f, c.y + r * 0.25f), Offset(c.x + 10f, c.y + r * 0.96f), 2.5f)
                        drawRoundRect(
                            color = Color(0xFF1E293B),
                            topLeft = Offset(c.x - 15f, sledY - 9f),
                            size = Size(30f, 18f),
                            cornerRadius = CornerRadius(4f, 4f),
                        )
                    }
                    if (isPlaying) {
                        drawCircle(
                            Brush.radialGradient(listOf(Color(0xCCFF2E63), Color(0x44FF2E63), Color.Transparent), Offset(c.x, sledY), 16f),
                            16f,
                            Offset(c.x, sledY),
                        )
                        drawCircle(Color(0xFFFFE4E6), 2.6f, Offset(c.x, sledY))
                    }
                    // Acrylic hinged inspection window reflection streak
                    drawLine(
                        Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.22f), Color.Transparent)),
                        Offset(size.width * 0.14f, size.height * 0.24f),
                        Offset(size.width * 0.44f, size.height * 0.08f),
                        strokeWidth = 10f,
                        cap = StrokeCap.Round,
                    )
                }

                // Lid Toggle Pill (top-right inside chassis)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (lidOpen) Color(0xFFCCFF00) else Color(0xCC0F121A))
                        .border(1.4.dp, Color(0xFF94A3B8), RoundedCornerShape(8.dp))
                        .clickable { lidOpen = !lidOpen }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = if (lidOpen) "LASER VIEW" else "ESP 45s",
                        color = if (lidOpen) Color(0xFF111114) else Color(0xFFE2E8F0),
                        fontFamily = tokens.monoFont,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
            }

            // Recessed Backlit Dot-Matrix LCD Readout Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0E1B14))
                    .border(2.dp, Color(0xFF0A0C10), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isPlaying) "CD-DA PLAY | 16-BIT 44.1KHZ" else "CD-DA PAUSED | LASER STANDBY",
                        color = Color(0xFF6EE7B7),
                        fontFamily = tokens.monoFont,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                    )
                    Text(
                        text = track?.title ?: "Optical Disc Ready",
                        color = Color(0xFFD1FAE5),
                        fontFamily = tokens.displayFont,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }
                Text(
                    text = "${formatTime(positionMs)} / ${formatTime(durationMs)}",
                    color = Color(0xFFCCFF00),
                    fontFamily = tokens.monoFont,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Black,
                )
            }
        }
    }
}

// =================================================================================================
// 2. PHOTOREALISTIC SONY-GRADE MINIDISC CARTRIDGE & SLIDING STAINLESS SHUTTER DECK
// =================================================================================================

@Composable
fun BounzePhotorealMiniDiscStage(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    reducedMotion: Boolean = false,
    onTogglePlay: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    var discAngle by remember { mutableFloatStateOf(0f) }
    var shellTintIndex by remember { mutableIntStateOf(0) }
    val shellPalettes = remember {
        listOf(
            "SMOKED ICE" to Color(0xFF1F2937),
            "COBALT MD" to Color(0xFF1D4ED8),
            "EMERALD MD" to Color(0xFF047857),
            "AMBER MD" to Color(0xFFB45309),
            "VIOLET MD" to Color(0xFF6D28D9),
        )
    }

    LaunchedEffect(isPlaying, reducedMotion) {
        var lastNs = 0L
        while (isPlaying && !reducedMotion) {
            withFrameNanos { now ->
                if (lastNs != 0L) {
                    val dt = (now - lastNs) / 1_000_000_000f
                    discAngle = (discAngle + dt * 135f) % 360f
                }
                lastNs = now
            }
        }
    }

    // Spring-loaded stainless shutter slides open when playing to expose MO disc!
    val shutterSlide by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 180f),
        label = "md_shutter_slide",
    )
    val (shellLabel, shellBase) = shellPalettes[shellTintIndex]

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF11131A))
            .border(2.5.dp, Color(0xFF111114), RoundedCornerShape(22.dp)),
    ) {
        BounzeArtworkMeshBackdrop(
            artworkUrl = track?.artUri,
            fallbackSeedColor = shellBase,
            trackKey = track?.id ?: "md",
            reducedMotion = reducedMotion,
            modifier = Modifier.matchParentSize(),
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            // 68x72mm Translucent Polycarbonate MiniDisc Shell
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .aspectRatio(1.04f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                shellBase.copy(alpha = 0.88f),
                                shellBase.copy(alpha = 0.72f),
                                Color(0xDD0F131C),
                            ),
                        ),
                    )
                    .border(2.6.dp, Color(0xFF0A0B0F), RoundedCornerShape(16.dp))
                    .clickable(onClick = onTogglePlay)
                    .padding(12.dp),
            ) {
                // Internal Spinning Magneto-Optical Disc visible behind translucent shell
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width * 0.50f, size.height * 0.54f)
                    val r = size.minDimension * 0.42f
                    rotate(degrees = discAngle, pivot = c) {
                        drawCircle(Color(0x44000000), r, c)
                        drawCircle(
                            Brush.sweepGradient(
                                listOf(Color(0x6638BDF8), Color(0x66F472B6), Color(0x66FACC15), Color(0x6634D399), Color(0x6638BDF8)),
                                center = c,
                            ),
                            r * 0.96f,
                            c,
                        )
                        for (ring in 1..10) {
                            drawCircle(Color.White.copy(alpha = 0.14f), r * (0.34f + ring * 0.06f), c, style = Stroke(1f))
                        }
                        drawCircle(Color(0xFFE2E8F0), r * 0.24f, c)
                        drawCircle(Color(0xFF1E293B), r * 0.10f, c)
                    }

                    // Molded top-left directional insert arrow + write-protect ribs
                    val arrow = Path().apply {
                        moveTo(14.dp.toPx(), 6.dp.toPx())
                        lineTo(22.dp.toPx(), 16.dp.toPx())
                        lineTo(6.dp.toPx(), 16.dp.toPx())
                        close()
                    }
                    drawPath(arrow, Color.White.copy(alpha = 0.45f))

                    // Right-side Brushed Stainless Sliding Shutter Plate
                    val shutterW = size.width * 0.26f
                    val shutterH = size.height * 0.62f
                    val shutterX = size.width - shutterW - 4.dp.toPx()
                    val shutterY = size.height * 0.16f + (shutterSlide * size.height * 0.18f)
                    // Exposed optical bay behind shutter
                    drawRoundRect(
                        color = Color(0xFF090B10),
                        topLeft = Offset(shutterX + 4.dp.toPx(), size.height * 0.18f),
                        size = Size(shutterW - 8.dp.toPx(), shutterH * 0.72f),
                        cornerRadius = CornerRadius(6f, 6f),
                    )
                    // Metallic shutter body
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(Color(0xFF94A3B8), Color(0xFFF8FAFC), Color(0xFFCBD5E1), Color(0xFF64748B))),
                        topLeft = Offset(shutterX, shutterY),
                        size = Size(shutterW, shutterH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    )
                    drawRoundRect(
                        color = Color(0xFF0F172A),
                        topLeft = Offset(shutterX, shutterY),
                        size = Size(shutterW, shutterH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        style = Stroke(2.dp.toPx()),
                    )
                    // Shutter laser readout window slot
                    drawRoundRect(
                        color = Color(0xFF0B0E14),
                        topLeft = Offset(shutterX + shutterW * 0.22f, shutterY + shutterH * 0.24f),
                        size = Size(shutterW * 0.56f, shutterH * 0.52f),
                        cornerRadius = CornerRadius(4f, 4f),
                    )
                }

                // Left Artwork Label Bay + Metallic Strip
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxWidth(0.66f)
                        .fillMaxHeight(0.84f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFFAF6EE))
                        .border(2.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                        .padding(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "MD-80 | BOUNZE",
                            color = Color(0xFF111114),
                            fontFamily = tokens.monoFont,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFFCCFF00))
                                .border(1.dp, Color(0xFF111114), RoundedCornerShape(4.dp))
                                .clickable { shellTintIndex = (shellTintIndex + 1) % shellPalettes.size }
                                .padding(horizontal = 5.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = shellLabel,
                                color = Color(0xFF111114),
                                fontFamily = tokens.monoFont,
                                fontSize = 7.sp,
                                fontWeight = FontWeight.Black,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .border(1.6.dp, Color(0xFF111114), RoundedCornerShape(6.dp)),
                    ) {
                        LayoutArtwork(track?.artUri, Modifier.fillMaxSize())
                    }
                    Text(
                        text = track?.title ?: "MiniDisc Studio",
                        color = Color(0xFF111114),
                        fontFamily = tokens.displayFont,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }
            }

            // Orange-Amber Dot-Matrix MDLP OLED Strip
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF18100A))
                    .border(2.dp, Color(0xFF0A0B0F), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(
                    text = if (isPlaying) "ATRAC3 TYPE-S | SHUTTER OPEN" else "MD STANDBY | SHUTTER LOCKED",
                    color = Color(0xFFFF9F43),
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black,
                )
                Text(
                    text = "${formatTime(positionMs)} / ${formatTime(durationMs)}",
                    color = Color(0xFFFFD84D),
                    fontFamily = tokens.monoFont,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                )
            }
        }
    }
}

// =================================================================================================
// 3. PHOTOREALISTIC NAKAMICHI-GRADE AUDIOPHILE CASSETTE DECK (TRUE CONSERVATION OF TAPE RADIUS!)
// =================================================================================================

@Composable
fun BounzePhotorealCassetteStage(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    leftVu: Float = 0.45f,
    rightVu: Float = 0.48f,
    reducedMotion: Boolean = false,
    onTogglePlay: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0.25f
    var reelPhase by remember { mutableFloatStateOf(0f) }
    var tapeTypeIdx by remember { mutableIntStateOf(0) }
    val tapeStocks = remember {
        listOf(
            "TYPE IV METAL" to Color(0xFF23201E),
            "TYPE II CHROME" to Color(0xFF33261E),
            "TYPE I FERRIC" to Color(0xFF5A331C),
        )
    }

    LaunchedEffect(isPlaying, reducedMotion) {
        var lastNs = 0L
        while (isPlaying && !reducedMotion) {
            withFrameNanos { now ->
                if (lastNs != 0L) {
                    val dt = (now - lastNs) / 1_000_000_000f
                    reelPhase = (reelPhase + dt * 92f) % 3600f
                }
                lastNs = now
            }
        }
    }

    val (stockLabel, magneticTapeColor) = tapeStocks[tapeTypeIdx]

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF14161E))
            .border(2.5.dp, Color(0xFF111114), RoundedCornerShape(22.dp)),
    ) {
        BounzeArtworkMeshBackdrop(
            artworkUrl = track?.artUri,
            fallbackSeedColor = Color(0xFF273043),
            trackKey = track?.id ?: "cassette",
            reducedMotion = reducedMotion,
            modifier = Modifier.matchParentSize(),
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            // Smoked Polycarbonate Cassette Shell (1.58:1 authentic Compact Cassette ratio)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.56f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF2B313F), Color(0xFF1A1E28), Color(0xFF10131B)),
                        ),
                    )
                    .border(2.8.dp, Color(0xFF0A0B0F), RoundedCornerShape(16.dp))
                    .clickable(onClick = onTogglePlay),
            ) {
                // Full Precision Cassette Geometry Canvas: Screws, Dual Reels with Conservation of Area, Capstan Bridge
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // 5 Recessed Phillips Screws
                    val screwPts = listOf(
                        Offset(w * 0.055f, h * 0.085f),
                        Offset(w * 0.945f, h * 0.085f),
                        Offset(w * 0.055f, h * 0.915f),
                        Offset(w * 0.945f, h * 0.915f),
                        Offset(w * 0.500f, h * 0.880f),
                    )
                    screwPts.forEach { p ->
                        drawCircle(Color(0xFF090B10), 4.5.dp.toPx(), p)
                        drawCircle(Color(0xFF94A3B8), 3.1.dp.toPx(), p)
                        drawLine(Color(0xFF1E293B), p - Offset(2.2f, 2.2f), p + Offset(2.2f, 2.2f), 1.3f)
                        drawLine(Color(0xFF1E293B), p + Offset(2.2f, -2.2f), p - Offset(2.2f, -2.2f), 1.3f)
                    }

                    // Recessed Inspection Window
                    val winLeft = w * 0.14f
                    val winTop = h * 0.38f
                    val winW = w * 0.72f
                    val winH = h * 0.34f
                    drawRoundRect(
                        color = Color(0xFF080A0F),
                        topLeft = Offset(winLeft, winTop),
                        size = Size(winW, winH),
                        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                    )
                    drawRoundRect(
                        color = Color(0xFF64748B),
                        topLeft = Offset(winLeft, winTop),
                        size = Size(winW, winH),
                        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                        style = Stroke(1.8.dp.toPx()),
                    )

                    // True Area-Conserving Tape Pack Radii (Left unwinds -> Right winds)
                    val leftCenter = Offset(w * 0.305f, winTop + winH * 0.50f)
                    val rightCenter = Offset(w * 0.695f, winTop + winH * 0.50f)
                    val hubR = winH * 0.25f
                    val minPack = hubR * 1.18f
                    val maxPack = winH * 0.47f
                    val rLeft = sqrt(maxPack * maxPack - progress * (maxPack * maxPack - minPack * minPack))
                    val rRight = sqrt(minPack * minPack + progress * (maxPack * maxPack - minPack * minPack))

                    // Tape Pack Winding Rings
                    drawCircle(magneticTapeColor, rLeft, leftCenter)
                    drawCircle(Color.White.copy(alpha = 0.08f), rLeft * 0.85f, leftCenter, style = Stroke(1.2f))
                    drawCircle(magneticTapeColor, rRight, rightCenter)
                    drawCircle(Color.White.copy(alpha = 0.08f), rRight * 0.85f, rightCenter, style = Stroke(1.2f))

                    // Angular speed inversely proportional to tape pack radius
                    val leftDeg = (reelPhase * (maxPack / rLeft.coerceAtLeast(minPack))) % 360f
                    val rightDeg = (reelPhase * (maxPack / rRight.coerceAtLeast(minPack))) % 360f

                    drawCassetteToothedHub(leftCenter, hubR, leftDeg)
                    drawCassetteToothedHub(rightCenter, hubR, rightDeg)

                    // Center measurement scale ticks inside window
                    val scaleY = winTop + winH * 0.50f
                    for (t in 0..8) {
                        val tx = w * 0.42f + (t / 8f) * (w * 0.16f)
                        val tickH = if (t % 4 == 0) 7.dp.toPx() else 4.dp.toPx()
                        drawLine(Color(0xFFE2E8F0).copy(alpha = 0.55f), Offset(tx, scaleY - tickH), Offset(tx, scaleY + tickH), 1.3f)
                    }

                    // Bottom Trapezoid Head Bridge, Capstan Holes & Copper Pressure Pad
                    val bridge = Path().apply {
                        moveTo(w * 0.21f, h)
                        lineTo(w * 0.25f, h * 0.78f)
                        lineTo(w * 0.75f, h * 0.78f)
                        lineTo(w * 0.79f, h)
                        close()
                    }
                    drawPath(bridge, Color(0xFF1F2430))
                    drawPath(bridge, Color(0xFF475569), style = Stroke(1.6.dp.toPx()))
                    // Capstan guide holes
                    drawCircle(Color(0xFF07090D), 5.5.dp.toPx(), Offset(w * 0.32f, h * 0.90f))
                    drawCircle(Color(0xFF07090D), 5.5.dp.toPx(), Offset(w * 0.68f, h * 0.90f))
                    // Copper spring leaf + felt pressure pad
                    drawRoundRect(
                        color = Color(0xFFD97706),
                        topLeft = Offset(w * 0.465f, h * 0.82f),
                        size = Size(w * 0.07f, h * 0.045f),
                        cornerRadius = CornerRadius(2f, 2f),
                    )
                }

                // Top Editorial Foil Label with Live Artwork + Side A + Tape Type Switcher
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp, start = 20.dp, end = 20.dp)
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFFAF6EE))
                        .border(2.dp, Color(0xFF111114), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .border(1.5.dp, Color(0xFF111114), RoundedCornerShape(5.dp)),
                    ) {
                        LayoutArtwork(track?.artUri, Modifier.fillMaxSize())
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SIDE A | C-90 | $stockLabel",
                            color = Color(0xFF475569),
                            fontFamily = tokens.monoFont,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                        )
                        Text(
                            text = track?.title ?: "Analog Master Tape",
                            color = Color(0xFF111114),
                            fontFamily = tokens.displayFont,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFCCFF00))
                            .border(1.4.dp, Color(0xFF111114), RoundedCornerShape(6.dp))
                            .clickable { tapeTypeIdx = (tapeTypeIdx + 1) % tapeStocks.size }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "BIAS",
                            color = Color(0xFF111114),
                            fontFamily = tokens.monoFont,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Dual Stereo 12-Segment LED Peak Strip (Dolby HX Pro Deck Bar)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0E1017))
                    .border(2.dp, Color(0xFF090A0E), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
            ) {
                Text("HX-PRO", color = Color(0xFFCCFF00), fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                    CassetteLedBar(level = if (isPlaying) leftVu else 0.08f)
                    CassetteLedBar(level = if (isPlaying) rightVu else 0.08f)
                }
                Text(formatTime(positionMs), color = Color(0xFFFAF9F6), fontFamily = tokens.monoFont, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

private fun DrawScope.drawCassetteToothedHub(center: Offset, hubR: Float, angleDeg: Float) {
    drawCircle(Color(0xFFE2E8F0), hubR, center)
    drawCircle(Color(0xFF11131A), hubR * 0.68f, center)
    rotate(degrees = angleDeg, pivot = center) {
        for (tooth in 0 until 6) {
            val a = (tooth * 60.0) * PI / 180.0
            val inner = Offset(center.x + (hubR * 0.44f * cos(a)).toFloat(), center.y + (hubR * 0.44f * sin(a)).toFloat())
            val outer = Offset(center.x + (hubR * 0.72f * cos(a)).toFloat(), center.y + (hubR * 0.72f * sin(a)).toFloat())
            drawLine(Color(0xFFF8FAFC), inner, outer, strokeWidth = 3.2f, cap = StrokeCap.Round)
        }
    }
    drawCircle(Color(0xFF0A0B0F), hubR * 0.34f, center)
}

@Composable
private fun CassetteLedBar(level: Float) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxWidth().height(5.dp)) {
        val lit = (level.coerceIn(0f, 1f) * 12f).toInt()
        for (i in 0 until 12) {
            val col = when {
                i >= lit -> Color(0xFF242938)
                i >= 10 -> Color(0xFFFF4D6D)
                i >= 8 -> Color(0xFFFFD84D)
                else -> Color(0xFFCCFF00)
            }
            Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(1.5.dp)).background(col))
        }
    }
}

// =================================================================================================
// 4. PHOTOREALISTIC IPOD CLASSIC 7TH-GEN ANODIZED ALUMINUM CLICK-WHEEL DECK
// =================================================================================================

@Composable
fun BounzePhotorealIpodClassicStage(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onPrev: () -> Unit = {},
    onTogglePlay: () -> Unit = {},
    onNext: () -> Unit = {},
    onSeekMs: (Long) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    var faceplateIdx by remember { mutableIntStateOf(0) }
    val faceplates = remember {
        listOf(
            "SILVER" to listOf(Color(0xFFE5E7EB), Color(0xFFD1D5DB), Color(0xFF9CA3AF)),
            "SPACE BLACK" to listOf(Color(0xFF272A34), Color(0xFF1A1D26), Color(0xFF11131A)),
            "ACID EDITION" to listOf(Color(0xFFCCFF00), Color(0xFFB5E800), Color(0xFF92BD00)),
        )
    }
    val (plateName, plateGrad) = faceplates[faceplateIdx]
    val darkPlate = faceplateIdx == 1

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(plateGrad))
                .border(3.dp, Color(0xFF111114), RoundedCornerShape(28.dp))
                .padding(16.dp),
        ) {
            // Recessed Glossy TFT LCD Display
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFFAFAFA))
                    .border(2.6.dp, Color(0xFF111114), RoundedCornerShape(12.dp))
                    .padding(10.dp),
            ) {
                // Classic Top LCD Status Bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFFE2E8F0), Color(0xFFCBD5E1))))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = if (isPlaying) "Now Playing" else "Paused",
                        color = Color(0xFF111114),
                        fontFamily = tokens.displayFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                    )
                    Text(
                        text = plateName,
                        color = Color(0xFF334155),
                        fontFamily = tokens.monoFont,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.clickable { faceplateIdx = (faceplateIdx + 1) % faceplates.size },
                    )
                }

                // Split Artwork + Track Info
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .border(1.8.dp, Color(0xFF111114), RoundedCornerShape(6.dp)),
                    ) {
                        LayoutArtwork(track?.artUri, Modifier.fillMaxSize())
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                        Text(
                            text = track?.title ?: "BOUNZE Classic",
                            color = Color(0xFF0F172A),
                            fontFamily = tokens.displayFont,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = track?.artist ?: "Digital Audio",
                            color = Color(0xFF475569),
                            fontFamily = tokens.bodyFont,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                        Text(
                            text = track?.album.orEmpty().ifBlank { "Lossless Library" },
                            color = Color(0xFF64748B),
                            fontFamily = tokens.bodyFont,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                    }
                }

                // Glossy Classic Scrubber Bar
                Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFFE2E8F0))
                            .border(1.2.dp, Color(0xFF94A3B8), RoundedCornerShape(3.dp)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .fillMaxHeight()
                                .background(Brush.verticalGradient(listOf(Color(0xFF60A5FA), Color(0xFF2563EB)))),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(formatTime(positionMs), color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black)
                        Text("-${formatTime((durationMs - positionMs).coerceAtLeast(0L))}", color = Color(0xFF475569), fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Genuine Interactive Rotary-Touch Click-Wheel with Haptic Detents
            var lastWheelAngle by remember { mutableFloatStateOf(0f) }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(188.dp)
                    .clip(CircleShape)
                    .background(if (darkPlate) Color(0xFF14161D) else Color(0xFFFDFDFD))
                    .border(2.4.dp, Color(0xFF111114), CircleShape)
                    .pointerInput(durationMs, positionMs) {
                        detectDragGestures(
                            onDragStart = { pt ->
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                lastWheelAngle = atan2(pt.y - cy, pt.x - cx)
                            },
                            onDrag = { change, _ ->
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val cur = atan2(change.position.y - cy, change.position.x - cx)
                                var delta = cur - lastWheelAngle
                                if (delta > PI) delta -= (2.0 * PI).toFloat()
                                if (delta < -PI) delta += (2.0 * PI).toFloat()
                                if (abs(delta) > 0.14f && durationMs > 0L) {
                                    lastWheelAngle = cur
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    val shiftMs = (delta * 8_000f).toLong()
                                    onSeekMs((positionMs + shiftMs).coerceIn(0L, durationMs))
                                }
                            },
                        )
                    },
            ) {
                val wheelInk = if (darkPlate) Color(0xFFE2E8F0) else Color(0xFF334155)
                Text(
                    text = "MENU",
                    color = wheelInk,
                    fontFamily = tokens.monoFont,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 14.dp)
                        .clickable { faceplateIdx = (faceplateIdx + 1) % faceplates.size },
                )
                Icon(
                    imageVector = Icons.Rounded.FastRewind,
                    contentDescription = "Previous",
                    tint = wheelInk,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 16.dp)
                        .size(22.dp)
                        .clickable(onClick = onPrev),
                )
                Icon(
                    imageVector = Icons.Rounded.FastForward,
                    contentDescription = "Next",
                    tint = wheelInk,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 16.dp)
                        .size(22.dp)
                        .clickable(onClick = onNext),
                )
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = "Play Pause",
                    tint = wheelInk,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp)
                        .size(22.dp)
                        .clickable(onClick = onTogglePlay),
                )

                // Recessed Machined Center Button
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(plateGrad))
                        .border(2.2.dp, Color(0xFF111114), CircleShape)
                        .clickable(onClick = onTogglePlay),
                )
            }
        }
    }
}

// =================================================================================================
// 5. PHOTOREALISTIC DUAL AMBER ANALOG VU METER STUDIO RACK CONSOLE
// =================================================================================================

@Composable
fun BounzePhotorealDualVuConsoleStage(
    track: TrackEntity?,
    isPlaying: Boolean,
    leftVu: Float,
    rightVu: Float,
    reducedMotion: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val smoothL by animateFloatAsState(
        targetValue = if (isPlaying) leftVu.coerceIn(0.04f, 1f) else 0.02f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 240f),
        label = "vu_ballistic_l",
    )
    val smoothR by animateFloatAsState(
        targetValue = if (isPlaying) rightVu.coerceIn(0.04f, 1f) else 0.02f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 240f),
        label = "vu_ballistic_r",
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF282D38), Color(0xFF171A22))))
            .border(2.8.dp, Color(0xFF0A0B0F), RoundedCornerShape(20.dp))
            .padding(14.dp),
    ) {
        // Rackmount Studio Header Plaque
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .border(1.8.dp, Color(0xFFCCFF00), RoundedCornerShape(7.dp)),
                ) {
                    LayoutArtwork(track?.artUri, Modifier.fillMaxSize())
                }
                Column {
                    Text("BOUNZE MODEL-VU2 MASTERING", color = Color(0xFFCCFF00), fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = track?.title ?: "Dual Analog Console",
                        color = Color(0xFFFAF9F6),
                        fontFamily = tokens.displayFont,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (isPlaying) Color(0xFF22C55E) else Color(0xFF64748B))
                    .border(1.2.dp, Color(0xFF0A0B0F), CircleShape),
            )
        }

        // Twin Warm Amber Incandescent Glass VU Meters
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().height(152.dp)) {
            SingleAnalogVuGlassMeter(channel = "L CH", level = smoothL, modifier = Modifier.weight(1f).fillMaxHeight())
            SingleAnalogVuGlassMeter(channel = "R CH", level = smoothR, modifier = Modifier.weight(1f).fillMaxHeight())
        }

        // Stereo Phase Correlation Strip + Knurled Trim Knobs
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF0F1118))
                .border(1.6.dp, Color(0xFF334155), RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Text("-1", color = Color(0xFFFF4D6D), fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            val corr = (0.62f + ((smoothL - smoothR) * 0.25f)).coerceIn(0.25f, 0.96f)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1E293B)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(corr)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(Color(0xFFCCFF00)),
                )
            }
            Text("+1 PHASE", color = Color(0xFFCCFF00), fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SingleAnalogVuGlassMeter(
    channel: String,
    level: Float,
    modifier: Modifier = Modifier,
) {
    val peakHot = level > 0.84f
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.radialGradient(
                    listOf(Color(0xFFFFF1C2), Color(0xFFF6C667), Color(0xFFB77B25)),
                ),
            )
            .border(2.6.dp, Color(0xFF0B0D12), RoundedCornerShape(12.dp)),
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
            val pivot = Offset(size.width * 0.50f, size.height * 1.12f)
            val arcR = size.minDimension * 0.96f

            // Scale arcs (-20..0dB black, 0..+3dB crimson red)
            drawArc(
                color = Color(0xFF1C1917),
                startAngle = 224f,
                sweepAngle = 62f,
                useCenter = false,
                topLeft = Offset(pivot.x - arcR, pivot.y - arcR),
                size = Size(arcR * 2f, arcR * 2f),
                style = Stroke(width = 3.2f, cap = StrokeCap.Round),
            )
            drawArc(
                color = Color(0xFFDC2626),
                startAngle = 286f,
                sweepAngle = 30f,
                useCenter = false,
                topLeft = Offset(pivot.x - arcR, pivot.y - arcR),
                size = Size(arcR * 2f, arcR * 2f),
                style = Stroke(width = 4.6f, cap = StrokeCap.Round),
            )

            // Scale ticks
            for (t in 0..10) {
                val deg = 224.0 + t * 9.2
                val rad = deg * PI / 180.0
                val isRed = deg >= 286.0
                val p1 = Offset(pivot.x + (arcR * 0.88f * cos(rad)).toFloat(), pivot.y + (arcR * 0.88f * sin(rad)).toFloat())
                val p2 = Offset(pivot.x + (arcR * 1.03f * cos(rad)).toFloat(), pivot.y + (arcR * 1.03f * sin(rad)).toFloat())
                drawLine(if (isRed) Color(0xFFDC2626) else Color(0xFF1C1917), p1, p2, strokeWidth = if (t % 2 == 0) 2.2f else 1.3f)
            }

            // Ballistic Needle + Cast Shadow on Backlit Scale
            val needleDeg = 224f + level.coerceIn(0f, 1f) * 92f
            val nRad = needleDeg * PI / 180.0
            val tip = Offset(pivot.x + (arcR * 1.01f * cos(nRad)).toFloat(), pivot.y + (arcR * 1.01f * sin(nRad)).toFloat())
            drawLine(Color.Black.copy(alpha = 0.25f), pivot + Offset(3f, 2f), tip + Offset(3f, 2f), strokeWidth = 3.0f, cap = StrokeCap.Round)
            drawLine(Color(0xFF111114), pivot, tip, strokeWidth = 2.4f, cap = StrokeCap.Round)
            drawCircle(Color(0xFF1C1917), 9.dp.toPx(), pivot)
        }

        // Channel Stamp & Crimson Peak LED
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            Text(channel, color = Color(0xFF1C1917), fontFamily = FontFamily.Monospace, fontSize = 9.sp, fontWeight = FontWeight.Black)
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (peakHot) Color(0xFFFF2E4C) else Color(0xFF5C282C))
                    .border(1.dp, Color(0xFF1C1917), CircleShape),
            )
        }
    }
}

// =================================================================================================
// 6. PHOTOREALISTIC CRT PHOSPHOR OSCILLOSCOPE & LISSAJOUS XY PHASE MONITOR
// =================================================================================================

@Composable
fun BounzePhotorealCrtOscilloscopeStage(
    track: TrackEntity?,
    isPlaying: Boolean,
    leftVu: Float,
    rightVu: Float,
    reducedMotion: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    var phase by remember { mutableFloatStateOf(0f) }
    var lissajousMode by remember { mutableStateOf(false) }
    var phosphorIdx by remember { mutableIntStateOf(0) }
    val phosphors = remember {
        listOf(
            "P31 GREEN" to Color(0xFF39FF88),
            "P11 CYAN" to Color(0xFF00E5FF),
            "P1 AMBER" to Color(0xFFFFB020),
            "ACID LIME" to Color(0xFFCCFF00),
        )
    }

    LaunchedEffect(isPlaying, reducedMotion) {
        var lastNs = 0L
        while (isPlaying && !reducedMotion) {
            withFrameNanos { now ->
                if (lastNs != 0L) {
                    val dt = (now - lastNs) / 1_000_000_000f
                    phase = (phase + dt * 6.5f) % 628f
                }
                lastNs = now
            }
        }
    }

    val (phosphorName, beamColor) = phosphors[phosphorIdx]

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF1B1F27))
            .border(2.8.dp, Color(0xFF0A0B0F), RoundedCornerShape(22.dp))
            .padding(14.dp),
    ) {
        // Curved Cathode-Ray Tube Screen with Graticule & Multi-Pass Phosphor Bloom
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(216.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF040A07))
                .border(3.dp, Color(0xFF0A0C10), RoundedCornerShape(18.dp))
                .clickable { lissajousMode = !lissajousMode },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cx = w / 2f
                val cy = h / 2f

                // Illuminated laboratory graticule grid (10x8 divisions)
                for (i in 1 until 10) {
                    val x = (i / 10f) * w
                    drawLine(beamColor.copy(alpha = if (i == 5) 0.22f else 0.10f), Offset(x, 0f), Offset(x, h), 1f)
                }
                for (j in 1 until 8) {
                    val y = (j / 8f) * h
                    drawLine(beamColor.copy(alpha = if (j == 4) 0.22f else 0.10f), Offset(0f, y), Offset(w, y), 1f)
                }

                val ampL = (0.18f + leftVu * 0.72f).coerceIn(0.15f, 0.90f)
                val ampR = (0.18f + rightVu * 0.72f).coerceIn(0.15f, 0.90f)
                val trace = Path()

                if (lissajousMode) {
                    val pts = 160
                    for (k in 0..pts) {
                        val t = (k / pts.toFloat()) * (2f * PI.toFloat())
                        val lx = cx + sin(t * 2f + phase) * cos(t + phase * 0.35f) * (w * 0.38f * ampL)
                        val ly = cy + sin(t * 3f + phase * 1.25f) * (h * 0.40f * ampR)
                        if (k == 0) trace.moveTo(lx, ly) else trace.lineTo(lx, ly)
                    }
                } else {
                    val pts = 110
                    for (k in 0..pts) {
                        val frac = k / pts.toFloat()
                        val x = frac * w
                        val envelope = sin(frac * PI.toFloat())
                        val wave = (
                            sin(frac * 18f + phase * 2.2f) * 0.55f +
                                sin(frac * 37f - phase * 1.6f) * 0.30f +
                                cos(frac * 9f + phase * 0.9f) * 0.25f
                            ) * envelope * (h * 0.42f * ampL)
                        val y = cy + wave
                        if (k == 0) trace.moveTo(x, y) else trace.lineTo(x, y)
                    }
                }

                // Multi-pass additive phosphor bloom + crisp white-hot electron beam core
                drawPath(trace, beamColor.copy(alpha = 0.22f), style = Stroke(width = 11f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(trace, beamColor.copy(alpha = 0.55f), style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(trace, Color.White.copy(alpha = 0.92f), style = Stroke(width = 1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round))

                // Subtle CRT aperture scanlines
                var yScan = 0f
                while (yScan < h) {
                    drawLine(Color.Black.copy(alpha = 0.22f), Offset(0f, yScan), Offset(w, yScan), 1f)
                    yScan += 4f
                }

                // Curved glass bezel vignette
                drawRect(
                    Brush.radialGradient(
                        listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.62f)),
                        center = Offset(cx, cy),
                        radius = size.maxDimension * 0.62f,
                    ),
                )
            }

            Text(
                text = if (lissajousMode) "XY LISSAJOUS | $phosphorName" else "TIME-DOMAIN | $phosphorName",
                color = beamColor,
                fontFamily = tokens.monoFont,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
            )
        }

        // Hardware Oscilloscope Mode & Phosphor Controls
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (!lissajousMode) Color(0xFFCCFF00) else Color(0xFF282D3B))
                    .border(1.8.dp, Color(0xFF0A0B0F), RoundedCornerShape(10.dp))
                    .clickable { lissajousMode = false }
                    .padding(vertical = 8.dp),
            ) {
                Text("WAVEFORM", color = if (!lissajousMode) Color(0xFF111114) else Color(0xFFE2E8F0), fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (lissajousMode) Color(0xFFCCFF00) else Color(0xFF282D3B))
                    .border(1.8.dp, Color(0xFF0A0B0F), RoundedCornerShape(10.dp))
                    .clickable { lissajousMode = true }
                    .padding(vertical = 8.dp),
            ) {
                Text("XY PHASE", color = if (lissajousMode) Color(0xFF111114) else Color(0xFFE2E8F0), fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(beamColor)
                    .border(1.8.dp, Color(0xFF0A0B0F), RoundedCornerShape(10.dp))
                    .clickable { phosphorIdx = (phosphorIdx + 1) % phosphors.size }
                    .padding(vertical = 8.dp),
            ) {
                Text(phosphorName.substringBefore(" "), color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}
