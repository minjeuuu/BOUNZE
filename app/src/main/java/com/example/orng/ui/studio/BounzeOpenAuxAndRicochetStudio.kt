package com.example.orng.ui.studio

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SpeakerGroup
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.data.TrackEntity
import com.example.orng.ui.BounzeFullBleedDialog
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * BOUNZE! Open Aux Live Listening Rooms, Acoustic Speaker Array & Ricochet P2P Beam Protocol.
 * All invite and transfer URLs point exclusively to `https://minjeuuu.github.io/BOUNZE/`.
 */
object BounzeOpenAuxAndRicochetProtocol {

    private const val INVITE_BASE_URL = "https://minjeuuu.github.io/BOUNZE/"
    private const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    enum class SpeakerArrayRole(val id: String, val label: String, val desc: String) {
        STEREO_FULL("stereo", "Full Stereo", "Balanced L+R playback"),
        LEFT_CH("left", "Left Channel", "Dedicated Left speaker"),
        RIGHT_CH("right", "Right Channel", "Dedicated Right speaker"),
        SUB_BASS("sub", "Sub-Bass Array", "Low-pass <140Hz punch"),
        VOCAL_CENTER("center", "Center Vocal", "Focused mid-channel stage"),
    }

    fun generateRoomCode(): String {
        val suffix = buildString(4) {
            repeat(4) { append(CODE_ALPHABET[Random.nextInt(CODE_ALPHABET.length)]) }
        }
        return "BNZ-$suffix"
    }

    fun normalizeRoomCode(raw: String): String {
        val cleaned = raw.uppercase(Locale.US).filter { it in 'A'..'Z' || it in '0'..'9' }
        val body = if (cleaned.startsWith("BNZ")) cleaned.removePrefix("BNZ") else cleaned
        val suffix = body.take(4)
        return if (suffix.isEmpty()) "" else "BNZ-$suffix"
    }

    fun buildOpenAuxShareUrl(roomCode: String, track: TrackEntity?): String {
        val r = URLEncoder.encode(roomCode, "UTF-8")
        val t = track?.title?.takeIf { it.isNotBlank() }?.let { "&title=${URLEncoder.encode(it, "UTF-8")}" }.orEmpty()
        val a = track?.artist?.takeIf { it.isNotBlank() }?.let { "&artist=${URLEncoder.encode(it, "UTF-8")}" }.orEmpty()
        return "${INVITE_BASE_URL}#aux=$r$t$a"
    }

    fun buildRicochetShareUrl(pairCode: String, track: TrackEntity?): String {
        val r = URLEncoder.encode(pairCode, "UTF-8")
        val t = track?.title?.takeIf { it.isNotBlank() }?.let { "&title=${URLEncoder.encode(it, "UTF-8")}" }.orEmpty()
        val a = track?.artist?.takeIf { it.isNotBlank() }?.let { "&artist=${URLEncoder.encode(it, "UTF-8")}" }.orEmpty()
        return "${INVITE_BASE_URL}#ricochet=$r$t$a"
    }

    fun shareLinkSheet(context: Context, subject: String, url: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, "$subject\n$url")
        }
        runCatching {
            context.startActivity(
                Intent.createChooser(intent, subject).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String): Boolean {
        return runCatching {
            val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            manager?.setPrimaryClip(ClipData.newPlainText(label, text))
            manager != null
        }.getOrDefault(false)
    }

    fun readClipboardText(context: Context): String? {
        return runCatching {
            val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val clip = manager?.primaryClip
            if (clip != null && clip.itemCount > 0) clip.getItemAt(0).coerceToText(context)?.toString() else null
        }.getOrNull()
    }
}

private enum class StudioHardwareMode(val stencil: String, val label: String) {
    OPEN_AUX("CH-01", "OPEN AUX"),
    RICOCHET("RF-02", "RICOCHET"),
}

private data class StudioChassisColors(
    val isDark: Boolean,
    val backdrop: Color,
    val chassis: Color,
    val chassisRaised: Color,
    val chassisWell: Color,
    val displayWell: Color,
    val hairline: Color,
    val hairlineStrong: Color,
    val specularTop: Color,
    val ink: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val displayInk: Color,
    val displayMuted: Color,
    val auxAccent: Color,
    val auxOnAccent: Color,
    val ricochetAccent: Color,
    val ricochetOnAccent: Color,
    val okLed: Color,
    val warnLed: Color,
    val critLed: Color,
)

private fun resolveChassisColors(isDark: Boolean): StudioChassisColors {
    return if (isDark) {
        StudioChassisColors(
            isDark = true,
            backdrop = Color(0xFF0E0F12),
            chassis = Color(0xFF15171C),
            chassisRaised = Color(0xFF1E2128),
            chassisWell = Color(0xFF101216),
            displayWell = Color(0xFF090B0E),
            hairline = Color(0xFF2B2F3A),
            hairlineStrong = Color(0xFF3E4453),
            specularTop = Color.White.copy(alpha = 0.08f),
            ink = Color(0xFFF3F1EA),
            inkSecondary = Color(0xFFB9BDC8),
            inkMuted = Color(0xFF7D8291),
            displayInk = Color(0xFFF4F2EB),
            displayMuted = Color(0xFF838A9B),
            auxAccent = Color(0xFFC8FF2E),
            auxOnAccent = Color(0xFF101214),
            ricochetAccent = Color(0xFFFF551A),
            ricochetOnAccent = Color(0xFFF9F7F2),
            okLed = Color(0xFF47E58D),
            warnLed = Color(0xFFF6B93B),
            critLed = Color(0xFFFF5252),
        )
    } else {
        StudioChassisColors(
            isDark = false,
            backdrop = Color(0xFFECE8DF),
            chassis = Color(0xFFF5F2EA),
            chassisRaised = Color(0xFFFCFAF5),
            chassisWell = Color(0xFFE4DFD3),
            displayWell = Color(0xFF14161B),
            hairline = Color(0xFFD0C9BA),
            hairlineStrong = Color(0xFF1A1C22),
            specularTop = Color.White.copy(alpha = 0.72f),
            ink = Color(0xFF14161B),
            inkSecondary = Color(0xFF3F434D),
            inkMuted = Color(0xFF6B6F7A),
            displayInk = Color(0xFFF4F2EB),
            displayMuted = Color(0xFF8B92A3),
            auxAccent = Color(0xFFC8FF2E),
            auxOnAccent = Color(0xFF121417),
            ricochetAccent = Color(0xFFFF551A),
            ricochetOnAccent = Color(0xFFFAF8F3),
            okLed = Color(0xFF28B463),
            warnLed = Color(0xFFD68910),
            critLed = Color(0xFFD63838),
        )
    }
}

private data class AuxRoomMember(
    val id: String,
    val handle: String,
    val initials: String,
    val isHost: Boolean,
    val basePingMs: Int,
    val currentPingMs: Int,
    val role: BounzeOpenAuxAndRicochetProtocol.SpeakerArrayRole,
    val deviceTag: String,
    val muted: Boolean = false,
)

private data class AuxQueueEntry(
    val id: String,
    val title: String,
    val artist: String,
    val addedBy: String,
    val durationLabel: String,
    val codecTag: String,
    val votes: Int,
    val upvotedByMe: Boolean = false,
)

private data class AuxReactionSpec(
    val id: String,
    val label: String,
    val code: String,
    val count: Int,
)

private data class RicochetPeerDevice(
    val id: String,
    val name: String,
    val owner: String,
    val distanceMeters: Float,
    val angleDeg: Float,
    val rssiDbm: Int,
    val linkMbps: Int,
    val protocolTag: String,
    val ready: Boolean = true,
)

private data class RicochetBeamLog(
    val id: String,
    val trackTitle: String,
    val peerName: String,
    val formatTag: String,
    val sizeMb: Float,
    val timestamp: String,
    val verified: Boolean = true,
)

private enum class RicochetBeamStage {
    IDLE,
    HANDSHAKE,
    BEAMING,
    VERIFIED,
}

