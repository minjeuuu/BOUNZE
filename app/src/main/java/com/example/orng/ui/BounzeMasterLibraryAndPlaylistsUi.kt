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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.orng.online.ConnectedServicePlaylist
import com.example.orng.online.YouTubeCatalogService
import com.example.orng.online.YtArtistItem
import com.example.ui.theme.LocalOrngTokens
import java.util.Locale

@Composable
fun BounzeListeningMembershipCardsRail(
    snapshot: BounzeReplay26Snapshot,
    accountLabel: String,
    onOpenReplay26: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val memberName = accountLabel.ifBlank { "BOUNZE MEMBER" }.uppercase(Locale.US)
    val topSong = snapshot.topSongs.firstOrNull()
    val topAlbum = snapshot.topAlbums.firstOrNull()

    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        // Card 1: Total Minutes Listened (Warm Copper/Bronze Membership Card)
        item(key = "mem_minutes") {
            MembershipStatCardFrame(
                bgBrush = Brush.linearGradient(listOf(Color(0xFF7B3221), Color(0xFF5B3B21), Color(0xFF3E3524))),
                eyebrow = "YOUR LISTENING EXPERIENCE",
                heroBig = "${snapshot.totalMinutes}",
                heroLabel = "MINUTES LISTENED",
                memberName = memberName,
                memberSub = "${snapshot.totalPlays} plays | All time",
                memberSince = snapshot.memberSinceLabel,
                onClick = onOpenReplay26
            )
        }
        // Card 2: Top Song (Crimson Studio Card)
        item(key = "mem_top_song") {
            MembershipStatCardFrame(
                bgBrush = Brush.linearGradient(listOf(Color(0xFF8A2B2B), Color(0xFF632128), Color(0xFF3B1A22))),
                eyebrow = "YOUR LISTENING EXPERIENCE",
                heroBig = topSong?.title ?: "Start Playing",
                heroLabel = "TOP SONG",
                memberName = memberName,
                memberSub = topSong?.let { "${it.subtitle} | ${it.plays} plays" } ?: "Your #1 track appears here",
                memberSince = snapshot.memberSinceLabel,
                isTextHero = true,
                onClick = onOpenReplay26
            )
        }
        // Card 3: Top Album (Warm Amber/Olive Card)
        item(key = "mem_top_album") {
            MembershipStatCardFrame(
                bgBrush = Brush.linearGradient(listOf(Color(0xFF7E4920), Color(0xFF5A401E), Color(0xFF343122))),
                eyebrow = "YOUR LISTENING EXPERIENCE",
                heroBig = topAlbum?.title ?: "Your Top Album",
                heroLabel = "TOP ALBUM",
                memberName = memberName,
                memberSub = topAlbum?.let { "${it.subtitle} | ${it.minutes} min" } ?: "Listen to unlock",
                memberSince = snapshot.memberSinceLabel,
                isTextHero = true,
                onClick = onOpenReplay26
            )
        }
    }
}

