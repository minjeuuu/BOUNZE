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
import androidx.compose.material.icons.rounded.CloudDone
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
    var showOfflineStudioPacks by remember { mutableStateOf(false) }
    var showPowerCommandCenter by remember { mutableStateOf(false) }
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
    var showMascotVault108 by remember { mutableStateOf(false) }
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
                StudioTile(ExploreDestination.RADIO, "World Radio", "3D globe FM with live synced lyrics", "LIVE FM", Icons.Rounded.Radio, "tile_radio", Color(0xFFFF9F68)),
                StudioTile(ExploreDestination.LIVE_TV, "Live TV & FAST", "Worldwide music & broadcast channels", "LIVE TV", Icons.Rounded.LiveTv, "tile_livetv", Color(0xFFFF6B9D))
            )
            val socialFeaturedTiles = listOf(
                StudioTile(ExploreDestination.BOUNZE_PARTY, "Open Aux", "Synced rooms & multi-speaker array", "LIVE ROOM", Icons.Rounded.Groups, "tile_party", Color(0xFFCCFF00)),
                StudioTile(ExploreDestination.BOUNZE_IT, "Ricochet", "Offline P2P albums, audio & LRC beam", "P2P BEAM", Icons.Rounded.SendToMobile, "tile_bounze_it", Color(0xFFFF9DE2))
            )
            val studioTiles = listOf(
                StudioTile(ExploreDestination.ANALYTICS, "Listening Stats", "Top tracks, artists & Bounzeback", "STATS", Icons.Rounded.AutoGraph, "tile_analytics", Color(0xFFFF9DE2)),
                StudioTile(ExploreDestination.THEMES, "Themes & Style", "$paletteName & palette studio", "${OrngThemes.allBuiltIn.size} THEMES", Icons.Rounded.Palette, "tile_themes", Color(0xFFFFE566)),
                StudioTile(ExploreDestination.WIDGETS, "Home Widgets", "36 live audio-reactive Glance decks", "36 DECKS", Icons.Rounded.Widgets, "tile_widgets", Color(0xFFC7B8FF)),
                StudioTile(ExploreDestination.ARCADE, "Music Arcade", "Circle Pop, MeloBeat, Lyric Blank & rhythm", "15 GAMES", Icons.Rounded.SportsEsports, "tile_arcade", Color(0xFFFFD84D)),
                StudioTile(ExploreDestination.SETTINGS, "System Settings", "Audio DSP, packs, scan & backups", "SETTINGS", Icons.Rounded.Tune, "tile_settings", Color(0xFF8CFF9B))
            )

            val exploreScreenWidthDp = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
            val tileCols = if (exploreScreenWidthDp >= 780) 3 else 2
            val exploreIsTablet = exploreScreenWidthDp >= 640
            val cardSurface = if (tokens.palette.isDark) Color(0xFF171923) else tokens.palette.surface
            val subtleBorder = if (tokens.palette.isDark) Color(0xFF2D3142) else tokens.palette.borderColor

            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 1480.dp)
                        .fillMaxSize()
                        .brutalElasticOverscroll(),
                    contentPadding = PaddingValues(
                        start = if (exploreIsTablet) 24.dp else 16.dp,
                        end = if (exploreIsTablet) 24.dp else 16.dp,
                        top = statusBarTop + 12.dp,
                        bottom = navBarBottom + if (exploreIsTablet) 112.dp else 200.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. Flagship Neo-Editorial Explore Header + Live Smart Mascot + Instant Search Bar
                    item {
                        val headerBtnSize = if (exploreIsTablet) 42.dp else 38.dp
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().coachAnchor("coach_explore_header"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                ) {
                                    com.example.orng.ui.studio.BounzeRedesignedSmartMascot(
                                        isPlaying = playback.isPlaying,
                                        bpm = (playback.currentTrack?.bpm ?: 120).coerceIn(60, 200),
                                        bassEnergy = telemetry.bassEnergy,
                                        genre = playback.currentTrack?.genre.orEmpty(),
                                        title = playback.currentTrack?.title.orEmpty(),
                                        karaokeActive = settings.karaokeStrength > 0.12f,
                                        darkBackdrop = tokens.palette.isDark,
                                        size = 46.dp
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "Explore",
                                            style = MaterialTheme.typography.headlineLarge.copy(
                                                fontFamily = tokens.displayFont,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 30.sp,
                                                letterSpacing = (-0.6).sp
                                            ),
                                            color = tokens.palette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${tracks.size} LOCAL | ${lyrics.size} LRC | 40 STUDIO PACKS",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 9.sp,
                                                letterSpacing = 0.5.sp
                                            ),
                                            color = tokens.palette.inkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    NeoBrutalCircleButton(
                                        onClick = onToggleDarkMode,
                                        bgColor = if (isDarkTheme) Color(0xFFFFD84D) else Color(0xFF18181D),
                                        size = headerBtnSize,
                                        modifier = Modifier.testTag("menu_dark_mode_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                            contentDescription = if (isDarkTheme) "Switch to Light Mode" else "Switch to Dark Mode",
                                            tint = if (isDarkTheme) Color(0xFF111111) else Color(0xFFCCFF00),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    NeoBrutalCircleButton(
                                        onClick = onOpenSettings,
                                        bgColor = tokens.palette.accent,
                                        size = headerBtnSize,
                                        modifier = Modifier.coachAnchor("coach_explore_settings")
                                    ) {
                                        Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = tokens.palette.onAccent, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            // Instant Unified Search & Quick Jump Pill Bar (hard offset shadow)
                            Box(modifier = Modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp)) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .offset(x = 3.dp, y = 3.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(tokens.shadowColor)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .coachAnchor("coach_explore_quickjump")
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(cardSurface)
                                        .border(2.2.dp, subtleBorder, RoundedCornerShape(14.dp))
                                        .clickable { activeDestination = ExploreDestination.YOUTUBE_MUSIC }
                                        .padding(horizontal = 13.dp, vertical = 11.dp)
                                ) {
                                    Icon(Icons.Rounded.Search, contentDescription = "Search", tint = tokens.palette.ink, modifier = Modifier.size(19.dp))
                                    Text(
                                        text = "Search songs, albums, artists, archives, TV & radio...",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = tokens.palette.inkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFFCCFF00))
                                            .border(1.5.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                            .clickable(onClick = onOpenQuickJump)
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "JUMP",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 8.5.sp
                                            ),
                                            color = Color(0xFF111111)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 1B. Dynamic Neo-Editorial Brutalist Featured Studio Carousel
                    item {
                        val heroSlides = remember(tracks.size, playback.currentTrack?.id) {
                            listOf(
                                com.example.orng.ui.studio.BounzeHeroCarouselSlide(
                                    id = "hero_hub",
                                    eyebrow = "STREAMING & ARCHIVES",
                                    title = "Music & Video Hub",
                                    subtitle = "Official studio audio, MVs & complete global discographies",
                                    artworkUrl = playback.currentTrack?.artUri.orEmpty(),
                                    accentHex = 0xFFCCFF00
                                ),
                                com.example.orng.ui.studio.BounzeHeroCarouselSlide(
                                    id = "hero_packs",
                                    eyebrow = "40 OFFLINE 48KHZ PACKS",
                                    title = "Offline Studio Lab",
                                    subtitle = "Focus soundscapes, Reverb IRs, DAC Sweeps & DLNA",
                                    artworkUrl = "",
                                    accentHex = 0xFF8CFF9B
                                ),
                                com.example.orng.ui.studio.BounzeHeroCarouselSlide(
                                    id = "hero_globe",
                                    eyebrow = "3D BROADCAST GLOBE",
                                    title = "World Radio & Live TV",
                                    subtitle = "Worldwide FM, FLAC radio & FAST channels with EPG",
                                    artworkUrl = "",
                                    accentHex = 0xFFFF9F68
                                ),
                                com.example.orng.ui.studio.BounzeHeroCarouselSlide(
                                    id = "hero_sync",
                                    eyebrow = "16 LIVE PLATFORMS",
                                    title = "Multi-Platform Sync",
                                    subtitle = "Spotify, YouTube Music, Apple, Tidal, Qobuz, Last.fm & more",
                                    artworkUrl = "",
                                    accentHex = 0xFF7CD4FF
                                )
                            )
                        }
                        com.example.orng.ui.studio.BounzeEditorialHeroCarousel(
                            slides = heroSlides,
                            onSelectSlide = { slide ->
                                when (slide.id) {
                                    "hero_hub" -> activeDestination = ExploreDestination.YOUTUBE_MUSIC
                                    "hero_packs" -> showOfflineStudioPacks = true
                                    "hero_globe" -> activeDestination = ExploreDestination.RADIO
                                    "hero_sync" -> showMultiPlatformSync = true
                                }
                            }
                        )
                    }

                    // 2. Unified Account & Quick Studio Actions Strip
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp)) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .offset(x = 3.dp, y = 3.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(tokens.shadowColor)
                            )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .coachAnchor("coach_explore_account")
                                .clip(RoundedCornerShape(16.dp))
                                .background(cardSurface)
                                .border(2.2.dp, subtleBorder, RoundedCornerShape(16.dp))
                                .clickable(onClick = onOpenAccount)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(if (account.isSignedIn) Color(0xFFCCFF00) else Color(0xFF7CD4FF))
                                        .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(11.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (account.isSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.AccountCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF111111),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = if (account.isSignedIn) account.displayName else "Connect Cloud Account",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = tokens.displayFont,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = tokens.palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (account.isSignedIn) "Cloud Sync & YouTube Hub Active" else "Tap to sync playlists, stats & vault",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.palette.inkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (account.isSignedIn) Color(0xFFCCFF00) else Color(0xFF7CD4FF))
                                    .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (account.isSignedIn) "SYNCED" else "SIGN IN",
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

                    // 3. Featured Hero Card: Music & Video Streaming Catalog + Creative Export Lab
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "STREAM & BROADCAST",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.2.sp,
                                    fontSize = 10.sp
                                ),
                                color = tokens.palette.inkMuted
                            )
                            // Flagship Neo-Brutalist Music & Video Hub Hero Bento Card (hard lime offset shadow!)
                            val expCtx = androidx.compose.ui.platform.LocalContext.current
                            val expConnectedPlatforms = remember(showStreamingPlatformsDialog, account.isSignedIn) {
                                com.example.orng.online.BounzeMultiServicePlaylistEngine.getConnectedServiceSet(expCtx)
                            }
                            val expSavedPlaylists = remember(showStreamingPlatformsDialog, account.isSignedIn) {
                                com.example.orng.online.BounzeMultiServicePlaylistEngine.getSavedImportedPlaylists(expCtx).size
                            }
                            Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .offset(x = 4.dp, y = 4.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(Color(0xFFCCFF00))
                                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(20.dp))
                                )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color(0xFF121520))
                                    .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(20.dp))
                                    .bouncyClick { activeDestination = ExploreDestination.YOUTUBE_MUSIC }
                                    .padding(16.dp)
                                    .testTag("tile_ytmusic"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f).padding(end = 10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(Color(0xFF7CD4FF))
                                            .border(2.dp, Color(0xFF111111), RoundedCornerShape(13.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.OndemandVideo, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(24.dp))
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "Music & Video Hub",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = tokens.displayFont,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Official studio audio, MVs, complete discographies & vault",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFCBD5E1),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF7CD4FF)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                                }
                            }
                            }

                            // 1-Tap Connected Platforms Logo Rail right inside Explore!
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val quickPlatforms = StreamingServiceSource.entries.filter { it != StreamingServiceSource.CUSTOM_IMPORT }
                                items(quickPlatforms, key = { "exp_qplat_${it.id}" }) { svc ->
                                    val linked = expConnectedPlatforms.contains(svc)
                                    Box(modifier = Modifier.padding(end = 2.dp, bottom = 2.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .matchParentSize()
                                                .offset(x = 2.dp, y = 2.dp)
                                                .clip(RoundedCornerShape(13.dp))
                                                .background(tokens.shadowColor)
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(13.dp))
                                                .background(if (linked) Color(0xFFCCFF00) else cardSurface)
                                                .border(1.8.dp, subtleBorder, RoundedCornerShape(13.dp))
                                                .clickable {
                                                    streamingDialogTab = 0
                                                    showStreamingPlatformsDialog = true
                                                }
                                                .padding(start = 5.dp, end = 10.dp, top = 5.dp, bottom = 5.dp)
                                        ) {
                                            BounzePlatformBrandLogo(service = svc, modifier = Modifier.size(28.dp))
                                            Column {
                                                Text(
                                                    text = svc.displayName,
                                                    fontFamily = tokens.displayFont,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 11.5.sp,
                                                    color = if (linked) Color(0xFF111111) else tokens.palette.ink,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = if (linked) "SYNCED" else "CONNECT",
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 8.sp,
                                                    color = if (linked) Color(0xFF111111) else tokens.palette.inkMuted
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Broadcast Duo: World Radio (3D Globe) + Live TV & FAST
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                broadcastTiles.forEach { tile ->
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(cardSurface)
                                            .border(2.dp, subtleBorder, RoundedCornerShape(18.dp))
                                            .bouncyClick { activeDestination = tile.dest }
                                            .padding(14.dp)
                                            .testTag(tile.testTag),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(tile.accent)
                                                    .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(12.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(tile.icon, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(21.dp))
                                            }
                                            Text(
                                                text = tile.badge,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 8.5.sp
                                                ),
                                                color = tile.accent
                                            )
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(
                                                text = tile.title,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = tokens.displayFont,
                                                    fontWeight = FontWeight.Black,
                                                    lineHeight = 17.sp
                                                ),
                                                color = tokens.palette.ink,
                                                maxLines = 2,
                                                softWrap = true,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = tile.subtitle,
                                                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp),
                                                color = tokens.palette.inkMuted,
                                                maxLines = 3,
                                                softWrap = true,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    
                    // 3B. Streaming Platforms & Universal Playlist Importer Studio Deck
                    item {
                        val ctxPlat = androidx.compose.ui.platform.LocalContext.current
                        val connectedCnt = remember(showStreamingPlatformsDialog, account.isSignedIn) {
                            com.example.orng.online.BounzeMultiServicePlaylistEngine.getConnectedServiceSet(ctxPlat).size
                        }
                        val importedCnt = remember(showStreamingPlatformsDialog) {
                            com.example.orng.online.BounzeMultiServicePlaylistEngine.getSavedImportedPlaylists(ctxPlat).size
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "PLATFORMS & PLAYLIST IMPORTER",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.2.sp,
                                    fontSize = 10.sp
                                ),
                                color = tokens.palette.inkMuted
                            )
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(cardSurface)
                                    .border(2.dp, subtleBorder, RoundedCornerShape(18.dp))
                                    .padding(16.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "Connected Music Platforms",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = tokens.displayFont,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = tokens.palette.ink
                                        )
                                        Text(
                                            text = "Spotify, Apple Music, Deezer, Qobuz, Tidal, Amazon, Audiomack & more",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.palette.inkMuted,
                                            maxLines = 2
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color(0xFFCCFF00))
                                            .border(1.5.dp, Color(0xFF111111), CircleShape)
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "$connectedCnt LINKED",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 9.sp
                                            ),
                                            color = Color(0xFF111111)
                                        )
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(Color(0xFF7CD4FF))
                                            .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(13.dp))
                                            .bouncyClick {
                                                streamingDialogTab = 0
                                                showStreamingPlatformsDialog = true
                                            }
                                            .padding(vertical = 11.dp)
                                    ) {
                                        Text(
                                            text = "CONNECT SERVICES",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 10.sp
                                            ),
                                            color = Color(0xFF111111)
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(Color(0xFFFF9DE2))
                                            .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(13.dp))
                                            .bouncyClick {
                                                streamingDialogTab = 1
                                                showStreamingPlatformsDialog = true
                                            }
                                            .padding(vertical = 11.dp)
                                    ) {
                                        Text(
                                            text = if (importedCnt > 0) "IMPORT ($importedCnt)" else "IMPORT PLAYLIST",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 10.sp
                                            ),
                                            color = Color(0xFF111111)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 4. Social & Offline Transfer Section: Open Aux + Ricochet + Creative Export Lab
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "SOCIAL, BEAM & CREATE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.2.sp,
                                    fontSize = 10.sp
                                ),
                                color = tokens.palette.inkMuted
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                socialFeaturedTiles.forEach { tile ->
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(cardSurface)
                                            .border(2.dp, subtleBorder, RoundedCornerShape(18.dp))
                                            .bouncyClick {
                                                if (tile.dest == ExploreDestination.BOUNZE_IT) {
                                                    openBounzeDrop?.invoke(playback.currentTrack)
                                                } else {
                                                    activeDestination = tile.dest
                                                }
                                            }
                                            .padding(14.dp)
                                            .testTag(tile.testTag),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(tile.accent)
                                                    .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(12.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(tile.icon, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(21.dp))
                                            }
                                            Text(
                                                text = tile.badge,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 8.5.sp
                                                ),
                                                color = if (tokens.palette.isDark) tile.accent else tokens.palette.inkMuted
                                            )
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(
                                                text = tile.title,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = tokens.displayFont,
                                                    fontWeight = FontWeight.Black,
                                                    lineHeight = 17.sp
                                                ),
                                                color = tokens.palette.ink,
                                                maxLines = 2,
                                                softWrap = true,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = tile.subtitle,
                                                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp),
                                                color = tokens.palette.inkMuted,
                                                maxLines = 3,
                                                softWrap = true,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            // Modular Smart Discovery Shelves + Smart Bounzy Wardrobe Studio + Bounzeback '26 Deluxe
                            com.example.orng.ui.studio.BounzeSmartDiscoveryShelvesRow(
                                tracks = tracks,
                                onPlayShelf = { shelfTracks ->
                                    shelfTracks.firstOrNull()?.let { onPlaySnippetTrack(it) }
                                },
                                onOpenMixItBuilder = { showSmartMixItBuilder = true }
                            )

                            com.example.orng.ui.studio.BounzeSmartMascotWardrobeCard(
                                isPlaying = playback.isPlaying,
                                bpm = playback.currentTrack?.bpm ?: 120,
                                trackTitle = playback.currentTrack?.title.orEmpty(),
                                artist = playback.currentTrack?.artist.orEmpty(),
                                codec = playback.currentTrack?.codec.orEmpty(),
                                genre = playback.currentTrack?.genre.orEmpty(),
                                activeLyricLine = activeLyricLine
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = 3.dp, bottom = 3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .offset(x = 3.dp, y = 3.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(tokens.shadowColor)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color(0xFF141724))
                                        .border(2.2.dp, Color(0xFFCCFF00), RoundedCornerShape(16.dp))
                                        .bouncyClick { showBounzebackDeluxe = true }
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "10-SLIDE STORY DECK + 1080P POSTER",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                                            color = Color(0xFFCCFF00)
                                        )
                                        Text(
                                            text = "BOUNZEBACK '26 DELUXE",
                                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                            color = Color.White
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFFCCFF00))
                                            .border(1.6.dp, Color(0xFF111114), RoundedCornerShape(10.dp))
                                            .padding(horizontal = 12.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = "OPEN",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                            color = Color(0xFF111114)
                                        )
                                    }
                                }
                            }

                            // Pro Creative Workstations Quick Strip (Auto-Mashup | 16 Live Art/Visualizers | Global Broadcast | Tag Inspector)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                            ) {
                                listOf(
                                    Triple("MASHUP STUDIO", Color(0xFFFF9DE2)) { showMashupWorkstation = true },
                                    Triple("16 ART & VIS", Color(0xFF7CD4FF)) { showArtVisualizerGallery = true },
                                    Triple("FLAC & TV DIR", Color(0xFF8CFF9B)) { showBroadcastDirectory = true },
                                    Triple("TAG INSPECTOR", Color(0xFFFFD84D)) {
                                        if (playback.currentTrack != null) showBinaryTagInspector = true
                                        else onShowToast("Play or load a track to inspect binary tags")
                                    }
                                ).forEach { (lbl, bg, onTap) ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(bg)
                                            .border(2.dp, Color(0xFF111114), RoundedCornerShape(12.dp))
                                            .bouncyClick(onClick = onTap)
                                            .padding(horizontal = 13.dp, vertical = 9.dp)
                                    ) {
                                        Text(
                                            text = lbl,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 10.sp),
                                            color = Color(0xFF111114)
                                        )
                                    }
                                }
                            }

                            // Flagship Offline Studio Packs + Power Command Center + Media Toolbox Deck
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(modifier = Modifier.weight(1f).padding(end = 3.dp, bottom = 3.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .offset(x = 3.dp, y = 3.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(tokens.shadowColor)
                                    )
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(cardSurface)
                                            .border(2.2.dp, subtleBorder, RoundedCornerShape(18.dp))
                                            .bouncyClick { showOfflineStudioPacks = true }
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(RoundedCornerShape(11.dp))
                                                    .background(Color(0xFF8CFF9B))
                                                    .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(11.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Rounded.Spa, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(20.dp))
                                            }
                                            Text(
                                                text = "40 PACKS",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.5.sp),
                                                color = if (tokens.palette.isDark) Color(0xFF8CFF9B) else tokens.palette.inkMuted
                                            )
                                        }
                                        Text("Offline Studio Lab", style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("48kHz soundscapes, Reverb IRs, DAC lab & DLNA", style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp), color = tokens.palette.inkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                Box(modifier = Modifier.weight(1f).padding(end = 3.dp, bottom = 3.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .offset(x = 3.dp, y = 3.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(tokens.shadowColor)
                                    )
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(cardSurface)
                                            .border(2.2.dp, subtleBorder, RoundedCornerShape(18.dp))
                                            .bouncyClick { showMediaToolbox = true }
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(RoundedCornerShape(11.dp))
                                                    .background(Color(0xFF7CD4FF))
                                                    .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(11.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Rounded.Terminal, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(20.dp))
                                            }
                                            Text(
                                                text = "TOOLBOX",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.5.sp),
                                                color = if (tokens.palette.isDark) Color(0xFF7CD4FF) else tokens.palette.inkMuted
                                            )
                                        }
                                        Text("Media & Power Lab", style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("DL-FLAC, DL-4K, QR, Net/SSL, AES & Timers", style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp), color = tokens.palette.inkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }

                            // Sleek Creative Export Lab Action Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .coachAnchor("coach_explore_creative_banner")
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFFCCFF00))
                                    .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                                    .bouncyClick { onOpenCreativeStudio("RECEIPT") }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .testTag("menu_creative_studio_banner"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF111111)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(19.dp))
                                    }
                                    Column {
                                        Text(
                                            text = "Creative Export Lab",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = tokens.displayFont,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = Color(0xFF111111),
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "Receiptify, Cassette Posters, Vinyl Cards & Lyric Art",
                                            style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp),
                                            color = Color(0xFF222222),
                                            maxLines = 2,
                                            softWrap = true,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(20.dp))
                            }
                        }
                    }

                    // 5. Studio Tools & Customization Grid
                    item {
                        Text(
                            text = "STUDIO & CUSTOMIZE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.2.sp,
                                fontSize = 10.sp
                            ),
                            color = tokens.palette.inkMuted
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
                                        .border(2.dp, subtleBorder, RoundedCornerShape(18.dp))
                                        .bouncyClick {
                                            if (tile.dest == ExploreDestination.SETTINGS) onOpenSettings()
                                            else activeDestination = tile.dest
                                        }
                                        .padding(14.dp)
                                        .testTag(tile.testTag),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(11.dp))
                                                .background(tile.accent)
                                                .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(11.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(tile.icon, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(20.dp))
                                        }
                                        Text(
                                            text = tile.badge,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 8.5.sp
                                            ),
                                            color = if (tokens.palette.isDark) tile.accent else tokens.palette.inkMuted,
                                            maxLines = 1
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = tile.title,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = tokens.displayFont,
                                                fontWeight = FontWeight.Black,
                                                lineHeight = 17.sp
                                            ),
                                            color = tokens.palette.ink,
                                            maxLines = 2,
                                            softWrap = true,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = tile.subtitle,
                                            style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp),
                                            color = tokens.palette.inkMuted,
                                            maxLines = 3,
                                            softWrap = true,
                                            overflow = TextOverflow.Ellipsis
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
                                NeoBrutalOptionPill(label = "108 Bounzy Mascots", selected = false, onClick = { showMascotVault108 = true })
                                NeoBrutalOptionPill(label = "Open Aux & Ricochet", selected = false, onClick = { showOpenAuxRicochetHub = true })
                                NeoBrutalOptionPill(label = "12-Stop Arrow Guides", selected = false, onClick = { showArrowGuides12 = true })
                                NeoBrutalOptionPill(label = "Mix-It Smart Studio", selected = false, onClick = { showMixItStudio = true })
                                NeoBrutalOptionPill(label = "Listener Profile & Streak", selected = false, onClick = { showListenerProfile = true })
                                NeoBrutalOptionPill(label = "16-Platform Sync", selected = false, onClick = { showMultiPlatformSync = true })
                                NeoBrutalOptionPill(label = "Power Command Center", selected = false, onClick = { showPowerCommandCenter = true })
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

    if (showOfflineStudioPacks) {
        com.example.orng.ui.studio.BounzeOfflineStudioPacksDialog(
            onDismiss = { showOfflineStudioPacks = false },
            onShowToast = onShowToast
        )
    }

    if (showPowerCommandCenter) {
        com.example.orng.ui.studio.BounzePowerCommandCenterDialog(
            onDismiss = { showPowerCommandCenter = false },
            onShowToast = onShowToast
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

    if (showMascotVault108) {
        com.example.orng.ui.studio.BounzeMascotEncyclopedia108Dialog(
            isPlaying = playback.isPlaying,
            bpm = 124,
            onShowToast = onShowToast,
            onDismiss = { showMascotVault108 = false }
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
    var radioLyricsBundle by remember(currentStreamUrl) { mutableStateOf(CompleteBroadcastLyricsBundle()) }
    var showRadioLyricsPanel by remember { mutableStateOf(false) }
    var isFetchingRadioLyrics by remember { mutableStateOf(false) }
    var lyricsRefreshNonce by remember(currentStreamUrl) { mutableIntStateOf(0) }
    var manualLyricsQuery by remember { mutableStateOf("") }
    var showSongDetectorModal by remember { mutableStateOf(false) }

    val inf = rememberInfiniteTransition(label = "radio_tuner_anim")
    val eqPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "radio_eq_phase"
    )
    val dialDrift by inf.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.78f,
        animationSpec = infiniteRepeatable(tween(4200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "radio_dial_drift"
    )
    val wavePhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing)),
        label = "radio_wave_phase"
    )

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
            radioLyricsBundle = CompleteBroadcastLyricsBundle()
            return@LaunchedEffect
        }
        streamHealth = BounzeOnlineService.probeStreamHealth(currentStreamUrl)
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
    val exactSongHeader = if (radioLyricsBundle.songTitle.isNotBlank()) {
        if (radioLyricsBundle.songArtist.isNotBlank()) "${radioLyricsBundle.songArtist} - ${radioLyricsBundle.songTitle}"
        else radioLyricsBundle.songTitle
    } else null
    val activeGenreLabel = genrePacks.firstOrNull { it.tag == selectedGenre }?.label?.uppercase(Locale.US) ?: "ALL"
    val radioIsTablet = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 640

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
        item {
            val isStreamActive = currentStreamUrl.startsWith("http://") || currentStreamUrl.startsWith("https://")
            val activeStationObj = stations.firstOrNull { it.streamUrl == currentStreamUrl || it.name == currentStreamTitle }
            Box(modifier = Modifier.fillMaxWidth().padding(end = 5.dp, bottom = 5.dp)) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 5.dp, y = 5.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF111111))
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF14151C))
                        .border(2.8.dp, Color(0xFF111111), RoundedCornerShape(18.dp))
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
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(if (isPlaying && isStreamActive) Color(0xFFFF4D6D) else Color(0xFF666A78))
                            )
                            Text(
                                text = "WORLD FM TUNER",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.8.sp
                                ),
                                color = Color(0xFFCCFF00)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (isStreamActive && currentStreamUrl.isNotBlank()) {
                                OrngPillBadge(
                                    text = if (dvrState.isRecording) "STOP DVR (${dvrState.savedFilesCount})" else "REC DVR",
                                    bgColor = if (dvrState.isRecording) Color(0xFFFF4D6D) else Color(0xFFCCFF00),
                                    contentColor = if (dvrState.isRecording) Color.White else Color(0xFF111111),
                                    useMono = true,
                                    modifier = Modifier.clickable {
                                        if (dvrState.isRecording) {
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
                                )
                            }
                            streamHealth?.takeIf { it.isReachable }?.let { health ->
                                OrngPillBadge(
                                    text = "${health.latencyMs}MS${if (health.icyBitrateKbps > 0) " | ${health.icyBitrateKbps}K" else ""}",
                                    bgColor = Color(0xFF7CD4FF),
                                    contentColor = Color(0xFF111111),
                                    useMono = true
                                )
                            }
                            OrngPillBadge(
                                text = if (isPlaying && isStreamActive) "ON AIR" else "GLOBAL FM",
                                bgColor = if (isPlaying && isStreamActive) Color(0xFFFF4D6D) else Color(0xFF282B36),
                                contentColor = Color.White,
                                useMono = true
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF1E202C))
                                .border(2.dp, Color(0xFFCCFF00), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            val activeLogo = activeStationObj?.faviconUrl
                            if (!activeLogo.isNullOrBlank()) {
                                AsyncImage(
                                    model = activeLogo,
                                    contentDescription = currentStreamTitle,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(Icons.Rounded.Radio, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(22.dp))
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (isStreamActive && currentStreamTitle.isNotBlank()) currentStreamTitle else "GLOBAL RADIO DIRECTORY",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.fillMaxWidth().bounzeMarquee()
                            )
                            Text(
                                text = exactSongHeader?.let { "NOW AIRING: $it" }
                                    ?: if (isStreamActive) "CONNECTED | TAP DETECT SONG FOR EXACT ID"
                                    else "${selectedCountry.name.uppercase(Locale.US)} | LIVE BROADCASTS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color(0xFFCCFF00),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.fillMaxWidth().bounzeMarquee()
                            )
                        }

                        if (isStreamActive) {
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF232635))
                                        .clickable { switchStationByDelta(-1) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous Station", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFFCCFF00))
                                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                        .bouncyClick { onTogglePlay() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = "Play or Pause Live Radio",
                                        tint = Color(0xFF111111),
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF232635))
                                        .clickable { switchStationByDelta(1) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next Station", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    // 6-Slot Hardware Radio Preset Bank (Tap to Tune | Long-Press to Store Current Station)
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
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = "HARDWARE PRESET BANK (TAP TUNE | HOLD TO SAVE)",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 8.5.sp
                            ),
                            color = Color(0xFF94A3B8)
                        )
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
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            when {
                                                isCurrentPreset -> Color(0xFFCCFF00)
                                                pUrl.isNotBlank() -> Color(0xFF232638)
                                                else -> Color(0xFF171923)
                                            }
                                        )
                                        .border(
                                            1.8.dp,
                                            if (isCurrentPreset) Color(0xFF111111) else Color(0xFF475569),
                                            RoundedCornerShape(8.dp)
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
                                            text = "$slotNum",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = if (isCurrentPreset) Color(0xFF111111) else Color(0xFFCCFF00)
                                        )
                                        Text(
                                            text = if (pName.isNotBlank()) pName.take(4).uppercase(Locale.US) else "---",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 7.5.sp
                                            ),
                                            color = if (isCurrentPreset) Color(0xFF282433) else Color(0xFF94A3B8),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BrutalMechanicalButton(
                            onClick = { showSongDetectorModal = true },
                            containerColor = Color(0xFFCCFF00),
                            shadowOffset = 2.dp,
                            cornerRadius = 10.dp,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                Text(
                                    text = "DETECT SONG",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                                    color = Color(0xFF111111),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        BrutalMechanicalButton(
                            onClick = { showRadioLyricsPanel = !showRadioLyricsPanel },
                            containerColor = if (hasCompleteLyrics || showRadioLyricsPanel) Color(0xFF7CD4FF) else Color(0xFF282B38),
                            shadowOffset = 2.dp,
                            cornerRadius = 10.dp,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(
                                    Icons.Rounded.Lyrics,
                                    contentDescription = null,
                                    tint = if (hasCompleteLyrics || showRadioLyricsPanel) Color(0xFF111111) else Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isFetchingRadioLyrics) "SYNCING..." else if (hasCompleteLyrics) "3-LINE LYRICS" else "LYRICS",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                                    color = if (hasCompleteLyrics || showRadioLyricsPanel) Color(0xFF111111) else Color.White,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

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
                                    .background(Color(0xFF0D0E14))
                                    .border(1.6.dp, Color(0xFF3E4255), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    if (manualLyricsQuery.isEmpty()) {
                                        Text(
                                            text = "Search lyrics manually (Artist - Title)...",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF8C92A8),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = manualLyricsQuery,
                                        onValueChange = { manualLyricsQuery = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.labelMedium.copy(
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        cursorBrush = SolidColor(Color(0xFFCCFF00)),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                        keyboardActions = KeyboardActions(onSearch = { searchManualSongLyrics(manualLyricsQuery) }),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(Color(0xFFFFD84D))
                                        .clickable { searchManualSongLyrics(manualLyricsQuery) }
                                        .padding(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "FIND",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 9.sp
                                        ),
                                        color = Color(0xFF111111)
                                    )
                                }
                            }
                        }
                    }

                    val liveLevel = ((telemetry.leftVu + telemetry.rightVu) * 0.5f).coerceIn(0f, 1f)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0A0B0F))
                            .border(2.dp, Color(0xFFCCFF00), RoundedCornerShape(10.dp))
                    ) {
                        val ticks = 32
                        for (i in 1 until ticks) {
                            val x = (i.toFloat() / ticks) * size.width
                            val major = i % 4 == 0
                            val h = if (major) size.height * 0.46f else size.height * 0.22f
                            drawLine(
                                color = if (major) Color(0xFFFFFBF0) else Color(0x55FFFBF0),
                                start = Offset(x, size.height - h - 5f),
                                end = Offset(x, size.height - 5f),
                                strokeWidth = if (major) 2.6f else 1.5f,
                                cap = StrokeCap.Round
                            )
                        }

                        if (isPlaying && isStreamActive) {
                            val bars = 24
                            val step = size.width / bars
                            for (b in 0 until bars) {
                                val energy = ((sin(wavePhase + b * 0.55f) + 1f) * 0.5f) * (0.25f + liveLevel * 0.72f)
                                val bh = (size.height * 0.44f * energy).coerceAtLeast(3f)
                                drawRoundRect(
                                    color = Color(0x44CCFF00),
                                    topLeft = Offset(b * step + 2f, 4f),
                                    size = Size((step - 4f).coerceAtLeast(2f), bh),
                                    cornerRadius = CornerRadius(2f, 2f)
                                )
                            }
                        }

                        val needleFrac = if (isPlaying && isStreamActive) {
                            (0.5f + (telemetry.rightVu - telemetry.leftVu) * 0.35f).coerceIn(0.12f, 0.88f)
                        } else {
                            dialDrift
                        }
                        val nx = needleFrac * size.width
                        drawLine(Color(0x55FF4D6D), Offset(nx, 4f), Offset(nx, size.height - 4f), strokeWidth = 12f)
                        drawLine(Color(0xFFFF4D6D), Offset(nx, 4f), Offset(nx, size.height - 4f), strokeWidth = 4f, cap = StrokeCap.Round)
                        drawCircle(Color(0xFFCCFF00), radius = 5.dp.toPx(), center = Offset(nx, 10.dp.toPx()))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BrutalMechanicalButton(
                            onClick = { showCountryPicker = true },
                            containerColor = Color(0xFF7CD4FF),
                            shadowOffset = 2.dp,
                            cornerRadius = 11.dp,
                            modifier = Modifier.height(44.dp),
                            contentPadding = PaddingValues(horizontal = 9.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.Public, contentDescription = "Country", tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                Text(
                                    text = selectedCountry.code,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = Color(0xFF111111)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(11.dp))
                                .background(Color(0xFFFFFBF0))
                                .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(11.dp))
                                .padding(horizontal = 10.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(17.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF666670),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = Color(0xFF111111),
                                        fontWeight = FontWeight.Black
                                    ),
                                    cursorBrush = SolidColor(Color(0xFF111111)),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(onSearch = { loadStations(selectedGenre, searchQuery, selectedCountry.code) }),
                                    modifier = Modifier.fillMaxWidth().testTag("radio_search_input")
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Clear",
                                    tint = Color(0xFF111111),
                                    modifier = Modifier.size(16.dp).clickable {
                                        searchQuery = ""
                                        loadStations(selectedGenre, "", selectedCountry.code)
                                    }
                                )
                            }
                        }

                        BrutalMechanicalButton(
                            onClick = { showFavoritesOnly = !showFavoritesOnly },
                            containerColor = if (showFavoritesOnly) Color(0xFFFF4D6D) else Color(0xFF282B38),
                            shadowOffset = 2.dp,
                            cornerRadius = 11.dp,
                            modifier = Modifier.size(44.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(
                                imageVector = if (showFavoritesOnly) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favorite Stations",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        BrutalMechanicalButton(
                            onClick = {
                                val pick = filteredStations.randomOrNull()
                                if (pick != null) {
                                    tuneStation(pick)
                                } else {
                                    loadStations(selectedGenre, "", selectedCountry.code)
                                }
                            },
                            containerColor = Color(0xFFFF9DE2),
                            shadowOffset = 2.dp,
                            cornerRadius = 11.dp,
                            modifier = Modifier.size(44.dp).testTag("radio_random_btn"),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = "Random Station", tint = Color(0xFF111111), modifier = Modifier.size(19.dp))
                        }
                    }

                    // Compact Expandable Filter Drawer Toggle (stations stay immediately visible!)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (showRadioFilters) Color(0xFFCCFF00) else Color(0xFF232531))
                            .border(1.8.dp, if (showRadioFilters) Color(0xFF111111) else Color(0xFF3E4255), RoundedCornerShape(10.dp))
                            .bouncyClick { showRadioFilters = !showRadioFilters }
                            .padding(horizontal = 11.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = if (showRadioFilters) Color(0xFF111111) else Color(0xFFCCFF00),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "GENRES & STREAM URL | $activeGenreLabel",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.sp
                                ),
                                color = if (showRadioFilters) Color(0xFF111111) else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = if (showRadioFilters) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Toggle Filters",
                            tint = if (showRadioFilters) Color(0xFF111111) else Color.White,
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
                                        .background(Color(0xFFFFD84D))
                                        .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                        .bouncyClick {
                                            loadTopVotedStations()
                                            showRadioFilters = false
                                        }
                                        .padding(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(12.dp))
                                        Text(
                                            text = "TOP VOTED",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.5.sp),
                                            color = Color(0xFF111111)
                                        )
                                    }
                                }
                                listOf(0 to "ALL BITRATES", 128 to "128K+ HQ", 192 to "192K+ HI-FI").forEach { (kbps, label) ->
                                    val sel = minBitrateFilter == kbps
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (sel) Color(0xFFCCFF00) else Color(0xFF232531))
                                            .border(1.4.dp, if (sel) Color(0xFF111111) else Color(0xFF3E4255), RoundedCornerShape(8.dp))
                                            .bouncyClick { minBitrateFilter = kbps }
                                            .padding(horizontal = 9.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.5.sp),
                                            color = if (sel) Color(0xFF111111) else Color.White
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
                                    val packCol = Color(pack.accentHex)
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(if (active) packCol else Color(0xFF232531))
                                            .border(
                                                width = if (active) 2.2.dp else 1.4.dp,
                                                color = if (active) Color(0xFF111111) else Color(0xFF3E4255),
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
                                            color = if (active) Color(0xFF111111) else Color.White,
                                            maxLines = 1,
                                            softWrap = false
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
                                        .background(Color(0xFF0D0E14))
                                        .border(1.6.dp, Color(0xFF3E4255), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp, vertical = 9.dp)
                                ) {
                                    if (customStreamUrl.isEmpty()) {
                                        Text(
                                            text = "Paste .mp3 / .aac / .m3u8 stream URL...",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF8C92A8),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = customStreamUrl,
                                        onValueChange = { customStreamUrl = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodySmall.copy(
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        cursorBrush = SolidColor(Color(0xFFCCFF00)),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                BrutalMechanicalButton(
                                    onClick = {
                                        val url = customStreamUrl.trim()
                                        if (url.startsWith("http://") || url.startsWith("https://")) {
                                            onPlayRadioStream("Custom Stream", url, "Live Stream")
                                            showRadioFilters = false
                                        } else {
                                            onShowToast("Enter a valid http:// or https:// audio stream URL")
                                        }
                                    },
                                    containerColor = Color(0xFFFFD84D),
                                    shadowOffset = 2.dp,
                                    cornerRadius = 10.dp,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    Text(
                                        text = "TUNE",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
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

        if (recentStations.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(14.dp))
                        Text(
                            text = "RECENTLY TUNED",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                            color = tokens.palette.inkMuted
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
                                    .background(if (isNow) Color(0xFFCCFF00) else tokens.palette.surface)
                                    .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                    .bouncyClick { tuneStation(st) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = st.name,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                    color = if (isNow) Color(0xFF111111) else tokens.palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isLoading) {
            item {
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
            item {
                OrngCard(containerColor = tokens.palette.surface) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (showFavoritesOnly) "NO FAVORITE STATIONS YET" else "NO STATIONS FOUND",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = tokens.palette.ink
                        )
                        Text(
                            text = if (showFavoritesOnly) "Tap the heart on any station to save it here."
                            else "Try another country, genre, or paste a direct stream URL in Filters.",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.palette.inkMuted
                        )
                        BrutalMechanicalButton(
                            onClick = {
                                showFavoritesOnly = false
                                minBitrateFilter = 0
                                loadStations(selectedGenre, searchQuery, selectedCountry.code)
                            },
                            containerColor = Color(0xFFCCFF00),
                            shadowOffset = 2.dp,
                            cornerRadius = 8.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(14.dp))
                                Text(
                                    "RELOAD",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = Color(0xFF111111)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            itemsIndexed(displayedStations, key = { idx, it -> "rad_${idx}_${it.id}_${it.streamUrl.hashCode()}" }) { _, station ->
                val isActive = currentStreamUrl == station.streamUrl || currentStreamTitle == station.name
                val isFav = favoriteStationIds.contains(station.id)
                Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 4.dp, y = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(tokens.shadowColor)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isActive) Color(0xFFCCFF00) else tokens.palette.surface)
                            .border(if (isActive) 2.6.dp else 2.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                            .bouncyClick { tuneStation(station) }
                            .padding(horizontal = 11.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(Color(0xFF14151C))
                                .border(2.dp, Color(0xFF111111), RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!station.faviconUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = station.faviconUrl,
                                    contentDescription = station.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Radio,
                                    contentDescription = null,
                                    tint = Color(0xFFCCFF00),
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            if (isActive && isPlaying) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color(0xAA111111)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.size(22.dp)) {
                                        val barW = size.width / 5f
                                        for (b in 0 until 4) {
                                            val hFrac = (0.3f + 0.7f * abs(sin(eqPhase * PI + b * 0.9))).toFloat()
                                            val h = size.height * hFrac
                                            drawRoundRect(
                                                color = Color(0xFFCCFF00),
                                                topLeft = Offset(b * (barW * 1.25f), size.height - h),
                                                size = Size(barW, h),
                                                cornerRadius = CornerRadius(2f, 2f)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = station.name,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = if (isActive) Color(0xFF111111) else tokens.palette.ink,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${station.country} | ${station.genre.uppercase(Locale.US)} | ${station.codec} ${station.bitrateKbps}K",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                color = if (isActive) Color(0xFF282433) else tokens.palette.inkMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Icon(
                            imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isFav) Color(0xFFFF4D6D) else if (isActive) Color(0xFF111111) else tokens.palette.inkMuted,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable {
                                    favoriteStationIds = if (isFav) favoriteStationIds - station.id else favoriteStationIds + station.id
                                }
                        )

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isActive) Color(0xFFFF4D6D) else Color(0xFF111111))
                                .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = if (isActive) "ON AIR" else "TUNE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.5.sp
                                ),
                                color = if (isActive) Color.White else Color(0xFFCCFF00),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            if (visibleCount < filteredStations.size || (!showFavoritesOnly && !remoteExhausted)) {
                item {
                    BrutalMechanicalButton(
                        onClick = {
                            if (visibleCount < filteredStations.size) {
                                visibleCount += 80
                            } else {
                                loadMoreRemoteStations()
                            }
                        },
                        containerColor = Color(0xFFCCFF00),
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Text(
                            text = if (isLoadingMore) "LOADING MORE STATIONS..." else "LOAD MORE STATIONS",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = tokens.monoFont,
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
        activeChannel?.let { ch ->
            item(key = "active_tv_${ch.id}") {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(modifier = Modifier.widthIn(max = 1160.dp).fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 4.dp, y = 4.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF111111))
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF12131C))
                            .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(18.dp))
                    ) {
                        sharedLiveTvStage(
                            ch,
                            false,
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = ch.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.fillMaxWidth().bounzeMarquee()
                                )
                                val healthTag = activeChannelHealth?.let { h ->
                                    if (h.isReachable) " | ${h.latencyMs}MS OK" else " | TRY NEXT CH"
                                }.orEmpty()
                                Text(
                                    text = "${ch.countryCode} | ${ch.category.uppercase(Locale.US)}$healthTag",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                    color = Color(0xFFCCFF00),
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.fillMaxWidth().bounzeMarquee()
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(Color(0xFF232635))
                                        .clickable { switchChannelByDelta(-1) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous Channel", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(Color(0xFF232635))
                                        .clickable { switchChannelByDelta(1) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next Channel", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(Color(0xFF7CD4FF))
                                        .clickable {
                                            NativePictureInPictureHelper.enterNativePiP(tvHostActivity, 16, 9)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "Picture-in-Picture", tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFCCFF00))
                                        .clickable { showSongDetectorModal = true }
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Rounded.GraphicEq, contentDescription = "Detect Song", tint = Color(0xFF111111), modifier = Modifier.size(14.dp))
                                        Text("ID SONG", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp), color = Color(0xFF111111))
                                    }
                                }
                            }
                        }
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

        // Compact Live TV Header | channels are immediately visible right below
        item {
            Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 4.dp, y = 4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF111111))
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF14151D))
                        .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.LiveTv, contentDescription = null, tint = Color(0xFFFF6B9D), modifier = Modifier.size(20.dp))
                            Text(
                                text = "WORLDWIDE LIVE TV",
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                color = Color.White
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OrngPillBadge(
                                text = "${filteredChannels.size} CH",
                                bgColor = Color(0xFF7CD4FF),
                                contentColor = Color(0xFF111111),
                                useMono = true
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BrutalMechanicalButton(
                            onClick = { showCountryPicker = true },
                            containerColor = Color(0xFF7CD4FF),
                            shadowOffset = 2.dp,
                            cornerRadius = 10.dp,
                            modifier = Modifier.height(42.dp),
                            contentPadding = PaddingValues(horizontal = 9.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.Public, contentDescription = "Country", tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                                Text(
                                    text = selectedCountry.code,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = Color(0xFF111111)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFFFFBF0))
                                .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(17.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (searchQuery.isEmpty()) {
                                    Text("Search", style = MaterialTheme.typography.bodySmall, color = Color(0xFF666670), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFF111111), fontWeight = FontWeight.Black),
                                    cursorBrush = SolidColor(Color(0xFF111111)),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = Color(0xFF111111), modifier = Modifier.size(16.dp).clickable { searchQuery = "" })
                            }
                        }

                        BrutalMechanicalButton(
                            onClick = { showFavoritesOnly = !showFavoritesOnly },
                            containerColor = if (showFavoritesOnly) Color(0xFFFF4D6D) else Color(0xFF282B38),
                            shadowOffset = 2.dp,
                            cornerRadius = 10.dp,
                            modifier = Modifier.size(42.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(
                                imageVector = if (showFavoritesOnly) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favorite Channels",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        BrutalMechanicalButton(
                            onClick = {
                                val pick = filteredChannels.randomOrNull()
                                if (pick != null) watchChannel(pick)
                            },
                            containerColor = Color(0xFFFF9DE2),
                            shadowOffset = 2.dp,
                            cornerRadius = 10.dp,
                            modifier = Modifier.size(42.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = "Random Channel", tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                        }
                    }

                    // Expandable Categories & Custom Stream URL Toggle (collapsed by default)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (showTvFilters) Color(0xFFFF6B9D) else Color(0xFF232531))
                            .border(1.8.dp, if (showTvFilters) Color(0xFF111111) else Color(0xFF3E4255), RoundedCornerShape(10.dp))
                            .bouncyClick { showTvFilters = !showTvFilters }
                            .padding(horizontal = 11.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = if (showTvFilters) Color(0xFF111111) else Color(0xFFFF6B9D),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "CATEGORIES & URL | $activeCategoryLabel",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.sp
                                ),
                                color = if (showTvFilters) Color(0xFF111111) else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = if (showTvFilters) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Toggle Categories",
                            tint = if (showTvFilters) Color(0xFF111111) else Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    AnimatedVisibility(
                        visible = showTvFilters,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                categories.forEach { (id, label) ->
                                    val active = selectedCategory == id
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(if (active) Color(0xFFFF6B9D) else Color(0xFF232531))
                                            .border(
                                                width = if (active) 2.2.dp else 1.4.dp,
                                                color = if (active) Color(0xFF111111) else Color(0xFF3E4255),
                                                shape = RoundedCornerShape(9.dp)
                                            )
                                            .bouncyClick {
                                                showFavoritesOnly = false
                                                selectedCategory = id
                                                showTvFilters = false
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = label.uppercase(Locale.US),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 9.sp
                                            ),
                                            color = if (active) Color(0xFF111111) else Color.White,
                                            maxLines = 1,
                                            softWrap = false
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
                                        .background(Color(0xFF0D0E14))
                                        .border(1.6.dp, Color(0xFF3E4255), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp, vertical = 9.dp)
                                ) {
                                    if (customM3uUrl.isEmpty()) {
                                        Text(
                                            text = "Paste .m3u playlist or .m3u8 TV stream URL...",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF8C92A8),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = customM3uUrl,
                                        onValueChange = { customM3uUrl = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodySmall.copy(
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        cursorBrush = SolidColor(Color(0xFFFF6B9D)),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                BrutalMechanicalButton(
                                    onClick = { loadCustomM3uOrStream(customM3uUrl) },
                                    containerColor = Color(0xFFFF6B9D),
                                    shadowOffset = 2.dp,
                                    cornerRadius = 10.dp,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    Text(
                                        text = "LOAD",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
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

        if (recentChannels.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(14.dp))
                        Text(
                            text = "RECENTLY WATCHED",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                            color = tokens.palette.inkMuted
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
                                    .background(if (isNow) Color(0xFFCCFF00) else tokens.palette.surface)
                                    .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                    .bouncyClick { watchChannel(ch) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = ch.name,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                    color = if (isNow) Color(0xFF111111) else tokens.palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isLoading) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                    BounzeMascotLoader(
                        label = "LOADING LIVE TV...",
                        subLabel = "Loading Live TV channels"
                    )
                }
            }
        } else if (displayedChannels.isEmpty()) {
            item {
                OrngCard(containerColor = tokens.palette.surface) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (showFavoritesOnly) "NO FAVORITE CHANNELS YET" else "NO MATCHING CHANNELS",
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                            color = tokens.palette.ink
                        )
                        Text(
                            text = "Tap reset below to browse all worldwide channels.",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.palette.inkMuted
                        )
                        BrutalMechanicalButton(
                            onClick = {
                                showFavoritesOnly = false
/* removed httpsOnlyVerified toggle */
                                searchQuery = ""
                                selectedCountry = RadioCountryOption("ALL", "Worldwide")
                                selectedCategory = "all"
                            },
                            containerColor = Color(0xFFCCFF00),
                            shadowOffset = 2.dp,
                            cornerRadius = 8.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("SHOW ALL WORLDWIDE", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                        }
                    }
                }
            }
        } else {
            itemsIndexed(displayedChannels, key = { idx, it -> "tv_${idx}_${it.id}_${it.streamUrl.hashCode()}" }) { _, ch ->
                val isSelected = activeChannel?.streamUrl == ch.streamUrl
                val isFav = favoriteChannelIds.contains(ch.id)

                Box(modifier = Modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp)) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 3.dp, y = 3.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(tokens.shadowColor)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) Color(0xFFCCFF00) else tokens.palette.surface)
                            .border(if (isSelected) 2.4.dp else 1.8.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                            .bouncyClick { watchChannel(ch) }
                            .padding(horizontal = 11.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(Color(0xFF14151C))
                                .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!ch.logoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = ch.logoUrl,
                                    contentDescription = ch.name,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize().padding(4.dp)
                                )
                            } else {
                                Icon(Icons.Rounded.LiveTv, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(22.dp))
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = ch.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                                color = if (isSelected) Color(0xFF111111) else tokens.palette.ink,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${ch.countryCode} | ${ch.category.uppercase(Locale.US)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                                color = if (isSelected) Color(0xFF282433) else tokens.palette.inkMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Icon(
                            imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite Channel",
                            tint = if (isFav) Color(0xFFFF4D6D) else if (isSelected) Color(0xFF111111) else tokens.palette.inkMuted,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable {
                                    favoriteChannelIds = if (isFav) favoriteChannelIds - ch.id else favoriteChannelIds + ch.id
                                }
                        )

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) Color(0xFFFF4D6D) else Color(0xFF111111))
                                .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = if (isSelected) "LIVE" else "WATCH",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                                color = if (isSelected) Color.White else Color(0xFFCCFF00),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            if (visibleCount < filteredChannels.size) {
                item {
                    BrutalMechanicalButton(
                        onClick = { visibleCount += 200 },
                        containerColor = Color(0xFFCCFF00),
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Text(
                            text = "LOAD MORE CHANNELS",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = tokens.monoFont,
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
