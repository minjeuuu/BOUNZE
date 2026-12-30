package com.example.orng.ui
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.requiredSize

import coil.compose.AsyncImage
import com.example.orng.data.TrackEntity
import com.example.orng.ui.studio.BounzeArtworkMeshBackdrop
import com.example.orng.ui.studio.BounzeHardwareStageSettings
import com.example.orng.ui.studio.BounzeVinylPressingCustomizerStrip
import com.example.orng.ui.studio.PosterExpressiveTitle
import com.example.orng.ui.studio.VinylArtwork
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.runtime.produceState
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private enum class BounzeVinylPressingMode(val shortLabel: String) {
    PICTURE("Picture"),
    SHIMMER("Shimmer"),
    METALLIC("Metallic"),
    GLITTER("Glitter"),
    PINWHEEL("Pinwheel"),
    TRICOLOR("Tricolor")
}

private fun bounzeReadableOn(bg: Color): Color {
    val lBg = bg.luminance()
    val darkC = (max(lBg, 0.01f) + 0.05f) / (min(lBg, 0.01f) + 0.05f)
    val lightC = (max(lBg, 0.96f) + 0.05f) / (min(lBg, 0.96f) + 0.05f)
    return if (lightC >= darkC) Color(0xFFFAF9F6) else Color(0xFF111114)
}

private fun bounzeSeedPalette(seedText: String): Pair<Color, Color> {
    val palettes = listOf(
        Color(0xFF284152) to Color(0xFFC8FF2E),
        Color(0xFF3E242E) to Color(0xFFFFD84D),
        Color(0xFF23283D) to Color(0xFF7AF298),
        Color(0xFF362445) to Color(0xFFFF9DE2),
        Color(0xFF1B3538) to Color(0xFFCCFF00),
        Color(0xFF3F2323) to Color(0xFFFDE68A)
    )
    val idx = abs(seedText.hashCode()) % palettes.size
    return palettes[idx]
}

private fun bounzeFormatTime(ms: Long): String {
    val totalSec = ms.coerceAtLeast(0L) / 1000L
    val m = totalSec / 60L
    val s = totalSec % 60L
    return if (s < 10L) "$m:0$s" else "$m:$s"
}

private fun bounzeResolveCodecLabel(rawFmt: Any?, rawPath: Any?): String {
    val combined = "${rawFmt?.toString().orEmpty()} ${rawPath?.toString().orEmpty()}".uppercase(Locale.US)
    return when {
        combined.contains("FLAC") -> "FLAC"
        combined.contains("ALAC") -> "ALAC"
        combined.contains("WAV") -> "WAV"
        combined.contains("DSD") || combined.contains(".DSF") || combined.contains(".DFF") -> "DSD"
        combined.contains("OPUS") || combined.contains(".WEBM") -> "OPUS"
        combined.contains("M4A") || combined.contains("AAC") -> "AAC"
        combined.contains("MP3") -> "MP3"
        combined.contains("OGG") || combined.contains("VORBIS") -> "OGG"
        else -> "STREAM"
    }
}

private fun bounzeExtractTelemetryParts(track: TrackEntity?): Triple<List<String>, Boolean, Boolean> {
    val codec = bounzeResolveCodecLabel(track?.codec, "")
    val rawRate = (track?.sampleRateHz as? Number)?.toInt() ?: 48000
    val rateKhz = if (rawRate > 1000) rawRate / 1000f else rawRate.toFloat()
    val depth = (track?.bitDepth as? Number)?.toInt() ?: 16
    val rawBr = (track?.bitrateKbps as? Number)?.toInt() ?: 0
    val brKbps = if (rawBr > 10_000) rawBr / 1000 else rawBr
    val isLossless = codec in setOf("FLAC", "ALAC", "WAV", "DSD")
    val isHiRes = isLossless && (rawRate > 48000 || depth > 16)
    val parts = buildList {
        add(codec)
        if (depth > 0 && isLossless) add("$depth-bit")
        if (rateKhz > 0f) add(String.format(Locale.US, "%.1f kHz", rateKhz))
        if (brKbps > 0) add("$brKbps kbps")
        add("Stereo")
    }
    return Triple(parts, isLossless, isHiRes)
}

@Composable
private fun BounzeStageCoverArt(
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
private fun BounzeSmallDot(color: Color) {
    Canvas(modifier = Modifier.size(3.5.dp)) {
        drawCircle(color = color, radius = size.minDimension / 2f)
    }
}

@Composable
private fun BounzeWaveIcon(color: Color) {
    Canvas(modifier = Modifier.size(16.dp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.06f, h * 0.56f)
            cubicTo(w * 0.18f, h * 0.14f, w * 0.28f, h * 0.86f, w * 0.40f, h * 0.50f)
            cubicTo(w * 0.50f, h * 0.14f, w * 0.60f, h * 0.86f, w * 0.72f, h * 0.50f)
            cubicTo(w * 0.82f, h * 0.22f, w * 0.90f, h * 0.72f, w * 0.96f, h * 0.46f)
        }
        drawPath(path, color = color, style = Stroke(width = h * 0.12f, cap = StrokeCap.Round))
    }
}