@Composable
fun BounzeOpenAuxAndRicochetHubDialog(
    currentTrack: TrackEntity?,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val tokens = LocalOrngTokens.current
    val chassis = remember(tokens.palette.isDark) { resolveChassisColors(tokens.palette.isDark) }

    var activeMode by remember { mutableStateOf(StudioHardwareMode.OPEN_AUX) }

    // Open Aux Console State
    var hostRoomCode by remember { mutableStateOf(BounzeOpenAuxAndRicochetProtocol.generateRoomCode()) }
    var isRoomLive by remember { mutableStateOf(true) }
    var joinInputRaw by remember { mutableStateOf("") }
    var joinedRoomCode by remember { mutableStateOf<String?>(null) }
    var showAuxQrMatrix by remember { mutableStateOf(false) }
    var showArrayPanel by remember { mutableStateOf(false) }
    var myArrayRole by remember { mutableStateOf(BounzeOpenAuxAndRicochetProtocol.SpeakerArrayRole.STEREO_FULL) }
    var arrayGainDb by remember { mutableFloatStateOf(0f) }
    var arrayPhaseInverted by remember { mutableStateOf(false) }
    var syncOffsetTrimMs by remember { mutableIntStateOf(0) }
    var activeDriftMs by remember { mutableIntStateOf(11) }
    var selectedMemberId by remember { mutableStateOf("m_host") }
    var activeReactionBanner by remember { mutableStateOf<String?>(null) }
    var reactionBurstTick by remember { mutableIntStateOf(0) }

    val roomMembers = remember {
        mutableStateListOf(
            AuxRoomMember(
                id = "m_host",
                handle = "YOU · HOST",
                initials = "MN",
                isHost = true,
                basePingMs = 8,
                currentPingMs = 8,
                role = BounzeOpenAuxAndRicochetProtocol.SpeakerArrayRole.STEREO_FULL,
                deviceTag = "MASTER CLK",
            ),
            AuxRoomMember(
                id = "m_2",
                handle = "SORA.WAV",
                initials = "SR",
                isHost = false,
                basePingMs = 17,
                currentPingMs = 18,
                role = BounzeOpenAuxAndRicochetProtocol.SpeakerArrayRole.LEFT_CH,
                deviceTag = "PIXEL 9",
            ),
            AuxRoomMember(
                id = "m_3",
                handle = "KAI.TAPE",
                initials = "KT",
                isHost = false,
                basePingMs = 24,
                currentPingMs = 23,
                role = BounzeOpenAuxAndRicochetProtocol.SpeakerArrayRole.RIGHT_CH,
                deviceTag = "TAB S9",
            ),
            AuxRoomMember(
                id = "m_4",
                handle = "REN.SUB",
                initials = "RN",
                isHost = false,
                basePingMs = 36,
                currentPingMs = 38,
                role = BounzeOpenAuxAndRicochetProtocol.SpeakerArrayRole.SUB_BASS,
                deviceTag = "XPERIA 1",
            ),
        )
    }

    val collabQueue = remember(currentTrack?.id) {
        mutableStateListOf(
            AuxQueueEntry(
                id = "q_1",
                title = currentTrack?.title?.ifBlank { "Midnight Cassette" } ?: "Midnight Cassette",
                artist = currentTrack?.artist?.ifBlank { "Studio Tape Unit" } ?: "Studio Tape Unit",
                addedBy = "YOU",
                durationLabel = formatTrackDuration(currentTrack?.durationMs ?: 214_000L),
                codecTag = "${(currentTrack?.codec ?: "FLAC").uppercase(Locale.US)} ${currentTrack?.bitDepth ?: 24}B",
                votes = 4,
                upvotedByMe = true,
            ),
            AuxQueueEntry(
                id = "q_2",
                title = "Analog Rain (24-Bit Dub)",
                artist = "Milled Brass Collective",
                addedBy = "SORA",
                durationLabel = "03:48",
                codecTag = "FLAC 24B",
                votes = 3,
            ),
            AuxQueueEntry(
                id = "q_3",
                title = "Subway Phosphor 118",
                artist = "K. Takahashi",
                addedBy = "KAI",
                durationLabel = "04:12",
                codecTag = "WAV 24B",
                votes = 2,
            ),
            AuxQueueEntry(
                id = "q_4",
                title = "Late Shift Tape Loop",
                artist = "Studio 04 Quartet",
                addedBy = "REN",
                durationLabel = "02:56",
                codecTag = "FLAC 16B",
                votes = 1,
            ),
        )
    }

    val reactions = remember {
        mutableStateListOf(
            AuxReactionSpec("r_bass", "BASS", "SUB+", 6),
            AuxReactionSpec("r_vox", "VOCALS", "MID+", 3),
            AuxReactionSpec("r_drop", "DROP", "PK!", 9),
            AuxReactionSpec("r_encore", "ENCORE", "RPT", 4),
            AuxReactionSpec("r_chills", "CHILLS", "AIR+", 5),
            AuxReactionSpec("r_reload", "RELOAD", "CUE", 2),
        )
    }

    // Ricochet P2P Beam State
    var ricochetPairCode by remember { mutableStateOf(BounzeOpenAuxAndRicochetProtocol.generateRoomCode()) }
    var radarScanning by remember { mutableStateOf(true) }
    var selectedPeerId by remember { mutableStateOf("p_1") }
    var beamStage by remember { mutableStateOf(RicochetBeamStage.IDLE) }
    var beamProgress by remember { mutableFloatStateOf(0f) }
    var beamSpeedMbps by remember { mutableFloatStateOf(0f) }
    var includeArtwork by remember { mutableStateOf(true) }
    var includeLyrics by remember { mutableStateOf(true) }
    var includeDspTags by remember { mutableStateOf(true) }
    var showRicochetQr by remember { mutableStateOf(false) }

    val nearbyPeers = remember {
        mutableStateListOf(
            RicochetPeerDevice(
                id = "p_1",
                name = "Pixel 9 Pro",
                owner = "Sora",
                distanceMeters = 1.4f,
                angleDeg = 42f,
                rssiDbm = -39,
                linkMbps = 540,
                protocolTag = "WI-FI DIRECT · 5G",
            ),
            RicochetPeerDevice(
                id = "p_2",
                name = "Galaxy Tab S9",
                owner = "Studio Desk",
                distanceMeters = 2.8f,
                angleDeg = 148f,
                rssiDbm = -48,
                linkMbps = 460,
                protocolTag = "WI-FI DIRECT · 5G",
            ),
            RicochetPeerDevice(
                id = "p_3",
                name = "Xperia 1 VI",
                owner = "Kai",
                distanceMeters = 4.6f,
                angleDeg = 228f,
                rssiDbm = -56,
                linkMbps = 320,
                protocolTag = "UWB + P2P",
            ),
            RicochetPeerDevice(
                id = "p_4",
                name = "Phone (2)",
                owner = "Ren",
                distanceMeters = 6.9f,
                angleDeg = 312f,
                rssiDbm = -64,
                linkMbps = 210,
                protocolTag = "P2P DIRECT",
            ),
        )
    }

    val beamHistory = remember {
        mutableStateListOf(
            RicochetBeamLog(
                id = "log_0",
                trackTitle = "Tape Saturation Study #4",
                peerName = "Pixel 9 Pro · Sora",
                formatTag = "FLAC · 24-bit",
                sizeMb = 41.2f,
                timestamp = "12m ago",
            ),
        )
    }

    // Live ping & clock drift telemetry jitter for Open Aux
    LaunchedEffect(isRoomLive) {
        while (isRoomLive) {
            delay(1400L)
            activeDriftMs = (7 + Random.nextInt(11) + abs(syncOffsetTrimMs) / 4).coerceIn(4, 34)
            for (idx in roomMembers.indices) {
                val m = roomMembers[idx]
                val jitter = if (m.isHost) Random.nextInt(-1, 2) else Random.nextInt(-4, 6)
                val nextPing = (m.basePingMs + jitter).coerceIn(4, 88)
                roomMembers[idx] = m.copy(currentPingMs = nextPing)
            }
        }
    }

    // Auto-clear reaction banner after a short phosphor decay
    LaunchedEffect(reactionBurstTick) {
        if (reactionBurstTick > 0) {
            delay(2200L)
            activeReactionBanner = null
        }
    }

    // Keep host member role synchronized with local SpeakerArrayRole
    LaunchedEffect(myArrayRole) {
        val hostIdx = roomMembers.indexOfFirst { it.isHost }
        if (hostIdx >= 0) {
            roomMembers[hostIdx] = roomMembers[hostIdx].copy(role = myArrayRole)
        }
    }

    // Animated Ricochet P2P Beam state machine with real haptic confirmation
    val payloadSizeMb = remember(currentTrack?.id, includeArtwork, includeLyrics, includeDspTags) {
        val base = when {
            (currentTrack?.bitDepth ?: 24) >= 24 -> 38.4f
            (currentTrack?.codec ?: "FLAC").equals("WAV", ignoreCase = true) -> 44.6f
            else -> 26.8f
        }
        base + (if (includeArtwork) 1.8f else 0f) + (if (includeLyrics) 0.1f else 0f) + (if (includeDspTags) 0.1f else 0f)
    }

    val payloadFormatLabel = remember(currentTrack?.id) {
        val codec = currentTrack?.codec?.takeIf { it.isNotBlank() }?.uppercase(Locale.US) ?: "FLAC"
        val depth = (currentTrack?.bitDepth ?: 24).coerceAtLeast(16)
        "$codec · $depth-bit"
    }

    LaunchedEffect(beamStage, selectedPeerId) {
        if (beamStage == RicochetBeamStage.HANDSHAKE) {
            beamProgress = 0.04f
            beamSpeedMbps = 18.4f
            delay(420L)
            beamStage = RicochetBeamStage.BEAMING
        } else if (beamStage == RicochetBeamStage.BEAMING) {
            val targetPeer = nearbyPeers.firstOrNull { it.id == selectedPeerId } ?: nearbyPeers.first()
            val maxSpeedMbSec = (targetPeer.linkMbps / 8f).coerceIn(22f, 68f)
            var p = 0.06f
            var lastTickDecile = 0
            while (p < 1f) {
                delay(55L)
                val step = (0.022f + Random.nextFloat() * 0.028f)
                p = (p + step).coerceAtMost(1f)
                beamProgress = p
                beamSpeedMbps = (maxSpeedMbSec * (0.78f + sin(p * PI).toFloat() * 0.26f)).coerceAtLeast(14f)
                val decile = (p * 10f).toInt()
                if (decile > lastTickDecile && decile < 10) {
                    lastTickDecile = decile
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                }
            }
            beamProgress = 1f
            beamStage = RicochetBeamStage.VERIFIED
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            val title = currentTrack?.title?.ifBlank { "Studio Master Track" } ?: "Studio Master Track"
            beamHistory.add(
                0,
                RicochetBeamLog(
                    id = "log_${System.currentTimeMillis()}",
                    trackTitle = title,
                    peerName = "${targetPeer.name} · ${targetPeer.owner}",
                    formatTag = payloadFormatLabel,
                    sizeMb = payloadSizeMb,
                    timestamp = "Just now",
                )
            )
            onShowToast("Ricochet beam verified on ${targetPeer.name} ($payloadFormatLabel)")
        }
    }

    val activeAccent = if (activeMode == StudioHardwareMode.OPEN_AUX) chassis.auxAccent else chassis.ricochetAccent
    val activeOnAccent = if (activeMode == StudioHardwareMode.OPEN_AUX) chassis.auxOnAccent else chassis.ricochetOnAccent
    val activeRoomCode = joinedRoomCode ?: hostRoomCode

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = !chassis.isDark) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(chassis.backdrop)
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Top Machined Console Bezel Header
            ConsoleHeaderBar(
                mode = activeMode,
                chassis = chassis,
                accent = activeAccent,
                isLive = if (activeMode == StudioHardwareMode.OPEN_AUX) isRoomLive else radarScanning,
                onDismiss = {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onDismiss()
                },
            )

            // Crisp Milled Hardware Mode Switch (OPEN AUX | RICOCHET)
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                MilledHardwareModeSwitch(
                    selectedMode = activeMode,
                    chassis = chassis,
                    onSelectMode = { next ->
                        if (next != activeMode) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            activeMode = next
                        }
                    },
                )
            }

            // Strictly Separated Mode Deck
            AnimatedContent(
                targetState = activeMode,
                transitionSpec = {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                },
                label = "studio_mode_switch",
                modifier = Modifier.weight(1f),
            ) { mode ->
                if (mode == StudioHardwareMode.OPEN_AUX) {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        // 1. Machined Room Console Deck + Clean Invite URL + Optional Matrix QR
                        item(key = "aux_master_console") {
                            OpenAuxMasterConsoleCard(
                                chassis = chassis,
                                roomCode = activeRoomCode,
                                isJoinedGuest = joinedRoomCode != null,
                                isRoomLive = isRoomLive,
                                driftMs = activeDriftMs,
                                currentTrack = currentTrack,
                                showQr = showAuxQrMatrix,
                                onToggleLive = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    isRoomLive = !isRoomLive
                                    onShowToast(if (isRoomLive) "Open Aux sync clock locked" else "Open Aux broadcast paused")
                                },
                                onToggleQr = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    showAuxQrMatrix = !showAuxQrMatrix
                                },
                                onRegenerateCode = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    joinedRoomCode = null
                                    hostRoomCode = BounzeOpenAuxAndRicochetProtocol.generateRoomCode()
                                    onShowToast("Generated Open Aux room $hostRoomCode")
                                },
                                onCopyInviteUrl = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    val url = BounzeOpenAuxAndRicochetProtocol.buildOpenAuxShareUrl(activeRoomCode, currentTrack)
                                    BounzeOpenAuxAndRicochetProtocol.copyToClipboard(context, "BOUNZE Open Aux Link", url)
                                    onShowToast("Copied invite URL for $activeRoomCode")
                                },
                                onShareInviteUrl = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    val url = BounzeOpenAuxAndRicochetProtocol.buildOpenAuxShareUrl(activeRoomCode, currentTrack)
                                    BounzeOpenAuxAndRicochetProtocol.shareLinkSheet(
                                        context = context,
                                        subject = "Join my BOUNZE! Open Aux Room ($activeRoomCode)",
                                        url = url,
                                    )
                                },
                                onLeaveJoinedRoom = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    joinedRoomCode = null
                                    onShowToast("Returned to Host room $hostRoomCode")
                                },
                            )
                        }

                        // 2. Live Beat-Reactive Room Waveform Banner + Drift Trimmer
                        item(key = "aux_waveform_banner") {
                            OpenAuxWaveformMonitorCard(
                                chassis = chassis,
                                track = currentTrack,
                                isLive = isRoomLive,
                                driftMs = activeDriftMs,
                                syncOffsetTrimMs = syncOffsetTrimMs,
                                activeReactionBanner = activeReactionBanner,
                                onNudgeOffset = { delta ->
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    syncOffsetTrimMs = (syncOffsetTrimMs + delta).coerceIn(-60, 60)
                                },
                                onResetSync = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    syncOffsetTrimMs = 0
                                    activeDriftMs = 9
                                    onShowToast("Phase-locked to host clock (±9 ms)")
                                },
                            )
                        }

                        // 3. Live Member Presence Rail with Ping Latency (ms)
                        item(key = "aux_presence_rail") {
                            OpenAuxMemberPresenceCard(
                                chassis = chassis,
                                members = roomMembers,
                                selectedMemberId = selectedMemberId,
                                showArrayPanel = showArrayPanel,
                                myRole = myArrayRole,
                                arrayGainDb = arrayGainDb,
                                arrayPhaseInverted = arrayPhaseInverted,
                                onSelectMember = { id ->
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    selectedMemberId = id
                                },
                                onToggleArrayPanel = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    showArrayPanel = !showArrayPanel
                                },
                                onSelectMyRole = { role ->
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    myArrayRole = role
                                    onShowToast("Speaker channel routed to ${role.label}")
                                },
                                onChangeGainDb = { delta ->
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    arrayGainDb = (arrayGainDb + delta).coerceIn(-12f, 6f)
                                },
                                onTogglePhaseInvert = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    arrayPhaseInverted = !arrayPhaseInverted
                                },
                                onToggleMuteMember = { memberId ->
                                    val idx = roomMembers.indexOfFirst { it.id == memberId }
                                    if (idx >= 0 && !roomMembers[idx].isHost) {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        val nextMuted = !roomMembers[idx].muted
                                        roomMembers[idx] = roomMembers[idx].copy(muted = nextMuted)
                                        onShowToast(
                                            if (nextMuted) "Muted ${roomMembers[idx].handle}" else "Unmuted ${roomMembers[idx].handle}"
                                        )
                                    }
                                },
                            )
                        }

                        // 4. Synchronized Collaborative Queue Strip
                        item(key = "aux_collab_queue") {
                            OpenAuxCollabQueueCard(
                                chassis = chassis,
                                queue = collabQueue,
                                onUpvote = { entryId ->
                                    val idx = collabQueue.indexOfFirst { it.id == entryId }
                                    if (idx > 0) {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        val entry = collabQueue[idx]
                                        val toggled = !entry.upvotedByMe
                                        collabQueue[idx] = entry.copy(
                                            upvotedByMe = toggled,
                                            votes = (entry.votes + if (toggled) 1 else -1).coerceAtLeast(0),
                                        )
                                        // Sort non-playing items by vote count descending
                                        val playing = collabQueue.first()
                                        val rest = collabQueue.drop(1).sortedByDescending { it.votes }
                                        collabQueue.clear()
                                        collabQueue.add(playing)
                                        collabQueue.addAll(rest)
                                    }
                                },
                                onAddCurrentTrack = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    val t = currentTrack
                                    val nextEntry = AuxQueueEntry(
                                        id = "q_${System.currentTimeMillis()}",
                                        title = t?.title?.ifBlank { "Studio Take #${collabQueue.size + 1}" }
                                            ?: "Studio Take #${collabQueue.size + 1}",
                                        artist = t?.artist?.ifBlank { "BOUNZE! Deck" } ?: "BOUNZE! Deck",
                                        addedBy = "YOU",
                                        durationLabel = formatTrackDuration(t?.durationMs ?: 196_000L),
                                        codecTag = "${(t?.codec ?: "FLAC").uppercase(Locale.US)} ${t?.bitDepth ?: 24}B",
                                        votes = 1,
                                        upvotedByMe = true,
                                    )
                                    collabQueue.add(nextEntry)
                                    onShowToast("Queued \"${nextEntry.title}\" to room $activeRoomCode")
                                },
                            )
                        }

                        // 5. Quick Reaction Mechanical Keycap Tray
                        item(key = "aux_reactions") {
                            OpenAuxReactionTrayCard(
                                chassis = chassis,
                                reactions = reactions,
                                activeBanner = activeReactionBanner,
                                onTriggerReaction = { idx ->
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    val item = reactions[idx]
                                    reactions[idx] = item.copy(count = item.count + 1)
                                    activeReactionBanner = "${item.label} PULSE · YOU"
                                    reactionBurstTick += 1
                                    onShowToast("Dispatched ${item.label} pulse to $activeRoomCode")
                                },
                            )
                        }

                        // 6. Join Friend's Open Aux Bay
                        item(key = "aux_join_bay") {
                            OpenAuxJoinBayCard(
                                chassis = chassis,
                                joinInputRaw = joinInputRaw,
                                onJoinInputChange = { raw ->
                                    joinInputRaw = raw.uppercase(Locale.US)
                                        .filter { it in 'A'..'Z' || it in '0'..'9' || it == '-' }
                                        .take(8)
                                },
                                onPasteCode = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    val pasted = BounzeOpenAuxAndRicochetProtocol.readClipboardText(context).orEmpty()
                                    val extracted = extractRoomCodeFromClipboard(pasted)
                                    if (extracted.isNotBlank()) {
                                        joinInputRaw = extracted
                                        onShowToast("Loaded code $extracted from clipboard")
                                    } else {
                                        onShowToast("No room code found in clipboard")
                                    }
                                },
                                onJoinRoom = {
                                    val normalized = BounzeOpenAuxAndRicochetProtocol.normalizeRoomCode(joinInputRaw)
                                    if (normalized.length < 8) {
                                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                        onShowToast("Enter a 4-character BNZ-XXXX code")
                                    } else {
                                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                        joinedRoomCode = normalized
                                        activeDriftMs = 14
                                        onShowToast("Locked sync to Open Aux room $normalized (±14 ms)")
                                    }
                                },
                            )
                        }
                    }
                } else {
                    // RICOCHET DIRECT P2P TRACK BEAM STUDIO
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        // 1. Precision Animated Sonar / Radar Canvas
                        item(key = "ricochet_radar") {
                            RicochetRadarScopeCard(
                                chassis = chassis,
                                peers = nearbyPeers,
                                selectedPeerId = selectedPeerId,
                                scanning = radarScanning,
                                beamStage = beamStage,
                                beamProgress = beamProgress,
                                formatLabel = payloadFormatLabel,
                                onToggleScan = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    radarScanning = !radarScanning
                                },
                                onSelectPeer = { peerId ->
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    selectedPeerId = peerId
                                    if (beamStage == RicochetBeamStage.VERIFIED) {
                                        beamStage = RicochetBeamStage.IDLE
                                        beamProgress = 0f
                                    }
                                },
                            )
                        }

                        // 2. Animated Beam Transfer Progress Bar (FLAC · 24-bit)
                        item(key = "ricochet_transfer_deck") {
                            val selectedPeer = nearbyPeers.firstOrNull { it.id == selectedPeerId } ?: nearbyPeers.first()
                            RicochetTransferDeckCard(
                                chassis = chassis,
                                track = currentTrack,
                                targetPeer = selectedPeer,
                                beamStage = beamStage,
                                beamProgress = beamProgress,
                                beamSpeedMbps = beamSpeedMbps,
                                formatLabel = payloadFormatLabel,
                                payloadSizeMb = payloadSizeMb,
                                includeArtwork = includeArtwork,
                                includeLyrics = includeLyrics,
                                includeDspTags = includeDspTags,
                                onToggleArtwork = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    includeArtwork = !includeArtwork
                                },
                                onToggleLyrics = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    includeLyrics = !includeLyrics
                                },
                                onToggleDspTags = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    includeDspTags = !includeDspTags
                                },
                                onStartBeam = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    beamProgress = 0f
                                    beamStage = RicochetBeamStage.HANDSHAKE
                                    onShowToast("Initiating $payloadFormatLabel beam to ${selectedPeer.name}...")
                                },
                                onCancelBeam = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    beamStage = RicochetBeamStage.IDLE
                                    beamProgress = 0f
                                    beamSpeedMbps = 0f
                                    onShowToast("Ricochet beam cancelled")
                                },
                            )
                        }

                        // 3. Tap-to-Beam Nearby Device Cards
                        item(key = "ricochet_nearby_devices") {
                            RicochetNearbyDevicesCard(
                                chassis = chassis,
                                peers = nearbyPeers,
                                selectedPeerId = selectedPeerId,
                                beamStage = beamStage,
                                formatLabel = payloadFormatLabel,
                                onTapBeamPeer = { peer ->
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    selectedPeerId = peer.id
                                    beamProgress = 0f
                                    beamStage = RicochetBeamStage.HANDSHAKE
                                    onShowToast("Beaming $payloadFormatLabel to ${peer.name} (${peer.owner})")
                                },
                                onRescan = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    radarScanning = true
                                    for (i in nearbyPeers.indices) {
                                        val p = nearbyPeers[i]
                                        val nextRssi = (p.rssiDbm + Random.nextInt(-3, 4)).coerceIn(-74, -32)
                                        nearbyPeers[i] = p.copy(rssiDbm = nextRssi)
                                    }
                                    onShowToast("RF sweep refreshed (${nearbyPeers.size} BOUNZE! devices in range)")
                                },
                            )
                        }

                        // 4. Ricochet Ticket Link & QR Pass
                        item(key = "ricochet_ticket_bay") {
                            RicochetTicketPassCard(
                                chassis = chassis,
                                pairCode = ricochetPairCode,
                                track = currentTrack,
                                showQr = showRicochetQr,
                                onToggleQr = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    showRicochetQr = !showRicochetQr
                                },
                                onRegenPairCode = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    ricochetPairCode = BounzeOpenAuxAndRicochetProtocol.generateRoomCode()
                                },
                                onCopyLink = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    val url = BounzeOpenAuxAndRicochetProtocol.buildRicochetShareUrl(ricochetPairCode, currentTrack)
                                    BounzeOpenAuxAndRicochetProtocol.copyToClipboard(context, "BOUNZE Ricochet Link", url)
                                    onShowToast("Copied Ricochet ticket URL ($ricochetPairCode)")
                                },
                                onShareLink = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    val url = BounzeOpenAuxAndRicochetProtocol.buildRicochetShareUrl(ricochetPairCode, currentTrack)
                                    BounzeOpenAuxAndRicochetProtocol.shareLinkSheet(
                                        context = context,
                                        subject = "BOUNZE! Ricochet Lossless Beam ($ricochetPairCode)",
                                        url = url,
                                    )
                                },
                            )
                        }

                        // 5. Verified Beam Transfer Ledger
                        item(key = "ricochet_beam_ledger") {
                            RicochetLedgerCard(
                                chassis = chassis,
                                logs = beamHistory,
                            )
                        }
                    }
                }
            }
        }
    }
}

