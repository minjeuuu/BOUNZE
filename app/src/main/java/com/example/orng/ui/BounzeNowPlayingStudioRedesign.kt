package com.example.orng.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Reorder
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import coil.compose.AsyncImage
import com.example.ui.theme.LocalOrngTokens
import com.example.orng.data.RepeatModeState
import com.example.orng.data.TrackEntity

private fun parseAccentHexSafe(raw: String?, fallback: Color): Color {
    val clean = raw?.trim().orEmpty()
    if (clean.isBlank()) return fallback
    return runCatching {
        val norm = if (clean.startsWith("#")) clean else "#$clean"
        Color(android.graphics.Color.parseColor(norm))
    }.getOrDefault(fallback)
}

fun resolveStageFriendlyLabel(stageMode: String, activeSkinName: String): String = when (stageMode.uppercase(Locale.US)) {
    "PICTURE_VINYL" -> "Picture Disc LP"
    "LP_PHOTO" -> "LP Photo"
    "CURVED_ARC" -> "Curved Arc"
    "VISUALIZER" -> "Studio Visualizer"
    "CARTOON" -> "Cartoon Stage"
    "RETRO_RADIO" -> "Retro Radio"
    "REEL_TO_REEL" -> "Reel-to-Reel"
    "BOOMBOX" -> "Hi-Fi Boombox"
    "DRUM_MACHINE" -> "Drum Machine"
    "CRT_TV" -> "CRT Monitor"
    "HOLO_CARD" -> "Holo Photocard"
    "POLAROID" -> "Instant Film"
    "HANDHELD_DMG" -> "Pocket DMG"
    "VU_CONSOLE" -> "Analog VU Deck"
    "CLEAR_WALKMAN" -> "Clear Walkman"
    "SWISS_POSTER" -> "Swiss Poster"
    "BAUHAUS_GRID" -> "Bauhaus Grid"
    "RISO_PRINT" -> "Riso Print"
    "DUAL_DJ" -> "Dual DJ Deck"
    "NEON_JUKEBOX" -> "Neon Jukebox"
    "ZINE_POSTER" -> "Vinyl Zine"
    "DOT_MATRIX_SCOPE" -> "Dot Oscilloscope"
    "RETRO_D3" -> "Retro 3D Scope"
    "SKIN" -> activeSkinName
        .replace('_', ' ')
        .lowercase(Locale.US)
        .split(' ')
        .filter { it.isNotBlank() }
        .joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
        .ifBlank { "Hardware Deck" }
    else -> "Cover Art"
}

/**
 * Museum-Grade Neo-Brutalist Studio Backdrop:
 * Keeps BOUNZE's crisp architectural grid while layering a lush, softly blended
 * album-artwork ambient aura behind the upper stage so every song colors the studio.
 */
@Composable
fun BounzeNowPlayingStudioBackdrop(
    track: TrackEntity?,
    isPlaying: Boolean,
    beatPulse: Float,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val isDark = tokens.palette.isDark
    val auraSeed = remember(track?.id, track?.artSeedColorHex, track?.artAccentColorHex) {
        parseAccentHexSafe(track?.artSeedColorHex, tokens.palette.accent)
    }
    val pulseBoost = if (isPlaying) (beatPulse.coerceIn(0f, 1f) * 0.06f) else 0f

    Box(modifier = modifier) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {}

        if (!track?.artUri.isNullOrBlank()) {
            AsyncImage(
                model = track?.artUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp)
                    .alpha(if (isDark) (0.20f + pulseBoost) else (0.11f + pulseBoost * 0.6f))
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.00f to auraSeed.copy(alpha = if (isDark) 0.24f else 0.14f),
                        0.32f to auraSeed.copy(alpha = if (isDark) 0.12f else 0.06f),
                        0.58f to tokens.palette.bg.copy(alpha = if (isDark) 0.88f else 0.90f),
                        1.00f to tokens.palette.bg.copy(alpha = if (isDark) 0.96f else 0.96f)
                    )
                )
        )
    }
}

/**
 * Completely Redesigned Floating Neo-Brutalist Now Playing Top Header:
 * - Left: Tactile 41dp Collapse / Back actuator with offset shadow
 * - Center: Interactive Live Stage Pill (shows active stage style — tap to open Stage Studio!)
 * - Right: Streamlined Video + More tactile buttons (plus PiP / Queue / Split controls when relevant)
 */