@Composable
fun BounzeOversizedVinylDeckStage(
    track: TrackEntity?,
    telemetry: Any? = null,
    isPlaying: Boolean,
    progressFraction: Float,
    onTapOpenLyrics: () -> Unit = {},
    modifier: Modifier = Modifier,
    activeLyricLine: String = "",
    playbackSpeed: Float = 1f,
    reducedMotion: Boolean = false
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { BounzeHardwareStageSettings.ensureLoaded(context) }
    val titleText = (track?.title)?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = (track?.artist)?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val trackKey = track?.id ?: "$titleText|$artistText"
    val (baseWash, accentRaw) = remember(titleText, artistText) {
        bounzeSeedPalette("$titleText|$artistText")
    }
    var showPressingPicker by remember { mutableStateOf(false) }
    var useTechnicsStrobeDeck by remember { mutableStateOf(false) }

    // Full-bleed museum-grade 16-pressing Vinyl Artwork + articulated counterweight tonearm + ambient mesh backdrop
    // Plus full 72-dot Technics Direct-Drive Strobe Platter mode toggleable directly from the customizer strip!
    Box(modifier = modifier.fillMaxSize()) {
        BounzeArtworkMeshBackdrop(
            artworkUrl = track?.artUri,
            fallbackSeedColor = baseWash,
            trackKey = trackKey,
            reducedMotion = reducedMotion,
            modifier = Modifier.fillMaxSize(),
        )

        if (useTechnicsStrobeDeck) {
            BounzeTechnicsDirectDriveDeck(
                track = track,
                telemetry = telemetry,
                isPlaying = isPlaying,
                progressFraction = progressFraction,
                onTapOpenLyrics = onTapOpenLyrics,
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { showPressingPicker = !showPressingPicker },
                activeLyricLine = activeLyricLine,
                playbackSpeed = playbackSpeed,
                reducedMotion = reducedMotion,
            )
        } else {
            VinylArtwork(
                artwork = coverModel,
                isPlaying = isPlaying && !reducedMotion,
                shown = { progressFraction.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { showPressingPicker = !showPressingPicker },
                trackKey = trackKey,
                palette = accentRaw,
                showArm = true,
                landscape = false,
                wholeDisc = false,
            )
        }

        AnimatedVisibility(
            visible = showPressingPicker,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    listOf(false to "STUDIO WAX (16 PRESSINGS)", true to "DIRECT-DRIVE STROBE").forEach { (isTech, label) ->
                        val active = useTechnicsStrobeDeck == isTech
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) Color(0xFFCCFF00) else Color(0xEB151822))
                                .border(2.dp, if (active) Color(0xFF111114) else Color(0xFF3E4559), RoundedCornerShape(10.dp))
                                .clickable { useTechnicsStrobeDeck = isTech }
                                .padding(vertical = 8.dp, horizontal = 8.dp),
                        ) {
                            Text(
                                text = label,
                                color = if (active) Color(0xFF111114) else Color(0xFFFAF9F6),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                        }
                    }
                }
                if (!useTechnicsStrobeDeck) {
                    BounzeVinylPressingCustomizerStrip(
                        context = context,
                        artwork = coverModel,
                        paletteColor = accentRaw,
                    )
                }
            }
        }
    }
}

