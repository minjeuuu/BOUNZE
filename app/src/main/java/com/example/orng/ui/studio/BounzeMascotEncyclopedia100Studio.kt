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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.ui.BounzeFullBleedDialog
import com.example.ui.theme.LocalOrngTokens
import java.util.Locale

/**
 * 108 Collectible Audio-Reactive Bounzy Mascot Editions across 9 Series for BOUNZE!.
 * Every edition features its own colorway, headphone trim, signature accessory rig,
 * audio persona quote, live animated canvas preview, and 1-tap Equip persistence.
 */
object BounzeMascotEncyclopedia108 {

    data class MascotEditionSpec(
        val id: String,
        val name: String,
        val series: String,
        val bodyColor: Color,
        val accentColor: Color,
        val prop: BounzeSmartMascotMoodEngine.MascotPropOverride,
        val quote: String,
    )

    private val seriesSpecs: List<Triple<String, List<Pair<String, String>>, BounzeSmartMascotMoodEngine.MascotPropOverride>> = listOf(
        Triple(
            "CORE ACID",
            listOf(
                "Acid Original" to "The signature #CCFF00 studio mascot",
                "Neon Wink" to "Always locked to the downbeat",
                "Highlighter Pop" to "Press-proof neon edge energy",
                "Lime Turntable" to "Direct-drive 33 RPM pulse",
                "Citrus Spark" to "Crisp treble and punchy sub",
                "Electric Zest" to "High-voltage morning playlist",
                "Chartreuse Jam" to "Built for nonstop shuffle sessions",
                "Volt Beat" to "Pure kinetic bass response",
                "Laser Mint" to "Sharp studio clarity",
                "Glow Stick" to "Concert arena front-row vibe",
                "Hyper Lime" to "140+ BPM overdrive mode",
                "Solar Acid" to "Daylight neo-brutalist classic",
            ),
            BounzeSmartMascotMoodEngine.MascotPropOverride.AUTO,
        ),
        Triple(
            "VINYL & ANALOG",
            listOf(
                "Wax 180g" to "Warm heavyweight audiophile pressing",
                "Chrome Type-IV" to "Metal bias analog cassette soul",
                "Amber VU" to "Incandescent studio mastering needles",
                "Reel Master" to "15 IPS open-reel tape purist",
                "Dust Jacket" to "Crate-digging Sunday afternoon",
                "Tube Glow" to "Warm triode harmonic bloom",
                "Needle Drop" to "Crackling intro groove magic",
                "Phono Preamp" to "RIAA curve velvet dynamics",
                "Mono Press" to "1964 first-edition collector cut",
                "Gold Platter" to "Platinum milestone commemorative",
                "Smoked Acrylic" to "Clear deck mechanical elegance",
                "Copper Coil" to "Moving-coil cartridge precision",
            ),
            BounzeSmartMascotMoodEngine.MascotPropOverride.HEADPHONES_ONLY,
        ),
        Triple(
            "STAGE IDOL",
            listOf(
                "Encore Lightstick" to "Arena ocean waving in sync",
                "Fanchant King" to "Never misses the bridge cue",
                "Spotlight Center" to "Main vocalist high-note aura",
                "Photocard Holo" to "Prismatic first-press collectible",
                "Comeback Teaser" to "Midnight release countdown",
                "Soundcheck VIP" to "Backstage acoustic rehearsal",
                "Debut Single" to "Fresh rookie track energy",
                "B-Side Gem" to "Hidden track fan favorite",
                "Dance Break" to "Tempo switch precision lock",
                "Ballad Mic" to "Emotional acoustic encore",
                "Dome Tour" to "Sold-out stadium resonance",
                "CD-Only Bonus" to "Rare physical-disc treasure",
            ),
            BounzeSmartMascotMoodEngine.MascotPropOverride.MIC,
        ),
        Triple(
            "SYNTH & CYBER",
            listOf(
                "Neon Visor" to "2088 midnight synthwave cruiser",
                "Glitch Pulse" to "Bit-crushed hyperpop overdrive",
                "CRT Phosphor" to "Green scanline oscilloscope glow",
                "Laser Grid" to "Vector horizon perspective beat",
                "Chrome Signal" to "Liquid metallic synth arpeggio",
                "Sub-Zero 808" to "Deep cavernous sub-bass rumble",
                "Cyber Mint" to "Clean digital waveform precision",
                "Holo Prism" to "Refracted spectral harmonics",
                "Overclocked" to "24-bit 384 kHz lossless rush",
                "Modem Wave" to "Y2K desktop nostalgia beam",
                "Quantum Loop" to "Infinite seamless beat grid",
                "Static Bloom" to "Warm shoegaze distortion haze",
            ),
            BounzeSmartMascotMoodEngine.MascotPropOverride.CYBER_VISOR,
        ),
        Triple(
            "WORLD CITIES",
            listOf(
                "Manila Neon" to "Jeepney chrome & OPM midnight groove",
                "Shibuya Kissa" to "1984 Tokyo vinyl listening bar",
                "Seoul Hongdae" to "Late-night indie & pop busking",
                "Taipei Night" to "Warm Mandopop night-market lights",
                "Shanghai Bund" to "Skyline C-Pop synth elegance",
                "Valletta 2014" to "Mediterranean contest stage glow",
                "Milan Velvet" to "Italian acoustic ballad warmth",
                "London Soho" to "Basement pirate radio energy",
                "Berlin Club" to "Hypnotic 132 BPM warehouse pulse",
                "Paris Lo-Fi" to "Rainy balcony French touch",
                "Rio Bossa" to "Sunset coastal nylon guitar",
                "New York Crate" to "Classic boom-bap sample flip",
            ),
            BounzeSmartMascotMoodEngine.MascotPropOverride.SHADES,
        ),
        Triple(
            "STUDIO HARDWARE",
            listOf(
                "MPC Pad 16" to "Finger-drumming velocity slam",
                "MiniDisc MD" to "Sliding metal shutter click",
                "Walkman Blue" to "TPS-L2 portable tape legend",
                "Click Wheel" to "Haptic pocket library scroll",
                "Discman Ti" to "Anti-skip brushed titanium laser",
                "Dual DJ Jog" to "Crossfader seamless transition",
                "DMG 8-Bit" to "Dot-matrix chiptune nostalgia",
                "Boombox Twin" to "Shoulder-carried bass cannons",
                "FM Tuner" to "Warm analog broadcast needle",
                "USB Dongle" to "Bit-perfect pocket DAC output",
                "Patch Synth" to "Modular cable oscillator jam",
                "Studio Rack" to "31-band parametric precision",
            ),
            BounzeSmartMascotMoodEngine.MascotPropOverride.HEADPHONES_ONLY,
        ),
        Triple(
            "PASTEL ZINE",
            listOf(
                "Sakura Cream" to "Soft spring risograph print",
                "Matcha Milk" to "Calm study-timer companion",
                "Lavender Mist" to "Dreamy evening playlist mood",
                "Peach Soda" to "Bubbly summer pop chorus",
                "Sky Sorbet" to "Breezy open-window drive",
                "Butter Paper" to "Warm editorial zine stock",
                "Rose Quartz" to "Heartfelt acoustic dedication",
                "Mint Gelato" to "Fresh crisp morning shuffle",
                "Lilac Cassette" to "Hand-labeled mixtape gift",
                "Apricot Sun" to "Golden-hour rooftop session",
                "Cloud Vanilla" to "Weightless ambient focus",
                "Cotton Candy" to "Sweet nostalgic synth melody",
            ),
            BounzeSmartMascotMoodEngine.MascotPropOverride.HEARTS,
        ),
        Triple(
            "ARCADE CHAMPIONS",
            listOf(
                "Circle Pop SS" to "100% accuracy rhythm master",
                "MeloBeat 5-Lane" to "Fever multiplier unstoppable",
                "Block Drop Pro" to "Full-board 8x8 combo clear",
                "Bass Breaker" to "Fireball brick-smash streak",
                "Vinyl 2048" to "Golden master tile merged",
                "Groove Stack" to "Four-line cadence perfect drop",
                "Cable Snake" to "60 FPS neon grid champion",
                "Echo Pads" to "Zero-miss BPM memory streak",
                "Track Quiz Ace" to "Named the song in 1 second",
                "Lyric Drop Star" to "Knows every verse by heart",
                "Crate Flip" to "Photographic album art memory",
                "Pulse Tapper" to "Human metronome 0.0ms drift",
            ),
            BounzeSmartMascotMoodEngine.MascotPropOverride.CROWN,
        ),
        Triple(
            "AUDIOPHILE LEGENDS",
            listOf(
                "DSD256 Maestro" to "1-bit ultrasonic studio master",
                "FLAC 24/192" to "Uncompressed lossless fidelity",
                "Planar Magnetic" to "Fast transient detail king",
                "Balanced 4.4mm" to "Zero crosstalk channel separation",
                "Atmos Sphere" to "360-degree spatial soundstage",
                "AutoEQ Target" to "Harman curve calibrated ear",
                "Bauer Crossfeed" to "Natural speaker-like imaging",
                "EBU R128 Lock" to "Perfectly leveled dynamic range",
                "Midnight Sleep" to "Gentle fade-out lullaby guard",
                "Soft Rain 48k" to "Offline studio soundscape calm",
                "Brown Noise" to "Deep focus acoustic blanket",
                "Bounze Founder" to "Signature Matthew Corpuz edition",
            ),
            BounzeSmartMascotMoodEngine.MascotPropOverride.NIGHTCAP,
        ),
    )

