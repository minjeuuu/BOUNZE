package com.music.bitchord.ui.bounze

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Grid4x4
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VideogameAsset
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.ui.theme.BounzeBrutalCard
import com.music.bitchord.ui.theme.BounzeContrastGuard
import com.music.bitchord.ui.theme.LocalBounzeTokens
import com.music.bitchord.ui.theme.bounzeBrutalSurface

private data class ArcadeGameEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val accent: Color,
    val icon: ImageVector,
)

/**
 * Full BOUNZE! Neo-Editorial Brutalist Music Arcade Hub hosting all 7 playable
 * rhythm & puzzle mini-games (Block Blast, Pastel Tetris, Beat Brick Breaker,
 * Simon Beats, Beat 2048, Synth Snake, and Tempo Tapper).
 */
@Composable
fun BounzeArcadeHubScreen(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalBounzeTokens.current
    val orngTokens = LocalOrngTokens.current

    var activeGameId by remember { mutableStateOf<String?>(null) }
    var totalCoins by remember { mutableIntStateOf(0) }
    var bestScore by remember { mutableIntStateOf(0) }
    var lastGrade by remember { mutableStateOf("READY") }

    val games = remember {
        listOf(
            ArcadeGameEntry("block_blast", "Block Blast", "8x8 Neo-Brutalist combo block puzzle", "PUZZLE", Color(0xFFCCFF00), Icons.Rounded.Grid4x4),
            ArcadeGameEntry("pastel_tetris", "Pastel Tetris", "Stack, rotate, and clear lines to the beat", "CLASSIC", Color(0xFFFF9DE2), Icons.Rounded.Extension),
            ArcadeGameEntry("brick_breaker", "Beat Brick Breaker", "BPM-reactive paddle & neon brick waves", "ARCADE", Color(0xFF7CD4FF), Icons.Rounded.SportsEsports),
            ArcadeGameEntry("simon_beats", "Simon Beats", "Musical memory pad sequence challenge", "RHYTHM", Color(0xFFFFD84D), Icons.Rounded.MusicNote),
            ArcadeGameEntry("beat_2048", "Beat 2048", "Merge neon rhythm tiles up to 2048+", "LOGIC", Color(0xFFC7B8FF), Icons.Rounded.VideogameAsset),
            ArcadeGameEntry("synth_snake", "Synth Snake", "Grid-paper arcade snake with speed combos", "RETRO", Color(0xFF8CFF9B), Icons.Rounded.SportsEsports),
            ArcadeGameEntry("tempo_tapper", "Tempo Tapper", "Lock onto exact BPM timing windows", "TIMING", Color(0xFFFFB58A), Icons.Rounded.TouchApp),
        )
    }

    val onGameFinish: (Int, Float, String, Int) -> Unit = { score, _, grade, coins ->
        totalCoins += coins
        if (score > bestScore) bestScore = score
        lastGrade = grade
    }

    if (activeGameId != null) {
        BackHandler { activeGameId = null }
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(tokens.canvas)
                .padding(contentPadding)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            when (activeGameId) {
                "block_blast" -> BlockBlastGame(onFinish = onGameFinish, onExit = { activeGameId = null })
                "pastel_tetris" -> PastelTetrisGame(onFinish = onGameFinish, onExit = { activeGameId = null })
                "brick_breaker" -> BeatBrickBreakerGame(bpm = 124, onFinish = onGameFinish, onExit = { activeGameId = null })
                "simon_beats" -> SimonBeatsGame(bpm = 120, onFinish = onGameFinish, onExit = { activeGameId = null })
                "beat_2048" -> Beat2048Game(onFinish = onGameFinish, onExit = { activeGameId = null })
                "synth_snake" -> SynthSnakeGame(onFinish = onGameFinish, onExit = { activeGameId = null })
                "tempo_tapper" -> TempoTapperGame(targetBpm = 120, onFinish = onGameFinish, onExit = { activeGameId = null })
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
            start = 16.dp,
            end = 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .bounzeBrutalSurface(
                        background = tokens.card,
                        borderColor = tokens.border,
                        shadowOffset = 4.dp,
                        cornerRadius = 14.dp,
                    )
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(tokens.accent)
                            .border(1.8.dp, Color(0xFF111114), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "BOUNZE! ARCADE",
                            color = tokens.onAccent,
                            fontFamily = orngTokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp,
                        )
                    }
                    Text(
                        text = "7 Playable Music Games",
                        color = tokens.ink,
                        fontFamily = orngTokens.displayFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 20.sp,
                    )
                    Text(
                        text = "Best Score: $bestScore  |  Coins: $totalCoins  |  Grade: $lastGrade",
                        color = tokens.mutedInk,
                        fontFamily = orngTokens.monoFont,
                        fontSize = 11.sp,
                    )
                }
                BounzeMascotCanvas(
                    mood = BounzyMood.EXCITED_JUMP,
                    accentColor = tokens.accent,
                    secondaryColor = tokens.accentSecondary,
                    forceLightRim = tokens.isDark,
                    modifier = Modifier.size(66.dp),
                )
            }
        }

        itemsIndexed(games, key = { _, g -> g.id }) { _, game ->
            val iconFg = BounzeContrastGuard.ensureReadable(Color(0xFF111114), game.accent)
            BounzeBrutalCard(
                onClick = { activeGameId = game.id },
                background = tokens.card,
                borderColor = game.accent,
                shadowOffset = 4.dp,
                cornerRadius = 14.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(game.accent)
                            .border(2.dp, Color(0xFF111114), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(game.icon, contentDescription = game.title, tint = iconFg, modifier = Modifier.size(24.dp))
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = game.badge,
                            color = game.accent,
                            fontFamily = orngTokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 9.5.sp,
                        )
                        Text(
                            text = game.title,
                            color = tokens.ink,
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp,
                        )
                        Text(
                            text = game.subtitle,
                            color = tokens.mutedInk,
                            fontSize = 11.5.sp,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(game.accent)
                            .border(1.8.dp, Color(0xFF111114), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = iconFg, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}