@Composable
private fun BounzeTechnicsDirectDriveDeck(
    track: TrackEntity?,
    telemetry: Any? = null,
    isPlaying: Boolean,
    progressFraction: Float,
    onTapOpenLyrics: () -> Unit = {},
    modifier: Modifier = Modifier,
    activeLyricLine: String = "",
    playbackSpeed: Float = 1f,
    reducedMotion: Boolean = false
) {
    val titleText = (track?.title)?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = (track?.artist)?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val (baseWash, accentRaw) = remember(titleText, artistText) {
        bounzeSeedPalette("$titleText|$artistText")
    }
    var pressing by remember { mutableStateOf(BounzeVinylPressingMode.PICTURE) }
    var discAngle by remember { mutableStateOf(0f) }

    LaunchedEffect(isPlaying, playbackSpeed, reducedMotion) {
        var lastNs = 0L
        while (isPlaying && !reducedMotion) {
            withFrameNanos { nowNs ->
                if (lastNs != 0L) {
                    val dt = (nowNs - lastNs) / 1_000_000_000f
                    discAngle = (discAngle + dt * 24f * playbackSpeed.coerceIn(0.5f, 2f)) % 360f
                }
                lastNs = nowNs
            }
        }
    }

    val tonearmAngle by animateFloatAsState(
        targetValue = if (isPlaying) 19f + (progressFraction.coerceIn(0f, 1f) * 14f) else 1.5f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 190f),
        label = "bounze_picture_disc_tonearm"
    )

    // TRUE EDGE-TO-EDGE FULLSCREEN AUDIOPHILE TURNTABLE (Technics-grade hardware realism)
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val discDiameter = (maxWidth * 1.25f).coerceAtLeast(368.dp)
        val leftOffset = -(discDiameter * 0.30f)
        val topOffset = -(discDiameter * 0.145f)

        // 1. Cast Platter Shadow onto Turntable Deck
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = leftOffset + 7.dp, y = topOffset + 12.dp)
                .requiredSize(discDiameter + 14.dp)
                .aspectRatio(1f)
                .clip(CircleShape)
                .background(Color(0x9C030407))
        )

        // 2. Machined Aluminum Platter with Iconic Technics Strobe Timing Dots around Bevel!
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = leftOffset - 4.dp, y = topOffset - 4.dp)
                .requiredSize(discDiameter + 14.dp)
                .aspectRatio(1f)
                .graphicsLayer { rotationZ = discAngle }
                .clip(CircleShape)
                .background(
                    Brush.sweepGradient(
                        listOf(Color(0xFF333844), Color(0xFF7B8394), Color(0xFF1F232C), Color(0xFF646C7C), Color(0xFF333844))
                    )
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension * 0.492f
                val dotCount = 72
                for (i in 0 until dotCount) {
                    val a = (i * (360.0 / dotCount)) * PI / 180.0
                    val p = Offset(c.x + (r * cos(a)).toFloat(), c.y + (r * sin(a)).toFloat())
                    drawCircle(Color(0xCCE2E8F0), if (i % 2 == 0) 1.75f else 1.15f, p)
                }
            }
        }

        // 3. Spinning 180g Picture-Disc LP (1:1 locked circle | tap anywhere on disc to cycle all 6 pressings!)
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = leftOffset, y = topOffset)
                .requiredSize(discDiameter)
                .aspectRatio(1f)
                .graphicsLayer { rotationZ = discAngle }
                .clip(CircleShape)
                .background(Color(0xFF0C0D12))
                .border(2.2.dp, Color(0xFF090A0D), CircleShape)
                .clickable {
                    val all = BounzeVinylPressingMode.values()
                    pressing = all[(pressing.ordinal + 1) % all.size]
                }
        ) {
            BounzeStageCoverArt(
                model = coverModel,
                fallbackColor = baseWash,
                modifier = Modifier.fillMaxSize()
            )

            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                val c = Offset(size.width / 2f, size.height / 2f)

                when (pressing) {
                    BounzeVinylPressingMode.SHIMMER -> drawCircle(Color(0x880D0D12), r, c)
                    BounzeVinylPressingMode.METALLIC -> drawCircle(
                        brush = Brush.sweepGradient(
                            listOf(Color(0x52222228), Color(0x46FFFFFF), Color(0x5216161B), Color(0x46FFFFFF), Color(0x52222228)),
                            center = c
                        ),
                        radius = r,
                        center = c
                    )
                    BounzeVinylPressingMode.GLITTER -> {
                        drawCircle(Color(0x42121218), r, c)
                        for (i in 0 until 56) {
                            val a = (i * 137.5f) * (PI / 180.0)
                            val d = r * (0.24f + (i % 11) * 0.065f)
                            drawCircle(Color.White.copy(alpha = 0.38f), 2.1f, Offset(c.x + (d * cos(a)).toFloat(), c.y + (d * sin(a)).toFloat()))
                        }
                    }
                    BounzeVinylPressingMode.PINWHEEL -> {
                        for (sector in 0 until 8 step 2) {
                            drawArc(accentRaw.copy(alpha = 0.24f), sector * 45f, 45f, true, Offset.Zero, size)
                        }
                    }
                    BounzeVinylPressingMode.TRICOLOR -> {
                        drawArc(accentRaw.copy(alpha = 0.24f), 0f, 120f, true, Offset.Zero, size)
                        drawArc(Color.White.copy(alpha = 0.14f), 120f, 120f, true, Offset.Zero, size)
                        drawArc(Color.Black.copy(alpha = 0.30f), 240f, 120f, true, Offset.Zero, size)
                    }
                    BounzeVinylPressingMode.PICTURE -> Unit
                }

                // 56 authentic micro-grooves + track-separator silent bands + glossy deadwax runout zone
                for (i in 1..56) {
                    val frac = 0.31f + (i / 56f) * 0.665f
                    val isBandGap = (i == 14 || i == 29 || i == 43 || i == 53)
                    drawCircle(
                        color = when {
                            isBandGap -> Color.Black.copy(alpha = 0.36f)
                            i % 3 == 0 -> Color.White.copy(alpha = 0.11f)
                            else -> Color.Black.copy(alpha = 0.19f)
                        },
                        radius = r * frac,
                        center = c,
                        style = Stroke(width = if (isBandGap) 2.2f else 0.9f)
                    )
                }
                // Inner deadwax band + raised center label ring
                drawCircle(Color.Black.copy(alpha = 0.24f), r * 0.295f, c, style = Stroke(width = r * 0.045f))
                drawCircle(Color.White.copy(alpha = 0.18f), r * 0.272f, c, style = Stroke(width = 1.4f))

                // Dual-lobe studio lacquer specular light sheen
                drawCircle(
                    brush = Brush.sweepGradient(
                        0.00f to Color.Transparent,
                        0.09f to Color.White.copy(alpha = 0.24f),
                        0.18f to Color.Transparent,
                        0.49f to Color.Transparent,
                        0.59f to Color.White.copy(alpha = 0.16f),
                        0.68f to Color.Transparent,
                        1.00f to Color.Transparent,
                        center = c
                    ),
                    radius = r * 0.985f,
                    center = c
                )
                // Raised 180g vinyl outer lip & machined stainless spindle
                drawCircle(Color(0xE0090A0D), r * 0.990f, c, style = Stroke(width = 9.5f))
                drawCircle(Color.White.copy(alpha = 0.22f), r * 0.974f, c, style = Stroke(width = 1.5f))
                drawCircle(Color(0xFF14161D), r * 0.072f, c)
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFFFFFFFF), Color(0xFF94A3B8), Color(0xFF334155)), center = c - Offset(2f, 2f), radius = r * 0.045f),
                    radius = r * 0.032f,
                    center = c
                )
                drawCircle(Color(0xFF101218), r * 0.013f, c)
            }
        }

        // 4. COMPLETE HYPER-REALISTIC MACHINED TONEARM ASSEMBLY (Gimbal, Anti-Skate Dial, Cue Lever,
        //    Calibrated Counterweight, S-Tube + Cast Shadow, SME Collar, 4 Colored Cartridge Wires, Stylus!)
        Canvas(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .fillMaxSize()
        ) {
            val pivot = Offset(size.width * 0.89f, size.height * 0.115f)
            val unit = (size.minDimension / 340f).coerceIn(0.85f, 1.50f)

            // 4A. Matte-black pill plinth base + recessed shadow + mounting hex bolts
            drawRoundRect(
                color = Color(0x70000000),
                topLeft = Offset(pivot.x - 32f * unit + 5f, pivot.y - 38f * unit + 7f),
                size = Size(64f * unit, 118f * unit),
                cornerRadius = CornerRadius(32f * unit, 32f * unit)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF252933), Color(0xFF111318))),
                topLeft = Offset(pivot.x - 32f * unit, pivot.y - 38f * unit),
                size = Size(64f * unit, 118f * unit),
                cornerRadius = CornerRadius(32f * unit, 32f * unit)
            )
            drawRoundRect(
                color = Color(0x40FFFFFF),
                topLeft = Offset(pivot.x - 32f * unit, pivot.y - 38f * unit),
                size = Size(64f * unit, 118f * unit),
                cornerRadius = CornerRadius(32f * unit, 32f * unit),
                style = Stroke(width = 1.6f * unit)
            )

            // 4B. Anti-Skate Rotary Dial (lower-left of gimbal plinth)
            val asCenter = Offset(pivot.x - 16f * unit, pivot.y + 42f * unit)
            drawCircle(Color(0xFF0A0C10), 10.5f * unit, asCenter)
            drawCircle(
                brush = Brush.sweepGradient(listOf(Color(0xFFE2E8F0), Color(0xFF64748B), Color(0xFFF8FAFC), Color(0xFF475569), Color(0xFFE2E8F0)), center = asCenter),
                radius = 9.0f * unit,
                center = asCenter
            )
            drawCircle(Color(0xFF1B1E26), 6.2f * unit, asCenter)
            drawLine(Color(0xFFF8FAFC), asCenter, Offset(asCenter.x + 4.5f * unit, asCenter.y - 3.5f * unit), strokeWidth = 1.6f * unit, cap = StrokeCap.Round)

            // 4C. Metallic Cueing Lift Lever + White Tip + Armrest Cradle
            val leverStart = Offset(pivot.x + 12f * unit, pivot.y + 26f * unit)
            val leverEnd = Offset(pivot.x + 34f * unit, pivot.y + 41f * unit)
            drawLine(Color(0x66000000), leverStart + Offset(2f, 3f), leverEnd + Offset(2f, 3f), strokeWidth = 3.6f * unit, cap = StrokeCap.Round)
            drawLine(Color(0xFFDCE1EB), leverStart, leverEnd, strokeWidth = 3.0f * unit, cap = StrokeCap.Round)
            drawCircle(Color(0xFFFAFAFC), 4.2f * unit, leverEnd)

            // Chrome armrest post (bottom of plinth)
            val restPos = Offset(pivot.x + 5f * unit, pivot.y + 62f * unit)
            drawRoundRect(Color(0xFF0F1116), Offset(restPos.x - 7f * unit, restPos.y - 5f * unit), Size(14f * unit, 10f * unit), CornerRadius(4f * unit, 4f * unit))
            drawRoundRect(Color(0xFF94A3B8), Offset(restPos.x - 7f * unit, restPos.y - 5f * unit), Size(14f * unit, 10f * unit), CornerRadius(4f * unit, 4f * unit), style = Stroke(1.3f * unit))

            // 4D. Concentric Machined Gimbal Bearing Ring & Inner Bearing Cap
            drawCircle(Color(0x60000000), 27f * unit, Offset(pivot.x + 2f, pivot.y + 3f))
            drawCircle(
                brush = Brush.sweepGradient(
                    listOf(Color(0xFFEDF0F7), Color(0xFF757C8A), Color(0xFFFFFFFF), Color(0xFF565C68), Color(0xFFEDF0F7)),
                    center = pivot
                ),
                radius = 25.5f * unit,
                center = pivot
            )
            drawCircle(Color(0xFF181A20), 19.5f * unit, pivot)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFF6F8FB), Color(0xFFB5BAC6), Color(0xFF4F5460)),
                    center = Offset(pivot.x - 4f * unit, pivot.y - 4f * unit),
                    radius = 20f * unit
                ),
                radius = 17.0f * unit,
                center = pivot
            )

            rotate(degrees = tonearmAngle, pivot = pivot) {
                // 4E. Machined Brushed-Aluminum Gimbal Yoke Block + Dual Bearing Screws
                val blockRectTop = Offset(pivot.x - 13.5f * unit, pivot.y - 15.5f * unit)
                val blockSize = Size(29f * unit, 31f * unit)
                drawRoundRect(
                    color = Color(0x55000000),
                    topLeft = Offset(blockRectTop.x + 3f, blockRectTop.y + 4f),
                    size = blockSize,
                    cornerRadius = CornerRadius(9f * unit, 9f * unit)
                )
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFFA7ADB9), Color(0xFFFFFFFF), Color(0xFFD2D7E2), Color(0xFF818794))),
                    topLeft = blockRectTop,
                    size = blockSize,
                    cornerRadius = CornerRadius(9f * unit, 9f * unit)
                )
                drawRoundRect(color = Color(0xFF181A20), topLeft = blockRectTop, size = blockSize, cornerRadius = CornerRadius(9f * unit, 9f * unit), style = Stroke(1.5f * unit))
                drawCircle(Color(0xFF282C36), 3.6f * unit, Offset(pivot.x + 2f * unit, pivot.y - 5.5f * unit))
                drawCircle(Color(0xFFCBD5E1), 1.5f * unit, Offset(pivot.x + 2f * unit, pivot.y - 5.5f * unit))
                drawCircle(Color(0xFF64748B), 2.4f * unit, Offset(pivot.x + 2f * unit, pivot.y + 6.5f * unit))

                // 4F. Calibrated Knurled Cylindrical Counterweight with Tracking-Force Scale Ring
                val cwTop = Offset(pivot.x - 11f * unit, pivot.y - 48f * unit)
                val cwSize = Size(22f * unit, 30f * unit)
                drawRoundRect(Color(0x58000000), Offset(cwTop.x + 3f, cwTop.y + 4f), cwSize, CornerRadius(6f * unit, 6f * unit))
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFF838996), Color(0xFFF9FAFD), Color(0xFFCFD4DE), Color(0xFF5F6572))),
                    topLeft = cwTop,
                    size = cwSize,
                    cornerRadius = CornerRadius(6f * unit, 6f * unit)
                )
                // Black calibrated tracking-force dial collar
                drawRect(Color(0xFF1A1D25), Offset(cwTop.x + 0.5f, cwTop.y + 20f * unit), Size(cwSize.width - 1f, 6.5f * unit))
                for (t in 0..4) {
                    val tx = cwTop.x + 3.5f * unit + t * 3.8f * unit
                    drawLine(Color(0xFFE2E8F0), Offset(tx, cwTop.y + 21f * unit), Offset(tx, cwTop.y + 25f * unit), strokeWidth = 1.1f * unit)
                }

                // 4G. Long Polished Chrome S-Curved Tonearm Tube + Parallel Cast Shadow
                val armStart = Offset(pivot.x + 1f * unit, pivot.y + 13.5f * unit)
                val elbow = Offset(pivot.x - size.width * 0.044f, size.height * 0.56f)
                val neck = Offset(pivot.x - size.width * 0.114f, size.height * 0.655f)
                val tip = Offset(pivot.x - size.width * 0.178f, size.height * 0.722f)

                val shadowPath = Path().apply {
                    moveTo(armStart.x + 8f * unit, armStart.y + 9f * unit)
                    lineTo(elbow.x + 8f * unit, elbow.y + 9f * unit)
                    quadraticTo(neck.x + 8f * unit, neck.y + 9f * unit, tip.x + 8f * unit, tip.y + 9f * unit)
                }
                drawPath(shadowPath, Color.Black.copy(alpha = 0.44f), style = Stroke(width = 12f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round))

                val armPath = Path().apply {
                    moveTo(armStart.x, armStart.y)
                    lineTo(elbow.x, elbow.y)
                    quadraticTo(neck.x, neck.y, tip.x, tip.y)
                }
                drawPath(armPath, Color(0xFF14161B), style = Stroke(width = 11.2f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(
                    armPath,
                    brush = Brush.horizontalGradient(listOf(Color(0xFF9EA4B0), Color(0xFFFFFFFF), Color(0xFFC8CDD8), Color(0xFF7B818E))),
                    style = Stroke(width = 8.4f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                val specPath = Path().apply {
                    moveTo(armStart.x - 1.4f * unit, armStart.y)
                    lineTo(elbow.x - 1.4f * unit, elbow.y)
                    quadraticTo(neck.x - 1.4f * unit, neck.y, tip.x - 1.4f * unit, tip.y)
                }
                drawPath(specPath, Color.White.copy(alpha = 0.88f), style = Stroke(width = 2.0f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round))

                // 4H. Knurled SME Bayonet Locking Collar + 4 Color-Coded Cartridge Lead Wires
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFFFFFFFF), Color(0xFF7B818E)), center = neck, radius = 9f * unit),
                    radius = 7.4f * unit,
                    center = neck
                )
                drawCircle(Color(0xFF181A20), 7.4f * unit, neck, style = Stroke(1.6f * unit))
                // 4 audiophile cartridge lead wires (red, white, green, blue)
                val wireCols = listOf(Color(0xFFEF4444), Color(0xFFF8FAFC), Color(0xFF22C55E), Color(0xFF3B82F6))
                wireCols.forEachIndexed { wi, wc ->
                    val off = (wi - 1.5f) * 2.4f * unit
                    drawLine(
                        wc,
                        Offset(neck.x + off * 0.7f, neck.y + 4f * unit),
                        Offset(neck.x - 4f * unit + off, neck.y + 11f * unit),
                        strokeWidth = 1.3f * unit,
                        cap = StrokeCap.Round
                    )
                }

                // 4I. Matte-Black Headshell + Dual Stainless Screws + Curved Finger Lift + Cantilever + Diamond Stylus
                val headShadow = Path().apply {
                    moveTo(neck.x - 2f * unit, neck.y - 3f * unit)
                    lineTo(neck.x + 13f * unit, neck.y + 9f * unit)
                    lineTo(tip.x + 6f * unit, tip.y + 23f * unit)
                    lineTo(tip.x - 13f * unit, tip.y + 13f * unit)
                    close()
                }
                drawPath(headShadow, Color.Black.copy(alpha = 0.42f))

                val head = Path().apply {
                    moveTo(neck.x - 5f * unit, neck.y - 6f * unit)
                    lineTo(neck.x + 11f * unit, neck.y + 6f * unit)
                    lineTo(tip.x + 4f * unit, tip.y + 20f * unit)
                    lineTo(tip.x - 16f * unit, tip.y + 10f * unit)
                    close()
                }
                drawPath(head, Brush.linearGradient(listOf(Color(0xFF1E212B), Color(0xFF0E1015))))
                drawPath(head, Color(0xFF4B5160), style = Stroke(width = 1.7f * unit, join = StrokeJoin.Round))

                // Dual silver cartridge mounting screws
                drawCircle(Color(0xFFF1F5F9), 2.5f * unit, Offset(tip.x - 0.5f * unit, tip.y + 4.5f * unit))
                drawCircle(Color(0xFF111318), 1.0f * unit, Offset(tip.x - 0.5f * unit, tip.y + 4.5f * unit))
                drawCircle(Color(0xFFF1F5F9), 2.5f * unit, Offset(tip.x - 9.0f * unit, tip.y + 0.5f * unit))
                drawCircle(Color(0xFF111318), 1.0f * unit, Offset(tip.x - 9.0f * unit, tip.y + 0.5f * unit))

                // Curved brushed-aluminum finger lift hook
                val hook = Path().apply {
                    moveTo(tip.x - 12f * unit, tip.y + 9.5f * unit)
                    quadraticTo(tip.x - 26f * unit, tip.y + 12f * unit, tip.x - 31f * unit, tip.y + 25f * unit)
                }
                drawPath(hook, Color(0xFF14161D), style = Stroke(width = 4.6f * unit, cap = StrokeCap.Round))
                drawPath(hook, Color(0xFFECEFF5), style = Stroke(width = 2.8f * unit, cap = StrokeCap.Round))

                // Visible aluminum cantilever + bright diamond stylus tip
                drawLine(
                    Color(0xFFE2E8F0),
                    Offset(tip.x - 4f * unit, tip.y + 14f * unit),
                    Offset(tip.x - 8f * unit, tip.y + 21f * unit),
                    strokeWidth = 1.7f * unit,
                    cap = StrokeCap.Round
                )
                drawCircle(Color(0xFFFFFFFF), 2.6f * unit, Offset(tip.x - 8f * unit, tip.y + 21.5f * unit))
            }
        }
    }
}


