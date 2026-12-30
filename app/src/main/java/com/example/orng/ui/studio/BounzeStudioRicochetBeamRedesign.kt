package com.example.orng.ui.studio

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwipeUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.orng.data.TrackEntity
import com.example.orng.party.BounzeCloudDropTicket
import com.example.orng.party.BounzeDropState
import com.example.orng.party.BounzeFastThrowEngine
import com.example.orng.party.BounzeNearbyPeer
import com.example.orng.party.BounzePartyEngine
import com.example.orng.system.ImportedBounzePack
import com.example.orng.system.LocalTrackLrcSharer
import com.example.orng.ui.BounzeMascotCanvas
import com.example.orng.ui.BounzyMood
import com.example.orng.ui.GenerativeAlbumCover
import com.example.orng.ui.RealBarcodeEncoder
import com.example.ui.theme.LocalOrngTokens
import com.example.ui.theme.OrngThemeTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// =================================================================================================
// SECTION 1: RICOCHET ACOUSTIC STUDIO PALETTE, MODELS & CRYPTOGRAPHIC PAYLOAD INSPECTOR
// =================================================================================================

private val RicochetPhosphorLime = Color(0xFFC8FF1A)
private val RicochetSonarCyan = Color(0xFF38E4FF)
private val RicochetPlasmaPink = Color(0xFFFF4797)
private val RicochetVuAmber = Color(0xFFFFC13B)
private val RicochetEmerald = Color(0xFF22E59B)
private val RicochetAlertRed = Color(0xFFFF5268)
private val RicochetViolet = Color(0xFFB388FF)

private val RicochetRadarAbyss = Color(0xFF060A13)
private val RicochetRadarWell = Color(0xFF0B1222)
private val RicochetRadarPanel = Color(0xFF111A2E)
private val RicochetRadarRaised = Color(0xFF1A2540)
private val RicochetRadarBezel = Color(0xFF28375A)
private val RicochetInkObsidian = Color(0xFF0B0F1A)
private val RicochetInkSnow = Color(0xFFF6F9FF)
private val RicochetInkSlate = Color(0xFF9FB0CE)

private data class RicochetStudioPalette(
    val isDark: Boolean,
    val pageBg: Color,
    val panelBg: Color,
    val panelRaisedBg: Color,
    val stageBg: Color,
    val stageWellBg: Color,
    val ink: Color,
    val inkMuted: Color,
    val border: Color,
    val subtleBorder: Color,
    val shadow: Color,
    val sendAccent: Color,
    val sendOnAccent: Color,
    val receiveAccent: Color,
    val receiveOnAccent: Color,
    val pinkAccent: Color,
    val amberAccent: Color,
    val emeraldAccent: Color,
    val fieldBg: Color,
    val fieldText: Color,
    val fieldHint: Color
)

@Composable
private fun rememberRicochetPalette(tokens: OrngThemeTokens): RicochetStudioPalette {
    val isDark = tokens.palette.isDark
    return remember(tokens.palette) {
        RicochetStudioPalette(
            isDark = isDark,
            pageBg = tokens.palette.bg,
            panelBg = if (isDark) Color(0xFF111726) else tokens.palette.surface,
            panelRaisedBg = if (isDark) Color(0xFF192238) else tokens.palette.surface2,
            stageBg = RicochetRadarAbyss,
            stageWellBg = RicochetRadarWell,
            ink = if (isDark) RicochetInkSnow else Color(0xFF0E1320),
            inkMuted = if (isDark) RicochetInkSlate else Color(0xFF475569),
            border = if (isDark) Color(0xFF2F3F63) else Color(0xFF111521),
            subtleBorder = if (isDark) Color(0xFF222E4A) else Color(0xFFCBD5E1),
            shadow = if (isDark) Color(0xFF020409) else Color(0xFF0E1320),
            sendAccent = RicochetPhosphorLime,
            sendOnAccent = RicochetInkObsidian,
            receiveAccent = RicochetSonarCyan,
            receiveOnAccent = RicochetInkObsidian,
            pinkAccent = RicochetPlasmaPink,
            amberAccent = RicochetVuAmber,
            emeraldAccent = RicochetEmerald,
            fieldBg = if (isDark) Color(0xFF0B1120) else Color(0xFFF8FAFC),
            fieldText = if (isDark) RicochetInkSnow else Color(0xFF0F172A),
            fieldHint = if (isDark) Color(0xFF7B8CA8) else Color(0xFF64748B)
        )
    }
}

private enum class RicochetMode(val label: String, val tag: String) {
    SEND_BEAM("SEND BEAM", "TX"),
    RECEIVE_RADAR("RECEIVE RADAR", "RX")
}

private enum class RicochetBeamScope(val label: String, val shortLabel: String) {
    SINGLE_TRACK("SINGLE TRACK", "SINGLE"),
    FULL_ALBUM("FULL ALBUM", "ALBUM"),
    MULTI_CRATE("MULTI-TRACK CRATE", "CRATE")
}

private enum class RicochetCodecFilter(val label: String) {
    ALL("ALL"),
    LOSSLESS("LOSSLESS"),
    HI_RES("HI-RES"),
    HAS_ART("HD ART")
}

private data class RicochetAlbumGroup(
    val albumTitle: String,
    val artistLabel: String,
    val tracks: List<TrackEntity>,
    val leadTrack: TrackEntity,
    val totalDurationMs: Long,
    val hasLossless: Boolean,
    val hasHiRes: Boolean
)

private data class RicochetBundleManifest(
    val trackCount: Int,
    val primaryCodec: String,
    val bitDepth: Int,
    val sampleRateHz: Int,
    val bitrateKbps: Int,
    val channels: Int,
    val isLossless: Boolean,
    val isHiRes: Boolean,
    val audioBytes: Long,
    val coverBytesEstimate: Long,
    val lrcBytes: Long,
    val translationBytes: Long,
    val totalPayloadBytes: Long,
    val lrcLineCount: Int,
    val hasSyncedTimestamps: Boolean,
    val hasTranslation: Boolean,
    val hasCoverArt: Boolean,
    val lrcOffsetMs: Long,
    val tagFieldsPopulated: Int,
    val tagFieldsTotal: Int,
    val sha256Full: String,
    val sha256Short: String,
    val shaVerified: Boolean,
    val estimatedLanMs: Long
)

private data class RicochetSessionEntry(
    val id: String,
    val direction: String, // "TX" or "RX"
    val title: String,
    val artist: String,
    val codecBadge: String,
    val speedMBps: Float,
    val hasLrc: Boolean,
    val shaShort: String,
    val timestampLabel: String,
    val transportLabel: String
)

private data class RadarParticle(
    var progress: Float,
    var speed: Float,
    var lateralJitter: Float,
    var radiusPx: Float,
    var brightness: Float
)

private data class RadarEchoPulse(
    var radiusFraction: Float,
    var alpha: Float
)

private data class RadarPlacedPeer(
    val peer: BounzeNearbyPeer,
    val angleRad: Float,
    val orbitFraction: Float,
    val signalStrength: Float, // 0.35f..1.0f
    val freshnessSec: Float
)

private fun isLosslessCodec(codec: String): Boolean {
    val c = codec.uppercase(Locale.US)
    return c.contains("FLAC") || c.contains("WAV") || c.contains("ALAC") ||
        c.contains("AIFF") || c.contains("DSD") || c.contains("PCM")
}

private fun formatSampleRateKhz(sampleRateHz: Int): String {
    if (sampleRateHz <= 0) return "44.1 kHz"
    return if (sampleRateHz % 1000 == 0) {
        "${sampleRateHz / 1000} kHz"
    } else {
        String.format(Locale.US, "%.1f kHz", sampleRateHz / 1000f)
    }
}

private fun formatDurationMmSs(durationMs: Long): String {
    if (durationMs <= 0L) return "0:00"
    val totalSec = durationMs / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

private fun formatBytesMb(bytes: Long): String {
    if (bytes <= 0L) return "0.00 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return when {
        mb >= 100.0 -> String.format(Locale.US, "%.1f MB", mb)
        mb >= 1.0 -> String.format(Locale.US, "%.2f MB", mb)
        else -> String.format(Locale.US, "%.0f KB", bytes / 1024.0)
    }
}

private fun formatSpeedMBps(mbps: Float): String {
    val mbPerSec = (mbps / 8f).coerceAtLeast(0f)
    return when {
        mbPerSec >= 10f -> String.format(Locale.US, "%.1f MB/s", mbPerSec)
        mbPerSec > 0.01f -> String.format(Locale.US, "%.2f MB/s", mbPerSec)
        else -> "0.00 MB/s"
    }
}

private fun nowTimestampShort(): String {
    return runCatching {
        SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
    }.getOrDefault("NOW")
}

private fun measureLocalFileBytes(context: Context, track: TrackEntity): Long {
    val uriStr = track.uriString.trim()
    if (uriStr.isBlank()) return estimateBytesFromDuration(track)
    val measured = runCatching {
        when {
            uriStr.startsWith("/") -> File(uriStr).takeIf { it.exists() }?.length() ?: 0L
            uriStr.startsWith("file://") -> {
                val p = Uri.parse(uriStr).path
                if (p != null) File(p).takeIf { it.exists() }?.length() ?: 0L else 0L
            }
            uriStr.startsWith("content://") -> {
                var size = 0L
                context.contentResolver.query(
                    Uri.parse(uriStr),
                    arrayOf(OpenableColumns.SIZE),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && cursor.moveToFirst() && !cursor.isNull(idx)) {
                        size = cursor.getLong(idx)
                    }
                }
                if (size <= 0L) {
                    context.contentResolver.openAssetFileDescriptor(Uri.parse(uriStr), "r")?.use { afd ->
                        if (afd.length > 0L) size = afd.length
                    }
                }
                size
            }
            else -> 0L
        }
    }.getOrDefault(0L)
    return if (measured > 1024L) measured else estimateBytesFromDuration(track)
}

private fun estimateBytesFromDuration(track: TrackEntity): Long {
    val sec = (track.durationMs.coerceAtLeast(180_000L)) / 1000L
    val kbps = when {
        track.bitrateKbps > 0 -> track.bitrateKbps.toLong()
        isLosslessCodec(track.codec) -> 1050L
        else -> 320L
    }
    return (sec * kbps * 125L).coerceAtLeast(1_200_000L)
}

private fun computeBatchSha256(
    context: Context,
    tracks: List<TrackEntity>,
    lrcText: String,
    translationText: String,
    offsetMs: Long
): Pair<String, Boolean> {
    return runCatching {
        val digest = MessageDigest.getInstance("SHA-256")
        var readActualBytes = false
        for (item in tracks) {
            digest.update(item.id.toByteArray(Charsets.UTF_8))
            digest.update(item.title.toByteArray(Charsets.UTF_8))
            digest.update(item.artist.toByteArray(Charsets.UTF_8))
            digest.update(item.codec.toByteArray(Charsets.UTF_8))
            digest.update(item.sampleRateHz.toString().toByteArray(Charsets.UTF_8))
            val uriStr = item.uriString.trim()
            val sampleBuf = ByteArray(16 * 1024)
            runCatching {
                val stream = when {
                    uriStr.startsWith("/") -> FileInputStream(File(uriStr))
                    uriStr.startsWith("file://") -> Uri.parse(uriStr).path?.let { FileInputStream(File(it)) }
                    uriStr.startsWith("content://") -> context.contentResolver.openInputStream(Uri.parse(uriStr))
                    else -> null
                }
                stream?.use { s ->
                    val n = s.read(sampleBuf)
                    if (n > 0) {
                        digest.update(sampleBuf, 0, n)
                        readActualBytes = true
                    }
                }
            }
        }
        if (lrcText.isNotBlank()) digest.update(lrcText.toByteArray(Charsets.UTF_8))
        if (translationText.isNotBlank()) digest.update(translationText.toByteArray(Charsets.UTF_8))
        digest.update(offsetMs.toString().toByteArray(Charsets.UTF_8))
        val hex = digest.digest().joinToString("") { b -> String.format(Locale.US, "%02X", b) }
        hex to (readActualBytes || tracks.isNotEmpty())
    }.getOrDefault("0000000000000000000000000000000000000000000000000000000000000000" to false)
}

private suspend fun buildRicochetBundleManifest(
    context: Context,
    batch: List<TrackEntity>,
    primaryTrackId: String?,
    lrcText: String,
    translationText: String,
    lrcOffsetMs: Long
): RicochetBundleManifest = withContext(Dispatchers.IO) {
    if (batch.isEmpty()) {
        return@withContext RicochetBundleManifest(
            trackCount = 0,
            primaryCodec = "NONE",
            bitDepth = 16,
            sampleRateHz = 44100,
            bitrateKbps = 0,
            channels = 2,
            isLossless = false,
            isHiRes = false,
            audioBytes = 0L,
            coverBytesEstimate = 0L,
            lrcBytes = 0L,
            translationBytes = 0L,
            totalPayloadBytes = 0L,
            lrcLineCount = 0,
            hasSyncedTimestamps = false,
            hasTranslation = false,
            hasCoverArt = false,
            lrcOffsetMs = lrcOffsetMs,
            tagFieldsPopulated = 0,
            tagFieldsTotal = 8,
            sha256Full = "",
            sha256Short = "AWAITING PAYLOAD",
            shaVerified = false,
            estimatedLanMs = 0L
        )
    }

    val lead = batch.firstOrNull { it.id == primaryTrackId } ?: batch.first()
    var totalAudio = 0L
    var coverTotal = 0L
    for (item in batch) {
        totalAudio += measureLocalFileBytes(context, item)
        coverTotal += if (!item.artUri.isNullOrBlank()) 248_000L else 64_000L
    }

    val trimmedLrc = lrcText.trim()
    val formattedLrc = if (trimmedLrc.isNotBlank()) {
        LocalTrackLrcSharer.buildStandardLrcContent(lead, trimmedLrc, lrcOffsetMs)
    } else ""
    val lrcBytes = formattedLrc.toByteArray(Charsets.UTF_8).size.toLong()
    val transBytes = translationText.trim().toByteArray(Charsets.UTF_8).size.toLong()
    val lrcLines = if (trimmedLrc.isBlank()) 0 else trimmedLrc.lines().count { it.trim().isNotBlank() }
    val hasTimestamps = Regex("""\[\d{1,2}:\d{2}(?:[.:]\d{1,3})?]""").containsMatchIn(trimmedLrc)

    var tagsCount = 0
    if (lead.title.isNotBlank()) tagsCount++
    if (lead.artist.isNotBlank()) tagsCount++
    if (lead.album.isNotBlank()) tagsCount++
    if (lead.year > 0) tagsCount++
    if (lead.genre.isNotBlank()) tagsCount++
    if (lead.bpm > 0) tagsCount++
    if (lead.musicalKey.isNotBlank() || lead.releaseDate.isNotBlank()) tagsCount++
    if (lead.isrc.isNotBlank() || lead.trackNumber > 0) tagsCount++

    val totalBytes = totalAudio + coverTotal + lrcBytes + transBytes + (batch.size * 2_048L)
    val (shaFull, verified) = computeBatchSha256(context, batch, trimmedLrc, translationText, lrcOffsetMs)
    val shaShort = if (shaFull.length >= 16) "${shaFull.take(8)}:${shaFull.takeLast(8)}" else "UNVERIFIED"
    // Typical local Wi-Fi 5/6 TCP LAN throughput ~ 32 MB/s (256 Mbps)
    val estMs = ((totalBytes / (32.0 * 1024.0 * 1024.0)) * 1000.0).roundToInt().toLong().coerceAtLeast(140L)

    RicochetBundleManifest(
        trackCount = batch.size,
        primaryCodec = lead.codec.uppercase(Locale.US).ifBlank { "PCM" },
        bitDepth = lead.bitDepth.coerceAtLeast(16),
        sampleRateHz = lead.sampleRateHz.coerceAtLeast(44100),
        bitrateKbps = lead.bitrateKbps,
        channels = lead.channels.coerceAtLeast(2),
        isLossless = batch.any { isLosslessCodec(it.codec) },
        isHiRes = batch.any { it.bitDepth > 16 || it.sampleRateHz > 48000 },
        audioBytes = totalAudio,
        coverBytesEstimate = coverTotal,
        lrcBytes = lrcBytes,
        translationBytes = transBytes,
        totalPayloadBytes = totalBytes,
        lrcLineCount = lrcLines,
        hasSyncedTimestamps = hasTimestamps,
        hasTranslation = translationText.isNotBlank(),
        hasCoverArt = batch.any { !it.artUri.isNullOrBlank() },
        lrcOffsetMs = lrcOffsetMs,
        tagFieldsPopulated = tagsCount,
        tagFieldsTotal = 8,
        sha256Full = shaFull,
        sha256Short = shaShort,
        shaVerified = verified,
        estimatedLanMs = estMs
    )
}

private fun buildAlbumGroups(tracks: List<TrackEntity>): List<RicochetAlbumGroup> {
    return tracks
        .groupBy { it.album.trim().ifBlank { "Singles & Unsorted" } }
        .map { (albumName, list) ->
            val sorted = list.sortedWith(compareBy<TrackEntity> { it.trackNumber }.thenBy { it.title.lowercase(Locale.US) })
            val lead = sorted.first()
            RicochetAlbumGroup(
                albumTitle = albumName,
                artistLabel = lead.artist.ifBlank { "Unknown Artist" },
                tracks = sorted,
                leadTrack = lead,
                totalDurationMs = sorted.sumOf { it.durationMs.coerceAtLeast(0L) },
                hasLossless = sorted.any { isLosslessCodec(it.codec) },
                hasHiRes = sorted.any { it.bitDepth > 16 || it.sampleRateHz > 48000 }
            )
        }
        .sortedByDescending { it.tracks.size }
}

private fun placePeersOnRadar(peers: List<BounzeNearbyPeer>, nowMs: Long): List<RadarPlacedPeer> {
    if (peers.isEmpty()) return emptyList()
    return peers.mapIndexed { idx, peer ->
        val hash = abs(peer.id.hashCode())
        val baseAngle = ((hash % 360) * (PI / 180.0)).toFloat()
        val spreadOffset = (idx * 0.78f)
        val angle = (baseAngle + spreadOffset) % (2f * PI.toFloat())
        val orbit = 0.34f + ((hash / 360) % 45) / 100f // 0.34..0.79
        val ageSec = ((nowMs - peer.lastSeenMs).coerceAtLeast(0L) / 1000f)
        val strength = (1f - (ageSec / 12f)).coerceIn(0.38f, 1.0f)
        RadarPlacedPeer(
            peer = peer,
            angleRad = angle,
            orbitFraction = orbit.coerceIn(0.32f, 0.80f),
            signalStrength = strength,
            freshnessSec = ageSec
        )
    }
}