@Composable
fun BounzeRedesignedNowPlayingTopBar(
    mode: String,
    queueSize: Int,
    stageMode: String,
    activeSkinName: String,
    isFullScreenPanel: Boolean,
    isTabletPlayer: Boolean,
    canOfferSplitDeck: Boolean,
    useTabletSplitDeck: Boolean,
    videoSessionActive: Boolean,
    isPlaying: Boolean,
    videoIsLivePlaying: Boolean,
    stageInk: Color,
    onCollapse: () -> Unit,
    onBackToDeck: () -> Unit,
    onOpenStageGrid: () -> Unit,
    onOpenTrackMenu: () -> Unit,
    onOpenQueueManage: () -> Unit,
    onEnterPip: () -> Unit,
    onToggleVideo: () -> Unit,
    onToggleSplitDeck: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    var swipeDownY by remember { mutableFloatStateOf(0f) }
    val stageTitle = remember(stageMode, activeSkinName) {
        resolveStageFriendlyLabel(stageMode, activeSkinName)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isFullScreenPanel) tokens.palette.surface else Color.Transparent)
            .statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .then(if (isTabletPlayer) Modifier.widthIn(max = 1480.dp) else Modifier)
                .fillMaxWidth()
                .padding(horizontal = if (isTabletPlayer) 24.dp else 16.dp, vertical = 8.dp)
                .height(44.dp)
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { swipeDownY = 0f },
                        onVerticalDrag = { _, drag -> swipeDownY += drag },
                        onDragEnd = {
                            if (swipeDownY > 72f) onCollapse()
                            swipeDownY = 0f
                        }
                    )
                }
        ) {
            StudioTopActuatorButton(
                fillColor = tokens.palette.surface,
                borderColor = tokens.palette.borderColor,
                onClick = { if (mode != "DECK") onBackToDeck() else onCollapse() },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .coachAnchor("coach_player_collapse")
                    .testTag("np_collapse_button")
            ) {
                Icon(
                    Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Collapse or back",
                    tint = stageInk,
                    modifier = Modifier.size(22.dp)
                )
            }

            val centerText = when (mode) {
                "QUEUE" -> "UP NEXT ($queueSize)"
                "EQ" -> "AUDIO EFFECTS"
                "INFO" -> "TRACK INFO"
                "VIDEO" -> "LIVE VIDEO"
                else -> stageTitle
            }
            val isStagePillClickable = mode == "DECK"
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 56.dp)
                    .padding(end = 2.dp, bottom = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 2.dp, y = 2.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(tokens.shadowColor)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (isStagePillClickable) tokens.palette.surface else Color(0xFF14161D))
                        .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(999.dp))
                        .then(
                            if (isStagePillClickable) Modifier.bouncyClick { onOpenStageGrid() }
                            else Modifier
                        )
                        .padding(horizontal = 13.dp, vertical = 7.dp)
                ) {
                    if (isStagePillClickable) {
                        Icon(
                            imageVector = Icons.Rounded.GridView,
                            contentDescription = null,
                            tint = if (tokens.palette.isDark) Color(0xFFCCFF00) else Color(0xFF111111),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = centerText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = if (isStagePillClickable) tokens.bodyFont else tokens.displayFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            letterSpacing = if (isStagePillClickable) 0.2.sp else 0.8.sp
                        ),
                        color = if (isStagePillClickable) stageInk else Color(0xFFCCFF00),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isStagePillClickable) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Switch Stage Style",
                            tint = tokens.palette.inkMuted,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (mode) {
                    "QUEUE" -> {
                        StudioTopActuatorButton(
                            fillColor = Color(0xFFFFD84D),
                            borderColor = Color(0xFF111111),
                            onClick = onOpenQueueManage,
                            modifier = Modifier.testTag("np_queue_manage_btn")
                        ) {
                            Icon(Icons.Rounded.Reorder, contentDescription = "Manage Queue", tint = Color(0xFF111111), modifier = Modifier.size(19.dp))
                        }
                        StudioVideoToggleButton(
                            isVideoActive = false,
                            isPlaying = isPlaying,
                            onClick = onToggleVideo
                        )
                    }

                    "VIDEO" -> {
                        StudioTopActuatorButton(
                            fillColor = Color(0xFFFFD84D),
                            borderColor = Color(0xFF111111),
                            onClick = onEnterPip,
                            modifier = Modifier
                                .coachAnchor("coach_video_pip")
                                .testTag("np_video_pip_btn")
                        ) {
                            Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "Picture in Picture", tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                        }
                        StudioTopActuatorButton(
                            fillColor = tokens.palette.surface,
                            borderColor = tokens.palette.borderColor,
                            onClick = onOpenTrackMenu,
                            modifier = Modifier.testTag("np_quick_tools_btn")
                        ) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "Options", tint = stageInk, modifier = Modifier.size(19.dp))
                        }
                        StudioVideoToggleButton(
                            isVideoActive = true,
                            isPlaying = videoIsLivePlaying || isPlaying,
                            onClick = onToggleVideo
                        )
                    }

                    else -> {
                        if (canOfferSplitDeck) {
                            StudioTopActuatorButton(
                                fillColor = if (useTabletSplitDeck) Color(0xFFCCFF00) else tokens.palette.surface,
                                borderColor = tokens.palette.borderColor,
                                onClick = onToggleSplitDeck
                            ) {
                                Icon(
                                    imageVector = if (useTabletSplitDeck) Icons.Rounded.ViewStream else Icons.Rounded.VerticalSplit,
                                    contentDescription = "Split Layout",
                                    tint = if (useTabletSplitDeck) Color(0xFF111111) else stageInk,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        StudioVideoToggleButton(
                            isVideoActive = videoSessionActive,
                            isPlaying = isPlaying || videoIsLivePlaying,
                            onClick = onToggleVideo
                        )
                        StudioTopActuatorButton(
                            fillColor = tokens.palette.surface,
                            borderColor = tokens.palette.borderColor,
                            onClick = onOpenTrackMenu,
                            modifier = Modifier.testTag("np_quick_tools_btn")
                        ) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "Track Menu", tint = stageInk, modifier = Modifier.size(19.dp))
                        }
                    }
                }
            }
        }
        if (isFullScreenPanel) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.2.dp)
                    .background(tokens.palette.borderColor)
            )
        }
    }
}