@Composable
fun BounzeLpPhotoStage(
    track: TrackEntity?,
    telemetry: Any? = null,
    isPlaying: Boolean,
    progressFraction: Float,
    onTapOpenLyrics: () -> Unit = {},
    modifier: Modifier = Modifier,
    activeLyricLine: String = ""
) {
    val titleText = (track?.title)?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = (track?.artist)?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val (baseWash, _) = remember(titleText, artistText) {
        bounzeSeedPalette("$titleText|$artistText")
    }
    val deepWash = Color(
        red = (baseWash.red * 0.48f).coerceIn(0.08f, 0.28f),
        green = (baseWash.green * 0.48f).coerceIn(0.08f, 0.28f),
        blue = (baseWash.blue * 0.50f).coerceIn(0.10f, 0.30f),
        alpha = 1f
    )

    Box(
        modifier = modifier
            .fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(22.dp))
                .background(deepWash)
                .border(2.5.dp, Color(0xFF111114), RoundedCornerShape(22.dp))
                .clickable(onClick = onTapOpenLyrics)
        ) {
            val animatedCoverUrl by produceState(
                initialValue = "",
                key1 = track?.id,
                key2 = track?.artist,
                key3 = track?.album
            ) {
                value = if (track != null) {
                    runCatching {
                        com.example.orng.online.BounzeRichMetadataAndArtEngine.fetchTrackAnimatedCoverUrl(
                            artistName = track.artist,
                            albumTitle = track.album,
                            trackTitle = track.title
                        )
                    }.getOrDefault("")
                } else ""
            }
            BounzeStageCoverArt(
                model = coverModel,
                fallbackColor = baseWash,
                modifier = Modifier.fillMaxSize()
            )
            if (animatedCoverUrl.startsWith("http")) {
                BounzeAnimatedCanvasPlayer(
                    hlsUrl = animatedCoverUrl,
                    isPlaying = isPlaying,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.72f to Color.Transparent,
                            1.0f to deepWash.copy(alpha = 0.58f)
                        )
                    )
            )
        }
    }
}

