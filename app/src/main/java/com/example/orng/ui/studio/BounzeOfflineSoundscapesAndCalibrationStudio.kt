package com.example.orng.ui.studio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.system.BounzeCastAndDlnaDiscoveryEngine
import com.example.orng.system.BounzeCloudBackupSyncEngine
import com.example.orng.ui.BounzeFullBleedDialog
import com.example.orng.ui.BrutalModalTopHeader
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.launch

/**
 * Registry of BOUNZE!'s 40 bundled 48 kHz Offline Studio Audio Assets:
 *  - 14 Seamless Ambient Focus Soundscapes (`studio_packs/ambient/` WAVs)
 *  - 16 Studio Convolution Reverb Impulse Responses (`studio_packs/ir/` WAVs)
 *  - 10 Audiophile Headphone / IEM / DAC Calibration Reference Sweeps (`studio_packs/calibration/` WAVs)
 */
object BounzeOfflineStudioPacksCatalog {

    data class StudioAudioAsset(
        val id: String,
        val title: String,
        val subtitle: String,
        val assetPath: String,
        val category: String, // AMBIENT, IR, CALIBRATION
        val accentHex: Long,
        val seamlessLoop: Boolean = true,
    )

    val ambientSoundscapes: List<StudioAudioAsset> = listOf(
        StudioAudioAsset("amb_rain", "Monsoon Rooftop Rain", "48 kHz Stereo Seamless Loop", "studio_packs/ambient/monsoon_rain.wav", "AMBIENT", 0xFF7CD4FF),
        StudioAudioAsset("amb_vinyl", "Warm Vinyl Crackle", "Analog Lathe Dust & Surface Warmth", "studio_packs/ambient/vinyl_crackle.wav", "AMBIENT", 0xFFFFD84D),
        StudioAudioAsset("amb_tape", "Studio Master Tape Hiss", "15 IPS Reel Bias Noise Floor", "studio_packs/ambient/tape_hiss.wav", "AMBIENT", 0xFFFF9F68),
        StudioAudioAsset("amb_ocean", "Pacific Midnight Surf", "Slow Swell Wide Stereo Waves", "studio_packs/ambient/ocean_surf.wav", "AMBIENT", 0xFF6EE7B7),
        StudioAudioAsset("amb_forest", "Cedar Forest Wind", "Soft High-Canopy Breeze", "studio_packs/ambient/forest_wind.wav", "AMBIENT", 0xFF8CFF9B),
        StudioAudioAsset("amb_cafe", "Espresso Bar Murmur", "Warm Acoustic Room Ambience", "studio_packs/ambient/cafe_ambience.wav", "AMBIENT", 0xFFFFB86C),
        StudioAudioAsset("amb_thunder", "Distant Rolling Thunder", "Deep Sub-Bass Storm Horizon", "studio_packs/ambient/distant_thunder.wav", "AMBIENT", 0xFFC7B8FF),
        StudioAudioAsset("amb_binaural40", "40 Hz Gamma Focus", "Binaural Beat Carrier 200/240 Hz", "studio_packs/ambient/binaural_40hz_focus.wav", "AMBIENT", 0xFFCCFF00),
        StudioAudioAsset("amb_alpha10", "10 Hz Alpha Flow", "Calm Reading & Study Carrier", "studio_packs/ambient/alpha_10hz_calm.wav", "AMBIENT", 0xFF7CD4FF),
        StudioAudioAsset("amb_theta6", "6 Hz Theta Deep Sleep", "Slow Dream Modulation Drone", "studio_packs/ambient/theta_6hz_sleep.wav", "AMBIENT", 0xFFA78BFA),
        StudioAudioAsset("amb_pad", "Warm Analog Polysynth Pad", "Detuned Fifths Studio Drift", "studio_packs/ambient/warm_analog_pad.wav", "AMBIENT", 0xFFFF9DE2),
        StudioAudioAsset("amb_pink", "Reference Pink Noise", "-3 dB/Octave Acoustic Masking", "studio_packs/ambient/pink_noise.wav", "AMBIENT", 0xFFFCA5A5),
        StudioAudioAsset("amb_brown", "Deep Brown Noise", "-6 dB/Octave Sub-Focus Blanket", "studio_packs/ambient/brown_noise.wav", "AMBIENT", 0xFFFDBA74),
        StudioAudioAsset("amb_space", "Orbital Cabin Hum", "Low-Frequency Starship Engine", "studio_packs/ambient/orbital_cabin.wav", "AMBIENT", 0xFF93C5FD),
    )

