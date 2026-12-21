package com.music.bitchord.ui.bounze.fusion

import android.content.Context
import android.media.MediaPlayer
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.music.bitchord.ui.bounze.BounzeMascotCanvas
import com.music.bitchord.ui.bounze.BounzyMood
import com.music.bitchord.ui.bounze.LocalOrngTokens
import com.music.bitchord.ui.theme.LocalBounzeTokens
import com.music.bitchord.ui.theme.bounzeBrutalSurface
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

enum class BounzeFusionStudioPage(val label: String) {
    OFFLINE_PACKS("40 Studio Packs"),
    MASCOTS_108("108 Mascots"),
    TICKET_AND_BEDSIDE("Ticket & Clock"),
    AUTOEQ_AND_LANGS("AutoEQ & 1,406 Langs"),
    ARROW_GUIDES("Arrow Guides"),
    POWER_TOOLBOX("Power Toolbox"),
    PLATFORMS_24("24 Platforms"),
}

private data class OfflineStudioPackItem(
    val id: String,
    val title: String,
    val category: String,
    val assetPath: String,
    val subtitle: String,
)

private val all40OfflineStudioPacks: List<OfflineStudioPackItem> = listOf(
    OfflineStudioPackItem("amb_1", "Monsoon Rain", "AMBIENT", "studio_packs/ambient/monsoon_rain.wav", "48 kHz Stereo Focus Soundscape"),
    OfflineStudioPackItem("amb_2", "Vinyl Crackle", "AMBIENT", "studio_packs/ambient/vinyl_crackle.wav", "48 kHz Warm Analog Dust"),
    OfflineStudioPackItem("amb_3", "Tape Hiss", "AMBIENT", "studio_packs/ambient/tape_hiss.wav", "48 kHz Type-IV Cassette Floor"),
    OfflineStudioPackItem("amb_4", "Ocean Surf", "AMBIENT", "studio_packs/ambient/ocean_surf.wav", "48 kHz Rolling Coastal Swell"),
    OfflineStudioPackItem("amb_5", "Forest Wind", "AMBIENT", "studio_packs/ambient/forest_wind.wav", "48 kHz Pine Canopy Breeze"),
    OfflineStudioPackItem("amb_6", "Cafe Ambience", "AMBIENT", "studio_packs/ambient/cafe_ambience.wav", "48 kHz Warm Studio Chatter"),
    OfflineStudioPackItem("amb_7", "Distant Thunder", "AMBIENT", "studio_packs/ambient/distant_thunder.wav", "48 kHz Sub-Bass Storm Roll"),
    OfflineStudioPackItem("amb_8", "40 Hz Binaural Focus", "AMBIENT", "studio_packs/ambient/binaural_40hz_focus.wav", "48 kHz Gamma Concentration"),
    OfflineStudioPackItem("amb_9", "10 Hz Alpha Calm", "AMBIENT", "studio_packs/ambient/alpha_10hz_calm.wav", "48 kHz Relaxed Creative Flow"),
    OfflineStudioPackItem("amb_10", "6 Hz Theta Sleep", "AMBIENT", "studio_packs/ambient/theta_6hz_sleep.wav", "48 kHz Deep Rest Drone"),
    OfflineStudioPackItem("amb_11", "Warm Analog Pad", "AMBIENT", "studio_packs/ambient/warm_analog_pad.wav", "48 kHz Harmonic Synth Bed"),
    OfflineStudioPackItem("amb_12", "Pink Noise", "AMBIENT", "studio_packs/ambient/pink_noise.wav", "48 kHz 1/f Acoustic Masking"),
    OfflineStudioPackItem("amb_13", "Brown Noise", "AMBIENT", "studio_packs/ambient/brown_noise.wav", "48 kHz Deep Velvet Sub Noise"),
    OfflineStudioPackItem("amb_14", "Orbital Cabin", "AMBIENT", "studio_packs/ambient/orbital_cabin.wav", "48 kHz Spacecraft Hum"),
    OfflineStudioPackItem("ir_1", "Tokyo Jazz Club IR", "REVERB IR", "studio_packs/ir/tokyo_jazz_club.wav", "RT60 1.8s Intimate Wood"),
    OfflineStudioPackItem("ir_2", "Vienna Concert Hall IR", "REVERB IR", "studio_packs/ir/vienna_concert_hall.wav", "RT60 3.4s Golden Shoebox"),
    OfflineStudioPackItem("ir_3", "Abbey Plate Studio IR", "REVERB IR", "studio_packs/ir/abbey_plate_studio.wav", "RT60 2.1s Steel Vocal Plate"),
    OfflineStudioPackItem("ir_4", "Berlin Warehouse IR", "REVERB IR", "studio_packs/ir/berlin_concrete_warehouse.wav", "RT60 2.9s Industrial Tail"),
    OfflineStudioPackItem("ir_5", "Kyoto Wood Pavilion IR", "REVERB IR", "studio_packs/ir/kyoto_wood_pavilion.wav", "RT60 1.5s Warm Cedar"),
    OfflineStudioPackItem("ir_6", "Cathedral Nave IR", "REVERB IR", "studio_packs/ir/cathedral_nave.wav", "RT60 4.2s Vast Stone"),
    OfflineStudioPackItem("ir_7", "Spring Tank 63 IR", "REVERB IR", "studio_packs/ir/spring_tank_63.wav", "RT60 1.6s Vintage Surf"),
    OfflineStudioPackItem("ir_8", "Car Cabin Reference IR", "REVERB IR", "studio_packs/ir/car_cabin_reference.wav", "RT60 0.7s Tight Interior"),
    OfflineStudioPackItem("ir_9", "Mastering Control Room IR", "REVERB IR", "studio_packs/ir/mastering_control_room.wav", "RT60 0.9s Neutral Studio"),
    OfflineStudioPackItem("ir_10", "Seoul Arena Live IR", "REVERB IR", "studio_packs/ir/seoul_arena_live.wav", "RT60 3.6s Stadium Crowd"),
    OfflineStudioPackItem("ir_11", "Bedroom Lo-Fi Booth IR", "REVERB IR", "studio_packs/ir/bedroom_lofi_booth.wav", "RT60 0.8s Dry Vocal"),
    OfflineStudioPackItem("ir_12", "Subterranean Chamber IR", "REVERB IR", "studio_packs/ir/subterranean_chamber.wav", "RT60 3.1s Echo Vault"),
    OfflineStudioPackItem("ir_13", "Broadcast Vocal Booth IR", "REVERB IR", "studio_packs/ir/broadcast_vocal_booth.wav", "RT60 0.6s Radio Close"),
    OfflineStudioPackItem("ir_14", "Vinyl Lounge IR", "REVERB IR", "studio_packs/ir/vinyl_listening_lounge.wav", "RT60 1.3s Hi-Fi Living Room"),
    OfflineStudioPackItem("ir_15", "Spatial Stage Wide IR", "REVERB IR", "studio_packs/ir/dolby_stage_wide.wav", "RT60 2.4s Cinema Atmos"),
    OfflineStudioPackItem("ir_16", "Neon Club Mainroom IR", "REVERB IR", "studio_packs/ir/neon_club_mainroom.wav", "RT60 2.6s Club System"),
    OfflineStudioPackItem("cal_1", "Log Sweep 20Hz-20kHz", "CALIBRATION", "studio_packs/calibration/log_sweep_20hz_20khz.wav", "Full-Range DAC Frequency Check"),
    OfflineStudioPackItem("cal_2", "Sub-Bass 20Hz-120Hz", "CALIBRATION", "studio_packs/calibration/sub_bass_20hz_120hz.wav", "Low-End Driver Excursion Test"),
    OfflineStudioPackItem("cal_3", "Left / Right Channel ID", "CALIBRATION", "studio_packs/calibration/channel_left_right_id.wav", "Alternating L/R Stereo Check"),
    OfflineStudioPackItem("cal_4", "Phase Polarity Check", "CALIBRATION", "studio_packs/calibration/phase_polarity_check.wav", "In-Phase vs Inverted Polarity"),
    OfflineStudioPackItem("cal_5", "Reference 1 kHz Tone", "CALIBRATION", "studio_packs/calibration/reference_1khz_0dbfs.wav", "Studio Gain Reference"),
    OfflineStudioPackItem("cal_6", "Concert A 440 Hz", "CALIBRATION", "studio_packs/calibration/reference_440hz_concert.wav", "Pitch Tuning Reference"),
    OfflineStudioPackItem("cal_7", "Pink Noise Burn-In", "CALIBRATION", "studio_packs/calibration/pink_noise_burnin.wav", "Headphone Driver Conditioning"),
    OfflineStudioPackItem("cal_8", "White Noise Transients", "CALIBRATION", "studio_packs/calibration/white_noise_transient.wav", "Impulse & Treble Air Test"),
    OfflineStudioPackItem("cal_9", "Stereo Imaging Pan", "CALIBRATION", "studio_packs/calibration/stereo_imaging_pan.wav", "Soundstage Width Sweep"),
    OfflineStudioPackItem("cal_10", "Dynamic Range Steps", "CALIBRATION", "studio_packs/calibration/dynamic_range_steps.wav", "6 dB Stepped Headroom Test"),
)

