package com.example.orng.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.online.ConnectedServicePlaylist
import com.example.orng.online.StreamingServiceSource
import com.example.orng.online.YouTubeCatalogService
import com.example.orng.online.YtArtistItem
import com.example.ui.theme.LocalOrngTokens
import java.util.Locale

// =============================================================================
// BOUNZE! FLAGSHIP EDITORIAL-HARDWARE LIBRARY & PLAYLISTS UI
// =============================================================================
// Tactile industrial minimalism fused with editorial music-library warmth:
//  - Anodized Listening Experience Pass rail with real 24h cadence telemetry,
//    artwork thumbnails, and 4-tile sonic signature mosaic
//  - Smart Playlist Filter Bar (All / Favorites / Recently Added / Lossless /
//    Offline) with real live item counts and instant single-accent feedback
//  - 2x2 Cover Collage Mosaic artwork generator with graceful single-cover and
//    geometric vinyl-sleeve fallbacks
//  - Dual View Modes: Hardware Sleeve Deck (Carousel) and Borderless Editorial
//    Rows with hairline inset dividers
//  - Quick Playlist Creator studio dialog with live sleeve preview, one-tap
//    starter templates, and color tag selector
// =============================================================================

private val LibAcidLime = Color(0xFFCCFF00)
private val LibInkDark = Color(0xFF111114)
private val LibChassisDark = Color(0xFF141519)
private val LibChassisDarkRecessed = Color(0xFF0E1014)
private val LibChassisLight = Color(0xFFF4F1EA)
private val LibChassisLightRecessed = Color(0xFFE9E4D9)

enum class BounzeLibrarySmartFilter(val id: String, val label: String) {
    ALL("all", "All"),
    FAVORITES("favorites", "Favorites"),
    RECENTLY_ADDED("recent", "Recently Added"),
    LOSSLESS("lossless", "Lossless"),
    OFFLINE("offline", "Offline"),
}

enum class BounzePlaylistSortMode(val id: String, val label: String) {
    RECENT("recent", "Recent"),
    MOST_TRACKS("tracks", "Most Tracks"),
    A_TO_Z("alpha", "A–Z"),
}

enum class BounzePlaylistViewMode {
    DECK,
    ROWS,
}

private fun ConnectedServicePlaylist.resolvedTrackCount(): Int = maxOf(trackCount, tracks.size)

private fun ConnectedServicePlaylist.isLosslessQualified(): Boolean {
    if (service == StreamingServiceSource.QOBUZ ||
        service == StreamingServiceSource.TIDAL ||
        service == StreamingServiceSource.APPLE_MUSIC
    ) {
        return true
    }
    val text = "$title $subtitle".lowercase(Locale.US)
    return listOf("lossless", "flac", "hi-res", "hires", "dsd", "wav", "alac", "24-bit", "studio master")
        .any { text.contains(it) }
}

private fun ConnectedServicePlaylist.isFavoriteQualified(): Boolean {
    if (isLikedCollection) return true
    val text = "$title $subtitle".lowercase(Locale.US)
    return listOf("liked", "favorite", "favourite", "loved", "top ", "best of", "essentials", "replay")
        .any { text.contains(it) }
}

private fun ConnectedServicePlaylist.isOfflineQualified(): Boolean {
    return isSavedLocally || tracks.isNotEmpty()
}

private fun ConnectedServicePlaylist.collectMosaicArtworkUrls(): List<String> {
    val urls = LinkedHashSet<String>()
    for (t in tracks) {
        val raw = t.thumbnailUrl.trim()
        if (raw.startsWith("http")) {
            urls.add(raw)
            if (urls.size >= 4) break
        }
    }
    val cover = artworkUrl.trim()
    if (urls.size < 4 && cover.startsWith("http")) {
        urls.add(cover)
    }
    return urls.toList()
}

private fun ConnectedServicePlaylist.estimatedMinutes(): Int {
    if (tracks.isEmpty()) return 0
    val totalSec = tracks.sumOf { it.durationSec.coerceAtLeast(0L) }
    return (totalSec / 60L).toInt()
}

// =============================================================================
// 1. LISTENING EXPERIENCE MEMBERSHIP CARDS RAIL (100% BACKWARD-COMPATIBLE)
// =============================================================================