    val reverbImpulseResponses: List<StudioAudioAsset> = listOf(
        StudioAudioAsset("ir_carnegie", "Grand Concert Hall", "2.4s Golden Symphony Decay", "studio_packs/ir/grand_concert_hall.wav", "IR", 0xFFFFD84D, false),
        StudioAudioAsset("ir_abbey", "Abbey Studio Live Room", "1.2s Tight Wood Reflections", "studio_packs/ir/abbey_studio_room.wav", "IR", 0xFFCCFF00, false),
        StudioAudioAsset("ir_jazz", "Tokyo Underground Jazz Club", "0.9s Intimate Velvet Stage", "studio_packs/ir/tokyo_jazz_club.wav", "IR", 0xFFFF9DE2, false),
        StudioAudioAsset("ir_plate", "Vintage EMT-140 Plate", "1.8s Dense Metallic Shimmer", "studio_packs/ir/emt140_plate.wav", "IR", 0xFF7CD4FF, false),
        StudioAudioAsset("ir_spring", "Twin Guitar Spring Tank", "1.1s Classic Boing Tail", "studio_packs/ir/spring_tank.wav", "IR", 0xFFFF9F68, false),
        StudioAudioAsset("ir_cathedral", "Stone Cathedral Nave", "4.2s Vast Gothic Tail", "studio_packs/ir/cathedral_nave.wav", "IR", 0xFFC7B8FF, false),
        StudioAudioAsset("ir_vinyl", "Hi-Fi Vinyl Listening Room", "0.55s Treated Living Room", "studio_packs/ir/vinyl_listening_room.wav", "IR", 0xFF8CFF9B, false),
        StudioAudioAsset("ir_club", "Warehouse Sub Arena", "2.1s Heavy Low-End Bloom", "studio_packs/ir/warehouse_club.wav", "IR", 0xFFFCA5A5, false),
        StudioAudioAsset("ir_booth", "Broadcast Vocal Booth", "0.35s Dry Studio Presence", "studio_packs/ir/vocal_booth.wav", "IR", 0xFF6EE7B7, false),
        StudioAudioAsset("ir_dome", "Stadium Dome Encore", "3.4s Crowd-Scale Ambience", "studio_packs/ir/stadium_dome.wav", "IR", 0xFFFDBA74, false),
        StudioAudioAsset("ir_chapel", "Chamber Wood Chapel", "1.9s Warm String Resonance", "studio_packs/ir/chamber_chapel.wav", "IR", 0xFFA78BFA, false),
        StudioAudioAsset("ir_car", "Luxury Sedan Cabin", "0.28s Near-Field Dash Acoustic", "studio_packs/ir/car_cabin.wav", "IR", 0xFF93C5FD, false),
        StudioAudioAsset("ir_cave", "Canyon Echo Chamber", "3.1s Wide Stereo Slapback", "studio_packs/ir/canyon_echo.wav", "IR", 0xFFCCFF00, false),
        StudioAudioAsset("ir_tape", "Dub Tape Delay Chamber", "1.5s Analog Feedback Tail", "studio_packs/ir/dub_tape_chamber.wav", "IR", 0xFFFFD84D, false),
        StudioAudioAsset("ir_studio_b", "Mastering Suite Neutral", "0.42s Ultra-Flat Reference", "studio_packs/ir/mastering_suite.wav", "IR", 0xFF7CD4FF, false),
        StudioAudioAsset("ir_shimmer", "Octave Shimmer Cloud", "3.8s Ethereal Ambient Bloom", "studio_packs/ir/shimmer_cloud.wav", "IR", 0xFFFF9DE2, false),
    )

