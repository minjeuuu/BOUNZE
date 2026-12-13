package com.example.orng.ui

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SpeakerGroup
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.orng.data.ListeningEventEntity
import com.example.orng.data.TrackEntity
import com.example.orng.social.BounzeSocialAndScrobbleEngine
import com.example.orng.social.JamSpeakerChannel
import com.example.orng.system.BounzeEcosystemAndCollector
import com.example.orng.system.GitHubReleaseUpdateInfo
import com.example.orng.system.PhysicalReleaseVaultItem
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

/**
 * Dedicated NON-ANIMATED PULSE ARCHIVE (Weekly / Monthly / Quarterly / Yearly / All-Time).
 * Keeps static stats inspection separate from the animated BOUNZE! PULSE scheduled story.
 */
@Composable
fun BounzePulseArchiveDialog(
    tracks: List<TrackEntity>,
    events: List<ListeningEventEntity>,
    onPlayTrack: (TrackEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val cfg = LocalConfiguration.current
    val isLandscapeTablet = cfg.screenWidthDp >= 720 && cfg.screenWidthDp > cfg.screenHeightDp

    val periods = listOf("WEEK" to 7L, "MONTH" to 30L, "90D" to 90L, "YEAR" to 365L, "ALL" to 36500L)
    var selectedPeriodIdx by remember { mutableIntStateOf(1) }

    val now = System.currentTimeMillis()
    val cutoff = now - periods[selectedPeriodIdx].second * 86_400_000L
    val filteredEvents = remember(events, selectedPeriodIdx) {
        events.filter { it.timestamp >= cutoff }
    }
    val realSessionCount = remember(filteredEvents, tracks) {
        var sessions = 0
        var prevId: String? = null
        var prevTs = 0L
        filteredEvents.sortedBy { it.timestamp }.forEach { ev ->
            if (ev.trackId != prevId || ev.timestamp - prevTs > 90_000L) sessions++
            prevId = ev.trackId
            prevTs = ev.timestamp
        }
        sessions.takeIf { it > 0 } ?: tracks.sumOf { it.playCount }
    }
    val listeningBuckets = remember(filteredEvents) {
        val b = IntArray(4) // 0=Morning(5-11), 1=Afternoon(12-17), 2=Evening(18-21), 3=LateNight(22-4)
        val cal = java.util.Calendar.getInstance()
        filteredEvents.forEach { ev ->
            cal.timeInMillis = ev.timestamp
            val h = cal.get(java.util.Calendar.HOUR_OF_DAY)
            when {
                h in 5..11 -> b[0]++
                h in 12..17 -> b[1]++
                h in 18..21 -> b[2]++
                else -> b[3]++
            }
        }
        listOf(
            "MORNING" to b[0],
            "AFTERNOON" to b[1],
            "EVENING" to b[2],
            "LATE NIGHT" to b[3]
        )
    }
    val activeDaysCount = remember(filteredEvents) {
        filteredEvents.map { it.dayKey }.distinct().size
    }
    val peakBucketLabel = remember(listeningBuckets) {
        val max = listeningBuckets.maxByOrNull { it.second }
        if (max != null && max.second > 0) max.first else "BALANCED"
    }
    val trackMap = remember(tracks) { tracks.associateBy { it.id } }

    val totalMinutes = remember(filteredEvents) {
        (filteredEvents.sumOf { it.durationMs } / 60_000L).coerceAtLeast(0L)
    }

    val topSongs = remember(filteredEvents, trackMap, tracks) {
        val counts = filteredEvents.groupingBy { it.trackId }.eachCount()
        if (counts.isNotEmpty()) {
            counts.entries.sortedByDescending { it.value }.mapNotNull { (id, c) ->
                trackMap[id]?.let { it to c }
            }.take(10)
        } else {
            tracks.sortedByDescending { it.playCount }.take(10).map { it to it.playCount.coerceAtLeast(1) }
        }
    }

    val topArtists = remember(filteredEvents, trackMap, tracks) {
        val counts = mutableMapOf<String, Int>()
        filteredEvents.forEach { ev ->
            val a = trackMap[ev.trackId]?.artist?.takeIf { it.isNotBlank() } ?: return@forEach
            counts[a] = (counts[a] ?: 0) + 1
        }
        if (counts.isEmpty()) {
            tracks.forEach { t ->
                if (t.artist.isNotBlank()) counts[t.artist] = (counts[t.artist] ?: 0) + t.playCount.coerceAtLeast(1)
            }
        }
        counts.entries.sortedByDescending { it.value }.take(8)
    }

    val topAlbums = remember(filteredEvents, trackMap, tracks) {
        val counts = mutableMapOf<String, Int>()
        filteredEvents.forEach { ev ->
            val a = trackMap[ev.trackId]?.album?.takeIf { it.isNotBlank() } ?: return@forEach
            counts[a] = (counts[a] ?: 0) + 1
        }
        if (counts.isEmpty()) {
            tracks.forEach { t ->
                if (t.album.isNotBlank()) counts[t.album] = (counts[t.album] ?: 0) + t.playCount.coerceAtLeast(1)
            }
        }
        counts.entries.sortedByDescending { it.value }.take(6)
    }

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = true) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
            BrutalModalTopHeader(
                title = "PULSE ARCHIVE",
                subtitle = "STATIC LISTENING RECORDS | ${periods[selectedPeriodIdx].first}",
                headerBg = Color(0xFFFFD84D),
                onClose = onDismiss,
                mascotMood = BounzyMood.CELEBRATE
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = if (isLandscapeTablet) 28.dp else 14.dp, vertical = 12.dp)
            ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                periods.forEachIndexed { idx, (label, _) ->
                    val active = selectedPeriodIdx == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) Color(0xFFCCFF00) else tokens.palette.surface)
                            .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                            .clickable { selectedPeriodIdx = idx }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.5.sp
                            ),
                            color = if (active) Color(0xFF111111) else tokens.palette.ink,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 28.dp)
            ) {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ArchiveStatBox("MINUTES", "$totalMinutes", Color(0xFFCCFF00), Modifier.weight(1f))
                        ArchiveStatBox("PLAYS", "$realSessionCount", Color(0xFF7CD4FF), Modifier.weight(1f))
                        ArchiveStatBox("ARTISTS", "${topArtists.size}", Color(0xFFFF9DE2), Modifier.weight(1f))
                    }
                }

                item {
                    Text(
                        text = "TOP TRACKS",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.palette.ink
                    )
                }

                itemsIndexed(topSongs) { idx, (trk, plays) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.palette.surface)
                            .border(1.8.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                            .clickable { onPlayTrack(trk) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (idx == 0) Color(0xFFCCFF00) else tokens.palette.surface2)
                                .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(7.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = Color(0xFF111111)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(trk.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(trk.artist, style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(
                            text = "${plays}x",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = tokens.palette.ink
                        )
                    }
                }

                item {
                    Text(
                        text = "TOP ARTISTS & ALBUMS",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.palette.ink
                    )
                }

                items(topArtists) { (artist, plays) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokens.palette.surface)
                            .border(1.5.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(artist, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text("$plays plays", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.inkMuted)
                    }
                }

                items(topAlbums) { (alb, plays) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokens.palette.surface2)
                            .border(1.5.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(alb, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text("$plays plays", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = tokens.palette.inkMuted)
                    }
                }

                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(tokens.palette.surface)
                            .border(2.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "LISTENING PATTERN",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = tokens.palette.ink
                            )
                            Text(
                                text = "$peakBucketLabel | $activeDaysCount DAYS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.sp
                                ),
                                color = tokens.palette.inkMuted
                            )
                        }
                        val maxBucket = listeningBuckets.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
                        val bucketCols = listOf(Color(0xFFFFD84D), Color(0xFF7CD4FF), Color(0xFFFF9DE2), Color(0xFFCCFF00))
                        listeningBuckets.forEachIndexed { idx, (slot, count) ->
                            val frac = (count.toFloat() / maxBucket.toFloat()).coerceIn(0.06f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(slot, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp), color = tokens.palette.ink)
                                    Text("$count", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold, fontSize = 9.sp), color = tokens.palette.inkMuted)
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(tokens.palette.surface2)
                                        .border(1.4.dp, tokens.palette.ink, RoundedCornerShape(4.dp))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(frac)
                                            .height(10.dp)
                                            .background(bucketCols[idx % bucketCols.size])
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
    }
}

