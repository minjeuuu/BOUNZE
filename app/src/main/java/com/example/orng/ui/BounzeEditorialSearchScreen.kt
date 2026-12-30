package com.example.orng.ui
import androidx.compose.foundation.layout.statusBars

import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.auth.GoogleAccountSnapshot
import com.example.orng.data.LyricsEntity
import com.example.orng.data.PlaylistEntity
import com.example.orng.data.PlaylistTrackCrossRef
import com.example.orng.data.TrackEntity
import com.example.orng.data.TrackSanitizer
import com.example.orng.online.BounzeArtistClickLock
import com.example.orng.online.DownloadTaskProgress
import com.example.orng.online.OfflineDownloadItem
import com.example.orng.online.OfflineMediaDownloader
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale

private val SearchBounzeLime = Color(0xFFCCFF00)
private val SearchBounzeSky = Color(0xFF7CD4FF)
private val SearchBounzePink = Color(0xFFFF9DE2)
private val SearchBounzeInkDark = Color(0xFF111114)

private enum class EditorialSearchFilter(val label: String) {
    TOP("Top Results"),
    SONGS("Songs"),
    ARTISTS("Artists"),
    ALBUMS("Albums"),
    VIDEOS("Videos"),
    LIBRARY("Library"),
    LYRICS("Lyrics")
}

private data class EditorialBrowseCategory(
    val title: String,
    val query: String,
    val subtitle: String,
    val startColor: Color,
    val endColor: Color,
    val motifStyle: Int
)

private val editorialBrowseCategories = listOf(
    EditorialBrowseCategory("Pop", "pop hits 2026", "Chart & New", Color(0xFFE91E63), Color(0xFF7B1FA2), 0),
    EditorialBrowseCategory("K-Pop", "kpop official audio", "Seoul Essentials", Color(0xFF00B4D8), Color(0xFF3A0CA3), 1),
    EditorialBrowseCategory("C-Pop", "cpop mandopop official", "Mandopop & Groups", Color(0xFFFF4D6D), Color(0xFFC9184A), 2),
    EditorialBrowseCategory("J-Pop", "jpop official audio", "Tokyo Sound", Color(0xFFFF7B00), Color(0xFFD00000), 3),
    EditorialBrowseCategory("Eurovision", "eurovision song contest", "ESC & JESC", Color(0xFF4361EE), Color(0xFF7209B7), 0),
    EditorialBrowseCategory("Feel Good", "feel good upbeat pop", "Bright Energy", Color(0xFFF77F00), Color(0xFFE63946), 1),
    EditorialBrowseCategory("Chill & Focus", "chill lo-fi acoustic focus", "Study & Calm", Color(0xFF2A9D8F), Color(0xFF1D3557), 2),
    EditorialBrowseCategory("Late Night", "late night r&b synth pop", "After Hours", Color(0xFF5A189A), Color(0xFF240046), 3),
    EditorialBrowseCategory("Workout", "high energy workout pop", "High Tempo", Color(0xFF06D6A0), Color(0xFF118AB2), 0),
    EditorialBrowseCategory("Throwback", "classic 80s 90s 2000s pop", "Timeless Hits", Color(0xFFD90429), Color(0xFF2B2D42), 1),
    EditorialBrowseCategory("Acoustic", "acoustic unplugged sessions", "Stripped Back", Color(0xFFBC6C25), Color(0xFF606C38), 2),
    EditorialBrowseCategory("Indie & Rock", "indie pop rock essentials", "Alt & Synth", Color(0xFF4895EF), Color(0xFF3F37C9), 3)
)

private fun cleanEditorialSubtitle(artist: String, album: String, title: String): String {
    val cleanArtist = artist.replace(" - Topic", "", ignoreCase = true).trim()
    val rawAlbum = album.trim()
    val isPlaceholder = rawAlbum.isBlank() ||
        rawAlbum.equals("Official Audio", ignoreCase = true) ||
        rawAlbum.equals("Official Music Video", ignoreCase = true) ||
        rawAlbum.equals("Music Video", ignoreCase = true) ||
        rawAlbum.equals("Top Song", ignoreCase = true) ||
        rawAlbum.equals("YouTube Music", ignoreCase = true) ||
        rawAlbum.equals("Up Next", ignoreCase = true) ||
        rawAlbum.equals(title, ignoreCase = true) ||
        rawAlbum.equals(cleanArtist, ignoreCase = true)
    return listOfNotNull(
        cleanArtist.takeIf { it.isNotBlank() },
        rawAlbum.takeIf { !isPlaceholder }
    ).joinToString(" \u2022 ")
}

private fun formatSearchDurationSec(sec: Long): String {
    if (sec <= 0L) return ""
    val m = sec / 60L
    val s = sec % 60L
    return if (s < 10L) "$m:0$s" else "$m:$s"
}

private fun normSearchKey(raw: String): String =
    raw.lowercase(Locale.ROOT).replace(Regex("[^\\p{L}\\p{N}]+"), "")

private fun rankArtistsForEditorialSearch(artists: List<YtArtistItem>, query: String): List<YtArtistItem> {
    val qKey = normSearchKey(query)
    if (qKey.isBlank()) return artists
    return artists.sortedByDescending { a ->
        val aKey = normSearchKey(a.name)
        when {
            aKey == qKey -> 100
            aKey.startsWith(qKey) || qKey.startsWith(aKey) -> 75
            aKey.contains(qKey) -> 55
            else -> 10
        } + if (a.thumbnailUrl.startsWith("http")) 5 else 0
    }
}