    val calibrationSweeps: List<StudioAudioAsset> = listOf(
        StudioAudioAsset("cal_sweep", "20 Hz - 20 kHz Log Sweep", "Full-Range Driver Linearity Check", "studio_packs/calibration/log_sweep_20_20k.wav", "CALIBRATION", 0xFFCCFF00, false),
        StudioAudioAsset("cal_lr", "Left / Center / Right Imaging", "Stereo Soundstage Pinpoint Test", "studio_packs/calibration/stereo_lr_check.wav", "CALIBRATION", 0xFF7CD4FF, false),
        StudioAudioAsset("cal_phase", "In-Phase vs Out-of-Phase Polarity", "Check Driver Wiring & Seal", "studio_packs/calibration/phase_polarity.wav", "CALIBRATION", 0xFFFF9DE2, false),
        StudioAudioAsset("cal_sub", "Sub-Bass Extension (20-120 Hz)", "Stepped Low-End Rumble Sweep", "studio_packs/calibration/sub_bass_steps.wav", "CALIBRATION", 0xFFFF9F68, false),
        StudioAudioAsset("cal_1khz", "1 kHz Reference Calibration Tone", "-12 dBFS Pure Sine Standard", "studio_packs/calibration/ref_1khz_tone.wav", "CALIBRATION", 0xFF8CFF9B, false),
        StudioAudioAsset("cal_dyn", "Dynamic Range & Headroom Step", "-48 dB to -3 dB Staircase", "studio_packs/calibration/dynamic_range.wav", "CALIBRATION", 0xFFFFD84D, false),
        StudioAudioAsset("cal_burn_pink", "IEM / Headphone Burn-In (Pink)", "Balanced Spectral Driver Warmup", "studio_packs/calibration/burnin_pink.wav", "CALIBRATION", 0xFFC7B8FF, true),
        StudioAudioAsset("cal_burn_white", "Driver High-Freq Sweep (White)", "Wideband Treble Exercise", "studio_packs/calibration/burnin_white.wav", "CALIBRATION", 0xFF93C5FD, true),
        StudioAudioAsset("cal_crosstalk", "Stereo Crosstalk Isolation", "Alternating Pure L / R Separation", "studio_packs/calibration/crosstalk_test.wav", "CALIBRATION", 0xFF6EE7B7, false),
        StudioAudioAsset("cal_transient", "Impulse Transient Snap Test", "Check Driver Attack & Speed", "studio_packs/calibration/transient_snap.wav", "CALIBRATION", 0xFFFCA5A5, false),
    )

    fun isAssetAvailable(context: Context, assetPath: String): Boolean = runCatching {
        context.assets.openFd(assetPath).close()
        true
    }.getOrDefault(false)
}

/**
 * Edge-to-Edge Full-Screen Offline Studio Soundscapes, Reverb IR Audition,
 * Headphone/DAC Calibration Lab & LAN DLNA Caster Dialog.
 */
