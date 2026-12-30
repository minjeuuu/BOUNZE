package com.example.orng.ui.studio

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SendToMobile
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SpeakerGroup
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwipeUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.data.TrackEntity
import com.example.orng.online.YouTubeMusicService
import com.example.orng.online.YtMusicItem
import com.example.orng.party.BounzeCloudDropTicket
import com.example.orng.party.BounzeDiscoveredParty
import com.example.orng.party.BounzeDropState
import com.example.orng.party.BounzeFastThrowEngine
import com.example.orng.party.BounzeNearbyPeer
import com.example.orng.party.BounzePartyEngine
import com.example.orng.party.BounzePartyMember
import com.example.orng.party.BounzePartyNowPlaying
import com.example.orng.party.BounzePartyQueueItem
import com.example.orng.party.BounzePartyRole
import com.example.orng.party.BounzePartyState
import com.example.orng.social.BounzeSocialAndScrobbleEngine
import com.example.orng.social.JamSpeakerChannel
import com.example.orng.system.ImportedBounzePack
import com.example.orng.system.LocalTrackLrcSharer
import com.example.orng.ui.BounzeFullBleedDialog
import com.example.orng.ui.BounzeMascotCanvas
import com.example.orng.ui.BounzyMood
import com.example.orng.ui.RealQrCodeMatrix
import com.example.orng.widgets.WidgetSyncManager
import com.example.ui.theme.LocalOrngTokens
import com.example.ui.theme.OrngThemeTokens
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// =================================================================================================
// SHARED STUDIO VISUAL SYSTEM & HIGH-CONTRAST ACOUSTIC HARDWARE PRIMITIVES
// =================================================================================================

private val StudioAcidLime = Color(0xFFCCFF00)
private val StudioElectricCyan = Color(0xFF5CE1FF)
private val StudioHotMagenta = Color(0xFFFF4D9E)
private val StudioSolarAmber = Color(0xFFFFD84D)
private val StudioVioletPulse = Color(0xFFB388FF)
private val StudioMintGlow = Color(0xFF34F5B5)
private val StudioAlertCoral = Color(0xFFFF5268)
private val StudioObsidian = Color(0xFF0C0F1A)
private val StudioObsidianCard = Color(0xFF141929)
private val StudioObsidianRaised = Color(0xFF1D243A)
private val StudioInkDark = Color(0xFF0E111A)
private val StudioInkLight = Color(0xFFF8FAFC)
private val StudioMutedLight = Color(0xFFB8C4DC)

private data class StudioContrastPalette(
    val isDark: Boolean,
    val pageBg: Color,
    val cardBg: Color,
    val cardSubtleBg: Color,
    val stageBg: Color,
    val stageRaisedBg: Color,
    val ink: Color,
    val inkMuted: Color,
    val border: Color,
    val shadow: Color,
    val primaryActionBg: Color,
    val primaryActionInk: Color,
    val secondaryActionBg: Color,
    val secondaryActionInk: Color,
    val highlightLime: Color,
    val highlightCyan: Color,
    val highlightMagenta: Color,
    val highlightAmber: Color,
    val fieldBg: Color
)

@Composable
private fun rememberStudioContrastPalette(tokens: OrngThemeTokens): StudioContrastPalette {
    val isDark = tokens.palette.isDark
    return remember(tokens.palette) {
        StudioContrastPalette(
            isDark = isDark,
            pageBg = tokens.palette.bg,
            cardBg = tokens.palette.surface,
            cardSubtleBg = tokens.palette.surface2,
            stageBg = StudioObsidian,
            stageRaisedBg = StudioObsidianRaised,
            ink = tokens.palette.ink,
            inkMuted = tokens.palette.inkMuted,
            border = if (isDark) Color(0xFF323C59) else Color(0xFF111420),
            shadow = tokens.shadowColor,
            primaryActionBg = StudioAcidLime,
            primaryActionInk = StudioInkDark,
            secondaryActionBg = StudioElectricCyan,
            secondaryActionInk = StudioInkDark,
            highlightLime = StudioAcidLime,
            highlightCyan = StudioElectricCyan,
            highlightMagenta = StudioHotMagenta,
            highlightAmber = StudioSolarAmber,
            fieldBg = if (isDark) Color(0xFF171D2F) else Color(0xFFF7F9FC)
        )
    }
}

private fun resolveSafeMood(moodKey: String): BounzyMood =
    runCatching { BounzyMood.valueOf(moodKey) }.getOrDefault(BounzyMood.UPBEAT_PARTY_JUMP)

private fun parseStudioHexColor(hex: String, fallback: Color = StudioAcidLime): Color {
    return runCatching {
        val clean = hex.trim().removePrefix("#")
        when (clean.length) {
            6 -> Color(0xFF000000L or clean.toLong(16))
            8 -> Color(clean.toLong(16))
            else -> fallback
        }
    }.getOrDefault(fallback)
}

private fun formatStudioDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

private fun estimatePayloadSizeBytes(context: Context, track: TrackEntity?): Long {
    if (track == null) return 0L
    val uriStr = track.uriString.trim()
    val directLen = runCatching {
        when {
            uriStr.startsWith("/") -> File(uriStr).takeIf { it.exists() }?.length()
            uriStr.startsWith("file://") -> Uri.parse(uriStr).path?.let { File(it) }?.takeIf { it.exists() }?.length()
            uriStr.startsWith("content://") -> context.contentResolver.openAssetFileDescriptor(Uri.parse(uriStr), "r")?.use { it.length.takeIf { l -> l > 0L } }
            else -> null
        }
    }.getOrNull()
    if (directLen != null && directLen > 0L) return directLen
    val durationSec = (track.durationMs / 1000L).coerceAtLeast(30L)
    val kbps = track.bitrateKbps.takeIf { it > 0 } ?: when {
        track.codec.contains("flac", true) -> 980
        track.codec.contains("wav", true) -> 1411
        else -> 320
    }
    return (durationSec * kbps * 125L) + 180_000L
}

private fun formatByteSizeReadable(bytes: Long): String {
    if (bytes <= 0L) return "-- MB"
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return if (mb >= 1.0) String.format(Locale.US, "%.1f MB", mb)
    else String.format(Locale.US, "%d KB", (bytes / 1024L).coerceAtLeast(1L))
}

private fun copyTextToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun readClipboardText(context: Context): String {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    return cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
}

private fun formatTrackCodecBadge(track: TrackEntity): String {
    val codec = track.codec.ifBlank { "AUDIO" }.uppercase(Locale.US)
    val khz = if (track.sampleRateHz > 0) {
        val k = track.sampleRateHz / 1000f
        if (k % 1f == 0f) "${k.toInt()}kHz" else String.format(Locale.US, "%.1fkHz", k)
    } else "44.1kHz"
    return when {
        track.bitDepth > 16 || track.sampleRateHz > 48000 -> "$codec · ${track.bitDepth}-BIT / $khz"
        track.bitrateKbps > 0 -> "$codec · ${track.bitrateKbps}kbps"
        else -> "$codec · $khz"
    }
}

@Composable
private fun StudioHardwarePanel(
    containerColor: Color,
    borderColor: Color,
    shadowColor: Color,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    borderWidth: Dp = 2.dp,
    shadowOffset: Dp = 4.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .padding(end = shadowOffset, bottom = shadowOffset)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowOffset, y = shadowOffset)
                .clip(shape)
                .background(shadowColor)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(containerColor)
                .border(borderWidth, borderColor, shape),
            content = content
        )
    }
}

@Composable
private fun StudioTactileButton(
    text: String,
    icon: ImageVector?,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    shadowColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 50.dp,
    cornerRadius: Dp = 14.dp,
    hapticConstant: Int = HapticFeedbackConstants.CLOCK_TICK
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.965f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh, dampingRatio = 0.72f),
        label = "studio_btn_scale"
    )
    val shape = RoundedCornerShape(cornerRadius)
    val effectiveBg = if (enabled) containerColor else containerColor.copy(alpha = 0.42f)
    val effectiveInk = if (enabled) contentColor else contentColor.copy(alpha = 0.55f)

    Box(
        modifier = modifier
            .scale(scale)
            .padding(end = 3.dp, bottom = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = if (pressed) 1.dp else 3.dp, y = if (pressed) 1.dp else 3.dp)
                .clip(shape)
                .background(shadowColor)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(shape)
                .background(effectiveBg)
                .border(2.dp, borderColor, shape)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = null
                ) {
                    runCatching { view.performHapticFeedback(hapticConstant) }
                    onClick()
                }
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = effectiveInk,
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp
                ),
                color = effectiveInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun StudioStatusPill(
    text: String,
    bgColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    ledColor: Color? = null,
    borderColor: Color = StudioInkDark
) {
    val tokens = LocalOrngTokens.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bgColor)
            .border(1.5.dp, borderColor, RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (ledColor != null) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(ledColor)
            )
        }
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(13.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 10.sp,
                letterSpacing = 0.4.sp
            ),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
        )
    }
}

@Composable
private fun StudioArtworkDisc(
    artUri: String?,
    seedHex: String,
    accentHex: String,
    size: Dp,
    cornerRadius: Dp,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    val seedColor = remember(seedHex) { parseStudioHexColor(seedHex, Color(0xFF283052)) }
    val accentColor = remember(accentHex) { parseStudioHexColor(accentHex, StudioAcidLime) }
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(StudioObsidianCard)
            .border(2.dp, borderColor, shape),
        contentAlignment = Alignment.Center
    ) {
        if (!artUri.isNullOrBlank()) {
            AsyncImage(
                model = artUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(seedColor, StudioObsidian, accentColor.copy(alpha = 0.55f)),
                        start = Offset.Zero,
                        end = Offset(this.size.width, this.size.height)
                    )
                )
                val center = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
                val maxR = this.size.minDimension * 0.42f
                drawCircle(
                    color = Color(0xFF0A0D16),
                    radius = maxR,
                    center = center
                )
                for (i in 1..3) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.14f),
                        radius = maxR * (0.38f + i * 0.18f),
                        center = center,
                        style = Stroke(width = 1.4f)
                    )
                }
                drawCircle(
                    color = accentColor,
                    radius = maxR * 0.28f,
                    center = center
                )
                drawCircle(
                    color = StudioObsidian,
                    radius = maxR * 0.09f,
                    center = center
                )
            }
        }
    }
}

