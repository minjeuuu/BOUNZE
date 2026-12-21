package com.music.bitchord.ui.bounze

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.music.bitchord.ui.bounze.fusion.BounzeFlagshipStudiosHubDialog
import com.music.bitchord.ui.bounze.fusion.BounzeFusionStudioPage
import com.music.bitchord.ui.theme.BounzeBrutalCard
import com.music.bitchord.ui.theme.BounzeContrastGuard
import com.music.bitchord.ui.theme.LocalBounzeTokens
import kotlin.math.sin

private data class HomeQuickTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentBg: Color,
    val onClick: () -> Unit,
)

/**
 * Sleek, non-intrusive BOUNZE! Studios Launcher Strip docked cleanly inside the
 * Apple Music–style Hub without crowding Top Picks or Quick Picks.
 * Tapping "All 18" opens a clean 2-column vertical BOUNZE! Studios Hub (zero horizontal scroll).
 */
@Composable
fun BounzeHomeStudioBanner(
    listenerName: String?,
    isPlaying: Boolean,
    onOpenShelves: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenBroadcastGlobe: () -> Unit,
    onOpenRicochet: () -> Unit,
    onOpenAux: () -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenArcade: () -> Unit = {},
    onOpenMashup: () -> Unit = {},
    onOpenSoundLab: () -> Unit = {},
    onOpenReplay: () -> Unit,
    onOpenEqualizer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalBounzeTokens.current
    val orngTokens = LocalOrngTokens.current
    var showAllStudiosDialog by remember { mutableStateOf(false) }
    var activeFusionPage by remember { mutableStateOf<BounzeFusionStudioPage?>(null) }

    activeFusionPage?.let { page ->
        BounzeFlagshipStudiosHubDialog(
            initialPage = page,
            listenerName = listenerName,
            onDismiss = { activeFusionPage = null },
        )
    }

    val inf = rememberInfiniteTransition(label = "homeMiniMascotInf")
    val pulse by inf.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
        label = "mascotPulse",
    )

    val allStudios = listOf(
        HomeQuickTile("3D Shelves", "Vinyl crates & library", Icons.Rounded.LibraryMusic, tokens.accent) { showAllStudiosDialog = false; onOpenShelves() },
        HomeQuickTile("Themes & Stages", "83 palettes & 34 stages", Icons.Rounded.Tune, tokens.accentSecondary) { showAllStudiosDialog = false; onOpenStudio() },
        HomeQuickTile("3D Globe & TV", "247 countries & radio", Icons.Rounded.Public, Color(0xFF7CD4FF)) { showAllStudiosDialog = false; onOpenBroadcastGlobe() },
        HomeQuickTile("Bounzeback", "Listening recap", Icons.Rounded.AutoAwesome, Color(0xFFFFD84D)) { showAllStudiosDialog = false; onOpenReplay() },
        HomeQuickTile("40 Studio Packs", "48 kHz offline audio", Icons.Rounded.Spa, Color(0xFF8CFF9B)) { showAllStudiosDialog = false; activeFusionPage = BounzeFusionStudioPage.OFFLINE_PACKS },
        HomeQuickTile("26 Platforms", "Real WebView sign-in", Icons.Rounded.Sync, Color(0xFFC7B8FF)) { showAllStudiosDialog = false; activeFusionPage = BounzeFusionStudioPage.PLATFORMS_24 },
        HomeQuickTile("108 Mascots", "Reactive Bounzy vault", Icons.Rounded.Pets, Color(0xFFCCFF00)) { showAllStudiosDialog = false; activeFusionPage = BounzeFusionStudioPage.MASCOTS_108 },
        HomeQuickTile("Ticket & Clock", "VIP pass & bedside", Icons.Rounded.ConfirmationNumber, Color(0xFFFF9DE2)) { showAllStudiosDialog = false; activeFusionPage = BounzeFusionStudioPage.TICKET_AND_BEDSIDE },
        HomeQuickTile("AutoEQ & Langs", "60+ EQ & 1,406 langs", Icons.Rounded.Headphones, Color(0xFF7CD4FF)) { showAllStudiosDialog = false; activeFusionPage = BounzeFusionStudioPage.AUTOEQ_AND_LANGS },
        HomeQuickTile("BOUNZE! Arcade", "15 rhythm games", Icons.Rounded.SportsEsports, Color(0xFFFFB58A)) { showAllStudiosDialog = false; onOpenArcade() },
        HomeQuickTile("Auto-Mashup", "Dual-stem harmonic mix", Icons.Rounded.BlurOn, Color(0xFFFF6B6B)) { showAllStudiosDialog = false; onOpenMashup() },
        HomeQuickTile("Open Aux", "Live sync rooms", Icons.Rounded.Groups, Color(0xFFC7B8FF)) { showAllStudiosDialog = false; onOpenAux() },
        HomeQuickTile("Ricochet P2P", "Offline track transfer", Icons.Rounded.Wifi, Color(0xFF8CFF9B)) { showAllStudiosDialog = false; onOpenRicochet() },
        HomeQuickTile("Audio & EQ Lab", "Parametric EQ & DAC", Icons.Rounded.Equalizer, Color(0xFF38BDF8)) { showAllStudiosDialog = false; onOpenEqualizer() },
        HomeQuickTile("Widgets Studio", "Home screen decks", Icons.Rounded.Widgets, Color(0xFFFFD84D)) { showAllStudiosDialog = false; onOpenWidgets() },
        HomeQuickTile("Sound Lab", "BPM, Zen & Vault", Icons.Rounded.Tune, Color(0xFF5EEAD4)) { showAllStudiosDialog = false; onOpenSoundLab() },
        HomeQuickTile("Power Toolbox", "AES-256 & .bounze", Icons.Rounded.Terminal, Color(0xFF8CFF9B)) { showAllStudiosDialog = false; activeFusionPage = BounzeFusionStudioPage.POWER_TOOLBOX },
        HomeQuickTile("Arrow Guides", "12-stop visual tour", Icons.Rounded.Explore, Color(0xFFFFD84D)) { showAllStudiosDialog = false; activeFusionPage = BounzeFusionStudioPage.ARROW_GUIDES },
    )

    val quickChips = listOf(
        Triple("Shelves", Icons.Rounded.LibraryMusic, onOpenShelves),
        Triple("Globe", Icons.Rounded.Public, onOpenBroadcastGlobe),
        Triple("Themes", Icons.Rounded.Tune, onOpenStudio),
        Triple("All 18", Icons.Rounded.Apps) { showAllStudiosDialog = true },
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Ultra-compact single-row BOUNZE! Studio bar with live mini Bounzy mascot
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                .clickable { showAllStudiosDialog = true }
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BounzeMascotCanvas(
                mood = if (isPlaying) BounzyMood.LISTENING_VIBE else BounzyMood.HAPPY_BOUNCE,
                accentColor = tokens.accent,
                secondaryColor = tokens.accentSecondary,
                forceLightRim = tokens.isDark,
                beatPulse = if (isPlaying) (sin(pulse) * 0.5f + 0.5f) else 0.12f,
                modifier = Modifier.size(34.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "BOUNZE! Studios",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "3D Shelves · 108 Mascots · 40 Studio Packs · Arcade · AutoEQ",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(tokens.accent)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text(
                    text = "OPEN",
                    color = tokens.onAccent,
                    fontFamily = orngTokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.sp,
                )
            }
        }

        // Clean 4-column single-row quick launcher (ZERO horizontal scrolling!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            quickChips.forEach { (label, icon, onClick) ->
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                        .clickable(onClick = onClick)
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = tokens.accent,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.size(5.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

    if (showAllStudiosDialog) {
        Dialog(
            onDismissRequest = { showAllStudiosDialog = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = tokens.canvas,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            BounzeBNoteMark(modifier = Modifier.size(34.dp), bgColor = tokens.accent)
                            Column {
                                Text(
                                    text = "BOUNZE! Studios Hub",
                                    color = tokens.ink,
                                    fontFamily = orngTokens.displayFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 18.sp,
                                )
                                Text(
                                    text = "All 18 creative, audio & broadcast studios",
                                    color = tokens.mutedInk,
                                    fontSize = 11.5.sp,
                                )
                            }
                        }
                        IconButton(onClick = { showAllStudiosDialog = false }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.ink)
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        allStudios.chunked(2).forEach { pair ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                pair.forEach { tile ->
                                    val fgOnChip = BounzeContrastGuard.ensureReadable(Color(0xFF111114), tile.accentBg)
                                    BounzeBrutalCard(
                                        onClick = tile.onClick,
                                        background = tokens.card,
                                        borderColor = tokens.border,
                                        shadowOffset = 3.dp,
                                        cornerRadius = 12.dp,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 11.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(tile.accentBg)
                                                    .border(1.8.dp, Color(0xFF111114), RoundedCornerShape(8.dp)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = tile.icon,
                                                    contentDescription = tile.title,
                                                    tint = fgOnChip,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = tile.title,
                                                    color = tokens.ink,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 12.5.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = tile.subtitle,
                                                    color = tokens.mutedInk,
                                                    fontSize = 10.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                    }
                }
            }
        }
    }
}
