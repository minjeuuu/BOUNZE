package com.example.orng.ui.studio

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.LocalOrngTokens

private val BounzeVinylWaxSwatches: List<Color> = listOf(
    Color(0xFF1B1C22), // 180g Obsidian
    Color(0xFFB91C1C), // Crimson Wax
    Color(0xFFEA580C), // Tangerine Press
    Color(0xFFD97706), // Amber Gold
    Color(0xFF65A30D), // Acid Lime
    Color(0xFF0D9488), // Studio Teal
    Color(0xFF0284C7), // Cobalt Blue
    Color(0xFF4F46E5), // Deep Indigo
    Color(0xFF9333EA), // Electric Violet
    Color(0xFFDB2777), // Neon Rose
    Color(0xFFF5E6C8), // Bone Cream
    Color(0xFFE2E8F0), // Frosted Ice
)

private val BounzeVinylAccentSwatches: List<Color> = listOf(
    Color(0xFFCCFF00), // Bounze Acid
    Color(0xFFFF48B0), // Riso Pink
    Color(0xFF7CD4FF), // Cyan Pop
    Color(0xFFFFD84D), // Sunburst Gold
    Color(0xFFFFFFFF), // Pure White
    Color(0xFF111114), // Pitch Ink
    Color(0xFFFF6B35), // Signal Orange
    Color(0xFFA78BFA), // Lilac Glow
)

private val BounzeReelCustomSwatches: List<Color> = listOf(
    Color(0xFFCBD5E1), // Brushed Silver
    Color(0xFFD97706), // Studio Gold
    Color(0xFF33668D), // Steel Blue
    Color(0xFFBE123C), // Crimson Anodized
    Color(0xFF0F766E), // Emerald Alloy
    Color(0xFF7C3AED), // Violet Anodized
    Color(0xFF374151), // Gunmetal
    Color(0xFFCCFF00), // Acid Anodized
)