@Composable
fun BounzeListeningMembershipCardsRail(
    snapshot: BounzeReplay26Snapshot,
    accountLabel: String,
    onOpenReplay26: () -> Unit,
) {
    val memberName = accountLabel.ifBlank { "BOUNZE MEMBER" }.uppercase(Locale.US)
    val topSong = snapshot.topSongs.firstOrNull()
    val topAlbum = snapshot.topAlbums.firstOrNull()
    val haptic = LocalHapticFeedback.current

    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        // Card 1: Total Minutes Listened + 24-Hour Listening Cadence Sparkline
        item(key = "mem_minutes") {
            MembershipPassCardFrame(
                bgBrush = Brush.linearGradient(
                    colors = listOf(Color(0xFF211C19), Color(0xFF33261E), Color(0xFF171619)),
                ),
                accentBarColor = LibAcidLime,
                serialCode = "REPLAY-${snapshot.year}-01",
                eyebrow = "LISTENING TELEMETRY",
                heroBig = formatCompactNumber(snapshot.totalMinutes),
                heroLabel = "MINUTES LISTENED",
                memberName = memberName,
                memberSub = "${snapshot.totalPlays} plays · ${snapshot.totalHours}h logged",
                memberSince = snapshot.memberSinceLabel,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenReplay26()
                },
                trailingVisual = {
                    HourlyCadenceSparkline(
                        weights = snapshot.hourlyWeights,
                        accentColor = LibAcidLime,
                        modifier = Modifier
                            .width(86.dp)
                            .height(44.dp),
                    )
                },
            )
        }

        // Card 2: Top Song Pass with Live Album Artwork
        item(key = "mem_top_song") {
            MembershipPassCardFrame(
                bgBrush = Brush.linearGradient(
                    colors = listOf(Color(0xFF2A161B), Color(0xFF421D26), Color(0xFF181418)),
                ),
                accentBarColor = Color(0xFFFF6B8A),
                serialCode = "REPLAY-${snapshot.year}-02",
                eyebrow = "TOP ROTATION",
                heroBig = topSong?.title ?: "Start Spinning",
                heroLabel = "TOP SONG",
                memberName = memberName,
                memberSub = topSong?.let { "${it.subtitle} · ${it.plays} plays" } ?: "Your #1 track appears here",
                memberSince = snapshot.memberSinceLabel,
                isTextHero = true,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenReplay26()
                },
                trailingVisual = {
                    MembershipPassThumb(
                        artworkUrl = topSong?.artworkUrl.orEmpty(),
                        fallbackIcon = Icons.Rounded.MusicNote,
                        accentTint = Color(0xFFFF6B8A),
                    )
                },
            )
        }

        // Card 3: Top Album Pass with Artwork Thumbnail
        item(key = "mem_top_album") {
            MembershipPassCardFrame(
                bgBrush = Brush.linearGradient(
                    colors = listOf(Color(0xFF261E14), Color(0xFF3E2F1A), Color(0xFF171618)),
                ),
                accentBarColor = Color(0xFFFFC857),
                serialCode = "REPLAY-${snapshot.year}-03",
                eyebrow = "HEAVY ROTATION",
                heroBig = topAlbum?.title ?: "Top Album",
                heroLabel = "TOP ALBUM",
                memberName = memberName,
                memberSub = topAlbum?.let { "${it.subtitle} · ${it.minutes} min" } ?: "Listen to unlock record",
                memberSince = snapshot.memberSinceLabel,
                isTextHero = true,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenReplay26()
                },
                trailingVisual = {
                    MembershipPassThumb(
                        artworkUrl = topAlbum?.artworkUrl.orEmpty(),
                        fallbackIcon = Icons.Rounded.Album,
                        accentTint = Color(0xFFFFC857),
                    )
                },
            )
        }

        // Card 4: Sonic Persona + 4-Tile Cover Mosaic
        item(key = "mem_persona") {
            MembershipPassCardFrame(
                bgBrush = Brush.linearGradient(
                    colors = listOf(Color(0xFF151E24), Color(0xFF1D313B), Color(0xFF13161B)),
                ),
                accentBarColor = Color(0xFF7CD4FF),
                serialCode = "REPLAY-${snapshot.year}-04",
                eyebrow = "SONIC PROFILE",
                heroBig = snapshot.personaTitle.ifBlank { "Crate Explorer" },
                heroLabel = "${snapshot.uniqueSongs} TRACKS · ${snapshot.uniqueArtists} ARTISTS",
                memberName = memberName,
                memberSub = snapshot.personaSubtitle.ifBlank { "Peak listening: ${snapshot.peakHourLabel}" },
                memberSince = snapshot.memberSinceLabel,
                isTextHero = true,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenReplay26()
                },
                trailingVisual = {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
                    ) {
                        BounzePlaylistMosaicArtwork(
                            artworkUrls = snapshot.mosaicArts.take(4),
                            fallbackAccent = Color(0xFF7CD4FF),
                            fallbackIcon = Icons.Rounded.GraphicEq,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                },
            )
        }
    }
}

private fun formatCompactNumber(value: Int): String {
    return when {
        value >= 100_000 -> String.format(Locale.US, "%.1fk", value / 1000f)
        value >= 10_000 -> String.format(Locale.US, "%,d", value)
        else -> value.toString()
    }
}

