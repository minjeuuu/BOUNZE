@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.example.orng.online

import androidx.compose.foundation.layout.heightIn

import androidx.compose.runtime.produceState

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.orng.ui.BounzeMascotLoader
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Global live Now Playing bridge so users inside full-screen Artist Profile or Album View
 * can control playback or jump straight to Now Playing with 1 tap | no pressing Back needed!
 */
data class CatalogMiniPlayerSnapshot(
    val title: String = "",
    val artist: String = "",
    val artworkUrl: String = "",
    val isPlaying: Boolean = false
)

object CatalogNowPlayingBridge {
    private val _snapshot = MutableStateFlow(CatalogMiniPlayerSnapshot())
    val snapshot = _snapshot.asStateFlow()

    @Volatile var onTogglePlayPause: (() -> Unit)? = null
    @Volatile var onSkipNext: (() -> Unit)? = null
    @Volatile var onOpenFullNowPlaying: (() -> Unit)? = null

    fun publish(
        title: String,
        artist: String,
        artworkUrl: String,
        isPlaying: Boolean,
        togglePlayPause: () -> Unit,
        skipNext: () -> Unit,
        openNowPlaying: () -> Unit
    ) {
        onTogglePlayPause = togglePlayPause
        onSkipNext = skipNext
        onOpenFullNowPlaying = openNowPlaying
        _snapshot.value = CatalogMiniPlayerSnapshot(
            title = title,
            artist = artist,
            artworkUrl = artworkUrl,
            isPlaying = isPlaying
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CatalogFloatingNowPlayingBar(
    onDismissParentAndOpenPlayer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snap by CatalogNowPlayingBridge.snapshot.collectAsState()
    if (snap.title.isBlank()) return
    val tokens = LocalOrngTokens.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .padding(end = 4.dp, bottom = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 4.dp, y = 4.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF000000))
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF141622))
                .border(2.4.dp, Color(0xFFCCFF00), RoundedCornerShape(16.dp))
                .clickable {
                    onDismissParentAndOpenPlayer()
                    CatalogNowPlayingBridge.onOpenFullNowPlaying?.invoke()
                }
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF23263A))
                    .border(1.8.dp, Color(0xFFCCFF00), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (snap.artworkUrl.isNotBlank()) {
                    AsyncImage(
                        model = snap.artworkUrl,
                        contentDescription = snap.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Rounded.Album, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(22.dp))
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "NOW PLAYING | TAP TO OPEN",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 8.5.sp,
                        letterSpacing = 0.8.sp
                    ),
                    color = Color(0xFFCCFF00),
                    maxLines = 1
                )
                Text(
                    text = snap.title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.fillMaxWidth().catalogMarquee()
                )
                Text(
                    text = snap.artist.ifBlank { "BOUNZE! Audio" },
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 10.sp),
                    color = Color(0xFFCBD5E1),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFCCFF00))
                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                    .clickable { CatalogNowPlayingBridge.onTogglePlayPause?.invoke() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (snap.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (snap.isPlaying) "Pause" else "Play",
                    tint = Color(0xFF111111),
                    modifier = Modifier.size(22.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF23263A))
                    .border(1.8.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                    .clickable { CatalogNowPlayingBridge.onSkipNext?.invoke() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

enum class StreamSearchFilter(val id: String, val label: String) {
    ALL("all", "ALL"),
    TRACKS("tracks", "TRACKS"),
    ALBUMS("albums", "ALBUMS"),
    ARTISTS("artists", "ARTISTS"),
    VIDEOS("videos", "VIDEOS")
}

private enum class ArtistProfileTab(val id: String, val label: String) {
    OVERVIEW("overview", "OVERVIEW"),
    ALL_SONGS("songs", "SONGS"),
    DISCOGRAPHY("discography", "ALBUMS"),
    VIDEOS("videos", "VIDEOS"),
    CONCERTS("concerts", "SETLISTS")
}

data class YtAlbumItem(
    val browseId: String,
    val playlistId: String = "",
    val title: String,
    val artist: String,
    val year: String = "",
    val thumbnailUrl: String = "",
    val trackCountHint: Int = 0,
    val releaseType: String = "Album",
    val releaseDateIso: String = ""
)

data class YtArtistItem(
    val browseId: String,
    val name: String,
    val subscribersText: String = "",
    val thumbnailUrl: String = ""
)

data class YtAlbumDetails(
    val album: YtAlbumItem,
    val tracks: List<YtMusicItem>,
    val musicVideos: List<YtMusicItem>,
    val description: String = ""
)

data class YtArtistDetails(
    val artist: YtArtistItem,
    val topTracks: List<YtMusicItem>,
    val albums: List<YtAlbumItem>,
    val musicVideos: List<YtMusicItem>,
    val singles: List<YtAlbumItem> = emptyList(),
    val relatedArtists: List<YtArtistItem> = emptyList(),
    val bannerUrl: String = "",
    val description: String = "",
    val monthlyListenersText: String = "",
    val allSongs: List<YtMusicItem> = topTracks,
    val archivalAndUnreleased: List<YtAlbumItem> = emptyList(),
    val unreleasedTracks: List<YtMusicItem> = emptyList(),
    val archiveSourceBadges: List<String> = emptyList()
)

data class StreamSearchBundle(
    val query: String,
    val tracks: List<YtMusicItem> = emptyList(),
    val albums: List<YtAlbumItem> = emptyList(),
    val artists: List<YtArtistItem> = emptyList(),
    val videos: List<YtMusicItem> = emptyList()
)

private data class RemixBrowseEndpoint(
    val browseId: String,
    val params: String = ""
)

private data class ParsedArtistPageShell(
    val details: YtArtistDetails,
    val allSongsEndpoint: RemixBrowseEndpoint? = null,
    val allAlbumsEndpoint: RemixBrowseEndpoint? = null,
    val allSinglesEndpoint: RemixBrowseEndpoint? = null,
    val allVideosEndpoint: RemixBrowseEndpoint? = null
)

@OptIn(ExperimentalFoundationApi::class)
private fun Modifier.catalogMarquee(): Modifier = this.basicMarquee(
    iterations = Int.MAX_VALUE,
    initialDelayMillis = 850,
    repeatDelayMillis = 1200,
    spacing = MarqueeSpacing(28.dp),
    velocity = 34.dp
)

object YouTubeCatalogService {

    private const val WEB_REMIX_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36"
    private const val CACHE_TTL_MS = 12 * 60 * 1000L

    // YouTube Music (WEB_REMIX) Search Filter Params
    private const val PARAM_SONGS = "EgWKAQIIAWoKEAkQChAFEAMQBA%3D%3D"
    private const val PARAM_ALBUMS = "EgWKAQIYAWoKEAkQChAFEAMQBA%3D%3D"
    private const val PARAM_ARTISTS = "EgWKAQIgAWoKEAkQChAFEAMQBA%3D%3D"
    private const val PARAM_VIDEOS = "EgWKAQIQAWoKEAkQChAFEAMQBA%3D%3D"

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val songSearchCache = ConcurrentHashMap<String, Pair<Long, List<YtMusicItem>>>()
    private val albumSearchCache = ConcurrentHashMap<String, Pair<Long, List<YtAlbumItem>>>()
    private val artistSearchCache = ConcurrentHashMap<String, Pair<Long, List<YtArtistItem>>>()
    private val albumDetailCache = ConcurrentHashMap<String, Pair<Long, YtAlbumDetails>>()
    private val artistDetailCache = ConcurrentHashMap<String, Pair<Long, YtArtistDetails>>()
    private val artistBioCache = ConcurrentHashMap<String, Pair<Long, Pair<String, String>>>()

    private val nonSongNoiseTerms = listOf(
        "reaction", "reacts to", "review", "interview", "podcast", "unboxing",
        "1 hour", "10 hours", "looped", "slowed", "sped up", "nightcore", "8d audio",
        "karaoke", "instrumental", "tutorial", "guitar lesson", "piano cover",
        "drum cover", "vocal coach", "explained", "behind the scenes", "making of",
        "teaser", "trailer", "#shorts", "fancam", "lyric prank", "megamix", "nonstop"
    )

    private val googleSizeParamRegex = Regex("""=w\d+-h\d+[^&\s]*""")
    private val googleSquareParamRegex = Regex("""=s\d+[^&\s]*""")

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .connectionPool(ConnectionPool(16, 5, TimeUnit.MINUTES))
            .build()
    }

    fun clearCaches() {
        songSearchCache.clear()
        albumSearchCache.clear()
        artistSearchCache.clear()
        albumDetailCache.clear()
        artistDetailCache.clear()
        artistBioCache.clear()
    }

    /**
     * Upgrades tiny YouTube Music thumbnails (`=w60-h60`, `=s88`, `default.jpg`) into crisp,
     * high-resolution, face-centered images (`-p-l95-rj` for portraits) so artist photos and
     * album covers are always razor-sharp and never blurry or letterboxed.
     */
    fun upgradeArtworkUrl(rawUrl: String, targetSizePx: Int = 720, portraitFocus: Boolean = false): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return ""
        val clean = when {
            trimmed.startsWith("//") -> "https:$trimmed"
            trimmed.startsWith("http://") -> "https://${trimmed.removePrefix("http://")}"
            else -> trimmed
        }
        val effectivePx = targetSizePx.coerceAtLeast(1080)

        // 1. Google / YouTube Music / YouTube Channel art (upgrades every size token cleanly)
        if (clean.contains("googleusercontent.com", ignoreCase = true) ||
            clean.contains("ggpht.com", ignoreCase = true)
        ) {
            val suffix = if (portraitFocus) {
                "=w$effectivePx-h$effectivePx-p-l95-rj"
            } else {
                "=w$effectivePx-h$effectivePx-l95-rj"
            }
            val eqIdx = clean.lastIndexOf('=')
            val slashIdx = clean.lastIndexOf('/')
            return when {
                googleSizeParamRegex.containsMatchIn(clean) ->
                    clean.replace(googleSizeParamRegex, suffix)
                googleSquareParamRegex.containsMatchIn(clean) ->
                    clean.replace(googleSquareParamRegex, "=s$effectivePx-c-k-c0x00ffffff-no-rj")
                eqIdx > slashIdx && eqIdx > 0 ->
                    clean.substring(0, eqIdx) + suffix
                else -> clean + suffix
            }
        }

        // 2. Apple Music / iTunes high-res square covers (never leave 60x60 or 100x100 blurry thumbnails)
        if (clean.contains("mzstatic.com", ignoreCase = true)) {
            val ext = if (clean.endsWith(".png", ignoreCase = true)) "png" else "jpg"
    
        // 6. Deezer CDN covers (upgrade blurry 56x56 / 250x250 / 500x500 -> crisp 1000x1000)
        if (clean.contains("dzcdn.net", ignoreCase = true) || clean.contains("deezer.com/images/", ignoreCase = true)) {
            return clean.replace(Regex("""/\d+x\d+-\d+-\d+-\d+-\d+\.jpg"""), "/1000x1000-000000-80-0-0.jpg")
                .replace(Regex("""/\d+x\d+\.jpg"""), "/1000x1000-000000-80-0-0.jpg")
        }

        // 7. Cover Art Archive (upgrade -250.jpg / -500.jpg -> -1200.jpg)
        if (clean.contains("coverartarchive.org", ignoreCase = true)) {
            return clean.replace(Regex("""-(250|500)\.jpg$""", RegexOption.IGNORE_CASE), "-1200.jpg")
        }

        // 8. Fandom / Wikia thumbnails (strip /scale-to-width-down/NNN so full HD image loads)
        if (clean.contains("wikia.nocookie.net", ignoreCase = true) || clean.contains("fandom.com", ignoreCase = true)) {
            return clean.replace(Regex("""/scale-to-width-down/\d+"""), "")
                .replace(Regex("""/window-crop/width/\d+/x-offset/\d+/y-offset/\d+/window-width/\d+/window-height/\d+"""), "")
        }

        // 9. Wikimedia Commons thumbnails (upgrade tiny 220px/300px -> 1000px)
        if (clean.contains("upload.wikimedia.org", ignoreCase = true) && clean.contains("/thumb/")) {
            return clean.replace(Regex("""/\d+px-"""), "/1000px-")
        }

        return clean.replace(Regex("""/\d+x\d+[^/]*$"""), "/${effectivePx}x${effectivePx}bb.$ext")
        }

        // 3. NetEase Cloud Music covers (strip tiny ?param=130y130)
        if (clean.contains("music.126.net", ignoreCase = true)) {
            val base = clean.substringBefore("?")
            return "$base?param=${effectivePx}y${effectivePx}"
        }

        // 4. QQ Music covers (upgrade T002R150x150 / T002R300x300 -> T002R800x800)
        if (clean.contains("y.gtimg.cn", ignoreCase = true) || clean.contains("y.qq.com", ignoreCase = true)) {
            return clean.replace(Regex("""T002R\d+x\d+M000"""), "T002R800x800M000")
        }

        // 5. YouTube Video Thumbnails (upgrade blurry default/mqdefault/hqdefault -> sddefault)
        if (clean.contains("i.ytimg.com/vi/", ignoreCase = true)) {
            return when {
                clean.contains("/default.jpg") -> clean.replace("/default.jpg", "/sddefault.jpg")
                clean.contains("/mqdefault.jpg") -> clean.replace("/mqdefault.jpg", "/sddefault.jpg")
                clean.contains("/hqdefault.jpg") -> clean.replace("/hqdefault.jpg", "/sddefault.jpg")
                else -> clean
            }
        }

        return clean
    }

    private fun normalizeText(raw: String): String {
        val nfd = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
        return nfd
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9\\s\\u3040-\\u30ff\\u4e00-\\u9fff\\uac00-\\ud7af]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun isNoiseVideo(title: String, artist: String, durationSec: Long, queryContext: String): Boolean {
        val low = "$title $artist".lowercase(Locale.US)
        val qLow = queryContext.lowercase(Locale.US)
        if (durationSec in 1L..25L || durationSec > 1_100L) return true
        return nonSongNoiseTerms.any { term -> low.contains(term) && !qLow.contains(term) }
    }

    /**
     * Unified parallel catalog search returning Official Songs, Albums, Artists, and Music Videos.
     */
    suspend fun searchCatalog(
        query: String,
        filter: StreamSearchFilter = StreamSearchFilter.ALL
    ): StreamSearchBundle = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext StreamSearchBundle(query = "")

        coroutineScope {
            val tracksDeferred = if (filter == StreamSearchFilter.ALL || filter == StreamSearchFilter.TRACKS) {
                async { searchOfficialSongs(clean) }
            } else null

            val albumsDeferred = if (filter == StreamSearchFilter.ALL || filter == StreamSearchFilter.ALBUMS) {
                async { searchAlbums(clean) }
            } else null

            val artistsDeferred = if (filter == StreamSearchFilter.ALL || filter == StreamSearchFilter.ARTISTS) {
                async { searchArtists(clean) }
            } else null

            val videosDeferred = if (filter == StreamSearchFilter.ALL || filter == StreamSearchFilter.VIDEOS) {
                async { searchOfficialVideos(clean) }
            } else null

            val archivalDeferred = if (
                filter == StreamSearchFilter.ALL ||
                filter == StreamSearchFilter.ALBUMS ||
                filter == StreamSearchFilter.TRACKS
            ) {
                async {
                    runCatching { BounzeArchivalDiscographyEngine.searchArchivalAlbumsAndTracks(clean) }
                        .getOrDefault(BounzeArchivalDiscographyEngine.ArchivalSearchResult())
                }
            } else null

            val ytTracks = tracksDeferred?.await().orEmpty()
            val ytAlbums = albumsDeferred?.await().orEmpty()
            val archival = archivalDeferred?.await() ?: BounzeArchivalDiscographyEngine.ArchivalSearchResult()

            val seenAlbumKeys = ytAlbums.mapTo(mutableSetOf()) { "${normalizeText(it.title)}|${normalizeText(it.artist).take(14)}" }
            val mergedAlbums = ytAlbums + archival.albums.filter { alb ->
                val k = "${normalizeText(alb.title)}|${normalizeText(alb.artist).take(14)}"
                alb.title.isNotBlank() && seenAlbumKeys.add(k)
            }

            val seenTrackKeys = ytTracks.mapTo(mutableSetOf()) { "${normalizeText(it.title)}|${normalizeText(it.artist).take(14)}" }
            val mergedTracks = ytTracks + archival.tracks.filter { tr ->
                val k = "${normalizeText(tr.title)}|${normalizeText(tr.artist).take(14)}"
                tr.title.isNotBlank() && seenTrackKeys.add(k)
            }

            StreamSearchBundle(
                query = clean,
                tracks = mergedTracks,
                albums = mergedAlbums,
                artists = artistsDeferred?.await().orEmpty(),
                videos = videosDeferred?.await().orEmpty()
            )
        }
    }

    suspend fun searchOfficialSongs(query: String, maxItems: Int = 30): List<YtMusicItem> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext emptyList()
        val key = "${clean.lowercase(Locale.US)}|$maxItems"
        songSearchCache[key]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS && cached.isNotEmpty()) {
                return@withContext cached
            }
        }

        val remixBody = postWebRemix(
            endpoint = "search",
            payload = JSONObject().apply {
                put("query", clean)
                put("params", PARAM_SONGS)
            }
        )

        val remixSongs = if (remixBody != null) {
            parseRemixSongs(remixBody, defaultArtist = "", defaultAlbum = "Official Audio", maxItems = maxItems)
        } else {
            emptyList()
        }

        val finalSongs = if (remixSongs.isNotEmpty()) {
            val atvOnly = remixSongs.filter { !it.isVideo && !YouTubeStreamVersionRouter.AudioTrackTypeRegistry.isOmv(it.videoId) }
            val prioritized = atvOnly.sortedByDescending { YouTubeStreamVersionRouter.AudioTrackTypeRegistry.isAtv(it.videoId) }
            prioritized.ifEmpty { remixSongs }
        } else {
            YouTubeMusicService.searchMusic(clean, videosOnly = false)
                .filter { !it.isVideo && !isNoiseVideo(it.title, it.artist, it.durationSec, clean) }
                .take(maxItems)
        }

        if (finalSongs.isNotEmpty()) {
            songSearchCache[key] = System.currentTimeMillis() to finalSongs
        }
        finalSongs
    }

    suspend fun searchOfficialVideos(query: String, maxItems: Int = 20): List<YtMusicItem> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext emptyList()

        val remixBody = postWebRemix(
            endpoint = "search",
            payload = JSONObject().apply {
                put("query", clean)
                put("params", PARAM_VIDEOS)
            }
        )

        val remixVids = if (remixBody != null) {
            parseRemixSongs(remixBody, defaultArtist = "", defaultAlbum = "Music Video", maxItems = maxItems)
                .map { it.copy(isVideo = true) }
        } else {
            emptyList()
        }

        if (remixVids.isNotEmpty()) {
            remixVids.take(maxItems)
        } else {
            YouTubeMusicService.searchMusic(clean, videosOnly = true)
                .filter { it.videoId.length == 11 && !isNoiseVideo(it.title, it.artist, it.durationSec, clean) }
                .distinctBy { it.videoId }
                .take(maxItems)
        }
    }

    suspend fun searchAlbums(query: String, maxItems: Int = 24): List<YtAlbumItem> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext emptyList()
        val key = "${clean.lowercase(Locale.US)}|$maxItems"
        albumSearchCache[key]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS && cached.isNotEmpty()) {
                return@withContext cached
            }
        }

        val remixBody = postWebRemix(
            endpoint = "search",
            payload = JSONObject().apply {
                put("query", clean)
                put("params", PARAM_ALBUMS)
            }
        )

        val parsed = if (remixBody != null) {
            parseRemixAlbums(remixBody, maxItems = maxItems)
        } else {
            emptyList()
        }

        val finalAlbums = if (parsed.isNotEmpty()) {
            parsed
        } else {
            val hits = searchOfficialSongs(clean)
            hits.groupBy { it.album.lowercase(Locale.US) }
                .values
                .mapNotNull { group ->
                    val lead = group.firstOrNull() ?: return@mapNotNull null
                    val albumName = lead.album.takeIf {
                        it.isNotBlank() &&
                            !it.equals("Official Audio", ignoreCase = true) &&
                            !it.equals("YouTube Music", ignoreCase = true)
                    } ?: lead.title
                    YtAlbumItem(
                        browseId = "search_album_${lead.artist.hashCode()}_${albumName.hashCode()}",
                        playlistId = "",
                        title = albumName,
                        artist = lead.artist,
                        year = "",
                        thumbnailUrl = upgradeArtworkUrl(lead.thumbnailUrl, 600),
                        trackCountHint = group.size
                    )
                }
                .take(maxItems)
        }

        if (finalAlbums.isNotEmpty()) {
            albumSearchCache[key] = System.currentTimeMillis() to finalAlbums
        }
        finalAlbums
    }

    suspend fun searchArtists(query: String): List<YtArtistItem> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext emptyList()
        val key = clean.lowercase(Locale.US)
        artistSearchCache[key]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS && cached.isNotEmpty()) {
                return@withContext cached
            }
        }

        val remixBody = postWebRemix(
            endpoint = "search",
            payload = JSONObject().apply {
                put("query", clean)
                put("params", PARAM_ARTISTS)
            }
        )

        val parsed = if (remixBody != null) {
            parseRemixArtists(remixBody)
        } else {
            emptyList()
        }

        val baseArtists = if (parsed.isNotEmpty()) {
            parsed
        } else {
            val hits = searchOfficialSongs(clean)
            hits.map { it.artist.trim() }
                .filter { it.isNotBlank() && !it.equals("YouTube Music", ignoreCase = true) }
                .distinctBy { it.lowercase(Locale.US) }
                .take(10)
                .map { artistName ->
                    val thumb = hits.firstOrNull { it.artist.equals(artistName, ignoreCase = true) }?.thumbnailUrl.orEmpty()
                    YtArtistItem(
                        browseId = "search_artist_${artistName.lowercase(Locale.US).hashCode()}",
                        name = artistName,
                        subscribersText = "Artist",
                        thumbnailUrl = upgradeArtworkUrl(thumb, 720, portraitFocus = true)
                    )
                }
        }

        val hasExactArtist = baseArtists.any { normalizeText(it.name) == normalizeText(clean) }
        val archivalArtists = if (!hasExactArtist || baseArtists.size < 3) {
            runCatching { BounzeArchivalDiscographyEngine.searchArchivalArtists(clean) }.getOrDefault(emptyList())
        } else emptyList()

        val seenArt = baseArtists.mapTo(mutableSetOf()) { normalizeText(it.name) }
        val finalArtists = baseArtists + archivalArtists.filter { art ->
            art.name.isNotBlank() && seenArt.add(normalizeText(art.name))
        }

        if (finalArtists.isNotEmpty()) {
            artistSearchCache[key] = System.currentTimeMillis() to finalArtists
        }
        finalArtists
    }

    suspend fun resolveAlbumForTrack(track: YtMusicItem): YtAlbumItem = withContext(Dispatchers.IO) {
        val albumHint = track.album.takeIf {
            it.isNotBlank() &&
                !it.equals("Official Audio", ignoreCase = true) &&
                !it.equals("Music Video", ignoreCase = true) &&
                !it.equals("YouTube Music", ignoreCase = true) &&
                !it.equals("Up Next", ignoreCase = true)
        }
        val query = if (albumHint != null) "${track.artist} $albumHint" else "${track.artist} ${track.title}"
        val hits = searchAlbums(query)
        hits.firstOrNull { it.artist.contains(track.artist, ignoreCase = true) }
            ?: hits.firstOrNull()
            ?: YtAlbumItem(
                browseId = "search_album_${track.artist.hashCode()}_${track.title.hashCode()}",
                title = albumHint ?: track.title,
                artist = track.artist,
                thumbnailUrl = upgradeArtworkUrl(track.thumbnailUrl, 600)
            )
    }

    suspend fun resolveArtistForTrack(track: YtMusicItem): YtArtistItem = withContext(Dispatchers.IO) {
        val cleanArtist = track.artist.split("\u00B7", "\u2022", ",", "feat.", "ft.").firstOrNull()?.trim()
            .orEmpty().ifBlank { track.artist }
        val hits = searchArtists(cleanArtist)
        BounzeArtistClickLock.pickStrictArtistCandidate(
            requestedName = cleanArtist,
            preferredBrowseId = null,
            candidates = hits,
            idSelector = { it.browseId },
            nameSelector = { it.name }
        )
            ?: YtArtistItem(
                browseId = "search_artist_${cleanArtist.lowercase(Locale.US).hashCode()}",
                name = cleanArtist,
                subscribersText = "Artist",
                thumbnailUrl = upgradeArtworkUrl(track.thumbnailUrl, 720, portraitFocus = true)
            )
    }

    private fun fetchDeezerAlbumTracks(dzAlbumId: String, album: YtAlbumItem): List<YtMusicItem> = runCatching {
        val cleanId = dzAlbumId.removePrefix("dz_alb_").trim()
        if (cleanId.isBlank() || !cleanId.all { it.isDigit() }) return@runCatching emptyList()
        val req = Request.Builder()
            .url("https://api.deezer.com/album/$cleanId/tracks?limit=100")
            .header("User-Agent", "BOUNZE/3.2 (Android)")
            .get()
            .build()
        val body = httpClient.newCall(req).execute().use { if (it.isSuccessful) it.body?.string() else null }
            ?: return@runCatching emptyList()
        val data = JSONObject(body).optJSONArray("data") ?: return@runCatching emptyList()
        val art = upgradeArtworkUrl(album.thumbnailUrl, 800)
        buildList {
            for (i in 0 until data.length()) {
                val t = data.optJSONObject(i) ?: continue
                val title = t.optString("title").trim()
                if (title.isBlank()) continue
                val artist = t.optJSONObject("artist")?.optString("name")?.trim().orEmpty()
                    .ifBlank { album.artist }
                val dur = t.optLong("duration", 0L).coerceAtLeast(0L)
                val dzTrackId = t.optLong("id", i.toLong())
                add(
                    YtMusicItem(
                        videoId = "search_dz_${cleanId}_$dzTrackId",
                        title = title,
                        artist = artist,
                        album = album.title,
                        durationSec = dur,
                        thumbnailUrl = art,
                        isVideo = false
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    /**
     * Loads ALL official tracks, release metadata, and matching Music Videos inside an Album.
     */
    suspend fun fetchAlbumDetails(album: YtAlbumItem): YtAlbumDetails = withContext(Dispatchers.IO) {
        val cacheKey = "v3_strict_complete|${album.browseId}|${album.playlistId}|${album.title}|${album.artist}"
        albumDetailCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS && cached.tracks.isNotEmpty()) {
                return@withContext cached
            }
        }

        val normTargetAlbum = normalizeText(album.title)
        val normTargetArtist = normalizeText(album.artist)

        // Direct handler for NetEase Chinese, Regional iTunes, MusicBrainz, Fandom/Wikipedia (JESC/Eurovision/Unreleased), and Wayback archival albums
        if (BounzeCompleteDiscographyEngine.isCompleteCatalogId(album.browseId)) {
            val completeTracks = runCatching {
                BounzeCompleteDiscographyEngine.fetchReleaseTracks(
                    releaseId = album.browseId,
                    albumTitle = album.title,
                    artistName = album.artist,
                    fallbackArtworkUrl = album.thumbnailUrl
                )
            }.getOrDefault(emptyList())
            if (completeTracks.isNotEmpty()) {
                val mappedTracks = completeTracks.map { tr ->
                    YtMusicItem(
                        videoId = tr.sourceId,
                        title = tr.title,
                        artist = tr.artist.ifBlank { album.artist },
                        album = tr.albumTitle.ifBlank { album.title },
                        durationSec = tr.durationSec,
                        thumbnailUrl = tr.artworkUrl.ifBlank { album.thumbnailUrl },
                        isVideo = false
                    )
                }
                val completeVideos = runCatching {
                    searchOfficialVideos("${album.artist} ${album.title}", maxItems = 10)
                }.getOrDefault(emptyList())
                val resolvedComplete = YtAlbumDetails(
                    album = album.copy(trackCountHint = mappedTracks.size),
                    tracks = mappedTracks,
                    musicVideos = completeVideos
                )
                albumDetailCache[cacheKey] = System.currentTimeMillis() to resolvedComplete
                return@withContext resolvedComplete
            }
        }

        if (BounzeArchivalDiscographyEngine.isArchivalBrowseId(album.browseId)) {
            val archivalDetails = runCatching {
                BounzeArchivalDiscographyEngine.fetchArchivalAlbumDetails(album)
            }.getOrNull()
            if (archivalDetails != null && archivalDetails.tracks.isNotEmpty()) {
                val archVideos = runCatching {
                    searchOfficialVideos("${archivalDetails.album.artist} ${archivalDetails.album.title}", maxItems = 10)
                }.getOrDefault(emptyList())
                val resolvedArch = archivalDetails.copy(musicVideos = archVideos)
                albumDetailCache[cacheKey] = System.currentTimeMillis() to resolvedArch
                return@withContext resolvedArch
            }
        }

        coroutineScope {
            val browseDef = async {
                if (album.browseId.startsWith("MPREb_") || album.browseId.startsWith("VL")) {
                    val body = postWebRemix("browse", JSONObject().put("browseId", album.browseId))
                    if (body != null) parseRemixAlbumPage(body, album) else null
                } else if (album.browseId.startsWith("dz_alb_")) {
                    // strict artist + album matching so a Deezer album never resolves to a namesake album by another artist
                    val matched = searchAlbums("${album.artist} ${album.title}", maxItems = 10)
                        .firstOrNull { cand ->
                            cand.browseId.startsWith("MPREb_") &&
                                normalizeText(cand.title).let { ct ->
                                    ct == normTargetAlbum || (normTargetAlbum.length >= 4 && (ct.contains(normTargetAlbum) || normTargetAlbum.contains(ct)))
                                } &&
                                (normTargetArtist.isBlank() ||
                                    normalizeText(cand.artist).contains(normTargetArtist) ||
                                    normTargetArtist.contains(normalizeText(cand.artist)))
                        }
                    if (matched != null) {
                        val body = postWebRemix("browse", JSONObject().put("browseId", matched.browseId))
                        if (body != null) parseRemixAlbumPage(body, album.copy(browseId = matched.browseId)) else null
                    } else null
                } else null
            }

            val deezerTracksDef = async {
                if (album.browseId.startsWith("dz_alb_")) {
                    fetchDeezerAlbumTracks(album.browseId, album)
                } else emptyList()
            }

            val videosDef = async {
                val albumWide = searchOfficialVideos("${album.artist} ${album.title}", maxItems = 14)
                val albumVis = searchOfficialVideos("${album.artist} ${album.title} official visualizer", maxItems = 10)
                (albumWide + albumVis).distinctBy { it.videoId }
            }

            val browseParsed = browseDef.await()
            val dzTracks = deezerTracksDef.await()
            val rawTracks = when {
                browseParsed != null && browseParsed.tracks.isNotEmpty() -> browseParsed.tracks
                dzTracks.isNotEmpty() -> dzTracks
                album.playlistId.isNotBlank() -> YouTubeMusicService.fetchYouTubePlaylistItems(album.playlistId).second
                else -> {
                    val hits = searchOfficialSongs("${album.artist} ${album.title}", maxItems = 30)
                        .filter { !it.isVideo }
                    // Strictly keep tracks by THIS artist (and matching this album when present)
                    val sameArtist = if (normTargetArtist.length >= 2) {
                        hits.filter { h ->
                            val ha = normalizeText(h.artist.replace(" - Topic", "", ignoreCase = true))
                            ha.contains(normTargetArtist) || normTargetArtist.contains(ha)
                        }
                    } else hits
                    val sameAlbum = sameArtist.filter { h ->
                        val hal = normalizeText(h.album)
                        hal.isNotBlank() && (hal == normTargetAlbum || hal.contains(normTargetAlbum) || normTargetAlbum.contains(hal))
                    }
                    sameAlbum.ifEmpty { sameArtist }.ifEmpty { hits }
                }
            }

            val completedTracks = BounzeAlbumTracklistCompleter.completeTracklistWithCdOnly(
                album = browseParsed?.album ?: album,
                existingTracks = rawTracks,
                isVerifiedBrowseSource = (browseParsed != null && browseParsed.tracks.isNotEmpty()) || dzTracks.isNotEmpty()
            )
            val resolvedAlbum = (browseParsed?.album ?: album).copy(
                thumbnailUrl = upgradeArtworkUrl((browseParsed?.album?.thumbnailUrl ?: album.thumbnailUrl), 1400),
                trackCountHint = completedTracks.size
            )
            // Guarantee every album track carries exact album identity & audio-only flag
            val tracks = completedTracks.map { t ->
                t.copy(
                    album = resolvedAlbum.title.ifBlank { t.album },
                    artist = t.artist.ifBlank { resolvedAlbum.artist },
                    thumbnailUrl = resolvedAlbum.thumbnailUrl.ifBlank { t.thumbnailUrl },
                    isVideo = false
                )
            }

            // Concurrently discover Official Music Videos, Official Performance Videos (when no MV),
            // and Official Visualizers for every track in the album (official channels ONLY!)
            val perTrackVideos = tracks.take(28).map { trk ->
                async(Dispatchers.IO) {
                    val cleanTrk = trk.title.replace(Regex("""[\(\[].*?[\)\]]"""), "").trim()
                    if (cleanTrk.isBlank()) return@async emptyList()
                    val artistLead = resolvedAlbum.artist.ifBlank { trk.artist }
                    val mvHits = runCatching { searchOfficialVideos("$artistLead $cleanTrk official music video", maxItems = 3) }.getOrDefault(emptyList())
                    val visHits = runCatching { searchOfficialVideos("$artistLead $cleanTrk official visualizer", maxItems = 2) }.getOrDefault(emptyList())
                    val perfHits = if (mvHits.isEmpty()) {
                        runCatching { searchOfficialVideos("$artistLead $cleanTrk official performance video", maxItems = 2) }.getOrDefault(emptyList())
                    } else emptyList()
                    mvHits + visHits + perfHits
                }
            }.awaitAll().flatten()

            val allAlbumVideos = (videosDef.await() + perTrackVideos)
                .distinctBy { it.videoId }
                .filter { v ->
                    normTargetArtist.isBlank() ||
                        OfficialVideoFilter.isTrustedChannel(v.artist, resolvedAlbum.artist) ||
                        normalizeText(v.artist).contains(normTargetArtist) ||
                        normalizeText(v.title).contains(normTargetArtist)
                }

            val details = YtAlbumDetails(
                album = resolvedAlbum,
                tracks = tracks,
                musicVideos = allAlbumVideos,
                description = browseParsed?.description.orEmpty()
            )
            if (tracks.isNotEmpty()) {
                albumDetailCache[cacheKey] = System.currentTimeMillis() to details
            }
            details
        }
    }

    /**
     * Loads the COMPLETE YouTube Music Artist Page (`UC...` browseId):
     * Ultra-HD Artist Portrait & Banner (face-centered `-p-l95-rj` + Deezer `picture_xl` upgrade)
     * Short Artist Info / Bio (YouTube Music description + Wikipedia summary fallback)
     * ALL Official Songs (follows `allSongsEndpoint` + continuation tokens up to 150 songs)
     * WHOLE Discography: ALL Albums + ALL Singles & EPs (follows `moreContentButton` `MPAD...` endpoints)
     * ALL Official Music Videos + Related Artists
     */

    private fun belongsToExactArtist(
        targetArtist: String,
        candidateArtist: String,
        @Suppress("UNUSED_PARAMETER") candidateTitle: String = ""
    ): Boolean {
        val targetCanon = BounzeArtistChannelNormalizer.canonicalArtistKey(targetArtist)
        val normTarget = normalizeText(targetArtist.replace(" - Topic", "", ignoreCase = true))
        val targetKey = targetCanon.ifBlank { normTarget }
        if (targetKey.length < 2) return true
        val cleanCand = candidateArtist.replace(" - Topic", "", ignoreCase = true).trim()
        if (cleanCand.isBlank()) return false
        val candCanon = BounzeArtistChannelNormalizer.canonicalArtistKey(cleanCand)
        val normCand = normalizeText(cleanCand)
        if (normCand.isBlank() && candCanon.isBlank()) return false

        // Reject generic compilations / unrelated karaoke / tribute accounts
        if (normCand == "variousartists" || normCand == "various" || normCand.contains("karaoke") || normCand.contains("tribute")) {
            return false
        }

        // Exact canonical artist match (handles BANGTANTV == BTS, dlwlrma == IU, CRAVITY == 크래비티)
        if (candCanon == targetKey || normCand == targetKey || normCand == normTarget) return true

        // Split multi-artist credits ("Artist A, Artist B & Artist C", "Artist A feat. Artist B") and require EXACT token match
        val parts = cleanCand.split(Regex("""\s*(?:,|&|×|\bx\b|\bfeat\.?\b|\bft\.?\b|\bfeaturing\b|\bwith\b|/|·|•)\s*""", RegexOption.IGNORE_CASE))
            .filter { it.isNotBlank() }
        if (parts.any { part ->
                val pk = BounzeArtistChannelNormalizer.canonicalArtistKey(part)
                val pn = normalizeText(part)
                pk == targetKey || pn == targetKey || pn == normTarget
            }
        ) {
            return true
        }

        return false
    }

    private fun canonicalDiscogTitleKey(rawTitle: String): String {
        return rawTitle
            .replace(Regex("""(?i)\s*-\s*(?:Single|EP)\s*$"""), "")
            .replace(Regex("""(?i)\s*[\(\[]\s*(?:official\s*(?:audio|video|mv|m/v|lyric\s*video|visualizer)|audio|mv|hd|4k|explicit|clean|remaster(?:ed)?(?:\s*\d{4})?|japanese\s*ver\.?|korean\s*ver\.?|english\s*ver\.?|jpn\.?\s*ver\.?|kor\.?\s*ver\.?|eng\.?\s*ver\.?)\s*[\)\]]"""), "")
            .replace(Regex("""[^\p{L}\p{N}]"""), "")
            .lowercase(Locale.US)
            .trim()
    }

    private fun hasNonLatinScript(s: String): Boolean =
        s.any { ch -> ch.code > 0x024F && (Character.isLetter(ch) || ch in '\u3040'..'\u30FF' || ch in '\u4E00'..'\u9FFF' || ch in '\uAC00'..'\uD7AF') }

    private fun isDistinctVersionTag(title: String): Boolean =
        Regex("""(?i)\b(?:remix|acoustic|instrumental|live|sped\s*up|slowed|demo|orchestral|piano\s*ver|radio\s*edit|extended)\b""").containsMatchIn(title)

    private fun deduplicateArtistTracks(tracks: List<YtMusicItem>): List<YtMusicItem> {
        if (tracks.size <= 1) return tracks
        val result = ArrayList<YtMusicItem>(tracks.size)
        val seenVideoIds = HashSet<String>()
        val seenTitleKeys = HashSet<String>()

        for (item in tracks) {
            val vid = item.videoId.trim()
            if (vid.length == 11 && !seenVideoIds.add(vid)) continue

            val tKey = canonicalDiscogTitleKey(item.title)
            val versionTag = isDistinctVersionTag(item.title)
            val dedupeKey = if (versionTag) "${tKey}|${normalizeText(item.title)}" else tKey
            if (tKey.length >= 2 && !seenTitleKeys.add(dedupeKey)) continue

            // Cross-script duplicate suppression (e.g. "Koijanai" vs "恋じゃない" by CRAVITY):
            // same artist + opposite scripts (Latin vs CJK/Kana/Hangul) + identical duration (+/- 2s) + same non-remix studio tier
            val itemNonLatin = hasNonLatinScript(item.title)
            val crossScriptDupIdx = if (!versionTag && item.durationSec > 45L) {
                result.indexOfFirst { existing ->
                    !isDistinctVersionTag(existing.title) &&
                        existing.durationSec > 45L &&
                        kotlin.math.abs(existing.durationSec - item.durationSec) <= 2L &&
                        hasNonLatinScript(existing.title) != itemNonLatin &&
                        (
                            existing.album.isBlank() || item.album.isBlank() ||
                                canonicalDiscogTitleKey(existing.album) == canonicalDiscogTitleKey(item.album) ||
                                hasNonLatinScript(existing.album) != hasNonLatinScript(item.album)
                            )
                }
            } else -1

            if (crossScriptDupIdx >= 0) {
                val existing = result[crossScriptDupIdx]
                // Prefer the entry with an authentic 11-char YouTube Music ID and Latin/clean readable title
                val existingScore = (if (existing.videoId.length == 11) 4 else 0) + (if (!hasNonLatinScript(existing.title)) 2 else 0)
                val candScore = (if (item.videoId.length == 11) 4 else 0) + (if (!itemNonLatin) 2 else 0)
                if (candScore > existingScore) {
                    result[crossScriptDupIdx] = item
                }
                continue
            }
            result.add(item)
        }
        return result
    }

    private fun deduplicateArtistAlbums(albums: List<YtAlbumItem>): List<YtAlbumItem> {
        if (albums.size <= 1) return albums
        val result = ArrayList<YtAlbumItem>(albums.size)
        val seenIds = HashSet<String>()
        val seenKeys = HashSet<String>()

        for (alb in albums) {
            val bid = alb.browseId.trim()
            if (bid.isNotBlank() && !bid.startsWith("search_") && !seenIds.add(bid)) continue

            val tKey = canonicalDiscogTitleKey(alb.title)
            if (tKey.length >= 2 && !seenKeys.add(tKey)) continue

            // Cross-script album duplicate suppression (e.g. "Koijanai - Single" vs "恋じゃない - Single" released on the exact same date/year)
            val albNonLatin = hasNonLatinScript(alb.title)
            val albIso = alb.releaseDateIso.take(10)
            val crossDupIdx = result.indexOfFirst { existing ->
                hasNonLatinScript(existing.title) != albNonLatin &&
                    (
                        (albIso.length == 10 && existing.releaseDateIso.take(10) == albIso &&
                            (alb.trackCountHint == 0 || existing.trackCountHint == 0 || alb.trackCountHint == existing.trackCountHint))
                        )
            }
            if (crossDupIdx >= 0) {
                val existing = result[crossDupIdx]
                val existingScore = (if (existing.browseId.startsWith("MPREb")) 4 else 0) + (if (!hasNonLatinScript(existing.title)) 2 else 0)
                val candScore = (if (alb.browseId.startsWith("MPREb")) 4 else 0) + (if (!albNonLatin) 2 else 0)
                if (candScore > existingScore) {
                    result[crossDupIdx] = alb
                }
                continue
            }
            result.add(alb)
        }
        return result
    }

    private fun sanitizeArtistDiscographyDetails(raw: YtArtistDetails): YtArtistDetails {
        val target = raw.artist.name.trim()
        val cleanTop = deduplicateArtistTracks(
            raw.topTracks
                .filter { belongsToExactArtist(target, it.artist, it.title) }
                .map { it.copy(thumbnailUrl = upgradeArtworkUrl(it.thumbnailUrl, 1080)) }
        )

        val cleanAll = deduplicateArtistTracks(
            raw.allSongs
                .filter { belongsToExactArtist(target, it.artist, it.title) }
                .map { it.copy(thumbnailUrl = upgradeArtworkUrl(it.thumbnailUrl, 1080)) }
                .ifEmpty { cleanTop }
        )

        val cleanAlbums = deduplicateArtistAlbums(
            raw.albums
                .filter { belongsToExactArtist(target, it.artist, it.title) }
                .map { it.copy(thumbnailUrl = upgradeArtworkUrl(it.thumbnailUrl, 1200)) }
        )

        val cleanSingles = deduplicateArtistAlbums(
            raw.singles
                .filter { belongsToExactArtist(target, it.artist, it.title) }
                .map { it.copy(thumbnailUrl = upgradeArtworkUrl(it.thumbnailUrl, 1200)) }
        )

        return raw.copy(
            artist = raw.artist.copy(thumbnailUrl = upgradeArtworkUrl(raw.artist.thumbnailUrl, 1200, portraitFocus = true)),
            topTracks = cleanTop,
            allSongs = cleanAll,
            albums = cleanAlbums,
            singles = cleanSingles,
            description = BounzeAlbumTracklistCompleter.stripWikipediaAndWikiCrud(raw.description)
        )
    }

    suspend fun fetchArtistDetails(artist: YtArtistItem): YtArtistDetails = withContext(Dispatchers.IO) {
        val cacheKey = "${artist.browseId}|${artist.name.lowercase(Locale.US)}"
        artistDetailCache[cacheKey]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS &&
                (cached.allSongs.isNotEmpty() || cached.albums.isNotEmpty())
            ) {
                return@withContext cached
            }
        }

        val lockedBrowseId = BounzeArtistClickLock.resolveLockedBrowseId(artist.name, artist.browseId)
        val resolvedBrowseId = if (!lockedBrowseId.isNullOrBlank() && lockedBrowseId.startsWith("UC")) {
            lockedBrowseId
        } else {
            val hits = searchArtists(artist.name)
            BounzeArtistClickLock.pickStrictArtistCandidate(
                requestedName = artist.name,
                preferredBrowseId = artist.browseId.takeIf { it.startsWith("UC") },
                candidates = hits.filter { it.browseId.startsWith("UC") },
                idSelector = { it.browseId },
                nameSelector = { it.name }
            )?.browseId ?: artist.browseId
        }

        val rawShell = if (resolvedBrowseId.startsWith("UC")) {
            val body = postWebRemix("browse", JSONObject().put("browseId", resolvedBrowseId))
            if (body != null) parseRemixArtistPage(body, artist.copy(browseId = resolvedBrowseId)) else null
        } else null

        val shellName = rawShell?.details?.artist?.name.orEmpty()
        val shellMatchesRequested = shellName.isBlank() ||
            BounzeArtistClickLock.isExactArtistNameMatch(artist.name, shellName)
        val shell = if (shellMatchesRequested) rawShell else null

        val baseDetails = shell?.details
        val officialName = if (shellMatchesRequested && !baseDetails?.artist?.name.isNullOrBlank()) {
            baseDetails!!.artist.name
        } else {
            artist.name
        }
        val normArtist = normalizeText(officialName)

        fun isExactArtistNameMatch(candidateArtist: String): Boolean {
            if (normArtist.isBlank()) return true
            val cleaned = candidateArtist
                .replace(" - Topic", "", ignoreCase = true)
                .replace("VEVO", "", ignoreCase = true)
            val normFull = normalizeText(cleaned)
            if (normFull == normArtist) return true
            // Split multi-artist credits cleanly ("Artist A, Artist B", "Artist A & Artist B", "Artist A feat. Artist B")
            val parts = cleaned
                .split(Regex("""\s*(?:,|&|\u2022|\u00B7|/|\bx\b|\bfeat\.?\b|\bft\.?\b|\bwith\b)\s*""", RegexOption.IGNORE_CASE))
                .map { normalizeText(it) }
                .filter { it.isNotBlank() }
            return parts.any { it == normArtist }
        }

        fun matchesArtistStrictly(item: YtMusicItem): Boolean {
            if (isNoiseVideo(item.title, item.artist, item.durationSec, officialName)) return false
            return isExactArtistNameMatch(item.artist)
        }

        val finalDetails = coroutineScope {
            // 1. Expand ALL SONGS via official YouTube Music "See All Songs" browseId + unlimited continuations
            val fullSongsDef = async {
                val ep = shell?.allSongsEndpoint
                val fromBrowse = if (ep != null) {
                    fetchAllSongsFromBrowseEndpoint(ep, defaultArtist = officialName, maxSongs = 5000)
                } else emptyList()

                // Strictly stay locked to this artist's verified YouTube Music UC channel songs!
                // Never run a global artist-name search when the channel already returned tracks,
                // because global search combines unrelated namesake artists sharing the same name!
                if (fromBrowse.isNotEmpty() || baseDetails?.topTracks.orEmpty().isNotEmpty()) {
                    fromBrowse
                } else {
                    searchOfficialSongs(officialName, maxItems = 40)
                        .filter { matchesArtistStrictly(it) }
                        .distinctBy { it.videoId }
                }
            }

            // 2. Fetch Entity-Locked Deezer + iTunes complete artist discography (zero namesake wrong-artist mixing!)
            val seedReleaseTitles = buildSet {
                baseDetails?.albums.orEmpty().forEach { add(normalizeText(it.title)) }
                baseDetails?.singles.orEmpty().forEach { add(normalizeText(it.title)) }
                baseDetails?.topTracks.orEmpty().forEach { add(normalizeText(it.title)) }
            }.filter { it.length >= 2 }.toSet()
            val deezerDiscogDef = async {
                fetchDeezerArtistCompleteDiscography(officialName, seedReleaseTitles)
            }
            val archivalDiscogDef = async {
                runCatching {
                    BounzeArchivalDiscographyEngine.fetchArtistCompleteArchivalDiscography(
                        artistName = officialName,
                        seedReleaseTitles = seedReleaseTitles
                    )
                }.getOrDefault(BounzeArchivalDiscographyEngine.ArchivalDiscographyBundle())
            }

            // 3. Expand ALL ALBUMS via official "See All Albums" MPAD browse endpoint + unlimited continuations
            val fullAlbumsDef = async {
                val ep = shell?.allAlbumsEndpoint
                val fromBrowse = if (ep != null) {
                    fetchAllReleasesFromBrowseEndpoint(ep, defaultArtist = officialName, defaultType = "Album", maxReleases = 1000)
                } else emptyList()

                val extraSearch = if (fromBrowse.isEmpty() && baseDetails?.albums.orEmpty().isEmpty()) {
                    searchAlbums(officialName, maxItems = 30).filter { alb ->
                        isExactArtistNameMatch(alb.artist)
                    }
                } else emptyList()

                (fromBrowse + baseDetails?.albums.orEmpty() + extraSearch)
                    .distinctBy { alb ->
                        if (alb.browseId.isNotBlank() && !alb.browseId.startsWith("dz_")) alb.browseId
                        else "${normalizeText(alb.title)}|${alb.year}"
                    }
                    .sortedByDescending { it.year.toIntOrNull() ?: 0 }
            }

            // 4. Expand ALL SINGLES & EPS via official "See All Singles" MPAD browse endpoint + unlimited continuations
            val fullSinglesDef = async {
                val ep = shell?.allSinglesEndpoint
                val fromBrowse = if (ep != null) {
                    fetchAllReleasesFromBrowseEndpoint(ep, defaultArtist = officialName, defaultType = "Single", maxReleases = 1000)
                } else emptyList()

                (fromBrowse + baseDetails?.singles.orEmpty())
                    .distinctBy { sng ->
                        if (sng.browseId.isNotBlank() && !sng.browseId.startsWith("dz_")) sng.browseId
                        else "${normalizeText(sng.title)}|${sng.year}"
                    }
                    .sortedByDescending { it.year.toIntOrNull() ?: 0 }
            }

            // 5. Expand ALL OFFICIAL MUSIC VIDEOS (unlimited continuations up to 120)
            val fullVideosDef = async {
                val ep = shell?.allVideosEndpoint
                val fromBrowse = if (ep != null) {
                    fetchAllSongsFromBrowseEndpoint(ep, defaultArtist = officialName, maxSongs = 120)
                        .map { it.copy(isVideo = true, album = "Music Video") }
                } else emptyList()

                val extraVids = if (fromBrowse.size < 8 && baseDetails?.musicVideos.orEmpty().size < 8) {
                    searchOfficialVideos(officialName, maxItems = 35)
                        .filter { matchesArtistStrictly(it) }
                } else emptyList()

                (baseDetails?.musicVideos.orEmpty() + fromBrowse + extraVids)
                    .distinctBy { it.videoId }
                    .take(120)
            }

            // 6. Enrich Artist Bio & Ultra-HD Portrait (Deezer XL portrait + Wikipedia summary fallback)
            val bioAndPortraitDef = async {
                fetchArtistBioAndHdPortrait(
                    artistName = officialName,
                    existingDescription = baseDetails?.description.orEmpty()
                )
            }

            val completeDiscogDef = async {
                runCatching {
                    BounzeCompleteDiscographyEngine.fetchCompleteDiscography(officialName)
                }.getOrDefault(emptyList())
            }
            val expandedSongs = fullSongsDef.await()
            val (rawDzAlbums, rawDzSingles) = deezerDiscogDef.await()
            val dzAlbums = rawDzAlbums.filter { it.artist.isBlank() || isExactArtistNameMatch(it.artist) }
            val dzSingles = rawDzSingles.filter { it.artist.isBlank() || isExactArtistNameMatch(it.artist) }
            val archivalBundle = archivalDiscogDef.await()
            val completeDiscog = completeDiscogDef.await()
            val completeAlbums = completeDiscog
                .filterNot { it.releaseType.equals("Single", ignoreCase = true) }
                .map { rel ->
                    YtAlbumItem(
                        browseId = rel.releaseId,
                        playlistId = "",
                        title = rel.title,
                        artist = rel.artist.ifBlank { officialName },
                        year = rel.releaseYear,
                        thumbnailUrl = rel.artworkUrl,
                        releaseType = rel.releaseType,
                        trackCountHint = rel.trackCount
                    )
                }
            val completeSingles = completeDiscog
                .filter { it.releaseType.equals("Single", ignoreCase = true) }
                .map { rel ->
                    YtAlbumItem(
                        browseId = rel.releaseId,
                        playlistId = "",
                        title = rel.title,
                        artist = rel.artist.ifBlank { officialName },
                        year = rel.releaseYear,
                        thumbnailUrl = rel.artworkUrl,
                        releaseType = rel.releaseType,
                        trackCountHint = rel.trackCount
                    )
                }
            fun preferValidCover(list: List<YtAlbumItem>): List<YtAlbumItem> {
                val map = linkedMapOf<String, YtAlbumItem>()
                for (it in list) {
                    val k = BounzeCjkScriptNormalizer.normalizeKey(
                        it.title.replace(Regex("\\s*-\\s*(EP|Single)$", RegexOption.IGNORE_CASE), "")
                    )
                    if (k.isBlank()) continue
                    val prev = map[k]
                    if (prev == null) {
                        map[k] = it
                    } else {
                        fun artTrust(u: String): Int = when {
                            u.contains("mzstatic.com", ignoreCase = true) -> 100
                            u.contains("music.126.net", ignoreCase = true) -> 85
                            u.contains("lh3.googleusercontent.com", ignoreCase = true) -> 80
                            u.startsWith("http") && !u.contains("coverartarchive.org", ignoreCase = true) -> 60
                            else -> 0
                        }
                        val bestArt = if (artTrust(it.thumbnailUrl) > artTrust(prev.thumbnailUrl)) it.thumbnailUrl else prev.thumbnailUrl
                        map[k] = prev.copy(
                            thumbnailUrl = bestArt,
                            year = prev.year.ifBlank { it.year },
                            trackCountHint = maxOf(prev.trackCountHint, it.trackCountHint)
                        )
                    }
                }
                return map.values.toList()
            }
            val ytAlbums = preferValidCover(
                completeAlbums + fullAlbumsDef.await().filter { it.artist.isBlank() || isExactArtistNameMatch(it.artist) }
            ).sortedByDescending { it.year.take(4).toIntOrNull() ?: 0 }
            val ytSingles = preferValidCover(
                completeSingles + fullSinglesDef.await().filter { it.artist.isBlank() || isExactArtistNameMatch(it.artist) }
            ).sortedByDescending { it.year.take(4).toIntOrNull() ?: 0 }
            fun baseReleaseKey(title: String): String = normalizeText(
                title.replace(Regex("""\s*[\(\[](?:deluxe|remaster(?:ed)?|expanded|special|edition|explicit|clean|bonus|anniversary)[^\)\]]*[\)\]]""", RegexOption.IGNORE_CASE), "")
                    .replace(Regex("""\s*-\s*(Single|EP)$""", RegexOption.IGNORE_CASE), "")
            )

            // Harvest album tracklists FIRST so we know the real exact track count of every release
            // before deciding Album (7+ tracks) vs EP (4-6 tracks) vs Single (1-3 tracks)
            val harvestedByBrowseId = mutableMapOf<String, List<YtMusicItem>>()
            if (ytAlbums.isNotEmpty() || ytSingles.isNotEmpty()) {
                val harvestReleases = (ytAlbums.filter { it.browseId.startsWith("MPREb_") }.take(40) +
                    ytSingles.filter { it.browseId.startsWith("MPREb_") }.take(35))
                    .distinctBy { it.browseId }
                harvestReleases.chunked(8).forEach { batch ->
                    batch.map { rel ->
                        async {
                            rel.browseId to runCatching { fetchAlbumTracksOnly(rel) }.getOrDefault(emptyList())
                        }
                    }.forEach { def ->
                        val (bid, trks) = def.await()
                        if (trks.isNotEmpty()) harvestedByBrowseId[bid] = trks
                    }
                }
            }
            val albumHarvestedSongs = harvestedByBrowseId.values.flatten()

            // Build exact full-date (YYYY-MM-DD) & trackCount lookup from Deezer/iTunes only to enrich
            // metadata of releases ALREADY confirmed on this artist's verified YouTube channel
            val dateAndCountMeta = (dzAlbums + dzSingles)
                .associateBy { baseReleaseKey(it.title) }

            fun enrichWithExactDateAndCount(item: YtAlbumItem): YtAlbumItem {
                val meta = dateAndCountMeta[baseReleaseKey(item.title)]
                val iso = item.releaseDateIso.ifBlank { meta?.releaseDateIso.orEmpty() }
                    .ifBlank { item.year.take(4).takeIf { it.length == 4 }?.let { "$it-00-00" }.orEmpty() }
                val yr = item.year.ifBlank { iso.take(4) }
                val harvestedCount = harvestedByBrowseId[item.browseId]?.size ?: 0
                val tc = maxOf(item.trackCountHint, harvestedCount, meta?.trackCountHint ?: 0)
                return item.copy(year = yr, trackCountHint = tc, releaseDateIso = iso)
            }

            // Strict Entity-Locked Discography Verification:
            // Require verified catalog overlap before merging Deezer/iTunes releases so namesake artists
            // with the same display name NEVER get mixed into this artist's discography!
            val ytHasVerifiedDiscog = ytAlbums.isNotEmpty() || ytSingles.isNotEmpty()
            val verifiedLocalKeys = buildSet {
                ytAlbums.forEach { add(baseReleaseKey(it.title)) }
                ytSingles.forEach { add(baseReleaseKey(it.title)) }
                baseDetails?.topTracks.orEmpty().forEach { add(baseReleaseKey(it.title)) }
                expandedSongs.forEach { add(baseReleaseKey(it.title)) }
                seedReleaseTitles.forEach { add(it) }
            }.filter { it.length >= 2 }.toSet()
            val dzOverlapsVerifiedArtist = (dzAlbums + dzSingles).any { rel ->
                val k = baseReleaseKey(rel.title)
                k.length >= 2 && verifiedLocalKeys.any { vk ->
                    vk == k || (vk.length >= 4 && k.contains(vk)) || (k.length >= 4 && vk.contains(k))
                }
            }
            val dzCrossVerified = if (verifiedLocalKeys.isNotEmpty()) dzOverlapsVerifiedArtist else !ytHasVerifiedDiscog

            val combinedAlbumsAndEps = mutableListOf<YtAlbumItem>()
            val combinedSinglesList = mutableListOf<YtAlbumItem>()
            val seenAlbumKeys = mutableSetOf<String>()
            val seenSingleKeys = mutableSetOf<String>()

            fun addIfNew(rawItem: YtAlbumItem, fromYtAlbumsShelf: Boolean) {
                val item = enrichWithExactDateAndCount(rawItem)
                val key = baseReleaseKey(item.title)
                if (key.isBlank()) return

                // Strict music-industry Album vs EP vs Single classification by real track count:
                // Single: 1-3 tracks (or explicit Single / OST)
                // EP: 4-6 tracks (or explicit EP / Mini-Album)
                // Album: 7+ tracks (or from YT Albums shelf when track count unavailable and not labeled EP/Single)
                val tLow = item.title.lowercase(Locale.US)
                val rtLow = item.releaseType.lowercase(Locale.US)
                val explicitEp = rtLow == "ep" ||
                    tLow.contains(" - ep") ||
                    Regex("""\b(mini[- ]?album|ep)\b""").containsMatchIn(tLow)
                val explicitSingle = rtLow == "single" ||
                    tLow.contains(" - single") ||
                    Regex("""\b(digital single|maxi[- ]?single|1st single|2nd single|3rd single|single album|ost)\b""").containsMatchIn(tLow)

                val classifiedType = when {
                    explicitSingle && item.trackCountHint <= 3 -> "Single"
                    item.trackCountHint >= 7 -> "Album"
                    item.trackCountHint in 4..6 -> "EP"
                    item.trackCountHint in 1..3 -> "Single"
                    explicitEp -> "EP"
                    explicitSingle -> "Single"
                    fromYtAlbumsShelf -> "Album"
                    else -> "Single"
                }

                // Keep SEPARATE dedup sets for Albums/EPs vs Singles so an official Single
                // is NEVER suppressed just because it shares a title with an Album or EP!
                if (classifiedType == "Album") {
                    if (seenAlbumKeys.add(key)) {
                        combinedAlbumsAndEps.add(item.copy(releaseType = "Album"))
                    }
                } else {
                    if (seenSingleKeys.add(key)) {
                        combinedSinglesList.add(item.copy(releaseType = classifiedType))
                    }
                }
            }
            ytAlbums.forEach { addIfNew(it, fromYtAlbumsShelf = true) }
            ytSingles.forEach { addIfNew(it, fromYtAlbumsShelf = false) }
            // Merge entity-locked Chinese/NetEase, Regional iTunes, MusicBrainz, and Wiki Promotional Singles/OSTs
            archivalBundle.albums.forEach { addIfNew(it, fromYtAlbumsShelf = true) }
            archivalBundle.singlesAndEps.forEach { addIfNew(it, fromYtAlbumsShelf = false) }
            // Only merge Deezer singles & albums when Deezer's artist entity is verified to overlap THIS artist!
            if (dzCrossVerified) {
                dzSingles.forEach { addIfNew(it, fromYtAlbumsShelf = false) }
                if (!ytHasVerifiedDiscog) {
                    dzAlbums.forEach { addIfNew(it, fromYtAlbumsShelf = true) }
                }
            }
            val combinedReleases = combinedAlbumsAndEps + combinedSinglesList
            val combinedKeys = (seenAlbumKeys + seenSingleKeys).toMutableSet()
            val archivalAndUnreleasedReleases = archivalBundle.archivalAndCompilations
                .filter { rel ->
                    val k = baseReleaseKey(rel.title)
                    k.isNotBlank() && combinedKeys.add(k)
                }
                .sortedByDescending { it.releaseDateIso.ifBlank { "${it.year.padStart(4, '0')}-00-00" } }
            val newestFirstComparator = compareByDescending<YtAlbumItem> { it.releaseDateIso.ifBlank { "${it.year.padStart(4, '0')}-00-00" } }
                .thenByDescending { it.year.toIntOrNull() ?: 0 }
                .thenByDescending { it.trackCountHint }

            val allAlbums = combinedAlbumsAndEps
                .sortedWith(newestFirstComparator)
            val allSingles = combinedSinglesList
                .filter { it.releaseType.equals("EP", ignoreCase = true) || it.releaseType.equals("Single", ignoreCase = true) }
                .sortedWith(newestFirstComparator)
            val allVideos = fullVideosDef.await()
            val (enrichedBio, deezerPortraitXl) = bioAndPortraitDef.await()

            fun sanitizeArtistSong(tr: YtMusicItem): YtMusicItem {
                val cleanArt = tr.artist.trim { it in ", ·•-|" }.replace(Regex("\\s*,\\s*,+"), ", ").trim()
                val lowArt = cleanArt.lowercase(Locale.US)
                val fixedArt = if (cleanArt.isBlank() || lowArt in setOf("top song", "song", "video", "youtube music") || cleanArt.all { !it.isLetterOrDigit() }) {
                    officialName
                } else cleanArt
                val cleanAlb = tr.album.trim { it in ", ·•-|" }.trim()
                val lowAlb = cleanAlb.lowercase(Locale.US)
                val fixedAlb = if (lowAlb in setOf("top song", "top songs", "song", "video", "youtube music") || cleanAlb.all { !it.isLetterOrDigit() } || Regex("^\\d[\\d.,]*\\s*[kmb]?\\s*(plays?|views?)$").matches(lowAlb)) {
                    ""
                } else cleanAlb
                return tr.copy(artist = fixedArt, album = fixedAlb)
            }
            val mergedTopTracks = (baseDetails?.topTracks.orEmpty() + expandedSongs)
                .filter { track ->
                    track.videoId.isNotBlank() &&
                        (track.artist.isBlank() || matchesArtistStrictly(track))
                }
                .distinctBy { it.videoId }
                .map { sanitizeArtistSong(it) }
                .take(50)
            val primaryIds = expandedSongs.mapTo(mutableSetOf()) { it.videoId }
            val seenTitleKeys = mutableSetOf<String>()
            val mergedAllSongs = (baseDetails?.topTracks.orEmpty() + expandedSongs + albumHarvestedSongs)
                .distinctBy { it.videoId }
                .filter { track ->
                    val belongsToArtist = if (track.artist.isNotBlank()) {
                        isExactArtistNameMatch(track.artist)
                    } else {
                        track.videoId in primaryIds || track.videoId in baseDetails?.topTracks.orEmpty().map { it.videoId }
                    }
                    if (!belongsToArtist) return@filter false
                    val tk = "${normalizeText(track.title)}|${track.durationSec / 10L}"
                    seenTitleKeys.add(tk) || track.videoId in primaryIds
                }
                .take(5000)

            val mergedSongNormTitles = mergedAllSongs.mapTo(mutableSetOf()) { normalizeText(it.title) }
            val extraUnreleasedTracks = archivalBundle.unreleasedTracks.filter { tr ->
                val nt = normalizeText(tr.title)
                nt.length >= 2 && mergedSongNormTitles.add(nt)
            }.take(120)

            // Prefer official YouTube Music portrait (1080px face-centered) or Deezer 1000x1000 portrait
            val ytPortraitRaw = baseDetails?.artist?.thumbnailUrl?.takeIf {
                it.isNotBlank() && !it.contains("i.ytimg.com/vi/", ignoreCase = true)
            }
            val bestAvatar = when {
                !ytPortraitRaw.isNullOrBlank() -> upgradeArtworkUrl(ytPortraitRaw, targetSizePx = 1080, portraitFocus = true)
                deezerPortraitXl.isNotBlank() -> deezerPortraitXl
                artist.thumbnailUrl.isNotBlank() -> upgradeArtworkUrl(artist.thumbnailUrl, targetSizePx = 1080, portraitFocus = true)
                else -> upgradeArtworkUrl(allAlbums.firstOrNull()?.thumbnailUrl.orEmpty(), targetSizePx = 1080, portraitFocus = true)
            }

            val bestBanner = when {
                !baseDetails?.bannerUrl.isNullOrBlank() -> upgradeArtworkUrl(baseDetails!!.bannerUrl, targetSizePx = 1600, portraitFocus = true)
                deezerPortraitXl.isNotBlank() -> deezerPortraitXl
                else -> upgradeArtworkUrl(bestAvatar, targetSizePx = 1600, portraitFocus = true)
            }

            val finalArtist = (baseDetails?.artist ?: artist).copy(
                browseId = resolvedBrowseId,
                name = officialName,
                thumbnailUrl = bestAvatar
            )

            YtArtistDetails(
                artist = finalArtist,
                topTracks = mergedTopTracks,
                allSongs = mergedAllSongs,
                albums = allAlbums,
                singles = allSingles,
                musicVideos = allVideos,
                relatedArtists = baseDetails?.relatedArtists.orEmpty(),
                bannerUrl = bestBanner,
                description = enrichedBio,
                monthlyListenersText = baseDetails?.monthlyListenersText.orEmpty(),
                archivalAndUnreleased = archivalAndUnreleasedReleases,
                unreleasedTracks = extraUnreleasedTracks,
                archiveSourceBadges = archivalBundle.sourceBadges
            )
        }

        if (finalDetails.allSongs.isNotEmpty() || finalDetails.albums.isNotEmpty() ||
            finalDetails.singles.isNotEmpty() || finalDetails.archivalAndUnreleased.isNotEmpty() ||
            finalDetails.unreleasedTracks.isNotEmpty()
        ) {
            val strictClean = sanitizeArtistDiscographyDetails(finalDetails)
            artistDetailCache[cacheKey] = System.currentTimeMillis() to strictClean
        }
        finalDetails
    }

    /**
     * Fetches a concise artist bio (if YouTube Music didn't provide one) from Wikipedia REST API
     * and an 1000x1000 artist portrait (`picture_xl`) from Deezer in parallel.
     */
    private suspend fun fetchArtistBioAndHdPortrait(
        artistName: String,
        existingDescription: String
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val cleanName = artistName.trim()
        val key = cleanName.lowercase(Locale.US)
        artistBioCache[key]?.let { (ts, cached) ->
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) {
                val bio = existingDescription.ifBlank { cached.first }
                return@withContext bio to cached.second
            }
        }

        coroutineScope {
            val deezerDef = async {
                runCatching {
                    val q = URLEncoder.encode(cleanName, "UTF-8")
                    val req = Request.Builder()
                        .url("https://api.deezer.com/search/artist?q=$q&limit=3")
                        .header("Accept", "application/json")
                        .get()
                        .build()
                    httpClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) return@runCatching ""
                        val data = JSONObject(resp.body?.string().orEmpty()).optJSONArray("data") ?: return@runCatching ""
                        val targetNorm = normalizeText(cleanName)
                        var bestUrl = ""
                        for (i in 0 until data.length()) {
                            val obj = data.optJSONObject(i) ?: continue
                            val name = normalizeText(obj.optString("name"))
                            val pic = obj.optString("picture_xl").ifBlank { obj.optString("picture_big") }
                            if (pic.startsWith("http") && !pic.contains("artist//")) {
                                if (name == targetNorm) return@runCatching pic
                                if (bestUrl.isBlank() && (name.contains(targetNorm) || targetNorm.contains(name))) {
                                    bestUrl = pic
                                }
                            }
                        }
                        bestUrl
                    }
                }.getOrDefault("")
            }

            val wikiDef = async {
                if (existingDescription.length >= 40) return@async existingDescription
                runCatching {
                    val slug = URLEncoder.encode(cleanName.replace(' ', '_'), "UTF-8")
                    val req = Request.Builder()
                        .url("https://en.wikipedia.org/api/rest_v1/page/summary/$slug")
                        .header("Accept", "application/json")
                        .header("User-Agent", "BOUNZEAudioStudio/3.0 (Android)")
                        .get()
                        .build()
                    httpClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) return@runCatching existingDescription
                        val obj = JSONObject(resp.body?.string().orEmpty())
                        val type = obj.optString("type")
                        if (type.equals("disambiguation", ignoreCase = true)) return@runCatching existingDescription
                        val extract = obj.optString("extract").trim()
                        val low = extract.lowercase(Locale.US)
                        val musicRelated = low.contains("singer") || low.contains("musician") ||
                            low.contains("band") || low.contains("rapper") || low.contains("composer") ||
                            low.contains("songwriter") || low.contains("producer") || low.contains("dj") ||
                            low.contains("vocalist") || low.contains("group") || low.contains("artist") ||
                            low.contains("album") || low.contains("music")
                        if (extract.isNotBlank() && musicRelated) extract else existingDescription
                    }
                }.getOrDefault(existingDescription)
            }

            val bio = wikiDef.await().trim()
            val portrait = deezerDef.await().trim()
            artistBioCache[key] = System.currentTimeMillis() to (bio to portrait)
            bio to portrait
        }
    }

    private fun fetchDeezerArtistCompleteDiscography(
        artistName: String,
        seedReleaseTitles: Set<String> = emptySet()
    ): Pair<List<YtAlbumItem>, List<YtAlbumItem>> {
        val emptyPair: Pair<List<YtAlbumItem>, List<YtAlbumItem>> = emptyList<YtAlbumItem>() to emptyList()
        if (artistName.isBlank()) return emptyPair
        return runCatching<Pair<List<YtAlbumItem>, List<YtAlbumItem>>> {
            val encoded = URLEncoder.encode(artistName, "UTF-8")
            val normExpected = normalizeText(artistName)

            // 1. Entity-Locked Deezer Artist Disambiguation:
            // Picks the exact artist entity (e.g. K-pop CRAVITY, never a random namesake!) by verifying
            // exact name match + fan popularity + release-title overlap against YouTube Music seeds
            val searchReq = Request.Builder()
                .url("https://api.deezer.com/search/artist?q=$encoded&limit=10")
                .header("User-Agent", WEB_REMIX_UA)
                .get()
                .build()
            val candidateIds = httpClient.newCall(searchReq).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList<Pair<Long, Long>>()
                val data = JSONObject(resp.body?.string().orEmpty()).optJSONArray("data")
                    ?: return@use emptyList()
                buildList {
                    for (i in 0 until data.length()) {
                        val obj = data.optJSONObject(i) ?: continue
                        val n = normalizeText(obj.optString("name"))
                        val candId = obj.optLong("id", 0L)
                        val fans = obj.optLong("nb_fan", 0L)
                        if (candId > 0L && n == normExpected) {
                            add(candId to fans)
                        }
                    }
                }.sortedByDescending { it.second }
            }

            val albums = mutableListOf<YtAlbumItem>()
            val singles = mutableListOf<YtAlbumItem>()

            // Pick the winning Deezer artistId whose releases actually overlap YouTube Music seed titles (or highest-fan exact match)
            var winningDeezerAlbumsJson: List<JSONObject> = emptyList()
            for ((candId, _) in candidateIds.take(3)) {
                val candList = mutableListOf<JSONObject>()
                var nextUrl: String? = "https://api.deezer.com/artist/$candId/albums?limit=100"
                var pages = 0
                while (!nextUrl.isNullOrBlank() && pages < 8) {
                    pages++
                    val req = Request.Builder().url(nextUrl).header("User-Agent", WEB_REMIX_UA).get().build()
                    val body = httpClient.newCall(req).execute().use { r -> if (r.isSuccessful) r.body?.string() else null }
                        ?: break
                    val root = JSONObject(body)
                    val arr = root.optJSONArray("data") ?: break
                    for (i in 0 until arr.length()) {
                        arr.optJSONObject(i)?.let { candList.add(it) }
                    }
                    nextUrl = root.optString("next").takeIf { it.startsWith("http") }
                }
                if (seedReleaseTitles.isEmpty()) {
                    winningDeezerAlbumsJson = candList
                    break
                }
                val overlapCount = candList.count { obj ->
                    val normT = normalizeText(obj.optString("title"))
                    normT.isNotBlank() && seedReleaseTitles.any { seed ->
                        seed == normT || (seed.length >= 4 && normT.contains(seed)) || (normT.length >= 4 && seed.contains(normT))
                    }
                }
                if (overlapCount >= 1) {
                    winningDeezerAlbumsJson = candList
                    break
                }
            }

            for (obj in winningDeezerAlbumsJson) {
                val id = obj.optLong("id", 0L)
                val title = obj.optString("title").trim()
                if (title.isBlank()) continue
                val recType = obj.optString("record_type").lowercase(Locale.US)
                val nbTracks = obj.optInt("nb_tracks", 0)
                val isoDate = obj.optString("release_date").take(10)
                val year = isoDate.take(4)
                val cover = obj.optString("cover_xl").ifBlank { obj.optString("cover_big") }
                val isEpOrSingle = recType == "single" || recType == "ep" ||
                    title.contains(" - Single", true) || title.contains(" - EP", true) ||
                    (nbTracks in 1..6)
                val labelType = when {
                    recType == "ep" || title.contains("mini", true) || title.contains(" - ep", true) || (nbTracks in 4..6) -> "EP"
                    isEpOrSingle -> "Single"
                    recType == "compile" -> "Compilation"
                    else -> "Album"
                }
                val item = YtAlbumItem(
                    browseId = "dz_alb_$id",
                    playlistId = "",
                    title = title,
                    artist = artistName,
                    year = year,
                    thumbnailUrl = cover,
                    trackCountHint = nbTracks,
                    releaseType = labelType,
                    releaseDateIso = isoDate
                )
                if (isEpOrSingle) singles.add(item) else albums.add(item)
            }

            // 2. Entity-Locked iTunes Artist ID Discography Lookup (zero wrong-artist namesake mixing!):
            // Groups candidate results strictly by numeric `artistId`, verifies overlap with our verified artist's
            // seed titles (so CRAVITY K-pop never pulls in another artist named Cravity!), then fetches that exact `artistId`'s catalog
            runCatching {
                val itunesSearchReq = Request.Builder()
                    .url("https://itunes.apple.com/search?term=$encoded&entity=album&limit=200")
                    .header("User-Agent", WEB_REMIX_UA)
                    .get()
                    .build()
                val rawResults = httpClient.newCall(itunesSearchReq).execute().use { r ->
                    if (!r.isSuccessful) return@use emptyList<JSONObject>()
                    val arr = JSONObject(r.body?.string().orEmpty()).optJSONArray("results") ?: return@use emptyList()
                    (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
                }
                val verifiedSeeds = (seedReleaseTitles + (albums + singles).map { normalizeText(it.title) })
                    .filter { it.length >= 2 }
                    .toSet()

                // Strictly keep only albums whose artistName is an exact match to `normExpected`, grouped by numeric `artistId`
                val byArtistId = rawResults
                    .filter { normalizeText(it.optString("artistName")) == normExpected && it.optLong("artistId", 0L) > 0L }
                    .groupBy { it.optLong("artistId", 0L) }

                // Pick only the single winning `artistId` with highest seed overlap (never merge two different artists with the same name!)
                val winningEntry = byArtistId.entries
                    .map { (aid, list) ->
                        val overlap = list.count { o ->
                            val cleanT = normalizeText(
                                o.optString("collectionName").replace(Regex("""\s*-\s*(Single|EP)$""", RegexOption.IGNORE_CASE), "")
                            )
                            cleanT.isNotBlank() && verifiedSeeds.any { seed ->
                                seed == cleanT || (seed.length >= 4 && cleanT.contains(seed)) || (cleanT.length >= 4 && seed.contains(cleanT))
                            }
                        }
                        Triple(aid, list, overlap)
                    }
                    .filter { (_, _, overlap) -> verifiedSeeds.isEmpty() || overlap >= 1 }
                    .maxByOrNull { (_, list, overlap) -> overlap * 1000 + list.size }

                if (winningEntry != null) {
                    val winningArtistId = winningEntry.first
                    // Fetch complete catalog strictly for that ONE verified iTunes artistId
                    val lookupReq = Request.Builder()
                        .url("https://itunes.apple.com/lookup?id=$winningArtistId&entity=album&limit=200")
                        .header("User-Agent", WEB_REMIX_UA)
                        .get()
                        .build()
                    val fullEntityAlbums = httpClient.newCall(lookupReq).execute().use { r ->
                        if (!r.isSuccessful) return@use winningEntry.second
                        val arr = JSONObject(r.body?.string().orEmpty()).optJSONArray("results") ?: return@use winningEntry.second
                        (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
                            .filter { it.optString("wrapperType") == "collection" && it.optLong("artistId", 0L) == winningArtistId }
                    }
                    val existingKeys = (albums + singles).map { normalizeText(it.title) }.toMutableSet()
                    for (o in fullEntityAlbums) {
                        val rawTitle = o.optString("collectionName").trim()
                        if (rawTitle.isBlank()) continue
                        val tc = o.optInt("trackCount", 0)
                        val isSingleOrEp = rawTitle.endsWith(" - Single", true) ||
                            rawTitle.endsWith(" - EP", true) ||
                            Regex("""\b(mini[- ]?album|single album|digital single)\b""", RegexOption.IGNORE_CASE).containsMatchIn(rawTitle) ||
                            tc in 1..6
                        val cleanTitle = rawTitle.replace(Regex("""\s*-\s*(Single|EP)$""", RegexOption.IGNORE_CASE), "").trim()
                        val key = normalizeText(cleanTitle)
                        if (key.isBlank() || !existingKeys.add(key)) continue
                        val isoDate = o.optString("releaseDate").take(10)
                        val year = isoDate.take(4)
                        val art = o.optString("artworkUrl100").replace("100x100bb", "600x600bb")
                        val item = YtAlbumItem(
                            browseId = "it_alb_${o.optLong("collectionId", 0L)}",
                            playlistId = "",
                            title = cleanTitle,
                            artist = artistName,
                            year = year,
                            thumbnailUrl = art,
                            trackCountHint = tc,
                            releaseType = when {
                                rawTitle.endsWith(" - EP", true) || tc in 4..6 -> "EP"
                                isSingleOrEp -> "Single"
                                else -> "Album"
                            },
                            releaseDateIso = isoDate
                        )
                        if (isSingleOrEp) singles.add(item) else albums.add(item)
                    }
                }
            }
            albums.toList() to singles.toList()
        }.getOrDefault(emptyPair)
    }

    /**
     * single-POST album tracklist fetcher used during artist catalog expansion.
     * Never triggers video searches or noisy keyword fallbacks
     */
    private fun fetchAlbumTracksOnly(album: YtAlbumItem): List<YtMusicItem> {
        if (!album.browseId.startsWith("MPREb_")) return emptyList()
        val body = postWebRemix("browse", JSONObject().put("browseId", album.browseId)) ?: return emptyList()
        return parseRemixAlbumTracks(body, album)
    }

    /**
     * Fetches ALL songs from a YouTube Music `VL...` / `OLAK5uy_...` / `MPAD...` browse endpoint,
     * following continuation tokens across up to 40 pages so the artist's entire song catalog loads.
     */
    private fun fetchAllSongsFromBrowseEndpoint(
        endpoint: RemixBrowseEndpoint,
        defaultArtist: String,
        maxSongs: Int = 5000
    ): List<YtMusicItem> {
        val out = mutableListOf<YtMusicItem>()
        val seen = mutableSetOf<String>()
        val usedTokens = mutableSetOf<String>()

        // YouTube Music /browse requires OLAK5uy_ playlists to be prefixed with "VL"
        val normalizedBrowseId = if (endpoint.browseId.startsWith("OLAK5uy_")) {
            "VL${endpoint.browseId}"
        } else {
            endpoint.browseId
        }
        val firstPayload = JSONObject().put("browseId", normalizedBrowseId).apply {
            if (endpoint.params.isNotBlank()) put("params", endpoint.params)
        }
        var body = postWebRemix("browse", firstPayload) ?: return emptyList()
        var pagesFetched = 0

        while (pagesFetched < 40 && out.size < maxSongs) {
            pagesFetched++
            val root = runCatching { JSONObject(body) }.getOrNull() ?: break
            val prevCount = out.size
            collectRemixSongRenderers(root, defaultArtist, "Official Audio", out, seen, maxSongs)
            val nextToken = extractContinuationToken(root)
            if (nextToken.isNullOrBlank() || !usedTokens.add(nextToken) || out.size >= maxSongs || (pagesFetched > 1 && out.size == prevCount)) break
            body = postWebRemixContinuation(nextToken) ?: break
        }
        return out
    }

    /**
     * Fetches ALL albums or singles from a YouTube Music `MPAD...` discography browse endpoint,
     * following continuation tokens across up to 40 pages so the COMPLETE discography is returned.
     */
    private fun fetchAllReleasesFromBrowseEndpoint(
        endpoint: RemixBrowseEndpoint,
        defaultArtist: String,
        defaultType: String,
        maxReleases: Int = 1500
    ): List<YtAlbumItem> {
        val out = mutableListOf<YtAlbumItem>()
        val seen = mutableSetOf<String>()
        val usedTokens = mutableSetOf<String>()

        val firstPayload = JSONObject().put("browseId", endpoint.browseId).apply {
            if (endpoint.params.isNotBlank()) put("params", endpoint.params)
        }
        var body = postWebRemix("browse", firstPayload) ?: return emptyList()
        var pagesFetched = 0

        while (pagesFetched < 40 && out.size < maxReleases) {
            pagesFetched++
            val root = runCatching { JSONObject(body) }.getOrNull() ?: break
            val prevCount = out.size
            collectDiscographyTwoRowItems(root, defaultArtist, defaultType, out, seen, maxReleases)
            val nextToken = extractContinuationToken(root)
            if (nextToken.isNullOrBlank() || !usedTokens.add(nextToken) || out.size >= maxReleases || (pagesFetched > 1 && out.size == prevCount)) break
            body = postWebRemixContinuation(nextToken) ?: break
        }
        return out
    }

    private fun postWebRemix(endpoint: String, payload: JSONObject): String? = runCatching {
        payload.put(
            "context",
            JSONObject().put(
                "client",
                JSONObject()
                    .put("clientName", "WEB_REMIX")
                    .put("clientVersion", "1.20250601.01.00")
                    .put("hl", "en")
                    .put("gl", "US")
            )
        )
        val req = Request.Builder()
            .url("https://music.youtube.com/youtubei/v1/$endpoint?prettyPrint=false")
            .header("User-Agent", WEB_REMIX_UA)
            .header("Accept", "application/json")
            .header("Origin", "https://music.youtube.com")
            .header("Referer", "https://music.youtube.com/")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (resp.isSuccessful) resp.body?.string() else null
        }
    }.getOrNull()

    private fun postWebRemixContinuation(continuationToken: String): String? = runCatching {
        val payload = JSONObject()
            .put("continuation", continuationToken)
            .put(
                "context",
                JSONObject().put(
                    "client",
                    JSONObject()
                        .put("clientName", "WEB_REMIX")
                        .put("clientVersion", "1.20250601.01.00")
                        .put("hl", "en")
                        .put("gl", "US")
                )
            )
        val cleanReq = Request.Builder()
            .url("https://music.youtube.com/youtubei/v1/browse?prettyPrint=false")
            .header("User-Agent", WEB_REMIX_UA)
            .header("Accept", "application/json")
            .header("Origin", "https://music.youtube.com")
            .header("Referer", "https://music.youtube.com/")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        val primaryBody = httpClient.newCall(cleanReq).execute().use { resp ->
            if (resp.isSuccessful) resp.body?.string() else null
        }
        if (!primaryBody.isNullOrBlank()) return@runCatching primaryBody

        val encoded = URLEncoder.encode(continuationToken, "UTF-8")
        val legacyReq = Request.Builder()
            .url("https://music.youtube.com/youtubei/v1/browse?ctoken=$encoded&continuation=$encoded&type=next&prettyPrint=false")
            .header("User-Agent", WEB_REMIX_UA)
            .header("Accept", "application/json")
            .header("Origin", "https://music.youtube.com")
            .header("Referer", "https://music.youtube.com/")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        httpClient.newCall(legacyReq).execute().use { resp ->
            if (resp.isSuccessful) resp.body?.string() else null
        }
    }.getOrNull()

    private fun extractContinuationToken(node: Any?): String? {
        if (node == null) return null
        when (node) {
            is JSONObject -> {
                val modernTok = node.optJSONObject("continuationCommand")?.optString("token")
                if (!modernTok.isNullOrBlank()) return modernTok
                val modernNested = node.optJSONObject("continuationEndpoint")
                    ?.optJSONObject("continuationCommand")
                    ?.optString("token")
                if (!modernNested.isNullOrBlank()) return modernNested
                val execCmds = node.optJSONObject("commandExecutorCommand")?.optJSONArray("commands")
                if (execCmds != null) {
                    for (i in 0 until execCmds.length()) {
                        val cmdTok = execCmds.optJSONObject(i)
                            ?.optJSONObject("continuationCommand")
                            ?.optString("token")
                        if (!cmdTok.isNullOrBlank()) return cmdTok
                    }
                }
                val nextCont = node.optJSONObject("nextContinuationData")?.optString("continuation")
                if (!nextCont.isNullOrBlank()) return nextCont
                val radioCont = node.optJSONObject("nextRadioContinuationData")?.optString("continuation")
                if (!radioCont.isNullOrBlank()) return radioCont
                val keys = node.keys()
                while (keys.hasNext()) {
                    val found = extractContinuationToken(node.opt(keys.next()))
                    if (!found.isNullOrBlank()) return found
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    val found = extractContinuationToken(node.opt(i))
                    if (!found.isNullOrBlank()) return found
                }
            }
        }
        return null
    }

    // Web_remix parsers (songs, full discography, artist page, album page)

    private fun parseRemixSongs(
        body: String,
        defaultArtist: String,
        defaultAlbum: String,
        maxItems: Int = 24
    ): List<YtMusicItem> = runCatching {
        val root = JSONObject(body)
        val out = mutableListOf<YtMusicItem>()
        val seen = mutableSetOf<String>()
        collectRemixSongRenderers(root, defaultArtist, defaultAlbum, out, seen, maxItems)
        out.take(maxItems)
    }.getOrDefault(emptyList())

    private fun collectRemixSongRenderers(
        node: Any?,
        defaultArtist: String,
        defaultAlbum: String,
        out: MutableList<YtMusicItem>,
        seen: MutableSet<String>,
        maxItems: Int = 24
    ) {
        if (out.size >= maxItems || node == null) return
        when (node) {
            is JSONObject -> {
                val item = node.optJSONObject("musicResponsiveListItemRenderer")
                if (item != null) {
                    parseResponsiveSongItem(item, defaultArtist, defaultAlbum)?.let { parsed ->
                        if (seen.add(parsed.videoId)) out.add(parsed)
                    }
                    return
                }
                val keys = node.keys()
                while (keys.hasNext() && out.size < maxItems) {
                    collectRemixSongRenderers(node.opt(keys.next()), defaultArtist, defaultAlbum, out, seen, maxItems)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    if (out.size >= maxItems) break
                    collectRemixSongRenderers(node.opt(i), defaultArtist, defaultAlbum, out, seen, maxItems)
                }
            }
        }
    }

    private fun collectDiscographyTwoRowItems(
        node: Any?,
        defaultArtist: String,
        defaultType: String,
        out: MutableList<YtAlbumItem>,
        seen: MutableSet<String>,
        maxItems: Int = 120
    ) {
        if (out.size >= maxItems || node == null) return
        when (node) {
            is JSONObject -> {
                val twoRow = node.optJSONObject("musicTwoRowItemRenderer")
                if (twoRow != null) {
                    val title = extractRunsText(twoRow.optJSONObject("title")).trim()
                    val subtitle = extractRunsText(twoRow.optJSONObject("subtitle")).trim()
                    val nav = twoRow.optJSONObject("navigationEndpoint")
                    val browseId = nav?.optJSONObject("browseEndpoint")?.optString("browseId").orEmpty()
                    val thumb = extractBestThumbFromArray(
                        twoRow.optJSONObject("thumbnailRenderer")
                            ?.optJSONObject("musicThumbnailRenderer")
                            ?.optJSONObject("thumbnail")
                            ?.optJSONArray("thumbnails")
                    )
                    if (browseId.startsWith("MPREb_") && title.isNotBlank() && seen.add(browseId)) {
                        val year = Regex("""\b(19|20)\d{2}\b""").find(subtitle)?.value.orEmpty()
                        val relType = when {
                            subtitle.contains("EP", ignoreCase = true) -> "EP"
                            subtitle.contains("Single", ignoreCase = true) -> "Single"
                            subtitle.contains("Album", ignoreCase = true) -> "Album"
                            else -> defaultType
                        }
                        out.add(
                            YtAlbumItem(
                                browseId = browseId,
                                title = title,
                                artist = defaultArtist,
                                year = year,
                                thumbnailUrl = upgradeArtworkUrl(thumb, 600),
                                releaseType = relType
                            )
                        )
                    }
                    return
                }
                val listItem = node.optJSONObject("musicResponsiveListItemRenderer")
                if (listItem != null) {
                    val browseId = listItem.optJSONObject("navigationEndpoint")
                        ?.optJSONObject("browseEndpoint")
                        ?.optString("browseId").orEmpty()
                    if (browseId.startsWith("MPREb_") && seen.add(browseId)) {
                        val cols = listItem.optJSONArray("flexColumns")
                        val title = extractFlexColText(cols, 0).trim()
                        val subtitle = extractFlexColText(cols, 1).trim()
                        val thumb = extractRemixThumb(listItem)
                        if (title.isNotBlank()) {
                            val year = Regex("""\b(19|20)\d{2}\b""").find(subtitle)?.value.orEmpty()
                            val relType = when {
                                subtitle.contains("EP", ignoreCase = true) -> "EP"
                                subtitle.contains("Single", ignoreCase = true) -> "Single"
                                subtitle.contains("Album", ignoreCase = true) -> "Album"
                                else -> defaultType
                            }
                            out.add(
                                YtAlbumItem(
                                    browseId = browseId,
                                    title = title,
                                    artist = defaultArtist,
                                    year = year,
                                    thumbnailUrl = upgradeArtworkUrl(thumb, 600),
                                    releaseType = relType
                                )
                            )
                        }
                    }
                    return
                }
                val keys = node.keys()
                while (keys.hasNext() && out.size < maxItems) {
                    collectDiscographyTwoRowItems(node.opt(keys.next()), defaultArtist, defaultType, out, seen, maxItems)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    if (out.size >= maxItems) break
                    collectDiscographyTwoRowItems(node.opt(i), defaultArtist, defaultType, out, seen, maxItems)
                }
            }
        }
    }

    private fun extractWatchMusicVideoType(item: JSONObject): String {
        val watchEndpoints = listOfNotNull(
            item.optJSONObject("overlay")
                ?.optJSONObject("musicItemThumbnailOverlayRenderer")
                ?.optJSONObject("content")
                ?.optJSONObject("musicPlayButtonRenderer")
                ?.optJSONObject("playNavigationEndpoint")
                ?.optJSONObject("watchEndpoint"),
            item.optJSONArray("flexColumns")
                ?.optJSONObject(0)
                ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                ?.optJSONObject("text")
                ?.optJSONArray("runs")
                ?.optJSONObject(0)
                ?.optJSONObject("navigationEndpoint")
                ?.optJSONObject("watchEndpoint"),
            item.optJSONObject("navigationEndpoint")
                ?.optJSONObject("watchEndpoint")
        )
        for (we in watchEndpoints) {
            val mvType = we.optJSONObject("watchEndpointMusicSupportedConfigs")
                ?.optJSONObject("watchEndpointMusicConfig")
                ?.optString("musicVideoType")
                ?.trim()
                .orEmpty()
            if (mvType.isNotBlank()) return mvType
        }
        return ""
    }

    private fun parseResponsiveSongItem(
        item: JSONObject,
        defaultArtist: String,
        defaultAlbum: String
    ): YtMusicItem? {
        val cols = item.optJSONArray("flexColumns")
        val vid = item.optJSONObject("playlistItemData")?.optString("videoId").orEmpty()
            .ifBlank {
                item.optJSONObject("overlay")
                    ?.optJSONObject("musicItemThumbnailOverlayRenderer")
                    ?.optJSONObject("content")
                    ?.optJSONObject("musicPlayButtonRenderer")
                    ?.optJSONObject("playNavigationEndpoint")
                    ?.optJSONObject("watchEndpoint")
                    ?.optString("videoId").orEmpty()
            }
            .ifBlank {
                cols?.optJSONObject(0)
                    ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                    ?.optJSONObject("text")
                    ?.optJSONArray("runs")
                    ?.optJSONObject(0)
                    ?.optJSONObject("navigationEndpoint")
                    ?.optJSONObject("watchEndpoint")
                    ?.optString("videoId").orEmpty()
            }
            .ifBlank {
                item.optJSONObject("navigationEndpoint")
                    ?.optJSONObject("watchEndpoint")
                    ?.optString("videoId").orEmpty()
            }
        if (vid.length != 11) return null
        val musicVideoType = extractWatchMusicVideoType(item)
        if (musicVideoType.isNotBlank()) {
            YouTubeStreamVersionRouter.AudioTrackTypeRegistry.record(vid, musicVideoType)
        }
        val isOfficialMv = musicVideoType.equals("MUSIC_VIDEO_TYPE_OMV", ignoreCase = true) ||
            musicVideoType.equals("MUSIC_VIDEO_TYPE_UGC", ignoreCase = true)

        val rawTitle = extractFlexColText(cols, 0).trim()
        if (rawTitle.isBlank()) return null

        val col1Runs = extractFlexColParts(cols, 1)
        val col2Text = extractFlexColText(cols, 2).trim()

        var artist = ""
        var album = ""
        var durSec = 0L
        var views = ""

        for (part in col1Runs) {
            val cleanPart = part.trim()
            if (cleanPart.isBlank() || cleanPart == " | " || cleanPart == " | ") continue
            when {
                cleanPart.equals("Song", ignoreCase = true) || cleanPart.equals("Video", ignoreCase = true) -> Unit
                cleanPart.matches(Regex("^\\d{1,2}:\\d{2}(:\\d{2})?$")) -> durSec = parseClockToSec(cleanPart)
                cleanPart.contains("plays", ignoreCase = true) || cleanPart.contains("views", ignoreCase = true) -> views = cleanPart
                artist.isBlank() -> artist = cleanPart
                album.isBlank() -> album = cleanPart
            }
        }

        if (album.isBlank() && col2Text.isNotBlank() &&
            !col2Text.contains("plays", ignoreCase = true) &&
            !col2Text.contains("views", ignoreCase = true)
        ) {
            album = col2Text
        }
        if (durSec <= 0L) {
            val fixedDur = extractFixedColText(item.optJSONArray("fixedColumns"), 0)
            if (fixedDur.isNotBlank()) durSec = parseClockToSec(fixedDur)
        }

        val (cTitle, cArtist) = YouTubeMusicService.cleanTrackMetadata(
            rawTitle,
            artist.ifBlank { defaultArtist.ifBlank { "YouTube Music" } }
        )
        val thumb = upgradeArtworkUrl(
            extractRemixThumb(item).ifBlank { "https://i.ytimg.com/vi/$vid/hqdefault.jpg" },
            targetSizePx = 544
        )
        return YtMusicItem(
            videoId = vid,
            title = cTitle,
            artist = cArtist,
            album = album.ifBlank { defaultAlbum },
            durationSec = durSec.takeIf { it > 0L } ?: 200L,
            thumbnailUrl = thumb,
            viewsText = views,
            isVideo = defaultAlbum.equals("Music Video", ignoreCase = true) || isOfficialMv
        )
    }

    private fun extractBrowseEndpoint(obj: JSONObject?): RemixBrowseEndpoint? {
        val be = obj?.optJSONObject("browseEndpoint") ?: return null
        val bid = be.optString("browseId").trim()
        if (bid.isBlank()) return null
        return RemixBrowseEndpoint(browseId = bid, params = be.optString("params").trim())
    }

    private fun parseRemixArtistPage(body: String, fallbackArtist: YtArtistItem): ParsedArtistPageShell? = runCatching {
        val root = JSONObject(body)

        val header = root.optJSONObject("header")
        val immersiveHeader = header?.optJSONObject("musicImmersiveHeaderRenderer")
            ?: header?.optJSONObject("musicVisualHeaderRenderer")
            ?: header?.optJSONObject("musicHeaderRenderer")

        val officialName = extractRunsText(immersiveHeader?.optJSONObject("title")).trim()
            .ifBlank { fallbackArtist.name }
        val description = extractRunsText(immersiveHeader?.optJSONObject("description")).trim()
        val subsText = extractRunsText(
            immersiveHeader?.optJSONObject("subscriptionButton")
                ?.optJSONObject("subscribeButtonRenderer")
                ?.optJSONObject("subscriberCountText")
        ).trim().ifBlank { fallbackArtist.subscribersText }

        val monthlyAudience = extractRunsText(immersiveHeader?.optJSONObject("monthlyListenerCount")).trim()

        val rawHeaderThumb = extractBestThumbFromArray(
            immersiveHeader?.optJSONObject("thumbnail")
                ?.optJSONObject("musicThumbnailRenderer")
                ?.optJSONObject("thumbnail")
                ?.optJSONArray("thumbnails")
        ).ifBlank {
            extractBestThumbFromArray(
                immersiveHeader?.optJSONObject("foregroundThumbnail")
                    ?.optJSONObject("musicThumbnailRenderer")
                    ?.optJSONObject("thumbnail")
                    ?.optJSONArray("thumbnails")
            )
        }

        val avatarUrl = upgradeArtworkUrl(
            rawHeaderThumb.ifBlank { fallbackArtist.thumbnailUrl },
            targetSizePx = 1080,
            portraitFocus = true
        )
        val bannerUrl = upgradeArtworkUrl(
            rawHeaderThumb.ifBlank { fallbackArtist.thumbnailUrl },
            targetSizePx = 1600,
            portraitFocus = true
        )

        val topTracks = mutableListOf<YtMusicItem>()
        val albums = mutableListOf<YtAlbumItem>()
        val singles = mutableListOf<YtAlbumItem>()
        val videos = mutableListOf<YtMusicItem>()
        val relatedArtists = mutableListOf<YtArtistItem>()

        var allSongsEp: RemixBrowseEndpoint? = null
        var allAlbumsEp: RemixBrowseEndpoint? = null
        var allSinglesEp: RemixBrowseEndpoint? = null
        var allVideosEp: RemixBrowseEndpoint? = null

        val seenSongs = mutableSetOf<String>()
        val seenAlbums = mutableSetOf<String>()
        val seenVideos = mutableSetOf<String>()
        val seenArtists = mutableSetOf<String>()

        fun walkShelves(node: Any?) {
            if (node == null) return
            when (node) {
                is JSONObject -> {
                    val songShelf = node.optJSONObject("musicShelfRenderer")
                    if (songShelf != null) {
                        val shelfTitle = extractRunsText(songShelf.optJSONObject("title")).lowercase(Locale.US)
                        val isSongsShelf = shelfTitle.isBlank() || shelfTitle.contains("song") || shelfTitle.contains("top")
                        if (isSongsShelf) {
                            val bottomEp = extractBrowseEndpoint(songShelf.optJSONObject("bottomEndpoint"))
                                ?: extractBrowseEndpoint(
                                    songShelf.optJSONObject("bottomText")
                                        ?.optJSONArray("runs")
                                        ?.optJSONObject(0)
                                        ?.optJSONObject("navigationEndpoint")
                                )
                                ?: extractBrowseEndpoint(
                                    songShelf.optJSONObject("moreContentButton")
                                        ?.optJSONObject("buttonRenderer")
                                        ?.optJSONObject("navigationEndpoint")
                                )
                                ?: extractBrowseEndpoint(
                                    songShelf.optJSONObject("title")
                                        ?.optJSONArray("runs")
                                        ?.optJSONObject(0)
                                        ?.optJSONObject("navigationEndpoint")
                                )
                            if (allSongsEp == null && bottomEp != null) {
                                allSongsEp = bottomEp
                            }
                            val contents = songShelf.optJSONArray("contents")
                            if (contents != null) {
                                for (i in 0 until contents.length()) {
                                    val r = contents.optJSONObject(i)?.optJSONObject("musicResponsiveListItemRenderer") ?: continue
                                    parseResponsiveSongItem(r, defaultArtist = officialName, defaultAlbum = "Top Song")?.let { song ->
                                        if (seenSongs.add(song.videoId)) topTracks.add(song)
                                    }
                                }
                            }
                        }
                    }

                    val carousel = node.optJSONObject("musicCarouselShelfRenderer")
                    if (carousel != null) {
                        val headerRenderer = carousel.optJSONObject("header")
                            ?.optJSONObject("musicCarouselShelfBasicHeaderRenderer")
                        val shelfTitle = extractRunsText(headerRenderer?.optJSONObject("title")).lowercase(Locale.US)
                        val isExternalCarousel = shelfTitle.contains("featured on") ||
                            shelfTitle.contains("appears on") ||
                            shelfTitle.contains("playlist") ||
                            shelfTitle.contains("live performance") ||
                            shelfTitle.contains("podcast") ||
                            shelfTitle.contains("episode")
                        val moreBtn = headerRenderer?.optJSONObject("moreContentButton")?.optJSONObject("buttonRenderer")
                        val moreEp = extractBrowseEndpoint(moreBtn?.optJSONObject("navigationEndpoint"))
                            ?: extractBrowseEndpoint(moreBtn?.optJSONObject("command"))
                            ?: extractBrowseEndpoint(
                                headerRenderer?.optJSONObject("title")
                                    ?.optJSONArray("runs")
                                    ?.optJSONObject(0)
                                    ?.optJSONObject("navigationEndpoint")
                            )

                        val epWordRegex = Regex("""\bep\b|\beps\b""", RegexOption.IGNORE_CASE)
                        if (moreEp != null && !isExternalCarousel) {
                            when {
                                shelfTitle.contains("album") -> if (allAlbumsEp == null) allAlbumsEp = moreEp
                                shelfTitle.contains("single") || epWordRegex.containsMatchIn(shelfTitle) -> if (allSinglesEp == null) allSinglesEp = moreEp
                                shelfTitle.contains("video") -> if (allVideosEp == null) allVideosEp = moreEp
                            }
                        }

                        val contents = carousel.optJSONArray("contents")
                        if (contents != null) {
                            for (i in 0 until contents.length()) {
                                val twoRow = contents.optJSONObject(i)?.optJSONObject("musicTwoRowItemRenderer") ?: continue
                                val title = extractRunsText(twoRow.optJSONObject("title")).trim()
                                val subtitle = extractRunsText(twoRow.optJSONObject("subtitle")).trim()
                                val nav = twoRow.optJSONObject("navigationEndpoint")
                                val browseId = nav?.optJSONObject("browseEndpoint")?.optString("browseId").orEmpty()
                                val videoId = nav?.optJSONObject("watchEndpoint")?.optString("videoId").orEmpty()
                                val thumb = extractBestThumbFromArray(
                                    twoRow.optJSONObject("thumbnailRenderer")
                                        ?.optJSONObject("musicThumbnailRenderer")
                                        ?.optJSONObject("thumbnail")
                                        ?.optJSONArray("thumbnails")
                                )

                                when {
                                    browseId.startsWith("MPREb_") && !isExternalCarousel && title.isNotBlank() && seenAlbums.add(browseId) -> {
                                        val year = Regex("""\b(19|20)\d{2}\b""").find(subtitle)?.value.orEmpty()
                                        val hasWordEp = epWordRegex.containsMatchIn(subtitle)
                                        val isSingleOrEp = shelfTitle.contains("single") ||
                                            epWordRegex.containsMatchIn(shelfTitle) ||
                                            subtitle.contains("Single", ignoreCase = true) ||
                                            hasWordEp
                                        val albumObj = YtAlbumItem(
                                            browseId = browseId,
                                            title = title,
                                            artist = officialName,
                                            year = year,
                                            thumbnailUrl = upgradeArtworkUrl(thumb, 600),
                                            releaseType = if (hasWordEp) "EP" else if (isSingleOrEp) "Single" else "Album"
                                        )
                                        if (isSingleOrEp) singles.add(albumObj) else albums.add(albumObj)
                                    }
                                    videoId.length == 11 && title.isNotBlank() && seenVideos.add(videoId) -> {
                                        val (cTitle, cArtist) = YouTubeMusicService.cleanTrackMetadata(title, officialName)
                                        videos.add(
                                            YtMusicItem(
                                                videoId = videoId,
                                                title = cTitle,
                                                artist = cArtist,
                                                album = "Music Video",
                                                durationSec = 210L,
                                                thumbnailUrl = upgradeArtworkUrl(thumb.ifBlank { "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" }, 600),
                                                viewsText = subtitle,
                                                isVideo = true
                                            )
                                        )
                                    }
                                    browseId.startsWith("UC") && title.isNotBlank() && seenArtists.add(browseId) -> {
                                        relatedArtists.add(
                                            YtArtistItem(
                                                browseId = browseId,
                                                name = title,
                                                subscribersText = subtitle.ifBlank { "Artist" },
                                                thumbnailUrl = upgradeArtworkUrl(thumb, 480, portraitFocus = true)
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val keys = node.keys()
                    while (keys.hasNext()) walkShelves(node.opt(keys.next()))
                }
                is JSONArray -> {
                    for (i in 0 until node.length()) walkShelves(node.opt(i))
                }
            }
        }

        walkShelves(root.optJSONObject("contents"))

        ParsedArtistPageShell(
            details = YtArtistDetails(
                artist = fallbackArtist.copy(
                    name = officialName,
                    subscribersText = subsText.ifBlank { "Official Artist" },
                    thumbnailUrl = avatarUrl
                ),
                topTracks = topTracks,
                allSongs = topTracks,
                albums = albums,
                musicVideos = videos,
                singles = singles,
                relatedArtists = relatedArtists.take(12),
                bannerUrl = bannerUrl,
                description = description,
                monthlyListenersText = monthlyAudience
            ),
            allSongsEndpoint = allSongsEp,
            allAlbumsEndpoint = allAlbumsEp,
            allSinglesEndpoint = allSinglesEp,
            allVideosEndpoint = allVideosEp
        )
    }.getOrNull()

    private fun parseRemixAlbumPage(body: String, fallbackAlbum: YtAlbumItem): YtAlbumDetails? = runCatching {
        val root = JSONObject(body)
        val header = root.optJSONObject("header")
            ?.optJSONObject("musicDetailHeaderRenderer")
            ?: root.optJSONObject("contents")
                ?.optJSONObject("twoColumnBrowseResultsRenderer")
                ?.optJSONArray("tabs")
                ?.optJSONObject(0)
                ?.optJSONObject("tabRenderer")
                ?.optJSONObject("content")
                ?.optJSONObject("sectionListRenderer")
                ?.optJSONArray("contents")
                ?.optJSONObject(0)
                ?.optJSONObject("musicResponsiveHeaderRenderer")

        val headerTitle = extractRunsText(header?.optJSONObject("title")).trim().ifBlank { fallbackAlbum.title }
        val headerDesc = extractRunsText(header?.optJSONObject("description")).trim()
        val headerThumb = extractBestThumbFromArray(
            header?.optJSONObject("thumbnail")
                ?.optJSONObject("croppedSquareThumbnailRenderer")
                ?.optJSONObject("thumbnail")
                ?.optJSONArray("thumbnails")
        ).ifBlank {
            extractBestThumbFromArray(
                header?.optJSONObject("thumbnail")
                    ?.optJSONObject("musicThumbnailRenderer")
                    ?.optJSONObject("thumbnail")
                    ?.optJSONArray("thumbnails")
            )
        }

        val updatedAlbum = fallbackAlbum.copy(
            title = headerTitle,
            thumbnailUrl = upgradeArtworkUrl(headerThumb.ifBlank { fallbackAlbum.thumbnailUrl }, 800)
        )
        val tracks = parseRemixAlbumTracks(body, updatedAlbum)
        YtAlbumDetails(
            album = updatedAlbum.copy(trackCountHint = tracks.size),
            tracks = tracks,
            musicVideos = emptyList(),
            description = headerDesc
        )
    }.getOrNull()

    private fun parseRemixAlbums(body: String, maxItems: Int = 24): List<YtAlbumItem> = runCatching {
        val root = JSONObject(body)
        val out = mutableListOf<YtAlbumItem>()
        val seen = mutableSetOf<String>()
        collectRemixAlbumRenderers(root, out, seen, maxItems)
        out.take(maxItems)
    }.getOrDefault(emptyList())

    private fun parseRemixArtists(body: String): List<YtArtistItem> = runCatching {
        val root = JSONObject(body)
        val out = mutableListOf<YtArtistItem>()
        val seen = mutableSetOf<String>()
        collectRemixArtistRenderers(root, out, seen)
        out.take(14)
    }.getOrDefault(emptyList())

    private fun collectRemixAlbumRenderers(
        node: Any?,
        out: MutableList<YtAlbumItem>,
        seen: MutableSet<String>,
        maxItems: Int = 24
    ) {
        if (out.size >= maxItems || node == null) return
        when (node) {
            is JSONObject -> {
                val item = node.optJSONObject("musicResponsiveListItemRenderer")
                if (item != null) {
                    val nav = item.optJSONObject("navigationEndpoint")?.optJSONObject("browseEndpoint")
                    val browseId = nav?.optString("browseId").orEmpty()
                    if (browseId.startsWith("MPREb_") && seen.add(browseId)) {
                        val cols = item.optJSONArray("flexColumns")
                        val title = extractFlexColText(cols, 0).trim()
                        val subtitle = extractFlexColText(cols, 1).trim()
                        val subParts = subtitle.split("\u2022", "\u00B7").map { it.trim() }.filter { it.isNotBlank() }
                        val year = subParts.lastOrNull { it.matches(Regex("^\\d{4}$")) }.orEmpty()
                        val artist = subParts.firstOrNull {
                            !it.equals("Album", ignoreCase = true) &&
                                !it.equals("EP", ignoreCase = true) &&
                                !it.equals("Single", ignoreCase = true) &&
                                it != year
                        }.orEmpty().ifBlank { "Various Artists" }
                        val thumb = upgradeArtworkUrl(extractRemixThumb(item), 600)
                        if (title.isNotBlank()) {
                            out.add(
                                YtAlbumItem(
                                    browseId = browseId,
                                    title = title,
                                    artist = artist,
                                    year = year,
                                    thumbnailUrl = thumb
                                )
                            )
                        }
                    }
                    return
                }
                val keys = node.keys()
                while (keys.hasNext() && out.size < maxItems) {
                    collectRemixAlbumRenderers(node.opt(keys.next()), out, seen, maxItems)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    if (out.size >= maxItems) break
                    collectRemixAlbumRenderers(node.opt(i), out, seen, maxItems)
                }
            }
        }
    }

    private fun collectRemixArtistRenderers(
        node: Any?,
        out: MutableList<YtArtistItem>,
        seen: MutableSet<String>
    ) {
        if (out.size >= 14 || node == null) return
        when (node) {
            is JSONObject -> {
                // Capture YouTube Music #1 Top Result Artist Card (`musicCardShelfRenderer`)
                val cardShelf = node.optJSONObject("musicCardShelfRenderer")
                if (cardShelf != null) {
                    val titleObj = cardShelf.optJSONObject("title")
                    val browseId = titleObj?.optJSONArray("runs")?.optJSONObject(0)
                        ?.optJSONObject("navigationEndpoint")
                        ?.optJSONObject("browseEndpoint")
                        ?.optString("browseId").orEmpty()
                        .ifBlank {
                            cardShelf.optJSONObject("onTap")
                                ?.optJSONObject("browseEndpoint")
                                ?.optString("browseId").orEmpty()
                        }
                    if (browseId.startsWith("UC") && seen.add(browseId)) {
                        val name = extractRunsText(titleObj).trim()
                        val subtitle = extractRunsText(cardShelf.optJSONObject("subtitle")).trim()
                        val thumb = upgradeArtworkUrl(
                            extractBestThumbFromArray(
                                cardShelf.optJSONObject("thumbnail")
                                    ?.optJSONObject("musicThumbnailRenderer")
                                    ?.optJSONObject("thumbnail")
                                    ?.optJSONArray("thumbnails")
                            ),
                            720,
                            portraitFocus = true
                        )
                        val cleanArtistName = BounzeArtistChannelNormalizer.normalizeArtistName(name)
                        if (cleanArtistName.isNotBlank()) {
                            out.add(
                                YtArtistItem(
                                    browseId = browseId,
                                    name = cleanArtistName,
                                    subscribersText = subtitle.ifBlank { "Official Artist" },
                                    thumbnailUrl = thumb
                                )
                            )
                        }
                    }
                }
                val item = node.optJSONObject("musicResponsiveListItemRenderer")
                if (item != null) {
                    val cols = item.optJSONArray("flexColumns")
                    val browseId = item.optJSONObject("navigationEndpoint")
                        ?.optJSONObject("browseEndpoint")
                        ?.optString("browseId").orEmpty()
                        .ifBlank {
                            cols?.optJSONObject(0)
                                ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                                ?.optJSONObject("text")
                                ?.optJSONArray("runs")
                                ?.optJSONObject(0)
                                ?.optJSONObject("navigationEndpoint")
                                ?.optJSONObject("browseEndpoint")
                                ?.optString("browseId").orEmpty()
                        }
                    if (browseId.startsWith("UC") && seen.add(browseId)) {
                        val name = extractFlexColText(cols, 0).trim()
                        val subtitle = extractFlexColText(cols, 1).trim()
                        val thumb = upgradeArtworkUrl(extractRemixThumb(item), 720, portraitFocus = true)
                        val cleanArtistName = BounzeArtistChannelNormalizer.normalizeArtistName(name)
                        if (cleanArtistName.isNotBlank()) {
                            out.add(
                                YtArtistItem(
                                    browseId = browseId,
                                    name = cleanArtistName,
                                    subscribersText = subtitle.ifBlank { "Artist" },
                                    thumbnailUrl = thumb
                                )
                            )
                        }
                    }
                    return
                }
                val keys = node.keys()
                while (keys.hasNext() && out.size < 14) {
                    collectRemixArtistRenderers(node.opt(keys.next()), out, seen)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    if (out.size >= 14) break
                    collectRemixArtistRenderers(node.opt(i), out, seen)
                }
            }
        }
    }

    private fun parseRemixAlbumTracks(body: String, album: YtAlbumItem): List<YtMusicItem> = runCatching {
        val root = JSONObject(body)
        val out = mutableListOf<YtMusicItem>()
        val seen = mutableSetOf<String>()
        collectAlbumTrackRenderers(root, album, out, seen)
        out
    }.getOrDefault(emptyList())

    private fun collectAlbumTrackRenderers(
        node: Any?,
        album: YtAlbumItem,
        out: MutableList<YtMusicItem>,
        seen: MutableSet<String>
    ) {
        if (out.size >= 400 || node == null) return
        when (node) {
            is JSONObject -> {
                val item = node.optJSONObject("musicResponsiveListItemRenderer")
                if (item != null) {
                    val cols = item.optJSONArray("flexColumns")
                    val vid = item.optJSONObject("playlistItemData")?.optString("videoId").orEmpty()
                        .ifBlank {
                            cols?.optJSONObject(0)
                                ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                                ?.optJSONObject("text")
                                ?.optJSONArray("runs")
                                ?.optJSONObject(0)
                                ?.optJSONObject("navigationEndpoint")
                                ?.optJSONObject("watchEndpoint")
                                ?.optString("videoId").orEmpty()
                        }
                    if (vid.length == 11 && seen.add(vid)) {
                        val mvType = extractWatchMusicVideoType(item)
                        if (mvType.isNotBlank()) {
                            YouTubeStreamVersionRouter.AudioTrackTypeRegistry.record(vid, mvType)
                        }
                        val rawTitle = extractFlexColText(cols, 0).trim()
                        val rawArtist = extractFlexColText(cols, 1).trim().ifBlank { album.artist }
                        val (cTitle, cArtist) = YouTubeMusicService.cleanTrackMetadata(rawTitle, rawArtist)
                        val durText = extractFixedColText(item.optJSONArray("fixedColumns"), 0)
                        val durSec = parseClockToSec(durText)
                        val thumb = upgradeArtworkUrl(
                            extractRemixThumb(item).ifBlank {
                                album.thumbnailUrl.ifBlank { "https://i.ytimg.com/vi/$vid/hqdefault.jpg" }
                            },
                            targetSizePx = 544
                        )
                        if (cTitle.isNotBlank()) {
                            out.add(
                                YtMusicItem(
                                    videoId = vid,
                                    title = cTitle,
                                    artist = cArtist,
                                    album = album.title,
                                    durationSec = durSec,
                                    thumbnailUrl = thumb,
                                    viewsText = album.year,
                                    isVideo = false
                                )
                            )
                        }
                    }
                    return
                }
                val keys = node.keys()
                while (keys.hasNext() && out.size < 400) {
                    collectAlbumTrackRenderers(node.opt(keys.next()), album, out, seen)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    if (out.size >= 400) break
                    collectAlbumTrackRenderers(node.opt(i), album, out, seen)
                }
            }
        }
    }

    private fun extractRunsText(obj: JSONObject?): String {
        if (obj == null) return ""
        val simple = obj.optString("simpleText")
        if (simple.isNotBlank()) return simple
        val runs = obj.optJSONArray("runs") ?: return ""
        return buildString {
            for (i in 0 until runs.length()) {
                append(runs.optJSONObject(i)?.optString("text").orEmpty())
            }
        }
    }

    private fun extractFlexColText(cols: JSONArray?, index: Int): String {
        val runs = cols?.optJSONObject(index)
            ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
            ?.optJSONObject("text")
            ?.optJSONArray("runs") ?: return ""
        return buildString {
            for (i in 0 until runs.length()) {
                append(runs.optJSONObject(i)?.optString("text").orEmpty())
            }
        }
    }

    private fun extractFlexColParts(cols: JSONArray?, index: Int): List<String> {
        val runs = cols?.optJSONObject(index)
            ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
            ?.optJSONObject("text")
            ?.optJSONArray("runs") ?: return emptyList()
        return buildList {
            for (i in 0 until runs.length()) {
                val t = runs.optJSONObject(i)?.optString("text").orEmpty()
                if (t.isNotBlank()) add(t)
            }
        }
    }

    private fun extractFixedColText(cols: JSONArray?, index: Int): String {
        val runs = cols?.optJSONObject(index)
            ?.optJSONObject("musicResponsiveListItemFixedColumnRenderer")
            ?.optJSONObject("text")
            ?.optJSONArray("runs") ?: return ""
        return buildString {
            for (i in 0 until runs.length()) {
                append(runs.optJSONObject(i)?.optString("text").orEmpty())
            }
        }
    }

    private fun extractBestThumbFromArray(arr: JSONArray?): String {
        if (arr == null) return ""
        var best = ""
        var bestW = -1
        for (i in 0 until arr.length()) {
            val t = arr.optJSONObject(i) ?: continue
            val u = t.optString("url")
            val w = t.optInt("width", 0)
            if (u.startsWith("http") && w >= bestW) {
                bestW = w
                best = u
            }
        }
        return best
    }

    private fun extractRemixThumb(item: JSONObject): String =
        extractBestThumbFromArray(
            item.optJSONObject("thumbnail")
                ?.optJSONObject("musicThumbnailRenderer")
                ?.optJSONObject("thumbnail")
                ?.optJSONArray("thumbnails")
        )

    private fun parseClockToSec(text: String): Long {
        val parts = text.trim().split(":").mapNotNull { it.toLongOrNull() }
        return when (parts.size) {
            2 -> parts[0] * 60L + parts[1]
            3 -> parts[0] * 3600L + parts[1] * 60L + parts[2]
            else -> 200L
        }
    }
}

private fun formatCatalogDuration(sec: Long): String {
    if (sec <= 0L) return ""
    val m = sec / 60L
    val s = sec % 60L
    return String.format(Locale.US, "%d:%02d", m, s)
}

/**
 * Neo-Brutalist Long-Press Action Sheet for any online track.
 */
@Composable
fun StreamTrackLongPressSheet(
    track: YtMusicItem,
    onDismiss: () -> Unit,
    onPlayTrack: (YtMusicItem) -> Unit,
    onQueueNext: ((YtMusicItem) -> Unit)? = null,
    onGoToAlbum: (YtMusicItem) -> Unit,
    onGoToArtist: (YtMusicItem) -> Unit,
    onWatchVideo: ((YtMusicItem) -> Unit)? = null
) {
    val tokens = LocalOrngTokens.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB8000000))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .background(tokens.palette.surface)
                .border(2.6.dp, tokens.palette.ink, RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .clickable(enabled = false) {}
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AsyncImage(
                    model = YouTubeCatalogService.upgradeArtworkUrl(track.thumbnailUrl, 360),
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(2.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.palette.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(track.artist.ifBlank { "Artist" })
                            val cleanAlbum = track.album.trim()
                            val isPlaceholderAlbum = cleanAlbum.isBlank() ||
                                cleanAlbum.equals("Official Audio", ignoreCase = true) ||
                                cleanAlbum.equals("Official Music Video", ignoreCase = true) ||
                                cleanAlbum.equals("Music Video", ignoreCase = true) ||
                                cleanAlbum.equals("Top Song", ignoreCase = true) ||
                                cleanAlbum.equals("YouTube Music", ignoreCase = true) ||
                                cleanAlbum.equals("Single", ignoreCase = true) ||
                                cleanAlbum.equals(track.title, ignoreCase = true) ||
                                cleanAlbum.equals(track.artist, ignoreCase = true)
                            if (!isPlaceholderAlbum) {
                                append(" | ")
                                append(cleanAlbum)
                            }
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                        color = tokens.palette.inkMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(tokens.palette.surface2)
                        .border(1.8.dp, tokens.palette.ink, RoundedCornerShape(10.dp))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.palette.ink, modifier = Modifier.size(18.dp))
                }
            }

            Spacer(Modifier.height(2.dp))

            CatalogActionRow(
                icon = Icons.Rounded.PlayArrow,
                label = "PLAY NOW",
                accent = Color(0xFFCCFF00),
                onClick = { onDismiss(); onPlayTrack(track) }
            )
            if (onQueueNext != null) {
                CatalogActionRow(
                    icon = Icons.Rounded.QueueMusic,
                    label = "PLAY NEXT IN QUEUE",
                    accent = Color(0xFF7CD4FF),
                    onClick = { onDismiss(); onQueueNext(track) }
                )
            }
            CatalogActionRow(
                icon = Icons.Rounded.Album,
                label = "GO TO ALBUM",
                accent = Color(0xFFFFD84D),
                onClick = { onDismiss(); onGoToAlbum(track) }
            )
            CatalogActionRow(
                icon = Icons.Rounded.Person,
                label = "GO TO ARTIST (${track.artist.uppercase(Locale.US)})",
                accent = Color(0xFFFF9DE2),
                onClick = { onDismiss(); onGoToArtist(track) }
            )
            if (onWatchVideo != null) {
                CatalogActionRow(
                    icon = Icons.Rounded.OndemandVideo,
                    label = "WATCH MUSIC VIDEO",
                    accent = Color(0xFFC7B8FF),
                    onClick = { onDismiss(); onWatchVideo(track) }
                )
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun CatalogActionRow(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(accent)
            .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(20.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black
            ),
            color = Color(0xFF111111),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(1f).catalogMarquee()
        )
    }
}

/**
 * Full-bleed Neo-Brutalist Album Detail Screen with full bottom clearance above Now Playing bar.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StreamAlbumDetailScreen(
    album: YtAlbumItem,
    onBack: () -> Unit,
    onOpenNowPlaying: () -> Unit = onBack,
    onPlayTrack: (track: YtMusicItem, queue: List<YtMusicItem>) -> Unit,
    onPlayVideo: (YtMusicItem) -> Unit,
    onOpenArtist: (YtArtistItem) -> Unit,
    onLongPressTrack: (YtMusicItem) -> Unit
) {
    BounzePerfectedAlbumDetailScreen(
        album = album,
        onBack = onBack,
        onOpenNowPlaying = onOpenNowPlaying,
        onPlayTrack = onPlayTrack,
        onPlayVideo = onPlayVideo,
        onOpenArtist = onOpenArtist,
        onLongPressTrack = onLongPressTrack
    )
}

/**
 * Full-bleed Neo-Brutalist Artist Detail Screen:
 * Ultra-HD portrait avatar + 1600px full-bleed hero backdrop with clean scrim.
 * Expandable Short Artist Info / Bio card (YouTube Music + Wikipedia fallback).
 * Full-discography tabs: OVERVIEW | ALL SONGS | ALBUMS & SINGLES | VIDEOS.
 * Inline search filter for large catalogs so every song & album is immediately reachable.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StreamArtistDetailScreen(
    artist: YtArtistItem,
    onBack: () -> Unit,
    onPlayTrack: (track: YtMusicItem, queue: List<YtMusicItem>) -> Unit,
    onOpenAlbum: (YtAlbumItem) -> Unit,
    onPlayVideo: (YtMusicItem) -> Unit,
    onLongPressTrack: (YtMusicItem) -> Unit,
    onOpenRelatedArtist: ((YtArtistItem) -> Unit)? = null,
    onOpenNowPlaying: () -> Unit = {}
) {
    BounzePerfectedArtistProfileScreen(
        artist = artist,
        onBack = onBack,
        onPlayTrack = onPlayTrack,
        onOpenAlbum = onOpenAlbum,
        onPlayVideo = onPlayVideo,
        onLongPressTrack = onLongPressTrack,
        onOpenRelatedArtist = onOpenRelatedArtist,
        onOpenNowPlaying = onOpenNowPlaying
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ArtistTrackListRow(
    index: Int,
    track: YtMusicItem,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.palette.surface2)
            .border(1.8.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = String.format(Locale.US, "%02d", index),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black
            ),
            color = tokens.palette.inkMuted
        )
        AsyncImage(
            model = YouTubeCatalogService.upgradeArtworkUrl(track.thumbnailUrl, 280),
            contentDescription = track.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF14151C))
                .border(1.5.dp, tokens.palette.ink, RoundedCornerShape(8.dp))
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black),
                color = tokens.palette.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = buildString {
                    val artistLabel = track.artist.trim().ifBlank { "Artist" }
                    append(artistLabel)
                    val cleanAlbum = track.album.trim()
                    val isPlaceholderAlbum = cleanAlbum.isBlank() ||
                        cleanAlbum.equals("Official Audio", ignoreCase = true) ||
                        cleanAlbum.equals("Official Music Video", ignoreCase = true) ||
                        cleanAlbum.equals("Music Video", ignoreCase = true) ||
                        cleanAlbum.equals("Top Song", ignoreCase = true) ||
                        cleanAlbum.equals("YouTube Music", ignoreCase = true) ||
                        cleanAlbum.equals("Single", ignoreCase = true) ||
                        cleanAlbum.equals(track.title, ignoreCase = true) ||
                        cleanAlbum.equals(artistLabel, ignoreCase = true)
                    if (!isPlaceholderAlbum) {
                        append(" | ")
                        append(cleanAlbum)
                    }
                    val d = formatCatalogDuration(track.durationSec)
                    if (d.isNotBlank()) append(" | $d")
                },
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                color = tokens.palette.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            Icons.Rounded.MoreVert,
            contentDescription = "Options",
            tint = tokens.palette.ink,
            modifier = Modifier
                .size(20.dp)
                .clickable(onClick = onLongClick)
        )
    }
}

@Composable
private fun CatalogAlbumGridCard(
    album: YtAlbumItem,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val coverUrl = remember(album.thumbnailUrl) {
        YouTubeCatalogService.upgradeArtworkUrl(album.thumbnailUrl, 500)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.palette.surface2)
            .border(2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AsyncImage(
            model = coverUrl,
            contentDescription = album.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF14151C))
                .border(1.5.dp, tokens.palette.ink, RoundedCornerShape(8.dp))
        )
        Text(
            text = album.title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
            color = tokens.palette.ink,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = buildString {
                append(album.releaseType.uppercase(Locale.US))
                if (album.year.isNotBlank()) append(" | ${album.year}")
            },
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.5.sp),
            color = tokens.palette.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CatalogAlbumCard(
    album: YtAlbumItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.width(150.dp)
) {
    val tokens = LocalOrngTokens.current
    val coverUrl = remember(album.thumbnailUrl) {
        YouTubeCatalogService.upgradeArtworkUrl(album.thumbnailUrl, 500)
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.palette.surface2)
            .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AsyncImage(
            model = coverUrl,
            contentDescription = album.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(9.dp))
                .background(Color(0xFF14151C))
                .border(1.6.dp, tokens.palette.ink, RoundedCornerShape(9.dp))
        )
        Text(
            text = album.title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
            color = tokens.palette.ink,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = if (album.year.isNotBlank()) "${album.releaseType} | ${album.year}" else album.artist.ifBlank { album.releaseType },
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.5.sp),
            color = tokens.palette.inkMuted,
            minLines = 1,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CatalogArtistChipCard(
    artist: YtArtistItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.width(126.dp)
) {
    val tokens = LocalOrngTokens.current
    val avatarUrl = remember(artist.thumbnailUrl) {
        YouTubeCatalogService.upgradeArtworkUrl(artist.thumbnailUrl, 480, portraitFocus = true)
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.palette.surface2)
            .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .widthIn(min = 68.dp, max = 104.dp)
                .fillMaxWidth(0.68f)
                .aspectRatio(1f)
                .clip(CircleShape)
                .background(Color(0xFF14151C))
                .border(2.2.dp, tokens.palette.ink, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (avatarUrl.isNotBlank()) {
                AsyncImage(
                    model = avatarUrl,
                    contentDescription = artist.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(Icons.Rounded.Person, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(30.dp))
            }
        }
        Text(
            text = artist.name,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
            color = tokens.palette.ink,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = "ARTIST",
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 8.5.sp,
                letterSpacing = 0.8.sp
            ),
            color = tokens.palette.inkMuted,
            maxLines = 1
        )
    }
}

@Composable
fun CatalogVideoCard(
    video: YtMusicItem,
    onClick: () -> Unit,
    badgeText: String = ""
) {
    val tokens = LocalOrngTokens.current
    val thumbUrl = remember(video.thumbnailUrl) {
        YouTubeCatalogService.upgradeArtworkUrl(video.thumbnailUrl, 544)
    }
    val badgeBg = when (badgeText.uppercase(Locale.US)) {
        "OFFICIAL MV" -> Color(0xFFCCFF00)
        "PERFORMANCE" -> Color(0xFFFF9DE2)
        "VISUALIZER" -> Color(0xFF7CD4FF)
        else -> Color(0xFFFFD84D)
    }
    Column(
        modifier = Modifier
            .width(196.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF141620))
            .border(2.dp, tokens.palette.ink, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF0A0B10))
        ) {
            AsyncImage(
                model = thumbUrl,
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (badgeText.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeBg)
                        .border(1.4.dp, Color(0xFF111111), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 8.sp
                        ),
                        color = Color(0xFF111111)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xE6111111))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = formatCatalogDuration(video.durationSec).ifBlank { "VIDEO" },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.sp
                    ),
                    color = Color(0xFFCCFF00)
                )
            }
        }
        Text(
            text = video.title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
            color = Color.White,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = video.artist,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.5.sp),
            color = Color(0xFFCBD5E1),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
internal fun CatalogAnimatedCanvasVideoLayer(
    streamUrl: String,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var isFirstFrameReady by remember(streamUrl) { mutableStateOf(false) }
    val alpha by animateFloatAsState(
        targetValue = if (isFirstFrameReady) 1f else 0f,
        animationSpec = tween(durationMillis = 550),
        label = "catalog_canvas_alpha"
    )
    val exoPlayer = remember(streamUrl) {
        ExoPlayer.Builder(context)
            .setAudioAttributes(androidx.media3.common.AudioAttributes.DEFAULT, false)
            .build()
            .apply {
                volume = 0f
                trackSelectionParameters = trackSelectionParameters
                    .buildUpon()
                    .setTrackTypeDisabled(androidx.media3.common.C.TRACK_TYPE_AUDIO, true)
                    .build()
                repeatMode = Player.REPEAT_MODE_ALL
                playWhenReady = true
                setMediaItem(MediaItem.fromUri(streamUrl))
                prepare()
            }
    }
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                isFirstFrameReady = true
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            runCatching { exoPlayer.release() }
        }
    }
    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                setKeepContentOnPlayerReset(true)
                player = exoPlayer
            }
        },
        update = { pv ->
            if (pv.player !== exoPlayer) {
                pv.player = exoPlayer
            }
        },
        modifier = modifier.graphicsLayer { this.alpha = alpha }
    )
}

private fun bounzeFormatCleanBio(raw: String, expanded: Boolean): String {
    val clean = raw
        .replace("\u2014", ", ")
        .replace("\u2013", ", ")
        .replace(Regex("<[^>]+>"), " ")
        .replace(Regex("\\[\\d+]"), "")
        .replace(Regex("\\s+"), " ")
        .trim()
    if (expanded || clean.length <= 185) return clean
    val boundaryWindow = clean.substring(0, 195.coerceAtMost(clean.length))
    val lastSentenceEnd = maxOf(
        boundaryWindow.lastIndexOf(". "),
        boundaryWindow.lastIndexOf("! "),
        boundaryWindow.lastIndexOf("? ")
    )
    if (lastSentenceEnd >= 70) {
        return boundaryWindow.substring(0, lastSentenceEnd + 1).trim()
    }
    val lastSpace = boundaryWindow.lastIndexOf(' ')
    return if (lastSpace >= 60) {
        boundaryWindow.substring(0, lastSpace).trimEnd(',', ';', ':') + "."
    } else {
        boundaryWindow.trim()
    }
}