private data class MascotVaultSpec(
    val id: String,
    val name: String,
    val series: String,
    val accent: Color,
    val secondary: Color,
    val mood: BounzyMood,
)

private val all108MascotEditions: List<MascotVaultSpec> = run {
    val seriesDefs = listOf(
        Triple("CORE ACID", Color(0xFFCCFF00), Color(0xFFFF4D9E)),
        Triple("VINYL ANALOG", Color(0xFFFFD84D), Color(0xFF7CD4FF)),
        Triple("STAGE IDOL", Color(0xFFFF9DE2), Color(0xFFCCFF00)),
        Triple("CYBER DAC", Color(0xFF7CD4FF), Color(0xFFC7B8FF)),
        Triple("ARCADE 8-BIT", Color(0xFF8CFF9B), Color(0xFFFF6B6B)),
        Triple("LATE NIGHT", Color(0xFFC7B8FF), Color(0xFF7CD4FF)),
        Triple("PRESS ZINE", Color(0xFFFF785A), Color(0xFFCCFF00)),
        Triple("WORLD GLOBE", Color(0xFF5EEAD4), Color(0xFFFFD84D)),
        Triple("COLLECTOR GOLD", Color(0xFFFFB58A), Color(0xFFFF4D9E)),
    )
    val moods = BounzyMood.entries
    val editions = listOf("Original", "Pulse", "Turbo", "Vinyl", "Encore", "Chrome", "Prism", "Wave", "Remix", "Acoustic", "Studio", "Legend")
    val out = ArrayList<MascotVaultSpec>(108)
    var n = 1
    seriesDefs.forEachIndexed { sIdx, (series, acc, sec) ->
        editions.forEachIndexed { eIdx, ed ->
            out.add(
                MascotVaultSpec(
                    id = "bounzy_$n",
                    name = "$series $ed",
                    series = series,
                    accent = acc,
                    secondary = sec,
                    mood = moods[(sIdx * 3 + eIdx) % moods.size],
                ),
            )
            n++
        }
    }
    out
}

