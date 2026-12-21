package com.example.orng.ui.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.audio.BounzeMashupStudioEngine
import com.example.orng.audio.MashupBeatSource
import com.example.orng.audio.MashupCandidateTrack
import com.example.orng.audio.MashupPlan
import com.example.orng.audio.MashupSectionBlock
import com.example.orng.audio.MashupStylePreset
import com.example.orng.audio.MashupTransitionCurve
import com.example.orng.audio.MashupVocalSource
import com.example.orng.data.TrackEntity
import com.example.orng.ui.BounzeFullBleedDialog
import com.example.ui.theme.LocalOrngTokens
import java.util.Locale

/**
 * Full Interactive Two-Song Auto-Mashup Arrangement & Stem-Routing Workstation for BOUNZE!.
 *
 * Lets users pick ANY two songs from their library (or curated studio decks), compute automatic
 * Camelot harmonic key shift & BPM lock across 8 arrangement presets, inspect the live vocal/beat
 * stem timeline, and directly customize any section block's vocal source, instrumental bed, bar count,
 * transition curve, mix balance, and block order.
 */
@Composable
fun BounzeInteractiveMashupWorkstationDialog(
    libraryTracks: List<TrackEntity>,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalOrngTokens.current

    val candidatePool = remember(libraryTracks) {
        val fromLib = libraryTracks.take(40).mapIndexed { idx, t ->
            val keys = listOf("8A", "9A", "8B", "7A", "10B", "6A", "11A", "5B")
            val accents = listOf(0xFFCCFF00L, 0xFFFF9DE2L, 0xFF7CD4FFL, 0xFFFFD84DL, 0xFFC7B8FFL, 0xFF8CFF9BL)
            MashupCandidateTrack(
                id = t.id,
                title = t.title.ifBlank { "Track ${idx + 1}" },
                artist = t.artist.ifBlank { "Unknown Artist" },
                bpm = t.bpm.takeIf { it in 65..195 } ?: (110 + (idx * 7) % 32),
                camelotKey = keys[idx % keys.size],
                durationSec = (t.durationMs / 1000L).toInt().coerceIn(90, 360),
                hookLyricA = "${t.title} lead chorus phrase",
                hookLyricB = "${t.artist} signature hook echo",
                accentHex = accents[idx % accents.size],
            )
        }
        (fromLib + BounzeMashupStudioEngine.studioSampleDeck).distinctBy { it.id }
    }

    var trackAIdx by remember { mutableIntStateOf(0) }
    var trackBIdx by remember { mutableIntStateOf(if (candidatePool.size > 1) 1 else 0) }
    var activePreset by remember { mutableStateOf(MashupStylePreset.ROCK_SYNTH_ANTHEM) }
    var plan by remember(trackAIdx, trackBIdx, activePreset) {
        val a = candidatePool[trackAIdx.coerceIn(candidatePool.indices)]
        val b = candidatePool[trackBIdx.coerceIn(candidatePool.indices)]
        mutableStateOf(BounzeMashupStudioEngine.generateAutoMashup(a, b, activePreset))
    }
    var expandedSectionId by remember { mutableStateOf<String?>(null) }

    fun updateSection(index: Int, transform: (MashupSectionBlock) -> MashupSectionBlock) {
        val list = plan.sections.toMutableList()
        if (index !in list.indices) return
        list[index] = transform(list[index])
        plan = plan.copy(sections = list)
    }

    fun moveSection(index: Int, delta: Int) {
        val target = index + delta
        val list = plan.sections.toMutableList()
        if (index !in list.indices || target !in list.indices) return
        val item = list.removeAt(index)
        list.add(target, item)
        plan = plan.copy(sections = list)
    }

    fun removeSection(index: Int) {
        if (plan.sections.size <= 2) {
            onShowToast("Keep at least 2 sections in a mashup arrangement")
            return
        }
        val list = plan.sections.toMutableList()
        list.removeAt(index)
        plan = plan.copy(sections = list)
    }

    fun appendCustomSection() {
        val nextNum = plan.sections.size + 1
        val newBlock = MashupSectionBlock(
            id = "custom_${System.currentTimeMillis()}",
            label = "Custom Drop $nextNum",
            bars = 8,
            vocalSource = MashupVocalSource.CALL_RESPONSE,
            beatSource = MashupBeatSource.HYBRID_AB,
            vocalMixRatio = 0.88f,
            beatMixRatio = 0.90f,
            trackACueSec = (nextNum * 18) % 120,
            trackBCueSec = (nextNum * 16) % 120,
            transition = MashupTransitionCurve.ECHO_TAIL_BLEND,
            exchangeLine = "Custom vocal-instrumental hybrid bridge",
        )
        plan = plan.copy(sections = plan.sections + newBlock)
        expandedSectionId = newBlock.id
    }

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = !tokens.palette.isDark) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.palette.bg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            // Top Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    Text("BOUNZE! AUTO-MASHUP WORKSTATION", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                    Text("Dual-Stem Harmonic Mixer", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 21.sp, fontWeight = FontWeight.Black)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(tokens.palette.surface)
                        .border(2.dp, tokens.palette.borderColor, CircleShape)
                        .clickable(onClick = onDismiss),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.palette.ink)
                }
            }

            Spacer(Modifier.height(10.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                // Deck A & Deck B Selector Row
                item(key = "decks") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        MashupDeckPickerTile(
                            deckTag = "DECK A",
                            track = plan.trackA,
                            accent = Color(0xFFCCFF00),
                            onCycle = { trackAIdx = (trackAIdx + 1) % candidatePool.size },
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFF9DE2))
                                .border(2.dp, Color(0xFF111114), CircleShape)
                                .clickable {
                                    val tmp = trackAIdx
                                    trackAIdx = trackBIdx
                                    trackBIdx = tmp
                                },
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = "Swap Decks", tint = Color(0xFF111114), modifier = Modifier.size(19.dp))
                        }
                        MashupDeckPickerTile(
                            deckTag = "DECK B",
                            track = plan.trackB,
                            accent = Color(0xFF7CD4FF),
                            onCycle = { trackBIdx = (trackBIdx + 1) % candidatePool.size },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Harmonic Match & BPM Lock Summary Strip
                item(key = "harmonic_bar") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF141724))
                            .border(2.dp, Color(0xFFCCFF00), RoundedCornerShape(14.dp))
                            .padding(12.dp),
                    ) {
                        MashupStatPill("MATCH", "${plan.harmonicCompatibilityPercent}%", Color(0xFFCCFF00), Modifier.weight(1f))
                        MashupStatPill("LOCK BPM", "${plan.targetBpm}", Color(0xFF7CD4FF), Modifier.weight(1f))
                        val shiftTxt = if (plan.trackBPitchShiftSemitones >= 0) "+${plan.trackBPitchShiftSemitones} st" else "${plan.trackBPitchShiftSemitones} st"
                        MashupStatPill("KEY SHIFT", shiftTxt, Color(0xFFFF9DE2), Modifier.weight(1f))
                        val mins = plan.totalDurationSec / 60
                        val secs = plan.totalDurationSec % 60
                        MashupStatPill("LENGTH", String.format(Locale.US, "%d:%02d", mins, secs), Color(0xFFFFD84D), Modifier.weight(1f))
                    }
                }

                // 8 Arrangement Style Presets
                item(key = "presets") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("MASHUP ARRANGEMENT PRESET", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                            MashupStylePreset.values().forEach { preset ->
                                val active = activePreset == preset
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) Color(0xFFCCFF00) else tokens.palette.surface)
                                        .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                        .clickable { activePreset = preset }
                                        .padding(horizontal = 11.dp, vertical = 7.dp),
                                ) {
                                    Text(preset.title, color = if (active) Color(0xFF111114) else tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 12.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                        Text(activePreset.tagline, color = tokens.palette.inkMuted, fontSize = 11.5.sp)
                    }
                }

                // Master Vocal Isolation & Sub-Bass Glue Sliders
                item(key = "master_dials") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(tokens.palette.surface)
                            .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                            .padding(12.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("VOCAL STEM ISOLATION", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                            Text("${(plan.vocalIsolationStrength * 100).toInt()}%", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        }
                        Slider(
                            value = plan.vocalIsolationStrength,
                            onValueChange = { plan = plan.copy(vocalIsolationStrength = it) },
                            valueRange = 0.35f..1.0f,
                            colors = SliderDefaults.colors(thumbColor = Color(0xFFCCFF00), activeTrackColor = Color(0xFFCCFF00)),
                        )
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("SUB-BASS GLUE & TAPE SATURATION", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                            Text("${(plan.subBassGlue * 100).toInt()}%", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        }
                        Slider(
                            value = plan.subBassGlue,
                            onValueChange = { plan = plan.copy(subBassGlue = it) },
                            valueRange = 0.10f..1.0f,
                            colors = SliderDefaults.colors(thumbColor = Color(0xFFFF9DE2), activeTrackColor = Color(0xFFFF9DE2)),
                        )
                    }
                }

                // Timeline Header + Add Section Button
                item(key = "timeline_hdr") {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("EDITABLE STEM TIMELINE (${plan.sections.size} BLOCKS)", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF7CD4FF))
                                .border(1.4.dp, Color(0xFF111114), RoundedCornerShape(8.dp))
                                .clickable { appendCustomSection() }
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = Color(0xFF111114), modifier = Modifier.size(14.dp))
                            Text("ADD BLOCK", color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }

                // Interactive Section Blocks
                itemsIndexed(plan.sections, key = { _, s -> s.id }) { idx, sec ->
                    val expanded = expandedSectionId == sec.id
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(tokens.palette.surface)
                            .border(if (expanded) 2.4.dp else 1.6.dp, if (expanded) Color(0xFFCCFF00) else tokens.palette.borderColor, RoundedCornerShape(14.dp))
                            .clickable { expandedSectionId = if (expanded) null else sec.id }
                            .padding(12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("0${idx + 1}  ${sec.label}", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 14.sp, fontWeight = FontWeight.Black)
                                Text(
                                    text = "${sec.vocalSource.label}  +  ${sec.beatSource.label}  |  ${sec.bars} BARS",
                                    color = tokens.palette.inkMuted,
                                    fontFamily = tokens.monoFont,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(Modifier.size(28.dp).clip(CircleShape).background(tokens.palette.surface2).clickable { moveSection(idx, -1) }, contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move Up", tint = tokens.palette.ink, modifier = Modifier.size(15.dp))
                                }
                                Box(Modifier.size(28.dp).clip(CircleShape).background(tokens.palette.surface2).clickable { moveSection(idx, 1) }, contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move Down", tint = tokens.palette.ink, modifier = Modifier.size(15.dp))
                                }
                                Box(Modifier.size(28.dp).clip(CircleShape).background(Color(0xFFFF9DE2)).clickable { removeSection(idx) }, contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = Color(0xFF111114), modifier = Modifier.size(15.dp))
                                }
                            }
                        }

                        if (sec.exchangeLine.isNotBlank()) {
                            Text(sec.exchangeLine, color = tokens.palette.inkMuted, fontSize = 11.5.sp)
                        }

                        if (expanded) {
                            // Vocal Source Selector
                            Text("VOCAL DECK", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black)
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                                MashupVocalSource.values().forEach { v ->
                                    val on = sec.vocalSource == v
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(if (on) Color(0xFFCCFF00) else tokens.palette.surface2)
                                            .border(1.2.dp, tokens.palette.borderColor, RoundedCornerShape(7.dp))
                                            .clickable { updateSection(idx) { it.copy(vocalSource = v) } }
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                    ) {
                                        Text(v.label, color = if (on) Color(0xFF111114) else tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black)
                                    }
                                }
                            }

                            // Beat Source Selector
                            Text("INSTRUMENTAL / BEAT DECK", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black)
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                                MashupBeatSource.values().forEach { b ->
                                    val on = sec.beatSource == b
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(if (on) Color(0xFF7CD4FF) else tokens.palette.surface2)
                                            .border(1.2.dp, tokens.palette.borderColor, RoundedCornerShape(7.dp))
                                            .clickable { updateSection(idx) { it.copy(beatSource = b) } }
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                    ) {
                                        Text(b.label, color = if (on) Color(0xFF111114) else tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black)
                                    }
                                }
                            }

                            // Bar Count + Transition Curve
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                listOf(4, 8, 12, 16).forEach { bars ->
                                    val on = sec.bars == bars
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(if (on) Color(0xFFFFD84D) else tokens.palette.surface2)
                                            .border(1.2.dp, tokens.palette.borderColor, RoundedCornerShape(7.dp))
                                            .clickable { updateSection(idx) { it.copy(bars = bars) } }
                                            .padding(horizontal = 9.dp, vertical = 5.dp),
                                    ) {
                                        Text("${bars}B", color = if (on) Color(0xFF111114) else tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black)
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(Color(0xFFFF9DE2))
                                        .border(1.2.dp, Color(0xFF111114), RoundedCornerShape(7.dp))
                                        .clickable {
                                            val allT = MashupTransitionCurve.values()
                                            val nextT = allT[(allT.indexOf(sec.transition) + 1) % allT.size]
                                            updateSection(idx) { it.copy(transition = nextT) }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                ) {
                                    Text(sec.transition.label, color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Bottom Action Bar
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFCCFF00))
                        .border(2.2.dp, Color(0xFF111114), RoundedCornerShape(14.dp))
                        .clickable {
                            onShowToast("Auto-Mashup locked: ${plan.trackA.title} x ${plan.trackB.title} (${plan.targetBpm} BPM, ${plan.harmonicCompatibilityPercent}% match)")
                        },
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = Color(0xFF111114))
                    Text("LOCK & PREVIEW MIX", color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 11.5.sp, fontWeight = FontWeight.Black)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                    modifier = Modifier
                        .weight(0.68f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF7CD4FF))
                        .border(2.2.dp, Color(0xFF111114), RoundedCornerShape(14.dp))
                        .clickable {
                            plan = BounzeMashupStudioEngine.generateAutoMashup(plan.trackA, plan.trackB, activePreset)
                            onShowToast("Regenerated ${activePreset.title} arrangement")
                        },
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFF111114), modifier = Modifier.size(17.dp))
                    Text("AUTO REMIX", color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
private fun MashupDeckPickerTile(
    deckTag: String,
    track: MashupCandidateTrack,
    accent: Color,
    onCycle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.palette.surface)
            .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onCycle)
            .padding(10.dp),
    ) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(accent)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(deckTag, color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
            }
            Text("${track.bpm} / ${track.camelotKey}", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
        }
        Text(track.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 13.5.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("Tap to switch: ${track.artist}", color = tokens.palette.inkMuted, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun MashupStatPill(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    val tokens = LocalOrngTokens.current
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Text(label, color = Color(0xFF94A3B8), fontFamily = tokens.monoFont, fontSize = 8.sp, fontWeight = FontWeight.Black)
        Text(value, color = color, fontFamily = tokens.monoFont, fontSize = 13.sp, fontWeight = FontWeight.Black)
    }
}