// =================================================================================================
// TOP CHASSIS HEADER & MILLED HARDWARE MODE SWITCH
// =================================================================================================

@Composable
private fun ConsoleHeaderBar(
    mode: StudioHardwareMode,
    chassis: StudioChassisColors,
    accent: Color,
    isLive: Boolean,
    onDismiss: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val pulseInf = rememberInfiniteTransition(label = "led_pulse")
    val ledAlpha by pulseInf.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(950, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "led_alpha",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(chassis.chassis)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isLive) accent.copy(alpha = ledAlpha) else chassis.inkMuted.copy(alpha = 0.4f)),
                    )
                    Text(
                        text = "BNZ-TX04 // ${mode.stencil} AUDIO BUS",
                        color = chassis.inkMuted,
                        fontFamily = tokens.monoFont,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (mode == StudioHardwareMode.OPEN_AUX) "Open Aux Sync Console" else "Ricochet P2P Beam",
                    color = chassis.ink,
                    fontFamily = tokens.displayFont,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.width(10.dp))

            HardwareIconKeycap(
                icon = Icons.Rounded.Close,
                contentDescription = "Close",
                chassis = chassis,
                size = 38.dp,
                onClick = onDismiss,
            )
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(chassis.hairline),
    )
}

@Composable
private fun MilledHardwareModeSwitch(
    selectedMode: StudioHardwareMode,
    chassis: StudioChassisColors,
    onSelectMode: (StudioHardwareMode) -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val isRicochet = selectedMode == StudioHardwareMode.RICOCHET

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(chassis.chassisWell)
            .border(1.4.dp, chassis.hairlineStrong, RoundedCornerShape(13.dp))
            .padding(4.dp),
    ) {
        val halfWidth = maxWidth / 2f
        val thumbOffset by animateDpAsState(
            targetValue = if (isRicochet) halfWidth else 0.dp,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium,
            ),
            label = "mode_switch_carriage",
        )
        val activeAccent = if (isRicochet) chassis.ricochetAccent else chassis.auxAccent

        // Sliding milled keycap carriage with knurled side ribs
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(halfWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(9.dp))
                .background(chassis.chassisRaised)
                .border(1.5.dp, activeAccent, RoundedCornerShape(9.dp)),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Top specular milled edge
                drawLine(
                    color = chassis.specularTop,
                    start = Offset(8.dp.toPx(), 1.dp.toPx()),
                    end = Offset(size.width - 8.dp.toPx(), 1.dp.toPx()),
                    strokeWidth = 1.dp.toPx(),
                )
                // Tactile machined grip ribs on left & right edges of carriage
                val ribColor = chassis.inkMuted.copy(alpha = 0.28f)
                for (i in 0..2) {
                    val xLeft = (8 + i * 3).dp.toPx()
                    val xRight = size.width - (8 + i * 3).dp.toPx()
                    drawLine(ribColor, Offset(xLeft, size.height * 0.30f), Offset(xLeft, size.height * 0.70f), 1.dp.toPx())
                    drawLine(ribColor, Offset(xRight, size.height * 0.30f), Offset(xRight, size.height * 0.70f), 1.dp.toPx())
                }
            }
        }

        Row(modifier = Modifier.fillMaxSize()) {
            StudioHardwareMode.entries.forEach { mode ->
                val selected = mode == selectedMode
                val modeAccent = if (mode == StudioHardwareMode.OPEN_AUX) chassis.auxAccent else chassis.ricochetAccent
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(9.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { onSelectMode(mode) }
                        .padding(horizontal = 10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (selected) modeAccent else chassis.inkMuted.copy(alpha = 0.35f)),
                    )
                    Icon(
                        imageVector = if (mode == StudioHardwareMode.OPEN_AUX) Icons.Rounded.Podcasts else Icons.Rounded.Radar,
                        contentDescription = null,
                        tint = if (selected) chassis.ink else chassis.inkMuted,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = mode.label,
                        color = if (selected) chassis.ink else chassis.inkMuted,
                        fontFamily = tokens.monoFont,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.9.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

// =================================================================================================
// OPEN AUX: MASTER CONSOLE DECK
// =================================================================================================

@Composable
private fun OpenAuxMasterConsoleCard(
    chassis: StudioChassisColors,
    roomCode: String,
    isJoinedGuest: Boolean,
    isRoomLive: Boolean,
    driftMs: Int,
    currentTrack: TrackEntity?,
    showQr: Boolean,
    onToggleLive: () -> Unit,
    onToggleQr: () -> Unit,
    onRegenerateCode: () -> Unit,
    onCopyInviteUrl: () -> Unit,
    onShareInviteUrl: () -> Unit,
    onLeaveJoinedRoom: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val inviteUrl = remember(roomCode, currentTrack?.id) {
        BounzeOpenAuxAndRicochetProtocol.buildOpenAuxShareUrl(roomCode, currentTrack)
    }

    HardwareModuleFrame(
        chassis = chassis,
        sectionIndex = "01",
        title = if (isJoinedGuest) "SYNCED GUEST SESSION" else "HOST ROOM CONSOLE",
        trailingBadge = if (isRoomLive) "LOCK ±${driftMs}ms" else "PAUSED",
        trailingBadgeColor = if (isRoomLive) chassis.auxAccent else chassis.inkMuted,
        trailingBadgeTextColor = if (isRoomLive) chassis.auxOnAccent else chassis.ink,
    ) {
        // Recessed Dark Phosphor VFD Room Code Display
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(chassis.displayWell)
                .border(1.2.dp, chassis.hairlineStrong, RoundedCornerShape(12.dp)),
        ) {
            // Subtle dot-matrix & scanline VFD backdrop
            Canvas(modifier = Modifier.matchParentSize()) {
                val step = 6.dp.toPx()
                var y = step
                while (y < size.height) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.025f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f,
                    )
                    y += step
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (isJoinedGuest) "REMOTE ROOM CODE" else "LIVE ROOM CODE",
                        color = chassis.displayMuted,
                        fontFamily = tokens.monoFont,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (isRoomLive) chassis.auxAccent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.07f))
                                .border(
                                    width = 1.dp,
                                    color = if (isRoomLive) chassis.auxAccent.copy(alpha = 0.7f) else chassis.displayMuted.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(4.dp),
                                )
                                .clickable(onClick = onToggleLive)
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = if (isRoomLive) "ON AIR" else "STANDBY",
                                color = if (isRoomLive) chassis.auxAccent else chassis.displayMuted,
                                fontFamily = tokens.monoFont,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (isJoinedGuest) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(chassis.critLed.copy(alpha = 0.22f))
                                    .clickable(onClick = onLeaveJoinedRoom)
                                    .padding(horizontal = 7.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    text = "LEAVE",
                                    color = chassis.critLed,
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
                }

                // Oversized Tabular Room Code Readout
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = roomCode,
                        color = chassis.auxAccent,
                        fontFamily = tokens.monoFont,
                        fontSize = 33.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.6.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${(currentTrack?.sampleRateHz ?: 48000) / 1000} kHz",
                            color = chassis.displayInk,
                            fontFamily = tokens.monoFont,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${currentTrack?.bitDepth ?: 24}-BIT SYNC",
                            color = chassis.displayMuted,
                            fontFamily = tokens.monoFont,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Now Spinning Status Line
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = chassis.auxAccent,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = currentTrack?.let { "${it.title} — ${it.artist}" } ?: "Idle Deck · Load a track to sync",
                        color = chassis.displayInk.copy(alpha = 0.88f),
                        fontFamily = tokens.bodyFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Clean BOUNZE! Invite URL Strip
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(9.dp))
                .background(chassis.chassisWell)
                .border(1.dp, chassis.hairline, RoundedCornerShape(9.dp))
                .clickable(onClick = onCopyInviteUrl)
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Link,
                contentDescription = null,
                tint = chassis.inkMuted,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = inviteUrl,
                color = chassis.inkSecondary,
                fontFamily = tokens.monoFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = "Copy URL",
                tint = chassis.ink,
                modifier = Modifier.size(14.dp),
            )
        }

        // Tactile Action Keycap Row
        Row(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            HardwareActionKeycap(
                label = "SHARE INVITE",
                icon = Icons.Rounded.Share,
                chassis = chassis,
                background = chassis.auxAccent,
                foreground = chassis.auxOnAccent,
                borderColor = chassis.hairlineStrong,
                modifier = Modifier.weight(1.45f),
                onClick = onShareInviteUrl,
            )
            HardwareActionKeycap(
                label = if (showQr) "HIDE QR" else "QR PASS",
                icon = Icons.Rounded.QrCode2,
                chassis = chassis,
                background = chassis.chassisRaised,
                foreground = chassis.ink,
                borderColor = chassis.hairline,
                modifier = Modifier.weight(1f),
                onClick = onToggleQr,
            )
            HardwareActionKeycap(
                label = "NEW",
                icon = Icons.Rounded.Refresh,
                chassis = chassis,
                background = chassis.chassisRaised,
                foreground = chassis.ink,
                borderColor = chassis.hairline,
                modifier = Modifier.weight(0.78f),
                onClick = onRegenerateCode,
            )
        }

        // Expandable Procedural Hardware Matrix QR Pass
        AnimatedVisibility(
            visible = showQr,
            enter = expandVertically(tween(220)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(11.dp))
                    .background(chassis.chassisWell)
                    .border(1.dp, chassis.hairline, RoundedCornerShape(11.dp))
                    .padding(12.dp),
            ) {
                HardwareMatrixQrCanvas(
                    seed = inviteUrl,
                    foreground = Color(0xFF111215),
                    background = Color(0xFFF6F4EE),
                    accent = chassis.auxAccent,
                    modifier = Modifier.size(92.dp),
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = "DIRECT ROOM PASS",
                        color = chassis.inkMuted,
                        fontFamily = tokens.monoFont,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = roomCode,
                        color = chassis.ink,
                        fontFamily = tokens.monoFont,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Scan from another BOUNZE! device to auto-sync clock and shared queue.",
                        color = chassis.inkSecondary,
                        fontFamily = tokens.bodyFont,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                    )
                }
            }
        }
    }
}