@Composable
private fun MembershipStatCardFrame(
    bgBrush: Brush,
    eyebrow: String,
    heroBig: String,
    heroLabel: String,
    memberName: String,
    memberSub: String,
    memberSince: String,
    isTextHero: Boolean = false,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Box(modifier = Modifier.width(304.dp).height(176.dp).padding(end = 3.dp, bottom = 3.dp)) {
        Box(Modifier.matchParentSize().offset(x = 3.dp, y = 3.dp).clip(RoundedCornerShape(20.dp)).background(tokens.shadowColor))
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(20.dp))
                .background(bgBrush)
                .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(20.dp))
                .clickable(onClick = onClick)
                .padding(16.dp)
        ) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(eyebrow, color = Color.White.copy(alpha = 0.72f), fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp)
                Text("BOUNZE!", color = Color(0xFFCCFF00), fontFamily = tokens.displayFont, fontSize = 10.sp, fontWeight = FontWeight.Black)
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = heroBig,
                    color = Color.White,
                    fontFamily = tokens.displayFont,
                    fontSize = if (isTextHero) 22.sp else 36.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(heroLabel, color = Color.White.copy(alpha = 0.78f), fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp)
            }
            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(memberName, color = Color.White, fontFamily = tokens.monoFont, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                    Text(memberSub, color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("MEMBER SINCE", color = Color.White.copy(alpha = 0.62f), fontFamily = tokens.monoFont, fontSize = 7.5.sp, fontWeight = FontWeight.Bold)
                    Text(memberSince, color = Color.White, fontFamily = tokens.monoFont, fontSize = 12.sp, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
fun BounzeMasterPlaylistsCarousel(
    likedCount: Int,
    playlists: List<ConnectedServicePlaylist>,
    onOpenLikedMusic: () -> Unit,
    onCreateNewPlaylist: () -> Unit,
    onOpenImportPlatforms: () -> Unit,
    onOpenPlaylist: (ConnectedServicePlaylist) -> Unit
) {
    val tokens = LocalOrngTokens.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Text("Playlists", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 22.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 20.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Liked Music Auto Playlist Square Card
            item(key = "pl_liked_auto") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.width(154.dp).clickable(onClick = onOpenLikedMusic)) {
                    Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f).padding(end = 3.dp, bottom = 3.dp)) {
                        Box(Modifier.matchParentSize().offset(x = 3.dp, y = 3.dp).clip(RoundedCornerShape(18.dp)).background(tokens.shadowColor))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Brush.linearGradient(listOf(Color(0xFFA855F7), Color(0xFF7C3AED), Color(0xFFEC4899))))
                                .border(2.2.dp, Color(0xFF111114), RoundedCornerShape(18.dp))
                        ) {
                            Icon(Icons.Rounded.ThumbUp, contentDescription = "Liked Music", tint = Color.White, modifier = Modifier.size(62.dp))
                        }
                    }
                    Text("Liked Music", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 15.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    Text(if (likedCount > 0) "Auto playlist | $likedCount" else "Auto playlist", color = tokens.palette.inkMuted, fontSize = 12.sp)
                }
            }

            // 2. + New Playlist Creator Square Card
            item(key = "pl_new_create") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.width(154.dp).clickable(onClick = onCreateNewPlaylist)) {
                    Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f).padding(end = 3.dp, bottom = 3.dp)) {
                        Box(Modifier.matchParentSize().offset(x = 3.dp, y = 3.dp).clip(RoundedCornerShape(18.dp)).background(tokens.shadowColor))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(18.dp))
                                .background(tokens.palette.surface)
                                .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "New playlist", tint = tokens.palette.ink, modifier = Modifier.size(44.dp))
                        }
                    }
                    Text("New playlist", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 15.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    Text("Create in BOUNZE", color = tokens.palette.inkMuted, fontSize = 12.sp)
                }
            }

            // 3. Import / Sync Platforms Card
            item(key = "pl_import_card") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.width(154.dp).clickable(onClick = onOpenImportPlatforms)) {
                    Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f).padding(end = 3.dp, bottom = 3.dp)) {
                        Box(Modifier.matchParentSize().offset(x = 3.dp, y = 3.dp).clip(RoundedCornerShape(18.dp)).background(tokens.shadowColor))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFFCCFF00))
                                .border(2.2.dp, Color(0xFF111114), RoundedCornerShape(18.dp))
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = "Import Playlists", tint = Color(0xFF111114), modifier = Modifier.size(44.dp))
                        }
                    }
                    Text("Import & Sync", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 15.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    Text("Spotify, Apple, YT", color = tokens.palette.inkMuted, fontSize = 12.sp)
                }
            }

            // 4. All Real Synced & Custom Playlists
            itemsIndexed(playlists, key = { i, it -> "mpl_${it.service.id}_${it.id}_$i" }) { _, pl ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.width(154.dp).clickable { onOpenPlaylist(pl) }) {
                    Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f).padding(end = 3.dp, bottom = 3.dp)) {
                        Box(Modifier.matchParentSize().offset(x = 3.dp, y = 3.dp).clip(RoundedCornerShape(18.dp)).background(tokens.shadowColor))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(18.dp))
                                .background(tokens.palette.surface2)
                                .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
                        ) {
                            if (pl.artworkUrl.startsWith("http")) {
                                AsyncImage(model = YouTubeCatalogService.upgradeArtworkUrl(pl.artworkUrl, 600), contentDescription = pl.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            } else {
                                Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = Color(pl.service.accentHex), modifier = Modifier.size(44.dp))
                            }
                            BounzePlatformBrandLogo(service = pl.service, modifier = Modifier.align(Alignment.TopStart).padding(7.dp).size(26.dp))
                        }
                    }
                    Text(pl.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 14.5.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                    val cnt = maxOf(pl.trackCount, pl.tracks.size)
                    Text(if (cnt > 0) "${pl.service.displayName} | $cnt" else pl.service.displayName, color = tokens.palette.inkMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                }
            }
        }
    }
}

