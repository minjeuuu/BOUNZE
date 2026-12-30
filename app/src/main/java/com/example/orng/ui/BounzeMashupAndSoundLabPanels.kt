package com.example.orng.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.audio.BounzeMashupStudioEngine
import com.example.orng.audio.BounzeRealDualDeckMashupPlayer
import com.example.orng.audio.BounzeSoundLabToolsEngine
import com.example.orng.audio.CollectorVaultItem
import com.example.orng.audio.MashupBeatSource
import com.example.orng.audio.MashupSectionBlock
import com.example.orng.audio.MashupStylePreset
import com.example.orng.audio.MashupVocalSource
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Native original-BOUNZE! Auto-Mashup Studio panel mounted inside DspAndToolsScreen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BounzeAutoMashupPanel() {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val catalog = BounzeMashupStudioEngine.studioSampleDeck
    val liveState by BounzeRealDualDeckMashupPlayer.state.collectAsState()

    var trackAIndex by remember { mutableIntStateOf(0) }
    var trackBIndex by remember { mutableIntStateOf(1) }
    var selectedStyle by remember { mutableStateOf(MashupStylePreset.ROCK_SYNTH_ANTHEM) }
    var plan by remember {
        mutableStateOf(
            BounzeMashupStudioEngine.generateAutoMashup(catalog[0], catalog[1], MashupStylePreset.ROCK_SYNTH_ANTHEM),
        )
    }
    var selectedSectionId by remember { mutableStateOf(plan.sections.firstOrNull()?.id) }

    fun rebuild(aIdx: Int = trackAIndex, bIdx: Int = trackBIndex, style: MashupStylePreset = selectedStyle) {
        if (catalog.isEmpty()) return
        val maxIdx = catalog.lastIndex.coerceAtLeast(0)
        val next = BounzeMashupStudioEngine.generateAutoMashup(
            catalog[aIdx.coerceIn(0, maxIdx)],
            catalog[bIdx.coerceIn(0, maxIdx)],
            style,
        )
        plan = next
        selectedSectionId = next.sections.firstOrNull()?.id
        BounzeRealDualDeckMashupPlayer.updatePlanLive(next)
    }

    LaunchedEffect(plan.targetBpm, plan.trackBPitchShiftSemitones, plan.sections) {
        BounzeRealDualDeckMashupPlayer.updatePlanLive(plan)
    }

    DisposableEffect(Unit) {
        onDispose { BounzeRealDualDeckMashupPlayer.stopAndRelease() }
    }

    val isPreviewPlaying = liveState.isPlaying
    val activeIdx = liveState.activeSectionIndex.coerceIn(0, (plan.sections.lastIndex).coerceAtLeast(0))
    val playheadProgress = if (plan.sections.isEmpty()) 0f else (activeIdx.toFloat() / plan.sections.size.toFloat())

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OrngCard(containerColor = tokens.palette.surface) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("MASHUP STUDIO", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp)
                    Text("Dual-Deck Live Mixer", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontWeight = FontWeight.Black, fontSize = 20.sp)
                    Text(
                        if (liveState.isLoading) liveState.loadingLabel else "Real dual-deck BPM & key lock with equal-power crossfader.",
                        color = tokens.palette.inkMuted,
                        fontSize = 11.5.sp,
                    )
                }
            }
        }

        // Deck Chooser + 6 Styles
        OrngCard(containerColor = tokens.palette.surface) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("SELECT TWO TRACKS", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BrutalMechanicalButton(
                            onClick = {
                                val old = trackAIndex
                                trackAIndex = trackBIndex
                                trackBIndex = old
                                rebuild()
                            },
                            containerColor = tokens.palette.surface2,
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 6.dp),
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = "Swap", tint = tokens.palette.ink, modifier = Modifier.size(16.dp))
                        }
                        BrutalMechanicalButton(
                            onClick = {
                                trackAIndex = (trackAIndex + 1) % catalog.size
                                trackBIndex = (trackAIndex + 2) % catalog.size
                                rebuild()
                            },
                            containerColor = tokens.palette.surface2,
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 6.dp),
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = "Pair", tint = tokens.palette.ink, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(
                        Triple("DECK A", plan.trackA, true),
                        Triple("DECK B", plan.trackB, false),
                    ).forEach { (lbl, tr, isA) ->
                        OrngCard(
                            containerColor = tokens.palette.surface2,
                            onClick = {
                                if (isA) {
                                    val next = (trackAIndex + 1) % catalog.size
                                    trackAIndex = if (next == trackBIndex) (next + 1) % catalog.size else next
                                } else {
                                    val next = (trackBIndex + 1) % catalog.size
                                    trackBIndex = if (next == trackAIndex) (next + 1) % catalog.size else next
                                }
                                rebuild()
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(if (isA) tokens.palette.accent else tokens.palette.surface)
                                        .border(1.2.dp, tokens.palette.borderColor, RoundedCornerShape(5.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    Text("$lbl · ${tr.bpm} BPM", color = if (isA) tokens.palette.onAccent else tokens.palette.ink, fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.5.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                }
                                Text(tr.title, color = tokens.palette.ink, fontWeight = FontWeight.Black, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                Text(tr.artist, color = tokens.palette.inkMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                            }
                        }
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    MashupStylePreset.entries.forEach { preset ->
                        val active = selectedStyle == preset
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) tokens.palette.accent else tokens.palette.surface2)
                                .border(1.5.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                                .clickable {
                                    selectedStyle = preset
                                    rebuild(style = preset)
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(preset.title, color = if (active) tokens.palette.onAccent else tokens.palette.ink, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // Live Dual-Deck Crossfader & Real Transport
        OrngCard(containerColor = tokens.palette.surface) {
            val cur = plan.sections.getOrNull(activeIdx)
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${plan.targetBpm} BPM · PITCH ${if (plan.trackBPitchShiftSemitones >= 0) "+" else ""}${plan.trackBPitchShiftSemitones} ST · ${plan.harmonicCompatibilityPercent}% MATCH",
                            color = tokens.palette.accent,
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp,
                        )
                        Text(
                            text = cur?.let { "${it.label}: ${it.vocalSource.label} + ${it.beatSource.label}" } ?: "",
                            color = tokens.palette.ink,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                    }
                    BrutalMechanicalButton(
                        onClick = { BounzeRealDualDeckMashupPlayer.loadAndTogglePlay(context, plan) },
                        containerColor = tokens.palette.accent,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(if (isPreviewPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null, tint = tokens.palette.onAccent, modifier = Modifier.size(16.dp))
                            Text(if (liveState.isLoading) "LOADING" else if (isPreviewPlaying) "PAUSE" else "PLAY MIX", color = tokens.palette.onAccent, fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.5.sp)
                        }
                    }
                }

                Text("CROSSFADER (DECK A <-> DECK B)", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold, fontSize = 9.5.sp)
                Slider(value = liveState.crossfade, onValueChange = { BounzeRealDualDeckMashupPlayer.setCrossfade(it) }, valueRange = 0f..1f)

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF12141C))
                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp)),
                ) {
                    val count = plan.sections.size.coerceAtLeast(1)
                    val segW = size.width / count
                    plan.sections.forEachIndexed { idx, sec ->
                        val x0 = idx * segW
                        val vocCol = when (sec.vocalSource) {
                            MashupVocalSource.VOCAL_A -> Color(0xFFCCFF00)
                            MashupVocalSource.VOCAL_B -> Color(0xFFFF9DE2)
                            MashupVocalSource.DUAL_AB -> Color(0xFF7CD4FF)
                            MashupVocalSource.HARMONY_CHORUS -> Color(0xFF00F5D4)
                            MashupVocalSource.CALL_RESPONSE -> Color(0xFFFFD84D)
                            MashupVocalSource.INSTRUMENTAL -> Color(0xFF475066)
                        }
                        val beatCol = when (sec.beatSource) {
                            MashupBeatSource.BEAT_A -> Color(0xFF8CFF9B)
                            MashupBeatSource.BEAT_B -> Color(0xFFC7B8FF)
                            MashupBeatSource.HYBRID_AB -> Color(0xFFFFB58A)
                            MashupBeatSource.DRUMS_A_CHORDS_B -> Color(0xFFFDE047)
                            MashupBeatSource.BASS_B_GUITAR_A -> Color(0xFFFB7185)
                            MashupBeatSource.FILTERED_B -> Color(0xFF5EEAD4)
                            MashupBeatSource.DRUM_BREAK -> Color(0xFFFF6B6B)
                        }
                        drawRoundRect(vocCol, Offset(x0 + 3f, 8f), Size((segW - 6f).coerceAtLeast(4f), size.height * 0.36f), CornerRadius(5f, 5f))
                        drawRoundRect(beatCol, Offset(x0 + 3f, size.height * 0.52f), Size((segW - 6f).coerceAtLeast(4f), size.height * 0.36f), CornerRadius(5f, 5f))
                    }
                    val px = playheadProgress * size.width
                    drawLine(Color.White, Offset(px, 0f), Offset(px, size.height), 4f)
                }

                if (!cur?.exchangeLine.isNullOrBlank()) {
                    Text("LIVE: ${cur?.exchangeLine.orEmpty()}", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 10.5.sp)
                }

                Text("MASTER BPM: ${plan.targetBpm}", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
                Slider(value = plan.targetBpm.toFloat(), onValueChange = { plan = plan.copy(targetBpm = it.roundToInt()) }, valueRange = 70f..170f)
                Text("TRACK B PITCH: ${if (plan.trackBPitchShiftSemitones >= 0) "+" else ""}${plan.trackBPitchShiftSemitones} ST", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
                Slider(value = plan.trackBPitchShiftSemitones.toFloat(), onValueChange = { plan = plan.copy(trackBPitchShiftSemitones = it.roundToInt()) }, valueRange = -6f..6f, steps = 11)
            }
        }

        // Editable Section Cards
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("CUSTOMIZE PARTS (${plan.sections.size})", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 11.sp)
            BrutalMechanicalButton(
                onClick = {
                    val added = MashupSectionBlock(
                        id = "custom_${System.currentTimeMillis()}",
                        label = "Custom Part ${plan.sections.size + 1}",
                        bars = 8,
                        vocalSource = MashupVocalSource.CALL_RESPONSE,
                        beatSource = MashupBeatSource.HYBRID_AB,
                        exchangeLine = "Custom A <-> B exchange",
                    )
                    plan = plan.copy(sections = plan.sections + added)
                    selectedSectionId = added.id
                },
                containerColor = Color(0xFF8CFF9B),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(14.dp))
                    Text("ADD PART", color = Color(0xFF111111), fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp)
                }
            }
        }

        plan.sections.forEachIndexed { index, sec ->
            val expanded = selectedSectionId == sec.id
            OrngCard(
                containerColor = tokens.palette.surface,
                onClick = { selectedSectionId = if (expanded) null else sec.id },
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${index + 1}. ${sec.label} (${sec.bars} bars)", color = tokens.palette.ink, fontWeight = FontWeight.Black, fontSize = 13.5.sp)
                            Text("${sec.vocalSource.label} + ${sec.beatSource.label}", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 10.sp)
                        }
                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(18.dp))
                    }
                    if (expanded) {
                        fun update(fn: (MashupSectionBlock) -> MashupSectionBlock) {
                            plan = plan.copy(sections = plan.sections.map { if (it.id == sec.id) fn(it) else it })
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            MashupVocalSource.entries.forEach { vs ->
                                val sel = sec.vocalSource == vs
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(if (sel) Color(0xFFCCFF00) else tokens.palette.surface2)
                                        .border(1.5.dp, Color(0xFF111111), RoundedCornerShape(7.dp))
                                        .clickable { update { it.copy(vocalSource = vs) } }
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                ) {
                                    Text(vs.label, color = if (sel) Color(0xFF111111) else tokens.palette.ink, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                }
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            MashupBeatSource.entries.forEach { bs ->
                                val sel = sec.beatSource == bs
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(if (sel) Color(0xFFFF9DE2) else tokens.palette.surface2)
                                        .border(1.5.dp, Color(0xFF111111), RoundedCornerShape(7.dp))
                                        .clickable { update { it.copy(beatSource = bs) } }
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                ) {
                                    Text(bs.label, color = if (sel) Color(0xFF111111) else tokens.palette.ink, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (index > 0) {
                                BrutalMechanicalButton(
                                    onClick = {
                                        val list = plan.sections.toMutableList()
                                        val m = list.removeAt(index)
                                        list.add(index - 1, m)
                                        plan = plan.copy(sections = list)
                                    },
                                    containerColor = tokens.palette.surface2,
                                    contentPadding = PaddingValues(6.dp),
                                ) { Icon(Icons.Rounded.ArrowUpward, contentDescription = "Up", tint = tokens.palette.ink, modifier = Modifier.size(16.dp)) }
                            }
                            if (index < plan.sections.lastIndex) {
                                BrutalMechanicalButton(
                                    onClick = {
                                        val list = plan.sections.toMutableList()
                                        val m = list.removeAt(index)
                                        list.add(index + 1, m)
                                        plan = plan.copy(sections = list)
                                    },
                                    containerColor = tokens.palette.surface2,
                                    contentPadding = PaddingValues(6.dp),
                                ) { Icon(Icons.Rounded.ArrowDownward, contentDescription = "Down", tint = tokens.palette.ink, modifier = Modifier.size(16.dp)) }
                            }
                            Spacer(Modifier.weight(1f))
                            if (plan.sections.size > 2) {
                                BrutalMechanicalButton(
                                    onClick = {
                                        plan = plan.copy(sections = plan.sections.filterNot { it.id == sec.id })
                                        selectedSectionId = null
                                    },
                                    containerColor = Color(0xFFFF6B6B),
                                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 6.dp),
                                ) { Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = Color(0xFF111111), modifier = Modifier.size(16.dp)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Native original-BOUNZE! Sound Lab panel (Live BPM Tapper, 24-Key Camelot Wheel,
 * and Physical Collector Vault) mounted inside DspAndToolsScreen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BounzeSoundLabToolsPanel() {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current

    var tapTimestamps by remember { mutableStateOf<List<Long>>(emptyList()) }
    val (detectedBpm, tapStability) = remember(tapTimestamps) {
        BounzeSoundLabToolsEngine.computeTapBpm(tapTimestamps)
    }
    var selectedCamelotCode by remember { mutableStateOf("8A") }
    val selectedCamelot = remember(selectedCamelotCode) {
        BounzeSoundLabToolsEngine.camelotWheel.firstOrNull { it.code == selectedCamelotCode }
            ?: BounzeSoundLabToolsEngine.camelotWheel.first()
    }
    var vaultItems by remember { mutableStateOf(BounzeSoundLabToolsEngine.loadVault(context)) }
    var newTitle by remember { mutableStateOf("") }
    var newArtist by remember { mutableStateOf("") }
    var newFormat by remember { mutableStateOf("Vinyl LP") }
    var newNote by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Live BPM Tapper
        OrngCard(containerColor = Color(0xFF5EEAD4)) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("LIVE BPM TAPPER", color = Color(0xFF111111), fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp)
                        Text(
                            text = if (detectedBpm > 0) "$detectedBpm BPM" else "TAP THE BEAT",
                            color = Color(0xFF111111),
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 26.sp,
                        )
                        if (detectedBpm > 0) {
                            Text("Half: ${detectedBpm / 2} | Double: ${detectedBpm * 2} | Lock: $tapStability%", color = Color(0xFF1E222B), fontFamily = tokens.monoFont, fontSize = 10.sp)
                        }
                    }
                    if (tapTimestamps.isNotEmpty()) {
                        BrutalMechanicalButton(onClick = { tapTimestamps = emptyList() }, containerColor = Color.White, contentPadding = PaddingValues(8.dp)) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reset", tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                        }
                    }
                }
                BrutalMechanicalButton(
                    onClick = {
                        val now = System.currentTimeMillis()
                        val prev = tapTimestamps.lastOrNull()
                        tapTimestamps = if (prev != null && now - prev > 2600L) listOf(now) else (tapTimestamps + now).takeLast(16)
                    },
                    containerColor = Color(0xFF111111),
                    contentPadding = PaddingValues(vertical = 18.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(20.dp))
                        Text("TAP ON BEAT (${tapTimestamps.size})", color = Color(0xFFCCFF00), fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 12.sp)
                    }
                }
            }
        }

        // 24-Key Camelot Harmonic Wheel
        OrngCard(containerColor = tokens.palette.surface) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("24-KEY CAMELOT HARMONIC WHEEL", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 11.sp)
                Text("Key: ${selectedCamelot.code} (${selectedCamelot.musicalName})", color = tokens.palette.accent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    selectedCamelot.compatibleNeighbors().forEach { (role, code) ->
                        val spec = BounzeSoundLabToolsEngine.camelotWheel.firstOrNull { it.code == code }
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(spec?.accentHex ?: 0xFFCCFF00))
                                .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                .clickable { selectedCamelotCode = code }
                                .padding(horizontal = 9.dp, vertical = 6.dp),
                        ) {
                            Text(role, color = Color(0xFF111111), fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.5.sp)
                            Text("$code | ${spec?.musicalName.orEmpty()}", color = Color(0xFF111111), fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BounzeSoundLabToolsEngine.camelotWheel.forEach { ks ->
                        val sel = ks.code == selectedCamelotCode
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (sel) Color(ks.accentHex) else tokens.palette.surface2)
                                .border(1.5.dp, Color(0xFF111111), RoundedCornerShape(7.dp))
                                .clickable { selectedCamelotCode = ks.code }
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                        ) {
                            Text(ks.code, color = if (sel) Color(0xFF111111) else tokens.palette.ink, fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.5.sp)
                        }
                    }
                }
            }
        }

        // Physical Collector Vault
        OrngCard(containerColor = tokens.palette.surface) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("PHYSICAL COLLECTOR VAULT", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 11.sp)
                OutlinedTextField(value = newTitle, onValueChange = { newTitle = it }, label = { Text("Release Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = newArtist, onValueChange = { newArtist = it }, label = { Text("Artist") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = newNote, onValueChange = { newNote = it }, label = { Text("Pressing / Edition Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf("Vinyl LP", "Cassette", "CD", "MiniDisc").forEach { fmt ->
                        val sel = newFormat == fmt
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (sel) Color(0xFFFFD84D) else tokens.palette.surface2)
                                .border(1.5.dp, Color(0xFF111111), RoundedCornerShape(7.dp))
                                .clickable { newFormat = fmt }
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                        ) {
                            Text(fmt, color = if (sel) Color(0xFF111111) else tokens.palette.ink, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }
                BrutalMechanicalButton(
                    onClick = {
                        if (newTitle.isNotBlank()) {
                            val entry = CollectorVaultItem(
                                id = "vault_${System.currentTimeMillis()}",
                                title = newTitle.trim(),
                                artist = newArtist.trim().ifBlank { "Various Artists" },
                                format = newFormat,
                                pressingNote = newNote.trim().ifBlank { "First Pressing" },
                                catalogCode = "BNZ-${newFormat.take(2).uppercase()}-${(vaultItems.size + 1).toString().padStart(3, '0')}",
                            )
                            val updated = listOf(entry) + vaultItems
                            vaultItems = updated
                            BounzeSoundLabToolsEngine.saveVault(context, updated)
                            newTitle = ""
                            newArtist = ""
                            newNote = ""
                        }
                    },
                    containerColor = Color(0xFFCCFF00),
                    contentPadding = PaddingValues(vertical = 11.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                        Text("LOG PHYSICAL RELEASE", color = Color(0xFF111111), fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 11.5.sp)
                    }
                }
                vaultItems.forEach { item ->
                    OrngCard(containerColor = tokens.palette.surface2) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Album, contentDescription = null, tint = tokens.palette.accent, modifier = Modifier.size(24.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${item.format.uppercase()} | ${item.catalogCode}", color = tokens.palette.accent, fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp)
                                    Text(item.title, color = tokens.palette.ink, fontWeight = FontWeight.Black, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                    Text("${item.artist} | ${item.pressingNote}", color = tokens.palette.inkMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFFFD84D), modifier = Modifier.size(16.dp))
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Delete",
                                    tint = tokens.palette.inkMuted,
                                    modifier = Modifier.size(19.dp).clickable {
                                        val updated = vaultItems.filterNot { it.id == item.id }
                                        vaultItems = updated
                                        BounzeSoundLabToolsEngine.saveVault(context, updated)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