@Composable
private fun MembershipPassCardFrame(
    bgBrush: Brush,
    accentBarColor: Color,
    serialCode: String,
    eyebrow: String,
    heroBig: String,
    heroLabel: String,
    memberName: String,
    memberSub: String,
    memberSince: String,
    isTextHero: Boolean = false,
    onClick: () -> Unit,
    trailingVisual: @Composable () -> Unit = {},
) {
    val tokens = LocalOrngTokens.current

    Box(
        modifier = Modifier
            .width(308.dp)
            .height(176.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(bgBrush)
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
    ) {
        // Subtle etched precision micro-grid + specular top edge
        Canvas(modifier = Modifier.matchParentSize()) {
            val step = 18.dp.toPx()
            val dot = Color.White.copy(alpha = 0.045f)
            var y = step
            while (y < size.height) {
                var x = step
                while (x < size.width) {
                    drawCircle(dot, 0.9.dp.toPx(), Offset(x, y))
                    x += step
                }
                y += step
            }
            // Top left anodized accent bar
            drawRoundRect(
                color = accentBarColor,
                topLeft = Offset(16.dp.toPx(), 0f),
                size = Size(34.dp.toPx(), 3.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            )
        }

        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            // Top hardware pass header
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = eyebrow,
                    color = Color.White.copy(alpha = 0.68f),
                    fontFamily = tokens.monoFont,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.9.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color.White.copy(alpha = 0.09f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = serialCode,
                        color = accentBarColor,
                        fontFamily = tokens.monoFont,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Middle Hero Stat + Visual Anchor
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = heroBig,
                        color = Color.White,
                        fontFamily = tokens.displayFont,
                        fontSize = if (isTextHero) 20.sp else 34.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = if (isTextHero) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = heroLabel,
                        color = accentBarColor.copy(alpha = 0.92f),
                        fontFamily = tokens.monoFont,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                trailingVisual()
            }

            // Bottom Member Bar with subtle hairline
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                HorizontalDivider(color = Color.White.copy(alpha = 0.10f), thickness = 0.75.dp)
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = memberName,
                            color = Color.White,
                            fontFamily = tokens.monoFont,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.9.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = memberSub,
                            color = Color.White.copy(alpha = 0.68f),
                            fontSize = 11.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "SINCE",
                            color = Color.White.copy(alpha = 0.52f),
                            fontFamily = tokens.monoFont,
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = memberSince,
                            color = Color.White,
                            fontFamily = tokens.monoFont,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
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

@Composable
private fun HourlyCadenceSparkline(
    weights: List<Float>,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val count = 12
        val w = size.width
        val h = size.height
        val gap = 2.dp.toPx()
        val barW = ((w - gap * (count - 1)) / count).coerceAtLeast(2f)
        val source = if (weights.size >= 24) {
            List(count) { i -> ((weights[i * 2] + weights[i * 2 + 1]) * 0.5f).coerceIn(0f, 1f) }
        } else {
            List(count) { i -> (0.22f + ((i * 37) % 10) * 0.06f).coerceIn(0.15f, 0.9f) }
        }
        val peak = source.maxOrNull()?.coerceAtLeast(0.05f) ?: 1f

        for (i in 0 until count) {
            val norm = (source[i] / peak).coerceIn(0.14f, 1f)
            val bh = h * norm
            val bx = i * (barW + gap)
            drawRoundRect(
                color = if (norm > 0.72f) accentColor else Color.White.copy(alpha = 0.28f + norm * 0.35f),
                topLeft = Offset(bx, h - bh),
                size = Size(barW, bh),
                cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
            )
        }
    }
}

@Composable
private fun MembershipPassThumb(
    artworkUrl: String,
    fallbackIcon: ImageVector,
    accentTint: Color,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
    ) {
        if (artworkUrl.startsWith("http")) {
            AsyncImage(
                model = YouTubeCatalogService.upgradeArtworkUrl(artworkUrl, 360),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = fallbackIcon,
                contentDescription = null,
                tint = accentTint,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

// =============================================================================
// 2. COVER COLLAGE MOSAIC ARTWORK GENERATOR (2x2 / SINGLE / HARDWARE SLEEVE)
// =============================================================================

@Composable
fun BounzePlaylistMosaicArtwork(
    artworkUrls: List<String>,
    fallbackAccent: Color,
    fallbackIcon: ImageVector = Icons.Rounded.QueueMusic,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val cleanUrls = remember(artworkUrls) {
        artworkUrls.map { it.trim() }.filter { it.startsWith("http") }.distinct().take(4)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.background(tokens.palette.surface2),
    ) {
        when {
            cleanUrls.size >= 4 -> {
                // Full 2x2 Cover Collage Mosaic with crisp 1.dp interior cross-hairline
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        AsyncImage(
                            model = YouTubeCatalogService.upgradeArtworkUrl(cleanUrls[0], 320),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                        Box(Modifier.width(1.dp).fillMaxHeight().background(Color.Black.copy(alpha = 0.25f)))
                        AsyncImage(
                            model = YouTubeCatalogService.upgradeArtworkUrl(cleanUrls[1], 320),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Color.Black.copy(alpha = 0.25f)))
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        AsyncImage(
                            model = YouTubeCatalogService.upgradeArtworkUrl(cleanUrls[2], 320),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                        Box(Modifier.width(1.dp).fillMaxHeight().background(Color.Black.copy(alpha = 0.25f)))
                        AsyncImage(
                            model = YouTubeCatalogService.upgradeArtworkUrl(cleanUrls[3], 320),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
            cleanUrls.size >= 2 -> {
                // Clean 2-panel split collage when playlist has 2-3 unique artworks
                Row(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = YouTubeCatalogService.upgradeArtworkUrl(cleanUrls[0], 420),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    Box(Modifier.width(1.dp).fillMaxHeight().background(Color.Black.copy(alpha = 0.25f)))
                    if (cleanUrls.size == 3) {
                        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            AsyncImage(
                                model = YouTubeCatalogService.upgradeArtworkUrl(cleanUrls[1], 320),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                            )
                            Box(Modifier.fillMaxWidth().height(1.dp).background(Color.Black.copy(alpha = 0.25f)))
                            AsyncImage(
                                model = YouTubeCatalogService.upgradeArtworkUrl(cleanUrls[2], 320),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                            )
                        }
                    } else {
                        AsyncImage(
                            model = YouTubeCatalogService.upgradeArtworkUrl(cleanUrls[1], 420),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
            cleanUrls.size == 1 -> {
                AsyncImage(
                    model = YouTubeCatalogService.upgradeArtworkUrl(cleanUrls[0], 600),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            else -> {
                // Precision geometric hardware vinyl-sleeve artwork fallback
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val cx = w * 0.5f
                    val cy = h * 0.5f
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                fallbackAccent.copy(alpha = 0.22f),
                                fallbackAccent.copy(alpha = 0.08f),
                            ),
                        ),
                    )
                    // Subtle concentric vinyl groove geometry
                    drawCircle(
                        color = fallbackAccent.copy(alpha = 0.22f),
                        radius = w * 0.36f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.2.dp.toPx()),
                    )
                    drawCircle(
                        color = fallbackAccent.copy(alpha = 0.14f),
                        radius = w * 0.26f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
                Icon(
                    imageVector = fallbackIcon,
                    contentDescription = null,
                    tint = fallbackAccent,
                    modifier = Modifier.size(30.dp),
                )
            }
        }
    }
}

// =============================================================================
// 3. SMART FILTER BAR (ALL / FAVORITES / RECENTLY ADDED / LOSSLESS / OFFLINE)
// =============================================================================

@Composable
fun BounzePlaylistSmartFilterBar(
    selectedFilter: BounzeLibrarySmartFilter,
    counts: Map<BounzeLibrarySmartFilter, Int>,
    onSelectFilter: (BounzeLibrarySmartFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    val hairline = tokens.palette.ink.copy(alpha = if (tokens.palette.isDark) 0.12f else 0.14f)
    val idleBg = if (tokens.palette.isDark) LibChassisDark else LibChassisLight

    Row(
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        BounzeLibrarySmartFilter.entries.forEach { filter ->
            val selected = selectedFilter == filter
            val count = counts[filter] ?: 0
            val icon = when (filter) {
                BounzeLibrarySmartFilter.ALL -> Icons.Rounded.LibraryMusic
                BounzeLibrarySmartFilter.FAVORITES -> Icons.Rounded.Favorite
                BounzeLibrarySmartFilter.RECENTLY_ADDED -> Icons.Rounded.Schedule
                BounzeLibrarySmartFilter.LOSSLESS -> Icons.Rounded.HighQuality
                BounzeLibrarySmartFilter.OFFLINE -> Icons.Rounded.OfflinePin
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) LibAcidLime else idleBg)
                    .border(
                        width = 1.dp,
                        color = if (selected) LibInkDark.copy(alpha = 0.25f) else hairline,
                        shape = RoundedCornerShape(10.dp),
                    )
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectFilter(filter)
                    }
                    .padding(horizontal = 10.dp, vertical = 7.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) LibInkDark else tokens.palette.inkMuted,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = filter.label,
                    color = if (selected) LibInkDark else tokens.palette.ink,
                    fontFamily = tokens.displayFont,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                if (count > 0) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(
                                if (selected) LibInkDark.copy(alpha = 0.14f)
                                else tokens.palette.ink.copy(alpha = 0.08f),
                            )
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    ) {
                        Text(
                            text = count.toString(),
                            color = if (selected) LibInkDark else tokens.palette.inkMuted,
                            fontFamily = tokens.monoFont,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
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

// =============================================================================
// 4. MASTER PLAYLISTS CAROUSEL & EDITORIAL ROWS (100% BACKWARD-COMPATIBLE)
// =============================================================================

@Composable
fun BounzeMasterPlaylistsCarousel(
    likedCount: Int,
    playlists: List<ConnectedServicePlaylist>,
    onOpenLikedMusic: () -> Unit,
    onCreateNewPlaylist: () -> Unit,
    onOpenImportPlatforms: () -> Unit,
    onOpenPlaylist: (ConnectedServicePlaylist) -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    val isDark = tokens.palette.isDark
    val hairline = tokens.palette.ink.copy(alpha = if (isDark) 0.11f else 0.13f)
    val recessedBg = if (isDark) LibChassisDark else LibChassisLight

    var selectedFilter by remember { mutableStateOf(BounzeLibrarySmartFilter.ALL) }
    var sortMode by remember { mutableStateOf(BounzePlaylistSortMode.RECENT) }
    var viewMode by remember { mutableStateOf(BounzePlaylistViewMode.DECK) }

    val filterCounts = remember(playlists, likedCount) {
        mapOf(
            BounzeLibrarySmartFilter.ALL to (playlists.size + 1),
            BounzeLibrarySmartFilter.FAVORITES to (playlists.count { it.isFavoriteQualified() } + if (likedCount > 0) 1 else 0),
            BounzeLibrarySmartFilter.RECENTLY_ADDED to playlists.count { it.importedAtMs > 0L }.let { if (it == 0) playlists.size else it },
            BounzeLibrarySmartFilter.LOSSLESS to playlists.count { it.isLosslessQualified() },
            BounzeLibrarySmartFilter.OFFLINE to playlists.count { it.isOfflineQualified() },
        )
    }

    val filteredPlaylists = remember(playlists, selectedFilter, sortMode) {
        val base = when (selectedFilter) {
            BounzeLibrarySmartFilter.ALL -> playlists
            BounzeLibrarySmartFilter.FAVORITES -> playlists.filter { it.isFavoriteQualified() }
            BounzeLibrarySmartFilter.RECENTLY_ADDED -> {
                val dated = playlists.filter { it.importedAtMs > 0L }
                if (dated.isNotEmpty()) dated.sortedByDescending { it.importedAtMs } else playlists
            }
            BounzeLibrarySmartFilter.LOSSLESS -> playlists.filter { it.isLosslessQualified() }
            BounzeLibrarySmartFilter.OFFLINE -> playlists.filter { it.isOfflineQualified() }
        }
        when (sortMode) {
            BounzePlaylistSortMode.RECENT -> base.sortedByDescending { it.importedAtMs }
            BounzePlaylistSortMode.MOST_TRACKS -> base.sortedByDescending { it.resolvedTrackCount() }
            BounzePlaylistSortMode.A_TO_Z -> base.sortedBy { it.title.lowercase(Locale.US) }
        }
    }

    val totalTracksAcrossPlaylists = remember(playlists, likedCount) {
        playlists.sumOf { it.resolvedTrackCount() } + likedCount
    }

    val showLikedCard = selectedFilter == BounzeLibrarySmartFilter.ALL || selectedFilter == BounzeLibrarySmartFilter.FAVORITES

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        // 1. EDITORIAL HEADER WITH VIEW & SORT CONTROLS
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = "Playlists",
                    color = tokens.palette.ink,
                    fontFamily = tokens.displayFont,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(recessedBg)
                        .border(1.dp, hairline, RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "${playlists.size + 1}",
                        color = tokens.palette.inkMuted,
                        fontFamily = tokens.monoFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Sort cycle pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(recessedBg)
                        .border(1.dp, hairline, RoundedCornerShape(8.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val entries = BounzePlaylistSortMode.entries
                            sortMode = entries[(entries.indexOf(sortMode) + 1) % entries.size]
                        }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Sort,
                        contentDescription = "Sort playlists",
                        tint = tokens.palette.inkMuted,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = sortMode.label,
                        color = tokens.palette.ink,
                        fontFamily = tokens.monoFont,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Deck / Rows segmented toggle
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(recessedBg)
                        .border(1.dp, hairline, RoundedCornerShape(8.dp))
                        .padding(2.dp),
                ) {
                    ViewModeSegmentButton(
                        icon = Icons.Rounded.GridView,
                        contentDesc = "Deck view",
                        active = viewMode == BounzePlaylistViewMode.DECK,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewMode = BounzePlaylistViewMode.DECK
                        },
                    )
                    ViewModeSegmentButton(
                        icon = Icons.Rounded.ViewAgenda,
                        contentDesc = "List view",
                        active = viewMode == BounzePlaylistViewMode.ROWS,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewMode = BounzePlaylistViewMode.ROWS
                        },
                    )
                }
            }
        }

        // 2. SMART FILTER STRIP (ALL / FAVORITES / RECENTLY ADDED / LOSSLESS / OFFLINE)
        BounzePlaylistSmartFilterBar(
            selectedFilter = selectedFilter,
            counts = filterCounts,
            onSelectFilter = { selectedFilter = it },
        )

        // 3. CONTENT SURFACE: DECK CAROUSEL OR BORDERLESS EDITORIAL ROWS
        AnimatedContent(
            targetState = Pair(viewMode, selectedFilter),
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(130)) },
            label = "playlist_view_transition",
        ) { (mode, _) ->
            val hasResults = filteredPlaylists.isNotEmpty() || showLikedCard
            if (!hasResults) {
                EmptyFilterHardwareCallout(
                    filter = selectedFilter,
                    onResetFilter = { selectedFilter = BounzeLibrarySmartFilter.ALL },
                    onCreateNewPlaylist = onCreateNewPlaylist,
                    onOpenImportPlatforms = onOpenImportPlatforms,
                )
            } else if (mode == BounzePlaylistViewMode.DECK) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // 1. Liked Music Auto Playlist Sleeve
                    if (showLikedCard) {
                        item(key = "pl_liked_auto") {
                            PlaylistSleeveCard(
                                title = "Liked Music",
                                subtitle = if (likedCount > 0) "Auto playlist · $likedCount tracks" else "Auto playlist",
                                trackCountBadge = if (likedCount > 0) "$likedCount TRK" else "AUTO",
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenLikedMusic()
                                },
                                artworkContent = {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(Color(0xFF9333EA), Color(0xFF6D28D9), Color(0xFFDB2777)),
                                                ),
                                            ),
                                    ) {
                                        Canvas(modifier = Modifier.matchParentSize()) {
                                            drawCircle(
                                                color = Color.White.copy(alpha = 0.14f),
                                                radius = size.minDimension * 0.36f,
                                                style = Stroke(width = 1.5.dp.toPx()),
                                            )
                                            drawCircle(
                                                color = Color.White.copy(alpha = 0.08f),
                                                radius = size.minDimension * 0.45f,
                                                style = Stroke(width = 1.dp.toPx()),
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.ThumbUp,
                                            contentDescription = "Liked Music",
                                            tint = Color.White,
                                            modifier = Modifier.size(54.dp),
                                        )
                                    }
                                },
                            )
                        }
                    }

                    // 2. + New Playlist Creator Sleeve
                    if (selectedFilter == BounzeLibrarySmartFilter.ALL) {
                        item(key = "pl_new_create") {
                            PlaylistSleeveCard(
                                title = "New Playlist",
                                subtitle = "Create in BOUNZE!",
                                trackCountBadge = "NEW",
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCreateNewPlaylist()
                                },
                                artworkContent = {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(recessedBg),
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(CircleShape)
                                                .background(tokens.palette.ink.copy(alpha = 0.08f))
                                                .border(1.dp, hairline, CircleShape),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Add,
                                                contentDescription = "New playlist",
                                                tint = tokens.palette.ink,
                                                modifier = Modifier.size(30.dp),
                                            )
                                        }
                                    }
                                },
                            )
                        }

                        // 3. Import & Sync Platforms Sleeve (Single-Accent Acid Lime)
                        item(key = "pl_import_card") {
                            PlaylistSleeveCard(
                                title = "Import & Sync",
                                subtitle = "Spotify, Apple, YT & more",
                                trackCountBadge = "SYNC",
                                badgeLightSurface = true,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenImportPlatforms()
                                },
                                artworkContent = {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(LibAcidLime),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Download,
                                            contentDescription = "Import Playlists",
                                            tint = LibInkDark,
                                            modifier = Modifier.size(46.dp),
                                        )
                                    }
                                },
                            )
                        }
                    }

                    // 4. All Real Synced & Custom Playlists with 2x2 Mosaic Artwork
                    itemsIndexed(
                        items = filteredPlaylists,
                        key = { i, it -> "mpl_${it.service.id}_${it.id}_$i" },
                    ) { _, pl ->
                        val cnt = pl.resolvedTrackCount()
                        val mosaicUrls = remember(pl.id, pl.artworkUrl, pl.tracks) {
                            pl.collectMosaicArtworkUrls()
                        }
                        val lossless = remember(pl) { pl.isLosslessQualified() }
                        val offline = remember(pl) { pl.isOfflineQualified() }
                        val badgeLabel = when {
                            cnt > 0 -> "$cnt TRK"
                            lossless -> "HI-RES"
                            else -> pl.service.id.uppercase(Locale.US)
                        }

                        PlaylistSleeveCard(
                            title = pl.title,
                            subtitle = buildString {
                                append(pl.service.displayName)
                                if (cnt > 0) append(" · $cnt tracks")
                                if (lossless) append(" · Hi-Res")
                            },
                            trackCountBadge = badgeLabel,
                            showOfflineDot = offline,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenPlaylist(pl)
                            },
                            artworkContent = {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    BounzePlaylistMosaicArtwork(
                                        artworkUrls = mosaicUrls,
                                        fallbackAccent = Color(pl.service.accentHex),
                                        fallbackIcon = Icons.Rounded.QueueMusic,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    BounzePlatformBrandLogo(
                                        service = pl.service,
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(8.dp)
                                            .size(24.dp),
                                    )
                                }
                            },
                        )
                    }
                }
            } else {
                // BORDERLESS EDITORIAL LIST MODE WITH PRECISION HAIRLINE INSET DIVIDERS
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (showLikedCard) {
                        BounzePlaylistEditorialRow(
                            title = "Liked Music",
                            subtitle = if (likedCount > 0) "Auto playlist · $likedCount tracks" else "Auto playlist · Tap to open",
                            badgeText = if (likedCount > 0) "$likedCount" else "AUTO",
                            isAccentBadge = false,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenLikedMusic()
                            },
                            leadingArtwork = {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(
                                                listOf(Color(0xFF9333EA), Color(0xFFDB2777)),
                                            ),
                                        ),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ThumbUp,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            },
                        )
                        EditorialInsetDivider(startInset = 88.dp)
                    }

                    if (selectedFilter == BounzeLibrarySmartFilter.ALL) {
                        BounzePlaylistEditorialRow(
                            title = "New Playlist",
                            subtitle = "Start a fresh custom crate in BOUNZE!",
                            badgeText = "CREATE",
                            isAccentBadge = true,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onCreateNewPlaylist()
                            },
                            leadingArtwork = {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(recessedBg),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = tokens.palette.ink,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            },
                        )
                        EditorialInsetDivider(startInset = 88.dp)

                        BounzePlaylistEditorialRow(
                            title = "Import & Sync Platforms",
                            subtitle = "Bring playlists from Spotify, Apple Music, YouTube & more",
                            badgeText = "SYNC",
                            isAccentBadge = false,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenImportPlatforms()
                            },
                            leadingArtwork = {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(LibAcidLime),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = null,
                                        tint = LibInkDark,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            },
                        )
                        if (filteredPlaylists.isNotEmpty()) {
                            EditorialInsetDivider(startInset = 88.dp)
                        }
                    }

                    filteredPlaylists.forEachIndexed { idx, pl ->
                        val cnt = pl.resolvedTrackCount()
                        val mins = remember(pl) { pl.estimatedMinutes() }
                        val mosaicUrls = remember(pl.id, pl.artworkUrl, pl.tracks) {
                            pl.collectMosaicArtworkUrls()
                        }
                        val lossless = remember(pl) { pl.isLosslessQualified() }
                        val meta = buildString {
                            append(pl.service.displayName)
                            if (cnt > 0) append(" · $cnt tracks")
                            if (mins > 0) append(" · ${mins}m")
                            if (lossless) append(" · Lossless")
                        }

                        BounzePlaylistEditorialRow(
                            title = pl.title,
                            subtitle = meta,
                            badgeText = if (pl.isOfflineQualified()) "OFFLINE" else null,
                            isAccentBadge = false,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenPlaylist(pl)
                            },
                            leadingArtwork = {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    BounzePlaylistMosaicArtwork(
                                        artworkUrls = mosaicUrls,
                                        fallbackAccent = Color(pl.service.accentHex),
                                        fallbackIcon = Icons.Rounded.QueueMusic,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    BounzePlatformBrandLogo(
                                        service = pl.service,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(3.dp)
                                            .size(18.dp),
                                    )
                                }
                            },
                        )
                        if (idx < filteredPlaylists.lastIndex) {
                            EditorialInsetDivider(startInset = 88.dp)
                        }
                    }
                }
            }
        }

        // 4. COMPACT QUICK-CREATOR & TALLY FOOTER BAR
        BounzeQuickPlaylistCreatorStrip(
            playlistCount = playlists.size + 1,
            totalTrackCount = totalTracksAcrossPlaylists,
            onCreateNewPlaylist = onCreateNewPlaylist,
            onOpenImportPlatforms = onOpenImportPlatforms,
        )
    }
}