// =================================================================================================
// SECTION 2: PHOTOREAL HARDWARE CHASSIS & TACTILE CONTROL PRIMITIVES
// =================================================================================================

@Composable
private fun RicochetChassisPanel(
    palette: RicochetStudioPalette,
    modifier: Modifier = Modifier,
    containerColor: Color = palette.panelBg,
    borderColor: Color = palette.border,
    accentStripColor: Color? = null,
    showCornerScrews: Boolean = true,
    cornerRadius: Dp = 20.dp,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(containerColor)
            .border(2.2.dp, borderColor, shape)
    ) {
        // Subtle machined top-edge specular sheen & recessed corner hex screws
        Canvas(modifier = Modifier.matchParentSize()) {
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = if (palette.isDark) 0.14f else 0.32f),
                        Color.Transparent
                    )
                ),
                start = Offset(18f, 3f),
                end = Offset(size.width - 18f, 3f),
                strokeWidth = 2f
            )
            if (accentStripColor != null) {
                drawRoundRect(
                    color = accentStripColor,
                    topLeft = Offset(14f, 0f),
                    size = Size(54f, 4.5f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }
            if (showCornerScrews) {
                val inset = 11f
                val screwColor = if (palette.isDark) Color(0xFF3E4F76) else Color(0xFF94A3B8)
                val slotColor = if (palette.isDark) Color(0xFF0A0E18) else Color(0xFF334155)
                val corners = listOf(
                    Offset(inset, inset),
                    Offset(size.width - inset, inset),
                    Offset(inset, size.height - inset),
                    Offset(size.width - inset, size.height - inset)
                )
                corners.forEachIndexed { idx, pt ->
                    drawCircle(color = screwColor.copy(alpha = 0.55f), radius = 3.2f, center = pt)
                    val angle = if (idx % 2 == 0) 0.65f else -0.65f
                    val dx = cos(angle) * 2.3f
                    val dy = sin(angle) * 2.3f
                    drawLine(
                        color = slotColor.copy(alpha = 0.7f),
                        start = Offset(pt.x - dx, pt.y - dy),
                        end = Offset(pt.x + dx, pt.y + dy),
                        strokeWidth = 1.1f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
private fun RicochetMachinedButton(
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    ledColor: Color? = null,
    cornerRadius: Dp = 14.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.972f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessHigh),
        label = "ricochet_btn_scale"
    )
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed && enabled) 2.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessHigh),
        label = "ricochet_btn_offset"
    )
    val shape = RoundedCornerShape(cornerRadius)
    val effectiveBg = if (enabled) containerColor else containerColor.copy(alpha = 0.42f)

    Box(
        modifier = modifier
            .scale(scale)
            .offset(y = pressOffset)
            .clip(shape)
            .background(effectiveBg)
            .border(2.2.dp, borderColor, shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null
            ) {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onClick()
            }
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            // Top chamfer light highlight for machined hardware button feel
            drawLine(
                color = Color.White.copy(alpha = if (enabled) 0.34f else 0.12f),
                start = Offset(10f, 3f),
                end = Offset(size.width - 10f, 3f),
                strokeWidth = 2.4f,
                cap = StrokeCap.Round
            )
            // Subtle bottom shadow bevel
            drawLine(
                color = Color.Black.copy(alpha = 0.22f),
                start = Offset(10f, size.height - 2.5f),
                end = Offset(size.width - 10f, size.height - 2.5f),
                strokeWidth = 2.5f,
                cap = StrokeCap.Round
            )
            if (ledColor != null && enabled) {
                val ledCenter = Offset(size.width - 14f, 12f)
                drawCircle(color = ledColor.copy(alpha = 0.28f), radius = 6.5f, center = ledCenter)
                drawCircle(color = ledColor, radius = 3.2f, center = ledCenter)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@Composable
private fun RicochetLedPill(
    label: String,
    dotColor: Color,
    bgColor: Color,
    textColor: Color,
    borderColor: Color,
    tokens: OrngThemeTokens,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bgColor)
            .border(1.4.dp, borderColor, RoundedCornerShape(999.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Canvas(modifier = Modifier.size(7.dp)) {
            drawCircle(color = dotColor.copy(alpha = 0.35f), radius = size.minDimension * 0.5f)
            drawCircle(color = dotColor, radius = size.minDimension * 0.32f)
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 9.5.sp,
                letterSpacing = 0.4.sp
            ),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
        )
    }
}

@Composable
private fun RicochetTopStudioBar(
    palette: RicochetStudioPalette,
    tokens: OrngThemeTokens,
    peerCount: Int,
    isCatchingMode: Boolean,
    isTransferring: Boolean,
    onRefreshRadar: () -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
            modifier = Modifier.weight(1f)
        ) {
            // Photoreal Machined Sonar Emblem
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(RicochetRadarAbyss)
                    .border(2.2.dp, palette.sendAccent, RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width * 0.5f, size.height * 0.5f)
                    drawCircle(color = RicochetPhosphorLime.copy(alpha = 0.25f), radius = size.minDimension * 0.38f, center = c, style = Stroke(1.3f))
                    drawCircle(color = RicochetSonarCyan.copy(alpha = 0.45f), radius = size.minDimension * 0.22f, center = c, style = Stroke(1.2f))
                    drawLine(
                        color = RicochetPhosphorLime,
                        start = c,
                        end = Offset(c.x + size.minDimension * 0.32f, c.y - size.minDimension * 0.24f),
                        strokeWidth = 2.2f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(color = RicochetPhosphorLime, radius = 3.2f, center = c)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        text = "RICOCHET",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp
                        ),
                        color = palette.ink,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    RicochetLedPill(
                        label = when {
                            isTransferring -> "BEAMING"
                            isCatchingMode -> "RX LIVE"
                            peerCount > 0 -> "$peerCount LOCKED"
                            else -> "LAN READY"
                        },
                        dotColor = when {
                            isTransferring -> RicochetPlasmaPink
                            isCatchingMode -> RicochetSonarCyan
                            peerCount > 0 -> RicochetPhosphorLime
                            else -> RicochetVuAmber
                        },
                        bgColor = RicochetRadarWell,
                        textColor = RicochetInkSnow,
                        borderColor = RicochetRadarBezel,
                        tokens = tokens
                    )
                }
                Text(
                    text = "P2P LOSSLESS DROP STUDIO • AUDIO + TAGS + ART + LRC",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.4.sp
                    ),
                    color = palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.panelRaisedBg)
                    .border(2.dp, palette.border, RoundedCornerShape(12.dp))
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onRefreshRadar()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Rescan Sonar",
                    tint = palette.ink,
                    modifier = Modifier.size(19.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(RicochetRadarAbyss)
                    .border(2.2.dp, palette.sendAccent, CircleShape)
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onDismiss()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close Ricochet Studio",
                    tint = RicochetPhosphorLime,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun RicochetModeSwitcherDeck(
    mode: RicochetMode,
    peerCount: Int,
    isCatchingMode: Boolean,
    palette: RicochetStudioPalette,
    tokens: OrngThemeTokens,
    onSelectMode: (RicochetMode) -> Unit
) {
    val view = LocalView.current
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(RicochetRadarWell)
            .border(2.2.dp, palette.border, shape)
            .padding(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RicochetMode.entries.forEach { entry ->
                val selected = mode == entry
                val activeBg = if (entry == RicochetMode.SEND_BEAM) palette.sendAccent else palette.receiveAccent
                val animatedBg by animateColorAsState(
                    targetValue = if (selected) activeBg else Color(0xFF131C30),
                    animationSpec = tween(220),
                    label = "ricochet_mode_bg"
                )
                val animatedInk by animateColorAsState(
                    targetValue = if (selected) RicochetInkObsidian else Color(0xFFD7E2F5),
                    animationSpec = tween(220),
                    label = "ricochet_mode_ink"
                )
                val pillShape = RoundedCornerShape(12.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(pillShape)
                        .background(animatedBg)
                        .border(
                            width = if (selected) 2.dp else 1.2.dp,
                            color = if (selected) RicochetInkObsidian else Color(0xFF28375A),
                            shape = pillShape
                        )
                        .clickable {
                            if (!selected) {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                onSelectMode(entry)
                            }
                        }
                        .padding(vertical = 11.dp, horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = if (entry == RicochetMode.SEND_BEAM) Icons.Rounded.IosShare else Icons.Rounded.Radar,
                            contentDescription = null,
                            tint = animatedInk,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = entry.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 12.sp,
                                letterSpacing = 0.6.sp
                            ),
                            color = animatedInk,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val countLabel = when {
                            entry == RicochetMode.SEND_BEAM && peerCount > 0 -> "$peerCount"
                            entry == RicochetMode.RECEIVE_RADAR && isCatchingMode -> "ON"
                            else -> entry.tag
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (selected) RicochetInkObsidian.copy(alpha = 0.16f)
                                    else Color(0xFF212E4D)
                                )
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = countLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.sp
                                ),
                                color = animatedInk
                            )
                        }
                    }
                }
            }
        }
    }
}


// =================================================================================================
// SECTION 3: 60FPS ANIMATED CONCENTRIC ACOUSTIC SONAR RADAR STAGE
// =================================================================================================

