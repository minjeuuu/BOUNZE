package com.example.orng.ui
import androidx.compose.foundation.layout.statusBarsPadding
import com.example.orng.data.NowPlayingSkin

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LinearScale
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.util.Locale
import coil.compose.AsyncImage
import com.example.ui.theme.LocalOrngTokens
import com.example.orng.data.TrackEntity
import com.example.orng.audio.AudioTelemetry
import com.example.orng.data.RepeatModeState
import com.example.orng.PlaybackUiState
import com.example.orng.data.OrngSettingsState
import com.example.orng.ui.studio.BounzeArtworkMeshBackdrop
import com.example.orng.ui.studio.BounzeHardwareStageSettings
import com.example.orng.ui.studio.BounzeTapeDeckAppearanceStudioDialog
import com.example.orng.ui.studio.BounzeVinylAppearanceStudioDialog
import com.example.orng.ui.studio.ReelFinishSwatch
import com.example.orng.ui.studio.VinylFinishSwatch
import androidx.compose.runtime.collectAsState

private data class VisualStageChoice(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String, // CORE, HARDWARE, VISUALIZERS, COLLECTIBLES
    val stageMode: String,
    val skinId: String?,
    val accent: Color,
    val previewKind: String
)

@Composable
fun BounzeVisualStageLayoutPickerDialog(
    track: TrackEntity?,
    settings: OrngSettingsState,
    navBottomInset: Dp,
    onDismiss: () -> Unit,
    onOpenSeekbars: () -> Unit,
    onSelectSkin: (String) -> Unit,
    onSetVisualizerMode: (String) -> Unit,
    onSetStageMode: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current

    val allChoices = remember {
        listOf(
            // CORE & EDITORIAL (12)
            VisualStageChoice("cover", "Full Cover", "Edge-to-Edge Art", "CORE", "COVER", null, Color(0xFFCCFF00), "COVER"),
            VisualStageChoice("morph_glow", "Morphing Glow", "Live Mesh + Morph Art", "CORE", "MORPH_GLOW", null, Color(0xFFFF9DE2), "MORPH"),
            VisualStageChoice("picture_vinyl", "Vinyl", "135% Full Picture LP", "CORE", "PICTURE_VINYL", null, Color(0xFFCCFF00), "VINYL"),
            VisualStageChoice("curved_arc", "Poster Arc", "Curved Art + Lyrics", "CORE", "CURVED_ARC", null, Color(0xFFFDE68A), "CURVED_ARC"),
            VisualStageChoice("lp_photo", "LP Photo", "Full Bleed Vinyl Sleeve", "CORE", "LP_PHOTO", null, Color(0xFFA7F3D0), "COVER"),
            VisualStageChoice("swiss_poster", "Swiss Poster", "Typographic Grid", "CORE", "SWISS_POSTER", null, Color(0xFFCCFF00), "POSTER_GRID"),
            VisualStageChoice("bauhaus_grid", "Bauhaus Grid", "Constructivist Art", "CORE", "BAUHAUS_GRID", null, Color(0xFF7CD4FF), "BAUHAUS"),
            VisualStageChoice("riso_print", "Riso Halftone", "2-Ink Zine Press", "CORE", "RISO_PRINT", null, Color(0xFFFF48B0), "RISO"),
            VisualStageChoice("zine_poster", "Zine Poster", "Risograph Spread", "CORE", "ZINE_POSTER", null, Color(0xFFFF9DE2), "POSTER_GRID"),
            VisualStageChoice("poster", "Editorial", "Gallery Zine Print", "CORE", "SKIN", NowPlayingSkin.EDITORIAL.id, Color(0xFFFDA4AF), "COVER"),
            VisualStageChoice("book", "Photobook", "Double-Page Spread", "CORE", "SKIN", NowPlayingSkin.BOOK_SPREAD.id, Color(0xFFFDE68A), "BOOK"),
            VisualStageChoice("coverflow", "Coverflow", "3D Vinyl Stack", "CORE", "SKIN", NowPlayingSkin.COVERFLOW_VINYL.id, Color(0xFF93C5FD), "COVERFLOW"),

            // RETRO HARDWARE (16)
            VisualStageChoice("cassette", "Cassette", "Oversized Metal Tape", "HARDWARE", "SKIN", NowPlayingSkin.CASSETTE_DECK.id, Color(0xFFFFB58A), "CASSETTE"),
            VisualStageChoice("cd", "CD Discman", "Titanium Optical CD", "HARDWARE", "SKIN", NowPlayingSkin.CD_DISCMAN.id, Color(0xFFC7B8FF), "CD"),
            VisualStageChoice("minidisc", "MiniDisc", "Sliding Metal Shutter", "HARDWARE", "SKIN", NowPlayingSkin.MINIDISC.id, Color(0xFF8BE5C9), "MINIDISC"),
            VisualStageChoice("vinyl", "Turntable", "Sleeve + Spinning LP", "HARDWARE", "SKIN", NowPlayingSkin.VINYL_TURNTABLE.id, Color(0xFFFF9DE2), "VINYL"),
            VisualStageChoice("ipod", "iPod Classic", "Interactive Click-Wheel", "HARDWARE", "SKIN", NowPlayingSkin.IPOD_CLASSIC.id, Color(0xFFA8F5D4), "IPOD"),
            VisualStageChoice("clear_walkman", "Walkman", "Clear Shell Mega Bass", "HARDWARE", "CLEAR_WALKMAN", null, Color(0xFF7CD4FF), "CASSETTE"),
            VisualStageChoice("reel", "Reel-to-Reel", "Dual NAB Metallic Reels", "HARDWARE", "REEL_TO_REEL", null, Color(0xFF7CD4FF), "REEL"),
            VisualStageChoice("boombox", "80s Boombox", "Twin Bass Woofers", "HARDWARE", "BOOMBOX", null, Color(0xFFFF85C8), "BOOMBOX"),
            VisualStageChoice("retro_radio", "Retro Radio", "Analog Illuminated Dial", "HARDWARE", "RETRO_RADIO", null, Color(0xFFFF9F68), "RADIO"),
            VisualStageChoice("vu_console", "VU Console", "Dual Studio Needles", "HARDWARE", "VU_CONSOLE", null, Color(0xFFFF9F68), "VU"),
            VisualStageChoice("drum", "MPC Drum Pad", "16 Live Velocity Pads", "HARDWARE", "DRUM_MACHINE", null, Color(0xFFC7B8FF), "DRUM"),
            VisualStageChoice("dual_dj", "Dual DJ Deck", "Twin Jog + Crossfader", "HARDWARE", "DUAL_DJ", null, Color(0xFFC7B8FF), "DJ"),
            VisualStageChoice("crt", "CRT Monitor", "Phosphor Aperture Tube", "HARDWARE", "CRT_TV", null, Color(0xFF4BE3B0), "CRT"),
            VisualStageChoice("handheld_dmg", "Handheld LCD", "8-Bit Dot-Matrix DMG", "HARDWARE", "HANDHELD_DMG", null, Color(0xFF9BBC0F), "DMG"),
            VisualStageChoice("neon_jukebox", "Neon Jukebox", "45 RPM Neon Arch", "HARDWARE", "NEON_JUKEBOX", null, Color(0xFFFF4D8D), "NEON"),
            VisualStageChoice("y2k", "Y2K Desktop", "Retro Studio Window", "HARDWARE", "SKIN", NowPlayingSkin.STATIONERY.id, Color(0xFFD8B4FE), "POSTER_GRID"),

            // LIVE AUDIO VISUALIZERS (3)
            VisualStageChoice("vis", "Visualizer", "28 Live Audio FX", "VISUALIZERS", "VISUALIZER", null, Color(0xFFBEF264), "VISUALIZER"),
            VisualStageChoice("retro_d3", "Retro D3", "Live 3D Spectrum", "VISUALIZERS", "RETRO_D3", null, Color(0xFFFFD84D), "RETRO_D3"),
            VisualStageChoice("dot_scope", "Dot Scope", "TE LED Oscilloscope", "VISUALIZERS", "DOT_MATRIX_SCOPE", null, Color(0xFF00E5FF), "SCOPE"),

            // ART & COLLECTIBLES (3)
            VisualStageChoice("holo_card", "Photocard", "3D Flippable Foil Card", "COLLECTIBLES", "HOLO_CARD", null, Color(0xFFFF9DE2), "PHOTOCARD"),
            VisualStageChoice("polaroid", "Polaroid", "3D Flippable Instant Film", "COLLECTIBLES", "POLAROID", null, Color(0xFFFFD84D), "POLAROID"),
            VisualStageChoice("cartoon", "Neo-Brutal Art", "48 Interactive Art Boards", "COLLECTIBLES", "CARTOON", null, Color(0xFFFFE14D), "ART")
        )
    }

    val currentChoice = remember(settings.nowPlayingStageMode, settings.activeSkinId) {
        allChoices.firstOrNull { ch ->
            if (ch.stageMode == "SKIN") {
                settings.nowPlayingStageMode == "SKIN" && settings.activeSkinId == ch.skinId
            } else {
                settings.nowPlayingStageMode == ch.stageMode
            }
        } ?: allChoices.first()
    }

    var selectedCategory by remember { mutableStateOf("ALL") }
    var pendingChoice by remember { mutableStateOf(currentChoice) }
    var showVinylStudio by remember { mutableStateOf(false) }
    var showTapeStudio by remember { mutableStateOf(false) }
    val filtered = remember(selectedCategory) {
        if (selectedCategory == "ALL") allChoices else allChoices.filter { it.category == selectedCategory }
    }
    val listState = rememberLazyListState()

    LaunchedEffect(selectedCategory) {
        val idx = filtered.indexOfFirst { it.id == pendingChoice.id }
        if (idx >= 0) {
            listState.scrollToItem(idx.coerceAtLeast(0))
        } else {
            listState.scrollToItem(0)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xB8090A0F))
                .clickable(onClick = onDismiss)
                .padding(horizontal = 12.dp, vertical = 20.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = false, onClick = {})
                    .padding(end = 4.dp, bottom = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 4.dp, y = 4.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(Color(0xFF0A0B0F))
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(tokens.palette.surface)
                        .border(2.4.dp, tokens.palette.borderColor, RoundedCornerShape(26.dp))
                        .navigationBarsPadding()
                        .padding(vertical = 18.dp)
                ) {
                    // Header
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(horizontal = 18.dp)
                    ) {
                        Text(
                            text = "Now Playing layout",
                            color = tokens.palette.ink,
                            fontFamily = tokens.displayFont,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "${allChoices.size} Now Playing styles",
                            color = tokens.palette.inkMuted,
                            fontFamily = tokens.bodyFont,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    // Visual Live-Preview Carousel of ALL 33 Stage Styles!
                    LazyRow(
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        itemsIndexed(filtered, key = { i, ch -> "${ch.id}_$i" }) { _, choice ->
                            val isSelected = pendingChoice.id == choice.id
                            StageVisualMockupCard(
                                choice = choice,
                                track = track,
                                selected = isSelected,
                                onClick = { pendingChoice = choice }
                            )
                        }
                    }

                    // Category Filter Pills (Segmented Style)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp)
                    ) {
                        listOf(
                            "ALL" to "All (${allChoices.size})",
                            "CORE" to "Core & Editorial",
                            "HARDWARE" to "Hardware (16)",
                            "VISUALIZERS" to "Visualizers",
                            "COLLECTIBLES" to "Art & Cards"
                        ).forEach { (cat, lbl) ->
                            val active = selectedCategory == cat
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (active) tokens.palette.accent else tokens.palette.surface2)
                                    .border(if (active) 1.8.dp else 1.2.dp, tokens.palette.borderColor, CircleShape)
                                    .clickable { selectedCategory = cat }
                                    .padding(horizontal = 13.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = lbl,
                                    color = if (active) tokens.palette.onAccent else tokens.palette.ink,
                                    fontFamily = tokens.displayFont,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }

                    // Bottom Action Bar: Seekbars | Cancel | Apply
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(tokens.palette.surface2)
                                .border(1.6.dp, tokens.palette.borderColor, CircleShape)
                                .clickable(onClick = onOpenSeekbars)
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Icon(Icons.Rounded.LinearScale, contentDescription = null, tint = tokens.palette.ink, modifier = Modifier.size(15.dp))
                            Text("Seekbars", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        if (pendingChoice.previewKind == "VINYL" || pendingChoice.previewKind == "REEL") {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(tokens.palette.surface2)
                                    .border(1.6.dp, tokens.palette.borderColor, CircleShape)
                                    .clickable {
                                        if (pendingChoice.previewKind == "VINYL") showVinylStudio = true else showTapeStudio = true
                                    }
                                    .padding(horizontal = 11.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = if (pendingChoice.previewKind == "VINYL") "Wax Finish" else "Reel Finish",
                                    color = tokens.palette.ink,
                                    fontFamily = tokens.displayFont,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        Spacer(Modifier.weight(1f))

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(tokens.palette.surface2)
                                .border(1.5.dp, tokens.palette.borderColor, CircleShape)
                                .clickable(onClick = onDismiss)
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Text("Cancel", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(tokens.palette.accent)
                                .border(1.8.dp, tokens.palette.borderColor, CircleShape)
                                .clickable {
                                    if (pendingChoice.stageMode == "SKIN" && pendingChoice.skinId != null) {
                                        onSelectSkin(pendingChoice.skinId!!)
                                        onSetStageMode("SKIN")
                                    } else {
                                        if (pendingChoice.stageMode == "VISUALIZER" && settings.visualizerMode == "OFF") {
                                            onSetVisualizerMode("FULL_BLEED")
                                        }
                                        onSetStageMode(pendingChoice.stageMode)
                                    }
                                    onDismiss()
                                }
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            Text("Apply", color = tokens.palette.onAccent, fontFamily = tokens.displayFont, fontSize = 13.5.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
    }

    if (showVinylStudio) {
        BounzeVinylAppearanceStudioDialog(
            artwork = track?.artUri,
            paletteColor = pendingChoice.accent,
            onDismiss = { showVinylStudio = false },
        )
    }
    if (showTapeStudio) {
        BounzeTapeDeckAppearanceStudioDialog(
            artwork = track?.artUri,
            paletteColor = pendingChoice.accent,
            onDismiss = { showTapeStudio = false },
        )
    }
}

@Composable
private fun StageVisualMockupCard(
    choice: VisualStageChoice,
    track: TrackEntity?,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val artUri = track?.artUri
    val cardBg = Color(0xFF14161E)

    Box(
        modifier = Modifier
            .width(194.dp)
            .height(332.dp)
            .padding(end = 3.dp, bottom = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 3.dp, y = 3.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(if (selected) tokens.palette.accent else tokens.shadowColor)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(22.dp))
                .background(cardBg)
                .border(
                    width = if (selected) 2.6.dp else 1.6.dp,
                    color = if (selected) tokens.palette.accent else tokens.palette.borderColor,
                    shape = RoundedCornerShape(22.dp)
                )
                .clickable(onClick = onClick)
        ) {
            // Top Visual Stage Preview (64% height)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.64f)
                    .align(Alignment.TopCenter)
            ) {
                MiniStageArtworkPreview(
                    previewKind = choice.previewKind,
                    accent = choice.accent,
                    artUri = artUri
                )
            }

            // Selected badge (top-left)
            if (selected) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(tokens.palette.accent)
                        .border(1.5.dp, tokens.palette.borderColor, CircleShape)
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = tokens.palette.onAccent, modifier = Modifier.size(15.dp))
                }
            }

            // Right Vertical Rail Mini Silhouette ONLY for ReChord Vinyl & Tape Deck layouts!
            val isRechordDeckPreview = choice.stageMode in setOf("PICTURE_VINYL", "REEL_TO_REEL") ||
                choice.skinId in setOf(NowPlayingSkin.VINYL_TURNTABLE.id, NowPlayingSkin.CASSETTE_DECK.id)
            if (isRechordDeckPreview) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 10.dp, bottom = 52.dp)
                ) {
                    listOf(
                        Icons.Rounded.MoreHoriz to Color(0xFF282D3B),
                        Icons.Rounded.FavoriteBorder to Color(0xFF282D3B),
                        Icons.Rounded.SkipPrevious to Color(0xFF282D3B),
                        Icons.Rounded.PlayArrow to Color(0xFFCCFF00),
                        Icons.Rounded.SkipNext to Color(0xFF282D3B)
                    ).forEach { (ic, bg) ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(bg)
                                .border(1.dp, Color(0xFF0A0B0F), CircleShape)
                        ) {
                            Icon(ic, contentDescription = null, tint = if (bg == Color(0xFFCCFF00)) Color(0xFF111114) else Color.White, modifier = Modifier.size(12.dp))
                        }
                    }
                }
            }

            // Bottom Stage Title + Subtitle + Authentic BOUNZE! Scrubber & Transport Silhouette
            Column(
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xEB11131A), Color(0xFF11131A))))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = choice.title,
                    color = Color.White,
                    fontFamily = tokens.displayFont,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = if (isRechordDeckPreview) 28.dp else 4.dp)
                )
                Text(
                    text = choice.subtitle,
                    color = Color(0xFF94A3B8),
                    fontFamily = tokens.monoFont,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = if (isRechordDeckPreview) 28.dp else 4.dp)
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF2B3040))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.58f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(choice.accent)
                    )
                }
                if (!isRechordDeckPreview) {
                    Spacer(Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = null, tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(14.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(choice.accent)
                                .border(1.2.dp, Color(0xFF0A0B0F), RoundedCornerShape(7.dp))
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF111114), modifier = Modifier.size(14.dp))
                        }
                        Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStageArtworkPreview(
    previewKind: String,
    accent: Color,
    artUri: String?
) {
    @Composable
    fun ArtBox(mod: Modifier) {
        Box(contentAlignment = Alignment.Center, modifier = mod.background(Color(0xFF232736))) {
            if (!artUri.isNullOrBlank()) {
                AsyncImage(model = artUri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
            }
        }
    }

    when (previewKind) {
        "COVER" -> {
            ArtBox(Modifier.fillMaxSize())
        }
        "MORPH" -> {
            Box(Modifier.fillMaxSize()) {
                BounzeArtworkMeshBackdrop(
                    artworkUrl = artUri,
                    fallbackSeedColor = accent,
                    continuous = true,
                    modifier = Modifier.fillMaxSize()
                )
                Box(Modifier.fillMaxSize().padding(18.dp), contentAlignment = Alignment.Center) {
                    ArtBox(
                        Modifier
                            .size(116.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .border(2.2.dp, Color(0xFF111114), RoundedCornerShape(22.dp))
                    )
                }
            }
        }
        "VINYL" -> {
            val vinylAppearance by BounzeHardwareStageSettings.vinylAppearance.collectAsState()
            Box(modifier = Modifier.fillMaxSize().background(Color(0xFF151822))) {
                Box(
                    modifier = Modifier
                        .size(182.dp)
                        .align(Alignment.CenterStart)
                        .offset(x = (-32).dp),
                    contentAlignment = Alignment.Center,
                ) {
                    VinylFinishSwatch(
                        appearance = vinylAppearance,
                        palette = accent,
                        artwork = artUri,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                // Articulated studio counterweight tonearm silhouette
                Canvas(Modifier.fillMaxSize()) {
                    val pivot = Offset(size.width * 0.85f, size.height * 0.14f)
                    val knee = Offset(size.width * 0.78f, size.height * 0.56f)
                    val tip = Offset(size.width * 0.65f, size.height * 0.72f)
                    drawCircle(Color(0xFF0E1016), 12f, pivot)
                    drawCircle(Color(0xFFE2E8F0), 9f, pivot)
                    drawCircle(Color(0xFF64748B), 4.5f, pivot)
                    drawLine(Color(0xFFE2E8F0), pivot, knee, strokeWidth = 4.2f, cap = StrokeCap.Round)
                    drawLine(Color(0xFFE2E8F0), knee, tip, strokeWidth = 3.8f, cap = StrokeCap.Round)
                    drawCircle(Color(0xFF11131A), 6f, tip)
                    drawCircle(Color(0xFFCCFF00), 2.5f, tip)
                }
            }
        }
        "CURVED_ARC" -> {
            val arcShape = remember {
                GenericShape { sz, _ ->
                    moveTo(0f, 0f)
                    lineTo(sz.width, 0f)
                    lineTo(sz.width, sz.height * 0.72f)
                    quadraticTo(sz.width * 0.52f, sz.height * 0.96f, 0f, sz.height * 0.86f)
                    close()
                }
            }
            Box(Modifier.fillMaxSize()) {
                BounzeArtworkMeshBackdrop(
                    artworkUrl = artUri,
                    fallbackSeedColor = accent,
                    modifier = Modifier.fillMaxSize(),
                    reducedMotion = true,
                )
                ArtBox(Modifier.fillMaxWidth().fillMaxHeight(0.84f).clip(arcShape))
                Text(
                    text = "Live hero lyrics",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = 8.dp)
                )
            }
        }
        "CASSETTE" -> {
            Box(Modifier.fillMaxSize().background(Color(0xFF161822)).padding(10.dp), contentAlignment = Alignment.Center) {
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp)
                        .rotate(-4f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF475569), Color(0xFF1E293B), Color(0xFF0F172A))))
                        .border(2.dp, Color(0xFFCBD5E1), RoundedCornerShape(12.dp))
                        .padding(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(Color(0xFFFAF6EE)).padding(4.dp)) {
                        ArtBox(Modifier.size(26.dp).clip(RoundedCornerShape(4.dp)))
                        Text("SIDE A | METAL", color = Color(0xFF111114), fontSize = 7.5.sp, fontWeight = FontWeight.Black)
                    }
                    Row(horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF0A0C12)).border(1.2.dp, Color(0xFF94A3B8), RoundedCornerShape(8.dp))) {
                        Box(Modifier.size(22.dp).clip(CircleShape).background(Color(0xFFE2E8F0)).border(3.dp, Color(0xFF3F2B1D), CircleShape))
                        Box(Modifier.size(22.dp).clip(CircleShape).background(Color(0xFFE2E8F0)).border(3.dp, Color(0xFF3F2B1D), CircleShape))
                    }
                }
            }
        }
        "CD" -> {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF283244), Color(0xFF141923)))).padding(14.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(134.dp).clip(CircleShape).border(2.2.dp, Color(0xFFE2E8F0), CircleShape)) {
                    ArtBox(Modifier.fillMaxSize())
                    Canvas(Modifier.fillMaxSize()) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        drawCircle(Brush.sweepGradient(listOf(Color(0x407CD4FF), Color(0x40FF9DE2), Color(0x40FFE66D), Color(0x407CD4FF)), center = c))
                        drawCircle(Color(0xFFE2E8F0), size.minDimension * 0.16f, c)
                        drawCircle(Color(0xFF0F172A), size.minDimension * 0.08f, c)
                    }
                }
            }
        }
        "MINIDISC" -> {
            Box(Modifier.fillMaxSize().background(Color(0xFF151924)).padding(14.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(128.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF1E293B))
                        .border(2.dp, Color(0xFF94A3B8), RoundedCornerShape(10.dp))
                ) {
                    ArtBox(Modifier.fillMaxSize().padding(10.dp).clip(RoundedCornerShape(6.dp)))
                    // Brushed metal sliding shutter on the right side
                    Box(
                        Modifier
                            .fillMaxHeight()
                            .width(34.dp)
                            .align(Alignment.CenterEnd)
                            .background(Brush.verticalGradient(listOf(Color(0xFFE2E8F0), Color(0xFF94A3B8), Color(0xFFCBD5E1))))
                            .border(1.2.dp, Color(0xFF334155))
                    )
                }
            }
        }
        "PHOTOCARD" -> {
            Box(Modifier.fillMaxSize().background(Color(0xFF14161F)).padding(14.dp), contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .width(104.dp)
                        .height(148.dp)
                        .rotate(3f)
                        .clip(RoundedCornerShape(14.dp))
                        .border(2.dp, Brush.linearGradient(listOf(accent, Color.White, accent)), RoundedCornerShape(14.dp))
                ) {
                    ArtBox(Modifier.fillMaxSize())
                    Canvas(Modifier.fillMaxSize()) {
                        drawRect(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.24f), Color.Transparent)))
                    }
                }
            }
        }
        "POLAROID" -> {
            Box(Modifier.fillMaxSize().background(Color(0xFF181A22)).padding(14.dp), contentAlignment = Alignment.Center) {
                Column(
                    modifier = Modifier
                        .width(114.dp)
                        .height(146.dp)
                        .rotate(-4f)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFFF6F2E8))
                        .border(1.6.dp, Color(0xFF111114), RoundedCornerShape(4.dp))
                        .padding(start = 7.dp, end = 7.dp, top = 7.dp, bottom = 22.dp)
                ) {
                    ArtBox(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(2.dp)))
                }
            }
        }
        "REEL" -> {
            val tapeAppearance by BounzeHardwareStageSettings.tapeDeckAppearance.collectAsState()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0xFF222733), Color(0xFF10131B))))
                    .padding(10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ReelFinishSwatch(appearance = tapeAppearance, palette = accent, modifier = Modifier.size(66.dp))
                        ReelFinishSwatch(appearance = tapeAppearance, palette = accent, modifier = Modifier.size(66.dp))
                    }
                    ArtBox(Modifier.size(54.dp).clip(RoundedCornerShape(8.dp)).border(1.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(8.dp)))
                }
            }
        }
        "BOOMBOX" -> {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF1E293B)))).padding(10.dp), contentAlignment = Alignment.Center) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().height(92.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF475569)).border(1.8.dp, Color(0xFFCBD5E1), RoundedCornerShape(10.dp)).padding(8.dp)
                ) {
                    Box(Modifier.size(48.dp).clip(CircleShape).background(Color(0xFF1E293B)).border(2.dp, Color(0xFF94A3B8), CircleShape), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(16.dp).clip(CircleShape).background(Color(0xFF64748B)))
                    }
                    ArtBox(Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)).border(1.4.dp, Color(0xFF0F172A), RoundedCornerShape(6.dp)))
                    Box(Modifier.size(48.dp).clip(CircleShape).background(Color(0xFF1E293B)).border(2.dp, Color(0xFF94A3B8), CircleShape), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(16.dp).clip(CircleShape).background(Color(0xFF64748B)))
                    }
                }
            }
        }
        "DJ" -> {
            Box(Modifier.fillMaxSize().background(Color(0xFF12151E)).padding(10.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(64.dp).clip(CircleShape).background(Color(0xFF1E2433)).border(2.dp, accent, CircleShape), contentAlignment = Alignment.Center) {
                            ArtBox(Modifier.size(30.dp).clip(CircleShape))
                        }
                        Box(Modifier.width(12.dp).height(54.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF283044)))
                        Box(Modifier.size(64.dp).clip(CircleShape).background(Color(0xFF1E2433)).border(2.dp, accent, CircleShape), contentAlignment = Alignment.Center) {
                            ArtBox(Modifier.size(30.dp).clip(CircleShape))
                        }
                    }
                    Box(Modifier.width(72.dp).height(6.dp).clip(CircleShape).background(Color(0xFF334155))) {
                        Box(Modifier.width(18.dp).height(6.dp).align(Alignment.Center).clip(CircleShape).background(accent))
                    }
                }
            }
        }
        "VU" -> {
            Box(Modifier.fillMaxSize().background(Color(0xFF181512)).padding(12.dp), contentAlignment = Alignment.Center) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        repeat(2) {
                            Box(Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFFFFE4A3)).border(1.8.dp, Color(0xFF475569), RoundedCornerShape(8.dp))) {
                                Canvas(Modifier.fillMaxSize()) {
                                    drawArc(Color(0xFF1E1B18), 205f, 130f, false, style = Stroke(2f), topLeft = Offset(size.width * 0.12f, size.height * 0.25f), size = Size(size.width * 0.76f, size.height * 1.1f))
                                    drawLine(Color(0xFFD9261C), Offset(size.width * 0.5f, size.height * 0.92f), Offset(size.width * (if (it == 0) 0.72f else 0.64f), size.height * 0.26f), strokeWidth = 2.6f, cap = StrokeCap.Round)
                                }
                            }
                        }
                    }
                    ArtBox(Modifier.size(52.dp).clip(RoundedCornerShape(8.dp)))
                }
            }
        }
        "RADIO" -> {
            Box(Modifier.fillMaxSize().background(Color(0xFF2B2118)).padding(12.dp), contentAlignment = Alignment.Center) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(Modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF1A1410)).border(1.5.dp, Color(0xFFD4A373), RoundedCornerShape(8.dp))) {
                        Canvas(Modifier.fillMaxSize()) {
                            for (i in 1..11) {
                                val x = size.width * (i / 12f)
                                drawLine(Color(0xFFFDE68A), Offset(x, size.height * 0.3f), Offset(x, size.height * 0.72f), strokeWidth = 1.6f)
                            }
                            drawLine(Color(0xFFFF4D4D), Offset(size.width * 0.62f, 4f), Offset(size.width * 0.62f, size.height - 4f), strokeWidth = 3f)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        ArtBox(Modifier.size(58.dp).clip(RoundedCornerShape(8.dp)))
                        Box(Modifier.size(46.dp).clip(CircleShape).background(Color(0xFFD4A373)).border(2.dp, Color(0xFF1A1410), CircleShape))
                    }
                }
            }
        }
        "DRUM" -> {
            Box(Modifier.fillMaxSize().background(Color(0xFF191B22)).padding(12.dp), contentAlignment = Alignment.Center) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    repeat(3) { r ->
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            repeat(4) { c ->
                                val lit = (r + c) % 3 == 0
                                Box(Modifier.size(30.dp).clip(RoundedCornerShape(5.dp)).background(if (lit) accent else Color(0xFF2D3343)).border(1.2.dp, Color(0xFF0F1117), RoundedCornerShape(5.dp)))
                            }
                        }
                    }
                }
            }
        }
        "CRT" -> {
            Box(Modifier.fillMaxSize().background(Color(0xFF1C2026)).padding(12.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.fillMaxWidth().height(126.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xFF0B1410)).border(4.dp, Color(0xFF475569), RoundedCornerShape(22.dp))) {
                    ArtBox(Modifier.fillMaxSize())
                    Canvas(Modifier.fillMaxSize()) {
                        var y = 0f
                        while (y < size.height) {
                            drawLine(Color.Black.copy(alpha = 0.25f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5f)
                            y += 5f
                        }
                    }
                }
            }
        }
        "DMG" -> {
            Box(Modifier.fillMaxSize().background(Color(0xFFD6D3C9)).padding(12.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.width(126.dp).height(86.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF475569)).padding(8.dp)) {
                        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(4.dp)).background(Color(0xFF8BAC0F)), contentAlignment = Alignment.Center) {
                            ArtBox(Modifier.size(56.dp).clip(RoundedCornerShape(3.dp)))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.width(116.dp)) {
                        Box(Modifier.size(22.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF1E293B)))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.size(16.dp).clip(CircleShape).background(Color(0xFF9F1239)))
                            Box(Modifier.size(16.dp).clip(CircleShape).background(Color(0xFF9F1239)))
                        }
                    }
                }
            }
        }
        "NEON" -> {
            Box(Modifier.fillMaxSize().background(Color(0xFF100A1C)).padding(12.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.width(124.dp).height(142.dp).clip(RoundedCornerShape(topStart = 62.dp, topEnd = 62.dp, bottomStart = 12.dp, bottomEnd = 12.dp)).background(Color(0xFF1B1230)).border(3.dp, accent, RoundedCornerShape(topStart = 62.dp, topEnd = 62.dp, bottomStart = 12.dp, bottomEnd = 12.dp)), contentAlignment = Alignment.Center) {
                    ArtBox(Modifier.size(68.dp).clip(CircleShape).border(2.dp, Color(0xFFFFD84D), CircleShape))
                }
            }
        }
        "SCOPE", "VISUALIZER", "RETRO_D3" -> {
            Box(Modifier.fillMaxSize().background(Color(0xFF0C0F17)).padding(14.dp)) {
                if (previewKind == "VISUALIZER") {
                    Canvas(Modifier.fillMaxSize()) {
                        val c = Offset(size.width * 0.5f, size.height * 0.5f)
                        for (r in 1..4) drawCircle(accent.copy(alpha = 0.25f + r * 0.14f), size.minDimension * (0.11f * r), c, style = Stroke(2.4f))
                    }
                    ArtBox(Modifier.size(56.dp).align(Alignment.Center).clip(CircleShape).border(1.8.dp, accent, CircleShape))
                } else if (previewKind == "RETRO_D3") {
                    Canvas(Modifier.fillMaxSize()) {
                        for (i in 0..9) {
                            val bh = size.height * (0.24f + ((i * 41) % 66) / 100f)
                            drawRoundRect(accent, Offset(i * (size.width / 10f) + 2f, size.height - bh), Size(size.width / 13f, bh), CornerRadius(3f, 3f))
                        }
                    }
                } else {
                    Canvas(Modifier.fillMaxSize()) {
                        val p = Path()
                        for (i in 0..32) {
                            val x = (i / 32f) * size.width
                            val y = size.height * 0.5f + kotlin.math.sin(i * 0.62f).toFloat() * size.height * 0.32f
                            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                        }
                        drawPath(p, accent, style = Stroke(3.4f, cap = StrokeCap.Round))
                    }
                }
            }
        }
        "IPOD" -> {
            Box(Modifier.fillMaxSize().background(Color(0xFF181B24)).padding(12.dp), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.width(106.dp).fillMaxHeight().clip(RoundedCornerShape(14.dp)).background(Color(0xFFE2E8F0)).border(2.dp, Color(0xFF111114), RoundedCornerShape(14.dp)).padding(8.dp)
                ) {
                    ArtBox(Modifier.fillMaxWidth().height(72.dp).clip(RoundedCornerShape(6.dp)).border(1.5.dp, Color(0xFF111114), RoundedCornerShape(6.dp)))
                    Box(Modifier.size(64.dp).clip(CircleShape).background(Color.White).border(1.8.dp, Color(0xFF94A3B8), CircleShape), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(22.dp).clip(CircleShape).background(Color(0xFFCBD5E1)))
                    }
                }
            }
        }
        "BOOK" -> {
            Box(Modifier.fillMaxSize().background(Color(0xFF1E1B18)).padding(12.dp), contentAlignment = Alignment.Center) {
                Row(Modifier.fillMaxWidth().height(116.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFFF5F0E6)).border(1.8.dp, Color(0xFF111114), RoundedCornerShape(8.dp))) {
                    ArtBox(Modifier.weight(1f).fillMaxHeight().padding(6.dp).clip(RoundedCornerShape(4.dp)))
                    Box(Modifier.width(2.dp).fillMaxHeight().background(Color(0xFFCBD5E1)))
                    Column(Modifier.weight(1f).fillMaxHeight().padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(Modifier.fillMaxWidth(0.8f).height(6.dp).background(Color(0xFF111114)))
                        Box(Modifier.fillMaxWidth(0.6f).height(4.dp).background(Color(0xFF64748B)))
                        Box(Modifier.fillMaxWidth(0.9f).height(4.dp).background(Color(0xFF94A3B8)))
                    }
                }
            }
        }
        "COVERFLOW" -> {
            Box(Modifier.fillMaxSize().background(Color(0xFF12151E)).padding(10.dp), contentAlignment = Alignment.Center) {
                Row(horizontalArrangement = Arrangement.spacedBy((-18).dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(72.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF334155)).border(1.2.dp, Color(0xFF64748B), RoundedCornerShape(8.dp)))
                    ArtBox(Modifier.size(106.dp).clip(RoundedCornerShape(10.dp)).border(2.dp, Color.White, RoundedCornerShape(10.dp)))
                    Box(Modifier.size(72.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF334155)).border(1.2.dp, Color(0xFF64748B), RoundedCornerShape(8.dp)))
                }
            }
        }
        "BAUHAUS" -> {
            Box(Modifier.fillMaxSize().background(Color(0xFFF3ECDD)).padding(12.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(Color(0xFFD93829), size.minDimension * 0.34f, Offset(size.width * 0.78f, size.height * 0.24f))
                    drawRect(Color(0xFF1E40AF), Offset(0f, size.height * 0.68f), Size(size.width * 0.45f, size.height * 0.32f))
                }
                ArtBox(Modifier.size(96.dp).align(Alignment.Center).clip(RoundedCornerShape(6.dp)).border(2.2.dp, Color(0xFF111114), RoundedCornerShape(6.dp)))
            }
        }
        "RISO" -> {
            Box(Modifier.fillMaxSize().background(Color(0xFFFAF5EA)).padding(12.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(116.dp).offset(x = 5.dp, y = 5.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF00B8D9)))
                ArtBox(Modifier.size(116.dp).clip(RoundedCornerShape(6.dp)).border(2.dp, Color(0xFFFF48B0), RoundedCornerShape(6.dp)))
            }
        }
        "ART" -> {
            Box(Modifier.fillMaxSize().background(Color(0xFFF6F1E3)).padding(12.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(Color(0xFFFFD84D), Offset(size.width * 0.08f, size.height * 0.12f), Size(size.width * 0.5f, size.height * 0.5f))
                    drawCircle(Color(0xFFFF4D8D), size.minDimension * 0.22f, Offset(size.width * 0.76f, size.height * 0.72f))
                    drawLine(Color(0xFF111114), Offset(0f, size.height * 0.85f), Offset(size.width, size.height * 0.18f), strokeWidth = 3.5f)
                }
                ArtBox(Modifier.size(84.dp).align(Alignment.Center).clip(RoundedCornerShape(8.dp)).border(2.2.dp, Color(0xFF111114), RoundedCornerShape(8.dp)))
            }
        }
        else -> {
            // Swiss / Zine Editorial Grid Poster
            Box(Modifier.fillMaxSize().background(Color(0xFFF5F1E6)).padding(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxWidth().height(10.dp).background(Color(0xFF111114)))
                    ArtBox(Modifier.size(106.dp).clip(RoundedCornerShape(4.dp)).border(2.dp, Color(0xFF111114), RoundedCornerShape(4.dp)))
                    Box(Modifier.fillMaxWidth(0.75f).height(6.dp).background(accent))
                }
            }
        }
    }
}