// =================================================================================================
// PART 1: OPEN AUX — LIVE SYNCHRONIZED LISTENING ROOM SCREEN
// =================================================================================================

private enum class OpenAuxSyncPreset(
    val title: String,
    val badge: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
) {
    MULTI_SPEAKER(
        title = "Multi-Speaker Array",
        badge = "SPATIAL ARRAY",
        subtitle = "Link nearby phones into a synchronized stereo or mono-sum speaker wall.",
        icon = Icons.Rounded.SpeakerGroup,
        accent = StudioElectricCyan
    ),
    COLLAB_QUEUE(
        title = "Collaborative Queue",
        badge = "OPEN DECK",
        subtitle = "Everyone drops local or streamed tracks into a live upvotable party queue.",
        icon = Icons.Rounded.QueueMusic,
        accent = StudioAcidLime
    ),
    SILENT_DISCO(
        title = "Silent Disco",
        badge = "HEADPHONE SYNC",
        subtitle = "Ultra-tight headphone lock with synced lyrics and live spatial reactions.",
        icon = Icons.Rounded.Headphones,
        accent = StudioHotMagenta
    )
}

private data class OpenAuxReactionPreset(
    val id: String,
    val label: String,
    val accentHex: String,
    val color: Color,
    val icon: ImageVector
)

private val OPEN_AUX_REACTION_PRESETS = listOf(
    OpenAuxReactionPreset("fire", "FIRE", "#FF4D9E", StudioHotMagenta, Icons.Rounded.Bolt),
    OpenAuxReactionPreset("love", "LOVE", "#FF5268", StudioAlertCoral, Icons.Rounded.Favorite),
    OpenAuxReactionPreset("bass", "BASS DROP", "#CCFF00", StudioAcidLime, Icons.Rounded.GraphicEq),
    OpenAuxReactionPreset("vibe", "PURE VIBE", "#5CE1FF", StudioElectricCyan, Icons.Rounded.AutoAwesome),
    OpenAuxReactionPreset("encore", "ENCORE", "#FFD84D", StudioSolarAmber, Icons.Rounded.Star)
)

private val OPEN_AUX_AVATAR_MOODS = listOf(
    "PARTY_JAM_HOST" to "HOST",
    "DJ_SCRATCH" to "DJ DECK",
    "PARTY_SYNC_DANCE" to "GROOVE",
    "PARTY_CROWD_WAVE" to "CROWD",
    "CROWN_CHAMPION" to "VIP",
    "SHADES_COOL" to "CHILL",
    "DRUMMER_BEAT" to "DRUMS",
    "SINGING_KARAOKE" to "VOCALS"
)

private data class SpatialReactionParticle(
    val id: String,
    val label: String,
    val senderName: String,
    val color: Color,
    val icon: ImageVector,
    val angleRad: Float,
    val spawnedMs: Long
)

private fun reactionIconForLabel(label: String): ImageVector {
    val upper = label.uppercase(Locale.US)
    return when {
        upper.contains("LOVE") || upper.contains("HEART") -> Icons.Rounded.Favorite
        upper.contains("FIRE") || upper.contains("BOLT") || upper.contains("HYPE") -> Icons.Rounded.Bolt
        upper.contains("BASS") || upper.contains("DROP") || upper.contains("BOUNZE") -> Icons.Rounded.GraphicEq
        upper.contains("ENCORE") || upper.contains("STAR") -> Icons.Rounded.Star
        upper.contains("SING") || upper.contains("VOCAL") -> Icons.Rounded.MusicNote
        else -> Icons.Rounded.AutoAwesome
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BounzeRedesignedOpenAuxScreen(
    tracks: List<TrackEntity>,
    currentTrack: TrackEntity?,
    currentPositionMs: Long,
    isPlaying: Boolean,
    currentLrcText: String,
    currentLrcOffsetMs: Long,
    defaultDisplayName: String,
    onImportedSharedTrack: (ImportedBounzePack) -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val palette = rememberStudioContrastPalette(tokens)
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val partyState by BounzePartyEngine.state.collectAsState()
    val activeSpeakerChannel by BounzeSocialAndScrobbleEngine.speakerChannel.collectAsState()

    var djNickname by remember(defaultDisplayName) {
        mutableStateOf(defaultDisplayName.ifBlank { "Bounzer" }.take(20))
    }
    var selectedMoodKey by remember { mutableStateOf("PARTY_JAM_HOST") }
    var selectedSyncMode by remember { mutableStateOf(OpenAuxSyncPreset.COLLAB_QUEUE) }
    var allowGuestControlDraft by remember { mutableStateOf(true) }
    var joinCodeInput by remember { mutableStateOf("") }
    var showQrModal by remember { mutableStateOf(false) }
    var showAddTrackModal by remember { mutableStateOf(false) }
    var isSavingHostTrack by remember { mutableStateOf(false) }

    // Local upvote boosts per queue item id for instant responsive queue voting
    var localVoteBoosts by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    val floatingParticles = remember { mutableStateListOf<SpatialReactionParticle>() }
    var lastSeenReactionId by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        BounzePartyEngine.startNearbyPartyDiscovery(context)
        onDispose {
            BounzePartyEngine.stopNearbyPartyDiscovery()
        }
    }

    // Spawn floating vector particles whenever new reactions arrive from the engine
    LaunchedEffect(partyState.reactions) {
        val newest = partyState.reactions.lastOrNull() ?: return@LaunchedEffect
        if (newest.id != lastSeenReactionId) {
            lastSeenReactionId = newest.id
            val angle = ((newest.id.hashCode() and 0xFF) / 255f) * (2f * PI.toFloat())
            floatingParticles.add(
                SpatialReactionParticle(
                    id = "${newest.id}_${System.currentTimeMillis()}",
                    label = newest.label,
                    senderName = newest.senderName,
                    color = parseStudioHexColor(newest.accentHex, StudioAcidLime),
                    icon = reactionIconForLabel(newest.label),
                    angleRad = angle,
                    spawnedMs = System.currentTimeMillis()
                )
            )
            while (floatingParticles.size > 14) {
                floatingParticles.removeAt(0)
            }
        }
    }

    fun launchHostRoom() {
        runCatching { view.performHapticFeedback(HapticFeedbackConstants.CONFIRM) }
        BounzePartyEngine.startPartyHost(
            context = context,
            hostName = djNickname,
            moodKey = selectedMoodKey,
            initialTrack = currentTrack,
            initialPosMs = currentPositionMs,
            initialPlaying = isPlaying,
            initialLrc = currentLrcText,
            initialOffsetMs = currentLrcOffsetMs
        )
        BounzePartyEngine.setAllowGuestControl(allowGuestControlDraft)
        if (selectedSyncMode == OpenAuxSyncPreset.MULTI_SPEAKER) {
            BounzeSocialAndScrobbleEngine.setSpeakerChannel(JamSpeakerChannel.STEREO)
        }
        onShowToast("Open Aux live (${selectedSyncMode.title})! Share your Room Code or QR.")
    }

    fun joinWithCode(raw: String, sourceLabel: String = "") {
        runCatching { view.performHapticFeedback(HapticFeedbackConstants.CONFIRM) }
        val ok = BounzePartyEngine.joinPartyGuest(
            rawInviteOrEndpoint = raw,
            guestName = djNickname,
            moodKey = selectedMoodKey
        )
        if (ok) {
            onShowToast(if (sourceLabel.isNotBlank()) "Syncing into $sourceLabel..." else "Joining Open Aux room...")
        } else {
            onShowToast("Enter a valid Room Code (e.g. BNZ-4821) or paste an invite link.")
        }
    }

    fun shareInviteIntent() {
        val code = partyState.roomCode
        val shareUrl = BounzeSocialAndScrobbleEngine.buildRichShareUrl(
            type = "openaux",
            title = partyState.nowPlaying.title.ifBlank { "Live Open Aux Room" },
            artist = partyState.nowPlaying.artist.ifBlank { partyState.myName },
            roomCode = code
        )
        val msg = "Join my BOUNZE! Open Aux room ($code) and listen in sync:\n$shareUrl"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "BOUNZE! Open Aux Room $code")
            putExtra(Intent.EXTRA_TEXT, msg)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Invite Friends to Open Aux"))
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(palette.pageBg)
    ) {
        val isTablet = maxWidth >= 720.dp
        val horizontalPad = if (isTablet) 24.dp else 14.dp

        if (partyState.role == BounzePartyRole.IDLE) {
            OpenAuxLobbyContent(
                palette = palette,
                isTablet = isTablet,
                horizontalPad = horizontalPad,
                partyState = partyState,
                currentTrack = currentTrack,
                djNickname = djNickname,
                onDjNicknameChange = { djNickname = it.take(20) },
                selectedMoodKey = selectedMoodKey,
                onSelectMood = { selectedMoodKey = it },
                selectedSyncMode = selectedSyncMode,
                onSelectSyncMode = { selectedSyncMode = it },
                allowGuestControl = allowGuestControlDraft,
                onAllowGuestControlChange = { allowGuestControlDraft = it },
                joinCodeInput = joinCodeInput,
                onJoinCodeInputChange = { joinCodeInput = it },
                onLaunchRoom = ::launchHostRoom,
                onJoinDiscovered = { nearby -> joinWithCode(nearby.roomCode, "${nearby.hostName}'s room") },
                onJoinManual = { joinWithCode(joinCodeInput) },
                onPasteCode = {
                    val clip = readClipboardText(context)
                    if (clip.isNotBlank()) {
                        joinCodeInput = clip
                        onShowToast("Pasted invite from clipboard")
                    } else {
                        onShowToast("Clipboard is empty")
                    }
                }
            )
        } else {
            OpenAuxActiveRoomContent(
                palette = palette,
                isTablet = isTablet,
                horizontalPad = horizontalPad,
                partyState = partyState,
                activeSpeakerChannel = activeSpeakerChannel,
                selectedSyncMode = selectedSyncMode,
                floatingParticles = floatingParticles,
                localVoteBoosts = localVoteBoosts,
                isSavingHostTrack = isSavingHostTrack,
                onOpenQrModal = { showQrModal = true },
                onShareInvite = ::shareInviteIntent,
                onCopyRoomCode = {
                    copyTextToClipboard(context, "Open Aux Room Code", partyState.roomCode)
                    onShowToast("Copied Room Code ${partyState.roomCode}")
                },
                onLeaveOrEnd = {
                    runCatching { view.performHapticFeedback(HapticFeedbackConstants.CONFIRM) }
                    BounzePartyEngine.leaveOrEndParty()
                    onShowToast(if (partyState.role == BounzePartyRole.HOST) "Open Aux room closed." else "Left Open Aux room.")
                },
                onToggleGuestControl = { enabled ->
                    BounzePartyEngine.setAllowGuestControl(enabled)
                    onShowToast(if (enabled) "Guests can control playback" else "Playback locked to Host")
                },
                onSendReaction = { preset ->
                    runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                    BounzePartyEngine.sendReaction(preset.label, preset.accentHex)
                    val angle = ((floatingParticles.size * 1.37f) % (2f * PI.toFloat()))
                    floatingParticles.add(
                        SpatialReactionParticle(
                            id = "local_${System.nanoTime()}",
                            label = preset.label,
                            senderName = partyState.myName,
                            color = preset.color,
                            icon = preset.icon,
                            angleRad = angle,
                            spawnedMs = System.currentTimeMillis()
                        )
                    )
                    while (floatingParticles.size > 14) floatingParticles.removeAt(0)
                },
                onSelectSpeakerChannel = { ch ->
                    runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                    BounzeSocialAndScrobbleEngine.setSpeakerChannel(ch)
                    onShowToast("Speaker Array set to ${ch.label}")
                },
                onUpvoteQueueItem = { item ->
                    runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                    val cur = localVoteBoosts[item.id] ?: 0
                    localVoteBoosts = localVoteBoosts + (item.id to (cur + 1))
                },
                onOpenAddTrackModal = { showAddTrackModal = true },
                onTransportAction = { action ->
                    runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                    BounzePartyEngine.sendGuestPlaybackControl(action)
                },
                onSaveHostTrack = {
                    if (!isSavingHostTrack) {
                        isSavingHostTrack = true
                        scope.launch {
                            val res = BounzePartyEngine.downloadHostTrackWithLrc(context)
                            isSavingHostTrack = false
                            res.onSuccess { pack ->
                                onImportedSharedTrack(pack)
                                onShowToast("Saved \"${pack.title}\" + synced LRC to Library!")
                            }.onFailure { err ->
                                onShowToast(err.localizedMessage ?: "Could not save host track")
                            }
                        }
                    }
                }
            )
        }
    }

    if (showQrModal && partyState.role != BounzePartyRole.IDLE) {
        OpenAuxQrInviteModal(
            palette = palette,
            partyState = partyState,
            onCopyCode = {
                copyTextToClipboard(context, "Open Aux Room Code", partyState.roomCode)
                onShowToast("Copied Room Code ${partyState.roomCode}")
            },
            onShareInvite = ::shareInviteIntent,
            onDismiss = { showQrModal = false }
        )
    }

    if (showAddTrackModal && partyState.role != BounzePartyRole.IDLE) {
        OpenAuxAddTrackModal(
            palette = palette,
            tracks = tracks,
            onAddTrack = { track ->
                runCatching { view.performHapticFeedback(HapticFeedbackConstants.CONFIRM) }
                BounzePartyEngine.addTrackToPartyQueue(track)
                onShowToast("Queued \"${track.title}\" for the room!")
            },
            onDismiss = { showAddTrackModal = false }
        )
    }
}