// =================================================================================================
// OPEN AUX: LIVE BEAT-REACTIVE ROOM WAVEFORM BANNER
// =================================================================================================

@Composable
private fun OpenAuxWaveformMonitorCard(
    chassis: StudioChassisColors,
    track: TrackEntity?,
    isLive: Boolean,
    driftMs: Int,
    syncOffsetTrimMs: Int,
    activeReactionBanner: String?,
    onNudgeOffset: (Int) -> Unit,
    onResetSync: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val bpm = (track?.bpm ?: 116).coerceIn(68, 178)
    val beatPeriodMs = remember(bpm) { (60_000f / bpm).roundToInt().coerceIn(320, 900) }

    val waveInf = rememberInfiniteTransition(label = "aux_wave_motion")
    val scrollPhase by waveInf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = beatPeriodMs * 4, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "aux_wave_scroll",
    )
    val beatPulse by waveInf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = beatPeriodMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "aux_beat_pulse",
    )

    val reactionFlash = remember { Animatable(0f) }
    LaunchedEffect(activeReactionBanner) {
        if (activeReactionBanner != null) {
            reactionFlash.snapTo(1f)
            reactionFlash.animateTo(0f, tween(900, easing = FastOutSlowInEasing))
        }
    }

    HardwareModuleFrame(
        chassis = chassis,
        sectionIndex = "02",
        title = "LIVE ROOM WAVEFORM",
        trailingBadge = "$bpm BPM",
        trailingBadgeColor = chassis.chassisWell,
        trailingBadgeTextColor = chassis.ink,
    ) {
        // Recessed Oscilloscope / Beat-Reactive Waveform Screen
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(chassis.displayWell)
                .border(1.2.dp, chassis.hairlineStrong, RoundedCornerShape(11.dp)),
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
            ) {
                val midY = size.height * 0.5f
                val gridColor = Color.White.copy(alpha = 0.06f)

                // Horizontal dB graticule
                drawLine(gridColor, Offset(0f, midY), Offset(size.width, midY), 1f)
                drawLine(gridColor, Offset(0f, size.height * 0.22f), Offset(size.width, size.height * 0.22f), 1f)
                drawLine(gridColor, Offset(0f, size.height * 0.78f), Offset(size.width, size.height * 0.78f), 1f)

                // Beat vertical divisions
                for (g in 1..7) {
                    val gx = size.width * (g / 8f)
                    drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), 1f)
                }

                // Multi-bar synchronized room waveform
                val barCount = 46
                val slotW = size.width / barCount
                val barW = (slotW * 0.56f).coerceAtLeast(2.dp.toPx())
                val beatImpact = if (isLive) (1f - beatPulse) * (1f - beatPulse) else 0.1f
                val burstBoost = 1f + reactionFlash.value * 0.28f

                for (i in 0 until barCount) {
                    val frac = i / barCount.toFloat()
                    val x = i * slotW + slotW * 0.5f
                    val harmonic1 = sin(frac * 15f + scrollPhase)
                    val harmonic2 = cos(frac * 27f - scrollPhase * 1.5f) * 0.5f
                    val harmonic3 = sin(frac * 7f + scrollPhase * 0.5f) * 0.35f
                    val rawEnergy = abs(harmonic1 + harmonic2 + harmonic3) / 1.85f
                    val env = (0.35f + 0.65f * sin(frac * PI).toFloat())
                    val activeHeight = if (isLive) {
                        (size.height * 0.14f + rawEnergy * size.height * 0.34f * env * (0.78f + beatImpact * 0.38f) * burstBoost)
                            .coerceAtMost(size.height * 0.46f)
                    } else {
                        size.height * 0.08f
                    }

                    val pastPlayhead = frac <= 0.62f
                    val barColor = when {
                        reactionFlash.value > 0.15f && pastPlayhead -> chassis.auxAccent
                        pastPlayhead -> chassis.auxAccent.copy(alpha = 0.88f)
                        else -> Color(0xFF566075).copy(alpha = 0.55f)
                    }

                    drawLine(
                        color = barColor,
                        start = Offset(x, midY - activeHeight),
                        end = Offset(x, midY + activeHeight),
                        strokeWidth = barW,
                        cap = StrokeCap.Round,
                    )
                }

                // Live Clock-Sync Playhead Cursor
                val cursorX = size.width * 0.62f
                drawLine(
                    color = Color.White,
                    start = Offset(cursorX, 0f),
                    end = Offset(cursorX, size.height),
                    strokeWidth = 1.6.dp.toPx(),
                )
                drawCircle(
                    color = chassis.auxAccent,
                    radius = 3.5.dp.toPx(),
                    center = Offset(cursorX, 4.dp.toPx()),
                )

                // Reaction phosphor ripple wave
                if (reactionFlash.value > 0.02f) {
                    val rippleRadius = size.width * (0.12f + (1f - reactionFlash.value) * 0.55f)
                    drawCircle(
                        color = chassis.auxAccent.copy(alpha = reactionFlash.value * 0.45f),
                        radius = rippleRadius,
                        center = Offset(cursorX, midY),
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }
            }

            // Overlay Telemetry Tags (Top-Left Beat LED & Top-Right Reaction Burst)
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    val beatGlow = if (isLive) (1f - beatPulse).coerceIn(0.25f, 1f) else 0.2f
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(chassis.auxAccent.copy(alpha = beatGlow)),
                    )
                    Text(
                        text = if (isLive) "PHASE LOCK · ±${driftMs}ms" else "CLOCK HALTED",
                        color = chassis.displayMuted,
                        fontFamily = tokens.monoFont,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (activeReactionBanner != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(chassis.auxAccent)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = activeReactionBanner,
                            color = chassis.auxOnAccent,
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
        }

        // Acoustic Latency Trim Rail
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SYNC OFFSET TRIM",
                    color = chassis.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${if (syncOffsetTrimMs >= 0) "+" else ""}${syncOffsetTrimMs} ms",
                    color = chassis.ink,
                    fontFamily = tokens.monoFont,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CompactTactileChip(
                    label = "-10ms",
                    chassis = chassis,
                    selected = false,
                    accent = chassis.auxAccent,
                    onAccent = chassis.auxOnAccent,
                    onClick = { onNudgeOffset(-10) },
                )
                CompactTactileChip(
                    label = "RESYNC",
                    chassis = chassis,
                    selected = syncOffsetTrimMs == 0,
                    accent = chassis.auxAccent,
                    onAccent = chassis.auxOnAccent,
                    onClick = onResetSync,
                )
                CompactTactileChip(
                    label = "+10ms",
                    chassis = chassis,
                    selected = false,
                    accent = chassis.auxAccent,
                    onAccent = chassis.auxOnAccent,
                    onClick = { onNudgeOffset(10) },
                )
            }
        }
    }
}

// =================================================================================================
// OPEN AUX: LIVE MEMBER PRESENCE RAIL WITH PING LATENCY (ms) + SPEAKER ARRAY MATRIX
// =================================================================================================

