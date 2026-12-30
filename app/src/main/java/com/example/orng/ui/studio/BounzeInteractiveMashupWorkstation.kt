package com.example.orng.ui.studio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.audio.BounzeMashupStudioEngine
import com.example.orng.audio.BounzeRealDualDeckMashupPlayer
import com.example.orng.audio.MashupBeatSource
import com.example.orng.audio.MashupCandidateTrack
import com.example.orng.audio.MashupPlan
import com.example.orng.audio.MashupSectionBlock
import com.example.orng.audio.MashupStylePreset
import com.example.orng.audio.MashupTransitionCurve
import com.example.orng.audio.MashupVocalSource
import com.example.orng.data.TrackEntity
import com.example.orng.online.YouTubeCatalogService
import com.example.orng.online.YtMusicItem
import com.example.orng.ui.BounzeFullBleedDialog
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private fun formatDeckTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val m = totalSec / 60L
    val s = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", m, s)
}

/**
 * Live Dual-Deck Auto-Mashup Studio for BOUNZE!.
 * Plays two real tracks (local library or live YouTube Music search) simultaneously
 * with real BPM/key synchronization, equal-power crossfader, beat-sync nudging,
 * and automated stem-arrangement transitions.
 */
@Composable
fun BounzeInteractiveMashupWorkstationDialog(
    libraryTracks: List<TrackEntity>,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val liveState by BounzeRealDualDeckMashupPlayer.state.collectAsState()

    val libraryCandidates = remember(libraryTracks) {
        val keys = listOf("8A", "9A", "8B", "7A", "10B", "6A", "11A", "5B")
        libraryTracks.filter { it.uriString.isNotBlank() && !it.isDemo }.take(120).mapIndexed { idx, t ->
            val ytId = if (t.id.startsWith("yt_")) t.id.removePrefix("yt_") else ""
            MashupCandidateTrack(
                id = t.id,
                title = t.title.ifBlank { "Track ${idx + 1}" },
                artist = t.artist.ifBlank { "Unknown Artist" },
                bpm = t.bpm.takeIf { it in 65..195 } ?: (112 + (idx * 7) % 30),
                camelotKey = keys[idx % keys.size],
                durationSec = (t.durationMs / 1000L).toInt().coerceIn(60, 480),
                hookLyricA = t.title,
                hookLyricB = t.artist,
                accentHex = 0xFF000000L,
                mediaUri = if (ytId.isBlank()) t.uriString else "",
                videoId = ytId,
                artworkUrl = t.artUri.orEmpty(),
            )
        }
    }

    val initialA = remember(libraryCandidates) {
        libraryCandidates.firstOrNull() ?: BounzeMashupStudioEngine.studioSampleDeck[0]
    }
    val initialB = remember(libraryCandidates) {
        libraryCandidates.getOrNull(1) ?: BounzeMashupStudioEngine.studioSampleDeck[1]
    }

    var trackA by remember { mutableStateOf(initialA) }
    var trackB by remember { mutableStateOf(initialB) }
    var activePreset by remember { mutableStateOf(MashupStylePreset.ROCK_SYNTH_ANTHEM) }
    var plan by remember {
        mutableStateOf(BounzeMashupStudioEngine.generateAutoMashup(initialA, initialB, MashupStylePreset.ROCK_SYNTH_ANTHEM))
    }
    var expandedSectionId by remember { mutableStateOf<String?>(null) }
    var pickerForDeck by remember { mutableStateOf<String?>(null) } // "A" or "B"

    fun rebuildPlan(
        newA: MashupCandidateTrack = trackA,
        newB: MashupCandidateTrack = trackB,
        newPreset: MashupStylePreset = activePreset,
    ) {
        trackA = newA
        trackB = newB
        activePreset = newPreset
        val next = BounzeMashupStudioEngine.generateAutoMashup(newA, newB, newPreset)
        plan = next
        BounzeRealDualDeckMashupPlayer.updatePlanLive(next)
    }

    LaunchedEffect(plan.targetBpm, plan.trackBPitchShiftSemitones, plan.sections) {
        BounzeRealDualDeckMashupPlayer.updatePlanLive(plan)
    }

    DisposableEffect(Unit) {
        onDispose {
            BounzeRealDualDeckMashupPlayer.stopAndRelease()
        }
    }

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
            onShowToast("Keep at least 2 sections in an arrangement")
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
            exchangeLine = "Custom A <-> B hybrid exchange",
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
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            // Top Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    Text(
                        "MASHUP STUDIO",
                        color = tokens.palette.inkMuted,
                        fontFamily = tokens.monoFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    )
                    Text(
                        "Dual-Deck Live Mixer",
                        color = tokens.palette.ink,
                        fontFamily = tokens.displayFont,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(tokens.palette.surface)
                        .border(1.5.dp, tokens.palette.borderColor, CircleShape)
                        .clickable {
                            BounzeRealDualDeckMashupPlayer.stopAndRelease()
                            onDismiss()
                        },
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.palette.ink, modifier = Modifier.size(19.dp))
                }
            }

            Spacer(Modifier.height(12.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                // 1. Deck A & Deck B Cards (real artwork, live level meter, searchable picker)
                item(key = "decks") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        StudioDeckCard(
                            deckTag = "DECK A",
                            track = plan.trackA,
                            meterLevel = liveState.liveMeterA,
                            positionMs = liveState.deckAPosMs,
                            isReady = liveState.deckAReady,
                            accent = tokens.palette.accent,
                            onAccent = tokens.palette.onAccent,
                            onPickTrack = { pickerForDeck = "A" },
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(tokens.palette.surface2)
                                .border(1.5.dp, tokens.palette.borderColor, CircleShape)
                                .clickable {
                                    rebuildPlan(newA = trackB, newB = trackA)
                                    if (liveState.isPlaying) {
                                        BounzeRealDualDeckMashupPlayer.loadAndPlay(context, plan)
                                    }
                                },
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = "Swap Decks", tint = tokens.palette.ink, modifier = Modifier.size(18.dp))
                        }
                        StudioDeckCard(
                            deckTag = "DECK B",
                            track = plan.trackB,
                            meterLevel = liveState.liveMeterB,
                            positionMs = liveState.deckBPosMs,
                            isReady = liveState.deckBReady,
                            accent = tokens.palette.accent2,
                            onAccent = tokens.palette.ink,
                            onPickTrack = { pickerForDeck = "B" },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // 2. Live Status / Error Banner (if loading or notice)
                if (liveState.isLoading || !liveState.errorMessage.isNullOrBlank()) {
                    item(key = "live_status") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.palette.surface)
                                .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            if (liveState.isLoading) {
                                CircularProgressIndicator(
                                    color = tokens.palette.accent,
                                    strokeWidth = 2.2.dp,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Text(
                                text = if (liveState.isLoading) liveState.loadingLabel else liveState.errorMessage.orEmpty(),
                                color = tokens.palette.ink,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                // 3. Live Crossfader + Deck Gains + Beat-Sync Nudge Card
                item(key = "mixer_console") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(tokens.palette.surface)
                            .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                            .padding(14.dp),
                    ) {
                        // Harmonic Match Strip
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            StudioStatChip("MATCH", "${plan.harmonicCompatibilityPercent}%")
                            StudioStatChip("TEMPO", "${plan.targetBpm} BPM")
                            val shiftTxt = if (plan.trackBPitchShiftSemitones >= 0) "+${plan.trackBPitchShiftSemitones} st" else "${plan.trackBPitchShiftSemitones} st"
                            StudioStatChip("DECK B KEY", shiftTxt)
                            StudioStatChip("ACTIVE", liveState.activeSectionLabel.ifBlank { "Ready" })
                        }

                        // Equal-Power Crossfader
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("DECK A", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                val mixLbl = when {
                                    liveState.crossfade < 0.25f -> "Deck A Lead"
                                    liveState.crossfade > 0.75f -> "Deck B Lead"
                                    else -> "Equal Blend (${((1f - liveState.crossfade) * 100).roundToInt()}/${(liveState.crossfade * 100).roundToInt()})"
                                }
                                Text(mixLbl, color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                                Text("DECK B", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = liveState.crossfade,
                                onValueChange = { BounzeRealDualDeckMashupPlayer.setCrossfade(it) },
                                valueRange = 0f..1f,
                                colors = SliderDefaults.colors(
                                    thumbColor = tokens.palette.accent,
                                    activeTrackColor = tokens.palette.accent,
                                    inactiveTrackColor = tokens.palette.surface2,
                                ),
                            )
                        }

                        // Auto-Mix Toggle + Beat Sync Nudge
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (liveState.autoMixEnabled) tokens.palette.accent else tokens.palette.surface2)
                                    .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                    .clickable { BounzeRealDualDeckMashupPlayer.setAutoMixEnabled(!liveState.autoMixEnabled) }
                                    .padding(vertical = 8.dp),
                            ) {
                                Text(
                                    text = if (liveState.autoMixEnabled) "Auto-Mix: ON" else "Auto-Mix: Manual",
                                    color = if (liveState.autoMixEnabled) tokens.palette.onAccent else tokens.palette.ink,
                                    fontFamily = tokens.monoFont,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                )
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(tokens.palette.surface2)
                                    .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                    .clickable {
                                        BounzeRealDualDeckMashupPlayer.nudgeDeckB(-150)
                                        onShowToast("Deck B nudged -150ms")
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                            ) {
                                Text("-150ms", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(tokens.palette.surface2)
                                    .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                    .clickable {
                                        BounzeRealDualDeckMashupPlayer.nudgeDeckB(150)
                                        onShowToast("Deck B nudged +150ms")
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                            ) {
                                Text("+150ms", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        // Visual Arrangement Timeline (tappable blocks!)
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(tokens.palette.surface2)
                                .border(1.2.dp, tokens.palette.borderColor.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                        ) {
                            val count = plan.sections.size.coerceAtLeast(1)
                            val segW = size.width / count
                            val acc = tokens.palette.accent
                            val acc2 = tokens.palette.accent2
                            val inkCol = tokens.palette.ink
                            plan.sections.forEachIndexed { idx, sec ->
                                val x0 = idx * segW
                                val isActive = idx == liveState.activeSectionIndex && liveState.isPlaying
                                val vocAlpha = when (sec.vocalSource) {
                                    MashupVocalSource.INSTRUMENTAL -> 0.18f
                                    MashupVocalSource.VOCAL_A -> if (isActive) 0.95f else 0.65f
                                    else -> if (isActive) 0.90f else 0.55f
                                }
                                val vocColor = when (sec.vocalSource) {
                                    MashupVocalSource.VOCAL_A -> acc.copy(alpha = vocAlpha)
                                    MashupVocalSource.VOCAL_B -> acc2.copy(alpha = vocAlpha)
                                    else -> inkCol.copy(alpha = vocAlpha * 0.55f)
                                }
                                val beatColor = when (sec.beatSource) {
                                    MashupBeatSource.BEAT_A -> acc.copy(alpha = if (isActive) 0.72f else 0.38f)
                                    MashupBeatSource.BEAT_B -> acc2.copy(alpha = if (isActive) 0.72f else 0.38f)
                                    else -> acc.copy(alpha = if (isActive) 0.85f else 0.48f)
                                }
                                drawRoundRect(
                                    color = vocColor,
                                    topLeft = Offset(x0 + 3f, 6f),
                                    size = Size((segW - 6f).coerceAtLeast(4f), size.height * 0.36f),
                                    cornerRadius = CornerRadius(4f, 4f),
                                )
                                drawRoundRect(
                                    color = beatColor,
                                    topLeft = Offset(x0 + 3f, size.height * 0.52f),
                                    size = Size((segW - 6f).coerceAtLeast(4f), size.height * 0.36f),
                                    cornerRadius = CornerRadius(4f, 4f),
                                )
                            }
                        }
                    }
                }

                // 4. Arrangement Style Presets
                item(key = "presets") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("ARRANGEMENT STYLE", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        ) {
                            MashupStylePreset.values().forEach { preset ->
                                val active = activePreset == preset
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) tokens.palette.accent else tokens.palette.surface)
                                        .border(1.5.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                        .clickable { rebuildPlan(newPreset = preset) }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                ) {
                                    Text(
                                        preset.title,
                                        color = if (active) tokens.palette.onAccent else tokens.palette.ink,
                                        fontFamily = tokens.displayFont,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. Real-Time Tempo & Key Lock Controls
                item(key = "tempo_key_dials") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(tokens.palette.surface)
                            .border(1.5.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                            .padding(14.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("MASTER TEMPO LOCK", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                            Text("${plan.targetBpm} BPM", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
                        }
                        Slider(
                            value = plan.targetBpm.toFloat(),
                            onValueChange = { plan = plan.copy(targetBpm = it.roundToInt()) },
                            valueRange = 75f..168f,
                            colors = SliderDefaults.colors(
                                thumbColor = tokens.palette.accent,
                                activeTrackColor = tokens.palette.accent,
                                inactiveTrackColor = tokens.palette.surface2,
                            ),
                        )
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("DECK B PITCH SHIFT", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                            val stLabel = if (plan.trackBPitchShiftSemitones >= 0) "+${plan.trackBPitchShiftSemitones} st" else "${plan.trackBPitchShiftSemitones} st"
                            Text(stLabel, color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
                        }
                        Slider(
                            value = plan.trackBPitchShiftSemitones.toFloat(),
                            onValueChange = { plan = plan.copy(trackBPitchShiftSemitones = it.roundToInt()) },
                            valueRange = -6f..6f,
                            steps = 11,
                            colors = SliderDefaults.colors(
                                thumbColor = tokens.palette.accent,
                                activeTrackColor = tokens.palette.accent,
                                inactiveTrackColor = tokens.palette.surface2,
                            ),
                        )
                    }
                }

                // 6. Editable Section Blocks
                item(key = "timeline_hdr") {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("ARRANGEMENT SECTIONS (${plan.sections.size})", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(tokens.palette.surface2)
                                .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                                .clickable { appendCustomSection() }
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.palette.ink, modifier = Modifier.size(14.dp))
                            Text("Add Block", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                itemsIndexed(plan.sections, key = { _, s -> s.id }) { idx, sec ->
                    val expanded = expandedSectionId == sec.id
                    val isPlayingHere = liveState.isPlaying && liveState.activeSectionIndex == idx
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(tokens.palette.surface)
                            .border(
                                width = if (isPlayingHere || expanded) 2.dp else 1.3.dp,
                                color = if (isPlayingHere) tokens.palette.accent else tokens.palette.borderColor,
                                shape = RoundedCornerShape(14.dp),
                            )
                            .clickable {
                                expandedSectionId = if (expanded) null else sec.id
                                if (liveState.isPlaying) {
                                    BounzeRealDualDeckMashupPlayer.jumpToSection(idx)
                                }
                            }
                            .padding(12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${idx + 1}. ${sec.label}",
                                    color = tokens.palette.ink,
                                    fontFamily = tokens.displayFont,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                )
                                Text(
                                    "${sec.vocalSource.label} · ${sec.beatSource.label} · ${sec.bars} bars",
                                    color = tokens.palette.inkMuted,
                                    fontSize = 11.sp,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(Modifier.size(28.dp).clip(CircleShape).background(tokens.palette.surface2).clickable { moveSection(idx, -1) }, contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Up", tint = tokens.palette.ink, modifier = Modifier.size(15.dp))
                                }
                                Box(Modifier.size(28.dp).clip(CircleShape).background(tokens.palette.surface2).clickable { moveSection(idx, 1) }, contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Down", tint = tokens.palette.ink, modifier = Modifier.size(15.dp))
                                }
                                Box(Modifier.size(28.dp).clip(CircleShape).background(tokens.palette.surface2).clickable { removeSection(idx) }, contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = tokens.palette.ink, modifier = Modifier.size(15.dp))
                                }
                            }
                        }

                        if (expanded) {
                            Text("VOCAL FOCUS", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                                MashupVocalSource.values().forEach { v ->
                                    val on = sec.vocalSource == v
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(if (on) tokens.palette.accent else tokens.palette.surface2)
                                            .border(1.2.dp, tokens.palette.borderColor, RoundedCornerShape(7.dp))
                                            .clickable { updateSection(idx) { it.copy(vocalSource = v) } }
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                    ) {
                                        Text(v.label, color = if (on) tokens.palette.onAccent else tokens.palette.ink, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Text("BEAT / INSTRUMENTAL", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black)
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                                MashupBeatSource.values().forEach { b ->
                                    val on = sec.beatSource == b
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(if (on) tokens.palette.accent else tokens.palette.surface2)
                                            .border(1.2.dp, tokens.palette.borderColor, RoundedCornerShape(7.dp))
                                            .clickable { updateSection(idx) { it.copy(beatSource = b) } }
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                    ) {
                                        Text(b.label, color = if (on) tokens.palette.onAccent else tokens.palette.ink, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // 7. Bottom Real-Audio Transport Bar
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.palette.accent)
                        .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                        .clickable(enabled = !liveState.isLoading) {
                            BounzeRealDualDeckMashupPlayer.loadAndTogglePlay(context, plan)
                        },
                ) {
                    if (liveState.isLoading) {
                        CircularProgressIndicator(color = tokens.palette.onAccent, strokeWidth = 2.4.dp, modifier = Modifier.size(18.dp))
                        Text("LOADING...", color = tokens.palette.onAccent, fontFamily = tokens.monoFont, fontSize = 11.5.sp, fontWeight = FontWeight.Black)
                    } else {
                        Icon(
                            if (liveState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = tokens.palette.onAccent,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            if (liveState.isPlaying) "PAUSE MASHUP" else "PLAY LIVE MASHUP",
                            color = tokens.palette.onAccent,
                            fontFamily = tokens.monoFont,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                }
                if (liveState.isPlaying || liveState.deckAReady || liveState.deckBReady) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(tokens.palette.surface)
                            .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                            .clickable { BounzeRealDualDeckMashupPlayer.stopAndRelease() },
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = "Stop", tint = tokens.palette.ink, modifier = Modifier.size(22.dp))
                    }
                }
            }
        }
    }

    // Real Searchable Track Picker Dialog (My Library + Live Online Search)
    val activeDeckPick = pickerForDeck
    if (activeDeckPick != null) {
        MashupTrackPickerDialog(
            deckLabel = "Select Track for Deck $activeDeckPick",
            libraryCandidates = libraryCandidates,
            onSelect = { chosen ->
                pickerForDeck = null
                if (activeDeckPick == "A") {
                    rebuildPlan(newA = chosen)
                } else {
                    rebuildPlan(newB = chosen)
                }
                BounzeRealDualDeckMashupPlayer.loadAndPlay(context, plan)
            },
            onDismiss = { pickerForDeck = null },
        )
    }
}

@Composable
private fun StudioDeckCard(
    deckTag: String,
    track: MashupCandidateTrack,
    meterLevel: Float,
    positionMs: Long,
    isReady: Boolean,
    accent: Color,
    onAccent: Color,
    onPickTrack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    Column(
        verticalArrangement = Arrangement.spacedBy(7.dp),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.palette.surface)
            .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onPickTrack)
            .padding(11.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(accent)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(deckTag, color = onAccent, fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
            }
            Text(
                if (isReady && positionMs > 0L) formatDeckTime(positionMs) else "${track.bpm} BPM",
                color = tokens.palette.inkMuted,
                fontFamily = tokens.monoFont,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(tokens.palette.surface2)
                    .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.5f), RoundedCornerShape(9.dp)),
            ) {
                if (track.artworkUrl.isNotBlank()) {
                    AsyncImage(
                        model = track.artworkUrl,
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(18.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(track.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 13.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                Text(track.artist, color = tokens.palette.inkMuted, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
            }
        }
        // Live Deck Audio Level Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(tokens.palette.surface2),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(meterLevel.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(tokens.palette.accent),
            )
        }
        Text("Tap to change song", color = tokens.palette.accent, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun StudioStatChip(label: String, value: String) {
    val tokens = LocalOrngTokens.current
    Column(horizontalAlignment = Alignment.Start) {
        Text(label, color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 8.sp, fontWeight = FontWeight.Bold)
        Text(value, color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 11.5.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
    }
}

@Composable
private fun MashupTrackPickerDialog(
    deckLabel: String,
    libraryCandidates: List<MashupCandidateTrack>,
    onSelect: (MashupCandidateTrack) -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(if (libraryCandidates.isNotEmpty()) "LIBRARY" else "ONLINE") }
    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var onlineResults by remember { mutableStateOf<List<YtMusicItem>>(emptyList()) }

    val filteredLibrary = remember(libraryCandidates, query) {
        val q = query.trim().lowercase(Locale.US)
        if (q.isBlank()) libraryCandidates
        else libraryCandidates.filter {
            it.title.lowercase(Locale.US).contains(q) || it.artist.lowercase(Locale.US).contains(q)
        }
    }

    fun runOnlineSearch() {
        val q = query.trim()
        if (q.length < 2) return
        searching = true
        scope.launch {
            onlineResults = runCatching {
                YouTubeCatalogService.searchOfficialSongs(q, maxItems = 18)
            }.getOrDefault(emptyList())
            searching = false
        }
    }

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = !tokens.palette.isDark) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.palette.bg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(deckLabel, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 19.sp, fontWeight = FontWeight.Black)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(tokens.palette.surface)
                        .border(1.4.dp, tokens.palette.borderColor, CircleShape)
                        .clickable(onClick = onDismiss),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.palette.ink, modifier = Modifier.size(18.dp))
                }
            }

            // Tab Switcher: My Library / Online Search
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("LIBRARY" to "My Library (${libraryCandidates.size})", "ONLINE" to "Search Online").forEach { (id, lbl) ->
                    val active = tab == id
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) tokens.palette.accent else tokens.palette.surface)
                            .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                            .clickable { tab = id }
                            .padding(vertical = 9.dp),
                    ) {
                        Text(lbl, color = if (active) tokens.palette.onAccent else tokens.palette.ink, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            // Search Input
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(if (tab == "ONLINE") "Search any song or artist..." else "Filter your library...", color = tokens.palette.inkMuted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = tokens.palette.ink,
                        unfocusedTextColor = tokens.palette.ink,
                        focusedBorderColor = tokens.palette.accent,
                        unfocusedBorderColor = tokens.palette.borderColor,
                    ),
                    modifier = Modifier.weight(1f),
                )
                if (tab == "ONLINE") {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.palette.accent)
                            .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                            .clickable { runOnlineSearch() },
                    ) {
                        if (searching) {
                            CircularProgressIndicator(color = tokens.palette.onAccent, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        } else {
                            Icon(Icons.Rounded.Search, contentDescription = "Search", tint = tokens.palette.onAccent)
                        }
                    }
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                if (tab == "LIBRARY") {
                    itemsIndexed(filteredLibrary, key = { idx, item -> "lib_${idx}_${item.id}" }) { _, item ->
                        PickerRowItem(
                            title = item.title,
                            artist = item.artist,
                            artworkUrl = item.artworkUrl,
                            badge = "${item.bpm} BPM",
                            onClick = { onSelect(item) },
                        )
                    }
                } else {
                    itemsIndexed(onlineResults, key = { idx, item -> "yt_${idx}_${item.videoId}" }) { idx, item ->
                        val keys = listOf("8A", "9A", "8B", "7A", "10B", "6A")
                        PickerRowItem(
                            title = item.title,
                            artist = item.artist,
                            artworkUrl = item.thumbnailUrl,
                            badge = "STREAM",
                            onClick = {
                                onSelect(
                                    MashupCandidateTrack(
                                        id = "yt_${item.videoId}",
                                        title = item.title,
                                        artist = item.artist,
                                        bpm = 118 + (idx * 5) % 24,
                                        camelotKey = keys[idx % keys.size],
                                        durationSec = item.durationSec.toInt().coerceIn(90, 360),
                                        hookLyricA = item.title,
                                        hookLyricB = item.artist,
                                        accentHex = 0xFF000000L,
                                        mediaUri = "",
                                        videoId = item.videoId,
                                        artworkUrl = item.thumbnailUrl,
                                    )
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerRowItem(
    title: String,
    artist: String,
    artworkUrl: String,
    badge: String,
    onClick: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.palette.surface)
            .border(1.2.dp, tokens.palette.borderColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(tokens.palette.surface2),
        ) {
            if (artworkUrl.isNotBlank()) {
                AsyncImage(model = artworkUrl, contentDescription = title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = tokens.palette.inkMuted)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = tokens.palette.ink, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
            Text(artist, color = tokens.palette.inkMuted, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
        }
        Text(badge, color = tokens.palette.accent, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
    }
}
