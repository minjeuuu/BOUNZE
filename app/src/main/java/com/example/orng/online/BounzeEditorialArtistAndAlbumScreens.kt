package com.example.orng.online

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

@Immutable
private data class EditorialBackdropPalette(
    val canvas: Color,
    val deepTint: Color,
    val midGlow: Color,
    val accent: Color
)

private object EditorialColorExtractor {

    private val cache = ConcurrentHashMap<String, EditorialBackdropPalette>()

    fun fallback(seed: String): EditorialBackdropPalette {
        val presets = listOf(
            EditorialBackdropPalette(Color(0xFF0C0E13), Color(0xFF151C26), Color(0xFF233246), Color(0xFFFA2D48)),
            EditorialBackdropPalette(Color(0xFF0E0C12), Color(0xFF1E1728), Color(0xFF342648), Color(0xFFFF4F79)),
            EditorialBackdropPalette(Color(0xFF0B1012), Color(0xFF122329), Color(0xFF1E3C46), Color(0xFF66E6FF)),
            EditorialBackdropPalette(Color(0xFF110D0C), Color(0xFF261A16), Color(0xFF422C24), Color(0xFFFF9F43))
        )
        return presets[abs(seed.hashCode()) % presets.size]
    }

    suspend fun extract(imageUrl: String, seed: String): EditorialBackdropPalette {
        val clean = imageUrl.trim()
        if (!clean.startsWith("http")) return fallback(seed)
        cache[clean]?.let { return it }

        val computed = withContext(Dispatchers.IO) {
            runCatching {
                var conn: HttpURLConnection? = null
                val bmp = try {
                    conn = (URL(clean).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 4500
                        readTimeout = 5000
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "Bounze/3.5 (Android)")
                    }
                    if (conn.responseCode in 200..299) {
                        val opts = BitmapFactory.Options().apply {
                            inSampleSize = 8
                            inPreferredConfig = Bitmap.Config.RGB_565
                        }
                        conn.inputStream.use { BitmapFactory.decodeStream(it, null, opts) }
                    } else null
                } finally {
                    conn?.disconnect()
                }
                if (bmp == null) return@runCatching null
                try {
                    computeFromBitmap(bmp, seed)
                } finally {
                    bmp.recycle()
                }
            }.getOrNull()
        }

        val res = computed ?: fallback(seed)
        if (cache.size > 120) {
            cache.keys.take(30).forEach { cache.remove(it) }
        }
        cache[clean] = res
        return res
    }

    private fun computeFromBitmap(bmp: Bitmap, seed: String): EditorialBackdropPalette {
        val w = bmp.width.coerceAtLeast(1)
        val h = bmp.height.coerceAtLeast(1)
        val sx = (w / 14).coerceAtLeast(1)
        val sy = (h / 14).coerceAtLeast(1)

        var sumR = 0L
        var sumG = 0L
        var sumB = 0L
        var cnt = 0L
        var bestScore = -1f
        var bestR = 250
        var bestG = 45
        var bestB = 72
        val hsv = FloatArray(3)

        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val px = bmp.getPixel(x, y)
                val r = android.graphics.Color.red(px)
                val g = android.graphics.Color.green(px)
                val b = android.graphics.Color.blue(px)
                sumR += r
                sumG += g
                sumB += b
                cnt++
                android.graphics.Color.RGBToHSV(r, g, b, hsv)
                if (hsv[1] > 0.24f && hsv[2] in 0.30f..0.95f) {
                    val sc = hsv[1] * (1f - abs(hsv[2] - 0.65f))
                    if (sc > bestScore) {
                        bestScore = sc
                        bestR = r
                        bestG = g
                        bestB = b
                    }
                }
                x += sx
            }
            y += sy
        }
        if (cnt == 0L) return fallback(seed)
        val avgR = (sumR / cnt).toInt()
        val avgG = (sumG / cnt).toInt()
        val avgB = (sumB / cnt).toInt()

        val baseHsv = FloatArray(3)
        android.graphics.Color.RGBToHSV(
            if (bestScore > 0.20f) (avgR * 0.55f + bestR * 0.45f).toInt() else avgR,
            if (bestScore > 0.20f) (avgG * 0.55f + bestG * 0.45f).toInt() else avgG,
            if (bestScore > 0.20f) (avgB * 0.55f + bestB * 0.45f).toInt() else avgB,
            baseHsv
        )
        val canvas = Color(android.graphics.Color.HSVToColor(floatArrayOf(baseHsv[0], (baseHsv[1] * 0.42f).coerceIn(0.08f, 0.32f), 0.08f)))
        val deep = Color(android.graphics.Color.HSVToColor(floatArrayOf(baseHsv[0], (baseHsv[1] * 0.65f).coerceIn(0.14f, 0.54f), 0.16f)))
        val mid = Color(android.graphics.Color.HSVToColor(floatArrayOf(baseHsv[0], (baseHsv[1] * 0.72f).coerceIn(0.18f, 0.64f), 0.30f)))

        val accHsv = FloatArray(3)
        android.graphics.Color.RGBToHSV(bestR, bestG, bestB, accHsv)
        val accent = if (bestScore > 0.20f) {
            Color(android.graphics.Color.HSVToColor(floatArrayOf(accHsv[0], accHsv[1].coerceIn(0.55f, 0.90f), accHsv[2].coerceIn(0.80f, 0.98f))))
        } else {
            Color(0xFFFA2D48)
        }
        return EditorialBackdropPalette(canvas, deep, mid, accent)
    }
}

@Composable
private fun rememberEditorialBackdrop(imageUrl: String, seed: String): EditorialBackdropPalette {
    val initial = remember(seed) { EditorialColorExtractor.fallback(seed) }
    val state by produceState(initialValue = initial, key1 = imageUrl, key2 = seed) {
        value = EditorialColorExtractor.extract(imageUrl, seed)
    }
    return state
}