@Composable
private fun OpenAuxMemberPresenceCard(
    chassis: StudioChassisColors,
    members: List<AuxRoomMember>,
    selectedMemberId: String,
    showArrayPanel: Boolean,
    myRole: BounzeOpenAuxAndRicochetProtocol.SpeakerArrayRole,
    arrayGainDb: Float,
    arrayPhaseInverted: Boolean,
    onSelectMember: (String) -> Unit,
    onToggleArrayPanel: () -> Unit,
    onSelectMyRole: (BounzeOpenAuxAndRicochetProtocol.SpeakerArrayRole) -> Unit,
    onChangeGainDb: (Float) -> Unit,
    onTogglePhaseInvert: () -> Unit,
    onToggleMuteMember: (String) -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val avgPing = remember(members.map { it.currentPingMs }) {
        if (members.isEmpty()) 0 else members.sumOf { it.currentPingMs } / members.size
    }

    HardwareModuleFrame(
        chassis = chassis,
        sectionIndex = "03",
        title = "ROOM PRESENCE (${members.size})",
        trailingBadge = "AVG ${avgPing}ms",
        trailingBadgeColor = chassis.chassisWell,
        trailingBadgeTextColor = chassis.ink,
    ) {
        // Horizontal Presence Strip
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(members, key = { it.id }) { member ->
                val selected = member.id == selectedMemberId
                val pingColor = when {
                    member.muted -> chassis.inkMuted
                    member.currentPingMs <= 22 -> chassis.okLed
                    member.currentPingMs <= 45 -> chassis.warnLed
                    else -> chassis.critLed
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .width(126.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (selected) chassis.chassisRaised else chassis.chassisWell)
                        .border(
                            width = if (selected) 1.6.dp else 1.dp,
                            color = if (selected) chassis.auxAccent else chassis.hairline,
                            shape = RoundedCornerShape(11.dp),
                        )
                        .clickable { onSelectMember(member.id) }
                        .padding(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (member.isHost) chassis.auxAccent else chassis.displayWell)
                                .border(1.dp, chassis.hairlineStrong, RoundedCornerShape(7.dp)),
                        ) {
                            Text(
                                text = member.initials,
                                color = if (member.isHost) chassis.auxOnAccent else chassis.displayInk,
                                fontFamily = tokens.monoFont,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        // Ping Latency Pill + Micro Signal Bars
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            PingSignalBarsCanvas(
                                pingMs = member.currentPingMs,
                                barColor = pingColor,
                                mutedColor = chassis.hairline,
                                modifier = Modifier.size(width = 14.dp, height = 11.dp),
                            )
                            Text(
                                text = "${member.currentPingMs}ms",
                                color = pingColor,
                                fontFamily = tokens.monoFont,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = member.handle,
                            color = chassis.ink,
                            fontFamily = tokens.monoFont,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (member.muted) "MUTED" else "${member.deviceTag} · ${shortRoleTag(member.role)}",
                            color = chassis.inkMuted,
                            fontFamily = tokens.monoFont,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Selected Member Quick Action + Speaker Array Drawer Trigger
        val focusedMember = members.firstOrNull { it.id == selectedMemberId } ?: members.first()
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(9.dp))
                .background(chassis.chassisWell)
                .border(1.dp, chassis.hairline, RoundedCornerShape(9.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SpeakerGroup,
                    contentDescription = null,
                    tint = chassis.ink,
                    modifier = Modifier.size(15.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MY CHANNEL: ${myRole.label.uppercase(Locale.US)}",
                        color = chassis.ink,
                        fontFamily = tokens.monoFont,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Selected: ${focusedMember.handle} (${focusedMember.currentPingMs} ms)",
                        color = chassis.inkMuted,
                        fontFamily = tokens.monoFont,
                        fontSize = 8.5.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!focusedMember.isHost) {
                    CompactTactileChip(
                        label = if (focusedMember.muted) "UNMUTE" else "MUTE",
                        chassis = chassis,
                        selected = focusedMember.muted,
                        accent = chassis.critLed,
                        onAccent = Color.White,
                        onClick = { onToggleMuteMember(focusedMember.id) },
                    )
                }
                CompactTactileChip(
                    label = if (showArrayPanel) "HIDE BUS" else "SPEAKER BUS",
                    chassis = chassis,
                    selected = showArrayPanel,
                    accent = chassis.auxAccent,
                    onAccent = chassis.auxOnAccent,
                    onClick = onToggleArrayPanel,
                )
            }
        }

        // Integrated Multi-Device Speaker Array Acoustic Stage Panel
        AnimatedVisibility(
            visible = showArrayPanel,
            enter = expandVertically(tween(220)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(11.dp))
                    .background(chassis.chassisWell)
                    .border(1.dp, chassis.hairline, RoundedCornerShape(11.dp))
                    .padding(10.dp),
            ) {
                SpeakerArrayStageCanvas(
                    selectedRole = myRole,
                    accent = chassis.auxAccent,
                    chassis = chassis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp),
                )

                // Role Selector Keycaps
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    BounzeOpenAuxAndRicochetProtocol.SpeakerArrayRole.entries.forEach { role ->
                        val active = role == myRole
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) chassis.auxAccent else chassis.chassisRaised)
                                .border(
                                    width = 1.dp,
                                    color = if (active) chassis.hairlineStrong else chassis.hairline,
                                    shape = RoundedCornerShape(8.dp),
                                )
                                .clickable { onSelectMyRole(role) }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = role.label,
                                    color = if (active) chassis.auxOnAccent else chassis.ink,
                                    fontFamily = tokens.monoFont,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = role.desc,
                                    color = if (active) chassis.auxOnAccent.copy(alpha = 0.72f) else chassis.inkMuted,
                                    fontFamily = tokens.bodyFont,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = if (active) "ROUTED" else shortRoleTag(role),
                                color = if (active) chassis.auxOnAccent else chassis.inkMuted,
                                fontFamily = tokens.monoFont,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Channel Gain Trim & Phase Invert Row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = String.format(Locale.US, "TRIM %+.1f dB", arrayGainDb),
                        color = chassis.ink,
                        fontFamily = tokens.monoFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        CompactTactileChip(
                            label = "-1.5dB",
                            chassis = chassis,
                            selected = false,
                            accent = chassis.auxAccent,
                            onAccent = chassis.auxOnAccent,
                            onClick = { onChangeGainDb(-1.5f) },
                        )
                        CompactTactileChip(
                            label = "+1.5dB",
                            chassis = chassis,
                            selected = false,
                            accent = chassis.auxAccent,
                            onAccent = chassis.auxOnAccent,
                            onClick = { onChangeGainDb(1.5f) },
                        )
                        CompactTactileChip(
                            label = if (arrayPhaseInverted) "Ø INV" else "Ø 0°",
                            chassis = chassis,
                            selected = arrayPhaseInverted,
                            accent = chassis.warnLed,
                            onAccent = Color(0xFF111214),
                            onClick = onTogglePhaseInvert,
                        )
                    }
                }
            }
        }
    }
}

// =================================================================================================
// OPEN AUX: SYNCHRONIZED COLLABORATIVE QUEUE STRIP
// =================================================================================================

@Composable
private fun OpenAuxCollabQueueCard(
    chassis: StudioChassisColors,
    queue: List<AuxQueueEntry>,
    onUpvote: (String) -> Unit,
    onAddCurrentTrack: () -> Unit,
) {
    val tokens = LocalOrngTokens.current

    HardwareModuleFrame(
        chassis = chassis,
        sectionIndex = "04",
        title = "SHARED QUEUE DECK",
        trailingBadge = "${queue.size} TRACKS",
        trailingBadgeColor = chassis.chassisWell,
        trailingBadgeTextColor = chassis.ink,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            queue.forEachIndexed { idx, entry ->
                val isOnDeck = idx == 0
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isOnDeck) chassis.displayWell else chassis.chassisWell)
                        .border(
                            width = if (isOnDeck) 1.4.dp else 1.dp,
                            color = if (isOnDeck) chassis.auxAccent else chassis.hairline,
                            shape = RoundedCornerShape(10.dp),
                        )
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                ) {
                    // Track Index / Deck LED
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isOnDeck) chassis.auxAccent else chassis.chassisRaised)
                            .border(1.dp, if (isOnDeck) chassis.auxAccent else chassis.hairline, RoundedCornerShape(6.dp)),
                    ) {
                        Text(
                            text = if (isOnDeck) "ON" else String.format(Locale.US, "%02d", idx),
                            color = if (isOnDeck) chassis.auxOnAccent else chassis.inkMuted,
                            fontFamily = tokens.monoFont,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.title,
                            color = if (isOnDeck) chassis.displayInk else chassis.ink,
                            fontFamily = tokens.displayFont,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "${entry.artist} · @${entry.addedBy}",
                                color = if (isOnDeck) chassis.displayMuted else chassis.inkMuted,
                                fontFamily = tokens.bodyFont,
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Text(
                                text = entry.codecTag,
                                color = if (isOnDeck) chassis.auxAccent else chassis.inkSecondary,
                                fontFamily = tokens.monoFont,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Duration + Upvote Priority Button
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = entry.durationLabel,
                            color = if (isOnDeck) chassis.displayMuted else chassis.inkMuted,
                            fontFamily = tokens.monoFont,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!isOnDeck) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (entry.upvotedByMe) chassis.auxAccent else chassis.chassisRaised)
                                    .border(1.dp, if (entry.upvotedByMe) chassis.hairlineStrong else chassis.hairline, RoundedCornerShape(6.dp))
                                    .clickable { onUpvote(entry.id) }
                                    .padding(horizontal = 6.dp, vertical = 3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowUpward,
                                    contentDescription = "Upvote",
                                    tint = if (entry.upvotedByMe) chassis.auxOnAccent else chassis.ink,
                                    modifier = Modifier.size(11.dp),
                                )
                                Text(
                                    text = "${entry.votes}",
                                    color = if (entry.upvotedByMe) chassis.auxOnAccent else chassis.ink,
                                    fontFamily = tokens.monoFont,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        HardwareActionKeycap(
            label = "ADD CURRENT TRACK TO ROOM QUEUE",
            icon = Icons.Rounded.Add,
            chassis = chassis,
            background = chassis.chassisRaised,
            foreground = chassis.ink,
            borderColor = chassis.hairline,
            modifier = Modifier.fillMaxWidth(),
            onClick = onAddCurrentTrack,
        )
    }
}

// =================================================================================================
// OPEN AUX: QUICK REACTION MECHANICAL KEYCAP TRAY
// =================================================================================================

