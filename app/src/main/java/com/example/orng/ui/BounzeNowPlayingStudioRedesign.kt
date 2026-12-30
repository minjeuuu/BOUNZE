package com.example.orng.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.unit.Dp
import com.example.orng.ui.studio.BounzeArtworkMeshBackdrop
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.mutableStateOf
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
 * Real 4-blob album-artwork mesh gradient backdrop on dark/glass themes (smooth 1.4s crossfade
 * and battery-friendly settle-after-drift), and a softly album-tinted editorial paper canvas on light themes.
 */
@Composable
fun BounzeNowPlayingStudioBackdrop(
    track: TrackEntity?,
    isPlaying: Boolean,
    beatPulse: Float,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val dynPal = rememberDynamicNowPlayingPalette(track)
    val artModel = track?.artUri?.takeIf { it.isNotBlank() }

    Box(modifier = modifier.fillMaxSize()) {
        if (tokens.palette.isDark || tokens.isIosGlass) {
            BounzeArtworkMeshBackdrop(
                artworkUrl = artModel,
                fallbackSeedColor = dynPal.canvasTop,
                trackKey = track?.id ?: "np_idle",
                continuous = false,
                modifier = Modifier.fillMaxSize()
            )
            // Subtle vertical legibility scrim so top bar, stage, and bottom transport read clearly
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.14f),
                            0.45f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.34f)
                        )
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to dynPal.canvasTop.copy(alpha = 0.22f),
                            0.48f to tokens.palette.bg,
                            1.0f to dynPal.canvasBottom.copy(alpha = 0.18f)
                        )
                    )
            )
        }
    }
}

/**
 * Expanding hairline capsule scrubber modeled after flagship music players:
 * - Single unified pointer gesture loop so both taps and drags land cleanly
 * - 6.5dp idle capsule that springs to 12dp under your thumb with zero clunky knob
 * - Generous invisible vertical touch target and optional feathered A-B loop window
 */
@Composable
fun BounzeThinCapsuleSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onScrubbingChanged: (Boolean) -> Unit = {},
    abStartFrac: Float? = null,
    abEndFrac: Float? = null,
    idleHeight: Dp = 6.5.dp,
    activeHeight: Dp = 11.5.dp,
    activeColor: Color? = null,
    inactiveColor: Color? = null,
) {
    val tokens = LocalOrngTokens.current
    val fillTint = activeColor ?: if (tokens.palette.isDark) Color.White.copy(alpha = 0.92f) else tokens.palette.ink
    val trackTint = inactiveColor ?: if (tokens.palette.isDark) Color.White.copy(alpha = 0.22f) else tokens.palette.ink.copy(alpha = 0.16f)
    val loopTint = tokens.palette.accent.copy(alpha = 0.50f)

    var dragging by remember { mutableStateOf(false) }
    val barHeight by animateDpAsState(
        targetValue = if (dragging) activeHeight else idleHeight,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "bounze_thin_slider_h"
    )
    val clamped = value.coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(activeHeight + 20.dp)
            .testTag("waveform_scrubber")
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    dragging = true
                    onScrubbingChanged(true)
                    val w = size.width.coerceAtLeast(1).toFloat()
                    onValueChange((down.position.x / w).coerceIn(0f, 1f))

                    while (true) {
                        val event = awaitPointerEvent()
                        val pointer = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!pointer.pressed) {
                            pointer.consume()
                            break
                        }
                        if (pointer.positionChanged()) {
                            onValueChange((pointer.position.x / w).coerceIn(0f, 1f))
                            pointer.consume()
                        }
                    }

                    dragging = false
                    onScrubbingChanged(false)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
        ) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(color = trackTint, cornerRadius = radius)

            if (abStartFrac != null && abEndFrac != null && abEndFrac > abStartFrac) {
                val startX = (abStartFrac.coerceIn(0f, 1f) * size.width)
                val endX = (abEndFrac.coerceIn(0f, 1f) * size.width)
                if (endX > startX) {
                    drawRoundRect(
                        color = loopTint,
                        topLeft = Offset(startX, 0f),
                        size = Size(endX - startX, size.height),
                        cornerRadius = radius
                    )
                }
            }

            val filledW = (size.width * clamped).coerceIn(0f, size.width)
            if (filledW > 0f) {
                drawRoundRect(
                    color = fillTint,
                    size = Size(filledW.coerceAtLeast(size.height).coerceAtMost(size.width), size.height),
                    cornerRadius = radius
                )
            }
        }
    }
}

