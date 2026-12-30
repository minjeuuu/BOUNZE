package com.example.orng.ui

import coil.compose.AsyncImage
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.pow

@Immutable
data class AudioPipelineStageNode(
    val title: String,
    val detailLines: List<String>,
    val statusBadge: String? = null
)

@Immutable
data class AudioPipelineModalUiState(
    val visible: Boolean = false,
    val fidelityScore: Int = 100,
    val tierLabel: String = "Bit-Perfect",
    val hardwareRouteBadge: String = "Direct USB",
    val verdict: String = "Exact audio sent to DAC",
    val nodes: List<AudioPipelineStageNode> = emptyList()
)

enum class VinylStudioPressing(val displayName: String) {
    SHIMMER("Shimmer"),
    METALLIC("Metallic"),
    GLITTER("Glitter"),
    PICTURE_DISC("Picture disc"),
    PINWHEEL("Pinwheel"),
    TRI_COLOR("Tri-Color")
}

enum class MixedFadeCurve(val label: String) {
    LINEAR("Linear"),
    LOGARITHMIC("Logarithmic"),
    S_CURVE("S-Curve"),
    FILTER_SWEEP("Filter Sweep")
}

@Immutable
data class MixedPlaylistTransitionRule(
    val enabled: Boolean = true,
    val beatMatchBpmAndKey: Boolean = true,
    val overlapSeconds: Float = 6.0f,
    val fadeCurve: MixedFadeCurve = MixedFadeCurve.S_CURVE
)

@Immutable
data class GlobalEqExternalApp(
    val packageName: String,
    val appLabel: String,
    val enabled: Boolean
)

object BounzeAbxStatistics {

    fun computeExactPValue(correctCount: Int, totalTrials: Int): Double {
        if (totalTrials <= 0 || correctCount <= 0) return 1.0
        val k = correctCount.coerceAtMost(totalTrials)
        var tail = 0.0
        val base = 0.5.pow(totalTrials)
        for (i in k..totalTrials) {
            tail += binomialCoefficient(totalTrials, i) * base
        }
        return tail.coerceIn(0.0, 1.0)
    }

    private fun binomialCoefficient(n: Int, k: Int): Double {
        if (k < 0 || k > n) return 0.0
        val m = minOf(k, n - k)
        var res = 1.0
        for (i in 1..m) {
            res = res * (n - m + i) / i
        }
        return res
    }
}

