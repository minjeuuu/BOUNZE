package com.example.orng.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.auth.GoogleAccountSnapshot
import com.example.orng.data.TrackEntity
import com.example.orng.online.BounzeArtistClickLock
import com.example.orng.online.BounzeMultiServicePlaylistEngine
import com.example.orng.online.ConnectedServicePlaylist
import com.example.orng.online.ConnectedServicesSyncSnapshot
import com.example.orng.online.DownloadTaskProgress
import com.example.orng.online.OfflineDownloadItem
import com.example.orng.online.SavedYouTubeTrackDoc
import com.example.orng.online.StreamAlbumDetailScreen
import com.example.orng.online.StreamArtistDetailScreen
import com.example.orng.online.StreamingServiceSource
import com.example.orng.online.YouTubeCatalogService
import com.example.orng.online.YtAlbumItem
import com.example.orng.online.YtArtistItem
import com.example.orng.online.YtMusicItem
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.util.Locale

private val HubBg = Color(0xFF0B0C10)
private val HubSurface = Color(0xFF171922)
private val HubElevated = Color(0xFF202330)
private val HubAccent = Color(0xFFFA2D48)
private val HubInk = Color(0xFFFAF9F6)

private enum class HubSectionTab(val id: String, val label: String) {
    HOME("HOME", "Home"),
    EXPLORE("EXPLORE", "Explore"),
    LIBRARY("LIBRARY", "Library")
}