@Composable
private fun OpenAuxLobbyContent(
    palette: StudioContrastPalette,
    isTablet: Boolean,
    horizontalPad: Dp,
    partyState: BounzePartyState,
    currentTrack: TrackEntity?,
    djNickname: String,
    onDjNicknameChange: (String) -> Unit,
    selectedMoodKey: String,
    onSelectMood: (String) -> Unit,
    selectedSyncMode: OpenAuxSyncPreset,
    onSelectSyncMode: (OpenAuxSyncPreset) -> Unit,
    allowGuestControl: Boolean,
    onAllowGuestControlChange: (Boolean) -> Unit,
    joinCodeInput: String,
    onJoinCodeInputChange: (String) -> Unit,
    onLaunchRoom: () -> Unit,
    onJoinDiscovered: (BounzeDiscoveredParty) -> Unit,
    onJoinManual: () -> Unit,
    onPasteCode: () -> Unit
) {
    val scrollState = rememberScrollState()
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1180.dp)
                .verticalScroll(scrollState)
                .padding(horizontal = horizontalPad, vertical = 14.dp)
                .padding(bottom = 116.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OpenAuxLobbyHeroStage(
                palette = palette,
                isTablet = isTablet,
                selectedMoodKey = selectedMoodKey,
                selectedSyncMode = selectedSyncMode,
                nearbyRoomCount = partyState.discoveredParties.size,
                currentTrack = currentTrack
            )

            if (isTablet) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    OpenAuxHostConsoleCard(
                        palette = palette,
                        djNickname = djNickname,
                        onDjNicknameChange = onDjNicknameChange,
                        selectedMoodKey = selectedMoodKey,
                        onSelectMood = onSelectMood,
                        selectedSyncMode = selectedSyncMode,
                        onSelectSyncMode = onSelectSyncMode,
                        allowGuestControl = allowGuestControl,
                        onAllowGuestControlChange = onAllowGuestControlChange,
                        onLaunchRoom = onLaunchRoom,
                        modifier = Modifier.weight(1.08f)
                    )
                    OpenAuxJoinConsoleCard(
                        palette = palette,
                        discoveredParties = partyState.discoveredParties,
                        joinCodeInput = joinCodeInput,
                        onJoinCodeInputChange = onJoinCodeInputChange,
                        onJoinDiscovered = onJoinDiscovered,
                        onJoinManual = onJoinManual,
                        onPasteCode = onPasteCode,
                        modifier = Modifier.weight(0.92f)
                    )
                }
            } else {
                OpenAuxHostConsoleCard(
                    palette = palette,
                    djNickname = djNickname,
                    onDjNicknameChange = onDjNicknameChange,
                    selectedMoodKey = selectedMoodKey,
                    onSelectMood = onSelectMood,
                    selectedSyncMode = selectedSyncMode,
                    onSelectSyncMode = onSelectSyncMode,
                    allowGuestControl = allowGuestControl,
                    onAllowGuestControlChange = onAllowGuestControlChange,
                    onLaunchRoom = onLaunchRoom,
                    modifier = Modifier.fillMaxWidth()
                )
                OpenAuxJoinConsoleCard(
                    palette = palette,
                    discoveredParties = partyState.discoveredParties,
                    joinCodeInput = joinCodeInput,
                    onJoinCodeInputChange = onJoinCodeInputChange,
                    onJoinDiscovered = onJoinDiscovered,
                    onJoinManual = onJoinManual,
                    onPasteCode = onPasteCode,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun OpenAuxLobbyHeroStage(
    palette: StudioContrastPalette,
    isTablet: Boolean,
    selectedMoodKey: String,
    selectedSyncMode: OpenAuxSyncPreset,
    nearbyRoomCount: Int,
    currentTrack: TrackEntity?
) {
    val tokens = LocalOrngTokens.current
    var clockSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var firstNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (firstNs == 0L) firstNs = ns
                clockSec = ((ns - firstNs) / 1_000_000_000f)
            }
        }
    }

    StudioHardwarePanel(
        containerColor = palette.stageBg,
        borderColor = selectedSyncMode.accent,
        shadowColor = palette.shadow,
        cornerRadius = 24.dp,
        borderWidth = 2.4.dp,
        shadowOffset = 5.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        // Animated 60fps acoustic wave rings + harmonic studio backdrop
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        selectedSyncMode.accent.copy(alpha = 0.22f),
                        StudioObsidianCard.copy(alpha = 0.92f),
                        StudioObsidian
                    ),
                    center = Offset(size.width * 0.25f, size.height * 0.45f),
                    radius = size.maxDimension * 0.85f
                )
            )
            // Subtle architectural acoustic grid
            val step = 28.dp.toPx()
            var gx = step
            while (gx < size.width) {
                drawLine(
                    color = Color.White.copy(alpha = 0.04f),
                    start = Offset(gx, 0f),
                    end = Offset(gx, size.height),
                    strokeWidth = 1f
                )
                gx += step
            }
            var gy = step
            while (gy < size.height) {
                drawLine(
                    color = Color.White.copy(alpha = 0.04f),
                    start = Offset(0f, gy),
                    end = Offset(size.width, gy),
                    strokeWidth = 1f
                )
                gy += step
            }

            // Expanding acoustic wave rings radiating from the DJ crew stage
            val origin = Offset(
                x = if (isTablet) size.width * 0.16f else size.width * 0.5f,
                y = if (isTablet) size.height * 0.52f else size.height * 0.34f
            )
            val maxRadius = size.maxDimension * 0.65f
            for (ring in 0 until 5) {
                val p = ((clockSec * 0.34f) + ring * 0.2f) % 1f
                val alpha = ((1f - p) * 0.46f).coerceIn(0f, 0.46f)
                drawCircle(
                    color = selectedSyncMode.accent.copy(alpha = alpha),
                    radius = 28.dp.toPx() + maxRadius * p,
                    center = origin,
                    style = Stroke(width = (2.6f - p * 1.4f).coerceAtLeast(1f))
                )
            }

            // Bottom subtle equalizer crest wave
            val wavePath = Path()
            val baseY = size.height - 14.dp.toPx()
            val segments = 36
            for (i in 0..segments) {
                val frac = i.toFloat() / segments.toFloat()
                val x = frac * size.width
                val amp = sin(frac * PI.toFloat() * 4f + clockSec * 3.1f) * 6.dp.toPx() +
                    cos(frac * PI.toFloat() * 9f - clockSec * 2.2f) * 3.dp.toPx()
                val y = baseY + amp * sin(frac * PI.toFloat())
                if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
            }
            drawPath(
                path = wavePath,
                color = selectedSyncMode.accent.copy(alpha = 0.45f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top telemetry bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioStatusPill(
                    text = "OPEN AUX · LIVE SYNC",
                    bgColor = selectedSyncMode.accent,
                    contentColor = StudioInkDark,
                    ledColor = StudioInkDark,
                    borderColor = StudioInkDark
                )
                StudioStatusPill(
                    text = if (nearbyRoomCount > 0) "$nearbyRoomCount ROOM${if (nearbyRoomCount == 1) "" else "S"} NEARBY" else "GLOBAL + LAN READY",
                    bgColor = StudioObsidianRaised,
                    contentColor = if (nearbyRoomCount > 0) StudioAcidLime else StudioElectricCyan,
                    ledColor = if (nearbyRoomCount > 0) StudioAcidLime else StudioElectricCyan,
                    borderColor = Color(0xFF334155)
                )
            }

            // Hero crew stage + headline
            if (isTablet) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    OpenAuxCrewStageCluster(
                        leadMoodKey = selectedMoodKey,
                        accent = selectedSyncMode.accent,
                        beatPulse = (0.5f + 0.5f * sin(clockSec * 5.2f)).coerceIn(0f, 1f)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "SYNCHRONIZED LISTENING ROOM",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-0.5).sp
                            ),
                            color = StudioInkLight
                        )
                        Text(
                            text = "Turn any group of phones into a drift-locked listening room. Stream local Hi-Res files with synced .lrc lyrics over Wi-Fi, or lock in across 4G/5G with a Room Code.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = StudioMutedLight
                        )
                        if (currentTrack != null) {
                            OpenAuxDeckPreviewStrip(track = currentTrack, accent = selectedSyncMode.accent)
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OpenAuxCrewStageCluster(
                        leadMoodKey = selectedMoodKey,
                        accent = selectedSyncMode.accent,
                        beatPulse = (0.5f + 0.5f * sin(clockSec * 5.2f)).coerceIn(0f, 1f)
                    )
                    Text(
                        text = "OPEN AUX LIVE ROOM",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = StudioInkLight,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Spin together in real time with drift-locked playback, spatial listener crew, collaborative queue, and live synced lyrics.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioMutedLight,
                        textAlign = TextAlign.Center
                    )
                    if (currentTrack != null) {
                        OpenAuxDeckPreviewStrip(track = currentTrack, accent = selectedSyncMode.accent)
                    }
                }
            }
        }
    }
}

