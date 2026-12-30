package com.example.orng.ui

import android.annotation.SuppressLint
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.auth.GoogleAccountSnapshot
import com.example.orng.auth.GoogleAuthManager
import com.example.orng.auth.SavedYouTubeTrackDoc
import com.example.orng.online.CatalogAlbumCard
import com.example.orng.online.CatalogArtistChipCard
import com.example.orng.online.DownloadTaskProgress
import com.example.orng.online.OfflineDownloadItem
import com.example.orng.online.OfflineMediaDownloader
import com.example.orng.online.OfficialVideoFilter
import com.example.orng.online.StreamAlbumDetailScreen
import com.example.orng.online.StreamArtistDetailScreen
import com.example.orng.online.YouTubeCatalogService
import com.example.orng.online.YouTubeMusicService
import com.example.orng.online.YouTubePersonalLibraryClient
import com.example.orng.online.YtAlbumItem
import com.example.orng.online.YtArtistItem
import com.example.orng.online.YtMusicItem
import com.example.orng.online.YtPersonalLibrarySnapshot
import com.example.orng.online.YtPersonalPlaylist
import com.example.orng.online.YtSubscribedArtist
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.util.Locale

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YouTubeMusicHubScreen(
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
    localRecentTracks: List<com.example.orng.data.TrackEntity> = emptyList(),
    onPlayLocalTrack: ((com.example.orng.data.TrackEntity) -> Unit)? = null
) {
    BounzeAppleMusicHubScreen(
        googleAccount = googleAccount,
        cloudSaved = cloudSaved,
        offlineDownloads = offlineDownloads,
        activeDownloads = activeDownloads,
        onSignInGoogle = onSignInGoogle,
        onSignOutGoogle = onSignOutGoogle,
        onPlayAudio = onPlayAudio,
        onWatchVideo = onWatchVideo,
        onSaveToLibrary = onSaveToLibrary,
        onDownloadMedia = onDownloadMedia,
        onPlayOfflineDownload = onPlayOfflineDownload,
        onDeleteOfflineDownload = onDeleteOfflineDownload,
        onRemoveCloudSaved = onRemoveCloudSaved,
        onShowToast = onShowToast,
        externalPrimaryTab = externalPrimaryTab,
        onExternalPrimaryTabChange = onExternalPrimaryTabChange,
        onExitHubToLocal = onExitHubToLocal,
        onOpenNowPlaying = onOpenNowPlaying,
        localRecentTracks = localRecentTracks,
        onPlayLocalTrack = onPlayLocalTrack
    )
}

@Composable
private fun PersonalPlaylistCard(
    playlist: YtPersonalPlaylist,
    onOpen: () -> Unit
) {
    val tokens = LocalOrngTokens.current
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
                .background(tokens.palette.surface)
                .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
                .bouncyClick { onOpen() }
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF7CD4FF))
                    .border(2.dp, tokens.palette.ink, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (playlist.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = playlist.thumbnailUrl,
                        contentDescription = playlist.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(26.dp))
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = playlist.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = tokens.palette.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${playlist.itemCount} TRACKS | ${playlist.privacyStatus.uppercase(Locale.US)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                    color = tokens.palette.inkMuted,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            OrngPillBadge(
                text = "OPEN",
                bgColor = Color(0xFFCCFF00),
                contentColor = Color(0xFF111111),
                useMono = true
            )
        }
    }
}

@Composable
private fun SubscribedArtistCard(
    artist: YtSubscribedArtist,
    onExploreArtist: () -> Unit
) {
    val tokens = LocalOrngTokens.current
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
                .background(tokens.palette.surface)
                .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
                .bouncyClick { onExploreArtist() }
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFF9DE2))
                    .border(2.dp, tokens.palette.ink, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (artist.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = artist.thumbnailUrl,
                        contentDescription = artist.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Rounded.Person, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(24.dp))
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = artist.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = tokens.palette.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "SUBSCRIBED ARTIST",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                    color = tokens.palette.inkMuted
                )
            }

            OrngPillBadge(
                text = "PLAY",
                bgColor = Color(0xFFFF9DE2),
                contentColor = Color(0xFF111111),
                useMono = true
            )
        }
    }
}