@Composable
private fun OpenAuxReactionTrayCard(
    chassis: StudioChassisColors,
    reactions: List<AuxReactionSpec>,
    activeBanner: String?,
    onTriggerReaction: (Int) -> Unit,
) {
    val tokens = LocalOrngTokens.current

    HardwareModuleFrame(
        chassis = chassis,
        sectionIndex = "05",
        title = "ROOM PULSE TRIGGERS",
        trailingBadge = if (activeBanner != null) "SENT" else "LIVE BUS",
        trailingBadgeColor = if (activeBanner != null) chassis.auxAccent else chassis.chassisWell,
        trailingBadgeTextColor = if (activeBanner != null) chassis.auxOnAccent else chassis.ink,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            reactions.chunked(3).forEachIndexed { rowIndex, rowItems ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    rowItems.forEachIndexed { colIndex, item ->
                        val flatIdx = rowIndex * 3 + colIndex
                        val interaction = remember { MutableInteractionSource() }
                        val pressed by interaction.collectIsPressedAsState()
                        val keyScale by animateFloatAsState(
                            targetValue = if (pressed) 0.95f else 1f,
                            animationSpec = spring(stiffness = Spring.StiffnessHigh),
                            label = "reaction_key_scale",
                        )
                        val isHighlighted = activeBanner?.startsWith(item.label) == true

                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .scale(keyScale)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isHighlighted) chassis.auxAccent else chassis.chassisRaised)
                                .border(
                                    width = if (isHighlighted) 1.5.dp else 1.dp,
                                    color = if (isHighlighted) chassis.hairlineStrong else chassis.hairline,
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null,
                                ) { onTriggerReaction(flatIdx) }
                                .padding(horizontal = 9.dp, vertical = 8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = item.code,
                                    color = if (isHighlighted) chassis.auxOnAccent.copy(alpha = 0.72f) else chassis.inkMuted,
                                    fontFamily = tokens.monoFont,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${item.count}",
                                    color = if (isHighlighted) chassis.auxOnAccent else chassis.inkSecondary,
                                    fontFamily = tokens.monoFont,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = item.label,
                                color = if (isHighlighted) chassis.auxOnAccent else chassis.ink,
                                fontFamily = tokens.monoFont,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

// =================================================================================================
// OPEN AUX: JOIN FRIEND'S ROOM BAY
// =================================================================================================

@Composable
private fun OpenAuxJoinBayCard(
    chassis: StudioChassisColors,
    joinInputRaw: String,
    onJoinInputChange: (String) -> Unit,
    onPasteCode: () -> Unit,
    onJoinRoom: () -> Unit,
) {
    val tokens = LocalOrngTokens.current

    HardwareModuleFrame(
        chassis = chassis,
        sectionIndex = "06",
        title = "JOIN EXTERNAL ROOM",
        trailingBadge = "NTP SYNC",
        trailingBadgeColor = chassis.chassisWell,
        trailingBadgeTextColor = chassis.inkMuted,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(chassis.displayWell)
                    .border(1.2.dp, chassis.hairlineStrong, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp),
            ) {
                if (joinInputRaw.isEmpty()) {
                    Text(
                        text = "BNZ-XXXX",
                        color = chassis.displayMuted.copy(alpha = 0.6f),
                        fontFamily = tokens.monoFont,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = joinInputRaw,
                    onValueChange = onJoinInputChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = chassis.auxAccent,
                        fontFamily = tokens.monoFont,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.6.sp,
                    ),
                    cursorBrush = SolidColor(chassis.auxAccent),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            HardwareIconKeycap(
                icon = Icons.Rounded.ContentPaste,
                contentDescription = "Paste Code",
                chassis = chassis,
                size = 44.dp,
                onClick = onPasteCode,
            )

            HardwareActionKeycap(
                label = "LOCK IN",
                icon = Icons.Rounded.Sync,
                chassis = chassis,
                background = chassis.auxAccent,
                foreground = chassis.auxOnAccent,
                borderColor = chassis.hairlineStrong,
                modifier = Modifier.width(106.dp),
                onClick = onJoinRoom,
            )
        }
    }
}

// =================================================================================================
// RICOCHET: PRECISION ANIMATED SONAR / RADAR CANVAS
// =================================================================================================

@Composable
private fun RicochetRadarScopeCard(
    chassis: StudioChassisColors,
    peers: List<RicochetPeerDevice>,
    selectedPeerId: String,
    scanning: Boolean,
    beamStage: RicochetBeamStage,
    beamProgress: Float,
    formatLabel: String,
    onToggleScan: () -> Unit,
    onSelectPeer: (String) -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val radarInf = rememberInfiniteTransition(label = "ricochet_radar")
    val sweepDeg by radarInf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "radar_sweep_deg",
    )
    val rfRingWave by radarInf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "radar_rf_ring",
    )

    val selectedPeer = peers.firstOrNull { it.id == selectedPeerId } ?: peers.first()

    HardwareModuleFrame(
        chassis = chassis,
        sectionIndex = "RF-1",
        title = "RICOCHET PROXIMITY RADAR",
        trailingBadge = if (scanning) "5.8 GHz LIVE" else "HOLD",
        trailingBadgeColor = if (scanning) chassis.ricochetAccent else chassis.chassisWell,
        trailingBadgeTextColor = if (scanning) chassis.ricochetOnAccent else chassis.inkMuted,
    ) {
        // Recessed Circular Radar CRT Scope
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(chassis.displayWell)
                .border(1.4.dp, chassis.hairlineStrong, RoundedCornerShape(14.dp))
                .padding(12.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                // Scope Top Readout Strip
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "RANGE 10m · ${peers.size} NODES",
                        color = chassis.displayMuted,
                        fontFamily = tokens.monoFont,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = formatLabel,
                        color = chassis.ricochetAccent,
                        fontFamily = tokens.monoFont,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Interactive Radar Canvas (tap any blip to lock target!)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .aspectRatio(1f)
                        .pointerInput(peers) {
                            detectTapGestures { tapOffset ->
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val maxR = minOf(size.width, size.height) * 0.44f
                                var nearestId: String? = null
                                var nearestDist = Float.MAX_VALUE
                                peers.forEach { peer ->
                                    val rFrac = (peer.distanceMeters / 10f).coerceIn(0.18f, 0.92f)
                                    val rad = Math.toRadians(peer.angleDeg.toDouble())
                                    val px = cx + (maxR * rFrac * cos(rad)).toFloat()
                                    val py = cy + (maxR * rFrac * sin(rad)).toFloat()
                                    val d = hypot(tapOffset.x - px, tapOffset.y - py)
                                    if (d < nearestDist && d < 72f) {
                                        nearestDist = d
                                        nearestId = peer.id
                                    }
                                }
                                if (nearestId != null) {
                                    onSelectPeer(nearestId!!)
                                }
                            }
                        },
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val maxR = size.minDimension * 0.45f
                        val gridStroke = Color(0xFF28303D)
                        val dashed = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)

                        // Outer bezel ring + azimuth ticks (every 15 degrees)
                        drawCircle(
                            color = Color(0xFF1D222C),
                            radius = maxR * 1.04f,
                            center = c,
                            style = Stroke(width = 1.5.dp.toPx()),
                        )
                        for (deg in 0 until 360 step 15) {
                            val rad = Math.toRadians(deg.toDouble())
                            val major = deg % 90 == 0
                            val inner = maxR * if (major) 0.92f else 0.97f
                            val outer = maxR * 1.04f
                            drawLine(
                                color = if (major) Color(0xFF5D677B) else Color(0xFF2B3342),
                                start = Offset(c.x + (inner * cos(rad)).toFloat(), c.y + (inner * sin(rad)).toFloat()),
                                end = Offset(c.x + (outer * cos(rad)).toFloat(), c.y + (outer * sin(rad)).toFloat()),
                                strokeWidth = if (major) 1.6.dp.toPx() else 1.dp.toPx(),
                            )
                        }

                        // Concentric RF range rings (2.5m, 5m, 7.5m, 10m)
                        listOf(0.25f, 0.50f, 0.75f, 1.0f).forEachIndexed { idx, frac ->
                            drawCircle(
                                color = gridStroke,
                                radius = maxR * frac,
                                center = c,
                                style = Stroke(
                                    width = 1.dp.toPx(),
                                    pathEffect = if (idx == 3) null else dashed,
                                ),
                            )
                        }

                        // Polar crosshairs
                        drawLine(gridStroke, Offset(c.x - maxR, c.y), Offset(c.x + maxR, c.y), 1.dp.toPx())
                        drawLine(gridStroke, Offset(c.x, c.y - maxR), Offset(c.x, c.y + maxR), 1.dp.toPx())

                        // Expanding RF beacon wave ring
                        if (scanning) {
                            val waveR = maxR * (0.12f + rfRingWave * 0.88f)
                            drawCircle(
                                color = chassis.ricochetAccent.copy(alpha = (1f - rfRingWave) * 0.36f),
                                radius = waveR,
                                center = c,
                                style = Stroke(width = 1.6.dp.toPx()),
                            )
                        }

                        // Rotating Radar Sweep Cone
                        if (scanning) {
                            val sweepTrail = 52f
                            for (step in 0..10) {
                                val frac = step / 10f
                                val arcStart = sweepDeg - sweepTrail * (1f - frac)
                                drawArc(
                                    color = chassis.ricochetAccent.copy(alpha = 0.025f + frac * 0.16f),
                                    startAngle = arcStart,
                                    sweepAngle = sweepTrail / 10f + 0.8f,
                                    useCenter = true,
                                    topLeft = Offset(c.x - maxR, c.y - maxR),
                                    size = Size(maxR * 2f, maxR * 2f),
                                )
                            }
                            val leadRad = Math.toRadians(sweepDeg.toDouble())
                            drawLine(
                                color = chassis.ricochetAccent.copy(alpha = 0.92f),
                                start = c,
                                end = Offset(c.x + (maxR * cos(leadRad)).toFloat(), c.y + (maxR * sin(leadRad)).toFloat()),
                                strokeWidth = 1.8.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }

                        // Target Lock Vector & Active Energy Beam
                        val targetFrac = (selectedPeer.distanceMeters / 10f).coerceIn(0.18f, 0.92f)
                        val targetRad = Math.toRadians(selectedPeer.angleDeg.toDouble())
                        val targetPos = Offset(
                            c.x + (maxR * targetFrac * cos(targetRad)).toFloat(),
                            c.y + (maxR * targetFrac * sin(targetRad)).toFloat(),
                        )

                        drawLine(
                            color = chassis.ricochetAccent.copy(alpha = 0.45f),
                            start = c,
                            end = targetPos,
                            strokeWidth = 1.2.dp.toPx(),
                            pathEffect = dashed,
                        )

                        if (beamStage == RicochetBeamStage.HANDSHAKE || beamStage == RicochetBeamStage.BEAMING) {
                            val beamTip = Offset(
                                c.x + (targetPos.x - c.x) * beamProgress.coerceIn(0.08f, 1f),
                                c.y + (targetPos.y - c.y) * beamProgress.coerceIn(0.08f, 1f),
                            )
                            drawLine(
                                brush = Brush.linearGradient(
                                    colors = listOf(chassis.ricochetAccent, Color(0xFFFFD166), Color.White),
                                    start = c,
                                    end = beamTip,
                                ),
                                start = c,
                                end = beamTip,
                                strokeWidth = 3.5.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 4.dp.toPx(),
                                center = beamTip,
                            )
                        } else if (beamStage == RicochetBeamStage.VERIFIED) {
                            drawLine(
                                color = chassis.okLed,
                                start = c,
                                end = targetPos,
                                strokeWidth = 2.4.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }

                        // Render Nearby Device Blips
                        peers.forEach { peer ->
                            val rFrac = (peer.distanceMeters / 10f).coerceIn(0.18f, 0.92f)
                            val rad = Math.toRadians(peer.angleDeg.toDouble())
                            val pos = Offset(
                                c.x + (maxR * rFrac * cos(rad)).toFloat(),
                                c.y + (maxR * rFrac * sin(rad)).toFloat(),
                            )
                            val isSelected = peer.id == selectedPeerId
                            val blipColor = when {
                                isSelected && beamStage == RicochetBeamStage.VERIFIED -> chassis.okLed
                                isSelected -> chassis.ricochetAccent
                                else -> Color(0xFFD5DCE8)
                            }

                            if (isSelected) {
                                // Precision target reticle brackets
                                drawCircle(
                                    color = blipColor.copy(alpha = 0.28f),
                                    radius = 14.dp.toPx(),
                                    center = pos,
                                )
                                drawCircle(
                                    color = blipColor,
                                    radius = 11.dp.toPx(),
                                    center = pos,
                                    style = Stroke(width = 1.5.dp.toPx()),
                                )
                            }
                            drawCircle(
                                color = blipColor,
                                radius = if (isSelected) 5.dp.toPx() else 3.8.dp.toPx(),
                                center = pos,
                            )
                        }

                        // Center Transmitter Core (This Device)
                        drawCircle(Color(0xFF0E1117), 9.dp.toPx(), c)
                        drawCircle(chassis.ricochetAccent, 9.dp.toPx(), c, style = Stroke(1.6.dp.toPx()))
                        drawCircle(Color.White, 3.2.dp.toPx(), c)
                    }
                }

                // Target Telemetry Bar Beneath Scope
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LOCKED: ${selectedPeer.name.uppercase(Locale.US)} (${selectedPeer.owner})",
                            color = chassis.displayInk,
                            fontFamily = tokens.monoFont,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${selectedPeer.distanceMeters} m · ${selectedPeer.rssiDbm} dBm · ${selectedPeer.linkMbps} Mbps",
                            color = chassis.displayMuted,
                            fontFamily = tokens.monoFont,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (scanning) chassis.ricochetAccent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f))
                            .border(1.dp, if (scanning) chassis.ricochetAccent else chassis.displayMuted, RoundedCornerShape(6.dp))
                            .clickable(onClick = onToggleScan)
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = if (scanning) "SWEEP ON" else "SWEEP OFF",
                            color = if (scanning) chassis.ricochetAccent else chassis.displayMuted,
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
        }
    }
}

// =================================================================================================
// RICOCHET: ANIMATED BEAM TRANSFER PROGRESS BAR (FLAC · 24-bit) & PAYLOAD BAY
// =================================================================================================

