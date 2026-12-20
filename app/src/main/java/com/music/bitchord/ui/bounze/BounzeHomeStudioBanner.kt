package com.music.bitchord.ui.bounze

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
 * Original BOUNZE! Neo-Editorial Brutalist Home Hero, Seamless Endless Marquee,
 * Animated Bounzy Companion, and 1-Tap Quick Studio Dock.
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

    val inf = rememberInfiniteTransition(label = "homeHeroInf")
    val pulse by inf.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
        label = "mascotPulse",
    )

    val greeting = listenerName?.takeIf { it.isNotBlank() }?.let { "READY TO SPIN, ${it.uppercase()}" }
        ?: "READY TO SPIN"

    val quickTiles = listOf(
        HomeQuickTile("3D Shelves", "Vinyl crates", Icons.Rounded.LibraryMusic, tokens.accent, onOpenShelves),
        HomeQuickTile("Studio", "34 stages & fonts", Icons.Rounded.Tune, tokens.accentSecondary, onOpenStudio),
        HomeQuickTile("3D Globe", "Live TV & radio", Icons.Rounded.Public, Color(0xFF7CD4FF), onOpenBroadcastGlobe),
        HomeQuickTile("Bounceback", "Listening recap", Icons.Rounded.AutoAwesome, Color(0xFFFFD84D), onOpenReplay),
        HomeQuickTile("Ricochet", "Offline P2P", Icons.Rounded.Wifi, Color(0xFF8CFF9B), onOpenRicochet),
        HomeQuickTile("Open Aux", "Listen live", Icons.Rounded.Groups, Color(0xFFC7B8FF), onOpenAux),
        HomeQuickTile("Mashup", "Auto dual-mix", Icons.Rounded.BlurOn, Color(0xFFFF6B6B), onOpenMashup),
        HomeQuickTile("Sound Lab", "BPM, Zen & Vault", Icons.Rounded.Tune, Color(0xFF5EEAD4), onOpenSoundLab),
        HomeQuickTile("Arcade", "14 BOUNZE! games", Icons.Rounded.SportsEsports, Color(0xFFFF9DE2), onOpenArcade),
        HomeQuickTile("Widgets", "42 home decks", Icons.Rounded.Widgets, Color(0xFFFFB58A), onOpenWidgets),
        HomeQuickTile("Audio Lab", "EQ & DAC", Icons.Rounded.Equalizer, Color(0xFF38BDF8), onOpenEqualizer),
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Signature BOUNZE! Neo-Editorial Brutalist Masthead Card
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
                        text = "Lossless playback, 34 stages, Tri-Line lyrics & 247-country broadcast.",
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
                    modifier = Modifier.size(66.dp),
                )
            }

            // Seamless Endless Neo-Brutalist Kinetic Marquee Strip (zero gap, zero pink diamonds!)
            SeamlessBrutalMarquee(
                text = "BOUNZE! HI-RES AUDIO  /  34 NOW PLAYING STAGES  /  TRI-LINE LYRICS  /  247-COUNTRY 3D GLOBE  /  3D RECORD SHELVES  /  RICOCHET P2P  /  OPEN AUX  /  ",
                background = tokens.accent,
                ink = tokens.onAccent,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .border(1.8.dp, Color(0xFF111114)),
            )
        }

        // Tactile Neo-Brutalist Quick Studio Dock
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            quickTiles.forEach { tile ->
                val fgOnChip = BounzeContrastGuard.ensureReadable(Color(0xFF111114), tile.accentBg)
                BounzeBrutalCard(
                    onClick = tile.onClick,
                    background = tokens.card,
                    borderColor = tokens.border,
                    shadowOffset = 3.dp,
                    cornerRadius = 11.dp,
                    modifier = Modifier.width(114.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(tile.accentBg)
                                .border(1.8.dp, Color(0xFF111114), RoundedCornerShape(7.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = tile.icon,
                                contentDescription = tile.title,
                                tint = fgOnChip,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                        Text(
                            text = tile.title,
                            color = tokens.ink,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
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
    }
}

/**
 * True zero-gap infinite marquee strip: lays out two identical copies back-to-back
 * and loops smoothly by exact measured width so there is NEVER a blank end gap.
 */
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
                repeat(2) {
                    Text(
                        text = text,
                        color = ink,
                        fontFamily = orngTokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.5.sp,
                        letterSpacing = 0.6.sp,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            },
        ) { measurables, constraints ->
            val unbounded = constraints.copy(minWidth = 0, maxWidth = Int.MAX_VALUE)
            val first = measurables[0].measure(unbounded)
            val second = measurables[1].measure(unbounded)
            val loopWidth = first.width.coerceAtLeast(1)
            val shift = (loopWidth * fraction).roundToInt() % loopWidth
            val h = first.height.coerceAtLeast(constraints.minHeight)
            val w = constraints.maxWidth
            layout(w, h) {
                val y = ((h - first.height) / 2).coerceAtLeast(0)
                first.placeRelative(-shift, y)
                second.placeRelative(loopWidth - shift, y)
            }
        }
    }
}