private enum class ExploreCategoryTab(val label: String) {
    CHARTS("Charts"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    PLAYLISTS("Playlists"),
    VIDEOS("Videos")
}

private data class EditorialMixCard(
    val title: String,
    val subtitle: String,
    val query: String,
    val startColor: Color,
    val endColor: Color,
    val styleIdx: Int
)

private val editorialMixCards = listOf(
    EditorialMixCard("Today's Hits", "Global Pop & Chart", "pop hits 2026 official audio", Color(0xFFE91E63), Color(0xFF6A1B9A), 0),
    EditorialMixCard("K-Pop Spotlight", "Seoul & Global", "kpop hit songs official audio", Color(0xFF00B4D8), Color(0xFF3A0CA3), 1),
    EditorialMixCard("Mandopop & C-Pop", "UNINE, R1SE & Hits", "cpop hit songs official audio", Color(0xFFFF4D6D), Color(0xFFB5179E), 2),
    EditorialMixCard("Tokyo Pop", "J-Pop & Anime Sound", "jpop hit songs official audio", Color(0xFFFF7B00), Color(0xFFD00000), 3),
    EditorialMixCard("Eurovision Mix", "ESC & JESC Favorites", "eurovision song contest official", Color(0xFF4361EE), Color(0xFF7209B7), 0),
    EditorialMixCard("Chill & Late Night", "Smooth & Atmospheric", "late night r&b chill pop", Color(0xFF2A9D8F), Color(0xFF1D3557), 1)
)

private val featuredArtistNames = listOf(
    "Adele", "Freya Skye", "UNINE", "R1SE", "Seventeen", "RIIZE", "Lady Gaga", "Ariana Grande"
)

private fun formatHubDuration(sec: Long): String {
    if (sec <= 0L) return ""
    val m = sec / 60L
    val s = sec % 60L
    return if (s < 10L) "$m:0$s" else "$m:$s"
}

private fun cleanHubSubtitle(artist: String, album: String, title: String): String {
    val cleanArtist = artist.replace(" - Topic", "", ignoreCase = true).trim()
    val rawAlbum = album.trim()
    val badAlbum = rawAlbum.isBlank() ||
        rawAlbum.equals("Official Audio", ignoreCase = true) ||
        rawAlbum.equals("Official Music Video", ignoreCase = true) ||
        rawAlbum.equals("Music Video", ignoreCase = true) ||
        rawAlbum.equals("Top Song", ignoreCase = true) ||
        rawAlbum.equals("YouTube Music", ignoreCase = true) ||
        rawAlbum.equals(title, ignoreCase = true) ||
        rawAlbum.equals(cleanArtist, ignoreCase = true)
    return listOfNotNull(
        cleanArtist.takeIf { it.isNotBlank() },
        rawAlbum.takeIf { !badAlbum }
    ).joinToString(" \u2022 ")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BounzeAppleMusicHubScreen(
    googleAccount: GoogleAccountSnapshot = GoogleAccountSnapshot(),
    cloudSaved: List<SavedYouTubeTrackDoc> = emptyList(),
    offlineDownloads: List<OfflineDownloadItem> = emptyList(),
    activeDownloads: Map<String, DownloadTaskProgress> = emptyMap(),
    onSignInGoogle: () -> Unit = {},
    onSignOutGoogle: () -> Unit = {},
    onPlayAudio: (YtMusicItem) -> Unit,
    onWatchVideo: (YtMusicItem) -> Unit,
    onSaveToLibrary: (YtMusicItem) -> Unit = {},
    onDownloadMedia: (YtMusicItem, Boolean) -> Unit = { _, _ -> },
    onPlayOfflineDownload: (OfflineDownloadItem) -> Unit = {},
    onDeleteOfflineDownload: (OfflineDownloadItem) -> Unit = {},
    onRemoveCloudSaved: (String) -> Unit = {},
    onShowToast: (String) -> Unit,
    externalPrimaryTab: String? = null,
    onExternalPrimaryTabChange: ((String) -> Unit)? = null,
    onExitHubToLocal: (() -> Unit)? = null,
    onOpenNowPlaying: () -> Unit = {},
    localRecentTracks: List<TrackEntity> = emptyList(),
    onPlayLocalTrack: ((TrackEntity) -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val isTablet = screenWidthDp >= 720

    var activeSection by remember { mutableStateOf(HubSectionTab.HOME) }
    var exploreTab by remember { mutableStateOf(ExploreCategoryTab.CHARTS) }
    var libraryFilter by remember { mutableStateOf("ALL") }

    LaunchedEffect(externalPrimaryTab) {
        val mapped = when (externalPrimaryTab?.uppercase(Locale.US)) {
            "HOME" -> HubSectionTab.HOME
            "EXPLORE" -> HubSectionTab.EXPLORE
            "LIBRARY" -> HubSectionTab.LIBRARY
            else -> null
        }
        if (mapped != null && mapped != activeSection) {
            activeSection = mapped
        }
    }

    fun selectSection(next: HubSectionTab) {
        activeSection = next
        onExternalPrimaryTabChange?.invoke(next.id)
    }

    var chartTracks by remember { mutableStateOf<List<YtMusicItem>>(emptyList()) }
    var exploreAlbums by remember { mutableStateOf<List<YtAlbumItem>>(emptyList()) }
    var exploreArtists by remember { mutableStateOf<List<YtArtistItem>>(emptyList()) }
    var exploreVideos by remember { mutableStateOf<List<YtMusicItem>>(emptyList()) }
    var catalogRefreshing by remember { mutableStateOf(false) }

    var connectedServices by remember { mutableStateOf(ConnectedServicesSyncSnapshot()) }
    var serviceSyncLoading by remember { mutableStateOf(false) }
    var openedPlaylist by remember { mutableStateOf<ConnectedServicePlaylist?>(null) }
    var openedPlaylistTracks by remember { mutableStateOf<List<YtMusicItem>>(emptyList()) }
    var loadingPlaylistTracks by remember { mutableStateOf(false) }

    var showConnectServicesSheet by remember { mutableStateOf(false) }
    var spotifyTokenInput by remember { mutableStateOf("") }
    var appleUserTokenInput by remember { mutableStateOf("") }
    var appleDevTokenInput by remember { mutableStateOf("") }
    var importUrlInput by remember { mutableStateOf("") }

    var activeArtistDetail by remember { mutableStateOf<YtArtistItem?>(null) }
    var activeAlbumDetail by remember { mutableStateOf<YtAlbumItem?>(null) }
    var returnToArtist by remember { mutableStateOf<YtArtistItem?>(null) }
    var selectedTrackSheet by remember { mutableStateOf<YtMusicItem?>(null) }

    suspend fun loadCatalogDiscovery(force: Boolean = false) {
        catalogRefreshing = true
        coroutineScope {
            val songsDef = async {
                runCatching { YouTubeCatalogService.searchOfficialSongs("top hits 2026", maxItems = 24) }
                    .getOrDefault(emptyList())
            }
            val albumsDef = async {
                runCatching { YouTubeCatalogService.searchAlbums("top pop albums 2026", maxItems = 24) }
                    .getOrDefault(emptyList())
            }
            val videosDef = async {
                runCatching { YouTubeMusicService.searchMusic("official music video hits", videosOnly = true) }
                    .getOrDefault(emptyList())
            }
            val artistsDef = async {
                featuredArtistNames.take(6).mapNotNull { name ->
                    runCatching {
                        YouTubeCatalogService.searchArtists(name).firstOrNull {
                            it.name.equals(name, ignoreCase = true) || it.name.contains(name, ignoreCase = true)
                        } ?: YtArtistItem(browseId = "", name = name, subscribersText = "Artist", thumbnailUrl = "")
                    }.getOrNull()
                }
            }
            val sHits = songsDef.await()
            if (sHits.isNotEmpty() || force) chartTracks = sHits
            val aHits = albumsDef.await()
            if (aHits.isNotEmpty() || force) exploreAlbums = aHits
            val vHits = videosDef.await()
            if (vHits.isNotEmpty() || force) exploreVideos = vHits
            val arHits = artistsDef.await()
            if (arHits.isNotEmpty() || force) exploreArtists = arHits
        }
        catalogRefreshing = false
    }

    suspend fun syncConnectedServices(force: Boolean = true) {
        serviceSyncLoading = true
        connectedServices = runCatching {
            BounzeMultiServicePlaylistEngine.fetchAllConnectedPlaylists(context, forceRefresh = force)
        }.getOrDefault(ConnectedServicesSyncSnapshot())
        serviceSyncLoading = false
    }

    LaunchedEffect(Unit) {
        loadCatalogDiscovery(force = false)
        syncConnectedServices(force = false)
    }

    LaunchedEffect(false) {
        syncConnectedServices(force = true)
    }

    BackHandler(enabled = activeAlbumDetail != null || activeArtistDetail != null || openedPlaylist != null) {
        when {
            activeAlbumDetail != null -> {
                activeAlbumDetail = null
                if (returnToArtist != null) {
                    activeArtistDetail = returnToArtist
                    returnToArtist = null
                }
            }
            activeArtistDetail != null -> activeArtistDetail = null
            openedPlaylist != null -> openedPlaylist = null
        }
    }

    fun openPlaylistDetail(pl: ConnectedServicePlaylist) {
        openedPlaylist = pl
        openedPlaylistTracks = pl.tracks
        if (pl.tracks.isEmpty()) {
            scope.launch {
                loadingPlaylistTracks = true
                openedPlaylistTracks = BounzeMultiServicePlaylistEngine.fetchPlaylistTracksOnDemand(context, pl)
                loadingPlaylistTracks = false
            }
        }
    }

    fun openArtistPage(art: YtArtistItem) {
        BounzeArtistClickLock.recordArtistTap(art.name, art.browseId, art.thumbnailUrl)
        returnToArtist = null
        activeAlbumDetail = null
        activeArtistDetail = art
    }

    val cloudAsItems = remember(cloudSaved) {
        cloudSaved.map { doc ->
            YtMusicItem(
                videoId = doc.videoId,
                title = doc.title,
                artist = doc.artist,
                album = "",
                durationSec = doc.durationSec,
                thumbnailUrl = doc.thumbnailUrl.orEmpty(),
                isVideo = false
            )
        }
    }

    val signedInFlag = false
    val accountLabel = googleAccount.displayName.orEmpty()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to Color(0xFF141724),
                    0.25f to HubBg,
                    1.0f to HubBg
                )
            )
    ) {
        LazyColumn(
            contentPadding = PaddingValues(bottom = navBarBottom + 156.dp),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // 1. APPLE MUSIC LARGE TITLE HEADER
            item(key = "hub_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = activeSection.label,
                            color = HubInk,
                            fontSize = 33.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.8).sp
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (onExitHubToLocal != null) {
                                Box(
                                    modifier = Modifier
                                        .height(34.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.09f))
                                        .clickable { onExitHubToLocal() }
                                        .padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Local", color = HubInk, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.09f))
                                    .clickable {
                                        scope.launch {
                                            loadCatalogDiscovery(force = true)
                                            syncConnectedServices(force = true)
                                        }
                                    }
                            ) {
                                if (catalogRefreshing || serviceSyncLoading) {
                                    CircularProgressIndicator(color = HubAccent, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                } else {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = HubInk, modifier = Modifier.size(17.dp))
                                }
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.09f))
                                    .clickable { showConnectServicesSheet = true }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = "Accounts & Playlists",
                                    tint = if (signedInFlag || connectedServices.isSpotifySignedIn || connectedServices.isAppleMusicSignedIn) HubAccent else HubInk.copy(alpha = 0.85f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HubSectionTab.entries.forEach { tab ->
                            val selected = activeSection == tab
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (selected) HubInk else Color.White.copy(alpha = 0.08f))
                                    .clickable { selectSection(tab) }
                                    .padding(horizontal = 16.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = tab.label,
                                    color = if (selected) Color(0xFF0E1016) else Color.White.copy(alpha = 0.78f),
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            when (activeSection) {
                HubSectionTab.HOME -> {
                    // CONTINUE LISTENING
                    if (localRecentTracks.isNotEmpty() || chartTracks.isNotEmpty()) {
                        item(key = "home_continue") {
                            Spacer(modifier = Modifier.height(10.dp))
                            HubSectionTitle("Continue Listening")
                            Spacer(modifier = Modifier.height(10.dp))

                            val leadLocal = localRecentTracks.firstOrNull()
                            if (leadLocal != null && onPlayLocalTrack != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(HubSurface)
                                        .clickable { onPlayLocalTrack(leadLocal) }
                                        .padding(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(HubElevated)
                                    ) {
                                        val art = leadLocal.artUri
                                        if (art != null && art.toString().isNotBlank()) {
                                            AsyncImage(model = art, contentDescription = leadLocal.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(leadLocal.title, color = HubInk, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(leadLocal.artist, color = Color.White.copy(alpha = 0.58f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(HubAccent)
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Resume", tint = Color.White, modifier = Modifier.size(22.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                            }

                            if (localRecentTracks.size > 1 && onPlayLocalTrack != null) {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    items(localRecentTracks.drop(1).take(10), key = { "rec_${it.id}" }) { trk ->
                                        Column(
                                            modifier = Modifier
                                                .width(142.dp)
                                                .clickable { onPlayLocalTrack(trk) }
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(1f)
                                                    .shadow(10.dp, RoundedCornerShape(12.dp), ambientColor = Color.Black, spotColor = Color.Black)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(HubElevated)
                                            ) {
                                                val art = trk.artUri
                                                if (art != null && art.toString().isNotBlank()) {
                                                    AsyncImage(model = art, contentDescription = trk.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(7.dp))
                                            Text(trk.title, color = HubInk, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(trk.artist, color = Color.White.copy(alpha = 0.56f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // CONNECTED STREAMING PLAYLISTS ON HOME (shows real playlists when signed in)
                    if (connectedServices.playlists.isNotEmpty()) {
                        item(key = "home_service_playlists") {
                            Spacer(modifier = Modifier.height(24.dp))
                            HubSectionTitle(
                                title = "Your Connected Playlists",
                                actionLabel = "Library",
                                onAction = { selectSection(HubSectionTab.LIBRARY) }
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(connectedServices.playlists.take(12), key = { "hp_${it.service.id}_${it.id}" }) { pl ->
                                    ConnectedPlaylistSquareCard(pl) { openPlaylistDetail(pl) }
                                }
                            }
                        }
                    }

                    // LISTEN AGAIN (clean 2-column Apple Music grid)
                    if (chartTracks.isNotEmpty()) {
                        item(key = "home_listen_again_hdr") {
                            Spacer(modifier = Modifier.height(24.dp))
                            HubSectionTitle("Listen Again")
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                        val gridItems = chartTracks.take(6)
                        val gCols = if (isTablet) 4 else 2
                        items(gridItems.chunked(gCols), key = { "la_row_${it.first().videoId}" }) { row ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 7.dp)
                            ) {
                                row.forEach { tr ->
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { onPlayAudio(tr) }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(1f)
                                                .shadow(10.dp, RoundedCornerShape(12.dp), ambientColor = Color.Black, spotColor = Color.Black)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(HubElevated)
                                        ) {
                                            if (tr.thumbnailUrl.startsWith("http")) {
                                                AsyncImage(
                                                    model = YouTubeCatalogService.upgradeArtworkUrl(tr.thumbnailUrl, 600),
                                                    contentDescription = tr.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(7.dp))
                                        Text(tr.title, color = HubInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(tr.artist.replace(" - Topic", "", ignoreCase = true), color = Color.White.copy(alpha = 0.56f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                repeat(gCols - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                            }
                        }
                    }

                    // ARTISTS FOR YOU
                    if (exploreArtists.isNotEmpty()) {
                        item(key = "home_artists") {
                            Spacer(modifier = Modifier.height(24.dp))
                            HubSectionTitle("Artists For You")
                            Spacer(modifier = Modifier.height(12.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                items(exploreArtists, key = { "ha_${it.name}" }) { art ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(96.dp)
                                            .clickable { openArtistPage(art) }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(92.dp)
                                                .clip(CircleShape)
                                                .background(HubElevated)
                                        ) {
                                            val img = YouTubeCatalogService.upgradeArtworkUrl(art.thumbnailUrl, 400, portraitFocus = true)
                                            if (img.startsWith("http")) {
                                                AsyncImage(model = img, contentDescription = art.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                            } else {
                                                Icon(Icons.Rounded.Person, contentDescription = null, tint = Color.White.copy(alpha = 0.42f), modifier = Modifier.size(34.dp).align(Alignment.Center))
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(7.dp))
                                        Text(art.name, color = HubInk, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }

                    // PLAYLISTS & MIXES
                    item(key = "home_mixes") {
                        Spacer(modifier = Modifier.height(24.dp))
                        HubSectionTitle("Playlists & Mixes")
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(editorialMixCards, key = { "mix_${it.title}" }) { mix ->
                                EditorialMixTile(mix) {
                                    scope.launch {
                                        catalogRefreshing = true
                                        val hits = runCatching { YouTubeCatalogService.searchOfficialSongs(mix.query, maxItems = 24) }.getOrDefault(emptyList())
                                        if (hits.isNotEmpty()) {
                                            chartTracks = hits
                                            onPlayAudio(hits.first())
                                        }
                                        catalogRefreshing = false
                                    }
                                }
                            }
                        }
                    }

                    // QUICK PICKS (clean hairline rows)
                    if (chartTracks.isNotEmpty()) {
                        item(key = "home_qp_hdr") {
                            Spacer(modifier = Modifier.height(24.dp))
                            HubSectionTitle("Quick Picks")
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        itemsIndexed(chartTracks.drop(2).take(10), key = { idx, tr -> "qp_${idx}_${tr.videoId}" }) { idx, tr ->
                            HubTrackRow(
                                item = tr,
                                indexNumber = idx + 1,
                                onPlay = { onPlayAudio(tr) },
                                onVideo = { onWatchVideo(tr.copy(isVideo = true)) },
                                onMore = { selectedTrackSheet = tr }
                            )
                        }
                    }
                }

                HubSectionTab.EXPLORE -> {
                    item(key = "explore_tabs") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(ExploreCategoryTab.entries) { et ->
                                val sel = exploreTab == et
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (sel) HubAccent else Color.White.copy(alpha = 0.08f))
                                        .clickable { exploreTab = et }
                                        .padding(horizontal = 15.dp, vertical = 7.dp)
                                ) {
                                    Text(et.label, color = if (sel) Color.White else Color.White.copy(alpha = 0.78f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    when (exploreTab) {
                        ExploreCategoryTab.CHARTS -> {
                            itemsIndexed(chartTracks, key = { i, t -> "ch_${i}_${t.videoId}" }) { idx, tr ->
                                HubTrackRow(
                                    item = tr,
                                    indexNumber = idx + 1,
                                    onPlay = { onPlayAudio(tr) },
                                    onVideo = { onWatchVideo(tr.copy(isVideo = true)) },
                                    onMore = { selectedTrackSheet = tr }
                                )
                            }
                        }

                        ExploreCategoryTab.ALBUMS -> {
                            val aCols = if (isTablet) 4 else 2
                            items(exploreAlbums.chunked(aCols), key = { "ea_${it.first().browseId}" }) { row ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 8.dp)
                                ) {
                                    row.forEach { alb ->
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable {
                                                    returnToArtist = null
                                                    activeArtistDetail = null
                                                    activeAlbumDetail = alb
                                                }
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(1f)
                                                    .shadow(10.dp, RoundedCornerShape(12.dp), ambientColor = Color.Black, spotColor = Color.Black)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(HubElevated)
                                            ) {
                                                val art = YouTubeCatalogService.upgradeArtworkUrl(alb.thumbnailUrl, 600)
                                                if (art.startsWith("http")) {
                                                    AsyncImage(model = art, contentDescription = alb.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(7.dp))
                                            Text(alb.title, color = HubInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(alb.artist, color = Color.White.copy(alpha = 0.56f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    repeat(aCols - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                                }
                            }
                        }

                        ExploreCategoryTab.ARTISTS -> {
                            val arCols = if (isTablet) 4 else 2
                            items(exploreArtists.chunked(arCols), key = { "ear_${it.first().name}" }) { row ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 10.dp)
                                ) {
                                    row.forEach { art ->
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { openArtistPage(art) }
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(116.dp)
                                                    .clip(CircleShape)
                                                    .background(HubElevated)
                                            ) {
                                                val img = YouTubeCatalogService.upgradeArtworkUrl(art.thumbnailUrl, 500, portraitFocus = true)
                                                if (img.startsWith("http")) {
                                                    AsyncImage(model = img, contentDescription = art.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                                } else {
                                                    Icon(Icons.Rounded.Person, contentDescription = null, tint = Color.White.copy(alpha = 0.42f), modifier = Modifier.size(44.dp).align(Alignment.Center))
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(art.name, color = HubInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    repeat(arCols - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                                }
                            }
                        }

                        ExploreCategoryTab.PLAYLISTS -> {
                            items(editorialMixCards, key = { "ep_${it.title}" }) { mix ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 7.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(HubSurface)
                                        .clickable {
                                            scope.launch {
                                                val hits = runCatching { YouTubeCatalogService.searchOfficialSongs(mix.query, maxItems = 24) }.getOrDefault(emptyList())
                                                if (hits.isNotEmpty()) {
                                                    chartTracks = hits
                                                    exploreTab = ExploreCategoryTab.CHARTS
                                                }
                                            }
                                        }
                                        .padding(12.dp)
                                ) {
                                    EditorialMixTile(mix, width = 82.dp, height = 82.dp) {}
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(mix.title, color = HubInk, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                        Text(mix.subtitle, color = Color.White.copy(alpha = 0.58f), fontSize = 13.sp)
                                    }
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = Color.White.copy(alpha = 0.45f))
                                }
                            }
                        }

                        ExploreCategoryTab.VIDEOS -> {
                            items(exploreVideos, key = { "ev_${it.videoId}" }) { vid ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onWatchVideo(vid.copy(isVideo = true)) }
                                        .padding(horizontal = 20.dp, vertical = 9.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(122.dp)
                                            .aspectRatio(16f / 9f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(HubElevated)
                                    ) {
                                        if (vid.thumbnailUrl.startsWith("http")) {
                                            AsyncImage(model = vid.thumbnailUrl, contentDescription = vid.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(vid.title, color = HubInk, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text(vid.artist.replace(" - Topic", "", ignoreCase = true), color = Color.White.copy(alpha = 0.56f), fontSize = 12.sp, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }

                HubSectionTab.LIBRARY -> {
                    // CONNECTED SERVICES BAR (YouTube Music, Spotify, Apple Music)
                    item(key = "connected_services_bar") {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                        ) {
                            ServiceStatusPill(
                                name = "YouTube Music",
                                connected = signedInFlag,
                                accentColor = Color(0xFFFF3B30),
                                onClick = {
                                    if (signedInFlag) scope.launch { syncConnectedServices(true) }
                                    else onSignInGoogle()
                                },
                                modifier = Modifier.weight(1f)
                            )
                            ServiceStatusPill(
                                name = "Spotify",
                                connected = connectedServices.isSpotifySignedIn,
                                accentColor = Color(0xFF1DB954),
                                onClick = { showConnectServicesSheet = true },
                                modifier = Modifier.weight(1f)
                            )
                            ServiceStatusPill(
                                name = "Apple Music",
                                connected = connectedServices.isAppleMusicSignedIn,
                                accentColor = HubAccent,
                                onClick = { showConnectServicesSheet = true },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(horizontal = 20.dp)) {
                            listOf("ALL" to "Playlists (${connectedServices.playlists.size})", "SAVED" to "Saved (${cloudAsItems.size})", "OFFLINE" to "Offline (${offlineDownloads.size})").forEach { (key, lbl) ->
                                val sel = libraryFilter == key
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (sel) HubInk else Color.White.copy(alpha = 0.08f))
                                        .clickable { libraryFilter = key }
                                        .padding(horizontal = 14.dp, vertical = 7.dp)
                                ) {
                                    Text(lbl, color = if (sel) Color(0xFF0E1016) else Color.White.copy(alpha = 0.78f), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    if (libraryFilter == "ALL") {
                        item(key = "lib_connect_banner") {
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(HubSurface)
                                    .clickable { showConnectServicesSheet = true }
                                    .padding(14.dp)
                            ) {
                                Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = HubAccent, modifier = Modifier.size(24.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (signedInFlag || connectedServices.isSpotifySignedIn || connectedServices.isAppleMusicSignedIn)
                                            "Manage Connected Streaming Accounts"
                                        else
                                            "Connect YouTube Music, Spotify, or Apple Music",
                                        color = HubInk,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (accountLabel.isNotBlank()) "Signed in: $accountLabel" else "Sign in or link playlists to sync your real playlists",
                                        color = Color.White.copy(alpha = 0.56f),
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text("Connect", color = HubAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (connectedServices.playlists.isNotEmpty()) {
                            item(key = "lib_real_playlists_hdr") {
                                Spacer(modifier = Modifier.height(20.dp))
                                HubSectionTitle("Your Real Playlists")
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                            val pCols = if (isTablet) 4 else 2
                            items(connectedServices.playlists.chunked(pCols), key = { "pl_row_${it.first().id}" }) { row ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 8.dp)
                                ) {
                                    row.forEach { pl ->
                                        ConnectedPlaylistSquareCard(pl, modifier = Modifier.weight(1f)) {
                                            openPlaylistDetail(pl)
                                        }
                                    }
                                    repeat(pCols - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                                }
                            }
                        }
                    }

                    if (libraryFilter == "SAVED") {
                        itemsIndexed(cloudAsItems, key = { i, it -> "sv_${i}_${it.videoId}" }) { _, item ->
                            HubTrackRow(
                                item = item,
                                indexNumber = null,
                                onPlay = { onPlayAudio(item) },
                                onVideo = { onWatchVideo(item.copy(isVideo = true)) },
                                onMore = { selectedTrackSheet = item }
                            )
                        }
                    }

                    if (libraryFilter == "OFFLINE") {
                        items(offlineDownloads, key = { "off_${it.videoId}_${it.isVideo}" }) { dl ->
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onPlayOfflineDownload(dl) }
                                        .padding(horizontal = 20.dp, vertical = 9.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(HubElevated)
                                    ) {
                                        val art = ""
                                        if (art.startsWith("http")) {
                                            AsyncImage(model = art, contentDescription = dl.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(dl.title, color = HubInk, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(dl.artist, color = Color.White.copy(alpha = 0.56f), fontSize = 12.5.sp, maxLines = 1)
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete download",
                                        tint = Color.White.copy(alpha = 0.55f),
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clickable { onDeleteOfflineDownload(dl) }
                                    )
                                }
                                HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 0.6.dp, modifier = Modifier.padding(start = 82.dp, end = 20.dp))
                            }
                        }
                    }
                }
            }
        }

        // PLAYLIST DETAIL SHEET (shows real tracks from YouTube Music, Spotify, Apple Music)
        openedPlaylist?.let { pl ->
            ModalBottomSheet(
                onDismissRequest = { openedPlaylist = null },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = Color(0xFF12151E),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                contentWindowInsets = { WindowInsets(0) }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = 16.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                        Text(pl.service.displayName.uppercase(Locale.US), color = HubAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                        Text(pl.title, color = HubInk, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (pl.subtitle.isNotBlank()) {
                            Text(pl.subtitle, color = Color.White.copy(alpha = 0.58f), fontSize = 13.sp)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(HubAccent)
                                    .clickable(enabled = openedPlaylistTracks.isNotEmpty()) {
                                        val first = openedPlaylistTracks.firstOrNull() ?: return@clickable
                                        openedPlaylist = null
                                        onPlayAudio(first)
                                    }
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                Text("Play", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.12f))
                                    .clickable(enabled = openedPlaylistTracks.isNotEmpty()) {
                                        val rand = openedPlaylistTracks.shuffled().firstOrNull() ?: return@clickable
                                        openedPlaylist = null
                                        onPlayAudio(rand)
                                    }
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = HubInk, modifier = Modifier.size(18.dp))
                                Text("Shuffle", color = HubInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.10f), thickness = 0.6.dp)

                    if (loadingPlaylistTracks) {
                        Box(modifier = Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = HubAccent, strokeWidth = 2.4.dp)
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxWidth().height(420.dp)) {
                            itemsIndexed(openedPlaylistTracks, key = { idx, tr -> "pt_${idx}_${tr.videoId}" }) { idx, tr ->
                                HubTrackRow(
                                    item = tr,
                                    indexNumber = idx + 1,
                                    onPlay = {
                                        openedPlaylist = null
                                        onPlayAudio(tr)
                                    },
                                    onVideo = {
                                        openedPlaylist = null
                                        onWatchVideo(tr.copy(isVideo = true))
                                    },
                                    onMore = { selectedTrackSheet = tr }
                                )
                            }
                        }
                    }
                }
            }
        }

        // CONNECT SERVICES SHEET (YouTube Music + Spotify + Apple Music)
        if (showConnectServicesSheet) {
            ModalBottomSheet(
                onDismissRequest = { showConnectServicesSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = Color(0xFF141722),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                contentWindowInsets = { WindowInsets(0) }
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Text("Connected Streaming Services", color = HubInk, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Sign in or connect tokens/playlist links to sync your real playlists.", color = Color.White.copy(alpha = 0.60f), fontSize = 13.sp)

                    // YouTube Music
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(HubSurface)
                            .padding(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("YouTube Music", color = HubInk, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text(if (signedInFlag) "Connected" else "Not Signed In", color = if (signedInFlag) Color(0xFF34C759) else Color.White.copy(alpha = 0.50f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(HubAccent)
                                    .clickable {
                                        showConnectServicesSheet = false
                                        onSignInGoogle()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(if (signedInFlag) "Reconnect Google" else "Sign in with Google", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            if (signedInFlag) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White.copy(alpha = 0.10f))
                                        .clickable {
                                            showConnectServicesSheet = false
                                            onSignOutGoogle()
                                        }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text("Sign Out", color = HubInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    // Spotify
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(HubSurface)
                            .padding(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Spotify", color = HubInk, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text(if (connectedServices.isSpotifySignedIn) "Connected" else "Token / Link", color = if (connectedServices.isSpotifySignedIn) Color(0xFF1DB954) else Color.White.copy(alpha = 0.50f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        HubTokenInputField(
                            value = spotifyTokenInput,
                            placeholder = "Paste Spotify OAuth token...",
                            onValueChange = { spotifyTokenInput = it }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF1DB954))
                                    .clickable {
                                        if (spotifyTokenInput.isNotBlank()) {
                                            BounzeMultiServicePlaylistEngine.saveSpotifyToken(context, spotifyTokenInput)
                                            spotifyTokenInput = ""
                                            scope.launch { syncConnectedServices(true) }
                                            onShowToast("Spotify playlists synced")
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text("Save & Sync Spotify", color = Color(0xFF0A0C0F), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            if (connectedServices.isSpotifySignedIn) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White.copy(alpha = 0.10f))
                                        .clickable {
                                            BounzeMultiServicePlaylistEngine.clearSpotifyToken(context)
                                            scope.launch { syncConnectedServices(true) }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text("Disconnect", color = HubInk, fontSize = 13.sp)
                                }
                            }
                        }
                    }

                    // Apple Music
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(HubSurface)
                            .padding(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Apple Music", color = HubInk, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text(if (connectedServices.isAppleMusicSignedIn) "Connected" else "User Token", color = if (connectedServices.isAppleMusicSignedIn) HubAccent else Color.White.copy(alpha = 0.50f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        HubTokenInputField(
                            value = appleUserTokenInput,
                            placeholder = "Paste Apple Music User Token...",
                            onValueChange = { appleUserTokenInput = it }
                        )
                        HubTokenInputField(
                            value = appleDevTokenInput,
                            placeholder = "Optional Developer JWT (uses default if blank)",
                            onValueChange = { appleDevTokenInput = it }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(HubAccent)
                                    .clickable {
                                        if (appleUserTokenInput.isNotBlank()) {
                                            BounzeMultiServicePlaylistEngine.saveAppleMusicCredentials(context, appleUserTokenInput, appleDevTokenInput)
                                            appleUserTokenInput = ""
                                            appleDevTokenInput = ""
                                            scope.launch { syncConnectedServices(true) }
                                            onShowToast("Apple Music library synced")
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text("Save & Sync Apple Music", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            if (connectedServices.isAppleMusicSignedIn) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White.copy(alpha = 0.10f))
                                        .clickable {
                                            BounzeMultiServicePlaylistEngine.clearAppleMusicCredentials(context)
                                            scope.launch { syncConnectedServices(true) }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text("Disconnect", color = HubInk, fontSize = 13.sp)
                                }
                            }
                        }
                    }

                    // Import Playlist URL
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(HubSurface)
                            .padding(14.dp)
                    ) {
                        Text("Import Playlist URL", color = HubInk, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        HubTokenInputField(
                            value = importUrlInput,
                            placeholder = "https://music.youtube.com/playlist?list=...",
                            onValueChange = { importUrlInput = it }
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .clickable {
                                    if (importUrlInput.trim().startsWith("http")) {
                                        BounzeMultiServicePlaylistEngine.addImportedPlaylistUrl(context, importUrlInput)
                                        importUrlInput = ""
                                        scope.launch { syncConnectedServices(true) }
                                        onShowToast("Playlist added")
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text("Import Playlist", color = HubInk, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }

        // TRACK OPTIONS SHEET
        selectedTrackSheet?.let { tr ->
            ModalBottomSheet(
                onDismissRequest = { selectedTrackSheet = null },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = Color(0xFF151822),
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                contentWindowInsets = { WindowInsets(0) }
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Text(tr.title, color = HubInk, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(tr.artist.replace(" - Topic", "", ignoreCase = true), color = Color.White.copy(alpha = 0.56f), fontSize = 13.sp, modifier = Modifier.padding(bottom = 6.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.10f), thickness = 0.6.dp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth().clickable { selectedTrackSheet = null; onPlayAudio(tr) }.padding(vertical = 11.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = HubAccent)
                        Text("Play Audio", color = HubInk, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth().clickable { selectedTrackSheet = null; onWatchVideo(tr.copy(isVideo = true)) }.padding(vertical = 11.dp)
                    ) {
                        Icon(Icons.Rounded.OndemandVideo, contentDescription = null, tint = HubInk)
                        Text("Watch Video", color = HubInk, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth().clickable { selectedTrackSheet = null; onSaveToLibrary(tr); onShowToast("Saved to library") }.padding(vertical = 11.dp)
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, tint = HubInk)
                        Text("Save to Library", color = HubInk, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth().clickable { selectedTrackSheet = null; onDownloadMedia(tr, false) }.padding(vertical = 11.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = HubInk)
                        Text("Download Offline", color = HubInk, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }

        // ARTIST & ALBUM DRILL-DOWN OVERLAYS
        activeArtistDetail?.let { art ->
            StreamArtistDetailScreen(
                artist = art,
                onBack = { activeArtistDetail = null },
                onPlayTrack = { track, _ -> onPlayAudio(track) },
                onOpenAlbum = { alb ->
                    returnToArtist = art
                    activeArtistDetail = null
                    activeAlbumDetail = alb
                },
                onPlayVideo = { vid -> onWatchVideo(vid.copy(isVideo = true)) },
                onLongPressTrack = { tr -> selectedTrackSheet = tr },
                onOpenRelatedArtist = { rel -> openArtistPage(rel) },
                onOpenNowPlaying = onOpenNowPlaying
            )
        }

        activeAlbumDetail?.let { alb ->
            StreamAlbumDetailScreen(
                album = alb,
                onBack = {
                    activeAlbumDetail = null
                    if (returnToArtist != null) {
                        activeArtistDetail = returnToArtist
                        returnToArtist = null
                    }
                },
                onOpenNowPlaying = onOpenNowPlaying,
                onPlayTrack = { track, _ -> onPlayAudio(track) },
                onPlayVideo = { vid -> onWatchVideo(vid.copy(isVideo = true)) },
                onOpenArtist = { art -> openArtistPage(art) },
                onLongPressTrack = { tr -> selectedTrackSheet = tr }
            )
        }
    }
}

@Composable
private fun HubSectionTitle(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .then(if (onAction != null) Modifier.clickable(onClick = onAction) else Modifier)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = HubInk, fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp)
            if (onAction != null) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = Color.White.copy(alpha = 0.50f), modifier = Modifier.size(20.dp))
            }
        }
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Text(actionLabel, color = HubAccent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun EditorialMixTile(
    mix: EditorialMixCard,
    width: Dp = 168.dp,
    height: Dp = 128.dp,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(mix.startColor, mix.endColor),
                    start = Offset.Zero,
                    end = Offset(480f, 320f)
                )
            )
            .clickable(onClick = onClick)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            when (mix.styleIdx % 4) {
                0 -> drawCircle(Color.White.copy(alpha = 0.16f), radius = h * 0.58f, center = Offset(w * 0.88f, h * 0.20f))
                1 -> drawCircle(Color.White.copy(alpha = 0.14f), radius = h * 0.45f, center = Offset(w * 0.85f, h * 0.25f), style = Stroke(width = 3f))
                2 -> drawCircle(Color.Black.copy(alpha = 0.15f), radius = h * 0.65f, center = Offset(w * 0.15f, h * 0.90f))
                else -> drawCircle(Color.White.copy(alpha = 0.15f), radius = h * 0.50f, center = Offset(w * 0.80f, h * 0.78f))
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(0.0f to Color.Transparent, 1.0f to Color.Black.copy(alpha = 0.42f)))
        )
        Column(modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)) {
            Text(mix.title, color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(mix.subtitle, color = Color.White.copy(alpha = 0.76f), fontSize = 11.sp, maxLines = 1)
        }
    }
}

@Composable
private fun ConnectedPlaylistSquareCard(
    playlist: ConnectedServicePlaylist,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(modifier = modifier.width(152.dp).clickable(onClick = onClick)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .shadow(10.dp, RoundedCornerShape(12.dp), ambientColor = Color.Black, spotColor = Color.Black)
                .clip(RoundedCornerShape(12.dp))
                .background(HubElevated)
        ) {
            if (playlist.artworkUrl.startsWith("http")) {
                AsyncImage(model = playlist.artworkUrl, contentDescription = playlist.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = Color.White.copy(alpha = 0.40f), modifier = Modifier.size(38.dp).align(Alignment.Center))
            }
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(playlist.title, color = HubInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        val badge = playlist.service.displayName
        val countTxt = if (playlist.trackCount > 0) "$badge \u2022 ${playlist.trackCount} songs" else badge
        Text(countTxt, color = Color.White.copy(alpha = 0.56f), fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ServiceStatusPill(
    name: String,
    connected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (connected) accentColor.copy(alpha = 0.18f) else HubSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
    ) {
        Icon(
            imageVector = if (connected) Icons.Rounded.CheckCircle else Icons.Rounded.Link,
            contentDescription = null,
            tint = if (connected) accentColor else Color.White.copy(alpha = 0.55f),
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = name,
            color = HubInk,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HubTokenInputField(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit
) {
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(HubElevated)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        if (value.isEmpty()) {
            Text(placeholder, color = Color.White.copy(alpha = 0.42f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(color = HubInk, fontSize = 13.5.sp),
            cursorBrush = SolidColor(HubAccent),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun HubTrackRow(
    item: YtMusicItem,
    indexNumber: Int?,
    onPlay: () -> Unit,
    onVideo: () -> Unit,
    onMore: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onPlay)
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            if (indexNumber != null) {
                Text(
                    text = indexNumber.toString(),
                    color = Color.White.copy(alpha = 0.46f),
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(22.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(HubElevated)
            ) {
                if (item.thumbnailUrl.startsWith("http")) {
                    AsyncImage(model = YouTubeCatalogService.upgradeArtworkUrl(item.thumbnailUrl, 320), contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White.copy(alpha = 0.40f), modifier = Modifier.size(22.dp).align(Alignment.Center))
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(item.title, color = HubInk, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val sub = cleanHubSubtitle(item.artist, item.album, item.title)
                val dur = formatHubDuration(item.durationSec)
                val meta = listOfNotNull(sub.takeIf { it.isNotBlank() }, dur.takeIf { it.isNotBlank() }).joinToString(" \u2022 ")
                if (meta.isNotBlank()) {
                    Text(meta, color = Color.White.copy(alpha = 0.56f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(30.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.08f)).clickable(onClick = onVideo)
            ) {
                Icon(Icons.Rounded.OndemandVideo, contentDescription = "Video", tint = Color.White.copy(alpha = 0.78f), modifier = Modifier.size(16.dp))
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(28.dp).clip(CircleShape).clickable(onClick = onMore)
            ) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "More", tint = Color.White.copy(alpha = 0.56f), modifier = Modifier.size(18.dp))
            }
        }
        HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 0.6.dp, modifier = Modifier.padding(start = if (indexNumber != null) 104.dp else 82.dp, end = 20.dp))
    }
}
