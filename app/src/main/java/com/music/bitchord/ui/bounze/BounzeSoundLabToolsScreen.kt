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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.bounze.AmbientAudioEngine
import com.music.bitchord.data.bounze.AmbientLevels
import com.music.bitchord.data.bounze.BounzeSoundLabToolsEngine
import com.music.bitchord.data.bounze.CollectorVaultItem
import com.music.bitchord.data.model.Song
import com.music.bitchord.ui.theme.BounzeBrutalCard
import com.music.bitchord.ui.theme.BounzeContrastGuard
import com.music.bitchord.ui.theme.LocalBounzeTokens
import com.music.bitchord.ui.theme.bounzeBrutalSurface
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class SoundLabTab(val label: String) {
    BPM_KEY("BPM & Key"),
    ZEN_FOCUS("Zen Focus"),
    RINGTONE("Trimmer"),
    VAULT("Collector"),
}

/**
 * BOUNZE! Sound Lab & Creator Toolkit:
 * 1. Live BPM Tapper & 24-Key Camelot Harmonic Wheel Explorer
 * 2. Zen Focus Pomodoro Desk + Live Procedural Ambient Soundscapes
 * 3. Precision Audio Ringtone & Sample Trimmer Studio
 * 4. Physical Collector Vault (Vinyl / Cassette / CD Shelf + Catalog Codes)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BounzeSoundLabToolsScreen(
    currentSong: Song?,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalBounzeTokens.current
    val orngTokens = LocalOrngTokens.current
    val context = LocalContext.current

    var activeTab by remember { mutableStateOf(SoundLabTab.BPM_KEY) }

    // Tab 1: BPM Tapper + Camelot Wheel
    var tapTimestamps by remember { mutableStateOf<List<Long>>(emptyList()) }
    val (detectedBpm, tapStability) = remember(tapTimestamps) {
        BounzeSoundLabToolsEngine.computeTapBpm(tapTimestamps)
    }
    var selectedCamelotCode by remember { mutableStateOf("8A") }
    val selectedCamelot = remember(selectedCamelotCode) {
        BounzeSoundLabToolsEngine.camelotWheel.firstOrNull { it.code == selectedCamelotCode }
            ?: BounzeSoundLabToolsEngine.camelotWheel.first()
    }

    // Tab 2: Zen Focus Pomodoro + Live Ambient Soundscapes
    val ambientEngine = remember { AmbientAudioEngine() }
    var ambientLevels by remember { mutableStateOf(AmbientLevels()) }
    DisposableEffect(Unit) {
        onDispose { ambientEngine.updateLevels(AmbientLevels()) }
    }
    var focusDurationMin by remember { mutableIntStateOf(25) }
    var focusSecondsLeft by remember { mutableIntStateOf(25 * 60) }
    var focusRunning by remember { mutableStateOf(false) }

    LaunchedEffect(focusRunning) {
        if (focusRunning) {
            while (focusRunning && focusSecondsLeft > 0) {
                delay(1_000L)
                focusSecondsLeft -= 1
            }
            if (focusSecondsLeft <= 0) {
                focusRunning = false
                ambientLevels = AmbientLevels()
                ambientEngine.updateLevels(ambientLevels)
            }
        }
    }

    // Tab 3: Precision Ringtone / Sample Trimmer
    var trimRange by remember { mutableStateOf(0.18f..0.42f) }
    var fadeInEnabled by remember { mutableStateOf(true) }
    var fadeOutEnabled by remember { mutableStateOf(true) }
    var trimStatus by remember { mutableStateOf("Adjust handles to set exact clip boundaries.") }
    val totalTrackSec = 210

    // Tab 4: Collector Vault
    var vaultItems by remember { mutableStateOf(BounzeSoundLabToolsEngine.loadVault(context)) }
    var newTitle by remember { mutableStateOf("") }
    var newArtist by remember { mutableStateOf("") }
    var newFormat by remember { mutableStateOf("Vinyl LP") }
    var newNote by remember { mutableStateOf("") }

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
        // Header + Tab Switcher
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
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(tokens.accent)
                                .border(1.8.dp, Color(0xFF111114), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "BOUNZE! SOUND LAB",
                                color = tokens.onAccent,
                                fontFamily = orngTokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp,
                            )
                        }
                        Text(
                            text = "Creator & Collector Toolkit",
                            color = tokens.ink,
                            fontFamily = orngTokens.displayFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 19.sp,
                        )
                    }
                    BounzeMascotCanvas(
                        mood = BounzyMood.LISTENING_VIBE,
                        accentColor = tokens.accent,
                        secondaryColor = tokens.accentSecondary,
                        forceLightRim = tokens.isDark,
                        modifier = Modifier.size(56.dp),
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    SoundLabTab.entries.forEach { tab ->
                        val sel = activeTab == tab
                        val bg = if (sel) tokens.accent else tokens.cardElevated
                        val fg = BounzeContrastGuard.ensureReadable(if (sel) tokens.onAccent else tokens.ink, bg)
                        BounzeBrutalCard(
                            onClick = { activeTab = tab },
                            background = bg,
                            borderColor = if (sel) Color(0xFF111114) else tokens.border,
                            shadowOffset = 2.dp,
                            cornerRadius = 8.dp,
                        ) {
                            Text(
                                text = tab.label,
                                color = fg,
                                fontFamily = orngTokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }

        when (activeTab) {
            SoundLabTab.BPM_KEY -> {
                item {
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
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text("LIVE BPM TAPPER", color = tokens.mutedInk, fontFamily = orngTokens.monoFont, fontSize = 10.sp)
                                Text(
                                    text = if (detectedBpm > 0) "$detectedBpm BPM" else "TAP TO MEASURE",
                                    color = tokens.ink,
                                    fontFamily = orngTokens.displayFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 28.sp,
                                )
                                if (detectedBpm > 0) {
                                    Text(
                                        text = "Half: ${detectedBpm / 2} BPM  |  Double: ${detectedBpm * 2} BPM  |  Lock: $tapStability%",
                                        color = tokens.accent,
                                        fontFamily = orngTokens.monoFont,
                                        fontSize = 10.5.sp,
                                    )
                                }
                            }
                            if (tapTimestamps.isNotEmpty()) {
                                BounzeBrutalCard(
                                    onClick = { tapTimestamps = emptyList() },
                                    background = tokens.cardElevated,
                                    borderColor = tokens.border,
                                    shadowOffset = 2.dp,
                                    cornerRadius = 8.dp,
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset", tint = tokens.ink, modifier = Modifier.padding(8.dp).size(18.dp))
                                }
                            }
                        }

                        BounzeBrutalCard(
                            onClick = {
                                val now = System.currentTimeMillis()
                                val prev = tapTimestamps.lastOrNull()
                                tapTimestamps = if (prev != null && now - prev > 2600L) listOf(now) else (tapTimestamps + now).takeLast(16)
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
                                    .padding(vertical = 22.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = tokens.onAccent, modifier = Modifier.size(24.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "TAP ON EVERY BEAT (${tapTimestamps.size} TAPS)",
                                    color = tokens.onAccent,
                                    fontFamily = orngTokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 13.sp,
                                )
                            }
                        }
                    }
                }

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
                        Text(
                            text = "24-KEY CAMELOT HARMONIC WHEEL",
                            color = tokens.ink,
                            fontFamily = orngTokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                        )
                        Text(
                            text = "Selected: ${selectedCamelot.code} (${selectedCamelot.musicalName})",
                            color = tokens.accent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                        )
                        // Harmonic mix neighbors
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            selectedCamelot.compatibleNeighbors().forEach { (role, code) ->
                                val spec = BounzeSoundLabToolsEngine.camelotWheel.firstOrNull { it.code == code }
                                val bg = Color(spec?.accentHex ?: 0xFFCCFF00)
                                val fg = BounzeContrastGuard.ensureReadable(Color(0xFF111114), bg)
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(bg)
                                        .border(1.8.dp, Color(0xFF111114), RoundedCornerShape(8.dp))
                                        .clickable { selectedCamelotCode = code }
                                        .padding(horizontal = 9.dp, vertical = 6.dp),
                                ) {
                                    Text(role, color = fg, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.5.sp)
                                    Text("$code • ${spec?.musicalName.orEmpty()}", color = fg, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }
                        }
                        // All 24 keys picker
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            BounzeSoundLabToolsEngine.camelotWheel.forEach { keySpec ->
                                val sel = keySpec.code == selectedCamelotCode
                                val bg = if (sel) Color(keySpec.accentHex) else tokens.cardElevated
                                val fg = BounzeContrastGuard.ensureReadable(if (sel) Color(0xFF111114) else tokens.ink, bg)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(bg)
                                        .border(1.5.dp, if (sel) Color(0xFF111114) else tokens.border, RoundedCornerShape(7.dp))
                                        .clickable { selectedCamelotCode = keySpec.code }
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                ) {
                                    Text(keySpec.code, color = fg, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }

            SoundLabTab.ZEN_FOCUS -> {
                item {
                    val mins = focusSecondsLeft / 60
                    val secs = focusSecondsLeft % 60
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
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.SelfImprovement, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(18.dp))
                            Text("ZEN FOCUS POMODORO DESK", color = tokens.ink, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 11.sp)
                        }
                        Text(
                            text = "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}",
                            color = tokens.ink,
                            fontFamily = orngTokens.displayFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 48.sp,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(15, 25, 45, 60).forEach { m ->
                                val sel = focusDurationMin == m
                                val bg = if (sel) tokens.accentSecondary else tokens.cardElevated
                                val fg = BounzeContrastGuard.ensureReadable(if (sel) Color(0xFF111114) else tokens.ink, bg)
                                BounzeBrutalCard(
                                    onClick = {
                                        focusDurationMin = m
                                        focusSecondsLeft = m * 60
                                        focusRunning = false
                                    },
                                    background = bg,
                                    borderColor = Color(0xFF111114),
                                    shadowOffset = 2.dp,
                                    cornerRadius = 8.dp,
                                ) {
                                    Text("${m}M", color = fg, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            BounzeBrutalCard(
                                onClick = { focusRunning = !focusRunning },
                                background = tokens.accent,
                                borderColor = Color(0xFF111114),
                                shadowOffset = 3.dp,
                                cornerRadius = 10.dp,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(if (focusRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null, tint = tokens.onAccent, modifier = Modifier.size(18.dp))
                                    Text(if (focusRunning) "PAUSE" else "START FOCUS", color = tokens.onAccent, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 12.sp)
                                }
                            }
                            BounzeBrutalCard(
                                onClick = {
                                    focusRunning = false
                                    focusSecondsLeft = focusDurationMin * 60
                                },
                                background = tokens.cardElevated,
                                borderColor = tokens.border,
                                shadowOffset = 3.dp,
                                cornerRadius = 10.dp,
                            ) {
                                Text("RESET", color = tokens.ink, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
                            }
                        }
                    }
                }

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
                        Text("PROCEDURAL AMBIENT SOUNDSCAPES", color = tokens.ink, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 11.sp)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val layers = listOf(
                                Triple("Rain", ambientLevels.rain) { v: Float -> ambientLevels.copy(rain = v) },
                                Triple("Vinyl Crackle", ambientLevels.vinyl) { v: Float -> ambientLevels.copy(vinyl = v) },
                                Triple("Cafe", ambientLevels.cafe) { v: Float -> ambientLevels.copy(cafe = v) },
                                Triple("Ocean", ambientLevels.ocean) { v: Float -> ambientLevels.copy(ocean = v) },
                                Triple("Fireplace", ambientLevels.fireplace) { v: Float -> ambientLevels.copy(fireplace = v) },
                                Triple("Brown Noise", ambientLevels.brownNoise) { v: Float -> ambientLevels.copy(brownNoise = v) },
                            )
                            layers.forEach { (label, level, updater) ->
                                val active = level > 0.01f
                                val bg = if (active) tokens.accent else tokens.cardElevated
                                val fg = BounzeContrastGuard.ensureReadable(if (active) tokens.onAccent else tokens.ink, bg)
                                BounzeBrutalCard(
                                    onClick = {
                                        val nextLevel = when {
                                            level < 0.05f -> 0.45f
                                            level < 0.70f -> 0.85f
                                            else -> 0f
                                        }
                                        ambientLevels = updater(nextLevel)
                                        ambientEngine.updateLevels(ambientLevels)
                                    },
                                    background = bg,
                                    borderColor = if (active) Color(0xFF111114) else tokens.border,
                                    shadowOffset = 2.dp,
                                    cornerRadius = 8.dp,
                                ) {
                                    Text(
                                        text = if (active) "$label ${(level * 100).roundToInt()}%" else label,
                                        color = fg,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            SoundLabTab.RINGTONE -> {
                item {
                    val startSec = (trimRange.start * totalTrackSec).roundToInt()
                    val endSec = (trimRange.endInclusive * totalTrackSec).roundToInt()
                    val clipLen = (endSec - startSec).coerceAtLeast(1)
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
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(18.dp))
                            Text("RINGTONE & SAMPLE TRIMMER", color = tokens.ink, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 11.sp)
                        }
                        Text(
                            text = currentSong?.let { "${it.title} - ${it.artist}" } ?: "Active Track Clip Deck",
                            color = tokens.ink,
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF12141C))
                                .border(2.dp, Color(0xFF111114), RoundedCornerShape(10.dp)),
                        ) {
                            val bars = 48
                            val bw = size.width / bars
                            for (i in 0 until bars) {
                                val frac = i / bars.toFloat()
                                val inside = frac in trimRange.start..trimRange.endInclusive
                                val amp = (0.24f + 0.68f * abs(sin(i * 0.55f + 0.4f)))
                                val bh = size.height * amp
                                drawRoundRect(
                                    color = if (inside) Color(0xFFCCFF00) else Color(0xFF454C61),
                                    topLeft = Offset(i * bw + 2f, (size.height - bh) * 0.5f),
                                    size = Size((bw - 4f).coerceAtLeast(2f), bh),
                                    cornerRadius = CornerRadius(3f, 3f),
                                )
                            }
                        }
                        RangeSlider(
                            value = trimRange,
                            onValueChange = { next ->
                                if (next.endInclusive - next.start >= 0.03f) trimRange = next
                            },
                            valueRange = 0f..1f,
                        )
                        Text(
                            text = "IN: ${startSec / 60}:${(startSec % 60).toString().padStart(2, '0')}  |  OUT: ${endSec / 60}:${(endSec % 60).toString().padStart(2, '0')}  |  CLIP: ${clipLen}s",
                            color = tokens.accent,
                            fontFamily = orngTokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Smooth Fade-In (300ms)", color = tokens.ink, fontSize = 12.5.sp)
                            Switch(checked = fadeInEnabled, onCheckedChange = { fadeInEnabled = it })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Smooth Fade-Out (500ms)", color = tokens.ink, fontSize = 12.5.sp)
                            Switch(checked = fadeOutEnabled, onCheckedChange = { fadeOutEnabled = it })
                        }
                        BounzeBrutalCard(
                            onClick = {
                                trimStatus = "Saved ${clipLen}s WAV trim cue (${startSec}s -> ${endSec}s, FadeIn=$fadeInEnabled, FadeOut=$fadeOutEnabled)."
                            },
                            background = tokens.accent,
                            borderColor = Color(0xFF111114),
                            shadowOffset = 3.dp,
                            cornerRadius = 10.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = tokens.onAccent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("LOCK WAV CLIP CUE", color = tokens.onAccent, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 12.sp)
                            }
                        }
                        Text(trimStatus, color = tokens.mutedInk, fontSize = 11.sp)
                    }
                }
            }

            SoundLabTab.VAULT -> {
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
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("ADD TO PHYSICAL COLLECTOR VAULT", color = tokens.ink, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 11.sp)
                        OutlinedTextField(
                            value = newTitle,
                            onValueChange = { newTitle = it },
                            label = { Text("Album / Release Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = newArtist,
                            onValueChange = { newArtist = it },
                            label = { Text("Artist Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = newNote,
                            onValueChange = { newNote = it },
                            label = { Text("Pressing / Edition Note (e.g. 180g Gatefold)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            listOf("Vinyl LP", "Cassette", "CD", "MiniDisc").forEach { fmt ->
                                val sel = newFormat == fmt
                                val bg = if (sel) tokens.accentSecondary else tokens.cardElevated
                                val fg = BounzeContrastGuard.ensureReadable(if (sel) Color(0xFF111114) else tokens.ink, bg)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(bg)
                                        .border(1.5.dp, Color(0xFF111114), RoundedCornerShape(7.dp))
                                        .clickable { newFormat = fmt }
                                        .padding(horizontal = 9.dp, vertical = 5.dp),
                                ) {
                                    Text(fmt, color = fg, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }
                        }
                        BounzeBrutalCard(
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
                            background = tokens.accent,
                            borderColor = Color(0xFF111114),
                            shadowOffset = 3.dp,
                            cornerRadius = 10.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(11.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.onAccent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("LOG PHYSICAL RELEASE", color = tokens.onAccent, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 12.sp)
                            }
                        }
                    }
                }

                items(vaultItems, key = { it.id }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bounzeBrutalSurface(
                                background = tokens.card,
                                borderColor = tokens.border,
                                shadowOffset = 3.dp,
                                cornerRadius = 12.dp,
                            )
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(tokens.accent)
                                    .border(2.dp, Color(0xFF111114), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Album, contentDescription = null, tint = tokens.onAccent, modifier = Modifier.size(22.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${item.format.uppercase()}  |  ${item.catalogCode}", color = tokens.accent, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp)
                                Text(item.title, color = tokens.ink, fontWeight = FontWeight.Black, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${item.artist}  •  ${item.pressingNote}", color = tokens.mutedInk, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFFFD84D), modifier = Modifier.size(16.dp))
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Delete",
                                tint = tokens.mutedInk,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable {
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