@Composable
private fun ArchiveStatBox(label: String, value: String, bg: Color, modifier: Modifier = Modifier) {
    val tokens = LocalOrngTokens.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
        Text(value, style = MaterialTheme.typography.headlineSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
    }
}

/**
 * Full-screen Social Hub: Profile, Friends, Direct Friend Chat with playable track cards,
 * Taste Chemistry Blends, Scrobbling (ListenBrainz / Last.fm / Maloja / Discord),
 * Cross-Platform Playlist Importer, and JAM Multi-Device Speaker Array.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BounzeSocialAndScrobbleDialog(
    currentTrack: TrackEntity?,
    myTopArtists: List<String>,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val cfg = LocalConfiguration.current
    val isLandscapeTablet = cfg.screenWidthDp >= 720 && cfg.screenWidthDp > cfg.screenHeightDp

    LaunchedEffect(Unit) { BounzeSocialAndScrobbleEngine.initialize(context) }

    val profile by BounzeSocialAndScrobbleEngine.profile.collectAsState()
    val scrobble by BounzeSocialAndScrobbleEngine.scrobbleConfig.collectAsState()
    val friends by BounzeSocialAndScrobbleEngine.friends.collectAsState()
    val messages by BounzeSocialAndScrobbleEngine.messages.collectAsState()
    val speakerCh by BounzeSocialAndScrobbleEngine.speakerChannel.collectAsState()

    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("PROFILE & CHAT", "SCROBBLING", "IMPORT & ARRAY")

    var nameInput by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var handleInput by remember(profile.handle) { mutableStateOf(profile.handle) }
    var friendName by remember { mutableStateOf("") }
    var friendHandle by remember { mutableStateOf("") }
    var selectedFriendId by remember { mutableStateOf("") }
    var chatText by remember { mutableStateOf("") }
    var importText by remember { mutableStateOf("") }

    var lbToken by remember(scrobble.listenBrainzToken) { mutableStateOf(scrobble.listenBrainzToken) }
    var lfmKey by remember(scrobble.lastFmApiKey) { mutableStateOf(scrobble.lastFmApiKey) }
    var discordHook by remember(scrobble.discordWebhookUrl) { mutableStateOf(scrobble.discordWebhookUrl) }

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = true) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
            BrutalModalTopHeader(
                title = "BOUNZE! SOCIAL & SCROBBLE",
                subtitle = "PROFILE | FRIENDS | LISTENBRAINZ | SPEAKER ARRAY",
                headerBg = Color(0xFFFF9DE2),
                onClose = onDismiss,
                mascotMood = BounzyMood.ROCK_HYPE
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = if (isLandscapeTablet) 28.dp else 14.dp, vertical = 12.dp)
            ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tabs.forEachIndexed { idx, label ->
                    val sel = activeTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) Color(0xFFCCFF00) else tokens.palette.surface)
                            .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                            .clickable { activeTab = idx }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp), color = if (sel) Color(0xFF111111) else tokens.palette.ink, maxLines = 1)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            when (activeTab) {
                0 -> {
                    Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Editable User Profile Card
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(tokens.palette.surface).border(2.2.dp, tokens.palette.ink, RoundedCornerShape(16.dp)).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("MY PROFILE", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink)
                            OutlinedTextField(value = nameInput, onValueChange = { nameInput = it }, label = { Text("Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = handleInput, onValueChange = { handleInput = it }, label = { Text("Handle") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CommunityActionBtn("SAVE PROFILE", Color(0xFFCCFF00), Modifier.weight(1f)) {
                                    BounzeSocialAndScrobbleEngine.updateProfile(context) { it.copy(displayName = nameInput, handle = handleInput) }
                                    onShowToast("Profile saved")
                                }
                                CommunityActionBtn("SHARE LINK", Color(0xFF7CD4FF), Modifier.weight(1f)) {
                                    val url = BounzeSocialAndScrobbleEngine.buildRichShareUrl(
                                        type = "track",
                                        title = currentTrack?.title ?: profile.displayName,
                                        artist = currentTrack?.artist ?: profile.handle
                                    )
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "Listen with me on BOUNZE!: $url")
                                    }
                                    context.startActivity(Intent.createChooser(share, "Share BOUNZE! Link"))
                                }
                            }
                        }

                        // Friends + Direct Messaging + Taste Chemistry Blend
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(tokens.palette.surface).border(2.2.dp, tokens.palette.ink, RoundedCornerShape(16.dp)).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("FRIENDS & TASTE CHEMISTRY (${friends.size})", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = friendName, onValueChange = { friendName = it }, placeholder = { Text("Friend name") }, singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = friendHandle, onValueChange = { friendHandle = it }, placeholder = { Text("@handle") }, singleLine = true, modifier = Modifier.weight(1f))
                            }
                            CommunityActionBtn("ADD FRIEND", Color(0xFFFF9DE2), Modifier.fillMaxWidth()) {
                                if (friendName.isNotBlank() || friendHandle.isNotBlank()) {
                                    BounzeSocialAndScrobbleEngine.addFriend(context, friendName, friendHandle, myTopArtists.take(3))
                                    friendName = ""; friendHandle = ""
                                    onShowToast("Friend added")
                                }
                            }

                            friends.forEach { fr ->
                                val blend = BounzeSocialAndScrobbleEngine.computeTasteChemistry(myTopArtists, fr)
                                val isOpen = selectedFriendId == fr.id
                                Column(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(tokens.palette.surface2).border(1.8.dp, Color(0xFF111111), RoundedCornerShape(12.dp)).clickable { selectedFriendId = if (isOpen) "" else fr.id }.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column {
                                            Text("${fr.displayName} (${fr.handle})", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink)
                                            Text("${blend.matchPercent}% MATCH | ${blend.chemistryLabel}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = tokens.palette.accent)
                                        }
                                        Text(if (isOpen) "HIDE CHAT" else "MESSAGE", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFFCCFF00)).padding(horizontal = 8.dp, vertical = 4.dp))
                                    }
                                    if (isOpen) {
                                        val thread = messages.filter { it.friendId == fr.id }.takeLast(6)
                                        thread.forEach { m ->
                                            Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color(0xFF111111)).padding(8.dp)) {
                                                if (m.text.isNotBlank()) Text(m.text, style = MaterialTheme.typography.bodySmall, color = Color.White)
                                                if (m.attachedTrackTitle.isNotBlank()) {
                                                    Text("SHARED TRACK: ${m.attachedTrackTitle} - ${m.attachedTrackArtist}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = Color(0xFFCCFF00))
                                                }
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            OutlinedTextField(value = chatText, onValueChange = { chatText = it }, placeholder = { Text("Message or share current song...") }, singleLine = true, modifier = Modifier.weight(1f))
                                            CommunityActionBtn("SEND", Color(0xFFCCFF00)) {
                                                BounzeSocialAndScrobbleEngine.sendDirectMessage(
                                                    context = context,
                                                    friendId = fr.id,
                                                    text = chatText.ifBlank { "Check out this track!" },
                                                    trackTitle = currentTrack?.title.orEmpty(),
                                                    trackArtist = currentTrack?.artist.orEmpty()
                                                )
                                                chatText = ""
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(tokens.palette.surface).border(2.2.dp, tokens.palette.ink, RoundedCornerShape(16.dp)).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("LISTENBRAINZ / LAST.FM / DISCORD RPC", style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = tokens.palette.ink)
                            OutlinedTextField(value = lbToken, onValueChange = { lbToken = it }, label = { Text("ListenBrainz User Token") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = lfmKey, onValueChange = { lfmKey = it }, label = { Text("Last.fm API Key") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = discordHook, onValueChange = { discordHook = it }, label = { Text("Discord Rich Presence Webhook URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            CommunityActionBtn("SAVE & ENABLE SCROBBLING", Color(0xFFCCFF00), Modifier.fillMaxWidth()) {
                                BounzeSocialAndScrobbleEngine.updateScrobbleConfig(context) {
                                    it.copy(
                                        listenBrainzEnabled = lbToken.isNotBlank(),
                                        listenBrainzToken = lbToken.trim(),
                                        lastFmEnabled = lfmKey.isNotBlank(),
                                        lastFmApiKey = lfmKey.trim(),
                                        discordRpcEnabled = discordHook.isNotBlank(),
                                        discordWebhookUrl = discordHook.trim()
                                    )
                                }
                                onShowToast("Scrobbling & Rich Presence updated")
                            }
                        }
                    }
                }

                else -> {
                    Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Multi-Device Speaker Array for BOUNZE! JAM
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(tokens.palette.surface).border(2.2.dp, tokens.palette.ink, RoundedCornerShape(16.dp)).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("BOUNZE! JAM SPEAKER ARRAY ROLE", style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = tokens.palette.ink)
                            Text("Assign this device as Left, Right, Mono, or Full Stereo in a synced multi-device JAM array.", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                JamSpeakerChannel.entries.forEach { ch ->
                                    val picked = speakerCh == ch
                                    CommunityActionBtn(ch.label.uppercase(Locale.US), if (picked) Color(0xFFCCFF00) else tokens.palette.surface2) {
                                        BounzeSocialAndScrobbleEngine.setSpeakerChannel(ch)
                                        onShowToast("Speaker channel: ${ch.label}")
                                    }
                                }
                            }
                        }

                        // Cross-Platform Playlist Importer
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(tokens.palette.surface).border(2.2.dp, tokens.palette.ink, RoundedCornerShape(16.dp)).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("PLAYLIST IMPORTER (M3U8 / XSPF / JSPF / TEXT)", style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = tokens.palette.ink)
                            OutlinedTextField(
                                value = importText,
                                onValueChange = { importText = it },
                                placeholder = { Text("Paste M3U8, XSPF, JSPF, or Artist - Track lines...") },
                                modifier = Modifier.fillMaxWidth().height(110.dp)
                            )
                            CommunityActionBtn("PARSE PLAYLIST", Color(0xFF7CD4FF), Modifier.fillMaxWidth()) {
                                val parsed = BounzeSocialAndScrobbleEngine.parseUniversalPlaylistText(importText)
                                onShowToast(if (parsed.isNotEmpty()) "Parsed ${parsed.size} tracks (${parsed.first().sourceFormat})" else "No tracks detected in text")
                            }
                        }
                    }
                }
            }
            }
        }
        }
    }
}

/**
 * Full-screen Collector Vault (Physical CD/Vinyl/Photocards + NFC Tap-to-Play),
 * Live Announcements, Direct GitHub Updater + Obtainium, and Complete About / Ko-fi / Diagnostic Report.
 */
