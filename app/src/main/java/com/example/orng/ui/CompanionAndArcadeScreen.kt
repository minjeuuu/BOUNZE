package com.example.orng.ui

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CatchingPokemon
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Grid4x4
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.audio.AudioTelemetry
import com.example.orng.companion.CompanionUiSnapshot
import com.example.orng.data.ArcadeScoreEntity
import com.example.orng.data.CoinLedgerEntity
import com.example.orng.data.CompanionEntity
import com.example.orng.data.LyricsEntity
import com.example.orng.data.TrackEntity
import com.example.ui.theme.LocalOrngTokens
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

private data class CartridgeMeta(
    val id: String,
    val title: String,
    val desc: String,
    val icon: ImageVector,
    val tag: String,
    val accent: Color,
    val scoreMatchKey: String,
    val needsVerticalScroll: Boolean = false
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CompanionAndArcadeScreen(
    companion: CompanionEntity,
    coinLedger: List<CoinLedgerEntity>,
    arcadeScores: List<ArcadeScoreEntity>,
    tracks: List<TrackEntity>,
    lyrics: List<LyricsEntity>,
    currentTrack: TrackEntity?,
    positionMs: Long,
    isPlaying: Boolean,
    telemetry: AudioTelemetry,
    latencyMs: Int,
    reducedMotion: Boolean,
    onSelectBuddy: (String) -> Unit,
    onSetPlacement: (String) -> Unit,
    onToggleChatter: () -> Unit,
    onPetCompanion: () -> Unit,
    onBuyOrEquipWardrobe: (String, Int, String) -> Unit,
    onLatencyChange: (Int) -> Unit,
    onTogglePlay: () -> Unit,
    onSeekStart: () -> Unit,
    onPlaySnippetTrack: (TrackEntity) -> Unit,
    onPauseAudio: () -> Unit,
    onRecordArcadeScore: (String, String?, Int, Float, String, Int) -> Unit,
    companionSnapshot: CompanionUiSnapshot = CompanionUiSnapshot(),
    dailyQuestClaimedToday: Boolean = false,
    onClaimDailyQuest: () -> Unit = {},
    initialSection: String = "ARCADE"
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var section by remember { mutableStateOf(if (initialSection == "SCORES") "SCORES" else "ARCADE") }
    var selectedCategory by remember { mutableStateOf("ALL") }
    var selectedScoreFilter by remember { mutableStateOf("ALL") }
    var activeGame by remember { mutableStateOf<String?>(null) }

    val games = remember {
        listOf(
            CartridgeMeta("circle_pop", "BOUNZE! CIRCLE POP", "osu! beat circles", Icons.Rounded.TouchApp, "RHYTHM", Color(0xFFFF76B8), "Circle", needsVerticalScroll = false),
            CartridgeMeta("melobeat_5k", "BOUNZE! MELOBEAT", "5-lane Fever drops", Icons.Rounded.GraphicEq, "RHYTHM", Color(0xFF7CD4FF), "MeloBeat", needsVerticalScroll = false),
            CartridgeMeta("block_blast", "BOUNZE! BLOCK DROP", "8x8 block puzzle", Icons.Rounded.Apps, "PUZZLE", Color(0xFFCCFF00), "Block Drop", needsVerticalScroll = false),
            CartridgeMeta("brick_breaker", "BOUNZE! BASS BREAK", "Fireball brick smash", Icons.Rounded.LocalFireDepartment, "ACTION", Color(0xFFFF9DE2), "Breaker", needsVerticalScroll = false),
            CartridgeMeta("rhythm_tap", "BOUNZE! TAP DECK", "Beat chords & holds", Icons.Rounded.MusicNote, "RHYTHM", Color(0xFF7CD4FF), "Tap Deck", needsVerticalScroll = false),
            CartridgeMeta("beat_2048", "BOUNZE! VINYL 2048", "Swipe tile merge", Icons.Rounded.Numbers, "PUZZLE", Color(0xFFFFD84D), "2048", needsVerticalScroll = false),
            CartridgeMeta("pastel_tetris", "BOUNZE! GROOVE STACK", "10x18 block stack", Icons.Rounded.Extension, "RETRO", Color(0xFFC7B8FF), "Stack", needsVerticalScroll = false),
            CartridgeMeta("beat_catcher", "BOUNZE! BEAT CATCH", "Drop catch arena", Icons.Rounded.CatchingPokemon, "ACTION", Color(0xFF8CFF9B), "Catch", needsVerticalScroll = false),
            CartridgeMeta("simon_beats", "BOUNZE! ECHO PADS", "4-pad BPM memory", Icons.Rounded.Memory, "RHYTHM", Color(0xFFFFB58A), "Echo", needsVerticalScroll = false),
            CartridgeMeta("synth_snake", "BOUNZE! CABLE SNAKE", "60FPS neon glide", Icons.Rounded.Timeline, "RETRO", Color(0xFF7AE7DF), "Snake", needsVerticalScroll = false),
            CartridgeMeta("guess_track", "BOUNZE! TRACK QUIZ", "Mystery vinyl quiz", Icons.Rounded.Quiz, "QUIZ", Color(0xFFFF85B3), "Quiz", needsVerticalScroll = true),
            CartridgeMeta("lyric_blank", "BOUNZE! LYRIC DROP", "Fill the lyric line", Icons.Rounded.EditNote, "QUIZ", Color(0xFFA7C7FF), "Lyric", needsVerticalScroll = true),
            CartridgeMeta("open_trivia", "BOUNZE! MUSIC TRIVIA", "Live music trivia", Icons.Rounded.Quiz, "QUIZ", Color(0xFF7CD4FF), "Trivia", needsVerticalScroll = true),
            CartridgeMeta("memory_match", "BOUNZE! CRATE FLIP", "Flip album pairs", Icons.Rounded.Style, "PUZZLE", Color(0xFFFFE14D), "Flip", needsVerticalScroll = true),
            CartridgeMeta("tempo_tapper", "BOUNZE! PULSE TAP", "BPM tap reflex lab", Icons.Rounded.Speed, "RHYTHM", Color(0xFFD2F56F), "Pulse", needsVerticalScroll = false)
        )
    }

    val categoryTags = remember { listOf("ALL", "PUZZLE", "RHYTHM", "ACTION", "RETRO", "QUIZ") }

    val visibleGames = remember(games, selectedCategory) {
        if (selectedCategory == "ALL") games else games.filter { it.tag == selectedCategory }
    }

    val topOverallScore = remember(arcadeScores) { arcadeScores.maxOfOrNull { it.score } ?: 0 }
    val sRankCount = remember(arcadeScores) { arcadeScores.count { it.grade.startsWith("S", ignoreCase = true) } }
    val avgAccuracyPct = remember(arcadeScores) {
        if (arcadeScores.isEmpty()) 0 else (arcadeScores.map { it.accuracy }.average() * 100.0).roundToInt()
    }

    val scoreGameNames = remember(arcadeScores) {
        listOf("ALL") + arcadeScores.map { it.gameId }.distinct()
    }
    val filteredScores = remember(arcadeScores, selectedScoreFilter) {
        if (selectedScoreFilter == "ALL") arcadeScores
        else arcadeScores.filter { it.gameId == selectedScoreFilter }
    }

    val waveInf = rememberInfiniteTransition(label = "arcade_hub_eq")
    val eqPhase by waveInf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "arcade_hub_eq_phase"
    )

    val liveAudioLevel = ((telemetry.leftVu + telemetry.rightVu) * 0.5f).coerceIn(0f, 1f)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 680.dp
        val gridCols = if (isTablet) 3 else 2
        val horizPad = if (isTablet) 22.dp else 14.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .brutalElasticOverscroll(),
            // Crisp 12dp top pad (ExploreStudioHub top bar already clears the status bar!)
            contentPadding = PaddingValues(start = horizPad, end = horizPad, top = 12.dp, bottom = 168.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "MUSIC ARCADE",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            ),
                            color = tokens.palette.ink,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "15 BOUNZE! cartridges synced to your music",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                            color = tokens.palette.inkMuted,
                            softWrap = true
                        )
                    }
                    BrutalMechanicalButton(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            activeGame = games.random().id
                        },
                        containerColor = Color(0xFFFFD84D),
                        shadowOffset = 3.dp,
                        cornerRadius = 10.dp,
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.Casino, contentDescription = "Random Game", tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                            Text(
                                text = "RANDOM",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color(0xFF111111),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            item {
                val activeBpm = currentTrack?.bpm ?: 116
                Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 4.dp, y = 4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF111111))
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF14151E))
                            .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                activeGame = "rhythm_tap"
                            }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(Color(0xFFCCFF00))
                                .border(2.dp, Color(0xFF111111), RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(26.dp)) {
                                val barW = size.width / 5.5f
                                for (i in 0 until 4) {
                                    val energy = if (isPlaying) {
                                        (0.28f + 0.72f * abs(sin(eqPhase + i * 0.9f)) * (0.45f + liveAudioLevel * 0.55f)).coerceIn(0.2f, 1f)
                                    } else {
                                        (0.28f + 0.45f * abs(sin(eqPhase * 0.5f + i * 0.8f))).coerceIn(0.2f, 0.8f)
                                    }
                                    val bh = size.height * energy
                                    drawRoundRect(
                                        color = Color(0xFF111111),
                                        topLeft = Offset(i * (barW * 1.4f), size.height - bh),
                                        size = Size(barW, bh),
                                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (isPlaying) Color(0xFFCCFF00) else Color(0xFFFFD84D))
                                )
                                Text(
                                    text = if (isPlaying) "BPM SYNCED | $activeBpm BPM" else "READY TO JAM | $activeBpm BPM",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 9.sp
                                    ),
                                    color = Color(0xFFCCFF00),
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = currentTrack?.title ?: "Tap to launch Rhythm Tap",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color.White,
                                softWrap = true
                            )
                            Text(
                                text = "${tracks.size} library tracks | ${lyrics.size} synced lyric sheets",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.5.sp),
                                color = Color(0xFFB4B9C9),
                                softWrap = true
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFCCFF00))
                                .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(15.dp))
                                Text(
                                    text = "JAM",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = Color(0xFF111111),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            item {
                NeoBrutalTickerBar(
                    items = listOf(
                        "12 PURE-TOUCH CARTRIDGES",
                        "${arcadeScores.size} RUNS LOGGED",
                        "TOP SCORE: $topOverallScore",
                        "S-RANKS: $sRankCount",
                        "60/120 FPS PHYSICS"
                    )
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeoBrutalOptionPill(
                        label = "ALL 13 GAMES",
                        selected = section == "ARCADE",
                        selectedColor = Color(0xFFCCFF00),
                        onClick = { section = "ARCADE" },
                        modifier = Modifier.weight(1f)
                    )
                    NeoBrutalOptionPill(
                        label = "HIGH SCORES (${arcadeScores.size})",
                        selected = section == "SCORES",
                        selectedColor = Color(0xFFFFD84D),
                        onClick = { section = "SCORES" },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (section == "ARCADE") {
                item {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categoryTags.forEach { tag ->
                            val isSel = selectedCategory == tag
                            val count = if (tag == "ALL") games.size else games.count { it.tag == tag }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (isSel) Color(0xFF111111) else tokens.palette.surface)
                                    .border(2.dp, tokens.palette.ink, RoundedCornerShape(9.dp))
                                    .bouncyClick {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        selectedCategory = tag
                                    }
                                    .padding(horizontal = 11.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "$tag ($count)",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 9.5.sp
                                    ),
                                    color = if (isSel) Color(0xFFCCFF00) else tokens.palette.ink,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                val rows = visibleGames.chunked(gridCols)
                items(rows.size) { rowIdx ->
                    val rowGames = rows[rowIdx]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowGames.forEach { game ->
                            val matchingScores = arcadeScores.filter {
                                it.gameId.contains(game.scoreMatchKey, ignoreCase = true)
                            }
                            val best = matchingScores.maxOfOrNull { it.score }
                            val bestGrade = matchingScores.maxByOrNull { it.score }?.grade

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 4.dp, bottom = 4.dp)
                                    .bouncyClick {
                                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                        activeGame = game.id
                                    }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .offset(x = 4.dp, y = 4.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(tokens.shadowColor)
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(tokens.palette.surface)
                                        .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(16.dp))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(game.accent)
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color(0xFF111111)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(game.icon, contentDescription = null, tint = game.accent, modifier = Modifier.size(18.dp))
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                            if (bestGrade != null) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(Color.White)
                                                        .border(1.4.dp, Color(0xFF111111), RoundedCornerShape(6.dp))
                                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = bestGrade,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFamily = tokens.monoFont,
                                                            fontWeight = FontWeight.Black,
                                                            fontSize = 8.5.sp
                                                        ),
                                                        color = Color(0xFF111111),
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color(0xFF111111))
                                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                                            ) {
                                                Text(
                                                    text = game.tag,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = tokens.monoFont,
                                                        fontWeight = FontWeight.Black,
                                                        fontSize = 8.5.sp
                                                    ),
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                    Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(tokens.palette.ink))

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = game.title,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = tokens.displayFont,
                                                fontWeight = FontWeight.Black,
                                                lineHeight = 17.sp
                                            ),
                                            color = tokens.palette.ink,
                                            maxLines = 2,
                                            softWrap = true,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = game.desc,
                                            style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp),
                                            color = tokens.palette.inkMuted,
                                            maxLines = 3,
                                            softWrap = true,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (best != null) "BEST $best" else "READY",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 9.5.sp
                                                ),
                                                color = tokens.palette.ink,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(game.accent)
                                                    .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = "PLAY",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = tokens.monoFont,
                                                        fontWeight = FontWeight.Black,
                                                        fontSize = 9.sp
                                                    ),
                                                    color = Color(0xFF111111),
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        repeat(gridCols - rowGames.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            } else {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ArcadeSummaryStatCard(
                            label = "TOP SCORE",
                            value = topOverallScore.toString(),
                            accent = Color(0xFFCCFF00),
                            modifier = Modifier.weight(1f)
                        )
                        ArcadeSummaryStatCard(
                            label = "S-RANKS",
                            value = sRankCount.toString(),
                            accent = Color(0xFFFFD84D),
                            modifier = Modifier.weight(1f)
                        )
                        ArcadeSummaryStatCard(
                            label = "AVG ACC",
                            value = "$avgAccuracyPct%",
                            accent = Color(0xFF7CD4FF),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (scoreGameNames.size > 2) {
                    item {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            scoreGameNames.forEach { gName ->
                                val active = selectedScoreFilter == gName
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (active) Color(0xFF111111) else tokens.palette.surface)
                                        .border(1.8.dp, tokens.palette.ink, RoundedCornerShape(9.dp))
                                        .clickable { selectedScoreFilter = gName }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = gName.uppercase(Locale.US),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 9.sp
                                        ),
                                        color = if (active) Color(0xFFFFD84D) else tokens.palette.ink,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                if (filteredScores.isEmpty()) {
                    item {
                        OrngCard(containerColor = tokens.palette.surface) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = Color(0xFFFFD84D), modifier = Modifier.size(32.dp))
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        "NO HIGH SCORES YET",
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                        color = tokens.palette.ink
                                    )
                                    Text(
                                        "Play any of the 12 games to record your personal bests and S-ranks here.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.palette.inkMuted
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items((filteredScores.take(50)).distinctBy { it.id }, key = { it.id }) { sc ->
                        val gradeColor = when {
                            sc.grade.startsWith("S", ignoreCase = true) -> Color(0xFFCCFF00)
                            sc.grade.startsWith("A", ignoreCase = true) -> Color(0xFF7CD4FF)
                            sc.grade.startsWith("B", ignoreCase = true) -> Color(0xFFFFD84D)
                            else -> Color(0xFFFF9DE2)
                        }
                        OrngCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sc.gameId,
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                        color = tokens.palette.ink,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Accuracy ${(sc.accuracy * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                        color = tokens.palette.inkMuted,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OrngPillBadge(text = "GRADE ${sc.grade}", useMono = true, bgColor = gradeColor, contentColor = Color(0xFF111111))
                                    Text(
                                        text = "${sc.score}",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = tokens.palette.accent,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(10.dp)) }
        }
    }

    // true EDGE-TO-EDGE zero-CROP full-BLEED ARCADE CABINET (ALL 12 GAMES)
    activeGame?.let { runningGameId ->
        val meta = games.firstOrNull { it.id == runningGameId }
        val useScrollContainer = meta?.needsVerticalScroll ?: true

        BounzeFullBleedDialog(
            onDismissRequest = {
                onPauseAudio()
                activeGame = null
            },
            lightStatusBarIcons = true
        ) {
            BackHandler(enabled = true) {
                onPauseAudio()
                activeGame = null
            }
            OrngBackdrop(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    BrutalModalTopHeader(
                        title = meta?.title ?: "ARCADE DECK",
                        subtitle = if (runningGameId == "guess_track") "SPOILER-FREE MYSTERY MODE" else (meta?.desc ?: "").uppercase(Locale.US),
                        headerBg = meta?.accent ?: Color(0xFFCCFF00),
                        onClose = {
                            onPauseAudio()
                            activeGame = null
                        },
                        trailingAction = if (runningGameId != "guess_track" && currentTrack != null) {
                            {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0x26111111))
                                        .border(1.5.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 7.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "${currentTrack.bpm} BPM",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 9.sp
                                        ),
                                        color = Color(0xFF111111),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        } else null
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        val contentModifier = if (useScrollContainer) {
                            Modifier
                                .fillMaxSize()
                                .widthIn(max = 680.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .padding(bottom = navBottomInset + 18.dp)
                        } else {
                            Modifier
                                .fillMaxSize()
                                .widthIn(max = 680.dp)
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .padding(bottom = navBottomInset + 8.dp)
                        }

                        AnimatedContent(
                            targetState = runningGameId,
                            transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
                            label = "active_arcade_cartridge"
                        ) { activeId ->
                            Column(
                                modifier = contentModifier,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                when (activeId) {
                                    "circle_pop" -> com.example.orng.ui.studio.BounzeRedesignedCirclePopGame(
                                        currentTrack = currentTrack,
                                        isPlaying = isPlaying,
                                        telemetry = telemetry,
                                        latencyMs = latencyMs,
                                        onTogglePlay = onTogglePlay,
                                        onRecordScore = { _, s, acc, _ ->
                                            val grade = when { acc >= 95 -> "S"; acc >= 85 -> "A"; acc >= 70 -> "B"; else -> "C" }
                                            onRecordArcadeScore("BOUNZE! Circle Pop", currentTrack?.id, s, acc.toFloat(), grade, 0)
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    "melobeat_5k" -> com.example.orng.ui.studio.BounzeRedesignedMeloBeatGame(
                                        currentTrack = currentTrack,
                                        isPlaying = isPlaying,
                                        telemetry = telemetry,
                                        latencyMs = latencyMs,
                                        onTogglePlay = onTogglePlay,
                                        onRecordScore = { _, s, acc, _ ->
                                            val grade = when { acc >= 95 -> "S"; acc >= 85 -> "A"; acc >= 70 -> "B"; else -> "C" }
                                            onRecordArcadeScore("BOUNZE! MeloBeat", currentTrack?.id, s, acc.toFloat(), grade, 0)
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    "rhythm_tap" -> RhythmTapGame(
                                        track = currentTrack,
                                        positionMs = positionMs,
                                        isPlaying = isPlaying,
                                        latencyMs = latencyMs,
                                        onLatencyChange = onLatencyChange,
                                        onTogglePlay = onTogglePlay,
                                        onSeekStart = onSeekStart,
                                        onFinish = { s, acc, g, _ -> onRecordArcadeScore("BOUNZE! Tap Deck", currentTrack?.id, s, acc, g, 0) },
                                        onExit = { activeGame = null }
                                    )
                                    "guess_track" -> GuessTheTrackGame(
                                        tracks = tracks,
                                        onPlaySnippet = onPlaySnippetTrack,
                                        onPauseAudio = onPauseAudio,
                                        onFinish = { s, acc, g, _ -> onRecordArcadeScore("BOUNZE! Track Quiz", null, s, acc, g, 0) },
                                        onExit = { activeGame = null }
                                    )
                                    "lyric_blank" -> com.example.orng.ui.studio.BounzeRedesignedLyricFillGame(
                                        tracks = tracks,
                                        lyrics = lyrics,
                                        onRecordScore = { _, s, acc, _ ->
                                            val grade = when { acc >= 95 -> "S"; acc >= 85 -> "A"; acc >= 70 -> "B"; else -> "C" }
                                            onRecordArcadeScore("BOUNZE! Lyric Drop", null, s, acc.toFloat(), grade, 0)
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    "open_trivia" -> OpenTdbMusicTriviaGame(
                                        onFinish = { s, acc, g -> onRecordArcadeScore("BOUNZE! Music Trivia", null, s, acc, g, 0) },
                                        onExit = { activeGame = null }
                                    )
                                    "beat_catcher" -> BeatCatcherGame(
                                        bpm = currentTrack?.bpm ?: 92,
                                        onFinish = { s, acc, g, _ -> onRecordArcadeScore("BOUNZE! Beat Catch", currentTrack?.id, s, acc, g, 0) },
                                        onExit = { activeGame = null }
                                    )
                                    "memory_match" -> com.example.orng.ui.studio.BounzeRedesignedCoverFlipGame(
                                        tracks = tracks,
                                        onRecordScore = { _, s, acc, _ ->
                                            val grade = when { acc >= 95 -> "S"; acc >= 85 -> "A"; acc >= 70 -> "B"; else -> "C" }
                                            onRecordArcadeScore("BOUNZE! Crate Flip", null, s, acc.toFloat(), grade, 0)
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    "block_blast" -> BlockBlastGame(
                                        onFinish = { s, acc, g, _ -> onRecordArcadeScore("BOUNZE! Block Drop", null, s, acc, g, 0) },
                                        onExit = { activeGame = null }
                                    )
                                    "pastel_tetris" -> PastelTetrisGame(
                                        onFinish = { s, acc, g, _ -> onRecordArcadeScore("BOUNZE! Groove Stack", null, s, acc, g, 0) },
                                        onExit = { activeGame = null }
                                    )
                                    "brick_breaker" -> BeatBrickBreakerGame(
                                        bpm = currentTrack?.bpm ?: 104,
                                        onFinish = { s, acc, g, _ -> onRecordArcadeScore("BOUNZE! Bass Break", currentTrack?.id, s, acc, g, 0) },
                                        onExit = { activeGame = null }
                                    )
                                    "simon_beats" -> SimonBeatsGame(
                                        bpm = currentTrack?.bpm ?: 108,
                                        onFinish = { s, acc, g, _ -> onRecordArcadeScore("BOUNZE! Echo Pads", currentTrack?.id, s, acc, g, 0) },
                                        onExit = { activeGame = null }
                                    )
                                    "beat_2048" -> Beat2048Game(
                                        onFinish = { s, acc, g, _ -> onRecordArcadeScore("BOUNZE! Vinyl 2048", null, s, acc, g, 0) },
                                        onExit = { activeGame = null }
                                    )
                                    "synth_snake" -> SynthSnakeGame(
                                        onFinish = { s, acc, g, _ -> onRecordArcadeScore("BOUNZE! Cable Snake", null, s, acc, g, 0) },
                                        onExit = { activeGame = null }
                                    )
                                    "tempo_tapper" -> TempoTapperGame(
                                        targetBpm = currentTrack?.bpm ?: 110,
                                        onFinish = { s, acc, g, _ -> onRecordArcadeScore("BOUNZE! Pulse Tap", currentTrack?.id, s, acc, g, 0) },
                                        onExit = { activeGame = null }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArcadeSummaryStatCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    Box(modifier = modifier.padding(end = 3.dp, bottom = 3.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 3.dp, y = 3.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.shadowColor)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(accent)
                .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 8.5.sp
                ),
                color = Color(0xFF111111),
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black
                ),
                color = Color(0xFF111111),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun OpenTdbMusicTriviaGame(
    onFinish: (score: Int, accuracy: Float, grade: String) -> Unit,
    onExit: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    var questions by remember { mutableStateOf<List<com.example.orng.online.BounzeRichMetadataAndArtEngine.MusicTriviaQuestion>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var pickedChoice by remember { mutableStateOf<String?>(null) }
    var finished by remember { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(reloadNonce) {
        loading = true
        pickedChoice = null
        currentIndex = 0
        score = 0
        correctCount = 0
        streak = 0
        finished = false
        questions = com.example.orng.online.BounzeRichMetadataAndArtEngine.fetchOpenTdbMusicTrivia(10)
        loading = false
    }

    val currentQ = questions.getOrNull(currentIndex)
    val mascotMood = when {
        finished -> BounzyMood.CROWN_CHAMPION
        pickedChoice != null && currentQ != null && pickedChoice == currentQ.correctAnswer -> BounzyMood.CELEBRATE
        pickedChoice != null -> BounzyMood.SAD_CRYING
        streak >= 3 -> BounzyMood.EXCITED_JUMP
        else -> BounzyMood.SEARCH_DETECTIVE
    }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Sleek Theme-Unified Scoreboard Header with Live Animated Mascot
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(tokens.palette.surface)
                .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            BounzeMascotCanvas(
                mood = mascotMood,
                accentColor = tokens.palette.accent,
                secondaryColor = tokens.palette.accent2,
                beatPulse = if (streak > 0) 0.55f else 0.22f,
                modifier = Modifier.size(46.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "MUSIC TRIVIA",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                    color = tokens.palette.inkMuted
                )
                Text(
                    text = "$score pts",
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                    color = tokens.palette.ink
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(tokens.palette.accent)
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (questions.isEmpty()) "0 / 0" else "${(currentIndex + 1).coerceAtMost(questions.size)} / ${questions.size}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = tokens.palette.onAccent
                    )
                }
                if (streak > 0) {
                    Text(
                        text = "Streak ${streak}x",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold),
                        color = tokens.palette.accent
                    )
                }
            }
        }

        // Question Progress Bar
        if (questions.isNotEmpty() && !loading && !finished) {
            val progress = ((currentIndex + 1).toFloat() / questions.size.toFloat()).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(tokens.palette.surface2)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(tokens.palette.accent)
                )
            }
        }

        when {
            loading -> {
                OrngCard(containerColor = tokens.palette.surface) {
                    Box(modifier = Modifier.fillMaxWidth().padding(30.dp), contentAlignment = Alignment.Center) {
                        BounzeMascotLoader(label = "Loading questions...")
                    }
                }
            }
            questions.isEmpty() -> {
                OrngCard(containerColor = tokens.palette.surface) {
                    Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Unable to load questions",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                            color = tokens.palette.ink
                        )
                        Text(
                            text = "Check your internet connection and tap retry to start a new trivia round.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.palette.inkMuted
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(tokens.palette.accent)
                                .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                                .clickable { reloadNonce++ }
                                .padding(vertical = 13.dp)
                        ) {
                            Text("Retry", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = tokens.palette.onAccent)
                        }
                    }
                }
            }
            finished -> {
                val acc = if (questions.isNotEmpty()) correctCount.toFloat() / questions.size.toFloat() else 0f
                val grade = when {
                    acc >= 0.9f -> "S+"
                    acc >= 0.8f -> "A"
                    acc >= 0.6f -> "B"
                    else -> "C"
                }
                OrngCard(containerColor = tokens.palette.surface) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth().padding(22.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(tokens.palette.accent)
                                .border(2.dp, tokens.palette.borderColor, CircleShape)
                        ) {
                            Text(grade, color = tokens.palette.onAccent, fontFamily = tokens.displayFont, fontSize = 26.sp, fontWeight = FontWeight.Black)
                        }
                        Text(
                            text = "Round Complete",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                            color = tokens.palette.ink
                        )
                        Text(
                            text = "$correctCount of ${questions.size} correct (${(acc * 100f).roundToInt()}%) · $score points",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = tokens.palette.inkMuted
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(tokens.palette.accent)
                                    .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(13.dp))
                                    .clickable { reloadNonce++ }
                                    .padding(vertical = 12.dp)
                            ) {
                                Text("Play Again", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black), color = tokens.palette.onAccent)
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(tokens.palette.surface2)
                                    .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(13.dp))
                                    .clickable(onClick = onExit)
                                    .padding(vertical = 12.dp)
                            ) {
                                Text("Arcade", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink)
                            }
                        }
                    }
                }
            }
            else -> {
                val q = questions[currentIndex]
                val letters = listOf("A", "B", "C", "D")
                OrngCard(containerColor = tokens.palette.surface) {
                    Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(tokens.palette.surface2)
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = q.difficulty.replaceFirstChar { it.uppercase(Locale.US) },
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold),
                                color = tokens.palette.inkMuted
                            )
                        }
                        Text(
                            text = q.question,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black,
                                lineHeight = 23.sp
                            ),
                            color = tokens.palette.ink
                        )
                        Spacer(Modifier.height(2.dp))
                        q.allChoices.forEachIndexed { idx, choice ->
                            val isPicked = pickedChoice == choice
                            val isRight = choice == q.correctAnswer
                            val revealRight = pickedChoice != null && isRight
                            val revealWrong = pickedChoice != null && isPicked && !isRight
                            val bg = when {
                                revealRight -> Color(0xFF10B981)
                                revealWrong -> Color(0xFFEF4444)
                                else -> tokens.palette.surface2
                            }
                            val fg = if (revealRight || revealWrong) Color.White else tokens.palette.ink
                            val borderC = when {
                                revealRight -> Color(0xFF059669)
                                revealWrong -> Color(0xFFDC2626)
                                else -> tokens.palette.borderColor.copy(alpha = 0.5f)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(bg)
                                    .border(1.5.dp, borderC, RoundedCornerShape(14.dp))
                                    .clickable(enabled = pickedChoice == null) {
                                        pickedChoice = choice
                                        if (isRight) {
                                            correctCount++
                                            streak++
                                            score += 100 + streak * 25
                                        } else {
                                            streak = 0
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 13.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(if (revealRight || revealWrong) Color.White.copy(alpha = 0.22f) else tokens.palette.surface)
                                ) {
                                    Text(
                                        text = letters.getOrElse(idx) { "${idx + 1}" },
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                        color = fg
                                    )
                                }
                                Text(
                                    text = choice,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = fg,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        if (pickedChoice != null) {
                            Spacer(Modifier.height(2.dp))
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(tokens.palette.accent)
                                    .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                                    .clickable {
                                        if (currentIndex + 1 >= questions.size) {
                                            finished = true
                                            val acc = correctCount.toFloat() / questions.size.toFloat()
                                            val g = when {
                                                acc >= 0.9f -> "S+"
                                                acc >= 0.8f -> "A"
                                                acc >= 0.6f -> "B"
                                                else -> "C"
                                            }
                                            onFinish(score, acc, g)
                                        } else {
                                            currentIndex++
                                            pickedChoice = null
                                        }
                                    }
                                    .padding(vertical = 13.dp)
                            ) {
                                Text(
                                    text = if (currentIndex + 1 >= questions.size) "View Results" else "Next Question",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                    color = tokens.palette.onAccent
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