@Composable
private fun OpenAuxCrewStageCluster(
    leadMoodKey: String,
    accent: Color,
    beatPulse: Float
) {
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy((-8).dp)
    ) {
        BounzeMascotCanvas(
            mood = BounzyMood.PARTY_SYNC_DANCE,
            accentColor = StudioElectricCyan,
            secondaryColor = StudioHotMagenta,
            stableBodyColor = true,
            beatPulse = beatPulse * 0.7f,
            modifier = Modifier
                .size(56.dp)
                .offset(y = (-4).dp)
        )
        Box(
            modifier = Modifier
                .size(92.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f))
                .border(2.2.dp, accent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            BounzeMascotCanvas(
                mood = resolveSafeMood(leadMoodKey),
                accentColor = Color(0xFFFFFBF0),
                secondaryColor = StudioHotMagenta,
                stableBodyColor = true,
                beatPulse = beatPulse,
                modifier = Modifier.size(76.dp)
            )
        }
        BounzeMascotCanvas(
            mood = BounzyMood.PARTY_CROWD_WAVE,
            accentColor = StudioSolarAmber,
            secondaryColor = StudioAcidLime,
            stableBodyColor = true,
            beatPulse = beatPulse * 0.7f,
            modifier = Modifier
                .size(56.dp)
                .offset(y = (-4).dp)
        )
    }
}

