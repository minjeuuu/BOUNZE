package com.example.orng.ui

import com.example.orng.online.BounzeArtistClickLock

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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.auth.GoogleAccountSnapshot
import com.example.orng.data.LyricsEntity
import com.example.orng.data.PlaylistEntity
import com.example.orng.data.PlaylistTrackCrossRef
import com.example.orng.data.TrackEntity
import com.example.orng.data.TrackSanitizer
import com.example.orng.online.CatalogAlbumCard
import com.example.orng.online.CatalogArtistChipCard
import com.example.orng.online.CatalogVideoCard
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
import java.text.Normalizer
import java.util.Locale

private enum class SearchScope(val label: String, val chipColor: Color) {
    ALL("All", Color(0xFFCCFF00)),
    ONLINE("Online Audio", Color(0xFFFF9DE2)),
    VIDEOS("Video", Color(0xFF7CD4FF)),
    SONGS("Local Songs", Color(0xFFA8F5D4)),
    ALBUMS("Albums", Color(0xFFFFD84D)),
    ARTISTS("Artists", Color(0xFFC7B8FF)),
    FOLDERS("Folders", Color(0xFF8CFF9B)),
    PLAYLISTS("Playlists", Color(0xFFFF9F68)),
    LYRICS("Lyrics", Color(0xFFFFB3EB))
}

private enum class LocalSearchSort(val id: String, val label: String) {
    RELEVANCE("relevance", "RELEVANCE"),
    TITLE("title", "TITLE A-Z"),
    MOST_PLAYED("plays", "MOST PLAYED"),
    DURATION("duration", "DURATION")
}

private enum class OfflineVaultFilter(val label: String) {
    ALL("ALL"),
    AUDIO("M4A"),
    VIDEO("MP4")
}

@OptIn(ExperimentalFoundationApi::class)
private fun Modifier.searchMarquee(): Modifier = this.basicMarquee(
    iterations = Int.MAX_VALUE,
    initialDelayMillis = 850,
    repeatDelayMillis = 1200,
    spacing = MarqueeSpacing(28.dp),
    velocity = 34.dp
)

private fun formatEtaLabel(etaSec: Int): String = when {
    etaSec <= 0 -> ""
    etaSec < 60 -> "${etaSec}s left"
    else -> "${etaSec / 60}m ${etaSec % 60}s left"
}

/**
 * High-Precision Search Relevance & Noise Filter Engine:
 * Filters out reaction videos, interviews, 1-hour loops, tutorials, shorts, and unofficial spam
 *   uploads from Online Tracks unless the user explicitly searched for them.
 * Strictly separates official audio tracks from music videos and live/compilation uploads.
 * Deduplicates & ranks Online Albums and Online Artists by exact/prefix/token match.
 */
private object SearchRelevanceRanker {

    private val nonSongNoiseTerms = listOf(
        "reaction", "reacts to", "review", "interview", "podcast", "unboxing",
        "1 hour", "10 hours", "looped", "slowed", "sped up", "nightcore", "8d audio",
        "karaoke", "instrumental", "tutorial", "guitar lesson", "piano cover",
        "drum cover", "vocal coach", "explained", "meaning", "behind the scenes",
        "making of", "teaser", "trailer", "#shorts", "shorts", "fancam",
        "lyric prank", "mashup", "full album", "megamix", "nonstop"
    )

    private val spamArtistChannelTerms = listOf(
        "lyrics", "lyric", "karaoke", "covers", "nightcore", "8d", "slowed",
        "playlist", "compilation", "top hits", "music box", "reaction", "fancam"
    )

    private val videoIndicatorTerms = listOf(
        "official music video", "official video", "music video", "m/v", " mv",
        "live performance", "concert", "dance practice", "performance video",
        "stage mix", "music bank", "inkigayo", "m countdown", "tiny desk", "vevo live"
    )

    fun normalize(raw: String): String {
        val nfd = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
        return nfd
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9\\s\\u3040-\\u30ff\\u4e00-\\u9fff\\uac00-\\ud7af]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun tokensOf(norm: String): List<String> =
        norm.split(' ').filter { it.length >= 2 }