@Composable
private fun StudioTopActuatorButton(
    fillColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalOrngTokens.current
    Box(
        modifier = modifier
            .size(41.dp)
            .padding(end = 2.dp, bottom = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 2.dp, y = 2.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.shadowColor)
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
                .background(fillColor)
                .border(2.dp, borderColor, RoundedCornerShape(12.dp))
                .bouncyClick(onClick = onClick),
            content = content
        )
    }
}

@Composable
private fun StudioVideoToggleButton(
    isVideoActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    StudioTopActuatorButton(
        fillColor = if (isVideoActive) Color(0xFFFF4D9E) else Color(0xFF7CD4FF),
        borderColor = Color(0xFF111111),
        onClick = onClick
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Videocam,
                contentDescription = if (isVideoActive) "Back to Audio" else "Watch Music Video",
                tint = Color(0xFF111111),
                modifier = Modifier.size(19.dp)
            )
            if (isPlaying || isVideoActive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (isVideoActive) Color(0xFFCCFF00) else Color(0xFFFF3B5C))
                        .border(1.dp, Color(0xFF111111), CircleShape)
                )
            }
        }
    }
}

private enum class StagePhysicalMaterial {
    VINYL_PLATTER,
    HARDWARE_METAL,
    GLASS_OPTICAL,
    EDITORIAL_GALLERY
}

private fun classifyStageMaterial(stageMode: String, activeSkinName: String): StagePhysicalMaterial {
    val m = stageMode.uppercase(Locale.US)
    val s = activeSkinName.uppercase(Locale.US)
    return when {
        m == "PICTURE_VINYL" -> StagePhysicalMaterial.VINYL_PLATTER
        m == "SKIN" && (s.contains("VINYL") || s.contains("TURNTABLE")) -> StagePhysicalMaterial.VINYL_PLATTER
        m in setOf(
            "RETRO_RADIO", "REEL_TO_REEL", "BOOMBOX", "DRUM_MACHINE",
            "VU_CONSOLE", "DUAL_DJ", "HANDHELD_DMG", "SKIN"
        ) -> StagePhysicalMaterial.HARDWARE_METAL
        m in setOf(
            "CRT_TV", "CLEAR_WALKMAN", "VISUALIZER",
            "DOT_MATRIX_SCOPE", "RETRO_D3", "NEON_JUKEBOX"
        ) -> StagePhysicalMaterial.GLASS_OPTICAL
        else -> StagePhysicalMaterial.EDITORIAL_GALLERY
    }
}