@Composable
private fun OpenAuxDeckPreviewStrip(
    track: TrackEntity,
    accent: Color
) {
    val tokens = LocalOrngTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(StudioObsidianRaised.copy(alpha = 0.92f))
            .border(1.5.dp, Color(0xFF334155), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StudioArtworkDisc(
            artUri = track.artUri,
            seedHex = track.artSeedColorHex,
            accentHex = track.artAccentColorHex,
            size = 42.dp,
            cornerRadius = 10.dp,
            borderColor = accent
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "DECK LOADED FOR ROOM",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 9.sp
                ),
                color = accent
            )
            Text(
                text = track.title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                color = StudioInkLight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
            Text(
                text = "${track.artist} · ${formatTrackCodecBadge(track)}",
                style = MaterialTheme.typography.labelSmall,
                color = StudioMutedLight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
        }
        Icon(
            imageVector = Icons.Rounded.GraphicEq,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(20.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OpenAuxHostConsoleCard(
    palette: StudioContrastPalette,
    djNickname: String,
    onDjNicknameChange: (String) -> Unit,
    selectedMoodKey: String,
    onSelectMood: (String) -> Unit,
    selectedSyncMode: OpenAuxSyncPreset,
    onSelectSyncMode: (OpenAuxSyncPreset) -> Unit,
    allowGuestControl: Boolean,
    onAllowGuestControlChange: (Boolean) -> Unit,
    onLaunchRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current

    StudioHardwarePanel(
        containerColor = palette.cardBg,
        borderColor = palette.border,
        shadowColor = palette.shadow,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    StudioStatusPill(
                        text = "HOST CONSOLE",
                        bgColor = StudioHotMagenta,
                        contentColor = StudioInkDark,
                        leadingIcon = Icons.Rounded.Podcasts
                    )
                    Text(
                        text = "Host Open Aux Room",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = palette.ink
                    )
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(palette.cardSubtleBg)
                        .border(1.8.dp, palette.border, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    BounzeMascotCanvas(
                        mood = resolveSafeMood(selectedMoodKey),
                        accentColor = StudioAcidLime,
                        secondaryColor = StudioHotMagenta,
                        stableBodyColor = true,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            // DJ Nickname Input
            OutlinedTextField(
                value = djNickname,
                onValueChange = onDjNicknameChange,
                label = { Text("DJ Nickname") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = palette.inkMuted,
                        modifier = Modifier.size(19.dp)
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.ink,
                    unfocusedBorderColor = palette.border,
                    focusedTextColor = palette.ink,
                    unfocusedTextColor = palette.ink,
                    focusedLabelColor = palette.ink,
                    unfocusedLabelColor = palette.inkMuted,
                    focusedContainerColor = palette.fieldBg,
                    unfocusedContainerColor = palette.fieldBg
                )
            )

            // Bounzy Avatar Mood Strip
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "CREW AVATAR VIBE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp
                    ),
                    color = palette.inkMuted
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    OPEN_AUX_AVATAR_MOODS.forEach { (key, lbl) ->
                        val active = selectedMoodKey == key
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) StudioSolarAmber else palette.cardSubtleBg)
                                .border(1.6.dp, if (active) StudioInkDark else palette.border, RoundedCornerShape(10.dp))
                                .clickable {
                                    runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                                    onSelectMood(key)
                                }
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp
                                ),
                                color = if (active) StudioInkDark else palette.ink
                            )
                        }
                    }
                }
            }

            // Interactive Sync Mode Pills
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "ROOM SYNC MODE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp
                    ),
                    color = palette.inkMuted
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OpenAuxSyncPreset.values().forEach { mode ->
                        val selected = selectedSyncMode == mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) mode.accent else palette.cardSubtleBg)
                                .border(2.dp, if (selected) StudioInkDark else palette.border, RoundedCornerShape(14.dp))
                                .clickable {
                                    runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                                    onSelectSyncMode(mode)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) StudioInkDark else palette.cardBg)
                                    .border(1.4.dp, if (selected) StudioInkDark else palette.border, RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = mode.icon,
                                    contentDescription = null,
                                    tint = if (selected) mode.accent else palette.ink,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = mode.title,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = if (selected) StudioInkDark else palette.ink
                                )
                                Text(
                                    text = mode.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) StudioInkDark.copy(alpha = 0.78f) else palette.inkMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (selected) StudioInkDark else palette.inkMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Guest Playback Control Switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.cardSubtleBg)
                    .border(1.6.dp, palette.border, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (allowGuestControl) Icons.Rounded.Tune else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = palette.ink,
                        modifier = Modifier.size(19.dp)
                    )
                    Column {
                        Text(
                            text = "Guest Deck Control",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                            color = palette.ink
                        )
                        Text(
                            text = if (allowGuestControl) "Guests can play, pause, and skip tracks" else "Only you control room transport",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkMuted
                        )
                    }
                }
                Switch(
                    checked = allowGuestControl,
                    onCheckedChange = {
                        runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                        onAllowGuestControlChange(it)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = StudioInkDark,
                        checkedTrackColor = StudioAcidLime,
                        uncheckedThumbColor = palette.inkMuted,
                        uncheckedTrackColor = palette.cardBg
                    )
                )
            }

            // Primary Launch CTA
            StudioTactileButton(
                text = "LAUNCH LIVE ROOM",
                icon = Icons.Rounded.Groups,
                containerColor = palette.primaryActionBg,
                contentColor = palette.primaryActionInk,
                borderColor = StudioInkDark,
                shadowColor = palette.shadow,
                onClick = onLaunchRoom,
                height = 54.dp,
                hapticConstant = HapticFeedbackConstants.CONFIRM,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun OpenAuxJoinConsoleCard(
    palette: StudioContrastPalette,
    discoveredParties: List<BounzeDiscoveredParty>,
    joinCodeInput: String,
    onJoinCodeInputChange: (String) -> Unit,
    onJoinDiscovered: (BounzeDiscoveredParty) -> Unit,
    onJoinManual: () -> Unit,
    onPasteCode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    var sweepDeg by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = (ns - lastNs) / 1_000_000_000f
                    sweepDeg = (sweepDeg + dt * 115f) % 360f
                }
                lastNs = ns
            }
        }
    }

    StudioHardwarePanel(
        containerColor = palette.cardBg,
        borderColor = palette.border,
        shadowColor = palette.shadow,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    StudioStatusPill(
                        text = "JOIN NEARBY OR GLOBAL",
                        bgColor = StudioElectricCyan,
                        contentColor = StudioInkDark,
                        leadingIcon = Icons.Rounded.WifiTethering
                    )
                    Text(
                        text = "Tune Into a Room",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = palette.ink
                    )
                }
                // Live mini LAN sonar indicator
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(StudioObsidian)
                        .border(1.8.dp, StudioElectricCyan, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Offset(size.width * 0.5f, size.height * 0.5f)
                        val r = size.minDimension * 0.42f
                        drawCircle(StudioElectricCyan.copy(alpha = 0.25f), r, c, style = Stroke(1.3f))
                        drawCircle(StudioElectricCyan.copy(alpha = 0.25f), r * 0.55f, c, style = Stroke(1.1f))
                        rotate(sweepDeg, pivot = c) {
                            drawLine(
                                color = StudioAcidLime,
                                start = c,
                                end = Offset(c.x, c.y - r),
                                strokeWidth = 2.2f,
                                cap = StrokeCap.Round
                            )
                        }
                        drawCircle(StudioAcidLime, 3f, c)
                    }
                }
            }

            // Live LAN Radar Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(StudioObsidian)
                    .border(1.8.dp, if (discoveredParties.isNotEmpty()) StudioAcidLime else Color(0xFF2B3550), RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Radar,
                            contentDescription = null,
                            tint = if (discoveredParties.isNotEmpty()) StudioAcidLime else StudioElectricCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (discoveredParties.isNotEmpty()) {
                                "${discoveredParties.size} LIVE LAN ROOM${if (discoveredParties.size == 1) "" else "S"} FOUND"
                            } else {
                                "SCANNING LOCAL WI-FI RADAR..."
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp
                            ),
                            color = if (discoveredParties.isNotEmpty()) StudioAcidLime else StudioElectricCyan
                        )
                    }
                    Text(
                        text = "NSD + UDP",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp
                        ),
                        color = StudioMutedLight
                    )
                }

                if (discoveredParties.isEmpty()) {
                    Text(
                        text = "Rooms hosted on the same Wi-Fi or hotspot appear here automatically for 1-tap zero-latency join. On another network? Use any friend's Room Code below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioMutedLight
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        discoveredParties.forEach { nearby ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(StudioObsidianRaised)
                                    .border(1.6.dp, StudioAcidLime.copy(alpha = 0.72f), RoundedCornerShape(13.dp))
                                    .clickable { onJoinDiscovered(nearby) }
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                BounzeMascotCanvas(
                                    mood = resolveSafeMood(nearby.hostMoodKey),
                                    accentColor = StudioSolarAmber,
                                    secondaryColor = StudioHotMagenta,
                                    stableBodyColor = true,
                                    modifier = Modifier.size(38.dp)
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = nearby.hostName,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                            color = StudioInkLight,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            softWrap = false,
                                        )
                                        Text(
                                            text = nearby.roomCode,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 9.5.sp
                                            ),
                                            color = StudioAcidLime
                                        )
                                    }
                                    Text(
                                        text = "${nearby.trackTitle.ifBlank { "Live Room Ready" }} · ${nearby.memberCount} listening",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StudioMutedLight,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        softWrap = false,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(StudioAcidLime)
                                        .border(1.6.dp, StudioInkDark, RoundedCornerShape(9.dp))
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "JOIN",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = StudioInkDark,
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

            // Room Code / Invite Link Entry
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ROOM CODE OR INVITE LINK",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp
                        ),
                        color = palette.inkMuted
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.cardSubtleBg)
                            .border(1.4.dp, palette.border, RoundedCornerShape(8.dp))
                            .clickable(onClick = onPasteCode)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                tint = palette.ink,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "PASTE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.5.sp
                                ),
                                color = palette.ink
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = joinCodeInput,
                    onValueChange = onJoinCodeInputChange,
                    label = { Text("Enter Room Code or Paste Link") },
                    placeholder = { Text("BNZ-4821") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            tint = palette.inkMuted,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.ink,
                        unfocusedBorderColor = palette.border,
                        focusedTextColor = palette.ink,
                        unfocusedTextColor = palette.ink,
                        focusedLabelColor = palette.ink,
                        unfocusedLabelColor = palette.inkMuted,
                        focusedContainerColor = palette.fieldBg,
                        unfocusedContainerColor = palette.fieldBg
                    )
                )

                StudioTactileButton(
                    text = "JOIN LIVE ROOM",
                    icon = Icons.Rounded.Link,
                    containerColor = palette.secondaryActionBg,
                    contentColor = palette.secondaryActionInk,
                    borderColor = StudioInkDark,
                    shadowColor = palette.shadow,
                    onClick = onJoinManual,
                    height = 52.dp,
                    hapticConstant = HapticFeedbackConstants.CONFIRM,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun OpenAuxActiveRoomContent(
    palette: StudioContrastPalette,
    isTablet: Boolean,
    horizontalPad: Dp,
    partyState: BounzePartyState,
    activeSpeakerChannel: JamSpeakerChannel,
    selectedSyncMode: OpenAuxSyncPreset,
    floatingParticles: List<SpatialReactionParticle>,
    localVoteBoosts: Map<String, Int>,
    isSavingHostTrack: Boolean,
    onOpenQrModal: () -> Unit,
    onShareInvite: () -> Unit,
    onCopyRoomCode: () -> Unit,
    onLeaveOrEnd: () -> Unit,
    onToggleGuestControl: (Boolean) -> Unit,
    onSendReaction: (OpenAuxReactionPreset) -> Unit,
    onSelectSpeakerChannel: (JamSpeakerChannel) -> Unit,
    onUpvoteQueueItem: (BounzePartyQueueItem) -> Unit,
    onOpenAddTrackModal: () -> Unit,
    onTransportAction: (String) -> Unit,
    onSaveHostTrack: () -> Unit
) {
    val leftPane: @Composable (Modifier) -> Unit = { mod ->
        Column(
            modifier = mod,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OpenAuxLiveRoomHeroCard(
                palette = palette,
                partyState = partyState,
                selectedSyncMode = selectedSyncMode,
                isSavingHostTrack = isSavingHostTrack,
                onOpenQrModal = onOpenQrModal,
                onShareInvite = onShareInvite,
                onCopyRoomCode = onCopyRoomCode,
                onLeaveOrEnd = onLeaveOrEnd,
                onToggleGuestControl = onToggleGuestControl,
                onSaveHostTrack = onSaveHostTrack
            )
            OpenAuxSpatialListenerStage(
                palette = palette,
                partyState = partyState,
                floatingParticles = floatingParticles,
                onSendReaction = onSendReaction
            )
        }
    }

    val rightPane: @Composable (Modifier) -> Unit = { mod ->
        Column(
            modifier = mod,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OpenAuxSynchronizedTransportBar(
                palette = palette,
                partyState = partyState,
                onTransportAction = onTransportAction
            )
            OpenAuxSpeakerArrayCard(
                palette = palette,
                activeChannel = activeSpeakerChannel,
                onSelectChannel = onSelectSpeakerChannel
            )
            OpenAuxCollaborativeQueueCard(
                palette = palette,
                sharedQueue = partyState.sharedQueue,
                localVoteBoosts = localVoteBoosts,
                onUpvote = onUpvoteQueueItem,
                onOpenAddTrackModal = onOpenAddTrackModal
            )
        }
    }

    if (isTablet) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1220.dp)
                    .padding(horizontal = horizontalPad, vertical = 14.dp)
                    .padding(bottom = 104.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                leftPane(Modifier.weight(0.50f).verticalScroll(rememberScrollState()))
                rightPane(Modifier.weight(0.50f).verticalScroll(rememberScrollState()))
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = horizontalPad, vertical = 12.dp)
                .padding(bottom = 118.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            leftPane(Modifier.fillMaxWidth())
            rightPane(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun OpenAuxLiveRoomHeroCard(
    palette: StudioContrastPalette,
    partyState: BounzePartyState,
    selectedSyncMode: OpenAuxSyncPreset,
    isSavingHostTrack: Boolean,
    onOpenQrModal: () -> Unit,
    onShareInvite: () -> Unit,
    onCopyRoomCode: () -> Unit,
    onLeaveOrEnd: () -> Unit,
    onToggleGuestControl: (Boolean) -> Unit,
    onSaveHostTrack: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val np = partyState.nowPlaying
    val resolvedArtUri = remember(np.artUri, partyState.role, partyState.hostEndpoint, np.trackId) {
        val raw = np.artUri
        if (partyState.role == BounzePartyRole.GUEST &&
            partyState.hostEndpoint.isNotBlank() &&
            (raw.isBlank() || raw.startsWith("file://") || raw.startsWith("content://") || raw.startsWith("/"))
        ) {
            "http://${partyState.hostEndpoint}/cover?t=${np.trackId.hashCode()}"
        } else raw
    }

    var eqClock by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(np.isPlaying) {
        if (!np.isPlaying) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) eqClock += (ns - lastNs) / 1_000_000_000f
                lastNs = ns
            }
        }
    }

    StudioHardwarePanel(
        containerColor = StudioObsidian,
        borderColor = StudioAcidLime,
        shadowColor = palette.shadow,
        cornerRadius = 24.dp,
        borderWidth = 2.4.dp,
        shadowOffset = 5.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        // Ambient blurred cover backdrop + contrast scrim
        if (resolvedArtUri.isNotBlank()) {
            AsyncImage(
                model = resolvedArtUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .blur(28.dp)
                    .alpha(0.38f)
            )
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            StudioObsidian.copy(alpha = 0.72f),
                            StudioObsidianCard.copy(alpha = 0.88f),
                            StudioObsidian.copy(alpha = 0.96f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar: Role + Room Code + Drift Badge + Leave/End
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    StudioStatusPill(
                        text = if (partyState.role == BounzePartyRole.HOST) "HOST · ${partyState.roomCode}" else "GUEST · ${partyState.roomCode}",
                        bgColor = StudioAcidLime,
                        contentColor = StudioInkDark,
                        ledColor = StudioInkDark,
                        modifier = Modifier.clickable(onClick = onCopyRoomCode)
                    )
                    val driftText = if (partyState.role == BounzePartyRole.HOST) {
                        "±0ms LOCKED"
                    } else {
                        "±${abs(partyState.lastSyncDriftMs)}ms LOCKED"
                    }
                    StudioStatusPill(
                        text = driftText,
                        bgColor = StudioObsidianRaised,
                        contentColor = StudioMintGlow,
                        ledColor = if (partyState.isConnected) StudioMintGlow else StudioSolarAmber,
                        borderColor = StudioMintGlow.copy(alpha = 0.65f)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioAlertCoral)
                        .border(1.8.dp, StudioInkDark, RoundedCornerShape(10.dp))
                        .clickable(onClick = onLeaveOrEnd)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Logout,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (partyState.role == BounzePartyRole.HOST) "END" else "LEAVE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp
                            ),
                            color = Color.White
                        )
                    }
                }
            }

            // Room Code Share & QR Quick Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(StudioObsidianRaised.copy(alpha = 0.85f))
                    .border(1.5.dp, Color(0xFF334155), RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = partyState.statusMessage.ifBlank { "${selectedSyncMode.badge} ACTIVE" },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.5.sp
                        ),
                        color = StudioElectricCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                    Text(
                        text = "CODE ${partyState.roomCode} · ${partyState.members.size.coerceAtLeast(1)} IN ROOM",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = StudioInkLight
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(StudioSolarAmber)
                            .border(1.6.dp, StudioInkDark, RoundedCornerShape(9.dp))
                            .clickable(onClick = onOpenQrModal)
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = "QR Code", tint = StudioInkDark, modifier = Modifier.size(15.dp))
                            Text(
                                text = "QR",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = StudioInkDark
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(StudioHotMagenta)
                            .border(1.6.dp, StudioInkDark, RoundedCornerShape(9.dp))
                            .clickable(onClick = onShareInvite)
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share Invite", tint = StudioInkDark, modifier = Modifier.size(15.dp))
                            Text(
                                text = "INVITE",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = StudioInkDark
                            )
                        }
                    }
                }
            }

            // Now Playing Cover Art + Live Track Info
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                StudioArtworkDisc(
                    artUri = resolvedArtUri.takeIf { it.isNotBlank() },
                    seedHex = "#243054",
                    accentHex = "#CCFF00",
                    size = 84.dp,
                    cornerRadius = 16.dp,
                    borderColor = StudioAcidLime
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (np.isPlaying) "NOW SPINNING" else "STANDBY DECK",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.5.sp
                            ),
                            color = StudioAcidLime
                        )
                        if (np.hasLrc) {
                            StudioStatusPill(
                                text = "SYNCED LRC",
                                bgColor = StudioElectricCyan,
                                contentColor = StudioInkDark
                            )
                        }
                    }
                    Text(
                        text = np.title.ifBlank { "Start playing a track to sync the room" },
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = StudioInkLight,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = listOfNotNull(
                            np.artist.takeIf { it.isNotBlank() },
                            np.album.takeIf { it.isNotBlank() }
                        ).joinToString(" · ").ifBlank { "Waiting for Host deck..." },
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioMutedLight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )

                    // Mini animated acoustic equalizer bars
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .padding(top = 2.dp)
                    ) {
                        val bars = 22
                        val gap = 3.dp.toPx()
                        val barW = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(2f)
                        for (i in 0 until bars) {
                            val hFrac = if (np.isPlaying) {
                                (0.25f + 0.75f * abs(sin(eqClock * (3.2f + (i % 5) * 0.7f) + i * 0.65f))).coerceIn(0.18f, 1f)
                            } else {
                                0.16f + (i % 3) * 0.06f
                            }
                            val h = size.height * hFrac
                            drawRoundRect(
                                color = if (i % 3 == 0) StudioAcidLime else if (i % 3 == 1) StudioElectricCyan else StudioHotMagenta,
                                topLeft = Offset(i * (barW + gap), size.height - h),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                            )
                        }
                    }
                }
            }

            // Live Progress Bar + Synced Lyric Ticker
            if (np.durationMs > 0L) {
                val progress = (np.positionMs.toFloat() / np.durationMs.toFloat()).coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = StudioAcidLime,
                        trackColor = Color(0xFF28324A)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatStudioDuration(np.positionMs),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            ),
                            color = StudioMutedLight
                        )
                        val liveLyric = WidgetSyncManager.liveLyricCurrent
                        if (liveLyric.isNotBlank()) {
                            Text(
                                text = liveLyric,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = StudioSolarAmber,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 10.dp),
                                    softWrap = false,
                            )
                        }
                        Text(
                            text = formatStudioDuration(np.durationMs),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            ),
                            color = StudioMutedLight
                        )
                    }
                }
            }

            // Host permission switch inside live room
            if (partyState.role == BounzePartyRole.HOST) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(StudioObsidianRaised.copy(alpha = 0.8f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (partyState.allowGuestControl) Icons.Rounded.Tune else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = StudioAcidLime,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "ALLOW GUEST PLAYBACK CONTROL",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp
                            ),
                            color = StudioInkLight
                        )
                    }
                    Switch(
                        checked = partyState.allowGuestControl,
                        onCheckedChange = onToggleGuestControl,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = StudioInkDark,
                            checkedTrackColor = StudioAcidLime
                        )
                    )
                }
            }

            // Guest 1-Tap Save Host Track + Synced LRC over LAN
            if (partyState.role == BounzePartyRole.GUEST && np.isLocalStreamable) {
                StudioTactileButton(
                    text = if (isSavingHostTrack) "SAVING TRACK + SYNCED LRC..." else "SAVE HOST TRACK + SYNCED LRC",
                    icon = Icons.Rounded.Download,
                    containerColor = StudioSolarAmber,
                    contentColor = StudioInkDark,
                    borderColor = StudioInkDark,
                    shadowColor = StudioInkDark,
                    enabled = !isSavingHostTrack,
                    onClick = onSaveHostTrack,
                    height = 46.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OpenAuxSpatialListenerStage(
    palette: StudioContrastPalette,
    partyState: BounzePartyState,
    floatingParticles: List<SpatialReactionParticle>,
    onSendReaction: (OpenAuxReactionPreset) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val density = LocalDensity.current
    var orbitSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var firstNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (firstNs == 0L) firstNs = ns
                orbitSec = (ns - firstNs) / 1_000_000_000f
            }
        }
    }

    val crewMembers = remember(partyState.members, partyState.myName, partyState.myMoodKey, partyState.role) {
        partyState.members.ifEmpty {
            listOf(
                BounzePartyMember(
                    id = "self",
                    name = partyState.myName,
                    moodKey = partyState.myMoodKey,
                    isHost = partyState.role == BounzePartyRole.HOST
                )
            )
        }
    }

    StudioHardwarePanel(
        containerColor = palette.cardBg,
        borderColor = palette.border,
        shadowColor = palette.shadow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = null,
                        tint = palette.ink,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = "SPATIAL LISTENER RING",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = palette.ink
                    )
                }
                StudioStatusPill(
                    text = "${crewMembers.size} LIVE",
                    bgColor = StudioAcidLime,
                    contentColor = StudioInkDark,
                    ledColor = StudioInkDark
                )
            }

            // Circular Acoustic Orbital Stage
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(256.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(StudioObsidian)
                    .border(2.dp, Color(0xFF2B3550), RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                val stageW = constraints.maxWidth.toFloat()
                val stageH = constraints.maxHeight.toFloat()
                val cx = stageW * 0.5f
                val cy = stageH * 0.5f
                val orbitR = minOf(stageW, stageH) * 0.34f
                val isPlayingNow = partyState.nowPlaying.isPlaying

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width * 0.5f, size.height * 0.5f)
                    val maxR = size.minDimension * 0.45f

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                StudioAcidLime.copy(alpha = 0.16f),
                                StudioElectricCyan.copy(alpha = 0.06f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = maxR * 1.1f
                        ),
                        radius = maxR * 1.1f,
                        center = center
                    )

                    // Concentric orbital guides
                    drawCircle(
                        color = Color.White.copy(alpha = 0.12f),
                        radius = maxR * 0.42f,
                        center = center,
                        style = Stroke(width = 1.4f)
                    )
                    drawCircle(
                        color = StudioElectricCyan.copy(alpha = 0.30f),
                        radius = maxR * 0.76f,
                        center = center,
                        style = Stroke(
                            width = 1.8f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), orbitSec * 24f)
                        )
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.09f),
                        radius = maxR * 0.96f,
                        center = center,
                        style = Stroke(width = 1.2f)
                    )

                    // Live acoustic pulse rings when playing
                    for (rIdx in 0..2) {
                        val speed = if (isPlayingNow) 0.55f else 0.18f
                        val p = ((orbitSec * speed) + rIdx * 0.33f) % 1f
                        drawCircle(
                            color = StudioAcidLime.copy(alpha = (1f - p) * 0.35f),
                            radius = maxR * (0.22f + p * 0.78f),
                            center = center,
                            style = Stroke(width = 2.2f)
                        )
                    }

                    // Acoustic beam lines to each orbiting member
                    val count = crewMembers.size.coerceAtLeast(1)
                    val angularOffset = orbitSec * 0.22f
                    crewMembers.forEachIndexed { idx, member ->
                        val angle = (2.0 * PI * idx / count).toFloat() + angularOffset - (PI.toFloat() / 2f)
                        val mx = center.x + cos(angle) * (maxR * 0.76f)
                        val my = center.y + sin(angle) * (maxR * 0.76f)
                        drawLine(
                            color = if (member.isHost) StudioAcidLime.copy(alpha = 0.55f) else StudioElectricCyan.copy(alpha = 0.35f),
                            start = center,
                            end = Offset(mx, my),
                            strokeWidth = if (member.isHost) 2.2f else 1.5f,
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Center acoustic core hub
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(StudioObsidianRaised)
                        .border(2.2.dp, StudioAcidLime, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlayingNow) Icons.Rounded.GraphicEq else Icons.Rounded.Podcasts,
                        contentDescription = null,
                        tint = StudioAcidLime,
                        modifier = Modifier.size(26.dp)
                    )
                }

                // Orbiting Listener Crew Nodes
                val count = crewMembers.size.coerceAtLeast(1)
                val angularOffset = orbitSec * 0.22f
                val nodeHalfPx = with(density) { 30.dp.toPx() }
                crewMembers.take(8).forEachIndexed { idx, member ->
                    val angle = (2.0 * PI * idx / count).toFloat() + angularOffset - (PI.toFloat() / 2f)
                    val mx = cx + cos(angle) * orbitR - nodeHalfPx
                    val my = cy + sin(angle) * orbitR - nodeHalfPx
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset { IntOffset(mx.roundToInt(), my.roundToInt()) }
                            .width(60.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (member.isHost) StudioAcidLime else StudioObsidianRaised)
                                .border(2.dp, if (member.isHost) StudioInkDark else StudioElectricCyan, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            BounzeMascotCanvas(
                                mood = resolveSafeMood(member.moodKey),
                                accentColor = if (member.isHost) StudioInkDark else Color(0xFFFFFBF0),
                                secondaryColor = StudioHotMagenta,
                                stableBodyColor = true,
                                beatPulse = if (isPlayingNow) (0.5f + 0.5f * sin(orbitSec * 6f + idx)) else 0f,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .offset(y = (-4).dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (member.isHost) StudioAcidLime else Color(0xFF1E263D))
                                .border(1.dp, if (member.isHost) StudioInkDark else Color(0xFF475569), RoundedCornerShape(6.dp))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = member.name.take(8),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 8.5.sp
                                ),
                                color = if (member.isHost) StudioInkDark else StudioInkLight,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                        }
                    }
                }

                // Floating Material Vector Reaction Particles (zero raw ASCII boxes)
                val nowMs = System.currentTimeMillis()
                floatingParticles.forEach { particle ->
                    val ageSec = ((nowMs - particle.spawnedMs) / 1000f).coerceAtLeast(0f)
                    if (ageSec < 3.4f) {
                        val lifeFrac = (ageSec / 3.4f).coerceIn(0f, 1f)
                        val px = cx + cos(particle.angleRad) * (orbitR * (0.45f + lifeFrac * 0.65f))
                        val py = cy + sin(particle.angleRad) * (orbitR * 0.35f) - lifeFrac * with(density) { 84.dp.toPx() }
                        val fadeAlpha = (1f - lifeFrac).coerceIn(0f, 1f)
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .offset { IntOffset((px - 36f).roundToInt(), (py - 16f).roundToInt()) }
                                .alpha(fadeAlpha)
                                .clip(RoundedCornerShape(999.dp))
                                .background(particle.color)
                                .border(1.5.dp, StudioInkDark, RoundedCornerShape(999.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = particle.icon,
                                contentDescription = null,
                                tint = StudioInkDark,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = particle.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.sp
                                ),
                                color = StudioInkDark
                            )
                        }
                    }
                }
            }

            // 1-Tap Vector Reaction Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OPEN_AUX_REACTION_PRESETS.forEach { preset ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(preset.color)
                            .border(1.8.dp, StudioInkDark, RoundedCornerShape(12.dp))
                            .clickable { onSendReaction(preset) }
                            .padding(horizontal = 11.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = preset.icon,
                            contentDescription = preset.label,
                            tint = StudioInkDark,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp
                            ),
                            color = StudioInkDark
                        )
                    }
                }
            }

            // Live Reaction Feed Pills
            if (partyState.reactions.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    partyState.reactions.takeLast(5).forEach { reaction ->
                        val accent = parseStudioHexColor(reaction.accentHex, StudioAcidLime)
                        StudioStatusPill(
                            text = "${reaction.senderName.uppercase(Locale.US)}: ${reaction.label}",
                            bgColor = StudioObsidian,
                            contentColor = accent,
                            leadingIcon = reactionIconForLabel(reaction.label),
                            borderColor = accent.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OpenAuxSynchronizedTransportBar(
    palette: StudioContrastPalette,
    partyState: BounzePartyState,
    onTransportAction: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val canControl = partyState.role == BounzePartyRole.HOST || partyState.allowGuestControl
    val isPlaying = partyState.nowPlaying.isPlaying

    StudioHardwarePanel(
        containerColor = palette.cardBg,
        borderColor = palette.border,
        shadowColor = palette.shadow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Equalizer,
                        contentDescription = null,
                        tint = palette.ink,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "SYNCHRONIZED TRANSPORT",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = palette.ink
                    )
                }
                StudioStatusPill(
                    text = if (canControl) "DECK UNLOCKED" else "HOST LOCKED",
                    bgColor = if (canControl) StudioAcidLime else palette.cardSubtleBg,
                    contentColor = if (canControl) StudioInkDark else palette.inkMuted,
                    leadingIcon = if (canControl) Icons.Rounded.Tune else Icons.Rounded.Lock
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // PREV
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(if (canControl) palette.cardSubtleBg else palette.cardSubtleBg.copy(alpha = 0.45f))
                        .border(2.dp, palette.border, CircleShape)
                        .clickable(enabled = canControl) { onTransportAction("PREV") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous Track",
                        tint = if (canControl) palette.ink else palette.inkMuted,
                        modifier = Modifier.size(26.dp)
                    )
                }

                // PLAY / PAUSE
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(CircleShape)
                        .background(if (canControl) StudioAcidLime else StudioAcidLime.copy(alpha = 0.4f))
                        .border(2.4.dp, StudioInkDark, CircleShape)
                        .clickable(enabled = canControl) {
                            onTransportAction(if (isPlaying) "PAUSE" else "PLAY")
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause Room" else "Play Room",
                        tint = StudioInkDark,
                        modifier = Modifier.size(34.dp)
                    )
                }

                // NEXT
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(if (canControl) StudioSolarAmber else StudioSolarAmber.copy(alpha = 0.45f))
                        .border(2.dp, StudioInkDark, CircleShape)
                        .clickable(enabled = canControl) { onTransportAction("NEXT") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next Track",
                        tint = StudioInkDark,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            if (!canControl) {
                Text(
                    text = "The Host has locked playback controls. You can still send live reactions and add tracks to the collaborative queue!",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.inkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OpenAuxSpeakerArrayCard(
    palette: StudioContrastPalette,
    activeChannel: JamSpeakerChannel,
    onSelectChannel: (JamSpeakerChannel) -> Unit
) {
    val tokens = LocalOrngTokens.current

    StudioHardwarePanel(
        containerColor = palette.cardBg,
        borderColor = palette.border,
        shadowColor = palette.shadow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SpeakerGroup,
                        contentDescription = null,
                        tint = palette.ink,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "MULTI-SPEAKER ARRAY CHANNEL",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = palette.ink
                    )
                }
                StudioStatusPill(
                    text = activeChannel.id.uppercase(Locale.US),
                    bgColor = StudioElectricCyan,
                    contentColor = StudioInkDark
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                listOf(
                    JamSpeakerChannel.STEREO to "STEREO",
                    JamSpeakerChannel.LEFT_ONLY to "LEFT (L)",
                    JamSpeakerChannel.RIGHT_ONLY to "RIGHT (R)",
                    JamSpeakerChannel.MONO_SUM to "MONO"
                ).forEach { (channel, shortLbl) ->
                    val selected = activeChannel == channel
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (selected) StudioElectricCyan else palette.cardSubtleBg)
                            .border(1.8.dp, if (selected) StudioInkDark else palette.border, RoundedCornerShape(11.dp))
                            .clickable { onSelectChannel(channel) }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = shortLbl,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.5.sp
                            ),
                            color = if (selected) StudioInkDark else palette.ink,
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

@Composable
private fun OpenAuxCollaborativeQueueCard(
    palette: StudioContrastPalette,
    sharedQueue: List<BounzePartyQueueItem>,
    localVoteBoosts: Map<String, Int>,
    onUpvote: (BounzePartyQueueItem) -> Unit,
    onOpenAddTrackModal: () -> Unit
) {
    val tokens = LocalOrngTokens.current

    StudioHardwarePanel(
        containerColor = palette.cardBg,
        borderColor = palette.border,
        shadowColor = palette.shadow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QueueMusic,
                        contentDescription = null,
                        tint = palette.ink,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = "COLLABORATIVE QUEUE (${sharedQueue.size})",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = palette.ink
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioAcidLime)
                        .border(1.8.dp, StudioInkDark, RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenAddTrackModal)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlaylistAdd,
                            contentDescription = null,
                            tint = StudioInkDark,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "+ ADD TRACK",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp
                            ),
                            color = StudioInkDark
                        )
                    }
                }
            }

            if (sharedQueue.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.cardSubtleBg)
                        .border(1.5.dp, palette.border, RoundedCornerShape(14.dp))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = palette.inkMuted,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "Queue is wide open",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = palette.ink
                    )
                    Text(
                        text = "Tap + ADD TRACK to drop songs from your local Hi-Res library or online stream into the shared listening session.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkMuted,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    sharedQueue.forEachIndexed { idx, item ->
                        val totalVotes = item.votes + (localVoteBoosts[item.id] ?: 0)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.cardSubtleBg)
                                .border(1.6.dp, palette.border, RoundedCornerShape(14.dp))
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = String.format(Locale.US, "%02d", idx + 1),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = palette.inkMuted
                            )
                            StudioArtworkDisc(
                                artUri = item.artUri.takeIf { it.isNotBlank() },
                                seedHex = "#2A3252",
                                accentHex = "#5CE1FF",
                                size = 40.dp,
                                cornerRadius = 9.dp,
                                borderColor = palette.border
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                    color = palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false,
                                )
                                Text(
                                    text = "${item.artist} · Added by ${item.addedBy}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false,
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if ((localVoteBoosts[item.id] ?: 0) > 0) StudioHotMagenta else palette.cardBg)
                                    .border(1.5.dp, if ((localVoteBoosts[item.id] ?: 0) > 0) StudioInkDark else palette.border, RoundedCornerShape(10.dp))
                                    .clickable { onUpvote(item) }
                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowUpward,
                                    contentDescription = "Vote Up",
                                    tint = if ((localVoteBoosts[item.id] ?: 0) > 0) StudioInkDark else palette.ink,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "$totalVotes",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = if ((localVoteBoosts[item.id] ?: 0) > 0) StudioInkDark else palette.ink
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OpenAuxQrInviteModal(
    palette: StudioContrastPalette,
    partyState: BounzePartyState,
    onCopyCode: () -> Unit,
    onShareInvite: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val qrPayload = partyState.inviteDeepLink.ifBlank {
        BounzeSocialAndScrobbleEngine.buildRichShareUrl(
            type = "openaux",
            title = partyState.nowPlaying.title.ifBlank { "Live Open Aux Room" },
            artist = partyState.nowPlaying.artist,
            roomCode = partyState.roomCode
        )
    }

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = false) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(StudioObsidian.copy(alpha = 0.96f))
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            StudioHardwarePanel(
                containerColor = StudioObsidianCard,
                borderColor = StudioAcidLime,
                shadowColor = Color.Black,
                cornerRadius = 26.dp,
                borderWidth = 2.6.dp,
                modifier = Modifier.widthIn(max = 440.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioStatusPill(
                            text = "SCAN TO JOIN OPEN AUX",
                            bgColor = StudioAcidLime,
                            contentColor = StudioInkDark,
                            leadingIcon = Icons.Rounded.QrCode2
                        )
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(StudioObsidianRaised)
                                .border(1.6.dp, Color(0xFF475569), CircleShape)
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = StudioInkLight, modifier = Modifier.size(18.dp))
                        }
                    }

                    // Crisp ISO QR Code Matrix rendered on Canvas
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White)
                            .border(3.dp, StudioAcidLime, RoundedCornerShape(20.dp))
                            .padding(12.dp)
                    ) {
                        RealQrCodeMatrix(
                            payload = qrPayload,
                            modifier = Modifier.size(216.dp),
                            darkColor = StudioInkDark,
                            lightColor = Color.White,
                            borderWidth = 0.dp,
                            borderColor = Color.Transparent,
                            cornerRadius = 8.dp
                        )
                    }

                    Text(
                        text = partyState.roomCode,
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 4.sp
                        ),
                        color = StudioAcidLime
                    )
                    Text(
                        text = "Scan this QR code or type the Room Code on any phone (same Wi-Fi or global 4G/5G) to sync directly into this room.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioMutedLight,
                        textAlign = TextAlign.Center
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StudioTactileButton(
                            text = "COPY CODE",
                            icon = Icons.Rounded.ContentCopy,
                            containerColor = StudioElectricCyan,
                            contentColor = StudioInkDark,
                            borderColor = StudioInkDark,
                            shadowColor = Color.Black,
                            onClick = onCopyCode,
                            height = 46.dp,
                            modifier = Modifier.weight(1f)
                        )
                        StudioTactileButton(
                            text = "SHARE LINK",
                            icon = Icons.Rounded.Share,
                            containerColor = StudioAcidLime,
                            contentColor = StudioInkDark,
                            borderColor = StudioInkDark,
                            shadowColor = Color.Black,
                            onClick = onShareInvite,
                            height = 46.dp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OpenAuxAddTrackModal(
    palette: StudioContrastPalette,
    tracks: List<TrackEntity>,
    onAddTrack: (TrackEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val scope = rememberCoroutineScope()
    var sourceTab by remember { mutableIntStateOf(0) } // 0 = Local Library, 1 = Online Stream
    var query by remember { mutableStateOf("") }
    var onlineResults by remember { mutableStateOf<List<YtMusicItem>>(emptyList()) }
    var isSearchingOnline by remember { mutableStateOf(false) }

    val filteredLocal = remember(tracks, query) {
        val q = query.trim().lowercase(Locale.US)
        if (q.isBlank()) tracks.take(40)
        else tracks.filter {
            it.title.lowercase(Locale.US).contains(q) ||
                it.artist.lowercase(Locale.US).contains(q) ||
                it.album.lowercase(Locale.US).contains(q)
        }.take(40)
    }

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = !palette.isDark) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.pageBg)
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "COLLABORATIVE QUEUE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp
                            ),
                            color = palette.inkMuted
                        )
                        Text(
                            text = "Add Track to Room",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = palette.ink
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(StudioObsidian)
                            .border(2.dp, palette.border, CircleShape)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = StudioAcidLime, modifier = Modifier.size(20.dp))
                    }
                }

                // Source Switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        0 to "LOCAL LIBRARY (${tracks.size})",
                        1 to "ONLINE STREAM"
                    ).forEach { (idx, lbl) ->
                        val active = sourceTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) (if (idx == 0) StudioAcidLime else StudioElectricCyan) else palette.cardBg)
                                .border(2.dp, if (active) StudioInkDark else palette.border, RoundedCornerShape(12.dp))
                                .clickable { sourceTab = idx }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = if (active) StudioInkDark else palette.ink
                            )
                        }
                    }
                }

                // Search Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text(if (sourceTab == 0) "Search local library..." else "Search online tracks...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.inkMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.ink,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.ink,
                            unfocusedTextColor = palette.ink,
                            focusedContainerColor = palette.fieldBg,
                            unfocusedContainerColor = palette.fieldBg
                        )
                    )
                    if (sourceTab == 1) {
                        StudioTactileButton(
                            text = if (isSearchingOnline) "..." else "SEARCH",
                            icon = Icons.Rounded.Search,
                            containerColor = StudioElectricCyan,
                            contentColor = StudioInkDark,
                            borderColor = StudioInkDark,
                            shadowColor = palette.shadow,
                            enabled = !isSearchingOnline && query.trim().length >= 2,
                            onClick = {
                                val q = query.trim()
                                isSearchingOnline = true
                                scope.launch {
                                    onlineResults = runCatching {
                                        YouTubeMusicService.searchMusic(q, videosOnly = false)
                                    }.getOrDefault(emptyList()).take(18)
                                    isSearchingOnline = false
                                }
                            },
                            height = 52.dp,
                            modifier = Modifier.width(114.dp)
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    if (sourceTab == 0) {
                        items(filteredLocal, key = { it.id }) { track ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.cardBg)
                                    .border(1.6.dp, palette.border, RoundedCornerShape(14.dp))
                                    .clickable { onAddTrack(track) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StudioArtworkDisc(
                                    artUri = track.artUri,
                                    seedHex = track.artSeedColorHex,
                                    accentHex = track.artAccentColorHex,
                                    size = 44.dp,
                                    cornerRadius = 10.dp,
                                    borderColor = palette.border
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                        color = palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        softWrap = false,
                                    )
                                    Text(
                                        text = "${track.artist} · ${formatStudioDuration(track.durationMs)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.inkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        softWrap = false,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(StudioAcidLime)
                                        .border(1.6.dp, StudioInkDark, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Add", tint = StudioInkDark, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    } else {
                        if (onlineResults.isEmpty() && !isSearchingOnline) {
                            item {
                                Text(
                                    text = "Type a song title or artist and tap SEARCH to queue streamed tracks directly into this Open Aux room.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted,
                                    modifier = Modifier.padding(vertical = 18.dp)
                                )
                            }
                        }
                        items(onlineResults, key = { it.videoId }) { yt ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.cardBg)
                                    .border(1.6.dp, palette.border, RoundedCornerShape(14.dp))
                                    .clickable {
                                        val virtualTrack = TrackEntity(
                                            id = "yt_${yt.videoId}",
                                            title = yt.title,
                                            artist = yt.artist,
                                            album = yt.album.ifBlank { yt.artist },
                                            durationMs = (yt.durationSec.coerceAtLeast(30L) * 1000L),
                                            uriString = "https://music.youtube.com/watch?v=${yt.videoId}",
                                            artUri = yt.thumbnailUrl,
                                            codec = "STREAM"
                                        )
                                        onAddTrack(virtualTrack)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StudioArtworkDisc(
                                    artUri = yt.thumbnailUrl,
                                    seedHex = "#1E293B",
                                    accentHex = "#5CE1FF",
                                    size = 44.dp,
                                    cornerRadius = 10.dp,
                                    borderColor = palette.border
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = yt.title,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                        color = palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        softWrap = false,
                                    )
                                    Text(
                                        text = "${yt.artist} · ONLINE STREAM",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.inkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        softWrap = false,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(StudioElectricCyan)
                                        .border(1.6.dp, StudioInkDark, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Queue Stream", tint = StudioInkDark, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
