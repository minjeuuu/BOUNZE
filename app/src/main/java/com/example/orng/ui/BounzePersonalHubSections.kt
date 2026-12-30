package com.example.orng.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.online.ConnectedServicePlaylist
import com.example.orng.online.RealPersonalHubAlgorithmFeed
import com.example.orng.online.StreamingServiceSource
import com.example.orng.online.YouTubeCatalogService
import com.example.orng.online.YtAlbumItem
import com.example.orng.online.YtArtistItem
import com.example.orng.online.YtHomeAlgorithmCard
import com.example.orng.online.YtHomeAlgorithmShelf
import com.example.orng.online.YtMusicItem
import com.example.ui.theme.LocalOrngTokens
import java.util.Locale

@Composable
fun BounzeAlgorithmStatusCard(
    feed: RealPersonalHubAlgorithmFeed,
    playlistCount: Int,
    connectedCount: Int,
    onOpenPlatforms: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(end = 3.dp, bottom = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 3.dp, y = 3.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(if (feed.isLiveYouTubeAlgorithm) Color(0xFFCCFF00) else tokens.shadowColor)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF121520))
                .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(18.dp))
                .clickable(onClick = onOpenPlatforms)
                .padding(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (feed.isLiveYouTubeAlgorithm) Color(0xFFCCFF00) else Color(0xFF7CD4FF))
                    .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = feed.algorithmLabel,
                    color = Color(0xFFCCFF00),
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
                Text(
                    text = if (playlistCount > 0 || connectedCount > 0)
                        "$playlistCount Real Playlists | ${feed.listenAgainTracks.size} History | ${feed.yourArtists.size} Artists"
                    else
                        "Sign in to sync your YouTube Music, Spotify & Apple Music playlists",
                    color = Color.White,
                    fontFamily = tokens.displayFont,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFCCFF00))
                    .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Text(
                    text = if (connectedCount > 0) "MANAGE" else "SIGN IN",
                    color = Color(0xFF111111),
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
fun BounzeRealPlaylistsShowcaseSection(
    playlists: List<ConnectedServicePlaylist>,
    onOpenPlaylist: (ConnectedServicePlaylist) -> Unit,
    onSeeAllLibrary: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    if (playlists.isEmpty()) return

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Text(
                text = "Your Real Playlists (${playlists.size})",
                color = tokens.palette.ink,
                fontFamily = tokens.displayFont,
                fontSize = 21.sp,
                fontWeight = FontWeight.Black
            )
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFFCCFF00))
                    .border(1.6.dp, Color(0xFF111111), CircleShape)
                    .clickable(onClick = onSeeAllLibrary)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text("ALL", color = Color(0xFF111111), fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(playlists.take(20), key = { "realpl_${it.service.id}_${it.id}" }) { pl ->
                Box(modifier = Modifier.width(156.dp).padding(end = 3.dp, bottom = 3.dp)) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 3.dp, y = 3.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(tokens.shadowColor)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(tokens.palette.surface)
                            .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                            .clickable { onOpenPlaylist(pl) }
                            .padding(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(11.dp))
                                .background(tokens.palette.surface2)
                                .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(11.dp))
                        ) {
                            if (pl.artworkUrl.startsWith("http")) {
                                AsyncImage(
                                    model = YouTubeCatalogService.upgradeArtworkUrl(pl.artworkUrl, 600),
                                    contentDescription = pl.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    Icons.Rounded.QueueMusic,
                                    contentDescription = null,
                                    tint = Color(pl.service.accentHex),
                                    modifier = Modifier.size(38.dp).align(Alignment.Center)
                                )
                            }
                            BounzePlatformBrandLogo(
                                service = pl.service,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(6.dp)
                                    .size(26.dp)
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFCCFF00))
                                    .border(1.4.dp, Color(0xFF111111), CircleShape)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Open", tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = pl.title,
                            color = tokens.palette.ink,
                            fontFamily = tokens.displayFont,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                        val countLbl = maxOf(pl.trackCount, pl.tracks.size)
                        Text(
                            text = if (countLbl > 0) "${pl.service.displayName} | $countLbl songs" else pl.service.displayName,
                            color = tokens.palette.inkMuted,
                            fontSize = 11.sp,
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

@Composable
fun BounzeLiveAlgorithmShelfSection(
    shelf: YtHomeAlgorithmShelf,
    onPlaySong: (YtMusicItem) -> Unit,
    onOpenAlbum: (YtAlbumItem) -> Unit,
    onOpenArtist: (YtArtistItem) -> Unit,
    onOpenPlaylist: (ConnectedServicePlaylist) -> Unit
) {
    val tokens = LocalOrngTokens.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            if (shelf.strapline.isNotBlank()) {
                Text(
                    text = shelf.strapline.uppercase(Locale.US),
                    color = tokens.palette.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black
                )
            }
            Text(
                text = shelf.title,
                color = tokens.palette.ink,
                fontFamily = tokens.displayFont,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
        }
        Spacer(Modifier.height(10.dp))

        if (shelf.songs.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(shelf.songs.chunked(4), key = { ch -> "shcol_${shelf.title}_${ch.first().videoId}" }) { colSongs ->
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.width(276.dp)
                    ) {
                        colSongs.forEach { song ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(tokens.palette.surface)
                                    .border(1.6.dp, tokens.palette.borderColor, RoundedCornerShape(13.dp))
                                    .clickable { onPlaySong(song) }
                                    .padding(8.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(tokens.palette.surface2)
                                        .border(1.2.dp, tokens.palette.borderColor, RoundedCornerShape(9.dp))
                                ) {
                                    if (song.thumbnailUrl.startsWith("http")) {
                                        AsyncImage(
                                            model = YouTubeCatalogService.upgradeArtworkUrl(song.thumbnailUrl, 400),
                                            contentDescription = song.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = tokens.palette.inkMuted)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(song.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 13.5.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                    Text(song.artist, color = tokens.palette.inkMuted, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                }
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = tokens.palette.ink, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        if (shelf.cards.isNotEmpty()) {
            if (shelf.songs.isNotEmpty()) Spacer(Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(shelf.cards, key = { i, it -> "shc_${shelf.title}_${it.kind}_${it.id}_$i" }) { _, card ->
                    BounzeHomeAlgoCardTile(
                        card = card,
                        onClick = {
                            when (card.kind) {
                                "ALBUM" -> onOpenAlbum(
                                    YtAlbumItem(
                                        browseId = card.browseId,
                                        playlistId = card.playlistId,
                                        title = card.title,
                                        artist = card.subtitle.split("•", "·").lastOrNull()?.trim().orEmpty(),
                                        year = "",
                                        thumbnailUrl = card.thumbnailUrl
                                    )
                                )
                                "ARTIST" -> onOpenArtist(
                                    YtArtistItem(
                                        browseId = card.browseId,
                                        name = card.title,
                                        subscribersText = card.subtitle.ifBlank { "Artist" },
                                        thumbnailUrl = card.thumbnailUrl
                                    )
                                )
                                "SONG" -> if (card.videoId.length == 11) {
                                    onPlaySong(
                                        YtMusicItem(
                                            videoId = card.videoId,
                                            title = card.title,
                                            artist = card.subtitle.ifBlank { "YouTube Music" },
                                            album = "",
                                            durationSec = 0L,
                                            thumbnailUrl = card.thumbnailUrl,
                                            isVideo = false
                                        )
                                    )
                                }
                                else -> onOpenPlaylist(
                                    ConnectedServicePlaylist(
                                        id = "ytm_${card.playlistId.ifBlank { card.browseId.removePrefix("VL") }}",
                                        service = StreamingServiceSource.YOUTUBE_MUSIC,
                                        title = card.title,
                                        subtitle = card.subtitle.ifBlank { "YouTube Music Mix" },
                                        artworkUrl = card.thumbnailUrl
                                    )
                                )
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun BounzeHomeAlgoCardTile(
    card: YtHomeAlgorithmCard,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val isArtist = card.kind == "ARTIST"
    Column(
        horizontalAlignment = if (isArtist) Alignment.CenterHorizontally else Alignment.Start,
        modifier = Modifier
            .width(146.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(if (isArtist) CircleShape else RoundedCornerShape(14.dp))
                .background(tokens.palette.surface2)
                .border(1.8.dp, tokens.palette.borderColor, if (isArtist) CircleShape else RoundedCornerShape(14.dp))
        ) {
            if (card.thumbnailUrl.startsWith("http")) {
                AsyncImage(
                    model = YouTubeCatalogService.upgradeArtworkUrl(card.thumbnailUrl, 600, portraitFocus = isArtist),
                    contentDescription = card.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    if (isArtist) Icons.Rounded.Person else Icons.Rounded.QueueMusic,
                    contentDescription = null,
                    tint = tokens.palette.inkMuted,
                    modifier = Modifier.size(36.dp).align(Alignment.Center)
                )
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = card.title,
            color = tokens.palette.ink,
            fontFamily = tokens.displayFont,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Black,
            textAlign = if (isArtist) TextAlign.Center else TextAlign.Start,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
        )
        if (card.subtitle.isNotBlank()) {
            Text(
                text = card.subtitle,
                color = tokens.palette.inkMuted,
                fontSize = 11.5.sp,
                textAlign = if (isArtist) TextAlign.Center else TextAlign.Start,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
        }
    }
}

@Composable
fun BounzePersonalTrackCarouselSection(
    title: String,
    subtitle: String = "",
    tracks: List<YtMusicItem>,
    onPlayTrack: (YtMusicItem) -> Unit
) {
    val tokens = LocalOrngTokens.current
    if (tracks.isEmpty()) return
    Column(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            if (subtitle.isNotBlank()) {
                Text(subtitle.uppercase(Locale.US), color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
            }
            Text(title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 20.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(tracks.take(16), key = { "ptc_${title}_${it.videoId}_${it.title}" }) { tr ->
                Box(modifier = Modifier.width(148.dp).padding(end = 3.dp, bottom = 3.dp)) {
                    Box(modifier = Modifier.matchParentSize().offset(x = 3.dp, y = 3.dp).clip(RoundedCornerShape(15.dp)).background(tokens.shadowColor))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(15.dp))
                            .background(tokens.palette.surface)
                            .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(15.dp))
                            .clickable { onPlayTrack(tr) }
                            .padding(9.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(tokens.palette.surface2)
                                .border(1.2.dp, tokens.palette.borderColor, RoundedCornerShape(10.dp))
                        ) {
                            if (tr.thumbnailUrl.startsWith("http")) {
                                AsyncImage(
                                    model = YouTubeCatalogService.upgradeArtworkUrl(tr.thumbnailUrl, 600),
                                    contentDescription = tr.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(32.dp).align(Alignment.Center))
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFCCFF00))
                                    .border(1.3.dp, Color(0xFF111111), CircleShape)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                            }
                        }
                        Spacer(Modifier.height(7.dp))
                        Text(tr.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 13.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                        Text(tr.artist, color = tokens.palette.inkMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                    }
                }
            }
        }
    }
}

@Composable
fun BounzeYourArtistsRailSection(
    artists: List<YtArtistItem>,
    onOpenArtist: (YtArtistItem) -> Unit
) {
    val tokens = LocalOrngTokens.current
    if (artists.isEmpty()) return
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Your Artists",
            color = tokens.palette.ink,
            fontFamily = tokens.displayFont,
            fontSize = 20.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        Spacer(Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            itemsIndexed(artists, key = { i, it -> "ya_${it.browseId}_${it.name}_$i" }) { _, art ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(102.dp)
                        .clickable { onOpenArtist(art) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .background(tokens.palette.surface2)
                            .border(2.dp, tokens.palette.borderColor, CircleShape)
                    ) {
                        val img = YouTubeCatalogService.upgradeArtworkUrl(art.thumbnailUrl, 500, portraitFocus = true)
                        if (img.startsWith("http")) {
                            AsyncImage(model = img, contentDescription = art.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        } else {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(38.dp).align(Alignment.Center))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(art.name, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 12.5.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                }
            }
        }
    }
}