@Composable
private fun RicochetTransferDeckCard(
    chassis: StudioChassisColors,
    track: TrackEntity?,
    targetPeer: RicochetPeerDevice,
    beamStage: RicochetBeamStage,
    beamProgress: Float,
    beamSpeedMbps: Float,
    formatLabel: String,
    payloadSizeMb: Float,
    includeArtwork: Boolean,
    includeLyrics: Boolean,
    includeDspTags: Boolean,
    onToggleArtwork: () -> Unit,
    onToggleLyrics: () -> Unit,
    onToggleDspTags: () -> Unit,
    onStartBeam: () -> Unit,
    onCancelBeam: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val smoothProgress by animateFloatAsState(
        targetValue = beamProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 110, easing = LinearEasing),
        label = "beam_progress_anim",
    )
    val transferredMb = payloadSizeMb * smoothProgress
    val statusBadge = when (beamStage) {
        RicochetBeamStage.IDLE -> formatLabel
        RicochetBeamStage.HANDSHAKE -> "HANDSHAKE"
        RicochetBeamStage.BEAMING -> "BEAMING ${(smoothProgress * 100f).roundToInt()}%"
        RicochetBeamStage.VERIFIED -> "SHA-256 OK"
    }
    val statusColor = when (beamStage) {
        RicochetBeamStage.VERIFIED -> chassis.okLed
        RicochetBeamStage.HANDSHAKE, RicochetBeamStage.BEAMING -> chassis.ricochetAccent
        RicochetBeamStage.IDLE -> chassis.chassisWell
    }
    val statusTextColor = when (beamStage) {
        RicochetBeamStage.VERIFIED -> Color(0xFF0E1114)
        RicochetBeamStage.HANDSHAKE, RicochetBeamStage.BEAMING -> chassis.ricochetOnAccent
        RicochetBeamStage.IDLE -> chassis.ink
    }

    HardwareModuleFrame(
        chassis = chassis,
        sectionIndex = "RF-2",
        title = "LOSSLESS BEAM CONSOLE",
        trailingBadge = statusBadge,
        trailingBadgeColor = statusColor,
        trailingBadgeTextColor = statusTextColor,
    ) {
        // Payload Master Track Spec Plate
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(chassis.chassisWell)
                .border(1.dp, chassis.hairline, RoundedCornerShape(10.dp))
                .padding(horizontal = 11.dp, vertical = 9.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track?.title?.ifBlank { "Studio Lossless Master" } ?: "Studio Lossless Master",
                    color = chassis.ink,
                    fontFamily = tokens.displayFont,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${track?.artist?.ifBlank { "BOUNZE! Library" } ?: "BOUNZE! Library"} · ${String.format(Locale.US, "%.1f MB", payloadSizeMb)}",
                    color = chassis.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(chassis.displayWell)
                    .border(1.dp, chassis.ricochetAccent.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = formatLabel,
                    color = chassis.ricochetAccent,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Payload Toggle Switches (Cover Art, Lyrics, DSP Tags)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            CompactTactileChip(
                label = "ARTWORK",
                chassis = chassis,
                selected = includeArtwork,
                accent = chassis.ricochetAccent,
                onAccent = chassis.ricochetOnAccent,
                modifier = Modifier.weight(1f),
                onClick = onToggleArtwork,
            )
            CompactTactileChip(
                label = "LYRICS",
                chassis = chassis,
                selected = includeLyrics,
                accent = chassis.ricochetAccent,
                onAccent = chassis.ricochetOnAccent,
                modifier = Modifier.weight(1f),
                onClick = onToggleLyrics,
            )
            CompactTactileChip(
                label = "EQ TAGS",
                chassis = chassis,
                selected = includeDspTags,
                accent = chassis.ricochetAccent,
                onAccent = chassis.ricochetOnAccent,
                modifier = Modifier.weight(1f),
                onClick = onToggleDspTags,
            )
        }

        // Recessed Segmented LED Beam Transfer Progress Monitor
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(11.dp))
                .background(chassis.displayWell)
                .border(1.2.dp, chassis.hairlineStrong, RoundedCornerShape(11.dp))
                .padding(11.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = when (beamStage) {
                        RicochetBeamStage.IDLE -> "READY -> ${targetPeer.name.uppercase(Locale.US)}"
                        RicochetBeamStage.HANDSHAKE -> "PAIRING ${targetPeer.name.uppercase(Locale.US)}..."
                        RicochetBeamStage.BEAMING -> String.format(Locale.US, "%.1f / %.1f MB · %.1f MB/s", transferredMb, payloadSizeMb, beamSpeedMbps)
                        RicochetBeamStage.VERIFIED -> "VERIFIED ON ${targetPeer.name.uppercase(Locale.US)}"
                    },
                    color = if (beamStage == RicochetBeamStage.VERIFIED) chassis.okLed else chassis.displayInk,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${(smoothProgress * 100f).roundToInt()}%",
                    color = if (beamStage == RicochetBeamStage.VERIFIED) chassis.okLed else chassis.ricochetAccent,
                    fontFamily = tokens.monoFont,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Segmented Hardware LED Progress Bar (28 physical LED cells)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp),
            ) {
                val segments = 28
                val gap = 2.5.dp.toPx()
                val segW = (size.width - gap * (segments - 1)) / segments
                val litCount = (smoothProgress * segments).roundToInt()
                val activeColor = if (beamStage == RicochetBeamStage.VERIFIED) chassis.okLed else chassis.ricochetAccent

                for (i in 0 until segments) {
                    val x = i * (segW + gap)
                    val isLit = i < litCount
                    val isHead = i == litCount - 1 && beamStage == RicochetBeamStage.BEAMING
                    val cellColor = when {
                        isHead -> Color.White
                        isLit -> activeColor
                        else -> Color(0xFF212631)
                    }
                    drawRoundRect(
                        color = cellColor,
                        topLeft = Offset(x, 0f),
                        size = Size(segW, size.height),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                    )
                }
            }
        }

        // Beam Trigger / Cancel Hardware Keycap Row
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            val isTransferring = beamStage == RicochetBeamStage.HANDSHAKE || beamStage == RicochetBeamStage.BEAMING
            HardwareActionKeycap(
                label = when (beamStage) {
                    RicochetBeamStage.IDLE -> "BEAM TO ${targetPeer.owner.uppercase(Locale.US)}"
                    RicochetBeamStage.HANDSHAKE -> "PAIRING..."
                    RicochetBeamStage.BEAMING -> "TRANSMITTING..."
                    RicochetBeamStage.VERIFIED -> "BEAM AGAIN"
                },
                icon = if (beamStage == RicochetBeamStage.VERIFIED) Icons.Rounded.Check else Icons.Rounded.Send,
                chassis = chassis,
                background = if (beamStage == RicochetBeamStage.VERIFIED) chassis.okLed else chassis.ricochetAccent,
                foreground = if (beamStage == RicochetBeamStage.VERIFIED) Color(0xFF0E1114) else chassis.ricochetOnAccent,
                borderColor = chassis.hairlineStrong,
                modifier = Modifier.weight(1.4f),
                onClick = { if (!isTransferring) onStartBeam() },
            )
            if (isTransferring) {
                HardwareActionKeycap(
                    label = "ABORT",
                    icon = Icons.Rounded.Close,
                    chassis = chassis,
                    background = chassis.chassisRaised,
                    foreground = chassis.critLed,
                    borderColor = chassis.critLed.copy(alpha = 0.6f),
                    modifier = Modifier.weight(0.75f),
                    onClick = onCancelBeam,
                )
            }
        }
    }
}

// =================================================================================================
// RICOCHET: TAP-TO-BEAM NEARBY DEVICE CARDS
// =================================================================================================

@Composable
private fun RicochetNearbyDevicesCard(
    chassis: StudioChassisColors,
    peers: List<RicochetPeerDevice>,
    selectedPeerId: String,
    beamStage: RicochetBeamStage,
    formatLabel: String,
    onTapBeamPeer: (RicochetPeerDevice) -> Unit,
    onRescan: () -> Unit,
) {
    val tokens = LocalOrngTokens.current

    HardwareModuleFrame(
        chassis = chassis,
        sectionIndex = "RF-3",
        title = "TAP-TO-BEAM NEARBY DEVICES",
        trailingBadge = "${peers.size} READY",
        trailingBadgeColor = chassis.chassisWell,
        trailingBadgeTextColor = chassis.ink,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            peers.forEach { peer ->
                val isSelected = peer.id == selectedPeerId
                val isActiveBeam = isSelected && (beamStage == RicochetBeamStage.HANDSHAKE || beamStage == RicochetBeamStage.BEAMING)
                val isDone = isSelected && beamStage == RicochetBeamStage.VERIFIED

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (isSelected) chassis.chassisRaised else chassis.chassisWell)
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = when {
                                isDone -> chassis.okLed
                                isSelected -> chassis.ricochetAccent
                                else -> chassis.hairline
                            },
                            shape = RoundedCornerShape(11.dp),
                        )
                        .clickable { onTapBeamPeer(peer) }
                        .padding(horizontal = 11.dp, vertical = 10.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) chassis.displayWell else chassis.chassis)
                            .border(1.dp, chassis.hairline, RoundedCornerShape(8.dp)),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WifiTethering,
                            contentDescription = null,
                            tint = if (isDone) chassis.okLed else if (isSelected) chassis.ricochetAccent else chassis.inkMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = peer.name,
                                color = chassis.ink,
                                fontFamily = tokens.displayFont,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "· ${peer.owner}",
                                color = chassis.inkSecondary,
                                fontFamily = tokens.bodyFont,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = "${peer.distanceMeters}m · ${peer.rssiDbm} dBm · ${peer.protocolTag}",
                            color = chassis.inkMuted,
                            fontFamily = tokens.monoFont,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(
                                when {
                                    isDone -> chassis.okLed
                                    isActiveBeam -> chassis.ricochetAccent
                                    isSelected -> chassis.ricochetAccent
                                    else -> chassis.chassisRaised
                                }
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected || isDone) chassis.hairlineStrong else chassis.hairline,
                                shape = RoundedCornerShape(7.dp),
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = when {
                                isDone -> "DONE"
                                isActiveBeam -> "LIVE"
                                else -> "BEAM"
                            },
                            color = when {
                                isDone -> Color(0xFF0E1114)
                                isSelected -> chassis.ricochetOnAccent
                                else -> chassis.ink
                            },
                            fontFamily = tokens.monoFont,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "TAP ANY CARD TO BEAM $formatLabel",
                color = chassis.inkMuted,
                fontFamily = tokens.monoFont,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            CompactTactileChip(
                label = "RESCAN RF",
                chassis = chassis,
                selected = false,
                accent = chassis.ricochetAccent,
                onAccent = chassis.ricochetOnAccent,
                onClick = onRescan,
            )
        }
    }
}

// =================================================================================================
// RICOCHET: PAIRING TICKET PASS & LEDGER
// =================================================================================================