@Composable
private fun RicochetAcousticSonarStage(
    mode: RicochetMode,
    dropState: BounzeDropState,
    selectedPeer: BounzeNearbyPeer?,
    localWifiIp: String,
    beamBurstTrigger: Int,
    palette: RicochetStudioPalette,
    tokens: OrngThemeTokens,
    onSelectPeer: (BounzeNearbyPeer) -> Unit,
    onRescanRadar: () -> Unit,
    onCyclePeer: () -> Unit
) {
    val view = LocalView.current
    val density = LocalDensity.current

    // 60fps simulation state updated via withFrameNanos
    var elapsedSec by remember { mutableFloatStateOf(0f) }
    var sweepAngleRad by remember { mutableFloatStateOf(-PI.toFloat() * 0.5f) }
    var transferBurstTimer by remember { mutableFloatStateOf(0f) }
    var nowSnapshotMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val particles = remember {
        List(34) { idx ->
            RadarParticle(
                progress = idx / 34f,
                speed = 0.55f + (idx % 7) * 0.11f,
                lateralJitter = ((idx % 5) - 2) * 3.8f,
                radiusPx = 2.6f + (idx % 4) * 1.15f,
                brightness = 0.65f + (idx % 3) * 0.15f
            )
        }
    }

    val echoPulses = remember {
        mutableStateListOf(
            RadarEchoPulse(0.15f, 0.72f),
            RadarEchoPulse(0.45f, 0.55f),
            RadarEchoPulse(0.75f, 0.32f),
            RadarEchoPulse(0.95f, 0.14f)
        )
    }

    LaunchedEffect(beamBurstTrigger) {
        if (beamBurstTrigger > 0) {
            transferBurstTimer = 2.4f
        }
    }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        var clockAccum = 0f
        while (true) {
            withFrameNanos { frameNanos ->
                val dt = if (lastNanos == 0L) 0.016f
                else ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = frameNanos
                elapsedSec += dt
                clockAccum += dt
                if (clockAccum >= 1.0f) {
                    clockAccum = 0f
                    nowSnapshotMs = System.currentTimeMillis()
                }

                val isActiveStream = dropState.isTransferring || transferBurstTimer > 0f
                val sweepSpeed = if (isActiveStream) 2.55f else if (mode == RicochetMode.RECEIVE_RADAR && dropState.isCatchingMode) 1.65f else 1.25f
                sweepAngleRad = (sweepAngleRad + dt * sweepSpeed) % (2f * PI.toFloat())

                if (transferBurstTimer > 0f) {
                    transferBurstTimer = (transferBurstTimer - dt).coerceAtLeast(0f)
                }

                // Update concentric acoustic waves
                val waveDir = if (mode == RicochetMode.RECEIVE_RADAR && dropState.isCatchingMode) -1f else 1f
                val waveRate = if (isActiveStream) 0.52f else 0.28f
                for (i in echoPulses.indices) {
                    val pulse = echoPulses[i]
                    var nextR = pulse.radiusFraction + waveDir * dt * waveRate
                    if (nextR > 1.0f) nextR -= 1.0f
                    if (nextR < 0.06f) nextR += 0.94f
                    val fade = if (waveDir > 0f) (1f - nextR).coerceIn(0f, 1f) else nextR.coerceIn(0f, 1f)
                    echoPulses[i] = RadarEchoPulse(nextR, fade)
                }

                // Update parabolic particle-beam packets
                val streamVelocityBoost = if (dropState.isTransferring) 1.45f else if (transferBurstTimer > 0f) 1.25f else 0.65f
                for (p in particles) {
                    p.progress = (p.progress + dt * p.speed * streamVelocityBoost) % 1f
                }
            }
        }
    }

    val placedPeers = remember(dropState.nearbyPeers, nowSnapshotMs) {
        placePeersOnRadar(dropState.nearbyPeers, nowSnapshotMs)
    }

    val isBeamAnimating = dropState.isTransferring || transferBurstTimer > 0f
    val primaryAccent = if (mode == RicochetMode.SEND_BEAM) RicochetPhosphorLime else RicochetSonarCyan
    val secondaryAccent = if (mode == RicochetMode.SEND_BEAM) RicochetSonarCyan else RicochetEmerald

    val stageShape = RoundedCornerShape(24.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(stageShape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF0A101E),
                        RicochetRadarAbyss,
                        Color(0xFF090F1D)
                    )
                )
            )
            .border(
                width = 2.4.dp,
                brush = Brush.linearGradient(
                    listOf(
                        primaryAccent.copy(alpha = 0.85f),
                        RicochetRadarBezel,
                        secondaryAccent.copy(alpha = 0.72f)
                    )
                ),
                shape = stageShape
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Telemetry HUD Bezel
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RicochetLedPill(
                        label = if (mode == RicochetMode.SEND_BEAM) "TX SONAR • 5.8G LAN" else "RX CAPTURE DISH",
                        dotColor = if (isBeamAnimating) RicochetPlasmaPink else primaryAccent,
                        bgColor = Color(0xFF10192D),
                        textColor = RicochetInkSnow,
                        borderColor = primaryAccent.copy(alpha = 0.45f),
                        tokens = tokens
                    )
                    if (isBeamAnimating) {
                        RicochetLedPill(
                            label = if (dropState.isTransferring) "${(dropState.transferProgress * 100f).roundToInt()}% LOCK" else "BEAM SENT",
                            dotColor = RicochetPlasmaPink,
                            bgColor = Color(0xFF281227),
                            textColor = Color(0xFFFFB5D8),
                            borderColor = RicochetPlasmaPink.copy(alpha = 0.6f),
                            tokens = tokens
                        )
                    }
                }
                Text(
                    text = "UDP:49188 • NSD",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.5.sp
                    ),
                    color = RicochetInkSlate
                )
            }

            // Main Interactive 60FPS Acoustic Sonar Radar Canvas
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(278.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(RicochetRadarAbyss)
                    .border(1.6.dp, RicochetRadarBezel, RoundedCornerShape(18.dp))
            ) {
                val stageWidthPx = with(density) { maxWidth.toPx() }
                val stageHeightPx = with(density) { maxHeight.toPx() }

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(placedPeers, stageWidthPx, stageHeightPx) {
                            detectTapGestures { tapOffset ->
                                val cx = size.width * 0.5f
                                val cy = size.height * 0.52f
                                val maxR = min(size.width, size.height) * 0.44f
                                var bestPeer: BounzeNearbyPeer? = null
                                var bestDist = 78f
                                for (node in placedPeers) {
                                    val px = cx + cos(node.angleRad) * maxR * node.orbitFraction
                                    val py = cy + sin(node.angleRad) * maxR * node.orbitFraction
                                    val d = hypot(tapOffset.x - px, tapOffset.y - py)
                                    if (d < bestDist) {
                                        bestDist = d
                                        bestPeer = node.peer
                                    }
                                }
                                if (bestPeer != null) {
                                    view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                                    onSelectPeer(bestPeer)
                                } else {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    onRescanRadar()
                                }
                            }
                        }
                ) {
                    val center = Offset(size.width * 0.5f, size.height * 0.52f)
                    val maxRadius = min(size.width, size.height) * 0.44f

                    // 1. Deep radial phosphor CRT backdrop well
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                primaryAccent.copy(alpha = if (isBeamAnimating) 0.13f else 0.08f),
                                Color(0xFF0A1426),
                                RicochetRadarAbyss
                            ),
                            center = center,
                            radius = maxRadius * 1.38f
                        )
                    )

                    // 2. Precision micro-coordinate oscilloscope grid
                    val gridStep = 28f
                    var gx = center.x % gridStep
                    while (gx < size.width) {
                        drawLine(
                            color = Color(0xFF1A2844).copy(alpha = 0.42f),
                            start = Offset(gx, 0f),
                            end = Offset(gx, size.height),
                            strokeWidth = 0.9f
                        )
                        gx += gridStep
                    }
                    var gy = center.y % gridStep
                    while (gy < size.height) {
                        drawLine(
                            color = Color(0xFF1A2844).copy(alpha = 0.42f),
                            start = Offset(0f, gy),
                            end = Offset(size.width, gy),
                            strokeWidth = 0.9f
                        )
                        gy += gridStep
                    }

                    // 3. Static concentric sonar distance rings (25%, 50%, 75%, 100%)
                    val ringRadii = listOf(0.25f, 0.50f, 0.75f, 1.0f)
                    ringRadii.forEachIndexed { idx, frac ->
                        val r = maxRadius * frac
                        val dash = if (idx == 1 || idx == 3) null else PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                        drawCircle(
                            color = primaryAccent.copy(alpha = if (idx == 3) 0.34f else 0.18f),
                            radius = r,
                            center = center,
                            style = Stroke(width = if (idx == 3) 1.8f else 1.2f, pathEffect = dash)
                        )
                    }

                    // 4. Azimuth compass graduations (every 5 degrees, major every 30 degrees)
                    for (deg in 0 until 360 step 5) {
                        val rad = (deg * PI / 180.0).toFloat()
                        val isCardinal = deg % 90 == 0
                        val isMajor = deg % 30 == 0
                        val innerFrac = when {
                            isCardinal -> 0.90f
                            isMajor -> 0.94f
                            else -> 0.97f
                        }
                        val outerFrac = 1.02f
                        drawLine(
                            color = if (isCardinal) primaryAccent.copy(alpha = 0.65f)
                            else if (isMajor) RicochetInkSlate.copy(alpha = 0.45f)
                            else RicochetInkSlate.copy(alpha = 0.22f),
                            start = Offset(center.x + cos(rad) * maxRadius * innerFrac, center.y + sin(rad) * maxRadius * innerFrac),
                            end = Offset(center.x + cos(rad) * maxRadius * outerFrac, center.y + sin(rad) * maxRadius * outerFrac),
                            strokeWidth = if (isCardinal) 2.2f else if (isMajor) 1.4f else 0.9f,
                            cap = StrokeCap.Round
                        )
                    }

                    // 5. Crosshair orthogonal reticle lines
                    drawLine(
                        color = primaryAccent.copy(alpha = 0.16f),
                        start = Offset(center.x - maxRadius * 1.06f, center.y),
                        end = Offset(center.x + maxRadius * 1.06f, center.y),
                        strokeWidth = 1.1f
                    )
                    drawLine(
                        color = primaryAccent.copy(alpha = 0.16f),
                        start = Offset(center.x, center.y - maxRadius * 1.06f),
                        end = Offset(center.x, center.y + maxRadius * 1.06f),
                        strokeWidth = 1.1f
                    )

                    // 6. Pulsing acoustic distance wavefront rings
                    for (pulse in echoPulses) {
                        val r = maxRadius * pulse.radiusFraction
                        drawCircle(
                            color = primaryAccent.copy(alpha = pulse.alpha * 0.46f),
                            radius = r,
                            center = center,
                            style = Stroke(width = 2.4f)
                        )
                    }

                    // 7. Rotating 60fps Phosphor Sonar Sweep Wedge + Sharp Leading Edge
                    val sweepDeg = Math.toDegrees(sweepAngleRad.toDouble()).toFloat()
                    val wedgeSteps = 18
                    val wedgeSpanDeg = 54f
                    val stepDeg = wedgeSpanDeg / wedgeSteps
                    for (s in 0 until wedgeSteps) {
                        val frac = 1f - (s.toFloat() / wedgeSteps.toFloat())
                        val alpha = (frac * frac) * (if (isBeamAnimating) 0.26f else 0.18f)
                        drawArc(
                            color = primaryAccent.copy(alpha = alpha),
                            startAngle = sweepDeg - (s + 1) * stepDeg,
                            sweepAngle = stepDeg + 0.6f,
                            useCenter = true,
                            topLeft = Offset(center.x - maxRadius, center.y - maxRadius),
                            size = Size(maxRadius * 2f, maxRadius * 2f)
                        )
                    }
                    // Bright phosphor leading beam needle
                    val needleEnd = Offset(
                        center.x + cos(sweepAngleRad) * maxRadius,
                        center.y + sin(sweepAngleRad) * maxRadius
                    )
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(primaryAccent.copy(alpha = 0.2f), primaryAccent, Color.White),
                            start = center,
                            end = needleEnd
                        ),
                        start = center,
                        end = needleEnd,
                        strokeWidth = 2.8f,
                        cap = StrokeCap.Round
                    )

                    // 8. Orbital Cloud Relay Satellite Node (12 o'clock beacon when no LAN peer locked or cloud active)
                    val relayNodePos = Offset(center.x, center.y - maxRadius * 0.84f)
                    val isUsingRelayTarget = selectedPeer == null || dropState.activeCloudTicket != null
                    drawCircle(
                        color = RicochetViolet.copy(alpha = if (isUsingRelayTarget) 0.26f else 0.10f),
                        radius = if (isUsingRelayTarget) 15f else 10f,
                        center = relayNodePos
                    )
                    drawCircle(
                        color = if (isUsingRelayTarget) RicochetViolet else RicochetInkSlate.copy(alpha = 0.45f),
                        radius = 4.6f,
                        center = relayNodePos
                    )
                    if (isUsingRelayTarget) {
                        val relayRingPulse = (elapsedSec * 1.4f) % 1f
                        drawCircle(
                            color = RicochetViolet.copy(alpha = (1f - relayRingPulse) * 0.65f),
                            radius = 7f + relayRingPulse * 14f,
                            center = relayNodePos,
                            style = Stroke(width = 1.6f)
                        )
                    }

                    // 9. Floating Nearby Peer Beacons with 3-Bar Concentric Signal Strength Arcs
                    var lockedPeerScreenPos: Offset? = null
                    for ((idx, node) in placedPeers.withIndex()) {
                        val bobY = sin(elapsedSec * 2.1f + idx * 1.3f) * 3.5f
                        val bobX = cos(elapsedSec * 1.5f + idx * 0.9f) * 2.2f
                        val px = center.x + cos(node.angleRad) * maxRadius * node.orbitFraction + bobX
                        val py = center.y + sin(node.angleRad) * maxRadius * node.orbitFraction + bobY
                        val pos = Offset(px, py)
                        val isLocked = selectedPeer?.id == node.peer.id
                        if (isLocked) lockedPeerScreenPos = pos

                        // Compute angular proximity to rotating sweep beam for phosphor echo flash
                        val diffRaw = ((sweepAngleRad - node.angleRad) % (2f * PI.toFloat()) + 2f * PI.toFloat()) % (2f * PI.toFloat())
                        val sweepFlash = if (diffRaw < 0.75f) (1f - diffRaw / 0.75f) else 0f

                        val beaconColor = if (isLocked) RicochetPhosphorLime else RicochetSonarCyan

                        // Phosphor hit flash halo
                        if (sweepFlash > 0.02f) {
                            drawCircle(
                                color = beaconColor.copy(alpha = sweepFlash * 0.55f),
                                radius = 14f + (1f - sweepFlash) * 22f,
                                center = pos,
                                style = Stroke(width = 2.0f)
                            )
                        }

                        // Soft glow halo
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    beaconColor.copy(alpha = if (isLocked) 0.52f else 0.30f),
                                    Color.Transparent
                                ),
                                center = pos,
                                radius = if (isLocked) 28f else 20f
                            ),
                            radius = if (isLocked) 28f else 20f,
                            center = pos
                        )

                        // 3 Concentric Signal Strength Arcs oriented toward the center hub
                        val towardCenterDeg = Math.toDegrees(atan2((center.y - py).toDouble(), (center.x - px).toDouble())).toFloat()
                        val activeBars = when {
                            node.signalStrength >= 0.78f -> 3
                            node.signalStrength >= 0.52f -> 2
                            else -> 1
                        }
                        for (bar in 1..3) {
                            val arcR = 11f + bar * 5.2f
                            val barLit = bar <= activeBars
                            drawArc(
                                color = if (barLit) beaconColor.copy(alpha = 0.92f - bar * 0.14f)
                                else RicochetInkSlate.copy(alpha = 0.22f),
                                startAngle = towardCenterDeg - 34f,
                                sweepAngle = 68f,
                                useCenter = false,
                                topLeft = Offset(pos.x - arcR, pos.y - arcR),
                                size = Size(arcR * 2f, arcR * 2f),
                                style = Stroke(width = 2.1f, cap = StrokeCap.Round)
                            )
                        }

                        // Locked peer tactical corner brackets + guide ray
                        if (isLocked) {
                            drawLine(
                                color = beaconColor.copy(alpha = 0.30f),
                                start = center,
                                end = pos,
                                strokeWidth = 1.4f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 6f), -elapsedSec * 30f)
                            )
                            drawCircle(
                                color = beaconColor.copy(alpha = 0.85f),
                                radius = 14.5f,
                                center = pos,
                                style = Stroke(width = 1.7f)
                            )
                        }

                        // Beacon metallic ring + core dot
                        drawCircle(color = RicochetRadarAbyss, radius = 8.5f, center = pos)
                        drawCircle(color = beaconColor, radius = 6.2f, center = pos)
                        drawCircle(color = Color.White, radius = 2.4f, center = pos)
                    }

                    // 10. ANIMATED PARABOLIC PARTICLE-BEAM TRAJECTORY (during active transfer or burst)
                    val targetPos = lockedPeerScreenPos ?: relayNodePos
                    val beamOrigin = if (mode == RicochetMode.RECEIVE_RADAR) targetPos else center
                    val beamDest = if (mode == RicochetMode.RECEIVE_RADAR) center else targetPos

                    if (isBeamAnimating) {
                        val mid = Offset((beamOrigin.x + beamDest.x) * 0.5f, (beamOrigin.y + beamDest.y) * 0.5f)
                        val dx = beamDest.x - beamOrigin.x
                        val dy = beamDest.y - beamOrigin.y
                        val dist = hypot(dx, dy).coerceAtLeast(40f)
                        // Perpendicular upward-biased parabolic control point
                        val nx = -dy / dist
                        val ny = dx / dist
                        val archHeight = (dist * 0.44f).coerceIn(48f, 115f)
                        val ctrl = Offset(
                            x = mid.x + nx * archHeight * 0.72f,
                            y = min(beamOrigin.y, beamDest.y) - archHeight * 0.58f + ny * archHeight * 0.22f
                        )

                        // Outer plasma ribbon glow
                        val arcPath = Path().apply {
                            moveTo(beamOrigin.x, beamOrigin.y)
                            quadraticTo(ctrl.x, ctrl.y, beamDest.x, beamDest.y)
                        }
                        val beamColorA = if (mode == RicochetMode.SEND_BEAM) RicochetPhosphorLime else RicochetSonarCyan
                        val beamColorB = RicochetPlasmaPink

                        drawPath(
                            path = arcPath,
                            brush = Brush.linearGradient(
                                colors = listOf(beamColorA.copy(alpha = 0.24f), beamColorB.copy(alpha = 0.40f), beamColorA.copy(alpha = 0.24f)),
                                start = beamOrigin,
                                end = beamDest
                            ),
                            style = Stroke(width = 11f, cap = StrokeCap.Round)
                        )
                        drawPath(
                            path = arcPath,
                            brush = Brush.linearGradient(
                                colors = listOf(beamColorA, Color.White, beamColorB),
                                start = beamOrigin,
                                end = beamDest
                            ),
                            style = Stroke(width = 2.6f, cap = StrokeCap.Round)
                        )

                        // Physics-driven glowing data packets streaming along parabolic trajectory
                        for (p in particles) {
                            val t = p.progress
                            val inv = 1f - t
                            val bx = inv * inv * beamOrigin.x + 2f * inv * t * ctrl.x + t * t * beamDest.x
                            val by = inv * inv * beamOrigin.y + 2f * inv * t * ctrl.y + t * t * beamDest.y
                            val waveOffset = sin(t * PI.toFloat() * 4f + elapsedSec * 9f) * p.lateralJitter * sin(t * PI.toFloat())
                            val pt = Offset(bx + nx * waveOffset, by + ny * waveOffset)
                            val packetColor = if (t < 0.5f) beamColorA else beamColorB
                            drawCircle(
                                color = packetColor.copy(alpha = p.brightness * 0.42f),
                                radius = p.radiusPx * 2.5f,
                                center = pt
                            )
                            drawCircle(
                                color = packetColor.copy(alpha = p.brightness),
                                radius = p.radiusPx,
                                center = pt
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.9f),
                                radius = p.radiusPx * 0.42f,
                                center = pt
                            )
                        }

                        // Harmonic arrival shockwave rings at destination
                        val impactPhase = (elapsedSec * 2.4f) % 1f
                        drawCircle(
                            color = beamColorB.copy(alpha = (1f - impactPhase) * 0.8f),
                            radius = 8f + impactPhase * 34f,
                            center = beamDest,
                            style = Stroke(width = 2.6f)
                        )
                    } else if (lockedPeerScreenPos != null) {
                        // Subtle idle preview parabolic arc when a peer is locked
                        val mid = Offset((center.x + lockedPeerScreenPos.x) * 0.5f, (center.y + lockedPeerScreenPos.y) * 0.5f)
                        val ctrl = Offset(mid.x, min(center.y, lockedPeerScreenPos.y) - 36f)
                        val previewPath = Path().apply {
                            moveTo(center.x, center.y)
                            quadraticTo(ctrl.x, ctrl.y, lockedPeerScreenPos.x, lockedPeerScreenPos.y)
                        }
                        drawPath(
                            path = previewPath,
                            color = primaryAccent.copy(alpha = 0.22f),
                            style = Stroke(
                                width = 1.5f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 7f), -elapsedSec * 22f)
                            )
                        )
                    }

                    // 11. Center Emitter / Acoustic Capture Core Hub + Transfer Progress Halo
                    val coreRadius = if (mode == RicochetMode.RECEIVE_RADAR && dropState.isCatchingMode) 22f else 18f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(primaryAccent.copy(alpha = 0.45f), Color.Transparent),
                            center = center,
                            radius = coreRadius * 2.3f
                        ),
                        radius = coreRadius * 2.3f,
                        center = center
                    )
                    // Progress ring around hub
                    if (dropState.isTransferring) {
                        drawArc(
                            color = RicochetPlasmaPink,
                            startAngle = -90f,
                            sweepAngle = 360f * dropState.transferProgress.coerceIn(0.04f, 1f),
                            useCenter = false,
                            topLeft = Offset(center.x - (coreRadius + 7f), center.y - (coreRadius + 7f)),
                            size = Size((coreRadius + 7f) * 2f, (coreRadius + 7f) * 2f),
                            style = Stroke(width = 3.5f, cap = StrokeCap.Round)
                        )
                    }
                    // Machined center emitter dish
                    drawCircle(color = Color(0xFF0E1729), radius = coreRadius, center = center)
                    drawCircle(color = primaryAccent, radius = coreRadius, center = center, style = Stroke(width = 2.4f))
                    drawCircle(color = primaryAccent.copy(alpha = 0.25f), radius = coreRadius * 0.62f, center = center)
                    drawCircle(color = Color.White, radius = 4.2f, center = center)
                }

                // Floating Callsign Labels pinned over discovered peer beacons
                if (stageWidthPx > 0f && stageHeightPx > 0f) {
                    val cx = stageWidthPx * 0.5f
                    val cy = stageHeightPx * 0.52f
                    val maxR = min(stageWidthPx, stageHeightPx) * 0.44f
                    placedPeers.forEach { node ->
                        val px = cx + cos(node.angleRad) * maxR * node.orbitFraction
                        val py = cy + sin(node.angleRad) * maxR * node.orbitFraction
                        val isLocked = selectedPeer?.id == node.peer.id
                        val tagOffsetX = (px - with(density) { 42.dp.toPx() }).roundToInt()
                            .coerceIn(6, (stageWidthPx - with(density) { 88.dp.toPx() }).roundToInt().coerceAtLeast(6))
                        val tagOffsetY = (py + with(density) { 14.dp.toPx() }).roundToInt()
                            .coerceIn(6, (stageHeightPx - with(density) { 26.dp.toPx() }).roundToInt().coerceAtLeast(6))

                        Box(
                            modifier = Modifier
                                .offset { IntOffset(tagOffsetX, tagOffsetY) }
                                .clip(RoundedCornerShape(7.dp))
                                .background(
                                    if (isLocked) RicochetPhosphorLime else Color(0xDD0D1629)
                                )
                                .border(
                                    width = 1.2.dp,
                                    color = if (isLocked) RicochetInkObsidian else RicochetSonarCyan.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(7.dp)
                                )
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                                    onSelectPeer(node.peer)
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = node.peer.name.uppercase(Locale.US).take(10),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 8.5.sp
                                ),
                                color = if (isLocked) RicochetInkObsidian else RicochetInkSnow,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Corner overlay legends inside sonar scope
                Text(
                    text = "000° N • RELAY",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.5.sp
                    ),
                    color = RicochetViolet.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                )
                Text(
                    text = if (placedPeers.isEmpty()) "TAP SCOPE TO PING" else "TAP BEACON TO LOCK",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.5.sp
                    ),
                    color = RicochetInkSlate.copy(alpha = 0.75f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 10.dp, bottom = 6.dp)
                )
                Text(
                    text = "${((Math.toDegrees(sweepAngleRad.toDouble()).toInt() % 360 + 360) % 360).toString().padStart(3, '0')}° AZ",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 8.5.sp
                    ),
                    color = primaryAccent.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 10.dp, bottom = 6.dp)
                )
            }

            // Bottom Radar Instrument Readout Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = when {
                            dropState.isTransferring -> dropState.transferStatus.ifBlank { "TRANSFERRING LOSSLESS STREAM..." }
                            mode == RicochetMode.RECEIVE_RADAR && dropState.isCatchingMode ->
                                "LISTENING ON ${dropState.myEndpoint.ifBlank { localWifiIp }}"
                            selectedPeer != null -> "TARGET LOCKED: ${selectedPeer.name.uppercase(Locale.US)} (${selectedPeer.ip})"
                            else -> "NO LAN PEER LOCKED • CLOUD DROP TICKET READY"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp
                        ),
                        color = primaryAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                    Text(
                        text = "LOCAL IP ${localWifiIp.ifBlank { "OFFLINE" }} • ${placedPeers.size} NEARBY PEER${if (placedPeers.size == 1) "" else "S"} DETECTED",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontSize = 9.sp
                        ),
                        color = RicochetInkSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }

                if (placedPeers.size > 1) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color(0xFF1A2642))
                            .border(1.4.dp, primaryAccent.copy(alpha = 0.65f), RoundedCornerShape(9.dp))
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                onCyclePeer()
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "NEXT PEER",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.5.sp
                            ),
                            color = primaryAccent,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color(0xFF1A2642))
                            .border(1.4.dp, RicochetSonarCyan.copy(alpha = 0.55f), RoundedCornerShape(9.dp))
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                onRescanRadar()
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "PING LAN",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.5.sp
                            ),
                            color = RicochetSonarCyan,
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
// SECTION 4: SEND BEAM — KINETIC FLICK-TO-LAUNCH DECK & 1-TAP PRIMARY CONTROLS
// =================================================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RicochetKineticLaunchCard(
    leadTrack: TrackEntity?,
    resolvedBatch: List<TrackEntity>,
    manifest: RicochetBundleManifest,
    selectedPeer: BounzeNearbyPeer?,
    dropState: BounzeDropState,
    palette: RicochetStudioPalette,
    tokens: OrngThemeTokens,
    onStartWifiBeam: () -> Unit,
    onStartInternetBeam: () -> Unit,
    onShareBounzePack: () -> Unit,
    onShareAudioAndLrc: () -> Unit
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val dragOffsetY = remember { Animatable(0f) }
    var crossedDetent by remember { mutableStateOf(false) }

    val canSend = resolvedBatch.isNotEmpty() && !dropState.isTransferring
    val pullRatio = ((-dragOffsetY.value) / 110f).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .offset { IntOffset(0, dragOffsetY.value.roundToInt()) }
            .pointerInput(leadTrack?.id, selectedPeer?.id, resolvedBatch.size, dropState.isTransferring) {
                detectVerticalDragGestures(
                    onVerticalDrag = { _, dragAmount ->
                        if (!dropState.isTransferring) {
                            scope.launch {
                                val next = (dragOffsetY.value + dragAmount).coerceIn(-210f, 28f)
                                dragOffsetY.snapTo(next)
                                if (next < -86f && !crossedDetent) {
                                    crossedDetent = true
                                    view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                                } else if (next >= -70f && crossedDetent) {
                                    crossedDetent = false
                                }
                            }
                        }
                    },
                    onDragEnd = {
                        val shouldLaunch = dragOffsetY.value < -86f
                        crossedDetent = false
                        scope.launch {
                            if (shouldLaunch && canSend) {
                                dragOffsetY.animateTo(-145f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium))
                                dragOffsetY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                                if (selectedPeer != null) onStartWifiBeam() else onStartInternetBeam()
                            } else {
                                dragOffsetY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                            }
                        }
                    },
                    onDragCancel = {
                        crossedDetent = false
                        scope.launch {
                            dragOffsetY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                        }
                    }
                )
            }
    ) {
        RicochetChassisPanel(
            palette = palette,
            containerColor = palette.panelBg,
            borderColor = if (pullRatio > 0.72f) RicochetPhosphorLime else palette.border,
            accentStripColor = if (dropState.isTransferring) RicochetPlasmaPink else RicochetPhosphorLime,
            contentPadding = PaddingValues(15.dp)
        ) {
            // Kinetic Swipe-Up Header Banner with animated thrust chevrons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(RicochetRadarWell)
                    .border(
                        width = 1.6.dp,
                        color = if (pullRatio > 0.72f) RicochetPhosphorLime else RicochetRadarBezel,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwipeUp,
                        contentDescription = null,
                        tint = if (pullRatio > 0.72f) RicochetPlasmaPink else RicochetPhosphorLime,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = when {
                            dropState.isTransferring -> "BEAM IN FLIGHT • ${(dropState.transferProgress * 100f).roundToInt()}%"
                            pullRatio > 0.72f -> "RELEASE TO LAUNCH BEAM!"
                            selectedPeer != null -> "FLICK UP TO WI-FI BEAM -> ${selectedPeer.name.uppercase(Locale.US)}"
                            else -> "FLICK UP TO LAUNCH LOSSLESS BEAM"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp
                        ),
                        color = if (pullRatio > 0.72f) RicochetPlasmaPink else RicochetPhosphorLime,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }

                // 3-chevron thrust meter canvas
                Canvas(modifier = Modifier.width(34.dp).height(14.dp)) {
                    for (i in 0 until 3) {
                        val lit = pullRatio >= (i + 1) * 0.28f || dropState.isTransferring
                        val x = 6f + i * 11f
                        val path = Path().apply {
                            moveTo(x - 4f, size.height * 0.75f)
                            lineTo(x, size.height * 0.22f)
                            lineTo(x + 4f, size.height * 0.75f)
                        }
                        drawPath(
                            path = path,
                            color = if (lit) RicochetPhosphorLime else RicochetInkSlate.copy(alpha = 0.35f),
                            style = Stroke(width = 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }
            }

            // Active Payload Hero Summary
            if (leadTrack != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    Box {
                        GenerativeAlbumCover(
                            track = leadTrack,
                            size = 74.dp,
                            cornerRadius = 15.dp,
                            showHiResBadge = false
                        )
                        if (resolvedBatch.size > 1) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .offset(x = 4.dp, y = 4.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(RicochetPhosphorLime)
                                    .border(1.8.dp, RicochetInkObsidian, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${resolvedBatch.size}x",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 10.sp
                                    ),
                                    color = RicochetInkObsidian
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (resolvedBatch.size == 1) leadTrack.title
                            else "${leadTrack.title} + ${resolvedBatch.size - 1} MORE",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                        Text(
                            text = "${leadTrack.artist} • ${leadTrack.album}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            RicochetLedPill(
                                label = "${manifest.primaryCodec} ${manifest.bitDepth}B/${formatSampleRateKhz(manifest.sampleRateHz)}",
                                dotColor = if (manifest.isLossless) RicochetEmerald else RicochetVuAmber,
                                bgColor = RicochetRadarWell,
                                textColor = RicochetInkSnow,
                                borderColor = RicochetRadarBezel,
                                tokens = tokens
                            )
                            RicochetLedPill(
                                label = formatBytesMb(manifest.totalPayloadBytes),
                                dotColor = RicochetSonarCyan,
                                bgColor = RicochetRadarWell,
                                textColor = RicochetInkSnow,
                                borderColor = RicochetRadarBezel,
                                tokens = tokens
                            )
                            if (manifest.hasSyncedTimestamps) {
                                RicochetLedPill(
                                    label = "LRC SYNC",
                                    dotColor = RicochetPlasmaPink,
                                    bgColor = RicochetRadarWell,
                                    textColor = RicochetInkSnow,
                                    borderColor = RicochetRadarBezel,
                                    tokens = tokens
                                )
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.panelRaisedBg)
                        .border(1.5.dp, palette.subtleBorder, RoundedCornerShape(14.dp))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AudioFile,
                            contentDescription = null,
                            tint = palette.inkMuted,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = "Select a local audio file below to inspect & beam",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Supports FLAC, WAV, ALAC, MP3 & M4A with full embedded tags, cover art, and synced .lrc",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Live Segmented Hardware Transfer Progress Meter (when transferring or after status update)
            if (dropState.isTransferring || dropState.transferStatus.isNotBlank()) {
                RicochetSegmentedLedBar(
                    progress = if (dropState.isTransferring) dropState.transferProgress else if (dropState.transferStatus.contains("BOUNCED", true) || dropState.transferStatus.contains("READY", true)) 1f else 0f,
                    activeColor = if (dropState.isTransferring) RicochetPlasmaPink else RicochetPhosphorLime,
                    statusLine = dropState.transferStatus,
                    speedLabel = if (dropState.lastSpeedMbps > 0f) formatSpeedMBps(dropState.lastSpeedMbps) else "",
                    tokens = tokens
                )
            }

            // 1-Tap Flagship Action Buttons: START WI-FI BEAM & SHARE .BOUNZEPACK FILE
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                RicochetMachinedButton(
                    onClick = {
                        if (selectedPeer != null) onStartWifiBeam() else onStartInternetBeam()
                    },
                    enabled = canSend,
                    containerColor = palette.sendAccent,
                    contentColor = palette.sendOnAccent,
                    borderColor = RicochetInkObsidian,
                    ledColor = if (selectedPeer != null) RicochetEmerald else RicochetPlasmaPink,
                    modifier = Modifier.weight(1.18f),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 13.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (selectedPeer != null) Icons.Rounded.WifiTethering else Icons.Rounded.RocketLaunch,
                            contentDescription = null,
                            tint = palette.sendOnAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = when {
                                dropState.isTransferring -> "BEAMING..."
                                selectedPeer != null -> "START WI-FI BEAM"
                                else -> "START WI-FI BEAM"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp
                            ),
                            color = palette.sendOnAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                    }
                }

                RicochetMachinedButton(
                    onClick = onShareBounzePack,
                    enabled = leadTrack != null && !dropState.isTransferring,
                    containerColor = palette.pinkAccent,
                    contentColor = RicochetInkObsidian,
                    borderColor = RicochetInkObsidian,
                    ledColor = RicochetVuAmber,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 13.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderZip,
                            contentDescription = null,
                            tint = RicochetInkObsidian,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "SHARE .BOUNZEPACK",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.5.sp
                            ),
                            color = RicochetInkObsidian,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                    }
                }
            }

            // Secondary Precision Share Actions (Any-Network Ticket + Dual Audio/LRC Share)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                RicochetMachinedButton(
                    onClick = onStartInternetBeam,
                    enabled = canSend,
                    containerColor = RicochetRadarRaised,
                    contentColor = RicochetSonarCyan,
                    borderColor = RicochetSonarCyan.copy(alpha = 0.65f),
                    modifier = Modifier.weight(1f),
                    cornerRadius = 12.dp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            tint = RicochetSonarCyan,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "CLOUD DROP TICKET",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp
                            ),
                            color = RicochetSonarCyan,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                RicochetMachinedButton(
                    onClick = onShareAudioAndLrc,
                    enabled = leadTrack != null && !dropState.isTransferring,
                    containerColor = RicochetRadarRaised,
                    contentColor = RicochetVuAmber,
                    borderColor = RicochetVuAmber.copy(alpha = 0.65f),
                    modifier = Modifier.weight(1f),
                    cornerRadius = 12.dp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            tint = RicochetVuAmber,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "SHARE AUDIO + .LRC",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp
                            ),
                            color = RicochetVuAmber,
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
private fun RicochetSegmentedLedBar(
    progress: Float,
    activeColor: Color,
    statusLine: String,
    speedLabel: String,
    tokens: OrngThemeTokens
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(RicochetRadarWell)
            .border(1.4.dp, RicochetRadarBezel, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = statusLine.ifBlank { "STANDBY" },
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 9.5.sp
                ),
                color = RicochetInkSnow,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                softWrap = false,
            )
            if (speedLabel.isNotBlank()) {
                Text(
                    text = speedLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.5.sp
                    ),
                    color = activeColor
                )
            }
        }
        Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
            val segments = 24
            val gap = 3.2f
            val segW = ((size.width - gap * (segments - 1)) / segments).coerceAtLeast(2f)
            val litCount = (progress.coerceIn(0f, 1f) * segments).roundToInt()
            for (i in 0 until segments) {
                val x = i * (segW + gap)
                val isLit = i < litCount
                val segColor = when {
                    !isLit -> Color(0xFF1D2945)
                    i >= (segments * 0.85f).toInt() -> RicochetPlasmaPink
                    i >= (segments * 0.60f).toInt() -> RicochetVuAmber
                    else -> activeColor
                }
                drawRoundRect(
                    color = segColor,
                    topLeft = Offset(x, 0f),
                    size = Size(segW, size.height),
                    cornerRadius = CornerRadius(2.5f, 2.5f)
                )
            }
        }
    }
}

