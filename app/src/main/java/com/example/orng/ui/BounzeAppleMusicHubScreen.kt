package com.example.orng.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Radio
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
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.auth.GoogleAccountSnapshot
import com.example.orng.auth.SavedYouTubeTrackDoc
import com.example.orng.data.TrackEntity
import com.example.orng.online.BounzeArtistChannelNormalizer
import com.example.orng.online.BounzeArtistClickLock
import com.example.orng.online.BounzeMultiServicePlaylistEngine
import com.example.orng.online.BounzePersonalAlgorithmAndVibeEngine
import com.example.orng.online.BounzeSmartQueueBridge
import com.example.orng.online.ConnectedServicePlaylist
import com.example.orng.online.ConnectedServicesSyncSnapshot
import com.example.orng.online.DownloadTaskProgress
import com.example.orng.online.OfflineDownloadItem
import com.example.orng.online.PersonalTopPickCard
import com.example.orng.online.PersonalTopPickKind
import com.example.orng.online.RealPersonalHubAlgorithmFeed
import com.example.orng.online.StreamAlbumDetailScreen
import com.example.orng.online.StreamArtistDetailScreen
import com.example.orng.online.StreamingServiceSource
import com.example.orng.online.YouTubeCatalogService
import com.example.orng.online.YouTubeMusicService
import com.example.orng.online.YouTubePersonalLibraryClient
import com.example.orng.online.YtAlbumItem
import com.example.orng.online.YtArtistItem
import com.example.orng.online.YtMusicItem
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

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
    EditorialMixCard("Today's Hits", "Global Pop & Chart", "pop hits 2026 official audio", Color(0xFFD81B60), Color(0xFF4A148C), 0),
    EditorialMixCard("K-Pop Spotlight", "Seoul & Global", "kpop hit songs official audio", Color(0xFF0097A7), Color(0xFF1A237E), 1),
    EditorialMixCard("Mandopop & C-Pop", "Mandopop & Modern Hits", "cpop hit songs official audio", Color(0xFFE53935), Color(0xFF880E4F), 2),
    EditorialMixCard("Tokyo Pop", "J-Pop & City Sound", "jpop hit songs official audio", Color(0xFFEF6C00), Color(0xFFB71C1C), 3),
    EditorialMixCard("Eurovision Mix", "ESC & Pop Anthems", "eurovision song contest official", Color(0xFF3949AB), Color(0xFF512DA8), 0),
    EditorialMixCard("Chill & Late Night", "Smooth & Atmospheric", "late night r&b chill pop", Color(0xFF00796B), Color(0xFF1B263B), 1)
)

private val featuredArtistNames = listOf(
    "Adele", "Freya Skye", "UNINE", "R1SE", "SEVENTEEN", "RIIZE", "Lady Gaga", "Ariana Grande"
)

private fun formatHubDuration(sec: Long): String {
    if (sec <= 0L) return ""
    val m = sec / 60L
    val s = sec % 60L
    return if (s < 10L) "$m:0$s" else "$m:$s"
}

private fun normalizedArtistDisplay(raw: String): String {
    val primary = BounzeArtistChannelNormalizer.normalizeArtistName(raw)
    return primary.ifBlank { raw.replace(" - Topic", "", ignoreCase = true).trim() }
}

