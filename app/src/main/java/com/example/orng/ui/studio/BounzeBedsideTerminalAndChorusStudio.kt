package com.example.orng.ui.studio

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.data.TrackEntity
import com.example.orng.ui.BounzeFullBleedDialog
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Automatic Chorus Timestamp Detector:
 * Finds every repeating 2-line chorus passage (>= 6 alnum chars, >= 15s apart) directly from
 * synced lyrics and applies a 400ms pre-roll lead so 1-tap Chorus Jump lands cleanly before the beat.
 */
object BounzeChorusJumpDetector {

    private const val MIN_OCCURRENCES = 2
    private const val MIN_LETTERS = 6
    private const val MIN_APART_MS = 15_000L
    private const val PRE_ROLL_LEAD_MS = 400L

    data class TimedLine(val timeMs: Long, val text: String)

    fun detectChorusStartsMs(lines: List<TimedLine>): List<Long> {
        val clean = lines.filter { it.timeMs >= 0L && it.text.isNotBlank() }
        if (clean.size < 4) return emptyList()
        val norm = clean.map { normalize(it.text) }
        val pairPositions = LinkedHashMap<String, MutableList<Int>>()
        for (i in 0 until norm.size - 1) {
            val a = norm[i]
            val b = norm[i + 1]
            if (a.length < MIN_LETTERS || b.length < MIN_LETTERS) continue
            pairPositions.getOrPut("$a\n$b") { mutableListOf() }.add(i)
        }
        val winner = pairPositions.values
            .map { indices -> filterSpaced(indices.map { clean[it].timeMs }) }
            .filter { it.size >= MIN_OCCURRENCES }
            .maxByOrNull { it.size }
            ?: return emptyList()
        return winner.map { (it - PRE_ROLL_LEAD_MS).coerceAtLeast(0L) }
    }

    fun nextChorusMs(chorusStarts: List<Long>, currentPosMs: Long): Long? =
        chorusStarts.firstOrNull { it > currentPosMs + 2_500L } ?: chorusStarts.firstOrNull()

    private fun filterSpaced(times: List<Long>): List<Long> {
        val kept = mutableListOf<Long>()
        for (t in times.sorted()) {
            if (kept.isEmpty() || t - kept.last() >= MIN_APART_MS) kept.add(t)
        }
        return kept
    }

    private fun normalize(text: String): String =
        text.lowercase(Locale.US).filter { it.isLetterOrDigit() }
}

/**
 * Breathing 3-Dot Instrumental Interlude Indicator driven by smooth phase wave.
 */
@Composable
fun BounzeLyricsInterludeDots(
    activeColor: Color = Color(0xFFCCFF00),
    isPlaying: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val inf = rememberInfiniteTransition(label = "interlude_dots")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "interlude_phase",
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.padding(vertical = 8.dp),
    ) {
        for (i in 0 until 3) {
            val wave = if (isPlaying) ((sin(phase - i * 0.9f) + 1f) * 0.5f) else 0.35f
            val dotSize = (8f + wave * 5f).dp
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(activeColor.copy(alpha = 0.35f + wave * 0.65f)),
            )
        }
    }
}

/**
 * Kinetic Heart-Like Particle Burst Canvas triggered whenever the user favorites a track.
 */
@Composable
fun BounzeLikeBurstParticles(
    triggerKey: Int,
    accentColor: Color = Color(0xFFFF48B0),
    secondaryColor: Color = Color(0xFFCCFF00),
    modifier: Modifier = Modifier,
) {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(triggerKey) {
        if (triggerKey > 0) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        }
    }
    if (progress.value < 0.99f) {
        Canvas(modifier = modifier) {
            val p = progress.value
            val cx = size.width / 2f
            val cy = size.height / 2f
            val maxR = size.minDimension * 0.48f
            val count = 12
            for (i in 0 until count) {
                val angle = (i * (360.0 / count)) * PI / 180.0
                val dist = maxR * (0.25f + p * 0.75f)
                val alpha = (1f - p).coerceIn(0f, 1f)
                val r = (4.5f * (1f - p * 0.65f)).coerceAtLeast(1.2f)
                val col = if (i % 2 == 0) accentColor else secondaryColor
                drawCircle(
                    color = col.copy(alpha = alpha),
                    radius = r,
                    center = Offset(cx + (dist * cos(angle)).toFloat(), cy + (dist * sin(angle)).toFloat()),
                )
            }
        }
    }
}

/**
 * AMOLED Nightstand / Bedside Clock Player Mode.
 * Shows an ultra-legible oversized digital clock, dim OLED-friendly track card,
 * live lyric caption, and gentle large tap targets designed for bedside charging stands.
 */