private fun ensureUncroppedLogoUrl(raw: String): String {
    val clean = raw.trim().replace("http://", "https://")
    if (clean.isBlank()) return ""
    return if (clean.contains("mzstatic.com", ignoreCase = true)) {
        clean.replace(Regex("/\\d+x\\d+[^/]*$"), "/1200x1200bb.png")
    } else {
        clean
    }
}

private fun formatDurationSec(sec: Long): String {
    if (sec <= 0L) return ""
    val m = sec / 60L
    val s = sec % 60L
    return if (s < 10L) "$m:0$s" else "$m:$s"
}

private fun formatTotalRuntime(tracks: List<YtMusicItem>): String {
    val totalSec = tracks.sumOf { it.durationSec.coerceAtLeast(0L) }
    if (totalSec <= 0L) return ""
    val mins = (totalSec / 60L).coerceAtLeast(1L)
    return if (mins >= 60L) {
        val h = mins / 60L
        val rem = mins % 60L
        if (rem > 0L) "$h hr $rem min" else "$h hr"
    } else {
        "$mins min"
    }
}

@Composable
private fun UncroppedArtistWordmark(
    logoUrl: String,
    isWikimediaTint: Boolean,
    artistName: String,
    isTablet: Boolean,
    modifier: Modifier = Modifier
) {
    val safeUrl = remember(logoUrl) { ensureUncroppedLogoUrl(logoUrl) }
    if (safeUrl.isNotBlank()) {
        // Generous 4-sided safe zone with zero clipping and pure ContentScale.Fit
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 14.dp)
        ) {
            AsyncImage(
                model = safeUrl,
                contentDescription = artistName,
                contentScale = ContentScale.Fit,
                alignment = Alignment.Center,
                colorFilter = if (isWikimediaTint) ColorFilter.tint(Color.White) else null,
                modifier = Modifier
                    .fillMaxWidth(if (isTablet) 0.58f else 0.84f)
                    .heightIn(min = 52.dp, max = if (isTablet) 114.dp else 94.dp)
            )
        }
    } else {
        Text(
            text = artistName,
            color = Color(0xFFFAF9F6),
            fontSize = if (isTablet) 46.sp else 36.sp,
            lineHeight = if (isTablet) 50.sp else 40.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun EditorialArtThumb(
    primaryUrl: String,
    fallbackUrl: String,
    size: Dp,
    cornerRadius: Dp = 10.dp,
    modifier: Modifier = Modifier
) {
    val resolved = primaryUrl.trim().takeIf { it.startsWith("http") }
        ?: fallbackUrl.trim().takeIf { it.startsWith("http") }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color(0xFF1D202A))
    ) {
        if (resolved != null) {
            AsyncImage(
                model = resolved,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.45f),
                modifier = Modifier.size(size * 0.44f)
            )
        }
    }
}

@Composable
private fun FrostedCircleIconButton(
    onClick: () -> Unit,
    bgColor: Color = Color(0x8A12141B),
    content: @Composable () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(bgColor)
            .border(0.8.dp, Color.White.copy(alpha = 0.16f), CircleShape)
            .clickable(onClick = onClick)
    ) {
        content()
    }
}