@Composable
fun BounzeOfflineStudioPacksDialog(
    onDismiss: () -> Unit,
    onShowToast: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val tokens = LocalOrngTokens.current
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableIntStateOf(0) } // 0: Ambient, 1: Reverb IR, 2: Calibration, 3: DLNA & Vault
    var playingAssetId by remember { mutableStateOf<String?>(null) }
    var volume by remember { mutableFloatStateOf(0.75f) }
    var playerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var statusText by remember { mutableStateOf("40 offline 48 kHz studio assets ready (zero internet needed).") }

    var dlnaScanning by remember { mutableStateOf(false) }
    var dlnaDevices by remember { mutableStateOf<List<BounzeCastAndDlnaDiscoveryEngine.DlnaDevice>>(emptyList()) }

    fun stopCurrentAsset() {
        runCatching {
            playerRef?.stop()
            playerRef?.release()
        }
        playerRef = null
        playingAssetId = null
    }

    fun togglePlayAsset(asset: BounzeOfflineStudioPacksCatalog.StudioAudioAsset) {
        if (playingAssetId == asset.id) {
            stopCurrentAsset()
            statusText = "Stopped ${asset.title}"
            return
        }
        stopCurrentAsset()
        val ok = runCatching {
            val afd = context.assets.openFd(asset.assetPath)
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                isLooping = asset.seamlessLoop
                setVolume(volume, volume)
                setOnCompletionListener {
                    if (!asset.seamlessLoop) {
                        playingAssetId = null
                    }
                }
                prepare()
                start()
            }
            playerRef = mp
            playingAssetId = asset.id
            statusText = "Playing offline 48 kHz master: ${asset.title}"
            true
        }.getOrElse { err ->
            statusText = "Asset unavailable in this build: ${err.message}"
            false
        }
        if (!ok) onShowToast(statusText)
    }

    DisposableEffect(Unit) {
        onDispose { stopCurrentAsset() }
    }

    BounzeFullBleedDialog(
        onDismissRequest = {
            stopCurrentAsset()
            onDismiss()
        },
        compactCardMaxWidth = 620.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.palette.surface)
                .navigationBarsPadding()
                .imePadding(),
        ) {
            BrutalModalTopHeader(
                title = "OFFLINE STUDIO PACKS & LAB",
                subtitle = "40 x 48 KHZ SOUNDSCAPES | IR REVERB | DAC CALIBRATION | DLNA",
                headerBg = Color(0xFFCCFF00),
                onClose = {
                    stopCurrentAsset()
                    onDismiss()
                },
            )

            // Tab Strip
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.palette.surface2)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                listOf("SOUNDSCAPES", "REVERB IR", "DAC LAB", "DLNA/VAULT").forEachIndexed { idx, lbl ->
                    val active = activeTab == idx
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) Color(0xFFCCFF00) else tokens.palette.surface)
                            .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                            .clickable { activeTab = idx }
                            .padding(vertical = 8.dp),
                    ) {
                        Text(
                            text = lbl,
                            color = if (active) Color(0xFF111114) else tokens.palette.ink,
                            fontFamily = tokens.monoFont,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Active Playback & Volume Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF121520))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(
                    text = statusText,
                    color = Color(0xFFCCFF00),
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                    softWrap = false,
                )
                if (playingAssetId != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFF5E5B))
                            .clickable { stopCurrentAsset() },
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = "Stop", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }

            if (activeTab <= 2) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Text("GAIN ${(volume * 100).toInt()}%", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black)
                    Slider(
                        value = volume,
                        onValueChange = { v ->
                            volume = v
                            runCatching { playerRef?.setVolume(v, v) }
                        },
                        colors = SliderDefaults.colors(thumbColor = Color(0xFFCCFF00), activeTrackColor = Color(0xFFCCFF00)),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            ) {
                when (activeTab) {
                    0 -> BounzeOfflineStudioPacksCatalog.ambientSoundscapes.forEach { asset ->
                        StudioAssetRow(asset, isPlaying = playingAssetId == asset.id, onToggle = { togglePlayAsset(asset) })
                    }
                    1 -> BounzeOfflineStudioPacksCatalog.reverbImpulseResponses.forEach { asset ->
                        StudioAssetRow(asset, isPlaying = playingAssetId == asset.id, onToggle = { togglePlayAsset(asset) })
                    }
                    2 -> BounzeOfflineStudioPacksCatalog.calibrationSweeps.forEach { asset ->
                        StudioAssetRow(asset, isPlaying = playingAssetId == asset.id, onToggle = { togglePlayAsset(asset) })
                    }
                    else -> {
                        // LAN DLNA Discovery & Encrypted Vault Snapshot
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(tokens.palette.surface2)
                                .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                                .padding(14.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Cast, contentDescription = null, tint = Color(0xFF7CD4FF), modifier = Modifier.size(22.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("UPnP / DLNA LAN SPEAKERS & TVs", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontWeight = FontWeight.Black, fontSize = 15.sp)
                                    Text("Discover Sonos, Kodi, Smart TVs & Hi-Fi streamers over Wi-Fi", color = tokens.palette.inkMuted, fontSize = 11.sp)
                                }
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF7CD4FF))
                                    .border(2.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                                    .clickable(enabled = !dlnaScanning) {
                                        dlnaScanning = true
                                        statusText = "Scanning LAN via SSDP multicast..."
                                        scope.launch {
                                            val found = BounzeCastAndDlnaDiscoveryEngine.discoverDlnaRenderers(3000)
                                            dlnaDevices = found
                                            dlnaScanning = false
                                            statusText = if (found.isEmpty()) "No DLNA renderers found on current Wi-Fi." else "Discovered ${found.size} LAN speaker(s)!"
                                        }
                                    }
                                    .padding(vertical = 11.dp),
                            ) {
                                if (dlnaScanning) {
                                    CircularProgressIndicator(color = Color(0xFF111114), strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                } else {
                                    Text("SCAN LAN DLNA DEVICES", color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
                                }
                            }
                            dlnaDevices.forEach { dev ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(tokens.palette.surface)
                                        .border(1.5.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                        .padding(10.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(dev.friendlyName, color = tokens.palette.ink, fontWeight = FontWeight.Black, fontSize = 13.sp)
                                        Text(dev.manufacturer.ifBlank { dev.locationUrl }, color = tokens.palette.inkMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                    }
                                    Text("READY", color = Color(0xFF22C55E), fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(tokens.palette.surface2)
                                .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                                .padding(14.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.CloudUpload, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(22.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("ENCRYPTED VAULT SNAPSHOT", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontWeight = FontWeight.Black, fontSize = 15.sp)
                                    Text("AES-256-GCM local & multi-cloud WebDAV / Dropbox / OneDrive / Drive engine", color = tokens.palette.inkMuted, fontSize = 11.sp)
                                }
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFCCFF00))
                                    .border(2.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                                    .clickable {
                                        val snap = BounzeCloudBackupSyncEngine.saveLocalEncryptedSnapshot(
                                            context = context,
                                            json = """{"app":"BOUNZE!","version":"1.3.0","ts":${System.currentTimeMillis()}}""",
                                        )
                                        statusText = "Saved vault snapshot: ${snap.name}"
                                        onShowToast(statusText)
                                    }
                                    .padding(vertical = 11.dp),
                            ) {
                                Text("SAVE LOCAL VAULT SNAPSHOT NOW", color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun StudioAssetRow(
    asset: BounzeOfflineStudioPacksCatalog.StudioAudioAsset,
    isPlaying: Boolean,
    onToggle: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val accent = Color(asset.accentHex)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isPlaying) accent.copy(alpha = 0.22f) else tokens.palette.surface2)
            .border(if (isPlaying) 2.2.dp else 1.6.dp, if (isPlaying) accent else tokens.palette.borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 11.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(accent)
                .border(1.8.dp, Color(0xFF111114), RoundedCornerShape(11.dp)),
        ) {
            Icon(
                imageVector = when {
                    isPlaying -> Icons.Rounded.Pause
                    asset.category == "AMBIENT" -> Icons.Rounded.Spa
                    asset.category == "IR" -> Icons.Rounded.SurroundSound
                    else -> Icons.Rounded.Headphones
                },
                contentDescription = null,
                tint = Color(0xFF111114),
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(asset.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontWeight = FontWeight.Black, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
            Text(asset.subtitle, color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (isPlaying) Color(0xFF111114) else accent)
                .border(1.6.dp, Color(0xFF111114), CircleShape),
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Playing" else "Play",
                tint = if (isPlaying) accent else Color(0xFF111114),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