// =================================================================================================
// SECTION 5: SEND BEAM — SCOPE SELECTOR & SEARCHABLE LIBRARY TRACK / ALBUM / CRATE PICKER
// =================================================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RicochetScopeAndLibrarySelector(
    beamScope: RicochetBeamScope,
    searchQuery: String,
    codecFilter: RicochetCodecFilter,
    shareableTracks: List<TrackEntity>,
    albumGroups: List<RicochetAlbumGroup>,
    selectedSingleTrackId: String?,
    selectedAlbumTitle: String,
    selectedCrateIds: Set<String>,
    resolvedBatchCount: Int,
    palette: RicochetStudioPalette,
    tokens: OrngThemeTokens,
    onSelectScope: (RicochetBeamScope) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectCodecFilter: (RicochetCodecFilter) -> Unit,
    onPickSingleTrack: (TrackEntity) -> Unit,
    onPickAlbum: (RicochetAlbumGroup) -> Unit,
    onToggleCrateTrack: (TrackEntity) -> Unit,
    onSelectAllCrate: (List<TrackEntity>) -> Unit,
    onClearCrate: () -> Unit
) {
    val view = LocalView.current
    var isExpanded by remember { mutableStateOf(true) }

    val filteredTracks = remember(shareableTracks, searchQuery, codecFilter) {
        val q = searchQuery.trim().lowercase(Locale.US)
        shareableTracks.filter { item ->
            val matchesQuery = q.isBlank() ||
                item.title.lowercase(Locale.US).contains(q) ||
                item.artist.lowercase(Locale.US).contains(q) ||
                item.album.lowercase(Locale.US).contains(q) ||
                item.codec.lowercase(Locale.US).contains(q)
            val matchesCodec = when (codecFilter) {
                RicochetCodecFilter.ALL -> true
                RicochetCodecFilter.LOSSLESS -> isLosslessCodec(item.codec)
                RicochetCodecFilter.HI_RES -> item.bitDepth > 16 || item.sampleRateHz > 48000
                RicochetCodecFilter.HAS_ART -> !item.artUri.isNullOrBlank()
            }
            matchesQuery && matchesCodec
        }
    }

    val filteredAlbums = remember(albumGroups, searchQuery, codecFilter) {
        val q = searchQuery.trim().lowercase(Locale.US)
        albumGroups.filter { grp ->
            val matchesQuery = q.isBlank() ||
                grp.albumTitle.lowercase(Locale.US).contains(q) ||
                grp.artistLabel.lowercase(Locale.US).contains(q) ||
                grp.tracks.any { it.title.lowercase(Locale.US).contains(q) }
            val matchesCodec = when (codecFilter) {
                RicochetCodecFilter.ALL -> true
                RicochetCodecFilter.LOSSLESS -> grp.hasLossless
                RicochetCodecFilter.HI_RES -> grp.hasHiRes
                RicochetCodecFilter.HAS_ART -> grp.tracks.any { !it.artUri.isNullOrBlank() }
            }
            matchesQuery && matchesCodec
        }
    }

    RicochetChassisPanel(
        palette = palette,
        accentStripColor = RicochetSonarCyan,
        contentPadding = PaddingValues(14.dp)
    ) {
        // Section Header with Collapse Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    isExpanded = !isExpanded
                },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.QueueMusic,
                    contentDescription = null,
                    tint = if (palette.isDark) RicochetSonarCyan else palette.ink,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "BEAM SCOPE & LIBRARY SELECTOR",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp
                        ),
                        color = palette.ink
                    )
                    Text(
                        text = "$resolvedBatchCount TRACK${if (resolvedBatchCount == 1) "" else "S"} STAGED • ${shareableTracks.size} LOCAL AVAILABLE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontSize = 9.5.sp
                        ),
                        color = palette.inkMuted
                    )
                }
            }
            RicochetLedPill(
                label = if (isExpanded) "HIDE" else "BROWSE",
                dotColor = RicochetSonarCyan,
                bgColor = RicochetRadarWell,
                textColor = RicochetInkSnow,
                borderColor = RicochetRadarBezel,
                tokens = tokens
            )
        }

        // 3-Way Hardware Scope Selector (Single Track | Full Album | Multi-Track Crate)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            RicochetBeamScope.entries.forEach { scopeOption ->
                val selected = beamScope == scopeOption
                val pillAccent = when (scopeOption) {
                    RicochetBeamScope.SINGLE_TRACK -> RicochetPhosphorLime
                    RicochetBeamScope.FULL_ALBUM -> RicochetSonarCyan
                    RicochetBeamScope.MULTI_CRATE -> RicochetPlasmaPink
                }
                val badgeNum = when (scopeOption) {
                    RicochetBeamScope.SINGLE_TRACK -> "1"
                    RicochetBeamScope.FULL_ALBUM -> "${albumGroups.firstOrNull { it.albumTitle.equals(selectedAlbumTitle, true) }?.tracks?.size ?: albumGroups.firstOrNull()?.tracks?.size ?: 0}"
                    RicochetBeamScope.MULTI_CRATE -> "${selectedCrateIds.size}"
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) pillAccent else palette.panelRaisedBg)
                        .border(
                            width = if (selected) 2.dp else 1.4.dp,
                            color = if (selected) RicochetInkObsidian else palette.subtleBorder,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onSelectScope(scopeOption)
                            isExpanded = true
                        }
                        .padding(vertical = 9.dp, horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = scopeOption.shortLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp
                            ),
                            color = if (selected) RicochetInkObsidian else palette.ink,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "$badgeNum TRK",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.5.sp
                            ),
                            color = if (selected) RicochetInkObsidian.copy(alpha = 0.78f) else palette.inkMuted,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = {
                        Text(
                            text = when (beamScope) {
                                RicochetBeamScope.FULL_ALBUM -> "Search albums or artists..."
                                else -> "Search tracks, artists, albums, FLAC..."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.fieldHint
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = palette.inkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = palette.inkMuted,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { onSearchQueryChange("") }
                            )
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = palette.fieldBg,
                        unfocusedContainerColor = palette.fieldBg,
                        focusedBorderColor = RicochetSonarCyan,
                        unfocusedBorderColor = palette.subtleBorder,
                        focusedTextColor = palette.fieldText,
                        unfocusedTextColor = palette.fieldText
                    )
                )

                // Codec Filter Chips + Multi-Crate Batch Utilities
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RicochetCodecFilter.entries.forEach { filt ->
                        val active = codecFilter == filt
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) RicochetSonarCyan else palette.panelRaisedBg)
                                .border(
                                    width = 1.4.dp,
                                    color = if (active) RicochetInkObsidian else palette.subtleBorder,
                                    shape = RoundedCornerShape(9.dp)
                                )
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    onSelectCodecFilter(filt)
                                }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = filt.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.5.sp
                                ),
                                color = if (active) RicochetInkObsidian else palette.ink
                            )
                        }
                    }

                    if (beamScope == RicochetBeamScope.MULTI_CRATE && filteredTracks.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(RicochetRadarWell)
                                .border(1.4.dp, RicochetPhosphorLime.copy(alpha = 0.7f), RoundedCornerShape(9.dp))
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    onSelectAllCrate(filteredTracks)
                                }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "ADD ALL (${filteredTracks.size})",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.5.sp
                                ),
                                color = RicochetPhosphorLime
                            )
                        }
                        if (selectedCrateIds.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(RicochetRadarWell)
                                    .border(1.4.dp, RicochetAlertRed.copy(alpha = 0.7f), RoundedCornerShape(9.dp))
                                    .clickable {
                                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                        onClearCrate()
                                    }
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "CLEAR",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 9.5.sp
                                    ),
                                    color = RicochetAlertRed,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Selector Viewport (Bounded height internal scroll for snappy UX)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 264.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    if (beamScope == RicochetBeamScope.FULL_ALBUM) {
                        if (filteredAlbums.isEmpty()) {
                            RicochetEmptySelectorNotice(
                                message = "No matching local albums found.",
                                palette = palette,
                                tokens = tokens
                            )
                        } else {
                            filteredAlbums.take(24).forEach { grp ->
                                val isPicked = grp.albumTitle.equals(selectedAlbumTitle, ignoreCase = true)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(if (isPicked) RicochetSonarCyan else palette.panelRaisedBg)
                                        .border(
                                            width = if (isPicked) 2.dp else 1.4.dp,
                                            color = if (isPicked) RicochetInkObsidian else palette.subtleBorder,
                                            shape = RoundedCornerShape(13.dp)
                                        )
                                        .clickable {
                                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                            onPickAlbum(grp)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    GenerativeAlbumCover(
                                        track = grp.leadTrack,
                                        size = 44.dp,
                                        cornerRadius = 10.dp
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = grp.albumTitle,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                            color = if (isPicked) RicochetInkObsidian else palette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            softWrap = false,
                                        )
                                        Text(
                                            text = "${grp.artistLabel} • ${grp.tracks.size} TRACKS • ${formatDurationMmSs(grp.totalDurationMs)}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontSize = 9.5.sp
                                            ),
                                            color = if (isPicked) RicochetInkObsidian.copy(alpha = 0.78f) else palette.inkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            softWrap = false,
                                        )
                                    }
                                    if (grp.hasHiRes || grp.hasLossless) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (isPicked) RicochetInkObsidian else RicochetRadarWell)
                                                .padding(horizontal = 6.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = if (grp.hasHiRes) "HI-RES" else "LOSSLESS",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 8.5.sp
                                                ),
                                                color = if (grp.hasHiRes) RicochetVuAmber else RicochetEmerald
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = if (isPicked) Icons.Rounded.CheckCircle else Icons.Rounded.Album,
                                        contentDescription = null,
                                        tint = if (isPicked) RicochetInkObsidian else palette.inkMuted,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        if (filteredTracks.isEmpty()) {
                            RicochetEmptySelectorNotice(
                                message = "No matching local audio tracks found.",
                                palette = palette,
                                tokens = tokens
                            )
                        } else {
                            filteredTracks.take(36).forEach { cand ->
                                val isPicked = if (beamScope == RicochetBeamScope.MULTI_CRATE) {
                                    cand.id in selectedCrateIds
                                } else {
                                    cand.id == selectedSingleTrackId
                                }
                                val activeBg = if (beamScope == RicochetBeamScope.MULTI_CRATE) RicochetPlasmaPink else RicochetPhosphorLime
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isPicked) activeBg else palette.panelRaisedBg)
                                        .border(
                                            width = if (isPicked) 2.dp else 1.3.dp,
                                            color = if (isPicked) RicochetInkObsidian else palette.subtleBorder,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                            if (beamScope == RicochetBeamScope.MULTI_CRATE) {
                                                onToggleCrateTrack(cand)
                                            } else {
                                                onPickSingleTrack(cand)
                                            }
                                        }
                                        .padding(horizontal = 9.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                                ) {
                                    GenerativeAlbumCover(
                                        track = cand,
                                        size = 38.dp,
                                        cornerRadius = 9.dp
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(1.dp)
                                    ) {
                                        Text(
                                            text = cand.title,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                            color = if (isPicked) RicochetInkObsidian else palette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            softWrap = false,
                                        )
                                        Text(
                                            text = "${cand.artist} • ${cand.codec.uppercase(Locale.US)} ${formatSampleRateKhz(cand.sampleRateHz)}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontSize = 9.sp
                                            ),
                                            color = if (isPicked) RicochetInkObsidian.copy(alpha = 0.78f) else palette.inkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            softWrap = false,
                                        )
                                    }
                                    Text(
                                        text = formatDurationMmSs(cand.durationMs),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.5.sp
                                        ),
                                        color = if (isPicked) RicochetInkObsidian else palette.inkMuted
                                    )
                                    Icon(
                                        imageVector = if (isPicked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (isPicked) RicochetInkObsidian else palette.inkMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RicochetEmptySelectorNotice(
    message: String,
    palette: RicochetStudioPalette,
    tokens: OrngThemeTokens
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.panelRaisedBg)
            .border(1.3.dp, palette.subtleBorder, RoundedCornerShape(12.dp))
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont),
            color = palette.inkMuted,
            textAlign = TextAlign.Center
        )
    }
}