@Composable
private fun RicochetTicketPassCard(
    chassis: StudioChassisColors,
    pairCode: String,
    track: TrackEntity?,
    showQr: Boolean,
    onToggleQr: () -> Unit,
    onRegenPairCode: () -> Unit,
    onCopyLink: () -> Unit,
    onShareLink: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val ticketUrl = remember(pairCode, track?.id) {
        BounzeOpenAuxAndRicochetProtocol.buildRicochetShareUrl(pairCode, track)
    }

    HardwareModuleFrame(
        chassis = chassis,
        sectionIndex = "RF-4",
        title = "DIRECT PAIRING TICKET",
        trailingBadge = pairCode,
        trailingBadgeColor = chassis.displayWell,
        trailingBadgeTextColor = chassis.ricochetAccent,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(9.dp))
                .background(chassis.chassisWell)
                .border(1.dp, chassis.hairline, RoundedCornerShape(9.dp))
                .clickable(onClick = onCopyLink)
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Link,
                contentDescription = null,
                tint = chassis.inkMuted,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = ticketUrl,
                color = chassis.inkSecondary,
                fontFamily = tokens.monoFont,
                fontSize = 10.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = "Copy Link",
                tint = chassis.ink,
                modifier = Modifier.size(14.dp),
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            HardwareActionKeycap(
                label = "SHARE TICKET",
                icon = Icons.Rounded.Share,
                chassis = chassis,
                background = chassis.ricochetAccent,
                foreground = chassis.ricochetOnAccent,
                borderColor = chassis.hairlineStrong,
                modifier = Modifier.weight(1.4f),
                onClick = onShareLink,
            )
            HardwareActionKeycap(
                label = if (showQr) "HIDE QR" else "QR TICKET",
                icon = Icons.Rounded.QrCode2,
                chassis = chassis,
                background = chassis.chassisRaised,
                foreground = chassis.ink,
                borderColor = chassis.hairline,
                modifier = Modifier.weight(1f),
                onClick = onToggleQr,
            )
            HardwareActionKeycap(
                label = "NEW",
                icon = Icons.Rounded.Refresh,
                chassis = chassis,
                background = chassis.chassisRaised,
                foreground = chassis.ink,
                borderColor = chassis.hairline,
                modifier = Modifier.weight(0.75f),
                onClick = onRegenPairCode,
            )
        }

        AnimatedVisibility(
            visible = showQr,
            enter = expandVertically(tween(220)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(11.dp))
                    .background(chassis.chassisWell)
                    .border(1.dp, chassis.hairline, RoundedCornerShape(11.dp))
                    .padding(12.dp),
            ) {
                HardwareMatrixQrCanvas(
                    seed = ticketUrl,
                    foreground = Color(0xFF111215),
                    background = Color(0xFFF6F4EE),
                    accent = chassis.ricochetAccent,
                    modifier = Modifier.size(92.dp),
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = "RICOCHET CLAIM KEY",
                        color = chassis.inkMuted,
                        fontFamily = tokens.monoFont,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = pairCode,
                        color = chassis.ink,
                        fontFamily = tokens.monoFont,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Direct peer handoff for full lossless FLAC, cover artwork, and synced lyrics.",
                        color = chassis.inkSecondary,
                        fontFamily = tokens.bodyFont,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun RicochetLedgerCard(
    chassis: StudioChassisColors,
    logs: List<RicochetBeamLog>,
) {
    val tokens = LocalOrngTokens.current

    HardwareModuleFrame(
        chassis = chassis,
        sectionIndex = "RF-5",
        title = "TRANSFER LEDGER",
        trailingBadge = "${logs.size} LOGGED",
        trailingBadgeColor = chassis.chassisWell,
        trailingBadgeTextColor = chassis.inkMuted,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            logs.take(4).forEach { log ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(chassis.chassisWell)
                        .border(1.dp, chassis.hairline, RoundedCornerShape(9.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = log.trackTitle,
                            color = chassis.ink,
                            fontFamily = tokens.displayFont,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${log.peerName} · ${log.formatTag} · ${String.format(Locale.US, "%.1f MB", log.sizeMb)}",
                            color = chassis.inkMuted,
                            fontFamily = tokens.monoFont,
                            fontSize = 8.5.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = if (log.verified) "OK" else "ERR",
                            color = if (log.verified) chassis.okLed else chassis.critLed,
                            fontFamily = tokens.monoFont,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = log.timestamp,
                            color = chassis.inkMuted,
                            fontFamily = tokens.monoFont,
                            fontSize = 8.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

// =================================================================================================
// INDUSTRIAL HARDWARE PRIMITIVES & PROCEDURAL CANVASES
// =================================================================================================

@Composable
private fun HardwareModuleFrame(
    chassis: StudioChassisColors,
    sectionIndex: String,
    title: String,
    trailingBadge: String,
    trailingBadgeColor: Color,
    trailingBadgeTextColor: Color,
    content: @Composable () -> Unit,
) {
    val tokens = LocalOrngTokens.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(chassis.chassis)
            .border(1.2.dp, chassis.hairline, RoundedCornerShape(16.dp)),
    ) {
        // Milled top specular highlight + subtle corner hex registration screws
        Canvas(modifier = Modifier.matchParentSize()) {
            drawLine(
                color = chassis.specularTop,
                start = Offset(14.dp.toPx(), 1.dp.toPx()),
                end = Offset(size.width - 14.dp.toPx(), 1.dp.toPx()),
                strokeWidth = 1.dp.toPx(),
            )
            val screwR = 2.dp.toPx()
            val inset = 7.dp.toPx()
            val screwColor = chassis.hairlineStrong.copy(alpha = 0.45f)
            drawCircle(screwColor, screwR, Offset(inset, inset))
            drawCircle(screwColor, screwR, Offset(size.width - inset, inset))
            drawCircle(screwColor, screwR, Offset(inset, size.height - inset))
            drawCircle(screwColor, screwR, Offset(size.width - inset, size.height - inset))
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = sectionIndex,
                        color = chassis.inkMuted,
                        fontFamily = tokens.monoFont,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Box(
                        modifier = Modifier
                            .size(width = 1.dp, height = 10.dp)
                            .background(chassis.hairlineStrong),
                    )
                    Text(
                        text = title,
                        color = chassis.ink,
                        fontFamily = tokens.monoFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.9.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(trailingBadgeColor)
                        .border(1.dp, chassis.hairline, RoundedCornerShape(5.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = trailingBadge,
                        color = trailingBadgeTextColor,
                        fontFamily = tokens.monoFont,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            content()
        }
    }
}

@Composable
private fun HardwareActionKeycap(
    label: String,
    icon: ImageVector,
    chassis: StudioChassisColors,
    background: Color,
    foreground: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "keycap_scale",
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        modifier = modifier
            .height(42.dp)
            .scale(scale)
            .clip(RoundedCornerShape(10.dp))
            .background(background)
            .border(1.4.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = foreground,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = label,
            color = foreground,
            fontFamily = tokens.monoFont,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.6.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HardwareIconKeycap(
    icon: ImageVector,
    contentDescription: String,
    chassis: StudioChassisColors,
    size: Dp,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "icon_keycap_scale",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .scale(scale)
            .clip(RoundedCornerShape(10.dp))
            .background(chassis.chassisRaised)
            .border(1.2.dp, chassis.hairlineStrong, RoundedCornerShape(10.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = chassis.ink,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun CompactTactileChip(
    label: String,
    chassis: StudioChassisColors,
    selected: Boolean,
    accent: Color,
    onAccent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(if (selected) accent else chassis.chassisRaised)
            .border(
                width = 1.dp,
                color = if (selected) chassis.hairlineStrong else chassis.hairline,
                shape = RoundedCornerShape(7.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            color = if (selected) onAccent else chassis.ink,
            fontFamily = tokens.monoFont,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PingSignalBarsCanvas(
    pingMs: Int,
    barColor: Color,
    mutedColor: Color,
    modifier: Modifier = Modifier,
) {
    val litBars = when {
        pingMs <= 18 -> 4
        pingMs <= 32 -> 3
        pingMs <= 50 -> 2
        else -> 1
    }
    Canvas(modifier = modifier) {
        val gap = 1.5.dp.toPx()
        val barW = (size.width - gap * 3) / 4f
        for (i in 0 until 4) {
            val hFrac = (i + 1) / 4f
            val barH = size.height * hFrac
            val x = i * (barW + gap)
            val y = size.height - barH
            drawRoundRect(
                color = if (i < litBars) barColor else mutedColor,
                topLeft = Offset(x, y),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
            )
        }
    }
}

@Composable
private fun SpeakerArrayStageCanvas(
    selectedRole: BounzeOpenAuxAndRicochetProtocol.SpeakerArrayRole,
    accent: Color,
    chassis: StudioChassisColors,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(chassis.displayWell)
            .border(1.dp, chassis.hairlineStrong, RoundedCornerShape(9.dp)),
    ) {
        val cx = size.width / 2f
        val cy = size.height * 0.56f
        val listenerPos = Offset(cx, size.height * 0.78f)
        val dimColor = Color(0xFF394254)

        // Room acoustic grid arcs
        listOf(0.32f, 0.58f, 0.84f).forEach { f ->
            drawArc(
                color = dimColor.copy(alpha = 0.45f),
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(listenerPos.x - size.width * 0.42f * f, listenerPos.y - size.height * 0.72f * f),
                size = Size(size.width * 0.84f * f, size.height * 1.44f * f),
                style = Stroke(width = 1.dp.toPx()),
            )
        }

        val leftPos = Offset(size.width * 0.20f, size.height * 0.30f)
        val rightPos = Offset(size.width * 0.80f, size.height * 0.30f)
        val centerPos = Offset(cx, size.height * 0.24f)
        val subPos = Offset(cx, size.height * 0.50f)

        val nodes = listOf(
            Triple(leftPos, BounzeOpenAuxAndRicochetProtocol.SpeakerArrayRole.LEFT_CH, selectedRole == BounzeOpenAuxAndRicochetProtocol.SpeakerArrayRole.LEFT_CH || selectedRole == BounzeOpenAuxAndRicochetProtocol.SpeakerArrayRole.STEREO_FULL),
            Triple(rightPos, BounzeOpenAuxAndRicochetProtocol.SpeakerArrayRole.RIGHT_CH, selectedRole == BounzeOpenAuxAndRicochetProtocol.SpeakerArrayRole.RIGHT_CH || selectedRole == BounzeOpenAuxAndRicochetProtocol.SpeakerArrayRole.STEREO_FULL),
            Triple(centerPos, BounzeOpenAuxAndRicochetProtocol.SpeakerArrayRole.VOCAL_CENTER, selectedRole == BounzeOpenAuxAndRicochetProtocol.SpeakerArrayRole.VOCAL_CENTER),
            Triple(subPos, BounzeOpenAuxAndRicochetProtocol.SpeakerArrayRole.SUB_BASS, selectedRole == BounzeOpenAuxAndRicochetProtocol.SpeakerArrayRole.SUB_BASS),
        )

        nodes.forEach { (pos, _, active) ->
            if (active) {
                drawLine(
                    color = accent.copy(alpha = 0.5f),
                    start = pos,
                    end = listenerPos,
                    strokeWidth = 1.5.dp.toPx(),
                )
                drawCircle(accent.copy(alpha = 0.22f), 11.dp.toPx(), pos)
            }
            drawCircle(
                color = if (active) accent else dimColor,
                radius = 5.dp.toPx(),
                center = pos,
            )
        }

        // Listener sweet-spot marker
        drawCircle(Color.White, 4.dp.toPx(), listenerPos)
        drawCircle(Color.White.copy(alpha = 0.3f), 8.dp.toPx(), listenerPos, style = Stroke(1.dp.toPx()))
    }
}

@Composable
private fun HardwareMatrixQrCanvas(
    seed: String,
    foreground: Color,
    background: Color,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .border(1.4.dp, foreground, RoundedCornerShape(8.dp))
            .padding(6.dp),
    ) {
        val modules = 21
        val cell = size.minDimension / modules

        fun drawFinder(startCol: Int, startRow: Int) {
            for (r in 0..6) {
                for (c in 0..6) {
                    val outer = r == 0 || r == 6 || c == 0 || c == 6
                    val core = r in 2..4 && c in 2..4
                    if (outer || core) {
                        drawRect(
                            color = foreground,
                            topLeft = Offset((startCol + c) * cell, (startRow + r) * cell),
                            size = Size(cell + 0.4f, cell + 0.4f),
                        )
                    }
                }
            }
        }

        drawFinder(0, 0)
        drawFinder(modules - 7, 0)
        drawFinder(0, modules - 7)

        var hash = 2166136261L
        seed.forEach { ch ->
            hash = (hash xor ch.code.toLong()) * 16777619L
        }

        for (r in 0 until modules) {
            for (c in 0 until modules) {
                val inTopLeft = r < 8 && c < 8
                val inTopRight = r < 8 && c >= modules - 8
                val inBottomLeft = r >= modules - 8 && c < 8
                if (inTopLeft || inTopRight || inBottomLeft) continue

                val bitMix = ((hash ushr ((r * 7 + c * 13) % 48)) xor (r.toLong() * 31L + c.toLong() * 17L))
                if ((bitMix and 1L) == 1L) {
                    val isCenterLogo = r in 9..11 && c in 9..11
                    drawRect(
                        color = if (isCenterLogo) accent else foreground,
                        topLeft = Offset(c * cell, r * cell),
                        size = Size(cell + 0.4f, cell + 0.4f),
                    )
                }
            }
        }
    }
}

private fun shortRoleTag(role: BounzeOpenAuxAndRicochetProtocol.SpeakerArrayRole): String {
    return when (role) {
        BounzeOpenAuxAndRicochetProtocol.SpeakerArrayRole.STEREO_FULL -> "L+R"
        BounzeOpenAuxAndRicochetProtocol.SpeakerArrayRole.LEFT_CH -> "L-CH"
        BounzeOpenAuxAndRicochetProtocol.SpeakerArrayRole.RIGHT_CH -> "R-CH"
        BounzeOpenAuxAndRicochetProtocol.SpeakerArrayRole.SUB_BASS -> "SUB"
        BounzeOpenAuxAndRicochetProtocol.SpeakerArrayRole.VOCAL_CENTER -> "VOX"
    }
}

private fun formatTrackDuration(durationMs: Long): String {
    val totalSec = (durationMs / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

private fun extractRoomCodeFromClipboard(text: String): String {
    val trimmed = text.trim()
    val auxIdx = trimmed.indexOf("#aux=", ignoreCase = true)
    if (auxIdx >= 0) {
        val after = trimmed.substring(auxIdx + 5).takeWhile { it != '&' && !it.isWhitespace() }
        val normalized = BounzeOpenAuxAndRicochetProtocol.normalizeRoomCode(after)
        if (normalized.isNotBlank()) return normalized
    }
    return BounzeOpenAuxAndRicochetProtocol.normalizeRoomCode(trimmed)
}