@Composable
private fun EditorialSectionHeader(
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
            Text(
                text = title,
                color = Color(0xFFFAF9F6),
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp
            )
            if (onAction != null) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.52f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Text(
                text = actionLabel,
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun EditorialReleaseCard(
    album: YtAlbumItem,
    fallbackArt: String,
    width: Dp = 158.dp,
    onClick: () -> Unit
) {
    val artUrl = remember(album.thumbnailUrl, fallbackArt) {
        val raw = album.thumbnailUrl.ifBlank { fallbackArt }
        if (raw.startsWith("http")) YouTubeCatalogService.upgradeArtworkUrl(raw, 600) else ""
    }
    Column(
        modifier = Modifier
            .width(width)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .shadow(10.dp, RoundedCornerShape(12.dp), ambientColor = Color.Black, spotColor = Color.Black)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF1A1D26))
        ) {
            if (artUrl.isNotBlank()) {
                AsyncImage(
                    model = artUrl,
                    contentDescription = album.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.40f),
                    modifier = Modifier.size(40.dp).align(Alignment.Center)
                )
            }
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text = album.title,
            color = Color(0xFFFAF9F6),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        val meta = listOf(album.releaseType.takeIf { it.isNotBlank() }, album.year.takeIf { it.isNotBlank() })
            .filterNotNull()
            .joinToString(" \u2022 ")
        if (meta.isNotBlank()) {
            Text(
                text = meta,
                color = Color.White.copy(alpha = 0.56f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EditorialTrackRow(
    track: YtMusicItem,
    fallbackArt: String,
    indexNumber: Int? = null,
    showArtwork: Boolean = true,
    secondaryText: String? = null,
    onPlay: () -> Unit,
    onMore: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onPlay)
                .padding(horizontal = 20.dp, vertical = 9.dp)
        ) {
            if (indexNumber != null) {
                Text(
                    text = indexNumber.toString(),
                    color = Color.White.copy(alpha = 0.48f),
                    fontSize = 14.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(24.dp)
                )
            }
            if (showArtwork) {
                EditorialArtThumb(
                    primaryUrl = track.thumbnailUrl,
                    fallbackUrl = fallbackArt,
                    size = 50.dp,
                    cornerRadius = 8.dp
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = track.title,
                    color = Color(0xFFFAF9F6),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val sub = secondaryText ?: track.album.takeIf {
                    it.isNotBlank() && !it.equals("YouTube Music", ignoreCase = true)
                } ?: track.artist
                if (sub.isNotBlank()) {
                    Text(
                        text = sub,
                        color = Color.White.copy(alpha = 0.58f),
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            val durStr = formatDurationSec(track.durationSec)
            if (durStr.isNotBlank()) {
                Text(
                    text = durStr,
                    color = Color.White.copy(alpha = 0.48f),
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onMore)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Track options",
                    tint = Color.White.copy(alpha = 0.62f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        HorizontalDivider(
            color = Color.White.copy(alpha = 0.08f),
            thickness = 0.6.dp,
            modifier = Modifier.padding(start = if (showArtwork) 82.dp else 56.dp, end = 20.dp)
        )
    }
}

@Composable
fun BounzePerfectedArtistProfileScreen(
    artist: YtArtistItem,
    onBack: () -> Unit,
    onPlayTrack: (track: YtMusicItem, queue: List<YtMusicItem>) -> Unit,
    onOpenAlbum: (YtAlbumItem) -> Unit,
    onPlayVideo: (YtMusicItem) -> Unit,
    onLongPressTrack: (YtMusicItem) -> Unit,
    onOpenRelatedArtist: ((YtArtistItem) -> Unit)? = null,
    onOpenNowPlaying: () -> Unit = {}
) {
    val ctx = LocalContext.current
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val isTablet = screenWidthDp >= 720

    var currentArtist by remember(artist.browseId, artist.name) { mutableStateOf(artist) }
    var details by remember(currentArtist.browseId, currentArtist.name) { mutableStateOf<YtArtistDetails?>(null) }
    var loading by remember(currentArtist.browseId, currentArtist.name) { mutableStateOf(true) }
    var activeTab by remember(currentArtist.browseId, currentArtist.name) { mutableStateOf("OVERVIEW") }
    var bioExpanded by remember(currentArtist.browseId, currentArtist.name) { mutableStateOf(false) }
    var catalogFilter by remember(currentArtist.browseId, currentArtist.name) { mutableStateOf("") }
    var visualIdentity by remember(currentArtist.name) { mutableStateOf(BounzeRichMetadataAndArtEngine.ArtistVisualIdentity()) }
    var setlists by remember(currentArtist.name) { mutableStateOf<List<ConcertSetlistRecord>>(emptyList()) }

    val followPrefs = remember(ctx) { ctx.getSharedPreferences("bounze_followed_artists", Context.MODE_PRIVATE) }
    val followKey = remember(currentArtist.browseId, currentArtist.name) {
        currentArtist.browseId.takeIf { it.isNotBlank() } ?: currentArtist.name.lowercase(Locale.US)
    }
    var isFollowed by remember(followKey) { mutableStateOf(followPrefs.getBoolean(followKey, false)) }

    LaunchedEffect(currentArtist.browseId, currentArtist.name) {
        loading = true
        details = YouTubeCatalogService.fetchArtistDetails(currentArtist)
        loading = false
    }

    LaunchedEffect(currentArtist.name, details?.albums?.firstOrNull()?.title, details?.topTracks?.size) {
        val topAlb = details?.albums?.firstOrNull()?.title
            ?: details?.singles?.firstOrNull()?.title
            ?: ""
        val seeds = buildSet {
            details?.albums.orEmpty().forEach { add(it.title) }
            details?.singles.orEmpty().forEach { add(it.title) }
            details?.topTracks.orEmpty().take(12).forEach { add(it.title) }
        }
        visualIdentity = runCatching {
            BounzeRichMetadataAndArtEngine.fetchArtistVisualIdentity(
                artistName = currentArtist.name,
                topAlbumTitle = topAlb,
                seedReleaseTitles = seeds
            )
        }.getOrDefault(BounzeRichMetadataAndArtEngine.ArtistVisualIdentity())
        setlists = runCatching {
            BounzeRichMetadataAndArtEngine.fetchArtistConcertSetlists(
                artistName = currentArtist.name,
                fallbackSongs = details?.topTracks?.map { it.title }.orEmpty()
            )
        }.getOrDefault(emptyList())
    }

    val resolvedArtist = details?.artist ?: currentArtist
    val officialBrandingLogo by produceState<String?>(initialValue = null, key1 = resolvedArtist.name) {
        value = runCatching {
            BounzeArtistLogoAndDossierEngine.resolveArtistBranding(resolvedArtist.name).officialLogoUrl
        }.getOrNull()
    }

    val avatarUrl = remember(resolvedArtist.thumbnailUrl) {
        YouTubeCatalogService.upgradeArtworkUrl(resolvedArtist.thumbnailUrl, 1080, portraitFocus = true)
    }
    val heroBannerUrl = remember(details?.bannerUrl, avatarUrl) {
        YouTubeCatalogService.upgradeArtworkUrl(
            details?.bannerUrl?.takeIf { it.isNotBlank() } ?: avatarUrl,
            targetSizePx = 1600,
            portraitFocus = true
        )
    }
    val palette = rememberEditorialBackdrop(heroBannerUrl.ifBlank { avatarUrl }, resolvedArtist.name)

    if (loading && details == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.canvas)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(16.dp)
            ) {
                FrostedCircleIconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
            }
            BounzeMascotLoader(
                label = "LOADING ARTIST",
                subLabel = currentArtist.name,
                modifier = Modifier.align(Alignment.Center)
            )
            CatalogFloatingNowPlayingBar(
                onDismissParentAndOpenPlayer = onOpenNowPlaying,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = navBarBottom)
                    .widthIn(max = 720.dp)
            )
        }
        return
    }

    val data = details
    val topTracks = data?.topTracks.orEmpty()
    val archivalReleases = data?.archivalAndUnreleased.orEmpty()
    val unreleasedTracks = data?.unreleasedTracks.orEmpty()
    val allSongs = remember(data?.allSongs, topTracks, unreleasedTracks) {
        val base = data?.allSongs?.takeIf { it.isNotEmpty() } ?: topTracks
        (base + unreleasedTracks).distinctBy { it.videoId }
    }
    val allAlbumsRaw = remember(data?.albums, archivalReleases) {
        (data?.albums.orEmpty() + archivalReleases.filterNot { it.releaseType.equals("Single", ignoreCase = true) })
            .distinctBy { it.browseId }
            .sortedByDescending { it.year.take(4).toIntOrNull() ?: 0 }
    }
    val studioAlbums = remember(allAlbumsRaw) {
        allAlbumsRaw.filterNot { it.releaseType.equals("EP", ignoreCase = true) }
    }
    val epsList = remember(allAlbumsRaw) {
        allAlbumsRaw.filter { it.releaseType.equals("EP", ignoreCase = true) }
    }
    val singles = remember(data?.singles, archivalReleases) {
        (data?.singles.orEmpty() + archivalReleases.filter { it.releaseType.equals("Single", ignoreCase = true) })
            .distinctBy { it.browseId }
            .sortedByDescending { it.year.take(4).toIntOrNull() ?: 0 }
    }
    val allReleases = remember(studioAlbums, epsList, singles) {
        (studioAlbums + epsList + singles)
            .distinctBy { it.browseId }
            .sortedByDescending { it.year.take(4).toIntOrNull() ?: 0 }
    }
    val latestRelease = remember(allReleases) { allReleases.firstOrNull() }
    val videos = remember(data?.musicVideos, resolvedArtist.name) {
        OfficialVideoFilter.filterOfficialVideos(
            items = data?.musicVideos.orEmpty(),
            expectedArtist = resolvedArtist.name
        )
    }
    val related = data?.relatedArtists.orEmpty()
    val bioText = data?.description.orEmpty().trim()

    val effectiveLogoUrl = visualIdentity.clearLogoUrl.takeIf { it.isNotBlank() } ?: officialBrandingLogo.orEmpty()
    val isWikiLogo = visualIdentity.clearLogoUrl.isNotBlank() && visualIdentity.clearLogoIsWikimedia

    val filterNorm = catalogFilter.trim().lowercase(Locale.US)
    val filteredSongs = remember(allSongs, filterNorm) {
        if (filterNorm.isBlank()) allSongs
        else allSongs.filter {
            it.title.lowercase(Locale.US).contains(filterNorm) ||
                it.album.lowercase(Locale.US).contains(filterNorm)
        }
    }
    val filteredReleases = remember(allReleases, filterNorm) {
        if (filterNorm.isBlank()) allReleases
        else allReleases.filter {
            it.title.lowercase(Locale.US).contains(filterNorm) ||
                it.year.contains(filterNorm) ||
                it.releaseType.lowercase(Locale.US).contains(filterNorm)
        }
    }

    val listState = rememberLazyListState()
    val headerCollapsed by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 380
        }
    }

    val heroHeight = if (isTablet) 480.dp else 448.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = navBarBottom + 148.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // 1. FULL-BLEED EDGE-TO-EDGE HERO (zero seam, zero MOTION ART, zero cropped logo)
            item(key = "artist_hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(heroHeight)
                        .background(palette.canvas)
                ) {
                    if (heroBannerUrl.isNotBlank()) {
                        AsyncImage(
                            model = heroBannerUrl,
                            contentDescription = resolvedArtist.name,
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.verticalGradient(listOf(palette.midGlow, palette.deepTint, palette.canvas)))
                        )
                    }

                    // Top protective status-bar scrim
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(statusTop + 88.dp)
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color(0xAA000000),
                                    0.6f to Color(0x44000000),
                                    1.0f to Color.Transparent
                                )
                            )
                    )

                    // Seamless 6-stop bottom atmospheric melt straight into palette.canvas (eliminates bottom seam)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(0.68f)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    0.00f to Color.Transparent,
                                    0.32f to palette.canvas.copy(alpha = 0.28f),
                                    0.58f to palette.canvas.copy(alpha = 0.70f),
                                    0.80f to palette.canvas.copy(alpha = 0.94f),
                                    0.94f to palette.canvas,
                                    1.00f to palette.canvas
                                )
                            )
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(bottom = 14.dp)
                    ) {
                        UncroppedArtistWordmark(
                            logoUrl = effectiveLogoUrl,
                            isWikimediaTint = isWikiLogo,
                            artistName = resolvedArtist.name,
                            isTablet = isTablet
                        )

                        val audienceSub = buildList {
                            data?.monthlyListenersText?.takeIf { it.isNotBlank() }?.let { add(it) }
                            if (allSongs.isNotEmpty()) add("${allSongs.size} songs")
                            if (allReleases.isNotEmpty()) add("${allReleases.size} releases")
                        }.joinToString(" \u2022 ")
                        if (audienceSub.isNotBlank()) {
                            Text(
                                text = audienceSub,
                                color = Color.White.copy(alpha = 0.66f),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                        }

                        // Clean Apple Music style Play & Shuffle pills
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 520.dp)
                                .padding(horizontal = 20.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.accent)
                                    .clickable(enabled = allSongs.isNotEmpty()) {
                                        allSongs.firstOrNull()?.let { onPlayTrack(it, allSongs) }
                                    }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Play",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "Play",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.13f))
                                    .clickable(enabled = allSongs.isNotEmpty()) {
                                        val shuffled = allSongs.shuffled()
                                        shuffled.firstOrNull()?.let { onPlayTrack(it, shuffled) }
                                    }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shuffle,
                                    contentDescription = "Shuffle",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Shuffle",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 2. SLEEK SEGMENTED TAB BAR
            item(key = "artist_tabs") {
                val tabs = buildList {
                    add("OVERVIEW" to "Overview")
                    add("SONGS" to "Songs (${allSongs.size})")
                    add("DISCOGRAPHY" to "Discography (${allReleases.size})")
                    if (videos.isNotEmpty()) add("VIDEOS" to "Videos (${videos.size})")
                    if (setlists.isNotEmpty()) add("SETLISTS" to "Setlists")
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(tabs) { (id, label) ->
                        val selected = activeTab == id
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) Color(0xFFFAF9F6) else Color.White.copy(alpha = 0.09f))
                                .clickable { activeTab = id }
                                .padding(horizontal = 15.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = label,
                                color = if (selected) Color(0xFF101116) else Color.White.copy(alpha = 0.78f),
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            when (activeTab) {
                "OVERVIEW" -> {
                    // LATEST RELEASE SPOTLIGHT
                    if (latestRelease != null) {
                        item(key = "latest_release") {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(alpha = 0.06f))
                                    .clickable { onOpenAlbum(latestRelease) }
                                    .padding(12.dp)
                            ) {
                                EditorialArtThumb(
                                    primaryUrl = YouTubeCatalogService.upgradeArtworkUrl(latestRelease.thumbnailUrl, 600),
                                    fallbackUrl = avatarUrl,
                                    size = 86.dp,
                                    cornerRadius = 10.dp
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = "LATEST RELEASE",
                                        color = palette.accent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    )
                                    Text(
                                        text = latestRelease.title,
                                        color = Color(0xFFFAF9F6),
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val sub = listOfNotNull(
                                        latestRelease.releaseType.takeIf { it.isNotBlank() },
                                        latestRelease.year.takeIf { it.isNotBlank() },
                                        latestRelease.trackCountHint.takeIf { it > 1 }?.let { "$it songs" }
                                    ).joinToString(" \u2022 ")
                                    if (sub.isNotBlank()) {
                                        Text(
                                            text = sub,
                                            color = Color.White.copy(alpha = 0.58f),
                                            fontSize = 12.5.sp
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.45f)
                                )
                            }
                        }
                    }

                    // TOP SONGS
                    if (topTracks.isNotEmpty()) {
                        item(key = "top_songs_hdr") {
                            Spacer(modifier = Modifier.height(24.dp))
                            EditorialSectionHeader(
                                title = "Top Songs",
                                actionLabel = if (allSongs.size > 6) "See All" else null,
                                onAction = if (allSongs.size > 6) { { activeTab = "SONGS" } } else null
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        itemsIndexed(topTracks.take(6), key = { idx, t -> "top_${idx}_${t.videoId}" }) { _, tr ->
                            EditorialTrackRow(
                                track = tr,
                                fallbackArt = avatarUrl,
                                onPlay = { onPlayTrack(tr, allSongs) },
                                onMore = { onLongPressTrack(tr) }
                            )
                        }
                    }

                    // ALBUMS CAROUSEL
                    if (studioAlbums.isNotEmpty()) {
                        item(key = "albums_sec") {
                            Spacer(modifier = Modifier.height(26.dp))
                            EditorialSectionHeader(
                                title = "Albums",
                                actionLabel = if (studioAlbums.size > 4) "See All" else null,
                                onAction = { activeTab = "DISCOGRAPHY" }
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(studioAlbums, key = { "alb_${it.browseId}" }) { alb ->
                                    EditorialReleaseCard(alb, avatarUrl) { onOpenAlbum(alb) }
                                }
                            }
                        }
                    }

                    // EPs CAROUSEL
                    if (epsList.isNotEmpty()) {
                        item(key = "eps_sec") {
                            Spacer(modifier = Modifier.height(26.dp))
                            EditorialSectionHeader(
                                title = "EPs",
                                actionLabel = if (epsList.size > 4) "See All" else null,
                                onAction = { activeTab = "DISCOGRAPHY" }
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(epsList, key = { "ep_${it.browseId}" }) { ep ->
                                    EditorialReleaseCard(ep, avatarUrl) { onOpenAlbum(ep) }
                                }
                            }
                        }
                    }

                    // SINGLES CAROUSEL
                    if (singles.isNotEmpty()) {
                        item(key = "singles_sec") {
                            Spacer(modifier = Modifier.height(26.dp))
                            EditorialSectionHeader(
                                title = "Singles",
                                actionLabel = if (singles.size > 4) "See All" else null,
                                onAction = { activeTab = "DISCOGRAPHY" }
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(singles, key = { "sng_${it.browseId}" }) { sng ->
                                    EditorialReleaseCard(sng, avatarUrl) { onOpenAlbum(sng) }
                                }
                            }
                        }
                    }

                    // MUSIC VIDEOS CAROUSEL
                    if (videos.isNotEmpty()) {
                        item(key = "videos_sec") {
                            Spacer(modifier = Modifier.height(26.dp))
                            EditorialSectionHeader(
                                title = "Music Videos",
                                actionLabel = if (videos.size > 3) "See All" else null,
                                onAction = { activeTab = "VIDEOS" }
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(videos.take(10), key = { "vid_${it.videoId}" }) { vid ->
                                    Column(
                                        modifier = Modifier
                                            .width(232.dp)
                                            .clickable { onPlayVideo(vid) }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(16f / 9f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color(0xFF1A1D26))
                                        ) {
                                            AsyncImage(
                                                model = vid.thumbnailUrl.ifBlank { avatarUrl },
                                                contentDescription = vid.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .padding(8.dp)
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xB80B0C10))
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PlayArrow,
                                                    contentDescription = "Play video",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(7.dp))
                                        Text(
                                            text = vid.title,
                                            color = Color(0xFFFAF9F6),
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // UNRELEASED, DEMOS & REGIONAL TRACKS (clean rows with automatic artwork fallback)
                    if (unreleasedTracks.isNotEmpty()) {
                        item(key = "vault_hdr") {
                            Spacer(modifier = Modifier.height(26.dp))
                            EditorialSectionHeader(title = "Rare & Regional Tracks")
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        itemsIndexed(unreleasedTracks.take(8), key = { idx, t -> "vault_${idx}_${t.videoId}" }) { _, tr ->
                            EditorialTrackRow(
                                track = tr,
                                fallbackArt = avatarUrl,
                                onPlay = { onPlayTrack(tr, unreleasedTracks) },
                                onMore = { onLongPressTrack(tr) }
                            )
                        }
                    }

                    // SIMILAR ARTISTS
                    if (related.isNotEmpty()) {
                        item(key = "related_sec") {
                            Spacer(modifier = Modifier.height(26.dp))
                            EditorialSectionHeader(title = "Similar Artists")
                            Spacer(modifier = Modifier.height(12.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                items(related.take(12), key = { "rel_${it.browseId}_${it.name}" }) { rel ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(96.dp)
                                            .clickable {
                                                if (onOpenRelatedArtist != null) onOpenRelatedArtist(rel)
                                                else currentArtist = rel
                                            }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(92.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF1D202A))
                                        ) {
                                            val relArt = YouTubeCatalogService.upgradeArtworkUrl(rel.thumbnailUrl, 400, portraitFocus = true)
                                            if (relArt.isNotBlank()) {
                                                AsyncImage(
                                                    model = relArt,
                                                    contentDescription = rel.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = rel.name,
                                            color = Color(0xFFFAF9F6),
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // EDITORIAL ABOUT CARD
                    if (bioText.isNotBlank()) {
                        item(key = "about_artist") {
                            Spacer(modifier = Modifier.height(28.dp))
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color.White.copy(alpha = 0.06f))
                                    .clickable { bioExpanded = !bioExpanded }
                                    .padding(18.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "About ${resolvedArtist.name}",
                                        color = Color(0xFFFAF9F6),
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Icon(
                                        imageVector = if (bioExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.65f)
                                    )
                                }
                                Text(
                                    text = bioText,
                                    color = Color.White.copy(alpha = 0.78f),
                                    fontSize = 14.sp,
                                    lineHeight = 21.sp,
                                    maxLines = if (bioExpanded) 40 else 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (visualIdentity.signatureUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = ensureUncroppedLogoUrl(visualIdentity.signatureUrl),
                                        contentDescription = "${resolvedArtist.name} signature",
                                        contentScale = ContentScale.Fit,
                                        alignment = Alignment.CenterStart,
                                        colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.78f)),
                                        modifier = Modifier
                                            .height(42.dp)
                                            .widthIn(max = 180.dp)
                                            .padding(top = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                "SONGS" -> {
                    item(key = "songs_filter") {
                        EditorialSearchPill(
                            value = catalogFilter,
                            placeholder = "Filter ${allSongs.size} songs...",
                            onValueChange = { catalogFilter = it }
                        )
                    }
                    itemsIndexed(filteredSongs, key = { idx, t -> "all_${idx}_${t.videoId}" }) { idx, tr ->
                        EditorialTrackRow(
                            track = tr,
                            fallbackArt = avatarUrl,
                            indexNumber = idx + 1,
                            onPlay = { onPlayTrack(tr, filteredSongs) },
                            onMore = { onLongPressTrack(tr) }
                        )
                    }
                }

                "DISCOGRAPHY" -> {
                    item(key = "discog_filter") {
                        EditorialSearchPill(
                            value = catalogFilter,
                            placeholder = "Filter albums, EPs, singles...",
                            onValueChange = { catalogFilter = it }
                        )
                    }
                    items(filteredReleases.chunked(if (isTablet) 4 else 2), key = { chunk -> "row_${chunk.first().browseId}" }) { rowItems ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 8.dp)
                        ) {
                            rowItems.forEach { rel ->
                                Box(modifier = Modifier.weight(1f)) {
                                    EditorialReleaseCard(
                                        album = rel,
                                        fallbackArt = avatarUrl,
                                        width = 240.dp,
                                        onClick = { onOpenAlbum(rel) }
                                    )
                                }
                            }
                            repeat((if (isTablet) 4 else 2) - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                "VIDEOS" -> {
                    items(videos, key = { "allvid_${it.videoId}" }) { vid ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPlayVideo(vid) }
                                .padding(horizontal = 20.dp, vertical = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(126.dp)
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF1A1D26))
                            ) {
                                AsyncImage(
                                    model = vid.thumbnailUrl.ifBlank { avatarUrl },
                                    contentDescription = vid.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(vid.title, color = Color(0xFFFAF9F6), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                val dur = formatDurationSec(vid.durationSec)
                                if (dur.isNotBlank()) {
                                    Text(dur, color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    }
                }

                "SETLISTS" -> {
                    itemsIndexed(setlists, key = { idx, _ -> "setlist_$idx" }) { _, sl ->
                        val tourName = sl.tourName.orEmpty().ifBlank { "Live Setlist" }
                        val venue = sl.venueName.orEmpty()
                        val date = sl.eventDate.orEmpty()
                        val songs = sl.songs.orEmpty()
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 6.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .padding(16.dp)
                        ) {
                            Text(tourName, color = Color(0xFFFAF9F6), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            val sub = listOf(venue, date).filter { it.isNotBlank() }.joinToString(" \u2022 ")
                            if (sub.isNotBlank()) {
                                Text(sub, color = Color.White.copy(alpha = 0.62f), fontSize = 12.5.sp)
                            }
                            if (songs.isNotEmpty()) {
                                Text(
                                    text = songs.take(10).joinToString(" \u2022 "),
                                    color = Color.White.copy(alpha = 0.78f),
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // FLOATING TRANSLUCENT TOP BAR (smoothly reveals artist name + Play pill on scroll)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(if (headerCollapsed) palette.canvas.copy(alpha = 0.92f) else Color.Transparent)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            FrostedCircleIconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
            }

            AnimatedVisibility(
                visible = headerCollapsed,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp)
            ) {
                Text(
                    text = resolvedArtist.name,
                    color = Color(0xFFFAF9F6),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (headerCollapsed && allSongs.isNotEmpty()) {
                    FrostedCircleIconButton(
                        onClick = { allSongs.firstOrNull()?.let { onPlayTrack(it, allSongs) } },
                        bgColor = palette.accent
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .height(38.dp)
                        .clip(CircleShape)
                        .background(if (isFollowed) palette.accent else Color(0x8A12141B))
                        .border(0.8.dp, Color.White.copy(alpha = if (isFollowed) 0.0f else 0.18f), CircleShape)
                        .clickable {
                            isFollowed = !isFollowed
                            followPrefs.edit().putBoolean(followKey, isFollowed).apply()
                        }
                        .padding(horizontal = 13.dp)
                ) {
                    Icon(
                        imageVector = if (isFollowed) Icons.Rounded.Check else Icons.Rounded.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isFollowed) "Following" else "Follow",
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        CatalogFloatingNowPlayingBar(
            onDismissParentAndOpenPlayer = onOpenNowPlaying,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = navBarBottom)
                .widthIn(max = 720.dp)
        )
    }
}

@Composable
private fun EditorialSearchPill(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.09f))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.55f), modifier = Modifier.size(18.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(placeholder, color = Color.White.copy(alpha = 0.45f), fontSize = 14.sp)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                cursorBrush = SolidColor(Color.White),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (value.isNotEmpty()) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Clear",
                tint = Color.White.copy(alpha = 0.65f),
                modifier = Modifier.size(18.dp).clickable { onValueChange("") }
            )
        }
    }
}

@Composable
fun BounzePerfectedAlbumDetailScreen(
    album: YtAlbumItem,
    onBack: () -> Unit,
    onOpenNowPlaying: () -> Unit = onBack,
    onPlayTrack: (track: YtMusicItem, queue: List<YtMusicItem>) -> Unit,
    onPlayVideo: (YtMusicItem) -> Unit,
    onOpenArtist: (YtArtistItem) -> Unit,
    onLongPressTrack: (YtMusicItem) -> Unit
) {
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val isTablet = screenWidthDp >= 780

    var details by remember(album.browseId, album.title) { mutableStateOf<YtAlbumDetails?>(null) }
    var loading by remember(album.browseId, album.title) { mutableStateOf(true) }
    var notesExpanded by remember(album.browseId, album.title) { mutableStateOf(false) }
    var richExtras by remember(album.browseId, album.title) {
        mutableStateOf(BounzeRichMetadataAndArtEngine.AlbumRichExtras())
    }

    LaunchedEffect(album.browseId, album.title) {
        loading = true
        details = YouTubeCatalogService.fetchAlbumDetails(album)
        loading = false
    }
    LaunchedEffect(album.artist, album.title) {
        richExtras = runCatching {
            BounzeRichMetadataAndArtEngine.fetchAlbumRichExtras(album.artist, album.title)
        }.getOrDefault(BounzeRichMetadataAndArtEngine.AlbumRichExtras())
    }

    val resolvedAlbum = details?.album ?: album
    val albumCover = remember(resolvedAlbum.thumbnailUrl) {
        YouTubeCatalogService.upgradeArtworkUrl(resolvedAlbum.thumbnailUrl, 1000)
    }
    val palette = rememberEditorialBackdrop(albumCover, "${resolvedAlbum.artist}|${resolvedAlbum.title}")

    if (loading && details == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.canvas)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(16.dp)
            ) {
                FrostedCircleIconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
            }
            BounzeMascotLoader(
                label = "LOADING ALBUM",
                subLabel = album.title,
                modifier = Modifier.align(Alignment.Center)
            )
            CatalogFloatingNowPlayingBar(
                onDismissParentAndOpenPlayer = onOpenNowPlaying,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = navBarBottom)
                    .widthIn(max = 720.dp)
            )
        }
        return
    }

    val tracks = details?.tracks.orEmpty()
    val classifiedVideos = remember(details?.musicVideos, resolvedAlbum.artist, tracks) {
        OfficialVideoFilter.filterAlbumOfficialVideoSuite(
            items = details?.musicVideos.orEmpty(),
            expectedArtist = resolvedAlbum.artist,
            albumTrackTitles = tracks.map { it.title }
        )
    }
    val videos = remember(classifiedVideos) { classifiedVideos.map { it.item } }
    val editorialNotes = details?.description.orEmpty().ifBlank { "" }.trim()
    val recordLabel = "".trim()
    val genreText = "".trim()
    val releaseYear = resolvedAlbum.year.ifBlank { "".take(4) }
    val runtimeStr = remember(tracks) { formatTotalRuntime(tracks) }

    val listState = rememberLazyListState()
    val topBarVisible by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 340
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = navBarBottom + 148.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // 1. FULL-BLEED DYNAMIC ALBUM HERO
            item(key = "album_hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                0.00f to palette.midGlow.copy(alpha = 0.90f),
                                0.45f to palette.deepTint.copy(alpha = 0.85f),
                                0.88f to palette.canvas,
                                1.00f to palette.canvas
                            )
                        )
                        .padding(top = statusTop + 58.dp, bottom = 18.dp, start = 20.dp, end = 20.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val coverSize = if (isTablet) 280.dp else 248.dp
                        Box(
                            modifier = Modifier
                                .size(coverSize)
                                .shadow(28.dp, RoundedCornerShape(16.dp), ambientColor = Color.Black, spotColor = Color.Black)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF1A1D26))
                        ) {
                            if (albumCover.isNotBlank()) {
                                AsyncImage(
                                    model = albumCover,
                                    contentDescription = resolvedAlbum.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.45f),
                                    modifier = Modifier.size(64.dp).align(Alignment.Center)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Text(
                            text = resolvedAlbum.title,
                            color = Color(0xFFFAF9F6),
                            fontSize = if (isTablet) 28.sp else 23.sp,
                            lineHeight = if (isTablet) 33.sp else 28.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = resolvedAlbum.artist,
                            color = palette.accent,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onOpenArtist(
                                        YtArtistItem(
                                            browseId = "",
                                            name = resolvedAlbum.artist,
                                            thumbnailUrl = albumCover
                                        )
                                    )
                                }
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )

                        val metaLine = buildList {
                            if (genreText.isNotBlank()) add(genreText.uppercase(Locale.US))
                            else add(resolvedAlbum.releaseType.uppercase(Locale.US))
                            if (releaseYear.isNotBlank()) add(releaseYear)
                            add("LOSSLESS")
                        }.joinToString(" \u2022 ")

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = metaLine,
                            color = Color.White.copy(alpha = 0.56f),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.5.sp
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 500.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.accent)
                                    .clickable(enabled = tracks.isNotEmpty()) {
                                        tracks.firstOrNull()?.let { onPlayTrack(it, tracks) }
                                    }
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = Color.White, modifier = Modifier.size(22.dp))
                                Text("Play", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.13f))
                                    .clickable(enabled = tracks.isNotEmpty()) {
                                        val shuffled = tracks.shuffled()
                                        shuffled.firstOrNull()?.let { onPlayTrack(it, shuffled) }
                                    }
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", tint = Color.White, modifier = Modifier.size(20.dp))
                                Text("Shuffle", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (editorialNotes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = editorialNotes,
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp,
                                maxLines = if (notesExpanded) 30 else 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 600.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { notesExpanded = !notesExpanded }
                                    .padding(vertical = 4.dp)
                            )
                        }
                    }
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.10f), thickness = 0.6.dp)
            }

            // 2. CLEAN NUMBERED TRACKLIST
            itemsIndexed(tracks, key = { idx, tr -> "alb_tr_${idx}_${tr.videoId}" }) { idx, tr ->
                val showFeatArtist = tr.artist.isNotBlank() &&
                    !tr.artist.equals(resolvedAlbum.artist, ignoreCase = true)
                EditorialTrackRow(
                    track = tr,
                    fallbackArt = albumCover,
                    indexNumber = idx + 1,
                    showArtwork = false,
                    secondaryText = if (showFeatArtist) tr.artist else "",
                    onPlay = { onPlayTrack(tr, tracks) },
                    onMore = { onLongPressTrack(tr) }
                )
            }

            // 3. ALBUM FOOTER (Release year, song count, total runtime, label)
            item(key = "album_footer") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    val summary = listOfNotNull(
                        releaseYear.takeIf { it.isNotBlank() },
                        if (tracks.isNotEmpty()) "${tracks.size} ${if (tracks.size == 1) "song" else "songs"}" else null,
                        runtimeStr.takeIf { it.isNotBlank() }
                    ).joinToString(" \u2022 ")
                    if (summary.isNotBlank()) {
                        Text(summary, color = Color.White.copy(alpha = 0.52f), fontSize = 12.5.sp)
                    }
                    if (recordLabel.isNotBlank()) {
                        Text(recordLabel, color = Color.White.copy(alpha = 0.42f), fontSize = 11.5.sp)
                    }
                }
            }

            // 4. ALBUM MUSIC VIDEOS
            if (videos.isNotEmpty()) {
                item(key = "album_videos") {
                    Spacer(modifier = Modifier.height(6.dp))
                    EditorialSectionHeader(title = "Music Videos")
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(videos.take(10), key = { "alb_vid_${it.videoId}" }) { vid ->
                            Column(
                                modifier = Modifier
                                    .width(232.dp)
                                    .clickable { onPlayVideo(vid) }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF1A1D26))
                                ) {
                                    AsyncImage(
                                        model = vid.thumbnailUrl.ifBlank { albumCover },
                                        contentDescription = vid.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(8.dp)
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xB80B0C10))
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Play video", tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.height(7.dp))
                                Text(
                                    text = vid.title,
                                    color = Color(0xFFFAF9F6),
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // FLOATING TRANSLUCENT TOP BAR
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(if (topBarVisible) palette.canvas.copy(alpha = 0.92f) else Color.Transparent)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            FrostedCircleIconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            AnimatedVisibility(
                visible = topBarVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp)
            ) {
                Text(
                    text = resolvedAlbum.title,
                    color = Color(0xFFFAF9F6),
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (topBarVisible && tracks.isNotEmpty()) {
                FrostedCircleIconButton(
                    onClick = { tracks.firstOrNull()?.let { onPlayTrack(it, tracks) } },
                    bgColor = palette.accent
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = Color.White, modifier = Modifier.size(22.dp))
                }
            } else {
                Spacer(modifier = Modifier.size(40.dp))
            }
        }

        CatalogFloatingNowPlayingBar(
            onDismissParentAndOpenPlayer = onOpenNowPlaying,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = navBarBottom)
                .widthIn(max = 720.dp)
        )
    }
}