@Composable
fun BounzeCollectorAndAboutDialog(
    tracks: List<TrackEntity>,
    activeThemeId: String,
    activeSkinId: String,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cfg = LocalConfiguration.current
    val isLandscapeTablet = cfg.screenWidthDp >= 720 && cfg.screenWidthDp > cfg.screenHeightDp

    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("ABOUT & UPDATES", "COLLECTOR VAULT", "DUPLICATES")

    var updateInfo by remember { mutableStateOf<GitHubReleaseUpdateInfo?>(null) }
    var checkingUpdate by remember { mutableStateOf(false) }
    val announcements by BounzeEcosystemAndCollector.announcements.collectAsState()
    val vault by BounzeEcosystemAndCollector.vaultItems.collectAsState()
    val duplicates = remember(tracks) { BounzeEcosystemAndCollector.findLibraryDuplicates(tracks) }

    var newAlbum by remember { mutableStateOf("") }
    var newArtist by remember { mutableStateOf("") }
    var newFormat by remember { mutableStateOf("CD") }
    var newCards by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        BounzeEcosystemAndCollector.loadPhysicalVault(context)
        BounzeEcosystemAndCollector.fetchAnnouncements()
    }

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = true) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
            BrutalModalTopHeader(
                title = "BOUNZE! ECOSYSTEM & ABOUT",
                subtitle = "v${BuildConfig.VERSION_NAME} | DEVELOPED BY MATTHEW CORPUZ",
                headerBg = Color(0xFFCCFF00),
                onClose = onDismiss,
                mascotMood = BounzyMood.WINK_GUIDE
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = if (isLandscapeTablet) 28.dp else 14.dp, vertical = 12.dp)
            ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tabs.forEachIndexed { idx, label ->
                    val sel = activeTab == idx
                    Box(
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(if (sel) Color(0xFFCCFF00) else tokens.palette.surface).border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp)).clickable { activeTab = idx }.padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp), color = if (sel) Color(0xFF111111) else tokens.palette.ink, maxLines = 1)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            when (activeTab) {
                0 -> {
                    Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Developer & Support Card
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFCCFF00)).border(2.4.dp, Color(0xFF111111), RoundedCornerShape(16.dp)).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("BOUNZE! v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                            Text("Designed and developed by Matthew Corpuz. Open-source Neo-Brutalist audiophile music, live lyrics, radio, and broadcast platform for Android 8.0+.", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = Color(0xFF111111))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CommunityActionBtn("SUPPORT ON KO-FI", Color(0xFF111111), Modifier.weight(1f), textColor = Color(0xFFCCFF00)) {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://ko-fi.com/minjeuuu")))
                                }
                                CommunityActionBtn("GITHUB REPO", Color.White, Modifier.weight(1f)) {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/minjeuuu/BOUNZE")))
                                }
                            }
                        }

                        // Direct In-App GitHub Updater + Obtainium Support
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(tokens.palette.surface).border(2.2.dp, tokens.palette.ink, RoundedCornerShape(16.dp)).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("DIRECT UPDATES & DIAGNOSTICS", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CommunityActionBtn(if (checkingUpdate) "CHECKING..." else "CHECK GITHUB UPDATES", Color(0xFF7CD4FF), Modifier.weight(1f)) {
                                    if (!checkingUpdate) {
                                        checkingUpdate = true
                                        scope.launch {
                                            updateInfo = BounzeEcosystemAndCollector.checkLatestGitHubRelease(context, BuildConfig.VERSION_NAME)
                                            checkingUpdate = false
                                            onShowToast(
                                                when {
                                                    updateInfo == null -> "Could not reach GitHub Releases"
                                                    updateInfo!!.isNewerThanInstalled -> "New release ${updateInfo!!.tagName} available"
                                                    else -> "BOUNZE! ${BuildConfig.VERSION_NAME} is up to date"
                                                }
                                            )
                                        }
                                    }
                                }
                                CommunityActionBtn("SEND REPORT", Color(0xFFFFD84D), Modifier.weight(0.8f)) {
                                    val report = BounzeEcosystemAndCollector.buildDiagnosticReportText(context, BuildConfig.VERSION_NAME, tracks.size, activeThemeId, activeSkinId)
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "BOUNZE! Diagnostic Report v${BuildConfig.VERSION_NAME}")
                                        putExtra(Intent.EXTRA_TEXT, report)
                                    }
                                    context.startActivity(Intent.createChooser(share, "Send Diagnostic Report"))
                                }
                            }
                            updateInfo?.let { info ->
                                Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(tokens.palette.surface2).padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Latest Release: ${info.tagName} | Obtainium: ${if (info.obtainiumInstalled) "Detected" else "Available"}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink)
                                    if (info.apkDownloadUrl.isNotBlank()) {
                                        CommunityActionBtn("DOWNLOAD APK (${info.tagName})", Color(0xFFCCFF00), Modifier.fillMaxWidth()) {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.apkDownloadUrl)))
                                        }
                                    }
                                }
                            }
                        }

                        // Live Announcements Feed
                        if (announcements.isNotEmpty()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(tokens.palette.surface).border(2.2.dp, tokens.palette.ink, RoundedCornerShape(16.dp)).padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("ANNOUNCEMENTS", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink)
                                announcements.take(4).forEach { ann ->
                                    Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(tokens.palette.surface2).padding(10.dp)) {
                                        Text("${ann.badge} | ${ann.title}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink)
                                        Text(ann.body, style = MaterialTheme.typography.bodySmall, color = tokens.palette.inkMuted)
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(tokens.palette.surface).border(2.2.dp, tokens.palette.ink, RoundedCornerShape(16.dp)).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("PHYSICAL EDITION & NFC VAULT", style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = tokens.palette.ink)
                            OutlinedTextField(value = newAlbum, onValueChange = { newAlbum = it }, label = { Text("Album / Release Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = newArtist, onValueChange = { newArtist = it }, label = { Text("Artist") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = newCards, onValueChange = { newCards = it }, label = { Text("Owned Photocards / Inclusions (comma-separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("CD", "VINYL", "CASSETTE", "PHOTOBOOK").forEach { fmt ->
                                    CommunityActionBtn(fmt, if (newFormat == fmt) Color(0xFFCCFF00) else tokens.palette.surface2, Modifier.weight(1f)) { newFormat = fmt }
                                }
                            }
                            CommunityActionBtn("ADD TO VAULT + GENERATE NFC URI", Color(0xFFFF9DE2), Modifier.fillMaxWidth()) {
                                if (newAlbum.isNotBlank()) {
                                    BounzeEcosystemAndCollector.savePhysicalVaultItem(
                                        context,
                                        PhysicalReleaseVaultItem(
                                            id = UUID.randomUUID().toString(),
                                            albumTitle = newAlbum.trim(),
                                            artistName = newArtist.trim(),
                                            format = newFormat,
                                            nfcUri = BounzeEcosystemAndCollector.buildNfcAlbumUri(newArtist.trim(), newAlbum.trim()),
                                            photocardsOwned = newCards.split(",").map { it.trim() }.filter { it.isNotBlank() }
                                        )
                                    )
                                    newAlbum = ""; newArtist = ""; newCards = ""
                                    onShowToast("Added to Physical Collector Vault")
                                }
                            }
                        }

                        vault.forEach { item ->
                            Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(tokens.palette.surface).border(2.dp, Color(0xFF111111), RoundedCornerShape(14.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${item.format} | ${item.albumTitle} - ${item.artistName}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink)
                                Text("NFC URI: ${item.nfcUri}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = tokens.palette.accent)
                                if (item.photocardsOwned.isNotEmpty()) {
                                    Text("Inclusions: ${item.photocardsOwned.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                                }
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            Text("DUPLICATE TRACKS & QUALITY UPGRADER (${duplicates.size} GROUPS)", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink)
                        }
                        if (duplicates.isEmpty()) {
                            item {
                                Text("Your library has zero duplicate track copies.", style = MaterialTheme.typography.bodyMedium, color = tokens.palette.inkMuted)
                            }
                        } else {
                            items(duplicates, key = { it.normalizedKey }) { grp ->
                                Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(tokens.palette.surface).border(2.dp, tokens.palette.ink, RoundedCornerShape(14.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    grp.tracks.forEach { t ->
                                        val keep = t.id == grp.recommendedKeepId
                                        Text(
                                            text = "${if (keep) "[BEST] " else ""}${t.title} | ${t.codec} ${t.bitrateKbps}kbps (${t.sampleRateHz}Hz)",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = if (keep) FontWeight.Black else FontWeight.Normal),
                                            color = if (keep) tokens.palette.accent else tokens.palette.ink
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
        }
    }
}

@Composable
private fun CommunityActionBtn(
    label: String,
    bg: Color,
    modifier: Modifier = Modifier,
    textColor: Color = Color(0xFF111111),
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Box(
        modifier = modifier
            .padding(end = 2.5.dp, bottom = 2.5.dp)
            .drawBehind {
                val off = 2.5.dp.toPx()
                val rad = 10.dp.toPx()
                drawRoundRect(
                    color = Color(0xFF111111),
                    topLeft = Offset(off, off),
                    size = size,
                    cornerRadius = CornerRadius(rad, rad)
                )
            }
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = textColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
