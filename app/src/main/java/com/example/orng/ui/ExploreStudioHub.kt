package com.example.orng.ui
import androidx.compose.foundation.lazy.LazyRow
import com.example.orng.online.StreamingServiceSource

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.PlaybackUiState
import com.example.orng.audio.AudioTelemetry
import com.example.orng.audio.DetectedSongResult
import com.example.orng.auth.GoogleAccountSnapshot
import com.example.orng.auth.YouTubeCloudRepository
import com.example.orng.companion.CompanionUiSnapshot
import com.example.orng.data.ArcadeScoreEntity
import com.example.orng.data.CoinLedgerEntity
import com.example.orng.data.CompanionEntity
import com.example.orng.data.CustomThemeEntity
import com.example.orng.data.ListeningEventEntity
import com.example.orng.data.LyricsEntity
import com.example.orng.data.OrngSettingsState
import com.example.orng.data.TrackEntity
import com.example.orng.data.WidgetLayoutEntity
import com.example.orng.lyrics.LyricDisplayRule
import com.example.orng.lyrics.LyricsProvider
import com.example.orng.lyrics.LyricsTranslator
import com.example.orng.lyrics.OnlineLyricsRepository
import com.example.orng.online.AdFreeYouTubeVideoStage
import com.example.orng.online.BounzeOnlineService
import com.example.orng.online.DownloadTaskProgress
import com.example.orng.online.IcyNowPlayingInfo
import com.example.orng.online.IptvChannel
import com.example.orng.online.OfflineDownloadItem
import com.example.orng.online.OnlineRadioStation
import com.example.orng.online.RadioCountryOption
import com.example.orng.online.StreamHealthProbeResult
import com.example.orng.online.YtMusicItem
import com.example.orng.system.ImportedBounzePack
import com.example.orng.ui.studio.BounzeBroadcastSignalMeterCanvas
import com.example.orng.ui.studio.BounzeRedesignedLiveTvCinemaHeader
import com.example.orng.ui.studio.BounzeRedesignedRadioStationCard
import com.example.orng.ui.studio.BounzeRedesignedTvChannelCard
import com.example.orng.ui.studio.BounzeRedesignedWorldRadioTunerConsole
import com.example.orng.ui.studio.BounzeTvEpgCategoryRibbon
import com.example.ui.theme.BorderStyle
import com.example.ui.theme.DecorativeOverlay
import com.example.ui.theme.LocalOrngTokens
import com.example.ui.theme.OrngThemes
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.Normalizer
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

enum class ExploreDestination(val title: String) {
    SOCIAL_PROFILES("Friends & Music Chat"),
    BOUNZE_PARTY("Open Aux"),
    BOUNZE_IT("Ricochet"),
    YOUTUBE_MUSIC("Video & Stream"),
    LIVE_TV("Live TV"),
    RADIO("World Radio"),
    ANALYTICS("Listening Stats"),
    THEMES("Themes & Patterns"),
    WIDGETS("Home Widgets"),
    ARCADE("Music Arcade"),
    SETTINGS("Settings")
}

private data class StudioTile(
    val dest: ExploreDestination,
    val title: String,
    val subtitle: String,
    val badge: String,
    val icon: ImageVector,
    val testTag: String,
    val accent: Color
)

private data class CompleteBroadcastLyricsBundle(
    val songTitle: String = "",
    val songArtist: String = "",
    val lrcText: String = "",
    val translationLrc: String = "",
    val pronunciationLrc: String = ""
)

@OptIn(ExperimentalFoundationApi::class)
private fun Modifier.bounzeMarquee(): Modifier = this.basicMarquee(
    iterations = Int.MAX_VALUE,
    initialDelayMillis = 850,
    repeatDelayMillis = 1200,
    spacing = MarqueeSpacing(28.dp),
    velocity = 34.dp
)

