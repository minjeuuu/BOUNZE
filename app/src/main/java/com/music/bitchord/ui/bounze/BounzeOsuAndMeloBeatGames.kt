package com.music.bitchord.ui.bounze

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.ui.theme.BounzeBrutalCard
import com.music.bitchord.ui.theme.BounzeContrastGuard
import com.music.bitchord.ui.theme.LocalBounzeTokens
import com.music.bitchord.ui.theme.bounzeBrutalSurface
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random

private data class OsuHitCircle(
    val id: Int,
    val number: Int,
    val normX: Float,
    val normY: Float,
    val spawnMs: Long,
    val hitWindowMs: Long,
    val accent: Color,
    val judged: Boolean = false,
)

private data class OsuHitBurst(
    val x: Float,
    val y: Float,
    val label: String,
    val color: Color,
    val createdMs: Long,
)

/**
 * BOUNZE! CIRCLE POP (osu!-style Neo-Editorial Brutalist Beat Circle Rhythm Game):
 * Tap numbered neon hit circles right as their shrinking approach rings lock onto the rim.
 */
@Composable
fun BounzeCirclePopGame(
    bpm: Int = 128,
    onFinish: (score: Int, accuracy: Float, grade: String, coins: Int) -> Unit,
    onExit: () -> Unit,
) {
    val tokens = LocalBounzeTokens.current
    val orngTokens = LocalOrngTokens.current

    var difficulty by remember { mutableStateOf("STUDIO") }
    val approachMs = when (difficulty) {
        "CHILL" -> 1150L
        "INSANE" -> 680L
        else -> 880L
    }
    val spawnIntervalMs = when (difficulty) {
        "CHILL" -> 760L
        "INSANE" -> 420L
        else -> 560L
    }

    var running by remember { mutableStateOf(true) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var maxCombo by remember { mutableIntStateOf(0) }
    var hp by remember { mutableFloatStateOf(1f) }
    var perfectHits by remember { mutableIntStateOf(0) }
    var greatHits by remember { mutableIntStateOf(0) }
    var misses by remember { mutableIntStateOf(0) }
    var nextId by remember { mutableIntStateOf(1) }
    var lastSpawnMs by remember { mutableLongStateOf(0L) }
    var circles by remember { mutableStateOf<List<OsuHitCircle>>(emptyList()) }
    var bursts by remember { mutableStateOf<List<OsuHitBurst>>(emptyList()) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    var finished by remember { mutableStateOf(false) }

    val circleColors = remember {
        listOf(Color(0xFFCCFF00), Color(0xFFFF76B8), Color(0xFF7CD4FF), Color(0xFFFFD84D), Color(0xFF8CFF9B))
    }

    fun resetGame() {
        elapsedMs = 0L
        lastSpawnMs = 0L
        score = 0
        combo = 0
        maxCombo = 0
        hp = 1f
        perfectHits = 0
        greatHits = 0
        misses = 0
        nextId = 1
        circles = emptyList()
        bursts = emptyList()
        finished = false
        running = true
    }

    LaunchedEffect(running, difficulty, finished) {
        if (!running || finished) return@LaunchedEffect
        val roundDurationMs = 45_000L
        while (running && !finished) {
            delay(16L)
            elapsedMs += 16L
            // Spawn new beat circles smoothly on grid
            if (elapsedMs - lastSpawnMs >= spawnIntervalMs && elapsedMs < roundDurationMs - 1400L) {
                lastSpawnMs = elapsedMs
                val id = nextId++
                val num = ((id - 1) % 8) + 1
                val nx = 0.16f + Random.nextFloat() * 0.68f
                val ny = 0.16f + Random.nextFloat() * 0.68f
                circles = circles + OsuHitCircle(
                    id = id,
                    number = num,
                    normX = nx,
                    normY = ny,
                    spawnMs = elapsedMs,
                    hitWindowMs = elapsedMs + approachMs,
                    accent = circleColors[id % circleColors.size],
                )
            }
            // Expire missed circles
            val expired = circles.filter { !it.judged && elapsedMs > it.hitWindowMs + 220L }
            if (expired.isNotEmpty()) {
                misses += expired.size
                combo = 0
                hp = (hp - 0.12f * expired.size).coerceAtLeast(0f)
                circles = circles.filterNot { it in expired }
                bursts = bursts + expired.map {
                    OsuHitBurst(it.normX, it.normY, "MISS", Color(0xFFFF5C5C), elapsedMs)
                }
            }
            // Prune old hit bursts
            bursts = bursts.filter { elapsedMs - it.createdMs < 520L }
            if (hp <= 0f || elapsedMs >= roundDurationMs) {
                finished = true
                running = false
                val total = (perfectHits + greatHits + misses).coerceAtLeast(1)
                val acc = ((perfectHits + greatHits * 0.65f) / total).coerceIn(0f, 1f)
                val grade = when {
                    hp <= 0f -> "F"
                    acc >= 0.93f -> "S"
                    acc >= 0.84f -> "A"
                    acc >= 0.72f -> "B"
                    else -> "C"
                }
                onFinish(score, acc, grade, (score / 180).coerceAtLeast(15))
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // HUD Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .bounzeBrutalSurface(background = tokens.card, borderColor = tokens.border, shadowOffset = 3.dp, cornerRadius = 12.dp)
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("BOUNZE! CIRCLE POP", color = tokens.accent, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp)
                Text("SCORE $score  |  ${combo}x COMBO", color = tokens.ink, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 14.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("CHILL", "STUDIO", "INSANE").forEach { d ->
                    val sel = difficulty == d
                    val bg = if (sel) tokens.accent else tokens.cardElevated
                    val fg = BounzeContrastGuard.ensureReadable(if (sel) tokens.onAccent else tokens.ink, bg)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(bg)
                            .border(1.5.dp, Color(0xFF111114), RoundedCornerShape(6.dp))
                            .clickable {
                                difficulty = d
                                resetGame()
                            }
                            .padding(horizontal = 7.dp, vertical = 4.dp),
                    ) {
                        Text(d, color = fg, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp)
                    }
                }
            }
        }

        // HP & Progress bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF1A1C24))
                .border(2.dp, Color(0xFF111114), RoundedCornerShape(6.dp)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(hp.coerceIn(0f, 1f))
                    .height(12.dp)
                    .background(if (hp > 0.35f) Color(0xFFCCFF00) else Color(0xFFFF5C5C)),
            )
        }

        // Interactive Beat-Circle Stage
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF11131B))
                .border(3.dp, tokens.border, RoundedCornerShape(16.dp))
                .onSizeChanged { canvasSize = it }
                .pointerInput(circles, elapsedMs, finished) {
                    detectTapGestures { tap ->
                        if (finished) return@detectTapGestures
                        val w = canvasSize.width.toFloat().coerceAtLeast(1f)
                        val h = canvasSize.height.toFloat().coerceAtLeast(1f)
                        val hitRadius = (minOf(w, h) * 0.145f).coerceAtLeast(52f)
                        val target = circles
                            .sortedBy { it.hitWindowMs }
                            .firstOrNull { c ->
                                val cx = c.normX * w
                                val cy = c.normY * h
                                hypot(tap.x - cx, tap.y - cy) <= hitRadius * 1.25f
                            }
                        if (target != null) {
                            val delta = abs(elapsedMs - target.hitWindowMs)
                            val (pts, lbl, col) = when {
                                delta <= 115L -> {
                                    perfectHits++
                                    Triple(300, "300 PERFECT!", Color(0xFFCCFF00))
                                }
                                delta <= 240L -> {
                                    greatHits++
                                    Triple(100, "100 GREAT", Color(0xFF7CD4FF))
                                }
                                else -> {
                                    greatHits++
                                    Triple(50, "50 OK", Color(0xFFFFD84D))
                                }
                            }
                            combo++
                            if (combo > maxCombo) maxCombo = combo
                            score += pts * (1 + combo / 10)
                            hp = (hp + 0.04f).coerceAtMost(1f)
                            circles = circles.filterNot { it.id == target.id }
                            bursts = bursts + OsuHitBurst(target.normX, target.normY, lbl, col, elapsedMs)
                        }
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val baseR = (minOf(w, h) * 0.115f).coerceAtLeast(38f)

                // Neo-brutal subtle grid lines
                val step = 42.dp.toPx()
                var gx = 0f
                while (gx < w) {
                    drawLine(Color.White.copy(alpha = 0.06f), Offset(gx, 0f), Offset(gx, h), 1.2f)
                    gx += step
                }
                var gy = 0f
                while (gy < h) {
                    drawLine(Color.White.copy(alpha = 0.06f), Offset(0f, gy), Offset(w, gy), 1.2f)
                    gy += step
                }

                // Follow guide lines between consecutive circles
                val sorted = circles.sortedBy { it.hitWindowMs }
                for (i in 0 until sorted.size - 1) {
                    val a = sorted[i]
                    val b = sorted[i + 1]
                    drawLine(
                        color = Color.White.copy(alpha = 0.22f),
                        start = Offset(a.normX * w, a.normY * h),
                        end = Offset(b.normX * w, b.normY * h),
                        strokeWidth = 3f,
                    )
                }

                // Draw hit circles + shrinking approach rings
                sorted.reversed().forEach { c ->
                    val center = Offset(c.normX * w, c.normY * h)
                    val progress = ((elapsedMs - c.spawnMs).toFloat() / approachMs.toFloat()).coerceIn(0f, 1.3f)
                    val approachScale = (2.35f - progress * 1.35f).coerceAtLeast(0.95f)
                    // Hard offset shadow
                    drawCircle(Color.Black, radius = baseR, center = center + Offset(5f, 5f))
                    // Solid body
                    drawCircle(c.accent, radius = baseR, center = center)
                    drawCircle(Color(0xFF111114), radius = baseR, center = center, style = Stroke(5f))
                    drawCircle(Color.White, radius = baseR * 0.72f, center = center, style = Stroke(3f))
                    // Shrinking approach ring
                    drawCircle(
                        color = if (progress >= 0.85f) Color.White else c.accent,
                        radius = baseR * approachScale,
                        center = center,
                        style = Stroke(width = 5.5f),
                    )
                }

                // Hit burst feedback rings
                bursts.forEach { b ->
                    val age = ((elapsedMs - b.createdMs) / 520f).coerceIn(0f, 1f)
                    val center = Offset(b.x * w, b.y * h)
                    drawCircle(
                        color = b.color.copy(alpha = 1f - age),
                        radius = baseR * (1f + age * 1.1f),
                        center = center,
                        style = Stroke(width = 6f * (1f - age)),
                    )
                }
            }

            // Last judgement banner
            bursts.lastOrNull()?.let { latest ->
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(latest.color)
                        .border(2.dp, Color(0xFF111114), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = latest.label,
                        color = Color(0xFF111114),
                        fontFamily = orngTokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp,
                    )
                }
            }

            if (finished) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .bounzeBrutalSurface(background = tokens.card, borderColor = tokens.accent, shadowOffset = 5.dp, cornerRadius = 16.dp)
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("ROUND COMPLETE", color = tokens.accent, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 12.sp)
                    Text("SCORE: $score", color = tokens.ink, fontFamily = orngTokens.displayFont, fontWeight = FontWeight.Black, fontSize = 24.sp)
                    Text("Perfect $perfectHits  |  Great $greatHits  |  Miss $misses  |  Max ${maxCombo}x", color = tokens.mutedInk, fontFamily = orngTokens.monoFont, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BounzeBrutalCard(onClick = ::resetGame, background = tokens.accent, borderColor = Color(0xFF111114), shadowOffset = 3.dp, cornerRadius = 10.dp) {
                            Text("PLAY AGAIN", color = tokens.onAccent, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp))
                        }
                        BounzeBrutalCard(onClick = onExit, background = tokens.cardElevated, borderColor = tokens.border, shadowOffset = 3.dp, cornerRadius = 10.dp) {
                            Text("EXIT", color = tokens.ink, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp))
                        }
                    }
                }
            }
        }

        // Bottom controls
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BounzeBrutalCard(onClick = ::resetGame, background = Color(0xFFFFD84D), borderColor = Color(0xFF111114), shadowOffset = 3.dp, cornerRadius = 10.dp, modifier = Modifier.weight(1f)) {
                Text("RESTART", color = Color(0xFF111114), fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 12.sp, modifier = Modifier.padding(vertical = 10.dp))
            }
            BounzeBrutalCard(onClick = onExit, background = tokens.cardElevated, borderColor = tokens.border, shadowOffset = 3.dp, cornerRadius = 10.dp, modifier = Modifier.weight(1f)) {
                Text("BACK TO ARCADE", color = tokens.ink, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 12.sp, modifier = Modifier.padding(vertical = 10.dp))
            }
        }
    }
}

