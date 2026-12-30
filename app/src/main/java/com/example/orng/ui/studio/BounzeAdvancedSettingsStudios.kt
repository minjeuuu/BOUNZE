package com.example.orng.ui.studio

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.audio.BounzeAudiophileDspAndDsdSuite
import com.example.orng.lyrics.BounzeWorldLanguagesAndTransliterationRegistry
import com.example.orng.online.BounzeWebDavNasLibraryEngine
import com.example.orng.system.BounzeFloatingOverlayEngine
import com.example.orng.ui.BounzeFullBleedDialog
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Advanced Settings Preferences & Discord RPC Template Config Store for BOUNZE!.
 */
object BounzeAdvancedSettingsPrefs {
    private const val PREF = "bounze_advanced_studio_prefs"

    data class DiscordRpcTemplateConfig(
        val templateId: String = "editorial",
        val showAlbumArt: Boolean = true,
        val showTimestamps: Boolean = true,
        val showCodecSpec: Boolean = true,
        val showBounzeButton: Boolean = true,
        val customStatusPrefix: String = "Listening on BOUNZE!",
        val scrobbleThresholdPct: Int = 50,
    )

    data class AudiophileSignalPrefs(
        val dsdPlaybackMode: String = "FIR_PCM_176K", // FIR_PCM_176K, DOP_USB, PCM_48K
        val crossfadeCurve: String = "EQUAL_POWER",   // EQUAL_POWER, LINEAR, S_CURVE, BEAT_MATCH
        val dolbySpatializerEnabled: Boolean = true,
        val usbDirectExclusive: Boolean = false,
        val replayGainPreampDb: Float = 0.0f,
    )

    fun loadDiscordRpc(context: Context): DiscordRpcTemplateConfig {
        val sp = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        return DiscordRpcTemplateConfig(
            templateId = sp.getString("rpc_tpl", "editorial") ?: "editorial",
            showAlbumArt = sp.getBoolean("rpc_art", true),
            showTimestamps = sp.getBoolean("rpc_ts", true),
            showCodecSpec = sp.getBoolean("rpc_codec", true),
            showBounzeButton = sp.getBoolean("rpc_btn", true),
            customStatusPrefix = sp.getString("rpc_prefix", "Listening on BOUNZE!") ?: "Listening on BOUNZE!",
            scrobbleThresholdPct = sp.getInt("scrobble_pct", 50).coerceIn(25, 95),
        )
    }

    fun saveDiscordRpc(context: Context, cfg: DiscordRpcTemplateConfig) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putString("rpc_tpl", cfg.templateId)
            .putBoolean("rpc_art", cfg.showAlbumArt)
            .putBoolean("rpc_ts", cfg.showTimestamps)
            .putBoolean("rpc_codec", cfg.showCodecSpec)
            .putBoolean("rpc_btn", cfg.showBounzeButton)
            .putString("rpc_prefix", cfg.customStatusPrefix)
            .putInt("scrobble_pct", cfg.scrobbleThresholdPct)
            .apply()
    }

    fun loadAudiophilePrefs(context: Context): AudiophileSignalPrefs {
        val sp = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        return AudiophileSignalPrefs(
            dsdPlaybackMode = sp.getString("dsd_mode", "FIR_PCM_176K") ?: "FIR_PCM_176K",
            crossfadeCurve = sp.getString("xfade_curve", "EQUAL_POWER") ?: "EQUAL_POWER",
            dolbySpatializerEnabled = sp.getBoolean("dolby_spatial", true),
            usbDirectExclusive = sp.getBoolean("usb_exclusive", false),
            replayGainPreampDb = sp.getFloat("rg_preamp", 0.0f).coerceIn(-6f, 6f),
        )
    }

    fun saveAudiophilePrefs(context: Context, cfg: AudiophileSignalPrefs) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putString("dsd_mode", cfg.dsdPlaybackMode)
            .putString("xfade_curve", cfg.crossfadeCurve)
            .putBoolean("dolby_spatial", cfg.dolbySpatializerEnabled)
            .putBoolean("usb_exclusive", cfg.usbDirectExclusive)
            .putFloat("rg_preamp", cfg.replayGainPreampDb)
            .apply()
    }
}