@Composable
fun BounzeLibraryArtistsAndSubscriptionsSection(
    artists: List<YtArtistItem>,
    subscriptions: List<YtArtistItem>,
    onOpenArtist: (YtArtistItem) -> Unit
) {
    val tokens = LocalOrngTokens.current

    if (artists.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Text("Artists", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 22.sp, fontWeight = FontWeight.Black)
                Text("${artists.size}", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                itemsIndexed(artists, key = { i, it -> "lib_art_${it.browseId}_${it.name}_$i" }) { _, art ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.width(134.dp).clickable { onOpenArtist(art) }) {
                        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp)).background(tokens.palette.surface2).border(2.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))) {
                            val img = YouTubeCatalogService.upgradeArtworkUrl(art.thumbnailUrl, 500, portraitFocus = true)
                            if (img.startsWith("http")) AsyncImage(model = img, contentDescription = art.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            else Icon(Icons.Rounded.Person, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(44.dp).align(Alignment.Center))
                        }
                        Text(art.name, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 14.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                        Text(art.subscribersText.ifBlank { "Your Artist" }, color = tokens.palette.inkMuted, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                    }
                }
            }
        }
    }

    if (subscriptions.isNotEmpty()) {
        Spacer(Modifier.height(20.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Text("Subscriptions", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 22.sp, fontWeight = FontWeight.Black)
                Text("${subscriptions.size}", color = tokens.palette.inkMuted, fontFamily = tokens.monoFont, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                itemsIndexed(subscriptions, key = { i, it -> "lib_sub_${it.browseId}_${it.name}_$i" }) { _, art ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.width(122.dp).clickable { onOpenArtist(art) }) {
                        Box(Modifier.size(112.dp).clip(CircleShape).background(tokens.palette.surface2).border(2.dp, tokens.palette.borderColor, CircleShape)) {
                            val img = YouTubeCatalogService.upgradeArtworkUrl(art.thumbnailUrl, 500, portraitFocus = true)
                            if (img.startsWith("http")) AsyncImage(model = img, contentDescription = art.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            else Icon(Icons.Rounded.Person, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(42.dp).align(Alignment.Center))
                        }
                        Text(art.name, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 14.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                        if (art.subscribersText.isNotBlank()) {
                            Text(art.subscribersText, color = tokens.palette.inkMuted, fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BounzeCreatePlaylistDialog(
    onCreate: (title: String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    var nameInput by remember { mutableStateOf("") }

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = false) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xA8090B10))
                .clickable(onClick = onDismiss)
                .padding(horizontal = 24.dp)
        ) {
        Box(modifier = Modifier.fillMaxWidth().clickable(enabled = false, onClick = {}).padding(end = 4.dp, bottom = 4.dp)) {
            Box(Modifier.matchParentSize().offset(x = 4.dp, y = 4.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xFF0A0B0F)))
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(tokens.palette.surface)
                    .border(2.4.dp, tokens.palette.borderColor, RoundedCornerShape(22.dp))
                    .padding(20.dp)
            ) {
                Text("New playlist", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 20.sp, fontWeight = FontWeight.Black)
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.palette.surface2)
                        .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp)
                ) {
                    if (nameInput.isEmpty()) Text("Playlist name...", color = tokens.palette.inkMuted, fontSize = 14.sp)
                    BasicTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        singleLine = true,
                        textStyle = TextStyle(color = tokens.palette.ink, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                        cursorBrush = SolidColor(tokens.palette.ink),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(tokens.palette.surface2)
                            .border(1.8.dp, tokens.palette.borderColor, CircleShape)
                            .clickable(onClick = onDismiss)
                            .padding(vertical = 11.dp)
                    ) {
                        Text("Cancel", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(Color(0xFFCCFF00))
                            .border(2.dp, Color(0xFF111114), CircleShape)
                            .clickable(enabled = nameInput.isNotBlank()) { onCreate(nameInput.trim()) }
                            .padding(vertical = 11.dp)
                    ) {
                        Text("Create", color = Color(0xFF111114), fontFamily = tokens.displayFont, fontSize = 13.5.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
            }
    }
}