// =================================================================================================
// SECTION 6: .BOUNZEPACK LOSSLESS BUNDLE INSPECTOR CARD + SHA-256 VERIFICATION BADGE
// =================================================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RicochetBundleInspectorCard(
    manifest: RicochetBundleManifest,
    leadTrack: TrackEntity?,
    palette: RicochetStudioPalette,
    tokens: OrngThemeTokens,
    onCopySha256: (String) -> Unit
) {
    val view = LocalView.current

    RicochetChassisPanel(
        palette = palette,
        accentStripColor = RicochetEmerald,
        contentPadding = PaddingValues(14.dp)
    ) {
        // Header with Verified Lossless / Hi-Res Seal
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderZip,
                    contentDescription = null,
                    tint = if (palette.isDark) RicochetEmerald else palette.ink,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = ".BOUNZEPACK LOSSLESS INSPECTOR",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp
                        ),
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                    Text(
                        text = "ZERO-REENCODE BNZD CONTAINER • BIT-EXACT PAYLOAD",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontSize = 9.sp
                        ),
                        color = palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }
            }
            RicochetLedPill(
                label = when {
                    manifest.isHiRes -> "HI-RES MASTER"
                    manifest.isLossless -> "LOSSLESS"
                    manifest.trackCount > 0 -> "ORIGINAL"
                    else -> "EMPTY"
                },
                dotColor = when {
                    manifest.isHiRes -> RicochetVuAmber
                    manifest.isLossless -> RicochetEmerald
                    else -> RicochetSonarCyan
                },
                bgColor = RicochetRadarWell,
                textColor = RicochetInkSnow,
                borderColor = if (manifest.isHiRes) RicochetVuAmber.copy(alpha = 0.7f) else RicochetEmerald.copy(alpha = 0.65f),
                tokens = tokens
            )
        }

        // 2x2 Precision Technical Telemetry Matrix
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RicochetInspectorMetricTile(
                icon = Icons.Rounded.GraphicEq,
                label = "AUDIO CODEC",
                primaryValue = "${manifest.primaryCodec} • ${manifest.bitDepth}-BIT",
                secondaryValue = "${formatSampleRateKhz(manifest.sampleRateHz)} • ${if (manifest.bitrateKbps > 0) "${manifest.bitrateKbps} kbps" else "${manifest.channels}CH"}",
                accent = RicochetPhosphorLime,
                tokens = tokens,
                modifier = Modifier.weight(1f)
            )
            RicochetInspectorMetricTile(
                icon = Icons.Rounded.Lyrics,
                label = "SYNCED .LRC",
                primaryValue = if (manifest.lrcLineCount > 0) "${manifest.lrcLineCount} LINES" else "NONE ATTACHED",
                secondaryValue = when {
                    manifest.hasSyncedTimestamps && manifest.hasTranslation -> "TIMED + TRANSLATED"
                    manifest.hasSyncedTimestamps -> "OFFSET ${manifest.lrcOffsetMs}ms"
                    manifest.lrcLineCount > 0 -> "PLAIN TEXT LRC"
                    else -> "AUTO-EMBED IF PRESENT"
                },
                accent = RicochetPlasmaPink,
                tokens = tokens,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RicochetInspectorMetricTile(
                icon = Icons.Rounded.Image,
                label = "ARTWORK & TAGS",
                primaryValue = if (manifest.hasCoverArt) "HD COVER EMBED" else "GENERATED ART",
                secondaryValue = "${manifest.tagFieldsPopulated}/${manifest.tagFieldsTotal} ID3/VORBIS TAGS",
                accent = RicochetVuAmber,
                tokens = tokens,
                modifier = Modifier.weight(1f)
            )
            RicochetInspectorMetricTile(
                icon = Icons.Rounded.Speed,
                label = "PAYLOAD SIZE",
                primaryValue = formatBytesMb(manifest.totalPayloadBytes),
                secondaryValue = if (manifest.estimatedLanMs > 0L) {
                    "EST LAN ~${String.format(Locale.US, "%.2fs", manifest.estimatedLanMs / 1000f)}"
                } else {
                    "0 TRACKS STAGED"
                },
                accent = RicochetSonarCyan,
                tokens = tokens,
                modifier = Modifier.weight(1f)
            )
        }

        // Proportional Payload Composition Bar Canvas
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(RicochetRadarWell)
                .border(1.3.dp, RicochetRadarBezel, RoundedCornerShape(12.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "BUNDLE PAYLOAD COMPOSITION",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.sp
                    ),
                    color = RicochetInkSlate,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${manifest.trackCount} TRACK${if (manifest.trackCount == 1) "" else "S"} • ${formatBytesMb(manifest.totalPayloadBytes)}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.sp
                    ),
                    color = RicochetInkSnow
                )
            }

            Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
                val total = manifest.totalPayloadBytes.coerceAtLeast(1L).toFloat()
                val audioFrac = (manifest.audioBytes / total).coerceIn(0.08f, 0.90f)
                val coverFrac = (manifest.coverBytesEstimate / total).coerceIn(0.04f, 0.25f)
                val lrcFrac = if (manifest.lrcBytes + manifest.translationBytes > 0L) 0.06f else 0.02f
                val sum = audioFrac + coverFrac + lrcFrac + 0.04f
                val wAudio = size.width * (audioFrac / sum)
                val wCover = size.width * (coverFrac / sum)
                val wLrc = size.width * (lrcFrac / sum)
                val wMeta = (size.width - wAudio - wCover - wLrc).coerceAtLeast(6f)
                val gap = 2.5f

                drawRoundRect(
                    color = RicochetPhosphorLime,
                    topLeft = Offset(0f, 0f),
                    size = Size((wAudio - gap).coerceAtLeast(2f), size.height),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    color = RicochetVuAmber,
                    topLeft = Offset(wAudio, 0f),
                    size = Size((wCover - gap).coerceAtLeast(2f), size.height),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    color = RicochetPlasmaPink,
                    topLeft = Offset(wAudio + wCover, 0f),
                    size = Size((wLrc - gap).coerceAtLeast(2f), size.height),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    color = RicochetSonarCyan,
                    topLeft = Offset(wAudio + wCover + wLrc, 0f),
                    size = Size(wMeta, size.height),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                RicochetMiniLegendDot("AUDIO ${formatBytesMb(manifest.audioBytes)}", RicochetPhosphorLime, tokens)
                RicochetMiniLegendDot("ART ${formatBytesMb(manifest.coverBytesEstimate)}", RicochetVuAmber, tokens)
                RicochetMiniLegendDot("LRC ${manifest.lrcBytes + manifest.translationBytes} B", RicochetPlasmaPink, tokens)
                RicochetMiniLegendDot("MANIFEST JSON", RicochetSonarCyan, tokens)
            }
        }

        // SHA-256 Cryptographic Verification Badge (tap to copy full digest)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(13.dp))
                .background(if (manifest.shaVerified) Color(0xFF0A241E) else RicochetRadarWell)
                .border(
                    width = 1.8.dp,
                    color = if (manifest.shaVerified) RicochetEmerald else RicochetRadarBezel,
                    shape = RoundedCornerShape(13.dp)
                )
                .clickable(enabled = manifest.sha256Full.isNotBlank()) {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onCopySha256(manifest.sha256Full)
                }
                .padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (manifest.shaVerified) RicochetEmerald else Color(0xFF28375A)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (manifest.shaVerified) Icons.Rounded.Lock else Icons.Rounded.Check,
                    contentDescription = null,
                    tint = RicochetInkObsidian,
                    modifier = Modifier.size(16.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (manifest.shaVerified) "SHA-256 INTEGRITY VERIFIED" else "SHA-256 STANDBY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 9.5.sp
                        ),
                        color = if (manifest.shaVerified) RicochetEmerald else RicochetInkSlate
                    )
                    if (leadTrack != null && leadTrack.isrc.isNotBlank()) {
                        Text(
                            text = "• ISRC ${leadTrack.isrc}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontSize = 8.5.sp
                            ),
                            color = RicochetInkSlate,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Text(
                    text = manifest.sha256Short,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.6.sp
                    ),
                    color = RicochetInkSnow,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }
            Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = "Copy SHA-256",
                tint = if (manifest.shaVerified) RicochetEmerald else RicochetInkSlate,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun RicochetInspectorMetricTile(
    icon: ImageVector,
    label: String,
    primaryValue: String,
    secondaryValue: String,
    accent: Color,
    tokens: OrngThemeTokens,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(13.dp))
            .background(RicochetRadarWell)
            .border(1.4.dp, RicochetRadarBezel, RoundedCornerShape(13.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 8.5.sp,
                    letterSpacing = 0.5.sp
                ),
                color = RicochetInkSlate,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = primaryValue,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 11.5.sp
            ),
            color = RicochetInkSnow,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
        )
        Text(
            text = secondaryValue,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontSize = 9.sp
            ),
            color = accent.copy(alpha = 0.9f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
        )
    }
}

@Composable
private fun RicochetMiniLegendDot(
    label: String,
    color: Color,
    tokens: OrngThemeTokens
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Canvas(modifier = Modifier.size(6.dp)) {
            drawCircle(color = color)
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 8.5.sp
            ),
            color = RicochetInkSlate
        )
    }
}

// =================================================================================================
// SECTION 7: CRISP CANVAS QR CODE TRANSFER CARD & CROSS-NETWORK DROP TICKET
// =================================================================================================

@Composable
private fun RicochetCanvasQrTransferCard(
    ticket: BounzeCloudDropTicket?,
    leadTrack: TrackEntity?,
    localWifiIp: String,
    isTransferring: Boolean,
    palette: RicochetStudioPalette,
    tokens: OrngThemeTokens,
    onGenerateCloudTicket: () -> Unit,
    onCopyCode: (String) -> Unit,
    onShareTicket: (BounzeCloudDropTicket) -> Unit
) {
    val view = LocalView.current
    var scanBeamY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                val dt = if (lastNanos == 0L) 0.016f
                else ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = nanos
                scanBeamY = (scanBeamY + dt * 0.55f) % 1f
            }
        }
    }

    val qrPayload = remember(ticket, leadTrack?.id, localWifiIp) {
        when {
            ticket != null -> ticket.shareLink.ifBlank { ticket.dropCode }
            leadTrack != null -> "bounze://ricochet?ip=${localWifiIp.ifBlank { "lan" }}&title=${Uri.encode(leadTrack.title.take(32))}&codec=${Uri.encode(leadTrack.codec)}"
            else -> "https://minjeuuu.github.io/BOUNZE/share.html?type=beam"
        }
    }
    val qrEncoded = remember(qrPayload) { RealBarcodeEncoder.encodeQrMatrix(qrPayload) }

    RicochetChassisPanel(
        palette = palette,
        containerColor = RicochetRadarPanel,
        borderColor = if (ticket != null) RicochetPhosphorLime else RicochetRadarBezel,
        accentStripColor = if (ticket != null) RicochetPhosphorLime else RicochetViolet,
        contentPadding = PaddingValues(14.dp)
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
                    imageVector = Icons.Rounded.QrCode2,
                    contentDescription = null,
                    tint = if (ticket != null) RicochetPhosphorLime else RicochetViolet,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (ticket != null) "ACTIVE DROP TICKET QR" else "OPTICAL QR TRANSFER CARD",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp
                    ),
                    color = RicochetInkSnow
                )
            }
            RicochetLedPill(
                label = if (ticket != null) "ANY NETWORK" else "SCAN READY",
                dotColor = if (ticket != null) RicochetPhosphorLime else RicochetViolet,
                bgColor = RicochetRadarAbyss,
                textColor = RicochetInkSnow,
                borderColor = RicochetRadarBezel,
                tokens = tokens
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Crisp High-Contrast Custom Canvas QR Matrix with Photoreal Optical Bezel
            Box(
                modifier = Modifier
                    .size(118.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(RicochetRadarAbyss)
                    .border(2.dp, if (ticket != null) RicochetPhosphorLime else RicochetSonarCyan, RoundedCornerShape(14.dp))
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val dim = qrEncoded.first
                    val matrix = qrEncoded.second
                    // Crisp white quiet-zone plate for 100% instant camera scan reliability
                    val plateInset = 4f
                    val plateSize = size.minDimension - plateInset * 2f
                    val plateOrigin = Offset((size.width - plateSize) * 0.5f, (size.height - plateSize) * 0.5f)
                    drawRoundRect(
                        color = Color.White,
                        topLeft = plateOrigin,
                        size = Size(plateSize, plateSize),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                    val quiet = 2
                    val totalModules = dim + quiet * 2
                    val cell = plateSize / totalModules.toFloat()
                    for (r in 0 until dim) {
                        for (c in 0 until dim) {
                            if (matrix[r * dim + c]) {
                                drawRect(
                                    color = Color(0xFF0A0D16),
                                    topLeft = Offset(
                                        plateOrigin.x + (c + quiet) * cell,
                                        plateOrigin.y + (r + quiet) * cell
                                    ),
                                    size = Size(cell + 0.35f, cell + 0.35f)
                                )
                            }
                        }
                    }

                    // Precision Optical Corner Alignment Reticles on the outer dark rim
                    val bracketLen = 12f
                    val bracketColor = if (ticket != null) RicochetPhosphorLime else RicochetSonarCyan
                    val bStroke = 2.4f
                    // Top-left
                    drawLine(bracketColor, Offset(1f, 1f), Offset(1f + bracketLen, 1f), bStroke, StrokeCap.Round)
                    drawLine(bracketColor, Offset(1f, 1f), Offset(1f, 1f + bracketLen), bStroke, StrokeCap.Round)
                    // Top-right
                    drawLine(bracketColor, Offset(size.width - 1f, 1f), Offset(size.width - 1f - bracketLen, 1f), bStroke, StrokeCap.Round)
                    drawLine(bracketColor, Offset(size.width - 1f, 1f), Offset(size.width - 1f, 1f + bracketLen), bStroke, StrokeCap.Round)
                    // Bottom-left
                    drawLine(bracketColor, Offset(1f, size.height - 1f), Offset(1f + bracketLen, size.height - 1f), bStroke, StrokeCap.Round)
                    drawLine(bracketColor, Offset(1f, size.height - 1f), Offset(1f, size.height - 1f - bracketLen), bStroke, StrokeCap.Round)
                    // Bottom-right
                    drawLine(bracketColor, Offset(size.width - 1f, size.height - 1f), Offset(size.width - 1f - bracketLen, size.height - 1f), bStroke, StrokeCap.Round)
                    drawLine(bracketColor, Offset(size.width - 1f, size.height - 1f), Offset(size.width - 1f, size.height - 1f - bracketLen), bStroke, StrokeCap.Round)

                    // Subtle translucent laser scan sweep across the outer rim only
                    val laserY = plateOrigin.y + plateSize * (0.5f - 0.5f * cos(scanBeamY * 2f * PI.toFloat()))
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                bracketColor.copy(alpha = 0.28f),
                                Color.Transparent
                            )
                        ),
                        start = Offset(plateOrigin.x, laserY),
                        end = Offset(plateOrigin.x + plateSize, laserY),
                        strokeWidth = 2.2f
                    )
                }
            }

            // Ticket Info & Actions
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                if (ticket != null) {
                    Text(
                        text = ticket.dropCode,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.2.sp
                        ),
                        color = RicochetPhosphorLime
                    )
                    Text(
                        text = "${ticket.title} • ${formatBytesMb(ticket.sizeBytes)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = RicochetInkSnow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                    Text(
                        text = "Scan QR or enter Drop Code in RECEIVE RADAR on any Wi-Fi, 4G, or 5G device.",
                        style = MaterialTheme.typography.labelSmall,
                        color = RicochetInkSlate
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(RicochetPhosphorLime)
                                .border(1.6.dp, RicochetInkObsidian, RoundedCornerShape(9.dp))
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    onCopyCode(ticket.dropCode)
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = RicochetInkObsidian, modifier = Modifier.size(13.dp))
                                Text(
                                    text = "COPY",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = RicochetInkObsidian
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(RicochetPlasmaPink)
                                .border(1.6.dp, RicochetInkObsidian, RoundedCornerShape(9.dp))
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    onShareTicket(ticket)
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, tint = RicochetInkObsidian, modifier = Modifier.size(13.dp))
                                Text(
                                    text = "SHARE",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = RicochetInkObsidian
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "CROSS-NETWORK QR RELAY",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = RicochetSonarCyan
                    )
                    Text(
                        text = "Mint an encrypted ephemeral Drop Ticket QR so any friend on 5G or another Wi-Fi can catch the complete lossless bundle.",
                        style = MaterialTheme.typography.labelSmall,
                        color = RicochetInkSlate
                    )
                    RicochetMachinedButton(
                        onClick = onGenerateCloudTicket,
                        enabled = leadTrack != null && !isTransferring,
                        containerColor = RicochetSonarCyan,
                        contentColor = RicochetInkObsidian,
                        borderColor = RicochetInkObsidian,
                        cornerRadius = 10.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, tint = RicochetInkObsidian, modifier = Modifier.size(15.dp))
                            Text(
                                text = if (isTransferring) "UPLOADING..." else "MINT DROP QR TICKET",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp
                                ),
                                color = RicochetInkObsidian
                            )
                        }
                    }
                }
            }
        }
    }
}