/**
 * Full-Bleed Multi-Tab Pro Settings Studio Dialog uniting:
 *  1. Smart Audio Cache & Storage Breakdown
 *  2. WebDAV / Home NAS Cloud Library Client
 *  3. Hi-Res USB DAC / DAP, DSD & Spatializer Config
 *  4. Floating Shazam + Synced Lyrics Overlay Studio
 *  5. 1,406+ World Languages & Transliteration Picker
 *  6. Discord Rich Presence & Scrobble Rulebook
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BounzeProSettingsControlDeckDialog(
    initialTab: Int = 0,
    activeTargetLanguageCode: String = "en",
    onSelectTargetLanguage: (String) -> Unit = {},
    onPlayCloudTrack: ((title: String, artist: String, album: String, streamUrl: String, coverUrl: String?) -> Unit)? = null,
    onShowToast: (String) -> Unit = {},
    onDismiss: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 5)) }
    val tabs = remember {
        listOf(
            "CACHE" to Icons.Rounded.Storage,
            "CLOUD & NAS" to Icons.Rounded.Cloud,
            "HI-RES DAC" to Icons.Rounded.Headphones,
            "OVERLAY" to Icons.Rounded.Layers,
            "1,406 LANGS" to Icons.Rounded.Language,
            "DISCORD RPC" to Icons.Rounded.Tune,
        )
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
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    Text("BOUNZE! PRO STUDIO", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                    Text("Engine Control Deck", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 22.sp, fontWeight = FontWeight.Black)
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

            // Horizontal Tab Strip
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            ) {
                tabs.forEachIndexed { idx, (label, icon) ->
                    val sel = activeTab == idx
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) tokens.palette.accent else tokens.palette.surface)
                            .border(1.5.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                            .clickable { activeTab = idx }
                            .padding(horizontal = 11.dp, vertical = 7.dp),
                    ) {
                        Icon(icon, contentDescription = null, tint = if (sel) tokens.palette.onAccent else tokens.palette.ink, modifier = Modifier.size(14.dp))
                        Text(label, color = if (sel) tokens.palette.onAccent else tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (activeTab) {
                    0 -> SmartAudioCachePanel(context = context, onShowToast = onShowToast)
                    1 -> CloudAndNasCombinedTabPanel(
                        context = context,
                        scope = scope,
                        onPlayCloudTrack = onPlayCloudTrack,
                        onShowToast = onShowToast
                    )
                    2 -> HiResDacAndDsdPanel(context = context, onShowToast = onShowToast)
                    3 -> FloatingOverlayStudioPanel(context = context, onShowToast = onShowToast)
                    4 -> WorldLanguagesPickerPanel(
                        activeCode = activeTargetLanguageCode,
                        onSelectCode = { code, name ->
                            onSelectTargetLanguage(code)
                            onShowToast("Lyrics language set to $name ($code)")
                        },
                    )
                    5 -> DiscordRpcRulebookPanel(context = context, onShowToast = onShowToast)
                }
            }
        }
    }
}

@Composable
private fun CloudAndNasCombinedTabPanel(
    context: Context,
    scope: kotlinx.coroutines.CoroutineScope,
    onPlayCloudTrack: ((title: String, artist: String, album: String, streamUrl: String, coverUrl: String?) -> Unit)?,
    onShowToast: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    var cloudSubMode by remember { mutableIntStateOf(0) } // 0 = All 16 Cloud & Media Servers, 1 = Direct WebDAV Quick Connect
    var fallbackPlayer by remember { mutableStateOf<android.media.MediaPlayer?>(null) }

    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            runCatching { fallbackPlayer?.stop(); fallbackPlayer?.release() }
            fallbackPlayer = null
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("ALL 16 CLOUD SOURCES", "QUICK WEBDAV").forEachIndexed { idx, label ->
                val sel = cloudSubMode == idx
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) tokens.palette.accent else tokens.palette.surface)
                        .border(1.5.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                        .clickable { cloudSubMode = idx }
                        .padding(vertical = 8.dp)
                ) {
                    Text(
                        text = label,
                        color = if (sel) tokens.palette.onAccent else tokens.palette.ink,
                        fontFamily = tokens.monoFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (cloudSubMode == 0) {
                Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    BounzeUniversalCloudSourcesPanel(
                        onPlayCloudTrack = { title, artist, album, streamUrl, coverUrl ->
                            if (onPlayCloudTrack != null) {
                                onPlayCloudTrack(title, artist, album, streamUrl, coverUrl)
                            } else {
                                runCatching { fallbackPlayer?.stop(); fallbackPlayer?.release() }
                                val mp = android.media.MediaPlayer()
                                runCatching {
                                    mp.setDataSource(streamUrl)
                                    mp.setOnPreparedListener { it.start() }
                                    mp.prepareAsync()
                                    fallbackPlayer = mp
                                    onShowToast("Streaming $title")
                                }.onFailure {
                                    runCatching { mp.release() }
                                    onShowToast("Stream error: ${it.message ?: "check source"}")
                                }
                            }
                        },
                        onShowToast = onShowToast,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                WebDavNasLibraryPanel(context = context, scope = scope, onShowToast = onShowToast)
            }
        }
    }
}

@Composable
private fun SmartAudioCachePanel(context: Context, onShowToast: (String) -> Unit) {
    val tokens = LocalOrngTokens.current
    var breakdown by remember { mutableStateOf(BounzeAudiophileDspAndDsdSuite.BounzeSmartAudioCacheManager.inspectUsage(context)) }
    var ceilingMb by remember { mutableIntStateOf(BounzeAudiophileDspAndDsdSuite.BounzeSmartAudioCacheManager.getMaxCeilingMb(context)) }
    val presets = listOf(256, 512, 1024, 2048, 4096, 8192, 16384)
    val usageFrac = if (breakdown.maxCeilingBytes > 0L) {
        (breakdown.totalBytes.toFloat() / breakdown.maxCeilingBytes.toFloat()).coerceIn(0f, 1f)
    } else 0f

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item {
            StudioBrutalCard(title = "STREAMING AUDIO CACHE", badge = "LRU PROTECTED", accent = Color(0xFFCCFF00)) {
                Text(
                    text = String.format(Locale.US, "%.1f MB / %.0f MB USED", breakdown.totalMb, breakdown.ceilingMb),
                    color = tokens.palette.ink,
                    fontFamily = tokens.displayFont,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                )
                Box(Modifier.fillMaxWidth().height(12.dp).clip(CircleShape).background(tokens.palette.surface2).border(1.5.dp, tokens.palette.borderColor, CircleShape)) {
                    Box(Modifier.fillMaxWidth(usageFrac.coerceAtLeast(0.03f)).fillMaxHeight().clip(CircleShape).background(Color(0xFFCCFF00)))
                }
                Text(
                    text = "${breakdown.fileCount} cached audio chunks  |  ${breakdown.pinnedCount} pinned offline tracks protected from eviction",
                    color = tokens.palette.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontSize = 10.sp,
                )
            }
        }
        item {
            StudioBrutalCard(title = "CACHE SIZE CEILING", badge = "${ceilingMb} MB", accent = Color(0xFF7CD4FF)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    presets.forEach { mb ->
                        val active = ceilingMb == mb
                        val label = if (mb >= 1024) "${mb / 1024} GB" else "$mb MB"
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) Color(0xFF7CD4FF) else tokens.palette.surface2)
                                .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(9.dp))
                                .clickable {
                                    ceilingMb = mb
                                    BounzeAudiophileDspAndDsdSuite.BounzeSmartAudioCacheManager.setMaxCeilingMb(context, mb)
                                    breakdown = BounzeAudiophileDspAndDsdSuite.BounzeSmartAudioCacheManager.inspectUsage(context)
                                    onShowToast("Audio cache limit set to $label")
                                }
                                .padding(horizontal = 11.dp, vertical = 7.dp),
                        ) {
                            Text(label, color = if (active) Color(0xFF111114) else tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFFF9DE2))
                    .border(2.2.dp, Color(0xFF111114), RoundedCornerShape(14.dp))
                    .clickable {
                        val removed = BounzeAudiophileDspAndDsdSuite.BounzeSmartAudioCacheManager.clearUnpinned(context)
                        breakdown = BounzeAudiophileDspAndDsdSuite.BounzeSmartAudioCacheManager.inspectUsage(context)
                        onShowToast("Cleared $removed unpinned cache files (pinned tracks kept safe)")
                    },
            ) {
                Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = Color(0xFF111114))
                Text("CLEAR UNPINNED CACHE", color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 11.5.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
private fun WebDavNasLibraryPanel(
    context: Context,
    scope: kotlinx.coroutines.CoroutineScope,
    onShowToast: (String) -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val initial = remember { BounzeWebDavNasLibraryEngine.loadConfig(context) }
    var profiles by remember { mutableStateOf(BounzeWebDavNasLibraryEngine.loadServerProfiles(context)) }
    var serverUrl by remember { mutableStateOf(initial.serverUrl) }
    var username by remember { mutableStateOf(initial.username) }
    var password by remember { mutableStateOf(initial.password) }
    var rootPath by remember { mutableStateOf(initial.rootPath) }
    var displayName by remember { mutableStateOf(initial.displayName) }
    var statusMsg by remember { mutableStateOf("Supports Nextcloud, Synology, QNAP, Jellyfin & Apache WebDAV over HTTPS.") }
    var capabilityBadge by remember { mutableStateOf("") }
    var scannedTracks by remember { mutableStateOf<List<BounzeWebDavNasLibraryEngine.WebDavAudioTrack>>(emptyList()) }
    var searchFilter by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var activeStreamUrl by remember { mutableStateOf<String?>(null) }
    var activeLrcPreview by remember { mutableStateOf<String?>(null) }
    val nasPlayerRef = remember { arrayOf<android.media.MediaPlayer?>(null) }

    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            runCatching { nasPlayerRef[0]?.stop() }
            runCatching { nasPlayerRef[0]?.release() }
            nasPlayerRef[0] = null
        }
    }

    fun currentCfg() = BounzeWebDavNasLibraryEngine.WebDavServerConfig(
        serverUrl = serverUrl.trim(),
        username = username.trim(),
        password = password,
        rootPath = rootPath.trim().ifBlank { "/" },
        displayName = displayName.trim().ifBlank { "Home NAS" },
    )

    fun playNasTrack(tr: BounzeWebDavNasLibraryEngine.WebDavAudioTrack) {
        val cfg = currentCfg()
        if (activeStreamUrl == tr.url) {
            runCatching { nasPlayerRef[0]?.stop() }
            runCatching { nasPlayerRef[0]?.release() }
            nasPlayerRef[0] = null
            activeStreamUrl = null
            activeLrcPreview = null
            return
        }
        statusMsg = "Streaming ${tr.title} (${tr.extension})..."
        activeStreamUrl = tr.url
        activeLrcPreview = null
        scope.launch {
            val started = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    nasPlayerRef[0]?.stop()
                    nasPlayerRef[0]?.release()
                }
                runCatching {
                    val mp = android.media.MediaPlayer()
                    mp.setAudioAttributes(
                        android.media.AudioAttributes.Builder()
                            .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    mp.setDataSource(context, android.net.Uri.parse(tr.url), BounzeWebDavNasLibraryEngine.buildAuthHeaders(cfg))
                    mp.prepare()
                    mp.start()
                    nasPlayerRef[0] = mp
                    true
                }.getOrDefault(false)
            }
            if (started) {
                statusMsg = "Playing: ${tr.title}${if (tr.artistGuess.isNotBlank()) " · ${tr.artistGuess}" else ""}"
                if (!tr.sidecarLrcUrl.isNullOrBlank()) {
                    val lrc = BounzeWebDavNasLibraryEngine.fetchSidecarLrcText(cfg, tr.sidecarLrcUrl)
                    if (!lrc.isNullOrBlank()) {
                        activeLrcPreview = lrc.lines().filter { it.isNotBlank() }.take(4).joinToString("\n")
                    }
                }
            } else {
                activeStreamUrl = null
                statusMsg = "Could not stream ${tr.title}. Check server HTTPS & credentials."
                onShowToast(statusMsg)
            }
        }
    }

    val filteredTracks = remember(scannedTracks, searchFilter) {
        val q = searchFilter.trim().lowercase(java.util.Locale.US)
        if (q.isBlank()) scannedTracks
        else scannedTracks.filter {
            it.title.lowercase(java.util.Locale.US).contains(q) ||
                it.artistGuess.lowercase(java.util.Locale.US).contains(q) ||
                it.folderAlbum.lowercase(java.util.Locale.US).contains(q)
        }
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        if (profiles.isNotEmpty()) {
            item(key = "webdav_profiles") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                ) {
                    profiles.forEach { p ->
                        val active = p.serverUrl == serverUrl && p.rootPath == rootPath
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) tokens.palette.accent else tokens.palette.surface)
                                .border(1.3.dp, tokens.palette.borderColor, RoundedCornerShape(9.dp))
                                .clickable {
                                    serverUrl = p.serverUrl
                                    username = p.username
                                    password = p.password
                                    rootPath = p.rootPath
                                    displayName = p.displayName
                                    BounzeWebDavNasLibraryEngine.saveConfig(context, p)
                                    statusMsg = "Switched to ${p.displayName}"
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = p.displayName.ifBlank { p.serverUrl.take(18) },
                                color = if (active) tokens.palette.onAccent else tokens.palette.ink,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        item {
            StudioBrutalCard(
                title = "WEBDAV & HOME NAS",
                badge = capabilityBadge.ifBlank { "FLAC / DSD / LRC" },
                accent = tokens.palette.accent,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                ) {
                    listOf(
                        Triple("rclone Localhost", "http://127.0.0.1:8080", "/"),
                        Triple("Nextcloud", "https://cloud.example.com/remote.php/dav/files/user", "/Music"),
                        Triple("Koofr", "https://app.koofr.net/dav/Koofr", "/Music"),
                        Triple("AList / Synology", "http://192.168.1.10:5244/dav", "/")
                    ).forEach { (presetLabel, presetUrl, presetRoot) ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(tokens.palette.surface2)
                                .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                .clickable {
                                    displayName = presetLabel
                                    serverUrl = presetUrl
                                    rootPath = presetRoot
                                    statusMsg = "Loaded $presetLabel template (root $presetRoot)."
                                }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(presetLabel, color = tokens.palette.ink, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                StudioInputField("SERVER NAME", displayName, "My Home NAS") { displayName = it }
                StudioInputField("WEBDAV URL (HTTP/HTTPS)", serverUrl, "http://127.0.0.1:8080") { serverUrl = it }
                StudioInputField("ROOT MUSIC FOLDER", rootPath, "/") { rootPath = it }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(Modifier.weight(1f)) { StudioInputField("USERNAME", username, "user") { username = it } }
                    Box(Modifier.weight(1f)) { StudioInputField("PASSWORD / APP TOKEN", password, "token") { password = it } }
                }
                Text(statusMsg, color = tokens.palette.inkMuted, fontSize = 11.5.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.palette.accent)
                            .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                            .clickable(enabled = !busy) {
                                val cfg = currentCfg()
                                BounzeWebDavNasLibraryEngine.saveConfig(context, cfg)
                                val updated = (profiles.filterNot { it.serverUrl == cfg.serverUrl && it.rootPath == cfg.rootPath } + cfg).takeLast(8)
                                BounzeWebDavNasLibraryEngine.saveServerProfiles(context, updated)
                                profiles = updated
                                busy = true
                                statusMsg = "Testing WebDAV & byte-range seek..."
                                scope.launch {
                                    val t0 = System.currentTimeMillis()
                                    val res = BounzeWebDavNasLibraryEngine.probeServerCapabilities(cfg)
                                    val cap = res.getOrNull()
                                    val elapsedMs = (System.currentTimeMillis() - t0).coerceAtLeast(1L)
                                    busy = false
                                    if (cap != null && cap.reachable) {
                                        capabilityBadge = if (cap.supportsByteRangeSeek) "${elapsedMs}ms · RANGE OK" else "${elapsedMs}ms"
                                        statusMsg = "Connected (${elapsedMs}ms, ${if (cap.supportsByteRangeSeek) "Range Seek OK" else "Basic"}) · ${cap.rootEntryCount} root items · ${cap.serverBanner}"
                                    } else {
                                        capabilityBadge = "OFFLINE"
                                        statusMsg = "Connection failed: ${res.exceptionOrNull()?.message ?: "Check URL & credentials"}"
                                    }
                                    onShowToast(statusMsg)
                                }
                            },
                    ) {
                        Text(if (busy) "TESTING..." else "SAVE & TEST", color = tokens.palette.onAccent, fontFamily = tokens.monoFont, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.palette.surface2)
                            .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                            .clickable(enabled = !busy) {
                                val cfg = currentCfg()
                                BounzeWebDavNasLibraryEngine.saveConfig(context, cfg)
                                busy = true
                                statusMsg = "Scanning audio & sidecar .lrc files..."
                                scope.launch {
                                    val found = BounzeWebDavNasLibraryEngine.scanAudioLibrary(cfg, maxDepth = 6, maxTracks = 2500)
                                    scannedTracks = found
                                    busy = false
                                    val lrcCnt = found.count { !it.sidecarLrcUrl.isNullOrBlank() }
                                    statusMsg = "Found ${found.size} tracks ($lrcCnt with .lrc lyrics). Tap any track to stream."
                                    onShowToast(statusMsg)
                                }
                            },
                    ) {
                        Text("SCAN LIBRARY", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
        if (!activeLrcPreview.isNullOrBlank()) {
            item(key = "nas_lrc") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.palette.surface)
                        .border(1.3.dp, tokens.palette.accent, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                ) {
                    Text("SIDECAR .LRC LOADED", color = tokens.palette.accent, fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    Text(activeLrcPreview.orEmpty(), color = tokens.palette.ink, fontSize = 11.5.sp)
                }
            }
        }
        if (scannedTracks.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("NAS LIBRARY (${filteredTracks.size} / ${scannedTracks.size})", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    StudioInputField("FILTER TRACKS", searchFilter, "Search artist, album, or title...") { searchFilter = it }
                }
            }
            itemsIndexed(filteredTracks.take(80), key = { idx, tr -> "nas_${idx}_${tr.url}" }) { _, tr ->
                val isPlayingThis = activeStreamUrl == tr.url
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isPlayingThis) tokens.palette.accent else tokens.palette.surface)
                        .border(1.3.dp, tokens.palette.borderColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .clickable { playNasTrack(tr) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            tr.title,
                            color = if (isPlayingThis) tokens.palette.onAccent else tokens.palette.ink,
                            fontFamily = tokens.displayFont,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                        Text(
                            listOf(tr.artistGuess, tr.folderAlbum).filter { it.isNotBlank() }.joinToString(" · "),
                            color = if (isPlayingThis) tokens.palette.onAccent.copy(alpha = 0.80f) else tokens.palette.inkMuted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (!tr.sidecarLrcUrl.isNullOrBlank()) {
                            Text("LRC", color = if (isPlayingThis) tokens.palette.onAccent else tokens.palette.accent, fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black)
                        }
                        Text(
                            if (isPlayingThis) "STOP" else tr.extension,
                            color = if (isPlayingThis) tokens.palette.onAccent else tokens.palette.inkMuted,
                            fontFamily = tokens.monoFont,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HiResDacAndDsdPanel(context: Context, onShowToast: (String) -> Unit) {
    val tokens = LocalOrngTokens.current
    var prefs by remember { mutableStateOf(BounzeAdvancedSettingsPrefs.loadAudiophilePrefs(context)) }
    val detected = remember { BounzeAudiophileDspAndDsdSuite.BounzeAudiophileDacProfiles.detectCurrentDeviceProfile() }
    val dapProfile = remember { com.example.orng.audio.BounzeUsbDacAndBitPerfectOutputEngine.detectDedicatedDapHardware() }
    val usbDacs = remember { com.example.orng.audio.BounzeUsbDacAndBitPerfectOutputEngine.inspectConnectedUsbAudioDacs(context) }
    val dsdModes = listOf("FIR_PCM_176K" to "176.4 kHz FIR", "DOP_USB" to "USB DoP Direct", "PCM_48K" to "48 kHz Safe")
    val xfadeCurves = listOf("EQUAL_POWER" to "Equal Power", "S_CURVE" to "S-Curve", "BEAT_MATCH" to "Beat Lock", "LINEAR" to "Linear")

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item {
            val liveHwTitle = when {
                usbDacs.isNotEmpty() -> "USB DAC: ${usbDacs.first().productName}"
                dapProfile.isDedicatedDap -> "${dapProfile.brandFamily} DAP HARDWARE"
                detected != null -> "${detected.brand} HARDWARE DETECTED"
                else -> "SIGNAL PATH & SPATIAL AUDIO"
            }
            val liveHwBadge = when {
                usbDacs.isNotEmpty() -> if (usbDacs.first().isUac2Capable) "UAC2 HI-RES" else "UAC1 USB"
                dapProfile.isDedicatedDap -> "${dapProfile.maxNativeRateHz / 1000} kHz DIRECT"
                detected != null -> "${detected.maxPcmRateHz / 1000} kHz"
                else -> "HI-RES READY"
            }
            StudioBrutalCard(
                title = liveHwTitle,
                badge = liveHwBadge,
                accent = tokens.palette.accent,
            ) {
                Text(
                    text = detected?.notes ?: "Bit-perfect USB-C DAC & Android Spatializer / Dolby Atmos output active whenever supported hardware is connected.",
                    color = tokens.palette.inkMuted,
                    fontSize = 12.sp,
                )
                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("Dolby Atmos & Spatial Audio", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 14.sp, fontWeight = FontWeight.Black)
                        Text("Enable Android Spatializer head-tracking & multichannel rendering", color = tokens.palette.inkMuted, fontSize = 11.sp)
                    }
                    Switch(
                        checked = prefs.dolbySpatializerEnabled,
                        onCheckedChange = {
                            prefs = prefs.copy(dolbySpatializerEnabled = it)
                            BounzeAdvancedSettingsPrefs.saveAudiophilePrefs(context, prefs)
                            onShowToast(if (it) "Spatial Audio enabled" else "Spatial Audio bypassed for pure stereo")
                        },
                    )
                }
                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("USB DAC Direct Exclusive Path", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 14.sp, fontWeight = FontWeight.Black)
                        Text("Bypass Android mixer resampling on HiBy, FiiO, Shanling & USB dongles", color = tokens.palette.inkMuted, fontSize = 11.sp)
                    }
                    Switch(
                        checked = prefs.usbDirectExclusive,
                        onCheckedChange = {
                            prefs = prefs.copy(usbDirectExclusive = it)
                            BounzeAdvancedSettingsPrefs.saveAudiophilePrefs(context, prefs)
                        },
                    )
                }
            }
        }
        item {
            StudioBrutalCard(title = "DSD64 / DSD128 / DSD256 ENGINE", badge = "1-BIT AUDIO", accent = tokens.palette.accent) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    dsdModes.forEach { (id, lbl) ->
                        val active = prefs.dsdPlaybackMode == id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) tokens.palette.accent else tokens.palette.surface2)
                                .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(9.dp))
                                .clickable {
                                    prefs = prefs.copy(dsdPlaybackMode = id)
                                    BounzeAdvancedSettingsPrefs.saveAudiophilePrefs(context, prefs)
                                    onShowToast("DSD Engine: $lbl")
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                        ) {
                            Text(lbl, color = if (active) tokens.palette.onAccent else tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text("CROSSFADE TRANSITION CURVE", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    xfadeCurves.forEach { (id, lbl) ->
                        val active = prefs.crossfadeCurve == id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) tokens.palette.accent else tokens.palette.surface2)
                                .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(9.dp))
                                .clickable {
                                    prefs = prefs.copy(crossfadeCurve = id)
                                    BounzeAdvancedSettingsPrefs.saveAudiophilePrefs(context, prefs)
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                        ) {
                            Text(lbl, color = if (active) tokens.palette.onAccent else tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
        item {
            Text("VERIFIED HI-RES DAC & DAP PROFILES (${BounzeAudiophileDspAndDsdSuite.BounzeAudiophileDacProfiles.knownProfiles.size})", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
        }
        itemsIndexed(BounzeAudiophileDspAndDsdSuite.BounzeAudiophileDacProfiles.knownProfiles, key = { idx, prof -> "dac_${idx}_${prof.brand}" }) { _, prof ->
            Column(
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.palette.surface)
                    .border(1.5.dp, tokens.palette.borderColor.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    .padding(11.dp),
            ) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(prof.brand, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 14.sp, fontWeight = FontWeight.Black)
                    Text("${prof.maxPcmRateHz / 1000} kHz / ${if (prof.supportsDoP) "DoP DSD" else "PCM"}", color = Color(0xFF7CD4FF), fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                }
                Text(prof.notes, color = tokens.palette.inkMuted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun FloatingOverlayStudioPanel(context: Context, onShowToast: (String) -> Unit) {
    val tokens = LocalOrngTokens.current
    val st by BounzeFloatingOverlayEngine.state.collectAsState()
    var opacity by remember(st.opacityAlpha) { mutableFloatStateOf(st.opacityAlpha) }
    var fontSp by remember(st.fontSizeSp) { mutableFloatStateOf(st.fontSizeSp) }
    var snap by remember(st.magneticEdgeSnap) { mutableStateOf(st.magneticEdgeSnap) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item {
            StudioBrutalCard(title = "FLOATING SHAZAM + LYRICS BUBBLE", badge = if (st.active) "LIVE" else "OFF", accent = Color(0xFFCCFF00)) {
                Text(
                    text = "Float a draggable BOUNZE! icon over YouTube, TikTok, Instagram, or any app to detect playing songs and display live tri-line synced lyrics. Long-press the B! orb to collapse/expand.",
                    color = tokens.palette.inkMuted,
                    fontSize = 12.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (st.active) Color(0xFFFF9DE2) else Color(0xFFCCFF00))
                            .border(2.dp, Color(0xFF111114), RoundedCornerShape(12.dp))
                            .clickable {
                                if (st.active) {
                                    BounzeFloatingOverlayEngine.hideOverlay()
                                    onShowToast("Floating bubble hidden")
                                } else {
                                    val ok = BounzeFloatingOverlayEngine.showOverlay(context)
                                    onShowToast(if (ok) "Floating BOUNZE! bubble launched" else "Grant Overlay permission to float over apps")
                                }
                            },
                    ) {
                        Text(if (st.active) "HIDE FLOATING BUBBLE" else "LAUNCH FLOATING BUBBLE", color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
        item {
            StudioBrutalCard(title = "BUBBLE APPEARANCE & SNAP", badge = "CUSTOMIZE", accent = Color(0xFF7CD4FF)) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("OPACITY", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    Text("${(opacity * 100).toInt()}%", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                }
                Slider(
                    value = opacity,
                    onValueChange = {
                        opacity = it
                        BounzeFloatingOverlayEngine.updateOverlayCustomization(opacityAlpha = it, fontSizeSp = fontSp, magneticEdgeSnap = snap)
                    },
                    valueRange = 0.50f..1.0f,
                    colors = SliderDefaults.colors(thumbColor = Color(0xFFCCFF00), activeTrackColor = Color(0xFFCCFF00)),
                )
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("LYRIC TEXT SIZE", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    Text("${fontSp.toInt()} sp", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                }
                Slider(
                    value = fontSp,
                    onValueChange = {
                        fontSp = it
                        BounzeFloatingOverlayEngine.updateOverlayCustomization(opacityAlpha = opacity, fontSizeSp = it, magneticEdgeSnap = snap)
                    },
                    valueRange = 10f..18f,
                    colors = SliderDefaults.colors(thumbColor = Color(0xFF7CD4FF), activeTrackColor = Color(0xFF7CD4FF)),
                )
                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Magnetic Screen-Edge Snap", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                    Switch(
                        checked = snap,
                        onCheckedChange = {
                            snap = it
                            BounzeFloatingOverlayEngine.updateOverlayCustomization(opacityAlpha = opacity, fontSizeSp = fontSp, magneticEdgeSnap = it)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun WorldLanguagesPickerPanel(
    activeCode: String,
    onSelectCode: (String, String) -> Unit,
) {
    val tokens = LocalOrngTokens.current
    var query by remember { mutableStateOf("") }
    var selectedRegion by remember { mutableStateOf("ALL") }
    val regions = remember { listOf("ALL", "Southeast Asia", "East Asia", "South Asia", "Europe", "Middle East", "Africa", "Americas", "Oceania") }
    val totalCount = remember { BounzeWorldLanguagesAndTransliterationRegistry.totalCount }

    val results = remember(query, selectedRegion) {
        val base = if (query.isBlank()) {
            if (selectedRegion == "ALL") BounzeWorldLanguagesAndTransliterationRegistry.allLanguages.take(150)
            else BounzeWorldLanguagesAndTransliterationRegistry.languagesByRegion(selectedRegion)
        } else {
            BounzeWorldLanguagesAndTransliterationRegistry.search(query, limit = 150)
        }
        base
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        // Search Input
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.palette.surface)
                .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(18.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) Text("Search $totalCount world languages, scripts & dialects...", color = tokens.palette.inkMuted, fontSize = 13.sp)
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = tokens.palette.ink, fontSize = 14.sp),
                    cursorBrush = SolidColor(tokens.palette.ink),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = tokens.palette.ink, modifier = Modifier.size(18.dp).clickable { query = "" })
            }
        }

        // Region Filter Strip
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            regions.forEach { reg ->
                val active = selectedRegion == reg
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) Color(0xFFCCFF00) else tokens.palette.surface)
                        .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                        .clickable { selectedRegion = reg }
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                ) {
                    Text(reg.uppercase(Locale.US), color = if (active) Color(0xFF111114) else tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black)
                }
            }
        }

        Text("SHOWING ${results.size} OF $totalCount LANGUAGES", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)

        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
            itemsIndexed(results, key = { idx, lang -> "lang_${idx}_${lang.isoCode}" }) { _, lang ->
                val isSelected = lang.isoCode.equals(activeCode, ignoreCase = true)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) Color(0xFFCCFF00) else tokens.palette.surface)
                        .border(if (isSelected) 2.2.dp else 1.4.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                        .clickable { onSelectCode(lang.isoCode, lang.englishName) }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${lang.englishName}  (${lang.nativeName})",
                            color = if (isSelected) Color(0xFF111114) else tokens.palette.ink,
                            fontFamily = tokens.displayFont,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                        Text(
                            text = "${lang.region} | ${lang.scriptFamily}${if (lang.isRtl) " | RTL" else ""}",
                            color = if (isSelected) Color(0xFF111114).copy(alpha = 0.78f) else tokens.palette.inkMuted,
                            fontFamily = tokens.monoFont,
                            fontSize = 9.5.sp,
                        )
                    }
                    Text(
                        text = lang.isoCode.uppercase(Locale.US),
                        color = if (isSelected) Color(0xFF111114) else Color(0xFF7CD4FF),
                        fontFamily = tokens.monoFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
            }
        }
    }
}

@Composable
private fun DiscordRpcRulebookPanel(context: Context, onShowToast: (String) -> Unit) {
    val tokens = LocalOrngTokens.current
    var cfg by remember { mutableStateOf(BounzeAdvancedSettingsPrefs.loadDiscordRpc(context)) }
    val templates = listOf(
        "editorial" to "Listening on BOUNZE!",
        "vinyl" to "Spinning Vinyl on BOUNZE!",
        "hires" to "Hi-Res Studio on BOUNZE!",
        "karaoke" to "Live Lyrics on BOUNZE!",
    )

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item {
            // Live Discord Rich Presence Card Preview
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF1E1F22))
                    .border(1.6.dp, Color(0xFF5865F2), RoundedCornerShape(16.dp))
                    .padding(14.dp),
            ) {
                Text("LISTENING TO BOUNZE!", color = Color(0xFFB5BAC1), fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (cfg.showAlbumArt) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF5865F2)),
                        ) {
                            Text("B!", color = Color.White, fontFamily = tokens.displayFont, fontSize = 22.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                        Text("Midnight Velvet", color = Color.White, fontFamily = tokens.displayFont, fontSize = 15.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        Text("by BOUNZE! Studio", color = Color(0xFFB5BAC1), fontSize = 12.5.sp)
                        Text(
                            text = buildString {
                                append(cfg.customStatusPrefix)
                                if (cfg.showCodecSpec) append(" · FLAC 24-bit/48kHz")
                            },
                            color = Color(0xFF949BA4),
                            fontFamily = tokens.monoFont,
                            fontSize = 10.sp,
                        )
                    }
                }
                if (cfg.showTimestamps) {
                    Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(Color(0xFF383A40))) {
                        Box(Modifier.fillMaxWidth(0.54f).fillMaxHeight().clip(CircleShape).background(Color(0xFF5865F2)))
                    }
                }
            }
        }
        item {
            StudioBrutalCard(title = "PRESENCE TEMPLATE & SCROBBLE RULES", badge = "DISCORD RPC", accent = tokens.palette.accent) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    templates.forEach { (id, prefix) ->
                        val active = cfg.templateId == id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) tokens.palette.accent else tokens.palette.surface2)
                                .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(9.dp))
                                .clickable {
                                    cfg = cfg.copy(templateId = id, customStatusPrefix = prefix)
                                    BounzeAdvancedSettingsPrefs.saveDiscordRpc(context, cfg)
                                    onShowToast("Discord RPC template updated")
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(id.uppercase(Locale.US), color = if (active) tokens.palette.onAccent else tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
                RpcToggleRow("Show Album Cover", cfg.showAlbumArt) {
                    cfg = cfg.copy(showAlbumArt = it); BounzeAdvancedSettingsPrefs.saveDiscordRpc(context, cfg)
                }
                RpcToggleRow("Show Live Elapsed Bar", cfg.showTimestamps) {
                    cfg = cfg.copy(showTimestamps = it); BounzeAdvancedSettingsPrefs.saveDiscordRpc(context, cfg)
                }
                RpcToggleRow("Show Hi-Res Codec Spec", cfg.showCodecSpec) {
                    cfg = cfg.copy(showCodecSpec = it); BounzeAdvancedSettingsPrefs.saveDiscordRpc(context, cfg)
                }
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("SCROBBLE THRESHOLD", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    Text("${cfg.scrobbleThresholdPct}% PLAYED", color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                }
                Slider(
                    value = cfg.scrobbleThresholdPct.toFloat(),
                    onValueChange = {
                        cfg = cfg.copy(scrobbleThresholdPct = it.toInt())
                        BounzeAdvancedSettingsPrefs.saveDiscordRpc(context, cfg)
                    },
                    valueRange = 25f..95f,
                    colors = SliderDefaults.colors(thumbColor = tokens.palette.accent, activeTrackColor = tokens.palette.accent),
                )
            }
        }
    }
}

@Composable
private fun RpcToggleRow(label: String, checked: Boolean, onChanged: (Boolean) -> Unit) {
    val tokens = LocalOrngTokens.current
    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
        Switch(checked = checked, onCheckedChange = onChanged)
    }
}

@Composable
private fun StudioBrutalCard(
    title: String,
    badge: String,
    accent: Color,
    content: @Composable () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    Box(modifier = Modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 3.dp, y = 3.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(tokens.shadowColor),
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(tokens.palette.surface)
                .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                .padding(14.dp),
        ) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(title, color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(accent)
                        .border(1.2.dp, tokens.palette.borderColor, RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    val badgeInk = if (accent == tokens.palette.accent) tokens.palette.onAccent else Color(0xFF111114)
                    Text(badge, color = badgeInk, fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                }
            }
            content()
        }
    }
}

@Composable
private fun StudioInputField(label: String, value: String, hint: String, onValueChange: (String) -> Unit) {
    val tokens = LocalOrngTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
        Text(label, color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(tokens.palette.surface2)
                .border(1.5.dp, tokens.palette.borderColor.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 9.dp),
        ) {
            if (value.isEmpty()) Text(hint, color = tokens.palette.inkMuted.copy(alpha = 0.7f), fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = tokens.palette.ink, fontSize = 13.sp),
                cursorBrush = SolidColor(tokens.palette.ink),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
