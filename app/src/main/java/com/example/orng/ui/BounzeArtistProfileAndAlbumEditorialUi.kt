package com.example.orng.ui

import coil.compose.AsyncImage
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

@Immutable
data class EditorialArtistTrackRow(
    val id: String,
    val title: String,
    val subtitle: String,
    val coverModel: Any? = null,
    val isPlaying: Boolean = false
)

@Immutable
data class EditorialArtistReleaseCard(
    val id: String,
    val title: String,
    val releaseType: String,
    val originalYear: String,
    val subtitle: String = "",
    val coverModel: Any? = null,
    val isSaved: Boolean = false
)

@Immutable
data class EditorialSetlistCard(
    val id: String,
    val tourName: String,
    val venueAndCity: String,
    val dateLabel: String,
    val songCount: Int
)

@Immutable
data class EditorialArtistLinkPill(
    val id: String,
    val name: String,
    val relationRole: String
)

@Immutable
data class EditorialArtistProfileUiState(
    val artistName: String,
    val heroImageModel: Any? = null,
    val officialLogoUrl: String? = null,
    val authenticSignatureUrl: String? = null,
    val isFollowed: Boolean = false,
    val monochromeTint: Color = Color(0xFF282026),
    val accentColor: Color = Color(0xFFC8FF2E),
    val latestRelease: EditorialArtistReleaseCard? = null,
    val topSongs: List<EditorialArtistTrackRow> = emptyList(),
    val albums: List<EditorialArtistReleaseCard> = emptyList(),
    val singlesAndEps: List<EditorialArtistReleaseCard> = emptyList(),
    val officialVideos: List<EditorialArtistReleaseCard> = emptyList(),
    val setlists: List<EditorialSetlistCard> = emptyList(),
    val relatedUnitsAndMembers: List<EditorialArtistLinkPill> = emptyList(),
    val editorialBio: String? = null
)

@Immutable
data class EditorialAlbumDossierUiState(
    val albumTitle: String,
    val description: String? = null,
    val sourceAttribution: String? = null,
    val originalFirstReleaseDate: String = "",
    val editionYear: String? = null,
    val trackCount: Int = 0,
    val totalRuntimeLabel: String = "",
    val recordLabel: String? = null,
    val catalogOrUpc: String? = null,
    val copyrightLine: String? = null,
    val releaseType: String = "Studio Album",
    val genres: List<String> = emptyList(),
    val audioFormatSummary: String = ""
)

@Composable
private fun ProfileArtImage(
    model: Any?,
    fallback: Color,
    contentScale: ContentScale = ContentScale.Crop,
    colorFilter: ColorFilter? = null,
    modifier: Modifier = Modifier
) {
    if (model != null && model.toString().isNotBlank()) {
        AsyncImage(
            model = model,
            contentDescription = null,
            contentScale = contentScale,
            colorFilter = colorFilter,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier.background(fallback))
    }
}

private fun profileReadableText(bg: Color): Color {
    val l = bg.luminance()
    val cDark = (max(l, 0.01f) + 0.05f) / (min(l, 0.01f) + 0.05f)
    val cLight = (max(l, 0.96f) + 0.05f) / (min(l, 0.96f) + 0.05f)
    return if (cLight >= cDark) Color(0xFFFAF9F6) else Color(0xFF111114)
}