    private fun upgradeThumbUrl(url: String, videoId: String): String {
        val trimmed = url.trim()
        if (trimmed.isBlank()) {
            return if (videoId.length == 11) "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" else ""
        }
        return when {
            trimmed.contains("/default.jpg") -> trimmed.replace("/default.jpg", "/hqdefault.jpg")
            trimmed.contains("/mqdefault.jpg") -> trimmed.replace("/mqdefault.jpg", "/hqdefault.jpg")
            else -> trimmed
        }
    }

    fun rankOnlineMedia(
        rawItems: List<YtMusicItem>,
        rawQuery: String,
        videosOnly: Boolean
    ): Pair<List<YtMusicItem>, List<YtMusicItem>> {
        if (rawItems.isEmpty()) return emptyList<YtMusicItem>() to emptyList()
        val normQuery = normalize(rawQuery)
        val qTokens = tokensOf(normQuery)
        val queryLow = rawQuery.trim().lowercase(Locale.US)

        val seenVideoIds = mutableSetOf<String>()
        val seenTrackKeys = mutableSetOf<String>()

        val scored = rawItems.mapNotNull { rawItem ->
            if (rawItem.videoId.isBlank() || !seenVideoIds.add(rawItem.videoId)) return@mapNotNull null
            val upgradedItem = rawItem.copy(
                thumbnailUrl = upgradeThumbUrl(rawItem.thumbnailUrl, rawItem.videoId)
            )
            val normTitle = normalize(upgradedItem.title)
            val normArtist = normalize(upgradedItem.artist)
            val normAlbum = normalize(upgradedItem.album)
            val combined = "$normTitle $normArtist $normAlbum"
            val rawLower = "${upgradedItem.title} ${upgradedItem.artist} ${upgradedItem.album}".lowercase(Locale.US)

            // Gentle ranking preference for studio masters while KEEPING non-official covers, live stages, remixes,
            // slowed/reverb, lyric videos & fan uploads 100% visible and playable
            var noisePenalty = 0
            for (term in nonSongNoiseTerms) {
                if (rawLower.contains(term) && !queryLow.contains(term)) {
                    noisePenalty += 14
                }
            }

            // Only gently down-rank ultra-short (<15s) or >45min compilations
            val dur = upgradedItem.durationSec
            if (!videosOnly && dur > 0L) {
                if (dur < 15L) noisePenalty += 35
                if (dur > 2_700L) noisePenalty += 40
            }

            var score = 100 - noisePenalty
            if (normQuery.isNotBlank()) {
                when {
                    normTitle == normQuery -> score += 160
                    normTitle.startsWith(normQuery) -> score += 105
                    normTitle.contains(normQuery) -> score += 75
                }
                when {
                    normArtist == normQuery -> score += 120
                    normArtist.startsWith(normQuery) -> score += 80
                    normArtist.contains(normQuery) -> score += 55
                }
                if (qTokens.isNotEmpty()) {
                    val matchedTokens = qTokens.count { tok -> combined.contains(tok) }
                    score += matchedTokens * 28
                    if (matchedTokens == qTokens.size) score += 45
                    if (matchedTokens == 0) score -= 85
                }
            }

            // Song-like duration sweet spot (1m 15s .. 7m 30s)
            if (dur in 75L..450L) score += 28

            // Official studio master & verified accurate metadata priority
            val hasCleanAlbum = upgradedItem.album.isNotBlank() &&
                !upgradedItem.album.equals("YouTube Music", ignoreCase = true) &&
                !upgradedItem.album.equals("Official Video", ignoreCase = true) &&
                !upgradedItem.album.equals("Music Video", ignoreCase = true)
            val isOfficialStudioRelease = !upgradedItem.isVideo && (
                upgradedItem.album.equals("Official Audio", ignoreCase = true) ||
                    upgradedItem.artist.endsWith("- Topic", ignoreCase = true) ||
                    hasCleanAlbum
                )
            if (isOfficialStudioRelease) {
                score += 110
            }
            if (hasCleanAlbum) {
                score += 45
            }
            // Down-rank unofficial lyric/fan/cover channels when an official release exists
            val isUnofficialChannel = spamArtistChannelTerms.any { term -> normArtist.contains(term) }
            if (isUnofficialChannel && !queryLow.contains("lyric") && !queryLow.contains("cover") && !queryLow.contains("karaoke")) {
                score -= 75
            }
            // Clean metadata reward: title does not contain messy channel spam brackets like "[Lyrics]" or "(Official MV)"
            val hasMessyVideoBracket = rawLower.contains("lyrics") ||
                rawLower.contains("lyric video") ||
                rawLower.contains("color coded") ||
                rawLower.contains("audio only") ||
                rawLower.contains("hd audio")
            if (hasMessyVideoBracket && !queryLow.contains("lyric")) {
                score -= 48
            }

            val looksLikeVideo = videosOnly ||
                upgradedItem.isVideo ||
                videoIndicatorTerms.any { kw -> rawLower.contains(kw) }

            val normalizedKey = if (upgradedItem.videoId.length == 11) {
                "vid_${upgradedItem.videoId}|$looksLikeVideo"
            } else {
                "${normArtist.take(24)}|${normTitle.take(36)}|$looksLikeVideo"
            }
            if (!seenTrackKeys.add(normalizedKey)) return@mapNotNull null

            Triple(upgradedItem.copy(isVideo = looksLikeVideo), score, looksLikeVideo)
        }

        if (videosOnly) {
            val vids = scored
                .sortedByDescending { it.second }
                .map { it.first }
            return emptyList<YtMusicItem>() to vids
        }

        // Keep both official studio releases (ranked highest) and non-official covers/live/alternates accessible
        val tracks = scored
            .filter { !it.third }
            .sortedByDescending { it.second }
            .map { it.first }

        val videos = scored
            .filter { it.third }
            .sortedByDescending { it.second }
            .map { it.first }

        return tracks to videos
    }