@Composable
fun BounzeFlagshipStudiosHubDialog(
    initialPage: BounzeFusionStudioPage,
    listenerName: String?,
    onDismiss: () -> Unit,
) {
    val tokens = LocalBounzeTokens.current
    val orngTokens = LocalOrngTokens.current
    var activePage by remember(initialPage) { mutableStateOf(initialPage) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.background)
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.accent)
                    .border(2.dp, Color(0xFF111114))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "BOUNZE! FUSION STUDIO",
                        color = tokens.onAccent.copy(alpha = 0.78f),
                        fontFamily = orngTokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.5.sp,
                    )
                    Text(
                        text = activePage.label,
                        color = tokens.onAccent,
                        fontFamily = orngTokens.displayFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 20.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(tokens.card)
                        .border(2.dp, Color(0xFF111114), CircleShape)
                        .clickable(onClick = onDismiss),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.ink, modifier = Modifier.size(18.dp))
                }
            }

            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                when (activePage) {
                    BounzeFusionStudioPage.OFFLINE_PACKS -> OfflinePacks40PlayerPanel()
                    BounzeFusionStudioPage.MASCOTS_108 -> Mascots108VaultPanel()
                    BounzeFusionStudioPage.TICKET_AND_BEDSIDE -> TicketAndBedsidePanel(listenerName = listenerName)
                    BounzeFusionStudioPage.AUTOEQ_AND_LANGS -> AutoEqAndWorldLanguagesPanel()
                    BounzeFusionStudioPage.ARROW_GUIDES -> InteractiveArrowGuides12Panel(onFinish = onDismiss)
                    BounzeFusionStudioPage.POWER_TOOLBOX -> PowerToolboxPanel()
                    BounzeFusionStudioPage.PLATFORMS_24 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp),
                        ) {
                            com.music.bitchord.ui.bounze.BounzeMultiPlatformAuthSection()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OfflinePacks40PlayerPanel() {
    val context = LocalContext.current
    val tokens = LocalBounzeTokens.current
    val orngTokens = LocalOrngTokens.current
    var category by remember { mutableStateOf("ALL") }
    var playingId by remember { mutableStateOf<String?>(null) }
    var statusMsg by remember { mutableStateOf("All 40 studio 48 kHz WAV packs are bundled offline inside BOUNZE!.") }
    val mediaPlayerRef = remember { mutableStateOf<MediaPlayer?>(null) }

    fun stopPack() {
        runCatching {
            mediaPlayerRef.value?.stop()
            mediaPlayerRef.value?.release()
        }
        mediaPlayerRef.value = null
        playingId = null
    }

    fun playPack(pack: OfflineStudioPackItem) {
        if (playingId == pack.id) {
            stopPack()
            statusMsg = "Stopped ${pack.title}"
            return
        }
        stopPack()
        runCatching {
            val afd = context.assets.openFd(pack.assetPath)
            val mp = MediaPlayer().apply {
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                isLooping = true
                prepare()
                start()
            }
            mediaPlayerRef.value = mp
            playingId = pack.id
            statusMsg = "Playing offline 48 kHz pack: ${pack.title}"
        }.onFailure { err ->
            statusMsg = "Could not load ${pack.title}: ${err.message}"
        }
    }

    DisposableEffect(Unit) {
        onDispose { stopPack() }
    }

    val filtered = remember(category) {
        if (category == "ALL") all40OfflineStudioPacks
        else all40OfflineStudioPacks.filter { it.category == category }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().padding(16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("ALL", "AMBIENT", "REVERB IR", "CALIBRATION").forEach { cat ->
                val sel = category == cat
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) tokens.accent else tokens.card)
                        .border(1.8.dp, tokens.border, RoundedCornerShape(10.dp))
                        .clickable { category = cat }
                        .padding(vertical = 8.dp),
                ) {
                    Text(cat, color = if (sel) tokens.onAccent else tokens.ink, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp, maxLines = 1)
                }
            }
        }

        Text(statusMsg, color = tokens.mutedInk, fontFamily = orngTokens.monoFont, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            itemsIndexed(filtered, key = { idx, p -> "pack_${idx}_${p.id}" }) { _, pack ->
                val isPlaying = playingId == pack.id
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(13.dp))
                        .background(if (isPlaying) tokens.accent.copy(alpha = 0.22f) else tokens.card)
                        .border(if (isPlaying) 2.2.dp else 1.5.dp, if (isPlaying) tokens.accent else tokens.border, RoundedCornerShape(13.dp))
                        .clickable { playPack(pack) }
                        .padding(12.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (isPlaying) tokens.accent else tokens.cardElevated)
                            .border(1.8.dp, tokens.border, CircleShape),
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = if (isPlaying) tokens.onAccent else tokens.ink,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(pack.title, color = tokens.ink, fontWeight = FontWeight.Black, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${pack.category} | ${pack.subtitle}", color = tokens.mutedInk, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun Mascots108VaultPanel() {
    val context = LocalContext.current
    val tokens = LocalBounzeTokens.current
    val orngTokens = LocalOrngTokens.current
    val sp = remember { context.getSharedPreferences("bounze_mascot_108_vault", Context.MODE_PRIVATE) }
    var equippedId by remember { mutableStateOf(sp.getString("equipped_id", "bounzy_1").orEmpty()) }
    var query by remember { mutableStateOf("") }

    val filtered = remember(query) {
        val q = query.trim().lowercase(Locale.US)
        if (q.isEmpty()) all108MascotEditions
        else all108MascotEditions.filter { it.name.lowercase(Locale.US).contains(q) || it.series.lowercase(Locale.US).contains(q) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.card)
                .border(1.8.dp, tokens.border, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = tokens.mutedInk, modifier = Modifier.size(18.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) Text("Search all 108 Bounzy mascots...", color = tokens.mutedInk, fontSize = 13.sp)
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = tokens.ink, fontSize = 13.5.sp),
                    cursorBrush = SolidColor(tokens.ink),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
            itemsIndexed(filtered.chunked(2), key = { idx, pair -> "m108_${idx}_${pair.first().id}" }) { _, pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    pair.forEach { item ->
                        val eq = equippedId == item.id
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(tokens.card)
                                .border(if (eq) 2.5.dp else 1.5.dp, if (eq) tokens.accent else tokens.border, RoundedCornerShape(14.dp))
                                .clickable {
                                    equippedId = item.id
                                    sp.edit().putString("equipped_id", item.id).apply()
                                }
                                .padding(10.dp),
                        ) {
                            BounzeMascotCanvas(
                                mood = item.mood,
                                accentColor = item.accent,
                                secondaryColor = item.secondary,
                                forceLightRim = tokens.isDark,
                                beatPulse = if (eq) 0.72f else 0.25f,
                                modifier = Modifier.size(62.dp),
                            )
                            Text(item.name, color = tokens.ink, fontWeight = FontWeight.Black, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (eq) tokens.accent else tokens.cardElevated)
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                            ) {
                                Text(if (eq) "EQUIPPED" else item.series, color = if (eq) tokens.onAccent else tokens.mutedInk, fontFamily = orngTokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun TicketAndBedsidePanel(listenerName: String?) {
    val tokens = LocalBounzeTokens.current
    val orngTokens = LocalOrngTokens.current
    var mode by remember { mutableIntStateOf(0) }
    var nowClock by remember { mutableStateOf("") }
    var nowDate by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val tf = SimpleDateFormat("HH:mm:ss", Locale.US)
        val df = SimpleDateFormat("EEE, MMM dd yyyy", Locale.US)
        while (true) {
            val d = Date()
            nowClock = tf.format(d)
            nowDate = df.format(d).uppercase(Locale.US)
            delay(1000L)
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(0 to "CONCERT TICKET PASS", 1 to "BEDSIDE NIGHTSTAND CLOCK").forEach { (idx, lbl) ->
                val sel = mode == idx
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) tokens.accent else tokens.card)
                        .border(2.dp, tokens.border, RoundedCornerShape(10.dp))
                        .clickable { mode = idx }
                        .padding(vertical = 10.dp),
                ) {
                    Text(lbl, color = if (sel) tokens.onAccent else tokens.ink, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp)
                }
            }
        }

        if (mode == 0) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .bounzeBrutalSurface(background = Color(0xFF141622), borderColor = tokens.accent, shadowOffset = 5.dp, cornerRadius = 18.dp)
                    .padding(20.dp),
            ) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("BOUNZE! VIP AUDIO PASS", color = tokens.accent, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 11.sp)
                    Text("HI-RES 24-BIT", color = Color(0xFF7CD4FF), fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp)
                }
                Text(
                    text = (listenerName?.takeIf { it.isNotBlank() } ?: "BOUNZE! LISTENER").uppercase(Locale.US),
                    color = Color.White,
                    fontFamily = orngTokens.displayFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 26.sp,
                )
                Text("ADMIT ONE | ALL ACCESS STUDIO DECK | $nowDate", color = Color(0xFFCBD5E1), fontFamily = orngTokens.monoFont, fontSize = 11.sp)
                Canvas(modifier = Modifier.fillMaxWidth().height(54.dp)) {
                    val bars = 38
                    val bw = size.width / bars
                    for (i in 0 until bars) {
                        val w = if ((i * 7 + 3) % 3 == 0) bw * 0.72f else bw * 0.36f
                        drawRect(Color.White, Offset(i * bw, 4f), androidx.compose.ui.geometry.Size(w, size.height - 8f))
                    }
                }
                Text("BNZ-2026-V130-MATTHEW-CORPUZ", color = tokens.accent, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF07080C))
                    .border(2.4.dp, tokens.accent, RoundedCornerShape(22.dp))
                    .padding(vertical = 48.dp, horizontal = 20.dp),
            ) {
                Text(nowDate, color = Color(0xFF7CD4FF), fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 12.sp)
                Text(nowClock, color = tokens.accent, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 52.sp)
                Text("BOUNZE! BEDSIDE MODE | ZERO GLARE", color = Color(0xFF94A3B8), fontFamily = orngTokens.monoFont, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun AutoEqAndWorldLanguagesPanel() {
    val tokens = LocalBounzeTokens.current
    val orngTokens = LocalOrngTokens.current
    var tab by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(0 to "60+ AUTOEQ HEADPHONES", 1 to "${BounzeWorldLanguagesAndTransliterationRegistry.totalLanguageCount} LANGUAGES").forEach { (i, lbl) ->
                val sel = tab == i
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) tokens.accent else tokens.card)
                        .border(2.dp, tokens.border, RoundedCornerShape(10.dp))
                        .clickable { tab = i; query = "" }
                        .padding(vertical = 10.dp),
                ) {
                    Text(lbl, color = if (sel) tokens.onAccent else tokens.ink, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp)
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.card)
                .border(1.8.dp, tokens.border, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = tokens.mutedInk, modifier = Modifier.size(18.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) Text(if (tab == 0) "Search Sony, Sennheiser, Moondrop, AirPods..." else "Search 1,406 world languages...", color = tokens.mutedInk, fontSize = 13.sp)
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = tokens.ink, fontSize = 13.5.sp),
                    cursorBrush = SolidColor(tokens.ink),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (tab == 0) {
            val profiles = remember(query) { BounzeAutoEqMasterDatabase.search(query) }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                itemsIndexed(profiles, key = { idx, p -> "aeq_${idx}_${p.id}" }) { _, p ->
                    Column(
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.card)
                            .border(1.5.dp, tokens.border, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("${p.brand} ${p.model}", color = tokens.ink, fontWeight = FontWeight.Black, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            Text(p.formFactor, color = tokens.accent, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp)
                        }
                        Text(
                            text = "Preamp ${p.preampDb} dB | ${p.bands.joinToString("  ") { "${it.freqHz.toInt()}Hz:${if (it.gainDb >= 0) "+" else ""}${it.gainDb}" }}",
                            color = tokens.mutedInk,
                            fontFamily = orngTokens.monoFont,
                            fontSize = 10.sp,
                        )
                    }
                }
            }
        } else {
            val langs = remember(query) { BounzeWorldLanguagesAndTransliterationRegistry.search(query).take(250) }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                itemsIndexed(langs, key = { idx, l -> "wl_${idx}_${l.isoCode}" }) { _, l ->
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(11.dp))
                            .background(tokens.card)
                            .border(1.4.dp, tokens.border, RoundedCornerShape(11.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${l.englishName} (${l.nativeName})", color = tokens.ink, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${l.region} | ${l.scriptFamily}", color = tokens.mutedInk, fontSize = 10.5.sp)
                        }
                        Text(l.isoCode.uppercase(Locale.US), color = tokens.accent, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveArrowGuides12Panel(onFinish: () -> Unit) {
    val tokens = LocalBounzeTokens.current
    val orngTokens = LocalOrngTokens.current
    val steps = remember {
        listOf(
            Triple("01 / HUB", "Editorial Music & Video Hub", "Browse Jump Back In, personalized shelves, charts, official music videos, and curated archives."),
            Triple("02 / ARTIST", "Full-Bleed Artist Profiles", "Enjoy animated portraits, white transparent artist logos, expandable bios, and full discographies."),
            Triple("03 / ALBUMS", "Framed Album Sleeves & Canvas", "Play albums with Other Versions, More by Artist, animated video covers, and numbered tracklists."),
            Triple("04 / STAGES", "34+ Now Playing Stages", "Switch between Photoreal Vinyl, Tape Deck, Poster, Morphing Glow, Cassette, MiniDisc, and Click-Wheel."),
            Triple("05 / LYRICS", "1,406-Language Syllable Lyrics", "Sing along with syllable glow sweep, phonetic romanization, translation, and Hangul readings."),
            Triple("06 / PACKS", "40 Bundled 48 kHz Offline Packs", "Play seamless rain, vinyl crackle, binaural focus, acoustic reverb IRs, and DAC sweeps offline."),
            Triple("07 / AUDIO", "Bit-Perfect DAC, DSD & AutoEQ", "Load 60+ calibrated AutoEQ headphone curves, FFmpeg/DSD decoding, Crossmix DJ, and parametric EQ."),
            Triple("08 / GLOBE", "3D World Broadcast Globe & TV", "Spin 247 countries for live FM, lossless FLAC radio, and 63+ global IPTV/FAST channel directories."),
            Triple("09 / SOCIAL", "Open Aux & Ricochet P2P", "Host synchronized live listening rooms or beam full tracks offline between nearby devices."),
            Triple("10 / ARCADE", "15 Touch-First BOUNZE! Games", "Play rhythm & arcade classics locked straight to your active track's BPM."),
            Triple("11 / MASCOTS", "108 Reactive Bounzy Mascots", "Equip from 108 audio-reactive mascot editions, Concert Ticket Passes, and Bedside Clock mode."),
            Triple("12 / SYNC", "24-Platform Real WebView Sign-In", "Sign in directly with official in-app WebView login for YouTube Music, Spotify, Apple, TIDAL & more."),
        )
    }
    var idx by remember { mutableIntStateOf(0) }
    val cur = steps[idx]

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize().padding(20.dp),
    ) {
        Canvas(modifier = Modifier.size(130.dp, 68.dp)) {
            val w = size.width
            val h = size.height
            val p = Path().apply {
                moveTo(w * 0.2f, h * 0.8f)
                quadraticTo(w * 0.5f, h * 0.1f, w * 0.82f, h * 0.25f)
            }
            drawPath(p, tokens.accent, style = Stroke(8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawCircle(tokens.accent, 9f, Offset(w * 0.82f, h * 0.25f))
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .bounzeBrutalSurface(background = tokens.card, borderColor = tokens.border, shadowOffset = 4.dp, cornerRadius = 18.dp)
                .padding(20.dp),
        ) {
            Text(cur.first, color = tokens.accent, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 11.sp)
            Text(cur.second, color = tokens.ink, fontFamily = orngTokens.displayFont, fontWeight = FontWeight.Black, fontSize = 22.sp)
            Text(cur.third, color = tokens.mutedInk, fontSize = 14.sp, lineHeight = 20.sp)
        }
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            if (idx > 0) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(0.4f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.card)
                        .border(2.dp, tokens.border, RoundedCornerShape(12.dp))
                        .clickable { idx-- }
                        .padding(vertical = 13.dp),
                ) {
                    Text("PREV", color = tokens.ink, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 12.sp)
                }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.accent)
                    .border(2.dp, Color(0xFF111114), RoundedCornerShape(12.dp))
                    .clickable { if (idx < steps.lastIndex) idx++ else onFinish() }
                    .padding(vertical = 13.dp),
            ) {
                Text(
                    text = if (idx < steps.lastIndex) "NEXT (${idx + 2}/12)" else "FINISH TOUR",
                    color = tokens.onAccent,
                    fontFamily = orngTokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp,
                )
            }
        }
    }
}