/**
 * Clean Minimal Now Playing Top Bar:
 * - Left: crisp Collapse / Back chevron
 * - Center: subtle tactile grab handle in DECK mode (zero stage-name pill!), section title only on sub-panels
 * - Right: Stage Style picker icon + Video + More options (all harmonized with active theme)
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

    val isDarkGlass = tokens.palette.isDark || tokens.isIosGlass
    val topBtnFill = if (isDarkGlass) Color.White.copy(alpha = 0.13f) else tokens.palette.surface.copy(alpha = 0.88f)
    val topBtnBorder = if (isDarkGlass) Color.White.copy(alpha = 0.18f) else tokens.palette.borderColor.copy(alpha = 0.35f)
    val topBtnInk = if (isDarkGlass) Color.White.copy(alpha = 0.94f) else stageInk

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
                .padding(horizontal = if (isTabletPlayer) 24.dp else 18.dp, vertical = 6.dp)
                .height(42.dp)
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
                fillColor = topBtnFill,
                borderColor = topBtnBorder,
                onClick = { if (mode != "DECK") onBackToDeck() else onCollapse() },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .coachAnchor("coach_player_collapse")
                    .testTag("np_collapse_button")
            ) {
                Icon(
                    Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Collapse or back",
                    tint = topBtnInk,
                    modifier = Modifier.size(22.dp)
                )
            }

            if (mode == "DECK") {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(topBtnInk.copy(alpha = 0.32f))
                        .bouncyClick { onCollapse() }
                )
            } else {
                val centerText = when (mode) {
                    "QUEUE" -> "Up Next ($queueSize)"
                    "EQ" -> "Audio Effects"
                    "INFO" -> "Track Info"
                    "VIDEO" -> "Music Video"
                    else -> ""
                }
                if (centerText.isNotBlank()) {
                    Text(
                        text = centerText,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        ),
                        color = topBtnInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(Alignment.Center),
                        softWrap = false,
                    )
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
                            fillColor = topBtnFill,
                            borderColor = topBtnBorder,
                            onClick = onOpenQueueManage,
                            modifier = Modifier.testTag("np_queue_manage_btn")
                        ) {
                            Icon(Icons.Rounded.Reorder, contentDescription = "Manage Queue", tint = topBtnInk, modifier = Modifier.size(19.dp))
                        }
                        StudioVideoToggleButton(
                            isVideoActive = false,
                            isPlaying = isPlaying,
                            onClick = onToggleVideo
                        )
                    }

                    "VIDEO" -> {
                        StudioTopActuatorButton(
                            fillColor = topBtnFill,
                            borderColor = topBtnBorder,
                            onClick = onEnterPip,
                            modifier = Modifier
                                .coachAnchor("coach_video_pip")
                                .testTag("np_video_pip_btn")
                        ) {
                            Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "Picture in Picture", tint = topBtnInk, modifier = Modifier.size(18.dp))
                        }
                        StudioTopActuatorButton(
                            fillColor = topBtnFill,
                            borderColor = topBtnBorder,
                            onClick = onOpenTrackMenu,
                            modifier = Modifier.testTag("np_quick_tools_btn")
                        ) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "Options", tint = topBtnInk, modifier = Modifier.size(19.dp))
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
                                fillColor = if (useTabletSplitDeck) tokens.palette.accent else topBtnFill,
                                borderColor = topBtnBorder,
                                onClick = onToggleSplitDeck
                            ) {
                                Icon(
                                    imageVector = if (useTabletSplitDeck) Icons.Rounded.ViewStream else Icons.Rounded.VerticalSplit,
                                    contentDescription = "Split Layout",
                                    tint = if (useTabletSplitDeck) tokens.palette.onAccent else topBtnInk,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        StudioTopActuatorButton(
                            fillColor = topBtnFill,
                            borderColor = topBtnBorder,
                            onClick = onOpenStageGrid,
                            modifier = Modifier.testTag("np_stage_layout_btn")
                        ) {
                            Icon(Icons.Rounded.GridView, contentDescription = "Now Playing Layouts", tint = topBtnInk, modifier = Modifier.size(18.dp))
                        }
                        StudioVideoToggleButton(
                            isVideoActive = videoSessionActive,
                            isPlaying = isPlaying || videoIsLivePlaying,
                            onClick = onToggleVideo
                        )
                        StudioTopActuatorButton(
                            fillColor = topBtnFill,
                            borderColor = topBtnBorder,
                            onClick = onOpenTrackMenu,
                            modifier = Modifier.testTag("np_quick_tools_btn")
                        ) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "Track Menu", tint = topBtnInk, modifier = Modifier.size(19.dp))
                        }
                    }
                }
            }
        }
        if (isFullScreenPanel) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(tokens.palette.borderColor.copy(alpha = 0.22f))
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
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(fillColor)
            .border(0.8.dp, borderColor, CircleShape)
            .bouncyClick(onClick = onClick),
        content = content
    )
}

@Composable
private fun StudioVideoToggleButton(
    isVideoActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val isDarkGlass = tokens.palette.isDark || tokens.isIosGlass
    StudioTopActuatorButton(
        fillColor = if (isVideoActive) tokens.palette.accent else if (isDarkGlass) Color.White.copy(alpha = 0.13f) else tokens.palette.surface.copy(alpha = 0.88f),
        borderColor = if (isVideoActive) Color.Transparent else if (isDarkGlass) Color.White.copy(alpha = 0.18f) else tokens.palette.borderColor.copy(alpha = 0.35f),
        onClick = onClick
    ) {
        Icon(
            imageVector = Icons.Rounded.Videocam,
            contentDescription = if (isVideoActive) "Back to Audio" else "Watch Music Video",
            tint = if (isVideoActive) tokens.palette.onAccent else if (isDarkGlass) Color.White.copy(alpha = 0.94f) else tokens.palette.ink,
            modifier = Modifier.size(18.dp)
        )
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
 * Clean, restrained stage frame that lets every artwork and hardware stage shine without
 * artificial bevel overlays or diagonal glare triangles.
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
    val m = stageMode.uppercase(Locale.US)
    val s = activeSkinName.uppercase(Locale.US)
    val isFrameless = m in setOf("PICTURE_VINYL", "CURVED_ARC", "COVER", "LP_PHOTO", "MORPH_GLOW") ||
        (m == "SKIN" && s in setOf("CASSETTE_DECK", "CD_DISCMAN", "MINIDISC", "VINYL_TURNTABLE", "EDITORIAL", "IPOD_CLASSIC"))
    if (isFrameless) {
        Box(modifier = modifier, content = content)
        return
    }
    Box(
        modifier = modifier.clip(RoundedCornerShape(18.dp)),
        content = content
    )
}

/**
 * Clean, breathable flagship Transport Console:
 * - On dark/mesh backdrops: luminous borderless transport glyphs + sculpted circular Play/Pause
 *   with tactile spring compression (no heavy black drop shadows or artificial bevel rings).
 * - On light editorial themes: crisp ink glyphs with refined accent Play/Pause centerpiece.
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
    val isDarkMesh = tokens.palette.isDark || tokens.isIosGlass
    val primaryInk = if (isDarkMesh) Color.White else stageInk
    val mutedInk = if (isDarkMesh) Color.White.copy(alpha = 0.56f) else stageMuted

    val playScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.96f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 340f),
        label = "studio_play_scale"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Shuffle
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(
                    if (isShuffleOn) {
                        if (isDarkMesh) Color.White.copy(alpha = 0.16f) else tokens.palette.accent.copy(alpha = 0.24f)
                    } else Color.Transparent
                )
                .bouncyClick(onClick = onCycleShuffle)
                .coachAnchor("coach_player_shuffle")
                .testTag("np_shuffle_btn")
        ) {
            Icon(
                Icons.Rounded.Shuffle,
                contentDescription = "Shuffle",
                tint = if (isShuffleOn) (if (isDarkMesh) tokens.palette.accent else tokens.palette.ink) else mutedInk,
                modifier = Modifier.size(21.dp)
            )
            if (isShuffleOn) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 5.dp)
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(if (isDarkMesh) tokens.palette.accent else tokens.palette.ink)
                )
            }
        }

        // Previous
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .bouncyClick(onClick = onPrev)
                .testTag("np_prev_btn")
        ) {
            Icon(
                Icons.Rounded.SkipPrevious,
                contentDescription = "Previous",
                tint = primaryInk,
                modifier = Modifier.size(36.dp)
            )
        }

        // Play / Pause centerpiece
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(72.dp)
                .graphicsLayer {
                    scaleX = playScale
                    scaleY = playScale
                }
                .clip(CircleShape)
                .background(if (isDarkMesh) Color.White else tokens.palette.accent)
                .then(
                    if (!isDarkMesh) Modifier.border(1.8.dp, tokens.palette.borderColor, CircleShape)
                    else Modifier
                )
                .bouncyClick(onClick = onTogglePlay)
                .coachAnchor("coach_player_play")
                .testTag("np_play_pause_btn")
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = if (isDarkMesh) Color(0xFF0E1016) else tokens.palette.onAccent,
                modifier = Modifier.size(36.dp)
            )
        }

        // Next
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .bouncyClick(onClick = onNext)
                .testTag("np_next_btn")
        ) {
            Icon(
                Icons.Rounded.SkipNext,
                contentDescription = "Next",
                tint = primaryInk,
                modifier = Modifier.size(36.dp)
            )
        }

        // Repeat
        val repeatActive = repeatMode != RepeatModeState.OFF
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(
                    if (repeatActive) {
                        if (isDarkMesh) Color.White.copy(alpha = 0.16f) else tokens.palette.accent.copy(alpha = 0.24f)
                    } else Color.Transparent
                )
                .bouncyClick(onClick = onCycleRepeat)
                .coachAnchor("coach_player_repeat")
                .testTag("np_repeat_btn")
        ) {
            Icon(
                if (repeatMode == RepeatModeState.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                contentDescription = "Repeat",
                tint = if (repeatActive) (if (isDarkMesh) tokens.palette.accent else tokens.palette.ink) else mutedInk,
                modifier = Modifier.size(21.dp)
            )
            if (repeatActive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 5.dp)
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(if (isDarkMesh) tokens.palette.accent else tokens.palette.ink)
                )
            }
        }
    }
}