private suspend fun buildCompleteBroadcastLyrics(
    songTitle: String,
    songArtist: String,
    lrcText: String,
    targetLangCode: String
): CompleteBroadcastLyricsBundle = coroutineScope {
    val cleanLrc = lrcText.trim()
    if (cleanLrc.isBlank()) {
        return@coroutineScope CompleteBroadcastLyricsBundle(
            songTitle = songTitle,
            songArtist = songArtist
        )
    }
    val rule = LyricsTranslator.classifyDisplayRule(cleanLrc, targetLangCode)
    val transDeferred = async {
        if (rule == LyricDisplayRule.ENGLISH_ONLY && targetLangCode.equals("en", ignoreCase = true)) {
            ""
        } else {
            LyricsTranslator.translateLrc(cleanLrc, targetLangCode)
        }
    }
    val pronDeferred = async {
        when (rule) {
            LyricDisplayRule.NON_LATIN_TRILINE -> LyricsTranslator.romanizeLrc(cleanLrc)
            else -> ""
        }
    }
    CompleteBroadcastLyricsBundle(
        songTitle = songTitle,
        songArtist = songArtist,
        lrcText = cleanLrc,
        translationLrc = transDeferred.await(),
        pronunciationLrc = pronDeferred.await()
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExploreStudioHub(
    settings: OrngSettingsState,
    paletteName: String,
    playback: PlaybackUiState,
    telemetry: AudioTelemetry,
    tracks: List<TrackEntity>,
    lyrics: List<LyricsEntity>,
    listeningEvents: List<ListeningEventEntity>,
    customThemes: List<CustomThemeEntity>,
    widgetLayouts: List<WidgetLayoutEntity>,
    companion: CompanionEntity,
    equippedAccessories: Set<String>,
    coinLedger: List<CoinLedgerEntity>,
    arcadeScores: List<ArcadeScoreEntity>,
    activeLyricLine: String,
    account: GoogleAccountSnapshot = GoogleAccountSnapshot(),
    onOpenAccount: () -> Unit = {},
    onSelectTheme: (String) -> Unit,
    onSaveCustomTheme: (String, Boolean, String, String, String, String, String, Float, BorderStyle, DecorativeOverlay) -> Unit,
    onUpdateSettings: ((OrngSettingsState) -> OrngSettingsState) -> Unit,
    onImportTtBluescreensFont: () -> Unit,
    onSaveWidgetLayout: (WidgetLayoutEntity) -> Unit,
    onSelectBuddy: (String) -> Unit,
    onSetPlacement: (String) -> Unit,
    onToggleChatter: () -> Unit,
    onPetCompanion: () -> Unit,
    onBuyOrEquipWardrobe: (String, Int, String) -> Unit,
    onTogglePlay: () -> Unit,
    onSeekStart: () -> Unit,
    onPlaySnippetTrack: (TrackEntity) -> Unit,
    onPauseAudio: () -> Unit,
    onRecordArcadeScore: (String, String?, Int, Float, String, Int) -> Unit,
    onOpenEqualizer: () -> Unit = {},
    onOpenQuickJump: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSettingsCategory: (String) -> Unit = { onOpenSettings() },
    onOpenQueue: () -> Unit = {},
    onOpenAudioInfo: () -> Unit = {},
    onReplayWalkthrough: () -> Unit = {},
    onPlayRadioStream: (title: String, streamUrl: String, genre: String) -> Unit = { _, _, _ -> },
    onPlayYouTubeAudio: (YtMusicItem) -> Unit = {},
    onWatchYouTubeVideo: (YtMusicItem) -> Unit = {},
    offlineDownloads: List<OfflineDownloadItem> = emptyList(),
    activeDownloadTasks: Map<String, DownloadTaskProgress> = emptyMap(),
    onDownloadYouTubeMedia: (YtMusicItem, Boolean) -> Unit = { _, _ -> },
    onPlayOfflineDownload: (OfflineDownloadItem) -> Unit = {},
    onDeleteOfflineDownload: (OfflineDownloadItem) -> Unit = {},
    onShowToast: (String) -> Unit,
    companionSnapshot: CompanionUiSnapshot = CompanionUiSnapshot(),
    dailyQuestClaimedToday: Boolean = false,
    onClaimDailyQuest: () -> Unit = {},
    isDarkTheme: Boolean = false,
    onToggleDarkMode: () -> Unit = {},
    onOpenCreativeStudio: (String) -> Unit = {},
    onImportedSharedTrack: (ImportedBounzePack) -> Unit = {},
    requestedDestination: ExploreDestination? = null,
    onConsumeRequestedDestination: () -> Unit = {}
) {
    val tokens = LocalOrngTokens.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val safeTop = rememberSafeEdgeTopPadding()
    val targetLangCode = settings.lyricsTranslationTargetLang.ifBlank { "en" }
    var activeDestination by remember { mutableStateOf<ExploreDestination?>(requestedDestination) }
    var showPulseArchiveDialog by remember { mutableStateOf(false) }
    var showSocialScrobbleDialog by remember { mutableStateOf(false) }
    var showCollectorAboutDialog by remember { mutableStateOf(false) }
    var showStreamingPlatformsDialog by remember { mutableStateOf(false) }
    var streamingDialogTab by remember { mutableStateOf(0) }
    var showWebDavNasDeck by remember { mutableStateOf(false) }
    var showMediaToolbox by remember { mutableStateOf(false) }
    var showMultiPlatformSync by remember { mutableStateOf(false) }
    var showMixItStudio by remember { mutableStateOf(false) }
    var showSmartMixItBuilder by remember { mutableStateOf(false) }
    var showBounzebackDeluxe by remember { mutableStateOf(false) }
    var showMashupWorkstation by remember { mutableStateOf(false) }
    var showArtVisualizerGallery by remember { mutableStateOf(false) }
    var showBroadcastDirectory by remember { mutableStateOf(false) }
    var showBinaryTagInspector by remember { mutableStateOf(false) }
    var showListenerProfile by remember { mutableStateOf(false) }
    var showOpenAuxRicochetHub by remember { mutableStateOf(false) }
    var showArrowGuides12 by remember { mutableStateOf(false) }

    LaunchedEffect(requestedDestination) {
        if (requestedDestination != null) {
            activeDestination = requestedDestination
            onConsumeRequestedDestination()
        }
    }

    BackHandler(enabled = activeDestination != null) {
        activeDestination = null
    }

    AnimatedContent(
        targetState = activeDestination,
        transitionSpec = {
            val forward = targetState != null
            val enter = slideInHorizontally(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) { if (forward) it / 3 else -it / 3 } + fadeIn(tween(180))
            val exit = slideOutHorizontally(tween(160)) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(140))
            enter togetherWith exit
        },
        label = "bounze_menu_transition"
    ) { currentDest ->
        if (currentDest != null) {
            Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (currentDest != ExploreDestination.YOUTUBE_MUSIC) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.palette.surface)
                ) {
                    Spacer(modifier = Modifier.fillMaxWidth().height(safeTop))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NeoBrutalOptionPill(
                            label = "MENU",
                            selected = true,
                            selectedColor = Color(0xFFCCFF00),
                            leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                            onClick = { activeDestination = null },
                            modifier = Modifier.testTag("explore_back_btn")
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (currentDest == ExploreDestination.YOUTUBE_MUSIC) {
                                NeoBrutalOptionPill(
                                    label = if (account.isSignedIn) "ACCOUNT" else "SIGN IN",
                                    selected = true,
                                    selectedColor = if (account.isSignedIn) Color(0xFFCCFF00) else Color(0xFF7CD4FF),
                                    leadingIcon = if (account.isSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.AccountCircle,
                                    onClick = onOpenAccount,
                                    modifier = Modifier.testTag("yt_topbar_signin_btn")
                                )
                            }
                            OrngPillBadge(
                                text = currentDest.title.uppercase(Locale.US),
                                bgColor = Color(0xFF111111),
                                contentColor = Color(0xFFCCFF00),
                                useMono = true,
                                modifier = Modifier.coachAnchor("coach_explore_sub_badge")
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.4.dp)
                            .background(tokens.palette.borderColor)
                    )
                }
                }

                when (currentDest) {
                    ExploreDestination.SOCIAL_PROFILES -> {
                        com.example.orng.ui.studio.BounzeSocialProfilesAndChatScreen(
                            tracks = tracks,
                            currentTrack = playback.currentTrack,
                            myDisplayName = account.displayName.ifBlank { "Bounzer" },
                            onPlaySharedTrack = { tid, title, artist ->
                                val local = tracks.firstOrNull { it.id == tid || (it.title.equals(title, true) && it.artist.equals(artist, true)) }
                                if (local != null) {
                                    onPlaySnippetTrack(local)
                                } else {
                                    onPlayYouTubeAudio(
                                        com.example.orng.online.YtMusicItem(
                                            videoId = tid.takeIf { it.length == 11 } ?: "",
                                            title = title,
                                            artist = artist,
                                            album = "",
                                            durationSec = 210L,
                                            thumbnailUrl = ""
                                        )
                                    )
                                }
                            },
                            onShowToast = onShowToast
                        )
                    }

                    ExploreDestination.BOUNZE_PARTY -> {
                        val curTrack = playback.currentTrack
                        val curLyrics = remember(curTrack?.id, lyrics) {
                            curTrack?.let { trk -> lyrics.firstOrNull { it.trackId == trk.id } }
                        }
                        BounzePartyScreen(
                            tracks = tracks,
                            currentTrack = curTrack,
                            currentPositionMs = playback.positionMs,
                            isPlaying = playback.isPlaying,
                            currentLrcText = curLyrics?.lrcText.orEmpty(),
                            currentLrcOffsetMs = curLyrics?.offsetMs ?: 0L,
                            defaultDisplayName = account.displayName.ifBlank { "Bounzer" },
                            onImportedSharedTrack = onImportedSharedTrack,
                            onShowToast = onShowToast
                        )
                    }

                    ExploreDestination.THEMES, ExploreDestination.WIDGETS -> ThemeAndWidgetStudioScreen(
                        settings = settings,
                        customThemes = customThemes,
                        widgetLayouts = widgetLayouts,
                        playback = playback,
                        activeLyricLine = activeLyricLine,
                        companionBuddyId = companion.selectedBuddy,
                        coins = 0,
                        onSelectTheme = onSelectTheme,
                        onSaveCustomTheme = onSaveCustomTheme,
                        onUpdateSettings = onUpdateSettings,
                        onImportTtBluescreensFont = onImportTtBluescreensFont,
                        onSaveWidgetLayout = onSaveWidgetLayout,
                        onShowToast = onShowToast,
                        initialSection = if (currentDest == ExploreDestination.WIDGETS) "WIDGETS" else "THEMES"
                    )

                    ExploreDestination.RADIO -> LiveWebRadioScreen(
                        currentStreamTitle = playback.currentTrack?.title.orEmpty(),
                        currentStreamUrl = playback.currentTrack?.uriString.orEmpty(),
                        isPlaying = playback.isPlaying,
                        telemetry = telemetry,
                        localTracks = tracks,
                        targetLangCode = targetLangCode,
                        onTogglePlay = onTogglePlay,
                        onPlayRadioStream = onPlayRadioStream,
                        onPlayDetectedYouTube = onPlayYouTubeAudio,
                        onShowToast = onShowToast
                    )

                    ExploreDestination.LIVE_TV -> AestheticLiveTvScreen(
                        localTracks = tracks,
                        targetLangCode = targetLangCode,
                        onPauseAudio = onPauseAudio,
                        onPlayDetectedYouTube = onPlayYouTubeAudio,
                        onShowToast = onShowToast
                    )

                    ExploreDestination.YOUTUBE_MUSIC -> {
                        val hubContext = LocalContext.current
                        val hubScope = rememberCoroutineScope()
                        val cloudRepo = remember(hubContext) { YouTubeCloudRepository(hubContext) }
                        val cloudSaved by remember(account.uid, account.isSignedIn) {
                            cloudRepo.observeSavedTracks(if (account.isSignedIn) account.uid else "")
                        }.collectAsState(initial = emptyList())

                        Box(modifier = Modifier.fillMaxSize()) {
                            YouTubeMusicHubScreen(
                                    googleAccount = account,
                                    cloudSaved = cloudSaved,
                                    offlineDownloads = offlineDownloads,
                                    activeDownloads = activeDownloadTasks,
                                    onSignInGoogle = onOpenAccount,
                                    onPlayAudio = onPlayYouTubeAudio,
                                    onWatchVideo = onWatchYouTubeVideo,
                                    onSaveToLibrary = { yt ->
                                        if (!account.isSignedIn) {
                                            onOpenAccount()
                                        } else {
                                            hubScope.launch {
                                                val res = cloudRepo.saveTrack(yt)
                                                if (res.isFailure) {
                                                    onShowToast("Could not save track to cloud")
                                                }
                                            }
                                        }
                                    },
                                    onRemoveCloudSaved = { videoId ->
                                        hubScope.launch {
                                            cloudRepo.removeTrack(videoId)
                                            onShowToast("Removed from saved vault")
                                        }
                                    },
                                    onDownloadMedia = onDownloadYouTubeMedia,
                                    onPlayOfflineDownload = onPlayOfflineDownload,
                                    onDeleteOfflineDownload = onDeleteOfflineDownload,
                                    onShowToast = onShowToast
                                )
                        }
                    }

                    ExploreDestination.BOUNZE_IT -> Unit

                    ExploreDestination.ANALYTICS -> ListeningAnalyticsDashboard(
                        tracks = tracks,
                        listeningEvents = listeningEvents
                    )

                    ExploreDestination.ARCADE -> CompanionAndArcadeScreen(
                        companion = companion,
                        coinLedger = coinLedger,
                        arcadeScores = arcadeScores,
                        tracks = tracks,
                        lyrics = lyrics,
                        currentTrack = playback.currentTrack,
                        positionMs = playback.positionMs,
                        isPlaying = playback.isPlaying,
                        telemetry = telemetry,
                        latencyMs = settings.rhythmLatencyMs,
                        reducedMotion = settings.reducedMotion,
                        onSelectBuddy = onSelectBuddy,
                        onSetPlacement = onSetPlacement,
                        onToggleChatter = onToggleChatter,
                        onPetCompanion = onPetCompanion,
                        onBuyOrEquipWardrobe = onBuyOrEquipWardrobe,
                        onLatencyChange = { ms -> onUpdateSettings { it.copy(rhythmLatencyMs = ms) } },
                        onTogglePlay = onTogglePlay,
                        onSeekStart = onSeekStart,
                        onPlaySnippetTrack = onPlaySnippetTrack,
                        onPauseAudio = onPauseAudio,
                        onRecordArcadeScore = onRecordArcadeScore,
                        companionSnapshot = companionSnapshot,
                        dailyQuestClaimedToday = dailyQuestClaimedToday,
                        onClaimDailyQuest = onClaimDailyQuest,
                        initialSection = "ARCADE"
                    )

                    ExploreDestination.SETTINGS -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        LazyColumn(
                            modifier = Modifier.widthIn(max = 1480.dp).fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = navBarBottom + 140.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                OrngCard(onClick = onOpenSettings, windowTitle = "SYSTEM") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                            Text("Settings, Backups & Auto-Scan", style = MaterialTheme.typography.titleMedium, color = tokens.palette.ink)
                                            Text("Export JSON/ZIP backups & customize audio engine", style = MaterialTheme.typography.labelSmall, color = tokens.palette.inkMuted)
                                        }
                                        Icon(Icons.Rounded.Settings, contentDescription = "Open Settings", tint = tokens.palette.accent)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            BounzeCoachMarkOverlay(
                screenId = "explore_sub_${currentDest.name.lowercase(Locale.US)}",
                steps = BounzeCoachMarkStore.exploreSubSteps(currentDest.name, currentDest.title)
            )
            }
        } else {
            val openBounzeDrop = LocalOpenBounzeDrop.current
            val broadcastTiles = listOf(
                StudioTile(ExploreDestination.RADIO, "World Radio", "Live FM & globe", "LIVE", Icons.Rounded.Radio, "tile_radio", Color(0xFFFF9F68)),
                StudioTile(ExploreDestination.LIVE_TV, "Live TV", "Global channels", "TV", Icons.Rounded.LiveTv, "tile_livetv", Color(0xFFFF6B9D))
            )
            val socialFeaturedTiles = listOf(
                StudioTile(ExploreDestination.SOCIAL_PROFILES, "Friends & Chat", "Profiles & messages", "SOCIAL", Icons.Rounded.Chat, "tile_social", Color(0xFF38BDF8)),
                StudioTile(ExploreDestination.BOUNZE_PARTY, "Open Aux", "Listen together", "LIVE", Icons.Rounded.Groups, "tile_party", Color(0xFFCCFF00)),
                StudioTile(ExploreDestination.BOUNZE_IT, "Ricochet", "Nearby track drop", "DROP", Icons.Rounded.SendToMobile, "tile_bounze_it", Color(0xFFFF9DE2))
            )
            val studioTiles = listOf(
                StudioTile(ExploreDestination.ANALYTICS, "Stats", "Top songs & recap", "STATS", Icons.Rounded.AutoGraph, "tile_analytics", Color(0xFFFF9DE2)),
                StudioTile(ExploreDestination.THEMES, "Themes", paletteName, "${OrngThemes.allBuiltIn.size} THEMES", Icons.Rounded.Palette, "tile_themes", Color(0xFFFFE566)),
                StudioTile(ExploreDestination.WIDGETS, "Widgets", "Home screen widgets", "WIDGETS", Icons.Rounded.Widgets, "tile_widgets", Color(0xFFC7B8FF)),
                StudioTile(ExploreDestination.ARCADE, "Arcade", "Music mini-games", "GAMES", Icons.Rounded.SportsEsports, "tile_arcade", Color(0xFFFFD84D)),
                StudioTile(ExploreDestination.SETTINGS, "Settings", "Audio, cloud & backups", "SETTINGS", Icons.Rounded.Tune, "tile_settings", Color(0xFF8CFF9B))
            )

            val exploreScreenWidthDp = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
            val tileCols = if (exploreScreenWidthDp >= 780) 3 else 2
            val exploreIsTablet = exploreScreenWidthDp >= 640
            val cardSurface = if (tokens.palette.isDark) Color(0xFF171A24) else tokens.palette.surface
            val subtleBorder = if (tokens.palette.isDark) Color.White.copy(alpha = 0.11f) else tokens.palette.borderColor.copy(alpha = 0.30f)

            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 1480.dp)
                        .fillMaxSize()
                        .brutalElasticOverscroll(),
                    contentPadding = PaddingValues(
                        start = if (exploreIsTablet) 24.dp else 20.dp,
                        end = if (exploreIsTablet) 24.dp else 20.dp,
                        top = statusBarTop + 14.dp,
                        bottom = navBarBottom + if (exploreIsTablet) 112.dp else 200.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // 1. Clean Editorial Explore Header + Live Smart Mascot
                    item {
                        val headerBtnSize = if (exploreIsTablet) 42.dp else 38.dp
                        Row(
                            modifier = Modifier.fillMaxWidth().coachAnchor("coach_explore_header"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            ) {
                                BounzeMascotCanvas(
                                    mood = if (playback.isPlaying) BounzyMood.RADIO_TUNER else BounzyMood.SEARCH_DETECTIVE,
                                    accentColor = tokens.palette.accent,
                                    secondaryColor = tokens.palette.accent2,
                                    beatPulse = if (playback.isPlaying) telemetry.bassEnergy.coerceIn(0.18f, 1f) else 0.16f,
                                    modifier = Modifier.size(46.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = "Explore",
                                        style = MaterialTheme.typography.headlineLarge.copy(
                                            fontFamily = tokens.displayFont,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 31.sp,
                                            letterSpacing = (-0.8).sp
                                        ),
                                        color = tokens.palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        softWrap = false,
                                    )
                                    Text(
                                        text = "${tracks.size} tracks · ${lyrics.size} lyrics",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 12.5.sp
                                        ),
                                        color = tokens.palette.inkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        softWrap = false,
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(headerBtnSize)
                                        .clip(CircleShape)
                                        .background(cardSurface)
                                        .border(1.dp, subtleBorder, CircleShape)
                                        .bouncyClick(onClick = onToggleDarkMode)
                                        .testTag("menu_dark_mode_btn")
                                ) {
                                    Icon(
                                        imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                        contentDescription = if (isDarkTheme) "Switch to Light Mode" else "Switch to Dark Mode",
                                        tint = tokens.palette.ink,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(headerBtnSize)
                                        .clip(CircleShape)
                                        .background(tokens.palette.accent)
                                        .bouncyClick(onClick = onOpenSettings)
                                        .coachAnchor("coach_explore_settings")
                                ) {
                                    Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = tokens.palette.onAccent, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    // 2. CLEAN EDITORIAL HERO + ACCOUNT / PLATFORMS
                    item(key = "explore_hero_hub_and_account") {
                        val syncedPlatformsCnt by com.example.orng.auth.BounzeMultiPlatformSyncEngine.accounts.collectAsState()
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(tokens.palette.accent)
                                    .bouncyClick { activeDestination = ExploreDestination.YOUTUBE_MUSIC }
                                    .padding(horizontal = 18.dp, vertical = 18.dp)
                                    .testTag("tile_ytmusic"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier.weight(1f).padding(end = 10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(tokens.palette.onAccent.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.OndemandVideo, contentDescription = null, tint = tokens.palette.onAccent, modifier = Modifier.size(24.dp))
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = "Music & Video Hub",
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontFamily = tokens.displayFont,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 19.sp
                                            ),
                                            color = tokens.palette.onAccent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            softWrap = false,
                                        )
                                        Text(
                                            text = "Artists, albums, charts & music videos",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.palette.onAccent.copy(alpha = 0.78f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            softWrap = false,
                                        )
                                    }
                                }
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = tokens.palette.onAccent, modifier = Modifier.size(20.dp))
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .coachAnchor("coach_explore_account")
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(cardSurface)
                                        .border(1.dp, subtleBorder, RoundedCornerShape(18.dp))
                                        .bouncyClick(onClick = onOpenAccount)
                                        .padding(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(tokens.palette.accent.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (account.isSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.AccountCircle,
                                            contentDescription = null,
                                            tint = tokens.palette.ink,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (account.isSignedIn) account.displayName else "Account",
                                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Bold),
                                            color = tokens.palette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            softWrap = false,
                                        )
                                        Text(
                                            text = if (account.isSignedIn) "Synced" else "Sign in",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.palette.inkMuted,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(cardSurface)
                                        .border(1.dp, subtleBorder, RoundedCornerShape(18.dp))
                                        .bouncyClick { showMultiPlatformSync = true }
                                        .padding(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(tokens.palette.accent2.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Sync, contentDescription = null, tint = tokens.palette.ink, modifier = Modifier.size(19.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Platforms",
                                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Bold),
                                            color = tokens.palette.ink,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${syncedPlatformsCnt.size} / 16 linked",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.palette.inkMuted,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. LISTEN, BROADCAST, NAS & SOCIAL (Clean Editorial Bento Grid)
                    item(key = "explore_listen_and_social_grid") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Broadcast & Social",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                ),
                                color = tokens.palette.ink
                            )
                            val row1 = listOf(
                                Triple("World Radio", "Global FM & live song ID", Icons.Rounded.Radio to tokens.palette.accent) to { activeDestination = ExploreDestination.RADIO },
                                Triple("Live TV", "Music & broadcast channels", Icons.Rounded.Tv to tokens.palette.accent2) to { activeDestination = ExploreDestination.LIVE_TV }
                            )
                            val row2 = listOf(
                                Triple("Open Aux", "Listen together live", Icons.Rounded.Podcasts to tokens.palette.accent) to { activeDestination = ExploreDestination.BOUNZE_PARTY },
                                Triple("Ricochet", "Drop tracks nearby", Icons.Rounded.WifiTethering to tokens.palette.accent2) to { activeDestination = ExploreDestination.BOUNZE_IT }
                            )
                            val row3 = listOf(
                                Triple("Cloud & Servers", "Drive, Jellyfin & WebDAV", Icons.Rounded.Cloud to tokens.palette.accent) to { showWebDavNasDeck = true },
                                Triple("Friends & Chat", "Profiles & track chat", Icons.Rounded.Chat to tokens.palette.accent2) to { activeDestination = ExploreDestination.SOCIAL_PROFILES }
                            )
                            listOf(row1, row2, row3).forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    pair.forEach { (meta, action) ->
                                        val (title, subtitle, iconPair) = meta
                                        val (icon, badgeAccent) = iconPair
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(cardSurface)
                                                .border(1.dp, subtleBorder, RoundedCornerShape(18.dp))
                                                .bouncyClick(onClick = action)
                                                .padding(14.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(RoundedCornerShape(11.dp))
                                                    .background(badgeAccent.copy(alpha = 0.16f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(icon, contentDescription = null, tint = tokens.palette.ink, modifier = Modifier.size(19.dp))
                                            }
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Bold), color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                                Text(subtitle, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 15.sp), color = tokens.palette.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. CREATIVE STUDIOS & RECAP
                    item(key = "explore_creative_studios_grid") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Creative Studios",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                ),
                                color = tokens.palette.ink
                            )
                            val row1 = listOf(
                                Triple("Bounzeback '26", "Recap & share posters", Icons.Rounded.AutoAwesome to tokens.palette.accent) to { showBounzebackDeluxe = true },
                                Triple("Mashup", "Dual-deck BPM & key mixer", Icons.Rounded.Equalizer to tokens.palette.accent2) to { showMashupWorkstation = true }
                            )
                            val row2 = listOf(
                                Triple("Mix-It", "Build a custom queue", Icons.Rounded.QueueMusic to tokens.palette.accent) to { showSmartMixItBuilder = true },
                                Triple("Share Cards", "Receipts, vinyl & lyrics", Icons.Rounded.PhotoCamera to tokens.palette.accent2) to { onOpenCreativeStudio("RECEIPT") }
                            )
                            listOf(row1, row2).forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    pair.forEach { (meta, action) ->
                                        val (title, subtitle, iconPair) = meta
                                        val (icon, badgeAccent) = iconPair
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(cardSurface)
                                                .border(1.dp, subtleBorder, RoundedCornerShape(18.dp))
                                                .bouncyClick(onClick = action)
                                                .padding(14.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(RoundedCornerShape(11.dp))
                                                    .background(badgeAccent.copy(alpha = 0.16f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(icon, contentDescription = null, tint = tokens.palette.ink, modifier = Modifier.size(19.dp))
                                            }
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Bold), color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                                Text(subtitle, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 15.sp), color = tokens.palette.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 5. Studio Tools & Customization Grid
                    item {
                        Text(
                            text = "Customize",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            ),
                            color = tokens.palette.ink
                        )
                    }

                    val rows = studioTiles.chunked(tileCols)
                    items(rows.size) { rowIdx ->
                        val pair = rows[rowIdx]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { tile ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(cardSurface)
                                        .border(1.dp, subtleBorder, RoundedCornerShape(18.dp))
                                        .bouncyClick {
                                            if (tile.dest == ExploreDestination.SETTINGS) onOpenSettings()
                                            else activeDestination = tile.dest
                                        }
                                        .padding(14.dp)
                                        .testTag(tile.testTag),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(tile.accent.copy(alpha = 0.20f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(tile.icon, contentDescription = null, tint = tokens.palette.ink, modifier = Modifier.size(19.dp))
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = tile.title,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = tokens.displayFont,
                                                fontWeight = FontWeight.Bold,
                                                lineHeight = 17.sp
                                            ),
                                            color = tokens.palette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            softWrap = false,
                                        )
                                        Text(
                                            text = tile.subtitle,
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 15.sp),
                                            color = tokens.palette.inkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                            if (pair.size < tileCols) {
                                repeat(tileCols - pair.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }

                    // 6. Clean Utility & Shortcuts Footer Strip (Pulse Archive, Social & Scrobble, Collector Vault, Audio Info, Queue, Replay Setup)
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .coachAnchor("coach_explore_quickpills")
                                .clip(RoundedCornerShape(18.dp))
                                .background(cardSurface)
                                .border(2.dp, subtleBorder, RoundedCornerShape(18.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "QUICK UTILITIES",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.sp,
                                    fontSize = 9.5.sp
                                ),
                                color = tokens.palette.inkMuted
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                NeoBrutalOptionPill(label = "WebDAV & Home NAS", selected = false, onClick = { showWebDavNasDeck = true })
                                NeoBrutalOptionPill(label = "Open Aux", selected = false, onClick = { activeDestination = ExploreDestination.BOUNZE_PARTY })
                                NeoBrutalOptionPill(label = "Ricochet", selected = false, onClick = { activeDestination = ExploreDestination.BOUNZE_IT })
                                NeoBrutalOptionPill(label = "Mix-It Smart Studio", selected = false, onClick = { showMixItStudio = true })
                                NeoBrutalOptionPill(label = "Listener Profile & Streak", selected = false, onClick = { showListenerProfile = true })
                                NeoBrutalOptionPill(label = "Platform Sync", selected = false, onClick = { showMultiPlatformSync = true })
                                NeoBrutalOptionPill(label = "Stats Archive", selected = false, onClick = { showPulseArchiveDialog = true })
                                NeoBrutalOptionPill(label = "Social & Scrobble", selected = false, onClick = { showSocialScrobbleDialog = true })
                                NeoBrutalOptionPill(label = "Vault & About", selected = false, onClick = { showCollectorAboutDialog = true })
                                NeoBrutalOptionPill(label = "Audio Signal Path", selected = false, onClick = onOpenAudioInfo)
                                NeoBrutalOptionPill(label = "Queue (${playback.queue.size})", selected = false, onClick = onOpenQueue)
                                NeoBrutalOptionPill(label = "Audio Engine", selected = false, onClick = { onOpenSettingsCategory("AUDIO") })
                                NeoBrutalOptionPill(label = "Lyrics Sources", selected = false, onClick = { onOpenSettingsCategory("LYRICS") })
                                NeoBrutalOptionPill(label = "Replay Setup", selected = false, onClick = onReplayWalkthrough)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPulseArchiveDialog) {
        BounzePulseArchiveDialog(
            tracks = tracks,
            events = listeningEvents,
            onPlayTrack = { t ->
                showPulseArchiveDialog = false
                onPlaySnippetTrack(t)
            },
            onDismiss = { showPulseArchiveDialog = false }
        )
    }

    if (showStreamingPlatformsDialog) {
        BounzeStreamingPlatformsDialog(
            initialTab = streamingDialogTab,
            isGoogleSignedIn = account.isSignedIn,
            onSignInGoogle = onOpenAccount,
            onPlayTrack = { item ->
                showStreamingPlatformsDialog = false
                onPlayYouTubeAudio(item)
            },
            onShowToast = onShowToast,
            onDismiss = { showStreamingPlatformsDialog = false }
        )
    }

    if (showSocialScrobbleDialog) {
        val topArtists = remember(tracks) {
            tracks.groupBy { it.artist }.entries.sortedByDescending { it.value.sumOf { t -> t.playCount } }
                .map { it.key }.filter { it.isNotBlank() }.take(10)
        }
        BounzeSocialAndScrobbleDialog(
            currentTrack = playback.currentTrack,
            myTopArtists = topArtists,
            onShowToast = onShowToast,
            onDismiss = { showSocialScrobbleDialog = false }
        )
    }

    if (showCollectorAboutDialog) {
        BounzeCollectorAndAboutDialog(
            tracks = tracks,
            activeThemeId = settings.activeThemeId,
            activeSkinId = settings.activeSkinId,
            onShowToast = onShowToast,
            onDismiss = { showCollectorAboutDialog = false }
        )
    }

    if (showWebDavNasDeck) {
        com.example.orng.ui.studio.BounzeProSettingsControlDeckDialog(
            initialTab = 1,
            onPlayCloudTrack = { title, artist, album, streamUrl, _ ->
                val label = if (artist.isNotBlank()) "$artist - $title" else title
                onPlayRadioStream(label, streamUrl, album.ifBlank { "Cloud Library" })
            },
            onShowToast = onShowToast,
            onDismiss = { showWebDavNasDeck = false }
        )
    }

    if (showMediaToolbox) {
        com.example.orng.ui.studio.BounzeTpowUtilitySuiteDialog(
            onDismiss = { showMediaToolbox = false },
            onShowToast = onShowToast
        )
    }

    if (showMultiPlatformSync) {
        com.example.orng.ui.studio.BounzeMultiPlatformSyncDialog(
            onDismiss = { showMultiPlatformSync = false },
            onShowToast = onShowToast
        )
    }

    if (showMixItStudio) {
        com.example.orng.ui.studio.BounzeMixItStudioDialog(
            tracks = tracks,
            onPlayMix = { mix ->
                mix.firstOrNull()?.let { onPlaySnippetTrack(it) }
            },
            onDismiss = { showMixItStudio = false },
            onShowToast = onShowToast
        )
    }

    if (showSmartMixItBuilder) {
        com.example.orng.ui.studio.BounzeMixItSmartBuilderDialog(
            library = tracks,
            onPlayMix = { mix ->
                mix.firstOrNull()?.let { onPlaySnippetTrack(it) }
                onShowToast("Playing Mix-It queue (${mix.size} tracks)")
            },
            onDismiss = { showSmartMixItBuilder = false }
        )
    }

    if (showBounzebackDeluxe) {
        com.example.orng.ui.studio.BounzeBounzeback26DeluxeDialog(
            listenerName = account.displayName.ifBlank { "BOUNZE! Listener" },
            tracks = tracks,
            events = listeningEvents,
            onShowToast = onShowToast,
            onDismiss = { showBounzebackDeluxe = false }
        )
    }

    if (showMashupWorkstation) {
        com.example.orng.ui.studio.BounzeInteractiveMashupWorkstationDialog(
            libraryTracks = tracks,
            onShowToast = onShowToast,
            onDismiss = { showMashupWorkstation = false }
        )
    }

    if (showArtVisualizerGallery) {
        com.example.orng.ui.studio.BounzeMasterArtAndVisualizerGalleryDialog(
            isPlaying = playback.isPlaying,
            onSelectBoard = { boardId ->
                onShowToast("Selected live visual board: $boardId")
            },
            onDismiss = { showArtVisualizerGallery = false }
        )
    }

    if (showBroadcastDirectory) {
        com.example.orng.ui.studio.BounzeBroadcastSuperDirectoryDialog(
            onPlayLiveStream = onPlayRadioStream,
            onShowToast = onShowToast,
            onDismiss = { showBroadcastDirectory = false }
        )
    }

    if (showBinaryTagInspector) {
        playback.currentTrack?.let { activeTr ->
            com.example.orng.ui.studio.BounzeBinaryTagInspectorDialog(
                track = activeTr,
                onDismiss = { showBinaryTagInspector = false }
            )
        }
    }

    if (showListenerProfile) {
        com.example.orng.ui.studio.BounzeListenerProfileDialog(
            displayName = account.displayName.ifBlank { "BOUNZE! Listener" },
            tracks = tracks,
            events = listeningEvents,
            onDismiss = { showListenerProfile = false }
        )
    }

    if (showOpenAuxRicochetHub) {
        com.example.orng.ui.studio.BounzeOpenAuxAndRicochetHubDialog(
            currentTrack = playback.currentTrack,
            onShowToast = onShowToast,
            onDismiss = { showOpenAuxRicochetHub = false }
        )
    }

    if (showArrowGuides12) {
        com.example.orng.ui.studio.BounzeInteractiveArrowGuidesDialog(
            onDismiss = { showArrowGuides12 = false }
        )
    }
}

/**
 * Country & Territory Picker with Vertical Side A-Z Letter Slider (zero horizontal scroll).
 */
@Composable
private fun WorldwideCountryPickerModal(
    selectedCountry: RadioCountryOption,
    onSelect: (RadioCountryOption) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var filter by remember { mutableStateOf("") }
    var showGlobeView by remember { mutableStateOf(false) }
    var scrubbedLetter by remember { mutableStateOf<Char?>(null) }
    var railHeightPx by remember { mutableIntStateOf(1) }

    val allCountries = remember { BounzeOnlineService.allCountriesAndDependencies }
    val railLetters = remember { listOf('#') + ('A'..'Z').toList() }

    fun normalizedFirstChar(name: String): Char {
        val norm = Normalizer.normalize(name, Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .trim()
        return norm.firstOrNull()?.uppercaseChar() ?: '#'
    }

    val filtered = remember(filter, allCountries) {
        val q = filter.trim().lowercase(Locale.US)
        if (q.isEmpty()) {
            allCountries
        } else {
            allCountries.filter { opt ->
                opt.name.lowercase(Locale.US).contains(q) ||
                    opt.code.lowercase(Locale.US).contains(q)
            }
        }
    }

    val letterToIndex = remember(filtered) {
        val map = mutableMapOf<Char, Int>()
        filtered.forEachIndexed { idx, opt ->
            val key = if (opt.code == "ALL") '#' else normalizedFirstChar(opt.name)
            if (!map.containsKey(key)) map[key] = idx
        }
        map
    }

    fun jumpToRailY(yPx: Float) {
        val frac = (yPx / railHeightPx.coerceAtLeast(1)).coerceIn(0f, 0.9999f)
        val idxInRail = (frac * railLetters.size).toInt().coerceIn(0, railLetters.lastIndex)
        val letter = railLetters[idxInRail]
        scrubbedLetter = letter
        val targetIdx = if (letter == '#') {
            0
        } else {
            letterToIndex[letter] ?: run {
                var fallback: Int? = null
                for (nextCh in letter..'Z') {
                    val found = letterToIndex[nextCh]
                    if (found != null) {
                        fallback = found
                        break
                    }
                }
                fallback ?: filtered.lastIndex.coerceAtLeast(0)
            }
        }
        if (filtered.isNotEmpty()) {
            scope.launch {
                listState.scrollToItem(targetIdx.coerceIn(0, filtered.lastIndex))
            }
        }
    }

    BounzeFullBleedDialog(onDismissRequest = onDismiss, compactCardMaxWidth = 640.dp) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize().imePadding()) {
                BrutalModalTopHeader(
                    title = "SELECT COUNTRY",
                    subtitle = "${(allCountries.size - 1).coerceAtLeast(0)} REGIONS | A-Z SLIDER",
                    headerBg = Color(0xFFCCFF00),
                    onClose = onDismiss
                )

                // Clean Exclusive Mode Switcher: COUNTRY LIST vs 3D GLOBE (never cramped together!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeoBrutalOptionPill(
                        label = "COUNTRY LIST",
                        selected = !showGlobeView,
                        selectedColor = Color(0xFFCCFF00),
                        leadingIcon = Icons.Rounded.Public,
                        onClick = { showGlobeView = false },
                        modifier = Modifier.weight(1f)
                    )
                    NeoBrutalOptionPill(
                        label = "3D WORLD GLOBE",
                        selected = showGlobeView,
                        selectedColor = Color(0xFF7CD4FF),
                        leadingIcon = Icons.Rounded.Public,
                        onClick = { showGlobeView = true },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (showGlobeView) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(top = 4.dp, bottom = navBottomInset + 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BounzeInteractive3DGlobeCard(
                            selectedCountryCode = selectedCountry.code,
                            onSelectCountry = { pin ->
                                onSelect(RadioCountryOption(pin.countryCode, pin.countryName))
                                onDismiss()
                            }
                        )
                    }
                } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.palette.surface)
                        .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = tokens.palette.ink, modifier = Modifier.size(18.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (filter.isEmpty()) {
                            Text("Search country or code...", style = MaterialTheme.typography.bodySmall, color = tokens.palette.inkMuted)
                        }
                        BasicTextField(
                            value = filter,
                            onValueChange = { filter = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = tokens.palette.ink, fontWeight = FontWeight.Black),
                            cursorBrush = SolidColor(tokens.palette.accent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (filter.isNotEmpty()) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = tokens.palette.ink, modifier = Modifier.size(16.dp).clickable { filter = "" })
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.weight(1f).fillMaxHeight().brutalElasticOverscroll(),
                            contentPadding = PaddingValues(start = 14.dp, end = 6.dp, top = 2.dp, bottom = navBottomInset + 24.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items((filtered).distinctBy { it.code }, key = { it.code }) { option ->
                                val active = option.code == selectedCountry.code
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) Color(0xFFCCFF00) else tokens.palette.surface)
                                        .border(if (active) 2.4.dp else 1.8.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                                        .bouncyClick {
                                            onSelect(option)
                                            onDismiss()
                                        }
                                        .padding(horizontal = 12.dp, vertical = 11.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                                    ) {
                                        BounzeNeoBrutalFlagBadge(
                                            countryCode = option.code,
                                            width = 30.dp,
                                            height = 20.dp
                                        )
                                        Text(
                                            text = option.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                            color = if (active) Color(0xFF111111) else tokens.palette.ink,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    OrngPillBadge(
                                        text = option.code,
                                        bgColor = if (active) Color(0xFF111111) else tokens.palette.surface2,
                                        contentColor = if (active) Color(0xFFCCFF00) else tokens.palette.ink,
                                        useMono = true
                                    )
                                }
                            }
                        }

                        if (filter.isBlank()) {
                            Column(
                                modifier = Modifier
                                    .width(28.dp)
                                    .fillMaxHeight()
                                    .padding(top = 4.dp, bottom = navBottomInset + 16.dp, end = 6.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(tokens.palette.surface.copy(alpha = 0.92f))
                                    .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                                    .onSizeChanged { size -> railHeightPx = size.height.coerceAtLeast(1) }
                                    .pointerInput(filtered) {
                                        detectTapGestures { pos ->
                                            jumpToRailY(pos.y)
                                            scope.launch {
                                                delay(450L)
                                                scrubbedLetter = null
                                            }
                                        }
                                    }
                                    .pointerInput(filtered) {
                                        detectVerticalDragGestures(
                                            onDragStart = { pos -> jumpToRailY(pos.y) },
                                            onVerticalDrag = { change, _ ->
                                                change.consume()
                                                jumpToRailY(change.position.y)
                                            },
                                            onDragEnd = { scrubbedLetter = null },
                                            onDragCancel = { scrubbedLetter = null }
                                        )
                                    }
                                    .padding(vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceEvenly
                            ) {
                                railLetters.forEach { ch ->
                                    val isCurrent = scrubbedLetter == ch
                                    Text(
                                        text = ch.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black,
                                            fontSize = if (isCurrent) 11.sp else 9.sp,
                                            lineHeight = 10.sp
                                        ),
                                        color = if (isCurrent) Color(0xFF111111) else tokens.palette.inkMuted,
                                        modifier = if (isCurrent) {
                                            Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Color(0xFFCCFF00))
                                                .padding(horizontal = 3.dp)
                                        } else Modifier
                                    )
                                }
                            }
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = scrubbedLetter != null,
                        enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(tween(90)),
                        exit = scaleOut(tween(120)) + fadeOut(tween(120)),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 44.dp)
                    ) {
                        Box(modifier = Modifier.padding(end = 4.dp, bottom = 4.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .offset(x = 4.dp, y = 4.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFF111111))
                            )
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFFCCFF00))
                                    .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = scrubbedLetter?.toString().orEmpty(),
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = tokens.displayFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = Color(0xFF111111)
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

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun LiveWebRadioScreen(
    currentStreamTitle: String,
    currentStreamUrl: String,
    isPlaying: Boolean,
    telemetry: AudioTelemetry,
    localTracks: List<TrackEntity>,
    targetLangCode: String = "en",
    onTogglePlay: () -> Unit,
    onPlayRadioStream: (title: String, streamUrl: String, genre: String) -> Unit,
    onPlayDetectedYouTube: (YtMusicItem) -> Unit,
    onShowToast: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val scope = rememberCoroutineScope()
    val genrePacks = remember { BounzeOnlineService.radioGenrePacks }

    var selectedCountry by remember { mutableStateOf(RadioCountryOption("ALL", "Worldwide")) }
    var showCountryPicker by remember { mutableStateOf(false) }
    var showRadioFilters by remember { mutableStateOf(false) }
    var selectedGenre by remember { mutableStateOf("all") }
    var minBitrateFilter by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var customStreamUrl by remember { mutableStateOf("") }
    var stations by remember { mutableStateOf<List<OnlineRadioStation>>(emptyList()) }
    var recentStations by remember { mutableStateOf<List<OnlineRadioStation>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var apiOffset by remember { mutableIntStateOf(0) }
    var visibleCount by remember { mutableIntStateOf(160) }

    var favoriteStationIds by remember { mutableStateOf(setOf<String>()) }
    var showFavoritesOnly by remember { mutableStateOf(false) }

    var liveIcyInfo by remember(currentStreamUrl) { mutableStateOf<IcyNowPlayingInfo?>(null) }
    var streamHealth by remember(currentStreamUrl) { mutableStateOf<StreamHealthProbeResult?>(null) }
    var isProbingStream by remember(currentStreamUrl) { mutableStateOf(false) }
    var radioLyricsBundle by remember(currentStreamUrl) { mutableStateOf(CompleteBroadcastLyricsBundle()) }
    var showRadioLyricsPanel by remember { mutableStateOf(false) }
    var isFetchingRadioLyrics by remember { mutableStateOf(false) }
    var lyricsRefreshNonce by remember(currentStreamUrl) { mutableIntStateOf(0) }
    var manualLyricsQuery by remember { mutableStateOf("") }
    var showSongDetectorModal by remember { mutableStateOf(false) }

    fun tuneStation(station: OnlineRadioStation) {
        recentStations = (listOf(station) + recentStations.filterNot { it.streamUrl == station.streamUrl }).take(6)
        onPlayRadioStream(station.name, station.streamUrl, station.genre.ifBlank { selectedGenre })
    }

    var remoteExhausted by remember { mutableStateOf(false) }

    val dvrState by com.example.orng.online.BounzeBroadcastDirectoryEngine.dvrState.collectAsState()
    val radioCtx = androidx.compose.ui.platform.LocalContext.current

    fun loadStations(tag: String, query: String = "", countryCode: String = selectedCountry.code) {
        scope.launch {
            isLoading = true
            apiOffset = 0
            visibleCount = 60
            remoteExhausted = false
            val primary = BounzeOnlineService.fetchLiveRadioStations(
                tag = tag,
                query = query,
                countryCode = countryCode,
                limit = 500,
                offset = 0
            )
            val extra = if (query.isBlank() && countryCode != "ALL") {
                com.example.orng.online.BounzeBroadcastDirectoryEngine.fetchLiveRadioForCountry(countryCode, limit = 60)
                    .map { s ->
                        OnlineRadioStation(
                            id = s.id,
                            name = s.name,
                            streamUrl = s.streamUrl,
                            genre = s.tags.ifBlank { s.sourceProvider },
                            country = s.countryName.ifBlank { s.countryCode },
                            bitrateKbps = s.bitrateKbps,
                            faviconUrl = s.faviconUrl.takeIf { it.isNotBlank() }
                        )
                    }
            } else emptyList()
            stations = (primary + extra).distinctBy { it.streamUrl.trim() }
            isLoading = false
        }
    }

    fun loadTopVotedStations() {
        scope.launch {
            isLoading = true
            apiOffset = 0
            visibleCount = 80
            remoteExhausted = false
            stations = BounzeOnlineService.fetchTopVotedRadioStations(limit = 500)
            isLoading = false
        }
    }

    fun loadMoreRemoteStations() {
        if (isLoadingMore) return
        scope.launch {
            isLoadingMore = true
            val existingUrls = stations.map { it.streamUrl }.toHashSet()
            val pageStep = 500
            val nextOffset = apiOffset + pageStep
            val sortOrders = listOf("clickcount", "votes", "clicktrend", "bitrate", "name")
            val pageIdx = (nextOffset / pageStep).coerceAtLeast(1)
            val chosenOrder = sortOrders[pageIdx % sortOrders.size]

            var fetched = BounzeOnlineService.fetchLiveRadioStations(
                tag = selectedGenre,
                query = searchQuery,
                countryCode = selectedCountry.code,
                limit = pageStep,
                offset = nextOffset,
                order = chosenOrder
            ).filter { it.streamUrl !in existingUrls }

            // Memory-safe multi-wave expansion (rotating Radio-Browser orders + streaming Icecast + genre waves)
            if (fetched.size < 80) {
                val extraWaves = buildList {
                    addAll(fetched)
                    addAll(
                        BounzeOnlineService.fetchLiveRadioStations(
                            tag = "all",
                            query = "",
                            countryCode = if (selectedCountry.code != "ALL") selectedCountry.code else "ALL",
                            limit = 500,
                            offset = nextOffset,
                            order = sortOrders[(pageIdx + 1) % sortOrders.size]
                        )
                    )
                    if (selectedCountry.code == "ALL") {
                        addAll(
                            BounzeOnlineService.fetchIcecastDirectory(800)
                                .drop(((pageIdx - 1) * 200).coerceAtMost(600))
                                .take(250)
                        )
                        val globalWaveTags = listOf("pop", "rock", "jazz", "electronic", "hiphop", "classical", "news", "chill", "hits", "dance", "lofi", "indie", "ambient", "rnb", "metal", "latin", "kpop", "country", "soul", "house")
                        val waveTag = globalWaveTags[pageIdx % globalWaveTags.size]
                        addAll(
                            BounzeOnlineService.fetchLiveRadioStations(
                                tag = waveTag,
                                query = "",
                                countryCode = "ALL",
                                limit = 400,
                                offset = 0,
                                order = "votes"
                            )
                        )
                    }
                }.distinctBy { it.streamUrl }.filter { it.streamUrl !in existingUrls }
                fetched = extraWaves.take(500)
            }

            if (fetched.isNotEmpty()) {
                apiOffset = nextOffset
                stations = (stations + fetched).distinctBy { it.streamUrl }
                visibleCount += 120
                onShowToast("Loaded more live radio stations!")
            } else {
                remoteExhausted = true
                onShowToast("All available live stations loaded!")
            }
            isLoadingMore = false
        }
    }

    fun publishRadioLyricsToPlayer(bundle: CompleteBroadcastLyricsBundle) {
        if (bundle.lrcText.isNotBlank() && currentStreamUrl.startsWith("http")) {
            com.example.orng.lyrics.LiveRadioLyricsBus.publish(
                streamUrl = currentStreamUrl,
                songTitle = bundle.songTitle,
                songArtist = bundle.songArtist,
                lrcText = bundle.lrcText,
                translationText = bundle.translationLrc,
                pronunciationText = bundle.pronunciationLrc
            )
        }
    }

    fun searchManualSongLyrics(rawQuery: String) {
        val clean = rawQuery.trim()
        if (clean.isBlank()) return
        scope.launch {
            isFetchingRadioLyrics = true
            showRadioLyricsPanel = true
            val parts = clean.split(" - ", " | ", limit = 2)
            val (qArtist, qTitle) = if (parts.size == 2) parts[0].trim() to parts[1].trim() else "" to clean
            val fetched = OnlineLyricsRepository.fetchLyrics(
                title = qTitle,
                artist = qArtist,
                album = "",
                durationMs = 0L,
                preferredProvider = LyricsProvider.AUTO
            )
            if (fetched != null && fetched.lrcText.isNotBlank()) {
                val built = buildCompleteBroadcastLyrics(
                    songTitle = qTitle,
                    songArtist = qArtist.ifBlank { currentStreamTitle.ifBlank { "Live Radio" } },
                    lrcText = fetched.lrcText,
                    targetLangCode = targetLangCode
                )
                radioLyricsBundle = built
                publishRadioLyricsToPlayer(built)
            } else {
                onShowToast("No lyrics matched \"$clean\". Try Artist - Title")
            }
            isFetchingRadioLyrics = false
        }
    }

    LaunchedEffect(selectedGenre, selectedCountry.code) {
        loadStations(selectedGenre, searchQuery, selectedCountry.code)
    }

    LaunchedEffect(currentStreamUrl, isPlaying, targetLangCode, lyricsRefreshNonce) {
        val isHttpStream = currentStreamUrl.startsWith("http://") || currentStreamUrl.startsWith("https://")
        if (!isHttpStream) {
            liveIcyInfo = null
            streamHealth = null
            isProbingStream = false
            radioLyricsBundle = CompleteBroadcastLyricsBundle()
            return@LaunchedEffect
        }
        isProbingStream = true
        streamHealth = BounzeOnlineService.probeStreamHealth(currentStreamUrl)
        isProbingStream = false
        var lastFetchedSongKey = ""
        while (isActive) {
            val icy = BounzeOnlineService.fetchIcyNowPlaying(currentStreamUrl)
            if (icy != null) {
                liveIcyInfo = icy
                val exactSong = OnlineLyricsRepository.extractExactRadioSong(
                    icyRawTitle = icy.rawStreamTitle,
                    icyArtist = icy.artist,
                    stationName = currentStreamTitle.ifBlank { icy.stationName }
                )
                if (exactSong != null) {
                    val key = "${exactSong.artist.lowercase(Locale.US)}|${exactSong.title.lowercase(Locale.US)}|$targetLangCode"
                    if (key != lastFetchedSongKey) {
                        lastFetchedSongKey = key
                        isFetchingRadioLyrics = true
                        val fetched = OnlineLyricsRepository.fetchLyricsForRadioStream(
                            icyRawTitle = icy.rawStreamTitle,
                            icyArtist = icy.artist,
                            stationName = currentStreamTitle.ifBlank { icy.stationName }
                        )
                        if (fetched != null && fetched.lrcText.isNotBlank()) {
                            val built = buildCompleteBroadcastLyrics(
                                songTitle = exactSong.title,
                                songArtist = exactSong.artist,
                                lrcText = fetched.lrcText,
                                targetLangCode = targetLangCode
                            )
                            radioLyricsBundle = built
                            publishRadioLyricsToPlayer(built)
                        } else if (radioLyricsBundle.songTitle != exactSong.title) {
                            radioLyricsBundle = CompleteBroadcastLyricsBundle(
                                songTitle = exactSong.title,
                                songArtist = exactSong.artist
                            )
                        }
                        isFetchingRadioLyrics = false
                    }
                }
            }
            delay(14_000L)
        }
    }

    val filteredStations = remember(stations, searchQuery, showFavoritesOnly, favoriteStationIds, minBitrateFilter) {
        val q = searchQuery.trim().lowercase(Locale.US)
        stations.filter { st ->
            val favOk = !showFavoritesOnly || favoriteStationIds.contains(st.id)
            val brOk = minBitrateFilter <= 0 || st.bitrateKbps >= minBitrateFilter
            val qOk = q.isEmpty() ||
                st.name.lowercase(Locale.US).contains(q) ||
                st.genre.lowercase(Locale.US).contains(q) ||
                st.country.lowercase(Locale.US).contains(q)
            favOk && brOk && qOk
        }
    }
    val displayedStations = remember(filteredStations, visibleCount) {
        filteredStations.take(visibleCount)
    }

    fun switchStationByDelta(delta: Int) {
        if (filteredStations.isEmpty()) return
        val curIdx = filteredStations.indexOfFirst { it.streamUrl == currentStreamUrl || it.name == currentStreamTitle }
        val nextIdx = if (curIdx < 0) 0 else (curIdx + delta + filteredStations.size) % filteredStations.size
        tuneStation(filteredStations[nextIdx])
    }

    val hasCompleteLyrics = radioLyricsBundle.lrcText.isNotBlank()
    val activeGenreLabel = genrePacks.firstOrNull { it.tag == selectedGenre }?.label?.uppercase(Locale.US) ?: "ALL"
    val radioIsTablet = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 640
    val isDark = tokens.palette.isDark
    val chassisBg = if (isDark) Color(0xFF14161D) else Color(0xFFF4F1EA)
    val chassisSubtle = if (isDark) Color(0xFF1C1F29) else Color(0xFFE9E4D8)
    val chassisWell = if (isDark) Color(0xFF0D0F15) else Color(0xFFFFFDF8)
    val chassisBorder = if (isDark) Color(0xFF2B3142) else Color(0xFF181A20)
    val chassisInk = if (isDark) Color(0xFFF3F5FA) else Color(0xFF141519)
    val chassisMuted = if (isDark) Color(0xFF939DB2) else Color(0xFF565B68)
    val studioAccent = tokens.palette.accent
    val studioOnAccent = tokens.palette.onAccent

    val isStreamActive = currentStreamUrl.startsWith("http://") || currentStreamUrl.startsWith("https://")
    val activeStationObj = remember(stations, currentStreamUrl, currentStreamTitle) {
        stations.firstOrNull {
            it.streamUrl == currentStreamUrl || (currentStreamTitle.isNotBlank() && it.name == currentStreamTitle)
        }
    }
    val resolvedStationName = if (isStreamActive && currentStreamTitle.isNotBlank()) {
        currentStreamTitle
    } else {
        activeStationObj?.name ?: "World Radio Receiver"
    }
    val resolvedCountryName = activeStationObj?.country?.ifBlank { null } ?: selectedCountry.name
    val resolvedGenreName = activeStationObj?.genre?.ifBlank { null } ?: activeGenreLabel
    val resolvedBitrateKbps = streamHealth?.icyBitrateKbps?.takeIf { it > 0 }
        ?: liveIcyInfo?.bitrateKbps?.takeIf { it > 0 }
        ?: activeStationObj?.bitrateKbps?.takeIf { it > 0 }
        ?: 128
    val resolvedCodec = activeStationObj?.codec?.ifBlank { null } ?: "AAC"
    val detectedSongTitle = radioLyricsBundle.songTitle.ifBlank {
        liveIcyInfo?.title.orEmpty().ifBlank { liveIcyInfo?.rawStreamTitle.orEmpty() }
    }
    val detectedSongArtist = radioLyricsBundle.songArtist.ifBlank { liveIcyInfo?.artist.orEmpty() }
    val isActiveStationFav = activeStationObj != null && favoriteStationIds.contains(activeStationObj.id)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 1440.dp)
            .brutalElasticOverscroll(),
        contentPadding = PaddingValues(
            start = if (radioIsTablet) 24.dp else 14.dp,
            end = if (radioIsTablet) 24.dp else 14.dp,
            top = 12.dp,
            bottom = navBarBottom + 200.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Hardware World Radio Broadcast Tuner Console
        item(key = "radio_tuner_console") {
            BounzeRedesignedWorldRadioTunerConsole(
                stationName = resolvedStationName,
                stationCountry = resolvedCountryName,
                stationGenre = resolvedGenreName,
                stationBitrate = "${resolvedBitrateKbps} kbps",
                stationCodec = resolvedCodec,
                isPlaying = isPlaying && isStreamActive,
                isBuffering = isProbingStream,
                detectedSongTitle = detectedSongTitle,
                detectedSongArtist = detectedSongArtist,
                telemetry = telemetry,
                onTogglePlay = {
                    if (isStreamActive) {
                        onTogglePlay()
                    } else {
                        val firstStation = filteredStations.firstOrNull()
                        if (firstStation != null) {
                            tuneStation(firstStation)
                        } else {
                            onShowToast("Select a station below to tune in")
                        }
                    }
                },
                onPrevStation = { switchStationByDelta(-1) },
                onNextStation = { switchStationByDelta(1) },
                onIdentifySong = { showSongDetectorModal = true },
                onToggleFavorite = {
                    val target = activeStationObj
                    if (target != null) {
                        val wasFav = favoriteStationIds.contains(target.id)
                        favoriteStationIds = if (wasFav) favoriteStationIds - target.id else favoriteStationIds + target.id
                        onShowToast(if (wasFav) "Removed ${target.name} from favorites" else "Saved ${target.name} to favorites")
                    } else {
                        onShowToast("Tune a directory station to save it to favorites")
                    }
                },
                isFavorite = isActiveStationFav
            )
        }

        // 2. Machined Broadcast Utility Deck (DVR Recorder, 3-Line Lyrics, Stream Health, 6-Slot Preset Bank)
        item(key = "radio_hardware_deck") {
            val presetPrefs = remember(radioCtx) {
                radioCtx.getSharedPreferences("bounze_radio_presets_v1", android.content.Context.MODE_PRIVATE)
            }
            var presetTick by remember { mutableIntStateOf(0) }
            val presetSlots = remember(presetTick) {
                (1..6).map { slot ->
                    val name = presetPrefs.getString("p_${slot}_name", "").orEmpty()
                    val url = presetPrefs.getString("p_${slot}_url", "").orEmpty()
                    val genre = presetPrefs.getString("p_${slot}_genre", "").orEmpty()
                    Triple(name, url, genre)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(chassisBg)
                    .border(1.4.dp, chassisBorder, RoundedCornerShape(18.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Action Rail: DVR Recording + 3-Line Lyrics + Live Stream Probe
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isStreamActive && currentStreamUrl.isNotBlank()) {
                        val recActive = dvrState.isRecording
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (recActive) Color(0xFFFF3E5B) else chassisSubtle)
                                .border(
                                    1.2.dp,
                                    if (recActive) Color(0xFFFF3E5B) else chassisBorder,
                                    RoundedCornerShape(10.dp)
                                )
                                .bouncyClick {
                                    if (recActive) {
                                        com.example.orng.online.BounzeBroadcastDirectoryEngine.stopRadioDvrRecording()
                                        onShowToast("Saved Radio DVR split tracks (${dvrState.savedFilesCount})")
                                    } else {
                                        com.example.orng.online.BounzeBroadcastDirectoryEngine.startRadioDvrRecording(
                                            context = radioCtx,
                                            stationName = currentStreamTitle.ifBlank { "Live Radio" },
                                            streamUrl = currentStreamUrl
                                        )
                                        onShowToast("Recording Live Radio with ICY auto-track splitter")
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (recActive) Color.White else Color(0xFFFF3E5B))
                            )
                            Text(
                                text = if (recActive) "STOP DVR (${dvrState.savedFilesCount})" else "REC DVR",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.5.sp
                                ),
                                color = if (recActive) Color.White else chassisInk,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (hasCompleteLyrics || showRadioLyricsPanel) studioAccent else chassisSubtle)
                            .border(
                                1.2.dp,
                                if (hasCompleteLyrics || showRadioLyricsPanel) studioAccent else chassisBorder,
                                RoundedCornerShape(10.dp)
                            )
                            .bouncyClick { showRadioLyricsPanel = !showRadioLyricsPanel }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lyrics,
                            contentDescription = null,
                            tint = if (hasCompleteLyrics || showRadioLyricsPanel) studioOnAccent else chassisInk,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = when {
                                isFetchingRadioLyrics -> "SYNCING LYRICS..."
                                hasCompleteLyrics -> "3-LINE LYRICS"
                                else -> "LIVE LYRICS"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.5.sp
                            ),
                            color = if (hasCompleteLyrics || showRadioLyricsPanel) studioOnAccent else chassisInk,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    streamHealth?.takeIf { it.isReachable }?.let { health ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isDark) Color(0xFF10241D) else Color(0xFFDCFCE7))
                                .border(
                                    1.dp,
                                    Color(0xFF2CE59B).copy(alpha = 0.5f),
                                    RoundedCornerShape(10.dp)
                                )
                                .padding(horizontal = 9.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${health.latencyMs}MS${if (health.icyBitrateKbps > 0) " · ${health.icyBitrateKbps}K" else ""}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 9.sp
                                ),
                                color = if (isDark) Color(0xFF4ADE80) else Color(0xFF166534),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Expandable 3-Line Radio Lyrics Panel + Manual Search
                AnimatedVisibility(
                    visible = showRadioLyricsPanel,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        RadioTriLineLyricsCard(
                            stationName = currentStreamTitle.ifBlank { "World FM" },
                            songTitle = radioLyricsBundle.songTitle,
                            songArtist = radioLyricsBundle.songArtist,
                            lrcText = radioLyricsBundle.lrcText,
                            translationLrc = radioLyricsBundle.translationLrc,
                            pronunciationLrc = radioLyricsBundle.pronunciationLrc,
                            targetLangCode = targetLangCode,
                            isLoading = isFetchingRadioLyrics,
                            onRefreshLyrics = { lyricsRefreshNonce++ }
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(chassisWell)
                                .border(1.2.dp, chassisBorder, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                if (manualLyricsQuery.isEmpty()) {
                                    Text(
                                        text = "Search lyrics manually (Artist - Title)...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = chassisMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        softWrap = false,
                                    )
                                }
                                BasicTextField(
                                    value = manualLyricsQuery,
                                    onValueChange = { manualLyricsQuery = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.labelMedium.copy(
                                        color = chassisInk,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    cursorBrush = SolidColor(studioAccent),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(onSearch = { searchManualSongLyrics(manualLyricsQuery) }),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(studioAccent)
                                    .clickable { searchManualSongLyrics(manualLyricsQuery) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "FIND",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 9.sp
                                    ),
                                    color = studioOnAccent,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // 6-Slot Mechanical Preset Keycap Bank (Tap to Tune | Hold to Store)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PRESET MEMORY BANK",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 8.5.sp,
                                letterSpacing = 0.8.sp
                            ),
                            color = chassisMuted,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "TAP TUNE · HOLD SAVE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.sp
                            ),
                            color = chassisMuted,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        presetSlots.forEachIndexed { idx, (pName, pUrl, pGenre) ->
                            val slotNum = idx + 1
                            val isCurrentPreset = pUrl.isNotBlank() && pUrl == currentStreamUrl
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(
                                        when {
                                            isCurrentPreset -> studioAccent
                                            pUrl.isNotBlank() -> chassisSubtle
                                            else -> chassisWell
                                        }
                                    )
                                    .border(
                                        width = if (isCurrentPreset) 1.6.dp else 1.dp,
                                        color = if (isCurrentPreset) studioAccent else chassisBorder,
                                        shape = RoundedCornerShape(9.dp)
                                    )
                                    .combinedClickable(
                                        onClick = {
                                            if (pUrl.isNotBlank()) {
                                                onPlayRadioStream(pName.ifBlank { "Preset $slotNum" }, pUrl, pGenre.ifBlank { "Radio" })
                                                onShowToast("Tuned Preset $slotNum: ${pName.ifBlank { "Station" }}")
                                            } else if (isStreamActive && currentStreamUrl.isNotBlank()) {
                                                presetPrefs.edit()
                                                    .putString("p_${slotNum}_name", currentStreamTitle.ifBlank { "Live Radio" })
                                                    .putString("p_${slotNum}_url", currentStreamUrl)
                                                    .putString("p_${slotNum}_genre", selectedGenre)
                                                    .apply()
                                                presetTick++
                                                onShowToast("Saved to Preset $slotNum!")
                                            } else {
                                                onShowToast("Tune a station first, then hold Preset $slotNum to save")
                                            }
                                        },
                                        onLongClick = {
                                            if (isStreamActive && currentStreamUrl.isNotBlank()) {
                                                presetPrefs.edit()
                                                    .putString("p_${slotNum}_name", currentStreamTitle.ifBlank { "Live Radio" })
                                                    .putString("p_${slotNum}_url", currentStreamUrl)
                                                    .putString("p_${slotNum}_genre", selectedGenre)
                                                    .apply()
                                                presetTick++
                                                onShowToast("Stored ${currentStreamTitle.ifBlank { "station" }} in Preset $slotNum!")
                                            }
                                        }
                                    )
                                    .padding(vertical = 7.dp, horizontal = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "P$slotNum",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 10.sp
                                        ),
                                        color = if (isCurrentPreset) studioOnAccent else if (pUrl.isNotBlank()) studioAccent else chassisMuted,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (pName.isNotBlank()) pName.take(4).uppercase(Locale.US) else "---",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 7.5.sp
                                        ),
                                        color = if (isCurrentPreset) studioOnAccent.copy(alpha = 0.85f) else chassisMuted,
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

        // 3. Hardware Directory Search, Country Picker, Favorites, Shuffle & Collapsible Genre/Bitrate/URL Rack
        item(key = "radio_search_filter_rack") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(chassisBg)
                    .border(1.4.dp, chassisBorder, RoundedCornerShape(18.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .height(42.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(chassisSubtle)
                            .border(1.2.dp, chassisBorder, RoundedCornerShape(11.dp))
                            .bouncyClick { showCountryPicker = true }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Public, contentDescription = "Country", tint = studioAccent, modifier = Modifier.size(16.dp))
                        Text(
                            text = selectedCountry.code,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = chassisInk,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(chassisWell)
                            .border(1.2.dp, chassisBorder, RoundedCornerShape(11.dp))
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = chassisMuted, modifier = Modifier.size(17.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search stations...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = chassisMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false,
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = chassisInk,
                                    fontWeight = FontWeight.Bold
                                ),
                                cursorBrush = SolidColor(studioAccent),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { loadStations(selectedGenre, searchQuery, selectedCountry.code) }),
                                modifier = Modifier.fillMaxWidth().testTag("radio_search_input")
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Clear",
                                tint = chassisMuted,
                                modifier = Modifier.size(16.dp).clickable {
                                    searchQuery = ""
                                    loadStations(selectedGenre, "", selectedCountry.code)
                                }
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (showFavoritesOnly) Color(0xFFFF3E5B) else chassisSubtle)
                            .border(
                                1.2.dp,
                                if (showFavoritesOnly) Color(0xFFFF3E5B) else chassisBorder,
                                RoundedCornerShape(11.dp)
                            )
                            .bouncyClick { showFavoritesOnly = !showFavoritesOnly },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (showFavoritesOnly) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite Stations",
                            tint = if (showFavoritesOnly) Color.White else chassisInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(studioAccent)
                            .border(1.2.dp, studioAccent, RoundedCornerShape(11.dp))
                            .bouncyClick {
                                val pick = filteredStations.randomOrNull()
                                if (pick != null) {
                                    tuneStation(pick)
                                } else {
                                    loadStations(selectedGenre, "", selectedCountry.code)
                                }
                            }
                            .testTag("radio_random_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = "Random Station", tint = studioOnAccent, modifier = Modifier.size(18.dp))
                    }
                }

                // Expandable Filter Drawer Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (showRadioFilters) studioAccent else chassisSubtle)
                        .border(
                            1.1.dp,
                            if (showRadioFilters) studioAccent else chassisBorder,
                            RoundedCornerShape(10.dp)
                        )
                        .bouncyClick { showRadioFilters = !showRadioFilters }
                        .padding(horizontal = 11.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = if (showRadioFilters) studioOnAccent else studioAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "GENRES · BITRATE · CUSTOM URL | $activeGenreLabel",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.sp
                            ),
                            color = if (showRadioFilters) studioOnAccent else chassisInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                    }
                    Icon(
                        imageVector = if (showRadioFilters) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = "Toggle Filters",
                        tint = if (showRadioFilters) studioOnAccent else chassisInk,
                        modifier = Modifier.size(18.dp)
                    )
                }

                AnimatedVisibility(
                    visible = showRadioFilters,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(studioAccent)
                                    .border(1.2.dp, studioAccent, RoundedCornerShape(8.dp))
                                    .bouncyClick {
                                        loadTopVotedStations()
                                        showRadioFilters = false
                                    }
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Icon(Icons.Rounded.Star, contentDescription = null, tint = studioOnAccent, modifier = Modifier.size(12.dp))
                                    Text(
                                        text = "TOP VOTED",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.5.sp),
                                        color = studioOnAccent,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            listOf(0 to "ALL BITRATES", 128 to "128K+ HQ", 192 to "192K+ HI-FI").forEach { (kbps, label) ->
                                val sel = minBitrateFilter == kbps
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (sel) studioAccent else chassisSubtle)
                                        .border(1.1.dp, if (sel) studioAccent else chassisBorder, RoundedCornerShape(8.dp))
                                        .bouncyClick { minBitrateFilter = kbps }
                                        .padding(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.5.sp),
                                        color = if (sel) studioOnAccent else chassisInk,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            genrePacks.forEach { pack ->
                                val active = selectedGenre == pack.tag && searchQuery.isBlank()
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (active) studioAccent else chassisSubtle)
                                        .border(
                                            width = if (active) 1.5.dp else 1.dp,
                                            color = if (active) studioAccent else chassisBorder,
                                            shape = RoundedCornerShape(9.dp)
                                        )
                                        .bouncyClick {
                                            searchQuery = ""
                                            showFavoritesOnly = false
                                            selectedGenre = pack.tag
                                            showRadioFilters = false
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = pack.label.uppercase(Locale.US),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 9.sp
                                        ),
                                        color = if (active) studioOnAccent else chassisInk,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(chassisWell)
                                    .border(1.2.dp, chassisBorder, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 9.dp)
                            ) {
                                if (customStreamUrl.isEmpty()) {
                                    Text(
                                        text = "Paste .mp3 / .aac / .m3u8 stream URL...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = chassisMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        softWrap = false,
                                    )
                                }
                                BasicTextField(
                                    value = customStreamUrl,
                                    onValueChange = { customStreamUrl = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(
                                        color = chassisInk,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    cursorBrush = SolidColor(studioAccent),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(studioAccent)
                                    .border(1.2.dp, studioAccent, RoundedCornerShape(10.dp))
                                    .bouncyClick {
                                        val url = customStreamUrl.trim()
                                        if (url.startsWith("http://") || url.startsWith("https://")) {
                                            onPlayRadioStream("Custom Stream", url, "Live Stream")
                                            showRadioFilters = false
                                        } else {
                                            onShowToast("Enter a valid http:// or https:// audio stream URL")
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = "TUNE",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = studioOnAccent,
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

        if (recentStations.isNotEmpty()) {
            item(key = "radio_recent_strip") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(14.dp))
                        Text(
                            text = "RECENTLY TUNED",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp, letterSpacing = 0.7.sp),
                            color = tokens.palette.inkMuted,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        recentStations.forEach { st ->
                            val isNow = st.streamUrl == currentStreamUrl
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isNow) studioAccent else chassisBg)
                                    .border(1.2.dp, if (isNow) studioAccent else chassisBorder, RoundedCornerShape(10.dp))
                                    .bouncyClick { tuneStation(st) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = st.name,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                    color = if (isNow) studioOnAccent else chassisInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isLoading) {
            item(key = "radio_loader") {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BounzeMascotLoader(
                        label = "TUNING WORLD RADIO...",
                        subLabel = "Scanning global stations"
                    )
                }
            }
        } else if (displayedStations.isEmpty()) {
            item(key = "radio_empty") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(chassisBg)
                        .border(1.4.dp, chassisBorder, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (showFavoritesOnly) "NO FAVORITE STATIONS YET" else "NO STATIONS FOUND",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = chassisInk,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (showFavoritesOnly) "Tap the heart on any station to save it here."
                        else "Try another country, genre, or paste a direct stream URL in Filters.",
                        style = MaterialTheme.typography.labelSmall,
                        color = chassisMuted
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(studioAccent)
                            .bouncyClick {
                                showFavoritesOnly = false
                                minBitrateFilter = 0
                                loadStations(selectedGenre, searchQuery, selectedCountry.code)
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = studioOnAccent, modifier = Modifier.size(14.dp))
                            Text(
                                text = "RELOAD DIRECTORY",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                color = studioOnAccent,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        } else {
            itemsIndexed(displayedStations, key = { idx, it -> "rad_${idx}_${it.id}_${it.streamUrl.hashCode()}" }) { _, station ->
                val isActive = currentStreamUrl == station.streamUrl || (currentStreamTitle.isNotBlank() && currentStreamTitle == station.name)
                val isFav = favoriteStationIds.contains(station.id)
                val codecAndBitrate = buildString {
                    append(station.codec.ifBlank { "AAC" }.uppercase(Locale.US))
                    if (station.bitrateKbps > 0) {
                        append(" ")
                        append(station.bitrateKbps)
                        append("K")
                    }
                }
                BounzeRedesignedRadioStationCard(
                    name = station.name,
                    country = station.country.ifBlank { selectedCountry.name },
                    genre = station.genre.ifBlank { activeGenreLabel },
                    codecAndBitrate = codecAndBitrate,
                    isActive = isActive,
                    isPlaying = isActive && isPlaying,
                    isFavorite = isFav,
                    onClick = { tuneStation(station) },
                    onToggleFavorite = {
                        favoriteStationIds = if (isFav) favoriteStationIds - station.id else favoriteStationIds + station.id
                    }
                )
            }

            if (visibleCount < filteredStations.size || (!showFavoritesOnly && !remoteExhausted)) {
                item(key = "radio_load_more") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(studioAccent)
                            .border(1.2.dp, studioAccent, RoundedCornerShape(12.dp))
                            .bouncyClick {
                                if (visibleCount < filteredStations.size) {
                                    visibleCount += 80
                                } else {
                                    loadMoreRemoteStations()
                                }
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isLoadingMore) "LOADING MORE STATIONS..." else "LOAD MORE STATIONS",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = studioOnAccent,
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

    if (showCountryPicker) {
        WorldwideCountryPickerModal(
            selectedCountry = selectedCountry,
            onSelect = { selectedCountry = it },
            onDismiss = { showCountryPicker = false }
        )
    }

    BounzeSongDetectorModal(
        isOpen = showSongDetectorModal,
        activeStreamUrl = currentStreamUrl.takeIf { it.startsWith("http") },
        activeRadioStationName = currentStreamTitle,
        localTracks = localTracks,
        onPlayDetectedSong = { detected: DetectedSongResult ->
            showSongDetectorModal = false
            onPlayDetectedYouTube(
                YtMusicItem(
                    videoId = detected.youtubeVideoId ?: "search_det_${detected.title.hashCode()}",
                    title = detected.title,
                    artist = detected.artist,
                    album = detected.album,
                    thumbnailUrl = detected.artworkUrl
                )
            )
            onShowToast("Playing ${detected.title} - ${detected.artist}")
        },
        onOpenDetectedLyrics = { detected: DetectedSongResult ->
            showSongDetectorModal = false
            showRadioLyricsPanel = true
            scope.launch {
                isFetchingRadioLyrics = true
                val rawLrc = detected.syncedLyrics?.lrcText?.takeIf { it.isNotBlank() }
                    ?: OnlineLyricsRepository.fetchLyrics(
                        title = detected.title,
                        artist = detected.artist,
                        album = detected.album,
                        durationMs = 0L,
                        preferredProvider = LyricsProvider.AUTO
                    )?.lrcText.orEmpty()
                val built = buildCompleteBroadcastLyrics(
                    songTitle = detected.title,
                    songArtist = detected.artist,
                    lrcText = rawLrc,
                    targetLangCode = targetLangCode
                )
                radioLyricsBundle = built
                publishRadioLyricsToPlayer(built)
                isFetchingRadioLyrics = false
            }
        },
        onDismiss = { showSongDetectorModal = false }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AestheticLiveTvScreen(
    localTracks: List<TrackEntity>,
    targetLangCode: String = "en",
    onPauseAudio: () -> Unit,
    onPlayDetectedYouTube: (YtMusicItem) -> Unit,
    onShowToast: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val scope = rememberCoroutineScope()
    val categories = remember { BounzeOnlineService.iptvCategories }

    var selectedCategory by remember { mutableStateOf("all") }
    var selectedCountry by remember { mutableStateOf(RadioCountryOption("ALL", "Worldwide")) }
    var showCountryPicker by remember { mutableStateOf(false) }
    var showTvFilters by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var customM3uUrl by remember { mutableStateOf("") }
    var channels by remember { mutableStateOf<List<IptvChannel>>(emptyList()) }
    var recentChannels by remember { mutableStateOf<List<IptvChannel>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var activeChannel by remember { mutableStateOf<IptvChannel?>(null) }
    var activeChannelHealth by remember(activeChannel?.streamUrl) { mutableStateOf<StreamHealthProbeResult?>(null) }
    var visibleCount by remember { mutableIntStateOf(160) }

    var favoriteChannelIds by remember { mutableStateOf(setOf<String>()) }
    var showFavoritesOnly by remember { mutableStateOf(false) }
    var showSongDetectorModal by remember { mutableStateOf(false) }
    var detectedTvLyricsBundle by remember(activeChannel?.streamUrl) { mutableStateOf(CompleteBroadcastLyricsBundle()) }
    var isFetchingTvLyrics by remember { mutableStateOf(false) }
    var isTvMuted by remember { mutableStateOf(false) }

    val tvContext = LocalContext.current
    val tvAudioManager = remember(tvContext) {
        tvContext.getSystemService(android.content.Context.AUDIO_SERVICE) as? android.media.AudioManager
    }

    fun applyTvMute(muted: Boolean) {
        isTvMuted = muted
        runCatching {
            tvAudioManager?.adjustStreamVolume(
                android.media.AudioManager.STREAM_MUSIC,
                if (muted) android.media.AudioManager.ADJUST_MUTE else android.media.AudioManager.ADJUST_UNMUTE,
                0
            )
        }
    }

    androidx.compose.runtime.DisposableEffect(tvAudioManager) {
        onDispose {
            if (isTvMuted) {
                runCatching {
                    tvAudioManager?.adjustStreamVolume(
                        android.media.AudioManager.STREAM_MUSIC,
                        android.media.AudioManager.ADJUST_UNMUTE,
                        0
                    )
                }
            }
        }
    }

    fun inferTvQualityBadge(ch: IptvChannel?): String {
        if (ch == null) return "1080P HD"
        val probe = "${ch.name} ${ch.providerTag} ${ch.streamUrl}".uppercase(Locale.US)
        return when {
            probe.contains("4K") || probe.contains("UHD") || probe.contains("2160") -> "4K UHD"
            probe.contains("1080") || probe.contains("FHD") || probe.contains("FULL HD") -> "1080P HD"
            probe.contains("720") -> "720P HD"
            probe.contains("HD") -> "HD"
            probe.contains("SD") || probe.contains("480") -> "SD"
            else -> "HD"
        }
    }

    fun watchChannel(ch: IptvChannel) {
        onPauseAudio()
        activeChannel = ch
        recentChannels = (listOf(ch) + recentChannels.filterNot { it.streamUrl == ch.streamUrl }).take(6)
    }

    fun sortAndCleanChannels(raw: List<IptvChannel>): List<IptvChannel> = raw
        .filter { ch ->
            val url = ch.streamUrl.trim()
            (url.startsWith("https://") || url.startsWith("http://")) &&
                !url.contains("localhost", ignoreCase = true) &&
                !url.contains("127.0.0.1")
        }
        .map { ch ->
            val clean = BounzeOnlineService.cleanTvChannelDisplayName(ch.name)
            if (clean != ch.name) ch.copy(name = clean) else ch
        }
        .sortedBy { ch -> ch.name.trim().lowercase(Locale.US) }

    fun loadChannels() {
        scope.launch {
            isLoading = true
            visibleCount = 160
            val raw = BounzeOnlineService.fetchIptvChannels(
                category = selectedCategory,
                countryCode = selectedCountry.code
            )
            val extra = if (selectedCountry.code != "ALL") {
                com.example.orng.online.BounzeBroadcastDirectoryEngine.fetchLiveTvForCountry(selectedCountry.code)
                    .map { ch ->
                        IptvChannel(
                            id = ch.id,
                            name = ch.name,
                            streamUrl = ch.streamUrl,
                            logoUrl = ch.logoUrl.takeIf { it.isNotBlank() },
                            category = ch.category,
                            countryCode = ch.countryCode,
                            providerTag = ch.sourceProvider
                        )
                    }
            } else emptyList()
            channels = sortAndCleanChannels((raw + extra).distinctBy { it.streamUrl.trim() })
            isLoading = false
        }
    }

    fun loadCustomM3uOrStream(rawInput: String) {
        val url = rawInput.trim()
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            onShowToast("Enter a valid http:// or https:// .m3u / .m3u8 URL")
            return
        }
        scope.launch {
            if (url.endsWith(".m3u", ignoreCase = true) || url.contains("playlist", ignoreCase = true)) {
                isLoading = true
                val loaded = BounzeOnlineService.fetchCustomM3uPlaylist(url)
                isLoading = false
                if (loaded.isNotEmpty()) {
                    channels = sortAndCleanChannels(loaded)
                    showTvFilters = false
                    onShowToast("Loaded ${loaded.size} channels from custom playlist")
                } else {
                    watchChannel(IptvChannel("custom_${url.hashCode()}", "Custom Live Stream", url, null, "CUSTOM", "LIVE", ""))
                    showTvFilters = false
                }
            } else {
                watchChannel(IptvChannel("custom_${url.hashCode()}", "Custom Live Stream", url, null, "CUSTOM", "LIVE", ""))
                showTvFilters = false
            }
        }
    }

    LaunchedEffect(selectedCategory, selectedCountry.code) {
        loadChannels()
    }

    LaunchedEffect(activeChannel?.streamUrl) {
        val url = activeChannel?.streamUrl ?: return@LaunchedEffect
        activeChannelHealth = BounzeOnlineService.probeStreamHealth(url)
    }

    val filteredChannels = remember(channels, searchQuery, showFavoritesOnly, favoriteChannelIds) {
        val q = searchQuery.trim().lowercase(Locale.US)
        channels.filter { ch ->
            val favOk = !showFavoritesOnly || favoriteChannelIds.contains(ch.id)
            val qOk = q.isEmpty() ||
                ch.name.lowercase(Locale.US).contains(q) ||
                ch.category.lowercase(Locale.US).contains(q) ||
                ch.countryCode.lowercase(Locale.US).contains(q)
            favOk && qOk
        }
    }
    val displayedChannels = remember(filteredChannels, visibleCount) {
        filteredChannels.take(visibleCount)
    }

    fun switchChannelByDelta(delta: Int) {
        if (filteredChannels.isEmpty()) return
        val curIdx = filteredChannels.indexOfFirst { it.streamUrl == activeChannel?.streamUrl }
        val nextIdx = if (curIdx < 0) 0 else (curIdx + delta + filteredChannels.size) % filteredChannels.size
        watchChannel(filteredChannels[nextIdx])
    }

    val activeCategoryLabel = categories.firstOrNull { it.first == selectedCategory }?.second?.uppercase(Locale.US) ?: "ALL WORLDWIDE"
    val tvIsTablet = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 640
    val tvHostActivity = androidx.compose.ui.platform.LocalContext.current as? android.app.Activity
    val tvPipReady = activeChannel != null
    androidx.compose.runtime.DisposableEffect(tvPipReady, tvHostActivity) {
        NativePictureInPictureHelper.isTheaterVideoLive = tvPipReady
        NativePictureInPictureHelper.syncAutoEnterPiP(tvHostActivity, enabled = tvPipReady)
        onDispose {
            NativePictureInPictureHelper.isTheaterVideoLive = false
            NativePictureInPictureHelper.syncAutoEnterPiP(
                tvHostActivity,
                enabled = NativePictureInPictureHelper.isPlayerTabVideoActive
            )
        }
    }
    val sharedLiveTvStage = remember(activeChannel?.id, activeChannel?.streamUrl) {
        androidx.compose.runtime.movableContentOf<IptvChannel, Boolean, Modifier> { ch, inPip, stageMod ->
            AdFreeYouTubeVideoStage(
                videoId = null,
                directVideoUrl = ch.streamUrl,
                trackTitle = ch.name,
                trackArtist = "${ch.countryCode} / ${ch.category}",
                onCloseVideo = { activeChannel = null },
                isInPipMode = inPip,
                modifier = stageMod
            )
        }
    }
    val tvEffectivePip = NativePictureInPictureHelper.isActivityInPipMode && activeChannel != null
    if (tvEffectivePip) {
        activeChannel?.let { ch ->
            Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                sharedLiveTvStage(ch, true, Modifier.fillMaxSize())
            }
        }
        return
    }

    val tvIsDark = tokens.palette.isDark
    val tvChassisBg = if (tvIsDark) Color(0xFF14161D) else Color(0xFFF4F1EA)
    val tvChassisSubtle = if (tvIsDark) Color(0xFF1C1F29) else Color(0xFFE9E4D8)
    val tvChassisWell = if (tvIsDark) Color(0xFF0D0F15) else Color(0xFFFFFDF8)
    val tvChassisBorder = if (tvIsDark) Color(0xFF2B3142) else Color(0xFF181A20)
    val tvChassisInk = if (tvIsDark) Color(0xFFF3F5FA) else Color(0xFF141519)
    val tvChassisMuted = if (tvIsDark) Color(0xFF939DB2) else Color(0xFF565B68)
    val tvAccent = tokens.palette.accent
    val tvOnAccent = tokens.palette.onAccent
    val categoryLabels = remember(categories) { categories.map { it.second } }
    val selectedCategoryDisplay = remember(categories, selectedCategory) {
        categories.firstOrNull { it.first == selectedCategory }?.second ?: "All Worldwide"
    }
    val activeQualityBadge = remember(activeChannel, activeChannelHealth) {
        inferTvQualityBadge(activeChannel)
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
        modifier = Modifier
            .widthIn(max = 1480.dp)
            .fillMaxSize()
            .brutalElasticOverscroll(),
        contentPadding = PaddingValues(
            start = if (tvIsTablet) 24.dp else 14.dp,
            end = if (tvIsTablet) 24.dp else 14.dp,
            top = 12.dp,
            bottom = navBarBottom + if (tvIsTablet) 112.dp else 196.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Active Live TV Cinema Monitor Bay + Broadcast Signal Meter Bar
        activeChannel?.let { ch ->
            item(key = "active_tv_${ch.id}") {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 1160.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFF101219))
                            .border(1.5.dp, Color(0xFF2B3246), RoundedCornerShape(20.dp))
                    ) {
                        sharedLiveTvStage(
                            ch,
                            false,
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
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
                                        text = ch.name,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = tokens.displayFont,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = Color(0xFFF6F8FC),
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.fillMaxWidth().bounzeMarquee(),
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val healthTag = activeChannelHealth?.let { h ->
                                        if (h.isReachable) " · ${h.latencyMs}MS OK" else " · TRY NEXT CH"
                                    }.orEmpty()
                                    Text(
                                        text = "${ch.countryCode} · ${ch.category.uppercase(Locale.US)}$healthTag",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (activeChannelHealth?.isReachable == false) Color(0xFFFFC145) else Color(0xFF2CE59B),
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.fillMaxWidth().bounzeMarquee(),
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFF1D2230))
                                            .border(1.dp, Color(0xFF303950), RoundedCornerShape(8.dp))
                                            .clickable { switchChannelByDelta(-1) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous Channel", tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFF1D2230))
                                            .border(1.dp, Color(0xFF303950), RoundedCornerShape(8.dp))
                                            .clickable { switchChannelByDelta(1) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next Channel", tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFF1D2230))
                                            .border(1.dp, Color(0xFF39D5FF).copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                                            .clickable {
                                                NativePictureInPictureHelper.enterNativePiP(tvHostActivity, 16, 9)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "Picture-in-Picture", tint = Color(0xFF39D5FF), modifier = Modifier.size(16.dp))
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(tvAccent)
                                            .clickable { showSongDetectorModal = true }
                                            .padding(horizontal = 9.dp, vertical = 6.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Rounded.GraphicEq, contentDescription = "Detect Song", tint = tvOnAccent, modifier = Modifier.size(14.dp))
                                            Text(
                                                text = "ID SONG",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 9.sp
                                                ),
                                                color = tvOnAccent,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            BounzeBroadcastSignalMeterCanvas(
                                isLive = activeChannelHealth?.isReachable ?: true,
                                qualityLabel = activeQualityBadge,
                                accentColor = tvAccent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(74.dp)
                            )
                        }
                    }
                }
            }

            if (detectedTvLyricsBundle.lrcText.isNotBlank() || isFetchingTvLyrics) {
                item(key = "tv_detected_lyrics") {
                    RadioTriLineLyricsCard(
                        stationName = ch.name,
                        songTitle = detectedTvLyricsBundle.songTitle,
                        songArtist = detectedTvLyricsBundle.songArtist,
                        lrcText = detectedTvLyricsBundle.lrcText,
                        translationLrc = detectedTvLyricsBundle.translationLrc,
                        pronunciationLrc = detectedTvLyricsBundle.pronunciationLrc,
                        targetLangCode = targetLangCode,
                        isLoading = isFetchingTvLyrics,
                        onRefreshLyrics = { showSongDetectorModal = true }
                    )
                }
            }
        }

        // 2. Master Control Live TV Cinema Console Header
        item(key = "tv_cinema_master_header") {
            BounzeRedesignedLiveTvCinemaHeader(
                channelName = activeChannel?.name ?: "WORLDWIDE LIVE TV",
                channelGroup = activeChannel?.category ?: activeCategoryLabel,
                channelCountry = activeChannel?.countryCode ?: selectedCountry.name,
                channelQuality = activeQualityBadge,
                channelCount = filteredChannels.size,
                isLivePlaying = activeChannel != null,
                isMuted = isTvMuted,
                onPrevChannel = { switchChannelByDelta(-1) },
                onNextChannel = { switchChannelByDelta(1) },
                onToggleMute = {
                    val nextMuted = !isTvMuted
                    applyTvMute(nextMuted)
                    onShowToast(if (nextMuted) "Live TV audio muted" else "Live TV audio unmuted")
                },
                onOpenFullscreen = {
                    if (activeChannel != null) {
                        NativePictureInPictureHelper.enterNativePiP(tvHostActivity, 16, 9)
                    } else {
                        val firstCh = filteredChannels.firstOrNull()
                        if (firstCh != null) {
                            watchChannel(firstCh)
                        } else {
                            onShowToast("Select a channel below to launch Live TV monitor")
                        }
                    }
                },
                onDetectAudio = { showSongDetectorModal = true }
            )
        }

        // 3. Spring-Sliding EPG Category Filter Ribbon
        item(key = "tv_epg_category_ribbon") {
            BounzeTvEpgCategoryRibbon(
                categories = categoryLabels,
                selectedCategory = selectedCategoryDisplay,
                onSelectCategory = { pickedLabel ->
                    val matchedId = categories.firstOrNull { it.second.equals(pickedLabel, ignoreCase = true) }?.first ?: "all"
                    showFavoritesOnly = false
                    selectedCategory = matchedId
                }
            )
        }

        // 4. Hardware Country, Search, Favorites, Shuffle & Custom M3U/M3U8 Control Strip
        item(key = "tv_search_filter_rack") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(tvChassisBg)
                    .border(1.4.dp, tvChassisBorder, RoundedCornerShape(18.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .height(42.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(tvChassisSubtle)
                            .border(1.2.dp, tvChassisBorder, RoundedCornerShape(11.dp))
                            .bouncyClick { showCountryPicker = true }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Public, contentDescription = "Country", tint = tvAccent, modifier = Modifier.size(16.dp))
                        Text(
                            text = selectedCountry.code,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = tvChassisInk,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(tvChassisWell)
                            .border(1.2.dp, tvChassisBorder, RoundedCornerShape(11.dp))
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = tvChassisMuted, modifier = Modifier.size(17.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search channels...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tvChassisMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = tvChassisInk,
                                    fontWeight = FontWeight.Bold
                                ),
                                cursorBrush = SolidColor(tvAccent),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Clear",
                                tint = tvChassisMuted,
                                modifier = Modifier.size(16.dp).clickable { searchQuery = "" }
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (showFavoritesOnly) Color(0xFFFF3E5B) else tvChassisSubtle)
                            .border(
                                1.2.dp,
                                if (showFavoritesOnly) Color(0xFFFF3E5B) else tvChassisBorder,
                                RoundedCornerShape(11.dp)
                            )
                            .bouncyClick { showFavoritesOnly = !showFavoritesOnly },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (showFavoritesOnly) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite Channels",
                            tint = if (showFavoritesOnly) Color.White else tvChassisInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(tvAccent)
                            .border(1.2.dp, tvAccent, RoundedCornerShape(11.dp))
                            .bouncyClick {
                                val pick = filteredChannels.randomOrNull()
                                if (pick != null) watchChannel(pick)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = "Random Channel", tint = tvOnAccent, modifier = Modifier.size(18.dp))
                    }
                }

                // Collapsible Custom M3U / M3U8 Loader Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (showTvFilters) tvAccent else tvChassisSubtle)
                        .border(
                            1.1.dp,
                            if (showTvFilters) tvAccent else tvChassisBorder,
                            RoundedCornerShape(10.dp)
                        )
                        .bouncyClick { showTvFilters = !showTvFilters }
                        .padding(horizontal = 11.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = if (showTvFilters) tvOnAccent else tvAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "CUSTOM M3U / STREAM URL | $activeCategoryLabel",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.sp
                            ),
                            color = if (showTvFilters) tvOnAccent else tvChassisInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                    }
                    Icon(
                        imageVector = if (showTvFilters) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = "Toggle Custom Playlist",
                        tint = if (showTvFilters) tvOnAccent else tvChassisInk,
                        modifier = Modifier.size(18.dp)
                    )
                }

                AnimatedVisibility(
                    visible = showTvFilters,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(tvChassisWell)
                                .border(1.2.dp, tvChassisBorder, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 9.dp)
                        ) {
                            if (customM3uUrl.isEmpty()) {
                                Text(
                                    text = "Paste .m3u playlist or .m3u8 TV stream URL...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tvChassisMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false,
                                )
                            }
                            BasicTextField(
                                value = customM3uUrl,
                                onValueChange = { customM3uUrl = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(
                                    color = tvChassisInk,
                                    fontWeight = FontWeight.Bold
                                ),
                                cursorBrush = SolidColor(tvAccent),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(tvAccent)
                                .border(1.2.dp, tvAccent, RoundedCornerShape(10.dp))
                                .bouncyClick { loadCustomM3uOrStream(customM3uUrl) }
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = "LOAD",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = tvOnAccent,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        if (recentChannels.isNotEmpty()) {
            item(key = "tv_recent_strip") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(14.dp))
                        Text(
                            text = "RECENTLY WATCHED",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp, letterSpacing = 0.7.sp),
                            color = tokens.palette.inkMuted,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        recentChannels.forEach { ch ->
                            val isNow = activeChannel?.streamUrl == ch.streamUrl
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isNow) tvAccent else tvChassisBg)
                                    .border(1.2.dp, if (isNow) tvAccent else tvChassisBorder, RoundedCornerShape(10.dp))
                                    .bouncyClick { watchChannel(ch) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = ch.name,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                    color = if (isNow) tvOnAccent else tvChassisInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isLoading) {
            item(key = "tv_loader") {
                Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                    BounzeMascotLoader(
                        label = "LOADING LIVE TV...",
                        subLabel = "Loading Live TV channels"
                    )
                }
            }
        } else if (displayedChannels.isEmpty()) {
            item(key = "tv_empty") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(tvChassisBg)
                        .border(1.4.dp, tvChassisBorder, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (showFavoritesOnly) "NO FAVORITE CHANNELS YET" else "NO MATCHING CHANNELS",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                        color = tvChassisInk,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Tap reset below to browse all worldwide channels.",
                        style = MaterialTheme.typography.labelSmall,
                        color = tvChassisMuted
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(tvAccent)
                            .bouncyClick {
                                showFavoritesOnly = false
                                searchQuery = ""
                                selectedCountry = RadioCountryOption("ALL", "Worldwide")
                                selectedCategory = "all"
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "SHOW ALL WORLDWIDE",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = tvOnAccent,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        } else {
            itemsIndexed(displayedChannels, key = { idx, it -> "tv_${idx}_${it.id}_${it.streamUrl.hashCode()}" }) { _, ch ->
                val isSelected = activeChannel?.streamUrl == ch.streamUrl
                val isFav = favoriteChannelIds.contains(ch.id)
                BounzeRedesignedTvChannelCard(
                    name = ch.name,
                    category = ch.category.ifBlank { selectedCategoryDisplay },
                    country = ch.countryCode.ifBlank { selectedCountry.code },
                    logoUrl = ch.logoUrl.orEmpty(),
                    qualityBadge = inferTvQualityBadge(ch),
                    isActive = isSelected,
                    isFavorite = isFav,
                    onClick = { watchChannel(ch) },
                    onToggleFavorite = {
                        favoriteChannelIds = if (isFav) favoriteChannelIds - ch.id else favoriteChannelIds + ch.id
                    }
                )
            }

            if (visibleCount < filteredChannels.size) {
                item(key = "tv_load_more") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(tvAccent)
                            .border(1.2.dp, tvAccent, RoundedCornerShape(12.dp))
                            .bouncyClick { visibleCount += 200 }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "LOAD MORE CHANNELS",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = tvOnAccent,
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

    if (showCountryPicker) {
        WorldwideCountryPickerModal(
            selectedCountry = selectedCountry,
            onSelect = { selectedCountry = it },
            onDismiss = { showCountryPicker = false }
        )
    }

    BounzeSongDetectorModal(
        isOpen = showSongDetectorModal,
        activeStreamUrl = activeChannel?.streamUrl,
        activeRadioStationName = activeChannel?.name.orEmpty(),
        localTracks = localTracks,
        onPlayDetectedSong = { detected ->
            showSongDetectorModal = false
            activeChannel = null
            onPlayDetectedYouTube(
                YtMusicItem(
                    videoId = detected.youtubeVideoId ?: "search_tv_det_${detected.title.hashCode()}",
                    title = detected.title,
                    artist = detected.artist,
                    album = detected.album,
                    thumbnailUrl = detected.artworkUrl
                )
            )
            onShowToast("Playing ${detected.title} - ${detected.artist}")
        },
        onOpenDetectedLyrics = { detected ->
            showSongDetectorModal = false
            scope.launch {
                isFetchingTvLyrics = true
                val rawLrc = detected.syncedLyrics?.lrcText?.takeIf { it.isNotBlank() }
                    ?: OnlineLyricsRepository.fetchLyrics(
                        title = detected.title,
                        artist = detected.artist,
                        album = detected.album,
                        durationMs = 0L,
                        preferredProvider = LyricsProvider.AUTO
                    )?.lrcText.orEmpty()
                detectedTvLyricsBundle = buildCompleteBroadcastLyrics(
                    songTitle = detected.title,
                    songArtist = detected.artist,
                    lrcText = rawLrc,
                    targetLangCode = targetLangCode
                )
                isFetchingTvLyrics = false
                onShowToast("Loaded 3-line lyrics for ${detected.title}")
            }
        },
        onDismiss = { showSongDetectorModal = false }
    )
}
