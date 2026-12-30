package com.example.orng.ui.studio

import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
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
import com.example.orng.online.BounzeArchivalDiscographyEngine
import com.example.orng.online.BounzeArtistClickLock
import com.example.orng.online.DownloadTaskProgress
import com.example.orng.online.OfflineDownloadItem
import com.example.orng.online.StreamAlbumDetailScreen
import com.example.orng.online.StreamArtistDetailScreen
import com.example.orng.online.YouTubeCatalogService
import com.example.orng.online.YouTubeMusicService
import com.example.orng.online.YtAlbumItem
import com.example.orng.online.YtArtistItem
import com.example.orng.online.YtMusicItem
import com.example.orng.ui.BounzeMascotCanvas
import com.example.orng.ui.BounzyMood
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.Normalizer
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// ============================================================================
// SECTION 1: EDITORIAL SEARCH STUDIO MODELS, CATALOGS & RANKING ENGINE
// ============================================================================

private enum class StudioSearchScope(
    val id: String,
    val label: String,
    val icon: ImageVector
) {
    ALL("all", "All", Icons.Rounded.GridView),
    SONGS("songs", "Songs", Icons.Rounded.MusicNote),
    ALBUMS("albums", "Albums", Icons.Rounded.Album),
    ARTISTS("artists", "Artists", Icons.Rounded.Person),
    VIDEOS("videos", "Videos", Icons.Rounded.OndemandVideo),
    LOCAL("local", "Local", Icons.Rounded.Folder),
    LYRICS("lyrics", "Lyrics", Icons.Rounded.Lyrics),
    PLAYLISTS("playlists", "Playlists", Icons.Rounded.PlaylistPlay)
}

private enum class StudioLocalSortMode(val label: String) {
    RELEVANCE("Best Match"),
    TITLE_AZ("Title A-Z"),
    MOST_PLAYED("Most Played"),
    DURATION("Duration")
}

private enum class StudioGenreMotif {
    POP_PRISM,
    KPOP_LIGHTBEAM,
    CPOP_LANTERN_WAVE,
    JPOP_CITY_GRID,
    EUROVISION_STARBURST,
    RNB_VELVET_RINGS,
    INDIE_TAPE_REELS,
    HIPHOP_BASS_CONES,
    ELECTRONIC_OSCILLATOR,
    LOFI_VINYL_RAIN,
    CLASSICAL_STRINGS,
    ACOUSTIC_RESONATOR
}

private data class StudioGenreTile(
    val id: String,
    val title: String,
    val subtitle: String,
    val searchQuery: String,
    val eraBadge: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val motif: StudioGenreMotif
)

private data class StudioEraFilterChip(
    val id: String,
    val label: String,
    val querySuffix: String,
    val accentTint: Color
)

private data class StudioScoredLocalTrack(
    val track: TrackEntity,
    val score: Int,
    val matchReason: String
)

private data class StudioLyricMatch(
    val track: TrackEntity,
    val matchedLine: String,
    val beforeLine: String,
    val afterLine: String,
    val timestampMs: Long,
    val score: Int
)

private data class StudioPlaylistMatch(
    val playlist: PlaylistEntity,
    val trackCount: Int,
    val tracks: List<TrackEntity>,
    val score: Int,
    val matchReason: String
)

private data class StudioAlbumEntry(
    val album: YtAlbumItem,
    val isArchival: Boolean = false,
    val score: Int = 0
)

private sealed class StudioTopHeroMatch {
    data class ArtistMatch(val artist: YtArtistItem, val score: Int) : StudioTopHeroMatch()
    data class AlbumMatch(val entry: StudioAlbumEntry, val score: Int) : StudioTopHeroMatch()
    data class OnlineSongMatch(val item: YtMusicItem, val score: Int) : StudioTopHeroMatch()
    data class LocalTrackMatch(val track: TrackEntity, val score: Int) : StudioTopHeroMatch()
    data class VideoMatch(val item: YtMusicItem, val score: Int) : StudioTopHeroMatch()
}

private data class StudioUnifiedSearchResults(
    val query: String = "",
    val localTracks: List<StudioScoredLocalTrack> = emptyList(),
    val lyricMatches: List<StudioLyricMatch> = emptyList(),
    val playlistMatches: List<StudioPlaylistMatch> = emptyList(),
    val onlineSongs: List<YtMusicItem> = emptyList(),
    val onlineAlbums: List<StudioAlbumEntry> = emptyList(),
    val onlineArtists: List<YtArtistItem> = emptyList(),
    val onlineVideos: List<YtMusicItem> = emptyList(),
    val topHero: StudioTopHeroMatch? = null,
    val playlistImportTitle: String? = null,
    val playlistImportItems: List<YtMusicItem> = emptyList(),
    val isOnlineLoading: Boolean = false,
    val hasCompletedOnline: Boolean = false,
    val networkNotice: String? = null
) {
    val totalOnlineCount: Int
        get() = onlineSongs.size + onlineAlbums.size + onlineArtists.size + onlineVideos.size
    val totalLocalCount: Int
        get() = localTracks.size + lyricMatches.size + playlistMatches.size
    val isCompletelyEmpty: Boolean
        get() = !isOnlineLoading &&
            localTracks.isEmpty() &&
            lyricMatches.isEmpty() &&
            playlistMatches.isEmpty() &&
            onlineSongs.isEmpty() &&
            onlineAlbums.isEmpty() &&
            onlineArtists.isEmpty() &&
            onlineVideos.isEmpty() &&
            playlistImportItems.isEmpty()
}

private val studioGenreDiscoveryCatalog: List<StudioGenreTile> = listOf(
    StudioGenreTile(
        id = "pop",
        title = "Pop",
        subtitle = "Chart hooks & glossy synths",
        searchQuery = "Pop hits official audio",
        eraBadge = "CHARTS",
        primaryColor = Color(0xFFFF3E7F),
        secondaryColor = Color(0xFFFFB8D0),
        motif = StudioGenreMotif.POP_PRISM
    ),
    StudioGenreTile(
        id = "kpop",
        title = "K-Pop",
        subtitle = "Seoul stages & group eras",
        searchQuery = "K-Pop official audio",
        eraBadge = "SEOUL",
        primaryColor = Color(0xFF7B4BFF),
        secondaryColor = Color(0xFF53E5FF),
        motif = StudioGenreMotif.KPOP_LIGHTBEAM
    ),
    StudioGenreTile(
        id = "cpop",
        title = "C-Pop / Mandopop",
        subtitle = "Mandarin ballads & C-wave",
        searchQuery = "Mandopop C-Pop official audio",
        eraBadge = "MANDOPOP",
        primaryColor = Color(0xFFE63946),
        secondaryColor = Color(0xFFFFCA3A),
        motif = StudioGenreMotif.CPOP_LANTERN_WAVE
    ),
    StudioGenreTile(
        id = "jpop",
        title = "J-Pop & City Pop",
        subtitle = "Tokyo twilight & 80s groove",
        searchQuery = "J-Pop City Pop official audio",
        eraBadge = "TOKYO",
        primaryColor = Color(0xFF0096C7),
        secondaryColor = Color(0xFFFF70A6),
        motif = StudioGenreMotif.JPOP_CITY_GRID
    ),
    StudioGenreTile(
        id = "eurovision",
        title = "Eurovision & JESC",
        subtitle = "Grand finals & archival cuts",
        searchQuery = "Eurovision Song Contest official",
        eraBadge = "STAGE",
        primaryColor = Color(0xFF2B59FF),
        secondaryColor = Color(0xFFFFD60A),
        motif = StudioGenreMotif.EUROVISION_STARBURST
    ),
    StudioGenreTile(
        id = "rnb",
        title = "R&B / Neo-Soul",
        subtitle = "Warm chords & velvet vocals",
        searchQuery = "R&B Neo-Soul official audio",
        eraBadge = "SOUL",
        primaryColor = Color(0xFF9B2265),
        secondaryColor = Color(0xFFF4A261),
        motif = StudioGenreMotif.RNB_VELVET_RINGS
    ),
    StudioGenreTile(
        id = "indie",
        title = "Indie & Alt",
        subtitle = "Tape guitars & bedroom records",
        searchQuery = "Indie Alternative official audio",
        eraBadge = "ALT",
        primaryColor = Color(0xFF2A9D8F),
        secondaryColor = Color(0xFFE9C46A),
        motif = StudioGenreMotif.INDIE_TAPE_REELS
    ),
    StudioGenreTile(
        id = "hiphop",
        title = "Hip-Hop",
        subtitle = "808 sub-bass & lyricists",
        searchQuery = "Hip-Hop Rap official audio",
        eraBadge = "808",
        primaryColor = Color(0xFFFF6B00),
        secondaryColor = Color(0xFFFFD166),
        motif = StudioGenreMotif.HIPHOP_BASS_CONES
    ),
    StudioGenreTile(
        id = "electronic",
        title = "Electronic",
        subtitle = "House, synthwave & club sets",
        searchQuery = "Electronic Dance synthwave",
        eraBadge = "CLUB",
        primaryColor = Color(0xFF00B4D8),
        secondaryColor = Color(0xFF80FFDB),
        motif = StudioGenreMotif.ELECTRONIC_OSCILLATOR
    ),
    StudioGenreTile(
        id = "lofi",
        title = "Lo-Fi",
        subtitle = "Late-night study & vinyl dust",
        searchQuery = "Lo-Fi chill beats instrumental",
        eraBadge = "CHILL",
        primaryColor = Color(0xFF5E548E),
        secondaryColor = Color(0xFFBE95C4),
        motif = StudioGenreMotif.LOFI_VINYL_RAIN
    ),
    StudioGenreTile(
        id = "classical",
        title = "Classical & OST",
        subtitle = "Orchestral scores & cinema",
        searchQuery = "Film OST Classical orchestra",
        eraBadge = "SCORE",
        primaryColor = Color(0xFFB5832D),
        secondaryColor = Color(0xFFF2D492),
        motif = StudioGenreMotif.CLASSICAL_STRINGS
    ),
    StudioGenreTile(
        id = "acoustic",
        title = "Acoustic",
        subtitle = "Unplugged sessions & folk",
        searchQuery = "Acoustic unplugged live session",
        eraBadge = "LIVE",
        primaryColor = Color(0xFF6B8E23),
        secondaryColor = Color(0xFFDDE5B6),
        motif = StudioGenreMotif.ACOUSTIC_RESONATOR
    )
)

private val studioEraQuickChips: List<StudioEraFilterChip> = listOf(
    StudioEraFilterChip("2020s", "2020s Hits", "2024 2025 official audio", Color(0xFF6C5CE7)),
    StudioEraFilterChip("2010s", "2010s Classics", "2010s pop hits official", Color(0xFFFF4D8D)),
    StudioEraFilterChip("2000s", "2000s Throwback", "2000s hits official audio", Color(0xFF00A8E8)),
    StudioEraFilterChip("90s", "90s Gold", "1990s classic songs official", Color(0xFFE67E22)),
    StudioEraFilterChip("80s", "80s Neon", "1980s city pop synth hits", Color(0xFF00B894)),
    StudioEraFilterChip("live", "Live Stages", "live concert performance", Color(0xFFE84393)),
    StudioEraFilterChip("ost", "Anime & Film OST", "soundtrack OST official", Color(0xFFD4AC0D)),
    StudioEraFilterChip("jesc", "JESC Archive", "Junior Eurovision Song Contest", Color(0xFF2980B9))
)

private object StudioSearchEngine {