/**
 * Full-screen Neo-Editorial Brutalist Vinyl Pressing Appearance Studio.
 * Shows a live spinning 16-pressing preview platter on top, plus wax color mode,
 * all 16 authentic pressings with live wax swatches, custom wax palette, and splatter accent picker.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BounzeVinylAppearanceStudioDialog(
    artwork: Any?,
    paletteColor: Color,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val tokens = LocalOrngTokens.current
    LaunchedEffect(Unit) { BounzeHardwareStageSettings.ensureLoaded(context) }
    val value by BounzeHardwareStageSettings.vinylAppearance.collectAsState()
    val reduced by BounzeHardwareStageSettings.reduceAnimation.collectAsState()

    val backdropBase = Color(0xFF12131A)
    val backdropTint = lerp(backdropBase, paletteColor, 0.30f)
    val usesWaxColor = value.finish != VinylFinish.PICTURE_DISC && value.finish != VinylFinish.GOLD_RECORD
    val usesAccentColor = value.finish != VinylFinish.PLAIN && value.finish != VinylFinish.TRANSLUCENT &&
        value.finish != VinylFinish.PICTURE_DISC && value.finish != VinylFinish.GOLD_RECORD

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xC2090A0F))
                .clickable(onClick = onDismiss)
                .padding(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.92f)
                    .clickable(enabled = false, onClick = {})
                    .padding(end = 5.dp, bottom = 5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 5.dp, y = 5.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF0A0B0F)),
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(22.dp))
                        .background(tokens.palette.surface)
                        .border(2.5.dp, tokens.palette.borderColor, RoundedCornerShape(22.dp))
                        .padding(16.dp),
                ) {
                    // Header
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "VINYL PRESSING STUDIO",
                                color = tokens.palette.ink,
                                fontFamily = tokens.displayFont,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                            )
                            Text(
                                text = "16 AUTHENTIC PRESSINGS | LIVE WAX ENGINE",
                                color = tokens.palette.inkMuted,
                                fontFamily = tokens.monoFont,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(tokens.palette.surface2)
                                .border(2.dp, tokens.palette.borderColor, CircleShape)
                                .clickable(onClick = onDismiss),
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.palette.ink, modifier = Modifier.size(18.dp))
                        }
                    }

                    // Live spinning preview platter
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(216.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Brush.verticalGradient(listOf(backdropTint, backdropBase)))
                            .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp)),
                    ) {
                        VinylArtwork(
                            artwork = artwork,
                            isPlaying = !reduced,
                            shown = { 0.34f },
                            modifier = Modifier.fillMaxSize().padding(8.dp),
                            trackKey = "vinyl-studio-preview",
                            palette = paletteColor,
                            appearance = value,
                            showArm = true,
                            landscape = true,
                            wholeDisc = true,
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFCCFF00))
                                .border(1.6.dp, Color(0xFF111114), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = value.finish.label.uppercase(),
                                color = Color(0xFF111114),
                                fontFamily = tokens.monoFont,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                            )
                        }
                    }

                    // Scrollable Studio Controls
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        // 1. Wax Color Mode
                        if (usesWaxColor) {
                            StudioSectionHeader("WAX BASE COLOR")
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                listOf(
                                    VinylColorMode.BLACK to "180g Black",
                                    VinylColorMode.ALBUM to "Album Color",
                                    VinylColorMode.CUSTOM to "Custom Wax",
                                ).forEach { (mode, label) ->
                                    val active = value.colorMode == mode
                                    StudioSegmentChip(
                                        label = label,
                                        selected = active,
                                        onClick = {
                                            BounzeHardwareStageSettings.updateVinyl(context) { it.copy(colorMode = mode) }
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }

                            if (value.colorMode == VinylColorMode.CUSTOM) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    BounzeVinylWaxSwatches.forEach { swatch ->
                                        val active = value.customColor == swatch.toArgb()
                                        StudioColorDot(
                                            color = swatch,
                                            selected = active,
                                            onClick = {
                                                BounzeHardwareStageSettings.updateVinyl(context) {
                                                    it.copy(colorMode = VinylColorMode.CUSTOM, customColor = swatch.toArgb())
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        // 2. All 16 Pressings Grid with Live Swatches
                        StudioSectionHeader("PRESSING STYLE (16)")
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            maxItemsInEachRow = 4,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            VinylFinish.values().forEach { finish ->
                                val active = value.finish == finish
                                val previewLook = remember(value, finish) { value.copy(finish = finish) }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) Color(0xFFCCFF00) else tokens.palette.surface2)
                                        .border(if (active) 2.2.dp else 1.4.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                                        .semantics { selected = active }
                                        .clickable(role = Role.RadioButton) {
                                            BounzeHardwareStageSettings.updateVinyl(context) { it.copy(finish = finish) }
                                        }
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                ) {
                                    VinylFinishSwatch(
                                        appearance = previewLook,
                                        palette = paletteColor,
                                        artwork = artwork,
                                        modifier = Modifier.size(46.dp),
                                    )
                                    Text(
                                        text = finish.label,
                                        color = if (active) Color(0xFF111114) else tokens.palette.ink,
                                        fontFamily = tokens.displayFont,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        softWrap = false,
                                    )
                                }
                            }
                        }

                        // 3. Splatter / Swirl / Pinwheel Secondary Accent
                        if (usesAccentColor) {
                            StudioSectionHeader("SECONDARY SWIRL / SPLATTER INK")
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                val autoSelected = value.secondaryColor == null
                                StudioSegmentChip(
                                    label = "Auto",
                                    selected = autoSelected,
                                    onClick = {
                                        BounzeHardwareStageSettings.updateVinyl(context) { it.copy(secondaryColor = null) }
                                    },
                                )
                                BounzeVinylAccentSwatches.forEach { swatch ->
                                    val active = value.secondaryColor == swatch.toArgb()
                                    StudioColorDot(
                                        color = swatch,
                                        selected = active,
                                        onClick = {
                                            BounzeHardwareStageSettings.updateVinyl(context) {
                                                it.copy(secondaryColor = swatch.toArgb())
                                            }
                                        },
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
            }
        }
    }
}

/**
 * Full-screen Neo-Editorial Brutalist Open-Reel Tape Deck Appearance Studio.
 * Displays live spinning dual metallic reels on top, plus 5 machined finishes,
 * reel color mode, 3 cover label styles, ferric/chrome tape stock, and full-reel framing toggle.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BounzeTapeDeckAppearanceStudioDialog(
    artwork: Any?,
    paletteColor: Color,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val tokens = LocalOrngTokens.current
    LaunchedEffect(Unit) { BounzeHardwareStageSettings.ensureLoaded(context) }
    val value by BounzeHardwareStageSettings.tapeDeckAppearance.collectAsState()
    val wholeReels by BounzeHardwareStageSettings.tapeDeckWholeReels.collectAsState()
    val reduced by BounzeHardwareStageSettings.reduceAnimation.collectAsState()

    val backdropBase = Color(0xFF12131A)
    val backdropTint = lerp(backdropBase, paletteColor, 0.30f)
    val sampleSong = remember { StudioTapeSong("tape-studio-preview", "Master Reel", "BOUNZE! Studio") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xC2090A0F))
                .clickable(onClick = onDismiss)
                .padding(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.90f)
                    .clickable(enabled = false, onClick = {})
                    .padding(end = 5.dp, bottom = 5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 5.dp, y = 5.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF0A0B0F)),
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(22.dp))
                        .background(tokens.palette.surface)
                        .border(2.5.dp, tokens.palette.borderColor, RoundedCornerShape(22.dp))
                        .padding(16.dp),
                ) {
                    // Header
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "TAPE DECK STUDIO",
                                color = tokens.palette.ink,
                                fontFamily = tokens.displayFont,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                            )
                            Text(
                                text = "MACHINED NAB REELS | MAGNETIC TAPE STOCK",
                                color = tokens.palette.inkMuted,
                                fontFamily = tokens.monoFont,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(tokens.palette.surface2)
                                .border(2.dp, tokens.palette.borderColor, CircleShape)
                                .clickable(onClick = onDismiss),
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.palette.ink, modifier = Modifier.size(18.dp))
                        }
                    }

                    // Live dual-reel spinning preview
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(216.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Brush.verticalGradient(listOf(backdropTint, backdropBase)))
                            .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp)),
                    ) {
                        TapeDeck(
                            song = sampleSong,
                            artwork = artwork,
                            trackKey = sampleSong.id,
                            palette = paletteColor,
                            spin = !reduced,
                            shown = { 0.38f },
                            seeking = { false },
                            modifier = Modifier.fillMaxSize().padding(10.dp),
                            labelPlacement = null,
                            coastOnPause = false,
                            coverAlpha = { 1f },
                            mountTopInset = 0,
                            maxDiscBottom = null,
                            landscape = true,
                            dropElevation = { 0f },
                            wholeTape = wholeReels,
                            current = false,
                            appearance = value,
                            wholeOverride = wholeReels,
                        )
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        // 1. Machined Reel Finish (5 finishes with live ReelFinishSwatch)
                        StudioSectionHeader("MACHINED REEL FINISH")
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            ReelFinish.values().forEach { fin ->
                                val active = value.finish == fin
                                val previewLook = remember(value, fin) { value.copy(finish = fin) }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) Color(0xFFCCFF00) else tokens.palette.surface2)
                                        .border(if (active) 2.2.dp else 1.4.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                                        .clickable {
                                            BounzeHardwareStageSettings.updateTapeDeck(context) { it.copy(finish = fin) }
                                        }
                                        .padding(vertical = 8.dp, horizontal = 3.dp),
                                ) {
                                    ReelFinishSwatch(
                                        appearance = previewLook,
                                        palette = paletteColor,
                                        modifier = Modifier.size(40.dp),
                                    )
                                    Text(
                                        text = fin.label,
                                        color = if (active) Color(0xFF111114) else tokens.palette.ink,
                                        fontFamily = tokens.displayFont,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        softWrap = false,
                                    )
                                }
                            }
                        }

                        // 2. Reel Color Mode
                        StudioSectionHeader("REEL ANODIZING TINT")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ReelColorMode.values().forEach { mode ->
                                StudioSegmentChip(
                                    label = mode.label,
                                    selected = value.colorMode == mode,
                                    onClick = {
                                        BounzeHardwareStageSettings.updateTapeDeck(context) { it.copy(colorMode = mode) }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        if (value.colorMode == ReelColorMode.CUSTOM) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                BounzeReelCustomSwatches.forEach { swatch ->
                                    StudioColorDot(
                                        color = swatch,
                                        selected = value.customColor == swatch.toArgb(),
                                        onClick = {
                                            BounzeHardwareStageSettings.updateTapeDeck(context) {
                                                it.copy(colorMode = ReelColorMode.CUSTOM, customColor = swatch.toArgb())
                                            }
                                        },
                                    )
                                }
                            }
                        }

                        // 3. Cover Placement + Tape Stock
                        StudioSectionHeader("COVER ART PLACEMENT")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ReelCover.values().forEach { cov ->
                                StudioSegmentChip(
                                    label = cov.label,
                                    selected = value.cover == cov,
                                    onClick = {
                                        BounzeHardwareStageSettings.updateTapeDeck(context) { it.copy(cover = cov) }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        StudioSectionHeader("MAGNETIC TAPE STOCK & FRAMING")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            TapeColor.values().forEach { stock ->
                                StudioSegmentChip(
                                    label = "${stock.label} Tape",
                                    selected = value.tape == stock,
                                    onClick = {
                                        BounzeHardwareStageSettings.updateTapeDeck(context) { it.copy(tape = stock) }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            StudioSegmentChip(
                                label = if (wholeReels) "Full Reels" else "Zoomed",
                                selected = wholeReels,
                                onClick = {
                                    BounzeHardwareStageSettings.setTapeWholeReels(context, !wholeReels)
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioSectionHeader(text: String) {
    val tokens = LocalOrngTokens.current
    Text(
        text = text,
        color = tokens.palette.inkMuted,
        fontFamily = tokens.monoFont,
        fontSize = 10.sp,
        fontWeight = FontWeight.Black,
    )
}

@Composable
private fun StudioSegmentChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Color(0xFFCCFF00) else tokens.palette.surface2)
            .border(if (selected) 2.dp else 1.4.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
    ) {
        Text(
            text = label,
            color = if (selected) Color(0xFF111114) else tokens.palette.ink,
            fontFamily = tokens.displayFont,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
        )
    }
}

@Composable
private fun StudioColorDot(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val checkTint = if ((0.299f * color.red + 0.587f * color.green + 0.114f * color.blue) > 0.58f) {
        Color(0xFF111114)
    } else {
        Color(0xFFFFFFFF)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(color)
            .border(if (selected) 2.8.dp else 1.6.dp, if (selected) Color(0xFFCCFF00) else tokens.palette.borderColor, CircleShape)
            .clickable(onClick = onClick),
    ) {
        if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = checkTint, modifier = Modifier.size(16.dp))
        }
    }
}