@Composable
fun BounzeCurvedArcCoverStage(
    track: TrackEntity?,
    telemetry: Any? = null,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onTapOpenLyrics: () -> Unit = {},
    modifier: Modifier = Modifier,
    activeLyricLine: String = ""
) {
    val titleText = (track?.title)?.toString().orEmpty().ifBlank { "Now Playing" }
    val artistText = (track?.artist)?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val (baseWash, accentRaw) = remember(titleText, artistText) {
        bounzeSeedPalette("$titleText|$artistText")
    }
    val deepWash = Color(
        red = (baseWash.red * 0.44f).coerceIn(0.08f, 0.28f),
        green = (baseWash.green * 0.44f).coerceIn(0.08f, 0.28f),
        blue = (baseWash.blue * 0.44f).coerceIn(0.09f, 0.30f),
        alpha = 1f
    )
    val fgPrimary = remember(deepWash) { bounzeReadableOn(deepWash) }
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(22.dp))
            .background(deepWash)
            .border(2.5.dp, Color(0xFF111114), RoundedCornerShape(22.dp))
            .clickable(onClick = onTapOpenLyrics)
    ) {
        BounzeArtworkMeshBackdrop(
            artworkUrl = track?.artUri,
            fallbackSeedColor = baseWash,
            trackKey = track?.id ?: titleText,
            modifier = Modifier.fillMaxSize(),
        )
        val arcHeight = maxHeight * 0.66f

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(arcHeight)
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
                            quadraticTo(w * 0.56f, h * 0.98f, 0f, h * 0.95f)
                            close()
                        }
                        drawContext.canvas.save()
                        drawContext.canvas.clipPath(clipPath)
                        this@drawWithContent.drawContent()
                        drawContext.canvas.restore()

                        val trackArc = Path().apply {
                            moveTo(w * 0.10f, h * 0.98f)
                            quadraticTo(w * 0.54f, h * 0.97f, w * 0.90f, h * 0.78f)
                        }
                        drawPath(trackArc, Color.White.copy(alpha = 0.28f), style = Stroke(width = 5f, cap = StrokeCap.Round))

                        val inv = 1f - progress
                        val endX = w * (0.10f + progress * 0.80f)
                        val endY = (inv * inv * (h * 0.98f)) + (2f * inv * progress * (h * 0.97f)) + (progress * progress * (h * 0.78f))
                        val activeArc = Path().apply {
                            moveTo(w * 0.10f, h * 0.98f)
                            quadraticTo(w * (0.10f + progress * 0.44f), h * (0.98f - progress * 0.04f), endX, endY)
                        }
                        drawPath(activeArc, accentRaw, style = Stroke(width = 6f, cap = StrokeCap.Round))
                    }
            ) {
                val arcMotionUrl by produceState(initialValue = "", key1 = track?.id, key2 = track?.artist, key3 = track?.album) {
            value = if (track != null) runCatching {
                com.example.orng.online.BounzeRichMetadataAndArtEngine.fetchTrackAnimatedCoverUrl(track.artist, track.album, track.title)
            }.getOrDefault("") else ""
        }
        BounzeStageCoverArt(
                    model = coverModel,
                    fallbackColor = baseWash,
                    modifier = Modifier.fillMaxSize()
                )
        if (arcMotionUrl.startsWith("http")) {
            BounzeAnimatedCanvasPlayer(
                hlsUrl = arcMotionUrl,
                isPlaying = isPlaying,
                modifier = Modifier.fillMaxSize()
            )
        }
            }
            Text(
                text = bounzeFormatTime(positionMs),
                color = fgPrimary.copy(alpha = 0.85f),
                fontSize = 11.sp,
                fontFamily = FontFamily.SansSerif,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 10.dp, bottom = 2.dp)
            )
            Text(
                text = bounzeFormatTime(durationMs),
                color = fgPrimary.copy(alpha = 0.85f),
                fontSize = 11.sp,
                fontFamily = FontFamily.SansSerif,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 10.dp, bottom = 38.dp)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            PosterExpressiveTitle(
                text = titleText,
                baseSize = 23.sp,
                fontFamily = FontFamily.SansSerif,
                color = fgPrimary,
                reduceMotion = false,
                modifier = Modifier.fillMaxWidth(),
            )
            if (artistText.isNotBlank()) {
                Text(
                    text = artistText,
                    color = fgPrimary.copy(alpha = 0.78f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }
            if (activeLyricLine.isNotBlank()) {
                Text(
                    text = activeLyricLine,
                    color = accentRaw,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun BounzeTurntableSkinUpgrade(
    track: TrackEntity?,
    isPlaying: Boolean,
    playbackSpeed: Float,
    positionMs: Long,
    durationMs: Long,
    envelope: Any? = null,
    reducedMotion: Boolean,
    activeLyricLine: String = "",
    onTogglePlay: () -> Unit,
    onSpeedChange: (Float) -> Unit
) {
    val titleText = (track?.title)?.toString().orEmpty()
    val artistText = (track?.artist)?.toString().orEmpty()
    val coverModel: Any? = track?.artUri
    val (accentVinyl, highlightColor) = remember(titleText, artistText) {
        bounzeSeedPalette("$titleText|$artistText")
    }
    var colorVinyl by remember { mutableStateOf(false) }
    var spinAngle by remember { mutableStateOf(0f) }

    LaunchedEffect(isPlaying, playbackSpeed, reducedMotion) {
        var lastNs = 0L
        while (isPlaying && !reducedMotion) {
            withFrameNanos { nowNs ->
                if (lastNs != 0L) {
                    val dt = (nowNs - lastNs) / 1_000_000_000f
                    spinAngle = (spinAngle + dt * 66f * playbackSpeed.coerceIn(0.5f, 2f)) % 360f
                }
                lastNs = nowNs
            }
        }
    }

    val playFrac = (positionMs.toFloat() / durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
    val armAngle by animateFloatAsState(
        targetValue = if (isPlaying) 24f + playFrac * 18f else 3f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 200f),
        label = "classic_turntable_arm"
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(322.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(listOf(Color(0xFF22232B), Color(0xFF14151B)))
                )
                .border(2.5.dp, Color(0xFF111114), RoundedCornerShape(22.dp))
                .clickable(onClick = onTogglePlay)
        ) {
            val platterSize = minOf(maxWidth - 36.dp, 286.dp)
            val labelSize = platterSize * 0.42f

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 12.dp)
                    .size(platterSize)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.minDimension / 2f
                    val c = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(Color(0xFF0A0A0D), r, Offset(c.x + 4f, c.y + 6f))
                    drawCircle(Color(0xFF3E414C), r, c)
                    for (dot in 0 until 48) {
                        val a = (dot * 7.5) * (PI / 180.0)
                        val dx = c.x + (r * 0.965f * cos(a)).toFloat()
                        val dy = c.y + (r * 0.965f * sin(a)).toFloat()
                        drawCircle(Color(0xFFD5D8E0), 2f, Offset(dx, dy))
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(platterSize * 0.93f)
                        .graphicsLayer { rotationZ = spinAngle }
                        .clip(CircleShape)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r = size.minDimension / 2f
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val vinylBase = if (colorVinyl) accentVinyl else Color(0xFF111115)
                        drawCircle(vinylBase, r, c)
                        for (g in 1..22) {
                            val frac = 0.44f + (g / 22f) * 0.53f
                            drawCircle(
                                color = if (g % 3 == 0) Color.White.copy(alpha = 0.13f) else Color.Black.copy(alpha = 0.42f),
                                radius = r * frac,
                                center = c,
                                style = Stroke(1.3f)
                            )
                        }
                        drawCircle(
                            brush = Brush.sweepGradient(
                                listOf(Color.Transparent, Color.White.copy(alpha = 0.20f), Color.Transparent, Color.White.copy(alpha = 0.14f), Color.Transparent),
                                center = c
                            ),
                            radius = r,
                            center = c
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(labelSize)
                            .clip(CircleShape)
                            .border(2.5.dp, Color(0xFF111114), CircleShape)
                    ) {
                        BounzeStageCoverArt(
                            model = coverModel,
                            fallbackColor = accentVinyl,
                            modifier = Modifier.fillMaxSize()
                        )
                        Canvas(modifier = Modifier.size(22.dp)) {
                            drawCircle(Color(0xFF121216), size.minDimension / 2f)
                            drawCircle(Color(0xFFFAF9F6), size.minDimension * 0.26f)
                        }
                    }
                }
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val pivot = Offset(size.width * 0.88f, size.height * 0.19f)
                drawCircle(Color(0xFF0C0C10), 26f, Offset(pivot.x + 3f, pivot.y + 4f))
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFFF3F4F8), Color(0xFF9EA3B0), Color(0xFF454954)), pivot, 26f),
                    radius = 24f,
                    center = pivot
                )
                drawCircle(Color(0xFF1E2028), 8f, pivot)

                rotate(degrees = armAngle, pivot = pivot) {
                    val bend = Offset(pivot.x - size.width * 0.03f, size.height * 0.62f)
                    val stylus = Offset(pivot.x - size.width * 0.16f, size.height * 0.77f)

                    val arm = Path().apply {
                        moveTo(pivot.x, pivot.y)
                        quadraticTo(pivot.x + 12f, size.height * 0.42f, bend.x, bend.y)
                        lineTo(stylus.x, stylus.y)
                    }
                    drawPath(arm, Color.Black.copy(alpha = 0.45f), style = Stroke(12f, cap = StrokeCap.Round))
                    drawPath(
                        arm,
                        Brush.horizontalGradient(listOf(Color(0xFFC9CDD6), Color(0xFFFFFFFF), Color(0xFF8C919E))),
                        style = Stroke(8.5f, cap = StrokeCap.Round)
                    )
                    drawRoundRect(
                        color = Color(0xFF141418),
                        topLeft = Offset(stylus.x - 16f, stylus.y - 6f),
                        size = Size(24f, 30f),
                        cornerRadius = CornerRadius(5f, 5f)
                    )
                    drawCircle(highlightColor, 3.5f, Offset(stylus.x - 4f, stylus.y + 18f))
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (colorVinyl) highlightColor else Color(0xFF282934))
                    .border(2.dp, Color(0xFF111114), RoundedCornerShape(50))
                    .clickable { colorVinyl = !colorVinyl }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (colorVinyl) "COLOR LP" else "180G BLACK",
                    color = if (colorVinyl) Color(0xFF111114) else Color(0xFFFAF9F6),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Black
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(1.0f to "33 RPM", 1.35f to "45 RPM", 1.75f to "78 RPM").forEach { (spd, label) ->
                val active = abs(playbackSpeed - spd) < 0.12f
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) Color(0xFFC8FF2E) else Color(0xFF1B1B20))
                        .border(2.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                        .clickable { onSpeedChange(spd) }
                ) {
                    Text(
                        text = label,
                        color = if (active) Color(0xFF111114) else Color(0xFFFAF9F6),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
