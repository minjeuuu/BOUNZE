package com.music.bitchord.ui.bounze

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.bounze.BounzeMashupStudioEngine
import com.music.bitchord.data.bounze.MashupBeatSource
import com.music.bitchord.data.bounze.MashupCandidateTrack
import com.music.bitchord.data.bounze.MashupPlan
import com.music.bitchord.data.bounze.MashupSectionBlock
import com.music.bitchord.data.bounze.MashupStylePreset
import com.music.bitchord.data.bounze.MashupTransitionCurve
import com.music.bitchord.data.bounze.MashupVocalSource
import com.music.bitchord.ui.theme.BounzeBrutalCard
import com.music.bitchord.ui.theme.BounzeContrastGuard
import com.music.bitchord.ui.theme.LocalBounzeTokens
import com.music.bitchord.ui.theme.bounzeBrutalSurface
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * BOUNZE! Auto-Mashup Studio Screen:
 * 1. Pick ANY 2 tracks (Track A + Track B).
 * 2. BOUNZE! automatically matches BPM, Camelot harmonic pitch, best instrumental parts,
 *    vocal isolation stems, and bar-aligned lyric exchanges.
 * 3. Customize every single section after auto-generation: swap Vocal A / Vocal B / Both / Exchange,
 *    swap Beat A / Beat B / Hybrid, tweak blend sliders, cue offsets, bar lengths, transitions,
 *    reorder/add/delete sections, and audition live with animated beat-reactive timeline preview.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BounzeMashupStudioScreen(
    contentPadding: PaddingValues,
    libraryTracks: List<MashupCandidateTrack> = emptyList(),
    modifier: Modifier = Modifier,
) {
    val tokens = LocalBounzeTokens.current
    val orngTokens = LocalOrngTokens.current

    val catalog = remember(libraryTracks) {
        (libraryTracks + BounzeMashupStudioEngine.studioSampleDeck).distinctBy { it.id }
    }

    var trackAIndex by remember { mutableIntStateOf(0) }
    var trackBIndex by remember { mutableIntStateOf(1.coerceAtMost(catalog.lastIndex)) }
    var selectedStyle by remember { mutableStateOf(MashupStylePreset.CLUB_FLIP) }

    var plan by remember {
        mutableStateOf(
            BounzeMashupStudioEngine.generateAutoMashup(
                trackA = catalog[0],
                trackB = catalog[1.coerceAtMost(catalog.lastIndex)],
                style = MashupStylePreset.CLUB_FLIP,
            ),
        )
    }
    var selectedSectionId by remember { mutableStateOf(plan.sections.firstOrNull()?.id) }
    var isPreviewPlaying by remember { mutableStateOf(false) }
    var playheadProgress by remember { mutableFloatStateOf(0f) }
    var statusBanner by remember { mutableStateOf("Auto-Mashup ready. Tap any section below to customize parts.") }

    fun rebuildAutoMashup(aIdx: Int = trackAIndex, bIdx: Int = trackBIndex, style: MashupStylePreset = selectedStyle) {
        val tA = catalog[aIdx.coerceIn(0, catalog.lastIndex)]
        val tB = catalog[bIdx.coerceIn(0, catalog.lastIndex)]
        val next = BounzeMashupStudioEngine.generateAutoMashup(tA, tB, style)
        plan = next
        selectedSectionId = next.sections.firstOrNull()?.id
        playheadProgress = 0f
        statusBanner = "Auto-matched ${tA.title} + ${tB.title} at ${next.targetBpm} BPM (${next.harmonicCompatibilityPercent}% key match)."
    }

    LaunchedEffect(isPreviewPlaying, plan.targetBpm) {
        if (isPreviewPlaying) {
            while (true) {
                delay(40L)
                val step = 0.04f / plan.totalDurationSec.coerceAtLeast(12).toFloat()
                playheadProgress = (playheadProgress + step * 2.5f) % 1f
            }
        }
    }

    // Determine currently active preview section
    val activePreviewSectionIndex = remember(playheadProgress, plan.sections) {
        if (plan.sections.isEmpty()) 0
        else (playheadProgress * plan.sections.size).toInt().coerceIn(0, plan.sections.lastIndex)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp,
            start = 16.dp,
            end = 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. Hero Masthead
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
                            text = "AUTO-MASHUP STUDIO",
                            color = tokens.onAccent,
                            fontFamily = orngTokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp,
                        )
                    }
                    Text(
                        text = "Dual-Track AI Stem Mashup",
                        color = tokens.ink,
                        fontFamily = orngTokens.displayFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 19.sp,
                    )
                    Text(
                        text = statusBanner,
                        color = tokens.mutedInk,
                        fontSize = 11.5.sp,
                    )
                }
                Spacer(Modifier.width(10.dp))
                BounzeMascotCanvas(
                    mood = if (isPreviewPlaying) BounzyMood.DJ_SCRATCH else BounzyMood.EXCITED_JUMP,
                    accentColor = tokens.accent,
                    secondaryColor = tokens.accentSecondary,
                    forceLightRim = tokens.isDark,
                    beatPulse = if (isPreviewPlaying) abs(sin(playheadProgress * 90f)) else 0.25f,
                    modifier = Modifier.size(64.dp),
                )
            }
        }

        // 2. Dual Deck Track Chooser (Track A + Track B + Swap)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .bounzeBrutalSurface(
                        background = tokens.card,
                        borderColor = tokens.border,
                        shadowOffset = 4.dp,
                        cornerRadius = 14.dp,
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "CHOOSE TWO TRACKS",
                        color = tokens.ink,
                        fontFamily = orngTokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BounzeBrutalCard(
                            onClick = {
                                val oldA = trackAIndex
                                trackAIndex = trackBIndex
                                trackBIndex = oldA
                                rebuildAutoMashup(trackAIndex, trackBIndex, selectedStyle)
                            },
                            background = tokens.accentSecondary,
                            borderColor = Color(0xFF111114),
                            shadowOffset = 2.dp,
                            cornerRadius = 8.dp,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                val fg = BounzeContrastGuard.ensureReadable(Color(0xFF111114), tokens.accentSecondary)
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = "Swap decks", tint = fg, modifier = Modifier.size(14.dp))
                                Text("SWAP", color = fg, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp)
                            }
                        }
                        BounzeBrutalCard(
                            onClick = {
                                val nextA = (trackAIndex + 1) % catalog.size
                                val nextB = (nextA + 2) % catalog.size
                                trackAIndex = nextA
                                trackBIndex = nextB
                                rebuildAutoMashup(nextA, nextB, selectedStyle)
                            },
                            background = Color(0xFFFFD84D),
                            borderColor = Color(0xFF111114),
                            shadowOffset = 2.dp,
                            cornerRadius = 8.dp,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = "Random pair", tint = Color(0xFF111114), modifier = Modifier.size(14.dp))
                                Text("PAIR", color = Color(0xFF111114), fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp)
                            }
                        }
                    }
                }

                // Deck A & Deck B cards side-by-side
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MashupDeckPickerCard(
                        deckLabel = "DECK A",
                        track = plan.trackA,
                        accent = Color(plan.trackA.accentHex),
                        onNextTrack = {
                            val next = (trackAIndex + 1) % catalog.size
                            trackAIndex = if (next == trackBIndex) (next + 1) % catalog.size else next
                            rebuildAutoMashup(trackAIndex, trackBIndex, selectedStyle)
                        },
                        modifier = Modifier.weight(1f),
                    )
                    MashupDeckPickerCard(
                        deckLabel = "DECK B",
                        track = plan.trackB,
                        accent = Color(plan.trackB.accentHex),
                        onNextTrack = {
                            val next = (trackBIndex + 1) % catalog.size
                            trackBIndex = if (next == trackAIndex) (next + 1) % catalog.size else next
                            rebuildAutoMashup(trackAIndex, trackBIndex, selectedStyle)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }

                // 6 Auto-Mashup Style Presets
                Text(
                    text = "AUTO-MASHUP STYLE ENGINE",
                    color = tokens.mutedInk,
                    fontFamily = orngTokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.sp,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    MashupStylePreset.entries.forEach { preset ->
                        val active = selectedStyle == preset
                        val bg = if (active) tokens.accent else tokens.cardElevated
                        val fg = BounzeContrastGuard.ensureReadable(if (active) tokens.onAccent else tokens.ink, bg)
                        BounzeBrutalCard(
                            onClick = {
                                selectedStyle = preset
                                rebuildAutoMashup(trackAIndex, trackBIndex, preset)
                            },
                            background = bg,
                            borderColor = if (active) Color(0xFF111114) else tokens.border,
                            shadowOffset = 2.dp,
                            cornerRadius = 8.dp,
                        ) {
                            Text(
                                text = preset.title,
                                color = fg,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }

        // 3. Live Dual-Stem Timeline Preview & Master Sync Controls
        item {
            val activeSection = plan.sections.getOrNull(activePreviewSectionIndex)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .bounzeBrutalSurface(
                        background = tokens.card,
                        borderColor = tokens.accent,
                        shadowOffset = 4.dp,
                        cornerRadius = 14.dp,
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${plan.targetBpm} BPM  |  PITCH ${if (plan.trackBPitchShiftSemitones >= 0) "+" else ""}${plan.trackBPitchShiftSemitones} ST  |  ${plan.harmonicCompatibilityPercent}% HARMONY",
                            color = tokens.accent,
                            fontFamily = orngTokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.5.sp,
                        )
                        Text(
                            text = activeSection?.let { "${it.label}: ${it.vocalSource.label} + ${it.beatSource.label}" } ?: "Empty timeline",
                            color = tokens.ink,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BounzeBrutalCard(
                        onClick = { isPreviewPlaying = !isPreviewPlaying },
                        background = tokens.accent,
                        borderColor = Color(0xFF111114),
                        shadowOffset = 3.dp,
                        cornerRadius = 10.dp,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = if (isPreviewPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "Preview mashup",
                                tint = tokens.onAccent,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (isPreviewPlaying) "PAUSE" else "PREVIEW",
                                color = tokens.onAccent,
                                fontFamily = orngTokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp,
                            )
                        }
                    }
                }

                // Multi-Track Visual Stem Waveform Bar
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF12141C))
                        .border(2.dp, Color(0xFF111114), RoundedCornerShape(10.dp)),
                ) {
                    val count = plan.sections.size.coerceAtLeast(1)
                    val segW = size.width / count
                    plan.sections.forEachIndexed { idx, sec ->
                        val x0 = idx * segW
                        val vocColor = when (sec.vocalSource) {
                            MashupVocalSource.VOCAL_A -> Color(0xFFCCFF00)
                            MashupVocalSource.VOCAL_B -> Color(0xFFFF9DE2)
                            MashupVocalSource.DUAL_AB -> Color(0xFF7CD4FF)
                            MashupVocalSource.CALL_RESPONSE -> Color(0xFFFFD84D)
                            MashupVocalSource.INSTRUMENTAL -> Color(0xFF475066)
                        }
                        val beatColor = when (sec.beatSource) {
                            MashupBeatSource.BEAT_A -> Color(0xFF8CFF9B)
                            MashupBeatSource.BEAT_B -> Color(0xFFC7B8FF)
                            MashupBeatSource.HYBRID_AB -> Color(0xFFFFB58A)
                            MashupBeatSource.FILTERED_B -> Color(0xFF5EEAD4)
                            MashupBeatSource.DRUM_BREAK -> Color(0xFFFF6B6B)
                        }
                        // Top vocal lane
                        drawRoundRect(
                            color = vocColor.copy(alpha = if (idx == activePreviewSectionIndex && isPreviewPlaying) 1f else 0.78f),
                            topLeft = Offset(x0 + 3f, 8f),
                            size = Size((segW - 6f).coerceAtLeast(4f), size.height * 0.36f),
                            cornerRadius = CornerRadius(5f, 5f),
                        )
                        // Bottom instrumental lane
                        drawRoundRect(
                            color = beatColor.copy(alpha = if (idx == activePreviewSectionIndex && isPreviewPlaying) 1f else 0.74f),
                            topLeft = Offset(x0 + 3f, size.height * 0.52f),
                            size = Size((segW - 6f).coerceAtLeast(4f), size.height * 0.36f),
                            cornerRadius = CornerRadius(5f, 5f),
                        )
                    }
                    // Live playhead needle
                    val px = playheadProgress * size.width
                    drawLine(
                        color = Color.White,
                        start = Offset(px, 0f),
                        end = Offset(px, size.height),
                        strokeWidth = 4f,
                    )
                }

                // Live Lyric Exchange Ticker
                if (!activeSection?.exchangeLine.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(tokens.cardElevated)
                            .border(1.5.dp, tokens.border, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = "LIVE EXCHANGE: ${activeSection?.exchangeLine.orEmpty()}",
                            color = tokens.ink,
                            fontFamily = orngTokens.monoFont,
                            fontSize = 11.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Master BPM + Pitch + Vocal Isolation Sliders
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("MASTER BPM", color = tokens.mutedInk, fontFamily = orngTokens.monoFont, fontSize = 10.sp)
                        Text("${plan.targetBpm} BPM", color = tokens.ink, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.5.sp)
                    }
                    Slider(
                        value = plan.targetBpm.toFloat(),
                        onValueChange = { plan = plan.copy(targetBpm = it.roundToInt()) },
                        valueRange = 70f..170f,
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("VOCAL STEM ISOLATION", color = tokens.mutedInk, fontFamily = orngTokens.monoFont, fontSize = 10.sp)
                        Text("${(plan.vocalIsolationStrength * 100).roundToInt()}%", color = tokens.ink, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.5.sp)
                    }
                    Slider(
                        value = plan.vocalIsolationStrength,
                        onValueChange = { plan = plan.copy(vocalIsolationStrength = it) },
                        valueRange = 0.25f..1.0f,
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("TRACK B PITCH LOCK", color = tokens.mutedInk, fontFamily = orngTokens.monoFont, fontSize = 10.sp)
                        Text("${if (plan.trackBPitchShiftSemitones >= 0) "+" else ""}${plan.trackBPitchShiftSemitones} semitones", color = tokens.ink, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.5.sp)
                    }
                    Slider(
                        value = plan.trackBPitchShiftSemitones.toFloat(),
                        onValueChange = { plan = plan.copy(trackBPitchShiftSemitones = it.roundToInt()) },
                        valueRange = -6f..6f,
                        steps = 11,
                    )
                }
            }
        }

        // 4. Section Timeline Header + Add Section Button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "CUSTOMIZE MASHUP PARTS (${plan.sections.size} SECTIONS)",
                        color = tokens.ink,
                        fontFamily = orngTokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.5.sp,
                    )
                    Text(
                        text = "Total length: ${plan.totalDurationSec / 60}:${(plan.totalDurationSec % 60).toString().padStart(2, '0')}  |  Tap any card to adjust stems & cues",
                        color = tokens.mutedInk,
                        fontSize = 11.sp,
                    )
                }
                BounzeBrutalCard(
                    onClick = {
                        val nextNum = plan.sections.size + 1
                        val added = MashupSectionBlock(
                            id = "custom_${System.currentTimeMillis()}",
                            label = "Custom Drop $nextNum",
                            bars = 8,
                            vocalSource = MashupVocalSource.CALL_RESPONSE,
                            beatSource = MashupBeatSource.HYBRID_AB,
                            exchangeLine = "Custom A <-> B vocal exchange section",
                        )
                        plan = plan.copy(sections = plan.sections + added)
                        selectedSectionId = added.id
                    },
                    background = Color(0xFF8CFF9B),
                    borderColor = Color(0xFF111114),
                    shadowOffset = 2.dp,
                    cornerRadius = 8.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add section", tint = Color(0xFF111114), modifier = Modifier.size(15.dp))
                        Text("ADD PART", color = Color(0xFF111114), fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp)
                    }
                }
            }
        }

        // 5. Editable Mashup Section Cards
        itemsIndexed(plan.sections, key = { _, sec -> sec.id }) { index, section ->
            val isExpanded = selectedSectionId == section.id
            val isLiveNow = isPreviewPlaying && index == activePreviewSectionIndex
            val borderCol = when {
                isLiveNow -> tokens.accent
                isExpanded -> tokens.accentSecondary
                else -> tokens.border
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .bounzeBrutalSurface(
                        background = tokens.card,
                        borderColor = borderCol,
                        shadowOffset = 3.dp,
                        cornerRadius = 14.dp,
                    )
                    .clickable { selectedSectionId = if (isExpanded) null else section.id }
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isLiveNow) tokens.accent else tokens.cardElevated)
                                .border(1.5.dp, Color(0xFF111114), RoundedCornerShape(6.dp))
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = "${index + 1}",
                                color = if (isLiveNow) tokens.onAccent else tokens.ink,
                                fontFamily = orngTokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${section.label}  (${section.bars} bars)",
                                color = tokens.ink,
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${section.vocalSource.label}  +  ${section.beatSource.label}  |  ${section.transition.label}",
                                color = tokens.mutedInk,
                                fontFamily = orngTokens.monoFont,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Edit section",
                        tint = if (isExpanded) tokens.accentSecondary else tokens.mutedInk,
                        modifier = Modifier.size(18.dp),
                    )
                }

                if (isExpanded) {
                    fun updateSection(transform: (MashupSectionBlock) -> MashupSectionBlock) {
                        plan = plan.copy(
                            sections = plan.sections.map { if (it.id == section.id) transform(it) else it },
                        )
                    }

                    // Vocal Stem selector
                    Text("VOCAL PART", color = tokens.mutedInk, fontFamily = orngTokens.monoFont, fontSize = 9.5.sp)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MashupVocalSource.entries.forEach { vs ->
                            val sel = section.vocalSource == vs
                            val bg = if (sel) tokens.accent else tokens.cardElevated
                            val fg = BounzeContrastGuard.ensureReadable(if (sel) tokens.onAccent else tokens.ink, bg)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(bg)
                                    .border(1.5.dp, if (sel) Color(0xFF111114) else tokens.border, RoundedCornerShape(7.dp))
                                    .clickable { updateSection { it.copy(vocalSource = vs) } }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                            ) {
                                Text(vs.label, color = fg, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
                            }
                        }
                    }

                    // Instrumental Stem selector
                    Text("INSTRUMENTAL PART", color = tokens.mutedInk, fontFamily = orngTokens.monoFont, fontSize = 9.5.sp)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MashupBeatSource.entries.forEach { bs ->
                            val sel = section.beatSource == bs
                            val bg = if (sel) tokens.accentSecondary else tokens.cardElevated
                            val fg = BounzeContrastGuard.ensureReadable(if (sel) Color(0xFF111114) else tokens.ink, bg)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(bg)
                                    .border(1.5.dp, if (sel) Color(0xFF111114) else tokens.border, RoundedCornerShape(7.dp))
                                    .clickable { updateSection { it.copy(beatSource = bs) } }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                            ) {
                                Text(bs.label, color = fg, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
                            }
                        }
                    }

                    // Bar Length & Transition Curve
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(4, 8, 16, 32).forEach { bars ->
                            val sel = section.bars == bars
                            val bg = if (sel) Color(0xFFFFD84D) else tokens.cardElevated
                            val fg = BounzeContrastGuard.ensureReadable(if (sel) Color(0xFF111114) else tokens.ink, bg)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(bg)
                                    .border(1.5.dp, Color(0xFF111114), RoundedCornerShape(7.dp))
                                    .clickable { updateSection { it.copy(bars = bars) } }
                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                            ) {
                                Text("$bars BARS", color = fg, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp)
                            }
                        }
                    }

                    // Vocal / Beat Mix Sliders
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("VOCAL LEVEL ${(section.vocalMixRatio * 100).roundToInt()}%", color = tokens.mutedInk, fontFamily = orngTokens.monoFont, fontSize = 9.5.sp)
                        Text("BEAT LEVEL ${(section.beatMixRatio * 100).roundToInt()}%", color = tokens.mutedInk, fontFamily = orngTokens.monoFont, fontSize = 9.5.sp)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Slider(
                            value = section.vocalMixRatio,
                            onValueChange = { v -> updateSection { it.copy(vocalMixRatio = v) } },
                            modifier = Modifier.weight(1f),
                        )
                        Slider(
                            value = section.beatMixRatio,
                            onValueChange = { v -> updateSection { it.copy(beatMixRatio = v) } },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Reorder / Delete actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (index > 0) {
                            BounzeBrutalCard(
                                onClick = {
                                    val list = plan.sections.toMutableList()
                                    val moved = list.removeAt(index)
                                    list.add(index - 1, moved)
                                    plan = plan.copy(sections = list)
                                },
                                background = tokens.cardElevated,
                                borderColor = tokens.border,
                                shadowOffset = 2.dp,
                                cornerRadius = 8.dp,
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = tokens.ink, modifier = Modifier.padding(7.dp).size(16.dp))
                            }
                        }
                        if (index < plan.sections.lastIndex) {
                            BounzeBrutalCard(
                                onClick = {
                                    val list = plan.sections.toMutableList()
                                    val moved = list.removeAt(index)
                                    list.add(index + 1, moved)
                                    plan = plan.copy(sections = list)
                                },
                                background = tokens.cardElevated,
                                borderColor = tokens.border,
                                shadowOffset = 2.dp,
                                cornerRadius = 8.dp,
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = tokens.ink, modifier = Modifier.padding(7.dp).size(16.dp))
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        if (plan.sections.size > 2) {
                            BounzeBrutalCard(
                                onClick = {
                                    plan = plan.copy(sections = plan.sections.filterNot { it.id == section.id })
                                    selectedSectionId = null
                                },
                                background = Color(0xFFFF6B6B),
                                borderColor = Color(0xFF111114),
                                shadowOffset = 2.dp,
                                cornerRadius = 8.dp,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete part", tint = Color(0xFF111114), modifier = Modifier.size(14.dp))
                                    Text("REMOVE", color = Color(0xFF111114), fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Auto-Optimize & Lock Mix Action Bar
        item {
            BounzeBrutalCard(
                onClick = {
                    statusBanner = "Mashup blueprint locked (${plan.sections.size} parts, ${plan.targetBpm} BPM, ${plan.totalDurationSec}s). Hit PREVIEW to audition live."
                    isPreviewPlaying = true
                },
                background = tokens.accent,
                borderColor = Color(0xFF111114),
                shadowOffset = 4.dp,
                cornerRadius = 14.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = tokens.onAccent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "LOCK & AUDITION MASHUP MIX",
                        color = tokens.onAccent,
                        fontFamily = orngTokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun MashupDeckPickerCard(
    deckLabel: String,
    track: MashupCandidateTrack,
    accent: Color,
    onNextTrack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalBounzeTokens.current
    val orngTokens = LocalOrngTokens.current
    val badgeFg = BounzeContrastGuard.ensureReadable(Color(0xFF111114), accent)

    BounzeBrutalCard(
        onClick = onNextTrack,
        background = tokens.cardElevated,
        borderColor = accent,
        shadowOffset = 3.dp,
        cornerRadius = 12.dp,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(accent)
                    .border(1.5.dp, Color(0xFF111114), RoundedCornerShape(5.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "$deckLabel • ${track.bpm} BPM • ${track.camelotKey}",
                    color = badgeFg,
                    fontFamily = orngTokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 9.sp,
                    maxLines = 1,
                )
            }
            Text(
                text = track.title,
                color = tokens.ink,
                fontWeight = FontWeight.Black,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = track.artist,
                color = tokens.mutedInk,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "Tap to cycle track",
                color = accent,
                fontFamily = orngTokens.monoFont,
                fontSize = 9.5.sp,
            )
        }
    }
}