    private val lrcTimestampRegex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?]""")
    private val enhancedInlineTagRegex = Regex("""<\d{1,2}:\d{2}(?:\.\d{1,3})?>""")
    private val diacriticsRegex = Regex("""\p{InCombiningDiacriticalMarks}+""")
    private val nonIndexableRegex = Regex("""[^a-z0-9\s\u3040-\u30ff\u4e00-\u9fff\uac00-\ud7af]""")
    private val multiSpaceRegex = Regex("""\s+""")

    private val softNoiseKeywords = listOf(
        "reaction", "reacts to", "review", "interview", "podcast", "unboxing",
        "1 hour", "10 hours", "looped", "8d audio", "karaoke", "tutorial",
        "guitar lesson", "piano tutorial", "drum cover", "vocal coach",
        "explained", "behind the scenes", "teaser", "trailer", "#shorts",
        "fancam", "megamix", "nonstop"
    )

    private val unofficialChannelKeywords = listOf(
        "lyrics", "lyric", "karaoke", "nightcore", "slowed", "8d",
        "compilation", "top hits", "reaction", "fancam", "music box"
    )

    private val musicVideoIndicators = listOf(
        "official music video", "official video", "music video", "m/v", " mv",
        "live performance", "concert", "dance practice", "performance video",
        "stage mix", "tiny desk", "vevo live"
    )

    fun normalize(raw: String): String {
        if (raw.isBlank()) return ""
        val decomposed = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
        return multiSpaceRegex.replace(
            nonIndexableRegex.replace(
                diacriticsRegex.replace(decomposed, "").lowercase(Locale.US),
                " "
            ),
            " "
        ).trim()
    }

    fun tokenize(norm: String): List<String> =
        norm.split(' ').filter { it.length >= 2 || it.any { ch -> ch.code >= 0x3040 } }

    fun resolveThumbnailUrl(rawUrl: String, videoId: String): String {
        val clean = rawUrl.trim()
        if (clean.isBlank()) {
            return if (videoId.length == 11) "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" else ""
        }
        return when {
            clean.contains("/default.jpg") -> clean.replace("/default.jpg", "/hqdefault.jpg")
            clean.contains("/mqdefault.jpg") -> clean.replace("/mqdefault.jpg", "/hqdefault.jpg")
            else -> clean
        }
    }

    fun searchLocalTracks(
        tracks: List<TrackEntity>,
        rawQuery: String,
        sortMode: StudioLocalSortMode
    ): List<StudioScoredLocalTrack> {
        val normQuery = normalize(rawQuery)
        if (normQuery.isBlank() || tracks.isEmpty()) return emptyList()
        val tokens = tokenize(normQuery)

        val scored = tracks.mapNotNull { track ->
            val nTitle = normalize(track.title)
            val nArtist = normalize(track.artist)
            val nAlbum = normalize(track.album)
            val nFolder = normalize(track.folderLabel)
            val nGenre = normalize(track.genre)
            val combined = "$nTitle $nArtist $nAlbum $nFolder $nGenre ${track.year} ${track.codec.lowercase(Locale.US)}"

            var score = 0
            var reason = ""

            when {
                nTitle == normQuery -> {
                    score += 240
                    reason = "Exact title"
                }
                nTitle.startsWith(normQuery) -> {
                    score += 165
                    reason = "Title match"
                }
                nTitle.contains(normQuery) -> {
                    score += 120
                    reason = "Title match"
                }
            }

            when {
                nArtist == normQuery -> {
                    score += 190
                    if (reason.isEmpty()) reason = "Artist match"
                }
                nArtist.startsWith(normQuery) -> {
                    score += 130
                    if (reason.isEmpty()) reason = "Artist match"
                }
                nArtist.contains(normQuery) -> {
                    score += 95
                    if (reason.isEmpty()) reason = "Artist match"
                }
            }

            if (nAlbum.contains(normQuery)) {
                score += if (nAlbum == normQuery) 125 else 72
                if (reason.isEmpty()) reason = "Album"
            }

            if (nFolder.contains(normQuery)) {
                score += 55
                if (reason.isEmpty()) reason = "Folder: ${track.folderLabel}"
            }

            if (nGenre.contains(normQuery)) {
                score += 50
                if (reason.isEmpty()) reason = "Genre: ${track.genre}"
            }

            if (tokens.isNotEmpty()) {
                val hits = tokens.count { tok -> combined.contains(tok) }
                if (hits > 0) {
                    score += hits * 32
                    if (hits == tokens.size) score += 48
                    if (reason.isEmpty()) reason = "Metadata match"
                }
            }

            if (score <= 0) return@mapNotNull null

            if (track.isFavorite) score += 16
            if (track.isHiRes) score += 8
            if (track.playCount > 0) score += min(track.playCount, 20)

            StudioScoredLocalTrack(
                track = track,
                score = score,
                matchReason = reason.ifBlank { "Local library" }
            )
        }

        return when (sortMode) {
            StudioLocalSortMode.RELEVANCE -> scored.sortedByDescending { it.score }
            StudioLocalSortMode.TITLE_AZ -> scored.sortedBy { it.track.title.lowercase(Locale.US) }
            StudioLocalSortMode.MOST_PLAYED -> scored.sortedByDescending { it.track.playCount }
            StudioLocalSortMode.DURATION -> scored.sortedByDescending { it.track.durationMs }
        }
    }

    fun searchLyricsFullText(
        lyrics: List<LyricsEntity>,
        tracksById: Map<String, TrackEntity>,
        rawQuery: String
    ): List<StudioLyricMatch> {
        val normQuery = normalize(rawQuery)
        if (normQuery.length < 2 || lyrics.isEmpty()) return emptyList()
        val tokens = tokenize(normQuery)

        val results = mutableListOf<StudioLyricMatch>()

        for (entity in lyrics) {
            val track = tracksById[entity.trackId] ?: continue
            val rawLines = entity.lrcText.lineSequence()
                .map { raw ->
                    val tsMatch = lrcTimestampRegex.find(raw)
                    val tsMs = if (tsMatch != null) {
                        val minVal = tsMatch.groupValues[1].toLongOrNull() ?: 0L
                        val secVal = tsMatch.groupValues[2].toLongOrNull() ?: 0L
                        val fracStr = tsMatch.groupValues.getOrNull(3).orEmpty()
                        val fracMs = when (fracStr.length) {
                            1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                            2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                            3 -> fracStr.toLongOrNull() ?: 0L
                            else -> 0L
                        }
                        minVal * 60_000L + secVal * 1_000L + fracMs
                    } else {
                        -1L
                    }
                    val cleaned = enhancedInlineTagRegex
                        .replace(lrcTimestampRegex.replace(raw, ""), "")
                        .trim()
                    tsMs to cleaned
                }
                .filter { (_, line) ->
                    line.isNotBlank() &&
                        !line.startsWith("[ti:", ignoreCase = true) &&
                        !line.startsWith("[ar:", ignoreCase = true) &&
                        !line.startsWith("[al:", ignoreCase = true) &&
                        !line.startsWith("[by:", ignoreCase = true)
                }
                .toList()

            if (rawLines.isEmpty()) continue

            var bestIdx = -1
            var bestScore = 0

            for (idx in rawLines.indices) {
                val lineText = rawLines[idx].second
                val normLine = normalize(lineText)
                if (normLine.isBlank()) continue

                var score = 0
                if (normLine.contains(normQuery)) {
                    score += 180
                    if (normLine == normQuery) score += 60
                } else if (tokens.size >= 2) {
                    val hits = tokens.count { normLine.contains(it) }
                    if (hits == tokens.size) {
                        score += 120
                    } else if (hits >= max(2, tokens.size - 1)) {
                        score += hits * 34
                    }
                }

                if (score > bestScore) {
                    bestScore = score
                    bestIdx = idx
                }
            }

            if (bestIdx >= 0 && bestScore > 0) {
                val bestLine = rawLines[bestIdx]
                val prev = rawLines.getOrNull(bestIdx - 1)?.second.orEmpty()
                val next = rawLines.getOrNull(bestIdx + 1)?.second.orEmpty()
                results.add(
                    StudioLyricMatch(
                        track = track,
                        matchedLine = bestLine.second,
                        beforeLine = prev,
                        afterLine = next,
                        timestampMs = bestLine.first,
                        score = bestScore + if (track.isFavorite) 12 else 0
                    )
                )
            }
        }

        return results.sortedByDescending { it.score }.take(30)
    }

    fun searchLocalPlaylists(
        playlists: List<PlaylistEntity>,
        refs: List<PlaylistTrackCrossRef>,
        tracksById: Map<String, TrackEntity>,
        rawQuery: String
    ): List<StudioPlaylistMatch> {
        val normQuery = normalize(rawQuery)
        if (normQuery.isBlank() || playlists.isEmpty()) return emptyList()
        val tokens = tokenize(normQuery)
        val refsByPlaylist = refs.groupBy { it.playlistId }

        return playlists.mapNotNull { playlist ->
            val playlistTracks = refsByPlaylist[playlist.id]
                .orEmpty()
                .sortedBy { it.position }
                .mapNotNull { tracksById[it.trackId] }

            val normName = normalize(playlist.name)
            var score = 0
            var reason = ""

            when {
                normName == normQuery -> {
                    score += 200
                    reason = "Exact playlist"
                }
                normName.startsWith(normQuery) -> {
                    score += 145
                    reason = "Playlist name"
                }
                normName.contains(normQuery) -> {
                    score += 105
                    reason = "Playlist name"
                }
            }

            val matchingTrackCount = playlistTracks.count { t ->
                val combined = normalize("${t.title} ${t.artist} ${t.album}")
                combined.contains(normQuery) || (tokens.isNotEmpty() && tokens.all { combined.contains(it) })
            }
            if (matchingTrackCount > 0) {
                score += min(matchingTrackCount * 24, 90)
                if (reason.isEmpty()) {
                    reason = if (matchingTrackCount == 1) "Contains 1 matching track" else "Contains $matchingTrackCount matching tracks"
                }
            }

            if (score <= 0) return@mapNotNull null

            StudioPlaylistMatch(
                playlist = playlist,
                trackCount = playlistTracks.size,
                tracks = playlistTracks,
                score = score,
                matchReason = reason.ifBlank { "Local playlist" }
            )
        }.sortedByDescending { it.score }
    }

    fun rankOnlineSongs(
        rawSongs: List<YtMusicItem>,
        archivalTracks: List<YtMusicItem>,
        rawQuery: String
    ): List<YtMusicItem> {
        val combinedRaw = rawSongs + archivalTracks
        if (combinedRaw.isEmpty()) return emptyList()
        val normQuery = normalize(rawQuery)
        val tokens = tokenize(normQuery)
        val queryLow = rawQuery.trim().lowercase(Locale.US)

        val seenVideoIds = mutableSetOf<String>()
        val seenKeys = mutableSetOf<String>()

        return combinedRaw.mapNotNull { rawItem ->
            val vid = rawItem.videoId.trim()
            if (vid.isBlank() || !seenVideoIds.add(vid)) return@mapNotNull null
            val item = rawItem.copy(
                thumbnailUrl = resolveThumbnailUrl(rawItem.thumbnailUrl, vid)
            )
            val normTitle = normalize(item.title)
            val normArtist = normalize(item.artist)
            val normAlbum = normalize(item.album)
            val combinedText = "$normTitle $normArtist $normAlbum"
            val rawLower = "${item.title} ${item.artist} ${item.album}".lowercase(Locale.US)

            val dedupKey = "${normArtist.take(22)}|${normTitle.take(36)}"
            if (normTitle.isNotBlank() && !seenKeys.add(dedupKey)) return@mapNotNull null

            var score = 100
            for (term in softNoiseKeywords) {
                if (rawLower.contains(term) && !queryLow.contains(term)) {
                    score -= 18
                }
            }

            if (item.durationSec in 70L..460L) score += 28
            else if (item.durationSec in 1L..14L) score -= 40
            else if (item.durationSec > 2700L) score -= 45

            if (normQuery.isNotBlank()) {
                when {
                    normTitle == normQuery -> score += 175
                    normTitle.startsWith(normQuery) -> score += 112
                    normTitle.contains(normQuery) -> score += 78
                }
                when {
                    normArtist == normQuery -> score += 130
                    normArtist.startsWith(normQuery) -> score += 88
                    normArtist.contains(normQuery) -> score += 60
                }
                if (tokens.isNotEmpty()) {
                    val hits = tokens.count { combinedText.contains(it) }
                    score += hits * 30
                    if (hits == tokens.size) score += 50
                    if (hits == 0) score -= 80
                }
            }

            val hasStudioAlbum = item.album.isNotBlank() &&
                !item.album.equals("YouTube Music", ignoreCase = true) &&
                !item.album.equals("Official Video", ignoreCase = true)
            if (!item.isVideo && (hasStudioAlbum || item.album.equals("Official Audio", ignoreCase = true))) {
                score += 92
            }

            val isUnofficial = unofficialChannelKeywords.any { normArtist.contains(it) }
            if (isUnofficial && !queryLow.contains("lyric") && !queryLow.contains("cover")) {
                score -= 65
            }

            item.copy(isVideo = false) to score
        }
            .sortedByDescending { it.second }
            .map { it.first }
            .take(24)
    }

    fun rankOnlineVideos(rawVideos: List<YtMusicItem>, rawQuery: String): List<YtMusicItem> {
        if (rawVideos.isEmpty()) return emptyList()
        val normQuery = normalize(rawQuery)
        val tokens = tokenize(normQuery)
        val seenIds = mutableSetOf<String>()

        return rawVideos.mapNotNull { rawItem ->
            val vid = rawItem.videoId.trim()
            if (vid.isBlank() || !seenIds.add(vid)) return@mapNotNull null
            val item = rawItem.copy(
                thumbnailUrl = resolveThumbnailUrl(rawItem.thumbnailUrl, vid),
                isVideo = true
            )
            val normTitle = normalize(item.title)
            val normArtist = normalize(item.artist)
            val combined = "$normTitle $normArtist"
            val rawLower = "${item.title} ${item.artist}".lowercase(Locale.US)

            var score = 85
            if (musicVideoIndicators.any { rawLower.contains(it) }) score += 55
            if (normQuery.isNotBlank()) {
                when {
                    normTitle == normQuery -> score += 140
                    normTitle.contains(normQuery) -> score += 80
                }
                if (normArtist.contains(normQuery)) score += 62
                if (tokens.isNotEmpty()) {
                    val hits = tokens.count { combined.contains(it) }
                    score += hits * 28
                    if (hits == tokens.size) score += 40
                }
            }
            if (item.durationSec in 90L..540L) score += 20
            item to score
        }
            .sortedByDescending { it.second }
            .map { it.first }
            .take(18)
    }

    fun mergeAndRankAlbums(
        onlineAlbums: List<YtAlbumItem>,
        archivalAlbums: List<YtAlbumItem>,
        rawQuery: String
    ): List<StudioAlbumEntry> {
        val normQuery = normalize(rawQuery)
        val tokens = tokenize(normQuery)
        val seenKeys = mutableSetOf<String>()
        val entries = mutableListOf<StudioAlbumEntry>()

        fun scoreAlbum(album: YtAlbumItem, isArchival: Boolean): Int {
            val nTitle = normalize(album.title)
            val nArtist = normalize(album.artist)
            val combined = "$nTitle $nArtist ${album.year}"
            var s = if (isArchival) 64 else 78
            if (normQuery.isNotBlank()) {
                when {
                    nTitle == normQuery -> s += 170
                    nTitle.startsWith(normQuery) -> s += 110
                    nTitle.contains(normQuery) -> s += 78
                }
                when {
                    nArtist == normQuery -> s += 120
                    nArtist.startsWith(normQuery) -> s += 76
                    nArtist.contains(normQuery) -> s += 54
                }
                if (tokens.isNotEmpty()) {
                    val hits = tokens.count { combined.contains(it) }
                    s += hits * 28
                    if (hits == tokens.size) s += 44
                }
            }
            if (album.thumbnailUrl.startsWith("http")) s += 16
            if (album.year.isNotBlank()) s += 6
            return s
        }

        for (album in onlineAlbums) {
            if (album.title.isBlank()) continue
            val key = "${normalize(album.artist).take(20)}|${normalize(album.title)}"
            if (!seenKeys.add(key)) continue
            entries.add(StudioAlbumEntry(album = album, isArchival = false, score = scoreAlbum(album, false)))
        }

        for (album in archivalAlbums) {
            if (album.title.isBlank()) continue
            val key = "${normalize(album.artist).take(20)}|${normalize(album.title)}"
            if (!seenKeys.add(key)) continue
            entries.add(StudioAlbumEntry(album = album, isArchival = true, score = scoreAlbum(album, true)))
        }

        return entries.sortedByDescending { it.score }.take(20)
    }

    fun rankOnlineArtists(
        rawArtists: List<YtArtistItem>,
        archivalArtists: List<YtArtistItem>,
        rawQuery: String
    ): List<YtArtistItem> {
        val combined = rawArtists + archivalArtists
        if (combined.isEmpty()) return emptyList()
        val normQuery = normalize(rawQuery)
        val tokens = tokenize(normQuery)
        val queryLow = rawQuery.trim().lowercase(Locale.US)
        val seenNames = mutableSetOf<String>()
        val seenIds = mutableSetOf<String>()

        return combined.mapNotNull { artist ->
            val cleanName = artist.name.trim()
            if (cleanName.isBlank()) return@mapNotNull null
            val lowName = cleanName.lowercase(Locale.US)
            val isSpam = unofficialChannelKeywords.any { kw -> lowName.contains(kw) && !queryLow.contains(kw) }
            if (isSpam) return@mapNotNull null

            val normName = normalize(cleanName)
            if (!seenNames.add(normName)) return@mapNotNull null
            if (artist.browseId.isNotBlank() && !seenIds.add(artist.browseId)) return@mapNotNull null

            var score = 72
            if (normQuery.isNotBlank()) {
                when {
                    normName == normQuery -> score += 210
                    normName.startsWith(normQuery) -> score += 130
                    normName.contains(normQuery) -> score += 82
                }
                if (tokens.isNotEmpty()) {
                    val hits = tokens.count { normName.contains(it) }
                    score += hits * 32
                    if (hits == tokens.size) score += 48
                }
            }
            if (artist.thumbnailUrl.startsWith("http")) score += 18
            if (artist.subscribersText.isNotBlank()) score += 12
            artist to score
        }
            .sortedByDescending { it.second }
            .map { it.first }
            .take(16)
    }

    fun resolveTopHeroMatch(
        rawQuery: String,
        artists: List<YtArtistItem>,
        albums: List<StudioAlbumEntry>,
        songs: List<YtMusicItem>,
        localTracks: List<StudioScoredLocalTrack>,
        videos: List<YtMusicItem>
    ): StudioTopHeroMatch? {
        val normQuery = normalize(rawQuery)
        if (normQuery.isBlank()) return null

        val candidates = mutableListOf<Pair<Int, StudioTopHeroMatch>>()

        artists.firstOrNull()?.let { artist ->
            val nn = normalize(artist.name)
            var s = 85
            if (nn == normQuery) s += 190
            else if (nn.startsWith(normQuery)) s += 115
            else if (nn.contains(normQuery)) s += 70
            if (artist.thumbnailUrl.startsWith("http")) s += 18
            candidates.add(s to StudioTopHeroMatch.ArtistMatch(artist, s))
        }

        albums.firstOrNull()?.let { entry ->
            val nt = normalize(entry.album.title)
            val na = normalize(entry.album.artist)
            var s = 80
            if (nt == normQuery) s += 185
            else if (nt.startsWith(normQuery)) s += 108
            else if (nt.contains(normQuery)) s += 68
            if (na == normQuery) s += 45
            if (entry.album.thumbnailUrl.startsWith("http")) s += 14
            candidates.add(s to StudioTopHeroMatch.AlbumMatch(entry, s))
        }

        songs.firstOrNull()?.let { song ->
            val nt = normalize(song.title)
            val na = normalize(song.artist)
            var s = 90
            if (nt == normQuery) s += 195
            else if (nt.startsWith(normQuery)) s += 118
            else if (nt.contains(normQuery)) s += 76
            if (na == normQuery) s += 65
            if ("$na $nt".contains(normQuery) || "$nt $na".contains(normQuery)) s += 45
            candidates.add(s to StudioTopHeroMatch.OnlineSongMatch(song, s))
        }

        localTracks.firstOrNull()?.let { local ->
            val nt = normalize(local.track.title)
            var s = local.score - 20
            if (nt == normQuery) s += 45
            candidates.add(s to StudioTopHeroMatch.LocalTrackMatch(local.track, s))
        }

        if (candidates.isEmpty()) {
            videos.firstOrNull()?.let { vid ->
                candidates.add(95 to StudioTopHeroMatch.VideoMatch(vid, 95))
            }
        }

        return candidates.maxByOrNull { it.first }?.second
    }

    fun formatDurationSec(seconds: Long): String {
        if (seconds <= 0L) return "--:--"
        val hrs = seconds / 3600L
        val mins = (seconds % 3600L) / 60L
        val secs = seconds % 60L
        return if (hrs > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
        } else {
            String.format(Locale.US, "%d:%02d", mins, secs)
        }
    }

    fun formatDurationMs(ms: Long): String = formatDurationSec((ms / 1000L).coerceAtLeast(0L))

    fun formatEta(etaSec: Int): String = when {
        etaSec <= 0 -> ""
        etaSec < 60 -> "${etaSec}s"
        else -> "${etaSec / 60}m ${etaSec % 60}s"
    }

    fun parseHexColor(hex: String, fallback: Color): Color = runCatching {
        val clean = hex.trim().removePrefix("#")
        when (clean.length) {
            6 -> Color(android.graphics.Color.parseColor("#$clean"))
            8 -> Color(android.graphics.Color.parseColor("#$clean"))
            else -> fallback
        }
    }.getOrDefault(fallback)

    fun readableOnColor(bg: Color): Color =
        if (bg.luminance() > 0.48f) Color(0xFF101218) else Color(0xFFFAFAFC)

    fun buildHighlightedText(
        text: String,
        query: String,
        highlightBg: Color,
        highlightFg: Color
    ): AnnotatedString {
        val cleanQuery = query.trim()
        if (cleanQuery.length < 2) return AnnotatedString(text)
        val idx = text.indexOf(cleanQuery, ignoreCase = true)
        if (idx < 0) {
            val firstToken = cleanQuery.split(' ').firstOrNull { it.length >= 2 } ?: return AnnotatedString(text)
            val tokIdx = text.indexOf(firstToken, ignoreCase = true)
            if (tokIdx < 0) return AnnotatedString(text)
            return buildAnnotatedString {
                append(text.substring(0, tokIdx))
                withStyle(
                    SpanStyle(
                        background = highlightBg,
                        color = highlightFg,
                        fontWeight = FontWeight.ExtraBold
                    )
                ) {
                    append(text.substring(tokIdx, tokIdx + firstToken.length))
                }
                append(text.substring(tokIdx + firstToken.length))
            }
        }
        return buildAnnotatedString {
            append(text.substring(0, idx))
            withStyle(
                SpanStyle(
                    background = highlightBg,
                    color = highlightFg,
                    fontWeight = FontWeight.ExtraBold
                )
            ) {
                append(text.substring(idx, idx + cleanQuery.length))
            }
            append(text.substring(idx + cleanQuery.length))
        }
    }
}

// ============================================================================
// SECTION 2: BESPOKE EDITORIAL CANVAS VISUALS & GENRE MOTIF ARTWORK
// ============================================================================

@Composable
private fun StudioGenreMotifCanvas(
    motif: StudioGenreMotif,
    primaryColor: Color,
    secondaryColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "genre_motif_${motif.name}")
    val slowPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "genre_phase"
    )
    val breathe by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "genre_breathe"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.78f
        val cy = h * 0.44f
        val minDim = min(w, h)
        val lineAlpha = if (isDark) 0.34f else 0.28f
        val accentAlpha = if (isDark) 0.46f else 0.36f

        // Base atmospheric gradient wash
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    primaryColor.copy(alpha = if (isDark) 0.32f else 0.22f),
                    secondaryColor.copy(alpha = if (isDark) 0.16f else 0.14f),
                    Color.Transparent
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )

        // Subtle fine editorial corner rule marks
        val tickColor = Color.White.copy(alpha = if (isDark) 0.16f else 0.24f)
        drawLine(
            color = tickColor,
            start = Offset(w * 0.06f, h * 0.12f),
            end = Offset(w * 0.16f, h * 0.12f),
            strokeWidth = 1.4f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tickColor,
            start = Offset(w * 0.06f, h * 0.12f),
            end = Offset(w * 0.06f, h * 0.22f),
            strokeWidth = 1.4f,
            cap = StrokeCap.Round
        )

        when (motif) {
            StudioGenreMotif.POP_PRISM -> drawPopPrismMotif(
                cx = cx, cy = cy, r = minDim * 0.42f,
                primary = primaryColor, secondary = secondaryColor,
                phase = slowPhase, breathe = breathe, alpha = accentAlpha
            )
            StudioGenreMotif.KPOP_LIGHTBEAM -> drawKpopLightbeamMotif(
                cx = cx, cy = cy, r = minDim * 0.44f,
                primary = primaryColor, secondary = secondaryColor,
                phase = slowPhase, breathe = breathe, alpha = accentAlpha
            )
            StudioGenreMotif.CPOP_LANTERN_WAVE -> drawCpopLanternWaveMotif(
                w = w, h = h, cx = cx, cy = cy, r = minDim * 0.38f,
                primary = primaryColor, secondary = secondaryColor,
                phase = slowPhase, alpha = accentAlpha
            )
            StudioGenreMotif.JPOP_CITY_GRID -> drawJpopCityGridMotif(
                w = w, h = h, cx = cx, cy = cy, r = minDim * 0.36f,
                primary = primaryColor, secondary = secondaryColor,
                phase = slowPhase, alpha = lineAlpha
            )
            StudioGenreMotif.EUROVISION_STARBURST -> drawEurovisionStarburstMotif(
                cx = cx, cy = cy, r = minDim * 0.44f,
                primary = primaryColor, secondary = secondaryColor,
                phase = slowPhase, breathe = breathe, alpha = accentAlpha
            )
            StudioGenreMotif.RNB_VELVET_RINGS -> drawRnbVelvetRingsMotif(
                cx = cx, cy = cy, r = minDim * 0.46f,
                primary = primaryColor, secondary = secondaryColor,
                breathe = breathe, alpha = accentAlpha
            )
            StudioGenreMotif.INDIE_TAPE_REELS -> drawIndieTapeReelsMotif(
                w = w, h = h, r = minDim * 0.24f,
                primary = primaryColor, secondary = secondaryColor,
                phase = slowPhase, alpha = accentAlpha
            )
            StudioGenreMotif.HIPHOP_BASS_CONES -> drawHipHopBassConesMotif(
                cx = cx, cy = cy, r = minDim * 0.42f,
                primary = primaryColor, secondary = secondaryColor,
                breathe = breathe, alpha = accentAlpha
            )
            StudioGenreMotif.ELECTRONIC_OSCILLATOR -> drawElectronicOscillatorMotif(
                w = w, h = h,
                primary = primaryColor, secondary = secondaryColor,
                phase = slowPhase, alpha = accentAlpha
            )
            StudioGenreMotif.LOFI_VINYL_RAIN -> drawLofiVinylRainMotif(
                w = w, h = h, cx = cx, cy = cy, r = minDim * 0.40f,
                primary = primaryColor, secondary = secondaryColor,
                phase = slowPhase, alpha = accentAlpha
            )
            StudioGenreMotif.CLASSICAL_STRINGS -> drawClassicalStringsMotif(
                w = w, h = h,
                primary = primaryColor, secondary = secondaryColor,
                phase = slowPhase, alpha = accentAlpha
            )
            StudioGenreMotif.ACOUSTIC_RESONATOR -> drawAcousticResonatorMotif(
                w = w, h = h, cx = cx, cy = cy, r = minDim * 0.36f,
                primary = primaryColor, secondary = secondaryColor,
                breathe = breathe, alpha = accentAlpha
            )
        }
    }
}

private fun DrawScope.drawPopPrismMotif(
    cx: Float,
    cy: Float,
    r: Float,
    primary: Color,
    secondary: Color,
    phase: Float,
    breathe: Float,
    alpha: Float
) {
    val angle = phase * 360f * 0.25f
    rotate(degrees = angle, pivot = Offset(cx, cy)) {
        val diamond = Path().apply {
            moveTo(cx, cy - r * (0.95f + breathe * 0.08f))
            lineTo(cx + r * 0.82f, cy)
            lineTo(cx, cy + r * (0.95f + breathe * 0.08f))
            lineTo(cx - r * 0.82f, cy)
            close()
        }
        drawPath(
            path = diamond,
            brush = Brush.linearGradient(
                colors = listOf(primary.copy(alpha = alpha), secondary.copy(alpha = alpha * 0.7f)),
                start = Offset(cx - r, cy - r),
                end = Offset(cx + r, cy + r)
            )
        )
        drawPath(
            path = diamond,
            color = secondary.copy(alpha = alpha * 1.4f),
            style = Stroke(width = 2.2f, join = StrokeJoin.Round)
        )
        // Inner refracted facet lines
        drawLine(
            color = Color.White.copy(alpha = alpha * 0.9f),
            start = Offset(cx, cy - r * 0.95f),
            end = Offset(cx, cy + r * 0.95f),
            strokeWidth = 1.6f
        )
        drawLine(
            color = Color.White.copy(alpha = alpha * 0.7f),
            start = Offset(cx - r * 0.82f, cy),
            end = Offset(cx + r * 0.82f, cy),
            strokeWidth = 1.6f
        )
    }
    // Sparkle nodes
    for (i in 0 until 4) {
        val theta = (i * 90f + 45f) * (PI / 180.0)
        val sx = cx + cos(theta).toFloat() * r * 1.08f
        val sy = cy + sin(theta).toFloat() * r * 0.88f
        drawCircle(
            color = secondary.copy(alpha = alpha * (0.8f + breathe * 0.5f)),
            radius = 3.5f + breathe * 1.5f,
            center = Offset(sx, sy)
        )
    }
}

private fun DrawScope.drawKpopLightbeamMotif(
    cx: Float,
    cy: Float,
    r: Float,
    primary: Color,
    secondary: Color,
    phase: Float,
    breathe: Float,
    alpha: Float
) {
    // Rotating lightstick halo rays
    val rayCount = 10
    for (i in 0 until rayCount) {
        val deg = (i * (360f / rayCount) + phase * 360f * 0.35f) * (PI / 180.0)
        val innerR = r * 0.36f
        val outerR = r * (0.98f + if (i % 2 == 0) breathe * 0.16f else 0f)
        drawLine(
            color = if (i % 2 == 0) secondary.copy(alpha = alpha * 1.25f) else primary.copy(alpha = alpha),
            start = Offset(cx + cos(deg).toFloat() * innerR, cy + sin(deg).toFloat() * innerR),
            end = Offset(cx + cos(deg).toFloat() * outerR, cy + sin(deg).toFloat() * outerR),
            strokeWidth = if (i % 2 == 0) 2.6f else 1.5f,
            cap = StrokeCap.Round
        )
    }
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(secondary.copy(alpha = alpha * 1.3f), primary.copy(alpha = alpha * 0.3f), Color.Transparent),
            center = Offset(cx, cy),
            radius = r * 0.72f
        ),
        radius = r * 0.72f,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = Color.White.copy(alpha = alpha * 1.25f),
        radius = r * 0.34f,
        center = Offset(cx, cy),
        style = Stroke(width = 2.4f)
    )
}

private fun DrawScope.drawCpopLanternWaveMotif(
    w: Float,
    h: Float,
    cx: Float,
    cy: Float,
    r: Float,
    primary: Color,
    secondary: Color,
    phase: Float,
    alpha: Float
) {
    // Silk pentatonic wave arcs across lower canvas
    for (band in 0 until 3) {
        val wavePath = Path()
        val baseY = h * (0.64f + band * 0.11f)
        val amp = h * (0.045f + band * 0.01f)
        val steps = 28
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = w * t
            val y = baseY + sin((t * 2.4f + phase + band * 0.25f) * 2.0 * PI).toFloat() * amp
            if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
        }
        drawPath(
            path = wavePath,
            color = if (band == 1) secondary.copy(alpha = alpha * 1.2f) else primary.copy(alpha = alpha),
            style = Stroke(width = if (band == 1) 2.6f else 1.8f, cap = StrokeCap.Round)
        )
    }
    // Geometric moon lantern emblem
    drawCircle(
        color = secondary.copy(alpha = alpha * 0.85f),
        radius = r * 0.62f,
        center = Offset(cx, cy * 0.88f)
    )
    drawCircle(
        color = primary.copy(alpha = alpha * 1.35f),
        radius = r * 0.78f,
        center = Offset(cx, cy * 0.88f),
        style = Stroke(width = 2.2f)
    )
    drawLine(
        color = secondary.copy(alpha = alpha),
        start = Offset(cx, cy * 0.88f + r * 0.78f),
        end = Offset(cx, cy * 0.88f + r * 1.15f),
        strokeWidth = 2.2f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawJpopCityGridMotif(
    w: Float,
    h: Float,
    cx: Float,
    cy: Float,
    r: Float,
    primary: Color,
    secondary: Color,
    phase: Float,
    alpha: Float
) {
    val horizonY = h * 0.56f
    // Striped twilight sun
    clipRect(left = 0f, top = 0f, right = w, bottom = horizonY) {
        drawCircle(
            brush = Brush.verticalGradient(
                colors = listOf(secondary.copy(alpha = alpha * 1.5f), primary.copy(alpha = alpha * 1.1f)),
                startY = cy - r,
                endY = horizonY
            ),
            radius = r * 0.82f,
            center = Offset(cx, horizonY - r * 0.14f)
        )
        for (slice in 1..4) {
            val sy = horizonY - slice * (r * 0.15f)
            drawLine(
                color = Color(0xFF0E1122).copy(alpha = 0.35f),
                start = Offset(cx - r, sy),
                end = Offset(cx + r, sy),
                strokeWidth = 2.2f + slice * 0.4f
            )
        }
    }
    // Perspective neon highway grid below horizon
    drawLine(
        color = secondary.copy(alpha = alpha * 1.4f),
        start = Offset(0f, horizonY),
        end = Offset(w, horizonY),
        strokeWidth = 2.0f
    )
    val rowCount = 4
    for (row in 1..rowCount) {
        val frac = ((row.toFloat() / rowCount) + phase * 0.25f) % 1f
        val y = horizonY + frac * frac * (h - horizonY)
        drawLine(
            color = primary.copy(alpha = alpha * (0.6f + frac * 0.7f)),
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = 1.4f
        )
    }
    for (col in -3..3) {
        val topX = cx + col * (w * 0.08f)
        val botX = cx + col * (w * 0.26f)
        drawLine(
            color = secondary.copy(alpha = alpha * 0.85f),
            start = Offset(topX, horizonY),
            end = Offset(botX, h),
            strokeWidth = 1.3f
        )
    }
}

private fun DrawScope.drawEurovisionStarburstMotif(
    cx: Float,
    cy: Float,
    r: Float,
    primary: Color,
    secondary: Color,
    phase: Float,
    breathe: Float,
    alpha: Float
) {
    val points = 12
    val starPath = Path()
    val rotRad = phase * 2.0 * PI * 0.15
    for (i in 0 until points * 2) {
        val radius = if (i % 2 == 0) r * (0.96f + breathe * 0.08f) else r * 0.42f
        val angle = rotRad + i * (PI / points)
        val x = cx + cos(angle).toFloat() * radius
        val y = cy + sin(angle).toFloat() * radius
        if (i == 0) starPath.moveTo(x, y) else starPath.lineTo(x, y)
    }
    starPath.close()
    drawPath(
        path = starPath,
        brush = Brush.radialGradient(
            colors = listOf(secondary.copy(alpha = alpha * 1.4f), primary.copy(alpha = alpha * 0.75f)),
            center = Offset(cx, cy),
            radius = r
        )
    )
    drawPath(
        path = starPath,
        color = secondary.copy(alpha = alpha * 1.45f),
        style = Stroke(width = 1.8f, join = StrokeJoin.Round)
    )
    drawCircle(
        color = Color.White.copy(alpha = alpha * 1.1f),
        radius = r * 0.18f,
        center = Offset(cx, cy)
    )
}

private fun DrawScope.drawRnbVelvetRingsMotif(
    cx: Float,
    cy: Float,
    r: Float,
    primary: Color,
    secondary: Color,
    breathe: Float,
    alpha: Float
) {
    for (ring in 1..4) {
        val rr = r * (0.24f * ring + breathe * 0.04f)
        drawCircle(
            color = if (ring % 2 == 0) secondary.copy(alpha = alpha * 1.15f) else primary.copy(alpha = alpha * 1.3f),
            radius = rr,
            center = Offset(cx - ring * 3f, cy + ring * 2f),
            style = Stroke(width = if (ring == 2) 3.0f else 1.8f)
        )
    }
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(secondary.copy(alpha = alpha * 1.1f), Color.Transparent),
            center = Offset(cx, cy),
            radius = r * 0.52f
        ),
        radius = r * 0.52f,
        center = Offset(cx, cy)
    )
}

private fun DrawScope.drawIndieTapeReelsMotif(
    w: Float,
    h: Float,
    r: Float,
    primary: Color,
    secondary: Color,
    phase: Float,
    alpha: Float
) {
    val leftCenter = Offset(w * 0.62f, h * 0.44f)
    val rightCenter = Offset(w * 0.86f, h * 0.44f)
    val angle = phase * 360f

    // Cassette window bridge
    drawRoundRect(
        color = primary.copy(alpha = alpha * 0.6f),
        topLeft = Offset(leftCenter.x - r * 1.1f, leftCenter.y - r * 1.1f),
        size = Size(rightCenter.x - leftCenter.x + r * 2.2f, r * 2.2f),
        cornerRadius = CornerRadius(12f, 12f),
        style = Stroke(width = 2.0f)
    )

    listOf(leftCenter, rightCenter).forEach { center ->
        drawCircle(
            color = secondary.copy(alpha = alpha * 1.25f),
            radius = r * 0.78f,
            center = center,
            style = Stroke(width = 2.2f)
        )
        rotate(degrees = angle, pivot = center) {
            for (tooth in 0 until 3) {
                val theta = tooth * 120.0 * (PI / 180.0)
                drawLine(
                    color = secondary.copy(alpha = alpha * 1.35f),
                    start = Offset(center.x + cos(theta).toFloat() * r * 0.2f, center.y + sin(theta).toFloat() * r * 0.2f),
                    end = Offset(center.x + cos(theta).toFloat() * r * 0.68f, center.y + sin(theta).toFloat() * r * 0.68f),
                    strokeWidth = 2.2f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

private fun DrawScope.drawHipHopBassConesMotif(
    cx: Float,
    cy: Float,
    r: Float,
    primary: Color,
    secondary: Color,
    breathe: Float,
    alpha: Float
) {
    val pulse = 1f + breathe * 0.10f
    // Speaker enclosure ring
    drawCircle(
        color = primary.copy(alpha = alpha * 1.1f),
        radius = r * 0.96f,
        center = Offset(cx, cy),
        style = Stroke(width = 3.2f)
    )
    // Woofer surround
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(secondary.copy(alpha = alpha * 0.9f), primary.copy(alpha = alpha * 0.35f)),
            center = Offset(cx, cy),
            radius = r * 0.78f * pulse
        ),
        radius = r * 0.78f * pulse,
        center = Offset(cx, cy)
    )
    // Dust cap
    drawCircle(
        color = secondary.copy(alpha = alpha * 1.4f),
        radius = r * 0.34f * pulse,
        center = Offset(cx, cy),
        style = Stroke(width = 2.8f)
    )
    // Bolt rivets
    for (bolt in 0 until 4) {
        val ang = (bolt * 90.0 + 45.0) * (PI / 180.0)
        drawCircle(
            color = secondary.copy(alpha = alpha * 1.3f),
            radius = 3.2f,
            center = Offset(cx + cos(ang).toFloat() * r * 0.88f, cy + sin(ang).toFloat() * r * 0.88f)
        )
    }
}

private fun DrawScope.drawElectronicOscillatorMotif(
    w: Float,
    h: Float,
    primary: Color,
    secondary: Color,
    phase: Float,
    alpha: Float
) {
    val path1 = Path()
    val path2 = Path()
    val steps = 36
    val midY = h * 0.52f
    for (i in 0..steps) {
        val t = i.toFloat() / steps
        val x = w * t
        val y1 = midY + sin((t * 3.0f + phase) * 2.0 * PI).toFloat() * h * 0.22f
        val y2 = midY + cos((t * 2.0f - phase * 1.5f) * 2.0 * PI).toFloat() * h * 0.16f
        if (i == 0) {
            path1.moveTo(x, y1)
            path2.moveTo(x, y2)
        } else {
            path1.lineTo(x, y1)
            path2.lineTo(x, y2)
        }
    }
    drawPath(
        path = path1,
        color = secondary.copy(alpha = alpha * 1.35f),
        style = Stroke(width = 2.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = path2,
        color = primary.copy(alpha = alpha * 1.1f),
        style = Stroke(
            width = 2.0f,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), phase * 28f)
        )
    )
}

private fun DrawScope.drawLofiVinylRainMotif(
    w: Float,
    h: Float,
    cx: Float,
    cy: Float,
    r: Float,
    primary: Color,
    secondary: Color,
    phase: Float,
    alpha: Float
) {
    // Rotating micro-groove vinyl disc
    for (g in 1..4) {
        drawCircle(
            color = secondary.copy(alpha = alpha * (0.45f + g * 0.15f)),
            radius = r * (0.28f + g * 0.17f),
            center = Offset(cx, cy),
            style = Stroke(width = 1.6f)
        )
    }
    drawCircle(
        color = primary.copy(alpha = alpha * 1.35f),
        radius = r * 0.26f,
        center = Offset(cx, cy)
    )
    // Gentle raindrop streaks on the right side
    for (drop in 0 until 5) {
        val dx = w * (0.52f + drop * 0.10f)
        val dy = ((h * (0.15f * drop) + phase * h) % h)
        drawLine(
            color = secondary.copy(alpha = alpha * 0.95f),
            start = Offset(dx, dy),
            end = Offset(dx - 6f, dy + 14f),
            strokeWidth = 1.8f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawClassicalStringsMotif(
    w: Float,
    h: Float,
    primary: Color,
    secondary: Color,
    phase: Float,
    alpha: Float
) {
    // 5 musical stave lines with subtle bow arc
    for (line in 0 until 5) {
        val baseY = h * (0.26f + line * 0.11f)
        val path = Path().apply {
            moveTo(w * 0.32f, baseY)
            quadraticTo(
                w * 0.68f,
                baseY + sin((phase + line * 0.15f) * 2.0 * PI).toFloat() * 10f,
                w * 0.98f,
                baseY - 6f
            )
        }
        drawPath(
            path = path,
            color = secondary.copy(alpha = alpha * (0.75f + line * 0.08f)),
            style = Stroke(width = 1.5f, cap = StrokeCap.Round)
        )
    }
    // Elegant cello f-hole curve hint
    val fPath = Path().apply {
        moveTo(w * 0.80f, h * 0.18f)
        cubicTo(w * 0.89f, h * 0.26f, w * 0.72f, h * 0.62f, w * 0.82f, h * 0.78f)
    }
    drawPath(
        path = fPath,
        color = primary.copy(alpha = alpha * 1.45f),
        style = Stroke(width = 3.0f, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawAcousticResonatorMotif(
    w: Float,
    h: Float,
    cx: Float,
    cy: Float,
    r: Float,
    primary: Color,
    secondary: Color,
    breathe: Float,
    alpha: Float
) {
    // Guitar rosette & sound hole
    drawCircle(
        color = primary.copy(alpha = alpha * 0.9f),
        radius = r * 0.62f,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = secondary.copy(alpha = alpha * 1.3f),
        radius = r * 0.76f,
        center = Offset(cx, cy),
        style = Stroke(width = 2.6f)
    )
    drawCircle(
        color = secondary.copy(alpha = alpha * 0.85f),
        radius = r * (0.88f + breathe * 0.04f),
        center = Offset(cx, cy),
        style = Stroke(width = 1.4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f))
    )
    // Six resonant strings crossing the rosette
    for (s in -2..3) {
        val offset = s * (r * 0.14f)
        drawLine(
            color = Color.White.copy(alpha = alpha * 0.9f),
            start = Offset(cx - r * 1.1f, cy + offset - 6f),
            end = Offset(w, cy + offset + 6f),
            strokeWidth = 1.25f
        )
    }
}

@Composable
private fun StudioAcousticWaveCanvas(
    isActive: Boolean,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "acoustic_wave_btn")
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 560 else 1650, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "acoustic_wave_phase"
    )
    Canvas(modifier = modifier) {
        val bars = 5
        val spacing = size.width / (bars + 1)
        val strokeW = (size.width * 0.11f).coerceIn(2.2f, 4.2f)
        val midY = size.height * 0.5f
        val maxHalf = size.height * 0.40f
        val envelopes = floatArrayOf(0.45f, 0.82f, 1.0f, 0.78f, 0.48f)

        for (i in 0 until bars) {
            val dynamic = 0.55f + 0.45f * abs(sin(wavePhase + i * 0.85f))
            val halfH = maxHalf * envelopes[i] * if (isActive) (0.45f + dynamic * 0.55f) else (0.62f + dynamic * 0.30f)
            val x = spacing * (i + 1)
            drawLine(
                color = barColor,
                start = Offset(x, midY - halfH),
                end = Offset(x, midY + halfH),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun StudioHeaderScanRuleCanvas(
    isScanning: Boolean,
    accent: Color,
    secondary: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "header_scan_rule")
    val sweep by infinite.animateFloat(
        initialValue = -0.25f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "header_scan_sweep"
    )
    Canvas(modifier = modifier) {
        val y = size.height * 0.5f
        drawLine(
            color = borderColor,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = size.height.coerceAtLeast(1.5f)
        )
        if (isScanning) {
            val segW = size.width * 0.34f
            val startX = sweep * size.width - segW * 0.5f
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, accent, secondary, Color.Transparent),
                    startX = startX,
                    endX = startX + segW
                ),
                start = Offset(startX.coerceAtLeast(0f), y),
                end = Offset((startX + segW).coerceAtMost(size.width), y),
                strokeWidth = (size.height * 1.4f).coerceAtLeast(2.6f),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun StudioVinylPlaceholderCanvas(
    seedHex: String,
    accentHex: String,
    modifier: Modifier = Modifier
) {
    val seed = remember(seedHex) { StudioSearchEngine.parseHexColor(seedHex, Color(0xFF5A4FCF)) }
    val accent = remember(accentHex) { StudioSearchEngine.parseHexColor(accentHex, Color(0xFFFF6EA8)) }
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(seed, accent),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
        )
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val r = min(size.width, size.height) * 0.38f
        drawCircle(
            color = Color(0xFF12131A).copy(alpha = 0.85f),
            radius = r,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.22f),
            radius = r * 0.72f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.4f)
        )
        drawCircle(
            color = accent.copy(alpha = 0.92f),
            radius = r * 0.36f,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = Color(0xFF12131A),
            radius = r * 0.11f,
            center = Offset(cx, cy)
        )
    }
}

@Composable
private fun StudioTopResultBackdropCanvas(
    accent: Color,
    secondary: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    accent.copy(alpha = if (isDark) 0.22f else 0.14f),
                    secondary.copy(alpha = if (isDark) 0.12f else 0.08f),
                    Color.Transparent
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )
        // Architectural diagonal hairlines
        val lineColor = (if (isDark) Color.White else Color.Black).copy(alpha = 0.05f)
        val step = 26f
        var x = -h
        while (x < w + h) {
            drawLine(
                color = lineColor,
                start = Offset(x, h),
                end = Offset(x + h, 0f),
                strokeWidth = 1f
            )
            x += step
        }
        // Soft focal halo on top-right
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = if (isDark) 0.20f else 0.12f), Color.Transparent),
                center = Offset(w * 0.88f, h * 0.20f),
                radius = max(w, h) * 0.55f
            ),
            radius = max(w, h) * 0.55f,
            center = Offset(w * 0.88f, h * 0.20f)
        )
    }
}

@Composable
private fun StudioPlaylistCoverCanvas(
    seedHex: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val base = remember(seedHex, accent) { StudioSearchEngine.parseHexColor(seedHex, accent) }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(base, base.copy(alpha = 0.65f), accent.copy(alpha = 0.78f)),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )
        // Geometric stacked record cards inside playlist tile
        for (i in 0 until 3) {
            val inset = w * (0.14f + i * 0.08f)
            drawRoundRect(
                color = Color.White.copy(alpha = 0.22f + i * 0.12f),
                topLeft = Offset(inset, h * (0.20f + i * 0.12f)),
                size = Size(w - inset * 2f, h * 0.14f),
                cornerRadius = CornerRadius(6f, 6f)
            )
        }
        drawCircle(
            color = Color.White.copy(alpha = 0.88f),
            radius = min(w, h) * 0.16f,
            center = Offset(w * 0.72f, h * 0.72f)
        )
    }
}

@Composable
private fun StudioEmptyTurntableCanvas(
    accent: Color,
    secondary: Color,
    ink: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "empty_turntable")
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "turntable_spin"
    )
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = min(w, h) * 0.08f
        // Turntable plinth
        drawRoundRect(
            color = if (isDark) Color(0xFF1A1D26) else Color(0xFFECEEF4),
            topLeft = Offset(pad, pad),
            size = Size(w - pad * 2f, h - pad * 2f),
            cornerRadius = CornerRadius(24f, 24f)
        )
        drawRoundRect(
            color = ink.copy(alpha = 0.22f),
            topLeft = Offset(pad, pad),
            size = Size(w - pad * 2f, h - pad * 2f),
            cornerRadius = CornerRadius(24f, 24f),
            style = Stroke(width = 2.2f)
        )
        // Platter & rotating record
        val platterCenter = Offset(w * 0.44f, h * 0.52f)
        val platterR = min(w, h) * 0.32f
        drawCircle(
            color = Color(0xFF11131A),
            radius = platterR,
            center = platterCenter
        )
        rotate(degrees = spin, pivot = platterCenter) {
            for (g in 1..4) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = platterR * (0.36f + g * 0.14f),
                    center = platterCenter,
                    style = Stroke(width = 1.2f)
                )
            }
            // Specular highlight wedge
            drawArc(
                color = secondary.copy(alpha = 0.25f),
                startAngle = -35f,
                sweepAngle = 55f,
                useCenter = true,
                topLeft = Offset(platterCenter.x - platterR, platterCenter.y - platterR),
                size = Size(platterR * 2f, platterR * 2f)
            )
            // Center label
            drawCircle(
                color = accent,
                radius = platterR * 0.31f,
                center = platterCenter
            )
            drawCircle(
                color = Color(0xFF11131A),
                radius = platterR * 0.08f,
                center = platterCenter
            )
        }
        // Tonearm assembly on right
        val pivot = Offset(w * 0.80f, h * 0.28f)
        drawCircle(
            color = ink.copy(alpha = 0.35f),
            radius = min(w, h) * 0.075f,
            center = pivot
        )
        drawCircle(
            color = secondary,
            radius = min(w, h) * 0.035f,
            center = pivot
        )
        val elbow = Offset(w * 0.77f, h * 0.58f)
        val headshell = Offset(w * 0.65f, h * 0.71f)
        val armPath = Path().apply {
            moveTo(pivot.x, pivot.y)
            lineTo(elbow.x, elbow.y)
            lineTo(headshell.x, headshell.y)
        }
        drawPath(
            path = armPath,
            color = ink.copy(alpha = 0.78f),
            style = Stroke(width = 4.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawCircle(
            color = accent,
            radius = 5.5f,
            center = headshell
        )
    }
}

@Composable
private fun StudioSkeletonShimmerCard(
    isDark: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 68.dp,
    cornerRadius: Dp = 16.dp
) {
    val infinite = rememberInfiniteTransition(label = "skeleton_shimmer")
    val shift by infinite.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "skeleton_shift"
    )
    val base = if (isDark) Color(0xFF1C1E26) else Color(0xFFE7E9F0)
    val glint = if (isDark) Color(0xFF2B2F3D) else Color(0xFFF6F7FB)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(cornerRadius))
    ) {
        val w = size.width
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(base, glint, base),
                startX = (shift - 0.35f) * w,
                endX = (shift + 0.35f) * w
            )
        )
    }
}

// ============================================================================
// SECTION 3: PINNED EDITORIAL SEARCH HEADER & SLIDING SCOPE CAPSULE BAR
// ============================================================================

@Composable
private fun StudioPinnedSearchHeader(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onClearQuery: () -> Unit,
    selectedScope: StudioSearchScope,
    onSelectScope: (StudioSearchScope) -> Unit,
    scopeCounts: Map<StudioSearchScope, Int>,
    isSearchingOnline: Boolean,
    isVoiceListening: Boolean,
    onToggleVoiceSearch: () -> Unit,
    onOpenSongDetector: () -> Unit,
    onPasteFromClipboard: () -> Unit,
    totalLocalCount: Int,
    googleAccount: GoogleAccountSnapshot,
    onSignInGoogle: () -> Unit,
    companionSeed: Int,
    focusRequester: FocusRequester,
    hasActiveQuery: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val palette = tokens.palette
    val view = LocalView.current
    var isFocused by remember { mutableStateOf(false) }

    val focusBorderColor by animateColorAsState(
        targetValue = when {
            isVoiceListening -> palette.danger
            isFocused -> palette.accent
            hasActiveQuery -> palette.ink.copy(alpha = 0.42f)
            else -> palette.borderColor.copy(alpha = if (palette.isDark) 0.45f else 0.35f)
        },
        animationSpec = tween(durationMillis = 200),
        label = "search_pill_border"
    )
    val focusBorderWidth by animateDpAsState(
        targetValue = if (isFocused || isVoiceListening) 2.2.dp else 1.4.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "search_pill_border_w"
    )

    val mascotMood = remember(isVoiceListening, isSearchingOnline, hasActiveQuery, isFocused) {
        when {
            isVoiceListening -> BounzyMood.LISTENING_VIBE
            isSearchingOnline -> BounzyMood.LOADING_SPIN
            hasActiveQuery || isFocused -> BounzyMood.SEARCH_DETECTIVE
            else -> BounzyMood.HAPPY_BOUNCE
        }
    }

    val mascotStatusText = remember(isVoiceListening, isSearchingOnline, hasActiveQuery, totalLocalCount) {
        when {
            isVoiceListening -> "Listening..."
            isSearchingOnline -> "Searching catalog..."
            hasActiveQuery -> "Live results"
            totalLocalCount > 0 -> "$totalLocalCount local tracks"
            else -> "Catalog ready"
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = palette.bg,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Editorial Masthead Row: Title + Subtitle + Account / BOUNZY Detective Peek
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "SEARCH",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-0.5).sp,
                                fontSize = 24.sp
                            ),
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.accent)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "STUDIO",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 9.sp,
                                    letterSpacing = 0.8.sp
                                ),
                                color = StudioSearchEngine.readableOnColor(palette.accent),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Text(
                        text = mascotStatusText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        ),
                        color = palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }

                // Compact Cloud Sync / Account Indicator Pill (only if not crowding)
                if (!googleAccount.isSignedIn) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.surface2)
                            .border(1.dp, palette.borderColor, RoundedCornerShape(999.dp))
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                onSignInGoogle()
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = "Sign in",
                                tint = palette.ink,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Sign in",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.bodyFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                ),
                                color = palette.ink,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(palette.surface2)
                            .border(1.4.dp, palette.accent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!googleAccount.photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = googleAccount.photoUrl,
                                contentDescription = googleAccount.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = "Signed in",
                                tint = palette.accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Animated BOUNZY 3.0 Detective / Listening Mascot Peek
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.surface)
                        .border(
                            width = 1.4.dp,
                            color = if (isSearchingOnline || isVoiceListening) palette.accent else palette.borderColor,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onOpenSongDetector()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    BounzeMascotCanvas(
                        mood = mascotMood,
                        accentColor = palette.accent,
                        secondaryColor = palette.accent2,
                        forceLightRim = palette.isDark,
                        beatPulse = if (isVoiceListening) 0.72f else if (isSearchingOnline) 0.45f else 0.18f,
                        energy = if (isVoiceListening || isSearchingOnline) 0.85f else 0.4f,
                        choreoSeed = companionSeed,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }

            // Main Tactile Search Input Pill + 1-Tap Acoustic Song ID Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Rounded Tactile Search Input Capsule
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.surface)
                        .border(focusBorderWidth, focusBorderColor, RoundedCornerShape(18.dp))
                        .padding(start = 12.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isSearchingOnline) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.2.dp,
                            color = palette.accent
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = if (isFocused) palette.accent else palette.inkMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = "Songs, artists, albums, lyrics, URL...",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = tokens.bodyFont,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.sp
                                ),
                                color = palette.inkMuted.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = tokens.bodyFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = palette.ink
                            ),
                            cursorBrush = SolidColor(palette.accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = { onSubmitSearch(query) }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .onFocusChanged { isFocused = it.isFocused }
                        )
                    }

                    // Live Clear Button OR Voice Dictation + Paste
                    if (query.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(palette.surface2)
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    onClearQuery()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = palette.ink,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isVoiceListening) palette.danger.copy(alpha = 0.20f)
                                    else Color.Transparent
                                )
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    onToggleVoiceSearch()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isVoiceListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = "Voice search",
                                tint = if (isVoiceListening) palette.danger else palette.inkMuted,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    onPasteFromClipboard()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = "Paste query or link",
                                tint = palette.inkMuted,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                // 1-Tap Acoustic Song ID Hardware Button (Mic / Waveform)
                val songIdBg = palette.accent
                val songIdFg = StudioSearchEngine.readableOnColor(songIdBg)
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(songIdBg)
                        .border(1.4.dp, palette.ink.copy(alpha = 0.22f), RoundedCornerShape(18.dp))
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onOpenSongDetector()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    StudioAcousticWaveCanvas(
                        isActive = isVoiceListening,
                        barColor = songIdFg,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Smooth Horizontal Scope Filter Capsule Bar
            StudioScopeCapsuleBar(
                selectedScope = selectedScope,
                onSelectScope = onSelectScope,
                scopeCounts = scopeCounts,
                showCounts = hasActiveQuery
            )

            // Precision Editorial Scan Rule Divider
            StudioHeaderScanRuleCanvas(
                isScanning = isSearchingOnline,
                accent = palette.accent,
                secondary = palette.accent2,
                borderColor = palette.borderColor.copy(alpha = 0.35f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
            )
        }
    }
}

@Composable
private fun StudioScopeCapsuleBar(
    selectedScope: StudioSearchScope,
    onSelectScope: (StudioSearchScope) -> Unit,
    scopeCounts: Map<StudioSearchScope, Int>,
    showCounts: Boolean
) {
    val tokens = LocalOrngTokens.current
    val palette = tokens.palette
    val view = LocalView.current
    val listState = rememberLazyListState()

    LaunchedEffect(selectedScope) {
        val idx = StudioSearchScope.entries.indexOf(selectedScope)
        if (idx >= 0) {
            listState.animateScrollToItem(index = (idx - 1).coerceAtLeast(0))
        }
    }

    LazyRow(
        state = listState,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(StudioSearchScope.entries, key = { it.id }) { scopeItem ->
            val isSelected = scopeItem == selectedScope
            val count = scopeCounts[scopeItem] ?: 0
            val scale by animateFloatAsState(
                targetValue = if (isSelected) 1.0f else 0.97f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                label = "scope_scale_${scopeItem.id}"
            )
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) palette.accent else palette.surface,
                animationSpec = tween(durationMillis = 180),
                label = "scope_bg_${scopeItem.id}"
            )
            val fgColor = if (isSelected) {
                StudioSearchEngine.readableOnColor(palette.accent)
            } else {
                palette.ink
            }
            val borderCol = if (isSelected) {
                palette.accent
            } else {
                palette.borderColor.copy(alpha = if (palette.isDark) 0.42f else 0.30f)
            }

            Row(
                modifier = Modifier
                    .scale(scale)
                    .height(34.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(bgColor)
                    .border(1.2.dp, borderCol, RoundedCornerShape(999.dp))
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onSelectScope(scopeItem)
                    }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = scopeItem.icon,
                    contentDescription = null,
                    tint = if (isSelected) fgColor else palette.inkMuted,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = scopeItem.label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = tokens.bodyFont,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        fontSize = 12.sp
                    ),
                    color = fgColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                if (showCounts && scopeItem != StudioSearchScope.ALL && count > 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (isSelected) fgColor.copy(alpha = 0.16f)
                                else palette.surface2
                            )
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = if (count > 99) "99+" else "$count",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp
                            ),
                            color = if (isSelected) fgColor else palette.inkMuted,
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

// ============================================================================
// SECTION 4: ZERO-QUERY DISCOVERY & BROWSE HOME COMPONENTS
// ============================================================================

@Composable
private fun StudioSectionHeader(
    title: String,
    subtitle: String? = null,
    countBadge: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val palette = tokens.palette
    val view = LocalView.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp,
                        letterSpacing = (-0.2).sp
                    ),
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                    softWrap = false,
                )
                if (!countBadge.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.surface2)
                            .border(1.dp, palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = countBadge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            ),
                            color = palette.inkMuted,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.bodyFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp
                    ),
                    color = palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }
        }

        if (!actionLabel.isNullOrBlank() && onActionClick != null) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.surface2)
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onActionClick()
                    }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.bodyFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    ),
                    color = palette.ink,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = palette.inkMuted,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun StudioRecentSearchesRail(
    recentSearches: List<String>,
    onSelectSearch: (String) -> Unit,
    onRemoveSearch: (String) -> Unit,
    onClearAll: () -> Unit
) {
    if (recentSearches.isEmpty()) return
    val tokens = LocalOrngTokens.current
    val palette = tokens.palette
    val view = LocalView.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StudioSectionHeader(
            title = "Recent Searches",
            countBadge = "${recentSearches.size}",
            actionLabel = "Clear",
            onActionClick = onClearAll
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(recentSearches, key = { it.lowercase(Locale.US) }) { term ->
                Row(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surface)
                        .border(1.2.dp, palette.borderColor.copy(alpha = 0.42f), RoundedCornerShape(12.dp))
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onSelectSearch(term)
                        }
                        .padding(start = 10.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = palette.inkMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = term,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = tokens.bodyFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        ),
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 172.dp),
                        softWrap = false,
                    )
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(palette.surface2)
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                onRemoveSearch(term)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove $term",
                            tint = palette.inkMuted,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioLocalLibraryQuickStrip(
    allTracks: List<TrackEntity>,
    favoriteTracks: List<TrackEntity>,
    quickPlayTracks: List<TrackEntity>,
    currentTrackId: String?,
    offlineDownloadsCount: Int,
    onPlayTrack: (TrackEntity, List<TrackEntity>?) -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit,
    onPickFiles: () -> Unit,
    onFilterToLocal: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val palette = tokens.palette
    val view = LocalView.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StudioSectionHeader(
            title = "Your Local Library",
            subtitle = if (allTracks.isEmpty()) "Import audio files from device storage"
            else "${allTracks.size} tracks • ${favoriteTracks.size} favorites • $offlineDownloadsCount offline",
            actionLabel = if (allTracks.isNotEmpty()) "Import" else null,
            onActionClick = if (allTracks.isNotEmpty()) onPickFiles else null
        )

        // Tactile Action Strip (Favorites Shuffle, Library Shuffle, Import Local Files)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item(key = "action_import") {
                val accentFg = StudioSearchEngine.readableOnColor(palette.accent)
                Row(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(palette.accent)
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onPickFiles()
                        }
                        .padding(horizontal = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = null,
                        tint = accentFg,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Import Files",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = tokens.bodyFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        ),
                        color = accentFg,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (favoriteTracks.isNotEmpty()) {
                item(key = "action_favorites") {
                    Row(
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(palette.surface)
                            .border(1.2.dp, palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(13.dp))
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                val shuffled = favoriteTracks.shuffled()
                                shuffled.firstOrNull()?.let { onPlayTrack(it, shuffled) }
                            }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = Color(0xFFFF4D7D),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Play Favorites (${favoriteTracks.size})",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = tokens.bodyFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            ),
                            color = palette.ink,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (allTracks.isNotEmpty()) {
                item(key = "action_shuffle_all") {
                    Row(
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(palette.surface)
                            .border(1.2.dp, palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(13.dp))
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                val shuffled = allTracks.shuffled()
                                shuffled.firstOrNull()?.let { onPlayTrack(it, shuffled) }
                            }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = null,
                            tint = palette.accent2,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Shuffle Library",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = tokens.bodyFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            ),
                            color = palette.ink,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                item(key = "action_scope_local") {
                    Row(
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(palette.surface)
                            .border(1.2.dp, palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(13.dp))
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                onFilterToLocal()
                            }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Headphones,
                            contentDescription = null,
                            tint = palette.inkMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Search Local Only",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = tokens.bodyFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            ),
                            color = palette.ink,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Quick-Play Top Local Tracks Rail
        if (quickPlayTracks.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(quickPlayTracks, key = { it.id }) { track ->
                    val isPlaying = track.id == currentTrackId
                    Row(
                        modifier = Modifier
                            .width(236.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.surface)
                            .border(
                                width = if (isPlaying) 1.8.dp else 1.2.dp,
                                color = if (isPlaying) palette.accent else palette.borderColor.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                onPlayTrack(track, quickPlayTracks)
                            }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(palette.surface2)
                        ) {
                            if (!track.artUri.isNullOrBlank()) {
                                AsyncImage(
                                    model = track.artUri,
                                    contentDescription = track.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                StudioVinylPlaceholderCanvas(
                                    seedHex = track.artSeedColorHex,
                                    accentHex = track.artAccentColorHex,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            if (isPlaying) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color(0x990B0D14)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = "Playing",
                                        tint = palette.accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = tokens.bodyFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                ),
                                color = if (isPlaying) palette.accent else palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                            Text(
                                text = track.artist,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.bodyFont,
                                    fontSize = 11.sp
                                ),
                                color = palette.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    onToggleFavorite(track)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = if (track.isFavorite) Color(0xFFFF4D7D) else palette.inkMuted,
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
private fun StudioActiveDownloadsBanner(
    activeDownloads: Map<String, DownloadTaskProgress>
) {
    if (activeDownloads.isEmpty()) return
    val tokens = LocalOrngTokens.current
    val palette = tokens.palette

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        activeDownloads.values.take(3).forEach { task ->
            val pct = if (task.progress >= 0f) (task.progress * 100f).toInt().coerceIn(0, 100) else -1
            val eta = StudioSearchEngine.formatEta(task.etaSeconds)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surface)
                    .border(1.2.dp, palette.accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = task.title.ifBlank { "Downloading media..." },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = tokens.bodyFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        ),
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                        softWrap = false,
                    )
                    Text(
                        text = buildString {
                            append(if (pct >= 0) "$pct%" else "...")
                            if (task.speedKbps > 0) append(" • ${task.speedKbps} KB/s")
                            if (eta.isNotBlank()) append(" • $eta")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        ),
                        color = palette.accent,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.surface2)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(if (task.progress in 0f..1f) task.progress else 0.35f)
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.accent)
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioGenreAndEraDiscoverySection(
    localGenres: List<String>,
    onSelectQuery: (String) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val palette = tokens.palette
    val view = LocalView.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StudioSectionHeader(
            title = "Explore Genres & Eras",
            subtitle = "Tap any tile for instant catalog search",
            countBadge = "${studioGenreDiscoveryCatalog.size}"
        )

        // Era Quick Filter Rail
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(studioEraQuickChips, key = { it.id }) { era ->
                Row(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.surface)
                        .border(1.2.dp, era.accentTint.copy(alpha = 0.50f), RoundedCornerShape(999.dp))
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onSelectQuery(era.querySuffix)
                        }
                        .padding(horizontal = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(era.accentTint)
                    )
                    Text(
                        text = era.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = tokens.bodyFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        ),
                        color = palette.ink,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Responsive Bento Grid: 2 columns on phone, 3 on medium tablet, 4 on large tablet
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            val cols = when {
                maxWidth >= 900.dp -> 4
                maxWidth >= 600.dp -> 3
                else -> 2
            }
            val rows = remember(cols) { studioGenreDiscoveryCatalog.chunked(cols) }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rows.forEach { rowTiles ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowTiles.forEach { tile ->
                            StudioGenreBentoCard(
                                tile = tile,
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    onSelectQuery(tile.searchQuery)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        val remaining = cols - rowTiles.size
                        repeat(remaining) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Dynamic Local Library Genre Chips if available
        if (localGenres.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "FROM YOUR LIBRARY TAGS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp
                    ),
                    color = palette.inkMuted,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(localGenres, key = { it }) { genre ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.surface2)
                                .border(1.dp, palette.borderColor.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    onSelectQuery(genre)
                                }
                                .padding(horizontal = 11.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = genre,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.bodyFont,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp
                                ),
                                color = palette.ink,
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
}

@Composable
private fun StudioGenreBentoCard(
    tile: StudioGenreTile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val palette = tokens.palette
    val cardBg = if (palette.isDark) {
        Color(0xFF161822)
    } else {
        Color(0xFF1B1E2A)
    }
    val badgeFg = StudioSearchEngine.readableOnColor(tile.secondaryColor)

    Box(
        modifier = modifier
            .height(106.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(cardBg)
            .border(
                width = 1.4.dp,
                color = tile.primaryColor.copy(alpha = 0.55f),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
    ) {
        // Bespoke geometric Canvas motif background
        StudioGenreMotifCanvas(
            motif = tile.motif,
            primaryColor = tile.primaryColor,
            secondaryColor = tile.secondaryColor,
            isDark = true,
            modifier = Modifier.fillMaxSize()
        )

        // Left-side contrast gradient scrim so text NEVER loses legibility over Canvas lines
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xDC0E1018),
                            Color(0x9E0E1018),
                            Color(0x280E1018)
                        )
                    )
                )
        )

        // High-contrast editorial typography & era badge
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(tile.secondaryColor)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = tile.eraBadge,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.sp,
                        letterSpacing = 0.6.sp
                    ),
                    color = badgeFg,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = tile.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp,
                        lineHeight = 16.sp
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
                Text(
                    text = tile.subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.bodyFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.sp
                    ),
                    color = Color(0xFFD5D9E6),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }
        }
    }
}

// ============================================================================
// SECTION 5: TOP RESULT HERO & CATEGORIZED RESULT SECTIONS (ZERO OVERLAP)
// ============================================================================

@Composable
private fun StudioTopResultHeroCard(
    match: StudioTopHeroMatch,
    downloadedAudioIds: Set<String>,
    onOpenArtist: (YtArtistItem) -> Unit,
    onOpenAlbum: (YtAlbumItem) -> Unit,
    onPlayOnlineSong: (YtMusicItem) -> Unit,
    onWatchOnlineVideo: (YtMusicItem) -> Unit,
    onSaveOnlineSong: (YtMusicItem) -> Unit,
    onPlayLocalTrack: (TrackEntity) -> Unit,
    onToggleFavoriteLocal: (TrackEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val palette = tokens.palette
    val view = LocalView.current

    val title: String
    val subtitle: String
    val typeBadge: String
    val metaBadge: String?
    val imageModel: Any?
    val isCircularArt: Boolean
    val isWideVideo: Boolean
    val seedHex: String
    val accentHex: String

    when (match) {
        is StudioTopHeroMatch.ArtistMatch -> {
            title = match.artist.name
            subtitle = match.artist.subscribersText.ifBlank { "Verified Artist Profile" }
            typeBadge = "TOP ARTIST"
            metaBadge = "CATALOG"
            imageModel = match.artist.thumbnailUrl.takeIf { it.isNotBlank() }
            isCircularArt = true
            isWideVideo = false
            seedHex = "#7B4BFF"
            accentHex = "#53E5FF"
        }
        is StudioTopHeroMatch.AlbumMatch -> {
            title = match.entry.album.title
            subtitle = buildString {
                append(match.entry.album.artist)
                if (match.entry.album.year.isNotBlank()) append(" • ${match.entry.album.year}")
            }
            typeBadge = if (match.entry.isArchival) "ARCHIVAL RELEASE" else "TOP ALBUM"
            metaBadge = match.entry.album.releaseType.uppercase(Locale.US)
            imageModel = match.entry.album.thumbnailUrl.takeIf { it.isNotBlank() }
            isCircularArt = false
            isWideVideo = false
            seedHex = "#FF6B00"
            accentHex = "#FFD166"
        }
        is StudioTopHeroMatch.OnlineSongMatch -> {
            title = match.item.title
            subtitle = buildString {
                append(match.item.artist)
                if (match.item.album.isNotBlank() && !match.item.album.equals("Official Audio", ignoreCase = true)) {
                    append(" • ${match.item.album}")
                }
            }
            typeBadge = "TOP SONG"
            metaBadge = if (downloadedAudioIds.contains(match.item.videoId)) "OFFLINE"
            else if (match.item.durationSec > 0L) StudioSearchEngine.formatDurationSec(match.item.durationSec)
            else "STUDIO AUDIO"
            imageModel = match.item.thumbnailUrl.takeIf { it.isNotBlank() }
            isCircularArt = false
            isWideVideo = false
            seedHex = "#0096C7"
            accentHex = "#80FFDB"
        }
        is StudioTopHeroMatch.LocalTrackMatch -> {
            title = match.track.title
            subtitle = "${match.track.artist} • ${match.track.album}"
            typeBadge = "LOCAL LIBRARY"
            metaBadge = if (match.track.isHiRes) "HI-RES ${match.track.bitDepth}B" else match.track.codec.uppercase(Locale.US)
            imageModel = match.track.artUri
            isCircularArt = false
            isWideVideo = false
            seedHex = match.track.artSeedColorHex
            accentHex = match.track.artAccentColorHex
        }
        is StudioTopHeroMatch.VideoMatch -> {
            title = match.item.title
            subtitle = match.item.artist
            typeBadge = "OFFICIAL MV"
            metaBadge = if (match.item.durationSec > 0L) StudioSearchEngine.formatDurationSec(match.item.durationSec) else "HD VIDEO"
            imageModel = match.item.thumbnailUrl.takeIf { it.isNotBlank() }
            isCircularArt = false
            isWideVideo = true
            seedHex = "#E63946"
            accentHex = "#FFCA3A"
        }
    }

    val primaryButtonBg = palette.accent
    val primaryButtonFg = StudioSearchEngine.readableOnColor(primaryButtonBg)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(palette.surface)
            .border(1.5.dp, palette.accent.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
            .clickable {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                when (match) {
                    is StudioTopHeroMatch.ArtistMatch -> onOpenArtist(match.artist)
                    is StudioTopHeroMatch.AlbumMatch -> onOpenAlbum(match.entry.album)
                    is StudioTopHeroMatch.OnlineSongMatch -> onPlayOnlineSong(match.item)
                    is StudioTopHeroMatch.LocalTrackMatch -> onPlayLocalTrack(match.track)
                    is StudioTopHeroMatch.VideoMatch -> onWatchOnlineVideo(match.item)
                }
            }
    ) {
        StudioTopResultBackdropCanvas(
            accent = palette.accent,
            secondary = palette.accent2,
            isDark = palette.isDark,
            modifier = Modifier.matchParentSize()
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Badge Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(palette.accent)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = typeBadge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 9.sp,
                            letterSpacing = 0.8.sp
                        ),
                        color = primaryButtonFg,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!metaBadge.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(palette.surface2)
                            .border(1.dp, palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(7.dp))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = metaBadge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp
                            ),
                            color = palette.ink,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp)
                )
            }

            // Artwork + Title/Subtitle Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val artShape = when {
                    isCircularArt -> CircleShape
                    else -> RoundedCornerShape(14.dp)
                }
                Box(
                    modifier = Modifier
                        .then(
                            if (isWideVideo) Modifier.width(102.dp).height(64.dp)
                            else Modifier.size(72.dp)
                        )
                        .clip(artShape)
                        .background(palette.surface2)
                        .border(1.4.dp, palette.ink.copy(alpha = 0.22f), artShape)
                ) {
                    if (imageModel != null) {
                        AsyncImage(
                            model = imageModel,
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        StudioVinylPlaceholderCanvas(
                            seedHex = seedHex,
                            accentHex = accentHex,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp
                        ),
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = tokens.bodyFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp
                        ),
                        color = palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }
            }

            // Tactile 1-Tap Action Bar (Strictly non-overlapping)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (match) {
                    is StudioTopHeroMatch.ArtistMatch -> {
                        StudioHeroActionPill(
                            label = "Open Artist",
                            icon = Icons.Rounded.Person,
                            isPrimary = true,
                            onClick = { onOpenArtist(match.artist) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    is StudioTopHeroMatch.AlbumMatch -> {
                        StudioHeroActionPill(
                            label = "Open Album",
                            icon = Icons.Rounded.Album,
                            isPrimary = true,
                            onClick = { onOpenAlbum(match.entry.album) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    is StudioTopHeroMatch.OnlineSongMatch -> {
                        StudioHeroActionPill(
                            label = "Play",
                            icon = Icons.Rounded.PlayArrow,
                            isPrimary = true,
                            onClick = { onPlayOnlineSong(match.item) },
                            modifier = Modifier.weight(1f)
                        )
                        StudioHeroActionPill(
                            label = "Watch MV",
                            icon = Icons.Rounded.OndemandVideo,
                            isPrimary = false,
                            onClick = { onWatchOnlineVideo(match.item) },
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.surface2)
                                .border(1.dp, palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    onSaveOnlineSong(match.item)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkAdd,
                                contentDescription = "Save track",
                                tint = palette.ink,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    is StudioTopHeroMatch.LocalTrackMatch -> {
                        StudioHeroActionPill(
                            label = "Play Track",
                            icon = Icons.Rounded.PlayArrow,
                            isPrimary = true,
                            onClick = { onPlayLocalTrack(match.track) },
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.surface2)
                                .border(1.dp, palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    onToggleFavoriteLocal(match.track)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (match.track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = if (match.track.isFavorite) Color(0xFFFF4D7D) else palette.ink,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    is StudioTopHeroMatch.VideoMatch -> {
                        StudioHeroActionPill(
                            label = "Watch MV",
                            icon = Icons.Rounded.OndemandVideo,
                            isPrimary = true,
                            onClick = { onWatchOnlineVideo(match.item) },
                            modifier = Modifier.weight(1f)
                        )
                        StudioHeroActionPill(
                            label = "Audio",
                            icon = Icons.Rounded.Headphones,
                            isPrimary = false,
                            onClick = { onPlayOnlineSong(match.item) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioHeroActionPill(
    label: String,
    icon: ImageVector,
    isPrimary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val palette = tokens.palette
    val view = LocalView.current
    val bg = if (isPrimary) palette.accent else palette.surface2
    val fg = if (isPrimary) StudioSearchEngine.readableOnColor(palette.accent) else palette.ink

    Row(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .then(
                if (!isPrimary) Modifier.border(1.dp, palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                else Modifier
            )
            .clickable {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onClick()
            }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = tokens.bodyFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp
            ),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StudioOnlineSongRow(
    item: YtMusicItem,
    query: String,
    isAudioSaved: Boolean,
    isVideoSaved: Boolean,
    activeTask: DownloadTaskProgress?,
    onPlayAudio: () -> Unit,
    onDownloadAudio: () -> Unit,
    onSaveTrack: () -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val palette = tokens.palette
    val view = LocalView.current

    val titleAnnotated = remember(item.title, query, palette.accent) {
        StudioSearchEngine.buildHighlightedText(
            text = item.title,
            query = query,
            highlightBg = palette.accent.copy(alpha = 0.24f),
            highlightFg = palette.ink
        )
    }
    val subtitleText = remember(item.artist, item.album) {
        val cleanAlbum = item.album.trim()
        if (cleanAlbum.isNotBlank() &&
            !cleanAlbum.equals("Official Audio", ignoreCase = true) &&
            !cleanAlbum.equals("YouTube Music", ignoreCase = true)
        ) {
            "${item.artist} • $cleanAlbum"
        } else {
            item.artist
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface)
            .border(1.1.dp, palette.borderColor.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onPlayAudio()
                },
                onLongClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    onOpenMenu()
                }
            )
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1:1 Album Artwork + Offline Pin + Duration Pill
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(palette.surface2)
                    .border(1.dp, palette.borderColor.copy(alpha = 0.35f), RoundedCornerShape(11.dp))
            ) {
                if (item.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = item.thumbnailUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    StudioVinylPlaceholderCanvas(
                        seedHex = "#4B56D2",
                        accentHex = "#FF74B1",
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (isAudioSaved || isVideoSaved) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .clip(RoundedCornerShape(bottomStart = 6.dp))
                            .background(palette.accent)
                            .padding(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OfflinePin,
                            contentDescription = "Saved offline",
                            tint = StudioSearchEngine.readableOnColor(palette.accent),
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
                if (item.durationSec > 0L) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .clip(RoundedCornerShape(topEnd = 5.dp))
                            .background(Color(0xCC0D0E14))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = StudioSearchEngine.formatDurationSec(item.durationSec),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.sp
                            ),
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Guaranteed Weight(1f) + Single-Line Ellipsis Text Column (Zero Overlap)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = titleAnnotated,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = tokens.bodyFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    ),
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = tokens.bodyFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp
                    ),
                    color = palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }

            // Compact Fixed-Width Trailing Action Buttons
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Download Button / Active Progress Ring
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (isAudioSaved) palette.accent.copy(alpha = 0.18f)
                            else palette.surface2
                        )
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onDownloadAudio()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (activeTask != null) {
                        CircularProgressIndicator(
                            progress = { if (activeTask.progress in 0f..1f) activeTask.progress else 0.4f },
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = palette.accent
                        )
                    } else {
                        Icon(
                            imageVector = if (isAudioSaved) Icons.Rounded.Check else Icons.Rounded.Download,
                            contentDescription = "Download audio",
                            tint = if (isAudioSaved) palette.accent else palette.ink,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Save to Library Bookmark
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(palette.surface2)
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onSaveTrack()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = "Save track",
                        tint = palette.ink,
                        modifier = Modifier.size(16.dp)
                    )
                }

                // More Options
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onOpenMenu()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "More options",
                        tint = palette.inkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Inline Live Download Progress Strip if downloading
        if (activeTask != null) {
            val pct = if (activeTask.progress >= 0f) (activeTask.progress * 100f).toInt().coerceIn(0, 100) else -1
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.5.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.surface2)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(if (activeTask.progress in 0f..1f) activeTask.progress else 0.4f)
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.accent)
                    )
                }
                Text(
                    text = if (pct >= 0) "$pct%" else "Saving...",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp
                    ),
                    color = palette.accent,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StudioLocalTrackRow(
    scored: StudioScoredLocalTrack,
    query: String,
    isCurrentTrack: Boolean,
    onPlay: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val palette = tokens.palette
    val view = LocalView.current
    val track = scored.track

    val titleAnnotated = remember(track.title, query, palette.accent) {
        StudioSearchEngine.buildHighlightedText(
            text = track.title,
            query = query,
            highlightBg = palette.accent.copy(alpha = 0.24f),
            highlightFg = palette.ink
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (isCurrentTrack) palette.accent.copy(alpha = 0.10f) else palette.surface)
            .border(
                width = if (isCurrentTrack) 1.6.dp else 1.1.dp,
                color = if (isCurrentTrack) palette.accent else palette.borderColor.copy(alpha = 0.35f),
                shape = RoundedCornerShape(16.dp)
            )
            .combinedClickable(
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onPlay()
                },
                onLongClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    onOpenMenu()
                }
            )
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Cover Art / Vinyl Placeholder
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(palette.surface2)
                .border(1.dp, palette.borderColor.copy(alpha = 0.35f), RoundedCornerShape(11.dp))
        ) {
            if (!track.artUri.isNullOrBlank()) {
                AsyncImage(
                    model = track.artUri,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                StudioVinylPlaceholderCanvas(
                    seedHex = track.artSeedColorHex,
                    accentHex = track.artAccentColorHex,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (isCurrentTrack) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x990D0E14)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "Now playing",
                        tint = palette.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Metadata Column (weight 1f + single line ellipsis)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = titleAnnotated,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = tokens.bodyFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                ),
                color = if (isCurrentTrack) palette.accent else palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (track.isHiRes) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(palette.accent2.copy(alpha = 0.22f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "HI-RES",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 8.sp
                            ),
                            color = palette.ink,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Text(
                    text = "${track.artist} • ${StudioSearchEngine.formatDurationMs(track.durationMs)}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = tokens.bodyFont,
                        fontSize = 12.sp
                    ),
                    color = palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                    softWrap = false,
                )
            }
        }

        // Compact Fixed-Width Trailing Actions: Favorite, Play Next, Queue, More
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onToggleFavorite()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (track.isFavorite) Color(0xFFFF4D7D) else palette.inkMuted,
                    modifier = Modifier.size(17.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(palette.surface2)
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onPlayNext()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Play next",
                    tint = palette.ink,
                    modifier = Modifier.size(16.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(palette.surface2)
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onAddToQueue()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.QueueMusic,
                    contentDescription = "Add to queue",
                    tint = palette.ink,
                    modifier = Modifier.size(16.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onOpenMenu()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Track options",
                    tint = palette.inkMuted,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
private fun StudioAlbumsShelf(
    albums: List<StudioAlbumEntry>,
    onOpenAlbum: (YtAlbumItem) -> Unit
) {
    val view = LocalView.current
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(albums, key = { "${it.album.browseId}_${it.album.title}_${it.isArchival}" }) { entry ->
            StudioAlbumCoverCard(
                entry = entry,
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onOpenAlbum(entry.album)
                },
                modifier = Modifier.width(148.dp)
            )
        }
    }
}

@Composable
private fun StudioAlbumsGrid(
    albums: List<StudioAlbumEntry>,
    onOpenAlbum: (YtAlbumItem) -> Unit
) {
    val view = LocalView.current
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        val cols = when {
            maxWidth >= 900.dp -> 4
            maxWidth >= 600.dp -> 3
            else -> 2
        }
        val rows = remember(albums, cols) { albums.chunked(cols) }
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowItems.forEach { entry ->
                        StudioAlbumCoverCard(
                            entry = entry,
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                onOpenAlbum(entry.album)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(cols - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioAlbumCoverCard(
    entry: StudioAlbumEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val palette = tokens.palette
    val album = entry.album

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface)
            .border(1.1.dp, palette.borderColor.copy(alpha = 0.36f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.surface2)
        ) {
            if (album.thumbnailUrl.isNotBlank()) {
                AsyncImage(
                    model = album.thumbnailUrl,
                    contentDescription = album.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                StudioVinylPlaceholderCanvas(
                    seedHex = "#3F37C9",
                    accentHex = "#F72585",
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (entry.isArchival) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.accent)
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "ARCHIVE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 8.sp
                        ),
                        color = StudioSearchEngine.readableOnColor(palette.accent),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (album.year.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xCC0D0E14))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = album.year,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp
                        ),
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = album.title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = tokens.bodyFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                ),
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
            Text(
                text = album.artist.ifBlank { album.releaseType },
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.bodyFont,
                    fontSize = 11.sp
                ),
                color = palette.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun StudioArtistsShelf(
    artists: List<YtArtistItem>,
    onOpenArtist: (YtArtistItem) -> Unit
) {
    val view = LocalView.current
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(artists, key = { "${it.browseId}_${it.name}" }) { artist ->
            StudioArtistCircleCard(
                artist = artist,
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onOpenArtist(artist)
                },
                modifier = Modifier.width(108.dp)
            )
        }
    }
}

@Composable
private fun StudioArtistsGrid(
    artists: List<YtArtistItem>,
    onOpenArtist: (YtArtistItem) -> Unit
) {
    val view = LocalView.current
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        val cols = when {
            maxWidth >= 900.dp -> 5
            maxWidth >= 600.dp -> 4
            else -> 3
        }
        val rows = remember(artists, cols) { artists.chunked(cols) }
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            rows.forEach { rowArtists ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowArtists.forEach { artist ->
                        StudioArtistCircleCard(
                            artist = artist,
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                onOpenArtist(artist)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(cols - rowArtists.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioArtistCircleCard(
    artist: YtArtistItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val palette = tokens.palette

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface)
            .border(1.1.dp, palette.borderColor.copy(alpha = 0.34f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(palette.surface2)
                .border(1.6.dp, palette.accent.copy(alpha = 0.50f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (artist.thumbnailUrl.isNotBlank()) {
                AsyncImage(
                    model = artist.thumbnailUrl,
                    contentDescription = artist.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = artist.name,
                    tint = palette.inkMuted,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
        Text(
            text = artist.name,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = tokens.bodyFont,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            ),
            color = palette.ink,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
            softWrap = false,
        )
        Text(
            text = artist.subscribersText.ifBlank { "Artist" },
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontSize = 9.sp
            ),
            color = palette.inkMuted,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
            softWrap = false,
        )
    }
}

@Composable
private fun StudioMusicVideosShelf(
    videos: List<YtMusicItem>,
    downloadedVideoIds: Set<String>,
    onWatchVideo: (YtMusicItem) -> Unit,
    onOpenMenu: (YtMusicItem) -> Unit
) {
    val view = LocalView.current
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(videos, key = { "mv_${it.videoId}" }) { video ->
            StudioMusicVideoCard(
                video = video,
                isDownloaded = downloadedVideoIds.contains(video.videoId),
                onWatch = {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onWatchVideo(video)
                },
                onOpenMenu = {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    onOpenMenu(video)
                },
                modifier = Modifier.width(234.dp)
            )
        }
    }
}

@Composable
private fun StudioMusicVideosGrid(
    videos: List<YtMusicItem>,
    downloadedVideoIds: Set<String>,
    onWatchVideo: (YtMusicItem) -> Unit,
    onOpenMenu: (YtMusicItem) -> Unit
) {
    val view = LocalView.current
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        val cols = when {
            maxWidth >= 900.dp -> 3
            maxWidth >= 600.dp -> 2
            else -> 1
        }
        val rows = remember(videos, cols) { videos.chunked(cols) }
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            rows.forEach { rowVideos ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowVideos.forEach { video ->
                        StudioMusicVideoCard(
                            video = video,
                            isDownloaded = downloadedVideoIds.contains(video.videoId),
                            onWatch = {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                onWatchVideo(video)
                            },
                            onOpenMenu = {
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                onOpenMenu(video)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(cols - rowVideos.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StudioMusicVideoCard(
    video: YtMusicItem,
    isDownloaded: Boolean,
    onWatch: () -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val palette = tokens.palette

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface)
            .border(1.1.dp, palette.borderColor.copy(alpha = 0.36f), RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onWatch,
                onLongClick = onOpenMenu
            )
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Strict 16:9 Music Video Thumbnail
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(11.dp))
                .background(Color(0xFF101219))
        ) {
            if (video.thumbnailUrl.isNotBlank()) {
                AsyncImage(
                    model = video.thumbnailUrl,
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            // Subtle bottom vignette for readable overlay pills
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0x880B0C12))
                        )
                    )
            )
            // Centered Play Emblem
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color(0xCC0D0E14))
                    .border(1.4.dp, Color.White.copy(alpha = 0.85f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Watch music video",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            // Top-left MV badge
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xCC0D0E14))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (isDownloaded) "MP4 SAVED" else "VIDEO",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 8.sp
                    ),
                    color = if (isDownloaded) palette.accent else Color.White,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            // Bottom-right duration badge
            if (video.durationSec > 0L) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xD90D0E14))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = StudioSearchEngine.formatDurationSec(video.durationSec),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp
                        ),
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Video Title + Channel Row (weight 1f + menu button)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = tokens.bodyFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    ),
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
                Text(
                    text = buildString {
                        append(video.artist)
                        if (video.viewsText.isNotBlank()) append(" • ${video.viewsText}")
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.bodyFont,
                        fontSize = 11.sp
                    ),
                    color = palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenMenu),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Video options",
                    tint = palette.inkMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun StudioLyricMatchCard(
    match: StudioLyricMatch,
    query: String,
    onPlayTrack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val palette = tokens.palette
    val view = LocalView.current

    val highlightedLyric = remember(match.matchedLine, query, palette.accent) {
        StudioSearchEngine.buildHighlightedText(
            text = match.matchedLine,
            query = query,
            highlightBg = palette.accent,
            highlightFg = StudioSearchEngine.readableOnColor(palette.accent)
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(palette.surface)
            .border(1.2.dp, palette.accent2.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .clickable {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onPlayTrack()
            }
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // Track Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(palette.surface2)
            ) {
                if (!match.track.artUri.isNullOrBlank()) {
                    AsyncImage(
                        model = match.track.artUri,
                        contentDescription = match.track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    StudioVinylPlaceholderCanvas(
                        seedHex = match.track.artSeedColorHex,
                        accentHex = match.track.artAccentColorHex,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = match.track.title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = tokens.bodyFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    ),
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
                Text(
                    text = match.track.artist,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.bodyFont,
                        fontSize = 11.sp
                    ),
                    color = palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }

            if (match.timestampMs >= 0L) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(palette.surface2)
                        .border(1.dp, palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(7.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = StudioSearchEngine.formatDurationMs(match.timestampMs),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        ),
                        color = palette.ink,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(palette.accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play song",
                    tint = StudioSearchEngine.readableOnColor(palette.accent),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Synced Lyric Excerpt Block
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.surface2.copy(alpha = 0.72f))
                .padding(horizontal = 11.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (match.beforeLine.isNotBlank()) {
                Text(
                    text = match.beforeLine,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = tokens.bodyFont,
                        fontSize = 11.sp
                    ),
                    color = palette.inkMuted.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }
            Text(
                text = highlightedLyric,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = tokens.bodyFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                ),
                color = palette.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (match.afterLine.isNotBlank()) {
                Text(
                    text = match.afterLine,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = tokens.bodyFont,
                        fontSize = 11.sp
                    ),
                    color = palette.inkMuted.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun StudioPlaylistMatchRow(
    match: StudioPlaylistMatch,
    onPlayPlaylist: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val palette = tokens.palette
    val view = LocalView.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface)
            .border(1.1.dp, palette.borderColor.copy(alpha = 0.36f), RoundedCornerShape(16.dp))
            .clickable {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onPlayPlaylist(false)
            }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StudioPlaylistCoverCanvas(
            seedHex = match.playlist.coverSeedHex,
            accent = palette.accent,
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(11.dp))
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = match.playlist.name,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = tokens.bodyFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                ),
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
            Text(
                text = "${match.trackCount} tracks • ${match.matchReason}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.bodyFont,
                    fontSize = 11.sp
                ),
                color = palette.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(palette.surface2)
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onPlayPlaylist(true)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = "Shuffle playlist",
                    tint = palette.ink,
                    modifier = Modifier.size(16.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(palette.accent)
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onPlayPlaylist(false)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play playlist",
                    tint = StudioSearchEngine.readableOnColor(palette.accent),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun StudioDirectLinkBannerCard(
    videoId: String?,
    playlistTitle: String?,
    playlistCount: Int,
    onPlayDirectVideoAudio: () -> Unit,
    onWatchDirectVideo: () -> Unit,
    onPlayFirstPlaylistTrack: () -> Unit
) {
    if (videoId == null && playlistCount == 0) return
    val tokens = LocalOrngTokens.current
    val palette = tokens.palette
    val view = LocalView.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(palette.surface)
            .border(1.4.dp, palette.accent.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Link,
                    contentDescription = null,
                    tint = StudioSearchEngine.readableOnColor(palette.accent),
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = when {
                        playlistCount > 0 -> playlistTitle?.takeIf { it.isNotBlank() } ?: "YouTube Playlist Detected"
                        else -> "Direct Video Link Detected"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = tokens.bodyFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    ),
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
                Text(
                    text = if (playlistCount > 0) "$playlistCount tracks ready to stream"
                    else "ID: ${videoId.orEmpty()}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontSize = 10.sp
                    ),
                    color = palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (playlistCount > 0) {
                StudioHeroActionPill(
                    label = "Play Playlist",
                    icon = Icons.Rounded.PlayArrow,
                    isPrimary = true,
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onPlayFirstPlaylistTrack()
                    },
                    modifier = Modifier.weight(1f)
                )
            } else {
                StudioHeroActionPill(
                    label = "Play Audio",
                    icon = Icons.Rounded.Headphones,
                    isPrimary = true,
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onPlayDirectVideoAudio()
                    },
                    modifier = Modifier.weight(1f)
                )
                StudioHeroActionPill(
                    label = "Watch Video",
                    icon = Icons.Rounded.OndemandVideo,
                    isPrimary = false,
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onWatchDirectVideo()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StudioEmptySearchResultsCard(
    query: String,
    selectedScope: StudioSearchScope,
    onResetScope: () -> Unit,
    onOpenSongDetector: () -> Unit,
    onRetryQuery: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val palette = tokens.palette
    val view = LocalView.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(palette.surface)
            .border(1.2.dp, palette.borderColor.copy(alpha = 0.42f), RoundedCornerShape(22.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StudioEmptyTurntableCanvas(
            accent = palette.accent,
            secondary = palette.accent2,
            ink = palette.ink,
            isDark = palette.isDark,
            modifier = Modifier.size(116.dp)
        )

        Text(
            text = if (selectedScope == StudioSearchScope.ALL) {
                "No matches for \"$query\""
            } else {
                "No ${selectedScope.label.lowercase(Locale.US)} found for \"$query\""
            },
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = tokens.displayFont,
                fontWeight = FontWeight.Black,
                fontSize = 16.sp
            ),
            color = palette.ink,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            text = "Try another spelling, broaden the scope pill, or identify a song playing nearby.",
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = tokens.bodyFont,
                fontSize = 12.sp
            ),
            color = palette.inkMuted,
            textAlign = TextAlign.Center
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (selectedScope != StudioSearchScope.ALL) {
                StudioHeroActionPill(
                    label = "Show All",
                    icon = Icons.Rounded.GridView,
                    isPrimary = true,
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onResetScope()
                    },
                    modifier = Modifier.weight(1f)
                )
            } else {
                StudioHeroActionPill(
                    label = "Retry",
                    icon = Icons.Rounded.Refresh,
                    isPrimary = false,
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onRetryQuery()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            StudioHeroActionPill(
                label = "Song ID",
                icon = Icons.Rounded.GraphicEq,
                isPrimary = selectedScope == StudioSearchScope.ALL,
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onOpenSongDetector()
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StudioLocalSortControlRow(
    selectedSort: StudioLocalSortMode,
    onSelectSort: (StudioLocalSortMode) -> Unit
) {
    val tokens = LocalOrngTokens.current
    val palette = tokens.palette
    val view = LocalView.current

    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(StudioLocalSortMode.entries, key = { it.name }) { mode ->
            val active = mode == selectedSort
            val bg = if (active) palette.accent else palette.surface2
            val fg = if (active) StudioSearchEngine.readableOnColor(palette.accent) else palette.inkMuted
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(bg)
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onSelectSort(mode)
                    }
                    .padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (active) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = mode.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.bodyFont,
                        fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                        fontSize = 11.sp
                    ),
                    color = fg,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

// ============================================================================
// SECTION 6: OFFLINE VAULT STRIP, ACOUSTIC ID CARD & INTERACTIVE ACTION SHEETS
// ============================================================================

@Composable
private fun StudioOfflineVaultQuickStrip(
    offlineDownloads: List<OfflineDownloadItem>,
    onPlayOfflineItem: (OfflineDownloadItem) -> Unit
) {
    if (offlineDownloads.isEmpty()) return
    val tokens = LocalOrngTokens.current
    val palette = tokens.palette
    val view = LocalView.current
    val recentOffline = remember(offlineDownloads) {
        offlineDownloads.sortedByDescending { it.downloadedAt }.take(10)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StudioSectionHeader(
            title = "Offline Vault",
            subtitle = "Ready for instant playback without network",
            countBadge = "${offlineDownloads.size}"
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(recentOffline, key = { it.id }) { item ->
                Row(
                    modifier = Modifier
                        .width(214.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(palette.surface)
                        .border(1.1.dp, palette.borderColor.copy(alpha = 0.36f), RoundedCornerShape(15.dp))
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onPlayOfflineItem(item)
                        }
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.surface2),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!item.coverLocalPath.isNullOrBlank()) {
                            AsyncImage(
                                model = item.coverLocalPath,
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = if (item.isVideo) Icons.Rounded.OndemandVideo else Icons.Rounded.OfflinePin,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = tokens.bodyFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            ),
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(palette.accent.copy(alpha = 0.18f))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = item.codec.uppercase(Locale.US),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 8.sp
                                    ),
                                    color = palette.ink,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = item.artist,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.bodyFont,
                                    fontSize = 10.sp
                                ),
                                color = palette.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioAcousticIdSpotlightCard(
    onOpenSongDetector: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val palette = tokens.palette
    val view = LocalView.current
    val badgeFg = StudioSearchEngine.readableOnColor(palette.accent)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(palette.surface)
            .border(1.3.dp, palette.accent.copy(alpha = 0.48f), RoundedCornerShape(18.dp))
            .clickable {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onOpenSongDetector()
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(palette.accent),
            contentAlignment = Alignment.Center
        ) {
            StudioAcousticWaveCanvas(
                isActive = false,
                barColor = badgeFg,
                modifier = Modifier.size(22.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "Acoustic Song ID",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = tokens.displayFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp
                ),
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
            Text(
                text = "Identify music playing around you in seconds",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.bodyFont,
                    fontSize = 11.sp
                ),
                color = palette.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(palette.surface2)
                .border(1.dp, palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                text = "Listen",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.bodyFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp
                ),
                color = palette.ink,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StudioSheetActionRow(
    icon: ImageVector,
    label: String,
    subtitle: String? = null,
    tint: Color? = null,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val palette = tokens.palette
    val view = LocalView.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onClick()
            }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.surface2),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint ?: palette.ink,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = tokens.bodyFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                ),
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.bodyFont,
                        fontSize = 11.sp
                    ),
                    color = palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = palette.inkMuted.copy(alpha = 0.7f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudioOnlineTrackActionSheet(
    item: YtMusicItem,
    isAudioSaved: Boolean,
    isVideoSaved: Boolean,
    onDismiss: () -> Unit,
    onPlayAudio: () -> Unit,
    onWatchVideo: () -> Unit,
    onSaveToLibrary: () -> Unit,
    onDownloadAudio: () -> Unit,
    onDownloadVideo: () -> Unit,
    onOpenArtist: () -> Unit,
    onOpenAlbum: () -> Unit,
    onCopyLink: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val palette = tokens.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surface,
        contentColor = palette.ink,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Sheet Track Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surface2)
                ) {
                    if (item.thumbnailUrl.isNotBlank()) {
                        AsyncImage(
                            model = item.thumbnailUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        StudioVinylPlaceholderCanvas(
                            seedHex = "#5A4FCF",
                            accentHex = "#FF6EA8",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp
                        ),
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                    Text(
                        text = buildString {
                            append(item.artist)
                            if (item.durationSec > 0L) append(" • ${StudioSearchEngine.formatDurationSec(item.durationSec)}")
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = tokens.bodyFont,
                            fontSize = 12.sp
                        ),
                        color = palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }
            }

            HorizontalDivider(color = palette.borderColor.copy(alpha = 0.35f))

            StudioSheetActionRow(
                icon = Icons.Rounded.PlayArrow,
                label = "Play Official Audio",
                subtitle = "Stream directly in BOUNZE! audio engine",
                tint = palette.accent,
                onClick = { onDismiss(); onPlayAudio() }
            )
            StudioSheetActionRow(
                icon = Icons.Rounded.OndemandVideo,
                label = "Watch Music Video",
                subtitle = "Open in Cinema Video Stage",
                onClick = { onDismiss(); onWatchVideo() }
            )
            StudioSheetActionRow(
                icon = Icons.Rounded.BookmarkAdd,
                label = "Save to Library",
                subtitle = "Pin track to your BOUNZE! collection",
                onClick = { onDismiss(); onSaveToLibrary() }
            )
            StudioSheetActionRow(
                icon = if (isAudioSaved) Icons.Rounded.OfflinePin else Icons.Rounded.Download,
                label = if (isAudioSaved) "Offline Audio Saved (Re-download)" else "Download HQ Audio (M4A)",
                subtitle = "Includes cover art & synced lyrics when available",
                tint = if (isAudioSaved) palette.accent else null,
                onClick = { onDismiss(); onDownloadAudio() }
            )
            StudioSheetActionRow(
                icon = if (isVideoSaved) Icons.Rounded.OfflinePin else Icons.Rounded.Download,
                label = if (isVideoSaved) "Offline Video Saved (Re-download)" else "Download HD Video (MP4)",
                subtitle = "Adaptive HD video & audio mux",
                tint = if (isVideoSaved) palette.accent else null,
                onClick = { onDismiss(); onDownloadVideo() }
            )
            StudioSheetActionRow(
                icon = Icons.Rounded.Person,
                label = "Go to Artist",
                subtitle = item.artist,
                onClick = { onDismiss(); onOpenArtist() }
            )
            StudioSheetActionRow(
                icon = Icons.Rounded.Album,
                label = "Go to Album",
                subtitle = item.album.ifBlank { "Resolve full release" },
                onClick = { onDismiss(); onOpenAlbum() }
            )
            StudioSheetActionRow(
                icon = Icons.Rounded.ContentCopy,
                label = "Copy Link",
                subtitle = "https://music.youtube.com/watch?v=${item.videoId}",
                onClick = { onDismiss(); onCopyLink() }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudioLocalTrackActionSheet(
    track: TrackEntity,
    onDismiss: () -> Unit,
    onPlayNow: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEditTags: () -> Unit,
    onOpenNowPlaying: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val palette = tokens.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surface,
        contentColor = palette.ink,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surface2)
                ) {
                    if (!track.artUri.isNullOrBlank()) {
                        AsyncImage(
                            model = track.artUri,
                            contentDescription = track.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        StudioVinylPlaceholderCanvas(
                            seedHex = track.artSeedColorHex,
                            accentHex = track.artAccentColorHex,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp
                        ),
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                    Text(
                        text = "${track.artist} • ${track.technicalBadge}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontSize = 10.sp
                        ),
                        color = palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }
            }

            HorizontalDivider(color = palette.borderColor.copy(alpha = 0.35f))

            StudioSheetActionRow(
                icon = Icons.Rounded.PlayArrow,
                label = "Play Now",
                tint = palette.accent,
                onClick = { onDismiss(); onPlayNow() }
            )
            StudioSheetActionRow(
                icon = Icons.Rounded.SkipNext,
                label = "Play Next",
                subtitle = "Insert immediately after current track",
                onClick = { onDismiss(); onPlayNext() }
            )
            StudioSheetActionRow(
                icon = Icons.Rounded.QueueMusic,
                label = "Add to Queue",
                subtitle = "Append to end of playback queue",
                onClick = { onDismiss(); onAddToQueue() }
            )
            StudioSheetActionRow(
                icon = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                label = if (track.isFavorite) "Remove from Favorites" else "Add to Favorites",
                tint = if (track.isFavorite) Color(0xFFFF4D7D) else null,
                onClick = { onDismiss(); onToggleFavorite() }
            )
            StudioSheetActionRow(
                icon = Icons.Rounded.Edit,
                label = "Edit Metadata Tags",
                subtitle = "Title, artist, album, genre & artwork",
                onClick = { onDismiss(); onEditTags() }
            )
            StudioSheetActionRow(
                icon = Icons.Rounded.Equalizer,
                label = "Open Now Playing Stage",
                onClick = { onDismiss(); onOpenNowPlaying() }
            )
        }
    }
}

// ============================================================================
// SECTION 7: PUBLIC FLAGSHIP ENTRY POINT — BounzeRedesignedSearchTabScreen
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun BounzeRedesignedSearchTabScreen(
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
    val palette = tokens.palette
    val context = LocalContext.current
    val view = LocalView.current
    val clipboard = LocalClipboardManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val configWidthDp = LocalConfiguration.current.screenWidthDp
    val companionSeed = remember(companionBuddyId) { companionBuddyId.hashCode() }

    val cleanTracks = remember(tracks) { TrackSanitizer.filterCleanTracks(tracks) }
    val tracksById = remember(cleanTracks) { cleanTracks.associateBy { it.id } }

    var query by remember { mutableStateOf("") }
    var selectedScope by remember { mutableStateOf(StudioSearchScope.ALL) }
    var localSortMode by remember { mutableStateOf(StudioLocalSortMode.RELEVANCE) }
    var retryNonce by remember { mutableIntStateOf(0) }
    var results by remember { mutableStateOf(StudioUnifiedSearchResults()) }

    var isVoiceListening by remember { mutableStateOf(false) }
    var activeOnlineAlbum by remember { mutableStateOf<YtAlbumItem?>(null) }
    var activeOnlineArtist by remember { mutableStateOf<YtArtistItem?>(null) }
    var albumReturnArtist by remember { mutableStateOf<YtArtistItem?>(null) }
    var menuOnlineItem by remember { mutableStateOf<YtMusicItem?>(null) }
    var menuLocalTrack by remember { mutableStateOf<TrackEntity?>(null) }
    var toastMessage by remember { mutableStateOf<String?>(null) }
    var isResolvingLink by remember { mutableStateOf(false) }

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

    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2200L)
            toastMessage = null
        }
    }

    val recentSearches = remember(recentSearchesJson) {
        runCatching { Json.decodeFromString<List<String>>(recentSearchesJson) }
            .getOrDefault(emptyList())
            .filter { it.isNotBlank() }
    }

    fun saveRecentTerm(term: String) {
        val trimmed = term.trim()
        if (trimmed.length < 2) return
        val updated = (listOf(trimmed) + recentSearches.filterNot { it.equals(trimmed, ignoreCase = true) }).take(14)
        onSaveRecentSearches(Json.encodeToString(updated))
    }

    fun removeRecentTerm(term: String) {
        val updated = recentSearches.filterNot { it.equals(term, ignoreCase = true) }
        onSaveRecentSearches(Json.encodeToString(updated))
    }

    fun clearRecentTerms() {
        onSaveRecentSearches("[]")
        toastMessage = "Recent searches cleared"
    }

    fun openArtistProfile(artist: YtArtistItem) {
        BounzeArtistClickLock.recordArtistTap(
            displayName = artist.name,
            browseId = artist.browseId,
            thumbnailUrl = artist.thumbnailUrl
        )
        albumReturnArtist = null
        activeOnlineAlbum = null
        activeOnlineArtist = artist
    }

    fun openAlbumDetail(album: YtAlbumItem, fromArtist: YtArtistItem? = null) {
        albumReturnArtist = fromArtist
        activeOnlineArtist = null
        activeOnlineAlbum = album
    }

    fun toggleVoiceSearch() {
        if (isVoiceListening) {
            isVoiceListening = false
            runCatching { speechRecognizer?.stopListening() }
            return
        }
        val recognizer = speechRecognizer
        if (recognizer == null) {
            toastMessage = "Voice recognition unavailable on this device"
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isVoiceListening = true
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                isVoiceListening = false
            }
            override fun onError(error: Int) {
                isVoiceListening = false
                toastMessage = "Could not hear clearly — try again"
            }
            override fun onResults(bundle: Bundle?) {
                isVoiceListening = false
                val spoken = bundle
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (spoken.isNotBlank()) {
                    query = spoken
                    saveRecentTerm(spoken)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotBlank()) {
                    query = partial
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        runCatching {
            recognizer.startListening(intent)
            isVoiceListening = true
        }.onFailure {
            isVoiceListening = false
            toastMessage = "Microphone permission required for voice search"
        }
    }

    // BackHandler for inline Album / Artist detail overlays & voice mode
    BackHandler(enabled = activeOnlineAlbum != null || activeOnlineArtist != null || isVoiceListening) {
        when {
            isVoiceListening -> {
                isVoiceListening = false
                runCatching { speechRecognizer?.stopListening() }
            }
            activeOnlineAlbum != null -> {
                activeOnlineAlbum = null
                val parentArtist = albumReturnArtist
                albumReturnArtist = null
                if (parentArtist != null) {
                    activeOnlineArtist = parentArtist
                }
            }
            activeOnlineArtist != null -> {
                activeOnlineArtist = null
            }
        }
    }

    val downloadedAudioIds = remember(offlineDownloads) {
        offlineDownloads.filter { !it.isVideo }.map { it.videoId }.toSet()
    }
    val downloadedVideoIds = remember(offlineDownloads) {
        offlineDownloads.filter { it.isVideo }.map { it.videoId }.toSet()
    }
    val favoriteTracks = remember(cleanTracks) {
        cleanTracks.filter { it.isFavorite }
    }
    val quickPlayTracks = remember(cleanTracks) {
        cleanTracks
            .sortedByDescending { it.playCount * 12 + (if (it.isFavorite) 40 else 0) }
            .take(12)
    }
    val localGenres = remember(cleanTracks) {
        cleanTracks
            .map { it.genre.trim() }
            .filter { it.isNotBlank() && !it.equals("Unknown", ignoreCase = true) }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(10)
            .map { it.key }
    }

    val trimmedQuery = query.trim()
    val hasActiveQuery = trimmedQuery.isNotEmpty()
    val directVideoId = remember(trimmedQuery) { YouTubeMusicService.extractYouTubeVideoId(trimmedQuery) }
    val directPlaylistId = remember(trimmedQuery) { YouTubeMusicService.extractPlaylistId(trimmedQuery) }

    // Instant Local Search + 280ms Debounced Parallel Online & Archival Search Engine
    LaunchedEffect(trimmedQuery, cleanTracks, lyrics, playlists, playlistRefs, localSortMode, retryNonce) {
        if (trimmedQuery.isBlank()) {
            results = StudioUnifiedSearchResults()
            return@LaunchedEffect
        }

        // Phase 1: Instant zero-latency local search (tracks, synced lyrics, playlists)
        val localMatched = StudioSearchEngine.searchLocalTracks(cleanTracks, trimmedQuery, localSortMode)
        val lyricsMatched = StudioSearchEngine.searchLyricsFullText(lyrics, tracksById, trimmedQuery)
        val playlistsMatched = StudioSearchEngine.searchLocalPlaylists(playlists, playlistRefs, tracksById, trimmedQuery)

        val immediateHero = StudioSearchEngine.resolveTopHeroMatch(
            rawQuery = trimmedQuery,
            artists = if (results.query == trimmedQuery) results.onlineArtists else emptyList(),
            albums = if (results.query == trimmedQuery) results.onlineAlbums else emptyList(),
            songs = if (results.query == trimmedQuery) results.onlineSongs else emptyList(),
            localTracks = localMatched,
            videos = if (results.query == trimmedQuery) results.onlineVideos else emptyList()
        )

        results = results.copy(
            query = trimmedQuery,
            localTracks = localMatched,
            lyricMatches = lyricsMatched,
            playlistMatches = playlistsMatched,
            topHero = immediateHero,
            isOnlineLoading = trimmedQuery.length >= 2,
            networkNotice = null
        )

        if (trimmedQuery.length < 2) {
            results = results.copy(
                onlineSongs = emptyList(),
                onlineAlbums = emptyList(),
                onlineArtists = emptyList(),
                onlineVideos = emptyList(),
                playlistImportTitle = null,
                playlistImportItems = emptyList(),
                isOnlineLoading = false,
                hasCompletedOnline = true
            )
            return@LaunchedEffect
        }

        // Phase 2: Clean 280ms debounce before parallel catalog fetch
        delay(280L)

        var playlistTitle: String? = null
        var playlistItems: List<YtMusicItem> = emptyList()
        var songsRaw: List<YtMusicItem> = emptyList()
        var albumsRaw: List<YtAlbumItem> = emptyList()
        var artistsRaw: List<YtArtistItem> = emptyList()
        var videosRaw: List<YtMusicItem> = emptyList()
        var archivalBundle = BounzeArchivalDiscographyEngine.ArchivalSearchResult()
        var archivalArtists: List<YtArtistItem> = emptyList()
        var notice: String? = null

        runCatching {
            coroutineScope {
                val songsDef = async {
                    runCatching { YouTubeCatalogService.searchOfficialSongs(trimmedQuery, maxItems = 20) }
                        .getOrDefault(emptyList())
                }
                val albumsDef = async {
                    runCatching { YouTubeCatalogService.searchAlbums(trimmedQuery, maxItems = 14) }
                        .getOrDefault(emptyList())
                }
                val archivalDef = async {
                    runCatching { BounzeArchivalDiscographyEngine.searchArchivalAlbumsAndTracks(trimmedQuery) }
                        .getOrDefault(BounzeArchivalDiscographyEngine.ArchivalSearchResult())
                }
                val artistsDef = async {
                    runCatching { YouTubeCatalogService.searchArtists(trimmedQuery) }
                        .getOrDefault(emptyList())
                }
                val archivalArtistsDef = async {
                    runCatching { BounzeArchivalDiscographyEngine.searchArchivalArtists(trimmedQuery) }
                        .getOrDefault(emptyList())
                }
                val videosDef = async {
                    runCatching { YouTubeMusicService.searchMusic(trimmedQuery, videosOnly = true) }
                        .getOrDefault(emptyList())
                }
                val playlistDef = if (directPlaylistId != null) {
                    async {
                        runCatching { YouTubeMusicService.fetchYouTubePlaylistItems(trimmedQuery) }
                            .getOrNull()
                    }
                } else null

                songsRaw = songsDef.await()
                albumsRaw = albumsDef.await()
                archivalBundle = archivalDef.await()
                artistsRaw = artistsDef.await()
                archivalArtists = archivalArtistsDef.await()
                videosRaw = videosDef.await()
                playlistDef?.await()?.let { (title, items) ->
                    playlistTitle = title
                    playlistItems = items
                }
            }
        }.onFailure {
            notice = "Showing local matches — online catalog temporarily unreachable"
        }

        val rankedSongs = StudioSearchEngine.rankOnlineSongs(
            rawSongs = songsRaw,
            archivalTracks = archivalBundle.tracks,
            rawQuery = trimmedQuery
        )
        val rankedAlbums = StudioSearchEngine.mergeAndRankAlbums(
            onlineAlbums = albumsRaw,
            archivalAlbums = archivalBundle.albums,
            rawQuery = trimmedQuery
        )
        val rankedArtists = StudioSearchEngine.rankOnlineArtists(
            rawArtists = artistsRaw,
            archivalArtists = archivalArtists,
            rawQuery = trimmedQuery
        )
        val rankedVideos = StudioSearchEngine.rankOnlineVideos(
            rawVideos = videosRaw,
            rawQuery = trimmedQuery
        )
        val topHero = StudioSearchEngine.resolveTopHeroMatch(
            rawQuery = trimmedQuery,
            artists = rankedArtists,
            albums = rankedAlbums,
            songs = rankedSongs,
            localTracks = localMatched,
            videos = rankedVideos
        )

        results = results.copy(
            query = trimmedQuery,
            onlineSongs = rankedSongs,
            onlineAlbums = rankedAlbums,
            onlineArtists = rankedArtists,
            onlineVideos = rankedVideos,
            topHero = topHero,
            playlistImportTitle = playlistTitle,
            playlistImportItems = playlistItems,
            isOnlineLoading = false,
            hasCompletedOnline = true,
            networkNotice = notice
        )
    }

    val scopeCounts by remember(results) {
        derivedStateOf {
            mapOf(
                StudioSearchScope.ALL to (results.totalOnlineCount + results.totalLocalCount),
                StudioSearchScope.SONGS to results.onlineSongs.size,
                StudioSearchScope.ALBUMS to results.onlineAlbums.size,
                StudioSearchScope.ARTISTS to results.onlineArtists.size,
                StudioSearchScope.VIDEOS to results.onlineVideos.size,
                StudioSearchScope.LOCAL to results.localTracks.size,
                StudioSearchScope.LYRICS to results.lyricMatches.size,
                StudioSearchScope.PLAYLISTS to results.playlistMatches.size
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Pinned Edge-to-Edge Editorial Search Header
            StudioPinnedSearchHeader(
                query = query,
                onQueryChange = { next -> query = next },
                onSubmitSearch = { submitted ->
                    val clean = submitted.trim()
                    if (clean.isNotEmpty()) {
                        saveRecentTerm(clean)
                    }
                    keyboard?.hide()
                    focusManager.clearFocus()
                },
                onClearQuery = {
                    query = ""
                    selectedScope = StudioSearchScope.ALL
                },
                selectedScope = selectedScope,
                onSelectScope = { scope ->
                    selectedScope = scope
                    coroutineScope.launch {
                        listState.animateScrollToItem(0)
                    }
                },
                scopeCounts = scopeCounts,
                isSearchingOnline = results.isOnlineLoading,
                isVoiceListening = isVoiceListening,
                onToggleVoiceSearch = { toggleVoiceSearch() },
                onOpenSongDetector = onOpenSongDetector,
                onPasteFromClipboard = {
                    val clipText = clipboard.getText()?.text?.trim().orEmpty()
                    if (clipText.isNotBlank()) {
                        query = clipText
                        saveRecentTerm(clipText)
                        toastMessage = "Pasted from clipboard"
                    } else {
                        toastMessage = "Clipboard is empty"
                    }
                },
                totalLocalCount = cleanTracks.size,
                googleAccount = googleAccount,
                onSignInGoogle = onSignInGoogle,
                companionSeed = companionSeed,
                focusRequester = focusRequester,
                hasActiveQuery = hasActiveQuery
            )

            // Main Scrollable Studio Content
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(
                    top = 14.dp,
                    bottom = navBarBottom + 132.dp
                ),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Active Downloads Live Banner (visible in both Home and Results)
                if (activeDownloads.isNotEmpty()) {
                    item(key = "active_downloads_banner") {
                        StudioActiveDownloadsBanner(activeDownloads = activeDownloads)
                    }
                }

                if (!hasActiveQuery) {
                    // ====================================================
                    // ZERO-QUERY DISCOVERY & BROWSE HOME
                    // ====================================================

                    if (recentSearches.isNotEmpty()) {
                        item(key = "home_recent_searches") {
                            StudioRecentSearchesRail(
                                recentSearches = recentSearches,
                                onSelectSearch = { term ->
                                    query = term
                                    saveRecentTerm(term)
                                    keyboard?.hide()
                                },
                                onRemoveSearch = { term -> removeRecentTerm(term) },
                                onClearAll = { clearRecentTerms() }
                            )
                        }
                    }

                    item(key = "home_local_quick_access") {
                        StudioLocalLibraryQuickStrip(
                            allTracks = cleanTracks,
                            favoriteTracks = favoriteTracks,
                            quickPlayTracks = quickPlayTracks,
                            currentTrackId = currentTrackId,
                            offlineDownloadsCount = offlineDownloads.size,
                            onPlayTrack = onPlayTrack,
                            onToggleFavorite = onToggleFavorite,
                            onPickFiles = onPickFiles,
                            onFilterToLocal = {
                                selectedScope = StudioSearchScope.LOCAL
                                focusRequester.requestFocus()
                            }
                        )
                    }

                    if (offlineDownloads.isNotEmpty()) {
                        item(key = "home_offline_vault") {
                            StudioOfflineVaultQuickStrip(
                                offlineDownloads = offlineDownloads,
                                onPlayOfflineItem = { dl ->
                                    val matchingLocal = cleanTracks.firstOrNull {
                                        it.id == dl.id || it.uriString.contains(dl.localPath)
                                    }
                                    if (matchingLocal != null) {
                                        onPlayTrack(matchingLocal, cleanTracks)
                                    } else {
                                        val ytProxy = YtMusicItem(
                                            videoId = dl.videoId,
                                            title = dl.title,
                                            artist = dl.artist,
                                            album = dl.album,
                                            durationSec = dl.durationSec,
                                            thumbnailUrl = dl.coverLocalPath.orEmpty(),
                                            isVideo = dl.isVideo
                                        )
                                        if (dl.isVideo) onWatchYouTubeVideo(ytProxy)
                                        else onPlayYouTubeAudio(ytProxy)
                                    }
                                }
                            )
                        }
                    }

                    item(key = "home_genre_bento") {
                        StudioGenreAndEraDiscoverySection(
                            localGenres = localGenres,
                            onSelectQuery = { selectedQuery ->
                                query = selectedQuery
                                saveRecentTerm(selectedQuery)
                                keyboard?.hide()
                            }
                        )
                    }

                    item(key = "home_acoustic_id_spotlight") {
                        StudioAcousticIdSpotlightCard(
                            onOpenSongDetector = onOpenSongDetector
                        )
                    }
                } else {
                    // ====================================================
                    // LIVE UNIFIED SEARCH RESULTS
                    // ====================================================

                    // Network Fallback Notice if offline
                    if (!results.networkNotice.isNullOrBlank()) {
                        item(key = "network_notice") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.surface2)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Radio,
                                    contentDescription = null,
                                    tint = palette.warning,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = results.networkNotice.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.bodyFont,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp
                                    ),
                                    color = palette.inkMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Direct YouTube Video / Playlist URL Card
                    if (directVideoId != null || results.playlistImportItems.isNotEmpty()) {
                        item(key = "direct_link_card") {
                            StudioDirectLinkBannerCard(
                                videoId = directVideoId,
                                playlistTitle = results.playlistImportTitle,
                                playlistCount = results.playlistImportItems.size,
                                onPlayDirectVideoAudio = {
                                    directVideoId?.let { vid ->
                                        onPlayYouTubeAudio(
                                            YtMusicItem(
                                                videoId = vid,
                                                title = "YouTube Audio ($vid)",
                                                artist = "Direct Stream",
                                                thumbnailUrl = "https://i.ytimg.com/vi/$vid/hqdefault.jpg",
                                                isVideo = false
                                            )
                                        )
                                    }
                                },
                                onWatchDirectVideo = {
                                    directVideoId?.let { vid ->
                                        onWatchYouTubeVideo(
                                            YtMusicItem(
                                                videoId = vid,
                                                title = "YouTube Video ($vid)",
                                                artist = "Direct Video",
                                                thumbnailUrl = "https://i.ytimg.com/vi/$vid/hqdefault.jpg",
                                                isVideo = true
                                            )
                                        )
                                    }
                                },
                                onPlayFirstPlaylistTrack = {
                                    results.playlistImportItems.firstOrNull()?.let { first ->
                                        onPlayYouTubeAudio(first)
                                    }
                                }
                            )
                        }
                    }

                    // Top Result Hero Card (only in ALL scope)
                    val topHero = results.topHero
                    if (selectedScope == StudioSearchScope.ALL && topHero != null) {
                        item(key = "top_hero_card") {
                            StudioTopResultHeroCard(
                                match = topHero,
                                downloadedAudioIds = downloadedAudioIds,
                                onOpenArtist = { artist ->
                                    saveRecentTerm(trimmedQuery)
                                    openArtistProfile(artist)
                                },
                                onOpenAlbum = { album ->
                                    saveRecentTerm(trimmedQuery)
                                    openAlbumDetail(album)
                                },
                                onPlayOnlineSong = { song ->
                                    saveRecentTerm(trimmedQuery)
                                    onPlayYouTubeAudio(song)
                                },
                                onWatchOnlineVideo = { vid ->
                                    saveRecentTerm(trimmedQuery)
                                    onWatchYouTubeVideo(vid)
                                },
                                onSaveOnlineSong = { song ->
                                    onSaveYouTubeTrack(song)
                                    toastMessage = "Saved \"${song.title}\""
                                },
                                onPlayLocalTrack = { track ->
                                    saveRecentTerm(trimmedQuery)
                                    onPlayTrack(track, results.localTracks.map { it.track })
                                },
                                onToggleFavoriteLocal = onToggleFavorite
                            )
                        }
                    }

                    // Loading Skeletons while Online Catalog Fetches
                    if (results.isOnlineLoading && results.onlineSongs.isEmpty() && results.onlineArtists.isEmpty() &&
                        selectedScope != StudioSearchScope.LOCAL &&
                        selectedScope != StudioSearchScope.LYRICS &&
                        selectedScope != StudioSearchScope.PLAYLISTS
                    ) {
                        item(key = "online_loading_skeletons") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StudioSkeletonShimmerCard(isDark = palette.isDark, height = 104.dp, cornerRadius = 20.dp)
                                StudioSkeletonShimmerCard(isDark = palette.isDark, height = 68.dp, cornerRadius = 16.dp)
                                StudioSkeletonShimmerCard(isDark = palette.isDark, height = 68.dp, cornerRadius = 16.dp)
                                StudioSkeletonShimmerCard(isDark = palette.isDark, height = 68.dp, cornerRadius = 16.dp)
                            }
                        }
                    }

                    // 1. ONLINE SONGS SECTION
                    val showSongs = selectedScope == StudioSearchScope.ALL || selectedScope == StudioSearchScope.SONGS
                    val visibleSongs = if (selectedScope == StudioSearchScope.ALL) results.onlineSongs.take(6) else results.onlineSongs
                    if (showSongs && visibleSongs.isNotEmpty()) {
                        item(key = "hdr_online_songs") {
                            StudioSectionHeader(
                                title = "Songs",
                                countBadge = "${results.onlineSongs.size}",
                                actionLabel = if (selectedScope == StudioSearchScope.ALL && results.onlineSongs.size > 6) "See all" else null,
                                onActionClick = if (selectedScope == StudioSearchScope.ALL && results.onlineSongs.size > 6) {
                                    { selectedScope = StudioSearchScope.SONGS }
                                } else null
                            )
                        }
                        items(visibleSongs, key = { "song_${it.videoId}" }) { song ->
                            StudioOnlineSongRow(
                                item = song,
                                query = trimmedQuery,
                                isAudioSaved = downloadedAudioIds.contains(song.videoId),
                                isVideoSaved = downloadedVideoIds.contains(song.videoId),
                                activeTask = activeDownloads[song.videoId],
                                onPlayAudio = {
                                    saveRecentTerm(trimmedQuery)
                                    onPlayYouTubeAudio(song)
                                },
                                onDownloadAudio = {
                                    onDownloadYouTubeMedia(song, false)
                                    toastMessage = "Downloading \"${song.title}\""
                                },
                                onSaveTrack = {
                                    onSaveYouTubeTrack(song)
                                    toastMessage = "Saved \"${song.title}\""
                                },
                                onOpenMenu = { menuOnlineItem = song }
                            )
                        }
                    }

                    // 2. ARTISTS SECTION
                    val showArtists = selectedScope == StudioSearchScope.ALL || selectedScope == StudioSearchScope.ARTISTS
                    if (showArtists && results.onlineArtists.isNotEmpty()) {
                        item(key = "hdr_artists") {
                            StudioSectionHeader(
                                title = "Artists",
                                countBadge = "${results.onlineArtists.size}",
                                actionLabel = if (selectedScope == StudioSearchScope.ALL && results.onlineArtists.size > 4) "See all" else null,
                                onActionClick = if (selectedScope == StudioSearchScope.ALL && results.onlineArtists.size > 4) {
                                    { selectedScope = StudioSearchScope.ARTISTS }
                                } else null
                            )
                        }
                        item(key = "content_artists") {
                            if (selectedScope == StudioSearchScope.ARTISTS) {
                                StudioArtistsGrid(
                                    artists = results.onlineArtists,
                                    onOpenArtist = { artist ->
                                        saveRecentTerm(trimmedQuery)
                                        openArtistProfile(artist)
                                    }
                                )
                            } else {
                                StudioArtistsShelf(
                                    artists = results.onlineArtists,
                                    onOpenArtist = { artist ->
                                        saveRecentTerm(trimmedQuery)
                                        openArtistProfile(artist)
                                    }
                                )
                            }
                        }
                    }

                    // 3. ALBUMS & ARCHIVAL RELEASES SECTION
                    val showAlbums = selectedScope == StudioSearchScope.ALL || selectedScope == StudioSearchScope.ALBUMS
                    if (showAlbums && results.onlineAlbums.isNotEmpty()) {
                        item(key = "hdr_albums") {
                            val archivalCount = results.onlineAlbums.count { it.isArchival }
                            StudioSectionHeader(
                                title = "Albums & Releases",
                                subtitle = if (archivalCount > 0) "Includes $archivalCount archival catalog releases" else null,
                                countBadge = "${results.onlineAlbums.size}",
                                actionLabel = if (selectedScope == StudioSearchScope.ALL && results.onlineAlbums.size > 4) "See all" else null,
                                onActionClick = if (selectedScope == StudioSearchScope.ALL && results.onlineAlbums.size > 4) {
                                    { selectedScope = StudioSearchScope.ALBUMS }
                                } else null
                            )
                        }
                        item(key = "content_albums") {
                            if (selectedScope == StudioSearchScope.ALBUMS) {
                                StudioAlbumsGrid(
                                    albums = results.onlineAlbums,
                                    onOpenAlbum = { album ->
                                        saveRecentTerm(trimmedQuery)
                                        openAlbumDetail(album)
                                    }
                                )
                            } else {
                                StudioAlbumsShelf(
                                    albums = results.onlineAlbums,
                                    onOpenAlbum = { album ->
                                        saveRecentTerm(trimmedQuery)
                                        openAlbumDetail(album)
                                    }
                                )
                            }
                        }
                    }

                    // 4. OFFICIAL MUSIC VIDEOS SECTION (16:9)
                    val showVideos = selectedScope == StudioSearchScope.ALL || selectedScope == StudioSearchScope.VIDEOS
                    if (showVideos && results.onlineVideos.isNotEmpty()) {
                        item(key = "hdr_videos") {
                            StudioSectionHeader(
                                title = "Official Music Videos",
                                countBadge = "${results.onlineVideos.size}",
                                actionLabel = if (selectedScope == StudioSearchScope.ALL && results.onlineVideos.size > 3) "See all" else null,
                                onActionClick = if (selectedScope == StudioSearchScope.ALL && results.onlineVideos.size > 3) {
                                    { selectedScope = StudioSearchScope.VIDEOS }
                                } else null
                            )
                        }
                        item(key = "content_videos") {
                            if (selectedScope == StudioSearchScope.VIDEOS) {
                                StudioMusicVideosGrid(
                                    videos = results.onlineVideos,
                                    downloadedVideoIds = downloadedVideoIds,
                                    onWatchVideo = { video ->
                                        saveRecentTerm(trimmedQuery)
                                        onWatchYouTubeVideo(video)
                                    },
                                    onOpenMenu = { video -> menuOnlineItem = video }
                                )
                            } else {
                                StudioMusicVideosShelf(
                                    videos = results.onlineVideos,
                                    downloadedVideoIds = downloadedVideoIds,
                                    onWatchVideo = { video ->
                                        saveRecentTerm(trimmedQuery)
                                        onWatchYouTubeVideo(video)
                                    },
                                    onOpenMenu = { video -> menuOnlineItem = video }
                                )
                            }
                        }
                    }

                    // 5. LOCAL LIBRARY TRACKS SECTION
                    val showLocal = selectedScope == StudioSearchScope.ALL || selectedScope == StudioSearchScope.LOCAL
                    val visibleLocal = if (selectedScope == StudioSearchScope.ALL) results.localTracks.take(5) else results.localTracks
                    if (showLocal && visibleLocal.isNotEmpty()) {
                        item(key = "hdr_local_tracks") {
                            StudioSectionHeader(
                                title = "In Your Library",
                                countBadge = "${results.localTracks.size}",
                                actionLabel = if (selectedScope == StudioSearchScope.ALL && results.localTracks.size > 5) "See all" else null,
                                onActionClick = if (selectedScope == StudioSearchScope.ALL && results.localTracks.size > 5) {
                                    { selectedScope = StudioSearchScope.LOCAL }
                                } else null
                            )
                        }
                        if (selectedScope == StudioSearchScope.LOCAL) {
                            item(key = "local_sort_controls") {
                                StudioLocalSortControlRow(
                                    selectedSort = localSortMode,
                                    onSelectSort = { mode -> localSortMode = mode }
                                )
                            }
                        }
                        val localQueue = results.localTracks.map { it.track }
                        items(visibleLocal, key = { "local_${it.track.id}" }) { scored ->
                            StudioLocalTrackRow(
                                scored = scored,
                                query = trimmedQuery,
                                isCurrentTrack = scored.track.id == currentTrackId,
                                onPlay = {
                                    saveRecentTerm(trimmedQuery)
                                    onPlayTrack(scored.track, localQueue)
                                },
                                onPlayNext = {
                                    onPlayNext(scored.track)
                                    toastMessage = "Playing next: ${scored.track.title}"
                                },
                                onAddToQueue = {
                                    onAddToQueue(scored.track)
                                    toastMessage = "Queued: ${scored.track.title}"
                                },
                                onToggleFavorite = { onToggleFavorite(scored.track) },
                                onOpenMenu = { menuLocalTrack = scored.track }
                            )
                        }
                    }

                    // 6. SYNCED LYRICS FULL-TEXT MATCHES SECTION
                    val showLyrics = selectedScope == StudioSearchScope.ALL || selectedScope == StudioSearchScope.LYRICS
                    val visibleLyrics = if (selectedScope == StudioSearchScope.ALL) results.lyricMatches.take(4) else results.lyricMatches
                    if (showLyrics && visibleLyrics.isNotEmpty()) {
                        item(key = "hdr_lyrics_matches") {
                            StudioSectionHeader(
                                title = "Lyrics Matches",
                                subtitle = "Matched inside synced local lyrics",
                                countBadge = "${results.lyricMatches.size}",
                                actionLabel = if (selectedScope == StudioSearchScope.ALL && results.lyricMatches.size > 4) "See all" else null,
                                onActionClick = if (selectedScope == StudioSearchScope.ALL && results.lyricMatches.size > 4) {
                                    { selectedScope = StudioSearchScope.LYRICS }
                                } else null
                            )
                        }
                        items(visibleLyrics, key = { "lyr_${it.track.id}_${it.timestampMs}" }) { lyricMatch ->
                            StudioLyricMatchCard(
                                match = lyricMatch,
                                query = trimmedQuery,
                                onPlayTrack = {
                                    saveRecentTerm(trimmedQuery)
                                    onPlayTrack(lyricMatch.track, results.lyricMatches.map { it.track })
                                }
                            )
                        }
                    }

                    // 7. LOCAL PLAYLISTS SECTION
                    val showPlaylists = selectedScope == StudioSearchScope.ALL || selectedScope == StudioSearchScope.PLAYLISTS
                    if (showPlaylists && results.playlistMatches.isNotEmpty()) {
                        item(key = "hdr_playlists_matches") {
                            StudioSectionHeader(
                                title = "Playlists",
                                countBadge = "${results.playlistMatches.size}"
                            )
                        }
                        items(results.playlistMatches, key = { "pl_${it.playlist.id}" }) { plMatch ->
                            StudioPlaylistMatchRow(
                                match = plMatch,
                                onPlayPlaylist = { shuffle ->
                                    val queue = if (shuffle) plMatch.tracks.shuffled() else plMatch.tracks
                                    val first = queue.firstOrNull()
                                    if (first != null) {
                                        onPlayTrack(first, queue)
                                    } else {
                                        toastMessage = "Playlist \"${plMatch.playlist.name}\" has no tracks yet"
                                    }
                                }
                            )
                        }
                    }

                    // 8. DIRECT YOUTUBE PLAYLIST ITEMS SECTION
                    if (results.playlistImportItems.isNotEmpty() &&
                        (selectedScope == StudioSearchScope.ALL || selectedScope == StudioSearchScope.SONGS)
                    ) {
                        item(key = "hdr_direct_playlist_tracks") {
                            StudioSectionHeader(
                                title = results.playlistImportTitle?.ifBlank { "Playlist Tracks" } ?: "Playlist Tracks",
                                countBadge = "${results.playlistImportItems.size}"
                            )
                        }
                        items(results.playlistImportItems.take(25), key = { "plitem_${it.videoId}" }) { item ->
                            StudioOnlineSongRow(
                                item = item,
                                query = trimmedQuery,
                                isAudioSaved = downloadedAudioIds.contains(item.videoId),
                                isVideoSaved = downloadedVideoIds.contains(item.videoId),
                                activeTask = activeDownloads[item.videoId],
                                onPlayAudio = { onPlayYouTubeAudio(item) },
                                onDownloadAudio = {
                                    onDownloadYouTubeMedia(item, false)
                                    toastMessage = "Downloading \"${item.title}\""
                                },
                                onSaveTrack = {
                                    onSaveYouTubeTrack(item)
                                    toastMessage = "Saved \"${item.title}\""
                                },
                                onOpenMenu = { menuOnlineItem = item }
                            )
                        }
                    }

                    // 9. EMPTY STATE FOR ACTIVE SCOPE
                    val currentScopeCount = scopeCounts[selectedScope] ?: 0
                    val showEmpty = !results.isOnlineLoading &&
                        ((selectedScope == StudioSearchScope.ALL && results.isCompletelyEmpty) ||
                            (selectedScope != StudioSearchScope.ALL && currentScopeCount == 0))
                    if (showEmpty) {
                        item(key = "empty_search_state") {
                            StudioEmptySearchResultsCard(
                                query = trimmedQuery,
                                selectedScope = selectedScope,
                                onResetScope = { selectedScope = StudioSearchScope.ALL },
                                onOpenSongDetector = onOpenSongDetector,
                                onRetryQuery = { retryNonce++ }
                            )
                        }
                    }
                }
            }
        }

        // Subtle Non-Blocking Toast / Resolving Feedback Pill
        AnimatedVisibility(
            visible = toastMessage != null || isResolvingLink,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = navBarBottom + 92.dp, start = 20.dp, end = 20.dp)
        ) {
            val pillBg = palette.ink
            val pillFg = StudioSearchEngine.readableOnColor(pillBg)
            Row(
                modifier = Modifier
                    .widthIn(max = (configWidthDp - 40).coerceAtLeast(240).dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(pillBg)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isResolvingLink) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = pillFg
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = if (isResolvingLink) "Opening catalog page..." else toastMessage.orEmpty(),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = tokens.bodyFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    ),
                    color = pillFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }
        }

        // Inline Full-Screen Artist Detail Overlay
        val openedArtist = activeOnlineArtist
        if (openedArtist != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.bg)
            ) {
                StreamArtistDetailScreen(
                    artist = openedArtist,
                    onBack = { activeOnlineArtist = null },
                    onPlayTrack = { track, _ -> onPlayYouTubeAudio(track) },
                    onOpenAlbum = { album -> openAlbumDetail(album, fromArtist = openedArtist) },
                    onPlayVideo = onWatchYouTubeVideo,
                    onLongPressTrack = { track -> menuOnlineItem = track },
                    onOpenRelatedArtist = { related -> openArtistProfile(related) },
                    onOpenNowPlaying = onOpenNowPlaying
                )
            }
        }

        // Inline Full-Screen Album Detail Overlay
        val openedAlbum = activeOnlineAlbum
        if (openedAlbum != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.bg)
            ) {
                StreamAlbumDetailScreen(
                    album = openedAlbum,
                    onBack = {
                        activeOnlineAlbum = null
                        val returnTo = albumReturnArtist
                        albumReturnArtist = null
                        if (returnTo != null) {
                            activeOnlineArtist = returnTo
                        }
                    },
                    onOpenNowPlaying = onOpenNowPlaying,
                    onPlayTrack = { track, _ -> onPlayYouTubeAudio(track) },
                    onPlayVideo = onWatchYouTubeVideo,
                    onOpenArtist = { artist -> openArtistProfile(artist) },
                    onLongPressTrack = { track -> menuOnlineItem = track }
                )
            }
        }

        // Online Track Action Sheet
        menuOnlineItem?.let { item ->
            StudioOnlineTrackActionSheet(
                item = item,
                isAudioSaved = downloadedAudioIds.contains(item.videoId),
                isVideoSaved = downloadedVideoIds.contains(item.videoId),
                onDismiss = { menuOnlineItem = null },
                onPlayAudio = { onPlayYouTubeAudio(item) },
                onWatchVideo = { onWatchYouTubeVideo(item) },
                onSaveToLibrary = {
                    onSaveYouTubeTrack(item)
                    toastMessage = "Saved \"${item.title}\""
                },
                onDownloadAudio = {
                    onDownloadYouTubeMedia(item, false)
                    toastMessage = "Downloading M4A: ${item.title}"
                },
                onDownloadVideo = {
                    onDownloadYouTubeMedia(item, true)
                    toastMessage = "Downloading MP4: ${item.title}"
                },
                onOpenArtist = {
                    coroutineScope.launch {
                        isResolvingLink = true
                        val resolved = runCatching { YouTubeCatalogService.resolveArtistForTrack(item) }.getOrNull()
                        isResolvingLink = false
                        if (resolved != null) {
                            openArtistProfile(resolved)
                        } else {
                            toastMessage = "Could not open artist page"
                        }
                    }
                },
                onOpenAlbum = {
                    coroutineScope.launch {
                        isResolvingLink = true
                        val resolved = runCatching { YouTubeCatalogService.resolveAlbumForTrack(item) }.getOrNull()
                        isResolvingLink = false
                        if (resolved != null) {
                            openAlbumDetail(resolved)
                        } else {
                            toastMessage = "Could not open album page"
                        }
                    }
                },
                onCopyLink = {
                    clipboard.setText(AnnotatedString("https://music.youtube.com/watch?v=${item.videoId}"))
                    toastMessage = "Track link copied"
                }
            )
        }

        // Local Track Action Sheet
        menuLocalTrack?.let { track ->
            StudioLocalTrackActionSheet(
                track = track,
                onDismiss = { menuLocalTrack = null },
                onPlayNow = { onPlayTrack(track, cleanTracks) },
                onPlayNext = {
                    onPlayNext(track)
                    toastMessage = "Playing next: ${track.title}"
                },
                onAddToQueue = {
                    onAddToQueue(track)
                    toastMessage = "Added to queue: ${track.title}"
                },
                onToggleFavorite = { onToggleFavorite(track) },
                onEditTags = { onEditTags(track) },
                onOpenNowPlaying = onOpenNowPlaying
            )
        }
    }
}