/**
 * Universal Physical-Material Studio Surface:
 * Elevates ALL 20+ BOUNZE stage styles, skins & visualizers with realistic brushed-aluminum
 * bezels, corner machined screws, optical studio glass glare, or gallery lacquer sheen —
 * rendered via non-blocking drawWithContent so every tap/pinch/dial gesture works 100%.
 */
@Composable
fun BounzeRealisticStageSurface(
    stageMode: String,
    activeSkinName: String,
    isPlaying: Boolean,
    beatPulse: Float,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val material = remember(stageMode, activeSkinName) {
        classifyStageMaterial(stageMode, activeSkinName)
    }

    // Our 18 redesigned BounzeStudioMasterStages + Vinyl Platter each render their own authentic tailored chassis
    if (material == StagePhysicalMaterial.VINYL_PLATTER || stageMode.uppercase(Locale.US) in setOf(
            "RETRO_RADIO", "REEL_TO_REEL", "BOOMBOX", "DRUM_MACHINE", "CRT_TV",
            "HOLO_CARD", "POLAROID", "HANDHELD_DMG", "VU_CONSOLE", "CLEAR_WALKMAN",
            "SWISS_POSTER", "BAUHAUS_GRID", "RISO_PRINT", "DUAL_DJ", "NEON_JUKEBOX",
            "ZINE_POSTER", "DOT_MATRIX_SCOPE", "RETRO_D3"
        )
    ) {
        Box(modifier = modifier, content = content)
        return
    }

    val radius = 22.dp
    val shape = RoundedCornerShape(radius)

    Box(
        modifier = modifier
            .then(
                if (material == StagePhysicalMaterial.HARDWARE_METAL || material == StagePhysicalMaterial.GLASS_OPTICAL) {
                    Modifier.padding(end = 3.dp, bottom = 3.dp)
                } else {
                    Modifier
                }
            )
    ) {
        if (material == StagePhysicalMaterial.HARDWARE_METAL || material == StagePhysicalMaterial.GLASS_OPTICAL) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 3.5.dp, y = 3.5.dp)
                    .clip(shape)
                    .background(Color(0xFF0A0B0F))
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (material == StagePhysicalMaterial.HARDWARE_METAL || material == StagePhysicalMaterial.GLASS_OPTICAL) {
                        Modifier
                            .clip(shape)
                            .border(2.4.dp, Color(0xFF111114), shape)
                    } else {
                        Modifier
                    }
                )
                .drawWithContent {
                    drawContent()
                    val w = size.width
                    val h = size.height
                    val cr = 22.dp.toPx()

                    when (material) {
                        StagePhysicalMaterial.HARDWARE_METAL -> {
                            drawRoundRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color(0x66FFFFFF),
                                        Color(0x2494A3B8),
                                        Color(0x52F8FAFC),
                                        Color(0x381E293B),
                                        Color(0x55E2E8F0)
                                    ),
                                    start = Offset.Zero,
                                    end = Offset(w, h)
                                ),
                                cornerRadius = CornerRadius(cr, cr),
                                style = Stroke(width = 4.2.dp.toPx())
                            )
                            drawRoundRect(
                                color = Color(0x7007080C),
                                topLeft = Offset(3.5.dp.toPx(), 3.5.dp.toPx()),
                                size = Size(w - 7.dp.toPx(), h - 7.dp.toPx()),
                                cornerRadius = CornerRadius(cr - 3.dp.toPx(), cr - 3.dp.toPx()),
                                style = Stroke(width = 1.4.dp.toPx())
                            )
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    0.00f to Color.White.copy(alpha = 0.14f),
                                    0.12f to Color.Transparent,
                                    0.86f to Color.Transparent,
                                    1.00f to Color.Black.copy(alpha = 0.22f)
                                ),
                                cornerRadius = CornerRadius(cr, cr)
                            )
                            val inset = 12.dp.toPx()
                            val screwR = 3.2.dp.toPx()
                            val corners = listOf(
                                Offset(inset, inset),
                                Offset(w - inset, inset),
                                Offset(inset, h - inset),
                                Offset(w - inset, h - inset)
                            )
                            corners.forEach { pt ->
                                drawCircle(Color(0xAA0A0C10), screwR + 1.2f, pt + Offset(0.8f, 1.0f))
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        listOf(Color(0xFFF8FAFC), Color(0xFF94A3B8), Color(0xFF334155)),
                                        center = pt - Offset(1f, 1f),
                                        radius = screwR * 1.4f
                                    ),
                                    radius = screwR,
                                    center = pt
                                )
                                drawLine(
                                    color = Color(0xCC1E293B),
                                    start = pt + Offset(-screwR * 0.55f, -screwR * 0.55f),
                                    end = pt + Offset(screwR * 0.55f, screwR * 0.55f),
                                    strokeWidth = 1.1.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                            val ledPos = Offset(w - 26.dp.toPx(), 12.dp.toPx())
                            val ledColor = if (isPlaying) Color(0xFFCCFF00) else Color(0xFFFFB703)
                            drawCircle(ledColor.copy(alpha = 0.32f + beatPulse.coerceIn(0f, 1f) * 0.25f), 5.5.dp.toPx(), ledPos)
                            drawCircle(ledColor, 2.5.dp.toPx(), ledPos)
                        }

                        StagePhysicalMaterial.GLASS_OPTICAL -> {
                            val glarePath = Path().apply {
                                moveTo(w * 0.04f, 0f)
                                lineTo(w * 0.42f, 0f)
                                lineTo(w * 0.14f, h * 0.48f)
                                lineTo(0f, h * 0.34f)
                                close()
                            }
                            drawPath(
                                path = glarePath,
                                brush = Brush.linearGradient(
                                    colors = listOf(Color.White.copy(alpha = 0.15f), Color.Transparent),
                                    start = Offset(0f, 0f),
                                    end = Offset(w * 0.36f, h * 0.42f)
                                )
                            )
                            drawRoundRect(
                                brush = Brush.linearGradient(
                                    listOf(Color.White.copy(alpha = 0.42f), Color.Transparent, Color.White.copy(alpha = 0.18f))
                                ),
                                topLeft = Offset(1.5.dp.toPx(), 1.5.dp.toPx()),
                                size = Size(w - 3.dp.toPx(), h - 3.dp.toPx()),
                                cornerRadius = CornerRadius(cr - 1.5.dp.toPx(), cr - 1.5.dp.toPx()),
                                style = Stroke(width = 1.5.dp.toPx())
                            )
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    0.00f to Color.White.copy(alpha = 0.08f),
                                    0.15f to Color.Transparent,
                                    0.85f to Color.Transparent,
                                    1.00f to Color.Black.copy(alpha = 0.24f)
                                ),
                                cornerRadius = CornerRadius(cr, cr)
                            )
                        }

                        StagePhysicalMaterial.EDITORIAL_GALLERY -> {
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    0.00f to Color.White.copy(alpha = 0.10f),
                                    0.09f to Color.Transparent,
                                    0.92f to Color.Transparent,
                                    1.00f to Color.Black.copy(alpha = 0.10f)
                                ),
                                cornerRadius = CornerRadius(cr, cr)
                            )
                        }

                        StagePhysicalMaterial.VINYL_PLATTER -> Unit
                    }
                },
            content = content
        )
    }
}