@Composable
private fun FeaturedStreamHeroCard(
    item: YtMusicItem,
    isDownloading: Boolean,
    onPlayAudio: () -> Unit,
    onWatchVideo: () -> Unit,
    onDownloadVideo: () -> Unit,
    onSave: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val screenW = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
    val isCompact = screenW < 395
    val heroHeight = if (screenW >= 640) 208.dp else 168.dp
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
                .background(Color(0xFF12141E))
                .border(2.6.dp, tokens.palette.ink, RoundedCornerShape(18.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(heroHeight)
                    .clickable { onPlayAudio() }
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
                                0.5f to Color(0x330A0B10),
                                1.0f to Color(0xF012141E)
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
                        text = "#01 SPOTLIGHT",
                        bgColor = Color(0xFFCCFF00),
                        contentColor = Color(0xFF111111),
                        useMono = true
                    )
                    if (!isCompact) {
                        OrngPillBadge(
                            text = "HI-FI AUDIO",
                            bgColor = Color(0xFFFFD84D),
                            contentColor = Color(0xFF111111),
                            useMono = true
                        )
                    }
                    if (item.durationSec > 0L) {
                        OrngPillBadge(
                            text = formatDurationMs(item.durationSec * 1000L),
                            bgColor = Color(0xFF141620),
                            contentColor = Color.White,
                            useMono = true
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = tokens.displayFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                append(item.artist)
                                if (item.viewsText.isNotBlank()) append(" | ${item.viewsText}")
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color(0xFFCCFF00),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFCCFF00))
                                .border(2.2.dp, Color(0xFF111111), CircleShape)
                                .bouncyClick { onPlayAudio() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Play Audio", tint = Color(0xFF111111), modifier = Modifier.size(24.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF7CD4FF))
                                .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                .bouncyClick { onWatchVideo() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.OndemandVideo, contentDescription = "Watch Video", tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isDownloading) Color(0xFFFF9DE2) else Color(0xFFFFD84D))
                                .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                .bouncyClick { onDownloadVideo() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = "Download", tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFC7B8FF))
                                .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                .bouncyClick { onSave() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save", tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OfflineVaultStreamCard(
    item: OfflineDownloadItem,
    onPlay: () -> Unit,
    onExportToDevice: () -> Unit = {},
    onDelete: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val isCompact = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 395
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
                .background(tokens.palette.surface)
                .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
                .bouncyClick { onPlay() }
                .padding(if (isCompact) 8.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 7.dp else 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (isCompact) 48.dp else 54.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (item.isVideo) Color(0xFF7CD4FF) else Color(0xFFCCFF00))
                    .border(2.dp, tokens.palette.ink, RoundedCornerShape(10.dp)),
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
                        if (item.isVideo) Icons.Rounded.VideoLibrary else Icons.Rounded.Headphones,
                        contentDescription = null,
                        tint = Color(0xFF111111),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = tokens.palette.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append(item.artist)
                        append(" | ")
                        append(item.qualityLabel)
                        append(" | ")
                        append(OfflineMediaDownloader.formatBytes(item.sizeBytes))
                        if (item.hasSyncedLyrics) append(" | LRC")
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 9.sp),
                    color = tokens.palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }

            val btnSz = if (isCompact) 34.dp else 38.dp
            Box(
                modifier = Modifier
                    .size(btnSz)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (item.isVideo) Color(0xFF7CD4FF) else Color(0xFFCCFF00))
                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                    .bouncyClick { onPlay() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play Offline", tint = Color(0xFF111111), modifier = Modifier.size(20.dp))
            }

            Box(
                modifier = Modifier
                    .size(btnSz)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFFD84D))
                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                    .bouncyClick { onExportToDevice() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Save, contentDescription = "Save to Device Folder", tint = Color(0xFF111111), modifier = Modifier.size(17.dp))
            }

            Box(
                modifier = Modifier
                    .size(btnSz)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFF6B6B))
                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                    .bouncyClick { onDelete() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = Color(0xFF111111), modifier = Modifier.size(17.dp))
            }
        }
    }
}