private fun rankAlbumsForEditorialSearch(albums: List<YtAlbumItem>, query: String): List<YtAlbumItem> {
    val qKey = normSearchKey(query)
    if (qKey.isBlank()) return albums
    return albums.sortedByDescending { alb ->
        val tKey = normSearchKey(alb.title)
        val aKey = normSearchKey(alb.artist)
        var s = 0
        if (tKey == qKey) s += 95
        else if (tKey.contains(qKey)) s += 60
        if (aKey == qKey) s += 80
        else if (aKey.contains(qKey)) s += 45
        if (alb.thumbnailUrl.startsWith("http")) s += 8
        s
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun BounzePerfectedSearchTabScreen(
    tracks: List<TrackEntity>,
    lyrics: List<LyricsEntity>,
    playlists: List<PlaylistEntity>,
    playlistRefs: List<PlaylistTrackCrossRef>,
    currentTrackId: String?,
    companionBuddyId: String = "rubber_cloud",
    googleAccount: GoogleAccountSnapshot = GoogleAccountSnapshot(),
    offlineDownloads: List<OfflineDownloadItem> = emptyList(),
    activeDownloads: Map<String, DownloadTaskProgress> = emptyMap(),
    recentSearchesJson: String = "[]",
    onSaveRecentSearches: (String) -> Unit = {},
    onPlayTrack: (TrackEntity, List<TrackEntity>?) -> Unit,
    onPlayNext: (TrackEntity) -> Unit,
    onAddToQueue: (TrackEntity) -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit,
    onEditTags: (TrackEntity) -> Unit,
    onPickFiles: () -> Unit,
    onSignInGoogle: () -> Unit = {},
    onPlayYouTubeAudio: (YtMusicItem) -> Unit = {},
    onWatchYouTubeVideo: (YtMusicItem) -> Unit = {},
    onSaveYouTubeTrack: (YtMusicItem) -> Unit = {},
    onDownloadYouTubeMedia: (YtMusicItem, Boolean) -> Unit = { _, _ -> },
    onOpenSongDetector: () -> Unit = {},
    onOpenNowPlaying: () -> Unit = {}
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val view = LocalView.current
    val clipboard = LocalClipboardManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val isTablet = screenWidthDp >= 720

    val cleanTracks = remember(tracks) { TrackSanitizer.filterCleanTracks(tracks) }

    var query by remember { mutableStateOf("") }
    var searchScope by remember { mutableStateOf("YOUTUBE") } // YOUTUBE, LIBRARY, PLATFORMS
    var activeFilter by remember { mutableStateOf(EditorialSearchFilter.TOP) }

    var onlineResults by remember { mutableStateOf<List<YtMusicItem>>(emptyList()) }
    var onlineAlbums by remember { mutableStateOf<List<YtAlbumItem>>(emptyList()) }
    var onlineArtists by remember { mutableStateOf<List<YtArtistItem>>(emptyList()) }
    var onlinePlaylistTitle by remember { mutableStateOf<String?>(null) }
    var onlineLoading by remember { mutableStateOf(false) }

    var isVoiceListening by remember { mutableStateOf(false) }
    var longPressedOnlineItem by remember { mutableStateOf<YtMusicItem?>(null) }
    var longPressedLocalTrack by remember { mutableStateOf<TrackEntity?>(null) }
    var activeOnlineAlbum by remember { mutableStateOf<YtAlbumItem?>(null) }
    var activeOnlineArtist by remember { mutableStateOf<YtArtistItem?>(null) }
    var albumReturnArtist by remember { mutableStateOf<YtArtistItem?>(null) }
    var resolvingNavigationLabel by remember { mutableStateOf<String?>(null) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    val speechRecognizer = remember(context) {
        runCatching {
            if (SpeechRecognizer.isRecognitionAvailable(context)) {
                SpeechRecognizer.createSpeechRecognizer(context)
            } else null
        }.getOrNull()
    }

    DisposableEffect(speechRecognizer) {
        onDispose {
            runCatching {
                speechRecognizer?.stopListening()
                speechRecognizer?.destroy()
            }
        }
    }

    LaunchedEffect(statusBanner) {
        if (statusBanner != null) {
            delay(2_200L)
            statusBanner = null
        }
    }

    BackHandler(enabled = activeOnlineAlbum != null || activeOnlineArtist != null || isVoiceListening) {
        when {
            isVoiceListening -> {
                isVoiceListening = false
                runCatching { speechRecognizer?.stopListening() }
            }
            activeOnlineAlbum != null -> {
                activeOnlineAlbum = null
                if (albumReturnArtist != null) {
                    activeOnlineArtist = albumReturnArtist
                    albumReturnArtist = null
                }
            }
            activeOnlineArtist != null -> {
                activeOnlineArtist = null
            }
        }
    }

    val recentSearches = remember(recentSearchesJson) {
        runCatching { Json.decodeFromString<List<String>>(recentSearchesJson) }.getOrDefault(emptyList())
    }

    val downloadedAudioIds = remember(offlineDownloads) {
        offlineDownloads.filter { !it.isVideo }.map { it.videoId }.toSet()
    }
    val downloadedVideoIds = remember(offlineDownloads) {
        offlineDownloads.filter { it.isVideo }.map { it.videoId }.toSet()
    }

    val topPlayedLocal = remember(cleanTracks) {
        cleanTracks
            .filter { it.playCount > 0 || it.isFavorite }
            .sortedByDescending { it.playCount * 10 + if (it.isFavorite) 25 else 0 }
            .take(12)
    }

    val topLocalGenres = remember(cleanTracks) {
        cleanTracks
            .map { it.genre.trim() }
            .filter { it.isNotBlank() && !it.equals("Unknown", ignoreCase = true) }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(8)
            .map { it.key }
    }

    val detectedDirectVideoId = remember(query) { YouTubeMusicService.extractYouTubeVideoId(query) }
    val detectedPlaylistId = remember(query) { YouTubeMusicService.extractPlaylistId(query) }

    fun recordRecent(term: String) {
        val clean = term.trim()
        if (clean.length < 2) return
        val updated = (listOf(clean) + recentSearches.filterNot { it.equals(clean, ignoreCase = true) }).take(12)
        onSaveRecentSearches(Json.encodeToString(updated))
    }

    fun removeRecent(term: String) {
        val updated = recentSearches.filterNot { it.equals(term, ignoreCase = true) }
        onSaveRecentSearches(Json.encodeToString(updated))
    }

    fun findActiveDownloadTask(videoId: String): DownloadTaskProgress? {
        return activeDownloads[OfflineMediaDownloader.taskKeyFor(videoId, true)]
            ?: activeDownloads[OfflineMediaDownloader.taskKeyFor(videoId, false)]
            ?: activeDownloads[videoId]
    }

    fun openArtistProfile(artist: YtArtistItem) {
        BounzeArtistClickLock.recordArtistTap(artist.name, artist.browseId, artist.thumbnailUrl)
        albumReturnArtist = null
        activeOnlineAlbum = null
        activeOnlineArtist = artist
    }

    fun openAlbumForTrack(track: YtMusicItem) {
        scope.launch {
            resolvingNavigationLabel = "Opening album..."
            val album = runCatching { YouTubeCatalogService.resolveAlbumForTrack(track) }.getOrNull()
            resolvingNavigationLabel = null
            if (album != null) {
                albumReturnArtist = activeOnlineArtist
                activeOnlineArtist = null
                activeOnlineAlbum = album
            } else {
                statusBanner = "Album details unavailable"
            }
        }
    }

    fun openArtistForTrack(track: YtMusicItem) {
        scope.launch {
            resolvingNavigationLabel = "Opening artist..."
            val artist = runCatching { YouTubeCatalogService.resolveArtistForTrack(track) }.getOrNull()
            resolvingNavigationLabel = null
            if (artist != null) {
                openArtistProfile(artist)
            } else {
                statusBanner = "Artist profile unavailable"
            }
        }
    }

    suspend fun fetchOnlineQuery(clean: String, filter: EditorialSearchFilter) {
        onlineLoading = true
        val plId = YouTubeMusicService.extractPlaylistId(clean)
        if (plId != null) {
            val (plTitle, plItems) = YouTubeMusicService.fetchYouTubePlaylistItems(clean)
            onlinePlaylistTitle = plTitle
            onlineResults = plItems
            onlineAlbums = emptyList()
            onlineArtists = emptyList()
        } else {
            onlinePlaylistTitle = null
            val wantAlbums = filter == EditorialSearchFilter.TOP || filter == EditorialSearchFilter.ALBUMS
            val wantArtists = filter == EditorialSearchFilter.TOP || filter == EditorialSearchFilter.ARTISTS

            coroutineScope {
                val officialSongsDef = async<List<YtMusicItem>> {
                    if (filter != EditorialSearchFilter.VIDEOS) {
                        runCatching { YouTubeCatalogService.searchOfficialSongs(clean) }.getOrDefault(emptyList())
                    } else emptyList()
                }
                val mediaDef = async<List<YtMusicItem>> {
                    runCatching {
                        YouTubeMusicService.searchMusic(clean, videosOnly = filter == EditorialSearchFilter.VIDEOS)
                    }.getOrDefault(emptyList())
                }
                val albumsDef = async<List<YtAlbumItem>> {
                    if (wantAlbums) {
                        runCatching { YouTubeCatalogService.searchAlbums(clean) }.getOrDefault(emptyList())
                    } else emptyList()
                }
                val artistsDef = async<List<YtArtistItem>> {
                    if (wantArtists) {
                        runCatching { YouTubeCatalogService.searchArtists(clean) }.getOrDefault(emptyList())
                    } else emptyList()
                }

                val officialSongs = officialSongsDef.await().map { song ->
                    song.copy(isVideo = false)
                }
                val genericMedia = mediaDef.await()
                val merged = LinkedHashMap<String, YtMusicItem>()
                officialSongs.forEach { if (it.videoId.isNotBlank()) merged.putIfAbsent(it.videoId, it) }
                genericMedia.forEach { if (it.videoId.isNotBlank()) merged.putIfAbsent(it.videoId, it) }

                onlineResults = merged.values.toList()
                onlineAlbums = rankAlbumsForEditorialSearch(albumsDef.await(), clean)
                onlineArtists = rankArtistsForEditorialSearch(artistsDef.await(), clean)
            }
        }
        onlineLoading = false
    }

    LaunchedEffect(query, activeFilter) {
        val clean = query.trim()
        if (clean.length < 2) {
            onlineResults = emptyList()
            onlineAlbums = emptyList()
            onlineArtists = emptyList()
            onlinePlaylistTitle = null
            onlineLoading = false
            return@LaunchedEffect
        }
        if (activeFilter == EditorialSearchFilter.LIBRARY || activeFilter == EditorialSearchFilter.LYRICS) {
            onlineLoading = false
            return@LaunchedEffect
        }
        delay(290L)
        fetchOnlineQuery(clean, activeFilter)
    }

    fun toggleVoiceSearch() {
        val sr = speechRecognizer ?: run {
            statusBanner = "Voice search unavailable on this device"
            return
        }
        if (isVoiceListening) {
            isVoiceListening = false
            runCatching { sr.stopListening() }
            return
        }
        isVoiceListening = true
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) {
                isVoiceListening = false
                statusBanner = if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                    "Allow microphone permission for voice search"
                } else {
                    "No speech detected. Tap mic to try again"
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim()
                if (!partial.isNullOrBlank()) query = partial
            }
            override fun onResults(results: Bundle?) {
                isVoiceListening = false
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim()
                if (!spoken.isNullOrBlank()) {
                    query = spoken
                    recordRecent(spoken)
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        runCatching { sr.startListening(intent) }.onFailure {
            isVoiceListening = false
            statusBanner = "Could not start voice search"
        }
    }

    val trimmedQuery = query.trim()
    val hasActiveQuery = trimmedQuery.length >= 2

    val onlineTracks = remember(onlineResults) { onlineResults.filter { !it.isVideo } }
    val onlineVideos = remember(onlineResults) { onlineResults.filter { it.isVideo } }

    val matchingLocalSongs = remember(cleanTracks, trimmedQuery) {
        if (!hasActiveQuery) emptyList()
        else {
            val q = trimmedQuery.lowercase(Locale.ROOT)
            cleanTracks.filter { tr ->
                tr.title.lowercase(Locale.ROOT).contains(q) ||
                    tr.artist.lowercase(Locale.ROOT).contains(q) ||
                    tr.album.lowercase(Locale.ROOT).contains(q) ||
                    tr.genre.lowercase(Locale.ROOT).contains(q)
            }.take(40)
        }
    }

    val matchingLyricHits = remember(lyrics, cleanTracks, trimmedQuery) {
        if (!hasActiveQuery) emptyList()
        else {
            val q = trimmedQuery.lowercase(Locale.ROOT)
            val byId = cleanTracks.associateBy { it.id }
            lyrics.mapNotNull { lyr ->
                val tr = byId[lyr.trackId] ?: return@mapNotNull null
                val raw = lyr.lrcText
                val matchedLine = raw.lines()
                    .map { it.replace(Regex("\\[[^\\]]*]"), "").trim() }
                    .firstOrNull { it.isNotBlank() && it.lowercase(Locale.ROOT).contains(q) }
                    ?: return@mapNotNull null
                tr to matchedLine
            }.take(25)
        }
    }

    val topArtistMatch = remember(onlineArtists, trimmedQuery) {
        val first = onlineArtists.firstOrNull() ?: return@remember null
        val qk = normSearchKey(trimmedQuery)
        val ak = normSearchKey(first.name)
        if (qk.isNotBlank() && (ak == qk || ak.startsWith(qk) || qk.startsWith(ak) || ak.contains(qk))) first else null
    }

    val accountPhoto = googleAccount.photoUrl.orEmpty()
    val accountSignedIn = false

    OrngBackdrop(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            LazyColumn(
                contentPadding = PaddingValues(top = statusTop + 2.dp, bottom = navBarBottom + 156.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // 1. BOUNZE-THEMED EDITORIAL HEADER
                item(key = "search_header") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 10.dp)
                    ) {
                        Text(
                            text = "Search",
                            color = tokens.palette.ink,
                            fontFamily = tokens.displayFont,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-0.8).sp
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .height(36.dp)
                                    .clip(CircleShape)
                                    .background(SearchBounzeLime)
                                    .border(1.6.dp, tokens.palette.borderColor, CircleShape)
                                    .clickable { onOpenSongDetector() }
                                    .padding(horizontal = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = "Detect song",
                                    tint = SearchBounzeInkDark,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "DETECT",
                                    color = SearchBounzeInkDark,
                                    fontFamily = tokens.monoFont,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (accountSignedIn) SearchBounzeSky else tokens.palette.surface)
                                    .border(1.6.dp, tokens.palette.borderColor, CircleShape)
                                    .clickable { onSignInGoogle() }
                            ) {
                                if (accountSignedIn && accountPhoto.startsWith("http")) {
                                    AsyncImage(
                                        model = accountPhoto,
                                        contentDescription = "Account",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = "Account",
                                        tint = if (accountSignedIn) SearchBounzeInkDark else tokens.palette.ink,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. CLEAN FLAGSHIP SEARCH PILL (Directly under the Search title)
                item(key = "search_bar") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                            .height(46.dp)
                            .clip(CircleShape)
                            .background(tokens.palette.surface)
                            .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.28f), CircleShape)
                            .padding(horizontal = 14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = tokens.palette.inkMuted,
                            modifier = Modifier.size(20.dp)
                        )

                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) {
                                Text(
                                    text = if (isVoiceListening) "Listening..." else "Artists, Songs, Lyrics, and More",
                                    color = if (isVoiceListening) tokens.palette.ink else tokens.palette.inkMuted,
                                    fontSize = 14.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false,
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = TextStyle(color = tokens.palette.ink, fontSize = 15.sp, fontWeight = FontWeight.Medium),
                                cursorBrush = SolidColor(tokens.palette.ink),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        recordRecent(query)
                                        keyboard?.hide()
                                    }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (query.isNotEmpty()) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(tokens.palette.surface2)
                                    .clickable { query = "" }
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = tokens.palette.ink, modifier = Modifier.size(14.dp))
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = "Paste",
                                tint = tokens.palette.inkMuted,
                                modifier = Modifier
                                    .size(19.dp)
                                    .clickable {
                                        val pasted = clipboard.getText()?.text?.trim().orEmpty()
                                        if (pasted.isNotBlank()) {
                                            query = pasted
                                            recordRecent(pasted)
                                        } else {
                                            statusBanner = "Clipboard is empty"
                                        }
                                    }
                            )
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(if (isVoiceListening) SearchBounzePink else tokens.palette.surface2)
                                .clickable { toggleVoiceSearch() }
                        ) {
                            Icon(
                                imageVector = if (isVoiceListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = "Voice search",
                                tint = if (isVoiceListening) SearchBounzeInkDark else tokens.palette.ink,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // 2B. SLEEK 3-SCOPE SEGMENTED CONTROL BELOW SEARCH BAR (YouTube | Library | Platforms)
                item(key = "search_3scope_bar") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp)
                            .clip(CircleShape)
                            .background(tokens.palette.surface)
                            .border(1.dp, tokens.palette.borderColor.copy(alpha = 0.24f), CircleShape)
                            .padding(3.dp)
                    ) {
                        listOf(
                            "YOUTUBE" to "Catalog",
                            "LIBRARY" to "Library",
                            "PLATFORMS" to "Platforms"
                        ).forEach { (id, lbl) ->
                            val active = searchScope == id
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(if (active) tokens.palette.accent else Color.Transparent)
                                    .clickable { searchScope = id }
                                    .padding(vertical = 7.dp)
                            ) {
                                Text(
                                    text = lbl,
                                    color = if (active) tokens.palette.onAccent else tokens.palette.inkMuted,
                                    fontFamily = tokens.bodyFont,
                                    fontSize = 13.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // 2C. CLEAN BORDERLESS LIBRARY / PLATFORMS SCOPED VIEW
                if (searchScope == "LIBRARY") {
                    item(key = "scope_library_view") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                        ) {
                            if (!hasActiveQuery) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 36.dp)
                                ) {
                                    Text(
                                        text = "Search ${cleanTracks.size} tracks and lyrics in your library.",
                                        color = tokens.palette.inkMuted,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            } else if (matchingLocalSongs.isEmpty() && matchingLyricHits.isEmpty()) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp)) {
                                    Text("No matching local songs or lyrics for \"$trimmedQuery\".", color = tokens.palette.inkMuted, fontSize = 14.sp)
                                }
                            } else {
                                if (matchingLocalSongs.isNotEmpty()) {
                                    Text(
                                        text = "Songs (${matchingLocalSongs.size})",
                                        color = tokens.palette.ink,
                                        fontFamily = tokens.displayFont,
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                                    )
                                    matchingLocalSongs.take(25).forEach { tr ->
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onPlayTrack(tr, matchingLocalSongs) }
                                                    .padding(horizontal = 20.dp, vertical = 9.dp)
                                            ) {
                                                GenerativeAlbumCover(track = tr, size = 48.dp, cornerRadius = 8.dp)
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(tr.title, color = tokens.palette.ink, fontFamily = tokens.bodyFont, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                                    Text("${tr.artist} · ${tr.album}", color = tokens.palette.inkMuted, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                                }
                                            }
                                            HorizontalDivider(
                                                color = tokens.palette.borderColor.copy(alpha = 0.12f),
                                                thickness = 0.6.dp,
                                                modifier = Modifier.padding(start = 80.dp, end = 20.dp)
                                            )
                                        }
                                    }
                                }
                                if (matchingLyricHits.isNotEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = "Lyrics (${matchingLyricHits.size})",
                                        color = tokens.palette.ink,
                                        fontFamily = tokens.displayFont,
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                                    )
                                    matchingLyricHits.take(12).forEach { (tr, line) ->
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            Column(
                                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onPlayTrack(tr, listOf(tr)) }
                                                    .padding(horizontal = 20.dp, vertical = 10.dp)
                                            ) {
                                                Text(tr.title, color = tokens.palette.ink, fontFamily = tokens.bodyFont, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                                Text("\"$line\"", color = tokens.palette.inkMuted, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            }
                                            HorizontalDivider(
                                                color = tokens.palette.borderColor.copy(alpha = 0.12f),
                                                thickness = 0.6.dp,
                                                modifier = Modifier.padding(horizontal = 20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (searchScope == "PLATFORMS") {
                    item(key = "scope_platforms_view") {
                        val savedPlaylists = remember(trimmedQuery) {
                            com.example.orng.online.BounzeMultiServicePlaylistEngine.getSavedImportedPlaylists(context)
                        }
                        val matchedTracks = remember(savedPlaylists, trimmedQuery) {
                            val q = trimmedQuery.lowercase(Locale.ROOT)
                            savedPlaylists.flatMap { pl -> pl.tracks.map { it to pl.title } }
                                .filter { (t, plTitle) ->
                                    q.isBlank() ||
                                        t.title.lowercase(Locale.ROOT).contains(q) ||
                                        t.artist.lowercase(Locale.ROOT).contains(q) ||
                                        plTitle.lowercase(Locale.ROOT).contains(q)
                                }
                                .take(30)
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                        ) {
                            if (savedPlaylists.isEmpty()) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 36.dp)) {
                                    Text("Connect a music platform in Hub to search across your synced playlists.", color = tokens.palette.inkMuted, fontSize = 14.sp)
                                }
                            } else if (matchedTracks.isEmpty()) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp)) {
                                    Text("No synced platform tracks matched \"$trimmedQuery\".", color = tokens.palette.inkMuted, fontSize = 14.sp)
                                }
                            } else {
                                Text(
                                    text = "Connected Platforms (${matchedTracks.size})",
                                    color = tokens.palette.ink,
                                    fontFamily = tokens.displayFont,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                                )
                                matchedTracks.forEach { (tr, plName) ->
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onPlayYouTubeAudio(tr) }
                                                .padding(horizontal = 20.dp, vertical = 9.dp)
                                        ) {
                                            Box(Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)).background(tokens.palette.surface2)) {
                                                if (tr.thumbnailUrl.startsWith("http")) {
                                                    AsyncImage(model = tr.thumbnailUrl, contentDescription = tr.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(tr.title, color = tokens.palette.ink, fontFamily = tokens.bodyFont, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                                Text("${tr.artist} · $plName", color = tokens.palette.inkMuted, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                            }
                                        }
                                        HorizontalDivider(
                                            color = tokens.palette.borderColor.copy(alpha = 0.12f),
                                            thickness = 0.6.dp,
                                            modifier = Modifier.padding(start = 80.dp, end = 20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Status toast banner
                if (statusBanner != null) {
                    item(key = "status_banner") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 6.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(SearchBounzeLime)
                                .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = statusBanner.orEmpty(),
                                color = SearchBounzeInkDark,
                                fontFamily = tokens.monoFont,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Direct YouTube URL / Playlist card
                if (detectedDirectVideoId != null || detectedPlaylistId != null) {
                    item(key = "direct_link_card") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 8.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(tokens.palette.surface)
                                .border(1.5.dp, tokens.palette.borderColor.copy(alpha = 0.50f), RoundedCornerShape(14.dp))
                                .padding(14.dp)
                        ) {
                            Icon(Icons.Rounded.Link, contentDescription = null, tint = tokens.palette.ink, modifier = Modifier.size(22.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (detectedPlaylistId != null) "Playlist Link Ready" else "Direct Media Link Ready",
                                    color = tokens.palette.ink,
                                    fontFamily = tokens.displayFont,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = trimmedQuery,
                                    color = tokens.palette.inkMuted,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false,
                                )
                            }
                            if (detectedDirectVideoId != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(SearchBounzeLime)
                                        .border(1.5.dp, tokens.palette.borderColor, CircleShape)
                                        .clickable {
                                            val directItem = YtMusicItem(
                                                videoId = detectedDirectVideoId,
                                                title = "Direct Stream",
                                                artist = "YouTube",
                                                album = "",
                                                durationSec = 0L,
                                                thumbnailUrl = "https://i.ytimg.com/vi/$detectedDirectVideoId/hqdefault.jpg",
                                                isVideo = false
                                            )
                                            onPlayYouTubeAudio(directItem)
                                        }
                                        .padding(horizontal = 14.dp, vertical = 7.dp)
                                ) {
                                    Text("PLAY", color = SearchBounzeInkDark, fontFamily = tokens.monoFont, fontSize = 11.5.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                    }
                }

                if (!hasActiveQuery) {
                    // =================================================================
                    // BOUNZE BROWSE HOME (EMPTY QUERY)
                    // =================================================================

                    // RECENTLY SEARCHED
                    if (recentSearches.isNotEmpty()) {
                        item(key = "recent_hdr") {
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Recently Searched",
                                    color = tokens.palette.ink,
                                    fontFamily = tokens.displayFont,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = (-0.3).sp
                                )
                                Text(
                                    text = "CLEAR",
                                    color = tokens.palette.inkMuted,
                                    fontFamily = tokens.monoFont,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable { onSaveRecentSearches("[]") }
                                )
                            }
                        }
                        items(recentSearches.take(5), key = { "rec_$it" }) { term ->
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            query = term
                                            recordRecent(term)
                                        }
                                        .padding(horizontal = 20.dp, vertical = 11.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = tokens.palette.inkMuted,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Text(
                                        text = term,
                                        color = tokens.palette.ink,
                                        fontFamily = tokens.displayFont,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                        softWrap = false,
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove",
                                        tint = tokens.palette.inkMuted,
                                        modifier = Modifier
                                            .size(17.dp)
                                            .clickable { removeRecent(term) }
                                    )
                                }
                                HorizontalDivider(
                                    color = tokens.palette.borderColor.copy(alpha = 0.14f),
                                    thickness = 0.8.dp,
                                    modifier = Modifier.padding(start = 51.dp, end = 20.dp)
                                )
                            }
                        }
                    }

                    // JUMP BACK IN (clean rounded square covers, titles strictly below art)
                    if (topPlayedLocal.isNotEmpty()) {
                        item(key = "jump_back_in") {
                            Spacer(modifier = Modifier.height(22.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                            ) {
                                Text(
                                    text = "Jump Back In",
                                    color = tokens.palette.ink,
                                    fontFamily = tokens.displayFont,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = (-0.3).sp
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(SearchBounzeSky)
                                        .border(1.4.dp, tokens.palette.borderColor, CircleShape)
                                        .clickable {
                                            val shuffled = topPlayedLocal.shuffled()
                                            shuffled.firstOrNull()?.let { onPlayTrack(it, shuffled) }
                                        }
                                        .padding(horizontal = 11.dp, vertical = 5.dp)
                                ) {
                                    Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = SearchBounzeInkDark, modifier = Modifier.size(13.dp))
                                    Text("SHUFFLE", color = SearchBounzeInkDark, fontFamily = tokens.monoFont, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                itemsIndexed(topPlayedLocal, key = { i, it -> "jump_${it.id}_$i" }) { _, trk ->
                                    Column(
                                        modifier = Modifier
                                            .width(138.dp)
                                            .clickable { onPlayTrack(trk, topPlayedLocal) }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(tokens.palette.surface2)
                                                .border(1.5.dp, tokens.palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                        ) {
                                            val artModel = trk.artUri
                                            if (artModel != null && artModel.toString().isNotBlank()) {
                                                AsyncImage(
                                                    model = artModel,
                                                    contentDescription = trk.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Rounded.MusicNote,
                                                    contentDescription = null,
                                                    tint = tokens.palette.inkMuted,
                                                    modifier = Modifier.size(38.dp).align(Alignment.Center)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(7.dp))
                                        Text(
                                            text = trk.title,
                                            color = tokens.palette.ink,
                                            fontFamily = tokens.displayFont,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            softWrap = false,
                                        )
                                        Text(
                                            text = trk.artist,
                                            color = tokens.palette.inkMuted,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // YOUR TOP GENRES
                    if (topLocalGenres.isNotEmpty()) {
                        item(key = "top_genres") {
                            Spacer(modifier = Modifier.height(22.dp))
                            Text(
                                text = "Your Top Genres",
                                color = tokens.palette.ink,
                                fontFamily = tokens.displayFont,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-0.3).sp,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(topLocalGenres, key = { "gn_$it" }) { genre ->
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(tokens.palette.surface)
                                            .border(1.4.dp, tokens.palette.borderColor.copy(alpha = 0.50f), CircleShape)
                                            .clickable {
                                                query = genre
                                                recordRecent(genre)
                                            }
                                            .padding(horizontal = 15.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = genre,
                                            color = tokens.palette.ink,
                                            fontFamily = tokens.displayFont,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // BROWSE CATEGORIES (VIBRANT EDITORIAL 2-COLUMN GRID WITH BOUNZE BORDER POLISH)
                    item(key = "browse_hdr") {
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            text = "Browse Categories",
                            color = tokens.palette.ink,
                            fontFamily = tokens.displayFont,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-0.3).sp,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    val cols = if (isTablet) 3 else 2
                    items(editorialBrowseCategories.chunked(cols), key = { "cat_row_${it.first().title}" }) { rowCats ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 6.dp)
                        ) {
                            rowCats.forEach { cat ->
                                EditorialCategoryCard(
                                    category = cat,
                                    onClick = {
                                        query = cat.query
                                        recordRecent(cat.title)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(cols - rowCats.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    // OFFLINE DOWNLOADS STRIP
                    if (offlineDownloads.isNotEmpty()) {
                        item(key = "offline_strip") {
                            Spacer(modifier = Modifier.height(24.dp))
                            Text(
                                text = "Offline Downloads",
                                color = tokens.palette.ink,
                                fontFamily = tokens.displayFont,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-0.3).sp,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(offlineDownloads.take(12), key = { "dl_${it.videoId}_${it.isVideo}" }) { dl ->
                                    val stub = YtMusicItem(
                                        videoId = dl.videoId,
                                        title = dl.title,
                                        artist = dl.artist,
                                        album = "",
                                        durationSec = dl.durationSec,
                                        thumbnailUrl = "",
                                        isVideo = dl.isVideo
                                    )
                                    Column(
                                        modifier = Modifier
                                            .width(126.dp)
                                            .clickable {
                                                if (dl.isVideo) onWatchYouTubeVideo(stub)
                                                else onPlayYouTubeAudio(stub)
                                            }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(tokens.palette.surface2)
                                                .border(1.4.dp, tokens.palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                        ) {
                                            if (stub.thumbnailUrl.startsWith("http")) {
                                                AsyncImage(
                                                    model = stub.thumbnailUrl,
                                                    contentDescription = stub.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(32.dp).align(Alignment.Center))
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(stub.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                        Text(stub.artist, color = tokens.palette.inkMuted, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // =================================================================
                    // BOUNZE EDITORIAL SEARCH RESULTS
                    // =================================================================

                    item(key = "filter_pills") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(EditorialSearchFilter.entries) { filter ->
                                val selected = activeFilter == filter
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (selected) SearchBounzeLime else tokens.palette.surface)
                                        .border(
                                            width = if (selected) 1.6.dp else 1.2.dp,
                                            color = if (selected) tokens.palette.borderColor else tokens.palette.borderColor.copy(alpha = 0.40f),
                                            shape = CircleShape
                                        )
                                        .clickable { activeFilter = filter }
                                        .padding(horizontal = 14.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = filter.label,
                                        color = if (selected) SearchBounzeInkDark else tokens.palette.ink,
                                        fontFamily = tokens.displayFont,
                                        fontSize = 13.sp,
                                        fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    if (onlineLoading && onlineResults.isEmpty() && onlineArtists.isEmpty() && onlineAlbums.isEmpty() &&
                        activeFilter != EditorialSearchFilter.LIBRARY && activeFilter != EditorialSearchFilter.LYRICS
                    ) {
                        item(key = "loading_state") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 44.dp)
                            ) {
                                CircularProgressIndicator(color = tokens.palette.ink, strokeWidth = 2.4.dp, modifier = Modifier.size(20.dp))
                                Text(
                                    text = "Searching catalog...",
                                    color = tokens.palette.inkMuted,
                                    fontFamily = tokens.monoFont,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // TOP RESULTS VIEW
                    if (activeFilter == EditorialSearchFilter.TOP) {
                        if (topArtistMatch != null) {
                            item(key = "top_result_artist") {
                                Spacer(modifier = Modifier.height(6.dp))
                                SearchEditorialSectionHeader(title = "Top Result")
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(tokens.palette.surface)
                                        .border(1.6.dp, tokens.palette.borderColor.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                                        .clickable {
                                            recordRecent(trimmedQuery)
                                            openArtistProfile(topArtistMatch)
                                        }
                                        .padding(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                            .background(tokens.palette.surface2)
                                            .border(1.5.dp, tokens.palette.borderColor.copy(alpha = 0.50f), CircleShape)
                                    ) {
                                        val portrait = YouTubeCatalogService.upgradeArtworkUrl(topArtistMatch.thumbnailUrl, 400, portraitFocus = true)
                                        if (portrait.startsWith("http")) {
                                            AsyncImage(
                                                model = portrait,
                                                contentDescription = topArtistMatch.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(Icons.Rounded.Person, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(30.dp).align(Alignment.Center))
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = topArtistMatch.name,
                                            color = tokens.palette.ink,
                                            fontFamily = tokens.displayFont,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            softWrap = false,
                                        )
                                        Text(
                                            text = "ARTIST",
                                            color = tokens.palette.inkMuted,
                                            fontFamily = tokens.monoFont,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (onlineTracks.isNotEmpty()) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(SearchBounzeLime)
                                                .border(1.5.dp, tokens.palette.borderColor, CircleShape)
                                                .clickable {
                                                    recordRecent(trimmedQuery)
                                                    onlineTracks.firstOrNull()?.let { onPlayYouTubeAudio(it) }
                                                }
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Play top song", tint = SearchBounzeInkDark, modifier = Modifier.size(22.dp))
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = tokens.palette.inkMuted
                                    )
                                }
                            }
                        } else if (onlineTracks.isNotEmpty()) {
                            val heroTrack = onlineTracks.first()
                            item(key = "top_result_song") {
                                Spacer(modifier = Modifier.height(6.dp))
                                SearchEditorialSectionHeader(title = "Top Result")
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(tokens.palette.surface)
                                        .border(1.6.dp, tokens.palette.borderColor.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                                        .combinedClickable(
                                            onClick = {
                                                recordRecent(trimmedQuery)
                                                onPlayYouTubeAudio(heroTrack)
                                            },
                                            onLongClick = {
                                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                                longPressedOnlineItem = heroTrack
                                            }
                                        )
                                        .padding(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(tokens.palette.surface2)
                                            .border(1.4.dp, tokens.palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                    ) {
                                        if (heroTrack.thumbnailUrl.startsWith("http")) {
                                            AsyncImage(
                                                model = YouTubeCatalogService.upgradeArtworkUrl(heroTrack.thumbnailUrl, 500),
                                                contentDescription = heroTrack.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(heroTrack.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 17.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                        val sub = cleanEditorialSubtitle(heroTrack.artist, heroTrack.album, heroTrack.title)
                                        Text("Song${if (sub.isNotBlank()) " \u2022 $sub" else ""}", color = tokens.palette.inkMuted, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(SearchBounzeSky)
                                            .border(1.4.dp, tokens.palette.borderColor, CircleShape)
                                            .clickable {
                                                recordRecent(trimmedQuery)
                                                onWatchYouTubeVideo(heroTrack.copy(isVideo = true))
                                            }
                                    ) {
                                        Icon(Icons.Rounded.OndemandVideo, contentDescription = "Watch video", tint = SearchBounzeInkDark, modifier = Modifier.size(17.dp))
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(SearchBounzeLime)
                                            .border(1.5.dp, tokens.palette.borderColor, CircleShape)
                                            .clickable {
                                                recordRecent(trimmedQuery)
                                                onPlayYouTubeAudio(heroTrack)
                                            }
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = SearchBounzeInkDark, modifier = Modifier.size(22.dp))
                                    }
                                }
                            }
                        }

                        // SONGS SECTION
                        if (onlineTracks.isNotEmpty()) {
                            item(key = "top_songs_hdr") {
                                Spacer(modifier = Modifier.height(22.dp))
                                SearchEditorialSectionHeader(
                                    title = onlinePlaylistTitle ?: "Songs",
                                    actionLabel = if (onlineTracks.size > 6) "SEE ALL" else null,
                                    onAction = if (onlineTracks.size > 6) { { activeFilter = EditorialSearchFilter.SONGS } } else null
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                            itemsIndexed(onlineTracks.take(6), key = { i, it -> "top_s_${i}_${it.videoId}" }) { _, tr ->
                                EditorialOnlineTrackRow(
                                    item = tr,
                                    isDownloaded = downloadedAudioIds.contains(tr.videoId),
                                    onPlayAudio = {
                                        recordRecent(trimmedQuery)
                                        onPlayYouTubeAudio(tr)
                                    },
                                    onWatchVideo = {
                                        recordRecent(trimmedQuery)
                                        onWatchYouTubeVideo(tr.copy(isVideo = true))
                                    },
                                    onMore = {
                                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                        longPressedOnlineItem = tr
                                    }
                                )
                            }
                        }

                        // ARTISTS CAROUSEL
                        if (onlineArtists.isNotEmpty()) {
                            item(key = "top_artists_sec") {
                                Spacer(modifier = Modifier.height(24.dp))
                                SearchEditorialSectionHeader(
                                    title = "Artists",
                                    actionLabel = if (onlineArtists.size > 4) "SEE ALL" else null,
                                    onAction = { activeFilter = EditorialSearchFilter.ARTISTS }
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    items(onlineArtists.take(10), key = { "art_${it.browseId}_${it.name}" }) { art ->
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .width(96.dp)
                                                .clickable {
                                                    recordRecent(trimmedQuery)
                                                    openArtistProfile(art)
                                                }
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(92.dp)
                                                    .clip(CircleShape)
                                                    .background(tokens.palette.surface2)
                                                    .border(1.5.dp, tokens.palette.borderColor.copy(alpha = 0.50f), CircleShape)
                                            ) {
                                                val portrait = YouTubeCatalogService.upgradeArtworkUrl(art.thumbnailUrl, 400, portraitFocus = true)
                                                if (portrait.startsWith("http")) {
                                                    AsyncImage(
                                                        model = portrait,
                                                        contentDescription = art.name,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    Icon(Icons.Rounded.Person, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(34.dp).align(Alignment.Center))
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(7.dp))
                                            Text(
                                                text = art.name,
                                                color = tokens.palette.ink,
                                                fontFamily = tokens.displayFont,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // ALBUMS CAROUSEL
                        if (onlineAlbums.isNotEmpty()) {
                            item(key = "top_albums_sec") {
                                Spacer(modifier = Modifier.height(24.dp))
                                SearchEditorialSectionHeader(
                                    title = "Albums",
                                    actionLabel = if (onlineAlbums.size > 4) "SEE ALL" else null,
                                    onAction = { activeFilter = EditorialSearchFilter.ALBUMS }
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    items(onlineAlbums.take(12), key = { "alb_${it.browseId}_${it.title}" }) { alb ->
                                        EditorialSearchAlbumCard(alb) {
                                            recordRecent(trimmedQuery)
                                            albumReturnArtist = null
                                            activeOnlineArtist = null
                                            activeOnlineAlbum = alb
                                        }
                                    }
                                }
                            }
                        }

                        // MUSIC VIDEOS CAROUSEL
                        if (onlineVideos.isNotEmpty()) {
                            item(key = "top_videos_sec") {
                                Spacer(modifier = Modifier.height(24.dp))
                                SearchEditorialSectionHeader(
                                    title = "Music Videos",
                                    actionLabel = if (onlineVideos.size > 3) "SEE ALL" else null,
                                    onAction = { activeFilter = EditorialSearchFilter.VIDEOS }
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    items(onlineVideos.take(10), key = { "vid_${it.videoId}" }) { vid ->
                                        EditorialSearchVideoCard(vid) {
                                            recordRecent(trimmedQuery)
                                            onWatchYouTubeVideo(vid.copy(isVideo = true))
                                        }
                                    }
                                }
                            }
                        }

                        // LOCAL LIBRARY MATCHES
                        if (matchingLocalSongs.isNotEmpty()) {
                            item(key = "top_local_hdr") {
                                Spacer(modifier = Modifier.height(24.dp))
                                SearchEditorialSectionHeader(
                                    title = "In Your Library",
                                    actionLabel = if (matchingLocalSongs.size > 4) "SEE ALL" else null,
                                    onAction = { activeFilter = EditorialSearchFilter.LIBRARY }
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                            items(matchingLocalSongs.take(4), key = { "loc_${it.id}" }) { trk ->
                                EditorialLocalTrackRow(
                                    track = trk,
                                    isPlaying = trk.id == currentTrackId,
                                    onPlay = { onPlayTrack(trk, matchingLocalSongs) },
                                    onMore = { longPressedLocalTrack = trk }
                                )
                            }
                        }

                        // LYRICS MATCHES
                        if (matchingLyricHits.isNotEmpty()) {
                            item(key = "top_lyrics_hdr") {
                                Spacer(modifier = Modifier.height(24.dp))
                                SearchEditorialSectionHeader(
                                    title = "Lyrics Matches",
                                    actionLabel = if (matchingLyricHits.size > 3) "SEE ALL" else null,
                                    onAction = { activeFilter = EditorialSearchFilter.LYRICS }
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                            items(matchingLyricHits.take(3), key = { "lyr_${it.first.id}" }) { (trk, line) ->
                                EditorialLyricMatchRow(trk, line, trimmedQuery) {
                                    onPlayTrack(trk, matchingLocalSongs.ifEmpty { listOf(trk) })
                                }
                            }
                        }
                    }

                    // SONGS ONLY TAB
                    if (activeFilter == EditorialSearchFilter.SONGS) {
                        itemsIndexed(onlineTracks, key = { i, it -> "only_s_${i}_${it.videoId}" }) { _, tr ->
                            EditorialOnlineTrackRow(
                                item = tr,
                                isDownloaded = downloadedAudioIds.contains(tr.videoId),
                                onPlayAudio = {
                                    recordRecent(trimmedQuery)
                                    onPlayYouTubeAudio(tr)
                                },
                                onWatchVideo = {
                                    recordRecent(trimmedQuery)
                                    onWatchYouTubeVideo(tr.copy(isVideo = true))
                                },
                                onMore = {
                                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                    longPressedOnlineItem = tr
                                }
                            )
                        }
                    }

                    // ARTISTS ONLY TAB
                    if (activeFilter == EditorialSearchFilter.ARTISTS) {
                        itemsIndexed(onlineArtists, key = { i, it -> "only_a_${it.browseId}_${it.name}_$i" }) { _, art ->
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            recordRecent(trimmedQuery)
                                            openArtistProfile(art)
                                        }
                                        .padding(horizontal = 20.dp, vertical = 10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(CircleShape)
                                            .background(tokens.palette.surface2)
                                            .border(1.4.dp, tokens.palette.borderColor.copy(alpha = 0.50f), CircleShape)
                                    ) {
                                        val portrait = YouTubeCatalogService.upgradeArtworkUrl(art.thumbnailUrl, 300, portraitFocus = true)
                                        if (portrait.startsWith("http")) {
                                            AsyncImage(model = portrait, contentDescription = art.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(art.name, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                        Text(art.subscribersText.ifBlank { "Artist" }, color = tokens.palette.inkMuted, fontSize = 12.5.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                    }
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = tokens.palette.inkMuted)
                                }
                                HorizontalDivider(color = tokens.palette.borderColor.copy(alpha = 0.14f), thickness = 0.8.dp, modifier = Modifier.padding(start = 88.dp, end = 20.dp))
                            }
                        }
                    }

                    // ALBUMS ONLY TAB
                    if (activeFilter == EditorialSearchFilter.ALBUMS) {
                        val albCols = if (isTablet) 4 else 2
                        items(onlineAlbums.chunked(albCols), key = { "only_alb_${it.first().browseId}" }) { rowAlbs ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 8.dp)
                            ) {
                                rowAlbs.forEach { alb ->
                                    Box(modifier = Modifier.weight(1f)) {
                                        EditorialSearchAlbumCard(alb, width = 240.dp) {
                                            recordRecent(trimmedQuery)
                                            albumReturnArtist = null
                                            activeOnlineArtist = null
                                            activeOnlineAlbum = alb
                                        }
                                    }
                                }
                                repeat(albCols - rowAlbs.size) { Spacer(modifier = Modifier.weight(1f)) }
                            }
                        }
                    }

                    // VIDEOS ONLY TAB
                    if (activeFilter == EditorialSearchFilter.VIDEOS) {
                        val vids = onlineVideos.ifEmpty { onlineResults }
                        itemsIndexed(vids, key = { i, it -> "only_v_${it.videoId}_$i" }) { _, vid ->
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            recordRecent(trimmedQuery)
                                            onWatchYouTubeVideo(vid.copy(isVideo = true))
                                        }
                                        .padding(horizontal = 20.dp, vertical = 9.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(116.dp)
                                            .aspectRatio(16f / 9f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(tokens.palette.surface2)
                                            .border(1.3.dp, tokens.palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                    ) {
                                        if (vid.thumbnailUrl.startsWith("http")) {
                                            AsyncImage(model = vid.thumbnailUrl, contentDescription = vid.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(vid.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        val sub = cleanEditorialSubtitle(vid.artist, "", vid.title)
                                        val dur = formatSearchDurationSec(vid.durationSec)
                                        Text(listOf(sub, dur).filter { it.isNotBlank() }.joinToString(" \u2022 "), color = tokens.palette.inkMuted, fontSize = 12.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "Options",
                                        tint = tokens.palette.inkMuted,
                                        modifier = Modifier.size(19.dp).clickable { longPressedOnlineItem = vid }
                                    )
                                }
                                HorizontalDivider(color = tokens.palette.borderColor.copy(alpha = 0.14f), thickness = 0.8.dp, modifier = Modifier.padding(start = 148.dp, end = 20.dp))
                            }
                        }
                    }

                    // LIBRARY ONLY TAB
                    if (activeFilter == EditorialSearchFilter.LIBRARY) {
                        if (matchingLocalSongs.isEmpty()) {
                            item(key = "no_lib") {
                                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 44.dp), contentAlignment = Alignment.Center) {
                                    Text("No matching songs in your local library", color = tokens.palette.inkMuted, fontSize = 14.sp)
                                }
                            }
                        } else {
                            itemsIndexed(matchingLocalSongs, key = { i, it -> "only_loc_${it.id}_$i" }) { _, trk ->
                                EditorialLocalTrackRow(
                                    track = trk,
                                    isPlaying = trk.id == currentTrackId,
                                    onPlay = { onPlayTrack(trk, matchingLocalSongs) },
                                    onMore = { longPressedLocalTrack = trk }
                                )
                            }
                        }
                    }

                    // LYRICS ONLY TAB
                    if (activeFilter == EditorialSearchFilter.LYRICS) {
                        if (matchingLyricHits.isEmpty()) {
                            item(key = "no_lyr") {
                                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 44.dp), contentAlignment = Alignment.Center) {
                                    Text("No saved lyrics matching \"$trimmedQuery\"", color = tokens.palette.inkMuted, fontSize = 14.sp)
                                }
                            }
                        } else {
                            itemsIndexed(matchingLyricHits, key = { i, it -> "only_lyr_${it.first.id}_$i" }) { _, (trk, line) ->
                                EditorialLyricMatchRow(trk, line, trimmedQuery) {
                                    onPlayTrack(trk, matchingLocalSongs.ifEmpty { listOf(trk) })
                                }
                            }
                        }
                    }
                }
            }

            // INLINE ARTIST & ALBUM SCREENS
            activeOnlineArtist?.let { artist ->
                StreamArtistDetailScreen(
                    artist = artist,
                    onBack = { activeOnlineArtist = null },
                    onPlayTrack = { track, _ -> onPlayYouTubeAudio(track) },
                    onOpenAlbum = { album ->
                        albumReturnArtist = artist
                        activeOnlineArtist = null
                        activeOnlineAlbum = album
                    },
                    onPlayVideo = { video -> onWatchYouTubeVideo(video.copy(isVideo = true)) },
                    onLongPressTrack = { track -> longPressedOnlineItem = track },
                    onOpenRelatedArtist = { rel -> openArtistProfile(rel) },
                    onOpenNowPlaying = onOpenNowPlaying
                )
            }

            activeOnlineAlbum?.let { album ->
                StreamAlbumDetailScreen(
                    album = album,
                    onBack = {
                        activeOnlineAlbum = null
                        if (albumReturnArtist != null) {
                            activeOnlineArtist = albumReturnArtist
                            albumReturnArtist = null
                        }
                    },
                    onOpenNowPlaying = onOpenNowPlaying,
                    onPlayTrack = { track, _ -> onPlayYouTubeAudio(track) },
                    onPlayVideo = { video -> onWatchYouTubeVideo(video.copy(isVideo = true)) },
                    onOpenArtist = { artist -> openArtistProfile(artist) },
                    onLongPressTrack = { track -> longPressedOnlineItem = track }
                )
            }

            AnimatedVisibility(
                visible = resolvingNavigationLabel != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.palette.surface)
                        .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    CircularProgressIndicator(color = tokens.palette.ink, strokeWidth = 2.2.dp, modifier = Modifier.size(18.dp))
                    Text(resolvingNavigationLabel.orEmpty(), color = tokens.palette.ink, fontFamily = tokens.monoFont, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // ONLINE ITEM ACTION SHEET (NATIVE BOUNZE THEME)
    longPressedOnlineItem?.let { item ->
        val audioSaved = downloadedAudioIds.contains(item.videoId)
        val videoSaved = downloadedVideoIds.contains(item.videoId)
        val activeDl = findActiveDownloadTask(item.videoId)

        ModalBottomSheet(
            onDismissRequest = { longPressedOnlineItem = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = tokens.palette.bg,
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            contentWindowInsets = { WindowInsets(0) }
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.palette.surface2)
                            .border(1.4.dp, tokens.palette.borderColor.copy(alpha = 0.50f), RoundedCornerShape(12.dp))
                    ) {
                        if (item.thumbnailUrl.startsWith("http")) {
                            AsyncImage(model = item.thumbnailUrl, contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 16.sp, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        val sub = cleanEditorialSubtitle(item.artist, item.album, item.title)
                        if (sub.isNotBlank()) {
                            Text(sub, color = tokens.palette.inkMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                        }
                    }
                }
                HorizontalDivider(color = tokens.palette.borderColor.copy(alpha = 0.20f), thickness = 0.8.dp)

                EditorialSheetRow(Icons.Rounded.Headphones, "Play Audio") {
                    longPressedOnlineItem = null
                    recordRecent(query)
                    onPlayYouTubeAudio(item)
                }
                EditorialSheetRow(Icons.Rounded.OndemandVideo, "Watch Video") {
                    longPressedOnlineItem = null
                    recordRecent(query)
                    onWatchYouTubeVideo(item.copy(isVideo = true))
                }
                EditorialSheetRow(Icons.Rounded.Person, "Go to Artist") {
                    longPressedOnlineItem = null
                    openArtistForTrack(item)
                }
                EditorialSheetRow(Icons.Rounded.Album, "Go to Album") {
                    longPressedOnlineItem = null
                    openAlbumForTrack(item)
                }
                EditorialSheetRow(Icons.Rounded.BookmarkAdd, "Save to Library") {
                    longPressedOnlineItem = null
                    onSaveYouTubeTrack(item)
                    statusBanner = "Saved to library"
                }
                val dlAudioLabel = when {
                    activeDl != null -> "Downloading (${if (activeDl.progress.toFloat() <= 1.0f) (activeDl.progress.toFloat() * 100f).toInt() else activeDl.progress.toInt()}%)"
                    audioSaved -> "Audio Saved Offline"
                    else -> "Download Audio Offline"
                }
                EditorialSheetRow(if (audioSaved) Icons.Rounded.CheckCircle else Icons.Rounded.Download, dlAudioLabel) {
                    longPressedOnlineItem = null
                    onDownloadYouTubeMedia(item, false)
                }
                EditorialSheetRow(if (videoSaved) Icons.Rounded.CheckCircle else Icons.Rounded.Download, if (videoSaved) "Video Saved Offline" else "Download Video Offline") {
                    longPressedOnlineItem = null
                    onDownloadYouTubeMedia(item, true)
                }
                EditorialSheetRow(Icons.Rounded.ContentCopy, "Copy Link") {
                    longPressedOnlineItem = null
                    clipboard.setText(AnnotatedString("https://music.youtube.com/watch?v=${item.videoId}"))
                    statusBanner = "Link copied"
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    // LOCAL TRACK ACTION SHEET (NATIVE BOUNZE THEME)
    longPressedLocalTrack?.let { trk ->
        ModalBottomSheet(
            onDismissRequest = { longPressedLocalTrack = null },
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
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text(trk.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 16.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                Text(trk.artist, color = tokens.palette.inkMuted, fontSize = 13.sp, modifier = Modifier.padding(bottom = 8.dp))
                HorizontalDivider(color = tokens.palette.borderColor.copy(alpha = 0.20f), thickness = 0.8.dp)

                EditorialSheetRow(Icons.Rounded.PlayArrow, "Play Now") {
                    longPressedLocalTrack = null
                    onPlayTrack(trk, matchingLocalSongs.ifEmpty { listOf(trk) })
                }
                EditorialSheetRow(Icons.Rounded.PlaylistAdd, "Play Next") {
                    longPressedLocalTrack = null
                    onPlayNext(trk)
                }
                EditorialSheetRow(Icons.Rounded.QueueMusic, "Add to Queue") {
                    longPressedLocalTrack = null
                    onAddToQueue(trk)
                }
                EditorialSheetRow(if (trk.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, if (trk.isFavorite) "Remove Favorite" else "Add to Favorites") {
                    longPressedLocalTrack = null
                    onToggleFavorite(trk)
                }
                EditorialSheetRow(Icons.Rounded.Edit, "Edit Tags") {
                    longPressedLocalTrack = null
                    onEditTags(trk)
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun SearchEditorialSectionHeader(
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
            Text(
                text = title,
                color = tokens.palette.ink,
                fontFamily = tokens.displayFont,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.3).sp
            )
            if (onAction != null) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = tokens.palette.inkMuted,
                    modifier = Modifier.size(21.dp)
                )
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
                Text(
                    text = actionLabel,
                    color = tokens.palette.ink,
                    fontFamily = tokens.monoFont,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
private fun EditorialCategoryCard(
    category: EditorialBrowseCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    Box(
        modifier = modifier
            .height(106.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(category.startColor, category.endColor),
                    start = Offset.Zero,
                    end = Offset(520f, 320f)
                )
            )
            .border(1.5.dp, tokens.palette.borderColor.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            when (category.motifStyle % 4) {
                0 -> {
                    drawCircle(Color.White.copy(alpha = 0.14f), radius = h * 0.62f, center = Offset(w * 0.88f, h * 0.22f))
                    drawCircle(Color.White.copy(alpha = 0.18f), radius = h * 0.36f, center = Offset(w * 0.88f, h * 0.22f), style = Stroke(width = 3f))
                }
                1 -> {
                    drawCircle(Color.White.copy(alpha = 0.12f), radius = h * 0.72f, center = Offset(w * 0.92f, h * 0.85f))
                    drawCircle(Color.White.copy(alpha = 0.20f), radius = h * 0.28f, center = Offset(w * 0.76f, h * 0.24f))
                }
                2 -> {
                    for (r in 1..3) {
                        drawCircle(
                            Color.White.copy(alpha = 0.14f),
                            radius = h * (0.24f * r),
                            center = Offset(w * 0.86f, h * 0.34f),
                            style = Stroke(width = 2.5f)
                        )
                    }
                }
                else -> {
                    drawCircle(Color.White.copy(alpha = 0.15f), radius = h * 0.56f, center = Offset(w * 0.82f, h * 0.18f))
                    drawCircle(Color.Black.copy(alpha = 0.14f), radius = h * 0.44f, center = Offset(w * 0.18f, h * 0.95f))
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.55f to Color.Black.copy(alpha = 0.08f),
                        1.0f to Color.Black.copy(alpha = 0.38f)
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 13.dp, vertical = 11.dp)
        ) {
            Text(
                text = category.subtitle.uppercase(Locale.US),
                color = Color.White.copy(alpha = 0.78f),
                fontFamily = tokens.monoFont,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = category.title,
                color = Color.White,
                fontFamily = tokens.displayFont,
                fontSize = 16.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.2).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EditorialOnlineTrackRow(
    item: YtMusicItem,
    isDownloaded: Boolean,
    onPlayAudio: () -> Unit,
    onWatchVideo: () -> Unit,
    onMore: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onPlayAudio, onLongClick = onMore)
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tokens.palette.surface2)
                    .border(1.3.dp, tokens.palette.borderColor.copy(alpha = 0.42f), RoundedCornerShape(10.dp))
            ) {
                if (item.thumbnailUrl.startsWith("http")) {
                    AsyncImage(
                        model = YouTubeCatalogService.upgradeArtworkUrl(item.thumbnailUrl, 320),
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(22.dp).align(Alignment.Center))
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.title,
                    color = tokens.palette.ink,
                    fontFamily = tokens.displayFont,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
                val sub = cleanEditorialSubtitle(item.artist, item.album, item.title)
                val dur = formatSearchDurationSec(item.durationSec)
                val meta = listOfNotNull(
                    sub.takeIf { it.isNotBlank() },
                    dur.takeIf { it.isNotBlank() }
                ).joinToString(" \u2022 ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        color = tokens.palette.inkMuted,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }
            }

            if (isDownloaded) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = "Downloaded", tint = tokens.palette.ink, modifier = Modifier.size(16.dp))
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(SearchBounzeSky.copy(alpha = 0.85f))
                    .border(1.2.dp, tokens.palette.borderColor.copy(alpha = 0.60f), CircleShape)
                    .clickable(onClick = onWatchVideo)
            ) {
                Icon(Icons.Rounded.OndemandVideo, contentDescription = "Video", tint = SearchBounzeInkDark, modifier = Modifier.size(15.dp))
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onMore)
            ) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "More", tint = tokens.palette.inkMuted, modifier = Modifier.size(18.dp))
            }
        }
        HorizontalDivider(
            color = tokens.palette.borderColor.copy(alpha = 0.14f),
            thickness = 0.8.dp,
            modifier = Modifier.padding(start = 84.dp, end = 20.dp)
        )
    }
}

@Composable
private fun EditorialSearchAlbumCard(
    album: YtAlbumItem,
    width: Dp = 154.dp,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Column(
        modifier = Modifier
            .width(width)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(tokens.palette.surface2)
                .border(1.5.dp, tokens.palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
        ) {
            val art = YouTubeCatalogService.upgradeArtworkUrl(album.thumbnailUrl, 600)
            if (art.startsWith("http")) {
                AsyncImage(model = art, contentDescription = album.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Icon(Icons.Rounded.Album, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(38.dp).align(Alignment.Center))
            }
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(album.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
        val sub = listOfNotNull(
            album.artist.takeIf { it.isNotBlank() },
            album.year.takeIf { it.isNotBlank() }
        ).joinToString(" \u2022 ")
        if (sub.isNotBlank()) {
            Text(sub, color = tokens.palette.inkMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
        }
    }
}

@Composable
private fun EditorialSearchVideoCard(
    video: YtMusicItem,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Column(
        modifier = Modifier
            .width(228.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(14.dp))
                .background(tokens.palette.surface2)
                .border(1.5.dp, tokens.palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
        ) {
            if (video.thumbnailUrl.startsWith("http")) {
                AsyncImage(model = video.thumbnailUrl, contentDescription = video.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
            val dur = formatSearchDurationSec(video.durationSec)
            if (dur.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xC8111114))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(dur, color = Color.White, fontSize = 10.sp, fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold)
                }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(SearchBounzeLime)
                    .border(1.3.dp, SearchBounzeInkDark, CircleShape)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = SearchBounzeInkDark, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(video.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
        val artist = video.artist.replace(" - Topic", "", ignoreCase = true).trim()
        if (artist.isNotBlank()) {
            Text(artist, color = tokens.palette.inkMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
        }
    }
}

@Composable
private fun EditorialLocalTrackRow(
    track: TrackEntity,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onMore: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(if (isPlaying) SearchBounzeLime.copy(alpha = 0.16f) else Color.Transparent)
                .clickable(onClick = onPlay)
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tokens.palette.surface2)
                    .border(1.3.dp, tokens.palette.borderColor.copy(alpha = 0.42f), RoundedCornerShape(10.dp))
            ) {
                val artModel = track.artUri
                if (artModel != null && artModel.toString().isNotBlank()) {
                    AsyncImage(model = artModel, contentDescription = track.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(22.dp).align(Alignment.Center))
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = track.title,
                    color = tokens.palette.ink,
                    fontFamily = tokens.displayFont,
                    fontSize = 15.sp,
                    fontWeight = if (isPlaying) FontWeight.Black else FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
                val sub = cleanEditorialSubtitle(track.artist, track.album, track.title)
                if (sub.isNotBlank()) {
                    Text(sub, color = tokens.palette.inkMuted, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onMore)
            ) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "More", tint = tokens.palette.inkMuted, modifier = Modifier.size(18.dp))
            }
        }
        HorizontalDivider(color = tokens.palette.borderColor.copy(alpha = 0.14f), thickness = 0.8.dp, modifier = Modifier.padding(start = 82.dp, end = 20.dp))
    }
}

@Composable
private fun EditorialLyricMatchRow(
    track: TrackEntity,
    matchedLine: String,
    query: String,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val highlighted = remember(matchedLine, query) {
        val idx = matchedLine.indexOf(query, ignoreCase = true)
        buildAnnotatedString {
            append('"')
            if (idx >= 0) {
                append(matchedLine.substring(0, idx))
                withStyle(SpanStyle(background = SearchBounzeLime, color = SearchBounzeInkDark, fontWeight = FontWeight.Black)) {
                    append(matchedLine.substring(idx, idx + query.length))
                }
                append(matchedLine.substring(idx + query.length))
            } else {
                append(matchedLine)
            }
            append('"')
        }
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Text(
                text = highlighted,
                color = tokens.palette.ink,
                fontSize = 14.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${track.title} \u2022 ${track.artist}",
                color = tokens.palette.inkMuted,
                fontFamily = tokens.monoFont,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
        }
        HorizontalDivider(color = tokens.palette.borderColor.copy(alpha = 0.14f), thickness = 0.8.dp, modifier = Modifier.padding(horizontal = 20.dp))
    }
}

@Composable
private fun EditorialSheetRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tokens.palette.ink, modifier = Modifier.size(21.dp))
        Text(label, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}