/**
 * Redesigned Tactile Neo-Brutalist Studio Transport Console:
 * Machined Shuffle/Repeat pills + Brushed-Rim Prev/Next actuators + Flagship Lime Play/Pause Actuator.
 */
@Composable
fun BounzeRedesignedTransportDeck(
    isPlaying: Boolean,
    isShuffleOn: Boolean,
    repeatMode: RepeatModeState,
    stageInk: Color,
    stageMuted: Color,
    onCycleShuffle: () -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onCycleRepeat: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val playScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.97f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 360f),
        label = "studio_play_scale"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .padding(end = 2.dp, bottom = 2.dp)
                .coachAnchor("coach_player_shuffle")
                .testTag("np_shuffle_btn")
        ) {
            if (isShuffleOn) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 2.dp, y = 2.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.shadowColor)
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isShuffleOn) Color(0xFFCCFF00) else tokens.palette.surface.copy(alpha = 0.72f))
                    .border(
                        width = if (isShuffleOn) 2.dp else 1.4.dp,
                        color = if (isShuffleOn) Color(0xFF111111) else tokens.palette.borderColor.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .bouncyClick(onClick = onCycleShuffle)
            ) {
                Icon(
                    Icons.Rounded.Shuffle,
                    contentDescription = "Shuffle",
                    tint = if (isShuffleOn) Color(0xFF111111) else stageMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        MachinedTransportCircleButton(
            sizeDp = 56,
            fillBrush = Brush.verticalGradient(
                listOf(tokens.palette.surface, tokens.palette.surface2)
            ),
            borderColor = tokens.palette.borderColor,
            shadowDp = 3.5f,
            onClick = onPrev,
            modifier = Modifier.testTag("np_prev_btn")
        ) {
            Icon(
                Icons.Rounded.SkipPrevious,
                contentDescription = "Previous",
                tint = stageInk,
                modifier = Modifier.size(28.dp)
            )
        }

        MachinedTransportCircleButton(
            sizeDp = (78 * playScale).toInt().coerceIn(74, 80),
            fillBrush = Brush.verticalGradient(
                listOf(Color(0xFFD9FF3D), Color(0xFFCCFF00), Color(0xFFB3E600))
            ),
            borderColor = Color(0xFF111111),
            shadowDp = 5f,
            showMetallicRim = true,
            onClick = onTogglePlay,
            modifier = Modifier
                .coachAnchor("coach_player_play")
                .testTag("np_play_pause_btn")
        ) {
            Icon(
                if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = Color(0xFF111111),
                modifier = Modifier.size(37.dp)
            )
        }

        MachinedTransportCircleButton(
            sizeDp = 56,
            fillBrush = Brush.verticalGradient(
                listOf(tokens.palette.surface, tokens.palette.surface2)
            ),
            borderColor = tokens.palette.borderColor,
            shadowDp = 3.5f,
            onClick = onNext,
            modifier = Modifier.testTag("np_next_btn")
        ) {
            Icon(
                Icons.Rounded.SkipNext,
                contentDescription = "Next",
                tint = stageInk,
                modifier = Modifier.size(28.dp)
            )
        }

        val repeatActive = repeatMode != RepeatModeState.OFF
        Box(
            modifier = Modifier
                .size(42.dp)
                .padding(end = 2.dp, bottom = 2.dp)
                .coachAnchor("coach_player_repeat")
                .testTag("np_repeat_btn")
        ) {
            if (repeatActive) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 2.dp, y = 2.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.shadowColor)
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (repeatActive) Color(0xFF7CD4FF) else tokens.palette.surface.copy(alpha = 0.72f))
                    .border(
                        width = if (repeatActive) 2.dp else 1.4.dp,
                        color = if (repeatActive) Color(0xFF111111) else tokens.palette.borderColor.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .bouncyClick(onClick = onCycleRepeat)
            ) {
                Icon(
                    if (repeatMode == RepeatModeState.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = "Repeat",
                    tint = if (repeatActive) Color(0xFF111111) else stageMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun MachinedTransportCircleButton(
    sizeDp: Int,
    fillBrush: Brush,
    borderColor: Color,
    shadowDp: Float,
    showMetallicRim: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalOrngTokens.current
    Box(
        modifier = modifier
            .size((sizeDp + shadowDp).dp)
            .padding(end = shadowDp.dp, bottom = shadowDp.dp)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowDp.dp, y = shadowDp.dp)
                .clip(CircleShape)
                .background(tokens.shadowColor)
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(fillBrush)
                .border(2.4.dp, borderColor, CircleShape)
                .drawWithContent {
                    drawContent()
                    drawCircle(
                        brush = Brush.verticalGradient(
                            0.0f to Color.White.copy(alpha = if (showMetallicRim) 0.45f else 0.24f),
                            0.45f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.14f)
                        ),
                        radius = size.minDimension * 0.46f,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
                .bouncyClick(onClick = onClick),
            content = content
        )
    }
}