@Composable
fun BounzeAudioPipelineFidelityModal(
    state: AudioPipelineModalUiState,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!state.visible) return
    val scrim = remember { MutableInteractionSource() }
    val scoreColor = when {
        state.fidelityScore >= 95 -> Color(0xFFC8FF2E)
        state.fidelityScore >= 85 -> Color(0xFF7AF298)
        else -> Color(0xFFFFD84D)
    }

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x88000000))
            .clickable(interactionSource = scrim, indication = null, onClick = onDismiss)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(Color(0xFF14141A))
                .border(2.5.dp, Color(0xFF343442), RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .navigationBarsPadding()
                .padding(20.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(42.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF56566A))
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text("Audio Pipeline", color = Color(0xFFFAF9F6), fontSize = 22.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            Text("Live signal path, decoder to output", color = Color(0xFFA9A9B5), fontSize = 13.sp)

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF1D1D26))
                    .border(2.dp, Color(0xFF111114), RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(72.dp)) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val st = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                        drawArc(Color(0xFF2D2D3A), -90f, 360f, false, style = st)
                        drawArc(scoreColor, -90f, (state.fidelityScore.coerceIn(0, 100) / 100f) * 360f, false, style = st)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${state.fidelityScore}",
                            color = scoreColor,
                            fontSize = 20.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black
                        )
                        Text("/100", color = Color(0xFFA9A9B5), fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(state.tierLabel, color = Color(0xFFFAF9F6), fontSize = 18.sp, fontWeight = FontWeight.Black)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(scoreColor)
                                .padding(horizontal = 9.dp, vertical = 2.dp)
                        ) {
                            Text(state.hardwareRouteBadge, color = Color(0xFF111114), fontSize = 10.sp, fontWeight = FontWeight.Black)
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(state.verdict, color = Color(0xFFA9A9B5), fontSize = 13.sp)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                state.nodes.forEachIndexed { idx, node ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(28.dp)) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(scoreColor)
                                    .border(2.dp, Color(0xFF111114), CircleShape)
                            ) {
                                Text("${idx + 1}", color = Color(0xFF111114), fontSize = 10.sp, fontWeight = FontWeight.Black)
                            }
                            if (idx < state.nodes.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .height(46.dp)
                                        .background(Color(0xFF3E3E4E))
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(bottom = 14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(node.title, color = Color(0xFFFAF9F6), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                if (!node.statusBadge.isNullOrBlank()) {
                                    Text(node.statusBadge, color = scoreColor, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                }
                            }
                            node.detailLines.forEach { line ->
                                Text(line, color = Color(0xFFA9A9B5), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(scoreColor)
                    .border(2.dp, Color(0xFF111114), RoundedCornerShape(14.dp))
                    .clickable(onClick = onDismiss)
            ) {
                Text("Done", color = Color(0xFF111114), fontSize = 15.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
fun BounzeVinylAppearanceStudioScreen(
    selectedPressing: VinylStudioPressing,
    coverModel: Any? = null,
    accentColor: Color = Color(0xFFC8FF2E),
    onSelectPressing: (VinylStudioPressing) -> Unit,
    modifier: Modifier = Modifier
) {
    var spin by remember { mutableStateOf(0f) }
    LaunchedEffect(Unit) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    spin = (spin + ((ns - lastNs) / 1_000_000_000f) * 32f) % 360f
                }
                lastNs = ns
            }
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF181820))
                .border(2.5.dp, Color(0xFF111114), RoundedCornerShape(20.dp))
        ) {
            Box(
                modifier = Modifier
                    .size(174.dp)
                    .graphicsLayer { rotationZ = spin }
                    .clip(CircleShape)
                    .background(Color(0xFF101014))
                    .border(3.dp, Color(0xFF111114), CircleShape)
            ) {
                if (coverModel != null && coverModel.toString().isNotBlank()) {
                    AsyncImage(
                        model = coverModel,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.minDimension / 2f
                    val c = Offset(size.width / 2f, size.height / 2f)
                    when (selectedPressing) {
                        VinylStudioPressing.SHIMMER -> drawCircle(Color(0xB30E0E12), r, c)
                        VinylStudioPressing.METALLIC -> drawCircle(
                            Brush.sweepGradient(listOf(Color(0x8833333D), Color(0x66FFFFFF), Color(0x881A1A22), Color(0x66FFFFFF), Color(0x8833333D)), c),
                            r,
                            c
                        )
                        VinylStudioPressing.GLITTER -> drawCircle(Color(0x77161622), r, c)
                        VinylStudioPressing.PINWHEEL -> {
                            for (i in 0 until 8 step 2) {
                                drawArc(accentColor.copy(alpha = 0.42f), i * 45f, 45f, true, Offset.Zero, size)
                            }
                        }
                        VinylStudioPressing.TRI_COLOR -> {
                            drawArc(accentColor.copy(alpha = 0.40f), 0f, 120f, true, Offset.Zero, size)
                            drawArc(Color.White.copy(alpha = 0.25f), 120f, 120f, true, Offset.Zero, size)
                            drawArc(Color.Black.copy(alpha = 0.45f), 240f, 120f, true, Offset.Zero, size)
                        }
                        VinylStudioPressing.PICTURE_DISC -> Unit
                    }
                    for (i in 1..14) {
                        drawCircle(Color.White.copy(alpha = 0.12f), r * (0.30f + i * 0.048f), c, style = Stroke(1.2f))
                    }
                    drawCircle(Color(0xFF141418), r * 0.14f, c)
                    drawCircle(Color(0xFFFAF9F6), r * 0.05f, c)
                }
            }
        }

        val rows = remember { VinylStudioPressing.values().toList().chunked(3) }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { rowItems ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    rowItems.forEach { option ->
                        val active = option == selectedPressing
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) accentColor else Color(0xFF1C1C24))
                                .border(if (active) 2.5.dp else 2.dp, Color(0xFF111114), RoundedCornerShape(14.dp))
                                .clickable { onSelectPressing(option) }
                                .padding(vertical = 12.dp, horizontal = 6.dp)
                        ) {
                            Canvas(modifier = Modifier.size(34.dp)) {
                                val r = size.minDimension / 2f
                                val c = Offset(size.width / 2f, size.height / 2f)
                                drawCircle(Color(0xFF141418), r, c)
                                when (option) {
                                    VinylStudioPressing.PINWHEEL -> drawArc(Color(0xFFC8FF2E), 0f, 90f, true, Offset.Zero, size)
                                    VinylStudioPressing.TRI_COLOR -> {
                                        drawArc(Color(0xFFFF9DE2), 0f, 120f, true, Offset.Zero, size)
                                        drawArc(Color(0xFF7AF298), 120f, 120f, true, Offset.Zero, size)
                                    }
                                    VinylStudioPressing.PICTURE_DISC -> drawCircle(Color(0xFFFFD84D), r * 0.72f, c)
                                    else -> drawCircle(Color.White.copy(alpha = 0.25f), r * 0.65f, c, style = Stroke(2f))
                                }
                                drawCircle(Color(0xFFFAF9F6), r * 0.16f, c)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = option.displayName,
                                color = if (active) Color(0xFF111114) else Color(0xFFFAF9F6),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BounzeAbxBlindTestCard(
    labelA: String,
    labelB: String,
    totalTrials: Int = 10,
    onPlayA: () -> Unit = {},
    onPlayB: () -> Unit = {},
    onPlayX: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var trialIndex by remember { mutableStateOf(0) }
    var correctCount by remember { mutableStateOf(0) }
    var xIsA by remember { mutableStateOf((System.nanoTime() and 1L) == 0L) }
    val finished = trialIndex >= totalTrials
    val pValue = remember(correctCount, trialIndex) {
        if (trialIndex == 0) 1.0 else BounzeAbxStatistics.computeExactPValue(correctCount, trialIndex)
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF16161C))
            .border(2.5.dp, Color(0xFF111114), RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("ABX Blind Test Lab", color = Color(0xFFFAF9F6), fontSize = 17.sp, fontWeight = FontWeight.Black)
            Text(
                text = "Trial ${minOf(trialIndex + 1, totalTrials)}/$totalTrials",
                color = Color(0xFFC8FF2E),
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        }
        Text("A: $labelA  |  B: $labelB", color = Color(0xFFA9A9B5), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("Play A" to onPlayA, "Play B" to onPlayB, "Play X" to { onPlayX(xIsA) }).forEach { (title, act) ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF23232D))
                        .border(2.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                        .clickable(onClick = act)
                ) {
                    Text(title, color = Color(0xFFFAF9F6), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (!finished) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFC8FF2E))
                        .border(2.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                        .clickable {
                            if (xIsA) correctCount++
                            trialIndex++
                            xIsA = ((System.nanoTime() xor trialIndex.toLong()) and 1L) == 0L
                        }
                ) {
                    Text("X is A", color = Color(0xFF111114), fontSize = 14.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFFFD84D))
                        .border(2.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                        .clickable {
                            if (!xIsA) correctCount++
                            trialIndex++
                            xIsA = ((System.nanoTime() xor trialIndex.toLong()) and 1L) == 0L
                        }
                ) {
                    Text("X is B", color = Color(0xFF111114), fontSize = 14.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
            }
        } else {
            val pct = (correctCount * 100) / totalTrials
            Text(
                text = "Score: $correctCount/$totalTrials ($pct%) | p = ${String.format(Locale.US, "%.4f", pValue)}",
                color = Color(0xFFC8FF2E),
                fontSize = 14.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF23232D))
                    .border(2.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                    .clickable {
                        trialIndex = 0
                        correctCount = 0
                    }
            ) {
                Text("Run New Test", color = Color(0xFFFAF9F6), fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun BounzeMixedPlaylistTransitionCard(
    rule: MixedPlaylistTransitionRule,
    onUpdateRule: (MixedPlaylistTransitionRule) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF16161C))
            .border(2.5.dp, Color(0xFF111114), RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Text("Mixed Playlist Transitions", color = Color(0xFFFAF9F6), fontSize = 16.sp, fontWeight = FontWeight.Black)
                Text("Beat-matched BPM & key crossfades", color = Color(0xFFA9A9B5), fontSize = 12.sp)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (rule.enabled) Color(0xFFC8FF2E) else Color(0xFF2A2A36))
                    .border(2.dp, Color(0xFF111114), RoundedCornerShape(50))
                    .clickable { onUpdateRule(rule.copy(enabled = !rule.enabled)) }
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (rule.enabled) "ON" else "OFF",
                    color = if (rule.enabled) Color(0xFF111114) else Color(0xFFFAF9F6),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }

        val pairs = remember { MixedFadeCurve.values().toList().chunked(2) }
        pairs.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { curve ->
                    val active = curve == rule.fadeCurve
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) Color(0xFFC8FF2E) else Color(0xFF23232D))
                            .border(2.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                            .clickable { onUpdateRule(rule.copy(fadeCurve = curve)) }
                    ) {
                        Text(
                            text = curve.label,
                            color = if (active) Color(0xFF111114) else Color(0xFFFAF9F6),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BounzeGlobalEqualizerControlCard(
    globalEqEnabled: Boolean,
    activeDeviceProfile: String,
    knownApps: List<GlobalEqExternalApp>,
    onToggleGlobalEq: (Boolean) -> Unit,
    onToggleApp: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF16161C))
            .border(2.5.dp, Color(0xFF111114), RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Standalone Global Equalizer", color = Color(0xFFFAF9F6), fontSize = 16.sp, fontWeight = FontWeight.Black)
                Text("Active AutoEQ: $activeDeviceProfile", color = Color(0xFFC8FF2E), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (globalEqEnabled) Color(0xFFC8FF2E) else Color(0xFF2A2A36))
                    .border(2.dp, Color(0xFF111114), RoundedCornerShape(50))
                    .clickable { onToggleGlobalEq(!globalEqEnabled) }
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (globalEqEnabled) "ACTIVE" else "OFF",
                    color = if (globalEqEnabled) Color(0xFF111114) else Color(0xFFFAF9F6),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
        knownApps.forEach { app ->
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF202029))
                    .clickable { onToggleApp(app.packageName) }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(app.appLabel, color = Color(0xFFFAF9F6), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = if (app.enabled) "EQ ON" else "BYPASS",
                    color = if (app.enabled) Color(0xFFC8FF2E) else Color(0xFFA9A9B5),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}
