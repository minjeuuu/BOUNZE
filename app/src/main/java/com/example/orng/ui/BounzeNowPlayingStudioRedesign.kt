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
    val dynPal = rememberDynamicNowPlayingPalette(track)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to dynPal.canvasTop,
                    0.55f to tokens.palette.bg,
                    1.0f to dynPal.canvasBottom
                )
            )
    )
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
                .padding(horizontal = if (isTabletPlayer) 24.dp else 16.dp, vertical = 6.dp)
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
                fillColor = tokens.palette.surface.copy(alpha = 0.88f),
                borderColor = tokens.palette.borderColor.copy(alpha = 0.65f),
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

            if (mode == "DECK") {
                // Clean Apple/BOUNZE subtle grab handle (zero stage-style name banner on top)
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .width(38.dp)
                        .height(4.5.dp)
                        .clip(CircleShape)
                        .background(stageInk.copy(alpha = 0.28f))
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
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp
                        ),
                        color = stageInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(Alignment.Center)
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
                            fillColor = tokens.palette.surface,
                            borderColor = tokens.palette.borderColor.copy(alpha = 0.65f),
                            onClick = onOpenQueueManage,
                            modifier = Modifier.testTag("np_queue_manage_btn")
                        ) {
                            Icon(Icons.Rounded.Reorder, contentDescription = "Manage Queue", tint = stageInk, modifier = Modifier.size(19.dp))
                        }
                        StudioVideoToggleButton(
                            isVideoActive = false,
                            isPlaying = isPlaying,
                            onClick = onToggleVideo
                        )
                    }

                    "VIDEO" -> {
                        StudioTopActuatorButton(
                            fillColor = tokens.palette.surface,
                            borderColor = tokens.palette.borderColor.copy(alpha = 0.65f),
                            onClick = onEnterPip,
                            modifier = Modifier
                                .coachAnchor("coach_video_pip")
                                .testTag("np_video_pip_btn")
                        ) {
                            Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "Picture in Picture", tint = stageInk, modifier = Modifier.size(18.dp))
                        }
                        StudioTopActuatorButton(
                            fillColor = tokens.palette.surface,
                            borderColor = tokens.palette.borderColor.copy(alpha = 0.65f),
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
                                fillColor = if (useTabletSplitDeck) tokens.palette.accent else tokens.palette.surface.copy(alpha = 0.88f),
                                borderColor = tokens.palette.borderColor.copy(alpha = 0.65f),
                                onClick = onToggleSplitDeck
                            ) {
                                Icon(
                                    imageVector = if (useTabletSplitDeck) Icons.Rounded.ViewStream else Icons.Rounded.VerticalSplit,
                                    contentDescription = "Split Layout",
                                    tint = if (useTabletSplitDeck) tokens.palette.onAccent else stageInk,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        StudioTopActuatorButton(
                            fillColor = tokens.palette.surface.copy(alpha = 0.88f),
                            borderColor = tokens.palette.borderColor.copy(alpha = 0.65f),
                            onClick = onOpenStageGrid,
                            modifier = Modifier.testTag("np_stage_layout_btn")
                        ) {
                            Icon(Icons.Rounded.GridView, contentDescription = "Now Playing Layouts", tint = stageInk, modifier = Modifier.size(18.dp))
                        }
                        StudioVideoToggleButton(
                            isVideoActive = videoSessionActive,
                            isPlaying = isPlaying || videoIsLivePlaying,
                            onClick = onToggleVideo
                        )
                        StudioTopActuatorButton(
                            fillColor = tokens.palette.surface.copy(alpha = 0.88f),
                            borderColor = tokens.palette.borderColor.copy(alpha = 0.65f),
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
                    .height(1.5.dp)
                    .background(tokens.palette.borderColor.copy(alpha = 0.35f))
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
            .size(38.dp)
            .clip(CircleShape)
            .background(fillColor)
            .border(1.5.dp, borderColor, CircleShape)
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
    StudioTopActuatorButton(
        fillColor = if (isVideoActive) tokens.palette.accent else tokens.palette.surface.copy(alpha = 0.88f),
        borderColor = if (isVideoActive) tokens.palette.borderColor else tokens.palette.borderColor.copy(alpha = 0.65f),
        onClick = onClick
    ) {
        Icon(
            imageVector = Icons.Rounded.Videocam,
            contentDescription = if (isVideoActive) "Back to Audio" else "Watch Music Video",
            tint = if (isVideoActive) tokens.palette.onAccent else tokens.palette.ink,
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
    val m = stageMode.uppercase(Locale.US)
    val s = activeSkinName.uppercase(Locale.US)
    val isSelfMetallic = m in setOf("PICTURE_VINYL", "CURVED_ARC", "COVER", "LP_PHOTO") ||
        (m == "SKIN" && s in setOf("CASSETTE_DECK", "CD_DISCMAN", "MINIDISC", "VINYL_TURNTABLE", "EDITORIAL"))
    if (isSelfMetallic) {
        Box(modifier = modifier, content = content)
        return
    }
    val isMetalHardware = m in setOf("RETRO_RADIO", "REEL_TO_REEL", "BOOMBOX", "DRUM_MACHINE", "VU_CONSOLE", "DUAL_DJ", "HANDHELD_DMG", "SKIN")
    val isOpticalGlass = m in setOf("CRT_TV", "CLEAR_WALKMAN", "VISUALIZER", "DOT_MATRIX_SCOPE", "RETRO_D3", "NEON_JUKEBOX")

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .drawWithContent {
                drawContent()
                val w = size.width
                val h = size.height
                val cr = 20.dp.toPx()
                if (isMetalHardware) {
                    // Subtle brushed-titanium chamfer rim + top studio specular highlight (zero intruding screws over stage UI!)
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            listOf(Color(0x58FFFFFF), Color(0x1894A3B8), Color(0x42F8FAFC), Color(0x2E0F172A), Color(0x44E2E8F0)),
                            start = Offset.Zero,
                            end = Offset(w, h)
                        ),
                        cornerRadius = CornerRadius(cr, cr),
                        style = Stroke(width = 3.2.dp.toPx())
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            0.00f to Color.White.copy(alpha = 0.11f),
                            0.10f to Color.Transparent,
                            0.90f to Color.Transparent,
                            1.00f to Color.Black.copy(alpha = 0.18f)
                        ),
                        cornerRadius = CornerRadius(cr, cr)
                    )
                } else if (isOpticalGlass) {
                    val glare = Path().apply {
                        moveTo(w * 0.03f, 0f); lineTo(w * 0.34f, 0f); lineTo(w * 0.10f, h * 0.36f); lineTo(0f, h * 0.24f); close()
                    }
                    drawPath(glare, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.12f), Color.Transparent)))
                    drawRoundRect(
                        brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.35f), Color.Transparent, Color.White.copy(alpha = 0.16f))),
                        cornerRadius = CornerRadius(cr, cr),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }
            },
        content = content
    )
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
                    .background(if (isShuffleOn) tokens.palette.accent else tokens.palette.surface.copy(alpha = 0.72f))
                    .border(
                        width = if (isShuffleOn) 2.dp else 1.4.dp,
                        color = if (isShuffleOn) tokens.palette.borderColor else tokens.palette.borderColor.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .bouncyClick(onClick = onCycleShuffle)
            ) {
                Icon(
                    Icons.Rounded.Shuffle,
                    contentDescription = "Shuffle",
                    tint = if (isShuffleOn) tokens.palette.onAccent else stageMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        MachinedTransportCircleButton(
            sizeDp = 54,
            fillBrush = Brush.verticalGradient(
                listOf(tokens.palette.surface, tokens.palette.surface2)
            ),
            borderColor = tokens.palette.borderColor,
            shadowDp = 3f,
            onClick = onPrev,
            modifier = Modifier.testTag("np_prev_btn")
        ) {
            Icon(
                Icons.Rounded.SkipPrevious,
                contentDescription = "Previous",
                tint = stageInk,
                modifier = Modifier.size(27.dp)
            )
        }

        MachinedTransportCircleButton(
            sizeDp = (74 * playScale).toInt().coerceIn(70, 76),
            fillBrush = Brush.verticalGradient(
                listOf(tokens.palette.accent, tokens.palette.accent)
            ),
            borderColor = tokens.palette.borderColor,
            shadowDp = 4f,
            showMetallicRim = true,
            onClick = onTogglePlay,
            modifier = Modifier
                .coachAnchor("coach_player_play")
                .testTag("np_play_pause_btn")
        ) {
            Icon(
                if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = tokens.palette.onAccent,
                modifier = Modifier.size(35.dp)
            )
        }

        MachinedTransportCircleButton(
            sizeDp = 54,
            fillBrush = Brush.verticalGradient(
                listOf(tokens.palette.surface, tokens.palette.surface2)
            ),
            borderColor = tokens.palette.borderColor,
            shadowDp = 3f,
            onClick = onNext,
            modifier = Modifier.testTag("np_next_btn")
        ) {
            Icon(
                Icons.Rounded.SkipNext,
                contentDescription = "Next",
                tint = stageInk,
                modifier = Modifier.size(27.dp)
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
                    .background(if (repeatActive) tokens.palette.accent else tokens.palette.surface.copy(alpha = 0.72f))
                    .border(
                        width = if (repeatActive) 2.dp else 1.4.dp,
                        color = if (repeatActive) tokens.palette.borderColor else tokens.palette.borderColor.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .bouncyClick(onClick = onCycleRepeat)
            ) {
                Icon(
                    if (repeatMode == RepeatModeState.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = "Repeat",
                    tint = if (repeatActive) tokens.palette.onAccent else stageMuted,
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