@Composable
fun YouTubeMusicTrackCard(
    item: YtMusicItem,
    onPlayAudio: () -> Unit,
    onWatchVideo: () -> Unit,
    onSave: () -> Unit = {},
    rankIndex: Int? = null,
    activeAudioTask: DownloadTaskProgress? = null,
    activeVideoTask: DownloadTaskProgress? = null,
    isAudioDownloaded: Boolean = false,
    isVideoDownloaded: Boolean = false,
    saveIconIsDelete: Boolean = false,
    onDownloadAudio: (() -> Unit)? = null,
    onDownloadVideo: (() -> Unit)? = null
) {
    val tokens = LocalOrngTokens.current
    val hasDownloadAction = !saveIconIsDelete && (onDownloadAudio != null || onDownloadVideo != null)
    val triggerDownload: () -> Unit = {
        if (item.isVideo && onDownloadVideo != null && !isVideoDownloaded) {
            onDownloadVideo()
        } else if (onDownloadAudio != null) {
            onDownloadAudio()
        } else {
            onDownloadVideo?.invoke()
        }
    }

    // Clean Single-Row Editorial Neo-Brutalist Track Row (Zero bulky 2-tier text buttons!)
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp)) {
        val isTight = maxWidth < 360.dp
        val iconBtnSize = if (isTight) 32.dp else 35.dp
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 3.dp, y = 3.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(tokens.shadowColor)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(13.dp))
                .background(tokens.palette.surface)
                .border(2.dp, tokens.palette.ink, RoundedCornerShape(13.dp))
                .bouncyClick { if (item.isVideo) onWatchVideo() else onPlayAudio() }
                .padding(horizontal = 9.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFF14151C))
                    .border(1.8.dp, tokens.palette.ink, RoundedCornerShape(9.dp))
            ) {
                if (item.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = item.thumbnailUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (rankIndex != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .background(Color(0xFF111111))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = String.format(Locale.US, "%02d", rankIndex),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 8.sp
                            ),
                            color = Color(0xFFCCFF00)
                        )
                    }
                }
                if (isAudioDownloaded || isVideoDownloaded) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .background(Color(0xFFCCFF00))
                            .padding(2.dp)
                    ) {
                        Icon(
                            Icons.Rounded.OfflinePin,
                            contentDescription = "Downloaded",
                            tint = Color(0xFF111111),
                            modifier = Modifier.size(10.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.5.sp
                    ),
                    color = tokens.palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
                Text(
                    text = buildString {
                        append(item.artist)
                        if (item.durationSec > 0L) {
                            append(" | ${formatDurationMs(item.durationSec * 1000L)}")
                        }
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontSize = 10.sp),
                    color = tokens.palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
                val activeTask = activeVideoTask ?: activeAudioTask
                if (activeTask != null) {
                    Text(
                        text = activeTask.status,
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
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(iconBtnSize)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color(0xFF7CD4FF))
                        .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                        .bouncyClick { onWatchVideo() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.OndemandVideo, contentDescription = "Watch Video", tint = Color(0xFF111111), modifier = Modifier.size(17.dp))
                }

                if (hasDownloadAction) {
                    Box(
                        modifier = Modifier
                            .size(iconBtnSize)
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                when {
                                    activeAudioTask != null || activeVideoTask != null -> Color(0xFFFF9DE2)
                                    isAudioDownloaded || isVideoDownloaded -> Color(0xFF5CF28B)
                                    else -> Color(0xFFE9E2FF)
                                }
                            )
                            .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                            .bouncyClick(onClick = triggerDownload),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isAudioDownloaded || isVideoDownloaded) Icons.Rounded.Check else Icons.Rounded.Download,
                            contentDescription = if (isAudioDownloaded || isVideoDownloaded) "Downloaded" else "Download",
                            tint = Color(0xFF111111),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(iconBtnSize)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (saveIconIsDelete) Color(0xFFFF6B6B) else Color(0xFFFFD84D))
                        .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(9.dp))
                        .bouncyClick { onSave() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (saveIconIsDelete) Icons.Rounded.Delete else Icons.Rounded.BookmarkAdd,
                        contentDescription = if (saveIconIsDelete) "Remove" else "Save",
                        tint = Color(0xFF111111),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun InAppYouTubeOAuthDialog(
    loginHint: String = "",
    onDismiss: () -> Unit,
    onAuthCompleted: () -> Unit,
    onFallbackExternalBrowser: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalOrngTokens.current
    val scope = rememberCoroutineScope()
    val oauthUrl = remember(context, loginHint) {
        YouTubePersonalLibraryClient.buildSupabaseYouTubeOAuthUrl(
            supabaseUrl = GoogleAuthManager.getVerifiedBaseUrl(context),
            redirectUri = "bounze://auth/callback",
            loginHint = loginHint
        )
    }
    var pageLoading by remember { mutableStateOf(true) }
    var callbackHandled by remember { mutableStateOf(false) }

    BounzeFullBleedDialog(onDismissRequest = onDismiss) {
        androidx.activity.compose.BackHandler(enabled = true) { onDismiss() }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.palette.surface)
        ) {
            BrutalModalTopHeader(
                title = "YOUTUBE MUSIC SYNC",
                subtitle = "GOOGLE ACCOUNT & LIBRARY LINK",
                headerBg = Color(0xFFCCFF00),
                onClose = onDismiss
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF141620))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (pageLoading) "LOADING GOOGLE AUTH..." else "SIGN IN TO SYNC LIKES & PLAYLISTS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.sp
                    ),
                    color = Color(0xFFCCFF00),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                    softWrap = false,
                )
                OrngPillBadge(
                    text = "USE BROWSER",
                    bgColor = Color(0xFF7CD4FF),
                    contentColor = Color(0xFF111111),
                    useMono = true,
                    modifier = Modifier.bouncyClick { onFallbackExternalBrowser() }
                )
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                BounzeSavedGoogleAccountBar(
                    authUrl = oauthUrl,
                    callbackSchemes = setOf("bounze", "orng", "com.example.orng"),
                    onOAuthCallbackUri = { uri -> onShowToast(uri.toString()) }
                )

                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            val cm = CookieManager.getInstance()
                            cm.setAcceptCookie(true)
                            cm.setAcceptThirdPartyCookies(this, true)
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.javaScriptCanOpenWindowsAutomatically = true
                            settings.setSupportMultipleWindows(false)
                            settings.userAgentString = settings.userAgentString
                                .replace("; wv", "")
                                .replace(Regex("""Version/\d+\.\d+\s*"""), "")
                            webViewClient = object : WebViewClient() {
                                private fun interceptIfCallback(uri: Uri?): Boolean {
                                    if (uri == null) return false
                                    val scheme = uri.scheme?.lowercase(Locale.US).orEmpty()
                                    if (scheme == "bounze" || scheme == "dev.minjeuuu.bounze" || scheme == "com.anmnso.bounze") {
                                        if (!callbackHandled) {
                                            callbackHandled = true
                                            val frag = uri.fragment.orEmpty()
                                            val fragMap = frag.split("&").mapNotNull { part ->
                                                val idx = part.indexOf('=')
                                                if (idx > 0) part.substring(0, idx) to Uri.decode(part.substring(idx + 1)) else null
                                            }.toMap()
                                            val pTok = fragMap["provider_token"].orEmpty()
                                                .ifBlank { uri.getQueryParameter("provider_token").orEmpty() }
                                            val pRef = fragMap["provider_refresh_token"].orEmpty()
                                                .ifBlank { uri.getQueryParameter("provider_refresh_token").orEmpty() }
                                            if (pTok.isNotBlank()) {
                                                YouTubePersonalLibraryClient.saveGoogleProviderTokens(ctx, pTok, pRef)
                                            }
                                            GoogleAuthManager.handleOAuthCallbackUri(
                                                context = ctx,
                                                uri = uri,
                                                scope = scope,
                                                onAuthSuccess = { _ ->
                                                    onShowToast("YouTube Music synced!")
                                                    onAuthCompleted()
                                                }
                                            )
                                        }
                                        return true
                                    }
                                    return false
                                }

                                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                    return interceptIfCallback(request?.url)
                                }

                                @Deprecated("Deprecated in Java")
                                override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                                    return interceptIfCallback(url?.let { Uri.parse(it) })
                                }

                                override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                                    pageLoading = true
                                    url?.let { interceptIfCallback(Uri.parse(it)) }
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    pageLoading = false
                                }
                            }
                            loadUrl(oauthUrl)
                        }
                    }
                )
                if (pageLoading) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xEE111111))
                            .border(2.dp, Color(0xFFCCFF00), RoundedCornerShape(14.dp))
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        BounzeMascotLoader(label = "CONNECTING GOOGLE", mascotSize = 36.dp, compact = true)
                    }
                }
            }
        }
    }
}
