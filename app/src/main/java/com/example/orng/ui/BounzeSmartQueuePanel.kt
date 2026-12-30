package com.example.orng.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.data.TrackEntity
import com.example.orng.online.BounzePersonalAlgorithmAndVibeEngine
import com.example.orng.online.BounzeSmartQueueBridge
import com.example.orng.online.SmartQueueVibeBundle
import com.example.orng.online.SmartVibeTrackRecommendation
import com.example.orng.online.YtMusicItem
import com.example.ui.theme.LocalOrngTokens
import java.util.Locale

private fun formatSmartDur(sec: Long): String {
    if (sec <= 0L) return ""
    val m = sec / 60L
    val s = sec % 60L
    return if (s < 10L) "$m:0$s" else "$m:$s"
}

@Composable
fun BounzeSmartQueueStudioPanel(
    queue: List<TrackEntity>,
    currentTrackId: String?,
    onSelectTrack: (TrackEntity) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current

    var queueTab by remember { mutableStateOf("UP_NEXT") }
    var refreshNonce by remember { mutableIntStateOf(0) }
    var vibeBundle by remember { mutableStateOf<SmartQueueVibeBundle?>(null) }
    var loadingVibe by remember { mutableStateOf(false) }

    val curTrack = remember(queue, currentTrackId) {
        queue.firstOrNull { it.id == currentTrackId } ?: queue.firstOrNull()
    }

    LaunchedEffect(curTrack?.id, curTrack?.title, curTrack?.artist, refreshNonce) {
        val seed = curTrack ?: return@LaunchedEffect
        loadingVibe = true
        val localPool = queue.map { q ->
            YtMusicItem(
                videoId = if (q.id.startsWith("yt_")) q.id.removePrefix("yt_") else "local_${q.id}",
                title = q.title,
                artist = q.artist,
                album = q.album,
                durationSec = (q.durationMs / 1000L).coerceAtLeast(0L),
                thumbnailUrl = q.artUri.orEmpty(),
                isVideo = false
            )
        }
        vibeBundle = runCatching {
            BounzePersonalAlgorithmAndVibeEngine.buildSmartQueueRecommendations(
                context = context,
                seedVideoId = if (seed.id.startsWith("yt_")) seed.id.removePrefix("yt_") else "",
                seedTitle = seed.title,
                seedArtist = seed.artist,
                seedGenre = seed.genre,
                localLibraryPool = localPool,
                forceRefresh = refreshNonce > 0
            )
        }.getOrNull()
        loadingVibe = false
    }

    val activeRecs: List<SmartVibeTrackRecommendation> = when (queueTab) {
        "FAMILIAR" -> vibeBundle?.familiarTracks.orEmpty()
        "DISCOVERY" -> vibeBundle?.discoveryTracks.orEmpty()
        "SAME_VIBE" -> vibeBundle?.sameVibeMix.orEmpty()
        else -> emptyList()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // 4 Smart Queue Mode Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                Triple("UP_NEXT", "Up Next (${queue.size})", tokens.palette.accent),
                Triple("FAMILIAR", "Familiar", tokens.palette.accent),
                Triple("DISCOVERY", "Discovery", tokens.palette.accent),
                Triple("SAME_VIBE", "Mix", tokens.palette.accent)
            ).forEach { (id, lbl, col) ->
                val active = queueTab == id
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) col else tokens.palette.surface)
                        .border(if (active) 1.8.dp else 1.2.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                        .bouncyClick {
                            queueTab = id
                            if (id != "UP_NEXT") {
                                BounzeSmartQueueBridge.activeAutoDjMode = id
                                BounzeSmartQueueBridge.onAutoplayModeChanged?.invoke(id)
                            }
                        }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = lbl,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.bodyFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp
                        ),
                        color = if (active) tokens.palette.onAccent else tokens.palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }
            }
        }

        // Queue context strip for Familiar / Discovery / Mix
        if (queueTab != "UP_NEXT" && curTrack != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.palette.surface)
                    .border(1.5.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = tokens.palette.accent, modifier = Modifier.size(18.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (queueTab) {
                            "FAMILIAR" -> "Familiar picks"
                            "DISCOVERY" -> "Fresh discoveries"
                            else -> "Similar mix"
                        },
                        color = tokens.palette.ink,
                        fontFamily = tokens.displayFont,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                    val relSub = vibeBundle?.relatedArtistNames.orEmpty().take(3).joinToString(", ")
                    Text(
                        text = if (loadingVibe) "Finding similar tracks..."
                        else if (relSub.isNotBlank()) "Similar to $relSub"
                        else "${activeRecs.size} tracks ready",
                        color = tokens.palette.inkMuted,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }
                if (activeRecs.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(tokens.palette.accent)
                            .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(9.dp))
                            .clickable {
                                val list = activeRecs.map { it.item }
                                BounzeSmartQueueBridge.onPlayVibeQueue?.invoke(list.first(), list)
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Play", color = tokens.palette.onAccent, fontFamily = tokens.displayFont, fontSize = 11.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(tokens.palette.surface2)
                        .clickable { refreshNonce++ }
                ) {
                    if (loadingVibe) {
                        CircularProgressIndicator(color = tokens.palette.accent, strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = tokens.palette.ink, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        if (queueTab == "UP_NEXT") {
            LazyColumn(
                modifier = Modifier.fillMaxSize().brutalElasticOverscroll(),
                contentPadding = PaddingValues(top = 2.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(queue, key = { idx, t -> "upn_${idx}_${t.id}" }) { idx, qTrack ->
                    val isCur = qTrack.id == currentTrackId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isCur) tokens.palette.accent else tokens.palette.surface)
                            .border(if (isCur) 2.2.dp else 1.6.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                            .clickable { onSelectTrack(qTrack) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "${idx + 1}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = if (isCur) tokens.palette.onAccent else tokens.palette.inkMuted,
                            modifier = Modifier.width(22.dp)
                        )
                        GenerativeAlbumCover(track = qTrack, size = 44.dp, cornerRadius = 8.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                qTrack.title,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                color = if (isCur) tokens.palette.onAccent else tokens.palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                            Text(
                                text = qTrack.artist,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCur) tokens.palette.onAccent.copy(alpha = 0.78f) else tokens.palette.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                        }
                        Text(
                            formatSmartDur((qTrack.durationMs / 1000L).coerceAtLeast(0L)),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                            color = if (isCur) tokens.palette.onAccent else tokens.palette.inkMuted
                        )
                    }
                }
            }
        } else if (loadingVibe && activeRecs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(color = tokens.palette.accent)
                    Text(
                        text = "Loading ${queueTab.lowercase(Locale.US).replace('_', ' ')} tracks...",
                        color = tokens.palette.inkMuted,
                        fontSize = 13.sp
                    )
                }
            }
        } else if (activeRecs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = if (queueTab == "FAMILIAR")
                        "Play a few more songs or sync your playlists so BOUNZE can match your familiar favorites."
                    else
                        "Tap Refresh to load fresh tracks.",
                    color = tokens.palette.inkMuted,
                    fontSize = 13.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().brutalElasticOverscroll(),
                contentPadding = PaddingValues(top = 2.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(activeRecs, key = { idx, rec -> "vibe_${queueTab}_${idx}_${rec.item.videoId}_${rec.item.title}" }) { _, rec ->
                    val tr = rec.item
                    Box(modifier = Modifier.fillMaxWidth().padding(end = 2.dp, bottom = 2.dp)) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 2.dp, y = 2.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(tokens.shadowColor)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(13.dp))
                                .background(tokens.palette.surface)
                                .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(13.dp))
                                .clickable {
                                    val fullList = activeRecs.map { it.item }
                                    BounzeSmartQueueBridge.onPlayVibeQueue?.invoke(tr, fullList)
                                }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(tokens.palette.surface2)
                                    .border(1.3.dp, tokens.palette.borderColor, RoundedCornerShape(9.dp))
                            ) {
                                if (tr.thumbnailUrl.startsWith("http")) {
                                    AsyncImage(
                                        model = tr.thumbnailUrl,
                                        contentDescription = tr.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(20.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = tr.title,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                    color = tokens.palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false,
                                )
                                Text(
                                    text = tr.artist,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.palette.inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false,
                                )
                                if (rec.reasonTag.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(tokens.palette.surface2)
                                            .border(1.dp, tokens.palette.borderColor, RoundedCornerShape(5.dp))
                                            .padding(horizontal = 5.dp, vertical = 1.5.dp)
                                    ) {
                                        Text(
                                            text = rec.reasonTag,
                                            fontFamily = tokens.monoFont,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Black,
                                            color = tokens.palette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(tokens.palette.surface2)
                                    .border(1.5.dp, tokens.palette.borderColor, RoundedCornerShape(9.dp))
                                    .clickable {
                                        BounzeSmartQueueBridge.onEnqueueVibeTrack?.invoke(tr, true)
                                    }
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add Next in Queue", tint = tokens.palette.ink, modifier = Modifier.size(18.dp))
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(tokens.palette.accent)
                                    .border(1.5.dp, tokens.palette.borderColor, CircleShape)
                                    .clickable {
                                        val fullList = activeRecs.map { it.item }
                                        BounzeSmartQueueBridge.onPlayVibeQueue?.invoke(tr, fullList)
                                    }
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play Now", tint = tokens.palette.onAccent, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