// =================================================================================================
// SECTION 8: RECEIVE RADAR — LIVE RECEIVER STATUS RING, SPEEDOMETER & BYTE PROGRESS METER
// =================================================================================================

@Composable
private fun RicochetReceiveTelemetryConsole(
    dropState: BounzeDropState,
    displayName: String,
    localWifiIp: String,
    catchCodeInput: String,
    liveSpeedMBps: Float,
    throughputHistory: List<Float>,
    palette: RicochetStudioPalette,
    tokens: OrngThemeTokens,
    onDisplayNameChange: (String) -> Unit,
    onApplyDisplayName: () -> Unit,
    onToggleCatchMode: () -> Unit,
    onCatchCodeChange: (String) -> Unit,
    onPasteDropCode: () -> Unit,
    onCatchByDropCode: () -> Unit
) {
    val view = LocalView.current
    var editingName by remember { mutableStateOf(false) }
    var ringPhase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                val dt = if (lastNanos == 0L) 0.016f
                else ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = nanos
                val rate = if (dropState.isTransferring) 2.2f else if (dropState.isCatchingMode) 0.9f else 0.25f
                ringPhase = (ringPhase + dt * rate) % (2f * PI.toFloat())
            }
        }
    }

    val ringAccent = when {
        dropState.isTransferring -> RicochetPlasmaPink
        dropState.isCatchingMode -> RicochetSonarCyan
        else -> RicochetVuAmber
    }

    // Card 1: Live Receiver Status Ring + Callsign & Arm Toggle
    RicochetChassisPanel(
        palette = palette,
        containerColor = RicochetRadarPanel,
        borderColor = if (dropState.isCatchingMode) RicochetSonarCyan else RicochetRadarBezel,
        accentStripColor = ringAccent,
        contentPadding = PaddingValues(15.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 60FPS Live Receiver Status Ring Canvas
            Box(
                modifier = Modifier.size(124.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width * 0.5f, size.height * 0.5f)
                    val outerR = size.minDimension * 0.46f
                    val innerR = size.minDimension * 0.34f

                    // Outer static bezel track
                    drawCircle(
                        color = Color(0xFF1D2945),
                        radius = outerR,
                        center = c,
                        style = Stroke(width = 6f)
                    )

                    // Counter-rotating segmented telemetry arcs
                    val degA = Math.toDegrees(ringPhase.toDouble()).toFloat()
                    for (seg in 0 until 4) {
                        drawArc(
                            color = ringAccent.copy(alpha = if (dropState.isCatchingMode || dropState.isTransferring) 0.88f else 0.35f),
                            startAngle = degA + seg * 90f,
                            sweepAngle = 52f,
                            useCenter = false,
                            topLeft = Offset(c.x - outerR, c.y - outerR),
                            size = Size(outerR * 2f, outerR * 2f),
                            style = Stroke(width = 4.2f, cap = StrokeCap.Round)
                        )
                    }

                    // Inner counter-rotating progress/status arc
                    val sweepProgress = if (dropState.isTransferring) {
                        360f * dropState.transferProgress.coerceIn(0.05f, 1f)
                    } else if (dropState.isCatchingMode) {
                        240f
                    } else {
                        90f
                    }
                    drawArc(
                        color = if (dropState.isTransferring) RicochetPhosphorLime else RicochetEmerald.copy(alpha = 0.72f),
                        startAngle = -degA * 1.4f - 90f,
                        sweepAngle = sweepProgress,
                        useCenter = false,
                        topLeft = Offset(c.x - innerR, c.y - innerR),
                        size = Size(innerR * 2f, innerR * 2f),
                        style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                    )

                    // Radial tick marks
                    for (t in 0 until 24) {
                        val rad = (t * 15.0 * PI / 180.0).toFloat()
                        val tickColor = if (t % 6 == 0) ringAccent.copy(alpha = 0.7f) else RicochetInkSlate.copy(alpha = 0.28f)
                        drawLine(
                            color = tickColor,
                            start = Offset(c.x + cos(rad) * (outerR + 3f), c.y + sin(rad) * (outerR + 3f)),
                            end = Offset(c.x + cos(rad) * (outerR + 7f), c.y + sin(rad) * (outerR + 7f)),
                            strokeWidth = if (t % 6 == 0) 2f else 1f
                        )
                    }
                }

                BounzeMascotCanvas(
                    mood = when {
                        dropState.lastCaughtTrackTitle.isNotBlank() -> BounzyMood.ROCKET_FILE_DELIVERY
                        dropState.isCatchingMode -> BounzyMood.BEAM_CATCH_DROP
                        else -> BounzyMood.BEAM_THROW_SEND
                    },
                    accentColor = Color(0xFFFFD84D),
                    secondaryColor = Color(0xFFFF4D9E),
                    stableBodyColor = true,
                    modifier = Modifier.size(64.dp)
                )
            }

            // Receiver Status Readout & Station Identity
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                RicochetLedPill(
                    label = when {
                        dropState.isTransferring -> "RECEIVING STREAM"
                        dropState.isCatchingMode -> "RX ARMED • LIVE"
                        else -> "RX STANDBY"
                    },
                    dotColor = ringAccent,
                    bgColor = RicochetRadarAbyss,
                    textColor = RicochetInkSnow,
                    borderColor = ringAccent.copy(alpha = 0.7f),
                    tokens = tokens
                )

                Text(
                    text = if (dropState.isCatchingMode) "VISIBLE AS ${displayName.uppercase(Locale.US)}"
                    else "ARM RADAR TO CATCH",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = RicochetInkSnow,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )

                Text(
                    text = "ENDPOINT: ${dropState.myEndpoint.ifBlank { "${localWifiIp.ifBlank { "WI-FI OFF" }}:AUTO" }}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp
                    ),
                    color = RicochetSonarCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(RicochetRadarRaised)
                            .border(1.3.dp, RicochetRadarBezel, RoundedCornerShape(8.dp))
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                editingName = !editingName
                            }
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = RicochetVuAmber, modifier = Modifier.size(13.dp))
                            Text(
                                text = if (editingName) "DONE" else "CALLSIGN",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.sp
                                ),
                                color = RicochetInkSnow
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (dropState.isCatchingMode) Color(0xFF341421) else RicochetPhosphorLime)
                            .border(
                                1.5.dp,
                                if (dropState.isCatchingMode) RicochetAlertRed else RicochetInkObsidian,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                                onToggleCatchMode()
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (dropState.isCatchingMode) "STOP RX" else "ARM RX",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.5.sp
                            ),
                            color = if (dropState.isCatchingMode) RicochetAlertRed else RicochetInkObsidian
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = editingName) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { onDisplayNameChange(it.take(20)) },
                    label = { Text("Receiver Callsign", color = RicochetInkSlate) },
                    singleLine = true,
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = RicochetRadarAbyss,
                        unfocusedContainerColor = RicochetRadarAbyss,
                        focusedBorderColor = RicochetSonarCyan,
                        unfocusedBorderColor = RicochetRadarBezel,
                        focusedTextColor = RicochetInkSnow,
                        unfocusedTextColor = RicochetInkSnow
                    )
                )
                RicochetMachinedButton(
                    onClick = {
                        editingName = false
                        onApplyDisplayName()
                    },
                    containerColor = RicochetSonarCyan,
                    contentColor = RicochetInkObsidian,
                    borderColor = RicochetInkObsidian,
                    cornerRadius = 11.dp,
                    modifier = Modifier.width(82.dp),
                    contentPadding = PaddingValues(vertical = 13.dp)
                ) {
                    Text(
                        text = "APPLY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = RicochetInkObsidian
                    )
                }
            }
        }

        // Live Transfer Speed (MB/s) Speedometer + Sparkline + Byte Progress Meter
        RicochetLiveSpeedAndByteMeter(
            dropState = dropState,
            liveSpeedMBps = liveSpeedMBps,
            throughputHistory = throughputHistory,
            tokens = tokens
        )
    }

    // Card 2: Cross-Network Drop Code Catcher (4G/5G/Remote Wi-Fi)
    RicochetChassisPanel(
        palette = palette,
        accentStripColor = RicochetSonarCyan,
        contentPadding = PaddingValues(14.dp)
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
                    imageVector = Icons.Rounded.Public,
                    contentDescription = null,
                    tint = if (palette.isDark) RicochetSonarCyan else palette.ink,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "CATCH BY DROP CODE (ANY NETWORK)",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = palette.ink
                    )
                    Text(
                        text = "Instant import into BOUNZE! Library with embedded tags, art & .lrc",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.inkMuted
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = catchCodeInput,
                onValueChange = { onCatchCodeChange(it.uppercase(Locale.US)) },
                placeholder = { Text("DROP-7K2MP", color = palette.fieldHint) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = palette.fieldBg,
                    unfocusedContainerColor = palette.fieldBg,
                    focusedBorderColor = RicochetSonarCyan,
                    unfocusedBorderColor = palette.subtleBorder,
                    focusedTextColor = palette.fieldText,
                    unfocusedTextColor = palette.fieldText
                )
            )
            RicochetMachinedButton(
                onClick = onPasteDropCode,
                containerColor = palette.panelRaisedBg,
                contentColor = palette.ink,
                borderColor = palette.border,
                cornerRadius = 12.dp,
                modifier = Modifier.width(78.dp),
                contentPadding = PaddingValues(vertical = 14.dp)
            ) {
                Text(
                    text = "PASTE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = palette.ink,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        RicochetMachinedButton(
            onClick = onCatchByDropCode,
            enabled = !dropState.isTransferring && catchCodeInput.trim().length >= 4,
            containerColor = palette.receiveAccent,
            contentColor = palette.receiveOnAccent,
            borderColor = RicochetInkObsidian,
            ledColor = RicochetEmerald,
            contentPadding = PaddingValues(vertical = 13.dp, horizontal = 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    tint = palette.receiveOnAccent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (dropState.isTransferring) "CATCHING & IMPORTING..." else "CATCH & IMPORT TO LIBRARY",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.5.sp
                    ),
                    color = palette.receiveOnAccent
                )
            }
        }
    }
}

@Composable
private fun RicochetLiveSpeedAndByteMeter(
    dropState: BounzeDropState,
    liveSpeedMBps: Float,
    throughputHistory: List<Float>,
    tokens: OrngThemeTokens
) {
    val displayedMBps = if (liveSpeedMBps > 0.01f) liveSpeedMBps else (dropState.lastSpeedMbps / 8f).coerceAtLeast(0f)
    val displayedMbps = displayedMBps * 8f
    val progress = if (dropState.isTransferring) dropState.transferProgress.coerceIn(0f, 1f)
    else if (dropState.lastCaughtTrackTitle.isNotBlank()) 1f else 0f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(RicochetRadarAbyss)
            .border(1.5.dp, RicochetRadarBezel, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Speedometer Gauge + Live MB/s Sparkline
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Analog/Digital Speedometer Arc (0..60 MB/s)
            Box(
                modifier = Modifier.size(92.dp, 68.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.86f
                    val r = size.width * 0.42f
                    // Track arc (180 degrees)
                    drawArc(
                        color = Color(0xFF1F2C4A),
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(cx - r, cy - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = 8f, cap = StrokeCap.Round)
                    )
                    val norm = (displayedMBps / 50f).coerceIn(0f, 1f)
                    if (norm > 0.01f) {
                        drawArc(
                            brush = Brush.horizontalGradient(
                                listOf(RicochetSonarCyan, RicochetPhosphorLime, RicochetPlasmaPink)
                            ),
                            startAngle = 180f,
                            sweepAngle = 180f * norm,
                            useCenter = false,
                            topLeft = Offset(cx - r, cy - r),
                            size = Size(r * 2f, r * 2f),
                            style = Stroke(width = 8f, cap = StrokeCap.Round)
                        )
                    }
                    // Precision speedometer needle
                    val needleRad = (PI + norm * PI).toFloat()
                    val tip = Offset(cx + cos(needleRad) * (r * 0.84f), cy + sin(needleRad) * (r * 0.84f))
                    drawLine(
                        color = Color.White,
                        start = Offset(cx, cy),
                        end = tip,
                        strokeWidth = 2.4f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(color = RicochetSonarCyan, radius = 4.5f, center = Offset(cx, cy))
                }
                Text(
                    text = String.format(Locale.US, "%.1f MB/s", displayedMBps),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp
                    ),
                    color = RicochetPhosphorLime
                )
            }

            // Rolling Throughput Sparkline Graph
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "THROUGHPUT METER",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 8.5.sp
                        ),
                        color = RicochetInkSlate
                    )
                    Text(
                        text = "${String.format(Locale.US, "%.0f", displayedMbps)} Mbps",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 9.sp
                        ),
                        color = RicochetSonarCyan
                    )
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF0A1222))
                        .border(1.dp, Color(0xFF1D2A46), RoundedCornerShape(8.dp))
                ) {
                    val samples = if (throughputHistory.size >= 2) throughputHistory else listOf(0f, 0f, 0f, 0f)
                    val maxVal = max(12f, samples.maxOrNull() ?: 12f)
                    val stepX = size.width / (samples.size - 1).coerceAtLeast(1)
                    val linePath = Path()
                    val fillPath = Path()

                    // Reference grid line
                    drawLine(
                        color = Color(0xFF1E2D4C),
                        start = Offset(0f, size.height * 0.5f),
                        end = Offset(size.width, size.height * 0.5f),
                        strokeWidth = 1f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
                    )

                    samples.forEachIndexed { idx, v ->
                        val x = idx * stepX
                        val y = size.height - 5f - ((v / maxVal).coerceIn(0f, 1f) * (size.height - 10f))
                        if (idx == 0) {
                            linePath.moveTo(x, y)
                            fillPath.moveTo(x, size.height)
                            fillPath.lineTo(x, y)
                        } else {
                            linePath.lineTo(x, y)
                            fillPath.lineTo(x, y)
                        }
                    }
                    fillPath.lineTo(size.width, size.height)
                    fillPath.close()

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            listOf(RicochetSonarCyan.copy(alpha = 0.34f), Color.Transparent)
                        )
                    )
                    drawPath(
                        path = linePath,
                        color = RicochetSonarCyan,
                        style = Stroke(width = 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
        }

        // Byte Progress Meter + 5-Stage BNZD Pipeline Readout
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dropState.transferStatus.ifBlank {
                        if (dropState.isCatchingMode) "AWAITING INCOMING BNZD STREAM..." else "RECEIVER IDLE"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.5.sp
                    ),
                    color = RicochetInkSnow,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    softWrap = false,
                )
                Text(
                    text = "${(progress * 100f).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp
                    ),
                    color = RicochetPhosphorLime
                )
            }

            // Precision Byte Progress Bar Canvas
            Canvas(modifier = Modifier.fillMaxWidth().height(11.dp)) {
                val segs = 28
                val gap = 2.6f
                val sw = ((size.width - gap * (segs - 1)) / segs).coerceAtLeast(2f)
                val lit = (progress * segs).roundToInt()
                for (i in 0 until segs) {
                    val x = i * (sw + gap)
                    val isLit = i < lit
                    val col = when {
                        !isLit -> Color(0xFF19243D)
                        i >= 23 -> RicochetEmerald
                        i >= 16 -> RicochetPhosphorLime
                        else -> RicochetSonarCyan
                    }
                    drawRoundRect(
                        color = col,
                        topLeft = Offset(x, 0f),
                        size = Size(sw, size.height),
                        cornerRadius = CornerRadius(2.5f, 2.5f)
                    )
                }
            }

            // 5-Stage BNZD Stream Verification Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val stages = listOf(
                    "SYNC" to 0.05f,
                    "TAGS" to 0.16f,
                    "LRC" to 0.30f,
                    "AUDIO" to 0.55f,
                    "IMPORT" to 0.99f
                )
                stages.forEach { (stageName, thresh) ->
                    val done = progress >= thresh
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Canvas(modifier = Modifier.size(6.dp)) {
                            drawCircle(color = if (done) RicochetEmerald else Color(0xFF2D3C5E))
                        }
                        Text(
                            text = stageName,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 8.5.sp
                            ),
                            color = if (done) RicochetEmerald else RicochetInkSlate.copy(alpha = 0.65f)
                        )
                    }
                }
            }
        }
    }
}