private data class MeloNote(
    val id: Int,
    val lane: Int,
    val yFrac: Float,
    val isHold: Boolean = false,
)

/**
 * BOUNZE! MELOBEAT 5-KEY (MeloBeat / DJMax-inspired 5-Lane Falling Note Arcade):
 * Crisp 5-lane rhythm highway with Tap Notes, Long Hold Notes, Fever Multiplier (up to 8x),
 * and 5 tactile Neo-Brutalist receptor keys.
 */
@Composable
fun BounzeMeloBeatGame(
    bpm: Int = 132,
    onFinish: (score: Int, accuracy: Float, grade: String, coins: Int) -> Unit,
    onExit: () -> Unit,
) {
    val tokens = LocalBounzeTokens.current
    val orngTokens = LocalOrngTokens.current

    var speedMult by remember { mutableFloatStateOf(1.25f) }
    var running by remember { mutableStateOf(true) }
    var finished by remember { mutableStateOf(false) }
    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var maxCombo by remember { mutableIntStateOf(0) }
    var hits by remember { mutableIntStateOf(0) }
    var misses by remember { mutableIntStateOf(0) }
    var lastJudge by remember { mutableStateOf("HIT THE 5 KEYS ON THE LINE!") }
    var lastJudgeColor by remember { mutableStateOf(Color(0xFFCCFF00)) }
    var notes by remember { mutableStateOf<List<MeloNote>>(emptyList()) }
    var nextNoteId by remember { mutableIntStateOf(1) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var lastSpawnMs by remember { mutableLongStateOf(0L) }
    var activeLaneFlash by remember { mutableIntStateOf(-1) }

    val laneColors = remember {
        listOf(
            Color(0xFFCCFF00),
            Color(0xFF7CD4FF),
            Color(0xFFFF76B8),
            Color(0xFFFFD84D),
            Color(0xFF8CFF9B),
        )
    }

    val feverMult = when {
        combo >= 40 -> 8
        combo >= 20 -> 4
        combo >= 10 -> 2
        else -> 1
    }

    fun resetMelo() {
        score = 0
        combo = 0
        maxCombo = 0
        hits = 0
        misses = 0
        notes = emptyList()
        elapsedMs = 0L
        lastSpawnMs = 0L
        finished = false
        running = true
        lastJudge = "READY!"
    }

    fun tapLane(lane: Int) {
        if (finished) return
        activeLaneFlash = lane
        val hitY = 0.86f
        val candidate = notes
            .filter { it.lane == lane && abs(it.yFrac - hitY) <= 0.14f }
            .minByOrNull { abs(it.yFrac - hitY) }
        if (candidate != null) {
            val d = abs(candidate.yFrac - hitY)
            val (pts, lbl, col) = when {
                d <= 0.045f -> Triple(350, "MARVELOUS! ${feverMult}x", Color(0xFFCCFF00))
                d <= 0.085f -> Triple(220, "PERFECT! ${feverMult}x", Color(0xFF7CD4FF))
                else -> Triple(120, "GOOD", Color(0xFFFFD84D))
            }
            combo++
            if (combo > maxCombo) maxCombo = combo
            hits++
            score += pts * feverMult
            lastJudge = lbl
            lastJudgeColor = col
            notes = notes.filterNot { it.id == candidate.id }
        } else {
            combo = 0
            lastJudge = "EARLY / EMPTY"
            lastJudgeColor = Color(0xFFFF6B6B)
        }
    }

    LaunchedEffect(running, speedMult, finished) {
        if (!running || finished) return@LaunchedEffect
        val roundMs = 48_000L
        val beatMs = (60_000L / bpm.coerceIn(85, 175)).coerceIn(260L, 620L)
        while (running && !finished) {
            delay(16L)
            elapsedMs += 16L
            val dy = 0.0115f * speedMult
            val moved = notes.map { it.copy(yFrac = it.yFrac + dy) }
            val missedNow = moved.filter { it.yFrac > 1.03f }
            if (missedNow.isNotEmpty()) {
                misses += missedNow.size
                combo = 0
                lastJudge = "MISS"
                lastJudgeColor = Color(0xFFFF5C5C)
            }
            var nextNotes = moved.filter { it.yFrac <= 1.03f }
            if (elapsedMs - lastSpawnMs >= beatMs && elapsedMs < roundMs - 1500L) {
                lastSpawnMs = elapsedMs
                val lane = Random.nextInt(5)
                nextNotes = nextNotes + MeloNote(nextNoteId++, lane, -0.04f, isHold = Random.nextFloat() < 0.22f)
                // Occasional chord double-note on higher combos
                if (Random.nextFloat() < 0.24f) {
                    val lane2 = (lane + 2) % 5
                    nextNotes = nextNotes + MeloNote(nextNoteId++, lane2, -0.04f, isHold = false)
                }
            }
            notes = nextNotes
            if (elapsedMs >= roundMs) {
                finished = true
                running = false
                val acc = hits.toFloat() / (hits + misses).coerceAtLeast(1).toFloat()
                val grade = when {
                    acc >= 0.94f -> "S"
                    acc >= 0.85f -> "A"
                    acc >= 0.72f -> "B"
                    else -> "C"
                }
                onFinish(score, acc, grade, (score / 220).coerceAtLeast(18))
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .bounzeBrutalSurface(background = tokens.card, borderColor = tokens.border, shadowOffset = 3.dp, cornerRadius = 12.dp)
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("BOUNZE! MELOBEAT 5-KEY  |  FEVER ${feverMult}x", color = tokens.accent, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp)
                Text("SCORE $score  |  ${combo}x COMBO", color = tokens.ink, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 14.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(1.0f, 1.35f, 1.75f).forEach { sp ->
                    val sel = abs(speedMult - sp) < 0.05f
                    val bg = if (sel) tokens.accentSecondary else tokens.cardElevated
                    val fg = BounzeContrastGuard.ensureReadable(if (sel) Color(0xFF111114) else tokens.ink, bg)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(bg)
                            .border(1.5.dp, Color(0xFF111114), RoundedCornerShape(6.dp))
                            .clickable { speedMult = sp }
                            .padding(horizontal = 7.dp, vertical = 4.dp),
                    ) {
                        Text("${sp}x", color = fg, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp)
                    }
                }
            }
        }

        // 5-Lane Falling Note Highway
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0E1017))
                .border(3.dp, if (feverMult >= 4) Color(0xFFCCFF00) else tokens.border, RoundedCornerShape(16.dp)),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val laneW = size.width / 5f
                val hitLineY = size.height * 0.86f
                // Draw 5 lanes
                for (i in 0 until 5) {
                    val x0 = i * laneW
                    if (activeLaneFlash == i) {
                        drawRect(laneColors[i].copy(alpha = 0.14f), Offset(x0, 0f), Size(laneW, size.height))
                    }
                    drawLine(Color.White.copy(alpha = 0.14f), Offset(x0, 0f), Offset(x0, size.height), 2f)
                    // Hit receptor bar
                    drawRoundRect(
                        color = laneColors[i].copy(alpha = 0.28f),
                        topLeft = Offset(x0 + 6f, hitLineY - 14f),
                        size = Size(laneW - 12f, 28f),
                        cornerRadius = CornerRadius(8f, 8f),
                    )
                    drawRoundRect(
                        color = laneColors[i],
                        topLeft = Offset(x0 + 6f, hitLineY - 14f),
                        size = Size(laneW - 12f, 28f),
                        cornerRadius = CornerRadius(8f, 8f),
                        style = Stroke(3.2f),
                    )
                }
                // Draw falling notes
                notes.forEach { n ->
                    val x0 = n.lane * laneW + 8f
                    val nw = (laneW - 16f).coerceAtLeast(12f)
                    val ny = n.yFrac * size.height
                    val nh = if (n.isHold) 62f else 26f
                    val col = laneColors[n.lane % laneColors.size]
                    drawRoundRect(Color.Black, Offset(x0 + 3f, ny - nh + 3f), Size(nw, nh), CornerRadius(7f, 7f))
                    drawRoundRect(col, Offset(x0, ny - nh), Size(nw, nh), CornerRadius(7f, 7f))
                    drawRoundRect(Color(0xFF111114), Offset(x0, ny - nh), Size(nw, nh), CornerRadius(7f, 7f), style = Stroke(3f))
                }
            }

            // Live Judgement Stamp
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(lastJudgeColor)
                    .border(2.dp, Color(0xFF111114), RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Text(
                    text = lastJudge,
                    color = Color(0xFF111114),
                    fontFamily = orngTokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.5.sp,
                )
            }

            if (finished) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .bounzeBrutalSurface(background = tokens.card, borderColor = tokens.accent, shadowOffset = 5.dp, cornerRadius = 16.dp)
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("MELOBEAT SET FINISHED", color = tokens.accent, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 12.sp)
                    Text("SCORE: $score", color = tokens.ink, fontFamily = orngTokens.displayFont, fontWeight = FontWeight.Black, fontSize = 24.sp)
                    Text("Hits $hits  |  Miss $misses  |  Max ${maxCombo}x", color = tokens.mutedInk, fontFamily = orngTokens.monoFont, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BounzeBrutalCard(onClick = ::resetMelo, background = tokens.accent, borderColor = Color(0xFF111114), shadowOffset = 3.dp, cornerRadius = 10.dp) {
                            Text("PLAY AGAIN", color = tokens.onAccent, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp))
                        }
                        BounzeBrutalCard(onClick = onExit, background = tokens.cardElevated, borderColor = tokens.border, shadowOffset = 3.dp, cornerRadius = 10.dp) {
                            Text("EXIT", color = tokens.ink, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp))
                        }
                    }
                }
            }
        }

        // 5 Tactile Receptor Keys
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val labels = listOf("D", "F", "SPACE", "J", "K")
            laneColors.forEachIndexed { idx, col ->
                BounzeBrutalCard(
                    onClick = { tapLane(idx) },
                    background = col,
                    borderColor = Color(0xFF111114),
                    shadowOffset = 3.dp,
                    cornerRadius = 10.dp,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = labels[idx],
                            color = Color(0xFF111114),
                            fontFamily = orngTokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BounzeBrutalCard(onClick = ::resetMelo, background = Color(0xFFFFD84D), borderColor = Color(0xFF111114), shadowOffset = 3.dp, cornerRadius = 10.dp, modifier = Modifier.weight(1f)) {
                Text("RESTART", color = Color(0xFF111114), fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 12.sp, modifier = Modifier.padding(vertical = 9.dp))
            }
            BounzeBrutalCard(onClick = onExit, background = tokens.cardElevated, borderColor = tokens.border, shadowOffset = 3.dp, cornerRadius = 10.dp, modifier = Modifier.weight(1f)) {
                Text("BACK TO ARCADE", color = tokens.ink, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 12.sp, modifier = Modifier.padding(vertical = 9.dp))
            }
        }
    }
}
