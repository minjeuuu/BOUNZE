package com.example.orng.ui
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.ChevronRight
import com.example.orng.online.BounzePersonalAlgorithmAndVibeEngine
import com.example.orng.online.RealPersonalHubAlgorithmFeed
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import com.example.orng.online.YouTubePersonalLibraryClient
import com.example.orng.online.StreamingServiceSource
import androidx.compose.foundation.layout.offset

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudSync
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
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
import com.example.orng.auth.SavedYouTubeTrackDoc
import com.example.orng.online.StreamAlbumDetailScreen
import com.example.orng.online.StreamArtistDetailScreen
import com.example.orng.online.YouTubeCatalogService
import com.example.orng.online.YouTubeMusicService
import com.example.orng.online.YtAlbumItem
import com.example.orng.online.YtArtistItem
import com.example.orng.online.YtMusicItem
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.util.Locale

private val HubBounzeLime = Color(0xFFCCFF00)
private val HubBounzeSky = Color(0xFF7CD4FF)
private val HubBounzePink = Color(0xFFFF9DE2)
private val HubBounzeYellow = Color(0xFFFFE66D)
private val HubBounzeInkDark = Color(0xFF111114)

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
    val tokens = LocalOrngTokens.current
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
    var personalAlgoFeed by remember { mutableStateOf(RealPersonalHubAlgorithmFeed()) }
    var serviceSyncLoading by remember { mutableStateOf(false) }
    var openedPlaylist by remember { mutableStateOf<ConnectedServicePlaylist?>(null) }
    var openedPlaylistTracks by remember { mutableStateOf<List<YtMusicItem>>(emptyList()) }
    var loadingPlaylistTracks by remember { mutableStateOf(false) }

    var showConnectServicesSheet by remember { mutableStateOf(false) }
    var showReplay26Dialog by remember { mutableStateOf(false) }
    var showSwitchAccountDialog by remember { mutableStateOf(false) }
    var showAllMoodsDialog by remember { mutableStateOf(false) }
    var showExploreDrillDown by remember { mutableStateOf(false) }
    var showRadioDrillDown by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var showHubMultiPlatformSync by remember { mutableStateOf(false) }
    var hubInlineSearchQuery by remember { mutableStateOf("") }
    var hubInlineSearchResults by remember { mutableStateOf<List<YtMusicItem>>(emptyList()) }
    var hubInlineSearching by remember { mutableStateOf(false) }
    var loadingMoodLabel by remember { mutableStateOf<String?>(null) }

    val replay26Snapshot = remember(localRecentTracks, connectedServices.playlists, connectedServices.likedTracks, personalAlgoFeed.listenAgainTracks) {
        buildRealReplay26Snapshot(
            context = context,
            localTracks = localRecentTracks,
            connected = connectedServices,
            algoFeed = personalAlgoFeed
        )
    }

    fun playMoodOrStationQuery(label: String, queryText: String) {
        scope.launch {
            loadingMoodLabel = label
            onShowToast("Tuning $label...")
            val hits = runCatching {
                YouTubeCatalogService.searchOfficialSongs(queryText, maxItems = 18)
            }.getOrDefault(emptyList())
            loadingMoodLabel = null
            val first = hits.firstOrNull()
            if (first != null) {
                (com.example.orng.online.BounzeSmartQueueBridge.onPlayTrackWithQueue?.invoke(first, hits) ?: onPlayAudio(first))
                onOpenNowPlaying()
            } else {
                onShowToast("Could not load $label mix right now")
            }
        }
    }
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
        val snap = runCatching {
            BounzeMultiServicePlaylistEngine.fetchAllConnectedPlaylists(context, forceRefresh = force)
        }.getOrDefault(ConnectedServicesSyncSnapshot())
        connectedServices = snap
        val localPairs = localRecentTracks.map { it.title to it.artist }
        val savedItems = cloudSaved.map { doc ->
            YtMusicItem(videoId = doc.videoId, title = doc.title, artist = doc.artist, album = "", durationSec = doc.durationSec, thumbnailUrl = doc.thumbnailUrl, isVideo = false)
        }
        personalAlgoFeed = runCatching {
            BounzePersonalAlgorithmAndVibeEngine.buildPersonalHubAlgorithmFeed(
                context = context,
                connected = snap,
                localRecentTitlesAndArtists = localPairs,
                cloudSavedTracks = savedItems
            )
        }.getOrDefault(personalAlgoFeed)
        serviceSyncLoading = false
    }

    LaunchedEffect(Unit) {
        loadCatalogDiscovery(force = false)
        syncConnectedServices(force = false)
    }

    LaunchedEffect(googleAccount.isSignedIn, googleAccount.email) {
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
                thumbnailUrl = doc.thumbnailUrl,
                isVideo = false
            )
        }
    }

    val signedInFlag = googleAccount.isSignedIn ||
        connectedServices.isYouTubeSignedIn ||
        YouTubePersonalLibraryClient.hasGoogleYouTubeToken(context)
    val connectedServiceCount = connectedServices.connectedServices.size
    val accountLabel = googleAccount.displayName.ifBlank {
        YouTubePersonalLibraryClient.getSavedYouTubeAccountLabel(context)
    }

    OrngBackdrop(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            LazyColumn(
                contentPadding = PaddingValues(top = statusTop + 2.dp, bottom = navBarBottom + 156.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // 1. FLAGSHIP BOUNZE EDITORIAL HUB HEADER (Time-of-Day Greeting + Artwork Glow + Instant Search)
                item(key = "hub_header") {
                    val hourNow = remember { java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) }
                    val timeGreeting = remember(hourNow) {
                        when (hourNow) {
                            in 5..11 -> "GOOD MORNING"
                            in 12..17 -> "GOOD AFTERNOON"
                            in 18..22 -> "GOOD EVENING"
                            else -> "LATE NIGHT STUDIO"
                        }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        tokens.palette.accent.copy(alpha = if (tokens.palette.isDark) 0.14f else 0.18f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (onExitHubToLocal != null) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .padding(end = 2.dp, bottom = 2.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .matchParentSize()
                                                .offset(x = 2.dp, y = 2.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(tokens.shadowColor)
                                        )
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(tokens.palette.surface)
                                                .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                                                .clickable { onExitHubToLocal() }
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Rounded.ArrowBack,
                                                contentDescription = "Back",
                                                tint = tokens.palette.ink,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                                BounzeMascotCanvas(
                                    mood = when (activeSection) {
                                        HubSectionTab.HOME -> BounzyMood.DANCING_GROOVE
                                        HubSectionTab.EXPLORE -> BounzyMood.RADIO_TUNER
                                        HubSectionTab.LIBRARY -> BounzyMood.VINYL_CRATE
                                    },
                                    accentColor = tokens.palette.accent,
                                    secondaryColor = tokens.palette.accent2,
                                    beatPulse = 0.42f,
                                    modifier = Modifier.size(42.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = if (accountLabel.isNotBlank()) "$timeGreeting, ${accountLabel.substringBefore(" ").uppercase(Locale.US)}" else timeGreeting,
                                        color = tokens.palette.inkMuted,
                                        fontFamily = tokens.monoFont,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = when (activeSection) {
                                            HubSectionTab.HOME -> "Home"
                                            HubSectionTab.EXPLORE -> "Explore"
                                            HubSectionTab.LIBRARY -> "Library"
                                        },
                                        color = tokens.palette.ink,
                                        fontFamily = tokens.displayFont,
                                        fontSize = 30.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = (-0.8).sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(tokens.palette.surface)
                                        .border(1.6.dp, tokens.palette.borderColor, CircleShape)
                                        .clickable {
                                            scope.launch {
                                                loadCatalogDiscovery(force = true)
                                                syncConnectedServices(force = true)
                                            }
                                        }
                                ) {
                                    if (catalogRefreshing || serviceSyncLoading) {
                                        CircularProgressIndicator(color = tokens.palette.ink, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                    } else {
                                        Icon(Icons.Rounded.Refresh, contentDescription = "Sync", tint = tokens.palette.ink, modifier = Modifier.size(18.dp))
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier
                                        .height(38.dp)
                                        .clip(CircleShape)
                                        .background(if (connectedServiceCount > 0 || signedInFlag) tokens.palette.accent else tokens.palette.surface)
                                        .border(1.6.dp, tokens.palette.borderColor, CircleShape)
                                        .clickable { showSwitchAccountDialog = true }
                                        .padding(horizontal = 11.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountCircle,
                                        contentDescription = "Accounts & Platforms",
                                        tint = if (connectedServiceCount > 0 || signedInFlag) tokens.palette.onAccent else tokens.palette.ink,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (connectedServiceCount > 0) "$connectedServiceCount" else "Sync",
                                        color = if (connectedServiceCount > 0 || signedInFlag) tokens.palette.onAccent else tokens.palette.ink,
                                        fontFamily = tokens.displayFont,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                        }

                        // Show segmented tab rail only when not driven by the bottom floating dock
                        if (externalPrimaryTab == null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(tokens.palette.surface)
                                    .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                                    .padding(4.dp)
                            ) {
                                HubSectionTab.entries.forEach { tab ->
                                    val selected = activeSection == tab
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (selected) tokens.palette.accent else Color.Transparent)
                                            .clickable { selectSection(tab) }
                                            .padding(vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = tab.label,
                                            color = if (selected) tokens.palette.onAccent else tokens.palette.ink,
                                            fontFamily = tokens.displayFont,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                when (activeSection) {
                    HubSectionTab.HOME -> {
                        // 1. BOUNZEBACK '26 + CONNECTED PLATFORMS COMPACT ACTION ROW
                        item(key = "home_replay26_pill") {
                            Spacer(Modifier.height(4.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(tokens.palette.accent)
                                        .border(1.8.dp, tokens.palette.borderColor, CircleShape)
                                        .clickable { showReplay26Dialog = true }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "Bounzeback '${replay26Snapshot.year % 100}",
                                        color = tokens.palette.onAccent,
                                        fontFamily = tokens.displayFont,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Open Bounzeback", tint = tokens.palette.onAccent, modifier = Modifier.size(16.dp))
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(tokens.palette.surface)
                                        .border(1.6.dp, tokens.palette.borderColor, CircleShape)
                                        .clickable { showHubMultiPlatformSync = true }
                                        .padding(horizontal = 13.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.Rounded.CloudSync, contentDescription = null, tint = tokens.palette.ink, modifier = Modifier.size(15.dp))
                                    Text(
                                        text = "Platforms",
                                        color = tokens.palette.ink,
                                        fontFamily = tokens.displayFont,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // 0. EDITORIAL HUB HERO SPOTLIGHT (Live Greeting, Featured Art & Interactive Mood Chips)
                        item(key = "home_editorial_hero_spotlight") {
                            Spacer(Modifier.height(10.dp))
                            var selectedSpotlightMood by remember { mutableStateOf("focus") }
                            val hourNow = remember { java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) }
                            val greetingLabel = when (hourNow) {
                                in 5..11 -> "Good morning"
                                in 12..17 -> "Good afternoon"
                                in 18..22 -> "Good evening"
                                else -> "Late night"
                            }
                            val spotTrack = personalAlgoFeed.listenAgainTracks.firstOrNull()
                                ?: personalAlgoFeed.quickPicksForYou.firstOrNull()
                                ?: chartTracks.firstOrNull()
                            com.example.orng.ui.studio.BounzeEditorialHubHeroSpotlight(
                                greeting = greetingLabel,
                                listenerName = account.displayName.ifBlank { "Listener" },
                                featuredTitle = spotTrack?.title ?: "Your Mix",
                                featuredArtist = spotTrack?.artist ?: "BOUNZE!",
                                featuredSubtitle = spotTrack?.album?.ifBlank { "Picked for you" } ?: "Picked for you",
                                featuredArtUrl = spotTrack?.thumbnailUrl,
                                selectedMoodId = selectedSpotlightMood,
                                onSelectMood = { mId ->
                                    selectedSpotlightMood = mId
                                    playMoodOrStationQuery(mId.uppercase(Locale.US), "$mId music mix")
                                },
                                onPlayFeatured = {
                                    spotTrack?.let { tr ->
                                        val pool = (personalAlgoFeed.listenAgainTracks + personalAlgoFeed.quickPicksForYou + chartTracks).distinctBy { it.videoId }
                                        (com.example.orng.online.BounzeSmartQueueBridge.onPlayTrackWithQueue?.invoke(tr, pool) ?: onPlayAudio(tr))
                                    }
                                },
                                onOpenQuickSearch = { selectSection(HubSectionTab.SEARCH) },
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                            )
                        }

                        // 1. FEATURED FULL-BLEED EDITORIAL CAROUSEL
                        item(key = "home_featured_carousel") {
                            Spacer(Modifier.height(14.dp))
                            val leadRecent = personalAlgoFeed.listenAgainTracks.firstOrNull()
                                ?: localRecentTracks.firstOrNull()?.let { lt ->
                                    YtMusicItem(
                                        videoId = lt.id.removePrefix("yt_"),
                                        title = lt.title,
                                        artist = lt.artist,
                                        album = lt.album,
                                        durationSec = (lt.durationMs / 1000L).coerceAtLeast(0L),
                                        thumbnailUrl = lt.artUri.orEmpty(),
                                        isVideo = false
                                    )
                                }
                                ?: chartTracks.firstOrNull()
                            BounzeHomeFeaturedEditorialCarousel(
                                continueTrack = leadRecent,
                                newReleaseAlbum = personalAlgoFeed.newReleasesForYou.firstOrNull() ?: exploreAlbums.firstOrNull(),
                                topArtistName = personalAlgoFeed.topArtistSpotlightName,
                                topArtistPicks = personalAlgoFeed.moreLikeTopArtist.ifEmpty { personalAlgoFeed.quickPicksForYou },
                                quickPickTrack = personalAlgoFeed.quickPicksForYou.firstOrNull() ?: chartTracks.getOrNull(1),
                                onOpenNowPlaying = onOpenNowPlaying,
                                onPlayTrack = { tr ->
                                    val pool = (personalAlgoFeed.listenAgainTracks + personalAlgoFeed.quickPicksForYou + chartTracks).distinctBy { it.videoId }
                                    (com.example.orng.online.BounzeSmartQueueBridge.onPlayTrackWithQueue?.invoke(tr, pool) ?: onPlayAudio(tr))
                                },
                                onOpenAlbum = { alb ->
                                    returnToArtist = null; activeArtistDetail = null; activeAlbumDetail = alb
                                },
                                onPlayTopArtistPicks = {
                                    val list = personalAlgoFeed.moreLikeTopArtist.ifEmpty { personalAlgoFeed.quickPicksForYou }
                                    list.firstOrNull()?.let { first ->
                                        (com.example.orng.online.BounzeSmartQueueBridge.onPlayTrackWithQueue?.invoke(first, list) ?: onPlayAudio(first))
                                    }
                                }
                            )
                        }

                        // 2. RECENTS (Dense 4-Row Horizontal Pager)
                        val recentsList = personalAlgoFeed.listenAgainTracks.ifEmpty {
                            localRecentTracks.map { lt ->
                                YtMusicItem(
                                    videoId = lt.id.removePrefix("yt_"),
                                    title = lt.title,
                                    artist = lt.artist,
                                    album = lt.album,
                                    durationSec = (lt.durationMs / 1000L).coerceAtLeast(0L),
                                    thumbnailUrl = lt.artUri.orEmpty(),
                                    isVideo = false
                                )
                            }
                        }.ifEmpty { chartTracks.take(12) }

                        if (recentsList.isNotEmpty()) {
                            item(key = "home_recents_4row") {
                                Spacer(Modifier.height(20.dp))
                                BounzeDenseFourRowTrackPager(
                                    title = "Recents",
                                    tracks = recentsList,
                                    onPlayTrack = { tr, list ->
                                        (com.example.orng.online.BounzeSmartQueueBridge.onPlayTrackWithQueue?.invoke(tr, list) ?: onPlayAudio(tr))
                                    },
                                    onMoreTrack = { selectedTrackSheet = it }
                                )
                            }
                        }

                        // 3. EXPLORE > AND RADIO > CLEAN NEO-BRUTALIST DRILL-DOWN ROWS
                        item(key = "home_explore_radio_rows") {
                            Spacer(Modifier.height(14.dp))
                            Column(modifier = Modifier.fillMaxWidth()) {
                                BounzeHomeQuickNavRow(icon = Icons.Rounded.GridView, label = "Explore") { showExploreDrillDown = true }
                                BounzeHomeQuickNavRow(icon = Icons.Rounded.Radio, label = "Radio") { showRadioDrillDown = true }
                            }
                        }

                        // 4. QUICK PICKS (Dense 4-Row Track Pager)
                        val quickPicksList = personalAlgoFeed.quickPicksForYou
                            .ifEmpty { chartTracks }
                            .distinctBy { "${it.artist}|${it.title}" }
                            .take(16)
                        if (quickPicksList.isNotEmpty()) {
                            item(key = "home_quick_picks_4row") {
                                Spacer(Modifier.height(18.dp))
                                BounzeDenseFourRowTrackPager(
                                    title = "Quick picks",
                                    tracks = quickPicksList,
                                    onPlayTrack = { tr, list ->
                                        (com.example.orng.online.BounzeSmartQueueBridge.onPlayTrackWithQueue?.invoke(tr, list) ?: onPlayAudio(tr))
                                    },
                                    onMoreTrack = { selectedTrackSheet = it }
                                )
                            }
                        }

                        // 5. FIND YOUR MOOD (28 Geometric Vector Mood Cards + Show All)
                        item(key = "home_find_your_mood") {
                            Spacer(Modifier.height(14.dp))
                            BounzeFindYourMoodRail(
                                onShowAllMoods = { showAllMoodsDialog = true },
                                onSelectMood = { mood -> playMoodOrStationQuery(mood.title, mood.query) }
                            )
                        }

                        // 6. MIXED FOR YOU (My Supermix, My Mix 02..06)
                        val mixPool = (personalAlgoFeed.quickPicksForYou + personalAlgoFeed.moreLikeTopArtist + personalAlgoFeed.listenAgainTracks + chartTracks)
                            .distinctBy { "${it.artist}|${it.title}" }
                        if (mixPool.isNotEmpty()) {
                            item(key = "home_mixed_for_you") {
                                Spacer(Modifier.height(22.dp))
                                BounzeMixedForYouSection(
                                    tracks = mixPool,
                                    onPlayMix = { list ->
                                        list.firstOrNull()?.let { first ->
                                            (com.example.orng.online.BounzeSmartQueueBridge.onPlayTrackWithQueue?.invoke(first, list) ?: onPlayAudio(first))
                                        }
                                    }
                                )
                            }
                        }

                        // 7. JUMP BACK IN — 2x3 NEO-BRUTALIST COMPACT BENTO GRID
                        val jumpBackPool = (personalAlgoFeed.listenAgainTracks + personalAlgoFeed.quickPicksForYou + chartTracks)
                            .distinctBy { "${it.artist}|${it.title}" }
                            .take(6)
                        if (jumpBackPool.size >= 4) {
                            item(key = "home_jump_back_in_grid") {
                                Spacer(Modifier.height(20.dp))
                                HubSectionTitle("Listen again")
                                Spacer(Modifier.height(8.dp))
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
                                ) {
                                    jumpBackPool.chunked(2).forEach { rowPair ->
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            rowPair.forEach { item ->
                                                Box(modifier = Modifier.weight(1f).padding(end = 2.dp, bottom = 2.dp)) {
                                                    Box(
                                                        modifier = Modifier
                                                            .matchParentSize()
                                                            .offset(x = 2.dp, y = 2.dp)
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .background(tokens.shadowColor)
                                                    )
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .background(tokens.palette.surface)
                                                            .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                                                            .clickable {
                                                                (com.example.orng.online.BounzeSmartQueueBridge.onPlayTrackWithQueue?.invoke(item, jumpBackPool) ?: onPlayAudio(item))
                                                            }
                                                            .padding(end = 8.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(50.dp)
                                                                .background(tokens.palette.surface2)
                                                        ) {
                                                            val art = YouTubeCatalogService.upgradeArtworkUrl(item.thumbnailUrl, 300)
                                                            if (art.startsWith("http")) {
                                                                AsyncImage(
                                                                    model = art,
                                                                    contentDescription = item.title,
                                                                    contentScale = ContentScale.Crop,
                                                                    modifier = Modifier.fillMaxSize()
                                                                )
                                                            }
                                                        }
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = item.title,
                                                                color = tokens.palette.ink,
                                                                fontFamily = tokens.displayFont,
                                                                fontSize = 12.sp,
                                                                fontWeight = FontWeight.Black,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Text(
                                                                text = item.artist,
                                                                color = tokens.palette.inkMuted,
                                                                fontSize = 10.sp,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            if (rowPair.size < 2) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        // 8. ARTISTS SPOTLIGHT SHELF (Direct Tap into Wordmark + Signature Artist Profile)
                        if (exploreArtists.isNotEmpty()) {
                            item(key = "home_artists_spotlight") {
                                Spacer(Modifier.height(20.dp))
                                HubSectionTitle("Artists spotlight")
                                Spacer(Modifier.height(8.dp))
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    itemsIndexed(exploreArtists.take(12), key = { idx, art -> "home_art_${idx}_${art.browseId}_${art.name}" }) { _, art ->
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.width(84.dp).clickable { openArtistPage(art) }
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(76.dp)
                                                    .clip(CircleShape)
                                                    .background(tokens.palette.surface2)
                                                    .border(2.2.dp, tokens.palette.accent, CircleShape)
                                            ) {
                                                val img = YouTubeCatalogService.upgradeArtworkUrl(art.thumbnailUrl, 360)
                                                if (img.startsWith("http")) {
                                                    AsyncImage(
                                                        model = img,
                                                        contentDescription = art.name,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = art.name.take(2).uppercase(Locale.US),
                                                            color = tokens.palette.ink,
                                                            fontFamily = tokens.displayFont,
                                                            fontWeight = FontWeight.Black,
                                                            fontSize = 18.sp
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = art.name,
                                                color = tokens.palette.ink,
                                                fontFamily = tokens.displayFont,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Black,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Keep Home clean and focused (no hardcoded demo spotlight shelves)

                        // 7. YOUR REAL PLAYLISTS SHOWCASE (Synced YouTube Music, Spotify, Apple Music, Custom)
                        if (connectedServices.playlists.isNotEmpty()) {
                            item(key = "home_real_playlists_showcase") {
                                Spacer(Modifier.height(22.dp))
                                BounzeRealPlaylistsShowcaseSection(
                                    playlists = connectedServices.playlists,
                                    onOpenPlaylist = { openPlaylistDetail(it) },
                                    onSeeAllLibrary = { selectSection(HubSectionTab.LIBRARY) }
                                )
                            }
                        }

                        // 8. YOUR DAILY DISCOVER
                        val dailyDiscover = personalAlgoFeed.discoveryForYourVibe.ifEmpty { personalAlgoFeed.quickPicksForYou }
                        if (dailyDiscover.isNotEmpty()) {
                            item(key = "home_daily_discover") {
                                Spacer(Modifier.height(22.dp))
                                BounzePersonalTrackCarouselSection(
                                    title = "Your daily discover",
                                    subtitle = "FRESH PICKS MATCHING YOUR VIBE",
                                    tracks = dailyDiscover,
                                    onPlayTrack = { tr ->
                                        (com.example.orng.online.BounzeSmartQueueBridge.onPlayTrackWithQueue?.invoke(tr, dailyDiscover) ?: onPlayAudio(tr))
                                    }
                                )
                            }
                        }

                        // 9. LIVE YOUTUBE MUSIC ALGORITHM SHELVES (when signed in)
                        if (personalAlgoFeed.liveShelves.isNotEmpty()) {
                            itemsIndexed(personalAlgoFeed.liveShelves, key = { idx, sh -> "live_shelf_${idx}_${sh.title}" }) { _, shelf ->
                                Spacer(Modifier.height(22.dp))
                                BounzeLiveAlgorithmShelfSection(
                                    shelf = shelf,
                                    onPlaySong = { tr -> (com.example.orng.online.BounzeSmartQueueBridge.onPlayTrackWithQueue?.invoke(tr, shelf.songs) ?: onPlayAudio(tr)) },
                                    onOpenAlbum = { alb -> returnToArtist = null; activeArtistDetail = null; activeAlbumDetail = alb },
                                    onOpenArtist = { art -> openArtistPage(art) },
                                    onOpenPlaylist = { pl -> openPlaylistDetail(pl) }
                                )
                            }
                        }

                        // 10. TOP SONGS & TRENDING (Dense 4-Row Horizontal Pagers)
                        if (chartTracks.isNotEmpty()) {
                            item(key = "home_top_songs_4row") {
                                Spacer(Modifier.height(22.dp))
                                BounzeDenseFourRowTrackPager(
                                    title = "Top songs",
                                    tracks = chartTracks.take(12),
                                    onPlayTrack = { tr, list -> (com.example.orng.online.BounzeSmartQueueBridge.onPlayTrackWithQueue?.invoke(tr, list) ?: onPlayAudio(tr)) },
                                    onMoreTrack = { selectedTrackSheet = it }
                                )
                            }
                        }
                        if (personalAlgoFeed.moreLikeTopArtist.isNotEmpty()) {
                            item(key = "home_song_mixes_4row") {
                                Spacer(Modifier.height(22.dp))
                                BounzeDenseFourRowTrackPager(
                                    title = "Song mixes",
                                    tracks = personalAlgoFeed.moreLikeTopArtist,
                                    onPlayTrack = { tr, list -> (com.example.orng.online.BounzeSmartQueueBridge.onPlayTrackWithQueue?.invoke(tr, list) ?: onPlayAudio(tr)) },
                                    onMoreTrack = { selectedTrackSheet = it }
                                )
                            }
                        }

                        // 11. ALBUMS FOR YOU
                        val albumsForYou = personalAlgoFeed.newReleasesForYou.ifEmpty { exploreAlbums }
                        if (albumsForYou.isNotEmpty()) {
                            item(key = "home_albums_for_you") {
                                Spacer(Modifier.height(22.dp))
                                HubSectionTitle("Albums for you")
                                Spacer(Modifier.height(10.dp))
                                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    itemsIndexed(albumsForYou.take(14), key = { idx, alb -> "afu_${idx}_${alb.browseId}_${alb.title}" }) { _, alb ->
                                        Column(modifier = Modifier.width(148.dp).clickable { returnToArtist = null; activeArtistDetail = null; activeAlbumDetail = alb }) {
                                            Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp)).background(tokens.palette.surface2).border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))) {
                                                val art = YouTubeCatalogService.upgradeArtworkUrl(alb.thumbnailUrl, 600)
                                                if (art.startsWith("http")) AsyncImage(model = art, contentDescription = alb.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                            }
                                            Spacer(Modifier.height(7.dp))
                                            Text(alb.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 14.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(alb.artist, color = tokens.palette.inkMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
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
                                            .background(if (sel) HubBounzeSky else tokens.palette.surface)
                                            .border(
                                                width = if (sel) 1.6.dp else 1.2.dp,
                                                color = if (sel) tokens.palette.borderColor else tokens.palette.borderColor.copy(alpha = 0.40f),
                                                shape = CircleShape
                                            )
                                            .clickable { exploreTab = et }
                                            .padding(horizontal = 15.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = et.label,
                                            color = if (sel) HubBounzeInkDark else tokens.palette.ink,
                                            fontFamily = tokens.displayFont,
                                            fontSize = 13.sp,
                                            fontWeight = if (sel) FontWeight.Black else FontWeight.SemiBold
                                        )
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
                                        onPlay = { (com.example.orng.online.BounzeSmartQueueBridge.onPlayTrackWithQueue?.invoke(tr, chartTracks) ?: onPlayAudio(tr)) },
                                        onVideo = { onWatchVideo(tr.copy(isVideo = true)) },
                                        onMore = { selectedTrackSheet = tr }
                                    )
                                }
                            }

                            ExploreCategoryTab.ALBUMS -> {
                                val aCols = if (isTablet) 4 else 2
                                itemsIndexed(exploreAlbums.chunked(aCols), key = { idx, r -> "ea_${idx}_${r.firstOrNull()?.browseId.orEmpty()}" }) { _, row ->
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
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(tokens.palette.surface2)
                                                        .border(1.5.dp, tokens.palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                                ) {
                                                    val art = YouTubeCatalogService.upgradeArtworkUrl(alb.thumbnailUrl, 600)
                                                    if (art.startsWith("http")) {
                                                        AsyncImage(model = art, contentDescription = alb.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(7.dp))
                                                Text(alb.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(alb.artist, color = tokens.palette.inkMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                        repeat(aCols - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                                    }
                                }
                            }

                            ExploreCategoryTab.ARTISTS -> {
                                val arCols = if (isTablet) 4 else 2
                                itemsIndexed(exploreArtists.chunked(arCols), key = { idx, r -> "ear_${idx}_${r.firstOrNull()?.name.orEmpty()}" }) { _, row ->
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
                                                        .size(112.dp)
                                                        .clip(CircleShape)
                                                        .background(tokens.palette.surface2)
                                                        .border(1.6.dp, tokens.palette.borderColor.copy(alpha = 0.50f), CircleShape)
                                                ) {
                                                    val img = YouTubeCatalogService.upgradeArtworkUrl(art.thumbnailUrl, 500, portraitFocus = true)
                                                    if (img.startsWith("http")) {
                                                        AsyncImage(model = img, contentDescription = art.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                                    } else {
                                                        Icon(Icons.Rounded.Person, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(44.dp).align(Alignment.Center))
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Text(art.name, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                        repeat(arCols - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                                    }
                                }
                            }

                            ExploreCategoryTab.PLAYLISTS -> {
                                itemsIndexed(editorialMixCards, key = { idx, mix -> "ep_${idx}_${mix.title}" }) { _, mix ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 7.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(tokens.palette.surface)
                                            .border(1.5.dp, tokens.palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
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
                                            Text(mix.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 16.sp, fontWeight = FontWeight.Black)
                                            Text(mix.subtitle, color = tokens.palette.inkMuted, fontSize = 13.sp)
                                        }
                                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = tokens.palette.inkMuted)
                                    }
                                }
                            }

                            ExploreCategoryTab.VIDEOS -> {
                                itemsIndexed(exploreVideos, key = { idx, vid -> "ev_${idx}_${vid.videoId}" }) { _, vid ->
                                    Column(modifier = Modifier.fillMaxWidth()) {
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
                                                    .background(tokens.palette.surface2)
                                                    .border(1.4.dp, tokens.palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                            ) {
                                                if (vid.thumbnailUrl.startsWith("http")) {
                                                    AsyncImage(model = vid.thumbnailUrl, contentDescription = vid.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(vid.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                Text(vid.artist.replace(" - Topic", "", ignoreCase = true), color = tokens.palette.inkMuted, fontSize = 12.sp, maxLines = 1)
                                            }
                                        }
                                        HorizontalDivider(color = tokens.palette.borderColor.copy(alpha = 0.14f), thickness = 0.8.dp, modifier = Modifier.padding(start = 154.dp, end = 20.dp))
                                    }
                                }
                            }
                        }
                    }

                    HubSectionTab.LIBRARY -> {
                        // 1. SWIPEABLE LISTENING EXPERIENCE MEMBERSHIP CARDS (Minutes, Top Song, Top Album)
                        item(key = "lib_membership_cards") {
                            Spacer(Modifier.height(8.dp))
                            BounzeListeningMembershipCardsRail(
                                snapshot = replay26Snapshot,
                                accountLabel = accountLabel,
                                onOpenReplay26 = { showReplay26Dialog = true }
                            )
                            Spacer(Modifier.height(14.dp))
                            // Downloads > Clean Row
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { libraryFilter = if (libraryFilter == "OFFLINE") "ALL" else "OFFLINE" }
                                    .padding(horizontal = 20.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, tint = tokens.palette.ink, modifier = Modifier.size(22.dp))
                                Text(
                                    text = if (offlineDownloads.isNotEmpty()) "Downloads (${offlineDownloads.size})" else "Downloads",
                                    color = tokens.palette.ink,
                                    fontFamily = tokens.displayFont,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(22.dp))
                            }
                            Spacer(Modifier.height(10.dp))
                            // Playlists Horizontal Showcase (Liked Music + New Playlist + Import + All Synced Playlists)
                            BounzeMasterPlaylistsCarousel(
                                likedCount = connectedServices.likedTracks.size + localRecentTracks.count { it.isFavorite },
                                playlists = connectedServices.playlists,
                                onOpenLikedMusic = {
                                    val likedPl = connectedServices.playlists.firstOrNull { it.isLikedCollection }
                                    if (likedPl != null) {
                                        openPlaylistDetail(likedPl)
                                    } else if (connectedServices.likedTracks.isNotEmpty()) {
                                        openPlaylistDetail(
                                            ConnectedServicePlaylist(
                                                id = "liked_auto",
                                                service = StreamingServiceSource.YOUTUBE_MUSIC,
                                                title = "Liked Music",
                                                subtitle = "Auto playlist",
                                                artworkUrl = connectedServices.likedTracks.firstOrNull()?.thumbnailUrl.orEmpty(),
                                                trackCount = connectedServices.likedTracks.size,
                                                isLikedCollection = true,
                                                tracks = connectedServices.likedTracks
                                            )
                                        )
                                    } else {
                                        showConnectServicesSheet = true
                                    }
                                },
                                onCreateNewPlaylist = { showCreatePlaylistDialog = true },
                                onOpenImportPlatforms = { showConnectServicesSheet = true },
                                onOpenPlaylist = { openPlaylistDetail(it) }
                            )
                            Spacer(Modifier.height(20.dp))
                            BounzeLibraryArtistsAndSubscriptionsSection(
                                artists = personalAlgoFeed.yourArtists,
                                subscriptions = connectedServices.subscribedArtists,
                                onOpenArtist = { openArtistPage(it) }
                            )
                        }

                        // CONNECTED SERVICES BAR (YouTube Music, Spotify, Apple Music)
                        item(key = "connected_services_bar") {
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val topPlatforms = StreamingServiceSource.entries.filter { it != StreamingServiceSource.CUSTOM_IMPORT }
                                items(topPlatforms, key = { "lib_plat_${it.id}" }) { svc ->
                                    val isLinked = if (svc == StreamingServiceSource.YOUTUBE_MUSIC) signedInFlag
                                        else connectedServices.connectedServices.contains(svc)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (isLinked) HubBounzeLime else tokens.palette.surface)
                                            .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                                            .clickable { showConnectServicesSheet = true }
                                            .padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp)
                                    ) {
                                        BounzePlatformBrandLogo(service = svc, modifier = Modifier.size(30.dp))
                                        Column {
                                            Text(svc.displayName, color = if (isLinked) HubBounzeInkDark else tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 12.sp, fontWeight = FontWeight.Black)
                                            Text(if (isLinked) "SYNCED" else "CONNECT", color = if (isLinked) HubBounzeInkDark.copy(alpha = 0.75f) else tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(horizontal = 20.dp)) {
                                listOf(
                                    "ALL" to "Playlists (${connectedServices.playlists.size})",
                                    "SAVED" to "Saved (${cloudAsItems.size})",
                                    "OFFLINE" to "Offline (${offlineDownloads.size})"
                                ).forEach { (key, lbl) ->
                                    val sel = libraryFilter == key
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (sel) HubBounzeLime else tokens.palette.surface)
                                            .border(
                                                width = if (sel) 2.dp else 1.5.dp,
                                                color = if (sel) tokens.palette.borderColor else tokens.palette.borderColor.copy(alpha = 0.45f),
                                                shape = CircleShape
                                            )
                                            .clickable { libraryFilter = key }
                                            .padding(horizontal = 14.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = lbl,
                                            color = if (sel) HubBounzeInkDark else tokens.palette.ink,
                                            fontFamily = tokens.displayFont,
                                            fontSize = 12.5.sp,
                                            fontWeight = if (sel) FontWeight.Black else FontWeight.SemiBold
                                        )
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
                                        .background(tokens.palette.surface)
                                        .border(1.6.dp, tokens.palette.borderColor.copy(alpha = 0.50f), RoundedCornerShape(16.dp))
                                        .clickable { showConnectServicesSheet = true }
                                        .padding(14.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(HubBounzePink)
                                            .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                                    ) {
                                        Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = HubBounzeInkDark, modifier = Modifier.size(22.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (signedInFlag || connectedServices.isSpotifySignedIn || connectedServices.isAppleMusicSignedIn)
                                                "Manage Connected Accounts"
                                            else
                                                "Connect Streaming Services",
                                            color = tokens.palette.ink,
                                            fontFamily = tokens.displayFont,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                        Text(
                                            text = if (accountLabel.isNotBlank()) "Signed in: $accountLabel" else "Sync real playlists from YouTube Music, Spotify & Apple Music",
                                            color = tokens.palette.inkMuted,
                                            fontSize = 12.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(HubBounzeLime)
                                            .border(1.4.dp, tokens.palette.borderColor, CircleShape)
                                            .padding(horizontal = 11.dp, vertical = 6.dp)
                                    ) {
                                        Text("SYNC", color = HubBounzeInkDark, fontFamily = tokens.monoFont, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
                                    }
                                }
                            }

                            if (connectedServices.playlists.isNotEmpty()) {
                                item(key = "lib_real_playlists_hdr") {
                                    Spacer(modifier = Modifier.height(20.dp))
                                    HubSectionTitle("Your Real Playlists")
                                    Spacer(modifier = Modifier.height(10.dp))
                                }
                                val pCols = if (isTablet) 4 else 2
                                itemsIndexed(connectedServices.playlists.chunked(pCols), key = { idx, r -> "pl_row_${idx}_${r.firstOrNull()?.id.orEmpty()}" }) { _, row ->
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
                            if (cloudAsItems.isEmpty()) {
                                item(key = "no_saved") {
                                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 44.dp), contentAlignment = Alignment.Center) {
                                        Text("No saved cloud tracks yet", color = tokens.palette.inkMuted, fontSize = 14.sp)
                                    }
                                }
                            } else {
                                itemsIndexed(cloudAsItems, key = { i, it -> "sv_${i}_${it.videoId}" }) { _, item ->
                                    HubTrackRow(
                                        item = item,
                                        indexNumber = null,
                                        onPlay = { (com.example.orng.online.BounzeSmartQueueBridge.onPlayTrackWithQueue?.invoke(item, cloudAsItems) ?: onPlayAudio(item)) },
                                        onVideo = { onWatchVideo(item.copy(isVideo = true)) },
                                        onMore = { selectedTrackSheet = item },
                                        onDelete = { onRemoveCloudSaved(item.videoId) }
                                    )
                                }
                            }
                        }

                        if (libraryFilter == "OFFLINE") {
                            if (offlineDownloads.isEmpty()) {
                                item(key = "no_offline") {
                                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 44.dp), contentAlignment = Alignment.Center) {
                                        Text("Offline vault is empty", color = tokens.palette.inkMuted, fontSize = 14.sp)
                                    }
                                }
                            } else {
                                itemsIndexed(offlineDownloads, key = { idx, dl -> "off_${idx}_${dl.videoId}_${dl.isVideo}" }) { _, dl ->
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
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(tokens.palette.surface2)
                                                    .border(1.3.dp, tokens.palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                            ) {
                                                val art = ""
                                                if (art.startsWith("http")) {
                                                    AsyncImage(model = art, contentDescription = dl.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                                } else {
                                                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(22.dp).align(Alignment.Center))
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(dl.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(dl.artist, color = tokens.palette.inkMuted, fontSize = 12.5.sp, maxLines = 1)
                                            }
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete download",
                                                tint = tokens.palette.inkMuted,
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clickable { onDeleteOfflineDownload(dl) }
                                            )
                                        }
                                        HorizontalDivider(color = tokens.palette.borderColor.copy(alpha = 0.14f), thickness = 0.8.dp, modifier = Modifier.padding(start = 82.dp, end = 20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // PLAYLIST DETAIL SHEET (NATIVE BOUNZE THEME)
            openedPlaylist?.let { pl ->
                ModalBottomSheet(
                    onDismissRequest = { openedPlaylist = null },
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                    containerColor = tokens.palette.bg,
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
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(HubBounzeSky)
                                    .border(1.2.dp, tokens.palette.borderColor, CircleShape)
                                    .padding(horizontal = 9.dp, vertical = 2.dp)
                            ) {
                                Text(pl.service.displayName.uppercase(Locale.US), color = HubBounzeInkDark, fontFamily = tokens.monoFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(pl.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 22.sp, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (pl.subtitle.isNotBlank()) {
                                Text(pl.subtitle, color = tokens.palette.inkMuted, fontSize = 13.sp)
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(HubBounzeLime)
                                        .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(13.dp))
                                        .clickable(enabled = openedPlaylistTracks.isNotEmpty()) {
                                            val first = openedPlaylistTracks.firstOrNull() ?: return@clickable
                                            val fullPl = openedPlaylistTracks
                                            openedPlaylist = null
                                            (com.example.orng.online.BounzeSmartQueueBridge.onPlayTrackWithQueue?.invoke(first, fullPl) ?: onPlayAudio(first))
                                        }
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = HubBounzeInkDark, modifier = Modifier.size(20.dp))
                                    Text("PLAY", color = HubBounzeInkDark, fontFamily = tokens.monoFont, fontSize = 12.5.sp, fontWeight = FontWeight.Black)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(HubBounzeSky)
                                        .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(13.dp))
                                        .clickable(enabled = openedPlaylistTracks.isNotEmpty()) {
                                            val shuf = openedPlaylistTracks.shuffled()
                                            val rand = shuf.firstOrNull() ?: return@clickable
                                            openedPlaylist = null
                                            (com.example.orng.online.BounzeSmartQueueBridge.onPlayTrackWithQueue?.invoke(rand, shuf) ?: onPlayAudio(rand))
                                        }
                                ) {
                                    Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = HubBounzeInkDark, modifier = Modifier.size(18.dp))
                                    Text("SHUFFLE", color = HubBounzeInkDark, fontFamily = tokens.monoFont, fontSize = 12.5.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = tokens.palette.borderColor.copy(alpha = 0.20f), thickness = 0.8.dp)

                        if (loadingPlaylistTracks) {
                            Box(modifier = Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = tokens.palette.ink, strokeWidth = 2.4.dp)
                            }
                        } else {
                            LazyColumn(modifier = Modifier.fillMaxWidth().height(420.dp)) {
                                itemsIndexed(openedPlaylistTracks, key = { idx, tr -> "pt_${idx}_${tr.videoId}" }) { idx, tr ->
                                    HubTrackRow(
                                        item = tr,
                                        indexNumber = idx + 1,
                                        onPlay = {
                                            val fullPl = openedPlaylistTracks
                                            openedPlaylist = null
                                            (com.example.orng.online.BounzeSmartQueueBridge.onPlayTrackWithQueue?.invoke(tr, fullPl) ?: onPlayAudio(tr))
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

            // CONNECT SERVICES SHEET (NATIVE BOUNZE THEME)
            if (showReplay26Dialog) {
                BounzeReplay26StoryDialog(
                    snapshot = replay26Snapshot,
                    onShowToast = onShowToast,
                    onDismiss = { showReplay26Dialog = false }
                )
            }
            if (showHubMultiPlatformSync) {
                com.example.orng.ui.studio.BounzeMultiPlatformSyncDialog(
                    onDismiss = { showHubMultiPlatformSync = false },
                    onShowToast = onShowToast
                )
            }

    if (showSwitchAccountDialog) {
        BounzeSwitchAccountDialog(
            accountLabel = accountLabel,
            connectedCount = connectedServiceCount,
            onAddAccount = { showConnectServicesSheet = true },
            onManageAccounts = { showConnectServicesSheet = true },
            onDismiss = { showSwitchAccountDialog = false }
        )
    }

    if (showAllMoodsDialog) {
        BounzeAll28MoodsFullscreenDialog(
            onSelectMood = { mood -> playMoodOrStationQuery(mood.title, mood.query) },
            onDismiss = { showAllMoodsDialog = false }
        )
    }

    if (showExploreDrillDown) {
        BounzeExploreDrillDownDialog(
            newReleases = personalAlgoFeed.newReleasesForYou.ifEmpty { exploreAlbums },
            onOpenAlbum = { alb -> returnToArtist = null; activeArtistDetail = null; activeAlbumDetail = alb },
            onSelectGenre = { card -> playMoodOrStationQuery(card.title, card.query) },
            onDismiss = { showExploreDrillDown = false }
        )
    }

    if (showRadioDrillDown) {
        BounzeRadioDrillDownDialog(
            topArtists = personalAlgoFeed.yourArtists.map { it.name },
            onStartStation = { stTitle, stQuery -> playMoodOrStationQuery(stTitle, stQuery) },
            onDismiss = { showRadioDrillDown = false }
        )
    }

    if (showCreatePlaylistDialog) {
        com.example.orng.ui.studio.BounzeFlagshipPlaylistStudioDialog(
            allTracks = localRecentTracks,
            initialName = "",
            initialTrackIds = emptyList(),
            onSavePlaylist = { plTitle, trackIds, description, coverAccentHex, isPublicProfile ->
                val finalTitle = plTitle.ifBlank { "My BOUNZE! Mix" }
                BounzeMultiServicePlaylistEngine.createUserPlaylist(context, finalTitle)
                if (isPublicProfile) {
                    com.example.orng.social.BounzeSocialProfileAndChatEngine.publishPublicPlaylist(
                        context = context,
                        title = finalTitle,
                        trackCount = trackIds.size,
                        moodTag = description.trim().take(24).ifBlank { "Public Mix" },
                        coverAccentHex = coverAccentHex
                    )
                }
                showCreatePlaylistDialog = false
                scope.launch {
                    syncConnectedServices(force = true)
                    onShowToast("Created playlist: $finalTitle")
                }
            },
            onShowToast = onShowToast,
            onDismiss = { showCreatePlaylistDialog = false }
        )
    }

    if (showConnectServicesSheet) {
                BounzeStreamingPlatformsDialog(
                    initialTab = 0,
                    isGoogleSignedIn = signedInFlag,
                    onSignInGoogle = onSignInGoogle,
                    onPlayTrack = { item ->
                        showConnectServicesSheet = false
                        onPlayAudio(item)
                    },
                    onShowToast = onShowToast,
                    onDismiss = {
                        showConnectServicesSheet = false
                        scope.launch { syncConnectedServices(true) }
                    }
                )
            }

            // TRACK OPTIONS SHEET (NATIVE BOUNZE THEME)
            selectedTrackSheet?.let { tr ->
                ModalBottomSheet(
                    onDismissRequest = { selectedTrackSheet = null },
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                    containerColor = tokens.palette.bg,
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
                        Text(tr.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 16.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(tr.artist.replace(" - Topic", "", ignoreCase = true), color = tokens.palette.inkMuted, fontSize = 13.sp, modifier = Modifier.padding(bottom = 6.dp))
                        HorizontalDivider(color = tokens.palette.borderColor.copy(alpha = 0.20f), thickness = 0.8.dp)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth().clickable { selectedTrackSheet = null; onPlayAudio(tr) }.padding(vertical = 11.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = tokens.palette.ink)
                            Text("Play Audio", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth().clickable { selectedTrackSheet = null; onWatchVideo(tr.copy(isVideo = true)) }.padding(vertical = 11.dp)
                        ) {
                            Icon(Icons.Rounded.OndemandVideo, contentDescription = null, tint = tokens.palette.ink)
                            Text("Watch Video", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth().clickable { selectedTrackSheet = null; onSaveToLibrary(tr); onShowToast("Saved to library") }.padding(vertical = 11.dp)
                        ) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, tint = tokens.palette.ink)
                            Text("Save to Library", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth().clickable { selectedTrackSheet = null; onDownloadMedia(tr, false) }.padding(vertical = 11.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, tint = tokens.palette.ink)
                            Text("Download Offline", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 15.sp, fontWeight = FontWeight.Bold)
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
                    onPlayTrack = { track, list ->
                        val bridge = com.example.orng.online.BounzeSmartQueueBridge.onPlayTrackWithQueue
                        if (list.size > 1 && bridge != null) bridge.invoke(track, list) else onPlayAudio(track)
                    },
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
                    onPlayTrack = { track, list ->
                        val bridge = com.example.orng.online.BounzeSmartQueueBridge.onPlayTrackWithQueue
                        if (list.size > 1 && bridge != null) bridge.invoke(track, list) else onPlayAudio(track)
                    },
                    onPlayVideo = { vid -> onWatchVideo(vid.copy(isVideo = true)) },
                    onOpenArtist = { art -> openArtistPage(art) },
                    onLongPressTrack = { tr -> selectedTrackSheet = tr }
                )
            }
        }
    }
}

@Composable
private fun HubSectionTitle(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val tokens = LocalOrngTokens.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .then(if (onAction != null) Modifier.clickable(onClick = onAction) else Modifier)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 20.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.3).sp)
            if (onAction != null) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(20.dp))
            }
        }
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(tokens.palette.surface)
                    .border(1.3.dp, tokens.palette.borderColor.copy(alpha = 0.50f), CircleShape)
                    .padding(horizontal = 11.dp, vertical = 4.dp)
            ) {
                Text(actionLabel, color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
            }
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
    val tokens = LocalOrngTokens.current
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(mix.startColor, mix.endColor),
                    start = Offset.Zero,
                    end = Offset(480f, 320f)
                )
            )
            .border(1.5.dp, tokens.palette.borderColor.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            when (mix.styleIdx % 4) {
                0 -> drawCircle(Color.White.copy(alpha = 0.16f), radius = h * 0.58f, center = Offset(w * 0.88f, h * 0.20f))
                1 -> drawCircle(Color.White.copy(alpha = 0.16f), radius = h * 0.45f, center = Offset(w * 0.85f, h * 0.25f), style = Stroke(width = 3f))
                2 -> drawCircle(Color.Black.copy(alpha = 0.16f), radius = h * 0.65f, center = Offset(w * 0.15f, h * 0.90f))
                else -> drawCircle(Color.White.copy(alpha = 0.16f), radius = h * 0.50f, center = Offset(w * 0.80f, h * 0.78f))
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(0.0f to Color.Transparent, 1.0f to Color.Black.copy(alpha = 0.42f)))
        )
        Column(modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)) {
            Text(mix.title, color = Color.White, fontFamily = tokens.displayFont, fontSize = 15.5.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(mix.subtitle, color = Color.White.copy(alpha = 0.80f), fontFamily = tokens.monoFont, fontSize = 10.sp, maxLines = 1)
        }
    }
}

@Composable
private fun ConnectedPlaylistSquareCard(
    playlist: ConnectedServicePlaylist,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Column(modifier = modifier.width(152.dp).clickable(onClick = onClick)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(tokens.palette.surface2)
                .border(1.5.dp, tokens.palette.borderColor.copy(alpha = 0.48f), RoundedCornerShape(14.dp))
        ) {
            if (playlist.artworkUrl.startsWith("http")) {
                AsyncImage(model = playlist.artworkUrl, contentDescription = playlist.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(38.dp).align(Alignment.Center))
            }
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(playlist.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        val badge = playlist.service.displayName
        val countTxt = if (playlist.trackCount > 0) "$badge \u2022 ${playlist.trackCount} songs" else badge
        Text(countTxt, color = tokens.palette.inkMuted, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
    val tokens = LocalOrngTokens.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (connected) accentColor.copy(alpha = 0.16f) else tokens.palette.surface)
            .border(
                width = 1.4.dp,
                color = if (connected) accentColor else tokens.palette.borderColor.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
    ) {
        Icon(
            imageVector = if (connected) Icons.Rounded.CheckCircle else Icons.Rounded.Link,
            contentDescription = null,
            tint = if (connected) accentColor else tokens.palette.inkMuted,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = name,
            color = tokens.palette.ink,
            fontFamily = tokens.displayFont,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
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
    val tokens = LocalOrngTokens.current
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(tokens.palette.surface2)
            .border(1.2.dp, tokens.palette.borderColor.copy(alpha = 0.40f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        if (value.isEmpty()) {
            Text(placeholder, color = tokens.palette.inkMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(color = tokens.palette.ink, fontSize = 13.5.sp),
            cursorBrush = SolidColor(tokens.palette.ink),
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
    onMore: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val tokens = LocalOrngTokens.current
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
                    text = String.format(Locale.US, "%02d", indexNumber),
                    color = tokens.palette.inkMuted,
                    fontSize = 12.5.sp,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(24.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tokens.palette.surface2)
                    .border(1.3.dp, tokens.palette.borderColor.copy(alpha = 0.42f), RoundedCornerShape(10.dp))
            ) {
                if (item.thumbnailUrl.startsWith("http")) {
                    AsyncImage(model = YouTubeCatalogService.upgradeArtworkUrl(item.thumbnailUrl, 320), contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(22.dp).align(Alignment.Center))
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(item.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val sub = cleanHubSubtitle(item.artist, item.album, item.title)
                val dur = formatHubDuration(item.durationSec)
                val meta = listOfNotNull(sub.takeIf { it.isNotBlank() }, dur.takeIf { it.isNotBlank() }).joinToString(" \u2022 ")
                if (meta.isNotBlank()) {
                    Text(meta, color = tokens.palette.inkMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(HubBounzeSky.copy(alpha = 0.85f))
                    .border(1.2.dp, tokens.palette.borderColor.copy(alpha = 0.60f), CircleShape)
                    .clickable(onClick = onVideo)
            ) {
                Icon(Icons.Rounded.OndemandVideo, contentDescription = "Video", tint = HubBounzeInkDark, modifier = Modifier.size(15.dp))
            }
            if (onDelete != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(28.dp).clip(CircleShape).clickable(onClick = onDelete)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", tint = tokens.palette.inkMuted, modifier = Modifier.size(18.dp))
                }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(28.dp).clip(CircleShape).clickable(onClick = onMore)
            ) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "More", tint = tokens.palette.inkMuted, modifier = Modifier.size(18.dp))
            }
        }
        HorizontalDivider(
            color = tokens.palette.borderColor.copy(alpha = 0.14f),
            thickness = 0.8.dp,
            modifier = Modifier.padding(start = if (indexNumber != null) 106.dp else 82.dp, end = 20.dp)
        )
    }
}