// =================================================================================================
// SECTION 9: DISCOVERED NEARBY SENDERS / PEERS DECK & INSTANT LIBRARY IMPORT VAULT
// =================================================================================================

@Composable
private fun RicochetDiscoveredPeersDeck(
    mode: RicochetMode,
    peers: List<BounzeNearbyPeer>,
    selectedPeer: BounzeNearbyPeer?,
    isTransferring: Boolean,
    isCatchingMode: Boolean,
    palette: RicochetStudioPalette,
    tokens: OrngThemeTokens,
    onSelectPeer: (BounzeNearbyPeer) -> Unit,
    onBeamToPeer: (BounzeNearbyPeer) -> Unit,
    onConnectReceiveFromPeer: (BounzeNearbyPeer) -> Unit,
    onManualEndpointBeam: (String, Int) -> Unit,
    onRescan: () -> Unit
) {
    val view = LocalView.current
    var showManualLan by remember { mutableStateOf(false) }
    var manualEndpointInput by remember { mutableStateOf("") }
    val nowMs = remember(peers) { System.currentTimeMillis() }

    RicochetChassisPanel(
        palette = palette,
        accentStripColor = if (mode == RicochetMode.SEND_BEAM) RicochetPhosphorLime else RicochetSonarCyan,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WifiTethering,
                    contentDescription = null,
                    tint = if (mode == RicochetMode.SEND_BEAM) {
                        if (palette.isDark) RicochetPhosphorLime else palette.ink
                    } else {
                        if (palette.isDark) RicochetSonarCyan else palette.ink
                    },
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = if (mode == RicochetMode.SEND_BEAM) "DISCOVERED NEARBY RECEIVERS"
                        else "DISCOVERED NEARBY SENDERS & PEERS",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.4.sp
                        ),
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                    Text(
                        text = if (peers.isEmpty()) "Listening on Wi-Fi / Hotspot NSD + UDP 49188"
                        else "${peers.size} ACTIVE DEVICE${if (peers.size == 1) "" else "S"} ON LOCAL SUBNET",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }
            }

            if (mode == RicochetMode.SEND_BEAM) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(palette.panelRaisedBg)
                        .border(1.4.dp, palette.subtleBorder, RoundedCornerShape(9.dp))
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            showManualLan = !showManualLan
                        }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (showManualLan) "HIDE IP" else "DIRECT IP",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 9.sp
                        ),
                        color = palette.ink
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(RicochetRadarWell)
                        .border(1.4.dp, RicochetSonarCyan.copy(alpha = 0.6f), RoundedCornerShape(9.dp))
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onRescan()
                        }
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "SCAN",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 9.sp
                        ),
                        color = RicochetSonarCyan,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Manual Direct LAN IP:Port Drawer (for restricted Wi-Fi / router multicast isolation)
        AnimatedVisibility(visible = showManualLan && mode == RicochetMode.SEND_BEAM) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = manualEndpointInput,
                    onValueChange = { manualEndpointInput = it.trim() },
                    placeholder = { Text("192.168.1.42:51234", color = palette.fieldHint) },
                    singleLine = true,
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = palette.fieldBg,
                        unfocusedContainerColor = palette.fieldBg,
                        focusedBorderColor = RicochetPhosphorLime,
                        unfocusedBorderColor = palette.subtleBorder,
                        focusedTextColor = palette.fieldText,
                        unfocusedTextColor = palette.fieldText
                    )
                )
                RicochetMachinedButton(
                    onClick = {
                        val parts = manualEndpointInput.split(":")
                        val ip = parts.getOrNull(0)?.trim().orEmpty()
                        val port = parts.getOrNull(1)?.trim()?.toIntOrNull() ?: 0
                        if (ip.isNotBlank() && port in 1..65535) {
                            onManualEndpointBeam(ip, port)
                        }
                    },
                    enabled = !isTransferring && manualEndpointInput.contains(":"),
                    containerColor = RicochetPhosphorLime,
                    contentColor = RicochetInkObsidian,
                    borderColor = RicochetInkObsidian,
                    cornerRadius = 11.dp,
                    modifier = Modifier.width(86.dp),
                    contentPadding = PaddingValues(vertical = 13.dp)
                ) {
                    Text(
                        text = "BEAM IP",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = RicochetInkObsidian
                    )
                }
            }
        }

        if (peers.isEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(13.dp))
                    .background(RicochetRadarWell)
                    .border(1.4.dp, RicochetRadarBezel, RoundedCornerShape(13.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF15223B))
                        .border(1.4.dp, RicochetSonarCyan.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Radar,
                        contentDescription = null,
                        tint = RicochetSonarCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (mode == RicochetMode.SEND_BEAM) "AWAITING NEARBY CATCHERS ON WI-FI"
                        else "SCANNING FOR NEARBY BOUNZE! DEVICES",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp
                        ),
                        color = RicochetInkSnow
                    )
                    Text(
                        text = if (mode == RicochetMode.SEND_BEAM) {
                            "Have your friend open Ricochet -> RECEIVE RADAR on the same Wi-Fi/Hotspot, or tap MINT DROP QR TICKET to beam across any network."
                        } else {
                            "Keep RECEIVE RADAR armed so nearby senders see your device instantly on their sonar stage, or enter a Drop Code above."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = RicochetInkSlate
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                peers.forEach { peer ->
                    val isSelected = selectedPeer?.id == peer.id
                    val ageSec = ((nowMs - peer.lastSeenMs).coerceAtLeast(0L) / 1000f)
                    val signalBars = when {
                        ageSec <= 2.5f -> 3
                        ageSec <= 5.5f -> 2
                        else -> 1
                    }
                    val cardAccent = if (mode == RicochetMode.SEND_BEAM) RicochetPhosphorLime else RicochetSonarCyan

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) Color(0xFF17253F) else RicochetRadarWell)
                            .border(
                                width = if (isSelected) 2.dp else 1.4.dp,
                                color = if (isSelected) cardAccent else RicochetRadarBezel,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                onSelectPeer(peer)
                            }
                            .padding(horizontal = 11.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BounzeMascotCanvas(
                            mood = runCatching { BounzyMood.valueOf(peer.moodKey) }
                                .getOrDefault(BounzyMood.BEAM_CATCH_DROP),
                            accentColor = Color(0xFFFFD84D),
                            secondaryColor = Color(0xFFFF4D9E),
                            stableBodyColor = true,
                            modifier = Modifier.size(36.dp)
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = peer.name,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                    color = RicochetInkSnow,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false,
                                )
                                // 3-Bar Canvas Signal Strength Indicator
                                Canvas(modifier = Modifier.size(16.dp, 12.dp)) {
                                    for (b in 0 until 3) {
                                        val h = size.height * (0.4f + b * 0.3f)
                                        val lit = b < signalBars
                                        drawRoundRect(
                                            color = if (lit) cardAccent else Color(0xFF2B3A5C),
                                            topLeft = Offset(b * 5.2f, size.height - h),
                                            size = Size(3.6f, h),
                                            cornerRadius = CornerRadius(1.5f, 1.5f)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${peer.ip}:${peer.port} • ${if (ageSec < 2f) "LIVE SIGNAL" else "${ageSec.roundToInt()}s AGO"}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontSize = 9.sp
                                ),
                                color = RicochetInkSlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                        }

                        // 1-Tap Action Button per Mode
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(cardAccent)
                                .border(1.6.dp, RicochetInkObsidian, RoundedCornerShape(10.dp))
                                .clickable(enabled = !isTransferring) {
                                    view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                                    if (mode == RicochetMode.SEND_BEAM) {
                                        onBeamToPeer(peer)
                                    } else {
                                        onConnectReceiveFromPeer(peer)
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = if (mode == RicochetMode.SEND_BEAM) {
                                    if (isSelected) "BEAM NOW" else "BEAM"
                                } else {
                                    if (isSelected && isCatchingMode) "LINKED RX" else "CONNECT"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.5.sp
                                ),
                                color = RicochetInkObsidian
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RicochetSessionVaultLedger(
    entries: List<RicochetSessionEntry>,
    palette: RicochetStudioPalette,
    tokens: OrngThemeTokens
) {
    if (entries.isEmpty()) return

    RicochetChassisPanel(
        palette = palette,
        accentStripColor = RicochetEmerald,
        contentPadding = PaddingValues(14.dp)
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
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = RicochetEmerald,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "SESSION TRANSFER & LIBRARY IMPORT LOG",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = palette.ink
                )
            }
            RicochetLedPill(
                label = "${entries.size} DONE",
                dotColor = RicochetEmerald,
                bgColor = RicochetRadarWell,
                textColor = RicochetInkSnow,
                borderColor = RicochetEmerald.copy(alpha = 0.6f),
                tokens = tokens
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            entries.take(8).forEach { entry ->
                val isRx = entry.direction == "RX"
                val badgeAccent = if (isRx) RicochetEmerald else RicochetPhosphorLime
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(RicochetRadarWell)
                        .border(1.4.dp, badgeAccent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(badgeAccent)
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isRx) "IMPORTED" else "BEAMED",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 8.5.sp
                            ),
                            color = RicochetInkObsidian
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = entry.title,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                            color = RicochetInkSnow,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                        Text(
                            text = "${entry.artist} • ${entry.transportLabel} • ${entry.codecBadge}${if (entry.hasLrc) " • LRC" else ""}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontSize = 9.sp
                            ),
                            color = RicochetInkSlate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        if (entry.speedMBps > 0.01f) {
                            Text(
                                text = String.format(Locale.US, "%.1f MB/s", entry.speedMBps),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.5.sp
                                ),
                                color = badgeAccent
                            )
                        }
                        Text(
                            text = entry.timestampLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontSize = 8.5.sp
                            ),
                            color = RicochetInkSlate
                        )
                    }
                }
            }
        }
    }
}

// =================================================================================================
// SECTION 10: PUBLIC ENTRY COMPOSABLE — BounzeRedesignedRicochetScreen
// =================================================================================================