    fun rankOnlineAlbums(rawAlbums: List<YtAlbumItem>, rawQuery: String): List<YtAlbumItem> {
        if (rawAlbums.isEmpty()) return emptyList()
        val normQuery = normalize(rawQuery)
        val qTokens = tokensOf(normQuery)
        val seenIds = mutableSetOf<String>()
        val seenTitles = mutableSetOf<String>()

        return rawAlbums
            .filter { alb ->
                alb.title.isNotBlank() &&
                    seenIds.add(alb.browseId.ifBlank { alb.title }) &&
                    seenTitles.add(normalize(alb.title))
            }
            .sortedByDescending { alb ->
                val nt = normalize(alb.title)
                var score = 50
                if (normQuery.isNotBlank()) {
                    when {
                        nt == normQuery -> score += 150
                        nt.startsWith(normQuery) -> score += 95
                        nt.contains(normQuery) -> score += 65
                    }
                    if (qTokens.isNotEmpty()) {
                        val hits = qTokens.count { nt.contains(it) }
                        score += hits * 30
                        if (hits == qTokens.size) score += 40
                    }
                }
                score
            }
            .take(16)
    }

    fun rankOnlineArtists(rawArtists: List<YtArtistItem>, rawQuery: String): List<YtArtistItem> {
        if (rawArtists.isEmpty()) return emptyList()
        val normQuery = normalize(rawQuery)
        val qTokens = tokensOf(normQuery)
        val queryLow = rawQuery.trim().lowercase(Locale.US)
        val seenIds = mutableSetOf<String>()
        val seenNames = mutableSetOf<String>()

        return rawArtists
            .filter { art ->
                val cleanName = art.name.trim()
                val lowName = cleanName.lowercase(Locale.US)
                val isSpamChannel = spamArtistChannelTerms.any { term ->
                    lowName.contains(term) && !queryLow.contains(term)
                }
                cleanName.isNotBlank() &&
                    !isSpamChannel &&
                    seenIds.add(art.browseId.ifBlank { cleanName }) &&
                    seenNames.add(normalize(cleanName))
            }
            .sortedByDescending { art ->
                val nn = normalize(art.name)
                var score = 60
                if (normQuery.isNotBlank()) {
                    when {
                        nn == normQuery -> score += 180
                        nn.startsWith(normQuery) -> score += 110
                        nn.contains(normQuery) -> score += 75
                    }
                    if (qTokens.isNotEmpty()) {
                        val hits = qTokens.count { nn.contains(it) }
                        score += hits * 32
                        if (hits == qTokens.size) score += 45
                    }
                }
                score
            }
            .take(14)
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun SearchTabScreen(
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
    BounzePerfectedSearchTabScreen(
        tracks = tracks,
        lyrics = lyrics,
        playlists = playlists,
        playlistRefs = playlistRefs,
        currentTrackId = currentTrackId,
        companionBuddyId = companionBuddyId,
        googleAccount = googleAccount,
        offlineDownloads = offlineDownloads,
        activeDownloads = activeDownloads,
        recentSearchesJson = recentSearchesJson,
        onSaveRecentSearches = onSaveRecentSearches,
        onPlayTrack = onPlayTrack,
        onPlayNext = onPlayNext,
        onAddToQueue = onAddToQueue,
        onToggleFavorite = onToggleFavorite,
        onEditTags = onEditTags,
        onPickFiles = onPickFiles,
        onSignInGoogle = onSignInGoogle,
        onPlayYouTubeAudio = onPlayYouTubeAudio,
        onWatchYouTubeVideo = onWatchYouTubeVideo,
        onSaveYouTubeTrack = onSaveYouTubeTrack,
        onDownloadYouTubeMedia = onDownloadYouTubeMedia,
        onOpenSongDetector = onOpenSongDetector,
        onOpenNowPlaying = onOpenNowPlaying
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OnlineTrackResultRow(
    item: YtMusicItem,
    isAudioSaved: Boolean,
    isVideoSaved: Boolean,
    activeTask: DownloadTaskProgress?,
    onPlayAudio: () -> Unit,
    onWatchVideo: () -> Unit,
    onLongPress: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Box(modifier = Modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 3.dp, y = 3.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(tokens.shadowColor)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(tokens.palette.surface)
                .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
                .combinedClickable(
                    onClick = if (item.isVideo) onWatchVideo else onPlayAudio,
                    onLongClick = onLongPress
                )
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF14151C))
                        .border(2.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                ) {
                    AsyncImage(
                        model = item.thumbnailUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (isAudioSaved || isVideoSaved) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .background(Color(0xFFCCFF00))
                                .padding(2.dp)
                        ) {
                            Icon(
                                Icons.Rounded.OfflinePin,
                                contentDescription = "Saved offline",
                                tint = Color(0xFF111111),
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                    if (item.durationSec > 0L) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .background(Color(0xD9111111))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = formatDurationMs(item.durationSec * 1000L),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 8.sp
                                ),
                                color = Color.White
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                        color = tokens.palette.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (item.album.isNotBlank() && !item.album.equals("Official Audio", ignoreCase = true)) {
                            "${item.artist} | ${item.album}"
                        } else {
                            item.artist
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = tokens.palette.inkMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.viewsText.isNotBlank()) {
                        Text(
                            text = item.viewsText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontSize = 9.sp
                            ),
                            color = tokens.palette.accent,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color(0xFFCCFF00))
                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                        .bouncyClick(onPlayAudio),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play Audio",
                        tint = Color(0xFF111111),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color(0xFF7CD4FF))
                        .border(2.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                        .bouncyClick(onWatchVideo),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OndemandVideo,
                        contentDescription = "Watch Video",
                        tint = Color(0xFF111111),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (activeTask != null) {
                val etaText = formatEtaLabel(activeTask.etaSeconds)
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = buildString {
                            append(activeTask.status.uppercase(Locale.US))
                            if (etaText.isNotBlank()) append(" | ${etaText.uppercase(Locale.US)}")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 8.5.sp
                        ),
                        color = tokens.palette.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(tokens.palette.surface2)
                            .border(1.dp, tokens.palette.ink, RoundedCornerShape(3.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(
                                    if (activeTask.progress >= 0f) activeTask.progress.coerceIn(0.05f, 1f) else 0.45f
                                )
                                .background(Color(0xFFCCFF00))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchHighlightedSnippet(
    snippet: String,
    query: String,
    highlightColor: Color,
    baseColor: Color
) {
    val q = query.trim()
    val idx = if (q.isEmpty()) -1 else snippet.indexOf(q, ignoreCase = true)
    if (idx < 0) {
        Text(
            text = snippet,
            style = MaterialTheme.typography.labelSmall,
            color = baseColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        return
    }
    val annotated = buildAnnotatedString {
        append(snippet.substring(0, idx))
        withStyle(SpanStyle(color = highlightColor, fontWeight = FontWeight.Black)) {
            append(snippet.substring(idx, idx + q.length))
        }
        append(snippet.substring(idx + q.length))
    }
    Text(
        text = annotated,
        style = MaterialTheme.typography.labelSmall,
        color = baseColor,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SearchTopStreamSpotlightCard(
    item: YtMusicItem,
    isSavedOffline: Boolean,
    activeTask: DownloadTaskProgress?,
    onPlayAudio: () -> Unit,
    onWatchVideo: () -> Unit,
    onLongPress: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Box(modifier = Modifier.fillMaxWidth().padding(end = 5.dp, bottom = 5.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 5.dp, y = 5.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(tokens.shadowColor)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF13151F))
                .border(2.6.dp, tokens.palette.ink, RoundedCornerShape(18.dp))
                .combinedClickable(
                    onClick = onPlayAudio,
                    onLongClick = onLongPress
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
            ) {
                if (item.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = item.thumbnailUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color(0x550A0B10),
                                0.50f to Color(0x280A0B10),
                                1.0f to Color(0xF013151F)
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OrngPillBadge(
                        text = "TOP TRACK",
                        bgColor = Color(0xFFCCFF00),
                        contentColor = Color(0xFF111111),
                        useMono = true
                    )
                    if (isSavedOffline) {
                        OrngPillBadge(
                            text = "OFFLINE READY",
                            bgColor = Color(0xFF8CFF9B),
                            contentColor = Color(0xFF111111),
                            useMono = true
                        )
                    } else if (item.durationSec > 0L) {
                        OrngPillBadge(
                            text = formatDurationMs(item.durationSec * 1000L),
                            bgColor = Color(0xCC111111),
                            contentColor = Color.White,
                            useMono = true
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.fillMaxWidth().searchMarquee(),
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = buildString {
                            append(item.artist)
                            if (item.album.isNotBlank() && !item.album.equals("Official Audio", ignoreCase = true)) {
                                append(" | ${item.album}")
                            }
                            if (item.viewsText.isNotBlank()) append(" | ${item.viewsText}")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color(0xFFCCFF00),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.fillMaxWidth().searchMarquee(),
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (activeTask != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF252836))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(
                                if (activeTask.progress >= 0f) activeTask.progress.coerceIn(0.05f, 1f) else 0.45f
                            )
                            .background(Color(0xFFCCFF00))
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BrutalMechanicalButton(
                    onClick = onPlayAudio,
                    containerColor = Color(0xFFCCFF00),
                    shadowOffset = 2.dp,
                    cornerRadius = 10.dp,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 9.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.Headphones, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                        Text(
                            "AUDIO",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.5.sp
                            ),
                            color = Color(0xFF111111)
                        )
                    }
                }
                BrutalMechanicalButton(
                    onClick = onWatchVideo,
                    containerColor = Color(0xFF7CD4FF),
                    shadowOffset = 2.dp,
                    cornerRadius = 10.dp,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 9.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.OndemandVideo, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                        Text(
                            "VIDEO",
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