@Composable
private fun ArtistShuffleIcon(tint: Color, iconSize: Dp = 21.dp) {
    Canvas(modifier = Modifier.size(iconSize)) {
        val w = size.width
        val h = size.height
        val st = Stroke(width = w * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val p1 = Path().apply {
            moveTo(w * 0.14f, h * 0.28f)
            lineTo(w * 0.36f, h * 0.28f)
            lineTo(w * 0.64f, h * 0.72f)
            lineTo(w * 0.86f, h * 0.72f)
        }
        val p2 = Path().apply {
            moveTo(w * 0.14f, h * 0.72f)
            lineTo(w * 0.36f, h * 0.72f)
            lineTo(w * 0.64f, h * 0.28f)
            lineTo(w * 0.86f, h * 0.28f)
        }
        drawPath(p1, tint, style = st)
        drawPath(p2, tint, style = st)
    }
}

@Composable
private fun ArtistPlayIcon(tint: Color, iconSize: Dp = 26.dp) {
    Canvas(modifier = Modifier.size(iconSize)) {
        val w = size.width
        val h = size.height
        val tri = Path().apply {
            moveTo(w * 0.26f, h * 0.14f)
            lineTo(w * 0.88f, h * 0.50f)
            lineTo(w * 0.26f, h * 0.86f)
            close()
        }
        drawPath(tri, tint)
    }
}

@Composable
private fun ArtistStarIcon(tint: Color, filled: Boolean, iconSize: Dp = 21.dp) {
    Canvas(modifier = Modifier.size(iconSize)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outerR = size.minDimension * 0.42f
        val innerR = outerR * 0.45f
        val p = Path()
        for (i in 0 until 10) {
            val a = Math.toRadians(-90.0 + i * 36.0)
            val r = if (i % 2 == 0) outerR else innerR
            val x = cx + (r * cos(a)).toFloat()
            val y = cy + (r * sin(a)).toFloat()
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
        if (filled) drawPath(p, tint) else drawPath(p, tint, style = Stroke(width = size.minDimension * 0.09f, join = StrokeJoin.Round))
    }
}

@Composable
private fun ArtistPlusOrCheckIcon(tint: Color, saved: Boolean, iconSize: Dp = 19.dp) {
    Canvas(modifier = Modifier.size(iconSize)) {
        val w = size.width
        val h = size.height
        val st = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        if (saved) {
            val check = Path().apply {
                moveTo(w * 0.18f, h * 0.52f)
                lineTo(w * 0.42f, h * 0.76f)
                lineTo(w * 0.84f, h * 0.26f)
            }
            drawPath(check, tint, style = st)
        } else {
            drawLine(tint, Offset(w * 0.50f, h * 0.18f), Offset(w * 0.50f, h * 0.82f), w * 0.11f, StrokeCap.Round)
            drawLine(tint, Offset(w * 0.18f, h * 0.50f), Offset(w * 0.82f, h * 0.50f), w * 0.11f, StrokeCap.Round)
        }
    }
}

@Composable
private fun ArtistCopyrightVector(tint: Color, iconSize: Dp = 14.dp) {
    Canvas(modifier = Modifier.size(iconSize)) {
        val w = size.width
        val h = size.height
        val st = Stroke(width = w * 0.11f, cap = StrokeCap.Round)
        drawCircle(tint, w * 0.42f, Offset(w * 0.50f, h * 0.50f), style = st)
        drawArc(tint, 45f, 270f, false, Offset(w * 0.28f, h * 0.28f), androidx.compose.ui.geometry.Size(w * 0.44f, h * 0.44f), style = st)
    }
}

@Composable
fun BounzeEditorialArtistProfileScreen(
    state: EditorialArtistProfileUiState,
    onBack: () -> Unit = {},
    onShareArtist: () -> Unit = {},
    onShuffleTopTracks: () -> Unit = {},
    onPlayTopTracks: () -> Unit = {},
    onToggleFollow: () -> Unit = {},
    onOpenRelease: (EditorialArtistReleaseCard) -> Unit = {},
    onToggleSaveRelease: (EditorialArtistReleaseCard) -> Unit = {},
    onPlayTrack: (EditorialArtistTrackRow) -> Unit = {},
    onOpenSetlist: (EditorialSetlistCard) -> Unit = {},
    onOpenRelatedArtist: (EditorialArtistLinkPill) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val deepCanvas = remember(state.monochromeTint) {
        Color(
            red = (state.monochromeTint.red * 0.45f).coerceIn(0.05f, 0.20f),
            green = (state.monochromeTint.green * 0.45f).coerceIn(0.05f, 0.20f),
            blue = (state.monochromeTint.blue * 0.45f).coerceIn(0.06f, 0.22f),
            alpha = 1f
        )
    }
    val fgPrimary = remember(deepCanvas) { profileReadableText(deepCanvas) }
    val fgMuted = fgPrimary.copy(alpha = 0.72f)
    var selectedDiscographyTab by remember { mutableStateOf(0) }
    val discographyTabs = remember { listOf("Albums", "Singles & EPs", "Videos", "Setlists") }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(deepCanvas)
    ) {
        val heroHeight = maxHeight * 0.46f

        LazyColumn(
            contentPadding = PaddingValues(bottom = 148.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "artist_editorial_hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(heroHeight)
                ) {
                    ProfileArtImage(
                        model = state.heroImageModel,
                        fallback = state.monochromeTint,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color(0x4D000000),
                                    0.45f to Color.Transparent,
                                    0.78f to deepCanvas.copy(alpha = 0.85f),
                                    1.0f to deepCanvas
                                )
                            )
                    )

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(0xB3141418))
                                .border(2.dp, Color(0xFFFAF9F6).copy(alpha = 0.25f), CircleShape)
                                .clickable(onClick = onBack)
                        ) {
                            Canvas(modifier = Modifier.size(20.dp)) {
                                val p = Path().apply {
                                    moveTo(size.width * 0.64f, size.height * 0.20f)
                                    lineTo(size.width * 0.34f, size.height * 0.50f)
                                    lineTo(size.width * 0.64f, size.height * 0.80f)
                                }
                                drawPath(p, Color(0xFFFAF9F6), style = Stroke(width = 4.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                            }
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(0xB3141418))
                                .border(2.dp, Color(0xFFFAF9F6).copy(alpha = 0.25f), CircleShape)
                                .clickable(onClick = onShareArtist)
                        ) {
                            Canvas(modifier = Modifier.size(19.dp)) {
                                drawCircle(Color(0xFFFAF9F6), 2.5f, Offset(size.width * 0.24f, size.height * 0.50f))
                                drawCircle(Color(0xFFFAF9F6), 2.5f, Offset(size.width * 0.50f, size.height * 0.50f))
                                drawCircle(Color(0xFFFAF9F6), 2.5f, Offset(size.width * 0.76f, size.height * 0.50f))
                            }
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 14.dp)
                    ) {
                        val processedLogo by produceState<ImageBitmap?>(
                            initialValue = null,
                            key1 = state.officialLogoUrl
                        ) {
                            val raw = state.officialLogoUrl.orEmpty()
                            value = if (raw.isNotBlank()) {
                                com.example.orng.online.BounzeTransparentLogoProcessor.loadTransparentWordmark(
                                    rawUrl = raw,
                                    forceWhiteInk = false
                                )
                            } else null
                        }
                        if (processedLogo != null) {
                            Image(
                                bitmap = processedLogo!!,
                                contentDescription = state.artistName,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth(0.78f)
                                    .height(78.dp)
                            )
                        } else {
                            Text(
                                text = state.artistName,
                                color = fgPrimary,
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (!state.authenticSignatureUrl.isNullOrBlank()) {
                            val processedSig by produceState<ImageBitmap?>(
                                initialValue = null,
                                key1 = state.authenticSignatureUrl
                            ) {
                                value = com.example.orng.online.BounzeTransparentLogoProcessor.loadTransparentWordmark(
                                    rawUrl = state.authenticSignatureUrl,
                                    forceWhiteInk = true
                                )
                            }
                            if (processedSig != null) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Image(
                                    bitmap = processedSig!!,
                                    contentDescription = "${state.artistName} signature",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .width(128.dp)
                                        .height(34.dp)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "artist_action_triad") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterHorizontally),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp)
                ) {
                    Box(modifier = Modifier.size(55.dp)) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .offset(x = 3.dp, y = 3.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF111114))
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(fgPrimary.copy(alpha = 0.14f))
                                .border(2.dp, Color(0xFF111114), CircleShape)
                                .clickable(onClick = onShuffleTopTracks)
                        ) {
                            ArtistShuffleIcon(fgPrimary, 21.dp)
                        }
                    }

                    Box(modifier = Modifier.size(72.dp)) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .offset(x = 4.dp, y = 4.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF111114))
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(state.accentColor)
                                .border(2.5.dp, Color(0xFF111114), CircleShape)
                                .clickable(onClick = onPlayTopTracks)
                        ) {
                            ArtistPlayIcon(Color(0xFF111114), 28.dp)
                        }
                    }

                    Box(modifier = Modifier.size(55.dp)) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .offset(x = 3.dp, y = 3.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF111114))
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(if (state.isFollowed) state.accentColor else fgPrimary.copy(alpha = 0.14f))
                                .border(2.dp, Color(0xFF111114), CircleShape)
                                .clickable(onClick = onToggleFollow)
                        ) {
                            ArtistStarIcon(
                                tint = if (state.isFollowed) Color(0xFF111114) else fgPrimary,
                                filled = state.isFollowed,
                                iconSize = 21.dp
                            )
                        }
                    }
                }
            }

            state.latestRelease?.let { latest ->
                item(key = "artist_latest_release") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 4.dp, y = 4.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF111114))
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(fgPrimary.copy(alpha = 0.10f))
                                .border(2.dp, Color(0xFF111114), RoundedCornerShape(16.dp))
                                .clickable { onOpenRelease(latest) }
                                .padding(12.dp)
                        ) {
                            ProfileArtImage(
                                model = latest.coverModel,
                                fallback = state.monochromeTint,
                                modifier = Modifier
                                    .size(78.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(2.dp, Color(0xFF111114), RoundedCornerShape(12.dp))
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = latest.releaseType,
                                        color = fgMuted,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Canvas(modifier = Modifier.size(3.5.dp)) {
                                        drawCircle(fgMuted, size.minDimension / 2f)
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = latest.originalYear,
                                        color = fgMuted,
                                        fontSize = 12.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = latest.title,
                                    color = fgPrimary,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = latest.subtitle.ifBlank { "Latest Release" },
                                    color = fgMuted,
                                    fontSize = 13.sp,
                                    maxLines = 1
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(if (latest.isSaved) state.accentColor else fgPrimary.copy(alpha = 0.14f))
                                    .border(2.dp, Color(0xFF111114), CircleShape)
                                    .clickable { onToggleSaveRelease(latest) }
                            ) {
                                ArtistPlusOrCheckIcon(
                                    tint = if (latest.isSaved) Color(0xFF111114) else fgPrimary,
                                    saved = latest.isSaved
                                )
                            }
                        }
                    }
                }
            }

            if (state.topSongs.isNotEmpty()) {
                item(key = "artist_top_songs") {
                    val columns = remember(state.topSongs) { state.topSongs.chunked(4) }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(top = 18.dp)
                    ) {
                        Text(
                            text = "Top Songs",
                            color = fgPrimary,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(columns) { col ->
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.width(314.dp)
                                ) {
                                    col.forEach { song ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { onPlayTrack(song) }
                                                .padding(vertical = 2.dp)
                                        ) {
                                            ProfileArtImage(
                                                model = song.coverModel,
                                                fallback = state.monochromeTint,
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .border(1.5.dp, Color(0xFF111114), RoundedCornerShape(8.dp))
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = song.title,
                                                    color = if (song.isPlaying) state.accentColor else fgPrimary,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = song.subtitle,
                                                    color = fgMuted,
                                                    fontSize = 12.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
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

            // Stacked Vertical Discography Shelves (Albums -> EPs -> Singles -> Videos -> Setlists)
            if (state.albums.isNotEmpty()) {
                item(key = "artist_albums_shelf") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(top = 22.dp)
                    ) {
                        Text(
                            text = "Albums",
                            color = fgPrimary,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        ArtistReleaseRow(state.albums, fgPrimary, fgMuted, state.monochromeTint, onOpenRelease)
                    }
                }
            }

            val splitEps = state.singlesAndEps.filter {
                it.releaseType.contains("EP", ignoreCase = true) || it.title.contains("EP", ignoreCase = true)
            }
            val splitSingles = state.singlesAndEps.filterNot { it in splitEps }

            if (splitEps.isNotEmpty()) {
                item(key = "artist_eps_shelf") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(top = 22.dp)
                    ) {
                        Text(
                            text = "EPs",
                            color = fgPrimary,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        ArtistReleaseRow(splitEps, fgPrimary, fgMuted, state.monochromeTint, onOpenRelease)
                    }
                }
            }

            if (splitSingles.isNotEmpty()) {
                item(key = "artist_singles_shelf") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(top = 22.dp)
                    ) {
                        Text(
                            text = "Singles",
                            color = fgPrimary,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        ArtistReleaseRow(splitSingles, fgPrimary, fgMuted, state.monochromeTint, onOpenRelease)
                    }
                }
            }

            if (state.officialVideos.isNotEmpty()) {
                item(key = "artist_videos_shelf") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(top = 22.dp)
                    ) {
                        Text(
                            text = "Music Videos",
                            color = fgPrimary,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        ArtistReleaseRow(state.officialVideos, fgPrimary, fgMuted, state.monochromeTint, onOpenRelease)
                    }
                }
            }

            if (state.setlists.isNotEmpty()) {
                item(key = "artist_setlists_shelf") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(top = 22.dp, start = 16.dp, end = 16.dp)
                    ) {
                        Text(
                            text = "Live & Setlists",
                            color = fgPrimary,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Black
                        )
                        state.setlists.forEach { sl ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(fgPrimary.copy(alpha = 0.08f))
                                    .border(2.dp, Color(0xFF111114), RoundedCornerShape(12.dp))
                                    .clickable { onOpenSetlist(sl) }
                                    .padding(14.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sl.tourName, color = fgPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(sl.venueAndCity, color = fgMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(sl.dateLabel, color = state.accentColor, fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                    Text("${sl.songCount} songs", color = fgMuted, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }

            if (state.relatedUnitsAndMembers.isNotEmpty()) {
                item(key = "artist_units_graph") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(top = 20.dp)
                    ) {
                        Text(
                            text = "Units & Members",
                            color = fgPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(state.relatedUnitsAndMembers, key = { i, it -> "rel_${it.id}_$i" }) { _, link ->
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(fgPrimary.copy(alpha = 0.10f))
                                        .border(2.dp, Color(0xFF111114), RoundedCornerShape(12.dp))
                                        .clickable { onOpenRelatedArtist(link) }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Text(link.name, color = fgPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Text(link.relationRole, color = state.accentColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }

            if (!state.editorialBio.isNullOrBlank() || state.artistName.isNotBlank()) {
                item(key = "artist_editorial_bio") {
                    var showAboutModal by remember { mutableStateOf(false) }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        com.example.orng.ui.studio.BounzeEditorialExpandableAboutArtistCard(
                            artistName = state.artistName,
                            heroImageModel = state.heroImageModel,
                            editorialBio = state.editorialBio.orEmpty(),
                            originOrGenre = state.relatedUnitsAndMembers.firstOrNull()?.relationRole.orEmpty(),
                            activeYears = state.albums.mapNotNull { it.originalYear.takeIf { y -> y.isNotBlank() } }.minOrNull()?.let { "$it - Present" }.orEmpty(),
                            monthlyListenersLabel = "${state.albums.size + state.singlesAndEps.size} releases",
                            accentColor = state.accentColor
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.End)
                                .clip(RoundedCornerShape(50))
                                .background(state.accentColor)
                                .border(1.8.dp, Color(0xFF111114), RoundedCornerShape(50))
                                .clickable { showAboutModal = true }
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "FULL PORTRAIT & SIGNATURE",
                                color = Color(0xFF111114),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                    if (showAboutModal) {
                        com.example.orng.ui.studio.BounzeExpandableAboutArtistDialog(
                            artistName = state.artistName,
                            artistPhotoUrl = state.heroImageModel?.toString().orEmpty(),
                            signatureUrl = state.authenticSignatureUrl.orEmpty(),
                            biography = state.editorialBio.orEmpty(),
                            members = state.relatedUnitsAndMembers.map { it.name },
                            onDismiss = { showAboutModal = false }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtistReleaseRow(
    releases: List<EditorialArtistReleaseCard>,
    fgPrimary: Color,
    fgMuted: Color,
    fallbackTint: Color,
    onOpenRelease: (EditorialArtistReleaseCard) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        itemsIndexed(releases, key = { i, it -> "alb_${it.id}_$i" }) { _, rel ->
            Column(
                modifier = Modifier
                    .width(148.dp)
                    .clickable { onOpenRelease(rel) }
            ) {
                ProfileArtImage(
                    model = rel.coverModel,
                    fallback = fallbackTint,
                    modifier = Modifier
                        .size(148.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(2.dp, Color(0xFF111114), RoundedCornerShape(14.dp))
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(rel.title, color = fgPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${rel.originalYear} ${rel.releaseType}", color = fgMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun BounzeAlbumEditorialDescriptionBlock(
    dossier: EditorialAlbumDossierUiState,
    textColor: Color = Color(0xFFFAF9F6),
    accentColor: Color = Color(0xFFC8FF2E),
    onOpenReader: () -> Unit,
    modifier: Modifier = Modifier
) {
    val desc = dossier.description?.trim()
    if (desc.isNullOrBlank()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenReader)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(
            text = desc,
            color = textColor.copy(alpha = 0.86f),
            fontSize = 14.sp,
            lineHeight = 20.sp,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        if (desc.length > 130) {
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(accentColor)
                    .border(1.8.dp, Color(0xFF111114), RoundedCornerShape(50))
                    .clickable(onClick = onOpenReader)
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "More",
                    color = Color(0xFF111114),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
fun BounzeAlbumEditorialReaderSheet(
    visible: Boolean,
    dossier: EditorialAlbumDossierUiState,
    translatedDescription: String? = null,
    isTranslating: Boolean = false,
    onRequestTranslate: () -> Unit = {},
    onDismiss: () -> Unit = {}
) {
    if (!visible || dossier.description.isNullOrBlank()) return
    var showTranslated by remember { mutableStateOf(false) }
    val scrim = remember { MutableInteractionSource() }

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x88000000))
            .clickable(interactionSource = scrim, indication = null, onClick = onDismiss)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .background(Color(0xFF16161C))
                .border(2.5.dp, Color(0xFF343442), RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .navigationBarsPadding()
                .padding(20.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(42.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF56566A))
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = dossier.albumTitle,
                        color = Color(0xFFFAF9F6),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!dossier.sourceAttribution.isNullOrBlank()) {
                        Text(
                            text = "Editorial notes via ${dossier.sourceAttribution}",
                            color = Color(0xFFA9A9B5),
                            fontSize = 12.sp
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (showTranslated) Color(0xFFC8FF2E) else Color(0xFF23232D))
                        .border(2.dp, Color(0xFF111114), RoundedCornerShape(50))
                        .clickable {
                            showTranslated = !showTranslated
                            if (showTranslated && translatedDescription == null) onRequestTranslate()
                        }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = if (isTranslating) "Translating..." else if (showTranslated) "Original" else "Translate",
                        color = if (showTranslated) Color(0xFF111114) else Color(0xFFFAF9F6),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = if (showTranslated && !translatedDescription.isNullOrBlank()) translatedDescription else dossier.description,
                    color = Color(0xFFFAF9F6).copy(alpha = 0.90f),
                    fontSize = 15.sp,
                    lineHeight = 23.sp
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFC8FF2E))
                    .border(2.dp, Color(0xFF111114), RoundedCornerShape(12.dp))
                    .clickable(onClick = onDismiss)
            ) {
                Text("Done", color = Color(0xFF111114), fontSize = 15.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
fun BounzeAlbumReleaseDossierFooter(
    dossier: EditorialAlbumDossierUiState,
    textColor: Color = Color(0xFFFAF9F6),
    modifier: Modifier = Modifier
) {
    val muted = textColor.copy(alpha = 0.68f)
    Column(
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 18.dp)
    ) {
        if (dossier.originalFirstReleaseDate.isNotBlank()) {
            val dateLine = if (!dossier.editionYear.isNullOrBlank() && dossier.editionYear != dossier.originalFirstReleaseDate) {
                "Original release ${dossier.originalFirstReleaseDate} (Edition ${dossier.editionYear})"
            } else {
                dossier.originalFirstReleaseDate
            }
            Text(dateLine, color = muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${dossier.trackCount} songs",
                color = muted,
                fontSize = 13.sp,
                fontFamily = FontFamily.Monospace
            )
            if (dossier.totalRuntimeLabel.isNotBlank()) {
                Spacer(modifier = Modifier.width(6.dp))
                Canvas(modifier = Modifier.size(3.dp)) { drawCircle(muted, size.minDimension / 2f) }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = dossier.totalRuntimeLabel,
                    color = muted,
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
            if (dossier.releaseType.isNotBlank()) {
                Spacer(modifier = Modifier.width(6.dp))
                Canvas(modifier = Modifier.size(3.dp)) { drawCircle(muted, size.minDimension / 2f) }
                Spacer(modifier = Modifier.width(6.dp))
                Text(dossier.releaseType, color = muted, fontSize = 13.sp)
            }
        }
        if (!dossier.recordLabel.isNullOrBlank() || !dossier.catalogOrUpc.isNullOrBlank()) {
            val meta = listOfNotNull(dossier.recordLabel, dossier.catalogOrUpc).joinToString(" | ")
            Text(meta, color = muted, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
        }
        if (dossier.genres.isNotEmpty() || dossier.audioFormatSummary.isNotBlank()) {
            val line = (dossier.genres + listOfNotNull(dossier.audioFormatSummary.takeIf { it.isNotBlank() })).joinToString(" | ")
            Text(line, color = muted, fontSize = 12.sp)
        }
        if (!dossier.copyrightLine.isNullOrBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ArtistCopyrightVector(muted, 13.dp)
                Spacer(modifier = Modifier.width(6.dp))
                Text(dossier.copyrightLine, color = muted, fontSize = 12.sp)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        com.example.orng.ui.studio.BounzeEditorialAlbumCreditsDossierCard(
            albumTitle = dossier.albumTitle,
            artistName = dossier.recordLabel?.ifBlank { dossier.releaseType } ?: dossier.releaseType,
            releaseDate = dossier.originalFirstReleaseDate.ifBlank { dossier.editionYear.orEmpty() },
            recordLabel = dossier.recordLabel.orEmpty(),
            composers = "",
            producers = "",
            lyricists = "",
            engineers = "",
            codecSpec = dossier.audioFormatSummary.ifBlank { "Lossless Studio Master" },
            copyright = dossier.copyrightLine.orEmpty()
        )
    }
}