private fun cleanHubSubtitle(artist: String, album: String, title: String): String {
    val cleanArtist = normalizedArtistDisplay(artist)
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

/**
 * Subtle hardware-grade spring press feedback for editorial cards, tiles, pills, and portraits.
 */
private fun Modifier.hubSpringPress(
    enabled: Boolean = true,
    pressedScale: Float = 0.968f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "hub_spring_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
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
    val hairlineColor = tokens.palette.borderColor.copy(alpha = if (tokens.palette.isDark) 0.18f else 0.14f)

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

    val replay26Snapshot = remember(
        localRecentTracks,
        connectedServices.playlists,
        connectedServices.likedTracks,
        personalAlgoFeed.listenAgainTracks
    ) {
        buildRealReplay26Snapshot(
            context = context,
            localTracks = localRecentTracks,
            connected = connectedServices,
            algoFeed = personalAlgoFeed
        )
    }

    fun playTrackWithContextQueue(track: YtMusicItem, pool: List<YtMusicItem>) {
        val cleanTrack = BounzeArtistChannelNormalizer.normalizeItem(track)
        val cleanPool = pool.map { BounzeArtistChannelNormalizer.normalizeItem(it) }
        val bridge = BounzeSmartQueueBridge.onPlayTrackWithQueue
        if (bridge != null && cleanPool.isNotEmpty()) {
            bridge.invoke(cleanTrack, cleanPool)
        } else {
            onPlayAudio(cleanTrack)
        }
    }

    fun playMoodOrStationQuery(label: String, queryText: String) {
        scope.launch {
            onShowToast("Tuning $label...")
            val hits = runCatching {
                YouTubeCatalogService.searchOfficialSongs(queryText, maxItems = 18)
            }.getOrDefault(emptyList())
                .map { BounzeArtistChannelNormalizer.normalizeItem(it) }
            val diverseHits = BounzePersonalAlgorithmAndVibeEngine.diversifyTrackShelf(hits, limit = 18, maxPerArtist = 2)
            val first = diverseHits.firstOrNull()
            if (first != null) {
                playTrackWithContextQueue(first, diverseHits)
                onOpenNowPlaying()
            } else {
                onShowToast("Could not load $label mix right now")
            }
        }
    }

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
                    .map { BounzeArtistChannelNormalizer.normalizeItem(it) }
            }
            val albumsDef = async {
                runCatching { YouTubeCatalogService.searchAlbums("top pop albums 2026", maxItems = 24) }
                    .getOrDefault(emptyList())
                    .map { BounzeArtistChannelNormalizer.normalizeAlbumItem(it) }
            }
            val videosDef = async {
                runCatching { YouTubeMusicService.searchMusic("official music video hits", videosOnly = true) }
                    .getOrDefault(emptyList())
                    .map { BounzeArtistChannelNormalizer.normalizeItem(it) }
            }
            val artistsDef = async {
                featuredArtistNames.take(8).mapNotNull { name ->
                    runCatching {
                        YouTubeCatalogService.searchArtists(name)
                            .map { BounzeArtistChannelNormalizer.normalizeArtistItem(it) }
                            .firstOrNull {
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
        if (force) BounzePersonalAlgorithmAndVibeEngine.clearVibeCache()
        val snap = runCatching {
            BounzeMultiServicePlaylistEngine.fetchAllConnectedPlaylists(context, forceRefresh = force)
        }.getOrDefault(ConnectedServicesSyncSnapshot())
        connectedServices = snap
        val localPairs = localRecentTracks.map { it.title to it.artist }
        val savedItems = cloudSaved.map { doc ->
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
        openedPlaylistTracks = pl.tracks.map { BounzeArtistChannelNormalizer.normalizeItem(it) }
        if (pl.tracks.isEmpty()) {
            scope.launch {
                loadingPlaylistTracks = true
                openedPlaylistTracks = BounzeMultiServicePlaylistEngine
                    .fetchPlaylistTracksOnDemand(context, pl)
                    .map { BounzeArtistChannelNormalizer.normalizeItem(it) }
                loadingPlaylistTracks = false
            }
        }
    }

    fun openArtistPage(art: YtArtistItem) {
        val cleanArt = BounzeArtistChannelNormalizer.normalizeArtistItem(art)
        BounzeArtistClickLock.recordArtistTap(cleanArt.name, cleanArt.browseId, cleanArt.thumbnailUrl)
        returnToArtist = null
        activeAlbumDetail = null
        activeArtistDetail = cleanArt
    }

    fun openAlbumPage(alb: YtAlbumItem) {
        val cleanAlb = BounzeArtistChannelNormalizer.normalizeAlbumItem(alb)
        returnToArtist = null
        activeArtistDetail = null
        activeAlbumDetail = cleanAlb
    }

    val cloudAsItems = remember(cloudSaved) {
        cloudSaved.map { doc ->
            BounzeArtistChannelNormalizer.normalizeItem(
                YtMusicItem(
                    videoId = doc.videoId,
                    title = doc.title,
                    artist = doc.artist,
                    album = "",
                    durationSec = doc.durationSec,
                    thumbnailUrl = doc.thumbnailUrl,
                    isVideo = false
                )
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
    val firstName = remember(accountLabel) {
        accountLabel.trim().substringBefore(" ").takeIf { it.isNotBlank() && !it.contains("@") }.orEmpty()
    }

    val normalizedYourArtists = remember(personalAlgoFeed.yourArtists, connectedServices.subscribedArtists, exploreArtists) {
        val merged = (personalAlgoFeed.yourArtists + connectedServices.subscribedArtists + exploreArtists)
            .map { BounzeArtistChannelNormalizer.normalizeArtistItem(it) }
            .filter { art ->
                art.name.isNotBlank() && !BounzeArtistChannelNormalizer.isUmbrellaLabelChannel(art.name)
            }
        val byKey = LinkedHashMap<String, YtArtistItem>()
        merged.forEach { art ->
            val key = BounzeArtistChannelNormalizer.canonicalArtistKey(art.name)
            if (key.length < 2) return@forEach
            val existing = byKey[key]
            if (existing == null || (!existing.thumbnailUrl.startsWith("http") && art.thumbnailUrl.startsWith("http"))) {
                byKey[key] = art
            }
        }
        byKey.values.take(14).toList()
    }

    val normalizedListenAgain = remember(personalAlgoFeed.listenAgainTracks, localRecentTracks, chartTracks) {
        val base = personalAlgoFeed.listenAgainTracks.ifEmpty {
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
        base.map { BounzeArtistChannelNormalizer.normalizeItem(it) }.take(16)
    }

    val normalizedQuickPicks = remember(personalAlgoFeed.quickPicksForYou, chartTracks) {
        val raw = personalAlgoFeed.quickPicksForYou.ifEmpty { chartTracks }
        BounzePersonalAlgorithmAndVibeEngine.diversifyTrackShelf(raw, limit = 16, maxPerArtist = 2)
    }

    val normalizedMoreLike = remember(personalAlgoFeed.moreLikeTopArtist) {
        personalAlgoFeed.moreLikeTopArtist.map { BounzeArtistChannelNormalizer.normalizeItem(it) }
    }

    val normalizedDiscoveryRadar = remember(personalAlgoFeed.discoveryRadarTracks, personalAlgoFeed.discoveryForYourVibe) {
        personalAlgoFeed.discoveryRadarTracks
            .ifEmpty { personalAlgoFeed.discoveryForYourVibe }
            .map { BounzeArtistChannelNormalizer.normalizeItem(it) }
            .take(16)
    }

    val normalizedNewReleases = remember(personalAlgoFeed.newReleasesForYou, exploreAlbums) {
        personalAlgoFeed.newReleasesForYou
            .ifEmpty { exploreAlbums }
            .map { BounzeArtistChannelNormalizer.normalizeAlbumItem(it) }
            .take(14)
    }

    val pickedForYouCards = remember(
        personalAlgoFeed.pickedForYou,
        normalizedListenAgain,
        normalizedNewReleases,
        personalAlgoFeed.topArtistSpotlightName,
        normalizedMoreLike,
        normalizedQuickPicks
    ) {
        if (personalAlgoFeed.pickedForYou.isNotEmpty()) {
            personalAlgoFeed.pickedForYou
        } else {
            buildList {
                normalizedListenAgain.firstOrNull()?.let { tr ->
                    add(
                        PersonalTopPickCard(
                            id = "fallback_continue_${tr.videoId}",
                            kind = PersonalTopPickKind.CONTINUE_LISTENING,
                            eyebrow = "CONTINUE LISTENING",
                            title = tr.title,
                            subtitle = normalizedArtistDisplay(tr.artist),
                            artistName = normalizedArtistDisplay(tr.artist),
                            artworkUrl = tr.thumbnailUrl,
                            tracks = normalizedListenAgain.take(12)
                        )
                    )
                }
                normalizedNewReleases.firstOrNull()?.let { alb ->
                    val artName = normalizedArtistDisplay(alb.artist)
                    add(
                        PersonalTopPickCard(
                            id = "fallback_release_${alb.browseId.ifBlank { alb.title }}",
                            kind = PersonalTopPickKind.LATEST_RELEASE,
                            eyebrow = "NEW RELEASE",
                            title = alb.title,
                            subtitle = listOfNotNull(
                                artName.takeIf { it.isNotBlank() },
                                alb.year.takeIf { it.isNotBlank() }
                            ).joinToString(" \u2022 "),
                            artistName = artName,
                            artworkUrl = alb.thumbnailUrl,
                            album = alb
                        )
                    )
                }
                val topArtist = normalizedArtistDisplay(personalAlgoFeed.topArtistSpotlightName)
                if (topArtist.isNotBlank() && normalizedMoreLike.isNotEmpty()) {
                    add(
                        PersonalTopPickCard(
                            id = "fallback_more_like_$topArtist",
                            kind = PersonalTopPickKind.ARTIST_AND_SIMILAR,
                            eyebrow = "ARTIST RADIO",
                            title = "More like $topArtist",
                            subtitle = "${normalizedMoreLike.size} curated tracks",
                            artistName = topArtist,
                            artworkUrl = normalizedMoreLike.first().thumbnailUrl,
                            tracks = normalizedMoreLike
                        )
                    )
                }
                normalizedQuickPicks.getOrNull(1)?.let { qp ->
                    add(
                        PersonalTopPickCard(
                            id = "fallback_quick_${qp.videoId}",
                            kind = PersonalTopPickKind.PICKED_FOR_YOU,
                            eyebrow = "QUICK PICK",
                            title = qp.title,
                            subtitle = normalizedArtistDisplay(qp.artist),
                            artistName = normalizedArtistDisplay(qp.artist),
                            artworkUrl = qp.thumbnailUrl,
                            tracks = normalizedQuickPicks
                        )
                    )
                }
            }
        }
    }

    OrngBackdrop(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            LazyColumn(
                contentPadding = PaddingValues(top = statusTop + 6.dp, bottom = navBarBottom + 156.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // 1. CLEAN EDITORIAL HEADER (Crisp Time-of-Day Personalized Greeting + Hardware Hairlines)
                item(key = "hub_header") {
                    val hourNow = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
                    val timeGreeting = remember(hourNow, firstName) {
                        val base = when (hourNow) {
                            in 5..11 -> "Good morning"
                            in 12..17 -> "Good afternoon"
                            in 18..21 -> "Good evening"
                            else -> "Late night"
                        }
                        if (firstName.isNotBlank()) "$base, $firstName" else base
                    }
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (onExitHubToLocal != null) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(tokens.palette.surface)
                                            .border(0.85.dp, hairlineColor, CircleShape)
                                            .hubSpringPress(pressedScale = 0.92f) { onExitHubToLocal() }
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = "Back",
                                            tint = tokens.palette.ink,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = timeGreeting,
                                        color = tokens.palette.inkMuted,
                                        fontFamily = tokens.bodyFont,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = when (activeSection) {
                                            HubSectionTab.HOME -> "Home"
                                            HubSectionTab.EXPLORE -> "Explore"
                                            HubSectionTab.LIBRARY -> "Library"
                                        },
                                        color = tokens.palette.ink,
                                        fontFamily = tokens.displayFont,
                                        fontSize = 31.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = (-0.9).sp,
                                        maxLines = 1,
                                        softWrap = false,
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
                                        .border(0.85.dp, hairlineColor, CircleShape)
                                        .hubSpringPress(pressedScale = 0.92f) {
                                            scope.launch {
                                                loadCatalogDiscovery(force = true)
                                                syncConnectedServices(force = true)
                                            }
                                        }
                                ) {
                                    if (catalogRefreshing || serviceSyncLoading) {
                                        CircularProgressIndicator(
                                            color = tokens.palette.ink,
                                            strokeWidth = 1.8.dp,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Icon(
                                            Icons.Rounded.Refresh,
                                            contentDescription = "Refresh",
                                            tint = tokens.palette.ink,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier
                                        .height(38.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (connectedServiceCount > 0 || signedInFlag) tokens.palette.accent
                                            else tokens.palette.surface
                                        )
                                        .border(
                                            width = 0.85.dp,
                                            color = if (connectedServiceCount > 0 || signedInFlag) Color.Transparent else hairlineColor,
                                            shape = CircleShape
                                        )
                                        .hubSpringPress(pressedScale = 0.94f) { showSwitchAccountDialog = true }
                                        .padding(horizontal = 12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountCircle,
                                        contentDescription = "Accounts",
                                        tint = if (connectedServiceCount > 0 || signedInFlag) tokens.palette.onAccent else tokens.palette.ink,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Text(
                                        text = if (connectedServiceCount > 0) "$connectedServiceCount" else "Sync",
                                        color = if (connectedServiceCount > 0 || signedInFlag) tokens.palette.onAccent else tokens.palette.ink,
                                        fontFamily = tokens.displayFont,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (externalPrimaryTab == null) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(tokens.palette.surface)
                                    .border(0.85.dp, hairlineColor, RoundedCornerShape(12.dp))
                                    .padding(3.dp)
                            ) {
                                HubSectionTab.entries.forEach { tab ->
                                    val selected = activeSection == tab
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(if (selected) tokens.palette.accent else Color.Transparent)
                                            .hubSpringPress(pressedScale = 0.96f) { selectSection(tab) }
                                            .padding(vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = tab.label,
                                            color = if (selected) tokens.palette.onAccent else tokens.palette.inkMuted,
                                            fontFamily = tokens.displayFont,
                                            fontSize = 13.sp,
                                            fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                when (activeSection) {
                    HubSectionTab.HOME -> {
                        // 1. COMPACT EDITORIAL ACTION PILLS (Bounzeback + Platforms + Time-of-Day Mood)
                        item(key = "home_action_pills") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                item(key = "pill_bounzeback") {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(tokens.palette.accent)
                                            .hubSpringPress(pressedScale = 0.94f) { showReplay26Dialog = true }
                                            .padding(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = "Bounzeback '${replay26Snapshot.year % 100}",
                                            color = tokens.palette.onAccent,
                                            fontFamily = tokens.displayFont,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Icon(
                                            Icons.Rounded.PlayArrow,
                                            contentDescription = "Open Bounzeback",
                                            tint = tokens.palette.onAccent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                item(key = "pill_platforms") {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(tokens.palette.surface)
                                            .border(0.85.dp, hairlineColor, CircleShape)
                                            .hubSpringPress(pressedScale = 0.94f) { showHubMultiPlatformSync = true }
                                            .padding(horizontal = 13.dp, vertical = 8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.CloudSync,
                                            contentDescription = null,
                                            tint = tokens.palette.ink,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "Platforms",
                                            color = tokens.palette.ink,
                                            fontFamily = tokens.displayFont,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                val daypartLabel = personalAlgoFeed.daypartMoodLabel
                                val daypartQuery = personalAlgoFeed.daypartMoodQuery
                                if (daypartLabel.isNotBlank() && daypartQuery.isNotBlank()) {
                                    item(key = "pill_daypart") {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(tokens.palette.surface)
                                                .border(0.85.dp, hairlineColor, CircleShape)
                                                .hubSpringPress(pressedScale = 0.94f) {
                                                    playMoodOrStationQuery(daypartLabel, daypartQuery)
                                                }
                                                .padding(horizontal = 13.dp, vertical = 8.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Radio,
                                                contentDescription = null,
                                                tint = tokens.palette.inkMuted,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = daypartLabel,
                                                color = tokens.palette.ink,
                                                fontFamily = tokens.displayFont,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 2. PICKED FOR YOU — EDITORIAL HERO CAROUSEL
                        if (pickedForYouCards.isNotEmpty()) {
                            item(key = "home_picked_for_you") {
                                Spacer(Modifier.height(22.dp))
                                EditorialPickedForYouCarousel(
                                    cards = pickedForYouCards,
                                    onCardTap = { card ->
                                        when (card.kind) {
                                            PersonalTopPickKind.LATEST_RELEASE -> {
                                                card.album?.let { openAlbumPage(it) }
                                            }
                                            PersonalTopPickKind.TIME_OF_DAY_MOOD -> {
                                                if (card.moodQuery.isNotBlank()) {
                                                    playMoodOrStationQuery(card.title, card.moodQuery)
                                                } else {
                                                    card.tracks.firstOrNull()?.let { first ->
                                                        playTrackWithContextQueue(first, card.tracks)
                                                        onOpenNowPlaying()
                                                    }
                                                }
                                            }
                                            else -> {
                                                card.tracks.firstOrNull()?.let { first ->
                                                    playTrackWithContextQueue(first, card.tracks)
                                                    if (card.kind == PersonalTopPickKind.CONTINUE_LISTENING) {
                                                        onOpenNowPlaying()
                                                    }
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                        }

                        // 3. LISTEN AGAIN — CLEAN 2-ROW COMPACT ART GRID
                        if (normalizedListenAgain.isNotEmpty()) {
                            item(key = "home_listen_again_grid") {
                                Spacer(Modifier.height(28.dp))
                                EditorialListenAgainTwoRowGrid(
                                    title = "Listen Again",
                                    tracks = normalizedListenAgain,
                                    onPlayTrack = { tr -> playTrackWithContextQueue(tr, normalizedListenAgain) }
                                )
                            }
                        }

                        // 4. QUICK PICKS — 4-TRACK-PER-COLUMN SWIPEABLE EDITORIAL LIST (BORDERLESS + HAIRLINE DIVIDERS)
                        if (normalizedQuickPicks.isNotEmpty()) {
                            item(key = "home_quick_picks_editorial") {
                                Spacer(Modifier.height(28.dp))
                                EditorialFourRowTrackPager(
                                    title = "Quick Picks",
                                    subtitle = "Start radio from a song",
                                    tracks = normalizedQuickPicks,
                                    onPlayTrack = { tr, list -> playTrackWithContextQueue(tr, list) },
                                    onMoreTrack = { selectedTrackSheet = it }
                                )
                            }
                        }

                        // 5. YOUR ARTISTS — CIRCULAR PORTRAIT SHELF WITH NORMALIZED NAMES (BANGTANTV -> BTS)
                        if (normalizedYourArtists.isNotEmpty()) {
                            item(key = "home_your_artists") {
                                Spacer(Modifier.height(28.dp))
                                EditorialYourArtistsShelf(
                                    title = "Your Artists",
                                    artists = normalizedYourArtists,
                                    onOpenArtist = { openArtistPage(it) }
                                )
                            }
                        }

                        // 6. MORE LIKE [TOP ARTIST]
                        val spotlightArtistName = normalizedArtistDisplay(personalAlgoFeed.topArtistSpotlightName)
                        if (spotlightArtistName.isNotBlank() && normalizedMoreLike.isNotEmpty()) {
                            item(key = "home_more_like_top_artist") {
                                Spacer(Modifier.height(28.dp))
                                EditorialFourRowTrackPager(
                                    title = "More like $spotlightArtistName",
                                    subtitle = "Related artists & tracks",
                                    tracks = normalizedMoreLike,
                                    onPlayTrack = { tr, list -> playTrackWithContextQueue(tr, list) },
                                    onMoreTrack = { selectedTrackSheet = it }
                                )
                            }
                        }

                        // 7. NEW RELEASES — 148DP SQUARE ALBUM SHELF
                        if (normalizedNewReleases.isNotEmpty()) {
                            item(key = "home_new_releases") {
                                Spacer(Modifier.height(28.dp))
                                EditorialNewReleasesShelf(
                                    title = "New Releases",
                                    albums = normalizedNewReleases,
                                    onOpenAlbum = { openAlbumPage(it) }
                                )
                            }
                        }

                        // 8. DISCOVERY RADAR — STRICTLY FRESH TRACKS NEVER PLAYED BEFORE
                        if (normalizedDiscoveryRadar.isNotEmpty()) {
                            item(key = "home_discovery_radar") {
                                Spacer(Modifier.height(28.dp))
                                EditorialDiscoveryRadarShelf(
                                    title = "Discovery Radar",
                                    subtitle = "Fresh tracks outside your history",
                                    tracks = normalizedDiscoveryRadar,
                                    onPlayTrack = { tr -> playTrackWithContextQueue(tr, normalizedDiscoveryRadar) },
                                    onMoreTrack = { selectedTrackSheet = it }
                                )
                            }
                        }

                        // 9. EXPLORE & RADIO QUICK DRILL-DOWN ROWS
                        item(key = "home_explore_radio_rows") {
                            Spacer(Modifier.height(24.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(tokens.palette.surface)
                                    .border(0.85.dp, hairlineColor, RoundedCornerShape(14.dp))
                            ) {
                                EditorialNavRow(
                                    icon = Icons.Rounded.GridView,
                                    label = "Explore Genres & Charts",
                                    onClick = { showExploreDrillDown = true }
                                )
                                HorizontalDivider(
                                    color = hairlineColor,
                                    thickness = 0.75.dp,
                                    modifier = Modifier.padding(start = 52.dp)
                                )
                                EditorialNavRow(
                                    icon = Icons.Rounded.Radio,
                                    label = "Stations & Artist Radio",
                                    onClick = { showRadioDrillDown = true }
                                )
                            }
                        }

                        // 10. FIND YOUR MOOD
                        item(key = "home_find_your_mood") {
                            Spacer(Modifier.height(26.dp))
                            BounzeFindYourMoodRail(
                                onShowAllMoods = { showAllMoodsDialog = true },
                                onSelectMood = { mood -> playMoodOrStationQuery(mood.title, mood.query) }
                            )
                        }

                        // 11. YOUR REAL PLAYLISTS SHOWCASE (Synced YouTube Music, Spotify, Apple Music, Custom)
                        if (connectedServices.playlists.isNotEmpty()) {
                            item(key = "home_real_playlists_showcase") {
                                Spacer(Modifier.height(26.dp))
                                BounzeRealPlaylistsShowcaseSection(
                                    playlists = connectedServices.playlists,
                                    onOpenPlaylist = { openPlaylistDetail(it) },
                                    onSeeAllLibrary = { selectSection(HubSectionTab.LIBRARY) }
                                )
                            }
                        }

                        // 12. LIVE ACCOUNT SHELVES (when signed in, excluding generic duplicates already shown above)
                        val extraLiveShelves = personalAlgoFeed.liveShelves.filterNot { sh ->
                            val low = sh.title.lowercase(Locale.US)
                            low.contains("quick pick") || low.contains("listen again")
                        }
                        if (extraLiveShelves.isNotEmpty()) {
                            itemsIndexed(
                                extraLiveShelves.take(4),
                                key = { idx, sh -> "live_shelf_${idx}_${sh.title}" }
                            ) { _, shelf ->
                                Spacer(Modifier.height(26.dp))
                                BounzeLiveAlgorithmShelfSection(
                                    shelf = shelf,
                                    onPlaySong = { tr -> playTrackWithContextQueue(tr, shelf.songs) },
                                    onOpenAlbum = { alb -> openAlbumPage(alb) },
                                    onOpenArtist = { art -> openArtistPage(art) },
                                    onOpenPlaylist = { pl -> openPlaylistDetail(pl) }
                                )
                            }
                        }

                        // 13. TOP SONGS CHARTS FALLBACK
                        if (chartTracks.isNotEmpty()) {
                            item(key = "home_top_songs_editorial") {
                                Spacer(Modifier.height(28.dp))
                                EditorialFourRowTrackPager(
                                    title = "Top Songs",
                                    subtitle = "Global rotation",
                                    tracks = chartTracks.take(12),
                                    onPlayTrack = { tr, list -> playTrackWithContextQueue(tr, list) },
                                    onMoreTrack = { selectedTrackSheet = it }
                                )
                            }
                        }
                    }

                    HubSectionTab.EXPLORE -> {
                        item(key = "explore_tabs") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(ExploreCategoryTab.entries) { et ->
                                    val sel = exploreTab == et
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (sel) tokens.palette.accent else tokens.palette.surface)
                                            .border(
                                                width = 0.85.dp,
                                                color = if (sel) Color.Transparent else hairlineColor,
                                                shape = CircleShape
                                            )
                                            .hubSpringPress(pressedScale = 0.94f) { exploreTab = et }
                                            .padding(horizontal = 15.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = et.label,
                                            color = if (sel) tokens.palette.onAccent else tokens.palette.ink,
                                            fontFamily = tokens.displayFont,
                                            fontSize = 13.sp,
                                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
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
                                        onPlay = { playTrackWithContextQueue(tr, chartTracks) },
                                        onVideo = { onWatchVideo(tr.copy(isVideo = true)) },
                                        onMore = { selectedTrackSheet = tr }
                                    )
                                }
                            }

                            ExploreCategoryTab.ALBUMS -> {
                                val aCols = if (isTablet) 4 else 2
                                itemsIndexed(
                                    exploreAlbums.chunked(aCols),
                                    key = { idx, r -> "ea_${idx}_${r.firstOrNull()?.browseId.orEmpty()}" }
                                ) { _, row ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 8.dp)
                                    ) {
                                        row.forEach { alb ->
                                            val cleanAlb = BounzeArtistChannelNormalizer.normalizeAlbumItem(alb)
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .hubSpringPress(pressedScale = 0.96f) { openAlbumPage(cleanAlb) }
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .aspectRatio(1f)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(tokens.palette.surface2)
                                                        .border(0.75.dp, hairlineColor, RoundedCornerShape(12.dp))
                                                ) {
                                                    val art = YouTubeCatalogService.upgradeArtworkUrl(cleanAlb.thumbnailUrl, 600)
                                                    if (art.startsWith("http")) {
                                                        AsyncImage(
                                                            model = art,
                                                            contentDescription = cleanAlb.title,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Text(
                                                    text = cleanAlb.title,
                                                    color = tokens.palette.ink,
                                                    fontFamily = tokens.displayFont,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = normalizedArtistDisplay(cleanAlb.artist),
                                                    color = tokens.palette.inkMuted,
                                                    fontSize = 12.sp,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        repeat(aCols - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                                    }
                                }
                            }

                            ExploreCategoryTab.ARTISTS -> {
                                val arCols = if (isTablet) 4 else 2
                                itemsIndexed(
                                    normalizedYourArtists.ifEmpty { exploreArtists }.chunked(arCols),
                                    key = { idx, r -> "ear_${idx}_${r.firstOrNull()?.name.orEmpty()}" }
                                ) { _, row ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 10.dp)
                                    ) {
                                        row.forEach { art ->
                                            val cleanName = normalizedArtistDisplay(art.name)
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .hubSpringPress(pressedScale = 0.95f) { openArtistPage(art) }
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(112.dp)
                                                        .clip(CircleShape)
                                                        .background(tokens.palette.surface2)
                                                        .border(0.85.dp, hairlineColor, CircleShape)
                                                ) {
                                                    val img = YouTubeCatalogService.upgradeArtworkUrl(
                                                        art.thumbnailUrl,
                                                        500,
                                                        portraitFocus = true
                                                    )
                                                    if (img.startsWith("http")) {
                                                        AsyncImage(
                                                            model = img,
                                                            contentDescription = cleanName,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                    } else {
                                                        Icon(
                                                            Icons.Rounded.Person,
                                                            contentDescription = null,
                                                            tint = tokens.palette.inkMuted,
                                                            modifier = Modifier.size(42.dp).align(Alignment.Center)
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Text(
                                                    text = cleanName,
                                                    color = tokens.palette.ink,
                                                    fontFamily = tokens.displayFont,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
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
                                            .padding(horizontal = 20.dp, vertical = 6.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(tokens.palette.surface)
                                            .border(0.85.dp, hairlineColor, RoundedCornerShape(14.dp))
                                            .hubSpringPress(pressedScale = 0.975f) {
                                                scope.launch {
                                                    val hits = runCatching {
                                                        YouTubeCatalogService.searchOfficialSongs(mix.query, maxItems = 24)
                                                    }.getOrDefault(emptyList())
                                                        .map { BounzeArtistChannelNormalizer.normalizeItem(it) }
                                                    if (hits.isNotEmpty()) {
                                                        chartTracks = hits
                                                        exploreTab = ExploreCategoryTab.CHARTS
                                                    }
                                                }
                                            }
                                            .padding(12.dp)
                                    ) {
                                        EditorialMixTile(mix, width = 78.dp, height = 78.dp) {}
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = mix.title,
                                                color = tokens.palette.ink,
                                                fontFamily = tokens.displayFont,
                                                fontSize = 15.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = mix.subtitle,
                                                color = tokens.palette.inkMuted,
                                                fontSize = 12.5.sp,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(
                                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = tokens.palette.inkMuted
                                        )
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
                                                .hubSpringPress(pressedScale = 0.985f) {
                                                    onWatchVideo(vid.copy(isVideo = true))
                                                }
                                                .padding(horizontal = 20.dp, vertical = 10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(122.dp)
                                                    .aspectRatio(16f / 9f)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(tokens.palette.surface2)
                                                    .border(0.75.dp, hairlineColor, RoundedCornerShape(10.dp))
                                            ) {
                                                if (vid.thumbnailUrl.startsWith("http")) {
                                                    AsyncImage(
                                                        model = vid.thumbnailUrl,
                                                        contentDescription = vid.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Text(
                                                    text = vid.title,
                                                    color = tokens.palette.ink,
                                                    fontFamily = tokens.displayFont,
                                                    fontSize = 14.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = normalizedArtistDisplay(vid.artist),
                                                    color = tokens.palette.inkMuted,
                                                    fontSize = 12.sp,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        HorizontalDivider(
                                            color = hairlineColor,
                                            thickness = 0.75.dp,
                                            modifier = Modifier.padding(start = 154.dp, end = 20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HubSectionTab.LIBRARY -> {
                        item(key = "lib_membership_cards") {
                            Spacer(Modifier.height(8.dp))
                            BounzeListeningMembershipCardsRail(
                                snapshot = replay26Snapshot,
                                accountLabel = accountLabel,
                                onOpenReplay26 = { showReplay26Dialog = true }
                            )
                            Spacer(Modifier.height(16.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .hubSpringPress(pressedScale = 0.985f) {
                                        libraryFilter = if (libraryFilter == "OFFLINE") "ALL" else "OFFLINE"
                                    }
                                    .padding(horizontal = 20.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Download,
                                    contentDescription = null,
                                    tint = tokens.palette.ink,
                                    modifier = Modifier.size(21.dp)
                                )
                                Text(
                                    text = if (offlineDownloads.isNotEmpty()) "Downloads (${offlineDownloads.size})" else "Downloads",
                                    color = tokens.palette.ink,
                                    fontFamily = tokens.displayFont,
                                    fontSize = 16.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = tokens.palette.inkMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.height(12.dp))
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
                            Spacer(Modifier.height(22.dp))
                            BounzeLibraryArtistsAndSubscriptionsSection(
                                artists = normalizedYourArtists,
                                subscriptions = connectedServices.subscribedArtists.map {
                                    BounzeArtistChannelNormalizer.normalizeArtistItem(it)
                                },
                                onOpenArtist = { openArtistPage(it) }
                            )
                        }

                        // CONNECTED SERVICES BAR
                        item(key = "connected_services_bar") {
                            Spacer(modifier = Modifier.height(12.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val topPlatforms = StreamingServiceSource.entries.filter {
                                    it != StreamingServiceSource.CUSTOM_IMPORT
                                }
                                items(topPlatforms, key = { "lib_plat_${it.id}" }) { svc ->
                                    val isLinked = if (svc == StreamingServiceSource.YOUTUBE_MUSIC) signedInFlag
                                    else connectedServices.connectedServices.contains(svc)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isLinked) tokens.palette.accent else tokens.palette.surface)
                                            .border(
                                                width = 0.85.dp,
                                                color = if (isLinked) Color.Transparent else hairlineColor,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .hubSpringPress(pressedScale = 0.95f) { showConnectServicesSheet = true }
                                            .padding(start = 7.dp, end = 12.dp, top = 7.dp, bottom = 7.dp)
                                    ) {
                                        BounzePlatformBrandLogo(service = svc, modifier = Modifier.size(28.dp))
                                        Column {
                                            Text(
                                                text = svc.displayName,
                                                color = if (isLinked) tokens.palette.onAccent else tokens.palette.ink,
                                                fontFamily = tokens.displayFont,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (isLinked) "SYNCED" else "CONNECT",
                                                color = if (isLinked) tokens.palette.onAccent.copy(alpha = 0.78f) else tokens.palette.inkMuted,
                                                fontFamily = tokens.monoFont,
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 20.dp)
                            ) {
                                listOf(
                                    "ALL" to "Playlists (${connectedServices.playlists.size})",
                                    "SAVED" to "Saved (${cloudAsItems.size})",
                                    "OFFLINE" to "Offline (${offlineDownloads.size})"
                                ).forEach { (key, lbl) ->
                                    val sel = libraryFilter == key
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (sel) tokens.palette.accent else tokens.palette.surface)
                                            .border(
                                                width = 0.85.dp,
                                                color = if (sel) Color.Transparent else hairlineColor,
                                                shape = CircleShape
                                            )
                                            .hubSpringPress(pressedScale = 0.94f) { libraryFilter = key }
                                            .padding(horizontal = 14.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = lbl,
                                            color = if (sel) tokens.palette.onAccent else tokens.palette.ink,
                                            fontFamily = tokens.displayFont,
                                            fontSize = 12.5.sp,
                                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        if (libraryFilter == "ALL") {
                            item(key = "lib_connect_banner") {
                                Spacer(modifier = Modifier.height(16.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(tokens.palette.surface)
                                        .border(0.85.dp, hairlineColor, RoundedCornerShape(14.dp))
                                        .hubSpringPress(pressedScale = 0.975f) { showConnectServicesSheet = true }
                                        .padding(14.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(tokens.palette.surface2)
                                            .border(0.75.dp, hairlineColor, RoundedCornerShape(10.dp))
                                    ) {
                                        Icon(
                                            Icons.Rounded.QueueMusic,
                                            contentDescription = null,
                                            tint = tokens.palette.accent,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = if (signedInFlag || connectedServices.isSpotifySignedIn || connectedServices.isAppleMusicSignedIn)
                                                "Manage Connected Accounts"
                                            else
                                                "Connect Streaming Services",
                                            color = tokens.palette.ink,
                                            fontFamily = tokens.displayFont,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (accountLabel.isNotBlank()) "Signed in: $accountLabel"
                                            else "Sync playlists from YouTube Music, Spotify & Apple Music",
                                            color = tokens.palette.inkMuted,
                                            fontSize = 12.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(tokens.palette.accent)
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "SYNC",
                                            color = tokens.palette.onAccent,
                                            fontFamily = tokens.monoFont,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            if (connectedServices.playlists.isNotEmpty()) {
                                item(key = "lib_real_playlists_hdr") {
                                    Spacer(modifier = Modifier.height(24.dp))
                                    HubSectionTitle("Your Playlists")
                                    Spacer(modifier = Modifier.height(10.dp))
                                }
                                val pCols = if (isTablet) 4 else 2
                                itemsIndexed(
                                    connectedServices.playlists.chunked(pCols),
                                    key = { idx, r -> "pl_row_${idx}_${r.firstOrNull()?.id.orEmpty()}" }
                                ) { _, row ->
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
                                    Box(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 44.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "No saved cloud tracks yet",
                                            color = tokens.palette.inkMuted,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            } else {
                                itemsIndexed(cloudAsItems, key = { i, it -> "sv_${i}_${it.videoId}" }) { _, item ->
                                    HubTrackRow(
                                        item = item,
                                        indexNumber = null,
                                        onPlay = { playTrackWithContextQueue(item, cloudAsItems) },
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
                                    Box(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 44.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Offline vault is empty",
                                            color = tokens.palette.inkMuted,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            } else {
                                itemsIndexed(
                                    offlineDownloads,
                                    key = { idx, dl -> "off_${idx}_${dl.videoId}_${dl.isVideo}" }
                                ) { _, dl ->
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .hubSpringPress(pressedScale = 0.985f) { onPlayOfflineDownload(dl) }
                                                .padding(horizontal = 20.dp, vertical = 10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .background(tokens.palette.surface2)
                                                    .border(0.75.dp, hairlineColor, RoundedCornerShape(9.dp))
                                            ) {
                                                Icon(
                                                    Icons.Rounded.MusicNote,
                                                    contentDescription = null,
                                                    tint = tokens.palette.inkMuted,
                                                    modifier = Modifier.size(21.dp).align(Alignment.Center)
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = dl.title,
                                                    color = tokens.palette.ink,
                                                    fontFamily = tokens.displayFont,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = normalizedArtistDisplay(dl.artist),
                                                    color = tokens.palette.inkMuted,
                                                    fontSize = 12.5.sp,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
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
                                        HorizontalDivider(
                                            color = hairlineColor,
                                            thickness = 0.75.dp,
                                            modifier = Modifier.padding(start = 80.dp, end = 20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // PLAYLIST DETAIL SHEET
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
                                    .background(tokens.palette.surface2)
                                    .border(0.75.dp, hairlineColor, CircleShape)
                                    .padding(horizontal = 10.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = pl.service.displayName.uppercase(Locale.US),
                                    color = tokens.palette.inkMuted,
                                    fontFamily = tokens.monoFont,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = pl.title,
                                color = tokens.palette.ink,
                                fontFamily = tokens.displayFont,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (pl.subtitle.isNotBlank()) {
                                Text(
                                    text = pl.subtitle,
                                    color = tokens.palette.inkMuted,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(tokens.palette.accent)
                                        .hubSpringPress(enabled = openedPlaylistTracks.isNotEmpty(), pressedScale = 0.96f) {
                                            val first = openedPlaylistTracks.firstOrNull() ?: return@hubSpringPress
                                            val fullPl = openedPlaylistTracks
                                            openedPlaylist = null
                                            playTrackWithContextQueue(first, fullPl)
                                        }
                                ) {
                                    Icon(
                                        Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = tokens.palette.onAccent,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Text(
                                        text = "PLAY",
                                        color = tokens.palette.onAccent,
                                        fontFamily = tokens.monoFont,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(tokens.palette.surface)
                                        .border(0.85.dp, hairlineColor, RoundedCornerShape(12.dp))
                                        .hubSpringPress(enabled = openedPlaylistTracks.isNotEmpty(), pressedScale = 0.96f) {
                                            val shuf = openedPlaylistTracks.shuffled()
                                            val rand = shuf.firstOrNull() ?: return@hubSpringPress
                                            openedPlaylist = null
                                            playTrackWithContextQueue(rand, shuf)
                                        }
                                ) {
                                    Icon(
                                        Icons.Rounded.Shuffle,
                                        contentDescription = null,
                                        tint = tokens.palette.ink,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Text(
                                        text = "SHUFFLE",
                                        color = tokens.palette.ink,
                                        fontFamily = tokens.monoFont,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = hairlineColor, thickness = 0.75.dp)

                        if (loadingPlaylistTracks) {
                            Box(
                                modifier = Modifier.fillMaxWidth().height(180.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = tokens.palette.ink, strokeWidth = 2.dp)
                            }
                        } else {
                            LazyColumn(modifier = Modifier.fillMaxWidth().height(420.dp)) {
                                itemsIndexed(
                                    openedPlaylistTracks,
                                    key = { idx, tr -> "pt_${idx}_${tr.videoId}" }
                                ) { idx, tr ->
                                    HubTrackRow(
                                        item = tr,
                                        indexNumber = idx + 1,
                                        onPlay = {
                                            val fullPl = openedPlaylistTracks
                                            openedPlaylist = null
                                            playTrackWithContextQueue(tr, fullPl)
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
                    newReleases = normalizedNewReleases,
                    onOpenAlbum = { alb -> openAlbumPage(alb) },
                    onSelectGenre = { card -> playMoodOrStationQuery(card.title, card.query) },
                    onDismiss = { showExploreDrillDown = false }
                )
            }

            if (showRadioDrillDown) {
                BounzeRadioDrillDownDialog(
                    topArtists = normalizedYourArtists.map { it.name },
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
                            com.example.orng.social.BounzeSocialEngine.publishPublicPlaylist(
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
                        onPlayAudio(BounzeArtistChannelNormalizer.normalizeItem(item))
                    },
                    onShowToast = onShowToast,
                    onDismiss = {
                        showConnectServicesSheet = false
                        scope.launch { syncConnectedServices(true) }
                    }
                )
            }

            // TRACK OPTIONS SHEET
            selectedTrackSheet?.let { tr ->
                ModalBottomSheet(
                    onDismissRequest = { selectedTrackSheet = null },
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                    containerColor = tokens.palette.bg,
                    shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                    contentWindowInsets = { WindowInsets(0) }
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = tr.title,
                            color = tokens.palette.ink,
                            fontFamily = tokens.displayFont,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = normalizedArtistDisplay(tr.artist),
                            color = tokens.palette.inkMuted,
                            fontSize = 13.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        HorizontalDivider(color = hairlineColor, thickness = 0.75.dp)
                        EditorialSheetActionRow(Icons.Rounded.PlayArrow, "Play Audio") {
                            selectedTrackSheet = null
                            onPlayAudio(tr)
                        }
                        EditorialSheetActionRow(Icons.Rounded.OndemandVideo, "Watch Video") {
                            selectedTrackSheet = null
                            onWatchVideo(tr.copy(isVideo = true))
                        }
                        EditorialSheetActionRow(Icons.Rounded.BookmarkAdd, "Save to Library") {
                            selectedTrackSheet = null
                            onSaveToLibrary(tr)
                            onShowToast("Saved to library")
                        }
                        EditorialSheetActionRow(Icons.Rounded.Download, "Download Offline") {
                            selectedTrackSheet = null
                            onDownloadMedia(tr, false)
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
                        if (list.size > 1) playTrackWithContextQueue(track, list) else onPlayAudio(track)
                    },
                    onOpenAlbum = { alb ->
                        returnToArtist = art
                        activeArtistDetail = null
                        activeAlbumDetail = BounzeArtistChannelNormalizer.normalizeAlbumItem(alb)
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
                        if (list.size > 1) playTrackWithContextQueue(track, list) else onPlayAudio(track)
                    },
                    onPlayVideo = { vid -> onWatchVideo(vid.copy(isVideo = true)) },
                    onOpenArtist = { art -> openArtistPage(art) },
                    onLongPressTrack = { tr -> selectedTrackSheet = tr }
                )
            }
        }
    }
}

// =============================================================================
// EDITORIAL HUB SECTIONS (Clean Proportions, Hairline Dividers, Spring Press)
// =============================================================================

@Composable
private fun EditorialPickedForYouCarousel(
    cards: List<PersonalTopPickCard>,
    onCardTap: (PersonalTopPickCard) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val hairlineColor = tokens.palette.borderColor.copy(alpha = if (tokens.palette.isDark) 0.18f else 0.14f)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        HubSectionTitle(title = "Picked For You")
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(cards, key = { it.id }) { card ->
                val bgTint = when (card.kind) {
                    PersonalTopPickKind.CONTINUE_LISTENING -> Color(0xFF171A22)
                    PersonalTopPickKind.LATEST_RELEASE -> Color(0xFF1B2823)
                    PersonalTopPickKind.ARTIST_AND_SIMILAR -> Color(0xFF1E1D2A)
                    PersonalTopPickKind.REDISCOVER_GEM -> Color(0xFF281E1A)
                    PersonalTopPickKind.DISCOVERY_RADAR -> Color(0xFF16242C)
                    PersonalTopPickKind.TIME_OF_DAY_MOOD -> Color(0xFF231D29)
                    PersonalTopPickKind.PICKED_FOR_YOU -> Color(0xFF1A1D24)
                }
                val ctaLabel = when (card.kind) {
                    PersonalTopPickKind.CONTINUE_LISTENING -> "Resume"
                    PersonalTopPickKind.LATEST_RELEASE -> "View Release"
                    PersonalTopPickKind.ARTIST_AND_SIMILAR -> "Play Radio"
                    PersonalTopPickKind.REDISCOVER_GEM -> "Rediscover"
                    PersonalTopPickKind.DISCOVERY_RADAR -> "Explore Fresh"
                    PersonalTopPickKind.TIME_OF_DAY_MOOD -> "Tune In"
                    PersonalTopPickKind.PICKED_FOR_YOU -> "Play"
                }
                Box(
                    modifier = Modifier
                        .width(288.dp)
                        .height(344.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(bgTint)
                        .border(0.75.dp, hairlineColor, RoundedCornerShape(20.dp))
                        .hubSpringPress(pressedScale = 0.968f) { onCardTap(card) }
                ) {
                    val heroUrl = YouTubeCatalogService.upgradeArtworkUrl(card.artworkUrl, 900)
                    if (heroUrl.startsWith("http")) {
                        AsyncImage(
                            model = heroUrl,
                            contentDescription = card.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.00f to Color(0x18000000),
                                    0.45f to Color(0x380A0C10),
                                    0.76f to Color(0xD40C0E14),
                                    1.00f to Color(0xF50A0C11)
                                )
                            )
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        Text(
                            text = card.eyebrow,
                            color = tokens.palette.accent,
                            fontFamily = tokens.monoFont,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = card.title,
                            color = Color.White,
                            fontFamily = tokens.displayFont,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-0.4).sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (card.subtitle.isNotBlank()) {
                            Text(
                                text = card.subtitle,
                                color = Color.White.copy(alpha = 0.78f),
                                fontFamily = tokens.bodyFont,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(tokens.palette.accent)
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = tokens.palette.onAccent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = ctaLabel,
                                color = tokens.palette.onAccent,
                                fontFamily = tokens.displayFont,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clean 2-row compact square artwork grid for "Listen Again".
 */
@Composable
private fun EditorialListenAgainTwoRowGrid(
    title: String,
    tracks: List<YtMusicItem>,
    onPlayTrack: (YtMusicItem) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val hairlineColor = tokens.palette.borderColor.copy(alpha = if (tokens.palette.isDark) 0.16f else 0.12f)
    val columns = remember(tracks) { tracks.take(16).chunked(2) }
    if (columns.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        HubSectionTitle(title = title)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(
                columns,
                key = { idx, pair -> "la_col_${idx}_${pair.first().videoId}" }
            ) { _, pair ->
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.width(114.dp)
                ) {
                    pair.forEach { tr ->
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .hubSpringPress(pressedScale = 0.95f) { onPlayTrack(tr) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(tokens.palette.surface2)
                                    .border(0.75.dp, hairlineColor, RoundedCornerShape(10.dp))
                            ) {
                                val img = YouTubeCatalogService.upgradeArtworkUrl(tr.thumbnailUrl, 360)
                                if (img.startsWith("http")) {
                                    AsyncImage(
                                        model = img,
                                        contentDescription = tr.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.MusicNote,
                                        contentDescription = null,
                                        tint = tokens.palette.inkMuted,
                                        modifier = Modifier.size(28.dp).align(Alignment.Center)
                                    )
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = tr.title,
                                    color = tokens.palette.ink,
                                    fontFamily = tokens.displayFont,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = normalizedArtistDisplay(tr.artist),
                                    color = tokens.palette.inkMuted,
                                    fontFamily = tokens.bodyFont,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Horizontal 4-track-per-column swipeable editorial list with borderless rows & milled hairline dividers.
 */
@Composable
private fun EditorialFourRowTrackPager(
    title: String,
    subtitle: String = "",
    tracks: List<YtMusicItem>,
    onPlayTrack: (YtMusicItem, List<YtMusicItem>) -> Unit,
    onMoreTrack: (YtMusicItem) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val hairlineColor = tokens.palette.borderColor.copy(alpha = if (tokens.palette.isDark) 0.14f else 0.11f)
    if (tracks.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        HubSectionTitle(title = title, subtitle = subtitle.takeIf { it.isNotBlank() })
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            itemsIndexed(
                tracks.chunked(4),
                key = { idx, col -> "ed4_${title}_${idx}_${col.first().videoId}_${col.first().title}" }
            ) { _, col ->
                Column(modifier = Modifier.width(308.dp)) {
                    col.forEachIndexed { rowIdx, tr ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .hubSpringPress(pressedScale = 0.982f) { onPlayTrack(tr, tracks) }
                                .padding(vertical = 7.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(tokens.palette.surface2)
                                    .border(0.6.dp, hairlineColor, RoundedCornerShape(8.dp))
                            ) {
                                val img = YouTubeCatalogService.upgradeArtworkUrl(tr.thumbnailUrl, 300)
                                if (img.startsWith("http")) {
                                    AsyncImage(
                                        model = img,
                                        contentDescription = tr.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        Icons.Rounded.MusicNote,
                                        contentDescription = null,
                                        tint = tokens.palette.inkMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = tr.title,
                                    color = tokens.palette.ink,
                                    fontFamily = tokens.displayFont,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = cleanHubSubtitle(tr.artist, tr.album, tr.title)
                                        .ifBlank { normalizedArtistDisplay(tr.artist) },
                                    color = tokens.palette.inkMuted,
                                    fontFamily = tokens.bodyFont,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .clickable { onMoreTrack(tr) }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "More",
                                    tint = tokens.palette.inkMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (rowIdx < col.lastIndex) {
                            HorizontalDivider(
                                color = hairlineColor,
                                thickness = 0.75.dp,
                                modifier = Modifier.padding(start = 62.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Circular portrait shelf for "Your Artists" with normalized names (e.g. BANGTANTV -> BTS).
 */
@Composable
private fun EditorialYourArtistsShelf(
    title: String,
    artists: List<YtArtistItem>,
    onOpenArtist: (YtArtistItem) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val hairlineColor = tokens.palette.borderColor.copy(alpha = if (tokens.palette.isDark) 0.22f else 0.16f)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        HubSectionTitle(title = title)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            itemsIndexed(
                artists.take(14),
                key = { idx, art -> "yr_art_${idx}_${art.browseId}_${art.name}" }
            ) { _, art ->
                val cleanName = normalizedArtistDisplay(art.name)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .width(86.dp)
                        .hubSpringPress(pressedScale = 0.94f) { onOpenArtist(art) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(82.dp)
                            .clip(CircleShape)
                            .background(tokens.palette.surface2)
                            .border(0.9.dp, hairlineColor, CircleShape)
                    ) {
                        val img = YouTubeCatalogService.upgradeArtworkUrl(
                            art.thumbnailUrl,
                            400,
                            portraitFocus = true
                        )
                        if (img.startsWith("http")) {
                            AsyncImage(
                                model = img,
                                contentDescription = cleanName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = cleanName.take(2).uppercase(Locale.US),
                                    color = tokens.palette.inkMuted,
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Text(
                        text = cleanName,
                        color = tokens.palette.ink,
                        fontFamily = tokens.displayFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * 148dp square album shelf for "New Releases".
 */
@Composable
private fun EditorialNewReleasesShelf(
    title: String,
    albums: List<YtAlbumItem>,
    onOpenAlbum: (YtAlbumItem) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val hairlineColor = tokens.palette.borderColor.copy(alpha = if (tokens.palette.isDark) 0.18f else 0.13f)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        HubSectionTitle(title = title)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            itemsIndexed(
                albums.take(14),
                key = { idx, alb -> "nr_${idx}_${alb.browseId}_${alb.title}" }
            ) { _, alb ->
                val cleanArtist = normalizedArtistDisplay(alb.artist)
                Column(
                    modifier = Modifier
                        .width(148.dp)
                        .hubSpringPress(pressedScale = 0.96f) { onOpenAlbum(alb) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(148.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.palette.surface2)
                            .border(0.75.dp, hairlineColor, RoundedCornerShape(12.dp))
                    ) {
                        val art = YouTubeCatalogService.upgradeArtworkUrl(alb.thumbnailUrl, 600)
                        if (art.startsWith("http")) {
                            AsyncImage(
                                model = art,
                                contentDescription = alb.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = tokens.palette.inkMuted,
                                modifier = Modifier.size(34.dp).align(Alignment.Center)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = alb.title,
                        color = tokens.palette.ink,
                        fontFamily = tokens.displayFont,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    val meta = listOfNotNull(
                        cleanArtist.takeIf { it.isNotBlank() },
                        alb.year.takeIf { it.isNotBlank() }
                    ).joinToString(" \u2022 ")
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            color = tokens.palette.inkMuted,
                            fontFamily = tokens.bodyFont,
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Horizontal square track shelf for "Discovery Radar" (strictly unheard fresh tracks).
 */
@Composable
private fun EditorialDiscoveryRadarShelf(
    title: String,
    subtitle: String,
    tracks: List<YtMusicItem>,
    onPlayTrack: (YtMusicItem) -> Unit,
    onMoreTrack: (YtMusicItem) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val hairlineColor = tokens.palette.borderColor.copy(alpha = if (tokens.palette.isDark) 0.18f else 0.13f)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        HubSectionTitle(title = title, subtitle = subtitle)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            itemsIndexed(
                tracks.take(14),
                key = { idx, tr -> "dr_${idx}_${tr.videoId}_${tr.title}" }
            ) { _, tr ->
                Column(
                    modifier = Modifier
                        .width(140.dp)
                        .hubSpringPress(pressedScale = 0.96f) { onPlayTrack(tr) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(140.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.palette.surface2)
                            .border(0.75.dp, hairlineColor, RoundedCornerShape(12.dp))
                    ) {
                        val art = YouTubeCatalogService.upgradeArtworkUrl(tr.thumbnailUrl, 520)
                        if (art.startsWith("http")) {
                            AsyncImage(
                                model = art,
                                contentDescription = tr.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = tokens.palette.inkMuted,
                                modifier = Modifier.size(32.dp).align(Alignment.Center)
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.68f))
                        ) {
                            Icon(
                                Icons.Rounded.PlayArrow,
                                contentDescription = "Play",
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(7.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = tr.title,
                                color = tokens.palette.ink,
                                fontFamily = tokens.displayFont,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = normalizedArtistDisplay(tr.artist),
                                color = tokens.palette.inkMuted,
                                fontFamily = tokens.bodyFont,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .clickable { onMoreTrack(tr) }
                        ) {
                            Icon(
                                Icons.Rounded.MoreVert,
                                contentDescription = "More",
                                tint = tokens.palette.inkMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialNavRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .hubSpringPress(pressedScale = 0.985f, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tokens.palette.accent,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            color = tokens.palette.ink,
            fontFamily = tokens.displayFont,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = tokens.palette.inkMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun EditorialSheetActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tokens.palette.ink, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            color = tokens.palette.ink,
            fontFamily = tokens.displayFont,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HubSectionTitle(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val tokens = LocalOrngTokens.current
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .then(if (onAction != null) Modifier.clickable(onClick = onAction) else Modifier)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    color = tokens.palette.ink,
                    fontFamily = tokens.displayFont,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.4).sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                if (onAction != null) {
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = tokens.palette.inkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                Text(
                    text = actionLabel,
                    color = tokens.palette.accent,
                    fontFamily = tokens.bodyFont,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                color = tokens.palette.inkMuted,
                fontFamily = tokens.bodyFont,
                fontSize = 12.5.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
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
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(mix.startColor, mix.endColor),
                    start = Offset.Zero,
                    end = Offset(480f, 320f)
                )
            )
            .border(0.7.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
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
        Column(modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)) {
            Text(
                text = mix.title,
                color = Color.White,
                fontFamily = tokens.displayFont,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = mix.subtitle,
                color = Color.White.copy(alpha = 0.78f),
                fontFamily = tokens.monoFont,
                fontSize = 9.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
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
    val hairlineColor = tokens.palette.borderColor.copy(alpha = if (tokens.palette.isDark) 0.18f else 0.14f)
    Column(
        modifier = modifier
            .width(148.dp)
            .hubSpringPress(pressedScale = 0.96f, onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.palette.surface2)
                .border(0.75.dp, hairlineColor, RoundedCornerShape(12.dp))
        ) {
            if (playlist.artworkUrl.startsWith("http")) {
                AsyncImage(
                    model = playlist.artworkUrl,
                    contentDescription = playlist.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    Icons.Rounded.QueueMusic,
                    contentDescription = null,
                    tint = tokens.palette.inkMuted,
                    modifier = Modifier.size(36.dp).align(Alignment.Center)
                )
            }
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text = playlist.title,
            color = tokens.palette.ink,
            fontFamily = tokens.displayFont,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        val badge = playlist.service.displayName
        val countTxt = if (playlist.trackCount > 0) "$badge \u2022 ${playlist.trackCount} songs" else badge
        Text(
            text = countTxt,
            color = tokens.palette.inkMuted,
            fontSize = 11.5.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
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
    val hairlineColor = tokens.palette.borderColor.copy(alpha = if (tokens.palette.isDark) 0.14f else 0.11f)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .hubSpringPress(pressedScale = 0.985f, onClick = onPlay)
                .padding(horizontal = 20.dp, vertical = 9.dp)
        ) {
            if (indexNumber != null) {
                Text(
                    text = String.format(Locale.US, "%02d", indexNumber),
                    color = tokens.palette.inkMuted,
                    fontSize = 12.sp,
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(24.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(tokens.palette.surface2)
                    .border(0.6.dp, hairlineColor, RoundedCornerShape(8.dp))
            ) {
                if (item.thumbnailUrl.startsWith("http")) {
                    AsyncImage(
                        model = YouTubeCatalogService.upgradeArtworkUrl(item.thumbnailUrl, 320),
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = tokens.palette.inkMuted,
                        modifier = Modifier.size(21.dp).align(Alignment.Center)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.title,
                    color = tokens.palette.ink,
                    fontFamily = tokens.displayFont,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                val sub = cleanHubSubtitle(item.artist, item.album, item.title)
                val dur = formatHubDuration(item.durationSec)
                val meta = listOfNotNull(
                    sub.takeIf { it.isNotBlank() },
                    dur.takeIf { it.isNotBlank() }
                ).joinToString(" \u2022 ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        color = tokens.palette.inkMuted,
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(tokens.palette.surface2.copy(alpha = 0.85f))
                    .clickable(onClick = onVideo)
            ) {
                Icon(
                    Icons.Rounded.OndemandVideo,
                    contentDescription = "Video",
                    tint = tokens.palette.inkMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
            if (onDelete != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(28.dp).clip(CircleShape).clickable(onClick = onDelete)
                ) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Remove",
                        tint = tokens.palette.inkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(28.dp).clip(CircleShape).clickable(onClick = onMore)
            ) {
                Icon(
                    Icons.Rounded.MoreVert,
                    contentDescription = "More",
                    tint = tokens.palette.inkMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        HorizontalDivider(
            color = hairlineColor,
            thickness = 0.75.dp,
            modifier = Modifier.padding(start = if (indexNumber != null) 106.dp else 80.dp, end = 20.dp)
        )
    }
}