@Composable
private fun PowerToolboxPanel() {
    val context = LocalContext.current
    val tokens = LocalBounzeTokens.current
    val orngTokens = LocalOrngTokens.current
    var plainText by remember { mutableStateOf("BOUNZE! Studio Track Note") }
    var secretKey by remember { mutableStateOf("bounze-studio-key") }
    var outputText by remember { mutableStateOf("Ready: AES-256-GCM Vault, Backup Export & Broadcast Feeds") }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .bounzeBrutalSurface(background = tokens.card, borderColor = tokens.border, shadowOffset = 3.dp, cornerRadius = 14.dp)
                .padding(14.dp),
        ) {
            Text("AES-256-GCM TEXT VAULT & BACKUP", color = tokens.accent, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp)
            Box(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(tokens.cardElevated).border(1.5.dp, tokens.border, RoundedCornerShape(10.dp)).padding(10.dp),
            ) {
                BasicTextField(
                    value = plainText,
                    onValueChange = { plainText = it },
                    textStyle = TextStyle(color = tokens.ink, fontSize = 13.sp),
                    cursorBrush = SolidColor(tokens.ink),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(tokens.accent)
                        .border(2.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                        .clickable {
                            outputText = runCatching {
                                val keyBytes = java.security.MessageDigest.getInstance("SHA-256").digest(secretKey.toByteArray())
                                val iv = ByteArray(12).also { java.security.SecureRandom().nextBytes(it) }
                                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                                cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(128, iv))
                                val enc = cipher.doFinal(plainText.toByteArray())
                                "AES256:" + android.util.Base64.encodeToString(iv + enc, android.util.Base64.NO_WRAP)
                            }.getOrElse { "Encrypt error: ${it.message}" }
                        }
                        .padding(vertical = 10.dp),
                ) {
                    Text("ENCRYPT AES-256", color = tokens.onAccent, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF7CD4FF))
                        .border(2.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                        .clickable {
                            val saved = BounzeFullBackupAndLyricsCalibrationEngine.exportFullBackupArchive(context)
                            outputText = if (saved != null) "Exported .bounze backup: ${saved.absolutePath}" else "Backup export failed"
                        }
                        .padding(vertical = 10.dp),
                ) {
                    Text("EXPORT .BOUNZE", color = Color(0xFF111114), fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp)
                }
            }
            Text(outputText, color = tokens.mutedInk, fontFamily = orngTokens.monoFont, fontSize = 10.5.sp)
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .bounzeBrutalSurface(background = tokens.card, borderColor = tokens.border, shadowOffset = 3.dp, cornerRadius = 14.dp)
                .padding(14.dp),
        ) {
            Text("LIVE BROADCAST DIRECTORIES (${BounzeGlobalBroadcastSuperDirectory.tvDirectoryFeeds.size} FEEDS)", color = tokens.accent, fontFamily = orngTokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp)
            BounzeGlobalBroadcastSuperDirectory.tvDirectoryFeeds.take(12).forEach { feed ->
                Text("${feed.regionOrCategory} | ${feed.title}", color = tokens.ink, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