@Composable
fun BounzeRedesignedRicochetScreen(
    track: TrackEntity?,
    allTracks: List<TrackEntity> = emptyList(),
    lrcText: String,
    translationText: String,
    lrcOffsetMs: Long,
    defaultDisplayName: String,
    onImportedTrack: (ImportedBounzePack) -> Unit,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val palette = rememberRicochetPalette(tokens)
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val dropState by BounzeFastThrowEngine.state.collectAsState()

    val shareableLibraryTracks = remember(allTracks, track) {
        (listOfNotNull(track) + allTracks)
            .distinctBy { it.id }
            .filter { LocalTrackLrcSharer.isLocalShareableTrack(it) }
    }
    val albumGroups = remember(shareableLibraryTracks) {
        buildAlbumGroups(shareableLibraryTracks)
    }

    var activeMode by remember {
        mutableStateOf(
            if (track != null && LocalTrackLrcSharer.isLocalShareableTrack(track)) {
                RicochetMode.SEND_BEAM
            } else if (shareableLibraryTracks.isNotEmpty()) {
                RicochetMode.SEND_BEAM
            } else {
                RicochetMode.RECEIVE_RADAR
            }
        )
    }
    var beamScope by remember { mutableStateOf(RicochetBeamScope.SINGLE_TRACK) }
    var searchQuery by remember { mutableStateOf("") }
    var codecFilter by remember { mutableStateOf(RicochetCodecFilter.ALL) }

    var selectedSingleTrackId by remember(track?.id) {
        mutableStateOf(
            track?.takeIf { LocalTrackLrcSharer.isLocalShareableTrack(it) }?.id
                ?: shareableLibraryTracks.firstOrNull()?.id
        )
    }
    var selectedAlbumTitle by remember(track?.album) {
        mutableStateOf(
            track?.album?.trim()?.takeIf { it.isNotBlank() }
                ?: albumGroups.firstOrNull()?.albumTitle.orEmpty()
        )
    }
    var selectedCrateIds by remember(track?.id) {
        mutableStateOf(
            listOfNotNull(selectedSingleTrackId).toSet()
        )
    }

    var selectedPeer by remember { mutableStateOf<BounzeNearbyPeer?>(null) }
    var displayName by remember { mutableStateOf(defaultDisplayName.ifBlank { "Bounzer" }) }
    var catchCodeInput by remember { mutableStateOf("") }
    var beamBurstTrigger by remember { mutableIntStateOf(0) }
    var localWifiIp by remember { mutableStateOf("") }

    // Live throughput telemetry state for speedometer & sparkline
    var liveSpeedMBps by remember { mutableFloatStateOf(0f) }
    val throughputHistory = remember { mutableStateListOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f) }
    val sessionLedger = remember { mutableStateListOf<RicochetSessionEntry>() }

    // Resolve staged payload batch according to active scope
    val resolvedBeamBatch: List<TrackEntity> = remember(
        beamScope,
        selectedSingleTrackId,
        selectedAlbumTitle,
        selectedCrateIds,
        shareableLibraryTracks,
        albumGroups
    ) {
        when (beamScope) {
            RicochetBeamScope.SINGLE_TRACK -> {
                val found = shareableLibraryTracks.firstOrNull { it.id == selectedSingleTrackId }
                    ?: shareableLibraryTracks.firstOrNull()
                listOfNotNull(found)
            }
            RicochetBeamScope.FULL_ALBUM -> {
                val grp = albumGroups.firstOrNull { it.albumTitle.equals(selectedAlbumTitle, ignoreCase = true) }
                    ?: albumGroups.firstOrNull()
                grp?.tracks.orEmpty()
            }
            RicochetBeamScope.MULTI_CRATE -> {
                shareableLibraryTracks.filter { it.id in selectedCrateIds }
            }
        }
    }

    val leadTrack: TrackEntity? = remember(resolvedBeamBatch, selectedSingleTrackId, track) {
        resolvedBeamBatch.firstOrNull { it.id == track?.id }
            ?: resolvedBeamBatch.firstOrNull { it.id == selectedSingleTrackId }
            ?: resolvedBeamBatch.firstOrNull()
    }

    // Effective LRC only binds to the primary player track unless empty
    val effectiveLrcForLead = remember(leadTrack?.id, track?.id, lrcText) {
        if (leadTrack != null && leadTrack.id == track?.id) lrcText else ""
    }
    val effectiveTransForLead = remember(leadTrack?.id, track?.id, translationText) {
        if (leadTrack != null && leadTrack.id == track?.id) translationText else ""
    }

    // Async lossless bundle manifest + real SHA-256 verification
    var bundleManifest by remember {
        mutableStateOf(
            RicochetBundleManifest(
                trackCount = 0,
                primaryCodec = "NONE",
                bitDepth = 16,
                sampleRateHz = 44100,
                bitrateKbps = 0,
                channels = 2,
                isLossless = false,
                isHiRes = false,
                audioBytes = 0L,
                coverBytesEstimate = 0L,
                lrcBytes = 0L,
                translationBytes = 0L,
                totalPayloadBytes = 0L,
                lrcLineCount = 0,
                hasSyncedTimestamps = false,
                hasTranslation = false,
                hasCoverArt = false,
                lrcOffsetMs = lrcOffsetMs,
                tagFieldsPopulated = 0,
                tagFieldsTotal = 8,
                sha256Full = "",
                sha256Short = "COMPUTING SHA-256...",
                shaVerified = false,
                estimatedLanMs = 0L
            )
        )
    }

    LaunchedEffect(resolvedBeamBatch, effectiveLrcForLead, effectiveTransForLead, lrcOffsetMs) {
        bundleManifest = buildRicochetBundleManifest(
            context = context,
            batch = resolvedBeamBatch,
            primaryTrackId = track?.id,
            lrcText = effectiveLrcForLead,
            translationText = effectiveTransForLead,
            lrcOffsetMs = lrcOffsetMs
        )
    }

    // Track real-time transfer throughput history for speedometer + sparkline
    LaunchedEffect(dropState.transferProgress, dropState.isTransferring, dropState.lastSpeedMbps) {
        val sampleMBps = when {
            dropState.lastSpeedMbps > 0f && !dropState.isTransferring -> (dropState.lastSpeedMbps / 8f).coerceIn(0f, 120f)
            dropState.isTransferring -> {
                val base = if (dropState.lastSpeedMbps > 0f) dropState.lastSpeedMbps / 8f else 24f
                val wave = (0.72f + 0.28f * sin(dropState.transferProgress * PI.toFloat() * 5f))
                (base * wave).coerceIn(2.5f, 85f)
            }
            else -> 0f
        }
        liveSpeedMBps = sampleMBps
        if (dropState.isTransferring || sampleMBps > 0.1f) {
            throughputHistory.add(sampleMBps)
            while (throughputHistory.size > 18) {
                throughputHistory.removeAt(0)
            }
        }
    }

    // Engine lifecycle & instant library import wiring
    LaunchedEffect(Unit) {
        localWifiIp = withContext(Dispatchers.IO) { BounzePartyEngine.getLocalWifiIp() }
        BounzeFastThrowEngine.setOnTrackCaught { pack ->
            onImportedTrack(pack)
            beamBurstTrigger++
            val mbps = BounzeFastThrowEngine.state.value.lastSpeedMbps
            sessionLedger.add(
                0,
                RicochetSessionEntry(
                    id = "rx_${System.currentTimeMillis()}",
                    direction = "RX",
                    title = pack.title,
                    artist = pack.artist,
                    codecBadge = "IMPORTED",
                    speedMBps = (mbps / 8f).coerceAtLeast(0f),
                    hasLrc = pack.lrcText.isNotBlank(),
                    shaShort = "VERIFIED",
                    timestampLabel = nowTimestampShort(),
                    transportLabel = "LIBRARY SAVED"
                )
            )
            onShowToast("BOUNZE CAUGHT! Saved ${pack.title} + tags + synced LRC to Library!")
        }
        BounzeFastThrowEngine.startNearbyRadar(context, displayName)
    }

    LaunchedEffect(activeMode) {
        if (activeMode == RicochetMode.RECEIVE_RADAR && !dropState.isCatchingMode) {
            BounzeFastThrowEngine.startCatchMode(context, displayName)
        } else if (activeMode == RicochetMode.SEND_BEAM && dropState.isCatchingMode) {
            BounzeFastThrowEngine.stopCatchMode()
        }
    }

    LaunchedEffect(dropState.nearbyPeers) {
        if (selectedPeer != null && dropState.nearbyPeers.none { it.id == selectedPeer?.id }) {
            selectedPeer = dropState.nearbyPeers.firstOrNull()
        } else if (selectedPeer == null && dropState.nearbyPeers.isNotEmpty()) {
            selectedPeer = dropState.nearbyPeers.first()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            BounzeFastThrowEngine.setOnTrackCaught(null)
            BounzeFastThrowEngine.stopAll()
        }
    }

    // Core beam & share actions
    fun launchWifiBeamToEndpoint(targetIp: String, targetPort: Int, targetLabel: String) {
        if (dropState.isTransferring) return
        val batch = resolvedBeamBatch.filter { LocalTrackLrcSharer.isLocalShareableTrack(it) }
        if (batch.isEmpty()) {
            onShowToast("Pick at least one local audio file to beam!")
            return
        }
        scope.launch {
            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            beamBurstTrigger++
            var sentCount = 0
            var lastErr: String? = null
            for (item in batch) {
                val isPrimary = item.id == track?.id
                val res = BounzeFastThrowEngine.throwTrackToEndpoint(
                    context = context,
                    targetIp = targetIp,
                    targetPort = targetPort,
                    track = item,
                    lrcText = if (isPrimary) lrcText else "",
                    translationText = if (isPrimary) translationText else "",
                    offsetMs = if (isPrimary) lrcOffsetMs else 0L
                )
                res.onSuccess {
                    sentCount++
                    val speedMB = (BounzeFastThrowEngine.state.value.lastSpeedMbps / 8f).coerceAtLeast(0f)
                    sessionLedger.add(
                        0,
                        RicochetSessionEntry(
                            id = "tx_${System.currentTimeMillis()}_${item.id}",
                            direction = "TX",
                            title = item.title,
                            artist = item.artist,
                            codecBadge = item.codec.uppercase(Locale.US),
                            speedMBps = speedMB,
                            hasLrc = isPrimary && lrcText.isNotBlank(),
                            shaShort = bundleManifest.sha256Short.take(8),
                            timestampLabel = nowTimestampShort(),
                            transportLabel = "WI-FI -> $targetLabel"
                        )
                    )
                }.onFailure { lastErr = it.message }
            }
            if (sentCount > 0) {
                beamBurstTrigger++
                onShowToast(
                    if (sentCount == 1) "Beamed ${batch.first().title} to $targetLabel!"
                    else "Beamed $sentCount/${batch.size} lossless tracks to $targetLabel!"
                )
            } else {
                onShowToast(lastErr ?: "Could not reach peer on Wi-Fi")
            }
        }
    }

    fun launchInternetBeam() {
        if (dropState.isTransferring) return
        val batch = resolvedBeamBatch.filter { LocalTrackLrcSharer.isLocalShareableTrack(it) }
        if (batch.isEmpty()) {
            onShowToast("Pick a local audio file first!")
            return
        }
        scope.launch {
            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            beamBurstTrigger++
            var sentCount = 0
            var lastCode = ""
            var lastErr: String? = null
            for (item in batch) {
                val isPrimary = item.id == track?.id
                val res = BounzeFastThrowEngine.throwTrackOverInternet(
                    context = context,
                    track = item,
                    lrcText = if (isPrimary) lrcText else "",
                    translationText = if (isPrimary) translationText else "",
                    offsetMs = if (isPrimary) lrcOffsetMs else 0L
                )
                res.onSuccess { ticket ->
                    sentCount++
                    lastCode = ticket.dropCode
                    sessionLedger.add(
                        0,
                        RicochetSessionEntry(
                            id = "cloud_${System.currentTimeMillis()}_${item.id}",
                            direction = "TX",
                            title = item.title,
                            artist = item.artist,
                            codecBadge = item.codec.uppercase(Locale.US),
                            speedMBps = 0f,
                            hasLrc = isPrimary && lrcText.isNotBlank(),
                            shaShort = ticket.dropCode,
                            timestampLabel = nowTimestampShort(),
                            transportLabel = "QR ${ticket.dropCode}"
                        )
                    )
                }.onFailure { lastErr = it.message }
            }
            if (sentCount > 0) {
                beamBurstTrigger++
                onShowToast(
                    if (sentCount == 1) "Drop QR ready anywhere! Code: $lastCode"
                    else "Uploaded $sentCount tracks! Latest Drop Code: $lastCode"
                )
            } else {
                onShowToast(lastErr ?: "Cross-network upload failed")
            }
        }
    }

    fun copyToClipboard(label: String, text: String, toastMsg: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
        onShowToast(toastMsg)
    }

    BackHandler(enabled = true) { onDismiss() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.pageBg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 960.dp)
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            // 1. Pinned Top Hardware Studio Bar
            RicochetTopStudioBar(
                palette = palette,
                tokens = tokens,
                peerCount = dropState.nearbyPeers.size,
                isCatchingMode = dropState.isCatchingMode,
                isTransferring = dropState.isTransferring,
                onRefreshRadar = {
                    scope.launch {
                        localWifiIp = withContext(Dispatchers.IO) { BounzePartyEngine.getLocalWifiIp() }
                        BounzeFastThrowEngine.startNearbyRadar(context, displayName)
                        if (activeMode == RicochetMode.RECEIVE_RADAR && !dropState.isCatchingMode) {
                            BounzeFastThrowEngine.startCatchMode(context, displayName)
                        }
                        onShowToast("Sonar ping sent on local Wi-Fi!")
                    }
                },
                onDismiss = onDismiss
            )

            // 2. Clean Top Mode Switcher: SEND BEAM vs RECEIVE RADAR
            RicochetModeSwitcherDeck(
                mode = activeMode,
                peerCount = dropState.nearbyPeers.size,
                isCatchingMode = dropState.isCatchingMode,
                palette = palette,
                tokens = tokens,
                onSelectMode = { chosen -> activeMode = chosen }
            )

            // 3. Fluid Vertically Scrollable Studio Console
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Animated 60FPS Concentric Acoustic Sonar Radar Stage (always front-and-center!)
                RicochetAcousticSonarStage(
                    mode = activeMode,
                    dropState = dropState,
                    selectedPeer = selectedPeer,
                    localWifiIp = localWifiIp,
                    beamBurstTrigger = beamBurstTrigger,
                    palette = palette,
                    tokens = tokens,
                    onSelectPeer = { peer ->
                        selectedPeer = peer
                        onShowToast("Locked onto ${peer.name} (${peer.ip})")
                    },
                    onRescanRadar = {
                        scope.launch {
                            localWifiIp = withContext(Dispatchers.IO) { BounzePartyEngine.getLocalWifiIp() }
                            BounzeFastThrowEngine.startNearbyRadar(context, displayName)
                            onShowToast("Scanning local Wi-Fi for nearby peers...")
                        }
                    },
                    onCyclePeer = {
                        val list = dropState.nearbyPeers
                        if (list.isNotEmpty()) {
                            val idx = list.indexOfFirst { it.id == selectedPeer?.id }
                            val next = list[(idx + 1) % list.size]
                            selectedPeer = next
                            onShowToast("Target switched to ${next.name}")
                        }
                    }
                )

                if (activeMode == RicochetMode.SEND_BEAM) {
                    // SEND BEAM 1: Kinetic Flick-to-Launch Deck + 1-Tap Wi-Fi Beam & .bounzepack Buttons
                    RicochetKineticLaunchCard(
                        leadTrack = leadTrack,
                        resolvedBatch = resolvedBeamBatch,
                        manifest = bundleManifest,
                        selectedPeer = selectedPeer,
                        dropState = dropState,
                        palette = palette,
                        tokens = tokens,
                        onStartWifiBeam = {
                            val peer = selectedPeer
                            if (peer != null) {
                                launchWifiBeamToEndpoint(peer.ip, peer.port, peer.name)
                            } else {
                                onShowToast("No nearby Wi-Fi receiver found — launching Cross-Network Drop Ticket!")
                                launchInternetBeam()
                            }
                        },
                        onStartInternetBeam = { launchInternetBeam() },
                        onShareBounzePack = {
                            val item = leadTrack
                            if (item == null) {
                                onShowToast("Select a local track first!")
                            } else {
                                scope.launch {
                                    val isPrimary = item.id == track?.id
                                    val res = LocalTrackLrcSharer.sharePortableBounzePack(
                                        context = context,
                                        track = item,
                                        lrcText = if (isPrimary) lrcText else null,
                                        translationText = if (isPrimary) translationText else null,
                                        offsetMs = if (isPrimary) lrcOffsetMs else 0L
                                    )
                                    res.onSuccess { onShowToast(it) }
                                        .onFailure { onShowToast(it.message ?: "Could not export .bounzepack") }
                                }
                            }
                        },
                        onShareAudioAndLrc = {
                            val item = leadTrack
                            if (item == null) {
                                onShowToast("Select a local track first!")
                            } else {
                                scope.launch {
                                    val isPrimary = item.id == track?.id
                                    val res = LocalTrackLrcSharer.shareTrackAndLrcFiles(
                                        context = context,
                                        track = item,
                                        lrcText = if (isPrimary) lrcText else null,
                                        offsetMs = if (isPrimary) lrcOffsetMs else 0L
                                    )
                                    res.onSuccess { onShowToast(it) }
                                        .onFailure { onShowToast(it.message ?: "Could not share audio + .lrc") }
                                }
                            }
                        }
                    )

                    // SEND BEAM 2: Scope Selector (Single Track | Full Album | Multi-Track Crate) & Searchable Library
                    RicochetScopeAndLibrarySelector(
                        beamScope = beamScope,
                        searchQuery = searchQuery,
                        codecFilter = codecFilter,
                        shareableTracks = shareableLibraryTracks,
                        albumGroups = albumGroups,
                        selectedSingleTrackId = selectedSingleTrackId,
                        selectedAlbumTitle = selectedAlbumTitle,
                        selectedCrateIds = selectedCrateIds,
                        resolvedBatchCount = resolvedBeamBatch.size,
                        palette = palette,
                        tokens = tokens,
                        onSelectScope = { newScope ->
                            beamScope = newScope
                            if (newScope == RicochetBeamScope.MULTI_CRATE && selectedCrateIds.isEmpty()) {
                                selectedSingleTrackId?.let { selectedCrateIds = setOf(it) }
                            }
                        },
                        onSearchQueryChange = { searchQuery = it },
                        onSelectCodecFilter = { codecFilter = it },
                        onPickSingleTrack = { picked -> selectedSingleTrackId = picked.id },
                        onPickAlbum = { grp -> selectedAlbumTitle = grp.albumTitle },
                        onToggleCrateTrack = { cand ->
                            selectedCrateIds = if (cand.id in selectedCrateIds) {
                                selectedCrateIds - cand.id
                            } else {
                                selectedCrateIds + cand.id
                            }
                        },
                        onSelectAllCrate = { list ->
                            selectedCrateIds = selectedCrateIds + list.map { it.id }
                        },
                        onClearCrate = { selectedCrateIds = emptySet() }
                    )

                    // SEND BEAM 3: .bounzepack Lossless Bundle Inspector Card + SHA-256 Verification Badge
                    RicochetBundleInspectorCard(
                        manifest = bundleManifest,
                        leadTrack = leadTrack,
                        palette = palette,
                        tokens = tokens,
                        onCopySha256 = { fullHash ->
                            copyToClipboard("BOUNZE SHA-256", fullHash, "Copied SHA-256 digest!")
                        }
                    )

                    // SEND BEAM 4: Crisp Canvas QR Code Transfer Card
                    RicochetCanvasQrTransferCard(
                        ticket = dropState.activeCloudTicket,
                        leadTrack = leadTrack,
                        localWifiIp = localWifiIp,
                        isTransferring = dropState.isTransferring,
                        palette = palette,
                        tokens = tokens,
                        onGenerateCloudTicket = { launchInternetBeam() },
                        onCopyCode = { code ->
                            copyToClipboard("BOUNZE Drop Code", code, "Copied Drop Code $code!")
                        },
                        onShareTicket = { ticket ->
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Catch \"${ticket.title}\" by ${ticket.artist} (full audio + embedded tags + HD cover + synced .lrc) in BOUNZE!\nLink: ${ticket.shareLink}\nOr enter Drop Code: ${ticket.dropCode}"
                                )
                            }
                            context.startActivity(Intent.createChooser(share, "Share BOUNZE! Drop Ticket"))
                        }
                    )

                    // SEND BEAM 5: Discovered Nearby Receivers & Direct LAN IP Beam
                    RicochetDiscoveredPeersDeck(
                        mode = RicochetMode.SEND_BEAM,
                        peers = dropState.nearbyPeers,
                        selectedPeer = selectedPeer,
                        isTransferring = dropState.isTransferring,
                        isCatchingMode = dropState.isCatchingMode,
                        palette = palette,
                        tokens = tokens,
                        onSelectPeer = { selectedPeer = it },
                        onBeamToPeer = { peer ->
                            selectedPeer = peer
                            launchWifiBeamToEndpoint(peer.ip, peer.port, peer.name)
                        },
                        onConnectReceiveFromPeer = {},
                        onManualEndpointBeam = { ip, port ->
                            launchWifiBeamToEndpoint(ip, port, "$ip:$port")
                        },
                        onRescan = {
                            BounzeFastThrowEngine.startNearbyRadar(context, displayName)
                        }
                    )
                } else {
                    // RECEIVE RADAR 1: Live Receiver Status Ring, MB/s Speedometer, Byte Meter & Drop Code Catcher
                    RicochetReceiveTelemetryConsole(
                        dropState = dropState,
                        displayName = displayName,
                        localWifiIp = localWifiIp,
                        catchCodeInput = catchCodeInput,
                        liveSpeedMBps = liveSpeedMBps,
                        throughputHistory = throughputHistory,
                        palette = palette,
                        tokens = tokens,
                        onDisplayNameChange = { displayName = it },
                        onApplyDisplayName = {
                            if (dropState.isCatchingMode) {
                                BounzeFastThrowEngine.startCatchMode(context, displayName)
                                onShowToast("Receiver callsign updated to ${displayName.uppercase(Locale.US)}")
                            }
                        },
                        onToggleCatchMode = {
                            if (dropState.isCatchingMode) {
                                BounzeFastThrowEngine.stopCatchMode()
                                onShowToast("Catch Radar paused")
                            } else {
                                BounzeFastThrowEngine.startCatchMode(context, displayName)
                                onShowToast("Catch Radar LIVE as ${displayName.uppercase(Locale.US)}!")
                            }
                        },
                        onCatchCodeChange = { catchCodeInput = it },
                        onPasteDropCode = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            val pasted = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
                            if (pasted.isNotBlank()) {
                                catchCodeInput = pasted.uppercase(Locale.US)
                                onShowToast("Pasted Drop Code!")
                            } else {
                                onShowToast("Clipboard is empty")
                            }
                        },
                        onCatchByDropCode = {
                            if (!dropState.isTransferring) {
                                scope.launch {
                                    view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                                    beamBurstTrigger++
                                    val res = BounzeFastThrowEngine.catchTrackByDropCode(context, catchCodeInput)
                                    res.onSuccess {
                                        catchCodeInput = ""
                                    }.onFailure {
                                        onShowToast(it.message ?: "Invalid or expired Drop Code")
                                    }
                                }
                            }
                        }
                    )

                    // RECEIVE RADAR 2: Discovered Nearby Senders List with 1-Tap Connect & Receive
                    RicochetDiscoveredPeersDeck(
                        mode = RicochetMode.RECEIVE_RADAR,
                        peers = dropState.nearbyPeers,
                        selectedPeer = selectedPeer,
                        isTransferring = dropState.isTransferring,
                        isCatchingMode = dropState.isCatchingMode,
                        palette = palette,
                        tokens = tokens,
                        onSelectPeer = { selectedPeer = it },
                        onBeamToPeer = {},
                        onConnectReceiveFromPeer = { peer ->
                            selectedPeer = peer
                            if (!dropState.isCatchingMode) {
                                BounzeFastThrowEngine.startCatchMode(context, displayName)
                            }
                            BounzeFastThrowEngine.startNearbyRadar(context, displayName)
                            onShowToast("Linked to ${peer.name} — ready to catch incoming lossless stream!")
                        },
                        onManualEndpointBeam = { _, _ -> },
                        onRescan = {
                            BounzeFastThrowEngine.startNearbyRadar(context, displayName)
                            onShowToast("Scanning local Wi-Fi for nearby senders...")
                        }
                    )
                }

                // Instant BOUNZE! Library Import & Session Vault Log
                RicochetSessionVaultLedger(
                    entries = sessionLedger,
                    palette = palette,
                    tokens = tokens
                )

                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}
