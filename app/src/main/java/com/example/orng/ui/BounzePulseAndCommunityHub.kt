package com.example.orng.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Logout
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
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
                title = "LISTENING STATS",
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
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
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
                            Text(trk.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                            Text(trk.artist, style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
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
                        Text(artist, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), softWrap = false)
                        Text("$plays plays", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.inkMuted, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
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
                        Text(alb, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), softWrap = false)
                        Text("$plays plays", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont), color = tokens.palette.inkMuted, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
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
    var manualDiscordToken by remember(scrobble.discordUserToken) { mutableStateOf(scrobble.discordUserToken) }
    var showDiscordLoginWebView by remember { mutableStateOf(false) }
    var showAdvancedDiscord by remember { mutableStateOf(false) }
    val discordGatewayLive by BounzeSocialAndScrobbleEngine.discordGatewayConnected.collectAsState()
    val communityScope = rememberCoroutineScope()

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
                        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp), color = if (sel) Color(0xFF111111) else tokens.palette.ink, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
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
                        // Direct In-App Discord Sign-In & Live Gateway RPC Card (NO paste-only restriction!)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(tokens.palette.surface)
                                .border(2.4.dp, tokens.palette.ink, RoundedCornerShape(16.dp))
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
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF5865F2))
                                            .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Headset, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                    Column {
                                        Text(
                                            text = "DISCORD RICH PRESENCE",
                                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                            color = tokens.palette.ink,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "Live 'Listening to BOUNZE!' status on your Discord profile",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.palette.inkMuted
                                        )
                                    }
                                }
                                if (scrobble.discordUserToken.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(if (discordGatewayLive) Color(0xFFCCFF00) else Color(0xFFFFD84D))
                                            .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(7.dp))
                                            .padding(horizontal = 7.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = if (discordGatewayLive) "RPC LIVE" else "CONNECTED",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.5.sp),
                                            color = Color(0xFF111111)
                                        )
                                    }
                                }
                            }

                            if (scrobble.discordUserToken.isNotBlank()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(tokens.palette.surface2)
                                        .border(1.8.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (scrobble.discordAvatarUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = scrobble.discordAvatarUrl,
                                            contentDescription = scrobble.discordUsername,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .border(2.dp, Color(0xFF111111), CircleShape)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF5865F2))
                                                .border(2.dp, Color(0xFF111111), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = scrobble.discordDisplayName.ifBlank { scrobble.discordUsername.ifBlank { "Discord Account" } },
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black),
                                            color = tokens.palette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            softWrap = false,
                                        )
                                        Text(
                                            text = if (scrobble.discordUsername.isNotBlank()) "@${scrobble.discordUsername}" else "Signed in directly via BOUNZE!",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                            color = tokens.palette.inkMuted
                                        )
                                    }
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF22C55E), modifier = Modifier.size(20.dp))
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CommunityActionBtn(
                                        label = if (scrobble.discordRpcEnabled) "LIVE RPC: ON" else "LIVE RPC: OFF",
                                        bg = if (scrobble.discordRpcEnabled) Color(0xFFCCFF00) else tokens.palette.surface2,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        val nextOn = !scrobble.discordRpcEnabled
                                        BounzeSocialAndScrobbleEngine.updateScrobbleConfig(context) { it.copy(discordRpcEnabled = nextOn) }
                                        if (nextOn && currentTrack != null) {
                                            BounzeSocialAndScrobbleEngine.updateDiscordNowPlaying(
                                                title = currentTrack.title,
                                                artist = currentTrack.artist,
                                                album = currentTrack.album,
                                                durationMs = currentTrack.durationMs
                                            )
                                        }
                                        onShowToast(if (nextOn) "Discord Live Rich Presence enabled" else "Discord Rich Presence paused")
                                    }
                                    CommunityActionBtn(
                                        label = "SYNC NOW",
                                        bg = Color(0xFF7CD4FF),
                                        modifier = Modifier.weight(0.85f)
                                    ) {
                                        val tr = currentTrack
                                        if (tr != null) {
                                            BounzeSocialAndScrobbleEngine.updateDiscordNowPlaying(tr.title, tr.artist, tr.album, tr.durationMs)
                                            onShowToast("Updated Discord status: ${tr.title}")
                                        } else {
                                            BounzeSocialAndScrobbleEngine.updateDiscordNowPlaying("BOUNZE! Hi-Res Studio", "Idle", "", 0L)
                                            onShowToast("Connected to Discord Gateway RPC")
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFFFFD6DF))
                                        .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                        .clickable {
                                            BounzeSocialAndScrobbleEngine.updateScrobbleConfig(context) {
                                                it.copy(
                                                    discordRpcEnabled = false,
                                                    discordUserToken = "",
                                                    discordUsername = "",
                                                    discordDisplayName = "",
                                                    discordAvatarUrl = ""
                                                )
                                            }
                                            manualDiscordToken = ""
                                            onShowToast("Signed out of Discord")
                                        }
                                        .padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Logout, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("SIGN OUT OF DISCORD", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                                }
                            } else {
                                Box(modifier = Modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .offset(x = 3.dp, y = 3.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFF111111))
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFF5865F2))
                                            .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                                            .clickable { showDiscordLoginWebView = true }
                                            .padding(vertical = 12.dp, horizontal = 14.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Login, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "SIGN IN WITH DISCORD",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                            color = Color.White
                                        )
                                    }
                                }
                                Text(
                                    text = "Show live track title, artist, album, and elapsed time on your Discord profile.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.palette.inkMuted
                                )
                            }

                            // Optional collapsible Advanced Webhook / Manual Token drawer
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showAdvancedDiscord = !showAdvancedDiscord }
                                    .padding(top = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ADVANCED: WEBHOOK OR MANUAL TOKEN",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                                    color = tokens.palette.inkMuted
                                )
                                Icon(
                                    imageVector = if (showAdvancedDiscord) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = "Toggle Advanced Discord",
                                    tint = tokens.palette.inkMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (showAdvancedDiscord) {
                                OutlinedTextField(
                                    value = manualDiscordToken,
                                    onValueChange = { manualDiscordToken = it },
                                    label = { Text("Discord Account Token (Optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = discordHook,
                                    onValueChange = { discordHook = it },
                                    label = { Text("Discord Channel Webhook URL (Optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                CommunityActionBtn("VERIFY & SAVE DISCORD ADVANCED", Color(0xFFFFD84D), Modifier.fillMaxWidth()) {
                                    val tok = manualDiscordToken.trim().trim('"')
                                    communityScope.launch {
                                        val prof = if (tok.length >= 20) BounzeSocialAndScrobbleEngine.fetchDiscordUserProfile(tok) else null
                                        BounzeSocialAndScrobbleEngine.updateScrobbleConfig(context) {
                                            it.copy(
                                                discordRpcEnabled = tok.isNotBlank() || discordHook.isNotBlank(),
                                                discordUserToken = tok,
                                                discordUsername = prof?.username ?: it.discordUsername,
                                                discordDisplayName = prof?.displayName ?: it.discordDisplayName,
                                                discordAvatarUrl = prof?.avatarUrl ?: it.discordAvatarUrl,
                                                discordWebhookUrl = discordHook.trim()
                                            )
                                        }
                                        onShowToast(
                                            if (prof != null) "Connected Discord as @${prof.username}"
                                            else "Discord advanced settings saved"
                                        )
                                    }
                                }
                            }
                        }

                        // ListenBrainz & Last.fm Scrobbling Card
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(tokens.palette.surface).border(2.2.dp, tokens.palette.ink, RoundedCornerShape(16.dp)).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("LISTENBRAINZ & LAST.FM SCROBBLING", style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = tokens.palette.ink)
                            OutlinedTextField(value = lbToken, onValueChange = { lbToken = it }, label = { Text("ListenBrainz User Token") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = lfmKey, onValueChange = { lfmKey = it }, label = { Text("Last.fm API Key") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            CommunityActionBtn("SAVE & ENABLE SCROBBLING", Color(0xFFCCFF00), Modifier.fillMaxWidth()) {
                                BounzeSocialAndScrobbleEngine.updateScrobbleConfig(context) {
                                    it.copy(
                                        listenBrainzEnabled = lbToken.isNotBlank(),
                                        listenBrainzToken = lbToken.trim(),
                                        lastFmEnabled = lfmKey.isNotBlank(),
                                        lastFmApiKey = lfmKey.trim()
                                    )
                                }
                                onShowToast("Scrobbling settings updated")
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
                            Text("OPEN AUX SPEAKER ARRAY ROLE", style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = tokens.palette.ink)
                            Text("Assign this device as Left, Right, Mono, or Full Stereo in a synced multi-device Open Aux array.", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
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
        if (showDiscordLoginWebView) {
            com.example.orng.auth.BounzeDiscordEdgeToEdgeLoginDialog(
                onTokenCaptured = { rawToken ->
                    showDiscordLoginWebView = false
                    val tok = rawToken.trim().trim('"')
                    manualDiscordToken = tok
                    communityScope.launch {
                        val prof = BounzeSocialAndScrobbleEngine.fetchDiscordUserProfile(tok)
                        BounzeSocialAndScrobbleEngine.updateScrobbleConfig(context) {
                            it.copy(
                                discordRpcEnabled = true,
                                discordUserToken = tok,
                                discordUsername = prof?.username.orEmpty(),
                                discordDisplayName = prof?.displayName.orEmpty(),
                                discordAvatarUrl = prof?.avatarUrl.orEmpty()
                            )
                        }
                        currentTrack?.let { tr ->
                            BounzeSocialAndScrobbleEngine.updateDiscordNowPlaying(tr.title, tr.artist, tr.album, tr.durationMs)
                        }
                        onShowToast(
                            if (prof != null) "Signed in to Discord as @${prof.username}"
                            else "Discord signed in! Rich Presence enabled."
                        )
                    }
                },
                onDismiss = { showDiscordLoginWebView = false }
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InAppDiscordAuthDialog(
    onTokenCaptured: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    var statusText by remember { mutableStateOf("Loading Discord login...") }
    var loadProgress by remember { mutableIntStateOf(10) }
    var capturedOnce by remember { mutableStateOf(false) }
    var useDesktopUa by remember { mutableStateOf(false) }
    var showManualFallback by remember { mutableStateOf(false) }
    var manualTokenInput by remember { mutableStateOf("") }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    fun looksLikeDiscordUserToken(raw: String): Boolean {
        val t = raw.trim().trim('"')
        if (t.length < 50 || t.length > 220) return false
        if (t.startsWith("Basic ", true) || t.startsWith("Bot ", true) || t.startsWith("Bearer ", true)) return false
        if (t.startsWith("mfa.")) return t.length >= 60
        val parts = t.split('.')
        return parts.size == 3 && parts[0].length >= 16 && parts[1].length >= 5 && parts[2].length >= 20 &&
            parts.all { seg -> seg.all { ch -> ch.isLetterOrDigit() || ch == '_' || ch == '-' } }
    }

    // Safe post-login read-only extractor (NEVER mutates fetch/XHR/WebSocket during /login or captcha!)
    val postLoginReadJs = remember {
        """
        (function() {
          try {
            function sendTok(tok) {
              if (!tok) return;
              var clean = String(tok).replace(/^"+|"+$/g, '').trim();
              if (clean.length >= 50 && window.BounzeDiscordAuth) {
                try { window.BounzeDiscordAuth.onToken(clean); } catch(e) {}
              }
            }
            try {
              if (window.localStorage) {
                var d = window.localStorage.getItem('token');
                if (d) sendTok(d);
              }
            } catch(e) {}
            try {
              var f = document.createElement('iframe');
              f.style.display = 'none';
              if (document.body) {
                document.body.appendChild(f);
                var t = f.contentWindow && f.contentWindow.localStorage && f.contentWindow.localStorage.getItem('token');
                document.body.removeChild(f);
                if (t) sendTok(t);
              }
            } catch(e) {}
          } catch(e) {}
        })();
        """.trimIndent()
    }

    fun buildSafeChromeUa(ctx: android.content.Context, desktop: Boolean): String {
        return if (desktop) {
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
        } else {
            // Strip "; wv" from the device's genuine WebView UA so TLS fingerprint + UA match Cloudflare 100%
            val nativeUa = runCatching { WebSettings.getDefaultUserAgent(ctx) }.getOrDefault("")
            nativeUa
                .replace("; wv", "")
                .replace(Regex("""Version/\d+\.\d+\s+"""), "")
                .ifBlank {
                    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
                }
        }
    }

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = false) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                BrutalModalTopHeader(
                    title = "SIGN IN WITH DISCORD",
                    subtitle = statusText.uppercase(Locale.US),
                    headerBg = Color(0xFF5865F2),
                    onClose = onDismiss
                )

                if (loadProgress in 1..99 && !showManualFallback) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(Color(0xFF1E1F22))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(loadProgress / 100f)
                                .height(3.dp)
                                .background(Color(0xFFCCFF00))
                        )
                    }
                }

                if (showManualFallback) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Text(
                            text = "DIRECT TOKEN SIGN-IN",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = tokens.palette.ink
                        )
                        Text(
                            text = "If Discord captcha is blocked on your network, paste your Discord user token below or switch back to Web Login.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.palette.inkMuted
                        )
                        androidx.compose.material3.OutlinedTextField(
                            value = manualTokenInput,
                            onValueChange = { manualTokenInput = it },
                            label = { Text("Discord Token") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        CommunityActionBtn("CONNECT DISCORD TOKEN", Color(0xFFCCFF00), Modifier.fillMaxWidth()) {
                            val clean = manualTokenInput.trim().trim('"')
                            if (clean.length >= 20) {
                                capturedOnce = true
                                onTokenCaptured(clean)
                            } else {
                                statusText = "Paste a valid Discord token"
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(Color(0xFF313338))
                    ) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    // Explicit MATCH_PARENT + dark surface prevents blank 0px WebView inside Compose Dialog
                                    layoutParams = android.view.ViewGroup.LayoutParams(
                                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                                        android.view.ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                    setBackgroundColor(android.graphics.Color.parseColor("#313338"))
                                    isFocusable = true
                                    isFocusableInTouchMode = true
                                    webViewRef = this

                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.databaseEnabled = true
                                    settings.useWideViewPort = true
                                    settings.loadWithOverviewMode = true
                                    settings.mediaPlaybackRequiresUserGesture = false
                                    settings.javaScriptCanOpenWindowsAutomatically = true
                                    settings.setSupportMultipleWindows(false)
                                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                                    settings.userAgentString = buildSafeChromeUa(ctx, useDesktopUa)

                                    val cm = CookieManager.getInstance()
                                    cm.setAcceptCookie(true)
                                    cm.setAcceptThirdPartyCookies(this, true)

                                    val deliverToken: (String) -> Unit = { candidate ->
                                        val clean = candidate.trim().trim('"')
                                        if (!capturedOnce && looksLikeDiscordUserToken(clean)) {
                                            capturedOnce = true
                                            post {
                                                statusText = "Account verified! Connecting RPC..."
                                                onTokenCaptured(clean)
                                            }
                                        }
                                    }

                                    addJavascriptInterface(object {
                                        @JavascriptInterface
                                        fun onToken(tok: String?) {
                                            if (!tok.isNullOrBlank()) deliverToken(tok)
                                        }
                                    }, "BounzeDiscordAuth")

                                    webChromeClient = object : WebChromeClient() {
                                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                            loadProgress = newProgress
                                            if (newProgress >= 100 && statusText.startsWith("Loading")) {
                                                statusText = "Sign in to your Discord account below"
                                            }
                                        }
                                    }

                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(
                                            view: WebView?,
                                            request: WebResourceRequest?
                                        ): Boolean {
                                            val target = request?.url?.toString().orEmpty()
                                            if (target.startsWith("discord://", true) ||
                                                target.startsWith("intent://", true) ||
                                                target.startsWith("market://", true) ||
                                                target.contains("play.google.com/store", true)
                                            ) {
                                                view?.loadUrl("https://discord.com/channels/@me")
                                                return true
                                            }
                                            return false
                                        }

                                        override fun shouldInterceptRequest(
                                            view: WebView?,
                                            request: WebResourceRequest?
                                        ): WebResourceResponse? {
                                            val urlStr = request?.url?.toString().orEmpty()
                                            if (urlStr.contains("discord.com/api/", ignoreCase = true)) {
                                                val auth = request?.requestHeaders?.entries
                                                    ?.firstOrNull { it.key.equals("Authorization", ignoreCase = true) }
                                                    ?.value
                                                if (!auth.isNullOrBlank()) {
                                                    deliverToken(auth)
                                                }
                                            }
                                            return super.shouldInterceptRequest(view, request)
                                        }

                                        override fun onReceivedError(
                                            view: WebView?,
                                            request: WebResourceRequest?,
                                            error: android.webkit.WebResourceError?
                                        ) {
                                            if (request?.isForMainFrame == true) {
                                                statusText = "Connection issue (${error?.description ?: "retrying"}). Try Desktop/Reset."
                                            }
                                        }

                                        override fun onRenderProcessGone(
                                            view: WebView?,
                                            detail: android.webkit.RenderProcessGoneDetail?
                                        ): Boolean {
                                            statusText = "WebView restarted. Tap Reload."
                                            return true
                                        }

                                        override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                                            super.doUpdateVisitedHistory(view, url, isReload)
                                            if (url != null && (url.contains("/channels/") || url.contains("/app"))) {
                                                statusText = "Signed in! Syncing Discord token..."
                                                view?.evaluateJavascript(postLoginReadJs, null)
                                            }
                                        }

                                        override fun onPageFinished(view: WebView?, url: String?) {
                                            super.onPageFinished(view, url)
                                            loadProgress = 100
                                            if (url != null && (url.contains("/channels/") || url.contains("/app"))) {
                                                statusText = "Signed in! Syncing Discord token..."
                                                view?.evaluateJavascript(postLoginReadJs, null)
                                            } else if (statusText.startsWith("Loading")) {
                                                statusText = "Sign in to your Discord account below"
                                            }
                                        }
                                    }
                                    loadUrl("https://discord.com/login")
                                }
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.palette.surface)
                        .border(1.8.dp, tokens.palette.borderColor)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (useDesktopUa) Color(0xFFCCFF00) else tokens.palette.surface2)
                            .border(1.5.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                            .clickable {
                                showManualFallback = false
                                useDesktopUa = !useDesktopUa
                                webViewRef?.let { wv ->
                                    wv.settings.userAgentString = buildSafeChromeUa(wv.context, useDesktopUa)
                                    statusText = if (useDesktopUa) "Loading Desktop Discord..." else "Loading Mobile Discord..."
                                    wv.loadUrl("https://discord.com/login")
                                }
                            }
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (useDesktopUa) "DESKTOP" else "MOBILE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.5.sp
                            ),
                            color = if (useDesktopUa) Color(0xFF111111) else tokens.palette.ink
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (showManualFallback) Color(0xFFFF9DE2) else tokens.palette.surface2)
                            .border(1.5.dp, tokens.palette.borderColor, RoundedCornerShape(8.dp))
                            .clickable { showManualFallback = !showManualFallback }
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (showManualFallback) "WEB LOGIN" else "TOKEN",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.5.sp
                            ),
                            color = if (showManualFallback) Color(0xFF111111) else tokens.palette.ink
                        )
                    }

                    Spacer(Modifier.weight(1f))

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF7CD4FF))
                            .border(1.5.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                            .clickable {
                                showManualFallback = false
                                capturedOnce = false
                                loadProgress = 15
                                statusText = "Clearing session & reloading Discord..."
                                CookieManager.getInstance().removeAllCookies {
                                    CookieManager.getInstance().flush()
                                    webViewRef?.clearCache(true)
                                    webViewRef?.loadUrl("https://discord.com/login")
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "RESET",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.5.sp
                            ),
                            color = Color(0xFF111111)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full-screen Collector Vault (Physical CD/Vinyl/Photocards + NFC Tap-to-Play),
 * Live Announcements, Direct GitHub Release Updater, and Complete About / Ko-fi / Diagnostic Report.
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
                subtitle = "v${BuildConfig.VERSION_NAME} | MADE BY MATTHEW CORPUZ",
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
                        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp), color = if (sel) Color(0xFF111111) else tokens.palette.ink, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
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
                            Text("Made by Matthew Corpuz. Open-source Neo-Brutalist audiophile music, live lyrics, radio, and broadcast platform for Android.", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = Color(0xFF111111))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CommunityActionBtn("SUPPORT ON KO-FI", Color(0xFF111111), Modifier.weight(1f), textColor = Color(0xFFCCFF00)) {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://ko-fi.com/minjeuuu")))
                                }
                                CommunityActionBtn("GITHUB REPO", Color.White, Modifier.weight(1f)) {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/minjeuuu/BOUNZE")))
                                }
                            }
                        }

                        // Direct In-App GitHub Release Updater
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
                                    Text("Latest Release: ${info.tagName}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink)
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
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = textColor, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
    }
}
