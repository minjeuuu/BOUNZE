package com.example.orng.ui.studio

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.data.BounzeCompleteAudioTagCodecSuite
import com.example.orng.data.BounzeTasteHistoryAndQueueUndoEngine
import com.example.orng.data.TrackEntity
import com.example.orng.ui.BounzeFullBleedDialog
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/**
 * Native Binary Audio Tag & Signal Metadata Inspector Modal backed by `BounzeCompleteAudioTagCodecSuite`.
 * Displays container format (FLAC, ID3v2, MP4, Ogg/Opus, APEv2, WAV/AIFF, DSF/DFF),
 * sample rate, bit depth, channels, ReplayGain track/album dB, embedded artwork payload size,
 * and embedded synced/unsynced lyrics status directly from the file bytes.
 */
@Composable
fun BounzeBinaryTagInspectorDialog(
    track: TrackEntity,
    onDismiss: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    var parsed by remember(track.id) { mutableStateOf<BounzeCompleteAudioTagCodecSuite.ParsedAudioTags?>(null) }

    LaunchedEffect(track.id, track.uriString) {
        parsed = withContext(Dispatchers.IO) {
            val f = File(track.uriString.removePrefix("file://"))
            if (f.exists() && f.isFile) BounzeCompleteAudioTagCodecSuite.readTagsFromFile(f) else null
        }
    }

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = !tokens.palette.isDark) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.palette.bg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("BINARY TAG & SIGNAL INSPECTOR", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                    Text(track.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 20.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(tokens.palette.surface).border(2.dp, tokens.palette.borderColor, CircleShape).clickable(onClick = onDismiss),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.palette.ink)
                }
            }

            Spacer(Modifier.height(12.dp))

            val tags = parsed
            val rows = listOf(
                "CONTAINER" to (tags?.containerFormat?.ifBlank { track.codec } ?: track.codec.ifBlank { "STREAM" }),
                "SAMPLE RATE" to "${(tags?.sampleRateHz?.takeIf { it > 0 } ?: track.sampleRateHz)} Hz",
                "BIT DEPTH" to "${(tags?.bitDepth?.takeIf { it > 0 } ?: track.bitDepth)}-bit",
                "BITRATE" to "${track.bitrateKbps} kbps",
                "CHANNELS" to "${(tags?.channels?.takeIf { it > 0 } ?: 2)} ch",
                "TITLE TAG" to (tags?.title?.ifBlank { track.title } ?: track.title),
                "ARTIST TAG" to (tags?.artist?.ifBlank { track.artist } ?: track.artist),
                "ALBUM TAG" to (tags?.album?.ifBlank { track.album } ?: track.album),
                "ALBUM ARTIST" to (tags?.albumArtist?.ifBlank { track.artist } ?: track.artist),
                "GENRE" to (tags?.genre?.ifBlank { track.genre } ?: track.genre.ifBlank { "Unspecified" }),
                "BPM" to "${(tags?.bpm?.takeIf { it > 0 } ?: track.bpm)}",
                "REPLAYGAIN TRACK" to (tags?.replayGainTrackDb?.let { String.format(Locale.US, "%+.2f dB", it) } ?: "Auto EBU R128"),
                "REPLAYGAIN ALBUM" to (tags?.replayGainAlbumDb?.let { String.format(Locale.US, "%+.2f dB", it) } ?: "Not Tagged"),
                "EMBEDDED ART" to (tags?.embeddedArtBytes?.let { "${it.size / 1024} KB (${tags.embeddedArtMime.ifBlank { "image" }})" } ?: "External / Cache"),
                "EMBEDDED LYRICS" to when {
                    !tags?.syncedLyricsLrc.isNullOrBlank() -> "Synced LRC/SYLT (${tags?.syncedLyricsLrc?.length} chars)"
                    !tags?.unsyncedLyrics.isNullOrBlank() -> "Unsynced USLT (${tags?.unsyncedLyrics?.length} chars)"
                    else -> "Cloud / Sidecar"
                },
            )

            LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.weight(1f)) {
                items(rows.size) { idx ->
                    val (k, v) = rows[idx]
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(11.dp))
                            .background(tokens.palette.surface)
                            .border(1.4.dp, tokens.palette.borderColor.copy(alpha = 0.55f), RoundedCornerShape(11.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                    ) {
                        Text(k, color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                        Text(v, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                    }
                }
            }
        }
    }
}

/**
 * Compact Neo-Brutalist Queue Undo / Redo Floating Pill wired directly to `QueueUndoManager`.
 */
@Composable
fun BounzeQueueUndoRedoPill(
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val canUndo by BounzeTasteHistoryAndQueueUndoEngine.QueueUndoManager.canUndo.collectAsState()
    val canRedo by BounzeTasteHistoryAndQueueUndoEngine.QueueUndoManager.canRedo.collectAsState()
    val label by BounzeTasteHistoryAndQueueUndoEngine.QueueUndoManager.lastUndoLabel.collectAsState()

    if (!canUndo && !canRedo) return

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .clip(CircleShape)
            .background(Color(0xFF141724))
            .border(1.8.dp, Color(0xFFCCFF00), CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        if (canUndo) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.clickable(onClick = onUndo),
            ) {
                Icon(Icons.Rounded.Undo, contentDescription = "Undo Queue", tint = Color(0xFFCCFF00), modifier = Modifier.size(16.dp))
                Text("UNDO${if (label.isNotBlank()) " ($label)" else ""}", color = Color(0xFFCCFF00), fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
        }
        if (canRedo) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.clickable(onClick = onRedo),
            ) {
                Icon(Icons.Rounded.Redo, contentDescription = "Redo Queue", tint = Color(0xFF7CD4FF), modifier = Modifier.size(16.dp))
                Text("REDO", color = Color(0xFF7CD4FF), fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}