@Composable
fun BounzeBedsideNightstandDialog(
    track: TrackEntity?,
    isPlaying: Boolean,
    activeLyricLine: String = "",
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var tintIdx by remember { mutableIntStateOf(0) }
    val tints = remember {
        listOf(
            "AMBER" to Color(0xFFFFB020),
            "ACID" to Color(0xFFCCFF00),
            "RUBY" to Color(0xFFFF4D6D),
            "CYAN" to Color(0xFF38BDF8),
            "CREAM" to Color(0xFFFAF6EE),
        )
    }

    LaunchedEffect(Unit) {
        while (isActive) {
            nowMs = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    val (tintLabel, clockColor) = tints[tintIdx % tints.size]
    val timeStr = remember(nowMs / 1000L) { SimpleDateFormat("HH:mm", Locale.US).format(Date(nowMs)) }
    val secStr = remember(nowMs / 1000L) { SimpleDateFormat("ss", Locale.US).format(Date(nowMs)) }
    val dateStr = remember(nowMs / 60_000L) { SimpleDateFormat("EEE, MMM dd", Locale.US).format(Date(nowMs)).uppercase(Locale.US) }

    BounzeFullBleedDialog(
        onDismissRequest = onDismiss,
        lightStatusBarIcons = false,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF000000))
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(22.dp),
        ) {
            // Top bar: Bedside badge + Color switcher + Close
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF121318))
                        .border(1.6.dp, clockColor.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                        .clickable { tintIdx = (tintIdx + 1) % tints.size }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Rounded.NightlightRound, contentDescription = null, tint = clockColor, modifier = Modifier.size(16.dp))
                    Text("BEDSIDE | $tintLabel", color = clockColor, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF14161D))
                        .border(1.6.dp, Color(0xFF2D3242), CircleShape)
                        .clickable(onClick = onDismiss),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Bedside", tint = Color(0xFF94A3B8), modifier = Modifier.size(18.dp))
                }
            }

            // Center Oversized AMOLED Clock + Live Lyric
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.align(Alignment.Center),
            ) {
                Text(dateStr, color = clockColor.copy(alpha = 0.65f), fontFamily = tokens.monoFont, fontSize = 13.sp, fontWeight = FontWeight.Black)
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = timeStr,
                        color = clockColor,
                        fontFamily = tokens.displayFont,
                        fontSize = 86.sp,
                        fontWeight = FontWeight.Black,
                    )
                    Text(
                        text = secStr,
                        color = clockColor.copy(alpha = 0.55f),
                        fontFamily = tokens.monoFont,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(bottom = 16.dp),
                    )
                }
                if (activeLyricLine.isNotBlank()) {
                    Text(
                        text = activeLyricLine,
                        color = clockColor.copy(alpha = 0.85f),
                        fontFamily = tokens.displayFont,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
            }

            // Bottom Dim OLED Transport Deck
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF0E1015))
                    .border(1.8.dp, clockColor.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                    .padding(14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.6.dp, clockColor.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                    ) {
                        LayoutArtwork(track?.artUri, Modifier.fillMaxSize())
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(track?.title ?: "Standby", color = Color(0xFFFAF9F6), fontFamily = tokens.displayFont, fontSize = 15.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                        Text(track?.artist ?: "BOUNZE! Nightstand", color = Color(0xFF94A3B8), fontFamily = tokens.bodyFont, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(50.dp).clip(CircleShape).background(Color(0xFF171A23)).clickable(onClick = onPrev),
                    ) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = clockColor, modifier = Modifier.size(26.dp))
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(62.dp).clip(CircleShape).background(clockColor).clickable(onClick = onTogglePlay),
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play Pause",
                            tint = Color(0xFF0A0B0F),
                            modifier = Modifier.size(32.dp),
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(50.dp).clip(CircleShape).background(Color(0xFF171A23)).clickable(onClick = onNext),
                    ) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = clockColor, modifier = Modifier.size(26.dp))
                    }
                }
            }
        }
    }
}

/**
 * Hacker / Studio Console Terminal Lyrics Screen.
 * Renders timestamped synced lyrics in phosphor monospace with `[mm:ss.xx]` prefixes,
 * live cursor highlight, and 1-tap seek per line.
 */
@Composable
fun BounzeTerminalLyricsView(
    lines: List<BounzeChorusJumpDetector.TimedLine>,
    activeIndex: Int,
    trackTitle: String,
    trackArtist: String,
    onSeekMs: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0 && activeIndex < lines.size) {
            runCatching { listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0)) }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF070A08))
            .border(2.2.dp, Color(0xFF22C55E), RoundedCornerShape(16.dp))
            .padding(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        ) {
            Icon(Icons.Rounded.Terminal, contentDescription = null, tint = Color(0xFF39FF88), modifier = Modifier.size(16.dp))
            Text(
                text = "bounze@studio:~$ tail -f \"${trackTitle.take(24)}\" --artist=\"${trackArtist.take(18)}\"",
                color = Color(0xFF39FF88),
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
        }
        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            itemsIndexed(lines) { idx, line ->
                val isCurrent = idx == activeIndex
                val ts = formatTime(line.timeMs)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isCurrent) Color(0xFF12281A) else Color.Transparent)
                        .clickable { onSeekMs(line.timeMs) }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = if (isCurrent) "> [$ts]" else "  [$ts]",
                        color = if (isCurrent) Color(0xFFCCFF00) else Color(0xFF3F624D),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                    )
                    Text(
                        text = line.text,
                        color = if (isCurrent) Color(0xFFECFDF5) else Color(0xFF6EE7B7).copy(alpha = 0.65f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = if (isCurrent) 13.sp else 11.5.sp,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
