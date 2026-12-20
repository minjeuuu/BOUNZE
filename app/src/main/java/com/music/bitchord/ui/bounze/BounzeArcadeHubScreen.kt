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
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Grid4x4
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VideogameAsset
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import kotlinx.coroutines.delay

private data class ArcadeGameEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val accent: Color,
    val icon: ImageVector,
)

/**
 * Full BOUNZE! Neo-Editorial Brutalist Music Arcade Hub hosting all 12 playable
 * rhythm, lyric, memory & puzzle mini-games from original BOUNZE!.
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
    var rhythmLatencyMs by remember { mutableIntStateOf(0) }
    var rhythmPlaying by remember { mutableStateOf(true) }
    var rhythmPosMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(activeGameId, rhythmPlaying) {
        if (activeGameId == "rhythm_tap" && rhythmPlaying) {
            while (true) {
                delay(16L)
                rhythmPosMs = (rhythmPosMs + 16L) % 90_000L
            }
        }
    }

    val arcadeTracks = remember {
        listOf(
            TrackEntity(id = "arc_1", title = "Neon Overdrive", artist = "BOUNZE! Studio", album = "Acid Press Vol. 1", bpm = 128, durationMs = 192_000L, artSeedColorHex = "#CCFF00"),
            TrackEntity(id = "arc_2", title = "Midnight Cassette", artist = "Analog Tape Club", album = "Chrome Bias", bpm = 112, durationMs = 204_000L, artSeedColorHex = "#FF9DE2"),
            TrackEntity(id = "arc_3", title = "Skyline Drift", artist = "Cobalt Signals", album = "Late Frequency", bpm = 124, durationMs = 186_000L, artSeedColorHex = "#7CD4FF"),
            TrackEntity(id = "arc_4", title = "Golden Vinyl Spin", artist = "Mono Groove", album = "33 RPM Sessions", bpm = 104, durationMs = 215_000L, artSeedColorHex = "#FFD84D"),
            TrackEntity(id = "arc_5", title = "Lavender Static", artist = "Pastel Circuit", album = "Lo-Fi Signal", bpm = 96, durationMs = 178_000L, artSeedColorHex = "#C7B8FF"),
            TrackEntity(id = "arc_6", title = "Emerald Bassline", artist = "Subwoofer Press", album = "Deep Cut", bpm = 132, durationMs = 198_000L, artSeedColorHex = "#8CFF9B"),
            TrackEntity(id = "arc_7", title = "Sunset Amplifier", artist = "Warm Tube Co.", album = "Direct Output", bpm = 118, durationMs = 210_000L, artSeedColorHex = "#FFB58A"),
            TrackEntity(id = "arc_8", title = "Electric Halftone", artist = "Riso Beats", album = "Ink & Groove", bpm = 126, durationMs = 188_000L, artSeedColorHex = "#FF6B6B"),
        )
    }

    val arcadeLyrics = remember {
        listOf(
            LyricsEntity(
                trackId = "arc_1",
                lrcText = "[00:05.00]Turn the dial up loud tonight\n[00:10.00]Neon rhythm glowing bright\n[00:15.00]Every single beat drops right on time\n[00:20.00]Dancing through the static neon line",
            ),
            LyricsEntity(
                trackId = "arc_2",
                lrcText = "[00:05.00]Spin the chrome cassette around\n[00:10.00]Warmest analog midnight sound\n[00:15.00]City lights are fading in the rain\n[00:20.00]Press rewind and play the groove again",
            ),
            LyricsEntity(
                trackId = "arc_3",
                lrcText = "[00:05.00]Chasing echoes across the sky\n[00:10.00]Stereo waves are flying high\n[00:15.00]Feel the bassline shaking every floor\n[00:20.00]Waiting for the chorus to explode once more",
            ),
        )
    }

    val games = remember {
        listOf(
            ArcadeGameEntry("circle_pop", "Bounze! Circle Pop", "Approach-ring beat circles with 300/100/50 timing windows", "OSU! STYLE", Color(0xFFFF76B8), Icons.Rounded.TouchApp),
            ArcadeGameEntry("melobeat_5k", "Bounze! MeloBeat 5-Key", "5-lane arcade falling notes with hold bars & 8x Fever Mode", "MELOBEAT", Color(0xFF7CD4FF), Icons.Rounded.GraphicEq),
            ArcadeGameEntry("rhythm_tap", "Bounze! Tap Highway", "4-lane neon rhythm highway with live combos & latency tuner", "RHYTHM", Color(0xFFCCFF00), Icons.Rounded.GraphicEq),
            ArcadeGameEntry("beat_catcher", "Bounze! Beat Catch", "Catch falling studio beat drops across the Neo-Brutal stage", "ACTION", Color(0xFFFF6B6B), Icons.Rounded.MusicNote),
            ArcadeGameEntry("lyric_fill", "Bounze! Lyric Drop", "Complete missing synced lyric words before the bar ends", "LYRICS", Color(0xFF7CD4FF), Icons.Rounded.Lyrics),
            ArcadeGameEntry("guess_track", "Bounze! Track Trivia", "Fast multi-round track identification challenge", "TRIVIA", Color(0xFFFFD84D), Icons.Rounded.Quiz),
            ArcadeGameEntry("album_memory", "Bounze! Crate Flip", "Match neon vinyl cover pairs with streak multipliers", "MEMORY", Color(0xFFFF9DE2), Icons.Rounded.Album),
            ArcadeGameEntry("block_blast", "Bounze! Block Drop", "8x8 Neo-Brutalist combo block puzzle", "PUZZLE", Color(0xFF8CFF9B), Icons.Rounded.Grid4x4),
            ArcadeGameEntry("pastel_tetris", "Bounze! Groove Stack", "Stack, rotate, and clear lines to the beat", "CLASSIC", Color(0xFFC7B8FF), Icons.Rounded.Extension),
            ArcadeGameEntry("brick_breaker", "Bounze! Bass Breaker", "BPM-reactive paddle & neon brick waves", "ARCADE", Color(0xFF7CD4FF), Icons.Rounded.SportsEsports),
            ArcadeGameEntry("simon_beats", "Bounze! Echo Pads", "Musical drum-pad memory sequence challenge", "MEMORY", Color(0xFFFFD84D), Icons.Rounded.MusicNote),
            ArcadeGameEntry("beat_2048", "Bounze! Vinyl 2048", "Merge neon record tiles up to 2048+", "LOGIC", Color(0xFFC7B8FF), Icons.Rounded.VideogameAsset),
            ArcadeGameEntry("synth_snake", "Bounze! Cable Snake", "Grid-paper studio cable snake with speed combos", "RETRO", Color(0xFF8CFF9B), Icons.Rounded.SportsEsports),
            ArcadeGameEntry("tempo_tapper", "Bounze! Pulse Tapper", "Lock onto exact BPM timing windows", "TIMING", Color(0xFFFFB58A), Icons.Rounded.TouchApp),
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
                "circle_pop" -> BounzeCirclePopGame(bpm = 128, onFinish = onGameFinish, onExit = { activeGameId = null })
                "melobeat_5k" -> BounzeMeloBeatGame(bpm = 132, onFinish = onGameFinish, onExit = { activeGameId = null })
                "rhythm_tap" -> RhythmTapGame(
                    track = arcadeTracks.first(),
                    positionMs = rhythmPosMs,
                    isPlaying = rhythmPlaying,
                    latencyMs = rhythmLatencyMs,
                    onLatencyChange = { rhythmLatencyMs = it },
                    onTogglePlay = { rhythmPlaying = !rhythmPlaying },
                    onSeekStart = { rhythmPosMs = 0L },
                    onFinish = onGameFinish,
                    onExit = { activeGameId = null },
                )
                "beat_catcher" -> BeatCatcherGame(bpm = 124, onFinish = onGameFinish, onExit = { activeGameId = null })
                "lyric_fill" -> LyricFillBlankGame(
                    tracks = arcadeTracks,
                    lyrics = arcadeLyrics,
                    onFinish = onGameFinish,
                    onExit = { activeGameId = null },
                )
                "guess_track" -> GuessTheTrackGame(
                    tracks = arcadeTracks,
                    onPlaySnippet = { },
                    onPauseAudio = { },
                    onFinish = onGameFinish,
                    onExit = { activeGameId = null },
                )
                "album_memory" -> AlbumMemoryMatchGame(
                    tracks = arcadeTracks,
                    onFinish = onGameFinish,
                    onExit = { activeGameId = null },
                )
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
                        text = "14 Playable BOUNZE! Games",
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