    private val bodyPaletteCycle: List<Pair<Color, Color>> = listOf(
        Color(0xFFCCFF00) to Color(0xFFFF48B0),
        Color(0xFFFF76B8) to Color(0xFFCCFF00),
        Color(0xFF7CD4FF) to Color(0xFFFFD84D),
        Color(0xFFFFD84D) to Color(0xFF111114),
        Color(0xFF8CFF9B) to Color(0xFFFF48B0),
        Color(0xFFC7B8FF) to Color(0xFFCCFF00),
        Color(0xFFFF8A65) to Color(0xFF7CD4FF),
        Color(0xFF00F5B8) to Color(0xFFFF48B0),
        Color(0xFFFAF6EE) to Color(0xFFFF48B0),
        Color(0xFFFFB58A) to Color(0xFF111114),
        Color(0xFF60A5FA) to Color(0xFFCCFF00),
        Color(0xFFFB7185) to Color(0xFFFFD84D),
    )

    val all108Mascots: List<MascotEditionSpec> by lazy {
        buildList(108) {
            var globalIdx = 0
            seriesSpecs.forEach { (seriesName, entries, defaultProp) ->
                entries.forEachIndexed { localIdx, (title, quote) ->
                    val (bCol, aCol) = bodyPaletteCycle[(globalIdx + localIdx) % bodyPaletteCycle.size]
                    add(
                        MascotEditionSpec(
                            id = "bounzy_${globalIdx + 1}",
                            name = title,
                            series = seriesName,
                            bodyColor = bCol,
                            accentColor = aCol,
                            prop = defaultProp,
                            quote = quote,
                        ),
                    )
                    globalIdx++
                }
            }
        }
    }

