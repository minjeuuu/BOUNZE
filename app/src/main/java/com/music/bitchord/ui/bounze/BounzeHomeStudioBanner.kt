package com.music.bitchord.ui.bounze

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.ui.bounze.fusion.BounzeFlagshipStudiosHubDialog
import com.music.bitchord.ui.bounze.fusion.BounzeFusionStudioPage
import com.music.bitchord.ui.theme.BounzeBrutalCard
import com.music.bitchord.ui.theme.BounzeContrastGuard
import com.music.bitchord.ui.theme.LocalBounzeTokens
import com.music.bitchord.ui.theme.bounzeBrutalSurface
import kotlin.math.roundToInt
import kotlin.math.sin

private data class HomeQuickTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentBg: Color,
    val onClick: () -> Unit,
)

/**
 * BOUNZE! Neo-Editorial Brutalist Masthead + Clean 2-Column Vertical Studio Grid
 * (Zero Horizontal Scrolling) wired directly into all BOUNZE! & Fusion Studios.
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
    var expandedMoreStudios by remember { mutableStateOf(false) }
    var activeFusionPage by remember { mutableStateOf<BounzeFusionStudioPage?>(null) }

    activeFusionPage?.let { page ->
        BounzeFlagshipStudiosHubDialog(
            initialPage = page,
            listenerName = listenerName,
            onDismiss = { activeFusionPage = null },
        )
    }

    val inf = rememberInfiniteTransition(label = "homeHeroInf")
    val pulse by inf.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
        label = "mascotPulse",
    )

    val greeting = listenerName?.takeIf { it.isNotBlank() }?.let { "READY TO SPIN, ${it.uppercase()}" }
        ?: "READY TO SPIN"

    val primaryTiles = listOf(
        HomeQuickTile("3D Shelves", "Vinyl crates & library", Icons.Rounded.LibraryMusic, tokens.accent, onOpenShelves),
        HomeQuickTile("Themes & Stages", "34+ stages & fonts", Icons.Rounded.Tune, tokens.accentSecondary, onOpenStudio),
        HomeQuickTile("3D Globe & TV", "247 countries & radio", Icons.Rounded.Public, Color(0xFF7CD4FF), onOpenBroadcastGlobe),
        HomeQuickTile("Bounzeback", "Listening recap", Icons.Rounded.AutoAwesome, Color(0xFFFFD84D), onOpenReplay),
        HomeQuickTile("40 Studio Packs", "48 kHz offline audio", Icons.Rounded.Spa, Color(0xFF8CFF9B)) { activeFusionPage = BounzeFusionStudioPage.OFFLINE_PACKS },
        HomeQuickTile("24 Platforms", "Real WebView sign-in", Icons.Rounded.Sync, Color(0xFFC7B8FF)) { activeFusionPage = BounzeFusionStudioPage.PLATFORMS_24 },
    )

    val extraTiles = listOf(
        HomeQuickTile("108 Mascots", "Reactive Bounzy vault", Icons.Rounded.Pets, Color(0xFFCCFF00)) { activeFusionPage = BounzeFusionStudioPage.MASCOTS_108 },
        HomeQuickTile("Ticket & Clock", "VIP pass & bedside", Icons.Rounded.ConfirmationNumber, Color(0xFFFF9DE2)) { activeFusionPage = BounzeFusionStudioPage.TICKET_AND_BEDSIDE },
        HomeQuickTile("AutoEQ & Langs", "60+ EQ & 1,406 langs", Icons.Rounded.Headphones, Color(0xFF7CD4FF)) { activeFusionPage = BounzeFusionStudioPage.AUTOEQ_AND_LANGS },
        HomeQuickTile("BOUNZE! Arcade", "15 rhythm games", Icons.Rounded.SportsEsports, Color(0xFFFFB58A), onOpenArcade),
        HomeQuickTile("Auto-Mashup", "Dual-stem harmonic mix", Icons.Rounded.BlurOn, Color(0xFFFF6B6B), onOpenMashup),
        HomeQuickTile("Open Aux", "Live sync rooms", Icons.Rounded.Groups, Color(0xFFC7B8FF), onOpenAux),
        HomeQuickTile("Ricochet P2P", "Offline track transfer", Icons.Rounded.Wifi, Color(0xFF8CFF9B), onOpenRicochet),
        HomeQuickTile("Audio & EQ Lab", "Parametric EQ & DAC", Icons.Rounded.Equalizer, Color(0xFF38BDF8), onOpenEqualizer),
        HomeQuickTile("Widgets Studio", "Home screen decks", Icons.Rounded.Widgets, Color(0xFFFFD84D), onOpenWidgets),
        HomeQuickTile("Sound Lab", "BPM, Zen & Vault", Icons.Rounded.Tune, Color(0xFF5EEAD4), onOpenSoundLab),
        HomeQuickTile("Power Toolbox", "AES-256 & .bounze", Icons.Rounded.Terminal, Color(0xFF8CFF9B)) { activeFusionPage = BounzeFusionStudioPage.POWER_TOOLBOX },
        HomeQuickTile("Arrow Guides", "12-stop visual tour", Icons.Rounded.Explore, Color(0xFFFFD84D)) { activeFusionPage = BounzeFusionStudioPage.ARROW_GUIDES },
    )

    val visibleTiles = if (expandedMoreStudios) primaryTiles + extraTiles else primaryTiles

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .bounzeBrutalSurface(
                    background = tokens.card,
                    borderColor = tokens.border,
                    shadowOffset = 4.dp,
                    cornerRadius = 14.dp,
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(tokens.accent)
                            .border(1.8.dp, Color(0xFF111114), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = if (isPlaying) "NOW SPINNING" else "HI-RES AUDIO DECK",
                            color = tokens.onAccent,
                            fontFamily = orngTokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 9.5.sp,
                        )
                    }
                    Text(
                        text = greeting,
                        color = tokens.ink,
                        fontFamily = orngTokens.displayFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "40 offline packs, 1,406 languages, 108 mascots & 24-platform sync.",
                        color = tokens.mutedInk,
                        fontSize = 11.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(10.dp))
                BounzeMascotCanvas(
                    mood = if (isPlaying) BounzyMood.LISTENING_VIBE else BounzyMood.HAPPY_BOUNCE,
                    accentColor = tokens.accent,
                    secondaryColor = tokens.accentSecondary,
                    forceLightRim = tokens.isDark,
                    beatPulse = if (isPlaying) (sin(pulse) * 0.5f + 0.5f) else 0.15f,
                    modifier = Modifier.size(64.dp),
                )
            }

            SeamlessBrutalMarquee(
                text = "BOUNZE! HI-RES AUDIO  /  40 OFFLINE 48KHZ PACKS  /  108 MASCOTS  /  1,406 LANGUAGES  /  247-COUNTRY 3D GLOBE  /  OPEN AUX & RICOCHET  /  ",
                background = tokens.accent,
                ink = tokens.onAccent,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(25.dp)
                    .border(1.8.dp, Color(0xFF111114)),
            )
        }

        // Clean 2-Column Vertical Studio Grid (ZERO Left-Right Horizontal Scrolling!)
        visibleTiles.chunked(2).forEach { pair ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(9.dp),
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
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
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

        BounzeBrutalCard(
            onClick = { expandedMoreStudios = !expandedMoreStudios },
            background = tokens.cardElevated,
            borderColor = tokens.border,
            shadowOffset = 2.dp,
            cornerRadius = 10.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
            ) {
                Text(
                    text = if (expandedMoreStudios) "SHOW COMPACT STUDIOS" else "ALL 18 BOUNZE! STUDIOS (MASCOTS, TICKET, AUTOEQ, ARCADE & MORE)",
                    color = tokens.ink,
                    fontFamily = orngTokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 9.5.sp,
                )
            }
        }
    }
}

@Composable
private fun SeamlessBrutalMarquee(
    text: String,
    background: Color,
    ink: Color,
    modifier: Modifier = Modifier,
) {
    val orngTokens = LocalOrngTokens.current
    val inf = rememberInfiniteTransition(label = "brutalMarquee")
    val fraction by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(18_000, easing = LinearEasing), RepeatMode.Restart),
        label = "marqueeFrac",
    )

    Box(
        modifier = modifier
            .background(background)
            .clipToBounds(),
        contentAlignment = Alignment.CenterStart,
    ) {
        Layout(
            content = {
                Text(
                    text = text,
                    color = ink,
                    fontFamily = orngTokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.sp,
                    maxLines = 1,
                    softWrap = false,
                )
                Text(
                    text = text,
                    color = ink,
                    fontFamily = orngTokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.sp,
                    maxLines = 1,
                    softWrap = false,
                )
            },
        ) { measurables, constraints ->
            val loose = constraints.copy(minWidth = 0, maxWidth = Int.MAX_VALUE)
            val first = measurables[0].measure(loose)
            val second = measurables[1].measure(loose)
            val w = first.width.coerceAtLeast(1)
            val h = maxOf(first.height, constraints.minHeight)
            val offsetX = -(w * fraction).roundToInt()
            layout(constraints.maxWidth, h) {
                val y = (h - first.height) / 2
                first.placeRelative(offsetX, y)
                second.placeRelative(offsetX + w, y)
            }
        }
    }
}