@Composable
private fun ViewModeSegmentButton(
    icon: ImageVector,
    contentDesc: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) LibAcidLime else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = if (active) LibInkDark else tokens.palette.inkMuted,
            modifier = Modifier.size(14.dp),
        )
    }
}

@Composable
private fun PlaylistSleeveCard(
    title: String,
    subtitle: String,
    trackCountBadge: String,
    badgeLightSurface: Boolean = false,
    showOfflineDot: Boolean = false,
    onClick: () -> Unit,
    artworkContent: @Composable () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val hairline = tokens.palette.ink.copy(alpha = if (tokens.palette.isDark) 0.14f else 0.15f)

    Column(
        verticalArrangement = Arrangement.spacedBy(7.dp),
        modifier = Modifier
            .width(156.dp)
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, hairline, RoundedCornerShape(16.dp)),
        ) {
            artworkContent()

            // Crisp bottom-right frosted track count / status readout pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        if (badgeLightSurface) LibInkDark.copy(alpha = 0.88f)
                        else Color(0xCC0E1014),
                    )
                    .padding(horizontal = 7.dp, vertical = 3.dp),
            ) {
                if (showOfflineDot) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(LibAcidLime),
                    )
                }
                Text(
                    text = trackCountBadge,
                    color = Color.White,
                    fontFamily = tokens.monoFont,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                color = tokens.palette.ink,
                fontFamily = tokens.displayFont,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                color = tokens.palette.inkMuted,
                fontSize = 11.5.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun BounzePlaylistEditorialRow(
    title: String,
    subtitle: String,
    badgeText: String? = null,
    isAccentBadge: Boolean = false,
    onClick: () -> Unit,
    leadingArtwork: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val hairline = tokens.palette.ink.copy(alpha = if (tokens.palette.isDark) 0.12f else 0.14f)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 9.dp),
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, hairline, RoundedCornerShape(12.dp)),
        ) {
            leadingArtwork()
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = title,
                color = tokens.palette.ink,
                fontFamily = tokens.displayFont,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                color = tokens.palette.inkMuted,
                fontSize = 12.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (!badgeText.isNullOrBlank()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        if (isAccentBadge) LibAcidLime
                        else tokens.palette.ink.copy(alpha = 0.08f),
                    )
                    .padding(horizontal = 7.dp, vertical = 3.dp),
            ) {
                Text(
                    text = badgeText,
                    color = if (isAccentBadge) LibInkDark else tokens.palette.inkMuted,
                    fontFamily = tokens.monoFont,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = tokens.palette.inkMuted.copy(alpha = 0.72f),
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun EditorialInsetDivider(startInset: Dp) {
    val tokens = LocalOrngTokens.current
    HorizontalDivider(
        color = tokens.palette.ink.copy(alpha = if (tokens.palette.isDark) 0.09f else 0.10f),
        thickness = 0.75.dp,
        modifier = Modifier.padding(start = startInset, end = 20.dp),
    )
}

@Composable
private fun EmptyFilterHardwareCallout(
    filter: BounzeLibrarySmartFilter,
    onResetFilter: () -> Unit,
    onCreateNewPlaylist: () -> Unit,
    onOpenImportPlatforms: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val isDark = tokens.palette.isDark
    val hairline = tokens.palette.ink.copy(alpha = if (isDark) 0.12f else 0.14f)
    val bg = if (isDark) LibChassisDark else LibChassisLight

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(1.dp, hairline, RoundedCornerShape(16.dp))
            .padding(16.dp),
    ) {
        Text(
            text = "No ${filter.label.lowercase(Locale.US)} playlists yet",
            color = tokens.palette.ink,
            fontFamily = tokens.displayFont,
            fontSize = 15.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = when (filter) {
                BounzeLibrarySmartFilter.LOSSLESS -> "Connect Qobuz, Tidal, or Apple Music — or tag a Hi-Res crate to see it here."
                BounzeLibrarySmartFilter.OFFLINE -> "Save playlists locally or import tracks to keep them ready offline."
                BounzeLibrarySmartFilter.FAVORITES -> "Heart songs or sync your liked collection to populate Favorites."
                else -> "Create a playlist in BOUNZE! or import your library from another service."
            },
            color = tokens.palette.inkMuted,
            fontSize = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(LibAcidLime)
                    .clickable(onClick = onResetFilter)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text(
                    text = "Show All",
                    color = LibInkDark,
                    fontFamily = tokens.monoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(tokens.palette.surface2)
                    .border(1.dp, hairline, RoundedCornerShape(9.dp))
                    .clickable(onClick = if (filter == BounzeLibrarySmartFilter.LOSSLESS) onOpenImportPlatforms else onCreateNewPlaylist)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text(
                    text = if (filter == BounzeLibrarySmartFilter.LOSSLESS) "Import Service" else "New Playlist",
                    color = tokens.palette.ink,
                    fontFamily = tokens.monoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun BounzeQuickPlaylistCreatorStrip(
    playlistCount: Int,
    totalTrackCount: Int,
    onCreateNewPlaylist: () -> Unit,
    onOpenImportPlatforms: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    val isDark = tokens.palette.isDark
    val hairline = tokens.palette.ink.copy(alpha = if (isDark) 0.11f else 0.13f)
    val bg = if (isDark) LibChassisDark else LibChassisLight

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, hairline, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "$playlistCount playlists · ${formatCompactNumber(totalTrackCount)} tracks",
                color = tokens.palette.ink,
                fontFamily = tokens.displayFont,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "Tap + to spin up a new crate in seconds",
                color = tokens.palette.inkMuted,
                fontSize = 11.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(LibAcidLime)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCreateNewPlaylist()
                    }
                    .padding(horizontal = 10.dp, vertical = 7.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "New playlist",
                    tint = LibInkDark,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = "New",
                    color = LibInkDark,
                    fontFamily = tokens.monoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(tokens.palette.surface2)
                    .border(1.dp, hairline, RoundedCornerShape(9.dp))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenImportPlatforms()
                    }
                    .padding(horizontal = 9.dp, vertical = 7.dp),
            ) {
                Text(
                    text = "Import",
                    color = tokens.palette.ink,
                    fontFamily = tokens.monoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

// =============================================================================
// 5. ARTISTS & SUBSCRIPTIONS SECTION (100% BACKWARD-COMPATIBLE)
// =============================================================================

@Composable
fun BounzeLibraryArtistsAndSubscriptionsSection(
    artists: List<YtArtistItem>,
    subscriptions: List<YtArtistItem>,
    onOpenArtist: (YtArtistItem) -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    val isDark = tokens.palette.isDark
    val hairline = tokens.palette.ink.copy(alpha = if (isDark) 0.12f else 0.14f)
    val pillBg = if (isDark) LibChassisDark else LibChassisLight

    var artistsListView by remember { mutableStateOf(false) }
    var subsListView by remember { mutableStateOf(false) }

    if (artists.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Artists",
                        color = tokens.palette.ink,
                        fontFamily = tokens.displayFont,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(pillBg)
                            .border(1.dp, hairline, RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "${artists.size}",
                            color = tokens.palette.inkMuted,
                            fontFamily = tokens.monoFont,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(pillBg)
                        .border(1.dp, hairline, RoundedCornerShape(8.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            artistsListView = !artistsListView
                        }
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = if (artistsListView) "Shelf" else "List",
                        color = tokens.palette.ink,
                        fontFamily = tokens.monoFont,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (!artistsListView) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    itemsIndexed(artists, key = { i, it -> "lib_art_${it.browseId}_${it.name}_$i" }) { _, art ->
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .width(134.dp)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenArtist(art)
                                },
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(tokens.palette.surface2)
                                    .border(1.dp, hairline, RoundedCornerShape(16.dp)),
                            ) {
                                val img = YouTubeCatalogService.upgradeArtworkUrl(
                                    art.thumbnailUrl,
                                    500,
                                    portraitFocus = true,
                                )
                                if (img.startsWith("http")) {
                                    AsyncImage(
                                        model = img,
                                        contentDescription = art.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = tokens.palette.inkMuted,
                                        modifier = Modifier
                                            .size(42.dp)
                                            .align(Alignment.Center),
                                    )
                                }
                            }
                            Text(
                                text = art.name,
                                color = tokens.palette.ink,
                                fontFamily = tokens.displayFont,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                            Text(
                                text = art.subscribersText.ifBlank { "Your Artist" },
                                color = tokens.palette.inkMuted,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                        }
                    }
                }
            } else {
                // Crisp Borderless Artist Rows with Hairline Inset Dividers
                Column(modifier = Modifier.fillMaxWidth()) {
                    artists.take(12).forEachIndexed { idx, art ->
                        ArtistEditorialRow(
                            artist = art,
                            fallbackSub = "Library Artist",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenArtist(art)
                            },
                        )
                        if (idx < minOf(artists.size, 12) - 1) {
                            EditorialInsetDivider(startInset = 80.dp)
                        }
                    }
                }
            }
        }
    }

    if (subscriptions.isNotEmpty()) {
        Spacer(Modifier.height(22.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Subscriptions",
                        color = tokens.palette.ink,
                        fontFamily = tokens.displayFont,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(pillBg)
                            .border(1.dp, hairline, RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "${subscriptions.size}",
                            color = tokens.palette.inkMuted,
                            fontFamily = tokens.monoFont,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(pillBg)
                        .border(1.dp, hairline, RoundedCornerShape(8.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            subsListView = !subsListView
                        }
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = if (subsListView) "Shelf" else "List",
                        color = tokens.palette.ink,
                        fontFamily = tokens.monoFont,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (!subsListView) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    itemsIndexed(subscriptions, key = { i, it -> "lib_sub_${it.browseId}_${it.name}_$i" }) { _, art ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .width(118.dp)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenArtist(art)
                                },
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(108.dp)
                                    .clip(CircleShape)
                                    .background(tokens.palette.surface2)
                                    .border(1.2.dp, hairline, CircleShape),
                            ) {
                                val img = YouTubeCatalogService.upgradeArtworkUrl(
                                    art.thumbnailUrl,
                                    500,
                                    portraitFocus = true,
                                )
                                if (img.startsWith("http")) {
                                    AsyncImage(
                                        model = img,
                                        contentDescription = art.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = tokens.palette.inkMuted,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .align(Alignment.Center),
                                    )
                                }
                            }
                            Text(
                                text = art.name,
                                color = tokens.palette.ink,
                                fontFamily = tokens.displayFont,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                            if (art.subscribersText.isNotBlank()) {
                                Text(
                                    text = art.subscribersText,
                                    color = tokens.palette.inkMuted,
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    subscriptions.take(12).forEachIndexed { idx, art ->
                        ArtistEditorialRow(
                            artist = art,
                            fallbackSub = "Subscribed",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenArtist(art)
                            },
                        )
                        if (idx < minOf(subscriptions.size, 12) - 1) {
                            EditorialInsetDivider(startInset = 80.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtistEditorialRow(
    artist: YtArtistItem,
    fallbackSub: String,
    onClick: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val hairline = tokens.palette.ink.copy(alpha = if (tokens.palette.isDark) 0.12f else 0.14f)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 9.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(tokens.palette.surface2)
                .border(1.dp, hairline, CircleShape),
        ) {
            val img = YouTubeCatalogService.upgradeArtworkUrl(
                artist.thumbnailUrl,
                320,
                portraitFocus = true,
            )
            if (img.startsWith("http")) {
                AsyncImage(
                    model = img,
                    contentDescription = artist.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = null,
                    tint = tokens.palette.inkMuted,
                    modifier = Modifier
                        .size(22.dp)
                        .align(Alignment.Center),
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = artist.name,
                color = tokens.palette.ink,
                fontFamily = tokens.displayFont,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = artist.subscribersText.ifBlank { fallbackSub },
                color = tokens.palette.inkMuted,
                fontSize = 12.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = tokens.palette.inkMuted.copy(alpha = 0.72f),
            modifier = Modifier.size(20.dp),
        )
    }
}

// =============================================================================
// 6. QUICK PLAYLIST CREATOR STUDIO DIALOG (100% BACKWARD-COMPATIBLE)
// =============================================================================

private val quickPlaylistStarters = listOf(
    "Late Night Drive",
    "Deep Focus",
    "Gym PRs",
    "Lossless Reference",
    "Sunday Vinyl",
    "Morning Coffee",
    "Road Trip",
)

private val quickSleeveSwatches = listOf(
    Color(0xFFCCFF00),
    Color(0xFFFF6B35),
    Color(0xFF7CD4FF),
    Color(0xFFFF76B8),
    Color(0xFFFFD84D),
    Color(0xFFC7B8FF),
)

@Composable
fun BounzeCreatePlaylistDialog(
    onCreate: (title: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalOrngTokens.current
    val haptic = LocalHapticFeedback.current
    val isDark = tokens.palette.isDark
    val chassisBg = if (isDark) LibChassisDark else LibChassisLight
    val fieldBg = if (isDark) LibChassisDarkRecessed else LibChassisLightRecessed
    val hairline = tokens.palette.ink.copy(alpha = if (isDark) 0.14f else 0.16f)

    var nameInput by remember { mutableStateOf("") }
    var selectedSwatchIndex by remember { mutableIntStateOf(0) }
    val activeSleeveAccent = quickSleeveSwatches[selectedSwatchIndex]
    val canCreate = nameInput.trim().isNotEmpty()

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = false) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xB8090B10))
                .clickable(onClick = onDismiss)
                .padding(horizontal = 22.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(chassisBg)
                    .border(1.2.dp, hairline, RoundedCornerShape(22.dp))
                    .clickable(enabled = false, onClick = {})
                    .padding(18.dp),
            ) {
                // Header
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "CREATE PLAYLIST",
                            color = tokens.palette.inkMuted,
                            fontFamily = tokens.monoFont,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "New BOUNZE! Crate",
                            color = tokens.palette.ink,
                            fontFamily = tokens.displayFont,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(fieldBg)
                            .border(1.dp, hairline, CircleShape)
                            .clickable(onClick = onDismiss),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = tokens.palette.inkMuted,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                // Live Miniature Sleeve Preview
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(fieldBg)
                        .border(1.dp, hairline, RoundedCornerShape(14.dp))
                        .padding(10.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(activeSleeveAccent),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QueueMusic,
                            contentDescription = null,
                            tint = if (activeSleeveAccent.luminance() > 0.45f) LibInkDark else Color.White,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = nameInput.trim().ifBlank { "Untitled Playlist" },
                            color = tokens.palette.ink,
                            fontFamily = tokens.displayFont,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "0 TRACKS · SAVED IN BOUNZE!",
                            color = tokens.palette.inkMuted,
                            fontFamily = tokens.monoFont,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Tactile Input Field with Clear Button & Character Counter
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(fieldBg)
                            .border(
                                width = if (canCreate) 1.5.dp else 1.dp,
                                color = if (canCreate) LibAcidLime else hairline,
                                shape = RoundedCornerShape(12.dp),
                            )
                            .padding(horizontal = 14.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.CenterStart,
                            modifier = Modifier.weight(1f),
                        ) {
                            if (nameInput.isEmpty()) {
                                Text(
                                    text = "Give your playlist a name...",
                                    color = tokens.palette.inkMuted,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = nameInput,
                                onValueChange = { if (it.length <= 48) nameInput = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = tokens.palette.ink,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                cursorBrush = SolidColor(LibAcidLime),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (nameInput.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear",
                                tint = tokens.palette.inkMuted,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { nameInput = "" },
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                    ) {
                        Text(
                            text = "QUICK STARTERS",
                            color = tokens.palette.inkMuted,
                            fontFamily = tokens.monoFont,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${nameInput.length}/48",
                            color = tokens.palette.inkMuted,
                            fontFamily = tokens.monoFont,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // One-Tap Starter Idea Chips
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                ) {
                    quickPlaylistStarters.forEach { preset ->
                        val active = nameInput.equals(preset, ignoreCase = true)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) LibAcidLime else fieldBg)
                                .border(1.dp, if (active) LibInkDark.copy(alpha = 0.25f) else hairline, RoundedCornerShape(8.dp))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    nameInput = preset
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = preset,
                                color = if (active) LibInkDark else tokens.palette.ink,
                                fontFamily = tokens.monoFont,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Sleeve Color Tag Selector
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "LABEL",
                        color = tokens.palette.inkMuted,
                        fontFamily = tokens.monoFont,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    quickSleeveSwatches.forEachIndexed { idx, col ->
                        val selected = selectedSwatchIndex == idx
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(col)
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) tokens.palette.ink else hairline,
                                    shape = CircleShape,
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedSwatchIndex = idx
                                },
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = if (col.luminance() > 0.45f) LibInkDark else Color.White,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = hairline, thickness = 0.75.dp)

                // Action Row
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(fieldBg)
                            .border(1.dp, hairline, RoundedCornerShape(12.dp))
                            .clickable(onClick = onDismiss)
                            .padding(vertical = 12.dp),
                    ) {
                        Text(
                            text = "Cancel",
                            color = tokens.palette.ink,
                            fontFamily = tokens.displayFont,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1.35f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (canCreate) LibAcidLime else LibAcidLime.copy(alpha = 0.35f))
                            .clickable(enabled = canCreate) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onCreate(nameInput.trim())
                            }
                            .padding(vertical = 12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = LibInkDark,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Create Playlist",
                                color = LibInkDark,
                                fontFamily = tokens.displayFont,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Black,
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