    val seriesNames: List<String> = listOf("ALL") + seriesSpecs.map { it.first }
}

@Composable
fun BounzeMascotEncyclopedia108Dialog(
    isPlaying: Boolean,
    bpm: Int,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val tokens = LocalOrngTokens.current
    var query by remember { mutableStateOf("") }
    var activeSeries by remember { mutableStateOf("ALL") }
    var equippedId by remember { mutableStateOf("bounzy_1") }

    val filtered = remember(query, activeSeries) {
        val q = query.trim().lowercase(Locale.ROOT)
        BounzeMascotEncyclopedia108.all108Mascots.filter { m ->
            (activeSeries == "ALL" || m.series == activeSeries) &&
                (q.isEmpty() || m.name.lowercase(Locale.ROOT).contains(q) || m.series.lowercase(Locale.ROOT).contains(q) || m.quote.lowercase(Locale.ROOT).contains(q))
        }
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text("BOUNZY COLLECTOR VAULT", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                    Text("108 Reactive Mascots", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 22.sp, fontWeight = FontWeight.Black)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(tokens.palette.surface).border(2.dp, tokens.palette.borderColor, CircleShape).clickable(onClick = onDismiss),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.palette.ink)
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.palette.surface)
                    .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(18.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text("Search all 108 Bounzy editions...", color = tokens.palette.inkMuted, fontSize = 13.sp)
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = tokens.palette.ink, fontSize = 13.5.sp),
                        cursorBrush = SolidColor(tokens.palette.ink),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                BounzeMascotEncyclopedia108.seriesNames.forEach { s ->
                    val on = activeSeries == s
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (on) Color(0xFFCCFF00) else tokens.palette.surface)
                            .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                            .clickable { activeSeries = s }
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                    ) {
                        Text(s, color = if (on) Color(0xFF111114) else tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                items(filtered.chunked(2), key = { it.first().id }) { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { m ->
                            val equipped = equippedId == m.id
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(tokens.palette.surface)
                                    .border(if (equipped) 2.6.dp else 1.5.dp, if (equipped) Color(0xFFCCFF00) else tokens.palette.borderColor, RoundedCornerShape(16.dp))
                                    .clickable {
                                        equippedId = m.id
                                        BounzeSmartMascotMoodEngine.saveWardrobe(context, m.bodyColor, m.accentColor, m.prop.id)
                                        onShowToast("Equipped ${m.name} (${m.series})")
                                    }
                                    .padding(10.dp),
                            ) {
                                BounzeRedesignedSmartMascot(
                                    isPlaying = isPlaying || equipped,
                                    bpm = bpm,
                                    bodyColor = m.bodyColor,
                                    accentColor = m.accentColor,
                                    propOverride = m.prop,
                                    darkBackdrop = tokens.palette.isDark,
                                    size = 64.dp,
                                )
                                Text(m.name, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 13.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                Text(m.quote, color = tokens.palette.inkMuted, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (equipped) Color(0xFFCCFF00) else tokens.palette.surface2)
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                ) {
                                    Text(if (equipped) "EQUIPPED" else m.series, color = if (equipped) Color(0xFF111114) else tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 8.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
